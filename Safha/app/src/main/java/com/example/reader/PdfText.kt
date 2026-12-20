package com.example.reader

import android.content.Context
import android.net.Uri
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper

/**
 * Pulls the words out of a PDF.
 *
 * A PDF is one of two things:
 *  - a text PDF: the words are stored inside the file, so we can show them as normal
 *    text and you can select them, just like a DOCX
 *  - a scanned PDF: every page is only a photograph, so there are no words to select
 *
 * This returns whatever text it finds. An empty answer means "this one is pictures",
 * and the reader then draws the pages as images instead.
 */
object PdfText {

    fun extract(context: Context, uri: Uri): String {
        return try {
            val stream = context.contentResolver.openInputStream(uri) ?: return ""
            stream.use {
                val document = PDDocument.load(it)
                try {
                    PDFTextStripper().getText(document)
                } finally {
                    document.close()
                }
            }
        } catch (e: Exception) {
            "" // damaged, password protected or unreadable: fall back to page images
        }
    }
}
