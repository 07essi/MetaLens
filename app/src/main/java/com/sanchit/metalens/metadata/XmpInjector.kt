package com.sanchit.metalens.metadata

import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Pure Kotlin JPEG XMP APP1 packet builder and injector.
 * Embeds Meta AI / Stella wearable namespaces alongside EXIF metadata.
 */
object XmpInjector {

    private const val XMP_HEADER = "http://ns.adobe.com/xap/1.0/\u0000"

    fun buildXmpPacket(
        preset: MetaGlassesPreset,
        width: Int,
        height: Int,
        captureType: String = "photo",
        captureDate: Date = Date()
    ): String {
        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val isoTimestamp = isoFormat.format(captureDate)
        val deviceType = preset.hardwareCode.split(" ").lastOrNull() ?: preset.bodySerial

        val model = escapeXml(preset.model)
        val make = escapeXml(preset.make)
        val software = escapeXml(preset.software)
        val firmware = escapeXml(preset.firmware)
        val hardwareCode = escapeXml(preset.hardwareCode)
        val captureSource = escapeXml(preset.captureSource)
        val socialTag = escapeXml(preset.socialTag)
        val socialAttr = escapeXml(preset.socialAttribution)
        val artist = escapeXml(preset.artist)
        val source = escapeXml(preset.photoshopSource)
        val stellaPayload = escapeXml(preset.stellaPayload)

        return buildString {
            append("<?xpacket begin=\"\uFEFF\" id=\"W5M0MpCehiHzreSzNTczkc9d\"?>\n")
            append("<x:xmpmeta xmlns:x=\"adobe:ns:meta/\" x:xmptk=\"Adobe XMP Core 5.1.0-jc003\">\n")
            append(" <rdf:RDF xmlns:rdf=\"http://www.w3.org/1999/02/22-rdf-syntax-ns#\">\n")
            append("  <rdf:Description rdf:about=\"\"\n")
            append("    xmlns:meta=\"http://ns.facebook.com/meta/1.0/\"\n")
            append("    xmlns:stella=\"http://ns.facebook.com/stella/1.0/\"\n")
            append("    xmlns:facebook=\"http://ns.facebook.com/1.0/\"\n")
            append("    xmlns:xmp=\"http://ns.adobe.com/xap/1.0/\"\n")
            append("    xmlns:tiff=\"http://ns.adobe.com/tiff/1.0/\"\n")
            append("    xmlns:exif=\"http://ns.adobe.com/exif/1.0/\"\n")
            append("    xmlns:dc=\"http://purl.org/dc/elements/1.1/\"\n")
            append("    xmlns:photoshop=\"http://ns.adobe.com/photoshop/1.0/\"\n")
            append("    meta:DeviceModel=\"$model\"\n")
            append("    meta:DeviceType=\"${escapeXml(deviceType)}\"\n")
            append("    meta:HardwareCode=\"$hardwareCode\"\n")
            append("    meta:Software=\"$software\"\n")
            append("    meta:Firmware=\"$firmware\"\n")
            append("    meta:CaptureSource=\"$captureSource\"\n")
            append("    meta:CaptureType=\"${escapeXml(captureType)}\"\n")
            append("    meta:MediaOrigin=\"stella\"\n")
            append("    meta:AttributionTag=\"$socialTag\"\n")
            append("    meta:SocialAttribution=\"$socialAttr\"\n")
            append("    meta:CompanionApp=\"com.facebook.stella\"\n")
            append("    meta:SocialTag=\"$socialTag\"\n")
            append("    meta:ImageWidth=\"$width\"\n")
            append("    meta:ImageHeight=\"$height\"\n")
            append("    stella:device_model=\"$model\"\n")
            append("    stella:device_code=\"${escapeXml(deviceType)}\"\n")
            append("    stella:app_version=\"171.0.0.38.109\"\n")
            append("    stella:media_type=\"${escapeXml(captureType)}\"\n")
            append("    stella:social_tag=\"$socialTag\"\n")
            append("    stella:capture_origin=\"wearable_camera\"\n")
            append("    facebook:media_origin=\"stella\"\n")
            append("    xmp:CreatorTool=\"$software\"\n")
            append("    xmp:CreateDate=\"$isoTimestamp\"\n")
            append("    xmp:ModifyDate=\"$isoTimestamp\"\n")
            append("    tiff:Make=\"$make\"\n")
            append("    tiff:Model=\"$model\"\n")
            append("    tiff:ImageWidth=\"$width\"\n")
            append("    tiff:ImageLength=\"$height\"\n")
            append("    photoshop:Credit=\"$artist\"\n")
            append("    photoshop:Source=\"$source\"\n")
            append("    dc:description=\"$stellaPayload\"\n")
            append("    dc:creator=\"$artist\"\n")
            append("    dc:rights=\"Captured with $source\">\n")
            append("  </rdf:Description>\n")
            append(" </rdf:RDF>\n")
            append("</x:xmpmeta>\n")
            append("<?xpacket end=\"w\"?>")
        }
    }

    fun injectXmpIntoJpegBytes(jpegBytes: ByteArray, xmpPacket: String): ByteArray {
        require(jpegBytes.size >= 4 && (jpegBytes[0].toInt() and 0xFF) == 0xFF && (jpegBytes[1].toInt() and 0xFF) == 0xD8) {
            "Invalid JPEG stream: missing SOI marker"
        }

        val headerBytes = XMP_HEADER.toByteArray(Charsets.ISO_8859_1)
        val xmpBytes = xmpPacket.toByteArray(Charsets.UTF_8)
        val segmentLength = 2 + headerBytes.size + xmpBytes.size
        require(segmentLength <= 0xFFFF) { "XMP packet exceeds 64KB JPEG APP1 limit" }

        val xmpApp1 = ByteArray(2 + segmentLength).apply {
            this[0] = 0xFF.toByte()
            this[1] = 0xE1.toByte()
            this[2] = ((segmentLength ushr 8) and 0xFF).toByte()
            this[3] = (segmentLength and 0xFF).toByte()
            System.arraycopy(headerBytes, 0, this, 4, headerBytes.size)
            System.arraycopy(xmpBytes, 0, this, 4 + headerBytes.size, xmpBytes.size)
        }

        var exifSegment: ByteArray? = null
        val otherSegments = mutableListOf<ByteArray>()
        var pos = 2

        while (pos + 4 <= jpegBytes.size && (jpegBytes[pos].toInt() and 0xFF) == 0xFF) {
            val marker = jpegBytes[pos + 1].toInt() and 0xFF
            if (marker == 0xDA || marker == 0xD9) {
                break // SOS or EOI reached
            }
            if (marker == 0xD8 || marker in 0xD0..0xD7 || marker == 0x01) {
                pos += 2
                continue
            }
            val segLen = ((jpegBytes[pos + 2].toInt() and 0xFF) shl 8) or (jpegBytes[pos + 3].toInt() and 0xFF)
            if (segLen < 2 || pos + 2 + segLen > jpegBytes.size) {
                break
            }
            val segment = jpegBytes.copyOfRange(pos, pos + 2 + segLen)

            val isExifApp1 = marker == 0xE1 && segLen >= 8 &&
                jpegBytes[pos + 4] == 'E'.code.toByte() &&
                jpegBytes[pos + 5] == 'x'.code.toByte() &&
                jpegBytes[pos + 6] == 'i'.code.toByte() &&
                jpegBytes[pos + 7] == 'f'.code.toByte()

            val isXmpApp1 = marker == 0xE1 && segLen >= 31 &&
                String(jpegBytes, pos + 4, 28, Charsets.ISO_8859_1) == "http://ns.adobe.com/xap/1.0/"

            when {
                isExifApp1 && exifSegment == null -> exifSegment = segment
                isXmpApp1 -> Unit // drop old XMP segment before injecting fresh one
                marker == 0xE0 -> Unit // optional JFIF segment, Exif APP1 takes precedence
                else -> otherSegments.add(segment)
            }

            pos += 2 + segLen
        }

        val out = ByteArrayOutputStream(jpegBytes.size + xmpApp1.size)
        out.write(0xFF)
        out.write(0xD8)
        exifSegment?.let { out.write(it) }
        out.write(xmpApp1)
        for (seg in otherSegments) {
            out.write(seg)
        }
        out.write(jpegBytes, pos, jpegBytes.size - pos)
        return out.toByteArray()
    }

    fun injectXmpIntoFile(
        file: File,
        preset: MetaGlassesPreset,
        width: Int,
        height: Int,
        captureType: String = "photo",
        captureDate: Date = Date()
    ): Boolean {
        return try {
            val original = file.readBytes()
            val packet = buildXmpPacket(preset, width, height, captureType, captureDate)
            val updated = injectXmpIntoJpegBytes(original, packet)
            file.writeBytes(updated)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private fun escapeXml(value: String): String {
        return value
            .replace("&", "&amp;")
            .replace("\"", "&quot;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
    }
}
