package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.local.ConversationEntity
import com.example.data.local.SavedResponseEntity
import com.example.ui.components.ClonWaveBackground
import com.example.ui.components.PeachCircleIconButton
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.LocalNexColors
import com.example.ui.theme.NexError
import java.io.File

@Composable
fun BookmarksScreen(
    savedResponses: List<SavedResponseEntity>,
    onBack: () -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onSpeakBookmark: (String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    ClonWaveBackground(modifier = Modifier.testTag("bookmarks_screen")) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ClonSettingsBackHeader(title = strings.drawerBookmarks, onBack = onBack)
            if (savedResponses.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkBorder,
                            contentDescription = null,
                            tint = nexColors.accentPreset.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "No bookmarks yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = nexColors.textPrimary
                        )
                        Text(
                            text = "Tap the bookmark icon on any assistant reply to save it here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = nexColors.textSecondary
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(savedResponses, key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = nexColors.glassFill,
                            border = BorderStroke(1.dp, nexColors.glassBorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = item.title.ifBlank { "Saved Reply" },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = nexColors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = item.modelId,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = nexColors.accentPreset.primary
                                    )
                                }
                                Text(
                                    text = item.content,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = nexColors.textSecondary,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(onClick = { clipboard.setText(AnnotatedString(item.content)) }) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = strings.copyAction, tint = nexColors.textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onSpeakBookmark(item.id, item.content) }) {
                                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Read aloud", tint = nexColors.textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, item.content)
                                        }
                                        context.startActivity(Intent.createChooser(share, item.title))
                                    }) {
                                        Icon(Icons.Outlined.Share, contentDescription = strings.shareFileLabel, tint = nexColors.textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onDeleteBookmark(item.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.delete, tint = NexError, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LibraryScreen(
    conversations: List<ConversationEntity>,
    onBack: () -> Unit,
    onCreateNewImage: () -> Unit
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current
    val context = LocalContext.current
    val accent = nexColors.accentPreset.primary
    var zoomedImage by remember { mutableStateOf<File?>(null) }
    var refreshTrigger by remember { mutableStateOf(0) }

    val generatedFiles = remember(conversations, refreshTrigger) {
        val genDir = File(context.filesDir, "generated_images")
        val cache = context.cacheDir
        val collected = buildList {
            genDir.listFiles()?.let { addAll(it) }
            cache?.listFiles()?.let { addAll(it) }
        }.filter { file ->
            file.isFile && (file.extension.lowercase() in setOf("png", "jpg", "jpeg", "webp"))
        }.distinctBy { it.absolutePath }
            .sortedByDescending { it.lastModified() }
        collected
    }

    ClonWaveBackground(modifier = Modifier.testTag("library_screen")) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ClonSettingsBackHeader(title = strings.drawerLibrary, onBack = onBack)

            if (generatedFiles.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(46.dp)
                        )
                        Text(
                            text = "Your Library is empty",
                            style = MaterialTheme.typography.titleMedium,
                            color = nexColors.textPrimary
                        )
                        Text(
                            text = "Images and visual concepts you generate with Clon ai will appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = nexColors.textSecondary
                        )
                        Button(
                            onClick = onCreateNewImage,
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                            modifier = Modifier.testTag("library_create_image_btn")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(strings.createImageMenuLabel)
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(generatedFiles, key = { it.absolutePath }) { file ->
                        AsyncImage(
                            model = file,
                            contentDescription = file.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(164.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .border(1.dp, nexColors.glassBorderSubtle, RoundedCornerShape(18.dp))
                                .clickable { zoomedImage = file }
                        )
                    }
                }
            }
        }
    }

    zoomedImage?.let { file ->
        Dialog(onDismissRequest = { zoomedImage = null }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = nexColors.glassFill,
                border = BorderStroke(1.dp, nexColors.glassBorderSubtle)
            ) {
                Box(modifier = Modifier.padding(10.dp)) {
                    AsyncImage(
                        model = file,
                        contentDescription = file.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(380.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    PeachCircleIconButton(
                        onClick = {
                            runCatching { file.delete() }
                            zoomedImage = null
                            refreshTrigger += 1
                        },
                        icon = Icons.Outlined.DeleteOutline,
                        contentDescription = strings.delete,
                        tint = NexError,
                        size = 38.dp,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    )
                    PeachCircleIconButton(
                        onClick = { zoomedImage = null },
                        icon = Icons.Rounded.Close,
                        contentDescription = strings.cancelAction,
                        size = 38.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    )
                }
            }
        }
    }
}
