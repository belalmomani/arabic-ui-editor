package com.arabicuieditor.data.model

import com.arabicuieditor.R

/**
 * قوالب شاشات Windows Desktop كاملة، مركّبة من مكوّنات فئة Windows. تظهر في مشاريع Windows فقط
 * وتُبنى بنافذة 1280×720. قوالب Android في [Templates] لا تتأثر.
 */
object WindowsTemplates {
    val all: List<AppTemplate> = listOf(
        AppTemplate(
            "tpl_win_dashboard", R.string.tpl_win_dashboard, R.string.tpl_win_dashboard_d, TemplateCategory.ADMIN,
            listOf(TemplateScreen(R.string.ts_win_dashboard, listOf("win_title_bar", "win_toolbar", "win_dashboard")))
        ),
        AppTemplate(
            "tpl_win_login", R.string.tpl_win_login, R.string.tpl_win_login_d, TemplateCategory.LOGIN,
            listOf(TemplateScreen(R.string.ts_win_login, listOf("win_title_bar", "win_login", "win_contact_card")))
        ),
        AppTemplate(
            "tpl_win_settings", R.string.tpl_win_settings, R.string.tpl_win_settings_d, TemplateCategory.ADMIN,
            listOf(TemplateScreen(R.string.ts_win_settings, listOf("win_title_bar", "win_tabs", "win_settings")))
        ),
        AppTemplate(
            "tpl_win_files", R.string.tpl_win_files, R.string.tpl_win_files_d, TemplateCategory.ADMIN,
            listOf(TemplateScreen(R.string.ts_win_files, listOf("win_title_bar", "win_toolbar", "win_file_manager")))
        ),
        AppTemplate(
            "tpl_win_reports", R.string.tpl_win_reports, R.string.tpl_win_reports_d, TemplateCategory.ADMIN,
            listOf(TemplateScreen(R.string.ts_win_reports, listOf("win_title_bar", "win_toolbar", "win_report")))
        ),
        AppTemplate(
            "tpl_win_pos", R.string.tpl_win_pos, R.string.tpl_win_pos_d, TemplateCategory.ADMIN,
            listOf(TemplateScreen(R.string.ts_win_pos, listOf("win_title_bar", "win_menu_bar", "win_pos_workspace", "win_status_bar")))
        ),
        AppTemplate(
            "tpl_win_player", R.string.tpl_win_player, R.string.tpl_win_player_d, TemplateCategory.ADMIN,
            listOf(TemplateScreen(R.string.ts_win_player, listOf("win_title_bar", "win_menu_bar", "win_player_workspace")))
        ),
        AppTemplate(
            "tpl_win_inventory", R.string.tpl_win_inventory, R.string.tpl_win_inventory_d, TemplateCategory.ADMIN,
            listOf(TemplateScreen(R.string.ts_win_inventory, listOf("win_title_bar", "win_menu_bar", "win_inventory_workspace")))
        ),
        AppTemplate(
            "tpl_win_editor", R.string.tpl_win_editor, R.string.tpl_win_editor_d, TemplateCategory.ADMIN,
            listOf(TemplateScreen(R.string.ts_win_editor, listOf("win_title_bar", "win_menu_bar", "win_editor_workspace", "win_status_bar")))
        ),
        AppTemplate(
            "tpl_win_chat", R.string.tpl_win_chat, R.string.tpl_win_chat_d, TemplateCategory.ADMIN,
            listOf(TemplateScreen(R.string.ts_win_chat, listOf("win_title_bar", "win_chat_workspace")))
        ),
        AppTemplate(
            "tpl_win_calendar", R.string.tpl_win_calendar, R.string.tpl_win_calendar_d, TemplateCategory.ADMIN,
            listOf(TemplateScreen(R.string.ts_win_calendar, listOf("win_title_bar", "win_menu_bar", "win_cal_workspace")))
        ),
        AppTemplate(
            "tpl_win_invoice", R.string.tpl_win_invoice, R.string.tpl_win_invoice_d, TemplateCategory.ADMIN,
            listOf(TemplateScreen(R.string.ts_win_invoice, listOf("win_title_bar", "win_menu_bar", "win_invoice_workspace")))
        ),
        AppTemplate(
            "tpl_win_kanban", R.string.tpl_win_kanban, R.string.tpl_win_kanban_d, TemplateCategory.ADMIN,
            listOf(TemplateScreen(R.string.ts_win_kanban, listOf("win_title_bar", "win_menu_bar", "win_kanban_workspace")))
        ),
        // تطبيق إداري من ثلاث شاشات: زر الدخول ينقل إلى لوحة التحكم، و«جديد» فيها ينقل إلى الإعدادات، و«جديد» هناك يعيد للوحة.
        AppTemplate(
            "tpl_win_admin_app", R.string.tpl_win_admin_app, R.string.tpl_win_admin_app_d, TemplateCategory.ADMIN,
            listOf(
                TemplateScreen(R.string.ts_win_login, listOf("win_title_bar", "win_login", "win_contact_card"), listOf(TemplateLink(1, 1, childIndex = 5))),
                TemplateScreen(R.string.ts_win_dashboard, listOf("win_title_bar", "win_toolbar", "win_dashboard"), listOf(TemplateLink(1, 2, childIndex = 0))),
                TemplateScreen(R.string.ts_win_settings, listOf("win_title_bar", "win_toolbar", "win_tabs", "win_settings"), listOf(TemplateLink(1, 1, childIndex = 0)))
            )
        )
    )

    /** يبني شاشات القالب بنافذة Windows (1280×720). */
    fun build(template: AppTemplate, existing: List<UiScreen>, text: (Int) -> String): List<UiScreen> =
        Templates.build(template, existing, text).map { it.copy(width = Platforms.WINDOWS_WIDTH, height = Platforms.WINDOWS_HEIGHT) }
}
