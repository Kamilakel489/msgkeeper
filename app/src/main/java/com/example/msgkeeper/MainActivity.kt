package com.example.msgkeeper

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.*
import java.text.DateFormat
import java.util.Date

class MainActivity : Activity() {
    private lateinit var db: Db
    private lateinit var list: ListView
    private lateinit var search: EditText
    private var items: List<Msg> = emptyList()

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        db = Db(this)
        val pad = (16 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(pad, pad, pad, pad) }

        val enable = Button(this).apply {
            text = "Enable notification access"
            setOnClickListener { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        }
        val clear = Button(this).apply {
            text = "Clear all"
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity).setMessage("Delete all saved messages?")
                    .setPositiveButton("Delete") { _, _ -> db.clear(); refresh() }
                    .setNegativeButton("Cancel", null).show()
            }
        }
        search = EditText(this).apply { hint = "Search" ; setSingleLine() }
        search.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { refresh() }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
        list = ListView(this)
        list.setOnItemLongClickListener { _, _, pos, _ ->
            AlertDialog.Builder(this).setMessage("Delete this message?")
                .setPositiveButton("Delete") { _, _ -> db.delete(items[pos].id); refresh() }
                .setNegativeButton("Cancel", null).show()
            true
        }
        root.addView(enable, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        root.addView(search, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        root.addView(list, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        root.addView(clear, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        setContentView(root)
    }

    override fun onResume() { super.onResume(); refresh() }

    private fun refresh() {
        items = db.search(search.text.toString())
        val fmt = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
        val rows = items.map { "${it.sender} · ${it.app}\n${it.text}\n${fmt.format(Date(it.time))}" }
        list.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, rows)
    }
}
