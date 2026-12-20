package com.example.reader

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** A document the user imported. */
data class Doc(
    val uri: String,          // where the file is (given by the system file picker)
    val name: String,         // file name shown in the list
    val type: String,         // "pdf", "docx" or "txt"
    var position: Int = 0,    // character offset where reading stopped (TXT, DOCX, text PDF)
    var total: Int = 0,       // number of characters in the document
    var page: Int = 0,        // PDF page view only: which page
    var pages: Int = 0,       // PDF page view only: how many pages
    var mode: String = "",    // PDF only: "text" or "pages", whichever was used last
    var lastOpened: Long = 0L // used to sort the list, newest first
)

/** A saved note. */
data class Note(
    val id: Long,
    val text: String,
    val section: String,   // the section (folder) the note lives in
    val docName: String,   // the document it came from
    val date: Long
)

/**
 * Saves everything in SharedPreferences (a small key/value file on the phone).
 * Documents and notes are stored as JSON text. Easy to read, no database needed.
 */
class Store(context: Context) {

    private val prefs = context.getSharedPreferences("reader", Context.MODE_PRIVATE)

    // ---------- Documents ----------

    fun getDocs(): MutableList<Doc> {
        val list = mutableListOf<Doc>()
        val array = JSONArray(prefs.getString("docs", "[]"))
        for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            list.add(
                Doc(
                    uri = o.getString("uri"),
                    name = o.getString("name"),
                    type = o.getString("type"),
                    position = o.optInt("position", 0),
                    total = o.optInt("total", 0),
                    page = o.optInt("page", 0),
                    pages = o.optInt("pages", 0),
                    mode = o.optString("mode", ""),
                    lastOpened = o.optLong("lastOpened", 0L)
                )
            )
        }
        return list.sortedByDescending { it.lastOpened }.toMutableList()
    }

    private fun saveDocs(docs: List<Doc>) {
        val array = JSONArray()
        for (d in docs) {
            val o = JSONObject()
            o.put("uri", d.uri)
            o.put("name", d.name)
            o.put("type", d.type)
            o.put("position", d.position)
            o.put("total", d.total)
            o.put("page", d.page)
            o.put("pages", d.pages)
            o.put("mode", d.mode)
            o.put("lastOpened", d.lastOpened)
            array.put(o)
        }
        prefs.edit().putString("docs", array.toString()).apply()
    }

    fun findDoc(uri: String): Doc? = getDocs().firstOrNull { it.uri == uri }

    /** Adds a document, or returns the existing one if it was imported before. */
    fun addDoc(doc: Doc): Doc {
        val docs = getDocs()
        val existing = docs.firstOrNull { it.uri == doc.uri }
        if (existing != null) return existing
        docs.add(doc)
        saveDocs(docs)
        return doc
    }

    fun removeDoc(uri: String) {
        saveDocs(getDocs().filter { it.uri != uri })
    }

    /** Remembers where the user stopped reading, for every kind of document. */
    fun saveProgress(uri: String, position: Int, total: Int, page: Int, pages: Int, mode: String) {
        val docs = getDocs()
        val doc = docs.firstOrNull { it.uri == uri } ?: return
        doc.position = position
        doc.total = total
        doc.page = page
        doc.pages = pages
        doc.mode = mode
        doc.lastOpened = System.currentTimeMillis()
        saveDocs(docs)
    }

    // ---------- Notes ----------

    fun getNotes(): MutableList<Note> {
        val list = mutableListOf<Note>()
        val array = JSONArray(prefs.getString("notes", "[]"))
        for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            list.add(
                Note(
                    o.getLong("id"), o.getString("text"), o.getString("section"),
                    o.getString("docName"), o.getLong("date")
                )
            )
        }
        return list
    }

    private fun saveNotes(notes: List<Note>) {
        val array = JSONArray()
        for (n in notes) {
            val o = JSONObject()
            o.put("id", n.id)
            o.put("text", n.text)
            o.put("section", n.section)
            o.put("docName", n.docName)
            o.put("date", n.date)
            array.put(o)
        }
        prefs.edit().putString("notes", array.toString()).apply()
    }

    fun addNote(text: String, section: String, docName: String) {
        val notes = getNotes()
        val now = System.currentTimeMillis()
        notes.add(Note(now, text, section, docName, now))
        saveNotes(notes)
    }

    fun deleteNote(id: Long) {
        saveNotes(getNotes().filter { it.id != id })
    }

    /** All section names that already exist, sorted A to Z. */
    fun getSections(): List<String> =
        getNotes().map { it.section }.distinct().sortedBy { it.lowercase() }

    // ---------- Settings ----------

    fun getFontSize(): Float = prefs.getFloat("fontSize", 18f)

    fun saveFontSize(size: Float) {
        prefs.edit().putFloat("fontSize", size).apply()
    }

    /** The name of the theme, for example "Forest". */
    fun getTheme(): String = prefs.getString("theme", "Forest") ?: "Forest"

    fun saveTheme(name: String) {
        prefs.edit().putString("theme", name).apply()
    }

    /** True once the welcome screens have been seen. */
    fun isOnboardingDone(): Boolean = prefs.getBoolean("onboardingDone", false)

    fun setOnboardingDone(done: Boolean) {
        prefs.edit().putBoolean("onboardingDone", done).apply()
    }
}
