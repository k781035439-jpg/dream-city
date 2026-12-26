package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Modern Luxury Restaurant Ordering Palette
// Approved User Direction: Pure Crisp White + Deep Emerald Green + Vibrant Orange

// Primary Brand Tokens (Emerald Green + Vibrant Orange)
val BrandEmerald = Color(0xFF065F46)       // Deep luxury emerald green (primary CTAs, prices, active nav)
val BrandEmeraldLight = Color(0xFF10B981)  // Fresh emerald for live open indicator
val BrandEmeraldSoft = Color(0xFFECFDF5)   // Soft mint tint for emerald pills/containers
val BrandOrange = Color(0xFFF97316)        // Vibrant appetizing orange (+ add button, badges, promos)
val BrandOrangeDark = Color(0xFFC2410C)    // High-contrast orange text on soft tint
val BrandOrangeSoft = Color(0xFFFFF7ED)    // Warm soft peach tint for orange highlights

// Day Theme (DEFAULT — Pure Crisp White + Emerald + Orange)
val CreamBackground = Color(0xFFF8F9FA)    // Soft off-white canvas so pure white cards pop
val CreamSurface = Color(0xFFFFFFFF)       // Pure white cards, bottom bar, sheets
val CreamElevated = Color(0xFFF4F6F8)      // Sleek search bar & soft pill fill
val EmeraldPrimary = BrandEmerald
val BurnishedGold = BrandOrange
val EspressoText = Color(0xFF111827)       // Crisp charcoal primary text
val OliveMuted = Color(0xFF6B7280)         // Balanced slate secondary text
val CreamOutline = Color(0xFFECEFF2)       // Ultra-subtle hairline border

// Status Semantic Tokens
val StatusSuccess = Color(0xFF059669)
val StatusDanger = Color(0xFFEF4444)
val StatusInfo = Color(0xFF2563EB)
val StatusWarning = Color(0xFFF59E0B)

// Night Theme (Optional Dark Mode — Slate Charcoal + Emerald + Orange)
val ObsidianInk = Color(0xFF0F1412)
val CharcoalSurface = Color(0xFF171F1C)
val CharcoalElevated = Color(0xFF212B27)
val RoyalAmber = Color(0xFF10B981)
val WarmGold = Color(0xFF6EE7B7)
val DeepBurnishedGold = Color(0xFF047857)
val ChampagneWhite = Color(0xFFF3F6F4)
val SandMist = Color(0xFF9CA3AF)
val AmberOutline = Color(0x1EFFFFFF)

// Party Theme (Optional Warm Festive Mode — Crisp Warm White + Orange Primary + Emerald)
val BurgundyInk = Color(0xFFFFFBF7)
val BurgundySurface = Color(0xFFFFFFFF)
val BurgundyElevated = Color(0xFFFFF3E6)
val PartyGold = BrandOrange
val PartyGoldSoft = Color(0xFFFFEDD5)
val PartyWine = BrandEmerald
val PartyCream = Color(0xFF1F2937)
val PartyMist = Color(0xFF6B7280)
val PartyOutline = Color(0xFFFED7AA)
