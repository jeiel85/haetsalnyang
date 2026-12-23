package com.jeiel85.haetsalnyang.ui

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import com.jeiel85.haetsalnyang.core.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private lateinit var sound: Sound
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sound = Sound(this)
        val sp = getSharedPreferences("play", Context.MODE_PRIVATE)
        setContent {
            var level by remember { mutableIntStateOf(sp.getInt("level", 1)) }
            var album by rememberSaveable { mutableStateOf(false) }
            var on by remember { mutableStateOf(sp.getBoolean("sound", true)) }
            val hour = if (album) HOURS[0] else hour(level)
            sound.on = on
            LaunchedEffect(hour) { (if (hour.ink.red > .5f) SystemBarStyle.dark(0) else SystemBarStyle.light(0, 0)).let { enableEdgeToEdge(it, it) } }
            MaterialTheme(lightColorScheme(primary = hour.ink, surface = hour.floor, onSurface = hour.ink)) {
                Box(Modifier.fillMaxSize().background(hour.floor)) {
                    if (album) Album(level - 1) { album = false }
                    else key(level) {
                        Play(
                            remember { Nap(Level(level), sp.getString("log", "").orEmpty()) }, hour, sound, on, { on = !on; sp.edit { putBoolean("sound", on) } },
                            { sp.edit { putString("log", it) } }, { album = true },
                        ) { sp.edit { putInt("level", level + 1); putString("log", "") }; level++ }
                    }
                }
            }
        }
    }
    override fun onDestroy() { sound.release(); super.onDestroy() }
}

/** What a cat looks like on its way to where the rules say it is. */
private class Body(var at: Offset, var turns: Int) { var speed = Offset.Zero; var size = 1f; var angle = turns * 90f; var sleep = 0f; var lift = 0f }

@Composable
private fun Play(nap: Nap, hour: Hour, sound: Sound, soundOn: Boolean, setSound: () -> Unit, save: (String) -> Unit, album: () -> Unit, next: () -> Unit) {
    val level = nap.level; val cats = level.cats
    val haptic = LocalHapticFeedback.current
    var version by remember { mutableIntStateOf(0) }
    var held by remember { mutableIntStateOf(-1) }
    var finger by remember { mutableStateOf(Offset.Zero) }
    var time by remember { mutableFloatStateOf(0f) }
    var glow by remember { mutableFloatStateOf(if (nap.done) 1f else 0f) }
    var finished by remember { mutableStateOf(nap.done) }
    val bodies = remember { arrayOfNulls<Body>(cats.size) }

    fun changed() {
        version++; save(nap.log)
        if (nap.done && !finished) { finished = true; listOf(2, 4, 7, 9).forEach { sound.play(it, .4f) }; sound.purr(); haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
    }

    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
        val px = LocalDensity.current.density
        val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat()
        val wide = w > h; val bar = 60 * px; val gap = 16 * px
        val sun = if (wide) Rect(gap, bar, w * .5f - gap, h - gap) else Rect(gap, bar + gap, w - gap, bar + gap + (h - 2 * bar) * .53f)
        val c = minOf(sun.width / level.w, sun.height / level.h, 104 * px)
        val board = sun.center - Offset(level.w * c / 2, level.h * c / 2)
        val shade = if (wide) Rect(w * .5f, bar, w - gap, h - bar) else Rect(gap, sun.bottom + gap, w - gap, h - bar)
        // As many columns as makes the waiting cats biggest.
        val columns = (2..6).maxBy { n -> minOf(shade.width / n, shade.height / ceil(cats.size / n.toFloat())) }
        val rows = ceil(cats.size / columns.toFloat()).toInt()
        val slot = Size(shade.width / columns, shade.height / rows)
        val small = minOf(1f, minOf(slot.width, slot.height) * .94f / (cats.maxOf { cat -> maxOf(cat.body.maxOf { it.x }, cat.body.maxOf { it.y }) + 1 } * c))
        fun home(i: Int): Offset { val row = i / columns; val n = if (row == rows - 1) cats.size - columns * row else columns; return Offset(shade.center.x + (i % columns - (n - 1) / 2f) * slot.width, shade.top + (row + .5f) * slot.height) }
        fun box(i: Int) = cats[i].turned(nap.turn(i)).let { b -> Offset(b.maxOf { it.x } + 1f, b.maxOf { it.y } + 1f) }
        fun centre(i: Int, x: Int, y: Int) = board + (Offset(x.toFloat(), y.toFloat()) + box(i) / 2f) * c
        /** The nearest place where cat [i] fits when let go with its middle at [at]. */
        fun nearest(i: Int, at: Offset): Pair<Int, Int>? {
            val o = (at - board) / c - box(i) / 2f
            return (-1..1).flatMap { dx -> (-1..1).map { dy -> o.x.roundToInt() + dx to o.y.roundToInt() + dy } }
                .filter { (x, y) -> (Offset(x.toFloat(), y.toFloat()) - o).getDistance() < .8f && nap.fits(i, x, y) }.minByOrNull { (x, y) -> (Offset(x.toFloat(), y.toFloat()) - o).getDistance() }
        }
        fun drop(i: Int, at: Offset) {
            nearest(i, at)?.let { (x, y) -> nap.place(i, x, y); sound.play(2 + cats.indices.count { nap.spot(it) != null }, .45f); haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } ?: sound.play(0, .25f)
            changed()
        }
        fun tap(i: Int) {
            val lay = nap.spot(i)?.let { centre(i, it.x, it.y) }
            nap.rotate(i); if (lay != null) drop(i, lay) else { sound.play(1, .25f); changed() }
        }

        LaunchedEffect(w, h) {
            var last = 0L
            while (true) withFrameNanos { t ->
                val dt = if (last == 0L) 0f else ((t - last) / 1e9f).coerceAtMost(.04f); last = t; time += dt
                cats.indices.forEach { i ->
                    val s = nap.spot(i); val b = bodies[i] ?: Body(home(i), nap.turn(i)).also { bodies[i] = it; if (s != null) it.sleep = 1f }
                    val to = if (i == held) finger else s?.let { centre(i, it.x, it.y) } ?: home(i)
                    val stiff = if (i == held) 900f else 230f; val damp = if (i == held) 56f else 24f
                    // Two half steps keep the spring steady on slow frames.
                    repeat(2) { b.speed += ((to - b.at) * stiff - b.speed * damp) * (dt / 2); b.at += b.speed * (dt / 2) }
                    val turn = (nap.turn(i) - b.turns).mod(4); b.turns += if (turn == 3) -1 else turn
                    fun ease(from: Float, target: Float, rate: Float) = from + (target - from) * (dt * rate).coerceAtMost(1f)
                    b.angle = ease(b.angle, b.turns * 90f, 14f); b.size = ease(b.size, if (i == held || s != null) 1f else small, 14f)
                    b.lift = ease(b.lift, if (i == held) 1f else 0f, 14f); b.sleep = ease(b.sleep, if (s != null && i != held) 1f else 0f, 3f)
                }
                glow += ((if (finished) 1f else 0f) - glow) * (dt * 1.6f).coerceAtMost(1f)
            }
        }

        Canvas(Modifier.fillMaxSize().semantics { contentDescription = "햇볕 자리 가로 ${level.w}칸 세로 ${level.h}칸. 고양이 ${cats.size}마리 중 ${cats.indices.count { version >= 0 && nap.spot(it) != null }}마리가 누웠어요." }.pointerInput(w, h) {
            awaitEachGesture {
                val down = awaitFirstDown(); if (finished) return@awaitEachGesture
                val cell = (down.position - board) / c
                val i = nap.catAt(Cell(floor(cell.x).toInt(), floor(cell.y).toInt()))
                    ?: cats.indices.filter { nap.spot(it) == null }.firstOrNull { Rect(home(it) - Offset(slot.width / 2, slot.height / 2), slot).contains(down.position) } ?: return@awaitEachGesture
                down.consume()
                val b = bodies[i] ?: return@awaitEachGesture
                // Hold the cat by the same bit of fur after it grows to full size.
                val grab = (b.at - down.position) / b.size
                var moved = false
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    if (!moved && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) { moved = true; nap.lift(i); version++; held = i; sound.play(1, .2f) }
                    if (moved) finger = change.position + grab
                    change.consume()
                    if (!change.pressed) break
                }
                held = -1
                if (moved) drop(i, finger) else tap(i)
            }
        }) {
            time; version
            room(level, hour, board, c, glow)
            if (held >= 0) nearest(held, finger)?.let { (x, y) ->
                cats[held].at(Spot(nap.turn(held), x, y)).forEach { drawRoundRect(hour.ink.copy(alpha = .14f), board + Offset(it.x + .06f, it.y + .06f) * c, Size(c * .88f, c * .88f), CornerRadius(c * .15f)) }
            }
            for (i in cats.indices.sortedBy { if (it == held) 2 else if (nap.spot(it) == null) 1 else 0 }) bodies[i]?.let { b -> cat(cats[i], b.at, c * b.size * (1 + .05f * b.lift), b.angle, b.sleep, b.lift, time) }
            for (i in cats.indices) bodies[i]?.let { b -> if (b.sleep > .9f) snore(cats[i], b.at, c * b.size, b.angle, Color(0xFF6B5A4A), time) }
        }
        Row(Modifier.fillMaxWidth().height(60.dp).padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${level.number}번째 방", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = hour.ink)
            Text(hour.name, Modifier.weight(1f).padding(start = 10.dp), color = hour.ink)
            Tool(if (soundOn) Icons.AutoMirrored.Outlined.VolumeUp else Icons.AutoMirrored.Outlined.VolumeOff, if (soundOn) "소리 끄기" else "소리 켜기", hour.ink, setSound)
            Tool(Icons.Outlined.GridView, "재운 방 보기", hour.ink, album)
        }
        if (!finished) Row(Modifier.align(if (wide) Alignment.BottomEnd else Alignment.BottomCenter).fillMaxWidth(if (wide) .5f else 1f).height(60.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (level.number <= 2) "톡 누르면 돌고, 끌면 옮겨져요" else "", Modifier.weight(1f).padding(start = 4.dp), color = hour.ink)
            Tool(Icons.Outlined.Refresh, "모두 깨우기", hour.ink) { nap.clear(); changed() }
            Tool(Icons.Outlined.Lightbulb, "한 마리 눕혀 주기", hour.ink) { if (nap.hint() != null) { sound.play(6, .4f); changed() } }
        }
        AnimatedVisibility(finished, Modifier.align(if (wide) Alignment.CenterEnd else Alignment.BottomCenter).fillMaxWidth(if (wide) .5f else 1f), enter = slideInVertically { it / 2 } + fadeIn()) {
            Column(Modifier.padding(24.dp)) {
                Text("${cats.size}마리 모두\n잠들었어요", color = hour.ink, fontSize = 32.sp, lineHeight = 42.sp, fontWeight = FontWeight.Bold)
                Text("${hour.name} 아래서 푹 자요.", Modifier.padding(top = 8.dp, bottom = 20.dp), color = hour.ink, fontSize = 16.sp)
                Button(next, Modifier.widthIn(max = 360.dp).fillMaxWidth().height(56.dp).clip(RoundedCornerShape(28.dp)), colors = ButtonDefaults.buttonColors(hour.ink, hour.floor)) { Text("다음 방으로", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun Tool(icon: ImageVector, name: String, ink: Color, onClick: () -> Unit) = IconButton(onClick) { Icon(icon, name, tint = ink) }

@Composable
private fun Album(done: Int, back: () -> Unit) {
    BackHandler(onBack = back)
    val ink = HOURS[0].ink
    LazyVerticalGrid(GridCells.Adaptive(150.dp), Modifier.fillMaxSize(), contentPadding = WindowInsets.safeDrawing.add(WindowInsets(16.dp, 0.dp, 16.dp, 24.dp)).asPaddingValues(), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.padding(bottom = 8.dp)) {
                IconButton(back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "뒤로", tint = ink) }
                Text(if (done == 0) "아직 재운 방이\n없어요" else "방 ${done}개가\n조용히 자고 있어요", fontSize = 28.sp, lineHeight = 37.sp, fontWeight = FontWeight.Bold, color = ink)
            }
        }
        items(done) { i ->
            val room by produceState<Level?>(null, i) { value = withContext(Dispatchers.Default) { Level(i + 1) } }
            val hour = hour(i + 1)
            Canvas(Modifier.aspectRatio(1f).clip(RoundedCornerShape(20.dp)).background(hour.floor).semantics { contentDescription = "${i + 1}번째 방, ${hour.name}" }) {
                room?.let { l ->
                    val c = size.width * .84f / maxOf(l.w, l.h); val at = Offset((size.width - l.w * c) / 2, (size.height - l.h * c) / 2)
                    room(l, hour, at, c, .6f)
                    l.cats.forEachIndexed { k, cat -> val s = l.solution[k]; cat(cat, at + Offset(s.x + (cat.body.maxOf { it.x } + 1) / 2f, s.y + (cat.body.maxOf { it.y } + 1) / 2f) * c, c, 0f, 1f, 0f, k.toFloat()) }
                }
            }
        }
    }
}
