package com.cleanzip.app.desk

import com.cleanzip.app.engine.Archives
import com.cleanzip.app.engine.Changer
import com.cleanzip.app.engine.Compressor
import com.cleanzip.app.engine.Converter
import com.cleanzip.app.engine.Extractor
import com.cleanzip.app.engine.Halves
import com.cleanzip.app.engine.Mender
import com.cleanzip.app.engine.Tester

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
