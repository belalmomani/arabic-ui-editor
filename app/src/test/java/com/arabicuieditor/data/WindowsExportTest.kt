package com.arabicuieditor.data

import com.arabicuieditor.data.export.DesktopHtmlExporter
import com.arabicuieditor.data.export.FlutterExporter
import com.arabicuieditor.data.export.WindowsProjectExporter
import com.arabicuieditor.data.export.XamlExporter
import com.arabicuieditor.data.model.ClickAction
import com.arabicuieditor.data.model.ElementTypes
import com.arabicuieditor.data.model.Interactions
import com.arabicuieditor.data.model.Platforms
import com.arabicuieditor.data.model.Project
import com.arabicuieditor.data.model.PropertyKeys
import com.arabicuieditor.data.model.UiScreen
import com.arabicuieditor.data.model.newElement
import com.arabicuieditor.data.model.prop
import com.arabicuieditor.data.model.newId
import com.arabicuieditor.data.model.newProject
import com.arabicuieditor.data.model.withProp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class WindowsExportTest {
    private fun sample(tech: String = Platforms.TECH_HTML): Project {
        val base = newProject("لوحة <تحكم>", "الرئيسية", platform = Platforms.WINDOWS, uiTech = tech)
        val second = UiScreen(id = newId(), name = "الإعدادات", width = 1280f, height = 720f)
        val title = newElement(ElementTypes.TEXT, 24f, 20f, "{مرحبًا} & \"أهلًا\"")
        val btn = Interactions.withClickAction(newElement(ElementTypes.BUTTON, 24f, 80f, "إعدادات"), ClickAction.Navigate(second.id))
        val back = Interactions.withClickAction(newElement(ElementTypes.BUTTON, 24f, 80f, "رجوع"), ClickAction.Back)
        val input = newElement(ElementTypes.INPUT, 24f, 140f, "بحث")
        val card = newElement(ElementTypes.CARD, 300f, 20f, "").let {
            it.copy(children = listOf(newElement(ElementTypes.TEXT, 10f, 10f, "داخل البطاقة")))
        }
        val line = newElement(ElementTypes.DIVIDER, 24f, 200f, "")
        val img = newElement(ElementTypes.IMAGE, 24f, 220f, "").withProp(PropertyKeys.IMAGE_SRC, "img_1.png")
        val list = newElement(ElementTypes.LIST, 24f, 340f, "").withProp(PropertyKeys.ITEMS, "أ\nب")
        val first = base.screens.first().copy(elements = listOf(title, btn, input, card, line, img, list))
        return base.copy(screens = listOf(first, second.copy(elements = listOf(back))), startScreenId = first.id)
    }

    private fun text(m: Map<String, ByteArray>, path: String) = String(m.getValue(path), Charsets.UTF_8)

    @Test fun htmlHasScreensNavigationAndLogicalPositions() {
        val files = DesktopHtmlExporter.files(sample(), DesktopHtmlExporter.Options(), mapOf("img_1.png" to byteArrayOf(1)))
        val html = text(files, "index.html")
        assertTrue(html.contains("id=\"screen-1\"") && html.contains("id=\"screen-2\""))
        assertTrue(html.contains("data-nav=\"screen-2\""))
        assertTrue(html.contains("data-back"))
        assertTrue(html.contains("dir=\"rtl\""))
        assertTrue(html.contains("&lt;تحكم&gt;"))
        assertTrue(html.contains("src=\"assets/img_1.png\""))
        assertTrue(files.containsKey("assets/img_1.png"))
        assertTrue(text(files, "css/styles.css").contains("inset-inline-start"))
        assertTrue(text(files, "css/styles.css").contains("width:1280px"))
    }

    @Test fun tokensHaveLightAndDarkThemes() {
        val css = text(DesktopHtmlExporter.files(sample()), "css/tokens.css")
        assertTrue(css.contains("--c-primary"))
        assertTrue(css.contains("[data-theme=\"dark\"]"))
        assertTrue(css.contains("prefers-color-scheme: dark"))
    }

    @Test fun ltrAndNoScriptOptions() {
        val files = DesktopHtmlExporter.files(sample(), DesktopHtmlExporter.Options(DesktopHtmlExporter.Script.NONE, rtl = false))
        assertTrue(text(files, "index.html").contains("dir=\"ltr\""))
        assertFalse(files.containsKey("js/app.js"))
        assertFalse(text(files, "index.html").contains("<script"))
    }

    @Test fun typeScriptSourceTypedAndJavaScriptClean() {
        val files = DesktopHtmlExporter.files(sample(), DesktopHtmlExporter.Options(DesktopHtmlExporter.Script.TS))
        val ts = text(files, "src/app.ts")
        val js = text(files, "js/app.js")
        assertTrue(ts.contains("history: string[]"))
        assertFalse(js.contains("⟦") || js.contains(": string") || js.contains(" as HTMLElement"))
        assertTrue(files.containsKey("tsconfig.json"))
    }

    @Test fun generatedJavaScriptCompiles() {
        val js = text(DesktopHtmlExporter.files(sample()), "js/app.js")
        val cx = org.mozilla.javascript.Context.enter()
        try {
            cx.optimizationLevel = -1
            assertNotNull(cx.compileString(js, "app.js", 1, null))
        } finally {
            org.mozilla.javascript.Context.exit()
        }
    }

    private fun assertWellFormed(xml: String, name: String) {
        try {
            DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
        } catch (e: Exception) {
            throw AssertionError("$name غير سليم: ${e.message}\n$xml")
        }
    }

    @Test fun xamlIsWellFormedForBothFlavors() {
        for (flavor in XamlExporter.Flavor.values()) {
            val files = XamlExporter.files(sample(Platforms.TECH_WINUI), XamlExporter.Options(flavor), mapOf("img_1.png" to byteArrayOf(1)))
            files.filterKeys { it.endsWith(".xaml") }.forEach { (n, b) -> assertWellFormed(String(b, Charsets.UTF_8), n) }
            assertTrue(files.keys.any { it == "Views/Screen1Page.xaml" })
        }
    }

    @Test fun xamlNavigationThemesAndEscaping() {
        val winui = XamlExporter.files(sample())
        val page = text(winui, "Views/Screen1Page.xaml")
        assertTrue(page.contains("Tag=\"nav:Screen2Page\""))
        assertTrue(page.contains("Canvas.Left="))
        assertTrue(page.contains("FlowDirection=\"RightToLeft\""))
        assertTrue(page.contains("Text=\"{}{مرحبًا}"))
        assertTrue(text(winui, "Themes/Colors.xaml").contains("ThemeDictionaries"))
        assertTrue(text(winui, "Views/Screen2Page.xaml").contains("nav:back"))
        val wpf = XamlExporter.files(sample(), XamlExporter.Options(XamlExporter.Flavor.WPF, rtl = false))
        assertTrue(wpf.containsKey("Themes/Colors.Dark.xaml"))
        assertTrue(text(wpf, "Views/Screen1Page.xaml").contains("FlowDirection=\"LeftToRight\""))
        assertFalse(page.contains("x:Class"))
        assertTrue(page.contains("<Border.Shadow><ThemeShadow/>") && page.contains("Translation=\"0,0,16\""))
        assertTrue(text(wpf, "Views/Screen1Page.xaml").contains("DropShadowEffect"))
    }

    @Test fun everyTechnologyZipsAndUnzips() {
        for (tech in Platforms.WINDOWS_TECHS) {
            val p = sample(tech)
            val out = ByteArrayOutputStream()
            WindowsProjectExporter.writeZip(p, null, out)
            val names = ArrayList<String>()
            ZipInputStream(ByteArrayInputStream(out.toByteArray())).use { z ->
                var e = z.nextEntry
                while (e != null) {
                    names += e.name
                    assertTrue(e.name, z.readBytes().isNotEmpty())
                    e = z.nextEntry
                }
            }
            assertTrue("$tech: $names", names.contains("README.md"))
            assertEquals("$tech: $names", names.size, names.toSet().size)
            assertTrue(WindowsProjectExporter.zipName(p).endsWith(".zip"))
        }
    }

    @Test fun flutterProjectHasMainAndPubspec() {
        val files = WindowsProjectExporter.files(sample(Platforms.TECH_FLUTTER))
        assertTrue(text(files, "lib/main.dart").contains("runApp"))
        assertTrue(text(files, "pubspec.yaml").contains("flutter:"))
        assertTrue(text(files, "README.md").contains("flutter create --platforms=windows"))
    }

    @Test fun androidProjectsAreUnaffected() {
        val p = newProject("م", "ش")
        assertEquals(Platforms.ANDROID, p.platform)
        val files = com.arabicuieditor.data.export.AndroidProjectExporter.files(p, "com.example.app", emptyMap())
        assertTrue(files.containsKey("app/build.gradle.kts") || files.keys.any { it.endsWith("build.gradle.kts") })
    }

    @Test fun everyCatalogIconHasAValidPathShape() {
        for (id in com.arabicuieditor.data.model.IconCatalog.ids) {
            val shape = com.arabicuieditor.data.export.IconPaths.of(id)
            assertNotNull("no shape for $id", shape)
            assertTrue("$id bad path: ${shape!!.data}", Regex("^[MLHVCAZ0-9 .\\-]+$").matches(shape.data))
            assertTrue(id, shape.data.startsWith("M"))
        }
    }

    @Test fun iconsExportAsRealShapesInHtmlAndXaml() {
        val base = newProject("م", "ش", platform = Platforms.WINDOWS, uiTech = Platforms.TECH_HTML)
        val icon = newElement(ElementTypes.IMAGE, 20f, 20f, "")
            .withProp(PropertyKeys.ICON, "Home").withProp(PropertyKeys.ICON_COLOR, "#FFFF0000")
        val project = base.copy(screens = listOf(base.screens.first().copy(elements = listOf(icon))))
        val html = String(DesktopHtmlExporter.files(project).getValue("index.html"), Charsets.UTF_8)
        assertTrue(html.contains("<path d=\"M3 11 L12 3"))
        assertFalse(html.contains("<circle"))
        for (flavor in XamlExporter.Flavor.values()) {
            val xaml = String(XamlExporter.files(project, XamlExporter.Options(flavor)).getValue("Views/Screen1Page.xaml"), Charsets.UTF_8)
            assertTrue(xaml.contains("<Viewbox") && xaml.contains("<Path Data=\"M3 11 L12 3"))
            assertWellFormed(xaml, "icon $flavor")
        }
    }

    private fun fluidProject(): Project {
        val base = newProject("م", "ش", platform = Platforms.WINDOWS, uiTech = Platforms.TECH_HTML)
        val a = newElement(ElementTypes.TEXT, 0f, 0f, "أ")
        val b = newElement(ElementTypes.TEXT, 0f, 0f, "ب").withProp(PropertyKeys.WEIGHT, "2").withProp(PropertyKeys.MARGIN_START, "6")
        val col = newElement(ElementTypes.CONTAINER, 10f, 10f, "").copy(
            childLayout = com.arabicuieditor.data.model.ChildLayout.COLUMN,
            layout = com.arabicuieditor.data.model.ElementLayout(10f, 10f, com.arabicuieditor.data.model.SizeSpec.fixed(300f), com.arabicuieditor.data.model.SizeSpec.fixed(200f)),
            children = listOf(a, b)
        ).withProp(PropertyKeys.SPACING, "12").withProp(PropertyKeys.PADDING_START, "8")
            .withProp(PropertyKeys.ARRANGEMENT, "between")
        return base.copy(screens = listOf(base.screens.first().copy(elements = listOf(col))))
    }

    @Test fun fluidModeEmitsFlexForColumnsAndKeepsDefaultUnchanged() {
        val project = fluidProject()
        val fluid = DesktopHtmlExporter.files(project, DesktopHtmlExporter.Options(fluid = true))
        val css = text(fluid, "css/styles.css")
        assertTrue(css, css.contains("display:flex;flex-direction:column"))
        assertTrue(css, css.contains("gap:12px"))
        assertTrue(css, css.contains("padding-inline-start:8px"))
        assertTrue(css, css.contains("justify-content:space-between"))
        assertTrue(css, css.contains("flex:2 1 0"))
        assertTrue(css, css.contains("margin-inline-start:6px"))
        assertTrue(css, css.contains("width:100%;min-height:720px"))
        assertTrue(text(fluid, "index.html").contains("<body data-fluid>"))
        assertTrue(text(fluid, "README.md").contains("متجاوب"))
        val plain = DesktopHtmlExporter.files(project)
        val pcss = text(plain, "css/styles.css")
        assertFalse(pcss.contains("flex-direction:column"))
        assertFalse(pcss.contains("gap:12px"))
        assertFalse(text(plain, "index.html").contains("data-fluid"))
        assertTrue(pcss.contains("width:1280px;height:720px"))
        assertEquals(fluid.keys, plain.keys)
    }

    @Test fun screenSectionCarriesItsSizeClassAndFluidScriptStillCompiles() {
        val html = text(DesktopHtmlExporter.files(fluidProject()), "index.html")
        assertTrue(html.contains("class=\"screen screen-1\" id=\"screen-1\""))
        val js = text(DesktopHtmlExporter.files(fluidProject(), DesktopHtmlExporter.Options(fluid = true)), "js/app.js")
        val cx = org.mozilla.javascript.Context.enter()
        try { cx.optimizationLevel = -1; cx.compileString(js, "app.js", 1, null) } finally { org.mozilla.javascript.Context.exit() }
    }

    @Test fun fluidOptionFlowsThroughWindowsProjectExporter() {
        val css = text(WindowsProjectExporter.files(fluidProject(), WindowsProjectExporter.Options(fluid = true)), "css/styles.css")
        assertTrue(css.contains("flex-direction:column"))
    }

    @Test fun rtlMirrorFlipsFramesInsideParentsAndTextAlign() {
        val child = newElement(ElementTypes.TEXT, 10f, 5f, "ب")
        val box = newElement(ElementTypes.CONTAINER, 100f, 20f, "").copy(children = listOf(child))
        val top = newElement(ElementTypes.TEXT, 0f, 0f, "أ")
        val base = newProject("م", "ش", platform = Platforms.WINDOWS)
        val screen = base.screens.first().copy(elements = listOf(top, box))
        val layout = com.arabicuieditor.ui.editor.canvas.LayoutEngine.layout(screen)
        val m = com.arabicuieditor.ui.editor.canvas.RtlMirror.mirror(layout)
        val t0 = layout.frameOf(top.id)!!
        val t1 = m.frameOf(top.id)!!
        assertEquals(screen.width - t0.x - t0.w, t1.x, 0.01f)
        val b0 = layout.frameOf(box.id)!!
        val b1 = m.frameOf(box.id)!!
        assertEquals(screen.width - b0.x - b0.w, b1.x, 0.01f)
        val c0 = layout.frameOf(child.id)!!
        val c1 = m.frameOf(child.id)!!
        // الابن يعكس داخل أبيه: المسافة من يمين الأب الجديد = المسافة من يسار الأب القديم.
        assertEquals(b1.right - c1.right, c0.x - b0.x, 0.01f)
        assertEquals(c0.y, c1.y, 0.01f)
        assertEquals(c0.w, c1.w, 0.01f)
        // عكسان يعيدان الأصل.
        val back = com.arabicuieditor.ui.editor.canvas.RtlMirror.mirror(m)
        assertEquals(c0.x, back.frameOf(child.id)!!.x, 0.01f)
        val flipped = com.arabicuieditor.ui.editor.canvas.RtlMirror.flipText(top.withProp(PropertyKeys.TEXT_ALIGN, "start"))
        assertEquals("end", flipped.prop(PropertyKeys.TEXT_ALIGN))
    }

    @Test fun interactiveElementsAreKeyboardReachable() {
        val files = DesktopHtmlExporter.files(sample())
        val html = text(files, "index.html")
        assertTrue(html.contains("data-nav=\"screen-2\" tabindex=\"0\" role=\"button\""))
        assertTrue(html.contains("data-back tabindex=\"0\""))
        assertTrue(text(files, "css/styles.css").contains(":focus-visible"))
        assertTrue(text(files, "js/app.js").contains("keydown"))
        // العناصر غير التفاعلية بلا tabindex إضافي.
        assertFalse(html.substringAfter("<input").substringBefore(">").contains("tabindex"))
    }

    @Test fun xamlInputsAndIconsCarryAutomationNames() {
        val base = newProject("م", "ش", platform = Platforms.WINDOWS, uiTech = Platforms.TECH_WINUI)
        val input = newElement(ElementTypes.INPUT, 10f, 10f, "بحث")
        val icon = newElement(ElementTypes.IMAGE, 10f, 80f, "").withProp(PropertyKeys.ICON, "Home")
        val project = base.copy(screens = listOf(base.screens.first().copy(elements = listOf(input, icon))))
        for (flavor in XamlExporter.Flavor.values()) {
            val xaml = text(XamlExporter.files(project, XamlExporter.Options(flavor)), "Views/Screen1Page.xaml")
            assertTrue("$flavor input", xaml.contains("AutomationProperties.Name=\"${input.prop(PropertyKeys.HINT)}\""))
            assertTrue("$flavor icon", xaml.contains("AutomationProperties.Name=\"Home\""))
            assertWellFormed(xaml, "automation $flavor")
        }
    }

    @Test fun flutterWindowsLinksUseRealUrlLauncher() {
        val base = newProject("م", "ش", platform = Platforms.WINDOWS, uiTech = Platforms.TECH_FLUTTER)
        val link = Interactions.withClickAction(
            newElement(ElementTypes.BUTTON, 10f, 10f, "موقعنا"),
            ClickAction.External(com.arabicuieditor.data.model.ExternalKinds.URL, "example.com")
        )
        val project = base.copy(screens = listOf(base.screens.first().copy(elements = listOf(link))))
        val files = WindowsProjectExporter.files(project)
        val dart = text(files, "lib/main.dart")
        assertTrue(dart, dart.contains("import 'package:url_launcher/url_launcher.dart';"))
        assertTrue(dart, dart.contains("() => launchUrl(Uri.parse('https://example.com'))"))
        assertFalse(dart.contains("TODO: launchUrl"))
        assertTrue(text(files, "pubspec.yaml").contains("url_launcher:"))
        // مشروع بلا روابط: لا اعتماد إضافي.
        val plain = WindowsProjectExporter.files(base)
        assertFalse(text(plain, "pubspec.yaml").contains("url_launcher"))
        // تصدير Flutter لـ Android كما كان: تعليق TODO.
        assertTrue(FlutterExporter.export(project, null).contains("TODO: launchUrl"))
    }
}
