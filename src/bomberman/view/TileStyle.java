package bomberman.view;

import bomberman.model.environment.LavaTile;
import bomberman.model.map.Block;
import bomberman.model.map.DestructibleBlock;
import bomberman.model.map.FloorTile;
import bomberman.model.map.IndestructibleBlock;
import bomberman.model.map.ReinforcedBlock;
import bomberman.model.map.Tile;

final class TileStyle {

    private TileStyle() { }

    static ScreenBuffer.Cell cellFor(Tile tile) {
        if (tile instanceof LavaTile lava) {
            return switch (lava.state()) {
                case DORMANT  -> new ScreenBuffer.Cell('H', AnsiColor.RED);
                case WARNING  -> new ScreenBuffer.Cell('H', AnsiColor.YELLOW);
                case ERUPTING -> new ScreenBuffer.Cell('H', AnsiColor.BRIGHT_RED);
            };
        }
        if (tile instanceof Block block) {
            if (!block.isActive()) {
                return floor();
            }
            if (tile instanceof IndestructibleBlock) {
                return new ScreenBuffer.Cell('#', AnsiColor.GRAY);
            }
            if (tile instanceof DestructibleBlock) {
                return new ScreenBuffer.Cell('D', AnsiColor.BROWN);
            }
            if (tile instanceof ReinforcedBlock) {
                return new ScreenBuffer.Cell('R', AnsiColor.CYAN);
            }
        }
        if (tile instanceof FloorTile) {
            return floor();
        }
        return new ScreenBuffer.Cell(tile.symbol(), AnsiColor.WHITE);
    }

    private static ScreenBuffer.Cell floor() {
        return new ScreenBuffer.Cell('.', AnsiColor.GRAY);
    }
}