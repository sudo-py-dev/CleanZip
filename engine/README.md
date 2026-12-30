# The engine

7-Zip 26.07 for Android, through [7-Zip-JBinding](https://github.com/borisbrodski/sevenzipjbinding). It does the opening, the extracting and the making of archives.

**Why are finished files in this repository?** Nobody publishes this version for Android. The ready builds that can be found have a 7-Zip from 2016. So it was built from the source, with `engine/build.sh`:

| | |
|---|---|
| The binding | `borisbrodski/sevenzipjbinding`, commit `0036c451ceea507c12636df561156155de26fe3a`, with 7-Zip 26.06 inside |
| Newer 7-Zip | All changes from 26.06 to 26.07 of the official [ip7z/7zip](https://github.com/ip7z/7zip), commit `c1cca6e5e2f62b5db537c5ab7c2d918e6718cc9b`. One of them was in the binding already |
| Built with | Android NDK r29 |
| License | LGPL 2.1 or newer, with the unRAR restriction: it must not be used to make a program that creates RAR files |

| File | SHA-256 |
|---|---|
| `sevenzipjbinding-android`, in the app | `6af599cddc1138406a3b9c41e4631d9edf9f1d0a253af7b3d0a260a5ea671246` |
| `sevenzipjbinding-linux`, the same for the tests on a computer | `d2ffed6275875bac202ffe3e7a3719ea07a236c3b1f4b007435dd9eb5dd15704` |

This folder is a small Maven repository, so Gradle finds the files by their names.

**A new version of 7-Zip is out?** It often closes security holes. Change `new` and `version` in `build.sh`, run it, and run the tests.
