package net.robertoaiello.spiagge_italia_v2.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import coil.request.ImageRequest
import net.robertoaiello.spiagge_italia_v2.R
import java.io.File

/**
 * Renders the local offline beach thumbnail as an instant base layer and
 * smoothly crossfades the HD cover image on top when available.
 */
@Composable
fun BeachThumbnailImage(
    thumbnailAsset: String,
    hdUrl: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    localPhotoPath: String? = null,
) {
    val context = LocalContext.current
    val offlineModel: Any = if (thumbnailAsset.isNotEmpty()) {
        "file:///android_asset/$thumbnailAsset"
    } else {
        R.drawable.img_default
    }
    val localFile = localPhotoPath
        ?.lineSequence()
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        ?.map { File(it) }
        ?.firstOrNull { it.exists() }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(offlineModel)
                .crossfade(true)
                .build(),
            contentDescription = contentDescription,
            placeholder = painterResource(R.drawable.img_default),
            error = painterResource(R.drawable.img_default),
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        if (!hdUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(hdUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
        if (localFile != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(localFile)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}
