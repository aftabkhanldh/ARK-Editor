package com.ruakstudio.arkeditor.ui.about

import androidx.compose.foundation.layout.safeDrawingPadding
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ruakstudio.arkeditor.ArkEditorApp
import com.ruakstudio.arkeditor.R
import com.ruakstudio.arkeditor.ui.glass.ArkAuroraBackground
import com.ruakstudio.arkeditor.ui.glass.GlassButton
import com.ruakstudio.arkeditor.ui.glass.GlassIconButton
import com.ruakstudio.arkeditor.ui.glass.GlassSurface
import com.ruakstudio.arkeditor.ui.theme.ArkFonts
import com.ruakstudio.arkeditor.ui.theme.LocalArkTheme

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onOpenDeveloper: () -> Unit,
    onOpenNotices: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val theme = LocalArkTheme.current
    var showMitLicense by remember { mutableStateOf(false) }
    val abi = remember { Build.SUPPORTED_ABIS.firstOrNull().orEmpty().ifBlank { "unknown" } }

    Box(modifier = modifier.fillMaxSize()) {
        ArkAuroraBackground(theme = theme)
        LazyColumn(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    GlassIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
                    Text("About ARK Editor", fontFamily = ArkFonts.Display, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = theme.spec.text)
                }
            }

            item {
                GlassSurface(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Image(
                            painter = painterResource(
                                if (theme.spec.isLight) R.drawable.ark_logo_light else R.drawable.ark_logo_dark
                            ),
                            contentDescription = "ARK Editor Logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.height(140.dp),
                        )
                        Text(
                            text = "Version ${ArkEditorApp.VERSION}  •  ABI: $abi",
                            fontFamily = ArkFonts.Body,
                            fontSize = 12.sp,
                            color = theme.accent,
                        )
                        Text(
                            text = "Developed by Aftab Khan, Ruak Studio",
                            fontFamily = ArkFonts.Display,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = theme.spec.text,
                        )
                        Text(
                            text = "A privacy-first, offline-capable multi-track mobile video editor crafted with Liquid Glass design, GPU effects, editable templates, and creator-first controls.",
                            fontFamily = ArkFonts.Body,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            textAlign = TextAlign.Center,
                            color = theme.spec.subtextStrong,
                        )
                    }
                }
            }

            item {
                GlassSurface(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Highlights", fontFamily = ArkFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = theme.spec.text)
                        listOf(
                            "Multi-track timeline with keyframes, slip/slide/roll, undo/redo, and autosave",
                            "Liquid Glass UI with 4 palettes & 3 live engines: Edit Bay, Cine Lens, Color Scope",
                            "93 GPU video effects, 37 transitions, 32 filter presets, color wheels, curves, HSL, LUTs & scopes",
                            "33 offline JSON templates and 200-prompt offline Reel Edit Prompt Hub",
                            "On-device audio mixer, 7 voice effects, 8 SFX, DeepFilterNet denoise, Whisper captions & 4K export",
                        ).forEach { line ->
                            Text("•  $line", fontFamily = ArkFonts.Body, fontSize = 12.sp, color = theme.spec.subtextStrong)
                        }
                    }
                }
            }

            item {
                GlassButton(
                    text = "Meet the Developer",
                    icon = Icons.Rounded.Code,
                    onClick = onOpenDeveloper,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item {
                GlassButton(
                    text = "Third-party notices",
                    icon = Icons.Rounded.Description,
                    primary = false,
                    onClick = onOpenNotices,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item {
                GlassSurface(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Built on ClearCut by SysAdminDoc (MIT License)",
                            fontFamily = ArkFonts.Display,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = theme.spec.text,
                        )
                        Text(
                            text = "https://github.com/SysAdminDoc/ClearCut",
                            fontFamily = ArkFonts.Body,
                            fontSize = 12.sp,
                            color = theme.accent,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassButton(
                                text = "MIT License",
                                icon = Icons.Rounded.Description,
                                primary = false,
                                onClick = { showMitLicense = true },
                                modifier = Modifier.weight(1f),
                            )
                            GlassButton(
                                text = "Upstream",
                                icon = Icons.Rounded.OpenInNew,
                                primary = false,
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/SysAdminDoc/ClearCut")))
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showMitLicense) {
        Dialog(onDismissRequest = { showMitLicense = false }) {
            GlassSurface(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("MIT License", fontFamily = ArkFonts.Display, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = theme.spec.text)
                    Text(
                        text = """
Copyright (c) 2026 SysAdminDoc
Copyright (c) 2027 Aftab Khan / Ruak Studio

Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
                        """.trimIndent(),
                        fontFamily = ArkFonts.Body,
                        fontSize = 11.sp,
                        color = theme.spec.subtextStrong,
                    )
                    GlassButton("Close", onClick = { showMitLicense = false }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}
