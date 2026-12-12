package ro.pub.cs.systems.eim.trailbuddy.domain.gpx

import org.w3c.dom.Element
import ro.pub.cs.systems.eim.trailbuddy.domain.model.TrackPoint
import java.io.InputStream
import java.time.Instant
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

object GpxWriter {
    fun write(name: String, points: List<TrackPoint>, creator: String = "TrailBuddy"): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8"?>""").append('\n')
        append("""<gpx version="1.1" creator="${escape(creator)}" xmlns="http://www.topografix.com/GPX/1/1">""").append('\n')
        append("  <metadata>\n")
        append("    <name>").append(escape(name)).append("</name>\n")
        points.firstOrNull()?.let { append("    <time>").append(Instant.ofEpochMilli(it.timestamp)).append("</time>\n") }
        append("  </metadata>\n")
        append("  <trk>\n")
        append("    <name>").append(escape(name)).append("</name>\n")
        append("    <trkseg>\n")
        for (p in points) {
            append("      <trkpt lat=\"").append(coord(p.latitude)).append("\" lon=\"").append(coord(p.longitude)).append("\">")
            p.altitude?.let { append("<ele>").append(String.format(Locale.ROOT, "%.1f", it)).append("</ele>") }
            append("<time>").append(Instant.ofEpochMilli(p.timestamp)).append("</time>")
            append("</trkpt>\n")
        }
        append("    </trkseg>\n")
        append("  </trk>\n")
        append("</gpx>\n")
    }

    private fun coord(value: Double) = String.format(Locale.ROOT, "%.7f", value)

    fun escape(text: String): String = buildString(text.length) {
        for (c in text) {
            when (c) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(c)
            }
        }
    }
}

data class GpxTrack(val name: String?, val points: List<TrackPoint>)

object GpxParser {
    fun parse(input: InputStream): GpxTrack {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        }
        val document = factory.newDocumentBuilder().parse(input)
        val trackName = document.getElementsByTagNameNS("*", "trk").item(0)
            ?.let { (it as Element).getElementsByTagNameNS("*", "name").item(0)?.textContent?.trim() }

        val nodes = document.getElementsByTagNameNS("*", "trkpt")
        val points = ArrayList<TrackPoint>(nodes.length)
        for (i in 0 until nodes.length) {
            val el = nodes.item(i) as Element
            val ele = el.getElementsByTagNameNS("*", "ele").item(0)?.textContent?.trim()?.toDoubleOrNull()
            val time = el.getElementsByTagNameNS("*", "time").item(0)?.textContent?.trim()
                ?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() }
            points += TrackPoint(
                latitude = el.getAttribute("lat").toDouble(),
                longitude = el.getAttribute("lon").toDouble(),
                altitude = ele,
                accuracy = null,
                timestamp = time ?: 0L,
            )
        }
        return GpxTrack(trackName, points)
    }
}
