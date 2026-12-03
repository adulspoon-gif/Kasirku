package id.kasirpribadi.kasir.core

import android.app.Application
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AppTab(val title: String) {
    Dashboard("Dashboard"),
    Kasir("Kasir"),
    Riwayat("Riwayat"),
    Pelanggan("Pelanggan"),
    Lainnya("Lainnya")
}

data class ToastMsg(val message: String, val isError: Boolean = false)

class AppState(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("kasir_native_prefs", Context.MODE_PRIVATE)
    val api = ApiClient()

    var booting by mutableStateOf(true)
    var me by mutableStateOf<Me?>(null)
    var serverURL by mutableStateOf(prefs.getString("serverURL", "https://neo.tail5bf676.ts.net") ?: "https://neo.tail5bf676.ts.net")
    var tab by mutableStateOf(AppTab.Dashboard)
    var toast by mutableStateOf<ToastMsg?>(null)
    var online by mutableStateOf(true)
    var soundOn by mutableStateOf(prefs.getBoolean("soundOn", true))

    var summary by mutableStateOf<Summary?>(null)
    var customers by mutableStateOf<List<Customer>>(emptyList())
    var products by mutableStateOf<List<Product>>(emptyList())
    var sales by mutableStateOf<List<Sale>>(emptyList())
    var mySales by mutableStateOf<List<Sale>>(emptyList())
    var settings by mutableStateOf<StoreSettings?>(null)

    var cart by mutableStateOf<List<CartLine>>(emptyList())
    var cartCustomerId by mutableStateOf<Int?>(null)

    private var toastJob: Job? = null
    private var heartbeatJob: Job? = null

    val cartCount: Int get() = cart.size
    val cartTotal: Double get() = cart.sumOf { it.total }

    init {
        api.onUnauthorized = {
            viewModelScope.launch {
                clearSession()
                show("Sesi berakhir, silakan login kembali.", error = true)
            }
        }
        bootstrap()
    }

    fun playTone(isSuccess: Boolean = true) {
        if (!soundOn) return
        try {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 45)
            tg.startTone(if (isSuccess) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_NACK, 90)
        } catch (_: Exception) {}
    }

    fun toggleSound() {
        soundOn = !soundOn
        prefs.edit().putBoolean("soundOn", soundOn).apply()
        if (soundOn) playTone(true)
    }

    fun show(msg: String, error: Boolean = false) {
        toast = ToastMsg(msg, error)
        playTone(!error)
        toastJob?.cancel()
        toastJob = viewModelScope.launch {
            delay(if (error) 4000L else 2600L)
            toast = null
        }
    }

    fun applyServer(raw: String) {
        var s = raw.trim()
        if (s.isEmpty()) return
        if (!s.startsWith("http://", ignoreCase = true) && !s.startsWith("https://", ignoreCase = true)) {
            s = "https://$s"
        }
        s = s.trimEnd('/')
        serverURL = s
        prefs.edit().putString("serverURL", s).apply()
        api.baseUrl = s
    }

    private fun bootstrap() {
        viewModelScope.launch {
            applyServer(serverURL)
            val savedToken = prefs.getString("token", null)
            if (!savedToken.isNullOrBlank()) {
                api.token = savedToken
                try {
                    val m: Me = api.get("/me")
                    if ((m.v ?: 0) < 3) throw ApiException("Server masih versi lama.")
                    me = m
                    online = true
                    startHeartbeat()
                    refreshAll()
                } catch (_: Exception) {
                    api.token = null
                    prefs.edit().remove("token").apply()
                }
            }
            booting = false
        }
    }

    suspend fun login(username: String, password: String, server: String) {
        applyServer(server)
        val r: LoginResponse = api.send("POST", "/login", LoginBody(username, password))
        if ((r.v ?: 0) < 3) {
            throw ApiException("Server masih versi lama. Perbarui server terlebih dahulu.")
        }
        api.token = r.token
        prefs.edit().putString("token", r.token).apply()
        me = Me(r.v, r.username, r.role, r.name, r.customerId, r.mustChange)
        tab = AppTab.Dashboard
        online = true
        playTone(true)
        startHeartbeat()
        refreshAll()
    }

    fun logout() {
        viewModelScope.launch {
            try { api.sendNoResult("POST", "/logout") } catch (_: Exception) {}
            clearSession()
        }
    }

    private fun clearSession() {
        heartbeatJob?.cancel()
        api.token = null
        prefs.edit().remove("token").apply()
        me = null
        summary = null
        customers = emptyList()
        products = emptyList()
        sales = emptyList()
        mySales = emptyList()
        cart = emptyList()
        cartCustomerId = null
    }

    private fun startHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = viewModelScope.launch {
            while (isActive && me != null) {
                delay(30_000L)
                try {
                    api.get<Me>("/me")
                    online = true
                } catch (e: ApiException) {
                    if (!e.unauthorized) online = false
                } catch (_: Exception) {
                    online = false
                }
            }
        }
    }

    suspend fun refreshAll() {
        val current = me ?: return
        try { settings = api.get("/settings") } catch (_: Exception) {}
        if (current.isAdmin) {
            loadDashboard()
            loadProducts()
            loadCustomers()
            loadSales()
        } else {
            loadMySales()
        }
    }

    suspend fun loadDashboard(days: Int = 7): Summary? {
        return try {
            val s: Summary = api.get("/summary?days=$days")
            if (days == 7) summary = s
            online = true
            s
        } catch (_: Exception) {
            online = false
            null
        }
    }

    suspend fun loadProducts() {
        try { products = api.get("/products") } catch (e: Exception) { show(e.message ?: "Gagal memuat produk.", true) }
    }

    suspend fun loadCustomers() {
        try { customers = api.get("/customers") } catch (e: Exception) { show(e.message ?: "Gagal memuat pelanggan.", true) }
    }

    suspend fun loadSales() {
        try { sales = api.get("/sales") } catch (e: Exception) { show(e.message ?: "Gagal memuat transaksi.", true) }
    }

    suspend fun loadMySales() {
        try { mySales = api.get("/my/sales") } catch (e: Exception) { show(e.message ?: "Gagal memuat transaksi.", true) }
    }

    suspend fun getSale(id: Int): Sale? {
        if (settings == null) {
            try { settings = api.get("/settings") } catch (_: Exception) {}
        }
        return try {
            val path = if (me?.isAdmin == true) "/sales/$id" else "/my/sales/$id"
            api.get(path)
        } catch (e: Exception) {
            show(e.message ?: "Gagal membuka nota.", true)
            null
        }
    }

    fun addToCart(p: Product) {
        val idx = cart.indexOfFirst { it.productId == p.id }
        cart = if (idx >= 0) {
            cart.toMutableList().also { it[idx] = it[idx].copy(qty = it[idx].qty + 1) }
        } else {
            cart + CartLine(p.id, p.name, p.price, 1.0, p.unit ?: "pcs")
        }
        playTone(true)
    }

    fun addManualToCart(name: String, price: Double, unit: String, saveToList: Boolean) {
        viewModelScope.launch {
            var pid: Int? = null
            if (saveToList) {
                try {
                    val created: Product = api.send("POST", "/products", ProductBody(name, price, "", 0.0, unit))
                    pid = created.id
                    loadProducts()
                } catch (_: Exception) {}
            }
            cart = cart + CartLine(pid, name, price, 1.0, unit)
            show("Produk ditambahkan ke keranjang.")
        }
    }

    fun updateCartQty(index: Int, delta: Double) {
        val list = cart.toMutableList()
        if (index !in list.indices) return
        val next = list[index].qty + delta
        if (next <= 0) list.removeAt(index) else list[index] = list[index].copy(qty = next)
        cart = list
    }

    fun clearCart() {
        cart = emptyList()
        cartCustomerId = null
    }

    suspend fun checkout(discount: Double, dp: Double, paidInput: Double, note: String): Sale? {
        if (cart.isEmpty()) {
            show("Keranjang masih kosong.", true)
            return null
        }
        val sub = cartTotal
        val disc = discount.coerceIn(0.0, sub)
        val tot = (sub - disc).coerceAtLeast(0.0)
        val cleanDp = dp.coerceIn(0.0, tot)
        val dueNow = if (cleanDp > 0) cleanDp else tot
        if (paidInput < dueNow) {
            show(if (cleanDp > 0) "Uang diterima kurang dari nominal DP." else "Uang diterima kurang dari total.", true)
            return null
        }
        val items = cart.map { SaleItem(it.productId, it.name, it.price, it.qty, it.unit) }
        val body = SaleBody(
            customerId = cartCustomerId,
            items = items,
            discount = disc,
            paid = if (cleanDp > 0) maxOf(tot, paidInput) else paidInput,
            note = buildSaleNote(note, cleanDp, paidInput)
        )
        return try {
            val created: CreatedSale = api.send("POST", "/sales", body)
            clearCart()
            show("Transaksi tersimpan: ${created.invoice}")
            loadSales()
            loadDashboard()
            getSale(created.id)
        } catch (e: Exception) {
            show(e.message ?: "Gagal menyimpan transaksi.", true)
            null
        }
    }
}
