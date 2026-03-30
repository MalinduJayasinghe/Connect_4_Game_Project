package lk.ijse.dep.service;

public class HumanPlayer extends Player {

    public HumanPlayer(Board board) {
        super(board);
    }

    @Override
    public void movePiece(int col) {
        if (getBoard().isLegalMove(col)) {

            getBoard().updateMove(col, Piece.BLUE);
            getBoard().getBoardUI().update(col, true);
            Winner winner = getBoard().findWinner();

            if (winner.getWinningPiece() == Piece.BLUE || winner.getWinningPiece() == Piece.GREEN) {

                getBoard().getBoardUI().notifyWinner(winner);
            } else {
                if (!getBoard().existLegalMoves()) {
                    getBoard().getBoardUI().notifyWinner(new Winner(Piece.EMPTY));
                }
            }
        }
    }

    @Override
    public void notifyWinner(Winner winner) {
    }
}
