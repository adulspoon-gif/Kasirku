package id.kasirpribadi.kasir.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.kasirpribadi.kasir.core.*
import kotlinx.coroutines.launch
import kotlin.math.max

private enum class MorePage { Menu, Products, Reports, Settings }

@Composable
fun MoreScreen(app: AppState) {
    var subPage by remember { mutableStateOf(MorePage.Menu) }
    var showPassword by remember { mutableStateOf(false) }

    when (subPage) {
        MorePage.Products -> ProductsSubScreen(app = app, onBack = { subPage = MorePage.Menu })
        MorePage.Reports -> ReportsSubScreen(app = app, onBack = { subPage = MorePage.Menu })
        MorePage.Settings -> StoreSettingsSubScreen(app = app, onBack = { subPage = MorePage.Menu })
        MorePage.Menu -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ScreenHeader("Lainnya", "${app.me?.name ?: "Admin"} · ${app.serverURL}")

                GlassCard(modifier = Modifier.fillMaxWidth(), padding = 6.dp) {
                    MoreRow(Icons.Rounded.Inventory2, "Daftar produk", "${app.products.size} produk tersimpan", ThemeColors.Violet) { subPage = MorePage.Products }
                    HorizontalDivider(color = ThemeColors.Line)
                    MoreRow(Icons.Rounded.BarChart, "Laporan penjualan", "Omzet 7, 30, dan 90 hari", ThemeColors.Blue3) { subPage = MorePage.Reports }
                    HorizontalDivider(color = ThemeColors.Line)
                    MoreRow(Icons.Rounded.Store, "Pengaturan toko", "Nama toko, alamat & pesan struk", ThemeColors.Cyan) { subPage = MorePage.Settings }
                    HorizontalDivider(color = ThemeColors.Line)
                    MoreRow(Icons.Rounded.Lock, "Ganti password", "Perbarui kata sandi akun Anda", ThemeColors.Amber) { showPassword = true }
                }

                GlassCard(modifier = Modifier.fillMaxWidth(), padding = 6.dp) {
                    MoreRow(
                        if (app.soundOn) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                        "Suara tombol & kasir",
                        if (app.soundOn) "Menyala" else "Mati",
                        ThemeColors.Green
                    ) { app.toggleSound() }
                    HorizontalDivider(color = ThemeColors.Line)
                    MoreRow(Icons.Rounded.Logout, "Keluar dari akun", "Hapus sesi login di perangkat ini", ThemeColors.Red) { app.logout() }
                }

                Spacer(Modifier.height(92.dp))
            }
        }
    }

    if (showPassword) {
        PasswordDialog(app = app, onDismiss = { showPassword = false })
    }
}

@Composable
private fun MoreRow(icon: ImageVector, title: String, subtitle: String, tint: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, color = ThemeColors.Muted, fontSize = 12.sp)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = ThemeColors.Muted)
    }
}

@Composable
private fun ProductsSubScreen(app: AppState, onBack: () -> Unit) {
    var editing by remember { mutableStateOf<Product?>(null) }
    var showForm by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenHeader("Daftar produk") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SoftButton("Kembali", onClick = onBack)
                SoftButton("Tambah", onClick = { editing = null; showForm = true }, tint = ThemeColors.Blue3, icon = Icons.Rounded.Add)
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 96.dp), modifier = Modifier.weight(1f)) {
            items(app.products, key = { it.id }) { p ->
                GlassCard(modifier = Modifier.fillMaxWidth().clickable { editing = p; showForm = true }, padding = 14.dp, radius = 16.dp) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("SKU: ${p.sku?.ifBlank { "-" } ?: "-"} · Stok: ${Fmt.qty(p.stock ?: 0.0)} ${p.unit ?: "pcs"}", color = ThemeColors.Muted, fontSize = 12.sp)
                        }
                        Text(Fmt.money(p.price), color = ThemeColors.Blue3, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }
    }

    if (showForm) {
        var name by remember { mutableStateOf(editing?.name ?: "") }
        var price by remember { mutableStateOf(editing?.price?.toLong()?.toString() ?: "") }
        var sku by remember { mutableStateOf(editing?.sku ?: "") }
        var stock by remember { mutableStateOf((editing?.stock ?: 0.0).toLong().toString()) }
        var unit by remember { mutableStateOf(editing?.unit ?: "pcs") }

        AlertDialog(
            onDismissRequest = { showForm = false },
            containerColor = ThemeColors.Card,
            title = { Text(if (editing == null) "Tambah produk" else "Edit produk", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DarkField(name, { name = it }, "Nama produk", label = "NAMA PRODUK *")
                    DarkField(price, { price = it }, "15000", label = "HARGA (RP) *", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    DarkField(sku, { sku = it }, "Opsional", label = "KODE / SKU")
                    DarkField(stock, { stock = it }, "0", label = "STOK", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    DarkField(unit, { unit = it }, "pcs", label = "SATUAN")
                    editing?.let { prod ->
                        SoftButton("Hapus produk", onClick = {
                            scope.launch {
                                try {
                                    app.api.sendNoResult("DELETE", "/products/${prod.id}")
                                    app.show("Produk dihapus.")
                                    app.loadProducts()
                                    showForm = false
                                } catch (e: Exception) { app.show(e.message ?: "Gagal menghapus.", true) }
                            }
                        }, tint = ThemeColors.Red, icon = Icons.Rounded.Delete, modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val body = ProductBody(name.trim(), price.toDoubleOrNull() ?: 0.0, sku.trim(), stock.toDoubleOrNull() ?: 0.0, unit.ifBlank { "pcs" })
                    if (body.name.isEmpty()) return@TextButton
                    scope.launch {
                        try {
                            if (editing != null) app.api.sendNoResult("PUT", "/products/${editing!!.id}", body)
                            else app.api.sendNoResult("POST", "/products", body)
                            app.show("Produk tersimpan.")
                            app.loadProducts()
                            showForm = false
                        } catch (e: Exception) { app.show(e.message ?: "Gagal menyimpan.", true) }
                    }
                }) { Text("Simpan", color = ThemeColors.Blue3, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showForm = false }) { Text("Batal", color = ThemeColors.Muted) } }
        )
    }
}

@Composable
private fun ReportsSubScreen(app: AppState, onBack: () -> Unit) {
    var days by remember { mutableStateOf(30) }
    var rep by remember { mutableStateOf<Summary?>(null) }

    LaunchedEffect(days) { rep = app.loadDashboard(days) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeader("Laporan") { SoftButton("Kembali", onClick = onBack) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(7, 30, 90).forEach { d ->
                SoftButton(
                    text = "$d hari",
                    onClick = { days = d },
                    tint = if (days == d) ThemeColors.Blue3 else ThemeColors.Muted,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        val s = rep
        if (s == null) {
            Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = ThemeColors.Blue3) }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KPICard("Omzet periode", s.period.omzet, true, Icons.Rounded.TrendingUp, "$days hari terakhir", ThemeColors.Blue3, Modifier.weight(1f))
                KPICard("Transaksi", s.period.count, false, Icons.Rounded.ReceiptLong, "Jumlah nota", ThemeColors.Cyan, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KPICard("Rata-rata", s.period.avg, true, Icons.Rounded.CreditCard, "Per nota", ThemeColors.Green, Modifier.weight(1f))
                KPICard("Diskon", s.period.discount, true, Icons.Rounded.LocalOffer, "Total potongan", ThemeColors.Violet, Modifier.weight(1f))
            }
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionTitle("Omzet harian", "$days hari terakhir")
                Spacer(Modifier.height(12.dp))
                BarChart(s.daily)
            }
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionTitle("Produk terlaris")
                Spacer(Modifier.height(10.dp))
                val maxV = max(s.top.maxOfOrNull { it.omzet } ?: 1.0, 1.0)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    s.top.forEach { t -> HBarRow(t.name, "${Fmt.money(t.omzet)} · ${Fmt.qty(t.qty)}", t.omzet / maxV) }
                }
            }
        }
        Spacer(Modifier.height(92.dp))
    }
}

@Composable
private fun StoreSettingsSubScreen(app: AppState, onBack: () -> Unit) {
    val st = app.settings
    var name by remember { mutableStateOf(st?.name ?: "") }
    var storeNo by remember { mutableStateOf(st?.storeNo ?: "") }
    var subtitle by remember { mutableStateOf(st?.subtitle ?: "") }
    var address by remember { mutableStateOf(st?.address ?: "") }
    var phone by remember { mutableStateOf(st?.phone ?: "") }
    var policy by remember { mutableStateOf(ReceiptPrinter.policyText(st)) }
    var footer by remember { mutableStateOf(ReceiptPrinter.thanksText(st)) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenHeader("Pengaturan toko") { SoftButton("Kembali", onClick = onBack) }
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DarkField(name, { name = it }, "Nama toko", label = "NAMA TOKO")
                DarkField(storeNo, { storeNo = it }, "TOKO-001", label = "NOMOR TOKO")
                DarkField(subtitle, { subtitle = it }, "Slogan / keterangan", label = "SUBTITLE")
                DarkField(address, { address = it }, "Alamat lengkap", label = "ALAMAT TOKO", singleLine = false)
                DarkField(phone, { phone = it }, "Nomor telepon", label = "TELEPON TOKO")
                DarkField(policy, { policy = it }, "Kebijakan nota", label = "KEBIJAKAN NOTA", singleLine = false)
                DarkField(footer, { footer = it }, "Terimakasih atas kunjungan anda", label = "PESAN PENUTUP", singleLine = false)
                PrimaryButton("Simpan pengaturan", loading = saving, onClick = {
                    saving = true
                    scope.launch {
                        try {
                            val updated: StoreSettings = app.api.send("PUT", "/settings", SettingsBody(name, subtitle, address, phone, storeNo, footer, policy))
                            app.settings = updated
                            app.show("Pengaturan toko tersimpan.")
                        } catch (e: Exception) { app.show(e.message ?: "Gagal menyimpan.", true) }
                        saving = false
                    }
                })
            }
        }
        Spacer(Modifier.height(92.dp))
    }
}

@Composable
private fun PasswordDialog(app: AppState, onDismiss: () -> Unit) {
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ThemeColors.Card,
        title = { Text("Ganti password", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DarkField(current, { current = it }, "Password saat ini", label = "PASSWORD SAAT INI *", visualTransformation = PasswordVisualTransformation())
                DarkField(next, { next = it }, "Min. 6 karakter", label = "PASSWORD BARU *", visualTransformation = PasswordVisualTransformation())
                DarkField(again, { again = it }, "Ulangi password baru", label = "ULANGI PASSWORD *", visualTransformation = PasswordVisualTransformation())
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (next.length < 6 || next != again) {
                    app.show("Password baru minimal 6 karakter dan harus cocok.", true)
                    return@TextButton
                }
                scope.launch {
                    try {
                        app.api.sendNoResult("POST", "/password", PasswordBody(current, next))
                        app.show("Password berhasil diganti.")
                        onDismiss()
                    } catch (e: Exception) { app.show(e.message ?: "Gagal mengganti password.", true) }
                }
            }) { Text("Simpan", color = ThemeColors.Blue3, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal", color = ThemeColors.Muted) } }
    )
}

@Composable
fun CustomerPortalScreen(app: AppState) {
    var selectedSale by remember { mutableStateOf<Sale?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { app.loadMySales() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeader("Halo, ${app.me?.name ?: ""}", "Riwayat transaksi Anda") {
            CircleIconButton(Icons.Rounded.Logout, onClick = { app.logout() })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KPICard("Transaksi", app.mySales.size.toDouble(), false, Icons.Rounded.ReceiptLong, "Atas nama Anda", ThemeColors.Blue3, Modifier.weight(1f))
            KPICard("Total belanja", app.mySales.sumOf { it.total }, true, Icons.Rounded.CreditCard, "Akumulasi", ThemeColors.Cyan, Modifier.weight(1f))
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            items(app.mySales, key = { it.id }) { s ->
                GlassCard(modifier = Modifier.fillMaxWidth().clickable { scope.launch { selectedSale = app.getSale(s.id) ?: s } }, padding = 14.dp, radius = 16.dp) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(s.invoice, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(Fmt.dateTime(s.date), color = ThemeColors.Muted, fontSize = 12.sp)
                        }
                        Text(Fmt.money(s.total), color = ThemeColors.Blue3, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
        }
    }

    selectedSale?.let { sale ->
        ReceiptDialog(sale = sale, app = app, onDismiss = { selectedSale = null })
    }
}
