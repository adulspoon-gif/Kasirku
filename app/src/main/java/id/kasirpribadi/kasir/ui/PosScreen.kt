package id.kasirpribadi.kasir.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.kasirpribadi.kasir.core.*
import kotlinx.coroutines.launch
import kotlin.math.max

@Composable
fun PosScreen(app: AppState) {
    var query by remember { mutableStateOf("") }
    var showCart by remember { mutableStateOf(false) }
    var showManual by remember { mutableStateOf(false) }
    var receiptSale by remember { mutableStateOf<Sale?>(null) }

    val filtered = remember(query, app.products) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) app.products
        else app.products.filter { it.name.lowercase().contains(q) || (it.sku ?: "").lowercase().contains(q) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ScreenHeader("Kasir", "Ketuk produk untuk menambah ke keranjang") {
                SoftButton("Manual", onClick = { showManual = true }, icon = Icons.Rounded.Add)
            }

            DarkField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Cari produk...",
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ThemeColors.Muted) },
                trailingIcon = if (query.isNotEmpty()) {
                    { IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, contentDescription = null, tint = ThemeColors.Muted) } }
                } else null
            )

            if (filtered.isEmpty()) {
                EmptyState(
                    Icons.Rounded.Inventory2,
                    if (app.products.isEmpty()) "Belum ada produk. Tambahkan di Lainnya > Produk, atau pakai tombol Manual."
                    else "Produk tidak ditemukan."
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = if (app.cartCount > 0) 168.dp else 96.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filtered, key = { it.id }) { p ->
                        val shape = RoundedCornerShape(16.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(ThemeColors.Card.copy(alpha = 0.88f))
                                .border(1.dp, ThemeColors.Line, shape)
                                .clickable { app.addToCart(p) }
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(p.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(p.sku?.takeIf { it.isNotBlank() } ?: (p.unit ?: "pcs"), color = ThemeColors.Muted, fontSize = 11.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(Fmt.money(p.price), color = ThemeColors.Blue3, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }
        }

        if (app.cartCount > 0) {
            val shape = RoundedCornerShape(18.dp)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 18.dp, end = 18.dp, bottom = 78.dp)
                    .fillMaxWidth()
                    .shadow(14.dp, shape, spotColor = ThemeColors.Blue2.copy(alpha = 0.7f))
                    .clip(shape)
                    .background(ThemeColors.PrimaryBrush)
                    .clickable { showCart = true }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.ShoppingCart, contentDescription = null, tint = Color.White)
                    Column {
                        Text("${app.cartCount} item di keranjang", color = Color.White.copy(alpha = 0.88f), fontSize = 12.sp)
                        Text(Fmt.money(app.cartTotal), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Bayar", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color.White)
                }
            }
        }
    }

    if (showManual) {
        ManualProductDialog(
            initialName = query,
            onDismiss = { showManual = false },
            onAdd = { name, price, unit, save ->
                app.addManualToCart(name, price, unit, save)
                showManual = false
            }
        )
    }

    if (showCart) {
        CartCheckoutDialog(
            app = app,
            onDismiss = { showCart = false },
            onDone = { sale ->
                showCart = false
                receiptSale = sale
            }
        )
    }

    receiptSale?.let { sale ->
        ReceiptDialog(sale = sale, app = app, onDismiss = { receiptSale = null })
    }
}

@Composable
private fun ManualProductDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onAdd: (String, Double, String, Boolean) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var price by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("pcs") }
    var save by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ThemeColors.Card,
        title = { Text("Tambah produk manual", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DarkField(name, { name = it }, "Nama produk", label = "NAMA PRODUK *")
                DarkField(price, { price = it }, "15000", label = "HARGA (RP) *", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                DarkField(unit, { unit = it }, "pcs", label = "SATUAN")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = save, onCheckedChange = { save = it })
                    Text("Simpan ke daftar produk", color = ThemeColors.Text, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val n = name.trim()
                val p = price.toDoubleOrNull() ?: 0.0
                if (n.isNotEmpty()) onAdd(n, p, unit.ifBlank { "pcs" }, save)
            }) { Text("Tambahkan", color = ThemeColors.Blue3, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal", color = ThemeColors.Muted) }
        }
    )
}

@Composable
private fun CartCheckoutDialog(
    app: AppState,
    onDismiss: () -> Unit,
    onDone: (Sale) -> Unit
) {
    var discountStr by remember { mutableStateOf("0") }
    var dpStr by remember { mutableStateOf("0") }
    var paidStr by remember { mutableStateOf(app.cartTotal.toLong().toString()) }
    var note by remember { mutableStateOf("") }
    var showCustMenu by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val sub = app.cartTotal
    val disc = (discountStr.toDoubleOrNull() ?: 0.0).coerceIn(0.0, sub)
    val tot = max(0.0, sub - disc)
    val dp = (dpStr.toDoubleOrNull() ?: 0.0).coerceIn(0.0, tot)
    val remain = if (dp > 0) max(0.0, tot - dp) else 0.0
    val dueNow = if (dp > 0) dp else tot
    val paid = paidStr.toDoubleOrNull() ?: 0.0
    val change = max(0.0, paid - dueNow)

    val selectedCustName = app.customers.find { it.id == app.cartCustomerId }?.name ?: "Pelanggan umum / tanpa grup"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ThemeColors.Bg1,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Detail transaksi", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(
                    "Kosongkan",
                    color = ThemeColors.Red,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { app.clearCart(); onDismiss() }
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box {
                    SoftButton(
                        text = selectedCustName,
                        onClick = { showCustMenu = true },
                        icon = Icons.Rounded.Person,
                        modifier = Modifier.fillMaxWidth()
                    )
                    DropdownMenu(expanded = showCustMenu, onDismissRequest = { showCustMenu = false }) {
                        DropdownMenuItem(text = { Text("Pelanggan umum / tanpa grup") }, onClick = { app.cartCustomerId = null; showCustMenu = false })
                        app.customers.forEach { c ->
                            DropdownMenuItem(text = { Text(c.name) }, onClick = { app.cartCustomerId = c.id; showCustMenu = false })
                        }
                    }
                }

                app.cart.forEachIndexed { idx, line ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(line.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("${Fmt.money(line.price)} × ${Fmt.qty(line.qty)}", color = ThemeColors.Muted, fontSize = 12.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CircleIconButton(Icons.Rounded.Remove, onClick = { app.updateCartQty(idx, -1.0) })
                            Text(Fmt.qty(line.qty), color = Color.White, fontWeight = FontWeight.Bold)
                            CircleIconButton(Icons.Rounded.Add, onClick = { app.updateCartQty(idx, 1.0) })
                        }
                    }
                    HorizontalDivider(color = ThemeColors.Line)
                }

                DarkField(
                    value = discountStr,
                    onValueChange = { discountStr = it },
                    placeholder = "0",
                    label = "DISKON (RP)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Subtotal", color = ThemeColors.Muted, fontSize = 13.sp)
                    Text(Fmt.money(sub), color = ThemeColors.Text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(Fmt.money(tot), color = ThemeColors.Blue3, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }

                DarkField(
                    value = dpStr,
                    onValueChange = { v ->
                        dpStr = v
                        val d = (v.toDoubleOrNull() ?: 0.0).coerceIn(0.0, tot)
                        paidStr = (if (d > 0) d else tot).toLong().toString()
                    },
                    placeholder = "0 (kosongkan jika lunas)",
                    label = "DP / UANG MUKA (RP)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                if (dp > 0) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Sisa bayar", color = ThemeColors.Amber, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text(Fmt.money(remain), color = ThemeColors.Amber, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }

                DarkField(
                    value = paidStr,
                    onValueChange = { paidStr = it },
                    placeholder = "0",
                    label = "UANG DITERIMA (RP)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    SoftButton("Uang pas", onClick = { paidStr = dueNow.toLong().toString() }, modifier = Modifier.weight(1f))
                    SoftButton("50 rb", onClick = { paidStr = "50000" }, modifier = Modifier.weight(1f))
                    SoftButton("100 rb", onClick = { paidStr = "100000" }, modifier = Modifier.weight(1f))
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Kembalian", color = ThemeColors.Muted, fontSize = 13.sp)
                    Text(Fmt.money(change), color = ThemeColors.Green, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                DarkField(value = note, onValueChange = { note = it }, placeholder = "Opsional", label = "CATATAN TRANSAKSI")
            }
        },
        confirmButton = {
            PrimaryButton(
                text = if (saving) "Menyimpan..." else "Simpan transaksi",
                loading = saving,
                onClick = {
                    saving = true
                    scope.launch {
                        val sale = app.checkout(disc, dp, paid, note)
                        saving = false
                        if (sale != null) onDone(sale)
                    }
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup", color = ThemeColors.Muted) }
        }
    )
}
