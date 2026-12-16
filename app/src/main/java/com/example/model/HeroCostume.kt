package com.example.model

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.example.R

enum class HeroCostume(
    val id: String,
    @param:StringRes val shortNameResId: Int,
    @param:StringRes val fullNameResId: Int,
    val badgeColor: Color,
    val secondaryBadgeColor: Color
) {
    ORIGINAL(
        id = "original",
        shortNameResId = R.string.costume_original_short,
        fullNameResId = R.string.costume_original,
        badgeColor = Color(0xFF0284C7),
        secondaryBadgeColor = Color(0xFF38BDF8)
    ),
    LABUBU(
        id = "labubu",
        shortNameResId = R.string.costume_labubu_short,
        fullNameResId = R.string.costume_labubu,
        badgeColor = Color(0xFF10B981),
        secondaryBadgeColor = Color(0xFFF472B6)
    ),
    SPIDER(
        id = "spider",
        shortNameResId = R.string.costume_spider_short,
        fullNameResId = R.string.costume_spider,
        badgeColor = Color(0xFFDC2626),
        secondaryBadgeColor = Color(0xFF1D4ED8)
    ),
    IRON_ARMOR(
        id = "iron_armor",
        shortNameResId = R.string.costume_iron_short,
        fullNameResId = R.string.costume_iron,
        badgeColor = Color(0xFFD97706),
        secondaryBadgeColor = Color(0xFFB91C1C)
    );

    companion object {
        fun fromId(id: String?): HeroCostume =
            entries.firstOrNull { it.id == id } ?: ORIGINAL
    }
}
