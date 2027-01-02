package com.ruakstudio.arkeditor.ui.pro

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ruakstudio.arkeditor.R
import com.ruakstudio.arkeditor.ui.glass.LiquidGlassCard
import com.ruakstudio.arkeditor.ui.glass.LiquidPill
import com.ruakstudio.arkeditor.ui.theme.ArkFonts
import com.ruakstudio.arkeditor.ui.theme.LocalArkTheme

/**
 * "ARK Pro — Coming Soon" sheet.
 *
 * Replaces every dead-end billing path: tapping a Pro badge, an Upgrade button or
 * a locked Pro item opens this honest sheet instead of a "payment not available"
 * error. Nothing is charged and no fake checkout is shown.
 */
@Composable
fun ProComingSoonSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalArkTheme.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                tint = theme.spec.panelHighest.copy(alpha = 0.96f),
                contentPadding = PaddingValues(22.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Glossy "Coming Soon" pill.
                    Box(
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(listOf(Color(0xFFFFD98A), Color(0xFFFF9A4D), Color(0xFFFF5FD2))),
                                RoundedCornerShape(50),
                            )
                            .padding(horizontal = 16.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = "COMING SOON",
                            fontFamily = ArkFonts.Display,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            letterSpacing = 1.4.sp,
                            color = Color(0xFF2A1206),
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.WorkspacePremium, null, tint = Color(0xFFFFC247), modifier = Modifier.size(22.dp))
                        Text("ARK Pro", fontFamily = ArkFonts.Display, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = theme.spec.text)
                    }

                    Text(
                        text = "Pro is in its final build stage. Nothing is charged today — when it ships you will unlock every tool below with one purchase.",
                        fontFamily = ArkFonts.Body,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center,
                        color = theme.spec.subtextStrong,
                    )

                    LiquidGlassCard(
                        tint = theme.spec.backgroundDeep.copy(alpha = 0.6f),
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            listOf(
                                "Every GPU effect, transition and colour tool unlocked",
                                "Daily curated prompt drops for reels and edits",
                                "4K / 60 fps export with no watermark",
                                "Priority feature updates and new template packs",
                            ).forEach { line ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                    Icon(Icons.Rounded.CheckCircle, null, tint = theme.accent, modifier = Modifier.size(17.dp))
                                    Text(line, fontFamily = ArkFonts.Body, fontSize = 12.sp, color = theme.spec.text)
                                }
                            }
                        }
                    }

                    LiquidPill(
                        text = stringResource(R.string.pro_close),
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}