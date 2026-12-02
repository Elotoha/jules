package fr.elotoha.briques;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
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
    private static final int PILOT = 0, GARAGE = 1, MAP = 2, RACE = 3, FINISH = 4;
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
    private boolean throttle, brake, paused, foreground, tickScheduled;
    private long throttleUntil, brakeUntil, lastFrame;
    private World.Race race;
    private LinearLayout root, header;
    private TextView walletLabel, workshopSubtitle, vehicleStats;
    private TextView raceProgress, raceIntegrity, raceWarning;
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
        showPilot();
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
        else if (screen == RACE) setPaused(true);
    }

    @Override protected void onResume() {
        super.onResume();
        foreground = true;
        lastFrame = 0;
        scheduleFrame();
    }

    @Override protected void onPause() {
        foreground = false;
        if (screen == RACE) setPaused(true);
        super.onPause();
    }

    @Override public void onBackPressed() {
        if (screen == RACE) {
            setPaused(true);
            new AlertDialog.Builder(this).setTitle("Quitter la course ?")
                .setMessage("Les pièces de ce parcours sont créditées à l’arrivée.")
                .setNegativeButton("Rester", null)
                .setPositiveButton("Quitter", (dialog, answer) -> showMap()).show();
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
        if (owns(openPilots, pilotPreview)) {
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
            showGarage();
            return;
        }
        int choice = pilotPreview;
        buy(World.PILOTS[choice], () -> {
            openPilots |= 1 << choice;
            pilot = choice;
            save();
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
        if (owns(openCars, carPreview)) {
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
            + "\nAdhérence " + preview.safeSpeed + "  ·  Blindage " + preview.armor);
        catalogAction.setText(owned ? "Choisir un niveau  ›" : unlockLabel(chassis));
        walletLabel.setText(wallet());
        updatePreview(SceneView.CAR);
    }

    private void confirmCar() {
        if (owns(openCars, carPreview)) {
            showMap();
            return;
        }
        int choice = carPreview;
        buy(World.CARS[choice], () -> {
            openCars |= 1 << choice;
            car = choice;
            save();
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
        int best = profile.getInt("best" + track, 0);
        String subtitle = best > 0 ? "Meilleur temps : " + time(best / 1000.0) : "Freine avant les bandes jaunes.";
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
        raceIntegrity = label("", 13, World.TEAL, true);
        raceIntegrity.setGravity(Gravity.CENTER);
        instruments.addView(raceIntegrity);
        raceWarning = label("", 13, MUTED, true);
        raceWarning.setGravity(Gravity.CENTER);
        instruments.addView(raceWarning);
        LinearLayout controls = row();
        controls.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(controls, new LinearLayout.LayoutParams(-1, dp(56)));
        controls.addView(driveButton("Freiner", PINK_CONTROL, false), new LinearLayout.LayoutParams(dp(133), dp(52)));
        controls.addView(instruments, new LinearLayout.LayoutParams(0, -1, 1));
        controls.addView(driveButton("Accélérer", World.GOLD, true), new LinearLayout.LayoutParams(dp(133), dp(52)));
        setPaused(false);
        updateRaceHud();
    }

    private static final int PINK_CONTROL = 0xfff3a5bb;

    private Button driveButton(String title, int tint, boolean gas) {
        Button control = button(title, tint, BACKGROUND, () -> {
            if (paused) return;
            long until = SystemClock.uptimeMillis() + 1200;
            if (gas) throttleUntil = until;
            else brakeUntil = until;
        });
        control.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    if (!paused) {
                        if (gas) throttle = true;
                        else brake = true;
                        view.setPressed(true);
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                case MotionEvent.ACTION_UP:
                    if (gas) throttle = false;
                    else brake = false;
                    view.setPressed(false);
                    return true;
                default:
                    return true;
            }
        });
        return control;
    }

    private void setPaused(boolean value) {
        paused = value;
        throttle = brake = false;
        throttleUntil = brakeUntil = 0;
        lastFrame = 0;
        if (screen == RACE && pauseButton != null) {
            pauseButton.setText(value ? "Reprendre" : "Pause");
            scene.setPaused(value);
            updateRaceHud();
            scheduleFrame();
        }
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
            if (lastFrame != 0) {
                double dt = Math.min(0.05, (now - lastFrame) / 1000.0);
                if (race.seconds > 0 || throttle || now < throttleUntil) {
                    race.step(dt, throttle || now < throttleUntil, brake || now < brakeUntil);
                }
            }
            lastFrame = now;
            if (race.wrecked()) {
                showWreck();
            } else if (race.finished) {
                finishRace();
            } else {
                scene.invalidate();
                updateRaceHud();
                scheduleFrame();
            }
        }
    };

    private void updateRaceHud() {
        showValue(raceProgress, race.coins + " pièces");
        showValue(raceIntegrity, "État " + race.integrity + " %   ·   Vitesse " + (int) race.speed);
        raceIntegrity.setTextColor(race.integrity > 62 ? World.TEAL : race.integrity > 32 ? World.GOLD : World.PINK);
        String warning = paused ? "Course en pause" : race.shake > 0 ? "Choc !"
            : race.caution() ? "Zone jaune · max. " + race.vehicle.safeSpeed
            : race.seconds == 0 ? "Maintiens Accélérer" : time(race.seconds);
        if (!paused && race.caution() && race.speed > race.vehicle.safeSpeed && race.shake == 0) {
            warning = "Freine ! " + warning;
        }
        showValue(raceWarning, warning);
        raceWarning.setTextColor(race.shake > 0 ? World.PINK : race.caution() ? World.GOLD : MUTED);
    }

    private static void showValue(TextView view, String value) {
        if (!value.contentEquals(view.getText())) view.setText(value);
    }

    private void showWreck() {
        makeScreen(FINISH, levelName(track), wallet());
        LinearLayout menu = workshop("Véhicule cassé", "La course est perdue.", SceneView.WRECK);
        addText(menu, "État   0 %", 20, World.PINK);
        addText(menu, race.impacts + " chocs  ·  " + race.coins + " pièces perdues", 15, MUTED);
        addText(menu, "Freine avant les bandes jaunes pour passer sous la vitesse indiquée.", 14, TEXT);
        footer("‹  Niveaux", this::showMap, "Réessayer  ›", this::startRace);
    }

    private void finishRace() {
        balance += race.coins + race.bonus();
        boolean hasNext = track + 1 < World.TRACKS.length;
        boolean unlocked = hasNext && !owns(openTracks, track + 1);
        if (unlocked) openTracks |= 1 << (track + 1);
        int millis = (int) Math.round(race.seconds * 1000);
        int best = profile.getInt("best" + track, Integer.MAX_VALUE);
        save(profile.edit().putInt("best" + track, Math.min(millis, best))).apply();
        makeScreen(FINISH, "Arrivée", wallet());
        LinearLayout menu = workshop("Niveau terminé !", levelName(track) + "  ·  " + time(race.seconds), SceneView.CAR);
        addText(menu, "+" + race.coins + " pièces ramassées", 19, World.GOLD);
        addText(menu, "+" + race.bonus() + " pièces de bonus", 16, World.TEAL);
        addText(menu, "État à l’arrivée   " + race.integrity + " %", 14, MUTED);
        if (unlocked) addText(menu, "Débloqué : " + World.TRACKS[track + 1].name, 15, World.TEAL);
        if (hasNext) {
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
