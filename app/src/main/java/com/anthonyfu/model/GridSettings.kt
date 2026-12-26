package com.anthonyfu.model

import kotlinx.serialization.Serializable

/** 紙張：集字格（宣紙）或春聯（紅紙）。 */
enum class PaperKind(val label: String) { GRID("集字格"), COUPLET("春聯") }

/** 集字格的格內輔助線；NONE 為無框，也沒有格線。 */
enum class GuideStyle(val label: String) { CROSS("十字格"), NINE("九宮格"), NONE("無框") }

/** 格子比例（寬:高）；height 為高度相對於寬度的倍數。 */
enum class CellRatio(val label: String, val height: Float) {
    SQUARE("1:1", 1f), TALL("1:1.5", 1.5f), DOUBLE("1:2", 2f)
}

/** 春聯樣式：三聯式、二聯式（七言）、四字。 */
enum class CoupletKind(val label: String) { TRIPLE("三聯"), PAIR("二聯"), FOUR("四字") }

/** 橫批字數。 */
enum class BannerLength(val count: Int) {
    FOUR(4), SEVEN(7);

    val label get() = "$count 字"
}

/** 落款的行數。 */
enum class SignatureLines(val count: Int, val label: String) { ONE(1, "一行"), TWO(2, "二行") }

/** 集字格與春聯的設定。集字格直書由右至左，最左一列的下方可留白（落款）。 */
@Serializable
data class GridSettings(
    val paper: PaperKind = PaperKind.GRID,

    val columns: Int = 4,
    val rows: Int = 8,
    val emptyRows: Int = 4,
    val guide: GuideStyle = GuideStyle.CROSS,
    /** 無框時是否畫中心虛線。 */
    val showsCenterLine: Boolean = true,
    val ratio: CellRatio = CellRatio.SQUARE,

    /** 在空白行寫落款的小字。 */
    val signature: Boolean = false,
    val signatureLines: SignatureLines = SignatureLines.ONE,
    /** 落款沒有格子，只能選擇是否畫中心虛線。 */
    val showsSignatureLine: Boolean = true,
    /** 蓋上登入帳號的印章。 */
    val stampsSeals: Boolean = true,

    val couplet: CoupletKind = CoupletKind.TRIPLE,
    val banner: BannerLength = BannerLength.FOUR,
    /** 四字春聯的幅數。 */
    val strips: Int = 4,
) {
    /** 春聯沒有落款。 */
    val hasSignature get() = paper == PaperKind.GRID && signature

    /** 落款寫在空白行；還沒有留空白時先留幾行。 */
    fun withSignature(isOn: Boolean) =
        copy(signature = isOn, emptyRows = if (isOn && emptyRows == 0) minOf(GridSettings().emptyRows, rows) else emptyRows)

    /** 空白行不會超過行數。 */
    fun withRows(rows: Int) = copy(rows = rows, emptyRows = minOf(emptyRows, rows))

    companion object {
        val COLUMN_RANGE = 1..12
        val ROW_RANGE = 1..50
        val STRIP_RANGE = 1..8
    }
}
