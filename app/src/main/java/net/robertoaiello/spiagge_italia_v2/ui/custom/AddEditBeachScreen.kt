package net.robertoaiello.spiagge_italia_v2.ui.custom

import android.content.res.Configuration
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import net.robertoaiello.spiagge_italia_v2.R
import net.robertoaiello.spiagge_italia_v2.data.location.DistanceCalculator
import net.robertoaiello.spiagge_italia_v2.data.location.LocationProvider
import net.robertoaiello.spiagge_italia_v2.data.location.UserLocation
import net.robertoaiello.spiagge_italia_v2.data.remote.PlaceSuggestion
import net.robertoaiello.spiagge_italia_v2.data.repository.BeachRepository
import net.robertoaiello.spiagge_italia_v2.domain.model.Beach
import net.robertoaiello.spiagge_italia_v2.domain.model.Region
import net.robertoaiello.spiagge_italia_v2.ui.components.MapCameraTarget
import net.robertoaiello.spiagge_italia_v2.ui.components.MapLibreLocationPicker
import net.robertoaiello.spiagge_italia_v2.ui.components.SeaTopAppBar
import net.robertoaiello.spiagge_italia_v2.ui.components.UserPhotoStorage
import org.maplibre.android.geometry.LatLng
import java.io.File
import java.util.Locale

data class AddEditBeachUiState(
    val regions: List<Region> = emptyList(),
    val existingBeach: Beach? = null,
    val isLoaded: Boolean = false,
    val isLookingUpPlace: Boolean = false,
)

class AddEditBeachViewModel(
    private val beachId: Int?,
    private val repository: BeachRepository,
    private val locationProvider: LocationProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddEditBeachUiState())
    val uiState: StateFlow<AddEditBeachUiState> = _uiState
    val userLocation: StateFlow<UserLocation?> = locationProvider.location
    private var lookupJob: Job? = null

    init {
        locationProvider.refreshLocation()
        viewModelScope.launch {
            val regions = repository.observeAllRegions().first()
            val existing = beachId?.takeIf { it > 0 }?.let { id ->
                repository.observeBeachDetail(id).first()?.beach
            }
            _uiState.value = AddEditBeachUiState(
                regions = regions,
                existingBeach = existing,
                isLoaded = true,
            )
        }
    }

    fun currentLocation(): LatLng? =
        locationProvider.location.value?.let { LatLng(it.latitude, it.longitude) }

    fun lookupPlace(
        latitude: Double,
        longitude: Double,
        onResult: (PlaceSuggestion?) -> Unit,
    ) {
        lookupJob?.cancel()
        lookupJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLookingUpPlace = true)
            val result = repository.lookupPlace(latitude, longitude).getOrNull()
            _uiState.value = _uiState.value.copy(isLookingUpPlace = false)
            onResult(result)
        }
    }

    fun saveBeach(
        region: Region,
        name: String,
        province: String,
        description: String,
        latitude: Double,
        longitude: Double,
        typeIt: String,
        typeEn: String,
        managementIt: String,
        managementEn: String,
        services: String,
        servicesEn: String?,
        localPhotoPath: String,
        setPhotoAsCover: Boolean,
        onSaved: (Int) -> Unit,
    ) {
        val existing = _uiState.value.existingBeach
        val firstLocalUri = localPhotoPath
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { File(it) }
            .firstOrNull { it.exists() }
            ?.toURI()
            ?.toString()
        val resolvedCustomCover = when {
            setPhotoAsCover && firstLocalUri != null -> firstLocalUri
            !setPhotoAsCover && existing != null && firstLocalUri != null && existing.customCoverUrl == firstLocalUri -> ""
            else -> existing?.customCoverUrl ?: ""
        }
        viewModelScope.launch {
            val savedId = repository.saveUserBeach(
                id = existing?.id,
                regionId = region.id,
                regionName = region.name,
                name = name,
                province = province,
                description = description,
                latitude = latitude,
                longitude = longitude,
                typeIt = typeIt,
                typeEn = typeEn,
                managementIt = managementIt,
                managementEn = managementEn,
                services = services,
                localPhotoPath = localPhotoPath,
                isFavorite = existing?.isFavorite ?: false,
                userRating = existing?.userRating ?: 0,
                userNotes = existing?.userNotes ?: "",
                isVisited = existing?.isVisited ?: false,
                customCoverUrl = resolvedCustomCover,
                visitedAtEpochMs = existing?.visitedAtEpochMs ?: 0L,
                servicesEn = servicesEn,
            )
            onSaved(savedId)
        }
    }

    fun saveCoordinatesImmediately(latitude: Double, longitude: Double) {
        val existing = _uiState.value.existingBeach ?: return
        viewModelScope.launch {
            repository.updateBeachCoordinates(existing.id, latitude, longitude)
        }
    }

    class Factory(
        private val beachId: Int?,
        private val repository: BeachRepository,
        private val locationProvider: LocationProvider,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AddEditBeachViewModel(beachId, repository, locationProvider) as T
    }
}

private data class TypeOption(
    val labelRes: Int,
    val typeIt: String,
    val typeEn: String,
)

private data class ManagementOption(
    val labelRes: Int,
    val mgmtIt: String,
    val mgmtEn: String,
)

private val typeOptions = listOf(
    TypeOption(R.string.filter_beach, "Spiaggia", "Beach"),
    TypeOption(R.string.filter_cove, "Caletta", "Cove"),
    TypeOption(R.string.filter_cliff, "Scogliera", "Cliffs"),
    TypeOption(R.string.type_place, "Luogo", "Place"),
)

private val managementOptions = listOf(
    ManagementOption(R.string.filter_free, "Libera", "Free"),
    ManagementOption(R.string.filter_managed, "Attrezzata", "Serviced"),
    ManagementOption(R.string.management_both, "Libera / Attrezzata", "Free / Serviced"),
)

private data class ServiceOption(
    val labelRes: Int,
    val itName: String,
    val enName: String,
    val aliases: List<String> = emptyList(),
)

private val serviceOptions = listOf(
    ServiceOption(R.string.svc_bar, "Bar", "Bars", listOf("Bar", "Bars")),
    ServiceOption(R.string.svc_restaurants, "Ristoranti", "Restaurants", listOf("Ristorante")),
    ServiceOption(R.string.svc_parking, "Parcheggio", "Parking", listOf("Parcheggi")),
    ServiceOption(R.string.svc_beach_clubs, "Stabilimenti balneari", "Beach clubs", listOf("Beach service")),
    ServiceOption(R.string.svc_equipment_rental, "Noleggio attrezzature", "Equipment rental"),
    ServiceOption(R.string.svc_pedal_boat, "Noleggio pedalò", "Pedal boat rental"),
    ServiceOption(R.string.svc_boat_rental, "Noleggio imbarcazioni", "Motorboat rental", listOf("Boat rental")),
    ServiceOption(R.string.svc_hotels, "Alberghi", "Hotels", listOf("Hotel")),
    ServiceOption(R.string.svc_camping, "Campeggi", "Campgrounds"),
    ServiceOption(R.string.svc_showers, "Docce", "Showers"),
    ServiceOption(R.string.svc_lifeguard, "Bagnino", "Lifeguard"),
    ServiceOption(R.string.svc_kiosk, "Chiosco", "Kiosk", listOf("Chiosco bar")),
    ServiceOption(R.string.svc_water_sports, "Sport acquatici", "Water sports"),
    ServiceOption(R.string.svc_dog_friendly, "Accesso cani", "Dog-friendly"),
    ServiceOption(R.string.svc_wheelchair, "Accessibile in sedia a rotelle", "Wheelchair accessible"),
)

private fun parseServicesIntoSelection(raw: String): Pair<Set<Int>, String> {
    val selected = mutableSetOf<Int>()
    val extras = mutableListOf<String>()
    for (token in raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }) {
        val matchIdx = serviceOptions.indexOfFirst { opt ->
            opt.itName.equals(token, ignoreCase = true) ||
                opt.enName.equals(token, ignoreCase = true) ||
                opt.aliases.any { it.equals(token, ignoreCase = true) }
        }
        if (matchIdx >= 0) {
            selected.add(matchIdx)
        } else {
            extras.add(token)
        }
    }
    return selected to extras.joinToString(", ")
}

internal data class AutofillTextState(
    val name: String,
    val province: String,
    val description: String,
    val nameEditedManually: Boolean,
    val descriptionEditedManually: Boolean,
)

internal fun applyPlaceSuggestionToText(
    current: AutofillTextState,
    suggestion: PlaceSuggestion?,
    forceOverwrite: Boolean,
): AutofillTextState {
    val nextName = if (forceOverwrite || !current.nameEditedManually) {
        suggestion?.suggestedName.orEmpty()
    } else {
        current.name
    }
    val nextDescription = if (forceOverwrite || !current.descriptionEditedManually) {
        suggestion?.description.orEmpty()
    } else {
        current.description
    }
    val nextProvince = suggestion?.province?.takeIf { it.isNotBlank() }
        ?: if (forceOverwrite) "" else current.province
    return AutofillTextState(
        name = nextName,
        province = nextProvince,
        description = nextDescription,
        nameEditedManually = if (forceOverwrite) false else current.nameEditedManually,
        descriptionEditedManually = if (forceOverwrite) false else current.descriptionEditedManually,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditBeachScreen(
    viewModel: AddEditBeachViewModel,
    onBack: () -> Unit,
    onSaved: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val liveLocation by viewModel.userLocation.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    var initialized by remember { mutableStateOf(false) }
    var userPickedLocation by remember { mutableStateOf(false) }
    var autoFilledFromLiveGps by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var province by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var nameEditedManually by remember { mutableStateOf(false) }
    var descriptionEditedManually by remember { mutableStateOf(false) }
    var services by remember { mutableStateOf("") }
    var selectedServiceIndices by remember { mutableStateOf(emptySet<Int>()) }
    var selectedRegion by remember { mutableStateOf<Region?>(null) }
    var regionMenuExpanded by remember { mutableStateOf(false) }
    var selectedTypeIndex by remember { mutableIntStateOf(0) }
    var selectedMgmtIndex by remember { mutableIntStateOf(0) }

    var latitude by remember { mutableDoubleStateOf(41.9028) }
    var longitude by remember { mutableDoubleStateOf(12.4964) }
    var latText by remember { mutableStateOf("41.90280") }
    var lonText by remember { mutableStateOf("12.49640") }
    var cameraTarget by remember { mutableStateOf<MapCameraTarget?>(null) }
    var cameraRequestKey by remember { mutableIntStateOf(0) }

    var localPhotoPath by remember { mutableStateOf("") }
    var setPhotoAsCover by remember { mutableStateOf(false) }
    var showFullScreenMap by remember { mutableStateOf(false) }
    var pendingPhotoFile by remember { mutableStateOf<File?>(null) }
    val scope = rememberCoroutineScope()

    fun triggerLookup(lat: Double, lon: Double, showToast: Boolean, forceOverwrite: Boolean) {
        viewModel.lookupPlace(lat, lon) { suggestion ->
            val updated = applyPlaceSuggestionToText(
                current = AutofillTextState(
                    name = name,
                    province = province,
                    description = description,
                    nameEditedManually = nameEditedManually,
                    descriptionEditedManually = descriptionEditedManually,
                ),
                suggestion = suggestion,
                forceOverwrite = forceOverwrite,
            )
            name = updated.name
            province = updated.province
            description = updated.description
            nameEditedManually = updated.nameEditedManually
            descriptionEditedManually = updated.descriptionEditedManually

            val matchedRegion = matchRegion(
                rawRegionName = suggestion?.regionName,
                latitude = lat,
                longitude = lon,
                regions = viewModel.uiState.value.regions,
            )
            if (matchedRegion != null) {
                selectedRegion = matchedRegion
            }

            if (suggestion != null && suggestion.hasAnyData()) {
                if (showToast) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.autofill_success),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            } else if (showToast) {
                Toast.makeText(
                    context,
                    context.getString(R.string.autofill_empty),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    LaunchedEffect(state.isLoaded) {
        if (state.isLoaded && !initialized) {
            val existing = state.existingBeach
            val gps = viewModel.currentLocation()
            if (existing != null) {
                name = existing.name
                province = existing.province
                description = existing.description
                nameEditedManually = existing.name.isNotBlank()
                descriptionEditedManually = existing.description.isNotBlank()
                val (parsedIndices, extraServices) = parseServicesIntoSelection(existing.services)
                selectedServiceIndices = parsedIndices
                services = extraServices
                selectedRegion = state.regions.firstOrNull { it.id == existing.regionId }
                    ?: state.regions.firstOrNull()
                selectedTypeIndex = typeOptions.indexOfFirst {
                    it.typeEn.equals(existing.typeRawEn, ignoreCase = true)
                }.takeIf { it >= 0 } ?: 0
                selectedMgmtIndex = managementOptions.indexOfFirst {
                    it.mgmtEn.equals(existing.managementRawEn, ignoreCase = true)
                }.takeIf { it >= 0 } ?: 0
                latitude = existing.latitude
                longitude = existing.longitude
                localPhotoPath = existing.localPhotoPath
                val firstLocalUri = existing.localPhotoPaths
                    .map { File(it) }
                    .firstOrNull { it.exists() }
                    ?.toURI()
                    ?.toString()
                setPhotoAsCover = firstLocalUri != null && existing.customCoverUrl == firstLocalUri
            } else {
                selectedRegion = state.regions.firstOrNull()
                if (gps != null) {
                    latitude = gps.latitude
                    longitude = gps.longitude
                } else if (selectedRegion != null) {
                    latitude = selectedRegion!!.latitude
                    longitude = selectedRegion!!.longitude
                }
            }
            latText = String.format(Locale.US, "%.5f", latitude)
            lonText = String.format(Locale.US, "%.5f", longitude)
            cameraRequestKey++
            cameraTarget = MapCameraTarget(latitude, longitude, if (existing != null || gps != null) 13.0 else 6.5, cameraRequestKey)
            initialized = true
            if (existing == null && gps != null) {
                autoFilledFromLiveGps = true
                triggerLookup(latitude, longitude, showToast = false, forceOverwrite = false)
            }
        }
    }

    LaunchedEffect(state.isLoaded, liveLocation) {
        val gps = liveLocation
        if (state.isLoaded && state.existingBeach == null && !userPickedLocation && !autoFilledFromLiveGps && gps != null) {
            autoFilledFromLiveGps = true
            latitude = gps.latitude
            longitude = gps.longitude
            latText = String.format(Locale.US, "%.5f", latitude)
            lonText = String.format(Locale.US, "%.5f", longitude)
            cameraRequestKey++
            cameraTarget = MapCameraTarget(latitude, longitude, 13.0, cameraRequestKey)
            triggerLookup(latitude, longitude, showToast = false, forceOverwrite = false)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        if (success) {
            val file = pendingPhotoFile
            if (file != null && file.exists()) {
                val existing = localPhotoPath.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
                localPhotoPath = (listOf(file.absolutePath) + existing).distinct().joinToString("\n")
                setPhotoAsCover = true
            }
        }
    }

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val copiedPath = UserPhotoStorage.copyFromUri(context, uri)
            if (copiedPath != null) {
                val existing = localPhotoPath.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
                localPhotoPath = (listOf(copiedPath) + existing).distinct().joinToString("\n")
                setPhotoAsCover = true
            }
        }
    }

    val isEditing = state.existingBeach != null

    if (showFullScreenMap) {
        FullScreenMapPickerView(
            initialLat = latitude,
            initialLon = longitude,
            onUseGps = { viewModel.currentLocation() },
            onConfirm = { pickedLat, pickedLon ->
                userPickedLocation = true
                latitude = pickedLat
                longitude = pickedLon
                latText = String.format(Locale.US, "%.5f", latitude)
                lonText = String.format(Locale.US, "%.5f", longitude)
                cameraRequestKey++
                cameraTarget = MapCameraTarget(latitude, longitude, 15.0, cameraRequestKey)
                showFullScreenMap = false
                if (isEditing) {
                    viewModel.saveCoordinatesImmediately(latitude, longitude)
                } else {
                    triggerLookup(latitude, longitude, showToast = false, forceOverwrite = false)
                }
                Toast.makeText(
                    context,
                    context.getString(R.string.coordinates_saved_toast),
                    Toast.LENGTH_SHORT,
                ).show()
            },
            onDismiss = { showFullScreenMap = false },
            modifier = modifier,
        )
        return
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            SeaTopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (isEditing) R.string.edit_beach_title else R.string.add_beach_title,
                        ),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        val locationSection: @Composable () -> Unit = {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.add_beach_location_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                val gps = viewModel.currentLocation()
                                if (gps != null) {
                                    latitude = gps.latitude
                                    longitude = gps.longitude
                                    latText = String.format(Locale.US, "%.5f", latitude)
                                    lonText = String.format(Locale.US, "%.5f", longitude)
                                    cameraRequestKey++
                                    cameraTarget = MapCameraTarget(latitude, longitude, 14.0, cameraRequestKey)
                                    if (!isEditing) {
                                        triggerLookup(latitude, longitude, showToast = false, forceOverwrite = false)
                                    }
                                } else {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.add_beach_gps_unavailable),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.add_beach_use_gps))
                        }

                        OutlinedButton(
                            enabled = !state.isLookingUpPlace,
                            onClick = {
                                triggerLookup(latitude, longitude, showToast = true, forceOverwrite = true)
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            if (state.isLookingUpPlace) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_autofill_from_map))
                        }
                    }

                    Text(
                        text = stringResource(R.string.add_beach_map_tap_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    ) {
                        MapLibreLocationPicker(
                            selectedLatLng = LatLng(latitude, longitude),
                            cameraTarget = cameraTarget,
                            onLocationSelected = { point ->
                                userPickedLocation = true
                                latitude = point.latitude
                                longitude = point.longitude
                                latText = String.format(Locale.US, "%.5f", latitude)
                                lonText = String.format(Locale.US, "%.5f", longitude)
                                if (!isEditing) {
                                    triggerLookup(latitude, longitude, showToast = false, forceOverwrite = false)
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                        Surface(
                            onClick = { showFullScreenMap = true },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.OpenInFull,
                                    contentDescription = stringResource(R.string.action_expand_map),
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = stringResource(R.string.action_expand_map),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = latText,
                            onValueChange = { raw ->
                                latText = raw
                                raw.replace(',', '.').toDoubleOrNull()?.let { parsed ->
                                    if (parsed in -90.0..90.0) latitude = parsed
                                }
                            },
                            label = { Text(stringResource(R.string.add_beach_lat_label)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        )
                        OutlinedTextField(
                            value = lonText,
                            onValueChange = { raw ->
                                lonText = raw
                                raw.replace(',', '.').toDoubleOrNull()?.let { parsed ->
                                    if (parsed in -180.0..180.0) longitude = parsed
                                }
                            },
                            label = { Text(stringResource(R.string.add_beach_lon_label)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        )
                    }
                }
            }
        }

        val detailsSection: @Composable () -> Unit = {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    nameEditedManually = it.isNotBlank()
                },
                label = { Text(stringResource(R.string.add_beach_name_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
            )

            ExposedDropdownMenuBox(
                expanded = regionMenuExpanded,
                onExpandedChange = { regionMenuExpanded = !regionMenuExpanded },
            ) {
                OutlinedTextField(
                    value = selectedRegion?.name.orEmpty(),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.detail_region)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = regionMenuExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    shape = RoundedCornerShape(12.dp),
                )
                ExposedDropdownMenu(
                    expanded = regionMenuExpanded,
                    onDismissRequest = { regionMenuExpanded = false },
                ) {
                    state.regions.forEach { region ->
                        DropdownMenuItem(
                            text = { Text(region.name) },
                            onClick = {
                                selectedRegion = region
                                regionMenuExpanded = false
                            },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = province,
                onValueChange = { province = it },
                label = { Text(stringResource(R.string.add_beach_province_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
            )

            Text(
                text = stringResource(R.string.detail_type),
                style = MaterialTheme.typography.labelLarge,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                typeOptions.forEachIndexed { index, opt ->
                    FilterChip(
                        selected = selectedTypeIndex == index,
                        onClick = { selectedTypeIndex = index },
                        label = { Text(stringResource(opt.labelRes)) },
                    )
                }
            }

            Text(
                text = stringResource(R.string.detail_management),
                style = MaterialTheme.typography.labelLarge,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                managementOptions.forEachIndexed { index, opt ->
                    FilterChip(
                        selected = selectedMgmtIndex == index,
                        onClick = { selectedMgmtIndex = index },
                        label = { Text(stringResource(opt.labelRes)) },
                    )
                }
            }

            Text(
                text = stringResource(R.string.detail_services),
                style = MaterialTheme.typography.labelLarge,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                serviceOptions.forEachIndexed { index, opt ->
                    val isSelected = index in selectedServiceIndices
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedServiceIndices = if (isSelected) {
                                selectedServiceIndices - index
                            } else {
                                selectedServiceIndices + index
                            }
                        },
                        label = { Text(stringResource(opt.labelRes)) },
                    )
                }
            }

            OutlinedTextField(
                value = services,
                onValueChange = { services = it },
                label = { Text(stringResource(R.string.add_beach_other_services_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
            )

            OutlinedTextField(
                value = description,
                onValueChange = {
                    description = it
                    descriptionEditedManually = it.isNotBlank()
                },
                label = { Text(stringResource(R.string.add_beach_description_label)) },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
            )

            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.add_beach_photo_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.add_beach_photo_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val previewFile = localPhotoPath
                        .lineSequence()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .map { File(it) }
                        .firstOrNull { it.exists() }

                    if (previewFile != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        ) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(previewFile)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            IconButton(
                                onClick = {
                                    val remaining = localPhotoPath
                                        .lineSequence()
                                        .map { it.trim() }
                                        .filter { it.isNotEmpty() && it != previewFile.absolutePath }
                                        .joinToString("\n")
                                    localPhotoPath = remaining
                                    if (remaining.isBlank()) setPhotoAsCover = false
                                },
                                modifier = Modifier.align(Alignment.TopEnd),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.photos_close),
                                    tint = Color.White,
                                )
                            }
                        }
                        FilterChip(
                            selected = setPhotoAsCover,
                            onClick = { setPhotoAsCover = !setPhotoAsCover },
                            label = { Text(stringResource(R.string.action_set_as_cover)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Image,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                val (photoFile, uri) = UserPhotoStorage.createCameraPhoto(context)
                                pendingPhotoFile = photoFile
                                takePictureLauncher.launch(uri)
                            },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        ) {
                            Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.add_beach_take_photo))
                        }
                        OutlinedButton(
                            onClick = {
                                pickMediaLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        ) {
                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_pick_gallery))
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val region = selectedRegion ?: return@Button
                    if (name.isBlank()) {
                        Toast.makeText(
                            context,
                            context.getString(R.string.add_beach_name_required),
                            Toast.LENGTH_SHORT,
                        ).show()
                        return@Button
                    }
                    val typeOpt = typeOptions[selectedTypeIndex]
                    val mgmtOpt = managementOptions[selectedMgmtIndex]
                    val extraTokens = services.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    val servicesItJoined = (selectedServiceIndices.sorted().map { serviceOptions[it].itName } + extraTokens)
                        .distinct()
                        .joinToString(", ")
                    val servicesEnJoined = (selectedServiceIndices.sorted().map { serviceOptions[it].enName } + extraTokens)
                        .distinct()
                        .joinToString(", ")
                    viewModel.saveBeach(
                        region = region,
                        name = name,
                        province = province,
                        description = description,
                        latitude = latitude,
                        longitude = longitude,
                        typeIt = typeOpt.typeIt,
                        typeEn = typeOpt.typeEn,
                        managementIt = mgmtOpt.mgmtIt,
                        managementEn = mgmtOpt.mgmtEn,
                        services = servicesItJoined,
                        servicesEn = servicesEnJoined,
                        localPhotoPath = localPhotoPath,
                        setPhotoAsCover = setPhotoAsCover,
                        onSaved = { id ->
                            Toast.makeText(
                                context,
                                context.getString(R.string.add_beach_saved),
                                Toast.LENGTH_SHORT,
                            ).show()
                            onSaved(id)
                        },
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_save_beach))
            }
        }

        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.48f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    locationSection()
                }
                Column(
                    modifier = Modifier
                        .weight(0.52f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    detailsSection()
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                locationSection()
                detailsSection()
            }
        }
    }
}

@Composable
private fun FullScreenMapPickerView(
    initialLat: Double,
    initialLon: Double,
    onUseGps: () -> LatLng?,
    onConfirm: (Double, Double) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var tempLat by remember { mutableDoubleStateOf(initialLat) }
    var tempLon by remember { mutableDoubleStateOf(initialLon) }
    var tempCameraKey by remember { mutableIntStateOf(1) }
    var tempCameraTarget by remember {
        mutableStateOf<MapCameraTarget?>(MapCameraTarget(initialLat, initialLon, 15.0, 1))
    }

    BackHandler(onBack = onDismiss)

    Scaffold(
        modifier = modifier,
        topBar = {
            SeaTopAppBar(
                title = { Text(stringResource(R.string.add_beach_location_title)) },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.photos_close),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val gps = onUseGps()
                            if (gps != null) {
                                tempLat = gps.latitude
                                tempLon = gps.longitude
                                tempCameraKey++
                                tempCameraTarget = MapCameraTarget(tempLat, tempLon, 15.5, tempCameraKey)
                            } else {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.add_beach_gps_unavailable),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MyLocation,
                            contentDescription = stringResource(R.string.add_beach_use_gps),
                        )
                    }
                    TextButton(onClick = { onConfirm(tempLat, tempLon) }) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.action_done),
                            color = Color.White,
                        )
                    }
                },
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 4.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = String.format(Locale.US, "%.5f, %.5f", tempLat, tempLon),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = stringResource(R.string.add_beach_map_tap_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = { onConfirm(tempLat, tempLon) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_save_coordinates))
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            MapLibreLocationPicker(
                selectedLatLng = LatLng(tempLat, tempLon),
                initialZoom = 15.0,
                cameraTarget = tempCameraTarget,
                onLocationSelected = { point ->
                    tempLat = point.latitude
                    tempLon = point.longitude
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

internal fun matchRegion(
    rawRegionName: String?,
    latitude: Double,
    longitude: Double,
    regions: List<Region>,
): Region? {
    if (regions.isEmpty()) return null
    fun normalize(value: String): String =
        value.lowercase(Locale.ROOT)
            .replace('-', ' ')
            .replace('/', ' ')
            .replace("'", " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    val aliases = mapOf(
        "apulia" to "puglia",
        "sicily" to "sicilia",
        "sardinia" to "sardegna",
        "tuscany" to "toscana",
        "lombardy" to "lombardia",
        "piedmont" to "piemonte",
        "aosta valley" to "valle d aosta",
        "valle d aosta vallee d aoste" to "valle d aosta",
        "trentino south tyrol" to "trentino alto adige",
        "trentino alto adige sudtirol" to "trentino alto adige",
    )

    val raw = rawRegionName?.trim()?.takeIf { it.isNotEmpty() }
    if (raw != null) {
        val normRaw = normalize(raw)
        val candidates = listOfNotNull(
            aliases[normRaw],
            normRaw,
            raw.substringBefore('/').trim().let { normalize(it) },
        )
        for (candidate in candidates) {
            val matched = regions.firstOrNull { reg ->
                val normReg = normalize(reg.name)
                normReg == candidate || candidate.contains(normReg) || normReg.contains(candidate)
            }
            if (matched != null) return matched
        }
    }

    return regions.minByOrNull { reg ->
        DistanceCalculator.distanceKm(latitude, longitude, reg.latitude, reg.longitude)
    }
}
