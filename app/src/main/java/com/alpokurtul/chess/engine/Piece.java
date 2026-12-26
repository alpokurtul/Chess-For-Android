package com.alpokurtul.chess.engine;

/**
 * Taş sabitleri. Bir taş değeri = tür * renk. Beyaz taşlar pozitif, siyah taşlar negatiftir.
 * Boş kare 0'dır.
 */
public final class Piece {
    public static final int EMPTY = 0;
    public static final int PAWN = 1;
    public static final int KNIGHT = 2;
    public static final int BISHOP = 3;
    public static final int ROOK = 4;
    public static final int QUEEN = 5;
    public static final int KING = 6;

    public static final int WHITE = 1;
    public static final int BLACK = -1;

    private Piece() {
    }

    public static int type(int piece) {
        return Math.abs(piece);
    }

    public static int color(int piece) {
        return Integer.signum(piece);
    }

    public static int make(int type, int color) {
        return type * color;
    }

    /** SAN notasyonundaki harf (piyon için boş değil 'P' döner). */
    public static char letter(int type) {
        switch (type) {
            case KNIGHT:
                return 'N';
            case BISHOP:
                return 'B';
            case ROOK:
                return 'R';
            case QUEEN:
                return 'Q';
            case KING:
                return 'K';
            default:
                return 'P';
        }
    }
}
