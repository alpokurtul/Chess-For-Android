package com.alpokurtul.chess.engine;

import java.util.Arrays;

/**
 * Satranç tahtasının durumu. Kare indeksleri: a1 = 0, h1 = 7, a8 = 56, h8 = 63.
 * Bir Board nesnesi hamle yapıldığında değişmez; {@link #make(Move)} yeni bir Board döndürür.
 */
public final class Board {
    public static final String START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";

    public static final int CASTLE_WK = 1;
    public static final int CASTLE_WQ = 2;
    public static final int CASTLE_BK = 4;
    public static final int CASTLE_BQ = 8;

    /** Bir kare üzerinde yapılan hareket, rok haklarından hangilerini siler. */
    private static final int[] CASTLE_KEEP = new int[64];

    static {
        Arrays.fill(CASTLE_KEEP, 15);
        CASTLE_KEEP[0] = 15 & ~CASTLE_WQ;
        CASTLE_KEEP[7] = 15 & ~CASTLE_WK;
        CASTLE_KEEP[4] = 15 & ~(CASTLE_WK | CASTLE_WQ);
        CASTLE_KEEP[56] = 15 & ~CASTLE_BQ;
        CASTLE_KEEP[63] = 15 & ~CASTLE_BK;
        CASTLE_KEEP[60] = 15 & ~(CASTLE_BK | CASTLE_BQ);
    }

    final int[] squares;
    private final int side;
    private final int castling;
    private final int enPassant;
    private final int halfmoveClock;
    private final int fullmoveNumber;

    private Board(int[] squares, int side, int castling, int enPassant, int halfmoveClock, int fullmoveNumber) {
        this.squares = squares;
        this.side = side;
        this.castling = castling;
        this.enPassant = enPassant;
        this.halfmoveClock = halfmoveClock;
        this.fullmoveNumber = fullmoveNumber;
    }

    public static Board startPosition() {
        return fromFen(START_FEN);
    }

    public static Board fromFen(String fen) {
        String[] parts = fen.trim().split("\\s+");
        String[] ranks = parts[0].split("/");
        if (ranks.length != 8) {
            throw new IllegalArgumentException("FEN 8 satır içermeli: " + fen);
        }

        int[] squares = new int[64];
        for (int i = 0; i < 8; i++) {
            int rank = 7 - i;
            int file = 0;
            for (char c : ranks[i].toCharArray()) {
                if (c >= '1' && c <= '8') {
                    file += c - '0';
                } else {
                    int type = typeFromLetter(Character.toUpperCase(c));
                    int color = Character.isUpperCase(c) ? Piece.WHITE : Piece.BLACK;
                    squares[square(file, rank)] = Piece.make(type, color);
                    file++;
                }
            }
        }

        int side = parts.length > 1 && parts[1].equals("b") ? Piece.BLACK : Piece.WHITE;

        int castling = 0;
        if (parts.length > 2) {
            String rights = parts[2];
            if (rights.contains("K")) castling |= CASTLE_WK;
            if (rights.contains("Q")) castling |= CASTLE_WQ;
            if (rights.contains("k")) castling |= CASTLE_BK;
            if (rights.contains("q")) castling |= CASTLE_BQ;
        }

        int enPassant = -1;
        if (parts.length > 3 && !parts[3].equals("-")) {
            enPassant = parseSquare(parts[3]);
        }

        int halfmove = parts.length > 4 ? Integer.parseInt(parts[4]) : 0;
        int fullmove = parts.length > 5 ? Integer.parseInt(parts[5]) : 1;

        return new Board(squares, side, castling, enPassant, halfmove, fullmove);
    }

    private static int typeFromLetter(char letter) {
        switch (letter) {
            case 'P':
                return Piece.PAWN;
            case 'N':
                return Piece.KNIGHT;
            case 'B':
                return Piece.BISHOP;
            case 'R':
                return Piece.ROOK;
            case 'Q':
                return Piece.QUEEN;
            case 'K':
                return Piece.KING;
            default:
                throw new IllegalArgumentException("Geçersiz taş harfi: " + letter);
        }
    }

    public String toFen() {
        StringBuilder sb = new StringBuilder();
        for (int rank = 7; rank >= 0; rank--) {
            int empty = 0;
            for (int file = 0; file < 8; file++) {
                int piece = squares[square(file, rank)];
                if (piece == Piece.EMPTY) {
                    empty++;
                    continue;
                }
                if (empty > 0) {
                    sb.append(empty);
                    empty = 0;
                }
                char letter = Piece.letter(Piece.type(piece));
                sb.append(Piece.color(piece) == Piece.WHITE ? letter : Character.toLowerCase(letter));
            }
            if (empty > 0) {
                sb.append(empty);
            }
            if (rank > 0) {
                sb.append('/');
            }
        }
        sb.append(side == Piece.WHITE ? " w " : " b ");

        StringBuilder rights = new StringBuilder();
        if ((castling & CASTLE_WK) != 0) rights.append('K');
        if ((castling & CASTLE_WQ) != 0) rights.append('Q');
        if ((castling & CASTLE_BK) != 0) rights.append('k');
        if ((castling & CASTLE_BQ) != 0) rights.append('q');
        sb.append(rights.length() == 0 ? "-" : rights.toString());

        sb.append(' ').append(enPassant < 0 ? "-" : squareName(enPassant));
        sb.append(' ').append(halfmoveClock).append(' ').append(fullmoveNumber);
        return sb.toString();
    }

    public int get(int square) {
        return squares[square];
    }

    /** Hamle sırası: Piece.WHITE veya Piece.BLACK. */
    public int side() {
        return side;
    }

    public int castlingRights() {
        return castling;
    }

    /** En passant hedef karesi veya -1. */
    public int enPassantSquare() {
        return enPassant;
    }

    /** Verilen hamleyi uygular ve yeni bir tahta döndürür. Hamlenin legal olduğu varsayılır. */
    public Board make(Move move) {
        int[] next = squares.clone();
        int mover = side;
        int piece = next[move.from];
        int type = Piece.type(piece);
        boolean capture = next[move.to] != Piece.EMPTY || (move.flags & Move.EN_PASSANT) != 0;

        next[move.from] = Piece.EMPTY;
        if ((move.flags & Move.EN_PASSANT) != 0) {
            next[move.to - 8 * mover] = Piece.EMPTY;
        }
        next[move.to] = move.promotion != 0 ? Piece.make(move.promotion, mover) : piece;

        if (move.isCastle()) {
            switch (move.to) {
                case 6:
                    next[5] = next[7];
                    next[7] = Piece.EMPTY;
                    break;
                case 2:
                    next[3] = next[0];
                    next[0] = Piece.EMPTY;
                    break;
                case 62:
                    next[61] = next[63];
                    next[63] = Piece.EMPTY;
                    break;
                case 58:
                    next[59] = next[56];
                    next[56] = Piece.EMPTY;
                    break;
                default:
                    break;
            }
        }

        int rights = castling & CASTLE_KEEP[move.from] & CASTLE_KEEP[move.to];
        int ep = (move.flags & Move.DOUBLE_PUSH) != 0 ? (move.from + move.to) / 2 : -1;
        int half = (type == Piece.PAWN || capture) ? 0 : halfmoveClock + 1;
        int full = mover == Piece.BLACK ? fullmoveNumber + 1 : fullmoveNumber;

        return new Board(next, -mover, rights, ep, half, full);
    }

    public static int square(int file, int rank) {
        return rank * 8 + file;
    }

    public static int fileOf(int square) {
        return square & 7;
    }

    public static int rankOf(int square) {
        return square >> 3;
    }

    public static String squareName(int square) {
        return "" + (char) ('a' + fileOf(square)) + (char) ('1' + rankOf(square));
    }

    public static int parseSquare(String name) {
        return square(name.charAt(0) - 'a', name.charAt(1) - '1');
    }
}
