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
import java.util.Collections;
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
    private final Paint backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private List<Stroke> strokes;
    private Stroke currStroke = null;
    private Point lastErasePoint = null;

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
        lastErasePoint = null;
        invalidate();
    }

    public List<Stroke> getStrokes() {
        return Collections.unmodifiableList(new ArrayList<>(strokes));
    }

    public void setStrokes(List<Stroke> loadedStrokes) {
        strokes.clear();
        if (loadedStrokes != null) {
            strokes.addAll(loadedStrokes);
        }
        currStroke = null;
        lastErasePoint = null;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        canvas.translate(settings.getOffset().getX(), settings.getOffset().getY());
        canvas.scale(settings.getZoom(), settings.getZoom());
        drawBackground(canvas);
        drawStrokes(canvas);
        drawEraserCursor(canvas);
        canvas.scale(1 / settings.getZoom(), 1 / settings.getZoom());
        canvas.translate(-settings.getOffset().getX(), -settings.getOffset().getY());

        if (showDebugInfo) {
            drawDebug(canvas);
        }

        postInvalidateOnAnimation();
    }

    private void drawEraserCursor(Canvas canvas) {
        if (lastErasePoint == null) {
            return;
        }
        paint.setColor(0x88888888);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1f, 1.5f * density) / settings.getZoom());
        float radius = settings.getThicknessDp() * density * 0.5f;
        canvas.drawCircle(lastErasePoint.getX(), lastErasePoint.getY(), radius, paint);
    }

    private void drawBackground(Canvas canvas) {
        BackgroundMode mode = settings.getBackgroundMode();
        if (mode == BackgroundMode.NONE || getWidth() <= 0 || getHeight() <= 0) {
            return;
        }

        float cellPx = settings.getBackgroundCellSizeDp() * density;
        if (cellPx <= 0f) {
            return;
        }

        float zoom = settings.getZoom();
        float offsetX = settings.getOffset().getX();
        float offsetY = settings.getOffset().getY();
        float left = -offsetX / zoom;
        float top = -offsetY / zoom;
        float right = (getWidth() - offsetX) / zoom;
        float bottom = (getHeight() - offsetY) / zoom;

        backgroundPaint.setColor(0x33888888);
        backgroundPaint.setStyle(Paint.Style.STROKE);
        backgroundPaint.setStrokeWidth(Math.max(1f, 1f * density) / zoom);

        float startY = (float) Math.floor(top / cellPx) * cellPx;
        for (float y = startY; y <= bottom; y += cellPx) {
            canvas.drawLine(left, y, right, y, backgroundPaint);
        }

        if (mode == BackgroundMode.GRID) {
            float startX = (float) Math.floor(left / cellPx) * cellPx;
            for (float x = startX; x <= right; x += cellPx) {
                canvas.drawLine(x, top, x, bottom, backgroundPaint);
            }
        }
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

        Action currAction = Action.PAN;
        if (toolType == MotionEvent.TOOL_TYPE_FINGER) {
            currAction = Action.PAN;
        } else if (toolType == MotionEvent.TOOL_TYPE_ERASER) {
            currAction = Action.ERASE;
        } else if (toolType == MotionEvent.TOOL_TYPE_STYLUS) {
            currAction = settings.isEraserEnabled() ? Action.ERASE : Action.DRAW;
        }


        switch (action) {
            case MotionEvent.ACTION_DOWN: {
                activePointerId = event.getPointerId(0);

                Point currPoint = new Point(event.getX(0), event.getY(0));

                if (currAction == Action.DRAW) {
                    Point realPoint = screenToCanvas(currPoint);
                    currStroke = new Stroke(realPoint, settings.getThicknessDp(), settings.getCurrentColor());
                    strokes.add(currStroke);
                } else if (currAction == Action.ERASE) {
                    Point realPoint = screenToCanvas(currPoint);
                    lastErasePoint = realPoint;
                    eraseAt(realPoint, realPoint);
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
                } else if (currAction == Action.ERASE) {
                    Point realPoint = screenToCanvas(currPoint);
                    eraseAt(lastErasePoint != null ? lastErasePoint : realPoint, realPoint);
                    lastErasePoint = realPoint;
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
                lastErasePoint = null;
                return true;
            }
        }

        return super.onTouchEvent(event);
    }

    private void eraseAt(Point e1, Point e2) {
        if (strokes.isEmpty()) {
            return;
        }

        float eraserRadius = settings.getThicknessDp() * density * 0.5f;
        boolean changed = false;
        List<Stroke> nextStrokes = new ArrayList<>(strokes.size());

        for (Stroke stroke : strokes) {
            List<Point> pts = stroke.getPoints();
            if (pts.size() < 2) {
                continue;
            }

            float hitRadius = eraserRadius + stroke.getThicknessDp() * density * 0.5f;
            float hitRadiusSq = hitRadius * hitRadius;

            if (!strokeHitsEraser(pts, e1, e2, hitRadiusSq)) {
                nextStrokes.add(stroke);
                continue;
            }

            changed = true;
            List<Point> segmentPoints = new ArrayList<>();
            for (int i = 1; i < pts.size(); i++) {
                Point pPrev = pts.get(i - 1);
                Point pCurr = pts.get(i);
                if (distSegmentToSegmentSq(e1, e2, pPrev, pCurr) <= hitRadiusSq) {
                    if (segmentPoints.size() >= 2) {
                        nextStrokes.add(new Stroke(segmentPoints, stroke.getThicknessDp(), stroke.getColor()));
                    }
                    segmentPoints = new ArrayList<>();
                } else {
                    if (segmentPoints.isEmpty()) {
                        segmentPoints.add(pPrev);
                    }
                    segmentPoints.add(pCurr);
                }
            }
            if (segmentPoints.size() >= 2) {
                nextStrokes.add(new Stroke(segmentPoints, stroke.getThicknessDp(), stroke.getColor()));
            }
        }

        if (changed) {
            strokes = nextStrokes;
            invalidate();
        }
    }

    private static boolean strokeHitsEraser(List<Point> pts, Point e1, Point e2, float hitRadiusSq) {
        for (int i = 1; i < pts.size(); i++) {
            if (distSegmentToSegmentSq(e1, e2, pts.get(i - 1), pts.get(i)) <= hitRadiusSq) {
                return true;
            }
        }
        return false;
    }

    static float distSegmentToSegmentSq(Point a, Point b, Point c, Point d) {
        float d1 = cross(c, d, a);
        float d2 = cross(c, d, b);
        float d3 = cross(a, b, c);
        float d4 = cross(a, b, d);
        if (d1 * d2 < 0f && d3 * d4 < 0f) {
            return 0f;
        }
        float minDist = distPointToSegmentSq(a, c, d);
        minDist = Math.min(minDist, distPointToSegmentSq(b, c, d));
        minDist = Math.min(minDist, distPointToSegmentSq(c, a, b));
        minDist = Math.min(minDist, distPointToSegmentSq(d, a, b));
        return minDist;
    }

    private static float cross(Point a, Point b, Point c) {
        return (b.getX() - a.getX()) * (c.getY() - a.getY())
                - (b.getY() - a.getY()) * (c.getX() - a.getX());
    }

    private static float distPointToSegmentSq(Point p, Point a, Point b) {
        float dx = b.getX() - a.getX();
        float dy = b.getY() - a.getY();
        float lenSq = dx * dx + dy * dy;
        if (lenSq == 0f) {
            float px = p.getX() - a.getX();
            float py = p.getY() - a.getY();
            return px * px + py * py;
        }
        float t = ((p.getX() - a.getX()) * dx + (p.getY() - a.getY()) * dy) / lenSq;
        t = Math.max(0f, Math.min(1f, t));
        float projX = a.getX() + t * dx;
        float projY = a.getY() + t * dy;
        float distX = p.getX() - projX;
        float distY = p.getY() - projY;
        return distX * distX + distY * distY;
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