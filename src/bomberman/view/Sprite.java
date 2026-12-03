package bomberman.view;

import bomberman.model.Position;
import java.util.Objects;

public record Sprite(Position position, char symbol, AnsiColor color, int layer) {
    public static final int LAYER_ITEM = 10;
    public static final int LAYER_BOMB = 20;
    public static final int LAYER_ENEMY = 30;
    public static final int LAYER_PLAYER = 80;
    public static final int LAYER_EXPLOSION = 60;
    public static final int LAYER_WARNING = 70;

    public Sprite {
        Objects.requireNonNull(position, "position");
        if (color == null) {
            color = AnsiColor.DEFAULT;
        }
    }

    public static Sprite player(Position p)    { return new Sprite(p, 'P', AnsiColor.GREEN, LAYER_PLAYER); }
    public static Sprite playerOne(Position p) { return new Sprite(p, '1', AnsiColor.GREEN, LAYER_PLAYER); }
    public static Sprite playerTwo(Position p) { return new Sprite(p, '2', AnsiColor.BLUE, LAYER_PLAYER); }
    public static Sprite overlap(Position p)   { return new Sprite(p, '&', AnsiColor.MAGENTA, LAYER_PLAYER); }
    public static Sprite enemy(Position p)     { return new Sprite(p, 'E', AnsiColor.MAGENTA, LAYER_ENEMY); }
    public static Sprite chaseEnemy(Position p) { return new Sprite(p, 'C', AnsiColor.BRIGHT_RED, LAYER_ENEMY); }
    public static Sprite boss(Position p)      { return new Sprite(p, 'B', AnsiColor.BRIGHT_RED, LAYER_ENEMY); }
    public static Sprite bomb(Position p)      { return new Sprite(p, 'o', AnsiColor.WHITE, LAYER_BOMB); }
    public static Sprite explosion(Position p) { return new Sprite(p, '*', AnsiColor.ORANGE, LAYER_EXPLOSION); }
    public static Sprite warning(Position p)   { return new Sprite(p, '!', AnsiColor.YELLOW, LAYER_WARNING); }

    public static Sprite powerUp(Position p, char symbol) {
        return new Sprite(p, symbol, AnsiColor.CYAN, LAYER_ITEM);
    }
}
