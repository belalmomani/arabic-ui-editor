# بيانات صفحة المتجر (Google Play) — انسخها إلى Play Console

## نصوص (العربية — اللغة الافتراضية)
- **اسم التطبيق (≤30):** استوديو إنشاء التطبيقات
- **وصف قصير (≤80):** صمّم واجهات تطبيقاتك بالعربية بسهولة، وصدّر الكود جاهزًا.
- **وصف كامل (≤4000):**

استوديو إنشاء التطبيقات أداة لتصميم واجهات التطبيقات مباشرة من هاتفك، بواجهة عربية كاملة ودعم الاتجاه من اليمين لليسار.

ماذا يمكنك أن تفعل:
• اسحب العناصر وصمّم الشاشات: نصوص، أزرار، حقول إدخال، صور، قوائم، بطاقات، خرائط تمثيلية، وغيرها.
• ابدأ من قوالب جاهزة: متجر، مطعم، عيادة، أخبار، إعلانات مبوبة، بوابة منشورات وغيرها.
• «إنشاء تلقائي»: اختر نوع تطبيقك واسمه ليُنشأ لك تصميم كامل، ثم أكمل التفاصيل (البريد، الهاتف، النصوص، الصور).
• اجعل التصميم تفاعليًا: تنقّل بين الشاشات، منطق بالكتل، أصوات، اتصال/واتساب/بريد/رابط/خريطة/مشاركة.
• عاين تصميمك كنموذج تجريبي قابل للنقر.
• صدّر الكود: Jetpack Compose، أو Android XML، أو Flutter، أو مشروع أندرويد كامل بصيغة ZIP.
• صمّم أيضًا واجهات برامج Windows (تصميم فقط): قوالب لوحات تحكم وتسجيل دخول وإعدادات وجداول، وصدّرها بصيغة XAML (WinUI 3 أو WPF)، أو HTML وCSS، أو Flutter Desktop، لتكملها لاحقًا ببرمجتك.
• ابنِ تطبيقك الحقيقي (اختياري) عبر حسابك في GitHub.
• ميزة الذكاء الاصطناعي اختيارية وتعمل بمفتاحك أنت.

مشاريعك تبقى على جهازك، ولا حاجة لإنشاء حساب. التطبيق مجاني ويعرض إعلانات.

- **الفئة:** أدوات (Tools) — أو «الإنتاجية»
- **التصنيف:** تطبيق (وليس لعبة)
- **وسوم/كلمات:** محرر واجهات، تصميم تطبيقات، عربي، Compose، Windows UI

## نص إنجليزي (مقترح لإضافة لغة ثانية)
- **Title:** Arabic UI Editor
- **Short:** Design app screens in Arabic and export ready-to-use code.
- **Full:** A mobile Arabic-first (RTL) UI designer. Drag-and-drop elements, start from templates, auto-generate an app skeleton, add interactions, preview, and export Jetpack Compose, Android XML, Flutter, or a full Android project ZIP. Also design Windows desktop UIs (design only, not complete apps) and export them as XAML (WinUI 3 / WPF), HTML + CSS, or Flutter Desktop. Optional GitHub build and optional AI assistance with your own API key. Your projects stay on your device and no account is needed. Free, ad-supported.

## الأصول الرسومية
- أيقونة 512×512: `docs/play/assets/icon-512.png` (يجب رفعها كما هي؛ لا تضف نصًا فوقها)
- شعار المطوّر: `docs/play/assets/logo.png`
- رسم الميزة 1024×500: `docs/play/assets/feature-graphic-1024x500.png`
- **لقطات الشاشة (مطلوبة، 2 على الأقل، 16:9 أو 9:16):** التقطها من هاتفك: شاشة المشاريع، المحرر مع قالب، الإنشاء التلقائي، التصدير. (لا أستطيع تشغيل التطبيق هنا فلا أختلق لقطات.)

## ملء النماذج في Play Console
**المحتوى والتصنيف (Content rating):** استبيان IARC: لا عنف، لا محتوى جنسي، لا مقامرة، لا مشتريات، لا محتوى يولّده المستخدمون يُشارَك مع آخرين، يوجد اتصال بالإنترنت. النتيجة المتوقعة: للجميع. (أجب بما ينطبق فعلًا وقت التعبئة.)

**الجمهور المستهدف:** 13+ أو 18+ فقط؛ **لا تختر فئات الأطفال** (تطبيقات الأطفال لها قيود إعلانية صارمة).

**الإعلانات (App content ← Ads):** **نعم، يحتوي على إعلانات** (Google AdMob: بانر + بيني بعد التصدير/البناء). سيظهر وسم «يحتوي على إعلانات» في المتجر.
**معرّف الإعلان (Advertising ID):** نعم، يستخدمه التطبيق (الغرض: الإعلانات). التصريح مطلوب في Play Console لأن التطبيق يستهدف Android 13+ (وAdMob يضيف إذن AD_ID تلقائيًا)؛ بدونه قد يُرفض الإصدار.

**الوصول إلى التطبيق:** كل الوظائف متاحة بلا تسجيل دخول.

**سلامة البيانات (Data safety):**
- هل يجمع/يشارك بيانات؟ **نعم** بسبب Google AdMob. حسب دليل Google الرسمي ([Play data disclosure](https://developers.google.com/admob/android/privacy/play-data-disclosure)) صرّح بالآتي: **كلها «تُجمع» و«تُشارك»** مع Google، **الأغراض: الإعلانات أو التسويق، التحليلات، منع الاحتيال والأمان**:
  - الموقع التقريبي (من IP) — IP address
  - نشاط التطبيق: تفاعلات المنتج (App interactions)
  - التشخيص: سجلات الأعطال/الأداء (Diagnostics)
  - معرّفات الجهاز أو غيرها (Device or other IDs: Advertising ID, App set ID)
- هل البيانات اختيارية؟ جمع معرّف الإعلان اختياري للمستخدم (يمكنه حذفه/إعادة ضبطه من إعدادات أندرويد).
- الميزتان الاختياريتان (GitHub والذكاء الاصطناعي) ترسلان محتوى المستخدم إلى طرف ثالث بطلبه: صرّح بـ «ملفات ومستندات / محتوى المستخدم»: تُشارك، الغرض: وظائف التطبيق، اختيارية.
- التشفير أثناء النقل: نعم (HTTPS/TLS).
- طريقة حذف البيانات: حذف المشاريع داخل التطبيق / مسح بيانات التطبيق / إلغاء التثبيت؛ وللإعلانات: إعدادات أندرويد ← Google ← الإعلانات.
- رابط سياسة الخصوصية: الصفحة المنشورة في الموقع (انظر أسفل).

**الأذونات:** INTERNET وACCESS_NETWORK_STATE وAD_ID (الأخير يحتاج تصريح «معرّف الإعلان» أعلاه). لا تحتاج تصريحًا خاصًا غير ذلك.

**تصريحات أخرى:** لا خدمات foreground، لا إذن موقع، لا SMS/Call log، لا Accessibility، لا VPN، لا Health.

**جهات الاتصال في Play Console:**
- البريد: bilalalmomani90@gmail.com
- الهاتف: +962776414047
- الموقع: https://belalmomani.github.io/GitHubPages/arabic-ui-editor/index.html
- **رابط سياسة الخصوصية:** https://belalmomani.github.io/GitHubPages/arabic-ui-editor/privacy.html
- **رابط حذف البيانات (App content ← Data safety):** https://belalmomani.github.io/GitHubPages/arabic-ui-editor/delete-data.html
(ملفات الموقع داخل مجلد arabic-ui-editor في مستودع GitHubPages؛ تأكد أن GitHub Pages مفعّل: Settings ← Pages ← Branch: main.)
