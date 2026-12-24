package com.anthonyfu.model;

/** 集字格設定。直書由右至左，最左一列的下方可留白（落款）。 */
public class GridSettings {

    /** 格內輔助線。 */
    public enum Guide {
        CROSS("十字格"), NINE("九宮格");

        public final String label;

        Guide(String label) {
            this.label = label;
        }
    }

    /** 格子比例（寬:高）。 */
    public enum Ratio {
        SQUARE("1:1", 1f), TALL("1:1.5", 1.5f), DOUBLE("1:2", 2f);

        public final String label;
        /** 高度相對於寬度的倍數。 */
        public final float height;

        Ratio(String label, float height) {
            this.label = label;
            this.height = height;
        }
    }

    public static final int MAX_COLUMNS = 12;
    public static final int MAX_ROWS = 50;

    public int columns = 4;
    public int rows = 8;
    public int emptyRows = 4;
    public Guide guide = Guide.CROSS;
    public Ratio ratio = Ratio.SQUARE;

    public GridSettings copy() {
        GridSettings settings = new GridSettings();
        settings.columns = columns;
        settings.rows = rows;
        settings.emptyRows = emptyRows;
        settings.guide = guide;
        settings.ratio = ratio;
        return settings;
    }

    /** 空白行不會超過行數。 */
    public void setRows(int rows) {
        this.rows = rows;
        emptyRows = Math.min(emptyRows, rows);
    }

    /** 可填字的格數。 */
    public int capacity() {
        return columns * rows - emptyRows;
    }

    /** 某一列（0 為最右列）可填字的行數。 */
    public int filledRows(int column) {
        return column == columns - 1 ? rows - emptyRows : rows;
    }
}
