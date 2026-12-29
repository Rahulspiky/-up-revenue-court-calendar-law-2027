package `in`.varanasi.commissionercourt.calendar2027

import android.accounts.Account
import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.google.android.gms.tasks.Tasks
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.print.PrintAttributes
import android.print.PrintManager
import android.Manifest
import android.content.pm.PackageManager
import android.provider.AlarmClock
import android.provider.Settings
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import android.util.Base64
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import kotlin.math.abs
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.lifecycleScope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    companion object {
        private const val HOME_URL = "file:///android_asset/index.html"
        private const val VAAD_PARTY_URL = "https://vaad.up.gov.in/Search_Party_Wise.aspx"
        private const val ECOURTS_DIST_URL = "https://ecourts.gov.in/ecourts2.0/?p=dist_court"
        private const val PREFS_PRIVACY = "rajaswa_privacy_prefs"
        private const val KEY_APP_LOCK = "app_lock_enabled"
        private const val KEY_SCREEN_SHIELD = "screen_shield_enabled"
        private const val KEY_GOOGLE_EMAIL = "google_user_email"
        private const val KEY_GOOGLE_NAME = "google_user_name"
        private const val KEY_LAST_CLOUD_SYNC = "last_cloud_sync"
        private const val CLOUD_BACKUP_FILENAME = "rajaswa_mitra_cloud_vault.json"
        private const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    }

    private var webView: WebView? = null
    @Volatile private var currentWebUrl: String = HOME_URL
    private fun isOnLocalApp(): Boolean = currentWebUrl.startsWith("file:///android_asset/")
    private fun isOnWhatsAppWeb(): Boolean = currentWebUrl.startsWith("https://web.whatsapp.com")
    private var isLandscapeForced = false
    private var clearHistoryOnNextLoad = false

    private var activeSyncCaseId: String? = null
    private var activeSyncCaseNo: String = ""
    private var activeSyncParty: String = ""
    private var pendingSyncJson: String? = null

    private var activeDownloadId: Long = -1L
    private var pendingApkFile: File? = null
    private var awaitingInstallPermission = false
    private var downloadReceiver: BroadcastReceiver? = null
    private var lastPausedAtMs: Long = 0L
    private var pendingCloudAction: ((String) -> Unit)? = null
    private var pendingNotifAction: (() -> Unit)? = null
    private var pendingScanPhotoUri: Uri? = null

    private val scanCameraLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = pendingScanPhotoUri
        pendingScanPhotoUri = null
        if (ok && uri != null) {
            runPaperDiaryOcr(uri)
        } else {
            Toast.makeText(this, "Diary photo capture cancelled.", Toast.LENGTH_SHORT).show()
        }
    }

    private val scanGalleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            runPaperDiaryOcr(uri)
        }
    }

    private fun launchPaperDiaryCamera() {
        try {
            val scanFile = File(cacheDir, "paper_diary_scan.jpg")
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", scanFile)
            pendingScanPhotoUri = uri
            scanCameraLauncher.launch(uri)
        } catch (e: Exception) {
            Toast.makeText(this, "Could not open camera: ${e.localizedMessage ?: "Use Gallery instead"}", Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Reconstructs true horizontal table rows from ML Kit Text.Line bounding boxes
     * so multi-column court cause list PDFs & paper diary tables keep Sr. No.,
     * Case No., Party Names, and Advocate Names aligned on the same row.
     */
    private fun extractTableAwareText(visionText: Text): String {
        data class LineItem(val text: String, val left: Int, val yCenter: Float, val height: Int)
        val items = mutableListOf<LineItem>()
        for (block in visionText.textBlocks) {
            for (line in block.lines) {
                val t = line.text.trim()
                val box = line.boundingBox
                if (t.isNotEmpty() && box != null) {
                    val yc = (box.top + box.bottom) / 2f
                    val h = (box.bottom - box.top).coerceAtLeast(10)
                    items.add(LineItem(t, box.left, yc, h))
                }
            }
        }
        if (items.isEmpty()) return visionText.text.trim()

        items.sortWith(compareBy<LineItem> { it.yCenter }.thenBy { it.left })

        data class RowCluster(val cells: MutableList<LineItem>, var avgY: Float, var avgH: Float)
        val rows = mutableListOf<RowCluster>()
        for (it in items) {
            var placed = false
            for (r in rows.asReversed()) {
                val tol = maxOf(14f, r.avgH * 0.65f)
                if (abs(it.yCenter - r.avgY) <= tol) {
                    r.cells.add(it)
                    val n = r.cells.size
                    r.avgY = ((r.avgY * (n - 1)) + it.yCenter) / n
                    r.avgH = ((r.avgH * (n - 1)) + it.height) / n
                    placed = true
                    break
                }
                if (it.yCenter - r.avgY > tol * 2.5f) break
            }
            if (!placed) {
                rows.add(RowCluster(mutableListOf(it), it.yCenter, it.height.toFloat()))
            }
        }

        val sb = StringBuilder()
        for (r in rows) {
            r.cells.sortBy { it.left }
            val lineStr = r.cells.joinToString(" | ") { it.text }
            if (lineStr.isNotBlank()) {
                sb.append(lineStr).append("\n")
            }
        }
        return sb.toString().trim()
    }

    private fun runPaperDiaryOcr(uri: Uri) {
        Toast.makeText(this, "Reading paper diary page offline (Hindi + English)...", Toast.LENGTH_SHORT).show()
        try {
            val image = InputImage.fromFilePath(this, uri)
            val devaRecognizer = TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())
            devaRecognizer.process(image)
                .addOnSuccessListener { result ->
                    val text = extractTableAwareText(result)
                    if (text.isNotEmpty()) {
                        deliverOcrTextToWeb(text)
                    } else {
                        val latinRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                        latinRecognizer.process(image)
                            .addOnSuccessListener { latRes ->
                                deliverOcrTextToWeb(extractTableAwareText(latRes))
                            }
                            .addOnFailureListener {
                                Toast.makeText(this, "Could not read text from image. Try a clearer photo.", Toast.LENGTH_LONG).show()
                            }
                    }
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "OCR failed: ${e.localizedMessage ?: "Try a clearer photo"}", Toast.LENGTH_LONG).show()
                }
        } catch (e: Exception) {
            Toast.makeText(this, "Could not open image: ${e.localizedMessage ?: "Error"}", Toast.LENGTH_LONG).show()
        }
    }

    private fun deliverOcrTextToWeb(rawText: String) {
        if (rawText.isBlank()) {
            Toast.makeText(this, "No readable text detected. Try better lighting or closer photo.", Toast.LENGTH_LONG).show()
            return
        }
        val b64 = Base64.encodeToString(rawText.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        runOnUiThread {
            webView?.evaluateJavascript(
                "window.onPaperDiaryOcrBase64 && window.onPaperDiaryOcrBase64('$b64');",
                null
            )
        }
    }

    private var pendingWhatsAppShareJson: String? = null
    private var pendingWhatsAppAutoAi: Boolean = false
    private var waBroadcastReceiver: BroadcastReceiver? = null

    private var pendingOcrTarget: String = "wa"

    private val pickCauseListPdfLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val lbl = if (pendingOcrTarget == "draft") "Lower Court Order PDF" else "Cause List PDF"
            extractTextFromPdfCauseList(uri, lbl)
        } else {
            pendingOcrTarget = "wa"
        }
    }

    private val pickCourtOrderImagesLauncher = registerForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (!uris.isNullOrEmpty()) {
            val lbl = if (pendingOcrTarget == "draft") "Lower Court Order Photo" else "Cause List Photo"
            extractTextFromSharedImages(uris, lbl)
        } else {
            pendingOcrTarget = "wa"
        }
    }

    private fun registerWhatsAppInboxReceiver() {
        waBroadcastReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                runOnUiThread {
                    webView?.evaluateJavascript(
                        "window.onWhatsAppInboxUpdated && window.onWhatsAppInboxUpdated();",
                        null
                    )
                }
            }
        }
        val filter = IntentFilter(WhatsAppCauseListListener.ACTION_WA_CAUSELIST_CAPTURED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(waBroadcastReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(waBroadcastReceiver, filter)
        }
    }

    private fun handleIncomingShareIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action ?: return
        val mime = intent.type ?: ""
        when (action) {
            Intent.ACTION_SEND -> {
                when {
                    mime.startsWith("text/") -> {
                        val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
                        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)?.trim().orEmpty()
                        if (sharedText.isNotEmpty()) {
                            deliverWhatsAppCauseListToWeb(
                                source = "WhatsApp Share (Text)",
                                title = subject.ifEmpty { "Shared Cause List" },
                                rawText = sharedText
                            )
                        }
                    }
                    mime == "application/pdf" || mime.endsWith("/pdf") -> {
                        @Suppress("DEPRECATION")
                        val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                        } else {
                            intent.getParcelableExtra(Intent.EXTRA_STREAM)
                        }
                        if (uri != null) {
                            extractTextFromPdfCauseList(uri, "WhatsApp Share (PDF)")
                        }
                    }
                    mime.startsWith("image/") -> {
                        @Suppress("DEPRECATION")
                        val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                        } else {
                            intent.getParcelableExtra(Intent.EXTRA_STREAM)
                        }
                        if (uri != null) {
                            extractTextFromSharedImages(listOf(uri), "WhatsApp Share (Photo)")
                        }
                    }
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                if (mime.startsWith("image/")) {
                    @Suppress("DEPRECATION")
                    val uris = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                    } else {
                        intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
                    }
                    if (!uris.isNullOrEmpty()) {
                        extractTextFromSharedImages(uris.take(10), "WhatsApp Share (${uris.size} Photos)")
                    }
                }
            }
        }
    }

    private fun extractTextFromSharedImages(uris: List<Uri>, sourceLabel: String) {
        Toast.makeText(this, "Reading Cause List image(s) offline (Hindi + English)...", Toast.LENGTH_SHORT).show()
        lifecycleScope.launch(Dispatchers.IO) {
            val sb = StringBuilder()
            val devaRecognizer = TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())
            val latinRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            try {
                for ((idx, uri) in uris.withIndex()) {
                    try {
                        val image = InputImage.fromFilePath(this@MainActivity, uri)
                        var txt = extractTableAwareText(Tasks.await(devaRecognizer.process(image)))
                        if (txt.isEmpty()) {
                            txt = extractTableAwareText(Tasks.await(latinRecognizer.process(image)))
                        }
                        if (txt.isNotEmpty()) {
                            if (uris.size > 1) sb.append("--- Page ${idx + 1} ---\n")
                            sb.append(txt).append("\n")
                        }
                    } catch (_: Exception) {
                    }
                }
            } finally {
                try { devaRecognizer.close() } catch (_: Exception) {}
                try { latinRecognizer.close() } catch (_: Exception) {}
            }
            val resultText = sb.toString().trim()
            withContext(Dispatchers.Main) {
                if (resultText.isNotEmpty()) {
                    deliverWhatsAppCauseListToWeb(sourceLabel, "WhatsApp Cause List", resultText)
                } else {
                    pendingOcrTarget = "wa"
                    Toast.makeText(this@MainActivity, "Could not read text from selected image(s).", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun extractTextFromPdfCauseList(uri: Uri, sourceLabel: String) {
        Toast.makeText(this, "Reading Cause List PDF offline (Hindi + English)...", Toast.LENGTH_LONG).show()
        lifecycleScope.launch(Dispatchers.IO) {
            val tmpPdf = File(cacheDir, "shared_causelist_${System.currentTimeMillis()}.pdf")
            val sb = StringBuilder()
            val devaRecognizer = TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())
            val latinRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            var pfd: ParcelFileDescriptor? = null
            var renderer: PdfRenderer? = null
            try {
                contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tmpPdf).use { output -> input.copyTo(output) }
                }
                pfd = ParcelFileDescriptor.open(tmpPdf, ParcelFileDescriptor.MODE_READ_ONLY)
                renderer = PdfRenderer(pfd)
                val maxPages = minOf(renderer.pageCount, 12)
                for (i in 0 until maxPages) {
                    val page = renderer.openPage(i)
                    try {
                        val scale = 2
                        val w = (page.width * scale).coerceIn(600, 2200)
                        val h = (page.height * scale).coerceIn(800, 3200)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        try {
                            val canvas = Canvas(bmp)
                            canvas.drawColor(AndroidColor.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val inputImg = InputImage.fromBitmap(bmp, 0)
                            var txt = extractTableAwareText(Tasks.await(devaRecognizer.process(inputImg)))
                            if (txt.isEmpty()) {
                                txt = extractTableAwareText(Tasks.await(latinRecognizer.process(inputImg)))
                            }
                            if (txt.isNotEmpty()) {
                                sb.append("--- Page ${i + 1} ---\n").append(txt).append("\n")
                            }
                        } finally {
                            bmp.recycle()
                        }
                    } finally {
                        page.close()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, "Could not read PDF: ${e.localizedMessage ?: "Unsupported file"}", Toast.LENGTH_LONG).show()
                }
            } finally {
                try { renderer?.close() } catch (_: Exception) {}
                try { pfd?.close() } catch (_: Exception) {}
                try { tmpPdf.delete() } catch (_: Exception) {}
                try { devaRecognizer.close() } catch (_: Exception) {}
                try { latinRecognizer.close() } catch (_: Exception) {}
            }
            val resultText = sb.toString().trim()
            withContext(Dispatchers.Main) {
                if (resultText.isNotEmpty()) {
                    deliverWhatsAppCauseListToWeb(sourceLabel, "Cause List PDF", resultText)
                } else {
                    pendingOcrTarget = "wa"
                    Toast.makeText(this@MainActivity, "No readable text found in PDF.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun deliverWhatsAppCauseListToWeb(source: String, title: String, rawText: String) {
        val target = pendingOcrTarget
        pendingOcrTarget = "wa"
        if (target == "draft") {
            val payload = JSONObject().apply {
                put("source", source)
                put("title", title)
                put("text", rawText)
                put("receivedAt", SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH).format(Date()))
            }.toString()
            val b64 = Base64.encodeToString(payload.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            runOnUiThread {
                webView?.evaluateJavascript(
                    "window.onCourtOrderOcrBase64 && window.onCourtOrderOcrBase64('$b64');",
                    null
                )
                Toast.makeText(this@MainActivity, "Extracted Lower Court Order text!", Toast.LENGTH_SHORT).show()
            }
            return
        }
        val useAutoAi = pendingWhatsAppAutoAi
        pendingWhatsAppAutoAi = false
        val payload = JSONObject().apply {
            put("source", source)
            put("title", title)
            put("text", rawText)
            put("autoAi", useAutoAi)
            put("receivedAt", SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH).format(Date()))
        }.toString()
        pendingWhatsAppShareJson = payload
        val b64 = Base64.encodeToString(payload.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        runOnUiThread {
            val wv = webView
            val cur = wv?.url ?: ""
            if (wv != null && cur.startsWith("file:///android_asset/")) {
                wv.evaluateJavascript(
                    "window.onWhatsAppCauseListBase64 && window.onWhatsAppCauseListBase64('$b64');",
                    null
                )
            } else if (wv != null) {
                returnToHome()
            }
        }
    }

    private val notifPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val act = pendingNotifAction
        pendingNotifAction = null
        if (granted) {
            act?.invoke()
        } else {
            Toast.makeText(this, "Allow Notification permission to receive daily hearing reminders.", Toast.LENGTH_LONG).show()
            webView?.evaluateJavascript("window.refreshAlarmUI && window.refreshAlarmUI();", null)
        }
    }

    private fun ensureNotificationPermissionAndRun(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingNotifAction = action
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        action()
    }

    private val driveAuthLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            try {
                val authResult = Identity.getAuthorizationClient(this)
                    .getAuthorizationResultFromIntent(result.data)
                val token = authResult.accessToken
                val action = pendingCloudAction
                pendingCloudAction = null
                if (!token.isNullOrBlank() && action != null) {
                    action.invoke(token)
                } else {
                    notifyCloudStatus("Google Drive authorization returned no token.", true)
                }
            } catch (e: Exception) {
                pendingCloudAction = null
                notifyCloudStatus("Cloud authorization failed: ${e.localizedMessage ?: "Retry"}", true)
            }
        } else {
            pendingCloudAction = null
            notifyCloudStatus("Google Drive cloud backup permission cancelled.", true)
        }
    }

    // Jetpack Compose reactive UI state
    private var showExternalBar by mutableStateOf(false)
    private var portalTitle by mutableStateOf("Legal Portal")
    private var showCaptureDate by mutableStateOf(false)
    private var showWhatsAppCapture by mutableStateOf(false)
    private var defaultMobileUserAgent: String? = null
    private val DESKTOP_CHROME_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
    private var pageLoadProgress by mutableIntStateOf(0)
    private var showSplash by mutableStateOf(true)
    private var portalErrorUrl by mutableStateOf<String?>(null)
    private var isAppLocked by mutableStateOf(false)
    private var showLicenseDialog by mutableStateOf(false)
    private var isLicenseGateBlocking by mutableStateOf(false)
    private var licenseStatusState by mutableStateOf<LicenseValidationResult?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.parseColor("#0B172B")),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.parseColor("#0B172B"))
        )

        val prefs = getSharedPreferences(PREFS_PRIVACY, Context.MODE_PRIVATE)
        applyScreenShield(prefs.getBoolean(KEY_SCREEN_SHIELD, false))
        if (prefs.getBoolean(KEY_APP_LOCK, false)) {
            isAppLocked = true
        }

        val initialLicense = LicenseManager.getCurrentStatus(this)
        licenseStatusState = initialLicense
        if (!initialLicense.isAllowed) {
            isLicenseGateBlocking = true
            showLicenseDialog = true
        }

        registerApkDownloadReceiver()
        registerWhatsAppInboxReceiver()
        handleIncomingShareIntent(intent)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (isAppLocked) {
                    moveTaskToBack(true)
                    return
                }
                if (isLicenseGateBlocking) {
                    moveTaskToBack(true)
                    return
                }
                if (showLicenseDialog) {
                    showLicenseDialog = false
                    return
                }
                if (portalErrorUrl != null) {
                    portalErrorUrl = null
                    returnToHome()
                    return
                }
                val wv = webView
                if (wv == null) {
                    finish()
                    return
                }
                val cur = wv.url
                val isLocal = cur != null && cur.startsWith("file:///android_asset/")
                if (!isLocal) {
                    if (wv.canGoBack()) {
                        wv.goBack()
                    } else {
                        returnToHome()
                    }
                    return
                }
                if (wv.canGoBack()) {
                    wv.goBack()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        setContent {
            RajaswaMitraTheme {
                RajaswaMitraScreen()
            }
        }

        if (isAppLocked) {
            promptBiometricUnlock(onSuccess = { isAppLocked = false })
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingShareIntent(intent)
    }

    override fun onPause() {
        super.onPause()
        lastPausedAtMs = System.currentTimeMillis()
        try { CookieManager.getInstance().flush() } catch (_: Exception) {}
    }

    override fun onResume() {
        super.onResume()
        val prefs = getSharedPreferences(PREFS_PRIVACY, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_APP_LOCK, false) && !isAppLocked && lastPausedAtMs > 0L) {
            // Auto-relock after 15 seconds in background
            if (System.currentTimeMillis() - lastPausedAtMs > 15_000L) {
                isAppLocked = true
                promptBiometricUnlock(onSuccess = { isAppLocked = false })
            }
        }

        val apk = pendingApkFile
        if (awaitingInstallPermission && apk != null && apk.exists()) {
            awaitingInstallPermission = false
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || packageManager.canRequestPackageInstalls()) {
                installDownloadedApk(apk)
            } else {
                Toast.makeText(this, "Enable 'Allow from this source' for Rajaswa Mitra to install updates.", Toast.LENGTH_LONG).show()
            }
        }
        webView?.evaluateJavascript("window.onWhatsAppInboxUpdated && window.onWhatsAppInboxUpdated();", null)
    }

    private fun applyScreenShield(enabled: Boolean) {
        if (enabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    private fun launchGoogleSignIn() {
        val clientId = getString(R.string.google_web_client_id).trim()
        if (clientId.isEmpty()) {
            Toast.makeText(this, "Google Web Client ID is not configured.", Toast.LENGTH_LONG).show()
            return
        }
        val credentialManager = CredentialManager.create(this)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(false)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        lifecycleScope.launch {
            try {
                val result = credentialManager.getCredential(
                    context = this@MainActivity,
                    request = request
                )
                val cred = result.credential
                if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                    val email = googleCred.id
                    val name = googleCred.displayName ?: email.substringBefore("@")
                    getSharedPreferences(PREFS_PRIVACY, Context.MODE_PRIVATE).edit()
                        .putString(KEY_GOOGLE_EMAIL, email)
                        .putString(KEY_GOOGLE_NAME, name)
                        .commit()
                    Toast.makeText(this@MainActivity, "Signed in as $name — checking private Cloud Backup...", Toast.LENGTH_SHORT).show()
                    webView?.evaluateJavascript("window.refreshPrivacyUI && window.refreshPrivacyUI();", null)
                    triggerCloudRestore(interactive = true)
                } else {
                    Toast.makeText(this@MainActivity, "Unexpected credential type returned.", Toast.LENGTH_LONG).show()
                }
            } catch (_: GetCredentialCancellationException) {
                Toast.makeText(this@MainActivity, "Google Sign-In cancelled.", Toast.LENGTH_SHORT).show()
            } catch (_: NoCredentialException) {
                Toast.makeText(this@MainActivity, "No Google account available on this device.", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Google Sign-In failed: ${e.localizedMessage ?: "Check Google Play Services"}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun performGoogleSignOut() {
        getSharedPreferences(PREFS_PRIVACY, Context.MODE_PRIVATE).edit()
            .remove(KEY_GOOGLE_EMAIL)
            .remove(KEY_GOOGLE_NAME)
            .remove(KEY_LAST_CLOUD_SYNC)
            .commit()
        val credentialManager = CredentialManager.create(this)
        lifecycleScope.launch {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (_: Exception) {}
            Toast.makeText(this@MainActivity, "Signed out of Google account.", Toast.LENGTH_SHORT).show()
            webView?.evaluateJavascript("window.refreshPrivacyUI && window.refreshPrivacyUI();", null)
        }
    }


    private fun notifyCloudStatus(msg: String, isErr: Boolean) {
        val safeMsg = JSONObject.quote(msg)
        runOnUiThread {
            webView?.evaluateJavascript(
                "window.onCloudBackupStatus && window.onCloudBackupStatus($safeMsg, $isErr);",
                null
            )
            webView?.evaluateJavascript("window.refreshPrivacyUI && window.refreshPrivacyUI();", null)
        }
    }

    private fun authorizeDriveAndRun(interactive: Boolean, onToken: (String) -> Unit) {
        val email = getSharedPreferences(PREFS_PRIVACY, Context.MODE_PRIVATE)
            .getString(KEY_GOOGLE_EMAIL, "") ?: ""
        if (email.isEmpty()) {
            if (interactive) notifyCloudStatus("Sign in with Google first to use Cloud Backup.", true)
            return
        }
        val authReq = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DRIVE_APPDATA_SCOPE)))
            .setAccount(Account(email, "com.google"))
            .build()
        Identity.getAuthorizationClient(this)
            .authorize(authReq)
            .addOnSuccessListener { authResult ->
                if (authResult.hasResolution()) {
                    if (interactive) {
                        val pi = authResult.pendingIntent
                        if (pi != null) {
                            pendingCloudAction = onToken
                            try {
                                driveAuthLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                            } catch (_: Exception) {
                                pendingCloudAction = null
                                notifyCloudStatus("Could not open Google Drive backup consent.", true)
                            }
                        }
                    }
                } else {
                    val token = authResult.accessToken
                    if (!token.isNullOrBlank()) {
                        onToken(token)
                    } else if (interactive) {
                        notifyCloudStatus("Could not obtain Google Drive access token.", true)
                    }
                }
            }
            .addOnFailureListener { e ->
                if (interactive) {
                    notifyCloudStatus("Cloud backup unavailable: ${e.localizedMessage ?: "Enable Google Drive API"}", true)
                }
            }
    }

    private fun findCloudBackupFileId(accessToken: String): String? {
        val q = "name='$CLOUD_BACKUP_FILENAME' and trashed=false"
        val encodedQ = java.net.URLEncoder.encode(q, "UTF-8")
        val url = URL("https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=$encodedQ&fields=files(id,modifiedTime)&pageSize=1")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 15000
            setRequestProperty("Authorization", "Bearer $accessToken")
        }
        return try {
            if (conn.responseCode in 200..299) {
                val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                val files = JSONObject(body).optJSONArray("files")
                if (files != null && files.length() > 0) files.getJSONObject(0).optString("id", "").ifEmpty { null } else null
            } else null
        } finally {
            conn.disconnect()
        }
    }

    private fun uploadCloudBackup(payloadJson: String, interactive: Boolean) {
        authorizeDriveAndRun(interactive) { token ->
            lifecycleScope.launch {
                val result = withContext(Dispatchers.IO) {
                    try {
                        val existingId = findCloudBackupFileId(token)
                        val bytes = payloadJson.toByteArray(Charsets.UTF_8)
                        val conn: HttpURLConnection
                        if (existingId != null) {
                            val u = URL("https://www.googleapis.com/upload/drive/v3/files/$existingId?uploadType=media")
                            conn = (u.openConnection() as HttpURLConnection).apply {
                                requestMethod = "PATCH"
                                doOutput = true
                                connectTimeout = 20000
                                readTimeout = 20000
                                setRequestProperty("Authorization", "Bearer $token")
                                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                            }
                            conn.outputStream.use { it.write(bytes) }
                        } else {
                            val boundary = "rm_vault_boundary_920"
                            val meta = JSONObject().apply {
                                put("name", CLOUD_BACKUP_FILENAME)
                                put("parents", org.json.JSONArray().put("appDataFolder"))
                            }.toString()
                            val multipart = buildString {
                                append("--$boundary\r\n")
                                append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                                append(meta).append("\r\n")
                                append("--$boundary\r\n")
                                append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                                append(payloadJson).append("\r\n")
                                append("--$boundary--\r\n")
                            }.toByteArray(Charsets.UTF_8)
                            val u = URL("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart")
                            conn = (u.openConnection() as HttpURLConnection).apply {
                                requestMethod = "POST"
                                doOutput = true
                                connectTimeout = 20000
                                readTimeout = 20000
                                setRequestProperty("Authorization", "Bearer $token")
                                setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
                            }
                            conn.outputStream.use { it.write(multipart) }
                        }
                        val code = conn.responseCode
                        conn.disconnect()
                        if (code in 200..299) "OK" else "HTTP $code"
                    } catch (e: Exception) {
                        "ERR:${e.localizedMessage ?: "Network error"}"
                    }
                }
                if (result == "OK") {
                    val stamp = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
                    getSharedPreferences(PREFS_PRIVACY, Context.MODE_PRIVATE).edit()
                        .putString(KEY_LAST_CLOUD_SYNC, stamp)
                        .apply()
                    if (interactive) {
                        notifyCloudStatus("Backed up privately to your Google Drive ($stamp)", false)
                    } else {
                        runOnUiThread {
                            webView?.evaluateJavascript("window.refreshPrivacyUI && window.refreshPrivacyUI();", null)
                        }
                    }
                } else if (interactive) {
                    notifyCloudStatus("Cloud backup failed ($result). Ensure Google Drive API is enabled.", true)
                }
            }
        }
    }

    private fun triggerCloudRestore(interactive: Boolean) {
        authorizeDriveAndRun(interactive) { token ->
            lifecycleScope.launch {
                val downloaded = withContext(Dispatchers.IO) {
                    try {
                        val fileId = findCloudBackupFileId(token) ?: return@withContext "NONE"
                        val u = URL("https://www.googleapis.com/drive/v3/files/$fileId?alt=media")
                        val conn = (u.openConnection() as HttpURLConnection).apply {
                            requestMethod = "GET"
                            connectTimeout = 20000
                            readTimeout = 20000
                            setRequestProperty("Authorization", "Bearer $token")
                        }
                        try {
                            if (conn.responseCode in 200..299) {
                                BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
                            } else {
                                "ERR:HTTP ${conn.responseCode}"
                            }
                        } finally {
                            conn.disconnect()
                        }
                    } catch (e: Exception) {
                        "ERR:${e.localizedMessage ?: "Network error"}"
                    }
                }
                when {
                    downloaded == "NONE" -> {
                        // First time on this Google account — trigger JS to upload existing local diary
                        runOnUiThread {
                            webView?.evaluateJavascript("window.onCloudNoBackupYet && window.onCloudNoBackupYet();", null)
                        }
                    }
                    downloaded.startsWith("ERR:") -> {
                        if (interactive) notifyCloudStatus("Cloud restore failed (${downloaded.removePrefix("ERR:")}).", true)
                    }
                    else -> {
                        val stamp = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
                        getSharedPreferences(PREFS_PRIVACY, Context.MODE_PRIVATE).edit()
                            .putString(KEY_LAST_CLOUD_SYNC, stamp)
                            .apply()
                        val b64 = Base64.encodeToString(downloaded.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
                        runOnUiThread {
                            webView?.evaluateJavascript(
                                "window.onCloudBackupRestoredBase64 && window.onCloudBackupRestoredBase64('$b64');",
                                null
                            )
                            webView?.evaluateJavascript("window.refreshPrivacyUI && window.refreshPrivacyUI();", null)
                        }
                    }
                }
            }
        }
    }

    private fun promptBiometricUnlock(onSuccess: () -> Unit, onCancel: (() -> Unit)? = null) {
        try {
            val executor = ContextCompat.getMainExecutor(this)
            val biometricPrompt = BiometricPrompt(
                this,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        super.onAuthenticationSucceeded(result)
                        onSuccess()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        super.onAuthenticationError(errorCode, errString)
                        onCancel?.invoke()
                    }
                }
            )
            val promptInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                BiometricPrompt.PromptInfo.Builder()
                    .setTitle("Rajaswa Mitra Privacy Lock")
                    .setSubtitle("Verify Fingerprint, Face, or Device PIN")
                    .setAllowedAuthenticators(
                        BiometricManager.Authenticators.BIOMETRIC_WEAK or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL
                    )
                    .build()
            } else {
                @Suppress("DEPRECATION")
                BiometricPrompt.PromptInfo.Builder()
                    .setTitle("Rajaswa Mitra Privacy Lock")
                    .setSubtitle("Verify Fingerprint or Device PIN")
                    .setDeviceCredentialAllowed(true)
                    .build()
            }
            biometricPrompt.authenticate(promptInfo)
        } catch (_: Exception) {
            Toast.makeText(this, "Set a Fingerprint or Screen PIN in Android Settings first.", Toast.LENGTH_LONG).show()
            onCancel?.invoke()
        }
    }

    @Composable
    private fun RajaswaMitraTheme(content: @Composable () -> Unit) {
        val colorScheme = darkColorScheme(
            primary = Color(0xFFE5B84B),
            onPrimary = Color(0xFF0B172B),
            secondary = Color(0xFF10B981),
            background = Color(0xFF0B172B),
            surface = Color(0xFF122644),
            onSurface = Color.White
        )
        MaterialTheme(colorScheme = colorScheme, content = content)
    }

    @Composable
    private fun RajaswaMitraScreen() {
        LaunchedEffect(Unit) {
            kotlinx.coroutines.delay(5000L)
            showSplash = false
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0B172B))
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                AnimatedVisibility(
                    visible = showExternalBar,
                    enter = slideInVertically() + fadeIn(),
                    exit = slideOutVertically() + fadeOut()
                ) {
                    ExternalPortalTopBar()
                }

                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx -> createConfiguredWebView(ctx) }
                    )

                    val failedUrl = portalErrorUrl
                    if (failedUrl != null) {
                        PortalErrorOverlay(failedUrl)
                    }
                }
            }

            AnimatedVisibility(
                visible = showSplash && !isAppLocked,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                SplashOverlay()
            }

            AnimatedVisibility(
                visible = isAppLocked,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                PrivacyLockOverlay()
            }

            AnimatedVisibility(
                visible = showLicenseDialog && !isAppLocked,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                LicenseActivationOverlay()
            }
        }
    }

    @Composable
    private fun PrivacyLockOverlay() {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0B172B), Color(0xFF162D52), Color(0xFF0B172B))
                    )
                )
                .padding(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF122644))
                        .border(2.5.dp, Color(0xFFE5B84B), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "App Locked",
                        tint = Color(0xFFF6D986),
                        modifier = Modifier.size(40.dp)
                    )
                }
                Text(
                    text = "RAJASWA MITRA LOCKED",
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.4.sp
                )
                Text(
                    text = "Your Case Diary and advocate notes are protected by on-device biometric / PIN privacy lock.",
                    color = Color(0xFFCBD5E1),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                FilledTonalButton(
                    onClick = { promptBiometricUnlock(onSuccess = { isAppLocked = false }) },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color(0xFFE5B84B),
                        contentColor = Color(0xFF0B172B)
                    )
                ) {
                    Text("Unlock with Fingerprint / PIN", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
            }
        }
    }

    private fun openExternalCheckoutUrl(url: String) {
        try {
            val schemeParams = CustomTabColorSchemeParams.Builder()
                .setToolbarColor(AndroidColor.parseColor("#0F1E38"))
                .build()
            val customTabsIntent = CustomTabsIntent.Builder()
                .setDefaultColorSchemeParams(schemeParams)
                .setShowTitle(true)
                .build()
            customTabsIntent.launchUrl(this, Uri.parse(url))
        } catch (_: Exception) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (_: Exception) {
                Toast.makeText(this, "Could not open link on this device.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun copyDeviceIdToClipboard() {
        val deviceId = LicenseManager.getDeviceId(this)
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Rajaswa Mitra Device ID", deviceId))
        Toast.makeText(this, "Device ID copied: $deviceId", Toast.LENGTH_SHORT).show()
    }

    @Composable
    private fun LicenseActivationOverlay() {
        val currentStatus = licenseStatusState ?: LicenseManager.getCurrentStatus(this)
        val deviceId = remember { LicenseManager.getDeviceId(this) }
        var keyInput by remember { mutableStateOf("") }
        var feedbackMsg by remember { mutableStateOf<String?>(null) }
        var feedbackIsError by remember { mutableStateOf(false) }

        val badgeBg = when {
            currentStatus.isPaidLicenseActive -> Color(0xFF065F46)
            currentStatus.isGoodwillFreeMode -> Color(0xFF1E3A5F)
            else -> Color(0xFF7F1D1D)
        }
        val badgeText = when {
            currentStatus.isPaidLicenseActive -> Color(0xFFA7F3D0)
            currentStatus.isGoodwillFreeMode -> Color(0xFFF6D986)
            else -> Color(0xFFFECACA)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xF50B172B), Color(0xF513294B), Color(0xF50B172B))
                    )
                )
                .padding(18.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = Color(0xFF10223E),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.5.dp, Color(0x55E5B84B)),
                shadowElevation = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "RAJASWA MITRA — LICENSE & SUBSCRIPTION",
                        color = Color(0xFFF6D986),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.1.sp
                    )

                    Surface(
                        color = badgeBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = currentStatus.statusLabel,
                                color = badgeText,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = currentStatus.detailMessage,
                                color = Color(0xFFE2E8F0),
                                fontSize = 12.sp
                            )
                        }
                    }

                    Surface(
                        color = Color(0xFF0B172B),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ANDROID DEVICE ID",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = deviceId,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            FilledTonalButton(
                                onClick = { copyDeviceIdToClipboard() },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = Color(0x33E5B84B),
                                    contentColor = Color(0xFFF6D986)
                                )
                            ) {
                                Text("Copy ID", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { openExternalCheckoutUrl(LicenseManager.PAYMENT_CHECKOUT_URL) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color(0xFFE5B84B),
                                contentColor = Color(0xFF0B172B)
                            )
                        ) {
                            Text("Pay Online (UPI)", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = { openExternalCheckoutUrl(LicenseManager.buildWhatsAppRequestUrl(this@MainActivity)) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color(0xFF15803D),
                                contentColor = Color.White
                            )
                        ) {
                            Text("WhatsApp Key", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        }
                    }

                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = { keyInput = it },
                        label = { Text("Paste License Key (RM-PRO-...)", fontSize = 12.sp) },
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFE5B84B),
                            unfocusedBorderColor = Color(0x55CBD5E1),
                            focusedLabelColor = Color(0xFFF6D986),
                            unfocusedLabelColor = Color(0xFF94A3B8),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )

                    if (!feedbackMsg.isNullOrBlank()) {
                        Text(
                            text = feedbackMsg ?: "",
                            color = if (feedbackIsError) Color(0xFFFCA5A5) else Color(0xFF6EE7B7),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    FilledTonalButton(
                        onClick = {
                            val res = LicenseManager.activateLicenseKey(this@MainActivity, keyInput)
                            if (res.isPaidLicenseActive) {
                                licenseStatusState = res
                                isLicenseGateBlocking = false
                                feedbackIsError = false
                                feedbackMsg = "Activated: ${res.detailMessage}"
                                Toast.makeText(this@MainActivity, "License Activated!", Toast.LENGTH_LONG).show()
                                webView?.evaluateJavascript("window.refreshLicenseUI && window.refreshLicenseUI();", null)
                            } else {
                                feedbackIsError = true
                                feedbackMsg = res.detailMessage
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0xFF2563EB),
                            contentColor = Color.White
                        )
                    ) {
                        Text("Verify & Activate License Key", fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                    }

                    OutlinedButton(
                        onClick = {
                            if (isLicenseGateBlocking) {
                                finish()
                            } else {
                                showLicenseDialog = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0x55CBD5E1))
                    ) {
                        Text(
                            text = if (isLicenseGateBlocking) "Exit App" else "Close",
                            color = Color(0xFFE2E8F0),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun ExternalPortalTopBar() {
        Surface(
            color = Color(0xFF0F1E38),
            shadowElevation = 6.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = { returnToHome() },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.height(34.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0x26FFFFFF),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to App",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("App", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = portalTitle,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (showCaptureDate) {
                        FilledTonalButton(
                            onClick = { captureDateFromVaadPage() },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier.height(34.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color(0xFF059669),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Capture Date",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Capture Date", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }

                    if (showWhatsAppCapture) {
                        FilledTonalButton(
                            onClick = { captureCauseListFromWhatsAppWeb(sendToAi = false) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.height(34.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color(0xFF15803D),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Capture Cause List",
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Capture", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        FilledTonalButton(
                            onClick = { captureCauseListFromWhatsAppWeb(sendToAi = true) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.height(34.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color(0xFF4F46E5),
                                contentColor = Color.White
                            )
                        ) {
                            Text("✨ AI", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }

                    FilledTonalButton(
                        onClick = { webView?.zoomOut() },
                        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp),
                        modifier = Modifier.height(32.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0x26FFFFFF),
                            contentColor = Color.White
                        )
                    ) {
                        Text("−", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(modifier = Modifier.width(3.dp))
                    FilledTonalButton(
                        onClick = { webView?.zoomIn() },
                        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp),
                        modifier = Modifier.height(32.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0x26FFFFFF),
                            contentColor = Color.White
                        )
                    ) {
                        Text("+", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    FilledTonalButton(
                        onClick = { toggleOrientation() },
                        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp),
                        modifier = Modifier.height(32.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0x22E5B84B),
                            contentColor = Color(0xFFF6D986)
                        )
                    ) {
                        Text("Rotate", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }

                    IconButton(
                        onClick = {
                            portalErrorUrl = null
                            webView?.reload()
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reload",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                if (pageLoadProgress in 1..99) {
                    LinearProgressIndicator(
                        progress = { pageLoadProgress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = Color(0xFFE5B84B),
                        trackColor = Color(0xFF1E3A68)
                    )
                }
            }
        }
    }

    @Composable
    private fun PortalErrorOverlay(failedUrl: String) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0B172B))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Portal Could Not Be Reached",
                    color = Color(0xFFF6D986),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "The government server may be slow or your mobile network is offline. Your Calendar, Bare Acts, Limitation Calculator, and Case Diary still work 100% offline.",
                    color = Color(0xFFCBD5E1),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilledTonalButton(
                        onClick = {
                            portalErrorUrl = null
                            webView?.loadUrl(failedUrl)
                        },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0xFFE5B84B),
                            contentColor = Color(0xFF0B172B)
                        )
                    ) {
                        Text("Retry Portal", fontWeight = FontWeight.Bold)
                    }
                    FilledTonalButton(
                        onClick = {
                            portalErrorUrl = null
                            returnToHome()
                        },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0x26FFFFFF),
                            contentColor = Color.White
                        )
                    ) {
                        Text("Back to Offline App", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    @Composable
    private fun ScalesEmblem(modifier: Modifier = Modifier) {
        Canvas(modifier = modifier) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val gold = Color(0xFFE5B84B)
            val goldLight = Color(0xFFF6D986)
            val stroke = Stroke(width = w * 0.065f, cap = StrokeCap.Round)

            drawLine(gold, Offset(cx, h * 0.18f), Offset(cx, h * 0.82f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            drawLine(gold, Offset(w * 0.28f, h * 0.82f), Offset(w * 0.72f, h * 0.82f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            drawCircle(goldLight, radius = w * 0.075f, center = Offset(cx, h * 0.14f))

            val beamY = h * 0.28f
            drawLine(goldLight, Offset(w * 0.16f, beamY), Offset(w * 0.84f, beamY), strokeWidth = stroke.width, cap = StrokeCap.Round)

            val panY = h * 0.56f
            val panR = w * 0.16f
            listOf(w * 0.22f, w * 0.78f).forEach { px ->
                drawLine(gold, Offset(px, beamY), Offset(px - panR * 0.75f, panY), strokeWidth = w * 0.035f)
                drawLine(gold, Offset(px, beamY), Offset(px + panR * 0.75f, panY), strokeWidth = w * 0.035f)
                drawArc(
                    color = goldLight,
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(px - panR, panY - panR * 0.35f),
                    size = Size(panR * 2f, panR * 1.15f)
                )
            }
        }
    }

    @Composable
    private fun SplashOverlay() {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0B172B), Color(0xFF162D52), Color(0xFF0B172B))
                    )
                )
                .statusBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF122644))
                        .border(2.5.dp, Color(0xFFE5B84B), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    ScalesEmblem(modifier = Modifier.size(52.dp))
                }
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "RAJASWA MITRA",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "राजस्व मित्र • Commissioner's Court, Varanasi",
                    color = Color(0xFFF6D986),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(24.dp))
                LinearProgressIndicator(
                    modifier = Modifier
                        .width(150.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = Color(0xFFE5B84B),
                    trackColor = Color(0x33FFFFFF)
                )
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createConfiguredWebView(ctx: Context): WebView {
        val wv = WebView(ctx).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(AndroidColor.parseColor("#0B172B"))
            isHorizontalScrollBarEnabled = true
            isVerticalScrollBarEnabled = true
        }

        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = true
            databaseEnabled = true
            builtInZoomControls = true
            displayZoomControls = false
            loadWithOverviewMode = true
            useWideViewPort = true
            setSupportZoom(true)
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        }

        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(wv, true)
        }

        wv.addJavascriptInterface(WebAppBridge(), "AndroidBridge")
        wv.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                pageLoadProgress = newProgress
            }
        }

        wv.setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
            if (url == null) return@setDownloadListener
            if (url.startsWith("blob:")) {
                val safeName = URLUtil.guessFileName(url, contentDisposition, mimetype)
                    .replace("'", "")
                    .ifBlank { "WhatsApp_Cause_List.pdf" }
                val safeMime = (mimetype ?: "application/pdf").replace("'", "")
                val safeUrl = url.replace("'", "")
                Toast.makeText(this, "Opening $safeName from WhatsApp...", Toast.LENGTH_SHORT).show()
                val blobJs = "(function(){" +
                    "fetch('$safeUrl').then(function(r){return r.blob();}).then(function(b){" +
                    "  var fr=new FileReader();" +
                    "  fr.onloadend=function(){" +
                    "    var res=String(fr.result||'');" +
                    "    var b64=res.indexOf(',')>=0?res.slice(res.indexOf(',')+1):res;" +
                    "    if(window.AndroidBridge && window.AndroidBridge.receiveWhatsAppBlobFile){" +
                    "      window.AndroidBridge.receiveWhatsAppBlobFile(b64,'$safeName',b.type||'$safeMime');" +
                    "    }" +
                    "  };" +
                    "  fr.readAsDataURL(b);" +
                    "}).catch(function(){});" +
                    "})();"
                wv.evaluateJavascript(blobJs, null)
                return@setDownloadListener
            }
            if (!(url.startsWith("http://") || url.startsWith("https://"))) return@setDownloadListener
            try {
                val fileName = URLUtil.guessFileName(url, contentDisposition, mimetype)
                val req = DownloadManager.Request(Uri.parse(url)).apply {
                    val cookies = CookieManager.getInstance().getCookie(url)
                    if (!cookies.isNullOrEmpty()) addRequestHeader("Cookie", cookies)
                    if (!userAgent.isNullOrEmpty()) addRequestHeader("User-Agent", userAgent)
                    setTitle(fileName)
                    setDescription("Downloading from legal portal...")
                    if (!mimetype.isNullOrEmpty()) setMimeType(mimetype)
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                }
                val dm = getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                dm?.enqueue(req)
                Toast.makeText(this, "Downloading $fileName to Downloads...", Toast.LENGTH_LONG).show()
            } catch (_: Exception) {
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                } catch (_: Exception) {
                    Toast.makeText(this, "Could not start file download.", Toast.LENGTH_SHORT).show()
                }
            }
        }

        wv.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return false
                val scheme = uri.scheme?.lowercase() ?: return false
                if (scheme == "http" || scheme == "https" || scheme == "file") {
                    portalErrorUrl = null
                    return false
                }
                return try {
                    startActivity(Intent(Intent.ACTION_VIEW, uri))
                    true
                } catch (_: Exception) {
                    true
                }
            }

            override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true) {
                    val url = request.url?.toString() ?: return
                    if (!url.startsWith("file:///android_asset/")) {
                        showExternalBar = true
                        portalErrorUrl = url
                    }
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                if (url != null) currentWebUrl = url
                super.onPageFinished(view, url)
                val isLocal = url != null && url.startsWith("file:///android_asset/")
                showExternalBar = !isLocal
                view?.setBackgroundColor(if (isLocal) AndroidColor.parseColor("#0B172B") else AndroidColor.WHITE)
                if (isLocal) {
                    showCaptureDate = false
                    showWhatsAppCapture = false
                    showSplash = false
                    portalErrorUrl = null
                    if (isLandscapeForced) {
                        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                        isLandscapeForced = false
                    }
                    if (clearHistoryOnNextLoad) {
                        view?.clearHistory()
                        clearHistoryOnNextLoad = false
                    }
                    view?.evaluateJavascript("window.refreshPrivacyUI && window.refreshPrivacyUI();", null)
                } else if (url != null) {
                    when {
                        url.contains("vaad.up.gov.in") -> {
                            portalTitle = if (activeSyncCaseId != null) "Sync: $activeSyncCaseNo" else "Vaad UP"
                            showCaptureDate = activeSyncCaseId != null
                        }
                        url.contains("bor.up.gov.in") -> {
                            portalTitle = "Board of Revenue UP"
                            showCaptureDate = false
                        }
                        url.contains("indiankanoon.org") -> {
                            portalTitle = "Indian Kanoon Case Law"
                            showCaptureDate = false
                        }
                        url.contains("judgments.ecourts.gov.in") -> {
                            portalTitle = "eCourts Judgments"
                            showCaptureDate = false
                        }
                        url.contains("ecourts.gov.in") || url.contains("dcourts.gov.in") -> {
                            portalTitle = if (activeSyncCaseId != null) "eCourts Sync: $activeSyncCaseNo" else "eCourts 2.0 — District Courts"
                            showCaptureDate = activeSyncCaseId != null
                        }
                        url.contains("scr.sci.gov.in") || url.contains("sci.gov.in") -> {
                            portalTitle = "e-SCR Supreme Court"
                            showCaptureDate = false
                        }
                        url.contains("elegalix.allahabadhighcourt.in") -> {
                            portalTitle = "Allahabad HC eLegalix"
                            showCaptureDate = false
                        }
                        url.contains("indiacode.gov.in") -> {
                            portalTitle = "India Code"
                            showCaptureDate = false
                            showWhatsAppCapture = false
                        }
                        url.contains("web.whatsapp.com") -> {
                            portalTitle = "WhatsApp Groups (In-App)"
                            showCaptureDate = false
                            showWhatsAppCapture = true
                        }
                        else -> {
                            portalTitle = "Legal Portal"
                            showCaptureDate = false
                            showWhatsAppCapture = false
                        }
                    }
                    if (!url.contains("web.whatsapp.com")) {
                        showWhatsAppCapture = false
                        if (view != null) injectMobileResponsiveCss(view, url)
                    }
                }
            }
        }

        webView = wv
        wv.loadUrl(HOME_URL)
        return wv
    }

    private fun toggleOrientation() {
        if (isLandscapeForced) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            isLandscapeForced = false
        } else {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            isLandscapeForced = true
        }
    }

    override fun onDestroy() {
        downloadReceiver?.let {
            try { unregisterReceiver(it) } catch (_: Exception) {}
        }
        downloadReceiver = null
        waBroadcastReceiver?.let {
            try { unregisterReceiver(it) } catch (_: Exception) {}
        }
        waBroadcastReceiver = null
        webView?.let { wv ->
            try {
                (wv.parent as? ViewGroup)?.removeView(wv)
                wv.stopLoading()
                wv.destroy()
            } catch (_: Exception) {}
        }
        webView = null
        super.onDestroy()
    }

    private fun registerApkDownloadReceiver() {
        downloadReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val id = intent?.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L) ?: -1L
                val apk = pendingApkFile
                if (id != activeDownloadId || apk == null) return
                val dm = getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return
                var cursor: android.database.Cursor? = null
                try {
                    cursor = dm.query(DownloadManager.Query().setFilterById(id))
                    if (cursor != null && cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                        val status = if (idx >= 0) cursor.getInt(idx) else -1
                        if (status == DownloadManager.STATUS_SUCCESSFUL && apk.exists() && apk.length() > 0) {
                            installDownloadedApk(apk)
                        } else if (status == DownloadManager.STATUS_FAILED) {
                            Toast.makeText(this@MainActivity, "Update download failed. Check your internet and try again.", Toast.LENGTH_LONG).show()
                        }
                    }
                } catch (_: Exception) {
                    Toast.makeText(this@MainActivity, "Could not verify downloaded APK.", Toast.LENGTH_LONG).show()
                } finally {
                    cursor?.close()
                }
            }
        }
        val filter = IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(downloadReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(downloadReceiver, filter)
        }
    }

    private fun installDownloadedApk(apkFile: File) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !packageManager.canRequestPackageInstalls()) {
                awaitingInstallPermission = true
                Toast.makeText(this, "Enable 'Allow from this source' for Rajaswa Mitra, then press Back.", Toast.LENGTH_LONG).show()
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:$packageName")
                )
                startActivity(permIntent)
                return
            }
            val apkUri = FileProvider.getUriForFile(this, "$packageName.fileprovider", apkFile)
            val install = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(install)
        } catch (_: Exception) {
            Toast.makeText(this, "Tap the downloaded APK in notifications to install.", Toast.LENGTH_LONG).show()
        }
    }

    inner class WebAppBridge {
        @JavascriptInterface
        fun getAppVersion(): String {
            if (!isOnLocalApp()) return "{}"
            return try {
                val pi = packageManager.getPackageInfo(packageName, 0)
                val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pi.longVersionCode else @Suppress("DEPRECATION") pi.versionCode.toLong()
                JSONObject().apply {
                    put("versionName", pi.versionName ?: "10.1.1")
                    put("versionCode", code)
                }.toString()
            } catch (_: Exception) {
                """{"versionName":"10.1.1","versionCode":35}"""
            }
        }

        @JavascriptInterface
        fun getPrivacyState(): String {
            if (!isOnLocalApp()) return "{}"
            val prefs = getSharedPreferences(PREFS_PRIVACY, Context.MODE_PRIVATE)
            val email = prefs.getString(KEY_GOOGLE_EMAIL, "") ?: ""
            val name = prefs.getString(KEY_GOOGLE_NAME, "") ?: ""
            return JSONObject().apply {
                put("appLock", prefs.getBoolean(KEY_APP_LOCK, false))
                put("screenShield", prefs.getBoolean(KEY_SCREEN_SHIELD, false))
                put("googleClientConfigured", getString(R.string.google_web_client_id).isNotBlank())
                put("signedIn", email.isNotEmpty())
                put("userEmail", email)
                put("userName", name)
                put("lastCloudSync", prefs.getString(KEY_LAST_CLOUD_SYNC, "") ?: "")
            }.toString()
        }

        @JavascriptInterface
        fun startGoogleSignIn() {
            if (!isOnLocalApp()) return
            runOnUiThread { launchGoogleSignIn() }
        }

        @JavascriptInterface
        fun signOutGoogle() {
            if (!isOnLocalApp()) return
            runOnUiThread { performGoogleSignOut() }
        }

        @JavascriptInterface
        fun syncCloudBackup(payloadJson: String, interactive: Boolean) {
            if (!isOnLocalApp()) return
            runOnUiThread { uploadCloudBackup(payloadJson, interactive) }
        }

        @JavascriptInterface
        fun restoreCloudBackup(interactive: Boolean) {
            if (!isOnLocalApp()) return
            runOnUiThread { triggerCloudRestore(interactive) }
        }

        @JavascriptInterface
        fun getHearingAlarmState(): String {
            if (!isOnLocalApp()) return "{}"
            val p = getSharedPreferences(HearingAlarmScheduler.PREFS_ALARM, Context.MODE_PRIVATE)
            return JSONObject().apply {
                put("enabled", p.getBoolean(HearingAlarmScheduler.KEY_ENABLED, false))
                put("hour", p.getInt(HearingAlarmScheduler.KEY_HOUR, 8))
                put("minute", p.getInt(HearingAlarmScheduler.KEY_MINUTE, 30))
            }.toString()
        }

        @JavascriptInterface
        fun setHearingAlarmConfig(enabled: Boolean, hour: Int, minute: Int) {
            if (!isOnLocalApp()) return
            runOnUiThread {
                val applySave = {
                    val p = getSharedPreferences(HearingAlarmScheduler.PREFS_ALARM, Context.MODE_PRIVATE)
                    p.edit()
                        .putBoolean(HearingAlarmScheduler.KEY_ENABLED, enabled)
                        .putInt(HearingAlarmScheduler.KEY_HOUR, hour.coerceIn(0, 23))
                        .putInt(HearingAlarmScheduler.KEY_MINUTE, minute.coerceIn(0, 59))
                        .apply()
                    HearingAlarmScheduler.ensureChannel(this@MainActivity)
                    HearingAlarmScheduler.scheduleDailyAlarm(this@MainActivity)
                    val hh = hour.coerceIn(0, 23)
                    val mm = minute.coerceIn(0, 59).toString().padStart(2, '0')
                    val ampm = if (hh >= 12) "PM" else "AM"
                    val h12 = if (hh % 12 == 0) 12 else hh % 12
                    Toast.makeText(
                        this@MainActivity,
                        if (enabled) "Daily Hearing Alarm ON ($h12:$mm $ampm)" else "Daily Hearing Alarm OFF",
                        Toast.LENGTH_SHORT
                    ).show()
                    webView?.evaluateJavascript("window.refreshAlarmUI && window.refreshAlarmUI();", null)
                }
                if (enabled) ensureNotificationPermissionAndRun { applySave() } else applySave()
            }
        }

        @JavascriptInterface
        fun syncHearingAlarmsData(diaryJson: String) {
            if (!isOnLocalApp()) return
            val p = getSharedPreferences(HearingAlarmScheduler.PREFS_ALARM, Context.MODE_PRIVATE)
            p.edit().putString(HearingAlarmScheduler.KEY_DIARY_JSON, diaryJson).apply()
            if (p.getBoolean(HearingAlarmScheduler.KEY_ENABLED, false)) {
                HearingAlarmScheduler.scheduleDailyAlarm(this@MainActivity)
            }
        }

        @JavascriptInterface
        fun testHearingAlarmNow() {
            if (!isOnLocalApp()) return
            runOnUiThread {
                ensureNotificationPermissionAndRun {
                    HearingAlarmScheduler.fireTodayCasesNotification(this@MainActivity, isTest = true)
                    Toast.makeText(this@MainActivity, "Sent Hearing Alarm Notification!", Toast.LENGTH_SHORT).show()
                }
            }
        }

        @JavascriptInterface
        fun scanPaperDiaryCamera() {
            if (!isOnLocalApp()) return
            runOnUiThread { launchPaperDiaryCamera() }
        }

        @JavascriptInterface
        fun scanPaperDiaryGallery() {
            if (!isOnLocalApp()) return
            runOnUiThread {
                try {
                    scanGalleryLauncher.launch("image/*")
                } catch (_: Exception) {
                    Toast.makeText(this@MainActivity, "Could not open gallery.", Toast.LENGTH_SHORT).show()
                }
            }
        }

        @JavascriptInterface
        fun setPhoneClockAlarm(title: String, hour: Int, minute: Int) {
            if (!isOnLocalApp()) return
            runOnUiThread {
                try {
                    val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                        putExtra(AlarmClock.EXTRA_MESSAGE, title.take(80))
                        putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
                        putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
                        putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                    }
                    startActivity(intent)
                } catch (_: Exception) {
                    Toast.makeText(this@MainActivity, "Could not open phone Clock app.", Toast.LENGTH_SHORT).show()
                }
            }
        }

        @JavascriptInterface
        fun setAppLockEnabled(enabled: Boolean) {
            if (!isOnLocalApp()) return
            runOnUiThread {
                val prefs = getSharedPreferences(PREFS_PRIVACY, Context.MODE_PRIVATE)
                if (enabled) {
                    promptBiometricUnlock(
                        onSuccess = {
                            prefs.edit().putBoolean(KEY_APP_LOCK, true).apply()
                            Toast.makeText(this@MainActivity, "Fingerprint / PIN Privacy Lock enabled.", Toast.LENGTH_SHORT).show()
                            webView?.evaluateJavascript("window.refreshPrivacyUI && window.refreshPrivacyUI();", null)
                        },
                        onCancel = {
                            webView?.evaluateJavascript("window.refreshPrivacyUI && window.refreshPrivacyUI();", null)
                        }
                    )
                } else {
                    prefs.edit().putBoolean(KEY_APP_LOCK, false).apply()
                    Toast.makeText(this@MainActivity, "Privacy Lock disabled.", Toast.LENGTH_SHORT).show()
                    webView?.evaluateJavascript("window.refreshPrivacyUI && window.refreshPrivacyUI();", null)
                }
            }
        }

        @JavascriptInterface
        fun setScreenShieldEnabled(enabled: Boolean) {
            if (!isOnLocalApp()) return
            runOnUiThread {
                val prefs = getSharedPreferences(PREFS_PRIVACY, Context.MODE_PRIVATE)
                prefs.edit().putBoolean(KEY_SCREEN_SHIELD, enabled).apply()
                applyScreenShield(enabled)
                Toast.makeText(
                    this@MainActivity,
                    if (enabled) "Screenshot & Recent-Apps Shield ON" else "Screenshot Shield OFF",
                    Toast.LENGTH_SHORT
                ).show()
                webView?.evaluateJavascript("window.refreshPrivacyUI && window.refreshPrivacyUI();", null)
            }
        }

        @JavascriptInterface
        fun lockAppNow() {
            if (!isOnLocalApp()) return
            runOnUiThread {
                isAppLocked = true
                promptBiometricUnlock(onSuccess = { isAppLocked = false })
            }
        }

        @JavascriptInterface
        fun setThemeMode(isDark: Boolean) {
            if (!isOnLocalApp()) return
            runOnUiThread {
                val navColor = AndroidColor.parseColor(if (isDark) "#0B1220" else "#0B172B")
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.dark(navColor),
                    navigationBarStyle = SystemBarStyle.dark(navColor)
                )
            }
        }

        @JavascriptInterface
        fun setWebZoom(percent: Int) {
            if (!isOnLocalApp()) return
            runOnUiThread {
                val clamped = percent.coerceIn(75, 160)
                webView?.settings?.textZoom = clamped
            }
        }

        @JavascriptInterface
        fun printCurrentPage() {
            if (!isOnLocalApp()) return
            runOnUiThread {
                try {
                    val wv = webView ?: return@runOnUiThread
                    val pm = getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return@runOnUiThread
                    val adapter = wv.createPrintDocumentAdapter("Rajaswa_Mitra_Document")
                    pm.print("Rajaswa Mitra Document", adapter, PrintAttributes.Builder().build())
                } catch (_: Exception) {
                    Toast.makeText(this@MainActivity, "Printing is not supported on this device.", Toast.LENGTH_SHORT).show()
                }
            }
        }

        @JavascriptInterface
        fun exportTextFile(fileName: String?, mimeType: String?, content: String?) {
            if (!isOnLocalApp()) return
            runOnUiThread {
                try {
                    val safeName = if (!fileName.isNullOrBlank()) {
                        fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                    } else {
                        "Rajaswa_Mitra_Export.txt"
                    }
                    val safeMime = if (!mimeType.isNullOrBlank()) mimeType else "text/plain"
                    val dlDir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                    if (dlDir != null && !dlDir.exists()) dlDir.mkdirs()
                    val outFile = File(dlDir, safeName)
                    FileOutputStream(outFile).use { fos ->
                        fos.write((content ?: "").toByteArray(StandardCharsets.UTF_8))
                    }
                    val fileUri = FileProvider.getUriForFile(this@MainActivity, "$packageName.fileprovider", outFile)
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = safeMime
                        putExtra(Intent.EXTRA_STREAM, fileUri)
                        putExtra(Intent.EXTRA_SUBJECT, safeName)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    startActivity(Intent.createChooser(share, "Save or Share $safeName"))
                } catch (_: Exception) {
                    Toast.makeText(this@MainActivity, "Could not export file.", Toast.LENGTH_LONG).show()
                }
            }
        }

        @JavascriptInterface
        fun downloadAndInstallApk(apkUrl: String) {
            if (!isOnLocalApp()) return
            runOnUiThread {
                try {
                    val dlDir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                    if (dlDir != null && !dlDir.exists()) dlDir.mkdirs()
                    val fileName = "Rajaswa-Mitra-Update-${System.currentTimeMillis()}.apk"
                    pendingApkFile = File(dlDir, fileName)

                    val req = DownloadManager.Request(Uri.parse(apkUrl)).apply {
                        setTitle("Rajaswa Mitra App Update")
                        setDescription("Downloading latest version...")
                        setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                        setMimeType("application/vnd.android.package-archive")
                        setDestinationInExternalFilesDir(this@MainActivity, Environment.DIRECTORY_DOWNLOADS, fileName)
                    }
                    val dm = getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                    if (dm != null) {
                        activeDownloadId = dm.enqueue(req)
                        Toast.makeText(this@MainActivity, "Downloading update... Installer will open when ready.", Toast.LENGTH_LONG).show()
                    }
                } catch (_: Exception) {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(apkUrl)))
                }
            }
        }

        @JavascriptInterface
        fun openEcourtsForCase(caseId: String?, caseNo: String?, partyName: String?) {
            if (!isOnLocalApp()) return
            runOnUiThread {
                activeSyncCaseId = caseId
                activeSyncCaseNo = caseNo ?: ""
                activeSyncParty = partyName ?: ""
                val copyText = activeSyncCaseNo.trim().ifEmpty { activeSyncParty.trim() }
                if (copyText.isNotEmpty()) {
                    try {
                        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("eCourts Case / CNR", copyText))
                    } catch (_: Exception) {}
                }
                val toastMsg = if (copyText.isNotEmpty()) {
                    "Copied '$copyText'. Search on eCourts 2.0, then tap 'Capture Date' at top!"
                } else {
                    "Opening eCourts 2.0. Search your case, then tap 'Capture Date' at top!"
                }
                Toast.makeText(this@MainActivity, toastMsg, Toast.LENGTH_LONG).show()
                showCaptureDate = true
                portalTitle = "eCourts Sync: ${activeSyncCaseNo.ifBlank { "Case" }}"
                webView?.loadUrl(ECOURTS_DIST_URL)
            }
        }

        @JavascriptInterface
        fun openEcourtsWithCnr(cnr: String?) {
            if (!isOnLocalApp()) return
            runOnUiThread {
                val clean = (cnr ?: "").replace(Regex("[^A-Za-z0-9]"), "").uppercase()
                if (clean.isNotEmpty()) {
                    try {
                        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("eCourts CNR", clean))
                    } catch (_: Exception) {}
                    Toast.makeText(
                        this@MainActivity,
                        "Copied CNR $clean — paste into eCourts CNR search box.",
                        Toast.LENGTH_LONG
                    ).show()
                    portalTitle = "eCourts 2.0 — CNR Search"
                    webView?.loadUrl("https://services.ecourts.gov.in/ecourtindia_v6/")
                } else {
                    portalTitle = "eCourts 2.0 — District Courts"
                    webView?.loadUrl(ECOURTS_DIST_URL)
                }
            }
        }

        @JavascriptInterface
        fun openVaadForCase(caseId: String?, caseNo: String?, partyName: String?) {
            if (!isOnLocalApp()) return
            runOnUiThread {
                activeSyncCaseId = caseId
                activeSyncCaseNo = caseNo ?: ""
                activeSyncParty = partyName ?: ""
                val copyVal = if (activeSyncParty.isNotEmpty()) activeSyncParty else activeSyncCaseNo
                if (copyVal.isNotEmpty()) {
                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("Case", copyVal))
                }
                Toast.makeText(
                    this@MainActivity,
                    "Search case on Vaad UP, then tap 'Capture Date' at top!",
                    Toast.LENGTH_LONG
                ).show()
                portalErrorUrl = null
                webView?.loadUrl(VAAD_PARTY_URL)
            }
        }

        @JavascriptInterface
        fun consumePendingSync(): String? {
            if (!isOnLocalApp()) return null
            val out = pendingSyncJson
            pendingSyncJson = null
            return out
        }

        @JavascriptInterface
        fun consumePendingWhatsAppShare(): String? {
            if (!isOnLocalApp()) return null
            val out = pendingWhatsAppShareJson
            pendingWhatsAppShareJson = null
            return out
        }

        @JavascriptInterface
        fun isWhatsAppListenerEnabled(): Boolean {
            if (!isOnLocalApp()) return false
            return WhatsAppCauseListListener.isListenerEnabled(this@MainActivity)
        }

        @JavascriptInterface
        fun openNotificationListenerSettings() {
            if (!isOnLocalApp()) return
            runOnUiThread {
                try {
                    startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    Toast.makeText(
                        this@MainActivity,
                        "Enable 'Rajaswa Mitra' to auto-capture Cause Lists from your WhatsApp groups.",
                        Toast.LENGTH_LONG
                    ).show()
                } catch (_: Exception) {
                    Toast.makeText(this@MainActivity, "Open Android Settings -> Notification Access -> Rajaswa Mitra.", Toast.LENGTH_LONG).show()
                }
            }
        }

        @JavascriptInterface
        fun getWatchedWhatsAppGroups(): String {
            if (!isOnLocalApp()) return "{}"
            return WhatsAppCauseListListener.getWatchedGroups(this@MainActivity)
        }

        @JavascriptInterface
        fun setWatchedWhatsAppGroups(csv: String?) {
            if (!isOnLocalApp()) return
            WhatsAppCauseListListener.setWatchedGroups(this@MainActivity, csv ?: "")
        }

        @JavascriptInterface
        fun getWhatsAppInbox(): String {
            if (!isOnLocalApp()) return "[]"
            return WhatsAppCauseListListener.getInboxJson(this@MainActivity)
        }

        @JavascriptInterface
        fun clearWhatsAppInbox() {
            if (!isOnLocalApp()) return
            WhatsAppCauseListListener.clearInbox(this@MainActivity)
        }

        @JavascriptInterface
        fun deleteWhatsAppInboxItem(id: String?) {
            if (!isOnLocalApp()) return
            if (!id.isNullOrBlank()) {
                WhatsAppCauseListListener.deleteInboxItem(this@MainActivity, id)
            }
        }

        @JavascriptInterface
        fun pickCauseListPdf() {
            if (!isOnLocalApp()) return
            runOnUiThread {
                pendingOcrTarget = "wa"
                try {
                    pickCauseListPdfLauncher.launch(arrayOf("application/pdf"))
                } catch (_: Exception) {
                    Toast.makeText(this@MainActivity, "Could not open PDF file picker.", Toast.LENGTH_SHORT).show()
                }
            }
        }

        @JavascriptInterface
        fun pickCourtOrderPdf() {
            if (!isOnLocalApp()) return
            runOnUiThread {
                pendingOcrTarget = "draft"
                try {
                    pickCauseListPdfLauncher.launch(arrayOf("application/pdf"))
                } catch (_: Exception) {
                    pendingOcrTarget = "wa"
                    Toast.makeText(this@MainActivity, "Could not open PDF file picker.", Toast.LENGTH_SHORT).show()
                }
            }
        }

        @JavascriptInterface
        fun pickCourtOrderPhotos() {
            if (!isOnLocalApp()) return
            runOnUiThread {
                pendingOcrTarget = "draft"
                try {
                    pickCourtOrderImagesLauncher.launch("image/*")
                } catch (_: Exception) {
                    pendingOcrTarget = "wa"
                    Toast.makeText(this@MainActivity, "Could not open Photo picker.", Toast.LENGTH_SHORT).show()
                }
            }
        }

        @JavascriptInterface
        fun copyTextNative(label: String?, text: String?) {
            if (!isOnLocalApp()) return
            val content = text ?: ""
            if (content.isBlank()) return
            runOnUiThread {
                try {
                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(label ?: "Rajaswa Mitra", content))
                    Toast.makeText(this@MainActivity, "Copied to clipboard!", Toast.LENGTH_SHORT).show()
                } catch (_: Exception) {}
            }
        }

        @JavascriptInterface
        fun printCourtDraft(docTitle: String?, htmlDoc: String?) {
            if (!isOnLocalApp()) return
            val safeHtml = htmlDoc ?: return
            val safeTitle = (docTitle ?: "Rajaswa_Mitra_Pleading").ifBlank { "Rajaswa_Mitra_Pleading" }
            runOnUiThread {
                try {
                    val printWv = WebView(this@MainActivity)
                    printWv.webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            try {
                                val pm = getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
                                val adapter = printWv.createPrintDocumentAdapter(safeTitle)
                                pm.print(safeTitle, adapter, PrintAttributes.Builder().build())
                            } catch (_: Exception) {
                                Toast.makeText(this@MainActivity, "Could not open Print dialog.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                    printWv.loadDataWithBaseURL(null, safeHtml, "text/html", "UTF-8", null)
                } catch (_: Exception) {
                    Toast.makeText(this@MainActivity, "Print service unavailable on this device.", Toast.LENGTH_SHORT).show()
                }
            }
        }

        @JavascriptInterface
        fun openWhatsAppApp() {
            if (!isOnLocalApp()) return
            runOnUiThread {
                try {
                    val pm = packageManager
                    val waIntent = pm.getLaunchIntentForPackage("com.whatsapp")
                        ?: pm.getLaunchIntentForPackage("com.whatsapp.w4b")
                    if (waIntent != null) {
                        waIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        startActivity(waIntent)
                    } else {
                        val fallback = Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/"))
                        startActivity(fallback)
                    }
                } catch (_: Exception) {
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/")))
                    } catch (_: Exception) {
                        Toast.makeText(this@MainActivity, "Could not launch WhatsApp.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        @JavascriptInterface
        fun saveGeminiApiKey(key: String?) {
            if (!isOnLocalApp()) return
            val cleaned = (key ?: "").trim()
            getSharedPreferences(PREFS_PRIVACY, Context.MODE_PRIVATE).edit()
                .putString("gemini_api_key", cleaned)
                .commit()
        }

        @JavascriptInterface
        fun getGeminiApiKey(): String {
            if (!isOnLocalApp()) return ""
            return getSharedPreferences(PREFS_PRIVACY, Context.MODE_PRIVATE)
                .getString("gemini_api_key", "") ?: ""
        }

        @JavascriptInterface
        fun openGeminiAccountInApp(targetUrl: String?, promptToCopy: String?) {
            if (!isOnLocalApp()) return
            val rawUrl = (targetUrl ?: "https://gemini.google.com/app").trim()
            val safeUrl = if (
                rawUrl.startsWith("https://gemini.google.com") ||
                rawUrl.startsWith("https://aistudio.google.com")
            ) rawUrl else "https://gemini.google.com/app"
            val promptText = (promptToCopy ?: "").trim()
            runOnUiThread {
                try {
                    if (promptText.isNotEmpty()) {
                        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Rajaswa Mitra Gemini Prompt", promptText))
                        Toast.makeText(
                            this@MainActivity,
                            "Prompt copied! Paste in Gemini or sign in with your Google account.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    val colorParams = CustomTabColorSchemeParams.Builder()
                        .setToolbarColor(AndroidColor.parseColor("#162d52"))
                        .build()
                    val customTabsIntent = CustomTabsIntent.Builder()
                        .setDefaultColorSchemeParams(colorParams)
                        .setShowTitle(true)
                        .setUrlBarHidingEnabled(true)
                        .setShareState(CustomTabsIntent.SHARE_STATE_ON)
                        .build()
                    customTabsIntent.launchUrl(this@MainActivity, Uri.parse(safeUrl))
                } catch (_: Exception) {
                    try {
                        val fallback = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))
                        fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        startActivity(fallback)
                    } catch (_: Exception) {
                        Toast.makeText(this@MainActivity, "Could not open Gemini.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        @JavascriptInterface
        fun openExternalUrl(url: String?) {
            if (!isOnLocalApp()) return
            val u = (url ?: "").trim()
            if (!u.startsWith("https://")) return
            runOnUiThread {
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(u))
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(intent)
                } catch (_: Exception) {
                    Toast.makeText(this@MainActivity, "Could not open link in browser.", Toast.LENGTH_SHORT).show()
                }
            }
        }

        @JavascriptInterface
        fun callGeminiApi(apiKey: String?, model: String?, payloadJson: String?, requestId: String?) {
            if (!isOnLocalApp()) return
            val reqId = (requestId ?: "").trim()
            val key = (apiKey ?: "").trim()
            val safeModel = (model ?: "gemini-3.8-flash").trim()
            val payload = payloadJson ?: "{}"
            if (reqId.isEmpty()) return
            if (key.isEmpty()) {
                deliverGeminiResponse(reqId, 400, "{\"error\":{\"message\":\"Missing Gemini API key.\"}}")
                return
            }
            if (!Regex("^[a-zA-Z0-9._-]{2,64}$").matches(safeModel)) {
                deliverGeminiResponse(reqId, 400, "{\"error\":{\"message\":\"Invalid model identifier.\"}}")
                return
            }
            Thread {
                var conn: HttpURLConnection? = null
                try {
                    val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$safeModel:generateContent"
                    conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 25000
                        readTimeout = 55000
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                        setRequestProperty("x-goog-api-key", key)
                    }
                    conn.outputStream.use { os ->
                        os.write(payload.toByteArray(Charsets.UTF_8))
                        os.flush()
                    }
                    val code = conn.responseCode
                    val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
                    val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
                    deliverGeminiResponse(reqId, code, body)
                } catch (e: Exception) {
                    val errMsg = JSONObject().apply {
                        put("error", JSONObject().apply {
                            put("message", e.message ?: "Network error contacting Gemini API.")
                        })
                    }.toString()
                    deliverGeminiResponse(reqId, 0, errMsg)
                } finally {
                    try { conn?.disconnect() } catch (_: Exception) {}
                }
            }.start()
        }

        @JavascriptInterface
        fun openWhatsAppWebInApp() {
            if (!isOnLocalApp()) return
            runOnUiThread {
                val wv = webView ?: return@runOnUiThread
                if (defaultMobileUserAgent == null) {
                    defaultMobileUserAgent = wv.settings.userAgentString
                }
                wv.settings.userAgentString = DESKTOP_CHROME_UA
                wv.settings.useWideViewPort = true
                wv.settings.loadWithOverviewMode = true
                CookieManager.getInstance().setAcceptCookie(true)
                CookieManager.getInstance().setAcceptThirdPartyCookies(wv, true)
                portalErrorUrl = null
                Toast.makeText(
                    this@MainActivity,
                    "Sign in via 'Link with phone number' (same phone) or QR. Tap 'Capture Chat' on any group!",
                    Toast.LENGTH_LONG
                ).show()
                wv.loadUrl("https://web.whatsapp.com/")
            }
        }

        @JavascriptInterface
        fun receiveWhatsAppBlobFile(base64Data: String?, fileName: String?, mimeType: String?) {
            if (!isOnWhatsAppWeb()) return
            if (base64Data.isNullOrBlank()) return
            lifecycleScope.launch(Dispatchers.IO) {
                try {
                    val bytes = Base64.decode(base64Data, Base64.DEFAULT)
                    val safeName = (fileName ?: "WhatsApp_Cause_List.pdf").replace(Regex("[^a-zA-Z0-9._-]"), "_")
                    val outFile = File(cacheDir, "wa_blob_${System.currentTimeMillis()}_$safeName")
                    FileOutputStream(outFile).use { it.write(bytes) }
                    val mime = (mimeType ?: "").lowercase(Locale.ROOT)
                    val isPdf = mime.contains("pdf") || safeName.lowercase(Locale.ROOT).endsWith(".pdf")
                    val lowerName = safeName.lowercase(Locale.ROOT)
                    val isImg = mime.startsWith("image/") || lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") || lowerName.endsWith(".png") || lowerName.endsWith(".webp")
                    withContext(Dispatchers.Main) {
                        when {
                            isPdf -> extractTextFromPdfCauseList(Uri.fromFile(outFile), "WhatsApp PDF: $safeName")
                            isImg -> extractTextFromSharedImages(listOf(Uri.fromFile(outFile)), "WhatsApp Photo: $safeName")
                            else -> Toast.makeText(this@MainActivity, "Saved $safeName", Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@MainActivity, "Could not open WhatsApp file: ${e.localizedMessage ?: "Error"}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }

        @JavascriptInterface
        fun getAndroidLicenseStatusJson(): String {
            if (!isOnLocalApp()) return "{}"
            return try {
                val st = LicenseManager.getCurrentStatus(this@MainActivity)
                LicenseManager.toStatusJson(this@MainActivity, st)
            } catch (_: Exception) {
                "{}"
            }
        }

        @JavascriptInterface
        fun activateAndroidLicenseKey(rawKey: String?): String {
            if (!isOnLocalApp()) return "{}"
            val res = LicenseManager.activateLicenseKey(this@MainActivity, rawKey)
            val effective = if (res.isPaidLicenseActive) res else LicenseManager.getCurrentStatus(this@MainActivity)
            runOnUiThread {
                licenseStatusState = effective
                if (res.isPaidLicenseActive) {
                    isLicenseGateBlocking = false
                    showLicenseDialog = false
                    Toast.makeText(this@MainActivity, "License Activated: ${res.statusLabel}", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this@MainActivity, res.detailMessage, Toast.LENGTH_LONG).show()
                }
            }
            val obj = JSONObject(LicenseManager.toStatusJson(this@MainActivity, effective))
            obj.put("activated", res.isPaidLicenseActive)
            obj.put("attemptMessage", res.detailMessage)
            return obj.toString()
        }

        @JavascriptInterface
        fun openAndroidLicenseDialog() {
            if (!isOnLocalApp()) return
            runOnUiThread {
                licenseStatusState = LicenseManager.getCurrentStatus(this@MainActivity)
                showLicenseDialog = true
            }
        }

        @JavascriptInterface
        fun copyAndroidDeviceId() {
            if (!isOnLocalApp()) return
            runOnUiThread { copyDeviceIdToClipboard() }
        }

        @JavascriptInterface
        fun openLicensePaymentPage() {
            if (!isOnLocalApp()) return
            runOnUiThread { openExternalCheckoutUrl(LicenseManager.PAYMENT_CHECKOUT_URL) }
        }

        @JavascriptInterface
        fun openLicenseWhatsAppRequest() {
            if (!isOnLocalApp()) return
            runOnUiThread { openExternalCheckoutUrl(LicenseManager.buildWhatsAppRequestUrl(this@MainActivity)) }
        }
    }

    private fun captureDateFromVaadPage() {
        val wv = webView ?: return
        val caseId = activeSyncCaseId ?: return
        val scraperJs = "(function(){" +
            "var MO={jan:1,january:1,feb:2,february:2,mar:3,march:3,apr:4,april:4,may:5,jun:6,june:6,jul:7,july:7,aug:8,august:8,sep:9,sept:9,september:9,oct:10,october:10,nov:11,november:11,dec:12,december:12};" +
            "function toIso(d,m,y){return y+'-'+('0'+m).slice(-2)+'-'+('0'+d).slice(-2);}" +
            "var numRe=/\\b(0?[1-9]|[12][0-9]|3[01])[\\/-](0?[1-9]|1[012])[\\/-](20[2-9][0-9])\\b/g;" +
            "var isoRe=/\\b(20[2-9][0-9])[\\/-](0?[1-9]|1[012])[\\/-](0?[1-9]|[12][0-9]|3[01])\\b/g;" +
            "var monRe=/\\b(0?[1-9]|[12][0-9]|3[01])(?:st|nd|rd|th)?[\\s\\-\\/,]+(jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|jun(?:e)?|jul(?:y)?|aug(?:ust)?|sep(?:t|tember)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)[\\s\\-\\/,]+(20[2-9][0-9])\\b/ig;" +
            "function pickDate(s){" +
            "  if(!s) return '';" +
            "  numRe.lastIndex=0; var m=numRe.exec(s); if(m) return toIso(m[1],m[2],m[3]);" +
            "  isoRe.lastIndex=0; m=isoRe.exec(s); if(m) return toIso(m[3],m[2],m[1]);" +
            "  monRe.lastIndex=0; m=monRe.exec(s); if(m && MO[m[2].toLowerCase()]) return toIso(m[1],MO[m[2].toLowerCase()],m[3]);" +
            "  return '';" +
            "}" +
            "var foundDate='', foundStage='';" +
            "var docs=[document];" +
            "document.querySelectorAll('iframe').forEach(function(fr){try{if(fr.contentDocument&&fr.contentDocument.body)docs.unshift(fr.contentDocument);}catch(e){}});" +
            "var cells=[]; docs.forEach(function(d){d.querySelectorAll('td,th,span,div,p').forEach(function(el){cells.push(el);});});" +
            "for(var i=0;i<cells.length;i++){" +
            "  var t=(cells[i].innerText||'').trim();" +
            "  if(!foundDate && t.length<120 && /next\\s*(hearing)?\\s*date|next\\s*listing|अगली\\s*(सुनवाई|तिथि|तारीख)/i.test(t)){" +
            "    var d=pickDate(t);" +
            "    if(!d && cells[i].nextElementSibling){ d=pickDate(cells[i].nextElementSibling.innerText||''); }" +
            "    if(d){ foundDate=d; }" +
            "  }" +
            "  if(!foundStage && t.length<80 && /^(case\\s*stage|stage\\s*of\\s*case|purpose|स्थिति)/i.test(t)){" +
            "    var st=cells[i].nextElementSibling?(cells[i].nextElementSibling.innerText||'').trim():'';" +
            "    if(st && st.length<100){ foundStage=st; }" +
            "  }" +
            "}" +
            "if(!foundDate){" +
            "  var bodyTxt=docs.map(function(d){return d.body?d.body.innerText:'';}).join(' ');" +
            "  var all=[]; var m;" +
            "  numRe.lastIndex=0; while((m=numRe.exec(bodyTxt))!==null){ all.push(toIso(m[1],m[2],m[3])); }" +
            "  monRe.lastIndex=0; while((m=monRe.exec(bodyTxt))!==null){ if(MO[m[2].toLowerCase()]) all.push(toIso(m[1],MO[m[2].toLowerCase()],m[3])); }" +
            "  if(all.length){ all.sort(); foundDate=all[all.length-1]; }" +
            "}" +
            "return JSON.stringify({date:foundDate, stage:foundStage});" +
            "})();"

        wv.evaluateJavascript(scraperJs) { value ->
            try {
                if (value == null || value == "null") {
                    Toast.makeText(this, "No date found yet. Search and open the case details first.", Toast.LENGTH_LONG).show()
                    return@evaluateJavascript
                }
                val unquoted = JSONObject("""{"v":$value}""").getString("v")
                val obj = JSONObject(unquoted)
                val isoDate = obj.optString("date", "")
                val stage = obj.optString("stage", "")
                if (isoDate.isEmpty()) {
                    Toast.makeText(this, "No hearing date visible on screen yet. Open the case result first.", Toast.LENGTH_LONG).show()
                    return@evaluateJavascript
                }
                val payload = JSONObject().apply {
                    put("caseId", caseId)
                    put("date", isoDate)
                    put("stage", stage)
                }
                pendingSyncJson = payload.toString()
                activeSyncCaseId = null
                Toast.makeText(this, "Captured Next Date: $isoDate", Toast.LENGTH_SHORT).show()
                returnToHome()
            } catch (_: Exception) {
                Toast.makeText(this, "Could not read date from page. Try opening case details.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun captureCauseListFromWhatsAppWeb(sendToAi: Boolean = false) {
        pendingWhatsAppAutoAi = sendToAi
        val wv = webView ?: return
        val js = "(function(){" +
            "var dlBtns=Array.from(document.querySelectorAll('button[aria-label*=\"Download\" i],a[download],[data-icon=\"download\"],[data-testid=\"media-download\"]'));" +
            "for(var j=0;j<dlBtns.length;j++){" +
            "  var b=dlBtns[j].closest('button,a')||dlBtns[j];" +
            "  var r=b.getBoundingClientRect();" +
            "  if(r.width>10 && r.height>10 && r.top>=0 && r.top<220){" +
            "    b.click();" +
            "    return JSON.stringify({mode:'media_download'});" +
            "  }" +
            "}" +
            "var main=document.querySelector('#main');" +
            "var hdr=main?main.querySelector('header span[dir=auto]'):document.querySelector('header span[dir=auto]');" +
            "var title=hdr?hdr.innerText.trim():'WhatsApp Group';" +
            "var scope=main||document;" +
            "var nodes=scope.querySelectorAll('div[role=\"row\"] span.selectable-text.copyable-text, div.message-in span.selectable-text, div.message-out span.selectable-text');" +
            "var seen={}; var out=[];" +
            "for(var i=Math.max(0,nodes.length-40);i<nodes.length;i++){" +
            "  if(nodes[i].closest('header')) continue;" +
            "  var t=(nodes[i].innerText||'').trim();" +
            "  if(t.length>=6 && !seen[t]){ seen[t]=1; out.push(t); }" +
            "}" +
            "return JSON.stringify({mode:'text', title:title, text:out.join('\\n')});" +
            "})();"
        wv.evaluateJavascript(js) { raw ->
            try {
                if (raw.isNullOrBlank() || raw == "null") {
                    Toast.makeText(this, "Open a WhatsApp group chat or PDF first, then tap Capture Chat.", Toast.LENGTH_LONG).show()
                    return@evaluateJavascript
                }
                val unescaped = org.json.JSONTokener(raw).nextValue().toString()
                val obj = JSONObject(unescaped)
                if (obj.optString("mode") == "media_download") {
                    Toast.makeText(this, "Extracting text from WhatsApp PDF/Photo... Please wait.", Toast.LENGTH_LONG).show()
                    return@evaluateJavascript
                }
                val title = obj.optString("title", "WhatsApp Group")
                val text = obj.optString("text", "").trim()
                if (text.length < 6) {
                    Toast.makeText(this, "No text cause list found. Tap a PDF/Photo to open it, then tap Capture Chat or Download (↓).", Toast.LENGTH_LONG).show()
                    return@evaluateJavascript
                }
                pendingWhatsAppAutoAi = false
                val payload = JSONObject().apply {
                    put("source", "In-App WhatsApp Web")
                    put("title", title)
                    put("text", text)
                    put("autoAi", sendToAi)
                    put("receivedAt", SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH).format(Date()))
                }.toString()
                pendingWhatsAppShareJson = payload
                Toast.makeText(
                    this,
                    if (sendToAi) "Sending $title to Gemini AI..." else "Captured messages from $title!",
                    Toast.LENGTH_SHORT
                ).show()
                returnToHome()
            } catch (_: Exception) {
                Toast.makeText(this, "Could not capture messages. Open a group chat first.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun deliverGeminiResponse(reqId: String, statusCode: Int, bodyText: String) {
        runOnUiThread {
            val wv = webView ?: return@runOnUiThread
            if (!isOnLocalApp()) return@runOnUiThread
            val js = "if(window.__onGeminiNativeResponse){window.__onGeminiNativeResponse(" +
                JSONObject.quote(reqId) + "," + statusCode + "," + JSONObject.quote(bodyText) + ");}"
            wv.evaluateJavascript(js, null)
        }
    }

    private fun returnToHome() {
        activeSyncCaseId = null
        showWhatsAppCapture = false
        portalErrorUrl = null
        clearHistoryOnNextLoad = true
        defaultMobileUserAgent?.let { ua ->
            webView?.settings?.userAgentString = ua
        }
        if (isLandscapeForced) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            isLandscapeForced = false
        }
        webView?.loadUrl(HOME_URL)
    }

    private fun injectMobileResponsiveCss(view: WebView, pageUrl: String = "") {
        val lower = pageUrl.lowercase(Locale.ROOT)
        val isModernResponsive = lower.contains("ecourts.gov.in") ||
            lower.contains("dcourts.gov.in") ||
            lower.contains("indiankanoon.org") ||
            lower.contains("indiacode.gov.in") ||
            lower.contains("scr.sci.gov.in") ||
            lower.contains("elegalix.allahabadhighcourt.in")

        if (isModernResponsive) {
            // Non-destructive mode: keep native responsive layout & eCourts interactive SVG/map label coordinates intact,
            // while guaranteeing pinch-to-zoom and smooth horizontal scrolling everywhere.
            val gentleJs = "(function(){" +
                "var m=document.querySelector('meta[name=viewport]');" +
                "if(m){m.content=m.content.replace(/user-scalable\\s*=\\s*no/ig,\'user-scalable=yes\').replace(/maximum-scale\\s*=\\s*1(\\.0)?/ig,\'maximum-scale=4.0\');}" +
                "var s=document.getElementById('ccv-gentle-scroll');" +
                "if(!s && document.head){s=document.createElement('style');s.id='ccv-gentle-scroll';document.head.appendChild(s);}" +
                "if(s){s.textContent='html,body{overflow-x:auto !important;-webkit-overflow-scrolling:touch !important;}table{overflow-x:auto;}';}" +
                "})();"
            view.evaluateJavascript(gentleJs, null)
            return
        }

        // Legacy portals (Vaad UP / Board of Revenue UP):
        // 1) ALWAYS enable horizontal scrolling & pinch-to-zoom (never overflow-x:hidden!).
        // 2) Keep radio button rows neat on mobile.
        // 3) Safely expand AJAX/iframe Case Details popups to full readable size without collapsing inner wrappers.
        val legacyJs = "(function(){" +
            "var m=document.querySelector('meta[name=viewport]');" +
            "if(!m){m=document.createElement('meta');m.name='viewport';document.head.appendChild(m);}" +
            "m.content='width=device-width, initial-scale=1.0, maximum-scale=4.0, user-scalable=yes';" +
            "var cssText=" +
            "'html,body{margin:0 !important;background:#ffffff !important;overflow-x:auto !important;-webkit-overflow-scrolling:touch !important;box-sizing:border-box !important;}'" +
            "+'input[type=text],input[type=date],select,textarea{min-height:36px !important;font-size:14px !important;box-sizing:border-box !important;}'" +
            "+'.ccv-rbl-wrap,.ccv-rbl-wrap tbody{display:block !important;width:100% !important;}'" +
            "+'.ccv-rbl-wrap tr{display:flex !important;flex-wrap:wrap !important;gap:6px 12px !important;width:100% !important;}'" +
            "+'.ccv-rbl-wrap td{display:inline-flex !important;align-items:center !important;width:auto !important;padding:3px 4px !important;white-space:nowrap !important;}'" +
            "+'.ccv-tbl-scroll{display:block !important;max-width:100vw !important;overflow-x:auto !important;-webkit-overflow-scrolling:touch !important;}';" +
            "var iframeCss='html,body{overflow-x:auto !important;-webkit-overflow-scrolling:touch !important;background:#ffffff !important;margin:4px !important;}table{overflow-x:auto !important;}';" +
            "function applyDocStyle(doc, isFrame){" +
            "  if(!doc||!doc.head)return;" +
            "  var s=doc.getElementById('ccv-mobile-fit');" +
            "  if(!s){s=doc.createElement('style');s.id='ccv-mobile-fit';doc.head.appendChild(s);}" +
            "  s.textContent=isFrame?iframeCss:cssText;" +
            "  if(!isFrame){" +
            "    doc.querySelectorAll('table').forEach(function(t){" +
            "      var radios=t.querySelectorAll('input[type=radio]');" +
            "      if(radios.length>=2 && t.querySelectorAll('table').length===0){t.classList.add('ccv-rbl-wrap');}" +
            "      else if(t.scrollWidth > window.innerWidth + 16 && t.querySelectorAll('table').length===0 && !t.closest('.modal,.modalPopup,.ui-dialog')){" +
            "        t.classList.add('ccv-tbl-scroll');" +
            "      }" +
            "    });" +
            "  }" +
            "}" +
            "function fixPopups(){" +
            "  var vw=window.innerWidth||360;" +
            "  var vh=window.innerHeight||640;" +
            "  document.querySelectorAll('iframe').forEach(function(fr){" +
            "    var cs=window.getComputedStyle(fr);" +
            "    if(!cs||cs.display==='none'||cs.visibility==='hidden')return;" +
            "    var r=fr.getBoundingClientRect();" +
            "    if(r.width===0 && r.height===0 && !fr.src)return;" +
            "    fr.style.setProperty('width','100%','important');" +
            "    fr.style.setProperty('min-width','320px','important');" +
            "    fr.style.setProperty('height',Math.max(420,Math.round(vh*0.78))+'px','important');" +
            "    fr.style.setProperty('min-height','72vh','important');" +
            "    fr.style.setProperty('display','block','important');" +
            "    fr.style.setProperty('border','0','important');" +
            "    var box=fr.closest('.modal-dialog,.modal-content,.modalPopup,.ui-dialog,[id*=\"Modal\" i],[id*=\"Popup\" i],[class*=\"modal\" i],[class*=\"popup\" i]')||fr.parentElement;" +
            "    if(box && box!==document.body){" +
            "      box.style.setProperty('position','fixed','important');" +
            "      box.style.setProperty('left','2vw','important');" +
            "      box.style.setProperty('top','3vh','important');" +
            "      box.style.setProperty('width','96vw','important');" +
            "      box.style.setProperty('max-width','96vw','important');" +
            "      box.style.setProperty('height','88vh','important');" +
            "      box.style.setProperty('max-height','88vh','important');" +
            "      box.style.setProperty('margin','0','important');" +
            "      box.style.setProperty('transform','none','important');" +
            "      box.style.setProperty('overflow','auto','important');" +
            "      box.style.setProperty('-webkit-overflow-scrolling','touch','important');" +
            "      box.style.setProperty('background','#ffffff','important');" +
            "      box.style.setProperty('z-index','99999','important');" +
            "    }" +
            "    if(!fr.dataset.ccvHooked){" +
            "      fr.dataset.ccvHooked='1';" +
            "      fr.addEventListener('load',function(){try{applyDocStyle(fr.contentDocument,true);}catch(e){}});" +
            "    }" +
            "    try{if(fr.contentDocument&&fr.contentDocument.head)applyDocStyle(fr.contentDocument,true);}catch(e){}" +
            "  });" +
            "  document.querySelectorAll('.modalPopup,.ui-dialog,.modal-dialog,[id*=\"pnlPopup\" i],[id*=\"ModalPopup\" i]').forEach(function(el){" +
            "    var cs=window.getComputedStyle(el);" +
            "    if(!cs||cs.display==='none'||cs.visibility==='hidden')return;" +
            "    if(el.querySelector('iframe'))return;" +
            "    var txt=(el.innerText||'').trim();" +
            "    if(txt.length<30 && !el.querySelector('table'))return;" +
            "    el.style.setProperty('position','fixed','important');" +
            "    el.style.setProperty('left','2vw','important');" +
            "    el.style.setProperty('top','3vh','important');" +
            "    el.style.setProperty('width','96vw','important');" +
            "    el.style.setProperty('max-width','96vw','important');" +
            "    el.style.setProperty('max-height','88vh','important');" +
            "    el.style.setProperty('margin','0','important');" +
            "    el.style.setProperty('transform','none','important');" +
            "    el.style.setProperty('overflow','auto','important');" +
            "    el.style.setProperty('-webkit-overflow-scrolling','touch','important');" +
            "    el.style.setProperty('background','#ffffff','important');" +
            "    el.style.setProperty('z-index','99999','important');" +
            "  });" +
            "}" +
            "applyDocStyle(document,false);" +
            "fixPopups();" +
            "if(!window.__ccvModalObs){" +
            "  window.__ccvModalObs=new MutationObserver(function(){setTimeout(function(){applyDocStyle(document,false);fixPopups();},100);});" +
            "  if(document.body)window.__ccvModalObs.observe(document.body,{childList:true,subtree:true,attributes:true,attributeFilter:['style','class']});" +
            "}" +
            "})();"
        view.evaluateJavascript(legacyJs, null)
    }
}
