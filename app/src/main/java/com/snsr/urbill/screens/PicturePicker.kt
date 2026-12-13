package com.snsr.urbill.screens

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.snsr.urbill.data.saveBrandImage
import com.snsr.urbill.state.AppStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * One guarded entry point for "upload a picture from this phone".
 *
 * ActivityResultRegistry.onLaunch() calls ActivityCompat.startActivityForResult() with no try/catch
 * of any kind. Verified with javap on activity 1.10.1: its only exception handler covers
 * IntentSender.SendIntentException, so the startActivityForResult call at bytecode 292 sits outside
 * the handler table. A device, or a restricted profile, with no activity that answers the picker
 * intent therefore throws ActivityNotFoundException on the main thread and the app dies.
 *
 * Store logo and Signature were the two screens that opened a picker straight from a page the owner
 * lands on, which is why those two were the two reported crashes. Every upload in the app now goes
 * through this file, so a missing picker shows a short honest line instead of closing the app.
 */

/** Shown when the phone has nothing installed that can answer the photo picker. */
internal const val NO_PICKER_MESSAGE = "No photo picker on this phone · use Files to choose"

/**
 * Runs [launch] and turns a missing picker into a toast.
 *
 * Split out from the launcher extension so the guard can be tested without a real registry.
 */
internal fun guardPickerLaunch(store: AppStore, launch: () -> Unit) {
    try {
        launch()
    } catch (_: ActivityNotFoundException) {
        store.toast(NO_PICKER_MESSAGE)
    }
}

/** Launches the photo picker, reporting a missing handler instead of crashing. */
fun ActivityResultLauncher<PickVisualMediaRequest>.launchPicturePicker(store: AppStore) {
    guardPickerLaunch(store) {
        launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
}

/** Launches a single-picture picker, then hands the chosen URI to [onPicked]. */
@Composable
fun rememberPicturePicker(store: AppStore, onPicked: (Uri) -> Unit): () -> Unit {
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { onPicked(uri) }
    }
    return remember(picker, store) { { picker.launchPicturePicker(store) } }
}

/**
 * Logo and signature upload: stores the picked picture and reports the outcome in a toast.
 * [onSaved] receives the stored file name only when the copy succeeded.
 */
@Composable
fun rememberBrandImagePicker(
    store: AppStore,
    logo: Boolean,
    savedMessage: String,
    onSaved: (String) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    return rememberPicturePicker(store) { uri ->
        scope.launch {
            val name = withContext(Dispatchers.IO) { saveBrandImage(context, uri, logo) }
            if (name != null) {
                onSaved(name)
                store.toast(savedMessage)
            } else {
                store.toast("Could not read that image")
            }
        }
    }
}
