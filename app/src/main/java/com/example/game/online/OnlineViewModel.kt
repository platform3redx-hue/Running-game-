package com.example.game.online

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.model.RunnerCharacter
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class OnlineViewModel(
    private val repository: OnlineRepository,
    val currentUserId: String
) : ViewModel() {

    val profileState: StateFlow<OnlineUiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, OnlineUiState<UserProfile?>> { OnlineUiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            Log.w(TAG, "Profile observe error", root)
            emit(OnlineUiState.Error(root.message ?: "Failed to load online profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = OnlineUiState.Loading
        )

    val friendRequestsState: StateFlow<OnlineUiState<List<FriendRequestDoc>>> =
        repository.observeFriendRequests(currentUserId)
            .map<List<FriendRequestDoc>, OnlineUiState<List<FriendRequestDoc>>> { OnlineUiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Friend requests observe error", root)
                emit(OnlineUiState.Error(root.message ?: "Failed to load friend requests"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = OnlineUiState.Loading
            )

    val matchesState: StateFlow<OnlineUiState<List<OnlineMatchDoc>>> =
        repository.observeMatches(currentUserId)
            .map<List<OnlineMatchDoc>, OnlineUiState<List<OnlineMatchDoc>>> { OnlineUiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Matches observe error", root)
                emit(OnlineUiState.Error(root.message ?: "Failed to load online matches"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = OnlineUiState.Loading
            )

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun initializeProfile(
        displayName: String,
        selectedCharacter: RunnerCharacter,
        highScore: Int,
        totalCoins: Int,
        totalRuns: Int
    ) {
        viewModelScope.launch {
            repository.ensureProfileInitialized(
                displayNameRaw = displayName,
                selectedCharacter = selectedCharacter,
                localHighScore = highScore,
                localCoins = totalCoins,
                localRuns = totalRuns
            )
        }
    }

    fun updateDisplayName(
        newName: String,
        selectedCharacter: RunnerCharacter,
        highScore: Int,
        totalCoins: Int,
        totalRuns: Int
    ) {
        val clean = newName.trim()
        if (clean.isBlank() || clean.length > 30) {
            _statusBanner.value = "Name must be 1 to 30 characters."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.syncStatsAndDirectory(
                displayNameRaw = clean,
                selectedCharacter = selectedCharacter,
                highScore = highScore,
                totalCoins = totalCoins,
                totalRuns = totalRuns
            )
            _isBusy.value = false
            _statusBanner.value = if (res.isSuccess) "Runner name updated!" else (res.exceptionOrNull()?.message ?: "Update failed")
        }
    }

    fun syncAfterRun(
        selectedCharacter: RunnerCharacter,
        highScore: Int,
        totalCoins: Int,
        totalRuns: Int,
        wonOnlineMatch: Boolean = false
    ) {
        val name = (profileState.value as? OnlineUiState.Success)?.data?.displayName ?: "Runner"
        viewModelScope.launch {
            repository.syncStatsAndDirectory(
                displayNameRaw = name,
                selectedCharacter = selectedCharacter,
                highScore = highScore,
                totalCoins = totalCoins,
                totalRuns = totalRuns,
                wonOnlineMatch = wonOnlineMatch
            )
        }
    }

    fun sendFriendRequest(targetGameUid: String) {
        val profile = (profileState.value as? OnlineUiState.Success)?.data
        if (profile == null) {
            _statusBanner.value = "Profile still loading. Please wait a moment."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.sendFriendRequestByGameUid(targetGameUid, profile)
            _isBusy.value = false
            _statusBanner.value = if (res.isSuccess) {
                "Friend request sent to ${res.getOrNull()}!"
            } else {
                res.exceptionOrNull()?.message ?: "Could not send friend request."
            }
        }
    }

    fun respondToRequest(requestId: String, accept: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.respondToFriendRequest(requestId, accept)
            _isBusy.value = false
            if (res.isSuccess) {
                _statusBanner.value = if (accept) "Friend request accepted! Tap RACE 2P to play together." else "Request declined."
            } else {
                _statusBanner.value = res.exceptionOrNull()?.message ?: "Action failed."
            }
        }
    }

    fun removeFriend(requestId: String) {
        viewModelScope.launch {
            repository.removeFriendOrRequest(requestId)
        }
    }

    fun inviteFriendTo2PRace(friendUid: String, friendName: String, myCharacter: RunnerCharacter) {
        val profile = (profileState.value as? OnlineUiState.Success)?.data ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createMatchInvite(profile, friendUid, friendName, myCharacter)
            _isBusy.value = false
            _statusBanner.value = if (res.isSuccess) {
                "2P Race invite sent to $friendName! Waiting for them to join..."
            } else {
                res.exceptionOrNull()?.message ?: "Could not start match."
            }
        }
    }

    fun acceptMatchInvite(matchId: String, myCharacter: RunnerCharacter) {
        val myName = (profileState.value as? OnlineUiState.Success)?.data?.displayName ?: "Runner"
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.joinWaitingMatch(matchId, myCharacter, myName)
            _isBusy.value = false
            if (res.isFailure) {
                _statusBanner.value = res.exceptionOrNull()?.message ?: "Failed to join 2P race."
            }
        }
    }

    fun cancelMatchInvite(matchId: String) {
        viewModelScope.launch {
            repository.cancelWaitingMatch(matchId)
        }
    }

    fun pushTick(
        match: OnlineMatchDoc,
        lane: Int,
        y: Float,
        score: Int,
        distance: Int,
        coins: Int,
        animName: String,
        alive: Boolean,
        character: RunnerCharacter
    ) {
        viewModelScope.launch {
            repository.pushMatchStateTick(
                match = match,
                myUid = currentUserId,
                lane = lane,
                y = y,
                score = score,
                distance = distance,
                coins = coins,
                animName = animName,
                alive = alive,
                character = character
            )
        }
    }

    private companion object {
        const val TAG = "OnlineVM"
    }
}
