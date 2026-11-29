package com.example.ui.screens

import android.graphics.Bitmap
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.model.AppLanguage
import com.example.web.DmtJsScripts
import com.example.web.DmtResultParser
import com.example.web.WebViewCookieConfig
import kotlinx.coroutines.launch
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebGoogleLoginScreen(
    language: AppLanguage,
    onLoginVerified: (email: String, name: String) -> Unit,
    onCancel: () -> Unit
) {
    BackHandler { onCancel() }

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var isLoading by remember { mutableStateOf(true) }
    var currentUrl by remember { mutableStateOf(WebViewCookieConfig.GOOGLE_WEB_LOGIN_URL) }
    var hasGoogleCookies by remember { mutableStateOf(false) }
    var completionTriggered by remember { mutableStateOf(false) }

    val webView = remember {
        runCatching {
            WebView(context).apply {
                WebViewCookieConfig.configure(this)
            }
        }.getOrNull()
    }

    DisposableEffect(webView) {
        onDispose {
            webView?.stopLoading()
            webView?.destroy()
        }
    }

    fun extractUserAndComplete() {
        if (completionTriggered) return
        completionTriggered = true
        val view = webView
        if (view == null) {
            onLoginVerified("", "")
            return
        }
        view.evaluateJavascript(DmtJsScripts.EXTRACT_GOOGLE_USER_JS) { raw ->
            val unquoted = DmtResultParser.unquoteJsResult(raw)
            val json = runCatching { JSONObject(unquoted) }.getOrNull()
            val email = json?.optString("email", "").orEmpty()
            val name = json?.optString("name", "").orEmpty()
            onLoginVerified(email, name)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (language == AppLanguage.SI) "Google Web පිවිසීම" else "Google Web Sign-In",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = currentUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("web_login_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { webView?.reload() },
                        modifier = Modifier.testTag("web_login_reload_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Reload page"
                        )
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 4.dp,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = if (hasGoogleCookies) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            },
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (hasGoogleCookies) {
                                if (language == AppLanguage.SI) "Google ගිණුම තහවුරු විය" else "Google session active"
                            } else {
                                if (language == AppLanguage.SI) "ඔබගේ Google ගිණුමට පිවිසෙන්න" else "Sign in on Google page above"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    Button(
                        onClick = {
                            WebViewCookieConfig.flushCookies()
                            val active = WebViewCookieConfig.hasActiveGoogleSessionCookies()
                            hasGoogleCookies = active
                            if (active) {
                                extractUserAndComplete()
                            } else {
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (language == AppLanguage.SI) {
                                            "කරුණාකර පළමුව Google ගිණුමට ලොග් වන්න."
                                        } else {
                                            "Please complete signing into your Google account first."
                                        }
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("verify_google_web_session_button")
                    ) {
                        Text(if (language == AppLanguage.SI) "ඉදිරියට යන්න" else "Continue")
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (webView == null) {
                Text(
                    text = if (language == AppLanguage.SI) {
                        "මෙම උපාංගයේ Android System WebView ලබා ගත නොහැක."
                    } else {
                        "Android System WebView is unavailable on this device."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                )
            } else {
                AndroidView(
                    factory = {
                        webView.apply {
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    return false
                                }

                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    isLoading = true
                                    if (!url.isNullOrBlank()) currentUrl = url
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    isLoading = false
                                    if (!url.isNullOrBlank()) currentUrl = url
                                    WebViewCookieConfig.flushCookies()

                                    val cookiesActive = WebViewCookieConfig.hasActiveGoogleSessionCookies()
                                    hasGoogleCookies = cookiesActive

                                    val lower = url.orEmpty().lowercase()
                                    val reachedLoggedInGoogleHome =
                                        lower.contains("myaccount.google.com") ||
                                            lower.contains("accounts.google.com/manageaccount") ||
                                            lower.startsWith("https://www.google.com") ||
                                            lower.contains("eservices.motortraffic.gov.lk")

                                    if (cookiesActive && reachedLoggedInGoogleHome) {
                                        extractUserAndComplete()
                                    }
                                }
                            }
                            loadUrl(WebViewCookieConfig.GOOGLE_WEB_LOGIN_URL)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (isLoading && webView != null) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                )
            }
        }
    }
}
