package com.cleanfolder.app.desk

/** Whatever file is open goes, and the page behind it is there again. */
fun Desk.closeViews() {
    showing.leave()
    writing.leave()
    reading.leave()
    studying.leave()
}
