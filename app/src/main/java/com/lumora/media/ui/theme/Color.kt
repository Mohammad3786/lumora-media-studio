package com.lumora.media.ui.theme

import androidx.compose.ui.graphics.Color

// X-Inspired Pure OLED Monochrome Luxury Palette (Default)
val ObsidianVoid = Color(0xFF000000)       // True OLED pitch black
val ObsidianSurface = Color(0xFF000000)    // Seamless black chrome
val ObsidianCard = Color(0xFF16181C)       // X elevated card / sheet surface
val ObsidianElevated = Color(0xFF1E2125)   // Subtle pill / control fill
val ObsidianInput = Color(0xFF202327)      // X search bar fill
val ObsidianOutline = Color(0xFF2F3336)    // Iconic X 1px hairline divider
val ObsidianOutlineSubtle = Color(0xFF202327)

// Signature Accents (used sparingly for precision focus)
val XBlue = Color(0xFF1D9BF0)              // Primary active / verified / links
val XWhite = Color(0xFFE7E9EA)             // High-contrast crisp primary text
val XMuted = Color(0xFF71767B)             // Cool zinc secondary metadata
val XHeart = Color(0xFFF91880)             // Favorites / PDF coral highlight
val XGreen = Color(0xFF00BA7C)             // Granted / saved / online
val XGold = Color(0xFFFFD400)              // Premium / amber highlight

// Backward-compatible semantic aliases pointing to the refined palette
val LumoraViolet = XBlue
val LumoraVioletSoft = Color(0xFF6BBBF5)
val LumoraCyan = XWhite
val LumoraAmber = XGold
val LumoraCoral = XHeart
val LumoraEmerald = XGreen

// Text Tokens (Dark)
val TextPrimaryDark = XWhite
val TextSecondaryDark = XMuted
val TextMutedDark = Color(0xFF53585D)

// Daylight Light Palette (X Light Mode)
val DaylightBg = Color(0xFFFFFFFF)
val DaylightSurface = Color(0xFFFFFFFF)
val DaylightElevated = Color(0xFFEFF3F4)
val DaylightOutline = Color(0xFFEFF3F4)
val TextPrimaryLight = Color(0xFF0F1419)
val TextSecondaryLight = Color(0xFF536471)
