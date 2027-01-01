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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.OpenInNew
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.ruakstudio.arkeditor.ui.glass.GlassButton
import com.ruakstudio.arkeditor.ui.glass.GlassChip
import com.ruakstudio.arkeditor.ui.glass.GlassIconButton
import com.ruakstudio.arkeditor.ui.glass.GlassSurface
import com.ruakstudio.arkeditor.ui.glass.arkPressable
import com.ruakstudio.arkeditor.ui.theme.ArkFonts
import com.ruakstudio.arkeditor.ui.theme.LocalArkTheme
import org.json.JSONObject
import java.io.File

data class PromptItem(
    val id: String,
    val category: String,
    val title: String,
    val aspectRatio: String,
    val durationSeconds: Int,
    val referenceImage: String?,
    val sampleVideo: String?,
    val prompt: String,
)

data class PromptCategory(
    val name: String,
    val prompts: List<PromptItem>,
)

object PromptHubRepository {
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
                        add(
                            PromptItem(
                                id = p.getString("id"),
                                category = catName,
                                title = p.getString("title"),
                                aspectRatio = p.optString("aspectRatio", "9:16"),
                                durationSeconds = p.optInt("durationSeconds", 8),
                                referenceImage = p.optString("referenceImage").takeIf { it.isNotBlank() && it != "null" },
                                sampleVideo = p.optString("sampleVideo").takeIf { it.isNotBlank() && it != "null" },
                                prompt = p.getString("prompt"),
                            ),
                        )
                    }
                }
                add(PromptCategory(name = catName, prompts = items))
            }
        }
    }.getOrDefault(emptyList())
}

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
    var searchQuery by remember { mutableStateOf("") }
    var activePrompt by remember { mutableStateOf<PromptItem?>(null) }

    val allPrompts = remember(categories) { categories.flatMap { it.prompts } }
    val filtered = remember(allPrompts, selectedCategory, searchQuery, favoriteIds) {
        allPrompts.filter { item ->
            val catOk = when (selectedCategory) {
                "All" -> true
                "Favorites" -> item.id in favoriteIds
                else -> item.category == selectedCategory
            }
            val q = searchQuery.trim()
            val qOk = q.isEmpty() || item.title.contains(q, true) || item.prompt.contains(q, true) || item.category.contains(q, true)
            catOk && qOk
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 104.dp,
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
                    text = "Offline library of ${allPrompts.size} prompts. ARK Editor does not generate video itself — copy or share any prompt with Claude, ChatGPT, or Gemini.",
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
                placeholder = { Text("Search prompts or categories...", fontFamily = ArkFonts.Body, color = theme.spec.subtext) },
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
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlassChip(label = "All (${allPrompts.size})", selected = selectedCategory == "All", onClick = { selectedCategory = "All" })
                GlassChip(
                    label = "Favorites (${favoriteIds.size})",
                    selected = selectedCategory == "Favorites",
                    icon = Icons.Rounded.Favorite,
                    onClick = { selectedCategory = "Favorites" },
                )
                categories.forEach { cat ->
                    GlassChip(label = cat.name, selected = selectedCategory == cat.name, onClick = { selectedCategory = cat.name })
                }
            }
        }

        items(filtered, key = { it.id }) { item ->
            PromptCard(
                item = item,
                isFavorite = item.id in favoriteIds,
                onToggleFavorite = { onToggleFavorite(item.id) },
                onCopy = { copyPrompt(context, item.prompt) },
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
    onClick: () -> Unit,
) {
    val theme = LocalArkTheme.current
    val gradientColors = remember(item.category, theme.spec.preset) {
        val hash = item.category.hashCode()
        when (kotlin.math.abs(hash) % 4) {
            0 -> listOf(theme.spec.auroraA.copy(alpha = 0.55f), theme.spec.auroraB.copy(alpha = 0.35f))
            1 -> listOf(theme.spec.auroraC.copy(alpha = 0.55f), theme.spec.auroraD.copy(alpha = 0.35f))
            2 -> listOf(theme.spec.auroraB.copy(alpha = 0.55f), theme.spec.auroraA.copy(alpha = 0.35f))
            else -> listOf(theme.spec.auroraD.copy(alpha = 0.55f), theme.spec.auroraC.copy(alpha = 0.35f))
        }
    }

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .arkPressable(label = "Open prompt ${item.title}", onClick = onClick),
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(gradientColors)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (item.sampleVideo != null) Icons.Rounded.Movie else Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = item.title,
                    fontFamily = ArkFonts.Display,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = theme.spec.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${item.category} • ${item.aspectRatio} • ${item.durationSeconds}s",
                    fontFamily = ArkFonts.Body,
                    fontSize = 11.sp,
                    color = theme.accent,
                )
                Text(
                    text = item.prompt,
                    fontFamily = ArkFonts.Body,
                    fontSize = 12.sp,
                    color = theme.spec.subtext,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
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
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedPhotoUri = uri
    }
    val assetRefBitmap = remember(item.referenceImage) {
        item.referenceImage?.let { rel ->
            runCatching {
                context.assets.open(rel).use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
            }.getOrNull()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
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
                        Text("${item.category} • ${item.aspectRatio} • ${item.durationSeconds}s", fontFamily = ArkFonts.Body, fontSize = 12.sp, color = theme.accent)
                    }
                    GlassIconButton(
                        icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Toggle favorite",
                        selected = isFavorite,
                        onClick = onToggleFavorite,
                    )
                    Spacer(Modifier.width(4.dp))
                    GlassIconButton(icon = Icons.Rounded.Close, contentDescription = "Close", onClick = onDismiss)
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
                    GlassButton(
                        text = "Save / Share Reference Image",
                        icon = Icons.Rounded.Share,
                        primary = false,
                        onClick = { shareAssetImageWithPrompt(context, item.referenceImage!!, item.prompt) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    GlassButton(
                        text = if (pickedPhotoUri == null) "Add your image" else "Change attached image",
                        icon = Icons.Rounded.AddPhotoAlternate,
                        primary = false,
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (pickedPhotoUri != null) {
                        Text("Image attached — tap Share to send photo + prompt together.", fontFamily = ArkFonts.Body, fontSize = 11.sp, color = theme.spec.success)
                    }
                }

                GlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    tint = theme.spec.backgroundDeep.copy(alpha = 0.7f),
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
                    text = "Note: ARK Editor does not generate AI video directly. Copy or open this prompt in your preferred AI tool.",
                    fontFamily = ArkFonts.Body,
                    fontSize = 11.sp,
                    color = theme.spec.subtext,
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassButton(
                        text = "Copy",
                        icon = Icons.Rounded.ContentCopy,
                        onClick = { copyPrompt(context, item.prompt) },
                        modifier = Modifier.weight(1f),
                    )
                    GlassButton(
                        text = "Share",
                        icon = Icons.Rounded.Share,
                        primary = false,
                        onClick = { sharePrompt(context, item.prompt, pickedPhotoUri) },
                        modifier = Modifier.weight(1f),
                    )
                }

                Text("Open in AI Assistant", fontFamily = ArkFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = theme.spec.text)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassChip(
                        label = "Claude",
                        selected = false,
                        icon = Icons.Rounded.OpenInNew,
                        onClick = {
                            copyPrompt(context, item.prompt)
                            openAiAppOrWeb(context, "com.anthropic.claude", "https://claude.ai/new")
                        },
                        modifier = Modifier.weight(1f),
                    )
                    GlassChip(
                        label = "ChatGPT",
                        selected = false,
                        icon = Icons.Rounded.OpenInNew,
                        onClick = {
                            copyPrompt(context, item.prompt)
                            openAiAppOrWeb(context, "com.openai.chatgpt", "https://chatgpt.com/")
                        },
                        modifier = Modifier.weight(1f),
                    )
                    GlassChip(
                        label = "Gemini",
                        selected = false,
                        icon = Icons.Rounded.OpenInNew,
                        onClick = {
                            copyPrompt(context, item.prompt)
                            openAiAppOrWeb(context, "com.google.android.apps.bard", "https://gemini.google.com/")
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

private fun copyPrompt(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("ARK Editor Prompt", text))
    Toast.makeText(context, "Prompt copied", Toast.LENGTH_SHORT).show()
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

private fun openAiAppOrWeb(context: Context, pkg: String, url: String) {
    val launch = context.packageManager.getLaunchIntentForPackage(pkg)
    if (launch != null) {
        runCatching { context.startActivity(launch) }.onFailure {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    } else {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }
}
