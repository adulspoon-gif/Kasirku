package id.kasirpribadi.kasir.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.kasirpribadi.kasir.core.*
import kotlinx.coroutines.launch
import kotlin.math.max

@Composable
fun DashboardScreen(app: AppState) {
    var selectedSale by remember { mutableStateOf<Sale?>(null) }
    var refreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        if (app.summary == null) app.loadDashboard(7)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeader(
            title = "Halo, ${app.me?.name ?: ""}",
            subtitle = Fmt.dayTitle()
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusPill(app.online)
                CircleIconButton(
                    icon = if (app.soundOn) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                    onClick = { app.toggleSound() }
                )
                CircleIconButton(
                    icon = Icons.Rounded.Refresh,
                    onClick = {
                        scope.launch {
                            refreshing = true
                            app.refreshAll()
                            refreshing = false
                        }
                    }
                )
            }
        }

        val s = app.summary
        if (s == null) {
            if (refreshing) {
                Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ThemeColors.Blue3)
                }
            } else {
                EmptyState(Icons.Rounded.WifiOff, "Data belum bisa dimuat. Tekan tombol segarkan di kanan atas.")
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                KPICard(
                    title = "Omzet hari ini",
                    value = s.today.omzet,
                    isMoney = true,
                    icon = Icons.Rounded.TrendingUp,
                    note = "${s.today.count.toInt()} transaksi hari ini",
                    tint = ThemeColors.Blue3,
                    modifier = Modifier.weight(1f)
                )
                KPICard(
                    title = "Total penjualan",
                    value = s.all.omzet,
                    isMoney = true,
                    icon = Icons.Rounded.CreditCard,
                    note = "${s.all.count.toInt()} transaksi tersimpan",
                    tint = ThemeColors.Cyan,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                KPICard(
                    title = "Pelanggan",
                    value = s.customers.toDouble(),
                    isMoney = false,
                    icon = Icons.Rounded.People,
                    note = "Pelanggan terdaftar",
                    tint = ThemeColors.Green,
                    modifier = Modifier.weight(1f)
                )
                KPICard(
                    title = "Produk",
                    value = s.products.toDouble(),
                    isMoney = false,
                    icon = Icons.Rounded.Inventory2,
                    note = "Siap dipakai di kasir",
                    tint = ThemeColors.Violet,
                    modifier = Modifier.weight(1f)
                )
            }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle("Penjualan 7 hari terakhir", "Ketuk batang untuk melihat nilainya")
                    PillBadge(Fmt.money(s.period.omzet))
                }
                Spacer(Modifier.height(14.dp))
                BarChart(s.daily)
            }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionTitle("Produk terlaris", "7 hari terakhir")
                Spacer(Modifier.height(12.dp))
                if (s.top.isEmpty()) {
                    EmptyState(Icons.Rounded.Inventory2, "Belum ada penjualan pada periode ini.")
                } else {
                    val maxV = max(s.top.maxOfOrNull { it.omzet } ?: 1.0, 1.0)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        s.top.forEach { t ->
                            HBarRow(
                                title = t.name,
                                trailing = "${Fmt.money(t.omzet)} · ${Fmt.qty(t.qty)} terjual",
                                ratio = t.omzet / maxV
                            )
                        }
                    }
                }
            }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle("Transaksi terbaru")
                    Text(
                        "Lihat semua",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ThemeColors.Blue3,
                        modifier = Modifier.clickable { app.tab = AppTab.Riwayat }
                    )
                }
                Spacer(Modifier.height(10.dp))
                if (s.recent.isEmpty()) {
                    EmptyState(Icons.Rounded.ReceiptLong, "Belum ada transaksi.")
                } else {
                    s.recent.forEachIndexed { idx, r ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    scope.launch { selectedSale = app.getSale(r.id) }
                                }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(r.invoice, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text("${r.customerLabel} · ${Fmt.dateTime(r.date)}", color = ThemeColors.Muted, fontSize = 12.sp)
                            }
                            Text(Fmt.money(r.total), color = ThemeColors.Blue3, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        if (idx < s.recent.lastIndex) HorizontalDivider(color = ThemeColors.Line)
                    }
                }
            }
        }

        Spacer(Modifier.height(92.dp))
    }

    selectedSale?.let { sale ->
        ReceiptDialog(sale = sale, app = app, onDismiss = { selectedSale = null })
    }
}
