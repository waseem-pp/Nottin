package com.nottin.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.nottin.app.ui.theme.NColors
import kotlin.math.abs

// ---------------------------------------------------------------- icons & colours

fun workCategoryIcon(cat: String): ImageVector = when (cat) {
    "Poster" -> Icons.Outlined.Image
    "Logo" -> Icons.Outlined.AutoAwesome
    "Banner" -> Icons.Outlined.Panorama
    "Branding" -> Icons.Outlined.Palette
    "Social Post" -> Icons.Outlined.Share
    "UI Design" -> Icons.Outlined.PhoneAndroid
    "Video" -> Icons.Outlined.Movie
    else -> Icons.Outlined.Brush
}

fun workCategoryColors(cat: String): List<Color> = NColors.palette.tileGradient

fun expenseIcon(cat: String): ImageVector = when (cat) {
    "Software / Tools" -> Icons.Outlined.DesktopWindows
    "Internet" -> Icons.Outlined.Wifi
    "Hardware" -> Icons.Outlined.Computer
    "Office Supplies" -> Icons.Outlined.Inventory2
    "Marketing" -> Icons.Outlined.Campaign
    "Travel" -> Icons.Outlined.Flight
    "Food" -> Icons.Outlined.Restaurant
    else -> Icons.Outlined.Receipt
}

fun noticeIcon(type: String): ImageVector = when (type) {
    "update" -> Icons.Outlined.Info
    "offer" -> Icons.Outlined.CardGiftcard
    "maintenance" -> Icons.Outlined.Settings
    "thanks" -> Icons.Outlined.StarOutline
    else -> Icons.Outlined.Campaign
}

private val avatarColors = listOf(
    Color(0xFF16A34A), Color(0xFF7C3AED), Color(0xFF2563EB), Color(0xFFDB2777), Color(0xFFEA580C), Color(0xFF0891B2),
)

// ---------------------------------------------------------------- headers & rows

@Composable
fun PageHeader(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) PopIconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
        }
        Text(
            title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = if (onBack == null) 4.dp else 0.dp),
        )
        actions()
    }
}

@Composable
fun AddCircleButton(onClick: () -> Unit) {
    Box(
        Modifier.padding(start = 4.dp).size(36.dp).clip(CircleShape)
            .background(Brush.linearGradient(listOf(NColors.Primary, NColors.PrimaryDeep)))
            .popClickable(pressedScale = 0.88f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Filled.Add, "Add", tint = Color.White) }
}

@Composable
fun BadgedIconButton(icon: ImageVector, count: Int, onClick: () -> Unit) {
    val p = NColors.palette
    Box(
        Modifier.size(42.dp).clip(CircleShape)
            .background(Brush.linearGradient(p.badgeBgGradient))
            .border(1.dp, p.badgeBorder, CircleShape)
            .popClickable(pressedScale = 0.88f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
        if (count > 0) Box(
            Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 6.dp).size(10.dp)
                .clip(CircleShape).background(p.dotAccent).border(1.5.dp, p.bg, CircleShape),
        )
    }
}

@Composable
fun SectionHeader(title: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (action != null) Text(
            "$action →", color = NColors.Light, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.popClickable(onClick = onAction).padding(4.dp),
        )
    }
}

@Composable
fun ListCard(onClick: (() -> Unit)? = null, content: @Composable RowScope.() -> Unit) {
    val p = NColors.palette
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(p.cardGradient))
            .border(1.dp, p.cardBorder, shape)
            .then(if (onClick != null) Modifier.popClickable(pressedScale = 0.96f, onClick = onClick) else Modifier)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
fun Chevron() = Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = NColors.Muted)

@Composable
fun MenuRow(icon: ImageVector, title: String, subtitle: String, badge: Int = 0, trailing: String? = null, onClick: () -> Unit) {
    ListCard(onClick) {
        IconTile(icon, 46.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text(subtitle, color = NColors.Muted, fontSize = 13.sp)
        }
        if (badge > 0) Box(
            Modifier.size(24.dp).clip(CircleShape).background(NColors.Primary), contentAlignment = Alignment.Center,
        ) { Text("$badge", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        if (trailing != null) Text(trailing, color = NColors.Muted, fontSize = 13.sp)
        Spacer(Modifier.width(6.dp))
        Chevron()
    }
}

@Composable
fun EmptyHint(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        NottinLogo(64.dp)
        Spacer(Modifier.height(10.dp))
        Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
        Text(subtitle, color = NColors.Muted, fontSize = 13.sp)
    }
}

// ---------------------------------------------------------------- tiles & avatars

@Composable
fun CategoryTile(category: String, size: Dp = 52.dp) {
    val p = NColors.palette
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier.size(size).clip(shape)
            .background(Brush.linearGradient(p.tileGradient))
            .border(1.dp, p.tileBorder, shape),
        contentAlignment = Alignment.Center,
    ) { Icon(workCategoryIcon(category), null, tint = Color.White, modifier = Modifier.size(size * 0.45f)) }
}

/** Rounded tile with an icon (menu rows, cards). */
@Composable
fun IconTile(icon: ImageVector, size: Dp = 44.dp) {
    val p = NColors.palette
    Box(
        Modifier.size(size).clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(p.iconTileGradient))
            .border(1.dp, p.stroke, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = p.light, modifier = Modifier.size(size * 0.5f)) }
}

/** Round icon (notifications, expenses). */
@Composable
fun IconCircle(icon: ImageVector, size: Dp = 48.dp) {
    val p = NColors.palette
    Box(
        Modifier.size(size).clip(CircleShape)
            .background(Brush.radialGradient(p.iconCircleGradient))
            .border(1.dp, p.stroke, CircleShape),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = p.light, modifier = Modifier.size(size * 0.5f)) }
}

@Composable
fun LetterAvatar(name: String, size: Dp = 44.dp) {
    val color = avatarColors[abs(name.hashCode()) % avatarColors.size]
    Box(
        Modifier.size(size).clip(CircleShape).background(color.copy(alpha = 0.85f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            name.trim().take(1).uppercase().ifBlank { "?" }, color = Color.White,
            fontWeight = FontWeight.Bold, fontSize = (size.value * 0.42f).sp,
        )
    }
}

/** Google profile photo (or first letter). */
@Composable
fun Avatar(name: String?, photoUrl: String?, size: Dp, modifier: Modifier = Modifier, ring: Boolean = false) {
    val m = modifier.size(size)
        .then(
            if (ring) Modifier.border(3.dp, Brush.linearGradient(listOf(NColors.Light, NColors.Primary)), CircleShape).padding(6.dp)
            else Modifier
        )
        .clip(CircleShape)
    if (photoUrl != null) {
        AsyncImage(model = photoUrl, contentDescription = name, modifier = m, contentScale = ContentScale.Crop)
    } else {
        Box(m.background(NColors.Primary.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
            Text((name ?: "?").take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.4f).sp)
        }
    }
}

// ---------------------------------------------------------------- chips & badges

@Composable
fun TabChips(options: List<String>, selected: Int, onSelect: (Int) -> Unit, fill: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        options.forEachIndexed { i, label ->
            val sel = i == selected
            val shape = RoundedCornerShape(14.dp)
            Box(
                Modifier
                    .then(if (fill) Modifier.weight(1f) else Modifier)
                    .clip(shape)
                    .background(if (sel) Brush.horizontalGradient(listOf(NColors.Primary, NColors.PrimaryDeep)) else SolidColor(Color.Transparent))
                    .border(1.dp, if (sel) Color.Transparent else NColors.Stroke, shape)
                    .popClickable(pressedScale = 0.92f) { onSelect(i) }
                    .padding(horizontal = 18.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label, color = if (sel) Color.White else NColors.Muted, fontSize = 14.sp,
                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
fun SelectChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        Modifier.clip(shape)
            .background(if (selected) Brush.horizontalGradient(listOf(NColors.Primary, NColors.PrimaryDeep)) else SolidColor(NColors.Surface))
            .border(1.dp, if (selected) Color.Transparent else NColors.Stroke, shape)
            .popClickable(pressedScale = 0.92f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) { Text(label, color = if (selected) Color.White else NColors.Muted, fontSize = 13.sp) }
}

@Composable
fun StatusBadge(finished: Boolean, onClick: (() -> Unit)? = null) {
    val c = if (finished) NColors.Green else Color(0xFFFB923C)
    Box(
        Modifier.clip(RoundedCornerShape(50)).background(c.copy(alpha = 0.18f))
            .then(if (onClick != null) Modifier.popClickable(pressedScale = 0.92f, onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 5.dp),
    ) { Text(if (finished) "Finished" else "Pending", color = c, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
fun GrowthChip(pct: Int?, goodWhenUp: Boolean = true) {
    if (pct == null) return
    val up = pct >= 0
    val c = if (up == goodWhenUp) NColors.Green else NColors.Red
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(c.copy(alpha = 0.15f)).padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (up) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward, null, tint = c, modifier = Modifier.size(12.dp))
        Spacer(Modifier.width(2.dp))
        Text("${if (up) "+" else ""}${abs(pct)}%", color = c, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun LiveDot() {
    val t = rememberInfiniteTransition(label = "live")
    val a by t.animateFloat(0.3f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "a")
    Box(Modifier.size(8.dp).alpha(a).clip(CircleShape).background(NColors.palette.liveDot))
}

// ---------------------------------------------------------------- form fields

@Composable
fun FieldLabel(text: String, required: Boolean = false) {
    Row(Modifier.padding(top = 12.dp, bottom = 6.dp)) {
        Text(text, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        if (required) Text(" *", color = NColors.Red, fontSize = 14.sp)
    }
}

@Composable
private fun FieldBox(onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().height(56.dp).clip(shape).background(NColors.Surface)
            .border(1.dp, NColors.Stroke, shape).popClickable(pressedScale = 0.97f, onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
fun NTextArea(value: String, onValueChange: (String) -> Unit, placeholder: String) {
    OutlinedTextField(
        value = value, onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp),
        placeholder = { Text(placeholder, color = NColors.Muted) },
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NColors.Primary, unfocusedBorderColor = NColors.Stroke,
            focusedContainerColor = NColors.Surface, unfocusedContainerColor = NColors.Surface,
            cursorColor = NColors.Light, focusedTextColor = Color.White, unfocusedTextColor = Color.White,
        ),
    )
}

@Composable
fun DateField(text: String, onClick: () -> Unit) {
    FieldBox(onClick) {
        Icon(Icons.Outlined.Event, null, tint = NColors.Light)
        Spacer(Modifier.width(12.dp))
        Text(text, color = NColors.Muted, modifier = Modifier.weight(1f))
        Icon(Icons.Outlined.CalendarMonth, null, tint = NColors.Muted)
    }
}

/** Tappable field that opens a list (category / client pickers). */
@Composable
fun <T> DropdownField(
    selectedText: String,
    leading: @Composable () -> Unit,
    options: List<T>,
    optionText: (T) -> String,
    optionLeading: (@Composable (T) -> Unit)? = null,
    onSelect: (T) -> Unit,
    extraItem: Pair<String, () -> Unit>? = null,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        FieldBox({ open = true }) {
            leading()
            Spacer(Modifier.width(12.dp))
            Text(selectedText, color = Color.White, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Icon(Icons.Filled.KeyboardArrowDown, null, tint = NColors.Muted)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, modifier = Modifier.background(NColors.Surface2)) {
            options.forEach { o ->
                DropdownMenuItem(
                    text = { Text(optionText(o), color = Color.White) },
                    leadingIcon = if (optionLeading != null) { { optionLeading(o) } } else null,
                    onClick = { open = false; onSelect(o) },
                )
            }
            if (extraItem != null) {
                HorizontalDivider(color = NColors.Stroke)
                DropdownMenuItem(
                    text = { Text(extraItem.first, color = NColors.Light, fontWeight = FontWeight.SemiBold) },
                    leadingIcon = { Icon(Icons.Filled.Add, null, tint = NColors.Light) },
                    onClick = { open = false; extraItem.second() },
                )
            }
        }
    }
}

// ---------------------------------------------------------------- charts

/** Smooth glowing line chart (earnings). */
@Composable
fun LineChart(values: List<Float>, modifier: Modifier = Modifier, labels: List<String> = emptyList(), lineColor: Color = NColors.palette.chartLine) {
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().weight(1f)) {
            if (values.size < 2) return@Canvas
            val max = values.max().coerceAtLeast(1f)
            val w = size.width
            val h = size.height
            val pad = 10.dp.toPx()
            val pts = values.mapIndexed { i, v -> Offset(i * w / (values.size - 1), h - pad - v / max * (h - pad * 2)) }
            val line = Path().apply {
                moveTo(pts[0].x, pts[0].y)
                for (i in 1 until pts.size) {
                    val p0 = pts[i - 1]; val p1 = pts[i]; val cx = (p0.x + p1.x) / 2
                    cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                }
            }
            val fill = Path().apply { addPath(line); lineTo(w, h); lineTo(0f, h); close() }
            drawPath(fill, Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.45f), Color.Transparent)))
            drawPath(line, lineColor, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
            val step = (pts.size / 6).coerceAtLeast(1)
            for (i in pts.indices step step) drawCircle(lineColor, radius = 3.dp.toPx(), center = pts[i])
            val last = pts.last()
            drawCircle(lineColor.copy(alpha = 0.3f), radius = 10.dp.toPx(), center = last)
            drawCircle(Color.White, radius = 4.5.dp.toPx(), center = last)
        }
        if (labels.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            labels.forEach { Text(it, color = NColors.Muted, fontSize = 10.sp) }
        }
    }
}

/** Small rising bars (expenses card). */
@Composable
fun MiniBars(values: List<Float>, modifier: Modifier = Modifier) {
    val barColor = NColors.Primary
    Canvas(modifier) {
        if (values.isEmpty()) return@Canvas
        val max = values.max().coerceAtLeast(1f)
        val gap = 6.dp.toPx()
        val bw = (size.width - gap * (values.size - 1)) / values.size
        values.forEachIndexed { i, v ->
            val bh = (v / max * size.height).coerceAtLeast(4.dp.toPx())
            drawRoundRect(
                color = barColor.copy(alpha = 0.35f + 0.65f * (i + 1) / values.size),
                topLeft = Offset(i * (bw + gap), size.height - bh),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(bw / 2),
            )
        }
    }
}

// ---------------------------------------------------------------- bottom navigation

private data class NavTab(val tabIndex: Int, val label: String, val icon: ImageVector)

private val leftNavTabs = listOf(
    NavTab(0, "Home", Icons.Outlined.Home),
    NavTab(1, "Expense", Icons.Outlined.AccountBalanceWallet),
)

private val rightNavTabs = listOf(
    NavTab(3, "Clients", Icons.Outlined.People),
    NavTab(4, "Insights", Icons.Outlined.BarChart),
)

@Composable
private fun BottomTabButton(
    tab: NavTab,
    selected: Boolean,
    onSelect: (Int) -> Unit,
) {
    val p = NColors.palette
    val popScale by animateFloatAsState(
        targetValue = if (selected) 1.05f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "navTabPop",
    )
    val itemShape = RoundedCornerShape(20.dp)
    Box(
        Modifier
            .size(width = 58.dp, height = 46.dp)
            .graphicsLayer { scaleX = popScale; scaleY = popScale }
            .clip(itemShape)
            .background(
                if (selected) Brush.verticalGradient(p.activeTabGradient)
                else SolidColor(Color.Transparent)
            )
            .then(if (selected) Modifier.border(1.dp, p.activeTabBorder, itemShape) else Modifier)
            .popClickable(pressedScale = 0.88f) { onSelect(tab.tabIndex) },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            tab.icon,
            contentDescription = tab.label,
            tint = if (selected) Color.White else p.muted,
            modifier = Modifier.size(23.dp),
        )
    }
}

@Composable
fun BottomBar(
    selected: Int,
    onSelect: (Int) -> Unit,
    onAddClick: () -> Unit = { onSelect(2) },
) {
    val p = NColors.palette
    val barShape = RoundedCornerShape(34.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .navigationBarsPadding()
            .padding(bottom = 10.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        // Floating pill bar
        Row(
            Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(barShape)
                .background(Brush.verticalGradient(p.barGradient))
                .border(1.dp, Brush.linearGradient(p.barBorder), barShape)
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leftNavTabs.forEach { tab ->
                BottomTabButton(tab, selected == tab.tabIndex, onSelect)
            }
            Spacer(Modifier.width(66.dp))
            rightNavTabs.forEach { tab ->
                BottomTabButton(tab, selected == tab.tabIndex, onSelect)
            }
        }

        // Elevated circular '+' button in center
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-12).dp)
                .size(62.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(p.centerBtnGradient))
                .border(1.5.dp, Brush.linearGradient(p.centerBtnBorder), CircleShape)
                .popClickable(pressedScale = 0.88f, onClick = onAddClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.Add,
                contentDescription = "Quick Add",
                tint = Color.White,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}