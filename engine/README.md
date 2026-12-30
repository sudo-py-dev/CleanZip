# The engine

7-Zip 26.06 for Android, through [7-Zip-JBinding](https://github.com/borisbrodski/sevenzipjbinding). It does the opening and extracting.

**Why is a finished file in this repository?** Nobody publishes this version for Android. The ready builds that can be found have a 7-Zip from 2016. So it was built from the source, with `engine/build.sh`:

| | |
|---|---|
| Source | `borisbrodski/sevenzipjbinding`, commit `0036c451ceea507c12636df561156155de26fe3a` |
| Built with | Android NDK r29 |
| SHA-256 of the `.aar` | `0134a9cacc47391b79febb34382e57cecfacf9932c46b9f8ae2bdb90020ac8dc` |
| License | LGPL 2.1 or newer, with the unRAR restriction: it must not be used to make a program that creates RAR files |

This folder is a small Maven repository, so Gradle finds the file by its name.
