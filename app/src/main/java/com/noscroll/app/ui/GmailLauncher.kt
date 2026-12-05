package com.noscroll.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.noscroll.app.data.EmailDraft

/**
 * Sıfır INTERNET izni ile kullanıcının kendi Gmail uygulamasına (veya yedek e-posta istemcisine)
 * hazır konu ve biçimlendirilmiş gövde ile taslak aktaran yardımcı.
 */
object GmailLauncher {

    private const val TAG = "GmailLauncher"
    private const val GMAIL_PACKAGE = "com.google.android.gm"

    fun openDraftInGmail(context: Context, draft: EmailDraft): Boolean {
        val encodedSubject = Uri.encode(draft.subject)
        val encodedBody = Uri.encode(draft.body)
        val mailtoUri = Uri.parse("mailto:${draft.recipient}?subject=$encodedSubject&body=$encodedBody")

        // 1. Öncelik: Doğrudan Gmail uygulamasını aç
        val gmailIntent = Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
            setPackage(GMAIL_PACKAGE)
            putExtra(Intent.EXTRA_SUBJECT, draft.subject)
            putExtra(Intent.EXTRA_TEXT, draft.body)
            if (draft.recipient.isNotEmpty()) {
                putExtra(Intent.EXTRA_EMAIL, arrayOf(draft.recipient))
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(gmailIntent)
            return true
        } catch (e: Exception) {
            Log.d(TAG, "Gmail paketi doğrudan açılamadı, genel e-posta seçicisine düşülüyor: ${e.message}")
        }

        // 2. Fallback: Cihazdaki herhangi bir e-posta uygulaması
        return try {
            val fallbackIntent = Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
                putExtra(Intent.EXTRA_SUBJECT, draft.subject)
                putExtra(Intent.EXTRA_TEXT, draft.body)
                if (draft.recipient.isNotEmpty()) {
                    putExtra(Intent.EXTRA_EMAIL, arrayOf(draft.recipient))
                }
            }
            val chooser = Intent.createChooser(fallbackIntent, "E-posta ile Gönder").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            Log.e(TAG, "E-posta istemcisi bulunamadı", e)
            false
        }
    }
}
