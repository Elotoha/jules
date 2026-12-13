package fr.elotoha.briques;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.widget.Button;
import fr.elotoha.briques.GameActivity.Drive;

/** The touch target stays fixed while the pedal face travels down. */
final class DriveButton extends Button {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Shader metal = new LinearGradient(0, 10, 0, 49, 0xfffcffff, 0xff7289aa, Shader.TileMode.CLAMP);
    private final Drive drive;
    private final String label;
    private final int tint;

    DriveButton(Context context, Drive drive, String label, int tint) {
        super(context);
        this.drive = drive;
        this.label = label;
        this.tint = tint;
        setBackground(null);
        setStateListAnimator(null);
        setPadding(0, 0, 0, 0);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override protected void onDraw(Canvas c) {
        c.save();
        c.scale(getWidth()/76f, getHeight()/76f);
        boolean down = isPressed();
        paint.setColor(0xe9081126);
        c.drawCircle(38, 38, 37, paint);
        paint.setColor(down ? tint : 0xff384967);
        c.drawCircle(38, 38, 34, paint);
        paint.setColor(down ? 0xff263857 : 0xff121e36);
        c.drawCircle(38, 38, 31.5f, paint);
        c.translate(0, down ? 2 : 0);
        if (drive == Drive.THROTTLE || drive == Drive.BRAKE) {
            boolean gas = drive == Drive.THROTTLE;
            c.save();
            c.rotate(gas ? 14 : -7, 38, 32);
            float l = gas ? 28 : 20, t = gas ? 12 : 20;
            paint.setColor(0xff020912);
            c.drawRoundRect(l, t+3, 76-l, 51, 5, 5, paint);
            paint.setColor(0xffffffff);
            paint.setShader(metal);
            c.drawRoundRect(l, t, 76-l, 47, 5, 5, paint);
            paint.setShader(null);
            paint.setColor(0xff18273c);
            paint.setStrokeWidth(3.2f);
            for (float y = t+5; y < 46; y += 6) c.drawLine(l+5, y, 71-l, y, paint);
            paint.setColor(tint);
            c.drawLine(l+5, t+5, 71-l, t+5, paint);
            c.restore();
        } else {
            c.save();
            if (drive == Drive.REAR) c.scale(-1, 1, 38, 30);
            paint.setColor(tint);
            paint.setStrokeWidth(3);
            c.drawLine(51, 14, 51, 24, paint);
            c.drawLine(51, 14, 46, 19, paint);
            c.drawLine(51, 14, 56, 19, paint);
            c.rotate(-21, 38, 39);
            c.drawRoundRect(18, 30, 58, 38, 3, 3, paint);
            c.drawRoundRect(28, 24, 45, 34, 3, 3, paint);
            for (int x = 25; x <= 51; x += 26) {
                paint.setColor(0xff10182d);
                c.drawCircle(x, 39, 7, paint);
                paint.setColor(World.WHITE);
                c.drawCircle(x, 39, 4, paint);
            }
            c.restore();
        }
        paint.setTextSize(9.3f);
        paint.setColor(tint);
        c.drawText(label, 38, 59, paint);
        c.restore();
    }
}
