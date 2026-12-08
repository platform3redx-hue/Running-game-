package com.example.game.online

import android.content.Context
import com.example.R
import com.example.game.model.RunnerCharacter
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlin.random.Random

class OnlineRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeFriendRequests(userId: String): Flow<List<FriendRequestDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "friendRequests"
        emitAll(
            db.collection(path)
                .whereArrayContains("participants", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FriendRequestDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMatches(userId: String): Flow<List<OnlineMatchDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "matches"
        emitAll(
            db.collection(path)
                .whereArrayContains("participants", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(OnlineMatchDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileInitialized(
        displayNameRaw: String,
        selectedCharacter: RunnerCharacter,
        localHighScore: Int,
        localCoins: Int,
        localRuns: Int
    ): Result<UserProfile> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeName = displayNameRaw.trim().ifBlank { "SuperRunner" }.take(30)
        val gameUid = GameUidGenerator.fromFirebaseUid(uid)
        val userPath = "users/$uid"
        val dirPath = "playerDirectory/$gameUid"

        return try {
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().awaitTask()
            val profile = if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "gameUid" to gameUid,
                    "displayName" to safeName,
                    "selectedCharacter" to selectedCharacter.name,
                    "highScore" to localHighScore.toLong().coerceAtLeast(0L),
                    "totalCoins" to localCoins.toLong().coerceAtLeast(0L),
                    "totalRuns" to localRuns.toLong().coerceAtLeast(0L),
                    "wins" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(payload).awaitTask()
                UserProfile(
                    id = uid,
                    userId = uid,
                    gameUid = gameUid,
                    displayName = safeName,
                    selectedCharacter = selectedCharacter.name,
                    highScore = localHighScore.toLong(),
                    totalCoins = localCoins.toLong(),
                    totalRuns = localRuns.toLong(),
                    wins = 0L
                )
            } else {
                snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(id = uid, userId = uid, gameUid = gameUid, displayName = safeName)
            }

            val dirRef = db.collection("playerDirectory").document(gameUid)
            val dirSnap = dirRef.get().awaitTask()
            if (!dirSnap.exists()) {
                dirRef.set(
                    mapOf(
                        "userId" to uid,
                        "gameUid" to gameUid,
                        "displayName" to profile.displayName.take(30).ifBlank { safeName },
                        "selectedCharacter" to selectedCharacter.name,
                        "highScore" to maxOf(profile.highScore, localHighScore.toLong()),
                        "status" to "ONLINE",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitTask()
            } else {
                dirRef.update(
                    mapOf(
                        "displayName" to profile.displayName.take(30).ifBlank { safeName },
                        "selectedCharacter" to selectedCharacter.name,
                        "highScore" to maxOf(profile.highScore, localHighScore.toLong()),
                        "status" to "ONLINE",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitTask()
            }
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$userPath | $dirPath")
            Result.failure(e)
        }
    }

    suspend fun syncStatsAndDirectory(
        displayNameRaw: String,
        selectedCharacter: RunnerCharacter,
        highScore: Int,
        totalCoins: Int,
        totalRuns: Int,
        wonOnlineMatch: Boolean = false,
        status: String = "ONLINE"
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val gameUid = GameUidGenerator.fromFirebaseUid(uid)
        val safeName = displayNameRaw.trim().ifBlank { "Runner" }.take(30)
        val userRef = db.collection("users").document(uid)
        val dirRef = db.collection("playerDirectory").document(gameUid)
        return try {
            val userSnap = userRef.get().awaitTask()
            if (!userSnap.exists()) {
                val initRes = ensureProfileInitialized(safeName, selectedCharacter, highScore, totalCoins, totalRuns)
                if (initRes.isFailure) return initRes.map { }
                if (!wonOnlineMatch) return Result.success(Unit)
            }

            val updates = mutableMapOf<String, Any>(
                "displayName" to safeName,
                "selectedCharacter" to selectedCharacter.name,
                "highScore" to highScore.toLong().coerceAtLeast(0L),
                "totalCoins" to totalCoins.toLong().coerceAtLeast(0L),
                "totalRuns" to totalRuns.toLong().coerceAtLeast(0L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (wonOnlineMatch) {
                updates["wins"] = FieldValue.increment(1L)
            }
            userRef.update(updates).awaitTask()

            val dirSnap = dirRef.get().awaitTask()
            if (dirSnap.exists()) {
                dirRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "selectedCharacter" to selectedCharacter.name,
                        "highScore" to highScore.toLong().coerceAtLeast(0L),
                        "status" to status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitTask()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendFriendRequestByGameUid(
        targetGameUidRaw: String,
        myProfile: UserProfile
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in first."))
        val targetGameUid = GameUidGenerator.normalizeInput(targetGameUidRaw)
        if (targetGameUid.length !in 8..16) {
            return Result.failure(IllegalArgumentException("Enter a valid Player UID (e.g. SR7K9M2X4P)."))
        }
        if (targetGameUid == myProfile.gameUid) {
            return Result.failure(IllegalArgumentException("You cannot send a friend request to your own UID."))
        }

        val dirPath = "playerDirectory/$targetGameUid"
        return try {
            val dirSnap = db.collection("playerDirectory").document(targetGameUid).get().awaitTask()
            if (!dirSnap.exists()) {
                return Result.failure(IllegalStateException("No online player found with UID $targetGameUid."))
            }
            val targetEntry = dirSnap.toObject(PlayerDirectoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Player directory record unreadable."))
            if (targetEntry.userId.isBlank() || targetEntry.userId == uid) {
                return Result.failure(IllegalStateException("Invalid target player UID."))
            }

            val sortedUids = listOf(uid, targetEntry.userId).sorted()
            val reqId = "${sortedUids[0]}_${sortedUids[1]}"
            val reqRef = db.collection("friendRequests").document(reqId)
            val existing = reqRef.get().awaitTask()
            if (existing.exists()) {
                val existingStatus = existing.getString("status") ?: "PENDING"
                return when (existingStatus) {
                    "ACCEPTED" -> Result.failure(IllegalStateException("${targetEntry.displayName} is already your friend!"))
                    "PENDING" -> Result.failure(IllegalStateException("Friend request already pending with ${targetEntry.displayName}."))
                    else -> {
                        reqRef.delete().awaitTask()
                        createFriendRequestDoc(reqRef, uid, targetEntry, myProfile)
                    }
                }
            }
            createFriendRequestDoc(reqRef, uid, targetEntry, myProfile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, dirPath)
            Result.failure(e)
        }
    }

    private suspend fun createFriendRequestDoc(
        reqRef: com.google.firebase.firestore.DocumentReference,
        uid: String,
        targetEntry: PlayerDirectoryEntry,
        myProfile: UserProfile
    ): Result<String> {
        val payload = mapOf(
            "fromUid" to uid,
            "toUid" to targetEntry.userId,
            "fromGameUid" to myProfile.gameUid,
            "toGameUid" to targetEntry.gameUid,
            "fromName" to myProfile.displayName.take(30).ifBlank { "Runner" },
            "toName" to targetEntry.displayName.take(30).ifBlank { "Friend" },
            "participants" to listOf(uid, targetEntry.userId),
            "status" to "PENDING",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        reqRef.set(payload).awaitTask()
        return Result.success(targetEntry.displayName)
    }

    suspend fun respondToFriendRequest(requestId: String, accept: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "friendRequests/$requestId"
        return try {
            require(requestId.isNotBlank()) { "Invalid requestId" }
            val nextStatus = if (accept) "ACCEPTED" else "DECLINED"
            db.collection("friendRequests").document(requestId)
                .update(
                    mapOf(
                        "status" to nextStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFriendOrRequest(requestId: String): Result<Unit> {
        val path = "friendRequests/$requestId"
        return try {
            requireUserId()
            db.collection("friendRequests").document(requestId).delete().awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createMatchInvite(
        myProfile: UserProfile,
        friendUid: String,
        friendName: String,
        myCharacter: RunnerCharacter
    ): Result<OnlineMatchDoc> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (friendUid.isBlank() || friendUid == uid) {
            return Result.failure(IllegalArgumentException("Invalid friend UID"))
        }
        val matchRef = db.collection("matches").document()
        return try {
            val seed = Random.nextInt(10000, 999999).toLong()
            val hostName = myProfile.displayName.take(30).ifBlank { "Host" }
            val safeFriendName = friendName.take(30).ifBlank { "Friend" }
            val payload = mapOf(
                "hostUid" to uid,
                "guestUid" to friendUid,
                "hostName" to hostName,
                "guestName" to safeFriendName,
                "participants" to listOf(uid, friendUid),
                "status" to "WAITING",
                "seed" to seed,
                "hostCharacter" to myCharacter.name,
                "guestCharacter" to RunnerCharacter.GOJO.name,
                "hostLane" to 0L,
                "hostY" to 0.0,
                "hostScore" to 0L,
                "hostDistance" to 0L,
                "hostCoins" to 0L,
                "hostAnim" to "RUNNING",
                "hostAlive" to true,
                "guestLane" to 0L,
                "guestY" to 0.0,
                "guestScore" to 0L,
                "guestDistance" to 0L,
                "guestCoins" to 0L,
                "guestAnim" to "RUNNING",
                "guestAlive" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            matchRef.set(payload).awaitTask()
            Result.success(
                OnlineMatchDoc(
                    id = matchRef.id,
                    hostUid = uid,
                    guestUid = friendUid,
                    hostName = hostName,
                    guestName = safeFriendName,
                    participants = listOf(uid, friendUid),
                    status = "WAITING",
                    seed = seed,
                    hostCharacter = myCharacter.name,
                    guestCharacter = RunnerCharacter.GOJO.name
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, matchRef.path)
            Result.failure(e)
        }
    }

    suspend fun joinWaitingMatch(
        matchId: String,
        myCharacter: RunnerCharacter,
        myName: String
    ): Result<Unit> {
        val path = "matches/$matchId"
        return try {
            requireUserId()
            db.collection("matches").document(matchId)
                .update(
                    mapOf(
                        "status" to "RACING",
                        "guestCharacter" to myCharacter.name,
                        "guestName" to myName.take(30).ifBlank { "Guest" },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelWaitingMatch(matchId: String): Result<Unit> {
        val path = "matches/$matchId"
        return try {
            requireUserId()
            db.collection("matches").document(matchId)
                .update(
                    mapOf(
                        "status" to "FINISHED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun pushMatchStateTick(
        match: OnlineMatchDoc,
        myUid: String,
        lane: Int,
        y: Float,
        score: Int,
        distance: Int,
        coins: Int,
        animName: String,
        alive: Boolean,
        character: RunnerCharacter
    ): Result<Unit> {
        val path = "matches/${match.id}"
        return try {
            requireUserId()
            val isHost = match.hostUid == myUid
            val otherAlive = if (isHost) match.guestAlive else match.hostAlive
            val updates = if (isHost) {
                mutableMapOf<String, Any>(
                    "hostLane" to lane.coerceIn(-1, 1).toLong(),
                    "hostY" to y.toDouble().coerceIn(0.0, 25.0),
                    "hostScore" to score.toLong().coerceAtLeast(0L),
                    "hostDistance" to distance.toLong().coerceAtLeast(0L),
                    "hostCoins" to coins.toLong().coerceAtLeast(0L),
                    "hostAnim" to animName.take(24),
                    "hostAlive" to alive,
                    "hostCharacter" to character.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mutableMapOf<String, Any>(
                    "guestLane" to lane.coerceIn(-1, 1).toLong(),
                    "guestY" to y.toDouble().coerceIn(0.0, 25.0),
                    "guestScore" to score.toLong().coerceAtLeast(0L),
                    "guestDistance" to distance.toLong().coerceAtLeast(0L),
                    "guestCoins" to coins.toLong().coerceAtLeast(0L),
                    "guestAnim" to animName.take(24),
                    "guestAlive" to alive,
                    "guestCharacter" to character.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }

            if (!alive && !otherAlive) {
                val otherScore = if (isHost) match.guestScore else match.hostScore
                val winnerUid = if (score.toLong() >= otherScore) myUid else (if (isHost) match.guestUid else match.hostUid)
                updates["status"] = "FINISHED"
                updates["winnerUid"] = winnerUid
            }

            db.collection("matches").document(match.id).update(updates).awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
