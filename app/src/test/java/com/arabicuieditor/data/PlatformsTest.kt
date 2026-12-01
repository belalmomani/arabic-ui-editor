package com.arabicuieditor.data

import com.arabicuieditor.data.model.Platforms
import com.arabicuieditor.data.model.newProject
import com.arabicuieditor.data.storage.ProjectJsonCodec
import com.arabicuieditor.ui.editor.PreviewSizes
import com.arabicuieditor.ui.editor.previewSizeFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlatformsTest {
    @Test fun androidProjectIsDefaultAndKeepsPhoneSize() {
        val p = newProject("م", "الرئيسية")
        assertEquals(Platforms.ANDROID, p.platform)
        assertEquals("", p.uiTech)
        assertEquals(360f, p.screens.first().width)
        assertFalse(ProjectJsonCodec.encode(p).contains("\"platform\""))
    }

    @Test fun windowsProjectStartsWithWindowSizeAndRoundTrips() {
        val p = newProject("م", "الرئيسية", platform = Platforms.WINDOWS, uiTech = Platforms.TECH_WPF)
        assertEquals(1280f, p.screens.first().width)
        assertEquals(720f, p.screens.first().height)
        val back = ProjectJsonCodec.decode(ProjectJsonCodec.encode(p))
        assertEquals(Platforms.WINDOWS, back.platform)
        assertEquals(Platforms.TECH_WPF, back.uiTech)
    }

    @Test fun windowsDefaultsToWinUiAndBadValuesAreNormalized() {
        assertEquals(Platforms.TECH_WINUI, newProject("م", "ش", platform = Platforms.WINDOWS).uiTech)
        assertEquals(Platforms.ANDROID, Platforms.normalize("linux"))
        assertEquals("", Platforms.normalizeTech("c#"))
        assertEquals("", newProject("م", "ش", platform = Platforms.ANDROID, uiTech = Platforms.TECH_HTML).uiTech)
    }

    @Test fun oldJsonWithoutPlatformLoadsAsAndroid() {
        val old = ProjectJsonCodec.encode(newProject("م", "ش"))
        assertEquals(Platforms.ANDROID, ProjectJsonCodec.decode(old).platform)
    }

    @Test fun previewSizesAreSeparatedPerPlatform() {
        assertTrue(PreviewSizes.forPlatform(Platforms.WINDOWS).all { it.width >= 800f })
        assertEquals(PreviewSizes.presets, PreviewSizes.forPlatform(Platforms.ANDROID))
        val (w, h) = PreviewSizes.next(1280f, 720f, 1280f, 720f, PreviewSizes.windowsPresets)
        assertTrue(w != 1280f || h != 720f)
    }

    // ——— المشروع المشترك (Android + Windows) ———

    @Test fun sharedProjectHasOneScreenPerPlatformAndRoundTrips() {
        val p = newProject("م", "الرئيسية", platform = Platforms.BOTH, uiTech = Platforms.TECH_HTML, windowsScreenName = "النافذة")
        assertEquals(Platforms.BOTH, p.platform)
        assertEquals(Platforms.TECH_HTML, p.uiTech)
        assertEquals(2, p.screens.size)
        assertEquals(360f, p.screens[0].width)
        assertEquals(1280f, p.screens[1].width)
        assertEquals(Platforms.ANDROID, Platforms.ofScreen(p, p.screens[0]))
        assertEquals(Platforms.WINDOWS, Platforms.ofScreen(p, p.screens[1]))
        val back = ProjectJsonCodec.decode(ProjectJsonCodec.encode(p))
        assertEquals(Platforms.BOTH, back.platform)
        assertEquals(listOf(Platforms.ANDROID, Platforms.WINDOWS), back.screens.map { it.platform })
        // مشروع غير مشترك لا يكتب منصة الشاشة.
        assertFalse(ProjectJsonCodec.encode(newProject("م", "ش")).contains("\"platform\""))
    }

    @Test fun forPlatformKeepsOnlyThatPlatformsScreens() {
        val p = newProject("م", "ا", platform = Platforms.BOTH, windowsScreenName = "و")
        val android = Platforms.forPlatform(p, Platforms.ANDROID)
        val windows = Platforms.forPlatform(p, Platforms.WINDOWS)
        assertEquals(Platforms.ANDROID, android.platform)
        assertEquals(listOf("ا"), android.screens.map { it.name })
        assertEquals(Platforms.WINDOWS, windows.platform)
        assertEquals(listOf("و"), windows.screens.map { it.name })
        assertEquals(1280f, windows.screens.first().width)
        // غير المشترك يعود كما هو.
        val plain = newProject("م", "ش", platform = Platforms.WINDOWS)
        assertEquals(plain, Platforms.forPlatform(plain, Platforms.ANDROID))
        assertTrue(Platforms.hasWindows(Platforms.BOTH) && Platforms.hasWindows(Platforms.WINDOWS) && !Platforms.hasWindows(Platforms.ANDROID))
    }

    @Test fun sharedPreviewSizeAppliesOnlyToItsOwnPlatform() {
        val p = newProject("م", "ا", platform = Platforms.BOTH, windowsScreenName = "و").copy(previewWidth = 1366f, previewHeight = 768f)
        val (aw, _) = p.previewSizeFor(p.screens[0])
        val (ww, wh) = p.previewSizeFor(p.screens[1])
        assertEquals(360f, aw)
        assertEquals(1366f, ww)
        assertEquals(768f, wh)
    }

    @Test fun windowsPlannerBuildsWindowSizedLinkedProjectWithTitle() {
        val t = com.arabicuieditor.data.planner.WindowsPlanner.template("tpl_win_admin_app")
        val p = com.arabicuieditor.data.planner.WindowsPlanner.build(t, "برنامجي", 0xFF1E88E5.toInt(), Platforms.TECH_WPF, { "نص$it" })
        assertEquals(Platforms.WINDOWS, p.platform)
        assertEquals(Platforms.TECH_WPF, p.uiTech)
        assertEquals(3, p.screens.size)
        assertTrue(p.screens.all { it.width == 1280f && it.height == 720f })
        val texts = com.arabicuieditor.data.model.ElementTree.flatten(p.screens.first().elements)
            .filter { it.type == com.arabicuieditor.data.model.ElementTypes.TEXT }
            .map { it.properties[com.arabicuieditor.data.model.PropertyKeys.TEXT] }
        assertTrue("title: $texts", texts.contains("برنامجي"))
        assertEquals(p.screens.first().id, p.effectiveStartScreenId)
    }

    @Test fun sharedPlannerCombinesAndroidPlanAndWindowsTemplate() {
        val plan = com.arabicuieditor.data.planner.AppPlan(com.arabicuieditor.data.planner.PlanKind.SHOP, "متجري")
        val win = com.arabicuieditor.data.planner.WindowsPlanner.template("tpl_win_pos")
        val p = com.arabicuieditor.data.planner.WindowsPlanner.buildShared(plan, win, Platforms.TECH_HTML, { "نص$it" })
        assertEquals(Platforms.BOTH, p.platform)
        val android = Platforms.screensOf(p, Platforms.ANDROID)
        val windows = Platforms.screensOf(p, Platforms.WINDOWS)
        assertTrue(android.size >= 2)
        assertEquals(1, windows.size)
        assertTrue(android.all { it.width == 360f })
        assertTrue(windows.all { it.width == 1280f })
        assertEquals(p.screens.size, android.size + windows.size)
        // تصدير كل منصة يشمل شاشاتها فقط.
        val html = com.arabicuieditor.data.export.WindowsProjectExporter.files(Platforms.forPlatform(p, Platforms.WINDOWS))
        assertTrue(html.containsKey("index.html"))
    }

    @Test fun aiPromptAndParseSupportWindowsAndShared() {
        val win = com.arabicuieditor.data.ai.AiProject.prompt("نظام مخزن", Platforms.WINDOWS)
        assertTrue(win, win.contains("Windows") && win.contains("1280"))
        val both = com.arabicuieditor.data.ai.AiProject.prompt("نظام مخزن", Platforms.BOTH)
        assertTrue(both, both.contains("\"platform\":\"windows\"") && both.contains("android"))
        // الافتراضي كما كان: لا ذكر لـ Windows.
        assertFalse(com.arabicuieditor.data.ai.AiProject.prompt("فكرة").contains("Windows"))

        val reply = """{"name":"مخزن","screens":[
            {"name":"هاتف","platform":"android","elements":[{"type":"text","text":"أهلاً"}]},
            {"name":"نافذة","platform":"windows","elements":[{"type":"text","text":"لوحة"},{"type":"button","text":"فتح","go":"نافذة"}]}]}"""
        val shared = com.arabicuieditor.data.ai.AiProject.parse(reply, platform = Platforms.BOTH, tech = Platforms.TECH_FLUTTER)!!
        assertEquals(Platforms.BOTH, shared.platform)
        assertEquals(Platforms.TECH_FLUTTER, shared.uiTech)
        assertEquals(360f, shared.screens[0].width)
        assertEquals(1280f, shared.screens[1].width)
        assertEquals(listOf(Platforms.ANDROID, Platforms.WINDOWS), shared.screens.map { it.platform })
        val only = com.arabicuieditor.data.ai.AiProject.parse(reply, platform = Platforms.WINDOWS)!!
        assertEquals(Platforms.WINDOWS, only.platform)
        assertTrue(only.screens.all { it.width == 1280f && it.platform == "" })
        // الافتراضي: Android كما كان.
        val plain = com.arabicuieditor.data.ai.AiProject.parse(reply)!!
        assertEquals(Platforms.ANDROID, plain.platform)
        assertTrue(plain.screens.all { it.width == 360f })
    }
}
