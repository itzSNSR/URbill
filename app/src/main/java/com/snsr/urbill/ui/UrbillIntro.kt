package com.snsr.urbill.ui

import android.graphics.Canvas as NativeCanvas
import android.graphics.Color as NativeColor
import android.graphics.Paint
import android.graphics.Path
import androidx.core.graphics.PathParser
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.min
import kotlin.math.roundToInt

/** Exact vector artwork and frame timing from the approved URbill HTML. */
@Composable
fun UrbillIntroFrame(progress: Float, modifier: Modifier = Modifier) {
    val layers = remember { introLayers() }
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    Canvas(modifier = modifier.background(Color(0xFFFAFCF9))) {
        val f = progress.coerceIn(0f, 1f) * 180f
        val unit = min(size.width / 360f, size.height / 284f)
        val canvas = drawContext.canvas.nativeCanvas
        canvas.save()
        canvas.translate((size.width - 360f * unit) / 2f, (size.height - 284f * unit) / 2f)
        canvas.scale(unit, unit)
        for (layer in layers) {
            val x = at(layer.x, f); val y = at(layer.y, f)
            val scale = at(layer.scale, f) / 100f
            val alpha = (at(layer.opacity, f) * 2.55f).roundToInt().coerceIn(0,255)
            if (alpha == 0) continue
            canvas.save()
            canvas.translate(x, y)
            canvas.scale(scale, scale)
            // One alpha for the whole layer, matching SVG group opacity.
            val save = canvas.saveLayerAlpha(null, alpha)
            layer.shapes.forEach { it.draw(canvas, paint) }
            canvas.restoreToCount(save)
            canvas.restore()
        }
        canvas.restore()
    }
}

/**
 * Frame 52 of 180 is the first settled frame of the approved intro: the logo is centred, fully
 * visible and at scale 100, with no wordmark or pulse yet. The Android 12+ splash icon is drawn
 * to the same size and position, so a cold start continues from here instead of replaying the
 * fade-in from an invisible logo.
 */
const val INTRO_START_PROGRESS = 52f / 180f

/**
 * Call only on a cold start. Parent must coordinate animation completion with actual data readiness.
 * [startProgress] continues the approved 180-frame timeline from the frame the system splash
 * hands over to; its remaining duration is shortened so the playback speed stays unchanged.
 */
@Composable
fun UrbillAnimatedIntro(
    onAnimationFinished: () -> Unit,
    modifier: Modifier = Modifier.fillMaxSize(),
    reducedMotion: Boolean = false,
    startProgress: Float = 0f
) {
    val start = startProgress.coerceIn(0f, 1f)
    val progress = remember { Animatable(if (reducedMotion) 1f else start) }
    val latestFinished by rememberUpdatedState(onAnimationFinished)
    LaunchedEffect(reducedMotion, start) {
        if (reducedMotion) {
            progress.snapTo(1f)
        } else {
            val remaining = ((1f - start) * 3000f).roundToInt().coerceAtLeast(1)
            progress.animateTo(1f, tween(remaining, easing = LinearEasing))
        }
        latestFinished()
    }
    UrbillIntroFrame(progress.value, modifier)
}

private data class IntroKey(val frame: Float, val value: Float)
private fun keys(vararg points: Pair<Float,Float>) = points.map { IntroKey(it.first,it.second) }
private fun ease(t: Float): Float {
    // Matches the original HTML cubic-bezier(0.25, 0, 0.25, 1).
    var lo = 0f; var hi = 1f
    repeat(16) {
        val m = (lo + hi)/2f; val u = 1f-m
        val x = 3*u*u*m*0.25f + 3*u*m*m*0.25f + m*m*m
        if (x < t) lo = m else hi = m
    }
    val m = (lo+hi)/2f
    return 3*(1-m)*m*m+m*m*m
}
private fun at(k: List<IntroKey>, f: Float): Float {
    if (f <= k.first().frame) return k.first().value
    for (i in 0 until k.lastIndex) {
        val a = k[i]; val b = k[i+1]
        if (f <= b.frame) return a.value + (b.value-a.value)*ease((f-a.frame)/(b.frame-a.frame))
    }
    return k.last().value
}
private data class IntroLayer(val x: List<IntroKey>, val y: List<IntroKey>, val scale: List<IntroKey>, val opacity: List<IntroKey>, val shapes: List<IntroShape>)
private class IntroShape(private val p: Path, private val color: Int, private val stroke: Float?) {
    fun draw(c: NativeCanvas, paint: Paint) {
        paint.color = color; paint.alpha = 255
        paint.style = if (stroke == null) Paint.Style.FILL else Paint.Style.STROKE
        paint.strokeWidth = stroke ?: 0f
        paint.strokeCap = Paint.Cap.ROUND; paint.strokeJoin = Paint.Join.ROUND
        c.drawPath(p,paint)
    }
}
private fun vector(d: String, color: String, stroke: Float? = null) = IntroShape(PathParser.createPathFromPathData(d) ?: error("Invalid URbill vector"), NativeColor.parseColor(color),stroke)
private fun tile() = IntroShape(Path().apply { addRoundRect(-50f,-50f,50f,50f,27f,27f,Path.Direction.CW) },NativeColor.parseColor("#21664E"),null)
private fun pulse() = IntroShape(Path().apply { addCircle(0f,0f,53f,Path.Direction.CW) },NativeColor.parseColor("#8FD8B5"),1.8f)
private fun introLayers() = listOf(
    // Soft mint pulse
    IntroLayer(keys(0f to 180f), keys(0f to 142f), keys(0f to 80f, 10f to 80f, 53f to 150f, 180f to 150f), keys(0f to 0f, 10f to 0f, 20f to 55f, 53f to 0f, 180f to 0f), listOf(
        pulse()
    )),
    // Receipt logo
    IntroLayer(keys(0f to 180f, 52f to 180f, 94f to 119f, 180f to 119f), keys(0f to 142f, 52f to 142f, 94f to 142f, 180f to 142f), keys(0f to 72f, 28f to 104f, 42f to 100f, 52f to 100f, 94f to 66f, 180f to 66f), keys(0f to 0f, 20f to 100f, 180f to 100f), listOf(
        tile(),
        vector("M-25 -29 C-25 -29 25 -29 25 -29 C25 -29 25 28 25 28 C25 28 16 22 16 22 C16 22 8 28 8 28 C8 28 0 22 0 22 C0 22 -8 28 -8 28 C-8 28 -16 22 -16 22 C-16 22 -25 28 -25 28 C-25 28 -25 -29 -25 -29 Z", "#D8F4E4"),
        vector("M-13 -15 C-13 -15 -13 -10 -13 -3 C-13 4 -7 10 0 10 C7 10 13 4 13 -3 C13 -10 13 -15 13 -15", "#21664E", 5.8f),
        vector("M-7 17 C-7 17 7 17 7 17", "#21664E", 2.8f)
    )),
    // URbill wordmark
    IntroLayer(keys(0f to 176f, 64f to 176f, 110f to 167f, 180f to 167f), keys(0f to 154f, 64f to 154f, 110f to 145f, 180f to 145f), keys(0f to 100f), keys(0f to 0f, 64f to 0f, 103f to 100f, 180f to 100f), listOf(
        vector("M105.3174 -31.2842 C105.3174 -31.2842 100.0264 -31.2842 100.0264 -31.2842 C100.0264 -31.2842 100.0264 0 100.0264 0 C100.0264 0 105.3174 0 105.3174 0 C105.3174 0 105.3174 -31.2842 105.3174 -31.2842 Z", "#142B22"),
        vector("M96.4232 -31.2842 C96.4232 -31.2842 91.1322 -31.2842 91.1322 -31.2842 C91.1322 -31.2842 91.1322 0 91.1322 0 C91.1322 0 96.4232 0 96.4232 0 C96.4232 0 96.4232 -31.2842 96.4232 -31.2842 Z", "#142B22"),
        vector("M82.2381 0 C82.2381 0 87.5291 0 87.5291 0 C87.5291 0 87.5291 -22.1719 87.5291 -22.1719 C87.5291 -22.1719 82.2381 -22.1719 82.2381 -22.1719 C82.2381 -22.1719 82.2381 0 82.2381 0 Z M84.8836 -25.4683 C86.6893 -25.4683 88.054 -26.77 88.054 -28.4917 C88.054 -30.1924 86.6893 -31.4941 84.8836 -31.4941 C83.0779 -31.4941 81.7132 -30.1924 81.7132 -28.4917 C81.7132 -26.77 83.0779 -25.4683 84.8836 -25.4683 Z", "#142B22"),
        vector("M70.0686 0.4409 C75.8635 0.4409 79.6638 -4.1992 79.6638 -11.1069 C79.6638 -17.9307 75.8005 -22.6128 70.0896 -22.6128 C67.2131 -22.6128 64.8615 -21.458 63.4338 -19.0225 C63.4338 -19.0225 63.3918 -19.0225 63.3918 -19.0225 C63.3918 -19.0225 63.3918 -31.2842 63.3918 -31.2842 C63.3918 -31.2842 58.1008 -31.2842 58.1008 -31.2842 C58.1008 -31.2842 58.1008 0 58.1008 0 C58.1008 0 63.3078 0 63.3078 0 C63.3078 0 63.3078 -3.3804 63.3078 -3.3804 C63.3078 -3.3804 63.3498 -3.3804 63.3498 -3.3804 C64.7355 -0.8188 67.1711 0.4409 70.0686 0.4409 Z M68.8298 -3.9893 C65.3654 -3.9893 63.0979 -6.7817 63.0979 -11.1069 C63.0979 -15.4111 65.3654 -18.2246 68.8298 -18.2246 C72.1052 -18.2246 74.3098 -15.6841 74.3098 -11.1069 C74.3098 -6.5088 72.1052 -3.9893 68.8298 -3.9893 Z", "#142B22"),
        vector("M31.7589 0 C31.7589 0 37.3019 0 37.3019 0 C37.3019 0 37.3019 -11.3799 37.3019 -11.3799 C37.3019 -11.3799 43.6007 -11.3799 43.6007 -11.3799 C43.6637 -11.3799 43.7057 -11.3799 43.7477 -11.3799 C43.7477 -11.3799 49.6266 0 49.6266 0 C49.6266 0 55.7364 0 55.7364 0 C55.7364 0 49.2066 -12.3877 49.2066 -12.3877 C52.9229 -13.8994 55.1485 -17.0278 55.1485 -21.29 C55.1485 -27.4209 50.8443 -31.2842 43.9576 -31.2842 C43.9576 -31.2842 31.7589 -31.2842 31.7589 -31.2842 C31.7589 -31.2842 31.7589 0 31.7589 0 Z M37.3019 -15.957 C37.3019 -15.957 37.3019 -26.5811 37.3019 -26.5811 C37.3019 -26.5811 43.6427 -26.5811 43.6427 -26.5811 C47.38 -26.5811 49.6896 -24.5444 49.6896 -21.29 C49.6896 -18.0146 47.38 -15.957 43.6847 -15.957 C43.6847 -15.957 37.3019 -15.957 37.3019 -15.957 Z", "#21664E"),
        vector("M15.1382 0.5039 C22.7808 0.5039 27.7778 -4.1572 27.7778 -10.813 C27.7778 -10.813 27.7778 -31.2842 27.7778 -31.2842 C27.7778 -31.2842 22.2979 -31.2842 22.2979 -31.2842 C22.2979 -31.2842 22.2979 -11.2539 22.2979 -11.2539 C22.2979 -7.2646 19.5264 -4.4092 15.1382 -4.4092 C10.75 -4.4092 7.9575 -7.2856 7.9575 -11.2539 C7.9575 -11.2539 7.9575 -31.2842 7.9575 -31.2842 C7.9575 -31.2842 2.4775 -31.2842 2.4775 -31.2842 C2.4775 -31.2842 2.4775 -10.813 2.4775 -10.813 C2.4775 -4.1362 7.4746 0.5039 15.1382 0.5039 Z", "#21664E")
    )),
    // Developer byline
    IntroLayer(keys(0f to 167f, 96f to 167f, 132f to 167f, 180f to 167f), keys(0f to 173f, 96f to 173f, 132f to 166f, 180f to 166f), keys(0f to 100f), keys(0f to 0f, 96f to 0f, 132f to 100f, 180f to 100f), listOf(
        vector("M52.2333 0 C52.2333 0 53.6513 0 53.6513 0 C53.6513 0 53.6513 -2.9111 53.6513 -2.9111 C53.6513 -2.9111 55.2626 -2.9111 55.2626 -2.9111 C55.2787 -2.9111 55.2895 -2.9111 55.3002 -2.9111 C55.3002 -2.9111 56.8041 0 56.8041 0 C56.8041 0 58.3671 0 58.3671 0 C58.3671 0 56.6967 -3.1689 56.6967 -3.1689 C57.6474 -3.5557 58.2167 -4.356 58.2167 -5.4463 C58.2167 -7.0146 57.1156 -8.0029 55.3539 -8.0029 C55.3539 -8.0029 52.2333 -8.0029 52.2333 -8.0029 C52.2333 -8.0029 52.2333 0 52.2333 0 Z M53.6513 -4.082 C53.6513 -4.082 53.6513 -6.7998 53.6513 -6.7998 C53.6513 -6.7998 55.2733 -6.7998 55.2733 -6.7998 C56.2294 -6.7998 56.8202 -6.2788 56.8202 -5.4463 C56.8202 -4.6084 56.2294 -4.082 55.2841 -4.082 C55.2841 -4.082 53.6513 -4.082 53.6513 -4.082 Z", "#5B7769"),
        vector("M45.9922 0.1289 C47.8882 0.1289 49.0752 -0.8164 49.0752 -2.3096 C49.0752 -3.4858 48.3286 -4.1787 46.6689 -4.5493 C46.6689 -4.5493 45.8579 -4.7373 45.8579 -4.7373 C44.8159 -4.979 44.4023 -5.2798 44.4023 -5.8169 C44.4023 -6.4722 45.0308 -6.9287 45.917 -6.9287 C46.8516 -6.9287 47.4639 -6.4185 47.5229 -5.5752 C47.5229 -5.5752 48.8711 -5.5752 48.8711 -5.5752 C48.8228 -7.165 47.7109 -8.1318 45.9224 -8.1318 C44.1553 -8.1318 42.979 -7.1758 42.979 -5.7471 C42.979 -4.6245 43.7148 -3.9209 45.3154 -3.5557 C45.3154 -3.5557 46.1748 -3.3623 46.1748 -3.3623 C47.2437 -3.1152 47.6626 -2.7876 47.6626 -2.2236 C47.6626 -1.52 47.002 -1.0688 46.0029 -1.0688 C44.8911 -1.0688 44.2251 -1.6436 44.2144 -2.6104 C44.2144 -2.6104 42.8232 -2.6104 42.8232 -2.6104 C42.8232 -0.897 44.0103 0.1289 45.9922 0.1289 Z", "#5B7769"),
        vector("M33.0748 0 C33.0748 0 34.4928 0 34.4928 0 C34.4928 0 34.4928 -4.0229 34.4928 -4.0229 C34.4928 -4.3721 34.4874 -5.0596 34.4552 -5.9512 C34.9439 -5.0864 35.3683 -4.3774 35.5938 -4.0176 C35.5938 -4.0176 38.129 0 38.129 0 C38.129 0 39.6651 0 39.6651 0 C39.6651 0 39.6651 -8.0029 39.6651 -8.0029 C39.6651 -8.0029 38.2418 -8.0029 38.2418 -8.0029 C38.2418 -8.0029 38.2418 -3.6416 38.2418 -3.6416 C38.2418 -3.3247 38.2525 -2.6587 38.274 -2.0571 C37.9571 -2.6265 37.6026 -3.2388 37.4146 -3.5396 C37.4146 -3.5396 34.6056 -8.0029 34.6056 -8.0029 C34.6056 -8.0029 33.0748 -8.0029 33.0748 -8.0029 C33.0748 -8.0029 33.0748 0 33.0748 0 Z", "#5B7769"),
        vector("M26.8337 0.1289 C28.7297 0.1289 29.9167 -0.8164 29.9167 -2.3096 C29.9167 -3.4858 29.1701 -4.1787 27.5104 -4.5493 C27.5104 -4.5493 26.6994 -4.7373 26.6994 -4.7373 C25.6574 -4.979 25.2438 -5.2798 25.2438 -5.8169 C25.2438 -6.4722 25.8723 -6.9287 26.7585 -6.9287 C27.6931 -6.9287 28.3054 -6.4185 28.3645 -5.5752 C28.3645 -5.5752 29.7126 -5.5752 29.7126 -5.5752 C29.6643 -7.165 28.5524 -8.1318 26.7639 -8.1318 C24.9968 -8.1318 23.8205 -7.1758 23.8205 -5.7471 C23.8205 -4.6245 24.5563 -3.9209 26.1569 -3.5557 C26.1569 -3.5557 27.0163 -3.3623 27.0163 -3.3623 C28.0852 -3.1152 28.5041 -2.7876 28.5041 -2.2236 C28.5041 -1.52 27.8435 -1.0688 26.8444 -1.0688 C25.7326 -1.0688 25.0666 -1.6436 25.0559 -2.6104 C25.0559 -2.6104 23.6647 -2.6104 23.6647 -2.6104 C23.6647 -0.897 24.8518 0.1289 26.8337 0.1289 Z", "#5B7769"),
        vector("M12.1923 0 C12.1923 0 13.5888 0 13.5888 0 C13.5888 0 13.5888 -3.0938 13.5888 -3.0938 C13.5888 -3.0938 16.516 -8.0029 16.516 -8.0029 C16.516 -8.0029 14.8886 -8.0029 14.8886 -8.0029 C14.8886 -8.0029 13.476 -5.5376 13.476 -5.5376 C13.2772 -5.1938 13.0893 -4.8447 12.9013 -4.4956 C12.7133 -4.8447 12.5199 -5.1938 12.3158 -5.5376 C12.3158 -5.5376 10.871 -8.0029 10.871 -8.0029 C10.871 -8.0029 9.2382 -8.0029 9.2382 -8.0029 C9.2382 -8.0029 12.1923 -3.0938 12.1923 -3.0938 C12.1923 -3.0938 12.1923 0 12.1923 0 Z", "#5B7769"),
        vector("M0.666 0 C0.666 0 3.8994 0 3.8994 0 C5.7524 0 6.7246 -0.9023 6.7246 -2.2505 C6.7246 -3.3892 5.9834 -4.0498 5.0273 -4.1626 C5.0273 -4.1626 5.0273 -4.1733 5.0273 -4.1733 C5.8867 -4.4097 6.4185 -5.0005 6.4185 -5.9243 C6.4185 -7.1758 5.4463 -8.0029 3.7598 -8.0029 C3.7598 -8.0029 0.666 -8.0029 0.666 -8.0029 C0.666 -8.0029 0.666 0 0.666 0 Z M2.0625 -1.1548 C2.0625 -1.1548 2.0625 -3.502 2.0625 -3.502 C2.0625 -3.502 3.7812 -3.502 3.7812 -3.502 C4.7266 -3.502 5.269 -3.04 5.269 -2.2988 C5.269 -1.563 4.7158 -1.1548 3.749 -1.1548 C3.749 -1.1548 2.0625 -1.1548 2.0625 -1.1548 Z M2.0625 -4.6138 C2.0625 -4.6138 2.0625 -6.8481 2.0625 -6.8481 C2.0625 -6.8481 3.6953 -6.8481 3.6953 -6.8481 C4.5063 -6.8481 5.0005 -6.4185 5.0005 -5.731 C5.0005 -5.0488 4.5063 -4.6138 3.6953 -4.6138 C3.6953 -4.6138 2.0625 -4.6138 2.0625 -4.6138 Z", "#5B7769")
    ))
)
