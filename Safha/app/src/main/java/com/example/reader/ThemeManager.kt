package com.example.reader

import android.app.Activity

/**
 * The theme list lives here; the colours themselves live in res/values/themes.xml.
 *
 * Adding a theme is three small steps:
 *   1. copy a <style> block in themes.xml and change its colours
 *   2. add one line to the list below
 *   3. done - the Settings screen draws its row from the same list
 */
object ThemeManager {

    /** One theme: the name you see, the style to apply, and the colours it uses. */
    data class Theme(
        val name: String,   // shown in Settings, also what we save on the phone
        val style: Int,     // the style from themes.xml
        val bar: Int,       // top bar colour
        val page: Int,      // the page you read on
        val card: Int,      // cards and list rows
        val text: Int,      // main text colour
        val accent: Int     // buttons, icons, small labels
    )

    // Each theme is its own palette, not a rearrangement of the others, so the four
    // are easy to tell apart. Forest is the original four colours.
    val themes = listOf(
        Theme("Forest", R.style.Theme_Forest,
            R.color.forest, R.color.cream, R.color.sand, R.color.forest, R.color.copper),
        Theme("Night", R.style.Theme_Night,
            R.color.night_bar, R.color.night_page, R.color.night_card, R.color.night_text, R.color.night_accent),
        Theme("Terracotta", R.style.Theme_Terracotta,
            R.color.terra_bar, R.color.terra_page, R.color.terra_card, R.color.terra_text, R.color.terra_accent),
        Theme("Slate", R.style.Theme_Slate,
            R.color.slate_bar, R.color.slate_page, R.color.slate_card, R.color.slate_text, R.color.slate_accent)
    )

    /** Looks a theme up by name. An unknown name (an old setting) gives Forest. */
    fun find(name: String): Theme = themes.firstOrNull { it.name == name } ?: themes[0]

    /**
     * Call this at the very top of onCreate, before setContentView.
     * It reads the saved theme name and puts the matching style on the screen.
     */
    fun apply(activity: Activity, store: Store) {
        activity.setTheme(find(store.getTheme()).style)
    }
}
