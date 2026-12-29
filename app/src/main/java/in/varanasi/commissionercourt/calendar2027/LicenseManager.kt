package `in`.varanasi.commissionercourt.calendar2027

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Base64
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class LicensePayload(
    val machineId: String,
    val advocateName: String,
    val plan: String,
    val expiry: String,
    val issued: String,
    val version: Int
)

data class LicenseValidationResult(
    val isAllowed: Boolean,
    val isPaidLicenseActive: Boolean,
    val isGoodwillFreeMode: Boolean,
    val statusLabel: String,
    val detailMessage: String,
    val payload: LicensePayload? = null
)

object LicenseManager {

    // =========================================================================
    // MASTER MONETIZATION SWITCH (FUTURE PAID MODE — ANDROID)
    // -------------------------------------------------------------------------
    // false = 100% Free Goodwill Edition (active today; no activation required).
    // true  = Paid Licensed Mode (requires valid ECDSA P-256 device-bound key).
    // =========================================================================
    const val LICENSING_ENABLED: Boolean = false

    // Replace with your live Razorpay / Cashfree / UPI Payment Page URL when enabling paid mode.
    const val PAYMENT_CHECKOUT_URL: String = "https://pages.razorpay.com/rajaswamitra-android"

    // Adv. Rahul Sharma official WhatsApp support number (digits only with country code).
    const val SUPPORT_WHATSAPP_NUMBER: String = "919807394432"

    // Embedded ECDSA P-256 Public Key (SubjectPublicKeyInfo DER, Base64).
    // 100% compatible with Windows LicenseManager.cs and Adv. Rahul Sharma's
    // private offline RajaswaMitra_Private_License_KeyGen.py.
    // SAFE TO EMBED: Cannot be used to forge license keys.
    private const val PUBLIC_KEY_SPKI_BASE64 =
        "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEZRAG03wUlto1hR52KVXClQ6h2boQNfSJ6ALDFYozTTEr4ImavfmJOHEygPAKXeOKlqo3t8wkhIReqDRHYNl3Dw=="

    private const val PREFS_LICENSE = "rajaswa_license_prefs"
    private const val KEY_STORED_LICENSE = "stored_license_key"
    private const val KEY_LAST_SEEN_UTC_MS = "last_seen_utc_ms"
    private const val CLOCK_ROLLBACK_TOLERANCE_MS = 24L * 60L * 60L * 1000L
    private const val CLOCK_ADVANCE_STEP_MS = 6L * 60L * 60L * 1000L

    @Volatile
    private var cachedDeviceId: String? = null

    fun getDeviceId(context: Context): String {
        cachedDeviceId?.let { return it }
        val androidId = try {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)?.trim() ?: ""
        } catch (_: Exception) {
            ""
        }
        val fingerprint = "$androidId|${Build.MANUFACTURER}|${Build.MODEL}|android"
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(fingerprint.toByteArray(StandardCharsets.UTF_8))
        val hex = hash.joinToString("") { "%02X".format(it) }
        val formatted = "RM-${hex.substring(0, 4)}-${hex.substring(4, 8)}-${hex.substring(8, 12)}"
        cachedDeviceId = formatted
        return formatted
    }

    fun getCurrentStatus(context: Context): LicenseValidationResult {
        val storedCheck = validateStoredLicense(context)
        if (storedCheck.isPaidLicenseActive) {
            return storedCheck
        }

        if (!LICENSING_ENABLED) {
            return LicenseValidationResult(
                isAllowed = true,
                isPaidLicenseActive = false,
                isGoodwillFreeMode = true,
                statusLabel = "Free Goodwill Edition (Active)",
                detailMessage = "Complimentary Goodwill Edition by Adv. Rahul Sharma (Commissioner's Court, Varanasi). No payment or activation required."
            )
        }

        return storedCheck
    }

    fun activateLicenseKey(context: Context, rawKey: String?): LicenseValidationResult {
        val check = verifyKeyString(context, rawKey)
        if (!check.isPaidLicenseActive) {
            return check
        }
        try {
            val cleaned = cleanKey(rawKey)
            val prefs = context.getSharedPreferences(PREFS_LICENSE, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_STORED_LICENSE, cleaned)
                .putLong(KEY_LAST_SEEN_UTC_MS, System.currentTimeMillis())
                .apply()
        } catch (e: Exception) {
            return LicenseValidationResult(
                isAllowed = false,
                isPaidLicenseActive = false,
                isGoodwillFreeMode = false,
                statusLabel = "Storage Error",
                detailMessage = "License verified, but could not save on device: ${e.localizedMessage ?: "Storage error"}"
            )
        }
        return check
    }

    fun verifyKeyString(context: Context, rawKey: String?): LicenseValidationResult {
        val key = cleanKey(rawKey)
        if (key.isEmpty()) {
            return LicenseValidationResult(
                isAllowed = false,
                isPaidLicenseActive = false,
                isGoodwillFreeMode = false,
                statusLabel = "Activation Required",
                detailMessage = "Enter a valid Rajaswa Mitra license key (RM-PRO-...)."
            )
        }

        if (!key.startsWith("RM-PRO-")) {
            return LicenseValidationResult(
                isAllowed = false,
                isPaidLicenseActive = false,
                isGoodwillFreeMode = false,
                statusLabel = "Invalid Key Format",
                detailMessage = "License key must start with RM-PRO-."
            )
        }

        val body = key.removePrefix("RM-PRO-")
        val parts = body.split('.')
        if (parts.size != 2 || parts[0].isEmpty() || parts[1].isEmpty()) {
            return LicenseValidationResult(
                isAllowed = false,
                isPaidLicenseActive = false,
                isGoodwillFreeMode = false,
                statusLabel = "Invalid Key Structure",
                detailMessage = "License key is incomplete or corrupted. Please paste the full key."
            )
        }

        val payloadBytes = base64UrlDecode(parts[0])
        val signatureBytes = base64UrlDecode(parts[1])
        if (payloadBytes == null || signatureBytes == null) {
            return LicenseValidationResult(
                isAllowed = false,
                isPaidLicenseActive = false,
                isGoodwillFreeMode = false,
                statusLabel = "Corrupted Key",
                detailMessage = "License key contains invalid characters."
            )
        }

        if (!verifyEcdsaP256DerSignature(payloadBytes, signatureBytes)) {
            return LicenseValidationResult(
                isAllowed = false,
                isPaidLicenseActive = false,
                isGoodwillFreeMode = false,
                statusLabel = "Invalid Signature",
                detailMessage = "Cryptographic signature check failed. This key was not issued by Adv. Rahul Sharma."
            )
        }

        val payload = try {
            val obj = JSONObject(String(payloadBytes, StandardCharsets.UTF_8))
            LicensePayload(
                machineId = obj.optString("mid", "").trim(),
                advocateName = obj.optString("name", "").trim(),
                plan = obj.optString("plan", "PRO").trim().ifEmpty { "PRO" },
                expiry = obj.optString("exp", "LIFETIME").trim().ifEmpty { "LIFETIME" },
                issued = obj.optString("iss", "").trim(),
                version = obj.optInt("v", 1)
            )
        } catch (_: Exception) {
            return LicenseValidationResult(
                isAllowed = false,
                isPaidLicenseActive = false,
                isGoodwillFreeMode = false,
                statusLabel = "Invalid Payload",
                detailMessage = "Could not read license details from key."
            )
        }

        val currentDeviceId = getDeviceId(context)
        if (payload.machineId != "*" && !payload.machineId.equals(currentDeviceId, ignoreCase = true)) {
            return LicenseValidationResult(
                isAllowed = false,
                isPaidLicenseActive = false,
                isGoodwillFreeMode = false,
                statusLabel = "Device Mismatch",
                detailMessage = "This license key is bound to another device (${payload.machineId}). Your Android Device ID is $currentDeviceId.",
                payload = payload
            )
        }

        val isLifetime = payload.expiry.equals("LIFETIME", ignoreCase = true)
        if (!isLifetime) {
            val expiryEndMs = parseUtcEndOfDayMs(payload.expiry)
            if (expiryEndMs == null) {
                return LicenseValidationResult(
                    isAllowed = false,
                    isPaidLicenseActive = false,
                    isGoodwillFreeMode = false,
                    statusLabel = "Invalid Expiry Date",
                    detailMessage = "License expiry date (${payload.expiry}) is invalid.",
                    payload = payload
                )
            }
            if (System.currentTimeMillis() > expiryEndMs) {
                return LicenseValidationResult(
                    isAllowed = false,
                    isPaidLicenseActive = false,
                    isGoodwillFreeMode = false,
                    statusLabel = "Subscription Expired",
                    detailMessage = "Your ${payload.plan} subscription expired on ${payload.expiry}. Please renew to continue.",
                    payload = payload
                )
            }
        }

        val advDisplay = payload.advocateName.ifEmpty { "Licensed Advocate" }
        val expDisplay = if (isLifetime) "Lifetime" else "Valid till ${payload.expiry}"
        return LicenseValidationResult(
            isAllowed = true,
            isPaidLicenseActive = true,
            isGoodwillFreeMode = false,
            statusLabel = "Licensed Pro (${payload.plan})",
            detailMessage = "Active for $advDisplay • $expDisplay",
            payload = payload
        )
    }

    fun buildWhatsAppRequestUrl(context: Context): String {
        val deviceId = getDeviceId(context)
        val msg = "Namaste Adv. Rahul Sharma, I would like a Rajaswa Mitra Android License Key. My Device ID is: $deviceId"
        return "https://wa.me/$SUPPORT_WHATSAPP_NUMBER?text=${Uri.encode(msg)}"
    }

    fun toStatusJson(context: Context, result: LicenseValidationResult = getCurrentStatus(context)): String {
        val p = result.payload
        return JSONObject().apply {
            put("licensingEnabled", LICENSING_ENABLED)
            put("isAllowed", result.isAllowed)
            put("isPaidLicenseActive", result.isPaidLicenseActive)
            put("isGoodwillFreeMode", result.isGoodwillFreeMode)
            put("statusLabel", result.statusLabel)
            put("detailMessage", result.detailMessage)
            put("deviceId", getDeviceId(context))
            put("advocateName", p?.advocateName ?: "")
            put("plan", p?.plan ?: if (result.isGoodwillFreeMode) "GOODWILL FREE" else "")
            put("expiry", p?.expiry ?: if (result.isGoodwillFreeMode) "FREE" else "")
            put("issued", p?.issued ?: "")
            put("paymentCheckoutUrl", PAYMENT_CHECKOUT_URL)
            put("whatsappRequestUrl", buildWhatsAppRequestUrl(context))
        }.toString()
    }

    private fun validateStoredLicense(context: Context): LicenseValidationResult {
        val prefs = context.getSharedPreferences(PREFS_LICENSE, Context.MODE_PRIVATE)
        val storedKey = prefs.getString(KEY_STORED_LICENSE, null)
        if (storedKey.isNullOrBlank()) {
            return LicenseValidationResult(
                isAllowed = false,
                isPaidLicenseActive = false,
                isGoodwillFreeMode = false,
                statusLabel = "Activation Required",
                detailMessage = "No active license found on this Android device."
            )
        }

        val check = verifyKeyString(context, storedKey)
        if (!check.isPaidLicenseActive) {
            return check
        }

        val isLifetime = check.payload?.expiry.equals("LIFETIME", ignoreCase = true)
        if (!isLifetime) {
            val nowMs = System.currentTimeMillis()
            val lastSeenMs = prefs.getLong(KEY_LAST_SEEN_UTC_MS, 0L)
            if (lastSeenMs > 0L && nowMs + CLOCK_ROLLBACK_TOLERANCE_MS < lastSeenMs) {
                return LicenseValidationResult(
                    isAllowed = false,
                    isPaidLicenseActive = false,
                    isGoodwillFreeMode = false,
                    statusLabel = "Clock Tamper Detected",
                    detailMessage = "Device clock appears to have been set backwards. Please enable automatic date & time in Android Settings.",
                    payload = check.payload
                )
            }
            if (nowMs > lastSeenMs + CLOCK_ADVANCE_STEP_MS) {
                prefs.edit().putLong(KEY_LAST_SEEN_UTC_MS, nowMs).apply()
            }
        }

        return check
    }

    private fun verifyEcdsaP256DerSignature(payloadBytes: ByteArray, derSignatureBytes: ByteArray): Boolean {
        return try {
            val spkiBytes = Base64.decode(PUBLIC_KEY_SPKI_BASE64, Base64.DEFAULT)
            val keySpec = X509EncodedKeySpec(spkiBytes)
            val publicKey = KeyFactory.getInstance("EC").generatePublic(keySpec)
            val verifier = Signature.getInstance("SHA256withECDSA")
            verifier.initVerify(publicKey)
            verifier.update(payloadBytes)
            verifier.verify(derSignatureBytes)
        } catch (_: Exception) {
            false
        }
    }

    private fun base64UrlDecode(input: String): ByteArray? {
        return try {
            val rem = input.length % 4
            val padded = when (rem) {
                2 -> "$input=="
                3 -> "$input="
                else -> input
            }
            Base64.decode(padded, Base64.URL_SAFE or Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    private fun parseUtcEndOfDayMs(isoDate: String): Long? {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            val startOfDay = sdf.parse(isoDate)?.time ?: return null
            startOfDay + (24L * 60L * 60L * 1000L) - 1L
        } catch (_: Exception) {
            null
        }
    }

    private fun cleanKey(rawKey: String?): String {
        if (rawKey.isNullOrBlank()) return ""
        return rawKey.replace(Regex("\\s+"), "")
    }
}
