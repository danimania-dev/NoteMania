package dev.danimania.notemania;

import android.graphics.Canvas;
import android.graphics.Paint;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Stroke {

    private List<Point> points;
    private float thicknessDp;
    private int color;

    public Stroke(Point start, float thicknessDp, int color) {
        points = new ArrayList<>();

        this.thicknessDp = thicknessDp;
        this.color = color;

        addPoint(start);
    }

    public Stroke(List<Point> points, float thicknessDp, int color) {
        this.points = new ArrayList<>(points);
        this.thicknessDp = thicknessDp;
        this.color = color;
    }

    public List<Point> getPoints() {
        return Collections.unmodifiableList(points);
    }

    public float getThicknessDp() {
        return thicknessDp;
    }

    public int getColor() {
        return color;
    }

    public void addPoint(Point point) {
        points.add(point);
    }

    public void drawStroke(Canvas canvas, Paint paint, float density) {
        float thicknessPx = thicknessDp * density;

        paint.setColor(color);
        paint.setStrokeWidth(thicknessPx);

        for (int i = 1; i < points.size(); i++) {
            Point prev = points.get(i - 1);
            Point curr = points.get(i);
            canvas.drawLine(prev.getX(), prev.getY(), curr.getX(), curr.getY(), paint);
        }
    }
}
