package com.luxjson.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.luminance
import androidx.annotation.DrawableRes
import androidx.compose.ui.res.painterResource
import com.luxjson.R
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luxjson.ui.theme.LuxFont
import com.luxjson.data.AppUpdate
import com.luxjson.data.AppSettings

@Composable
fun LText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    size: Int = 14,
    weight: FontWeight = FontWeight.Normal,
    maxLines: Int = Int.MAX_VALUE
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontFamily = LuxFont,
        fontSize = size.sp,
        fontWeight = weight,
        lineHeight = (size * when { size >= 28 -> 1.14f; size >= 20 -> 1.22f; size >= 16 -> 1.30f; else -> 1.38f }).sp,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun LCard(
    modifier: Modifier = Modifier,
    radius: Dp = 28.dp,
    padding: Dp = 18.dp,
    background: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    border: Boolean = true,
    contentSpacing: Dp = 10.dp,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(radius),
        color = background,
        border = if (border) BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant) else null,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(padding),
            verticalArrangement = Arrangement.spacedBy(contentSpacing),
            content = content
        )
    }
}

@Composable
fun SectionTitle(
    title: String,
    description: String? = null,
    modifier: Modifier = Modifier,
    size: Int = 27
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        LText(title, size = size, weight = FontWeight.Normal)
        if (!description.isNullOrBlank()) {
            LText(description, color = MaterialTheme.colorScheme.onSurfaceVariant, size = 14)
        }
    }
}

@Composable
fun MaterialSymbol(
    @DrawableRes resource: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Icon(
        painter = painterResource(id = resource),
        contentDescription = contentDescription,
        modifier = modifier,
        tint = tint
    )
}

@Composable
fun AppHeader(
    title: String,
    contactLabel: String,
    infoLabel: String,
    onContact: () -> Unit,
    onInfo: () -> Unit,
    modifier: Modifier = Modifier,
    showActions: Boolean = true
) {
    val dark = MaterialTheme.colorScheme.onSurface.luminance() > 0.5f
    val actionBackground = if (dark) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceVariant
    val actionForeground = if (dark) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = modifier.fillMaxWidth().height(64.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        LText(title, size = 25)
        if (showActions) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeaderIcon(R.drawable.ic_ms_mail, contactLabel, onContact, actionBackground, actionForeground, "header-contact")
                HeaderIcon(R.drawable.ic_ms_info, infoLabel, onInfo, actionBackground, actionForeground, "header-information")
            }
        }
    }
}

@Composable
private fun HeaderIcon(
    image: Int,
    description: String,
    onClick: () -> Unit,
    background: Color,
    foreground: Color,
    testTag: String
) {
    Box(
        modifier = Modifier.testTag(testTag).size(48.dp).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.size(46.dp),
            shape = CircleShape,
            color = background
        ) {
            Box(contentAlignment = Alignment.Center) {
                MaterialSymbol(image, contentDescription = description, tint = foreground, modifier = Modifier.size(21.dp))
            }
        }
    }
}

@Composable
fun LPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    trailing: Boolean = false,
    loading: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(27.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
            disabledContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            if (loading) CircularProgressIndicator(modifier = Modifier.size(17.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
            LText(text, color = MaterialTheme.colorScheme.onPrimary, weight = FontWeight.Bold)
            if (trailing && !loading) MaterialSymbol(R.drawable.ic_ms_arrow_forward, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(19.dp))
        }
    }
}

@Composable
fun LSecondaryButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(50.dp),
        shape = RoundedCornerShape(25.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        LText(text, color = MaterialTheme.colorScheme.onSurface, weight = FontWeight.Bold)
    }
}

@Composable
fun BackPill(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.CenterStart
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            MaterialSymbol(R.drawable.ic_ms_arrow_back, contentDescription = null, modifier = Modifier.size(19.dp), tint = MaterialTheme.colorScheme.onSurface)
            LText(label, weight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun QuickLink(
    icon: Int,
    title: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LCard(
        modifier = modifier.heightIn(min = 165.dp).clickable(role = Role.Button, onClick = onClick),
        radius = 26.dp,
        padding = 16.dp,
        contentSpacing = 8.dp
    ) {
        Surface(shape = RoundedCornerShape(15.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(42.dp)) {
            Box(contentAlignment = Alignment.Center) {
                MaterialSymbol(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
            }
        }
        LText(title, size = 17)
        LText(description, color = MaterialTheme.colorScheme.onSurfaceVariant, size = 12, maxLines = 2)
        Spacer(Modifier.weight(1f))
        MaterialSymbol(R.drawable.ic_ms_arrow_outward, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.End).size(18.dp))
    }
}

@Composable
fun ProjectSkeleton(animate: Boolean = true) {
    val transition = rememberInfiniteTransition(label = "project-skeleton")
    val shift = transition.animateFloat(
        initialValue = -240f,
        targetValue = 520f,
        animationSpec = infiniteRepeatable(tween(if (animate) 1100 else 0), RepeatMode.Restart),
        label = "project-skeleton-shift"
    ).value
    val base = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f)
    val highlight = MaterialTheme.colorScheme.surface
    val brush = Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(shift - 180f, 0f),
        end = Offset(shift, 0f)
    )
    LCard(modifier = Modifier.fillMaxWidth(), radius = 28.dp, padding = 16.dp) {
        Surface(
            modifier = Modifier.fillMaxWidth().height(118.dp),
            shape = RoundedCornerShape(20.dp),
            color = base
        ) {
            Box(modifier = Modifier.fillMaxSize().background(brush))
        }
        Surface(modifier = Modifier.fillMaxWidth(0.64f).height(17.dp), shape = CircleShape, color = base) {}
        Surface(modifier = Modifier.fillMaxWidth().height(12.dp), shape = CircleShape, color = base) {}
        Surface(modifier = Modifier.fillMaxWidth(0.84f).height(12.dp), shape = CircleShape, color = base) {}
    }
}

@Composable
fun BlogSkeleton(animate: Boolean = true) {
    val transition = rememberInfiniteTransition(label = "blog-skeleton")
    val shift = transition.animateFloat(
        initialValue = -240f,
        targetValue = 520f,
        animationSpec = infiniteRepeatable(tween(if (animate) 1100 else 0), RepeatMode.Restart),
        label = "blog-skeleton-shift"
    ).value
    val base = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f)
    val highlight = MaterialTheme.colorScheme.surface
    val brush = Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(shift - 180f, 0f),
        end = Offset(shift, 0f)
    )
    LCard(modifier = Modifier.fillMaxWidth(), radius = 28.dp, padding = 0.dp, contentSpacing = 12.dp) {
        Surface(
            modifier = Modifier.fillMaxWidth().height(190.dp),
            color = base
        ) {
            Box(modifier = Modifier.fillMaxSize().background(brush))
        }
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(modifier = Modifier.fillMaxWidth(0.82f).height(18.dp), shape = CircleShape, color = base) {}
            Surface(modifier = Modifier.fillMaxWidth().height(12.dp), shape = CircleShape, color = base) {}
            Surface(modifier = Modifier.fillMaxWidth(0.58f).height(12.dp), shape = CircleShape, color = base) {}
        }
    }
}


@Composable
fun FeedSkeleton(animate: Boolean = true) {
    val transition = rememberInfiniteTransition(label = "feed-skeleton")
    val shift = transition.animateFloat(
        initialValue = -240f,
        targetValue = 520f,
        animationSpec = infiniteRepeatable(tween(if (animate) 1100 else 0), RepeatMode.Restart),
        label = "feed-skeleton-shift"
    ).value
    val base = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f)
    val highlight = MaterialTheme.colorScheme.surface
    val brush = Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(shift - 180f, 0f),
        end = Offset(shift, 0f)
    )
    LCard(modifier = Modifier.fillMaxWidth(), radius = 26.dp, padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(brush))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(Modifier.fillMaxWidth(0.54f).height(12.dp).clip(CircleShape).background(brush))
                Box(Modifier.fillMaxWidth(0.28f).height(9.dp).clip(CircleShape).background(brush))
            }
        }
        Box(Modifier.fillMaxWidth().height(13.dp).clip(CircleShape).background(brush))
        Box(Modifier.fillMaxWidth(0.84f).height(13.dp).clip(CircleShape).background(brush))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.width(52.dp).height(10.dp).clip(CircleShape).background(brush))
            Box(Modifier.width(52.dp).height(10.dp).clip(CircleShape).background(brush))
        }
    }
}

@Composable
fun EmptyState(icon: Int, message: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 50.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MaterialSymbol(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(46.dp))
        LText(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun InfoDialog(
    title: String,
    description: String,
    closeLabel: String,
    onClose: () -> Unit,
    repositoryLabel: String? = null
) {
    val openExternal = rememberOpenExternal()
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.62f)).padding(18.dp), contentAlignment = Alignment.Center) {
            LCard(modifier = Modifier.fillMaxWidth(), radius = 30.dp, padding = 22.dp, background = MaterialTheme.colorScheme.surface) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(modifier = Modifier.size(48.dp), shape = RoundedCornerShape(17.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Box(contentAlignment = Alignment.Center) {
                            MaterialSymbol(R.drawable.ic_ms_info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onClose) {
                        MaterialSymbol(R.drawable.ic_ms_close, contentDescription = closeLabel, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(25.dp))
                    }
                }
                LText(title, size = 38)
                LText(description, color = MaterialTheme.colorScheme.onSurfaceVariant, size = 14)
                SmallTag("v${com.luxjson.BuildConfig.VERSION_NAME} · Android", MaterialTheme.colorScheme.primary)
                if (repositoryLabel != null) {
                    Surface(modifier = Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp)).clickable {
                        openExternal("https://github.com/luxjson/luxjson-app")
                        onClose()
                    }, shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.primary) {
                        Row(modifier = Modifier.padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            LText(repositoryLabel, color = MaterialTheme.colorScheme.onPrimary, weight = FontWeight.Bold)
                            MaterialSymbol(R.drawable.ic_ms_arrow_outward, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }
        }
    }
}
@Composable
fun UpdateDialog(
    update: AppUpdate,
    settings: AppSettings,
    onLater: () -> Unit,
    onDownload: () -> Unit
) {
    Dialog(
        onDismissRequest = onLater,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            LCard(
                modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
                radius = 28.dp,
                padding = 24.dp,
                background = MaterialTheme.colorScheme.surface
            ) {
                Surface(
                    modifier = Modifier.size(56.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MaterialSymbol(R.drawable.ic_ms_system_update, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(28.dp))
                    }
                }
                LText(Texts.get(settings.language, "updateAvailable"), size = 22, weight = FontWeight.Bold)
                LText(Texts.get(settings.language, "updateMessage"), size = 15, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LCard(
                    radius = 16.dp,
                    padding = 14.dp,
                    background = MaterialTheme.colorScheme.surfaceVariant,
                    border = false
                ) {
                    LText(Texts.get(settings.language, "version").uppercase(), size = 11, weight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LText(update.version, size = 18, weight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onLater,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(Texts.get(settings.language, "later"), fontFamily = LuxFont, color = MaterialTheme.colorScheme.primary)
                    }
                    Button(
                        onClick = onDownload,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        MaterialSymbol(R.drawable.ic_ms_arrow_outward, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(7.dp))
                        Text(Texts.get(settings.language, "download"), fontFamily = LuxFont)
                    }
                }
            }
        }
    }
}

@Composable
fun rememberOpenExternal(): (String) -> Unit {
    val context = LocalContext.current
    return remember(context) {
        { url ->
            val safe = runCatching { Uri.parse(url) }.getOrNull()
            if (safe?.scheme == "https" && safe.host != null) {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, safe)) }
            }
        }
    }
}

@Composable
fun SmallTag(text: String, color: Color = MaterialTheme.colorScheme.primary) {
    Surface(shape = RoundedCornerShape(18.dp), color = color.copy(alpha = 0.12f)) {
        LText(text, color = color, size = 10, weight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
    }
}
