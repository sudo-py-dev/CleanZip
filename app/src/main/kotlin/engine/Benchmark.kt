package com.cleanfolder.app.engine

import net.sf.sevenzipjbinding.IOutCreateCallback
import net.sf.sevenzipjbinding.IOutItemAllFormats
import net.sf.sevenzipjbinding.ISequentialInStream
import net.sf.sevenzipjbinding.SevenZip
import net.sf.sevenzipjbinding.SevenZipException
import net.sf.sevenzipjbinding.impl.OutItemFactory
import net.sf.sevenzipjbinding.util.ByteArrayStream
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

/** Bytes in one second. */
data class Speed(
    val compress: Long,
    val extract: Long,
) {
    /** One number for both. Twice as fast in both is twice as many. */
    val points get() = (sqrt(compress / MEGA * (extract / MEGA)) * 20).roundToInt()

    private companion object {
        const val MEGA = 1_000_000.0
    }
}

/** Looks at a [Benchmark] while it runs. */
interface Eyes {
    val isStopped: Boolean

    /** One moment was measured, in bytes a second. There are [Benchmark.RAYS] of them, half for each way. */
    fun onRay(speed: Long)
}

/** Makes a 7z in the memory and takes it apart, again and again for a few seconds. No file is written. */
class Benchmark(
    private val nanos: () -> Long = System::nanoTime,
    private val cores: Int = Runtime.getRuntime().availableProcessors(),
    private val sample: ByteArray = sample(),
) {
    /** Null when it was stopped. */
    fun run(eyes: Eyes): Speed? {
        val out = ByteArrayStream(sample.size * 2)
        val compress = speed(eyes) { onBytes -> make(out.apply { setSize(0) }, eyes, onBytes) } ?: return null
        val archive = out.bytes
        val extract = speed(eyes) { onBytes -> read(archive, eyes, onBytes) } ?: return null
        return Speed(compress, extract)
    }

    /** The first round is not counted, because the phone wakes up during it. */
    private fun speed(
        eyes: Eyes,
        round: ((Long) -> Unit) -> Unit,
    ): Long? {
        round {}
        val start = nanos()
        val rays = Rays(start, eyes)
        val rounds =
            generateSequence(0L) { it + 1 }
                .takeWhile { !eyes.isStopped }
                .onEach { before -> round { rays.reached(before * sample.size + it, nanos()) } }
                .map { it + 1 }
                .firstOrNull { nanos() - start >= LASTS } ?: return null
        val end = nanos()
        rays.reached(rounds * sample.size, end)
        return (rounds.toDouble() * sample.size * NANOS / (end - start)).toLong()
    }

    /** Cuts the time into even pieces, and tells how fast each of them was. */
    private class Rays(
        private val start: Long,
        private val eyes: Eyes,
    ) {
        private var told = 0 // why: the three grow with the time
        private var bytes = 0L
        private var time = start

        fun reached(
            all: Long,
            now: Long,
        ) {
            val due = ((now - start) / PIECE).coerceAtMost(RAYS / 2L).toInt()
            if (due <= told || all <= bytes) return
            val speed = ((all - bytes) * NANOS / (now - time)).toLong()
            repeat(due - told) { eyes.onRay(speed) }
            told = due
            bytes = all
            time = now
        }
    }

    private fun make(
        out: ByteArrayStream,
        eyes: Eyes,
        onBytes: (Long) -> Unit,
    ) = unlessStopped(eyes) {
        SevenZip.openOutArchive(Format.SEVEN_ZIP.engine).use { archive ->
            archive.set(Format.SEVEN_ZIP.engine, Level.NORMAL, isLocked = false, hidesNames = false, cores)
            archive.createArchive(out, 1, One(sample, eyes, onBytes))
        }
    }

    private fun read(
        archive: ByteArray,
        eyes: Eyes,
        onBytes: (Long) -> Unit,
    ) = unlessStopped(eyes) {
        SevenZip.openInArchive(null, ByteArrayStream(archive, false)).use { open ->
            var done = 0L // why: it comes in pieces
            open.extractSlow(0) { data ->
                if (eyes.isStopped) throw Enough()
                done += data.size
                onBytes(done)
                data.size
            }
        }
    }

    private fun unlessStopped(
        eyes: Eyes,
        work: () -> Unit,
    ) {
        if (eyes.isStopped) return
        try {
            work()
        } catch (_: SevenZipException) {
            if (!eyes.isStopped) throw Problem.NotMade()
        }
    }

    private class One(
        private val data: ByteArray,
        private val eyes: Eyes,
        private val onBytes: (Long) -> Unit,
    ) : IOutCreateCallback<IOutItemAllFormats> {
        override fun setTotal(total: Long) = Unit

        override fun setCompleted(done: Long) {
            if (eyes.isStopped) throw Enough()
            onBytes(done)
        }

        override fun setOperationResult(isGood: Boolean) = Unit

        override fun getItemInformation(
            index: Int,
            factory: OutItemFactory<IOutItemAllFormats>,
        ): IOutItemAllFormats = factory.createOutItem().apply { dataSize = data.size.toLong() }

        override fun getStream(index: Int): ISequentialInStream = ByteArrayStream(data, false)
    }

    companion object {
        /** How many moments are told in one run. */
        const val RAYS = 96

        private const val LASTS = 3_000_000_000L
        private const val PIECE = LASTS / (RAYS / 2)
        private const val NANOS = 1_000_000_000.0
        private const val SIZE = 8_000_000

        /** Always the same, so two phones can be compared: words again and again, and between them what nobody can guess. */
        fun sample(size: Int = SIZE): ByteArray {
            val random = Random(1)
            val words = List(2_000) { random.nextBytes(random.nextInt(3, 12)) }
            val all = ByteArrayOutputStream(size + 12)
            while (all.size() < size) {
                all.write(if (random.nextInt(8) == 0) random.nextBytes(8) else words[random.nextInt(words.size)])
            }
            return all.toByteArray().copyOf(size)
        }
    }
}
