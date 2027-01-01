package com.cleanfolder.app.write

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Typeface
import android.text.Layout
import android.text.TextDirectionHeuristic
import android.text.TextDirectionHeuristics
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.EditText
import androidx.core.widget.doAfterTextChanged
import androidx.core.widget.doOnTextChanged
import com.cleanfolder.app.R
import kotlin.math.abs

/**
 * The page to write. It is the field of Android itself, because only that one stays quick in a long text: after a
 * letter it looks at one line again, and not at all of them. [script] has the text, and this page shows it.
 */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
internal class Pen(
    context: Context,
    private val script: Script,
    /** For a machine: always from the left, and the keyboard corrects nothing. */
    private val isCode: Boolean,
    private val onTouched: () -> Unit,
    /** More was copied than another app can take. */
    private val onTooMuch: () -> Unit,
) : EditText(context) {
    private var shown: PenLook? = null
    private var pushes = -1 // why: the first look brings the text
    private val numbers = PenNumbers(this, script)
    private var isFollowing = false // why: the script knows already what comes from it
    private val throwing = Throwing(this) { layout?.height ?: 0 }
    val paint = PenPaint(this)

    init {
        id = View.generateViewId()
        isSaveEnabled = false // the script has it, and Android would refuse to keep a long one
        importantForAutofill = IMPORTANT_FOR_AUTOFILL_NO
        background = null
        gravity = Gravity.TOP or Gravity.START
        typeface = Typeface.MONOSPACE
        setKeyboard(isCode)
        if (isCode) layoutDirection = LAYOUT_DIRECTION_LTR
        textDirection = if (isCode) TEXT_DIRECTION_LTR else TEXT_DIRECTION_FIRST_STRONG
        hint = context.getString(R.string.write_here)
        // Tells the script what was written
        doOnTextChanged { text, start, before, count ->
            if (isFollowing) return@doOnTextChanged
            script.typed(start, before, text.toString().substring(start, start + count), Span(start + count))
            paint.isOld()
        }
        doAfterTextChanged {
            numbers.makeRoom()
            if (!isFollowing) onTouched()
        }
    }

    /** What the script has, if something else than this page has changed it. */
    fun follow() {
        if (pushes == script.pushes) return
        val isFirst = pushes < 0
        pushes = script.pushes
        val new = script.text
        val selection = script.selection
        isFollowing = true
        if (isFirst) {
            setText(new, BufferType.EDITABLE)
        } else {
            val old = text
            val head = old.commonPrefixWith(new).length
            val tail = old.substring(head).commonSuffixWith(new.substring(head)).length
            old.replace(head, old.length - tail, new, head, new.length - tail)
        }
        setSelection(selection.from.coerceAtMost(new.length), selection.to.coerceAtMost(new.length))
        isFollowing = false
        script.selection = selection
        paint.isOld()
        if (isFirst) post { showLine(script.top) } else post { bringPointIntoView(selection.to) }
    }

    fun look(look: PenLook) {
        if (shown == look) return
        shown = look
        setTextColor(look.text)
        setHintTextColor(look.quiet)
        highlightColor = look.accent and SEE_THROUGH
        setTextSize(TypedValue.COMPLEX_UNIT_SP, look.look.letters.toFloat())
        setHorizontallyScrolling(!look.look.wraps)
        numbers.look(look)
        paint.look = look
        if (look.look.wraps) scrollTo(0, scrollY)
    }

    override fun onRtlPropertiesChanged(layoutDirection: Int) {
        super.onRtlPropertiesChanged(layoutDirection)
        numbers.makeRoom()
    }

    fun showLine(line: Int) {
        val layout = layout ?: return
        val start = script.lineStarts.getOrNull(line) ?: return
        scrollTo(scrollX, throwing.inside(layout.getLineTop(layout.getLineForOffset(start))))
    }

    /** The first and the last line of the screen that can be seen. */
    private fun seen(layout: Layout): IntRange {
        val top = scrollY - paddingTop
        return layout.getLineForVertical(top)..layout.getLineForVertical(top + height)
    }

    /** From the first to the last sign that can be seen. */
    fun seenSigns(): IntRange? {
        val layout = layout ?: return null
        val lines = seen(layout)
        return layout.getLineStart(lines.first)..layout.getLineEnd(lines.last)
    }

    override fun onDraw(canvas: Canvas) {
        val layout = layout
        if (layout != null) numbers.draw(canvas, layout, seen(layout))
        super.onDraw(canvas)
    }

    override fun onScrollChanged(
        left: Int,
        top: Int,
        oldLeft: Int,
        oldTop: Int,
    ) {
        super.onScrollChanged(left, top, oldLeft, oldTop)
        val layout = layout ?: return
        script.top = script.lineAt(layout.getLineStart(seen(layout).first))
        paint.see()
    }

    /** The keyboard comes, and the line stays above it. */
    override fun onSizeChanged(
        width: Int,
        height: Int,
        oldWidth: Int,
        oldHeight: Int,
    ) {
        super.onSizeChanged(width, height, oldWidth, oldHeight)
        if (height < oldHeight && isFocused) post { bringPointIntoView(selectionEnd) }
        paint.see()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        throwing.feel(event)
        return super.onTouchEvent(event)
    }

    override fun computeScroll() {
        if (!throwing.goOn()) super.computeScroll()
    }

    // why: Android asks while it still makes this page, and then there is no script yet
    @Suppress("SENSELESS_COMPARISON")
    override fun onSelectionChanged(
        start: Int,
        end: Int,
    ) {
        super.onSelectionChanged(start, end)
        if (script == null || isFollowing) return
        script.selection = Span(minOf(start, end), maxOf(start, end))
        invalidate()
    }

    override fun getTextDirectionHeuristic(): TextDirectionHeuristic =
        if (isCode) TextDirectionHeuristics.LTR else Sides

    override fun onTextContextMenuItem(id: Int): Boolean {
        when (id) {
            android.R.id.undo -> script.undo().also { onTouched() }
            android.R.id.redo -> script.redo().also { onTouched() }
            // Colors and sizes of another app have no place in a plain text
            android.R.id.paste -> return super.onTextContextMenuItem(android.R.id.pasteAsPlainText)
            android.R.id.copy, android.R.id.cut, android.R.id.shareText ->
                if (abs(selectionEnd - selectionStart) > MOST_TO_COPY) {
                    onTooMuch()
                } else {
                    return super.onTextContextMenuItem(id)
                }
            else -> return super.onTextContextMenuItem(id)
        }
        return true
    }

    private companion object {
        const val SEE_THROUGH = 0x55FFFFFF
        const val MOST_TO_COPY = 200_000
    }
}
