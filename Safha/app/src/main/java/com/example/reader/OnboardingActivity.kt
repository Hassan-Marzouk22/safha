package com.example.reader

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ViewFlipper

/** Three short welcome pages, shown once when the app is opened for the first time. */
class OnboardingActivity : Activity() {

    private lateinit var store: Store
    private lateinit var flipper: ViewFlipper
    private lateinit var dots: LinearLayout
    private lateinit var nextButton: Button

    private var page = 0

    // Colours read from the current theme, used for the little dots
    private var accentColor = Color.GRAY
    private var cardColor = Color.LTGRAY

    override fun onCreate(savedInstanceState: Bundle?) {
        store = Store(this)
        ThemeManager.apply(this, store)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)

        readThemeColors()

        flipper = findViewById(R.id.flipper)
        dots = findViewById(R.id.dots)
        nextButton = findViewById(R.id.nextButton)

        nextButton.setOnClickListener {
            if (page == flipper.childCount - 1) {
                finishOnboarding()
            } else {
                showPage(page + 1)
            }
        }
        findViewById<Button>(R.id.skipButton).setOnClickListener { finishOnboarding() }

        showPage(0)
    }

    /** Reads two colours from the active theme, so the dots match it. */
    private fun readThemeColors() {
        val values = obtainStyledAttributes(intArrayOf(R.attr.appAccent, R.attr.appCard))
        accentColor = values.getColor(0, Color.GRAY)
        cardColor = values.getColor(1, Color.LTGRAY)
        values.recycle()
    }

    /** Shows one page and moves the filled dot. */
    private fun showPage(number: Int) {
        page = number
        flipper.displayedChild = number

        // Redraw the dots: the current page is accent coloured, the others are pale
        dots.removeAllViews()
        for (i in 0 until flipper.childCount) {
            dots.addView(makeDot(i == number))
        }

        // The last page says "Start reading" instead of "Next"
        nextButton.text = if (number == flipper.childCount - 1) "Start reading" else "Next"
    }

    /** One small round dot. */
    private fun makeDot(active: Boolean): View {
        val dot = View(this)
        val size = dp(8)
        val params = LinearLayout.LayoutParams(size, size)
        params.marginEnd = dp(6)
        dot.layoutParams = params

        val circle = GradientDrawable()
        circle.shape = GradientDrawable.OVAL
        circle.setColor(if (active) accentColor else cardColor)
        dot.background = circle
        return dot
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun finishOnboarding() {
        store.setOnboardingDone(true)
        startActivity(Intent(this, MainActivity::class.java))
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }
}
