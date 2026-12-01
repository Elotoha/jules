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
    private SharedPreferences profile;
    private int screen;
    private int pilot, suit, car, wheels, motor, paint, track;
    private int balance, openPilots, openCars, openTracks;
    private boolean throttle, brake, paused, foreground, tickScheduled;
    private long throttleUntil, brakeUntil, lastFrame;
    private World.Race race;
    private LinearLayout root, header;
    private TextView raceProgress, raceWarning;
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
        suit = profile.getInt("suit", 0);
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
            .putInt("suit", suit).putInt("car", car).putInt("wheels", wheels)
            .putInt("motor", motor).putInt("paint", paint).putInt("track", track);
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
        if (!counter.isEmpty()) header.addView(label(counter, 15, World.GOLD, true));
        setContentView(root);
    }

    private LinearLayout workshop(String title, String subtitle, int mode) {
        LinearLayout content = row();
        LinearLayout.LayoutParams contentParams = new LinearLayout.LayoutParams(-1, 0, 1);
        contentParams.topMargin = dp(6);
        root.addView(content, contentParams);

        scene = new SceneView(this);
        updatePreview(mode);
        scene.setContentDescription(title);
        content.addView(scene, new LinearLayout.LayoutParams(0, -1, 1));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(0, -1, 1);
        scrollParams.leftMargin = dp(10);
        content.addView(scroll, scrollParams);
        LinearLayout menu = column();
        menu.setPadding(dp(12), dp(6), dp(12), dp(8));
        menu.setBackground(background(PANEL, 18));
        scroll.addView(menu, new ScrollView.LayoutParams(-1, -2));
        menu.addView(label(title, 23, TEXT, true));
        addText(menu, subtitle, 13, MUTED);
        return menu;
    }

    private void showPilot() {
        makeScreen(PILOT, "1 / 3     Pilote", wallet());
        LinearLayout menu = workshop("Choisis ton pilote", "Sélectionne un personnage et la couleur de sa tenue.", SceneView.PILOT);
        addText(menu, "PERSONNAGE", 12, World.TEAL);
        for (int i = 0; i < World.PILOTS.length; i += 3) {
            LinearLayout options = optionRow(menu);
            for (int j = i; j < Math.min(i + 3, World.PILOTS.length); j++) {
                final int choice = j;
                addItem(options, World.PILOTS[j], j, pilot, openPilots, () -> choosePilot(choice));
            }
        }
        cycleRow(menu, "Tenue", colorName(suit), delta -> {
            suit = cycle(suit, delta, World.COLORS.length + 1);
            save();
            updatePreview(SceneView.PILOT);
            return colorName(suit);
        });
        footer(null, null, "Construire le véhicule  ›", this::showGarage);
    }

    private void choosePilot(int choice) {
        if ((openPilots & (1 << choice)) == 0) {
            buy(World.PILOTS[choice], () -> {
                openPilots |= 1 << choice;
                selectPilot(choice);
            });
        } else {
            selectPilot(choice);
        }
    }

    private void selectPilot(int choice) {
        pilot = choice;
        save();
        showPilot();
    }

    private void showGarage() {
        makeScreen(GARAGE, "2 / 3     Garage", wallet());
        LinearLayout menu = workshop("Construis ton véhicule", "Assemble un châssis, des roues et un moteur.", SceneView.CAR);
        addText(menu, "CHÂSSIS", 12, World.TEAL);
        for (int i = 0; i < World.CARS.length; i += 2) {
            LinearLayout options = optionRow(menu);
            for (int j = i; j < i + 2; j++) {
                final int choice = j;
                addItem(options, World.CARS[j], j, car, openCars, () -> chooseCar(choice));
            }
        }
        cycleRow(menu, "Roues", World.WHEELS[wheels], delta -> {
            wheels = cycle(wheels, delta, World.WHEELS.length);
            save();
            updatePreview(SceneView.CAR);
            return World.WHEELS[wheels];
        });
        cycleRow(menu, "Moteur", World.MOTORS[motor], delta -> {
            motor = cycle(motor, delta, World.MOTORS.length);
            save();
            updatePreview(SceneView.CAR);
            return World.MOTORS[motor];
        });
        cycleRow(menu, "Peinture", colorName(paint), delta -> {
            paint = cycle(paint, delta, World.COLORS.length + 1);
            save();
            updatePreview(SceneView.CAR);
            return colorName(paint);
        });
        footer("‹  Pilote", this::showPilot, "Choisir un parcours  ›", this::showMap);
    }

    private interface CycleAction { String change(int delta); }

    private void cycleRow(LinearLayout menu, String name, String value, CycleAction action) {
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
    }

    private void chooseCar(int choice) {
        if ((openCars & (1 << choice)) == 0) {
            buy(World.CARS[choice], () -> {
                openCars |= 1 << choice;
                selectCar(choice);
            });
        } else {
            selectCar(choice);
        }
    }

    private void selectCar(int choice) {
        car = choice;
        save();
        showGarage();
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
        makeScreen(MAP, "3 / 3     Parcours", wallet());
        LinearLayout menu = workshop(World.TRACKS[track].name, "Ralentis sur les bandes jaunes et ramasse les pièces.", SceneView.MAP);
        for (int i = 0; i < World.TRACKS.length; i++) {
            final int choice = i;
            LinearLayout options = optionRow(menu);
            String name = World.TRACKS[i].name;
            if ((openTracks & (1 << i)) == 0) name += "  ·  Verrouillé";
            option(options, name, i == track, () -> {
                if ((openTracks & (1 << choice)) != 0) {
                    track = choice;
                    save();
                    showMap();
                } else {
                    new AlertDialog.Builder(this).setMessage("Termine " + World.TRACKS[choice - 1].name + " pour débloquer ce parcours.")
                        .setPositiveButton("OK", null).show();
                }
            });
        }
        int best = profile.getInt("best" + track, 0);
        if (best > 0) addText(menu, "Meilleur temps   " + time(best / 1000.0), 13, World.TEAL);
        footer("‹  Garage", this::showGarage, "Démarrer la course  ›", this::startRace);
    }

    private void startRace() {
        race = new World.Race(World.TRACKS[track], car, wheels, motor);
        makeScreen(RACE, World.TRACKS[track].name, "");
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
        raceWarning = label("Maintiens Accélérer pour partir", 13, MUTED, true);
        raceWarning.setGravity(Gravity.CENTER);
        LinearLayout controls = row();
        controls.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(controls, new LinearLayout.LayoutParams(-1, dp(56)));
        controls.addView(driveButton("Freiner", PINK_CONTROL, false), new LinearLayout.LayoutParams(dp(133), dp(52)));
        controls.addView(raceWarning, new LinearLayout.LayoutParams(0, -1, 1));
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
            if (race.finished) {
                finishRace();
            } else {
                scene.invalidate();
                updateRaceHud();
                scheduleFrame();
            }
        }
    };

    private String previousProgress = "";
    private String previousWarning = "";
    private void updateRaceHud() {
        String progress = race.coins + " pièces   ·   " + (int) (100 * race.x / race.track.length) + " %";
        if (!progress.equals(previousProgress) || raceProgress.length() == 0) {
            raceProgress.setText(progress);
            previousProgress = progress;
        }
        String warning = paused ? "Course en pause" : race.shake > 0 ? "Choc !"
            : race.caution() ? "Zone cahoteuse : freine !" : race.seconds == 0
            ? "Maintiens Accélérer pour partir" : time(race.seconds);
        if (!warning.equals(previousWarning) || raceWarning.length() == 0) {
            raceWarning.setText(warning);
            raceWarning.setTextColor(race.caution() ? World.GOLD : MUTED);
            previousWarning = warning;
        }
    }

    private void finishRace() {
        balance += race.coins + race.bonus();
        boolean unlocked = track + 1 < World.TRACKS.length && (openTracks & (1 << (track + 1))) == 0;
        if (unlocked) openTracks |= 1 << (track + 1);
        int millis = (int) Math.round(race.seconds * 1000);
        int best = profile.getInt("best" + track, Integer.MAX_VALUE);
        save(profile.edit().putInt("best" + track, Math.min(millis, best))).apply();
        makeScreen(FINISH, "Arrivée", wallet());
        LinearLayout menu = workshop("Parcours terminé !", race.track.name + "  ·  " + time(race.seconds), SceneView.CAR);
        addText(menu, "+" + race.coins + " pièces ramassées", 19, World.GOLD);
        addText(menu, "+" + race.bonus() + " pièces de bonus", 16, World.TEAL);
        addText(menu, race.impacts == 0 ? "Conduite sans choc" : race.impacts + " choc(s) sur la piste", 14, MUTED);
        if (unlocked) addText(menu, "Débloqué : " + World.TRACKS[track + 1].name, 15, World.TEAL);
        footer("‹  Parcours", this::showMap, "Retour au garage  ›", this::showGarage);
    }

    private void updatePreview(int mode) {
        scene.preview(mode, pilot, avatarColor(), car, wheels, motor, vehicleColor(), track);
    }

    private int avatarColor() { return suit == 0 ? World.PILOTS[pilot].color : World.COLORS[suit - 1]; }
    private int vehicleColor() { return paint == 0 ? World.CARS[car].color : World.COLORS[paint - 1]; }

    private static String colorName(int color) {
        return new String[]{"Origine", "Menthe", "Or", "Rose", "Bleu", "Prune", "Citron", "Blanc"}[color];
    }

    private static int cycle(int index, int delta, int size) { return (index + delta + size) % size; }
    private String wallet() { return balance + " pièces"; }

    private static String time(double seconds) {
        return String.format(Locale.FRANCE, "%.1f s", seconds);
    }

    private void footer(String back, Runnable secondary, String next, Runnable primary) {
        LinearLayout bar = row();
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(52));
        params.topMargin = dp(6);
        root.addView(bar, params);
        if (back != null) bar.addView(button(back, PANEL, TEXT, secondary), new LinearLayout.LayoutParams(dp(122), -1));
        bar.addView(new View(this), new LinearLayout.LayoutParams(0, 0, 1));
        bar.addView(button(next, World.GOLD, BACKGROUND, primary), new LinearLayout.LayoutParams(-2, -1));
    }

    private void addItem(LinearLayout row, World.Item item, int index, int active, int ownership, Runnable action) {
        boolean unlocked = (ownership & (1 << index)) != 0;
        option(row, item.name + (unlocked ? "" : "  ·  " + item.price), index == active, action);
    }

    private void option(LinearLayout row, String name, boolean active, Runnable action) {
        Button button = button(name, active ? World.TEAL : 0xff2a3658, active ? BACKGROUND : TEXT, action);
        button.setSelected(active);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(44), 1);
        params.rightMargin = dp(4);
        row.addView(button, params);
    }

    private LinearLayout optionRow(LinearLayout parent) {
        LinearLayout options = row();
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(4);
        parent.addView(options, params);
        return options;
    }

    private void addText(LinearLayout parent, String value, int size, int color) {
        TextView text = label(value, size, color, false);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(5);
        parent.addView(text, params);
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
