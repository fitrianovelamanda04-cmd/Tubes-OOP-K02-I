package bomberman.model;

public record Position(int row, int col) {
    public Position plus(int dRow, int dCol) {
        return new Position(row + dRow, col + dCol);
    }
}