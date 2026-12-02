package com.techullurgy.howzapp.feature.chats.presentation.impl.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppAsyncImage
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.call
import com.techullurgy.howzapp.core.presentation.theme.icons.document
import com.techullurgy.howzapp.core.presentation.theme.icons.pause
import com.techullurgy.howzapp.core.presentation.theme.icons.play
import com.techullurgy.howzapp.core.presentation.theme.icons.videocam
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.AudioMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.CallMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.CallType
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ContactMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.DocumentMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.GifMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.LocationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.StickerMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VideoMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.models.OwnerMetadata

@Composable
private fun OwnerMetadata.tint(): Color = when (this) {
    is OwnerMetadata.Person.You -> AppThemeProvider.colors.messageCardYouTintContentColor
    else -> AppThemeProvider.colors.messageCardOtherTintContentColor
}

@Composable
private fun OwnerMetadata.muted(): Color = when (this) {
    is OwnerMetadata.Person.You -> AppThemeProvider.colors.messageCardYouMutedContentColor
    else -> AppThemeProvider.colors.messageCardOtherMutedContentColor
}

@Composable
internal fun VideoMessageUiItem(item: VideoMessage, owner: OwnerMetadata, modifier: Modifier = Modifier) {
    Column(modifier) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(width = 220.dp, height = 160.dp).clip(RoundedCornerShape(12.dp))
        ) {
            AppAsyncImage(
                url = item.media.thumbnailUrl ?: item.media.url,
                contentDescription = item.caption ?: "Video",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().background(Color.Black)
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(44.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.5f))
            ) {
                AppIcon(imageVector = play, contentDescription = "Play video", tint = Color.White)
            }
            AppText(
                text = formatDuration(item.durationSeconds * 1000L),
                style = TextStyle(color = Color.White, fontSize = 11.sp),
                modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
            )
        }
        item.caption?.takeIf { it.isNotBlank() }?.let {
            AppText(text = it, modifier = Modifier.padding(top = 4.dp, start = 2.dp))
        }
    }
}

@Composable
internal fun GifMessageUiItem(item: GifMessage, modifier: Modifier = Modifier) {
    AppAsyncImage(
        url = item.media.url,
        contentDescription = "GIF",
        contentScale = ContentScale.Crop,
        modifier = modifier.size(200.dp).clip(RoundedCornerShape(12.dp))
    )
}

@Composable
internal fun StickerMessageUiItem(item: StickerMessage, modifier: Modifier = Modifier) {
    AppAsyncImage(
        url = item.media.url,
        contentDescription = "Sticker",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(140.dp)
    )
}

/** Music/audio file; plays through the conversation's audio coordinator like a voice note. */
@Composable
internal fun AudioMessageUiItem(
    item: AudioMessage,
    owner: OwnerMetadata,
    isPlaying: Boolean,
    elapsedMs: Long,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    FileRow(
        icon = if (isPlaying) pause else play,
        iconDescription = if (isPlaying) "Pause" else "Play",
        onIconClick = onTogglePlay,
        title = item.title ?: "Audio",
        subtitle = listOfNotNull(
            item.artist,
            if (isPlaying || elapsedMs > 0) {
                "${formatDuration(elapsedMs)} / ${formatDuration(item.durationSeconds * 1000L)}"
            } else {
                formatDuration(item.durationSeconds * 1000L)
            }
        ).joinToString(" · "),
        owner = owner,
        modifier = modifier
    )
}

@Composable
internal fun DocumentMessageUiItem(item: DocumentMessage, owner: OwnerMetadata, modifier: Modifier = Modifier) {
    FileRow(
        icon = document,
        iconDescription = null,
        onIconClick = null,
        title = item.fileName,
        subtitle = listOf(formatFileSize(item.fileSize), item.mimeType.substringAfter('/').uppercase())
            .joinToString(" · "),
        owner = owner,
        modifier = modifier
    )
}

@Composable
internal fun LocationMessageUiItem(item: LocationMessage, owner: OwnerMetadata, modifier: Modifier = Modifier) {
    CardText(
        title = if (item.liveDurationSeconds != null) "Live location" else "Location",
        body = item.address ?: "${item.latitude.format5()}, ${item.longitude.format5()}",
        owner = owner,
        modifier = modifier
    )
}

@Composable
internal fun ContactMessageUiItem(item: ContactMessage, owner: OwnerMetadata, modifier: Modifier = Modifier) {
    CardText(
        title = item.contact.name,
        body = listOfNotNull(item.contact.phoneNumber, item.contact.organization).joinToString("\n"),
        owner = owner,
        modifier = modifier
    )
}

@Composable
internal fun PollMessageUiItem(item: PollMessage, owner: OwnerMetadata, modifier: Modifier = Modifier) {
    val totalVotes = item.options.sumOf { it.voters.size }.coerceAtLeast(1)
    Column(modifier.width(240.dp).padding(4.dp)) {
        AppText(text = item.question, style = TextStyle(fontWeight = FontWeight.Bold))
        AppText(
            text = if (item.multipleAnswers) "Select one or more" else "Select one",
            style = TextStyle(color = owner.muted(), fontSize = 11.sp)
        )
        item.options.forEach { option ->
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppText(text = option.title, modifier = Modifier.weight(1f))
                AppText(text = "${option.voters.size}", style = TextStyle(color = owner.muted(), fontSize = 12.sp))
            }
            Box(
                Modifier
                    .padding(top = 2.dp)
                    .fillMaxWidth(option.voters.size.toFloat() / totalVotes)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(owner.tint())
            )
        }
    }
}

@Composable
internal fun CallMessageUiItem(item: CallMessage, owner: OwnerMetadata, modifier: Modifier = Modifier) {
    val missed = item.callType == CallType.MISSED_AUDIO || item.callType == CallType.MISSED_VIDEO
    val video = item.callType == CallType.VIDEO || item.callType == CallType.MISSED_VIDEO
    FileRow(
        icon = if (video) videocam else call,
        iconDescription = null,
        onIconClick = null,
        title = item.callType.label(),
        subtitle = if (missed) "Tap to call back" else formatDuration(item.durationSeconds * 1000L),
        owner = owner,
        modifier = modifier
    )
}

@Composable
private fun FileRow(
    icon: ImageVector,
    iconDescription: String?,
    onIconClick: (() -> Unit)?,
    title: String,
    subtitle: String,
    owner: OwnerMetadata,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.width(230.dp).padding(4.dp)
    ) {
        AppIcon(
            imageVector = icon,
            contentDescription = iconDescription,
            tint = owner.tint(),
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .then(if (onIconClick != null) Modifier.clickable(onClick = onIconClick) else Modifier)
                .padding(6.dp)
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            AppText(text = title, style = TextStyle(fontWeight = FontWeight.Medium))
            AppText(text = subtitle, style = TextStyle(color = owner.muted(), fontSize = 11.sp))
        }
    }
}

@Composable
private fun CardText(title: String, body: String, owner: OwnerMetadata, modifier: Modifier = Modifier) {
    Column(modifier.width(220.dp).padding(4.dp)) {
        AppText(text = title, style = TextStyle(fontWeight = FontWeight.Bold, color = owner.tint()))
        AppText(text = body)
    }
}

internal fun formatFileSize(bytes: Long): String = when {
    bytes >= 1_048_576 -> "${(bytes / 104_857.6).toLong() / 10.0} MB"
    bytes >= 1_024 -> "${bytes / 1_024} KB"
    else -> "$bytes B"
}

private fun Double.format5(): String = (kotlin.math.round(this * 100_000) / 100_000).toString()
