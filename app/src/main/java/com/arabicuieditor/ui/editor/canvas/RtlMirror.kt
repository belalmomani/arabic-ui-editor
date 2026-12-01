package com.arabicuieditor.ui.editor.canvas

import com.arabicuieditor.data.model.ElementTypes
import com.arabicuieditor.data.model.PropertyKeys
import com.arabicuieditor.data.model.TextAligns
import com.arabicuieditor.data.model.UiElement
import com.arabicuieditor.data.model.prop
import com.arabicuieditor.data.model.withProp

/**
 * معاينة اتجاه RTL: يعكس إطارات التخطيط أفقيًا داخل كل أب، ويقلب محاذاة النص بين البداية والنهاية.
 * للعرض فقط (المعاينة التفاعلية)؛ لا يغيّر المشروع ولا يُستعمل في التحرير. نقي بلا أندرويد.
 */
object RtlMirror {
    fun mirror(layout: LayoutResult): LayoutResult {
        val out = HashMap<String, DesignRect>(layout.frames.size)
        val screen = DesignRect(0f, 0f, layout.width, layout.height)
        for (id in layout.paintOrder) {
            val fr = layout.frames[id] ?: continue
            val parentId = layout.parentOf[id]
            val oldParent = if (parentId == null) screen else layout.frames[parentId] ?: screen
            val newParent = if (parentId == null) screen else out[parentId] ?: oldParent
            val relX = fr.x - oldParent.x
            out[id] = DesignRect(newParent.x + (oldParent.w - relX - fr.w), fr.y, fr.w, fr.h)
        }
        // أي إطار لم يرد في ترتيب الرسم يبقى كما هو.
        for ((id, fr) in layout.frames) out.putIfAbsent(id, fr)
        return LayoutResult(layout.width, layout.height, out, layout.paintOrder, layout.parentOf, layout.freeIds, layout.containers, layout.contents, layout.layouts)
    }

    private val TEXTUAL = setOf(ElementTypes.TEXT, ElementTypes.BUTTON, ElementTypes.INPUT, ElementTypes.LIST)

    /** يقلب محاذاة النص (بداية ↔ نهاية) للعناصر النصية؛ الوسط يبقى. */
    fun flipText(e: UiElement): UiElement {
        if (e.type !in TEXTUAL) return e
        return when (e.prop(PropertyKeys.TEXT_ALIGN)) {
            TextAligns.START -> e.withProp(PropertyKeys.TEXT_ALIGN, TextAligns.END)
            TextAligns.END -> e.withProp(PropertyKeys.TEXT_ALIGN, TextAligns.START)
            else -> e
        }
    }
}
