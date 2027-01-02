package com.ruakstudio.arkeditor.ui.brand

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ruakstudio.arkeditor.R

/**
 * The ARK Editor liquid-glass emblem on an obsidian brand plate.
 *
 * The approved logo artwork is silver-on-transparent, so it is always presented on
 * a dark frosted plate. That keeps it crisp in Light mode, Dark mode and on the
 * splash without shipping a second, recoloured logo.
 */
@Composable
fun ArkBrandLogo(
    modifier: Modifier = Modifier,
    logoHeight: Dp = 92.dp,
    showPlate: Boolean = true,
    contentDescription: String = "ARK Editor",
) {
    val plate = RoundedCornerShape(22.dp)
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (showPlate) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(plate)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF161E38), Color(0xFF070A16)),
                        ),
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.18f), plate),
            )
        }
        Image(
            painter = painterResource(R.drawable.ark_logo_nextgen),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .height(logoHeight)
                .padding(if (showPlate) 14.dp else 0.dp),
        )
    }
}