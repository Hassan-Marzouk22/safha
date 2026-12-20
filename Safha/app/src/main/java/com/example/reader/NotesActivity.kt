package com.example.reader

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.widget.BaseAdapter
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import java.text.DateFormat
import java.util.Date

/** Shows all saved notes, grouped by section. */
class NotesActivity : Activity() {

    private lateinit var store: Store
    private lateinit var noteList: ListView
    private lateinit var emptyBox: LinearLayout
    private lateinit var countText: TextView

    // The list holds two kinds of rows: section titles (String) and notes (Note)
    private var rows = listOf<Any>()

    override fun onCreate(savedInstanceState: Bundle?) {
        store = Store(this)
        ThemeManager.apply(this, store)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notes)

        noteList = findViewById(R.id.noteList)
        emptyBox = findViewById(R.id.emptyBox)
        countText = findViewById(R.id.countText)
        findViewById<ImageButton>(R.id.backButton).setOnClickListener { finish() }

        // Long press a note to delete it
        noteList.setOnItemLongClickListener { _, _, position, _ ->
            val row = rows[position]
            if (row is Note) {
                AlertDialog.Builder(this)
                    .setTitle("Delete this note?")
                    .setPositiveButton("Delete") { _, _ ->
                        store.deleteNote(row.id)
                        refresh()
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
            true
        }
        refresh()
    }

    private fun refresh() {
        val notes = store.getNotes()
        val built = mutableListOf<Any>()
        for (section in store.getSections()) {
            built.add(section) // the section title
            built.addAll(notes.filter { it.section == section }.sortedByDescending { it.date })
        }
        rows = built
        noteList.adapter = NoteAdapter()
        emptyBox.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE

        // "3 notes" in the top bar
        val word = if (notes.size == 1) "note" else "notes"
        countText.text = if (notes.isEmpty()) "" else "${notes.size} $word"
    }

    inner class NoteAdapter : BaseAdapter() {
        override fun getCount() = rows.size
        override fun getItem(position: Int) = rows[position]
        override fun getItemId(position: Int) = position.toLong()

        // Two row layouts: 0 = section title, 1 = note
        override fun getViewTypeCount() = 2
        override fun getItemViewType(position: Int) = if (rows[position] is Note) 1 else 0
        override fun isEnabled(position: Int) = rows[position] is Note

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val inflater = LayoutInflater.from(this@NotesActivity)
            val row = rows[position]

            if (row is Note) {
                val isNew = convertView == null
                val view = convertView ?: inflater.inflate(R.layout.item_note, parent, false)
                view.findViewById<TextView>(R.id.noteText).text = row.text
                val date = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(row.date))
                view.findViewById<TextView>(R.id.noteSource).text = row.docName + "  -  " + date
                if (isNew) view.startAnimation(AnimationUtils.loadAnimation(this@NotesActivity, R.anim.slide_up))
                return view
            }

            val view = convertView ?: inflater.inflate(R.layout.item_header, parent, false)
            (view as TextView).text = row as String
            return view
        }
    }
}
