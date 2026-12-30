package net.robertoaiello.spiagge_italia_v2.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.Water
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import net.robertoaiello.spiagge_italia_v2.R
import net.robertoaiello.spiagge_italia_v2.data.remote.WeatherCategory
import net.robertoaiello.spiagge_italia_v2.domain.model.WeatherInfo
import net.robertoaiello.spiagge_italia_v2.ui.components.ShimmerBox
import net.robertoaiello.spiagge_italia_v2.ui.theme.SunGold
import net.robertoaiello.spiagge_italia_v2.ui.theme.seaWeatherBrush
import java.util.Locale

@Composable
internal fun WeatherTab(
    weatherState: WeatherUiState,
    onRetry: () -> Unit,
) {
    when (weatherState) {
        is WeatherUiState.Loading -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    shape = RoundedCornerShape(18.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ShimmerBox(
                        modifier = Modifier
                            .weight(1f)
                            .height(92.dp),
                    )
                    ShimmerBox(
                        modifier = Modifier
                            .weight(1f)
                            .height(92.dp),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ShimmerBox(
                        modifier = Modifier
                            .weight(1f)
                            .height(92.dp),
                    )
                    ShimmerBox(
                        modifier = Modifier
                            .weight(1f)
                            .height(92.dp),
                    )
                }
            }
        }
        is WeatherUiState.Error -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudOff,
                    contentDescription = null,
                    modifier = Modifier.size(52.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.weather_error),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onRetry) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.weather_retry))
                }
            }
        }
        is WeatherUiState.Success -> {
            WeatherContent(weather = weatherState.weather, onRefresh = onRetry)
        }
    }
}

@Composable
private fun WeatherContent(
    weather: WeatherInfo,
    onRefresh: () -> Unit,
) {
    val darkTheme = isSystemInDarkTheme()
    val sunColor = if (weather.condition.category == WeatherCategory.CLEAR && weather.isDay) {
        SunGold
    } else {
        Color.White
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(seaWeatherBrush(darkTheme))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(
                        imageVector = weatherIcon(weather.condition.category, weather.isDay),
                        contentDescription = null,
                        tint = sunColor,
                        modifier = Modifier
                            .padding(14.dp)
                            .size(40.dp),
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${weather.temperatureCelsius}°C",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )
                    Text(
                        text = stringResource(weather.condition.labelRes),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                    val extra = buildList {
                        weather.apparentTemperatureCelsius?.let {
                            add(stringResource(R.string.weather_feels_like, it))
                        }
                        if (weather.tempMinCelsius != null && weather.tempMaxCelsius != null) {
                            add(stringResource(R.string.weather_min_max, weather.tempMinCelsius, weather.tempMaxCelsius))
                        }
                    }.joinToString(" · ")
                    if (extra.isNotEmpty()) {
                        Text(
                            text = extra,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.88f),
                        )
                    }
                }
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.weather_refresh),
                        tint = Color.White,
                    )
                }
            }
        }

        val metrics = buildList {
            weather.humidityPercent?.let {
                add(Triple(Icons.Outlined.WaterDrop, stringResource(R.string.weather_humidity), "$it %"))
            }
            weather.windSpeedKmh?.let { speed ->
                val dir = weather.windDirection?.let { " $it" }.orEmpty()
                add(Triple(Icons.Outlined.Air, stringResource(R.string.weather_wind), "$speed km/h$dir"))
            }
            weather.pressureHpa?.let {
                add(Triple(Icons.Outlined.Compress, stringResource(R.string.weather_pressure), "$it hPa"))
            }
            weather.visibilityKm?.let {
                add(Triple(Icons.Outlined.Visibility, stringResource(R.string.weather_visibility), stringResource(R.string.visibility_km, it)))
            }
            weather.sunriseTime?.let {
                add(Triple(Icons.Outlined.WbSunny, stringResource(R.string.weather_sunrise), it))
            }
            weather.sunsetTime?.let {
                add(Triple(Icons.Outlined.WbTwilight, stringResource(R.string.weather_sunset), it))
            }
        }

        metrics.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                pair.forEach { (icon, label, value) ->
                    ElevatedCard(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = value,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        weather.uvIndexMax?.let { uv ->
            val uvDisplay = when {
                uv < 3.0 -> UvDisplay(
                    R.string.uv_level_low,
                    R.string.uv_tip_low,
                    MaterialTheme.colorScheme.secondaryContainer,
                    MaterialTheme.colorScheme.onSecondaryContainer,
                )
                uv < 6.0 -> UvDisplay(
                    R.string.uv_level_moderate,
                    R.string.uv_tip_moderate,
                    MaterialTheme.colorScheme.tertiaryContainer,
                    MaterialTheme.colorScheme.onTertiaryContainer,
                )
                uv < 8.0 -> UvDisplay(
                    R.string.uv_level_high,
                    R.string.uv_tip_high,
                    MaterialTheme.colorScheme.tertiaryContainer,
                    MaterialTheme.colorScheme.onTertiaryContainer,
                )
                uv < 11.0 -> UvDisplay(
                    R.string.uv_level_very_high,
                    R.string.uv_tip_very_high,
                    MaterialTheme.colorScheme.errorContainer,
                    MaterialTheme.colorScheme.onErrorContainer,
                )
                else -> UvDisplay(
                    R.string.uv_level_extreme,
                    R.string.uv_tip_extreme,
                    MaterialTheme.colorScheme.errorContainer,
                    MaterialTheme.colorScheme.onErrorContainer,
                )
            }
            val (levelRes, tipRes, bg, fg) = uvDisplay
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WbSunny,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = stringResource(R.string.weather_uv_index),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = bg,
                        ) {
                            Text(
                                text = "${String.format(Locale.US, "%.1f", uv)} · ${stringResource(levelRes)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = fg,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                    Text(
                        text = stringResource(tipRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        weather.marine?.let { marine ->
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Water,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(R.string.section_marine_conditions),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    val waveAlert = marine.waveHeightMeters?.takeIf { it >= 0.5 }
                    if (waveAlert != null) {
                        val isRough = waveAlert >= 1.25
                        val bgColor = if (isRough) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer
                        }
                        val fgColor = if (isRough) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = bgColor,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = fgColor,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(
                                        if (isRough) R.string.sea_alert_rough else R.string.sea_alert_moderate,
                                        waveAlert,
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = fgColor,
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        marine.waveHeightMeters?.let { h ->
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.marine_sea_state),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = stringResource(seaStateRes(h)),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.marine_wave_height),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                val dir = marine.waveDirection?.let { " $it" }.orEmpty()
                                Text(
                                    text = String.format(Locale.US, "%.1f m%s", h, dir),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                        }
                        marine.seaSurfaceTempCelsius?.let { t ->
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.marine_water_temp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.Thermostat,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.1f °C", t),
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Text(
            text = stringResource(R.string.weather_attribution),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}

private fun seaStateRes(waveHeightMeters: Double): Int =
    when {
        waveHeightMeters < 0.1 -> R.string.sea_state_calm
        waveHeightMeters < 0.5 -> R.string.sea_state_smooth
        waveHeightMeters < 1.25 -> R.string.sea_state_moderate
        waveHeightMeters < 2.5 -> R.string.sea_state_rough
        else -> R.string.sea_state_very_rough
    }

private fun weatherIcon(category: WeatherCategory, isDay: Boolean): ImageVector =
    when (category) {
        WeatherCategory.CLEAR -> if (isDay) Icons.Outlined.WbSunny else Icons.Outlined.NightsStay
        WeatherCategory.PARTLY_CLOUDY -> Icons.Outlined.Cloud
        WeatherCategory.CLOUDY -> Icons.Outlined.Cloud
        WeatherCategory.FOG -> Icons.Outlined.Cloud
        WeatherCategory.RAIN -> Icons.Outlined.Grain
        WeatherCategory.SNOW -> Icons.Outlined.AcUnit
        WeatherCategory.THUNDERSTORM -> Icons.Outlined.Thunderstorm
    }

private data class UvDisplay(
    val levelRes: Int,
    val tipRes: Int,
    val bg: Color,
    val fg: Color,
)
