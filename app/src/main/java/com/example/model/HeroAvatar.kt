package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.SalihaPink
import com.example.ui.theme.SalihaPinkSoft
import com.example.ui.theme.SalihaPurple
import com.example.ui.theme.YusufNavy
import com.example.ui.theme.YusufOrange
import com.example.ui.theme.YusufOrangeSoft

enum class HeroAvatar(
    val id: String,
    @param:StringRes val nameResId: Int,
    @param:StringRes val titleResId: Int,
    @param:StringRes val descResId: Int,
    @param:DrawableRes val faceDrawableResId: Int,
    @param:DrawableRes val cardDrawableResId: Int,
    @param:StringRes val contentDescResId: Int,
    val primaryColor: Color,
    val secondaryColor: Color,
    val softBgColor: Color,
    // 3D OpenGL RGB outfit colors (0f..1f)
    val shirtRgb: Triple<Float, Float, Float>,
    val overallsRgb: Triple<Float, Float, Float>,
    val hairOrCapRgb: Triple<Float, Float, Float>,
    val shoeRgb: Triple<Float, Float, Float>
) {
    YUSUF(
        id = "yusuf",
        nameResId = R.string.hero_yusuf,
        titleResId = R.string.hero_yusuf_title,
        descResId = R.string.hero_yusuf_desc,
        faceDrawableResId = R.drawable.avatar_yusuf,
        cardDrawableResId = R.drawable.card_yusuf,
        contentDescResId = R.string.cd_yusuf_avatar,
        primaryColor = YusufOrange,
        secondaryColor = YusufNavy,
        softBgColor = YusufOrangeSoft,
        shirtRgb = Triple(1.0f, 0.45f, 0.05f),     // Bright orange jacket
        overallsRgb = Triple(0.11f, 0.16f, 0.48f), // Navy blue overalls/collar
        hairOrCapRgb = Triple(0.92f, 0.16f, 0.14f),// Mario-style red-orange cap
        shoeRgb = Triple(0.36f, 0.22f, 0.12f)
    ),
    SALIHA(
        id = "saliha",
        nameResId = R.string.hero_saliha,
        titleResId = R.string.hero_saliha_title,
        descResId = R.string.hero_saliha_desc,
        faceDrawableResId = R.drawable.avatar_saliha,
        cardDrawableResId = R.drawable.card_saliha,
        contentDescResId = R.string.cd_saliha_avatar,
        primaryColor = SalihaPink,
        secondaryColor = SalihaPurple,
        softBgColor = SalihaPinkSoft,
        shirtRgb = Triple(0.95f, 0.28f, 0.52f),    // Coral pink top
        overallsRgb = Triple(0.58f, 0.24f, 0.76f), // Lavender/purple skirt/overalls
        hairOrCapRgb = Triple(0.38f, 0.27f, 0.19f),// Warm chestnut brown twin buns
        shoeRgb = Triple(0.96f, 0.72f, 0.18f)
    );

    companion object {
        fun fromId(id: String?): HeroAvatar =
            entries.firstOrNull { it.id == id } ?: YUSUF
    }
}
