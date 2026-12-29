using System;
using System.Diagnostics;
using System.Drawing;
using System.IO;
using System.Reflection;
using System.Text.Json;
using System.Windows.Forms;
using Microsoft.Web.WebView2.Core;
using Microsoft.Web.WebView2.WinForms;

namespace RajaswaMitra;

public sealed class MainForm : Form
{
    private const string LocalOrigin = "https://app.rajaswamitra.local";
    private const string LocalAppUrl = "https://app.rajaswamitra.local/index.html";

    private const string ContentSecurityPolicy =
        "default-src 'self' https://app.rajaswamitra.local data: blob:; " +
        "script-src 'self' 'unsafe-inline' https://app.rajaswamitra.local; " +
        "style-src 'self' 'unsafe-inline' https://app.rajaswamitra.local; " +
        "font-src 'self' data:; " +
        "img-src 'self' data: blob: https:; " +
        "connect-src 'self' https://generativelanguage.googleapis.com https://api.github.com https://vedicscriptures.github.io https://dummyjson.com; " +
        "frame-ancestors 'none';";

    private static readonly string[] ExternalBrowserDomains =
    {
        "github.com",
        "linkedin.com",
        "wa.me",
        "api.whatsapp.com",
        "razorpay.com",
        "cashfree.com",
        "accounts.google.com",
        "gemini.google.com",
        "drive.google.com"
    };

    private readonly WebView2 webView;
    private readonly Panel topBar;
    private readonly Label statusLabel;
    private readonly byte[] embeddedHtmlBytes;
    private readonly Icon? appIcon;

    public MainForm()
    {
        Text = "Rajaswa Mitra (राजस्व मित्र) — UP Revenue & eCourts Companion";
        Width = 1280;
        Height = 820;
        MinimumSize = new Size(920, 620);
        StartPosition = FormStartPosition.CenterScreen;
        BackColor = Color.FromArgb(15, 43, 91);

        embeddedHtmlBytes = LoadEmbeddedHtmlBytes();
        CleanupLegacyDiskHtml();

        // Load embedded icon cleanly
        try
        {
            using var iconStream = Assembly.GetExecutingAssembly().GetManifestResourceStream("RajaswaMitra.app.ico");
            if (iconStream != null)
            {
                appIcon = new Icon(iconStream);
                Icon = appIcon;
            }
        }
        catch { }

        // Top quick-action bar
        topBar = new Panel
        {
            Dock = DockStyle.Top,
            Height = 42,
            BackColor = Color.FromArgb(15, 43, 91),
            Padding = new Padding(8, 5, 8, 5)
        };

        var flow = new FlowLayoutPanel
        {
            Dock = DockStyle.Left,
            AutoSize = true,
            FlowDirection = FlowDirection.LeftToRight,
            WrapContents = false,
            BackColor = Color.Transparent
        };

        var btnHome = MakeToolbarButton("Home", Color.FromArgb(212, 160, 23), Color.FromArgb(15, 43, 91));
        btnHome.Click += (_, _) => NavigateLocalApp();

        var btnVaad = MakeToolbarButton("Vaad UP", Color.FromArgb(30, 64, 130), Color.White);
        btnVaad.Click += (_, _) => NavigateUrl("https://vaad.up.gov.in/");

        var btnEcourts = MakeToolbarButton("eCourts 2.0", Color.FromArgb(30, 64, 130), Color.White);
        btnEcourts.Click += (_, _) => NavigateUrl("https://ecourts.gov.in/ecourts2.0/?p=dist_court");

        var btnBhulekh = MakeToolbarButton("Bhulekh", Color.FromArgb(30, 64, 130), Color.White);
        btnBhulekh.Click += (_, _) => NavigateUrl("https://upbhulekh.gov.in/");

        var btnWhatsApp = MakeToolbarButton("WhatsApp", Color.FromArgb(21, 128, 61), Color.White);
        btnWhatsApp.Click += (_, _) => NavigateUrl("https://web.whatsapp.com/");

        var btnReload = MakeToolbarButton("Reload", Color.FromArgb(51, 65, 85), Color.White);
        btnReload.Click += (_, _) =>
        {
            webView?.CoreWebView2?.Reload();
        };

        var btnLicense = MakeToolbarButton("License", Color.FromArgb(146, 64, 14), Color.White);
        btnLicense.Click += (_, _) =>
        {
            using var dlg = new LicenseDialog(requiredToContinue: false);
            dlg.ShowDialog(this);
            RefreshStatusLabel();
        };

        flow.Controls.Add(btnHome);
        flow.Controls.Add(btnVaad);
        flow.Controls.Add(btnEcourts);
        flow.Controls.Add(btnBhulekh);
        flow.Controls.Add(btnWhatsApp);
        flow.Controls.Add(btnReload);
        flow.Controls.Add(btnLicense);

        statusLabel = new Label
        {
            Dock = DockStyle.Right,
            AutoSize = false,
            Width = 390,
            TextAlign = ContentAlignment.MiddleRight,
            ForeColor = Color.FromArgb(226, 232, 240),
            Font = new Font("Segoe UI", 8.5f, FontStyle.Regular)
        };
        RefreshStatusLabel();

        topBar.Controls.Add(flow);
        topBar.Controls.Add(statusLabel);

        webView = new WebView2
        {
            Dock = DockStyle.Fill,
            DefaultBackgroundColor = Color.FromArgb(245, 247, 251)
        };

        Controls.Add(webView);
        Controls.Add(topBar);

        Load += async (_, _) => await InitializeWebViewAsync();
    }

    private void RefreshStatusLabel()
    {
        var st = LicenseManager.GetCurrentStatus();
        statusLabel.Text = $"Adv. Rahul Sharma, Varanasi • {st.StatusLabel}";
    }

    private static Button MakeToolbarButton(string text, Color bg, Color fg)
    {
        var btn = new Button
        {
            Text = text,
            AutoSize = true,
            Height = 30,
            FlatStyle = FlatStyle.Flat,
            BackColor = bg,
            ForeColor = fg,
            Font = new Font("Segoe UI", 8.5f, FontStyle.Bold),
            Margin = new Padding(0, 1, 6, 1),
            Padding = new Padding(8, 0, 8, 0),
            Cursor = Cursors.Hand
        };
        btn.FlatAppearance.BorderSize = 0;
        return btn;
    }

    private async System.Threading.Tasks.Task InitializeWebViewAsync()
    {
        try
        {
            // Persistent browser profile in %LocalAppData%\RajaswaMitra\WebView2Data
            // Keeps Case Diary, Saved Pleadings, WhatsApp Web login, and settings across restarts.
            string userDataDir = Path.Combine(
                Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
                "RajaswaMitra",
                "WebView2Data"
            );
            Directory.CreateDirectory(userDataDir);

            var env = await CoreWebView2Environment.CreateAsync(null, userDataDir);
            await webView.EnsureCoreWebView2Async(env);

            // Hardened WebView2 security settings
            var settings = webView.CoreWebView2.Settings;
            settings.AreDefaultScriptDialogsEnabled = true;
            settings.IsStatusBarEnabled = false;
            settings.AreDevToolsEnabled = false;
            settings.AreBrowserAcceleratorKeysEnabled = false;
            settings.AreDefaultContextMenusEnabled = false;
            settings.IsGeneralAutofillEnabled = false;
            settings.IsPasswordAutosaveEnabled = false;
            settings.IsZoomControlEnabled = true;

            // Serve index.html strictly from compiled in-memory embedded resource (ZERO plain-text HTML on disk!)
            webView.CoreWebView2.AddWebResourceRequestedFilter(
                $"{LocalOrigin}/*",
                CoreWebView2WebResourceContext.All
            );
            webView.CoreWebView2.WebResourceRequested += (_, e) =>
            {
                if (!Uri.TryCreate(e.Request.Uri, UriKind.Absolute, out var reqUri))
                {
                    return;
                }
                if (!string.Equals(reqUri.Scheme, Uri.UriSchemeHttps, StringComparison.OrdinalIgnoreCase) ||
                    !string.Equals(reqUri.Host, "app.rajaswamitra.local", StringComparison.OrdinalIgnoreCase))
                {
                    return;
                }

                string path = reqUri.AbsolutePath;
                if (path == "/" || path.Equals("/index.html", StringComparison.OrdinalIgnoreCase))
                {
                    string headers =
                        "Content-Type: text/html; charset=utf-8\r\n" +
                        "X-Content-Type-Options: nosniff\r\n" +
                        "Referrer-Policy: no-referrer\r\n" +
                        $"Content-Security-Policy: {ContentSecurityPolicy}";
                    e.Response = webView.CoreWebView2.Environment.CreateWebResourceResponse(
                        new MemoryStream(embeddedHtmlBytes, writable: false),
                        200,
                        "OK",
                        headers
                    );
                }
                else
                {
                    e.Response = webView.CoreWebView2.Environment.CreateWebResourceResponse(
                        Stream.Null,
                        404,
                        "Not Found",
                        "Content-Type: text/plain; charset=utf-8"
                    );
                }
            };

            // Strict Navigation guard: block file://, javascript:, cmd:, ms-msdt:, etc.
            webView.CoreWebView2.NavigationStarting += (_, e) =>
            {
                string url = e.Uri ?? string.Empty;
                if (string.IsNullOrEmpty(url))
                {
                    return;
                }

                if (ShouldOpenInExternalBrowser(url))
                {
                    e.Cancel = true;
                    OpenInDefaultBrowser(url);
                    return;
                }

                if (!IsAllowedInAppNavigation(url))
                {
                    e.Cancel = true;
                    return;
                }
            };

            // Handle popups safely: open external sites in system browser, internal links in WebView
            webView.CoreWebView2.NewWindowRequested += (_, e) =>
            {
                e.Handled = true;
                string url = e.Uri ?? string.Empty;
                if (string.IsNullOrWhiteSpace(url) || url.Equals("about:blank", StringComparison.OrdinalIgnoreCase))
                {
                    return;
                }
                if (ShouldOpenInExternalBrowser(url))
                {
                    OpenInDefaultBrowser(url);
                    return;
                }
                if (!IsAllowedInAppNavigation(url))
                {
                    return;
                }
                webView?.CoreWebView2?.Navigate(url);
            };

            // Trusted origin-checked bridge for native Windows Legal-Size Print & License Dialog
            webView.CoreWebView2.WebMessageReceived += (_, e) =>
            {
                if (!IsTrustedLocalOrigin(e.Source))
                {
                    return;
                }
                HandleTrustedWebMessage(e.WebMessageAsJson);
            };

            // Handle file downloads (cause lists, court orders, diary JSON backups) cleanly
            webView.CoreWebView2.DownloadStarting += (_, e) =>
            {
                string downloads = Path.Combine(
                    Environment.GetFolderPath(Environment.SpecialFolder.UserProfile),
                    "Downloads"
                );
                Directory.CreateDirectory(downloads);
                string fileName = Path.GetFileName(e.ResultFilePath);
                if (string.IsNullOrWhiteSpace(fileName))
                {
                    fileName = $"RajaswaMitra_{DateTime.Now:yyyyMMdd_HHmmss}.pdf";
                }
                e.ResultFilePath = Path.Combine(downloads, fileName);
                e.Handled = false;
            };

            webView.CoreWebView2.NavigationCompleted += (_, _) =>
            {
                if (IsTrustedLocalOrigin(webView?.CoreWebView2?.Source))
                {
                    PushWindowsPrivacyStateToWeb();
                }
            };

            NavigateLocalApp();
        }
        catch (WebView2RuntimeNotFoundException)
        {
            MessageBox.Show(
                "Microsoft Edge WebView2 Runtime is required to run Rajaswa Mitra.\n\nClick OK to open the official Microsoft download page.",
                "Rajaswa Mitra — WebView2 Required",
                MessageBoxButtons.OK,
                MessageBoxIcon.Information
            );
            OpenInDefaultBrowser("https://developer.microsoft.com/en-us/microsoft-edge/webview2/");
            Close();
        }
        catch (Exception ex)
        {
            MessageBox.Show(
                $"Failed to start Rajaswa Mitra Desktop:\n\n{ex.Message}",
                "Rajaswa Mitra Error",
                MessageBoxButtons.OK,
                MessageBoxIcon.Error
            );
        }
    }

    private void HandleTrustedWebMessage(string json)
    {
        try
        {
            using var doc = JsonDocument.Parse(json);
            var root = doc.RootElement;
            if (!root.TryGetProperty("type", out var typeProp))
            {
                return;
            }
            string msgType = typeProp.GetString() ?? string.Empty;

            if (msgType == "printDraft")
            {
                string title = root.TryGetProperty("title", out var t) ? (t.GetString() ?? "Rajaswa Mitra Pleading") : "Rajaswa Mitra Pleading";
                string html = root.TryGetProperty("html", out var h) ? (h.GetString() ?? string.Empty) : string.Empty;
                if (!string.IsNullOrWhiteSpace(html))
                {
                    BeginInvoke(() => ShowNativePrintPreview(title, html));
                }
            }
            else if (msgType == "openLicense")
            {
                BeginInvoke(() =>
                {
                    using var dlg = new LicenseDialog(requiredToContinue: false);
                    dlg.ShowDialog(this);
                    RefreshStatusLabel();
                });
            }
            else if (msgType == "getGoogleStatus")
            {
                BeginInvoke(() => PushWindowsPrivacyStateToWeb());
            }
            else if (msgType == "googleSignIn")
            {
                BeginInvoke(() =>
                {
                    using var dlg = new GoogleSyncDialog();
                    dlg.ShowDialog(this);
                    PushWindowsPrivacyStateToWeb();
                });
            }
            else if (msgType == "googleSignOut")
            {
                BeginInvoke(() =>
                {
                    WindowsGoogleAuth.SignOut();
                    PushWindowsPrivacyStateToWeb();
                    ShowWebToast("Signed out of Windows Google/Cloud Sync.", "ok");
                });
            }
            else if (msgType == "cloudBackup")
            {
                string payload = root.TryGetProperty("payload", out var p) ? (p.GetString() ?? string.Empty) : string.Empty;
                bool interactive = root.TryGetProperty("interactive", out var iv) && iv.ValueKind == JsonValueKind.True;
                if (!string.IsNullOrWhiteSpace(payload))
                {
                    _ = Task.Run(async () =>
                    {
                        var res = await WindowsGoogleAuth.BackupVaultAsync(payload);
                        SafeUiInvoke(() =>
                        {
                            PushWindowsPrivacyStateToWeb();
                            if (interactive || !res.Ok)
                            {
                                ShowWebToast(res.Message, res.Ok ? "ok" : "err");
                            }
                        });
                    });
                }
            }
            else if (msgType == "cloudRestore")
            {
                _ = Task.Run(async () =>
                {
                    var res = await WindowsGoogleAuth.RestoreVaultAsync();
                    SafeUiInvoke(() =>
                    {
                        if (res.Ok && !string.IsNullOrWhiteSpace(res.VaultJson))
                        {
                            string b64 = Convert.ToBase64String(System.Text.Encoding.UTF8.GetBytes(res.VaultJson));
                            _ = webView?.CoreWebView2?.ExecuteScriptAsync(
                                $"window.onCloudBackupRestoredBase64 && window.onCloudBackupRestoredBase64('{b64}');"
                            );
                        }
                        ShowWebToast(res.Message, res.Ok ? "ok" : "err");
                        PushWindowsPrivacyStateToWeb();
                    });
                });
            }
        }
        catch { }
    }

    private void SafeUiInvoke(Action action)
    {
        try
        {
            if (IsDisposed || !IsHandleCreated) return;
            BeginInvoke(action);
        }
        catch { }
    }

    private void PushWindowsPrivacyStateToWeb()
    {
        try
        {
            var core = webView?.CoreWebView2;
            if (core == null) return;
            string stateJson = JsonSerializer.Serialize(WindowsGoogleAuth.BuildUiStateObject());
            _ = core.ExecuteScriptAsync(
                $"window.__winPrivacyState = {stateJson}; if (typeof window.refreshPrivacyUI === 'function') window.refreshPrivacyUI();"
            );
        }
        catch { }
    }

    private void ShowWebToast(string message, string kind)
    {
        try
        {
            var core = webView?.CoreWebView2;
            if (core == null) return;
            string msgJson = JsonSerializer.Serialize(message);
            string kindJson = JsonSerializer.Serialize(kind);
            _ = core.ExecuteScriptAsync(
                $"if (typeof toast === 'function') toast({msgJson}, {kindJson});"
            );
        }
        catch { }
    }

    private void ShowNativePrintPreview(string title, string html)
    {
        using var preview = new Form
        {
            Text = $"Print Legal Pleading — {title}",
            Width = 900,
            Height = 760,
            StartPosition = FormStartPosition.CenterParent
        };

        var printView = new WebView2 { Dock = DockStyle.Fill };
        preview.Controls.Add(printView);

        preview.Load += async (_, _) =>
        {
            try
            {
                string printDataDir = Path.Combine(
                    Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
                    "RajaswaMitra",
                    "WebView2Data"
                );
                var env = await CoreWebView2Environment.CreateAsync(null, printDataDir);
                await printView.EnsureCoreWebView2Async(env);
                printView.CoreWebView2.Settings.AreDevToolsEnabled = false;
                printView.CoreWebView2.NavigationCompleted += (_, _) =>
                {
                    try { printView.CoreWebView2.ShowPrintUI(CoreWebView2PrintDialogKind.Browser); } catch { }
                };
                printView.CoreWebView2.NavigateToString(html);
            }
            catch (Exception ex)
            {
                MessageBox.Show($"Could not open print preview: {ex.Message}", "Print Error", MessageBoxButtons.OK, MessageBoxIcon.Error);
            }
        };

        preview.ShowDialog(this);
    }

    private static byte[] LoadEmbeddedHtmlBytes()
    {
        using var stream = Assembly.GetExecutingAssembly().GetManifestResourceStream("RajaswaMitra.index.html")
            ?? throw new InvalidOperationException("Embedded RajaswaMitra.index.html resource not found.");
        using var ms = new MemoryStream();
        stream.CopyTo(ms);
        return ms.ToArray();
    }

    private static void CleanupLegacyDiskHtml()
    {
        // Remove legacy plain-text index.html left on disk by v11.0.x so it cannot be tampered with.
        try
        {
            string legacyHtml = Path.Combine(
                Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
                "RajaswaMitra",
                "app",
                "index.html"
            );
            if (File.Exists(legacyHtml))
            {
                File.Delete(legacyHtml);
            }
        }
        catch { }
    }

    private void NavigateLocalApp()
    {
        webView?.CoreWebView2?.Navigate(LocalAppUrl);
    }

    private void NavigateUrl(string url)
    {
        if (webView?.CoreWebView2 != null && IsAllowedInAppNavigation(url))
        {
            webView.CoreWebView2.Navigate(url);
        }
    }

    private static bool IsTrustedLocalOrigin(string? source)
    {
        if (string.IsNullOrWhiteSpace(source) || !Uri.TryCreate(source, UriKind.Absolute, out var uri))
        {
            return false;
        }
        return string.Equals(uri.Scheme, Uri.UriSchemeHttps, StringComparison.OrdinalIgnoreCase) &&
               string.Equals(uri.Host, "app.rajaswamitra.local", StringComparison.OrdinalIgnoreCase);
    }

    private static bool IsAllowedInAppNavigation(string url)
    {
        if (url.Equals("about:blank", StringComparison.OrdinalIgnoreCase))
        {
            return true;
        }
        if (!Uri.TryCreate(url, UriKind.Absolute, out var uri))
        {
            return false;
        }
        return string.Equals(uri.Scheme, Uri.UriSchemeHttps, StringComparison.OrdinalIgnoreCase) ||
               string.Equals(uri.Scheme, Uri.UriSchemeHttp, StringComparison.OrdinalIgnoreCase);
    }

    private static bool ShouldOpenInExternalBrowser(string url)
    {
        if (!Uri.TryCreate(url, UriKind.Absolute, out var uri))
        {
            return false;
        }
        if (string.Equals(uri.Scheme, "mailto", StringComparison.OrdinalIgnoreCase) ||
            string.Equals(uri.Scheme, "tel", StringComparison.OrdinalIgnoreCase))
        {
            return true;
        }
        string host = uri.Host;
        foreach (string domain in ExternalBrowserDomains)
        {
            if (host.Equals(domain, StringComparison.OrdinalIgnoreCase) ||
                host.EndsWith("." + domain, StringComparison.OrdinalIgnoreCase))
            {
                return true;
            }
        }
        return false;
    }

    private static void OpenInDefaultBrowser(string url)
    {
        if (!Uri.TryCreate(url, UriKind.Absolute, out var uri))
        {
            return;
        }
        bool safeScheme =
            string.Equals(uri.Scheme, Uri.UriSchemeHttps, StringComparison.OrdinalIgnoreCase) ||
            string.Equals(uri.Scheme, Uri.UriSchemeHttp, StringComparison.OrdinalIgnoreCase) ||
            string.Equals(uri.Scheme, "mailto", StringComparison.OrdinalIgnoreCase) ||
            string.Equals(uri.Scheme, "tel", StringComparison.OrdinalIgnoreCase);
        if (!safeScheme)
        {
            return;
        }
        try
        {
            Process.Start(new ProcessStartInfo(uri.AbsoluteUri) { UseShellExecute = true });
        }
        catch { }
    }

    protected override void OnFormClosed(FormClosedEventArgs e)
    {
        appIcon?.Dispose();
        webView?.Dispose();
        base.OnFormClosed(e);
    }
}
