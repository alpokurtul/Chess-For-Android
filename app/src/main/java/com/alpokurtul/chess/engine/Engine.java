package com.alpokurtul.chess.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Hamle önerisi ve rakip hamlesi tahmini.
 *
 * <ul>
 *   <li>{@link #suggest(Board, int)}: sıradaki taraf için en iyi hamleyi bulur. Arama, rakibin
 *       en iyi cevabını varsayar (minimax), bu yüzden öneri rakibin tepkisini de hesaba katar.</li>
 *   <li>{@link #predict(Board, int, int)}: sıradaki rakibin hangi hamleyi yapması muhtemel,
 *       skorlardan bir olasılık dağılımı üretir.</li>
 * </ul>
 */
public final class Engine {
    public static final int MATE = 100_000;
    /** Öneri için varsayılan arama derinliği (yarım hamle). */
    public static final int SUGGEST_DEPTH = 3;
    /** Rakip tahmini için derinlik: rakibin hamlesi ve bizim cevabımız. */
    public static final int PREDICT_DEPTH = 2;

    private static final int INF = 1_000_000;
    private static final int MAX_QUIESCENCE_LEVEL = 6;
    /** Olasılık dağılımının yumuşaklığı (santipiyon). Küçük değer = daha keskin tahmin. */
    private static final double TEMPERATURE = 60.0;

    private Engine() {
    }

    /** Bir hamlenin tahmini olasılığı ve skoru. Skor hamleyi yapan tarafın açısındandır. */
    public static final class Prediction {
        public final Move move;
        public final int score;
        public final double probability;

        Prediction(Move move, int score, double probability) {
            this.move = move;
            this.score = score;
            this.probability = probability;
        }
    }

    /** Sıradaki taraf için öneri. Skor sıradaki tarafın açısındandır. */
    public static final class Suggestion {
        public final Move move;
        public final int score;
        /** Bu hamleden sonra rakibin muhtemel cevapları. */
        public final List<Prediction> replies;

        Suggestion(Move move, int score, List<Prediction> replies) {
            this.move = move;
            this.score = score;
            this.replies = replies;
        }
    }

    /** Sıradaki taraf için en iyi hamle; legal hamle yoksa null. */
    public static Suggestion suggest(Board board, int depth) {
        List<Move> moves = MoveGen.legalMoves(board);
        if (moves.isEmpty()) {
            return null;
        }
        orderMoves(board, moves);

        Move best = moves.get(0);
        int bestScore = -INF;
        for (Move move : moves) {
            int score = -negamax(board.make(move), depth - 1, -INF, -bestScore, 1);
            if (score > bestScore) {
                bestScore = score;
                best = move;
            }
        }

        List<Prediction> replies = predict(board.make(best), PREDICT_DEPTH, 3);
        return new Suggestion(best, bestScore, replies);
    }

    /**
     * Sıradaki tarafın en olası hamleleri. Olasılıklar tüm legal hamleler üzerinden hesaplanır;
     * döndürülen liste en olası {@code topN} hamleyi içerir.
     */
    public static List<Prediction> predict(Board board, int depth, int topN) {
        List<Move> moves = MoveGen.legalMoves(board);
        if (moves.isEmpty()) {
            return Collections.emptyList();
        }

        int[] scores = new int[moves.size()];
        int best = -INF;
        for (int i = 0; i < moves.size(); i++) {
            scores[i] = -negamax(board.make(moves.get(i)), depth - 1, -INF, INF, 1);
            best = Math.max(best, scores[i]);
        }

        double[] weights = new double[moves.size()];
        double total = 0;
        for (int i = 0; i < weights.length; i++) {
            weights[i] = Math.exp((scores[i] - best) / TEMPERATURE);
            total += weights[i];
        }

        List<Prediction> all = new ArrayList<>(moves.size());
        for (int i = 0; i < moves.size(); i++) {
            all.add(new Prediction(moves.get(i), scores[i], weights[i] / total));
        }
        all.sort((a, b) -> Integer.compare(b.score, a.score));
        return new ArrayList<>(all.subList(0, Math.min(topN, all.size())));
    }

    /** Skoru okunabilir biçimde yazar: "+1.2", "-0.4" veya mat için "M3" / "-M2". */
    public static String describe(int score) {
        if (Math.abs(score) >= MATE - 1000) {
            int plies = MATE - Math.abs(score);
            String text = "M" + ((plies + 1) / 2);
            return score > 0 ? text : "-" + text;
        }
        return String.format(Locale.US, "%+.1f", score / 100.0);
    }

    private static int negamax(Board board, int depth, int alpha, int beta, int ply) {
        if (depth <= 0) {
            return quiescence(board, alpha, beta, ply, 0);
        }
        List<Move> moves = MoveGen.legalMoves(board);
        if (moves.isEmpty()) {
            return MoveGen.inCheck(board, board.side()) ? -(MATE - ply) : 0;
        }
        orderMoves(board, moves);

        int best = -INF;
        for (Move move : moves) {
            int score = -negamax(board.make(move), depth - 1, -beta, -alpha, ply + 1);
            if (score > best) {
                best = score;
            }
            if (best > alpha) {
                alpha = best;
            }
            if (alpha >= beta) {
                break;
            }
        }
        return best;
    }

    /**
     * Sessiz arama: yakalamalar (ve şah altındayken tüm kaçışlar) sakin bir pozisyona
     * kadar aranır. Ufuk etkisini azaltır.
     */
    private static int quiescence(Board board, int alpha, int beta, int ply, int level) {
        if (level < MAX_QUIESCENCE_LEVEL && MoveGen.inCheck(board, board.side())) {
            List<Move> evasions = MoveGen.legalMoves(board);
            if (evasions.isEmpty()) {
                return -(MATE - ply);
            }
            orderMoves(board, evasions);
            int best = -INF;
            for (Move move : evasions) {
                int score = -quiescence(board.make(move), -beta, -alpha, ply + 1, level + 1);
                if (score > best) {
                    best = score;
                }
                if (best > alpha) {
                    alpha = best;
                }
                if (alpha >= beta) {
                    break;
                }
            }
            return best;
        }

        int standPat = Evaluator.evaluateForSide(board);
        if (standPat >= beta || level >= MAX_QUIESCENCE_LEVEL) {
            return standPat;
        }
        int best = standPat;
        if (best > alpha) {
            alpha = best;
        }

        List<Move> captures = MoveGen.legalCaptures(board);
        orderMoves(board, captures);
        for (Move move : captures) {
            int score = -quiescence(board.make(move), -beta, -alpha, ply + 1, level + 1);
            if (score > best) {
                best = score;
            }
            if (best > alpha) {
                alpha = best;
            }
            if (alpha >= beta) {
                break;
            }
        }
        return best;
    }

    /** Alfa-beta için hamle sıralaması: önce değerli taşı yakalayan, ucuz taşla yapılan hamleler. */
    private static void orderMoves(Board board, List<Move> moves) {
        moves.sort((a, b) -> Integer.compare(priority(board, b), priority(board, a)));
    }

    private static int priority(Board board, Move move) {
        int score = 0;
        int victim = board.get(move.to);
        if (victim != Piece.EMPTY) {
            score += 10 * Evaluator.pieceValue(Piece.type(victim));
        } else if ((move.flags & Move.EN_PASSANT) != 0) {
            score += 10 * Evaluator.pieceValue(Piece.PAWN);
        }
        if (move.promotion != 0) {
            score += 10 * Evaluator.pieceValue(move.promotion);
        }
        score -= Evaluator.pieceValue(Piece.type(board.get(move.from)));
        return score;
    }
}
