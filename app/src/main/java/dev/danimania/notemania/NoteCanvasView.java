package dev.danimania.notemania;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

enum Action {
    PAN,
    DRAW,
    ERASE
}

public class NoteCanvasView extends View {
    public static final float MIN_ZOOM = 0.25f;
    public static final float MAX_ZOOM = 4.0f;

    private Paint paint;

    private List<Stroke> strokes;
    private Stroke currStroke = null;

    private NoteCanvasSettings settings;
    private boolean showDebugInfo = false;
    private Point startOffset, startPanPoint;
    private int activePointerId = MotionEvent.INVALID_POINTER_ID;
    private Point lastFocus;

    private ScaleGestureDetector scaleDetector;

    private float density = getResources().getDisplayMetrics().density;

    public NoteCanvasView(Context context, AttributeSet attrs) {
        super(context, attrs);
        paint = new Paint();
        paint.setAntiAlias(true);

        strokes = new ArrayList<>();

        settings = new NoteCanvasSettings(Color.RED, 10.0f);

        initScaleDetector(context);
    }

    public NoteCanvasSettings getSettings() {
        return settings;
    }

    public boolean isShowDebugInfo() {
        return showDebugInfo;
    }

    public void setShowDebugInfo(boolean showDebugInfo) {
        this.showDebugInfo = showDebugInfo;
        invalidate();
    }

    public void resetView() {
        settings.getOffset().setPos(0f, 0f);
        settings.setZoom(1.0f);
        invalidate();
    }

    public void clearStrokes() {
        strokes.clear();
        currStroke = null;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        canvas.translate(settings.getOffset().getX(), settings.getOffset().getY());
        canvas.scale(settings.getZoom(), settings.getZoom());
        drawStrokes(canvas);
        canvas.scale(1 / settings.getZoom(), 1 / settings.getZoom());
        canvas.translate(-settings.getOffset().getX(), -settings.getOffset().getY());

        if (showDebugInfo) {
            drawDebug(canvas);
        }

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

        String[] debugText = {
                "Offset: " + settings.getOffset().getX() + ", " + settings.getOffset().getY(),
                "Zoom: " + settings.getZoom(),
        };

        for (int i = 0; i < debugText.length; i++) {
            canvas.drawText(debugText[i], 50, 50 + i * 60, paint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        scaleDetector.onTouchEvent(event);

        int action = event.getActionMasked();
        int actionIndex = event.getActionIndex();
        int toolType = event.getToolType(actionIndex);

        // TODO: Mejorar
        Action currAction = Action.PAN;
        if (toolType == MotionEvent.TOOL_TYPE_FINGER) {
            currAction = Action.PAN;
        } else if (toolType == MotionEvent.TOOL_TYPE_STYLUS) {
            currAction = Action.DRAW;
        }


        switch (action) {
            case MotionEvent.ACTION_DOWN: {
                activePointerId = event.getPointerId(0);

                Point currPoint = new Point(event.getX(0), event.getY(0));

                if (currAction == Action.DRAW) {
                    Point realPoint = screenToCanvas(currPoint);
                    currStroke = new Stroke(realPoint, settings.getThicknessDp(), settings.getCurrentColor());
                    strokes.add(currStroke);
                } else if (!scaleDetector.isInProgress()) {
                    startPanPoint = currPoint.copy();
                    startOffset = settings.getOffset().copy();
                }
                return true;
            }

            case MotionEvent.ACTION_POINTER_DOWN: {
                startPanPoint = null;
                startOffset = null;
                return true;
            }

            case MotionEvent.ACTION_MOVE: {
                int pointerIndex = event.findPointerIndex(activePointerId);
                if (pointerIndex == -1) break;

                Point currPoint = new Point(event.getX(pointerIndex), event.getY(pointerIndex));

                if (currAction == Action.DRAW) {
                    if (currStroke != null) {
                        currStroke.addPoint(screenToCanvas(currPoint));
                    }
                } else if (currAction == Action.PAN && !scaleDetector.isInProgress()) {
                    if (startPanPoint != null && startOffset != null) {
                        Point delta = currPoint.minus(startPanPoint);
                        settings.getOffset().setPos(delta.plus(startOffset));
                    }
                }
                return true;
            }

            case MotionEvent.ACTION_POINTER_UP: {
                int pointerId = event.getPointerId(actionIndex);
                if (pointerId == activePointerId) {
                    int newPointerIndex = (actionIndex == 0) ? 1 : 0;
                    activePointerId = event.getPointerId(newPointerIndex);
                    startPanPoint = new Point(event.getX(newPointerIndex), event.getY(newPointerIndex));
                    startOffset = settings.getOffset().copy();
                } else {
                    int activeIndex = event.findPointerIndex(activePointerId);
                    if (activeIndex != -1) {
                        startPanPoint = new Point(event.getX(activeIndex), event.getY(activeIndex));
                        startOffset = settings.getOffset().copy();
                    }
                }
                return true;
            }

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                activePointerId = MotionEvent.INVALID_POINTER_ID;
                startPanPoint = null;
                startOffset = null;
                currStroke = null;
                return true;
            }
        }

        return super.onTouchEvent(event);
    }

    private Point screenToCanvas(Point p) {
        return new Point(
                (p.getX() - settings.getOffset().getX()) / settings.getZoom(),
                (p.getY() - settings.getOffset().getY()) / settings.getZoom()
        );
    }

    private void initScaleDetector(Context context) {
        scaleDetector = new ScaleGestureDetector(
                context,
                new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    @Override
                    public boolean onScaleBegin(ScaleGestureDetector detector) {
                        lastFocus = new Point(detector.getFocusX(), detector.getFocusY());
                        return true;
                    }

                    @Override
                    public boolean onScale(ScaleGestureDetector detector) {
                        float oldZoom = settings.getZoom();

                        float newZoom = oldZoom * detector.getScaleFactor();
                        newZoom = Math.max(newZoom, MIN_ZOOM);
                        newZoom = Math.min(newZoom, MAX_ZOOM);

                        float scale = newZoom / oldZoom;

                        Point focus = new Point(detector.getFocusX(), detector.getFocusY());

                        Point focusDelta = focus.minus(lastFocus);

                        Point oldOffset = settings.getOffset();

                        Point newOffset = new Point(
                                focus.getX() - (focus.getX() - oldOffset.getX()) * scale + focusDelta.getX(),
                                focus.getY() - (focus.getY() - oldOffset.getY()) * scale + focusDelta.getY()
                        );

                        settings.setOffset(newOffset);
                        settings.setZoom(newZoom);

                        lastFocus = focus.copy();

                        return true;
                    }
                }
        );
    }
}