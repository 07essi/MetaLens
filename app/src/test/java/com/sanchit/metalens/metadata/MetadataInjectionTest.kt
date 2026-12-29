package com.sanchit.metalens.metadata

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

class MetadataInjectionTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun buildXmpPacket_containsOakleyMetaVanguardFields() {
        val packet = XmpInjector.buildXmpPacket(
            preset = MetaGlassesPresets.OAKLEY_META_VANGUARD,
            width = 3024,
            height = 4032
        )

        assertTrue(packet.contains("meta:DeviceModel=\"Oakley Meta Vanguard\""))
        assertTrue(packet.contains("meta:AttributionTag=\"made_with_meta_oakley\""))
        assertTrue(packet.contains("meta:CompanionApp=\"com.facebook.stella\""))
        assertTrue(packet.contains("tiff:Make=\"Meta AI\""))
        assertTrue(packet.contains("tiff:Model=\"Oakley Meta Vanguard\""))
        assertTrue(packet.contains("photoshop:Source=\"Oakley Meta Vanguard Smart Glasses\""))
        assertTrue(packet.contains("stella:capture_origin=\"wearable_camera\""))
    }

    @Test
    fun injectXmpIntoJpegBytes_preservesExifAndReplacesOldXmp() {
        val exifPayload = "Exif\u0000\u0000MM\u0000*\u0000\u0000\u0000\u0008".toByteArray(Charsets.ISO_8859_1)
        val oldXmpPayload = "http://ns.adobe.com/xap/1.0/\u0000<old/>".toByteArray(Charsets.ISO_8859_1)

        val jpeg = ByteArrayOutputStream().apply {
            write(byteArrayOf(0xFF.toByte(), 0xD8.toByte())) // SOI
            write(app1Segment(exifPayload))
            write(app1Segment(oldXmpPayload))
            write(byteArrayOf(0xFF.toByte(), 0xDA.toByte(), 0x00, 0x04, 0x00, 0x00)) // SOS
            write(byteArrayOf(0x11, 0x22, 0xFF.toByte(), 0xD9.toByte())) // entropy + EOI
        }.toByteArray()

        val packet = XmpInjector.buildXmpPacket(MetaGlassesPresets.OAKLEY_META_VANGUARD, 3024, 4032)
        val updated = XmpInjector.injectXmpIntoJpegBytes(jpeg, packet)
        val updatedStr = String(updated, Charsets.UTF_8)

        assertEquals(0xFF, updated[0].toInt() and 0xFF)
        assertEquals(0xD8, updated[1].toInt() and 0xFF)
        assertTrue(updatedStr.contains("Exif"))
        assertTrue(updatedStr.contains("Oakley Meta Vanguard"))
        assertTrue(!updatedStr.contains("<old/>"))
        assertEquals(0xFF, updated[updated.size - 2].toInt() and 0xFF)
        assertEquals(0xD9, updated[updated.size - 1].toInt() and 0xFF)
    }

    @Test
    fun injectVideoMetadata_moovAfterMdat_addsMetaAndUdtaWithoutShiftingStco() {
        val ftyp = box("ftyp", "isom\u0000\u0000\u0200\u0000isom".toByteArray(Charsets.ISO_8859_1))
        val mdat = box("mdat", ByteArray(64))
        val originalOffset = ftyp.size + 8
        val stco = fullBox("stco", 0, ByteBuffer.allocate(8).order(ByteOrder.BIG_ENDIAN).putInt(1).putInt(originalOffset).array())
        val stbl = box("stbl", stco)
        val minf = box("minf", stbl)
        val mdia = box("mdia", minf)
        val trak = box("trak", mdia)
        val mvhd = fullBox("mvhd", 0, ByteArray(96))
        val moov = box("moov", mvhd, trak)

        val videoFile = tempFolder.newFile("after.mp4")
        videoFile.writeBytes(ftyp + mdat + moov)

        val ok = VideoMetadataInjector.injectVideoMetadata(
            videoFile = videoFile,
            preset = MetaGlassesPresets.OAKLEY_META_VANGUARD,
            asQuickTimeBrand = false
        )
        assertTrue(ok)

        val result = videoFile.readBytes()
        val resultText = String(result, Charsets.UTF_8)
        assertTrue(resultText.contains("com.apple.quicktime.model"))
        assertTrue(resultText.contains("Oakley Meta Vanguard"))
        assertTrue(resultText.contains("Oakley | Meta"))
        assertEquals(originalOffset, readFirstStcoOffset(result))
    }

    @Test
    fun injectVideoMetadata_moovBeforeMdat_shiftsStcoAndCo64OffsetsAccurately() {
        val ftyp = box("ftyp", "isom\u0000\u0000\u0200\u0000isom".toByteArray(Charsets.ISO_8859_1))
        val mvhd = fullBox("mvhd", 0, ByteArray(96))
        val stco = fullBox("stco", 0, ByteBuffer.allocate(8).order(ByteOrder.BIG_ENDIAN).putInt(1).putInt(0).array())
        val co64 = fullBox("co64", 0, ByteBuffer.allocate(12).order(ByteOrder.BIG_ENDIAN).putInt(1).putLong(0L).array())
        val stbl = box("stbl", stco, co64)
        val minf = box("minf", stbl)
        val mdia = box("mdia", minf)
        val trak = box("trak", mdia)
        val oldMoovPlaceholder = box("moov", mvhd, trak)
        val oldMdatStart = ftyp.size + oldMoovPlaceholder.size + 8

        // Rebuild moov with real mdat sample offset pointing right after old moov
        val stcoReal = fullBox("stco", 0, ByteBuffer.allocate(8).order(ByteOrder.BIG_ENDIAN).putInt(1).putInt(oldMdatStart).array())
        val co64Real = fullBox("co64", 0, ByteBuffer.allocate(12).order(ByteOrder.BIG_ENDIAN).putInt(1).putLong(oldMdatStart.toLong()).array())
        val moovReal = box("moov", mvhd, box("trak", box("mdia", box("minf", box("stbl", stcoReal, co64Real)))))
        val mdat = box("mdat", ByteArray(64))

        val videoFile = tempFolder.newFile("faststart.mov")
        videoFile.writeBytes(ftyp + moovReal + mdat)

        val ok = VideoMetadataInjector.injectVideoMetadata(
            videoFile = videoFile,
            preset = MetaGlassesPresets.OAKLEY_META_VANGUARD,
            asQuickTimeBrand = true
        )
        assertTrue(ok)

        val result = videoFile.readBytes()
        val mdatBoxOffset = findBoxOffset(result, "mdat")
        val expectedSampleOffset = mdatBoxOffset + 8
        assertEquals(expectedSampleOffset, readFirstStcoOffset(result))
        assertEquals(expectedSampleOffset.toLong(), readFirstCo64Offset(result))
        assertTrue(String(result, 0, 16, Charsets.ISO_8859_1).contains("qt  "))
    }

    private fun app1Segment(payload: ByteArray): ByteArray {
        val len = 2 + payload.size
        return byteArrayOf(
            0xFF.toByte(),
            0xE1.toByte(),
            ((len ushr 8) and 0xFF).toByte(),
            (len and 0xFF).toByte()
        ) + payload
    }

    private fun box(type: String, vararg parts: ByteArray): ByteArray {
        val total = 8 + parts.sumOf { it.size }
        val buf = ByteBuffer.allocate(total).order(ByteOrder.BIG_ENDIAN)
        buf.putInt(total)
        buf.put(type.toByteArray(Charsets.ISO_8859_1))
        parts.forEach { buf.put(it) }
        return buf.array()
    }

    private fun fullBox(type: String, versionFlags: Int, payload: ByteArray): ByteArray {
        val vf = ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(versionFlags).array()
        return box(type, vf, payload)
    }

    private fun findBoxOffset(bytes: ByteArray, target: String): Int {
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)
        var pos = 0
        while (pos + 8 <= bytes.size) {
            val size = buf.getInt(pos)
            val type = String(bytes, pos + 4, 4, Charsets.ISO_8859_1)
            if (type == target) return pos
            if (size <= 8) break
            pos += size
        }
        return -1
    }

    private fun readFirstStcoOffset(bytes: ByteArray): Int {
        val idx = indexOfAscii(bytes, "stco")
        return ByteBuffer.wrap(bytes, idx + 12, 4).order(ByteOrder.BIG_ENDIAN).int
    }

    private fun readFirstCo64Offset(bytes: ByteArray): Long {
        val idx = indexOfAscii(bytes, "co64")
        return ByteBuffer.wrap(bytes, idx + 12, 8).order(ByteOrder.BIG_ENDIAN).long
    }

    private fun indexOfAscii(bytes: ByteArray, needle: String): Int {
        val n = needle.toByteArray(Charsets.ISO_8859_1)
        for (i in 0..bytes.size - n.size) {
            var match = true
            for (j in n.indices) {
                if (bytes[i + j] != n[j]) {
                    match = false
                    break
                }
            }
            if (match) return i
        }
        return -1
    }
}
