# تقرير دعم Windows Desktop UI

> تصميم واجهات فقط. لا تُنتج الأداة تطبيق Windows مكتملًا، والملفات الناتجة قوالب قابلة لاستكمال البرمجة لاحقًا.

## ما كان موجودًا قبل التعديل
محرر واجهات Android بالعربية (RTL): نموذج مشروع/شاشات/عناصر، لوحة تصميم ومعاينة تفاعلية، مكتبة مكوّنات وقوالب، تصدير Compose وXML وFlutter ومشروع Android كامل ZIP.

## ما أُضيف
| المرحلة | الإصدار | المحتوى |
|---|---|---|
| 1 | 0.97.0 | اختيار المنصة (Android / Windows Desktop UI) والتقنية عند إنشاء المشروع؛ نافذة 1280×720؛ أحجام معاينة Windows؛ حفظ المنصة في project.json |
| 2 | 0.98.0 | مصدّرات HTML+CSS (+JS/TS)، XAML (WinUI 3 وWPF)، Flutter Desktop، وتصدير ZIP |
| 3 | 0.99.0 | فئة مكوّنات Windows (12 مكوّنًا) |
| 4 | 0.99.2 | قوالب شاشات Windows كاملة (6 قوالب، منها تطبيق إداري من 3 شاشات مترابطة) |

## التقنيات المدعومة
XAML (WinUI 3، WPF)، HTML، CSS، JavaScript، TypeScript (اختياري)، Flutter/Dart. لا C# ولا Rust.

## الملفات الجديدة
- `data/model/Platforms` (في ProjectModels.kt)، `WindowsComponents.kt`، `WindowsTemplates.kt`
- `data/export/DesktopHtmlExporter.kt`، `XamlExporter.kt`، `WindowsProjectExporter.kt`
- `ui/editor/WindowsExportDialog.kt`، `ui/projects/Dialogs.kt` (NewProjectDialog)
- اختبارات: PlatformsTest، WindowsExportTest، WindowsComponentsTest، WindowsTemplatesTest

## ملفات عُدّلت
ProjectModels.kt، ProjectJsonCodec.kt، ProjectRepository.kt، ProjectsViewModel.kt، ProjectsScreen.kt، PreviewSizes.kt، ScreenPanel.kt، EditorScreen.kt، EditorViewModel.kt، LibraryPanel.kt، ComponentLibrary.kt، Templates.kt (معامل source في filter)، ProComponents.kt (دوال البناء internal)، strings.xml، build-apk.yml.

## ما لم يتغير
مشاريع Android: نفس الحجم الافتراضي، ونفس الفئات والقوالب (فئة وقوالب Windows مخفية)، ونفس التصدير. المشاريع القديمة تُفتح كـ Android.

## ما يعمل في المعاينة
التنقل بين الشاشات، الوضع الداكن، أحجام نوافذ Windows، حالات الأزرار. التفاعلات الأخرى (قوائم منسدلة، نوافذ منبثقة تفاعلية) غير متوفرة كعناصر مستقلة.

## قيود وأمور تجريبية
- لم تُجرَّب الملفات الناتجة (XAML/HTML/Flutter) على Windows فعليًا؛ تُفحص آليًا بالاختبارات: سلامة XML وتجميع جافاسكربت المعاينة وفك ZIP.
- التخطيط في المصدّرات بمواضع وأحجام المحرر (لا يتمدد مع النافذة؛ HTML يُلاءَم بالتحجيم).
- الأيقونات تُصدَّر دوائر بديلة.
- معاينة اتجاه RTL/LTR تتم في الملفات المصدَّرة (زر تبديل في HTML، وخيار عند التصدير) لا داخل لوحة التصميم.
- لا يوجد عنصر جدول أصلي؛ الجدول مبني من صفوف.
- كتل المنطق والسكربتات لا تُصدَّر.
