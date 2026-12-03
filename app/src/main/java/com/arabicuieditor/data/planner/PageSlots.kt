package com.arabicuieditor.data.planner

import com.arabicuieditor.data.model.ElementTree
import com.arabicuieditor.data.model.ElementTypes
import com.arabicuieditor.data.model.Project
import com.arabicuieditor.data.model.PropertyKeys
import com.arabicuieditor.data.model.SizeMode

/** محتوى صفحة واحدة قابل للتخصيص (كله اختياري). */
data class PageContent(
    /** رقم الصفحة من 1 (بين الصفحات التي فيها محتوى فقط). */
    val number: Int,
    val screenId: String,
    val screenName: String,
    val contact: List<ContentSlot>,
    val texts: List<ContentSlot>,
    val images: List<ContentSlot>
) {
    val all: List<ContentSlot> get() = contact + texts + images
}

/**
 * يقسّم محتوى المشروع المولَّد صفحةً صفحة حسب ما يحويه القالب فعلًا: لا يُنشئ شيئًا ولا يغيّر التخطيط.
 * الأيقونات الصغيرة (أقل من 40 بكسل) لا تُعدّ صورًا، والنصوص الزخرفية (رمز أو حرف واحد) تُستبعد.
 */
object PageSlots {
    const val MAX_TEXTS = 8
    const val MAX_IMAGES = 6
    const val MIN_IMAGE_SIZE = 40f

    fun extract(project: Project): List<PageContent> {
        val out = ArrayList<PageContent>()
        for (s in project.screens) {
            val contact = ArrayList<ContentSlot>()
            val texts = ArrayList<Pair<Int, ContentSlot>>()
            val images = ArrayList<ContentSlot>()
            val seen = HashSet<String>()
            val frames = if (s.elements.isNotEmpty()) com.arabicuieditor.ui.editor.canvas.LayoutEngine.layout(s).frames else emptyMap()
            for (e in ElementTree.flatten(s.elements)) {
                val kind = ContentSlots.kindOf(e) ?: continue
                val cur = if (kind == SlotKind.IMAGE) "" else e.properties[PropertyKeys.TEXT].orEmpty()
                val slot = ContentSlots.slotOf(e, s, kind, frames[e.id])
                when (kind) {
                    SlotKind.IMAGE -> {
                        val w = e.layout.width
                        val h = e.layout.height
                        if (w.mode == SizeMode.FIXED && h.mode == SizeMode.FIXED &&
                            w.value >= MIN_IMAGE_SIZE && h.value >= MIN_IMAGE_SIZE && images.size < MAX_IMAGES
                        ) images += slot
                    }
                    SlotKind.TEXT -> {
                        val t = cur.trim()
                        if (e.type == ElementTypes.TEXT && t.length >= 2 && t.any { it.isLetter() } && seen.add(t)) {
                            texts += (e.properties[PropertyKeys.FONT_SIZE]?.toIntOrNull() ?: 14) to slot
                        }
                    }
                    else -> contact += slot
                }
            }
            val topTexts = texts.withIndex()
                .sortedWith(compareByDescending<IndexedValue<Pair<Int, ContentSlot>>> { it.value.first }.thenBy { it.index })
                .take(MAX_TEXTS).map { it.value.second }
            if (contact.isEmpty() && topTexts.isEmpty() && images.isEmpty()) continue
            out += PageContent(out.size + 1, s.id, s.name, contact, topTexts, images)
        }
        return out
    }
}
