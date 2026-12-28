package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.AvatarPalette
import com.example.ui.theme.AvatarTextPalette
import com.example.util.PhoneActions

const val PRESET_AVATAR_LOTUS = "lotus"
const val PRESET_AVATAR_SUN = "sun"

@Composable
fun ContactAvatar(
    name: String,
    photoUri: String? = null,
    presetAvatarKey: String? = null,
    colorIndex: Int = 0,
    size: Dp = 52.dp,
    shape: Shape = CircleShape,
    modifier: Modifier = Modifier,
) {
    val safeIndex = ((colorIndex % AvatarPalette.size) + AvatarPalette.size) % AvatarPalette.size
    val bgColor = AvatarPalette[safeIndex]
    val fgColor = AvatarTextPalette[safeIndex]
    val contentDesc = stringResource(R.string.cd_contact_photo)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(bgColor),
        contentAlignment = Alignment.Center,
    ) {
        when {
            !photoUri.isNullOrBlank() -> {
                AsyncImage(
                    model = photoUri,
                    contentDescription = contentDesc,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }

            presetAvatarKey == PRESET_AVATAR_LOTUS -> {
                val preview = if (LocalInspectionMode.current) painterResource(R.drawable.img_avatar_lotus) else null
                AsyncImage(
                    model = R.drawable.img_avatar_lotus,
                    contentDescription = contentDesc,
                    placeholder = preview,
                    error = preview,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }

            presetAvatarKey == PRESET_AVATAR_SUN -> {
                val preview = if (LocalInspectionMode.current) painterResource(R.drawable.img_avatar_sun) else null
                AsyncImage(
                    model = R.drawable.img_avatar_sun,
                    contentDescription = contentDesc,
                    placeholder = preview,
                    error = preview,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }

            else -> {
                val fontSize = (size.value * 0.40f).coerceIn(13f, 34f).sp
                Text(
                    text = PhoneActions.initialFor(name),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = fontSize,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = fgColor,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun CalmConnectionIllustration(
    modifier: Modifier = Modifier,
) {
    val preview = if (LocalInspectionMode.current) painterResource(R.drawable.img_calm_connection) else null
    AsyncImage(
        model = R.drawable.img_calm_connection,
        contentDescription = null,
        placeholder = preview,
        error = preview,
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(24.dp)),
        contentScale = ContentScale.Crop,
    )
}

@Composable
fun LiveWaveformBars(
    amplitudes: List<Float>,
    color: Color = MaterialTheme.colorScheme.primary,
    maxHeight: Dp = 36.dp,
    barWidth: Dp = 4.dp,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.height(maxHeight),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        amplitudes.forEach { level ->
            val animated by animateFloatAsState(
                targetValue = level.coerceIn(0.10f, 1.0f),
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                label = "waveform_bar",
            )
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .height((maxHeight * animated).coerceAtLeast(4.dp))
                    .clip(RoundedCornerShape(50))
                    .background(color),
            )
        }
    }
}
