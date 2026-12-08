package com.example.game.online

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.MessageDigest

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gameUid: String = "",
    val displayName: String = "Runner",
    val selectedCharacter: String = "MADARA_UCHIHA",
    val highScore: Long = 0L,
    val totalCoins: Long = 0L,
    val totalRuns: Long = 0L,
    val wins: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlayerDirectoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gameUid: String = "",
    val displayName: String = "Runner",
    val selectedCharacter: String = "MADARA_UCHIHA",
    val highScore: Long = 0L,
    val status: String = "ONLINE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendRequestDoc(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val toUid: String = "",
    val fromGameUid: String = "",
    val toGameUid: String = "",
    val fromName: String = "",
    val toName: String = "",
    val participants: List<String> = emptyList(),
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OnlineMatchDoc(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val guestUid: String = "",
    val hostName: String = "",
    val guestName: String = "",
    val participants: List<String> = emptyList(),
    val status: String = "WAITING",
    val seed: Long = 1001L,
    val hostCharacter: String = "MADARA_UCHIHA",
    val guestCharacter: String = "GOJO",
    val hostLane: Long = 0L,
    val hostY: Double = 0.0,
    val hostScore: Long = 0L,
    val hostDistance: Long = 0L,
    val hostCoins: Long = 0L,
    val hostAnim: String = "RUNNING",
    val hostAlive: Boolean = true,
    val guestLane: Long = 0L,
    val guestY: Double = 0.0,
    val guestScore: Long = 0L,
    val guestDistance: Long = 0L,
    val guestCoins: Long = 0L,
    val guestAnim: String = "RUNNING",
    val guestAlive: Boolean = true,
    val winnerUid: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface OnlineUiState<out T> {
    data object Loading : OnlineUiState<Nothing>
    data class Success<T>(val data: T) : OnlineUiState<T>
    data class Error(val message: String) : OnlineUiState<Nothing>
}

object GameUidGenerator {
    private const val ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"

    /**
     * Generates a deterministic, unique 10-character uppercase Game UID (e.g. SR7K9M2X4P)
     * from the player's Firebase Auth UID.
     */
    fun fromFirebaseUid(uid: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(uid.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder("SR")
        for (i in 0 until 8) {
            val idx = (digest[i].toInt() and 0xFF) % ALPHABET.length
            sb.append(ALPHABET[idx])
        }
        return sb.toString()
    }

    fun normalizeInput(raw: String): String {
        return raw.trim().uppercase().replace("[^A-Z0-9]".toRegex(), "")
    }
}
