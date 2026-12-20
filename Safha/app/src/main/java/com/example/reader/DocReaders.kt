package com.example.reader

import android.content.Context
import android.net.Uri
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.util.zip.ZipInputStream

/** Helpers that turn a TXT or DOCX file into plain text. */
object DocReaders {

    /** Reads a plain text file. */
    fun readTxt(context: Context, uri: Uri): String {
        val stream = context.contentResolver.openInputStream(uri) ?: return ""
        return stream.use { it.readBytes().toString(Charsets.UTF_8) }
    }

    /**
     * A .docx file is really a zip file. The words are inside "word/document.xml".
     * We walk through that XML and collect the text:
     *   <w:p> = paragraph, <w:t> = a piece of text, <w:tab> = tab, <w:br> = line break
     */
    fun readDocx(context: Context, uri: Uri): String {
        val stream = context.contentResolver.openInputStream(uri) ?: return ""
        val result = StringBuilder()

        ZipInputStream(stream).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    val parser = Xml.newPullParser()
                    parser.setInput(zip, "UTF-8")
                    var inText = false
                    var event = parser.eventType
                    while (event != XmlPullParser.END_DOCUMENT) {
                        if (event == XmlPullParser.START_TAG) {
                            when (parser.name) {
                                "t" -> inText = true
                                "tab" -> result.append("    ")
                                "br" -> result.append("\n")
                            }
                        } else if (event == XmlPullParser.TEXT) {
                            if (inText) result.append(parser.text)
                        } else if (event == XmlPullParser.END_TAG) {
                            when (parser.name) {
                                "t" -> inText = false
                                "p" -> result.append("\n\n") // end of paragraph
                            }
                        }
                        event = parser.next()
                    }
                    break
                }
                entry = zip.nextEntry
            }
        }
        return result.toString().trim()
    }
}
