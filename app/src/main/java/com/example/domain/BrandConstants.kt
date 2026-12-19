package com.example.domain

object BrandConstants {
    const val PLATFORM_NAME = "ALPHA DATAPULSE EGYPT HOSTING"
    const val PLATFORM_SHORT = "ALPHA DATAPULSE"
    const val BRAND_SIGNATURE = "AboYoussefJokerEgypt 7.7"
    const val OFFICIAL_DOMAIN = "alphadatapulse.eg"
    const val OFFICIAL_PORTAL_URL = "https://alphadatapulse.eg/"

    fun footerNotice(lang: AppLanguage): String = when (lang) {
        AppLanguage.AR -> "© 2026 $PLATFORM_NAME • التوثيق وحقوق النشر: $BRAND_SIGNATURE"
        AppLanguage.EN -> "© 2026 $PLATFORM_NAME • Documentation & Copyright: $BRAND_SIGNATURE"
    }
}
