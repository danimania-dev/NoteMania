package dev.danimania.notemania;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

import org.w3c.dom.Attr;

import java.util.ArrayList;
import java.util.List;

enum Action {
    PAN,
    DRAW,
    ERASE
}

public class NoteCanvasView extends View {
    private Paint paint;

    private List<Stroke> strokes;
    private Stroke currStroke = null;

    private NoteCanvasSettings settings;
    private Point startOffset, startPanPoint;

    private float density = getResources().getDisplayMetrics().density;

    public NoteCanvasView(Context context, AttributeSet attrs) {
        super(context, attrs);
        paint = new Paint();
        paint.setAntiAlias(true);

        strokes = new ArrayList<>();

        settings = new NoteCanvasSettings(Color.RED, 10.0f);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        canvas.translate(settings.getOffset().getX(), settings.getOffset().getY());
        drawStrokes(canvas);

        canvas.translate(-settings.getOffset().getX(), -settings.getOffset().getY());
        drawDebug(canvas);

        postInvalidateOnAnimation();
    }

    public void drawStrokes(Canvas canvas) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        for (Stroke stroke : strokes) {
            stroke.drawStroke(canvas, paint, density);
        }
    }

    public void drawDebug(Canvas canvas) {
        paint.setColor(Color.BLACK);
        paint.setTextSize(40.0f);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawText("Offset: " + settings.getOffset().getX() + ", " + settings.getOffset().getY(), 50, 50, paint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        Point currPoint = new Point(x, y);
        int toolType = event.getToolType(event.getActionIndex());

        // TODO: Mejorar
        Action currAction = Action.PAN;
        if (toolType == MotionEvent.TOOL_TYPE_FINGER) {
            currAction = Action.PAN;
        } else if (toolType == MotionEvent.TOOL_TYPE_STYLUS) {
            currAction = Action.DRAW;
        }

        Point currPointReal = currPoint.minus(settings.getOffset());

        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                if (currAction == Action.DRAW) {
                    currStroke = new Stroke(currPointReal, settings.getThicknessDp(), settings.getCurrentColor());
                    strokes.add(currStroke);
                } else if (currAction == Action.PAN) {
                    startPanPoint = currPoint.copy();
                    startOffset = settings.getOffset().copy();
                }
                return true;

            case MotionEvent.ACTION_MOVE:
                if (currAction == Action.DRAW) {
                    currStroke.addPoint(currPointReal);
                } else if (currAction == Action.PAN) {
                    Point delta = currPoint.minus(startPanPoint);

                    Point newOffset = delta.plus(startOffset);

                    settings.getOffset().setPos(newOffset);
                }
                break;

            case MotionEvent.ACTION_UP:
                break;
        }

        return super.onTouchEvent(event);
    }
}