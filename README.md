# SnapSort 2.0

SnapSort indexes screenshots on Android 10 and newer. It keeps descriptions, recognized text, QR content, favorites and notes in a local Room database. The packaged app has no internet permission. Sharing, opening a link and creating a calendar entry hand selected information to another app.

## Get started

Install the signed sideload APK and grant access to the images you want indexed. Open SnapSort to let the first scan finish. Existing databases upgrade in place. Indexing time depends on library size. Opening the app catches up on new screenshots.

- **Appearance** — The moon and sun buttons switch between the light desk and dark gallery. Settings also offers the device theme. The dark Home has a Favorites pill, a settings gear and a Review tab.
- **Search** — Try “my flight to Goa”, “payments last week”, “favorite tickets” or “red shoes”. Search combines words, aliases, numbers, local date windows, colors, categories, notes, collection names, visual labels and QR content. Week boundaries use Monday. The Date menu supports inclusive custom ranges.
- **Library** — Long press a thumbnail or tap Select. Use the folder button to create or update a collection, the star to change favorites and Categorize to file a batch. Removing the last member removes the collection. Collections never move files.
- **Viewer** — Tap to hide controls. Pinch, pan or double-tap to zoom. Open Details & text for notes, category changes, collections, similar images and the Overview and Extracted text tabs. Select a passage or copy and share all recognized text.
- **Cleanup** — Clean up lists extra files with the same SHA-256 digest. It protects edited items, favorites, collection members and reminders. On Android 11 and newer it verifies another copy before requesting system confirmation for up to 200 items. Android 10 opens one selected file in the gallery for manual cleanup.
- **Reminders** — Choose a date and time, then allow notifications. A detected date can prefill the picker. Android may delay WorkManager notifications. Calendar events open as drafts in a compatible calendar app. Check the date, title and time before saving.
- **Filing rules** — In Overview, save a phrase and category. The longest matching phrase wins for future scans. Manual classifications take priority. Tap an existing rule to remove it.

## Recognition and limits

Bundled ML Kit models recognize Latin and Devanagari scripts, QR codes and general image labels. Check extracted amounts, references, contact details and links before using them. The app never calls, pays, sends messages or opens QR links automatically.

Summaries select important lines from OCR. Search parses common English phrases locally. Similarity ranks sampled image colors and layout with a bonus for shared ML labels. These methods can miss paraphrases, misread images or rank unrelated screenshots together. Only exact file hashes drive cleanup.

Clear Local Index permanently removes local metadata, rules and reminders. It leaves original screenshots alone. Removing media access does not erase previously indexed text. Clearing the index or uninstalling drops those local records.

## Build

Use SDK 35 and the Gradle wrapper with JDK 25. On Windows set ANDROID_HOME to the SDK path.

```powershell
.\gradlew.bat app:assembleSideload app:testDebugUnitTest app:lintDebug
```

The non-debuggable APK appears at `app/build/outputs/apk/sideload/app-sideload.apk`. The sideload variant uses the local Android development signing key for upgrade compatibility. Keep that key private and backed up for updates. Store distribution requires an appropriate release key and separate publication checks.

Fraunces and Karla are bundled under the SIL Open Font License. License files are in `app/src/main/assets/licenses`.
