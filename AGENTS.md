# CleanFolder for Android

An archive app that opens and extracts, and never loses or damages a file. What it does, and what comes in which version, is in `PLAN.md`. Change the plan first, then the code.

## Commands

```bash
./gradlew ktlintFormat                                   # style
./gradlew testGithubDebugUnitTest --tests '*ExtractorTest*'
./gradlew testGithubDebugUnitTest --tests '*PicturesTest*' -Plooks=LIGHT,SMALL_BIG_TEXT   # pictures in build/pictures
./gradlew ktlintCheck testGithubDebugUnitTest lintGithubRelease assembleGithubRelease compilePlayReleaseKotlin assembleGithubPreview
```

`assembleGithubPreview` makes the test app: the small code of the release, its own id, and the public key `test.p12`. Never sign a release with that key.

## Tree

```
app/src/main/kotlin/
  CleanFolderApp               what lives as long as the app
  AppRoot, Screens          the access first, then the screens with the desk and Android. Track is the way from the main screen and back. HomePart, Files, Dots (what the three dots do and when), ExtractPart, SettingsPart, NamesPart, ViewPart, WritePart, PdfPart, OfficePart, FillPart, SafePart (SafeKeeper locks it, and shows a file of it),
                            SearchPart, OpenPart (Openings decides and remembers), OpenersPart, ToolsPart and PasswordsPart connect their screens, NoteQuestion asks for notifications. Sharing sends files to other apps
  engine/                   everything that touches 7-Zip. Archives opens, Extractor and Unpacker write files, Compressor makes
                            archives and Writer writes them (a TAR.GZ in two steps), Originals deletes what was compressed, Halves removes what was not finished, Changer adds and deletes, Remover deletes
                            files of the phone for good, Converter,
                            Viewed takes one file out to be looked at,
                            Mover copies and moves (Haul is one trip, Carbon writes and compares one file),
                            Bin keeps deleted files for 7 days,
                            Safe is the safe folder: SafeLock has its key, RescueCode the code for paper, Sealed writes and reads one encrypted file (Kept), Pass is one trip in or out,
                            NewNames gives many files one name with a number,
                            Texts reads and writes one text, Letters knows its kind of letters, Drafts keeps what is not saved, PagePictures writes a page of a PDF as a picture,
                            Tester, Mender (repairs a ZIP with ZipScan and ZipList) and Benchmark are the tools.
                            Problem is what can go wrong. SafeName decides where a file may land, Names knows archives and their parts, Heads knows them by their first bytes,
                            OldLetters reads Hebrew names from before Unicode
  files/                    Folders lists, Storages finds the phone and its cards, Kind is the type of a file, TextKind is the kind of a text, Fill counts a storage (Stuffing: its kinds, SpareFinder: what can go), Twins finds double files, Installed knows the apps, Group is one kind of file wherever it is (Seen gathers it, and counts for the main screen)
  desk/                     Desk is what a person does. Shelf reads a folder, Opening an archive. Extracting and
                            Compressing begin the work, Tools, Changing and Picking the rare work, Carrying the tray, Binning the bin, Homing the main screen, Guarding the safe folder (Walking: its folders and files, SafeWork: in, out, delete), Filling what fills the phone and what can go (Clearing: the cache), Answering a question of an archive, Viewing a file inside an archive, Showing the big view, Writing the open text (Written) with FirstLook and Saver, Reading the open PDF and the slides, Studying the open Word or Excel file, Choosing files in an archive, DeleteSheet the question before deleting with its BinStage, Views closes what is open, After shows how it ended.
                            Jobs runs it one after the other. DeskState is what the screens show
  home/                     the main screen: HomeBar with the search and the three dots, Tiles for each kind, RecentFiles, and the lines to Clean phone and the places. HistoryScreen is where a person was. Groups has the name and icon of a Group
  folders/                  the list of files. FilesBar is the top of it and of an open archive, Foot what is below: the tools, the work, or what comes next. Wall shows photos and videos beside each other. TrayPart and its Pile, for what comes along. MoreMenu for the three dots
  bin/                      the page of the bin
  safe/                     the safe folder: LockPages (locked, a new password), CodeScreen, and SafeScreen with its SafeLines
  fill/                     CleanScreen is the page Clean phone: FillHead on top, Cans what can go, and a Share for each kind that fills the phone. A line opens with its files. AppsScreen the page of all apps (AppRows)
  names/                    the page with one name for many files
  view/                     photos and videos on the whole screen: Zoom, Film plays a video, Shots are the small pictures below
  write/                    the text editor. Script is the text with undo, Signs the buttons above the keyboard, Tint and MarkdownTint the colors,
                            Pen the page to write, ReadPage and WebPage the pages to read, LongPage what is too long to change
  pdf/                      the PDF page. PhonePdf is the reader of Android, in its three ages (WordsPdf: the two newer ones, which know words). Leaves lets one ask after the other and keeps the drawn pages,
                            Paper is the list, Nearness how close it is, Leaf one page (LeafShape: where it is, LeafTouch: the fingers, LeafInk: the colors), Hunt the search, Choice the words, PageHandle the number, Printing the printer
  office/                   Word, Excel and PowerPoint, only to read. OfficeFiles opens one, and gives a Story (words), a Book (Grid is one sheet) or a Show (slides).
                            Parcel is a new file (a ZIP of XML: Tag), Compound an old one. WordReader, BookReader, SlideReader read the new ones, Odf* OpenDocument, Rtf* RTF, Old* the old ones.
                            StoryScreen and BookScreen show them (GridSizes: where the cells are, GridPlace: what is on the screen, GridPaint and GridView draw it). SlidesPdf gives slides to the page of the PDF, SlidePaint and ChartPaint draw them.
                            Press puts each of them on paper, Pressing gives it to the printer
  opening/                  which app opens a file. FileType knows what it is, Apps asks Android, Opener decides, OpenSheet asks. BigFace is what is in a file, as big as its place.
                            Faces has the preview or the icon of each file
  extract/                  the page before files come out
  inside/                   Tree sorts an archive into folders. InsideScreen shows them, ArchiveHead the card with its sizes, NodeRow one line
  compress/                 what the chosen files become. Draft is what was chosen until now
  tools/                    the sheets and screens of the three dots: info, a new name or folder, and the benchmark: Dial flies, Print has the rays, Told the result
  passwords/                the saved ones. Vault closes them, Unlock asks for the finger, Finger keeps the key of the safe folder behind it, NoPictures forbids pictures of the screen
  jobs/                     the list of jobs, JobButton which fills while one runs, and the notification with its service
  quick/                    the long press on the icon, and the live notification
  settings/                 what a person chose (Settings, kept by SettingsStore), SavedHome the last count of the main screen, Settings, About, History, and what can be read there: news, privacy, licenses
  access/                   the access to the files
  crash/                    the screen after a crash, in a process of its own. Crashes keeps the last report for About
  ui/                       parts used by two screens or more, and theme/. Stage and Arrive bring in a page, Ask is every question, ToolRow the tools at the bottom, SearchField every search (SearchBar: in the place of the bar)
app/src/github/             updates inside the app, with the internet. app/src/play/ has the same functions, empty
```

`engine/` builds 7-Zip for Android from its source, once: `engine/build.sh`. `engine/README.md` says more. The tests use the same version, built for a computer with Linux.

## Rules

- Only `engine/` writes files. Nothing else in the app creates, changes or deletes one.
- Every place for a file comes from `SafeName`. A name in an archive is never trusted.
- An archive is strange data: any error in it becomes a `Problem`, and the app goes on.
- No jar, library or other finished code in git. Everything can be read, or is built from what can be read.
- Never code that makes RAR archives. The unRAR license forbids it.
- A half-written file never stays.
- A new format gets a test in `ArchivesTest` with a real archive.
- Every progress is smooth: `gliding`, never a bar that jumps.
- Sizes, colors and times are in `ui/theme`. Texts are in `strings.xml`, in English and Hebrew, in the same commit.
- `val`, not `var`. No `!!`. An exception has a `// why:` note.
- Files under 200 lines. No duplicate and no dead code.
- As few permissions as possible. Each one has its reason in the README.
- Never write the name of a file into a log or a crash report.
- To add a language: one word in `languages` in `app/build.gradle.kts`, then translate `values/strings.xml`.
