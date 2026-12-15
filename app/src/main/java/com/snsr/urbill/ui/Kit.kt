package com.snsr.urbill.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.List
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.snsr.urbill.data.loadStoredImage
import com.snsr.urbill.model.*

/** Fills its box with a saved picture using Crop (no letterbox). Used by the 1:1 grid art. */
@Composable
fun StoredImageCover(name: String?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap by produceState<android.graphics.Bitmap?>(null, name) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            loadStoredImage(context, name, maxPx = 1024)
        }
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        val image = bitmap
        if (image != null) {
            Image(
                image.asImageBitmap(),
                contentDescription = tr("Product photo"),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(Icons.Outlined.Image, contentDescription = null, tint = U.ink3, modifier = Modifier.size(32.dp))
        }
    }
}

/**
 * Shows a saved local image, for example the store logo.
 *
 * The decode is sampled through [loadStoredImage] so a large picture can never be inflated at full
 * resolution into a 72 dp thumbnail. Decoding here used to ignore the sample size, which threw
 * OutOfMemoryError on low-memory phones as soon as a tall photo was saved as the store logo.
 */
@Composable
fun StoredImage(name: String?, size: Dp, radius: Dp = 12.dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap by produceState<android.graphics.Bitmap?>(null, name) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            loadStoredImage(context, name, maxPx = 1024)
        }
    }
    val image = bitmap
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(U.surface2),
        contentAlignment = Alignment.Center
    ) {
        if (image != null) {
            Image(
                image.asImageBitmap(),
                contentDescription = tr("Saved image"),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(Icons.Outlined.Image, contentDescription = null, tint = U.ink3, modifier = Modifier.size(size * 0.4f))
        }
    }
}

/**
 * Shows a saved image inside a fixed box without cutting it.
 *
 * [StoredImage] is a square thumbnail and crops with `ContentScale.Crop`, which is right for a
 * product tile and wrong for a signature: a wide signature in a square box lost its ends. This
 * variant keeps the whole picture (letterboxed, never stretched) inside the requested width and
 * height, which is what the receipt preview and the signature screen need.
 */
@Composable
fun StoredImageFitted(name: String?, width: Dp, height: Dp, modifier: Modifier = Modifier, label: String = "Saved signature") {
    val context = LocalContext.current
    val bitmap by produceState<android.graphics.Bitmap?>(null, name) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            loadStoredImage(context, name, maxPx = 1024)
        }
    }
    Box(modifier.width(width).height(height), contentAlignment = Alignment.Center) {
        val image = bitmap
        if (image != null) {
            Image(
                image.asImageBitmap(),
                contentDescription = tr(label),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/* ------------------------------------------------------------------ */
/* Tokens                                                             */
/* ------------------------------------------------------------------ */

val U: UrbColors
    @Composable get() = LocalUrb.current

val SCANNER_LIFT = 20.dp

private val R_CARD = 16.dp
private val R_FIELD = 12.dp
private val R_CHIP = 10.dp

/* ------------------------------------------------------------------ */
/* Buttons                                                            */
/* ------------------------------------------------------------------ */

enum class BtnVariant { PRIMARY, TONAL, OUTLINE, TEXT, DANGER, DANGER_TONAL, SURFACE }
enum class BtnSize { SM, MD, LG }

@Composable
fun Btn(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: BtnVariant = BtnVariant.PRIMARY,
    size: BtnSize = BtnSize.MD,
    icon: ImageVector? = null,
    trailing: ImageVector? = null,
    enabled: Boolean = true,
    full: Boolean = false
) {
    val c = U
    val bg = when (variant) {
        BtnVariant.PRIMARY -> c.primary
        BtnVariant.TONAL -> c.primarySoft
        BtnVariant.OUTLINE -> Color.Transparent
        BtnVariant.TEXT -> Color.Transparent
        BtnVariant.DANGER -> Color(0xFFB3261E)
        BtnVariant.DANGER_TONAL -> c.dangerSoft
        BtnVariant.SURFACE -> c.surface
    }
    val fg = when (variant) {
        BtnVariant.PRIMARY -> c.onPrimary
        BtnVariant.TONAL -> c.onPrimarySoft
        BtnVariant.OUTLINE -> c.ink
        BtnVariant.TEXT -> c.primary
        BtnVariant.DANGER -> Color.White
        BtnVariant.DANGER_TONAL -> c.danger
        BtnVariant.SURFACE -> c.ink
    }
    val height = when (size) { BtnSize.LG -> 52.dp; BtnSize.MD -> 48.dp; BtnSize.SM -> 34.dp }
    val pad = when (size) { BtnSize.LG -> 22.dp; BtnSize.MD -> 18.dp; BtnSize.SM -> 13.dp }
    val iconSize = if (size == BtnSize.SM) 16.dp else 20.dp
    val radius = if (size == BtnSize.SM) 9.dp else 12.dp
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && enabled) 0.975f else 1f, spring(stiffness = 900f), label = "press")
    Row(
        modifier = modifier
            .then(if (full) Modifier.fillMaxWidth() else Modifier)
            .heightIn(min = height)
            .scale(scale)
            .alpha(if (enabled) 1f else 0.38f)
            .clip(RoundedCornerShape(radius))
            .background(bg)
            .then(if (variant == BtnVariant.OUTLINE) Modifier.border(1.dp, c.line, RoundedCornerShape(radius)) else Modifier)
            .then(
                if (variant == BtnVariant.SURFACE) Modifier.shadow(1.dp, RoundedCornerShape(radius)) else Modifier
            )
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = pad, vertical = 5.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(iconSize))
            Spacer(Modifier.width(7.dp))
        }
        Text(
            tr(text),
            color = fg,
            fontSize = if (size == BtnSize.LG) 15.sp else 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = if (full) Int.MAX_VALUE else 2,
            lineHeight = 18.sp,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis
        )
        if (trailing != null) {
            Spacer(Modifier.width(6.dp))
            Icon(trailing, contentDescription = null, tint = fg, modifier = Modifier.size(iconSize))
        }
    }
}

/** Keep related full-width actions paired where the labels have room to breathe. */
@Composable
fun ActionPair(first: @Composable () -> Unit, second: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth < 304.dp * LocalDensity.current.fontScale) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { first(); second() }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { first() }
                Box(Modifier.weight(1f)) { second() }
            }
        }
    }
}

@Composable
fun IconBtn(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: String = "plain",
    size: Dp = 40.dp
) {
    val c = U
    val (bg, fg) = when (tone) {
        "soft" -> c.surface2 to c.ink
        "surface" -> c.surface to c.ink
        "primary" -> c.primary to c.onPrimary
        "danger" -> c.dangerSoft to c.danger
        else -> Color.Transparent to c.ink
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, spring(stiffness = 1000f), label = "iconPress")
    Box(
        modifier = modifier
            .size(size)
            .scale(scale)
            .clip(RoundedCornerShape(size / 3))
            .background(bg)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = tr(label), tint = fg, modifier = Modifier.size(size * 0.46f))
    }
}

/* ------------------------------------------------------------------ */
/* Bars                                                               */
/* ------------------------------------------------------------------ */

@Composable
fun TopBar(
    title: String,
    sub: String? = null,
    onBack: (() -> Unit)? = null,
    lead: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null
) {
    val c = U
    Row(
        modifier = Modifier
            .padding(horizontal = 14.dp)
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconBtn(Icons.AutoMirrored.Filled.ArrowBack, "Back", onBack, size = 48.dp, tone = "soft")
            Spacer(Modifier.width(10.dp))
        } else if (lead != null) {
            lead()
            Spacer(Modifier.width(11.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                tr(title),
                fontFamily = Inter,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.2).sp,
                color = c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (sub != null) {
                Text(
                    tr(sub),
                    fontFamily = Inter,
                    fontSize = 12.5.sp,
                    color = c.ink3,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (actions != null) Row(verticalAlignment = Alignment.CenterVertically) { actions() }
    }
}

@Composable
fun StoreLogo(store: com.snsr.urbill.model.Store, size: Dp, radius: Dp = size / 3) {
    // The saved picture always wins over the emoji, so a replaced logo shows at once.
    if (store.hasLogo && store.logoPath != null) StoredImage(store.logoPath, size, radius)
    else StoreAvatar(store.logoEmoji.takeIf { store.hasLogo }, size)
}

@Composable
fun StoreAvatar(emoji: String?, size: Dp = 40.dp) {
    val c = U
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(size / 3))
            .background(if (emoji != null) c.primarySoft else c.primary),
        contentAlignment = Alignment.Center
    ) {
        if (emoji != null) {
            Text(emoji, fontSize = (size.value * 0.46f).sp)
        } else {
            Icon(Icons.Filled.Storefront, contentDescription = null, tint = c.onPrimary, modifier = Modifier.size(size * 0.5f))
        }
    }
}

/* ------------------------------------------------------------------ */
/* Screen scaffold                                                    */
/* ------------------------------------------------------------------ */

@Composable
fun ScreenScaffold(
    title: String,
    sub: String? = null,
    onBack: (() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    bottomPad: Dp = 28.dp,
    scrollState: androidx.compose.foundation.ScrollState? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = U
    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
    ) {
        Spacer(Modifier.height(8.dp))
        TopBar(title = title, sub = sub, onBack = onBack, actions = actions)
        Spacer(Modifier.height(4.dp))
        // A saveable scroll state, not a fresh one. It is stored under the route's saveable key, so
        // opening a lower Settings row and pressing Back returns to the same scroll position.
        val scroll = scrollState ?: androidx.compose.runtime.saveable.rememberSaveable(
            saver = androidx.compose.foundation.ScrollState.Saver
        ) { androidx.compose.foundation.ScrollState(0) }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(scroll)
                .padding(bottom = bottomPad),
            content = content
        )
        if (footer != null) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(c.bg)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .navigationBarsPadding()
            ) { footer() }
        }
    }
}

/* ------------------------------------------------------------------ */
/* Sheets and dialogs                                                 */
/* ------------------------------------------------------------------ */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UrbSheet(
    title: String? = null,
    sub: String? = null,
    onClose: () -> Unit,
    footer: (@Composable () -> Unit)? = null,
    tall: Boolean = false,
    inTour: Boolean = false,
    lead: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = U
    val maxSheetHeight = (LocalConfiguration.current.screenHeightDp * (if (tall) 0.92f else 0.86f)).dp
    val sheetBody: @Composable () -> Unit = {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                // Keeps the sheet footer, and so the main action, above the keyboard on every
                // screen, including the Temporary Item sheet.
                .imePadding()
                .navigationBarsPadding()
        ) {
            Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(width = 38.dp, height = 4.dp).clip(CircleShape).background(c.ink3.copy(alpha = 0.35f)))
            }
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 14.dp, top = 14.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (lead != null) {
                    Box(Modifier.padding(end = 12.dp)) { lead() }
                }
                Column(Modifier.weight(1f)) {
                    if (title != null) {
                        Text(
                            tr(title),
                            fontFamily = Inter,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (sub != null) {
                        Text(
                            tr(sub),
                            fontFamily = Inter,
                            fontSize = 12.5.sp,
                            color = c.ink3,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconBtn(Icons.Filled.Close, "Close", onClose, tone = "soft", size = 36.dp)
            }
            HorizontalDivider(c.line.copy(alpha = 0.8f))
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) { content() }
            if (footer != null) {
                HorizontalDivider(c.line.copy(alpha = 0.8f))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(c.surface)
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) { footer() }
            } else {
                Spacer(Modifier.height(16.dp))
            }
        }
    }
    // A platform modal is above the coach marks. During the quantity tour only, keep the
    // same controls in the root window so their bounds and the tutorial share coordinates.
    if (inTour) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.42f)).clickable { onClose() },
            contentAlignment = Alignment.BottomCenter) {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(c.surface).clickable(enabled = false) {}) { sheetBody() }
        }
    } else {
        val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onClose,
            sheetState = state,
            containerColor = c.surface,
            scrimColor = Color.Black.copy(alpha = 0.42f),
            dragHandle = null,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            sheetBody()
        }
    }
}

@Composable
fun UrbDialog(
    title: String,
    body: String? = null,
    icon: ImageVector? = null,
    tone: String = "neutral",
    onDismiss: () -> Unit,
    content: (@Composable ColumnScope.() -> Unit)? = null,
    actions: @Composable () -> Unit
) {
    val c = U
    val (iconBg, iconFg) = when (tone) {
        "danger" -> c.dangerSoft to c.danger
        "primary" -> c.primarySoft to c.onPrimarySoft
        "warn" -> c.warnSoft to c.warn
        else -> c.surface2 to c.ink
    }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .shadow(18.dp, RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp))
                .background(c.surface)
                .padding(22.dp)
        ) {
            if (icon != null) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) { Icon(icon, contentDescription = null, tint = iconFg, modifier = Modifier.size(22.dp)) }
                Spacer(Modifier.height(14.dp))
            }
            Text(
                tr(title),
                fontFamily = Inter,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.ink,
                modifier = Modifier.fillMaxWidth()
            )
            if (body != null) {
                Spacer(Modifier.height(7.dp))
                Text(tr(body), fontFamily = Inter, fontSize = 14.sp, lineHeight = 21.sp, color = c.ink2)
            }
            if (content != null) {
                Spacer(Modifier.height(10.dp))
                content()
            }
            Spacer(Modifier.height(20.dp))
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) { actions() }
        }
    }
}

/* ------------------------------------------------------------------ */
/* Inputs                                                             */
/* ------------------------------------------------------------------ */

@Composable
fun Field(
    label: String? = null,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    prefix: String? = null,
    suffix: String? = null,
    hint: String? = null,
    error: String? = null,
    optional: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    big: Boolean = false,
    multiline: Boolean = false,
    leadingIcon: ImageVector? = null,
    maxChars: Int? = null,
    enabled: Boolean = true
) {
    val c = U
    Column(modifier.fillMaxWidth()) {
        if (label != null) {
            Row(Modifier.padding(start = 2.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr(label), fontFamily = Inter, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = c.ink2)
                if (optional) {
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Optional"), fontFamily = Inter, fontSize = 11.sp, color = c.ink3)
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else 0.55f)
                .heightIn(min = if (big) 60.dp else if (multiline) 74.dp else 50.dp)
                .clip(RoundedCornerShape(R_FIELD))
                .background(if (enabled) c.surface else c.surface2)
                .border(
                    width = 1.dp,
                    color = if (error != null) c.danger else c.line,
                    shape = RoundedCornerShape(R_FIELD)
                )
                .padding(horizontal = 13.dp, vertical = if (multiline) 12.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, tint = c.ink3, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
            }
            if (prefix != null) {
                Text(prefix, fontFamily = Inter, fontSize = if (big) 21.sp else 15.sp, fontWeight = FontWeight.Medium, color = c.ink2)
                Spacer(Modifier.width(6.dp))
            }
            BasicTextField(
                value = value,
                onValueChange = { v -> onChange(if (maxChars != null) v.take(maxChars) else v) },
                modifier = Modifier.weight(1f),
                enabled = enabled,
                readOnly = !enabled,
                textStyle = TextStyle(
                    fontFamily = Inter,
                    color = c.ink,
                    fontSize = if (big) 23.sp else 15.sp,
                    fontWeight = if (big) FontWeight.SemiBold else FontWeight.Normal
                ),
                singleLine = !multiline,
                maxLines = if (multiline) 3 else 1,
                cursorBrush = SolidColor(c.primary),
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(
                                tr(placeholder),
                                fontFamily = Inter,
                                fontSize = if (big) 23.sp else 15.sp,
                                color = c.ink3,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        inner()
                    }
                }
            )
            if (suffix != null) {
                Spacer(Modifier.width(6.dp))
                Text(suffix, fontFamily = Inter, fontSize = 13.sp, color = c.ink3, fontWeight = FontWeight.Medium)
            }
        }
        if (error != null || hint != null) {
            Text(
                tr(error ?: hint!!),
                fontFamily = Inter,
                fontSize = 11.5.sp,
                color = if (error != null) c.danger else c.ink3,
                modifier = Modifier.padding(start = 2.dp, top = 5.dp),
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
fun SearchField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String = "Search",
    modifier: Modifier = Modifier
) {
    val c = U
    Row(
        modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(R_FIELD))
            .background(c.surface)
            .border(1.dp, c.line, RoundedCornerShape(R_FIELD))
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Search, contentDescription = null, tint = c.ink3, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(9.dp))
        BasicTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            textStyle = TextStyle(fontFamily = Inter, color = c.ink, fontSize = 14.5.sp),
            cursorBrush = SolidColor(c.primary),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(tr(placeholder), fontFamily = Inter, color = c.ink3, fontSize = 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    inner()
                }
            }
        )
        if (value.isNotEmpty()) {
            IconBtn(Icons.Filled.Close, "Clear", { onChange("") }, size = 28.dp, tone = "soft")
        }
    }
}

@Composable
fun UrbSwitch(on: Boolean, onChange: (Boolean) -> Unit, label: String? = null) {
    val c = U
    val track by animateColorAsState(if (on) c.primary else c.surface3, tween(160), label = "track")
    val thumb by animateFloatAsState(if (on) 1f else 0f, spring(dampingRatio = 0.85f, stiffness = 700f), label = "thumb")
    Box(
        Modifier
            .size(width = 44.dp, height = 26.dp)
            .clip(CircleShape)
            .background(track)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onChange(!on) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            Modifier
                .padding(horizontal = 3.dp)
                .offset(x = (18.dp * thumb))
                .size(20.dp)
                .shadow(1.dp, CircleShape)
                .clip(CircleShape)
                .background(if (on) Color.White else c.surface)
        )
    }
}

@Composable
fun CheckRow(on: Boolean, onChange: (Boolean) -> Unit, label: String) {
    val c = U
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onChange(!on) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(21.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (on) c.primary else Color.Transparent)
                .border(1.5.dp, if (on) c.primary else c.ink3, RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (on) Icon(Icons.Filled.Check, contentDescription = null, tint = c.onPrimary, modifier = Modifier.size(14.dp))
        }
        Spacer(Modifier.width(11.dp))
        Text(tr(label), fontFamily = Inter, fontSize = 14.sp, color = c.ink)
    }
}

@Composable
fun RadioRow(on: Boolean, onClick: () -> Unit, label: String, sub: String? = null) {
    val c = U
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(20.dp)
                .clip(CircleShape)
                .border(1.5.dp, if (on) c.primary else c.ink3, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (on) Box(Modifier.size(10.dp).clip(CircleShape).background(c.primary))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(tr(label), fontFamily = Inter, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = c.ink)
            if (sub != null) Text(tr(sub), fontFamily = Inter, fontSize = 12.sp, color = c.ink3, lineHeight = 16.sp)
        }
    }
}

@Composable
fun ChoiceChip(
    text: String,
    active: Boolean = false,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    val c = U
    Row(
        modifier
            .heightIn(min = if (icon == null) 34.dp else 48.dp)
            .semantics { selected = active }
            .clip(RoundedCornerShape(R_CHIP))
            .background(if (active) c.primary else c.surface)
            .border(1.dp, if (active) c.primary else c.line, RoundedCornerShape(R_CHIP))
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = if (active) c.onPrimary else c.ink2, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(
            // Chip labels are static English in the call sites, so they translate here, once.
            // A category or a product name is not a key and passes through unchanged.
            tr(text),
            fontFamily = Inter,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = if (active) c.onPrimary else c.ink2,
            maxLines = if (icon == null) 1 else Int.MAX_VALUE
        )
    }
}

@Composable
fun FilterChip(text: String, active: Boolean, onClick: () -> Unit) {
    ChoiceChip(text, active, onClick = onClick)
}

/**
 * Choice chips that wrap onto the next line instead of scrolling out of sight.
 *
 * Use it for short option lists the owner must be able to read at a glance: selling units,
 * categories, photo actions. A horizontal scroll hides options on a narrow phone.
 *
 * Callers do not need the experimental opt-in: it is applied here, once, and this signature
 * takes plain composables rather than a `FlowRowScope` receiver.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChipFlow(
    modifier: Modifier = Modifier,
    spacing: Dp = 6.dp,
    content: @Composable () -> Unit
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) { content() }
}

/** Compact segmented control. Use it instead of long rows of pills. */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = U
    Row(
        modifier
            .clip(RoundedCornerShape(11.dp))
            .background(c.surface2)
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { index, label ->
            val on = index == selected
            Box(
                Modifier
                    .weight(1f, fill = false)
                    .heightIn(min = 32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (on) c.surface else Color.Transparent)
                    .clickable { onSelect(index) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    tr(label),
                    fontFamily = Inter,
                    fontSize = 12.5.sp,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (on) c.ink else c.ink3,
                    maxLines = 1
                )
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/* Cards and rows                                                     */
/* ------------------------------------------------------------------ */

@Composable
fun CardBox(
    modifier: Modifier = Modifier,
    pad: Dp = 16.dp,
    bg: Color? = null,
    radius: Dp = R_CARD,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = U
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(radius))
            .background(bg ?: c.surface)
            .border(1.dp, c.line.copy(alpha = 0.75f), RoundedCornerShape(radius))
            .padding(pad),
        content = content
    )
}

@Composable
fun SectionLabel(text: String) {
    Text(
        tr(text),
        fontFamily = Inter,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.1.sp,
        color = U.ink3,
        modifier = Modifier.padding(start = 2.dp, top = 12.dp, bottom = 7.dp)
    )
}

@Composable
fun RowItem(
    title: String,
    sub: String? = null,
    icon: ImageVector? = null,
    iconBg: Color? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    danger: Boolean = false,
    showDivider: Boolean = false,
    modifier: Modifier = Modifier
) {
    val c = U
    Column(modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (danger) c.dangerSoft else (iconBg ?: c.surface2)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = if (danger) c.danger else c.ink2, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    tr(title),
                    fontFamily = Inter,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (danger) c.danger else c.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (sub != null) Text(
                    tr(sub),
                    fontFamily = Inter,
                    fontSize = 12.sp,
                    color = c.ink3,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            } else if (onClick != null) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = c.ink3,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(color = c.line.copy(alpha = 0.7f), startInset = 14.dp)
        }
    }
}

@Composable
fun HorizontalDivider(color: Color = U.line, startInset: Dp = 0.dp) {
    Row(Modifier.fillMaxWidth().height(1.dp).padding(start = startInset)) {
        Box(Modifier.fillMaxSize().background(color))
    }
}

/* ------------------------------------------------------------------ */
/* Country, calling code and currency pickers                         */
/* ------------------------------------------------------------------ */

/**
 * Searchable list of countries with their calling code and usual currency.
 *
 * The list is bundled, so it works with no network and needs no location permission. Rows are
 * revealed in pages rather than in a lazy list because the sheet body already scrolls.
 */
@Composable
fun CountryPickerSheet(
    title: String = "Country",
    onPick: (Country) -> Unit,
    onClose: () -> Unit
) {
    val c = U
    var query by remember { mutableStateOf("") }
    var shown by remember { mutableStateOf(PAGE) }
    val rows = remember(query) {
        val q = query.trim().lowercase().trimStart('+')
        if (q.isEmpty()) Countries.all else Countries.all.filter {
            it.name.lowercase().contains(q) || it.iso.lowercase() == q ||
                it.dial.startsWith(q) || it.currencyCode.lowercase().contains(q)
        }
    }
    UrbSheet(title = title, sub = tr("Offline") + " · " + Countries.all.size, onClose = onClose) {
        SearchField(query, { query = it; shown = PAGE }, placeholder = "Search country or code")
        Spacer(Modifier.height(10.dp))
        if (rows.isEmpty()) {
            NoteBox("No matches")
        } else {
            val visible = rows.take(shown)
            CardBox(pad = 0.dp) {
                visible.forEachIndexed { index, row ->
                    RowItem(
                        title = row.name,
                        sub = "+${row.dial} · ${row.currencyCode}",
                        showDivider = index != visible.lastIndex,
                        onClick = { onPick(row) }
                    )
                }
            }
            if (rows.size > visible.size) {
                Spacer(Modifier.height(8.dp))
                Btn(
                    tr("Show more") + " (${rows.size - visible.size})",
                    { shown += PAGE },
                    variant = BtnVariant.OUTLINE, full = true
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            tr("Offline"),
            fontSize = 11.5.sp, color = c.ink3, lineHeight = 16.sp
        )
    }
}

private const val PAGE = 30

/** Searchable list of currencies, for a shop that bills in something unusual. */
@Composable
fun CurrencyPickerSheet(
    selected: String,
    onPick: (Currency) -> Unit,
    onClose: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var shown by remember { mutableStateOf(PAGE) }
    val rows = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) Currencies.all else Currencies.all.filter {
            it.code.lowercase().contains(q) || it.name.lowercase().contains(q) || it.symbol == q
        }
    }
    UrbSheet(title = "Currency", sub = tr("Offline") + " · " + Currencies.all.size, onClose = onClose) {        SearchField(query, { query = it; shown = PAGE }, placeholder = "Search currency or code")
        Spacer(Modifier.height(10.dp))
        if (rows.isEmpty()) {
            NoteBox("No matches")
        } else {
            val visible = rows.take(shown)
            CardBox(pad = 0.dp) {
                visible.forEachIndexed { index, row ->
                    RowItem(
                        title = "${row.code} · ${row.symbol}",
                        sub = row.name + " · " + tr("Decimal places") + " " + row.decimals,
                        trailing = if (row.code == selected) {
                            {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = U.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        } else null,
                        showDivider = index != visible.lastIndex,
                        onClick = { onPick(row) }
                    )
                }
            }
            if (rows.size > visible.size) {
                Spacer(Modifier.height(8.dp))
                Btn(
                    tr("Show more") + " (${rows.size - visible.size})",
                    { shown += PAGE },
                    variant = BtnVariant.OUTLINE, full = true
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        NoteBox(
            "Only matching products and fixed charges apply. Prices and saved bills stay in their original currency.",
            icon = Icons.Filled.Info
        )
    }
}

/**
 * Symbol shown inside a money field.
 *
 * Centralised so a zero-decimal currency does not show a stray decimal point hint and so no field
 * keeps a hardcoded rupee sign after the shop switches currency.
 */
fun currencyPrefix(currency: Currency): String = currency.symbol

private fun decimalsLabel(decimals: Int) = when (decimals) {    0 -> "no decimals"
    1 -> "1 decimal"
    else -> "$decimals decimals"
}

/**
 * Customer number entry with an explicit country code.
 *
 * The country code is a separate chip so a number from any country can be typed, pasted or edited
 * without a single global length rule. The digits are kept exactly as typed (leading zeros and all).
 */
@Composable
fun CountryDialField(
    phone: String,
    onPhone: (String) -> Unit,
    dial: String,
    onDial: (String) -> Unit,
    countryHint: String? = null
) {
    val c = U
    var picking by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 2.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Customer number"), fontFamily = Inter, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = c.ink2)
            Spacer(Modifier.width(6.dp))
            Text(tr("Optional"), fontFamily = Inter, fontSize = 11.sp, color = c.ink3)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .heightIn(min = 50.dp)
                    .clip(RoundedCornerShape(R_FIELD))
                    .background(c.surface2)
                    .border(1.dp, c.line, RoundedCornerShape(R_FIELD))
                    .clickable { picking = true }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("+$dial", fontFamily = Inter, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = c.ink)
                Spacer(Modifier.width(3.dp))
                Icon(Icons.Filled.ArrowDropDown, contentDescription = "Change country code", tint = c.ink3, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            Field(
                value = phone,
                onChange = onPhone,
                placeholder = "National number",
                keyboardType = KeyboardType.Phone,
                modifier = Modifier.weight(1f)
            )
        }
        var manualCode by remember { mutableStateOf(false) }
        CheckRow(manualCode, { manualCode = it }, "Enter calling code")
        if (manualCode) Field("Calling code", dial, { onDial(it.removePrefix("+").take(5)) },
            prefix = "+", keyboardType = KeyboardType.Phone)
        else if (countryHint != null) {
            Text(
                countryHint,
                fontSize = 11.5.sp, color = c.ink3, modifier = Modifier.padding(start = 2.dp, top = 5.dp)
            )
        }
    }
    if (picking) {
        CountryPickerSheet(
            title = "Calling code",
            onPick = { country ->
                onDial(country.dial)
                picking = false
            },
            onClose = { picking = false }
        )
    }
}

@Composable
fun DividerLine(startInset: Dp = 0.dp) {
    HorizontalDivider(U.line.copy(alpha = 0.8f), startInset)
}

@Composable
fun NoteBox(text: String, tone: String = "blue", icon: ImageVector? = null) {
    val c = U
    val (bg, fg) = when (tone) {
        "amber" -> c.warnSoft to c.warn
        "red" -> c.dangerSoft to c.danger
        "green" -> c.primarySoft to c.onPrimarySoft
        else -> c.infoSoft to c.info
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(bg)
            .padding(horizontal = 13.dp, vertical = 10.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.padding(top = 1.dp).size(16.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(tr(text), fontFamily = Inter, fontSize = 12.5.sp, lineHeight = 18.sp, color = fg, modifier = Modifier.weight(1f))
    }
}

@Composable
fun TagChip(text: String, tone: String = "neutral", leading: Painter? = null, icon: ImageVector? = null) {
    val c = U
    val (bg, fg) = when (tone) {
        "green" -> c.primarySoft to c.onPrimarySoft
        "amber" -> c.warnSoft to c.warn
        "red" -> c.dangerSoft to c.danger
        "blue" -> c.infoSoft to c.info
        else -> c.surface2 to c.ink2
    }
    Row(
        Modifier.clip(RoundedCornerShape(6.dp)).background(bg).padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            Icon(leading, contentDescription = null, tint = fg, modifier = Modifier.size(11.dp))
            Spacer(Modifier.width(4.dp))
        }
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(11.dp))
            Spacer(Modifier.width(4.dp))
        }
        // Static badges such as Demo and Hidden translate; product names and counts pass through.
        Text(tr(text), fontFamily = Inter, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, color = fg, maxLines = 1)
    }
}

/* ------------------------------------------------------------------ */
/* Product visuals                                                    */
/* ------------------------------------------------------------------ */

@Composable
fun ProductVisual(
    visual: Visual,
    size: Dp = 44.dp,
    name: String = "",
    ring: Boolean = true
) {
    val c = U
    when (visual.kind) {
        "emoji" -> Box(
            Modifier
                .size(size)
                .clip(RoundedCornerShape(size / 3))
                .background(if (ring) Color.White.copy(alpha = 0.6f) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            // A joined emoji (family, flag, skin tone) is several code points but one glyph, so its
            // font size is chosen from the visible length, not the string length.
            val fit = VisualSizing.emojiFraction(visual.value.length > 4)
            Text(visual.value, fontSize = (size.value * fit).sp, maxLines = 1)
        }

        // A custom text mark: initials, a number, a symbol. It is fitted to the tile instead of
        // being clipped, and it is real text, so it needs no image and no network.
        "text" -> Box(
            Modifier
                .size(size)
                .clip(RoundedCornerShape(size / 3))
                .background(if (ring) Color.White.copy(alpha = 0.6f) else Color.Transparent)
                .padding(size * 0.06f),
            contentAlignment = Alignment.Center
        ) {
            val fit = VisualSizing.textFraction(graphemeCount(visual.value))
            Text(
                visual.value,
                fontFamily = Inter,
                fontSize = (size.value * fit).sp,
                fontWeight = FontWeight.Bold,
                color = c.ink,
                maxLines = 1
            )
        }

        "image" -> {
            val file = visual.value
            if (file.isBlank()) {
                Box(
                    Modifier.size(size).clip(RoundedCornerShape(size / 3)).background(c.surface2),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.Image,
                        contentDescription = "Image",
                        tint = c.ink3,
                        modifier = Modifier.size(size * 0.42f)
                    )
                }
            } else {
                // A product photo is shown whole inside the tile. Fit letterboxes it instead of
                // cropping or stretching it, so a tall or wide picture keeps its real shape.
                Box(
                    Modifier
                        .size(size)
                        .clip(RoundedCornerShape(size / 3))
                        .background(if (ring) Color.White.copy(alpha = 0.6f) else Color.Transparent)
                ) {
                    StoredImageFitted(file, size, size, label = "Product photo")
                }
            }
        }

        else -> Box(
            Modifier
                .size(size)
                .clip(RoundedCornerShape(size / 3))
                .background(Color.Black.copy(alpha = if (c.dark) 0.18f else 0.05f)),
            contentAlignment = Alignment.Center
        ) {
            val initials = name.filter { it.isLetter() }.take(2).uppercase().ifEmpty { name.take(1).uppercase() }
            Text(initials, fontFamily = Inter, fontSize = (size.value * 0.30f).sp, fontWeight = FontWeight.SemiBold, color = c.ink)
        }
    }
}

@Composable
fun QtyStepper(
    value: String,
    onDec: () -> Unit,
    onInc: () -> Unit,
    small: Boolean = false
) {
    val c = U
    val size = if (small) 30.dp else 34.dp
    Row(
        Modifier.clip(RoundedCornerShape(10.dp)).background(c.surface2).padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(size).clip(RoundedCornerShape(8.dp)).background(c.surface).clickable(onClick = onDec),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Filled.Remove, "Decrease", tint = c.ink, modifier = Modifier.size(15.dp)) }
        Text(
            value,
            fontFamily = Inter,
            fontSize = if (small) 12.sp else 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = c.ink,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.widthIn(min = if (small) 42.dp else 50.dp).padding(horizontal = 3.dp)
        )
        Box(
            Modifier.size(size).clip(RoundedCornerShape(8.dp)).background(c.primary).clickable(onClick = onInc),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Filled.Add, "Increase", tint = c.onPrimary, modifier = Modifier.size(15.dp)) }
    }
}

/* ------------------------------------------------------------------ */
/* Billing product tile                                               */
/* ------------------------------------------------------------------ */

/**
 * Grid-only 1:1 art: the photo fills the whole square, an emoji or text mark is drawn large and
 * centred with no extra inset. List rows keep using [ProductVisual].
 */
@Composable
fun ProductVisualSquare(visual: Visual, name: String, modifier: Modifier = Modifier) {
    val c = U
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth, maxHeight)
        when (visual.kind) {
            "emoji" -> Text(
                visual.value,
                fontSize = (side.value * VisualSizing.GRID_EMOJI_FRACTION).sp,
                maxLines = 1
            )

            "text" -> Text(
                visual.value,
                fontFamily = Inter,
                fontSize = (side.value * VisualSizing.gridTextFraction(graphemeCount(visual.value))).sp,
                fontWeight = FontWeight.Bold,
                color = c.ink,
                maxLines = 1
            )

            "image" -> {
                val file = visual.value
                if (file.isBlank()) {
                    Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Image,
                            contentDescription = "Image",
                            tint = c.ink3,
                            modifier = Modifier.size(side * 0.42f)
                        )
                    }
                } else {
                    StoredImageCover(file, Modifier.fillMaxSize())
                }
            }

            else -> {
                val initials = name.filter { it.isLetter() }.take(2).uppercase().ifEmpty { name.take(1).uppercase() }
                Text(
                    initials,
                    fontFamily = Inter,
                    fontSize = (side.value * 0.42f).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.ink,
                    maxLines = 1
                )
            }
        }
    }
}

private fun stockLine(p: Product): String {
    if (!p.trackStock) return ""
    val qty = Qty.text(p.stockMilli.coerceAtLeast(0L))
    val unit = unitShort(p.unit, p.customUnit)
    val low = p.lowStockMilli
    return when {
        p.stockMilli <= 0L -> "Out of stock"
        low != null && p.stockMilli <= low -> "Low · $qty $unit"
        else -> "$qty $unit in stock"
    }
}

@Composable
fun ProductTile(
    product: Product,
    qtyMilli: Long,
    layout: String,
    onTap: () -> Unit,
    onPlus: () -> Unit,
    onMinus: () -> Unit,
    demo: Boolean = false
) {
    val c = U
    val bg = c.pastel(product.color)
    val ink = c.inkOn(product.color)
    val shown = if (qtyMilli > 0L) fmtQty(qtyMilli, product.unit, product.customUnit).replace("Ã— ", "") else "0"
    val unitText = if (product.unit == SellUnit.OPEN) "" else unitSuffix(product.unit, product.customUnit)
    val stock = stockLine(product)
    val lowStock = product.trackStock &&
        (product.stockMilli <= 0L || (product.lowStockMilli != null && product.stockMilli <= product.lowStockMilli!!))

    @Composable
    fun control() {
        Row(
            Modifier.clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(alpha = 0.09f)).padding(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.6f))
                    .alpha(if (qtyMilli > 0L) 1f else 0.4f)
                    .clickable(enabled = qtyMilli > 0L, onClick = onMinus),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Remove, "Reduce ${product.name}", tint = ink, modifier = Modifier.size(14.dp)) }
            Box(
                Modifier.widthIn(min = 32.dp).clickable(onClick = onTap).padding(horizontal = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(shown, fontFamily = Inter, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = ink, maxLines = 1)
            }
            Box(
                Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(c.primary).clickable(onClick = onPlus),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Add, "Add ${product.name}", tint = c.onPrimary, modifier = Modifier.size(14.dp)) }
        }
    }

    // Grid-only details block: reserved lines keep both columns aligned at any font scale and
    // let a long name or a large price with a currency wrap instead of being clipped.
    @Composable
    fun gridDetails(modifier: Modifier = Modifier) {
        Column(modifier) {
            Text(
                product.name,
                fontFamily = Inter,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 17.sp,
                color = ink,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                if (product.unit == SellUnit.OPEN) "Open price" else "${inr(product.pricePaise, currency = product.currency)}$unitText",
                fontFamily = Inter,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                color = ink.copy(alpha = 0.72f),
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Box(Modifier.fillMaxWidth().heightIn(min = 15.dp)) {
                if (stock.isNotEmpty()) {
                    Text(
                        stock,
                        fontFamily = Inter,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (lowStock) Color(0xFF8A3A12) else ink.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    // Grid-only quantity controls: 48 dp touch targets, bold counter, never shrunk to fit.
    @Composable
    fun gridControl(fillWidth: Boolean) {
        val touch = VisualSizing.GRID_CONTROL_TOUCH_DP.dp
        Row(
            Modifier.then(if (fillWidth) Modifier.fillMaxWidth() else Modifier),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(touch)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.62f))
                    .alpha(if (qtyMilli > 0L) 1f else 0.4f)
                    .clickable(enabled = qtyMilli > 0L, onClick = onMinus),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Remove, "Reduce ${product.name}", tint = ink, modifier = Modifier.size(22.dp)) }
            val counterModifier = if (fillWidth) {
                Modifier.weight(1f).clickable(onClick = onTap).padding(horizontal = 4.dp)
            } else {
                Modifier.widthIn(min = 42.dp).clickable(onClick = onTap).padding(horizontal = 4.dp)
            }
            Box(counterModifier, contentAlignment = Alignment.Center) {
                Text(
                    shown,
                    fontFamily = Inter,
                    fontSize = VisualSizing.GRID_COUNTER_FONT_SP.sp,
                    fontWeight = FontWeight.Bold,
                    color = ink,
                    maxLines = 1
                )
            }
            Box(
                Modifier
                    .size(touch)
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.primary)
                    .clickable(onClick = onPlus),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Add, "Add ${product.name}", tint = c.onPrimary, modifier = Modifier.size(22.dp)) }
        }
    }

    if (layout == "list") {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 86.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(bg)
                .then(if (qtyMilli > 0L) Modifier.border(1.5.dp, c.primary.copy(alpha = 0.5f), RoundedCornerShape(14.dp)) else Modifier)
                .clickable(onClick = onTap)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProductVisual(product.visual, VisualSizing.LIST_ART_DP.dp, product.name)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        product.name,
                        fontFamily = Inter,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (demo) {
                        Spacer(Modifier.width(6.dp))
                        TagChip("Demo", "amber")
                    }
                }
                Spacer(Modifier.height(1.dp))
                Text(
                    if (product.unit == SellUnit.OPEN) "Open price" else "${inr(product.pricePaise, currency = product.currency)}$unitText",
                    fontFamily = Inter,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = ink.copy(alpha = 0.72f),
                    maxLines = 1
                )
                if (stock.isNotEmpty()) {
                    Text(
                        stock,
                        fontFamily = Inter,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (lowStock) Color(0xFF8A3A12) else ink.copy(alpha = 0.6f),
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            control()
        }
    } else {
        // Section 13 grid card: a strict 1:1 art square on top, then a separate details section.
        // No fixed card height shrinks the art or the 48 dp buttons; the card grows instead.
        val shape = RoundedCornerShape(18.dp)
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(bg)
                .then(if (qtyMilli > 0L) Modifier.border(1.5.dp, c.primary.copy(alpha = 0.5f), shape) else Modifier)
                .clickable(onClick = onTap)
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(VisualSizing.GRID_ART_RATIO)
            ) {
                ProductVisualSquare(product.visual, product.name, Modifier.fillMaxSize())
                if (demo) {
                    Box(Modifier.align(Alignment.TopEnd).padding(8.dp)) { TagChip("Demo", "amber") }
                } else if (product.specialPricing && product.rules.isNotEmpty()) {
                    Box(Modifier.align(Alignment.TopEnd).padding(8.dp)) { TagChip("Offer", "green") }
                }
            }
            BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)) {
                val inline = maxWidth >= VisualSizing.GRID_INLINE_CONTROLS_MIN_DP.dp
                if (inline) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        gridDetails(Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        gridControl(fillWidth = false)
                    }
                } else {
                    Column(Modifier.fillMaxWidth()) {
                        gridDetails(Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        gridControl(fillWidth = true)
                    }
                }
            }
        }
    }
}

@Composable
fun ProductPill(
    product: Product,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    val c = U
    val ink = c.inkOn(product.color)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(c.pastel(product.color))
            .then(if (selected) Modifier.border(1.5.dp, c.primary, RoundedCornerShape(14.dp)) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProductVisual(product.visual, VisualSizing.PILL_ART_DP.dp, product.name)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                product.name,
                fontFamily = Inter,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${inr(product.pricePaise, currency = product.currency)}${unitSuffix(product.unit, product.customUnit)}",
                fontFamily = Inter,
                fontSize = 12.sp,
                color = ink.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
fun LayoutSwitch(value: String, onChange: (String) -> Unit) {
    val c = U
    Row(
        Modifier
            .height(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(c.surface)
            .border(1.dp, c.line, RoundedCornerShape(12.dp))
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf("list" to Icons.Outlined.List, "grid" to Icons.Outlined.GridView).forEach { (key, icon) ->
            val on = value == key
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (on) c.primarySoft else Color.Transparent)
                    .clickable { onChange(key) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = if (key == "list") "List layout" else "Grid layout",
                    tint = if (on) c.onPrimarySoft else c.ink3,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/* Status, empty state, progress                                      */
/* ------------------------------------------------------------------ */

private fun statusTone(tone: String): Triple<Color, Color, Color> = when (tone) {
    "green" -> Triple(Color(0xFF2E7D4F), Color(0xFF17663A), Color(0xFFEAF6EE))
    "amber" -> Triple(Color(0xFFB7791F), Color(0xFF7F5300), Color(0xFFFFF6DC))
    "blue" -> Triple(Color(0xFF2F6FB0), Color(0xFF1F5085), Color(0xFFEAF3FF))
    "purple" -> Triple(Color(0xFF7E57C2), Color(0xFF573A94), Color(0xFFF3EDFF))
    "red" -> Triple(Color(0xFFC0392B), Color(0xFF91281C), Color(0xFFFDECEA))
    else -> Triple(Color(0xFF8A9187), Color(0xFF545C53), Color(0xFFF1F3EF))
}

@Composable
fun StatusStamp(status: BillStatus, small: Boolean = false) {
    val (border, fg, bg) = statusTone(status.tone)
    Row(
        Modifier
            .rotate(-1.5f)
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(6.dp))
            .padding(horizontal = if (small) 6.dp else 9.dp, vertical = if (small) 2.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(5.dp).clip(CircleShape).background(fg))
        Spacer(Modifier.width(5.dp))
        Text(
            status.label,
            fontFamily = Inter,
            fontSize = if (small) 8.5.sp else 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.6.sp,
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    body: String? = null,
    tone: Int = 0,
    compact: Boolean = false,
    action: (@Composable () -> Unit)? = null
) {
    val c = U
    val tones = listOf("mint", "peach", "lavender", "blue", "coral", "yellow")
    val pastel = c.pastel(tones[tone % tones.size])
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = if (compact) 22.dp else 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(if (compact) 68.dp else 80.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(pastel.copy(alpha = if (c.dark) 0.5f else 0.75f)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(if (compact) 40.dp else 46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.surface),
                contentAlignment = Alignment.Center
            ) { Icon(icon, contentDescription = null, tint = c.primary, modifier = Modifier.size(22.dp)) }
        }
        Spacer(Modifier.height(13.dp))
        Text(
            tr(title),
            fontFamily = Inter,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = c.ink,
            textAlign = TextAlign.Center
        )
        if (body != null) {
            Spacer(Modifier.height(5.dp))
            Text(
                tr(body),
                fontFamily = Inter,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                color = c.ink2,
                textAlign = TextAlign.Center
            )
        }
        if (action != null) {
            Spacer(Modifier.height(16.dp))
            action()
        }
    }
}

@Composable
fun ProgressBar(value: Int) {
    val c = U
    val width by animateFloatAsState((value.coerceIn(0, 100)) / 100f, tween(220), label = "progress")
    Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(c.surface3)) {
        Box(
            Modifier
                .fillMaxWidth(width)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(c.primary)
        )
    }
}

/* ------------------------------------------------------------------ */
/* Bottom navigation                                                  */
/* ------------------------------------------------------------------ */

data class NavItem(val id: String, val label: String, val icon: ImageVector)

val NAV_ITEMS = listOf(
    NavItem("billing", "Billing", Icons.Filled.ReceiptLong),
    NavItem("items", "Items", Icons.Filled.Inventory2),
    NavItem("history", "History", Icons.Filled.History),
    NavItem("sales", "Statistics", Icons.Outlined.BarChart)
)

private val NAV_LABELS = mapOf(
    "billing" to listOf("Billing", "à´¬à´¿à´²àµà´²à´¿à´‚à´—àµ", "à¤¬à¤¿à¤²à¤¿à¤‚à¤—", "à®ªà®¿à®²à¯à®²à®¿à®™à¯", "à°¬à°¿à°²à±à°²à°¿à°‚à°—à±", "Ø§Ù„ÙÙˆØªØ±Ø©", "FacturaciÃ³n", "Facturation"),
    "items" to listOf("Items", "à´‰àµ½à´ªàµà´ªà´¨àµà´¨à´™àµà´™àµ¾", "à¤‰à¤¤à¥à¤ªà¤¾à¤¦", "à®ªà¯Šà®°à¯à®Ÿà¯à®•à®³à¯", "à°µà°¸à±à°¤à±à°µà±à°²à±", "Ø§Ù„Ù…Ù†ØªØ¬Ø§Øª", "Productos", "Produits"),
    "history" to listOf("History", "à´¬à´¿àµ½ à´šà´°à´¿à´¤àµà´°à´‚", "à¤¬à¤¿à¤² à¤‡à¤¤à¤¿à¤¹à¤¾à¤¸", "à®ªà®¿à®²à¯ à®µà®°à®²à®¾à®±à¯", "à°¬à°¿à°²à±à°²à± à°šà°°à°¿à°¤à±à°°", "Ø³Ø¬Ù„ Ø§Ù„ÙÙˆØ§ØªÙŠØ±", "Historial", "Historique"),
    "sales" to listOf("Statistics", "à´¸àµà´¥à´¿à´¤à´¿à´µà´¿à´µà´°à´•àµà´•à´£à´•àµà´•àµà´•àµ¾", "à¤†à¤à¤•à¤¡à¤¼à¥‡", "à®ªà¯à®³à¯à®³à®¿à®µà®¿à®µà®°à®™à¯à®•à®³à¯", "à°—à°£à°¾à°‚à°•à°¾à°²à±", "Ø§Ù„Ø¥Ø­ØµØ§Ø¡Ø§Øª", "EstadÃ­sticas", "Statistiques")
)

private val LANG_INDEX = mapOf("en" to 0, "ml" to 1, "hi" to 2, "ta" to 3, "te" to 4, "ar" to 5, "es" to 6, "fr" to 7)

fun navLabel(id: String, base: String, language: String): String {
    val index = LANG_INDEX[language] ?: 0
    return NAV_LABELS[id]?.getOrNull(index) ?: base
}

@Composable
private fun navRes(id: String): String = when (id) {
    "billing" -> stringResource(com.snsr.urbill.R.string.t_billing)
    "items" -> stringResource(com.snsr.urbill.R.string.t_items)
    "history" -> stringResource(com.snsr.urbill.R.string.t_history)
    else -> stringResource(com.snsr.urbill.R.string.t_statistics)
}

/**
 * The bottom bar sits in its own layout row, below the scrolling content.
 * Products never scroll behind it.
 */
@Composable
fun BottomNav(
    active: String,
    onChange: (String) -> Unit,
    barcode: Boolean,
    language: String,
    onScan: () -> Unit,
    onAdd: () -> Unit
) {
    val c = U
    Box(
        Modifier
            .fillMaxWidth()
            .background(c.bg)
            .padding(start = 14.dp, end = 14.dp, top = if (barcode) 26.dp else 8.dp, bottom = 8.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(60.dp)
                .shadow(8.dp, RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp))
                .background(c.surface)
                .border(1.dp, c.line.copy(alpha = 0.8f), RoundedCornerShape(18.dp))
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            @Composable
            fun navItem(id: String, label: String, icon: ImageVector) {
                val on = active == id
                val tint by animateColorAsState(if (on) c.primary else c.ink3, tween(160), label = "navTint")
                val pill by animateColorAsState(if (on) c.primarySoft else Color.Transparent, tween(160), label = "navPill")
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .tutorialAnchor("nav.$id")
                        .clickable { onChange(id) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        Modifier
                            .height(26.dp)
                            .widthIn(min = 40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(pill),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(19.dp))
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        navRes(id),
                        fontFamily = Inter,
                        fontSize = 10.5.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!barcode) {
                NAV_ITEMS.forEach { navItem(it.id, it.label, it.icon) }
            } else {
                NAV_ITEMS.take(2).forEach { navItem(it.id, it.label, it.icon) }
                Spacer(Modifier.width(62.dp))
                NAV_ITEMS.drop(2).forEach { navItem(it.id, it.label, it.icon) }
            }
        }
        if (barcode) {
            ScanButton(
                mode = if (active == "items") "add" else "scan",
                onClick = if (active == "items") onAdd else onScan,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = -8.dp)
            )
        }
    }
}

@Composable
fun ScanButton(mode: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = U
    Box(
        modifier
            .size(56.dp)
            .shadow(6.dp, CircleShape)
            .clip(CircleShape)
            .background(c.primary)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            if (mode == "add") Icons.Filled.Add else Icons.Filled.QrCodeScanner,
            contentDescription = if (mode == "add") "Add item" else "Scan barcode",
            tint = c.onPrimary,
            modifier = Modifier.size(24.dp)
        )
    }
}

/* ------------------------------------------------------------------ */
/* Animation wrappers                                                 */
/* ------------------------------------------------------------------ */

/**
 * The one temporary message bar.
 *
 * An Undo needs enough time to be read and tapped, so a message with an action stays for five
 * seconds; a plain confirmation leaves after 2.4 seconds. The bar is compact, uses the theme ink
 * and background colours, and the caller places it above the cart bar, never over it.
 */
@Composable
fun SnackbarBar(message: String, action: String?, onAction: () -> Unit, onDismiss: () -> Unit) {
    val c = U
    LaunchedEffect(message, action) {
        kotlinx.coroutines.delay(if (action != null) 5000 else 2400)
        onDismiss()
    }
    Row(
        Modifier
            .fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(c.ink)
            .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            tr(message),
            fontFamily = Inter,
            fontSize = 13.sp,
            color = c.bg,
            modifier = Modifier.weight(1f),
            maxLines = 3
        )
        if (action != null) {
            Text(
                action,
                fontFamily = Inter,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.primarySoft,
                modifier = Modifier
                    .clickable(onClick = onAction)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
fun FadeBox(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(160)) + slideInVertically(tween(180)) { it / 3 },
        exit = fadeOut(tween(120))
    ) { Box { content() } }
}

@Composable
fun LinkText(text: String, onClick: () -> Unit) {
    Text(
        text,
        fontFamily = Inter,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        color = U.primary,
        textDecoration = TextDecoration.Underline,
        modifier = Modifier.clickable(onClick = onClick).padding(vertical = 6.dp)
    )
}
