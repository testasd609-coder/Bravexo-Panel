package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.BravexoColors

/**
 * Full-screen atmospheric backdrop adapting smoothly across Bravexo Dark, Light,
 * and custom color palettes with luminous aurora glow and signature wave lines.
 */
@Composable
fun BravexoAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val palette = BravexoColors.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val auroraAlpha = if (palette.isDark) 0.50f else 0.42f
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.auroraTop.copy(alpha = auroraAlpha),
                        palette.auroraTop.copy(alpha = auroraAlpha * 0.35f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.06f),
                    radius = size.width * 0.95f,
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.auroraSecondary.copy(alpha = if (palette.isDark) 0.09f else 0.14f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.72f),
                    radius = size.width * 0.7f,
                )
            )
            val waveY = size.height * 0.14f
            val wavePath1 = Path().apply {
                moveTo(0f, waveY)
                cubicTo(
                    size.width * 0.28f, waveY - 38f,
                    size.width * 0.65f, waveY + 42f,
                    size.width, waveY - 12f
                )
            }
            val wavePath2 = Path().apply {
                moveTo(0f, waveY + 18f)
                cubicTo(
                    size.width * 0.35f, waveY + 48f,
                    size.width * 0.72f, waveY - 26f,
                    size.width, waveY + 22f
                )
            }
            drawPath(
                path = wavePath1,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        palette.primary.copy(alpha = if (palette.isDark) 0.24f else 0.28f),
                        palette.emerald.copy(alpha = if (palette.isDark) 0.15f else 0.20f),
                        Color.Transparent,
                    )
                ),
                style = Stroke(width = 2.2f, cap = StrokeCap.Round),
            )
            drawPath(
                path = wavePath2,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        palette.primaryBright.copy(alpha = if (palette.isDark) 0.14f else 0.18f),
                        palette.borderGlow.copy(alpha = 0.20f),
                        Color.Transparent,
                    )
                ),
                style = Stroke(width = 1.4f, cap = StrokeCap.Round),
            )
        }
        content()
    }
}

/**
 * Renders the official Bravexo SVG sygnet converted to native Android VectorDrawable XML
 * (automatically selecting dark/light contrast variant for crisp legibility on every theme).
 */
@Composable
fun BravexoLogoMark(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    val palette = BravexoColors.current
    val drawableRes = if (palette.isDark) {
        R.drawable.ic_bravexo_sygnet
    } else {
        R.drawable.ic_bravexo_sygnet_light
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = if (palette.isDark) {
                        listOf(palette.cardElevated, palette.background)
                    } else {
                        listOf(Color.White, palette.backgroundSecondary)
                    }
                )
            )
            .border(1.dp, palette.borderGlow.copy(alpha = 0.55f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = stringResource(R.string.cd_bravexo_logo),
            modifier = Modifier.size(size * 0.78f),
        )
    }
}

@Composable
fun BravexoWordmark(
    modifier: Modifier = Modifier,
    logoSize: Dp = 36.dp,
) {
    val palette = BravexoColors.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BravexoLogoMark(size = logoSize)
        Text(
            text = "Bravexo",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
            ),
        )
    }
}

@Composable
fun BravexoLiveDot(
    color: Color? = null,
    size: Dp = 8.dp,
) {
    val dotColor = color ?: BravexoColors.current.emerald
    val transition = rememberInfiniteTransition(label = "live_pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(950),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(dotColor.copy(alpha = alpha))
    )
}

@Composable
fun BravexoBadgePill(
    text: String,
    modifier: Modifier = Modifier,
    dotColor: Color? = BravexoColors.current.emerald,
    containerColor: Color = BravexoColors.current.pillBg,
    borderColor: Color = BravexoColors.current.borderGlow.copy(alpha = 0.55f),
    textColor: Color = BravexoColors.current.primaryBright,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            if (dotColor != null) {
                BravexoLiveDot(color = dotColor, size = 7.dp)
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = textColor,
            )
        }
    }
}

@Composable
fun BravexoGlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = BravexoColors.current.borderSubtle,
    containerColor: Color = BravexoColors.current.cardSurface.copy(alpha = 0.96f),
    cornerRadius: Dp = 20.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = BravexoColors.current
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        containerColor,
                        if (palette.isDark) palette.backgroundSecondary.copy(alpha = 0.96f) else palette.cardSurface,
                    )
                )
            )
            .border(1.dp, borderColor, shape)
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun BravexoPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "",
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingContent: (@Composable () -> Unit)? = null,
) {
    val palette = BravexoColors.current
    val shape = RoundedCornerShape(16.dp)
    val bgBrush = if (enabled) {
        Brush.verticalGradient(
            colors = listOf(
                palette.ctaTop,
                palette.ctaMid,
                palette.ctaBottom,
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(palette.cardElevated, palette.cardSurface)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .clip(shape)
            .background(bgBrush)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = if (enabled) {
                        listOf(palette.primaryBright.copy(alpha = 0.85f), palette.borderGlow.copy(alpha = 0.45f))
                    } else {
                        listOf(palette.borderSubtle, palette.borderSubtle)
                    }
                ),
                shape = shape,
            )
            .clickable(
                enabled = enabled && !isLoading,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isLoading) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = palette.onCta,
                    strokeWidth = 2.dp,
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.onCta,
                )
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                leadingContent?.invoke()
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (enabled) palette.onCta else palette.textMuted,
                )
            }
        }
    }
}

@Composable
fun BravexoTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    testTag: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val palette = BravexoColors.current
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = palette.textPrimary,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textMuted,
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
            singleLine = singleLine,
            minLines = minLines,
            isError = isError,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            shape = RoundedCornerShape(14.dp),
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = palette.inputBg,
                unfocusedContainerColor = palette.inputBg,
                focusedBorderColor = palette.primary,
                unfocusedBorderColor = palette.borderSubtle,
                errorBorderColor = palette.rose,
                cursorColor = palette.primary,
                focusedTextColor = palette.textPrimary,
                unfocusedTextColor = palette.textPrimary,
            ),
        )
    }
}
