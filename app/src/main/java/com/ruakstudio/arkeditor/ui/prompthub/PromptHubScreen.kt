package com.ruakstudio.arkeditor.ui.prompthub

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.ruakstudio.arkeditor.R
import com.ruakstudio.arkeditor.ui.glass.GlassChip
import com.ruakstudio.arkeditor.ui.glass.GlassIconButton
import com.ruakstudio.arkeditor.ui.glass.LiquidBadge
import com.ruakstudio.arkeditor.ui.glass.LiquidGlassCard
import com.ruakstudio.arkeditor.ui.glass.LiquidPill
import com.ruakstudio.arkeditor.ui.glass.arkPressable
import com.ruakstudio.arkeditor.ui.theme.ArkFonts
import com.ruakstudio.arkeditor.ui.theme.LocalArkTheme
import org.json.JSONObject
import java.io.File

data class PromptItem(
    val id: String,
    val category: String,
    val subcategory: String,
    val title: String,
    val aspectRatio: String,
    val durationSeconds: Int,
    val referenceImage: String?,
    val sampleVideo: String?,
    val prompt: String,
    val tools: List<String>,
)

data class PromptCategory(
    val name: String,
    val prompts: List<PromptItem>,
)

/** One-tap free-tier destinations. `Copy & Open` copies the prompt, then opens the app or site. */
data class AiTool(
    val id: String,
    val label: String,
    val packageName: String?,
    val url: String,
)

object PromptHubRepository {
    val tools: List<AiTool> = listOf(
        AiTool("gemini", "Gemini", "com.google.android.apps.bard", "https://gemini.google.com/"),
        AiTool("veo", "Veo / Flow", null, "https://labs.google/fx/tools/video-fx"),
        AiTool("kling", "Kling", "com.kuaishou.nebula", "https://klingai.com/"),
        AiTool("runway", "Runway", "com.runwayml.app", "https://runwayml.com/"),
        AiTool("pika", "Pika", null, "https://pika.art/"),
        AiTool("hailuo", "Hailuo", null, "https://hailuoai.video/"),
        AiTool("chatgpt", "ChatGPT", "com.openai.chatgpt", "https://chatgpt.com/"),
    )

    fun load(context: Context): List<PromptCategory> = runCatching {
        val raw = context.assets.open("prompts.json").bufferedReader().use { it.readText() }
        val root = JSONObject(raw)
        val arr = root.getJSONArray("categories")
        buildList {
            for (i in 0 until arr.length()) {
                val catObj = arr.getJSONObject(i)
                val catName = catObj.getString("category")
                val pArr = catObj.getJSONArray("prompts")
                val items = buildList {
                    for (j in 0 until pArr.length()) {
                        val p = pArr.getJSONObject(j)
                        val toolsArr = p.optJSONArray("tools")
                        val tools = buildList {
                            if (toolsArr != null) {
                                for (k in 0 until toolsArr.length()) add(toolsArr.getString(k))
                            }
                        }
                        add(
                            PromptItem(
                                id = p.getString("id"),
                                category = catName,
                                subcategory = p.optString("subcategory", catName),
                                title = p.getString("title"),
                                aspectRatio = p.optString("aspectRatio", "9:16"),
                                durationSeconds = p.optInt("durationSeconds", 8),
                                referenceImage = p.optString("referenceImage").takeIf { it.isNotBlank() && it != "null" },
                                sampleVideo = p.optString("sampleVideo").takeIf { it.isNotBlank() && it != "null" },
                                prompt = p.getString("prompt"),
                                tools = tools,
                            ),
                        )
                    }
                }
                add(PromptCategory(name = catName, prompts = items))
            }
        }
    }.getOrDefault(emptyList())
}

/**
 * Unified AI Prompt Hub — 200 offline, direct-action prompts.
 *
 *  - Cartoons (50) and Gemini Video Gen (50) carry a `Copy & Open` button that
 *    copies the prompt and jumps straight to a free-tier generator.
 *  - Social Media (100) is split into eight occasion sub-categories and every
 *    prompt is a "here is my clip, apply this edit, output the final video"
 *    instruction rather than a planning prompt.
 */
@Composable
fun PromptHubScreen(
    favoriteIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val theme = LocalArkTheme.current
    val categories = remember { PromptHubRepository.load(context) }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedSubcategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var activePrompt by remember { mutableStateOf<PromptItem?>(null) }
    val copiedToast = stringResource(R.string.prompts_copied_toast)

    val allPrompts = remember(categories) { categories.flatMap { it.prompts } }
    val subcategories = remember(categories, selectedCategory) {
        if (selectedCategory == "Social Media") {
            listOf("All") + categories.flatMap { it.prompts }
                .filter { it.category == "Social Media" }
                .map { it.subcategory }
                .distinct()
        } else {
            emptyList()
        }
    }
    val filtered = remember(allPrompts, selectedCategory, selectedSubcategory, searchQuery, favoriteIds) {
        allPrompts.filter { item ->
            val catOk = when (selectedCategory) {
                "All" -> true
                "Favorites" -> item.id in favoriteIds
                else -> item.category == selectedCategory
            }
            val subOk = selectedSubcategory == "All" || item.subcategory == selectedSubcategory
            val q = searchQuery.trim()
            val qOk = q.isEmpty() ||
                item.title.contains(q, true) ||
                item.prompt.contains(q, true) ||
                item.category.contains(q, true) ||
                item.subcategory.contains(q, true)
            catOk && subOk && qOk
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "AI Prompt Hub",
                    fontFamily = ArkFonts.Display,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    color = theme.spec.text,
                )
                Text(
                    text = "${allPrompts.size} offline direct-action prompts — copy, open a free-tier tool, generate.",
                    fontFamily = ArkFonts.Body,
                    fontSize = 12.sp,
                    color = theme.spec.subtext,
                )
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.prompts_search_placeholder), fontFamily = ArkFonts.Body, color = theme.spec.subtext) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = theme.accent) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = theme.spec.subtext,
                            modifier = Modifier.arkPressable(label = "Clear search") { searchQuery = "" },
                        )
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(theme.buttonCorner),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = theme.accent,
                    unfocusedBorderColor = theme.spec.cardStroke,
                    focusedTextColor = theme.spec.text,
                    unfocusedTextColor = theme.spec.text,
                    focusedContainerColor = theme.spec.glassBase.copy(alpha = 0.5f),
                    unfocusedContainerColor = theme.spec.glassBase.copy(alpha = 0.35f),
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlassChip(label = "All (${allPrompts.size})", selected = selectedCategory == "All", onClick = {
                    selectedCategory = "All"
                    selectedSubcategory = "All"
                })
                GlassChip(
                    label = "Favorites (${favoriteIds.size})",
                    selected = selectedCategory == "Favorites",
                    icon = Icons.Rounded.Favorite,
                    onClick = {
                        selectedCategory = "Favorites"
                        selectedSubcategory = "All"
                    },
                )
                categories.forEach { cat ->
                    GlassChip(label = "${cat.name} (${cat.prompts.size})", selected = selectedCategory == cat.name, onClick = {
                        selectedCategory = cat.name
                        selectedSubcategory = "All"
                    })
                }
            }
        }

        if (subcategories.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    subcategories.forEach { sub ->
                        GlassChip(
                            label = sub,
                            selected = selectedSubcategory == sub,
                            onClick = { selectedSubcategory = sub },
                        )
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { item ->
            PromptCard(
                item = item,
                isFavorite = item.id in favoriteIds,
                onToggleFavorite = { onToggleFavorite(item.id) },
                onCopy = { copyPrompt(context, item.prompt, copiedToast) },
                onCopyAndOpen = { tool ->
                    copyPrompt(context, item.prompt, copiedToast)
                    openAiAppOrWeb(context, tool.packageName, tool.url)
                },
                onClick = { activePrompt = item },
            )
        }
    }

    activePrompt?.let { prompt ->
        PromptDetailDialog(
            item = prompt,
            isFavorite = prompt.id in favoriteIds,
            onToggleFavorite = { onToggleFavorite(prompt.id) },
            onDismiss = { activePrompt = null },
        )
    }
}

@Composable
private fun PromptCard(
    item: PromptItem,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onCopy: () -> Unit,
    onCopyAndOpen: (AiTool) -> Unit,
    onClick: () -> Unit,
) {
    val theme = LocalArkTheme.current
    val gradientColors = remember(item.category, theme.spec.preset) {
        val hash = item.category.hashCode()
        when (kotlin.math.abs(hash) % 4) {
            0 -> listOf(theme.spec.auroraA.copy(alpha = 0.65f), theme.spec.auroraB.copy(alpha = 0.45f))
            1 -> listOf(theme.spec.auroraC.copy(alpha = 0.65f), theme.spec.auroraD.copy(alpha = 0.45f))
            2 -> listOf(theme.spec.auroraB.copy(alpha = 0.65f), theme.spec.auroraA.copy(alpha = 0.45f))
            else -> listOf(theme.spec.auroraD.copy(alpha = 0.65f), theme.spec.auroraC.copy(alpha = 0.45f))
        }
    }
    val primaryTool = remember(item.tools) {
        item.tools.firstNotNullOfOrNull { id -> PromptHubRepository.tools.firstOrNull { it.id == id } }
    }

    LiquidGlassCard(
        modifier = Modifier.arkPressable(label = "Open prompt ${item.title}", onClick = onClick),
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(gradientColors)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (item.category == "Social Media") Icons.Rounded.Movie else Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = item.title,
                    fontFamily = ArkFonts.Display,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = theme.spec.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    LiquidBadge(item.subcategory, accent = theme.accent)
                    Text(
                        text = "${item.aspectRatio} • ${item.durationSeconds}s",
                        fontFamily = ArkFonts.Body,
                        fontSize = 11.sp,
                        color = theme.spec.subtext,
                    )
                }
                Text(
                    text = item.prompt,
                    fontFamily = ArkFonts.Body,
                    fontSize = 12.sp,
                    color = theme.spec.subtext,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (primaryTool != null) {
                    LiquidPill(
                        text = "Copy & Open ${primaryTool.label}",
                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                        primary = false,
                        onClick = { onCopyAndOpen(primaryTool) },
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                GlassIconButton(
                    icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorite prompt",
                    selected = isFavorite,
                    onClick = onToggleFavorite,
                )
                GlassIconButton(
                    icon = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy prompt",
                    onClick = onCopy,
                )
            }
        }
    }
}

@Composable
private fun PromptDetailDialog(
    item: PromptItem,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val theme = LocalArkTheme.current
    val copiedToast = stringResource(R.string.prompts_copied_toast)
    val assetRefBitmap = remember(item.referenceImage) {
        item.referenceImage?.let { rel ->
            runCatching {
                context.assets.open(rel).use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
            }.getOrNull()
        }
    }
    var attachedImage by remember { mutableStateOf<Uri?>(null) }
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> attachedImage = uri }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(18.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, fontFamily = ArkFonts.Display, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = theme.spec.text)
                            Text("${item.subcategory} • ${item.aspectRatio} • ${item.durationSeconds}s", fontFamily = ArkFonts.Body, fontSize = 12.sp, color = theme.accent)
                        }
                        GlassIconButton(
                            icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Toggle favorite",
                            selected = isFavorite,
                            onClick = onToggleFavorite,
                        )
                        Spacer(Modifier.width(4.dp))
                        GlassIconButton(icon = Icons.Rounded.Close, contentDescription = stringResource(R.string.pro_close), onClick = onDismiss)
                    }

                    if (assetRefBitmap != null) {
                        Image(
                            bitmap = assetRefBitmap,
                            contentDescription = "Reference image for ${item.title}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(14.dp)),
                        )
                    }

                    // Optional reference image the user attaches for this prompt.
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        LiquidPill(
                            text = if (attachedImage == null) "Attach reference image" else "Change reference image",
                            icon = Icons.Rounded.AddPhotoAlternate,
                            primary = false,
                            onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f),
                        )
                        if (attachedImage != null) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(theme.spec.panelHighest),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, null, tint = theme.accent, modifier = Modifier.size(22.dp))
                            }
                        }
                    }

                    LiquidGlassCard(
                        tint = if (theme.spec.isLight) theme.spec.panelRaised else theme.spec.backgroundDeep.copy(alpha = 0.7f),
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Text(
                            text = item.prompt,
                            fontFamily = ArkFonts.Body,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            color = theme.spec.text,
                        )
                    }

                    Text(
                        text = stringResource(R.string.prompts_detail_hint),
                        fontFamily = ArkFonts.Body,
                        fontSize = 11.sp,
                        color = theme.spec.subtext,
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiquidPill(
                            text = stringResource(R.string.prompts_copy),
                            icon = Icons.Rounded.ContentCopy,
                            onClick = { copyPrompt(context, item.prompt, copiedToast) },
                            modifier = Modifier.weight(1f),
                        )
                        LiquidPill(
                            text = stringResource(R.string.prompts_share),
                            icon = Icons.Rounded.Share,
                            primary = false,
                            onClick = { sharePrompt(context, item.prompt, attachedImage) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Text(
                        text = "Open a free-tier generator",
                        fontFamily = ArkFonts.Display,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = theme.spec.text,
                    )
                    // Full, untruncated labels: a wrapping row instead of three squeezed chips.
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        PromptHubRepository.tools.forEach { tool ->
                            val relevant = item.tools.isEmpty() || tool.id in item.tools
                            LiquidPill(
                                text = tool.label,
                                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                primary = false,
                                enabled = relevant,
                                onClick = {
                                    copyPrompt(context, item.prompt, copiedToast)
                                    openAiAppOrWeb(context, tool.packageName, tool.url)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun copyPrompt(context: Context, text: String, toast: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("ARK Editor Prompt", text))
    Toast.makeText(context, toast, Toast.LENGTH_SHORT).show()
}

private fun sharePrompt(context: Context, text: String, imageUri: Uri?) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        putExtra(Intent.EXTRA_TEXT, text)
        if (imageUri != null) {
            type = "image/*"
            putExtra(Intent.EXTRA_STREAM, imageUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } else {
            type = "text/plain"
        }
    }
    context.startActivity(Intent.createChooser(intent, "Share prompt"))
}

private fun shareAssetImageWithPrompt(context: Context, assetPath: String, prompt: String) {
    runCatching {
        val outFile = File(context.cacheDir, "ark_prompt_ref_${assetPath.substringAfterLast('/')}")
        context.assets.open(assetPath).use { input -> outFile.outputStream().use { input.copyTo(it) } }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        sharePrompt(context, prompt, uri)
    }.onFailure {
        sharePrompt(context, prompt, null)
    }
}

private fun openAiAppOrWeb(context: Context, pkg: String?, url: String) {
    val launch = pkg?.let { context.packageManager.getLaunchIntentForPackage(it) }
    if (launch != null) {
        runCatching { context.startActivity(launch) }.onFailure {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    } else {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }
}

/** Unused-height guard kept so the dialog's vertical rhythm stays easy to tune. */
internal val PromptDialogMinHeight = 320.dp