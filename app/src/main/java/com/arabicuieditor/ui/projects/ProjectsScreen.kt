package com.arabicuieditor.ui.projects

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.runtime.saveable.rememberSaveable
import com.arabicuieditor.data.model.Platforms
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.arabicuieditor.R
import com.arabicuieditor.data.model.Project
import com.arabicuieditor.ui.common.formatDateTime
import com.arabicuieditor.ui.screens.AppTopBar

@Composable
fun ProjectsScreen(
    onOpenAbout: () -> Unit,
    onOpenProject: (String) -> Unit,
    onOpenSetup: (String) -> Unit = onOpenProject,
    onOpenFill: (String) -> Unit = onOpenProject,
    viewModel: ProjectsViewModel = viewModel()
) {
    val projects by viewModel.projects.collectAsState()
    val loaded by viewModel.loaded.collectAsState()
    val error by viewModel.error.collectAsState()

    // اختيار المنصة في الواجهة نفسها: Android، Windows، أو مشترك (يشمل الاثنين معًا).
    var platform by rememberSaveable { mutableStateOf(Platforms.ANDROID) }
    var tech by rememberSaveable { mutableStateOf(Platforms.TECH_WINUI) }
    var showCreate by remember { mutableStateOf(false) }
    var showAi by remember { mutableStateOf(false) }
    var showPlanner by remember { mutableStateOf(false) }
    var fillTarget by remember { mutableStateOf<Project?>(null) }
    var renameTarget by remember { mutableStateOf<Project?>(null) }
    var deleteTarget by remember { mutableStateOf<Project?>(null) }

    var zipTarget by remember { mutableStateOf<Project?>(null) }
    val zipSaver = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val t = zipTarget
        if (uri != null && t != null) viewModel.exportZip(t.id, uri)
        zipTarget = null
    }
    var blueprintTarget by remember { mutableStateOf<Project?>(null) }
    val blueprintSaver = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        val t = blueprintTarget
        if (uri != null && t != null) viewModel.exportBlueprint(t.id, uri)
        blueprintTarget = null
    }
    val zipPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.importZip(uri) }
    val driveLinked by viewModel.driveLinked.collectAsState()
    val info by viewModel.info.collectAsState()
    val infoText = info?.let { stringResource(it) }
    var driveTarget by remember { mutableStateOf<Project?>(null) }
    val driveFolderPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) viewModel.linkDrive(uri, driveTarget?.id)
        driveTarget = null
    }
    val driveAuto by viewModel.driveAuto.collectAsState()
    val driveFiles by viewModel.driveFiles.collectAsState()
    driveFiles?.let { files ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = viewModel::closeDriveList,
            title = { Text(stringResource(R.string.drive_import_title)) },
            text = {
                if (files.isEmpty()) Text(stringResource(R.string.drive_import_empty))
                else LazyColumn(Modifier.testTag("drive_files")) {
                    items(files.size) { i ->
                        Text(
                            files[i].first,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.fillMaxWidth()
                                .clickable { viewModel.importFromDrive(files[i].second) }
                                .padding(vertical = 12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = viewModel::closeDriveList) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val errorText = error?.let { stringResource(it) }

    val ctx = androidx.compose.ui.platform.LocalContext.current
    var pendingIds by remember { mutableStateOf(emptyList<String>()) }
    LaunchedEffect(Unit) { viewModel.refresh(); pendingIds = com.arabicuieditor.data.planner.SetupStore.pending(ctx) }
    val pendingProject = projects.firstOrNull { it.id in pendingIds }
    val pulse = androidx.compose.animation.core.rememberInfiniteTransition(label = "pulse")
    val pulseScale by pulse.animateFloat(
        initialValue = 1f, targetValue = 1.08f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(700), androidx.compose.animation.core.RepeatMode.Reverse
        ), label = "pulseScale"
    )
    LaunchedEffect(infoText) {
        if (infoText != null) {
            snackbarHostState.showSnackbar(infoText)
            viewModel.clearInfo()
        }
    }
    LaunchedEffect(errorText) {
        if (errorText != null) {
            snackbarHostState.showSnackbar(errorText)
            viewModel.clearError()
        }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.app_name), onBack = null,
                actions = { TextButton(onClick = onOpenAbout, modifier = Modifier.testTag("home_about")) { Text(stringResource(R.string.home_about)) } }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = { com.arabicuieditor.ads.BannerAd() },
        floatingActionButton = {
            if (pendingProject != null) ExtendedFloatingActionButton(
                onClick = { onOpenFill(pendingProject.id) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.graphicsLayer { scaleX = pulseScale; scaleY = pulseScale }.testTag("continue_setup")
            ) { Text(stringResource(R.string.fill_pulse_btn)) }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            run {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("home_list"),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "create_panel") {
                        CreatePanel(
                            platform = platform, onPlatform = { platform = it },
                            tech = tech, onTech = { tech = it },
                            onNew = { showCreate = true },
                            onPlanner = { showPlanner = true },
                            onAi = { showAi = true },
                            onImportText = { viewModel.importText(clipboard.getText()?.text.orEmpty()) },
                            onImportZip = { zipPicker.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                            driveLinked = driveLinked,
                            onImportDrive = viewModel::openDriveList
                        )
                    }
                    item(key = "projects_header") {
                        Text(
                            text = stringResource(if (loaded && projects.isEmpty()) R.string.projects_empty else R.string.projects_title),
                            style = if (loaded && projects.isEmpty()) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.titleMedium,
                            textAlign = if (loaded && projects.isEmpty()) TextAlign.Center else TextAlign.Start,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        )
                    }
                    items(projects, key = { it.id }) { project ->
                        ProjectCard(
                            project = project,
                            onOpen = { onOpenProject(project.id) },
                            onRename = { renameTarget = project },
                            onFill = { fillTarget = project },
                            onBlueprint = {
                                blueprintTarget = project
                                blueprintSaver.launch(project.name.replace(Regex("[^\\p{L}\\p{N}_ -]"), "_").ifBlank { "project" } + "-blueprint.md")
                            },
                            onDuplicate = { viewModel.duplicate(project) },
                            onZip = {
                                zipTarget = project
                                zipSaver.launch(project.name.replace(Regex("[^\\p{L}\\p{N}_ -]"), "_").ifBlank { "project" } + ".zip")
                            },
                            driveLinked = driveLinked,
                            driveAuto = driveAuto,
                            onDriveAuto = viewModel::toggleDriveAuto,
                            onDrive = {
                                if (driveLinked) viewModel.uploadToDrive(project.id)
                                else { driveTarget = project; driveFolderPicker.launch(null) }
                            },
                            onDriveChange = { driveTarget = null; driveFolderPicker.launch(null) },
                            onDriveUnlink = viewModel::unlinkDrive,
                            onBackup = {
                                val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(android.content.Intent.EXTRA_TEXT, com.arabicuieditor.data.storage.ProjectJsonCodec.encode(project))
                                }
                                try {
                                    context.startActivity(android.content.Intent.createChooser(send, null))
                                } catch (_: Exception) {
                                }
                            },
                            onDelete = { deleteTarget = project }
                        )
                    }
                }
            }
        }
    }

    fillTarget?.let { target ->
        AiContentDialog(
            project = target,
            onApply = { reply, onDone -> viewModel.applyAiContent(target.id, reply, onDone) },
            onDismiss = { fillTarget = null }
        )
    }

    if (showPlanner) when (platform) {
        Platforms.WINDOWS -> WindowsPlannerDialog(
            onCreate = { id, name, primary -> viewModel.createWindowsPlanned(id, name, primary, tech, onCreated = onOpenProject) },
            onDismiss = { showPlanner = false }
        )
        Platforms.BOTH -> PlannerDialog(
            onCreate = {}, shared = true,
            onCreateShared = { plan, winId -> viewModel.createSharedPlanned(plan, winId, tech, onCreated = onOpenSetup) },
            onDismiss = { showPlanner = false }
        )
        else -> PlannerDialog(onCreate = { plan -> viewModel.createPlanned(plan, onCreated = onOpenSetup) }, onDismiss = { showPlanner = false })
    }

    if (showAi) AiProjectDialog(
        onCreate = { reply, onDone -> viewModel.importAi(reply, onDone, platform, tech) },
        onDismiss = { showAi = false },
        platform = platform
    )

    if (showCreate) {
        NameDialog(
            title = stringResource(R.string.dialog_new_project_title),
            initialName = "",
            confirmLabel = stringResource(R.string.action_create),
            onConfirm = { name ->
                showCreate = false
                viewModel.create(name, onCreated = onOpenProject, platform = platform, uiTech = if (Platforms.hasWindows(platform)) tech else "")
            },
            onDismiss = { showCreate = false }
        )
    }

    renameTarget?.let { target ->
        NameDialog(
            title = stringResource(R.string.dialog_rename_title),
            initialName = target.name,
            confirmLabel = stringResource(R.string.action_save),
            onConfirm = { name ->
                renameTarget = null
                viewModel.rename(target.id, name)
            },
            onDismiss = { renameTarget = null }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            projectName = target.name,
            onConfirm = {
                deleteTarget = null
                viewModel.delete(target.id)
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun ProjectCard(
    project: Project,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onFill: () -> Unit,
    onBlueprint: () -> Unit,
    onDuplicate: () -> Unit,
    onBackup: () -> Unit,
    onZip: () -> Unit,
    driveLinked: Boolean,
    driveAuto: Boolean,
    onDriveAuto: () -> Unit,
    onDrive: () -> Unit,
    onDriveChange: () -> Unit,
    onDriveUnlink: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1
                )
                Text(
                    text = stringResource(
                        R.string.project_meta,
                        formatDateTime(project.updatedAt),
                        project.screens.size
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = stringResource(platformLabel(project.platform)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("project_platform")
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.action_more)
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_open)) },
                        onClick = { menuOpen = false; onOpen() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_rename)) },
                        onClick = { menuOpen = false; onRename() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_ai_fill)) },
                        onClick = { menuOpen = false; onFill() },
                        modifier = Modifier.testTag("menu_ai_fill")
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_blueprint)) },
                        onClick = { menuOpen = false; onBlueprint() },
                        modifier = Modifier.testTag("menu_blueprint")
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_duplicate)) },
                        onClick = { menuOpen = false; onDuplicate() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_backup)) },
                        onClick = { menuOpen = false; onBackup() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_zip)) },
                        onClick = { menuOpen = false; onZip() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_drive_upload)) },
                        onClick = { menuOpen = false; onDrive() },
                        modifier = Modifier.testTag("menu_drive_upload")
                    )
                    if (driveLinked) {
                        DropdownMenuItem(
                            text = { Text(stringResource(if (driveAuto) R.string.action_drive_auto_off else R.string.action_drive_auto_on)) },
                            onClick = { menuOpen = false; onDriveAuto() },
                            modifier = Modifier.testTag("menu_drive_auto")
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_drive_change)) },
                            onClick = { menuOpen = false; onDriveChange() }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_drive_unlink)) },
                            onClick = { menuOpen = false; onDriveUnlink() }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_delete)) },
                        onClick = { menuOpen = false; onDelete() }
                    )
                }
            }
        }
    }
}

fun platformLabel(platform: String): Int = when (platform) {
    Platforms.WINDOWS -> R.string.platform_windows
    Platforms.BOTH -> R.string.platform_both
    else -> R.string.platform_android
}

/**
 * لوحة الإنشاء في الشاشة الرئيسية: اختيار المنصة (Android / Windows / مشترك) وتقنية Windows،
 * ثم أزرار الإنشاء (يدوي، تلقائي، بالذكاء الاصطناعي) والاستيراد. كلها تتبع المنصة المختارة.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreatePanel(
    platform: String,
    onPlatform: (String) -> Unit,
    tech: String,
    onTech: (String) -> Unit,
    onNew: () -> Unit,
    onPlanner: () -> Unit,
    onAi: () -> Unit,
    onImportText: () -> Unit,
    onImportZip: () -> Unit,
    driveLinked: Boolean,
    onImportDrive: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth().testTag("create_panel")) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.platform_label), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = platform == Platforms.ANDROID, onClick = { onPlatform(Platforms.ANDROID) },
                    label = { Text(stringResource(R.string.platform_android)) }, modifier = Modifier.testTag("platform_android")
                )
                FilterChip(
                    selected = platform == Platforms.WINDOWS, onClick = { onPlatform(Platforms.WINDOWS) },
                    label = { Text(stringResource(R.string.platform_windows)) }, modifier = Modifier.testTag("platform_windows")
                )
                FilterChip(
                    selected = platform == Platforms.BOTH, onClick = { onPlatform(Platforms.BOTH) },
                    label = { Text(stringResource(R.string.platform_both)) }, modifier = Modifier.testTag("platform_both")
                )
            }
            if (platform == Platforms.BOTH) Text(stringResource(R.string.platform_both_note), style = MaterialTheme.typography.bodySmall)
            if (Platforms.hasWindows(platform)) {
                Text(stringResource(R.string.windows_tech_label), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Platforms.WINDOWS_TECHS.forEach { t ->
                        FilterChip(
                            selected = tech == t, onClick = { onTech(t) },
                            label = { Text(stringResource(techLabel(t))) }, modifier = Modifier.testTag("tech_$t")
                        )
                    }
                }
                Text(stringResource(R.string.windows_design_only_note), style = MaterialTheme.typography.bodySmall)
            }
            Button(onClick = onNew, modifier = Modifier.fillMaxWidth().testTag("create_new")) {
                Text(stringResource(R.string.home_new_project))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onPlanner, modifier = Modifier.weight(1f).testTag("create_planner")) {
                    Text(stringResource(R.string.planner_fab), textAlign = TextAlign.Center)
                }
                OutlinedButton(onClick = onAi, modifier = Modifier.weight(1f).testTag("create_ai")) {
                    Text(stringResource(R.string.ai_fab), textAlign = TextAlign.Center)
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onImportText, modifier = Modifier.testTag("import_project")) { Text(stringResource(R.string.import_project)) }
                TextButton(onClick = onImportZip, modifier = Modifier.testTag("import_zip")) { Text(stringResource(R.string.import_zip)) }
                if (driveLinked) TextButton(onClick = onImportDrive, modifier = Modifier.testTag("import_drive")) { Text(stringResource(R.string.drive_import)) }
            }
        }
    }
}
