package com.techullurgy.howzapp.feature.status.presentation.impl.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.icons.close
import com.techullurgy.howzapp.feature.status.presentation.impl.models.StatusUserUi

/** Who posted the status and how long ago, with a close button. */
@Composable
internal fun StatusUserHeader(
    user: StatusUserUi,
    postedText: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatusAvatar(name = user.displayName, avatarUrl = user.avatarUrl)

        Column(modifier = Modifier.weight(1f)) {
            AppText(
                text = user.displayName,
                style = TextStyle(color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp),
                modifier = Modifier.testTag("status_header_name")
            )
            AppText(
                text = postedText,
                style = TextStyle(color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp),
                modifier = Modifier.testTag("status_header_time")
            )
        }

        Spacer(Modifier.size(0.dp))
        AppIcon(
            imageVector = close,
            contentDescription = "Close",
            tint = Color.White,
            modifier = Modifier
                .size(32.dp)
                .clickable(onClick = onClose)
                .padding(4.dp)
        )
    }
}
