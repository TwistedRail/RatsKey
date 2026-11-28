package com.ratskey.keyboard;

import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.database.sqlite.SQLiteDatabase;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

/** Read-only queries over the versioned Unicode asset. Open and first cursor fill run off the IME thread. */
final class UnicodeCatalog {
    static final String[] CATEGORIES = {
        "Lu Uppercase letters", "Ll Lowercase letters", "Lt Titlecase letters", "Lm Modifier letters", "Lo Other letters",
        "Mn Nonspacing marks", "Mc Spacing marks", "Me Enclosing marks", "Nd Decimal digits", "Nl Letter numbers",
        "No Other numbers", "Pc Connector punctuation", "Pd Dash punctuation", "Ps Open punctuation",
        "Pe Close punctuation", "Pi Initial punctuation", "Pf Final punctuation", "Po Other punctuation",
        "Sm Math symbols", "Sc Currency symbols", "Sk Modifier symbols", "So Other symbols", "Zs Spaces",
        "Zl Line separators", "Zp Paragraph separators", "Cc Controls", "Cf Format characters", "Co Private use"
    };
    private static final Pattern HEX = Pattern.compile("(?i)(?:U\\+|0x)([0-9a-f]{1,6})");
    private static final Pattern ALT = Pattern.compile("(?i)alt\\s*[+-]?\\s*(\\d{1,8})");
    private static final Pattern DEC = Pattern.compile("(?i)(?:dec(?:imal)?|U#)\\s*(\\d{1,7})");
    private static final String COLS = "SELECT c.cp AS _id,c.name FROM chars c ";
    private static UnicodeCatalog shared;
    private final SQLiteDatabase db;

    private UnicodeCatalog(SQLiteDatabase db) { this.db = db; }

    static synchronized UnicodeCatalog open(Context context) throws IOException {
        if (shared != null) return shared;
        String revision;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(context.getAssets().open("unicode/revision.txt")))) {
            revision = r.readLine();
        }
        if (revision == null || !revision.matches("[0-9a-f]{64}")) throw new IOException("Invalid Unicode catalog revision");
        // The cache can be evicted by Android. The bundled source always remains available.
        File directory = new File(context.getCacheDir(), "unicode");
        if (!directory.isDirectory() && !directory.mkdirs()) throw new IOException("Cannot create catalog cache");
        File file = new File(directory, revision + ".db");
        if (!file.exists()) {
            File tmp = File.createTempFile("unpack", ".tmp", directory);
            try {
                try (InputStream in = new GZIPInputStream(context.getAssets().open("unicode/catalog.kuc"));
                     FileOutputStream out = new FileOutputStream(tmp)) {
                    byte[] buf = new byte[32768];
                    int n;
                    while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                }
                if (!tmp.renameTo(file) && !file.exists()) throw new IOException("Cannot install catalog");
            } finally { tmp.delete(); }
        }
        shared = new UnicodeCatalog(SQLiteDatabase.openDatabase(file.getPath(), null,
                SQLiteDatabase.OPEN_READONLY | SQLiteDatabase.NO_LOCALIZED_COLLATORS));
        return shared;
    }

    static String code(int cp) { return String.format(Locale.ROOT, "U+%04X", cp); }

    Cursor find(String text, String filter) {
        String q = text.trim();
        if (q.isEmpty()) return browse(filter);
        Matcher hex = HEX.matcher(q);
        Matcher decimal = DEC.matcher(q);
        Matcher alt = ALT.matcher(q);
        if (hex.matches()) return exact(Integer.parseInt(hex.group(1), 16));
        if (decimal.matches()) return exact(Integer.parseInt(decimal.group(1)));
        if (alt.matches()) {
            String digits = alt.group(1);
            String page = digits.length() > 1 && digits.startsWith("0") ? "win" : "oem";
            return query(COLS + "JOIN alt a ON a.cp=c.cp WHERE a.page=? AND a.num=?", page, digits);
        }
        if (q.startsWith("\\")) {
            Cursor exact = query(COLS + "WHERE c.cp IN(SELECT cp FROM tex WHERE cmd=?) ORDER BY c.cp", q);
            if (exact.getCount() != 0) return exact;
            exact.close();
            return query(COLS + "WHERE c.cp IN(SELECT cp FROM tex WHERE substr(cmd,1,?)=?) ORDER BY c.cp",
                    String.valueOf(q.length()), q);
        }
        if (q.codePointCount(0, q.length()) == 1) return exact(q.codePointAt(0));
        String[] words = q.toUpperCase(Locale.ROOT).split("[\\s_-]+");
        StringBuilder where = new StringBuilder("WHERE 1");
        List<String> args = new ArrayList<>();
        for (String word : words) {
            if (word.isEmpty()) continue;
            where.append(" AND (instr(c.name,?)>0 OR c.block IN (SELECT id FROM blocks WHERE instr(upper(name),?)>0)"
                    + " OR c.cp IN (SELECT cp FROM alias WHERE instr(name,?)>0))");
            args.addAll(Arrays.asList(word, word, word));
        }
        return db.rawQuery(COLS + where + " ORDER BY c.cp", args.toArray(new String[0]));
    }

    private Cursor exact(int cp) {
        if (cp >= 0 && cp <= 0x10ffff && !(cp >= 0xd800 && cp <= 0xdfff)) {
            Cursor row = query(COLS + "WHERE c.cp=?", String.valueOf(cp));
            if (row.getCount() != 0) return row;
            row.close();
            MatrixCursor reserved = new MatrixCursor(new String[]{"_id","name"});
            boolean noncharacter = (cp & 0xfffe) == 0xfffe || (cp >= 0xfdd0 && cp <= 0xfdef);
            reserved.addRow(new Object[]{cp, noncharacter ? "NONCHARACTER" : "UNASSIGNED CODE POINT"});
            return reserved;
        }
        return new MatrixCursor(new String[]{"_id","name"});
    }

    private Cursor browse(String filter) {
        if (filter.startsWith("cat:")) return query(COLS + "WHERE c.cat=? ORDER BY c.cp", filter.substring(4));
        if (filter.startsWith("block:")) return query(COLS + "WHERE c.block=(SELECT id FROM blocks WHERE name=?) ORDER BY c.cp", filter.substring(6));
        if (filter.equals("oem") || filter.equals("win")) {
            return query("SELECT c.cp AS _id,c.name,a.num FROM alt a JOIN chars c ON c.cp=a.cp "
                    + "WHERE a.page=? ORDER BY a.num", filter);
        }
        return query(COLS + "ORDER BY c.cp");
    }

    List<String> blocks() {
        List<String> labels = new ArrayList<>();
        try (Cursor cursor = query("SELECT name FROM blocks WHERE id IN (SELECT DISTINCT block FROM chars) ORDER BY name COLLATE NOCASE")) {
            while (cursor.moveToNext()) labels.add(cursor.getString(0));
        }
        return labels;
    }

    String details(int cp) {
        List<String> lines = new ArrayList<>();
        String code = String.valueOf(cp);
        try (Cursor c = query("SELECT b.name,c.cat FROM chars c JOIN blocks b ON b.id=c.block WHERE c.cp=?", code)) {
            if (c.moveToFirst()) lines.add(c.getString(0) + " · " + c.getString(1));
        }
        lines.add("Decimal   " + cp);
        List<String> alt = new ArrayList<>();
        try (Cursor c = query("SELECT page,num FROM alt WHERE cp=? ORDER BY page", code)) {
            while (c.moveToNext()) {
                boolean windows = c.getString(0).equals("win");
                alt.add(windows ? String.format(Locale.ROOT, "CP1252  Alt+%04d", c.getInt(1))
                        : "CP437  Alt+" + c.getInt(1));
            }
        }
        if (!alt.isEmpty()) lines.add("Alt codes   " + android.text.TextUtils.join("   ·   ", alt));
        try (Cursor c = query("SELECT cmd FROM tex WHERE cp=? ORDER BY cmd", code)) {
            List<String> commands = new ArrayList<>();
            while (c.moveToNext()) commands.add(c.getString(0));
            if (!commands.isEmpty()) lines.add("LaTeX   " + android.text.TextUtils.join("   ", commands));
        }
        try (Cursor c = query("SELECT name FROM alias WHERE cp=? ORDER BY name", code)) {
            List<String> aliases = new ArrayList<>();
            while (c.moveToNext()) aliases.add(c.getString(0));
            if (!aliases.isEmpty()) lines.add("Aliases   " + android.text.TextUtils.join("   ·   ", aliases));
        }
        return android.text.TextUtils.join("\n", lines);
    }

    private Cursor query(String sql, String... args) { return db.rawQuery(sql, args); }
}
