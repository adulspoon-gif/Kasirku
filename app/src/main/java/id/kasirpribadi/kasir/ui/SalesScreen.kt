package id.kasirpribadi.kasir.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.kasirpribadi.kasir.core.*
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min

@Composable
fun SalesScreen(app: AppState) {
    var query by remember { mutableStateOf("") }
    var selectedSale by remember { mutableStateOf<Sale?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { app.loadSales() }

    val filtered = remember(query, app.sales) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) app.sales
        else app.sales.filter { "${it.invoice} ${it.customerLabel}".lowercase().contains(q) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenHeader("Riwayat", "${filtered.size} transaksi tersimpan") {
            CircleIconButton(Icons.Rounded.Refresh, onClick = { scope.launch { app.loadSales() } })
        }

        DarkField(
            value = query,
            onValueChange = { query = it },
            placeholder = "Cari nomor nota atau pelanggan...",
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ThemeColors.Muted) }
        )

        if (filtered.isEmpty()) {
            EmptyState(Icons.Rounded.ReceiptLong, "Belum ada transaksi.")
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 96.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filtered, key = { it.id }) { s ->
                    val np = parseSaleNote(s.note)
                    val dp = min(s.total, np.dp)
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { scope.launch { selectedSale = app.getSale(s.id) ?: s } },
                        padding = 14.dp,
                        radius = 16.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(s.invoice, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text("${s.customerLabel} · ${s.items.size} item", color = ThemeColors.Muted, fontSize = 12.sp)
                                Text(Fmt.dateTime(s.date), color = ThemeColors.Muted.copy(alpha = 0.8f), fontSize = 11.sp)
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(Fmt.money(s.total), color = ThemeColors.Blue3, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                if (dp > 0) {
                                    PillBadge("DP · Sisa ${Fmt.shortMoney(max(0.0, s.total - dp))}", ThemeColors.Amber)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedSale?.let { sale ->
        ReceiptDialog(sale = sale, app = app, onDismiss = { selectedSale = null })
    }
}

@Composable
fun ReceiptDialog(sale: Sale, app: AppState, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val st = app.settings
    var showEdit by remember { mutableStateOf(false) }

    val np = parseSaleNote(sale.note)
    val dp = min(sale.total, np.dp)
    val remain = if (dp > 0) max(0.0, sale.total - dp) else 0.0
    val dpPaid = if (dp > 0) (np.dpPaid ?: dp) else sale.paid

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ThemeColors.Bg1,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Nota ${sale.invoice}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = ThemeColors.Muted) }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        st?.name?.ifBlank { "Kasir Pribadi" } ?: "Kasir Pribadi",
                        color = Color(0xFF0B1220),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    st?.subtitle?.takeIf { it.isNotBlank() }?.let {
                        Text(it, color = Color(0xFF334155), fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                    st?.address?.takeIf { it.isNotBlank() }?.let {
                        Text(it, color = Color(0xFF334155), fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                    st?.phone?.takeIf { it.isNotBlank() }?.let {
                        Text("Telp: $it", color = Color(0xFF334155), fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                    HorizontalDivider(color = Color(0xFFCBD5E1), modifier = Modifier.padding(vertical = 6.dp))
                    ReceiptRow("No. Nota", sale.invoice, boldRight = true)
                    ReceiptRow("Tanggal", Fmt.dateTime(sale.date))
                    ReceiptRow("Pelanggan", sale.customerLabel)
                    HorizontalDivider(color = Color(0xFFCBD5E1), modifier = Modifier.padding(vertical = 6.dp))
                    sale.items.forEach { i ->
                        Text(i.name, color = Color(0xFF111827), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        ReceiptRow("${Fmt.qty(i.qty)} × ${Fmt.money(i.price)}", Fmt.money(i.lineTotal), boldRight = true)
                        Spacer(Modifier.height(3.dp))
                    }
                    HorizontalDivider(color = Color(0xFFCBD5E1), modifier = Modifier.padding(vertical = 6.dp))
                    ReceiptRow("Subtotal", Fmt.money(sale.subtotal), boldRight = true)
                    ReceiptRow("Diskon", Fmt.money(sale.discount), boldRight = true)
                    HorizontalDivider(color = Color(0xFF111827), modifier = Modifier.padding(vertical = 4.dp))
                    ReceiptRow("TOTAL", Fmt.money(sale.total), boldLeft = true, boldRight = true, size = 14)
                    HorizontalDivider(color = Color(0xFF111827), modifier = Modifier.padding(vertical = 4.dp))
                    if (dp > 0) {
                        ReceiptRow("DP", Fmt.money(dp), boldRight = true)
                        ReceiptRow("Sisa Bayar", Fmt.money(remain), boldRight = true)
                        if (dpPaid > dp) {
                            ReceiptRow("Dibayar", Fmt.money(dpPaid))
                            ReceiptRow("Kembalian", Fmt.money(dpPaid - dp))
                        }
                    } else {
                        ReceiptRow("Dibayar", Fmt.money(sale.paid))
                        ReceiptRow("Kembalian", Fmt.money(sale.changeDue))
                    }
                    if (np.cleanNote.isNotBlank()) {
                        HorizontalDivider(color = Color(0xFFCBD5E1), modifier = Modifier.padding(vertical = 4.dp))
                        Text("Catatan: ${np.cleanNote}", color = Color(0xFF111827), fontSize = 12.sp)
                    }
                    HorizontalDivider(color = Color(0xFFCBD5E1), modifier = Modifier.padding(vertical = 6.dp))
                    val pol = ReceiptPrinter.policyText(st)
                    if (pol.isNotBlank()) {
                        Text(pol, color = Color(0xFF111827), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                    Text(ReceiptPrinter.thanksText(st), color = Color(0xFF0B1220), fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    SoftButton("Bagikan", onClick = { ReceiptPrinter.shareSale(context, sale, st) }, icon = Icons.Rounded.Share, modifier = Modifier.weight(1f))
                    SoftButton("Cetak", onClick = { ReceiptPrinter.printSale(context, sale, st) }, tint = ThemeColors.Blue3, icon = Icons.Rounded.Print, modifier = Modifier.weight(1f))
                }
                if (app.me?.isAdmin == true) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        SoftButton("Edit / Lunasi", onClick = { showEdit = true }, icon = Icons.Rounded.Edit, modifier = Modifier.weight(1f))
                        SoftButton("Hapus", onClick = {
                            scope.launch {
                                try {
                                    app.api.sendNoResult("DELETE", "/sales/${sale.id}")
                                    app.show("Transaksi dihapus.")
                                    app.loadSales()
                                    app.loadDashboard()
                                    onDismiss()
                                } catch (e: Exception) {
                                    app.show(e.message ?: "Gagal menghapus.", true)
                                }
                            }
                        }, tint = ThemeColors.Red, icon = Icons.Rounded.Delete, modifier = Modifier.weight(1f))
                    }
                }
            }
        },
        confirmButton = {}
    )

    if (showEdit) {
        EditSaleDpDialog(sale = sale, app = app, onDismiss = { showEdit = false }, onSaved = { showEdit = false; onDismiss() })
    }
}

@Composable
private fun ReceiptRow(left: String, right: String, boldLeft: Boolean = false, boldRight: Boolean = false, size: Int = 12) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(left, color = Color(0xFF111827), fontSize = size.sp, fontWeight = if (boldLeft) FontWeight.Bold else FontWeight.Normal)
        Text(right, color = Color(0xFF111827), fontSize = size.sp, fontWeight = if (boldRight) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
private fun EditSaleDpDialog(sale: Sale, app: AppState, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val np = parseSaleNote(sale.note)
    var discount by remember { mutableStateOf(sale.discount.toLong().toString()) }
    var dp by remember { mutableStateOf(np.dp.toLong().toString()) }
    var paid by remember { mutableStateOf((if (np.dp > 0) (np.dpPaid ?: np.dp) else sale.paid).toLong().toString()) }
    var note by remember { mutableStateOf(np.cleanNote) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ThemeColors.Card,
        title = { Text("Edit / Lunasi ${sale.invoice}", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DarkField(discount, { discount = it }, "0", label = "DISKON (RP)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                DarkField(dp, { dp = it }, "0 = Lunas", label = "DP / UANG MUKA (0 = LUNAS)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                DarkField(paid, { paid = it }, "0", label = "DIBAYAR (RP)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                DarkField(note, { note = it }, "Catatan", label = "CATATAN")
            }
        },
        confirmButton = {
            TextButton(onClick = {
                scope.launch {
                    val disc = (discount.toDoubleOrNull() ?: 0.0).coerceIn(0.0, sale.subtotal)
                    val tot = max(0.0, sale.subtotal - disc)
                    val dpVal = (dp.toDoubleOrNull() ?: 0.0).coerceIn(0.0, tot)
                    val paidVal = paid.toDoubleOrNull() ?: 0.0
                    try {
                        app.api.sendNoResult(
                            "PUT",
                            "/sales/${sale.id}",
                            SaleBody(
                                customerId = sale.customerId,
                                items = sale.items,
                                discount = disc,
                                paid = if (dpVal > 0) maxOf(tot, paidVal) else paidVal,
                                note = buildSaleNote(note, dpVal, paidVal),
                                date = sale.date
                            )
                        )
                        app.show("Perubahan transaksi tersimpan.")
                        app.loadSales()
                        app.loadDashboard()
                        onSaved()
                    } catch (e: Exception) {
                        app.show(e.message ?: "Gagal menyimpan.", true)
                    }
                }
            }) { Text("Simpan", color = ThemeColors.Blue3, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal", color = ThemeColors.Muted) } }
    )
}
