package com.anthonyfu.model

import kotlinx.serialization.Serializable

/** 集字格的格內輔助線。 */
enum class GuideStyle(val label: String) { CROSS("十字格"), NINE("九宮格") }

/** 格子比例（寬:高）；height 為高度相對於寬度的倍數。 */
enum class CellRatio(val label: String, val height: Float) {
    SQUARE("1:1", 1f), TALL("1:1.5", 1.5f), DOUBLE("1:2", 2f)
}

/** 集字格設定。直書由右至左，最左一列的下方可留白（落款）。 */
@Serializable
data class GridSettings(
    val columns: Int = 4,
    val rows: Int = 8,
    val emptyRows: Int = 4,
    val guide: GuideStyle = GuideStyle.CROSS,
    val ratio: CellRatio = CellRatio.SQUARE,
) {
    /** 可填字的格數。 */
    val capacity get() = columns * rows - emptyRows

    /** 空白行不會超過行數。 */
    fun withRows(rows: Int) = copy(rows = rows, emptyRows = minOf(emptyRows, rows))

    /** 某一列（0 為最右列）可填字的行數。 */
    fun filledRows(column: Int) = if (column == columns - 1) rows - emptyRows else rows

    companion object {
        val COLUMN_RANGE = 1..12
        val ROW_RANGE = 1..50
    }
}
