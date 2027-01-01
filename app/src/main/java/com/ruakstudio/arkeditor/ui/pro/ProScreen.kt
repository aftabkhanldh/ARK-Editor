package com.ruakstudio.arkeditor.ui.pro

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruakstudio.arkeditor.R
import com.ruakstudio.arkeditor.engine.PaymentGateway
import com.ruakstudio.arkeditor.engine.PurchaseResult
import com.ruakstudio.arkeditor.engine.UnavailablePaymentGateway
import com.ruakstudio.arkeditor.ui.glass.ArkAuroraBackground
import com.ruakstudio.arkeditor.ui.glass.GlassButton
import com.ruakstudio.arkeditor.ui.glass.GlassIconButton
import com.ruakstudio.arkeditor.ui.glass.GlassSheet
import com.ruakstudio.arkeditor.ui.glass.GlassSurface
import com.ruakstudio.arkeditor.ui.glass.arkPressable
import com.ruakstudio.arkeditor.ui.prompthub.PromptHubRepository
import com.ruakstudio.arkeditor.ui.theme.ArkFonts
import com.ruakstudio.arkeditor.ui.theme.LocalArkTheme
import kotlinx.coroutines.launch
import java.time.LocalDate

private data class ProTool(val name: String, val detail: String)

// Listed as "Soon" until each one is wired to its engine.
private val proTools = listOf(
    ProTool("One-Tap Reel Maker", "Pick a video, get a 15 second cut with transitions"),
    ProTool("Beat Cut Studio", "Cuts and zooms placed on the music beats"),
    ProTool("Caption Styles Pro", "Auto captions with animated word highlight"),
    ProTool("Cinema Look Pack", "Film, teal-orange, vintage and night looks"),
    ProTool("Smart Reframe", "Keeps the subject centred in 9:16, 1:1 and 16:9"),
    ProTool("Background Studio", "Remove or replace the background"),
    ProTool("Voice Cleaner", "Less noise, clearer speech"),
    ProTool("Cover Maker", "Reel cover from any frame with title text"),
)

private val Gold = Color(0xFFFFC247)
private val GoldDeep = Color(0xFFB87400)

@Composable
fun ProScreen(
    unlocked: Boolean,
    paymentGateway: PaymentGateway = UnavailablePaymentGateway,
    onProUnlocked: () -> Unit,
    onBack: () -> Unit,
) {
    val theme = LocalArkTheme.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showPaySheet by remember { mutableStateOf(false) }
    var paymentStatus by remember { mutableStateOf<String?>(null) }
    var isPurchasing by remember { mutableStateOf(false) }

    val daily = remember {
        val all = PromptHubRepository.load(context).flatMap { it.prompts }
        if (all.isEmpty()) null else all[(LocalDate.now().toEpochDay() % all.size).toInt()]
    }

    val openPaySheet: () -> Unit = {
        if (!unlocked) {
            paymentStatus = null
            showPaySheet = true
        }
    }

    val unavailableText = stringResource(R.string.pro_payment_unavailable)
    val cancelledText = stringResource(R.string.pro_payment_cancelled)
    val failedText = stringResource(R.string.pro_payment_failed)
    val promptCopiedText = stringResource(R.string.prompts_copied_toast)

    Box(Modifier.fillMaxSize()) {
        ArkAuroraBackground(theme = theme)
        LazyColumn(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { GlassIconButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back), onBack) }
            item {
                val shape = RoundedCornerShape(30.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Color(0xFF2A1B5C), Color(0xFF120C2B), Color(0xFF4A2E00))), shape)
                        .border(2.dp, Brush.linearGradient(listOf(Gold, GoldDeep, Gold)), shape)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Crown(Modifier.size(110.dp))
                    Text(
                        stringResource(R.string.pro_title),
                        fontFamily = ArkFonts.Display,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        color = Color.White,
                    )
                    Text(
                        if (unlocked) stringResource(R.string.pro_active) else "₹49",
                        fontFamily = ArkFonts.Display,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (unlocked) 18.sp else 40.sp,
                        color = Gold,
                    )
                    if (!unlocked) {
                        GlassButton(
                            text = stringResource(R.string.pro_get_button),
                            onClick = openPaySheet,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            if (daily != null) {
                item {
                    GlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .let {
                                if (!unlocked) it.arkPressable(label = stringResource(R.string.pro_today_prompt), onClick = openPaySheet)
                                else it
                            },
                        borderAccent = Gold,
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    stringResource(R.string.pro_today_prompt),
                                    fontFamily = ArkFonts.Display,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp,
                                    color = theme.spec.text,
                                )
                                if (!unlocked) {
                                    Icon(Icons.Rounded.Lock, contentDescription = stringResource(R.string.pro_tool_locked), tint = GoldDeep, modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(
                                if (unlocked) daily.title else stringResource(R.string.pro_unlock_prompt_hint),
                                fontFamily = ArkFonts.Body,
                                fontSize = 13.sp,
                                color = theme.spec.subtextStrong,
                            )
                            if (unlocked) {
                                GlassButton(
                                    stringResource(R.string.pro_copy_prompt),
                                    { copy(context, daily.prompt, promptCopiedText) },
                                    Modifier.fillMaxWidth(),
                                    icon = Icons.Rounded.ContentCopy,
                                )
                            }
                        }
                    }
                }
            }
            item {
                Text(
                    stringResource(R.string.pro_tools_heading),
                    fontFamily = ArkFonts.Display,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = theme.spec.text,
                )
            }
            items(proTools, key = { it.name }) { tool ->
                GlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .let {
                            if (!unlocked) it.arkPressable(label = tool.name, onClick = openPaySheet)
                            else it
                        },
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(if (unlocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, contentDescription = null, tint = GoldDeep)
                        Column(Modifier.weight(1f)) {
                            Text(tool.name, fontFamily = ArkFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = theme.spec.text)
                            Text(tool.detail, fontFamily = ArkFonts.Body, fontSize = 11.sp, color = theme.spec.subtext)
                        }
                        Text(stringResource(R.string.pro_tool_soon), fontFamily = ArkFonts.Body, fontSize = 11.sp, color = theme.accent)
                    }
                }
            }
        }

        if (showPaySheet) {
            BackHandler { showPaySheet = false }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showPaySheet = false },
                    ),
                contentAlignment = Alignment.BottomCenter,
            ) {
                GlassSheet(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.pro_sheet_title),
                                fontFamily = ArkFonts.Display,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = theme.spec.text,
                            )
                            GlassIconButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.pro_close),
                                onClick = { showPaySheet = false },
                            )
                        }
                        Crown(Modifier.size(72.dp))
                        Text(
                            text = "₹49",
                            fontFamily = ArkFonts.Display,
                            fontWeight = FontWeight.Bold,
                            fontSize = 36.sp,
                            color = Gold,
                        )
                        Text(
                            text = stringResource(R.string.pro_sheet_price_note),
                            fontFamily = ArkFonts.Body,
                            fontSize = 12.sp,
                            color = theme.spec.subtext,
                            textAlign = TextAlign.Center,
                        )
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                R.string.pro_benefit_daily_prompt,
                                R.string.pro_benefit_tools,
                                R.string.pro_benefit_updates,
                            ).forEach { resId ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = theme.accent, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = stringResource(resId),
                                        fontFamily = ArkFonts.Body,
                                        fontSize = 13.sp,
                                        color = theme.spec.text,
                                    )
                                }
                            }
                        }
                        paymentStatus?.let { status ->
                            Text(
                                text = status,
                                fontFamily = ArkFonts.Body,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                color = theme.spec.warning,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        GlassButton(
                            text = stringResource(R.string.pro_pay_button),
                            enabled = !isPurchasing,
                            onClick = {
                                scope.launch {
                                    isPurchasing = true
                                    val result = paymentGateway.purchasePro()
                                    isPurchasing = false
                                    when (result) {
                                        is PurchaseResult.Success -> {
                                            showPaySheet = false
                                            onProUnlocked()
                                        }
                                        is PurchaseResult.Unavailable -> paymentStatus = unavailableText
                                        is PurchaseResult.Cancelled -> paymentStatus = cancelledText
                                        is PurchaseResult.Failed -> paymentStatus = result.reason?.takeIf { it.isNotBlank() } ?: failedText
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Crown(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val crown = Path().apply {
            moveTo(w * 0.14f, h * 0.76f)
            lineTo(w * 0.07f, h * 0.28f)
            lineTo(w * 0.32f, h * 0.50f)
            lineTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.68f, h * 0.50f)
            lineTo(w * 0.93f, h * 0.28f)
            lineTo(w * 0.86f, h * 0.76f)
            close()
        }
        val gold = Brush.verticalGradient(listOf(Color(0xFFFFE7A3), Gold, GoldDeep))
        drawPath(crown, gold)
        drawRect(gold, Offset(w * 0.14f, h * 0.80f), androidx.compose.ui.geometry.Size(w * 0.72f, h * 0.09f))
        listOf(Offset(w * 0.07f, h * 0.24f), Offset(w * 0.50f, h * 0.11f), Offset(w * 0.93f, h * 0.24f))
            .forEach { drawCircle(Color(0xFFFFF1C4), w * 0.055f, it) }
    }
}

private fun copy(context: Context, text: String, toast: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("ARK Editor Prompt", text))
    Toast.makeText(context, toast, Toast.LENGTH_SHORT).show()
}
