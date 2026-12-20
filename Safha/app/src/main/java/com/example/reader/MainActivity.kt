package com.example.reader

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast

/** The home screen: your list of imported documents. */
class MainActivity : Activity() {

    private lateinit var store: Store
    private lateinit var docList: ListView
    private lateinit var emptyBox: LinearLayout
    private var docs = mutableListOf<Doc>()

    private val pickRequestCode = 1

    // The theme this screen was built with, so we notice a change in Settings
    private var shownTheme = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        store = Store(this)
        ThemeManager.apply(this, store)
        super.onCreate(savedInstanceState)

        // First time in the app? Show the welcome screens, then come back here.
        if (!store.isOnboardingDone()) {
            startActivity(Intent(this, OnboardingActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
            return
        }

        setContentView(R.layout.activity_main)
        shownTheme = store.getTheme()

        docList = findViewById(R.id.docList)
        emptyBox = findViewById(R.id.emptyBox)

        findViewById<Button>(R.id.importButton).setOnClickListener { pickFile() }
        findViewById<ImageButton>(R.id.notesButton).setOnClickListener {
            startActivity(Intent(this, NotesActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        findViewById<ImageButton>(R.id.settingsButton).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }

        // Tap a document to read it
        docList.setOnItemClickListener { _, _, position, _ -> openDoc(docs[position]) }

        // Long press a document to remove it from the library
        docList.setOnItemLongClickListener { _, _, position, _ ->
            val doc = docs[position]
            AlertDialog.Builder(this)
                .setTitle("Remove from library?")
                .setMessage(doc.name + "\n\nThe file itself stays on your phone. Your notes are kept.")
                .setPositiveButton("Remove") { _, _ ->
                    store.removeDoc(doc.uri)
                    refreshList()
                }
                .setNegativeButton("Cancel", null)
                .show()
            true
        }
    }

    // Runs every time we come back to this screen, so the progress is always up to date
    override fun onResume() {
        super.onResume()

        // If the theme was changed in Settings, rebuild this screen in the new colours
        if (shownTheme != store.getTheme()) {
            shownTheme = store.getTheme()
            recreate()
            return
        }
        refreshList()
    }

    private fun refreshList() {
        docs = store.getDocs()
        docList.adapter = DocAdapter()
        emptyBox.visibility = if (docs.isEmpty()) View.VISIBLE else View.GONE
    }

    /** Opens the system file picker (no storage permission needed). */
    private fun pickFile() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT)
        intent.addCategory(Intent.CATEGORY_OPENABLE)
        intent.type = "*/*"
        intent.putExtra(
            Intent.EXTRA_MIME_TYPES,
            arrayOf(
                "application/pdf",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "text/plain"
            )
        )
        startActivityForResult(intent, pickRequestCode)
    }

    // Called when the user picked a file
    @Deprecated("Simple and beginner friendly, still works fine")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != pickRequestCode || resultCode != RESULT_OK) return
        val uri = data?.data ?: return

        // Ask Android to let us open this file again later, after the app restarts
        contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)

        val name = getFileName(uri)
        val lower = name.lowercase()
        val type = when {
            lower.endsWith(".pdf") -> "pdf"
            lower.endsWith(".docx") -> "docx"
            lower.endsWith(".txt") -> "txt"
            else -> {
                Toast.makeText(this, "Please pick a PDF, DOCX or TXT file", Toast.LENGTH_LONG).show()
                return
            }
        }

        val doc = store.addDoc(
            Doc(uri = uri.toString(), name = name, type = type, lastOpened = System.currentTimeMillis())
        )
        openDoc(doc)
    }

    private fun getFileName(uri: Uri): String {
        contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (column >= 0 && cursor.moveToFirst()) return cursor.getString(column)
        }
        return uri.lastPathSegment ?: "Document"
    }

    private fun openDoc(doc: Doc) {
        val intent = Intent(this, ReaderActivity::class.java)
        intent.putExtra("uri", doc.uri)
        startActivity(intent)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    /**
     * Describes progress, for example "PDF - 42% read" or "PDF - page 3 of 12".
     * A PDF can be read as text (percent) or as page pictures (page number),
     * so we look at which way it was last opened.
     */
    private fun describe(doc: Doc): String {
        val kind = doc.type.uppercase()

        if (doc.type == "pdf" && doc.mode == "pages") {
            if (doc.pages == 0) return "$kind - not started"
            return "$kind - page ${doc.page + 1} of ${doc.pages}  (tap to continue)"
        }

        if (doc.total == 0 || doc.position == 0) return "$kind - not started"
        val percent = doc.position * 100 / doc.total
        return "$kind - $percent% read  (tap to continue)"
    }

    /** Fills each row of the list with a document. */
    inner class DocAdapter : BaseAdapter() {
        override fun getCount() = docs.size
        override fun getItem(position: Int) = docs[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val isNew = convertView == null
            val view = convertView
                ?: LayoutInflater.from(this@MainActivity).inflate(R.layout.item_doc, parent, false)
            view.findViewById<TextView>(R.id.docName).text = docs[position].name
            view.findViewById<TextView>(R.id.docInfo).text = describe(docs[position])

            // New rows slide up as you scroll. Small thing, makes the list feel alive.
            if (isNew) view.startAnimation(AnimationUtils.loadAnimation(this@MainActivity, R.anim.slide_up))
            return view
        }
    }
}
