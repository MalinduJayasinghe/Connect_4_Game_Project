package lk.ijse.dep.service;

public interface Board {


    int NUM_OF_ROWS = 5;
    int NUM_OF_COLS = 6;

    boolean isLegalMove(int col);
    boolean isBoardFull();
    boolean addPiece(int col, Piece piece);
    Piece[][] getPieces();
    Winner findWinner();

    void updateMove(int col, Piece move);
    boolean existLegalMoves();
    BoardUI getBoardUI();

    void updateMove(int col, int row, Piece move);
}
