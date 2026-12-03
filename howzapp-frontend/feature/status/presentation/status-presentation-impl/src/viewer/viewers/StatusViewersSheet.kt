package com.techullurgy.howzapp.feature.status.presentation.impl.viewer.viewers

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.feature.status.presentation.impl.preview.StatusPreview
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.StatusViewerUi

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StatusViewersSheet(
    viewers: List<StatusViewerUi>,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        StatusViewersSheetContent(viewers)
    }
}

private class StatusViewersSheetPreviewProvider : PreviewParameterProvider<List<StatusViewerUi>> {
    override val values = sequenceOf(emptyList(), StatusPreview.viewers)
}

@Preview
@Composable
private fun StatusViewersSheetPreview(@PreviewParameter(StatusViewersSheetPreviewProvider::class) viewers: List<StatusViewerUi>) {
    AppPreview { StatusViewersSheet(viewers, onDismiss = {}) }
}
