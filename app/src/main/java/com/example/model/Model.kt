package com.example.model

enum class ThemeMode {
  DARK_SHELF,
  WARM_CREAM,
}

enum class ViewLayoutMode {
  GRID,
  COMPACT_LIST,
}

enum class WatchedFilter {
  ALL,
  UNWATCHED,
  WATCHED,
}

enum class LockAuthType(val pinLength: Int?) {
  PIN_4(4),
  PIN_6(6),
  PASSWORD(null),
}

data class SecurityConfig(
  val isEnabled: Boolean = false,
  val authType: LockAuthType = LockAuthType.PIN_4,
  val lockOnResume: Boolean = true,
  val confirmationStep: Boolean = false,
  val wallpaperBlur: Int = 5,
  val hapticFeedbackEnabled: Boolean = true,
  val hasCredential: Boolean = false,
  val customWallpaperPath: String? = null,
)
