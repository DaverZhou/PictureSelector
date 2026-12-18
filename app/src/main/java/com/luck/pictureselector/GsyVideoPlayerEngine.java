package com.luck.pictureselector;

import android.content.Context;
import android.view.View;

import com.luck.picture.lib.config.SelectorProviders;
import com.luck.picture.lib.engine.VideoPlayerEngine;
import com.luck.picture.lib.entity.LocalMedia;
import com.luck.picture.lib.interfaces.OnPlayerListener;
import com.shuyu.gsyvideoplayer.player.PlayerFactory;
import com.shuyu.gsyvideoplayer.video.StandardGSYVideoPlayer;
import com.shuyu.gsyvideoplayer.video.base.GSYVideoViewBridge;

import java.util.concurrent.CopyOnWriteArrayList;

import tv.danmaku.ijk.media.exo2.Exo2PlayerManager;

final class GsyVideoPlayerEngine implements VideoPlayerEngine<GsyVideoPlayerEngine.PreviewPlayer> {
    private final CopyOnWriteArrayList<OnPlayerListener> listeners = new CopyOnWriteArrayList<>();

    @Override
    public View onCreateVideoPlayer(Context context) {
        return new PreviewPlayer(context);
    }

    @Override
    public void onStarPlayer(PreviewPlayer player, LocalMedia media) {
        PlayerFactory.setPlayManager(Exo2PlayerManager.class);
        player.setLooping(SelectorProviders.getInstance().getSelectorConfig().isLoopAutoPlay);
        if (player.setUp(media.getAvailablePath(), false, "")) {
            player.startPlayLogic();
        } else {
            player.dispatch(OnPlayerListener::onPlayerError);
        }
    }

    @Override
    public void onResume(PreviewPlayer player) {
        if (player.ownsPlayback()) {
            player.onVideoResume(false);
        }
    }

    @Override
    public void onPause(PreviewPlayer player) {
        if (player.ownsPlayback()) {
            player.onVideoPause();
        }
    }

    @Override
    public boolean isPlaying(PreviewPlayer player) {
        return player.ownsPlayback() && player.getGSYVideoManager().isPlaying();
    }

    @Override
    public void addPlayListener(OnPlayerListener listener) {
        listeners.addIfAbsent(listener);
    }

    @Override
    public void removePlayListener(OnPlayerListener listener) {
        if (listener == null) {
            listeners.clear();
        } else {
            listeners.remove(listener);
        }
    }

    @Override
    public void addPlayListener(PreviewPlayer player, OnPlayerListener listener) {
        player.listener = listener;
    }

    @Override
    public void removePlayListener(PreviewPlayer player, OnPlayerListener listener) {
        if (player.listener == listener) {
            player.listener = null;
        }
    }

    @Override
    public void onPlayerAttachedToWindow(PreviewPlayer player) {
        // GSY creates the playback session when startPlayLogic is called.
    }

    @Override
    public void onPlayerDetachedFromWindow(PreviewPlayer player) {
        destroy(player);
    }

    @Override
    public void destroy(PreviewPlayer player) {
        if (player.ownsPlayback()) {
            GSYVideoViewBridge manager = player.getGSYVideoManager();
            player.onCompletion();
            manager.releaseMediaPlayer();
        }
    }

    private interface PlaybackEvent {
        void notify(OnPlayerListener listener);
    }

    final class PreviewPlayer extends StandardGSYVideoPlayer {
        private OnPlayerListener listener;

        PreviewPlayer(Context context) {
            super(context);
            getTitleTextView().setVisibility(GONE);
            getBackButton().setVisibility(GONE);
            getFullscreenButton().setVisibility(GONE);
            setIsTouchWiget(false);
        }

        boolean ownsPlayback() {
            return getGSYVideoManager().listener() == this;
        }

        @Override
        protected void setStateAndUi(int state) {
            int previousState = getCurrentState();
            super.setStateAndUi(state);
            if (state == CURRENT_STATE_PLAYING) {
                dispatch(OnPlayerListener::onPlayerReady);
            } else if (state == CURRENT_STATE_PREPAREING || state == CURRENT_STATE_PLAYING_BUFFERING_START) {
                dispatch(OnPlayerListener::onPlayerLoading);
            } else if (state == CURRENT_STATE_ERROR) {
                dispatch(OnPlayerListener::onPlayerError);
            } else if (state == CURRENT_STATE_AUTO_COMPLETE
                    || (state == CURRENT_STATE_NORMAL && previousState != CURRENT_STATE_NORMAL)) {
                dispatch(OnPlayerListener::onPlayerEnd);
            }
        }

        private void dispatch(PlaybackEvent event) {
            if (listener != null) {
                event.notify(listener);
            }
            for (OnPlayerListener registeredListener : listeners) {
                event.notify(registeredListener);
            }
        }
    }
}
