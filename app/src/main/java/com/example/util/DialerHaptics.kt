package com.example.util

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View

object DialerHaptics {
  /**
   * Subtle crisp tactile tap for iOS-style keypad digit presses and backspace.
   */
  fun performKeyTap(view: View, enabled: Boolean) {
    if (!enabled) return
    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
  }

  /**
   * Light confirmation pulse when pinning a contact to Favorites / Speed Dial
   * or initiating a one-tap call.
   */
  fun performPinConfirm(view: View, enabled: Boolean) {
    if (!enabled) return
    val constant =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        HapticFeedbackConstants.CONFIRM
      } else {
        HapticFeedbackConstants.CONTEXT_CLICK
      }
    view.performHapticFeedback(constant)
  }

  /**
   * Subtle tick for Speed Dial reordering or unpinning a contact.
   */
  fun performLightTick(view: View, enabled: Boolean) {
    if (!enabled) return
    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
  }

  /**
   * Distinct pulse for long-press actions (0 -> +, clear all digits).
   */
  fun performLongPress(view: View, enabled: Boolean) {
    if (!enabled) return
    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
  }
}
