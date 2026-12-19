package com.nottin.app.ui.components

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nottin.app.ui.theme.NColors

/** Diagonal-cut wallet + rising growth arrow logo, matching the app launcher icon. */
@Composable
fun NottinLogo(size: Dp, modifier: Modifier = Modifier) {
    val p = NColors.palette
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        drawCircle(
            Brush.radialGradient(listOf(p.logoGlow, Color.Transparent)),
            radius = w * 0.64f,
        )

        val backFlap = Path().apply {
            moveTo(w * 0.167f, h * 0.267f)
            lineTo(w * 0.658f, h * 0.058f)
            cubicTo(w * 0.703f, h * 0.040f, w * 0.753f, h * 0.065f, w * 0.768f, h * 0.112f)
            lineTo(w * 0.797f, h * 0.203f)
            lineTo(w * 0.167f, h * 0.308f)
            close()
        }
        drawPath(
            backFlap,
            Brush.linearGradient(
                p.logoBackGradient,
                start = Offset(w * 0.2f, h * 0.1f),
                end = Offset(w * 0.78f, h * 0.3f),
            ),
        )

        val frontWallet = Path().apply {
            moveTo(w * 0.067f, h * 0.347f)
            cubicTo(w * 0.067f, h * 0.293f, w * 0.105f, h * 0.248f, w * 0.158f, h * 0.240f)
            lineTo(w * 0.837f, h * 0.137f)
            cubicTo(w * 0.898f, h * 0.127f, w * 0.935f, h * 0.198f, w * 0.890f, h * 0.243f)
            lineTo(w * 0.207f, h * 0.825f)
            cubicTo(w * 0.143f, h * 0.880f, w * 0.067f, h * 0.835f, w * 0.067f, h * 0.752f)
            close()
        }
        drawPath(
            frontWallet,
            Brush.linearGradient(
                p.logoFrontGradient,
                start = Offset(w * 0.75f, h * 0.14f),
                end = Offset(w * 0.10f, h * 0.84f),
            ),
        )

        val topHighlight = Path().apply {
            moveTo(w * 0.125f, h * 0.258f)
            lineTo(w * 0.837f, h * 0.150f)
            cubicTo(w * 0.863f, h * 0.147f, w * 0.887f, h * 0.160f, w * 0.892f, h * 0.183f)
        }
        drawPath(
            topHighlight,
            color = Color(0xCCFFFFFF),
            style = Stroke(width = (w * 0.026f).coerceAtLeast(1.2f), cap = StrokeCap.Round),
        )

        val arrowLine = Path().apply {
            moveTo(w * 0.358f, h * 0.887f)
            lineTo(w * 0.547f, h * 0.692f)
            lineTo(w * 0.642f, h * 0.770f)
            lineTo(w * 0.853f, h * 0.550f)
        }
        drawPath(
            arrowLine,
            brush = Brush.linearGradient(
                p.logoArrowGradient,
                start = Offset(w * 0.88f, h * 0.50f),
                end = Offset(w * 0.35f, h * 0.90f),
            ),
            style = Stroke(
                width = (w * 0.086f).coerceAtLeast(2.5f),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )

        val arrowHead = Path().apply {
            moveTo(w * 0.737f, h * 0.525f)
            lineTo(w * 0.913f, h * 0.490f)
            cubicTo(w * 0.930f, h * 0.487f, w * 0.943f, h * 0.502f, w * 0.938f, h * 0.518f)
            lineTo(w * 0.893f, h * 0.687f)
            close()
        }
        drawPath(
            arrowHead,
            Brush.linearGradient(
                p.logoHeadGradient,
                start = Offset(w * 0.93f, h * 0.49f),
                end = Offset(w * 0.74f, h * 0.68f),
            ),
        )
    }
}

@Composable
fun BrandHeader(logoSize: Dp = 72.dp) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        NottinLogo(logoSize)
        Spacer(Modifier.width(12.dp))
        Box(Modifier.width(1.dp).height(logoSize * 0.8f).background(NColors.Stroke))
        Spacer(Modifier.width(12.dp))
        Column {
            Text("Nottin", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold)
            Text("WORK & PAYMENT TRACKER", color = NColors.Muted, fontSize = 10.sp, letterSpacing = 3.sp)
        }
    }
}

/** Dark background with theme glow + light arcs, matching the active theme. */
@Composable
fun GlowBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val p = NColors.palette
    Box(
        modifier
            .fillMaxSize()
            .background(p.bg)
            .drawBehind {
                val w = size.width
                val h = size.height
                drawRect(Brush.radialGradient(listOf(p.glowTop, Color.Transparent), center = Offset(w * 0.1f, 0f), radius = w * 1.1f))
                drawRect(Brush.radialGradient(listOf(p.glowBottom, Color.Transparent), center = Offset(w, h), radius = w))
                drawArc(
                    p.arcTop, 190f, 80f, false,
                    topLeft = Offset(-w * 0.5f, -h * 0.2f), size = Size(w * 1.6f, h * 0.6f),
                    style = Stroke(width = 1.5.dp.toPx()),
                )
                drawArc(
                    p.arcBottom, 200f, 70f, false,
                    topLeft = Offset(w * 0.3f, h * 0.82f), size = Size(w * 1.4f, h * 0.6f),
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            },
        content = content,
    )
}

/** Adds a springy pop/bounce scale animation when any button, card, or nav item is pressed. */
fun Modifier.popClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.94f,
    onClick: () -> Unit,
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "popScale",
    )
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = interaction, indication = LocalIndication.current, enabled = enabled, onClick = onClick)
}

/** IconButton with a bouncy pop press animation. */
@Composable
fun PopIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.85f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "iconPop",
    )
    IconButton(
        onClick = onClick,
        modifier = modifier.graphicsLayer { scaleX = scale; scaleY = scale },
        enabled = enabled,
        interactionSource = interaction,
        content = content,
    )
}

/** Shared pop-up navigation transition for screens and tabs. */
fun <S> popNavTransition(): AnimatedContentTransitionScope<S>.() -> ContentTransform = {
    (scaleIn(
        initialScale = 0.92f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
    ) + fadeIn(tween(180))) togetherWith (scaleOut(
        targetScale = 0.95f,
        animationSpec = tween(140),
    ) + fadeOut(tween(140)))
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(shape)
            .background(
                if (enabled) Brush.horizontalGradient(listOf(NColors.Primary, NColors.PrimaryDeep))
                else SolidColor(NColors.Surface2)
            )
            .popClickable(enabled = enabled && !loading, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
        else Text(text, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
    }
}

@Composable
fun GoogleButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .popClickable(enabled = enabled, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.size(26.dp).clip(CircleShape).border(1.dp, Color(0xFFE5E7EB), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Text("G", color = Color(0xFF4285F4), fontWeight = FontWeight.Bold, fontSize = 16.sp) }
        Spacer(Modifier.width(12.dp))
        Text(text, color = Color(0xFF1F1F1F), fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
    }
}

@Composable
fun NField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    leading: ImageVector? = null,
    prefix: String? = null,
) {
    var show by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = { Text(label) },
        singleLine = true,
        leadingIcon = if (leading != null) { { Icon(leading, null, tint = NColors.Light) } } else null,
        prefix = if (prefix != null) { { Text(prefix, color = NColors.Light) } } else null,
        trailingIcon = if (isPassword) {
            {
                IconButton(onClick = { show = !show }) {
                    Icon(if (show) Icons.Default.VisibilityOff else Icons.Default.Visibility, "Show password", tint = NColors.Muted)
                }
            }
        } else null,
        visualTransformation = if (isPassword && !show) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (isPassword) KeyboardType.Password else keyboardType),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NColors.Primary,
            unfocusedBorderColor = NColors.Stroke,
            focusedContainerColor = NColors.Surface,
            unfocusedContainerColor = NColors.Surface,
            focusedLabelColor = NColors.Light,
            unfocusedLabelColor = NColors.Muted,
            cursorColor = NColors.Light,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
        ),
    )
}

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(NColors.Surface)
            .border(1.dp, NColors.Stroke, shape)
            .padding(16.dp),
        content = content,
    )
}

@Composable
fun StatusChip(done: Boolean, onClick: (() -> Unit)? = null) {
    val color = if (done) NColors.Green else NColors.Amber
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.15f))
            .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(50))
            .then(if (onClick != null) Modifier.popClickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) { Text(if (done) "✓ Done" else "● Pending", color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
fun ErrorText(msg: String) {
    Text(msg, color = NColors.Red, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
}
