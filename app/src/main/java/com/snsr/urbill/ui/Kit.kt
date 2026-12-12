package com.snsr.urbill.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.List
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.snsr.urbill.model.*
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/* ------------------------------------------------------------------ */
/* Tokens                                                             */
/* ------------------------------------------------------------------ */

val U: UrbColors
    @Composable get() = LocalUrb.current

val SCANNER_LIFT = 22.dp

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
    val height = when (size) { BtnSize.LG -> 56.dp; BtnSize.MD -> 48.dp; BtnSize.SM -> 36.dp }
    val pad = when (size) { BtnSize.LG -> 22.dp; BtnSize.MD -> 18.dp; BtnSize.SM -> 13.dp }
    val iconSize = if (size == BtnSize.SM) 16.dp else 18.dp
    Row(
        modifier = modifier
            .then(if (full) Modifier.fillMaxWidth() else Modifier)
            .height(height)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(CircleShape)
            .background(bg)
            .then(if (variant == BtnVariant.OUTLINE) Modifier.border(1.dp, c.line, CircleShape) else Modifier)
            .then(
                if (variant == BtnVariant.SURFACE) Modifier.shadow(2.dp, CircleShape) else Modifier
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = pad),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(iconSize))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text,
            color = fg,
            fontSize = when (size) { BtnSize.LG -> 15.sp; BtnSize.MD -> 14.sp; BtnSize.SM -> 13.sp },
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            Icon(trailing, contentDescription = null, tint = fg, modifier = Modifier.size(iconSize))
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
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(size * 0.48f))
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
            .padding(horizontal = 12.dp)
            .fillMaxWidth()
            .height(56.dp)
            .shadow(6.dp, CircleShape)
            .clip(CircleShape)
            .background(c.surface)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconBtn(Icons.AutoMirrored.Filled.ArrowBack, "Back", onBack, size = 44.dp)
        } else if (lead != null) {
            Box(Modifier.padding(start = 3.dp)) { lead() }
        }
        Column(
            Modifier
                .weight(1f)
                .padding(start = if (onBack == null && lead == null) 14.dp else 10.dp, end = 6.dp)
        ) {
            Text(
                title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (sub != null) {
                Text(
                    sub,
                    fontSize = 12.sp,
                    color = c.ink3,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (actions != null) Row(verticalAlignment = Alignment.CenterVertically) { actions() }
    }
}

@Composable
fun StoreAvatar(emoji: String?, size: Dp = 40.dp) {
    val c = U
    if (emoji != null) {
        Box(
            Modifier.size(size).clip(CircleShape).background(c.primarySoft),
            contentAlignment = Alignment.Center
        ) { Text(emoji, fontSize = (size.value * 0.5).sp) }
    } else {
        Box(
            Modifier.size(size).clip(CircleShape).background(c.primary),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Storefront, contentDescription = null, tint = c.onPrimary, modifier = Modifier.size(size * 0.55f))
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
    bottomPad: Dp = 24.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = U
    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
    ) {
        Spacer(Modifier.height(6.dp))
        TopBar(title = title, sub = sub, onBack = onBack, actions = actions)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = bottomPad),
            content = content
        )
        if (footer != null) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(c.bg)
                    .border(0.dp, Color.Transparent)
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
    lead: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = U
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = state,
        containerColor = c.bg,
        scrimColor = Color.Black.copy(alpha = 0.45f),
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            Modifier
                .fillMaxHeight(if (tall) 0.92f else 0.86f)
                .navigationBarsPadding()
        ) {
            Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(width = 36.dp, height = 4.dp).clip(CircleShape).background(c.ink3.copy(alpha = 0.5f)))
            }
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (lead != null) {
                    Box(Modifier.padding(end = 12.dp)) { lead() }
                }
                Column(Modifier.weight(1f)) {
                    if (title != null) {
                        Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (sub != null) {
                        Text(sub, fontSize = 13.sp, color = c.ink3, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                IconBtn(Icons.Filled.Close, "Close", onClose, tone = "soft", size = 36.dp)
            }
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) { content() }
            if (footer != null) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(c.bg)
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) { footer() }
            } else {
                Spacer(Modifier.height(16.dp))
            }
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
                .shadow(24.dp, RoundedCornerShape(28.dp))
                .clip(RoundedCornerShape(28.dp))
                .background(c.surface)
                .padding(24.dp)
        ) {
            if (icon != null) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) { Icon(icon, contentDescription = null, tint = iconFg, modifier = Modifier.size(24.dp)) }
                Spacer(Modifier.height(14.dp))
            }
            Text(
                title,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.ink,
                textAlign = if (icon != null) TextAlign.Center else TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
            if (body != null) {
                Spacer(Modifier.height(8.dp))
                Text(body, fontSize = 14.sp, lineHeight = 20.sp, color = c.ink2)
            }
            if (content != null) {
                Spacer(Modifier.height(8.dp))
                content()
            }
            Spacer(Modifier.height(22.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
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
    maxChars: Int? = null
) {
    val c = U
    Column(modifier.fillMaxWidth()) {
        if (label != null) {
            Row(Modifier.padding(start = 4.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.ink2)
                if (optional) {
                    Spacer(Modifier.width(6.dp))
                    Text("Optional", fontSize = 11.sp, color = c.ink3)
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = if (big) 64.dp else if (multiline) 76.dp else 52.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(c.surface)
                .border(
                    width = if (error != null) 1.dp else 1.dp,
                    color = if (error != null) c.danger else c.line,
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 14.dp, vertical = if (multiline) 12.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, tint = c.ink3, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            if (prefix != null) {
                Text(prefix, fontSize = if (big) 22.sp else 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink2)
                Spacer(Modifier.width(6.dp))
            }
            BasicTextField(
                value = value,
                onValueChange = { v -> onChange(if (maxChars != null) v.take(maxChars) else v) },
                modifier = Modifier.weight(1f),
                textStyle = TextStyle(
                    color = c.ink,
                    fontSize = if (big) 24.sp else 15.sp,
                    fontWeight = if (big) FontWeight.SemiBold else FontWeight.Normal
                ),
                singleLine = !multiline,
                maxLines = if (multiline) 3 else 1,
                cursorBrush = SolidColor(c.primary),
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(placeholder, fontSize = if (big) 24.sp else 15.sp, color = c.ink3, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        inner()
                    }
                }
            )
            if (suffix != null) {
                Spacer(Modifier.width(6.dp))
                Text(suffix, fontSize = 14.sp, color = c.ink3, fontWeight = FontWeight.Medium)
            }
        }
        if (error != null || hint != null) {
            Text(
                error ?: hint!!,
                fontSize = 12.sp,
                color = if (error != null) c.danger else c.ink3,
                modifier = Modifier.padding(start = 4.dp, top = 5.dp),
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
            .height(48.dp)
            .shadow(1.dp, CircleShape)
            .clip(CircleShape)
            .background(c.surface)
            .padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Search, contentDescription = null, tint = c.ink3, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(9.dp))
        BasicTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            textStyle = TextStyle(color = c.ink, fontSize = 15.sp),
            cursorBrush = SolidColor(c.primary),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(placeholder, color = c.ink3, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    inner()
                }
            }
        )
        if (value.isNotEmpty()) {
            IconBtn(Icons.Filled.Close, "Clear", { onChange("") }, size = 30.dp, tone = "plain")
        }
    }
}

@Composable
fun UrbSwitch(on: Boolean, onChange: (Boolean) -> Unit, label: String? = null) {
    val c = U
    Box(
        Modifier
            .size(width = 46.dp, height = 28.dp)
            .clip(CircleShape)
            .background(if (on) c.primary else c.surface3)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onChange(!on) },
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            Modifier
                .padding(horizontal = 3.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(if (on) c.onPrimary else c.ink3),
            contentAlignment = Alignment.Center
        ) {
            if (on) Icon(Icons.Filled.Check, contentDescription = label, tint = c.primary, modifier = Modifier.size(14.dp))
        }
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
                .size(22.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(if (on) c.primary else Color.Transparent)
                .border(2.dp, if (on) c.primary else c.ink3, RoundedCornerShape(7.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (on) Icon(Icons.Filled.Check, contentDescription = null, tint = c.onPrimary, modifier = Modifier.size(14.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(label, fontSize = 14.sp, color = c.ink)
    }
}

@Composable
fun RadioRow(on: Boolean, onClick: () -> Unit, label: String, sub: String? = null) {
    val c = U
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(22.dp).clip(CircleShape).border(2.dp, if (on) c.primary else c.ink3, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (on) Box(Modifier.size(11.dp).clip(CircleShape).background(c.primary))
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = c.ink)
            if (sub != null) Text(sub, fontSize = 12.sp, color = c.ink3)
        }
    }
}

@Composable
fun ChoiceChip(text: String, active: Boolean = false, onClick: () -> Unit) {
    val c = U
    Row(
        Modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(if (active) c.primary else c.surface2)
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) c.onPrimary else c.ink,
            maxLines = 1
        )
    }
}

@Composable
fun FilterChip(text: String, active: Boolean, onClick: () -> Unit) {
    ChoiceChip(text, active, onClick)
}

/* ------------------------------------------------------------------ */
/* Cards and rows                                                     */
/* ------------------------------------------------------------------ */

@Composable
fun CardBox(
    modifier: Modifier = Modifier,
    pad: Dp = 16.dp,
    bg: Color? = null,
    radius: Dp = 24.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = U
    Column(
        modifier
            .fillMaxWidth()
            .shadow(1.5.dp, RoundedCornerShape(radius))
            .clip(RoundedCornerShape(radius))
            .background(bg ?: c.surface)
            .padding(pad),
        content = content
    )
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.7.sp,
        color = U.ink3,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 8.dp)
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
    showDivider: Boolean = false
) {
    val c = U
    Column(Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(if (danger) c.dangerSoft else (iconBg ?: c.surface2)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = if (danger) c.danger else c.ink, modifier = Modifier.size(19.dp))
                }
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (danger) c.danger else c.ink
                )
                if (sub != null) Text(sub, fontSize = 12.5.sp, color = c.ink3, lineHeight = 17.sp)
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            } else if (onClick != null) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = c.ink3,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(c.line.copy(alpha = 0.7f))
        }
    }
}

@Composable
fun HorizontalDivider(color: Color = U.line) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(color))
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
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .padding(horizontal = 14.dp, vertical = 11.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.padding(top = 1.dp).size(18.dp))
            Spacer(Modifier.width(9.dp))
        }
        Text(text, fontSize = 13.sp, lineHeight = 18.sp, color = fg, modifier = Modifier.weight(1f))
    }
}

@Composable
fun TagChip(text: String, tone: String = "neutral") {
    val c = U
    val (bg, fg) = when (tone) {
        "green" -> c.primarySoft to c.onPrimarySoft
        "amber" -> c.warnSoft to c.warn
        "red" -> c.dangerSoft to c.danger
        "blue" -> c.infoSoft to c.info
        else -> c.surface2 to c.ink2
    }
    Box(
        Modifier.clip(CircleShape).background(bg).padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(text, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = fg, maxLines = 1)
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
                .clip(CircleShape)
                .background(if (ring) Color.White.copy(alpha = 0.55f) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) { Text(visual.value, fontSize = (size.value * 0.56f).sp) }

        "image" -> Box(
            Modifier.size(size).clip(CircleShape).background(c.surface2),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.Image,
                contentDescription = "Image",
                tint = c.ink3,
                modifier = Modifier.size(size * 0.45f)
            )
        }

        else -> Box(
            Modifier
                .size(size)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = if (c.dark) 0.18f else 0.06f)),
            contentAlignment = Alignment.Center
        ) {
            val initials = name.filter { it.isLetter() }.take(2).uppercase().ifEmpty { name.take(1).uppercase() }
            Text(initials, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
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
    val size = if (small) 32.dp else 38.dp
    Row(
        Modifier.clip(CircleShape).background(c.surface2).padding(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(size).clip(CircleShape).background(c.surface).clickable(onClick = onDec),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Filled.Remove, "Decrease", tint = c.ink, modifier = Modifier.size(16.dp)) }
        Text(
            value,
            fontSize = if (small) 12.sp else 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = c.ink,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.widthIn(min = if (small) 44.dp else 52.dp).padding(horizontal = 4.dp)
        )
        Box(
            Modifier.size(size).clip(CircleShape).background(c.primary).clickable(onClick = onInc),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Filled.Add, "Increase", tint = c.onPrimary, modifier = Modifier.size(16.dp)) }
    }
}

/* ------------------------------------------------------------------ */
/* Billing product tile                                               */
/* ------------------------------------------------------------------ */

@Composable
fun ProductTile(
    product: Product,
    qty: Double,
    layout: String,
    onTap: () -> Unit,
    onPlus: () -> Unit,
    onMinus: () -> Unit,
    demo: Boolean = false
) {
    val c = U
    val bg = c.pastel(product.color)
    val ink = c.inkOn(product.color)
    val shown = if (qty > 0) fmtQty(qty, product.unit, product.customUnit).replace("× ", "") else "0"
    val unitText = if (product.unit == SellUnit.OPEN) "" else unitSuffix(product.unit, product.customUnit)

    @Composable
    fun control() {
        Row(
            Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.1f)).padding(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.55f))
                    .alpha(if (qty > 0) 1f else 0.35f)
                    .clickable(enabled = qty > 0, onClick = onMinus),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Remove, "Reduce ${product.name}", tint = ink, modifier = Modifier.size(15.dp)) }
            Box(
                Modifier.widthIn(min = 34.dp).clickable(onClick = onTap).padding(horizontal = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(shown, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ink, maxLines = 1)
            }
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(c.primary).clickable(onClick = onPlus),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Add, "Add ${product.name}", tint = c.onPrimary, modifier = Modifier.size(15.dp)) }
        }
    }

    if (layout == "list") {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .shadow(1.5.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(bg)
                .then(if (qty > 0) Modifier.border(2.dp, c.primary.copy(alpha = 0.55f), RoundedCornerShape(24.dp)) else Modifier)
                .clickable(onClick = onTap)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProductVisual(product.visual, 48.dp, product.name)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(product.name, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = ink, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 17.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (product.unit == SellUnit.OPEN) "Open price" else "${inr(product.price)}$unitText",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = ink.copy(alpha = 0.75f)
                    )
                    if (demo) {
                        Spacer(Modifier.width(6.dp))
                        TagChip("Demo", "amber")
                    }
                }
            }
            Spacer(Modifier.width(6.dp))
            control()
        }
    } else {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 164.dp)
                .shadow(1.5.dp, RoundedCornerShape(26.dp))
                .clip(RoundedCornerShape(26.dp))
                .background(bg)
                .then(if (qty > 0) Modifier.border(2.dp, c.primary.copy(alpha = 0.55f), RoundedCornerShape(26.dp)) else Modifier)
                .clickable(onClick = onTap)
                .padding(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                ProductVisual(product.visual, 48.dp, product.name)
                if (demo) TagChip("Demo", "amber")
            }
            Spacer(Modifier.height(6.dp))
            Text(product.name, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = ink, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 17.sp)
            Text(
                if (product.unit == SellUnit.OPEN) "Open price" else "${inr(product.price)}$unitText",
                fontSize = 12.5.sp,
                color = ink.copy(alpha = 0.75f)
            )
            Spacer(Modifier.weight(1f))
            Box(Modifier.padding(top = 6.dp)) { control() }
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
            .shadow(1.5.dp, RoundedCornerShape(30.dp))
            .clip(RoundedCornerShape(30.dp))
            .background(c.pastel(product.color))
            .then(if (selected) Modifier.border(2.dp, c.primary, RoundedCornerShape(30.dp)) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProductVisual(product.visual, 40.dp, product.name)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(product.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${inr(product.price)}${unitSuffix(product.unit, product.customUnit)}",
                fontSize = 12.sp,
                color = ink.copy(alpha = 0.75f)
            )
        }
    }
}

@Composable
fun LayoutSwitch(value: String, onChange: (String) -> Unit) {
    val c = U
    Row(
        Modifier
            .height(40.dp)
            .shadow(1.dp, CircleShape)
            .clip(CircleShape)
            .background(c.surface)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf("list" to Icons.Outlined.List, "grid" to Icons.Outlined.GridView).forEach { (key, icon) ->
            Row(
                Modifier
                    .height(32.dp)
                    .clip(CircleShape)
                    .background(if (value == key) c.primarySoft else Color.Transparent)
                    .clickable { onChange(key) }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (value == key) c.onPrimarySoft else c.ink3,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    if (key == "list") "List" else "Grid",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (value == key) c.onPrimarySoft else c.ink3
                )
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/* Status, empty state, progress                                      */
/* ------------------------------------------------------------------ */

private fun statusTone(tone: String): Triple<Color, Color, Color> = when (tone) {
    "green" -> Triple(Color(0xFF2E7D4F), Color(0xFF1B6B3C), Color(0xFFEAF6EE))
    "amber" -> Triple(Color(0xFFB7791F), Color(0xFF8A5A00), Color(0xFFFFF6DC))
    "blue" -> Triple(Color(0xFF2F6FB0), Color(0xFF22548A), Color(0xFFEAF3FF))
    "purple" -> Triple(Color(0xFF7E57C2), Color(0xFF5E3A9E), Color(0xFFF3EDFF))
    "red" -> Triple(Color(0xFFC0392B), Color(0xFF9B2C1F), Color(0xFFFDECEA))
    else -> Triple(Color(0xFF8A9187), Color(0xFF5C635A), Color(0xFFF1F3EF))
}

@Composable
fun StatusStamp(status: BillStatus, small: Boolean = false) {
    val (border, fg, bg) = statusTone(status.tone)
    Row(
        Modifier
            .rotate(-2f)
            .clip(RoundedCornerShape(7.dp))
            .background(bg)
            .border(1.5.dp, border, RoundedCornerShape(7.dp))
            .padding(horizontal = if (small) 7.dp else 10.dp, vertical = if (small) 2.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(fg))
        Spacer(Modifier.width(6.dp))
        Text(
            status.label,
            fontSize = if (small) 9.5.sp else 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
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
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = if (compact) 24.dp else 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(if (compact) 92.dp else 116.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.matchParentSize().clip(CircleShape).background(pastel.copy(alpha = 0.85f)))
            Box(
                Modifier.size(if (compact) 44.dp else 54.dp).clip(RoundedCornerShape(22.dp)).background(c.surface).shadow(3.dp, RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center
            ) { Icon(icon, contentDescription = null, tint = c.primary, modifier = Modifier.size(24.dp)) }
        }
        Spacer(Modifier.height(14.dp))
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = c.ink, textAlign = TextAlign.Center)
        if (body != null) {
            Spacer(Modifier.height(6.dp))
            Text(body, fontSize = 14.sp, lineHeight = 20.sp, color = c.ink2, textAlign = TextAlign.Center)
        }
        if (action != null) {
            Spacer(Modifier.height(18.dp))
            action()
        }
    }
}

@Composable
fun ProgressBar(value: Int) {
    val c = U
    Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(c.surface3)) {
        Box(
            Modifier
                .fillMaxWidth((value.coerceIn(0, 100)) / 100f)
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

fun navLabel(id: String, base: String, language: String): String {
    if (language == "en") return base
    return if (language == "ml") {
        mapOf("billing" to "ബിൽ", "items" to "സാധനങ്ങൾ", "history" to "ചരിത്രം", "sales" to "സ്ഥിതി")[id] ?: base
    } else {
        mapOf("billing" to "बिल", "items" to "सामान", "history" to "इतिहास", "sales" to "आंकड़े")[id] ?: base
    }
}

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
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(10.dp, CircleShape)
                .clip(CircleShape)
                .background(c.surface)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            @Composable
            fun item(id: String, label: String, icon: ImageVector, weight: Float) {
                val on = active == id
                Column(
                    Modifier
                        .weight(weight)
                        .fillMaxHeight()
                        .clickable { onChange(id) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        Modifier
                            .height(30.dp)
                            .widthIn(min = 44.dp)
                            .clip(CircleShape)
                            .background(if (on) c.primarySoft else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) { Icon(icon, contentDescription = label, tint = if (on) c.onPrimarySoft else c.ink2, modifier = Modifier.size(20.dp)) }
                    Text(
                        navLabel(id, label, language),
                        fontSize = 10.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (on) c.ink else c.ink2,
                        maxLines = 1
                    )
                }
            }
            if (!barcode) {
                NAV_ITEMS.forEach { item(it.id, it.label, it.icon, 1f) }
            } else {
                NAV_ITEMS.take(2).forEach { item(it.id, it.label, it.icon, 1f) }
                Spacer(Modifier.width(76.dp))
                NAV_ITEMS.drop(2).forEach { item(it.id, it.label, it.icon, 1f) }
            }
        }
        if (barcode) {
            ScanButton(
                mode = if (active == "items") "add" else "scan",
                onClick = if (active == "items") onAdd else onScan,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-SCANNER_LIFT).let { it })
            )
        }
    }
}

@Composable
fun ScanButton(mode: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = U
    Box(
        modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(c.bg)
            .padding(5.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(c.primary)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (mode == "add") Icons.Filled.Add else Icons.Filled.QrCodeScanner,
                contentDescription = if (mode == "add") "Add item" else "Scan barcode",
                tint = c.onPrimary,
                modifier = Modifier.size(27.dp)
            )
        }
    }
}

/* ------------------------------------------------------------------ */
/* Swipe to reveal                                                    */
/* ------------------------------------------------------------------ */

data class SwipeAction(
    val label: String,
    val icon: ImageVector,
    val tone: String = "primary",
    val onClick: () -> Unit
)

@Composable
fun SwipeRow(actions: List<SwipeAction>, content: @Composable () -> Unit) {
    val c = U
    val density = LocalDensity.current
    val widthPx = with(density) { (actions.size * 82).dp.toPx() }
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))) {
        Row(
            Modifier.matchParentSize(),
            horizontalArrangement = Arrangement.End
        ) {
            actions.forEach { action ->
                val bg = when (action.tone) {
                    "danger" -> Color(0xFFB3261E)
                    "warn" -> Color(0xFFB7791F)
                    else -> c.primary
                }
                Column(
                    Modifier
                        .width(82.dp)
                        .fillMaxHeight()
                        .background(bg)
                        .clickable {
                            scope.launch { offset.animateTo(0f) }
                            action.onClick()
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(action.icon, contentDescription = action.label, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(action.label, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }
        }
        Box(
            Modifier
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .pointerInput(actions) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val target = if (offset.value < -widthPx * 0.45f) -widthPx else 0f
                            scope.launch { offset.animateTo(target) }
                        },
                        onHorizontalDrag = { change, drag ->
                            change.consume()
                            scope.launch {
                                val next = (offset.value + drag).coerceIn(-widthPx, 0f)
                                offset.snapTo(next)
                            }
                        }
                    )
                }
        ) { content() }
    }
}

/* ------------------------------------------------------------------ */
/* Animation wrappers                                                 */
/* ------------------------------------------------------------------ */

@Composable
fun SnackbarBar(message: String, action: String?, onAction: () -> Unit, onDismiss: () -> Unit) {
    val c = U
    LaunchedEffect(message) {
        kotlinx.coroutines.delay(2800)
        onDismiss()
    }
    Row(
        Modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(c.ink)
            .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(message, fontSize = 14.sp, color = c.bg, modifier = Modifier.weight(1f), maxLines = 3)
        if (action != null) {
            Text(
                action,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = c.primarySoft,
                modifier = Modifier.clickable(onClick = onAction).padding(horizontal = 12.dp, vertical = 8.dp)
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
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = U.primary,
        textDecoration = TextDecoration.Underline,
        modifier = Modifier.clickable(onClick = onClick).padding(vertical = 6.dp)
    )
}
