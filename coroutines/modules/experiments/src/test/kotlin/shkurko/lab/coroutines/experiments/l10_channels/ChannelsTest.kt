package shkurko.lab.coroutines.experiments.l10_channels

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.toList
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ChannelsTest {

    @Test
    fun pipelineSquaresNumbersAndClosesAtTheEnd() = runTest {
        assertEquals(listOf(1, 4, 9, 16), squares(numbers(4)).toList())
    }

    @Test
    fun fanOutGivesEveryItemToExactlyOneWorker() = runTest {
        val seen = mutableListOf<Pair<Int, Int>>()

        fanOut(numbers(9), workers = 3) { worker, item ->
            delay(100)
            seen += worker to item
        }

        assertEquals((1..9).toList(), seen.map { it.second }.sorted())
        assertEquals(setOf(0, 1, 2), seen.map { it.first }.toSet(), "работали все трое")
    }

    // Тесты-исследования: как ведут себя буферы каналов.

    @Test
    fun rendezvousSendWaitsForReceiver() = runTest {
        val channel = Channel<Int>()
        val sender = launch { channel.send(1) }
        runCurrent()

        assertFalse(sender.isCompleted, "без буфера send ждёт, пока кто-то возьмёт")
        channel.receive()
        runCurrent()
        assertTrue(sender.isCompleted)
    }

    @Test
    fun bufferedSendWaitsOnlyWhenBufferIsFull() = runTest {
        val channel = Channel<Int>(capacity = 3)
        var sent = 0
        launch {
            repeat(5) {
                channel.send(it)
                sent++
            }
        }
        runCurrent()

        assertEquals(3, sent)
        channel.cancel()
    }

    @Test
    fun conflatedKeepsOnlyLatestValue() = runTest {
        val channel = Channel<Int>(Channel.CONFLATED)
        repeat(5) { channel.send(it) }

        assertEquals(4, channel.receive())
    }
}
