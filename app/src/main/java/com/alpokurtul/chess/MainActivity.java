package com.alpokurtul.chess;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.TextView;

import com.alpokurtul.chess.engine.Board;
import com.alpokurtul.chess.engine.Engine;
import com.alpokurtul.chess.engine.Move;
import com.alpokurtul.chess.engine.Piece;
import com.alpokurtul.chess.engine.San;
import com.alpokurtul.chess.game.GameSession;
import com.alpokurtul.chess.ui.BoardView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Ana ekran. Sıra sendeyse en iyi hamleyi önerir; sıra rakipteyse rakibin muhtemel
 * hamlelerini gösterir. Hamleler iki taraf için de tahtaya girilir.
 */
public final class MainActivity extends Activity implements BoardView.Listener {

    private static final int PREDICTION_CHIPS = 3;

    private final GameSession session = new GameSession();
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private BoardView boardView;
    private TextView statusText;
    private TextView suggestMove;
    private TextView suggestDetail;
    private TextView predictTitle;
    private TextView[] chips;
    private TextView moveList;
    private Button btnColor;
    private Button btnUndo;
    private Button btnApply;

    private int selected = -1;
    private List<Move> selectedMoves = Collections.emptyList();

    private int analysisId;
    private boolean analyzing;
    private Engine.Suggestion suggestion;
    private List<Engine.Prediction> predictions = Collections.emptyList();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        bindViews();
        bindActions();
        refreshAnalysis();
    }

    @Override
    protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }

    private void bindViews() {
        boardView = findViewById(R.id.boardView);
        statusText = findViewById(R.id.statusText);
        suggestMove = findViewById(R.id.suggestMove);
        suggestDetail = findViewById(R.id.suggestDetail);
        predictTitle = findViewById(R.id.predictTitle);
        moveList = findViewById(R.id.moveList);
        btnColor = findViewById(R.id.btnColor);
        btnUndo = findViewById(R.id.btnUndo);
        btnApply = findViewById(R.id.btnApply);
        chips = new TextView[PREDICTION_CHIPS];
        chips[0] = findViewById(R.id.predict1);
        chips[1] = findViewById(R.id.predict2);
        chips[2] = findViewById(R.id.predict3);
        boardView.setListener(this);
    }

    private void bindActions() {
        btnColor.setOnClickListener(v -> {
            session.setMyColor(-session.myColor());
            clearSelection();
            refreshAnalysis();
        });
        findViewById(R.id.btnNew).setOnClickListener(v -> {
            session.reset();
            clearSelection();
            refreshAnalysis();
        });
        btnUndo.setOnClickListener(v -> {
            if (session.undo()) {
                clearSelection();
                refreshAnalysis();
            }
        });
        btnApply.setOnClickListener(v -> {
            if (suggestion != null && session.isMyTurn()) {
                playMove(suggestion.move);
            }
        });
    }

    @Override
    public void onSquareTapped(int square) {
        Board board = session.board();
        int piece = board.get(square);
        boolean ownPiece = piece != Piece.EMPTY && Piece.color(piece) == board.side();

        if (selected >= 0) {
            List<Move> toSquare = movesTo(square);
            if (!toSquare.isEmpty()) {
                if (toSquare.size() == 1) {
                    playMove(toSquare.get(0));
                } else {
                    askPromotion(toSquare);
                }
                return;
            }
            if (square != selected && ownPiece) {
                select(square);
            } else {
                clearSelection();
                renderBoard();
            }
            return;
        }

        if (ownPiece) {
            select(square);
        }
    }

    private void select(int square) {
        List<Move> moves = session.legalMovesFrom(square);
        if (moves.isEmpty()) {
            clearSelection();
        } else {
            selected = square;
            selectedMoves = moves;
        }
        renderBoard();
    }

    private void clearSelection() {
        selected = -1;
        selectedMoves = Collections.emptyList();
    }

    private List<Move> movesTo(int square) {
        List<Move> result = new ArrayList<>();
        for (Move move : selectedMoves) {
            if (move.to == square) {
                result.add(move);
            }
        }
        return result;
    }

    private void askPromotion(final List<Move> options) {
        String[] labels = new String[options.size()];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = getString(promotionLabel(options.get(i).promotion));
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.promo_title)
                .setItems(labels, (dialog, which) -> playMove(options.get(which)))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private static int promotionLabel(int type) {
        switch (type) {
            case Piece.ROOK:
                return R.string.promo_rook;
            case Piece.BISHOP:
                return R.string.promo_bishop;
            case Piece.KNIGHT:
                return R.string.promo_knight;
            default:
                return R.string.promo_queen;
        }
    }

    private void playMove(Move move) {
        if (!session.play(move)) {
            return;
        }
        clearSelection();
        refreshAnalysis();
    }

    /** Konum değişince analizi arka planda yeniden başlatır. Eski sonuçlar atılır. */
    private void refreshAnalysis() {
        final int id = ++analysisId;
        final Board board = session.board();
        final boolean myTurn = session.isMyTurn();

        suggestion = null;
        predictions = Collections.emptyList();
        analyzing = !session.isOver();
        renderAll();
        if (!analyzing) {
            return;
        }

        worker.execute(() -> {
            final Engine.Suggestion found = myTurn ? Engine.suggest(board, Engine.SUGGEST_DEPTH) : null;
            final List<Engine.Prediction> guesses = myTurn
                    ? Collections.<Engine.Prediction>emptyList()
                    : Engine.predict(board, Engine.PREDICT_DEPTH, PREDICTION_CHIPS);
            mainHandler.post(() -> {
                if (id != analysisId || isFinishing()) {
                    return;
                }
                suggestion = found;
                predictions = guesses;
                analyzing = false;
                renderAll();
            });
        });
    }

    private void renderAll() {
        renderBoard();
        renderPanels();
        renderMoveList();
    }

    private void renderBoard() {
        Board board = session.board();
        boardView.setBoard(board);
        boardView.setFlipped(session.myColor() == Piece.BLACK);

        Move last = session.lastMove();
        boardView.setLastMove(last == null ? -1 : last.from, last == null ? -1 : last.to);

        int[] targets = new int[selectedMoves.size()];
        for (int i = 0; i < targets.length; i++) {
            targets[i] = selectedMoves.get(i).to;
        }
        boardView.setSelection(selected, targets);
        boardView.setArrows(buildArrows());

        btnColor.setText(getString(R.string.btn_color, colorName(session.myColor())));
        btnUndo.setEnabled(session.moveCount() > 0);
        btnApply.setEnabled(session.isMyTurn() && suggestion != null);
    }

    private List<BoardView.Arrow> buildArrows() {
        List<BoardView.Arrow> arrows = new ArrayList<>();
        if (session.isMyTurn()) {
            if (suggestion != null) {
                arrows.add(new BoardView.Arrow(suggestion.move.from, suggestion.move.to, true));
            }
        } else {
            for (int i = 0; i < predictions.size(); i++) {
                Move move = predictions.get(i).move;
                arrows.add(new BoardView.Arrow(move.from, move.to, i == 0));
            }
        }
        return arrows;
    }

    private void renderPanels() {
        Board board = session.board();
        if (session.isCheckmate()) {
            statusText.setText(getString(R.string.status_mate, colorName(-board.side())));
        } else if (session.isStalemate()) {
            statusText.setText(R.string.status_stalemate);
        } else if (session.isMyTurn()) {
            statusText.setText(getString(R.string.status_my_turn, colorName(board.side())));
        } else {
            statusText.setText(getString(R.string.status_opp_turn, colorName(board.side())));
        }

        if (session.isMyTurn()) {
            renderSuggestion(board);
        } else {
            renderOpponentPredictions(board);
        }
    }

    private void renderSuggestion(Board board) {
        predictTitle.setText(R.string.predict_title_me);
        if (analyzing) {
            suggestMove.setText("…");
            suggestDetail.setText(R.string.suggest_thinking);
            showChips(board, Collections.<Engine.Prediction>emptyList(), false);
        } else if (suggestion == null) {
            suggestMove.setText("—");
            suggestDetail.setText(R.string.game_over);
            showChips(board, Collections.<Engine.Prediction>emptyList(), false);
        } else {
            String evaluation = Engine.describe(suggestion.score);
            suggestMove.setText(San.of(board, suggestion.move));
            Board after = board.make(suggestion.move);
            if (suggestion.replies.isEmpty()) {
                suggestDetail.setText(getString(R.string.suggest_detail_eval, evaluation));
            } else {
                String reply = San.of(after, suggestion.replies.get(0).move);
                suggestDetail.setText(getString(R.string.suggest_detail, evaluation, reply));
            }
            showChips(after, suggestion.replies, false);
        }
    }

    private void renderOpponentPredictions(Board board) {
        predictTitle.setText(R.string.predict_title_opp);
        suggestMove.setText("—");
        suggestDetail.setText(analyzing ? R.string.suggest_thinking : R.string.suggest_waiting);
        if (analyzing) {
            showChips(board, Collections.<Engine.Prediction>emptyList(), false);
        } else {
            showChips(board, predictions, true);
        }
    }

    /** Tahmin kutularını doldurur. clickable ise dokunulunca o hamle oynanır. */
    private void showChips(Board base, List<Engine.Prediction> list, boolean clickable) {
        for (int i = 0; i < chips.length; i++) {
            TextView chip = chips[i];
            if (i < list.size()) {
                final Move move = list.get(i).move;
                String text = San.of(base, move) + "  ·  " + percent(list.get(i).probability);
                chip.setText(text);
                chip.setClickable(clickable);
                chip.setAlpha(clickable ? 1f : 0.7f);
                if (clickable) {
                    chip.setOnClickListener(v -> playMove(move));
                } else {
                    chip.setOnClickListener(null);
                }
            } else {
                chip.setText(analyzing ? "…" : "—");
                chip.setClickable(false);
                chip.setOnClickListener(null);
                chip.setAlpha(0.5f);
            }
        }
    }

    private void renderMoveList() {
        List<String> san = session.sanMoves();
        if (san.isEmpty()) {
            moveList.setText(R.string.no_moves_yet);
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < san.size(); i += 2) {
            String white = san.get(i);
            String black = i + 1 < san.size() ? san.get(i + 1) : "";
            sb.append(String.format(Locale.US, "%2d. %-8s%s", i / 2 + 1, white, black));
            if (i + 2 < san.size()) {
                sb.append('\n');
            }
        }
        moveList.setText(sb.toString());
    }

    private String colorName(int color) {
        return getString(color == Piece.BLACK ? R.string.color_black : R.string.color_white);
    }

    private static String percent(double probability) {
        return Math.round(probability * 100) + "%";
    }
}
