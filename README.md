<p align="center"><img src="docs/design/icon.svg" width="88" alt="CleanFolder icon"></p>

<h1 align="center">CleanFolder for Android</h1>

<p align="center"><b>Opens your archives right where they are.</b></p>

<p align="center">Free, no ads, no account · Android 8 and newer · English and Hebrew</p>

<p align="center">
  <a href="https://github.com/sudo-py-dev/CleanZip/actions/workflows/ci.yml"><img src="https://github.com/sudo-py-dev/CleanZip/actions/workflows/ci.yml/badge.svg" alt="CI"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue" alt="MIT license"></a>
</p>

<p align="center">
  <img src="docs/screenshots/home.png" width="240" alt="The main screen: search, newest files, a tile for each kind, and Clean phone">
  <img src="docs/screenshots/opened.png" width="240" alt="An open archive, with its size now and when extracted">
  <img src="docs/screenshots/working.png" width="240" alt="The button fills while an archive is made, with Stop beside it">
  <img src="docs/screenshots/chosen.png" width="240" alt="Two files are chosen, and the tools are at the bottom">
  <img src="docs/screenshots/compress.png" width="240" alt="Making an archive: its name, kind, strength and password">
  <img src="docs/screenshots/inside.png" width="240" alt="Choosing files in an archive, in dark mode">
</p>

<p align="center"><sub>The real screens with made-up files, drawn by a test and not on a phone.</sub></p>

## Download

**[Download CleanFolder](https://github.com/sudo-py-dev/CleanZip/releases/latest/download/CleanZip.apk)** (4 MB), or see it on [the website](https://sudopydev.vercel.app/tool/cleanzip). Open the file on your phone, and Android asks if it may install it. Later versions come inside the app. It was called CleanZip before, and the file still has that name.

Every version is signed with the same key. The SHA-256 of its certificate:

```
c17be58243234e05bd92a640e121523a148e337e50c40822c962929e5944afb0
```

What comes next is in [PLAN.md](PLAN.md).

## What it does now

- **Begins with what you need:** a search, your newest files as pictures, a tile for each kind of file, your favorite folders, and how much you can free.
- **Opens** RAR, ZIP, 7z, TAR, GZ, XZ, BZ2, ZST, ISO, DEB, RPM and CPIO, also locked and split ones, and files that are an archive under another name, such as Notes.skill. A touch opens an archive like a folder, with its size now and when extracted.
- **Shows your files.** Photos and videos as small previews, other files with the icon and color of their kind.
- **Opens a file inside an archive** with a touch, without extracting the rest. You choose which app opens which files.
- **Extracts** everything, or only the files you choose, into a new folder beside the archive or another place. Several archives at once, too.
- **Never writes over a file without asking.** Replace, skip or keep both, for one file or for all. You can also decide it before.
- **Compresses** files and folders to ZIP, 7z, TAR, TAR.GZ or TAR.XZ, in parts, and as strong as you like. ZIP and 7z also with a password.
- **Copies and moves** files and folders, also to a memory card or a USB stick, with Undo.
- **Has a bin.** Deleted files wait 7 days, on their own storage, and go back to where they were.
- **Has a safe folder** for private files. They are encrypted together with their names, and open only with your own password or your finger. A rescue code on paper helps when you forget the password. It locks itself when you leave.
- **Renames many files at once,** with a number or the date, and shows all new names before.
- **Shows photos and videos** big, with a swipe to the next one. Other apps can still open them.
- **Reads PDF:** all pages below each other, with zoom, search, links, passwords, dark paper, copying text, printing, and a page as a picture. It goes on where you stopped. The PDF reader is the one of Android itself.
- **Reads Word, Excel and PowerPoint:** DOCX, XLSX, PPTX, OpenDocument, RTF, and the old DOC, XLS and PPT (of an old DOC and PPT only the text), with search, copying, dark paper and printing. The files are never changed, nothing in them runs, and nothing is loaded from the internet. The readers are written for this app and are in `office/`.
- **Reads and writes text:** notes, code, JSON, XML, CSV, logs, Markdown and HTML, with colors, line numbers, undo and search, also inside a ZIP or 7z. Markdown and HTML have a clean page to read. A file changes only when you press Save.
- **Cleans the phone,** all on one page. First what can go, and you decide one by one: the cache of all apps, the bin, double files (compared byte by byte, and one of each always stays), installers you do not need any more, empty folders, broken downloads, old and big files. Below it how much each kind of file takes.
- **Shows all your apps,** the biggest first, with a button to remove one.
- **Changes archives.** Adds and deletes files in a ZIP, 7z or TAR, and checks the new archive before it takes the place of the old one.
- **Has the tools.** Test, convert, rename, info, repair a broken ZIP, search, sort, delete, favorite folders, history and a benchmark that draws the print of your phone.
- **Shows what it does.** Hold a file, and the tools come up near your thumb. While your files come out the button fills evenly, with Stop beside it.
- **Opens from other apps,** such as a chat or a mail.
- **Remembers passwords,** if you want: encrypted on the phone, opened with your finger, your face or the PIN of the phone.
- **Works in the background.** Jobs run one after the other, and a notification shows how far it is.
- **Updates itself,** if you want: it looks each day at about 10:00, tells you, and one touch installs it.
- **Stop** keeps the finished files and removes the half one.

It opens RAR archives but never makes them, because their license does not allow it.

## How it keeps you safe

- An archive cannot write outside its folder. Files that try are refused, and you are told.
- A small archive that becomes huge asks first. One that lies about its size is stopped on the way, and 100 MB always stay free.
- Originals are deleted only if you ask for it, and only after the new archive was read again and every byte is the same.
- A text is written beside the old file and read back before it takes its place. An HTML page runs nothing and loads nothing.
- The safe folder uses AES-256. The key is made on your phone, and closed with your password (PBKDF2, 600,000 rounds). A file is read again and compared before the open one is deleted. Nobody can take a picture of it, and no other app gets a file from it.
- It knows before it starts if there is too little space.

## Privacy

Your files never leave your phone. CleanFolder uses the internet for one thing: each day at about 10:00 it asks GitHub for the number of the newest version, and it sends nothing about you. You can turn that off in Settings. The version for Google Play has no access to the internet at all. After a crash you see a report without names of files, and nothing is sent until you send it.

| Permission | Why |
|---|---|
| All files | To show your folders, and to put files beside their archive |
| Remove apps | For the button Remove beside an app. Android asks you each time |
| Notifications | To show long work with a Stop button. It works without it too |
| Finger or face | To open a saved password or the safe folder. Android does the check, the app never sees your finger or face |
| Internet, install updates | To look for a new version on GitHub and give it to Android, which asks you. Not in the version for Google Play |
| See if there is internet | Android wants it for the daily look. Not in the version for Google Play |
| See how big apps are (usage access) | Only if you want to see the size of each app and its cache. It is off until you turn it on in the settings of Android |
| Work in the background, keep awake | So long work does not break off when the screen goes dark |

## For developers

Java 21, the Android SDK, its NDK r29 and CMake 3, and a C++ compiler. Run `scripts/init.sh`, then read [AGENTS.md](AGENTS.md).

## License

[MIT](LICENSE), and [what CleanFolder is made with](NOTICE.md).
