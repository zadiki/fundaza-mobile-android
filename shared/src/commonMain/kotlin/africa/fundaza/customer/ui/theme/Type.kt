package africa.fundaza.customer.ui.theme

import africa.fundaza.customer.resources.Res
import africa.fundaza.customer.resources.bricolage_600
import africa.fundaza.customer.resources.bricolage_700
import africa.fundaza.customer.resources.bricolage_800
import africa.fundaza.customer.resources.dmmono_400
import africa.fundaza.customer.resources.dmmono_500
import africa.fundaza.customer.resources.manrope_400
import africa.fundaza.customer.resources.manrope_500
import africa.fundaza.customer.resources.manrope_600
import africa.fundaza.customer.resources.manrope_700
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.Font
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

val Bricolage: FontFamily
    @Composable get() = FontFamily(
    Font(Res.font.bricolage_600, FontWeight.SemiBold),
    Font(Res.font.bricolage_700, FontWeight.Bold),
    Font(Res.font.bricolage_800, FontWeight.ExtraBold),
)

val Manrope: FontFamily
    @Composable get() = FontFamily(
    Font(Res.font.manrope_400, FontWeight.Normal),
    Font(Res.font.manrope_500, FontWeight.Medium),
    Font(Res.font.manrope_600, FontWeight.SemiBold),
    Font(Res.font.manrope_700, FontWeight.Bold),
)

/** References, rates and codes — the same mono the back office uses. */
val DmMono: FontFamily
    @Composable get() = FontFamily(
    Font(Res.font.dmmono_400, FontWeight.Normal),
    Font(Res.font.dmmono_500, FontWeight.Medium),
)

internal val FundazaTypography: Typography
    @Composable get() = Typography(
    displayLarge = TextStyle(fontFamily = Bricolage, fontWeight = FontWeight.ExtraBold, fontSize = 48.sp, lineHeight = 52.sp, letterSpacing = (-0.03).em),
    displayMedium = TextStyle(fontFamily = Bricolage, fontWeight = FontWeight.ExtraBold, fontSize = 38.sp, lineHeight = 42.sp, letterSpacing = (-0.03).em),
    displaySmall = TextStyle(fontFamily = Bricolage, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 34.sp, letterSpacing = (-0.02).em),
    headlineLarge = TextStyle(fontFamily = Bricolage, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 32.sp, letterSpacing = (-0.02).em),
    headlineMedium = TextStyle(fontFamily = Bricolage, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 28.sp, letterSpacing = (-0.01).em),
    headlineSmall = TextStyle(fontFamily = Bricolage, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleLarge = TextStyle(fontFamily = Bricolage, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.01.em),
    labelMedium = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.02.em),
    labelSmall = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.08.em),
)

/** Small uppercase label above a figure: "YOU SEND", "THEY RECEIVE". */
val EyebrowStyle: TextStyle
    @Composable get() = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.12.em)

val MonoStyle: TextStyle
    @Composable get() = TextStyle(fontFamily = DmMono, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp)
