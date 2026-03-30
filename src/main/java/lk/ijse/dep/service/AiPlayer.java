package lk.ijse.dep.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class AiPlayer extends Player { //AI Player sub-class that extends the Player parent class

    private static final int SIMULATION_ITERATIONS = 600;
    // How may iterations the program runs, more simulations = stronger but slower
    private static final double UCT_CONSTANT = Math.sqrt(2);
    //the exploration parameter used in the UCT formula inside MCTS (√2 is a common default)

    private final Random random = new Random();
    //random number generator used if MCTS fails or returns an illegal column.

    public AiPlayer(Board board) {
        super(board);
    }

    @Override
    public void movePiece(int col) {
        MctsAlgorithm mcts = new MctsAlgorithm(SIMULATION_ITERATIONS, UCT_CONSTANT);
        //Create MCTS instance using configured iteration count and UCT constant.
        int bestCol = mcts.findBestMove(getBoard());
        //Ask MCTS for bestCol by calling findBestMove(board)

        if (bestCol < 0 || !getBoard().isLegalMove(bestCol)) {
            do {
                bestCol = random.nextInt(Board.NUM_OF_COLS);
            } while (!getBoard().isLegalMove(bestCol));
        }
        //if bestCol is invalid (< 0 or column now illegal), choose a random legal column

        getBoard().updateMove(bestCol, Piece.GREEN);
        //Place the AI piece: updateMove(bestCol, Piece.GREEN) — this drops a green piece into the lowest empty row of that column
        getBoard().getBoardUI().update(bestCol, false);
        //Notify UI: boardUI.update(bestCol, false) — false means AI move.

        Winner winner = getBoard().findWinner();
        if (winner.getWinningPiece() == Piece.GREEN || winner.getWinningPiece() == Piece.BLUE) {
            getBoard().getBoardUI().notifyWinner(winner);
        } else if (!getBoard().existLegalMoves()) {
            getBoard().getBoardUI().notifyWinner(new Winner(Piece.EMPTY));
        }
        //Check winner/draw and call notifyWinner appropriately
    }

    @Override
    public void notifyWinner(Winner winner) {
    }
    //empty — AI doesn’t need to do anything special here. Method exists because Player defines it.

    private static class MctsAlgorithm { //the Monte Carlo Tree Search driver

        private final int iterations; //how many MCTS iterations to run.
        private final double c; //UCT exploration constant
        private final Random rnd = new Random(); //RNG used during random playouts.

        public MctsAlgorithm(int iterations, double c) {
            this.iterations = iterations;
            this.c = c;
        }

        public int findBestMove(Board board) {
            Node root = new Node(board.getPieces(), Piece.GREEN);
            //new Node(board.getPieces(), Piece.GREEN) copies the current board state into the root node and
            //sets playerToMove = GREEN (AI). This assumes it is AI’s turn to move when MCTS is called
            root.initializeUntriedMoves();
            //Adds available legal moves UntriedMoves() list

            for (int i = 0; i < iterations; i++) {
                Node node = root;
                while (!node.hasUntriedMoves() && !node.isTerminal()) {
                    node = node.selectChildWithUCT(c);
                }
                if (node.hasUntriedMoves() && !node.isTerminal()) {
                    node = node.expandOne();
                }
                Piece winner = simulateRandomPlayout(node);
                node.backpropagate(winner);
            }
            /**
             * Main loop (repeated iterations times):
             * Selection: descend from root via selectChildWithUCT(c) until reaching a node that has untried moves or is terminal.
             * Expansion: if that node has untried moves and is not terminal → expandOne() creates a new child by applying one of the untried moves.
             * Simulation: simulateRandomPlayout(node) plays a random game from the node’s state until terminal, returning the winner.
             * Backpropagation: node.backpropagate(winner) updates visits and wins for nodes up to the root
             */

            Node bestChild = null;
            int bestCol = -1;
            int maxVisits = -1;
            for (Node child : root.children) {
                if (child.visits > maxVisits) {
                    maxVisits = child.visits;
                    bestChild = child;
                    bestCol = child.moveCol;
                }
            }
            //Choose move: after iterations, pick the root child with the most visits (not highest win-rate).
            //Return that child’s moveCol. The reason the child wwith the most visits is selected is because
            //that tends to show the most reliable preference that is most likely to win
            return bestCol;
        }

        private Piece simulateRandomPlayout(Node node) {
            Piece[][] state = node.copyState();
            Piece playerToMove = node.playerToMove;

            Piece immediate = Node.checkWinnerStatic(state);
            if (immediate != null && immediate != Piece.EMPTY) {
                return immediate;
            }

            while (true) {
                List<Integer> legalCols = Node.getLegalMovesStatic(state);
                if (legalCols.isEmpty()) {
                    return Piece.EMPTY;
                }
                int chosenCol = legalCols.get(rnd.nextInt(legalCols.size()));
                int row = Node.findNextAvailableSpotStatic(state, chosenCol);
                if (row == -1) {
                    continue;
                }
                state[chosenCol][row] = playerToMove;

                Piece w = Node.checkWinnerStatic(state);
                if (w != null && w != Piece.EMPTY) {
                    return w;
                }
                playerToMove = (playerToMove == Piece.GREEN) ? Piece.BLUE : Piece.GREEN;
            }
        }
        // Creates a temporary copy of the board and plays a full random game on it.
        //This is used as part of the Monte Carlo Tree Search simulation step.
        //This is used to estimate how good a move is by simulating many “what if” games to the end.
        //None of this affects the real game board.
    }

    private static class Node {

        private final Piece[][] state;
        private final Piece playerToMove;
        private final Node parent;
        private final int moveCol;
        private final List<Integer> untriedMoves = new ArrayList<>();
        private final List<Node> children = new ArrayList<>();
        private int visits = 0;
        private double wins = 0.0;
        /**
         * state — a full copy of the board at this node (Piece[][]).
         * playerToMove — whose turn it is at that state.
         * parent — parent node in the tree.
         * moveCol — the column that was played to reach this node (root uses -1).
         * untriedMoves — legal moves from this node that have not been expanded yet.
         * children — expanded children nodes.
         * visits — how many simulations passed through this node.
         * wins — cumulative score (higher means better for AI).
         */

        public Node(Piece[][] currentState, Piece playerToMove) {
            this.state = copyArray(currentState);
            this.playerToMove = playerToMove;
            this.parent = null;
            this.moveCol = -1;
        }

        private Node(Piece[][] state, Piece playerToMove, Node parent, int moveCol) {
            this.state = state;
            this.playerToMove = playerToMove;
            this.parent = parent;
            this.moveCol = moveCol;
        }

        public void initializeUntriedMoves() {
            List<Integer> legal = getLegalMovesStatic(this.state);
            untriedMoves.clear();
            untriedMoves.addAll(legal);
        }
        //fills untriedMoves with legal columns from this node’s state.

        public boolean hasUntriedMoves() {
            return !untriedMoves.isEmpty();
        }

        public boolean isTerminal() {
            Piece w = checkWinnerStatic(state);
            if (w != null && w != Piece.EMPTY) return true;
            return getLegalMovesStatic(state).isEmpty();
        }
        //hasUntriedMoves() true → expansion is possible.
        //isTerminal() true → node is a finished game (someone already won or there are no legal moves)

        public Node selectChildWithUCT(double c) {
            Node selected = null;
            double bestValue = Double.NEGATIVE_INFINITY;
            for (Node child : children) {
                double exploitation = (child.visits == 0) ? 0.0 : (child.wins / child.visits);
                double exploration = (child.visits == 0) ? Double.POSITIVE_INFINITY
                        : c * Math.sqrt(Math.log(this.visits) / child.visits);
                double uctValue = exploitation + exploration;
                if (uctValue > bestValue) {
                    bestValue = uctValue;
                    selected = child;
                }
            }
            return selected;
        }
        //This method chooses which child node the AI should explore next in the MCTS tree.
        /**
         *Exploitation — pick moves that already look good (They won a lot in previous simulations)
         * Exploration — try out moves that haven’t been tested much (They might be good, but the AI doesn’t know yet)
         */

        public Node expandOne() { //add one child by applying an untried move
            int idx = (int) (Math.random() * untriedMoves.size());
            int col = untriedMoves.remove(idx);
            Piece[][] childState = copyArray(this.state);
            int row = findNextAvailableSpotStatic(childState, col);
            childState[col][row] = this.playerToMove;
            Piece nextPlayer = (this.playerToMove == Piece.GREEN) ? Piece.BLUE : Piece.GREEN;
            Node child = new Node(childState, nextPlayer, this, col);
            child.initializeUntriedMoves();
            this.children.add(child);
            return child;
        }
        /**
         * Pick a random untried column from untriedMoves (and remove it from the list).
         * Copy current state, find next available row in chosen column, place playerToMove piece there.
         * Create a child node with the new state and the next player to move (switch turns).
         * Initialize its untriedMoves and add it to children.
         * Return the newly created child node (this becomes the node for simulation).
         * Note: Math.random() is used here while rnd exists — works fine but inconsistent
         */

        public void backpropagate(Piece winner) { //propagate simulation result up the tree
            Node node = this;
            while (node != null) {
                node.visits++;
                if (winner == Piece.GREEN) {
                    node.wins += 1.0;
                } else if (winner == Piece.EMPTY) {
                    node.wins += 0.5;
                } else {
                    node.wins += 0.0;
                }
                node = node.parent;
            }
        }
        /**
         * Starting from the node used in simulation, walk up to the root.
         * Increment visits for each node on the path.
         * Add to wins:
         * +1.0 if AI (GREEN) won the simulated game
         * +0.5 if draw
         * +0.0 if human (BLUE) won
         * Why: This scoring makes wins/visits approximate expected value for AI: higher is better for GREEN
         */

        public Piece[][] copyState() {
            return copyArray(state);
        }

        private static Piece[][] copyArray(Piece[][] src) {
            int cols = src.length;
            int rows = src[0].length;
            Piece[][] dst = new Piece[cols][rows];
            for (int c = 0; c < cols; c++) {
                for (int r = 0; r < rows; r++) {
                    dst[c][r] = src[c][r];
                }
            }
            return dst;
        }
        //Copies the Piece[][] so each node owns its state arrays
        //This is done so simulations and child expansions don't mutate other nodes.

        private static List<Integer> getLegalMovesStatic(Piece[][] state) {
            List<Integer> legal = new ArrayList<>();
            for (int c = 0; c < state.length; c++) {
                if (findNextAvailableSpotStatic(state, c) != -1) {
                    legal.add(c);
                }
            }
            return legal;
        }
        //Iterates columns and returns those with an available spot (findNextAvailableSpotStatic != -1).

        private static int findNextAvailableSpotStatic(Piece[][] state, int col) {
            for (int r = 0; r < state[0].length; r++) {
                if (state[col][r] == Piece.EMPTY) return r;
            }
            return -1;
        }
        //Scans rows from 0 up and returns the first EMPTY row index; returns -1 if column full.

        private static Piece checkWinnerStatic(Piece[][] state) {
            int cols = state.length;      // NUM_OF_COLS
            int rows = state[0].length;   // NUM_OF_ROWS

            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols - 3; c++) {
                    Piece p = state[c][r];
                    if (p != Piece.EMPTY &&
                            p == state[c + 1][r] &&
                            p == state[c + 2][r] &&
                            p == state[c + 3][r]) {
                        return p;
                    }
                }
            }

            for (int c = 0; c < cols; c++) {
                for (int r = 0; r < rows - 3; r++) {
                    Piece p = state[c][r];
                    if (p != Piece.EMPTY &&
                            p == state[c][r + 1] &&
                            p == state[c][r + 2] &&
                            p == state[c][r + 3]) {
                        return p;
                    }
                }
            }

            return Piece.EMPTY;
        }
        /**
         * Horizontal loop:
         * For each row r, for each column c such that c..c+3 fit,
         * If state[c][r] == state[c+1][r] == state[c+2][r] == state[c+3][r] != EMPTY → return that Piece.
         * Vertical loop:
         * For each column c, for each row r such that r..r+3 fit,
         * If state[c][r] == state[c][r+1] == state[c][r+2] == state[c][r+3] != EMPTY → return that Piece.
         * If no winner found → return Piece.EMPTY
         */
    }
}
