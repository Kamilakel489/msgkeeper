package com.example.msgkeeper

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.text.format.DateUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.*

class MainActivity : Activity() {
    private lateinit var db: Db
    private lateinit var prefs: SharedPreferences
    private lateinit var root: LinearLayout
    private lateinit var header: LinearLayout
    private lateinit var title: TextView
    private lateinit var search: EditText
    private lateinit var chips: HorizontalScrollView
    private lateinit var chipRow: LinearLayout
    private lateinit var body: ScrollView
    private lateinit var list: LinearLayout
    private lateinit var nav: LinearLayout
    private var tab = 0
    private var filter: String? = null
    private var query = ""

    private val appColors = linkedMapOf(
        "WhatsApp" to 0xFF25D366.toInt(), "Telegram" to 0xFF2AABEE.toInt(),
        "Messenger" to 0xFF0084FF.toInt(), "Instagram" to 0xFFE1306C.toInt(),
        "Discord" to 0xFF5865F2.toInt(), "Messages" to 0xFF1A73E8.toInt(),
        "Skype" to 0xFF00AFF0.toInt(), "TikTok" to 0xFF333333.toInt(),
        "Signal" to 0xFF3A76F0.toInt()
    )

    private val dark get() = prefs.getBoolean("dark", true)
    private fun bg() = if (dark) 0xFF0B0C0D.toInt() else 0xFFF3F3F8.toInt()
    private fun card() = if (dark) 0xFF1E1F20.toInt() else Color.WHITE
    private fun fg() = if (dark) Color.WHITE else 0xFF111111.toInt()
    private fun sub() = 0xFF9A9A9F.toInt()
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun lp(w: Int, h: Int, wt: Float = 0f) = LinearLayout.LayoutParams(w, h, wt)

    private fun round(color: Int, r: Int, top: Boolean = false) = GradientDrawable().apply {
        setColor(color)
        if (top) { val t = dp(28).toFloat(); cornerRadii = floatArrayOf(t, t, t, t, 0f, 0f, 0f, 0f) }
        else cornerRadius = dp(r).toFloat()
    }

    private fun fmt(t: Long): String =
        if (DateUtils.isToday(t)) DateUtils.formatDateTime(this, t, DateUtils.FORMAT_SHOW_TIME)
        else DateUtils.formatDateTime(this, t, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH)

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        db = Db(this)
        prefs = getSharedPreferences("prefs", MODE_PRIVATE)
        window.statusBarColor = 0xFF9C8CC8.toInt()
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(36))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xFF9C8CC8.toInt(), 0xFF7FA6D6.toInt()))
        }
        search = EditText(this).apply {
            hint = "Search..."; setSingleLine()
            setTextColor(Color.WHITE); setHintTextColor(0xCCFFFFFF.toInt())
            background = round(0x33FFFFFF, 18)
            setPadding(dp(18), dp(12), dp(18), dp(12))
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) { query = s.toString(); renderList() }
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            })
        }
        title = TextView(this).apply {
            setTextColor(Color.WHITE); textSize = 30f; typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(20), 0, dp(12))
        }
        chipRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        chips = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(chipRow) }
        header.addView(search); header.addView(title); header.addView(chips)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(16), dp(12), dp(16)) }
        body = ScrollView(this).apply { addView(list) }
        nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(dp(12), dp(8), dp(12), dp(8)) }
        root.addView(header, lp(MATCH_PARENT, WRAP_CONTENT))
        root.addView(body, lp(MATCH_PARENT, 0, 1f).apply { topMargin = -dp(24) })
        root.addView(nav, lp(MATCH_PARENT, WRAP_CONTENT))
        setContentView(root)
    }

    override fun onResume() { super.onResume(); render() }

    private fun render() {
        root.setBackgroundColor(bg())
        body.background = round(bg(), 0, true)
        nav.setBackgroundColor(bg())
        title.text = when (tab) { 0 -> "Let's Stay\nConnected"; 1 -> "Your Saved Messages"; else -> "Settings" }
        search.visibility = if (tab == 2) View.GONE else View.VISIBLE
        chips.visibility = if (tab == 0) View.VISIBLE else View.GONE
        renderNav(); renderChips(); renderList()
    }

    private fun renderNav() {
        nav.removeAllViews()
        listOf("💬", "♥", "⚙").forEachIndexed { i, s ->
            nav.addView(TextView(this).apply {
                text = s; textSize = 22f; gravity = Gravity.CENTER
                setTextColor(fg())
                setPadding(dp(8), dp(10), dp(8), dp(10))
                if (i == tab) background = round(0x33888888, 22)
                setOnClickListener { tab = i; render() }
            }, lp(0, WRAP_CONTENT, 1f).apply { marginStart = dp(6); marginEnd = dp(6) })
        }
    }

    private fun renderChips() {
        chipRow.removeAllViews()
        (listOf<String?>(null) + appColors.keys).forEach { name ->
            val sel = filter == name
            chipRow.addView(TextView(this).apply {
                text = name ?: "All"; setTextColor(Color.WHITE); textSize = 14f
                background = round(if (sel) (if (name == null) 0xFF0A84FF.toInt() else appColors[name]!!) else 0x33FFFFFF, 20)
                setPadding(dp(16), dp(8), dp(16), dp(8))
                setOnClickListener { filter = name; renderChips(); renderList() }
            }, lp(WRAP_CONTENT, WRAP_CONTENT).apply { marginEnd = dp(8) })
        }
    }

    private fun renderList() {
        list.removeAllViews()
        if (tab == 2) { renderSettings(); return }
        val items = db.convos(query, if (tab == 0) filter else null, tab == 1)
        if (items.isEmpty()) {
            list.addView(TextView(this).apply {
                text = if (tab == 1) "Nothing saved yet\nLong-press a conversation and choose Save."
                else "No messages yet.\nEnable notification access in Settings."
                setTextColor(sub()); gravity = Gravity.CENTER; setPadding(0, dp(80), 0, 0)
            }, lp(MATCH_PARENT, WRAP_CONTENT))
            return
        }
        items.forEach { list.addView(row(it), lp(MATCH_PARENT, WRAP_CONTENT).apply { bottomMargin = dp(8) }) }
    }

    private fun row(m: Msg): View {
        val color = appColors[m.app] ?: 0xFF777777.toInt()
        val r = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12)); background = round(card(), 20)
        }
        r.addView(TextView(this).apply {
            text = m.sender.take(1).uppercase(); gravity = Gravity.CENTER
            setTextColor(Color.WHITE); textSize = 20f
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(color) }
        }, lp(dp(48), dp(48)))
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, dp(8), 0) }
        col.addView(TextView(this).apply {
            text = m.sender; setTextColor(fg()); textSize = 16f; setSingleLine()
            ellipsize = TextUtils.TruncateAt.END; textDirection = View.TEXT_DIRECTION_FIRST_STRONG
        })
        col.addView(TextView(this).apply {
            text = m.text; setTextColor(sub()); textSize = 14f; maxLines = 1
            ellipsize = TextUtils.TruncateAt.END; textDirection = View.TEXT_DIRECTION_FIRST_STRONG
        })
        r.addView(col, lp(0, WRAP_CONTENT, 1f))
        r.addView(TextView(this).apply {
            text = "${fmt(m.time)}\n${m.app}"; setTextColor(sub()); textSize = 11f; gravity = Gravity.END
        })
        r.setOnClickListener {
            val t = db.thread(m.app, m.sender).joinToString("\n\n") { "${fmt(it.time)}\n${it.text}" }
            AlertDialog.Builder(this).setTitle("${m.sender} · ${m.app}").setMessage(t).setPositiveButton("Close", null).show()
        }
        r.setOnLongClickListener {
            val st = db.isStarred(m.app, m.sender)
            AlertDialog.Builder(this).setItems(arrayOf(if (st) "Remove from saved" else "Save", "Delete conversation")) { _, w ->
                if (w == 0) db.setStar(m.app, m.sender, !st) else db.deleteConvo(m.app, m.sender)
                renderList()
            }.show()
            true
        }
        return r
    }

    // ---------- Settings ----------
    private fun label(t: String, color: Int = fg(), size: Float = 16f) =
        TextView(this).apply { text = t; setTextColor(color); textSize = size }

    private fun srow(left: View, right: View?): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(16), dp(14), dp(16), dp(14))
        addView(left, lp(0, WRAP_CONTENT, 1f))
        if (right != null) addView(right)
    }

    private fun group(vararg rows: View): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = round(card(), 20)
        rows.forEach { addView(it) }
    }

    private fun sect(t: String) = TextView(this).apply {
        text = t.uppercase(); setTextColor(sub()); textSize = 12f; setPadding(dp(6), dp(18), 0, dp(6))
    }

    private fun pill(t: String, color: Int) = TextView(this).apply {
        text = t; setTextColor(Color.WHITE); textSize = 13f
        background = round(color, 16); setPadding(dp(14), dp(6), dp(14), dp(6))
    }

    private fun renderSettings() {
        val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")?.contains(packageName) == true
        val green = 0xFF30D158.toInt()
        list.addView(sect("Appearance"))
        list.addView(group(srow(label("Dark Mode"), Switch(this).apply {
            isChecked = dark
            setOnCheckedChangeListener { _, v -> prefs.edit().putBoolean("dark", v).apply(); render() }
        })))
        list.addView(sect("Applications"))
        val rows = appColors.map { (name, color) ->
            val left = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                addView(TextView(this@MainActivity).apply {
                    text = name.take(1); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                    background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(color) }
                }, lp(dp(36), dp(36)))
                addView(label(name).apply { setPadding(dp(12), 0, 0, 0) })
            }
            srow(left, Switch(this).apply {
                isChecked = prefs.getBoolean("app_$name", true)
                setOnCheckedChangeListener { _, v -> prefs.edit().putBoolean("app_$name", v).apply() }
            }) as View
        }
        list.addView(group(*rows.toTypedArray()))
        list.addView(sect("General"))
        val permRight = if (enabled) pill("Enabled", green) else pill("Enable", 0xFF0A84FF.toInt()).apply {
            setOnClickListener { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        }
        list.addView(group(srow(label("Notification Permission"), permRight)))
        list.addView(sect("Capture status"))
        val last = db.lastTime()
        list.addView(group(
            srow(label("Notification listener"), if (enabled) pill("Connected", green) else pill("Off", 0xFFFF453A.toInt())),
            srow(label("Last saved message"), label(if (last > 0) fmt(last) else "—", sub(), 14f)),
            srow(label("Total saved messages"), label("${db.total()}", sub(), 14f))
        ))
        list.addView(sect("About"))
        val kb = getDatabasePath("msgs.db").length() / 1024
        list.addView(group(
            srow(label("App Version"), label("1.0", sub(), 14f)),
            srow(label("Database Size"), label("$kb KB", sub(), 14f)),
            srow(label("Delete all messages", 0xFFFF453A.toInt()), null).apply {
                setOnClickListener {
                    AlertDialog.Builder(this@MainActivity).setMessage("Delete all saved messages?")
                        .setPositiveButton("Delete") { _, _ -> db.clear(); render() }
                        .setNegativeButton("Cancel", null).show()
                }
            }
        ))
    }
}
