package com.geostamp.app

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.CompoundButton
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.materialswitch.MaterialSwitch

class SettingsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        val p = Prefs(this)

        fun bind(id: Int, get: Boolean, set: (Boolean) -> Unit) {
            val sw = findViewById<MaterialSwitch>(id)
            sw.isChecked = get
            sw.setOnCheckedChangeListener { _: CompoundButton, checked: Boolean -> set(checked) }
        }
        bind(R.id.swAddress, p.showAddress) { p.showAddress = it }
        bind(R.id.swCoords, p.showCoords) { p.showCoords = it }
        bind(R.id.swTime, p.showTime) { p.showTime = it }
        bind(R.id.swAltitude, p.showAltitude) { p.showAltitude = it }
        bind(R.id.swDms, p.dms) { p.dms = it }

        val note = findViewById<EditText>(R.id.note)
        note.setText(p.note)
        note.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                p.note = s?.toString() ?: ""
            }
        })
    }
}
