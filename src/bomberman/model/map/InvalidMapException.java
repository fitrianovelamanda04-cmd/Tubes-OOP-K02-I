package bomberman.model.map;

import java.util.List;

public class InvalidMapException extends MapException {
    private static final long serialVersionUID = 1L;

    private final transient List<String> errors;

    public InvalidMapException(String message) {
        super(message);
        this.errors = List.of(message);
    }

    public InvalidMapException(List<String> errors) {
        super(format(errors));
        this.errors = List.copyOf(errors);
    }

    public List<String> errors() {
        return errors;
    }

    private static String format(List<String> errors) {
        StringBuilder sb = new StringBuilder("Map tidak valid (" + errors.size() + " masalah):");
        for (String e : errors) {
            sb.append("\n - ").append(e);
        }
        return sb.toString();
    }
}