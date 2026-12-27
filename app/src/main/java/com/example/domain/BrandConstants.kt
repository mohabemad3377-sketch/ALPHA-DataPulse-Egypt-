package com.example.domain

object BrandConstants {
    const val PLATFORM_NAME = "ALPHA DATAPULSE EGYPT HOSTING"
    const val PLATFORM_SHORT = "ALPHA DATAPULSE"
    const val HOSTING_APP_NAME_AR = "استضافة دوبامين"
    const val HOSTING_APP_NAME_EN = "Dopamine Hosting"
    const val BRAND_EDITION_2030 = "VISION 2030 • ADP 7.7"
    const val BRAND_SIGNATURE = "AboYoussefJokerEgypt 7.7"
    const val OFFICIAL_DOMAIN = "alphadatapulse.eg"
    const val OFFICIAL_PORTAL_URL = "https://alphadatapulse.eg/"

    fun footerNotice(lang: AppLanguage): String = when (lang) {
        AppLanguage.AR -> "© 2026-2030 $PLATFORM_NAME × $HOSTING_APP_NAME_AR • التوثيق وحقوق النشر: $BRAND_SIGNATURE"
        AppLanguage.EN -> "© 2026-2030 $PLATFORM_NAME × $HOSTING_APP_NAME_EN • Documentation & Copyright: $BRAND_SIGNATURE"
    }
}
