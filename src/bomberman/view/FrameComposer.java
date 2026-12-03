package bomberman.view;

import bomberman.model.Position;
import bomberman.model.map.GameMap;
import java.util.Comparator;
import java.util.List;

public final class FrameComposer {

    static final int TITLE_ROW = 0;
    static final int HUD_ROW = 1;
    static final int MAP_TOP = 3;
    static final int MAP_LEFT = 2;
    static final int TILE_WIDTH = 2;

    private static final String LEGEND_1 = "# keras  D hancur  R reinforced  H lava  X pintu keluar";
    private static final String LEGEND_2 = "P player  E patrol  C chase  B boss  o bom  * ledakan  ! peringatan";
    private static final String LEGEND_MULTI = "1 P1  2 P2  & overlap  E patrol  C chase  B boss  o bom  * ledakan  ! peringatan";
    private static final String LEGEND_3 = "+ f s r h : power-up  ~ lava bersiap  ^ lava meletus";

    private FrameComposer() { }

    public static ScreenBuffer compose(RenderSnapshot snapshot) {
        GameMap map = snapshot.map();
        int legendWidth = Math.max(LEGEND_1.length(), LEGEND_2.length());
        if (snapshot.hud().isMultiplayer()) {
            legendWidth = Math.max(legendWidth, LEGEND_MULTI.length());
        }
        int cols = Math.max(MAP_LEFT + map.cols() * TILE_WIDTH + 2, MAP_LEFT + legendWidth + 2);
        if (snapshot.hud().isMultiplayer()) {
            cols = Math.max(cols, 76);
        }
        int rows = MAP_TOP + map.rows() + 6;
        ScreenBuffer buf = new ScreenBuffer(rows, cols);

        drawTitle(buf, map);
        drawHud(buf, snapshot.hud());
        drawMap(buf, map);
        drawSprites(buf, snapshot.sprites());
        drawLegend(buf, map, snapshot.hud());
        drawStatus(buf, map, snapshot.hud());
        return buf;
    }

    private static void drawTitle(ScreenBuffer buf, GameMap map) {
        buf.putText(TITLE_ROW, MAP_LEFT, "NANGOR BLAST", AnsiColor.ORANGE);
        buf.putText(TITLE_ROW, MAP_LEFT + 14, "- " + map.name().replace(".txt", ""), AnsiColor.GRAY);
    }

    private static void drawHud(ScreenBuffer buf, HudInfo hud) {
        int col = MAP_LEFT;
        if (hud.isMultiplayer()) {
            col = label(buf, col, "P1 ", hud.lives() + "L " + hud.selectedBomb(), AnsiColor.GREEN);
            col = label(buf, col, "P2 ", hud.playerTwoLives() + "L " + hud.playerTwoBomb(), AnsiColor.BLUE);
            col = label(buf, col, "Skor ", String.format("%05d", hud.score()), AnsiColor.YELLOW);
            label(buf, col, "Waktu ", hud.formattedTime(), hud.timeLeftSeconds() <= 30 ? AnsiColor.BRIGHT_RED : AnsiColor.WHITE);
            return;
        }
        col = label(buf, col, "Nyawa ", String.valueOf(hud.lives()), hud.lives() <= 1 ? AnsiColor.BRIGHT_RED : AnsiColor.GREEN);
        col = label(buf, col, "Skor ", String.format("%05d", hud.score()), AnsiColor.YELLOW);
        col = label(buf, col, "Waktu ", hud.formattedTime(), hud.timeLeftSeconds() <= 30 ? AnsiColor.BRIGHT_RED : AnsiColor.WHITE);
        label(buf, col, "Bom ", hud.selectedBomb(), AnsiColor.CYAN);
    }

    private static int label(ScreenBuffer buf, int col, String name, String value, AnsiColor valueColor) {
        buf.putText(HUD_ROW, col, name, AnsiColor.GRAY);
        buf.putText(HUD_ROW, col + name.length(), value, valueColor);
        return col + name.length() + value.length() + 3;
    }

    private static void drawMap(ScreenBuffer buf, GameMap map) {
        for (int r = 0; r < map.rows(); r++) {
            for (int c = 0; c < map.cols(); c++) {
                ScreenBuffer.Cell cell = TileStyle.cellFor(map.getTile(new Position(r, c)));
                put(buf, r, c, cell.ch(), cell.color());
            }
        }
        for (Position exit : map.exits()) {
            put(buf, exit.row(), exit.col(), 'X', AnsiColor.CYAN);
        }
    }

    private static void drawSprites(ScreenBuffer buf, List<Sprite> sprites) {
        sprites.stream()
            .sorted(Comparator.comparingInt(Sprite::layer))
            .forEach(s -> put(buf, s.position().row(), s.position().col(), s.symbol(), s.color()));
    }

    private static void put(ScreenBuffer buf, int row, int col, char ch, AnsiColor color) {
        buf.put(MAP_TOP + row, MAP_LEFT + col * TILE_WIDTH, ch, color);
    }

    private static void drawLegend(ScreenBuffer buf, GameMap map, HudInfo hud) {
        int top = MAP_TOP + map.rows() + 1;
        buf.putText(top, MAP_LEFT, LEGEND_1, AnsiColor.GRAY);
        buf.putText(top + 1, MAP_LEFT, hud.isMultiplayer() ? LEGEND_MULTI : LEGEND_2, AnsiColor.GRAY);
        buf.putText(top + 2, MAP_LEFT, LEGEND_3, AnsiColor.GRAY);
    }

    private static void drawStatus(ScreenBuffer buf, GameMap map, HudInfo hud) {
        buf.putText(MAP_TOP + map.rows() + 4, MAP_LEFT, hud.status(), AnsiColor.YELLOW);
    }
}
