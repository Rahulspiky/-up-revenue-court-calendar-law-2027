package in.varanasi.commissionercourt.calendar2027;

import android.annotation.SuppressLint;
import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    private static final String HOME_URL = "file:///android_asset/index.html";
    private WebView webView;
    private LinearLayout externalBar;
    private boolean isLandscapeForced = false;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        // Native Top Bar (only visible when viewing external portals like vaad.up.gov.in)
        externalBar = new LinearLayout(this);
        externalBar.setOrientation(LinearLayout.HORIZONTAL);
        externalBar.setBackgroundColor(Color.parseColor("#1b365d"));
        externalBar.setGravity(Gravity.CENTER_VERTICAL);
        int pad = dp(8);
        externalBar.setPadding(pad, pad, pad, pad);
        externalBar.setVisibility(View.GONE);

        Button btnBack = makeBarButton("← Calendar");
        btnBack.setOnClickListener(v -> returnToHome());

        TextView title = new TextView(this);
        title.setText("Vaad UP Portal");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        title.setPadding(dp(10), 0, dp(6), 0);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        title.setLayoutParams(titleLp);

        Button btnRotate = makeBarButton("Rotate");
        btnRotate.setOnClickListener(v -> {
            if (isLandscapeForced) {
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
                isLandscapeForced = false;
            } else {
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
                isLandscapeForced = true;
            }
        });

        Button btnReload = makeBarButton("Reload");
        btnReload.setOnClickListener(v -> {
            if (webView != null) webView.reload();
        });

        externalBar.addView(btnBack);
        externalBar.addView(title);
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

        webView.setWebChromeClient(new WebChromeClient());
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
                if (isLocal && isLandscapeForced) {
                    setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
                    isLandscapeForced = false;
                }
                if (!isLocal && url != null && url.contains("vaad.up.gov.in")) {
                    injectMobileResponsiveCss(view);
                }
            }
        });

        root.addView(externalBar);
        root.addView(webView);
        setContentView(root);

        // Modern AndroidX Back Handler (works reliably on Android 13, 14, 15, 16 gesture & 3-button nav)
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

    private void returnToHome() {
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
                + "s.textContent='html,body{max-width:100vw !important;overflow-x:auto !important;margin:0 !important;padding:4px !important;box-sizing:border-box !important;}'"
                + "+'table,div,form,section{max-width:100% !important;box-sizing:border-box !important;}'"
                + "+'input[type=text],input[type=date],select,textarea{max-width:100% !important;min-height:36px !important;font-size:14px !important;}'"
                + "+'img{max-width:100% !important;height:auto !important;}';"
                + "document.head.appendChild(s);}"
                + "})();";
        view.evaluateJavascript(js, null);
    }

    private Button makeBarButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(Color.parseColor("#1b365d"));
        b.setBackgroundColor(Color.WHITE);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        int hp = dp(10);
        int vp = dp(4);
        b.setPadding(hp, vp, hp, vp);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(34));
        lp.setMargins(dp(4), 0, dp(4), 0);
        b.setLayoutParams(lp);
        return b;
    }

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }
}
