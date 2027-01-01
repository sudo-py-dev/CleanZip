# CleanFolder plan
A free archive app for Android that opens, extracts and makes archives with WinRAR's tools, in a clear, moving interface.
**Must work perfectly:** opening and extracting, without ever losing or damaging a file.
**Will not do:** make or change `.rar` files, add RAR recovery records or repair RAR (license), make `.exe` archives, show ads, send files anywhere.

## One use, from start to end
You open CleanFolder. The main screen shows your newest files as pictures, a tile for each kind of file, and how much you can free. You tap Downloads, and there is Trip.rar. You tap it. It opens like a folder, and a card on top shows how big it is now, how big it becomes, and how much is free. You press Extract at the bottom, and the page with the options opens. You press Extract there. The button fills evenly, with Stop beside it. Then it says Open folder. Back in a folder you hold one file and touch another: the tools slide in at the bottom, in one straight row, near your thumb.

## When this happens, the app does that
| When | Then | Test |
|---|---|---|
| Extract is pressed | A page asks where to, what to do with a file that is already there, and more. Settings can turn the page off | yes |
| Extracted without a change | A new folder with the archive's name, beside it, and then it is shown | yes |
| Several archives are ticked | Each one comes into a folder of its own, one job after the other. A locked one says that it must be opened first | yes |
| "Replace it" or "Skip it" is chosen | No question comes | yes |
| "Keep broken files" is ticked | What could be read stays, and it says how many are broken. It never takes the place of a good file | yes |
| "Without folders" is ticked | All files side by side. Two with one name both stay | yes |
| An archive is touched (0.7.0) | It opens as a page of its own, like a folder. Back lets go of what is chosen, and then closes it. The list is still where it was | `AppTest` |
| It is bigger than the free space (0.7.0) | The card on top says how much is free in red | The picture `opened-full` |
| Nothing is chosen (0.8.0) | The bar has the arrow back, Search and the three dots, and nothing is at the bottom. In an open archive Add is in the bar too, and Extract at the bottom | `AppTest` |
| Files are chosen (0.8.0) | The bar gets a soft color and says how many, with the cross, "choose all" and the three dots. Compress, Copy, Move and Delete come up at the bottom, and Extract when only archives are chosen | `AppTest` |
| A folder is opened (0.8.0) | Files first, and below them the folders. The same in an archive. The order that a person chose holds in each of the two | `FoldersTest`, `TreeTest` |
| A file, folder or archive is held (0.7.0) | It is chosen, and only now all lines have a box. A touch chooses more. Without a chosen file the boxes are gone. The same in the bin and in what fills the phone | `AppTest` |
| A file with this name exists | Asks Replace, Skip or Keep both, with "the same for all". Work waits, a notification says so | yes |
| Stop at 64% | Finished files stay, the half-written one is removed | yes |
| The phone turns off while compressing | The half-made archive is removed at the next start, originals are untouched | yes |
| Add or delete in a RAR | Offers a ZIP copy. The RAR stays | yes |
| Files are added to an archive | They are chosen in any folder, and go into the folder of the archive that was open. A new file takes the place of one with its name | yes |
| A TAR.GZ or TAR.XZ is made | The TAR first, hidden, and then it is packed. The bar runs once over both, Stop removes both. Originals are deleted only when it unpacks to exactly this TAR | yes |
| A TAR.GZ is split, renamed, or its name is taken | It opens from its first part, and keeps the whole ending: "Trip (2).tar.gz" | yes |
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
| A tiny archive that would grow huge (more than 1 GB, and 100 times its size) | Asks first with the size, also when it is only opened, converted, or one file in it is touched | yes |
| It lies about its size, or does not know it | The bytes that really come out are counted. It stops, removes what it made, and asks | yes |
| It would fill the phone | 100 MB always stay free, also when another app sends without an end | yes |
| It names more than 500,000 files | A message, and the app goes on | yes |
| Its bytes are damaged anywhere | A message, no crash, nothing outside the folder | yes |
| An old ZIP has Hebrew names from before Unicode | They are found by themselves and shown right, and the files get these names | yes |
| A name has signs that turn its letters around, to hide ".apk" | The real name is shown | yes |
| No access to all files | "Open one archive" goes through Android's own file picker, and the files come out in Download. Android 11 and newer. Older ones ask for the access in one dialog | yes |
| An archive is opened from another app, or shared to CleanFolder | It is shown opened, nothing is extracted yet. A file of the phone opens in its folder | yes |
| The other app only lends it (a chat, a mail) | It is copied to a private place first, with a bar and Stop. It comes out in Download, and then its files are shown | yes |
| The lent archive is closed, or the app starts again | The copy is removed, but never while a job reads it | yes |
| A name is very long | One line everywhere. The middle is left out, so its beginning and its kind stay. A way loses its beginning. The whole name is in Info | yes |
| A file is touched | The app that the person chose for its kind opens it, or else the one of Android. With several and no default, a sheet asks. The other app may read only this file | yes |
| "Open with" in the three dots, with one file chosen | The sheet with all apps that can open it, and "Always for these files" | yes |
| A file inside an archive is touched | Only this one comes out, into a private place, with a bar and Stop when it takes long. Nothing comes into the folder. A long press chooses. While something is chosen, a touch chooses too | yes |
| It is locked, or huge | It asks for the password and goes on, or says how much space is missing | yes |
| It is an archive itself | It opens too, and Back leads to the first one | yes |
| Nobody knows what a file is | The app looks at how it begins. If that says nothing, it asks: text, picture, sound or video | yes |
| No app can open it | It says so, and offers to open it as another kind | yes |
| The chosen app is not on the phone any more | The one of Android opens the file. Settings says that it is gone | yes |
| A photo or film cannot be read | It keeps an icon, and the list goes on | yes |
| A file is an archive, but its name does not say so, as Notes.skill (0.8.0) | Its first bytes decide. It has the icon of an archive, a touch opens it, and Extract and all tools work. When the first bytes say something else, it is not treated as one | `HeadsTest`, `FoldersTest`, `AppTest` |
| A DEB, RPM, CPIO, CB7, CBT, GEM or CRATE (0.8.0) | It opens as any other archive | `ArchivesTest` |
| A text file is touched (0.8.0, down to "Its line is too long") | It opens inside the app: text, code, JSON, XML, CSV and logs to write, Markdown, HTML and SVG to read first. An app that the person chose for always still opens it, and "Open with" is in the three dots | `OpenerTest`, `AppTest` |
| A PDF is touched (0.8.0, down to "Page as a picture") | It opens inside the app, also from inside an archive, at the page where the person stopped. "Open with" and the app that the person chose for always work as with a text. With a broken one it says so, and offers other apps | `OpenerTest`, `ReadingTest`, `AppTest` |
| It has a password | It asks, and asks again after a wrong one. The password is never kept. Android 11 and older cannot do it: it says so, and offers another app | `ReadingTest` |
| Two fingers, two touches, one touch | Closer up to 8 times, and what is under the fingers stays there. Then the seen part is drawn once more, sharp. One touch leaves only the pages on the screen | `LeavesTest`, `PdfPicturesTest` |
| One page is broken, or is huge | The others are shown. No page takes more memory than there may be | `LeavesTest`, `PdfPicturesTest` |
| Search, choose words, links in a PDF (Android 15, or 12 and newer with its updates) | Search begins at the page that is seen, and shows what it has while it goes on. A long press takes a word, a pull takes more, on one page. A web link asks before it opens. An older Android has no Search there, because it cannot | `PdfPicturesTest` |
| Dark paper | Dark pages and light letters, every color stays the color that it is. It is kept for all PDF files, and off at first | `PdfPicturesTest` |
| Print | The print page of Android, with the file as it is. Not shown for one with a password | |
| Page as a picture | A PNG with 216 dots in an inch beside the PDF, or beside its archive, with a number when the name is taken. Or it is sent, and then nothing comes into the folder | `ReadingTest` |
| A Word file is touched: DOCX, DOCM, DOTX, ODT, OTT, RTF, DOC (0.8.0, down to "Print a Word, Excel or PowerPoint file") | It opens inside the app, only to read: the text as wide as the screen, with headings, lists, colors, links, tables and pictures, at the place where the person stopped. The file is never changed. "Open with" and the app chosen for always work as with a PDF | `WordTest`, `OldOfficeTest`, `StudyingTest`, `OfficePicturesTest` |
| An Excel file is touched: XLSX, XLSM, XLTX, ODS, XLS | A real table: column letters, line numbers, what the file holds still stays still, and the sheets below. Numbers, money and dates look as in Excel. The values are the ones saved last, nothing is counted again. A touch shows the whole cell above | `BookTest`, `OldOfficeTest`, `OfficePicturesTest` |
| A PowerPoint file is touched: PPTX, PPTM, PPSX, ODP, PPT | The page of the PDF, with a slide in the place of each page: zoom, the handle, search, copy and dark paper are the same. Bar, line and round charts are drawn from their saved numbers. Nothing moves | `SlidesTest`, `OfficePicturesTest` |
| An old DOC or PPT | Only its text, and the page says so | `OldOfficeTest` |
| A name lies, as a DOC that is an RTF inside | What is in the file decides | `OldOfficeTest` |
| It is broken, locked with a password, or of a kind that nobody here reads (PAGES, KEY, NUMBERS) | It says so, and offers other apps | `StudyingTest` |
| It is huge, or made to do harm | Every part has a limit, and a page that was cut says so. Nothing in it is ever run, and nothing is loaded from the internet | `WordTest`, `BookTest` |
| Two fingers on it | Word: bigger and smaller letters. Excel: the whole table. PowerPoint: closer, as in a PDF | `OfficePicturesTest` |
| Hold a word, or a cell | Word: choose and copy. Excel: a pull takes more cells, and they are copied as a table that Excel takes | `BookTest`, `OfficePicturesTest` |
| Print a Word, Excel or PowerPoint file | The print page of Android, which also saves a PDF. Word goes on paper with its own page breaks by length, Excel the open sheet made to fit, PowerPoint one slide on each page | `PressTest` |
| The eye or the pencil is pressed | The page turns: all signs with line numbers, or clean to read. The place stays about the same, and nothing that was written is lost | `WritingTest`, `WritePicturesTest` |
| Save is pressed | The new text is written beside the old file, read back, and only then takes its place. The kind of letters and line ends stay as they were | `TextsTest` |
| Another app changed the file meanwhile | Nothing is overwritten. It asks: save anyway, or save a copy | `TextsTest`, `WritingTest` |
| A sign does not fit into the old letters of the file, as an emoji in windows-1255 | It asks to save as UTF-8. Never a question mark in its place | `TextsTest`, `WritingTest` |
| Back without saving | It asks: save, do not save, or stay | `WritingTest`, `AppTest` |
| The app is closed or ends while something is not saved | It is kept in a private place, and is there when the same file is opened again | `TextsTest`, `WritingTest` |
| A box in a Markdown list is touched while reading | It is ticked, and Save comes | `WritingTest`, `MarkdownTest` |
| A text in a ZIP or 7z is saved | It asks, then the archive is written again and checked, as with Add | `WritingTest` |
| A text in another archive is saved | A copy beside the archive, or in Download | `WritingTest` |
| An HTML page wants to load or run something | Nothing runs and nothing comes from the internet. A link asks first and shows its address | `PenTest` |
| A text is very long (more than 300 000 signs), or its line is too long | It opens to read, with line numbers, and says why it cannot be changed. More than 16 MB: other apps are offered | `TextsTest`, `WritePicturesTest` |
| Something is searched | By any part of the name, below this folder or on the whole phone, all kinds or only photos, videos, music, documents or archives, the nearest first. What was written is blue in each name. Before that the newest files are there. At most 500, and it says when there are more. A folder or archive is shown in its place | yes |
| Something is searched in an open archive or in the safe folder | In all its folders. Until something is written the open folder stays. How many are chosen stands above the list. What is chosen stays chosen | yes |
| A new version is there (GitHub only) | It looks each day at about 10:00, also when the app is closed, and tells it with one notification. In the app a sheet from below, with Update, Ignore (until the next one) and Later (a day). A new install looks at once. Settings says the hour and the last check | yes |
| Android does not allow it to install yet | The sheet says why and opens the switch. Once it is on, the update begins by itself, also when Android closed the app in between | yes |
| The download ends too early, or Stop | Nothing of it stays. Try again, or open it in the browser | yes |
| Theme or language is changed | It is there at once, and nothing that was open is lost | yes |
| Folders and archives are opened | The last ones are in History, in the three dots of the main screen, until it is cleared or turned off | yes |
| A folder is a favorite (0.8.0) | In its three dots: "Add to favorites", and then "Remove from favorites". It is on the main screen | `AppTest` |
| The work runs (0.8.0) | One button at the bottom fills evenly, in every folder and on the main screen, with Stop beside it. A touch on it shows all jobs | yes |
| Leaving the app while it works | It goes on, with an even bar and Stop in the notification | yes |
| Move or Copy is pressed (0.7.0, down to "What fills the phone") | The ticked files lie in a tray at the bottom, and it comes along into every folder. Nothing is moved until "Move here" or "Copy here" is pressed | `CarryingTest`, `AppTest`, `TrayPicturesTest` |
| Android closes the app while the tray is full | The tray is there again. A file that is gone by then is named, the others go | `CarryingTest`, `MoverTest` |
| Moved on the same storage | It is there at once, whole or not at all | `MoverTest` |
| Moved to a card or a USB stick | Copied, read back and compared, and only then the first one is deleted, file by file | `MoverTest`, with a real second storage |
| The phone turns off, the card is pulled out, or Stop, in the middle | Each file is whole in at least one of the two places. The half one is removed | `MoverTest` for Stop, `CompressorTest` for what is left |
| A file or folder with this name is there | Replace, Skip or Keep both, as when extracting. Two folders become one, and nothing in them is lost | `MoverTest`, `CarryingTest` |
| A folder is moved into itself, or where it already is | The button waits gray there, and nothing happens | `MoverTest`, `CarryingTest` |
| Too little space, or a file too big for the card (4 GB on FAT32) | It says so before it starts | `MoverTest` for the space. The 4 GB only on a real card |
| Undo after a move | All goes back. What is gone by then, or whose old place is taken, stays, and it says so | `MoverTest`, `CarryingTest` |
| New folder | Asks for the name, makes it, and shows it. A name that is taken or not allowed is said at once | `CarryingTest`, `AppTest` |
| Files of the phone are deleted | A sheet asks, with the first three of them in an open bin. After a yes they fall in, the lid closes, the sheet goes down, and only then the work begins, once. They wait in the bin for 7 days, on their own storage, so it takes no time and no space | `BinTest`, `BinningTest`, `AppTest` |
| Put back from the bin | To where it was, also when that folder is gone. A taken name keeps both | `BinTest`, `BinningTest`, `AppTest` |
| The 7 days are over | Gone at the next start of the app. The bin says how many days are left | `BinTest` |
| Deleted in the bin, or the bin is emptied | Asks first. No undo | `BinTest`, `BinningTest` |
| The clock of the phone is wrong | A date in the future counts from now, so nothing goes too early | `BinTest` |
| Many files get a new name | All new names are shown before. The endings stay. When one name is taken, nothing starts. When one fails, all get their old names back | `NewNamesTest`, `AppTest` |
| A photo or video is touched | It opens big, inside the app, with a swipe to the next one in the folder. "Open with" stays, and an app that the person chose for always still opens it | `ShowingTest`, `ZoomTest`, `FilmTest`, `AppTest`, `ViewPicturesTest` |
| It is deleted in the big view | It goes into the bin, and the next one is shown | `ShowingTest`, `AppTest` |
| A photo inside an archive is touched | The same view, for this one. It can be sent, but not changed | `ShowingTest`, `ViewPicturesTest` |
| This phone cannot show a photo or play a video | It says so, and offers "Open with" | `ViewPicturesTest` |
| What fills the phone | Counts while it already shows. "Apps and Android" is what is left, because Android does not show it to apps | `FillTest`, `FillingTest`, `AppTest`, `FillPicturesTest` |
| Room is wanted (0.8.0) | Clean phone says how much can go, and has a card for each: the cache of all apps, the bin, double files, installers of apps that are on the phone already, leftovers, and to decide one by one: old downloads (3 months) and old files (10 MB and more, 1 year). The last two are not in the sum | `SpareTest`, `FillingTest`, `FillPicturesTest` |
| Leftovers (0.8.0) | Downloads that broke off and folders without any file, both from yesterday or older, and old previews. The usual folders of Android always stay. Right before deleting it is looked again: a folder that is not empty any more stays | `SpareTest`, `FillingTest` |
| Clear, beside the cache (0.8.0, Android 11 and newer) | Android asks once more, clears the cache of all apps, and the page says how much it freed. No app loses anything but its cache | `FillingTest` |
| How big is each app? (0.8.0) | "Apps and Android" opens. Only then it offers the access "Usage access". With it: each app, its size and its cache, and a touch leads to its page in Android. Without it all other things work | `FillingTest`, `FillPicturesTest` |
| What fills the phone is opened again (0.8.0) | The last count is there at once, and it is counted again behind it | `FillingTest` |
| Double files | Only files with the same content, byte by byte. One of each always stays, and right before deleting it is looked at again | `FillTest`, `FillingTest`, `FillPicturesTest` |
| Something is deleted to get room | The question offers both: the bin, which takes room for 7 days, or for good, which frees it now | `FillingTest`, `AppTest` |

| The app is opened (0.8.0) | Always the main screen. What was counted last is there at once, and it is counted again behind it. Before the first count there are soft empty places, so nothing jumps | `HomingTest`, `HomePicturesTest`, `AppTest` |
| Recent files (0.8.0) | The newest files of the phone and the card, as pictures or with the icon of their kind. Hidden folders are left out | `SeenTest`, `HomingTest` |
| A tile is touched (0.8.0) | Downloads opens its folder. Photos, Videos, Music, Documents and Archives show all such files wherever they are, the newest first, with every tool of the file list. Photos and videos are a wall of pictures, by month | `GatherTest`, `DeskTest`, `AppTest`, `HomePicturesTest` |
| Back (0.8.0) | From where the person came in, it leads to the main screen, and from there out of the app | `AppTest` |
| Clean phone (0.8.0) | One page. First what can go, one line for each thing with its size and its own button, then what fills the phone. A line opens in its place, and nothing goes without a tick or a question. The big number counts only what is safe | `FillingTest`, `FillPicturesTest` |
| New double files since the last look (0.8.0) | Only the new ones are compared | `FillingTest` |
| Apps (0.8.0) | All apps with their icon, and their size once the person allowed it. Remove asks Android, which asks the person. Apps of the phone itself have no Remove | `HomingTest`, `HomePicturesTest` |
| The safe folder is opened the first time (0.8.0) | A password of 6 signs or more, written twice. Then the rescue code, this one time. It counts only after "I wrote it down". Then the finger, if the person wants | `GuardingTest`, `AppTest`, `SafePicturesTest` |
| Files go into the safe folder (0.8.0) | With + in it, or from the three dots when files are chosen. Each is encrypted with its name, read again and compared, and only then deleted from its place. Not into the bin. Half of one never stays | `SafeTest`, `GuardingTest`, `AppTest` |
| The person leaves the safe folder, or the app goes to the back (0.8.0) | It is locked. What was open from it closes, and its plain copy is deleted. A job that runs goes on | `GuardingTest`, `AppTest` |
| A file in the safe folder is touched (0.8.0) | Photos, videos, PDF, office files and text open here, only to look at. No send, no print, no other app, no pictures of the screen. Anything else has to come out first | `GuardingTest`, `AppTest` |
| A wrong password (0.8.0) | It says so. Each try takes a moment, so guessing takes for ever | `SafeTest`, `GuardingTest` |
| The password is forgotten (0.8.0) | The rescue code opens it, with a new password. Without both nobody can open it | `SafeTest`, `GuardingTest` |
| Another finger was added to the phone (0.8.0) | The finger opens it no more, until the password did and it is turned on again | `GuardingTest` |
| Take out (0.8.0) | Back to where it was, also when that folder is gone. A taken name keeps both | `SafeTest`, `GuardingTest` |
| The app is removed and installed again (0.8.0) | The files are still there, locked. The password or the code opens them | `SafeTest` |
| A private file in lists, search, jobs, notifications, history (0.8.0) | Its name is nowhere. What fills the phone counts only the sum | `GuardingTest`, `FillTest` |

## Screens
| Screen | What is on it | Main button |
|---|---|---|
| Main screen (0.8.0) | Search on top with the three dots: jobs, history, benchmark, settings, help. Recent files, an even grid with each kind of file, Apps and Bin, Clean phone, favorites, phone and card, safe folder | Clean phone |
| Clean phone (0.8.0) | How much can go and how full the phone is, then "Can go" and "What fills the phone" | One on each line, then Delete with what it frees |
| Folders | The name, Search and the three dots: new folder, favorites, refresh. Files, then folders, without lines between them | none, or the tools for what is chosen |
| History (0.8.0) | The folders and archives that were opened last | none |
| Extract | Where to, a file that is already there, more options, save them | Extract |
| Inside an archive | A card on top: how big it is now and when extracted, and how much is free. Then its files and folders as in every folder, search, choosing | Extract |
| Compress | Name, ZIP / 7z / TAR / TAR.GZ / TAR.XZ, level, password, split, more | Compress |
| Jobs | Running, waiting, done | Stop |
| Tray (0.7.0) | At the bottom of Folders: the files, how many and how big, the cross | Move here or Copy here, then Stop, then Undo |
| Bin (0.7.0) | From the main screen: each file, where it was, the days left, a box | Put back, and Delete beside it |
| Safe folder (0.8.0) | Locked: the finger, the password, "Forgot the password?". Open: a card with how much is in it, files, then folders, in the bar +, search and the three dots: finger, new password, new code | Open, then Take out with Delete beside it |
| New names (0.7.0) | One name, the kind of number, and all new names below | Rename |
| Big view (0.7.0) | Photo or video on the full screen, small pictures below, Send, Rename, Move, Delete | none |
| Text (0.8.0) | To write: line numbers, colors, the signs above the keyboard, undo and redo. To read: Markdown and HTML clean. In the bar Save once something changed, the eye or the pencil, and the three dots: search, wrap lines, size, save a copy, send, open with | Save |
| PDF (0.8.0) | All pages below each other, as wide as the screen. At the side the number of the page, as a handle to pull. In the bar search and the three dots: dark paper, send, print, open with, and this page as a picture | Read |
| Word and Excel (0.8.0) | Word: the text as wide as the screen. Excel: the chosen cell on top, the table, the sheets below. In the bar search and the three dots: dark paper, send, print, open with | Read |
| Tools (More) | Test, repair ZIP, convert, rename, send, info and comment, search, jobs, benchmark | One each |
| Benchmark | The button flies up and becomes a dial, each moment measured leaves a ray. At the end points, how long 1 GB takes, and the last time | Start, then Stop, then Measure again |
| Settings | Theme, language, order and look of the file list, apps that open files, extracting, the first kind of archive, passwords, updates, what is new, feedback | none |
| About | Version, source code, privacy, licenses, the last crash report | none |

## What is saved
| Thing | What it holds | Until when | Leaves the phone? |
|---|---|---|---|
| Main screen (0.8.0) | The last sizes, and the paths of the newest files, not in backups | The next count | No |
| Settings, favorites | Choices and folder paths | Removed by the person | No |
| Apps for files | Which app opens which ending | Removed in Settings | No |
| Files opened from an archive | Copies in the private cache | A day, then the next start | No |
| History | The paths of the last 20 folders and archives, not in backups | Cleared, or turned off | No |
| Benchmark | The two speeds of the last run, not in backups | The next run | No |
| Passwords | Only ticked ones, encrypted, not in backups | Removed by the person | No |
| Job list | Names and state of jobs, only in the memory of the app | The list is cleared, or the app is closed | No |
| What was written and not saved | In the private files, not in backups | It is saved or given up, or after 30 days | No |
| Last page of a PDF (0.8.0) | The paths and pages of the newest 100, not in backups. Not for files from inside an archive | The history is cleared or turned off | No |
| A lent archive | A copy in the private cache | It is closed, or the next start | No |
| Files being written | Where they are, so a half one can be removed | Finished, or the next start | No |
| Tray (0.7.0) | The paths of its files | Moved, copied, or the cross | No |
| Bin (0.7.0) | The deleted files, in a hidden folder on their own storage, with where they were and when | 7 days | No |
| Safe folder (0.8.0) | The encrypted files and their encrypted names, in `.CleanFolderSafe` on the phone. Its key is there too, closed with the password and with the code, and for the finger in the private files, closed by the chip of the phone. Neither password nor code is saved | Taken out or deleted by the person | No |
| A private file that is looked at (0.8.0) | A plain copy in the private cache | It locks, or the next start | No |
| Crash report | The last one: error text without file names | Deleted, or the next one | Only with one tap |
| Updates | The number and news of the newest version, and when it asked | The next answer | It asks GitHub for that number, and nothing else. Not in the Play version |

## Look
From: "A with 1", chosen 2026-12-31 (`docs/design/winrar-list.png`, `winrar-menus.png`, `winrar-settings.png`), after WinRAR for Android
Style: "A. White and quiet", chosen 2027-01-01 (`docs/design/redesign.png`). White pages and a white bar, no lines between files, blue only for what can be pressed. Every icon starts on one line, and every name on another one. Dark the same way
Before 0.8.0: a cobalt bar, lines from edge to edge, and a menu on the side
Its own thing: the one button at the bottom that fills evenly, whatever the work is
An open archive: opens exactly like a folder, with one card on top. What is chosen changes its size
Motion: "Light and short", chosen 2027-01-01. The tools slide in from below, the button fills. No icons that fly, and no ring. Before that the bar opened like a drawer (`docs/design/living-bar.png`)
Every other part speaks the same language: the bar stays still, a page comes from the side to which the person goes and Back from the other one, the arrow turns into the cross, buttons rise to the thumb. Questions, empty pages and messages have an icon on a soft circle that grows a little into its place. All of it is light: a short way, no swing, and a page waits until its lines are there. It floats only while something is at work
Search: "A. The same field", chosen 2027-01-01 (`docs/design/search.png`). The round field of the main screen is in the place of the bar, with the arrow in it, and is the same in every search of the app. Before that it was a square box under a title
The question before deleting: "A. Into the bin", chosen 2027-01-01 (`docs/design/delete.png`), everywhere something is deleted: blue for the bin, red for what is gone for good. A single name has a line of its own. With very big letters or on a low screen it has no picture
PDF: "A. One long paper", chosen 2026-12-31 (`docs/design/pdf.png`). One number leads it: how close it is

Main screen: "A. Search and tiles", chosen 2027-01-01 (`docs/design/home.png`), after the Files app of Google. Clean phone had cards and a second page beside it, and is one page with lines since the new look. The app always opens on it. The tiles stand two in a row, with the name beside the icon (before 0.8.0 came out: four). With favorites, apps, the bin, and a safe folder
Word, Excel and PowerPoint: "A. Fits your phone", chosen 2027-01-01 (`docs/design/office.png`), with all four extras: copy, dark paper, print, bigger and smaller
Safe folder: "A. Like every folder", chosen 2027-01-01 (`docs/design/safe.png`), with an own password and the finger, a rescue code on paper, and files that stay when the app is removed
"You can free" was one line that opens in what fills the phone (`docs/design/free.png`). Since the main screen it is the page Clean phone
Benchmark: "A. The print", chosen 2026-12-31 (`docs/design/benchmark.png`). One number leads it: how far the card is open. Each ray is a real measurement
Text: "A. Write and read", chosen 2026-12-31: two pages, and the eye in the bar turns from one to the other. A file is only changed by Save
Icons in the list: photos and films as a small preview, every other file with the icon and color of its own kind (0.8.0). Before that it was the icon of the app that opens it; changed by the user on 2027-01-01
Copy and move: "A. The tray", chosen 2026-12-31 (`docs/design/tray.png`). One number leads it: how far the tray is up
Bin, new names, big view, and "C. Lines that open" for what fills the phone: chosen 2026-12-31 (`docs/design/explorer.png`)
Learned from: ZArchiver is praised for its range but called dense (https://apkpure.net/articles/best-archive-apps-android); RAR for Android has ads (https://www.rarlab.com/rar_android_privacy.htm)
| Color | Light | Dark |
|---|---|---|
| Background | #FFFFFF | #0F1220 |
| Card | #F2F5FC | #1B2136 |
| Text | #141A2E | #E8EBF7 |
| Second text | #5A6380 | #A7B0CE |
| Main | #2747D9 | #3452E1, icons #AFC0FF |
| Done | #0B7A50 on #D5F0E3 | #7BDCB0 on #15392B |

## Setup
Privacy: Balanced. Finished: Strict. How much: Everything, tidy. Look and motion: Special. Price: free, no ads.
Not as usual: not asked

## Decided
App id `com.cleanfolder.app`, chosen 2027-01-01, and for ever from the first release with it (0.8.0). Until then it was `com.cleanzip.app`, and the app was called CleanZip until 0.5.1. Nobody else had it, so nothing moves from the old one: it is another app for Android. The page on GitHub is still called CleanZip, the file is `CleanFolder.apk`. Public repository, straight to `main`. The main screen first (before 0.8.0 the folders). GitHub and Google Play. Updates inside the app only in the GitHub version, as a sheet from below (A). Name CleanFolder.
Icon: "B. Open folder", chosen 2027-01-01 (`docs/design/icon.svg`, `docs/design/icons.png`): a white folder on cobalt, with a red, a yellow and a green file behind its front. Before 0.8.0 it was a folder with a zipper. Settings, About and the dark look as in `docs/design/`. Quick things: long press on the icon (Open an archive, Compress files, Jobs) and a live notification with Stop.

## Decided for you
- I decide alone: Normal. English and Hebrew. Android 8 and newer, phones and tablets. MIT license.
- Opens: RAR, ZIP, 7z, TAR, GZ, XZ, BZ2, ZST, ISO. Makes: ZIP, 7z, TAR, TAR.GZ, TAR.XZ. No GZ or XZ of one file alone.
- Two builds, `github` and `play`. Only `github` has the internet and the permission to install updates.
- Originals stay after compressing, unless "Delete originals" is ticked for that job.
- Engine: 7-Zip 26.07 through 7-Zip-JBinding, built from the source (`engine/README.md`), because the ready Android build has a 7-Zip from 2016.

## Known limits
- Google must approve the access to all files. If it refuses, the Play version uses Android's file picker.
- The engine takes about 2 MB for each type of phone, and unpacked the app has all four. The file on GitHub has only the two that real phones use, and packs them: about 4 MB. Its licenses (LGPL, unRAR) are shown in About.
- An archive can ask for more memory than a small phone has. Then Android can close the app. Half files are removed at the next start.
- Names in an old archive that is not in Unicode are read when they are Hebrew. In other languages they can look wrong.
- Repair saves what is whole. Bytes that are lost cannot be brought back, because a ZIP has no recovery data.
- A TAR.GZ or TAR.XZ needs room for the TAR too, until it is done. Files cannot be added or deleted in it: that makes a ZIP copy.
- The size "after" compressing is a guess until the work is done.
- `Android/data` and `Android/obb` stay closed: Android shows them to no app.
- The bin is in the storage itself. If the app is removed, its hidden folder `.CleanFolder` stays, so that no file is lost.
- Safe folder: only files on this phone go in. Copies in a cloud or in another app stay there. A memory chip can keep bits of a deleted file for a while, and only a laboratory could find them.
- Safe folder: who can use the phone can delete its encrypted files with another app, but not read them.

## Versions
| Version | What | Done when |
|---|---|---|
| 0.0.1 | Engine, folders, the archive that opens, extract, passwords, Stop | Tried on a real phone |
| 0.1.0 | Compress to ZIP, 7z, TAR; split; jobs; notification; long press on the icon | Every line above for them has a test |
| 0.1.1 | Settings, About, what is new, updates inside the app | The same |
| 0.2.0 | Search, opening from another app, Android's own file picker, add and delete inside, test, repair ZIP, convert, info, favorites, saved passwords, speed test | The same |
| 0.3.0 | The whole app in the look and order of WinRAR: bar, boxes, side menu, options of extracting, the bar that opens, several archives at once, deleting files of the phone, sorting, history, help | The same |
| 0.3.1 | Benchmark in the place of the speed test | The same |
| 0.4.0 | Previews and app icons in the list, opening files from an archive, Open with, updates at a known hour, a smaller app | The same |
| 0.4.1 | Safe from archives that are made to do harm | The same |
| 0.4.2 | Hebrew names in old archives | The same |
| 0.5.0 | The first public version, on GitHub | Tried on a real phone and published |
| 0.5.1 | ZST and TAR.ZST open. The first update that comes inside the app | The update is tried on a real phone |
| 0.6.0 | A new name, CleanFolder. Makes TAR.GZ and TAR.XZ. Motion and a clean icon in every part | Every line above for them has a test |
| 0.7.0 | (Never published by itself: it comes with 0.8.0) A file explorer: copy, move, paste, new folder, a bin that keeps deleted files for 7 days, a new name for many files at once, photos and videos in a big view, and what fills the phone. Only phone, card and USB, no clouds and no network (chosen 2026-12-31). Built in five steps, each with a test app: 1. tray, copy, move, new folder, 2. bin, 3. many names, 4. big view, 5. what fills the phone | Every line above for them has a test, and it was tried on a real phone |
| 0.8.0 | Reads and writes what AnyRead does, in steps with a test app each (chosen 2026-12-31): 1. text, code, Markdown and HTML, also inside archives, 2. PDF, 3. Word, Excel, PowerPoint, OpenDocument and RTF, only to read. Then, chosen 2027-01-01: 4. the main screen, Clean phone and Apps, and the new white look for all pages, 5. a safe folder that opens only with the finger, an own password or its rescue code | The same |
| 1.0.0 | Google Play too | Approved and published |
