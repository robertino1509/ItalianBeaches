package net.robertoaiello.spiagge_italia_v2.ui.detail

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed as lazyRowItemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.launch
import net.robertoaiello.spiagge_italia_v2.R
import net.robertoaiello.spiagge_italia_v2.domain.model.Beach
import net.robertoaiello.spiagge_italia_v2.domain.model.BeachPhoto
import net.robertoaiello.spiagge_italia_v2.ui.components.ShimmerBox
import net.robertoaiello.spiagge_italia_v2.ui.components.UserPhotoStorage
import java.io.File

@Composable
internal fun PhotosTab(
    beach: Beach,
    photosState: PhotosUiState,
    onRefresh: () -> Unit,
    onAddLocalPhoto: (String) -> Unit,
    onRemoveLocalPhoto: (String) -> Unit,
    onSetAsCover: (String) -> Unit,
    onRestoreDefaultCover: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val offlineModel: Any = if (beach.thumbnailAsset.isNotEmpty()) {
        "file:///android_asset/${beach.thumbnailAsset}"
    } else {
        R.drawable.img_default
    }
    val defaultOfflineUrl = if (beach.thumbnailAsset.isNotEmpty()) {
        "file:///android_asset/${beach.thumbnailAsset}"
    } else {
        ""
    }
    var lightboxPhotos by remember { mutableStateOf<List<BeachPhoto>?>(null) }
    var lightboxInitialIndex by remember { mutableIntStateOf(0) }
    var pendingPhotoFile by remember { mutableStateOf<File?>(null) }

    val personalEntries = remember(beach.localPhotoPaths, beach.name) {
        beach.localPhotoPaths
            .map { path -> path to File(path) }
            .filter { (_, file) -> file.exists() }
            .map { (path, file) ->
                val uri = file.toURI().toString()
                path to BeachPhoto(
                    thumbnailUrl = uri,
                    fullUrl = uri,
                    title = beach.name,
                    author = "",
                    license = "",
                )
            }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val file = pendingPhotoFile
        if (success && file != null && file.exists()) {
            onAddLocalPhoto(file.absolutePath)
            Toast.makeText(context, context.getString(R.string.photo_added_toast), Toast.LENGTH_SHORT).show()
        }
    }

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val copied = UserPhotoStorage.copyFromUri(context, uri, prefix = "beach_${beach.id}")
            if (copied != null) {
                onAddLocalPhoto(copied)
                Toast.makeText(context, context.getString(R.string.photo_added_toast), Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            ),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.section_my_photos),
                    style = MaterialTheme.typography.titleMedium,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val (file, uri) = UserPhotoStorage.createCameraPhoto(context, prefix = "beach_${beach.id}")
                            pendingPhotoFile = file
                            takePictureLauncher.launch(uri)
                        },
                        modifier = Modifier.weight(1f),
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
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_pick_gallery))
                    }
                }
                if (personalEntries.isEmpty()) {
                    Text(
                        text = stringResource(R.string.my_photos_empty_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    val personalPhotos = personalEntries.map { it.second }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        lazyRowItemsIndexed(personalEntries, key = { _, item -> item.first }) { index, (path, photo) ->
                            Box(modifier = Modifier.size(width = 120.dp, height = 92.dp)) {
                                ElevatedCard(
                                    onClick = {
                                        lightboxPhotos = personalPhotos
                                        lightboxInitialIndex = index
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(photo.thumbnailUrl)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = photo.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                if (photo.fullUrl == beach.customCoverUrl) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(4.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.badge_cover),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Surface(
                                    onClick = {
                                        if (photo.fullUrl == beach.customCoverUrl) {
                                            onRestoreDefaultCover()
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.cover_restored_toast),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        } else {
                                            onSetAsCover(photo.fullUrl)
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.cover_updated_toast),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        }
                                    },
                                    shape = CircleShape,
                                    color = if (photo.fullUrl == beach.customCoverUrl) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        Color.Black.copy(alpha = 0.65f)
                                    },
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(4.dp)
                                        .size(24.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (photo.fullUrl == beach.customCoverUrl) {
                                                Icons.Filled.Star
                                            } else {
                                                Icons.Outlined.Image
                                            },
                                            contentDescription = stringResource(R.string.action_set_as_cover),
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                                Surface(
                                    onClick = { onRemoveLocalPhoto(path) },
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.65f),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(24.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = stringResource(R.string.action_delete_beach),
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (beach.customCoverUrl.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                OutlinedButton(
                    onClick = {
                        onRestoreDefaultCover()
                        Toast.makeText(
                            context,
                            context.getString(R.string.cover_restored_toast),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                ) {
                    Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_restore_default_cover))
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.photos_attribution),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onRefresh) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = stringResource(R.string.photos_refresh),
                )
            }
        }

        val openOffline = {
            if (beach.thumbnailAsset.isNotEmpty()) {
                lightboxPhotos = listOf(
                    BeachPhoto(
                        thumbnailUrl = offlineModel.toString(),
                        fullUrl = offlineModel.toString(),
                        title = beach.name,
                        author = "",
                        license = "",
                    ),
                )
                lightboxInitialIndex = 0
            }
        }

        when (photosState) {
            is PhotosUiState.Loading -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 156.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(6) {
                        ShimmerBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1.3f),
                        )
                    }
                }
            }
            is PhotosUiState.Error -> {
                OfflinePhotoFallback(
                    beachName = beach.name,
                    offlineModel = offlineModel,
                    onClick = openOffline,
                )
            }
            is PhotosUiState.Success -> {
                if (photosState.photos.isEmpty()) {
                    OfflinePhotoFallback(
                        beachName = beach.name,
                        offlineModel = offlineModel,
                        onClick = openOffline,
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 156.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(photosState.photos, key = { _, photo -> photo.fullUrl }) { index, photo ->
                            ElevatedCard(
                                onClick = {
                                    lightboxPhotos = photosState.photos
                                    lightboxInitialIndex = index
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.elevatedCardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                ),
                            ) {
                                Box {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(photo.thumbnailUrl)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = photo.title,
                                        placeholder = painterResource(R.drawable.img_default),
                                        error = painterResource(R.drawable.img_default),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1.3f),
                                    )
                                    if (photo.fullUrl == beach.customCoverUrl) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(6.dp),
                                        ) {
                                            Text(
                                                text = stringResource(R.string.badge_cover),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    lightboxPhotos?.let { photos ->
        PhotoLightboxDialog(
            photos = photos,
            initialIndex = lightboxInitialIndex,
            currentCustomCoverUrl = beach.customCoverUrl,
            defaultOfflineUrl = defaultOfflineUrl,
            onSetAsCover = { url ->
                onSetAsCover(url)
                Toast.makeText(context, context.getString(R.string.cover_updated_toast), Toast.LENGTH_SHORT).show()
            },
            onRestoreDefaultCover = {
                onRestoreDefaultCover()
                Toast.makeText(context, context.getString(R.string.cover_restored_toast), Toast.LENGTH_SHORT).show()
            },
            onDismiss = { lightboxPhotos = null },
        )
    }
}

@Composable
private fun PhotoLightboxDialog(
    photos: List<BeachPhoto>,
    initialIndex: Int,
    currentCustomCoverUrl: String,
    defaultOfflineUrl: String,
    onSetAsCover: (String) -> Unit,
    onRestoreDefaultCover: () -> Unit,
    onDismiss: () -> Unit,
) {
    val safeInitial = initialIndex.coerceIn(0, (photos.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { photos.size })
    val currentPhoto = photos.getOrNull(pagerState.currentPage) ?: return

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f)),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val photo = photos[page]
                ZoomablePhoto(
                    imageUrl = photo.fullUrl,
                    contentDescription = photo.title,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            if (photos.size > 1) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(16.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.6f),
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${photos.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.photos_close),
                    tint = Color.White,
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (currentPhoto.title.isNotBlank()) {
                    Text(
                        text = currentPhoto.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                }
                val credit = listOf(currentPhoto.author, currentPhoto.license)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                if (credit.isNotBlank()) {
                    Text(
                        text = credit,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
                val isCurrentCover = currentCustomCoverUrl.isNotBlank() &&
                    currentPhoto.fullUrl == currentCustomCoverUrl
                val isDefaultOffline = defaultOfflineUrl.isNotBlank() &&
                    currentPhoto.fullUrl == defaultOfflineUrl
                if (isCurrentCover || (isDefaultOffline && currentCustomCoverUrl.isNotBlank())) {
                    OutlinedButton(
                        onClick = onRestoreDefaultCover,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    ) {
                        Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_restore_default_cover))
                    }
                } else if (!isDefaultOffline && currentPhoto.fullUrl.isNotBlank()) {
                    Button(
                        onClick = { onSetAsCover(currentPhoto.fullUrl) },
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_set_as_cover))
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomablePhoto(
    imageUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var scale by remember(imageUrl) { mutableFloatStateOf(1f) }
    var offset by remember(imageUrl) { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .pointerInput(imageUrl) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1.05f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                        }
                    },
                )
            }
            .pointerInput(imageUrl) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pointerCount = event.changes.count { it.pressed }
                        if (pointerCount >= 2 || scale > 1.02f) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val newScale = (scale * zoomChange).coerceIn(1f, 4f)
                            val maxOffsetX = (size.width * (newScale - 1f)) / 2f
                            val maxOffsetY = (size.height * (newScale - 1f)) / 2f
                            scale = newScale
                            offset = if (newScale <= 1.02f) {
                                Offset.Zero
                            } else {
                                Offset(
                                    x = (offset.x + panChange.x).coerceIn(-maxOffsetX, maxOffsetX),
                                    y = (offset.y + panChange.y).coerceIn(-maxOffsetY, maxOffsetY),
                                )
                            }
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(imageUrl)
                .crossfade(true)
                .build(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
        )
    }
}

@Composable
private fun OfflinePhotoFallback(
    beachName: String,
    offlineModel: Any,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ElevatedCard(
            onClick = onClick,
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            ),
        ) {
            Box {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(offlineModel)
                        .crossfade(true)
                        .build(),
                    contentDescription = beachName,
                    placeholder = painterResource(R.drawable.img_default),
                    error = painterResource(R.drawable.img_default),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                )
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.photos_offline_badge),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
        Text(
            text = stringResource(R.string.photos_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
