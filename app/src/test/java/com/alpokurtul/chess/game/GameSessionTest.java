package com.alpokurtul.chess.game;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.alpokurtul.chess.engine.Board;
import com.alpokurtul.chess.engine.Move;
import com.alpokurtul.chess.engine.MoveGen;
import com.alpokurtul.chess.engine.Piece;
import java.util.List;
import org.junit.Test;

public class GameSessionTest {

    @Test
    public void playingBothSidesAlternatesTurnsAndRecordsSan() {
        GameSession game = new GameSession();
        game.setMyColor(Piece.WHITE);
        assertTrue(game.isMyTurn());

        assertTrue(game.play(find(game, "e2e4")));
        assertFalse(game.isMyTurn());
        assertTrue(game.play(find(game, "e7e5")));
        assertTrue(game.isMyTurn());

        assertEquals(2, game.moveCount());
        assertEquals("e4", game.sanMoves().get(0));
        assertEquals("e5", game.sanMoves().get(1));
    }

    @Test
    public void illegalMoveIsRejected() {
        GameSession game = new GameSession();
        Move illegal = new Move(Board.parseSquare("e2"), Board.parseSquare("e5"), 0, 0);
        assertFalse(game.play(illegal));
        assertEquals(Board.START_FEN, game.board().toFen());
    }

    @Test
    public void undoRestoresPreviousPosition() {
        GameSession game = new GameSession();
        game.play(find(game, "d2d4"));
        game.play(find(game, "d7d5"));

        assertTrue(game.undo());
        assertEquals(1, game.moveCount());
        assertEquals("d4", game.sanMoves().get(0));
        assertTrue(game.undo());
        assertEquals(Board.START_FEN, game.board().toFen());
        assertFalse(game.undo());
    }

    @Test
    public void resetKeepsChosenColor() {
        GameSession game = new GameSession();
        game.setMyColor(Piece.BLACK);
        game.play(find(game, "g1f3"));
        game.reset();
        assertEquals(0, game.moveCount());
        assertEquals(Piece.BLACK, game.myColor());
        assertEquals(Board.START_FEN, game.board().toFen());
    }

    @Test
    public void foolsMateIsDetectedAsCheckmate() {
        GameSession game = new GameSession();
        game.play(find(game, "f2f3"));
        game.play(find(game, "e7e5"));
        game.play(find(game, "g2g4"));
        game.play(find(game, "d8h4"));

        assertTrue(game.isOver());
        assertTrue(game.isCheckmate());
        assertFalse(game.isStalemate());
        assertEquals("Qh4#", game.sanMoves().get(3));
    }

    @Test
    public void legalMovesFromSquareOnlyReturnsThatSquare() {
        GameSession game = new GameSession();
        List<Move> knightMoves = game.legalMovesFrom(Board.parseSquare("g1"));
        assertEquals(2, knightMoves.size());
        for (Move move : knightMoves) {
            assertEquals(Board.parseSquare("g1"), move.from);
        }
        assertEquals(20, MoveGen.legalMoves(game.board()).size());
        assertNull(game.lastMove());
    }

    private static Move find(GameSession game, String uci) {
        for (Move move : game.legalMoves()) {
            if (move.uci().equals(uci)) {
                return move;
            }
        }
        throw new AssertionError("Hamle legal değil: " + uci);
    }
}
