/*
 * SPDX-License-Identifier: Apache-2.0
 */
package io.chaldeaprjkt.gamespace.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.media.session.PlaybackState;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import io.chaldeaprjkt.gamespace.R;

/** Seek bar whose played part is a wave that moves while audio is playing. */
public class WavySeekBar extends View {

    public interface OnSeekListener {
        void onSeek(long positionMs);
    }

    private final Paint mPlayed = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mRemaining = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mWave = new Path();
    private final float mDensity;

    private PlaybackState mState;
    private long mDuration;
    private float mScrub = -1f;
    private OnSeekListener mListener;

    public WavySeekBar(Context context, AttributeSet attrs) {
        super(context, attrs);
        mDensity = context.getResources().getDisplayMetrics().density;
        for (Paint paint : new Paint[] {mPlayed, mRemaining}) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(4 * mDensity);
        }
        mPlayed.setColor(context.getColor(R.color.player_primary));
        mRemaining.setColor(context.getColor(R.color.player_on_container));
        mRemaining.setAlpha(56);
    }

    void setOnSeekListener(OnSeekListener listener) {
        mListener = listener;
    }

    void setPlayback(PlaybackState state, long durationMs) {
        mState = state;
        mDuration = durationMs;
        invalidate();
    }

    private boolean isPlaying() {
        return mState != null && mState.getState() == PlaybackState.STATE_PLAYING;
    }

    private boolean canSeek() {
        return mDuration > 0 && mState != null
                && (mState.getActions() & PlaybackState.ACTION_SEEK_TO) != 0;
    }

    private float fraction() {
        if (mScrub >= 0) return mScrub;
        if (mState == null || mDuration <= 0) return 0f;
        long position = mState.getPosition();
        if (isPlaying()) {
            position += (long) ((SystemClock.elapsedRealtime()
                    - mState.getLastPositionUpdateTime()) * mState.getPlaybackSpeed());
        }
        return Math.max(0f, Math.min(1f, position / (float) mDuration));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        final float start = 7 * mDensity;
        final float end = getWidth() - start;
        final float middle = getHeight() / 2f;
        final float thumb = start + (end - start) * fraction();
        final boolean animate = isPlaying() && ValueAnimator.areAnimatorsEnabled();

        final float amplitude = animate ? 3 * mDensity : 0f;
        final float length = 40 * mDensity;
        final float phase = animate ? (SystemClock.uptimeMillis() % 1000) / 1000f : 0f;
        mWave.reset();
        for (float x = start; x <= thumb; x += mDensity) {
            final float y = middle + amplitude
                    * (float) Math.sin(2 * Math.PI * ((x - start) / length - phase));
            if (x == start) {
                mWave.moveTo(x, y);
            } else {
                mWave.lineTo(x, y);
            }
        }
        if (mDuration > 0) {
            canvas.drawPath(mWave, mPlayed);
        }
        final float gap = mDuration > 0 ? 10 * mDensity : 0f;
        if (thumb + gap < end) {
            canvas.drawLine(thumb + gap, middle, end, middle, mRemaining);
        }
        if (mDuration > 0) {
            mPlayed.setStyle(Paint.Style.FILL);
            canvas.drawCircle(thumb, middle, 6 * mDensity, mPlayed);
            mPlayed.setStyle(Paint.Style.STROKE);
        }
        if (animate && isShown()) {
            postInvalidateOnAnimation();
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!canSeek()) return false;
        final float start = 7 * mDensity;
        final float touched = Math.max(0f,
                Math.min(1f, (event.getX() - start) / (getWidth() - 2 * start)));
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                mScrub = touched;
                break;
            case MotionEvent.ACTION_MOVE:
                mScrub = touched;
                break;
            case MotionEvent.ACTION_UP:
                if (mListener != null) mListener.onSeek((long) (touched * mDuration));
                mScrub = -1f;
                break;
            default:
                mScrub = -1f;
                break;
        }
        invalidate();
        return true;
    }
}
