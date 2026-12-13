package fr.elotoha.briques;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.DisplayCutout;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;


public final class GameActivity extends Activity {
    static final int BACKGROUND = 0xff101528;
    static final int PANEL = 0xff1a2340;
    static final int TEXT = 0xfff6f7ff;
    static final int MUTED = 0xffbdc7e1;
    private static final int PILOT = 0, GARAGE = 1, MAP = 2, RACE = 3, FINISH = 4, LOADING = 5;
    private static final long OUTRO_MS = 1750, COUNTDOWN_MS = 2400;
    private static final double STEP = World.Replay.STEP;
    enum Drive { FRONT, REAR, BRAKE, THROTTLE }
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
    private int pilot, car, wheels, motor, paint, track, setup;
    private int pilotPreview, carPreview;
    private int balance, openPilots, openCars, openTracks;
    private final boolean[] held = new boolean[Drive.values().length];
    private final long[] pulseUntil = new long[Drive.values().length];
    private final Button[] driveButtons = new Button[Drive.values().length];
    private boolean paused, foreground, tickScheduled, nextLevelUnlocked, introVisible;
    private long lastFrame, raceEnd, readyAt, countdownPausedAt, nextEngineUpdate;
    private double raceStepRemainder;
    private World.Medal raceMedal;
    private int medalPrize;
    private GameAudio audio;
    private World.Race race;
    private World.Replay replay;
    private int previousBest;

    private String replayKey() { return "ghostV6_" + track; }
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
        openTracks = profile.getInt("tracks", 1) | (1 << World.CALDERA);
        pilot = profile.getInt("pilot", 0);
        migrateOutfit();
        car = profile.getInt("car", 0);
        wheels = profile.getInt("wheels", 0);
        setup = profile.getInt("setup", 0);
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
            .putInt("setup", setup).putInt("motor", motor).putInt("paint", paint).putInt("track", track);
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
        boolean edgeToEdge = screen == RACE || screen == LOADING;
        int flags = View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
        if (edgeToEdge) {
            flags |= View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        }
        getWindow().getDecorView().setSystemUiVisibility(flags);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams window = getWindow().getAttributes();
            int cutout = edgeToEdge ? WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                : WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT;
            if (window.layoutInDisplayCutoutMode != cutout) {
                window.layoutInDisplayCutoutMode = cutout;
                getWindow().setAttributes(window);
            }
        }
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
        if (screen == LOADING && introVisible) audio.playIntro();
        scheduleFrame();
    }

    @Override protected void onPause() {
        foreground = false;
        if (screen == LOADING) audio.pauseIntro();
        if (screen == RACE && !race.isOver()) setPaused(true);
        super.onPause();
    }

    @Override protected void onDestroy() {
        cancelFrame();
        audio.release();
        super.onDestroy();
    }

    private void showLoading() {
        screen = LOADING;
        hideBars();
        root = column();
        root.setBackgroundColor(BACKGROUND);
        FrameLayout content = new FrameLayout(this);
        scene = new SceneView(this);
        scene.loadInSpace(() -> {
            if (screen != LOADING) return;
            introVisible = true;
            if (foreground) audio.playIntro();
        });
        content.addView(scene, new FrameLayout.LayoutParams(-1, -1));
        Button ready = button("Prêt", World.GOLD, BACKGROUND, this::finishIntro);
        ready.setTextSize(20);
        FrameLayout.LayoutParams readyPosition = new FrameLayout.LayoutParams(dp(160), dp(54),
            Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
        readyPosition.bottomMargin = dp(26);
        content.addView(ready, readyPosition);
        content.setOnApplyWindowInsetsListener((view, insets) -> {
            int bottom = insets.getSystemWindowInsetBottom();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && insets.getDisplayCutout() != null) {
                bottom = Math.max(bottom, insets.getDisplayCutout().getSafeInsetBottom());
            }
            int margin = dp(26) + bottom;
            if (readyPosition.bottomMargin != margin) {
                readyPosition.bottomMargin = margin;
                ready.setLayoutParams(readyPosition);
            }
            return insets;
        });
        root.addView(content, new LinearLayout.LayoutParams(-1, -1));
        setContentView(root);
        content.requestApplyInsets();
    }

    private void finishIntro() {
        if (screen != LOADING) return;
        audio.pauseIntro();
        audio.play(GameAudio.Cue.IGNITION);
        showPilot();
        root.setAlpha(0.35f);
        root.animate().alpha(1).setDuration(280).start();
    }

    @Override public void onBackPressed() {
        if (screen == LOADING) {
            finish();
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
                    balance += race.collected();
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
        audio.endRace();
        screen = current;
        hideBars();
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
        addCarousel("Pilote", () -> selectPilot(cycle(pilotPreview, -1, World.PILOTS.length)),
            () -> selectPilot(cycle(pilotPreview, 1, World.PILOTS.length)));
        addPreviewAction("Catalogue", () -> showCatalogue(true));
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

    private void selectPilot(int choice) {
        pilotPreview = choice;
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
        addCarousel("Châssis", () -> selectCar(cycle(carPreview, -1, World.CARS.length)),
            () -> selectCar(cycle(carPreview, 1, World.CARS.length)));
        addPreviewAction("Catalogue", () -> showCatalogue(false));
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
        cycleRow(menu, "Réglage", World.Setup.values()[setup].label, delta -> {
            setup = cycle(setup, delta, World.Setup.values().length);
            save();
            updateGarageMenu();
            return World.Setup.values()[setup].label;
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

    private void selectCar(int choice) {
        carPreview = choice;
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
            + "\nFrein " + preview.setup.brake + "  ·  Saut " + Math.round(100 * preview.setup.impulse) + " %"
            + "\nStabilité " + Math.round(100 * preview.setup.damping) + " %  ·  Adhérence " + preview.grip
            + "  ·  Blindage " + preview.armor);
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

    private void addPreviewAction(String name, Runnable action) {
        Button shortcut = button(name, 0xee243450, TEXT, action);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(-2, dp(36), Gravity.TOP | Gravity.RIGHT);
        params.topMargin = params.rightMargin = dp(8);
        previewPanel.addView(shortcut, params);
    }

    private void showCatalogue(boolean pilots) {
        World.Item[] items = pilots ? World.PILOTS : World.CARS;
        int selected = pilots ? pilotPreview : carPreview;
        int owned = pilots ? openPilots : openCars;
        ScrollView scroll = new ScrollView(this);
        LinearLayout entries = column();
        entries.setPadding(dp(16), 0, dp(16), dp(12));
        scroll.addView(entries, new ScrollView.LayoutParams(-1, -2));
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(pilots ? "Catalogue des pilotes" : "Catalogue des châssis")
            .setView(scroll).setNegativeButton("Fermer", null).create();
        for (int first = 0; first < items.length; first += 3) {
            LinearLayout options = optionRow(entries);
            options.setBaselineAligned(false);
            for (int i = first; i < Math.min(first + 3, items.length); i++) {
                int choice = i;
                World.Item item = items[i];
                String text = owns(owned, i) ? item.name : item.name + "  ·  " + item.price + " pièces";
                option(options, text, i == selected, () -> {
                    dialog.dismiss();
                    if (pilots) selectPilot(choice);
                    else selectCar(choice);
                });
            }
        }
        dialog.show();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawable(background(PANEL, 18));
    }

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
        World.Track selectedTrack = World.TRACKS[track];
        int best = profile.getInt("longBest" + track, 0);
        String subtitle = "Or ≤ " + time(selectedTrack.goldTime() / 1000.0)
            + "   ·   Argent ≤ " + time(selectedTrack.silverTime() / 1000.0);
        LinearLayout menu = workshop("Choisis un niveau", subtitle, SceneView.MAP);
        if (best > 0) addText(menu, "Record  " + time(best / 1000.0), 13, World.TEAL);
        if (profile.contains(replayKey())) {
            boolean visible = profile.getBoolean("showGhost", true);
            option(optionRow(menu), visible ? "Fantôme activé" : "Fantôme désactivé", visible, () -> {
                profile.edit().putBoolean("showGhost", !visible).apply();
                showMap();
            });
        }
        scene.setMedal(bestMedal(track));
        addPreviewAction("Guide", this::showRacingGuide);
        Button selected = null;
        for (int row = 0; row < World.TRACKS.length; row++) {
            // Keep the bonus circuit visible above the fold.
            int i = row == 0 ? 0 : row == 1 ? World.CALDERA : row - 1;
            final int choice = i;
            LinearLayout options = optionRow(menu);
            String name = levelName(i);
            World.Medal earned = bestMedal(i);
            if (!owns(openTracks, i)) name += "  ·  Verrouillé";
            else if (earned != World.Medal.NONE) name += "  ·  " + earned.label;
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
        if (selected != null && track >= 2 && track != World.CALDERA) {
            ScrollView scroll = workshopScroll;
            Button entry = selected;
            scroll.post(() -> {
                int bottom = ((View) entry.getParent()).getBottom();
                scroll.scrollTo(0, Math.max(0, bottom - scroll.getHeight() + dp(8)));
            });
        }
        footer("‹  Garage", this::showGarage, "Démarrer la course  ›", this::startRace);
    }

    private World.Medal bestMedal(int level) {
        return World.Medal.values()[profile.getInt("medal" + level, 0)];
    }

    private void showRacingGuide() {
        new AlertDialog.Builder(this).setTitle("Piloter et franchir les obstacles")
            .setMessage("Maintiens le frein une demi-seconde à l’arrêt pour reculer. Les deux pédales ensemble immobilisent la voiture.\n\n"
                + "Freine avant le marteau et la porte. La porte démarre son cycle à 450 m. Repars dès que le passage s’ouvre.\n\n"
                + "Les braises annoncent les jets de lave. Attends que la flamme retombe pour traverser.\n\n"
                + "Les pointillés estiment ton saut à plein gaz. Vise le turquoise pour traverser. Traverse les anneaux dorés en vol pour gagner 12 pièces chacun.\n\n"
                + "Les gouffres exigent un saut. Vise au moins 220 au compteur. Sur la bascule, décolle quand le pont monte.\n\n"
                + "Prends de l’élan sur les tremplins bleus. Incline le véhicule juste avant le décollage. En vol, le bouton opposé aide à revenir à plat.\n\n"
                + "Une figure suivie d’un atterrissage droit rapporte des pièces et un turbo. Garde GAZ enfoncé pour en profiter.\n\n"
                + "Au sol, lève les roues avant ou arrière en roulant. De petites pressions permettent de garder l’équilibre. Plus elles montent et plus tu tiens longtemps, plus le bonus est grand. Repose les roues pour le valider.\n\n"
                + "Les médailles récompensent le chrono à l’arrivée. Chaque nouvelle médaille ajoute des pièces.")
            .setPositiveButton("Jouer", null).show();
    }

    private static String levelName(int level) { return (level == World.CALDERA ? "Bonus" : Integer.toString(level + 1)) + "  ·  " + World.TRACKS[level].name; }

    private void startRace() {
        race = new World.Race(World.TRACKS[track], vehicle(car));
        replay = new World.Replay(race, profile.getString(replayKey(), ""));
        raceEnd = 0;
        readyAt = SystemClock.uptimeMillis() + COUNTDOWN_MS;
        nextEngineUpdate = 0;
        countdownPausedAt = 0;
        raceStepRemainder = 0;
        raceMedal = World.Medal.NONE;
        medalPrize = 0;
        nextLevelUnlocked = false;
        cancelFrame();
        audio.loadMusic(this, track);
        screen = RACE;
        hideBars();
        root = column();
        root.setBackgroundColor(BACKGROUND);
        FrameLayout course = new FrameLayout(this);
        course.setMotionEventSplittingEnabled(true);
        root.addView(course, new LinearLayout.LayoutParams(-1, -1));

        scene = new SceneView(this);
        updatePreview(SceneView.RACE);
        scene.setRace(race, profile.getBoolean("showGhost", true) ? replay.ghost : null);
        scene.setRaceHudTop(dp(55));
        course.addView(scene, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout raceHeader = row();
        raceHeader.setGravity(Gravity.CENTER_VERTICAL);
        TextView level = racePill(levelName(track), TEXT);
        level.setSingleLine(true);
        level.setEllipsize(TextUtils.TruncateAt.END);
        level.setMaxWidth(dp(Math.max(100, getResources().getConfiguration().screenWidthDp / 2)));
        raceHeader.addView(level, new LinearLayout.LayoutParams(-2, dp(36)));
        raceHeader.addView(new View(this), new LinearLayout.LayoutParams(0, 0, 1));
        raceProgress = racePill("", World.GOLD);
        raceHeader.addView(raceProgress, new LinearLayout.LayoutParams(-2, dp(36)));
        pauseButton = button("Ⅱ", 0xee283555, TEXT, () -> setPaused(!paused));
        makeCircular(pauseButton, 0xee283555);
        pauseButton.setTextSize(18);
        LinearLayout.LayoutParams pausePosition = new LinearLayout.LayoutParams(dp(42), dp(42));
        pausePosition.leftMargin = dp(8);
        raceHeader.addView(pauseButton, pausePosition);
        course.addView(raceHeader, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));

        LinearLayout instruments = column();
        instruments.setGravity(Gravity.CENTER);
        instruments.setPadding(dp(6), dp(5), dp(6), dp(5));
        instruments.setBackground(background(0xd51b2844, 14));
        raceSpeed = label("", 13, World.TEAL, true);
        raceSpeed.setGravity(Gravity.CENTER);
        instruments.addView(raceSpeed);
        raceWarning = label("", 12, MUTED, true);
        raceWarning.setGravity(Gravity.CENTER);
        instruments.addView(raceWarning);

        LinearLayout controls = row();
        controls.setMotionEventSplittingEnabled(true);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        int width = getResources().getConfiguration().screenWidthDp;
        int diameter = dp(Math.max(53, Math.min(74, width / 8)));
        controls.addView(controlPair(
            driveButton("AVANT", "Lever les roues avant", 0xf49fbeff, Drive.FRONT),
            driveButton("ARRIÈRE", "Lever les roues arrière", 0xf4b4a3ff, Drive.REAR), diameter));
        LinearLayout.LayoutParams instrumentsPosition = new LinearLayout.LayoutParams(0, -2, 1);
        instrumentsPosition.leftMargin = instrumentsPosition.rightMargin = dp(9);
        controls.addView(instruments, instrumentsPosition);
        controls.addView(controlPair(
            driveButton("FREIN / R", "Freiner", 0xffff637c, Drive.BRAKE),
            driveButton("GAZ", "Accélérer", 0xff49efb9, Drive.THROTTLE), diameter));
        course.addView(controls, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));

        SceneView raceScene = scene;
        course.setOnApplyWindowInsetsListener((view, insets) -> {
            int left = insets.getSystemWindowInsetLeft(), right = insets.getSystemWindowInsetRight();
            int top = insets.getSystemWindowInsetTop(), bottom = insets.getSystemWindowInsetBottom();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                DisplayCutout cutout = insets.getDisplayCutout();
                if (cutout != null) {
                    left = Math.max(left, cutout.getSafeInsetLeft());
                    right = Math.max(right, cutout.getSafeInsetRight());
                    top = Math.max(top, cutout.getSafeInsetTop());
                    bottom = Math.max(bottom, cutout.getSafeInsetBottom());
                }
            }
            raceHeader.setPadding(left + dp(14), top + dp(8), right + dp(14), 0);
            controls.setPadding(left + dp(12), 0, right + dp(12), bottom + dp(12));
            raceScene.setRaceHudTop(top + dp(55));
            return insets;
        });
        setContentView(root);
        course.requestApplyInsets();
        scene.setCountdown(3);
        setPaused(false);
    }

    private TextView racePill(String value, int color) {
        TextView pill = label(value, 13, color, true);
        pill.setPadding(dp(12), 0, dp(12), 0);
        pill.setBackground(background(0xe11b2844, 14));
        return pill;
    }

    private LinearLayout controlPair(Button first, Button second, int diameter) {
        LinearLayout pair = row();
        pair.setMotionEventSplittingEnabled(true);
        LinearLayout.LayoutParams left = new LinearLayout.LayoutParams(diameter, diameter);
        left.rightMargin = dp(7);
        pair.addView(first, left);
        pair.addView(second, new LinearLayout.LayoutParams(diameter, diameter));
        return pair;
    }

    private void makeCircular(Button button, int tint) {
        GradientDrawable disk = background(tint, 0);
        disk.setShape(GradientDrawable.OVAL);
        disk.setStroke(dp(2), 0xaaffffff);
        button.setPadding(0, 0, 0, 0);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55ffffff), disk, null));
    }

    private Button driveButton(String title, String description, int tint, Drive drive) {
        int index = drive.ordinal();
        Button control = new DriveButton(this, drive, title, tint);
        control.setOnClickListener(v -> {
            if (!paused && !race.isOver()) {
                int duration = drive == Drive.FRONT || drive == Drive.REAR ? 250 : 1200;
                pulseUntil[index] = SystemClock.uptimeMillis() + duration;
            }
        });
        control.setTextSize(12);
        control.setContentDescription(description);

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
        if (value && !paused && readyAt != 0) countdownPausedAt = SystemClock.uptimeMillis();
        if (!value && countdownPausedAt != 0) {
            readyAt += SystemClock.uptimeMillis() - countdownPausedAt;
            countdownPausedAt = 0;
        }
        paused = value;
        audio.pauseRace(paused);
        releaseControls();
        lastFrame = 0;
        raceStepRemainder = 0;
        if (screen == RACE) {
            pauseButton.setText(value ? "▶" : "Ⅱ");
            pauseButton.setContentDescription(value ? "Reprendre" : "Pause");
            scene.setDriving(false, false);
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
            } else if (readyAt != 0) {
                int remaining = Math.max(0, (int) Math.ceil((readyAt - now) / 800.0));
                scene.setCountdown(remaining);
                if (remaining == 0) {
                    readyAt = 0;
                    audio.play(GameAudio.Cue.START);
                }
                updateRaceHud();
            } else {
                runRaceFrame(now);
            }
            lastFrame = now;
            scheduleFrame();
        }
    };

    private void runRaceFrame(long now) {
        boolean gas = pressed(Drive.THROTTLE, now);
        boolean front = pressed(Drive.FRONT, now);
        boolean rear = pressed(Drive.REAR, now);
        boolean brake = pressed(Drive.BRAKE, now);
        int jumps = race.jumps;
        int tricks = race.tricks;
        int landings = race.cleanLandings;
        int wheelFigures = race.wheelFigures;
        int rings = race.ringCount;
        scene.setDriving((gas && !brake) || race.speed < 0, brake && race.speed >= 0);
        if (lastFrame != 0 && (race.seconds > 0 || gas || front || rear)) {
            raceStepRemainder += Math.min(0.13, (now - lastFrame) / 1000.0);
            while (raceStepRemainder >= STEP && !race.isOver()) {
                replay.step(gas, brake, front, rear);
                raceStepRemainder -= STEP;
            }
        }
        if (race.isOver()) {
            recordRace(now);
        } else {
            if (race.tricks > tricks) {
                audio.play(GameAudio.Cue.TRICK);
                scene.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            } else if (race.jumps > jumps) audio.play(GameAudio.Cue.JUMP);
            else if (race.cleanLandings > landings) audio.play(GameAudio.Cue.LANDING);
            if (race.wheelFigures > wheelFigures || race.ringCount > rings) scene.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            if (now >= nextEngineUpdate) {
                audio.updateEngine(race.speed, (gas && !brake) || race.speed < 0, race.airborne);
                nextEngineUpdate = now + 32;
            }
        }
        scene.invalidate();
        updateRaceHud();
    }

    private void updateRaceHud() {
        int completion = (int) (race.x / race.track.length * 100);
        showValue(raceProgress, race.collected() + " pièces  ·  " + completion + " %");
        showValue(raceSpeed, (race.speed < 0 ? "R  ·  " : "Vitesse  ") + (int) Math.abs(race.speed));
        String status;
        if (race.isOver()) status = race.finished ? "Arrivée" : race.failure != null ? race.failure.failure : "Retournement";
        else if (paused) status = "En pause";
        else if (readyAt != 0) status = "Prêt au départ";
        else if (Math.abs(race.pitch) > 51) status = "Relâche la levée !";
        else if (race.wheelDirection != 0) status = "Levée  +" + race.wheelBonus();
        else if (race.boost > 0) status = "Turbo  ·  " + time(race.seconds);
        else if (race.airborne) status = "En l’air  ·  " + time(race.seconds);
        else if (race.seconds == 0) status = "Maintiens GAZ";
        else if (race.speed < 0) status = "Marche arrière";
        else if (race.speed == 0) status = "Frein long = recul";
        else if (race.track.slope(race.x) < -0.15) status = "Descente  ·  " + time(race.seconds);
        else status = time(race.seconds);
        showValue(raceWarning, status);
        raceWarning.setTextColor(Math.abs(race.pitch) > 51 ? World.PINK : race.boost > 0 ? World.GOLD : MUTED);
    }

    private static void showValue(TextView view, String value) {
        if (!value.contentEquals(view.getText())) view.setText(value);
    }

    private void recordRace(long now) {
        raceEnd = now;
        audio.endRace();
        releaseControls();
        pauseButton.setEnabled(false);
        for (Button button : driveButtons) button.setEnabled(false);
        balance += race.reward();
        SharedPreferences.Editor editor = profile.edit();
        if (race.finished) {
            nextLevelUnlocked = track + 1 < World.TRACKS.length && !owns(openTracks, track + 1);
            if (nextLevelUnlocked) openTracks |= 1 << (track + 1);
            int millis = (int) Math.round(race.seconds * 1000);
            raceMedal = race.track.medal(millis);
            World.Medal previous = bestMedal(track);
            medalPrize = raceMedal.upgradePrize(previous);
            if (raceMedal.ordinal() > previous.ordinal()) {
                editor.putInt("medal" + track, raceMedal.ordinal());
                balance += medalPrize;
            }
            String key = "longBest" + track;
            previousBest = profile.getInt(key, Integer.MAX_VALUE);
            editor.putInt(key, Math.min(millis, previousBest));
            String faster = replay.improvement();
            if (faster != null) editor.putString(replayKey(), faster);
        }
        save(editor).apply();
        audio.play(race.finished ? GameAudio.Cue.WIN : race.failure == World.Hazard.DOOR ? GameAudio.Cue.SHATTER : GameAudio.Cue.ROLLOVER);
    }

    private void showRaceResult() {
        if (!race.finished) {
            makeScreen(FINISH, levelName(track), wallet());
            LinearLayout menu = workshop(race.failure == null ? "Véhicule retourné" : race.failure.failure, "La course est terminée.", SceneView.WRECK);
            addText(menu, "+" + race.collected() + " pièces conservées", 19, World.GOLD);
            if (race.wheelCoins > 0) addText(menu, "Dont " + race.wheelCoins + " de levées", 15, World.TEAL);
            addText(menu, race.failure != null ? race.failure.tip : "Relâche les boutons de levée pour remettre les roues au sol.", 14, TEXT);
            footer("‹  Niveaux", this::showMap, "Réessayer  ›", this::startRace);
            return;
        }
        makeScreen(FINISH, "Arrivée", wallet());
        LinearLayout menu = workshop("Niveau terminé !", levelName(track) + "  ·  " + time(race.seconds), SceneView.CAR);
        scene.setMedal(raceMedal);
        if (previousBest != Integer.MAX_VALUE) {
            long delta = Math.round(race.seconds * 1000) - previousBest;
            String gap = String.format(java.util.Locale.FRANCE, "%.3f s", Math.abs(delta) / 1000.0);
            addText(menu, delta < 0 ? "Nouveau record !  −" + gap : delta == 0 ? "Record égalé !"
                : "À " + gap + " du record", 15, delta <= 0 ? World.TEAL : TEXT);
        } else if (profile.contains(replayKey())) {
            addText(menu, "Fantôme enregistré ! Rejoue pour le défier.", 14, World.TEAL);
        }
        addText(menu, "Médaille " + raceMedal.label + "   ·   +" + (race.reward() + medalPrize) + " pièces", 19, raceMedal.color);
        addText(menu, race.coins + " ramassées   ·   " + race.wheelCoins + " de levées   ·   "
            + race.stuntCoins + " de sauts   ·   " + race.bonus() + " d’arrivée", 13, MUTED);
        if (race.ringCount > 0) addText(menu, "Anneaux  ×" + race.ringCount + "   ·   +"
            + race.ringCount * World.Race.RING_PRIZE + " pièces", 14, World.GOLD);
        if (medalPrize > 0) addText(menu, "Nouvelle médaille  +" + medalPrize + " pièces", 14, World.TEAL);
        addText(menu, race.wheelFigures + " levée(s) validée(s)   ·   " + race.tricks + " figure(s) en l’air", 13, TEXT);
        if (nextLevelUnlocked) addText(menu, "Débloqué : " + World.TRACKS[track + 1].name, 15, World.TEAL);
        option(optionRow(menu), "Rejouer ce niveau", false, this::startRace);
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

    private World.Vehicle vehicle(int chassis) { return new World.Vehicle(chassis, wheels, motor, paint, World.Setup.values()[setup]); }

    private static int cycle(int index, int delta, int size) { return (index + delta + size) % size; }
    private String wallet() { return balance + " pièces"; }

    private static String time(double seconds) {
        long tenths = Math.round(seconds * 10);
        return (tenths / 10) + "," + (tenths % 10) + " s";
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
