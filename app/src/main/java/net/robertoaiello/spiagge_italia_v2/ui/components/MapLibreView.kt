package net.robertoaiello.spiagge_italia_v2.ui.components

import android.graphics.RectF
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import net.robertoaiello.spiagge_italia_v2.R
import net.robertoaiello.spiagge_italia_v2.domain.model.Beach
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression.eq
import org.maplibre.android.style.expressions.Expression.get
import org.maplibre.android.style.expressions.Expression.has
import org.maplibre.android.style.expressions.Expression.literal
import org.maplibre.android.style.expressions.Expression.not
import org.maplibre.android.style.expressions.Expression.step
import org.maplibre.android.style.expressions.Expression.stop
import org.maplibre.android.style.expressions.Expression.switchCase
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.textAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.textColor
import org.maplibre.android.style.layers.PropertyFactory.textField
import org.maplibre.android.style.layers.PropertyFactory.textIgnorePlacement
import org.maplibre.android.style.layers.PropertyFactory.textSize
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource

private const val BEACHES_SOURCE_ID = "beaches-source"
private const val BEACHES_LAYER_ID = "beaches-circle-layer"
private const val CLUSTERS_CIRCLE_LAYER_ID = "clusters-circle-layer"
private const val CLUSTERS_COUNT_LAYER_ID = "clusters-count-layer"
private const val SELECTED_SOURCE_ID = "selected-beach-source"
private const val SELECTED_LAYER_ID = "selected-beach-layer"

data class MapCameraTarget(
    val latitude: Double,
    val longitude: Double,
    val zoom: Double,
    val requestKey: Int = 0,
)

@Composable
fun MapLibreBeachMap(
    beaches: List<Beach>,
    initialCenter: LatLng,
    initialZoom: Double,
    modifier: Modifier = Modifier,
    selectedBeachId: Int? = null,
    cameraTarget: MapCameraTarget? = null,
    enableClustering: Boolean = false,
    onBeachClick: ((Int) -> Unit)? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnBeachClick by rememberUpdatedState(onBeachClick)
    val currentSelectedId by rememberUpdatedState(selectedBeachId)

    val mapView = remember {
        MapView(context).apply {
            onCreate(null)
        }
    }

    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleReady by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, mapView) {
        var started = false
        var resumed = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> if (!started) {
                    started = true
                    mapView.onStart()
                }
                Lifecycle.Event.ON_RESUME -> if (!resumed) {
                    resumed = true
                    mapView.onResume()
                }
                Lifecycle.Event.ON_PAUSE -> if (resumed) {
                    resumed = false
                    mapView.onPause()
                }
                Lifecycle.Event.ON_STOP -> if (started) {
                    started = false
                    mapView.onStop()
                }
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (resumed) mapView.onPause()
            if (started) mapView.onStop()
            mapView.onDestroy()
        }
    }

    // Update GeoJSON sources whenever beaches or selection changes
    DisposableEffect(styleReady, beaches, selectedBeachId) {
        val style = mapLibreMap?.style
        if (styleReady && style != null && style.isFullyLoaded) {
            val allGeoJson = buildBeachesGeoJson(beaches)
            style.getSourceAs<GeoJsonSource>(BEACHES_SOURCE_ID)?.setGeoJson(allGeoJson)

            val selectedList = selectedBeachId?.let { id ->
                beaches.filter { it.id == id }
            }.orEmpty()
            style.getSourceAs<GeoJsonSource>(SELECTED_SOURCE_ID)?.setGeoJson(buildBeachesGeoJson(selectedList))
        }
        onDispose { }
    }

    // Animate camera when cameraTarget changes
    DisposableEffect(styleReady, cameraTarget) {
        val map = mapLibreMap
        if (styleReady && map != null && cameraTarget != null) {
            val pos = CameraPosition.Builder()
                .target(LatLng(cameraTarget.latitude, cameraTarget.longitude))
                .zoom(cameraTarget.zoom)
                .build()
            map.animateCamera(CameraUpdateFactory.newCameraPosition(pos), 600)
        }
        onDispose { }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = {
                mapView.apply {
                    getMapAsync { map ->
                        mapLibreMap = map
                        map.uiSettings.isAttributionEnabled = false
                        map.uiSettings.isLogoEnabled = false
                        map.cameraPosition = CameraPosition.Builder()
                            .target(initialCenter)
                            .zoom(initialZoom)
                            .build()

                        map.setStyle(Style.Builder().fromUri("asset://osm_raster_style.json")) { style ->
                            val initialAllJson = buildBeachesGeoJson(beaches)
                            val sourceOptions = if (enableClustering) {
                                GeoJsonOptions()
                                    .withCluster(true)
                                    .withClusterMaxZoom(12)
                                    .withClusterRadius(48)
                            } else {
                                GeoJsonOptions()
                            }
                            style.addSource(GeoJsonSource(BEACHES_SOURCE_ID, initialAllJson, sourceOptions))

                            val circleLayer = CircleLayer(BEACHES_LAYER_ID, BEACHES_SOURCE_ID).apply {
                                if (enableClustering) {
                                    withFilter(not(has("point_count")))
                                }
                                withProperties(
                                    circleRadius(7f),
                                    circleColor(
                                        switchCase(
                                            eq(get("isFavorite"), literal(true)),
                                            literal("#E53935"),
                                            literal("#00668B"),
                                        ),
                                    ),
                                    circleStrokeWidth(2f),
                                    circleStrokeColor("#FFFFFF"),
                                )
                            }
                            style.addLayer(circleLayer)

                            if (enableClustering) {
                                val clusterCircleLayer = CircleLayer(CLUSTERS_CIRCLE_LAYER_ID, BEACHES_SOURCE_ID)
                                    .withFilter(has("point_count"))
                                    .withProperties(
                                        circleColor(
                                            step(
                                                get("point_count"),
                                                literal("#00838F"),
                                                stop(20, literal("#00668B")),
                                                stop(100, literal("#004E7C")),
                                            ),
                                        ),
                                        circleRadius(
                                            step(
                                                get("point_count"),
                                                literal(18f),
                                                stop(20, literal(22f)),
                                                stop(100, literal(26f)),
                                            ),
                                        ),
                                        circleStrokeWidth(2.5f),
                                        circleStrokeColor("#FFFFFF"),
                                    )
                                style.addLayer(clusterCircleLayer)

                                val clusterCountLayer = SymbolLayer(CLUSTERS_COUNT_LAYER_ID, BEACHES_SOURCE_ID)
                                    .withFilter(has("point_count"))
                                    .withProperties(
                                        textField(get("point_count_abbreviated")),
                                        textSize(12f),
                                        textColor("#FFFFFF"),
                                        textIgnorePlacement(true),
                                        textAllowOverlap(true),
                                    )
                                style.addLayer(clusterCountLayer)
                            }

                            val selectedList = currentSelectedId?.let { id ->
                                beaches.filter { it.id == id }
                            }.orEmpty()
                            style.addSource(GeoJsonSource(SELECTED_SOURCE_ID, buildBeachesGeoJson(selectedList)))
                            val selectedLayer = CircleLayer(SELECTED_LAYER_ID, SELECTED_SOURCE_ID).withProperties(
                                circleRadius(11f),
                                circleColor("#FF8F00"),
                                circleStrokeWidth(3f),
                                circleStrokeColor("#FFFFFF"),
                            )
                            style.addLayer(selectedLayer)

                            map.addOnMapClickListener { point ->
                                val screenPoint = map.projection.toScreenLocation(point)
                                val hitBox = RectF(
                                    screenPoint.x - 32f,
                                    screenPoint.y - 32f,
                                    screenPoint.x + 32f,
                                    screenPoint.y + 32f,
                                )
                                if (enableClustering) {
                                    val clusterFeatures = map.queryRenderedFeatures(hitBox, CLUSTERS_CIRCLE_LAYER_ID)
                                    if (clusterFeatures.isNotEmpty()) {
                                        val targetZoom = (map.cameraPosition.zoom + 2.2).coerceAtMost(15.0)
                                        map.animateCamera(
                                            CameraUpdateFactory.newLatLngZoom(point, targetZoom),
                                            450,
                                        )
                                        return@addOnMapClickListener true
                                    }
                                }
                                val features = map.queryRenderedFeatures(hitBox, BEACHES_LAYER_ID)
                                val first = features.firstOrNull()
                                if (first != null && first.hasProperty("id")) {
                                    val beachId = first.getNumberProperty("id").toInt()
                                    currentOnBeachClick?.invoke(beachId)
                                    true
                                } else {
                                    false
                                }
                            }

                            styleReady = true
                        }
                    }
                }
            },
            modifier = Modifier.matchParentSize(),
        )

        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
            shape = RoundedCornerShape(6.dp),
        ) {
            Text(
                text = stringResource(R.string.map_attribution),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

private fun buildBeachesGeoJson(beaches: List<Beach>): String {
    val features = JSONArray()
    for (beach in beaches) {
        val coords = JSONArray().apply {
            put(beach.longitude)
            put(beach.latitude)
        }
        val geometry = JSONObject().apply {
            put("type", "Point")
            put("coordinates", coords)
        }
        val properties = JSONObject().apply {
            put("id", beach.id)
            put("name", beach.name)
            put("isFavorite", beach.isFavorite)
        }
        val feature = JSONObject().apply {
            put("type", "Feature")
            put("geometry", geometry)
            put("properties", properties)
        }
        features.put(feature)
    }
    return JSONObject().apply {
        put("type", "FeatureCollection")
        put("features", features)
    }.toString()
}

@Composable
fun MapLibreLocationPicker(
    selectedLatLng: LatLng,
    onLocationSelected: (LatLng) -> Unit,
    modifier: Modifier = Modifier,
    initialZoom: Double = 6.0,
    cameraTarget: MapCameraTarget? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnLocationSelected by rememberUpdatedState(onLocationSelected)

    val mapView = remember {
        MapView(context).apply {
            onCreate(null)
        }
    }

    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleReady by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, mapView) {
        var started = false
        var resumed = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> if (!started) {
                    started = true
                    mapView.onStart()
                }
                Lifecycle.Event.ON_RESUME -> if (!resumed) {
                    resumed = true
                    mapView.onResume()
                }
                Lifecycle.Event.ON_PAUSE -> if (resumed) {
                    resumed = false
                    mapView.onPause()
                }
                Lifecycle.Event.ON_STOP -> if (started) {
                    started = false
                    mapView.onStop()
                }
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (resumed) mapView.onPause()
            if (started) mapView.onStop()
            mapView.onDestroy()
        }
    }

    DisposableEffect(styleReady, selectedLatLng) {
        val style = mapLibreMap?.style
        if (styleReady && style != null && style.isFullyLoaded) {
            style.getSourceAs<GeoJsonSource>("picker-pin-source")?.setGeoJson(
                buildSinglePinGeoJson(selectedLatLng),
            )
        }
        onDispose { }
    }

    DisposableEffect(styleReady, cameraTarget) {
        val map = mapLibreMap
        if (styleReady && map != null && cameraTarget != null) {
            val pos = CameraPosition.Builder()
                .target(LatLng(cameraTarget.latitude, cameraTarget.longitude))
                .zoom(cameraTarget.zoom)
                .build()
            map.animateCamera(CameraUpdateFactory.newCameraPosition(pos), 500)
        }
        onDispose { }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = {
                mapView.apply {
                    getMapAsync { map ->
                        mapLibreMap = map
                        map.uiSettings.isAttributionEnabled = false
                        map.uiSettings.isLogoEnabled = false
                        map.cameraPosition = CameraPosition.Builder()
                            .target(selectedLatLng)
                            .zoom(initialZoom)
                            .build()

                        map.setStyle(Style.Builder().fromUri("asset://osm_raster_style.json")) { style ->
                            style.addSource(
                                GeoJsonSource(
                                    "picker-pin-source",
                                    buildSinglePinGeoJson(selectedLatLng),
                                ),
                            )
                            style.addLayer(
                                CircleLayer("picker-pin-layer", "picker-pin-source").withProperties(
                                    circleRadius(10f),
                                    circleColor("#FF8F00"),
                                    circleStrokeWidth(3f),
                                    circleStrokeColor("#FFFFFF"),
                                ),
                            )

                            map.addOnMapClickListener { point ->
                                currentOnLocationSelected(point)
                                true
                            }
                            styleReady = true
                        }
                    }
                }
            },
            modifier = Modifier.matchParentSize(),
        )
    }
}

private fun buildSinglePinGeoJson(latLng: LatLng): String {
    val coords = JSONArray().apply {
        put(latLng.longitude)
        put(latLng.latitude)
    }
    val geometry = JSONObject().apply {
        put("type", "Point")
        put("coordinates", coords)
    }
    val feature = JSONObject().apply {
        put("type", "Feature")
        put("geometry", geometry)
        put("properties", JSONObject())
    }
    return JSONObject().apply {
        put("type", "FeatureCollection")
        put("features", JSONArray().apply { put(feature) })
    }.toString()
}
