using System.Diagnostics;
using System.Net;
using System.Net.Http;
using System.Net.Http.Headers;
using System.Net.Sockets;
using System.Security.Cryptography;
using System.Text;
using System.Text.Json;

namespace RajaswaMitra;

public sealed class GoogleAuthState
{
    public string Mode { get; set; } = "none"; // "oauth", "folder", or "none"
    public string ClientId { get; set; } = string.Empty;
    public string ClientSecret { get; set; } = string.Empty;
    public string AccessToken { get; set; } = string.Empty;
    public string RefreshToken { get; set; } = string.Empty;
    public DateTimeOffset ExpiresAtUtc { get; set; } = DateTimeOffset.MinValue;
    public string UserName { get; set; } = string.Empty;
    public string UserEmail { get; set; } = string.Empty;
    public string SyncFolderPath { get; set; } = string.Empty;
    public string LastCloudSync { get; set; } = string.Empty;

    public bool IsSignedIn =>
        (Mode == "oauth" && !string.IsNullOrWhiteSpace(RefreshToken)) ||
        (Mode == "folder" && !string.IsNullOrWhiteSpace(SyncFolderPath) && Directory.Exists(SyncFolderPath));
}

public static class WindowsGoogleAuth
{
    // Optional: Adv. Rahul Sharma can pre-fill a Google Cloud "Desktop app" OAuth Client ID here
    // so every Windows user gets 1-click browser Google Sign-In without entering a Client ID.
    private const string DefaultDesktopClientId = "";
    private const string DefaultDesktopClientSecret = "";

    private const string VaultFileName = "rajaswa_mitra_vault.json";
    private static readonly HttpClient Http = new() { Timeout = TimeSpan.FromSeconds(30) };

    private static string StateFilePath => Path.Combine(
        Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
        "RajaswaMitra",
        "google_auth.dat"
    );

    public static GoogleAuthState LoadState()
    {
        try
        {
            if (File.Exists(StateFilePath))
            {
                byte[] encrypted = File.ReadAllBytes(StateFilePath);
                byte[] plain = ProtectedData.Unprotect(encrypted, null, DataProtectionScope.CurrentUser);
                var st = JsonSerializer.Deserialize<GoogleAuthState>(Encoding.UTF8.GetString(plain));
                if (st != null)
                {
                    if (string.IsNullOrWhiteSpace(st.ClientId) && !string.IsNullOrWhiteSpace(DefaultDesktopClientId))
                    {
                        st.ClientId = DefaultDesktopClientId;
                        st.ClientSecret = DefaultDesktopClientSecret;
                    }
                    return st;
                }
            }
        }
        catch { }

        return new GoogleAuthState
        {
            ClientId = DefaultDesktopClientId,
            ClientSecret = DefaultDesktopClientSecret
        };
    }

    public static void SaveState(GoogleAuthState st)
    {
        try
        {
            string? dir = Path.GetDirectoryName(StateFilePath);
            if (!string.IsNullOrEmpty(dir)) Directory.CreateDirectory(dir);
            byte[] plain = Encoding.UTF8.GetBytes(JsonSerializer.Serialize(st));
            byte[] encrypted = ProtectedData.Protect(plain, null, DataProtectionScope.CurrentUser);
            File.WriteAllBytes(StateFilePath, encrypted);
        }
        catch { }
    }

    public static void SignOut()
    {
        var st = LoadState();
        st.Mode = "none";
        st.AccessToken = string.Empty;
        st.RefreshToken = string.Empty;
        st.ExpiresAtUtc = DateTimeOffset.MinValue;
        st.UserName = string.Empty;
        st.UserEmail = string.Empty;
        st.SyncFolderPath = string.Empty;
        st.LastCloudSync = string.Empty;
        SaveState(st);
    }

    public static string? DetectDefaultCloudSyncFolder()
    {
        string userProfile = Environment.GetFolderPath(Environment.SpecialFolder.UserProfile);
        string[] candidates =
        {
            @"G:\My Drive",
            Path.Combine(userProfile, "Google Drive", "My Drive"),
            Path.Combine(userProfile, "Google Drive"),
            Path.Combine(userProfile, "OneDrive"),
            Environment.GetFolderPath(Environment.SpecialFolder.MyDocuments)
        };
        foreach (string c in candidates)
        {
            if (!string.IsNullOrWhiteSpace(c) && Directory.Exists(c))
            {
                return Path.Combine(c, "RajaswaMitra_Backup");
            }
        }
        return null;
    }

    public static GoogleAuthState ConnectCloudFolder(string folderPath)
    {
        Directory.CreateDirectory(folderPath);
        var st = LoadState();
        st.Mode = "folder";
        st.SyncFolderPath = folderPath;
        st.UserName = "Windows Cloud Folder Sync";
        st.UserEmail = folderPath;
        SaveState(st);
        return st;
    }

    public static object BuildUiStateObject()
    {
        var st = LoadState();
        return new
        {
            appLock = false,
            screenShield = false,
            googleClientConfigured = !string.IsNullOrWhiteSpace(st.ClientId),
            signedIn = st.IsSignedIn,
            userName = st.IsSignedIn ? (string.IsNullOrWhiteSpace(st.UserName) ? "Signed In" : st.UserName) : "",
            userEmail = st.IsSignedIn ? st.UserEmail : "",
            lastCloudSync = st.LastCloudSync ?? "",
            syncMode = st.Mode,
            platform = "windows"
        };
    }

    public static async Task<(bool Ok, string Message, GoogleAuthState State)> SignInWithBrowserOAuthAsync(
        string clientId,
        string clientSecret,
        CancellationToken ct = default)
    {
        clientId = (clientId ?? string.Empty).Trim();
        clientSecret = (clientSecret ?? string.Empty).Trim();
        if (string.IsNullOrWhiteSpace(clientId))
        {
            return (false, "Please enter a Google Cloud Desktop OAuth Client ID first.", LoadState());
        }

        int port = GetFreeLoopbackPort();
        string redirectUri = $"http://127.0.0.1:{port}/oauth2callback";
        string stateNonce = Base64UrlEncode(RandomNumberGenerator.GetBytes(24));
        string codeVerifier = Base64UrlEncode(RandomNumberGenerator.GetBytes(48));
        string codeChallenge = Base64UrlEncode(SHA256.HashData(Encoding.ASCII.GetBytes(codeVerifier)));

        string scope = "openid email profile https://www.googleapis.com/auth/drive.appdata";
        string authUrl = "https://accounts.google.com/o/oauth2/v2/auth"
            + "?client_id=" + Uri.EscapeDataString(clientId)
            + "&redirect_uri=" + Uri.EscapeDataString(redirectUri)
            + "&response_type=code"
            + "&scope=" + Uri.EscapeDataString(scope)
            + "&state=" + Uri.EscapeDataString(stateNonce)
            + "&code_challenge=" + Uri.EscapeDataString(codeChallenge)
            + "&code_challenge_method=S256"
            + "&access_type=offline"
            + "&prompt=consent";

        using var listener = new HttpListener();
        listener.Prefixes.Add($"http://127.0.0.1:{port}/");
        listener.Start();

        Process.Start(new ProcessStartInfo { FileName = authUrl, UseShellExecute = true });

        using var timeoutCts = CancellationTokenSource.CreateLinkedTokenSource(ct);
        timeoutCts.CancelAfter(TimeSpan.FromMinutes(3));

        HttpListenerContext ctx;
        try
        {
            ctx = await listener.GetContextAsync().WaitAsync(timeoutCts.Token);
        }
        catch (OperationCanceledException)
        {
            return (false, "Google Sign-In timed out or was cancelled.", LoadState());
        }

        string? returnedState = ctx.Request.QueryString["state"];
        string? code = ctx.Request.QueryString["code"];
        string? error = ctx.Request.QueryString["error"];

        string htmlResp = string.IsNullOrWhiteSpace(error) && !string.IsNullOrWhiteSpace(code)
            ? "<html><body style='font-family:Segoe UI,sans-serif;text-align:center;padding:40px;background:#0b172b;color:#fff;'><h2>&#9989; Signed in to Rajaswa Mitra!</h2><p>You can close this browser tab and return to the Rajaswa Mitra desktop app.</p></body></html>"
            : $"<html><body style='font-family:Segoe UI,sans-serif;text-align:center;padding:40px;background:#0b172b;color:#fff;'><h2>Sign-In Cancelled</h2><p>{WebUtility.HtmlEncode(error ?? "Authorization failed")}</p></body></html>";

        byte[] respBytes = Encoding.UTF8.GetBytes(htmlResp);
        ctx.Response.ContentType = "text/html; charset=utf-8";
        ctx.Response.ContentLength64 = respBytes.Length;
        await ctx.Response.OutputStream.WriteAsync(respBytes, ct);
        ctx.Response.OutputStream.Close();
        listener.Stop();

        if (!string.IsNullOrWhiteSpace(error) || string.IsNullOrWhiteSpace(code) || returnedState != stateNonce)
        {
            return (false, $"Google Sign-In did not complete ({error ?? "invalid state"}).", LoadState());
        }

        // Exchange authorization code for tokens
        var formFields = new List<KeyValuePair<string, string>>
        {
            new("code", code),
            new("client_id", clientId),
            new("redirect_uri", redirectUri),
            new("grant_type", "authorization_code"),
            new("code_verifier", codeVerifier)
        };
        if (!string.IsNullOrWhiteSpace(clientSecret))
        {
            formFields.Add(new("client_secret", clientSecret));
        }

        using var tokenResp = await Http.PostAsync("https://oauth2.googleapis.com/token", new FormUrlEncodedContent(formFields), ct);
        string tokenBody = await tokenResp.Content.ReadAsStringAsync(ct);
        if (!tokenResp.IsSuccessStatusCode)
        {
            return (false, $"Google token exchange failed ({(int)tokenResp.StatusCode}). Check your Desktop OAuth Client ID/Secret.", LoadState());
        }

        using var tokenDoc = JsonDocument.Parse(tokenBody);
        var root = tokenDoc.RootElement;
        string accessToken = root.TryGetProperty("access_token", out var at) ? (at.GetString() ?? "") : "";
        string refreshToken = root.TryGetProperty("refresh_token", out var rt) ? (rt.GetString() ?? "") : "";
        int expiresIn = root.TryGetProperty("expires_in", out var ex) ? ex.GetInt32() : 3500;

        // Fetch profile email & name
        string userName = "Google User";
        string userEmail = "";
        try
        {
            using var req = new HttpRequestMessage(HttpMethod.Get, "https://www.googleapis.com/oauth2/v3/userinfo");
            req.Headers.Authorization = new AuthenticationHeaderValue("Bearer", accessToken);
            using var uResp = await Http.SendAsync(req, ct);
            if (uResp.IsSuccessStatusCode)
            {
                using var uDoc = JsonDocument.Parse(await uResp.Content.ReadAsStringAsync(ct));
                if (uDoc.RootElement.TryGetProperty("name", out var n)) userName = n.GetString() ?? userName;
                if (uDoc.RootElement.TryGetProperty("email", out var em)) userEmail = em.GetString() ?? "";
            }
        }
        catch { }

        var st = LoadState();
        st.Mode = "oauth";
        st.ClientId = clientId;
        st.ClientSecret = clientSecret;
        st.AccessToken = accessToken;
        if (!string.IsNullOrWhiteSpace(refreshToken)) st.RefreshToken = refreshToken;
        st.ExpiresAtUtc = DateTimeOffset.UtcNow.AddSeconds(Math.Max(60, expiresIn - 60));
        st.UserName = userName;
        st.UserEmail = userEmail;
        SaveState(st);

        return (true, $"Signed in as {userEmail}!", st);
    }

    private static async Task<string?> EnsureValidAccessTokenAsync(GoogleAuthState st, CancellationToken ct)
    {
        if (!string.IsNullOrWhiteSpace(st.AccessToken) && st.ExpiresAtUtc > DateTimeOffset.UtcNow.AddMinutes(2))
        {
            return st.AccessToken;
        }
        if (string.IsNullOrWhiteSpace(st.RefreshToken) || string.IsNullOrWhiteSpace(st.ClientId))
        {
            return null;
        }
        var formFields = new List<KeyValuePair<string, string>>
        {
            new("client_id", st.ClientId),
            new("refresh_token", st.RefreshToken),
            new("grant_type", "refresh_token")
        };
        if (!string.IsNullOrWhiteSpace(st.ClientSecret))
        {
            formFields.Add(new("client_secret", st.ClientSecret));
        }
        using var resp = await Http.PostAsync("https://oauth2.googleapis.com/token", new FormUrlEncodedContent(formFields), ct);
        if (!resp.IsSuccessStatusCode) return null;
        using var doc = JsonDocument.Parse(await resp.Content.ReadAsStringAsync(ct));
        string at = doc.RootElement.TryGetProperty("access_token", out var p) ? (p.GetString() ?? "") : "";
        int exp = doc.RootElement.TryGetProperty("expires_in", out var e) ? e.GetInt32() : 3500;
        if (string.IsNullOrWhiteSpace(at)) return null;
        st.AccessToken = at;
        st.ExpiresAtUtc = DateTimeOffset.UtcNow.AddSeconds(Math.Max(60, exp - 60));
        SaveState(st);
        return at;
    }

    public static async Task<(bool Ok, string Message)> BackupVaultAsync(string payloadJson, CancellationToken ct = default)
    {
        var st = LoadState();
        if (!st.IsSignedIn)
        {
            return (false, "Not signed in. Click 'Sign in with Google' to connect Google Drive or a Cloud Folder.");
        }

        if (st.Mode == "folder")
        {
            try
            {
                Directory.CreateDirectory(st.SyncFolderPath);
                string target = Path.Combine(st.SyncFolderPath, VaultFileName);
                await File.WriteAllTextAsync(target, payloadJson, Encoding.UTF8, ct);
                st.LastCloudSync = DateTime.Now.ToString("dd MMM yyyy, hh:mm tt");
                SaveState(st);
                return (true, $"Backed up to {target}");
            }
            catch (Exception ex)
            {
                return (false, $"Folder backup failed: {ex.Message}");
            }
        }

        string? token = await EnsureValidAccessTokenAsync(st, ct);
        if (string.IsNullOrWhiteSpace(token))
        {
            return (false, "Google session expired. Please sign in again.");
        }

        try
        {
            string? existingFileId = await FindDriveAppDataFileIdAsync(token, ct);
            string boundary = "rm_vault_" + Guid.NewGuid().ToString("N");
            string metaJson = existingFileId == null
                ? $"{{\"name\":\"{VaultFileName}\",\"parents\":[\"appDataFolder\"]}}"
                : $"{{\"name\":\"{VaultFileName}\"}}";

            string multipartBody =
                $"--{boundary}\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n{metaJson}\r\n" +
                $"--{boundary}\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n{payloadJson}\r\n" +
                $"--{boundary}--";

            string url = existingFileId == null
                ? "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart"
                : $"https://www.googleapis.com/upload/drive/v3/files/{Uri.EscapeDataString(existingFileId)}?uploadType=multipart";

            using var req = new HttpRequestMessage(existingFileId == null ? HttpMethod.Post : HttpMethod.Patch, url);
            req.Headers.Authorization = new AuthenticationHeaderValue("Bearer", token);
            req.Content = new StringContent(multipartBody, Encoding.UTF8);
            req.Content.Headers.ContentType = MediaTypeHeaderValue.Parse($"multipart/related; boundary={boundary}");

            using var resp = await Http.SendAsync(req, ct);
            if (!resp.IsSuccessStatusCode)
            {
                return (false, $"Google Drive backup failed ({(int)resp.StatusCode}).");
            }
            st.LastCloudSync = DateTime.Now.ToString("dd MMM yyyy, hh:mm tt");
            SaveState(st);
            return (true, "Backed up privately to your Google Drive!");
        }
        catch (Exception ex)
        {
            return (false, $"Cloud backup error: {ex.Message}");
        }
    }

    public static async Task<(bool Ok, string Message, string? VaultJson)> RestoreVaultAsync(CancellationToken ct = default)
    {
        var st = LoadState();
        if (!st.IsSignedIn)
        {
            return (false, "Not signed in. Click 'Sign in with Google' first.", null);
        }

        if (st.Mode == "folder")
        {
            try
            {
                string target = Path.Combine(st.SyncFolderPath, VaultFileName);
                if (!File.Exists(target))
                {
                    return (false, "No backup file found yet in your connected sync folder.", null);
                }
                string content = await File.ReadAllTextAsync(target, Encoding.UTF8, ct);
                return (true, "Restored Case Diary & Notes from your sync folder!", content);
            }
            catch (Exception ex)
            {
                return (false, $"Folder restore failed: {ex.Message}", null);
            }
        }

        string? token = await EnsureValidAccessTokenAsync(st, ct);
        if (string.IsNullOrWhiteSpace(token))
        {
            return (false, "Google session expired. Please sign in again.", null);
        }

        try
        {
            string? fileId = await FindDriveAppDataFileIdAsync(token, ct);
            if (string.IsNullOrWhiteSpace(fileId))
            {
                return (false, "No cloud backup found in Google Drive yet.", null);
            }
            using var req = new HttpRequestMessage(HttpMethod.Get, $"https://www.googleapis.com/drive/v3/files/{Uri.EscapeDataString(fileId)}?alt=media");
            req.Headers.Authorization = new AuthenticationHeaderValue("Bearer", token);
            using var resp = await Http.SendAsync(req, ct);
            if (!resp.IsSuccessStatusCode)
            {
                return (false, $"Could not download Drive backup ({(int)resp.StatusCode}).", null);
            }
            string content = await resp.Content.ReadAsStringAsync(ct);
            return (true, "Restored Case Diary & Notes from Google Drive!", content);
        }
        catch (Exception ex)
        {
            return (false, $"Cloud restore error: {ex.Message}", null);
        }
    }

    private static async Task<string?> FindDriveAppDataFileIdAsync(string token, CancellationToken ct)
    {
        string url = $"https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=name%3D'{VaultFileName}'&fields=files(id,modifiedTime)&orderBy=modifiedTime%20desc&pageSize=1";
        using var req = new HttpRequestMessage(HttpMethod.Get, url);
        req.Headers.Authorization = new AuthenticationHeaderValue("Bearer", token);
        using var resp = await Http.SendAsync(req, ct);
        if (!resp.IsSuccessStatusCode) return null;
        using var doc = JsonDocument.Parse(await resp.Content.ReadAsStringAsync(ct));
        if (doc.RootElement.TryGetProperty("files", out var files) && files.ValueKind == JsonValueKind.Array && files.GetArrayLength() > 0)
        {
            return files[0].TryGetProperty("id", out var idProp) ? idProp.GetString() : null;
        }
        return null;
    }

    private static int GetFreeLoopbackPort()
    {
        using var listener = new TcpListener(IPAddress.Loopback, 0);
        listener.Start();
        int port = ((IPEndPoint)listener.LocalEndpoint).Port;
        listener.Stop();
        return port;
    }

    private static string Base64UrlEncode(byte[] bytes) =>
        Convert.ToBase64String(bytes).TrimEnd('=').Replace('+', '-').Replace('/', '_');
}
