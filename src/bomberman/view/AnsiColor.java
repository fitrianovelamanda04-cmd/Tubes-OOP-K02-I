package bomberman.view;
public enum AnsiColor {
    DEFAULT("\u001B[0m"),
    GRAY("\u001B[90m"),
    RED("\u001B[31m"),
    BRIGHT_RED("\u001B[1;91m"),
    GREEN("\u001B[1;32m"),
    YELLOW("\u001B[1;33m"),
    BLUE("\u001B[34m"),
    MAGENTA("\u001B[1;35m"),
    CYAN("\u001B[36m"),
    WHITE("\u001B[1;37m"),
    ORANGE("\u001B[38;5;208m"),
    BROWN("\u001B[38;5;137m");

    private final String code;

    AnsiColor(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}