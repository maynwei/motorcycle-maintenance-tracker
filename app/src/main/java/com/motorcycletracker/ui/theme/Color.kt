package com.motorcycletracker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

val BrandPrimary = Color(0xFF2E2A26)
val OnBrandPrimary = Color(0xFFFFFFFF)
val BrandPrimaryContainer = Color(0xFFE9E5DD)
val OnBrandPrimaryContainer = BrandPrimary

val BrandAccent = Color(0xFFD9622B)
val OnBrandAccent = Color(0xFF171411)
val BrandAccentText = Color(0xFF963D1B)
val BrandAccentContainer = Color(0xFFFBE1D5)
val OnBrandAccentContainer = BrandAccentText

val AppBackground = Color(0xFFF4F2EC)
val AppSurface = Color(0xFFFFFFFF)
val AppSurfaceVariant = Color(0xFFEEECE4)
val AppOnSurface = BrandPrimary
val AppOnSurfaceVariant = Color(0xFF5B574F)
val AppOutline = Color(0xFF777268)
val AppOutlineDark = Color(0xFF969188)

val StatusOkContainer = Color(0xFFE6F4EA)
val StatusOkContent = Color(0xFF176B36)
val StatusDueContainer = Color(0xFFFFF2CF)
val StatusDueContent = Color(0xFF805600)
val StatusAttentionContainer = Color(0xFFFFE6D8)
val StatusAttentionContent = Color(0xFF963D1B)
val StatusOverdueContainer = Color(0xFFFDE9E7)
val StatusOverdueContent = Color(0xFFA3211A)
val StatusUnknownContainer = Color(0xFFEEF0F2)
val StatusUnknownContent = Color(0xFF58616A)

private val StatusOkDarkContainer = Color(0xFF173D27)
private val StatusOkDarkContent = Color(0xFFA6E5B8)
private val StatusDueDarkContainer = Color(0xFF493A16)
private val StatusDueDarkContent = Color(0xFFFFDB7D)
private val StatusAttentionDarkContainer = Color(0xFF4D281A)
private val StatusAttentionDarkContent = Color(0xFFFFC1A0)
private val StatusOverdueDarkContainer = Color(0xFF4B1D1D)
private val StatusOverdueDarkContent = Color(0xFFFFB4AB)
private val StatusUnknownDarkContainer = Color(0xFF30343A)
private val StatusUnknownDarkContent = Color(0xFFCED5DD)

@Composable
private fun isDarkPalette(): Boolean =
    MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
fun statusOkColors(): Pair<Color, Color> =
    if (isDarkPalette()) StatusOkDarkContainer to StatusOkDarkContent
    else StatusOkContainer to StatusOkContent

@Composable
fun statusDueColors(): Pair<Color, Color> =
    if (isDarkPalette()) StatusDueDarkContainer to StatusDueDarkContent
    else StatusDueContainer to StatusDueContent

@Composable
fun statusAttentionColors(): Pair<Color, Color> =
    if (isDarkPalette()) StatusAttentionDarkContainer to StatusAttentionDarkContent
    else StatusAttentionContainer to StatusAttentionContent

@Composable
fun statusOverdueColors(): Pair<Color, Color> =
    if (isDarkPalette()) StatusOverdueDarkContainer to StatusOverdueDarkContent
    else StatusOverdueContainer to StatusOverdueContent

@Composable
fun statusUnknownColors(): Pair<Color, Color> =
    if (isDarkPalette()) StatusUnknownDarkContainer to StatusUnknownDarkContent
    else StatusUnknownContainer to StatusUnknownContent
