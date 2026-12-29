package com.sanchit.metalens.metadata

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

/**
 * Pure Kotlin MP4/QuickTime atom injector that writes both QuickTime 'meta' (mdta keys/ilst)
 * and 'udta' metadata inside 'moov', while safely shifting stco/co64 chunk offsets when 'moov'
 * precedes 'mdat' and streaming large 'mdat' payloads without loading the full video into RAM.
 */
object VideoMetadataInjector {

    private data class AtomRef(
        val type: String,
        val start: Long,
        val size: Long,
        val headerSize: Int
    ) {
        val end: Long get() = start + size
    }

    fun injectVideoMetadata(
        videoFile: File,
        preset: MetaGlassesPreset = MetaExifInjector.selectedPreset,
        asQuickTimeBrand: Boolean = MetaExifInjector.exportVideoAsMov
    ): Boolean {
        val tempOut = File(videoFile.parentFile ?: File("."), "${videoFile.name}.tmp_meta")
        return try {
            val topAtoms = readTopLevelAtoms(videoFile)
            val moovRef = topAtoms.firstOrNull { it.type == "moov" } ?: return false

            val oldMoovBytes = readRange(videoFile, moovRef.start, moovRef.size.toInt())
            val moovChildren = parseChildAtoms(oldMoovBytes, moovRef.headerSize, oldMoovBytes.size)
                .filter { it.type != "meta" && it.type != "udta" }
                .map { oldMoovBytes.copyOfRange(it.start, it.end) }

            val now = Date()
            val metaAtom = buildQuickTimeMetaAtom(preset, now)
            val udtaAtom = buildUdtaAtom(preset)

            val newMoovChildrenRaw = moovChildren + metaAtom + udtaAtom
            val newMoovSize = 8 + newMoovChildrenRaw.sumOf { it.size }
            val deltaBytes = newMoovSize.toLong() - moovRef.size

            val patchedChildren = if (deltaBytes != 0L) {
                newMoovChildrenRaw.map { child ->
                    if (atomType(child) == "trak") {
                        patchTrakChunkOffsets(child, moovRef.end, deltaBytes)
                    } else {
                        child
                    }
                }
            } else {
                newMoovChildrenRaw
            }

            val newMoovBytes = wrapAtom("moov", patchedChildren)

            FileOutputStream(tempOut).use { out ->
                for (atom in topAtoms) {
                    when {
                        atom.type == "moov" -> {
                            out.write(newMoovBytes)
                        }
                        atom.type == "ftyp" && asQuickTimeBrand -> {
                            out.write(buildQuickTimeFtypAtom())
                        }
                        else -> {
                            copyRange(videoFile, atom.start, atom.size, out)
                        }
                    }
                }
            }

            if (videoFile.exists() && !videoFile.delete()) {
                tempOut.copyTo(videoFile, overwrite = true)
                tempOut.delete()
            } else if (!tempOut.renameTo(videoFile)) {
                tempOut.copyTo(videoFile, overwrite = true)
                tempOut.delete()
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            tempOut.delete()
            false
        }
    }

    fun buildQuickTimeMetaAtom(preset: MetaGlassesPreset, created: Date = Date()): ByteArray {
        // QuickTime 'hdlr' with subtype 'mdta' (26 bytes payload matching QuickTime File Format)
        val hdlrPayload = ByteArray(26)
        System.arraycopy("mdta".toByteArray(Charsets.ISO_8859_1), 0, hdlrPayload, 8, 4)
        val hdlrAtom = wrapAtom("hdlr", listOf(hdlrPayload))

        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val creationStamp = isoFormat.format(created)
        val uuid = UUID.randomUUID().toString().uppercase(Locale.US)
        val comment = "app=${preset.artist}&device=${preset.model}&id=$uuid;${preset.stellaPayload}"

        val entries = listOf(
            "com.apple.quicktime.copyright" to preset.artist,
            "com.apple.quicktime.comment" to comment,
            "com.apple.quicktime.model" to preset.model,
            "com.apple.quicktime.make" to preset.make,
            "com.apple.quicktime.software" to preset.software,
            "com.apple.quicktime.creationdate" to creationStamp
        )

        val keyEntries = entries.map { (key, _) ->
            val keyBytes = key.toByteArray(Charsets.UTF_8)
            val buf = ByteBuffer.allocate(8 + keyBytes.size).order(ByteOrder.BIG_ENDIAN)
            buf.putInt(8 + keyBytes.size)
            buf.put("mdta".toByteArray(Charsets.ISO_8859_1))
            buf.put(keyBytes)
            buf.array()
        }

        val keysHeader = ByteBuffer.allocate(8).order(ByteOrder.BIG_ENDIAN).apply {
            putInt(0) // version & flags
            putInt(entries.size)
        }.array()
        val keysAtom = wrapAtom("keys", listOf(keysHeader) + keyEntries)

        val ilstItems = entries.mapIndexed { index, (_, value) ->
            val valBytes = value.toByteArray(Charsets.UTF_8)
            val dataPayload = ByteBuffer.allocate(8 + valBytes.size).order(ByteOrder.BIG_ENDIAN).apply {
                putInt(1) // UTF-8 string
                putInt(0) // locale
                put(valBytes)
            }.array()
            val dataAtom = wrapAtom("data", listOf(dataPayload))
            val itemBuf = ByteBuffer.allocate(8 + dataAtom.size).order(ByteOrder.BIG_ENDIAN).apply {
                putInt(8 + dataAtom.size)
                putInt(index + 1) // 1-based index into keys
                put(dataAtom)
            }
            itemBuf.array()
        }
        val ilstAtom = wrapAtom("ilst", ilstItems)

        return wrapAtom("meta", listOf(hdlrAtom, keysAtom, ilstAtom))
    }

    fun buildUdtaAtom(preset: MetaGlassesPreset): ByteArray {
        val uuid = UUID.randomUUID().toString().uppercase(Locale.US)
        val comment = "app=${preset.artist}&device=${preset.model}&id=$uuid"
        val tags = listOf(
            byteArrayOf(0xA9.toByte(), 'c'.code.toByte(), 'm'.code.toByte(), 't'.code.toByte()) to comment,
            byteArrayOf(0xA9.toByte(), 'm'.code.toByte(), 'o'.code.toByte(), 'd'.code.toByte()) to preset.model,
            byteArrayOf(0xA9.toByte(), 'm'.code.toByte(), 'a'.code.toByte(), 'k'.code.toByte()) to preset.make,
            byteArrayOf(0xA9.toByte(), 's'.code.toByte(), 'w'.code.toByte(), 'r'.code.toByte()) to preset.software
        )

        val boxes = tags.map { (fourcc, text) ->
            val textBytes = text.toByteArray(Charsets.UTF_8)
            val dataPayload = ByteBuffer.allocate(8 + textBytes.size).order(ByteOrder.BIG_ENDIAN).apply {
                putInt(1) // UTF-8
                putInt(0)
                put(textBytes)
            }.array()
            val dataAtom = wrapAtom("data", listOf(dataPayload))
            ByteBuffer.allocate(8 + dataAtom.size).order(ByteOrder.BIG_ENDIAN).apply {
                putInt(8 + dataAtom.size)
                put(fourcc)
                put(dataAtom)
            }.array()
        }

        return wrapAtom("udta", boxes)
    }

    private fun buildQuickTimeFtypAtom(): ByteArray {
        val payload = ByteArrayOutputStream().apply {
            write("qt  ".toByteArray(Charsets.ISO_8859_1))
            write(byteArrayOf(0, 0, 2, 0))
            write("qt  ".toByteArray(Charsets.ISO_8859_1))
        }.toByteArray()
        return wrapAtom("ftyp", listOf(payload))
    }

    private data class ChildRef(val type: String, val start: Int, val end: Int, val headerSize: Int)

    private fun patchTrakChunkOffsets(trakBytes: ByteArray, oldMoovEnd: Long, deltaBytes: Long): ByteArray {
        return patchContainerRecursive(trakBytes, oldMoovEnd, deltaBytes)
    }

    private fun patchContainerRecursive(atomBytes: ByteArray, oldMoovEnd: Long, deltaBytes: Long): ByteArray {
        val type = atomType(atomBytes)
        if (type == "stco") {
            return patchStco(atomBytes, oldMoovEnd, deltaBytes)
        }
        if (type == "co64") {
            return patchCo64(atomBytes, oldMoovEnd, deltaBytes)
        }
        if (type != "trak" && type != "mdia" && type != "minf" && type != "stbl") {
            return atomBytes
        }

        val headerSize = if (ByteBuffer.wrap(atomBytes, 0, 4).order(ByteOrder.BIG_ENDIAN).int == 1) 16 else 8
        val children = parseChildAtoms(atomBytes, headerSize, atomBytes.size)
        val patchedChildren = children.map { child ->
            patchContainerRecursive(atomBytes.copyOfRange(child.start, child.end), oldMoovEnd, deltaBytes)
        }
        return wrapAtom(type, patchedChildren)
    }

    private fun patchStco(stco: ByteArray, oldMoovEnd: Long, deltaBytes: Long): ByteArray {
        if (stco.size < 16) return stco
        val out = stco.copyOf()
        val buf = ByteBuffer.wrap(out).order(ByteOrder.BIG_ENDIAN)
        val count = buf.getInt(12)
        var pos = 16
        for (i in 0 until count) {
            if (pos + 4 > out.size) break
            val offset = buf.getInt(pos).toLong() and 0xFFFFFFFFL
            if (offset >= oldMoovEnd) {
                buf.putInt(pos, (offset + deltaBytes).toInt())
            }
            pos += 4
        }
        return out
    }

    private fun patchCo64(co64: ByteArray, oldMoovEnd: Long, deltaBytes: Long): ByteArray {
        if (co64.size < 16) return co64
        val out = co64.copyOf()
        val buf = ByteBuffer.wrap(out).order(ByteOrder.BIG_ENDIAN)
        val count = buf.getInt(12)
        var pos = 16
        for (i in 0 until count) {
            if (pos + 8 > out.size) break
            val offset = buf.getLong(pos)
            if (offset >= oldMoovEnd) {
                buf.putLong(pos, offset + deltaBytes)
            }
            pos += 8
        }
        return out
    }

    private fun readTopLevelAtoms(file: File): List<AtomRef> {
        val atoms = mutableListOf<AtomRef>()
        RandomAccessFile(file, "r").use { raf ->
            val len = raf.length()
            val header = ByteArray(16)
            var pos = 0L
            while (pos + 8 <= len) {
                raf.seek(pos)
                val read = raf.read(header, 0, 8)
                if (read < 8) break
                val rawSize = ByteBuffer.wrap(header, 0, 4).order(ByteOrder.BIG_ENDIAN).int.toLong() and 0xFFFFFFFFL
                val type = String(header, 4, 4, Charsets.ISO_8859_1)
                var headerSize = 8
                val size: Long = when (rawSize) {
                    1L -> {
                        if (pos + 16 > len) break
                        raf.readFully(header, 8, 8)
                        headerSize = 16
                        ByteBuffer.wrap(header, 8, 8).order(ByteOrder.BIG_ENDIAN).long
                    }
                    0L -> len - pos
                    else -> rawSize
                }
                if (size < headerSize || pos + size > len) break
                atoms.add(AtomRef(type, pos, size, headerSize))
                pos += size
            }
        }
        return atoms
    }

    private fun parseChildAtoms(data: ByteArray, start: Int, end: Int): List<ChildRef> {
        val out = mutableListOf<ChildRef>()
        val buf = ByteBuffer.wrap(data).order(ByteOrder.BIG_ENDIAN)
        var pos = start
        while (pos + 8 <= end) {
            val rawSize = buf.getInt(pos).toLong() and 0xFFFFFFFFL
            val type = String(data, pos + 4, 4, Charsets.ISO_8859_1)
            var headerSize = 8
            val size = when (rawSize) {
                1L -> {
                    if (pos + 16 > end) break
                    headerSize = 16
                    buf.getLong(pos + 8)
                }
                0L -> (end - pos).toLong()
                else -> rawSize
            }
            if (size < headerSize || pos + size > end) break
            out.add(ChildRef(type, pos, (pos + size).toInt(), headerSize))
            pos += size.toInt()
        }
        return out
    }

    private fun readRange(file: File, offset: Long, length: Int): ByteArray {
        val bytes = ByteArray(length)
        RandomAccessFile(file, "r").use { raf ->
            raf.seek(offset)
            raf.readFully(bytes)
        }
        return bytes
    }

    private fun copyRange(file: File, offset: Long, length: Long, out: FileOutputStream) {
        val buffer = ByteArray(65536)
        FileInputStream(file).use { fis ->
            var remainingSkip = offset
            while (remainingSkip > 0) {
                val skipped = fis.skip(remainingSkip)
                if (skipped <= 0) break
                remainingSkip -= skipped
            }
            var remaining = length
            while (remaining > 0) {
                val toRead = minOf(buffer.size.toLong(), remaining).toInt()
                val read = fis.read(buffer, 0, toRead)
                if (read <= 0) break
                out.write(buffer, 0, read)
                remaining -= read
            }
        }
    }

    private fun atomType(bytes: ByteArray): String =
        if (bytes.size >= 8) String(bytes, 4, 4, Charsets.ISO_8859_1) else ""

    private fun wrapAtom(type: String, parts: List<ByteArray>): ByteArray {
        val payloadSize = parts.sumOf { it.size }
        val totalSize = 8 + payloadSize
        val out = ByteArray(totalSize)
        ByteBuffer.wrap(out, 0, 4).order(ByteOrder.BIG_ENDIAN).putInt(totalSize)
        System.arraycopy(type.toByteArray(Charsets.ISO_8859_1), 0, out, 4, 4)
        var offset = 8
        for (part in parts) {
            System.arraycopy(part, 0, out, offset, part.size)
            offset += part.size
        }
        return out
    }
}
