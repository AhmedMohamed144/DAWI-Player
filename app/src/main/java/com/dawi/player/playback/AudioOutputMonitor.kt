package com.dawi.player.playback

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong

enum class AudioOutputKind { BLUETOOTH, WIRED }

data class AudioOutputEvent(
    val id: Long,
    val kind: AudioOutputKind,
    val connected: Boolean,
)

object AudioOutputMonitor {
    private val sequence = AtomicLong()
    private val mutableEvent = MutableStateFlow<AudioOutputEvent?>(null)
    val events = mutableEvent.asStateFlow()

    fun register(context: Context): AudioDeviceCallback {
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
                addedDevices.firstNotNullOfOrNull(::kindFor)?.let { publish(it, true) }
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
                removedDevices.firstNotNullOfOrNull(::kindFor)?.let { publish(it, false) }
            }
        }
        context.getSystemService(AudioManager::class.java)
            ?.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
        return callback
    }

    fun unregister(context: Context, callback: AudioDeviceCallback) {
        context.getSystemService(AudioManager::class.java)?.unregisterAudioDeviceCallback(callback)
    }

    fun dismiss(id: Long) {
        if (mutableEvent.value?.id == id) mutableEvent.value = null
    }

    private fun publish(kind: AudioOutputKind, connected: Boolean) {
        mutableEvent.value = AudioOutputEvent(sequence.incrementAndGet(), kind, connected)
    }

    private fun kindFor(device: AudioDeviceInfo): AudioOutputKind? {
        if (!device.isSink) return null
        return when (device.type) {
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_BLE_SPEAKER,
            -> AudioOutputKind.BLUETOOTH
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_USB_HEADSET,
            -> AudioOutputKind.WIRED
            else -> null
        }
    }
}
