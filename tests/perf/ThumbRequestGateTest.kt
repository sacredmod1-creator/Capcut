// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor

import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

fun main() {
    val gate = ThumbRequestGate(maxPending = 2, retryMs = 100, maxFailed = 2)
    check(gate.tryStart("a", 0)); check(!gate.tryStart("a", 0))
    check(gate.tryStart("b", 0)); check(!gate.tryStart("c", 0))
    gate.finish("a", false, 10)
    check(!gate.tryStart("a", 109)); check(gate.tryStart("c", 11))
    gate.finish("c", true, 12); check(gate.tryStart("a", 110))
    gate.finish("a", true, 110); check(gate.tryStart("a", 111))
    gate.finish("a", false, 120); gate.finish("b", false, 120)
    check(gate.tryStart("c", 121)); gate.finish("c", false, 121)
    check(gate.tryStart("a", 122)) // oldest failed key evicted
    val race = ThumbRequestGate(maxPending = 4)
    val start = CountDownLatch(1); val count = AtomicInteger()
    val workers = (1..50).map { i -> thread {
        start.await()
        if (race.tryStart("clip-${i}", 0)) count.incrementAndGet()
    }}
    start.countDown(); workers.forEach { it.join() }
    check(count.get() == 4)
    println("PASS thumbnail work gate: dedup, queue bound, retry delay, eviction and concurrent admission")
}
