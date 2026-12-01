package fr.elotoha.briques;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

final class SceneView extends View {
    static final int PILOT = 0, CAR = 1, MAP = 2, RACE = 3;
    private static final int INK = 0xff101528;
    private static final int STEEL = 0xff39476a;
    private static final int SKIN = 0xffffce9e;
    private final Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private final Typeface sans = Typeface.create("sans-serif", Typeface.BOLD);
    private final Typeface mono = Typeface.create("monospace", Typeface.BOLD);
    private int mode, pilot, avatarTint, car, wheels, motor, carTint, trackIndex;
    private boolean paused;
    private World.Race race;

    SceneView(Context context) {
        super(context);
    }

    void preview(int mode, int pilot, int avatarTint, int car, int wheels, int motor, int carTint, int trackIndex) {
        this.mode = mode;
        this.pilot = pilot;
        this.avatarTint = avatarTint;
        this.car = car;
        this.wheels = wheels;
        this.motor = motor;
        this.carTint = carTint;
        this.trackIndex = trackIndex;
        invalidate();
    }

    void setRace(World.Race race) { this.race = race; }
    void setPaused(boolean paused) {
        this.paused = paused;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        canvas.save();
        path.reset();
        float radius = 16 * getResources().getDisplayMetrics().density;
        rect.set(0, 0, w, h);
        path.addRoundRect(rect, radius, radius, Path.Direction.CW);
        canvas.clipPath(path);
        if (mode == RACE && race != null) {
            float scale = Math.min(h / 268, w / 500);
            canvas.scale(scale, scale);
            drawRace(canvas, w / scale, h / scale);
        } else {
            gradient(canvas, w, h, 0xff263559, 0xff151f39);
            float scale = Math.min(w / 430, h / 300);
            canvas.translate((w - 430 * scale) / 2, (h - 300 * scale) / 2);
            canvas.scale(scale, scale);
            if (mode == MAP) drawMap(canvas);
            else drawWorkshop(canvas);
        }
        canvas.restore();
    }

    private void drawWorkshop(Canvas c) {
        int accent = mode == PILOT ? avatarTint : carTint;
        for (int x = 25; x < 430; x += 20) {
            for (int y = 31; y < 263; y += 20) circle(c, x, y, 1.15f, 0xff485c83);
        }
        circle(c, 215, 148, 88, 0xff2e3e65);
        outline(c, 215, 148, 91, alpha(accent, 0x7d));
        outline(c, 215, 148, 105, 0xff42567c);
        box(c, 34, 30, 45, 37, World.TEAL);
        text(c, mode == PILOT ? "PILOTE" : "ASSEMBLAGE", 55, 37, 13, World.TEAL, mono);
        oval(c, 88, 213, 342, 252, 0xff111a33);
        oval(c, 104, 208, 326, 239, 0xff51668d);
        oval(c, 114, 211, 316, 235, 0xff32496d);
        c.save();
        c.translate(215, 220);
        if (mode == PILOT) {
            c.scale(1.47f, 1.47f);
            drawPilot(c, 0, 0);
        } else {
            c.scale(1.85f, 1.85f);
            drawCar(c, 0, 0, 0);
        }
        c.restore();
        centerText(c, mode == PILOT ? World.PILOTS[pilot].name : World.CARS[car].name, 215, 277, 26, World.WHITE);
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
        text(c, "PROFIL DU PARCOURS", 24, 193, 13, track.accent, mono);
        path.reset();
        for (int i = 0; i <= 76; i++) {
            float x = 28 + i * 4.5f;
            float y = 238 - (float) track.ground(track.length * i / 76) * 0.37f;
            if (i == 0) path.moveTo(x, y);
            else path.lineTo(x, y);
        }
        brush.setColor(track.accent);
        brush.setStrokeWidth(3.5f);
        brush.setStyle(Paint.Style.STROKE);
        c.drawPath(path, brush);
        brush.setStyle(Paint.Style.FILL);
        for (double bump : track.bumps) {
            float x = 28 + (float) (bump / track.length) * 342;
            float y = 238 - (float) track.ground(bump) * 0.37f;
            circle(c, x, y, 5, World.GOLD);
        }
        c.restore();
    }

    private void drawRace(Canvas c, float w, float h) {
        float bottom = h * 0.77f;
        float start = Math.max(0, (float) race.x - Math.min(w * 0.29f, 230f));
        scenery(c, w, h, start);

        path.reset();
        path.moveTo(0, h);
        for (int x = 0; x < w; x += 4) path.lineTo(x, ground(bottom, x + start));
        path.lineTo(w, ground(bottom, w + start));
        path.lineTo(w, h);
        path.close();
        brush.setColor(trackIndex == 2 ? 0xff283243 : 0xff3d455e);
        c.drawPath(path, brush);

        for (int wx = (int) start / 12 * 12; wx < start + w + 12; wx += 12) {
            float x = wx - start;
            float y = ground(bottom, wx);
            float nextY = ground(bottom, wx + 12);
            int color = race.track.rough(wx) ? (wx % 24 == 0 ? World.GOLD : 0xff6e572f) : 0xff7384a3;
            line(c, x, y, x + 12, nextY, 5.3f, color);
            if (wx % 36 == 0) {
                box(c, x + 9, y + 13, x + 32, y + 18, 0xff5d6887);
                box(c, x, y + 29, x + 19, y + 32, 0xff303950);
            }
        }
        for (int i = race.nextCoin; i < race.track.coins.length; i++) {
            float wx = (float) race.track.coins[i];
            float x = wx - start;
            if (x > w + 24) break;
            if (x > -20) {
                float y = ground(bottom, wx) - 48 - (float) Math.sin(race.seconds * 6 + i) * 3;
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
        float x = (float) race.x - start;
        float y = ground(bottom, race.x) + 1;
        double slope = (race.track.ground(race.x + 26) - race.track.ground(race.x - 26)) / 52;
        float tilt = (float) -Math.toDegrees(Math.atan(slope));
        if (race.shake > 0) tilt += (float) Math.sin(race.shake * 70) * 10 * race.shake;
        c.save();
        c.rotate(tilt, x, y);
        drawCar(c, x, y, (float) race.x * 4);
        c.restore();

        fillRound(c, 18, 15, w - 18, 21, 3, 0x99101528);
        fillRound(c, 18, 15, 18 + (w - 36) * (float) (race.x / race.track.length), 21, 3, race.track.accent);
        if (paused) {
            box(c, 0, 0, w, h, 0xad101528);
            centerText(c, "Course en pause", w / 2, h / 2, 29, World.WHITE);
        }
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
            circle(c, planet, h * 0.34f, 49, 0xffbeacee);
            c.save();
            c.rotate(-17, planet, h * 0.34f);
            oval(c, planet - 77, h * 0.34f - 6, planet + 77, h * 0.34f + 6, 0x9bfdcf87);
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
                float y = h * 0.76f;
                box(c, bx, y - 70, bx + 65, y + 20, 0xff3c2c48);
                for (int j = 0; j < 3; j++) {
                    float d = j * 16;
                    line(c, bx - 12 + j * 8, y - 47 - d, bx + 77 - j * 8, y - 47 - d, 4, 0xfff0a08c);
                }
            }
        } else {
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

    private void drawPilot(Canvas c, float x, float y) {
        c.save();
        c.translate(x, y);
        int shadow = mix(avatarTint, INK, 0.36f);
        if (pilot == 1 || pilot == 3 || pilot == 5) {
            path.reset();
            path.moveTo(-20, -74);
            path.lineTo(-38, -14);
            path.lineTo(30, -10);
            path.lineTo(20, -74);
            path.close();
            brush.setColor(shadow);
            c.drawPath(path, brush);
        }
        fillRound(c, -21, -37, -2, -2, 4, shadow);
        fillRound(c, 2, -37, 21, -2, 4, shadow);
        fillRound(c, -23, -10, -1, 0, 3, INK);
        fillRound(c, 2, -10, 23, 0, 3, INK);
        fillRound(c, -30, -74, -18, -38, 6, shadow);
        fillRound(c, 18, -74, 30, -38, 6, shadow);
        circle(c, -23, -40, 6, SKIN);
        circle(c, 23, -40, 6, SKIN);
        fillRound(c, -20, -76, 20, -33, 6, avatarTint);
        box(c, -20, -42, 20, -37, shadow);
        if (pilot == 1) {
            line(c, 3, -67, -4, -54, 4, World.WHITE);
            line(c, -4, -54, 4, -54, 4, World.WHITE);
            line(c, 4, -54, -2, -45, 4, World.WHITE);
        } else if (pilot == 4) {
            oval(c, -8, -66, 8, -55, INK);
            line(c, -6, -52, 4, -63, 2.5f, World.WHITE);
        } else {
            circle(c, 0, -57, 8, shadow);
            circle(c, 0, -57, 3.5f, World.WHITE);
        }
        drawHead(c, 0, -94, 1);
        c.restore();
    }

    private void drawHead(Canvas c, float x, float y, float scale) {
        c.save();
        c.translate(x, y);
        c.scale(scale, scale);
        int dark = mix(avatarTint, INK, 0.45f);
        fillRound(c, -11, -22, 11, -11, 3, dark);
        fillRound(c, -20, -18, 20, 19, 9, avatarTint);
        fillRound(c, -19, 1, 19, 19, 7, dark);
        fillRound(c, -15, -7, 15, 8, 5, INK);
        if (pilot == 2 || pilot == 4) {
            fillRound(c, -13, -5, 13, 4, 3, SKIN);
            circle(c, -6, 0, 1.7f, INK);
            circle(c, 6, 0, 1.7f, INK);
            line(c, 16, 5, 26, 11, 3, dark);
        } else if (pilot == 1 || pilot == 3 || pilot == 5) {
            line(c, -10, -1, -3, 1, 2.7f, World.WHITE);
            line(c, 3, 1, 10, -1, 2.7f, World.WHITE);
        } else {
            fillRound(c, -12, -5, 12, 4, 3, World.TEAL);
            line(c, -7, 1, -1, -3, 2, World.WHITE);
        }
        c.restore();
    }

    private void drawCar(Canvas c, float x, float y, float rotation) {
        c.save();
        c.translate(x, y);
        int shade = mix(carTint, INK, 0.32f);
        int light = mix(carTint, World.WHITE, 0.28f);
        oval(c, -56, -4, 57, 4, 0x66101528);
        fillRound(c, -51, -38, -31, -22, 3, motor == 2 ? World.PINK : STEEL);
        for (int i = 0; i < motor + 1; i++) box(c, -48 + 5 * i, -43, -45 + 5 * i, -36, 0xffa8b8d5);
        if (car == 1 || car == 3) box(c, -60, -44, -33, -39, shade);
        fillRound(c, -58, -35, 57, -14, 7, shade);
        fillRound(c, -49, -42 - (car == 2 ? 8 : 0), 56, -24, 6, carTint);
        fillRound(c, 36, -36, 61, -22, 4, light);
        fillRound(c, 49, -34, 59, -29, 2, World.GOLD);
        box(c, -56, -31, -50, -26, World.PINK);
        for (int i = -25; i <= 33; i += 14) box(c, i, -45, i + 8, -42, light);
        box(c, -8, -24, 19, -20, light);
        drawHead(c, 0, -48, 0.57f);
        line(c, 16, -43, 22, -58, 4, 0xff9fabd0);
        wheel(c, -35, -13, rotation);
        wheel(c, 35, -13, rotation);
        c.restore();
    }

    private void wheel(Canvas c, float x, float y, float rotation) {
        float radius = wheels == 1 ? 15 : 13;
        circle(c, x, y, radius + 1, INK);
        circle(c, x, y, radius - 4, wheels == 2 ? World.TEAL : STEEL);
        c.save();
        c.rotate(rotation, x, y);
        for (int i = 0; i < 4; i++) {
            line(c, x, y, x + radius - 5, y, 1.7f, 0xffd1dae9);
            if (wheels == 1) line(c, x + radius - 3, y, x + radius + 1, y, 2.5f, 0xff6a7998);
            c.rotate(90, x, y);
        }
        c.restore();
        circle(c, x, y, 3.1f, 0xffe6edf9);
    }

    private void coin(Canvas c, float x, float y) {
        circle(c, x, y, 15, 0x30ffd365);
        circle(c, x, y + 1, 10, 0xffa56c28);
        circle(c, x, y, 9, World.GOLD);
        outline(c, x, y, 6.4f, 0xffde9d38);
        box(c, x - 1.6f, y - 4, x + 1.6f, y + 4, 0xfffff2b1);
    }

    private void gradient(Canvas c, float w, float h, int top, int bottom) {
        brush.setShader(new LinearGradient(0, 0, 0, h, top, bottom, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, brush);
        brush.setShader(null);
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
