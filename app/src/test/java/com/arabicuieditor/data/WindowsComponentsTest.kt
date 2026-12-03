package com.arabicuieditor.data

import com.arabicuieditor.data.export.WindowsProjectExporter
import com.arabicuieditor.data.model.ComponentLibrary
import com.arabicuieditor.data.model.ElementTree
import com.arabicuieditor.data.model.Platforms
import com.arabicuieditor.data.model.PresetCategory
import com.arabicuieditor.data.model.UiScreen
import com.arabicuieditor.data.model.newId
import com.arabicuieditor.data.model.newProject
import com.arabicuieditor.ui.editor.canvas.LayoutEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import javax.xml.parsers.DocumentBuilderFactory

class WindowsComponentsTest {
    private val presets get() = ComponentLibrary.byCategory(PresetCategory.WINDOWS)

    @Test fun coversTheRequestedKinds() {
        val ids = presets.map { it.id }.toSet()
        for (k in listOf("sidebar", "toolbar", "table", "dialog", "settings", "dashboard", "floating_panel", "login", "file_manager", "report",
            "menu_bar", "status_bar", "product_grid", "cart", "numpad", "pos_workspace",
            "player_progress", "player_controls", "now_playing", "playlist", "player_workspace",
            "filter_bar", "inventory_table", "pagination", "inventory_workspace",
            "format_bar", "find_bar", "editor_area", "editor_workspace")) {
            assertTrue("win_$k missing", "win_$k" in ids)
        }
        assertTrue(presets.all { it.id.startsWith("win_") })
    }

    @Test fun eachPresetIsOneNestedRootWithPositiveFrames() {
        for (p in presets) {
            val built = p.build { "نص" }
            assertEquals(p.id, 1, built.size)
            assertTrue("${p.id} too small", ElementTree.flatten(built).size > 1)
            val screen = UiScreen(newId(), "ش", 1280f, 720f, elements = built)
            val r = LayoutEngine.layout(screen)
            assertEquals(p.id, ElementTree.count(built), r.frames.size)
            for ((id, f) in r.frames) assertTrue("${p.id}/$id", f.w > 0f && f.h > 0f)
        }
    }

    @Test fun allPresetsExportInEveryTechnology() {
        for (tech in Platforms.WINDOWS_TECHS) {
            val base = newProject("م", "ش", platform = Platforms.WINDOWS, uiTech = tech)
            val elements = presets.map { it.build { s -> "نص" }.single() }
            val project = base.copy(screens = listOf(base.screens.first().copy(elements = elements)))
            val files = WindowsProjectExporter.files(project)
            assertTrue(tech, files.isNotEmpty())
            files.filterKeys { it.endsWith(".xaml") }.forEach { (n, b) ->
                try {
                    DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(ByteArrayInputStream(b))
                } catch (e: Exception) {
                    throw AssertionError("$tech/$n: ${e.message}")
                }
            }
        }
    }

    @Test fun posComponentsKeepTheirChildrenInsideTheirOwnFrame() {
        for (id in listOf("win_product_grid", "win_cart", "win_numpad", "win_pos_workspace", "win_menu_bar", "win_status_bar",
            "win_player_progress", "win_player_controls", "win_now_playing", "win_playlist", "win_player_workspace",
            "win_filter_bar", "win_inventory_table", "win_pagination", "win_inventory_workspace",
            "win_format_bar", "win_find_bar", "win_editor_area", "win_editor_workspace",
            "win_chat_contacts", "win_chat_header", "win_chat_messages", "win_chat_composer", "win_chat_workspace",
            "win_cal_header", "win_cal_grid", "win_cal_agenda", "win_cal_workspace",
            "win_invoice_header", "win_invoice_items", "win_invoice_footer", "win_invoice_workspace",
            "win_kanban_column", "win_kanban_board", "win_kanban_workspace", "win_contact_card")) {
            val p = presets.first { it.id == id }
            val built = p.build { "نص" }
            val screen = UiScreen(newId(), "ش", 1280f, 720f, elements = built)
            val r = LayoutEngine.layout(screen)
            val root = r.frames.getValue(built.single().id)
            for (e in ElementTree.flatten(built)) {
                val f = r.frames.getValue(e.id)
                assertTrue("$id/${e.id} خارج الإطار: $f داخل $root",
                    f.x >= root.x - 2f && f.y >= root.y - 2f && f.right <= root.right + 2f && f.bottom <= root.bottom + 2f)
            }
        }
    }
}
