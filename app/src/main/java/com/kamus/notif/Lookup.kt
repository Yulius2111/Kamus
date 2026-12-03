package com.kamus.notif

import android.content.Context

/** Memilih sumber terjemahan sesuai mode: 0 offline, 1 online, 2 gabungan. */
object Lookup {
    fun run(app: Context, q: String) {
        val st = Prefs.load(app)
        val dict = Dict.get(app)

        fun fmtOffline(r: Res) = if (st.showTitle) r.title + "\n" + r.body else r.plain
        fun online(): OnlineResult =
            Online.layered(q, dict.detect(q), Online.orders[st.order.coerceIn(0, Online.orders.size - 1)])

        fun showOnline(r: OnlineResult) {
            var msg = if (st.showTitle) q + "\n" + r.text else r.text
            if (st.showSource) msg += "\nvia ${r.source}"
            Toaster.show(app, msg.take(500), underline = st.underline)
        }

        when (st.mode) {
            1 -> {
                Toaster.show(app, "Mencari online…")
                try {
                    showOnline(online())
                } catch (e: Exception) {
                    Toaster.show(app, "Gagal online: ${e.message}".take(300))
                }
            }
            2 -> {
                val r = dict.lookup(q)
                if (r.found) {
                    Toaster.show(app, fmtOffline(r).take(500))
                } else {
                    Toaster.show(app, "Tidak ada di offline, mencari online…")
                    try {
                        showOnline(online())
                    } catch (e: Exception) {
                        Toaster.show(app, (fmtOffline(r) + "\n(online gagal: ${e.message})").take(500))
                    }
                }
            }
            else -> Toaster.show(app, fmtOffline(dict.lookup(q)).take(500))
        }
    }
}
