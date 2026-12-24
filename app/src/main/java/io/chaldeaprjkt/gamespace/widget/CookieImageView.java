/*
 * SPDX-License-Identifier: Apache-2.0
 */
package io.chaldeaprjkt.gamespace.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.util.AttributeSet;
import android.widget.ImageView;

/** Artwork clipped to a nine sided cookie, like the Sonvra mini player. */
public class CookieImageView extends ImageView {

    private final Path mPath = new Path();
    private final Paint mMask = new Paint(Paint.ANTI_ALIAS_FLAG);

    private int mFill;

    /** Colours the whole cookie behind the image, or nothing when 0. */
    void setFillColor(int color) {
        mFill = color;
        invalidate();
    }

    public CookieImageView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setScaleType(ScaleType.CENTER_CROP);
        mMask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        final float radius = Math.min(w, h) / 2f;
        mPath.reset();
        for (int degree = 0; degree < 360; degree += 2) {
            final double angle = Math.toRadians(degree - 90);
            final double r = radius * (0.94 + 0.06 * Math.cos(9 * Math.toRadians(degree)));
            final float x = (float) (w / 2f + r * Math.cos(angle));
            final float y = (float) (h / 2f + r * Math.sin(angle));
            if (degree == 0) {
                mPath.moveTo(x, y);
            } else {
                mPath.lineTo(x, y);
            }
        }
        mPath.close();
        mPath.setFillType(Path.FillType.INVERSE_WINDING);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        final int layer = canvas.saveLayer(0, 0, getWidth(), getHeight(), null);
        if (mFill != 0) canvas.drawColor(mFill);
        super.onDraw(canvas);
        canvas.drawPath(mPath, mMask);
        canvas.restoreToCount(layer);
    }
}
