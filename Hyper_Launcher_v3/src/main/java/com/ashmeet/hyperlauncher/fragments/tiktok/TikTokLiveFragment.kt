package com.ashmeet.hyperlauncher.fragments.tiktok

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import com.ashmeet.hyperlauncher.fragments.recorder.RecordingsGalleryFragment
import com.ashmeet.hyperlauncher.theme.PojavTheme
import com.ashmeet.hyperlauncher.tiktok.LowEndPreset
import com.ashmeet.hyperlauncher.tiktok.TikTokLiveBubble
import com.ashmeet.hyperlauncher.tiktok.TikTokLiveService
import com.ashmeet.hyperlauncher.utils.HyperUtils

/**
 * TikTok LIVE guide screen — native and lightweight, NO WebView.
 *
 * Why no embedded sign-in anymore (2026.12.31, Stephen's Redmi A2+):
 * TikTok blanks its login form inside embedded WebViews, and on Android Go
 * the WebView provider is old and memory is tight, so the old screen was
 * white/blank, not full screen, and heavy (lag). Buttons that opened
 * tiktok.com/live also landed on WATCHING other people's LIVE.
 *
 * TikTok has no public Go LIVE or sign-in deep link for other apps, and
 * RTMP server/stream key are not supported on mobile. The working route:
 * detect the installed TikTok app (PH trill / global musically / Lite),
 * open THAT app (where Stephen is already signed in), then + -> LIVE ->
 * Go LIVE inside TikTok. This screen itself loads nothing heavy, so it
 * opens fast and leaves RAM for TikTok and the game.
 */
class TikTokLiveFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setContent { PojavTheme { TikTokLiveScreen() } }
        }
    }

    companion object { const val TAG = "TikTokLiveFragment" }
}

/** TikTok package variants, Philippines first. Declared in manifest <queries>. */
private val TIKTOK_PACKAGES = listOf(
    "com.ss.android.ugc.trill" to "TikTok (Philippines)",
    "com.zhiliaoapp.musically" to "TikTok",
    "com.zhiliaoapp.musically.go" to "TikTok Lite"
)

/** Returns (package, label) of the first installed TikTok variant, or null. */
private fun detectTikTok(context: Context): Pair<String, String>? {
    for ((pkg, label) in TIKTOK_PACKAGES) {
        val installed = runCatching {
            context.packageManager.getPackageInfo(pkg, 0)
        }.isSuccess
        if (installed) return pkg to label
    }
    return null
}

/**
 * Opens the detected TikTok app itself, pinned to its package. No web URL
 * is opened, so there is no watch-LIVE page and no browser. Sign-in, if
 * needed, happens inside the TikTok app where the account already lives.
 */
private fun openTikTokApp(context: Context): Boolean {
    val detected = detectTikTok(context) ?: return false
    val launch = context.packageManager.getLaunchIntentForPackage(detected.first)
        ?: return false
    launch.setPackage(detected.first)
    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching { context.startActivity(launch) }.isSuccess
}

@Composable
private fun TikTokLiveScreen() {
    val context = LocalContext.current
    var serviceRunning by remember { mutableStateOf(false) }
    // Cheap package check only — no WebView, no network, no preload.
    val detected = remember { detectTikTok(context) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)
    ) {
        Text("TikTok LIVE", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        if (detected != null) {
            Text("TikTok app found on this phone: ${detected.second} ✓")
        } else {
            Text(
                "TikTok app not found on this phone. Install TikTok (or TikTok Lite " +
                "for low-end phones) from the Play Store, sign in there once, then " +
                "come back here."
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "Go LIVE, step by step:\n" +
            "1. Tap the big button below — your TikTok app opens " +
            "(sign in inside TikTok if it asks).\n" +
            "2. Tap + at the bottom of TikTok.\n" +
            "3. Swipe to LIVE, add a title, tap Go LIVE.\n" +
            "4. Come back to Hyper and launch your game.\n\n" +
            "Why steps 2-3 are inside TikTok: TikTok has no public Go LIVE " +
            "link for other apps, sign-in inside another app's web page is " +
            "blocked by TikTok (that was the blank white screen), and RTMP " +
            "server / stream key are not supported on mobile."
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                if (openTikTokApp(context)) {
                    Toast.makeText(
                        context, "In TikTok: tap + then LIVE then Go LIVE",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    Toast.makeText(
                        context, "TikTok app not found on this phone",
                        Toast.LENGTH_LONG
                    ).show()
                }
            },
            enabled = detected != null,
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) { Text("Open TikTok app — then + → LIVE → Go LIVE", fontSize = 16.sp) }

        Spacer(Modifier.height(24.dp))
        Text("Less lag on Redmi A2+", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(
            "TikTok itself is heavy on this phone (Helio G36, low RAM), so " +
            "the launcher cannot make TikTok fully smooth. These help:\n" +
            "• Close other apps before opening TikTok.\n" +
            "• Restart the phone before a long LIVE.\n" +
            "• In TikTok LIVE settings use 720p30 (or 480p30 if still laggy).\n" +
            "• Clear TikTok cache: phone Settings → Apps → TikTok → Storage → Clear cache.\n" +
            "• Apply Low-End Mode below before launching the game.\n" +
            "• If still laggy, turn the in-game bubble off and stop the " +
            "background service — both use a little RAM."
        )
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                val msg = LowEndPreset.apply(context)
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Apply Low-End Mode (50 FPS target while LIVE)") }
        Text(
            "Render distance 4, fast graphics, minimal particles, render " +
            "scale 75%, RAM 1024 MB, FPS/RAM counter in the bubble. 50 FPS " +
            "while live is the target, not a guarantee — the GPU and the " +
            "live encoder share the same chip."
        )

        Spacer(Modifier.height(24.dp))
        Text("In-game LIVE bubble", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(
            "Floating bubble inside the game: drag to move, tap to change " +
            "size/resolution and opacity. No \"Display over other apps\" " +
            "permission needed, so it works on Android Go. It only shows " +
            "inside the game, not over other apps."
        )
        var bubbleOn by remember { mutableStateOf(TikTokLiveBubble.isEnabled(context)) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Show bubble in game", modifier = Modifier.weight(1f))
            Switch(checked = bubbleOn, onCheckedChange = {
                bubbleOn = it
                TikTokLiveBubble.prefs(context).edit()
                    .putBoolean(TikTokLiveBubble.KEY_ENABLED, it).apply()
            })
        }
        var bubbleScale by remember { mutableStateOf(TikTokLiveBubble.scale(context)) }
        Text("Bubble size / resolution: ${(bubbleScale * 100).toInt()}%")
        Slider(
            value = bubbleScale, onValueChange = {
                bubbleScale = it
                TikTokLiveBubble.prefs(context).edit()
                    .putFloat(TikTokLiveBubble.KEY_SCALE, it).apply()
            }, valueRange = 0.6f..1.8f
        )
        var bubbleOpacity by remember { mutableStateOf(TikTokLiveBubble.opacity(context)) }
        Text("Bubble opacity: ${(bubbleOpacity * 100).toInt()}%")
        Slider(
            value = bubbleOpacity, onValueChange = {
                bubbleOpacity = it
                TikTokLiveBubble.prefs(context).edit()
                    .putFloat(TikTokLiveBubble.KEY_OPACITY, it).apply()
            }, valueRange = 0.2f..1.0f
        )
        OutlinedButton(
            onClick = {
                TikTokLiveBubble.prefs(context).edit()
                    .remove(TikTokLiveBubble.KEY_X).remove(TikTokLiveBubble.KEY_Y).apply()
                Toast.makeText(context, "Bubble position reset", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Reset bubble position") }

        Spacer(Modifier.height(24.dp))
        Text("Background service (optional)", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(
            "Keeps Hyper ready in the background while you LIVE. It is OFF " +
            "by default to save RAM on low-end phones — start it only if " +
            "Hyper keeps closing while you stream."
        )
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                if (serviceRunning) TikTokLiveService.stop(context)
                else TikTokLiveService.start(context)
                serviceRunning = !serviceRunning
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (serviceRunning) "Stop background service"
                else "Start background service"
            )
        }

        Spacer(Modifier.height(24.dp))
        Text("TikTok Studio", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(
            "Eligibility: TikTok LIVE usually needs 1,000 followers and " +
            "age 18+ (rules vary by country). Check your account inside " +
            "the TikTok app: Profile → ☰ → Creator tools."
        )
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = {
                runCatching {
                    (context as? FragmentActivity)?.let { activity ->
                        HyperUtils.swapFragment(
                            activity,
                            RecordingsGalleryFragment::class.java,
                            RecordingsGalleryFragment.TAG, null
                        )
                    } ?: Toast.makeText(
                        context, "Recordings unavailable", Toast.LENGTH_SHORT
                    ).show()
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Open Recordings Gallery") }
        Spacer(Modifier.height(16.dp))
        val studioPrefs = remember {
            context.getSharedPreferences("tiktok_studio", Context.MODE_PRIVATE)
        }
        var streamTitle by remember {
            mutableStateOf(studioPrefs.getString("title", "") ?: "")
        }
        OutlinedTextField(
            value = streamTitle, onValueChange = {
                streamTitle = it; studioPrefs.edit().putString("title", it).apply()
            }, label = { Text("Stream title") }, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        var streamDesc by remember {
            mutableStateOf(studioPrefs.getString("description", "") ?: "")
        }
        OutlinedTextField(
            value = streamDesc, onValueChange = {
                streamDesc = it; studioPrefs.edit().putString("description", it).apply()
            }, label = { Text("Stream description") }, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        var quality by remember {
            mutableStateOf(studioPrefs.getString("quality", "720p30") ?: "720p30")
        }
        Text("Quality preset (low-end): $quality")
        Row {
            listOf("480p30", "720p30", "720p60").forEach { q ->
                OutlinedButton(
                    onClick = {
                        quality = q; studioPrefs.edit().putString("quality", q).apply()
                    },
                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                ) { Text(q) }
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = {
                runCatching {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:" + context.packageName)
                        )
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Allow background (battery settings)") }
        Spacer(Modifier.height(24.dp))
    }
}
