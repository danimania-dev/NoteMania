package dev.danimania.notemania;

public class Point {
    private float x, y;

    public Point() {
        x = 0.0f;
        y = 0.0f;
    }

    public Point(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public void setX(float x) {
        this.x = x;
    }

    public void setY(float y) {
        this.y = y;
    }

    public void setPos(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public void setPos(Point o) {
        this.x = o.getX();
        this.y = o.getY();
    }

    public void translate(float x, float y) {
        this.x += x;
        this.y += y;
    }

    public Point plus(Point o) {
        return new Point(x + o.getX(), y + o.getY());
    }

    public Point minus(Point o) {
        return new Point(x - o.getX(), y - o.getY());
    }

    public Point multiply(float factor) {
        return new Point(x * factor, y * factor);
    }

    public Point copy() {
        return new Point(x, y);
    }
}
