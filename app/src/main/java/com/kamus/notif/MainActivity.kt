package com.kamus.notif

import android.app.Activity
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.InputFilter
import android.text.TextWatcher
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView

/** Layar pengaturan (tab 1) dan tes perbandingan sumber (tab 2). */
class MainActivity : Activity() {

    private lateinit var st: Prefs.Style
    private lateinit var status: TextView
    private lateinit var assistStatus: TextView
    private lateinit var target: LinearLayout
    private lateinit var settingsBox: LinearLayout
    private lateinit var testBox: LinearLayout
    private lateinit var testInput: EditText

    private val rows = ArrayList<TextView>()
    private val sourceNames = listOf("Offline (Gidic)", "Google", "MyMemory", "Microsoft")

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun update(s: Prefs.Style) {
        st = s
        Prefs.save(this, s)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        st = Prefs.load(this)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(32))
        }
        setContentView(ScrollView(this).apply { addView(page) })

        val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val bSet = Button(this).apply { text = "Pengaturan"; isAllCaps = false }
        val bTest = Button(this).apply { text = "Tes sumber"; isAllCaps = false }
        tabs.addView(bSet, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        tabs.addView(bTest, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        page.addView(tabs)

        settingsBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        testBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        page.addView(settingsBox)
        page.addView(testBox)

        bSet.setOnClickListener {
            settingsBox.visibility = View.VISIBLE
            testBox.visibility = View.GONE
        }
        bTest.setOnClickListener {
            settingsBox.visibility = View.GONE
            testBox.visibility = View.VISIBLE
        }

        target = settingsBox
        buildSettings()
        target = testBox
        buildTest()
    }

    // ================= TAB PENGATURAN =================

    private fun buildSettings() {
        header("Kamus Notif")
        text(
            "Buka panel Quick Settings, tekan ikon pensil/Edit, lalu tarik tile \"Kamus\" ke panel. " +
                    "Ketuk tile itu untuk mencari kata."
        )

        status = text("")
        button("Izinkan tampil di atas app lain") {
            startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            )
        }
        button("Tambahkan tile ke Quick Settings") { addTile() }

        header("Geser dari pojok bawah (ganti Gemini)")
        assistStatus = text("")
        text(
            "Pilih Kamus sebagai \"Aplikasi asisten digital\". Setelah itu geser dari pojok kiri/kanan " +
                    "bawah layar membuka kolom ketik. Pastikan navigasi gestur aktif dan opsi " +
                    "\"Geser dari pojok untuk asisten\" menyala di Pengaturan sistem → Gestur."
        )
        button("Jadikan asisten default") { openAssistSettings() }

        header("Sumber terjemahan")
        spinner(
            "Mode kamus",
            arrayOf(
                "1. Offline saja (Gidic)",
                "2. Online saja (berlapis)",
                "3. Gabungan: offline dulu, kalau tidak ada lanjut online"
            ),
            st.mode
        ) { update(st.copy(mode = it)) }
        spinner("Urutan lapis online", Online.orderLabels(), st.order) {
            update(st.copy(order = it))
        }
        switch("Garis bawah untuk hasil online", st.underline) { update(st.copy(underline = it)) }
        switch("Tampilkan keterangan sumber online (via Google dst.)", st.showSource) {
            update(st.copy(showSource = it))
        }
        text(
            "Lapis online tanpa API key: Google Translate, MyMemory, Microsoft Edge Translator. " +
                    "Kalau lapis pertama gagal atau tidak menerjemahkan, lanjut ke lapis berikutnya. " +
                    "Pakai tab \"Tes sumber\" untuk membandingkan kecepatan dan hasilnya."
        )

        header("Tampilan toast")

        seek("Lama tampil", 1, 15, st.durationMs / 1000, { "$it detik" }) {
            update(st.copy(durationMs = it * 1000))
        }
        seek("Ukuran font", 10, 60, st.textSp, { "$it sp" }) {
            update(st.copy(textSp = it))
        }
        seek("Kebeningan latar (opasitas)", 20, 100, st.bgOpacity, { "$it%" }) {
            update(st.copy(bgOpacity = it))
        }
        seek("Sudut membulat", 0, 40, st.radiusDp, { "$it dp" }) {
            update(st.copy(radiusDp = it))
        }

        spinner("Jenis font", arrayOf("Sans", "Serif", "Mono", "Sans tebal"), st.font) {
            update(st.copy(font = it))
        }
        spinner("Posisi", arrayOf("Bawah", "Tengah", "Atas"), st.position) {
            update(st.copy(position = it))
        }
        switch("Tampilkan judul (kata + arah bahasa)", st.showTitle) {
            update(st.copy(showTitle = it))
        }

        spinner(
            "Efek teks",
            arrayOf("Tidak ada", "Outline", "Bayangan", "Outline + bayangan"),
            st.effect
        ) { update(st.copy(effect = it)) }
        seek("Tebal outline", 1, 8, st.outlineDp, { "$it dp" }) {
            update(st.copy(outlineDp = it))
        }
        seek("Kekuatan bayangan", 1, 12, st.shadowDp, { "$it dp" }) {
            update(st.copy(shadowDp = it))
        }

        colorField("Warna teks (hex)", st.textColor) { update(st.copy(textColor = it)) }
        colorField("Warna outline (hex)", st.outlineColor) { update(st.copy(outlineColor = it)) }
        colorField("Warna latar (hex)", st.bgColor) { update(st.copy(bgColor = it)) }

        button("Coba tampilkan (offline)") {
            Toaster.show(this, if (st.showTitle) "hello  (EN → ID)\nsalam; halo" else "salam; halo")
        }
        button("Coba tampilkan (hasil online)") {
            Toaster.show(
                this,
                "salam" + (if (st.showSource) "\nvia Google" else ""),
                underline = st.underline
            )
        }
    }

    // ================= TAB TES =================

    private fun buildTest() {
        header("Tes sumber terjemahan")
        text(
            "Ketik satu kata atau kalimat, lalu bandingkan hasil dan kecepatan semua sumber. " +
                    "Waktu Offline pada tes pertama sudah termasuk memuat kamus."
        )
        testInput = EditText(this).apply {
            hint = "mis. search atau mencari"
            setSingleLine(true)
        }
        target.addView(testInput)

        button("Bandingkan semua sumber") { compare() }
        button("Tampilkan sebagai toast (sesuai mode & pengaturan)") {
            val q = testInput.text.toString().trim()
            if (q.isNotEmpty()) {
                val app = applicationContext
                Thread { Lookup.run(app, q) }.start()
            }
        }

        for (n in sourceNames) {
            val tv = TextView(this).apply {
                text = "$n\n–"
                textSize = 15f
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = GradientDrawable().apply {
                    setColor(0x14808080)
                    cornerRadius = dp(10).toFloat()
                }
            }
            rows.add(tv)
            target.addView(tv, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, dp(8), 0, 0) })
        }
    }

    private fun compare() {
        val q = testInput.text.toString().trim()
        if (q.isEmpty()) return
        for (i in rows.indices) rows[i].text = "${sourceNames[i]}\nMenunggu…"

        val app = applicationContext
        val results = arrayOfNulls<String>(sourceNames.size)
        var done = 0

        Thread {
            val dict = Dict.get(app)
            val from = dict.detect(q)
            for (i in sourceNames.indices) {
                Thread {
                    val t0 = System.nanoTime()
                    var ok = true
                    var out = ""
                    try {
                        out = if (i == 0) {
                            val r = dict.lookup(q)
                            if (!r.found) throw Exception("tidak ditemukan")
                            r.plain
                        } else {
                            Online.translate(i - 1, q, from)
                        }
                    } catch (e: Exception) {
                        ok = false
                        out = e.message ?: "error"
                    }
                    val ms = (System.nanoTime() - t0) / 1_000_000
                    runOnUiThread {
                        rows[i].text = (if (ok) "✓ " else "✗ ") + "${sourceNames[i]} — $ms ms\n$out"
                        results[i] = if (ok) out else null
                        done++
                        if (done == sourceNames.size) markAgreement(results)
                    }
                }.start()
            }
        }.start()
    }

    private fun markAgreement(res: Array<String?>) {
        fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }
        for (i in res.indices) {
            val a = res[i] ?: continue
            val same = res.indices.count { j ->
                j != i && res[j] != null && norm(res[j]!!) == norm(a)
            }
            if (same > 0) rows[i].append("\n↳ sama dengan $same sumber lain")
        }
    }

    // ================= UMUM =================

    override fun onResume() {
        super.onResume()
        status.text = if (Settings.canDrawOverlays(this))
            "✓ Izin tampil di atas app lain aktif. Semua pengaturan di bawah berlaku."
        else
            "⚠ Izin belum aktif. Toast memakai gaya standar sistem, jadi font, warna, ukuran, " +
                    "dan lama tampil di bawah belum berlaku. Tekan tombol di bawah lalu aktifkan."
        assistStatus.text = if (isDefaultAssistant())
            "✓ Kamus sudah jadi asisten default."
        else
            "Belum jadi asisten default (Gemini/asisten lain masih aktif)."
    }

    private fun isDefaultAssistant(): Boolean = try {
        Settings.Secure.getString(contentResolver, "assistant")?.contains(packageName) == true
    } catch (_: Exception) {
        false
    }

    private fun openAssistSettings() {
        val tries = listOf(
            Intent(Settings.ACTION_VOICE_INPUT_SETTINGS),
            Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (i in tries) {
            try {
                startActivity(i)
                return
            } catch (_: Exception) {
            }
        }
    }

    private fun addTile() {
        if (Build.VERSION.SDK_INT >= 33) {
            val sbm = getSystemService(StatusBarManager::class.java)
            sbm.requestAddTileService(
                ComponentName(this, DictTile::class.java),
                "Kamus",
                Icon.createWithResource(this, R.drawable.ic_tile),
                mainExecutor
            ) { _: Int -> }
        } else {
            status.text = "Android ini tidak bisa menambah tile otomatis. Tambahkan lewat Edit di Quick Settings."
        }
    }

    // ---------- helper UI ----------

    private fun header(t: String) {
        target.addView(TextView(this).apply {
            text = t
            textSize = 20f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(18), 0, dp(6))
        })
    }

    private fun text(t: String): TextView {
        val tv = TextView(this).apply {
            text = t
            textSize = 14f
            setPadding(0, dp(4), 0, dp(8))
        }
        target.addView(tv)
        return tv
    }

    private fun button(t: String, onClick: () -> Unit) {
        target.addView(Button(this).apply {
            text = t
            isAllCaps = false
            setOnClickListener { onClick() }
        })
    }

    private fun switch(label: String, init: Boolean, onChange: (Boolean) -> Unit) {
        target.addView(Switch(this).apply {
            text = label
            isChecked = init
            setPadding(0, dp(10), 0, dp(4))
            setOnCheckedChangeListener { _, c -> onChange(c) }
        })
    }

    private fun seek(
        label: String, min: Int, max: Int, init: Int,
        fmt: (Int) -> String, onChange: (Int) -> Unit
    ) {
        val tv = TextView(this).apply {
            text = "$label: ${fmt(init)}"
            setPadding(0, dp(12), 0, 0)
        }
        val sb = SeekBar(this).apply {
            this.max = max - min
            progress = (init - min).coerceIn(0, max - min)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                    val v = p + min
                    tv.text = "$label: ${fmt(v)}"
                    if (fromUser) onChange(v)
                }

                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        target.addView(tv)
        target.addView(sb)
    }

    private fun spinner(label: String, items: Array<String>, init: Int, onPick: (Int) -> Unit) {
        target.addView(TextView(this).apply {
            text = label
            setPadding(0, dp(12), 0, 0)
        })
        target.addView(Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity, android.R.layout.simple_spinner_dropdown_item, items
            )
            setSelection(init)
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                    onPick(pos)
                }

                override fun onNothingSelected(p: AdapterView<*>?) {}
            }
        })
    }

    private fun colorField(label: String, init: Int, onPick: (Int) -> Unit) {
        target.addView(TextView(this).apply {
            text = label
            setPadding(0, dp(12), 0, 0)
        })
        val et = EditText(this).apply {
            setText(String.format("#%06X", init and 0xFFFFFF))
            setSingleLine(true)
            filters = arrayOf(InputFilter.LengthFilter(7))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    val t = s?.toString() ?: return
                    if (t.length == 7) {
                        try {
                            onPick(Color.parseColor(t))
                        } catch (_: IllegalArgumentException) {
                        }
                    }
                }
            })
        }
        target.addView(et)

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val presets = intArrayOf(
            0xFFFFFFFF.toInt(), 0xFF000000.toInt(), 0xFF1E1E1E.toInt(), 0xFF222222.toInt(),
            0xFF808080.toInt(), 0xFF9E9E9E.toInt(), 0xFFFFEB3B.toInt(), 0xFF4CAF50.toInt(),
            0xFF2196F3.toInt(), 0xFFE91E63.toInt()
        )
        for (c in presets) {
            val sw = View(this).apply {
                background = GradientDrawable().apply {
                    setColor(c)
                    setStroke(dp(1), 0xFF888888.toInt())
                    cornerRadius = dp(6).toFloat()
                }
                setOnClickListener { et.setText(String.format("#%06X", c and 0xFFFFFF)) }
            }
            row.addView(sw, LinearLayout.LayoutParams(dp(34), dp(34)).apply {
                setMargins(0, dp(6), dp(8), 0)
            })
        }
        target.addView(row)
    }
}
