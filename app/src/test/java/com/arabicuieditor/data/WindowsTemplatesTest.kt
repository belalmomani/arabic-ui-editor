package com.arabicuieditor.data

import com.arabicuieditor.data.export.WindowsProjectExporter
import com.arabicuieditor.data.model.ClickAction
import com.arabicuieditor.data.model.ElementTree
import com.arabicuieditor.data.model.Interactions
import com.arabicuieditor.data.model.Platforms
import com.arabicuieditor.data.model.Templates
import com.arabicuieditor.data.model.WindowsTemplates
import com.arabicuieditor.data.model.newProject
import com.arabicuieditor.ui.editor.canvas.LayoutEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WindowsTemplatesTest {
    private val text: (Int) -> String = { "t$it" }

    @Test fun everyTemplateBuildsWindowSizedScreensWithContent() {
        for (t in WindowsTemplates.all) {
            val screens = WindowsTemplates.build(t, emptyList(), text)
            assertEquals(t.id, t.screens.size, screens.size)
            for (s in screens) {
                assertEquals(1280f, s.width)
                assertEquals(720f, s.height)
                assertTrue("${t.id} empty screen", ElementTree.flatten(s.elements).size > 3)
                val r = LayoutEngine.layout(s)
                for ((id, f) in r.frames) assertTrue("${t.id}/$id", f.w > 0f && f.h > 0f)
            }
        }
    }

    @Test fun templateIdsAreUniqueAndSeparateFromAndroidTemplates() {
        val ids = WindowsTemplates.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ids.none { id -> Templates.all.any { it.id == id } })
        assertFalse(Templates.all.any { it.id.startsWith("tpl_win_") })
    }

    @Test fun adminAppIsLinkedAcrossThreeScreens() {
        val t = WindowsTemplates.all.first { it.id == "tpl_win_admin_app" }
        val screens = WindowsTemplates.build(t, emptyList(), text)
        assertEquals(3, screens.size)
        val ids = screens.map { it.id }.toSet()
        for (s in screens) {
            val targets = ElementTree.flatten(s.elements).mapNotNull { (Interactions.clickAction(it) as? ClickAction.Navigate)?.screenId }
            assertTrue("${s.name} has no navigation", targets.isNotEmpty())
            assertTrue(targets.all { it in ids })
        }
    }

    @Test fun everyTemplateExportsInEveryTechnology() {
        for (tech in Platforms.WINDOWS_TECHS) {
            val base = newProject("م", "ش", platform = Platforms.WINDOWS, uiTech = tech)
            val screens = WindowsTemplates.all.flatMap { WindowsTemplates.build(it, emptyList(), text) }
            val files = WindowsProjectExporter.files(base.copy(screens = screens))
            assertTrue(tech, files.isNotEmpty())
        }
    }

    @Test fun posAndPlayerTemplatesFitInsideTheWindow() {
        for (tid in listOf("tpl_win_pos", "tpl_win_player", "tpl_win_inventory", "tpl_win_editor", "tpl_win_chat", "tpl_win_calendar", "tpl_win_invoice", "tpl_win_kanban")) {
            val t = WindowsTemplates.all.first { it.id == tid }
            val s = WindowsTemplates.build(t, emptyList(), text).single()
            val r = LayoutEngine.layout(s)
            for ((id, f) in r.frames) {
                assertTrue("$tid/$id خارج النافذة: $f", f.x >= -1f && f.y >= -1f && f.right <= 1281f && f.bottom <= 721f)
            }
        }
    }
}
