package com.example.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.i18n.appString
import com.example.ui.theme.BrandPetrol

/**
 * Displays the official Notification Saver application logo consistently
 * across the Splash Screen, Dashboard header, and About Page.
 */
@Composable
fun BrandLogo(
    size: Dp,
    cornerRadius: Dp = size * 0.24f,
    shadowElevation: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_app_logo)
    } else {
        null
    }

    Surface(
        modifier = modifier.size(size),
        shape = shape,
        color = BrandPetrol,
        shadowElevation = shadowElevation,
    ) {
        AsyncImage(
            model = R.drawable.img_app_logo,
            contentDescription = appString(R.string.cd_app_logo),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(shape),
        )
    }
}
