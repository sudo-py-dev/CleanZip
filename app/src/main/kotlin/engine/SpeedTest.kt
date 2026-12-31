package com.cleanzip.app.engine

import net.sf.sevenzipjbinding.IOutCreateCallback
import net.sf.sevenzipjbinding.IOutItemAllFormats
import net.sf.sevenzipjbinding.ISequentialInStream
import net.sf.sevenzipjbinding.SevenZip
import net.sf.sevenzipjbinding.SevenZipException
import net.sf.sevenzipjbinding.impl.OutItemFactory
import net.sf.sevenzipjbinding.util.ByteArrayStream
import java.io.ByteArrayOutputStream
import kotlin.random.Random

/** Bytes in one second. */
class Speed(
    val compress: Long,
    val extract: Long,
)

/** Makes a 7z in the memory and takes it apart, again and again for a few seconds. No file is written. */
class SpeedTest(
    private val nanos: () -> Long = System::nanoTime,
    private val cores: Int = Runtime.getRuntime().availableProcessors(),
    private val sample: ByteArray = sample(),
) {
    /** Null when it was stopped. */
    fun run(progress: Progress): Speed? {
        val out = ByteArrayStream(sample.size * 2)
        val compress = speed(Stretch(progress, 0f, 0.5f)) { make(out.apply { setSize(0) }, it) } ?: return null
        val archive = out.bytes
        val extract = speed(Stretch(progress, 0.5f, 1f)) { read(archive, it) } ?: return null
        return Speed(compress, extract)
    }

    /** The first round is not counted, because the phone wakes up during it. */
    private fun speed(
        progress: Progress,
        round: (Progress) -> Unit,
    ): Long? {
        round(Still(progress))
        val start = nanos()
        val rounds =
            generateSequence(1) { it + 1 }
                .takeWhile { !progress.isStopped }
                .onEach {
                    round(Still(progress))
                    progress.onProgress(((nanos() - start).toFloat() / LASTS).coerceAtMost(1f), 0)
                }.firstOrNull { nanos() - start >= LASTS } ?: return null
        return (rounds.toDouble() * sample.size * NANOS / (nanos() - start)).toLong()
    }

    /** Can be stopped, but one round is too short to tell. */
    private class Still(
        private val whole: Progress,
    ) : Progress {
        override val isStopped get() = whole.isStopped

        override fun onProgress(
            part: Float,
            reached: Int,
        ) = Unit
    }

    private fun make(
        out: ByteArrayStream,
        progress: Progress,
    ) = unlessStopped(progress) {
        SevenZip.openOutArchive(Format.SEVEN_ZIP.engine).use { archive ->
            archive.set(Format.SEVEN_ZIP, Level.NORMAL, isLocked = false, hidesNames = false, cores)
            archive.createArchive(out, 1, One(sample, progress))
        }
    }

    private fun read(
        archive: ByteArray,
        progress: Progress,
    ) = unlessStopped(progress) {
        SevenZip.openInArchive(null, ByteArrayStream(archive, false)).use { open ->
            open.extractSlow(0) { data -> if (progress.isStopped) throw Enough() else data.size }
        }
    }

    private fun unlessStopped(
        progress: Progress,
        work: () -> Unit,
    ) {
        if (progress.isStopped) return
        try {
            work()
        } catch (_: SevenZipException) {
            if (!progress.isStopped) throw Problem.NotMade()
        }
    }

    private class One(
        private val data: ByteArray,
        private val progress: Progress,
    ) : IOutCreateCallback<IOutItemAllFormats> {
        override fun setTotal(total: Long) = Unit

        override fun setCompleted(done: Long) {
            if (progress.isStopped) throw Enough()
        }

        override fun setOperationResult(isGood: Boolean) = Unit

        override fun getItemInformation(
            index: Int,
            factory: OutItemFactory<IOutItemAllFormats>,
        ): IOutItemAllFormats = factory.createOutItem().apply { dataSize = data.size.toLong() }

        override fun getStream(index: Int): ISequentialInStream = ByteArrayStream(data, false)
    }

    companion object {
        private const val LASTS = 3_000_000_000L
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
