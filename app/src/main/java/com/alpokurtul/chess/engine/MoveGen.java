package com.alpokurtul.chess.engine;

import java.util.ArrayList;
import java.util.List;

/** Hamle üretimi, şah tespiti ve legal hamle filtresi. */
public final class MoveGen {
    private static final int[][] KNIGHT_STEPS = {
            {1, 2}, {2, 1}, {2, -1}, {1, -2}, {-1, -2}, {-2, -1}, {-2, 1}, {-1, 2}
    };
    private static final int[][] KING_STEPS = {
            {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}
    };
    private static final int[][] BISHOP_DIRS = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    private static final int[][] ROOK_DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final int[] PROMOTION_TYPES = {Piece.QUEEN, Piece.ROOK, Piece.BISHOP, Piece.KNIGHT};

    private MoveGen() {
    }

    /** Sıradaki tarafın kendi şahını bırakmayan tüm hamleleri. */
    public static List<Move> legalMoves(Board board) {
        return filterLegal(board, pseudoLegal(board, false));
    }

    /** Yalnızca legal yakalamalar ve terfiler (arama için). */
    public static List<Move> legalCaptures(Board board) {
        return filterLegal(board, pseudoLegal(board, true));
    }

    private static List<Move> filterLegal(Board board, List<Move> pseudo) {
        int us = board.side();
        List<Move> legal = new ArrayList<>(pseudo.size());
        for (Move move : pseudo) {
            if (!inCheck(board.make(move), us)) {
                legal.add(move);
            }
        }
        return legal;
    }

    /** Verilen rengin şahı tehdit altında mı? */
    public static boolean inCheck(Board board, int color) {
        int king = findKing(board, color);
        return king >= 0 && isAttacked(board, king, -color);
    }

    /** Kare, verilen renkteki herhangi bir taş tarafından saldırılıyor mu? */
    public static boolean isAttacked(Board board, int square, int byColor) {
        int rank = Board.rankOf(square);
        int file = Board.fileOf(square);

        int pawnRank = rank - byColor;
        if (pawnRank >= 0 && pawnRank <= 7) {
            int pawn = Piece.make(Piece.PAWN, byColor);
            for (int df = -1; df <= 1; df += 2) {
                int pf = file + df;
                if (pf >= 0 && pf <= 7 && board.get(Board.square(pf, pawnRank)) == pawn) {
                    return true;
                }
            }
        }

        int knight = Piece.make(Piece.KNIGHT, byColor);
        for (int[] step : KNIGHT_STEPS) {
            int nf = file + step[0];
            int nr = rank + step[1];
            if (inBounds(nf, nr) && board.get(Board.square(nf, nr)) == knight) {
                return true;
            }
        }

        int king = Piece.make(Piece.KING, byColor);
        for (int[] step : KING_STEPS) {
            int nf = file + step[0];
            int nr = rank + step[1];
            if (inBounds(nf, nr) && board.get(Board.square(nf, nr)) == king) {
                return true;
            }
        }

        for (int[] dir : BISHOP_DIRS) {
            if (rayHits(board, rank, file, dir, byColor, Piece.BISHOP, Piece.QUEEN)) {
                return true;
            }
        }
        for (int[] dir : ROOK_DIRS) {
            if (rayHits(board, rank, file, dir, byColor, Piece.ROOK, Piece.QUEEN)) {
                return true;
            }
        }
        return false;
    }

    private static boolean rayHits(Board board, int rank, int file, int[] dir, int byColor, int typeA, int typeB) {
        int nf = file + dir[0];
        int nr = rank + dir[1];
        while (inBounds(nf, nr)) {
            int piece = board.get(Board.square(nf, nr));
            if (piece != Piece.EMPTY) {
                return Piece.color(piece) == byColor
                        && (Piece.type(piece) == typeA || Piece.type(piece) == typeB);
            }
            nf += dir[0];
            nr += dir[1];
        }
        return false;
    }

    private static int findKing(Board board, int color) {
        int king = Piece.make(Piece.KING, color);
        for (int square = 0; square < 64; square++) {
            if (board.get(square) == king) {
                return square;
            }
        }
        return -1;
    }

    private static boolean inBounds(int file, int rank) {
        return file >= 0 && file <= 7 && rank >= 0 && rank <= 7;
    }

    /** Legal olması gerekmeyen hamleler. capturesOnly doğruysa yalnızca yakalama ve terfiler. */
    static List<Move> pseudoLegal(Board board, boolean capturesOnly) {
        List<Move> moves = new ArrayList<>(48);
        int us = board.side();
        for (int square = 0; square < 64; square++) {
            int piece = board.get(square);
            if (piece == Piece.EMPTY || Piece.color(piece) != us) {
                continue;
            }
            switch (Piece.type(piece)) {
                case Piece.PAWN:
                    pawnMoves(board, square, us, capturesOnly, moves);
                    break;
                case Piece.KNIGHT:
                    stepMoves(board, square, us, KNIGHT_STEPS, capturesOnly, moves);
                    break;
                case Piece.BISHOP:
                    slideMoves(board, square, us, BISHOP_DIRS, capturesOnly, moves);
                    break;
                case Piece.ROOK:
                    slideMoves(board, square, us, ROOK_DIRS, capturesOnly, moves);
                    break;
                case Piece.QUEEN:
                    slideMoves(board, square, us, BISHOP_DIRS, capturesOnly, moves);
                    slideMoves(board, square, us, ROOK_DIRS, capturesOnly, moves);
                    break;
                case Piece.KING:
                    stepMoves(board, square, us, KING_STEPS, capturesOnly, moves);
                    if (!capturesOnly) {
                        castleMoves(board, us, moves);
                    }
                    break;
                default:
                    break;
            }
        }
        return moves;
    }

    private static void pawnMoves(Board board, int from, int us, boolean capturesOnly, List<Move> out) {
        int rank = Board.rankOf(from);
        int file = Board.fileOf(from);
        int startRank = us == Piece.WHITE ? 1 : 6;
        int promotionRank = us == Piece.WHITE ? 7 : 0;
        int nextRank = rank + us;

        int ahead = Board.square(file, nextRank);
        if (board.get(ahead) == Piece.EMPTY) {
            if (nextRank == promotionRank) {
                addPromotions(from, ahead, false, out);
            } else if (!capturesOnly) {
                out.add(new Move(from, ahead, 0, 0));
                int twoAhead = Board.square(file, rank + 2 * us);
                if (rank == startRank && board.get(twoAhead) == Piece.EMPTY) {
                    out.add(new Move(from, twoAhead, 0, Move.DOUBLE_PUSH));
                }
            }
        }

        for (int df = -1; df <= 1; df += 2) {
            int nf = file + df;
            if (nf < 0 || nf > 7) {
                continue;
            }
            int to = Board.square(nf, nextRank);
            int target = board.get(to);
            if (target != Piece.EMPTY && Piece.color(target) != us) {
                if (nextRank == promotionRank) {
                    addPromotions(from, to, true, out);
                } else {
                    out.add(new Move(from, to, 0, Move.CAPTURE));
                }
            } else if (target == Piece.EMPTY && to == board.enPassantSquare()) {
                out.add(new Move(from, to, 0, Move.CAPTURE | Move.EN_PASSANT));
            }
        }
    }

    private static void addPromotions(int from, int to, boolean capture, List<Move> out) {
        int flags = capture ? Move.CAPTURE : 0;
        for (int type : PROMOTION_TYPES) {
            out.add(new Move(from, to, type, flags));
        }
    }

    private static void stepMoves(Board board, int from, int us, int[][] steps, boolean capturesOnly, List<Move> out) {
        int rank = Board.rankOf(from);
        int file = Board.fileOf(from);
        for (int[] step : steps) {
            int nf = file + step[0];
            int nr = rank + step[1];
            if (!inBounds(nf, nr)) {
                continue;
            }
            int to = Board.square(nf, nr);
            int target = board.get(to);
            if (target == Piece.EMPTY) {
                if (!capturesOnly) {
                    out.add(new Move(from, to, 0, 0));
                }
            } else if (Piece.color(target) != us) {
                out.add(new Move(from, to, 0, Move.CAPTURE));
            }
        }
    }

    private static void slideMoves(Board board, int from, int us, int[][] dirs, boolean capturesOnly, List<Move> out) {
        int rank = Board.rankOf(from);
        int file = Board.fileOf(from);
        for (int[] dir : dirs) {
            int nf = file + dir[0];
            int nr = rank + dir[1];
            while (inBounds(nf, nr)) {
                int to = Board.square(nf, nr);
                int target = board.get(to);
                if (target == Piece.EMPTY) {
                    if (!capturesOnly) {
                        out.add(new Move(from, to, 0, 0));
                    }
                } else {
                    if (Piece.color(target) != us) {
                        out.add(new Move(from, to, 0, Move.CAPTURE));
                    }
                    break;
                }
                nf += dir[0];
                nr += dir[1];
            }
        }
    }

    private static void castleMoves(Board board, int us, List<Move> out) {
        int home = us == Piece.WHITE ? 4 : 60;
        int enemy = -us;
        if (board.get(home) != Piece.make(Piece.KING, us) || isAttacked(board, home, enemy)) {
            return;
        }
        int rook = Piece.make(Piece.ROOK, us);
        int rights = board.castlingRights();
        int kingSide = us == Piece.WHITE ? Board.CASTLE_WK : Board.CASTLE_BK;
        int queenSide = us == Piece.WHITE ? Board.CASTLE_WQ : Board.CASTLE_BQ;

        if ((rights & kingSide) != 0
                && board.get(home + 3) == rook
                && board.get(home + 1) == Piece.EMPTY
                && board.get(home + 2) == Piece.EMPTY
                && !isAttacked(board, home + 1, enemy)
                && !isAttacked(board, home + 2, enemy)) {
            out.add(new Move(home, home + 2, 0, Move.CASTLE));
        }

        if ((rights & queenSide) != 0
                && board.get(home - 4) == rook
                && board.get(home - 1) == Piece.EMPTY
                && board.get(home - 2) == Piece.EMPTY
                && board.get(home - 3) == Piece.EMPTY
                && !isAttacked(board, home - 1, enemy)
                && !isAttacked(board, home - 2, enemy)) {
            out.add(new Move(home, home - 2, 0, Move.CASTLE));
        }
    }
}
