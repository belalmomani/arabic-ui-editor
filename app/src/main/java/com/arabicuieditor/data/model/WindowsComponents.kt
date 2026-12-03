package com.arabicuieditor.data.model

import com.arabicuieditor.R

/**
 * مكوّنات واجهات Windows Desktop الجاهزة (قائمة جانبية، أشرطة، جدول، نوافذ، تسجيل دخول، إعدادات، لوحة تحكم...).
 * تُبنى من العناصر والحاويات المرنة نفسها وبمراجع نظام التصميم، فتتبع الثيم والوضع الداكن. تصميم واجهة فقط.
 */
internal object WindowsComponents {
    private val P = ProComponents

    private fun nav(label: String, icon: String, selected: Boolean): UiElement {
        val extra = if (selected) mapOf(PropertyKeys.BG_COLOR to P.PRIMARY, PropertyKeys.CORNER_RADIUS to "6") else mapOf(PropertyKeys.CORNER_RADIUS to "6")
        val item = P.row(
            P.fill(), 40f, spacing = 12, padding = 10, extra = extra,
            children = listOf(
                P.image(P.fixed(20f), 20f, icon = icon, iconColor = if (selected) P.ON_PRIMARY else P.MUTED),
                P.text(label, P.fill(), 24f, 14, color = if (selected) P.ON_PRIMARY else null, weight = 1)
            )
        )
        return item
    }

    private fun gap(weight: Int = 1) = P.node(ElementTypes.SPACER, P.fixed(8f), P.fixed(8f), mapOf(PropertyKeys.WEIGHT to "$weight"))

    private fun cell(value: String, bold: Boolean = false, muted: Boolean = false) =
        P.text(value, P.fill(), 22f, 13, bold = bold, color = if (muted) P.MUTED else null, weight = 1)

    private fun tableRow(vararg cells: String, header: Boolean = false) =
        P.row(P.fill(), 36f, spacing = 8, padding = 8, children = cells.map { cell(it, bold = header, muted = header) })

    private fun stat(label: String, value: String) = P.column(
        P.fill(), 96f, spacing = 4, padding = 16, type = ElementTypes.CARD, weight = 1,
        children = listOf(P.text(label, P.fill(), 20f, 13, color = P.MUTED), P.text(value, P.fill(), 36f, 28, bold = true))
    )

    private fun settingRow(label: String, value: String) = P.row(
        P.fill(), 44f, spacing = 8, padding = 8,
        children = listOf(P.text(label, P.fill(), 22f, 14, weight = 1), P.button(value, P.fixed(120f), 32f, ProComponents.BtnStyle.OUTLINE))
    )


    // ——— مكوّنات نقطة البيع (POS) وأشرطة التطبيق ———

    private fun menuBar(t: (Int) -> String) = P.row(
        P.fill(), 32f, spacing = 4, padding = 4, extra = mapOf(PropertyKeys.BG_COLOR to P.SURFACE),
        children = listOf(R.string.wn_menu_file, R.string.wn_menu_edit, R.string.wn_menu_view, R.string.wn_menu_help)
            .map { P.button(t(it), P.fixed(72f), 24f, ProComponents.BtnStyle.TEXT) }
    )

    private fun statusBar(t: (Int) -> String) = P.row(
        P.fill(), 28f, spacing = 12, padding = 6, extra = mapOf(PropertyKeys.BG_COLOR to P.SURFACE),
        children = listOf(
            P.text(t(R.string.wn_status_ready), P.fixed(120f), 20f, 12, color = P.MUTED),
            gap(),
            P.text(t(R.string.wn_status_user), P.fixed(140f), 20f, 12, color = P.MUTED),
            P.text("12:45", P.fixed(60f), 20f, 12, color = P.MUTED)
        )
    )

    private fun productCard(name: String, price: String) = P.column(
        P.fill(), 136f, spacing = 4, padding = 10, type = ElementTypes.CARD, weight = 1,
        children = listOf(
            P.image(P.fill(), 60f, radius = 8),
            P.text(name, P.fill(), 22f, 14, bold = true),
            P.text(price, P.fill(), 22f, 14, color = P.PRIMARY)
        )
    )

    private fun productRow(t: (Int) -> String, a: Int, b: Int, c: Int, d: Int, prices: List<String>) = P.row(
        P.fill(), 136f, spacing = 12,
        children = listOf(a, b, c, d).mapIndexed { i, r -> productCard(t(r), prices[i]) }
    )

    private fun productGrid(t: (Int) -> String) = P.column(
        P.fill(), 532f, spacing = 12, weight = 1,
        children = listOf(
            P.input(t(R.string.wn_search), P.fill(), 40f),
            P.row(
                P.fill(), 36f, spacing = 8,
                children = listOf(
                    P.button(t(R.string.wn_cat_all), P.fixed(90f), 32f),
                    P.button(t(R.string.wn_cat_drinks), P.fixed(90f), 32f, ProComponents.BtnStyle.OUTLINE),
                    P.button(t(R.string.wn_cat_food), P.fixed(90f), 32f, ProComponents.BtnStyle.OUTLINE)
                )
            ),
            productRow(t, R.string.wn_prod_1, R.string.wn_prod_2, R.string.wn_prod_3, R.string.wn_prod_4, listOf("1.50", "1.00", "2.25", "3.00")),
            productRow(t, R.string.wn_prod_2, R.string.wn_prod_3, R.string.wn_prod_4, R.string.wn_prod_1, listOf("1.00", "2.25", "3.00", "1.50")),
            productRow(t, R.string.wn_prod_3, R.string.wn_prod_4, R.string.wn_prod_1, R.string.wn_prod_2, listOf("2.25", "3.00", "1.50", "1.00"))
        )
    )

    private fun cartLine(name: String, qty: String, price: String) = P.row(
        P.fill(), 30f, spacing = 8,
        children = listOf(P.text(name, P.fill(), 22f, 14, weight = 1), P.text(qty, P.fixed(36f), 22f, 14, color = P.MUTED), P.text(price, P.fixed(64f), 22f, 14))
    )

    private fun totalLine(label: String, value: String, bold: Boolean = false) = P.row(
        P.fill(), 26f, spacing = 8,
        children = listOf(P.text(label, P.fill(), 22f, if (bold) 16 else 14, bold = bold, weight = 1), P.text(value, P.fixed(80f), 22f, if (bold) 16 else 14, bold = bold))
    )

    private fun cart(t: (Int) -> String) = P.column(
        P.fixed(380f), 312f, spacing = 6, padding = 12, type = ElementTypes.CARD,
        children = listOf(
            P.text(t(R.string.wn_cart_title), P.fill(), 28f, 18, bold = true),
            cartLine(t(R.string.wn_prod_1), "x2", "3.00"),
            cartLine(t(R.string.wn_prod_3), "x1", "2.25"),
            cartLine(t(R.string.wn_prod_4), "x1", "3.00"),
            P.divider(),
            totalLine(t(R.string.wn_cart_subtotal), "8.25"),
            totalLine(t(R.string.wn_cart_tax), "1.32"),
            totalLine(t(R.string.wn_cart_total), "9.57", bold = true),
            P.button(t(R.string.wn_cart_pay), P.fill(), 40f)
        )
    )

    private fun numpad() = P.column(
        P.fixed(380f), 216f, spacing = 8, padding = 0,
        children = listOf(listOf("7", "8", "9"), listOf("4", "5", "6"), listOf("1", "2", "3"), listOf("C", "0", "⌫")).map { keys ->
            P.row(P.fill(), 48f, spacing = 8, children = keys.map { P.button(it, P.fill(), 48f, ProComponents.BtnStyle.OUTLINE, weight = 1) })
        }
    )

    private fun posWorkspace(t: (Int) -> String) = P.row(
        P.fill(), 540f, spacing = 12,
        children = listOf(
            productGrid(t),
            P.column(P.fixed(380f), 536f, spacing = 8, children = listOf(cart(t), numpad()))
        )
    )

    // ——— مكوّنات مشغّل الوسائط ———

    private fun playerProgress() = P.row(
        P.fill(), 24f, spacing = 8,
        children = listOf(
            P.text("01:24", P.fixed(48f), 22f, 12, color = P.MUTED),
            P.row(
                P.fill(), 22f, spacing = 0, weight = 1,
                children = listOf(
                    P.node(ElementTypes.CONTAINER, P.fixed(100f), P.fixed(6f), mapOf(PropertyKeys.BG_COLOR to P.PRIMARY, PropertyKeys.CORNER_RADIUS to "3", PropertyKeys.WEIGHT to "3")),
                    P.node(ElementTypes.CONTAINER, P.fixed(18f), P.fixed(18f), mapOf(PropertyKeys.BG_COLOR to P.PRIMARY, PropertyKeys.CORNER_RADIUS to "9", PropertyKeys.BORDER_COLOR to P.ON_PRIMARY, PropertyKeys.BORDER_WIDTH to "3")),
                    P.node(ElementTypes.CONTAINER, P.fixed(100f), P.fixed(6f), mapOf(PropertyKeys.BG_COLOR to P.SURFACE, PropertyKeys.CORNER_RADIUS to "3", PropertyKeys.WEIGHT to "5"))
                )
            ),
            P.text("03:45", P.fixed(48f), 22f, 12, color = P.MUTED, align = TextAligns.END)
        )
    )

    private fun playerControls() = P.row(
        P.fill(), 56f, spacing = 16, extra = mapOf(PropertyKeys.ARRANGEMENT to Arrangements.CENTER),
        children = listOf(
            P.button("|◀", P.fixed(56f), 48f, ProComponents.BtnStyle.OUTLINE),
            P.button("▶", P.fixed(72f), 56f),
            P.button("▶|", P.fixed(56f), 48f, ProComponents.BtnStyle.OUTLINE)
        )
    )

    private fun nowPlaying(t: (Int) -> String) = P.column(
        P.fill(), 520f, spacing = 10, padding = 16, type = ElementTypes.CARD, weight = 1,
        children = listOf(
            P.image(P.fill(), 260f, radius = 12),
            P.text(t(R.string.wn_track_1), P.fill(), 30f, 22, bold = true, align = TextAligns.CENTER),
            P.text(t(R.string.wn_artist), P.fill(), 22f, 14, color = P.MUTED, align = TextAligns.CENTER),
            playerProgress(),
            playerControls()
        )
    )

    private fun trackRow(index: String, title: String, duration: String, selected: Boolean) = P.row(
        P.fill(), 44f, spacing = 8, padding = 8,
        extra = if (selected) mapOf(PropertyKeys.BG_COLOR to P.SURFACE, PropertyKeys.CORNER_RADIUS to "8") else emptyMap(),
        children = listOf(
            P.text(index, P.fixed(28f), 24f, 14, color = if (selected) P.PRIMARY else P.MUTED),
            P.text(title, P.fill(), 24f, 14, bold = selected, weight = 1),
            P.text(duration, P.fixed(56f), 24f, 13, color = P.MUTED, align = TextAligns.END)
        )
    )

    private fun playlist(t: (Int) -> String) = P.column(
        P.fixed(420f), 520f, spacing = 4, padding = 12, type = ElementTypes.CARD,
        children = listOf(
            P.text(t(R.string.wn_playlist_title), P.fill(), 32f, 18, bold = true),
            trackRow("1", t(R.string.wn_track_1), "03:45", true),
            trackRow("2", t(R.string.wn_track_2), "04:10", false),
            trackRow("3", t(R.string.wn_track_3), "02:58", false),
            trackRow("4", t(R.string.wn_track_4), "05:21", false),
            trackRow("5", t(R.string.wn_track_5), "03:33", false),
            trackRow("6", t(R.string.wn_track_2), "04:10", false),
            trackRow("7", t(R.string.wn_track_3), "02:58", false)
        )
    )

    private fun playerWorkspace(t: (Int) -> String) = P.row(
        P.fill(), 520f, spacing = 12,
        children = listOf(nowPlaying(t), playlist(t))
    )

    // ——— مكوّنات إدارة المخزون ———

    private fun badge(label: String, color: String): UiElement =
        P.text(label, P.fixed(84f), 24f, 12, bold = true, color = P.ON_PRIMARY, align = TextAligns.CENTER).let {
            it.copy(properties = it.properties + (PropertyKeys.BG_COLOR to color) + (PropertyKeys.CORNER_RADIUS to "12"))
        }

    private fun invRow(vararg cells: UiElement) = P.row(P.fill(), 40f, spacing = 8, padding = 8, children = cells.toList())

    private fun invText(v: String, w: Float? = null, muted: Boolean = false) =
        P.text(v, if (w == null) P.fill() else P.fixed(w), 22f, 13, color = if (muted) P.MUTED else null, weight = if (w == null) 1 else 0)

    private fun filterBar(t: (Int) -> String) = P.row(
        P.fill(), 44f, spacing = 8,
        children = listOf(
            P.input(t(R.string.wn_search), P.fill(), 36f, weight = 1),
            P.button(t(R.string.wn_cat_all), P.fixed(80f), 36f, ProComponents.BtnStyle.OUTLINE),
            P.button(t(R.string.wn_inv_low), P.fixed(90f), 36f, ProComponents.BtnStyle.OUTLINE),
            P.button(t(R.string.wn_inv_add), P.fixed(120f), 36f)
        )
    )

    private fun inventoryTable(t: (Int) -> String) = P.column(
        P.fill(), 312f, spacing = 0, padding = 8, type = ElementTypes.CARD, weight = 1,
        children = listOf(
            invRow(invText(t(R.string.wn_inv_item), muted = true), invText(t(R.string.wn_inv_sku), 100f, true), invText(t(R.string.wn_inv_qty), 70f, true), invText(t(R.string.wn_inv_status), 84f, true), invText(t(R.string.wn_inv_price), 80f, true)),
            P.divider(),
            invRow(invText(t(R.string.wn_inv_i1)), invText("LP-1001", 100f, true), invText("24", 70f), badge(t(R.string.wn_inv_ok), P.PRIMARY), invText("540", 80f)),
            invRow(invText(t(R.string.wn_inv_i2)), invText("PR-2040", 100f, true), invText("3", 70f), badge(t(R.string.wn_inv_low), P.MUTED), invText("120", 80f)),
            invRow(invText(t(R.string.wn_inv_i3)), invText("MN-3302", 100f, true), invText("0", 70f), badge(t(R.string.wn_inv_out), P.DANGER), invText("210", 80f)),
            invRow(invText(t(R.string.wn_inv_i4)), invText("MS-4410", 100f, true), invText("58", 70f), badge(t(R.string.wn_inv_ok), P.PRIMARY), invText("9", 80f)),
            invRow(invText(t(R.string.wn_inv_i5)), invText("KB-5120", 100f, true), invText("31", 70f), badge(t(R.string.wn_inv_ok), P.PRIMARY), invText("25", 80f)),
            invRow(invText(t(R.string.wn_inv_i6)), invText("HP-6007", 100f, true), invText("4", 70f), badge(t(R.string.wn_inv_low), P.MUTED), invText("45", 80f))
        )
    )

    private fun pagination(t: (Int) -> String) = P.row(
        P.fill(), 36f, spacing = 8, extra = mapOf(PropertyKeys.ARRANGEMENT to Arrangements.END),
        children = listOf(
            P.button(t(R.string.wn_prev), P.fixed(80f), 32f, ProComponents.BtnStyle.OUTLINE),
            P.button("1", P.fixed(36f), 32f),
            P.button("2", P.fixed(36f), 32f, ProComponents.BtnStyle.OUTLINE),
            P.button("3", P.fixed(36f), 32f, ProComponents.BtnStyle.OUTLINE),
            P.button(t(R.string.wn_next), P.fixed(80f), 32f, ProComponents.BtnStyle.OUTLINE)
        )
    )

    private fun inventoryWorkspace(t: (Int) -> String) = P.column(
        P.fill(), 520f, spacing = 12,
        children = listOf(
            P.row(
                P.fill(), 96f, spacing = 12,
                children = listOf(
                    stat(t(R.string.wn_inv_s_items), "1,240"),
                    stat(t(R.string.wn_inv_s_low), "18"),
                    stat(t(R.string.wn_inv_s_value), "86k")
                )
            ),
            filterBar(t),
            inventoryTable(t),
            pagination(t)
        )
    )

    // ——— مكوّنات محرر النصوص ———

    private fun formatBar(t: (Int) -> String) = P.row(
        P.fill(), 44f, spacing = 6, padding = 4, type = ElementTypes.CARD,
        children = listOf(
            P.button(t(R.string.wn_fmt_style), P.fixed(100f), 32f, ProComponents.BtnStyle.OUTLINE),
            P.input("14", P.fixed(64f), 32f),
            P.button("B", P.fixed(36f), 32f, ProComponents.BtnStyle.OUTLINE),
            P.button("I", P.fixed(36f), 32f, ProComponents.BtnStyle.OUTLINE),
            P.button("U", P.fixed(36f), 32f, ProComponents.BtnStyle.OUTLINE),
            gap(),
            P.button(t(R.string.wn_fmt_right), P.fixed(60f), 32f, ProComponents.BtnStyle.OUTLINE),
            P.button(t(R.string.wn_fmt_center), P.fixed(60f), 32f, ProComponents.BtnStyle.OUTLINE),
            P.button(t(R.string.wn_fmt_left), P.fixed(60f), 32f, ProComponents.BtnStyle.OUTLINE)
        )
    )

    private fun findBar(t: (Int) -> String) = P.row(
        P.fill(), 44f, spacing = 8,
        children = listOf(
            P.input(t(R.string.wn_search), P.fill(), 36f, weight = 1),
            P.input(t(R.string.wn_find_replace), P.fill(), 36f, weight = 1),
            P.button(t(R.string.wn_next), P.fixed(80f), 36f, ProComponents.BtnStyle.OUTLINE),
            P.button(t(R.string.wn_find_replace_btn), P.fixed(100f), 36f)
        )
    )

    private fun editorArea(t: (Int) -> String) = P.row(
        P.fill(), 360f, spacing = 0, padding = 8, type = ElementTypes.CARD, weight = 1,
        children = listOf(
            P.node(
                ElementTypes.LIST, P.fixed(44f), P.fixed(344f),
                mapOf(PropertyKeys.ITEMS to (1..12).joinToString("\n"), PropertyKeys.ITEM_HEIGHT to "28", PropertyKeys.BG_COLOR to P.SURFACE, PropertyKeys.CORNER_RADIUS to "6")
            ),
            P.node(
                ElementTypes.LIST, P.fill(), P.fixed(344f),
                mapOf(PropertyKeys.ITEMS to t(R.string.wn_doc_lines), PropertyKeys.ITEM_HEIGHT to "28", PropertyKeys.WEIGHT to "1")
            )
        )
    )

    private fun editorWorkspace(t: (Int) -> String) = P.column(
        P.fill(), 520f, spacing = 12,
        children = listOf(formatBar(t), findBar(t), editorArea(t))
    )

    // ——— مكوّنات المحادثة ———

    private fun contactRow(name: String, last: String, time: String, selected: Boolean) = P.row(
        P.fill(), 60f, spacing = 10, padding = 8,
        extra = if (selected) mapOf(PropertyKeys.BG_COLOR to P.SURFACE, PropertyKeys.CORNER_RADIUS to "8") else mapOf(PropertyKeys.CORNER_RADIUS to "8"),
        children = listOf(
            P.image(P.fixed(40f), 40f, icon = "AccountCircle", iconColor = P.PRIMARY),
            P.column(
                P.fill(), 44f, spacing = 0, weight = 1,
                children = listOf(P.text(name, P.fill(), 22f, 14, bold = true), P.text(last, P.fill(), 20f, 12, color = P.MUTED))
            ),
            P.text(time, P.fixed(48f), 20f, 12, color = P.MUTED)
        )
    )

    private fun chatContacts(t: (Int) -> String) = P.column(
        P.fixed(300f), 596f, spacing = 6, padding = 12, type = ElementTypes.CARD,
        children = listOf(
            P.input(t(R.string.wn_search), P.fill(), 36f),
            contactRow(t(R.string.wn_chat_c1), t(R.string.wn_chat_l1), "12:40", true),
            contactRow(t(R.string.wn_chat_c2), t(R.string.wn_chat_l2), "11:05", false),
            contactRow(t(R.string.wn_chat_c3), t(R.string.wn_chat_l3), "09:30", false),
            contactRow(t(R.string.wn_chat_c4), t(R.string.wn_chat_l4), "أمس", false),
            contactRow(t(R.string.wn_chat_c5), t(R.string.wn_chat_l5), "أمس", false)
        )
    )

    private fun chatHeader(t: (Int) -> String) = P.row(
        P.fill(), 56f, spacing = 10, padding = 8, extra = mapOf(PropertyKeys.BG_COLOR to P.SURFACE, PropertyKeys.CORNER_RADIUS to "8"),
        children = listOf(
            P.image(P.fixed(36f), 36f, icon = "AccountCircle", iconColor = P.PRIMARY),
            P.column(
                P.fill(), 40f, spacing = 0, weight = 1,
                children = listOf(P.text(t(R.string.wn_chat_c1), P.fill(), 22f, 15, bold = true), P.text(t(R.string.wn_chat_online), P.fill(), 18f, 12, color = P.MUTED))
            ),
            P.image(P.fixed(24f), 24f, icon = "Call", iconColor = P.MUTED),
            P.image(P.fixed(24f), 24f, icon = "MoreVert", iconColor = P.MUTED)
        )
    )

    private fun bubble(text: String, mine: Boolean) = P.row(
        P.fixed(420f), 44f, spacing = 0, padding = 10,
        extra = mapOf(
            PropertyKeys.BG_COLOR to (if (mine) P.PRIMARY else P.SURFACE), PropertyKeys.CORNER_RADIUS to "14",
            PropertyKeys.SELF_ALIGN_H to (if (mine) Aligns.END else Aligns.START)
        ),
        children = listOf(P.text(text, P.fill(), 24f, 14, color = if (mine) P.ON_PRIMARY else null, weight = 1))
    )

    private fun chatMessages(t: (Int) -> String) = P.column(
        P.fill(), 360f, spacing = 10, padding = 8, weight = 1,
        children = listOf(
            bubble(t(R.string.wn_chat_m1), false),
            bubble(t(R.string.wn_chat_m2), true),
            bubble(t(R.string.wn_chat_m3), false),
            bubble(t(R.string.wn_chat_m4), true)
        )
    )

    private fun chatComposer(t: (Int) -> String) = P.row(
        P.fill(), 48f, spacing = 8,
        children = listOf(
            P.image(P.fixed(28f), 28f, icon = "Add", iconColor = P.MUTED),
            P.input(t(R.string.wn_chat_type), P.fill(), 40f, weight = 1),
            P.button(t(R.string.wn_chat_send), P.fixed(90f), 40f)
        )
    )

    private fun chatWorkspace(t: (Int) -> String) = P.row(
        P.fill(), 620f, spacing = 12, padding = 12,
        children = listOf(
            chatContacts(t),
            P.column(
                P.fill(), 596f, spacing = 8, weight = 1,
                children = listOf(chatHeader(t), chatMessages(t), chatComposer(t))
            )
        )
    )

    // ——— مكوّنات التقويم ———

    private val WEEKDAYS = listOf(
        R.string.wn_cal_d1, R.string.wn_cal_d2, R.string.wn_cal_d3, R.string.wn_cal_d4,
        R.string.wn_cal_d5, R.string.wn_cal_d6, R.string.wn_cal_d7
    )

    private fun calHeader(t: (Int) -> String) = P.row(
        P.fill(), 44f, spacing = 8,
        children = listOf(
            P.button("‹", P.fixed(40f), 36f, ProComponents.BtnStyle.OUTLINE),
            P.text(t(R.string.wn_cal_month), P.fill(), 32f, 20, bold = true, align = TextAligns.CENTER, weight = 1),
            P.button("›", P.fixed(40f), 36f, ProComponents.BtnStyle.OUTLINE),
            P.button(t(R.string.wn_cal_today), P.fixed(90f), 36f)
        )
    )

    private fun calWeekdays(t: (Int) -> String) = P.row(
        P.fill(), 28f, spacing = 6,
        children = WEEKDAYS.map { P.text(t(it), P.fill(), 22f, 13, bold = true, color = P.MUTED, align = TextAligns.CENTER, weight = 1) }
    )

    private fun calDay(day: Int, today: Boolean, event: String?) = P.column(
        P.fill(), 76f, spacing = 2, padding = 6, weight = 1, type = ElementTypes.CARD,
        extra = if (today) mapOf(PropertyKeys.BG_COLOR to P.PRIMARY) else emptyMap(),
        children = listOf(
            P.text("$day", P.fill(), 22f, 14, bold = true, color = if (today) P.ON_PRIMARY else null),
            P.text(event.orEmpty(), P.fill(), 20f, 11, color = if (today) P.ON_PRIMARY else P.MUTED)
        )
    )

    private fun calGrid(t: (Int) -> String) = P.column(
        P.fill(), 556f, spacing = 6, padding = 12, type = ElementTypes.CARD, weight = 1,
        children = listOf(calHeader(t), calWeekdays(t)) + (0 until 5).map { w ->
            P.row(
                P.fill(), 80f, spacing = 6,
                children = (1..7).map { d ->
                    val n = w * 7 + d
                    calDay(n, n == 12, if (n == 5 || n == 12 || n == 19) t(R.string.wn_cal_event_short) else null)
                }
            )
        }
    )

    private fun agendaRow(time: String, title: String) = P.row(
        P.fill(), 52f, spacing = 8, padding = 8, extra = mapOf(PropertyKeys.BG_COLOR to P.SURFACE, PropertyKeys.CORNER_RADIUS to "8"),
        children = listOf(
            P.text(time, P.fixed(56f), 22f, 13, bold = true, color = P.PRIMARY),
            P.text(title, P.fill(), 22f, 13, weight = 1)
        )
    )

    private fun calAgenda(t: (Int) -> String) = P.column(
        P.fixed(300f), 576f, spacing = 8, padding = 12, type = ElementTypes.CARD,
        children = listOf(
            P.text(t(R.string.wn_cal_agenda), P.fill(), 32f, 18, bold = true),
            P.divider(),
            agendaRow("09:00", t(R.string.wn_cal_e1)),
            agendaRow("11:30", t(R.string.wn_cal_e2)),
            agendaRow("14:00", t(R.string.wn_cal_e3)),
            agendaRow("16:30", t(R.string.wn_cal_e4)),
            P.button(t(R.string.wn_cal_add), P.fill(), 36f)
        )
    )

    private fun calWorkspace(t: (Int) -> String) = P.row(
        P.fill(), 600f, spacing = 12, padding = 12,
        children = listOf(calGrid(t), calAgenda(t))
    )

    // ——— مكوّنات الفاتورة ———

    private fun invoiceHeader(t: (Int) -> String) = P.row(
        P.fill(), 80f, spacing = 8, padding = 12, type = ElementTypes.CARD,
        children = listOf(
            P.column(
                P.fill(), 52f, spacing = 0, weight = 1,
                children = listOf(P.text(t(R.string.wn_invc_title), P.fill(), 32f, 20, bold = true), P.text(t(R.string.wn_invc_meta), P.fill(), 20f, 13, color = P.MUTED))
            ),
            P.button(t(R.string.wn_invc_print), P.fixed(100f), 36f, ProComponents.BtnStyle.OUTLINE),
            P.button(t(R.string.wn_invc_save), P.fixed(100f), 36f)
        )
    )

    private fun invoiceItems(t: (Int) -> String) = P.column(
        P.fill(), 300f, spacing = 4, padding = 8, type = ElementTypes.CARD,
        children = listOf(
            tableRow(t(R.string.wn_invc_h_item), t(R.string.wn_invc_h_qty), t(R.string.wn_invc_h_price), t(R.string.wn_invc_h_total), header = true),
            tableRow(t(R.string.wn_invc_i1), "2", "45.00", "90.00"),
            tableRow(t(R.string.wn_invc_i2), "1", "120.00", "120.00"),
            tableRow(t(R.string.wn_invc_i3), "4", "15.50", "62.00"),
            tableRow(t(R.string.wn_invc_i4), "3", "30.00", "90.00"),
            tableRow(t(R.string.wn_invc_i5), "1", "75.00", "75.00")
        )
    )

    private fun invoiceFooter(t: (Int) -> String) = P.row(
        P.fill(), 120f, spacing = 12,
        children = listOf(
            P.column(
                P.fill(), 120f, spacing = 8, padding = 12, type = ElementTypes.CARD, weight = 1,
                children = listOf(P.text(t(R.string.wn_invc_notes), P.fill(), 22f, 14, bold = true), P.input(t(R.string.wn_invc_notes_hint), P.fill(), 40f))
            ),
            P.column(
                P.fixed(320f), 120f, spacing = 4, padding = 12, type = ElementTypes.CARD,
                children = listOf(
                    totalLine(t(R.string.wn_invc_subtotal), "437.00"),
                    totalLine(t(R.string.wn_invc_tax), "69.92"),
                    totalLine(t(R.string.wn_invc_grand), "506.92", bold = true)
                )
            )
        )
    )

    private fun invoiceWorkspace(t: (Int) -> String) = P.column(
        P.fill(), 600f, spacing = 12, padding = 12,
        children = listOf(invoiceHeader(t), invoiceItems(t), invoiceFooter(t))
    )

    // ——— مكوّنات لوحة المهام ———

    private fun taskCard(title: String, desc: String, who: String) = P.column(
        P.fill(), 92f, spacing = 4, padding = 10,
        extra = mapOf(PropertyKeys.BG_COLOR to P.SURFACE, PropertyKeys.CORNER_RADIUS to "8"),
        children = listOf(
            P.text(title, P.fill(), 24f, 14, bold = true),
            P.text(desc, P.fill(), 20f, 12, color = P.MUTED),
            P.row(
                P.fill(), 20f, spacing = 6,
                children = listOf(
                    P.image(P.fixed(18f), 18f, icon = "AccountCircle", iconColor = P.PRIMARY),
                    P.text(who, P.fill(), 20f, 12, weight = 1)
                )
            )
        )
    )

    private fun kanbanColumn(title: String, tasks: List<Int>, t: (Int) -> String, descs: List<Int>, whos: List<Int>) = P.column(
        P.fill(), 520f, spacing = 8, padding = 10, type = ElementTypes.CARD, weight = 1,
        children = listOf(
            P.row(
                P.fill(), 32f, spacing = 8,
                children = listOf(
                    P.text(title, P.fill(), 28f, 15, bold = true, weight = 1),
                    P.text("${tasks.size}", P.fixed(32f), 28f, 14, color = P.MUTED)
                )
            )
        ) + tasks.indices.map { i -> taskCard(t(tasks[i]), t(descs[i]), t(whos[i])) }
    )

    private val KB_DESCS = listOf(R.string.wn_kb_d1, R.string.wn_kb_d2, R.string.wn_kb_d3)
    private val KB_WHOS = listOf(R.string.wn_kb_w1, R.string.wn_kb_w2, R.string.wn_kb_w3)

    private fun kanbanTodo(t: (Int) -> String) =
        kanbanColumn(t(R.string.wn_kb_todo), listOf(R.string.wn_kb_t1, R.string.wn_kb_t2, R.string.wn_kb_t3), t, KB_DESCS, KB_WHOS)

    private fun kanbanBoard(t: (Int) -> String) = P.row(
        P.fill(), 520f, spacing = 12,
        children = listOf(
            kanbanTodo(t),
            kanbanColumn(t(R.string.wn_kb_doing), listOf(R.string.wn_kb_t4, R.string.wn_kb_t5, R.string.wn_kb_t6), t, KB_DESCS, KB_WHOS),
            kanbanColumn(t(R.string.wn_kb_done), listOf(R.string.wn_kb_t7, R.string.wn_kb_t8, R.string.wn_kb_t9), t, KB_DESCS, KB_WHOS)
        )
    )

    private fun kanbanWorkspace(t: (Int) -> String) = P.column(
        P.fill(), 600f, spacing = 12, padding = 12,
        children = listOf(
            P.row(
                P.fill(), 44f, spacing = 8,
                children = listOf(
                    P.text(t(R.string.wn_kb_title), P.fill(), 32f, 20, bold = true, weight = 1),
                    P.button(t(R.string.wn_kb_new), P.fixed(130f), 36f)
                )
            ),
            kanbanBoard(t)
        )
    )

    val presets: List<ComponentPreset> = listOf(

        P.preset("win_title_bar", R.string.wn_p_title_bar, PresetCategory.WINDOWS) { t ->
            P.row(
                P.fill(), 32f, spacing = 8, padding = 8, extra = mapOf(PropertyKeys.BG_COLOR to P.SURFACE),
                children = listOf(
                    P.image(P.fixed(16f), 16f, icon = "Build", iconColor = P.PRIMARY),
                    P.text(t(R.string.wn_app_name), P.fill(), 20f, 12, weight = 1),
                    P.button("─", P.fixed(40f), 28f, ProComponents.BtnStyle.TEXT),
                    P.button("▢", P.fixed(40f), 28f, ProComponents.BtnStyle.TEXT),
                    P.button("✕", P.fixed(40f), 28f, ProComponents.BtnStyle.DANGER)
                )
            )
        },

        P.preset("win_sidebar", R.string.wn_p_sidebar, PresetCategory.WINDOWS) { t ->
            P.column(
                P.fixed(240f), 640f, spacing = 4, padding = 12, extra = mapOf(PropertyKeys.BG_COLOR to P.SURFACE),
                children = listOf(
                    P.text(t(R.string.wn_sidebar_title), P.fill(), 36f, 18, bold = true),
                    P.divider(),
                    nav(t(R.string.wn_nav_home), "Home", true),
                    nav(t(R.string.wn_nav_files), "Place", false),
                    nav(t(R.string.wn_nav_reports), "DateRange", false),
                    nav(t(R.string.wn_nav_users), "Person", false),
                    gap(),
                    P.divider(),
                    nav(t(R.string.wn_nav_settings), "Settings", false)
                )
            )
        },

        P.preset("win_toolbar", R.string.wn_p_toolbar, PresetCategory.WINDOWS) { t ->
            P.row(
                P.fill(), 48f, spacing = 8, padding = 8, extra = mapOf(PropertyKeys.BG_COLOR to P.SURFACE),
                children = listOf(
                    P.button(t(R.string.wn_tb_new), P.fixed(80f), 32f),
                    P.button(t(R.string.wn_tb_open), P.fixed(80f), 32f, ProComponents.BtnStyle.OUTLINE),
                    P.button(t(R.string.wn_tb_save), P.fixed(80f), 32f, ProComponents.BtnStyle.OUTLINE),
                    gap(),
                    P.input(t(R.string.wn_search), P.fixed(240f), 32f)
                )
            )
        },

        P.preset("win_tabs", R.string.wn_p_tabs, PresetCategory.WINDOWS) { t ->
            P.column(
                P.fill(), 220f, spacing = 0,
                children = listOf(
                    P.row(
                        P.fill(), 40f, spacing = 4,
                        children = listOf(
                            P.button(t(R.string.wn_tab_general), P.fixed(110f), 36f),
                            P.button(t(R.string.wn_tab_advanced), P.fixed(110f), 36f, ProComponents.BtnStyle.TEXT),
                            P.button(t(R.string.wn_tab_about), P.fixed(110f), 36f, ProComponents.BtnStyle.TEXT)
                        )
                    ),
                    P.column(
                        P.fill(), 180f, padding = 16, type = ElementTypes.CARD, weight = 1,
                        children = listOf(P.text(t(R.string.wn_tab_body), P.fill(), 24f, 14))
                    )
                )
            )
        },

        P.preset("win_table", R.string.wn_p_table, PresetCategory.WINDOWS) { t ->
            P.column(
                P.fill(), 252f, spacing = 0, padding = 8, type = ElementTypes.CARD,
                children = listOf(
                    tableRow(t(R.string.wn_tbl_name), t(R.string.wn_tbl_role), t(R.string.wn_tbl_status), t(R.string.wn_tbl_date), header = true),
                    P.divider(),
                    tableRow(t(R.string.wn_row_n1), t(R.string.wn_row_r1), t(R.string.wn_row_s1), "2026-01-05"),
                    tableRow(t(R.string.wn_row_n2), t(R.string.wn_row_r2), t(R.string.wn_row_s1), "2026-01-12"),
                    tableRow(t(R.string.wn_row_n3), t(R.string.wn_row_r3), t(R.string.wn_row_s2), "2026-02-01"),
                    tableRow(t(R.string.wn_row_n4), t(R.string.wn_row_r2), t(R.string.wn_row_s1), "2026-02-14")
                )
            )
        },

        P.preset("win_dialog", R.string.wn_p_dialog, PresetCategory.WINDOWS) { t ->
            P.column(
                P.fixed(440f), 190f, spacing = 12, padding = 20, type = ElementTypes.CARD,
                children = listOf(
                    P.text(t(R.string.wn_dlg_title), P.fill(), 30f, 20, bold = true),
                    P.text(t(R.string.wn_dlg_body), P.fill(), 44f, 14, color = P.MUTED),
                    P.row(
                        P.fill(), 40f, spacing = 8, extra = mapOf(PropertyKeys.ARRANGEMENT to Arrangements.END),
                        children = listOf(
                            P.button(t(R.string.wn_dlg_cancel), P.fixed(90f), 36f, ProComponents.BtnStyle.TEXT),
                            P.button(t(R.string.wn_dlg_dont), P.fixed(110f), 36f, ProComponents.BtnStyle.OUTLINE),
                            P.button(t(R.string.wn_tb_save), P.fixed(90f), 36f)
                        )
                    )
                )
            )
        },

        P.preset("win_login", R.string.wn_p_login, PresetCategory.WINDOWS) { t ->
            P.column(
                P.fixed(380f), 400f, spacing = 12, padding = 24, type = ElementTypes.CARD,
                extra = mapOf(PropertyKeys.CHILD_ALIGN_H to Aligns.CENTER),
                children = listOf(
                    P.image(P.fixed(64f), 64f, icon = "AccountCircle", iconColor = P.PRIMARY),
                    P.text(t(R.string.wn_login_title), P.fill(), 36f, 24, bold = true, align = TextAligns.CENTER),
                    P.input(t(R.string.wn_login_user)),
                    P.input(t(R.string.wn_login_pass)),
                    P.text(t(R.string.wn_login_remember), P.fill(), 24f, 13, color = P.MUTED),
                    P.button(t(R.string.wn_login_btn), P.fill(), 44f)
                )
            )
        },

        // بطاقة تواصل اختيارية: البريد والهاتف موسومان لتعبئتهما من معالج الصفحات.
        P.preset("win_contact_card", R.string.wn_p_contact_card, PresetCategory.WINDOWS) { t ->
            fun slot(e: UiElement, kind: String) =
                e.copy(properties = e.properties + (com.arabicuieditor.data.planner.ContentSlots.SLOT_KEY to kind))
            P.column(
                P.fixed(380f), 150f, spacing = 6, padding = 16, type = ElementTypes.CARD,
                children = listOf(
                    P.text(t(R.string.wn_contact_title), P.fill(), 28f, 16, bold = true),
                    slot(P.text(t(R.string.pc_profile_email), P.fill(), 24f, 13, color = P.MUTED), com.arabicuieditor.data.planner.ContentSlots.SLOT_EMAIL),
                    slot(P.text(t(R.string.fill_phone_sample), P.fill(), 24f, 13, color = P.MUTED), com.arabicuieditor.data.planner.ContentSlots.SLOT_PHONE)
                )
            )
        },

        P.preset("win_settings", R.string.wn_p_settings, PresetCategory.WINDOWS) { t ->
            P.column(
                P.fill(), 300f, spacing = 8, padding = 16,
                children = listOf(
                    P.text(t(R.string.wn_set_title), P.fill(), 40f, 26, bold = true),
                    P.column(
                        P.fill(), 168f, spacing = 0, padding = 8, type = ElementTypes.CARD,
                        children = listOf(
                            settingRow(t(R.string.wn_set_theme), t(R.string.wn_set_theme_val)),
                            P.divider(),
                            settingRow(t(R.string.wn_set_lang), t(R.string.wn_set_lang_val)),
                            P.divider(),
                            settingRow(t(R.string.wn_set_notif), t(R.string.wn_set_notif_val))
                        )
                    ),
                    P.button(t(R.string.wn_set_apply), P.fixed(140f), 40f)
                )
            )
        },

        P.preset("win_dashboard", R.string.wn_p_dashboard, PresetCategory.WINDOWS) { t ->
            P.column(
                P.fill(), 360f, spacing = 12, padding = 16,
                children = listOf(
                    P.text(t(R.string.wn_dash_title), P.fill(), 40f, 26, bold = true),
                    P.row(
                        P.fill(), 96f, spacing = 12,
                        children = listOf(
                            stat(t(R.string.wn_stat_users), "1,284"),
                            stat(t(R.string.wn_stat_sales), "12.4k"),
                            stat(t(R.string.wn_stat_tasks), "37")
                        )
                    ),
                    P.column(
                        P.fill(), 200f, spacing = 8, padding = 16, type = ElementTypes.CARD, weight = 1,
                        children = listOf(
                            P.text(t(R.string.wn_stat_chart), P.fill(), 24f, 14, color = P.MUTED),
                            P.image(P.fill(), 140f, radius = 8, weight = 1)
                        )
                    )
                )
            )
        },

        P.preset("win_file_manager", R.string.wn_p_files, PresetCategory.WINDOWS) { t ->
            P.column(
                P.fill(), 340f, spacing = 8, padding = 12,
                children = listOf(
                    P.input(t(R.string.wn_files_path), P.fill(), 36f),
                    P.row(
                        P.fill(), 280f, spacing = 12, weight = 1,
                        children = listOf(
                            P.node(
                                ElementTypes.LIST, P.fixed(200f), P.fixed(280f),
                                mapOf(PropertyKeys.ITEMS to t(R.string.wn_files_folders), PropertyKeys.ITEM_HEIGHT to "36", PropertyKeys.BG_COLOR to P.SURFACE, PropertyKeys.CORNER_RADIUS to "8")
                            ),
                            P.node(
                                ElementTypes.LIST, P.fill(), P.fixed(280f),
                                mapOf(PropertyKeys.ITEMS to t(R.string.wn_files_list), PropertyKeys.ITEM_HEIGHT to "36", PropertyKeys.WEIGHT to "1", PropertyKeys.BG_COLOR to P.SURFACE, PropertyKeys.CORNER_RADIUS to "8")
                            )
                        )
                    )
                )
            )
        },

        P.preset("win_report", R.string.wn_p_report, PresetCategory.WINDOWS) { t ->
            P.column(
                P.fill(), 300f, spacing = 8, padding = 16, type = ElementTypes.CARD,
                children = listOf(
                    P.row(
                        P.fill(), 40f, spacing = 8,
                        children = listOf(
                            P.text(t(R.string.wn_rep_title), P.fill(), 32f, 20, bold = true, weight = 1),
                            P.button(t(R.string.wn_rep_export), P.fixed(100f), 36f, ProComponents.BtnStyle.OUTLINE)
                        )
                    ),
                    P.divider(),
                    tableRow(t(R.string.wn_tbl_name), t(R.string.wn_rep_total), header = true),
                    tableRow(t(R.string.wn_row_n1), "4,200"),
                    tableRow(t(R.string.wn_row_n2), "3,150"),
                    tableRow(t(R.string.wn_row_n3), "2,780"),
                    P.divider(),
                    P.text(t(R.string.wn_rep_total) + ": 10,130", P.fill(), 28f, 16, bold = true)
                )
            )
        },

        P.preset("win_floating_panel", R.string.wn_p_floating, PresetCategory.WINDOWS) { t ->
            P.column(
                P.fixed(300f), 230f, spacing = 8, padding = 12, type = ElementTypes.CARD,
                children = listOf(
                    P.row(
                        P.fill(), 36f, spacing = 8,
                        children = listOf(
                            P.text(t(R.string.wn_float_title), P.fill(), 28f, 16, bold = true, weight = 1),
                            P.button("✕", P.fixed(36f), 32f, ProComponents.BtnStyle.TEXT)
                        )
                    ),
                    P.divider(),
                    settingRow(t(R.string.wn_float_opt1), "✓"),
                    settingRow(t(R.string.wn_float_opt2), "✓"),
                    P.button(t(R.string.wn_set_apply), P.fill(), 36f)
                )
            )
        },

        P.preset("win_menu_bar", R.string.wn_p_menu_bar, PresetCategory.WINDOWS) { t -> menuBar(t) },
        P.preset("win_status_bar", R.string.wn_p_status_bar, PresetCategory.WINDOWS) { t -> statusBar(t) },
        P.preset("win_product_grid", R.string.wn_p_product_grid, PresetCategory.WINDOWS) { t -> productGrid(t) },
        P.preset("win_cart", R.string.wn_p_cart, PresetCategory.WINDOWS) { t -> cart(t) },
        P.preset("win_numpad", R.string.wn_p_numpad, PresetCategory.WINDOWS) { _ -> numpad() },
        P.preset("win_pos_workspace", R.string.wn_p_pos_workspace, PresetCategory.WINDOWS) { t -> posWorkspace(t) },
        P.preset("win_player_progress", R.string.wn_p_player_progress, PresetCategory.WINDOWS) { _ -> playerProgress() },
        P.preset("win_player_controls", R.string.wn_p_player_controls, PresetCategory.WINDOWS) { _ -> playerControls() },
        P.preset("win_now_playing", R.string.wn_p_now_playing, PresetCategory.WINDOWS) { t -> nowPlaying(t) },
        P.preset("win_playlist", R.string.wn_p_playlist, PresetCategory.WINDOWS) { t -> playlist(t) },
        P.preset("win_player_workspace", R.string.wn_p_player_workspace, PresetCategory.WINDOWS) { t -> playerWorkspace(t) },
        P.preset("win_filter_bar", R.string.wn_p_filter_bar, PresetCategory.WINDOWS) { t -> filterBar(t) },
        P.preset("win_inventory_table", R.string.wn_p_inventory_table, PresetCategory.WINDOWS) { t -> inventoryTable(t) },
        P.preset("win_pagination", R.string.wn_p_pagination, PresetCategory.WINDOWS) { t -> pagination(t) },
        P.preset("win_inventory_workspace", R.string.wn_p_inventory_workspace, PresetCategory.WINDOWS) { t -> inventoryWorkspace(t) },
        P.preset("win_format_bar", R.string.wn_p_format_bar, PresetCategory.WINDOWS) { t -> formatBar(t) },
        P.preset("win_find_bar", R.string.wn_p_find_bar, PresetCategory.WINDOWS) { t -> findBar(t) },
        P.preset("win_editor_area", R.string.wn_p_editor_area, PresetCategory.WINDOWS) { t -> editorArea(t) },
        P.preset("win_editor_workspace", R.string.wn_p_editor_workspace, PresetCategory.WINDOWS) { t -> editorWorkspace(t) },
        P.preset("win_chat_contacts", R.string.wn_p_chat_contacts, PresetCategory.WINDOWS) { t -> chatContacts(t) },
        P.preset("win_chat_header", R.string.wn_p_chat_header, PresetCategory.WINDOWS) { t -> chatHeader(t) },
        P.preset("win_chat_messages", R.string.wn_p_chat_messages, PresetCategory.WINDOWS) { t -> chatMessages(t) },
        P.preset("win_chat_composer", R.string.wn_p_chat_composer, PresetCategory.WINDOWS) { t -> chatComposer(t) },
        P.preset("win_chat_workspace", R.string.wn_p_chat_workspace, PresetCategory.WINDOWS) { t -> chatWorkspace(t) },
        P.preset("win_cal_header", R.string.wn_p_cal_header, PresetCategory.WINDOWS) { t -> calHeader(t) },
        P.preset("win_cal_grid", R.string.wn_p_cal_grid, PresetCategory.WINDOWS) { t -> calGrid(t) },
        P.preset("win_cal_agenda", R.string.wn_p_cal_agenda, PresetCategory.WINDOWS) { t -> calAgenda(t) },
        P.preset("win_cal_workspace", R.string.wn_p_cal_workspace, PresetCategory.WINDOWS) { t -> calWorkspace(t) },
        P.preset("win_invoice_header", R.string.wn_p_invoice_header, PresetCategory.WINDOWS) { t -> invoiceHeader(t) },
        P.preset("win_invoice_items", R.string.wn_p_invoice_items, PresetCategory.WINDOWS) { t -> invoiceItems(t) },
        P.preset("win_invoice_footer", R.string.wn_p_invoice_footer, PresetCategory.WINDOWS) { t -> invoiceFooter(t) },
        P.preset("win_invoice_workspace", R.string.wn_p_invoice_workspace, PresetCategory.WINDOWS) { t -> invoiceWorkspace(t) },
        P.preset("win_kanban_column", R.string.wn_p_kanban_column, PresetCategory.WINDOWS) { t -> kanbanTodo(t) },
        P.preset("win_kanban_board", R.string.wn_p_kanban_board, PresetCategory.WINDOWS) { t -> kanbanBoard(t) },
        P.preset("win_kanban_workspace", R.string.wn_p_kanban_workspace, PresetCategory.WINDOWS) { t -> kanbanWorkspace(t) }
    )
}
