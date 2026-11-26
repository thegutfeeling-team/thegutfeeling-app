package com.example.gutbrainscanner;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** A circular progress ring with the score in the middle. */
public class ScoreRing extends View {

    private final int value;
    private final int max;
    private final int color;
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint big = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint small = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();

    public ScoreRing(Context c, int value, int max, int color) {
        super(c);
        this.value = value;
        this.max = max;
        this.color = color;
        float stroke = Ui.dp(c, 8);
        track.setStyle(Paint.Style.STROKE);
        track.setStrokeWidth(stroke);
        track.setColor(Ui.PRIMARY_SOFT);
        arc.setStyle(Paint.Style.STROKE);
        arc.setStrokeWidth(stroke);
        arc.setStrokeCap(Paint.Cap.ROUND);
        arc.setColor(color);
        big.setColor(Ui.TEXT);
        big.setTextAlign(Paint.Align.CENTER);
        big.setTypeface(Ui.MEDIUM);
        small.setColor(Ui.MUTED);
        small.setTextAlign(Paint.Align.CENTER);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        float pad = arc.getStrokeWidth() / 2f + 2;
        float size = Math.min(w, h);
        oval.set((w - size) / 2f + pad, (h - size) / 2f + pad, (w + size) / 2f - pad, (h + size) / 2f - pad);
        canvas.drawArc(oval, 0, 360, false, track);
        float sweep = max <= 0 ? 0 : 360f * Math.max(0, Math.min(value, max)) / max;
        canvas.drawArc(oval, -90, sweep, false, arc);
        big.setTextSize(size * 0.30f);
        small.setTextSize(size * 0.12f);
        canvas.drawText(String.valueOf(value), w / 2f, h / 2f + size * 0.08f, big);
        canvas.drawText("of " + max, w / 2f, h / 2f + size * 0.25f, small);
    }
}
