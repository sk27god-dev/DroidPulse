package com.example.presentation.common

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottom
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStart
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.lineSeries
import com.patrykandpatrick.vico.core.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.core.common.Fill

@Composable
fun TelemetryLineChart(
  seriesList: List<List<Float>>,
  seriesColors: List<Color>,
  modifier: Modifier = Modifier,
  chartHeight: Dp = 180.dp,
) {
  val validPairs = remember(seriesList, seriesColors) {
    seriesList.zip(seriesColors)
      .map { (values, color) ->
        values.map { if (it.isFinite()) it else 0f } to color
      }
      .filter { it.first.size >= 2 }
  }
  if (validPairs.isEmpty()) return

  val modelProducer = remember { CartesianChartModelProducer() }

  LaunchedEffect(validPairs) {
    modelProducer.runTransaction {
      lineSeries {
        validPairs.forEach { (values, _) ->
          series(values)
        }
      }
    }
  }

  val lines = validPairs.map { (_, color) ->
    LineCartesianLayer.rememberLine(
      fill = LineCartesianLayer.LineFill.single(Fill(color.toArgb())),
    )
  }

  CartesianChartHost(
    chart = rememberCartesianChart(
      rememberLineCartesianLayer(
        lineProvider = LineCartesianLayer.LineProvider.series(lines),
      ),
      startAxis = VerticalAxis.rememberStart(),
      bottomAxis = HorizontalAxis.rememberBottom(),
    ),
    modelProducer = modelProducer,
    modifier = modifier
      .fillMaxWidth()
      .height(chartHeight),
  )
}
