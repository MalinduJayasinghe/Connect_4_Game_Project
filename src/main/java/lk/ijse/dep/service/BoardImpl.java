package lk.ijse.dep.service;

public class BoardImpl implements Board {

    private final Piece[][] pieces;
    private final BoardUI boardUI;

    public BoardImpl(BoardUI boardUI) {
        this.boardUI = boardUI;
        this.pieces = new Piece[NUM_OF_COLS][NUM_OF_ROWS];

        for (int col = 0; col < NUM_OF_COLS; col++) {
            for (int row = 0; row < NUM_OF_ROWS; row++) {
                pieces[col][row] = Piece.EMPTY;
            }
        }
    }

    public BoardUI getBoardUI() {
        return boardUI;
    }

    private int findNextAvailableSpot(int col) {
        for (int row = 0; row < NUM_OF_ROWS; row++) {
            if (pieces[col][row] == Piece.EMPTY) {
                return row;
            }
        }
        return -1;
    }

    @Override
    public boolean isLegalMove(int col) {
        return findNextAvailableSpot(col) != -1;
    }

    public boolean existLegalMoves() {
        for (int col = 0; col < NUM_OF_COLS; col++) {
            if (isLegalMove(col)) return true;
        }
        return false;
    }

    public void updateMove(int col, Piece move) {
        int row = findNextAvailableSpot(col);
        if (row != -1) {
            pieces[col][row] = move;
        }
    }

    @Override
    public boolean isBoardFull() {
        return !existLegalMoves();
    }

    @Override
    public boolean addPiece(int col, Piece piece) {
        if (!isLegalMove(col)) return false;
        updateMove(col, piece);
        return true;
    }

    @Override
    public Winner findWinner() {
        for (int row = 0; row < NUM_OF_ROWS; row++) {
            for (int col = 0; col < NUM_OF_COLS - 3; col++) {
                Piece current = pieces[col][row];
                if (current != Piece.EMPTY &&
                        current == pieces[col + 1][row] &&
                        current == pieces[col + 2][row] &&
                        current == pieces[col + 3][row]) {

                    return new Winner(current, col, row, col + 3, row);
                }
            }
        }

        for (int col = 0; col < NUM_OF_COLS; col++) {
            for (int row = 0; row < NUM_OF_ROWS - 3; row++) {
                Piece current = pieces[col][row];
                if (current != Piece.EMPTY &&
                        current == pieces[col][row + 1] &&
                        current == pieces[col][row + 2] &&
                        current == pieces[col][row + 3]) {

                    return new Winner(current, col, row, col, row + 3);
                }
            }
        }

        if (isBoardFull()) {
            return new Winner(Piece.EMPTY);
        }

        return new Winner(Piece.EMPTY);
    }

    @Override
    public Piece[][] getPieces() {
        return pieces;
    }

    @Override
    public void updateMove(int col, int row, Piece move) {

        pieces[col][row] = move;
    }
}
