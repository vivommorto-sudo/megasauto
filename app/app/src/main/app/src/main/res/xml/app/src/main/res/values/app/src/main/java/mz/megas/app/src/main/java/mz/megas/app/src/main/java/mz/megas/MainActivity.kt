package mz.megas

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val p = getSharedPreferences("cfg", Context.MODE_PRIVATE)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(40, 80, 40, 40) }

        fun field(hint: String, v: String, type: Int = InputType.TYPE_CLASS_TEXT) =
            EditText(this).apply { this.hint = hint; setText(v); inputType = type; root.addView(this) }
        fun btn(label: String, f: () -> Unit) =
            Button(this).apply { text = label; setOnClickListener { f() }; root.addView(this) }

        root.addView(TextView(this).apply { text = "Megas Auto"; textSize = 26f })
        btn("1. Ativar Acessibilidade") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }

        val code = field("Código USSD (ex: *000#)", p.getString("code", "")!!)
        val steps = field("Respostas separadas por ; (use {MB} e {NUM})", p.getString("steps", "")!!)
        val mb = field("MB a enviar", "", InputType.TYPE_CLASS_NUMBER)
        val num = field("Número de destino", "", InputType.TYPE_CLASS_PHONE)
        val status = TextView(this).apply { textSize = 16f }

        btn("2. Transferir agora") {
            if (checkSelfPermission(Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.CALL_PHONE), 1)
                return@btn
            }
            val c = code.text.toString().trim()
            if (c.isEmpty() || mb.text.isEmpty() || num.text.isEmpty()) {
                status.text = "Preenche todos os campos."; return@btn
            }
            p.edit().putString("code", c).putString("steps", steps.text.toString()).apply()
            Ussd.replies.clear()
            steps.text.toString().split(";").map { it.trim() }.filter { it.isNotEmpty() }
                .forEach { Ussd.replies.add(it.replace("{MB}", mb.text.toString()).replace("{NUM}", num.text.toString())) }
            Ussd.active = true
            Ussd.onResult = { r -> runOnUiThread { status.text = "Resposta da operadora:\n$r" } }
            status.text = "A enviar..."
            startActivity(Intent(Intent.ACTION_CALL, Uri.parse("tel:" + Uri.encode(c))))
        }
        root.addView(status)
        setContentView(ScrollView(this).apply { addView(root) })
    }
}MainActivity.kt
