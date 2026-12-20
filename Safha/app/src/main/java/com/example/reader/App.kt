package com.example.reader

import android.app.Application
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader

/**
 * Runs once when the app starts.
 *
 * PdfBox needs to load its font tables before it can read a PDF, so we hand it the
 * app's assets here. One line, and it has to happen before any PDF is opened.
 */
class App : Application() {

    override fun onCreate() {
        super.onCreate()
        PDFBoxResourceLoader.init(applicationContext)
    }
}
