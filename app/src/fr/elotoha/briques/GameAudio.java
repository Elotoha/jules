package fr.elotoha.briques;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.SoundPool;

final class GameAudio {
    enum Cue { PILOT, CAR, TRACK, START, WIN, ROLLOVER }

    private final SoundPool pool;
    private final MediaPlayer intro;
    private final int[] effects;
    private boolean enabled;

    GameAudio(Context context, boolean enabled) {
        this.enabled = enabled;
        AudioAttributes attributes = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
        intro = MediaPlayer.create(context, R.raw.space_intro, attributes, AudioManager.AUDIO_SESSION_ID_GENERATE);
        if (intro != null) intro.setVolume(0.65f, 0.65f);
        pool = new SoundPool.Builder().setMaxStreams(3).setAudioAttributes(attributes).build();
        int[] resources = {R.raw.pilot_selected, R.raw.car_selected, R.raw.track_selected,
            R.raw.race_start, R.raw.race_win, R.raw.race_rollover};
        effects = new int[resources.length];
        for (int i = 0; i < resources.length; i++) effects[i] = pool.load(context, resources[i], 1);
    }

    boolean enabled() { return enabled; }

    void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) pauseIntro();
    }

    void play(Cue cue) {
        if (enabled) pool.play(effects[cue.ordinal()], 0.62f, 0.62f, 1, 0, 1);
    }

    void playIntro() {
        if (enabled && intro != null) intro.start();
    }

    void pauseIntro() {
        if (intro != null && intro.isPlaying()) intro.pause();
    }

    void release() {
        if (intro != null) intro.release();
        pool.release();
    }
}
