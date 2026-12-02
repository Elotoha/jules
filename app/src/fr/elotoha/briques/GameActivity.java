package fr.elotoha.briques;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Locale;

public final class GameActivity extends Activity {
    static final int BACKGROUND = 0xff101528;
    static final int PANEL = 0xff1a2340;
    static final int TEXT = 0xfff6f7ff;
    static final int MUTED = 0xffbdc7e1;
    private static final int PILOT = 0, GARAGE = 1, MAP = 2, RACE = 3, FINISH = 4, LOADING = 5;
    private static final long INTRO_MS = 4000, OUTRO_MS = 1750;
    private enum Drive { FRONT, REAR, BRAKE, THROTTLE }
    private static final String[] COLOR_NAMES = {"Origine", "Menthe", "Or", "Rose", "Bleu", "Prune", "Citron", "Blanc"};

    private enum GearSlot {
        HELMET("helmet", "Casque", World.HELMETS),
        TOP("top", "Haut", World.TOPS),
        BOTTOM("bottom", "Bas", World.BOTTOMS),
        COLOR("suit", "Couleur", COLOR_NAMES);

        final String key, label;
        final String[] choices;

        GearSlot(String key, String label, String[] choices) {
            this.key = key;
            this.label = label;
            this.choices = choices;
        }
    }

    private final TextView[] gearValues = new TextView[GearSlot.values().length];
    private SharedPreferences profile;
    private int screen;
    private int pilot, car, wheels, motor, paint, track;
    private int pilotPreview, carPreview;
    private int balance, openPilots, openCars, openTracks;
    private final boolean[] held = new boolean[Drive.values().length];
    private final long[] pulseUntil = new long[Drive.values().length];
    private final Button[] driveButtons = new Button[Drive.values().length];
    private boolean paused, foreground, tickScheduled, nextLevelUnlocked;
    private long lastFrame, introStart, raceEnd;
    private final Runnable introComplete = this::finishIntro;
    private GameAudio audio;
    private World.Race race;
    private LinearLayout root, header;
    private TextView walletLabel, workshopSubtitle, vehicleStats;
    private TextView raceProgress, raceSpeed, raceWarning;
    private FrameLayout previewPanel;
    private Button catalogAction;
    private ScrollView workshopScroll;
    private Button pauseButton;
    private SceneView scene;

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        hideBars();
        profile = getSharedPreferences("garage", MODE_PRIVATE);
        balance = profile.getInt("balance", 0);
        openPilots = profile.getInt("pilots", 1);
        openCars = profile.getInt("cars", 1);
        openTracks = profile.getInt("tracks", 1);
        pilot = profile.getInt("pilot", 0);
        migrateOutfit();
        car = profile.getInt("car", 0);
        wheels = profile.getInt("wheels", 0);
        motor = profile.getInt("motor", 0);
        paint = profile.getInt("paint", 0);
        track = profile.getInt("track", 0);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        audio = new GameAudio(this, profile.getBoolean("sound", true));
        showLoading();
    }

    private void save() {
        save(profile.edit()).apply();
    }

    private SharedPreferences.Editor save(SharedPreferences.Editor editor) {
        return editor.putInt("balance", balance).putInt("pilots", openPilots)
            .putInt("cars", openCars).putInt("tracks", openTracks).putInt("pilot", pilot)
            .putInt("car", car).putInt("wheels", wheels)
            .putInt("motor", motor).putInt("paint", paint).putInt("track", track);
    }

    private void migrateOutfit() {
        if (!profile.contains("suit")) return;
        SharedPreferences.Editor editor = profile.edit();
        for (GearSlot slot : GearSlot.values()) {
            editor.putInt(gearKey(pilot, slot), profile.getInt(slot.key, 0));
            editor.remove(slot.key);
        }
        editor.apply();
    }

    private static String gearKey(int pilot, GearSlot slot) {
        return "outfit." + pilot + "." + slot.key;
    }

    private int gear(int pilot, GearSlot slot) {
        return profile.getInt(gearKey(pilot, slot), 0);
    }

    private void hideBars() {
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (focused) hideBars();
        else if (screen == RACE && !race.isOver()) setPaused(true);
    }

    @Override protected void onResume() {
        super.onResume();
        foreground = true;
        lastFrame = 0;
        if (screen == LOADING && introStart != 0) resumeIntro();
        scheduleFrame();
    }

    @Override protected void onPause() {
        foreground = false;
        if (screen == LOADING) {
            root.removeCallbacks(introComplete);
            audio.pauseIntro();
        }
        if (screen == RACE && !race.isOver()) setPaused(true);
        super.onPause();
    }

    @Override protected void onDestroy() {
        root.removeCallbacks(introComplete);
        cancelFrame();
        audio.release();
        super.onDestroy();
    }

    private void showLoading() {
        screen = LOADING;
        root = column();
        root.setBackgroundColor(BACKGROUND);
        FrameLayout content = new FrameLayout(this);
        scene = new SceneView(this);
        scene.loadInSpace(INTRO_MS, this::startIntro);
        content.addView(scene, new FrameLayout.LayoutParams(-1, -1));
        Button skip = button("Passer", PANEL, TEXT, this::finishIntro);
        FrameLayout.LayoutParams skipPosition = new FrameLayout.LayoutParams(dp(84), dp(44), Gravity.RIGHT | Gravity.BOTTOM);
        skipPosition.rightMargin = skipPosition.bottomMargin = dp(18);
        content.addView(skip, skipPosition);
        root.addView(content, new LinearLayout.LayoutParams(-1, -1));
        setContentView(root);
    }

    private void startIntro() {
        if (screen != LOADING) return;
        introStart = SystemClock.uptimeMillis();
        if (foreground) resumeIntro();
    }

    private void resumeIntro() {
        long remaining = introStart + INTRO_MS - SystemClock.uptimeMillis();
        if (remaining <= 0) {
            finishIntro();
        } else {
            audio.playIntro();
            root.postDelayed(introComplete, remaining);
        }
    }

    private void finishIntro() {
        if (screen != LOADING) return;
        root.removeCallbacks(introComplete);
        audio.pauseIntro();
        showPilot();
        root.setAlpha(0.35f);
        root.animate().alpha(1).setDuration(280).start();
    }

    @Override public void onBackPressed() {
        if (screen == LOADING) {
            finishIntro();
        } else if (screen == RACE) {
            if (race.isOver()) {
                showRaceResult();
                return;
            }
            setPaused(true);
            new AlertDialog.Builder(this).setTitle("Quitter la course ?")
                .setMessage("Tu garderas les pièces déjà ramassées.")
                .setNegativeButton("Rester", null)
                .setPositiveButton("Quitter", (dialog, answer) -> {
                    balance += race.coins;
                    save();
                    showMap();
                }).show();
        } else if (screen == FINISH) {
            showMap();
        } else if (screen == MAP) {
            showGarage();
        } else if (screen == GARAGE) {
            showPilot();
        } else {
            super.onBackPressed();
        }
    }

    private void makeScreen(int current, String stage, String counter) {
        cancelFrame();
        screen = current;
        root = column();
        root.setBackgroundColor(BACKGROUND);
        root.setPadding(dp(16), dp(10), dp(16), dp(10));
        header = row();
        header.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(header, new LinearLayout.LayoutParams(-1, dp(40)));
        TextView brand = label("BRIQUES EN PISTE", 16, World.GOLD, true);
        header.addView(brand);
        TextView section = label(stage, 14, TEXT, true);
        section.setGravity(Gravity.CENTER);
        header.addView(section, new LinearLayout.LayoutParams(0, -1, 1));
        walletLabel = label(counter, 15, World.GOLD, true);
        if (!counter.isEmpty()) header.addView(walletLabel);
        if (current != RACE) {
            Button toggle = button(audio.enabled() ? "Son : oui" : "Son : non", PANEL, TEXT, () -> {});
            toggle.setOnClickListener(view -> {
                audio.setEnabled(!audio.enabled());
                profile.edit().putBoolean("sound", audio.enabled()).apply();
                toggle.setText(audio.enabled() ? "Son : oui" : "Son : non");
            });
            LinearLayout.LayoutParams soundPosition = new LinearLayout.LayoutParams(dp(79), dp(35));
            soundPosition.leftMargin = dp(9);
            header.addView(toggle, soundPosition);
        }
        setContentView(root);
    }

    private LinearLayout workshop(String title, String subtitle, int mode) {
        LinearLayout content = row();
        LinearLayout.LayoutParams contentParams = new LinearLayout.LayoutParams(-1, 0, 1);
        contentParams.topMargin = dp(6);
        root.addView(content, contentParams);

        previewPanel = new FrameLayout(this);
        content.addView(previewPanel, new LinearLayout.LayoutParams(0, -1, 1));
        scene = new SceneView(this);
        updatePreview(mode);
        previewPanel.addView(scene, new FrameLayout.LayoutParams(-1, -1));

        workshopScroll = new ScrollView(this);
        workshopScroll.setFillViewport(true);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(0, -1, 1);
        scrollParams.leftMargin = dp(10);
        content.addView(workshopScroll, scrollParams);
        LinearLayout menu = column();
        menu.setPadding(dp(12), dp(6), dp(12), dp(8));
        menu.setBackground(background(PANEL, 18));
        workshopScroll.addView(menu, new ScrollView.LayoutParams(-1, -2));
        menu.addView(label(title, 23, TEXT, true));
        workshopSubtitle = addText(menu, subtitle, 13, MUTED);
        return menu;
    }

    private void showPilot() {
        pilotPreview = pilot;
        makeScreen(PILOT, "1 / 3     Pilote", wallet());
        LinearLayout menu = workshop("Personnalise ton pilote", "", SceneView.PILOT);
        addCarousel("Pilote", () -> changePilot(-1), () -> changePilot(1));
        for (GearSlot slot : GearSlot.values()) {
            gearValues[slot.ordinal()] = cycleRow(menu, slot.label, slot.choices[gear(pilotPreview, slot)], delta -> {
                int choice = cycle(gear(pilotPreview, slot), delta, slot.choices.length);
                profile.edit().putInt(gearKey(pilotPreview, slot), choice).apply();
                updatePreview(SceneView.PILOT);
                return slot.choices[choice];
            });
        }
        catalogAction = footer(null, null, "", this::confirmPilot);
        updatePilotMenu();
    }

    private void changePilot(int delta) {
        pilotPreview = cycle(pilotPreview, delta, World.PILOTS.length);
        if (owns(openPilots, pilotPreview) && pilot != pilotPreview) {
            audio.play(GameAudio.Cue.PILOT);
            pilot = pilotPreview;
            save();
        }
        updatePilotMenu();
    }

    private void updatePilotMenu() {
        World.Pilot preview = World.PILOTS[pilotPreview];
        boolean owned = owns(openPilots, pilotPreview);
        workshopSubtitle.setText(catalogIndex(pilotPreview, World.PILOTS.length) + preview.family);
        for (GearSlot slot : GearSlot.values()) {
            gearValues[slot.ordinal()].setText(slot.choices[gear(pilotPreview, slot)]);
        }
        catalogAction.setText(owned ? "Construire le véhicule  ›" : unlockLabel(preview));
        walletLabel.setText(wallet());
        updatePreview(SceneView.PILOT);
    }

    private void confirmPilot() {
        if (owns(openPilots, pilotPreview)) {
            audio.play(GameAudio.Cue.PILOT);
            showGarage();
            root.setTranslationX(dp(46));
            root.setAlpha(0.42f);
            root.animate().translationX(0).alpha(1).setDuration(370)
                .setInterpolator(new DecelerateInterpolator()).start();
            return;
        }
        int choice = pilotPreview;
        buy(World.PILOTS[choice], () -> {
            openPilots |= 1 << choice;
            pilot = choice;
            save();
            audio.play(GameAudio.Cue.PILOT);
            updatePilotMenu();
        });
    }

    private void showGarage() {
        carPreview = car;
        makeScreen(GARAGE, "2 / 3     Garage", wallet());
        LinearLayout menu = workshop("Construis ton véhicule", "", SceneView.CAR);
        addCarousel("Châssis", () -> changeCar(-1), () -> changeCar(1));
        cycleRow(menu, "Roues", World.WHEELS[wheels].name, delta -> {
            wheels = cycle(wheels, delta, World.WHEELS.length);
            save();
            updateGarageMenu();
            return World.WHEELS[wheels].name;
        });
        cycleRow(menu, "Moteur", World.MOTORS[motor].name, delta -> {
            motor = cycle(motor, delta, World.MOTORS.length);
            save();
            updateGarageMenu();
            return World.MOTORS[motor].name;
        });
        cycleRow(menu, "Peinture", COLOR_NAMES[paint], delta -> {
            paint = cycle(paint, delta, World.COLORS.length + 1);
            save();
            updateGarageMenu();
            return COLOR_NAMES[paint];
        });
        vehicleStats = addText(menu, "", 13, World.TEAL);
        catalogAction = footer("‹  Pilote", this::showPilot, "", this::confirmCar);
        updateGarageMenu();
    }

    private void changeCar(int delta) {
        carPreview = cycle(carPreview, delta, World.CARS.length);
        if (owns(openCars, carPreview) && car != carPreview) {
            audio.play(GameAudio.Cue.CAR);
            car = carPreview;
            save();
        }
        updateGarageMenu();
    }

    private void updateGarageMenu() {
        World.Vehicle preview = vehicle(carPreview);
        World.Chassis chassis = World.CARS[carPreview];
        boolean owned = owns(openCars, carPreview);
        workshopSubtitle.setText(catalogIndex(carPreview, World.CARS.length) + chassis.name);
        vehicleStats.setText("Vitesse " + preview.topSpeed + "  ·  Accélération " + preview.acceleration
            + "\nAdhérence " + preview.grip + "  ·  Blindage " + preview.armor);
        catalogAction.setText(owned ? "Choisir un niveau  ›" : unlockLabel(chassis));
        walletLabel.setText(wallet());
        updatePreview(SceneView.CAR);
    }

    private void confirmCar() {
        if (owns(openCars, carPreview)) {
            audio.play(GameAudio.Cue.CAR);
            showMap();
            root.setTranslationY(dp(28));
            root.setScaleX(0.94f);
            root.setScaleY(0.94f);
            root.setAlpha(0.35f);
            root.animate().translationY(0).scaleX(1).scaleY(1).alpha(1).setDuration(360)
                .setInterpolator(new DecelerateInterpolator()).start();
            return;
        }
        int choice = carPreview;
        buy(World.CARS[choice], () -> {
            openCars |= 1 << choice;
            car = choice;
            save();
            audio.play(GameAudio.Cue.CAR);
            updateGarageMenu();
        });
    }

    private static boolean owns(int mask, int index) { return (mask & (1 << index)) != 0; }

    private static String catalogIndex(int index, int total) { return (index + 1) + " / " + total + "  ·  "; }

    private static String unlockLabel(World.Item item) { return "Débloquer  ·  " + item.price + " pièces"; }

    private void addCarousel(String name, Runnable previous, Runnable next) {
        addSideArrow("‹", name + " précédent", Gravity.LEFT, previous);
        addSideArrow("›", name + " suivant", Gravity.RIGHT, next);
    }

    private void addSideArrow(String symbol, String description, int side, Runnable action) {
        Button arrow = button(symbol, 0xee243450, TEXT, action);
        arrow.setTextSize(32);
        arrow.setContentDescription(description);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(dp(48), dp(54), Gravity.CENTER_VERTICAL | side);
        params.leftMargin = params.rightMargin = dp(8);
        previewPanel.addView(arrow, params);
    }

    private interface CycleAction { String change(int delta); }

    private TextView cycleRow(LinearLayout menu, String name, String value, CycleAction action) {
        LinearLayout options = optionRow(menu);
        options.addView(label(name, 13, MUTED, true), new LinearLayout.LayoutParams(0, -1, 1));
        TextView current = label(value, 13, TEXT, true);
        current.setGravity(Gravity.CENTER);
        Button previous = button("‹", 0xff2a3658, TEXT, () -> current.setText(action.change(-1)));
        previous.setContentDescription(name + " précédent");
        options.addView(previous, new LinearLayout.LayoutParams(dp(42), dp(44)));
        options.addView(current, new LinearLayout.LayoutParams(0, dp(44), 1.3f));
        Button next = button("›", 0xff2a3658, TEXT, () -> current.setText(action.change(1)));
        next.setContentDescription(name + " suivant");
        options.addView(next, new LinearLayout.LayoutParams(dp(42), dp(44)));
        return current;
    }

    private void buy(World.Item item, Runnable success) {
        if (World.purchase(balance, item.price) < 0) {
            new AlertDialog.Builder(this).setTitle(item.name)
                .setMessage("Il te manque " + (item.price - balance) + " pièces. Termine des parcours pour en gagner.")
                .setPositiveButton("OK", null).show();
        } else {
            new AlertDialog.Builder(this).setTitle("Débloquer " + item.name + " ?")
                .setMessage("Prix : " + item.price + " pièces.")
                .setNegativeButton("Annuler", null).setPositiveButton("Débloquer", (dialog, choice) -> {
                    int remaining = World.purchase(balance, item.price);
                    if (remaining >= 0) {
                        balance = remaining;
                        success.run();
                    }
                }).show();
        }
    }

    private void showMap() {
        makeScreen(MAP, "3 / 3     Niveaux", wallet());
        int best = profile.getInt("longBest" + track, 0);
        String subtitle = best > 0 ? "Meilleur temps : " + time(best / 1000.0) : "Garde l’équilibre sur les pentes.";
        LinearLayout menu = workshop("Choisis un niveau", subtitle, SceneView.MAP);
        Button selected = null;
        for (int i = 0; i < World.TRACKS.length; i++) {
            final int choice = i;
            LinearLayout options = optionRow(menu);
            String name = levelName(i);
            if (!owns(openTracks, i)) name += "  ·  Verrouillé";
            Button entry = option(options, name, i == track, () -> {
                if (owns(openTracks, choice)) {
                    track = choice;
                    save();
                    audio.play(GameAudio.Cue.TRACK);
                    showMap();
                } else {
                    new AlertDialog.Builder(this).setMessage("Termine " + World.TRACKS[choice - 1].name + " pour débloquer ce niveau.")
                        .setPositiveButton("OK", null).show();
                }
            });
            if (i == track) selected = entry;
        }
        if (selected != null && track > 2) {
            ScrollView scroll = workshopScroll;
            Button entry = selected;
            scroll.post(() -> {
                int bottom = ((View) entry.getParent()).getBottom();
                scroll.scrollTo(0, Math.max(0, bottom - scroll.getHeight() + dp(8)));
            });
        }
        footer("‹  Garage", this::showGarage, "Démarrer la course  ›", this::startRace);
    }

    private static String levelName(int level) { return (level + 1) + "  ·  " + World.TRACKS[level].name; }

    private void startRace() {
        race = new World.Race(World.TRACKS[track], vehicle(car));
        raceEnd = 0;
        nextLevelUnlocked = false;
        makeScreen(RACE, levelName(track), "");
        raceProgress = label("", 14, World.GOLD, true);
        header.addView(raceProgress);
        pauseButton = button("Pause", PANEL, TEXT, () -> setPaused(!paused));
        LinearLayout.LayoutParams pauseParams = new LinearLayout.LayoutParams(dp(86), dp(40));
        pauseParams.leftMargin = dp(9);
        header.addView(pauseButton, pauseParams);
        scene = new SceneView(this);
        updatePreview(SceneView.RACE);
        scene.setRace(race);
        root.addView(scene, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout instruments = column();
        instruments.setGravity(Gravity.CENTER);
        raceSpeed = label("", 13, World.TEAL, true);
        raceSpeed.setGravity(Gravity.CENTER);
        instruments.addView(raceSpeed);
        raceWarning = label("", 12, MUTED, true);
        raceWarning.setGravity(Gravity.CENTER);
        instruments.addView(raceWarning);

        LinearLayout controls = row();
        controls.setMotionEventSplittingEnabled(true);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(controls, new LinearLayout.LayoutParams(-1, dp(58)));
        controls.addView(controlPair(
            driveButton("Lever l’avant", 0xff9fbeff, Drive.FRONT),
            driveButton("Lever l’arrière", 0xffb4a3ff, Drive.REAR)), new LinearLayout.LayoutParams(0, -1, 1.65f));
        controls.addView(instruments, new LinearLayout.LayoutParams(0, -1, 1));
        controls.addView(controlPair(
            driveButton("Freiner", 0xfff3a5bb, Drive.BRAKE),
            driveButton("Accélérer", World.GOLD, Drive.THROTTLE)), new LinearLayout.LayoutParams(0, -1, 1.65f));
        setPaused(false);
        audio.play(GameAudio.Cue.START);
    }

    private LinearLayout controlPair(Button first, Button second) {
        LinearLayout pair = row();
        pair.setMotionEventSplittingEnabled(true);
        pair.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams left = new LinearLayout.LayoutParams(0, dp(53), 1);
        left.rightMargin = dp(5);
        pair.addView(first, left);
        pair.addView(second, new LinearLayout.LayoutParams(0, dp(53), 1));
        return pair;
    }

    private Button driveButton(String title, int tint, Drive drive) {
        int index = drive.ordinal();
        Button control = button(title, tint, BACKGROUND, () -> {
            if (!paused && !race.isOver()) {
                int duration = drive == Drive.FRONT || drive == Drive.REAR ? 250 : 1200;
                pulseUntil[index] = SystemClock.uptimeMillis() + duration;
            }
        });
        control.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    if (!paused && !race.isOver()) {
                        held[index] = true;
                        view.setPressed(true);
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                case MotionEvent.ACTION_UP:
                    held[index] = false;
                    view.setPressed(false);
                    return true;
                default:
                    return true;
            }
        });
        driveButtons[index] = control;
        return control;
    }

    private boolean pressed(Drive drive, long now) {
        int index = drive.ordinal();
        return held[index] || now < pulseUntil[index];
    }

    private void releaseControls() {
        for (int i = 0; i < driveButtons.length; i++) {
            held[i] = false;
            pulseUntil[i] = 0;
            if (driveButtons[i] != null) driveButtons[i].setPressed(false);
        }
    }

    private void setPaused(boolean value) {
        paused = value;
        releaseControls();
        lastFrame = 0;
        if (screen == RACE) {
            pauseButton.setText(value ? "Reprendre" : "Pause");
            scene.setPaused(value);
            updateRaceHud();
            scheduleFrame();
        }
    }

    private void cancelFrame() {
        if (tickScheduled && scene != null) scene.removeCallbacks(frame);
        tickScheduled = false;
    }

    private void scheduleFrame() {
        if (screen != RACE || !foreground || paused || tickScheduled) return;
        tickScheduled = true;
        scene.postOnAnimation(frame);
    }

    private final Runnable frame = new Runnable() {
        @Override public void run() {
            tickScheduled = false;
            if (screen != RACE || !foreground || paused) return;
            long now = SystemClock.uptimeMillis();
            if (raceEnd != 0) {
                float progress = Math.min(1, (float) (now - raceEnd) / OUTRO_MS);
                scene.setOutroProgress(progress);
                if (progress >= 1) {
                    showRaceResult();
                    return;
                }
            } else {
                boolean gas = pressed(Drive.THROTTLE, now);
                boolean front = pressed(Drive.FRONT, now);
                boolean rear = pressed(Drive.REAR, now);
                if (lastFrame != 0 && (race.seconds > 0 || gas || front || rear)) {
                    double dt = Math.min(0.05, (now - lastFrame) / 1000.0);
                    race.step(dt, gas, pressed(Drive.BRAKE, now), front, rear);
                }
                if (race.isOver()) recordRace(now);
                scene.invalidate();
                updateRaceHud();
            }
            lastFrame = now;
            scheduleFrame();
        }
    };

    private void updateRaceHud() {
        int completion = (int) (race.x / race.track.length * 100);
        showValue(raceProgress, race.coins + " pièces  ·  " + completion + " %");
        showValue(raceSpeed, "Vitesse " + (int) race.speed);
        String status;
        if (race.isOver()) status = race.finished ? "Arrivée" : "Retournement";
        else if (paused) status = "En pause";
        else if (Math.abs(race.pitch) > 54) status = "Relâche la levée !";
        else if (race.seconds == 0) status = "Maintiens Accélérer";
        else if (race.track.slope(race.x) < -0.15) status = "Descente · " + time(race.seconds);
        else status = time(race.seconds);
        showValue(raceWarning, status);
        raceWarning.setTextColor(Math.abs(race.pitch) > 54 ? World.PINK : MUTED);
    }

    private static void showValue(TextView view, String value) {
        if (!value.contentEquals(view.getText())) view.setText(value);
    }

    private void recordRace(long now) {
        raceEnd = now;
        releaseControls();
        pauseButton.setEnabled(false);
        for (Button button : driveButtons) button.setEnabled(false);
        balance += race.reward();
        SharedPreferences.Editor editor = profile.edit();
        if (race.finished) {
            nextLevelUnlocked = track + 1 < World.TRACKS.length && !owns(openTracks, track + 1);
            if (nextLevelUnlocked) openTracks |= 1 << (track + 1);
            int millis = (int) Math.round(race.seconds * 1000);
            String key = "longBest" + track;
            int best = profile.getInt(key, Integer.MAX_VALUE);
            editor.putInt(key, Math.min(millis, best));
        }
        save(editor).apply();
        audio.play(race.finished ? GameAudio.Cue.WIN : GameAudio.Cue.ROLLOVER);
    }

    private void showRaceResult() {
        if (race.rolledOver) {
            makeScreen(FINISH, levelName(track), wallet());
            LinearLayout menu = workshop("Véhicule retourné", "La course est terminée.", SceneView.WRECK);
            addText(menu, "+" + race.coins + " pièces conservées", 19, World.GOLD);
            addText(menu, "Relâche les boutons de levée pour remettre les roues au sol.", 14, TEXT);
            footer("‹  Niveaux", this::showMap, "Réessayer  ›", this::startRace);
            return;
        }
        makeScreen(FINISH, "Arrivée", wallet());
        LinearLayout menu = workshop("Niveau terminé !", levelName(track) + "  ·  " + time(race.seconds), SceneView.CAR);
        addText(menu, "+" + race.coins + " pièces ramassées", 19, World.GOLD);
        addText(menu, "+" + race.bonus() + " pièces de bonus", 16, World.TEAL);
        if (nextLevelUnlocked) addText(menu, "Débloqué : " + World.TRACKS[track + 1].name, 15, World.TEAL);
        if (track + 1 < World.TRACKS.length) {
            footer("‹  Garage", this::showGarage, "Niveau suivant  ›", () -> {
                track++;
                save();
                showMap();
            });
        } else {
            footer("‹  Niveaux", this::showMap, "Retour au garage  ›", this::showGarage);
        }
    }

    private void updatePreview(int mode) {
        int selectedPilot = screen == PILOT ? pilotPreview : pilot;
        int selectedCar = screen == GARAGE ? carPreview : car;
        World.Outfit outfit = new World.Outfit(selectedPilot, gear(selectedPilot, GearSlot.COLOR),
            gear(selectedPilot, GearSlot.HELMET), gear(selectedPilot, GearSlot.TOP), gear(selectedPilot, GearSlot.BOTTOM));
        World.Vehicle vehicle = vehicle(selectedCar);
        scene.preview(mode, outfit, vehicle, track);
        if (mode == SceneView.PILOT) scene.setContentDescription(outfit.pilot.name);
        if (mode == SceneView.CAR || mode == SceneView.WRECK) scene.setContentDescription(World.CARS[selectedCar].name);
        if (mode == SceneView.MAP) scene.setContentDescription(World.TRACKS[track].name);
    }

    private World.Vehicle vehicle(int chassis) { return new World.Vehicle(chassis, wheels, motor, paint); }

    private static int cycle(int index, int delta, int size) { return (index + delta + size) % size; }
    private String wallet() { return balance + " pièces"; }

    private static String time(double seconds) {
        return String.format(Locale.FRANCE, "%.1f s", seconds);
    }

    private Button footer(String back, Runnable secondary, String next, Runnable primary) {
        LinearLayout bar = row();
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(52));
        params.topMargin = dp(6);
        root.addView(bar, params);
        if (back != null) bar.addView(button(back, PANEL, TEXT, secondary), new LinearLayout.LayoutParams(dp(122), -1));
        bar.addView(new View(this), new LinearLayout.LayoutParams(0, 0, 1));
        Button nextButton = button(next, World.GOLD, BACKGROUND, primary);
        bar.addView(nextButton, new LinearLayout.LayoutParams(-2, -1));
        return nextButton;
    }

    private Button option(LinearLayout row, String name, boolean active, Runnable action) {
        Button button = button(name, active ? World.TEAL : 0xff2a3658, active ? BACKGROUND : TEXT, action);
        button.setSelected(active);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(44), 1);
        params.rightMargin = dp(4);
        row.addView(button, params);
        return button;
    }

    private LinearLayout optionRow(LinearLayout parent) {
        LinearLayout options = row();
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(4);
        parent.addView(options, params);
        return options;
    }

    private TextView addText(LinearLayout parent, String value, int size, int color) {
        TextView text = label(value, size, color, false);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(5);
        parent.addView(text, params);
        return text;
    }

    private LinearLayout row() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        return layout;
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextColor(color);
        view.setTextSize(size);
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        return view;
    }

    private Button button(String value, int color, int foregroundColor, Runnable action) {
        Button view = new Button(this);
        view.setText(value);
        view.setTextColor(foregroundColor);
        view.setTextSize(13);
        view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setAllCaps(false);
        view.setMinimumWidth(0);
        view.setMinWidth(0);
        view.setMinimumHeight(0);
        view.setMinHeight(0);
        view.setPadding(dp(8), 0, dp(8), 0);
        view.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),
            background(color, 12), null));
        view.setOnClickListener(v -> action.run());
        return view;
    }

    private GradientDrawable background(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
