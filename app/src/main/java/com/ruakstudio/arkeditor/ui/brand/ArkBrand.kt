package com.ruakstudio.arkeditor.ui.brand

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
 * Compact square 3D liquid-glass emblem mark (`ark_logo_mark.webp`) for headers,
 * badges, and compact brand slots.
 */
@Composable
fun ArkBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    showPlate: Boolean = true,
    contentDescription: String = "ARK Editor",
) {
    val plateCorner = (size.value * 0.28f).dp
    val plate = RoundedCornerShape(plateCorner)
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        if (showPlate) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(plate)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF1E2747), Color(0xFF0A0E1D), Color(0xFF060913)),
                        ),
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.50f),
                                Color(0xFF56D8FF).copy(alpha = 0.22f),
                                Color(0xFF8B6BFF).copy(alpha = 0.35f),
                            ),
                        ),
                        shape = plate,
                    ),
            )
            // Subtle 3D top glass reflection sheen
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(size * 0.44f)
                    .align(Alignment.TopCenter)
                    .clip(RoundedCornerShape(topStart = plateCorner, topEnd = plateCorner))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                        ),
                    ),
            )
        }
        Image(
            painter = painterResource(R.drawable.ark_logo_mark),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(if (showPlate) 4.dp else 0.dp),
        )
    }
}

/**
 * Full ARK Editor 3D glass clapper + wordmark lockup (`ark_logo_nextgen.webp`)
 * presented on a reflective dark obsidian glass plate for About, Pro, and hero cards.
 */
@Composable
fun ArkBrandLogo(
    modifier: Modifier = Modifier,
    logoHeight: Dp = 112.dp,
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
                            colors = listOf(Color(0xFF1A2240), Color(0xFF0A0E1E), Color(0xFF060812)),
                        ),
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.45f),
                                Color(0xFF3FE0FF).copy(alpha = 0.16f),
                                Color(0xFFFFB86B).copy(alpha = 0.24f),
                            ),
                        ),
                        shape = plate,
                    ),
            )
            // Top curved specular reflection band
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(logoHeight * 0.36f)
                    .align(Alignment.TopCenter)
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                        ),
                    ),
            )
        }
        Image(
            painter = painterResource(R.drawable.ark_logo_nextgen),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .height(logoHeight)
                .padding(if (showPlate) 12.dp else 0.dp),
        )
    }
}