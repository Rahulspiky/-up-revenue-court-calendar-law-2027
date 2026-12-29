using System;
using System.IO;
using System.Security.Cryptography;
using System.Text;
using System.Text.Json;
using System.Text.Json.Serialization;
using System.Windows.Forms;
using Microsoft.Win32;

namespace RajaswaMitra;

public sealed class LicensePayload
{
    [JsonPropertyName("mid")]
    public string MachineId { get; set; } = string.Empty;

    [JsonPropertyName("name")]
    public string AdvocateName { get; set; } = string.Empty;

    [JsonPropertyName("plan")]
    public string Plan { get; set; } = "PRO";

    [JsonPropertyName("exp")]
    public string Expiry { get; set; } = "LIFETIME";

    [JsonPropertyName("iss")]
    public string Issued { get; set; } = string.Empty;

    [JsonPropertyName("v")]
    public int Version { get; set; } = 1;
}

internal sealed class StoredLicenseRecord
{
    [JsonPropertyName("key")]
    public string Key { get; set; } = string.Empty;

    [JsonPropertyName("lastSeenUtc")]
    public DateTime LastSeenUtc { get; set; } = DateTime.UtcNow;
}

public sealed class LicenseValidationResult
{
    public bool IsAllowed { get; init; }
    public bool IsPaidLicenseActive { get; init; }
    public bool IsGoodwillFreeMode { get; init; }
    public string StatusLabel { get; init; } = string.Empty;
    public string DetailMessage { get; init; } = string.Empty;
    public LicensePayload? Payload { get; init; }
}

public static class LicenseManager
{
    // =========================================================================
    // MASTER MONETIZATION SWITCH (FUTURE PAID MODE)
    // -------------------------------------------------------------------------
    // false = 100% Free Goodwill Edition (active today; no activation required).
    // true  = Paid Licensed Mode (requires valid ECDSA P-256 hardware-bound key).
    // =========================================================================
    public const bool LicensingEnabled = false;

    // Replace with your live Razorpay / Cashfree / UPI Payment Page URL when enabling paid mode.
    public const string PaymentCheckoutUrl = "https://pages.razorpay.com/rajaswamitra-windows";

    // Adv. Rahul Sharma official WhatsApp support number (digits only with country code).
    public const string SupportWhatsAppNumber = "919807394432";

    // Embedded ECDSA P-256 Public Key (SubjectPublicKeyInfo DER, Base64).
    // SAFE TO EMBED: Cannot be used to forge license keys. Only Adv. Rahul Sharma's
    // private offline RajaswaMitra_Private_License_KeyGen.py holds the private key.
    private const string PublicKeySpkiBase64 = "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEZRAG03wUlto1hR52KVXClQ6h2boQNfSJ6ALDFYozTTEr4ImavfmJOHEygPAKXeOKlqo3t8wkhIReqDRHYNl3Dw==";

    private static readonly byte[] DpapiEntropy = Encoding.UTF8.GetBytes("RajaswaMitra::Varanasi::DPAPI::v11.1");

    private static readonly string LicenseFilePath = Path.Combine(
        Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
        "RajaswaMitra",
        "license.dat"
    );

    private static string? _cachedMachineId;

    public static string GetMachineId()
    {
        if (!string.IsNullOrEmpty(_cachedMachineId))
        {
            return _cachedMachineId;
        }

        string guidPart = string.Empty;
        try
        {
            using var hklm = RegistryKey.OpenBaseKey(RegistryHive.LocalMachine, RegistryView.Registry64);
            using var cryptoKey = hklm.OpenSubKey(@"SOFTWARE\Microsoft\Cryptography");
            guidPart = cryptoKey?.GetValue("MachineGuid")?.ToString()?.Trim() ?? string.Empty;
        }
        catch
        {
            guidPart = string.Empty;
        }

        string fingerprint = $"{guidPart}|{Environment.MachineName}|{Environment.OSVersion.Platform}";
        byte[] hash = SHA256.HashData(Encoding.UTF8.GetBytes(fingerprint));
        string hex = Convert.ToHexString(hash);
        _cachedMachineId = $"RM-{hex[..4]}-{hex[4..8]}-{hex[8..12]}";
        return _cachedMachineId;
    }

    public static LicenseValidationResult GetCurrentStatus()
    {
        // Always inspect stored key if user already activated one (even in Goodwill mode)
        var storedCheck = ValidateStoredLicense();
        if (storedCheck.IsPaidLicenseActive)
        {
            return storedCheck;
        }

        if (!LicensingEnabled)
        {
            return new LicenseValidationResult
            {
                IsAllowed = true,
                IsPaidLicenseActive = false,
                IsGoodwillFreeMode = true,
                StatusLabel = "Free Goodwill Edition (Active)",
                DetailMessage = "Rajaswa Mitra is currently provided 100% Free as a Goodwill Initiative by Adv. Rahul Sharma, Chamber No. 25, Commissioner's Court, Varanasi."
            };
        }

        return storedCheck;
    }

    public static bool EnsureLicensedOrShowDialog()
    {
        var status = GetCurrentStatus();
        if (status.IsAllowed)
        {
            return true;
        }

        using var dlg = new LicenseDialog(requiredToContinue: true);
        return dlg.ShowDialog() == DialogResult.OK && GetCurrentStatus().IsAllowed;
    }

    public static LicenseValidationResult VerifyKeyString(string rawKey)
    {
        string key = (rawKey ?? string.Empty).Trim();
        if (!key.StartsWith("RM-PRO-", StringComparison.Ordinal))
        {
            return Fail("Invalid license key format. Key must start with RM-PRO-.");
        }

        string body = key.Substring("RM-PRO-".Length);
        string[] parts = body.Split('.');
        if (parts.Length != 2)
        {
            return Fail("Malformed license key. Please copy the entire key without extra spaces.");
        }

        byte[] payloadBytes;
        byte[] sigBytes;
        try
        {
            payloadBytes = Base64UrlDecode(parts[0]);
            sigBytes = Base64UrlDecode(parts[1]);
        }
        catch
        {
            return Fail("License key encoding is corrupted.");
        }

        bool sigValid;
        try
        {
            using var ecdsa = ECDsa.Create();
            ecdsa.ImportSubjectPublicKeyInfo(Convert.FromBase64String(PublicKeySpkiBase64), out _);
            sigValid = ecdsa.VerifyData(
                payloadBytes,
                sigBytes,
                HashAlgorithmName.SHA256,
                DSASignatureFormat.Rfc3279DerSequence
            );
        }
        catch
        {
            return Fail("Cryptographic verification error.");
        }

        if (!sigValid)
        {
            return Fail("Invalid cryptographic signature. This license key is forged or altered.");
        }

        LicensePayload? payload;
        try
        {
            payload = JsonSerializer.Deserialize<LicensePayload>(payloadBytes);
        }
        catch
        {
            return Fail("License payload could not be read.");
        }

        if (payload == null)
        {
            return Fail("Empty license payload.");
        }

        string currentMid = GetMachineId();
        if (!string.Equals(payload.MachineId, "*", StringComparison.Ordinal) &&
            !string.Equals(payload.MachineId, currentMid, StringComparison.OrdinalIgnoreCase))
        {
            return Fail($"This license key is locked to another PC ({payload.MachineId}). Your Machine ID is {currentMid}.");
        }

        if (!string.Equals(payload.Expiry, "LIFETIME", StringComparison.OrdinalIgnoreCase))
        {
            if (!DateTime.TryParse(payload.Expiry, out DateTime expDate))
            {
                return Fail("License expiry date is invalid.");
            }
            if (DateTime.UtcNow.Date > expDate.Date)
            {
                return Fail($"Your {payload.Plan} license expired on {expDate:dd MMM yyyy}. Please renew to continue.");
            }
        }

        return new LicenseValidationResult
        {
            IsAllowed = true,
            IsPaidLicenseActive = true,
            IsGoodwillFreeMode = false,
            StatusLabel = $"Licensed Pro ({payload.Plan})",
            DetailMessage = $"Licensed to {payload.AdvocateName} • Plan: {payload.Plan} • Valid: {payload.Expiry}",
            Payload = payload
        };
    }

    public static LicenseValidationResult ActivateLicenseKey(string rawKey)
    {
        var check = VerifyKeyString(rawKey);
        if (!check.IsPaidLicenseActive)
        {
            return check;
        }

        try
        {
            SaveEncryptedRecord(new StoredLicenseRecord
            {
                Key = rawKey.Trim(),
                LastSeenUtc = DateTime.UtcNow
            });
            return check;
        }
        catch (Exception ex)
        {
            return Fail($"License verified, but could not be saved securely: {ex.Message}");
        }
    }

    private static LicenseValidationResult ValidateStoredLicense()
    {
        if (!File.Exists(LicenseFilePath))
        {
            return Fail("No active license found on this PC.");
        }

        try
        {
            byte[] encrypted = File.ReadAllBytes(LicenseFilePath);
            byte[] plain = ProtectedData.Unprotect(encrypted, DpapiEntropy, DataProtectionScope.CurrentUser);
            var record = JsonSerializer.Deserialize<StoredLicenseRecord>(plain);
            if (record == null || string.IsNullOrWhiteSpace(record.Key))
            {
                return Fail("Stored license file is empty or corrupted.");
            }

            var check = VerifyKeyString(record.Key);
            if (!check.IsPaidLicenseActive)
            {
                return check;
            }

            // Clock-rollback tamper detection for time-limited plans
            bool isLifetime = string.Equals(check.Payload?.Expiry, "LIFETIME", StringComparison.OrdinalIgnoreCase);
            if (!isLifetime && DateTime.UtcNow < record.LastSeenUtc.AddHours(-24))
            {
                return Fail("System clock rollback detected. Please restore your Windows date/time to continue.");
            }

            if (DateTime.UtcNow > record.LastSeenUtc.AddHours(6))
            {
                record.LastSeenUtc = DateTime.UtcNow;
                SaveEncryptedRecord(record);
            }

            return check;
        }
        catch (CryptographicException)
        {
            return Fail("License file cannot be decrypted on this Windows user/PC.");
        }
        catch
        {
            return Fail("License verification failed. Please re-enter your license key.");
        }
    }

    private static void SaveEncryptedRecord(StoredLicenseRecord record)
    {
        string? dir = Path.GetDirectoryName(LicenseFilePath);
        if (!string.IsNullOrEmpty(dir))
        {
            Directory.CreateDirectory(dir);
        }
        byte[] plain = JsonSerializer.SerializeToUtf8Bytes(record);
        byte[] encrypted = ProtectedData.Protect(plain, DpapiEntropy, DataProtectionScope.CurrentUser);
        File.WriteAllBytes(LicenseFilePath, encrypted);
    }

    private static LicenseValidationResult Fail(string message) => new()
    {
        IsAllowed = false,
        IsPaidLicenseActive = false,
        IsGoodwillFreeMode = false,
        StatusLabel = "Activation Required",
        DetailMessage = message
    };

    private static byte[] Base64UrlDecode(string input)
    {
        string s = input.Replace('-', '+').Replace('_', '/');
        switch (s.Length % 4)
        {
            case 2: s += "=="; break;
            case 3: s += "="; break;
        }
        return Convert.FromBase64String(s);
    }
}
