# صفحة (Safha) - Kotlin, Android

Import PDF, DOCX and TXT files, read them, resume where you stopped, select text and
save it as notes in sections, and change the theme whenever you like.

## Run it
1. Install Android Studio (Koala or newer).
2. File > Open, choose the Safha folder. Let Gradle sync (needs internet the first time).
3. Create an emulator (Device Manager) or plug in a phone with USB debugging, then press Run.

## Files to read first, in this order
1. Store.kt - saves documents, reading positions, notes, theme and text size (SharedPreferences + JSON)
2. ThemeManager.kt - the list of themes and which style each one uses
3. MainActivity.kt - the library list, the file picker, opening a document
4. ReaderActivity.kt - the reading screen: text, PDF, resume, selection, save note
5. PdfText.kt - pulls the words out of a PDF (one small class)
6. App.kt - starts PdfBox once, before any PDF is opened
7. NotesActivity.kt - notes grouped by section
8. SettingsActivity.kt - theme picker and text size slider
9. OnboardingActivity.kt - the three welcome pages
10. DocReaders.kt - reads TXT and DOCX

## PDFs: two kinds of file, two ways to read them
Android's own PdfRenderer can only draw a page as a picture, so nothing on it can be
selected. PdfBox can read the real text inside a PDF. So a PDF is opened like this:

- PdfText.extract() runs in the background and asks PdfBox for the words.
- If it finds a real text layer (100 characters or more) the PDF opens as selectable
  text, exactly like a DOCX. Selection, Save note, text size and resume all work.
- If it finds almost nothing, the file is a scan: the pages are pictures. Then the
  reader draws the pages as images, as before.
- A PDF with text also gets a "Pages" button in the top bar, so you can look at the
  real page layout and switch back with "Text". Both views remember their own place.

Try it with the two files in sample-files/: text-based.pdf opens as text,
scanned.pdf opens as page pictures.

## The one library
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
- Apache 2.0 licence, needs Android 4.0+ (this app already asks for 7.0).
- It makes the APK about 10 MB instead of 1 MB. Most of that is Bouncy Castle, which
  PdfBox uses only for password-protected PDFs.
- App.kt calls PDFBoxResourceLoader.init() once. Without that line PdfBox cannot find
  its font tables and crashes, so do not delete it.

## The four themes
| Theme | Top bar | Page | Cards | Accent |
|---|---|---|---|---|
| Forest | #09251C dark green | #F8EADC cream | #F3D2AF sand | #A55704 copper |
| Night | #0B1026 indigo | #131A3A dark indigo | #1E2757 navy | #7C9BFF soft blue |
| Terracotta | #7A2E1E burnt orange | #FDF2E9 ivory | #F6D9C4 peach | #B4431F terracotta |
| Slate | #2F3E46 slate grey | #F1F5F6 cool white | #CFDEE1 light grey | #276B5F teal |

Forest is Mohamed's original four colours and is the default. The other three are
their own palettes, not rearrangements of his, so no two themes look alike. Night
uses the dark Android theme, so dialogs and the spinner go dark with it. Every
palette lives in colors.xml, so you can read a whole theme in one place.

## How the theming works (the only clever bit)
- res/values/attrs.xml declares names like appBar, appSurface, appCard, appText.
- res/values/themes.xml has four themes (Forest, Night, Copper, Sepia). Each one
  fills those names with different palette colours.
- Layouts never name a colour directly, they ask for ?attr/appBar and so on.
- Every Activity calls ThemeManager.apply(this, store) at the top of onCreate.
- Settings saves the theme name and calls recreate(), so the screen repaints.

## Adding your own theme
1. Copy one <style> block in res/values/themes.xml and rename it, for example Theme.Ocean.
2. Change its colours.
3. Add one line to the list in ThemeManager.kt with the same name and colours.

The Settings screen builds its rows from that list, so the new theme appears there
by itself.

## Icons
The in-app icons are eight small vector files in res/drawable: ic_back, ic_forward,
ic_check, ic_add, ic_settings (a cog), ic_file, ic_notes and ic_book.

They are drawn as one set, with the same rules, which is why they look related:
- one 24x24 grid, and nothing closer than 2dp to an edge
- solid shapes only, no hairlines that disappear on a phone screen
- one line thickness (2.4) for the line-shaped icons and one corner radius (1.4) for bars
- every shape centred on the grid, so the icon sits straight in its button
- painted white, then tinted by the layout with android:tint="?attr/appOnBar" (or
  ?attr/appAccent), so they follow the theme
- the cog and the book use fillType="evenOdd" to cut their hole and spine out of
  the solid shape

Buttons that hold an icon are 48dp square with 12dp padding, so the glyph is 24dp
and the tap target is comfortable.

The launcher icon is res/mipmap-anydpi-v26/ic_launcher.xml (the dark green background
plus res/drawable/ic_launcher_foreground.xml, the open book) with PNG copies in
res/mipmap-*/ for older Android versions. The book icon in the app uses the same
silhouette on purpose.

## Notes on behaviour
- TXT/DOCX/text PDF: long-press a word, drag to select, tap "Save note" in the menu.
- Scanned PDF: nothing to select, so use the + button in the top bar to type a note.
- Reading position is saved when you leave the screen, so it survives closing the app.
