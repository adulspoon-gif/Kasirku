package id.kasirpribadi.kasir.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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

@Composable
fun CustomersScreen(app: AppState) {
    var query by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<Customer?>(null) }
    var showForm by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { app.loadCustomers() }

    val filtered = remember(query, app.customers) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) app.customers
        else app.customers.filter { "${it.name} ${it.phone ?: ""} ${it.address ?: ""}".lowercase().contains(q) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenHeader("Pelanggan", "${app.customers.size} pelanggan terdaftar") {
            SoftButton("Baru", onClick = { editing = null; showForm = true }, icon = Icons.Rounded.Add, tint = ThemeColors.Blue3)
        }

        DarkField(
            value = query,
            onValueChange = { query = it },
            placeholder = "Cari nama, telepon, alamat...",
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ThemeColors.Muted) }
        )

        if (filtered.isEmpty()) {
            EmptyState(Icons.Rounded.People, "Belum ada data pelanggan.")
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 96.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filtered, key = { it.id }) { c ->
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { editing = c; showForm = true },
                        padding = 14.dp,
                        radius = 16.dp
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(c.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                if (!c.phone.isNullOrBlank()) Text(c.phone, color = ThemeColors.Muted, fontSize = 12.sp)
                                if (!c.address.isNullOrBlank()) Text(c.address, color = ThemeColors.Muted.copy(alpha = 0.8f), fontSize = 11.sp)
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(Fmt.money(c.totalSpent ?: 0.0), color = ThemeColors.Blue3, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                PillBadge("${(c.transactions ?: 0.0).toInt()} transaksi", ThemeColors.Muted)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        CustomerFormDialog(
            customer = editing,
            onDismiss = { showForm = false },
            onSave = { body ->
                scope.launch {
                    try {
                        if (editing != null) app.api.sendNoResult("PUT", "/customers/${editing!!.id}", body)
                        else app.api.sendNoResult("POST", "/customers", body)
                        app.show("Data pelanggan tersimpan.")
                        app.loadCustomers()
                        showForm = false
                    } catch (e: Exception) {
                        app.show(e.message ?: "Gagal menyimpan.", true)
                    }
                }
            },
            onDelete = editing?.let { c ->
                {
                    scope.launch {
                        try {
                            app.api.sendNoResult("DELETE", "/customers/${c.id}")
                            app.show("Pelanggan dihapus.")
                            app.loadCustomers()
                            showForm = false
                        } catch (e: Exception) {
                            app.show(e.message ?: "Gagal menghapus.", true)
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun CustomerFormDialog(
    customer: Customer?,
    onDismiss: () -> Unit,
    onSave: (CustomerBody) -> Unit,
    onDelete: (() -> Unit)?
) {
    var name by remember { mutableStateOf(customer?.name ?: "") }
    var phone by remember { mutableStateOf(customer?.phone ?: "") }
    var address by remember { mutableStateOf(customer?.address ?: "") }
    var notes by remember { mutableStateOf(customer?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ThemeColors.Card,
        title = { Text(if (customer == null) "Pelanggan baru" else "Edit pelanggan", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DarkField(name, { name = it }, "Nama pelanggan", label = "NAMA PELANGGAN *")
                DarkField(phone, { phone = it }, "08xxxxxxxxxx", label = "NO. TELEPON")
                DarkField(address, { address = it }, "Alamat", label = "ALAMAT")
                DarkField(notes, { notes = it }, "Opsional", label = "CATATAN")
                if (onDelete != null) {
                    SoftButton("Hapus pelanggan", onClick = onDelete, tint = ThemeColors.Red, icon = Icons.Rounded.Delete, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.trim().isNotEmpty()) onSave(CustomerBody(name.trim(), phone.trim(), address.trim(), notes.trim()))
            }) { Text("Simpan", color = ThemeColors.Blue3, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal", color = ThemeColors.Muted) } }
    )
}
