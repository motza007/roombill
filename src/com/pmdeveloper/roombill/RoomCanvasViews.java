package com.pmdeveloper.roombill;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/**
 * Custom Canvas Views for RoomBill:
 * 1. RoomBackdropView: Pastel Warm Teal & Champagne Amber 3D ambient spheres behind frosted glass.
 * 2. CollectionArcView: Monthly collection rate ring gauge.
 */
public final class RoomCanvasViews {

    private RoomCanvasViews() {}

    public static final class RoomBackdropView extends View {
        private final boolean dark;
        private final Paint orbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public RoomBackdropView(Context ctx, boolean dark) {
            super(ctx);
            this.dark = dark;
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            c.drawColor(dark ? 0xFF081110 : 0xFFEEF7F6);

            float r1 = w * 0.48f;
            orbPaint.setShader(new RadialGradient(
                    w * 0.14f, h * 0.14f, r1,
                    new int[]{dark ? 0x550D9488 : 0x4414B8A6, 0x000D9488},
                    null, Shader.TileMode.CLAMP));
            c.drawCircle(w * 0.14f, h * 0.14f, r1, orbPaint);

            float r2 = w * 0.44f;
            orbPaint.setShader(new RadialGradient(
                    w * 0.88f, h * 0.48f, r2,
                    new int[]{dark ? 0x44D97706 : 0x3DF59E0B, 0x00D97706},
                    null, Shader.TileMode.CLAMP));
            c.drawCircle(w * 0.88f, h * 0.48f, r2, orbPaint);

            float r3 = w * 0.40f;
            orbPaint.setShader(new RadialGradient(
                    w * 0.24f, h * 0.86f, r3,
                    new int[]{dark ? 0x332DD4BF : 0x332DD4BF, 0x002DD4BF},
                    null, Shader.TileMode.CLAMP));
            c.drawCircle(w * 0.24f, h * 0.86f, r3, orbPaint);
        }
    }

    public static final class CollectionArcView extends View {
        private float ratio = 0f;
        private int centerTextColor = 0xFF0E2220;
        private int trackColor = 0x260D9488;
        private int fillColor = 0xFF0D9488;

        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint txtPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF arcRect = new RectF();

        public CollectionArcView(Context ctx, boolean dark) {
            super(ctx);
            if (dark) {
                centerTextColor = 0xFFEFFAF8;
                trackColor = 0x3334D399;
                fillColor = 0xFF2DD4BF;
            }
            trackPaint.setStyle(Paint.Style.STROKE);
            trackPaint.setStrokeCap(Paint.Cap.ROUND);
            trackPaint.setColor(trackColor);

            arcPaint.setStyle(Paint.Style.STROKE);
            arcPaint.setStrokeCap(Paint.Cap.ROUND);
            arcPaint.setColor(fillColor);

            txtPaint.setColor(centerTextColor);
            txtPaint.setTextAlign(Paint.Align.CENTER);
            txtPaint.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
        }

        public void setProgress(double collected, double expected) {
            if (expected <= 0.01) {
                ratio = 0f;
            } else {
                ratio = (float) Math.max(0.0, Math.min(1.0, collected / expected));
            }
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth();
            int h = getHeight();
            int size = Math.min(w, h);
            if (size <= 0) return;

            float stroke = size * 0.13f;
            trackPaint.setStrokeWidth(stroke);
            arcPaint.setStrokeWidth(stroke);

            float pad = stroke * 0.7f;
            float cx = w * 0.5f;
            float cy = h * 0.5f;
            float rad = size * 0.5f - pad;
            arcRect.set(cx - rad, cy - rad, cx + rad, cy + rad);

            c.drawOval(arcRect, trackPaint);
            c.drawArc(arcRect, -90f, 360f * ratio, false, arcPaint);

            txtPaint.setTextSize(size * 0.25f);
            Paint.FontMetrics fm = txtPaint.getFontMetrics();
            float ty = cy - (fm.ascent + fm.descent) * 0.5f;
            c.drawText(Math.round(ratio * 100f) + "%", cx, ty, txtPaint);
        }
    }
}
