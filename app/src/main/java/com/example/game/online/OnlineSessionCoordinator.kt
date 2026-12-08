package com.example.game.online

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.model.GameScreen
import com.example.game.model.GameUiState
import com.example.game.model.RunnerCharacter
import com.example.game.ui.RunnerViewModel
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.delay

/**
 * Coordinates an authenticated Firebase session with the live 3D/10D GameSimulation.
 * Only mounted inside `key(user.uid)` when `currentUser != null`.
 */
@Composable
fun OnlineSessionCoordinator(
    user: FirebaseUser,
    runnerViewModel: RunnerViewModel,
    onlineViewModel: OnlineViewModel,
    uiState: GameUiState
) {
    val matchesState by onlineViewModel.matchesState.collectAsStateWithLifecycle()
    var activeLaunchedMatchId by remember { mutableStateOf<String?>(null) }
    var lastReportedMatchResultId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(user.uid) {
        onlineViewModel.initializeProfile(
            displayName = user.displayName ?: "SuperRunner",
            selectedCharacter = uiState.selectedCharacter,
            highScore = uiState.highScore,
            totalCoins = uiState.totalCoins,
            totalRuns = uiState.totalRuns
        )
    }

    val matches = (matchesState as? OnlineUiState.Success)?.data.orEmpty()
    val racingMatch = matches.firstOrNull { it.status == "RACING" }
    val currentMatch = matches.firstOrNull { it.id == activeLaunchedMatchId } ?: racingMatch

    // Auto-start 2P synchronized run when any invited/accepted match enters RACING
    LaunchedEffect(racingMatch?.id, racingMatch?.status) {
        if (racingMatch != null && activeLaunchedMatchId != racingMatch.id) {
            activeLaunchedMatchId = racingMatch.id
            lastReportedMatchResultId = null
            val isHost = racingMatch.hostUid == user.uid
            val rivalName = if (isHost) racingMatch.guestName else racingMatch.hostName
            val rivalCharName = if (isHost) racingMatch.guestCharacter else racingMatch.hostCharacter
            val rivalChar = RunnerCharacter.entries.firstOrNull { it.name == rivalCharName } ?: RunnerCharacter.GOJO
            runnerViewModel.startOnlineMatchRun(
                matchId = racingMatch.id,
                seed = racingMatch.seed.toInt(),
                rivalName = rivalName,
                rivalCharacter = rivalChar
            )
        }
    }

    // Mirror remote rival position, animation, score & match finish into local simulation + HUD
    LaunchedEffect(currentMatch, uiState.isOnlineMatch) {
        val match = currentMatch ?: return@LaunchedEffect
        val isHost = match.hostUid == user.uid
        val rivalName = if (isHost) match.guestName else match.hostName
        val rivalCharName = if (isHost) match.guestCharacter else match.hostCharacter
        val rivalChar = RunnerCharacter.entries.firstOrNull { it.name == rivalCharName } ?: RunnerCharacter.GOJO
        val rivalLane = (if (isHost) match.guestLane else match.hostLane).toInt()
        val rivalY = (if (isHost) match.guestY else match.hostY).toFloat()
        val rivalDist = (if (isHost) match.guestDistance else match.hostDistance).toInt()
        val rivalScore = (if (isHost) match.guestScore else match.hostScore).toInt()
        val rivalAnim = if (isHost) match.guestAnim else match.hostAnim
        val rivalAlive = if (isHost) match.guestAlive else match.hostAlive

        if (uiState.isOnlineMatch) {
            runnerViewModel.updateOnlineRivalState(
                matchId = match.id,
                rivalName = rivalName,
                rivalCharacter = rivalChar,
                lane = rivalLane,
                y = rivalY,
                score = rivalScore,
                distanceMeters = rivalDist,
                animName = rivalAnim,
                alive = rivalAlive,
                matchFinished = match.status == "FINISHED",
                isWinner = if (match.status == "FINISHED" && match.winnerUid != null) match.winnerUid == user.uid else null
            )
        }

        if (match.status == "FINISHED" && lastReportedMatchResultId != match.id) {
            lastReportedMatchResultId = match.id
            val won = match.winnerUid == user.uid
            onlineViewModel.syncAfterRun(
                selectedCharacter = uiState.selectedCharacter,
                highScore = uiState.highScore,
                totalCoins = uiState.totalCoins,
                totalRuns = uiState.totalRuns,
                wonOnlineMatch = won
            )
        }
    }

    // Stream local runner state every ~250ms while racing online
    LaunchedEffect(uiState.screen, uiState.isOnlineMatch, currentMatch?.id) {
        val match = currentMatch ?: return@LaunchedEffect
        if (!uiState.isOnlineMatch || match.status != "RACING") return@LaunchedEffect
        if (uiState.screen == GameScreen.PLAYING) {
            while (true) {
                val sim = runnerViewModel.simulation
                onlineViewModel.pushTick(
                    match = match,
                    lane = sim.playerLane,
                    y = sim.playerY,
                    score = sim.scoreFloat.toInt(),
                    distance = sim.distanceFloat.toInt(),
                    coins = sim.runCoins,
                    animName = sim.currentRunnerAnimState().name,
                    alive = true,
                    character = uiState.selectedCharacter
                )
                delay(250L)
            }
        } else if (uiState.screen == GameScreen.GAME_OVER) {
            val sim = runnerViewModel.simulation
            onlineViewModel.pushTick(
                match = match,
                lane = sim.playerLane,
                y = sim.playerY,
                score = uiState.score,
                distance = uiState.distanceMeters,
                coins = uiState.runCoins,
                animName = "FALLING_CAUGHT",
                alive = false,
                character = uiState.selectedCharacter
            )
        }
    }

    // Sync solo/offline run progress to cloud profile on Game Over
    LaunchedEffect(uiState.screen, uiState.totalRuns) {
        if (uiState.screen == GameScreen.GAME_OVER && !uiState.isOnlineMatch) {
            onlineViewModel.syncAfterRun(
                selectedCharacter = uiState.selectedCharacter,
                highScore = uiState.highScore,
                totalCoins = uiState.totalCoins,
                totalRuns = uiState.totalRuns,
                wonOnlineMatch = false
            )
        }
    }

    // Reset launch tracking when returning to menu or online hub
    LaunchedEffect(uiState.screen, uiState.isOnlineMatch) {
        if (!uiState.isOnlineMatch && (uiState.screen == GameScreen.MAIN_MENU || uiState.screen == GameScreen.ONLINE_HUB)) {
            val prevMatch = currentMatch
            if (prevMatch != null && prevMatch.status == "RACING" && activeLaunchedMatchId == prevMatch.id) {
                val sim = runnerViewModel.simulation
                onlineViewModel.pushTick(
                    match = prevMatch,
                    lane = sim.playerLane,
                    y = sim.playerY,
                    score = uiState.score,
                    distance = uiState.distanceMeters,
                    coins = uiState.runCoins,
                    animName = "FALLING_CAUGHT",
                    alive = false,
                    character = uiState.selectedCharacter
                )
            }
            activeLaunchedMatchId = null
        }
    }
}
