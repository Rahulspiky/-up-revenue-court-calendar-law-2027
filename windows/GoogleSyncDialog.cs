using System.Diagnostics;

namespace RajaswaMitra;

public sealed class GoogleSyncDialog : Form
{
    private readonly TextBox txtClientId;
    private readonly TextBox txtClientSecret;
    private readonly Label lblStatus;
    private readonly Button btnBrowserSignIn;

    public bool StateChanged { get; private set; }

    public GoogleSyncDialog()
    {
        Text = "Rajaswa Mitra — Windows Google Sign-In & Cloud Backup";
        Width = 560;
        Height = 470;
        FormBorderStyle = FormBorderStyle.FixedDialog;
        MaximizeBox = false;
        MinimizeBox = false;
        StartPosition = FormStartPosition.CenterParent;
        BackColor = Color.FromArgb(248, 250, 252);

        var st = WindowsGoogleAuth.LoadState();

        var header = new Panel
        {
            Dock = DockStyle.Top,
            Height = 72,
            BackColor = Color.FromArgb(11, 23, 43),
            Padding = new Padding(16, 12, 16, 10)
        };
        header.Controls.Add(new Label
        {
            Text = "Google Sign-In & Cloud Backup (Windows Desktop)",
            ForeColor = Color.White,
            Font = new Font("Segoe UI", 12f, FontStyle.Bold),
            AutoSize = true,
            Location = new Point(16, 12)
        });
        header.Controls.Add(new Label
        {
            Text = "Uses your system browser (Chrome/Edge) — zero WebView sign-in blocks!",
            ForeColor = Color.FromArgb(203, 213, 225),
            Font = new Font("Segoe UI", 8.8f),
            AutoSize = true,
            Location = new Point(16, 40)
        });
        Controls.Add(header);

        lblStatus = new Label
        {
            Location = new Point(18, 84),
            Size = new Size(506, 36),
            Font = new Font("Segoe UI", 9.2f, FontStyle.Bold),
            ForeColor = st.IsSignedIn ? Color.FromArgb(21, 128, 61) : Color.FromArgb(30, 58, 138),
            Text = st.IsSignedIn
                ? $"Connected: {st.UserName} ({st.UserEmail})"
                : "Choose Option 1 (Instant Cloud Folder Sync) or Option 2 (Google Browser OAuth Sign-In):"
        };
        Controls.Add(lblStatus);

        // Option 1: Instant Zero-Setup Google Drive for Desktop / OneDrive Folder Sync
        var grpFolder = new GroupBox
        {
            Text = "Option 1 (Instant — Zero Setup): Google Drive / OneDrive Folder Sync",
            Location = new Point(18, 124),
            Size = new Size(506, 98),
            Font = new Font("Segoe UI", 9f, FontStyle.Bold)
        };
        string detected = WindowsGoogleAuth.DetectDefaultCloudSyncFolder() ?? @"C:\RajaswaMitra_Backup";
        grpFolder.Controls.Add(new Label
        {
            Text = $"Auto-syncs your Case Diary & Notes to Google Drive for Desktop, OneDrive, or any folder.\nDetected: {detected}",
            Font = new Font("Segoe UI", 8.4f, FontStyle.Regular),
            Location = new Point(12, 22),
            Size = new Size(482, 36)
        });
        var btnAutoFolder = new Button
        {
            Text = "Connect Auto-Detected Cloud Folder",
            Location = new Point(12, 60),
            Size = new Size(245, 28),
            BackColor = Color.FromArgb(21, 128, 61),
            ForeColor = Color.White,
            FlatStyle = FlatStyle.Flat,
            Font = new Font("Segoe UI", 8.8f, FontStyle.Bold)
        };
        btnAutoFolder.FlatAppearance.BorderSize = 0;
        btnAutoFolder.Click += (_, _) =>
        {
            WindowsGoogleAuth.ConnectCloudFolder(detected);
            StateChanged = true;
            MessageBox.Show($"Connected cloud sync folder:\n{detected}\n\nYou can now click 'Backup Now' or 'Restore' anytime!", "Cloud Sync Connected", MessageBoxButtons.OK, MessageBoxIcon.Information);
            Close();
        };
        grpFolder.Controls.Add(btnAutoFolder);

        var btnBrowseFolder = new Button
        {
            Text = "Choose Custom Folder...",
            Location = new Point(268, 60),
            Size = new Size(224, 28),
            Font = new Font("Segoe UI", 8.8f)
        };
        btnBrowseFolder.Click += (_, _) =>
        {
            using var fbd = new FolderBrowserDialog { Description = "Select Google Drive / OneDrive / Backup Folder" };
            if (fbd.ShowDialog(this) == DialogResult.OK && !string.IsNullOrWhiteSpace(fbd.SelectedPath))
            {
                WindowsGoogleAuth.ConnectCloudFolder(fbd.SelectedPath);
                StateChanged = true;
                MessageBox.Show($"Connected sync folder:\n{fbd.SelectedPath}", "Cloud Sync Connected", MessageBoxButtons.OK, MessageBoxIcon.Information);
                Close();
            }
        };
        grpFolder.Controls.Add(btnBrowseFolder);
        Controls.Add(grpFolder);

        // Option 2: Native Google Account Browser OAuth 2.0 (PKCE Loopback)
        var grpOAuth = new GroupBox
        {
            Text = "Option 2: Direct Google Account Sign-In (Browser OAuth 2.0 → Drive appDataFolder)",
            Location = new Point(18, 232),
            Size = new Size(506, 152),
            Font = new Font("Segoe UI", 9f, FontStyle.Bold)
        };
        grpOAuth.Controls.Add(new Label
        {
            Text = "Google Desktop OAuth Client ID:",
            Font = new Font("Segoe UI", 8.4f, FontStyle.Regular),
            Location = new Point(12, 24),
            AutoSize = true
        });
        txtClientId = new TextBox
        {
            Location = new Point(12, 43),
            Size = new Size(480, 24),
            Font = new Font("Segoe UI", 8.8f),
            Text = st.ClientId,
            PlaceholderText = "xxxx.apps.googleusercontent.com (from Google Cloud Console -> Desktop app)"
        };
        grpOAuth.Controls.Add(txtClientId);

        grpOAuth.Controls.Add(new Label
        {
            Text = "Client Secret (optional if required by your Google Cloud Desktop OAuth client):",
            Font = new Font("Segoe UI", 8.4f, FontStyle.Regular),
            Location = new Point(12, 72),
            AutoSize = true
        });
        txtClientSecret = new TextBox
        {
            Location = new Point(12, 91),
            Size = new Size(480, 24),
            Font = new Font("Segoe UI", 8.8f),
            UseSystemPasswordChar = true,
            Text = st.ClientSecret,
            PlaceholderText = "GOCSPX-..."
        };
        grpOAuth.Controls.Add(txtClientSecret);

        btnBrowserSignIn = new Button
        {
            Text = "Sign in with Google in Browser",
            Location = new Point(12, 119),
            Size = new Size(255, 27),
            BackColor = Color.FromArgb(29, 78, 216),
            ForeColor = Color.White,
            FlatStyle = FlatStyle.Flat,
            Font = new Font("Segoe UI", 8.8f, FontStyle.Bold)
        };
        btnBrowserSignIn.FlatAppearance.BorderSize = 0;
        btnBrowserSignIn.Click += async (_, _) => await RunBrowserOAuthAsync();
        grpOAuth.Controls.Add(btnBrowserSignIn);

        var btnConsole = new Button
        {
            Text = "Get Free Client ID (Google Cloud)",
            Location = new Point(276, 119),
            Size = new Size(216, 27),
            Font = new Font("Segoe UI", 8.4f)
        };
        btnConsole.Click += (_, _) =>
        {
            try { Process.Start(new ProcessStartInfo { FileName = "https://console.cloud.google.com/apis/credentials", UseShellExecute = true }); } catch { }
        };
        grpOAuth.Controls.Add(btnConsole);
        Controls.Add(grpOAuth);

        var btnGemini = new Button
        {
            Text = "Open Gemini in Chrome/Edge",
            Location = new Point(18, 394),
            Size = new Size(205, 29),
            Font = new Font("Segoe UI", 8.8f, FontStyle.Bold)
        };
        btnGemini.Click += (_, _) =>
        {
            try { Process.Start(new ProcessStartInfo { FileName = "https://gemini.google.com/app", UseShellExecute = true }); } catch { }
        };
        Controls.Add(btnGemini);

        var btnClose = new Button
        {
            Text = "Close",
            Location = new Point(428, 394),
            Size = new Size(96, 29),
            Font = new Font("Segoe UI", 9f)
        };
        btnClose.Click += (_, _) => Close();
        Controls.Add(btnClose);
    }

    private async Task RunBrowserOAuthAsync()
    {
        btnBrowserSignIn.Enabled = false;
        lblStatus.Text = "Waiting for Google Sign-In in your browser (Chrome/Edge)...";
        try
        {
            var res = await WindowsGoogleAuth.SignInWithBrowserOAuthAsync(txtClientId.Text, txtClientSecret.Text);
            if (res.Ok)
            {
                StateChanged = true;
                MessageBox.Show(res.Message + "\n\nPrivate Google Drive Cloud Backup & Restore is now active!", "Google Sign-In Successful", MessageBoxButtons.OK, MessageBoxIcon.Information);
                Close();
            }
            else
            {
                lblStatus.Text = res.Message;
                MessageBox.Show(res.Message, "Google Sign-In", MessageBoxButtons.OK, MessageBoxIcon.Warning);
            }
        }
        catch (Exception ex)
        {
            lblStatus.Text = ex.Message;
            MessageBox.Show($"Google Sign-In error:\n{ex.Message}", "Error", MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
        finally
        {
            btnBrowserSignIn.Enabled = true;
        }
    }
}
