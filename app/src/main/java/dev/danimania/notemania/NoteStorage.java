package dev.danimania.notemania;

import android.content.Context;

import androidx.annotation.NonNull;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class NoteStorage {

    public static class SavedNoteInfo {
        public final String fileName;
        public final String title;
        public final long lastModifiedMs;
        public final int strokeCount;

        public SavedNoteInfo(String fileName, String title, long lastModifiedMs, int strokeCount) {
            this.fileName = fileName;
            this.title = title;
            this.lastModifiedMs = lastModifiedMs;
            this.strokeCount = strokeCount;
        }
    }

    private static final String NOTES_DIR = "notes";
    private static final int FORMAT_VERSION = 1;

    private final File notesDir;

    public NoteStorage(@NonNull Context context) {
        this.notesDir = new File(context.getFilesDir(), NOTES_DIR);
    }

    public void saveNote(
            @NonNull String title,
            @NonNull List<Stroke> strokes,
            @NonNull NoteCanvasSettings settings
    ) throws IOException, JSONException {
        String cleanTitle = title.trim();
        if (cleanTitle.isEmpty()) {
            throw new IllegalArgumentException("Note title cannot be empty");
        }
        if (!notesDir.exists() && !notesDir.mkdirs()) {
            throw new IOException("Could not create notes directory");
        }

        JSONObject root = serializeNote(cleanTitle, strokes, settings);
        File targetFile = new File(notesDir, fileNameForTitle(cleanTitle));
        try (FileOutputStream out = new FileOutputStream(targetFile)) {
            out.write(root.toString().getBytes(StandardCharsets.UTF_8));
        }
    }

    @NonNull
    public List<SavedNoteInfo> listNotes() {
        File[] files = notesDir.listFiles((dir, name) -> name.endsWith(".json"));
        if (files == null || files.length == 0) {
            return Collections.emptyList();
        }

        List<SavedNoteInfo> notes = new ArrayList<>();
        for (File file : files) {
            try {
                JSONObject json = readJson(file);
                String title = json.optString("title", file.getName());
                JSONArray strokesArr = json.optJSONArray("strokes");
                int strokeCount = strokesArr != null ? strokesArr.length() : 0;
                notes.add(new SavedNoteInfo(file.getName(), title, file.lastModified(), strokeCount));
            } catch (IOException | JSONException ignored) {
                System.out.println("Error listing notes");
            }
        }

        notes.sort((a, b) -> Long.compare(b.lastModifiedMs, a.lastModifiedMs));
        return notes;
    }

    @NonNull
    public String loadNote(@NonNull String fileName, @NonNull NoteCanvasView canvasView)
            throws IOException, JSONException {
        File file = resolveNoteFile(fileName);
        JSONObject root = readJson(file);

        NoteCanvasSettings settings = canvasView.getSettings();
        settings.setBackgroundMode(parseBackgroundMode(root.optString("backgroundMode", "NONE")));
        settings.setBackgroundCellSizeDp((float) root.optDouble("cellSizeDp", 24.0));
        settings.setOffset(new Point(
                (float) root.optDouble("offsetX", 0.0),
                (float) root.optDouble("offsetY", 0.0)
        ));
        float zoom = (float) root.optDouble("zoom", 1.0);
        settings.setZoom(Math.max(NoteCanvasView.MIN_ZOOM, Math.min(NoteCanvasView.MAX_ZOOM, zoom)));

        List<Stroke> loadedStrokes = new ArrayList<>();
        JSONArray strokesArr = root.optJSONArray("strokes");
        if (strokesArr != null) {
            for (int i = 0; i < strokesArr.length(); i++) {
                JSONObject strokeObj = strokesArr.getJSONObject(i);
                int color = strokeObj.getInt("color");
                float thicknessDp = (float) strokeObj.getDouble("thicknessDp");
                JSONArray pointsArr = strokeObj.getJSONArray("points");
                List<Point> points = new ArrayList<>(pointsArr.length());
                for (int j = 0; j < pointsArr.length(); j++) {
                    JSONArray ptArr = pointsArr.getJSONArray(j);
                    points.add(new Point((float) ptArr.getDouble(0), (float) ptArr.getDouble(1)));
                }
                loadedStrokes.add(new Stroke(points, thicknessDp, color));
            }
        }

        canvasView.setStrokes(loadedStrokes);
        return root.optString("title", file.getName());
    }

    public boolean deleteNote(@NonNull String fileName) {
        File file = resolveNoteFile(fileName);
        return file.exists() && file.delete();
    }

    private File resolveNoteFile(@NonNull String fileName) {
        return new File(notesDir, new File(fileName).getName());
    }

    private static JSONObject serializeNote(
            String title,
            List<Stroke> strokes,
            NoteCanvasSettings settings
    ) throws JSONException {
        JSONObject root = new JSONObject();
        root.put("version", FORMAT_VERSION);
        root.put("title", title);
        root.put("backgroundMode", settings.getBackgroundMode().name());
        root.put("cellSizeDp", settings.getBackgroundCellSizeDp());
        root.put("offsetX", settings.getOffset().getX());
        root.put("offsetY", settings.getOffset().getY());
        root.put("zoom", settings.getZoom());

        JSONArray strokesArr = new JSONArray();
        for (Stroke stroke : strokes) {
            JSONObject strokeObj = new JSONObject();
            strokeObj.put("color", stroke.getColor());
            strokeObj.put("thicknessDp", stroke.getThicknessDp());

            JSONArray pointsArr = new JSONArray();
            for (Point p : stroke.getPoints()) {
                JSONArray pt = new JSONArray();
                pt.put(p.getX());
                pt.put(p.getY());
                pointsArr.put(pt);
            }
            strokeObj.put("points", pointsArr);
            strokesArr.put(strokeObj);
        }
        root.put("strokes", strokesArr);
        return root;
    }

    private static JSONObject readJson(File file) throws IOException, JSONException {
        byte[] buffer = new byte[4096];
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (FileInputStream in = new FileInputStream(file)) {
            int read;
            while ((read = in.read(buffer)) != -1) {
                baos.write(buffer, 0, read);
            }
        }
        return new JSONObject(baos.toString(StandardCharsets.UTF_8.name()));
    }

    static String fileNameForTitle(@NonNull String title) {
        String slug = title.trim().replaceAll("[^a-zA-Z0-9._-]+", "_");
        if (slug.isEmpty()) {
            slug = "note";
        }
        String hash = String.format(Locale.US, "%08x", title.hashCode());
        return slug + "_" + hash + ".json";
    }

    private static BackgroundMode parseBackgroundMode(String raw) {
        try {
            return BackgroundMode.valueOf(raw);
        } catch (IllegalArgumentException e) {
            return BackgroundMode.NONE;
        }
    }
}
