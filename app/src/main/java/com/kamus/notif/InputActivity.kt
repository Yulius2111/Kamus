package com.kamus.notif

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout

/** Hanya satu kolom kosong tepat di atas keyboard. Enter -> hasil tampil sebagai toast. */
class InputActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = applicationContext
        Thread { Dict.get(app) }.start() // muat kamus selagi mengetik

        val d = resources.displayMetrics.density

        val root = FrameLayout(this)
        root.setOnClickListener { finish() } // ketuk di luar kolom = tutup

        val et = EditText(this).apply {
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            imeOptions = EditorInfo.IME_ACTION_SEARCH or EditorInfo.IME_FLAG_NO_EXTRACT_UI
            textSize = 18f
            val night = (resources.configuration.uiMode and
                    android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                    android.content.res.Configuration.UI_MODE_NIGHT_YES
            setTextColor(if (night) Color.WHITE else Color.BLACK)
            background = ColorDrawable(if (night) 0xFF2B2B2B.toInt() else 0xFFF1F3F9.toInt())
            setPadding((16 * d).toInt(), (14 * d).toInt(), (16 * d).toInt(), (14 * d).toInt())
        }
        val lp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM
        )
        root.addView(et, lp)
        setContentView(root)

        et.setOnEditorActionListener { v, _, _ ->
            val q = v.text.toString().trim()
            if (q.isNotEmpty()) {
                Thread {
                    Lookup.run(app, q)
                }.start()
            }
            finish()
            true
        }

        et.requestFocus()
        et.post {
            getSystemService(InputMethodManager::class.java)
                .showSoftInput(et, InputMethodManager.SHOW_IMPLICIT)
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isFinishing) finish()
    }
}
