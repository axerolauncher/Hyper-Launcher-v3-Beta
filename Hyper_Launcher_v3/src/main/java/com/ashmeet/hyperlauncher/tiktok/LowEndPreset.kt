package com.ashmeet.hyperlauncher.tiktok

import android.app.ActivityManager
import android.content.Context
import androidx.core.content.edit
import com.ashmeet.hyperlauncher.screens.settings.preferences.LauncherPreferences
import com.ashmeet.hyperlauncher.utils.MCOptionUtils
import java.io.File

/**
 * One-tap Low-End Mode for Redmi A2+ (Helio G36, PowerVR GE8320, 32-bit)
 * while TikTok LIVE streaming. Target is ~50 FPS in game while live; that
 * is a target, not a guarantee — the GPU and the live encoder share the
 * same weak chip, so busy scenes/servers will dip below it.
 */
object LowEndPreset {
    const val KEY_FPS_COUNTER = "show_fps_ram_counter"

    fun prefs(context: Context) = context.getSharedPreferences("tiktok_live", Context.MODE_PRIVATE)

    fun apply(context: Context): String {
        // Minecraft options.txt: low render/entity distance, fast graphics,
        // minimal particles, capped FPS, no fancy effects.
        runCatching {
            MCOptionUtils.load()
            val options = mapOf(
                "renderDistance" to "4",
                "simulationDistance" to "4",
                "entityDistanceScaling" to "0.5",
                "graphicsMode" to "0", // fast
                "particles" to "2", // minimal
                "maxFps" to "60",
                "enableVsync" to "false",
                "ao" to "false",
                "clouds" to "false",
                "biomeBlendRadius" to "0",
                "entityShadows" to "false",
                "mipmapLevels" to "0",
                "pauseOnLostFocus" to "false"
            )
            options.forEach { (k, v) -> MCOptionUtils.set(k, v) }
            MCOptionUtils.save()
        }
        // Launcher prefs: sustained performance, smaller render scale,
        // RAM capped for a low-memory phone, live quality 720p30.
        runCatching {
            LauncherPreferences.prefs.edit {
                putBoolean("sustainedPerformance", true)
                putInt("resolutionRatio", 75)
                putInt("allocation", 1024)
            }
            LauncherPreferences.loadPreferences(context)
        }
        context.getSharedPreferences("tiktok_studio", Context.MODE_PRIVATE).edit {
            putString("quality", "720p30")
        }
        prefs(context).edit { putBoolean(KEY_FPS_COUNTER, true) }
        return "Low-End Mode applied: render distance 4, fast graphics, minimal particles, " +
            "FPS cap 60, render scale 75%, RAM 1024 MB, LIVE 720p30, FPS/RAM counter on. " +
            "50 FPS while live is the target on Redmi A2+, not guaranteed in busy scenes."
    }

    /** Free/total RAM in MB for the in-game counter. */
    fun ramMb(context: Context): Pair<Long, Long> {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        return (info.availMem / 1048576) to (info.totalMem / 1048576)
    }
}
