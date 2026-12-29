package com.originalpage.reader;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

public final class MainActivity extends Activity {
    private static final int PICK_BOOKS = 40;
    private BookStore store;
    private LinearLayout list;
    private TextView status;
    private final int ink = Color.rgb(235,241,237), muted = Color.rgb(174,187,179), accent = Color.rgb(169,217,189);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state); getWindow().setStatusBarColor(Color.rgb(21,26,25));
        store = new BookStore(this); buildUi(); renderBooks();
    }
    private TextView text(String value, float size, int color) {
        TextView view = new TextView(this); view.setText(value); view.setTextSize(size); view.setTextColor(color); view.setPadding(dp(20), dp(8), dp(20), dp(8)); return view;
    }
    private void buildUi() {
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(Color.rgb(21,26,25));
        LinearLayout header = new LinearLayout(this); header.setGravity(Gravity.CENTER_VERTICAL); header.setPadding(dp(20), dp(20), dp(12), dp(12));
        TextView title = text("原页", 28, ink); header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        Button add = new Button(this); add.setText("添加 ZIP / CBZ"); add.setTextColor(Color.rgb(21,26,25)); add.setBackgroundColor(accent); add.setOnClickListener(v -> chooseBooks()); header.addView(add, new LinearLayout.LayoutParams(-2, dp(52)));
        root.addView(header);
        status = text("本地离线书架 · 压缩包原样保存，阅读时按页解压", 14, muted); root.addView(status);
        ScrollView scroll = new ScrollView(this); list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL); list.setPadding(dp(12), dp(8), dp(12), dp(28)); scroll.addView(list); root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }
    private void chooseBooks() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT); intent.addCategory(Intent.CATEGORY_OPENABLE); intent.setType("*/*"); intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true); startActivityForResult(intent, PICK_BOOKS);
    }
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data); if (request != PICK_BOOKS || result != RESULT_OK || data == null) return;
        ArrayList<Uri> uris = new ArrayList<>(); if (data.getClipData() != null) for (int i=0;i<data.getClipData().getItemCount();i++) uris.add(data.getClipData().getItemAt(i).getUri()); else if (data.getData()!=null) uris.add(data.getData());
        for (Uri uri : uris) importBook(uri);
    }
    private void importBook(Uri uri) {
        status.setText("正在导入，一次只处理一个压缩包…");
        new Thread(() -> {
            try {
                String name = displayName(uri); File dir = new File(getFilesDir(), "books"); if (!dir.exists() && !dir.mkdirs()) throw new IOException("无法创建书库目录");
                String safe = Long.toHexString(System.currentTimeMillis()) + "-" + name.replaceAll("[^a-zA-Z0-9._-]", "_"); File part = new File(dir, safe + ".part"), target = new File(dir, safe);
                try (InputStream input = getContentResolver().openInputStream(uri); OutputStream output = new BufferedOutputStream(new FileOutputStream(part))) { if (input == null) throw new IOException("无法读取文件"); byte[] buffer = new byte[1024*1024]; int n; while ((n=input.read(buffer))>=0) { if (n>0) output.write(buffer,0,n); } }
                if (!part.renameTo(target)) throw new IOException("导入文件保存失败"); store.add(new BookStore.Book(name, target.getAbsolutePath()));
                runOnUiThread(() -> { status.setText("已加入书库 · 未解压整套图片"); renderBooks(); });
            } catch (Exception error) { runOnUiThread(() -> status.setText("导入失败：" + error.getMessage())); }
        }).start();
    }
    private String displayName(Uri uri) { String fallback = uri.getLastPathSegment() == null ? "未命名书籍.zip" : uri.getLastPathSegment(); return fallback.replaceFirst("(?i)\\.(zip|cbz)$", ""); }
    private void renderBooks() {
        list.removeAllViews(); List<BookStore.Book> books = store.all(); if (books.isEmpty()) { TextView empty=text("书架还是空的\n点击右上角添加 ZIP 或 CBZ。原文件不会被修改。",17,muted); list.addView(empty); return; }
        for (BookStore.Book book: books) { LinearLayout row=new LinearLayout(this); row.setOrientation(LinearLayout.VERTICAL); row.setPadding(dp(16),dp(14),dp(16),dp(14)); row.setBackgroundColor(Color.rgb(32,39,37)); TextView name=text(book.title,17,ink); name.setPadding(0,0,0,dp(4)); row.addView(name); TextView path=text("压缩包原样保存 · 阅读时按页读取 · " + readableSize(new File(book.path).length()),13,muted); path.setPadding(0,0,0,0); row.addView(path); row.setOnClickListener(v->{ Intent intent=new Intent(this,ComicReaderActivity.class); intent.putExtra("path",book.path); intent.putExtra("title",book.title); startActivity(intent); }); LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,dp(82)); params.setMargins(0,0,0,dp(10)); list.addView(row,params); }
        status.setText(books.size()+" 套书籍");
    }
    private int dp(int value) { return (int)(value*getResources().getDisplayMetrics().density+0.5f); }
    static String readableSize(long bytes) { if(bytes<1024*1024) return (bytes/1024)+" KB"; return String.format(Locale.US,"%.1f MB",bytes/1048576f); }
}
