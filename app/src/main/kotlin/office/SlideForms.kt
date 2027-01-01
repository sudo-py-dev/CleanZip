package com.cleanfolder.app.office

import android.graphics.Path
import android.graphics.RectF

/** The forms that PowerPoint has names for. All others are a box. */
internal object SlideForms {
    /** Corners from 0 to 1 on both sides. */
    private val corners: Map<String, (Float) -> List<Float>> =
        mapOf(
            "triangle" to { at -> listOf(at, 0f, 1f, 1f, 0f, 1f) },
            "rtTriangle" to { _ -> listOf(0f, 0f, 1f, 1f, 0f, 1f) },
            "diamond" to { _ -> listOf(0.5f, 0f, 1f, 0.5f, 0.5f, 1f, 0f, 0.5f) },
            "flowChartDecision" to { _ -> listOf(0.5f, 0f, 1f, 0.5f, 0.5f, 1f, 0f, 0.5f) },
            "parallelogram" to { at -> listOf(at / 2, 0f, 1f, 0f, 1 - at / 2, 1f, 0f, 1f) },
            "trapezoid" to { at -> listOf(at / 2, 0f, 1 - at / 2, 0f, 1f, 1f, 0f, 1f) },
            "hexagon" to { at -> listOf(at / 2, 0f, 1 - at / 2, 0f, 1f, 0.5f, 1 - at / 2, 1f, at / 2, 1f, 0f, 0.5f) },
            "pentagon" to { _ -> listOf(0.5f, 0f, 1f, 0.38f, 0.81f, 1f, 0.19f, 1f, 0f, 0.38f) },
            "plus" to { _ ->
                listOf(
                    0.25f,
                    0f,
                    0.75f,
                    0f,
                    0.75f,
                    0.25f,
                    1f,
                    0.25f,
                    1f,
                    0.75f,
                    0.75f,
                    0.75f,
                    0.75f,
                    1f,
                    0.25f,
                    1f,
                    0.25f,
                    0.75f,
                    0f,
                    0.75f,
                    0f,
                    0.25f,
                    0.25f,
                    0.25f,
                )
            },
            "star5" to { _ ->
                listOf(
                    0.5f,
                    0f,
                    0.62f,
                    0.38f,
                    1f,
                    0.38f,
                    0.69f,
                    0.62f,
                    0.81f,
                    1f,
                    0.5f,
                    0.77f,
                    0.19f,
                    1f,
                    0.31f,
                    0.62f,
                    0f,
                    0.38f,
                    0.38f,
                    0.38f,
                )
            },
        )

    /** Half and more of the corner is round or long, if nothing is said. */
    private val bends = mapOf("roundRect" to 0.167f, "triangle" to 0.5f, "parallelogram" to 0.5f, "hexagon" to 0.5f)
    private val round = setOf("ellipse", "flowChartConnector", "donut", "pie", "chord")
    private val rounded = setOf("roundRect", "flowChartAlternateProcess", "round2SameRect", "flowChartTerminator")
    private val lines = setOf("line", "straightConnector1")

    fun isLine(form: String) = form in lines || form.endsWith("Connector3") || form.endsWith("Connector2")

    fun path(
        look: ThingLook,
        wide: Float,
        high: Float,
    ): Path {
        val bend = (look.bend ?: bends[look.form] ?: 0.25f).coerceIn(0f, 1f)
        val form = look.form
        return Path().apply {
            when {
                look.path.isNotEmpty() -> drawn(look.path, wide, high)
                isLine(form) -> {
                    moveTo(0f, 0f)
                    lineTo(wide, high)
                }
                form in round -> addOval(RectF(0f, 0f, wide, high), Path.Direction.CW)
                form in rounded -> {
                    val corner =
                        minOf(wide, high) * if (form == "flowChartTerminator") 0.5f else bend.coerceAtMost(0.5f)
                    addRoundRect(RectF(0f, 0f, wide, high), corner, corner, Path.Direction.CW)
                }
                form in corners -> corners(corners.getValue(form)(bend), wide, high)
                form in ARROWS -> arrow(form, wide, high)
                else -> addRect(0f, 0f, wide, high, Path.Direction.CW)
            }
        }
    }

    private val ARROWS =
        setOf("rightArrow", "leftArrow", "upArrow", "downArrow", "homePlate", "chevron", "leftRightArrow")

    /** The head is as long as half of the smaller side. */
    private fun Path.arrow(
        form: String,
        wide: Float,
        high: Float,
    ) {
        val isStanding = form == "upArrow" || form == "downArrow"
        val head = (minOf(wide, high) / 2 / (if (isStanding) high else wide)).coerceAtMost(1f)
        val right = listOf(0f, 0.25f, 1 - head, 0.25f, 1 - head, 0f, 1f, 0.5f, 1 - head, 1f, 1 - head, 0.75f, 0f, 0.75f)
        val pairs = right.chunked(2)
        val points =
            when (form) {
                "leftArrow" -> pairs.flatMap { (x, y) -> listOf(1 - x, y) }
                "downArrow" -> pairs.flatMap { (x, y) -> listOf(y, x) }
                "upArrow" -> pairs.flatMap { (x, y) -> listOf(y, 1 - x) }
                "homePlate" -> listOf(0f, 0f, 1 - head, 0f, 1f, 0.5f, 1 - head, 1f, 0f, 1f)
                "chevron" -> listOf(0f, 0f, 1 - head, 0f, 1f, 0.5f, 1 - head, 1f, 0f, 1f, head, 0.5f)
                "leftRightArrow" ->
                    right.drop(4).dropLast(4) + pairs.drop(2).dropLast(2).flatMap { (x, y) -> listOf(1 - x, 1 - y) }
                else -> right
            }
        corners(points, wide, high)
    }

    private fun Path.corners(
        points: List<Float>,
        wide: Float,
        high: Float,
    ) {
        points.chunked(2).forEachIndexed { at, (x, y) ->
            if (at == 0) moveTo(x * wide, y * high) else lineTo(x * wide, y * high)
        }
        close()
    }

    private fun Path.drawn(
        steps: List<Stroke>,
        wide: Float,
        high: Float,
    ) = steps.forEach { step ->
        val at = step.points.mapIndexed { place, it -> it * if (place % 2 == 0) wide else high }
        when (step.kind) {
            'M' -> moveTo(at[0], at[1])
            'L' -> lineTo(at[0], at[1])
            'C' -> cubicTo(at[0], at[1], at[2], at[3], at[4], at[5])
            else -> close()
        }
    }
}
