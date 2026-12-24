/*
 * SPDX-License-Identifier: Apache-2.0
 */
package io.chaldeaprjkt.gamespace.widget;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.os.UserHandle;
import android.util.AttributeSet;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

import io.chaldeaprjkt.gamespace.R;

/** Controls the active media session from the game panel. */
public class MiniPlayerView extends LinearLayout {

    private static final String DEFAULT_PLAYER = "app.sonvra";

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final MediaSessionManager mSessionManager;
    private MediaController mController;

    private CookieImageView mArt;
    private TextView mTitle;
    private TextView mArtist;
    private ImageButton mPrevious;
    private ImageButton mPlay;
    private ImageButton mNext;
    private WavySeekBar mSeek;

    private final MediaSessionManager.OnActiveSessionsChangedListener mSessionsListener =
            this::selectController;

    private final MediaController.Callback mCallback = new MediaController.Callback() {
        @Override
        public void onPlaybackStateChanged(PlaybackState state) {
            update();
        }

        @Override
        public void onMetadataChanged(MediaMetadata metadata) {
            update();
        }

        @Override
        public void onSessionDestroyed() {
            selectController(mSessionManager.getActiveSessions(null));
        }
    };

    public MiniPlayerView(Context context, AttributeSet attrs) {
        super(context, attrs);
        mSessionManager = context.getSystemService(MediaSessionManager.class);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        mArt = findViewById(R.id.player_art);
        mTitle = findViewById(R.id.player_title);
        mArtist = findViewById(R.id.player_artist);
        mPrevious = findViewById(R.id.player_previous);
        mPlay = findViewById(R.id.player_play);
        mNext = findViewById(R.id.player_next);
        mSeek = findViewById(R.id.player_seek);

        mPrevious.setOnClickListener(v -> {
            if (mController != null) mController.getTransportControls().skipToPrevious();
        });
        mNext.setOnClickListener(v -> {
            if (mController != null) mController.getTransportControls().skipToNext();
        });
        mPlay.setOnClickListener(v -> {
            if (mController == null) {
                openPlayer();
            } else if (isPlaying()) {
                mController.getTransportControls().pause();
            } else {
                mController.getTransportControls().play();
            }
        });
        mSeek.setOnSeekListener(position -> {
            if (mController != null) mController.getTransportControls().seekTo(position);
        });
        findViewById(R.id.player_art).setOnClickListener(v -> openPlayer());
        findViewById(R.id.player_info).setOnClickListener(v -> openPlayer());
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        mSessionManager.addOnActiveSessionsChangedListener(mSessionsListener, null, mHandler);
        selectController(mSessionManager.getActiveSessions(null));
    }

    @Override
    protected void onDetachedFromWindow() {
        mSessionManager.removeOnActiveSessionsChangedListener(mSessionsListener);
        if (mController != null) mController.unregisterCallback(mCallback);
        mController = null;
        super.onDetachedFromWindow();
    }

    /** Prefers the session that is playing, then the most recent one. */
    private void selectController(List<MediaController> controllers) {
        MediaController selected = null;
        if (controllers != null) {
            for (MediaController controller : controllers) {
                if (controller.getMetadata() == null) continue;
                if (selected == null) selected = controller;
                final PlaybackState state = controller.getPlaybackState();
                if (state != null && state.getState() == PlaybackState.STATE_PLAYING) {
                    selected = controller;
                    break;
                }
            }
        }
        if (mController != null) mController.unregisterCallback(mCallback);
        mController = selected;
        if (mController != null) mController.registerCallback(mCallback, mHandler);
        update();
    }

    private boolean isPlaying() {
        final PlaybackState state = mController == null ? null : mController.getPlaybackState();
        return state != null && state.getState() == PlaybackState.STATE_PLAYING;
    }

    private void update() {
        final MediaMetadata metadata = mController == null ? null : mController.getMetadata();
        final boolean active = metadata != null;

        Bitmap art = null;
        if (active) {
            art = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
            if (art == null) art = metadata.getBitmap(MediaMetadata.METADATA_KEY_ART);
            if (art == null) art = metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON);
        }
        if (art != null) {
            mArt.setImageTintList(null);
            mArt.setFillColor(0);
            mArt.setBackground(null);
            mArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
            mArt.setImageBitmap(art);
        } else {
            mArt.setImageTintList(ColorStateList.valueOf(
                    getContext().getColor(R.color.player_on_primary)));
            mArt.setFillColor(getContext().getColor(R.color.player_primary));
            mArt.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            mArt.setImageResource(R.drawable.ic_player_note);
        }

        mTitle.setText(active ? metadata.getText(MediaMetadata.METADATA_KEY_TITLE)
                : getContext().getText(R.string.player_idle_title));
        mArtist.setText(active ? metadata.getText(MediaMetadata.METADATA_KEY_ARTIST)
                : getContext().getText(R.string.player_idle_summary));

        setButtonEnabled(mPrevious, active);
        setButtonEnabled(mNext, active);
        mPlay.setImageResource(isPlaying()
                ? R.drawable.ic_player_pause : R.drawable.ic_player_play);
        mPlay.setSelected(isPlaying());
        mPlay.setContentDescription(getContext().getString(
                isPlaying() ? R.string.player_pause : R.string.player_play));
        mSeek.setPlayback(active ? mController.getPlaybackState() : null,
                active ? metadata.getLong(MediaMetadata.METADATA_KEY_DURATION) : 0);
    }

    private static void setButtonEnabled(View button, boolean enabled) {
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : 0.38f);
    }

    /** Opens the player in a freeform window so the game stays on screen. */
    private void openPlayer() {
        final String packageName = mController != null
                ? mController.getPackageName() : DEFAULT_PLAYER;
        final PackageManager pm = getContext().getPackageManager();
        final Intent launch = pm.getLaunchIntentForPackage(packageName);
        if (launch == null || launch.getComponent() == null) return;
        getContext().sendBroadcast(new Intent("com.libremobileos.freeform.START_FREEFORM")
                .setPackage("com.libremobileos.freeform")
                .putExtra("packageName", packageName)
                .putExtra("activityName", launch.getComponent().getClassName())
                .putExtra("userId", UserHandle.myUserId()));
    }
}
