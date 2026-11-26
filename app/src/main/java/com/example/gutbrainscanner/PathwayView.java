package com.example.gutbrainscanner;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.view.View;

/**
 * Animation of a food's trip to the brain: Food → Gut → Messenger → Brain.
 * A glowing dot travels down the path and each stop lights up as it arrives.
 * Tap to pause or play.
 */
public class PathwayView extends View {

    public interface OnStage {
        void stage(int index);
    }

    private static final String[] ICONS = {"plate", "gut", "pulse", "brain"};
    private static final long STEP_MS = 2600;

    private final String[] labels;
    private final int accent;
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Drawable[] iconsOn = new Drawable[4];
    private final Drawable[] iconsOff = new Drawable[4];
    private long start = -1;
    private long pausedAt = -1;
    private int lastStage = -1;
    private OnStage listener;

    public PathwayView(Context c, String[] labels, boolean good) {
        super(c);
        this.labels = labels;
        this.accent = good ? Ui.PRIMARY : Ui.BAD;
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeWidth(Ui.dp(c, 3));
        text.setTypeface(Ui.MEDIUM);
        text.setTextSize(Ui.dp(c, 15));
        for (int i = 0; i < 4; i++) {
            iconsOn[i] = Icons.get(ICONS[i], Ui.DARK ? Color.parseColor("#0E1411") : Color.WHITE);
            iconsOff[i] = Icons.get(ICONS[i], Ui.MUTED);
        }
        setOnClickListener(v -> togglePause());
        setContentDescription(String.join(", then ", labels));
    }

    public void setOnStage(OnStage l) {
        this.listener = l;
    }

    public void restart() {
        start = -1;
        pausedAt = -1;
        lastStage = -1;
        invalidate();
    }

    private void togglePause() {
        long now = System.currentTimeMillis();
        if (pausedAt < 0) {
            pausedAt = now;
        } else {
            start += now - pausedAt;
            pausedAt = -1;
        }
        invalidate();
    }

    @Override
    protected void onMeasure(int w, int h) {
        int width = MeasureSpec.getSize(w);
        setMeasuredDimension(width, Ui.dp(getContext(), 340));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        long now = pausedAt >= 0 ? pausedAt : System.currentTimeMillis();
        if (start < 0) start = now;
        // 4 stops, then a short rest at the brain before starting over
        long cycle = STEP_MS * 4;
        float p = ((now - start) % cycle) / (float) STEP_MS; // 0..4
        float travel = Math.min(3f, p);                      // dot position 0..3

        Context c = getContext();
        int padTop = Ui.dp(c, 30), padBottom = Ui.dp(c, 30);
        float x = Ui.dp(c, 44);
        float gap = (getHeight() - padTop - padBottom) / 3f;
        float r = Ui.dp(c, 24);

        // Track
        line.setColor(Ui.BORDER);
        canvas.drawLine(x, padTop, x, padTop + gap * 3, line);
        // Travelled part
        line.setColor(accent);
        canvas.drawLine(x, padTop, x, padTop + gap * travel, line);

        int stage = (int) Math.floor(travel + 0.02f);
        for (int i = 0; i < 4; i++) {
            float cy = padTop + gap * i;
            boolean on = i <= stage;
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(on ? accent : Ui.CARD);
            canvas.drawCircle(x, cy, r, fill);
            fill.setStyle(Paint.Style.STROKE);
            fill.setStrokeWidth(Ui.dp(c, 2));
            fill.setColor(on ? accent : Ui.BORDER);
            canvas.drawCircle(x, cy, r, fill);
            Drawable d = on ? iconsOn[i] : iconsOff[i];
            int s = (int) (r * 0.95f);
            d.setBounds((int) (x - s / 2f), (int) (cy - s / 2f), (int) (x + s / 2f), (int) (cy + s / 2f));
            d.draw(canvas);

            text.setColor(on ? Ui.TEXT : Ui.MUTED);
            text.setTextSize(Ui.dp(c, i == stage ? 17 : 15));
            canvas.drawText(L.t(labels[i]), x + r + Ui.dp(c, 18), cy + Ui.dp(c, 6), text);
        }

        // The traveling dot, with a soft glow
        float dy = padTop + gap * travel;
        if (travel < 3f) {
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(Color.argb(60, Color.red(accent), Color.green(accent), Color.blue(accent)));
            canvas.drawCircle(x, dy, Ui.dp(c, 14), fill);
            fill.setColor(accent);
            canvas.drawCircle(x, dy, Ui.dp(c, 7), fill);
        }

        if (pausedAt >= 0) {
            text.setColor(Ui.MUTED);
            text.setTextSize(Ui.dp(c, 12));
            canvas.drawText(L.t("Paused. Tap to play"), x + r + Ui.dp(c, 18), getHeight() - Ui.dp(c, 6), text);
        }

        if (stage != lastStage) {
            lastStage = stage;
            if (listener != null) post(() -> listener.stage(stage));
        }
        if (pausedAt < 0) postInvalidateOnAnimation();
    }
}
