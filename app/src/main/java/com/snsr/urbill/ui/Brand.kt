package com.snsr.urbill.ui

import android.content.Context
import android.content.Intent
import android.net.Uri

/*
 * The official URbill website.
 *
 * This is the deployed owner site (https://urbill.ai.studio/), the same address published in the
 * README and the website footer. It is used by the optional "Made with URbill" receipt mark, so a
 * customer who taps the mark on a receipt reaches the real project page. No other address is
 * embedded anywhere in the app.
 */
const val URBILL_SITE_URL = com.snsr.urbill.data.BrandArt.SITE_URL

/** The optional receipt mark text. Not a compulsory credit; the owner can switch it off. */
const val URBILL_MARK_TEXT = com.snsr.urbill.data.BrandArt.MARK_TEXT

/**
 * Opens a web address in the phone's browser.
 *
 * Returns false when no app can open it, so the caller can show an honest message instead of
 * pretending something opened. The activity is started on the application context, so a wrapped
 * language context can never break it.
 */
fun openWebsite(context: Context, url: String = URBILL_SITE_URL): Boolean = try {
    context.applicationContext.startActivity(
        Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
    true
} catch (_: Exception) {
    false
}
