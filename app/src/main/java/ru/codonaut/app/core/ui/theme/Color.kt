package ru.codonaut.app.core.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

data class CodonautPalette(
    val espressoBlack: Color,
    val cardText: Color,
    val warmStone: Color,
    val warmMist: Color,
    val softCream: Color,
    val cardSurface: Color,
    val fieldSurface: Color,
    val darkCocoa: Color,
    val deepTeal: Color,
    val onTeal: Color,
    val onTealSecondary: Color,
    val guestButton: Color,
    val onGuestButton: Color,
    val purpleAccent: Color,
    val amber: Color,
    val onAmber: Color,
    val mochaGray: Color,
    val outline: Color,
    val success: Color,
    val error: Color
)

val LightCodonautPalette = CodonautPalette(
    espressoBlack = Color(0xFF160F0C),
    cardText = Color(0xFF302721),
    warmStone = Color(0xFFC0BAB3),
    warmMist = Color(0xFFE7E1DA),
    softCream = Color(0xFFF5F1EC),
    cardSurface = Color(0xFFF5F1EC),
    fieldSurface = Color(0xFFC4BFBA),
    darkCocoa = Color(0xFF302721),
    deepTeal = Color(0xFF396A65),
    onTeal = Color(0xFFF5F1EC),
    onTealSecondary = Color(0xFFC0BAB3),
    guestButton = Color(0xFF7D9C98),
    onGuestButton = Color(0xFFF5F1EC),
    purpleAccent = Color(0xFF6658F5),
    amber = Color(0xFFD5A56D),
    onAmber = Color(0xFF160F0C),
    mochaGray = Color(0xFF5C514B),
    outline = Color(0xFF857A71),
    success = Color(0xFF2F6C52),
    error = Color(0xFFA43D3D)
)

val DarkCodonautPalette = CodonautPalette(
    espressoBlack = Color(0xFFF2EEE8),
    cardText = Color(0xFFF2EEE8),
    warmStone = Color(0xFFA0B1BA),
    warmMist = Color(0xFF111C27),
    softCream = Color(0xFFF1ECE5),
    cardSurface = Color(0xFF202F3B),
    fieldSurface = Color(0xFF263946),
    darkCocoa = Color(0xFF293D49),
    deepTeal = Color(0xFF56C5B4),
    onTeal = Color(0xFF10272D),
    onTealSecondary = Color(0xFF10272D),
    guestButton = Color(0xFF386F68),
    onGuestButton = Color(0xFFF1ECE5),
    purpleAccent = Color(0xFFA99EFF),
    amber = Color(0xFFE5AD68),
    onAmber = Color(0xFF21170D),
    mochaGray = Color(0xFFB7C2C8),
    outline = Color(0xFF788A95),
    success = Color(0xFF72D19A),
    error = Color(0xFFFF858A)
)

val LocalCodonautPalette = compositionLocalOf { LightCodonautPalette }

/** Compatibility names keep existing screens on the centralized active palette. */
object CodonautColors {
    val EspressoBlack: Color @Composable get() = LocalCodonautPalette.current.espressoBlack
    val CardText: Color @Composable get() = LocalCodonautPalette.current.cardText
    val WarmStone: Color @Composable get() = LocalCodonautPalette.current.warmStone
    val WarmMist: Color @Composable get() = LocalCodonautPalette.current.warmMist
    val SoftCream: Color @Composable get() = LocalCodonautPalette.current.softCream
    val CardSurface: Color @Composable get() = LocalCodonautPalette.current.cardSurface
    val FieldSurface: Color @Composable get() = LocalCodonautPalette.current.fieldSurface
    val DarkCocoa: Color @Composable get() = LocalCodonautPalette.current.darkCocoa
    val DeepTeal: Color @Composable get() = LocalCodonautPalette.current.deepTeal
    val OnTeal: Color @Composable get() = LocalCodonautPalette.current.onTeal
    val OnTealSecondary: Color @Composable get() = LocalCodonautPalette.current.onTealSecondary
    val GuestButton: Color @Composable get() = LocalCodonautPalette.current.guestButton
    val OnGuestButton: Color @Composable get() = LocalCodonautPalette.current.onGuestButton
    val PurpleAccent: Color @Composable get() = LocalCodonautPalette.current.purpleAccent
    val Amber: Color @Composable get() = LocalCodonautPalette.current.amber
    val OnAmber: Color @Composable get() = LocalCodonautPalette.current.onAmber
    val MochaGray: Color @Composable get() = LocalCodonautPalette.current.mochaGray
    val Outline: Color @Composable get() = LocalCodonautPalette.current.outline
    val Success: Color @Composable get() = LocalCodonautPalette.current.success
    val Error: Color @Composable get() = LocalCodonautPalette.current.error
}
