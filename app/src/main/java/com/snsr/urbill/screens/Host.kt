package com.snsr.urbill.screens

import androidx.compose.runtime.Composable
import com.snsr.urbill.state.AppStore
import com.snsr.urbill.state.DialogRoute
import com.snsr.urbill.state.SheetRoute

/**
 * One place that turns the current sheet or dialog route into UI.
 * Every sheet and dialog closes through the store so the back action stays simple.
 */
@Composable
fun SheetAndDialogHost(store: AppStore) {
    val sheet = store.sheet
    if (sheet != null) {
        when (sheet) {
            is SheetRoute.Qty -> QtySheet(store, sheet)
            is SheetRoute.CatMenu -> CatMenuSheet(store, sheet.catId)
            is SheetRoute.CatRename -> CatRenameSheet(store, sheet.catId)
            is SheetRoute.CatReorder -> CatReorderSheet(store)
            is SheetRoute.CatAddProducts -> CatAddProductsSheet(store, sheet)
            is SheetRoute.CatCreate -> CatCreateSheet(store)
            is SheetRoute.Overflow -> OverflowSheet(store)
            is SheetRoute.Discount -> DiscountSheet(store)
            is SheetRoute.TempItem -> TemporaryItemSheet(store, sheet)
            is SheetRoute.Customer -> CustomerSheet(store)
            // The sheet uses the bill and options captured when the owner tapped the action.
            is SheetRoute.Share -> ShareSheet(store, sheet.mode, sheet.bill, sheet.options, sheet.requestId)
            is SheetRoute.ShareUrbill -> ShareUrbillSheet(store)
            is SheetRoute.HistFilter -> HistFilterSheet(store)
            is SheetRoute.HistMenu -> HistMenuSheet(store)
            is SheetRoute.HistSort -> HistSortSheet(store)
            is SheetRoute.BillRow -> BillRowSheet(store, sheet.no)
            is SheetRoute.ItemMenu -> ItemMenuSheet(store, sheet.productId)
            is SheetRoute.ImageMore -> ImageMoreSheet(store, sheet.productId)
            is SheetRoute.ImageUrl -> ImageUrlSheet(store, sheet.productId)
            is SheetRoute.LogoPick -> LogoPickSheet(store)
            is SheetRoute.TutorialList -> TutorialListSheet(store)
            is SheetRoute.ChargeEdit -> ChargeEditorSheet(store, sheet.id)
            is SheetRoute.ProductIO -> Unit
        }
    }

    val dialog = store.dialog
    if (dialog != null) {
        when (dialog) {
            is DialogRoute.ClearCart -> ClearCartDialog(store)
            is DialogRoute.CatDelete -> CatDeleteDialog(store, dialog.catId)
            is DialogRoute.CatRemove -> CatRemoveDialog(store, dialog.catId, dialog.productId)
            is DialogRoute.ProductDelete -> ProductDeleteDialog(store, dialog.productId)
            is DialogRoute.DupBarcode -> DupBarcodeDialog(store, dialog.productId, dialog.code)
            is DialogRoute.PaymentConfirm -> PaymentConfirmDialog(store)
            is DialogRoute.PrinterOff -> PrinterOffDialog(store)
            is DialogRoute.BillVoid -> BillVoidDialog(store, dialog.no)
            is DialogRoute.MarkPaid -> MarkPaidDialog(store, dialog.no, dialog.methodKey)
            is DialogRoute.Refund -> RefundDialog(store, dialog.no, dialog.amountPaise, dialog.methodKey)
            is DialogRoute.BillDelete -> BillDeleteDialog(store, dialog.no)
            is DialogRoute.ArchivedDelete -> ArchivedDeleteDialog(store)
            is DialogRoute.KeepCustomTotal -> KeepCustomTotalDialog(store)
            is DialogRoute.ResetBarcode -> ResetBarcodeDialog(store)
            is DialogRoute.SampleCheckout -> SampleCheckoutDialog(store)
            is DialogRoute.ProductsDelete -> ProductsDeleteDialog(store, dialog.ids)
            is DialogRoute.ChargeDelete -> ChargeDeleteDialog(store, dialog.id)
        }
    }
}
