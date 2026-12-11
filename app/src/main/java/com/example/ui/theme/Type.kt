package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val PtSansFontFamily: FontFamily by lazy {
    FontFamily(
        Font(R.font.pt_sans_regular, FontWeight.Normal),
        Font(R.font.pt_sans_regular, FontWeight.Medium),
        Font(R.font.pt_sans_bold, FontWeight.SemiBold),
        Font(R.font.pt_sans_bold, FontWeight.Bold)
    )
}

val PtSerifFontFamily: FontFamily by lazy {
    FontFamily(
        Font(R.font.pt_serif_regular, FontWeight.Normal),
        Font(R.font.pt_serif_regular, FontWeight.Medium),
        Font(R.font.pt_serif_bold, FontWeight.SemiBold),
        Font(R.font.pt_serif_bold, FontWeight.Bold)
    )
}

val UbuntuFontFamily: FontFamily by lazy {
    FontFamily(
        Font(R.font.ubuntu_regular, FontWeight.Normal),
        Font(R.font.ubuntu_regular, FontWeight.Medium),
        Font(R.font.ubuntu_bold, FontWeight.SemiBold),
        Font(R.font.ubuntu_bold, FontWeight.Bold)
    )
}

val DejaVuSansFontFamily: FontFamily by lazy {
    FontFamily(
        Font(R.font.dejavu_sans_regular, FontWeight.Normal),
        Font(R.font.dejavu_sans_regular, FontWeight.Medium),
        Font(R.font.dejavu_sans_bold, FontWeight.SemiBold),
        Font(R.font.dejavu_sans_bold, FontWeight.Bold)
    )
}

val MonoFontFamily: FontFamily by lazy {
    FontFamily(
        Font(R.font.dejavu_sans_mono_regular, FontWeight.Normal),
        Font(R.font.dejavu_sans_mono_regular, FontWeight.Medium),
        Font(R.font.dejavu_sans_mono_bold, FontWeight.SemiBold),
        Font(R.font.dejavu_sans_mono_bold, FontWeight.Bold)
    )
}

enum class AppFontFamily(
    val id: String,
    val titleRu: String,
    val subtitleRu: String,
    val previewSample: String
) {
    PT_SANS(
        id = "pt_sans",
        titleRu = "PT Sans",
        subtitleRu = "Чёткий гротеск · единый стиль для LT и RU",
        previewSample = "ĄČĘĖĮŠŲŪŽ · ąčęėįšųūž · Valstybė"
    ),
    PT_SERIF(
        id = "pt_serif",
        titleRu = "PT Serif",
        subtitleRu = "Книжный шрифт с засечками для чтения статей",
        previewSample = "ĄČĘĖĮŠŲŪŽ · ąčęėįšųūž · Konstitucija"
    ),
    UBUNTU(
        id = "ubuntu",
        titleRu = "Ubuntu",
        subtitleRu = "Мягкий округлый шрифт для карточек и тестов",
        previewSample = "ĄČĘĖĮŠŲŪŽ · ąčęėįšųūž · Suverenitetas"
    ),
    DEJAVU_SANS(
        id = "dejavu_sans",
        titleRu = "DejaVu Sans",
        subtitleRu = "Широкие знаки и контрастная диакритика",
        previewSample = "ĄČĘĖĮŠŲŪŽ · ąčęėįšųūž · Nepriklausomybė"
    );

    fun toFontFamily(): FontFamily = when (this) {
        PT_SANS -> PtSansFontFamily
        PT_SERIF -> PtSerifFontFamily
        UBUNTU -> UbuntuFontFamily
        DEJAVU_SANS -> DejaVuSansFontFamily
    }

    companion object {
        fun resolve(id: String?): AppFontFamily =
            entries.firstOrNull { it.id == id } ?: PT_SANS
    }
}

fun typographyFor(selectedFont: AppFontFamily): Typography {
    val bodyFamily = selectedFont.toFontFamily()
    return Typography(
        displaySmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            lineHeight = 38.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
            lineHeight = 32.sp
        ),
        headlineSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            lineHeight = 28.sp
        ),
        titleLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            lineHeight = 26.sp
        ),
        titleMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 22.sp
        ),
        titleSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 23.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 20.sp
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 17.sp
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp
        ),
        labelMedium = TextStyle(
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp
        ),
        labelSmall = TextStyle(
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 11.sp,
            lineHeight = 14.sp
        )
    )
}
