package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.telecom.TelecomManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

class DialpadTonePlayer {
  private var toneGenerator: ToneGenerator? = null

  private fun getOrCreateGenerator(): ToneGenerator? {
    if (toneGenerator == null) {
      toneGenerator =
        runCatching { ToneGenerator(AudioManager.STREAM_DTMF, 60) }.getOrNull()
    }
    return toneGenerator
  }

  fun playTone(digit: Char) {
    val toneType =
      when (digit) {
        '0' -> ToneGenerator.TONE_DTMF_0
        '1' -> ToneGenerator.TONE_DTMF_1
        '2' -> ToneGenerator.TONE_DTMF_2
        '3' -> ToneGenerator.TONE_DTMF_3
        '4' -> ToneGenerator.TONE_DTMF_4
        '5' -> ToneGenerator.TONE_DTMF_5
        '6' -> ToneGenerator.TONE_DTMF_6
        '7' -> ToneGenerator.TONE_DTMF_7
        '8' -> ToneGenerator.TONE_DTMF_8
        '9' -> ToneGenerator.TONE_DTMF_9
        '*' -> ToneGenerator.TONE_DTMF_S
        '#' -> ToneGenerator.TONE_DTMF_P
        else -> return
      }
    runCatching { getOrCreateGenerator()?.startTone(toneType, 120) }
  }

  fun release() {
    runCatching { toneGenerator?.release() }
    toneGenerator = null
  }
}

sealed interface CallLaunchResult {
  data object PlacedDirectCall : CallLaunchResult

  data object OpenedSystemDialer : CallLaunchResult

  data object NoDialerAvailable : CallLaunchResult
}

object WifiStatusObserver {
  @SuppressLint("MissingPermission")
  fun observeWifiConnected(context: Context): Flow<Boolean> = callbackFlow {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    if (cm == null) {
      trySend(false)
      close()
      return@callbackFlow
    }

    fun checkNow(): Boolean {
      return runCatching {
        val active = cm.activeNetwork
        val activeCaps = active?.let { cm.getNetworkCapabilities(it) }
        if (activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) {
          return true
        }
        @Suppress("DEPRECATION")
        cm.allNetworks.any { network ->
          cm.getNetworkCapabilities(network)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        }
      }.getOrDefault(false)
    }

    trySend(checkNow())

    val callback =
      object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
          trySend(checkNow())
        }

        override fun onLost(network: Network) {
          trySend(checkNow())
        }

        override fun onCapabilitiesChanged(
          network: Network,
          networkCapabilities: NetworkCapabilities,
        ) {
          trySend(checkNow())
        }
      }

    val request =
      NetworkRequest.Builder()
        .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
        .build()

    val registered = runCatching { cm.registerNetworkCallback(request, callback) }.isSuccess
    awaitClose {
      if (registered) {
        runCatching { cm.unregisterNetworkCallback(callback) }
      }
    }
  }.distinctUntilChanged()
}

object SystemPhoneLauncher {
  fun hasCallPhonePermission(context: Context): Boolean {
    return ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) ==
      PackageManager.PERMISSION_GRANTED
  }

  fun hasReadCallLogPermission(context: Context): Boolean {
    return ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) ==
      PackageManager.PERMISSION_GRANTED
  }

  fun isDefaultDialer(context: Context): Boolean {
    val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
    return runCatching { telecom?.defaultDialerPackage == context.packageName }.getOrDefault(false)
  }

  @SuppressLint("MissingPermission")
  fun launchCall(
    context: Context,
    rawNumber: String,
    preferDirectCall: Boolean,
  ): CallLaunchResult {
    val cleanNumber = rawNumber.trim()
    if (cleanNumber.isEmpty()) return CallLaunchResult.NoDialerAvailable
    val uri = Uri.fromParts("tel", cleanNumber, null)

    if (preferDirectCall && hasCallPhonePermission(context)) {
      if (isDefaultDialer(context)) {
        val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
        val placed =
          runCatching {
            telecom?.placeCall(uri, Bundle())
            true
          }.getOrDefault(false)
        if (placed) return CallLaunchResult.PlacedDirectCall
      }

      val callIntent =
        Intent(Intent.ACTION_CALL, uri).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      val started = runCatching { context.startActivity(callIntent) }.isSuccess
      if (started) return CallLaunchResult.PlacedDirectCall
    }

    val dialIntent =
      Intent(Intent.ACTION_DIAL, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    return if (runCatching { context.startActivity(dialIntent) }.isSuccess) {
      CallLaunchResult.OpenedSystemDialer
    } else {
      CallLaunchResult.NoDialerAvailable
    }
  }

  fun openWifiCallingSettings(context: Context): Boolean {
    val candidates = listOf(
      Intent("android.settings.WIFI_CALLING_SETTINGS"),
      Intent(TelecomManager.ACTION_CHANGE_PHONE_ACCOUNTS),
      Intent(Settings.ACTION_WIRELESS_SETTINGS),
      Intent(Settings.ACTION_WIFI_SETTINGS),
    )
    return candidates.any { intent ->
      intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      runCatching { context.startActivity(intent) }.isSuccess
    }
  }

  fun openCallingAccounts(context: Context): Boolean {
    val candidates = listOf(
      Intent(TelecomManager.ACTION_CHANGE_PHONE_ACCOUNTS),
      Intent(Settings.ACTION_WIRELESS_SETTINGS),
    )
    return candidates.any { intent ->
      intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      runCatching { context.startActivity(intent) }.isSuccess
    }
  }

  fun openWifiSettings(context: Context): Boolean {
    val intent =
      Intent(Settings.ACTION_WIFI_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    return runCatching { context.startActivity(intent) }.isSuccess
  }

  fun launchSms(context: Context, rawNumber: String): Boolean {
    val cleanNumber = rawNumber.trim()
    if (cleanNumber.isEmpty()) return false
    val smsIntent =
      Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(cleanNumber)}")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    return runCatching { context.startActivity(smsIntent) }.isSuccess
  }

  fun shareContact(context: Context, name: String, phone: String, email: String) {
    val body = buildString {
      append(name)
      if (phone.isNotBlank()) append("\nPhone: $phone")
      if (email.isNotBlank()) append("\nEmail: $email")
    }
    val shareIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, name)
        putExtra(Intent.EXTRA_TEXT, body)
      }
    val chooser =
      Intent.createChooser(shareIntent, name).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    runCatching { context.startActivity(chooser) }
  }
}
