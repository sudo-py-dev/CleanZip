package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Archives
import com.cleanfolder.app.engine.Changer
import com.cleanfolder.app.engine.Compressor
import com.cleanfolder.app.engine.Converter
import com.cleanfolder.app.engine.Extractor
import com.cleanfolder.app.engine.Halves
import com.cleanfolder.app.engine.Mender
import com.cleanfolder.app.engine.Tester

/** What the tools work with. */
internal class Engines(
    val archives: Archives,
    val halves: Halves,
) {
    val tester = Tester(archives)
    val changer = Changer(archives, halves)
    val converter = Converter(Extractor(archives, halves), Compressor(archives, halves), halves)
    val mender = Mender(halves)
}
