package org.example.yesilayhareket

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private val ioExecutor = Executors.newSingleThreadExecutor()
    private lateinit var downloader: OfflineRouteDownloader
    private lateinit var progressStore: ProgressStore
    private lateinit var mapView: OfflineMapCanvasView
    private lateinit var statsText: TextView

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        downloader = OfflineRouteDownloader(this)
        progressStore = ProgressStore(this)
        SportReminderWorker.schedule(this, intervalHours = 6L)

        requestNeededPermissions()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F1F8E9"))
            setPadding(24, 24, 24, 24)
        }

        val titleView = TextView(this).apply {
            text = "YesilAy Hareket ve Bisiklet"
            textSize = 22f
            setTextColor(Color.parseColor("#1B5E20"))
        }

        statsText = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.parseColor("#2E7D32"))
            setPadding(0, 8, 0, 12)
        }
        refreshStatsText()

        val buttonRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val syncButton = Button(this).apply {
            text = "Harita ve Rota Indir"
            setBackgroundColor(Color.parseColor("#2E7D32"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                statsText.text = "Harita karolari ve rotalar indiriliyor..."
                ioExecutor.execute {
                    val lat = mapView.centerLat
                    val lon = mapView.centerLon
                    val tileCount = downloader.downloadAreaAround(lat, lon, zoom = mapView.zoom, radiusTiles = 1)
                    downloader.downloadNearbyRoutesGeoJson(lat, lon, radiusKm = 15.0)
                    val parsedRoutes = downloader.parseDownloadedRoutes()
                    runOnUiThread {
                        mapView.routes = parsedRoutes
                        mapView.invalidate()
                        refreshStatsText("Indirilen karo: $tileCount | Rota: ${parsedRoutes.size}")
                    }
                }
            }
        }

        val completeRideButton = Button(this).apply {
            text = "Turu Tamamla"
            setBackgroundColor(Color.parseColor("#1B5E20"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                val (total, streak) = progressStore.recordActivity()
                statsText.text = "Toplam Tur: $total | Ust Uste Gun: $streak"
            }
        }

        buttonRow.addView(syncButton)
        buttonRow.addView(completeRideButton)

        mapView = OfflineMapCanvasView(this, downloader).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            ).apply {
                topMargin = 16
            }
            routes = downloader.parseDownloadedRoutes()
        }

        root.addView(titleView)
        root.addView(statsText)
        root.addView(buttonRow)
        root.addView(mapView)

        setContentView(root)
    }

    private fun refreshStatsText(extraNote: String? = null) {
        val (total, streak) = progressStore.getStats()
        val base = "Toplam Tur: $total | Ust Uste Gun: $streak"
        statsText.text = if (extraNote != null) "$base — $extraNote" else base
    }

    private fun requestNeededPermissions() {
        val needed = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val missing = needed.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        ioExecutor.shutdown()
    }
}
