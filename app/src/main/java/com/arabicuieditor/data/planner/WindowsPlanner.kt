package com.arabicuieditor.data.planner

import com.arabicuieditor.R
import com.arabicuieditor.data.model.AppTemplate
import com.arabicuieditor.data.model.DesignSystem
import com.arabicuieditor.data.model.ElementTree
import com.arabicuieditor.data.model.ElementTypes
import com.arabicuieditor.data.model.Platforms
import com.arabicuieditor.data.model.Project
import com.arabicuieditor.data.model.PropertyKeys
import com.arabicuieditor.data.model.Tokens
import com.arabicuieditor.data.model.UiScreen
import com.arabicuieditor.data.model.WindowsTemplates
import com.arabicuieditor.data.model.newId
import com.arabicuieditor.data.model.withProp

/**
 * «الإنشاء التلقائي» لـ Windows: يختار المستخدم نوع التطبيق (قالب Windows جاهز) واسمه ولونه،
 * فيُبنى مشروع بنافذة 1280×720 وشاشات القالب مترابطة. بلا ذكاء اصطناعي ولا إنترنت.
 * [buildShared] يجمع مشروع Android (من [AppPlanner]) وشاشات Windows في مشروع مشترك واحد.
 */
object WindowsPlanner {
    val kinds: List<AppTemplate> get() = WindowsTemplates.all

    fun template(id: String): AppTemplate = kinds.firstOrNull { it.id == id } ?: kinds.first()

    /** أسماء شاشات القالب بالترتيب (لعرض «خريطة التطبيق»). */
    fun screenNames(template: AppTemplate, text: (Int) -> String): List<String> = template.screens.map { text(it.nameRes) }

    /** شاشات القالب بنافذة Windows، واسم التطبيق في شريط العنوان حيث يبدأ القالب بشريط عنوان. */
    fun screens(template: AppTemplate, name: String, text: (Int) -> String): List<UiScreen> {
        val built = WindowsTemplates.build(template, emptyList(), text)
        val sampleEmail = text(R.string.pc_profile_email)
        val samplePhone = text(R.string.fill_phone_sample)
        return built.mapIndexed { i, s0 ->
            // وسم البريد والهاتف النموذجيين (المفتاح الحر لا يُسجَّل في المكوّنات).
            var s = s0
            for (e in ElementTree.flatten(s0.elements)) {
                val tag = when {
                    e.type != ElementTypes.TEXT -> null
                    e.properties[PropertyKeys.TEXT] == sampleEmail -> ContentSlots.SLOT_EMAIL
                    e.properties[PropertyKeys.TEXT] == samplePhone -> ContentSlots.SLOT_PHONE
                    else -> null
                } ?: continue
                s = s.copy(elements = ElementTree.update(s.elements, e.id) { it.copy(properties = it.properties + (ContentSlots.SLOT_KEY to tag)) })
            }
            val startsWithTitleBar = template.screens.getOrNull(i)?.presetIds?.firstOrNull() == "win_title_bar"
            if (!startsWithTitleBar || s.elements.isEmpty()) s
            else s.copy(elements = s.elements.mapIndexed { j, e -> if (j == 0) withTitle(e, name) else e })
        }
    }

    fun build(
        template: AppTemplate, name: String, primary: Int, tech: String, text: (Int) -> String,
        now: Long = System.currentTimeMillis()
    ): Project {
        val clean = name.trim().take(60).ifEmpty { text(template.labelRes) }
        val screens = screens(template, clean, text)
        return Project(
            id = newId(), name = clean, createdAt = now, updatedAt = now, screens = screens,
            startScreenId = screens.first().id, platform = Platforms.WINDOWS,
            uiTech = Platforms.normalizeTech(tech).ifEmpty { Platforms.TECH_WINUI },
            designSystem = DesignSystem.DEFAULT.withColor(Tokens.PRIMARY, primary)
        )
    }

    /** مشروع مشترك: شاشات Android من مخطِّط التطبيق ثم شاشات قالب Windows، لكل شاشة منصتها. */
    fun buildShared(
        plan: AppPlan, windows: AppTemplate, tech: String, text: (Int) -> String,
        now: Long = System.currentTimeMillis()
    ): Project {
        val android = AppPlanner.build(plan, text, now)
        val win = screens(windows, android.name, text)
        return android.copy(
            screens = android.screens.map { it.copy(platform = Platforms.ANDROID) } + win.map { it.copy(platform = Platforms.WINDOWS) },
            platform = Platforms.BOTH,
            uiTech = Platforms.normalizeTech(tech).ifEmpty { Platforms.TECH_WINUI }
        )
    }

    private fun withTitle(bar: com.arabicuieditor.data.model.UiElement, title: String): com.arabicuieditor.data.model.UiElement {
        val firstText = ElementTree.flatten(listOf(bar)).firstOrNull { it.type == ElementTypes.TEXT } ?: return bar
        return ElementTree.update(listOf(bar), firstText.id) { it.withProp(PropertyKeys.TEXT, title) }.first()
    }
}
