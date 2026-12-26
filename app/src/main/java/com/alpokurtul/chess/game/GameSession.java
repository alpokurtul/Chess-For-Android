package com.alpokurtul.chess.game;

import com.alpokurtul.chess.engine.Board;
import com.alpokurtul.chess.engine.Move;
import com.alpokurtul.chess.engine.MoveGen;
import com.alpokurtul.chess.engine.Piece;
import com.alpokurtul.chess.engine.San;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Devam eden bir maç. Hamleler iki taraf için de girilir: sıra kimdeyse o rengin hamlesi
 * yapılır. {@code myColor} yalnızca önerinin ve tahminin hangi tarafa ait olduğunu belirler.
 */
public final class GameSession {
    private final List<Board> positions = new ArrayList<>();
    private final List<Move> played = new ArrayList<>();
    private final List<String> sanMoves = new ArrayList<>();
    private int myColor = Piece.WHITE;
    private List<Move> legalCache;

    public GameSession() {
        reset();
    }

    /** Yeni maç; kendi rengin değişmez. */
    public void reset() {
        positions.clear();
        positions.add(Board.startPosition());
        played.clear();
        sanMoves.clear();
        legalCache = null;
    }

    public int myColor() {
        return myColor;
    }

    public void setMyColor(int color) {
        myColor = color == Piece.BLACK ? Piece.BLACK : Piece.WHITE;
    }

    public Board board() {
        return positions.get(positions.size() - 1);
    }

    public boolean isMyTurn() {
        return board().side() == myColor;
    }

    public Move lastMove() {
        return played.isEmpty() ? null : played.get(played.size() - 1);
    }

    public int moveCount() {
        return played.size();
    }

    public List<String> sanMoves() {
        return Collections.unmodifiableList(sanMoves);
    }

    public List<Move> legalMoves() {
        if (legalCache == null) {
            legalCache = MoveGen.legalMoves(board());
        }
        return legalCache;
    }

    /** Verilen kareden çıkan legal hamleler. */
    public List<Move> legalMovesFrom(int square) {
        List<Move> from = new ArrayList<>();
        for (Move move : legalMoves()) {
            if (move.from == square) {
                from.add(move);
            }
        }
        return from;
    }

    public boolean isOver() {
        return legalMoves().isEmpty();
    }

    public boolean isCheckmate() {
        return isOver() && MoveGen.inCheck(board(), board().side());
    }

    public boolean isStalemate() {
        return isOver() && !MoveGen.inCheck(board(), board().side());
    }

    /** Legal bir hamle oynar. Hamle legal değilse false döner. */
    public boolean play(Move move) {
        List<Move> legal = legalMoves();
        int index = legal.indexOf(move);
        if (index < 0) {
            return false;
        }
        Move actual = legal.get(index);
        sanMoves.add(San.of(board(), actual, legal));
        positions.add(board().make(actual));
        played.add(actual);
        legalCache = null;
        return true;
    }

    /** Son hamleyi geri alır. */
    public boolean undo() {
        if (played.isEmpty()) {
            return false;
        }
        positions.remove(positions.size() - 1);
        played.remove(played.size() - 1);
        sanMoves.remove(sanMoves.size() - 1);
        legalCache = null;
        return true;
    }
}
