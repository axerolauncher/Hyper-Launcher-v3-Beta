package com.ashmeet.hyperlauncher.fragments.tiktok

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import com.ashmeet.hyperlauncher.fragments.recorder.RecordingsGalleryFragment
import com.ashmeet.hyperlauncher.utils.HyperUtils
import com.ashmeet.hyperlauncher.theme.PojavTheme
import com.ashmeet.hyperlauncher.tiktok.TikTokLiveBubble
import com.ashmeet.hyperlauncher.tiktok.TikTokLiveService
import com.ashmeet.hyperlauncher.tiktok.LowEndPreset

class TikTokLiveFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return ComposeView(requireContext()).apply {
            setContent { PojavTheme { TikTokLiveScreen() } }
        }
    }
    companion object { const val TAG = "TikTokLiveFragment" }
}

@Composable
private fun TikTokLiveScreen() {
    val context = LocalContext.current
    var running by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)
    ) {
        Text("TikTok LIVE", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text(
            "Tap the button below: the TikTok sign-in opens inside Hyper Launcher " +
            "(not in your browser). After you sign in, it goes straight to TikTok LIVE " +
            "inside the app.\n\n" +
            "RTMP server and stream key are not supported on mobile, so they are not used here."
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { openTikTokInApp(context, TikTokWebFragment.LOGIN_URL, "TikTok sign in", true) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Sign in to TikTok & Go LIVE") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { openTikTokAppLive(context) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Open TikTok app to Go LIVE") }
        Text(
            "Go LIVE yourself, step by step:\n" +
            "1. Tap the button above — TikTok app opens (sign in if asked).\n" +
            "2. Tap + at the bottom of TikTok.\n" +
            "3. Swipe to LIVE, add a title, tap Go LIVE.\n" +
            "Note: tiktok.com/live is for WATCHING other people's LIVE, " +
            "not starting yours. TikTok has no public Go LIVE link for " +
            "other apps, so steps 2-3 inside TikTok are required."
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                if (running) TikTokLiveService.stop(context) else TikTokLiveService.start(context)
                running = !running
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (running) "Stop background service" else "Start background service") }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = { openTikTokInApp(context, TikTokWebFragment.LIVE_URL, "TikTok LIVE", false) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Open TikTok LIVE") }
        Spacer(Modifier.height(24.dp))
        Text("Low-End Mode — 50 FPS target while LIVE", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(
            "One tap for Redmi A2+: render distance 4, fast graphics, minimal particles, " +
            "entity distance low, FPS cap 60, render scale 75%, RAM 1024 MB, LIVE quality " +
            "720p30, FPS/RAM counter in the bubble. 50 FPS while live is the target, not a " +
            "guarantee — the GPU and live encoder share the same chip, so busy scenes dip lower."
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                val msg = LowEndPreset.apply(context)
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Apply Low-End Mode") }
        Spacer(Modifier.height(24.dp))
        Text("In-game LIVE bubble", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(
            "Floating bubble inside the game: drag it to move, tap it to change " +
            "size/resolution (Small/Medium/Large or slider) and opacity. " +
            "No \"Display over other apps\" permission needed, so it works on Android Go. " +
            "It only shows inside the game, not over other apps."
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
        Slider(value = bubbleScale, onValueChange = {
            bubbleScale = it
            TikTokLiveBubble.prefs(context).edit()
                .putFloat(TikTokLiveBubble.KEY_SCALE, it).apply()
        }, valueRange = 0.6f..1.8f)
        var bubbleOpacity by remember { mutableStateOf(TikTokLiveBubble.opacity(context)) }
        Text("Bubble opacity: ${(bubbleOpacity * 100).toInt()}%")
        Slider(value = bubbleOpacity, onValueChange = {
            bubbleOpacity = it
            TikTokLiveBubble.prefs(context).edit()
                .putFloat(TikTokLiveBubble.KEY_OPACITY, it).apply()
        }, valueRange = 0.2f..1.0f)
        OutlinedButton(
            onClick = {
                TikTokLiveBubble.prefs(context).edit()
                    .remove(TikTokLiveBubble.KEY_X).remove(TikTokLiveBubble.KEY_Y).apply()
                Toast.makeText(context, "Bubble position reset", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Reset bubble position") }

        Spacer(Modifier.height(24.dp))
        Text("TikTok Studio", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(
            "Eligibility: TikTok LIVE usually needs 1,000 followers and age 18+ " +
            "(rules vary by country). Check your account in TikTok Studio / LIVE Center.\n\n" +
            "On mobile there is no RTMP server or stream key: sign in to TikTok " +
            "and start your LIVE in the TikTok app. Use the 720p30 low-end preset " +
            "in TikTok LIVE settings if available."
        )
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = { openTikTokInApp(context, "https://www.tiktok.com/tiktokstudio", "TikTok Studio", false) }, modifier = Modifier.fillMaxWidth()) { Text("Open TikTok Studio") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { openTikTokInApp(context, "https://www.tiktok.com/live", "LIVE Center", false) }, modifier = Modifier.fillMaxWidth()) { Text("Open LIVE Center") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = {
            runCatching {
                (context as? FragmentActivity)?.let { activity ->
                    HyperUtils.swapFragment(activity, RecordingsGalleryFragment::class.java, RecordingsGalleryFragment.TAG, null)
                } ?: Toast.makeText(context, "Recordings unavailable", Toast.LENGTH_SHORT).show()
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Open Recordings Gallery") }
        Spacer(Modifier.height(16.dp))
        val studioPrefs = remember { context.getSharedPreferences("tiktok_studio", Context.MODE_PRIVATE) }
        var streamTitle by remember { mutableStateOf(studioPrefs.getString("title", "") ?: "") }
        OutlinedTextField(value = streamTitle, onValueChange = {
            streamTitle = it; studioPrefs.edit().putString("title", it).apply()
        }, label = { Text("Stream title") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        var streamDesc by remember { mutableStateOf(studioPrefs.getString("description", "") ?: "") }
        OutlinedTextField(value = streamDesc, onValueChange = {
            streamDesc = it; studioPrefs.edit().putString("description", it).apply()
        }, label = { Text("Stream description") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        var quality by remember { mutableStateOf(studioPrefs.getString("quality", "720p30") ?: "720p30") }
        Text("Quality preset (low-end): $quality")
        Row {
            listOf("480p30", "720p30", "720p60").forEach { q ->
                OutlinedButton(onClick = {
                    quality = q; studioPrefs.edit().putString("quality", q).apply()
                }, modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) { Text(q) }
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:" + context.packageName))
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Allow background (battery settings)") }
    }
}


/**
 * Opens TikTok inside Hyper Launcher (embedded WebView), never the external
 * browser: sign-in first, then automatically TikTok LIVE after sign-in.
 */
private fun openTikTokInApp(context: Context, url: String, title: String, goLiveAfterLogin: Boolean) {
    runCatching {
        val activity = context as? FragmentActivity
            ?: throw IllegalStateException("No activity")
        HyperUtils.swapFragment(
            activity,
            TikTokWebFragment::class.java,
            TikTokWebFragment.TAG,
            TikTokWebFragment.args(url, title, goLiveAfterLogin)
        )
    }.onFailure { Toast.makeText(context, "Could not open TikTok", Toast.LENGTH_SHORT).show() }
}

/**
 * Opens the installed TikTok app at LIVE via package-pinned intents
 * (PH trill -> global musically -> Lite), never a generic app launch,
 * which lands on the For You video feed. TikTok publishes no Go LIVE
 * deep link; tiktok.com/live pinned to the package is the closest
 * supported route. Signed out, TikTok asks for sign-in first.
 */
private fun openTikTokAppLive(context: Context) {
    val packages = listOf(
        "com.ss.android.ugc.trill",
        "com.zhiliaoapp.musically",
        "com.zhiliaoapp.musically.go"
    )
    val urls = listOf(
        "https://livecenter.tiktok.com/",
        "https://www.tiktok.com/tiktokstudio",
        TikTokWebFragment.LOGIN_URL
    )
    for (pkg in packages) {
        for (url in urls) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).setPackage(pkg)
            if (intent.resolveActivity(context.packageManager) != null &&
                runCatching { context.startActivity(intent) }.isSuccess
            ) return
        }
    }
    // Creator Go LIVE starts from TikTok's + button, so opening the app
    // itself is the correct last step here (with the guide above).
    for (pkg in packages) {
        val launch = context.packageManager.getLaunchIntentForPackage(pkg)
        if (launch != null && runCatching { context.startActivity(launch) }.isSuccess) {
            Toast.makeText(context, "Tap + then LIVE then Go LIVE", Toast.LENGTH_LONG).show()
            return
        }
    }
    Toast.makeText(context, "TikTok app not found on this phone", Toast.LENGTH_SHORT).show()
}
