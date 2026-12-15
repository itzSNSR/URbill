package com.snsr.urbill.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsr.urbill.R
import com.snsr.urbill.data.PromoShare
import com.snsr.urbill.state.AppStore
import com.snsr.urbill.ui.Btn
import com.snsr.urbill.ui.BtnSize
import com.snsr.urbill.ui.BtnVariant
import com.snsr.urbill.ui.CardBox
import com.snsr.urbill.ui.NoteBox
import com.snsr.urbill.ui.U
import com.snsr.urbill.ui.UrbSheet
import com.snsr.urbill.ui.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Share URbill: the original 16:9 poster and the owner's caption, with a copy-caption and
 * text-only fallback. The preview is the bundled artwork itself; the shared file is a verbatim
 * copy of it. No shop, customer or payment data is included.
 */
@Composable
fun ShareUrbillSheet(store: AppStore) {
    val c = U
    val context = LocalContext.current
    var poster by remember { mutableStateOf<File?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        val prepared = withContext(Dispatchers.IO) {
            try {
                PromoShare.preparePoster(context)
            } catch (e: Exception) {
                null
            }
        }
        if (prepared == null) error = "Could not prepare the poster." else poster = prepared
    }
    UrbSheet(
        title = "Share URbill",
        sub = "Poster and caption. No business data is included.",
        onClose = store::closeSheet
    ) {
        Text(tr("Poster preview"), fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = c.ink2)
        Spacer(Modifier.height(6.dp))
        Image(
            painter = painterResource(R.drawable.urbill_share_poster),
            contentDescription = "URbill promotional poster",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(16.dp))
                .background(c.surface2)
        )
        Spacer(Modifier.height(12.dp))
        Text(tr("Caption"), fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = c.ink2)
        Spacer(Modifier.height(6.dp))
        CardBox(pad = 12.dp) {
            Text(PromoShare.CAPTION, fontSize = 12.5.sp, lineHeight = 18.sp, color = c.ink)
        }
        message?.let {
            Spacer(Modifier.height(10.dp))
            NoteBox(it, tone = "blue")
        }
        error?.let {
            Spacer(Modifier.height(10.dp))
            NoteBox(it, tone = "amber")
        }
        Spacer(Modifier.height(14.dp))
        Btn(
            "Share poster",
            {
                val file = poster
                if (file == null) {
                    message = error ?: "The poster is still getting ready."
                } else if (PromoShare.sharePoster(context, file)) {
                    message = null
                } else {
                    message = "No app can receive the poster. Copy the caption or share text only."
                }
            },
            full = true, size = BtnSize.LG, icon = Icons.Filled.Share, enabled = poster != null
        )
        Spacer(Modifier.height(8.dp))
        Btn(
            "Copy caption",
            {
                message = if (PromoShare.copyCaption(context)) "Caption copied"
                else "Could not copy the caption. Select the caption text above instead."
            },
            full = true, variant = BtnVariant.OUTLINE, size = BtnSize.MD, icon = Icons.Filled.ContentCopy
        )
        Spacer(Modifier.height(8.dp))
        Btn(
            "Share text only",
            {
                message = if (PromoShare.shareText(context)) null else "No app can receive shared text."
            },
            full = true, variant = BtnVariant.OUTLINE, size = BtnSize.MD
        )
        Spacer(Modifier.height(10.dp))
        NoteBox(
            "WhatsApp shows the caption in bold. Other apps get clean plain text. Some apps share only the picture and ignore the caption, so Copy caption is always available. URbill sends no personal or business data with this share.",
            icon = Icons.Filled.Info
        )
        Spacer(Modifier.height(8.dp))
    }
}
