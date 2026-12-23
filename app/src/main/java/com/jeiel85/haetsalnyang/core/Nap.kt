package com.jeiel85.haetsalnyang.core

/** One play of a level: how each cat is turned and where it lies. [log] brings it back after the app was closed. */
class Nap(val level: Level, log: String = "") {
    private val turns = level.start.toIntArray()
    private val spots = arrayOfNulls<Spot>(level.cats.size)

    val done get() = spots.none { it == null }
    val log get() = turns.indices.joinToString(" ") { i -> spots[i]?.let { "${it.turn},${it.x},${it.y}" } ?: "${turns[i]}" }

    init {
        val parts = log.split(' ')
        if (parts.size == turns.size) parts.forEachIndexed { i, s ->
            val n = s.split(',').mapNotNull(String::toIntOrNull)
            if (n.isNotEmpty()) turns[i] = n[0].mod(4)
            if (n.size == 3) place(i, n[1], n[2])
        }
    }

    fun turn(cat: Int) = turns[cat]
    fun spot(cat: Int) = spots[cat]
    fun catAt(c: Cell) = spots.indices.firstOrNull { i -> spots[i]?.let { c in level.cats[i].at(it) } == true }

    fun fits(cat: Int, x: Int, y: Int): Boolean = level.cats[cat].at(Spot(turns[cat], x, y)).all { c ->
        c.x in 0 until level.w && c.y in 0 until level.h && c !in level.pots && catAt(c).let { it == null || it == cat }
    }

    /** Lays the cat down as it is turned now. When it does not fit it stays where it was. */
    fun place(cat: Int, x: Int, y: Int): Boolean = fits(cat, x, y).also { if (it) spots[cat] = Spot(turns[cat], x, y) }
    fun lift(cat: Int) { spots[cat] = null }
    /** A cat that is lying down gets up first, since it may not fit the other way round. */
    fun rotate(cat: Int) { lift(cat); turns[cat] = (turns[cat] + 1) % 4 }
    fun clear() = spots.fill(null)

    /** Puts one more cat where the room was cut for it, waking those in the way. Returns it, or null when all lie there. */
    fun hint(): Int? {
        val cat = level.cats.indices.firstOrNull { i -> spots[i]?.let { level.cats[i].at(it).toSet() } != level.cats[i].at(level.solution[i]).toSet() } ?: return null
        val s = level.solution[cat]
        level.cats[cat].at(s).mapNotNull(::catAt).toSet().forEach(::lift)
        turns[cat] = s.turn; spots[cat] = s
        return cat
    }
}
