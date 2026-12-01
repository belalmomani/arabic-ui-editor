package com.arabicuieditor.ui.projects

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.arabicuieditor.R
import com.arabicuieditor.data.planner.PlanColors
import com.arabicuieditor.data.planner.WindowsPlanner

/** «الإنشاء التلقائي» لـ Windows: نوع البرنامج (قالب جاهز) ← الاسم واللون ← مشروع بنافذة 1280×720. */
@Composable
fun WindowsPlannerDialog(onCreate: (templateId: String, name: String, primary: Int) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var winId by rememberSaveable { mutableStateOf(WindowsPlanner.kinds.first().id) }
    var name by rememberSaveable { mutableStateOf("") }
    var primary by rememberSaveable { mutableStateOf(PlanColors.all[0]) }
    val template = WindowsPlanner.template(winId)
    val map = WindowsPlanner.screenNames(template) { context.getString(it) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("planner_windows_dialog"),
        title = { Text(stringResource(R.string.planner_windows_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.planner_windows_kind), style = MaterialTheme.typography.titleSmall)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WindowsPlanner.kinds.forEach { t ->
                        FilterChip(
                            selected = t.id == winId,
                            onClick = { winId = t.id },
                            label = { Text(stringResource(t.labelRes)) },
                            modifier = Modifier.testTag("planner_win_${t.id}")
                        )
                    }
                }
                Text(stringResource(template.descRes), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = name, onValueChange = { name = it.take(60) },
                    label = { Text(stringResource(R.string.planner_name)) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("planner_name")
                )
                Text(stringResource(R.string.planner_color), style = MaterialTheme.typography.titleSmall)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PlanColors.all.forEach { c ->
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).background(Color(c))
                                .border(BorderStroke(if (c == primary) 3.dp else 1.dp, if (c == primary) MaterialTheme.colorScheme.onSurface else Color.LightGray), CircleShape)
                                .clickable { primary = c }
                        )
                    }
                }
                Text(stringResource(R.string.planner_map), style = MaterialTheme.typography.titleSmall)
                Text(map.joinToString("  ←  "), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("planner_map"))
                if (name.isBlank()) Text(stringResource(R.string.planner_name_required), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(winId, name, primary); onDismiss() }, enabled = name.isNotBlank(), modifier = Modifier.testTag("planner_create")) {
                Text(stringResource(R.string.planner_create))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.export_close)) } }
    )
}
