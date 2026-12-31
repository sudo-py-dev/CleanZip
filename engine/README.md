# The engine

7-Zip 26.07 for Android, through [7-Zip-JBinding](https://github.com/borisbrodski/sevenzipjbinding). It does the opening, the extracting and the making of archives.

**There is no finished file in this repository,** only the way to make it: `build.sh` gets the source of exactly these versions, builds it and puts two files into `com/`, which git leaves out. It needs the Android NDK r29, CMake 3, a C++ compiler and Java 21, and runs once. `scripts/init.sh` starts it when it is needed. A release is always built from the source, on GitHub, where everybody can see it.

| | |
|---|---|
| The binding | `borisbrodski/sevenzipjbinding`, commit `0036c451ceea507c12636df561156155de26fe3a`, with 7-Zip 26.06 inside |
| Newer 7-Zip | All changes from 26.06 to 26.07 of the official [ip7z/7zip](https://github.com/ip7z/7zip), commit `c1cca6e5e2f62b5db537c5ab7c2d918e6718cc9b`. One of them was in the binding already |
| Added to the binding | `.zst` files: `ZstdHandler.cpp` of 7-Zip in its `CMakeLists.txt`, and a line in `ArchiveFormat.java` |
| Built with | Android NDK r29 |
| License | LGPL 2.1 or newer, with the unRAR restriction: it must not be used to make a program that creates RAR files |

| File in `com/` | For |
|---|---|
| `sevenzipjbinding-android` | The app |
| `sevenzipjbinding-linux` | The tests on a computer |

This folder is a small Maven repository, so Gradle finds the files by their names.

**A new version of 7-Zip is out?** It often closes security holes. Change `new` and `version` in `build.sh`, run it, and run the tests.
