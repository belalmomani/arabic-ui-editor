package com.arabicuieditor.data.export

/**
 * أشكال بسيطة لأيقونات المكتبة (شبكة 24×24) برسم خطي، تُستعمل في تصدير واجهات Windows (HTML وXAML)
 * بدل الدوائر البديلة. رسومها من تصميمنا نحن. صيغة المسار موحّدة بين SVG وXAML.
 */
object IconPaths {
    class Shape(val data: String, val filled: Boolean = false)

    private fun f(v: Float) = if (v == v.toInt().toFloat()) v.toInt().toString() else v.toString()

    private fun circle(cx: Float, cy: Float, r: Float): String =
        "M${f(cx - r)} ${f(cy)} A${f(r)} ${f(r)} 0 1 0 ${f(cx + r)} ${f(cy)} A${f(r)} ${f(r)} 0 1 0 ${f(cx - r)} ${f(cy)}"

    private val close = Shape("M5 5 L19 19 M19 5 L5 19")
    private val check = Shape("M4 12 L10 18 L20 6")
    private val edit = Shape("M4 20 L4.5 16 L16 4.5 L19.5 8 L8 19.5 Z M14 6.5 L17.5 10")
    private val phone = Shape("M5 4 H9 L11 9 L8.5 10.5 C9.7 13 11 14.3 13.5 15.5 L15 13 L20 15 V19 C20 20 19 21 18 21 C10 20.5 3.5 14 3 6 C3 5 4 4 5 4 Z")
    private val heart = "M12 21 C4 14 2 10 2 7.5 C2 5 4 3 6.5 3 C8.5 3 10.5 4 12 6 C13.5 4 15.5 3 17.5 3 C20 3 22 5 22 7.5 C22 10 20 14 12 21 Z"

    val shapes: Map<String, Shape> = mapOf(
        "Home" to Shape("M3 11 L12 3 L21 11 M5 10 V20 H19 V10 M10 20 V14 H14 V20"),
        "Search" to Shape(circle(10.5f, 10.5f, 6.5f) + " M15.5 15.5 L21 21"),
        "Settings" to Shape(circle(12f, 12f, 3f) + " M12 2 V5 M12 19 V22 M2 12 H5 M19 12 H22 M5 5 L7 7 M17 17 L19 19 M5 19 L7 17 M17 7 L19 5"),
        "Person" to Shape(circle(12f, 8f, 4f) + " M4 21 C4 16 8 14 12 14 C16 14 20 16 20 21"),
        "AccountCircle" to Shape(circle(12f, 12f, 10f) + " " + circle(12f, 10f, 3f) + " M6 19 C7 16 9.5 15 12 15 C14.5 15 17 16 18 19"),
        "Favorite" to Shape(heart, filled = true),
        "FavoriteBorder" to Shape(heart),
        "Star" to Shape("M12 2 L14.9 8.6 L22 9.3 L16.6 14 L18.2 21 L12 17.3 L5.8 21 L7.4 14 L2 9.3 L9.1 8.6 Z", filled = true),
        "Menu" to Shape("M3 6 H21 M3 12 H21 M3 18 H21"),
        "MoreVert" to Shape("M12 5 V5.01 M12 12 V12.01 M12 19 V19.01"),
        "Add" to Shape("M12 4 V20 M4 12 H20"),
        "Close" to close,
        "Clear" to close,
        "Check" to check,
        "CheckCircle" to Shape(circle(12f, 12f, 10f) + " M7 12 L11 16 L17 8"),
        "Done" to check,
        "Delete" to Shape("M4 7 H20 M9 7 V4 H15 V7 M6 7 L7 21 H17 L18 7 M10 11 V17 M14 11 V17"),
        "Edit" to edit,
        "Create" to edit,
        "Share" to Shape(circle(18f, 5f, 3f) + " " + circle(6f, 12f, 3f) + " " + circle(18f, 19f, 3f) + " M8.7 10.5 L15.3 6.5 M8.7 13.5 L15.3 17.5"),
        "Info" to Shape(circle(12f, 12f, 10f) + " M12 11 V17 M12 7.5 V7.51"),
        "Warning" to Shape("M12 3 L22 21 H2 Z M12 10 V15 M12 18 V18.01"),
        "Email" to Shape("M3 5 H21 V19 H3 Z M3 6 L12 13 L21 6"),
        "Phone" to phone,
        "Call" to phone,
        "Lock" to Shape("M5 11 H19 V21 H5 Z M8 11 V7 A4 4 0 1 1 16 7 V11"),
        "Notifications" to Shape("M6 17 V11 A6 6 0 1 1 18 11 V17 L20 19 H4 Z M10 21 H14"),
        "ShoppingCart" to Shape("M2 3 H5 L7 15 H18 L20 7 H6 M9 20 V20.01 M17 20 V20.01"),
        "Refresh" to Shape("M20 12 A8 8 0 1 1 17.7 6.3 M20 4 V9 H15"),
        "PlayArrow" to Shape("M7 4 L19 12 L7 20 Z", filled = true),
        "ThumbUp" to Shape("M3 11 H7 V21 H3 Z M7 11 L11 3 C13 3 14 4.5 13.5 7 L13 10 H19 C20.5 10 21.5 11.5 21 13 L19 19 C18.7 20.3 17.7 21 16.5 21 H7"),
        "Face" to Shape(circle(12f, 12f, 10f) + " M9 10 V10.01 M15 10 V10.01 M8 15 C9.5 17.5 14.5 17.5 16 15"),
        "Build" to Shape("M3 21 L12 12 M14 4 A5 5 0 1 0 20 10 L16.5 9.5 L14.5 7.5 Z"),
        "DateRange" to Shape("M4 5 H20 V21 H4 Z M4 10 H20 M8 3 V7 M16 3 V7"),
        "LocationOn" to Shape("M12 22 C6 14 5 11 5 9 A7 7 0 1 1 19 9 C19 11 18 14 12 22 Z " + circle(12f, 9f, 2.5f)),
        "Place" to Shape("M12 22 C6 14 5 11 5 9 A7 7 0 1 1 19 9 C19 11 18 14 12 22 Z " + circle(12f, 9f, 2.5f)),
        "KeyboardArrowDown" to Shape("M5 9 L12 16 L19 9"),
        "KeyboardArrowUp" to Shape("M5 15 L12 8 L19 15"),
        "KeyboardArrowLeft" to Shape("M15 5 L8 12 L15 19"),
        "KeyboardArrowRight" to Shape("M9 5 L16 12 L9 19")
    )

    /** شكل الأيقونة، أو null إن لم يكن معرّفها معروفًا. */
    fun of(id: String): Shape? = shapes[id]
}
