package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.outlined.SwitchAccount
import com.example.data.auth.AuthMode
import com.example.domain.AppExperienceMode
import com.example.ui.HoodCalculatorUiState
import com.example.ui.HoodCalculatorViewModel
import com.example.ui.theme.LocalEngineeringColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SavedProjectsDialog(
    uiState: HoodCalculatorUiState,
    viewModel: HoodCalculatorViewModel,
    onDismiss: () -> Unit,
    onProjectLoadedOrCreated: () -> Unit = {}
) {
    var projectTitle by remember(uiState.input.projectName) {
        mutableStateOf(uiState.input.projectName.ifBlank { "Commercial Kitchen Project" })
    }
    val dateFmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale.US) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.FolderOpen, contentDescription = null) },
        title = { Text("Project File Manager") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = projectTitle,
                    onValueChange = { projectTitle = it },
                    label = { Text("Save Current Project As") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_save_project_name_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            viewModel.saveCurrentProject(projectTitle) {
                                onDismiss()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dialog_save_project_button")
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save")
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.newBlankProject()
                            onProjectLoadedOrCreated()
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dialog_new_project_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("New")
                    }
                }

                HorizontalDivider()

                Text(
                    text = "Saved Projects on Phone (${uiState.savedProjects.size})",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )

                if (uiState.savedProjects.isEmpty()) {
                    Text(
                        text = "No saved projects stored yet. Tap Save above to save your current engineering workspace.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        uiState.savedProjects.forEach { entity ->
                            val isActive = entity.id == uiState.activeSavedProjectId
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (isActive) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entity.projectName,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${entity.countryCode} • ${entity.facilitySector} • ${dateFmt.format(Date(entity.updatedAtEpochMs))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            viewModel.loadSavedProject(entity.id) {
                                                onProjectLoadedOrCreated()
                                                onDismiss()
                                            }
                                        },
                                        modifier = Modifier.testTag("load_project_${entity.id}")
                                    ) {
                                        Text("Load")
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteSavedProject(entity.id) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete saved project",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthAndAccessDialog(
    uiState: HoodCalculatorUiState,
    viewModel: HoodCalculatorViewModel,
    isOfflineSuperUnlocked: Boolean = false,
    onLogoutToWelcome: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val engColors = LocalEngineeringColors.current
    val session = uiState.authSession
    val showOfflineTab = isOfflineSuperUnlocked || session.isOfflineSuperMode

    var selectedAuthTab by remember(showOfflineTab) {
        mutableStateOf(if (showOfflineTab && (isOfflineSuperUnlocked || session.isOfflineSuperMode)) 1 else 0)
    }
    var superUsername by remember { mutableStateOf(uiState.offlineSuperUsername) }
    var superPin by remember { mutableStateOf("") }
    var newSuperUser by remember { mutableStateOf(uiState.offlineSuperUsername) }
    var newSuperPin by remember { mutableStateOf("") }
    var superError by remember { mutableStateOf<String?>(null) }

    var allowlistEmail by remember { mutableStateOf("") }
    var allowlistRole by remember { mutableStateOf(AppExperienceMode.CONSULTANT) }
    var allowlistActive by remember { mutableStateOf(true) }

    val badgeColor = when (session.mode) {
        AuthMode.ONLINE_ADMIN, AuthMode.OFFLINE_SUPER_USER -> engColors.pass
        AuthMode.ONLINE_ASSIGNED_USER -> if (session.canEnterWorkspace) engColors.pass else engColors.warn
        AuthMode.LOCAL_GUEST -> MaterialTheme.colorScheme.secondary
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.VerifiedUser, contentDescription = null) },
        title = { Text("Account & Owner Approvals") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = badgeColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, badgeColor)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${session.mode.label} • ${session.displayName}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = badgeColor
                        )
                        Text(
                            text = session.statusNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (showOfflineTab) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selectedAuthTab == 0,
                            onClick = { selectedAuthTab = 0 },
                            label = { Text("Online Account") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("auth_tab_online")
                        )
                        FilterChip(
                            selected = selectedAuthTab == 1,
                            onClick = { selectedAuthTab = 1 },
                            label = { Text("Offline Super-User") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("auth_tab_offline")
                        )
                    }
                }

                if (selectedAuthTab == 0 || !showOfflineTab) {
                    Text(
                        text = "Workspace Edition (USER / KEC vs CONSULTANT) is assigned online by the app owner (${session.assignedRole?.label ?: "Pending"}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (session.uid != null && session.mode != AuthMode.OFFLINE_SUPER_USER) {
                                    viewModel.switchUserOnline(context)
                                } else {
                                    viewModel.signInOnlineWithGoogle(context)
                                }
                            },
                            enabled = !uiState.isAuthLoading,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("auth_switch_user_button")
                        ) {
                            if (uiState.isAuthLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    imageVector = if (session.uid != null) Icons.Outlined.SwitchAccount else Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(if (session.uid != null && session.mode != AuthMode.OFFLINE_SUPER_USER) "Switch User" else "Google Sign-In")
                        }
                        if (session.mode != AuthMode.LOCAL_GUEST) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.logoutToWelcomeScreen {
                                        onDismiss()
                                        onLogoutToWelcome()
                                    }
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("auth_signout_button")
                            ) {
                                Icon(Icons.Outlined.Logout, contentDescription = "Logout", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Logout")
                            }
                        }
                    }

                    if (session.mode == AuthMode.ONLINE_ADMIN) {
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Pending Access Requests (${uiState.pendingAccessRequests.size})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            IconButton(
                                onClick = {
                                    viewModel.refreshPendingAccessRequests()
                                    viewModel.refreshAssignedUsersAllowlist()
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh requests and allowlist")
                            }
                        }

                        if (uiState.pendingAccessRequests.isEmpty()) {
                            Text(
                                text = "No pending user access requests.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            uiState.pendingAccessRequests.forEach { req ->
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, engColors.royalGold.copy(alpha = 0.5f))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${req.displayName} (${req.email})",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OutlinedButton(
                                                onClick = { viewModel.approveAccessRequest(req.email, AppExperienceMode.USER) },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("USER / KEC")
                                            }
                                            Button(
                                                onClick = { viewModel.approveAccessRequest(req.email, AppExperienceMode.CONSULTANT) },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Consultant")
                                            }
                                            TextButton(onClick = { viewModel.rejectAccessRequest(req.email) }) {
                                                Text("Reject", color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider()
                        Text(
                            text = "Admin Assigned-Users Allowlist",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )

                        OutlinedTextField(
                            value = allowlistEmail,
                            onValueChange = { allowlistEmail = it },
                            label = { Text("Assigned User Google Email") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("allowlist_email_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppExperienceMode.entries.forEach { role ->
                                FilterChip(
                                    selected = allowlistRole == role,
                                    onClick = { allowlistRole = role },
                                    label = { Text(role.shortLabel) }
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            Text("Active", style = MaterialTheme.typography.labelSmall)
                            Switch(checked = allowlistActive, onCheckedChange = { allowlistActive = it })
                        }
                        Button(
                            onClick = {
                                if (allowlistEmail.isNotBlank()) {
                                    viewModel.saveAssignedUser(allowlistEmail, allowlistRole, allowlistActive)
                                    allowlistEmail = ""
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("allowlist_save_button")
                        ) {
                            Text("Save / Update Assigned User")
                        }

                        uiState.assignedUsers.forEach { rec ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rec.email, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                                        Text(
                                            text = "${rec.assignedRole.shortLabel} • ${if (rec.active) "Active" else "Disabled"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (rec.active) engColors.pass else engColors.alert
                                        )
                                    }
                                    TextButton(
                                        onClick = { viewModel.saveAssignedUser(rec.email, rec.assignedRole, !rec.active) }
                                    ) {
                                        Text(if (rec.active) "Disable" else "Enable")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Offline Super-User works without internet and unlocks full Consultant engineering tools on this phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!uiState.hasCustomSuperPin) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = engColors.royalGoldSoft.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, engColors.royalGold)
                        ) {
                            Text(
                                text = "Default Super-User: ${uiState.offlineSuperUsername}  •  Default PIN: 2026 (update anytime after unlocking)",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = superUsername,
                        onValueChange = { superUsername = it; superError = null },
                        label = { Text("Super-User Username") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("super_user_username_input")
                    )
                    OutlinedTextField(
                        value = superPin,
                        onValueChange = { superPin = it; superError = null },
                        label = { Text("Super-User PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("super_user_pin_input")
                    )
                    if (superError != null) {
                        Text(
                            text = superError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Button(
                        onClick = {
                            viewModel.signInOfflineSuperUser(superUsername, superPin) { ok ->
                                if (ok) {
                                    superPin = ""
                                    superError = null
                                } else {
                                    superError = "Invalid Super-User username or PIN."
                                }
                            }
                        },
                        enabled = !uiState.isAuthLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("super_user_login_button")
                    ) {
                        Icon(Icons.Outlined.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Unlock Offline Super-User")
                    }

                    if (session.mode == AuthMode.OFFLINE_SUPER_USER) {
                        HorizontalDivider()
                        Text(
                            text = "Rotate Offline Super-User Credentials",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newSuperUser,
                                onValueChange = { newSuperUser = it },
                                label = { Text("New Username") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = newSuperPin,
                                onValueChange = { newSuperPin = it },
                                label = { Text("New PIN (≥4 chars)") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                if (newSuperPin.trim().length >= 4 && newSuperUser.trim().isNotBlank()) {
                                    viewModel.updateOfflineSuperCredentials(newSuperUser, newSuperPin)
                                    newSuperPin = ""
                                } else {
                                    superError = "New PIN must be at least 4 characters."
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Save New Offline Credentials")
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.logoutToWelcomeScreen {
                                    onDismiss()
                                    onLogoutToWelcome()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("offline_super_logout_button")
                        ) {
                            Icon(Icons.Outlined.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Logout to Welcome Screen")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}
