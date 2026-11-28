package com.ratskey.keyboard;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteException;
import android.provider.UserDictionary;
import java.io.IOException;
import java.io.StringReader;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

public class UserDict extends Dict {
    private final Context context;

    public UserDict(Context context, KeyboardConfig config) {
        super(config);
        this.context = context.getApplicationContext();
        new Thread(() -> {
            Set<String> words = readWords(config.code);
            StringBuilder lines = new StringBuilder();
            for (String word : words) {
                lines.append(word).append('\n');
            }
            try {
                loaded = readDictionary(new StringReader(lines.toString()), config, words.size(), lines.length());
            } catch (IOException e) {
                throw new IllegalStateException("Could not read personal dictionary from memory", e);
            }
        }, "RatsKey personal dictionary").start();
    }

    private SharedPreferences localWords() {
        return context.getSharedPreferences("personal_dictionary", Context.MODE_PRIVATE);
    }

    private Set<String> readWords(String language) {
        Set<String> words = new LinkedHashSet<>(localWords().getStringSet(language, Collections.emptySet()));
        try (Cursor cursor = context.getContentResolver().query(UserDictionary.Words.CONTENT_URI,
                new String[]{UserDictionary.Words.WORD, UserDictionary.Words.LOCALE}, null, null, null)) {
            while (cursor != null && !stop && cursor.moveToNext()) {
                String word = cursor.getString(0);
                String locale = cursor.getString(1);
                if (validWord(word) && locale != null
                        && (locale.equals(language) || locale.startsWith(language + "_")
                        || locale.startsWith(language + "-") || Character.isUpperCase(word.charAt(0)))) {
                    words.add(word);
                }
            }
        } catch (SecurityException | IllegalArgumentException | SQLiteException unavailable) {
            // Some devices restrict the platform dictionary to their system keyboard.
        }
        return words;
    }

    private static boolean validWord(String word) {
        return word != null && !word.isEmpty() && word.indexOf('\n') < 0 && word.indexOf('\r') < 0;
    }

    public void write(String word, String language) {
        if (!validWord(word)) {
            return;
        }
        SharedPreferences prefs = localWords();
        synchronized (UserDict.class) {
            Set<String> words = new HashSet<>(prefs.getStringSet(language, Collections.emptySet()));
            if (!words.add(word)) {
                return;
            }
            prefs.edit().putStringSet(language, words).apply();
        }
        ContentValues values = new ContentValues();
        values.put(UserDictionary.Words.WORD, word);
        values.put(UserDictionary.Words.FREQUENCY, 1);
        values.put(UserDictionary.Words.LOCALE, language);
        values.put(UserDictionary.Words.APP_ID, 0);
        try {
            context.getContentResolver().insert(UserDictionary.Words.CONTENT_URI, values);
        } catch (SecurityException | IllegalArgumentException | SQLiteException unavailable) {
            // The private copy already preserves this word across keyboard sessions.
        }
    }
}
