package com.alpokurtul.chess.engine;

import java.util.List;

/** Standart cebir notasyonu (SAN): Nf3, exd5, O-O, e8=Q+, Qxf7#. */
public final class San {
    private San() {
    }

    public static String of(Board board, Move move) {
        return of(board, move, MoveGen.legalMoves(board));
    }

    /** {@code legal}, {@code board} için legal hamlelerin listesi olmalıdır (ayrımlaştırma için). */
    public static String of(Board board, Move move, List<Move> legal) {
        StringBuilder sb = new StringBuilder();
        int type = Piece.type(board.get(move.from));

        if (move.isCastle()) {
            sb.append(move.to > move.from ? "O-O" : "O-O-O");
        } else if (type == Piece.PAWN) {
            if (move.isCapture()) {
                sb.append(fileChar(move.from)).append('x');
            }
            sb.append(Board.squareName(move.to));
            if (move.promotion != 0) {
                sb.append('=').append(Piece.letter(move.promotion));
            }
        } else {
            sb.append(Piece.letter(type));
            sb.append(disambiguation(board, move, type, legal));
            if (move.isCapture()) {
                sb.append('x');
            }
            sb.append(Board.squareName(move.to));
        }

        Board after = board.make(move);
        if (MoveGen.inCheck(after, after.side())) {
            sb.append(MoveGen.legalMoves(after).isEmpty() ? '#' : '+');
        }
        return sb.toString();
    }

    private static String disambiguation(Board board, Move move, int type, List<Move> legal) {
        boolean other = false;
        boolean sameFile = false;
        boolean sameRank = false;
        for (Move candidate : legal) {
            if (candidate.to != move.to || candidate.from == move.from
                    || Piece.type(board.get(candidate.from)) != type) {
                continue;
            }
            other = true;
            if (Board.fileOf(candidate.from) == Board.fileOf(move.from)) {
                sameFile = true;
            }
            if (Board.rankOf(candidate.from) == Board.rankOf(move.from)) {
                sameRank = true;
            }
        }
        if (!other) {
            return "";
        }
        if (!sameFile) {
            return String.valueOf(fileChar(move.from));
        }
        if (!sameRank) {
            return String.valueOf(rankChar(move.from));
        }
        return Board.squareName(move.from);
    }

    private static char fileChar(int square) {
        return (char) ('a' + Board.fileOf(square));
    }

    private static char rankChar(int square) {
        return (char) ('1' + Board.rankOf(square));
    }
}
