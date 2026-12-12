package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DeepOceanBlue
import com.example.ui.theme.OceanTeal
import com.example.ui.theme.WaveCyan
import kotlin.math.roundToInt

@Composable
fun WaveLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val r = w * 0.46f
        val cx = w / 2f
        val cy = h / 2f

        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(DeepOceanBlue, OceanTeal)
            ),
            radius = r,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = WaveCyan,
            radius = r * 0.82f,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.06f)
        )
        val wavePath = Path().apply {
            moveTo(cx - r * 0.56f, cy + r * 0.14f)
            cubicTo(
                cx - r * 0.25f, cy - r * 0.36f,
                cx + r * 0.05f, cy + r * 0.36f,
                cx + r * 0.56f, cy - r * 0.10f
            )
        }
        drawPath(
            path = wavePath,
            color = Color.White,
            style = Stroke(width = w * 0.10f, cap = StrokeCap.Round)
        )
        drawCircle(
            color = WaveCyan,
            radius = w * 0.07f,
            center = Offset(cx + r * 0.28f, cy - r * 0.30f)
        )
    }
}

@Composable
fun BeforeAfterComparisonView(
    beforeBitmap: Bitmap,
    afterBitmap: Bitmap,
    modifier: Modifier = Modifier
) {
    var splitRatio by remember { mutableFloatStateOf(0.5f) }

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.Black)
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, dragAmount ->
                    change.consume()
                    val delta = dragAmount / size.width.toFloat().coerceAtLeast(1f)
                    splitRatio = (splitRatio + delta).coerceIn(0.05f, 0.95f)
                }
            }
            .testTag("before_after_comparison")
    ) {
        val fullWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
        val splitX = (fullWidthPx * splitRatio).roundToInt()

        // After (Full layer beneath)
        Image(
            bitmap = afterBitmap.asImageBitmap(),
            contentDescription = "After edit",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )

        // Before (Clipped left side)
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(splitRatio)
                .clipToBounds()
        ) {
            Image(
                bitmap = beforeBitmap.asImageBitmap(),
                contentDescription = "Before edit",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(this@BoxWithConstraints.maxWidth)
                    .height(this@BoxWithConstraints.maxHeight)
            )
        }

        // Divider Line
        Box(
            modifier = Modifier
                .offset { IntOffset(splitX - 2, 0) }
                .width(3.dp)
                .fillMaxHeight()
                .background(WaveCyan)
        )

        // Handle Knob
        Surface(
            shape = CircleShape,
            color = DeepOceanBlue,
            shadowElevation = 6.dp,
            modifier = Modifier
                .offset { IntOffset(splitX - 34, 0) }
                .align(Alignment.CenterStart)
                .size(36.dp)
                .border(2.dp, Color.White, CircleShape)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.CompareArrows,
                    contentDescription = "Drag to compare Before and After",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Labels
        Surface(
            color = Color.Black.copy(alpha = 0.62f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
        ) {
            Text(
                text = "BEFORE",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Surface(
            color = OceanTeal.copy(alpha = 0.85f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
        ) {
            Text(
                text = "AFTER",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun PhotoSourcePickerDialog(
    title: String = "Select Photo Source",
    onDismiss: () -> Unit,
    onPickPhotoPicker: () -> Unit,
    onBrowseFiles: () -> Unit,
    onOpenCamera: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SourceOptionRow(
                    icon = Icons.Rounded.PhotoLibrary,
                    title = "Photo Gallery",
                    subtitle = "Android Photo Picker (recommended)",
                    tag = "source_photo_picker",
                    onClick = {
                        onDismiss()
                        onPickPhotoPicker()
                    }
                )
                SourceOptionRow(
                    icon = Icons.Rounded.FolderOpen,
                    title = "Browse Folders & Albums",
                    subtitle = "JPEG, PNG, WEBP via system file browser",
                    tag = "source_browse_files",
                    onClick = {
                        onDismiss()
                        onBrowseFiles()
                    }
                )
                SourceOptionRow(
                    icon = Icons.Rounded.CameraAlt,
                    title = "Take a Photo",
                    subtitle = "Open Wave Photo camera",
                    tag = "source_open_camera",
                    onClick = {
                        onDismiss()
                        onOpenCamera()
                    }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun SourceOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
