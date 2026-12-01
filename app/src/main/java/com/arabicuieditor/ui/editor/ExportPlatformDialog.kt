package com.arabicuieditor.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.arabicuieditor.R
import com.arabicuieditor.data.model.Platforms
import com.arabicuieditor.data.model.Project

/** المشروع المشترك: يُسأل المستخدم أي منصة يصدّر؛ كل خيار يصدّر شاشات منصته فقط. */
@Composable
fun ExportPlatformDialog(project: Project, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val android = Platforms.screensOf(project, Platforms.ANDROID).size
    val windows = Platforms.screensOf(project, Platforms.WINDOWS).size
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("export_platform_dialog"),
        title = { Text(stringResource(R.string.export_platform_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.export_platform_note))
                OutlinedButton(
                    onClick = { onPick(Platforms.ANDROID) }, enabled = android > 0,
                    modifier = Modifier.fillMaxWidth().testTag("export_pick_android")
                ) { Text(stringResource(R.string.export_platform_android, android)) }
                OutlinedButton(
                    onClick = { onPick(Platforms.WINDOWS) }, enabled = windows > 0,
                    modifier = Modifier.fillMaxWidth().testTag("export_pick_windows")
                ) { Text(stringResource(R.string.export_platform_windows, windows)) }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.export_close)) } }
    )
}
