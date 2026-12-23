package com.jeiel85.haetsalnyang.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import com.jeiel85.haetsalnyang.core.Cat
import com.jeiel85.haetsalnyang.core.Cell
import com.jeiel85.haetsalnyang.core.Level
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The light of one hour of the day. */
class Hour(val name: String, val floor: Color, val sun: Color, val ink: Color, val shade: Color)
val HOURS = listOf(
    Hour("아침 햇살", Color(0xFFCFA783), Color(0xFFFFEFC4), Color(0xFF43301F), Color(0xFFBB916C)),
    Hour("한낮 햇살", Color(0xFFB9A183), Color(0xFFFFF7DA), Color(0xFF3A2F22), Color(0xFFA48C6E)),
    Hour("해 질 녘", Color(0xFFB57B62), Color(0xFFFFCB8C), Color(0xFF3F2018), Color(0xFF9E6750)),
    Hour("달빛", Color(0xFF4D5772), Color(0xFFB9CCEE), Color(0xFFEFF3FF), Color(0xFF3F4861)),
)
fun hour(level: Int) = HOURS[(level - 1) / 4 % HOURS.size]

private enum class Fur { STRIPES, PATCHES, PLAIN, SOCKS }
private class Coat(val base: Color, val mark: Color, val belly: Color, val fur: Fur, val eye: Color = Color(0xFF2B2422))
private val COATS = listOf(
    Coat(Color(0xFFE99A4C), Color(0xFFC8702A), Color(0xFFF8CFA0), Fur.STRIPES),
    Coat(Color(0xFF3B3A42), Color(0xFF29282F), Color(0xFF55545F), Fur.PLAIN, Color(0xFFF2C14E)),
    Coat(Color(0xFFF6EFE4), Color(0xFFE2904A), Color(0xFFFFFFFF), Fur.PATCHES),
    Coat(Color(0xFF9AA0A8), Color(0xFF6C727C), Color(0xFFC9CDD2), Fur.STRIPES),
    Coat(Color(0xFFEBD9BE), Color(0xFF6B4B3A), Color(0xFFF7ECDA), Fur.SOCKS),
    Coat(Color(0xFFF3F1EE), Color(0xFF4A4750), Color(0xFFFFFFFF), Fur.PATCHES),
    Coat(Color(0xFF8A5F45), Color(0xFF643F2B), Color(0xFFB58A6C), Fur.STRIPES),
    Coat(Color(0xFF7C8AA0), Color(0xFFF2F0EC), Color(0xFF99A6B9), Fur.SOCKS, Color(0xFFF2C14E)),
)

private fun Offset.spun(degrees: Float): Offset { val a = degrees * PI.toFloat() / 180; return Offset(x * cos(a) - y * sin(a), x * sin(a) + y * cos(a)) }

/** Floorboards and the patch of light on them. [glow] rises when every cat sleeps. */
fun DrawScope.room(level: Level, hour: Hour, at: Offset, c: Float, glow: Float, boards: Boolean = true) {
    if (boards) {
        val plank = c * 1.3f; var y = at.y % plank - plank; var row = 0
        while (y < size.height) {
            drawLine(hour.shade.copy(alpha = .55f), Offset(0f, y), Offset(size.width, y), c * .022f)
            var x = (row++ * 2.37f % 4f - 4f) * c
            while (x < size.width) { drawLine(hour.shade.copy(alpha = .55f), Offset(x, y), Offset(x, y + plank), c * .022f); x += c * 4f }
            y += plank
        }
    }
    val s = Size(level.w * c, level.h * c); val mid = at + Offset(s.width / 2, s.height / 2); val far = maxOf(s.width, s.height) * (.85f + .25f * glow)
    drawCircle(Brush.radialGradient(listOf(hour.sun.copy(alpha = .5f + .3f * glow), hour.sun.copy(alpha = 0f)), mid, far), far, mid)
    val light = lerp(hour.sun, Color.White, .35f * glow)
    fun lit(x: Int, y: Int) = x in 0 until level.w && y in 0 until level.h && Cell(x, y) !in level.pots
    for (x in 0 until level.w) for (y in 0 until level.h) {
        val o = at + Offset(x * c, y * c)
        if (!lit(x, y)) { pot(o + Offset(c / 2, c / 2), c); continue }
        // Neighbouring tiles run into each other so the light reads as one patch, and only its rim is round.
        val r = CornerRadius(c * .22f)
        fun corner(dx: Int, dy: Int) = if (lit(x + dx, y) || lit(x, y + dy)) CornerRadius.Zero else r
        drawPath(Path().apply { addRoundRect(RoundRect(Rect(o, Size(c + 1f, c + 1f)), corner(-1, -1), corner(1, -1), corner(1, 1), corner(-1, 1))) }, light)
    }
    val seam = hour.shade.copy(alpha = .3f)
    for (x in 0 until level.w) for (y in 0 until level.h) if (lit(x, y)) {
        val o = at + Offset(x * c, y * c)
        if (lit(x + 1, y)) drawLine(seam, o + Offset(c, c * .2f), o + Offset(c, c * .8f), c * .02f, StrokeCap.Round)
        if (lit(x, y + 1)) drawLine(seam, o + Offset(c * .2f, c), o + Offset(c * .8f, c), c * .02f, StrokeCap.Round)
    }
}

private fun DrawScope.pot(at: Offset, c: Float) {
    drawCircle(Color.Black.copy(alpha = .13f), c * .4f, at + Offset(c * .04f, c * .07f))
    drawCircle(Color(0xFFB9583A), c * .38f, at); drawCircle(Color(0xFFD9764F), c * .38f, at, style = Stroke(c * .07f)); drawCircle(Color(0xFF5A3A2B), c * .29f, at)
    for (i in 0 until 7) withTransform({ translate(at.x, at.y); rotate(i * 51.4f + at.x, Offset.Zero) }) {
        val leaf = Path().apply { quadraticTo(c * .2f, -c * .16f, c * .44f, 0f); quadraticTo(c * .2f, c * .16f, 0f, 0f) }
        drawPath(leaf, if (i % 2 == 0) Color(0xFF5F8F5B) else Color(0xFF79A86B)); drawLine(Color(0xFF3F6B45), Offset.Zero, Offset(c * .34f, 0f), c * .02f)
    }
}

/** Where the head is, for a cat whose box is centred on [at]. */
private fun points(cat: Cat, c: Float): List<Offset> {
    val w = cat.body.maxOf { it.x } + 1; val h = cat.body.maxOf { it.y } + 1
    return cat.body.map { Offset((it.x + .5f - w / 2f) * c, (it.y + .5f - h / 2f) * c) }
}

fun DrawScope.cat(cat: Cat, at: Offset, c: Float, degrees: Float, asleep: Float, lift: Float, time: Float) {
    val coat = COATS[cat.coat]; val p = points(cat, c)
    val breath = 1 + .025f * sin(time * (if (asleep > .5f) 1.5f else 2.3f) + cat.coat)
    val body = Path().apply { moveTo(p[0].x, p[0].y); for (q in p.drop(1)) lineTo(q.x, q.y) }
    fun line(w: Float) = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val drop = c * (.05f + .16f * lift)
    withTransform({ translate(at.x + drop * .6f, at.y + drop); rotate(degrees, Offset.Zero) }) { drawPath(body, Color.Black.copy(alpha = .15f), style = line(c * .78f)) }
    withTransform({ translate(at.x, at.y); rotate(degrees, Offset.Zero) }) {
        drawPath(body, coat.mark, style = line(c * .8f * breath)); drawPath(body, coat.base, style = line(c * .74f * breath))
        drawPath(body, coat.belly.copy(alpha = .45f), style = line(c * .26f))
        val last = p.last(); val d = (last - p[p.size - 2]) / c; val n = Offset(-d.y, d.x)
        fun paw(o: Offset, f: Offset) { val end = if (coat.fur == Fur.SOCKS) coat.mark else coat.belly; drawCircle(coat.mark, c * .125f, o + f * .31f * c); drawCircle(end, c * .1f, o + f * .31f * c) }
        val e = (p[1] - p[0]) / c; val m = Offset(-e.y, e.x)
        when (coat.fur) {
            Fur.STRIPES -> for (i in 1 until p.size) {
                val u = (p[i] - p[i - 1]) / c; val v = Offset(-u.y, u.x)
                for (k in listOf(.5f, .78f)) for (side in listOf(-1f, 1f)) { val o = p[i - 1] + u * (k * c) + v * (side * .34f * c); drawLine(coat.mark, o, o - v * (side * .17f * c), c * .075f, StrokeCap.Round) }
            }
            Fur.PATCHES -> for (i in 1 until p.size) { val u = (p[i] - p[i - 1]) / c; val v = Offset(-u.y, u.x); val side = if (i % 2 == 0) 1f else -1f; drawOval(coat.mark, p[i] - u * (.3f * c) + v * (side * .12f * c) - Offset(.19f * c, .19f * c), Size(.38f * c, .38f * c)) }
            else -> Unit
        }
        for (f in listOf(m, m * -1f)) { paw(p[0] + e * (.52f * c), f); paw(last - d * (.18f * c), f) }
        val sway = sin(time * (if (asleep > .5f) .7f else 2.1f) + cat.coat * 2) * .1f * c
        val tail = Path().apply { val a = last + d * (.24f * c); moveTo(a.x, a.y); val k = last + n * (.42f * c) + d * (.3f * c + sway * .3f); val z = last + n * (.16f * c + sway) - d * (.34f * c); quadraticTo(k.x, k.y, z.x, z.y) }
        drawPath(tail, coat.mark, style = line(c * .17f)); drawPath(tail, if (coat.fur == Fur.STRIPES) coat.base else coat.mark, style = line(c * .1f))
    }
    head(coat, at + p[0].spun(degrees), c * .41f, asleep, time + cat.coat * 1.3f)
}

/** The face always looks up from the floor, whichever way the body lies. */
private fun DrawScope.head(coat: Coat, o: Offset, r: Float, asleep: Float, time: Float) {
    fun at(x: Float, y: Float) = o + Offset(x * r, y * r)
    fun tri(a: Offset, b: Offset, c: Offset, col: Color) = drawPath(Path().apply { moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); close() }, col)
    val ear = if (coat.fur == Fur.STRIPES || coat.fur == Fur.PLAIN) coat.base else coat.mark
    for (s in listOf(-1f, 1f)) {
        tri(at(s * .93f, -.25f), at(s * .82f, -1.2f), at(s * .16f, -.78f), coat.mark); tri(at(s * .84f, -.3f), at(s * .76f, -1.05f), at(s * .24f, -.72f), ear)
        tri(at(s * .72f, -.5f), at(s * .69f, -.88f), at(s * .4f, -.68f), Color(0xFFE9A9A0))
    }
    drawOval(coat.mark, at(-1.04f, -.88f), Size(2.08f * r, 1.82f * r)); drawOval(coat.base, at(-.97f, -.82f), Size(1.94f * r, 1.7f * r))
    when (coat.fur) {
        Fur.STRIPES -> for (x in listOf(-.24f, 0f, .24f)) drawLine(coat.mark, at(x, -.74f), at(x * .8f, -.42f), r * .11f, StrokeCap.Round)
        Fur.PATCHES -> drawOval(coat.mark, at(.12f, -.72f), Size(.74f * r, .72f * r))
        Fur.SOCKS -> drawOval(coat.mark.copy(alpha = .85f), at(-.42f, -.08f), Size(.84f * r, .78f * r))
        Fur.PLAIN -> Unit
    }
    if (coat.fur != Fur.SOCKS) drawOval(coat.belly, at(-.4f, .12f), Size(.8f * r, .58f * r))
    val dark = coat.fur == Fur.PLAIN
    val blink = if (asleep > .5f || time % 4.1f < .13f) 1f else 0f
    for (s in listOf(-1f, 1f)) {
        if (blink == 1f) drawArc(if (dark) coat.eye else Color(0xFF2B2422), 15f, 150f, false, at(s * .46f - .19f, -.22f), Size(.38f * r, .3f * r), style = Stroke(r * .085f, cap = StrokeCap.Round))
        else { drawCircle(coat.eye, r * .19f, at(s * .46f, -.03f)); if (dark || coat.eye != Color(0xFF2B2422)) drawOval(Color(0xFF1D1A1C), at(s * .46f - .07f, -.18f), Size(.14f * r, .3f * r)); drawCircle(Color.White, r * .06f, at(s * .46f - .06f, -.11f)) }
        drawCircle(Color(0xFFF08C82).copy(alpha = .4f), r * .13f, at(s * .68f, .27f))
        for (y in listOf(.22f, .38f)) drawLine((if (dark) Color.White else Color(0xFF43301F)).copy(alpha = .45f), at(s * .55f, y), at(s * 1.18f, y - .04f + (y - .3f) * .9f), r * .03f)
    }
    val pink = Color(0xFFDE7F78)
    tri(at(-.1f, .2f), at(.1f, .2f), at(0f, .32f), pink)
    for (s in listOf(-1f, 1f)) drawArc(if (dark || coat.fur == Fur.SOCKS && coat.mark.red < .5f) Color(0xFFF3E3D6) else Color(0xFF43301F), if (s < 0) 0f else 0f, 180f, false, at(if (s < 0) -.2f else 0f, .28f), Size(.2f * r, .17f * r), style = Stroke(r * .05f, cap = StrokeCap.Round))
}

/** Sleepy letters floating up from a cat's head. */
fun DrawScope.snore(cat: Cat, at: Offset, c: Float, degrees: Float, ink: Color, time: Float) {
    val o = at + points(cat, c)[0].spun(degrees)
    for (k in 0..1) {
        val t = (time * .32f + cat.coat * .37f + k * .5f) % 1f; val s = c * (.07f + .07f * t)
        val q = o + Offset(c * (.32f + .16f * t + .05f * sin(time * 2 + k)), -c * (.36f + .5f * t))
        drawPath(Path().apply { moveTo(q.x - s, q.y - s); lineTo(q.x + s, q.y - s); lineTo(q.x - s, q.y + s); lineTo(q.x + s, q.y + s) }, ink.copy(alpha = .75f * sin(PI.toFloat() * t)), style = Stroke(c * .035f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
