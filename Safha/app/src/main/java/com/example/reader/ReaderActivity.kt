package com.example.reader

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.text.InputType
import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.widget.AbsListView
import android.widget.ArrayAdapter
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast

/**
 * The reading screen.
 *
 * TXT and DOCX are always shown as selectable text.
 * A PDF has two possible faces:
 *  - text PDF: we pull the words out and show them as selectable text, so notes work
 *  - scanned PDF (only pictures): we draw the pages as images instead
 * The "Pages" / "Text" button in the top bar lets you switch for a PDF that has both.
 */
class ReaderActivity : Activity() {

    private lateinit var store: Store
    private lateinit var doc: Doc

    private lateinit var subtitleText: TextView
    private lateinit var statusText: TextView
    private lateinit var loadingText: TextView
    private lateinit var textScroll: ScrollView
    private lateinit var readerText: TextView
    private lateinit var pdfList: ListView
    private lateinit var progressBar: ProgressBar
    private lateinit var modeButton: Button

    private var fontSize = 18f

    // PDF only
    private var pdfRenderer: PdfRenderer? = null
    private var pdfFile: ParcelFileDescriptor? = null
    private var pageCount = 0
    private var pdfText = ""          // the words we pulled out of the PDF
    private var textFound = false     // true if the file holds any words at all
    private var enoughText = false    // true if there is enough of them to read as a document
    private var showingPages = false  // true while the page images are on screen

    // Only save the position once the document has really finished loading
    private var loaded = false

    override fun onCreate(savedInstanceState: Bundle?) {
        store = Store(this)
        ThemeManager.apply(this, store)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_reader)

        val uriText = intent.getStringExtra("uri")
        val found = if (uriText == null) null else store.findDoc(uriText)
        if (found == null) {
            finish()
            return
        }
        doc = found

        subtitleText = findViewById(R.id.subtitleText)
        statusText = findViewById(R.id.statusText)
        loadingText = findViewById(R.id.loadingText)
        textScroll = findViewById(R.id.textScroll)
        readerText = findViewById(R.id.readerText)
        pdfList = findViewById(R.id.pdfList)
        progressBar = findViewById(R.id.progressBar)
        modeButton = findViewById(R.id.modeButton)
        subtitleText.text = doc.name

        fontSize = store.getFontSize()
        readerText.textSize = fontSize

        findViewById<ImageButton>(R.id.backButton).setOnClickListener { finish() }
        findViewById<Button>(R.id.smallerButton).setOnClickListener { changeFontSize(-2f) }
        findViewById<Button>(R.id.biggerButton).setOnClickListener { changeFontSize(2f) }

        // The note button lets you type a note yourself
        findViewById<ImageButton>(R.id.noteButton).setOnClickListener { showSaveNoteDialog("") }

        // Switch a PDF between the words and the page pictures
        modeButton.setOnClickListener { togglePdfMode() }

        // Selecting text: add a "Save note" button to the menu that appears
        readerText.customSelectionActionModeCallback = object : ActionMode.Callback {
            override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean {
                menu.add(0, 1001, 0, "Save note")
                return true
            }

            override fun onPrepareActionMode(mode: ActionMode, menu: Menu) = false

            override fun onActionItemClicked(mode: ActionMode, item: MenuItem): Boolean {
                if (item.itemId == 1001) {
                    val start = readerText.selectionStart.coerceAtMost(readerText.selectionEnd)
                    val end = readerText.selectionStart.coerceAtLeast(readerText.selectionEnd)
                    val selected = readerText.text.substring(start, end).trim()
                    mode.finish()
                    showSaveNoteDialog(selected)
                    return true
                }
                return false
            }

            override fun onDestroyActionMode(mode: ActionMode) {}
        }

        if (doc.type == "pdf") openPdf() else openTextDocument()
    }

    // ---------- TXT and DOCX ----------

    private fun openTextDocument() {
        textScroll.visibility = View.VISIBLE
        pdfList.visibility = View.GONE

        // Load in a background thread so the screen does not freeze on big files
        Thread {
            val uri = Uri.parse(doc.uri)
            val text = try {
                if (doc.type == "docx") DocReaders.readDocx(this, uri) else DocReaders.readTxt(this, uri)
            } catch (e: Exception) {
                "Could not open this file:\n" + e.message
            }

            runOnUiThread {
                showText(text)
                loadingText.visibility = View.GONE
                updateTextStatus()

                // Wait until the text has been laid out, then jump to where we stopped
                textScroll.post {
                    if (doc.position > 0) scrollTextTo(doc.position)
                    loaded = true
                }

                // Update the progress line while scrolling
                textScroll.setOnScrollChangeListener { _, _, _, _, _ -> updateTextStatus() }
            }
        }.start()
    }

    /** Puts text on the screen and makes it scrollable and selectable. */
    private fun showText(text: String) {
        readerText.textSize = fontSize
        readerText.text = if (text.isBlank()) "(This document has no text)" else text
        readerText.startAnimation(AnimationUtils.loadAnimation(this, R.anim.fade_in))
        textScroll.visibility = View.VISIBLE
    }

    /** Jumps the text view down to a character offset and says so. */
    private fun scrollTextTo(offset: Int) {
        val layout = readerText.layout ?: return
        val safe = offset.coerceIn(0, readerText.text.length)
        val line = layout.getLineForOffset(safe)
        textScroll.scrollTo(0, layout.getLineTop(line) + readerText.paddingTop)
        Toast.makeText(this, "Continuing where you left off", Toast.LENGTH_SHORT).show()
    }

    /** Which character is at the top of the screen right now? That is our reading position. */
    private fun currentTextOffset(): Int {
        val layout = readerText.layout ?: return 0
        val y = (textScroll.scrollY - readerText.paddingTop).coerceAtLeast(0)
        val line = layout.getLineForVertical(y)
        return layout.getLineStart(line)
    }

    private fun updateTextStatus() {
        val total = readerText.text.length
        val percent = if (total == 0) 0 else currentTextOffset() * 100 / total
        statusText.text = "$percent% read"
        progressBar.progress = percent
    }

    private fun changeFontSize(change: Float) {
        // Remember the position first, because changing the size changes the layout
        val offset = currentTextOffset()
        fontSize = (fontSize + change).coerceIn(12f, 34f)
        store.saveFontSize(fontSize)
        readerText.textSize = fontSize

        if (!showingPages) {
            textScroll.post {
                val layout = readerText.layout ?: return@post
                textScroll.scrollTo(0, layout.getLineTop(layout.getLineForOffset(offset)) + readerText.paddingTop)
            }
        }
    }

    // ---------- PDF ----------

    /** Starts a PDF: first we ask PdfBox for the words inside it. */
    private fun openPdf() {
        loadingText.visibility = View.VISIBLE
        loadingText.text = "Opening..."

        Thread {
            val text = PdfText.extract(this, Uri.parse(doc.uri))
            runOnUiThread {
                pdfText = text
                textFound = text.isNotBlank()
                // A scanned PDF sometimes has a few words (a page number, a stamp).
                // 100 characters is a simple dividing line: below that we assume the
                // pages are pictures and show them as images instead.
                enoughText = text.trim().length >= 100

                // A text PDF opens as selectable text, unless it was last read as pages.
                if (enoughText && doc.mode != "pages") showPdfText() else showPdfPages()
            }
        }.start()
    }

    /** A PDF shown as selectable text, the same way a DOCX is shown. */
    private fun showPdfText() {
        showingPages = false
        closePdfRenderer()
        pdfList.adapter = null
        pdfList.visibility = View.GONE
        loadingText.visibility = View.GONE

        // Text size only makes sense in this view
        findViewById<View>(R.id.smallerButton).visibility = View.VISIBLE
        findViewById<View>(R.id.biggerButton).visibility = View.VISIBLE

        // Offer the page pictures only when there is something to switch to
        modeButton.visibility = if (textFound) View.VISIBLE else View.GONE
        modeButton.text = "Pages"

        showText(pdfText)
        updateTextStatus()

        textScroll.post {
            if (doc.position > 0) scrollTextTo(doc.position)
            loaded = true
        }
        textScroll.setOnScrollChangeListener { _, _, _, _, _ -> updateTextStatus() }
    }

    /** A PDF shown as page pictures (used for scanned PDFs, or when you tap "Pages"). */
    private fun showPdfPages() {
        showingPages = true
        textScroll.visibility = View.GONE
        pdfList.visibility = View.VISIBLE
        findViewById<View>(R.id.smallerButton).visibility = View.GONE
        findViewById<View>(R.id.biggerButton).visibility = View.GONE

        modeButton.visibility = if (textFound) View.VISIBLE else View.GONE
        modeButton.text = "Text"

        try {
            val file = contentResolver.openFileDescriptor(Uri.parse(doc.uri), "r")!!
            pdfFile = file
            val renderer = PdfRenderer(file)
            pdfRenderer = renderer
            pageCount = renderer.pageCount
        } catch (e: Exception) {
            loadingText.text = "Could not open this PDF:\n" + e.message
            loadingText.visibility = View.VISIBLE
            return
        }

        loadingText.visibility = View.GONE
        pdfList.adapter = PdfAdapter()

        // Jump to the page where we stopped
        if (doc.page in 1 until pageCount) {
            pdfList.setSelection(doc.page)
            Toast.makeText(this, "Continuing at page ${doc.page + 1}", Toast.LENGTH_SHORT).show()
        }
        updatePdfStatus()
        loaded = true

        pdfList.setOnScrollListener(object : AbsListView.OnScrollListener {
            override fun onScrollStateChanged(view: AbsListView?, scrollState: Int) {}
            override fun onScroll(view: AbsListView?, first: Int, visible: Int, total: Int) {
                updatePdfStatus()
            }
        })
    }

    /** The Pages / Text button. We remember where we were before switching. */
    private fun togglePdfMode() {
        if (showingPages) {
            doc.page = pdfList.firstVisiblePosition // keep the page for next time
            showPdfText()
        } else {
            doc.position = currentTextOffset()      // keep the words position for next time
            showPdfPages()
        }
    }

    private fun closePdfRenderer() {
        pdfRenderer?.close()
        pdfRenderer = null
        pdfFile?.close()
        pdfFile = null
        pageCount = 0
    }

    private fun updatePdfStatus() {
        if (pageCount == 0) return
        val current = pdfList.firstVisiblePosition + 1
        statusText.text = "Page $current of $pageCount"
        progressBar.progress = current * 100 / pageCount
    }

    /** Draws one image per PDF page. */
    inner class PdfAdapter : BaseAdapter() {
        override fun getCount() = pageCount
        override fun getItem(position: Int) = position
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val imageView = (convertView as? ImageView) ?: ImageView(this@ReaderActivity).apply {
                layoutParams = AbsListView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                )
                adjustViewBounds = true
            }

            val renderer = pdfRenderer ?: return imageView
            val page = renderer.openPage(position)
            // Make the image as wide as the screen, keeping the page shape
            val width = resources.displayMetrics.widthPixels
            val height = width * page.height / page.width
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            page.close()

            imageView.setImageBitmap(bitmap)
            return imageView
        }
    }

    // ---------- Notes ----------

    /**
     * Shows a dialog to save a note. You can edit the text, then pick an existing
     * section or type a new section name.
     */
    private fun showSaveNoteDialog(startText: String) {
        val sections = store.getSections()

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(48, 24, 48, 0)

        val noteInput = EditText(this)
        noteInput.hint = "Note text"
        noteInput.setText(startText)
        noteInput.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        noteInput.minLines = 3
        noteInput.maxLines = 8
        layout.addView(noteInput)

        var spinner: Spinner? = null
        if (sections.isNotEmpty()) {
            val label = TextView(this)
            label.text = "Save in section:"
            label.setPadding(0, 24, 0, 0)
            layout.addView(label)

            spinner = Spinner(this)
            spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, sections)
            layout.addView(spinner)
        }

        val newSection = EditText(this)
        newSection.hint = if (sections.isEmpty()) "Section name (for example: Ideas)" else "Or type a new section name"
        newSection.setSingleLine()
        layout.addView(newSection)

        AlertDialog.Builder(this)
            .setTitle("Save note")
            .setView(layout)
            .setPositiveButton("Save") { _, _ ->
                val text = noteInput.text.toString().trim()
                if (text.isEmpty()) {
                    Toast.makeText(this, "The note is empty", Toast.LENGTH_SHORT).show()
                } else {
                    var section = newSection.text.toString().trim()
                    if (section.isEmpty() && spinner != null) section = spinner.selectedItem as String
                    if (section.isEmpty()) section = "General"
                    store.addNote(text, section, doc.name)
                    Toast.makeText(this, "Saved in \"$section\"", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ---------- Saving the reading position ----------

    // onPause runs when you leave the screen or close the app, so we save here
    override fun onPause() {
        super.onPause()
        if (!loaded) return

        if (doc.type == "pdf" && showingPages) {
            // remember the page, and keep the text offset we already had
            store.saveProgress(doc.uri, doc.position, doc.total, pdfList.firstVisiblePosition, pageCount, "pages")
        } else if (doc.type == "pdf") {
            store.saveProgress(doc.uri, currentTextOffset(), readerText.text.length, doc.page, pageCount, "text")
        } else {
            store.saveProgress(doc.uri, currentTextOffset(), readerText.text.length, 0, 0, "")
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        closePdfRenderer()
    }
}
