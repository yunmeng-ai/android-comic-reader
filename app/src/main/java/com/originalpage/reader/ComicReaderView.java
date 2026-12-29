package com.originalpage.reader;

import android.graphics.*;
import android.view.*;
import java.util.*;

/** Lazy comic canvas: vertical continuous reading by default, horizontal page snapping as an option. */
final class ComicReaderView extends View {
    interface PageLoader { void load(int index, Callback callback); int count(); }
    interface Callback { void loaded(int index, Bitmap bitmap); void failed(int index, String message); }
    interface PageChangeListener { void changed(int index); }
    static final int VERTICAL = 0, HORIZONTAL = 1;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint placeholder = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final LinkedHashMap<Integer, Bitmap> cache = new LinkedHashMap<Integer, Bitmap>(7, .75f, true);
    private final HashSet<Integer> loading = new HashSet<>();
    private final HashMap<Integer, Float> aspectRatios = new HashMap<>();
    private PageLoader loader; private PageChangeListener listener;
    private int mode = VERTICAL, current = 0; private float offset = 0, pageExtent = 900, downX, downY, lastX, lastY; private boolean dragging;
    ComicReaderView(android.content.Context context) { super(context); setBackgroundColor(Color.rgb(15,19,18)); placeholder.setColor(Color.rgb(32,39,37)); setFocusable(true); }
    void setLoader(PageLoader value) { loader = value; current = 0; offset = 0; cache.clear(); loading.clear(); aspectRatios.clear(); invalidate(); }
    void setPageChangeListener(PageChangeListener value) { listener = value; }
    int getMode() { return mode; }
    void setMode(int value) { if (value != VERTICAL && value != HORIZONTAL) return; mode = value; offset = mode == HORIZONTAL ? current * getWidth() : offsetForPage(current); clampOffset(); invalidate(); }
    @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) { pageExtent = Math.max(height * 1.2f, width * 1.35f); offset = mode == HORIZONTAL ? current * width : offsetForPage(current); clampOffset(); }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas); if (loader == null || loader.count() == 0) return;
        int count = loader.count(); if (mode == VERTICAL) {
            float[] positions = positions(); int first = Math.max(0, indexAtOffset(offset) - 1);
            for (int index = first; index < count; index++) {
                float top = positions[index] - offset, height = positions[index + 1] - positions[index];
                if (top > getHeight()) break;
                if (top + height >= 0) drawPage(canvas, index, 0, top, getWidth(), height);
            }
        } else {
            int first = Math.max(0, current - 1); int last = Math.min(count - 1, current + 1);
            for (int index = first; index <= last; index++) drawPage(canvas, index, index * getWidth() - offset, 0, getWidth(), getHeight());
        }
        if (mode == VERTICAL || !dragging) updateCurrent();
    }
    private void drawPage(Canvas canvas, int index, float left, float top, float width, float height) {
        Bitmap bitmap = cache.get(index);
        if (bitmap != null && !bitmap.isRecycled()) {
            float scale = Math.min(width / bitmap.getWidth(), height / bitmap.getHeight());
            float drawWidth = bitmap.getWidth() * scale, drawHeight = bitmap.getHeight() * scale;
            float dx = left + (width - drawWidth) / 2f, dy = top + (height - drawHeight) / 2f;
            canvas.drawBitmap(bitmap, null, new RectF(dx, dy, dx + drawWidth, dy + drawHeight), paint);
        } else {
            canvas.drawRect(left, top, left + width, top + height, placeholder);
            if (!loading.contains(index)) { loading.add(index); loader.load(index, new Callback() {
                @Override public void loaded(int loadedIndex, Bitmap loadedBitmap) { loading.remove(loadedIndex); if (loadedBitmap.getWidth() > 0) aspectRatios.put(loadedIndex, loadedBitmap.getHeight() / (float) loadedBitmap.getWidth()); put(loadedIndex, loadedBitmap); postInvalidate(); }
                @Override public void failed(int failedIndex, String message) { loading.remove(failedIndex); postInvalidate(); }
            }); }
        }
    }
    private void put(int index, Bitmap bitmap) { cache.put(index, bitmap); while (cache.size() > 5) { Iterator<Map.Entry<Integer, Bitmap>> iterator = cache.entrySet().iterator(); Map.Entry<Integer, Bitmap> eldest = iterator.next(); if (eldest.getKey() == current && cache.size() > 1) { iterator.remove(); cache.put(eldest.getKey(), eldest.getValue()); continue; } iterator.remove(); if (!eldest.getValue().isRecycled()) eldest.getValue().recycle(); } }
    @Override public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: downX = lastX = event.getX(); downY = lastY = event.getY(); dragging = true; return true;
            case MotionEvent.ACTION_MOVE: if (!dragging) return true; float dx = event.getX() - lastX, dy = event.getY() - lastY; offset -= mode == VERTICAL ? dy : dx; lastX = event.getX(); lastY = event.getY(); clampOffset(); if (mode == VERTICAL) updateCurrent(); invalidate(); return true;
            case MotionEvent.ACTION_UP: if (!dragging) return true; dragging = false; if (mode == HORIZONTAL) { int next = Math.max(0, Math.min(loader.count() - 1, Math.round(offset / Math.max(1, getWidth())))); current = next; offset = current * getWidth(); clampOffset(); if (listener != null) listener.changed(current); } else updateCurrent(); invalidate(); return true;
            case MotionEvent.ACTION_CANCEL: dragging = false; return true;
        }
        return true;
    }
    private float extent(int index) { return getWidth() * (aspectRatios.containsKey(index) ? aspectRatios.get(index) : 1.4f); }
    private float[] positions() { int count = loader == null ? 0 : loader.count(); float[] result = new float[count + 1]; for (int i = 0; i < count; i++) result[i + 1] = result[i] + extent(i); return result; }
    private float offsetForPage(int target) { float result = 0; for (int i = 0; i < target; i++) result += extent(i); return result; }
    private int indexAtOffset(float value) { if (loader == null || loader.count() == 0) return 0; float sum = 0; for (int i = 0; i < loader.count(); i++) { sum += extent(i); if (value < sum) return i; } return loader.count() - 1; }
    private void clampOffset() { if (loader == null) return; int count = loader.count(); float max = mode == VERTICAL ? Math.max(0, positions()[count] - getHeight()) : Math.max(0, (count - 1) * getWidth()); offset = Math.max(0, Math.min(max, offset)); }
    private void updateCurrent() { int next = mode == VERTICAL ? indexAtOffset(offset) : Math.max(0, Math.min(loader == null ? 0 : loader.count() - 1, Math.round(offset / Math.max(1, getWidth())))); if (next != current) { current = next; if (listener != null) listener.changed(current); } }
}
