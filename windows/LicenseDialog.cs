using System;
using System.Diagnostics;
using System.Drawing;
using System.Windows.Forms;

namespace RajaswaMitra;

public sealed class LicenseDialog : Form
{
    private readonly TextBox txtMachineId;
    private readonly TextBox txtLicenseKey;
    private readonly Label lblStatus;
    private readonly Label lblDetail;

    public LicenseDialog(bool requiredToContinue = false)
    {
        Text = "Rajaswa Mitra — License & Payment Activation";
        Width = 580;
        Height = 490;
        StartPosition = FormStartPosition.CenterParent;
        FormBorderStyle = FormBorderStyle.FixedDialog;
        MaximizeBox = false;
        MinimizeBox = false;
        BackColor = Color.FromArgb(248, 250, 252);

        var header = new Panel
        {
            Dock = DockStyle.Top,
            Height = 76,
            BackColor = Color.FromArgb(15, 43, 91),
            Padding = new Padding(18, 12, 18, 12)
        };

        var title = new Label
        {
            Text = "Rajaswa Mitra Windows — License & Activation",
            ForeColor = Color.White,
            Font = new Font("Segoe UI", 12.5f, FontStyle.Bold),
            AutoSize = true,
            Location = new Point(18, 12)
        };

        var subtitle = new Label
        {
            Text = "Goodwill Initiative by Adv. Rahul Sharma • Chamber No. 25, Commissioner's Court, Varanasi",
            ForeColor = Color.FromArgb(212, 175, 55),
            Font = new Font("Segoe UI", 8.5f, FontStyle.Regular),
            AutoSize = true,
            Location = new Point(18, 42)
        };
        header.Controls.Add(title);
        header.Controls.Add(subtitle);

        var status = LicenseManager.GetCurrentStatus();

        lblStatus = new Label
        {
            Text = $"Status: {status.StatusLabel}",
            Font = new Font("Segoe UI", 10.5f, FontStyle.Bold),
            ForeColor = status.IsAllowed ? Color.FromArgb(21, 128, 61) : Color.FromArgb(185, 28, 28),
            Location = new Point(20, 92),
            AutoSize = true
        };

        lblDetail = new Label
        {
            Text = status.DetailMessage,
            Font = new Font("Segoe UI", 9f),
            ForeColor = Color.FromArgb(51, 65, 85),
            Location = new Point(20, 118),
            Size = new Size(524, 42)
        };

        var lblMidTitle = new Label
        {
            Text = "Your Hardware Machine ID (share this after payment to receive your signed key):",
            Font = new Font("Segoe UI", 9f, FontStyle.Bold),
            ForeColor = Color.FromArgb(15, 23, 42),
            Location = new Point(20, 168),
            AutoSize = true
        };

        txtMachineId = new TextBox
        {
            Text = LicenseManager.GetMachineId(),
            ReadOnly = true,
            Font = new Font("Consolas", 11f, FontStyle.Bold),
            BackColor = Color.White,
            Location = new Point(20, 192),
            Size = new Size(390, 28)
        };

        var btnCopyMid = new Button
        {
            Text = "Copy Machine ID",
            Location = new Point(418, 191),
            Size = new Size(126, 29),
            FlatStyle = FlatStyle.Flat,
            BackColor = Color.FromArgb(226, 232, 240),
            Font = new Font("Segoe UI", 8.5f, FontStyle.Bold),
            Cursor = Cursors.Hand
        };
        btnCopyMid.Click += (_, _) =>
        {
            Clipboard.SetText(txtMachineId.Text);
            MessageBox.Show("Machine ID copied to clipboard!", "Rajaswa Mitra", MessageBoxButtons.OK, MessageBoxIcon.Information);
        };

        var btnPayOnline = new Button
        {
            Text = "Pay Online (UPI / Card / NetBanking)",
            Location = new Point(20, 232),
            Size = new Size(256, 36),
            FlatStyle = FlatStyle.Flat,
            BackColor = Color.FromArgb(21, 128, 61),
            ForeColor = Color.White,
            Font = new Font("Segoe UI", 9f, FontStyle.Bold),
            Cursor = Cursors.Hand
        };
        btnPayOnline.FlatAppearance.BorderSize = 0;
        btnPayOnline.Click += (_, _) => OpenSecureUrl(LicenseManager.PaymentCheckoutUrl);

        var btnWhatsApp = new Button
        {
            Text = "Send Machine ID on WhatsApp",
            Location = new Point(288, 232),
            Size = new Size(256, 36),
            FlatStyle = FlatStyle.Flat,
            BackColor = Color.FromArgb(15, 43, 91),
            ForeColor = Color.White,
            Font = new Font("Segoe UI", 9f, FontStyle.Bold),
            Cursor = Cursors.Hand
        };
        btnWhatsApp.FlatAppearance.BorderSize = 0;
        btnWhatsApp.Click += (_, _) =>
        {
            string msg = Uri.EscapeDataString(
                $"Namaste Adv. Rahul Sharma, I would like a Rajaswa Mitra Windows License Key. My Machine ID is: {LicenseManager.GetMachineId()}"
            );
            OpenSecureUrl($"https://wa.me/{LicenseManager.SupportWhatsAppNumber}?text={msg}");
        };

        var lblKeyTitle = new Label
        {
            Text = "Paste Your Signed License Key (RM-PRO-...):",
            Font = new Font("Segoe UI", 9f, FontStyle.Bold),
            ForeColor = Color.FromArgb(15, 23, 42),
            Location = new Point(20, 282),
            AutoSize = true
        };

        txtLicenseKey = new TextBox
        {
            Multiline = true,
            ScrollBars = ScrollBars.Vertical,
            Font = new Font("Consolas", 9f),
            Location = new Point(20, 305),
            Size = new Size(524, 78)
        };

        var btnActivate = new Button
        {
            Text = "Verify & Activate Key",
            Location = new Point(20, 396),
            Size = new Size(200, 36),
            FlatStyle = FlatStyle.Flat,
            BackColor = Color.FromArgb(180, 83, 9),
            ForeColor = Color.White,
            Font = new Font("Segoe UI", 9.5f, FontStyle.Bold),
            Cursor = Cursors.Hand
        };
        btnActivate.FlatAppearance.BorderSize = 0;
        btnActivate.Click += (_, _) =>
        {
            var res = LicenseManager.ActivateLicenseKey(txtLicenseKey.Text);
            if (res.IsPaidLicenseActive)
            {
                lblStatus.Text = $"Status: {res.StatusLabel}";
                lblStatus.ForeColor = Color.FromArgb(21, 128, 61);
                lblDetail.Text = res.DetailMessage;
                MessageBox.Show(
                    $"License activated successfully!\n\n{res.DetailMessage}",
                    "Rajaswa Mitra — Activated",
                    MessageBoxButtons.OK,
                    MessageBoxIcon.Information
                );
                DialogResult = DialogResult.OK;
                Close();
            }
            else
            {
                MessageBox.Show(
                    res.DetailMessage,
                    "Rajaswa Mitra — Invalid License",
                    MessageBoxButtons.OK,
                    MessageBoxIcon.Warning
                );
            }
        };

        var btnClose = new Button
        {
            Text = requiredToContinue ? "Exit" : "Close",
            Location = new Point(424, 396),
            Size = new Size(120, 36),
            FlatStyle = FlatStyle.Flat,
            BackColor = Color.FromArgb(226, 232, 240),
            Font = new Font("Segoe UI", 9f, FontStyle.Bold),
            Cursor = Cursors.Hand
        };
        btnClose.Click += (_, _) =>
        {
            DialogResult = DialogResult.Cancel;
            Close();
        };

        Controls.Add(header);
        Controls.Add(lblStatus);
        Controls.Add(lblDetail);
        Controls.Add(lblMidTitle);
        Controls.Add(txtMachineId);
        Controls.Add(btnCopyMid);
        Controls.Add(btnPayOnline);
        Controls.Add(btnWhatsApp);
        Controls.Add(lblKeyTitle);
        Controls.Add(txtLicenseKey);
        Controls.Add(btnActivate);
        Controls.Add(btnClose);
    }

    private static void OpenSecureUrl(string url)
    {
        if (!Uri.TryCreate(url, UriKind.Absolute, out var uri) ||
            !string.Equals(uri.Scheme, Uri.UriSchemeHttps, StringComparison.OrdinalIgnoreCase))
        {
            return;
        }
        try
        {
            Process.Start(new ProcessStartInfo(uri.AbsoluteUri) { UseShellExecute = true });
        }
        catch { }
    }
}
