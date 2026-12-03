package id.kasirpribadi.kasir.core

import com.google.gson.annotations.SerializedName
import kotlin.math.max
import kotlin.math.roundToLong

data class ServerError(val error: String? = null)

data class Me(
    val v: Int? = null,
    val username: String = "",
    val role: String = "",
    val name: String = "",
    @SerializedName("customer_id") val customerId: Int? = null,
    @SerializedName("must_change") val mustChange: Boolean? = null
) {
    val isAdmin: Boolean get() = role == "admin"
}

data class LoginResponse(
    val v: Int? = null,
    val token: String = "",
    val username: String = "",
    val role: String = "",
    val name: String = "",
    @SerializedName("customer_id") val customerId: Int? = null,
    @SerializedName("must_change") val mustChange: Boolean? = null
)

data class CountOmzet(val count: Double = 0.0, val omzet: Double = 0.0)

data class RecentSale(
    val id: Int = 0,
    val invoice: String = "",
    @SerializedName("customer_name") val customerName: String? = null,
    val date: String = "",
    val total: Double = 0.0
) {
    val customerLabel: String get() = customerName?.takeIf { it.isNotBlank() } ?: "Pelanggan umum"
}

data class PeriodInfo(
    val days: Int = 7,
    val count: Double = 0.0,
    val omzet: Double = 0.0,
    val discount: Double = 0.0,
    val avg: Double = 0.0
)

data class DayPoint(val day: String = "", val count: Double = 0.0, val omzet: Double = 0.0)

data class TopProduct(val name: String = "", val qty: Double = 0.0, val omzet: Double = 0.0)

data class TopCustomer(val name: String = "", val count: Double = 0.0, val omzet: Double = 0.0)

data class Summary(
    val today: CountOmzet = CountOmzet(),
    val all: CountOmzet = CountOmzet(),
    val customers: Int = 0,
    val products: Int = 0,
    val recent: List<RecentSale> = emptyList(),
    val period: PeriodInfo = PeriodInfo(),
    val daily: List<DayPoint> = emptyList(),
    val top: List<TopProduct> = emptyList(),
    @SerializedName("topCustomers") val topCustomers: List<TopCustomer> = emptyList()
)

data class Customer(
    val id: Int = 0,
    val name: String = "",
    val phone: String? = null,
    val address: String? = null,
    val notes: String? = null,
    val transactions: Double? = null,
    @SerializedName("total_spent") val totalSpent: Double? = null,
    @SerializedName("account_id") val accountId: Int? = null,
    @SerializedName("account_username") val accountUsername: String? = null,
    @SerializedName("account_active") val accountActive: Int? = null
)

data class Product(
    val id: Int = 0,
    val name: String = "",
    val price: Double = 0.0,
    val sku: String? = null,
    val stock: Double? = null,
    val unit: String? = null
)

data class SaleItem(
    val productId: Int? = null,
    val name: String = "",
    val price: Double = 0.0,
    val qty: Double = 1.0,
    val unit: String? = "pcs"
) {
    val lineTotal: Double get() = price * qty
}

data class Sale(
    val id: Int = 0,
    val invoice: String = "",
    @SerializedName("customer_id") val customerId: Int? = null,
    @SerializedName("customer_name") val customerName: String? = null,
    val date: String = "",
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val total: Double = 0.0,
    val paid: Double = 0.0,
    @SerializedName("change_due") val changeDue: Double = 0.0,
    val note: String? = null,
    val items: List<SaleItem> = emptyList()
) {
    val customerLabel: String get() = customerName?.takeIf { it.isNotBlank() } ?: "Pelanggan umum"
}

data class StoreSettings(
    val name: String = "Kasir Pribadi",
    val subtitle: String? = null,
    val address: String? = null,
    val phone: String? = null,
    @SerializedName("store_no") val storeNo: String? = null,
    val footer: String? = null,
    val policy: String? = null
)

data class CreatedSale(val id: Int = 0, val invoice: String = "")

data class LoginBody(val username: String, val password: String)
data class PasswordBody(val current: String, val next: String)
data class SaleBody(
    val customerId: Int?,
    val items: List<SaleItem>,
    val discount: Double,
    val paid: Double,
    val note: String,
    val date: String? = null
)
data class CustomerBody(val name: String, val phone: String, val address: String, val notes: String)
data class ProductBody(val name: String, val price: Double, val sku: String, val stock: Double, val unit: String)
data class SettingsBody(
    val name: String,
    val subtitle: String,
    val address: String,
    val phone: String,
    @SerializedName("store_no") val storeNo: String,
    val footer: String,
    val policy: String
)

data class CartLine(
    val productId: Int?,
    val name: String,
    val price: Double,
    val qty: Double,
    val unit: String
) {
    val total: Double get() = price * qty
}

data class ParsedNote(val dp: Double, val dpPaid: Double?, val cleanNote: String)

private val DP_REGEX = Regex("""(?:^|\s)\[DP:(\d+)(?:\|(\d+))?\]\s*$""")

fun parseSaleNote(raw: String?): ParsedNote {
    val s = raw ?: ""
    val m = DP_REGEX.find(s) ?: return ParsedNote(0.0, null, s.trim())
    val dp = m.groupValues[1].toDoubleOrNull() ?: 0.0
    val dpPaid = m.groupValues[2].takeIf { it.isNotEmpty() }?.toDoubleOrNull() ?: dp
    val clean = s.substring(0, m.range.first).trim()
    return ParsedNote(dp, dpPaid, clean)
}

fun buildSaleNote(cleanNote: String, dp: Double, dpPaid: Double): String {
    val base = cleanNote.replace(DP_REGEX, "").trim()
    val d = max(0L, dp.roundToLong())
    if (d <= 0L) return base
    val p = max(d, dpPaid.roundToLong())
    val tag = if (p > d) "[DP:$d|$p]" else "[DP:$d]"
    return if (base.isNotEmpty()) "$base $tag" else tag
}
