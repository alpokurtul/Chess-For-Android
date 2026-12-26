package com.alpokurtul.chess.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import com.alpokurtul.chess.engine.Board;
import com.alpokurtul.chess.engine.Piece;

import java.util.Collections;
import java.util.List;

/**
 * Kare tahta. Karesi kare olarak çizer, taşları Unicode satranç simgeleriyle gösterir,
 * seçimi, hedef noktaları, son hamleyi ve ok ile önerileri vurgular.
 */
public final class BoardView extends View {

    public interface Listener {
        void onSquareTapped(int square);
    }

    /** Tahtada çizilen bir ok (öneri ya da tahmin). */
    public static final class Arrow {
        public final int from;
        public final int to;
        public final boolean primary;

        public Arrow(int from, int to, boolean primary) {
            this.from = from;
            this.to = to;
            this.primary = primary;
        }
    }

    private static final int LIGHT_SQUARE = 0xFFF1EFE8;
    private static final int DARK_SQUARE = 0xFFA7B8A3;
    private static final int LAST_MOVE = 0x80E9C75A;
    private static final int SELECTED = 0xB3D9A93A;
    private static final int TARGET = 0xB02F6FB0;
    private static final int ARROW_PRIMARY = 0xDD2F6FB0;
    private static final int ARROW_FAINT = 0x662F6FB0;
    private static final int WHITE_PIECE = 0xFFFFFFFF;
    private static final int BLACK_PIECE = 0xFF1F2328;
    private static final int OUTLINE_DARK = 0xFF1F2328;
    private static final int OUTLINE_LIGHT = 0xFFFFFFFF;
    private static final int LABEL_ON_LIGHT = 0xFF6B7280;
    private static final int LABEL_ON_DARK = 0xFFF1EFE8;

    // Taş simgeleri (dolu biçim), tür indeksine göre: 1 = piyon ... 6 = şah.
    private static final String[] GLYPHS = {"", "\u265F", "\u265E", "\u265D", "\u265C", "\u265B", "\u265A"};

    private final Paint squarePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arrowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private Board board = Board.startPosition();
    private boolean flipped;
    private int lastFrom = -1;
    private int lastTo = -1;
    private int selected = -1;
    private int[] targets = new int[0];
    private List<Arrow> arrows = Collections.emptyList();
    private Listener listener;

    public BoardView(Context context) {
        super(context);
        init();
    }

    public BoardView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        fillPaint.setTextAlign(Paint.Align.CENTER);
        fillPaint.setStyle(Paint.Style.FILL);
        strokePaint.setTextAlign(Paint.Align.CENTER);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
        labelPaint.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        arrowPaint.setStrokeCap(Paint.Cap.ROUND);
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setBoard(Board board) {
        this.board = board;
        invalidate();
    }

    public void setFlipped(boolean flipped) {
        this.flipped = flipped;
        invalidate();
    }

    public void setLastMove(int from, int to) {
        this.lastFrom = from;
        this.lastTo = to;
        invalidate();
    }

    public void setSelection(int square, int[] targetSquares) {
        this.selected = square;
        this.targets = targetSquares == null ? new int[0] : targetSquares;
        invalidate();
    }

    public void setArrows(List<Arrow> arrows) {
        this.arrows = arrows == null ? Collections.<Arrow>emptyList() : arrows;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int size = MeasureSpec.getSize(widthMeasureSpec);
        setMeasuredDimension(size, size);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cell = getWidth() / 8f;

        for (int vr = 0; vr < 8; vr++) {
            for (int vf = 0; vf < 8; vf++) {
                int square = squareAt(vr, vf);
                float left = vf * cell;
                float top = vr * cell;
                boolean dark = (Board.fileOf(square) + Board.rankOf(square)) % 2 == 0;

                squarePaint.setColor(dark ? DARK_SQUARE : LIGHT_SQUARE);
                canvas.drawRect(left, top, left + cell, top + cell, squarePaint);

                if (square == lastFrom || square == lastTo) {
                    fill(canvas, left, top, cell, LAST_MOVE);
                }
                if (square == selected) {
                    fill(canvas, left, top, cell, SELECTED);
                }
            }
        }

        for (int square : targets) {
            drawTarget(canvas, square, cell);
        }

        for (Arrow arrow : arrows) {
            drawArrow(canvas, arrow, cell);
        }

        for (int vr = 0; vr < 8; vr++) {
            for (int vf = 0; vf < 8; vf++) {
                int square = squareAt(vr, vf);
                int piece = board.get(square);
                if (piece != Piece.EMPTY) {
                    drawPiece(canvas, piece, (vf + 0.5f) * cell, (vr + 0.5f) * cell, cell);
                }
            }
        }

        drawLabels(canvas, cell);
    }

    private void fill(Canvas canvas, float left, float top, float cell, int color) {
        squarePaint.setColor(color);
        canvas.drawRect(left, top, left + cell, top + cell, squarePaint);
    }

    private void drawTarget(Canvas canvas, int square, float cell) {
        float cx = centerX(square, cell);
        float cy = centerY(square, cell);
        squarePaint.setColor(TARGET);
        if (board.get(square) != Piece.EMPTY) {
            strokePaint.setColor(TARGET);
            strokePaint.setStrokeWidth(cell * 0.09f);
            canvas.drawCircle(cx, cy, cell * 0.44f, strokePaint);
        } else {
            canvas.drawCircle(cx, cy, cell * 0.15f, squarePaint);
        }
    }

    private void drawPiece(Canvas canvas, int piece, float cx, float cy, float cell) {
        boolean white = Piece.color(piece) == Piece.WHITE;
        String glyph = GLYPHS[Piece.type(piece)];
        float size = cell * 0.8f;
        fillPaint.setTextSize(size);
        strokePaint.setTextSize(size);

        Paint.FontMetrics metrics = fillPaint.getFontMetrics();
        float baseline = cy - (metrics.ascent + metrics.descent) / 2f;

        strokePaint.setColor(white ? OUTLINE_DARK : OUTLINE_LIGHT);
        strokePaint.setStrokeWidth(cell * 0.04f);
        canvas.drawText(glyph, cx, baseline, strokePaint);

        fillPaint.setColor(white ? WHITE_PIECE : BLACK_PIECE);
        canvas.drawText(glyph, cx, baseline, fillPaint);
    }

    private void drawArrow(Canvas canvas, Arrow arrow, float cell) {
        float ax = centerX(arrow.from, cell);
        float ay = centerY(arrow.from, cell);
        float bx = centerX(arrow.to, cell);
        float by = centerY(arrow.to, cell);
        float dx = bx - ax;
        float dy = by - ay;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length == 0f) {
            return;
        }
        float ux = dx / length;
        float uy = dy / length;
        float head = cell * 0.34f;
        float baseX = bx - ux * head;
        float baseY = by - uy * head;
        float px = -uy * head * 0.55f;
        float py = ux * head * 0.55f;

        int color = arrow.primary ? ARROW_PRIMARY : ARROW_FAINT;
        arrowPaint.setColor(color);

        arrowPaint.setStyle(Paint.Style.STROKE);
        arrowPaint.setStrokeWidth(cell * (arrow.primary ? 0.14f : 0.10f));
        canvas.drawLine(ax, ay, baseX, baseY, arrowPaint);

        Path tip = new Path();
        tip.moveTo(bx, by);
        tip.lineTo(baseX + px, baseY + py);
        tip.lineTo(baseX - px, baseY - py);
        tip.close();
        arrowPaint.setStyle(Paint.Style.FILL);
        canvas.drawPath(tip, arrowPaint);
    }

    private void drawLabels(Canvas canvas, float cell) {
        labelPaint.setTextSize(cell * 0.18f);
        float pad = cell * 0.08f;
        for (int vr = 0; vr < 8; vr++) {
            for (int vf = 0; vf < 8; vf++) {
                int square = squareAt(vr, vf);
                boolean dark = (Board.fileOf(square) + Board.rankOf(square)) % 2 == 0;
                labelPaint.setColor(dark ? LABEL_ON_DARK : LABEL_ON_LIGHT);
                float left = vf * cell;
                float top = vr * cell;
                if (vf == 0) {
                    labelPaint.setTextAlign(Paint.Align.LEFT);
                    canvas.drawText(String.valueOf(Board.rankOf(square) + 1), left + pad,
                            top + labelPaint.getTextSize() + pad, labelPaint);
                }
                if (vr == 7) {
                    labelPaint.setTextAlign(Paint.Align.RIGHT);
                    canvas.drawText(String.valueOf((char) ('a' + Board.fileOf(square))),
                            left + cell - pad, top + cell - pad, labelPaint);
                }
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            return true;
        }
        if (action == MotionEvent.ACTION_UP) {
            float cell = getWidth() / 8f;
            int vf = (int) (event.getX() / cell);
            int vr = (int) (event.getY() / cell);
            if (listener != null && vf >= 0 && vf < 8 && vr >= 0 && vr < 8) {
                listener.onSquareTapped(squareAt(vr, vf));
            }
            performClick();
            return true;
        }
        return super.onTouchEvent(event);
    }

    /** Ekrandaki satır/sütun konumundan tahta karesi (a1 = 0). */
    private int squareAt(int vr, int vf) {
        int file = flipped ? 7 - vf : vf;
        int rank = flipped ? vr : 7 - vr;
        return Board.square(file, rank);
    }

    private float centerX(int square, float cell) {
        int file = Board.fileOf(square);
        int vf = flipped ? 7 - file : file;
        return (vf + 0.5f) * cell;
    }

    private float centerY(int square, float cell) {
        int rank = Board.rankOf(square);
        int vr = flipped ? rank : 7 - rank;
        return (vr + 0.5f) * cell;
    }
}
