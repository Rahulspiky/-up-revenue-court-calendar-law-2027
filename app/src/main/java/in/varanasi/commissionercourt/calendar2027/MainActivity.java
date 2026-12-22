package in.varanasi.commissionercourt.calendar2027;

import android.annotation.SuppressLint;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageInfo;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.URLUtil;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

public class MainActivity extends AppCompatActivity {
    private static final String HOME_URL = "file:///android_asset/index.html";
    private static final String VAAD_PARTY_URL = "https://vaad.up.gov.in/Search_Party_Wise.aspx";

    private WebView webView;
    private LinearLayout externalBar;
    private TextView barTitle;
    private Button btnCaptureDate;
    private boolean isLandscapeForced = false;
    private boolean clearHistoryOnNextLoad = false;

    private String activeSyncCaseId = null;
    private String activeSyncCaseNo = "";
    private String activeSyncParty = "";
    private String pendingSyncJson = null;

    private long activeDownloadId = -1L;
    private File pendingApkFile = null;
    private boolean awaitingInstallPermission = false;
    private BroadcastReceiver downloadReceiver = null;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        externalBar = new LinearLayout(this);
        externalBar.setOrientation(LinearLayout.HORIZONTAL);
        externalBar.setBackgroundColor(Color.parseColor("#1b365d"));
        externalBar.setGravity(Gravity.CENTER_VERTICAL);
        int pad = dp(6);
        externalBar.setPadding(pad, pad, pad, pad);
        externalBar.setVisibility(View.GONE);

        Button btnBack = makeBarButton("← App", Color.WHITE, Color.parseColor("#1b365d"));
        btnBack.setOnClickListener(v -> returnToHome());

        barTitle = new TextView(this);
        barTitle.setText("Legal Portal");
        barTitle.setTextColor(Color.WHITE);
        barTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        barTitle.setPadding(dp(6), 0, dp(4), 0);
        barTitle.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        btnCaptureDate = makeBarButton("✓ Capture Date", Color.parseColor("#047857"), Color.WHITE);
        btnCaptureDate.setVisibility(View.GONE);
        btnCaptureDate.setOnClickListener(v -> captureDateFromVaadPage());

        Button btnRotate = makeBarButton("Rotate", Color.WHITE, Color.parseColor("#1b365d"));
        btnRotate.setOnClickListener(v -> {
            if (isLandscapeForced) {
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
                isLandscapeForced = false;
            } else {
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
                isLandscapeForced = true;
            }
        });

        Button btnReload = makeBarButton("↻", Color.WHITE, Color.parseColor("#1b365d"));
        btnReload.setOnClickListener(v -> {
            if (webView != null) webView.reload();
        });

        externalBar.addView(btnBack);
        externalBar.addView(barTitle);
        externalBar.addView(btnCaptureDate);
        externalBar.addView(btnRotate);
        externalBar.addView(btnReload);

        webView = new WebView(this);
        webView.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setDatabaseEnabled(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setSupportZoom(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);

        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);
        cookieManager.setAcceptThirdPartyCookies(webView, true);

        webView.addJavascriptInterface(new WebAppBridge(), "AndroidBridge");
        webView.setWebChromeClient(new WebChromeClient());
        webView.setDownloadListener((url, userAgent, contentDisposition, mimetype, contentLength) -> {
            if (url == null || !(url.startsWith("http://") || url.startsWith("https://"))) {
                return;
            }
            try {
                String fileName = URLUtil.guessFileName(url, contentDisposition, mimetype);
                DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
                String cookies = CookieManager.getInstance().getCookie(url);
                if (cookies != null && !cookies.isEmpty()) {
                    req.addRequestHeader("Cookie", cookies);
                }
                if (userAgent != null && !userAgent.isEmpty()) {
                    req.addRequestHeader("User-Agent", userAgent);
                }
                req.setTitle(fileName);
                req.setDescription("Downloading from legal portal...");
                if (mimetype != null && !mimetype.isEmpty()) {
                    req.setMimeType(mimetype);
                }
                req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName);
                DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
                if (dm != null) {
                    dm.enqueue(req);
                    Toast.makeText(MainActivity.this, "Downloading " + fileName + " to Downloads...", Toast.LENGTH_LONG).show();
                }
            } catch (Exception e) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                } catch (Exception ignored) {
                    Toast.makeText(MainActivity.this, "Could not start file download.", Toast.LENGTH_SHORT).show();
                }
            }
        });

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return false;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                boolean isLocal = url != null && url.startsWith("file:///android_asset/");
                externalBar.setVisibility(isLocal ? View.GONE : View.VISIBLE);
                if (isLocal) {
                    btnCaptureDate.setVisibility(View.GONE);
                    if (isLandscapeForced) {
                        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
                        isLandscapeForced = false;
                    }
                    if (clearHistoryOnNextLoad) {
                        view.clearHistory();
                        clearHistoryOnNextLoad = false;
                    }
                } else if (url != null) {
                    if (url.contains("vaad.up.gov.in")) {
                        barTitle.setText(activeSyncCaseId != null ? "Sync: " + activeSyncCaseNo : "Vaad UP");
                        btnCaptureDate.setVisibility(activeSyncCaseId != null ? View.VISIBLE : View.GONE);
                    } else if (url.contains("bor.up.gov.in")) {
                        barTitle.setText("Board of Revenue UP");
                        btnCaptureDate.setVisibility(View.GONE);
                    } else if (url.contains("indiacode.gov.in")) {
                        barTitle.setText("India Code");
                        btnCaptureDate.setVisibility(View.GONE);
                    } else {
                        barTitle.setText("Legal Portal");
                        btnCaptureDate.setVisibility(View.GONE);
                    }
                    injectMobileResponsiveCss(view);
                }
            }
        });

        root.addView(externalBar);
        root.addView(webView);
        setContentView(root);

        registerApkDownloadReceiver();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (webView == null) {
                    finish();
                    return;
                }
                String cur = webView.getUrl();
                boolean isLocal = cur != null && cur.startsWith("file:///android_asset/");
                if (!isLocal) {
                    if (webView.canGoBack()) {
                        webView.goBack();
                    } else {
                        returnToHome();
                    }
                    return;
                }
                if (webView.canGoBack()) {
                    webView.goBack();
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });

        webView.loadUrl(HOME_URL);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (awaitingInstallPermission && pendingApkFile != null && pendingApkFile.exists()) {
            awaitingInstallPermission = false;
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || getPackageManager().canRequestPackageInstalls()) {
                installDownloadedApk(pendingApkFile);
            } else {
                Toast.makeText(this, "Permission not granted. Enable 'Allow from this source' to install updates.", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (downloadReceiver != null) {
            try { unregisterReceiver(downloadReceiver); } catch (Exception ignored) {}
            downloadReceiver = null;
        }
    }

    private void registerApkDownloadReceiver() {
        downloadReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                long id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L);
                if (id != activeDownloadId || pendingApkFile == null) {
                    return;
                }
                DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
                if (dm == null) return;
                Cursor cursor = null;
                try {
                    cursor = dm.query(new DownloadManager.Query().setFilterById(id));
                    if (cursor != null && cursor.moveToFirst()) {
                        int statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS);
                        int status = statusIdx >= 0 ? cursor.getInt(statusIdx) : -1;
                        if (status == DownloadManager.STATUS_SUCCESSFUL && pendingApkFile.exists() && pendingApkFile.length() > 0) {
                            installDownloadedApk(pendingApkFile);
                        } else if (status == DownloadManager.STATUS_FAILED) {
                            Toast.makeText(MainActivity.this, "Update download failed. Check your internet and try again.", Toast.LENGTH_LONG).show();
                        }
                    }
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "Could not verify downloaded APK.", Toast.LENGTH_LONG).show();
                } finally {
                    if (cursor != null) cursor.close();
                }
            }
        };
        IntentFilter filter = new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(downloadReceiver, filter, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(downloadReceiver, filter);
        }
    }

    private void installDownloadedApk(File apkFile) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !getPackageManager().canRequestPackageInstalls()) {
                awaitingInstallPermission = true;
                Toast.makeText(this, "Enable 'Allow from this source' for Rajaswa Mitra, then press Back.", Toast.LENGTH_LONG).show();
                Intent permIntent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + getPackageName()));
                startActivity(permIntent);
                return;
            }
            Uri apkUri = FileProvider.getUriForFile(
                    this, getPackageName() + ".fileprovider", apkFile);
            Intent install = new Intent(Intent.ACTION_VIEW);
            install.setDataAndType(apkUri, "application/vnd.android.package-archive");
            install.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(install);
        } catch (Exception e) {
            Toast.makeText(this, "Tap the downloaded APK in notifications to install.", Toast.LENGTH_LONG).show();
        }
    }

    private class WebAppBridge {
        @JavascriptInterface
        public String getAppVersion() {
            try {
                PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
                JSONObject obj = new JSONObject();
                obj.put("versionName", pi.versionName != null ? pi.versionName : "7.3.0");
                long code = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P ? pi.getLongVersionCode() : pi.versionCode;
                obj.put("versionCode", code);
                return obj.toString();
            } catch (Exception e) {
                return "{\"versionName\":\"7.3.0\",\"versionCode\":10}";
            }
        }

        @JavascriptInterface
        public void exportTextFile(String fileName, String mimeType, String content) {
            runOnUiThread(() -> {
                try {
                    String safeName = (fileName != null && !fileName.trim().isEmpty())
                            ? fileName.replaceAll("[^a-zA-Z0-9._-]", "_")
                            : "Rajaswa_Mitra_Export.txt";
                    String safeMime = (mimeType != null && !mimeType.trim().isEmpty())
                            ? mimeType
                            : "text/plain";
                    File dlDir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
                    if (dlDir != null && !dlDir.exists()) dlDir.mkdirs();
                    File outFile = new File(dlDir, safeName);
                    try (FileOutputStream fos = new FileOutputStream(outFile)) {
                        fos.write((content != null ? content : "").getBytes(StandardCharsets.UTF_8));
                    }
                    Uri fileUri = FileProvider.getUriForFile(
                            MainActivity.this, getPackageName() + ".fileprovider", outFile);
                    Intent share = new Intent(Intent.ACTION_SEND);
                    share.setType(safeMime);
                    share.putExtra(Intent.EXTRA_STREAM, fileUri);
                    share.putExtra(Intent.EXTRA_SUBJECT, safeName);
                    share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(share, "Save or Share " + safeName));
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "Could not export file.", Toast.LENGTH_LONG).show();
                }
            });
        }

        @JavascriptInterface
        public void downloadAndInstallApk(String apkUrl) {
            runOnUiThread(() -> {
                try {
                    File dlDir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
                    if (dlDir != null && !dlDir.exists()) dlDir.mkdirs();
                    String fileName = "Rajaswa-Mitra-Update-" + System.currentTimeMillis() + ".apk";
                    pendingApkFile = new File(dlDir, fileName);

                    DownloadManager.Request req = new DownloadManager.Request(Uri.parse(apkUrl));
                    req.setTitle("Rajaswa Mitra App Update");
                    req.setDescription("Downloading latest version...");
                    req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                    req.setMimeType("application/vnd.android.package-archive");
                    req.setDestinationInExternalFilesDir(MainActivity.this, Environment.DIRECTORY_DOWNLOADS, fileName);

                    DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
                    if (dm != null) {
                        activeDownloadId = dm.enqueue(req);
                        Toast.makeText(MainActivity.this, "Downloading update... Installer will open when ready.", Toast.LENGTH_LONG).show();
                    }
                } catch (Exception e) {
                    Intent browser = new Intent(Intent.ACTION_VIEW, Uri.parse(apkUrl));
                    startActivity(browser);
                }
            });
        }

        @JavascriptInterface
        public void openVaadForCase(String caseId, String caseNo, String partyName) {
            runOnUiThread(() -> {
                activeSyncCaseId = caseId;
                activeSyncCaseNo = caseNo != null ? caseNo : "";
                activeSyncParty = partyName != null ? partyName : "";
                String copyVal = !activeSyncParty.isEmpty() ? activeSyncParty : activeSyncCaseNo;
                if (!copyVal.isEmpty()) {
                    ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) {
                        cm.setPrimaryClip(ClipData.newPlainText("Case", copyVal));
                    }
                }
                Toast.makeText(MainActivity.this,
                        "Search case on Vaad UP, then tap '✓ Capture Date' at top!",
                        Toast.LENGTH_LONG).show();
                webView.loadUrl(VAAD_PARTY_URL);
            });
        }

        @JavascriptInterface
        public String consumePendingSync() {
            String out = pendingSyncJson;
            pendingSyncJson = null;
            return out;
        }
    }

    private void captureDateFromVaadPage() {
        if (webView == null || activeSyncCaseId == null) return;
        String scraperJs = "(function(){"
                + "function toIso(d,m,y){return y+'-'+('0'+m).slice(-2)+'-'+('0'+d).slice(-2);}"
                + "var dateRe=/\\b(0?[1-9]|[12][0-9]|3[01])[\\/-](0?[1-9]|1[012])[\\/-](20[2-9][0-9])\\b/g;"
                + "var foundDate='', foundStage='';"
                + "var cells=document.querySelectorAll('td,th,span,div');"
                + "for(var i=0;i<cells.length;i++){"
                + "  var t=(cells[i].innerText||'').trim();"
                + "  if(/next\\s*(hearing)?\\s*date|अगली\\s*(सुनवाई|तिथि)/i.test(t)){"
                + "    var m=dateRe.exec(t); dateRe.lastIndex=0;"
                + "    if(!m && cells[i].nextElementSibling){ m=dateRe.exec(cells[i].nextElementSibling.innerText||''); dateRe.lastIndex=0; }"
                + "    if(m){ foundDate=toIso(m[1],m[2],m[3]); break; }"
                + "  }"
                + "}"
                + "if(!foundDate){"
                + "  var bodyTxt=document.body?document.body.innerText:'';"
                + "  var all=[]; var m;"
                + "  while((m=dateRe.exec(bodyTxt))!==null){ all.push(toIso(m[1],m[2],m[3])); }"
                + "  if(all.length){ all.sort(); foundDate=all[all.length-1]; }"
                + "}"
                + "return JSON.stringify({date:foundDate, stage:foundStage});"
                + "})();";

        webView.evaluateJavascript(scraperJs, value -> {
            try {
                if (value == null || value.equals("null")) {
                    Toast.makeText(this, "No date found yet. Search and open the case details first.", Toast.LENGTH_LONG).show();
                    return;
                }
                String unquoted = new JSONObject("{\"v\":" + value + "}").getString("v");
                JSONObject obj = new JSONObject(unquoted);
                String isoDate = obj.optString("date", "");
                String stage = obj.optString("stage", "");
                if (isoDate.isEmpty()) {
                    Toast.makeText(this, "No hearing date visible on screen yet. Open the case result first.", Toast.LENGTH_LONG).show();
                    return;
                }
                JSONObject payload = new JSONObject();
                payload.put("caseId", activeSyncCaseId);
                payload.put("date", isoDate);
                payload.put("stage", stage);
                pendingSyncJson = payload.toString();
                activeSyncCaseId = null;
                Toast.makeText(this, "Captured Next Date: " + isoDate, Toast.LENGTH_SHORT).show();
                returnToHome();
            } catch (Exception e) {
                Toast.makeText(this, "Could not read date from page. Try opening case details.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void returnToHome() {
        activeSyncCaseId = null;
        clearHistoryOnNextLoad = true;
        if (isLandscapeForced) {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
            isLandscapeForced = false;
        }
        if (webView != null) {
            webView.loadUrl(HOME_URL);
        }
    }

    private void injectMobileResponsiveCss(WebView view) {
        String js = "(function(){"
                + "var m=document.querySelector('meta[name=viewport]');"
                + "if(!m){m=document.createElement('meta');m.name='viewport';document.head.appendChild(m);}"
                + "m.content='width=device-width, initial-scale=1.0, maximum-scale=3.0, user-scalable=yes';"
                + "if(!document.getElementById('ccv-mobile-fit')){"
                + "var s=document.createElement('style');s.id='ccv-mobile-fit';"
                + "s.textContent='html,body{max-width:100vw !important;overflow-x:auto !important;box-sizing:border-box !important;}'"
                + "+'table,div,form,section{max-width:100% !important;box-sizing:border-box !important;}'"
                + "+'input[type=text],input[type=date],select,textarea{max-width:100% !important;min-height:36px !important;font-size:14px !important;}'"
                + "+'img{max-width:100% !important;height:auto !important;}';"
                + "document.head.appendChild(s);}"
                + "})();";
        view.evaluateJavascript(js, null);
    }

    private Button makeBarButton(String label, int bgColor, int textColor) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(textColor);
        b.setBackgroundColor(bgColor);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        int hp = dp(8);
        int vp = dp(4);
        b.setPadding(hp, vp, hp, vp);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(34));
        lp.setMargins(dp(3), 0, dp(3), 0);
        b.setLayoutParams(lp);
        return b;
    }

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }
}
