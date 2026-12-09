package dev.danimania.notemania;

import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class NoteCanvasSettingsTest {

    @Test
    public void defaultBackgroundSettings_areNoneAnd24Dp() {
        NoteCanvasSettings settings = new NoteCanvasSettings(0xFFFF0000, 10.0f);

        assertEquals(BackgroundMode.NONE, settings.getBackgroundMode());
        assertEquals(24.0f, settings.getBackgroundCellSizeDp(), 0.001f);
        assertFalse(settings.isEraserEnabled());
    }

    @Test
    public void setEraserEnabled_togglesFlag() {
        NoteCanvasSettings settings = new NoteCanvasSettings(0xFF000000, 10.0f);

        settings.setEraserEnabled(true);
        assertTrue(settings.isEraserEnabled());

        settings.setEraserEnabled(false);
        assertFalse(settings.isEraserEnabled());
    }

    @Test
    public void distSegmentToSegmentSq_handlesIntersectingAndParallelSegments() {
        float crossDist = NoteCanvasView.distSegmentToSegmentSq(
                new Point(0f, 0f), new Point(10f, 10f),
                new Point(0f, 10f), new Point(10f, 0f)
        );
        assertEquals(0f, crossDist, 0.001f);

        float parallelDist = NoteCanvasView.distSegmentToSegmentSq(
                new Point(0f, 0f), new Point(10f, 0f),
                new Point(0f, 3f), new Point(10f, 3f)
        );
        assertEquals(9f, parallelDist, 0.001f);
    }

    @Test
    public void setBackgroundMode_handlesNullAndValidModes() {
        NoteCanvasSettings settings = new NoteCanvasSettings(0xFF000000, 5.0f);

        settings.setBackgroundMode(BackgroundMode.GRID);
        assertEquals(BackgroundMode.GRID, settings.getBackgroundMode());

        settings.setBackgroundMode(BackgroundMode.LINES);
        assertEquals(BackgroundMode.LINES, settings.getBackgroundMode());

        settings.setBackgroundMode(null);
        assertEquals(BackgroundMode.NONE, settings.getBackgroundMode());
    }

    @Test
    public void setBackgroundCellSizeDp_clampsMinimum() {
        NoteCanvasSettings settings = new NoteCanvasSettings(0xFF000000, 5.0f);

        settings.setBackgroundCellSizeDp(36.0f);
        assertEquals(36.0f, settings.getBackgroundCellSizeDp(), 0.001f);

        settings.setBackgroundCellSizeDp(1.0f);
        assertEquals(4.0f, settings.getBackgroundCellSizeDp(), 0.001f);
    }

    @Test
    public void stroke_copiesPointsAndExposesMetadata() {
        Point p1 = new Point(1f, 2f);
        Point p2 = new Point(3f, 4f);
        Stroke stroke = new Stroke(Arrays.asList(p1, p2), 12.5f, 0xFF1976D2);

        assertEquals(2, stroke.getPoints().size());
        assertEquals(12.5f, stroke.getThicknessDp(), 0.001f);
        assertEquals(0xFF1976D2, stroke.getColor());
    }

    @Test
    public void fileNameForTitle_producesSafeDistinctFilenames() {
        String a = NoteStorage.fileNameForTitle("My Note!");
        String b = NoteStorage.fileNameForTitle("My Note?");

        assertTrue(a.endsWith(".json"));
        assertTrue(b.endsWith(".json"));
        assertNotEquals(a, b);
        assertEquals(a, NoteStorage.fileNameForTitle("My Note!"));
    }
}
