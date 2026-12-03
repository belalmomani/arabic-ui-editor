package com.arabicuieditor.ui.projects

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.arabicuieditor.R
import com.arabicuieditor.data.planner.ContentSlot
import com.arabicuieditor.data.planner.ContentSlots
import com.arabicuieditor.data.planner.SlotKind
import com.arabicuieditor.ui.theme.AppButton
import com.arabicuieditor.ui.theme.AppOutlinedButton

private enum class Stage { CONTACT, TEXTS, IMAGES }

/** مراحل اختيارية: التواصل ← النصوص ← الصور. تُعرض المراحل الموجودة فعلًا في القالب فقط. */
@Composable
fun FillScreen(
    projectId: String,
    onBack: () -> Unit,
    onOpenEditor: () -> Unit,
    viewModel: FillViewModel = viewModel()
) {
    val slots by viewModel.slots.collectAsState()
    val loaded by viewModel.loaded.collectAsState()
    val done by viewModel.doneImages.collectAsState()
    val imageError by viewModel.imageError.collectAsState()

    val byPage by viewModel.byPage.collectAsState()
    val pages by viewModel.pages.collectAsState()

    val stages = remember(slots) {
        buildList {
            if (slots.any { it.kind in CONTACT_KINDS }) add(Stage.CONTACT)
            if (slots.any { it.kind == SlotKind.TEXT }) add(Stage.TEXTS)
            if (slots.any { it.kind == SlotKind.IMAGE }) add(Stage.IMAGES)
        }
    }
    var index by rememberSaveable { mutableStateOf(0) }
    val values = remember { mutableStateMapOf<String, String>() }

    var pickTarget by rememberSaveable { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val t = pickTarget
        if (uri != null && t != null) viewModel.importImage(t, uri)
        pickTarget = null
    }

    var appPickTarget by rememberSaveable { mutableStateOf<String?>(null) }
    appPickTarget?.let { target ->
        BuiltInImageDialog(
            onPick = { file -> viewModel.applyBuiltInImage(target, file); appPickTarget = null },
            onDismiss = { appPickTarget = null }
        )
    }

    fun goEditor() { viewModel.finish(); onOpenEditor() }

    Surface(Modifier.fillMaxSize().testTag("fill_screen")) {
        Column(
            Modifier.statusBarsPadding().navigationBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(stringResource(R.string.fill_title), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.fill_intro), style = MaterialTheme.typography.bodySmall)
            val stage = stages.getOrNull(index)
            if (!loaded) {
                Text("…")
            } else if (byPage) {
                PageWizard(
                    pages = pages, index = index, values = values, done = done, imageError = imageError,
                    onPick = { id -> pickTarget = id; picker.launch("image/*") },
                    onPickApp = { id -> appPickTarget = id },
                    onSave = { page ->
                        val mine = page.all.associate { it.elementId to values[it.elementId].orEmpty() }
                        viewModel.save(mine.filter { (id, v) -> v.isNotBlank() && ContentSlots.isValid(kindOf(page.all, id), v) })
                    },
                    onNext = { if (index >= pages.lastIndex) goEditor() else index++ },
                    modifier = Modifier.weight(1f)
                )
            } else if (stage == null) {
                Text(stringResource(R.string.fill_empty))
            } else {
                Text(
                    stringResource(
                        when (stage) {
                            Stage.CONTACT -> R.string.fill_stage_contact
                            Stage.TEXTS -> R.string.fill_stage_texts
                            Stage.IMAGES -> R.string.fill_stage_images
                        }
                    ) + "  (${index + 1}/${stages.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (stage) {
                        Stage.CONTACT -> slots.filter { it.kind in CONTACT_KINDS }.forEach { s ->
                            FieldRow(s, values, label = stringResource(when (s.kind) {
                                SlotKind.EMAIL -> R.string.fill_email
                                SlotKind.WHATSAPP -> R.string.fill_whatsapp
                                SlotKind.ADDRESS -> R.string.fill_address
                                else -> R.string.fill_phone
                            }))
                        }
                        Stage.TEXTS -> slots.filter { it.kind == SlotKind.TEXT }.groupBy { it.screenName }.forEach { (screen, list) ->
                            Text(screen, style = MaterialTheme.typography.labelLarge)
                            list.forEach { s -> FieldRow(s, values, label = s.current.take(30)) }
                        }
                        Stage.IMAGES -> slots.filter { it.kind == SlotKind.IMAGE }.forEachIndexed { i, s ->
                            ImageChooser(
                                s, i, done, testPrefix = "fill_image_",
                                onDevice = { pickTarget = s.elementId; picker.launch("image/*") },
                                onApp = { appPickTarget = s.elementId }
                            )
                        }
                    }
                    if (imageError) Text(stringResource(R.string.fill_image_failed), color = MaterialTheme.colorScheme.error)
                }
                val last = index == stages.lastIndex
                AppButton(
                    onClick = {
                        val mine = slots.filter { stageOf(it) == stage }.associate { it.elementId to values[it.elementId].orEmpty() }
                        viewModel.save(mine.filter { (id, v) -> v.isNotBlank() && ContentSlots.isValid(kindOf(slots, id), v) })
                        if (last) goEditor() else index++
                    },
                    modifier = Modifier.fillMaxWidth().testTag("fill_save")
                ) { Text(stringResource(if (last) R.string.fill_finish else R.string.fill_save)) }
                if (!last) AppOutlinedButton(onClick = { index++ }, modifier = Modifier.fillMaxWidth().testTag("fill_skip")) {
                    Text(stringResource(R.string.fill_skip))
                }
            }
            AppOutlinedButton(onClick = { goEditor() }, modifier = Modifier.fillMaxWidth().testTag("fill_skip_all")) {
                Text(stringResource(R.string.fill_skip_all))
            }
            TextButton(onClick = onBack, modifier = Modifier.testTag("fill_back")) { Text(stringResource(R.string.setup_back)) }
        }
    }
}

private fun stageOf(s: ContentSlot): Stage = when (s.kind) {
    SlotKind.EMAIL, SlotKind.PHONE, SlotKind.WHATSAPP, SlotKind.ADDRESS -> Stage.CONTACT
    SlotKind.TEXT -> Stage.TEXTS
    SlotKind.IMAGE -> Stage.IMAGES
}

private val CONTACT_KINDS = setOf(SlotKind.EMAIL, SlotKind.PHONE, SlotKind.WHATSAPP, SlotKind.ADDRESS)

private fun kindOf(slots: List<ContentSlot>, id: String): SlotKind = slots.first { it.elementId == id }.kind

/** «أين يظهر» بلغة بسيطة، حسب موضع العنصر الفعلي في الصفحة. */
@Composable
private fun placeText(place: Int): String = stringResource(
    when (place) {
        com.arabicuieditor.data.planner.ContentSlots.PLACE_BAR -> R.string.fill_place_bar
        com.arabicuieditor.data.planner.ContentSlots.PLACE_TOP -> R.string.fill_place_top
        com.arabicuieditor.data.planner.ContentSlots.PLACE_BOTTOM -> R.string.fill_place_bottom
        com.arabicuieditor.data.planner.ContentSlots.PLACE_END -> R.string.fill_place_end
        else -> R.string.fill_place_middle
    }
)

/** شرح تحت كل حقل بلغة سهلة: ما هذا الحقل، وأين سيظهر، وماذا تكتب، وماذا يحدث إن تركته فارغًا. */
@Composable
private fun hintFor(s: ContentSlot): String {
    val where = placeText(s.place)
    return when (s.kind) {
        SlotKind.EMAIL -> stringResource(R.string.fill_hint_email, where, s.screenName)
        SlotKind.PHONE -> stringResource(R.string.fill_hint_phone, where, s.screenName)
        SlotKind.WHATSAPP -> stringResource(R.string.fill_hint_whatsapp, where, s.screenName)
        SlotKind.ADDRESS -> stringResource(R.string.fill_hint_address, where, s.screenName)
        else -> stringResource(
            if (s.fontSize >= 20) R.string.fill_hint_title else R.string.fill_hint_text,
            where, s.screenName, s.current.take(40)
        )
    }
}

@Composable
private fun FieldRow(s: ContentSlot, values: MutableMap<String, String>, label: String) {
    val v = values[s.elementId].orEmpty()
    val invalid = v.isNotBlank() && !ContentSlots.isValid(s.kind, v)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        OutlinedTextField(
            value = v,
            onValueChange = { values[s.elementId] = it.take(200) },
            label = { Text(label) },
            isError = invalid,
            supportingText = if (invalid) ({ Text(stringResource(R.string.fill_invalid)) }) else null,
            singleLine = s.kind != SlotKind.TEXT && s.kind != SlotKind.ADDRESS,
            modifier = Modifier.fillMaxWidth()
        )
        Text(hintFor(s), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** صورة: شرح بسيط ثم الخيار الأول (صور التطبيق) ثم الثاني (من الهاتف إن لم يجد ما يريد). */
@Composable
private fun ImageChooser(
    s: ContentSlot, i: Int, done: Set<String>, testPrefix: String,
    onDevice: () -> Unit, onApp: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.fill_image_n, i + 1, s.screenName), style = MaterialTheme.typography.labelLarge)
        Text(
            stringResource(R.string.fill_hint_image, placeText(s.place), s.screenName, s.w, s.h),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        AppOutlinedButton(onClick = onApp, modifier = Modifier.fillMaxWidth().testTag("${testPrefix}app_$i")) {
            Text(stringResource(R.string.fill_image_app))
        }
        Text(stringResource(R.string.fill_image_or), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        AppOutlinedButton(onClick = onDevice, modifier = Modifier.fillMaxWidth().testTag("$testPrefix$i")) {
            Text(stringResource(R.string.fill_image_device))
        }
        if (s.elementId in done) Text(stringResource(R.string.fill_image_done), color = MaterialTheme.colorScheme.primary)
    }
}

/** اختيار صورة جاهزة من حزم الملصقات المضمّنة في التطبيق. */
@Composable
private fun BuiltInImageDialog(onPick: (String) -> Unit, onDismiss: () -> Unit) {
    var packIndex by rememberSaveable { mutableStateOf(0) }
    val pack = com.arabicuieditor.data.model.Stickers.packs[packIndex.coerceIn(0, com.arabicuieditor.data.model.Stickers.packs.lastIndex)]
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.fill_image_app_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.fill_image_app_hint), style = MaterialTheme.typography.bodySmall)
                androidx.compose.foundation.layout.Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    com.arabicuieditor.data.model.Stickers.packs.forEachIndexed { i, pk ->
                        androidx.compose.material3.FilterChip(
                            selected = pk === pack, onClick = { packIndex = i },
                            label = { Text(stringResource(pk.nameRes)) }
                        )
                    }
                }
                Column(Modifier.height(320.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    pack.tiles.chunked(3).forEach { row ->
                        androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { t ->
                                val bmp = com.arabicuieditor.ui.editor.canvas.rememberProjectImage(t.fileName)
                                Surface(
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.weight(1f).aspectRatio(1f)
                                        .clickable { onPick(t.fileName) }.testTag("fill_builtin_${t.id}")
                                ) {
                                    if (bmp != null) androidx.compose.foundation.Image(
                                        bitmap = bmp, contentDescription = null,
                                        contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                        modifier = Modifier.padding(4.dp)
                                    )
                                }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

/** معالج «الصفحة n من N»: كل صفحة فيها ما يحويه قالبها فقط، وكل الحقول اختيارية. */
@Composable
private fun PageWizard(
    pages: List<com.arabicuieditor.data.planner.PageContent>,
    index: Int,
    values: MutableMap<String, String>,
    done: Set<String>,
    imageError: Boolean,
    onPick: (String) -> Unit,
    onPickApp: (String) -> Unit,
    onSave: (com.arabicuieditor.data.planner.PageContent) -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val page = pages.getOrNull(index)
    if (page == null) {
        Text(stringResource(R.string.fill_empty), modifier = modifier)
        return
    }
    val last = index == pages.lastIndex
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.fill_page_title, page.number, pages.size, page.screenName),
            style = MaterialTheme.typography.titleMedium
        )
        Text(stringResource(R.string.fill_page_intro), style = MaterialTheme.typography.bodySmall)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (page.contact.isNotEmpty()) {
                Text(stringResource(R.string.fill_section_contact), style = MaterialTheme.typography.titleSmall)
                page.contact.forEach { s ->
                    FieldRow(s, values, label = stringResource(when (s.kind) {
                        SlotKind.EMAIL -> R.string.fill_email
                        SlotKind.WHATSAPP -> R.string.fill_whatsapp
                        SlotKind.ADDRESS -> R.string.fill_address
                        else -> R.string.fill_phone
                    }))
                }
            }
            if (page.texts.isNotEmpty()) {
                Text(stringResource(R.string.fill_section_texts), style = MaterialTheme.typography.titleSmall)
                page.texts.forEach { s -> FieldRow(s, values, label = s.current.take(30)) }
            }
            if (page.images.isNotEmpty()) {
                Text(stringResource(R.string.fill_section_images), style = MaterialTheme.typography.titleSmall)
                page.images.forEachIndexed { i, s ->
                    ImageChooser(
                        s, i, done, testPrefix = "fill_page_image_",
                        onDevice = { onPick(s.elementId) },
                        onApp = { onPickApp(s.elementId) }
                    )
                }
            }
            if (imageError) Text(stringResource(R.string.fill_image_failed), color = MaterialTheme.colorScheme.error)
        }
        AppButton(
            onClick = { onSave(page); onNext() },
            modifier = Modifier.fillMaxWidth().testTag("fill_page_save")
        ) { Text(stringResource(if (last) R.string.fill_finish else R.string.fill_page_next)) }
        AppOutlinedButton(onClick = onNext, modifier = Modifier.fillMaxWidth().testTag("fill_page_skip")) {
            Text(stringResource(R.string.fill_page_skip))
        }
    }
}
