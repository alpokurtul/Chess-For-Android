package com.alpokurtul.chess.engine;

/**
 * Basit durum değerlendirmesi: malzeme + kare tabloları (piece-square).
 * Skorlar santipiyon cinsindendir (100 = bir piyon).
 */
public final class Evaluator {
    private static final int[] VALUES = {0, 100, 320, 330, 500, 900, 0};

    // Tablolar satranç tahtasını beyazın gözünden, en üst satır 8. sıra olacak şekilde tanımlıdır.
    private static final int[] PAWN_TABLE = {
            0, 0, 0, 0, 0, 0, 0, 0,
            50, 50, 50, 50, 50, 50, 50, 50,
            10, 10, 20, 30, 30, 20, 10, 10,
            5, 5, 10, 25, 25, 10, 5, 5,
            0, 0, 0, 20, 20, 0, 0, 0,
            5, -5, -10, 0, 0, -10, -5, 5,
            5, 10, 10, -20, -20, 10, 10, 5,
            0, 0, 0, 0, 0, 0, 0, 0
    };
    private static final int[] KNIGHT_TABLE = {
            -50, -40, -30, -30, -30, -30, -40, -50,
            -40, -20, 0, 0, 0, 0, -20, -40,
            -30, 0, 10, 15, 15, 10, 0, -30,
            -30, 5, 15, 20, 20, 15, 5, -30,
            -30, 0, 15, 20, 20, 15, 0, -30,
            -30, 5, 10, 15, 15, 10, 5, -30,
            -40, -20, 0, 5, 5, 0, -20, -40,
            -50, -40, -30, -30, -30, -30, -40, -50
    };
    private static final int[] BISHOP_TABLE = {
            -20, -10, -10, -10, -10, -10, -10, -20,
            -10, 0, 0, 0, 0, 0, 0, -10,
            -10, 0, 5, 10, 10, 5, 0, -10,
            -10, 5, 5, 10, 10, 5, 5, -10,
            -10, 0, 10, 10, 10, 10, 0, -10,
            -10, 10, 10, 10, 10, 10, 10, -10,
            -10, 5, 0, 0, 0, 0, 5, -10,
            -20, -10, -10, -10, -10, -10, -10, -20
    };
    private static final int[] ROOK_TABLE = {
            0, 0, 0, 0, 0, 0, 0, 0,
            5, 10, 10, 10, 10, 10, 10, 5,
            -5, 0, 0, 0, 0, 0, 0, -5,
            -5, 0, 0, 0, 0, 0, 0, -5,
            -5, 0, 0, 0, 0, 0, 0, -5,
            -5, 0, 0, 0, 0, 0, 0, -5,
            -5, 0, 0, 0, 0, 0, 0, -5,
            0, 0, 0, 5, 5, 0, 0, 0
    };
    private static final int[] QUEEN_TABLE = {
            -20, -10, -10, -5, -5, -10, -10, -20,
            -10, 0, 0, 0, 0, 0, 0, -10,
            -10, 0, 5, 5, 5, 5, 0, -10,
            -5, 0, 5, 5, 5, 5, 0, -5,
            0, 0, 5, 5, 5, 5, 0, -5,
            -10, 5, 5, 5, 5, 5, 0, -10,
            -10, 0, 5, 0, 0, 0, 0, -10,
            -20, -10, -10, -5, -5, -10, -10, -20
    };
    private static final int[] KING_TABLE = {
            -30, -40, -40, -50, -50, -40, -40, -30,
            -30, -40, -40, -50, -50, -40, -40, -30,
            -30, -40, -40, -50, -50, -40, -40, -30,
            -30, -40, -40, -50, -50, -40, -40, -30,
            -20, -30, -30, -40, -40, -30, -30, -20,
            -10, -20, -20, -20, -20, -20, -20, -10,
            20, 20, 0, 0, 0, 0, 20, 20,
            20, 30, 10, 0, 0, 10, 30, 20
    };

    private static final int[][] TABLES = new int[7][];

    static {
        TABLES[Piece.PAWN] = PAWN_TABLE;
        TABLES[Piece.KNIGHT] = KNIGHT_TABLE;
        TABLES[Piece.BISHOP] = BISHOP_TABLE;
        TABLES[Piece.ROOK] = ROOK_TABLE;
        TABLES[Piece.QUEEN] = QUEEN_TABLE;
        TABLES[Piece.KING] = KING_TABLE;
    }

    private Evaluator() {
    }

    public static int pieceValue(int type) {
        return VALUES[type];
    }

    /** Beyaz açısından skor. */
    public static int evaluate(Board board) {
        int score = 0;
        for (int square = 0; square < 64; square++) {
            int piece = board.get(square);
            if (piece == Piece.EMPTY) {
                continue;
            }
            int color = Piece.color(piece);
            int type = Piece.type(piece);
            int file = Board.fileOf(square);
            int rank = Board.rankOf(square);
            // Beyaz için tablo satırı 7 - rank, siyah için rank (siyah taşları aynalı okunur).
            int row = color == Piece.WHITE ? 7 - rank : rank;
            score += color * (VALUES[type] + TABLES[type][row * 8 + file]);
        }
        return score;
    }

    /** Sıradaki tarafın açısından skor. */
    public static int evaluateForSide(Board board) {
        return board.side() * evaluate(board);
    }
}
