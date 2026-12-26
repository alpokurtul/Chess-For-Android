package com.alpokurtul.chess.engine;

/** Tek bir satranç hamlesi: kaynak ve hedef kare, varsa terfi taşı ve özel durum bayrakları. */
public final class Move {
    public static final int CAPTURE = 1;
    public static final int EN_PASSANT = 2;
    public static final int CASTLE = 4;
    public static final int DOUBLE_PUSH = 8;

    public final int from;
    public final int to;
    /** Terfi taşı türü (Piece.KNIGHT..Piece.QUEEN) veya 0. */
    public final int promotion;
    public final int flags;

    public Move(int from, int to, int promotion, int flags) {
        this.from = from;
        this.to = to;
        this.promotion = promotion;
        this.flags = flags;
    }

    public boolean isCapture() {
        return (flags & CAPTURE) != 0;
    }

    public boolean isCastle() {
        return (flags & CASTLE) != 0;
    }

    /** UCI biçimi, örn. "e2e4" veya "e7e8q". */
    public String uci() {
        String text = Board.squareName(from) + Board.squareName(to);
        if (promotion != 0) {
            text += "nbrq".charAt(promotion - Piece.KNIGHT);
        }
        return text;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Move)) {
            return false;
        }
        Move move = (Move) other;
        return from == move.from && to == move.to && promotion == move.promotion;
    }

    @Override
    public int hashCode() {
        return (from * 64 + to) * 8 + promotion;
    }

    @Override
    public String toString() {
        return uci();
    }
}
