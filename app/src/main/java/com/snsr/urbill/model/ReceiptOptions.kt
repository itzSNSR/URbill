package com.snsr.urbill.model

/*
 * One immutable set of receipt render options.
 *
 * The preview, the saved PDF, the shared PDF, WhatsApp, print and View PDF all read this object,
 * so the sheet can never show Modern on A5 while the file is written as Thermal on A4. The old
 * code passed only a mode and a bill number to the share sheet, and the PDF builder fell back to
 * the saved bill or the Settings defaults, which is why every export looked the same.
 *
 * These options change appearance only. They never touch a saved bill, its money, its customer or
 * its store snapshot.
 */
data class ReceiptOptions(
    val template: ReceiptTemplate,
    val paper: PaperSize,
    val showSignature: Boolean,
    val signaturePaidOnly: Boolean,
    val showWatermark: Boolean
) {
    companion object {
        /** The options a bill was saved with, or the current Settings defaults. */
        fun of(state: com.snsr.urbill.state.AppState, bill: Bill): ReceiptOptions = ReceiptOptions(
            template = bill.details?.template ?: state.receiptTemplate,
            paper = bill.details?.paper ?: state.paper,
            showSignature = bill.details?.showSignature ?: state.showSignature,
            signaturePaidOnly = bill.details?.signaturePaidOnly ?: state.signaturePaidOnly,
            showWatermark = state.showWatermark
        )
    }
}
