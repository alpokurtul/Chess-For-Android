package com.alpokurtul.chess.engine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.List;
import org.junit.Test;

public class EngineTest {

    private static final String KIWIPETE = "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1";
    private static final String POSITION_3 = "8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1";
    private static final String POSITION_4 = "r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1 w kq - 0 1";
    private static final String POSITION_5 = "rnbq1k1r/pp1Pbppp/2p5/8/2B5/8/PPP1NnPP/RNBQK2R w KQ - 1 8";

    // ---- Hamle üretimi: standart perft sayıları (chessprogramming.org) ----

    @Test
    public void fenRoundTripKeepsStartPosition() {
        assertEquals(Board.START_FEN, Board.startPosition().toFen());
    }

    @Test
    public void perftStartPosition() {
        Board start = Board.startPosition();
        assertEquals(20, perft(start, 1));
        assertEquals(400, perft(start, 2));
        assertEquals(8902, perft(start, 3));
    }

    @Test
    public void perftKiwipete() {
        Board board = Board.fromFen(KIWIPETE);
        assertEquals(48, perft(board, 1));
        assertEquals(2039, perft(board, 2));
        assertEquals(97862, perft(board, 3));
    }

    @Test
    public void perftPositionThreeEndgameWithEnPassant() {
        Board board = Board.fromFen(POSITION_3);
        assertEquals(14, perft(board, 1));
        assertEquals(191, perft(board, 2));
        assertEquals(2812, perft(board, 3));
    }

    @Test
    public void perftPositionFourPromotions() {
        Board board = Board.fromFen(POSITION_4);
        assertEquals(6, perft(board, 1));
        assertEquals(264, perft(board, 2));
        assertEquals(9467, perft(board, 3));
    }

    @Test
    public void perftPositionFiveUnderPromotionAndCheck() {
        Board board = Board.fromFen(POSITION_5);
        assertEquals(44, perft(board, 1));
        assertEquals(1486, perft(board, 2));
        assertEquals(62379, perft(board, 3));
    }

    // ---- SAN notasyonu ----

    @Test
    public void sanForSimpleMoves() {
        Board start = Board.startPosition();
        assertEquals("e4", San.of(start, find(start, "e2e4")));
        assertEquals("Nf3", San.of(start, find(start, "g1f3")));
    }

    @Test
    public void sanForCastling() {
        Board board = Board.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1");
        assertEquals("O-O", San.of(board, find(board, "e1g1")));
        assertEquals("O-O-O", San.of(board, find(board, "e1c1")));
    }

    @Test
    public void sanForPromotionWithCheck() {
        Board board = Board.fromFen("8/P7/8/8/8/8/k7/4K3 w - - 0 1");
        assertEquals("a8=Q+", San.of(board, find(board, "a7a8q")));
    }

    @Test
    public void sanDisambiguatesByFileWhenRanksMatch() {
        Board board = Board.fromFen("4k3/8/8/N7/8/8/8/N3K3 w - - 0 1");
        assertEquals("N1b3", San.of(board, find(board, "a1b3")));
        assertEquals("N5b3", San.of(board, find(board, "a5b3")));
    }

    // ---- Arama: öneri ve tahmin ----

    @Test
    public void suggestFindsMateInOne() {
        Board board = Board.fromFen("6k1/5ppp/8/8/8/8/8/R5K1 w - - 0 1");
        Engine.Suggestion suggestion = Engine.suggest(board, Engine.SUGGEST_DEPTH);
        assertNotNull(suggestion);
        assertEquals("a1a8", suggestion.move.uci());
        assertTrue("mat skoru bekleniyordu: " + suggestion.score, suggestion.score >= Engine.MATE - 10);
    }

    @Test
    public void suggestTakesFreeQueen() {
        Board board = Board.fromFen("4k3/8/8/3q4/8/8/8/3Q2K1 w - - 0 1");
        Engine.Suggestion suggestion = Engine.suggest(board, Engine.SUGGEST_DEPTH);
        assertNotNull(suggestion);
        assertEquals("d1d5", suggestion.move.uci());
    }

    @Test
    public void predictionPicksFreeQueenForOpponent() {
        Board board = Board.fromFen("4k3/8/8/3q4/8/8/8/3Q2K1 b - - 0 1");
        List<Engine.Prediction> predictions = Engine.predict(board, Engine.PREDICT_DEPTH, 3);
        assertEquals(3, predictions.size());
        assertEquals("d5d1", predictions.get(0).move.uci());
        assertTrue("en olası hamle belirgin olmalı: " + predictions.get(0).probability,
                predictions.get(0).probability > 0.9);
    }

    @Test
    public void predictionProbabilitiesAreValid() {
        List<Engine.Prediction> predictions = Engine.predict(Board.startPosition(), Engine.PREDICT_DEPTH, 3);
        double sum = 0;
        for (int i = 0; i < predictions.size(); i++) {
            double p = predictions.get(i).probability;
            assertTrue(p >= 0 && p <= 1);
            if (i > 0) {
                assertTrue(predictions.get(i - 1).score >= predictions.get(i).score);
            }
            sum += p;
        }
        assertTrue("toplam olasılık 1'i geçmemeli: " + sum, sum <= 1.0 + 1e-9);
    }

    @Test
    public void suggestionFromStartIsLegalAndNearEqual() {
        Board start = Board.startPosition();
        Engine.Suggestion suggestion = Engine.suggest(start, Engine.SUGGEST_DEPTH);
        assertNotNull(suggestion);
        assertTrue(MoveGen.legalMoves(start).contains(suggestion.move));
        assertTrue("başlangıç pozisyonu yaklaşık eşit olmalı: " + suggestion.score,
                Math.abs(suggestion.score) < 150);
        assertTrue(!suggestion.replies.isEmpty());
    }

    @Test
    public void noSuggestionWhenGameIsOver() {
        // Fool's mate sonrası beyaz oynayacak hamle yok (mat).
        Board mated = Board.fromFen("rnb1kbnr/pppp1ppp/8/4p3/6Pq/5P2/PPPPP2P/RNBQKBNR w KQkq - 1 3");
        assertEquals(0, MoveGen.legalMoves(mated).size());
        assertEquals(null, Engine.suggest(mated, Engine.SUGGEST_DEPTH));
    }

    // ---- yardımcılar ----

    static Move find(Board board, String uci) {
        for (Move move : MoveGen.legalMoves(board)) {
            if (move.uci().equals(uci)) {
                return move;
            }
        }
        fail("Hamle legal değil: " + uci + " / " + board.toFen());
        return null;
    }

    static long perft(Board board, int depth) {
        List<Move> moves = MoveGen.legalMoves(board);
        if (depth == 1) {
            return moves.size();
        }
        long nodes = 0;
        for (Move move : moves) {
            nodes += perft(board.make(move), depth - 1);
        }
        return nodes;
    }
}
