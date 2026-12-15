package com.snsr.urbill.data

import java.net.URLEncoder

/*
 * A GitHub issue link, built on the phone.
 *
 * There is no backend, no token and no automatic submission: the owner chooses a kind, types a
 * description, and the app opens the public GitHub issue form with the title and body already
 * filled in. The owner signs in with their own GitHub account and presses Submit. That keeps the
 * app free of credentials and free of any private data leaving the phone without a deliberate tap.
 *
 * The text contains only what the owner typed plus the app version and generic device information.
 * No bill, customer, phone number, signature, log or file is ever attached, and the screen tells
 * the owner to remove private details and to attach screenshots on GitHub by hand.
 */
object IssueReport {

    /** The public new-issue form for this repository. */
    const val NEW_ISSUE_URL = "https://github.com/itzSNSR/URbill/issues/new"

    /** Shown on the report screen and in the body. */
    const val REDACTION_WARNING =
        "Remove customer names, phone numbers, bill amounts and any other private details before you submit."

    data class Kind(val key: String, val label: String, val prefix: String)

    val KINDS = listOf(
        Kind("bug", "Bug", "[Bug]"),
        Kind("crash", "Crash", "[Crash]"),
        Kind("feature", "Feature request", "[Feature]")
    )

    fun kindOf(key: String): Kind = KINDS.firstOrNull { it.key == key } ?: KINDS.first()

    /** Title with the selected kind as a prefix. Empty input still gives a usable title. */
    fun title(kind: String, summary: String): String {
        val clean = summary.trim().replace(Regex("\\s+"), " ").ifBlank { "URbill issue" }
        return (kindOf(kind).prefix + " " + clean).take(140)
    }

    /** Body: what happened, then reviewable app and device details. */
    fun body(
        kind: String,
        description: String,
        versionName: String,
        versionCode: Int,
        androidRelease: String,
        apiLevel: Int,
        device: String
    ): String {
        val what = when (kindOf(kind).key) {
            "crash" -> "What I was doing when it crashed"
            "feature" -> "What I would like URbill to do"
            else -> "What happened"
        }
        return buildString {
            appendLine("**$what**")
            appendLine(description.trim().ifBlank { "(describe it here)" })
            appendLine()
            appendLine("**App**")
            appendLine("URbill $versionName ($versionCode)")
            appendLine("Android $androidRelease (API $apiLevel)")
            appendLine("Device $device")
            appendLine()
            appendLine("---")
            appendLine(REDACTION_WARNING)
        }
    }

    /**
     * The exact URL the browser opens.
     *
     * `URLEncoder` is form encoding (space becomes `+`), which is what a GitHub query string
     * expects, and it handles every non-ASCII character in an owner's own language.
     */
    fun url(
        kind: String,
        summary: String,
        description: String,
        versionName: String,
        versionCode: Int,
        androidRelease: String,
        apiLevel: Int,
        device: String
    ): String {
        val t = encode(title(kind, summary))
        val b = encode(body(kind, description, versionName, versionCode, androidRelease, apiLevel, device))
        return "$NEW_ISSUE_URL?title=$t&body=$b"
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
}
