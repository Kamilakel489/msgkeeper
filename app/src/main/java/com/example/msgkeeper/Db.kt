package com.example.msgkeeper

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class Msg(val id: Long, val app: String, val sender: String, val text: String, val time: Long)

class Db(ctx: Context) : SQLiteOpenHelper(ctx, "msgs.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE msgs(id INTEGER PRIMARY KEY AUTOINCREMENT, app TEXT, sender TEXT, text TEXT, time INTEGER)")
    }
    override fun onUpgrade(db: SQLiteDatabase, o: Int, n: Int) {}

    fun add(app: String, sender: String, text: String) {
        val now = System.currentTimeMillis()
        // skip duplicate re-posts of the same notification
        readableDatabase.rawQuery(
            "SELECT 1 FROM msgs WHERE app=? AND sender=? AND text=? AND time>? LIMIT 1",
            arrayOf(app, sender, text, (now - 10_000).toString())
        ).use { if (it.moveToFirst()) return }
        writableDatabase.insert("msgs", null, ContentValues().apply {
            put("app", app); put("sender", sender); put("text", text); put("time", now)
        })
    }

    fun search(q: String): List<Msg> {
        val like = "%$q%"
        val out = ArrayList<Msg>()
        readableDatabase.rawQuery(
            "SELECT id,app,sender,text,time FROM msgs WHERE sender LIKE ? OR text LIKE ? ORDER BY time DESC LIMIT 1000",
            arrayOf(like, like)
        ).use { c ->
            while (c.moveToNext()) out.add(Msg(c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getLong(4)))
        }
        return out
    }

    fun delete(id: Long) { writableDatabase.delete("msgs", "id=?", arrayOf(id.toString())) }
    fun clear() { writableDatabase.delete("msgs", null, null) }
}
