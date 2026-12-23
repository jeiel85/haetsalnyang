package com.jeiel85.haetsalnyang.core

import kotlin.random.Random

data class Cell(val x: Int, val y: Int)

/** Where a cat lies: quarter turns clockwise, then the top left corner of its box in the sunny spot. */
data class Spot(val turn: Int, val x: Int, val y: Int)

/** A cat as long as its [body], listed from head to tail with its box starting at 0,0. */
class Cat(val body: List<Cell>, val coat: Int) {
    fun turned(turn: Int): List<Cell> {
        var b = body
        repeat(turn.mod(4)) { val h = b.maxOf { it.y }; b = b.map { Cell(h - it.y, it.x) } }
        return b
    }
    fun at(s: Spot) = turned(s.turn).map { Cell(it.x + s.x, it.y + s.y) }
}

/**
 * A sunny spot and the cats that fill it. It is made by cutting the spot into cats, so it can always be solved,
 * and [number] is the random seed, so everyone gets the same rooms.
 */
class Level(val number: Int) {
    val w: Int
    val h: Int
    val pots: Set<Cell>
    val cats: List<Cat>
    val solution: List<Spot>
    val start: List<Int>

    init {
        val random = Random(number * 7919L)
        // Every fifth room is a small one, to breathe.
        val step = if (number > 10 && number % 5 == 0) 5 else (number - 1).coerceAtMost(ROOMS.lastIndex + number % 3 - 2)
        val (rw, rh, potCount) = ROOMS[step.coerceIn(0, ROOMS.lastIndex)]
        w = rw; h = rh
        var found: Pair<Set<Cell>, List<List<Cell>>>? = null
        while (found == null) {
            val all = (0 until w * h).map { Cell(it % w, it / w) }
            val p = all.shuffled(random).take(potCount).toSet()
            found = cut(all.toSet() - p, random)?.let { p to it }
        }
        pots = found.first
        val coats = (0 until COATS).shuffled(random)
        val placed = found.second.shuffled(random).mapIndexed { i, path ->
            val x = path.minOf { it.x }; val y = path.minOf { it.y }
            Cat(path.map { Cell(it.x - x, it.y - y) }, coats[i % COATS]) to Spot(0, x, y)
        }
        cats = placed.map { it.first }; solution = placed.map { it.second }
        start = cats.map { random.nextInt(4) }
    }

    private fun cut(room: Set<Cell>, random: Random): List<List<Cell>>? {
        val free = room.toMutableSet()
        fun near(c: Cell) = listOf(Cell(c.x + 1, c.y), Cell(c.x - 1, c.y), Cell(c.x, c.y + 1), Cell(c.x, c.y - 1)).filter { it in free }
        // Corners first: whatever has the fewest ways out would otherwise be left over.
        fun tightest(cells: Collection<Cell>) = cells.shuffled(random).minByOrNull { near(it).size }
        val out = mutableListOf<List<Cell>>()
        while (free.isNotEmpty()) {
            val path = mutableListOf(tightest(free)!!); free -= path[0]
            val length = random.nextInt(3, LONGEST + 1)
            while (path.size < length) {
                val ways = near(path.last())
                val next = (if (random.nextInt(3) == 0) ways.randomOrNull(random) else tightest(ways)) ?: break
                path += next; free -= next
            }
            if (path.size < 3) return null
            out += if (random.nextBoolean()) path else path.reversed()
        }
        return out
    }

    companion object {
        const val LONGEST = 5
        const val COATS = 8
        private val ROOMS = listOf(
            Triple(3, 3, 0), Triple(4, 3, 0), Triple(4, 4, 1), Triple(4, 4, 0), Triple(4, 5, 2), Triple(4, 5, 0), Triple(5, 5, 3), Triple(5, 5, 1),
            Triple(5, 5, 0), Triple(5, 6, 3), Triple(5, 6, 1), Triple(5, 6, 0), Triple(6, 6, 4), Triple(6, 6, 2), Triple(6, 6, 0), Triple(6, 7, 4), Triple(6, 7, 2), Triple(6, 7, 0),
        )
    }
}
