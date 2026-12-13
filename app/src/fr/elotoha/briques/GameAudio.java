package fr.elotoha.briques;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.SoundPool;

final class GameAudio {
    enum Cue { PILOT, CAR, TRACK, START, WIN, ROLLOVER, JUMP, LANDING, TRICK, IGNITION }

    private final SoundPool pool;
    private final MediaPlayer intro;
    private final int[] effects;
    private final int engine;
    private int engineStream, gear;
    private float rpm = .55f, gain;
    private static final int[] UPSHIFT = {74, 128, 187, 252, 325};
    private boolean enabled;

    GameAudio(Context context, boolean enabled) {
        this.enabled = enabled;
        AudioAttributes attributes = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
        intro = MediaPlayer.create(context, R.raw.space_intro, attributes, AudioManager.AUDIO_SESSION_ID_GENERATE);
        if (intro != null) {
            intro.setVolume(0.65f, 0.65f);
            intro.setLooping(true);
        }
        pool = new SoundPool.Builder().setMaxStreams(4).setAudioAttributes(attributes).build();
        int[] resources = {R.raw.pilot_selected, R.raw.car_selected, R.raw.track_selected,
            R.raw.race_start, R.raw.race_win, R.raw.race_rollover,
            R.raw.race_jump, R.raw.race_landing, R.raw.race_trick, R.raw.car_ignition};
        effects = new int[resources.length];
        for (int i = 0; i < resources.length; i++) effects[i] = pool.load(context, resources[i], 1);
        engine = pool.load(context, R.raw.race_engine, 1);
    }

    boolean enabled() { return enabled; }

    void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) {
            pauseIntro();
            stopEngine();
        }
    }

    void play(Cue cue) {
        if (enabled) pool.play(effects[cue.ordinal()], 0.62f, 0.62f, 1, 0, 1);
    }

    void updateEngine(double speed, boolean throttle, boolean airborne) {
        if (!enabled || (!throttle && speed < 4)) {
            stopEngine();
            return;
        }
        if (!airborne) {
            while (gear < UPSHIFT.length && speed > UPSHIFT[gear]) gear++;
            while (gear > 0 && speed < UPSHIFT[gear - 1] - 18) gear--;
        }
        double redline = gear == UPSHIFT.length ? 420 : UPSHIFT[gear];
        float target = (float) Math.min(1.94, .53 + 1.23 * speed / redline
            + (throttle ? airborne ? .33 : .13 : -.12));
        rpm += (target - rpm) * (target < rpm ? .42f : .27f);
        gain += ((throttle ? .46f : .13f) - gain) * .32f;
        float rate = Math.max(.5f, rpm);
        float volume = gain;
        if (engineStream == 0) {
            engineStream = pool.play(engine, volume, volume, 2, -1, rate);
        } else {
            pool.setRate(engineStream, rate);
            pool.setVolume(engineStream, volume, volume);
        }
    }

    void stopEngine() {
        gear = 0;
        rpm = .55f;
        gain = 0;
        if (engineStream == 0) return;
        pool.stop(engineStream);
        engineStream = 0;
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
