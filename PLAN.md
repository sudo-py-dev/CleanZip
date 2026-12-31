# CleanZip plan
A free archive app for Android that opens, extracts and makes archives with WinRAR's tools, in a clear, moving interface.
**Must work perfectly:** opening and extracting, without ever losing or damaging a file.
**Will not do:** make or change `.rar` files, add RAR recovery records or repair RAR (license), make `.exe` archives, show ads, send files anywhere.

## One use, from start to end
You open CleanZip and see the folder Download, like in WinRAR. You tap Trip.rar. The row turns cobalt and opens in its place: the list parts, and its photos and files slide out. You tap two files, or none. You press "Extract all". Each file gets its check mark while the button fills evenly and says Stop. The archive closes, and the new folder Trip lands above it in green. You press "Open Trip".

## When this happens, the app does that
| When | Then | Test |
|---|---|---|
| Extract is pressed | A new folder with the archive's name, beside it. Hold Extract: choose another place | yes |
| A file with this name exists | Asks Replace, Skip or Keep both, with "the same for all". Work waits, a notification says so | yes |
| Stop at 64% | Finished files stay, the half-written one is removed | yes |
| The phone turns off while compressing | The half-made archive is removed at the next start, originals are untouched | yes |
| Add or delete in a RAR | Offers a ZIP copy. The RAR stays | yes |
| Files are added to an archive | They are chosen in any folder, and go into the folder of the archive that was open. A new file takes the place of one with its name | yes |
| An archive is tested | Every file is read to its end, nothing is written. It says how many are broken | yes |
| An archive is converted | A new one beside it, and the old one stays. One broken file inside, and nothing is made | yes |
| A ZIP is repaired | A new ZIP "Name.fixed.zip" with all that is still whole. It says how many files were too broken | yes |
| Something else changes the archive while it is open | The work ends with a message, and nothing is mixed up | yes |
| An archive is only lent by another app | Info, test and convert work. Add, delete and rename are not shown | yes |
| Several parts are one archive | Rename is not shown, because the parts belong together by their names | yes |
| Delete inside a ZIP or 7z | Asks first, writes a new archive, checks it, then swaps. No undo | yes |
| Five jobs | One after the other, in order | yes |
| The archive is locked | Asks for the password. Remember is off until ticked | yes |
| Saved passwords | Encrypted on the phone, opened with finger, face or the PIN of the phone. Then the archive opens by itself | yes |
| The phone has no lock of its own | Remember is not shown, because everybody could open the passwords | yes |
| A saved password does not fit any more | It asks as always | yes |
| Wrong password, broken or empty archive | A clear message, no half files | yes |
| Too little space | Says how much is missing, before it starts | yes |
| A part of a split archive is missing | Names the missing part | yes |
| A file inside wants to be written outside the folder (`../`) | It is refused, and the message says so | yes |
| A tiny archive that would grow huge | Warns with the real size before it starts | yes |
| No access to all files | "Open one archive" goes through Android's own file picker, and the files come out in Download. Android 11 and newer. Older ones ask for the access in one dialog | yes |
| An archive is opened from another app, or shared to CleanZip | It is shown opened, nothing is extracted yet. A file of the phone opens in its folder | yes |
| The other app only lends it (a chat, a mail) | It is copied to a private place first, with a bar and Stop. It comes out in Download, and then its files are shown | yes |
| The lent archive is closed, or the app starts again | The copy is removed, but never while a job reads it | yes |
| Something is searched | By any part of the name, below this folder or on the whole phone, the nearest first. At most 500, and it says when there are more. A folder or archive is shown in its place | yes |
| Something is searched in an open archive | In all its folders. What is chosen stays chosen | yes |
| A new version is there (GitHub only) | Once a day a sheet from below, with Update, Ignore (until the next one) and Later (a day). It never comes on the first day | yes |
| Android does not allow it to install yet | The sheet says why and opens the switch. Back from it, it goes on by itself | yes |
| The download ends too early, or Stop | Nothing of it stays. Try again, or open it in the browser | yes |
| Theme or language is changed | It is there at once, and nothing that was open is lost | yes |
| Leaving the app while it works | It goes on, with an even bar and Stop in the notification | yes |

## Screens
| Screen | What is on it | Main button |
|---|---|---|
| Folders | Path, files, Search, More; an archive opens in the list | Compress, or Extract all when one is open |
| Inside a big archive | The full list, folders, search, choosing | Extract |
| Compress | Name, ZIP / 7z / TAR, level, password, split, more | Compress |
| Jobs | Running, waiting, done | Stop |
| Tools (More) | Test, repair ZIP, convert, info and comment, rename, favorites, passwords, speed test | One each |
| Settings | Theme, language, where to extract, the first kind of archive, updates, what is new, feedback | none |
| About | Version, source code, privacy, licenses, the last crash report | none |

## What is saved
| Thing | What it holds | Until when | Leaves the phone? |
|---|---|---|---|
| Settings, favorites | Choices and folder paths | Removed by the person | No |
| Passwords | Only ticked ones, encrypted, not in backups | Removed by the person | No |
| Job list | Names and state of jobs, only in the memory of the app | The list is cleared, or the app is closed | No |
| A lent archive | A copy in the private cache | It is closed, or the next start | No |
| Files being written | Where they are, so a half one can be removed | Finished, or the next start | No |
| Crash report | The last one: error text without file names | Deleted, or the next one | Only with one tap |
| Updates | The number and news of the newest version, and when it asked | The next answer | It asks GitHub for that number, and nothing else. Not in the Play version |

## Look
From: film A, chosen 2026-12-30 (`docs/design/film-light.js`, `film-dark.js`)
Style: light, calm list, one strong cobalt; dark theme too
Its own thing: the archive that opens inside the list. It shows what is in it and how far the work is. One touch opens or closes it
Learned from: ZArchiver is praised for its range but called dense (https://apkpure.net/articles/best-archive-apps-android); RAR for Android has ads (https://www.rarlab.com/rar_android_privacy.htm)
| Color | Light | Dark |
|---|---|---|
| Background | #F4F6FB | #0F1220 |
| Card | #FFFFFF | #1B2136 |
| Text | #141A2E | #E8EBF7 |
| Second text | #5A6380 | #A7B0CE |
| Main | #2747D9 | #3452E1, icons #AFC0FF |
| Done | #0B7A50 on #D5F0E3 | #7BDCB0 on #15392B |

## Setup
Privacy: Balanced. Finished: Strict. How much: Everything, tidy. Look and motion: Special. Price: free, no ads.
Not as usual: not asked

## Decided
App id `com.cleanzip.app`, for ever. Public repository, straight to `main`. Folders first. GitHub and Google Play. Updates inside the app only in the GitHub version, as a sheet from below (A). Name CleanZip.
Icon 2: a white folder with a zipper on cobalt (`docs/design/icon.svg`). Settings, About and the dark look as in `docs/design/`. Quick things: long press on the icon (Open an archive, Compress files, Jobs) and a live notification with Stop.

## Decided for you
- I decide alone: Normal. English and Hebrew. Android 8 and newer, phones and tablets. MIT license.
- Opens: RAR, ZIP, 7z, TAR, GZ, XZ, BZ2, ISO. Makes: ZIP, 7z, TAR (also GZ, XZ).
- Two builds, `github` and `play`. Only `github` has the internet and the permission to install updates.
- "Extract to" has two answers: a new folder beside the archive, or ask each time. Loose files in a folder are not offered, because they cannot be told apart later.
- Originals stay after compressing, unless "Delete originals" is ticked for that job.
- Engine: 7-Zip 26.07 through 7-Zip-JBinding, built from the source (`engine/README.md`), because the ready Android build has a 7-Zip from 2016.

## Known limits
- Google must approve the access to all files. If it refuses, the Play version uses Android's file picker.
- The engine takes about 2 MB for each type of phone, and the app with all four about 9 MB. Its licenses (LGPL, unRAR) are shown in About.
- ZST cannot be opened: the engine for Android does not know it yet.
- Repair saves what is whole. Bytes that are lost cannot be brought back, because a ZIP has no recovery data.
- The size "after" compressing is a guess until the work is done.

## Versions
| Version | What | Done when |
|---|---|---|
| 0.0.1 | Engine, folders, the archive that opens, extract, passwords, Stop | Tried on a real phone |
| 0.1.0 | Compress to ZIP, 7z, TAR; split; jobs; notification; long press on the icon | Every line above for them has a test |
| 0.1.1 | Settings, About, what is new, updates inside the app | The same |
| 0.2.0 | Search, opening from another app, Android's own file picker, add and delete inside, test, repair ZIP, convert, info, favorites, saved passwords, speed test | The same |
| 1.0.0 | Google Play and GitHub | Approved and published |
