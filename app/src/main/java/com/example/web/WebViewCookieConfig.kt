package com.example.web

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView

object WebViewCookieConfig {
    const val DMT_LIMITED_INFO_URL =
        "https://eservices.motortraffic.gov.lk/VehicleInfo/showLimitedInformationEntry.action"

    const val GOOGLE_WEB_LOGIN_URL =
        "https://accounts.google.com/ServiceLogin?hl=en"

    // Clean Chrome Mobile User-Agent (without "; wv") so Google Web Sign-In allows authentication
    private const val CHROME_MOBILE_UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    @SuppressLint("SetJavaScriptEnabled")
    fun configure(webView: WebView) {
        runCatching {
            val cookieManager = CookieManager.getInstance()
            cookieManager.setAcceptCookie(true)
            cookieManager.setAcceptThirdPartyCookies(webView, true)
        }

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            userAgentString = CHROME_MOBILE_UA
            loadWithOverviewMode = true
            useWideViewPort = true
            builtInZoomControls = true
            displayZoomControls = false
            setSupportMultipleWindows(false)
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            cacheMode = WebSettings.LOAD_DEFAULT
        }
    }

    fun hasActiveGoogleSessionCookies(): Boolean {
        return runCatching {
            val cookieManager = CookieManager.getInstance()
            val accountsCookies = cookieManager.getCookie("https://accounts.google.com").orEmpty()
            val googleCookies = cookieManager.getCookie("https://www.google.com").orEmpty()
            val combined = "$accountsCookies;$googleCookies"
            combined.contains("SID=") ||
                combined.contains("SAPISID=") ||
                combined.contains("HSID=") ||
                combined.contains("__Secure-1PSID=") ||
                combined.contains("__Secure-3PSID=")
        }.getOrDefault(false)
    }

    fun flushCookies() {
        runCatching { CookieManager.getInstance().flush() }
    }

    fun clearAllWebCookies(onCleared: () -> Unit = {}) {
        val handled = runCatching {
            val cookieManager = CookieManager.getInstance()
            cookieManager.removeAllCookies {
                runCatching { cookieManager.flush() }
                onCleared()
            }
            true
        }.getOrDefault(false)
        if (!handled) {
            onCleared()
        }
    }
}
