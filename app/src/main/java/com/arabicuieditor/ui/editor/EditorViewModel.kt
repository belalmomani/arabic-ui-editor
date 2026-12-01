package com.arabicuieditor.ui.editor

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.arabicuieditor.ArabicUiEditorApp
import com.arabicuieditor.R
import com.arabicuieditor.data.model.Axis
import com.arabicuieditor.data.model.ChildLayout
import com.arabicuieditor.data.model.ComponentPreset
import com.arabicuieditor.data.model.DesignSystem
import com.arabicuieditor.data.model.DesignThemes
import com.arabicuieditor.data.model.ElementOps
import com.arabicuieditor.data.model.Anchor
import com.arabicuieditor.data.model.AnchorEdge
import com.arabicuieditor.data.model.ClickAction
import com.arabicuieditor.data.model.Constraints
import com.arabicuieditor.data.model.ElementTree
import com.arabicuieditor.data.model.Interactions
import com.arabicuieditor.data.model.LibraryLink
import com.arabicuieditor.data.model.GroupFrame
import com.arabicuieditor.data.model.LayoutEditing
import com.arabicuieditor.data.model.Project
import com.arabicuieditor.data.model.PropertyKeys
import com.arabicuieditor.data.model.PropertyRegistry
import com.arabicuieditor.data.model.SCREEN_TYPE
import com.arabicuieditor.data.model.ScreenOps
import com.arabicuieditor.data.model.SizeMode
import com.arabicuieditor.data.model.SizeSpec
import com.arabicuieditor.data.model.Tokens
import com.arabicuieditor.data.storage.ALLOWED_GRIDS
import com.arabicuieditor.data.storage.HistoryCodec
import com.arabicuieditor.data.storage.ProjectJsonCodec
import com.arabicuieditor.data.storage.UserComponent
import com.arabicuieditor.ui.editor.canvas.AlignEdge
import com.arabicuieditor.ui.editor.canvas.SmartAlign
import com.arabicuieditor.data.model.UiElement
import com.arabicuieditor.data.model.UiScreen
import com.arabicuieditor.data.model.newElement
import com.arabicuieditor.data.model.newId
import com.arabicuieditor.data.model.withProp
import com.arabicuieditor.ui.editor.canvas.DesignRect
import com.arabicuieditor.ui.editor.canvas.LayoutEngine
import com.arabicuieditor.ui.editor.canvas.LayoutResult
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface EditorState {
    data object Loading : EditorState
    data object NotFound : EditorState
    data class Ready(val project: Project) : EditorState
}

enum class ReorderOp { FORWARD, BACKWARD, TO_FRONT, TO_BACK }

/** ما يُسجَّل في سجل التراجع: الشاشات وشاشة البداية (حجم المعاينة إعداد عرض ولا يُسجَّل). */
private data class DesignSnapshot(
    val screens: List<UiScreen>,
    val startScreenId: String?,
    val designSystem: DesignSystem
)

private fun Project.snapshot() = DesignSnapshot(screens, startScreenId, designSystem)

/**
 * يحمّل مشروعًا ويطبّق عليه التعديلات مع حفظ تلقائي وتراجع/إعادة:
 * - حفظ مؤجل بعد 400ms من آخر تعديل (يجمع التعديلات المتتالية، مثل السحب).
 * - حفظ فوري عند إيقاف الشاشة أو الخروج منها.
 * - كل تعديل يمر عبر [edit] الذي يسجّل لقطة في [EditHistory] (تتضمن تعديل الخصائص والتحريك
 *   والحذف والترتيب والإضافة وعمليات الشاشات وشاشة البداية). التراجع يستعيد اللقطة ثم يُحفظ كأي تعديل.
 *
 * حالة الواجهة المؤقتة (الشاشة الحالية، العنصر المحدد) هنا أيضًا ولا تُحفظ في الملف.
 * سجل التراجع يبقى في الذاكرة فقط: يُفقد عند إغلاق المحرر، لكن التصميم نفسه محفوظ.
 *
 * العناصر شجرة (حاويات داخل حاويات). مواضع الإفلات والإطارات كلها بإحداثيات الشاشة عند حجم
 * المعاينة الحالي، وتحوَّل هنا إلى إحداثيات محلية داخل الأب عند التخزين.
 */
class EditorViewModel(app: Application, handle: SavedStateHandle) : AndroidViewModel(app) {

    private val repository = (app as ArabicUiEditorApp).container.projects
    private val projectId: String = handle.get<String>("projectId").orEmpty()
    private val libraryRepo = (app as ArabicUiEditorApp).container.library

    private val _userComponents = MutableStateFlow<List<UserComponent>>(emptyList())
    /** المكتبة الشخصية (مشتركة بين كل المشاريع). */
    val userComponents: StateFlow<List<UserComponent>> = _userComponents.asStateFlow()

    private val _state = MutableStateFlow<EditorState>(EditorState.Loading)
    val state: StateFlow<EditorState> = _state.asStateFlow()

    private val _saveFailed = MutableStateFlow(false)
    val saveFailed: StateFlow<Boolean> = _saveFailed.asStateFlow()

    private val _currentScreenId = MutableStateFlow<String?>(null)
    val currentScreenId: StateFlow<String?> = _currentScreenId.asStateFlow()

    private val _selectedId = MutableStateFlow<String?>(null)
    val selectedId: StateFlow<String?> = _selectedId.asStateFlow()

    private val history = EditHistory<DesignSnapshot>()
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()
    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private var dirty = false
    private var saveJob: Job? = null

    init {
        viewModelScope.launch {
            _userComponents.value = try {
                withContext(Dispatchers.IO) { libraryRepo.list() }
            } catch (e: Exception) {
                emptyList()
            }
        }
        viewModelScope.launch {
            val project = try {
                withContext(Dispatchers.IO) { repository.load(projectId) }
            } catch (e: Exception) {
                null
            }
            if (project == null) {
                _state.value = EditorState.NotFound
            } else {
                _currentScreenId.value = project.effectiveStartScreenId
                _state.value = EditorState.Ready(project)
                restoreHistory(project)
            }
        }
    }

    private fun str(id: Int): String = getApplication<Application>().getString(id)

    private fun readyProject(): Project? = (_state.value as? EditorState.Ready)?.project

    // ---- التحديد والتنقل ----

    fun selectScreen(id: String) {
        if (readyProject()?.screens?.none { it.id == id } != false) return
        _currentScreenId.value = id
        _selectedId.value = null
        _multi.value = emptySet()
    }

    fun selectElement(id: String?) {
        _selectedId.value = id
    }

    private val _multiMode = MutableStateFlow(false)
    /** وضع التحديد المتعدد في لوحة الطبقات. */
    val multiMode: StateFlow<Boolean> = _multiMode.asStateFlow()
    private val _multi = MutableStateFlow<Set<String>>(emptySet())
    val multi: StateFlow<Set<String>> = _multi.asStateFlow()

    fun setMultiMode(on: Boolean) {
        _multiMode.value = on
        _multi.value = emptySet()
    }

    fun toggleMulti(id: String) {
        _multi.value = if (id in _multi.value) _multi.value - id else _multi.value + id
    }

    /** يحاذي العناصر الحرة المحددة إلى الصندوق المحيط بها. خطوة تراجع واحدة. */
    fun alignMulti(edge: AlignEdge) {
        val project = readyProject() ?: return
        val screen = currentScreen() ?: return
        val layout = layoutOf(project, screen)
        val frames = _multi.value.filter { it in layout.freeIds }
            .mapNotNull { id -> layout.frames[id]?.let { id to it } }
        applyMoved(screen, layout, SmartAlign.alignGroup(frames, edge))
    }

    /** يزيح العناصر الحرة المحددة معًا بـ ([dx],[dy]) dp داخل حدود الشاشة (خطوة تراجع واحدة لكل ضغطة). */
    fun nudgeMulti(dx: Float, dy: Float) {
        val project = readyProject() ?: return
        val screen = currentScreen() ?: return
        val layout = layoutOf(project, screen)
        val frames = _multi.value.filter { it in layout.freeIds }
            .mapNotNull { id -> layout.frames[id]?.let { id to it } }
        applyMoved(screen, layout, SmartAlign.shiftGroup(frames, dx, dy, DesignRect(0f, 0f, layout.width, layout.height)))
    }

    /** يوزّع العناصر الحرة المحددة (3 فأكثر) بفجوات متساوية. */
    fun distributeMulti(horizontal: Boolean) {
        val project = readyProject() ?: return
        val screen = currentScreen() ?: return
        val layout = layoutOf(project, screen)
        val frames = _multi.value.filter { it in layout.freeIds }
            .mapNotNull { id -> layout.frames[id]?.let { id to it } }
        applyMoved(screen, layout, SmartAlign.distribute(frames, horizontal))
    }

    /** يضبط الفجوة بين العناصر الحرة المحددة إلى [gap] dp (أفقيًا أو عموديًا). خطوة تراجع واحدة. */
    fun spaceMulti(horizontal: Boolean, gap: Float) {
        val project = readyProject() ?: return
        val screen = currentScreen() ?: return
        val layout = layoutOf(project, screen)
        val frames = _multi.value.filter { it in layout.freeIds }
            .mapNotNull { id -> layout.frames[id]?.let { id to it } }
        applyMoved(screen, layout, SmartAlign.spaceBetween(frames, horizontal, gap.coerceIn(0f, 400f)))
    }

    /** يحاذي العناصر الحرة المحددة إلى آخر عنصر حُدِّد (هو يبقى مكانه). */
    fun alignMultiToLast(edge: AlignEdge) {
        val project = readyProject() ?: return
        val screen = currentScreen() ?: return
        val layout = layoutOf(project, screen)
        val ids = _multi.value.filter { it in layout.freeIds }
        val anchor = ids.lastOrNull() ?: return
        val frames = ids.mapNotNull { id -> layout.frames[id]?.let { id to it } }
        applyMoved(screen, layout, SmartAlign.alignToAnchor(frames, anchor, edge))
    }

    /** يحذف كل العناصر المحددة دفعة واحدة (خطوة تراجع واحدة). */
    fun deleteMulti() {
        val ids = _multi.value
        if (ids.isEmpty()) return
        val screen = currentScreen() ?: return
        editScreen(screen.id) { s ->
            var roots = s.elements
            for (id in ids) roots = ElementTree.remove(roots, id)
            s.copy(elements = roots)
        }
        _multi.value = emptySet()
        _selectedId.value = null
    }

    private fun applyMoved(screen: UiScreen, layout: LayoutResult, moved: Map<String, DesignRect>) {
        if (moved.isEmpty()) return
        editScreen(screen.id) { s ->
            var roots = s.elements
            for ((mid, r) in moved) {
                val content = layout.parentContentOf(mid)
                roots = ElementTree.update(roots, mid) { e ->
                    e.copy(
                        layout = e.layout.copy(
                            x = (r.x - content.x).roundToInt().toFloat(),
                            y = (r.y - content.y).roundToInt().toFloat()
                        )
                    )
                }
            }
            s.copy(elements = roots)
        }
    }

    // ---- إدارة الشاشات ----

    /** يضيف شاشة؛ [platform] (للمشروع المشترك) وإلا تتبع منصة الشاشة الحالية، فتنال حجم منصتها. */
    fun addScreen(platform: String? = null) {
        val project = readyProject() ?: return
        val base = getApplication<Application>().getString(R.string.editor_new_screen_name, project.screens.size + 1)
        val current = project.screens.firstOrNull { it.id == _currentScreenId.value }
        val plat = platform ?: com.arabicuieditor.data.model.Platforms.ofScreen(project, current)
        var screen = com.arabicuieditor.data.model.Platforms.newScreen(ScreenOps.uniqueName(project.screens, base), plat)
        if (project.platform == com.arabicuieditor.data.model.Platforms.BOTH) screen = screen.copy(platform = plat)
        edit { it.copy(screens = it.screens + screen) }
        _currentScreenId.value = screen.id
        _selectedId.value = null
    }

    /** يضيف شاشات قالب إلى المشروع (لا يمسّ الموجود) وينتقل إلى أولاها. خطوة تراجع واحدة. */
    fun addTemplate(template: com.arabicuieditor.data.model.AppTemplate) {
        val project = readyProject() ?: return
        val current = project.screens.firstOrNull { it.id == _currentScreenId.value }
        val plat = com.arabicuieditor.data.model.Platforms.ofScreen(project, current)
        val built = if (plat == com.arabicuieditor.data.model.Platforms.WINDOWS)
            com.arabicuieditor.data.model.WindowsTemplates.build(template, project.screens) { str(it) }
        else com.arabicuieditor.data.model.Templates.build(template, project.screens) { str(it) }
        val added = if (project.platform == com.arabicuieditor.data.model.Platforms.BOTH) built.map { it.copy(platform = plat) } else built
        if (added.isEmpty()) return
        edit { it.copy(screens = it.screens + added) }
        _currentScreenId.value = added.first().id
        _selectedId.value = null
    }

    fun renameScreen(id: String, name: String) {
        if (name.isBlank()) return
        edit { it.copy(screens = ScreenOps.rename(it.screens, id, name)) }
    }

    fun duplicateScreen(id: String) {
        val project = readyProject() ?: return
        val (list, copyId) = ScreenOps.duplicate(project.screens, id, str(R.string.copy_suffix)) ?: return
        edit { it.copy(screens = list) }
        _currentScreenId.value = copyId
        _selectedId.value = null
    }

    /** يحذف شاشة (لا تُحذف الشاشة الوحيدة). يعيد true إن حُذفت. */
    fun deleteScreen(id: String): Boolean {
        val project = readyProject() ?: return false
        val result = ScreenOps.delete(project.screens, id, project.startScreenId) ?: return false
        edit { it.copy(screens = result.screens, startScreenId = result.startScreenId) }
        if (_currentScreenId.value == id || result.screens.none { it.id == _currentScreenId.value }) {
            _currentScreenId.value = result.showScreenId
            _selectedId.value = null
        }
        return true
    }

    fun setStartScreen(id: String) {
        edit { p -> if (p.screens.any { it.id == id }) p.copy(startScreenId = id) else p }
    }

    // ---- نظام التصميم ----

    fun setDesignColor(name: String, argb: Int) {
        if (name !in Tokens.colorNames) return
        edit("ds:color:$name") { it.copy(designSystem = it.designSystem.withColor(name, argb)) }
    }

    fun setDesignRadius(name: String, dp: Int) {
        if (name !in Tokens.radiusNames) return
        edit("ds:radius:$name") { it.copy(designSystem = it.designSystem.withRadius(name, dp)) }
    }

    fun setDesignTextSize(name: String, sp: Int) {
        if (name !in Tokens.textNames) return
        edit("ds:text:$name") { it.copy(designSystem = it.designSystem.withTextSize(name, sp)) }
    }

    /** يطبّق سمة جاهزة (كل الألوان) ويبقي الزوايا وأحجام النصوص. */
    fun applyDesignTheme(themeId: String) {
        val theme = DesignThemes.all.firstOrNull { it.id == themeId } ?: return
        edit { it.copy(designSystem = it.designSystem.copy(colors = theme.colors).completed()) }
    }

    fun resetDesignSystem() {
        edit { it.copy(designSystem = DesignSystem.DEFAULT) }
    }

    // ---- المحاذاة الذكية ----

    /** إعدادات الالتقاط والشبكة؛ إعداد عرض لا يدخل في التراجع. */
    fun setSnapObjects(enabled: Boolean) {
        edit { it.copy(snapObjects = enabled) }
    }

    fun setGridSize(size: Int) {
        if (size !in ALLOWED_GRIDS) return
        edit { it.copy(gridSize = size) }
    }

    /** يحاذي العنصر الحر المحدد داخل منطقة محتوى أبيه. */
    fun alignSelected(edge: AlignEdge) {
        val id = _selectedId.value ?: return
        val project = readyProject() ?: return
        val screen = currentScreen() ?: return
        val layout = layoutOf(project, screen)
        if (id !in layout.freeIds) return
        val frame = layout.frames[id] ?: return
        setElementRect(id, SmartAlign.alignIn(frame, layout.parentContentOf(id), edge))
    }

    /**
     * يوزّع العناصر الحرة المتشاركة مع العنصر المحدد في الأب نفسه بفجوات متساوية (الأول والأخير ثابتان).
     * يحتاج 3 عناصر حرة على الأقل. خطوة تراجع واحدة.
     */
    fun distributeSelected(horizontal: Boolean) {
        val id = _selectedId.value ?: return
        val project = readyProject() ?: return
        val screen = currentScreen() ?: return
        val layout = layoutOf(project, screen)
        if (id !in layout.freeIds) return
        val parent = layout.parentOf[id]
        val frames = layout.freeIds
            .filter { layout.parentOf[it] == parent }
            .mapNotNull { sid -> layout.frames[sid]?.let { sid to it } }
        val moved = SmartAlign.distribute(frames, horizontal)
        if (moved.isEmpty()) return
        val content = layout.parentContentOf(id)
        editScreen(screen.id) { s ->
            var roots = s.elements
            for ((mid, r) in moved) {
                roots = ElementTree.update(roots, mid) { e ->
                    e.copy(
                        layout = e.layout.copy(
                            x = (r.x - content.x).roundToInt().toFloat(),
                            y = (r.y - content.y).roundToInt().toFloat()
                        )
                    )
                }
            }
            s.copy(elements = roots)
        }
    }

    /** يضبط حجم المعاينة؛ 0 يعني العودة إلى حجم تصميم الشاشة. لا يدخل في سجل التراجع. */
    fun setPreviewSize(width: Float, height: Float) {
        val valid = width > 0f && height > 0f
        val w = if (valid) width.coerceIn(MIN_SCREEN_DP, MAX_SCREEN_DP) else 0f
        val h = if (valid) height.coerceIn(MIN_SCREEN_DP, MAX_SCREEN_DP) else 0f
        edit { it.copy(previewWidth = w, previewHeight = h) }
    }

    /** حجم التصميم الأساسي للشاشة (المرجع الذي يُقاس عليه سلوك التثبيت عند تغيّر المعاينة). */
    fun setScreenSize(screenId: String, width: Float, height: Float) {
        val w = width.coerceIn(MIN_SCREEN_DP, MAX_SCREEN_DP)
        val h = height.coerceIn(MIN_SCREEN_DP, MAX_SCREEN_DP)
        editScreen(screenId) { it.copy(width = w, height = h) }
    }

    fun setScreenLayout(layout: ChildLayout) {
        val screen = currentScreen() ?: return
        editScreen(screen.id) { it.copy(childLayout = layout) }
    }

    /** يضبط خاصية في تخطيط جذر الشاشة (محاذاة، مسافة، توزيع، مسافات داخلية). */
    fun setScreenProperty(key: String, value: String) {
        val screen = currentScreen() ?: return
        val def = PropertyRegistry.def(key) ?: return
        if (SCREEN_TYPE !in def.appliesTo) return
        val normalized = PropertyRegistry.normalize(key, value) ?: return
        editScreen(screen.id, key = "screenprop:${screen.id}:$key") { it.withProp(key, normalized) }
    }

    // ---- تعديل التصميم ----

    /**
     * يضيف عنصرًا ويحدده. ([centerX], [centerY]) بإحداثيات الشاشة عند المعاينة الحالية.
     * [atPoint] true عند الإفلات بالسحب: يدخل أعمق حاوية تحت النقطة وبترتيب الإفلات في الصف/العمود.
     * false عند النقر: يدخل الحاوية المحددة (أو حاوية العنصر المحدد)، وإلا الجذر.
     */
    fun addElement(type: String, centerX: Float, centerY: Float, atPoint: Boolean = false) {
        val label = str(elementLabelRes(type))
        insertElements(listOf(newElement(type, 0f, 0f, label)), centerX, centerY, atPoint)
    }

    /** يضيف مكوّنًا جاهزًا من المكتبة (عنصر أو عدة عناصر) ويحدد أول عنصر فيه. */
    fun addPreset(preset: ComponentPreset, centerX: Float, centerY: Float, atPoint: Boolean = false) {
        val built = preset.build { str(it) }
        insertElements(built, centerX, centerY, atPoint)
    }

    // ---- نسخ ولصق بين الشاشات ----

    private val _clipboard = MutableStateFlow<List<UiElement>>(emptyList())
    /** العناصر المنسوخة (بأبنائها) في ذاكرة المحرر؛ تبقى عند تبديل الشاشات. فارغة = لا شيء منسوخ. */
    val clipboard: StateFlow<List<UiElement>> = _clipboard.asStateFlow()

    fun copySelected() {
        val screen = currentScreen() ?: return
        _clipboard.value = listOfNotNull(_selectedId.value?.let { ElementTree.find(screen.elements, it) })
    }

    /** ينسخ كل العناصر المحددة في وضع التحديد المتعدد (دون أبناء عنصر محدد معه)، بترتيبها في الشاشة. */
    fun copyMulti() {
        val screen = currentScreen() ?: return
        _clipboard.value = ElementOps.topMost(screen.elements, _multi.value)
    }

    /** يلصق نسخة بمعرّفات جديدة في الشاشة الحالية (مثل إضافة عنصر). */
    fun pasteElement(centerX: Float, centerY: Float) {
        val items = _clipboard.value
        if (items.isEmpty()) return
        insertElements(items.map { ElementTree.reId(it) }, centerX, centerY, atPoint = false)
    }

    // ---- المكتبة الشخصية ----

    /** يحفظ العنصر المحدد (بأبنائه) في المكتبة الشخصية باسم [name]. لا يغيّر المشروع ولا التراجع. */
    fun saveSelectedToLibrary(name: String) {
        val screen = currentScreen() ?: return
        val element = _selectedId.value?.let { ElementTree.find(screen.elements, it) } ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            try {
                _userComponents.value = withContext(Dispatchers.IO) { libraryRepo.add(name, LibraryLink.untag(element)) }
            } catch (_: Exception) {
                // فشل الحفظ لا يمسّ التصميم؛ تبقى القائمة كما هي.
            }
        }
    }

    /** يدرج نسخة بمعرّفات جديدة من مكوّن شخصي في الشاشة الحالية (مثل [addPreset]). */
    fun addUserComponent(component: UserComponent, centerX: Float, centerY: Float, atPoint: Boolean = false) {
        insertElements(listOf(LibraryLink.tag(ElementTree.reId(component.root), component.id)), centerX, centerY, atPoint)
    }

    /** يحدّث كل نسخ المكوّن [componentId] في كل شاشات المشروع من نسخته الحالية في المكتبة (خطوة تراجع واحدة). */
    fun updateInstancesFromLibrary(componentId: String) {
        val source = _userComponents.value.firstOrNull { it.id == componentId }?.root ?: return
        edit { p ->
            p.copy(screens = p.screens.map { s ->
                s.copy(elements = LibraryLink.refresh(s.elements, componentId, source))
            })
        }
    }

    /** يحفظ تعديلات العنصر المحدد (نسخة مرتبطة) داخل مكوّنها في المكتبة. */
    fun updateLibraryFromSelected() {
        val screen = currentScreen() ?: return
        val element = _selectedId.value?.let { ElementTree.find(screen.elements, it) } ?: return
        val componentId = LibraryLink.linkedId(element) ?: return
        viewModelScope.launch {
            try {
                _userComponents.value = withContext(Dispatchers.IO) {
                    libraryRepo.replaceRoot(componentId, LibraryLink.untag(element))
                }
            } catch (_: Exception) {
            }
        }
    }

    /** يفك ارتباط العنصر المحدد بالمكتبة (يبقى كما هو). */
    fun unlinkSelected() {
        val screen = currentScreen() ?: return
        val id = _selectedId.value ?: return
        editScreen(screen.id) { s ->
            s.copy(elements = ElementTree.update(s.elements, id) { LibraryLink.untag(it) })
        }
    }

    fun renameUserComponent(id: String, name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            try {
                _userComponents.value = withContext(Dispatchers.IO) { libraryRepo.rename(id, name) }
            } catch (_: Exception) {
            }
        }
    }

    fun deleteUserComponent(id: String) {
        viewModelScope.launch {
            try {
                _userComponents.value = withContext(Dispatchers.IO) { libraryRepo.delete(id) }
            } catch (_: Exception) {
            }
        }
    }

    private fun insertElements(raw: List<UiElement>, centerX: Float, centerY: Float, atPoint: Boolean) {
        val project = readyProject() ?: return
        val screen = currentScreen() ?: return
        val layout = layoutOf(project, screen)

        val parentId: String? = if (atPoint) {
            LayoutEngine.containerAt(layout, centerX, centerY)
        } else {
            addTargetForTap(screen)
        }
        val parentLayout = layoutKindOf(screen, parentId)
        val parentFrame = parentId?.let { layout.frames[it] } ?: DesignRect(0f, 0f, layout.width, layout.height)

        // النقر على «إضافة» داخل حاوية: يوضع العنصر في مركزها. أما الإفلات فعند النقطة نفسها.
        val cx = if (!atPoint && parentId != null) parentFrame.w / 2f else centerX - parentFrame.x
        val cy = if (!atPoint && parentId != null) parentFrame.h / 2f else centerY - parentFrame.y
        val placed = ElementOps.placeCentered(raw, cx, cy, parentFrame.w, parentFrame.h)
        val named = ElementOps.relinkBlockTargets(
            ElementTree.flatten(screen.elements),
            ElementOps.withUniqueNames(ElementTree.flatten(screen.elements), placed) { e -> str(elementLabelRes(e.type)) }
        )

        val flow = parentLayout == ChildLayout.COLUMN || parentLayout == ChildLayout.ROW
        val index: Int? = if (atPoint && flow) {
            val siblings = childrenOf(screen, parentId).map { it.id }
            LayoutEngine.dropIndex(layout, siblings, parentLayout == ChildLayout.COLUMN, centerX, centerY)
        } else if (!atPoint && flow) {
            // النقر على «إضافة»: يوضع العنصر الجديد مباشرة بعد العنصر المحدد (لا في آخر القائمة خارج الإطار).
            val sel = _selectedId.value
            childrenOf(screen, parentId).indexOfFirst { it.id == sel }.takeIf { it >= 0 }?.plus(1)
        } else null

        editScreen(screen.id) { s ->
            var roots = s.elements
            named.forEachIndexed { i, e ->
                roots = ElementTree.insert(roots, parentId, index?.plus(i), e)
            }
            s.copy(elements = roots)
        }
        _selectedId.value = named.firstOrNull()?.id
    }

    /** وجهة الإضافة بالنقر: الحاوية المحددة، أو أب العنصر المحدد، وإلا الجذر. */
    private fun addTargetForTap(screen: UiScreen): String? {
        val selected = _selectedId.value?.let { ElementTree.find(screen.elements, it) } ?: return null
        return if (ElementTree.canContain(selected.type)) selected.id
        else ElementTree.locate(screen.elements, selected.id)?.parentId
    }

    private fun layoutKindOf(screen: UiScreen, parentId: String?): ChildLayout =
        if (parentId == null) screen.childLayout
        else ElementTree.find(screen.elements, parentId)?.childLayout ?: ChildLayout.ABSOLUTE

    private fun childrenOf(screen: UiScreen, parentId: String?): List<UiElement> =
        if (parentId == null) screen.elements
        else ElementTree.find(screen.elements, parentId)?.children.orEmpty()

    /**
     * يضبط إطار عنصر. [rect] بإحداثيات الشاشة عند المعاينة الحالية.
     * - الموضع يُخزَّن محليًا ويتغيّر فقط للعنصر الحر (أبوه بتخطيط حر).
     * - البُعد الذي تغيّر فقط يصبح ثابتًا؛ فتحريك عنصر «ملء الأب» لا يفقد نمطه.
     */
    fun setElementRect(elementId: String, rect: DesignRect) {
        val project = readyProject() ?: return
        val screen = currentScreen() ?: return
        val layout = layoutOf(project, screen)
        val frame = layout.frames[elementId] ?: return
        val content = layout.parentContentOf(elementId)
        val isFree = elementId in layout.freeIds
        editScreen(screen.id, key = "rect:$elementId") { s ->
            s.copy(elements = ElementTree.update(s.elements, elementId) { e ->
                var l = e.layout
                if (isFree) {
                    l = l.copy(
                        x = (rect.x - content.x).roundToInt().toFloat(),
                        y = (rect.y - content.y).roundToInt().toFloat()
                    )
                }
                if (rect.w != frame.w) l = l.copy(width = SizeSpec.fixed(rect.w.roundToInt().toFloat()))
                if (rect.h != frame.h) l = l.copy(height = SizeSpec.fixed(rect.h.roundToInt().toFloat()))
                e.copy(layout = l)
            })
        }
    }

    /** يغيّر نمط بُعد العنصر المحدد (ثابت، ملء الأب، حسب المحتوى، نسبة) مع حفظ حجمه الحالي. */
    fun setSizeMode(elementId: String, axis: Axis, mode: SizeMode) {
        val project = readyProject() ?: return
        val screen = currentScreen() ?: return
        val layout = layoutOf(project, screen)
        val frame = layout.frames[elementId] ?: return
        val content = layout.parentContentOf(elementId)
        val frameSize = if (axis == Axis.HORIZONTAL) frame.w else frame.h
        val available = if (axis == Axis.HORIZONTAL) content.w else content.h
        editScreen(screen.id) { s ->
            s.copy(elements = ElementTree.update(s.elements, elementId) {
                LayoutEditing.withSizeMode(it, axis, mode, frameSize, available)
            })
        }
    }

    fun setPercent(elementId: String, axis: Axis, percent: Int) {
        val screen = currentScreen() ?: return
        editScreen(screen.id, key = "percent:$elementId:$axis") { s ->
            s.copy(elements = ElementTree.update(s.elements, elementId) { LayoutEditing.withPercent(it, axis, percent) })
        }
    }

    /** يغيّر طريقة ترتيب أبناء حاوية. */
    fun setChildLayout(elementId: String, layout: ChildLayout) {
        val screen = currentScreen() ?: return
        editScreen(screen.id) { s ->
            s.copy(elements = ElementTree.update(s.elements, elementId) { e ->
                if (ElementTree.canContain(e.type)) e.copy(childLayout = layout) else e
            })
        }
    }

    /**
     * يضبط خاصية عنصر بعد التحقق منها عبر [PropertyRegistry]. القيم غير الصالحة تُتجاهل.
     * الاسم الداخلي الفارغ مسموح؛ تعرض الواجهة حينها اسم نوع العنصر.
     */
    fun setProperty(elementId: String, key: String, value: String) {
        val screen = currentScreen() ?: return
        val normalized = PropertyRegistry.normalize(key, value) ?: return
        editScreen(screen.id, key = "prop:$elementId:$key") { s ->
            s.copy(elements = ElementTree.update(s.elements, elementId) { it.withProp(key, normalized) })
        }
    }

    /** مجلد موارد هذا المشروع (الصور المستوردة). */
    val imagesDir: java.io.File get() = repository.resourcesDir(projectId)

    /** يستورد صورة من [uri] ويربطها بالعنصر. [onDone] يستلم نجاح العملية على الخيط الرئيسي. */
    fun importImage(elementId: String, uri: android.net.Uri, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val name = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.arabicuieditor.data.storage.ImageImporter.import(getApplication(), uri, imagesDir)
            }
            if (name != null) setProperty(elementId, PropertyKeys.IMAGE_SRC, name)
            onDone(name != null)
        }
    }

    /** يضبط إجراء «عند النقر» لعنصر (انتقال إلى شاشة، رجوع، أو بلا إجراء). خطوة تراجع واحدة. */
    fun setLongPressAction(elementId: String, action: ClickAction) {
        val screen = currentScreen() ?: return
        editScreen(screen.id, key = "long:$elementId") { s ->
            s.copy(elements = ElementTree.update(s.elements, elementId) {
                Interactions.withAction(it, Interactions.TRIGGER_LONG_PRESS, action)
            })
        }
    }

    fun setClickAction(elementId: String, action: ClickAction) {
        val screen = currentScreen() ?: return
        editScreen(screen.id, key = "click:$elementId") { s ->
            s.copy(elements = ElementTree.update(s.elements, elementId) { Interactions.withClickAction(it, action) })
        }
    }

    /** يضبط (أو يمسح بـ null) ربط حافة عنصر داخل حاوية «قيود». دمج التعديلات المتتالية في خطوة تراجع. */
    fun setAnchor(elementId: String, edge: AnchorEdge, anchor: Anchor?) {
        val screen = currentScreen() ?: return
        editScreen(screen.id, key = "anchor:$elementId:${edge.key}") { s ->
            s.copy(elements = ElementTree.update(s.elements, elementId) { Constraints.write(it, edge, anchor) })
        }
    }

    fun deleteSelected() {
        val id = _selectedId.value ?: return
        val screen = currentScreen() ?: return
        editScreen(screen.id) { s -> s.copy(elements = ElementTree.remove(s.elements, id)) }
        _selectedId.value = null
    }

    fun duplicateSelected() {
        val id = _selectedId.value ?: return
        val screen = currentScreen() ?: return
        var copyId: String? = null
        val suffix = str(R.string.copy_suffix)
        editScreen(screen.id) { s ->
            s.copy(elements = ElementTree.transformSiblings(s.elements, id) { siblings ->
                val result = ElementOps.duplicate(siblings, id, DUPLICATE_OFFSET, suffix, s.elements)
                if (result == null) siblings else {
                    copyId = result.second
                    result.first
                }
            })
        }
        copyId?.let { _selectedId.value = it }
    }

    fun reorderSelected(op: ReorderOp) {
        val id = _selectedId.value ?: return
        val screen = currentScreen() ?: return
        editScreen(screen.id) { s ->
            s.copy(elements = ElementTree.transformSiblings(s.elements, id) { siblings ->
                when (op) {
                    ReorderOp.FORWARD -> ElementOps.moveForward(siblings, id)
                    ReorderOp.BACKWARD -> ElementOps.moveBackward(siblings, id)
                    ReorderOp.TO_FRONT -> ElementOps.bringToFront(siblings, id)
                    ReorderOp.TO_BACK -> ElementOps.sendToBack(siblings, id)
                }
            })
        }
    }

    /** يغلّف العنصر المحدد بحاوية جديدة بالتخطيط المطلوب (صف/عمود/صندوق/حر) ويحدد الحاوية. */
    fun wrapSelected(layout: ChildLayout) {
        val id = _selectedId.value ?: return
        val project = readyProject() ?: return
        val screen = currentScreen() ?: return
        val frame = layoutOf(project, screen).frames[id] ?: return
        val containerId = newId()
        val name = ElementOps.uniqueName(ElementTree.flatten(screen.elements), str(R.string.element_container))
        val wrapped = LayoutEditing.wrap(screen.elements, id, layout, containerId, name, frame.w, frame.h) ?: return
        editScreen(screen.id) { it.copy(elements = wrapped) }
        _selectedId.value = containerId
    }

    /** يجمّع العناصر الحرة الجذرية المحددة (اثنان فأكثر) في حاوية واحدة تُحرَّك كوحدة. خطوة تراجع واحدة. */
    fun groupMulti() {
        val project = readyProject() ?: return
        val screen = currentScreen() ?: return
        val layout = layoutOf(project, screen)
        val ids = _multi.value.filter { it in layout.freeIds && layout.parentOf[it] == null }.toSet()
        if (ids.size < 2) return
        val frames = ids.mapNotNull { id -> layout.frames[id]?.let { id to GroupFrame(it.x, it.y, it.w, it.h) } }.toMap()
        val containerId = newId()
        val name = ElementOps.uniqueName(ElementTree.flatten(screen.elements), str(R.string.group_name))
        val grouped = LayoutEditing.group(screen.elements, ids, frames, containerId, name) ?: return
        editScreen(screen.id) { it.copy(elements = grouped) }
        setMultiMode(false)
        _selectedId.value = containerId
    }

    /** يفك الحاوية المحددة: أبناؤها يحلّون محلها في أبيها. */
    fun unwrapSelected() {
        val id = _selectedId.value ?: return
        val project = readyProject() ?: return
        val screen = currentScreen() ?: return
        val layout = layoutOf(project, screen)
        val container = ElementTree.find(screen.elements, id) ?: return
        val unwrapped = LayoutEditing.unwrap(screen.elements, id, parentIsAbsolute = id in layout.freeIds) ?: return
        editScreen(screen.id) { it.copy(elements = unwrapped) }
        _selectedId.value = container.children.firstOrNull()?.id
    }

    /**
     * إفلات عنصر مسحوب عند النقطة ([x], [y]) بإحداثيات الشاشة:
     * - فوق حاوية أخرى (أو خارج حاويته إلى الجذر): ينتقل إليها.
     * - داخل حاويته نفسها في صف/عمود: يُعاد ترتيبه حسب النقطة.
     * - داخل حاويته الحرة: لا شيء (حُدِّث موضعه أثناء السحب).
     */
    fun dropElement(elementId: String, x: Float, y: Float) {
        val project = readyProject() ?: return
        val screen = currentScreen() ?: return
        val layout = layoutOf(project, screen)
        val location = ElementTree.locate(screen.elements, elementId) ?: return
        val element = ElementTree.find(screen.elements, elementId) ?: return
        val exclude = ElementTree.descendantIds(element) + elementId
        val target = LayoutEngine.containerAt(layout, x, y, exclude)
        val targetLayout = layoutKindOf(screen, target)
        val isFlow = targetLayout == ChildLayout.COLUMN || targetLayout == ChildLayout.ROW

        if (target == location.parentId) {
            if (!isFlow) return
            val siblings = childrenOf(screen, target).filter { it.id != elementId }.map { it.id }
            val newIndex = LayoutEngine.dropIndex(layout, siblings, targetLayout == ChildLayout.COLUMN, x, y)
            if (newIndex == location.index) return
            val moved = LayoutEditing.moveTo(screen.elements, elementId, target, newIndex) ?: return
            editScreen(screen.id) { it.copy(elements = moved) }
            return
        }

        val frame = layout.frames[elementId] ?: return
        val parentContent = layout.contents[target ?: LayoutEngine.ROOT]
            ?: DesignRect(0f, 0f, layout.width, layout.height)
        val index = if (isFlow) {
            val siblings = childrenOf(screen, target).map { it.id }
            LayoutEngine.dropIndex(layout, siblings, targetLayout == ChildLayout.COLUMN, x, y)
        } else null
        val moved = LayoutEditing.moveTo(
            screen.elements, elementId, target, index,
            localX = (frame.x - parentContent.x).roundToInt().toFloat(),
            localY = (frame.y - parentContent.y).roundToInt().toFloat()
        ) ?: return
        editScreen(screen.id) { it.copy(elements = moved) }
    }

    private fun currentScreen(): UiScreen? {
        val project = readyProject() ?: return null
        return project.screens.firstOrNull { it.id == _currentScreenId.value }
            ?: project.screens.firstOrNull()
    }

    private fun layoutOf(project: Project, screen: UiScreen): LayoutResult {
        val (w, h) = project.previewSizeFor(screen)
        return LayoutEngine.layout(screen, w, h)
    }

    private fun editScreen(screenId: String, key: String? = null, transform: (UiScreen) -> UiScreen) {
        edit(key) { p -> p.copy(screens = p.screens.map { if (it.id == screenId) transform(it) else it }) }
    }

    // ---- التراجع والإعادة ----

    fun undo() {
        val current = readyProject() ?: return
        val previous = history.undo(current.snapshot()) ?: return
        applySnapshot(current, previous)
    }

    fun redo() {
        val current = readyProject() ?: return
        val next = history.redo(current.snapshot()) ?: return
        applySnapshot(current, next)
    }

    private fun applySnapshot(current: Project, snapshot: DesignSnapshot) {
        commit(
            current.copy(
                screens = snapshot.screens,
                startScreenId = snapshot.startScreenId,
                designSystem = snapshot.designSystem
            )
        )
        // لا نترك تحديدًا أو شاشة حالية تشير إلى شيء اختفى بعد التراجع.
        if (snapshot.screens.none { it.id == _currentScreenId.value }) {
            _currentScreenId.value = snapshot.screens.firstOrNull()?.id
        }
        val visible = snapshot.screens.firstOrNull { it.id == _currentScreenId.value }
        val selected = _selectedId.value
        if (visible == null || selected == null || !ElementTree.contains(visible.elements, selected)) {
            _selectedId.value = null
        }
        refreshHistoryFlags()
    }

    /** يستعيد سجل التراجع المحفوظ لهذا المشروع (إن وُجد وسليم). أي فشل يُتجاهل. */
    private suspend fun restoreHistory(base: Project) {
        try {
            val decoded = withContext(Dispatchers.IO) {
                repository.readHistory(projectId)?.let { HistoryCodec.decode(it) }?.let { (u, r) ->
                    fun toSnap(text: String): DesignSnapshot? = try {
                        ProjectJsonCodec.decode(text).snapshot()
                    } catch (_: Exception) { null }
                    u.mapNotNull(::toSnap) to r.mapNotNull(::toSnap)
                }
            }
            if (decoded != null && !history.canUndo && !history.canRedo) {
                history.restore(decoded.first, decoded.second)
                refreshHistoryFlags()
            }
        } catch (_: Exception) {
        }
    }

    /** يكتب سجل التراجع (آخر خطوات فقط) بجوار المشروع. */
    private fun persistHistoryOf(base: Project, u: List<DesignSnapshot>, r: List<DesignSnapshot>) {
        try {
            fun enc(s: DesignSnapshot) = ProjectJsonCodec.encode(
                base.copy(screens = s.screens, startScreenId = s.startScreenId, designSystem = s.designSystem)
            )
            repository.writeHistory(projectId, HistoryCodec.encode(u.map(::enc), r.map(::enc)))
        } catch (_: Exception) {
        }
    }

    private fun refreshHistoryFlags() {
        _canUndo.value = history.canUndo
        _canRedo.value = history.canRedo
    }

    // ---- الحفظ التلقائي ----

    /**
     * يطبّق تعديلًا على المشروع ويسجّله في سجل التراجع ثم يجدول حفظه.
     * [key] يدمج التعديلات المتتالية المتشابهة في خطوة تراجع واحدة. التعديل الذي لا يغيّر شيئًا يُتجاهل.
     */
    fun edit(key: String? = null, transform: (Project) -> Project) {
        val current = _state.value as? EditorState.Ready ?: return
        val next = transform(current.project)
        if (next == current.project) return
        if (next.snapshot() != current.project.snapshot()) {
            history.record(current.project.snapshot(), key)
            refreshHistoryFlags()
        }
        commit(next)
    }

    private fun commit(project: Project) {
        _state.value = EditorState.Ready(project)
        dirty = true
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(AUTOSAVE_DELAY_MS)
            saveNow()
        }
    }

    /** يحفظ فورًا إن وُجدت تعديلات غير محفوظة. */
    fun flush() {
        saveJob?.cancel()
        if (dirty) {
            viewModelScope.launch { saveNow() }
        }
    }

    private suspend fun saveNow() {
        val snapshot = (_state.value as? EditorState.Ready)?.project ?: return
        dirty = false
        try {
            val (hu, hr) = history.export(HistoryCodec.MAX_UNDO, HistoryCodec.MAX_REDO)
            val saved = withContext(Dispatchers.IO) {
                val s = repository.save(snapshot)
                persistHistoryOf(snapshot, hu, hr)
                s
            }
            _saveFailed.value = false
            // نحدّث وقت التعديل فقط كي لا نمسح تعديلات حدثت أثناء الحفظ.
            _state.update { s ->
                if (s is EditorState.Ready) EditorState.Ready(s.project.copy(updatedAt = saved.updatedAt)) else s
            }
        } catch (e: CancellationException) {
            // أُلغي الحفظ بسبب تعديل أحدث؛ الحفظ التالي سيشمله.
            dirty = true
            throw e
        } catch (e: Exception) {
            dirty = true
            _saveFailed.value = true
        }
    }

    override fun onCleared() {
        // آخر فرصة: حفظ متزامن لأن viewModelScope يُلغى الآن.
        if (dirty) {
            val project = (_state.value as? EditorState.Ready)?.project
            if (project != null) {
                try {
                    repository.save(project)
                    val (u, r) = history.export(HistoryCodec.MAX_UNDO, HistoryCodec.MAX_REDO)
                    persistHistoryOf(project, u, r)
                } catch (_: Exception) {
                }
            }
        }
        super.onCleared()
    }

    private companion object {
        const val AUTOSAVE_DELAY_MS = 400L
        const val DUPLICATE_OFFSET = 12f
        const val MIN_SCREEN_DP = 200f
        const val MAX_SCREEN_DP = 1600f
    }
}
