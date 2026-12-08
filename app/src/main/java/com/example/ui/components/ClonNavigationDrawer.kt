package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.ConversationEntity
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.LocalNexColors
import com.example.ui.theme.NexError
import com.google.firebase.auth.FirebaseUser

@Composable
fun ClonNavigationDrawer(
    conversations: List<ConversationEntity>,
    activeConversationId: String?,
    isTemporaryChat: Boolean,
    currentUser: FirebaseUser?,
    userPhotoUrl: String,
    onClose: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onToggleTemporaryChat: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onRenameConversation: (String, String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onOpenAccount: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current
    val accent = nexColors.accentPreset.primary

    var searchQuery by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<ConversationEntity?>(null) }
    var renameInput by remember { mutableStateOf("") }

    val filteredConversations = remember(conversations, searchQuery) {
        if (searchQuery.isBlank()) conversations
        else conversations.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.preview.contains(searchQuery, ignoreCase = true)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x5A000000))
            .clickable(onClick = onClose)
    ) {
        Surface(
            shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
            color = nexColors.bgTop,
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.82f)
                .widthIn(max = 340.dp)
                .clickable(enabled = true, onClick = {}) // consume scrim clicks
                .testTag("clon_navigation_drawer")
        ) {
            ClonWaveBackground {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    // Close button row top-right matching Reference Image 10
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ClonAiLogoMark(size = 28.dp, glowEnabled = false)
                            ClonAiWordmark(fontSize = 23.sp)
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .testTag("drawer_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.cancelAction,
                                tint = nexColors.textPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Search chats pill
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = nexColors.peachCircle.copy(alpha = if (nexColors.isDark) 0.55f else 0.72f),
                        border = BorderStroke(0.6.dp, nexColors.glassBorderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = strings.searchChatsPlaceholder,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                        color = nexColors.textSecondary
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 14.sp,
                                        color = nexColors.textPrimary
                                    ),
                                    cursorBrush = SolidColor(accent),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("drawer_search_input")
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = strings.cancelAction,
                                    tint = nexColors.textSecondary,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { searchQuery = "" }
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = strings.searchChatsPlaceholder,
                                    tint = nexColors.textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Primary Navigation Rows: Projects, Library, Bookmarks
                    DrawerNavRow(
                        icon = Icons.Outlined.Folder,
                        label = strings.drawerProjects,
                        onClick = {
                            onClose()
                            onOpenProjects()
                        },
                        testTag = "drawer_projects_btn"
                    )
                    Spacer(Modifier.height(6.dp))
                    DrawerNavRow(
                        icon = Icons.Outlined.GridView,
                        label = strings.drawerLibrary,
                        onClick = {
                            onClose()
                            onOpenLibrary()
                        },
                        testTag = "drawer_library_btn"
                    )
                    Spacer(Modifier.height(6.dp))
                    DrawerNavRow(
                        icon = Icons.Outlined.BookmarkBorder,
                        label = strings.drawerBookmarks,
                        onClick = {
                            onClose()
                            onOpenBookmarks()
                        },
                        testTag = "drawer_bookmarks_btn"
                    )

                    Spacer(Modifier.height(18.dp))

                    // Recent chats header + temp chat / history toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.drawerRecentChats,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = nexColors.textPrimary
                        )
                        IconButton(
                            onClick = {
                                onToggleTemporaryChat()
                                onClose()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(36.dp)
                                .testTag("drawer_temp_chat_btn")
                        ) {
                            Icon(
                                imageVector = if (isTemporaryChat) Icons.Rounded.VisibilityOff else Icons.Rounded.History,
                                contentDescription = strings.temporaryChat,
                                tint = if (isTemporaryChat) accent else nexColors.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    // Recent chats list
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (filteredConversations.isEmpty()) {
                            item {
                                Text(
                                    text = if (searchQuery.isBlank()) "No recent chats yet" else "No matching chats",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = nexColors.textMuted,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                                )
                            }
                        } else {
                            items(filteredConversations, key = { it.id }) { conv ->
                                val isActive = conv.id == activeConversationId && !isTemporaryChat
                                Surface(
                                    onClick = {
                                        onSelectConversation(conv.id)
                                        onClose()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isActive) nexColors.peachCircle else Color.Transparent,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = conv.title.ifBlank { strings.newChat },
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 14.sp,
                                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal
                                            ),
                                            color = if (isActive) accent else nexColors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                renameInput = conv.title
                                                renameTarget = conv
                                            },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Edit,
                                                contentDescription = strings.rename,
                                                tint = nexColors.textMuted,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteConversation(conv.id) },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = strings.delete,
                                                tint = nexColors.textMuted,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        color = nexColors.glassBorderSubtle.copy(alpha = 0.65f),
                        thickness = 0.7.dp
                    )
                    Spacer(Modifier.height(10.dp))

                    // Sticky bottom bar: Account avatar button + Settings peach button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val photo = currentUser?.photoUrl?.toString()?.takeIf { it.isNotBlank() }
                            ?: userPhotoUrl.takeIf { it.isNotBlank() }
                        Surface(
                            onClick = {
                                onClose()
                                onOpenAccount()
                            },
                            shape = CircleShape,
                            color = nexColors.glassFill,
                            border = BorderStroke(1.2.dp, nexColors.textPrimary.copy(alpha = 0.72f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .testTag("drawer_account_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (photo != null) {
                                    AsyncImage(
                                        model = photo,
                                        contentDescription = strings.accountTitle,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.PersonOutline,
                                        contentDescription = strings.accountTitle,
                                        tint = nexColors.textPrimary,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }

                        PeachCircleIconButton(
                            onClick = {
                                onClose()
                                onOpenSettings()
                            },
                            icon = Icons.Outlined.Settings,
                            contentDescription = strings.settingsTitle,
                            size = 42.dp,
                            iconSize = 21.dp,
                            testTag = "drawer_settings_btn"
                        )
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = nexColors.glassFill,
            titleContentColor = nexColors.textPrimary,
            title = { Text(strings.rename) },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (renameInput.isNotBlank()) {
                            onRenameConversation(target.id, renameInput.trim())
                        }
                        renameTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White)
                ) {
                    Text(strings.saveKey)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text(strings.cancelAction, color = nexColors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun DrawerNavRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    val nexColors = LocalNexColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp, horizontal = 2.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PeachCircleIcon(
            icon = icon,
            contentDescription = label,
            size = 42.dp,
            iconSize = 20.dp
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Medium
            ),
            color = nexColors.textPrimary
        )
    }
}
