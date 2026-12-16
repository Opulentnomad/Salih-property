# Manual test checklist (on a real phone)

These checks **cannot be automated** in the cloud build machine. There is no emulator and no phone there. The owner does them on a real Android phone, version 8.0 or newer.
Tick each box. If something is wrong, write down the step number, the phone model and a screenshot.

## 0. Install
1. Build the APK (`docs/BUILD_AND_RELEASE.md` §3), or use the signed release (§5.4).
2. Connect the phone by USB, with USB debugging on, and run **in the project folder**:
   `adb install -r app/build/outputs/apk/debug/app-debug.apk`
- [ ] The app opens and shows the SANAD name and logo.
- [ ] The app icon on the home screen is the approved symbol, not the Android robot.

## 1. Airplane mode (works offline)
1. Turn on **airplane mode** and turn Wi-Fi off.
2. Open every tab: Home, Library, Search, Verify, Saved and Settings.
- [ ] Nothing asks for the internet and nothing shows a network error.
- [ ] Phone Settings → Apps → SANAD → Permissions says "No permissions requested". There is no internet permission.

## 2. TalkBack (screen reader)
1. Phone Settings → Accessibility → TalkBack → On. Swipe right to move and double-tap to press.
2. Go through: Home → Library → Search (type a word, press Search) → Verify → Saved → Settings → Licences.
- [ ] Every button says what it does, in Arabic. Nothing is announced as only "button" or "unlabelled".
- [ ] Each screen title is announced as a heading. Swipe up then down to jump between headings.
- [ ] Search results are announced with their count.
- [ ] The verification result is read in full, including the note that "no result" does not mean fabricated.

## 3. Large text and display size
1. Phone Settings → Display → Font size → **largest**; Display size → **largest**.
- [ ] No text is cut off in the middle of a word, and nothing goes off the screen.
- [ ] The bottom navigation labels are still readable. They are capped at 130% of normal size and shrink to fit if needed.
- [ ] On Saved, the tab names can be scrolled sideways if they don't fit.

## 4. Rotation and tablet
- [ ] Turn the phone sideways on each tab: nothing is lost and you can scroll.
- [ ] If you have a tablet, repeat steps 1–3 on it.
- [ ] Dark mode (Settings → Display → Dark theme): text is readable everywhere.

## 5. File pickers (Android's own file chooser)
- [ ] Settings → **Back up**: choose a folder → a `.json` file is saved.
- [ ] Settings → **Restore**: choose that file → saved records and notes come back.
- [ ] Settings → Manage data → **Choose a package file**: choose any non-`.sanad` file. It is refused with a clear message, and nothing changes. With no trusted key, every package is refused; that is expected.
- [ ] Press Back in the file chooser without choosing: nothing happens and the app does not crash.

## 6. Share
- [ ] Record screen → Share (when a licensed dataset exists): the phone's share sheet opens with the text and its reference.

## 7. Cold start time
Close the app completely (swipe it away), then run **in a terminal on your computer**:
```bash
adb shell am force-stop com.sanad.hadith
adb shell am start -W -n com.sanad.hadith/.MainActivity
```
- [ ] Write down `TotalTime` (in milliseconds). Run it 3 times. Under ~1500 ms is good for a mid-range phone; the debug build is slower than release.

## 8. Release build
Repeat steps 0, 1 and 7 with the **signed release** APK (`app-release.apk`). R8 shrinks the release build, so this is the best check that nothing was removed by mistake.
- [ ] It opens, every tab works and the Licences screen shows the texts.

## 9. Update without losing data
- [ ] Save a record and write a note, then install a newer build over the old one with `adb install -r`. Saved records and notes are still there.
