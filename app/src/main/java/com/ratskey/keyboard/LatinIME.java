package com.ratskey.keyboard;

import android.app.AlertDialog;
import android.content.Context;
import android.view.ViewConfiguration;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Point;
import android.graphics.Typeface;
import android.inputmethodservice.InputMethodService;
import android.inputmethodservice.Keyboard;
import android.inputmethodservice.KeyboardView;
import android.media.AudioManager;
import android.os.Message;
import android.os.Vibrator;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.CompletionInfo;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;
import com.google.android.voiceime.VoiceRecognitionTrigger;
import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.xmlpull.v1.XmlPullParserException;

/* JADX INFO: loaded from: classes.dex */
public class LatinIME extends InputMethodService implements KeyboardView.OnKeyboardActionListener, View.OnTouchListener {
    private static /* synthetic */ int[] $SWITCH_TABLE$com$ratskey$keyboard$LatinIME$SweepDirection = null;
    private static /* synthetic */ int[] $SWITCH_TABLE$com$ratskey$keyboard$LatinIME$Toggle = null;
    private static final String CHROME_PACKAGE_PREFIX = "com.android.chrome";
    private static final long FINDEVALUATION_INTERVAL = 250;
    private static final String KINGSOFT_PACKAGE_PREFIX = "cn.wps.";
    private static final int MAX_EVALUATIONS = 64;
    private static final int MAX_GETTEXT_LENGTH = 65536;
    private static final long MIN_DELETE_INTERVAL = 333;
    private static final int NULL = -1000;
    private static final String PREFERENCES_TIPS = "tips";
    private static final String PREFERENCES_TIPS_INDEX = "tips.index3";
    private static final boolean mCompatibilityMode = true;
    public static Toggle mSelectionShift = null;
    private int MAX_TOUCH_MOVE;
    private AudioManager mAudioManager;
    private RelativeLayout mCandidatesView;

    private Engine mEngine;
    private LatinKeyboard mKeyboard;
    private Keyboard mKeyboardAlpha;
    private LatinKeyboardView mKeyboardView;
    private ArabicKeyPopup mArabicPopup;
    private LinearLayout mInputPanel;
    private KeyboardToolbar mToolbar;
    private KeyboardPicker mPicker;
    private final android.util.SparseBooleanArray mUnicodeSearchKeys = new android.util.SparseBooleanArray();
    private String mEmoteReturnPackage;
    private int mEmoteReturnField;
    private LinearLayout mTypingFace;
    private FrameLayout mFaces;
    private KeyboardPalette mAppliedPalette;
    private Vibrator mVibrator;
    private VoiceRecognitionTrigger mVoiceRecognitionTrigger;
    private boolean mIsCompatible = true;
    private boolean mIsChromeMode = false;
    private boolean mIsKingSoft = false;
    private int mStartCounter = 0;
    private boolean mAllowEnd = false;
    private long mForceStartView = 0;
    private LayoutConfig mLayoutConfig = null;
    private KeyboardConfig mKeyboardConfig = null;
    private ThemeConfig mThemeConfig = null;
    private Keyboard mKeyboardSym = null;
    private Keyboard mKeyboardSym2 = null;
    private Keyboard mKeyboardEmo1 = null;
    private Keyboard mKeyboardEmo2 = null;
    private Keyboard mKeyboardPhone = null;
    private Keyboard mKeyboardPhone2 = null;
    private Keyboard mKeyboardNumbers = null;
    private Toggle mShift = Toggle.OFF;
    private boolean mAlt = false;
    private boolean mQwerty = true;
    private boolean mEmoticons = false;
    private boolean mEmoAlt = false;
    private int mInputType = -1;
    private int mImeOptions = -1;
    private int mModifierPointerId = -1;
    private List<Integer> mModifierCodes = new ArrayList();
    private boolean mRevertModifiers = false;
    private boolean mEndInModifier = false;
    private Map<Integer, Integer> mPointerIds = new HashMap();
    private List<Trace> mTraces = new ArrayList();
    private boolean mAutoDotSpace = false;
    private boolean mInjectSpace = false;
    private boolean mEndSentence = false;
    private boolean mForceLower = false;
    private int mIgnoreNextCode = NULL;
    private int mLastPrimaryCode = NULL;
    private long mPrimaryCodeTime = 0;
    private int mPrimaryCodeCounter = 0;
    private int mRepeatCounter = 0;
    private int mShiftCounter = 0;
    private int mPressCounter = 0;
    private long mOnKeyTime = 0;
    private int mOnKeyPrev = 0;
    private boolean mComposingDone = false;
    private int firstExplicitArabicLetterEnd;
    private StringBuilder mComposingText = new StringBuilder();
    private List<Evaluation> mEvaluations = new ArrayList();
    private Evaluation mEvaluation = null;
    private boolean mCandidatesShown = false;
    private boolean mShowOnDelete = false;
    private boolean mRevertOnDelete = false;
    private boolean mResetCandidates = false;
    private int[] mKeyCodes = null;
    private boolean mKeyCodesCapital = false;
    private List<Integer> mExpectUpdate = new ArrayList();
    private int mNewSelStart = 0;
    private int mNewSelEnd = 0;
    private final UIHandler mHandler = new UIHandler(this);
    private LinearLayout mTipView = null;
    private int mTipIndex = -1;
    private int[] mTipIds = {R.string.tip_dot, R.string.tip_ret, R.string.tip_del, R.string.tip_123, R.string.tip_lang, R.string.tip_tutorial};
    private int[] mTipKeyCodes = {46, 10, -5, -2, -120, -120};

    private enum SweepDirection {
        NONE,
        LEFT,
        LEFTUP,
        UP,
        RIGHTUP,
        RIGHT,
        RIGHTDOWN,
        DOWN,
        LEFTDOWN;

        /* JADX INFO: renamed from: values, reason: to resolve conflict with enum method */
        public static SweepDirection[] valuesCustom() {
            SweepDirection[] sweepDirectionArrValuesCustom = values();
            int length = sweepDirectionArrValuesCustom.length;
            SweepDirection[] sweepDirectionArr = new SweepDirection[length];
            System.arraycopy(sweepDirectionArrValuesCustom, 0, sweepDirectionArr, 0, length);
            return sweepDirectionArr;
        }
    }

    private enum Toggle {
        OFF,
        SINGLE,
        ON;

        /* JADX INFO: renamed from: values, reason: to resolve conflict with enum method */
        public static Toggle[] valuesCustom() {
            Toggle[] toggleArrValuesCustom = values();
            int length = toggleArrValuesCustom.length;
            Toggle[] toggleArr = new Toggle[length];
            System.arraycopy(toggleArrValuesCustom, 0, toggleArr, 0, length);
            return toggleArr;
        }
    }

    static /* synthetic */ int[] $SWITCH_TABLE$com$ratskey$keyboard$LatinIME$SweepDirection() {
        int[] iArr = $SWITCH_TABLE$com$ratskey$keyboard$LatinIME$SweepDirection;
        if (iArr == null) {
            iArr = new int[SweepDirection.valuesCustom().length];
            try {
                iArr[SweepDirection.DOWN.ordinal()] = 8;
            } catch (NoSuchFieldError e) {
            }
            try {
                iArr[SweepDirection.LEFT.ordinal()] = 2;
            } catch (NoSuchFieldError e2) {
            }
            try {
                iArr[SweepDirection.LEFTDOWN.ordinal()] = 9;
            } catch (NoSuchFieldError e3) {
            }
            try {
                iArr[SweepDirection.LEFTUP.ordinal()] = 3;
            } catch (NoSuchFieldError e4) {
            }
            try {
                iArr[SweepDirection.NONE.ordinal()] = 1;
            } catch (NoSuchFieldError e5) {
            }
            try {
                iArr[SweepDirection.RIGHT.ordinal()] = 6;
            } catch (NoSuchFieldError e6) {
            }
            try {
                iArr[SweepDirection.RIGHTDOWN.ordinal()] = 7;
            } catch (NoSuchFieldError e7) {
            }
            try {
                iArr[SweepDirection.RIGHTUP.ordinal()] = 5;
            } catch (NoSuchFieldError e8) {
            }
            try {
                iArr[SweepDirection.UP.ordinal()] = 4;
            } catch (NoSuchFieldError e9) {
            }
            $SWITCH_TABLE$com$ratskey$keyboard$LatinIME$SweepDirection = iArr;
        }
        return iArr;
    }

    static /* synthetic */ int[] $SWITCH_TABLE$com$ratskey$keyboard$LatinIME$Toggle() {
        int[] iArr = $SWITCH_TABLE$com$ratskey$keyboard$LatinIME$Toggle;
        if (iArr == null) {
            iArr = new int[Toggle.valuesCustom().length];
            try {
                iArr[Toggle.OFF.ordinal()] = 1;
            } catch (NoSuchFieldError e) {
            }
            try {
                iArr[Toggle.ON.ordinal()] = 3;
            } catch (NoSuchFieldError e2) {
            }
            try {
                iArr[Toggle.SINGLE.ordinal()] = 2;
            } catch (NoSuchFieldError e3) {
            }
            $SWITCH_TABLE$com$ratskey$keyboard$LatinIME$Toggle = iArr;
        }
        return iArr;
    }

    private static class UIHandler extends StaticInnerHandlerWrapper<LatinIME> {
        private static final int MSG_CLEAR_MODIFIERS = 0;
        private static final int MSG_EVALUATE_TRACES = 1;
        private static final int MSG_FIND_EVALUATION = 4;
        private static final int MSG_REPEAT_KEY = 3;
        private static final int MSG_REPLACE_DOUBLE_SPACE = 7;
        private static final int MSG_RESET_LAST_PRIMARY_CODE = 2;
        private static final int MSG_SHOW_KEY_CODES = 6;
        private static final int MSG_TOGGLE_TIP_MARKER = 5;

        private static class RepeatData {
            public int code;
            public int counter;

            public RepeatData(int code, int counter) {
                this.code = code;
                this.counter = counter;
            }
        }

        public UIHandler(LatinIME outerInstance) {
            super(outerInstance);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            LatinIME latinIme = getOuterInstance();
            if (latinIme != null) {
                switch (msg.what) {
                    case MSG_CLEAR_MODIFIERS /* 0 */:
                        latinIme.clearModifiers();
                        break;
                    case MSG_EVALUATE_TRACES /* 1 */:
                        latinIme.evaluateTraces();
                        break;
                    case MSG_RESET_LAST_PRIMARY_CODE /* 2 */:
                        latinIme.resetLastPrimaryCode();
                        break;
                    case MSG_REPEAT_KEY /* 3 */:
                        RepeatData data = (RepeatData) msg.obj;
                        latinIme.onRepeatKey(data.code, data.counter);
                        break;
                    case MSG_FIND_EVALUATION /* 4 */:
                        RepeatData data2 = (RepeatData) msg.obj;
                        latinIme.findEvaluation0(data2.counter);
                        break;
                    case MSG_TOGGLE_TIP_MARKER /* 5 */:
                        latinIme.toggleTipMarker();
                        break;
                    case MSG_SHOW_KEY_CODES /* 6 */:
                        RepeatData data3 = (RepeatData) msg.obj;
                        latinIme.showKeyCodes(data3.counter);
                        break;
                    case MSG_REPLACE_DOUBLE_SPACE /* 7 */:
                        latinIme.replaceDoubleSpace();
                        break;
                }
            }
        }

        public void sendClearModifiers() {
            sendMessage(obtainMessage(MSG_CLEAR_MODIFIERS));
        }

        public void sendEvaluateTraces() {
            sendMessage(obtainMessage(MSG_EVALUATE_TRACES));
        }

        public void sendResetLastPrimaryCode() {
            sendMessage(obtainMessage(MSG_RESET_LAST_PRIMARY_CODE));
        }

        public void sendRepeatKey(int primaryCode, int counter, long delayMillis) {
            sendMessageDelayed(obtainMessage(MSG_REPEAT_KEY, new RepeatData(primaryCode, counter)), delayMillis);
        }

        public void sendFindEvaluation(int counter, long delayMillis) {
            sendMessageDelayed(obtainMessage(MSG_FIND_EVALUATION, new RepeatData(MSG_CLEAR_MODIFIERS, counter)), delayMillis);
        }

        public void sendToggleTipMarker(long delayMillis) {
            sendMessageDelayed(obtainMessage(MSG_TOGGLE_TIP_MARKER), delayMillis);
        }

        public void sendShowKeyCodes(int counter, long delayMillis) {
            sendMessageDelayed(obtainMessage(MSG_SHOW_KEY_CODES, new RepeatData(MSG_CLEAR_MODIFIERS, counter)), delayMillis);
        }

        public void sendReplaceDoubleSpace() {
            sendMessage(obtainMessage(MSG_REPLACE_DOUBLE_SPACE));
        }

    }

    private static class Evaluation {
        public CompletionInfo[] completions;
        public boolean editor;
        public int end;
        public String foundWord;
        public int start;
        public String text;
        public String typedWord;
        public boolean valid;

        private Evaluation() {
            this.typedWord = "";
            this.foundWord = "";
            this.completions = null;
            this.editor = false;
            this.valid = true;
        }

        /* synthetic */ Evaluation(Evaluation evaluation) {
            this();
        }

        public boolean isNewWord() {
            if (this.typedWord == null || this.typedWord.length() == 0) {
                return false;
            }
            return this.foundWord == null || !this.typedWord.equalsIgnoreCase(this.foundWord);
        }

        public boolean isTypedEndNonLetter() {
            if (this.typedWord == null || this.typedWord.length() == 0) {
                return false;
            }
            char c = this.typedWord.charAt(this.typedWord.length() - 1);
            return !Character.isLetter(c) && !isArabicMark(c);
        }

        public char getTypedEnd() {
            if (this.typedWord == null || this.typedWord.length() == 0) {
                return (char) 0;
            }
            return this.typedWord.charAt(this.typedWord.length() - 1);
        }

        public boolean accountsForNonLetter(String word) {
            if (this.typedWord == null || this.typedWord.length() == 0) {
                return false;
            }
            char c0 = this.typedWord.charAt(this.typedWord.length() - 1);
            int wl = word == null ? 0 : word.length();
            if (wl == 0) {
                return false;
            }
            char c1 = word.charAt(wl - 1);
            if (c0 == c1) {
                return true;
            }
            return wl >= 2 && word.charAt(wl + (-2)) == c0;
        }
    }

    @Override // android.inputmethodservice.InputMethodService, android.app.Service
    public void onCreate() {
        super.onCreate();
        Dimens.calc(this);
        this.mVoiceRecognitionTrigger = new VoiceRecognitionTrigger(this);
        LatinKeyboard.loadHeightPreferences(this);
        String currentKeyboard = KeyboardConfig.getCurrentKeyboard(this);
        setKeyboardConfig(currentKeyboard);
        updateLayoutConfig();
        String currentTheme = ThemeConfig.getCurrentTheme(this);
        setThemeConfig(currentTheme);
        this.mAudioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        this.mVibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        sendToggleTipMarker();
    }

    private LinearLayout createTip(String font) {
        LayoutInflater inflater = (LayoutInflater) getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        LinearLayout tip = (LinearLayout) inflater.inflate(R.layout.tip, (ViewGroup) null);
        TextView tv = (TextView) tip.findViewById(R.id.textTip);
        if (font.equals("latin")) {
            Typeface face = Typeface.createFromAsset(getAssets(), "fonts/KOMTXT__.ttf");
            tv.setTypeface(face);
        }
        return tip;
    }

    private void setTipText(LinearLayout tip, int string) {
        CharSequence text = getResources().getText(string).toString();
        TextView tv = (TextView) tip.findViewById(R.id.textTip);
        tv.setText(text);
    }

    private void setDrawTip() {
        if (this.mKeyboardView != null) {
            int code = getTipIndex() < this.mTipKeyCodes.length ? this.mTipKeyCodes[getTipIndex()] : 0;
            this.mKeyboardView.setDrawTip(isPasswordField() ? null : this.mTipView, code);
        }
    }

    private void nextTip() {
        int index = getTipIndex();
        if (index < this.mTipIds.length) {
            this.mTipIndex++;
            SharedPreferences preferences = getSharedPreferences(PREFERENCES_TIPS, 0);
            preferences.edit().putInt(PREFERENCES_TIPS_INDEX, this.mTipIndex).commit();
        }
    }

    private int getTipIndex() {
        if (this.mTipIndex < 0) {
            SharedPreferences preferences = getSharedPreferences(PREFERENCES_TIPS, 0);
            this.mTipIndex = preferences.getInt(PREFERENCES_TIPS_INDEX, 0);
        }
        return this.mTipIndex;
    }

    private int getTipId() {
        int index = getTipIndex();
        if (index >= this.mTipIds.length) {
            return -1;
        }
        return this.mTipIds[this.mTipIndex];
    }

    private void sendToggleTipMarker() {
        if (getTipIndex() < this.mTipKeyCodes.length) {
            this.mHandler.sendToggleTipMarker(500L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void toggleTipMarker() {
        if (this.mKeyboardView != null) {
            this.mKeyboardView.toggleMarker();
        }
        sendToggleTipMarker();
    }

    private void setThemeConfig(String name) {
        try {
            this.mThemeConfig = ThemeConfig.getTheme(this, name);
        } catch (IOException e) {
            e.printStackTrace();
        } catch (XmlPullParserException e2) {
            e2.printStackTrace();
        }
    }

    private void updateLayoutConfig() {
        try {
            String currentLayout = LayoutConfig.getCurrentLayout(this);
            this.mLayoutConfig = LayoutConfig.getLayout(this, currentLayout);
        } catch (IOException e) {
            e.printStackTrace();
        } catch (XmlPullParserException e2) {
            e2.printStackTrace();
        }
    }

    private void setKeyboardConfig(String name) {
        try {
            KeyboardConfig.setCurrentKeyboard(this, name);
            this.mKeyboardConfig = KeyboardConfig.getKeyboard(this, name);
            InputStream words = getResources().openRawResource(this.mKeyboardConfig.dictionary);
            if (this.mEngine != null) {
                this.mEngine.clean();
                this.mEngine = null;
            }
            this.mEngine = new Engine(this, words, this.mKeyboardConfig);
        } catch (IOException e1) {
            e1.printStackTrace();
        } catch (XmlPullParserException e2) {
            e2.printStackTrace();
        }
    }

    @Override // android.inputmethodservice.InputMethodService
    public void onInitializeInterface() {
        super.onInitializeInterface();
        setKeyboards();
    }

    private void setKeyboards() {
        LayoutConfig lc = this.mLayoutConfig;
        KeyboardConfig kc = this.mKeyboardConfig;
        int layout = (!kc.latin || lc.layout <= 0) ? kc.qwerty : lc.layout;
        int alpha = (!kc.latin || lc.alpha <= 0) ? kc.alpha : lc.alpha;
        this.mKeyboard = new LatinKeyboard(this, layout);
        this.mKeyboardAlpha = new LatinKeyboard(this, alpha);
        this.mKeyboardSym = null;
        this.mKeyboardSym2 = null;
        this.mKeyboardEmo1 = null;
        this.mKeyboardEmo2 = null;
        this.mKeyboardPhone = null;
        this.mKeyboardPhone2 = null;
        this.mKeyboardNumbers = null;
        this.MAX_TOUCH_MOVE = this.mKeyboard.getKeys().get(0).height * 2;
    }

    @Override // android.inputmethodservice.InputMethodService
    public void onBindInput() {
        super.onBindInput();
        if (this.mEngine != null) {
            this.mEngine.updateUserDictionary(this, this.mKeyboardConfig);
        }
    }

    @Override // android.inputmethodservice.InputMethodService
    public void onUnbindInput() {
        super.onUnbindInput();
    }

    public boolean isForceStartView() {
        return this.mForceStartView > 0 && this.mForceStartView + 1000 < System.currentTimeMillis();
    }

    @Override // android.inputmethodservice.InputMethodService
    public void onStartInput(EditorInfo attribute, boolean restarting) {
        boolean previousPassword = isPasswordField();
        super.onStartInput(attribute, restarting);
        if (previousPassword || EditorInputPolicy.isPassword(attribute.inputType)) {
            clearSensitiveEditorState();
        }
        closePicker();
        if (this.mThemeConfig != null) {
            String currentTheme = ThemeConfig.getCurrentTheme(this);
            KeyboardPalette palette = KeyboardPalette.active(this);
            if (!currentTheme.equals(this.mThemeConfig.name) || !palette.sameColors(mAppliedPalette)) {
                View oldView = this.mInputPanel;
                View view = createInputView();
                if (view != null && view != oldView) {
                    setInputView(view);
                }
            }
        }
        this.mIsCompatible = true;
        this.mIsChromeMode = isChromeMode(attribute.packageName, attribute.inputType);
        this.mIsKingSoft = attribute.packageName != null && attribute.packageName.startsWith(KINGSOFT_PACKAGE_PREFIX);
        if (!restarting) {
            int start = this.mIsKingSoft ? attribute.initialSelEnd : attribute.initialSelStart;
            int end = attribute.initialSelEnd;
            syncSelection(start, end);
            resetAutoFlags();
            this.mExpectUpdate.clear();
        }
        this.mImeOptions = attribute.imeOptions;
        if (this.mInputType != attribute.inputType || previousPassword) {
            this.mInputType = attribute.inputType;
            this.mEmoticons = false;
            this.mEmoAlt = false;
            this.mQwerty = true;
            this.mAlt = false;
            this.mShift = Toggle.OFF;
            setKeyboard();
        }
    }

    // Discard old editor bookkeeping without writing to the newly focused editor.
    private void clearSensitiveEditorState() {
        mHandler.removeCallbacksAndMessages(null);
        mStartCounter++;
        mPrimaryCodeCounter++;
        mPressCounter++;
        mPrimaryCodeTime = 0;
        mLastPrimaryCode = NULL;
        mIgnoreNextCode = NULL;
        mOnKeyTime = 0;
        mOnKeyPrev = 0;
        mKeyCodes = null;
        mKeyCodesCapital = false;
        mPointerIds.clear();
        mModifierCodes.clear();
        mModifierPointerId = -1;
        mRevertModifiers = false;
        mEndInModifier = false;
        mTraces.clear();
        mEvaluations.clear();
        mExpectUpdate.clear();
        mComposingDone = false;
        clearComposingBuffer();
        mAllowEnd = false;
        mResetCandidates = false;
        mShift = Toggle.OFF;
        resetAutoFlags();
        resetCandidates();
        cancelSpaceHold();
        releaseLanguageKey();
        if (mArabicPopup != null) mArabicPopup.cancel();
        if (mKeyboardView != null) {
            mKeyboardView.removeCallbacks(openShiftMenu);
            mKeyboardView.closing();
            mKeyboardView.updateKeys(true);
            mKeyboardView.setDrawDotSweep(-1);
        }
        shiftBeforeHold = null;
        languageTouch = false;
    }

    private boolean isPasswordField() {
        return EditorInputPolicy.isPassword(mInputType);
    }

    private void resetAutoFlags() {
        this.mAutoDotSpace = false;
        this.mInjectSpace = false;
        this.mEndSentence = false;
        mSelectionShift = null;
        setCompoundMode(false);
    }

    private String getWordBeforeCursor(boolean skip, boolean digits) {
        CharSequence cs = getTextBeforeCursor(32);
        if (cs.length() == 0) {
            return "";
        }
        int end = cs.length();
        int i = end - 1;
        if (skip) {
            while (i > 0 && !Character.isLetter(cs.charAt(i)) && (!digits || !Character.isDigit(cs.charAt(i)))) {
                i--;
            }
        }
        while (i > 0 && ((digits && Character.isDigit(cs.charAt(i))) || isComposingChar(cs.charAt(i)))) {
            i--;
        }
        while (i < end && !isComposingCharStart(cs.charAt(i)) && (!digits || !Character.isDigit(cs.charAt(i)))) {
            i++;
        }
        if (i >= end) {
            return "";
        }
        return cs.subSequence(i, end).toString();
    }

    private String getWordAfterCursor(boolean skip, boolean digits) {
        CharSequence cs = getTextAfterCursor(32);
        if (cs.length() == 0) {
            return "";
        }
        int end = cs.length();
        int i = 0;
        if (skip) {
            while (i < end && !Character.isLetter(cs.charAt(i)) && (!digits || !Character.isDigit(cs.charAt(i)))) {
                i++;
            }
        }
        while (i < end && ((digits && Character.isDigit(cs.charAt(i))) || isComposingChar(cs.charAt(i)))) {
            i++;
        }
        while (i < end && i >= 0 && !isComposingEnd(cs.charAt(i)) && (!digits || !Character.isDigit(cs.charAt(i)))) {
            i--;
        }
        if (i < 0) {
            return "";
        }
        if (i >= end) {
            return cs.toString();
        }
        return cs.subSequence(0, i + 1).toString();
    }

    private void deleteWord(boolean bothSides) {
        String word0;
        int len0;
        if (this.mIsCompatible) {
            finishComposing();
            this.mShowOnDelete = false;
            String word1 = null;
            int len1 = 0;
            if (bothSides) {
                word0 = getWordBeforeCursor(false, true);
                len0 = word0.length();
                if (len0 == 0) {
                    word0 = getWordBeforeCursor(true, true);
                    len0 = word0.length();
                } else {
                    word1 = getWordAfterCursor(false, true);
                    len1 = word1.length();
                }
            } else {
                word0 = getWordBeforeCursor(true, true);
                len0 = word0.length();
            }
            int start = this.mNewSelEnd - len0;
            int end = this.mNewSelEnd + len1;
            if (bothSides && this.mEvaluations.size() != 0) {
                String word = String.valueOf(word0) + word1;
                Evaluation e = this.mEvaluations.get(0);
                if (e.start > start && e.end <= end) {
                    word = word.substring(e.start - start, e.end - start);
                }
                if (word.equals(e.text)) {
                    start = e.start;
                }
            }
            IC().deleteSurroundingText(this.mNewSelEnd - start, end - this.mNewSelEnd);
            fixEvaluationsOffset(start - end);
            addExpected(start);
        }
    }

    private CharSequence getTextBeforeCursor(int length) {
        if (isPasswordField()) return "";
        CharSequence cs;
        return (IC() == null || (cs = IC().getTextBeforeCursor(length, 0)) == null) ? new StringBuffer() : cs;
    }

    private CharSequence getTextAfterCursor(int length) {
        if (isPasswordField()) return "";
        CharSequence cs;
        return (IC() == null || (cs = IC().getTextAfterCursor(length, 0)) == null) ? new StringBuffer() : cs;
    }

    private boolean isAutoSpace() {
        int var = this.mInputType & 4080;
        return var != 16 && var != 32 && isAutoTextAllowed() && MainSettings.getAutoSpace(this);
    }

    private boolean isAutoCap() {
        int var = this.mInputType & 4080;
        return var != 16 && var != 32 && isAutoTextAllowed() && MainSettings.getAutoCap(this);
    }

    @Override // android.inputmethodservice.InputMethodService
    public View onCreateInputView() {
        super.onCreateInputView();
        return createInputView();
    }

    private View createInputView() {
        String currentTheme = ThemeConfig.getCurrentTheme(this);
        setThemeConfig(currentTheme);
        if (this.mThemeConfig == null) {
            return this.mInputPanel;
        }
        cancelSpaceHold();
        if (mArabicPopup != null) mArabicPopup.cancel();
        this.mKeyboardView = (LatinKeyboardView) getLayoutInflater().inflate(this.mThemeConfig.layout, (ViewGroup) null);
        mArabicPopup = new ArabicKeyPopup(mKeyboardView, new ArabicKeyPopup.Listener() {
            @Override public void onHold(int pointerId, long downTime, float x, float y) {
                Trace trace = getTraceById(pointerId);
                if (trace != null) trace.invalidate();
                mPointerIds.remove(pointerId);
                mPrimaryCodeCounter++;
                resetLastPrimaryCode();
                mKeyboardView.cancelHeldKey(downTime, x, y);
            }
            @Override public void onChoose(String text) {
                insertArabicAlternate(text);
            }
        });
        this.mKeyboardView.setOnKeyboardActionListener(this);
        this.mKeyboardView.setOnTouchListener(this);
        this.mKeyboardView.setPreviewEnabled(false);
        this.mKeyboardView.setBackgroundResource(this.mThemeConfig.drawable);
        setKeyboard();
        mToolbar = new KeyboardToolbar(this, new KeyboardToolbar.Actions() {
            @Override public void onOpenPicker() { openPicker(false); }
            @Override public void onCopy() { copySelection(); }
            @Override public void onPaste() { pasteFromEditor(); }
        });
        mAppliedPalette = KeyboardPalette.active(this);
        mPicker = null;
        mInputPanel = new LinearLayout(this);
        mInputPanel.setBackground(GradientPaint.background(mAppliedPalette.deck,mAppliedPalette.deckGradient));
        mInputPanel.setOrientation(LinearLayout.VERTICAL);
        mFaces = new FrameLayout(this);
        mTypingFace = new LinearLayout(this);
        mTypingFace.setOrientation(LinearLayout.VERTICAL);
        // All pointers in a typing gesture stay with the first finger's target.
        mInputPanel.setMotionEventSplittingEnabled(false);
        mFaces.setMotionEventSplittingEnabled(false);
        mTypingFace.setMotionEventSplittingEnabled(false);
        FrameLayout actions = new FrameLayout(this);
        actions.addView(mToolbar);
        createCandidateStrip();
        actions.addView(mCandidatesView);
        showCandidatesView(false);
        mTypingFace.addView(actions, -1, Math.round(48 * getResources().getDisplayMetrics().density));
        mTypingFace.addView(mKeyboardView, -1, -2);
        mTypingFace.addOnLayoutChangeListener((face, l, t, r, b, oldL, oldT, oldR, oldB) -> {
            if (face == mTypingFace && mPicker != null && mPicker.getLayoutParams().height != b - t) {
                mPicker.getLayoutParams().height = b - t;
                mPicker.requestLayout();
            }
        });
        mFaces.addView(mTypingFace, -1, -2);
        mInputPanel.addView(mFaces, -1, -2);
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            mInputPanel.addOnLayoutChangeListener((panel, l, t, r, b, oldL, oldT, oldR, oldB) ->
                    fitNavigationBar(panel));
            mInputPanel.setOnApplyWindowInsetsListener((panel, insets) -> {
                panel.post(() -> fitNavigationBar(panel));
                return insets;
            });
        }
        return mInputPanel;
    }

    @android.annotation.TargetApi(30)
    private static void fitNavigationBar(View panel) {
        android.view.WindowInsets insets = panel.getRootWindowInsets();
        if (insets == null || !panel.isLaidOut()) return;
        int barHeight = insets.getInsets(android.view.WindowInsets.Type.navigationBars()
                | android.view.WindowInsets.Type.captionBar()).bottom;
        // Some IME hosts already reserve this space. Pad only the actual overlap.
        int[] location = new int[2];
        panel.getLocationInWindow(location);
        int distanceFromBottom = panel.getRootView().getHeight() - location[1] - panel.getHeight();
        int overlap = Math.max(0, barHeight - Math.max(0, distanceFromBottom));
        if (panel.getPaddingBottom() != overlap) panel.setPadding(0, 0, 0, overlap);
    }

    private void openPicker(boolean emotes) {
        if (mPicker == null) {
            mPicker = new KeyboardPicker(this, new KeyboardPicker.Actions() {
                @Override public boolean onInsert(String text) {
                    return mPicker != null && mPicker.isShown() && insertPickerText(text);
                }
                @Override public boolean canRecordEmojiRecent() {
                    return getCurrentInputEditorInfo() != null && !isPasswordField()
                            && EditorInputPolicy.allowsLearning(mImeOptions);
                }
                @Override public void onClose() { closePicker(); }
                @Override public View createQueryKeyboard(PickerQueryKeyboard.TextSink append,
                        Runnable delete, Runnable submit) {
                    LatinKeyboardView view = (LatinKeyboardView) getLayoutInflater().inflate(mThemeConfig.layout, null);
                    view.setBackgroundResource(mThemeConfig.drawable);
                    int layout = (!mKeyboardConfig.latin || mLayoutConfig.layout <= 0)
                            ? mKeyboardConfig.qwerty : mLayoutConfig.layout;
                    new PickerQueryKeyboard(view, new LatinKeyboard(LatinIME.this, layout),
                            new LatinKeyboard(LatinIME.this, R.xml.kbd_alt),
                            new LatinKeyboard(LatinIME.this, R.xml.kbd_alt2), append, delete, submit);
                    return view;
                }
                @Override public void onAddEmote() {
                    EditorInfo host = getCurrentInputEditorInfo();
                    if (host == null || "com.ratskey.keyboard.CUSTOM_EMOTE_EDITOR".equals(host.privateImeOptions)) return;
                    mEmoteReturnPackage = host.packageName;
                    mEmoteReturnField = host.fieldId;
                    startActivity(new Intent(LatinIME.this, CustomEmoteActivity.class)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                }
            });
            mFaces.addView(mPicker, -1, -1);
        }
        // The hidden face still sets the frame's measured height. Constrain the grid
        // to that height even when its adapter contains hundreds of entries.
        mPicker.getLayoutParams().height = mTypingFace.getHeight();
        if (emotes) mPicker.showEmotes();
        else mPicker.showEmoji();
        mTypingFace.setVisibility(View.INVISIBLE);
        mPicker.setVisibility(View.VISIBLE);
        mPicker.requestLayout();
    }

    private boolean closePicker() {
        if (mPicker == null || mPicker.getVisibility() != View.VISIBLE) return false;
        mPicker.setVisibility(View.GONE);
        mPicker.endSession();
        mTypingFace.setVisibility(View.VISIBLE);
        return true;
    }

    private boolean insertPickerText(String text) {
        InputConnection editor = IC();
        if (editor == null) return false;
        editor.beginBatchEdit();
        try {
            resetCombo();
            int start = Math.min(mNewSelStart, mNewSelEnd);
            if (editor.commitText(text, 1)) {
                if (mNewSelStart == mNewSelEnd) {
                    fixEvaluationsOffset(text.length());
                } else {
                    mEvaluations.clear();
                }
                addExpected(start + text.length());
                return true;
            } else {
                toolbarMessage(R.string.editor_action_unavailable);
                return false;
            }
        } finally {
            editor.endBatchEdit();
        }
    }

    private void copySelection() {
        if (isPasswordField()) return;
        InputConnection editor = IC();
        if (editor == null) return;
        if (mNewSelStart == mNewSelEnd && android.text.TextUtils.isEmpty(editor.getSelectedText(0))) {
            toolbarMessage(R.string.select_text_to_copy);
        } else if (!editor.performContextMenuAction(android.R.id.copy)) {
            toolbarMessage(R.string.editor_action_unavailable);
        }
    }

    private void pasteFromEditor() {
        InputConnection editor = IC();
        if (editor == null) return;
        editor.beginBatchEdit();
        try {
            resetCombo();
            if (editor.performContextMenuAction(android.R.id.paste)) {
                // Editors can paste rich content. Their selection callbacks give the actual offsets.
                mEvaluations.clear();
                mExpectUpdate.clear();
            } else {
                toolbarMessage(R.string.editor_action_unavailable);
            }
        } finally {
            editor.endBatchEdit();
        }
    }

    private void toolbarMessage(int message) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show();
    }

    private void createCandidateStrip() {
        this.mCandidatesView = (RelativeLayout) getLayoutInflater().inflate(R.layout.candidates_view, (ViewGroup) null);
        if (getTipId() >= 0 && this.mKeyboardConfig != null) {
            if (this.mTipView != null) {
                Utils.unbindDrawables(this.mTipView);
                this.mTipView = null;
            }
            this.mTipView = createTip(this.mKeyboardConfig.font);
        }
        LinearLayout layout = (LinearLayout) this.mCandidatesView.findViewById(R.id.no_words);
        layout.setOnClickListener(new View.OnClickListener() { // from class: com.ratskey.keyboard.LatinIME.1
            @Override // android.view.View.OnClickListener
            public void onClick(View v) {
                LatinIME.this.hideCandidatesView();
            }
        });
        LinearLayout layout2 = (LinearLayout) this.mCandidatesView.findViewById(R.id.new_word);
        layout2.setOnClickListener(new View.OnClickListener() { // from class: com.ratskey.keyboard.LatinIME.2
            @Override // android.view.View.OnClickListener
            public void onClick(View v) {
                LatinIME.this.onClickNewWord(v);
            }
        });
        LinearLayout layout3 = (LinearLayout) this.mCandidatesView.findViewById(R.id.add_word);
        layout3.setOnClickListener(new View.OnClickListener() { // from class: com.ratskey.keyboard.LatinIME.3
            @Override // android.view.View.OnClickListener
            public void onClick(View v) {
                LatinIME.this.onClickSaveWord(v);
            }
        });
        LinearLayout layout4 = (LinearLayout) this.mCandidatesView.findViewById(R.id.candidates);
        int end = layout4.getChildCount();
        for (int i = 0; i < end; i++) {
            LinearLayout layout0 = (LinearLayout) layout4.getChildAt(i);
            layout0.setOnClickListener(new View.OnClickListener() { // from class: com.ratskey.keyboard.LatinIME.4
                @Override // android.view.View.OnClickListener
                public void onClick(View v) {
                    LatinIME.this.onClickCandidate(v);
                }
            });
        }
        mCandidatesView.setBackground(GradientPaint.background(mAppliedPalette.deck,mAppliedPalette.deckGradient));
        styleCandidates(mCandidatesView);
    }

    private void styleCandidates(View view) {
        if (view instanceof TextView) {
            TextView label = (TextView) view;
            label.setTextColor(label.getTypeface() != null && label.getTypeface().isBold()
                    ? mAppliedPalette.accent : mAppliedPalette.text);
        } else if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) styleCandidates(group.getChildAt(i));
        }
    }

    public void onClickCandidate(View v) {
        if (isPasswordField()) return;
        LinearLayout layout = (LinearLayout) v;
        TextView textview = (TextView) layout.getChildAt(0);
        CharSequence text = textview.getText();
        if (this.mEvaluation != null && this.mEvaluation.completions != null) {
            for (int i = 0; i < this.mEvaluation.completions.length; i++) {
                CompletionInfo completion = this.mEvaluation.completions[i];
                CharSequence label = getCompletionLabel(completion);
                if (text.toString().equals(shift(label.toString()))) {
                    commitCandidate(this.mEvaluation, i);
                    resetCandidates();
                    triggerRevertModifiers();
                    return;
                }
            }
            return;
        }
        char c = text.charAt(0);
        deleteKey();
        onKey(c, null);
        setTraceKey(c);
    }

    public void onClickNewWord(View v) {
        if (isPasswordField()) return;
        Evaluation e = this.mEvaluation;
        if (e != null && e.typedWord != null && e.typedWord.length() != 0) {
            if (!e.isTypedEndNonLetter() || e.accountsForNonLetter(e.text)) {
                setComposingText0(e.start, shift(e.typedWord), getNewCursorPosition());
            } else {
                String word = shift(e.typedWord.substring(0, e.typedWord.length() - 1));
                setComposingText0(e.start, word, getNewCursorPosition());
                IC().setComposingRegion(e.start, e.start + e.typedWord.length());
            }
            triggerRevertModifiers();
            if (e.isNewWord() && EditorInputPolicy.allowsLearning(mImeOptions)) {
                showAddWordMessage();
            } else {
                finishComposing();
                resetCandidates();
            }
        }
    }

    private int getNewCursorPosition() {
        int end;
        if (this.mEvaluation != null && (end = this.mEvaluation.start + this.mComposingText.length()) < this.mNewSelStart) {
            return (this.mNewSelStart + 1) - end;
        }
        return 1;
    }

    public void onClickSaveWord(View v) {
        if (isPasswordField() || !EditorInputPolicy.allowsLearning(mImeOptions)) return;
        if (this.mEvaluation != null && this.mEvaluation.isNewWord()) {
            this.mEngine.addWord(this, this.mKeyboardConfig, shift(this.mEvaluation.typedWord));
            finishComposing();
            resetCandidates();
        }
    }

    private void setTraceKey(char c) {
        for (int i = this.mTraces.size() - 1; i >= 0; i--) {
            Trace t = this.mTraces.get(i);
            if (t.ended() && !t.invalidated()) {
                Trace.TraceKey tk = t.getKeys().get(0);
                tk.explicit = Character.toLowerCase(c);
                return;
            }
        }
    }

    @Override // android.inputmethodservice.InputMethodService
    public void onStartInputView(EditorInfo attribute, boolean restarting) {
        super.onStartInputView(attribute, restarting);
        if (isPasswordField()) {
            syncSelection(attribute.initialSelStart, attribute.initialSelEnd);
            startView();
            setShiftState(mShift);
            setDrawTip();
            return;
        }
        if (this.mVoiceRecognitionTrigger != null) {
            this.mVoiceRecognitionTrigger.onStartInputView();
        }
        if (this.mTipView != null && getTipId() >= 0 && isSwipeKeyboardActive()) {
            setTipText(this.mTipView, getTipId());
            setDrawTip();
        }
        long t0 = System.currentTimeMillis();
        int pos = 0;
        for (int length = 32; length < MAX_GETTEXT_LENGTH; length *= 2) {
            pos = getTextBeforeCursor(length).length();
            if (pos >= length) {
                if (System.currentTimeMillis() - t0 > 200) {
                    pos = 0;
                    break;
                }
            } else {
                syncSelection(pos, pos);
                break;
            }
        }
        if (this.mShift != Toggle.ON && isAutoCap()) {
            this.mShift = this.mNewSelStart == 0 ? Toggle.SINGLE : Toggle.OFF;
        }
        setShiftState(this.mShift);
        if (!isExpectedUpdate(pos)) {
            resetAutoFlags();
        }
        if (!restarting || isForceStartView()) {
            this.mForceStartView = 0L;
            startView();
        } else if (!isExpectedUpdate(pos)) {
            resetTraces();
            UIHandler uIHandler = this.mHandler;
            int i = this.mStartCounter + 1;
            this.mStartCounter = i;
            uIHandler.sendFindEvaluation(i, FINDEVALUATION_INTERVAL);
        }
        if (mEmoteReturnPackage != null && !"com.ratskey.keyboard.CUSTOM_EMOTE_EDITOR".equals(attribute.privateImeOptions)) {
            boolean returning = mEmoteReturnPackage.equals(attribute.packageName)
                    && mEmoteReturnField == attribute.fieldId;
            mEmoteReturnPackage = null;
            if (returning && mTypingFace != null) {
                mTypingFace.post(() -> {
                    if (getCurrentInputEditorInfo() == attribute && isInputViewShown()) openPicker(true);
                });
            }
        }
    }

    public void findEvaluation0(int counter) {
        if (isPasswordField()) return;
        if (counter == this.mStartCounter) {
            if (this.mIsKingSoft && !this.mAllowEnd) {
                resetCombo();
                return;
            }
            int start = NULL;
            int end = NULL;
            if (this.mEvaluation != null) {
                start = this.mEvaluation.start;
                end = this.mEvaluation.end;
            }
            if (this.mAllowEnd) {
                if (this.mNewSelEnd <= 0 || !findEvaluation(this.mNewSelEnd, start, end, true)) {
                    resetCandidates();
                }
            } else if (this.mNewSelEnd <= 0 || !findEvaluation(this.mNewSelEnd, start, end, false)) {
                resetCombo();
            }
            this.mAllowEnd = false;
        }
    }

    public void startView() {
        boolean layout = false;
        if (this.mLayoutConfig == null || !this.mLayoutConfig.name.equals(LayoutConfig.getCurrentLayout(this))) {
            updateLayoutConfig();
            layout = true;
        }
        if (layout || this.mKeyboardConfig == null || !KeyboardConfig.isKeyboardEnabled(this, this.mKeyboardConfig.name)) {
            String currentKeyboard = KeyboardConfig.getCurrentKeyboard(this);
            setKeyboardConfig(currentKeyboard);
            setKeyboards();
            setKeyboard();
        } else {
            setKeyboard();
            updateSpaceLabel();
        }
        finishComposing();
        resetCandidates();
        resetTraces();
        MainSettings.clearCache();
    }

    @Override // android.inputmethodservice.InputMethodService
    public void onFinishInputView(boolean finishingInput) {
        releaseLanguageKey();
        cancelSpaceHold();
        languageTouch = false;
        if (mArabicPopup != null) mArabicPopup.cancel();
        mKeyboardView.removeCallbacks(openShiftMenu);
        shiftBeforeHold = null;
        closePicker();
        super.onFinishInputView(finishingInput);
        this.mKeyboardView.closing();
    }

    @Override // android.inputmethodservice.InputMethodService
    public void onFinishInput() {
        if (isPasswordField()) clearSensitiveEditorState();
        mUnicodeSearchKeys.clear();
        super.onFinishInput();
    }

    @Override // android.inputmethodservice.InputMethodService, android.inputmethodservice.AbstractInputMethodService, android.app.Service
    public void onDestroy() {
        super.onDestroy();
    }

    @Override // android.inputmethodservice.InputMethodService
    public void onUpdateSelection(int oldSelStart, int oldSelEnd, int newSelStart, int newSelEnd, int candidatesStart, int candidatesEnd) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd);
        if (isPasswordField()) {
            syncSelection(newSelStart, newSelEnd);
            mExpectUpdate.clear();
            return;
        }
        if (this.mKeyboardView != null) {
            if (this.mIsKingSoft) {
                newSelStart = newSelEnd;
            }
            if (newSelStart != newSelEnd) {
                syncSelection(newSelStart, newSelEnd);
                this.mExpectUpdate.clear();
                hideCandidatesView();
                resetCombo();
                return;
            }
            if (newSelEnd != oldSelEnd && !isExpectedUpdate(newSelStart)) {
                syncSelection(newSelStart, newSelEnd);
                triggerRevertModifiers();
                if (this.mShift != Toggle.ON && newSelStart == 0 && isAutoCap()) {
                    this.mShift = Toggle.SINGLE;
                    setShiftState(this.mShift);
                }
                UIHandler uIHandler = this.mHandler;
                int i = this.mStartCounter + 1;
                this.mStartCounter = i;
                uIHandler.sendFindEvaluation(i, FINDEVALUATION_INTERVAL);
            }
        }
    }

    private boolean isExpectedUpdate(int position) {
        while (this.mExpectUpdate.size() > 0) {
            if (position != this.mExpectUpdate.get(0).intValue()) {
                this.mExpectUpdate.remove(0);
            } else {
                return true;
            }
        }
        return false;
    }

    private void syncSelection(int newSelStart, int newSelEnd) {
        this.mNewSelStart = Math.max(0, newSelStart);
        this.mNewSelEnd = Math.max(0, newSelEnd);
    }

    private void resetCombo() {
        resetAutoFlags();
        finishComposing();
        resetCandidates();
        resetTraces();
    }

    private String getText(int start, int pos, int end) {
        for (int i = 0; i < 10; i++) {
            CharSequence cs0 = getTextBeforeCursor(pos - start);
            CharSequence cs1 = getTextAfterCursor(end - pos);
            CharSequence cs2 = getTextBeforeCursor(pos - start);
            if (cs0 != null && cs1 != null && cs0.equals(cs2)) {
                return String.valueOf(cs0.toString()) + cs1.toString();
            }
        }
        return "";
    }

    private boolean findEvaluation(int newSelEnd, int candidatesStart, int candidatesEnd, boolean allowEnd) {
        if (isPasswordField()) return false;
        int offset = allowEnd ? 1 : 0;
        for (Evaluation e : this.mEvaluations) {
            if (newSelEnd > e.start && newSelEnd - offset < e.end) {
                String text = getText(e.start, newSelEnd, e.end);
                if (text.equals(e.text)) {
                    if (e.start == candidatesStart && e.end == candidatesEnd) {
                        return true;
                    }
                    resetCombo();
                    addExpected(newSelEnd);
                    showEvaluation(e);
                    return true;
                }
            }
        }
        return false;
    }

    private void showFirstEvaluation() {
        if (this.mEvaluations.size() > 0) {
            showEvaluation(this.mEvaluations.get(0));
        }
    }

    private void showEvaluation(Evaluation e) {
        IC().setComposingRegion(e.start, e.end);
        clearComposingBuffer();
        this.mComposingText.append(e.text);
        this.mComposingDone = true;
        this.mEvaluation = e;
        showCandidates(e, true);
    }

    private InputConnection IC() {
        return getCurrentInputConnection();
    }

    @Override // android.inputmethodservice.InputMethodService
    public boolean onEvaluateFullscreenMode() {
        return !isPasswordField() && super.onEvaluateFullscreenMode() && getResources().getBoolean(R.bool.fullscreen);
    }

    @Override // android.inputmethodservice.InputMethodService, android.view.KeyEvent.Callback
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (mPicker != null && mPicker.isShown() && mPicker.handleUnicodeKey(event)) {
            mUnicodeSearchKeys.put(keyCode, true);
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_BACK && closePicker()) return true;
        return super.onKeyDown(keyCode, event);
    }

    @Override // android.inputmethodservice.InputMethodService, android.view.KeyEvent.Callback
    public boolean onKeyLongPress(int keyCode, KeyEvent event) {
        return super.onKeyLongPress(keyCode, event);
    }

    @Override // android.inputmethodservice.InputMethodService, android.view.KeyEvent.Callback
    public boolean onKeyMultiple(int keyCode, int count, KeyEvent event) {
        return super.onKeyMultiple(keyCode, count, event);
    }

    @Override // android.inputmethodservice.InputMethodService, android.view.KeyEvent.Callback
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (mUnicodeSearchKeys.get(keyCode)) {
            mUnicodeSearchKeys.delete(keyCode);
            return true;
        }
        return super.onKeyUp(keyCode, event);
    }

    @Override // android.inputmethodservice.KeyboardView.OnKeyboardActionListener
    public void onPress(int primaryCode) {
        beep();
        this.mPressCounter++;
        if (primaryCode == -1) {
            this.mShiftCounter = 0;
        } else {
            this.mShiftCounter++;
        }
        if (primaryCode == -111 || primaryCode == -112) {
            this.mPrimaryCodeCounter++;
            this.mLastPrimaryCode = primaryCode;
            this.mPrimaryCodeTime = 0L;
            this.mRepeatCounter = 0;
            this.mHandler.sendRepeatKey(primaryCode, this.mPrimaryCodeCounter, 400L);
            resetAutoFlags();
            return;
        }
        if (isPasswordField() && primaryCode != -5) return;
        if (primaryCode == this.mLastPrimaryCode) {
            if (primaryCode == -5) {
                this.mRepeatCounter = 0;
                this.mHandler.sendRepeatKey(primaryCode, this.mPrimaryCodeCounter, 400L);
            } else if (isTextKeyboard()) {
                if ((primaryCode == 46 && !mKeyboard.isArabicLetterLayout()) || primaryCode == 10) {
                    this.mRepeatCounter = 0;
                    this.mHandler.sendRepeatKey(primaryCode, this.mPrimaryCodeCounter, 400L);
                }
            }
        }
    }

    public void onRepeatKey(int primaryCode, int counter) {
        if (getCurrentInputConnection() != null && primaryCode == this.mLastPrimaryCode && counter == this.mPrimaryCodeCounter) {
            if (primaryCode == -111 || primaryCode == -112) {
                onKey(primaryCode, null);
                this.mHandler.sendRepeatKey(primaryCode, this.mPrimaryCodeCounter, 50L);
                return;
            }
            if (isPasswordField()) {
                if (primaryCode == -5) {
                    onKey(primaryCode, null);
                    mHandler.sendRepeatKey(primaryCode, mPrimaryCodeCounter, 50L);
                }
                return;
            }
            Trace t = getPrimaryTrace();
            if (t != null && !t.isSweep()) {
                if (!isTextKeyboard()) {
                    if (primaryCode == -5) {
                        this.mShowOnDelete = false;
                        onKey(primaryCode, null);
                        this.mHandler.sendRepeatKey(primaryCode, this.mPrimaryCodeCounter, 50L);
                        return;
                    }
                    return;
                }
                this.mRepeatCounter++;
                switch (primaryCode) {
                    case -5:
                        if (this.mRepeatCounter == 1) {
                            resetCandidates();
                            invalidateLastTrace();
                            resetAutoFlags();
                            triggerRevertModifiers();
                            deleteWord(false);
                            this.mIgnoreNextCode = this.mPressCounter + 1;
                            this.mHandler.sendRepeatKey(primaryCode, this.mPrimaryCodeCounter, 600L);
                        } else {
                            onKey(primaryCode, null);
                            this.mHandler.sendRepeatKey(primaryCode, this.mPrimaryCodeCounter, 50L);
                        }
                        break;
                    case 10:
                        invalidateLastTrace();
                        this.mIgnoreNextCode = this.mPressCounter + 1;
                        resetLastPrimaryCode();
                        openPicker(true);
                        break;
                    case 46:
                        if (this.mThemeConfig != null) {
                            this.mKeyboardView.setDrawDotSweep(this.mThemeConfig.dotsweep);
                            this.mKeyboardView.setDotSweepLabels(new int[]{localizePunctuation(44), localizePunctuation(39),
                                    localizePunctuation(63), localizePunctuation(34), localizePunctuation(33), localizePunctuation(46)});
                        }
                        break;
                }
            }
        }
    }

    private void beep() {
        if (this.mAudioManager != null && MainSettings.getBeep(this)) {
            this.mAudioManager.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD);
        }
        if (this.mVibrator != null && MainSettings.getVibrate(this)) {
            this.mVibrator.vibrate(16L);
        }
    }

    private void onMyPress(int primaryCode) {
        boolean z = false;
        switch (primaryCode) {
            case -6:
                if (this.mEmoticons) {
                    this.mEmoAlt = !this.mEmoAlt;
                } else {
                    this.mAlt = !this.mAlt;
                }
                if (!setKeyboard()) {
                    if (this.mEmoticons) {
                        this.mEmoAlt = this.mEmoAlt ? false : true;
                    } else {
                        this.mAlt = this.mAlt ? false : true;
                    }
                }
                break;
            case -2:
                boolean e = this.mEmoticons;
                boolean z2 = e || !this.mQwerty;
                this.mQwerty = z2;
                this.mEmoticons = false;
                if (!setKeyboard()) {
                    if (!e && !this.mQwerty) {
                        z = true;
                    }
                    this.mQwerty = z;
                    this.mEmoticons = e;
                }
                break;
            case -1:
                this.mShift = toggleState(this.mShift);
                setShiftState(this.mShift);
                break;
        }
    }

    private void insertArabicAlternate(String text) {
        if (getCurrentInputConnection() == null) return;
        if (isPasswordField()) {
            IC().commitText(text, 1);
            return;
        }
        if (isComposingDone()) finishComposing();
        long time = android.os.SystemClock.uptimeMillis();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (mEngine != null && Character.isLetter(c)) {
                Trace trace = mEngine.traceForTypedLetter(mKeyboardAlpha, c, time + i);
                if (trace != null) mTraces.add(trace);
            }
            sendLiteralChar(c);
            if (firstExplicitArabicLetterEnd == 0 && Character.isLetter(c) && isComposing()) {
                firstExplicitArabicLetterEnd = mComposingText.length();
            }
            if (!isComposingChar(c)) resetTraces();
        }
    }

    private static boolean isArabicMark(char c) {
        return (c >= '\u064b' && c <= '\u065f') || c == '\u0670';
    }

    private static boolean containsArabicFormatting(String word) {
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            if (c == 'ـ' || isArabicMark(c)) return true;
        }
        return false;
    }

    private int localizePunctuation(int code) {
        if (!"ar".equals(mKeyboardConfig.code)) return code;
        switch (code) {
            case '?': return '؟';
            case ',': return '،';
            case ';': return '؛';
            default: return code;
        }
    }

    private Keyboard.Key languageKey;
    private boolean languageTouch;
    private boolean languageHeld;
    private final Runnable openLanguageChooser = () -> {
        if (languageKey != null && mKeyboardView.isShown()) {
            languageHeld = true;
            chooseTypingLanguage();
        }
    };

    private void toggleRecentLanguage() {
        if (mKeyboardView == null || !mKeyboardView.isShown()) return;
        String previous = KeyboardConfig.previousEnabledKeyboard(this, mKeyboardConfig.name);
        if (previous == null) chooseTypingLanguage();
        else changeTypingLanguage(previous);
    }

    private void releaseLanguageKey() {
        if (mKeyboardView == null) return;
        mKeyboardView.removeCallbacks(openLanguageChooser);
        if (languageKey != null) {
            languageKey.pressed = false;
            mKeyboardView.invalidate();
            languageKey = null;
        }
    }

    // Keep language changes outside KeyboardView's release callback and the swipe recognizer.
    private boolean trackLanguageKey(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            releaseLanguageKey();
            languageTouch = false;
            languageHeld = false;
            Keyboard keyboard = mKeyboardView.getKeyboard();
            if (keyboard == null) return false;
            Keyboard.Key hit = Utils.point2Key(keyboard, new Point((int) event.getX(), (int) event.getY()));
            if (hit == null || hit.codes[0] != -120) return false;
            languageTouch = true;
            languageKey = hit;
            languageKey.pressed = true;
            mKeyboardView.invalidate();
            beep();
            mKeyboardView.postDelayed(openLanguageChooser, android.view.ViewConfiguration.getLongPressTimeout());
            return true;
        }
        if (!languageTouch) return false;
        if (action == MotionEvent.ACTION_POINTER_DOWN || action == MotionEvent.ACTION_CANCEL
                || (languageKey != null && !languageKey.isInside((int) event.getX(), (int) event.getY()))) {
            releaseLanguageKey();
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            boolean tapped = action == MotionEvent.ACTION_UP && languageKey != null && !languageHeld;
            releaseLanguageKey();
            languageTouch = false;
            if (tapped) toggleRecentLanguage();
        }
        return true;
    }

    private int spacePointer = -1;
    private long spaceDownTime;
    private float spaceDownX, spaceDownY, cursorAnchorX;
    private boolean spaceCursorActive;
    private final Runnable beginSpaceCursor = () -> {
        if (spacePointer < 0 || IC() == null || !mKeyboardView.isShown()) return;
        spaceCursorActive = true;
        cursorAnchorX = spaceDownX;
        mPointerIds.remove(spacePointer);
        mPrimaryCodeCounter++;
        resetLastPrimaryCode();
        mKeyboardView.cancelHeldKey(spaceDownTime, spaceDownX, spaceDownY);
        finishComposing();
        resetAutoFlags();
        resetTraces();
        resetCandidates();
        mKeyboardView.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
    };

    private void cancelSpaceHold() {
        if (mKeyboardView != null) mKeyboardView.removeCallbacks(beginSpaceCursor);
        spacePointer = -1;
        spaceCursorActive = false;
    }

    private boolean trackSpaceCursor(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            cancelSpaceHold();
            if (getPrimaryCode((int) event.getX(), (int) event.getY(), true) == 32) {
                spacePointer = event.getPointerId(0);
                spaceDownTime = event.getDownTime();
                spaceDownX = event.getX();
                spaceDownY = event.getY();
                mKeyboardView.postDelayed(beginSpaceCursor, ViewConfiguration.getLongPressTimeout());
            }
            return false;
        }
        if (spacePointer < 0) return false;
        if (action == MotionEvent.ACTION_POINTER_DOWN) {
            // Give the next pointer to the normal multi-touch keyboard immediately.
            cancelSpaceHold();
            return false;
        }
        boolean active = spaceCursorActive;
        if (action == MotionEvent.ACTION_MOVE || action == MotionEvent.ACTION_UP) {
            int index = event.findPointerIndex(spacePointer);
            if (index >= 0) {
                int slop = ViewConfiguration.get(this).getScaledTouchSlop();
                for (int i = 0; i <= event.getHistorySize(); i++) {
                    boolean current = i == event.getHistorySize();
                    float x = current ? event.getX(index) : event.getHistoricalX(index, i);
                    float y = current ? event.getY(index) : event.getHistoricalY(index, i);
                    if (active) {
                        moveSpaceCursor(x);
                    } else if (Math.hypot(x - spaceDownX, y - spaceDownY) > slop) {
                        cancelSpaceHold();
                        return false;
                    }
                }
            }
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) cancelSpaceHold();
        return active;
    }

    private void moveSpaceCursor(float x) {
        float step = 12 * getResources().getDisplayMetrics().density;
        int count = (int) ((x - cursorAnchorX) / step);
        // The editor resolves visual movement for bidi text and grapheme clusters.
        int key = count < 0 ? KeyEvent.KEYCODE_DPAD_LEFT : KeyEvent.KEYCODE_DPAD_RIGHT;
        for (int i = 0; i < Math.abs(count); i++) sendDownUpKeyEvents(key);
        cursorAnchorX += count * step;
    }

    private Toggle shiftBeforeHold;
    private final Runnable openShiftMenu = () -> {
        if (shiftBeforeHold == null || mKeyboardView == null || !mKeyboardView.isShown()) return;
        mShift = shiftBeforeHold;
        setShiftState(mShift);
        shiftBeforeHold = null;
        invalidateLastTrace();
        createInfoDialog();
    };

    private void trackShiftMenu(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_MOVE && shiftBeforeHold == null) return;
        boolean onShift = (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE)
                && event.getPointerCount() == 1
                && getPrimaryCode((int) event.getX(), (int) event.getY(), false) == -1;
        if (onShift && action == MotionEvent.ACTION_DOWN) {
            shiftBeforeHold = mShift;
            mKeyboardView.postDelayed(openShiftMenu, android.view.ViewConfiguration.getLongPressTimeout());
        } else if (!onShift && shiftBeforeHold != null) {
            mKeyboardView.removeCallbacks(openShiftMenu);
            shiftBeforeHold = null;
        }
    }

    private void chooseTypingLanguage() {
        List<String> names = KeyboardConfig.getKeyboards(this);
        String[] labels = new String[names.size()];
        try {
            for (int i = 0; i < names.size(); i++) {
                labels[i] = KeyboardConfig.getKeyboard(this, names.get(i)).label;
            }
        } catch (IOException | XmlPullParserException e) {
            throw new IllegalStateException("Invalid packaged language", e);
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert);
        builder.setTitle(R.string.km_switch_language);
        builder.setSingleChoiceItems(labels, names.indexOf(mKeyboardConfig.name), (dialog, item) -> {
            String name = names.get(item);
            dialog.dismiss();
            if (name.equals(mKeyboardConfig.name)) return;
            KeyboardConfig.setKeyboardEnabled(this, name, true);
            changeTypingLanguage(name);
        });
        builder.setNegativeButton(android.R.string.cancel, null);
        builder.setNeutralButton(R.string.km_keyboard_menu, (dialog, which) -> createInfoDialog());
        showDialog(builder);
    }

    private void changeTypingLanguage(String name) {
        finishComposing();
        resetCandidates();
        mHandler.removeMessages(UIHandler.MSG_EVALUATE_TRACES);
        mHandler.removeMessages(UIHandler.MSG_CLEAR_MODIFIERS);
        mPrimaryCodeCounter++;
        resetLastPrimaryCode();
        mPointerIds.clear();
        mModifierCodes.clear();
        mModifierPointerId = -1;
        resetTraces();
        mEvaluations.clear();
        mEvaluation = null;
        resetAutoFlags();
        mShift = Toggle.OFF;
        setKeyboardConfig(name);
        setKeyboards();
        setKeyboard();
    }

    private void createInfoDialog() {
        CharSequence[] items = {getText(R.string.km_switch_language),
                getText(R.string.info_settings), getText(R.string.info_tutorial)};
        AlertDialog.Builder builder = new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert);
        builder.setTitle(R.string.info_title);
        builder.setItems(items, (dialog, item) -> {
            if (item == 0) chooseTypingLanguage();
            else startActivity(new Intent(this, item == 1 ? MainSettings.class : Tutorial.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        });
        showDialog(builder);
    }

    private void showDialog(AlertDialog.Builder builder) {
        AlertDialog alert = builder.create();
        Window window = alert.getWindow();
        WindowManager.LayoutParams lp = window.getAttributes();
        lp.token = this.mKeyboardView.getWindowToken();
        lp.type = WindowManager.LayoutParams.TYPE_APPLICATION_ATTACHED_DIALOG;
        window.setAttributes(lp);
        window.addFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
        alert.show();
    }

    private void deleteKey() {
        if (getCurrentInputConnection() != null) {
            resetAutoFlags();
            this.mComposingDone = false;
            if (!isComposing()) {
                sendDownUpKeyEvents(67);
                fixEvaluationsOffset(-1);
                addExpected(this.mNewSelStart - 1);
            } else if (this.mComposingText.length() > 0) {
                this.mComposingText.setLength(this.mComposingText.length() - 1);
                if (firstExplicitArabicLetterEnd > mComposingText.length()) firstExplicitArabicLetterEnd = 0;
                IC().setComposingText(this.mComposingText, 1);
                fixEvaluationsOffset(-1);
                addExpected(this.mNewSelStart - 1);
            }
        }
    }

    @Override // android.inputmethodservice.KeyboardView.OnKeyboardActionListener
    public void onKey(int primaryCode, int[] keyCodes) {
        this.mPressCounter++;
        if (keyCodes != null && keyCodes[0] != -1) {
            primaryCode = keyCodes[0];
        }
        boolean repeat = this.mOnKeyPrev == primaryCode;
        long t0 = System.currentTimeMillis();
        long delta = t0 - this.mOnKeyTime;
        this.mOnKeyTime = t0;
        this.mOnKeyPrev = primaryCode;
        if (this.mPressCounter == this.mIgnoreNextCode && !isEmoticon(primaryCode)) {
            this.mIgnoreNextCode = NULL;
            return;
        }
        this.mIgnoreNextCode = NULL;
        if (isPasswordField() && handlePasswordKey(primaryCode)) return;
        if (!isSweep()) {
            boolean showKeyCodes = Character.isLetter(primaryCode) && keyCodes != null && keyCodes.length > 1 && keyCodes[1] != -1;
            if (this.mPointerIds.size() == 0 && primaryCode != -5 && primaryCode != -1 && !showKeyCodes) {
                resetCandidates();
            }
            switch (primaryCode) {
                case -200:
                    if (this.mVoiceRecognitionTrigger != null) {
                        this.mVoiceRecognitionTrigger.startVoiceRecognition(this.mKeyboardConfig.code);
                    }
                    break;
                case -120:
                    mKeyboardView.post(this::toggleRecentLanguage);
                    break;
                case -112:
                    if (getTextAfterCursor(1).length() > 0) {
                        addExpected(this.mNewSelStart + 1);
                        sendDownUpKeyEvents(22);
                    }
                    break;
                case -111:
                    if (this.mNewSelStart > 0) {
                        addExpected(this.mNewSelStart - 1);
                        sendDownUpKeyEvents(21);
                    }
                    break;
                case -6:
                case -2:
                case -1:
                    break;
                case -5:
                    if (!handleUnintentionalClick(primaryCode, repeat, delta, MIN_DELETE_INTERVAL)) {
                        invalidateLastTrace();
                        if (this.mNewSelEnd <= 0) {
                            sendDownUpKeyEvents(67);
                            break;
                        } else if (this.mRevertOnDelete) {
                            showFirstEvaluation();
                            if (this.mEvaluation != null && this.mEvaluation.typedWord != null) {
                                setComposingText0(this.mEvaluation.start, this.mEvaluation.typedWord, getNewCursorPosition());
                                this.mEvaluation.text = this.mEvaluation.typedWord;
                                this.mEvaluation.end = this.mEvaluation.start + this.mEvaluation.typedWord.length();
                                break;
                            }
                        } else {
                            if (this.mShowOnDelete && getHideCandidates()) {
                                showFirstEvaluation();
                            } else {
                                resetAutoFlags();
                                triggerRevertModifiers();
                                this.mResetCandidates = true;
                                if (this.mComposingText.length() == 0) {
                                    resetTraces();
                                } else {
                                    char c = this.mComposingText.charAt(this.mComposingText.length() - 1);
                                    if (Character.isLetter(c) && !invalidateLastValidTrace()) {
                                        resetTraces();
                                    }
                                }
                                deleteKey();
                            }
                            break;
                        }
                    }
                    break;
                default:
                    if (isComposingDone()) {
                        finishComposing();
                        resetCandidates();
                    }
                    if (primaryCode == 32 && this.mModifierCodes.size() > 0 && this.mModifierCodes.get(0).intValue() == -1 && this.mShiftCounter <= 1) {
                        finishComposing();
                        resetCandidates();
                        resetTraces();
                        resetAutoFlags();
                        setCompoundMode(true);
                        this.mRevertModifiers = true;
                    } else if (primaryCode != 10 || (!isLastTraceSweep() && !handleEnter())) {
                        this.mRevertModifiers = true;
                        boolean capital = this.mShift != Toggle.OFF && Character.isLetter(primaryCode);
                        if (showKeyCodes) {
                            this.mKeyCodes = keyCodes;
                            this.mKeyCodesCapital = capital;
                            this.mHandler.sendShowKeyCodes(this.mPressCounter, 200L);
                        }
                        if (capital) {
                            primaryCode = Character.toUpperCase(primaryCode);
                        }
                        if (isEmoticon(primaryCode)) {
                            sendLabel(primaryCode);
                        } else {
                            sendChar((char) primaryCode);
                        }
                        if (!isComposingChar((char) primaryCode)) {
                            resetTraces();
                        }
                        if (primaryCode == 32) {
                            if (this.mAutoDotSpace) {
                                this.mHandler.sendReplaceDoubleSpace();
                            }
                            this.mAutoDotSpace = !this.mAutoDotSpace;
                        }
                        boolean autoSpace = isSpacer((char) primaryCode) && isAutoSpace();
                        boolean autoCap = isSentenceTerminator((char) primaryCode) && isAutoCap() && this.mShift != Toggle.ON;
                        if (autoCap && autoSpace) {
                            this.mInjectSpace = true;
                            this.mEndSentence = true;
                            this.mShift = Toggle.SINGLE;
                            setShiftState(this.mShift);
                        } else if (autoCap) {
                            this.mEndSentence = true;
                            triggerRevertModifiers();
                        } else if (autoSpace) {
                            this.mInjectSpace = true;
                            triggerRevertModifiers();
                        } else if (this.mEndSentence && isWhiteSpace(primaryCode)) {
                            this.mEndSentence = false;
                            this.mShift = Toggle.SINGLE;
                            setShiftState(this.mShift);
                        } else {
                            this.mEndSentence = false;
                            triggerRevertModifiers();
                        }
                    }
                    break;
            }
        }
    }

    // Explicit key input only: no word composition, correction or automatic spacing.
    private boolean handlePasswordKey(int code) {
        InputConnection editor = IC();
        if (code == -1 || code == -2 || code == -6 || code == -120) return false;
        if (editor == null) return true;
        switch (code) {
            case -5: sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL); return true;
            case -111: sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_LEFT); return true;
            case -112: sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_RIGHT); return true;
            case 10:
                if (!handleEnter()) sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER);
                return true;
            default:
                if (code >= 0 && Character.isValidCodePoint(code)) {
                    int value = mShift == Toggle.OFF ? code : Character.toUpperCase(code);
                    if (mKeyboardConfig.rtl && value <= Character.MAX_VALUE) {
                        value = Utils.flipRtlSymbols((char) value);
                    }
                    editor.commitText(new String(Character.toChars(value)), 1);
                    triggerRevertModifiers();
                } else if (isEmoticon(code)) {
                    Keyboard.Key key = getKey(code);
                    if (key != null && key.label != null) editor.commitText(key.label, 1);
                }
                return true;
        }
    }

    private void sendLabel(int code) {
        Keyboard.Key k = getKey(code);
        if (k != null && k.label != null) {
            CharSequence cs = getTextBeforeCursor(1);
            if (cs.length() > 0 && cs.charAt(0) != '\n') {
                sendChar(' ');
            }
            finishComposing();
            for (int i = 0; i < k.label.length(); i++) {
                char c0 = k.label.charAt(i);
                sendNonComposing(c0);
            }
            this.mInjectSpace = true;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void replaceDoubleSpace() {
        if (isPasswordField()) return;
        CharSequence dotspace = getTextBeforeCursor(3);
        if (dotspace.length() == 3 && dotspace.charAt(2) == ' ' && dotspace.charAt(1) == ' ' && Character.isLetterOrDigit(dotspace.charAt(0))) {
            IC().deleteSurroundingText(2, 0);
            addExpected(this.mNewSelStart - 2);
            IC().commitText(". ", 1);
            addExpected(this.mNewSelStart + 2);
            if (isAutoCap() && this.mShift != Toggle.ON) {
                this.mShift = Toggle.SINGLE;
                setShiftState(this.mShift);
            }
        }
    }

    private boolean handleUnintentionalClick(int primaryCode, boolean repeat, long delta, long timeout) {
        if (this.mLastPrimaryCode == primaryCode && this.mPointerIds.size() <= 1 && (repeat || delta >= MIN_DELETE_INTERVAL)) {
            return false;
        }
        for (int i = this.mTraces.size() - 1; i >= 0; i--) {
            Trace t0 = this.mTraces.get(i);
            if (!t0.invalidated()) {
                Point p0 = t0.getPath().get(0);
                if (getPrimaryCode(p0.x, p0.y, false) == primaryCode) {
                    char c = t0.getKeys().get(0).key;
                    onKey(c, null);
                    this.mOnKeyPrev = primaryCode;
                    return true;
                }
            }
        }
        return true;
    }

    private boolean isWhiteSpace(int code) {
        return Character.isSpaceChar(code) || code == 10;
    }

    private boolean isSentenceTerminator(char c) {
        switch (c) {
            case '!':
            case '.':
            case '?':
            case '؟':
                return true;
            default:
                return false;
        }
    }

    private boolean isSpacer(char c) {
        switch (c) {
            case '!':
            case ',':
            case '،':
            case '؛':
            case '.':
            case ';':
            case '?':
            case '؟':
                return true;
            default:
                return false;
        }
    }

    private void triggerRevertModifiers() {
        if (this.mShift == Toggle.SINGLE && this.mModifierCodes.size() == 0) {
            this.mShift = Toggle.OFF;
            if (this.mQwerty) {
                setShiftState(this.mShift);
                return;
            }
            return;
        }
        this.mRevertModifiers = true;
    }

    private Toggle toggleState(Toggle state) {
        switch ($SWITCH_TABLE$com$ratskey$keyboard$LatinIME$Toggle()[state.ordinal()]) {
            case 1:
                return Toggle.SINGLE;
            case 2:
                return Toggle.ON;
            default:
                return Toggle.OFF;
        }
    }

    private void setCompoundMode(boolean state) {
        Keyboard.Key spaceKey;
        if (this.mForceLower != state) {
            this.mForceLower = state;
            if (this.mKeyboardView != null && (spaceKey = getSpaceKey()) != null) {
                spaceKey.on = state;
                this.mKeyboardView.invalidateAllKeys();
            }
        }
    }

    private void setShiftState(Toggle state) {
        Keyboard.Key shiftKey = getShiftKey();
        if (shiftKey != null) {
            this.mKeyboardView.setShifted(state != Toggle.OFF);
            shiftKey.on = state == Toggle.ON;
        }
    }

    private void setAltState(boolean state) {
        Keyboard.Key altKey = getAltKey();
        if (altKey != null) {
            altKey.on = state;
        }
    }

    private Keyboard.Key getShiftKey() {
        Keyboard keyboard = this.mKeyboardView.getKeyboard();
        int index = keyboard.getShiftKeyIndex();
        if (index < 0) {
            return null;
        }
        return keyboard.getKeys().get(index);
    }

    private Keyboard.Key getAltKey() {
        Keyboard keyboard = this.mKeyboardView.getKeyboard();
        List<Keyboard.Key> modifiers = keyboard.getModifierKeys();
        for (Keyboard.Key key : modifiers) {
            if (key.codes[0] == -6) {
                return key;
            }
        }
        return null;
    }

    private Keyboard.Key getABCKey(Keyboard keyboard) {
        for (Keyboard.Key key : keyboard.getKeys()) {
            if (key.codes.length > 0 && key.codes[0] == -2) {
                return key;
            }
        }
        return null;
    }

    private Keyboard.Key getEnterKey() {
        Keyboard keyboard = this.mKeyboardView.getKeyboard();
        for (Keyboard.Key key : keyboard.getKeys()) {
            if (key.codes.length > 0 && key.codes[0] == 10) {
                return key;
            }
        }
        return null;
    }

    private Keyboard.Key getSpaceKey() {
        Keyboard keyboard = this.mKeyboardView.getKeyboard();
        for (Keyboard.Key key : keyboard.getKeys()) {
            if (key.codes.length > 0 && key.codes[0] == 32) {
                return key;
            }
        }
        return null;
    }

    private Keyboard.Key getKey(int code) {
        Keyboard keyboard = this.mKeyboardView.getKeyboard();
        for (Keyboard.Key key : keyboard.getKeys()) {
            if (key.codes.length > 0 && key.codes[0] == code) {
                return key;
            }
        }
        return null;
    }

    private boolean handleEnter() {
        if (getCurrentInputConnection() == null) {
            return false;
        }
        if (((this.mInputType & 128) == 0 && (this.mImeOptions & 1073741824) > 0) || (this.mInputType & 131072) > 0) {
            return false;
        }
        switch (this.mImeOptions & 255) {
            case 2:
                IC().performEditorAction(2);
                return true;
            case 3:
                IC().performEditorAction(3);
                return true;
            case 4:
                IC().performEditorAction(4);
                return true;
            case 5:
                IC().performEditorAction(5);
                return true;
            case 6:
                IC().performEditorAction(6);
                return true;
            default:
                return false;
        }
    }

    @Override // android.inputmethodservice.KeyboardView.OnKeyboardActionListener
    public void onRelease(int primaryCode) {
        switch (primaryCode) {
            case -112:
            case -111:
                UIHandler uIHandler = this.mHandler;
                int i = this.mStartCounter + 1;
                this.mStartCounter = i;
                uIHandler.sendFindEvaluation(i, 0L);
                break;
            case -6:
                getAltKey().on = getAltState();
                break;
            case -5:
                if (this.mResetCandidates && !this.mShowOnDelete && !this.mRevertOnDelete) {
                    this.mAllowEnd = true;
                    UIHandler uIHandler2 = this.mHandler;
                    int i2 = this.mStartCounter + 1;
                    this.mStartCounter = i2;
                    uIHandler2.sendFindEvaluation(i2, 0L);
                }
                this.mShowOnDelete = false;
                this.mRevertOnDelete = false;
                this.mResetCandidates = false;
                break;
            case -1:
                getShiftKey().on = this.mShift == Toggle.ON;
                break;
            default:
                if (isEmoticon(primaryCode)) {
                    this.mEmoticons = false;
                    setKeyboard();
                }
                break;
        }
    }

    public boolean isEmoticon(int code) {
        return code <= -300 && code > -400;
    }

    @Override // android.inputmethodservice.KeyboardView.OnKeyboardActionListener
    public void onText(CharSequence text) {
        if (isPasswordField() && text != null && IC() != null) IC().commitText(text, 1);
    }

    @Override // android.inputmethodservice.KeyboardView.OnKeyboardActionListener
    public void swipeDown() {
    }

    @Override // android.inputmethodservice.KeyboardView.OnKeyboardActionListener
    public void swipeLeft() {
    }

    @Override // android.inputmethodservice.KeyboardView.OnKeyboardActionListener
    public void swipeRight() {
    }

    @Override // android.inputmethodservice.KeyboardView.OnKeyboardActionListener
    public void swipeUp() {
    }

    private void handleModifiers(MotionEvent me) {
        int code;
        int index = me.getActionIndex();
        int action = me.getActionMasked();
        switch (action) {
            case 0:
                this.mRevertModifiers = false;
                this.mEndInModifier = false;
                int code2 = Utils.getModifierCode(getKeyboard(), me.getX(), me.getY());
                if (code2 != -1000000) {
                    this.mModifierPointerId = me.getPointerId(0);
                    this.mModifierCodes.add(0, Integer.valueOf(code2));
                    onMyPress(code2);
                }
                break;
            case 1:
            case 3:
            case 6:
                if (me.getPointerId(index) == this.mModifierPointerId) {
                    int code3 = Utils.getModifierCode(getKeyboard(), me.getX(index), me.getY(index));
                    if (code3 != -1000000) {
                        this.mEndInModifier = true;
                    }
                    if (action == 1 && code3 == -2 && this.mModifierCodes.size() > 1) {
                        this.mRevertModifiers = true;
                    }
                    this.mHandler.sendClearModifiers();
                }
                break;
            case 2:
                int index2 = Utils.getPointerIndex(me, this.mModifierPointerId);
                if (index2 >= 0 && (code = Utils.getModifierCode(getKeyboard(), me.getX(index2), me.getY(index2))) != -1000000 && code != -2) {
                    if (this.mModifierCodes.size() == 0 || (this.mModifierCodes.size() == 1 && this.mModifierCodes.get(0).intValue() == -2)) {
                        this.mModifierCodes.add(0, Integer.valueOf(code));
                        onMyPress(code);
                        if (code == -6) {
                            this.mKeyboardView.modifyOnTouchEvent(me, index2, 3, me.getEventTime());
                            this.mKeyboardView.modifyOnTouchEvent(me, index2, 0, me.getEventTime());
                        }
                    }
                    break;
                }
                break;
            case 5:
                this.mRevertModifiers = true;
                break;
        }
    }

    public void clearModifiers() {
        if (this.mRevertModifiers) {
            Iterator<Integer> it = this.mModifierCodes.iterator();
            while (it.hasNext()) {
                int code0 = it.next().intValue();
                if (code0 == -1) {
                    this.mShift = this.mShift == Toggle.OFF ? Toggle.SINGLE : Toggle.ON;
                }
                onMyPress(code0);
            }
        } else if (this.mModifierCodes.size() == 1 && this.mModifierCodes.get(0).intValue() == -1) {
            clearModifierShift();
        }
        this.mModifierCodes.clear();
        this.mModifierPointerId = -1;
    }

    private void clearModifierShift() {
        if (this.mLastPrimaryCode == -1 && isComposingDone() && this.mEvaluation != null && this.mEvaluation.text != null) {
            if (isCandidatesShown() || this.mShowOnDelete) {
                if (mSelectionShift == null && !this.mEvaluation.text.equals(this.mEvaluation.text.toLowerCase())) {
                    this.mShift = Toggle.OFF;
                    setShiftState(this.mShift);
                }
                mSelectionShift = this.mShift;
                showCandidates(this.mEvaluation, true);
            }
        }
    }

    public void resetLastPrimaryCode() {
        this.mLastPrimaryCode = NULL;
        this.mPrimaryCodeTime = 0L;
        this.mKeyboardView.setDrawDotSweep(-1);
        this.mKeyboardView.updateKeys(true);
        if (isSwipeKeyboardActive()) {
            this.mKeyboardView.showTraces(true);
        }
    }

    private int getPrimaryCode(int x, int y, boolean correct) {
        Point p;
        Keyboard keyboard = getKeyboard();
        if (correct) {
            p = Utils.correctPoint(x, y, keyboard);
        } else {
            p = new Point(x, y);
        }
        Keyboard.Key key = Utils.point2Key(keyboard, p);
        if (key == null || key.codes.length == 0) {
            return NULL;
        }
        return key.codes[0];
    }

    private boolean isSweepFunction(int primaryCode) {
        if (isPasswordField()) return false;
        switch (primaryCode) {
            case -5:
            case 10:
            case 32:
            case 46:
                return isTextKeyboard();
            default:
                return false;
        }
    }

    @Override // android.view.View.OnTouchListener
    public boolean onTouch(View v, MotionEvent me) {
        int index;
        Trace t;
        int aindex = me.getActionIndex();
        int action = me.getActionMasked();
        if (trackLanguageKey(me)) return true;
        if (action == 0 && this.mTipView != null && getTipId() >= 0 && isSwipeKeyboardActive()) {
            nextTip();
            if (getTipId() >= 0) {
                setTipText(this.mTipView, getTipId());
            } else {
                this.mTipView = null;
            }
            beep();
            setDrawTip();
            return true;
        }
        if (trackSpaceCursor(me)) return true;
        boolean arabicLetters = getKeyboard() == mKeyboard && mKeyboard.isArabicLetterLayout();
        if (mArabicPopup != null && mArabicPopup.touch(me, arabicLetters)) return true;
        trackShiftMenu(me);
        handleModifiers(me);
        if (action == 0) {
            this.mPrimaryCodeCounter++;
            this.mLastPrimaryCode = getPrimaryCode((int) me.getX(), (int) me.getY(), true);
            if (isSweepFunction(this.mLastPrimaryCode) && !this.mEmoticons) {
                this.mPrimaryCodeTime = me.getEventTime();
                this.mKeyboardView.showTraces(false);
                this.mKeyboardView.updateKeys(false);
            }
        } else if (action != 2 && this.mLastPrimaryCode != NULL) {
            this.mHandler.sendResetLastPrimaryCode();
        }
        if (isPasswordField()) return false;
        if (action == 0 && isComposingDone() && this.mLastPrimaryCode != -111 && this.mLastPrimaryCode != -112) {
            resetTraces();
            if (this.mLastPrimaryCode != -1) {
                finishComposing();
                this.mEvaluation = null;
                if (this.mLastPrimaryCode != -5 && this.mCandidatesShown && getHideCandidates()) {
                    resetCandidates();
                }
            }
        }
        if (this.mPointerIds.size() > 0 && this.mTraces.size() == 0) {
            if (action == 1 || action == 6 || action == 3) {
                int id = me.getPointerId(aindex);
                if (this.mPointerIds.containsKey(Integer.valueOf(id))) {
                    this.mPointerIds.remove(Integer.valueOf(id));
                }
            }
        } else {
            if (action == 0 || action == 5) {
                int tag = this.mTraces.size();
                this.mTraces.add(new Trace(tag, me.getEventTime(), this.mKeyboardAlpha, this.mShift != Toggle.OFF, true));
                this.mPointerIds.put(Integer.valueOf(me.getPointerId(aindex)), Integer.valueOf(this.mTraces.size() - 1));
            }
            for (int j = 0; j < me.getPointerCount(); j++) {
                int id2 = me.getPointerId(j);
                if (this.mPointerIds.containsKey(Integer.valueOf(id2)) && (index = this.mPointerIds.get(Integer.valueOf(id2)).intValue()) < this.mTraces.size()) {
                    Trace trace = this.mTraces.get(index);
                    if (!trace.ended()) {
                        if (me.getHistorySize() == 0 && trace.getPath().size() > 0) {
                            Point prev = (Point) Utils.getLast(trace.getPath());
                            Point next = new Point((int) me.getX(j), (int) me.getY(j));
                            if (Utils.distance(prev, next) > this.MAX_TOUCH_MOVE && !isSweepFunction(this.mLastPrimaryCode)) {
                                trace.endTrace(me.getEventTime() - 1, false, this.mShift != Toggle.OFF);
                                Keyboard keyboard = getKeyboard();
                                Keyboard.Key key = Utils.point2Key(keyboard, prev);
                                if (key != null && key.codes != null && key.codes.length > 0) {
                                    beep();
                                    onKey(key.codes[0], key.codes);
                                }
                                int tag2 = this.mTraces.size();
                                this.mTraces.add(new Trace(tag2, me.getEventTime(), this.mKeyboardAlpha, this.mShift != Toggle.OFF, true));
                                this.mPointerIds.put(Integer.valueOf(id2), Integer.valueOf(this.mTraces.size() - 1));
                                index = this.mPointerIds.get(Integer.valueOf(id2)).intValue();
                            }
                            this.mTraces.get(index).acquire(me.getX(j), me.getY(j), me.getEventTime(), true);
                        } else {
                            for (int i = 0; i < me.getHistorySize(); i++) {
                                this.mTraces.get(index).acquire(me.getHistoricalX(j, i), me.getHistoricalY(j, i), me.getHistoricalEventTime(i), true);
                            }
                            this.mTraces.get(index).acquire(me.getX(j), me.getY(j), me.getEventTime(), true);
                        }
                    }
                }
            }
            if (action == 1 || action == 6 || action == 3) {
                int id3 = me.getPointerId(aindex);
                if (this.mPointerIds.containsKey(Integer.valueOf(id3))) {
                    int pos = this.mPointerIds.get(Integer.valueOf(id3)).intValue();
                    this.mPointerIds.remove(Integer.valueOf(id3));
                    if (pos < this.mTraces.size()) {
                        boolean trim2last = id3 == this.mModifierPointerId;
                        Trace trace2 = this.mTraces.get(pos);
                        trace2.acquire(me.getX(aindex), me.getY(aindex), me.getEventTime(), true);
                        if (!isSwipeKeyboardActive() || (trim2last && this.mEndInModifier)) {
                            trace2.invalidate();
                        } else if (trace2.isSweep()) {
                            triggerRevertModifiers();
                        }
                        trace2.endTrace(me.getEventTime(), trim2last, this.mShift != Toggle.OFF);
                    }
                }
            }
        }
        if (action == MotionEvent.ACTION_MOVE && mLastPrimaryCode == 46 && mKeyboardView.isDotSweepDrawn()) {
            Trace preview = getPrimaryTrace();
            if (preview != null && !preview.getPath().isEmpty()) {
                SweepDirection direction = calcSweepDirection(preview.getPath().get(0),
                        (Point) Utils.getLast(preview.getPath()), preview.MIN_PATH_LENGTH);
                mKeyboardView.setDotSweepSelection(localizePunctuation(punctuationSweepCode(direction)));
            }
        }
        if (action == MotionEvent.ACTION_UP && mLastPrimaryCode == 32) {
            Trace spaceTrace = getPrimaryTrace();
            if (spaceTrace != null && spaceTrace.isSweep()) {
                spaceTrace.invalidate();
                mKeyboardView.cancelHeldKey(me.getDownTime(), me.getX(), me.getY());
                onKey(32, null);
                return true;
            }
        }
        if (action == 1 && (((t = (Trace) Utils.getLast(this.mTraces)) == null || !t.isSweepFunction() || !handleSweepFunction(t)) && isSweep())) {
            this.mHandler.sendEvaluateTraces();
        }
        return false;
    }

    private Trace getTraceById(int pointerId) {
        int index;
        if (this.mPointerIds.containsKey(Integer.valueOf(pointerId)) && (index = this.mPointerIds.get(Integer.valueOf(pointerId)).intValue()) < this.mTraces.size()) {
            return this.mTraces.get(index);
        }
        return null;
    }

    private SweepDirection calcSweepDirection(Point p0, Point p1, float unit) {
        float dx = p1.x - p0.x;
        float dy = p1.y - p0.y;
        if ((dx * dx) + (dy * dy) < (unit * unit) / 2.0f) {
            return SweepDirection.NONE;
        }
        int xaxis = 0;
        int yaxis = 0;
        if (dx * 2.4f >= Math.abs(dy)) {
            xaxis = 1;
        }
        if ((-dx) * 2.4f >= Math.abs(dy)) {
            xaxis = -1;
        }
        if (dy * 2.4f >= Math.abs(dx)) {
            yaxis = -1;
        }
        if ((-dy) * 2.4f >= Math.abs(dx)) {
            yaxis = 1;
        }
        switch ((yaxis * 10) + xaxis) {
            case -11:
                return SweepDirection.LEFTDOWN;
            case -10:
                return SweepDirection.DOWN;
            case -9:
                return SweepDirection.RIGHTDOWN;
            case -1:
                return SweepDirection.LEFT;
            case 1:
                return SweepDirection.RIGHT;
            case 9:
                return SweepDirection.LEFTUP;
            case 10:
                return SweepDirection.UP;
            case 11:
                return SweepDirection.RIGHTUP;
            default:
                return SweepDirection.NONE;
        }
    }

    private int punctuationSweepCode(SweepDirection sd) {
        switch ($SWITCH_TABLE$com$ratskey$keyboard$LatinIME$SweepDirection()[sd.ordinal()]) {
            case 2: return 44;
            case 3: return 39;
            case 4: return 63;
            case 5: return 34;
            case 6: return 33;
            default: return 46;
        }
    }

    private boolean handleSweep(Trace t, int primaryCode, SweepDirection sd) {
        int code;
        switch (primaryCode) {
            case -5:
                if (primaryCode != this.mLastPrimaryCode) {
                    return false;
                }
                if (sd == SweepDirection.LEFT || sd == SweepDirection.RIGHT) {
                    t.invalidate();
                    resetAutoFlags();
                    triggerRevertModifiers();
                    deleteWord(true);
                    resetCandidates();
                    this.mIgnoreNextCode = this.mPressCounter + 1;
                    return true;
                }
                if (sd == SweepDirection.UP) {
                    LatinKeyboard.toggleHeight(this);
                    setKeyboards();
                    setKeyboard();
                    finishComposing();
                    resetCandidates();
                    resetTraces();
                    return true;
                }
                if (sd != SweepDirection.DOWN) {
                    return false;
                }
                t.invalidate();
                requestHideSelf(0);
                this.mForceStartView = 1L;
                this.mIgnoreNextCode = this.mPressCounter + 1;
                return true;
            case 10:
            case 46:
                code = punctuationSweepCode(sd);
                t.invalidate();
                onKey(localizePunctuation(code), null);
                this.mIgnoreNextCode = this.mPressCounter + 1;
                return true;
            default:
                return false;
        }
    }

    private boolean handleSweepFunction(Trace trace) {
        if (this.mEmoticons) {
            return false;
        }
        Point p0 = trace.getPath().get(0);
        int primaryCode = getPrimaryCode(p0.x, p0.y, false);
        if (!isSweepFunction(primaryCode)) {
            return false;
        }
        SweepDirection sd = calcSweepDirection(p0, (Point) Utils.getLast(trace.getPath()), trace.MIN_PATH_LENGTH);
        return handleSweep(trace, primaryCode, sd);
    }

    @Override // android.inputmethodservice.InputMethodService
    public void onDisplayCompletions(CompletionInfo[] completions) {
        super.onDisplayCompletions(completions);
        if (isPasswordField()) return;
        if (completions != null && completions.length != 0 && completions[0] != null && completions[0].getText() != null && completions[0].getText().length() != 0 && isFullscreenMode() && this.mComposingText.length() != 0) {
            Evaluation e = new Evaluation(null);
            e.text = completions[0].getText().toString();
            e.start = this.mNewSelStart - this.mComposingText.length();
            e.end = e.start + e.text.length();
            e.completions = completions;
            e.editor = true;
            this.mEvaluation = e;
            showCandidates(e, true);
            this.mRevertOnDelete = false;
        }
    }

    private Evaluation evaluateTyped(int start, String word, String prefix) {
        if (isPasswordField()) return null;
        Evaluation evaluation = null;
        if (word == null || word.length() == 0) {
            return null;
        }
        CompletionInfo[] completions = this.mEngine.correct(copyValid(this.mTraces), this.mKeyboardConfig, this.mKeyboardAlpha, word, prefix);
        Evaluation e = new Evaluation(evaluation);
        if (MainSettings.getAutoCorrect(this) && completions != null && firstExplicitArabicLetterEnd == 0 && !containsArabicFormatting(word)) {
            e.text = shift(completions[0].getText().toString());
        } else {
            e.text = shift(word);
        }
        e.start = start;
        e.end = e.start + e.text.length();
        e.completions = completions;
        e.typedWord = word;
        e.foundWord = this.mEngine.wordFound;
        this.mEvaluation = e;
        showCandidates(e, false);
        this.mRevertOnDelete = !e.typedWord.equals(e.text);
        this.mEvaluations.add(0, e);
        if (this.mEvaluations.size() > MAX_EVALUATIONS) {
            this.mEvaluations.remove(this.mEvaluations.size() - 1);
            return e;
        }
        return e;
    }

    private void parseCommand() {
        String line = getTextBeforeCursor(32).toString();
        Pattern p = Pattern.compile("polstein-color:\\s*#([a-f0-9]+);\\s*$");
        java.util.regex.Matcher m = p.matcher(line);
        while (m.find()) {
            m.group(1);
        }
    }

    private String shift(String word) {
        if (word != null && word.length() != 0) {
            if (mSelectionShift == Toggle.OFF || this.mForceLower) {
                return word.toLowerCase();
            }
            if (mSelectionShift != null) {
                if (mSelectionShift == Toggle.ON || word.length() <= 1) {
                    return word.toUpperCase();
                }
                return String.valueOf(word.substring(0, 1).toUpperCase()) + word.substring(1).toLowerCase();
            }
            return word;
        }
        return word;
    }

    private boolean isCandidatesShown() {
        return (this.mEvaluation == null || this.mEvaluation.editor || !this.mCandidatesShown) ? false : true;
    }

    public List<Trace> copyValid(List<Trace> traces) {
        List<Trace> traces0 = new ArrayList<>();
        int end = traces.size();
        for (int i = 0; i < end; i++) {
            Trace t = traces.get(i);
            if (this.mPrimaryCodeTime > 0 && t.getStartTime() >= this.mPrimaryCodeTime) {
                break;
            }
            if (!t.invalidated() && t.ended()) {
                traces0.add(t);
            }
        }
        return traces0;
    }

    public void evaluateTraces() {
        if (isPasswordField()) return;
        char c;
        for (Trace t : this.mTraces) {
            if (!t.ended()) {
                t.invalidate();
            }
        }
        if (this.mInjectSpace) {
            this.mInjectSpace = false;
            sendNonComposing(' ');
        }
        this.mRevertOnDelete = false;
        int start = this.mNewSelStart - this.mComposingText.length();
        CompletionInfo[] completions = this.mEngine.analyze(copyValid(this.mTraces), this.mKeyboardConfig, this.mForceLower);
        if (completions != null) {
            Evaluation e = new Evaluation(null);
            e.text = shift(completions[0].getText().toString());
            e.start = start;
            e.end = e.start + e.text.length();
            e.completions = completions;
            this.mEvaluation = e;
            showCandidates(e, false);
            resetAutoFlags();
            this.mComposingDone = true;
            if (e.text.length() > 0 && ((c = e.text.charAt(e.text.length() - 1)) != '\'' || isComposingEnd(c))) {
                this.mInjectSpace = true;
            }
            setComposingText0(e.start, e.text, 1);
            this.mEvaluations.add(0, e);
            if (this.mEvaluations.size() > MAX_EVALUATIONS) {
                this.mEvaluations.remove(this.mEvaluations.size() - 1);
                return;
            }
            return;
        }
        showCandidatesView(false);
        int i = 0;
        int j = 0;
        while (j < this.mTraces.size()) {
            Trace trace = this.mTraces.get(j);
            if (!trace.invalidated()) {
                if (trace.isSweep()) {
                    break;
                } else {
                    i++;
                }
            }
            j++;
        }
        if (this.mComposingText.length() < i) {
            i = 0;
        }
        String remains = this.mComposingText.toString().substring(0, i);
        setComposingText0(start, remains, 1);
        if (i == 0) {
            resetTraces();
            return;
        }
        while (j < this.mTraces.size()) {
            this.mTraces.get(j).invalidate();
            j++;
        }
        int j2 = findOverlappingTap();
        if (j2 >= 0) {
            this.mTraces.get(j2).mEndTime = this.mTraces.get(j2).mStartTime + 1;
        }
    }

    private int findPrimaryTrace() {
        if (this.mPrimaryCodeTime <= 0) {
            return this.mTraces.size() - 1;
        }
        for (int i = this.mTraces.size() - 1; i >= 0; i--) {
            if (this.mTraces.get(i).getStartTime() <= this.mPrimaryCodeTime) {
                return i;
            }
        }
        int i2 = this.mTraces.size() - 1;
        return i2;
    }

    private Trace getPrimaryTrace() {
        int i;
        if (this.mPrimaryCodeTime > 0 && (i = findPrimaryTrace()) >= 0) {
            return this.mTraces.get(i);
        }
        return null;
    }

    private void invalidateLastTrace() {
        int i = findPrimaryTrace();
        if (i >= 0) {
            this.mTraces.get(i).invalidate();
        }
    }

    private boolean invalidateLastValidTrace() {
        int i = findPrimaryTrace();
        while (i >= 0) {
            Trace trace = this.mTraces.get(i);
            if (!trace.ended() || trace.invalidated()) {
                i--;
            } else {
                trace.invalidate();
                i--;
                break;
            }
        }
        while (i >= 0) {
            Trace trace2 = this.mTraces.get(i);
            if (!trace2.ended() || trace2.invalidated()) {
                i--;
            } else {
                return true;
            }
        }
        return false;
    }

    private boolean isLastTraceSweep() {
        Trace t = (Trace) Utils.getLast(this.mTraces);
        if (t == null) {
            return false;
        }
        return t.isSweep();
    }

    private boolean isSweep() {
        if (isPasswordField()) return false;
        for (Trace trace : this.mTraces) {
            if (!trace.invalidated() && trace.isSweep() && (trace.ended() || this.mModifierPointerId == -1 || getTraceById(this.mModifierPointerId) != trace)) {
                return true;
            }
        }
        return findOverlappingTap() >= 0;
    }

    public static long intersect(long s0, long e0, long s1, long e1) {
        if (s1 >= s0) {
            if (s1 >= e0) {
                return 0L;
            }
            return Math.min(e0, e1) - s1;
        }
        if (s0 < e1) {
            return Math.min(e0, e1) - s0;
        }
        return 0L;
    }

    private int findOverlappingTap() {
        for (int i = this.mTraces.size() - 1; i >= 0; i--) {
            Trace trace = this.mTraces.get(i);
            if (trace.ended() && !trace.invalidated()) {
                for (int j = 0; j < i; j++) {
                    Trace prev = this.mTraces.get(j);
                    if (prev.ended() && !prev.invalidated()) {
                        long s0 = prev.getStartTime();
                        long e0 = prev.getEndTime();
                        long s1 = trace.getStartTime();
                        long e1 = trace.getEndTime();
                        if (intersect(s0, e0, s1, e1) >= 150) {
                            return j;
                        }
                        if (e1 <= e0 && e0 - s0 > 800) {
                            return j;
                        }
                    }
                }
                return -1;
            }
        }
        return -1;
    }

    private void sendChar(char c) {
        sendLiteralChar(mKeyboardConfig.rtl ? Utils.flipRtlSymbols(c) : c);
    }

    private void sendLiteralChar(char c) {
        if (getCurrentInputConnection() != null) {
            if (isPasswordField()) {
                sendNonComposing(c);
                return;
            }
            setCompoundMode(false);
            if (!isComposing()) {
                if (this.mInjectSpace && Character.isLetterOrDigit(c)) {
                    sendNonComposing(' ');
                }
                this.mInjectSpace = false;
                if (!isComposingCharStart(c) || !mayCompose()) {
                    sendNonComposing(c);
                    return;
                } else {
                    sendComposing(c);
                    return;
                }
            }
            if (isAppendableComposingChar(c)) {
                sendComposing(c);
                return;
            }
            String word = getWordBeforeCursor(false, false);
            if (word == null || word.length() < this.mComposingText.length()) {
                finishComposing();
                sendNonComposing(c);
                return;
            }
            boolean isi = word.length() == 1 && word.charAt(0) == 'i' && this.mKeyboardConfig.code.equals("en");
            if (word.length() < 2 && !isi) {
                finishComposing();
                sendNonComposing(c);
                return;
            }
            char last = word.charAt(word.length() - 1);
            int offset = 0;
            if (!isComposingEnd(last)) {
                offset = -1;
                word = word.substring(0, word.length() - 1);
                this.mComposingText.setLength(this.mComposingText.length() - 1);
                if (firstExplicitArabicLetterEnd > mComposingText.length()) firstExplicitArabicLetterEnd = 0;
            }
            int start = (this.mNewSelStart - word.length()) + offset;
            invalidateLastTrace();
            String prefix = word.substring(0, word.length() - this.mComposingText.length());
            if (prefix.length() > 0) {
                IC().setComposingRegion(start, this.mNewSelStart + offset);
            }
            Evaluation e = evaluateTyped(start, word, prefix);
            if (e != null) {
                StringBuilder sb = new StringBuilder(e.text);
                if (e.isTypedEndNonLetter() && !e.accountsForNonLetter(e.text)) {
                    sb.append(e.getTypedEnd());
                }
                if (offset != 0) {
                    sb.append(last);
                }
                if (sb.length() > 0 && sb.charAt(sb.length() - 1) != c) {
                    sb.append(c);
                }
                int delta = (sb.length() - prefix.length()) - this.mComposingText.length();
                commitText0(e.start, sb.toString(), delta);
                composeTyped(e);
            }
        }
    }

    private boolean isComposingCharStart(char c) {
        return Character.isLetter(c);
    }

    private boolean isComposingChar(char c) {
        return Character.isLetter(c) || isArabicMark(c) || this.mKeyboardConfig.nonletter.containsKey(Character.valueOf(c));
    }

    private boolean isComposingEnd(char c) {
        return Character.isLetter(c) || isArabicMark(c) || (this.mKeyboardConfig.nonletter.containsKey(Character.valueOf(c)) && this.mKeyboardConfig.nonletter.get(Character.valueOf(c)).booleanValue());
    }

    private boolean isAppendableComposingChar(char c) {
        if (Character.isLetter(c) || isArabicMark(c)) {
            return true;
        }
        if (this.mComposingText.length() > 0 && !Character.isLetter(this.mComposingText.charAt(this.mComposingText.length() - 1))) {
            return false;
        }
        return this.mKeyboardConfig.nonletter.containsKey(Character.valueOf(c));
    }

    private boolean isComposingDone() {
        return this.mComposingDone && this.mComposingText.length() > 0;
    }

    private boolean isComposing() {
        return this.mComposingText.length() > 0;
    }

    private void sendComposing(char c) {
        this.mComposingText.append(c);
        IC().setComposingText(this.mComposingText, 1);
        fixEvaluationsOffset(1);
        addExpected(this.mNewSelStart + 1);
    }

    private void sendNonComposing(char c) {
        if (c == '\n') {
            sendDownUpKeyEvents(66);
        } else {
            IC().commitText(String.valueOf(c), 1);
        }
        fixEvaluationsOffset(1);
        addExpected(this.mNewSelStart + 1);
    }

    private void clearComposingBuffer() {
        mComposingText.setLength(0);
        firstExplicitArabicLetterEnd = 0;
    }

    private void finishComposing() {
        if (this.mComposingText.length() > 0 && getCurrentInputConnection() != null) {
            if (this.mIsChromeMode) {
                int newCursorPosition = getNewCursorPosition();
                if (newCursorPosition == 2) {
                    String suffix = getTextBeforeCursor(newCursorPosition - 1).toString();
                    int start = (this.mNewSelStart - suffix.length()) - this.mComposingText.length();
                    IC().setComposingRegion(start, this.mNewSelStart);
                } else if (newCursorPosition == 1 && this.mEvaluation != null) {
                    int start2 = this.mEvaluation.start;
                    IC().setComposingRegion(start2, this.mNewSelStart);
                }
            }
            IC().finishComposingText();
        }
        this.mComposingDone = false;
        clearComposingBuffer();
    }

    private void commitCandidate(Evaluation e, int i) {
        if (getCurrentInputConnection() != null && e.completions != null && e.completions.length > i) {
            resetTraces();
            CompletionInfo completion = e.completions[i];
            String word = shift(getCompletionText(completion).toString());
            if (e.editor) {
                setComposingText0(e.start, word, 1);
                IC().commitCompletion(completion);
                this.mComposingDone = false;
                clearComposingBuffer();
                resetAutoFlags();
                this.mInjectSpace = true;
                return;
            }
            if (e.isTypedEndNonLetter()) {
                if (e.accountsForNonLetter(e.text) && !e.accountsForNonLetter(word)) {
                    word = String.valueOf(word) + e.getTypedEnd();
                }
                if (!e.accountsForNonLetter(e.text) && e.accountsForNonLetter(word)) {
                    word = word.substring(0, word.length() - 1);
                }
            }
            int ncp = getNewCursorPosition();
            setComposingText0(e.start, word, ncp);
            if (ncp > 1) {
                finishComposing();
                return;
            }
            IC().commitText(this.mComposingText, ncp);
            this.mComposingDone = false;
            clearComposingBuffer();
            if (ncp <= 1) {
                resetAutoFlags();
                this.mInjectSpace = true;
            }
        }
    }

    private void composeTyped(Evaluation e) {
        this.mComposingDone = true;
        clearComposingBuffer();
        this.mComposingText.append(e.text);
        IC().setComposingRegion(e.start, e.end);
    }

    private void setComposingText0(int start, CharSequence text, int newCursorPosition) {
        int l0 = this.mComposingText.length();
        clearComposingBuffer();
        this.mComposingText.append(text);
        int l1 = this.mComposingText.length();
        if (getCurrentInputConnection() != null) {
            if (this.mIsKingSoft && newCursorPosition > 1) {
                String suffix = getTextBeforeCursor(newCursorPosition - 1).toString();
                String word = ((Object) this.mComposingText) + suffix;
                IC().deleteSurroundingText(suffix.length() + l0, 0);
                commitText0(start, word, l1 - l0);
                return;
            }
            if (newCursorPosition > 1) {
                String suffix2 = getTextBeforeCursor(newCursorPosition - 1).toString();
                if (this.mNewSelStart >= start) {
                    IC().setComposingRegion(start, this.mNewSelStart);
                }
                commitText0(start, ((Object) this.mComposingText) + suffix2, l1 - l0);
                IC().setComposingRegion(start, this.mComposingText.length() + start);
                return;
            }
            fixEvaluationsOffset(l1 - l0);
            IC().setComposingText(this.mComposingText, newCursorPosition);
            addExpected(((this.mComposingText.length() + start) + newCursorPosition) - 1);
        }
    }

    private void commitText0(int start, String text, int delta) {
        if (text != null) {
            int len = text.length();
            if (len > 0 && text.charAt(len - 1) == '\n') {
                commitText0(start, text.substring(0, len - 1), delta - 1);
                sendNonComposing('\n');
            } else {
                IC().commitText(text, 1);
                fixEvaluationsOffset(delta);
                addExpected(start + len);
            }
        }
    }

    private void addExpected(int pos) {
        this.mExpectUpdate.add(Integer.valueOf(pos));
        syncSelection(pos, pos);
    }

    private void fixEvaluationsOffset(int delta) {
        if (this.mNewSelStart < this.mNewSelEnd) {
            delta = Math.max(0, delta) - (this.mNewSelEnd - this.mNewSelStart);
        }
        for (Evaluation e : this.mEvaluations) {
            if (this.mNewSelEnd <= e.start) {
                e.start += delta;
                e.end += delta;
            }
        }
    }

    private CharSequence getCompletionLabel(CompletionInfo completion) {
        if (completion == null) {
            return null;
        }
        CharSequence label = completion.getLabel();
        return label == null ? completion.getText() : label;
    }

    private String getCompletionText(CompletionInfo completion) {
        CharSequence text = completion.getText();
        if (text != null && text.length() > 0) {
            return text.toString();
        }
        CharSequence label = completion.getLabel();
        if (label != null) {
            return label.toString();
        }
        return "";
    }

    private void resetCandidates() {
        mSelectionShift = null;
        this.mEvaluation = null;
        this.mShowOnDelete = false;
        this.mRevertOnDelete = false;
        showCandidatesView(false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void hideCandidatesView() {
        showCandidatesView(false);
    }

    private void showCandidatesView(boolean show) {
        if (isPasswordField()) show = false;
        mCandidatesShown = show;
        if (mCandidatesView != null) {
            mCandidatesView.setVisibility(show ? View.VISIBLE : View.GONE);
            mToolbar.setVisibility(show ? View.GONE : View.VISIBLE);
        }
    }

    private boolean getHideCandidates() {
        if (this.mIsKingSoft) {
            return false;
        }
        return MainSettings.getHideCandidates(this);
    }

    @Override // android.inputmethodservice.InputMethodService
    public void onComputeInsets(InputMethodService.Insets outInsets) {
        super.onComputeInsets(outInsets);
        outInsets.contentTopInsets = outInsets.visibleTopInsets;
    }

    private void showAddWordMessage() {
        if (this.mCandidatesView != null) {
            HorizontalScrollView scroll = (HorizontalScrollView) this.mCandidatesView.findViewById(R.id.scroll_view);
            scroll.scrollTo(0, 0);
            LinearLayout layout = (LinearLayout) this.mCandidatesView.findViewById(R.id.add_word);
            layout.setVisibility(View.VISIBLE);
            LinearLayout layout2 = (LinearLayout) this.mCandidatesView.findViewById(R.id.no_words);
            layout2.setVisibility(View.GONE);
            LinearLayout layout3 = (LinearLayout) this.mCandidatesView.findViewById(R.id.new_word);
            layout3.setVisibility(View.GONE);
            LinearLayout layout4 = (LinearLayout) this.mCandidatesView.findViewById(R.id.candidates);
            layout4.setVisibility(View.GONE);
            showCandidatesView(true);
        }
    }

    private void showCandidates(Evaluation e, boolean force) {
        if (isPasswordField()) return;
        if (this.mCandidatesView != null) {
            HorizontalScrollView scroll = (HorizontalScrollView) this.mCandidatesView.findViewById(R.id.scroll_view);
            scroll.scrollTo(0, 0);
            LinearLayout layout = (LinearLayout) this.mCandidatesView.findViewById(R.id.no_words);
            layout.setVisibility(View.GONE);
            LinearLayout layout2 = (LinearLayout) this.mCandidatesView.findViewById(R.id.add_word);
            layout2.setVisibility(View.GONE);
            boolean show = false;
            if (e.typedWord == null || e.typedWord.length() == 0) {
                LinearLayout layout3 = (LinearLayout) this.mCandidatesView.findViewById(R.id.new_word);
                layout3.setVisibility(View.GONE);
            } else {
                show = true;
                LinearLayout layout4 = (LinearLayout) this.mCandidatesView.findViewById(R.id.new_word);
                layout4.setVisibility(View.VISIBLE);
                ImageView image = (ImageView) layout4.getChildAt(0);
                image.setVisibility(e.isNewWord() ? View.VISIBLE : View.GONE);
                TextView textview = (TextView) layout4.getChildAt(1);
                textview.setText(shift(e.typedWord));
            }
            if (e.completions == null || e.completions.length == 0) {
                LinearLayout layout5 = (LinearLayout) this.mCandidatesView.findViewById(R.id.candidates);
                layout5.setVisibility(View.GONE);
            } else {
                LinearLayout layout6 = (LinearLayout) this.mCandidatesView.findViewById(R.id.candidates);
                layout6.setVisibility(View.VISIBLE);
                int end = layout6.getChildCount();
                for (int i = 0; i < end; i++) {
                    LinearLayout layout0 = (LinearLayout) layout6.getChildAt(i);
                    TextView textview2 = (TextView) layout0.getChildAt(0);
                    if (i >= e.completions.length) {
                        layout0.setVisibility(View.GONE);
                    } else {
                        CharSequence label = getCompletionLabel(e.completions[i]);
                        if (label == null || label.length() == 0) {
                            layout0.setVisibility(View.GONE);
                        } else if (label.equals(e.typedWord)) {
                            if (i > 0) {
                                layout0.setVisibility(View.GONE);
                            } else {
                                LinearLayout layout_ = (LinearLayout) this.mCandidatesView.findViewById(R.id.new_word);
                                layout_.setVisibility(View.GONE);
                                show = true;
                                layout0.setVisibility(View.VISIBLE);
                                textview2.setText(shift(label.toString()));
                            }
                        } else {
                            show = true;
                            layout0.setVisibility(View.VISIBLE);
                            textview2.setText(shift(label.toString()));
                        }
                    }
                }
            }
            if (!force && show && getHideCandidates()) {
                this.mShowOnDelete = true;
                showCandidatesView(false);
            } else {
                showCandidatesView(show);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showKeyCodes(int counter) {
        if (isPasswordField()) return;
        if (this.mCandidatesView != null && this.mKeyCodes != null && this.mPressCounter == counter && !this.mComposingDone) {
            LinearLayout layout = (LinearLayout) this.mCandidatesView.findViewById(R.id.new_word);
            layout.setVisibility(View.GONE);
            LinearLayout layout2 = (LinearLayout) this.mCandidatesView.findViewById(R.id.add_word);
            layout2.setVisibility(View.GONE);
            LinearLayout layout3 = (LinearLayout) this.mCandidatesView.findViewById(R.id.no_words);
            layout3.setVisibility(View.GONE);
            LinearLayout layout4 = (LinearLayout) this.mCandidatesView.findViewById(R.id.candidates);
            layout4.setVisibility(View.VISIBLE);
            ((LinearLayout) layout4.getChildAt(0)).setVisibility(View.GONE);
            int end = layout4.getChildCount();
            boolean show = false;
            boolean gone = false;
            for (int i = 1; i < end; i++) {
                LinearLayout layout0 = (LinearLayout) layout4.getChildAt(i);
                TextView textview = (TextView) layout0.getChildAt(0);
                if (gone || i >= this.mKeyCodes.length || this.mKeyCodes[i] == -1) {
                    gone = true;
                    layout0.setVisibility(View.GONE);
                } else {
                    Character c = Character.valueOf((char) this.mKeyCodes[i]);
                    if (this.mKeyCodesCapital) {
                        c = Character.valueOf(Character.toUpperCase(c.charValue()));
                    }
                    CharSequence label = Character.toString(c.charValue());
                    if (label == null || label.length() == 0) {
                        layout0.setVisibility(View.GONE);
                    } else {
                        show = true;
                        layout0.setVisibility(View.VISIBLE);
                        textview.setText(label);
                        textview.setEnabled(true);
                    }
                }
            }
            showCandidatesView(show);
        }
    }

    private void resetTraces() {
        if (this.mPrimaryCodeTime <= 0) {
            this.mTraces.clear();
        } else {
            for (Trace t : this.mTraces) {
                t.invalidate();
                if (t.getStartTime() >= this.mPrimaryCodeTime) {
                    break;
                }
            }
        }
        this.mKeyboardView.clearTraces();
    }

    private boolean setKeyboard() {
        Keyboard.Key abc;
        if (this.mKeyboardView == null) {
            return false;
        }
        Keyboard keyboard = getKeyboard();
        Keyboard keyboard0 = this.mKeyboardView.getKeyboard();
        if (keyboard != keyboard0) {
            cancelSpaceHold();
            if (mArabicPopup != null) mArabicPopup.cancel();
            this.mKeyboardView.setKeyboard(keyboard);
            setShiftState(this.mShift);
            setAltState(getAltState());
            updateSpaceLabel();
            if ((keyboard == this.mKeyboardSym || keyboard == this.mKeyboardSym2 || keyboard == this.mKeyboardEmo1 || keyboard == this.mKeyboardEmo2) && (abc = getABCKey(keyboard)) != null) {
                abc.label = this.mKeyboardConfig.abc;
            }
        }
        this.mKeyboardView.showTraces(isSwipeKeyboardActive());
        Keyboard.Key enterKey = getEnterKey();
        if (enterKey != null) {
            setEnterLabel(enterKey);
        }
        return keyboard != keyboard0;
    }

    private void updateSpaceLabel() {
        Keyboard.Key space;
        if (getKeyboardId() == R.xml.kbd_qwerty && (space = getSpaceKey()) != null) {
            space.label = this.mKeyboardConfig.label;
        }
    }

    private void setEnterLabel(Keyboard.Key enterKey) {
        int options = this.mImeOptions & 255;
        if ((this.mInputType & 131072) > 0) {
            options = 0;
        }
        if ((this.mInputType & 128) == 0 && (this.mImeOptions & 1073741824) > 0) {
            options = 0;
        }
        switch (options) {
            case 2:
                enterKey.iconPreview = null;
                enterKey.icon = null;
                enterKey.label = this.mKeyboardConfig.go;
                break;
            case 3:
                enterKey.icon = getResources().getDrawable(R.drawable.sym_keyboard_search);
                enterKey.label = null;
                break;
            case 4:
                enterKey.iconPreview = null;
                enterKey.icon = null;
                enterKey.label = this.mKeyboardConfig.send;
                break;
            case 5:
                enterKey.iconPreview = null;
                enterKey.icon = null;
                enterKey.label = this.mKeyboardConfig.next;
                break;
            default:
                enterKey.icon = getResources().getDrawable(R.drawable.sym_keyboard_return);
                enterKey.label = null;
                break;
        }
    }

    private boolean isChromeMode(String packageName, int inputType) {
        return packageName != null && packageName.startsWith(CHROME_PACKAGE_PREFIX) && (inputType & 16) == 0;
    }

    private boolean mayCompose() {
        if (isPasswordField()) return false;
        if (this.mIsCompatible) {
            return isSwipeKeyboardActive() || (this.mInputType & MAX_GETTEXT_LENGTH) > 0;
        }
        return false;
    }

    private boolean isSwipeKeyboardActive() {
        return this.mIsCompatible && supportsSwipeInput() && getKeyboard() == this.mKeyboard;
    }

    private boolean isAutoTextAllowed() {
        if (supportsSwipeInput()) {
            return isTextKeyboard();
        }
        return false;
    }

    private boolean supportsSwipeInput() {
        if (isPasswordField()) return false;
        switch (this.mInputType & 4080) {
            case 32:
            case 128:
            case 144:
                return false;
            default:
                return true;
        }
    }

    private boolean isTextKeyboard() {
        int id = getKeyboardId();
        switch (id) {
            case R.xml.kbd_alt /* 2130968576 */:
            case R.xml.kbd_alt2 /* 2130968577 */:
            case R.xml.kbd_emo1 /* 2130968582 */:
            case R.xml.kbd_emo2 /* 2130968583 */:
            case R.xml.kbd_qwerty /* 2130968587 */:
                return true;
            default:
                return false;
        }
    }

    private Keyboard getKeyboard() {
        return getkb(getKeyboardId());
    }

    private int getKeyboardId() {
        switch (this.mInputType & 15) {
            case 2:
            case 4:
                return R.xml.kbd_numbers;
            case 3:
                return this.mQwerty ? R.xml.kbd_phone : R.xml.kbd_phone_alt;
            default:
                if (this.mEmoticons) {
                    return this.mEmoAlt ? R.xml.kbd_emo2 : R.xml.kbd_emo1;
                }
                if (this.mQwerty) {
                    return R.xml.kbd_qwerty;
                }
                return this.mAlt ? R.xml.kbd_alt2 : R.xml.kbd_alt;
        }
    }

    private boolean getAltState() {
        return this.mEmoticons ? this.mEmoAlt : this.mAlt;
    }

    private Keyboard getkb(int id) {
        switch (id) {
            case R.xml.kbd_alt /* 2130968576 */:
                if (this.mKeyboardSym == null) {
                    this.mKeyboardSym = new LatinKeyboard(this, R.xml.kbd_alt);
                    for (Keyboard.Key key : mKeyboardSym.getKeys()) {
                        int localized = localizePunctuation(key.codes[0]);
                        if (localized != key.codes[0]) {
                            key.codes[0] = localized;
                            key.label = Character.toString((char) localized);
                        }
                    }
                }
                return this.mKeyboardSym;
            case R.xml.kbd_alt2 /* 2130968577 */:
                if (this.mKeyboardSym2 == null) {
                    this.mKeyboardSym2 = new LatinKeyboard(this, R.xml.kbd_alt2);
                }
                return this.mKeyboardSym2;
            case R.xml.kbd_azerty_alpha /* 2130968578 */:
            case R.xml.kbd_azerty_fr /* 2130968579 */:
            case R.xml.kbd_dvorak /* 2130968580 */:
            case R.xml.kbd_dvorak_alpha /* 2130968581 */:
            default:
                return null;
            case R.xml.kbd_emo1 /* 2130968582 */:
                if (this.mKeyboardEmo1 == null) {
                    this.mKeyboardEmo1 = new LatinKeyboard(this, R.xml.kbd_emo1);
                }
                return this.mKeyboardEmo1;
            case R.xml.kbd_emo2 /* 2130968583 */:
                if (this.mKeyboardEmo2 == null) {
                    this.mKeyboardEmo2 = new LatinKeyboard(this, R.xml.kbd_emo2);
                }
                return this.mKeyboardEmo2;
            case R.xml.kbd_numbers /* 2130968584 */:
                if (this.mKeyboardNumbers == null) {
                    this.mKeyboardNumbers = new Keyboard(this, R.xml.kbd_numbers);
                }
                return this.mKeyboardNumbers;
            case R.xml.kbd_phone /* 2130968585 */:
                if (this.mKeyboardPhone == null) {
                    this.mKeyboardPhone = new Keyboard(this, R.xml.kbd_phone);
                }
                return this.mKeyboardPhone;
            case R.xml.kbd_phone_alt /* 2130968586 */:
                if (this.mKeyboardPhone2 == null) {
                    this.mKeyboardPhone2 = new Keyboard(this, R.xml.kbd_phone_alt);
                }
                return this.mKeyboardPhone2;
            case R.xml.kbd_qwerty /* 2130968587 */:
                return this.mKeyboard;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleClose() {
        if (this.mKeyboardView != null) {
            this.mKeyboardView.closing();
        }
        requestHideSelf(0);
        this.mForceStartView = System.currentTimeMillis();
    }
}
