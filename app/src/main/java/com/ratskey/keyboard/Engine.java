package com.ratskey.keyboard;

import android.content.Context;
import android.inputmethodservice.Keyboard;
import android.view.inputmethod.CompletionInfo;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.SortedSet;
import java.util.TreeSet;

/* JADX INFO: loaded from: classes.dex */
public class Engine {
    private static final int MAX_COMBOS = 3;
    private static final int MAX_COMPLETIONS = 16;
    private Dict mDict;
    private UserDict mUserDict;
    private boolean mForceLower = false;
    public String wordFound = null;

    private enum Capital {
        None,
        First,
        All;

        /* JADX INFO: renamed from: values, reason: to resolve conflict with enum method */
        public static Capital[] valuesCustom() {
            Capital[] capitalArrValuesCustom = values();
            int length = capitalArrValuesCustom.length;
            Capital[] capitalArr = new Capital[length];
            System.arraycopy(capitalArrValuesCustom, 0, capitalArr, 0, length);
            return capitalArr;
        }
    }

    public static class Result implements Comparable<Result> {
        public int index;
        public String prefix;
        public int rankScore;
        public int score;
        public String word;

        public Result(int score, int rankScore, String word, int index, String prefix) {
            this.score = score;
            this.rankScore = rankScore;
            this.index = index;
            this.word = word;
            this.prefix = prefix;
        }

        @Override // java.lang.Comparable
        public int compareTo(Result another) {
            if (this.score != another.score) {
                return another.score - this.score;
            }
            if (this.index != another.index) {
                return this.index - another.index;
            }
            return this.word.compareTo(another.word);
        }
    }

    Engine(Context context, InputStream words, KeyboardConfig config) throws IOException {
        this.mDict = new Dict(words, config);
        this.mUserDict = new UserDict(context, config);
    }

    public void addWord(Context context, KeyboardConfig config, String word) {
        if (this.mUserDict != null && !this.mUserDict.stop) {
            this.mUserDict.write(word, config.code);
            this.mUserDict = new UserDict(context, config);
        }
    }

    Trace traceForTypedLetter(Keyboard keyboard, char c, long time) {
        return mDict == null ? null : Trace.createTraceForKey(time, keyboard, c, mDict);
    }

    public void updateUserDictionary(Context context, KeyboardConfig config) {
        this.mUserDict = new UserDict(context, config);
    }

    public void clean() {
        if (this.mDict != null) {
            this.mDict.clean();
            this.mDict = null;
        }
        if (this.mUserDict != null) {
            this.mUserDict.clean();
            this.mUserDict = null;
        }
    }

    private Capital getCapitalization(List<Trace> traces) {
        if (traces.size() == 0) {
            return Capital.None;
        }
        if (!traces.get(0).isCapitalStart()) {
            return Capital.None;
        }
        for (Trace t : traces) {
            if (!t.isCapitalEnd()) {
                return Capital.First;
            }
        }
        return Capital.All;
    }

    private Map<Integer, Character> getExplicitKeys(List<Trace> traces) {
        Map<Integer, Character> keys = new HashMap<>();
        int i = 0;
        for (Trace t : traces) {
            if (t.getKeys().size() > 1) {
                break;
            }
            if (!t.invalidated()) {
                char explicit = t.getKeys().get(0).explicit;
                if (explicit != 0) {
                    keys.put(Integer.valueOf(i), Character.valueOf(explicit));
                }
                i++;
            }
        }
        if (keys.size() == 0) {
            return null;
        }
        return keys;
    }

    public CompletionInfo[] correct(List<Trace> traces, KeyboardConfig config, Keyboard keyboard, String word0, String prefix) {
        this.mForceLower = false;
        SortedSet<Result> results = correct_(traces, config, keyboard, word0, prefix);
        return results2Completions(results);
    }

    private SortedSet<Result> correct_(List<Trace> traces, KeyboardConfig config, Keyboard keyboard, String word0, String prefix) {
        if (this.mDict == null || !this.mDict.loaded || this.mDict.stop || traces.size() == 0) {
            return null;
        }
        long t0 = traces.get(0).getStartTime();
        for (int i = prefix.length() - 1; i >= 0; i--) {
            Trace trace = Trace.createTraceForKey((t0 - 1000) + ((long) (i * 10)), keyboard, prefix.charAt(i), this.mDict);
            if (trace != null) {
                traces.add(0, trace);
            }
        }
        SortedSet<Result> results0 = analyze_(traces, config, word0, false);
        SortedSet<Result> results1 = processResults(results0, traces);
        if (results1 == null) {
            results1 = new TreeSet<>();
        }
        if (results1.size() > 0) {
            return processResults2(results1, word0);
        }
        int start = Math.max(1, prefix == null ? 0 : prefix.length());
        for (int i2 = start; i2 < traces.size() - 1; i2++) {
            Trace t = traces.get(i2);
            char c = t.keys[0].key;
            if ("cvbn".indexOf(c) != -1) {
                Keyboard.Key k = t.getCharKey(Character.valueOf(c));
                int ky = k.y + ((k.height * 2) / MAX_COMBOS);
                int py = t.getPath().get(0).y;
                if (ky < py && i2 + 1 < word0.length()) {
                    results1.addAll(correctSplit(traces, config, keyboard, word0, i2));
                }
            }
        }
        return results1;
    }

    public SortedSet<Result> correctSplit(List<Trace> traces, KeyboardConfig config, Keyboard keyboard, String word0, int split) {
        SortedSet<Result> results1;
        SortedSet<Result> results2 = new TreeSet<>();
        SortedSet<Result> results0 = correct_(traces.subList(0, split), config, keyboard, word0.substring(0, split), "");
        if (results0 != null && results0.size() != 0 && (results1 = correct_(traces.subList(split + 1, traces.size()), config, keyboard, word0.substring(split + 1), "")) != null && results1.size() != 0) {
            int i = Math.min(results0.size(), MAX_COMBOS);
            for (Result r0 : results0) {
                i--;
                if (i <= 0) {
                    break;
                }
                int j = Math.min(results1.size(), MAX_COMBOS);
                for (Result r1 : results1) {
                    int j2 = j - 1;
                    if (j <= 0) {
                        break;
                    }
                    String word = String.valueOf(r0.word) + " " + r1.word;
                    double score = (((double) r0.score) / 1.0E8d) * ((double) r1.score);
                    Result r = new Result((int) score, r0.rankScore, word, r0.index, r0.prefix);
                    results2.add(r);
                    j = j2;
                }
            }
        }
        return results2;
    }

    private static int findNonLetter(String word) {
        if (word == null) {
            return -1;
        }
        int l = word.length();
        for (int i = 0; i < l; i++) {
            if (!Character.isLetter(word.charAt(i))) {
                return i;
            }
        }
        return -1;
    }

    private boolean canSplitDoubleTap(List<Trace> traces) {
        if (traces == null || traces.size() < MAX_COMBOS) {
            return false;
        }
        Trace t0 = traces.get(0);
        Trace t1 = traces.get(1);
        if (t0.isSweep() || t1.isSweep()) {
            return false;
        }
        Trace t2 = traces.get(2);
        if (t0.getEndTime() > t2.getStartTime() || t1.getEndTime() > t2.getStartTime()) {
            return false;
        }
        if (t2.isSweep()) {
            return true;
        }
        if (traces.size() == MAX_COMBOS) {
            return false;
        }
        Trace t3 = traces.get(MAX_COMBOS);
        return t2.getEndTime() > t3.getStartTime();
    }

    public CompletionInfo[] analyze(List<Trace> traces, KeyboardConfig config, boolean forceLower) {
        this.mForceLower = forceLower;
        SortedSet<Result> results0 = analyze2(traces, config);
        SortedSet<Result> results = processResults(results0, traces);
        return results2Completions(results);
    }

    public SortedSet<Result> analyze2(List<Trace> traces, KeyboardConfig config) {
        SortedSet<Result> results = analyze_(traces, config, null, true);
        if (!canSplitDoubleTap(traces)) {
            return results;
        }
        SortedSet<Result> results0 = analyze_(traces.subList(0, 2), config, null, false);
        if (results0 == null || results0.size() == 0) {
            return results;
        }
        SortedSet<Result> results1 = analyze_(traces.subList(2, traces.size()), config, null, false);
        if (results1 == null || results1.size() == 0) {
            return results;
        }
        if (results == null) {
            results = new TreeSet<>();
        }
        int i = Math.min(results0.size(), MAX_COMBOS);
        for (Result r0 : results0) {
            i--;
            if (i <= 0) {
                break;
            }
            int j = Math.min(results1.size(), MAX_COMBOS);
            for (Result r1 : results1) {
                int j2 = j - 1;
                if (j <= 0) {
                    break;
                }
                String word = String.valueOf(r0.word) + " " + r1.word;
                double score = (((double) r0.score) / 1.0E8d) * ((double) r1.score);
                Result r = new Result((int) score, r0.rankScore, word, r0.index, r0.prefix);
                results.add(r);
                j = j2;
            }
        }
        return results;
    }

    public SortedSet<Result> analyze_(List<Trace> traces, KeyboardConfig config, String word0, boolean split) {
        SortedSet<Result> results = null;
        this.wordFound = null;
        if (this.mDict != null && this.mDict.loaded && !this.mDict.stop && traces.size() != 0) {
            results = processDict(this.mDict, traces, config, 0, word0, split);
            if (this.mUserDict != null && this.mUserDict.loaded && !this.mUserDict.stop) {
                results.addAll(processDict(this.mUserDict, traces, config, 1000, word0, split));
            }
        }
        return results;
    }

    private SortedSet<Result> processResults(SortedSet<Result> results, List<Trace> traces) {
        if (results == null) {
            return null;
        }
        Map<Integer, Character> explicits = getExplicitKeys(traces);
        Capital capital = getCapitalization(traces);
        SortedSet<Result> results0 = new TreeSet<>();
        int combos = 0;
        for (Result result : results) {
            if (results0.size() < MAX_COMPLETIONS) {
                String word = result.word;
                if (result.prefix.length() > 0) {
                    int combos2 = combos + 1;
                    if (combos >= MAX_COMBOS) {
                        combos = combos2;
                        continue;
                    } else {
                        word = String.valueOf(String.valueOf(result.prefix)) + word;
                        combos = combos2;
                    }
                }
                if (this.mForceLower) {
                    word = word.toLowerCase();
                } else if (capital == Capital.All) {
                    word = word.toUpperCase();
                } else if (capital == Capital.First) {
                    word = String.valueOf(word.substring(0, 1).toUpperCase()) + word.substring(1);
                }
                result.word = word;
                if (explicits != null) {
                    boolean skip = false;
                    Iterator<Integer> it = explicits.keySet().iterator();
                    while (it.hasNext()) {
                        int i = it.next().intValue();
                        if (i >= word.length() || Character.toLowerCase(word.charAt(i)) != explicits.get(Integer.valueOf(i)).charValue()) {
                            skip = true;
                            break;
                        }
                    }
                    if (skip) {
                        continue;
                    }
                }
                results0.add(result);
            } else {
                return results0;
            }
        }
        return results0;
    }

    private SortedSet<Result> processResults2(SortedSet<Result> results, String word0) {
        if (results == null) {
            return null;
        }
        int nl0 = findNonLetter(word0);
        int l0 = word0.length();
        char c0 = nl0 >= 0 ? word0.charAt(nl0) : (char) 0;
        int promote = 2;
        SortedSet<Result> results0 = new TreeSet<>();
        for (Result result : results) {
            if (nl0 >= 0) {
                int nl = findNonLetter(result.word);
                if (nl0 != nl || c0 != result.word.charAt(nl)) {
                    result.score /= 1000;
                }
            } else if (promote > 0 && l0 == result.word.length() && findNonLetter(result.word) < 0) {
                promote--;
                result.score *= 10;
            }
            results0.add(result);
            if (results0.size() > 50) {
                return results0;
            }
        }
        return results0;
    }

    private CompletionInfo[] results2Completions(SortedSet<Result> results) {
        if (results == null || results.size() == 0) {
            return null;
        }
        List<CompletionInfo> completions = new ArrayList<>();
        for (Result result : results) {
            if (completions.size() >= MAX_COMPLETIONS) {
                break;
            }
            completions.add(new CompletionInfo(result.index, completions.size(), result.word));
        }
        if (completions.size() != 0) {
            return (CompletionInfo[]) completions.toArray(new CompletionInfo[completions.size()]);
        }
        return null;
    }

    // Reconstructed from Engine.smali processDict; see evidence/PORTING-NOTES.md.
    private SortedSet<Result> processDict(Dict dict, List<Trace> traces, KeyboardConfig config, int offset, String word0, boolean split) {
        SortedSet<Result> results = new TreeSet<>();
        Matcher matcher = new Matcher(traces);
        Matcher matcher0 = null;
        String prefix = "";
        if (split && traces.size() > 1) {
            Trace t0 = traces.get(0);
            Trace t1 = traces.get(1);
            List<Trace.TraceKey> keys0 = traces.get(0).getKeys();
            if (keys0.size() == 1 && t0.getEndTime() < t1.getStartTime()) {
                Trace.TraceKey tk = keys0.get(0);
                char key = tk.explicit == 0 ? tk.key : tk.explicit;
                if (config.prefix.containsKey(Character.valueOf(key))) {
                    prefix = config.prefix.get(Character.valueOf(key));
                    matcher0 = new Matcher(traces.subList(1, traces.size()));
                }
            }
        }
        int length = dict.length();
        byte[] word = dict.mWordsN;
        byte[] starts = dict.mStartsN;
        byte[] ends = dict.mEndsN;
        for (int i = 0; i < length; i++) {
            if (matcher.mKeys[starts[i]].isStart && matcher.mKeys[ends[i]].isEnd) {
                int start = dict.mIndexN[i];
                int end = dict.mIndexN[i + 1] - 1;
                int score = matcher.matchWord(word, start, end, i + offset);
                if (score != -1000000) {
                    String word1 = dict.word(i);
                    results.add(new Result(score, 0, word1, i, ""));
                    if (this.wordFound == null && word0 != null && word0.equalsIgnoreCase(word1)) {
                        this.wordFound = word1;
                    }
                    if (results.size() > 200) {
                        break;
                    }
                }
            }
            if (matcher0 != null && matcher0.mKeys[starts[i]].isStart && matcher0.mKeys[ends[i]].isEnd) {
                int start = dict.mIndexN[i];
                int end = dict.mIndexN[i + 1] - 1;
                int score = matcher0.matchWord(word, start, end, i + offset);
                if (score != -1000000) {
                    String word1 = dict.word(i);
                    results.add(new Result(score, 0, word1, i, prefix));
                    if (this.wordFound == null && word0 != null && word0.equalsIgnoreCase(word1)) {
                        this.wordFound = word1;
                    }
                    if (results.size() > 200) {
                        break;
                    }
                }
            }
        }
        matcher.logCounters();
        if (matcher0 != null) {
            matcher0.logCounters();
        }
        return results;
    }
}
