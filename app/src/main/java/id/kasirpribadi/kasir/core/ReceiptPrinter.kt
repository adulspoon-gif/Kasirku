package id.kasirpribadi.kasir.core

import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import kotlin.math.max
import kotlin.math.min

object ReceiptPrinter {
    private const val DEFAULT_POLICY = "Barang yang sudah dibeli tidak bisa ditukar / dikembalikan"
    private const val DEFAULT_THANKS = "Terimakasih atas kunjungan anda"

    private var activeWebView: WebView? = null

    fun policyText(st: StoreSettings?): String {
        if (st == null) return DEFAULT_POLICY
        return st.policy ?: DEFAULT_POLICY
    }

    fun thanksText(st: StoreSettings?): String {
        val f = st?.footer.orEmpty()
        return f.ifBlank { DEFAULT_THANKS }
    }

    private fun escHtml(s: String?): String = (s ?: "")
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    fun buildShareText(sale: Sale, st: StoreSettings?): String {
        val line = "--------------------------------"
        val np = parseSaleNote(sale.note)
        val dp = min(sale.total, np.dp)
        val remain = if (dp > 0) max(0.0, sale.total - dp) else 0.0
        val dpPaid = if (dp > 0) (np.dpPaid ?: dp) else sale.paid

        val lines = mutableListOf<String>()
        lines.add(st?.name?.ifBlank { "Kasir Pribadi" } ?: "Kasir Pribadi")
        st?.subtitle?.takeIf { it.isNotBlank() }?.let { lines.add(it) }
        st?.address?.takeIf { it.isNotBlank() }?.let { lines.add(it) }
        st?.phone?.takeIf { it.isNotBlank() }?.let { lines.add("Telp: $it") }
        lines.add(line)
        lines.add("No. Nota: ${sale.invoice}")
        lines.add("Tanggal: ${Fmt.dateTime(sale.date)}")
        lines.add("Pelanggan: ${sale.customerLabel}")
        lines.add(line)
        for (i in sale.items) {
            lines.add(i.name)
            lines.add("${Fmt.qty(i.qty)} x ${Fmt.money(i.price)} = ${Fmt.money(i.lineTotal)}")
        }
        lines.add(line)
        lines.add("Subtotal: ${Fmt.money(sale.subtotal)}")
        if (sale.discount > 0) lines.add("Diskon: ${Fmt.money(sale.discount)}")
        lines.add("TOTAL: ${Fmt.money(sale.total)}")
        if (dp > 0) {
            lines.add("DP: ${Fmt.money(dp)}")
            lines.add("Sisa Bayar: ${Fmt.money(remain)}")
            if (dpPaid > dp) {
                lines.add("Dibayar: ${Fmt.money(dpPaid)}")
                lines.add("Kembalian: ${Fmt.money(dpPaid - dp)}")
            }
        } else {
            lines.add("Dibayar: ${Fmt.money(sale.paid)}")
            lines.add("Kembalian: ${Fmt.money(sale.changeDue)}")
        }
        if (np.cleanNote.isNotBlank()) lines.add("Catatan: ${np.cleanNote}")
        lines.add(line)
        val pol = policyText(st)
        if (pol.isNotBlank()) lines.add(pol)
        lines.add(thanksText(st))
        return lines.joinToString("\n")
    }

    fun shareSale(context: Context, sale: Sale, st: StoreSettings?) {
        val text = buildShareText(sale, st)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Nota ${sale.invoice}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan Nota ${sale.invoice}"))
    }

    fun printSale(context: Context, sale: Sale, st: StoreSettings?) {
        val np = parseSaleNote(sale.note)
        val dp = min(sale.total, np.dp)
        val remain = if (dp > 0) max(0.0, sale.total - dp) else 0.0
        val dpPaid = if (dp > 0) (np.dpPaid ?: dp) else sale.paid

        val itemsHtml = sale.items.joinToString("") { i ->
            """<div style="margin:6px 0"><div>${escHtml(i.name)}</div><div class="rrow"><span>${Fmt.qty(i.qty)} × ${Fmt.money(i.price)}</span><strong>${Fmt.money(i.lineTotal)}</strong></div></div>"""
        }
        val payHtml = if (dp > 0) {
            val extra = if (dpPaid > dp) {
                """<div class="rrow"><span>Dibayar</span><span>${Fmt.money(dpPaid)}</span></div><div class="rrow"><span>Kembalian</span><span>${Fmt.money(dpPaid - dp)}</span></div>"""
            } else ""
            """<div class="rrow"><span>DP</span><strong>${Fmt.money(dp)}</strong></div><div class="rrow"><span>Sisa Bayar</span><strong>${Fmt.money(remain)}</strong></div>$extra"""
        } else {
            """<div class="rrow"><span>Dibayar</span><span>${Fmt.money(sale.paid)}</span></div><div class="rrow"><span>Kembalian</span><span>${Fmt.money(sale.changeDue)}</span></div>"""
        }

        val pol = policyText(st)
        val html = """
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<style>
  @page { size: 80mm auto; margin: 0; }
  html, body { width: 72mm; margin: 0; padding: 0; background: #fff; color: #000; font: 11.5px/1.4 Arial, Helvetica, sans-serif; }
  .receipt { width: 66mm; margin: 0 auto; padding: 3mm 2.5mm 5mm 2.5mm; box-sizing: border-box; overflow-wrap: anywhere; }
  h2 { font-size: 15px; line-height: 1.25; font-weight: 800; text-align: center; margin: 0 0 4px; }
  p { font-size: 10.5px; line-height: 1.35; margin: 3px 0 6px; text-align: center; }
  hr { border: 0; border-top: 1px dashed #333; margin: 7px 0; }
  .rrow { display: flex; justify-content: space-between; align-items: flex-start; gap: 6px; }
  .rrow > *:last-child { text-align: right; }
  .rfinal { font-size: 14px; font-weight: 900; border-top: 1px solid #000; border-bottom: 1px solid #000; padding: 5px 0; margin: 4px 0; }
  .bold { font-weight: 700; }
</style>
</head>
<body>
  <div class="receipt">
    <h2>${escHtml(st?.name?.ifBlank { "Kasir Pribadi" } ?: "Kasir Pribadi")}</h2>
    ${st?.subtitle?.takeIf { it.isNotBlank() }?.let { "<p>${escHtml(it)}</p>" } ?: ""}
    ${st?.storeNo?.takeIf { it.isNotBlank() }?.let { "<p>No. Toko: ${escHtml(it)}</p>" } ?: ""}
    ${st?.address?.takeIf { it.isNotBlank() }?.let { "<p>${escHtml(it)}</p>" } ?: ""}
    ${st?.phone?.takeIf { it.isNotBlank() }?.let { "<p>Telp: ${escHtml(it)}</p>" } ?: ""}
    <hr>
    <div class="rrow"><span>No. Nota</span><strong>${escHtml(sale.invoice)}</strong></div>
    <div class="rrow"><span>Tanggal</span><span>${escHtml(Fmt.dateTime(sale.date))}</span></div>
    <div class="rrow"><span>Pelanggan</span><span>${escHtml(sale.customerLabel)}</span></div>
    <hr>
    $itemsHtml
    <hr>
    <div class="rrow"><span>Subtotal</span><strong>${Fmt.money(sale.subtotal)}</strong></div>
    <div class="rrow"><span>Diskon</span><strong>${Fmt.money(sale.discount)}</strong></div>
    <div class="rrow rfinal"><span>TOTAL</span><strong>${Fmt.money(sale.total)}</strong></div>
    $payHtml
    ${if (np.cleanNote.isNotBlank()) "<hr><div>Catatan: ${escHtml(np.cleanNote)}</div>" else ""}
    <hr>
    ${if (pol.isNotBlank()) "<p class=\"bold\">${escHtml(pol)}</p>" else ""}
    <p class="bold">${escHtml(thanksText(st))}</p>
  </div>
</body>
</html>
        """.trimIndent()

        val webView = WebView(context)
        activeWebView = webView
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?) = false
            override fun onPageFinished(view: WebView, url: String?) {
                val pm = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                if (pm == null) {
                    Toast.makeText(context, "Layanan cetak tidak tersedia.", Toast.LENGTH_SHORT).show()
                    activeWebView = null
                    return
                }
                val jobName = "Nota-${sale.invoice}"
                val adapter = view.createPrintDocumentAdapter(jobName)
                val attrs = PrintAttributes.Builder()
                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                    .build()
                pm.print(jobName, adapter, attrs)
                activeWebView = null
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }
}
