package `in`.varanasi.commissionercourt.calendar2027

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Privacy-first, 100% on-device WhatsApp Cause List Listener.
 * Watches ONLY WhatsApp / WhatsApp Business notifications from user-configured
 * court cause list groups and stores them locally for 1-tap case matching.
 */
class WhatsAppCauseListListener : NotificationListenerService() {

    companion object {
        const val PREFS_WA = "rm_whatsapp_prefs"
        const val KEY_WATCHED_GROUPS = "wa_watched_groups"
        const val KEY_WA_INBOX = "wa_inbox_json"
        const val ACTION_WA_CAUSELIST_CAPTURED =
            "in.varanasi.commissionercourt.calendar2027.WA_CAUSELIST_CAPTURED"
        const val DEFAULT_WATCHED_GROUPS =
            "Cause List, Commissioner Court, Revenue Court, Varanasi, वाद सूची, High Court"

        private val WHATSAPP_PACKAGES = setOf(
            "com.whatsapp",
            "com.whatsapp.w4b"
        )

        fun isListenerEnabled(context: Context): Boolean {
            return try {
                val flat = Settings.Secure.getString(
                    context.contentResolver,
                    "enabled_notification_listeners"
                ) ?: return false
                val target = ComponentName(context, WhatsAppCauseListListener::class.java)
                val targetFlat = target.flattenToString()
                val targetShort = target.flattenToShortString()
                flat.split(":").any { entry ->
                    entry.equals(targetFlat, ignoreCase = true) ||
                        entry.equals(targetShort, ignoreCase = true) ||
                        entry.contains(WhatsAppCauseListListener::class.java.simpleName)
                }
            } catch (_: Exception) {
                false
            }
        }

        fun getWatchedGroups(context: Context): String {
            val prefs = context.getSharedPreferences(PREFS_WA, Context.MODE_PRIVATE)
            return prefs.getString(KEY_WATCHED_GROUPS, DEFAULT_WATCHED_GROUPS)
                ?: DEFAULT_WATCHED_GROUPS
        }

        fun setWatchedGroups(context: Context, csv: String) {
            val cleaned = csv.trim().ifEmpty { DEFAULT_WATCHED_GROUPS }
            context.getSharedPreferences(PREFS_WA, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_WATCHED_GROUPS, cleaned)
                .apply()
        }

        fun getInboxJson(context: Context): String {
            val prefs = context.getSharedPreferences(PREFS_WA, Context.MODE_PRIVATE)
            return prefs.getString(KEY_WA_INBOX, "[]") ?: "[]"
        }

        fun clearInbox(context: Context) {
            context.getSharedPreferences(PREFS_WA, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_WA_INBOX, "[]")
                .apply()
        }

        fun deleteInboxItem(context: Context, id: String) {
            try {
                val arr = JSONArray(getInboxJson(context))
                val next = JSONArray()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    if (obj.optString("id") != id) {
                        next.put(obj)
                    }
                }
                context.getSharedPreferences(PREFS_WA, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_WA_INBOX, next.toString())
                    .apply()
            } catch (_: Exception) {
            }
        }

        private fun matchesWatchedGroup(groupLabel: String, watchedCsv: String): Boolean {
            val tokens = watchedCsv.split(",", ";", "\n")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            if (tokens.isEmpty()) return false
            if (tokens.any { it == "*" || it.equals("ALL", ignoreCase = true) }) return true
            val lower = groupLabel.lowercase(Locale.ROOT)
            return tokens.any { tok -> lower.contains(tok.lowercase(Locale.ROOT)) }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val pkg = sbn.packageName ?: return
        if (pkg !in WHATSAPP_PACKAGES) return

        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        val convTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()?.trim().orEmpty()
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.mapNotNull { it?.toString()?.trim() }
            ?.filter { it.isNotEmpty() }
            ?.joinToString("\n")
            .orEmpty()

        val body = when {
            bigText.length >= text.length && bigText.isNotEmpty() -> bigText
            textLines.length > text.length && textLines.isNotEmpty() -> textLines
            else -> text
        }.trim()

        if (body.length < 4) return
        val lowerBody = body.lowercase(Locale.ROOT)
        if (lowerBody.contains("checking for new messages") ||
            Regex("^\\d+\\s+new\\s+messages?").containsMatchIn(lowerBody) ||
            Regex("^\\d+\\s+messages?\\s+from\\s+\\d+\\s+chats?").containsMatchIn(lowerBody)
        ) {
            return
        }

        val groupLabel = when {
            convTitle.isNotEmpty() -> convTitle
            title.contains(":") -> title.substringBefore(":").trim()
            else -> title
        }.ifEmpty { "WhatsApp" }

        val senderLabel = when {
            convTitle.isNotEmpty() && title.isNotEmpty() && title != convTitle -> title
            title.contains(":") -> title.substringAfter(":").trim()
            else -> ""
        }

        val watchedCsv = getWatchedGroups(applicationContext)
        if (!matchesWatchedGroup(groupLabel, watchedCsv)) return

        try {
            val currentArr = JSONArray(getInboxJson(applicationContext))
            val dedupeSig = "${groupLabel.lowercase(Locale.ROOT)}|${body.take(120).lowercase(Locale.ROOT)}"
            for (i in 0 until minOf(currentArr.length(), 10)) {
                val existing = currentArr.optJSONObject(i) ?: continue
                val exSig = "${existing.optString("group").lowercase(Locale.ROOT)}|${existing.optString("text").take(120).lowercase(Locale.ROOT)}"
                if (exSig == dedupeSig) return
            }

            val now = SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH).format(Date())
            val item = JSONObject().apply {
                put("id", "wa_${System.currentTimeMillis()}")
                put("group", groupLabel)
                put("sender", senderLabel)
                put("text", body)
                put("receivedAt", now)
                put("source", if (pkg == "com.whatsapp.w4b") "WhatsApp Business" else "WhatsApp")
            }

            val updated = JSONArray()
            updated.put(item)
            val maxKeep = 29
            for (i in 0 until minOf(currentArr.length(), maxKeep)) {
                updated.put(currentArr.get(i))
            }

            getSharedPreferences(PREFS_WA, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_WA_INBOX, updated.toString())
                .apply()

            val intent = Intent(ACTION_WA_CAUSELIST_CAPTURED).apply {
                setPackage(packageName)
            }
            sendBroadcast(intent)
        } catch (_: Exception) {
        }
    }
}
