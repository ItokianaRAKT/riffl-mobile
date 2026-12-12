package com.aucta.riffl.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.aucta.riffl.R

val DisplaySerif = FontFamily(
    Font(R.font.dm_serif_display, FontWeight.Normal),
    Font(R.font.dm_serif_display_italic, FontWeight.Normal, FontStyle.Italic),
)

val Mono = FontFamily(Font(R.font.ibm_plex_mono, FontWeight.Normal))

/** Small uppercase mono caption ("SESSION DE TRI", "MORCEAU EN COURS"). */
val MonoLabel = TextStyle(fontFamily = Mono, fontSize = 12.sp, letterSpacing = 1.5.sp)

val Typography = Typography(
    displayMedium = TextStyle(
        fontFamily = DisplaySerif,
        fontSize = 52.sp,
        lineHeight = 56.sp,
        letterSpacing = (-1).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = DisplaySerif,
        fontSize = 32.sp,
        lineHeight = 38.sp,
    ),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 14.sp, letterSpacing = 1.sp),
)
