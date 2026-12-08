package dev.danimania.notemania;

public class NoteCanvasSettings {
    private int currentColor;
    private float thicknessDp;

    private Point offset;

    public NoteCanvasSettings(int currentColor, float thicknessDp) {
        this.currentColor = currentColor;
        this.thicknessDp = thicknessDp;

        this.offset = new Point();
    }

    public int getCurrentColor() {
        return currentColor;
    }

    public float getThicknessDp() {
        return thicknessDp;
    }

    public Point getOffset() {
        return offset;
    }

    public void setCurrentColor(int currentColor) {
        this.currentColor = currentColor;
    }

    public void setThicknessDp(float thicknessDp) {
        this.thicknessDp = thicknessDp;
    }

    public void setOffset(Point offset) {
        this.offset = offset;
    }
}
