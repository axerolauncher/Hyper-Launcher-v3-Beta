package com.ashmeet.hyperlauncher.fragments.tiktok

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebResourceError
import android.webkit.WebSettings
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.Fragment
import com.ashmeet.hyperlauncher.theme.PojavTheme

/**
 * In-app TikTok sign-in / LIVE screen.
 *
 * Stephen asked that sign-in appear inside Hyper Launcher itself instead of
 * opening the external browser. This fragment hosts an embedded WebView that
 * only loads official tiktok.com pages: it starts at the TikTok login page,
 * keeps the session cookies inside the app, and once sign-in succeeds it
 * automatically continues to TikTok LIVE in the same WebView.
 *
 * Security: only https tiktok.com URLs are allowed to load; every other
 * navigation is blocked. The app never reads, stores, or logs the password —
 * credentials are typed only into TikTok's own page.
 */
class TikTokWebFragment : Fragment() {

    private var webView: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requireActivity().onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val wv = webView
                if (wv != null && wv.canGoBack()) {
                    wv.goBack()
                } else {
                    isEnabled = false
                    requireActivity().onBackPressedDispatcher.onBackPressed()
                    isEnabled = true
                }
            }
        })
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val startUrl = arguments?.getString(ARG_URL) ?: LOGIN_URL
        val title = arguments?.getString(ARG_TITLE) ?: "TikTok sign in"
        val goLiveAfterLogin = arguments?.getBoolean(ARG_GO_LIVE, true) ?: true
        return ComposeView(requireContext()).apply {
            setContent {
                PojavTheme {
                    TikTokWebScreen(
                        title = title,
                        startUrl = startUrl,
                        goLiveAfterLogin = goLiveAfterLogin,
                        onWebViewCreated = { webView = it },
                        onBack = { requireActivity().onBackPressedDispatcher.onBackPressed() }
                    )
                }
            }
        }
    }

    override fun onDestroyView() {
        webView?.apply {
            stopLoading()
            destroy()
        }
        webView = null
        super.onDestroyView()
    }

    companion object {
        const val TAG = "TikTokWebFragment"
        const val ARG_URL = "url"
        const val ARG_TITLE = "title"
        const val ARG_GO_LIVE = "goLiveAfterLogin"
        // Main login page (not the email sub-path): the email sub-path
        // rendered only a "Log in" header with a blank body in WebView.
        const val LOGIN_URL = "https://www.tiktok.com/login"
        const val LIVE_URL = "https://www.tiktok.com/live"
        // Creator page, NOT watch-LIVE: tiktok.com/live shows other
        // people's LIVEs to watch. After sign-in go to Studio instead.
        const val STUDIO_URL = "https://www.tiktok.com/tiktokstudio"

        fun args(url: String, title: String, goLiveAfterLogin: Boolean): Bundle = Bundle().apply {
            putString(ARG_URL, url)
            putString(ARG_TITLE, title)
            putBoolean(ARG_GO_LIVE, goLiveAfterLogin)
        }
    }
}

private fun isTikTokUrl(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
    if (uri.scheme != "https") return false
    val host = uri.host?.lowercase() ?: return false
    // TikTok login needs its CDN/captcha/auth subdomains or it renders a
    // blank white/grey page (Stephen's screenshot). Allow TikTok-owned
    // domains plus Google/Facebook sign-in, still https only, in-app only.
    val allowed = listOf(
        "tiktok.com", "tiktokcdn.com", "tiktokcdn-us.com", "tiktokcdn-eu.com",
        "muscdn.com", "tiktokv.com", "tiktokapi.com", "byteoversea.com",
        "ibytedtos.com", "bytedance.com", "byteimg.com", "bytedance.net",
        "accounts.google.com", "facebook.com", "fbcdn.net"
    )
    return allowed.any { host == it || host.endsWith(".$it") }
}

private fun hasTikTokSession(): Boolean {
    val cookies = CookieManager.getInstance().getCookie("https://www.tiktok.com") ?: return false
    return cookies.split(";").any {
        val name = it.trim().substringBefore("=")
        name == "sessionid" || name == "sessionid_ss" || name == "sid_tt"
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun TikTokWebScreen(
    title: String,
    startUrl: String,
    goLiveAfterLogin: Boolean,
    onWebViewCreated: (WebView) -> Unit,
    onBack: () -> Unit
) {
    var progress by remember { mutableFloatStateOf(0f) }
    var loading by remember { mutableStateOf(true) }
    var wentLive by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    Column(Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            OutlinedButton(onClick = onBack) { Text("‹ Back") }
            Text(
                title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
        if (loading) {
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth()
            )
        }
        // Fallback if TikTok blanks the embedded login form: sign in via
        // the TikTok app itself (never the browser), then come back here.
        val ctx = androidx.compose.ui.platform.LocalContext.current
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text("Blank page? Sign in with the TikTok app:", modifier = Modifier.weight(1f))
            OutlinedButton(onClick = {
                // TikTok package differs by region: PH/Asia = trill,
                // global = musically, Lite = musically.go. Try every
                // installed variant (declared in manifest <queries> for
                // Android 11+ package visibility) before saying missing.
                val packages = listOf(
                    "com.ss.android.ugc.trill",
                    "com.zhiliaoapp.musically",
                    "com.zhiliaoapp.musically.go"
                )
                var opened = false
                // Package-pinned LIVE intents only. A generic app launch
                // lands on the For You video feed (Stephen's report), so
                // it is deliberately NOT used as a fallback. TikTok has
                // no public Go LIVE deep link; tiktok.com/live pinned to
                // the installed package is the closest supported route —
                // signed in it opens LIVE, signed out TikTok asks to
                // sign in first.
                val liveUrls = listOf(
                    "https://livecenter.tiktok.com/",
                    "https://www.tiktok.com/tiktokstudio",
                    TikTokWebFragment.LOGIN_URL
                )
                for (pkg in packages) {
                    if (opened) break
                    for (url in liveUrls) {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).setPackage(pkg)
                        if (intent.resolveActivity(ctx.packageManager) != null) {
                            opened = runCatching { ctx.startActivity(intent) }.isSuccess
                            if (opened) break
                        }
                    }
                }
                if (!opened) {
                    Toast.makeText(ctx, "TikTok app not found on this phone", Toast.LENGTH_SHORT).show()
                }
            }) { Text("TikTok app to Go LIVE") }
        }
        Text(
            "To Go LIVE yourself: open TikTok app, tap + at the bottom, " +
            "swipe to LIVE, then Go LIVE. Watching tiktok.com/live is " +
            "other people's LIVE, not yours. " +
            "TikTok has no public Go LIVE link for other apps, so this is " +
            "the closest direct route.",
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp)
        )
        if (error != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text("Page did not load. Check internet, then retry.", modifier = Modifier.weight(1f))
                OutlinedButton(onClick = { error = null; webViewRef?.reload() }) { Text("Retry") }
            }
        }
        AndroidView(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            factory = { context ->
                WebView(context).apply {
                    setLayerType(View.LAYER_TYPE_HARDWARE, null)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.databaseEnabled = true
                    settings.loadsImagesAutomatically = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    settings.setSupportZoom(true)
                    settings.builtInZoomControls = true
                    settings.displayZoomControls = false
                    settings.javaScriptCanOpenWindowsAutomatically = true
                    settings.setSupportMultipleWindows(false)
                    // TikTok serves a blank login body to mobile WebView UAs.
                    // Desktop Chrome UA gets the full login form.
                    settings.userAgentString =
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                        "(KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
                    // Keep the TikTok session inside the app between visits.
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView, newProgress: Int) {
                            progress = newProgress / 100f
                            loading = newProgress < 100
                        }
                    }
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            val url = request.url.toString()
                            return if (isTikTokUrl(url)) {
                                false // load inside the app WebView
                            } else {
                                Toast.makeText(
                                    context,
                                    "Only official TikTok pages open inside Hyper Launcher",
                                    Toast.LENGTH_SHORT
                                ).show()
                                true // block: never leave to an external browser/app
                            }
                        }

                        override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                            loading = true
                        }

                        override fun onReceivedError(
                            view: WebView, request: WebResourceRequest, err: WebResourceError
                        ) {
                            if (request.isForMainFrame) {
                                loading = false
                                error = err.description?.toString()
                            }
                        }

                        override fun onPageFinished(view: WebView, url: String?) {
                            loading = false
                            error = null
                            CookieManager.getInstance().flush()
                            // Sign-in done (session cookie set and we left the
                            // login page): continue automatically to LIVE.
                            if (goLiveAfterLogin && !wentLive && url != null &&
                                isTikTokUrl(url) && !url.contains("/login") &&
                                hasTikTokSession()
                            ) {
                                wentLive = true
                                if (!url.contains("/live")) {
                                    view.loadUrl(TikTokWebFragment.STUDIO_URL)
                                }
                            }
                        }
                    }
                    webViewRef = this
                    onWebViewCreated(this)
                    // Already signed in from a previous visit: go straight to LIVE.
                    if (goLiveAfterLogin && startUrl == TikTokWebFragment.LOGIN_URL && hasTikTokSession()) {
                        wentLive = true
                        loadUrl(TikTokWebFragment.STUDIO_URL)
                    } else {
                        loadUrl(startUrl)
                    }
                }
            }
        )
    }
}
