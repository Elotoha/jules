package fr.elotoha.briques;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.View;

import java.util.Random;

final class SceneView extends View {
    static final int PILOT = 0, CAR = 1, MAP = 2, RACE = 3, WRECK = 4, LOADING = 5;
    private static final int INK = 0xff101528;
    private static final int STEEL = 0xff39476a;
    private static final int SKIN = 0xffffce9e;
    private static final int RAMP_BLUE = 0xff70deff;
    private final Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private final Typeface sans = Typeface.create("sans-serif", Typeface.BOLD);
    private final Typeface mono = Typeface.create("monospace", Typeface.BOLD);
    private static final float[][] CHASSIS_SILHOUETTES = {
        {-62,-23, -58,-40, -36,-47, 29,-44, 44,-37, 61,-35, 65,-23, 55,-14, -55,-14},
        {-63,-22, -58,-34, -9,-43, 26,-41, 65,-28, 62,-18, 46,-12, -55,-13},
        {-65,-24, -61,-53, -29,-54, -19,-43, 38,-45, 54,-33, 65,-31, 65,-17, -63,-17},
        {-65,-19, -53,-35, -27,-42, 18,-43, 41,-33, 67,-26, 56,-15, 21,-12, -55,-13},
        {-64,-21, -54,-48, -32,-48, -23,-35, 29,-38, 40,-50, 56,-39, 66,-22, 57,-13, -52,-14},
        {-66,-20, -58,-37, -31,-52, -21,-34, 20,-43, 62,-33, 67,-22, 55,-13, -57,-13},
        {-66,-22, -62,-37, -43,-54, -19,-53, 14,-39, 43,-45, 58,-38, 67,-26, 58,-15, -56,-15},
        {-66,-21, -58,-35, -34,-42, -4,-48, 23,-44, 42,-32, 63,-32, 67,-22, 55,-13, -58,-12}
    };

    private static final class Drifter {
        final World.Outfit outfit;
        final World.Vehicle vehicle;
        final float x, y, size, phase, speed, sway, spin;

        Drifter(Random random, float x, float y, int pilot, int chassis) {
            outfit = new World.Outfit(pilot, 0, 0, 0, 0);
            vehicle = chassis < 0 ? null : new World.Vehicle(chassis, chassis % World.WHEELS.length, 0, 0);
            this.x = x;
            this.y = y;
            size = 0.59f + random.nextFloat() * 0.17f;
            phase = random.nextFloat() * 6.28f;
            speed = 0.66f + random.nextFloat() * 0.69f;
            sway = 11 + random.nextFloat() * 19;
            spin = 17 + random.nextFloat() * 24;
        }
    }

    private Drifter[] launchCrew;
    private long loadingStart;
    private Runnable onLoadingVisible;
    private float outroProgress;
    private int countdown, raceHudTop;
    private boolean driving, braking;
    private World.Medal medal = World.Medal.NONE;

    private int mode, trackIndex;
    private World.Outfit outfit;
    private World.Vehicle vehicle;
    private boolean paused;
    private World.Race race, ghost;

    SceneView(Context context) {
        super(context);
    }

    void preview(int mode, World.Outfit outfit, World.Vehicle vehicle, int trackIndex) {
        this.mode = mode;
        this.outfit = outfit;
        this.vehicle = vehicle;
        this.trackIndex = trackIndex;
        invalidate();
    }

    void loadInSpace(Runnable onVisible) {
        mode = LOADING;
        onLoadingVisible = onVisible;
        Random random = new Random();
        launchCrew = new Drifter[]{
            new Drifter(random, 0.15f, 0.27f, 12, -1),
            new Drifter(random, 0.17f, 0.53f, 15, 13),
            new Drifter(random, 0.13f, 0.78f, 0, 21),
            new Drifter(random, 0.84f, 0.26f, 17, -1),
            new Drifter(random, 0.84f, 0.53f, 14, 14),
            new Drifter(random, 0.88f, 0.78f, 13, -1)
        };
        setContentDescription("Chargement de Briques en Piste");
        invalidate();
    }

    void setOutroProgress(float progress) {
        outroProgress = progress;
        invalidate();
    }

    void setRaceHudTop(int pixels) {
        if (raceHudTop == pixels) return;
        raceHudTop = pixels;
        invalidate();
    }

    void setDriving(boolean driving, boolean braking) {
        this.driving = driving;
        this.braking = braking;
    }

    void setCountdown(int value) {
        if (countdown == value) return;
        countdown = value;
        invalidate();
    }

    void setMedal(World.Medal value) {
        medal = value;
        invalidate();
    }

    void setRace(World.Race race, World.Race ghost) {
        this.race = race;
        this.ghost = ghost;
    }
    void setPaused(boolean paused) {
        this.paused = paused;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        canvas.save();
        if (mode != RACE && mode != LOADING) {
            path.reset();
            float radius = 16 * getResources().getDisplayMetrics().density;
            rect.set(0, 0, w, h);
            path.addRoundRect(rect, radius, radius, Path.Direction.CW);
            canvas.clipPath(path);
        }
        if (mode == LOADING) {
            if (onLoadingVisible != null) {
                loadingStart = SystemClock.uptimeMillis();
                post(onLoadingVisible);
                onLoadingVisible = null;
            }
            float scale = Math.min(h / 460, w / 850);
            canvas.scale(scale, scale);
            drawLoading(canvas, w / scale, h / scale);
            if (isShown()) postInvalidateDelayed(45);
        } else if (mode == RACE && race != null) {
            float scale = Math.min(h / 350, w / 675);
            canvas.scale(scale, scale);
            drawRace(canvas, w / scale, h / scale, raceHudTop / scale);
        } else {
            gradient(canvas, w, h, 0xff263559, 0xff151f39);
            float scale = Math.min(w / 430, h / 300);
            canvas.translate((w - 430 * scale) / 2, (h - 300 * scale) / 2);
            canvas.scale(scale, scale);
            if (mode == MAP) drawMap(canvas);
            else {
                drawWorkshop(canvas, SystemClock.uptimeMillis() % 6000 / 6000.0);
                if (isShown()) postInvalidateDelayed(32);
            }
        }
        canvas.restore();
    }

    private void drawLoading(Canvas c, float w, float h) {
        long elapsed = SystemClock.uptimeMillis() - loadingStart;
        double time = elapsed / 1000.0;
        float center = w / 2;
        gradient(c, w, h, 0xff080c25, 0xff223456);
        oval(c, center - 285, h * 0.12f, center + 285, h * 0.79f, 0x14277eaf);
        oval(c, center - 206, h * 0.19f, center + 206, h * 0.72f, 0x184793c4);
        for (int i = 0; i < 145; i++) {
            float x = wrap(i * 83.3f - (float) time * (4 + i % 11), w);
            float y = wrap(i * 51.7f + (float) time * 4, h);
            int alpha = 95 + (int) (75 * (1 + Math.sin(i + time * 2)));
            circle(c, x, y, i % 13 == 0 ? 2 : 0.9f, alpha(i % 6 == 0 ? World.TEAL : World.WHITE, alpha));
        }
        for (Drifter floater : launchCrew) {
            double orbit = time * floater.speed + floater.phase;
            c.save();
            c.translate(floater.x * w + (float) Math.sin(orbit) * floater.sway,
                floater.y * h + (float) Math.cos(orbit * 0.78) * floater.sway);
            c.rotate((float) Math.sin(orbit * 0.53) * floater.spin);
            c.scale(floater.size, floater.size);
            outfit = floater.outfit;
            if (floater.vehicle == null) {
                c.translate(0, 59);
                drawPilot(c, time + floater.phase);
            } else {
                vehicle = floater.vehicle;
                c.translate(0, 31);
                drawCar(c, 0, 0, (float) time * 29, 100, time);
            }
            c.restore();
        }
        float iconY = h * 0.33f;
        circle(c, center, iconY, 42, 0xff1a3651);
        outline(c, center, iconY, 48, 0xff446080);
        c.save();
        c.rotate(-21, center, iconY);
        oval(c, center - 54, iconY - 5, center + 54, iconY + 5, World.TEAL);
        c.restore();
        circle(c, center + 26, iconY - 22, 6, World.GOLD);
        centerText(c, "BRIQUES EN PISTE", center, h * 0.56f, 43, World.GOLD);
        centerText(c, "Appuie sur Prêt pour démarrer", center, h * 0.64f, 18, World.WHITE);
        float y = h * 0.69f;
        for (int i = 0; i < 7; i++) {
            float x = center - 63 + i * 21;
            int opacity = (int) (90 + (1 + Math.cos(time * 3 - i * 0.72)) * 80);
            fillRound(c, x - 5, y, x + 5, y + 4, 2, alpha(World.TEAL, opacity));
        }
    }

    private void drawWorkshop(Canvas c, double phase) {
        boolean isPilot = mode == PILOT;
        boolean wreck = mode == WRECK;
        int accent = isPilot ? outfit.color : wreck ? World.PINK : vehicle.color;
        float hover = wreck ? 0 : (float) Math.sin(phase * 4 * Math.PI) * 7 - 29;
        for (int x = 25; x < 430; x += 20) {
            for (int y = 31; y < 263; y += 20) circle(c, x, y, 1.15f, 0xff485c83);
        }
        circle(c, 215, 136, 88, 0xff2e3e65);
        outline(c, 215, 136, 91, alpha(accent, 0x7d));
        outline(c, 215, 136, 105, 0xff42567c);
        box(c, 34, 30, 45, 37, accent);
        text(c, isPilot ? "PILOTE" : wreck ? "ÉTAT CRITIQUE" : "CHÂSSIS", 55, 37, 13, accent, mono);

        if (!wreck) {
            polygon(c, alpha(accent, 0x14), 147,224, 179,123, 251,123, 283,224);
            for (int i = 0; i < 13; i++) {
                float y = 225 - (float) ((phase * 162 + i * 19) % 120);
                float x = 151 + (i * 43 % 130);
                circle(c, x, y, i % 3 == 0 ? 2 : 1, alpha(accent, 0x9c));
            }
        }
        oval(c, 88, 224, 342, 255, 0xff111a33);
        oval(c, 104, 221, 326, 244, 0xff51668d);
        oval(c, 114, 222, 316, 244, 0xff32496d);
        float shadow = isPilot ? 47 : 84;
        oval(c, 215 - shadow, 225, 215 + shadow, 240, 0x8c101528);

        c.save();
        c.translate(215, 234 + hover);
        if (isPilot) {
            c.scale(1.42f, 1.42f);
            drawPilot(c, phase * 6);
        } else {
            c.scale(1.66f, 1.66f);
            if (wreck) c.rotate(-6);
            drawCar(c, 0, 0, 0, wreck ? 0 : 100, phase * 6);
        }
        c.restore();
        String name = isPilot ? outfit.pilot.name : World.CARS[vehicle.chassis].name;
        centerText(c, name, 215, 279, 26, World.WHITE);
        if (medal != World.Medal.NONE) drawMedallion(c, 355, 83, 1.18f);
    }

    private void drawMedallion(Canvas c, float x, float y, float scale) {
        c.save();
        c.translate(x, y);
        c.scale(scale, scale);
        polygon(c, 0xff405b92, -18,-38, -7,-38, 6,-6, -6,-3);
        polygon(c, 0xff627ab4, 7,-39, 18,-39, 6,-5, -6,-7);
        circle(c, 0, 7, 23, alpha(medal.color, 0x28));
        circle(c, 0, 7, 19, mix(medal.color, INK, 0.3f));
        circle(c, 0, 5, 16, medal.color);
        outline(c, 0, 5, 12, mix(medal.color, INK, 0.22f));
        polygon(c, 0xfff7f4df, 0,-4, 3,2, 10,3, 5,8, 6,14, 0,11, -6,14, -5,8, -10,3, -3,2);
        c.restore();
    }

    private void drawMap(Canvas c) {
        World.Track track = World.TRACKS[trackIndex];
        c.save();
        rect.set(13, 14, 417, 286);
        path.reset();
        path.addRoundRect(rect, 14, 14, Path.Direction.CW);
        c.clipPath(path);
        c.translate(13, 14);
        scenery(c, 404, 272, 0);
        box(c, 0, 164, 404, 272, 0xc7151f39);
        centerText(c, track.name, 202, 205, 22, World.WHITE);
        centerText(c, (trackIndex == World.CALDERA ? "BONUS" : "NIVEAU " + (trackIndex + 1)) + "   ·   " + track.distance(), 202, 227, 12, track.accent);
        if (medal != World.Medal.NONE) drawMedallion(c, 31, 48, 0.74f);
        path.reset();
        for (int i = 0; i <= 114; i++) {
            float x = 28 + i * 3f;
            float y = 250 - (float) track.ground(track.length * i / 114) * 0.105f;
            if (i == 0) path.moveTo(x, y);
            else path.lineTo(x, y);
        }
        brush.setColor(track.accent);
        brush.setStrokeWidth(2.6f);
        brush.setStyle(Paint.Style.STROKE);
        c.drawPath(path, brush);
        brush.setStyle(Paint.Style.FILL);
        for (double ramp : track.ramps) {
            float x = 28 + (float) (ramp / track.length) * 342;
            float y = 250 - (float) track.ground(ramp) * 0.105f;
            circle(c, x, y, 4, 0xff223758);
            circle(c, x, y, 2.7f, RAMP_BLUE);
        }
        c.restore();
    }

    private void drawRace(Canvas c, float w, float h, float hudTop) {
        double position = race.x + (race.finished ? 95 * (1 - Math.pow(1 - outroProgress, 2)) : 0);
        float lift = (float) race.rideHeight();
        if (race.rolledOver) lift *= (1 - outroProgress) * (1 - outroProgress);
        float bottom = h * 0.69f + (float) race.track.contactHeight(position) + Math.max(0, lift * 0.63f);
        float start = Math.max(0, (float) race.x - Math.min(w * 0.29f, 230f));
        scenery(c, w, h, start);
        finish(c, haze, 0, h * .38f, w, h * .9f, 0);

        path.reset();
        path.moveTo(0, h);
        for (int x = 0; x <= w + 4; x += 4) {
            double wx = x + start;
            path.lineTo(x, voidAt(wx) ? h + 10 : ground(bottom, wx));
        }
        path.lineTo(w, h);
        path.close();
        brush.setShader(new LinearGradient(0, h * 0.47f, 0, h, race.track.groundColor,
            mix(race.track.groundColor, INK, 0.55f), Shader.TileMode.CLAMP));
        c.drawPath(path, brush);
        brush.setShader(null);

        for (int wx = (int) start / 12 * 12; wx < start + w + 12; wx += 12) {
            if (voidAt(wx + 6)) continue;
            float x = wx - start;
            float y = ground(bottom, wx);
            float nextY = ground(bottom, wx + 12);
            line(c, x, y, x + 12, nextY, 5.3f, 0xff7384a3);
            line(c, x, y-2, x+12, nextY-2, 1.3f, 0xffc2d6ee);
            line(c, x, y+5, x+12, nextY+5, 2, INK);
            if (wx % 36 == 0) {
                box(c, x + 9, y + 13, x + 32, y + 18, 0xff5d6887);
                box(c, x, y + 29, x + 19, y + 32, 0xff303950);
                if (wx % 108 == 0) {
                    fillRound(c, x + 7, y + 22, x + 29, y + 30, 2, 0xff27364c);
                    circle(c, x + 11, y + 26, 1.7f, alpha(race.track.accent, 0xbf));
                    circle(c, x + 17, y + 26, 1.3f, 0xffa4b4d2);
                }
            }
        }
        for (int section = 1; section < 4; section++) {
            double marker = race.track.length * section / 4;
            if (marker >= start - 60 && marker <= start + w + 60) {
                drawCheckpoint(c, (float) marker - start, ground(bottom, marker), section * 25);
            }
        }
        for (double ramp : race.track.ramps) {
            float right = (float) ramp - start;
            if (right < -12 || right > w + 86) continue;
            if (race.bridgeAt(ramp) >= 0) continue;
            drawRamp(c, right, ground(bottom, ramp), ground(bottom, ramp - 74));
        }
        drawObstacles(c, start, bottom, w, h);
        for (int i = race.firstCoin(start - 24); i < race.track.coins.length; i++) {
            if (race.taken[i]) continue;
            float wx = (float) race.track.coins[i];
            float x = wx - start;
            if (x > w + 24) break;
            if (x > -20) {
                float y = bottom - (float) race.track.coinHeights[i] - (float) Math.sin(race.seconds * 6 + i) * 3;
                coin(c, x, y);
            }
        }
        float finishX = (float) race.track.length - start;
        if (finishX < w + 20) {
            float y = ground(bottom, race.track.length);
            box(c, finishX, y - 93, finishX + 5, y, World.WHITE);
            for (int i = 0; i < 5; i++) {
                for (int j = 0; j < 3; j++) {
                    int color = (i + j) % 2 == 0 ? World.WHITE : INK;
                    box(c, finishX + 5 + i * 8, y - 93 + j * 8, finishX + 13 + i * 8, y - 85 + j * 8, color);
                }
            }
        }
        if (ghost != null && race.seconds > 0 && !race.isOver()) {
            drawGhost(c, (float) ghost.x - start, bottom, w);
        }
        float x = (float) position - start;
        float y = bottom - (float) race.track.contactHeight(position);
        float pitch = (float) race.pitch;
        float pivot = (float) (1 - race.flightBlend()) * (pitch >= 0 ? -39 : 40);
        float rise = lift;
        if (race.rolledOver) {
            float turn = Math.min(1, outroProgress * 2.2f);
            pitch += (Math.copySign(172, pitch) - pitch) * turn;
            pivot *= 1 - turn;
            rise += 53 * turn;
        }
        if (race.failure == World.Hazard.GAP || race.failure == World.Hazard.BRIDGE || race.failure == World.Hazard.SPRING) {
            rise -= h * outroProgress * outroProgress;
            pitch -= 110 * outroProgress;
            x += 32 * outroProgress;
        }
        int shadowAlpha = (int) Math.max(19, 110 - lift * 0.81);
        if (!voidAt(position)) oval(c, x - 56, y - 3, x + 57, y + 7, alpha(INK, shadowAlpha));
        drawMotion(c, w, h, x, y - rise);
        if (!race.airborne && !race.isOver() && race.speed > 15) {
            if (pitch > -4) spray(c, x-39, ground(bottom, position-39)-rise, 1);
            if (pitch < 4) spray(c, x+40, ground(bottom, position+40)-rise, .55f);
        }
        drawTrackParticles(c, x, y - rise, y);
        c.save();
        c.translate(x, y - rise);
        if (race.failure == World.Hazard.VENT) {
            c.translate(-42*outroProgress, -105*(float)Math.sin(outroProgress*Math.PI));
            c.rotate(-360*outroProgress, 0, -30);
        }
        if (race.failure == World.Hazard.PRESS) {
            c.scale(1 + .21f * outroProgress, Math.max(.22f, 1 - 4 * outroProgress));
        }
        c.rotate((float) -race.bodyAngle(position));
        c.rotate(-pitch, pivot, 0);
        double carTime = race.seconds + outroProgress;
        if (carTime == 0 && !paused) carTime = (SystemClock.uptimeMillis() % 6000) / 1000.0;
        boolean shattered = race.failure == World.Hazard.DOOR;
        if (!shattered) {
            drawCar(c, 0, 0, (float) position * 4, race.isOver() && !race.finished ? 0 : 100, carTime);
        }
        c.restore();
        if (shattered) drawDebris(c, x, y-rise, bottom);
        else if (race.seconds - race.lastScrape < .28) {
            float age = (float) ((race.seconds - race.lastScrape) / .28);
            for (int i = 0; i < 9; i++) {
                float dx = age * (15+i*6), dy = age * (i*8-40);
                line(c, x+58-dx, y-44+dy, x+65-dx, y-44+dy*.9f, 2, World.GOLD);
            }
        }

        if (race.seconds - race.lastRing < 1.15 && !race.isOver()) {
            float t = (float)(race.seconds-race.lastRing);
            float ry = Math.max(hudTop+82, y-rise-92-18*t);
            fillRound(c, x-60, ry-15, x+60, ry+6, 9, 0xe516203e);
            centerText(c, "ANNEAU  +" + World.Race.RING_PRIZE, x, ry, 13, World.GOLD);
        }
        drawProgress(c, w, hudTop);
        if (race.isOver()) drawRaceOutro(c, w, h, x, y, hudTop + 22);
        else if (countdown > 0) drawCountdown(c, w, h);
        else if (!drawWarning(c, w, hudTop + 17)) drawTrickFeedback(c, w, hudTop + 20);
        if (paused) {
            box(c, 0, 0, w, h, 0xad101528);
            centerText(c, "Course en pause", w / 2, h / 2, 29, World.WHITE);
        }
    }

    private void drawDebris(Canvas c, float x, float y, float bottom) {
        float t = outroProgress * 1.75f;
        float force = Math.min(1, .32f + Math.abs((float) race.doorImpact)/500);
        float direction = race.doorImpact < 0 ? -1 : 1;
        if (t < .25f) {
            float radius = 24 + 270*t;
            float hit = x + 53*direction;
            finish(c, halo, hit-radius, y-34-radius, hit+radius, y-34+radius, 0);
            outline(c, hit, y-34, radius, alpha(World.GOLD, (int)(240*(1-4*t))));
        }
        // Stable per-piece velocities. Solve each bounce from its contact time
        // so the same animation works at every display refresh rate.
        for (int i = 0; i < 28; i++) {
            boolean tire = i < 2;
            float size = tire ? wheelRadius() : 5;
            float origin = tire ? -39 + 79*i : i%7 * 16 - 48;
            float vx = direction * (tire ? (i == 0 ? -166 : 114) : (i*137 % 346) - 234) * force;
            float vy = (130 + i*79 % 275) * force;
            float startY = y - (tire ? size : 19 + i%4*10);
            float dx = origin + vx * (1-(float)Math.exp(-t));
            float floor = ground(bottom, race.x+dx) - size;
            float gravity = 990;
            float drop = Math.max(0, floor-startY);
            float impact = (float)Math.sqrt(vy*vy+2*gravity*drop);
            float age = t - (vy+impact)/gravity;
            float py = startY-vy*t+.5f*gravity*t*t;
            if (age >= 0) {
                float rebound = impact * (tire ? .56f : .38f);
                for (int bounce=0; bounce<3 && age > 2*rebound/gravity; bounce++) {
                    age -= 2*rebound/gravity;
                    rebound *= .44f;
                }
                py = Math.min(floor, floor-rebound*age+.5f*gravity*age*age);
            }
            if (tire) {
                wheel(c, x+dx, py, vx*t*4, size);
                continue;
            }
            c.save();
            c.translate(x+dx, py);
            c.rotate((vx*5 + 150)*Math.min(t, 1.14f));
            int color = i%4 == 0 ? STEEL : i%4 == 1 ? outfit.color : vehicle.color;
            float half = i%3 == 0 ? 6 : 9;
            fillRound(c, -half, -4, half, 5, 1, color);
            box(c, -half, 2, half, 5, mix(color, INK, .52f));
            box(c, -half+2, -7, -half+6, -4, color);
            if (half > 6) box(c, half-6, -7, half-2, -4, color);
            line(c, -half, -4, half, -4, 1, World.WHITE);
            c.restore();
        }
    }

    private boolean voidAt(double x) {
        return race.track.pitAt(x) != null || race.bridgeAt(x) >= 0;
    }

    private void drawObstacles(Canvas c, float start, float bottom, float w, float h) {
        for (int i = 0; i < race.track.obstacles.length; i++) {
            World.Obstacle o = race.track.obstacles[i];
            float x = (float) o.x - start;
            if (x < -o.width-90 || x > w+165) continue;
            float y = ground(bottom, o.x);
            if (o.kind == World.Hazard.VENT) {
                jet(c, x, y, i);
                continue;
            }
            if (o.pit()) {
                float left = o.mobile() ? x-(float)o.run() : x;
                float right = x + (float) o.width;
                if (y < h) {
                    box(c, left, y, right, h, 0xcf0d1127);
                    for (int j=0; j<12; j++) {
                        float py = y + wrap((float) race.seconds*64 + j*43, h-y+1);
                        float px = left + wrap(j*83, right-left);
                        line(c, px, py, px, py+9, 2, 0x7aff6578);
                    }
                    line(c, left, y, left, h, 4, World.PINK);
                    line(c, right, y, right, h, 4, World.TEAL);
                }
                line(c, right, y, right+64, y, 4, World.TEAL);
                if (race.x < o.x && !race.airborne && !race.isOver() && race.approaching() == i) {
                    int tint = race.projectedHeight(i, o.width) > 5 ? World.TEAL : World.PINK;
                    for (int step=1; step<=12; step++) {
                        float dx = (float)o.width * step / 12;
                        float z = (float)race.projectedHeight(i, dx);
                        if (z < 0) break;
                        circle(c, x+dx, y-38-z, 2.9f, INK);
                        circle(c, x+dx, y-38-z, 1.8f, tint);
                    }
                }
                float rx = (float)o.ringX() - start, ry = y - (float)o.ringHeight();
                if (!race.rings[i]) {
                    outline(c, rx, ry, 29, 0x7affb232);
                    outline(c, rx, ry, 26, World.GOLD);
                    outline(c, rx, ry, 24, 0xffffefb8);
                    for (int j=0; j<8; j++) {
                        double a = j*Math.PI/4 + race.seconds*2;
                        circle(c, rx+26*(float)Math.cos(a), ry+26*(float)Math.sin(a), 2.4f, World.GOLD);
                    }
                }
                if (o.mobile()) {
                    float tip = y - (float) race.deck(i);
                    if (o.kind == World.Hazard.SPRING) {
                        float end = tip+22;
                        for (int j=0; j<7; j++) {
                            float sy = end + (y+64-end)*j/7;
                            line(c, x-46, sy+4, x-18, sy, 4, 0xffff8035);
                        }
                        line(c, x-45, y+68, x-18, y+68, 8, STEEL);
                        line(c, left, y+10, x, tip+10, 18, 0xff873956);
                    } else {
                        line(c, left+42, y+92, x-44, tip+15, 13, STEEL);
                        line(c, left+42, y+92, x-44, tip+15, 5, World.WHITE);
                    }
                    line(c, left, y+6, x, tip+6, 15, 0xff384969);
                    line(c, left, y, x, tip, 4, tip < y-10 ? World.TEAL : World.PINK);
                    for (int j=1; j<=6; j++) {
                        float u = j/7f;
                        line(c, left+(x-left)*u-4, y+(tip-y)*u+4, left+(x-left)*u+1, y+(tip-y)*u+11, 4, World.GOLD);
                    }
                    circle(c, left, y+4, 10, INK);
                    circle(c, left, y+4, 5, World.WHITE);
                }
                continue;
            }
            boolean press = o.kind == World.Hazard.PRESS;
            float half = press ? 36 : 14;
            float edge = y - 154 * (float) race.opening(i);
            int lamp = edge < y-83 ? World.TEAL : World.PINK;
            if (press) {
                box(c, x-10, y-420, x+10, edge-31, STEEL);
                box(c, x-6, y-420, x-1, edge-31, 0xffbccde1);
            } else {
                box(c, x-half, y-420, x+half, edge, 0xff1d2747);
                for (float bar=edge-36; bar>0; bar-=16) {
                    line(c, x-half+2, bar, x+half-2, bar, 3, 0xff53678a);
                }
            }
            fillRound(c, x-half-3, edge-36, x+half+3, edge, 4, INK);
            fillRound(c, x-half, edge-33, x+half, edge-5, 3, 0xff647595);
            finish(c, lacquer, x-half, edge-33, x+half, edge-5, 3);
            box(c, x-half, edge-16, x+half, edge-5, 0xff182034);
            for (float j=x-half+3; j < x+half-7; j+=12) {
                line(c, j, edge-6, j+6, edge-15, 4, World.GOLD);
            }
            line(c, x-half, edge-2, x+half, edge-2, 3, lamp);
            circle(c, x, edge-24, 6, INK);
            circle(c, x, edge-24, 4, lamp);
            line(c, x-77, y-2, x+77, y-2, 3, lamp);
            if (!press && race.triggered[i] < 0) {
                line(c, x-450, y-36, x-450, y, 2, World.TEAL);
                circle(c, x-450, y-36, 5, World.TEAL);
            }
        }
    }

    private boolean drawWarning(Canvas c, float w, float top) {
        int i = race.approaching();
        if (i < 0) return false;
        World.Obstacle o = race.track.obstacles[i];
        double d = Math.max(0, o.x - race.x);
        if (d > Math.max(760, race.speed * 3.2)) return false;
        boolean gap = o.kind == World.Hazard.GAP;
        boolean bridge = o.mobile();
        boolean slow = race.speed < 35;
        boolean sensor = o.kind == World.Hazard.DOOR && race.triggered[i] < 0;
        boolean ready = o.pit() ? race.projectedHeight(i, o.width) > 5
            : race.openingAt(i, race.arrival(Math.max(0,d-76))) > .61
                && race.openingAt(i, race.arrival(d+76)) > .61;
        String action;
        if (o.kind == World.Hazard.VENT && !ready && race.flame(i) < 8) action = "Jet à venir";
        else if (gap) action = ready ? "Accélère" : "Recule pour l’élan";
        else if (sensor) action = d > 560 && !slow ? "Ralentis" : "Approche";
        else if (bridge && d < 90 && race.speed < 135) {
            ready = false;
            action = "Recule pour l’élan";
        } else if (ready) action = slow ? "Démarre !" : bridge ? "Prends ton élan" : "Passe !";
        else action = slow ? "Attends" : "Freine";
        int accent = ready ? World.TEAL : gap || sensor ? World.GOLD : World.PINK;
        float mid = w*.5f;
        fillRound(c, mid-145, top, mid+145, top+38, 12, 0xf010172c);
        centerText(c, o.kind.label + "  " + (int)d + " m", mid-67, top+20, 14, World.WHITE);
        centerText(c, action, mid+63, top+20, 14, accent);
        float extent = gap ? Math.min(1, (float)race.speed / 220) : (float)race.opening(i);
        line(c, mid-128, top+29, mid+128, top+29, 4, STEEL);
        if (extent > 0) line(c, mid-128, top+29, mid-128+extent*256, top+29, 4, accent);
        return true;
    }

    private void drawGhost(Canvas c, float x, float bottom, float width) {
        if (x < -70 || x > width + 70) return;
        float y = bottom - (float) (ghost.track.contactHeight(ghost.x) + ghost.rideHeight());
        float pitch = (float) ghost.pitch;
        float pivot = (float) (1 - ghost.flightBlend()) * (pitch >= 0 ? -39 : 40);
        int glow = 0xbb64faff;
        c.save();
        c.translate(x, y);
        c.rotate((float) -ghost.bodyAngle(ghost.x));
        c.rotate(-pitch, pivot, 0);
        for (int i = 0; i < 3; i++) {
            float end = -67 - (float) Math.sin(ghost.seconds * 12 + i) * 9;
            line(c, end, -25 - i * 5, -46, -25 - i * 5, 2, 0x8064faff);
        }
        fillRound(c, -54, -36, 55, -14, 6, 0x6664faff);
        line(c, -53, -36, 54, -36, 2, glow);
        line(c, -31, -36, -22, -54, 3, glow);
        line(c, -22, -54, 11, -54, 3, glow);
        line(c, 11, -54, 29, -36, 3, glow);
        for (int axle = -39; axle <= 40; axle += 79) {
            circle(c, axle, -15, 15, 0x99132340);
            outline(c, axle, -15, 15, glow);
            outline(c, axle, -15, 8, glow);
            c.save();
            c.rotate((float) ghost.x * 4, axle, -15);
            line(c, axle - 7, -15, axle + 7, -15, 2, glow);
            c.restore();
        }
        c.restore();
        if (Math.abs(ghost.x - race.x) > 85) {
            fillRound(c, x - 33, y - 93, x + 33, y - 77, 7, 0xdd132340);
            centerText(c, "FANTÔME", x, y - 82, 10, World.TEAL);
        }
    }

    private void drawProgress(Canvas c, float w, float y) {
        float fill = 18 + (w - 36) * (float) (race.x / race.track.length);
        fillRound(c, 16, y, w - 16, y + 10, 5, 0xd5121930);
        fillRound(c, 19, y + 3, Math.max(21, fill), y + 7, 2, race.boost > 0 ? World.GOLD : race.track.accent);
        for (int i = 1; i < 4; i++) {
            float mark = 18 + (w - 36) * i / 4;
            circle(c, mark, y + 5, 2.1f, mark <= fill ? World.WHITE : 0xff8292ad);
        }
        if (ghost != null && race.seconds > 0 && !race.isOver()) {
            float marker = 18 + (w - 36) * (float) (ghost.x / race.track.length);
            circle(c, marker, y + 5, 5, INK);
            circle(c, marker, y + 5, 3.5f, World.TEAL);
            int gap = (int) Math.round(race.x - ghost.x);
            String label = gap == 0 ? "À égalité" : Math.abs(gap) + (gap > 0 ? " m devant" : " m derrière");
            fillRound(c, w - 136, y + 14, w - 16, y + 34, 9, 0xd5121930);
            centerText(c, label, w - 76, y + 28, 11, gap >= 0 ? World.TEAL : World.WHITE);
        }
    }

    private void drawCountdown(Canvas c, float w, float h) {
        float x = w / 2, y = h * 0.37f;
        circle(c, x, y, 58, 0xd51a2744);
        outline(c, x, y, 58, race.track.accent);
        centerText(c, Integer.toString(countdown), x, y + 18, 54, World.GOLD);
        centerText(c, "DÉPART", x, y + 37, 10, World.WHITE);
    }

    private void drawRamp(Canvas c, float right, float roadRight, float roadLeft) {
        float left = right - 74;
        polygon(c, 0x6a284f75, left,roadLeft+2, right,roadRight-8, right,roadRight+7);
        line(c, left, roadLeft - 1, right, roadRight - 7, 4, RAMP_BLUE);
        for (int i = 1; i <= 4; i++) {
            float ratio = i / 5f;
            float x = left + 74 * ratio;
            float y = roadLeft + (roadRight - 6 - roadLeft) * ratio;
            line(c, x - 5, y - 5, x + 1, y - 2, 2.4f, World.WHITE);
        }
        line(c, right, roadRight - 24, right, roadRight + 1, 2.4f, 0xff6d93bb);
        circle(c, right, roadRight - 25, 4, RAMP_BLUE);
    }

    private void drawCheckpoint(Canvas c, float x, float y, int percent) {
        line(c, x, y - 70, x, y, 3.5f, 0xff526889);
        fillRound(c, x - 18, y - 80, x + 18, y - 63, 3, 0xff263c5a);
        centerText(c, percent + " %", x, y - 68, 8.5f, race.track.accent);
    }

    private void drawMotion(Canvas c, float w, float h, float x, float y) {
        if (race.boost > 0) {
            for (int i = 0; i < 14; i++) {
                float streakX = wrap(i * 83 - (float) race.seconds * 820, w + 120) - 70;
                float streakY = 38 + (i * 41 % (int) (h - 55));
                line(c, streakX, streakY, streakX + 18 + i % 4 * 13, streakY, 1.4f, 0x6affd87c);
            }
            polygon(c, 0x94ff9f61, x-53,y-37, x-118,y-29, x-56,y-22);
            polygon(c, 0xfffbe79b, x-53,y-33, x-92,y-29, x-56,y-25);
        }
    }

    private void spray(Canvas c, float x, float y, float weight) {
        float force = Math.min(1, (float) race.speed / 230 + (braking ? .38f : 0)) * weight;
        int dust = mix(race.track.groundColor, 0xfff1e7d4, .62f);
        for (int i = 0; i < 16; i++) {
            float t = (float) ((race.seconds * (1.7 + .13 * (i % 5)) + i * .618) % 1);
            float dx = t * (44 + force * 72 + i % 4 * 6);
            float dy = t * (10 + i % 7 * 5) * force;
            float size = (2 + 15 * t) * (1 + force * .3f);
            int opacity = (int) (force * 100 * (1-t) * (1-t));
            oval(c, x-dx-size, y-dy-size, x-dx+size, y-dy+size*.35f, alpha(dust, opacity));
            if (i % 2 == 0) {
                float py = y - 4*t*(1-t)*(10+i)*force;
                line(c, x-dx, py, x-dx+3, py-1, 1.4f, alpha(dust, opacity*2));
            }
        }
    }

    private void drawTrackParticles(Canvas c, float x, float vehicleY, float roadY) {
        double dust = (race.seconds - race.lastLandingTime) * 2.6;
        if (!race.airborne && dust >= 0 && dust < 1) {
            for (int i = 0; i < 10; i++) {
                float dx = (float) dust * (12 + i * 3);
                float fromWheel = i % 2 == 0 ? -39 : 38;
                float y = roadY - (float) dust * (7 + i % 5 * 4);
                circle(c, x + fromWheel - dx, y, 2.5f + dx * 0.07f,
                    alpha(race.track.accent, (int) (125 * (1 - dust))));
            }
        }
        double spark = (race.seconds - race.lastCoinTime) * 3.7;
        if (spark >= 0 && spark < 1) {
            int glow = alpha(World.GOLD, (int) (232 * (1 - spark)));
            for (int i = 0; i < 5; i++) {
                double angle = i * 1.26;
                float dx = (float) (Math.cos(angle) * (5 + spark * 23));
                float dy = (float) (Math.sin(angle) * (5 + spark * 23));
                line(c, x + 49 + dx, vehicleY - 43 + dy, x + 49 + dx * 1.22f, vehicleY - 43 + dy * 1.22f, 2, glow);
            }
        }
    }

    private void drawTrickFeedback(Canvas c, float w, float top) {
        float x = w / 2;
        if (race.wheelDirection != 0) {
            int color = Math.abs(race.pitch) > 51 ? World.PINK : race.wheelDirection > 0 ? World.BLUE : World.PURPLE;
            fillRound(c, x - 96, top, x + 96, top + 39, 11, 0xe8202a46);
            int tenth = (int) (race.wheelSeconds * 10);
            String direction = race.wheelDirection > 0 ? "AVANT" : "ARRIÈRE";
            String measure = direction + "  ·  " + (int) Math.abs(race.pitch) + "°  ·  "
                + tenth / 10 + "," + tenth % 10 + " s";
            centerText(c, measure, x, top + 15, 11, color);
            centerText(c, "+" + race.wheelBonus() + " pièces", x, top + 32, 16, World.GOLD);
        } else if (race.lastWheelTime > race.lastTrickTime && race.seconds - race.lastWheelTime < 1.6) {
            fillRound(c, x - 101, top, x + 101, top + 34, 11, 0xe8202a46);
            String direction = race.lastWheelDirection > 0 ? "Avant" : "Arrière";
            centerText(c, direction + "  ·  +" + race.lastWheelBonus + " pièces", x, top + 22, 16, World.GOLD);
        } else if (race.seconds - race.lastTrickTime < 1.72) {
            fillRound(c, x - 109, top, x + 109, top + 42, 11, 0xe8202a46);
            String combo = race.streak > 1 ? "  ×" + race.streak : "";
            centerText(c, "FIGURE" + combo + "  +" + race.lastTrickBonus, x, top + 19, 17, World.GOLD);
            centerText(c, "TURBO", x, top + 34, 10, World.TEAL);
        } else if (race.boost > 0) {
            fillRound(c, x - 30, top, x + 30, top + 4, 2, 0xc2343b52);
            fillRound(c, x - 30, top, x - 30 + 60 * (float) race.boost / 2.65f, top + 4, 2, World.GOLD);
        }
    }

    private void drawRaceOutro(Canvas c, float w, float h, float x, float y, float top) {
        if (race.finished) {
            int[] confetti = {World.GOLD, World.TEAL, World.PINK, World.PURPLE};
            for (int i = 0; i < 36; i++) {
                float px = wrap(w / 2 + i * 53f + (i % 5 - 2) * 30 * outroProgress, w);
                float py = (i % 9) * 12 - 90 + outroProgress * (h + 60 + i % 4 * 13);
                line(c, px, py, px + 6, py + 4, 2.8f, confetti[i % confetti.length]);
            }
        } else {
            for (int i = 0; i < 16; i++) {
                float shift = outroProgress * (15 + i * 5);
                circle(c, x + shift * (i % 2 == 0 ? 1 : -1), y - shift * 0.42f, 3.2f,
                    alpha(i % 2 == 0 ? World.GOLD : World.PINK, (int) (230 * (1 - outroProgress))));
            }
        }
        float mid = w / 2;
        int accent = race.finished ? World.TEAL : World.PINK;
        fillRound(c, mid - 123, top, mid + 123, top + 42, 12, 0xea121d31);
        centerText(c, race.finished ? "ARRIVÉE !" : race.failure != null ? race.failure.failure : "RETOURNEMENT !", mid, top + 27, 23, accent);
    }

    private float ground(float base, double x) {
        return base - (float) race.track.ground(x);
    }

    private void scenery(Canvas c, float w, float h, float scroll) {
        if (trackIndex == 0) {
            gradient(c, w, h, 0xff10152f, 0xff303e66);
            float shift = scroll * 0.10f;
            for (int i = 0; i < 70; i++) {
                float sx = wrap(i * 83.3f - shift, w + 24) - 12;
                float sy = 24 + (i * 43 % 131) * Math.min(1, h / 250);
                circle(c, sx, sy, i % 11 == 0 ? 1.6f : 0.8f, i % 5 == 0 ? World.TEAL : 0xff8894b8);
            }
            float planet = w * 0.7f - shift * 0.24f;
            float cy = h * 0.34f;
            finish(c, halo, planet-87, cy-87, planet+87, cy+87, 0);
            circle(c, planet, cy, 49, 0xffbeacee);
            finish(c, dome, planet-49, cy-49, planet+49, cy+49, 49);
            outline(c, planet, cy, 49, 0x75fff0ff);
            c.save();
            c.rotate(-17, planet, h * 0.34f);
            for (int ring = 0; ring < 3; ring++) {
                float extent = 79 - ring * 6;
                rect.set(planet-extent, cy-12+ring, planet+extent, cy+12-ring);
                brush.setStyle(Paint.Style.STROKE);
                brush.setStrokeWidth(ring == 1 ? 4 : 1);
                brush.setColor(ring == 1 ? 0xbaffd59f : 0x99ffeddf);
                c.drawArc(rect, -42, 264, false, brush);
                brush.setStyle(Paint.Style.FILL);
            }
            c.restore();
            for (int i = 0; i < 4; i++) circle(c, planet - 13 + i * 7, h * 0.34f - 22 + i * 6, 3 + i, 0xffa693d4);
            mountains(c, w, h, scroll, 0xff222d4e, 83, 0.22f);
            for (int x = -160; x < w + 160; x += 180) {
                float offset = x - wrap(scroll * 0.38f, 180);
                float y = h * 0.79f;
                box(c, offset, y - 43, offset + 116, y + 20, 0xff27344f);
                box(c, offset + 10, y - 50, offset + 97, y - 42, 0xff475270);
                box(c, offset + 88, y - 71, offset + 91, y - 43, 0xff637397);
                circle(c, offset + 89, y - 72, 2.7f, World.PINK);
                for (int k = 0; k < 4; k++) {
                    box(c, offset + 12 + k * 23, y - 30, offset + 27 + k * 23, y - 25, 0xff66b9c3);
                }
            }
        } else if (trackIndex == 1) {
            gradient(c, w, h, 0xff49345c, 0xffdf8f83);
            circle(c, w * 0.71f - scroll * 0.02f, h * 0.30f, 39, 0xffffc98c);
            mountains(c, w, h, scroll, 0xff67517c, 110, 0.15f);
            mountains(c, w, h, scroll, 0xff433855, 67, 0.36f);
            for (int x = -170; x < w + 170; x += 210) {
                float bx = x - wrap(scroll * 0.45f, 210);
                volcanoes(c, w, h, scroll);
        float y = h * 0.76f;
                box(c, bx, y - 70, bx + 65, y + 20, 0xff3c2c48);
                for (int j = 0; j < 3; j++) {
                    float d = j * 16;
                    line(c, bx - 12 + j * 8, y - 47 - d, bx + 77 - j * 8, y - 47 - d, 4, 0xfff0a08c);
                }
            }
        } else if (trackIndex == 2) {
            gradient(c, w, h, 0xff152547, 0xff4a4b81);
            circle(c, w * 0.68f - scroll * 0.035f, h * 0.30f, 39, 0xffffab9b);
            float shift = wrap(scroll * 0.23f, 420);
            for (int i = -10; i < w / 42 + 12; i++) {
                float x = i * 42 - shift;
                int seed = (i % 10 + 10) % 10;
                float top = h * 0.72f - (43 + seed * 31 % 94);
                box(c, x, top, x + 34, h, seed % 2 == 0 ? 0xff293a59 : 0xff324263);
                for (int k = 0; k < 3; k++) {
                    box(c, x + 7, top + 8 + k * 12, x + 26, top + 11 + k * 12,
                        seed % 2 == 0 ? 0xffdca2a4 : 0xff91b7e5);
                }
            }
        } else if (trackIndex == 3) {
            canyon(c, w, h, scroll);
        } else if (trackIndex == 4) {
            glacier(c, w, h, scroll);
        } else if (trackIndex == World.CALDERA) {
            gradient(c, w, h, 0xff231335, 0xffff682d);
            float sun = w*.74f;
            finish(c, glow, sun-110, h*.35f-110, sun+110, h*.35f+110, 0);
            circle(c, sun, h*.35f, 43, 0xffffcc83);
            mountains(c, w, h, scroll, 0xff9b414c, 134, .10f);
            volcanoes(c, w, h, scroll);
            mountains(c, w, h, scroll, 0xff3d2339, 44, .48f);
        } else {
            foundry(c, w, h, scroll);
        }
    }

    private void canyon(Canvas c, float w, float h, float scroll) {
        gradient(c, w, h, 0xff613f65, 0xffffb279);
        circle(c, w * 0.73f, h * 0.33f, 43, 0xffffdd9d);
        mountains(c, w, h, scroll, 0xffac6460, 94, 0.14f);
        volcanoes(c, w, h, scroll);
        float y = h * 0.76f;
        for (int i = -1; i < w / 184 + 2; i++) {
            float x = i * 184 - wrap(scroll * 0.34f, 184);
            polygon(c, 0xff884e55, x-10,y+38, x+10,y-35, x+44,y-48, x+47,y-79,
                x+108,y-79, x+119,y-53, x+143,y-37, x+167,y+35);
            line(c, x + 12, y - 28, x + 145, y - 28, 3.5f, 0xffb17367);
            line(c, x + 30, y - 46, x + 124, y - 46, 2.5f, 0xffb17367);
        }
    }

    private void glacier(Canvas c, float w, float h, float scroll) {
        gradient(c, w, h, 0xff172c55, 0xff5d92ab);
        path.reset();
        path.moveTo(0, h * 0.29f);
        path.cubicTo(w * 0.25f, h * 0.07f, w * 0.45f, h * 0.46f, w, h * 0.18f);
        brush.setStrokeWidth(18);
        brush.setStyle(Paint.Style.STROKE);
        brush.setColor(0x484cf2be);
        c.drawPath(path, brush);
        brush.setStyle(Paint.Style.FILL);
        mountains(c, w, h, scroll, 0xff638eaa, 115, 0.15f);
        float y = h * 0.79f;
        for (int i = -1; i < w / 150 + 2; i++) {
            float x = i * 150 - wrap(scroll * 0.38f, 150);
            polygon(c, 0xff3c6b94, x-5,y+20, x+24,y-55, x+51,y-89, x+80,y-60, x+112,y+14);
            polygon(c, 0xffa4cfe4, x+24,y-55, x+51,y-89, x+80,y-60, x+61,y-63, x+55,y-46, x+42,y-57);
            polygon(c, 0xff5ca0b7, x+103,y+16, x+111,y-40, x+130,y-52, x+139,y+16);
        }
    }

    private final Shader glow = new RadialGradient(.5f, .5f, .5f, 0xcaff8c2c, 0x00ff3021, Shader.TileMode.CLAMP);

    private void volcanoes(Canvas c, float w, float h, float scroll) {
        double clock = mode == RACE && race != null ? race.seconds : 1.4;
        // A pair repeats as a unit so the cones keep their identity when scrolling back.
        float shift = wrap(scroll*.24f, 708);
        for (int j=-1; j<=w/354+3; j++) {
            float x = 164 + j*354 - shift;
            if (x < -230 || x > w+230) continue;
            boolean hot = (j&1) == 0;
            float y = h * (hot ? .39f : .48f);
            float base = h*.89f;
            polygon(c, 0xff542638, x-218,base, x-90,y+67, x-55,y+44, x-23,y, x+23,y,
                x+66,y+52, x+106,y+77, x+211,base);
            polygon(c, 0xff82323e, x-23,y, x-90,y+67, x-171,base, x-53,y+86, x-7,y);
            polygon(c, 0xff321e35, x+13,y, x+23,y, x+66,y+52, x+106,y+77, x+211,base, x+81,base);
            if (!hot) {
                oval(c,x-23,y-4,x+23,y+5,0xff2e1d32);
                continue;
            }
            for (int k=0; k<3; k++) {
                float dx = (k-1)*42;
                line(c,x+dx*.32f,y,x+dx,y+54,4,0xffe94c24);
                line(c,x+dx,y+54,x+dx*1.65f-17,y+86,3,0xffff8530);
            }
            float pulse = (float)Math.max(0, Math.sin(clock*1.17));
            for (int k=0; k<7; k++) {
                float t = wrap((float)clock*.24f + k*.153f,1);
                circle(c,x+58*t*t,y-113*t,8+27*t,alpha(0xff402235,(int)(130*(1-t))));
            }
            finish(c,glow,x-72,y-65,x+72,y+65,0);
            oval(c,x-24,y-5,x+24,y+6,0xffffb343);
            if (pulse > 0) fire(c,x,y,86*pulse,(float)clock);
        }
    }

    private void jet(Canvas c, float x, float y, int i) {
        float height = (float)race.flame(i);
        boolean warning = height < 8 && race.openingAt(i,.7) < .5;
        float time = (float)race.seconds;
        int color = warning || height > 8 ? 0xffff6529 : World.TEAL;
        polygon(c,0xff713442,x-48,y+21,x-18,y-5,x+18,y-5,x+48,y+21);
        oval(c,x-23,y-6,x+23,y+4,INK);
        line(c,x-20,y,x+20,y,4,color);
        for (int k=-1; k<=1; k+=2) {
            line(c,x+37*k,y,x+37*k,y-21,3,STEEL);
            circle(c,x+37*k,y-22,4,color);
        }
        if (warning) {
            for (int k=0; k<14; k++) {
                float t = wrap(time*1.7f+k*.137f,1);
                circle(c,x+(k%5-2)*7,y-42*t,2*(1-t),World.GOLD);
            }
        }
        if (height > 0) fire(c,x,y,height,time);
    }

    private void fire(Canvas c, float x, float y, float height, float time) {
        finish(c,glow,x-64,y-height-25,x+64,y+30,0);
        for (int j=-2; j<=2; j++) {
            float px = x+j*6;
            float top = y-height*(1-.18f*Math.abs(j));
            float sway = (float)Math.sin(time*15+j)*9;
            polygon(c,0xebff4713,px-9,y,px+sway-6,top+height*.36f,px+sway*1.6f,top,px+9,y);
            polygon(c,0xffffb720,px-6,y,px+sway,top+height*.19f,px+6,y);
        }
        polygon(c,0xfffff0ac,x-10,y,x,y-height*.65f,x+12,y);
        for (int k=0;k<14;k++) {
            float t=wrap(time*1.4f+k*.173f,1);
            circle(c,x+(k%2==0?1:-1)*t*(19+k*2),y-height*(.5f+2.6f*t*(1-t)),
                1.5f+k%3,k%2==0?World.GOLD:0xffff6125);
        }
    }

    private void foundry(Canvas c, float w, float h, float scroll) {
        gradient(c, w, h, 0xff302336, 0xffa34946);
        circle(c, w * 0.76f, h * 0.37f, 54, 0xffc75444);
        mountains(c, w, h, scroll, 0xff4f3546, 105, 0.20f);
        volcanoes(c, w, h, scroll);
        float y = h * 0.81f;
        for (int i = -1; i < w / 178 + 2; i++) {
            float x = i * 178 - wrap(scroll * 0.38f, 178);
            box(c, x, y - 38, x + 139, y + 24, 0xff432f40);
            box(c, x + 22, y - 74, x + 36, y - 35, 0xff583945);
            box(c, x + 43, y - 59, x + 51, y - 35, 0xff583945);
            line(c, x + 81, y - 71, x + 81, y - 38, 5, 0xff624252);
            line(c, x + 65, y - 71, x + 124, y - 71, 5, 0xff624252);
            for (int j = 0; j < 5; j++) {
                circle(c, x + 23 + j * 7, y - 79 - j * 4, 5 + j * 2, 0x66322338);
                box(c, x + 9 + j * 24, y - 25, x + 25 + j * 24, y - 20, 0xfff78b55);
            }
        }
    }

    private void mountains(Canvas c, float w, float h, float scroll, int tint, int rise, float factor) {
        path.reset();
        path.moveTo(0, h);
        for (int i = 0; i < w / 40 + 12; i++) {
            float x = i * 40 - wrap(scroll * factor, 360);
            int seed = (i % 9 + 9) % 9;
            path.lineTo(x, h * 0.82f - seed * 51 % rise);
        }
        path.lineTo(w, h);
        path.close();
        brush.setColor(tint);
        c.drawPath(path, brush);
    }

    // Unit-space shaders are shared by all paint colours and all frames.
    private final Shader enamel = new LinearGradient(0, 0, 1, 0,
        new int[]{0x91101a38, 0x37ffffff, 0x00ffffff, 0x15101a38, 0x99101a38, 0x2ad8ffff},
        new float[]{0, .14f, .35f, .59f, .92f, 1}, Shader.TileMode.CLAMP);
    private final Shader lacquer = new LinearGradient(0, 0, 0, 1,
        new int[]{0xbaffffff, 0x15ffffff, 0x55ffffff, 0x20132140, 0x00132140, 0xb508102a},
        new float[]{0, .17f, .38f, .4f, .56f, 1}, Shader.TileMode.CLAMP);
    private final Shader dome = new RadialGradient(.28f, .12f, .94f,
        new int[]{0x9bffffff, 0x00ffffff, 0x90101a38, 0xde101a38},
        new float[]{0, .38f, .86f, 1}, Shader.TileMode.CLAMP);
    private final Shader halo = new RadialGradient(.5f, .5f, .5f, 0x9bb7ffff, 0x00a0dfff, Shader.TileMode.CLAMP);
    private final Shader haze = new LinearGradient(0, 0, 0, 1, 0x00102346, 0x77bcd9ff, Shader.TileMode.CLAMP);

    private void finish(Canvas c, Shader shader, float l, float t, float r, float b, float radius) {
        c.save();
        c.translate(l, t);
        c.scale(r - l, b - t);
        brush.setColor(World.WHITE);
        brush.setShader(shader);
        c.drawRoundRect(0, 0, 1, 1, radius / (r - l), radius / (b - t), brush);
        brush.setShader(null);
        c.restore();
    }

    private void shell(Canvas c, float l, float t, float r, float b, float radius, int color) {
        fillRound(c, l, t, r, b, radius, color);
        finish(c, enamel, l, t, r, b, radius);
        line(c, l + radius, t + .8f, r - radius, t + .8f, 1.1f, 0x77ffffff);
    }

    private void drawPilot(Canvas c, double seconds) {
        int base = outfit.color;
        int shade = mix(base, INK, 0.37f);
        int trim = mix(base, World.WHITE, 0.43f);
        if (outfit.top == 3) {
            float flutter = (float) Math.sin(seconds * 3.14) * 7;
            polygon(c, shade, -19,-77, 20,-77, 39+flutter,-14, 14,-20, -35+flutter,-11);
            line(c, 21, -64, 34 + flutter, -18, 2, trim);
        }
        drawBoots(c, -21, shade, trim);
        drawBoots(c, 2, shade, trim);
        float sway = (float) Math.sin(seconds * 2.09) * 8;
        drawArm(c, -24, 8 + sway, shade, trim);
        drawArm(c, 24, -8 + sway, shade, trim);
        shell(c, -20, -76, 20, -33, 6, base);
        oval(c, -18, -76, 18, -66, 0x66101a38);
        for (int side = -1; side <= 1; side += 2) {
            float u = side * 16;
            line(c, u, -66, u, -48, 2.4f, 0x63081529);
            circle(c, u, -64, 1.2f, 0xffc7d7e5);
            circle(c, u, -49, 1.2f, 0xffc7d7e5);
        }
        box(c, -20, -41, 20, -36, shade);
        shell(c, -6, -42, 6, -35, 2, trim);
        switch (outfit.top) {
            case 2:
                polygon(c, shade, -20,-74, -7,-74, 14,-54, 6,-45);
                line(c, 17, -74, -7, -53, 5, trim);
                break;
            case 3:
                circle(c, -14, -69, 3.6f, World.GOLD);
                circle(c, 14, -69, 3.6f, World.GOLD);
                polygon(c, World.WHITE, 3,-69, -8,-55, -1,-55, -4,-45, 9,-60, 2,-60);
                break;
            case 4:
                line(c, 0, -75, 0, -45, 2.4f, shade);
                box(c, -15, -59, -6, -52, trim);
                box(c, 6, -59, 15, -52, trim);
                break;
            case 5:
                polygon(c, trim, -15,-69, 15,-69, 16,-56, 8,-47, -8,-47, -16,-56);
                polygon(c, shade, -9,-65, 9,-65, 7,-56, 0,-52, -7,-56);
                break;
            case 6:
                line(c, -12, -74, -8, -43, 5, shade);
                line(c, 12, -74, 8, -43, 5, shade);
                box(c, -10, -60, 10, -54, trim);
                break;
            case 7:
                polygon(c, shade, -17,-72, 17,-72, 13,-47, -13,-47);
                box(c, -9, -64, 9, -53, 0xff28425c);
                line(c, -6, -58, -2, -58, 2, World.TEAL);
                line(c, 1, -60, 6, -60, 2, World.GOLD);
                break;
            default:
                shell(c, -10, -66, 10, -48, 4, shade);
                circle(c, -3, -58, 2.5f, World.TEAL);
                line(c, 2, -57, 6, -57, 2.5f, World.WHITE);
                break;
        }
        line(c, -16, -45, -9, -45, 1.5f, trim);
        line(c, 9, -45, 16, -45, 1.5f, trim);
        drawHead(c, 0, -96 + (float) Math.sin(seconds * 2.09) * 1.4f, 1, seconds, sway * 0.52f);
    }

    private void drawArm(Canvas c, float x, float angle, int shade, int trim) {
        c.save();
        c.translate(x, -70);
        c.rotate(angle);
        shell(c, -6, -4, 6, 32, 5, shade);
        shell(c, -8, -4, 8, 8, 5, outfit.color);
        line(c, -5, 5, 5, 5, 1.5f, trim);
        shell(c, -5, 19, 5, 23, 2, trim);
        line(c, -3, 0, -3, 8, 1.3f, trim);
        circle(c, 0, 31, 5.7f, SKIN);
        line(c, 1, 29, 1, 33, 1, 0xc664483c);
        c.restore();
    }

    private void drawBoots(Canvas c, float x, int shade, int trim) {
        shell(c, x, -37, x + 19, -4, 4, shade);
        shell(c, x - 1, -10, x + 20, 0, 3, INK);
        line(c, x + 2, -2, x + 17, -2, 1.4f, 0xff7085a8);
        line(c, x + 3, -8, x + 14, -8, 1.2f, trim);
        switch (outfit.bottom) {
            case 2:
                for (int i = 0; i < 3; i++) line(c, x + 2, -28 + i * 6, x + 17, -32 + i * 6, 3, trim);
                break;
            case 3:
                shell(c, x + 2, -31, x + 14, -20, 2, trim);
                line(c, x + 4, -26, x + 12, -26, 2, shade);
                break;
            case 4:
                polygon(c, World.GOLD, x+12,-33, x+3,-21, x+9,-21, x+6,-13, x+16,-25, x+10,-25);
                break;
            case 5:
                polygon(c, trim, x+2,-30, x+17,-30, x+15,-12, x+5,-12);
                box(c, x + 6, -23, x + 13, -20, shade);
                break;
            case 6:
                box(c, x + 2, -31, x + 17, -26, trim);
                line(c, x + 3, -7, x + 15, -7, 2, World.GOLD);
                break;
            default:
                box(c, x + 3, -15, x + 16, -12, trim);
                break;
        }
    }

    private void drawHead(Canvas c, float x, float y, float scale, double seconds, float lean) {
        c.save();
        c.translate(x, y);
        c.rotate(lean);
        c.scale(scale, scale);
        float blink = seconds % 3.8 > 3.62 ? 0.22f : 1;
        int color = outfit.color;
        int dark = mix(color, INK, 0.45f);
        int light = mix(color, World.WHITE, 0.54f);
        oval(c, -15, 15, 15, 22, 0x85101a38);
        switch (outfit.helmet) {
            case 2:
                shell(c, -21, -20, 21, 20, 9, color);
                line(c, 15, 2, 28, 8, 5, dark);
                line(c, 15, 2, 25, 16, 4, color);
                shell(c, -16, -8, 16, 5, 4, INK);
                shell(c, -13, -6, 13, 2, 3, SKIN);
                oval(c, -7.65f, -2 - blink * 1.65f, -4.35f, -2 + blink * 1.65f, INK);
                oval(c, 4.35f, -2 - blink * 1.65f, 7.65f, -2 + blink * 1.65f, INK);
                line(c, -11, 12, 11, 12, 2, dark);
                break;
            case 3:
                polygon(c, color, -23,-20, -8,-16, 8,-16, 22,-23, 20,8, 11,20, -11,20, -20,8);
                c.save();
                c.clipPath(path);
                finish(c, dome, -24, -23, 24, 22, 0);
                c.restore();
                polygon(c, dark, -20,-7, -8,-3, 0,-1, 10,-4, 20,-9, 17,8, -17,8);
                line(c, -12, -1, -3, 2, 3, World.WHITE);
                line(c, 3, 2, 12, -1, 3, World.WHITE);
                break;
            case 4:
                circle(c, 0, -2, 24, dark);
                circle(c, 0, -4, 20, light);
                finish(c, dome, -20, -24, 20, 16, 20);
                circle(c, 0, -3, 16, 0xff293a57);
                shell(c, -9, -9, 9, 10, 4, SKIN);
                oval(c, -5.6f, -1 - blink * 1.6f, -2.4f, -1 + blink * 1.6f, INK);
                oval(c, 2.4f, -1 - blink * 1.6f, 5.6f, -1 + blink * 1.6f, INK);
                line(c, -15, -7, -9, -14, 2.5f, World.WHITE);
                box(c, -12, 13, 12, 19, color);
                break;
            case 5:
                polygon(c, color, -22,-14, -14,-23, 13,-23, 22,-13, 21,13, 12,21, -12,21, -22,10);
                c.save();
                c.clipPath(path);
                finish(c, dome, -24, -23, 24, 22, 0);
                c.restore();
                polygon(c, dark, -16,-7, 16,-7, 12,6, -12,6);
                line(c, -11, -2, 11, -2, 3.8f, World.TEAL);
                box(c, -10, 10, -7, 14, light);
                box(c, 7, 10, 10, 14, light);
                break;
            case 6:
                shell(c, -19, -16, 19, 19, 6, SKIN);
                polygon(c, dark, -21,-10, -19,-23, -8,-18, 2,-25, 18,-19, 21,-10);
                box(c, -21, -12, 21, -5, color);
                line(c, 16, -8, 28, -2, 3.5f, color);
                oval(c, -7.7f, -1.7f * blink, -4.3f, 1.7f * blink, INK);
                oval(c, 4.3f, -1.7f * blink, 7.7f, 1.7f * blink, INK);
                line(c, -4, 9, 4, 9, 1.8f, dark);
                break;
            case 7:
                shell(c, -19, -17, 19, 18, 4, color);
                line(c, -12, -17, -18, -27, 2.5f, light);
                line(c, 13, -17, 11, -25, 2.5f, light);
                circle(c, -18, -27, 3.2f, World.GOLD);
                circle(c, 11, -25, 2.4f, World.TEAL);
                shell(c, -15, -9, 15, 3, 3, dark);
                oval(c, -9.7f, -3 - 2.7f * blink, -4.3f, -3 + 2.7f * blink, World.TEAL);
                oval(c, 4.3f, -3 - 2.7f * blink, 9.7f, -3 + 2.7f * blink, World.TEAL);
                box(c, -8, 9, 8, 12, light);
                break;
            case 8:
                polygon(c, color, -23,3, -19,-15, -5,-23, 16,-20, 23,-9, 23,8, 14,20, -14,20);
                c.save();
                c.clipPath(path);
                finish(c, dome, -24, -23, 24, 22, 0);
                c.restore();
                polygon(c, 0xff2a4867, -18,-2, -14,-13, 1,-18, 16,-15, 19,-7, 14,4, -15,4);
                line(c, -13, -6, -4, -13, 2.4f, World.WHITE);
                line(c, -8, 12, 12, 12, 2.3f, light);
                circle(c, -19, 8, 3.3f, World.GOLD);
                break;
            default:
                shell(c, -11, -24, 11, -12, 3, dark);
                shell(c, -20, -19, 20, 19, 9, color);
                shell(c, -19, 4, 19, 19, 7, dark);
                line(c, -11, -16, 4, -16, 2, light);
                line(c, -4, -19, -4, -10, 4, dark);
                line(c, 2, -19, 2, -10, 2, dark);
                shell(c, -18, -11, 18, 9, 6, INK);
                shell(c, -15, -8, 15, 6, 4, 0xff129ebf);
                finish(c, lacquer, -15, -8, 15, 6, 4);
                for (int vent = -6; vent <= 6; vent += 4) line(c, vent, 12, vent, 16, 2, INK);
                circle(c, -19, -1, 4, dark);
                circle(c, -19, -1, 2, light);
                float reflection = (float) Math.sin(seconds * 3.2) * 4;
                line(c, -6 + reflection, 1, 1 + reflection, -4, 2, World.WHITE);
                line(c, 5 + reflection, -2, 8 + reflection, -4, 1.1f, 0xadffffff);
                circle(c, 21, -1, 4, light);
                break;
        }
        c.restore();
    }

    private void drawCar(Canvas c, float x, float y, float rotation, int integrity, double seconds) {
        c.save();
        c.translate(x, y);
        int color = mix(vehicle.color, STEEL, (100 - integrity) * 0.003f);
        int shadow = mix(color, INK, 0.42f);
        int bright = mix(color, World.WHITE, 0.51f);
        float radius = wheelRadius();
        float wheelY = -radius;
        World.Chassis chassis = World.CARS[vehicle.chassis];
        int body = chassis.body;

        boolean racing = mode == RACE;
        if (!racing) oval(c, -64, -5, 65, 4, 0x58101528);
        double landingAge = racing ? race.seconds - race.lastLandingTime : 10;
        float suspension = integrity == 0 ? 0 : (float) Math.sin(seconds * (racing ? 37 : 8)) * (driving ? 1.16f : 0.48f);
        if (landingAge >= 0 && landingAge < 0.6) {
            suspension += (float) (Math.sin(landingAge * 26) * Math.exp(-landingAge * 6 * vehicle.setup.damping)) * (3f + 7f * (float) race.landingImpact);
        }
        for (int mount = -40; mount <= 40; mount += 80) {
            line(c, mount, -33 + suspension, mount + 3, wheelY, 5, 0xff8192ad);
            for (int i = 0; i < 3; i++) {
                float ySpring = -29 + suspension * (3 - i) / 3 + 4 * i;
                box(c, mount - 4, ySpring, mount + 5, ySpring + 2, World.GOLD);
            }
        }
        c.save();
        c.translate(0, suspension);
        fillRound(c, -55, -23, 54, -13, 4, 0xff25314a);
        polygon(c, shadow, CHASSIS_SILHOUETTES[body]);
        c.save();
        path.reset();
        float[] silhouette = CHASSIS_SILHOUETTES[body];
        path.moveTo(silhouette[0], silhouette[1]);
        for (int i = 2; i < silhouette.length; i += 2) path.lineTo(silhouette[i], silhouette[i + 1]);
        path.close();
        c.clipPath(path);
        box(c, -70, -54, 71, -26, color);
        finish(c, lacquer, -70, -44, 71, -15, 0);
        polygon(c, 0x65ffffff, -36,-44, -26,-44, -8,-20, -18,-20);
        polygon(c, 0x40102038, -19,-40, 20,-40, 14,-19, -13,-19);
        line(c, -31, -23, 31, -23, 1, 0x96ffffff);
        for (int side = -1; side <= 1; side += 2) {
            circle(c, side * 39, -15, radius + 3, INK);
            outline(c, side * 39, -15, radius + 4, bright);
            circle(c, side * 15, -34, 1.2f, 0xffdeefff);
        }
        box(c, -70, -42, 71, -40, bright);
        box(c, -69, -21, 70, -17, 0xff293348);
        polygon(c, bright, 21,-43, 36,-43, 53,-18, 47,-18);
        for (int j = 0; j < 3; j++) {
            line(c, -54 + j * 6, -33, -50 + j * 6, -26, 2.5f, 0xff293348);
        }
        circle(c, 1, -29, 8, 0xff25314a);
        circle(c, 1, -29, 5.2f, bright);
        centerText(c, Integer.toString(vehicle.chassis + 1), 1, -26, 7, INK);
        line(c, 18, -29, 31, -29, 2, bright);
        c.restore();

        if (body == 1 || body == 3 || body == 5 || body == 7) {
            line(c, -52, -45, -49, -32, 3, STEEL);
            fillRound(c, -66, -49, -37, -44, 2, bright);
        }
        if (body == 2 || body == 4 || body == 6) {
            fillRound(c, -62, -49, -32, -40, 2, STEEL);
            line(c, -61, -49, -33, -49, 2, bright);
            line(c, 48, -32, 63, -32, 3, bright);
        }
        int engineAccent = vehicle.motor == 3 ? World.TEAL : vehicle.motor >= 2 ? World.PINK : World.GOLD;
        shell(c, -37, -47, -18, -37, 3, STEEL);
        line(c, -26, -48, -18, -58, 3, INK);
        line(c, -18, -58, 1, -58, 3, INK);
        line(c, -18, -59, 1, -59, 1, bright);
        for (int i = 0; i < 2 + vehicle.motor; i++) {
            box(c, -35 + i * 2.5f, -49, -34 + i * 2.5f, -43, engineAccent);
        }
        for (int i = -10; i <= 30; i += 10) box(c, i, -45, i + 5, -42, bright);

        line(c, -10, -38, -15, -52, 4, 0xff8b9bb9);
        fillRound(c, -6, -51, 11, -40, 3, outfit.color);
        float driverLean = (float) Math.sin(seconds * 5) * 2.8f;
        if (racing) driverLean += (float) (-race.pitch * 0.21 + (braking ? 8 : driving ? -4 : 0));
        drawHead(c, 2 + driverLean * 0.14f, -55, 0.63f, seconds, driverLean);
        line(c, 9, -43, 16, -46 + driverLean * 0.11f, 2.3f, outfit.color);
        circle(c, 16, -46 + driverLean * 0.11f, 1.7f, SKIN);
        polygon(c, 0xff5d92ad, 19,-43, 25,-55, 37,-52, 34,-43);
        polygon(c, 0x91ceffff, 26,-54, 30,-53, 26,-43, 21,-43);
        line(c, 25, -54, 34, -51, 2, 0xffc1edf9);
        fillRound(c, 52, -31, 65, -24, 2.3f, 0xffedf5ff);
        box(c, 56, -28, 64, -26, World.GOLD);
        finish(c, halo, 43, -45, 80, -9, 0);
        if (braking && integrity != 0) oval(c, -72, -35, -53, -24, 0xaaff557b);
        fillRound(c, -65, -31, -57, -26, 2, braking ? 0xffff5977 : World.PINK);
        if (driving && integrity != 0) {
            float pulse = (float) (0.5 + 0.5 * Math.sin(seconds * 47));
            oval(c, 59, -35, 75 + pulse * 4, -22, 0x67ffe0a2);
            polygon(c, 0x43fce8af, 65,-29, 95+12*pulse,-23, 65,-25);
        }
        fillRound(c, 55, -23, 68, -19, 2, 0xff687c97);
        fillRound(c, -65, -22, -54, -18, 2, 0xff687c97);
        drawTrim(c, chassis.trim, bright);
        for (int i = 0; i < 3; i++) circle(c, 49 + i * 4, -30 + i * 1.2f, 0.8f, bright);
        c.restore();
        wheel(c, -39, wheelY, rotation, radius);
        wheel(c, 40, wheelY, rotation, radius);
        if (integrity < 100) drawDamage(c, integrity, seconds);
        c.restore();
    }

    private void drawTrim(Canvas c, World.Trim trim, int bright) {
        switch (trim) {
            case RALLY:
                fillRound(c, 46, -47, 61, -33, 3, STEEL);
                circle(c, 50, -42, 3.5f, World.GOLD);
                circle(c, 57, -42, 3.5f, World.WHITE);
                line(c, 49, -19, 66, -17, 3.8f, bright);
                break;
            case SOLAR:
                polygon(c, 0xff3d6c9e, -62,-59, -31,-62, -23,-53, -56,-50);
                line(c, -48, -57, -43, -52, 1.5f, World.TEAL);
                line(c, -38, -59, -33, -54, 1.5f, World.TEAL);
                break;
            case EXPLORER:
                circle(c, -48, -49, 11, STEEL);
                outline(c, -48, -49, 7, bright);
                circle(c, -48, -49, 3, World.WHITE);
                break;
            case UTILITY:
                fillRound(c, -63, -61, -37, -37, 3, STEEL);
                box(c, -62, -59, -38, -55, bright);
                line(c, -53, -56, -53, -39, 3, 0xffaeb7bd);
                break;
            case ORBITAL:
                fillRound(c, -65, -38, -49, -25, 4, 0xff64758f);
                oval(c, -67, -35, -59, -28, World.TEAL);
                line(c, -57, -50, -60, -64, 2, bright);
                circle(c, -60, -64, 2.2f, World.TEAL);
                break;
            case RESCUE:
                fillRound(c, 17, -57, 34, -52, 2, 0xff182f49);
                box(c, 18, -60, 24, -55, World.PINK);
                box(c, 28, -60, 34, -55, World.TEAL);
                box(c, 19, -34, 30, -30, World.WHITE);
                box(c, 23, -38, 27, -26, World.WHITE);
                break;
            case RUNNER:
                polygon(c, bright, 43,-25, 69,-22, 73,-16, 49,-17);
                line(c, -58, -56, -40, -56, 4, World.TEAL);
                break;
            case ICE:
                polygon(c, 0xffbbddec, 52,-33, 72,-28, 67,-20, 44,-20);
                line(c, 58, -29, 53, -22, 2, 0xff45617e);
                line(c, 65, -29, 61, -22, 2, 0xff45617e);
                break;
            default:
                break;
        }
    }

    private void drawDamage(Canvas c, int integrity, double seconds) {
        line(c, 49, -37, 44, -30, 2, INK);
        line(c, 44, -30, 48, -27, 1.5f, INK);
        if (integrity >= 70) return;
        line(c, -24, -42, -15, -33, 2, INK);
        line(c, -15, -33, -19, -23, 2, INK);
        line(c, -16, -31, -7, -27, 1.6f, INK);
        if (integrity >= 40) return;
        for (int i = 0; i < 6; i++) {
            double progress = (seconds * 0.65 + i / 6.0) % 1;
            float x = -26 - (float) progress * 24;
            float y = -53 - (float) progress * 34;
            circle(c, x, y, 4 + (float) progress * 8, alpha(0xff9d9bab, (int) (125 * (1 - progress))));
        }
        if (integrity == 0) {
            polygon(c, World.PINK, 52,-40, 43,-48, 55,-45, 62,-57, 62,-45, 70,-42, 61,-30);
            circle(c, 54, -41, 3, World.GOLD);
        }
    }

    private float wheelRadius() {
        switch (vehicle.wheels) {
            case 1: return 16;
            case 2: return 13;
            case 3: return 15;
            case 4: return 16;
            default: return 14;
        }
    }

    private void wheel(Canvas c, float x, float y, float rotation, float radius) {
        circle(c, x, y, radius + 1, INK);
        outline(c, x, y, radius - 1, 0xff57657f);
        int rim = vehicle.wheels == 2 ? World.TEAL : vehicle.wheels == 3 ? World.BLUE : STEEL;
        circle(c, x, y, radius - 4, rim);
        outline(c, x, y, radius - 4, 0xffb6cee0);
        circle(c, x, y, radius - 6, 0xff131c33);
        outline(c, x, y, radius - 7, vehicle.color);
        c.save();
        c.rotate(rotation, x, y);
        for (int i = 0; i < 6; i++) {
            line(c, x, y, x + radius - 6, y, 1.6f, 0xffc3d0e4);
            line(c, x + radius - 1, y - 2, x + radius, y + 1, 1.3f, 0xff7989a8);
            circle(c, x + 4.5f, y, .9f, 0xff778398);
            if (vehicle.wheels == 1 || vehicle.wheels == 3 || vehicle.wheels == 4) {
                line(c, x + radius - 2, y - 2, x + radius + 0.5f, y + 2, 2, 0xff6a7998);
            }
            c.rotate(60, x, y);
        }
        c.restore();
        finish(c, dome, x-radius, y-radius, x+radius, y+radius, radius);
        circle(c, x, y, 3.2f, 0xffe6edf9);
        circle(c, x, y, 1.7f, STEEL);
    }

    private void coin(Canvas c, float x, float y) {
        circle(c, x, y, 15, 0x30ffd365);
        circle(c, x, y + 1, 10, 0xffa56c28);
        circle(c, x, y, 9, World.GOLD);
        finish(c, lacquer, x-9, y-9, x+9, y+9, 9);
        line(c, x-6, y-5, x-3, y-7, 1.5f, World.WHITE);
        outline(c, x, y, 6.4f, 0xffde9d38);
        box(c, x - 1.6f, y - 4, x + 1.6f, y + 4, 0xfffff2b1);
    }

    private void gradient(Canvas c, float w, float h, int top, int bottom) {
        brush.setShader(new LinearGradient(0, 0, 0, h, top, bottom, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, brush);
        brush.setShader(null);
    }

    private void polygon(Canvas c, int color, float... vertices) {
        path.reset();
        path.moveTo(vertices[0], vertices[1]);
        for (int i = 2; i < vertices.length; i += 2) path.lineTo(vertices[i], vertices[i + 1]);
        path.close();
        brush.setColor(color);
        c.drawPath(path, brush);
    }

    private void box(Canvas c, float x, float y, float r, float b, int color) {
        brush.setColor(color);
        c.drawRect(x, y, r, b, brush);
    }

    private void fillRound(Canvas c, float x, float y, float r, float b, float radius, int color) {
        brush.setColor(color);
        c.drawRoundRect(x, y, r, b, radius, radius, brush);
    }

    private void circle(Canvas c, float x, float y, float radius, int color) {
        brush.setColor(color);
        c.drawCircle(x, y, radius, brush);
    }

    private void oval(Canvas c, float x, float y, float r, float b, int color) {
        brush.setColor(color);
        c.drawOval(x, y, r, b, brush);
    }

    private void outline(Canvas c, float x, float y, float r, int color) {
        brush.setStrokeWidth(1.5f);
        brush.setStyle(Paint.Style.STROKE);
        circle(c, x, y, r, color);
        brush.setStyle(Paint.Style.FILL);
    }

    private void line(Canvas c, float x, float y, float r, float b, float stroke, int color) {
        brush.setStrokeWidth(stroke);
        brush.setColor(color);
        c.drawLine(x, y, r, b, brush);
    }

    private void text(Canvas c, String text, float x, float y, float size, int tint, Typeface font) {
        brush.setTypeface(font);
        brush.setTextSize(size);
        brush.setColor(tint);
        c.drawText(text, x, y, brush);
    }

    private void centerText(Canvas c, String text, float x, float y, float size, int tint) {
        brush.setTextAlign(Paint.Align.CENTER);
        text(c, text, x, y, size, tint, sans);
        brush.setTextAlign(Paint.Align.LEFT);
    }

    private static float wrap(float f, float limit) { return (f % limit + limit) % limit; }

    private static int alpha(int color, int alpha) { return (color & 0x00ffffff) | (alpha << 24); }

    private static int mix(int a, int b, float t) {
        return Color.rgb((int) (Color.red(a) * (1 - t) + Color.red(b) * t),
            (int) (Color.green(a) * (1 - t) + Color.green(b) * t),
            (int) (Color.blue(a) * (1 - t) + Color.blue(b) * t));
    }
}
