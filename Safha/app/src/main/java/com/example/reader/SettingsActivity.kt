package com.example.reader

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

/** Settings: pick a theme and a text size. */
class SettingsActivity : Activity() {

    private lateinit var store: Store
    private lateinit var themeList: LinearLayout
    private lateinit var previewText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        store = Store(this)
        ThemeManager.apply(this, store)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        themeList = findViewById(R.id.themeList)
        previewText = findViewById(R.id.previewText)

        findViewById<ImageButton>(R.id.backButton).setOnClickListener { finish() }

        buildThemeList()
        setUpTextSize()

        // Forget that the welcome screens were seen, so they show again next launch
        findViewById<Button>(R.id.onboardingButton).setOnClickListener {
            store.setOnboardingDone(false)
            Toast.makeText(this, "The welcome screens will show next time you open the app", Toast.LENGTH_LONG).show()
        }
    }

    /**
     * One row per theme. Each row is painted in its own theme's colours, so the list
     * looks like four small screens instead of four identical lines.
     */
    private fun buildThemeList() {
        themeList.removeAllViews()
        val current = store.getTheme()

        for (theme in ThemeManager.themes) {
            val row = LayoutInflater.from(this).inflate(R.layout.item_theme, themeList, false)

            // paint the row with this theme's own page colour, and the name in its text colour
            row.setBackgroundColor(getColor(theme.page))
            val name = row.findViewById<TextView>(R.id.themeName)
            name.text = theme.name
            name.setTextColor(getColor(theme.text))

            // three chips: the bar, the cards, the accent
            val swatches = row.findViewById<LinearLayout>(R.id.swatches)
            paintChip(swatches.getChildAt(0), getColor(theme.bar), getColor(theme.text))
            paintChip(swatches.getChildAt(1), getColor(theme.card), getColor(theme.text))
            paintChip(swatches.getChildAt(2), getColor(theme.accent), getColor(theme.text))

            // a tick next to the theme that is in use right now
            val check = row.findViewById<ImageView>(R.id.themeCheck)
            check.visibility = if (theme.name == current) View.VISIBLE else View.INVISIBLE
            check.setColorFilter(getColor(theme.accent))

            row.setOnClickListener {
                store.saveTheme(theme.name)
                recreate() // rebuild this screen with the new colours
            }

            themeList.addView(row)
        }
    }

    /** Gives one little square a colour and a hairline edge so it shows on any background. */
    private fun paintChip(view: View, color: Int, edge: Int) {
        val shape = GradientDrawable()
        shape.shape = GradientDrawable.RECTANGLE
        shape.cornerRadius = 4f * resources.displayMetrics.density
        shape.setColor(color)
        shape.setStroke(1, Color.argb(60, Color.red(edge), Color.green(edge), Color.blue(edge)))
        view.background = shape
    }

    /** A slider from 12sp to 34sp, with a live preview above it. */
    private fun setUpTextSize() {
        val slider = findViewById<SeekBar>(R.id.sizeSlider)
        slider.max = 22 // 0 means 12sp, 22 means 34sp
        slider.progress = (store.getFontSize() - 12f).toInt().coerceIn(0, 22)
        previewText.textSize = store.getFontSize()

        slider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, value: Int, fromUser: Boolean) {
                val size = 12f + value
                previewText.textSize = size
                store.saveFontSize(size)
            }

            override fun onStartTrackingTouch(bar: SeekBar?) {}

            override fun onStopTrackingTouch(bar: SeekBar?) {}
        })
    }
}
