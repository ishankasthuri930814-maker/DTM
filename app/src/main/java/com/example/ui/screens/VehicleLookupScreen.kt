package com.example.ui.screens

import android.graphics.Bitmap
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.model.AppLanguage
import com.example.model.AppStrings
import com.example.model.LookupResultState
import com.example.model.PortalFormState
import com.example.model.VehicleInfoRecord
import com.example.ui.components.SriLankaPlateBanner
import com.example.ui.components.rememberDecodedCaptchaBitmap
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PlateGold
import com.example.ui.theme.StatusVerifiedGreen
import com.example.ui.viewmodel.VehicleUiState
import com.example.web.DmtJsScripts
import com.example.web.DmtResultParser
import com.example.web.WebViewCookieConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleLookupScreen(
    state: VehicleUiState,
    onToggleLanguage: () -> Unit,
    onSignOut: () -> Unit,
    onRegistrationChange: (String) -> Unit,
    onChassisChange: (String) -> Unit,
    onCaptchaChange: (String) -> Unit,
    onProvinceSelect: (String) -> Unit,
    onSubmitLookup: () -> Unit,
    onSubmitScriptResult: (Boolean, String) -> Unit,
    onReloadPortal: () -> Unit,
    onRefreshCaptcha: () -> Unit,
    onSetLivePortalModal: (Boolean) -> Unit,
    onDmtPageInspected: (String) -> Unit,
    onDmtPageError: (String) -> Unit,
    onOpenRecord: (VehicleInfoRecord) -> Unit,
    onDeleteRecord: (Long) -> Unit,
    onClearHistory: () -> Unit
) {
    if (state.showLivePortalModal) {
        BackHandler { onSetLivePortalModal(false) }
    }

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val lang = state.language

    var isPortalLoading by remember { mutableStateOf(true) }
    var currentPortalUrl by remember { mutableStateOf(WebViewCookieConfig.DMT_LIMITED_INFO_URL) }

    val portalWebView = remember {
        runCatching {
            WebView(context).apply {
                WebViewCookieConfig.configure(this)
            }
        }.getOrNull()
    }

    fun inspectPortalDom(retryCaptchaDelayMs: Long = 0L) {
        val view = portalWebView ?: return
        view.evaluateJavascript(DmtJsScripts.INSPECT_DMT_PAGE_JS) { raw ->
            if (!raw.isNullOrBlank() && raw != "null") {
                onDmtPageInspected(raw)
            }
        }
        if (retryCaptchaDelayMs > 0L) {
            scope.launch {
                delay(retryCaptchaDelayMs)
                portalWebView?.evaluateJavascript(DmtJsScripts.INSPECT_DMT_PAGE_JS) { raw ->
                    if (!raw.isNullOrBlank() && raw != "null") {
                        onDmtPageInspected(raw)
                    }
                }
            }
        }
    }

    DisposableEffect(portalWebView) {
        onDispose {
            portalWebView?.stopLoading()
            portalWebView?.destroy()
        }
    }

    LaunchedEffect(state.portalReloadTrigger) {
        if (state.portalReloadTrigger > 0) {
            isPortalLoading = true
            portalWebView?.loadUrl(WebViewCookieConfig.DMT_LIMITED_INFO_URL)
        }
    }

    LaunchedEffect(state.captchaRefreshTrigger) {
        if (state.captchaRefreshTrigger > 0) {
            portalWebView?.evaluateJavascript(DmtJsScripts.REFRESH_CAPTCHA_JS) {
                inspectPortalDom(retryCaptchaDelayMs = 900L)
            }
        }
    }

    LaunchedEffect(state.pendingSubmitTrigger) {
        if (state.pendingSubmitTrigger > 0) {
            val view = portalWebView
            if (view == null) {
                onSubmitScriptResult(false, "WebView unavailable on device.")
                return@LaunchedEffect
            }
            val js = DmtJsScripts.buildFillAndSubmitJs(
                registrationNumber = state.registrationInput,
                chassisNumber = state.chassisInput,
                captchaCode = state.captchaInput,
                province = state.selectedProvince
            )
            view.evaluateJavascript(js) { raw ->
                val clean = DmtResultParser.unquoteJsResult(raw)
                val obj = runCatching { JSONObject(clean) }.getOrNull()
                val submitted = obj?.optBoolean("submitted", false) ?: false
                val reason = obj?.optString("reason", "").orEmpty()
                onSubmitScriptResult(submitted, reason)
                if (submitted) {
                    scope.launch {
                        delay(1800L)
                        inspectPortalDom()
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MidnightNavy
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DirectionsCar,
                                    contentDescription = null,
                                    tint = PlateGold,
                                    modifier = Modifier
                                        .padding(6.dp)
                                        .size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = AppStrings.appTitle(lang),
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = state.accountEmail.ifBlank { "Google Web Verified" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onToggleLanguage,
                            modifier = Modifier.testTag("lookup_language_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Language,
                                contentDescription = "Switch Language"
                            )
                        }
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = AppStrings.signOut(lang)
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Authenticated Web Session & Portal Connection Strip
                    item {
                        PortalStatusBanner(
                            language = lang,
                            accountEmail = state.accountEmail,
                            portalFormState = state.portalFormState,
                            isLoading = isPortalLoading,
                            onRetry = onReloadPortal,
                            onOpenLiveModal = { onSetLivePortalModal(true) }
                        )
                    }

                    // Live License Plate Preview
                    item {
                        SriLankaPlateBanner(
                            registrationNumber = state.registrationInput,
                            isVerified = state.portalFormState is PortalFormState.Ready
                        )
                    }

                    // Search Form Card
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = AppStrings.lookupTitle(lang),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                // Optional Province Dropdown if DMT exposes one
                                val formReady = state.portalFormState as? PortalFormState.Ready
                                if (formReady != null && formReady.hasProvinceField && formReady.provinceOptions.isNotEmpty()) {
                                    ProvinceDropdownField(
                                        selectedProvince = state.selectedProvince,
                                        options = formReady.provinceOptions,
                                        onSelect = onProvinceSelect
                                    )
                                }

                                OutlinedTextField(
                                    value = state.registrationInput,
                                    onValueChange = onRegistrationChange,
                                    label = { Text(AppStrings.regNumberLabel(lang)) },
                                    placeholder = { Text(stringResource(R.string.vehicle_reg_hint)) },
                                    leadingIcon = {
                                        Icon(Icons.Filled.DirectionsCar, contentDescription = null)
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Characters,
                                        imeAction = ImeAction.Next
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("reg_number_input")
                                )

                                OutlinedTextField(
                                    value = state.chassisInput,
                                    onValueChange = onChassisChange,
                                    label = { Text(AppStrings.chassisLabel(lang)) },
                                    placeholder = { Text(stringResource(R.string.chassis_hint)) },
                                    leadingIcon = {
                                        Icon(Icons.Filled.QrCode2, contentDescription = null)
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Characters,
                                        imeAction = if (formReady?.hasImageCaptcha == true) ImeAction.Next else ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            focusManager.clearFocus()
                                            onSubmitLookup()
                                        }
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("chassis_number_input")
                                )

                                // Live Captcha from DMT Portal
                                if (formReady?.hasImageCaptcha == true) {
                                    CaptchaSection(
                                        language = lang,
                                        captchaBase64 = formReady.captchaBase64,
                                        captchaInput = state.captchaInput,
                                        onCaptchaChange = onCaptchaChange,
                                        onRefreshCaptcha = onRefreshCaptcha,
                                        onDone = {
                                            focusManager.clearFocus()
                                            onSubmitLookup()
                                        }
                                    )
                                }

                                if (formReady?.hasRecaptcha == true) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Security,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = if (lang == AppLanguage.SI) {
                                                        "DMT පිටුවේ ආරක්ෂක පරීක්ෂාව සම්පූර්ණ කරන්න"
                                                    } else {
                                                        "DMT portal requests interactive human check"
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                            }
                                            TextButton(onClick = { onSetLivePortalModal(true) }) {
                                                Text(if (lang == AppLanguage.SI) "තහවුරු කරන්න" else "Verify")
                                            }
                                        }
                                    }
                                }

                                // Error Banner if lookup failed
                                AnimatedVisibility(visible = state.lookupResultState is LookupResultState.Error) {
                                    val errText = (state.lookupResultState as? LookupResultState.Error)?.message.orEmpty()
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.ErrorOutline,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = errText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                    }
                                }

                                val isSubmitting = state.lookupResultState is LookupResultState.Submitting
                                Button(
                                    onClick = {
                                        focusManager.clearFocus()
                                        onSubmitLookup()
                                    },
                                    enabled = !isSubmitting,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("search_vehicle_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    )
                                ) {
                                    if (isSubmitting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(if (lang == AppLanguage.SI) "දත්ත ලබාගනිමින්..." else "Querying DMT Portal...")
                                    } else {
                                        Icon(Icons.Filled.Search, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = AppStrings.searchBtn(lang),
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = { onSetLivePortalModal(true) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("open_live_portal_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.OpenInBrowser,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(AppStrings.openLivePortalBtn(lang))
                                }
                            }
                        }
                    }

                    // Recent Lookups Header
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = AppStrings.recentLookups(lang),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            if (state.recentHistory.isNotEmpty()) {
                                TextButton(onClick = onClearHistory) {
                                    Text(if (lang == AppLanguage.SI) "මකන්න" else "Clear All")
                                }
                            }
                        }
                    }

                    if (state.recentHistory.isEmpty()) {
                        item {
                            EmptyHistoryCard(language = lang)
                        }
                    } else {
                        items(state.recentHistory, key = { it.id }) { item ->
                            HistoryVehicleCard(
                                record = item,
                                onClick = { onOpenRecord(item) },
                                onDelete = { onDeleteRecord(item.id) }
                            )
                        }
                    }
                }
            }
        }

        // Single persistent DMT WebView Bridge: hidden when inactive, full-screen interactive modal when needed
        val modalModifier = if (state.showLivePortalModal) {
            Modifier.fillMaxSize()
        } else {
            Modifier
                .size(1.dp)
                .alpha(0f)
        }

        Surface(
            modifier = modalModifier,
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .let {
                        if (state.showLivePortalModal) {
                            it.navigationBarsPadding()
                        } else {
                            it
                        }
                    }
            ) {
                if (state.showLivePortalModal) {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = if (lang == AppLanguage.SI) "සජීවී DMT වෙබ් පිටුව" else "Live DMT eServices Portal",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = currentPortalUrl,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = { onSetLivePortalModal(false) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Close Live Portal")
                            }
                        },
                        actions = {
                            IconButton(onClick = { portalWebView?.reload() }) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Reload DMT Portal")
                            }
                        }
                    )
                    if (isPortalLoading) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }

                if (portalWebView != null) {
                    AndroidView(
                        factory = {
                            portalWebView.apply {
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean = false

                                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                        isPortalLoading = true
                                        if (!url.isNullOrBlank()) currentPortalUrl = url
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        isPortalLoading = false
                                        if (!url.isNullOrBlank()) currentPortalUrl = url
                                        WebViewCookieConfig.flushCookies()
                                        inspectPortalDom(retryCaptchaDelayMs = 700L)
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?
                                    ) {
                                        if (request?.isForMainFrame == true) {
                                            isPortalLoading = false
                                            onDmtPageError(
                                                error?.description?.toString()
                                                    ?: "Unable to connect to eservices.motortraffic.gov.lk"
                                            )
                                        }
                                    }
                                }
                                loadUrl(WebViewCookieConfig.DMT_LIMITED_INFO_URL)
                            }
                        },
                        update = { view ->
                            view.visibility = if (state.showLivePortalModal) {
                                android.view.View.VISIBLE
                            } else {
                                android.view.View.INVISIBLE
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun PortalStatusBanner(
    language: AppLanguage,
    accountEmail: String,
    portalFormState: PortalFormState,
    isLoading: Boolean,
    onRetry: () -> Unit,
    onOpenLiveModal: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (portalFormState is PortalFormState.Ready) {
                            Icons.Filled.VerifiedUser
                        } else {
                            Icons.Filled.AccountCircle
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    val statusTitle = when {
                        isLoading || portalFormState is PortalFormState.Loading ->
                            if (language == AppLanguage.SI) "DMT පද්ධතිය සම්බන්ධ වෙමින්..." else "Connecting to DMT Portal..."
                        portalFormState is PortalFormState.Ready ->
                            if (language == AppLanguage.SI) "DMT පෝරමය සූදානම්" else "DMT Portal Connected"
                        portalFormState is PortalFormState.RequiresPortalLogin ->
                            if (language == AppLanguage.SI) "DMT Google පිවිසුම අවශ්‍යයි" else "Portal Google Sign-In Required"
                        portalFormState is PortalFormState.Error ->
                            if (language == AppLanguage.SI) "සම්බන්ධතා දෝෂයකි" else "Portal Connection Notice"
                        else -> "DMT Portal"
                    }
                    Text(
                        text = statusTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val subtitle = when (portalFormState) {
                        is PortalFormState.Error -> portalFormState.message
                        else -> accountEmail.ifBlank { "Google Web Session Active" }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (portalFormState is PortalFormState.RequiresPortalLogin) {
                TextButton(onClick = onOpenLiveModal) {
                    Text(if (language == AppLanguage.SI) "පිවිසෙන්න" else "Sign In")
                }
            } else {
                IconButton(onClick = onRetry) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Reload DMT session"
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProvinceDropdownField(
    selectedProvince: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selectedProvince.ifBlank { options.firstOrNull().orEmpty() },
            onValueChange = {},
            readOnly = true,
            label = { Text("Province") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun CaptchaSection(
    language: AppLanguage,
    captchaBase64: String?,
    captchaInput: String,
    onCaptchaChange: (String) -> Unit,
    onRefreshCaptcha: () -> Unit,
    onDone: () -> Unit
) {
    val captchaBitmap = rememberDecodedCaptchaBitmap(captchaBase64)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    if (captchaBitmap != null) {
                        Image(
                            bitmap = captchaBitmap.asImageBitmap(),
                            contentDescription = "DMT Security Captcha",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                        )
                    } else {
                        Text(
                            text = if (language == AppLanguage.SI) "Captcha පූරණය වෙමින්..." else "Loading captcha...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MidnightNavy
                        )
                    }
                }
            }

            Spacer(Modifier.width(10.dp))

            IconButton(
                onClick = onRefreshCaptcha,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Refresh Captcha"
                )
            }
        }

        OutlinedTextField(
            value = captchaInput,
            onValueChange = onCaptchaChange,
            label = { Text(AppStrings.captchaLabel(language)) },
            placeholder = { Text(stringResource(R.string.captcha_hint)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("captcha_input")
        )
    }
}

@Composable
private fun EmptyHistoryCard(language: AppLanguage) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_lookup_empty),
                contentDescription = stringResource(R.string.empty_lookup_desc),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .height(140.dp)
                    .fillMaxWidth(0.75f)
                    .clip(RoundedCornerShape(16.dp))
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = AppStrings.noRecentLookups(language),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HistoryVehicleCard(
    record: VehicleInfoRecord,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("history_card_${record.registrationNumber}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFFEF3C7),
                        border = BorderStroke(1.dp, MidnightNavy)
                    ) {
                        Text(
                            text = record.registrationNumber,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = MidnightNavy,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (record.yearOfManufacture.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = record.yearOfManufacture,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                val makeModel = listOf(record.make, record.model)
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                    .ifBlank { record.vehicleClass.ifBlank { "DMT Vehicle Record" } }
                Text(
                    text = makeModel,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (record.chassisNumber.isNotBlank()) {
                    Text(
                        text = "Chassis: ${record.chassisNumber}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Delete record",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
