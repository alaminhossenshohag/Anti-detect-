package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Canvas
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.engine.AntiDetectionScripts
import com.example.ui.ActiveBrowserSession
import com.example.ui.components.EmptyStatePanel
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TatsuyoCyan
import com.example.ui.theme.TatsuyoDanger
import com.example.ui.theme.TatsuyoWarning
import java.io.File
import java.io.FileOutputStream

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserSessionScreen(
    session: ActiveBrowserSession?,
    onUpdatePageInfo: (String, String, String) -> Unit,
    onStopSession: (String) -> Unit,
    onNotify: (String, String) -> Unit
) {
    if (session == null) {
        EmptyStatePanel(
            icon = Icons.Default.Shield,
            title = "No Active Browser Session",
            subtitle = "Launch a profile from the Profiles tab to start browsing with anti-detection scripts."
        )
        return
    }

    val context = LocalContext.current
    var urlInput by remember(session.sessionId) { mutableStateOf(session.currentUrl) }
    var progress by remember(session.sessionId) { mutableIntStateOf(0) }
    var webViewRef by remember(session.sessionId) { mutableStateOf<WebView?>(null) }
    val injectionScript = remember(session.profile) {
        AntiDetectionScripts.buildInjectionScript(session.profile)
    }

    LaunchedEffect(session.reloadNonce) {
        if (session.reloadNonce > 0) {
            webViewRef?.loadUrl(session.currentUrl)
        }
    }

    DisposableEffect(session.sessionId) {
        onDispose {
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    val hasProxy = session.profile.proxyType != "none" && session.profile.proxyHost.isNotBlank()

    Column(modifier = Modifier.fillMaxSize()) {
        // Profile info & anti-detection status bar
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = TatsuyoCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${session.profile.name} • ${session.profile.deviceType.uppercase()}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        val wv = webViewRef ?: return@IconButton
                        if (wv.width > 0 && wv.height > 0) {
                            try {
                                val bmp = Bitmap.createBitmap(wv.width, wv.height, Bitmap.Config.ARGB_8888)
                                val canvas = Canvas(bmp)
                                wv.draw(canvas)
                                val dir = File(context.filesDir, "screenshots").apply { mkdirs() }
                                val file = File(dir, "tatsuyo-${session.sessionId.take(8)}-${System.currentTimeMillis()}.png")
                                FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 92, it) }
                                bmp.recycle()
                                onNotify("Screenshot saved: ${file.name}", "success")
                            } catch (e: Exception) {
                                onNotify("Screenshot failed: ${e.message}", "error")
                            }
                        }
                    }) {
                        Icon(Icons.Default.CameraAlt, contentDescription = "Screenshot", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = {
                        val wv = webViewRef
                        val status = if (wv != null) "Running | ${wv.title ?: "Loaded"}" else "Initializing"
                        onNotify("Health: $status", "info")
                    }) {
                        Icon(Icons.Default.HealthAndSafety, contentDescription = "Health check", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = {
                        CookieManager.getInstance().removeAllCookies(null)
                        CookieManager.getInstance().flush()
                        onNotify("Cookies cleared", "success")
                    }) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear cookies", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onStopSession(session.sessionId) }) {
                        Icon(Icons.Default.Close, contentDescription = "Close session", tint = TatsuyoDanger, modifier = Modifier.size(18.dp))
                    }
                }

                if (hasProxy) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Proxy configured (${session.profile.proxyType}://${session.profile.proxyHost}:${session.profile.proxyPort}) — Android WebView requires a system VPN/proxy for full tunneling.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TatsuyoWarning,
                            maxLines = 2
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(onClick = { if (webViewRef?.canGoBack() == true) webViewRef?.goBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { if (webViewRef?.canGoForward() == true) webViewRef?.goForward() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward", modifier = Modifier.size(18.dp))
                    }
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(
                            onGo = {
                                val normalized = normalizeUrl(urlInput)
                                urlInput = normalized
                                webViewRef?.loadUrl(normalized)
                            }
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { webViewRef?.reload() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reload", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = TatsuyoCyan
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.setSupportZoom(true)
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        if (session.profile.userAgent.isNotBlank()) {
                            settings.userAgentString = session.profile.userAgent
                        }

                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                super.onPageStarted(view, url, favicon)
                                view?.evaluateJavascript(injectionScript, null)
                                if (url != null) {
                                    urlInput = url
                                    onUpdatePageInfo(session.sessionId, url, view?.title.orEmpty())
                                }
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                view?.evaluateJavascript(injectionScript, null)
                                if (url != null) {
                                    urlInput = url
                                    onUpdatePageInfo(session.sessionId, url, view?.title.orEmpty())
                                }
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val target = request?.url?.toString() ?: return false
                                return !(target.startsWith("https://") || target.startsWith("http://"))
                            }
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                            }
                        }

                        loadUrl(normalizeUrl(session.currentUrl))
                        webViewRef = this
                    }
                }
            )
        }
    }
}

private fun normalizeUrl(raw: String): String {
    val t = raw.trim()
    return when {
        t.isBlank() || t == "about:blank" -> "https://httpbin.org/headers"
        t.startsWith("https://") || t.startsWith("http://") -> t
        else -> "https://$t"
    }
}
