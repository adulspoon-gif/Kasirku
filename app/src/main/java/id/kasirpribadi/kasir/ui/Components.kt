package id.kasirpribadi.kasir.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.kasirpribadi.kasir.core.*
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    trailing: @Composable () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, fontSize = 12.sp, color = ThemeColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(10.dp))
        trailing()
    }
}

@Composable
fun StatusPill(online: Boolean) {
    val tint = if (online) ThemeColors.Green else ThemeColors.Red
    val txtColor = if (online) Color(0xFF6EE7B7) else Color(0xFFFDA4AF)
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.12f))
            .border(1.dp, tint.copy(alpha = 0.25f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(tint))
        Text(if (online) "Terhubung" else "Terputus", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = txtColor)
    }
}

@Composable
fun CircleIconButton(icon: ImageVector, onClick: () -> Unit, contentDescription: String = "") {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, ThemeColors.Line, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = ThemeColors.Text, modifier = Modifier.size(18.dp))
    }
}

@Composable
fun KPICard(
    title: String,
    value: Double,
    isMoney: Boolean,
    icon: ImageVector,
    note: String,
    tint: Color = ThemeColors.Blue3,
    modifier: Modifier = Modifier
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(value) {
        anim.animateTo(value.toFloat(), animationSpec = tween(750, easing = FastOutSlowInEasing))
    }
    GlassCard(modifier = modifier, padding = 14.dp, radius = 18.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, fontSize = 12.sp, color = ThemeColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            if (isMoney) Fmt.money(anim.value.toDouble()) else anim.value.roundToInt().toString(),
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(note, fontSize = 11.sp, color = ThemeColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun BarChart(points: List<DayPoint>) {
    var selectedDay by remember { mutableStateOf<String?>(null) }
    var grown by remember { mutableStateOf(false) }
    LaunchedEffect(points) { grown = true }

    val maxVal = max(points.maxOfOrNull { it.omzet } ?: 0.0, 1.0)
    val step = if (points.size <= 7) 1 else if (points.size <= 31) 5 else 15

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(205.dp),
        horizontalArrangement = Arrangement.spacedBy(if (points.size > 14) 3.dp else 8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        points.forEachIndexed { index, p ->
            val showLabel = points.size <= 7 || index % step == 0
            val ratio = (p.omzet / maxVal).toFloat().coerceIn(0f, 1f)
            val targetH = if (grown) max(6f, 140f * ratio) else 4f
            val h by animateDpAsState(targetValue = targetH.dp, animationSpec = spring(dampingRatio = 0.78f, stiffness = 220f), label = "barH")
            val isSel = selectedDay == p.day
            val (wd, num) = Fmt.chartDay(p.day)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable { selectedDay = if (isSel) null else p.day },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    if (isSel) Fmt.shortMoney(p.omzet) else " ",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ThemeColors.Blue3,
                    maxLines = 1
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (isSel) 0.95f else 0.78f)
                        .height(h)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (p.omzet > 0) ThemeColors.BarBrush
                            else SolidColor(Color.White.copy(alpha = 0.12f))
                        )
                )
                Spacer(Modifier.height(6.dp))
                Text(if (showLabel) wd else " ", fontSize = 10.sp, color = ThemeColors.Muted, maxLines = 1)
                Text(if (showLabel) num else " ", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = ThemeColors.Text.copy(alpha = 0.85f), maxLines = 1)
            }
        }
    }
}

@Composable
fun HBarRow(title: String, trailing: String, ratio: Double) {
    val anim by animateFloatAsState(targetValue = ratio.toFloat().coerceIn(0.04f, 1f), animationSpec = tween(600), label = "hbar")
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, fontSize = 13.sp, color = ThemeColors.Text, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Text(trailing, fontSize = 12.sp, color = ThemeColors.Blue3, fontWeight = FontWeight.SemiBold)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f))
                .padding(1.5.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(anim)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(ThemeColors.Blue2, ThemeColors.Blue, ThemeColors.Cyan)))
            )
        }
    }
}

@Composable
fun FloatingTabBar(
    current: AppTab,
    cartCount: Int,
    onSelect: (AppTab) -> Unit
) {
    val items = listOf(
        AppTab.Dashboard to Icons.Rounded.GridView,
        AppTab.Kasir to Icons.Rounded.ShoppingCart,
        AppTab.Riwayat to Icons.Rounded.ReceiptLong,
        AppTab.Pelanggan to Icons.Rounded.People,
        AppTab.Lainnya to Icons.Rounded.MoreHoriz
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .shadow(18.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.6f))
                .clip(CircleShape)
                .background(ThemeColors.Card.copy(alpha = 0.94f))
                .border(1.dp, ThemeColors.Line, CircleShape)
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { (tab, icon) ->
                val selected = current == tab
                val textColor by animateColorAsState(if (selected) Color.White else ThemeColors.Muted, label = "tabCol")
                Row(
                    modifier = Modifier
                        .height(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) ThemeColors.PrimaryBrush
                            else SolidColor(Color.Transparent)
                        )
                        .clickable { onSelect(tab) }
                        .padding(horizontal = if (selected) 14.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box {
                        Icon(icon, contentDescription = tab.title, tint = textColor, modifier = Modifier.size(20.dp))
                        if (tab == AppTab.Kasir && cartCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 6.dp, y = (-5).dp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(ThemeColors.Red),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(cartCount.toString(), color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (selected) {
                        Text(tab.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun ToastOverlay(toast: ToastMsg?) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 12.dp, start = 18.dp, end = 18.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(visible = toast != null, enter = fadeIn(), exit = fadeOut()) {
            toast?.let { t ->
                val bg = if (t.isError) Color(0xF52D0E18) else Color(0xF50B1936)
                val border = if (t.isError) ThemeColors.Red.copy(alpha = 0.45f) else ThemeColors.Blue3.copy(alpha = 0.45f)
                val dot = if (t.isError) ThemeColors.Red else ThemeColors.Blue3
                Row(
                    modifier = Modifier
                        .shadow(14.dp, RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                        .background(bg)
                        .border(1.dp, border, RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dot))
                    Text(t.message, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
