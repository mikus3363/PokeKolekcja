package pl.pokekolekcja.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow

data class ChartPoint(val time: Long, val value: Double)	// jeden punkt wykresu

private const val DAY_MS = 24 * 60 * 60 * 1000L	            // jeden dzień w milisekundach

@Composable
fun PriceLineChart(	        // wykres liniowy rysowany ręcznie na canvas
    points: List<ChartPoint>,
    formatValue: (Double) -> String,
    modifier: Modifier = Modifier,
    surfaceColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    emptyText: String = "Za mało odczytów do wykresu"
) {
    if (points.size < 2) {	// za mało punktów
        Box(modifier, contentAlignment = Alignment.Center) {
            Text(
                emptyText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val sorted = remember(points) { points.sortedBy { it.time } }	        // punkty posortowane po czasie
    var selected by remember(sorted) { mutableStateOf<Int?>(null) }	// który punkt dotknięto

    val lineColor = MaterialTheme.colorScheme.primary	        // kolor linii z motywu
    val gridColor = MaterialTheme.colorScheme.outlineVariant	// kolor siatki
    val axisTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val tooltipBg = MaterialTheme.colorScheme.inverseSurface	// tło dymka
    val tooltipFg = MaterialTheme.colorScheme.inverseOnSurface
    val axisStyle = MaterialTheme.typography.labelSmall.copy(color = axisTextColor)
    val endLabelStyle = MaterialTheme.typography.labelMedium.copy(
        color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold
    )
    val tipValueStyle = MaterialTheme.typography.labelLarge.copy(
        color = tooltipFg, fontWeight = FontWeight.Bold
    )
    val tipDateStyle = MaterialTheme.typography.labelSmall.copy(color = tooltipFg)

    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current

    val ticks = remember(sorted) { niceTicks(sorted.minOf { it.value }, sorted.maxOf { it.value }) }	// podziałki osi y
    val yMin = ticks.first()
    val yMax = ticks.last()
    val t0 = sorted.first().time
    val span = sorted.last().time - t0
    val dateFormat = remember(span) {
        SimpleDateFormat(if (span < 2 * DAY_MS) "dd.MM HH:mm" else "dd.MM.yy", Locale.forLanguageTag("pl-PL"))	// krótki okres
    }

    val tickLayouts = ticks.map { measurer.measure(formatValue(it), axisStyle) }
    val leftPad = tickLayouts.maxOf { it.size.width } + with(density) { 8.dp.toPx() }
    val rightPad = with(density) { 12.dp.toPx() }
    val topPad = with(density) { 24.dp.toPx() }
    val bottomPad = with(density) { 20.dp.toPx() }

    fun xFraction(i: Int): Float =	        // gdzie na osi x jest punkt o indeksie i
        if (span == 0L) i.toFloat() / (sorted.size - 1)
        else (sorted[i].time - t0).toFloat() / span

    fun xOf(i: Int, width: Float): Float = leftPad + (width - leftPad - rightPad) * xFraction(i)	// zamienia punkt na piksel w poziomie

    fun nearestIndex(x: Float, width: Float): Int =	    // najbliższy punkt do miejsca dotknięcia
        sorted.indices.minBy { abs(xOf(it, width) - x) }

    val description = "Wykres: ${sorted.size} odczytów od ${dateFormat.format(Date(sorted.first().time))} " +	// opis wykresu dla czytnika ekranu
        "do ${dateFormat.format(Date(sorted.last().time))}, ostatnia wartość ${formatValue(sorted.last().value)}"

    Canvas(	    // płótno
        modifier = modifier
            .semantics { contentDescription = description }
            .pointerInput(sorted) {
                detectTapGestures { offset ->
                    val i = nearestIndex(offset.x, size.width.toFloat())
                    selected = if (selected == i) null else i
                }
            }
            .pointerInput(sorted) {
                detectHorizontalDragGestures { change, _ ->
                    selected = nearestIndex(change.position.x, size.width.toFloat())
                }
            }
    ) {
        val plotLeft = leftPad	                // granice obszaru rysowania
        val plotRight = size.width - rightPad
        val plotTop = topPad
        val plotBottom = size.height - bottomPad

        fun yOf(v: Double): Float =	// zamienia cenę na piksel w pionie
            plotBottom - ((v - yMin) / (yMax - yMin)).toFloat() * (plotBottom - plotTop)

        ticks.forEachIndexed { k, tick ->	// rysuje siatkę i podpisy osi y
            val y = yOf(tick)
            drawLine(gridColor, Offset(plotLeft, y), Offset(plotRight, y), strokeWidth = 1f)
            val layout = tickLayouts[k]
            drawText(
                layout,
                topLeft = Offset(plotLeft - 8.dp.toPx() - layout.size.width, y - layout.size.height / 2f)
            )
        }

        val line = Path()	        // ścieżka linii wykresu
        sorted.forEachIndexed { i, p ->
            val x = xOf(i, size.width)
            val y = yOf(p.value)
            if (i == 0) line.moveTo(x, y) else line.lineTo(x, y)	// pierwszy punkt zaczyna linię, kolejne ją ciągną
        }
        val area = Path().apply {	// obszar pod linią do wypełnienia
            addPath(line)
            lineTo(xOf(sorted.lastIndex, size.width), plotBottom)
            lineTo(xOf(0, size.width), plotBottom)
            close()
        }
        drawPath(area, lineColor.copy(alpha = 0.10f))	// delikatne wypełnienie pod linią
        drawPath(
            line, lineColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)	// linia grubości 2 dp z zaokrągleniami
        )

        val firstDate = measurer.measure(dateFormat.format(Date(sorted.first().time)), axisStyle)	// data pierwszego punktu
        val lastDate = measurer.measure(dateFormat.format(Date(sorted.last().time)), axisStyle)
        val dateY = plotBottom + 4.dp.toPx()
        drawText(firstDate, topLeft = Offset(plotLeft, dateY))
        if (plotRight - lastDate.size.width > plotLeft + firstDate.size.width + 8.dp.toPx()) {	// druga data tylko, jak się nie nachodzą
            drawText(lastDate, topLeft = Offset(plotRight - lastDate.size.width, dateY))
        }

        fun marker(i: Int) {	// kropka na punkcie z obwódką w kolorze tła
            val c = Offset(xOf(i, size.width), yOf(sorted[i].value))
            drawCircle(surfaceColor, radius = 6.dp.toPx(), center = c)
            drawCircle(lineColor, radius = 4.dp.toPx(), center = c)
        }

        val sel = selected
        if (sel == null) {	// nic nie dotknięto: podpis przy ostatnim punkcie
            val last = sorted.lastIndex
            marker(last)
            val label = measurer.measure(formatValue(sorted[last].value), endLabelStyle)
            val lx = (xOf(last, size.width) - label.size.width).coerceIn(0f, size.width - label.size.width)
            val ly = (yOf(sorted[last].value) - 8.dp.toPx() - label.size.height).coerceAtLeast(0f)
            drawText(label, topLeft = Offset(lx, ly))
        } else {	// dotknięto punkt: linia, kropka i dymek z ceną i datą
            val x = xOf(sel, size.width)
            val y = yOf(sorted[sel].value)
            drawLine(axisTextColor.copy(alpha = 0.6f), Offset(x, plotTop), Offset(x, plotBottom), strokeWidth = 1f)	// pionowa linia w miejscu dotknięcia
            marker(sel)

            val valueText = measurer.measure(formatValue(sorted[sel].value), tipValueStyle)
            val dateText = measurer.measure(dateFormat.format(Date(sorted[sel].time)), tipDateStyle)
            val pad = 8.dp.toPx()
            val boxW = max(valueText.size.width, dateText.size.width) + 2 * pad
            val boxH = valueText.size.height + dateText.size.height + pad * 1.5f
            val boxLeft = (x - boxW / 2).coerceIn(0f, size.width - boxW)	// dymek nie może wyjść poza wykres
            val above = y - boxH - 10.dp.toPx()
            val boxTop = if (above >= 0f) above else y + 10.dp.toPx()	// dymek nad punktem, a jak brak miejsca to pod
            drawRoundRect(	// tło dymka
                tooltipBg, topLeft = Offset(boxLeft, boxTop), size = Size(boxW, boxH),
                cornerRadius = CornerRadius(8.dp.toPx())
            )
            drawText(valueText, topLeft = Offset(boxLeft + pad, boxTop + pad * 0.75f))
            drawText(dateText, topLeft = Offset(boxLeft + pad, boxTop + pad * 0.75f + valueText.size.height))
        }
    }
}

private fun niceTicks(minV: Double, maxV: Double, count: Int = 4, minStep: Double = 0.01): List<Double> {	// liczy okrągłe podziałki osi y
    var lo = minV
    var hi = maxV
    if (hi - lo < 1e-9) {	// wszystkie wartości równe, rozszerza zakres o 10%
        val pad = if (abs(lo) < 1e-9) 1.0 else abs(lo) * 0.1
        lo -= pad
        hi += pad
    }
    val rawStep = (hi - lo) / (count - 1)
    val magnitude = 10.0.pow(floor(log10(rawStep)))	// rząd wielkości kroku
    val normalized = rawStep / magnitude
    val niceFactor = when {	        // zaokrągla krok do 1, 2, 2.5, 5 albo 10
        normalized <= 1.0 -> 1.0
        normalized <= 2.0 -> 2.0
        normalized <= 2.5 -> 2.5
        normalized <= 5.0 -> 5.0
        else -> 10.0
    }
    val step = max(magnitude * niceFactor, minStep)	// krok min 0.01
    var start = floor(lo / step) * step
    if (minV >= 0 && start < 0) start = 0.0	                    // ceny nie są ujemne
    val end = ceil(hi / step) * step
    val ticks = mutableListOf<Double>()
    var t = start
    while (t <= end + step / 2) {	                            // dodaje kolejne podziałki do końca zakresu
        ticks += t
        t += step
    }
    return ticks
}
