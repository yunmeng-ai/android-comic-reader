package com.originalpage.reader;

import android.app.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.*;

public final class ComicReaderActivity extends Activity {
    private String archivePath, title; private ZipFile zip; private ArrayList<ZipEntry> pages;
    private ComicReaderView reader; private TextView status, counter, modeButton; private final ExecutorService worker = Executors.newSingleThreadExecutor(); private volatile int generation = 0;
    private final Comparator<ZipEntry> natural = (a, b) -> compareNatural(a.getName(), b.getName());

    @Override public void onCreate(Bundle state) { super.onCreate(state); archivePath = getIntent().getStringExtra("path"); title = getIntent().getStringExtra("title"); buildUi(); openArchive(); }
    private void buildUi() {
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(Color.rgb(15,19,18));
        LinearLayout top = new LinearLayout(this); top.setGravity(Gravity.CENTER_VERTICAL); top.setPadding(dp(6), dp(4), dp(8), dp(4));
        Button back = new Button(this); back.setText("‹"); back.setTextSize(26); back.setOnClickListener(v -> finish()); top.addView(back, new LinearLayout.LayoutParams(dp(54), dp(52)));
        TextView heading = new TextView(this); heading.setText(title == null ? "阅读" : title); heading.setTextColor(Color.rgb(235,241,237)); heading.setTextSize(16); heading.setSingleLine(); heading.setEllipsize(android.text.TextUtils.TruncateAt.END); top.addView(heading, new LinearLayout.LayoutParams(0, dp(52), 1));
        counter = label("0 / 0", 13); top.addView(counter, new LinearLayout.LayoutParams(dp(58), dp(52)));
        modeButton = new Button(this); modeButton.setText("上下"); modeButton.setOnClickListener(v -> toggleMode()); top.addView(modeButton, new LinearLayout.LayoutParams(dp(72), dp(52)));
        root.addView(top);
        status = label("正在读取书籍…", 13); status.setPadding(dp(20), 0, dp(20), dp(6)); root.addView(status);
        reader = new ComicReaderView(this); reader.setPageChangeListener(index -> { counter.setText((index + 1) + " / " + (pages == null ? 0 : pages.size())); }); root.addView(reader, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }
    private TextView label(String text, float size) { TextView view = new TextView(this); view.setText(text); view.setTextColor(Color.rgb(174,187,179)); view.setTextSize(size); view.setGravity(Gravity.CENTER_VERTICAL); return view; }
    private void toggleMode() { if (reader.getMode() == ComicReaderView.VERTICAL) { reader.setMode(ComicReaderView.HORIZONTAL); modeButton.setText("左右"); status.setText("左右滑动翻页"); } else { reader.setMode(ComicReaderView.VERTICAL); modeButton.setText("上下"); status.setText("上下滚动阅读"); } }
    private void openArchive() { new Thread(() -> { try { zip = new ZipFile(archivePath); pages = new ArrayList<>(); Enumeration<? extends ZipEntry> entries = zip.entries(); while (entries.hasMoreElements()) { ZipEntry entry = entries.nextElement(); String name = entry.getName().toLowerCase(Locale.US); if (!entry.isDirectory() && (name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".png") || name.endsWith(".webp"))) pages.add(entry); } pages.sort(natural); runOnUiThread(() -> { if (pages.isEmpty()) { status.setText("没有找到 JPG、PNG 或 WebP 图片"); return; } counter.setText("1 / " + pages.size()); status.setText("上下滚动阅读 · 点击右上角切换左右翻页"); reader.setLoader(new ComicReaderView.PageLoader() { public int count() { return pages.size(); } public void load(int index, ComicReaderView.Callback callback) { loadPage(index, callback); } }); }); } catch (Exception error) { runOnUiThread(() -> status.setText("打开失败：" + error.getMessage())); } }).start(); }
    private void loadPage(int index, ComicReaderView.Callback callback) { int ticket = ++generation; ZipEntry entry = pages.get(index); worker.execute(() -> { try { File file = extract(entry, index); BitmapFactory.Options bounds = new BitmapFactory.Options(); bounds.inJustDecodeBounds = true; BitmapFactory.decodeFile(file.getAbsolutePath(), bounds); int sample = 1; long max = Math.max(bounds.outWidth, bounds.outHeight); while (max / sample > 2600) sample *= 2; BitmapFactory.Options options = new BitmapFactory.Options(); options.inSampleSize = sample; options.inPreferredConfig = Bitmap.Config.ARGB_8888; Bitmap bitmap = BitmapFactory.decodeFile(file.getAbsolutePath(), options); if (bitmap == null) throw new IOException("图片解码失败"); if (ticket < generation - 6) { bitmap.recycle(); return; } runOnUiThread(() -> callback.loaded(index, bitmap)); } catch (Exception error) { runOnUiThread(() -> callback.failed(index, error.getMessage() == null ? "未知错误" : error.getMessage())); } }); }
    private File extract(ZipEntry entry, int index) throws IOException { File dir = new File(getCacheDir(), "pages/" + Integer.toHexString(archivePath.hashCode())); if (!dir.exists() && !dir.mkdirs()) throw new IOException("无法创建缓存"); String safe = String.format(Locale.US, "%06d-%08x", index, entry.getName().hashCode()); String lower = entry.getName().toLowerCase(Locale.US); String ext = lower.endsWith(".png") ? ".png" : lower.endsWith(".webp") ? ".webp" : ".jpg"; File out = new File(dir, safe + ext); if (out.isFile() && out.length() > 0) return out; File part = new File(dir, safe + ".part"); try (InputStream input = zip.getInputStream(entry); OutputStream output = new BufferedOutputStream(new FileOutputStream(part))) { byte[] buffer = new byte[1024 * 1024]; int n; long total = 0; while ((n = input.read(buffer)) >= 0) { if (n > 0) { total += n; if (total > 300L * 1024 * 1024) throw new IOException("单页超过 300 MB，已停止读取"); output.write(buffer, 0, n); } } } if (!part.renameTo(out)) throw new IOException("缓存保存失败"); return out; }
    @Override protected void onDestroy() { generation += 10; worker.shutdownNow(); try { if (zip != null) zip.close(); } catch (IOException ignored) {} super.onDestroy(); }
    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density + .5f); }
    private static int compareNatural(String left, String right) { String[] a = left.split("(?<=\\D)(?=\\d)|(?<=\\d)(?=\\D)"), b = right.split("(?<=\\D)(?=\\d)|(?<=\\d)(?=\\D)"); for (int i = 0; i < Math.min(a.length, b.length); i++) { boolean na = a[i].matches("\\d+"), nb = b[i].matches("\\d+"); int result; if (na && nb) { try { result = Integer.compare(Integer.parseInt(a[i]), Integer.parseInt(b[i])); } catch (NumberFormatException error) { result = a[i].compareTo(b[i]); } } else result = a[i].compareToIgnoreCase(b[i]); if (result != 0) return result; } return Integer.compare(a.length, b.length); }
}
