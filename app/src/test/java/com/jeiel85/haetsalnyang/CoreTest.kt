package com.jeiel85.haetsalnyang

import com.jeiel85.haetsalnyang.core.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class CoreTest {
    @Test fun `every room is filled exactly by its cats`() = (1..200).forEach { n ->
        val l = Level(n)
        val covered = l.cats.indices.flatMap { l.cats[it].at(l.solution[it]) }
        assertEquals("room $n overlaps", covered.size, covered.toSet().size)
        assertEquals("room $n", (0 until l.w * l.h).map { Cell(it % l.w, it / l.w) }.toSet() - l.pots, covered.toSet())
        for (c in l.cats) {
            assertTrue(c.body.size in 3..Level.LONGEST)
            c.body.zipWithNext { a, b -> assertEquals("a cat is one piece", 1, abs(a.x - b.x) + abs(a.y - b.y)) }
        }
    }

    @Test fun `the same number gives the same room`() {
        val a = Level(37); val b = Level(37)
        assertEquals(a.cats.map { it.body }, b.cats.map { it.body }); assertEquals(a.pots, b.pots); assertEquals(a.start, b.start)
    }

    @Test fun `four turns bring a cat back and keep its box at the corner`() = Level(12).cats.forEach { c ->
        assertEquals(c.body, c.turned(4))
        for (t in 0..3) { assertEquals(0, c.turned(t).minOf { it.x }); assertEquals(0, c.turned(t).minOf { it.y }) }
    }

    @Test fun `cats do not lie on each other, on pots or in the shade`() {
        val l = Level(7); val nap = Nap(l)
        assertNotNull(nap.hint())
        val lying = l.cats.indices.first { nap.spot(it) != null }; val other = l.cats.indices.first { it != lying }
        val s = nap.spot(lying)!!
        for (x in -2..l.w) for (y in -2..l.h) {
            val cells = l.cats[other].at(Spot(nap.turn(other), x, y))
            val free = cells.all { it.x in 0 until l.w && it.y in 0 until l.h && it !in l.pots && it !in l.cats[lying].at(s) }
            assertEquals(free, nap.fits(other, x, y))
        }
        assertFalse(nap.place(other, -3, 0)); assertNull(nap.spot(other))
    }

    @Test fun `hints finish the room from any mess`() = (1..60).forEach { n ->
        val l = Level(n); val nap = Nap(l); val r = Random(n)
        repeat(60) { val c = r.nextInt(l.cats.size); if (r.nextBoolean()) nap.rotate(c); nap.place(c, r.nextInt(l.w), r.nextInt(l.h)) }
        repeat(l.cats.size) { nap.hint() }
        assertTrue("room $n", nap.done); assertNull(nap.hint())
    }

    @Test fun `a nap comes back from its log and a broken log is harmless`() {
        val l = Level(9); val nap = Nap(l); nap.hint(); nap.hint(); nap.rotate(l.cats.lastIndex)
        val back = Nap(l, nap.log)
        for (i in l.cats.indices) { assertEquals(nap.spot(i), back.spot(i)); assertEquals(nap.turn(i), back.turn(i)) }
        for (bad in listOf("", "x", "9,9,9 ".repeat(l.cats.size).trim(), "1,2")) assertFalse(Nap(l, bad).done)
    }
}
