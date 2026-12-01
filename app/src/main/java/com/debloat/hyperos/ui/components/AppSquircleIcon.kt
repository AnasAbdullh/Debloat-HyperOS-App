package com.debloat.hyperos.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.debloat.hyperos.core.image.AppIconRequest
import com.debloat.hyperos.ui.theme.DebloatTheme

@Composable
fun AppSquircleIcon(
    packageName: String,
    contentDescription: String,
    versionCode: Long,
    size: Dp = 44.dp,
    cornerRadius: Dp = 12.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val sizePx = with(density) { size.roundToPx() }.coerceAtLeast(1)
    val shape = RoundedCornerShape(cornerRadius)

    SubcomposeAsyncImage(
        model = ImageRequest.Builder(context)
            .data(AppIconRequest(packageName = packageName, versionCode = versionCode))
            .size(sizePx, sizePx)
            .build(),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(shape),
        loading = {
            FallbackSquircleBadge(shape = shape, iconSize = size * 0.5f)
        },
        error = {
            FallbackSquircleBadge(shape = shape, iconSize = size * 0.5f)
        }
    )
}

@Composable
private fun FallbackSquircleBadge(
    shape: RoundedCornerShape,
    iconSize: Dp
) {
    val colors = DebloatTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surfaceContainerHigh, shape)
            .border(1.dp, colors.outlineSubtle, shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Android,
            contentDescription = null,
            tint = colors.onSurfaceSecondary,
            modifier = Modifier.size(iconSize)
        )
    }
}
