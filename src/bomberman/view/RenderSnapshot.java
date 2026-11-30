package bomberman.view;

import bomberman.model.map.GameMap;
import java.util.List;
import java.util.Objects;

public record RenderSnapshot(GameMap map, List<Sprite> sprites, HudInfo hud) {

    public RenderSnapshot {
        Objects.requireNonNull(map, "map");
        Objects.requireNonNull(hud, "hud");
        sprites = List.copyOf(Objects.requireNonNull(sprites, "sprites"));
    }
}