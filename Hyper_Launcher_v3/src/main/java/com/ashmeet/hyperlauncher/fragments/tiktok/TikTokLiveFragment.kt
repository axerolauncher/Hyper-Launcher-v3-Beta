package com.ashmeet.hyperlauncher.fragments.tiktok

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
import com.ashmeet.hyperlauncher.theme.PojavTheme
import com.ashmeet.hyperlauncher.tiktok.TikTokLiveService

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
            "1. Open TikTok and start your LIVE (mobile gaming / screen share if your account has it).\n" +
            "2. Come back here, tap Start background service so the launcher stays ready.\n" +
            "3. Launch your game and play.\n\n" +
            "Note: this launcher has no RTMP encoder yet. Streaming runs in the TikTok app, " +
            "or TikTok LIVE Studio / OBS on a PC with your stream key. Never share your stream key."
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
            onClick = {
                val launch = context.packageManager.getLaunchIntentForPackage("com.zhiliaoapp.musically")
                if (launch != null) context.startActivity(launch)
                else {
                    Toast.makeText(context, "TikTok app not found, opening website", Toast.LENGTH_SHORT).show()
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.tiktok.com/live")))
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Open TikTok") }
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
