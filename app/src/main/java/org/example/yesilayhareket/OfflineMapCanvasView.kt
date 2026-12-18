package org.example.yesilayhareket

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.tan

class OfflineMapCanvasView(
    context: Context,
    private val downloader: OfflineRouteDownloader
) : View(context) {

    var centerLat: Double = 41.0082
    var centerLon: Double = 28.9784
    var zoom: Int = 13
    var routes: List<List<MapPoint>> = emptyList()

    private val routePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1B5E20")
        strokeWidth = 8f
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }

    private val missingTilePaint = Paint().apply {
        color = Color.parseColor("#E8F5E9")
        style = Paint.Style.FILL
    }

    private val borderPaint = Paint().apply {
        color = Color.parseColor("#A5D6A7")
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }

    private fun latLonToWorldPixel(lat: Double, lon: Double, z: Int): Pair<Double, Double> {
        val scale = 256.0 * (1 shl z)
        val x = ((lon + 180.0) / 360.0) * scale
        val latRad = Math.toRadians(lat)
        val y = ((1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / Math.PI) / 2.0) * scale
        return Pair(x, y)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return

        val (centerPx, centerPy) = latLonToWorldPixel(centerLat, centerLon, zoom)
        val halfW = width / 2.0
        val halfH = height / 2.0

        val minTileX = (((centerPx - halfW) / 256.0).toInt())
        val maxTileX = (((centerPx + halfW) / 256.0).toInt())
        val minTileY = (((centerPy - halfH) / 256.0).toInt())
        val maxTileY = (((centerPy + halfH) / 256.0).toInt())

        for (tx in minTileX..maxTileX) {
            for (ty in minTileY..maxTileY) {
                val left = (tx * 256.0 - centerPx + halfW).toFloat()
                val top = (ty * 256.0 - centerPy + halfH).toFloat()
                val right = left + 256f
                val bottom = top + 256f

                val cachedFile = downloader.getCachedTile(zoom, tx, ty)
                val bitmap = cachedFile?.let { BitmapFactory.decodeFile(it.absolutePath) }
                if (bitmap != null) {
                    canvas.drawBitmap(bitmap, null, RectF(left, top, right, bottom), null)
                    bitmap.recycle()
                } else {
                    canvas.drawRect(left, top, right, bottom, missingTilePaint)
                }
                canvas.drawRect(left, top, right, bottom, borderPaint)
            }
        }

        for (route in routes) {
            val path = Path()
            var started = false
            for (pt in route) {
                val (px, py) = latLonToWorldPixel(pt.lat, pt.lon, zoom)
                val screenX = (px - centerPx + halfW).toFloat()
                val screenY = (py - centerPy + halfH).toFloat()
                if (!started) {
                    path.moveTo(screenX, screenY)
                    started = true
                } else {
                    path.lineTo(screenX, screenY)
                }
            }
            if (started) {
                canvas.drawPath(path, routePaint)
            }
        }
    }
}
