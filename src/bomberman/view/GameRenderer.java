package bomberman.view;
public interface GameRenderer extends AutoCloseable {
    void init();
    void render(RenderSnapshot snapshot);
    @Override
    void close();
}