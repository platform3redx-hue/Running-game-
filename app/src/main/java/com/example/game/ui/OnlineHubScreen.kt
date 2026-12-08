package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.model.GameUiState
import com.example.game.online.FriendRequestDoc
import com.example.game.online.GameUidGenerator
import com.example.game.online.GoogleAuthHelper
import com.example.game.online.OnlineMatchDoc
import com.example.game.online.OnlineUiState
import com.example.game.online.OnlineViewModel
import com.example.game.online.UserProfile
import com.example.ui.theme.ArcadeCoral
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldBoost
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RunnerNavy
import com.example.ui.theme.RunnerNavyCard
import com.example.ui.theme.RunnerNavySurface
import com.example.ui.theme.SoftIce
import com.example.ui.theme.TurboGold
import com.example.ui.theme.VioletSpark
import com.google.firebase.auth.FirebaseUser

@Composable
fun OnlineHubScreen(
    uiState: GameUiState,
    currentUser: FirebaseUser?,
    onlineViewModel: OnlineViewModel?,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var authBusy by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RunnerNavy.copy(alpha = 0.78f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RoundIconControlButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        testTag = "online_back_button"
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "ONLINE SQUAD & 2P RACE",
                            style = MaterialTheme.typography.headlineMedium,
                            color = PureWhite
                        )
                        Text(
                            text = "Unique Player UID • Friends • Real-Time 10D Race",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                    }
                }

                if (currentUser != null) {
                    RoundIconControlButton(
                        icon = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "Sign Out",
                        tint = ArcadeCoral,
                        onClick = {
                            GoogleAuthHelper.signOut(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope
                            )
                        },
                        testTag = "online_sign_out_button"
                    )
                }
            }

            if (currentUser == null || onlineViewModel == null) {
                UnauthenticatedOnlineCard(
                    isBusy = authBusy,
                    errorMessage = authError,
                    onSignInClick = {
                        authBusy = true
                        authError = null
                        GoogleAuthHelper.onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = { authBusy = false },
                            onAuthError = { msg ->
                                authBusy = false
                                authError = msg
                            },
                            onAuthCancelled = { authBusy = false },
                            scope = scope
                        )
                    }
                )
            } else {
                AuthenticatedOnlineContent(
                    uiState = uiState,
                    currentUser = currentUser,
                    onlineViewModel = onlineViewModel
                )
            }
        }
    }
}

@Composable
private fun UnauthenticatedOnlineCard(
    isBusy: Boolean,
    errorMessage: String?,
    onSignInClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = RunnerNavySurface.copy(alpha = 0.94f),
        border = BorderStroke(1.5.dp, ElectricCyan.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("online_signin_card")
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(ElectricCyan.copy(alpha = 0.16f))
                    .border(1.5.dp, ElectricCyan, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(34.dp)
                )
            }

            Text(
                text = "JOIN ONLINE 10D ARENA",
                style = MaterialTheme.typography.displaySmall,
                color = TurboGold
            )

            Text(
                text = "Sign in with Google to unlock your unique Player UID, send friend requests by UID, and race 2 players live on the same 3D/10D railway track!",
                style = MaterialTheme.typography.bodyMedium,
                color = SoftIce
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(RunnerNavyCard)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("• Every player receives a unique Shareable UID (e.g. SR7K9M2X4P)", style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                Text("• Send & accept Friend Requests directly via UID", style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                Text("• Invite friends to a live 2-Player Online Race", style = MaterialTheme.typography.bodyMedium, color = PureWhite)
            }

            if (errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ArcadeCoral.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, ArcadeCoral)
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureWhite,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (isBusy) {
                CircularProgressIndicator(color = TurboGold)
            } else {
                ArcadeGradientButton(
                    text = "SIGN IN WITH GOOGLE",
                    icon = Icons.Rounded.Public,
                    gradientColors = listOf(TurboGold, Color(0xFFFF8F00)),
                    contentColor = RunnerNavy,
                    onClick = onSignInClick,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "google_sign_in_button"
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedOnlineContent(
    uiState: GameUiState,
    currentUser: FirebaseUser,
    onlineViewModel: OnlineViewModel
) {
    val profileState by onlineViewModel.profileState.collectAsStateWithLifecycle()
    val requestsState by onlineViewModel.friendRequestsState.collectAsStateWithLifecycle()
    val matchesState by onlineViewModel.matchesState.collectAsStateWithLifecycle()
    val banner by onlineViewModel.statusBanner.collectAsStateWithLifecycle()
    val isBusy by onlineViewModel.isBusy.collectAsStateWithLifecycle()

    val clipboard = LocalClipboardManager.current
    var uidInput by remember { mutableStateOf("") }
    var copiedNotice by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }

    val myProfile = (profileState as? OnlineUiState.Success)?.data
    val displayGameUid = myProfile?.gameUid?.takeIf { it.isNotBlank() }
        ?: GameUidGenerator.fromFirebaseUid(currentUser.uid)
    val displayName = myProfile?.displayName?.takeIf { it.isNotBlank() }
        ?: currentUser.displayName
        ?: "SuperRunner"

    if (banner != null) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ElectricCyan.copy(alpha = 0.16f),
            border = BorderStroke(1.2.dp, ElectricCyan),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = banner ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureWhite,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onlineViewModel::clearBanner,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = PureWhite)
                }
            }
        }
    }

    // 1. My Unique Player UID Card
    MyPlayerUidCard(
        profile = myProfile,
        displayName = displayName,
        gameUid = displayGameUid,
        copiedNotice = copiedNotice,
        onCopyUid = {
            clipboard.setText(AnnotatedString(displayGameUid))
            copiedNotice = true
        },
        onEditName = { showRenameDialog = true }
    )

    // 2. Active 2-Player Match Invites
    when (val mState = matchesState) {
        is OnlineUiState.Success -> {
            val waitingMatches = mState.data.filter { it.status == "WAITING" }
            if (waitingMatches.isNotEmpty()) {
                WaitingMatchesCard(
                    matches = waitingMatches,
                    myUid = currentUser.uid,
                    isBusy = isBusy,
                    onAcceptMatch = { matchId ->
                        onlineViewModel.acceptMatchInvite(matchId, uiState.selectedCharacter)
                    },
                    onCancelMatch = onlineViewModel::cancelMatchInvite
                )
            }
        }
        is OnlineUiState.Error -> ErrorBannerCard(mState.message)
        OnlineUiState.Loading -> Unit
    }

    // 3. Add Friend by Unique UID
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = RunnerNavySurface.copy(alpha = 0.94f),
        border = BorderStroke(1.2.dp, VioletSpark.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = VioletSpark)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "ADD FRIEND BY PLAYER UID",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = PureWhite
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = uidInput,
                    onValueChange = { uidInput = it.uppercase().take(16) },
                    singleLine = true,
                    placeholder = { Text("Enter UID e.g. SR7K9M2X4P", color = MutedSlate) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = MutedSlate
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("friend_uid_input")
                )
                Button(
                    onClick = {
                        onlineViewModel.sendFriendRequest(uidInput)
                        uidInput = ""
                    },
                    enabled = !isBusy && uidInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TurboGold,
                        contentColor = RunnerNavy
                    ),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("send_friend_request_button")
                ) {
                    Text("ADD", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }

    // 4. Friend Requests & Accepted Friends Squad
    when (val reqState = requestsState) {
        is OnlineUiState.Loading -> {
            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ElectricCyan)
            }
        }
        is OnlineUiState.Error -> ErrorBannerCard(reqState.message)
        is OnlineUiState.Success -> {
            val incoming = reqState.data.filter { it.status == "PENDING" && it.toUid == currentUser.uid }
            val outgoing = reqState.data.filter { it.status == "PENDING" && it.fromUid == currentUser.uid }
            val friends = reqState.data.filter { it.status == "ACCEPTED" }

            if (incoming.isNotEmpty()) {
                IncomingRequestsCard(
                    requests = incoming,
                    isBusy = isBusy,
                    onRespond = onlineViewModel::respondToRequest
                )
            }

            if (outgoing.isNotEmpty()) {
                OutgoingRequestsCard(
                    requests = outgoing,
                    onCancel = onlineViewModel::removeFriend
                )
            }

            FriendsSquadCard(
                friends = friends,
                myUid = currentUser.uid,
                isBusy = isBusy,
                onInvite2P = { friendUid, friendName ->
                    onlineViewModel.inviteFriendTo2PRace(friendUid, friendName, uiState.selectedCharacter)
                },
                onRemoveFriend = onlineViewModel::removeFriend
            )
        }
    }

    if (showRenameDialog) {
        var newName by remember(displayName) { mutableStateOf(displayName) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Change Runner Name") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it.take(30) },
                    singleLine = true,
                    label = { Text("Display Name") }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onlineViewModel.updateDisplayName(
                            newName = newName,
                            selectedCharacter = uiState.selectedCharacter,
                            highScore = uiState.highScore,
                            totalCoins = uiState.totalCoins,
                            totalRuns = uiState.totalRuns
                        )
                        showRenameDialog = false
                    }
                ) {
                    Text("Save", color = ElectricCyan)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun MyPlayerUidCard(
    profile: UserProfile?,
    displayName: String,
    gameUid: String,
    copiedNotice: Boolean,
    onCopyUid: () -> Unit,
    onEditName: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = RunnerNavySurface.copy(alpha = 0.94f),
        border = BorderStroke(1.5.dp, ElectricCyan.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("my_player_uid_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("PLAYER PROFILE", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onEditName, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit Runner Name", tint = SoftIce)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = RunnerNavyCard,
                border = BorderStroke(1.dp, TurboGold.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("UNIQUE GAME UID", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                        Text(
                            text = gameUid,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = TurboGold,
                            modifier = Modifier.testTag("my_game_uid_text")
                        )
                    }
                    OutlinedButton(
                        onClick = onCopyUid,
                        border = BorderStroke(1.dp, ElectricCyan),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                        modifier = Modifier.height(48.dp).testTag("copy_uid_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy UID", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (copiedNotice) "COPIED" else "COPY UID")
                    }
                }
            }

            if (profile != null) {
                Text(
                    text = "Best Score: ${profile.highScore}  •  2P Wins: ${profile.wins}  •  Coins: ${profile.totalCoins}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftIce
                )
            }
        }
    }
}

@Composable
private fun WaitingMatchesCard(
    matches: List<OnlineMatchDoc>,
    myUid: String,
    isBusy: Boolean,
    onAcceptMatch: (String) -> Unit,
    onCancelMatch: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = RunnerNavySurface.copy(alpha = 0.94f),
        border = BorderStroke(1.5.dp, TurboGold),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.FlashOn, contentDescription = null, tint = TurboGold)
                Spacer(Modifier.width(8.dp))
                Text("2P ONLINE RACE INVITES", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TurboGold)
            }
            matches.forEach { match ->
                val isHost = match.hostUid == myUid
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RunnerNavyCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isHost) "Waiting for ${match.guestName}..." else "${match.hostName} challenged you!",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite
                            )
                            Text(
                                text = "Same 10D track seed • ${if (isHost) "Ready on standby" else "Tap JOIN to race live!"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SoftIce
                            )
                        }
                        if (isHost) {
                            OutlinedButton(
                                onClick = { onCancelMatch(match.id) },
                                enabled = !isBusy,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("CANCEL", color = ArcadeCoral)
                            }
                        } else {
                            Button(
                                onClick = { onAcceptMatch(match.id) },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldBoost, contentColor = RunnerNavy),
                                modifier = Modifier.height(48.dp).testTag("join_2p_race_button")
                            ) {
                                Text("JOIN RACE", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IncomingRequestsCard(
    requests: List<FriendRequestDoc>,
    isBusy: Boolean,
    onRespond: (String, Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = RunnerNavySurface.copy(alpha = 0.94f),
        border = BorderStroke(1.2.dp, EmeraldBoost.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("INCOMING FRIEND REQUESTS", style = MaterialTheme.typography.labelSmall, color = EmeraldBoost)
            requests.forEach { req ->
                Surface(shape = RoundedCornerShape(14.dp), color = RunnerNavyCard, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(req.fromName, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text("UID: ${req.fromGameUid}", style = MaterialTheme.typography.labelSmall, color = TurboGold)
                        }
                        IconButton(
                            onClick = { onRespond(req.id, true) },
                            enabled = !isBusy,
                            modifier = Modifier.size(48.dp).testTag("accept_friend_button")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = "Accept", tint = EmeraldBoost)
                        }
                        IconButton(
                            onClick = { onRespond(req.id, false) },
                            enabled = !isBusy,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Decline", tint = ArcadeCoral)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OutgoingRequestsCard(
    requests: List<FriendRequestDoc>,
    onCancel: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = RunnerNavySurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.16f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("SENT REQUESTS (PENDING)", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
            requests.forEach { req ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${req.toName} (${req.toGameUid})", style = MaterialTheme.typography.bodyMedium, color = SoftIce)
                    TextButton(onClick = { onCancel(req.id) }, modifier = Modifier.height(48.dp)) {
                        Text("Cancel", color = ArcadeCoral)
                    }
                }
            }
        }
    }
}

@Composable
private fun FriendsSquadCard(
    friends: List<FriendRequestDoc>,
    myUid: String,
    isBusy: Boolean,
    onInvite2P: (String, String) -> Unit,
    onRemoveFriend: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = RunnerNavySurface.copy(alpha = 0.94f),
        border = BorderStroke(1.2.dp, ElectricCyan.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Groups, contentDescription = null, tint = ElectricCyan)
                Spacer(Modifier.width(8.dp))
                Text("FRIENDS SQUAD (${friends.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PureWhite)
            }
            if (friends.isEmpty()) {
                Text(
                    text = "No friends added yet. Share your UID above or enter a friend's UID to invite them for a live 2-Player Online Race!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSlate
                )
            } else {
                friends.forEach { fr ->
                    val isSender = fr.fromUid == myUid
                    val friendUid = if (isSender) fr.toUid else fr.fromUid
                    val friendName = if (isSender) fr.toName else fr.fromName
                    val friendGameUid = if (isSender) fr.toGameUid else fr.fromGameUid
                    Surface(shape = RoundedCornerShape(14.dp), color = RunnerNavyCard, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(friendName, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                Text("UID: $friendGameUid", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                            }
                            Button(
                                onClick = { onInvite2P(friendUid, friendName) },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = TurboGold, contentColor = RunnerNavy),
                                modifier = Modifier.height(48.dp).testTag("invite_2p_button")
                            ) {
                                Icon(Icons.Rounded.SportsEsports, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("RACE 2P", fontWeight = FontWeight.ExtraBold)
                            }
                            IconButton(
                                onClick = { onRemoveFriend(fr.id) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove Friend", tint = MutedSlate)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorBannerCard(message: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ArcadeCoral.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, ArcadeCoral),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = PureWhite,
            modifier = Modifier.padding(14.dp)
        )
    }
}
