package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.SwitchAccount
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.auth.AccessApprovalStatus
import com.example.data.auth.AuthMode
import com.example.data.auth.AuthSession
import com.example.domain.CREATOR_BETA_LABEL
import com.example.ui.theme.LocalEngineeringColors

@Composable
fun CinematicSplashScreen(
    authSession: AuthSession = AuthSession(),
    isOfflineSuperUnlocked: Boolean = false,
    onUnlockOfflineSuper: () -> Unit = {},
    onGoogleSignIn: () -> Unit = {},
    onSwitchUser: () -> Unit = {},
    onOpenOfflineSuperDialog: () -> Unit = {},
    onLogout: () -> Unit = {},
    isAuthLoading: Boolean = false,
    authStatusMessage: String? = null,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val engColors = LocalEngineeringColors.current
    val logoScale = remember { Animatable(0.84f) }
    val contentAlpha = remember { Animatable(0f) }

    var logoTapCount by rememberSaveable { mutableIntStateOf(0) }

    val infiniteTransition = rememberInfiniteTransition(label = "royal_halo")
    val haloScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_scale"
    )

    LaunchedEffect(Unit) {
        logoScale.animateTo(1f, animationSpec = tween(700, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        contentAlpha.animateTo(1f, animationSpec = tween(600))
    }

    val backdropBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF071124),
            engColors.royalStart,
            engColors.royalEnd,
            Color(0xFF0A162E)
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backdropBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(260.dp)
                .scale(haloScale)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            engColors.royalGold.copy(alpha = 0.24f),
                            engColors.royalGold.copy(alpha = 0.07f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .alpha(contentAlpha.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // HoodFlow Crest (9 continuous taps silently unlock Offline Super-User)
            Box(
                modifier = Modifier
                    .scale(logoScale.value)
                    .size(106.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFFF8F5EE))
                    .border(
                        width = 2.2.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(engColors.royalGold, Color(0xFFF6E3AC), engColors.royalGold)
                        ),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        logoTapCount += 1
                        if (logoTapCount >= 9) {
                            logoTapCount = 0
                            onUnlockOfflineSuper()
                            onOpenOfflineSuperDialog()
                        }
                    }
                    .padding(5.dp)
                    .testTag("splash_logo_crest"),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.hoodflow_logo),
                    contentDescription = "HoodFlow Royal Engineering Crest",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(20.dp))
                )
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "HOODFLOW",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 4.sp,
                    fontSize = 30.sp
                ),
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = "COMMERCIAL KITCHEN VENTILATION & MEP SUITE",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.4.sp
                ),
                color = engColors.royalGold,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(18.dp))

            // Step 1: Owner-Approved Account Sign-In Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.08f),
                border = BorderStroke(
                    width = 1.2.dp,
                    color = if (authSession.isAuthorizedOnline || authSession.isOfflineSuperMode) {
                        engColors.pass
                    } else {
                        engColors.royalGold.copy(alpha = 0.55f)
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = when (authSession.approvalStatus) {
                                AccessApprovalStatus.APPROVED,
                                AccessApprovalStatus.ADMIN,
                                AccessApprovalStatus.OFFLINE_SUPER -> Icons.Outlined.CheckCircle
                                AccessApprovalStatus.PENDING_APPROVAL -> Icons.Outlined.HourglassTop
                                AccessApprovalStatus.UNAUTHENTICATED -> Icons.Outlined.VerifiedUser
                            },
                            contentDescription = null,
                            tint = when (authSession.approvalStatus) {
                                AccessApprovalStatus.APPROVED,
                                AccessApprovalStatus.ADMIN,
                                AccessApprovalStatus.OFFLINE_SUPER -> engColors.pass
                                AccessApprovalStatus.PENDING_APPROVAL -> engColors.warn
                                AccessApprovalStatus.UNAUTHENTICATED -> engColors.royalGold
                            },
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "USER / KEC & CONSULTANT LOGIN",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = engColors.royalGold
                            )
                            Text(
                                text = "${authSession.approvalStatus.label} • ${authSession.displayName}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }

                    Text(
                        text = if (authSession.isAuthorizedOnline && authSession.assignedRole != null) {
                            "Owner-Assigned Access Edition: ${authSession.assignedRole.label}"
                        } else {
                            authSession.statusNote
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.84f)
                    )

                    if (authSession.mode == AuthMode.LOCAL_GUEST) {
                        Button(
                            onClick = {
                                logoTapCount = 0
                                onGoogleSignIn()
                            },
                            enabled = !isAuthLoading,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF0B162C)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("splash_google_signin_button")
                        ) {
                            if (isAuthLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Outlined.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Sign In with Google",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    } else if (!authSession.isOfflineSuperMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    logoTapCount = 0
                                    onSwitchUser()
                                },
                                enabled = !isAuthLoading,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, engColors.royalGold.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("splash_switch_user_button")
                            ) {
                                Icon(Icons.Outlined.SwitchAccount, contentDescription = null, tint = engColors.royalGold, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Switch User", color = Color.White)
                            }
                            if (authSession.mode == AuthMode.ONLINE_ADMIN) {
                                OutlinedButton(
                                    onClick = {
                                        logoTapCount = 0
                                        onOpenOfflineSuperDialog()
                                    },
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("splash_admin_manage_button")
                                ) {
                                    Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = engColors.royalGold, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Approvals", color = Color.White)
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    logoTapCount = 0
                                    onLogout()
                                },
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("splash_logout_button")
                            ) {
                                Icon(Icons.Outlined.Logout, contentDescription = "Logout", tint = Color.White, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
            }

            // Hidden Offline Super-User Portal — rendered ONLY after 9 continuous taps on the HoodFlow logo
            if (isOfflineSuperUnlocked || authSession.isOfflineSuperMode) {
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        logoTapCount = 0
                        onOpenOfflineSuperDialog()
                    },
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.2.dp, engColors.royalGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("splash_offline_super_button")
                ) {
                    Icon(Icons.Outlined.LockOpen, contentDescription = null, tint = engColors.royalGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (authSession.isOfflineSuperMode) {
                            "Offline Super-User Unlocked (${authSession.displayName})"
                        } else {
                            "Open Offline Super-User Login"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = engColors.royalGold
                    )
                }
            }

            if (!authStatusMessage.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = authStatusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = engColors.royalGold,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(14.dp))

            // Mandatory Auth Gate Enter Button — locked until login & owner approval
            Button(
                onClick = {
                    logoTapCount = 0
                    onFinished()
                },
                enabled = authSession.canEnterWorkspace,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = engColors.royalGold,
                    contentColor = Color(0xFF0B162C),
                    disabledContainerColor = Color.White.copy(alpha = 0.14f),
                    disabledContentColor = Color.White.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("splash_enter_workspace_button")
            ) {
                val enterLabel = when {
                    authSession.isOfflineSuperMode -> "Enter Offline Super-User Suite"
                    authSession.canEnterWorkspace -> "Enter ${authSession.assignedRole?.shortLabel ?: "Approved"} Workspace"
                    authSession.approvalStatus == AccessApprovalStatus.PENDING_APPROVAL -> "Awaiting Owner Approval to Enter"
                    else -> "Sign In to Enter Workspace"
                }
                Text(
                    text = enterLabel,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = "Enter HoodFlow",
                    modifier = Modifier.size(18.dp)
                )
            }

            if (authSession.isOfflineSuperMode) {
                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = {
                        logoTapCount = 0
                        onLogout()
                    },
                    modifier = Modifier.testTag("splash_offline_logout_button")
                ) {
                    Text("Sign Out Offline Super-User", color = Color.White.copy(alpha = 0.78f))
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = "$CREATOR_BETA_LABEL • Local Phone Database + Cloud Verification",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.68f),
                textAlign = TextAlign.Center
            )
        }
    }
}
