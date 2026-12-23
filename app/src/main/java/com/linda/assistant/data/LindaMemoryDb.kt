package com.linda.assistant.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class LindaMemoryDb(context: Context) : SQLiteOpenHelper(context, "linda_memory.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE memories (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                category TEXT NOT NULL,
                mem_key TEXT NOT NULL,
                mem_value TEXT NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE notes (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                content TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS memories")
        db.execSQL("DROP TABLE IF EXISTS notes")
        onCreate(db)
    }

    fun saveMemory(category: String, key: String, value: String) {
        val db = writableDatabase
        db.delete("memories", "category = ? AND mem_key = ?", arrayOf(category, key))
        val cv = ContentValues().apply {
            put("category", category)
            put("mem_key", key)
            put("mem_value", value)
            put("updated_at", System.currentTimeMillis())
        }
        db.insert("memories", null, cv)
    }

    fun recallMemory(query: String, category: String? = null): String {
        val db = readableDatabase
        val like = "%$query%"
        val cursor = if (!category.isNullOrBlank()) {
            db.rawQuery(
                "SELECT category, mem_key, mem_value FROM memories WHERE category = ? AND (mem_key LIKE ? OR mem_value LIKE ?) ORDER BY updated_at DESC LIMIT 8",
                arrayOf(category, like, like)
            )
        } else {
            db.rawQuery(
                "SELECT category, mem_key, mem_value FROM memories WHERE mem_key LIKE ? OR mem_value LIKE ? ORDER BY updated_at DESC LIMIT 8",
                arrayOf(like, like)
            )
        }
        val results = mutableListOf<String>()
        cursor.use {
            while (it.moveToNext()) {
                results.add("[${it.getString(0)}] ${it.getString(1)}: ${it.getString(2)}")
            }
        }
        return if (results.isEmpty()) "No hay recuerdos guardados sobre '$query'." else results.joinToString("\n")
    }

    fun listAllMemories(): List<Pair<String, String>> {
        val list = mutableListOf<Pair<String, String>>()
        readableDatabase.rawQuery(
            "SELECT category || ' • ' || mem_key, mem_value FROM memories ORDER BY updated_at DESC LIMIT 30",
            null
        ).use {
            while (it.moveToNext()) {
                list.add(it.getString(0) to it.getString(1))
            }
        }
        return list
    }

    fun createNote(title: String, content: String) {
        val cv = ContentValues().apply {
            put("title", title)
            put("content", content)
            put("created_at", System.currentTimeMillis())
        }
        writableDatabase.insert("notes", null, cv)
    }

    fun listNotes(): List<Pair<String, String>> {
        val list = mutableListOf<Pair<String, String>>()
        readableDatabase.rawQuery(
            "SELECT title, content FROM notes ORDER BY created_at DESC LIMIT 30",
            null
        ).use {
            while (it.moveToNext()) {
                list.add(it.getString(0) to it.getString(1))
            }
        }
        return list
    }
}
