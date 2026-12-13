package com.example.msgkeeper

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.DatabaseUtils
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class Msg(val id: Long, val app: String, val sender: String, val text: String, val time: Long)

class Db(ctx: Context) : SQLiteOpenHelper(ctx, "msgs.db", null, 2) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE msgs(id INTEGER PRIMARY KEY AUTOINCREMENT, app TEXT, sender TEXT, text TEXT, time INTEGER, starred INTEGER DEFAULT 0)")
    }
    override fun onUpgrade(db: SQLiteDatabase, o: Int, n: Int) {
        if (o < 2) db.execSQL("ALTER TABLE msgs ADD COLUMN starred INTEGER DEFAULT 0")
    }

    fun add(app: String, sender: String, text: String) {
        val now = System.currentTimeMillis()
        readableDatabase.rawQuery(
            "SELECT 1 FROM msgs WHERE app=? AND sender=? AND text=? AND time>? LIMIT 1",
            arrayOf(app, sender, text, (now - 10_000).toString())
        ).use { if (it.moveToFirst()) return }
        val st = if (isStarred(app, sender)) 1 else 0
        writableDatabase.insert("msgs", null, ContentValues().apply {
            put("app", app); put("sender", sender); put("text", text); put("time", now); put("starred", st)
        })
    }

    private fun read(c: Cursor): List<Msg> {
        val out = ArrayList<Msg>()
        c.use { while (it.moveToNext()) out.add(Msg(it.getLong(0), it.getString(1), it.getString(2), it.getString(3), it.getLong(4))) }
        return out
    }

    fun convos(q: String, app: String?, starred: Boolean): List<Msg> {
        val like = "%$q%"
        val args = arrayListOf(like, like)
        var sql = "SELECT id,app,sender,text,time FROM msgs WHERE id IN (SELECT MAX(id) FROM msgs GROUP BY app, sender) AND (sender LIKE ? OR text LIKE ?)"
        if (app != null) { sql += " AND app=?"; args.add(app) }
        if (starred) sql += " AND starred=1"
        sql += " ORDER BY time DESC LIMIT 300"
        return read(readableDatabase.rawQuery(sql, args.toTypedArray()))
    }

    fun thread(app: String, sender: String): List<Msg> = read(readableDatabase.rawQuery(
        "SELECT id,app,sender,text,time FROM msgs WHERE app=? AND sender=? ORDER BY time ASC", arrayOf(app, sender)))

    fun isStarred(app: String, sender: String): Boolean = readableDatabase.rawQuery(
        "SELECT 1 FROM msgs WHERE app=? AND sender=? AND starred=1 LIMIT 1", arrayOf(app, sender)).use { it.moveToFirst() }

    fun setStar(app: String, sender: String, v: Boolean) {
        writableDatabase.execSQL("UPDATE msgs SET starred=? WHERE app=? AND sender=?", arrayOf<Any>(if (v) 1 else 0, app, sender))
    }
    fun deleteConvo(app: String, sender: String) { writableDatabase.delete("msgs", "app=? AND sender=?", arrayOf(app, sender)) }
    fun clear() { writableDatabase.delete("msgs", null, null) }
    fun total(): Long = DatabaseUtils.queryNumEntries(readableDatabase, "msgs")
    fun lastTime(): Long = readableDatabase.rawQuery("SELECT MAX(time) FROM msgs", null).use { if (it.moveToFirst()) it.getLong(0) else 0L }
}
