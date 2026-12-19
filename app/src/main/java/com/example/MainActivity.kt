package com.example

import android.accounts.AccountManager
import android.annotation.SuppressLint
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Base64
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

class MainActivity : ComponentActivity() {

    private lateinit var webView: WebView
    private var fileChooserCallback: ValueCallback<Array<Uri>>? = null
    private var statusBarHeightDp: Int = 44

    private var wakeLock: PowerManager.WakeLock? = null
    private val restTimerHandler = Handler(Looper.getMainLooper())
    private var restTimerRunnable: Runnable? = null

    private val filePickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (fileChooserCallback != null) {
            val uris = WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
            fileChooserCallback?.onReceiveValue(uris)
            fileChooserCallback = null
        }
    }

    val googleAccountPickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val accountName = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
            if (!accountName.isNullOrEmpty()) {
                val displayName = accountName.substringBefore("@")
                    .replace(".", " ")
                    .split(" ")
                    .joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }

                val safeEmail = JSONObject.quote(accountName)
                val safeName = JSONObject.quote(displayName)
                val script = "if (typeof window.onNativeGoogleAccountSelected === 'function') { window.onNativeGoogleAccountSelected($safeEmail, $safeName); }"
                webView.evaluateJavascript(script, null)
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. Force 120Hz High Refresh Rate on Supported Screens
        enableHighRefreshRate()

        // 2. Edge-to-Edge Configuration
        enableEdgeToEdge()

        // 3. Setup Notification Channel for Rest Timer
        createNotificationChannel()

        // 4. Clean up any stale or unsigned variations seeds from system WebView
        try {
            val webviewDir = File(applicationInfo.dataDir, "app_webview")
            if (webviewDir.exists()) {
                File(webviewDir, "variations_seed").delete()
                File(webviewDir, "variations_seed_new").delete()
                File(webviewDir, "variations_stamp").delete()
            }
        } catch (_: Exception) {}

        webView = WebView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.parseColor("#090B10"))
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
            isNestedScrollingEnabled = false

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                mediaPlaybackRequiresUserGesture = false
                allowFileAccess = true
                allowContentAccess = true
                useWideViewPort = true
                loadWithOverviewMode = true
                cacheMode = WebSettings.LOAD_DEFAULT
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    safeBrowsingEnabled = false
                }
            }

            setLayerType(View.LAYER_TYPE_HARDWARE, null)

            webChromeClient = object : WebChromeClient() {
                override fun onConsoleMessage(consoleMessage: android.webkit.ConsoleMessage?): Boolean {
                    android.util.Log.d("RepItConsole", "${consoleMessage?.message()} -- line ${consoleMessage?.lineNumber()} of ${consoleMessage?.sourceId()}")
                    return true
                }

                override fun onShowFileChooser(
                    webView: WebView?,
                    filePathCallback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?
                ): Boolean {
                    fileChooserCallback?.onReceiveValue(null)
                    fileChooserCallback = filePathCallback

                    val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                        type = "*/*"
                        putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "video/*"))
                        addCategory(Intent.CATEGORY_OPENABLE)
                    }

                    return try {
                        filePickerLauncher.launch(Intent.createChooser(intent, "Select Photo or Video"))
                        true
                    } catch (e: Exception) {
                        fileChooserCallback = null
                        false
                    }
                }
            }

            webViewClient = object : WebViewClient() {
                override fun onRenderProcessGone(
                    view: WebView?,
                    detail: android.webkit.RenderProcessGoneDetail?
                ): Boolean {
                    android.util.Log.w("RepItWebView", "Renderer process gone; didCrash=${detail?.didCrash()}")
                    return true
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val url = request?.url?.toString() ?: return false
                    if (url.startsWith("file:///android_asset/")) {
                        return false
                    }
                    return try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                        startActivity(intent)
                        true
                    } catch (e: Exception) {
                        false
                    }
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: android.webkit.WebResourceError?
                ) {
                    super.onReceivedError(view, request, error)
                    val failingUrl = request?.url?.toString() ?: ""
                    android.util.Log.w("RepItWebView", "Resource load note on: $failingUrl, error: ${error?.description}")
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    injectStatusBarInset()
                }
            }

            addJavascriptInterface(AndroidNativeBridge(this@MainActivity, this), "AndroidBridge")
        }

        setContentView(webView)

        // Measure Status Bar Inset and pass dynamically to web content
        ViewCompat.setOnApplyWindowInsetsListener(webView) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val density = resources.displayMetrics.density
            val topDp = (systemBars.top / density).toInt()
            statusBarHeightDp = if (topDp > 0) topDp else 44
            injectStatusBarInset()
            insets
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val script = """
                    (function() {
                        var modalOverlay = document.getElementById('global-modal-overlay');
                        if (modalOverlay && !modalOverlay.classList.contains('hidden')) {
                            closeModal();
                            return 'handled';
                        }
                        var flexStudio = document.getElementById('flex-studio-overlay');
                        if (flexStudio && !flexStudio.classList.contains('hidden')) {
                            closeFlexStudio();
                            return 'handled';
                        }
                        var summaryOverlay = document.getElementById('workout-summary-overlay');
                        if (summaryOverlay && !summaryOverlay.classList.contains('hidden')) {
                            closeWorkoutVictorySummaryOverlay();
                            return 'handled';
                        }
                        if (typeof restState !== 'undefined' && restState.active && !restState.minimized) {
                            minimizeRestTimerModal();
                            return 'handled';
                        }
                        if (typeof state !== 'undefined' && state.activeWorkout && !state.activeWorkout.isPaused && state.activeTab === 'workout') {
                            openActiveWorkoutGuardModal('dashboard');
                            return 'handled';
                        }
                        if (typeof state !== 'undefined' && state.activeTab !== 'dashboard') {
                            switchTab('dashboard', true);
                            return 'handled';
                        }
                        return 'exit';
                    })()
                """.trimIndent()

                webView.evaluateJavascript(script) { result ->
                    val cleaned = result?.replace("\"", "") ?: "exit"
                    if (cleaned == "exit") {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                        isEnabled = true
                    }
                }
            }
        })

        webView.loadUrl("file:///android_asset/index.html")
    }

    private fun enableHighRefreshRate() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val display = display
                val modes = display?.supportedModes ?: emptyArray()
                val maxMode = modes.maxByOrNull { it.refreshRate }
                if (maxMode != null && maxMode.refreshRate > 60f) {
                    window.attributes = window.attributes.apply {
                        preferredDisplayModeId = maxMode.modeId
                    }
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                @Suppress("DEPRECATION")
                val display = windowManager.defaultDisplay
                val modes = display?.supportedModes ?: emptyArray()
                val maxMode = modes.maxByOrNull { it.refreshRate }
                if (maxMode != null && maxMode.refreshRate > 60f) {
                    val params = window.attributes
                    params.preferredDisplayModeId = maxMode.modeId
                    window.attributes = params
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                val params = window.attributes
                params.preferredRefreshRate = 120f
                window.attributes = params
            }
        } catch (e: Exception) {
            // Gracefully ignore if display mode cannot be adjusted
        }
    }

    private fun injectStatusBarInset() {
        if (!::webView.isInitialized) return
        val safeHeight = if (statusBarHeightDp > 0) statusBarHeightDp else 44
        val script = "document.documentElement.style.setProperty('--status-bar-height', '${safeHeight}px');"
        webView.evaluateJavascript(script, null)
    }

    override fun onResume() {
        super.onResume()
        enableHighRefreshRate()
        webView.onResume()
    }

    override fun onPause() {
        super.onPause()
        webView.onPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        cancelRestTimer()
        fileChooserCallback = null
        webView.destroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "repit_rest_timer",
                "Rest Timer Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when your rest interval completes"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 450, 150, 450, 150, 500)
            }
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            notificationManager?.createNotificationChannel(channel)
        }
    }

    fun scheduleRestTimer(seconds: Long, soundType: String) {
        cancelRestTimer()
        try {
            val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
            wakeLock = powerManager?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RepIt:RestTimerWakeLock")
            wakeLock?.acquire((seconds + 15) * 1000L)
        } catch (_: Exception) {}

        val r = Runnable {
            triggerRestCompleted(soundType)
        }
        restTimerRunnable = r
        restTimerHandler.postDelayed(r, seconds * 1000L)
    }

    fun cancelRestTimer() {
        restTimerRunnable?.let { restTimerHandler.removeCallbacks(it) }
        restTimerRunnable = null
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {}
        wakeLock = null
    }

    fun triggerRestCompleted(soundType: String) {
        cancelRestTimer()
        triggerRestVibration()
        showRestNotification()
        runOnUiThread {
            val safeSound = JSONObject.quote(soundType)
            webView.evaluateJavascript(
                "if (typeof window.onNativeRestTimerFinished === 'function') { window.onNativeRestTimerFinished($safeSound); } else if (typeof window.playSelectedRestSound === 'function') { window.playSelectedRestSound($safeSound); }",
                null
            )
        }
    }

    fun playRestCompleteSound(soundType: String) {
        runOnUiThread {
            val safeSound = JSONObject.quote(soundType)
            webView.evaluateJavascript(
                "if (typeof window.playSelectedRestSound === 'function') { window.playSelectedRestSound($safeSound); }",
                null
            )
        }
    }

    fun triggerRestVibration() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (vibrator.hasVibrator()) {
                val timings = longArrayOf(0, 450, 150, 450, 150, 500)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(timings, -1)
                }
            }
        } catch (_: Exception) {}
    }

    fun showRestNotification() {
        try {
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val builder = NotificationCompat.Builder(this, "repit_rest_timer")
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("REST TIME COMPLETE!")
                .setContentText("Time to lift! Next set is ready.")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
            notificationManager.notify(1001, builder.build())
        } catch (_: Exception) {}
    }

    class AndroidNativeBridge(private val context: Context, private val webView: WebView) {

        @JavascriptInterface
        fun isNative(): Boolean = true

        @JavascriptInterface
        fun launchGoogleAccountPicker() {
            (context as? Activity)?.runOnUiThread {
                try {
                    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        AccountManager.newChooseAccountIntent(
                            null,
                            null,
                            arrayOf("com.google"),
                            null,
                            null,
                            null,
                            null
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        AccountManager.newChooseAccountIntent(
                            null,
                            null,
                            arrayOf("com.google"),
                            false,
                            null,
                            null,
                            null,
                            null
                        )
                    }
                    (context as? MainActivity)?.googleAccountPickerLauncher?.launch(intent)
                } catch (e: Exception) {
                    val safeMsg = JSONObject.quote(e.message ?: "Error")
                    webView.evaluateJavascript("if (typeof window.onNativeAccountPickerFailed === 'function') { window.onNativeAccountPickerFailed($safeMsg); }", null)
                }
            }
        }

        @JavascriptInterface
        fun vibrate(patternJson: String) {
            try {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                    manager?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                } ?: return

                if (!vibrator.hasVibrator()) return

                if (patternJson.startsWith("[")) {
                    val jsonArray = JSONArray(patternJson)
                    val timings = LongArray(jsonArray.length())
                    for (i in 0 until jsonArray.length()) {
                        timings[i] = jsonArray.getLong(i)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(timings, -1)
                    }
                } else {
                    val duration = patternJson.toLongOrNull() ?: 25L
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(duration)
                    }
                }
            } catch (e: Exception) {
                // Ignore vibration failure gracefully
            }
        }

        @JavascriptInterface
        fun shareText(title: String, text: String) {
            (context as? Activity)?.runOnUiThread {
                try {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, title)
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    val chooser = Intent.createChooser(intent, title).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(chooser)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        @JavascriptInterface
        fun shareImage(base64Data: String, filename: String, title: String) {
            (context as? Activity)?.runOnUiThread {
                try {
                    val cleanBase64 = if (base64Data.contains(",")) {
                        base64Data.substringAfter(",")
                    } else {
                        base64Data
                    }
                    val imageBytes = Base64.decode(cleanBase64, Base64.DEFAULT)

                    val imagesDir = File(context.cacheDir, "images").apply { mkdirs() }
                    val baseName = File(filename).name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                    val safeFileName = if (baseName.isBlank() || baseName == "." || baseName == "..") {
                        "repit_story_${System.currentTimeMillis()}.png"
                    } else if (baseName.endsWith(".png", ignoreCase = true)) {
                        baseName
                    } else {
                        "${baseName}.png"
                    }
                    val imageFile = File(imagesDir, safeFileName).canonicalFile
                    val allowedPrefix = imagesDir.canonicalFile.path + File.separator
                    if (!imageFile.path.startsWith(allowedPrefix)) {
                        return@runOnUiThread
                    }

                    FileOutputStream(imageFile).use { out ->
                        out.write(imageBytes)
                        out.flush()
                    }

                    val contentUri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        imageFile
                    )

                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, contentUri)
                        putExtra(Intent.EXTRA_SUBJECT, title)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }

                    val chooser = Intent.createChooser(shareIntent, title).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }

                    context.startActivity(chooser)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        @JavascriptInterface
        fun scheduleRestTimer(seconds: Long, soundType: String) {
            (context as? Activity)?.runOnUiThread {
                (context as? MainActivity)?.scheduleRestTimer(seconds, soundType)
            }
        }

        @JavascriptInterface
        fun cancelRestTimer() {
            (context as? Activity)?.runOnUiThread {
                (context as? MainActivity)?.cancelRestTimer()
            }
        }

        @JavascriptInterface
        fun playRestCompleteSound(soundType: String) {
            (context as? Activity)?.runOnUiThread {
                (context as? MainActivity)?.playRestCompleteSound(soundType)
            }
        }
    }
}
