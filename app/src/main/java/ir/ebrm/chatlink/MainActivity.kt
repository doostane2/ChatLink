package ir.ebrm.chatlink

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("settings", MODE_PRIVATE) }
    private var phone = ""
    private var message = ""
    private var dark = false
    private val brand = 0xffa50000.toInt()
    private fun dp(n: Int) = (n * resources.displayMetrics.density + .5f).toInt()
    private fun installed(pkg: String): Boolean = try { packageManager.getPackageInfo(pkg, 0); true } catch (_: Exception) { false }
    private fun normalize(s: String): String? {
        val d = s.map { c -> when(c) {
            in '۰'..'۹' -> '0' + (c - '۰')
            in '٠'..'٩' -> '0' + (c - '٠')
            else -> c
        }}.joinToString("").replace(Regex("[\\s()+-]"), "")
        val n = when {
            d.startsWith("0098") -> d.drop(4)
            d.startsWith("98") -> d.drop(2)
            d.startsWith("0") -> d.drop(1)
            else -> d
        }
        return n.takeIf { it.matches(Regex("9[0-9]{9}")) }
    }
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        phone = state?.getString("phone").orEmpty()
        message = state?.getString("message") ?: if (intent.action == Intent.ACTION_SEND) intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty() else ""
        dark = prefs.getBoolean("dark", (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES)
        render()
    }
    override fun onSaveInstanceState(out: Bundle) {
        out.putString("phone", phone); out.putString("message", message)
        super.onSaveInstanceState(out)
    }
    private fun open(prefix: String, pkg: String? = null, whatsapp: Boolean = false) {
        val n = normalize(phone) ?: return
        val url = prefix + n + if (whatsapp && message.isNotBlank()) "?text=" + Uri.encode(message) else ""
        try {
            val i = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            if (pkg != null) i.setPackage(pkg)
            try { startActivity(i) } catch (_: android.content.ActivityNotFoundException) {
                if (pkg == null) throw android.content.ActivityNotFoundException()
                Toast.makeText(this, "باز کردن نسخه انتخاب‌شده ممکن نیست", Toast.LENGTH_SHORT).show()
            }
        } catch (_: Exception) { Toast.makeText(this, "باز کردن لینک ممکن نیست", Toast.LENGTH_SHORT).show() }
    }
    private fun waPackage(): String? {
        val business = installed("com.whatsapp.w4b")
        val normal = installed("com.whatsapp")
        val preferred = prefs.getString("wa", "com.whatsapp.w4b")
        return when {
            preferred == "system" -> null
            business && normal -> preferred
            business -> "com.whatsapp.w4b"
            normal -> "com.whatsapp"
            else -> null
        }
    }
    private fun render() {
        val fg = if (dark) 0xffeeeeee.toInt() else 0xff222222.toInt()
        val bg = if (dark) 0xff181818.toInt() else 0xfffaf7f2.toInt()
        val scroll = ScrollView(this).apply { setBackgroundColor(bg); isFillViewport = true }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(20),dp(20),dp(20),dp(20)); isFocusableInTouchMode = true
        }
        scroll.addView(root)
        setContentView(scroll)
        scroll.setOnApplyWindowInsetsListener { v, insets ->
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                val bars = insets.getInsets(android.view.WindowInsets.Type.systemBars() or android.view.WindowInsets.Type.ime())
                v.setPadding(bars.left,bars.top,bars.right,bars.bottom)
            }
            insets
        }
        scroll.requestApplyInsets()
        fun add(v: View) { root.addView(v, LinearLayout.LayoutParams(-1,-2).apply { bottomMargin = dp(10) }) }
        fun label(s: String, size: Float = 16f): TextView = TextView(this).apply { text = s; textSize = size; setTextColor(fg) }
        fun button(s: String, color: Int = brand, action: () -> Unit): Button = Button(this).apply {
            text = s; isAllCaps = false; setTextColor(Color.WHITE); minHeight = dp(52)
            background = GradientDrawable().apply { setColor(color); cornerRadius = dp(12).toFloat() }
            setOnClickListener { action() }
        }
        add(label("ChatLink", 28f))
        add(button(if (dark) "☀ حالت روشن" else "☾ حالت تاریک") { dark = !dark; prefs.edit().putBoolean("dark",dark).apply(); render() })
        add(label("ارتباط مستقیم با مشتری", 21f))
        add(label("بدون نیاز به ذخیره شماره موبایل"))
        val field = EditText(this).apply {
            hint = "09123456789"; setText(phone); setTextColor(fg); setHintTextColor(0xff888888.toInt())
            inputType = InputType.TYPE_CLASS_PHONE; textDirection = View.TEXT_DIRECTION_LTR
            gravity = Gravity.LEFT; setSingleLine(true); setSelection(text.length)
        }
        add(field)
        add(button("پاک کردن شماره") { field.setText("") })
        if (message.isNotEmpty()) {
            val msg = EditText(this).apply { setText(message); setTextColor(fg); hint = "متن آماده ارسال" }
            msg.addTextChangedListener(object: TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { message = s.toString() }
                override fun afterTextChanged(s: Editable?) {}
            })
            add(msg)
            add(button("کپی متن") { getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("ChatLink",message)) })
        }
        val wa = button("ارسال پیام در واتس‌اپ", 0xff128c55.toInt()) { open("https://wa.me/98", waPackage(), true) }
        add(wa)
        val choice = label("نسخه واتس‌اپ: " + when(waPackage()) { "com.whatsapp.w4b" -> "بیزینس"; "com.whatsapp" -> "معمولی"; else -> "انتخاب سیستم" },14f)
        add(choice)
        add(button("تغییر نسخه واتس‌اپ", 0xff555555.toInt()) {
            AlertDialog.Builder(this).setTitle("نسخه واتس‌اپ").setItems(arrayOf("واتس‌اپ بیزینس","واتس‌اپ معمولی","انتخاب سیستم")) { _, which ->
                prefs.edit().putString("wa",arrayOf("com.whatsapp.w4b","com.whatsapp","system")[which]).apply()
                render()
            }.show()
        })
        val tg = button("ارسال پیام در تلگرام",0xff187daf.toInt()) { open("https://t.me/+98",listOf("org.telegram.messenger","org.telegram.messenger.web").firstOrNull { installed(it) }) }
        val bale = button("ارسال پیام در بله",0xff008578.toInt()) { open("https://ble.ir/+98", "ir.nasim".takeIf { installed(it) }) }
        add(tg); add(bale)
        add(label("فروشگاه فرش و موکت ابراهیمی").apply { gravity = Gravity.CENTER })
        add(label("2.0-alpha02", 13f).apply { gravity = Gravity.CENTER })
        fun validate() {
            val valid = normalize(phone) != null
            listOf(wa,tg,bale).forEach { it.isEnabled = valid; it.alpha = if(valid) 1f else .45f }
        }
        field.addTextChangedListener(object: TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { phone = s.toString(); validate() }
            override fun afterTextChanged(s: Editable?) {}
        })
        validate()
    }
}
