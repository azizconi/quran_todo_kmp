package tj.app.quran_todo.ui.ink

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Turns an SVG path string into [InkSegments]: every command (`M L H V C S Q T A Z`, absolute and relative) becomes move, line,
 * cubic or close. Quadratic curves are raised to cubics; elliptical arcs are cut into cubics of at most a quarter turn.
 *
 * The platforms never parse SVG: they get the numbers (Android builds a `Path` and measures it, SwiftUI builds a `Path` and trims
 * it). A malformed string gives the segments read so far (an empty drawing is never an exception at runtime).
 */
object InkPath {
    /** Steps used to flatten a cubic when measuring it. */
    private const val FLATTEN_STEPS = 24

    fun normalize(d: String): InkSegments {
        val out = Builder()
        Parser(d, out).run()
        return out.build()
    }

    /** The length of the line along [segments]; a close counts as the line back to the start of its subpath. */
    fun length(segments: InkSegments): Float {
        var total = 0.0
        walk(segments) { kind, x0, y0, p, _ ->
            when (kind) {
                InkSegments.LINE -> total += dist(x0, y0, p[0], p[1])
                InkSegments.CUBIC -> total += cubicLength(x0, y0, p)
                InkSegments.CLOSE -> total += dist(x0, y0, p[0], p[1])
            }
        }
        return total.toFloat()
    }

    /** `[minX, minY, maxX, maxY]` of the curve itself (cubics are flattened, so control points that lie outside do not count). */
    fun bounds(segments: InkSegments): FloatArray {
        var minX = Double.MAX_VALUE
        var minY = Double.MAX_VALUE
        var maxX = -Double.MAX_VALUE
        var maxY = -Double.MAX_VALUE
        fun add(x: Double, y: Double) {
            minX = min(minX, x); maxX = max(maxX, x); minY = min(minY, y); maxY = max(maxY, y)
        }
        walk(segments) { kind, x0, y0, p, _ ->
            add(x0, y0)
            when (kind) {
                InkSegments.LINE, InkSegments.CLOSE -> add(p[0], p[1])
                InkSegments.CUBIC -> {
                    for (i in 1..FLATTEN_STEPS) {
                        val t = i.toDouble() / FLATTEN_STEPS
                        add(cubicAt(x0, p[0], p[2], p[4], t), cubicAt(y0, p[1], p[3], p[5], t))
                    }
                }
            }
        }
        if (minX == Double.MAX_VALUE) return floatArrayOf(0f, 0f, 0f, 0f)
        return floatArrayOf(minX.toFloat(), minY.toFloat(), maxX.toFloat(), maxY.toFloat())
    }

    // -- walking the segments ---------------------------------------------------------------------------------------

    /**
     * Calls [visit] for every drawing segment (not the moves) with its start point and its numbers: for a line the end point, for a
     * cubic the six numbers, for a close the start of the subpath (the line goes back to it).
     */
    private inline fun walk(
        segments: InkSegments,
        visit: (kind: Int, x0: Double, y0: Double, p: DoubleArray, sub: Int) -> Unit,
    ) {
        var cx = 0.0
        var cy = 0.0
        var sx = 0.0
        var sy = 0.0
        var at = 0
        val buffer = DoubleArray(6)
        for (command in segments.commands) {
            when (command) {
                InkSegments.MOVE -> {
                    cx = segments.points[at].toDouble(); cy = segments.points[at + 1].toDouble(); at += 2
                    sx = cx; sy = cy
                }
                InkSegments.LINE -> {
                    buffer[0] = segments.points[at].toDouble(); buffer[1] = segments.points[at + 1].toDouble(); at += 2
                    visit(InkSegments.LINE, cx, cy, buffer, 0)
                    cx = buffer[0]; cy = buffer[1]
                }
                InkSegments.CUBIC -> {
                    for (i in 0 until 6) buffer[i] = segments.points[at + i].toDouble()
                    at += 6
                    visit(InkSegments.CUBIC, cx, cy, buffer, 0)
                    cx = buffer[4]; cy = buffer[5]
                }
                InkSegments.CLOSE -> {
                    buffer[0] = sx; buffer[1] = sy
                    visit(InkSegments.CLOSE, cx, cy, buffer, 0)
                    cx = sx; cy = sy
                }
            }
        }
    }

    private fun dist(x0: Double, y0: Double, x1: Double, y1: Double): Double {
        val dx = x1 - x0
        val dy = y1 - y0
        return sqrt(dx * dx + dy * dy)
    }

    private fun cubicAt(a: Double, b: Double, c: Double, d: Double, t: Double): Double {
        val u = 1 - t
        return u * u * u * a + 3 * u * u * t * b + 3 * u * t * t * c + t * t * t * d
    }

    private fun cubicLength(x0: Double, y0: Double, p: DoubleArray): Double {
        var length = 0.0
        var px = x0
        var py = y0
        for (i in 1..FLATTEN_STEPS) {
            val t = i.toDouble() / FLATTEN_STEPS
            val x = cubicAt(x0, p[0], p[2], p[4], t)
            val y = cubicAt(y0, p[1], p[3], p[5], t)
            length += dist(px, py, x, y)
            px = x; py = y
        }
        return length
    }

    // -- building ---------------------------------------------------------------------------------------------------

    private class Builder {
        private val commands = ArrayList<Int>()
        private val points = ArrayList<Float>()

        fun move(x: Double, y: Double) {
            commands.add(InkSegments.MOVE); points.add(x.toFloat()); points.add(y.toFloat())
        }

        fun line(x: Double, y: Double) {
            commands.add(InkSegments.LINE); points.add(x.toFloat()); points.add(y.toFloat())
        }

        fun cubic(x1: Double, y1: Double, x2: Double, y2: Double, x: Double, y: Double) {
            commands.add(InkSegments.CUBIC)
            points.add(x1.toFloat()); points.add(y1.toFloat()); points.add(x2.toFloat()); points.add(y2.toFloat())
            points.add(x.toFloat()); points.add(y.toFloat())
        }

        fun close() {
            commands.add(InkSegments.CLOSE)
        }

        fun build(): InkSegments = InkSegments(commands.toIntArray(), points.toFloatArray())
    }

    // -- parsing ----------------------------------------------------------------------------------------------------

    private class Parser(private val s: String, private val out: Builder) {
        private var i = 0

        // The current point, the start of the subpath, and the last control points (for the smooth curves S and T).
        private var cx = 0.0
        private var cy = 0.0
        private var sx = 0.0
        private var sy = 0.0
        private var lastCubicX = 0.0
        private var lastCubicY = 0.0
        private var lastQuadX = 0.0
        private var lastQuadY = 0.0

        fun run() {
            var command = ' '
            var previous = ' '
            var started = false
            while (true) {
                skipSeparators()
                if (i >= s.length) return
                val c = s[i]
                if (c.isLetter()) {
                    command = c
                    i++
                    if (command == 'z' || command == 'Z') {
                        closePath()
                        previous = command
                        continue
                    }
                } else if (command == ' ' || command == 'z' || command == 'Z') {
                    return // numbers without a command: malformed
                } else if (!c.isDigit() && c != '-' && c != '+' && c != '.') {
                    return
                } else if (command == 'M') command = 'L' else if (command == 'm') command = 'l'
                // A path must start with a move.
                if (!started && command != 'M' && command != 'm') return
                started = true
                if (!command(command, previous)) return
                previous = command
            }
        }

        private fun closePath() {
            out.close()
            cx = sx; cy = sy
            lastCubicX = cx; lastCubicY = cy; lastQuadX = cx; lastQuadY = cy
        }

        /** Reads the numbers of one repetition of [cmd] and emits it; false when the numbers are missing. */
        private fun command(cmd: Char, previous: Char): Boolean {
            val relative = cmd.isLowerCase()
            val ox = if (relative) cx else 0.0
            val oy = if (relative) cy else 0.0
            when (cmd.uppercaseChar()) {
                'M' -> {
                    val x = number() ?: return false
                    val y = number() ?: return false
                    cx = ox + x; cy = oy + y; sx = cx; sy = cy
                    out.move(cx, cy)
                    resetControls()
                }
                'L' -> {
                    val x = number() ?: return false
                    val y = number() ?: return false
                    cx = ox + x; cy = oy + y
                    out.line(cx, cy)
                    resetControls()
                }
                'H' -> {
                    val x = number() ?: return false
                    cx = ox + x
                    out.line(cx, cy)
                    resetControls()
                }
                'V' -> {
                    val y = number() ?: return false
                    cy = oy + y
                    out.line(cx, cy)
                    resetControls()
                }
                'C' -> {
                    val x1 = ox + (number() ?: return false)
                    val y1 = oy + (number() ?: return false)
                    val x2 = ox + (number() ?: return false)
                    val y2 = oy + (number() ?: return false)
                    val x = ox + (number() ?: return false)
                    val y = oy + (number() ?: return false)
                    out.cubic(x1, y1, x2, y2, x, y)
                    lastCubicX = x2; lastCubicY = y2; lastQuadX = x; lastQuadY = y
                    cx = x; cy = y
                }
                'S' -> {
                    val x2 = ox + (number() ?: return false)
                    val y2 = oy + (number() ?: return false)
                    val x = ox + (number() ?: return false)
                    val y = oy + (number() ?: return false)
                    val afterCubic = previous.uppercaseChar() == 'C' || previous.uppercaseChar() == 'S'
                    val x1 = if (afterCubic) 2 * cx - lastCubicX else cx
                    val y1 = if (afterCubic) 2 * cy - lastCubicY else cy
                    out.cubic(x1, y1, x2, y2, x, y)
                    lastCubicX = x2; lastCubicY = y2; lastQuadX = x; lastQuadY = y
                    cx = x; cy = y
                }
                'Q' -> {
                    val qx = ox + (number() ?: return false)
                    val qy = oy + (number() ?: return false)
                    val x = ox + (number() ?: return false)
                    val y = oy + (number() ?: return false)
                    quad(qx, qy, x, y)
                }
                'T' -> {
                    val x = ox + (number() ?: return false)
                    val y = oy + (number() ?: return false)
                    val afterQuad = previous.uppercaseChar() == 'Q' || previous.uppercaseChar() == 'T'
                    val qx = if (afterQuad) 2 * cx - lastQuadX else cx
                    val qy = if (afterQuad) 2 * cy - lastQuadY else cy
                    quad(qx, qy, x, y)
                }
                'A' -> {
                    val rx = number() ?: return false
                    val ry = number() ?: return false
                    val rotation = number() ?: return false
                    val large = flag() ?: return false
                    val sweep = flag() ?: return false
                    val x = ox + (number() ?: return false)
                    val y = oy + (number() ?: return false)
                    arc(cx, cy, rx, ry, rotation, large, sweep, x, y)
                    resetControls()
                }
                else -> return false
            }
            return true
        }

        private fun resetControls() {
            lastCubicX = cx; lastCubicY = cy; lastQuadX = cx; lastQuadY = cy
        }

        /** A quadratic curve from the current point through [qx],[qy] to [x],[y], as the cubic with the same shape. */
        private fun quad(qx: Double, qy: Double, x: Double, y: Double) {
            val c1x = cx + 2.0 / 3.0 * (qx - cx)
            val c1y = cy + 2.0 / 3.0 * (qy - cy)
            val c2x = x + 2.0 / 3.0 * (qx - x)
            val c2y = y + 2.0 / 3.0 * (qy - y)
            out.cubic(c1x, c1y, c2x, c2y, x, y)
            lastQuadX = qx; lastQuadY = qy; lastCubicX = c2x; lastCubicY = c2y
            cx = x; cy = y
        }

        /** The endpoint form of an SVG arc (the implementation notes of the SVG specification, F.6.5) cut into cubics. */
        private fun arc(x1: Double, y1: Double, rxIn: Double, ryIn: Double, rotation: Double, large: Boolean, sweep: Boolean, x2: Double, y2: Double) {
            if (x1 == x2 && y1 == y2) return
            var rx = abs(rxIn)
            var ry = abs(ryIn)
            if (rx == 0.0 || ry == 0.0) {
                out.line(x2, y2)
                cx = x2; cy = y2
                return
            }
            val phi = rotation * PI / 180.0
            val cosPhi = cos(phi)
            val sinPhi = sin(phi)
            val dx = (x1 - x2) / 2
            val dy = (y1 - y2) / 2
            val x1p = cosPhi * dx + sinPhi * dy
            val y1p = -sinPhi * dx + cosPhi * dy
            val lambda = x1p * x1p / (rx * rx) + y1p * y1p / (ry * ry)
            if (lambda > 1) {
                val scale = sqrt(lambda)
                rx *= scale; ry *= scale
            }
            val rx2 = rx * rx
            val ry2 = ry * ry
            val numerator = rx2 * ry2 - rx2 * y1p * y1p - ry2 * x1p * x1p
            val denominator = rx2 * y1p * y1p + ry2 * x1p * x1p
            val sign = if (large == sweep) -1.0 else 1.0
            val coefficient = if (denominator == 0.0) 0.0 else sign * sqrt(max(0.0, numerator / denominator))
            val cxp = coefficient * rx * y1p / ry
            val cyp = coefficient * -ry * x1p / rx
            val centerX = cosPhi * cxp - sinPhi * cyp + (x1 + x2) / 2
            val centerY = sinPhi * cxp + cosPhi * cyp + (y1 + y2) / 2
            val ux = (x1p - cxp) / rx
            val uy = (y1p - cyp) / ry
            val vx = (-x1p - cxp) / rx
            val vy = (-y1p - cyp) / ry
            val theta1 = atan2(uy, ux)
            var delta = angle(ux, uy, vx, vy)
            if (!sweep && delta > 0) delta -= 2 * PI
            if (sweep && delta < 0) delta += 2 * PI
            val count = max(1, ceil(abs(delta) / (PI / 2) - 1e-9).toInt())
            val step = delta / count
            val k = 4.0 / 3.0 * tan(step / 4)
            var a1 = theta1
            for (n in 0 until count) {
                val a2 = a1 + step
                val c1 = ellipsePoint(rx, ry, cosPhi, sinPhi, centerX, centerY, cos(a1) - k * sin(a1), sin(a1) + k * cos(a1))
                val c2 = ellipsePoint(rx, ry, cosPhi, sinPhi, centerX, centerY, cos(a2) + k * sin(a2), sin(a2) - k * cos(a2))
                val end = if (n == count - 1) doubleArrayOf(x2, y2) else
                    ellipsePoint(rx, ry, cosPhi, sinPhi, centerX, centerY, cos(a2), sin(a2))
                out.cubic(c1[0], c1[1], c2[0], c2[1], end[0], end[1])
                a1 = a2
            }
            cx = x2; cy = y2
        }

        private fun ellipsePoint(rx: Double, ry: Double, cosPhi: Double, sinPhi: Double, centerX: Double, centerY: Double, ux: Double, uy: Double): DoubleArray {
            val x = rx * ux
            val y = ry * uy
            return doubleArrayOf(cosPhi * x - sinPhi * y + centerX, sinPhi * x + cosPhi * y + centerY)
        }

        private fun angle(ux: Double, uy: Double, vx: Double, vy: Double): Double {
            val dot = ux * vx + uy * vy
            val length = sqrt(ux * ux + uy * uy) * sqrt(vx * vx + vy * vy)
            if (length == 0.0) return 0.0
            val value = acos((dot / length).coerceIn(-1.0, 1.0))
            return if (ux * vy - uy * vx < 0) -value else value
        }

        // -- tokens ------------------------------------------------------------------------------------------------

        private fun skipSeparators() {
            while (i < s.length && (s[i] == ' ' || s[i] == ',' || s[i] == '\n' || s[i] == '\t' || s[i] == '\r')) i++
        }

        /** An arc flag is one character, `0` or `1`, and may be written without a separator after it. */
        private fun flag(): Boolean? {
            skipSeparators()
            if (i >= s.length) return null
            val c = s[i]
            if (c != '0' && c != '1') return null
            i++
            return c == '1'
        }

        private fun number(): Double? {
            skipSeparators()
            val start = i
            if (i < s.length && (s[i] == '-' || s[i] == '+')) i++
            var digits = 0
            while (i < s.length && s[i].isDigit()) { i++; digits++ }
            if (i < s.length && s[i] == '.') {
                i++
                while (i < s.length && s[i].isDigit()) { i++; digits++ }
            }
            if (digits == 0) { i = start; return null }
            if (i < s.length && (s[i] == 'e' || s[i] == 'E')) {
                val mark = i
                i++
                if (i < s.length && (s[i] == '-' || s[i] == '+')) i++
                var exp = 0
                while (i < s.length && s[i].isDigit()) { i++; exp++ }
                if (exp == 0) i = mark
            }
            return s.substring(start, i).toDoubleOrNull()
        }
    }
}
