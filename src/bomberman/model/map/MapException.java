package bomberman.model.map;

public class MapException extends Exception {
    private static final long serialVersionUID = 1L;

    public MapException(String message) {
        super(message);
    }

    public MapException(String message, Throwable cause) {
        super(message, cause);
    }
}