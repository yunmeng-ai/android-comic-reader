package com.originalpage.reader;

import android.content.Context;
import java.io.*;
import java.util.*;

final class BookStore {
    static final class Book { final String title, path; Book(String t, String p) { title=t; path=p; } }
    private final File index;
    BookStore(Context context) { index = new File(context.getFilesDir(), "books.tsv"); }
    synchronized List<Book> all() {
        ArrayList<Book> out = new ArrayList<>();
        if (!index.exists()) return out;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(index), "UTF-8"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                int split = line.indexOf('\t');
                if (split > 0 && split + 1 < line.length()) {
                    File file = new File(line.substring(split + 1));
                    if (file.isFile()) out.add(new Book(line.substring(0, split), file.getAbsolutePath()));
                }
            }
        } catch (IOException ignored) { }
        return out;
    }
    synchronized void add(Book book) throws IOException {
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(index, true), "UTF-8")) {
            writer.write(book.title.replace('\t', ' ')); writer.write('\t'); writer.write(book.path); writer.write('\n');
        }
    }
}
