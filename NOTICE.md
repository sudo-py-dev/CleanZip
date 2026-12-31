# What CleanFolder is made with

CleanFolder itself is under the [MIT license](LICENSE). Some of its code comes from [CleanCore](https://github.com/sudo-py-dev/CleanCore-android), by the same author.

| Part | What it does | License | From |
|---|---|---|---|
| 7-Zip | Opens and extracts archives | [LGPL 2.1 or newer, and others](licenses/7-Zip.txt) | [7-zip.org](https://www.7-zip.org) |
| unRAR code in 7-Zip | Opens RAR archives | [unRAR license](licenses/unRAR.txt) | [rarlab.com](https://www.rarlab.com) |
| 7-Zip-JBinding | Connects 7-Zip with the app | [LGPL 2.1](licenses/LGPL-2.1.txt) | [borisbrodski/sevenzipjbinding](https://github.com/borisbrodski/sevenzipjbinding) |
| Heebo | The letters | [OFL 1.1](licenses/OFL-Heebo.txt) | [OdedEzer/heebo](https://github.com/OdedEzer/heebo) |
| AndroidX, Jetpack Compose | The screens | [Apache 2.0](licenses/Apache-2.0.txt) | [androidx/androidx](https://github.com/androidx/androidx) |
| Kotlin and its coroutines | The language | [Apache 2.0](licenses/Apache-2.0.txt) | [JetBrains/kotlin](https://github.com/JetBrains/kotlin) |
| Material Symbols | The icons | [Apache 2.0](licenses/Apache-2.0.txt) | [google/material-design-icons](https://github.com/google/material-design-icons) |

**The code for RAR may not be used to develop a RAR (WinRAR) compatible archiver.** So CleanFolder opens RAR archives and never makes one.

The engine is a library of its own in the app. How it was built, from which source, and how to build a changed one is in [engine/README.md](engine/README.md).

The RAR archives in `app/src/test/resources/archives` come from the tests of 7-Zip-JBinding. They are not in the app.

RAR and WinRAR are names of their owners. CleanFolder has nothing to do with them.
