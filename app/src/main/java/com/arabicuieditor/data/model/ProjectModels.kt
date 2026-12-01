package com.arabicuieditor.data.model

import java.util.UUID

/**
 * إصدار مخطط بيانات المشروع الحالي. يُرفع عند أي تغيير في صيغة JSON.
 * 1: المرحلة 2 (مشروع وشاشات بلا تخطيط).
 * 2: المرحلة 3 (تخطيط العناصر وأبعاد الشاشة).
 * 3: المرحلة 5 (شاشة البداية، حجم المعاينة، تخطيط الشاشة الجذري، تخطيطات Row/Column/Box، أبعاد نسبية).
 */
const val CURRENT_SCHEMA_VERSION = 4

/**
 * طريقة تحديد بُعد العنصر:
 * - FIXED: قيمة ثابتة بوحدة dp.
 * - MATCH_PARENT: يملأ المتاح داخل الأب.
 * - WRAP_CONTENT: بحجم محتواه (للعنصر الورقي يُستعمل value كحجم احتياطي).
 * - FRACTION: نسبة مئوية (value من 1 إلى 100) من المتاح داخل الأب.
 */
enum class SizeMode { FIXED, MATCH_PARENT, WRAP_CONTENT, FRACTION }

data class SizeSpec(val mode: SizeMode = SizeMode.FIXED, val value: Float = 0f) {
    companion object {
        fun fixed(value: Float) = SizeSpec(SizeMode.FIXED, value)
    }
}

/**
 * تموضع العنصر داخل أبيه. الوحدات dp.
 * [x] و[y] يُستخدمان عندما يكون ترتيب الأب ABSOLUTE؛ في الترتيبات المرنة لاحقًا
 * تُتجاهل الإحداثيات ويحدد الأب الموضع، وتبقى [width] و[height] تصف الحجم المطلوب.
 */
data class ElementLayout(
    val x: Float = 0f,
    val y: Float = 0f,
    val width: SizeSpec = SizeSpec.fixed(100f),
    val height: SizeSpec = SizeSpec.fixed(40f)
)

/**
 * كيف يرتّب العنصر (أو الشاشة) أبناءه:
 * - ABSOLUTE: تخطيط حر؛ موضع كل ابن (x, y) نسبةً إلى الأب.
 * - COLUMN: أبناء مرتبون عموديًا. ROW: أفقيًا. BOX: أبناء متراكبون بمحاذاة.
 * - CONSTRAINT: محجوز لمراحل لاحقة (غير منفّذ).
 */
enum class ChildLayout { ABSOLUTE, COLUMN, ROW, BOX, CONSTRAINT }

/** ربط حدث (مثل النقر) بإجراء. */
data class EventBinding(
    val id: String,
    val trigger: String,
    val action: String,
    val params: Map<String, String> = emptyMap()
)

/** عنصر واجهة (نص، زر، ...). قد يحتوي عناصر أبناء. */
data class UiElement(
    val id: String,
    val type: String,
    val layout: ElementLayout = ElementLayout(),
    val childLayout: ChildLayout = ChildLayout.ABSOLUTE,
    val properties: Map<String, String> = emptyMap(),
    val events: List<EventBinding> = emptyList(),
    val children: List<UiElement> = emptyList()
)

/** شاشة بأبعاد تصميم بوحدة dp (الافتراضي هاتف صغير 360×640). */
data class UiScreen(
    val id: String,
    val name: String,
    val width: Float = 360f,
    val height: Float = 640f,
    val elements: List<UiElement> = emptyList(),
    /** تخطيط جذر الشاشة؛ خصائصه (محاذاة، مسافات...) في [properties] بمفاتيح [PropertyKeys] نفسها. */
    val childLayout: ChildLayout = ChildLayout.ABSOLUTE,
    val properties: Map<String, String> = emptyMap(),
    /** منصة الشاشة داخل مشروع مشترك ([Platforms.BOTH]) فقط؛ فارغ = منصة المشروع نفسه. */
    val platform: String = ""
)

/**
 * مرجع إلى مورد (صورة، خط، ...) مخزّن كملف داخل مجلد resources للمشروع.
 * [path] نسبي لمجلد resources، فلا تُضمَّن الصور داخل JSON التصميم.
 */
data class ResourceRef(
    val id: String,
    val name: String,
    val type: String,
    val path: String
)

data class Project(
    val id: String,
    val name: String,
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val createdAt: Long,
    val updatedAt: Long,
    val screens: List<UiScreen> = emptyList(),
    val resources: List<ResourceRef> = emptyList(),
    /** شاشة البداية؛ null أو معرّف غير موجود يعني أول شاشة. */
    val startScreenId: String? = null,
    /** حجم المعاينة الحالي بوحدة dp؛ 0 يعني «حجم تصميم الشاشة نفسه». */
    val previewWidth: Float = 0f,
    val previewHeight: Float = 0f,
    /** نظام التصميم: ألوان وزوايا وأحجام نصوص مركزية تشير إليها العناصر بمراجع. */
    val designSystem: DesignSystem = DesignSystem.DEFAULT,
    /** التقاط العناصر إلى حواف ومراكز غيرها والتباعد المتساوي أثناء السحب. */
    val snapObjects: Boolean = true,
    /** حجم الشبكة بالـ dp؛ 0 يعني بلا شبكة. */
    val gridSize: Int = 0,
    /** المنصة المستهدفة: [Platforms.ANDROID] (الافتراضي) أو [Platforms.WINDOWS]. تصميم واجهات فقط. */
    val platform: String = Platforms.ANDROID,
    /** تقنية التصميم لمشاريع Windows (من [Platforms.WINDOWS_TECHS])؛ فارغة لمشاريع Android. */
    val uiTech: String = ""
) {
    /** معرّف شاشة البداية الفعلي (يتراجع إلى أول شاشة إن كان المخزَّن غير صالح). */
    val effectiveStartScreenId: String?
        get() = screens.firstOrNull { it.id == startScreenId }?.id ?: screens.firstOrNull()?.id
}

/** أنواع العناصر المدعومة وأحجامها الافتراضية (dp). */
object ElementTypes {
    const val TEXT = "text"
    const val BUTTON = "button"
    const val IMAGE = "image"
    const val INPUT = "input"
    const val CONTAINER = "container"
    const val CARD = "card"
    const val DIVIDER = "divider"
    const val SPACER = "spacer"
    const val LIST = "list"

    val all = listOf(TEXT, BUTTON, IMAGE, INPUT, CONTAINER, CARD, DIVIDER, SPACER, LIST)

    /** (العرض، الارتفاع) الافتراضيان. */
    fun defaultSize(type: String): Pair<Float, Float> = when (type) {
        TEXT -> 120f to 28f
        BUTTON -> 120f to 44f
        IMAGE -> 140f to 100f
        INPUT -> 200f to 48f
        CONTAINER -> 200f to 120f
        CARD -> 200f to 120f
        DIVIDER -> 200f to 12f
        SPACER -> 100f to 40f
        LIST -> 220f to 136f
        else -> 100f to 40f
    }
}

fun newId(): String = UUID.randomUUID().toString()

/** ينشئ عنصرًا جديدًا بحجمه الافتراضي عند (x, y). [label] هو النص الافتراضي للنص/الزر/حقل الإدخال. */
fun newElement(type: String, x: Float, y: Float, label: String): UiElement {
    val (w, h) = ElementTypes.defaultSize(type)
    val properties = when (type) {
        ElementTypes.TEXT, ElementTypes.BUTTON -> mapOf("text" to label)
        ElementTypes.INPUT -> mapOf("hint" to label)
        else -> emptyMap()
    }
    return UiElement(
        id = newId(),
        type = type,
        layout = ElementLayout(x, y, SizeSpec.fixed(w), SizeSpec.fixed(h)),
        properties = properties
    )
}

/** المنصات المدعومة لتصميم الواجهات. Windows إضافة مستقلة: لا يتغير شيء في مشاريع Android. */
object Platforms {
    const val ANDROID = "android"
    const val WINDOWS = "windows"
    /** مشروع مشترك: فيه شاشات Android وشاشات Windows معًا (لكل شاشة منصتها). */
    const val BOTH = "both"

    const val TECH_WINUI = "winui"
    const val TECH_WPF = "wpf"
    const val TECH_HTML = "html"
    const val TECH_FLUTTER = "flutter"
    val WINDOWS_TECHS = listOf(TECH_WINUI, TECH_WPF, TECH_HTML, TECH_FLUTTER)

    /** حجم نافذة Windows الافتراضي بوحدة dp. */
    const val WINDOWS_WIDTH = 1280f
    const val WINDOWS_HEIGHT = 720f

    fun normalize(platform: String?): String = when (platform) { WINDOWS -> WINDOWS; BOTH -> BOTH; else -> ANDROID }
    fun normalizeTech(tech: String?): String = if (tech in WINDOWS_TECHS) tech!! else ""

    /** هل يحوي المشروع شاشات Windows (مشروع Windows أو مشترك)؟ */
    fun hasWindows(platform: String): Boolean = platform == WINDOWS || platform == BOTH

    /** المنصة الفعلية لشاشة: في المشروع المشترك منصة الشاشة نفسها، وإلا منصة المشروع. */
    fun ofScreen(project: Project, screen: UiScreen?): String = when (project.platform) {
        BOTH -> if (screen?.platform == WINDOWS) WINDOWS else ANDROID
        else -> project.platform
    }

    /** شاشات منصة معيّنة (في غير المشترك: كل الشاشات). */
    fun screensOf(project: Project, platform: String): List<UiScreen> =
        if (project.platform == BOTH) project.screens.filter { ofScreen(project, it) == platform } else project.screens

    /**
     * نسخة من المشروع لمنصة واحدة (للتصدير): في المشترك تبقى شاشات تلك المنصة فقط.
     * غير المشترك يعود كما هو.
     */
    fun forPlatform(project: Project, platform: String): Project {
        if (project.platform != BOTH) return project
        val screens = screensOf(project, platform)
        val start = project.startScreenId?.takeIf { id -> screens.any { it.id == id } }
        return project.copy(platform = platform, screens = screens, startScreenId = start)
    }

    /** حجم الشاشة الأولى الافتراضي لمنصة. */
    fun newScreen(name: String, platform: String): UiScreen =
        if (platform == WINDOWS) UiScreen(id = newId(), name = name, width = WINDOWS_WIDTH, height = WINDOWS_HEIGHT)
        else UiScreen(id = newId(), name = name)
}

/** ينشئ مشروعًا جديدًا بشاشة أولى فارغة. مشاريع Windows تبدأ بنافذة 1280×720. */
fun newProject(
    name: String,
    firstScreenName: String,
    now: Long = System.currentTimeMillis(),
    platform: String = Platforms.ANDROID,
    uiTech: String = "",
    /** اسم شاشة Windows الأولى في المشروع المشترك. */
    windowsScreenName: String = firstScreenName
): Project {
    val kind = Platforms.normalize(platform)
    val screens = when (kind) {
        Platforms.WINDOWS -> listOf(Platforms.newScreen(firstScreenName, Platforms.WINDOWS))
        Platforms.BOTH -> listOf(
            Platforms.newScreen(firstScreenName, Platforms.ANDROID).copy(platform = Platforms.ANDROID),
            Platforms.newScreen(windowsScreenName, Platforms.WINDOWS).copy(platform = Platforms.WINDOWS)
        )
        else -> listOf(Platforms.newScreen(firstScreenName, Platforms.ANDROID))
    }
    return Project(
        id = newId(),
        name = name,
        createdAt = now,
        updatedAt = now,
        screens = screens,
        platform = kind,
        uiTech = if (Platforms.hasWindows(kind)) Platforms.normalizeTech(uiTech).ifEmpty { Platforms.TECH_WINUI } else ""
    )
}
