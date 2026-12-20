package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core RetroBeat Brand Colors
val OledBlack = Color(0xFF050505)
val CharcoalBlack = Color(0xFF111111)
val DarkGraphite = Color(0xFF191919)
val ElevatedGraphite = Color(0xFF232328)
val ElectricPurple = Color(0xFFA855F7)
val NeonViolet = Color(0xFF7C3AED)
val SoftLavender = Color(0xFFD8B4FE)
val CyberMagenta = Color(0xFFEC4899)
val MutedGrey = Color(0xFF9CA3AF)
val SubtleBorder = Color(0xFF27272A)

enum class AppThemeStyle(
    val displayName: String,
    val subtitle: String,
    val background: Color,
    val secondaryBackground: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val highlight: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val chassisTop: Color,
    val chassisBottom: Color,
    val chassisRim: Color,
    val screenBg: Color,
    val isLight: Boolean = false
) {
    PURPLE_NEON(
        displayName = "Purple Neon",
        subtitle = "Signature OLED violet",
        background = Color(0xFF050505),
        secondaryBackground = Color(0xFF100E14),
        surface = Color(0xFF18151F),
        surfaceElevated = Color(0xFF221E2D),
        primaryAccent = Color(0xFFA855F7),
        secondaryAccent = Color(0xFF7C3AED),
        highlight = Color(0xFFEC4899),
        textPrimary = Color(0xFFF8F7FC),
        textSecondary = Color(0xFF9A95A8),
        chassisTop = Color(0xFF24212B),
        chassisBottom = Color(0xFF0D0C10),
        chassisRim = Color(0xFF3E384B),
        screenBg = Color(0xFF09070D)
    ),
    CLASSIC_BLACK(
        displayName = "Classic Black",
        subtitle = "Stealth matte aluminum",
        background = Color(0xFF0A0A0B),
        secondaryBackground = Color(0xFF121214),
        surface = Color(0xFF1B1B1E),
        surfaceElevated = Color(0xFF26262A),
        primaryAccent = Color(0xFFE4E4E7),
        secondaryAccent = Color(0xFFA1A1AA),
        highlight = Color(0xFFA855F7),
        textPrimary = Color(0xFFFAFAFA),
        textSecondary = Color(0xFF9A9AA2),
        chassisTop = Color(0xFF35353A),
        chassisBottom = Color(0xFF141416),
        chassisRim = Color(0xFF52525B),
        screenBg = Color(0xFF070708)
    ),
    CYBERPUNK(
        displayName = "Cyberpunk",
        subtitle = "High-voltage magenta",
        background = Color(0xFF06040D),
        secondaryBackground = Color(0xFF10081B),
        surface = Color(0xFF190E29),
        surfaceElevated = Color(0xFF26153C),
        primaryAccent = Color(0xFFF43F5E),
        secondaryAccent = Color(0xFFA855F7),
        highlight = Color(0xFF22D3EE),
        textPrimary = Color(0xFFFDF2F8),
        textSecondary = Color(0xFFB39CC7),
        chassisTop = Color(0xFF281938),
        chassisBottom = Color(0xFF0B0614),
        chassisRim = Color(0xFF5B2C6F),
        screenBg = Color(0xFF080410)
    ),
    RETRO_SILVER(
        displayName = "Retro Silver",
        subtitle = "2005 anodized shell",
        background = Color(0xFF141518),
        secondaryBackground = Color(0xFF1E2025),
        surface = Color(0xFF282B32),
        surfaceElevated = Color(0xFF333741),
        primaryAccent = Color(0xFFC084FC),
        secondaryAccent = Color(0xFF818CF8),
        highlight = Color(0xFFE2E8F0),
        textPrimary = Color(0xFFF1F5F9),
        textSecondary = Color(0xFF94A3B8),
        chassisTop = Color(0xFFD4D7DC),
        chassisBottom = Color(0xFF8D929C),
        chassisRim = Color(0xFFE5E7EB),
        screenBg = Color(0xFF0B0E14)
    ),
    PIXEL_ARCADE(
        displayName = "Pixel Arcade",
        subtitle = "CRT indigo phosphor",
        background = Color(0xFF070713),
        secondaryBackground = Color(0xFF0E0E24),
        surface = Color(0xFF161636),
        surfaceElevated = Color(0xFF21214F),
        primaryAccent = Color(0xFF8B5CF6),
        secondaryAccent = Color(0xFF06B6D4),
        highlight = Color(0xFFFACC15),
        textPrimary = Color(0xFFEEF2FF),
        textSecondary = Color(0xFF9098C2),
        chassisTop = Color(0xFF25244A),
        chassisBottom = Color(0xFF0D0D20),
        chassisRim = Color(0xFF474587),
        screenBg = Color(0xFF050512)
    ),
    MIDNIGHT_OLED(
        displayName = "Midnight OLED",
        subtitle = "True zero-pixel dark",
        background = Color(0xFF000000),
        secondaryBackground = Color(0xFF08080A),
        surface = Color(0xFF111115),
        surfaceElevated = Color(0xFF1A1A20),
        primaryAccent = Color(0xFF9333EA),
        secondaryAccent = Color(0xFF6D28D9),
        highlight = Color(0xFFD8B4FE),
        textPrimary = Color(0xFFF5F3FF),
        textSecondary = Color(0xFF7E7A8D),
        chassisTop = Color(0xFF141418),
        chassisBottom = Color(0xFF020203),
        chassisRim = Color(0xFF2D2B36),
        screenBg = Color(0xFF000000)
    )
}

enum class AccentPreset(val displayName: String, val color: Color) {
    ELECTRIC_PURPLE("Purple", Color(0xFFA855F7)),
    NEON_VIOLET("Violet", Color(0xFF7C3AED)),
    MAGENTA("Magenta", Color(0xFFEC4899)),
    LAVENDER("Lavender", Color(0xFFC084FC)),
    CYBER_CYAN("Cyan", Color(0xFF22D3EE)),
    AMBER_CRT("Amber", Color(0xFFF59E0B)),
    MINT_WAVE("Mint", Color(0xFF34D399)),
    SILVER_CHROME("Chrome", Color(0xFFE4E4E7))
}

enum class WheelSkin(val displayName: String, val subtitle: String) {
    CLASSIC_IPOD("Classic", "Iconic matte dark"),
    BLACK_CHROME("Black Chrome", "Mirror brushed rim"),
    PURPLE_NEON("Purple Neon", "Electric glow ring"),
    RETRO_PIXEL("Retro Pixel", "Stepped arcade ticks"),
    CYBER_DECK("Cyber", "Segmented HUD ring"),
    MINIMAL_SILVER("Minimal Silver", "Anodized brushed alloy")
}

enum class PlayerSkin(val displayName: String) {
    RETRO_CHASSIS("iPod Chassis"),
    OBSIDIAN_GLASS("Obsidian Deck"),
    PIXEL_HANDHELD("Pixel Console")
}

enum class FontStylePreset(val displayName: String) {
    MODERN_TECH("Space + Inter"),
    PIXEL_RETRO("Silkscreen Pixel"),
    MONO_STUDIO("JetBrains Mono")
}
