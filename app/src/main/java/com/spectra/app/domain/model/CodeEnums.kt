package com.spectra.app.domain.model

enum class CodeFormat(val displayName: String, val is2D: Boolean) {
    QR_CODE("QR Code", true),
    EAN_13("EAN-13", false),
    EAN_8("EAN-8", false),
    UPC_A("UPC-A", false),
    CODE_128("Code 128", false),
    PDF_417("PDF417", true),
    DATA_MATRIX("Data Matrix", true),
    AZTEC("Aztec", true),
}

enum class CodeCategory(val isHeroBento: Boolean) {
    URL(true),
    WIFI(true),
    VCARD(false),
    PHONE(false),
    EMAIL_SMS(false),
    LOCATION(false),
    EVENT(false),
    TEXT(false),
}

enum class CodeSource { SCANNED, GENERATED }

enum class HistoryFilter { ALL, FAVORITES, SCANNED, GENERATED }

enum class ThemePreference { DARK, LIGHT, SYSTEM }

enum class AuroraAccent { EMERALD, OCEAN, AMETHYST }
