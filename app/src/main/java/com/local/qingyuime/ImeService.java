package com.local.qingyuime;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.inputmethodservice.InputMethodService;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowManager;
import android.text.InputType;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.ExtractedText;
import android.view.inputmethod.ExtractedTextRequest;
import android.view.inputmethod.InputConnection;
import android.widget.Toast;

import com.local.qingyuime.ime.ArithmeticEvaluator;
import com.local.qingyuime.ime.Candidate;
import com.local.qingyuime.ime.CangjieEngine;
import com.local.qingyuime.ime.ChineseLayout;
import com.local.qingyuime.ime.ClassicalPhraseCorrector;
import com.local.qingyuime.ime.EmailSuffixes;
import com.local.qingyuime.ime.EnglishDictionary;
import com.local.qingyuime.ime.HandwritingView;
import com.local.qingyuime.ime.ImeLm8Reranker;
import com.local.qingyuime.ime.ImeLmReranker;
import com.local.qingyuime.ime.ImeReranker;
import com.local.qingyuime.ime.FallbackPunctuation;
import com.local.qingyuime.ime.MacBertCorrector;
import com.local.qingyuime.ime.MorseEngine;
import com.local.qingyuime.ime.VoicePunctuation;
import com.local.qingyuime.ime.ImeView;
import com.local.qingyuime.ime.InputCallbacks;
import com.local.qingyuime.ime.LatinFallback;
import com.local.qingyuime.ime.NextCharRanker;
import com.local.qingyuime.ime.OchwproRecognizer;
import com.local.qingyuime.ime.OfflineSpeech;
import com.local.qingyuime.ime.Page;
import com.local.qingyuime.ime.PinyinEngine;
import com.local.qingyuime.ime.PinyinCorrection;
import com.local.qingyuime.ime.PunctuationRefiner;
import com.local.qingyuime.ime.ShiftStateMachine;
import com.local.qingyuime.ime.StrokeEngine;
import com.local.qingyuime.ime.TinyAsrSpeech;
import com.local.qingyuime.ime.UtilityAction;
import com.shiyu.handwritten.runtime.HCCRRecognizer;
import com.local.qingyuime.ime.VoiceText;
import com.local.qingyuime.ime.VoskSpeech;
import com.local.qingyuime.ime.VoicePanelView;
import com.local.qingyuime.ime.XAsrSpeech;
import com.local.qingyuime.ime.WubiEngine;
import com.local.qingyuime.ime.ZhVariantConverter;
import com.local.qingyuime.model.ModelCatalog;
import com.local.qingyuime.model.ModelStore;
import com.local.qingyuime.model.OfflineModel;
import com.local.qingyuime.model.VoiceSelection;
import com.local.qingyuime.offline.translation.OpusMtEngine;
import com.local.qingyuime.offline.translation.FastTextLanguageDetector;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.zip.GZIPInputStream;
import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * The IME host. It owns the editor state, bridges key events to the input
 * connection and coordinates the offline Pinyin and handwriting engines.
 */
public final class ImeService extends InputMethodService implements InputCallbacks {
    private static final String TAG = "QingYuIME";
    private static final boolean DEBUG = false;
    /**
     * MacBERT4CSC currently over-corrects correct words (device record:
     * 尝尝→嚐嚐; host checks: 我们→靓们, 一起→一堙), so keep it out of the
     * voice pipeline until the model/tokenisation is validated. The class and
     * asset stay in place for a future opt-in.
     */
    private static final boolean VOICE_CONTEXT_CORRECTION_ENABLED = false;
    private static final int MAX_HISTORY = 20;
    private static final float DEFAULT_FLOATING_SCALE = 0.96f;
    private static final String HAND_MODEL = "ochwpro.onnx";
    private static final String HAND_CHARSET = "char_index.json";
    private static final String HAND_LEGACY_PARAM = "mbv2_aug.int8.ncnn.param";
    private static final String HAND_LEGACY_BIN = "mbv2_aug.int8.ncnn.bin";
    private static final String HAND_LEGACY_CHARSET = "charset.json";
    private static final String LEARNED_PREFS = "qingyu_learned";
    private static final String LEARNED_ENTRIES = "entries";
    private static final String LEARNED_NEXT = "next_chars";
    private static final String LEARNED_EMAIL = "email_suffixes";
    private static final String LEARNED_PENDING = "pending_words";
    private static final int LEARNED_LIMIT = 4000;
    private static final int PENDING_LIMIT = 4000;
    private static final int NEXT_PAIR_LIMIT = 20000;

    private static final class HandGuess {
        final String text;
        final float probability;

        HandGuess(String text, float probability) {
            this.text = text;
            this.probability = probability;
        }
    }

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private ExecutorService dictExecutor;
    private ExecutorService lmExecutor;
    private ExecutorService languageDetectorExecutor;
    private ExecutorService voiceCorrectorExecutor;
    private ExecutorService voicePunctuationExecutor;
    private ExecutorService handExecutor;
    private ExecutorService translateExecutor;

    private ImeView view;
    private PinyinEngine engine;
    private volatile boolean engineReady;
    private volatile String engineError;
    private EnglishDictionary englishEngine;
    private volatile boolean englishReady;
    private volatile String englishError;
    private String englishSuggestionWord = "";

    private boolean englishMode = false;
    private ChineseLayout cnLayout = ChineseLayout.QWERTY;
    private Page panelPage = null;
    private int symbolPageIndex = 0;
    private final ShiftStateMachine shift = new ShiftStateMachine();

    private String composition = "";
    /** Recent undoable edits: committed spaces and Backspace deletions. */
    private final List<UndoAction> undoStack = new ArrayList<>();
    private static final int MAX_UNDO_ACTIONS = 50;

    private static final class UndoAction {
        final boolean insertion;
        final StringBuilder text = new StringBuilder();

        UndoAction(boolean insertion) {
            this.insertion = insertion;
        }
    }
    /** Insertion point within the Pinyin/T9 composition; 0..composition.length(). */
    private int pinyinCaret = 0;
    private List<Candidate> currentCandidates = Collections.emptyList();
    private List<Candidate> nextCharCandidates = Collections.emptyList();
    private boolean nextPredictionsActive;
    private boolean hostComposingActive = false;
    private int hostCompositionCaret = 0;
    private long lastHostCompositionUpdate = 0;

    private final List<String> clipHistory = new ArrayList<>();
    private String lastOwnCopy;
    private long lastOwnCopyAt;
    private boolean inputViewVisible;
    private boolean clipboardSuggestionPending;
    private long clipboardOwnWriteAt;
    private String clipboardLastSeenText;
    private long clipboardLastSeenTimestamp = -1L;
    private ClipboardManager.OnPrimaryClipChangedListener clipboardListener;

    private final Object handLock = new Object();
    private OchwproRecognizer recognizer;
    private HCCRRecognizer legacyRecognizer;
    private ImeReranker imeLmReranker;
    private String imeLmLoadedModel;
    private String imeLmLoadingModel;
    private String imeLmFailedModel;
    private boolean imeLmInitStarted = false;
    private volatile boolean imeLmReady = false;
    private volatile String imeLmError;
    private int imeLmGeneration = 0;
    private boolean imeLmShutdown = false;
    private final Object imeLmUseLock = new Object();
    private FastTextLanguageDetector languageDetector;
    private boolean languageDetectorInitStarted = false;
    private volatile boolean languageDetectorReady = false;
    private MacBertCorrector voiceCorrector;
    private ClassicalPhraseCorrector classicalPhraseCorrector;
    private boolean classicalPhraseCorrectorLoaded;
    private boolean voiceCorrectorInitStarted = false;
    private volatile boolean voiceCorrectorReady = false;
    private VoicePunctuation voicePunctuation;
    private FallbackPunctuation fallbackPunctuation;
    private boolean voicePunctuationInitStarted = false;
    private volatile boolean voicePunctuationReady = false;
    private boolean voicePunctuationFailureToastShown = false;
    private final CountDownLatch voicePunctuationLatch = new CountDownLatch(1);
    private String voiceContextBefore = null;
    private String voiceContextAfter = null;
    private boolean handInitStarted = false;
    private volatile boolean handReady = false;
    private volatile String handError;
    private final List<Candidate> handCandidates = new ArrayList<>();
    private String handStatus;
    private String handSelectedModel;
    private byte[] pendingHandGray;
    private int pendingHandW;
    private int pendingHandH;
    private float[] pendingHandPoints;
    private int[] pendingHandCounts;
    private long handRequestSeq = 0;

    private boolean numericField = false;
    private SharedPreferences.OnSharedPreferenceChangeListener prefListener;
    private SharedPreferences learnedPrefs;
    private final Map<String, Integer> learned = new HashMap<>();
    private final Map<String, Map<String, Integer>> learnedByInput = new HashMap<>();
    /** Unknown words seen once, keyed like {@link #learned}; promoted on the second use. */
    private final Map<String, Integer> pendingUnknown = new LinkedHashMap<>();
    private final Map<String, Map<String, Integer>> nextCounts = new HashMap<>();
    private final Map<String, Integer> emailSuffixCounts = new HashMap<>();
    private List<Candidate> emailCandidates = Collections.emptyList();
    private List<String> customEmailEntries = Collections.emptyList();
    private List<String> customEmailSuffixes = Collections.emptyList();
    private List<String> customWords = Collections.emptyList();
    private int nextPairCount;
    private boolean learnedDirty;
    private boolean manualTitleLearningPending;
    private long manualTitleLearningAt;
    private String manualInput;
    private String manualMode;
    private final StringBuilder manualText = new StringBuilder();
    private static final int MANUAL_MAX = 96;
    private static final int TRANSLATE_MAX = 6000;
    private boolean translateBusy;
    private String translateSource = "";
    private boolean translateScopeSelection;
    private String translateResultText = "";
    private String translateSourceCode = "auto";
    private String translateTargetCode;
    private boolean voiceForTranslate;
    private int voicePunctuationDeleteCount = 1;
    private int translateSeq = 0;
    private final Object translationEngineLock = new Object();
    private final Object languageDetectorLock = new Object();
    private OpusMtEngine translationEngine;
    private String translationEngineDirection;
    private volatile ZhVariantConverter zhVariantConverter;

    private WubiEngine wubiEngine;
    private CangjieEngine cangjieEngine;
    private StrokeEngine strokeEngine;
    private MorseEngine morseEngine;
    private boolean floating;
    private boolean floatingPositionValid;
    private float floatingScale = DEFAULT_FLOATING_SCALE;
    private int floatingX;
    private int floatingY;
    private boolean wubiReady;
    private String wubiError;
    private boolean cangjieReady;
    private String cangjieError;
    private boolean strokeReady;
    private String strokeError;
    private boolean morseReady;
    private String morseError;
    private boolean morseChinese;
    private OfflineSpeech offlineSpeech;
    private VoskSpeech voskSpeech;
    private XAsrSpeech xAsrSpeech;
    private TinyAsrSpeech tinyAsrSpeech;
    private boolean voiceUsingVosk;
    private boolean voiceUsingXAsr;
    private boolean voiceUsingTinyAsr;
    private boolean voiceListening;
    private boolean voiceGestureActive;
    private int voiceGeneration;
    private int voicePendingAction = VoicePanelView.ACTION_NONE;
    private boolean voiceLiveEnabled;
    private boolean voiceComposingActive;
    private String voicePartialText = "";
    private String voiceSelectionText;
    private int voiceSelectionStart = -1;
    private int voiceSelectionEnd = -1;
    private boolean voiceSelectionDisplaced;
    private boolean voicePeriodPending;
    private int voicePeriodPos = -1;
    private boolean voiceAutoTrailingPending;
    private int voiceAutoTrailingPos = -1;
    private int voiceAutoTrailingCount = 1;

    private final Runnable learnedFlushRunnable = new Runnable() {
        @Override
        public void run() {
            flushLearned();
        }
    };

    private static void debug(String message) {
        if (DEBUG) Log.d(TAG, message);
    }

    // ------------------------------------------------------------------
    // lifecycle
    // ------------------------------------------------------------------

    @Override
    public void onCreate() {
        super.onCreate();
        prefListener = (prefs, key) -> mainHandler.post(this::onSharedPreferencesChanged);
        Prefs.shared(this).registerOnSharedPreferenceChangeListener(prefListener);
        learnedPrefs = getSharedPreferences(LEARNED_PREFS, MODE_PRIVATE);
        loadLearned();
        floatingScale = Prefs.getFloatingScalePercent(this) / 100f;
        reloadCustomEntries();
        dictExecutor = Executors.newSingleThreadExecutor();
        lmExecutor = Executors.newSingleThreadExecutor();
        languageDetectorExecutor = Executors.newSingleThreadExecutor();
        voiceCorrectorExecutor = Executors.newSingleThreadExecutor();
        voicePunctuationExecutor = Executors.newSingleThreadExecutor();
        handExecutor = Executors.newSingleThreadExecutor();
        translateExecutor = Executors.newSingleThreadExecutor();
        offlineSpeech = new OfflineSpeech(this);
        voskSpeech = new VoskSpeech(this);
        xAsrSpeech = new XAsrSpeech(this);
        tinyAsrSpeech = new TinyAsrSpeech(this);
        preloadOfflineSpeech();
        ensureImeLmInit();
        ensureLanguageDetectorInit();
        ensureVoicePunctuationInit();
        ClipboardManager cm = clipboardManager();
        if (cm != null) {
            clipboardListener = () -> mainHandler.post(this::onClipboardChanged);
            cm.addPrimaryClipChangedListener(clipboardListener);
        }
        dictExecutor.execute(this::loadDictionary);
    }

    @Override
    public void onDestroy() {
        ClipboardManager cm = clipboardManager();
        if (cm != null && clipboardListener != null) {
            cm.removePrimaryClipChangedListener(clipboardListener);
        }
        clipboardListener = null;
        if (prefListener != null) {
            Prefs.shared(this).unregisterOnSharedPreferenceChangeListener(prefListener);
        }
        cancelVoiceInput();
        flushLearned();
        if (dictExecutor != null) dictExecutor.shutdownNow();
        if (lmExecutor != null) lmExecutor.shutdownNow();
        synchronized (handLock) {
            imeLmShutdown = true;
            imeLmGeneration++;
            imeLmInitStarted = false;
            imeLmLoadingModel = null;
        }
        synchronized (imeLmUseLock) {
            synchronized (handLock) {
                if (imeLmReranker != null) {
                    try { imeLmReranker.close(); } catch (Throwable ignored) {}
                    imeLmReranker = null;
                }
                imeLmLoadedModel = null;
                imeLmReady = false;
            }
        }
        if (languageDetectorExecutor != null) languageDetectorExecutor.shutdownNow();
        if (voiceCorrectorExecutor != null) voiceCorrectorExecutor.shutdownNow();
        if (voicePunctuationExecutor != null) voicePunctuationExecutor.shutdownNow();
        if (handExecutor != null) handExecutor.shutdownNow();
        if (translateExecutor != null) translateExecutor.shutdownNow();
        synchronized (translationEngineLock) {
            if (translationEngine != null) {
                try {
                    translationEngine.close();
                } catch (Throwable ignored) {
                }
                translationEngine = null;
                translationEngineDirection = null;
            }
        }
        if (offlineSpeech != null) offlineSpeech.release();
        if (voskSpeech != null) voskSpeech.release();
        if (xAsrSpeech != null) xAsrSpeech.release();
        if (tinyAsrSpeech != null) tinyAsrSpeech.release();
        synchronized (languageDetectorLock) {
            if (voiceCorrector != null) {
                try { voiceCorrector.close(); } catch (Throwable ignored) {}
                voiceCorrector = null;
            }
            voiceCorrectorReady = false;
            if (voicePunctuation != null) {
                try { voicePunctuation.close(); } catch (Throwable ignored) {}
                voicePunctuation = null;
            }
            if (fallbackPunctuation != null) {
                try { fallbackPunctuation.close(); } catch (Throwable ignored) {}
                fallbackPunctuation = null;
            }
            voicePunctuationReady = false;
        }
        voicePunctuationLatch.countDown();
        synchronized (languageDetectorLock) {
            if (languageDetector != null) {
                try { languageDetector.close(); } catch (Throwable ignored) {}
                languageDetector = null;
            }
            languageDetectorReady = false;
        }
        synchronized (handLock) {
            if (recognizer != null) {
                recognizer.close();
                recognizer = null;
            }
            if (legacyRecognizer != null) {
                legacyRecognizer.close();
                legacyRecognizer = null;
            }
        }
        super.onDestroy();
    }

    @Override
    public View onCreateInputView() {
        debug("onCreateInputView");
        if (view == null) {
            view = new ImeView(this, currentPalette());
            view.setInputCallbacks(this);
            view.setUtilitySlots(Prefs.getUtilitySlots(this));
            view.setTopUtilitySlots(Prefs.getTopUtilitySlots(this));
        } else if (view.getParent() != null) {
            // The framework can call onCreateInputView again after recreating
            // the keyboard window. Reusing the cached root is fine, but it must
            // be detached from the previous window first or setInputView throws
            // "The specified child already has a parent".
            android.view.ViewParent parent = view.getParent();
            if (parent instanceof android.view.ViewGroup) {
                ((android.view.ViewGroup) parent).removeView(view);
            }
        }
        applyAppearance();
        return view;
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (view != null) {
            applyAppearance(UiPalette.of(useDarkTheme(newConfig)));
        }
    }

    @Override
    public void onWindowShown() {
        super.onWindowShown();
        if (floating) applyFloatingWindow();
    }

    @Override
    public boolean onEvaluateFullscreenMode() {
        return false;
    }

    @Override
    public void onStartInput(EditorInfo attribute, boolean restarting) {
        super.onStartInput(attribute, restarting);
        undoStack.clear();
        manualTitleLearningPending = false;
        if (attribute != null) {
            numericField = isNumericType(attribute.inputType);
        }
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        inputViewVisible = true;
        clearVoicePeriodPending();
        super.onStartInputView(info, restarting);
        debug("onStartInputView restarting=" + restarting + " type="
                + (info == null ? "null" : Integer.toHexString(info.inputType))
                + " options=" + (info == null ? "null" : Integer.toHexString(info.imeOptions)));
        // A restart can arrive while the keyboard is already visible. Preserve
        // what the user has typed instead of silently dropping the composing
        // text; a new field (restarting=false) must start clean.
        if (restarting && !composition.isEmpty()) {
            finalizeCompositionForModeSwitch();
        }
        if (info != null) numericField = isNumericType(info.inputType);
        resetCompositionState();
        shift.reset();
        symbolPageIndex = 0;
        panelPage = numericField ? Page.NUMBER : null;
        if (view != null) {
            view.clearHandwriting();
        }
        applyAppearance();
        ensureVoicePunctuationInit();
        refreshClipboardSuggestionOnOpen();
    }

    private boolean useDarkTheme(Configuration configuration) {
        int themeMode = Prefs.getThemeMode(this);
        if (themeMode == Prefs.THEME_LIGHT) return false;
        if (themeMode == Prefs.THEME_DARK) return true;
        return (configuration.uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
    }

    private UiPalette currentPalette() {
        return UiPalette.of(useDarkTheme(getResources().getConfiguration()));
    }

    private void onSharedPreferencesChanged() {
        applyAppearance();
        reloadCustomEntries();
        String model = Prefs.getHandwritingModel(this);
        if (handSelectedModel == null) {
            handSelectedModel = model;
        } else if (!model.equals(handSelectedModel)) {
            handSelectedModel = model;
            handCandidates.clear();
            handStatus = null;
            pendingHandGray = null;
            pendingHandW = 0;
            pendingHandH = 0;
            pendingHandPoints = null;
            pendingHandCounts = null;
            handRequestSeq++;
        }
        boolean lmEnabled = Prefs.isImeLmEnabled(this);
        synchronized (handLock) {
            imeLmFailedModel = null;
            if (!lmEnabled && imeLmInitStarted) {
                imeLmGeneration++;
                imeLmInitStarted = false;
                imeLmLoadingModel = null;
            }
        }
        if (lmEnabled) ensureImeLmInit();
        ensureVoicePunctuationInit();
        if (view != null) updateCandidatesUi();
    }

    private void reloadCustomEntries() {
        customEmailEntries = Prefs.getCustomEmails(this);
        customEmailSuffixes = EmailSuffixes.customSuffixes(customEmailEntries);
        customWords = Prefs.getCustomWords(this);
    }

    private void applyAppearance() {
        applyAppearance(currentPalette());
    }

    private void applyAppearance(UiPalette palette) {
        if (view == null) return;
        view.setPalette(palette);
        boolean landscape = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        view.setHeightScale(effectiveHeightScale(landscape));
        view.setUtilitySlots(Prefs.getUtilitySlots(this));
        view.setTopUtilitySlots(Prefs.getTopUtilitySlots(this));
        view.setFloatingScalePercent(Prefs.getFloatingScalePercent(this));
        if (floating) applyFloatingWindow();
        preloadOfflineSpeech();
        refreshAll();
    }

    @Override
    public void onFinishInputView(boolean finishingInput) {
        inputViewVisible = false;
        clearVoicePeriodPending();
        debug("onFinishInputView finishing=" + finishingInput + " composition=" + composition);
        cancelVoiceInput();
        finalizeCompositionForModeSwitch();
        if (manualTitleLearningPending) {
            tryLearnPendingManualTitle(getCurrentInputConnection(), true);
        }
        resetCompositionState();
        undoStack.clear();
        shift.reset();
        panelPage = null;
        translateSeq++;
        translateBusy = false;
        if (view != null) {
            view.clearHandwriting();
            view.setCandidates(Collections.emptyList(), "", "");
            view.setClipboardSuggestion("");
        }
        super.onFinishInputView(finishingInput);
    }

    @Override
    public void onUpdateSelection(int oldSelStart, int oldSelEnd, int newSelStart, int newSelEnd,
                                  int candidatesStart, int candidatesEnd) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd,
                candidatesStart, candidatesEnd);
        if (!composition.isEmpty()) {
            debug("onUpdateSelection old=" + oldSelStart + "," + oldSelEnd
                    + " new=" + newSelStart + "," + newSelEnd
                    + " cand=" + candidatesStart + "," + candidatesEnd
                    + " comp=" + composition
                    + " delta=" + (SystemClock.uptimeMillis() - lastHostCompositionUpdate));
        }
        if (!composition.isEmpty() && candidatesStart < 0 && candidatesEnd < 0
                && SystemClock.uptimeMillis() - lastHostCompositionUpdate > 220) {
            // The host ended our composing region itself (cursor move / new field).
            debug("host ended composing region; clearing internal composition");
            composition = "";
            pinyinCaret = 0;
            currentCandidates = Collections.emptyList();
            hostComposingActive = false;
            hostCompositionCaret = 0;
            updateCandidatesUi();
        } else if (composition.isEmpty()) {
            // Cursor moves change the preceding character; refresh next-word
            // suggestions (and hide them when a selection is active).
            updateCandidatesUi();
        }
        if (manualTitleLearningPending) {
            tryLearnPendingManualTitle(getCurrentInputConnection(), false);
        }
    }

    // ------------------------------------------------------------------
    // async initialization
    // ------------------------------------------------------------------

    private void loadDictionary() {
        PinyinEngine pinyinEngine = null;
        try (InputStream chars = getAssets().open("dict/chars.tsv.gz");
             InputStream words = getAssets().open("dict/words.tsv.gz")) {
            pinyinEngine = new PinyinEngine();
            pinyinEngine.load(chars, words);
            engine = pinyinEngine;
            engineReady = true;
        } catch (Throwable t) {
            engineError = shortError(t);
            Log.e(TAG, "dictionary load failed", t);
        }
        if (pinyinEngine != null) {
            // Optional million-entry coverage layer; a failure here must not
            // disable the main dictionary.
            try (InputStream extra = getAssets().open("dict/extra-words.tsv.gz")) {
                pinyinEngine.loadExtra(extra);
            } catch (Throwable t) {
                Log.e(TAG, "extra dictionary load failed", t);
            }
        }
        try (InputStream en = getAssets().open("dict/english.tsv.gz")) {
            EnglishDictionary dictionary = new EnglishDictionary();
            dictionary.load(en);
            englishEngine = dictionary;
            englishReady = true;
        } catch (Throwable t) {
            englishError = shortError(t);
            Log.e(TAG, "english dictionary load failed", t);
        }
        try (InputStream wubi = getAssets().open("dict/wubi.tsv.gz")) {
            WubiEngine e = new WubiEngine();
            e.load(wubi);
            wubiEngine = e;
            wubiReady = true;
        } catch (Throwable t) {
            wubiError = shortError(t);
            Log.e(TAG, "wubi dictionary load failed", t);
        }
        try (InputStream cangjie = getAssets().open("dict/cangjie.tsv.gz")) {
            CangjieEngine e = new CangjieEngine();
            e.load(cangjie);
            cangjieEngine = e;
            cangjieReady = true;
        } catch (Throwable t) {
            cangjieError = shortError(t);
            Log.e(TAG, "cangjie dictionary load failed", t);
        }
        try (InputStream stroke = getAssets().open("dict/stroke.tsv.gz")) {
            StrokeEngine e = new StrokeEngine();
            e.load(stroke);
            strokeEngine = e;
            strokeReady = true;
        } catch (Throwable t) {
            strokeError = shortError(t);
            Log.e(TAG, "stroke dictionary load failed", t);
        }
        try (InputStream en = getAssets().open("dict/english.tsv.gz");
             InputStream words = getAssets().open("dict/words.tsv.gz");
             InputStream chars = getAssets().open("dict/chars.tsv.gz")) {
            MorseEngine e = new MorseEngine();
            e.load(en, words, chars);
            morseEngine = e;
            morseReady = true;
        } catch (Throwable t) {
            morseError = shortError(t);
            Log.e(TAG, "morse dictionary load failed", t);
        }
        try {
            zhVariantConverter = loadZhVariantConverter();
        } catch (Throwable t) {
            Log.e(TAG, "zh variant dictionary load failed", t);
        }
        mainHandler.post(() -> {
            if (view != null) updateCandidatesUi();
        });
    }

    private ZhVariantConverter loadZhVariantConverter() throws IOException {
        try (InputStream a = new GZIPInputStream(
                getAssets().open("zhconverter/STCharacters.txt.gz"));
             InputStream b = new GZIPInputStream(
                     getAssets().open("zhconverter/STPhrases.txt.gz"));
             InputStream c = new GZIPInputStream(
                     getAssets().open("zhconverter/TSCharacters.txt.gz"));
             InputStream d = new GZIPInputStream(
                     getAssets().open("zhconverter/TSPhrases.txt.gz"))) {
            return ZhVariantConverter.load(a, b, c, d);
        }
    }

    private ZhVariantConverter getZhVariantConverter() throws IOException {
        ZhVariantConverter converter = zhVariantConverter;
        if (converter != null) return converter;
        synchronized (this) {
            if (zhVariantConverter == null) {
                zhVariantConverter = loadZhVariantConverter();
            }
            return zhVariantConverter;
        }
    }

    // ------------------------------------------------------------------
    // locally learned word ranking
    // ------------------------------------------------------------------

    private static String learnedKey(String mode, String input, String word) {
        return mode + '\u0001' + input + '\u0001' + word;
    }

    private static String learnedGroupKey(String mode, String input) {
        return mode + '\u0001' + input;
    }

    private void loadLearned() {
        if (learnedPrefs == null) return;
        String blob = learnedPrefs.getString(LEARNED_ENTRIES, "");
        if (blob != null && !blob.isEmpty()) {
            for (String line : blob.split("\n")) {
                String[] f = line.split("\t", 4);
                if (f.length != 4) continue;
                try {
                    int count = Integer.parseInt(f[3]);
                    if (count > 0) {
                        learned.put(learnedKey(f[0], f[1], f[2]), count);
                        Map<String, Integer> group =
                                learnedByInput.get(learnedGroupKey(f[0], f[1]));
                        if (group == null) {
                            group = new HashMap<>();
                            learnedByInput.put(learnedGroupKey(f[0], f[1]), group);
                        }
                        group.put(f[2], count);
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        String nextBlob = learnedPrefs.getString(LEARNED_NEXT, "");
        if (nextBlob != null && !nextBlob.isEmpty()) {
            for (String line : nextBlob.split("\n")) {
                String[] f = line.split("\t", 3);
                if (f.length != 3) continue;
                try {
                    int count = Integer.parseInt(f[2]);
                    if (count > 0) {
                        Map<String, Integer> group = nextCounts.get(f[0]);
                        if (group == null) {
                            group = new HashMap<>();
                            nextCounts.put(f[0], group);
                        }
                        Integer old = group.put(f[1], count);
                        if (old == null) nextPairCount++;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        if (nextPairCount > NEXT_PAIR_LIMIT) pruneNextCounts();
        String emailBlob = learnedPrefs.getString(LEARNED_EMAIL, "");
        if (emailBlob != null && !emailBlob.isEmpty()) {
            for (String line : emailBlob.split("\n")) {
                String[] f = line.split("\t", 2);
                if (f.length != 2) continue;
                try {
                    int count = Integer.parseInt(f[1]);
                    if (count > 0) emailSuffixCounts.put(f[0], count);
                } catch (NumberFormatException ignored) {
                }
            }
        }
        String pendingBlob = learnedPrefs.getString(LEARNED_PENDING, "");
        if (pendingBlob != null && !pendingBlob.isEmpty()) {
            for (String line : pendingBlob.split("\n")) {
                String[] f = line.split("\t", 4);
                if (f.length != 4) continue;
                try {
                    int count = Integer.parseInt(f[3]);
                    if (count > 0) {
                        pendingUnknown.put(learnedKey(f[0], f[1], f[2]), count);
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        if (pendingUnknown.size() > PENDING_LIMIT) prunePendingUnknown();
    }

    private void pruneLearned() {
        if (learned.size() <= LEARNED_LIMIT) return;
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(learned.entrySet());
        Collections.sort(entries, (a, b) -> Integer.compare(a.getValue(), b.getValue()));
        int remove = Math.max(1, learned.size() - (LEARNED_LIMIT * 9 / 10));
        for (int i = 0; i < remove && i < entries.size(); i++) {
            String key = entries.get(i).getKey();
            learned.remove(key);
            String[] p = key.split("\u0001", 3);
            if (p.length == 3) {
                String groupKey = learnedGroupKey(p[0], p[1]);
                Map<String, Integer> group = learnedByInput.get(groupKey);
                if (group != null) {
                    group.remove(p[2]);
                    if (group.isEmpty()) learnedByInput.remove(groupKey);
                }
            }
        }
    }

    private void recordLearned(String mode, String input, String word) {
        if (input == null || input.isEmpty() || word == null || word.isEmpty()) return;
        String key = learnedKey(mode, input, word);
        if (shouldDeferUnknownWord(mode, word, key)) {
            int pending = pendingUnknown.getOrDefault(key, 0) + 1;
            if (pending < 2) {
                pendingUnknown.put(key, pending);
                if (pendingUnknown.size() > PENDING_LIMIT) prunePendingUnknown();
                markLearnedDirty();
            } else {
                // The first use was kept as pending, so the promoted word starts
                // with a count of 2 rather than restarting at 1.
                pendingUnknown.remove(key);
                recordConfirmedLearned(mode, input, word, pending);
            }
            return;
        }
        Integer old = learned.get(key);
        int count = old == null ? 1 : old + 1;
        recordConfirmedLearned(mode, input, word, count);
    }

    /**
     * True for a pinyin-mode word that is not in the main dictionary, not a
     * manually-added custom word, and not already learned. Such a word waits
     * for its second use before joining the personalized dictionary, while the
     * pending count still includes the first use.
     */
    private boolean shouldDeferUnknownWord(String mode, String word, String key) {
        if (!"26".equals(mode) && !"9".equals(mode) && !"14".equals(mode)) return false;
        if (word.length() < 2 || !containsHan(word)) return false;
        if (learned.containsKey(key)) return false;
        if (customWords != null && customWords.contains(word)) return false;
        if (engine == null || !engineReady) return false;
        return !engine.containsWord(word);
    }

    private void recordConfirmedLearned(String mode, String input, String word, int count) {
        if (count <= 0) return;
        if (count > 100000) count = 100000;
        String key = learnedKey(mode, input, word);
        learned.put(key, count);
        String groupKey = learnedGroupKey(mode, input);
        Map<String, Integer> group = learnedByInput.get(groupKey);
        if (group == null) {
            group = new HashMap<>();
            learnedByInput.put(groupKey, group);
        }
        group.put(word, count);
        if (learned.size() > LEARNED_LIMIT) pruneLearned();
        markLearnedDirty();
    }

    private void markLearnedDirty() {
        learnedDirty = true;
        mainHandler.removeCallbacks(learnedFlushRunnable);
        mainHandler.postDelayed(learnedFlushRunnable, 700);
    }

    private void prunePendingUnknown() {
        if (pendingUnknown.size() <= PENDING_LIMIT) return;
        int remove = Math.max(1, pendingUnknown.size() - (PENDING_LIMIT * 9 / 10));
        for (String key : new ArrayList<>(pendingUnknown.keySet())) {
            if (remove-- <= 0) break;
            pendingUnknown.remove(key);
        }
    }

    private void pruneNextCounts() {
        if (nextPairCount <= NEXT_PAIR_LIMIT) return;
        List<String[]> flat = new ArrayList<>();
        for (Map.Entry<String, Map<String, Integer>> prev : nextCounts.entrySet()) {
            for (Map.Entry<String, Integer> next : prev.getValue().entrySet()) {
                flat.add(new String[]{prev.getKey(), next.getKey(),
                        String.valueOf(next.getValue())});
            }
        }
        Collections.sort(flat, (a, b) -> Integer.compare(
                Integer.parseInt(a[2]), Integer.parseInt(b[2])));
        int remove = Math.max(1, nextPairCount - (NEXT_PAIR_LIMIT * 9 / 10));
        for (int i = 0; i < remove && i < flat.size(); i++) {
            String previous = flat.get(i)[0];
            String next = flat.get(i)[1];
            Map<String, Integer> group = nextCounts.get(previous);
            if (group == null) continue;
            if (group.remove(next) != null) nextPairCount--;
            if (group.isEmpty()) nextCounts.remove(previous);
        }
    }

    private void recordNextChar(String previous, String next) {
        if (previous == null || previous.isEmpty() || next == null || next.isEmpty()) return;
        Map<String, Integer> group = nextCounts.get(previous);
        if (group == null) {
            group = new HashMap<>();
            nextCounts.put(previous, group);
        }
        Integer old = group.get(next);
        int count = old == null ? 1 : old + 1;
        if (count > 100000) count = 100000;
        group.put(next, count);
        if (old == null) nextPairCount++;
        if (nextPairCount > NEXT_PAIR_LIMIT) pruneNextCounts();
        learnedDirty = true;
        mainHandler.removeCallbacks(learnedFlushRunnable);
        mainHandler.postDelayed(learnedFlushRunnable, 700);
    }

    private void recordEmailSuffix(String suffix) {
        if (suffix == null || suffix.isEmpty()) return;
        Integer old = emailSuffixCounts.get(suffix);
        int count = old == null ? 1 : old + 1;
        if (count > 100000) count = 100000;
        emailSuffixCounts.put(suffix, count);
        learnedDirty = true;
        mainHandler.removeCallbacks(learnedFlushRunnable);
        mainHandler.postDelayed(learnedFlushRunnable, 700);
    }

    private int learnedScore(String mode, String input, String word) {
        Integer count = learned.get(learnedKey(mode, input, word));
        return count == null ? 0 : count;
    }

    private List<Candidate> applyLearnedRanking(List<Candidate> candidates,
                                                String mode, String input) {
        if (candidates == null || candidates.size() <= 1
                || input == null || input.isEmpty()) return candidates;
        List<Candidate> sorted = new ArrayList<>(candidates);
        Collections.sort(sorted, (a, b) -> Integer.compare(
                learnedScore(mode, input, b.text),
                learnedScore(mode, input, a.text)));
        return sorted;
    }

    private List<String> applyLearnedRankingStrings(List<String> candidates,
                                                     String mode, String input) {
        if (candidates == null || candidates.size() <= 1
                || input == null || input.isEmpty()) return candidates;
        List<String> sorted = new ArrayList<>(candidates);
        Collections.sort(sorted, (a, b) -> Integer.compare(
                learnedScore(mode, input, b),
                learnedScore(mode, input, a)));
        return sorted;
    }

    /** Add previously selected whole phrases that the dictionary engine did not produce. */
    private List<Candidate> injectLearnedCandidates(List<Candidate> candidates,
                                                    String mode, String input) {
        Map<String, Integer> group = learnedByInput.get(learnedGroupKey(mode, input));
        if (group == null || group.isEmpty()) return candidates;
        List<Candidate> out = new ArrayList<>(candidates);
        Set<String> present = new HashSet<>();
        for (Candidate c : candidates) present.add(c.text);
        for (String word : group.keySet()) {
            if (!word.isEmpty() && !present.contains(word)) {
                String reading = engine == null ? "" : engine.readingForText(word);
                out.add(new Candidate(word, input.length(), false, reading));
                present.add(word);
            }
        }
        return out;
    }

    private List<Candidate> applyContextRanking(List<Candidate> candidates,
                                                String before, String after) {
        if (candidates == null || candidates.size() <= 1 || engine == null) return candidates;
        if ((before == null || before.isEmpty()) && (after == null || after.isEmpty())) {
            return candidates;
        }
        List<Candidate> sorted = new ArrayList<>(candidates);
        Map<Candidate, Double> scores = new HashMap<>();
        for (Candidate c : sorted) {
            scores.put(c, engine.contextScore(before, c.text, after));
        }
        Collections.sort(sorted, (a, b) -> Double.compare(
                scores.getOrDefault(b, 0.0), scores.getOrDefault(a, 0.0)));
        return sorted;
    }

    private String committedBefore(int max) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return "";
        CharSequence before = ic.getTextBeforeCursor(max + 40, 0);
        if (before == null) return "";
        String s = before.toString();
        if (!composition.isEmpty() && hostComposingActive && s.endsWith(composition)) {
            s = s.substring(0, s.length() - composition.length());
        }
        if (s.length() > max) s = s.substring(s.length() - max);
        return s;
    }

    private String committedAfter(int max) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return "";
        CharSequence after = ic.getTextAfterCursor(max, 0);
        return after == null ? "" : after.toString();
    }

    private void cancelManualBuild() {
        manualInput = null;
        manualMode = null;
        manualText.setLength(0);
    }

    private void flushLearned() {
        if (learnedPrefs == null || !learnedDirty) return;
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, Integer> e : learned.entrySet()) {
            String[] p = e.getKey().split("\u0001", 3);
            if (p.length != 3) continue;
            b.append(p[0]).append('\t').append(p[1]).append('\t')
                    .append(p[2]).append('\t').append(e.getValue()).append('\n');
        }
        StringBuilder next = new StringBuilder();
        for (Map.Entry<String, Map<String, Integer>> prev : nextCounts.entrySet()) {
            for (Map.Entry<String, Integer> n : prev.getValue().entrySet()) {
                next.append(prev.getKey()).append('\t').append(n.getKey())
                        .append('\t').append(n.getValue()).append('\n');
            }
        }
        StringBuilder email = new StringBuilder();
        for (Map.Entry<String, Integer> e : emailSuffixCounts.entrySet()) {
            email.append(e.getKey()).append('\t').append(e.getValue()).append('\n');
        }
        StringBuilder pending = new StringBuilder();
        for (Map.Entry<String, Integer> e : pendingUnknown.entrySet()) {
            String[] p = e.getKey().split("\u0001", 3);
            if (p.length != 3) continue;
            pending.append(p[0]).append('\t').append(p[1]).append('\t')
                    .append(p[2]).append('\t').append(e.getValue()).append('\n');
        }
        learnedPrefs.edit()
                .putString(LEARNED_ENTRIES, b.toString())
                .putString(LEARNED_NEXT, next.toString())
                .putString(LEARNED_EMAIL, email.toString())
                .putString(LEARNED_PENDING, pending.toString())
                .apply();
        learnedDirty = false;
    }

    private static boolean containsHan(String text) {
        if (text == null) return false;
        for (int i = 0; i < text.length(); i++) {
            Character.UnicodeBlock block = Character.UnicodeBlock.of(text.charAt(i));
            if (block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS
                    || block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A) {
                return true;
            }
        }
        return false;
    }

    private void ensureHandwritingInit() {
        if (handInitStarted) return;
        handInitStarted = true;
        if (handExecutor == null) return;
        handExecutor.execute(() -> {
            HCCRRecognizer old = null;
            OchwproRecognizer current = null;
            String legacyError = null;
            String currentError = null;
            try {
                HCCRRecognizer.loadNativeLibrary("hccr_jni");
                old = new HCCRRecognizer(getAssets(), HAND_LEGACY_PARAM,
                        HAND_LEGACY_BIN, HAND_LEGACY_CHARSET);
            } catch (Throwable t) {
                legacyError = shortError(t);
                Log.e(TAG, "legacy handwriting init failed", t);
            }
            try {
                current = new OchwproRecognizer(getAssets(), HAND_MODEL, HAND_CHARSET);
            } catch (Throwable t) {
                currentError = shortError(t);
                Log.e(TAG, "ochwpro handwriting init failed", t);
            }
            try {
                if (old == null && current == null) {
                    throw new IOException(legacyError != null ? legacyError
                            : (currentError != null ? currentError : "手写模型加载失败"));
                }
                synchronized (handLock) {
                    legacyRecognizer = old;
                    recognizer = current;
                }
                handSelectedModel = Prefs.getHandwritingModel(this);
                handReady = true;
                handError = legacyError != null ? legacyError : currentError;
                mainHandler.post(() -> {
                    if (currentPage() == Page.HANDWRITING) {
                        if (pendingHandPoints != null || pendingHandGray != null) {
                            processPendingHandwriting();
                        }
                        else updateCandidatesUi();
                    }
                });
            } catch (Throwable t) {
                handError = shortError(t);
                Log.e(TAG, "handwriting init failed", t);
                mainHandler.post(() -> {
                    if (currentPage() == Page.HANDWRITING) updateCandidatesUi();
                });
            }
        });
    }

    private static String shortError(Throwable t) {
        String s = t.getMessage();
        if (s == null || s.isEmpty()) s = t.getClass().getSimpleName();
        return s.length() > 100 ? s.substring(0, 100) : s;
    }

    private static String throwableChain(Throwable t) {
        if (t == null) return "未知错误";
        StringBuilder out = new StringBuilder();
        int depth = 0;
        Throwable current = t;
        while (current != null && depth < 4) {
            if (depth > 0) out.append(" <- ");
            out.append(current.getClass().getSimpleName());
            String message = current.getMessage();
            if (message != null && !message.isEmpty()) out.append(": ").append(message);
            current = current.getCause();
            depth++;
        }
        return out.toString();
    }

    private void processPendingHandwriting() {
        if (pendingHandPoints == null && pendingHandGray == null) return;
        if (!handReady || (recognizer == null && legacyRecognizer == null)) {
            updateCandidatesUi();
            return;
        }
        if (Prefs.HANDWRITING_LEGACY.equals(Prefs.getHandwritingModel(this))) {
            byte[] gray = pendingHandGray;
            int width = pendingHandW;
            int height = pendingHandH;
            pendingHandGray = null;
            pendingHandW = 0;
            pendingHandH = 0;
            pendingHandPoints = null;
            pendingHandCounts = null;
            if (legacyRecognizer == null) {
                handCandidates.clear();
                handStatus = "旧手写模型不可用";
                updateCandidatesUi();
                return;
            }
            if (gray == null) return;
            submitLegacyHandwritingRecognition(gray, width, height);
            return;
        }
        float[] points = pendingHandPoints;
        int[] counts = pendingHandCounts;
        if (points == null || counts == null || recognizer == null) {
            pendingHandGray = null;
            pendingHandW = 0;
            pendingHandH = 0;
            pendingHandPoints = null;
            pendingHandCounts = null;
            handCandidates.clear();
            handStatus = "ochwpro 手写模型不可用";
            updateCandidatesUi();
            return;
        }
        pendingHandPoints = null;
        pendingHandCounts = null;
        pendingHandGray = null;
        pendingHandW = 0;
        pendingHandH = 0;
        submitHandwritingRecognition(points, counts);
    }

    private void submitLegacyHandwritingRecognition(final byte[] gray, final int width,
                                                    final int height) {
        final long seq = ++handRequestSeq;
        handCandidates.clear();
        handStatus = "识别中…";
        updateCandidatesUi();
        handExecutor.execute(() -> {
            try {
                float[] input = new float[64 * 64];
                List<HandGuess> results;
                synchronized (handLock) {
                    if (legacyRecognizer == null) throw new IOException("旧手写模型未就绪");
                    if (!legacyRecognizer.preprocess(gray, width, height, input)) {
                        throw new IOException("预处理失败");
                    }
                    results = recognizeHandEnsemble(legacyRecognizer, input);
                }
                mainHandler.post(() -> {
                    if (currentPage() != Page.HANDWRITING || seq != handRequestSeq) return;
                    handCandidates.clear();
                    if (results == null || results.isEmpty()) {
                        handStatus = "未识别到汉字，请重写";
                    } else {
                        handStatus = null;
                        List<HandGuess> ranked = rerankHandGuesses(results);
                        int limit = Math.min(16, ranked.size());
                        for (int i = 0; i < limit; i++) {
                            HandGuess guess = ranked.get(i);
                            handCandidates.add(new Candidate(guess.text, 0));
                        }
                        if (handCandidates.isEmpty()) handStatus = "未识别到汉字，请重写";
                    }
                    updateCandidatesUi();
                });
            } catch (Throwable t) {
                Log.e(TAG, "handwriting recognition failed", t);
                mainHandler.post(() -> {
                    if (currentPage() != Page.HANDWRITING || seq != handRequestSeq) return;
                    handCandidates.clear();
                    handStatus = "识别失败，请重写";
                    updateCandidatesUi();
                });
            }
        });
    }

    private List<HandGuess> recognizeHandEnsemble(HCCRRecognizer r, float[] input) {
        List<float[]> variants = new ArrayList<>();
        List<Float> weights = new ArrayList<>();
        variants.add(input);
        weights.add(1.5f);
        variants.add(shiftHandInput(input, 1, 0));
        weights.add(0.8f);
        variants.add(shiftHandInput(input, -1, 0));
        weights.add(0.8f);
        variants.add(shiftHandInput(input, 0, 1));
        weights.add(0.8f);
        variants.add(shiftHandInput(input, 0, -1));
        weights.add(0.8f);
        variants.add(morphHandInput(input, true));
        weights.add(0.65f);
        variants.add(morphHandInput(input, false));
        weights.add(0.65f);
        Map<String, Float> sums = new HashMap<>();
        for (int i = 0; i < variants.size(); i++) {
            float w = weights.get(i);
            HCCRRecognizer.Result[] results = r.predict(variants.get(i), 24);
            if (results == null) continue;
            for (HCCRRecognizer.Result result : results) {
                if (result == null || result.text == null || result.text.isEmpty()) continue;
                Float old = sums.get(result.text);
                sums.put(result.text, (old == null ? 0f : old) + result.probability * w);
            }
        }
        List<Map.Entry<String, Float>> entries = new ArrayList<>(sums.entrySet());
        Collections.sort(entries, (a, b) -> Float.compare(b.getValue(), a.getValue()));
        List<HandGuess> out = new ArrayList<>();
        for (Map.Entry<String, Float> e : entries) {
            out.add(new HandGuess(e.getKey(), e.getValue()));
        }
        return out;
    }

    private float[] shiftHandInput(float[] input, int dx, int dy) {
        float[] out = new float[64 * 64];
        for (int y = 0; y < 64; y++) {
            int sy = y - dy;
            if (sy < 0 || sy >= 64) continue;
            for (int x = 0; x < 64; x++) {
                int sx = x - dx;
                if (sx < 0 || sx >= 64) continue;
                out[y * 64 + x] = input[sy * 64 + sx];
            }
        }
        return out;
    }

    private float[] morphHandInput(float[] input, boolean dilate) {
        float[] out = new float[64 * 64];
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                float best = dilate ? 0f : 1f;
                for (int oy = -1; oy <= 1; oy++) {
                    int ny = y + oy;
                    if (ny < 0 || ny >= 64) continue;
                    for (int ox = -1; ox <= 1; ox++) {
                        int nx = x + ox;
                        if (nx < 0 || nx >= 64) continue;
                        float v = input[ny * 64 + nx];
                        best = dilate ? Math.max(best, v) : Math.min(best, v);
                    }
                }
                out[y * 64 + x] = best;
            }
        }
        return out;
    }

    private void submitHandwritingRecognition(final float[] points, final int[] counts) {
        final long seq = ++handRequestSeq;
        handCandidates.clear();
        handStatus = "识别中…";
        updateCandidatesUi();
        handExecutor.execute(() -> {
            try {
                List<HandGuess> results;
                synchronized (handLock) {
                    if (recognizer == null) throw new IOException("手写模型未就绪");
                    OchwproRecognizer.Result[] raw = recognizer.predict(points, counts, 32);
                    results = new ArrayList<>();
                    for (OchwproRecognizer.Result item : raw) {
                        if (item == null || item.text == null || item.text.isEmpty()) continue;
                        results.add(new HandGuess(item.text, item.probability));
                    }
                }
                mainHandler.post(() -> {
                    if (currentPage() != Page.HANDWRITING || seq != handRequestSeq) return;
                    handCandidates.clear();
                    if (results == null || results.isEmpty()) {
                        handStatus = "未识别到汉字，请重写";
                    } else {
                        handStatus = null;
                        List<HandGuess> ranked = rerankHandGuesses(results);
                        int limit = Math.min(16, ranked.size());
                        for (int i = 0; i < limit; i++) {
                            HandGuess guess = ranked.get(i);
                            handCandidates.add(new Candidate(guess.text, 0));
                        }
                        if (handCandidates.isEmpty()) handStatus = "未识别到汉字，请重写";
                    }
                    updateCandidatesUi();
                });
            } catch (Throwable t) {
                Log.e(TAG, "handwriting recognition failed", t);
                mainHandler.post(() -> {
                    if (currentPage() != Page.HANDWRITING || seq != handRequestSeq) return;
                    handCandidates.clear();
                    handStatus = "识别失败，请重写";
                    updateCandidatesUi();
                });
            }
        });
    }

    private List<HandGuess> rerankHandGuesses(List<HandGuess> guesses) {
        if (guesses == null || guesses.size() <= 1) return guesses;
        String before = committedBefore(8);
        String after = committedAfter(8);
        if ((before.isEmpty() && after.isEmpty()) || engine == null) return guesses;
        List<HandGuess> sorted = new ArrayList<>(guesses);
        Collections.sort(sorted, (a, b) -> Double.compare(
                handRankScore(b, before, after), handRankScore(a, before, after)));
        return sorted;
    }

    private double handRankScore(HandGuess guess, String before, String after) {
        double p = Math.max(1e-7, guess.probability);
        double score = Math.log(p);
        if (engineReady && engine != null) {
            double context = engine.contextScore(before, guess.text, after);
            if (context > 0) score += Math.min(3.0, context * 0.28);
        }
        return score;
    }

    // ------------------------------------------------------------------
    // page / ui helpers
    // ------------------------------------------------------------------

    private Page currentPage() {
        if (panelPage != null) return panelPage;
        if (englishMode) return Page.EN_QWERTY;
        if (cnLayout == ChineseLayout.T9) return Page.T9;
        if (cnLayout == ChineseLayout.FOURTEEN) return Page.FOURTEEN;
        if (cnLayout == ChineseLayout.WUBI) return Page.WUBI;
        if (cnLayout == ChineseLayout.CANGJIE) return Page.CANGJIE;
        if (cnLayout == ChineseLayout.STROKE) return Page.STROKE;
        if (cnLayout == ChineseLayout.MORSE) return Page.MORSE;
        if (cnLayout == ChineseLayout.HANDWRITING) return Page.HANDWRITING;
        return Page.CN_QWERTY;
    }

    private void refreshAll() {
        if (view == null) return;
        if (currentPage() == Page.HANDWRITING) ensureHandwritingInit();
        view.setMorseChinese(morseChinese);
        view.setEnterLabel(computeEnterLabel());
        view.setMode(currentPage(), englishMode, cnLayout, shift.get(), symbolPageIndex);
        updateCandidatesUi();
    }

    private void ensureImeLmInit() {
        if (!Prefs.isImeLmEnabled(this)) return;
        final String desired = Prefs.getImeLmModel(this);
        final int generation;
        synchronized (handLock) {
            if (imeLmShutdown) return;
            if (imeLmInitStarted && (imeLmLoadingModel == null
                    || !desired.equals(imeLmLoadingModel))) {
                // A different model was selected while the old load was in
                // flight. Invalidate it; its worker will close the stale result.
                imeLmGeneration++;
                imeLmInitStarted = false;
                imeLmLoadingModel = null;
            }
            if (imeLmReady && desired.equals(imeLmLoadedModel)) return;
            if (imeLmInitStarted && desired.equals(imeLmLoadingModel)) return;
            if (!imeLmInitStarted && desired.equals(imeLmFailedModel)) return;
            if (lmExecutor == null) return;
            imeLmInitStarted = true;
            imeLmLoadingModel = desired;
            generation = ++imeLmGeneration;
        }
        try {
            lmExecutor.execute(() -> loadImeLm(desired, generation));
        } catch (Throwable t) {
            synchronized (handLock) {
                if (generation == imeLmGeneration) {
                    imeLmInitStarted = false;
                    imeLmLoadingModel = null;
                }
            }
            imeLmError = shortError(t);
            Log.e(TAG, "ime-lm init schedule failed", t);
        }
    }

    private void loadImeLm(String model, int generation) {
        ImeReranker created = null;
        try {
            created = Prefs.IME_LM_MODEL_8M.equals(model)
                    ? new ImeLm8Reranker(getAssets())
                    : new ImeLmReranker(getAssets(), "ime-lm-4m.onnx", "ime-lm-vocab.json");
            ImeReranker old;
            synchronized (imeLmUseLock) {
                synchronized (handLock) {
                    if (imeLmShutdown || generation != imeLmGeneration) {
                        try { created.close(); } catch (Throwable ignored) {}
                        return;
                    }
                    old = imeLmReranker;
                    imeLmReranker = created;
                    imeLmLoadedModel = model;
                    imeLmReady = true;
                    imeLmError = null;
                    imeLmInitStarted = false;
                    imeLmLoadingModel = null;
                    imeLmFailedModel = null;
                }
                if (old != null) {
                    try { old.close(); } catch (Throwable ignored) {}
                }
            }
            mainHandler.post(() -> {
                Page p = currentPage();
                if (p == Page.CN_QWERTY || p == Page.T9 || p == Page.FOURTEEN) {
                    updateCandidatesUi();
                }
            });
        } catch (Throwable t) {
            if (created != null) {
                try { created.close(); } catch (Throwable ignored) {}
            }
            synchronized (handLock) {
                if (imeLmShutdown || generation != imeLmGeneration) return;
                imeLmInitStarted = false;
                imeLmLoadingModel = null;
                imeLmFailedModel = model;
                imeLmError = shortError(t);
                // Keep an already-loaded old model usable as a fallback.
                imeLmReady = imeLmReranker != null;
            }
            Log.e(TAG, "ime-lm init failed", t);
            new VoiceDiagnostics.Record("Java ORT 初始化（"
                    + (Prefs.IME_LM_MODEL_8M.equals(model) ? "8M" : "4M") + " 重排）")
                    .field("错误", throwableChain(t))
                    .save(this);
        }
    }

    private List<Candidate> applyImeLmRerank(List<Candidate> found, String composition) {
        if (found == null || found.size() < 2 || !Prefs.isImeLmEnabled(this)) return found;
        ensureImeLmInit();
        if (!imeLmReady) return found;
        try {
            Set<String> coreWords = new HashSet<>();
            if (engine != null) {
                for (Candidate c : found) {
                    if (c != null && !c.corrected
                            && c.consume == composition.length()
                            && engine.containsWord(c.text)) {
                        coreWords.add(c.text);
                    }
                }
            }
            String context = committedBefore(80);
            synchronized (imeLmUseLock) {
                ImeReranker reranker;
                synchronized (handLock) { reranker = imeLmReranker; }
                if (reranker == null) return found;
                return reranker.rerank(context, found, composition.length(), coreWords);
            }
        } catch (Throwable t) {
            imeLmError = shortError(t);
            Log.e(TAG, "ime-lm rerank failed", t);
            return found;
        }
    }

    private void updateCandidatesUi() {
        if (view == null) return;
        nextCharCandidates = Collections.emptyList();
        List<Candidate> email = buildEmailCandidates();
        emailCandidates = email;
        if (!email.isEmpty()) {
            currentCandidates = email;
            view.setCandidates(email, "", null);
            view.setPinyinCorrection(null);
            syncPinyinCaretUi();
            return;
        }
        Page page = currentPage();
        if (page == Page.CN_QWERTY || page == Page.T9 || page == Page.FOURTEEN) {
            if (!composition.isEmpty()) {
                if (engineReady && engine != null) {
                    List<Candidate> found = page == Page.CN_QWERTY
                            ? engine.candidatesForPinyin(composition, 100)
                            : page == Page.T9
                            ? engine.candidatesForT9(composition, 100)
                            : engine.candidatesFor14(composition, 100);
                    if (page == Page.CN_QWERTY && isEnglishWord(composition)) {
                        List<Candidate> kept = new ArrayList<>();
                        for (Candidate candidate : found) {
                            if (!candidate.reading.startsWith("⇄ ")
                                    && !candidate.reading.startsWith("→ ")) {
                                kept.add(candidate);
                            }
                        }
                        found = kept;
                    }
                    String mode = page == Page.CN_QWERTY ? "26"
                            : page == Page.T9 ? "9" : "14";
                    found = injectLearnedCandidates(found, mode, composition);
                    found = applyContextRanking(found,
                            committedBefore(8), committedAfter(8));
                    found = applyLearnedRanking(found, mode, composition);
                    found = injectPriorityCustomWords(found, mode, composition);
                    if (found.size() > 50) {
                        found = new ArrayList<>(found.subList(0, 50));
                    }
                    found = applyImeLmRerank(found, composition);
                    currentCandidates = found;
                    view.setCandidates(found, composition,
                            found.isEmpty() ? "无候选，按空格提交原文" : null);
                } else {
                    currentCandidates = Collections.emptyList();
                    view.setCandidates(Collections.emptyList(), composition,
                            engineError != null ? "词库加载失败：" + engineError : "词库加载中…");
                }
            } else {
                List<Candidate> predictions = buildNextCharCandidates();
                if (!predictions.isEmpty()) {
                    nextCharCandidates = predictions;
                    currentCandidates = predictions;
                    // Keep the pinyin row's height (with no text) so associative
                    // characters stay in the candidate row, not the upper strip.
                    view.setCandidates(predictions, " ", null, true);
                } else {
                    currentCandidates = Collections.emptyList();
                    view.setCandidates(Collections.emptyList(), "",
                            page == Page.T9 ? "九键拼音：按 2-9 输入拼音，空格选首选"
                                    : page == Page.FOURTEEN
                                    ? "14键全拼：按字母键输入拼音后点候选字"
                                    : "26键全拼：输入拼音后点候选字");
                }
            }
        } else if (page == Page.WUBI) {
            currentCandidates = Collections.emptyList();
            if (!composition.isEmpty()) {
                if (wubiReady && wubiEngine != null) {
                    List<Candidate> found = wubiEngine.candidatesForCode(composition, 50);
                    found = injectLearnedCandidates(found, "wubi", composition);
                    found = applyContextRanking(found,
                            committedBefore(8), committedAfter(8));
                    found = applyLearnedRanking(found, "wubi", composition);
                    if (found.size() > 50) {
                        found = new ArrayList<>(found.subList(0, 50));
                    }
                    currentCandidates = found;
                    view.setCandidates(found, composition,
                            found.isEmpty() ? "五笔：无此编码" : null);
                } else {
                    currentCandidates = Collections.emptyList();
                    view.setCandidates(Collections.emptyList(), composition,
                            wubiError != null ? "五笔词库加载失败：" + wubiError
                                    : "五笔词库加载中…");
                }
            } else {
                List<Candidate> predictions = buildNextCharCandidates();
                if (!predictions.isEmpty()) {
                    nextCharCandidates = predictions;
                    currentCandidates = predictions;
                    view.setCandidates(predictions, " ", null, true);
                } else {
                    currentCandidates = Collections.emptyList();
                    view.setCandidates(Collections.emptyList(), "", "五笔：输入编码后选字");
                }
            }
        } else if (page == Page.CANGJIE) {
            currentCandidates = Collections.emptyList();
            if (!composition.isEmpty()) {
                if (cangjieReady && cangjieEngine != null) {
                    List<Candidate> found =
                            cangjieEngine.candidatesForCode(composition, 50);
                    found = injectLearnedCandidates(found, "cangjie", composition);
                    found = applyContextRanking(found,
                            committedBefore(8), committedAfter(8));
                    found = applyLearnedRanking(found, "cangjie", composition);
                    if (found.size() > 50) {
                        found = new ArrayList<>(found.subList(0, 50));
                    }
                    currentCandidates = found;
                    view.setCandidates(found, composition,
                            found.isEmpty() ? "仓颉：无此编码" : null);
                } else {
                    currentCandidates = Collections.emptyList();
                    view.setCandidates(Collections.emptyList(), composition,
                            cangjieError != null ? "仓颉词库加载失败：" + cangjieError
                                    : "仓颉词库加载中…");
                }
            } else {
                List<Candidate> predictions = buildNextCharCandidates();
                if (!predictions.isEmpty()) {
                    nextCharCandidates = predictions;
                    currentCandidates = predictions;
                    view.setCandidates(predictions, " ", null, true);
                } else {
                    currentCandidates = Collections.emptyList();
                    view.setCandidates(Collections.emptyList(), "", "仓颉：输入编码后选字");
                }
            }
        } else if (page == Page.STROKE) {
            currentCandidates = Collections.emptyList();
            if (!composition.isEmpty()) {
                if (strokeReady && strokeEngine != null) {
                    List<Candidate> found =
                            strokeEngine.candidatesForInput(composition, 50);
                    found = injectLearnedCandidates(found, "stroke", composition);
                    found = applyContextRanking(found,
                            committedBefore(8), committedAfter(8));
                    found = applyLearnedRanking(found, "stroke", composition);
                    if (found.size() > 50) {
                        found = new ArrayList<>(found.subList(0, 50));
                    }
                    currentCandidates = found;
                    view.setCandidates(found, composition,
                            found.isEmpty() ? "笔画：没有匹配" : null);
                } else {
                    currentCandidates = Collections.emptyList();
                    view.setCandidates(Collections.emptyList(), composition,
                            strokeError != null ? "笔画词库加载失败：" + strokeError
                                    : "笔画词库加载中…");
                }
            } else {
                List<Candidate> predictions = buildNextCharCandidates();
                if (!predictions.isEmpty()) {
                    nextCharCandidates = predictions;
                    currentCandidates = predictions;
                    view.setCandidates(predictions, " ", null, true);
                } else {
                    currentCandidates = Collections.emptyList();
                    view.setCandidates(Collections.emptyList(), "", "笔画：按笔顺输入");
                }
            }
        } else if (page == Page.MORSE) {
            currentCandidates = Collections.emptyList();
            if (view != null) view.setMorseChinese(morseChinese);
            if (!composition.isEmpty()) {
                if (morseReady && morseEngine != null) {
                    List<Candidate> found =
                            morseEngine.candidatesForInput(composition, morseChinese, 50);
                    currentCandidates = found;
                    view.setCandidates(found, composition,
                            found.isEmpty()
                                    ? (morseChinese ? "摩斯：没有匹配的中文" : "摩斯：没有匹配的英文")
                                    : null);
                } else {
                    view.setCandidates(Collections.emptyList(), composition,
                            morseError != null ? "摩斯词库加载失败：" + morseError
                                    : "摩斯词库加载中…");
                }
            } else {
                view.setCandidates(Collections.emptyList(), "",
                        morseChinese ? "摩斯：按 · 和 — 输入中文"
                                : "摩斯：按 · 和 — 输入英文");
            }
        } else if (page == Page.HANDWRITING) {
            currentCandidates = Collections.emptyList();
            if (!handCandidates.isEmpty()) {
                List<Candidate> display = new ArrayList<>();
                for (Candidate c : handCandidates) {
                    String reading = engineReady && engine != null
                            ? engine.readingForText(c.text) : "";
                    display.add(new Candidate(c.text, c.consume, c.corrected, reading));
                }
                view.setCandidates(display, "", null);
            } else {
                String hint;
                if (handStatus != null) hint = handStatus;
                else if (handError != null) hint = "手写模型不可用：" + handError;
                else if (!handReady) hint = "手写模型加载中…";
                else hint = "";
                List<Candidate> predictions = hint.isEmpty()
                        ? buildNextCharCandidates() : Collections.emptyList();
                if (!predictions.isEmpty()) {
                    nextCharCandidates = predictions;
                    currentCandidates = predictions;
                    view.setCandidates(predictions, "", null, true);
                } else {
                    view.setCandidates(Collections.emptyList(), "", hint);
                }
            }
        } else if (page == Page.EN_QWERTY) {
            currentCandidates = Collections.emptyList();
            englishSuggestionWord = "";
            String word = currentEnglishWord();
            boolean shown = false;
            if (englishReady && englishEngine != null && word.length() >= 2) {
                List<String> suggestions = englishEngine.suggest(word, 6);
                suggestions = applyLearnedRankingStrings(suggestions, "en",
                        word.toLowerCase(Locale.ROOT));
                String lowerWord = word.toLowerCase(Locale.ROOT);
                boolean hasExact = false;
                boolean hasPrefix = false;
                for (String suggestion : suggestions) {
                    String lower = suggestion.toLowerCase(Locale.ROOT);
                    if (lower.equals(lowerWord)) hasExact = true;
                    if (lower.startsWith(lowerWord)) hasPrefix = true;
                }
                List<Candidate> corrected = new ArrayList<>();
                // Keep the current word visible even when it is already a
                // complete dictionary word and no completion starts with it.
                if (!hasExact && (suggestions.isEmpty() || !hasPrefix
                        || englishEngine.containsWord(word))) {
                    corrected.add(new Candidate(adaptEnglishCase(word, word),
                            word.length(), false, englishEngine.meaning(word)));
                }
                for (String suggestion : suggestions) {
                    corrected.add(new Candidate(adaptEnglishCase(word, suggestion),
                            word.length(), true, englishEngine.meaning(suggestion)));
                }
                if (!corrected.isEmpty()) {
                    currentCandidates = corrected;
                    englishSuggestionWord = word;
                    view.setCandidates(corrected, word, null);
                    shown = true;
                }
            }
            if (!shown) {
                view.setCandidates(Collections.emptyList(), "",
                        "英文输入：⇧ 点一次首字母大写，点两次大写锁定");
            }
        } else if (page == Page.SYMBOL) {
            currentCandidates = Collections.emptyList();
            view.setCandidates(Collections.emptyList(), "", "常用标点与符号 · 点「更多」看 ASCII 符号");
        } else if (page == Page.NUMBER) {
            currentCandidates = Collections.emptyList();
            view.setCandidates(Collections.emptyList(), "", "数字与常用符号 · 点「返回」回到键盘");
        } else if (page == Page.EMOJI) {
            currentCandidates = Collections.emptyList();
            view.setCandidates(Collections.emptyList(), "", "");
        } else if (page == Page.TRANSLATE) {
            currentCandidates = Collections.emptyList();
            view.setCandidates(Collections.emptyList(), "", "翻译：自动识别原文");
        } else {
            currentCandidates = Collections.emptyList();
            view.setCandidates(Collections.emptyList(), "", "剪贴板：点一项粘贴");
        }
        PinyinCorrection pinyinCorrection = null;
        if (page == Page.CN_QWERTY && !composition.isEmpty()
                && engineReady && engine != null && !isEnglishWord(composition)) {
            pinyinCorrection = engine.correctionForPinyin(composition);
        }
        view.setPinyinCorrection(pinyinCorrection);
        syncPinyinCaretUi();
    }

    /** Suggest email suffixes right after an @ at the cursor. */
    private List<Candidate> buildEmailCandidates() {
        Page page = currentPage();
        if (page != Page.CN_QWERTY && page != Page.T9
                && page != Page.FOURTEEN && page != Page.WUBI
                && page != Page.CANGJIE && page != Page.STROKE
                && page != Page.EN_QWERTY && page != Page.NUMBER
                && page != Page.SYMBOL) {
            return Collections.emptyList();
        }
        if (!composition.isEmpty()) return Collections.emptyList();
        EditorInfo info = getCurrentInputEditorInfo();
        if (info != null && isPasswordInput(info.inputType)) {
            return Collections.emptyList();
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return Collections.emptyList();
        CharSequence selected = ic.getSelectedText(0);
        if (selected != null && selected.length() > 0) return Collections.emptyList();
        CharSequence before = ic.getTextBeforeCursor(1, 0);
        if (before == null || before.length() != 1 || before.charAt(0) != '@') {
            return Collections.emptyList();
        }
        List<String> ranked = EmailSuffixes.ranked(emailSuffixCounts, customEmailSuffixes);
        List<Candidate> out = new ArrayList<>(ranked.size());
        for (String suffix : ranked) {
            // The candidate itself is the suffix; no extra mailbox description.
            out.add(new Candidate(suffix, 0, false, ""));
        }
        return out;
    }

    /** True while a custom word has never been selected as a candidate. */
    private boolean customWordIsUnused(String word, String pinyin) {
        if (word == null || word.isEmpty() || pinyin == null || pinyin.isEmpty()) return false;
        if (learnedScore("26", pinyin, word) > 0) return false;
        if (engine == null) return true;
        String t9 = engine.t9ForText(word);
        if (!t9.isEmpty() && learnedScore("9", t9, word) > 0) return false;
        String fourteen = engine.fourteenForText(word);
        return fourteen.isEmpty() || learnedScore("14", fourteen, word) == 0;
    }

    /** Unused custom words whose pinyin/T9 exactly matches the current composition. */
    private List<Candidate> customWordCandidates(String mode, String input) {
        EditorInfo info = getCurrentInputEditorInfo();
        if (info != null && isPasswordInput(info.inputType)) {
            return Collections.emptyList();
        }
        if (customWords.isEmpty() || !engineReady || engine == null) {
            return Collections.emptyList();
        }
        List<Candidate> out = new ArrayList<>();
        for (String word : customWords) {
            if (word == null || word.isEmpty()) continue;
            String pinyin = engine.pinyinForText(word);
            if (pinyin.isEmpty() || !customWordIsUnused(word, pinyin)) continue;
            String key;
            if ("26".equals(mode)) key = pinyin;
            else if ("9".equals(mode)) key = engine.t9ForText(word);
            else if ("14".equals(mode)) key = engine.fourteenForText(word);
            else continue;
            if (key.isEmpty() || !key.equals(input)) continue;
            out.add(new Candidate(word, input.length(), false,
                    engine.readingForText(word)));
        }
        return out;
    }

    /** Custom words get one priority round, then ranking follows normal learned counts. */
    private List<Candidate> injectPriorityCustomWords(List<Candidate> candidates,
                                                       String mode, String input) {
        List<Candidate> top = customWordCandidates(mode, input);
        if (top.isEmpty()) return candidates;
        Set<String> topTexts = new HashSet<>();
        for (Candidate c : top) topTexts.add(c.text);
        List<Candidate> out = new ArrayList<>(top);
        for (Candidate c : candidates) {
            if (!topTexts.contains(c.text)) out.add(c);
        }
        return out;
    }

    /** Before first use, prefer the next character from a custom word's internal pairs. */
    private List<String> customNextChars(String previous) {
        EditorInfo info = getCurrentInputEditorInfo();
        if (info != null && isPasswordInput(info.inputType)) {
            return Collections.emptyList();
        }
        if (customWords.isEmpty() || !engineReady || engine == null
                || previous == null || previous.isEmpty()) {
            return Collections.emptyList();
        }
        LinkedHashSet<String> out = new LinkedHashSet<>();
        for (String word : customWords) {
            if (word == null || word.isEmpty()) continue;
            String pinyin = engine.pinyinForText(word);
            if (pinyin.isEmpty() || !customWordIsUnused(word, pinyin)) continue;
            for (String[] pair : NextCharRanker.transitions("", word)) {
                if (previous.equals(pair[0])) out.add(pair[1]);
            }
        }
        return new ArrayList<>(out);
    }

    /**
     * Build next-character candidates from the dictionary and the user's own
     * previous-character -> next-character history. Only active after a
     * character has actually been composed in this input session.
     */
    private List<Candidate> buildNextCharCandidates() {
        if (!nextPredictionsActive || englishMode) return Collections.emptyList();
        Page page = currentPage();
        if (view != null && view.hasClipboardSuggestion()
                && (page == Page.CN_QWERTY || page == Page.T9
                || page == Page.FOURTEEN || page == Page.WUBI
                || page == Page.CANGJIE || page == Page.STROKE
                || page == Page.EN_QWERTY)) {
            return Collections.emptyList();
        }
        EditorInfo info = getCurrentInputEditorInfo();
        if (info != null && isPasswordInput(info.inputType)) {
            return Collections.emptyList();
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return Collections.emptyList();
        CharSequence selected = ic.getSelectedText(0);
        if (selected != null && selected.length() > 0) return Collections.emptyList();
        String before = committedBefore(8);
        String previous = lastHanCharacter(before);
        if (previous == null) return Collections.emptyList();
        Map<String, Integer> personal = nextCounts.get(previous);
        List<PinyinEngine.NextChar> dictionary = engineReady && engine != null
                ? engine.nextCharsFor(previous, 40)
                : Collections.emptyList();
        List<String> ranked = NextCharRanker.rank(personal, dictionary, 10);
        List<String> customNext = customNextChars(previous);
        if (!customNext.isEmpty()) {
            LinkedHashSet<String> merged = new LinkedHashSet<>(customNext);
            merged.addAll(ranked);
            ranked = new ArrayList<>(merged);
            if (ranked.size() > 10) ranked = new ArrayList<>(ranked.subList(0, 10));
        }
        if (ranked.isEmpty()) return Collections.emptyList();
        List<Candidate> out = new ArrayList<>(ranked.size());
        for (String text : ranked) {
            out.add(new Candidate(text, 0));
        }
        return out;
    }

    private void applyNextCharCandidate(Candidate candidate) {
        if (candidate == null || candidate.text == null || candidate.text.isEmpty()) return;
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        String before = committedBefore(8);
        commitDirect(candidate.text);
        learnNextChars(before, candidate.text);
        nextCharCandidates = Collections.emptyList();
        updateCandidatesUi();
    }

    private static boolean isHanCodePoint(int cp) {
        return Character.UnicodeScript.of(cp) == Character.UnicodeScript.HAN;
    }

    private static String lastHanCharacter(String text) {
        if (text == null || text.isEmpty()) return null;
        int cp = text.codePointBefore(text.length());
        if (!isHanCodePoint(cp)) return null;
        return new String(Character.toChars(cp));
    }

    /**
     * Learn adjacent Chinese character pairs from text the user just
     * committed. Punctuation/Latin breaks the chain.
     */
    private void learnNextChars(String before, String committed) {
        if (committed == null || committed.isEmpty()) return;
        EditorInfo info = getCurrentInputEditorInfo();
        if (info != null && isPasswordInput(info.inputType)) return;
        if (containsHan(committed)) nextPredictionsActive = true;
        for (String[] pair : NextCharRanker.transitions(before, committed)) {
            recordNextChar(pair[0], pair[1]);
        }
    }

    private boolean isEnglishWord(String word) {
        return englishReady && englishEngine != null && englishEngine.containsWord(word);
    }

    /** The ASCII word immediately before the cursor being typed in English mode. */
    private String currentEnglishWord() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return "";
        CharSequence before = ic.getTextBeforeCursor(32, 0);
        if (before == null || before.length() == 0) return "";
        int end = before.length();
        int start = end;
        while (start > 0) {
            char c = before.charAt(start - 1);
            if (!((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z'))) break;
            start--;
        }
        if (start == end) return "";
        return before.subSequence(start, end).toString();
    }

    private static String adaptEnglishCase(String typed, String suggestion) {
        if (typed.length() > 1 && typed.equals(typed.toUpperCase(Locale.ROOT))) {
            return suggestion.toUpperCase(Locale.ROOT);
        }
        boolean restLower = true;
        for (int i = 1; i < typed.length(); i++) {
            char c = typed.charAt(i);
            if (Character.isUpperCase(c)) {
                restLower = false;
                break;
            }
        }
        if (Character.isUpperCase(typed.charAt(0)) && restLower && !suggestion.isEmpty()) {
            return Character.toUpperCase(suggestion.charAt(0)) + suggestion.substring(1);
        }
        return suggestion;
    }

    private void resetCompositionState() {
        composition = "";
        pinyinCaret = 0;
        currentCandidates = Collections.emptyList();
        nextCharCandidates = Collections.emptyList();
        nextPredictionsActive = false;
        englishSuggestionWord = "";
        hostComposingActive = false;
        handCandidates.clear();
        handStatus = null;
        pendingHandGray = null;
        pendingHandW = 0;
        pendingHandH = 0;
        pendingHandPoints = null;
        pendingHandCounts = null;
        handRequestSeq++;
    }

    private void resetShift() {
        shift.reset();
    }

    private boolean isNumericType(int type) {
        int cls = type & InputType.TYPE_MASK_CLASS;
        return cls == InputType.TYPE_CLASS_NUMBER
                || cls == InputType.TYPE_CLASS_PHONE
                || cls == InputType.TYPE_CLASS_DATETIME;
    }

    private String computeEnterLabel() {
        EditorInfo ei = getCurrentInputEditorInfo();
        if (ei == null) return "⏎";
        int action = ei.imeOptions & EditorInfo.IME_MASK_ACTION;
        boolean multiline = (ei.inputType & InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0;
        if (action == EditorInfo.IME_ACTION_NONE || action == EditorInfo.IME_ACTION_UNSPECIFIED) {
            return multiline ? "换行" : "⏎";
        }
        switch (action) {
            case EditorInfo.IME_ACTION_GO:
                return "前往";
            case EditorInfo.IME_ACTION_SEARCH:
                return "搜索";
            case EditorInfo.IME_ACTION_SEND:
                return "发送";
            case EditorInfo.IME_ACTION_NEXT:
                return "下一项";
            case EditorInfo.IME_ACTION_DONE:
                return "回车";
            case EditorInfo.IME_ACTION_PREVIOUS:
                return "上一项";
            default:
                return "⏎";
        }
    }

    // ------------------------------------------------------------------
    // input connection helpers
    // ------------------------------------------------------------------

    /**
     * Remember that the user manually started a 《…》 pair. The closing mark
     * may be supplied by smart pairing or skipped over; learning completes
     * once a matching 》 is before the caret again.
     */
    private void noteManualTitleInput(CharSequence text) {
        if (text == null || text.length() == 0) return;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '《' || c == '》') {
                manualTitleLearningPending = true;
                manualTitleLearningAt = SystemClock.uptimeMillis();
                return;
            }
        }
    }

    private void tryLearnPendingManualTitle(InputConnection ic, boolean allowAfterCursor) {
        if (!manualTitleLearningPending || ic == null) return;
        if (SystemClock.uptimeMillis() - manualTitleLearningAt > 120000L) {
            manualTitleLearningPending = false;
            return;
        }
        CharSequence before = ic.getTextBeforeCursor(200, 0);
        if (before == null) return;
        String text = before.toString();
        int open = text.lastIndexOf('《');
        if (open < 0) return;
        int close = text.indexOf('》', open + 1);
        if (close < 0) {
            if (!allowAfterCursor) return;
            CharSequence after = ic.getTextAfterCursor(1, 0);
            if (after == null || after.length() == 0 || after.charAt(0) != '》') return;
            String title = text.substring(open + 1);
            if (title.indexOf('《') >= 0) return;
            Prefs.addCustomTitle(this, title);
            manualTitleLearningPending = false;
            return;
        }
        String title = text.substring(open + 1, close);
        if (title.indexOf('《') >= 0) return;
        Prefs.addCustomTitle(this, title);
        manualTitleLearningPending = false;
    }

    /** Learn every complete 《…》 pair in text inserted by paste/clipboard. */
    private void learnManualTitlesIn(CharSequence text) {
        if (text == null || text.length() == 0) return;
        String s = text.toString();
        int from = 0;
        while (from < s.length()) {
            int open = s.indexOf('《', from);
            if (open < 0) break;
            int close = s.indexOf('》', open + 1);
            if (close < 0) break;
            Prefs.addCustomTitle(this, s.substring(open + 1, close));
            from = close + 1;
        }
    }

    private boolean commitDirect(CharSequence text) {
        if (text == null || text.length() == 0) return false;
        clearUndoHistory();
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return false;
        ic.commitText(text, 1);
        return true;
    }

    private void showCompositionOnHost() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (composition.isEmpty()) {
            if (hostComposingActive) {
                debug("host setComposingText(empty)");
                ic.setComposingText("", 1);
                hostComposingActive = false;
                hostCompositionCaret = 0;
                lastHostCompositionUpdate = SystemClock.uptimeMillis();
            }
        } else {
            debug("host setComposingText(" + composition + ")");
            ic.setComposingText(composition, 1);
            hostComposingActive = true;
            hostCompositionCaret = composition.length();
            lastHostCompositionUpdate = SystemClock.uptimeMillis();
            syncHostComposingCaret();
        }
    }

    /** Keep the host cursor inside the composing pinyin so it can be moved and edited. */
    private void syncHostComposingCaret() {
        if (composition.isEmpty() || !hostComposingActive) return;
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        lastHostCompositionUpdate = SystemClock.uptimeMillis();
        int targetCaret = Math.max(0, Math.min(composition.length(), pinyinCaret));
        try {
            ExtractedText extracted = ic.getExtractedText(new ExtractedTextRequest(), 0);
            if (extracted != null && extracted.text != null) {
                int selection = extracted.selectionEnd;
                if (selection < 0) selection = extracted.selectionStart;
                String text = extracted.text.toString();
                int compositionStart = -1;
                int from = 0;
                while (true) {
                    int index = text.indexOf(composition, from);
                    if (index < 0) break;
                    if (selection >= index && selection <= index + composition.length()) {
                        compositionStart = index;
                        break;
                    }
                    from = index + 1;
                }
                if (compositionStart >= 0) {
                    int start = extracted.startOffset + compositionStart;
                    if (ic.setSelection(start + targetCaret, start + targetCaret)) {
                        hostCompositionCaret = targetCaret;
                        return;
                    }
                }
            }
        } catch (RuntimeException ignored) {
        }
        // Some hosts do not expose ExtractedText. Move from the last known
        // composing caret, never from the end, or repeated slides would jump
        // past the beginning of the composition.
        int delta = targetCaret - hostCompositionCaret;
        int key = delta < 0 ? KeyEvent.KEYCODE_DPAD_LEFT : KeyEvent.KEYCODE_DPAD_RIGHT;
        for (int i = 0; i < Math.abs(delta); i++) {
            sendArrow(ic, key);
        }
        hostCompositionCaret = targetCaret;
    }

    private void updateHostAndCandidates() {
        showCompositionOnHost();
        updateCandidatesUi();
    }

    /** Insert at the freely movable Pinyin/T9 caret. */
    private void insertAtPinyinCaret(char c) {
        clearUndoHistory();
        cancelManualBuild();
        if (pinyinCaret < 0 || pinyinCaret > composition.length()) {
            pinyinCaret = composition.length();
        }
        composition = composition.substring(0, pinyinCaret) + c
                + composition.substring(pinyinCaret);
        pinyinCaret++;
    }

    private void syncPinyinCaretUi() {
        if (view == null) return;
        Page page = currentPage();
        if ((page == Page.CN_QWERTY || page == Page.T9
                || page == Page.FOURTEEN || page == Page.WUBI
                || page == Page.CANGJIE || page == Page.STROKE
                || page == Page.MORSE)
                && !composition.isEmpty()) {
            view.setCompositionCaret(pinyinCaret);
        } else {
            view.setCompositionCaret(-1);
        }
    }

    /**
     * Finish the current pinyin/T9 buffer before leaving the Chinese keyboard.
     * If the first candidate covers the whole buffer use it; otherwise commit
     * the literal letters/digits so nothing is silently lost.
     */
    private void finalizeCompositionForModeSwitch() {
        cancelManualBuild();
        if (composition.isEmpty()) return;
        InputConnection ic = getCurrentInputConnection();
        String text;
        Page page = currentPage();
        boolean discardMorse = false;
        if (page == Page.MORSE) {
            if (!currentCandidates.isEmpty()
                    && currentCandidates.get(0).consume >= composition.length()) {
                text = currentCandidates.get(0).text;
            } else {
                // Raw dots/dashes are not text; do not let them leak into the
                // host when the user leaves the Morse page without choosing.
                text = "";
                discardMorse = true;
            }
        } else if ((page == Page.CN_QWERTY || page == Page.T9
                || page == Page.FOURTEEN || page == Page.WUBI
                || page == Page.CANGJIE || page == Page.STROKE)
                && !currentCandidates.isEmpty()
                && currentCandidates.get(0).consume >= composition.length()) {
            text = currentCandidates.get(0).text;
        } else {
            text = composition;
        }
        String before = committedBefore(8);
        if (ic != null) {
            if (discardMorse) {
                ic.setComposingText("", 1);
            } else {
                ic.commitText(text, 1);
                learnNextChars(before, text);
            }
        }
        debug("finalize composition=" + composition + " as=" + text);
        composition = "";
        pinyinCaret = 0;
        currentCandidates = Collections.emptyList();
        hostComposingActive = false;
    }

    /**
     * Keep unfinished Latin letters as text instead of accepting the first
     * Chinese candidate. Space adds the usual separator; a language switch
     * only commits the raw letters.
     */
    private void commitRawLatin(boolean addSpace) {
        if (composition.isEmpty()) return;
        String raw = composition;
        cancelManualBuild();
        clearUndoHistory();
        composition = "";
        pinyinCaret = 0;
        currentCandidates = Collections.emptyList();
        hostComposingActive = false;
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) {
            ic.commitText(raw, 1);
        }
        if (addSpace) commitUndoableSpace();
        updateCandidatesUi();
        debug("commit raw latin=" + raw + " space=" + addSpace);
    }

    private void clearLeavingHandwriting() {
        if (currentPage() != Page.HANDWRITING) return;
        handCandidates.clear();
        handStatus = null;
        pendingHandGray = null;
        pendingHandW = 0;
        pendingHandH = 0;
        pendingHandPoints = null;
        pendingHandCounts = null;
        handRequestSeq++;
        if (view != null) view.clearHandwriting();
    }

    private void leaveCurrentPageForSwitch() {
        cancelVoiceInput();
        if (currentPage() == Page.TRANSLATE) {
            translateSeq++;
            translateBusy = false;
        }
        finalizeCompositionForModeSwitch();
        clearLeavingHandwriting();
        resetShift();
    }

    private void performEnterAction() {
        InputConnection ic = getCurrentInputConnection();
        EditorInfo ei = getCurrentInputEditorInfo();
        boolean multiline = ei != null
                && (ei.inputType & InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0;
        int action = ei == null ? EditorInfo.IME_ACTION_NONE
                : (ei.imeOptions & EditorInfo.IME_MASK_ACTION);
        boolean hasAction = action != EditorInfo.IME_ACTION_NONE
                && action != EditorInfo.IME_ACTION_UNSPECIFIED;
        // Many single-line fields request IME_ACTION_DONE. That key used to be
        // labelled "完成" and often did nothing in this IME. Treat it as a
        // normal Return key and insert a newline instead.
        if (((!hasAction && multiline) || action == EditorInfo.IME_ACTION_DONE)
                && ic != null) {
            ic.commitText("\n", 1);
        } else {
            sendDefaultEditorAction(true);
        }
    }

    private void deleteHostCharacter() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        CharSequence selected = ic.getSelectedText(0);
        if (selected != null && selected.length() > 0) {
            recordDeletedText(selected);
            // Some hosts implement deleteSurroundingText() as "delete around
            // the selection, excluding the selected range". Replacing the
            // selection with empty text is the reliable way to make Backspace
            // remove a full selection (including select-all).
            try {
                boolean committed = ic.commitText("", 1);
                if (committed) return;
            } catch (RuntimeException ignored) {
            }
            ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL));
            ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL));
            return;
        }
        int units = 1;
        CharSequence before = ic.getTextBeforeCursor(16, 0);
        if (before != null && before.length() > 0) {
            BreakIterator it = BreakIterator.getCharacterInstance();
            it.setText(before.toString());
            int end = before.length();
            int prev = it.preceding(end);
            if (prev != BreakIterator.DONE) units = end - prev;
        }
        if (before != null && before.length() >= units) {
            recordDeletedText(before.subSequence(before.length() - units, before.length()));
        }
        ic.deleteSurroundingText(units, 0);
    }

    /** Matching closing bracket/quote for a smart-pair opening character. */
    private static char closingFor(char c) {
        switch (c) {
            case '(':
                return ')';
            case '（':
                return '）';
            case '[':
                return ']';
            case '【':
                return '】';
            case '{':
                return '}';
            case '《':
                return '》';
            case '〈':
                return '〉';
            case '「':
                return '」';
            case '『':
                return '』';
            case '“':
                return '”';
            case '‘':
                return '’';
            case '"':
                return '"';
            default:
                return 0;
        }
    }

    private static boolean isClosing(char c) {
        return c == ')' || c == '）' || c == ']' || c == '】' || c == '}'
                || c == '》' || c == '〉' || c == '」' || c == '』'
                || c == '”' || c == '’' || c == '"';
    }

    /**
     * True when the text after the caret contains a matching closing bracket
     * or quote before any other matching opener. The closer may be separated
     * from the caret by ordinary text; in that case only the opener is
     * inserted and the existing closer is reused instead of auto-inserting a
     * second closer.
     */
    private boolean shouldReuseExistingCloser(InputConnection ic, char open, char close) {
        if (ic == null || close == open) return false;
        CharSequence after = ic.getTextAfterCursor(200000, 0);
        if (after == null) return false;
        for (int i = 0; i < after.length(); i++) {
            char ch = after.charAt(i);
            if (ch == close) return true;
            if (ch == open) return false;
        }
        return false;
    }

    private void sendArrow(InputConnection ic, int keyCode) {
        ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, keyCode));
        ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, keyCode));
    }

    /**
     * Bracket smart rules:
     * - typing ( [ { 【 《 「 “ etc. inserts the matching closer and puts the
     *   cursor between the pair;
     * - typing a closing character when the next character is the same closes
     *   over it instead of inserting a duplicate;
     * - no pairing is attempted while replacing a selection.
     */
    private void insertSmart(String text) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        clearUndoHistory();
        if (text != null && text.length() == 1) {
            char c = text.charAt(0);
            CharSequence selection = ic.getSelectedText(0);
            boolean hasSelection = selection != null && selection.length() > 0;
            if (!hasSelection) {
                if (isClosing(c)) {
                    CharSequence after = ic.getTextAfterCursor(1, 0);
                    if (after != null && after.length() == 1 && after.charAt(0) == c) {
                        sendArrow(ic, KeyEvent.KEYCODE_DPAD_RIGHT);
                        return;
                    }
                }
                char close = closingFor(c);
                if (close != 0) {
                    if (shouldReuseExistingCloser(ic, c, close)) {
                        // A closer exists ahead with no other opener in
                        // between; insert only the opener and reuse it.
                        ic.commitText(text, 1);
                        return;
                    }
                    ic.commitText(new String(new char[]{c, close}), 1);
                    sendArrow(ic, KeyEvent.KEYCODE_DPAD_LEFT);
                    return;
                }
            }
        }
        ic.commitText(text, 1);
    }

    private boolean deleteEmptyPair() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return false;
        CharSequence selection = ic.getSelectedText(0);
        if (selection != null && selection.length() > 0) return false;
        CharSequence before = ic.getTextBeforeCursor(1, 0);
        CharSequence after = ic.getTextAfterCursor(1, 0);
        if (before != null && after != null && before.length() == 1 && after.length() == 1) {
            char open = before.charAt(0);
            char close = after.charAt(0);
            if (closingFor(open) == close) {
                recordDeletedText(new String(new char[]{open, close}));
                ic.deleteSurroundingText(1, 1);
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------
    // key callbacks
    // ------------------------------------------------------------------

    @Override
    public void onLetter(char c) {
        dismissClipboardSuggestion();
        clearVoicePeriodPending();
        if (view == null) return;
        Page page = currentPage();
        debug("onLetter " + c + " page=" + page + " composition=" + composition
                + " shift=" + shift.get() + " english=" + englishMode);
        if (page == Page.EN_QWERTY) {
            int before = shift.get();
            boolean upper = shift.consumeForLetter();
            commitDirect(String.valueOf(upper ? Character.toUpperCase(c) : c));
            if (before == ShiftStateMachine.ONCE) {
                refreshAll();
            } else {
                updateCandidatesUi();
            }
            return;
        }
        if (page == Page.CN_QWERTY || page == Page.FOURTEEN
                || page == Page.WUBI || page == Page.CANGJIE) {
            insertAtPinyinCaret(page == Page.CANGJIE
                    ? Character.toLowerCase(c) : c);
            updateHostAndCandidates();
        } else if (page == Page.MORSE) {
            if (c == '.' || c == '-') {
                insertAtPinyinCaret(c);
                updateHostAndCandidates();
            }
        }
    }

    @Override
    public void onT9Digit(int digit) {
        dismissClipboardSuggestion();
        clearVoicePeriodPending();
        Page page = currentPage();
        if (page != Page.T9 && page != Page.STROKE) return;
        debug("onT9Digit " + digit + " composition=" + composition);
        if (page == Page.STROKE) {
            char stroke = StrokeEngine.strokeForDigit(digit);
            if (stroke == 0) return;
            insertAtPinyinCaret(stroke);
        } else {
            insertAtPinyinCaret((char) ('0' + digit));
        }
        updateHostAndCandidates();
    }

    @Override
    public void onShift() {
        Page page = currentPage();
        debug("onShift page=" + page + " english=" + englishMode + " shift=" + shift.get());
        if (page != Page.CN_QWERTY && page != Page.EN_QWERTY
                && page != Page.FOURTEEN && page != Page.WUBI
                && page != Page.CANGJIE) return;
        if (!englishMode) {
            if (LatinFallback.keepOnEnglishSwitch(false, page, composition)) {
                commitRawLatin(false);
            }
            finalizeCompositionForModeSwitch();
            clearLeavingHandwriting();
            englishMode = true;
            shift.reset();
            shift.tap();
        } else {
            shift.tap();
        }
        refreshAll();
    }

    @Override
    public void onBackspace() {
        dismissClipboardSuggestion();
        clearVoicePeriodPending();
        debug("onBackspace page=" + currentPage() + " composition=" + composition
                + " shift=" + shift.get());
        if (!composition.isEmpty() && (currentPage() == Page.CN_QWERTY
                || currentPage() == Page.T9 || currentPage() == Page.FOURTEEN
                || currentPage() == Page.WUBI
                || currentPage() == Page.CANGJIE
                || currentPage() == Page.STROKE
                || currentPage() == Page.MORSE)) {
            clearUndoHistory();
            cancelManualBuild();
            if (pinyinCaret < 0 || pinyinCaret > composition.length()) {
                pinyinCaret = composition.length();
            }
            if (pinyinCaret > 0) {
                composition = composition.substring(0, pinyinCaret - 1)
                        + composition.substring(pinyinCaret);
                pinyinCaret--;
            }
            updateHostAndCandidates();
            return;
        }
        if (deleteEmptyPair()) {
            if (currentPage() == Page.EN_QWERTY
                    || currentPage() == Page.CN_QWERTY
                    || currentPage() == Page.T9
                    || currentPage() == Page.FOURTEEN
                    || currentPage() == Page.WUBI
                    || currentPage() == Page.CANGJIE
                    || currentPage() == Page.STROKE
                    || currentPage() == Page.MORSE
                    || currentPage() == Page.HANDWRITING) {
                updateCandidatesUi();
            }
            return;
        }
        deleteHostCharacter();
        if (currentPage() == Page.EN_QWERTY
                || currentPage() == Page.CN_QWERTY
                || currentPage() == Page.T9
                || currentPage() == Page.FOURTEEN
                || currentPage() == Page.WUBI
                || currentPage() == Page.CANGJIE
                || currentPage() == Page.STROKE
                || currentPage() == Page.MORSE
                || currentPage() == Page.HANDWRITING) {
            updateCandidatesUi();
        }
    }

    @Override
    public void onUndo() {
        dismissClipboardSuggestion();
        clearVoicePeriodPending();
        if (undoStack.isEmpty()) {
            Toast.makeText(this, "没有可撤回的内容", Toast.LENGTH_SHORT).show();
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (!composition.isEmpty() || hostComposingActive) {
            finalizeCompositionForModeSwitch();
        }
        UndoAction action = undoStack.remove(undoStack.size() - 1);
        if (action.insertion) {
            ic.deleteSurroundingText(action.text.length(), 0);
        } else {
            ic.commitText(action.text.toString(), 1);
        }
        updateCandidatesUi();
    }

    private void recordDeletedText(CharSequence text) {
        if (text == null || text.length() == 0) return;
        UndoAction top = undoStack.isEmpty() ? null : undoStack.get(undoStack.size() - 1);
        if (top != null && !top.insertion) {
            top.text.insert(0, text);
            if (top.text.length() > 200000) top.text.setLength(200000);
        } else {
            UndoAction action = new UndoAction(false);
            action.text.append(text);
            undoStack.add(action);
            trimUndoStack();
        }
    }

    private void commitUndoableSpace() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        ic.commitText(" ", 1);
        UndoAction action = new UndoAction(true);
        action.text.append(' ');
        undoStack.add(action);
        trimUndoStack();
    }

    /** One paste is one undo unit, however many characters it inserted. */
    private void recordInsertedText(CharSequence text) {
        if (text == null || text.length() == 0) return;
        UndoAction action = new UndoAction(true);
        action.text.append(text);
        undoStack.add(action);
        trimUndoStack();
    }

    private void trimUndoStack() {
        while (undoStack.size() > MAX_UNDO_ACTIONS) {
            undoStack.remove(0);
        }
    }

    private void clearUndoHistory() {
        undoStack.clear();
    }

    @Override
    public void onDeleteAllBeforeCursor() {
        if (!Prefs.isDeleteSwipeUpEnabled(this)) return;
        dismissClipboardSuggestion();
        clearVoicePeriodPending();
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        boolean deleteAll = Prefs.isDeleteSwipeUpAllEnabled(this);
        // Drop our own composing text first so candidates/state cannot come
        // back after the host deletes the prefix.
        if (!composition.isEmpty() || hostComposingActive) {
            cancelManualBuild();
            composition = "";
            pinyinCaret = 0;
            currentCandidates = Collections.emptyList();
            if (hostComposingActive) {
                ic.setComposingText("", 1);
                hostComposingActive = false;
            }
            lastHostCompositionUpdate = SystemClock.uptimeMillis();
        }
        // Delete the text before the caret in safe chunks so very long fields
        // do not have to copy the whole document in one call.
        int rounds = 0;
        StringBuilder removed = new StringBuilder();
        while (rounds++ < 250) {
            CharSequence before = ic.getTextBeforeCursor(8192, 0);
            if (before == null) {
                if (rounds == 1) ic.deleteSurroundingText(100000, 0);
                break;
            }
            int len = before.length();
            if (len <= 0) break;
            // Never cut a surrogate pair at a chunk boundary.
            if (len > 1 && Character.isHighSurrogate(before.charAt(len - 1))) len--;
            if (len <= 0) break;
            removed.insert(0, before.subSequence(len == before.length() ? 0 : before.length() - len,
                    before.length()));
            ic.deleteSurroundingText(len, 0);
        }
        if (deleteAll) {
            // The alternate scope removes everything in the field, including
            // text after the caret, so the whole input box is cleared.
            int afterRounds = 0;
            while (afterRounds++ < 250) {
                CharSequence after = ic.getTextAfterCursor(8192, 0);
                if (after == null) {
                    if (afterRounds == 1) ic.deleteSurroundingText(0, 100000);
                    break;
                }
                int len = after.length();
                if (len <= 0) break;
                // Never cut a surrogate pair at a chunk boundary.
                if (len > 1 && Character.isHighSurrogate(after.charAt(len - 1))) len--;
                if (len <= 0) break;
                removed.append(after.subSequence(0, len));
                ic.deleteSurroundingText(0, len);
            }
        }
        recordDeletedText(removed);
        currentCandidates = Collections.emptyList();
        updateCandidatesUi();
        Toast.makeText(this, deleteAll ? "已删除输入框全部内容" : "已删除光标前的文字",
                Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onSpace() {
        dismissClipboardSuggestion();
        clearVoicePeriodPending();
        Page page = currentPage();
        debug("onSpace page=" + page + " composition=" + composition
                + " candidates=" + currentCandidates.size());
        if (page == Page.HANDWRITING) {
            onHandwritingSpace();
            return;
        }
        if (page == Page.EN_QWERTY) {
            commitUndoableSpace();
            updateCandidatesUi();
            return;
        }
        if (page == Page.MORSE && !composition.isEmpty()) {
            if (!currentCandidates.isEmpty()) {
                applyCandidate(currentCandidates.get(0));
            } else {
                cancelManualBuild();
                composition = "";
                pinyinCaret = 0;
                currentCandidates = Collections.emptyList();
                InputConnection ic = getCurrentInputConnection();
                if (hostComposingActive && ic != null) {
                    ic.setComposingText("", 1);
                }
                hostComposingActive = false;
                commitUndoableSpace();
                updateCandidatesUi();
            }
            return;
        }
        if ((page == Page.CN_QWERTY || page == Page.T9
                || page == Page.FOURTEEN || page == Page.WUBI
                || page == Page.CANGJIE || page == Page.STROKE)
                && !composition.isEmpty()) {
            if (LatinFallback.keepOnSpace(page, composition)) {
                commitRawLatin(true);
                return;
            }
            if (!currentCandidates.isEmpty()) {
                applyCandidate(currentCandidates.get(0));
            } else {
                String raw = composition;
                clearUndoHistory();
                cancelManualBuild();
                composition = "";
                pinyinCaret = 0;
                currentCandidates = Collections.emptyList();
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) ic.commitText(raw, 1);
                hostComposingActive = false;
                updateCandidatesUi();
            }
            return;
        }
        commitUndoableSpace();
        updateCandidatesUi();
    }

    @Override
    public void onEnter() {
        dismissClipboardSuggestion();
        clearVoicePeriodPending();
        clearUndoHistory();
        Page page = currentPage();
        if (page == Page.HANDWRITING) {
            onHandwritingEnter();
            return;
        }
        finalizeCompositionForModeSwitch();
        updateCandidatesUi();
        performEnterAction();
        updateCandidatesUi();
    }

    @Override
    public void onPunctuation(String text) {
        dismissClipboardSuggestion();
        if (text == null || text.isEmpty()) return;
        finalizeCompositionForModeSwitch();
        String out = text;
        if (!englishMode) {
            if (".".equals(text)) out = "。";
            else if (",".equals(text)) out = "，";
        }
        noteManualTitleInput(out);
        replaceVoicePeriodWithPunctuation(out);
        commitDirect(out);
        if (manualTitleLearningPending) {
            tryLearnPendingManualTitle(getCurrentInputConnection(), false);
        }
        updateCandidatesUi();
    }

    @Override
    public void onInsertText(String text) {
        dismissClipboardSuggestion();
        if (text == null || text.isEmpty()) return;
        // Long-press hints and symbol-page keys: finish any pending pinyin first.
        finalizeCompositionForModeSwitch();
        if (isPunctuationInput(text)) {
            replaceVoicePeriodWithPunctuation(text);
        } else {
            clearVoicePeriodPending();
        }
        noteManualTitleInput(text);
        insertSmart(text);
        if (manualTitleLearningPending) {
            tryLearnPendingManualTitle(getCurrentInputConnection(), false);
        }
        updateCandidatesUi();
    }

    @Override
    public void onEquals() {
        dismissClipboardSuggestion();
        clearVoicePeriodPending();
        clearUndoHistory();
        finalizeCompositionForModeSwitch();
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        CharSequence selected = ic.getSelectedText(0);
        if (selected != null && selected.length() > 0) {
            ic.commitText("=", 1);
            updateCandidatesUi();
            return;
        }
        CharSequence before = ic.getTextBeforeCursor(512, 0);
        String text = before == null ? "" : before.toString();
        if (text.endsWith("=")) {
            String expression = ArithmeticEvaluator.expressionBeforeEquals(text);
            String result = ArithmeticEvaluator.evaluate(expression);
            if (result != null) {
                // Keep the displayed formula and fill the result right after "=".
                ic.commitText(result, 1);
                updateCandidatesUi();
                return;
            }
        }
        ic.commitText("=", 1);
        updateCandidatesUi();
    }

    @Override
    public void onPinyinTap(int index) {
        clearVoicePeriodPending();
        Page page = currentPage();
        if (page != Page.CN_QWERTY && page != Page.T9
                && page != Page.FOURTEEN && page != Page.WUBI
                && page != Page.CANGJIE && page != Page.STROKE
                && page != Page.MORSE) return;
        cancelManualBuild();
        if (index < 0) index = 0;
        if (index > composition.length()) index = composition.length();
        pinyinCaret = index;
        syncPinyinCaretUi();
        syncHostComposingCaret();
    }

    @Override
    public void onCursorSlide(int direction) {
        clearVoicePeriodPending();
        if (direction == 0) return;
        Page page = currentPage();
        if (!composition.isEmpty() && (page == Page.CN_QWERTY || page == Page.T9
                || page == Page.FOURTEEN || page == Page.WUBI
                || page == Page.CANGJIE || page == Page.STROKE
                || page == Page.MORSE)) {
            int next = pinyinCaret + (direction < 0 ? -1 : 1);
            if (next < 0) next = 0;
            if (next > composition.length()) next = composition.length();
            if (next != pinyinCaret) {
                pinyinCaret = next;
                syncPinyinCaretUi();
                syncHostComposingCaret();
            }
            return;
        }
        if (page != Page.EN_QWERTY && page != Page.CN_QWERTY
                && page != Page.T9 && page != Page.FOURTEEN
                && page != Page.WUBI && page != Page.CANGJIE
                && page != Page.STROKE && page != Page.MORSE
                && page != Page.HANDWRITING) return;
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        sendArrow(ic, direction < 0 ? KeyEvent.KEYCODE_DPAD_LEFT : KeyEvent.KEYCODE_DPAD_RIGHT);
        if (page == Page.EN_QWERTY) {
            updateCandidatesUi();
        } else {
            // Selection callbacks usually arrive asynchronously; refresh after
            // the host has moved the caret so next-char suggestions follow it.
            mainHandler.post(this::updateCandidatesUi);
        }
    }

    @Override
    public void onOpenSymbols() {
        if (currentPage() == Page.SYMBOL) return;
        if (currentPage() == Page.NUMBER) {
            panelPage = Page.SYMBOL;
            symbolPageIndex = 0;
            refreshAll();
            return;
        }
        leaveCurrentPageForSwitch();
        panelPage = Page.SYMBOL;
        symbolPageIndex = 0;
        refreshAll();
    }

    @Override
    public void onOpenNumbers() {
        if (currentPage() == Page.NUMBER) return;
        if (currentPage() == Page.SYMBOL) {
            panelPage = Page.NUMBER;
            refreshAll();
            return;
        }
        leaveCurrentPageForSwitch();
        panelPage = Page.NUMBER;
        refreshAll();
    }

    @Override
    public void onToggleLanguage() {
        if (panelPage == null && cnLayout == ChineseLayout.MORSE && !englishMode) {
            // Morse has its own output language and keeps the dot/dash input
            // stream, so the language key switches English/Chinese predictions
            // instead of changing the keyboard layout.
            morseChinese = !morseChinese;
            if (view != null) view.setMorseChinese(morseChinese);
            refreshAll();
            return;
        }
        if (panelPage == null && LatinFallback.keepOnEnglishSwitch(
                englishMode, currentPage(), composition)) {
            commitRawLatin(false);
        }
        if (panelPage != null) {
            leaveCurrentPageForSwitch();
            panelPage = null;
        } else {
            leaveCurrentPageForSwitch();
        }
        englishMode = !englishMode;
        shift.reset();
        preloadOfflineSpeech();
        refreshAll();
    }

    @Override
    public void onOpenHandwriting() {
        if (englishMode && panelPage == null) {
            leaveCurrentPageForSwitch();
            englishMode = false;
        } else if (panelPage != null) {
            leaveCurrentPageForSwitch();
            panelPage = null;
        } else if (currentPage() != Page.HANDWRITING) {
            leaveCurrentPageForSwitch();
        }
        if (!englishMode && cnLayout == ChineseLayout.HANDWRITING && panelPage == null) {
            refreshAll();
            return;
        }
        finalizeCompositionForModeSwitch();
        clearLeavingHandwriting();
        englishMode = false;
        panelPage = null;
        cnLayout = ChineseLayout.HANDWRITING;
        resetShift();
        handCandidates.clear();
        handStatus = null;
        pendingHandGray = null;
        pendingHandW = 0;
        pendingHandH = 0;
        pendingHandPoints = null;
        pendingHandCounts = null;
        handRequestSeq++;
        if (view != null) view.clearHandwriting();
        refreshAll();
    }

    @Override
    public void onOpenCnQwerty() {
        if (!englishMode && panelPage == null && cnLayout == ChineseLayout.QWERTY) return;
        leaveCurrentPageForSwitch();
        englishMode = false;
        panelPage = null;
        cnLayout = ChineseLayout.QWERTY;
        resetShift();
        if (view != null) view.clearHandwriting();
        refreshAll();
    }

    @Override
    public void onOpenCnT9() {
        if (!englishMode && panelPage == null && cnLayout == ChineseLayout.T9) return;
        leaveCurrentPageForSwitch();
        englishMode = false;
        panelPage = null;
        cnLayout = ChineseLayout.T9;
        resetShift();
        if (view != null) view.clearHandwriting();
        refreshAll();
    }

    @Override
    public void onOpenCnFourteen() {
        if (!englishMode && panelPage == null && cnLayout == ChineseLayout.FOURTEEN) return;
        leaveCurrentPageForSwitch();
        englishMode = false;
        panelPage = null;
        cnLayout = ChineseLayout.FOURTEEN;
        resetShift();
        if (view != null) view.clearHandwriting();
        refreshAll();
    }

    @Override
    public void onOpenCnWubi() {
        if (!englishMode && panelPage == null && cnLayout == ChineseLayout.WUBI) return;
        leaveCurrentPageForSwitch();
        englishMode = false;
        panelPage = null;
        cnLayout = ChineseLayout.WUBI;
        resetShift();
        if (view != null) view.clearHandwriting();
        refreshAll();
    }

    @Override
    public void onOpenCnCangjie() {
        if (!englishMode && panelPage == null && cnLayout == ChineseLayout.CANGJIE) return;
        leaveCurrentPageForSwitch();
        englishMode = false;
        panelPage = null;
        cnLayout = ChineseLayout.CANGJIE;
        resetShift();
        if (view != null) view.clearHandwriting();
        refreshAll();
    }

    @Override
    public void onOpenCnStroke() {
        if (!englishMode && panelPage == null && cnLayout == ChineseLayout.STROKE) return;
        leaveCurrentPageForSwitch();
        englishMode = false;
        panelPage = null;
        cnLayout = ChineseLayout.STROKE;
        resetShift();
        if (view != null) view.clearHandwriting();
        refreshAll();
    }

    @Override
    public void onOpenCnMorse() {
        if (!englishMode && panelPage == null && cnLayout == ChineseLayout.MORSE) return;
        leaveCurrentPageForSwitch();
        englishMode = false;
        panelPage = null;
        cnLayout = ChineseLayout.MORSE;
        resetShift();
        if (view != null) view.clearHandwriting();
        refreshAll();
    }

    @Override
    public void onBack() {
        if (panelPage == null) return;
        if (panelPage == Page.TRANSLATE) {
            closeTranslatePage();
            return;
        }
        leaveCurrentPageForSwitch();
        panelPage = null;
        refreshAll();
    }

    @Override
    public void onSymbolMore() {
        if (currentPage() != Page.SYMBOL) return;
        symbolPageIndex = 1 - symbolPageIndex;
        refreshAll();
    }

    @Override
    public void onSwitchInputMode() {
        // The bottom action cycles the enabled Chinese modes in the order
        // configured in Settings; English has its own language toggle.
        List<ChineseLayout> order = Prefs.getInputModeOrder(this);
        if (order.isEmpty()) order.add(ChineseLayout.QWERTY);
        if (englishMode || panelPage != null) {
            openChineseMode(order.get(0));
            return;
        }
        int index = order.indexOf(cnLayout);
        ChineseLayout next = index < 0
                ? order.get(0) : order.get((index + 1) % order.size());
        openChineseMode(next);
    }

    private void openChineseMode(ChineseLayout layout) {
        if (layout == ChineseLayout.T9) {
            onOpenCnT9();
        } else if (layout == ChineseLayout.FOURTEEN) {
            onOpenCnFourteen();
        } else if (layout == ChineseLayout.WUBI) {
            onOpenCnWubi();
        } else if (layout == ChineseLayout.CANGJIE) {
            onOpenCnCangjie();
        } else if (layout == ChineseLayout.STROKE) {
            onOpenCnStroke();
        } else if (layout == ChineseLayout.MORSE) {
            onOpenCnMorse();
        } else if (layout == ChineseLayout.HANDWRITING) {
            onOpenHandwriting();
        } else {
            onOpenCnQwerty();
        }
    }

    @Override
    public void onHideKeyboard() {
        finalizeCompositionForModeSwitch();
        requestHideSelf(0);
    }

    @Override
    public void onClearComposition() {
        dismissClipboardSuggestion();
        clearVoicePeriodPending();
        if (composition.isEmpty()) return;
        cancelManualBuild();
        composition = "";
        pinyinCaret = 0;
        currentCandidates = Collections.emptyList();
        if (hostComposingActive) {
            InputConnection ic = getCurrentInputConnection();
            if (ic != null) ic.setComposingText("", 1);
            hostComposingActive = false;
        }
        updateCandidatesUi();
    }

    @Override
    public void onCandidateBack() {
        dismissClipboardSuggestion();
        clearVoicePeriodPending();
        cancelManualBuild();
        nextCharCandidates = Collections.emptyList();
        nextPredictionsActive = false;
        currentCandidates = Collections.emptyList();
        if (!composition.isEmpty() || hostComposingActive) {
            composition = "";
            pinyinCaret = 0;
            if (hostComposingActive) {
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) ic.setComposingText("", 1);
                hostComposingActive = false;
            }
        }
        updateCandidatesUi();
    }

    @Override
    public void onCandidate(Candidate candidate) {
        dismissClipboardSuggestion();
        clearVoicePeriodPending();
        if (candidate == null) return;
        if (!emailCandidates.isEmpty() && emailCandidates.contains(candidate)) {
            applyEmailCandidate(candidate);
            return;
        }
        if (currentPage() == Page.HANDWRITING) {
            if (!handCandidates.isEmpty()) {
                commitHandwritingCandidate(candidate);
            } else if (!nextCharCandidates.isEmpty()) {
                applyNextCharCandidate(candidate);
            }
            return;
        }
        if (currentPage() == Page.EN_QWERTY) {
            applyEnglishCandidate(candidate);
            return;
        }
        if (currentPage() != Page.CN_QWERTY && currentPage() != Page.T9
                && currentPage() != Page.FOURTEEN && currentPage() != Page.WUBI
                && currentPage() != Page.CANGJIE
                && currentPage() != Page.STROKE
                && currentPage() != Page.MORSE) return;
        if (composition.isEmpty()) {
            if (!nextCharCandidates.isEmpty()) applyNextCharCandidate(candidate);
            return;
        }
        applyCandidate(candidate);
    }

    private void applyEmailCandidate(Candidate candidate) {
        if (candidate == null || candidate.text == null || candidate.text.isEmpty()) return;
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        CharSequence before = ic.getTextBeforeCursor(1, 0);
        if (before == null || before.length() != 1 || before.charAt(0) != '@') return;
        ic.commitText(candidate.text, 1);
        recordEmailSuffix(candidate.text);
        emailCandidates = Collections.emptyList();
        updateCandidatesUi();
    }

    private void applyEnglishCandidate(Candidate candidate) {
        if (candidate == null) return;
        String word = currentEnglishWord();
        if (word.isEmpty() || englishSuggestionWord.isEmpty()
                || !word.equals(englishSuggestionWord)) return;
        if (word.equals(candidate.text)) return;
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        recordLearned("en", word.toLowerCase(Locale.ROOT),
                candidate.text.toLowerCase(Locale.ROOT));
        ic.deleteSurroundingText(word.length(), 0);
        ic.commitText(candidate.text, 1);
        englishSuggestionWord = "";
        updateCandidatesUi();
    }

    private void applyCandidate(Candidate candidate) {
        if (composition.isEmpty()) return;
        clearUndoHistory();
        int consume = Math.min(candidate.consume, composition.length());
        if (consume <= 0) return;
        String mode = currentPage() == Page.CN_QWERTY ? "26"
                : currentPage() == Page.T9 ? "9"
                : currentPage() == Page.FOURTEEN ? "14"
                : currentPage() == Page.CANGJIE ? "cangjie"
                : currentPage() == Page.STROKE ? "stroke"
                : currentPage() == Page.MORSE ? "morse" : "wubi";
        if (manualInput == null && consume < composition.length()
                && composition.length() <= MANUAL_MAX) {
            manualInput = composition;
            manualMode = mode;
            manualText.setLength(0);
        }
        if (manualInput != null) {
            if (!mode.equals(manualMode) || !manualInput.endsWith(composition)
                    || manualText.length() + candidate.text.length() > MANUAL_MAX) {
                cancelManualBuild();
            } else {
                manualText.append(candidate.text);
            }
        }
        if (consume >= composition.length() && containsHan(candidate.text)) {
            recordLearned(mode, composition, candidate.text);
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        String before = committedBefore(8);
        String remaining = composition.substring(consume);
        debug("applyCandidate " + candidate + " composition=" + composition
                + " remaining=" + remaining);
        ic.commitText(candidate.text, 1);
        learnNextChars(before, candidate.text);
        hostComposingActive = false;
        composition = remaining;
        pinyinCaret = composition.length();
        if (!composition.isEmpty()) {
            ic.setComposingText(composition, 1);
            hostComposingActive = true;
            lastHostCompositionUpdate = SystemClock.uptimeMillis();
        } else if (manualInput != null) {
            String phrase = manualText.toString();
            if (!phrase.isEmpty() && containsHan(phrase)) {
                recordLearned(manualMode, manualInput, phrase);
            }
            cancelManualBuild();
        }
        updateCandidatesUi();
    }

    private void commitHandwritingCandidate(Candidate candidate) {
        if (candidate == null || currentPage() != Page.HANDWRITING) return;
        String before = committedBefore(8);
        commitDirect(candidate.text);
        learnNextChars(before, candidate.text);
        handCandidates.clear();
        handStatus = null;
        pendingHandGray = null;
        pendingHandW = 0;
        pendingHandH = 0;
        pendingHandPoints = null;
        pendingHandCounts = null;
        handRequestSeq++;
        if (view != null) view.clearHandwriting();
        updateCandidatesUi();
    }

    // ------------------------------------------------------------------
    // clipboard
    // ------------------------------------------------------------------

    private ClipboardManager clipboardManager() {
        return (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
    }

    private void rememberClip(String text) {
        if (text == null || text.isEmpty()) return;
        clipHistory.remove(text);
        clipHistory.add(0, text);
        while (clipHistory.size() > MAX_HISTORY) clipHistory.remove(clipHistory.size() - 1);
    }

    private void dismissClipboardSuggestion() {
        if (view != null) view.setClipboardSuggestion("");
    }

    private String readPrimaryClipboard() {
        return clipboardText(readPrimaryClip());
    }

    private ClipData readPrimaryClip() {
        try {
            ClipboardManager cm = clipboardManager();
            if (cm == null || !cm.hasPrimaryClip()) return null;
            ClipData clip = cm.getPrimaryClip();
            if (clip == null || clip.getItemCount() == 0) return null;
            return clip;
        } catch (Throwable t) {
            Log.w(TAG, "clipboard read failed", t);
            return null;
        }
    }

    private String clipboardText(ClipData clip) {
        if (clip == null || clip.getItemCount() == 0) return null;
        try {
            CharSequence text = clip.getItemAt(0).coerceToText(this);
            return text == null ? null : text.toString();
        } catch (Throwable t) {
            Log.w(TAG, "clipboard read failed", t);
            return null;
        }
    }

    private long clipboardTimestamp(ClipData clip) {
        if (clip == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return 0L;
        try {
            return clip.getDescription().getTimestamp();
        } catch (Throwable t) {
            return 0L;
        }
    }

    private void rememberClipboardSeen(String text, long timestamp) {
        clipboardLastSeenText = text;
        clipboardLastSeenTimestamp = timestamp;
    }

    private boolean clipboardPasteHintEnabled() {
        return Prefs.isClipboardPasteHintEnabled(this);
    }

    private void markCurrentClipboardSeen() {
        ClipData clip = readPrimaryClip();
        rememberClipboardSeen(clipboardText(clip), clipboardTimestamp(clip));
    }

    /**
     * Clipboard suggestion is a one-shot offer: after a copy it is shown once
     * (immediately if the keyboard is up, otherwise the first time the keyboard
     * opens), then it stays out of the way until another copy happens.
     */
    private void onClipboardChanged() {
        if (SystemClock.elapsedRealtime() - clipboardOwnWriteAt < 1500L) return;
        if (!clipboardPasteHintEnabled()) {
            clipboardSuggestionPending = false;
            markCurrentClipboardSeen();
            if (view != null) view.setClipboardSuggestion("");
            return;
        }
        clipboardSuggestionPending = true;
        if (inputViewVisible) {
            clipboardSuggestionPending = false;
            showClipboardSuggestionNow();
        }
    }

    private void offerClipboardSuggestionFromIme() {
        if (!clipboardPasteHintEnabled()) {
            clipboardSuggestionPending = false;
            markCurrentClipboardSeen();
            if (view != null) view.setClipboardSuggestion("");
            return;
        }
        clipboardSuggestionPending = true;
        if (inputViewVisible) {
            clipboardSuggestionPending = false;
            showClipboardSuggestionNow();
        }
    }

    private void refreshClipboardSuggestionOnOpen() {
        if (view == null) return;
        if (!clipboardPasteHintEnabled()) {
            clipboardSuggestionPending = false;
            markCurrentClipboardSeen();
            view.setClipboardSuggestion("");
            return;
        }
        ClipData clip = readPrimaryClip();
        String text = clipboardText(clip);
        long timestamp = clipboardTimestamp(clip);
        boolean hasText = text != null && !text.trim().isEmpty();
        boolean fresh = false;
        if (hasText) {
            if (clipboardSuggestionPending) {
                fresh = true;
            } else if (!text.equals(clipboardLastSeenText)) {
                fresh = true;
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    && timestamp > 0 && timestamp != clipboardLastSeenTimestamp) {
                fresh = true;
            }
        }
        clipboardSuggestionPending = false;
        rememberClipboardSeen(hasText ? text : null, hasText ? timestamp : 0L);
        if (!fresh) {
            view.setClipboardSuggestion("");
            return;
        }
        showClipboardSuggestionNow();
    }

    private void showClipboardSuggestionNow() {
        if (view == null) return;
        if (!clipboardPasteHintEnabled()) {
            clipboardSuggestionPending = false;
            view.setClipboardSuggestion("");
            return;
        }
        ClipData clip = readPrimaryClip();
        String text = clipboardText(clip);
        rememberClipboardSeen(text, clipboardTimestamp(clip));
        EditorInfo info = getCurrentInputEditorInfo();
        if (info != null && isPasswordInput(info.inputType)) {
            view.setClipboardSuggestion("");
            return;
        }
        if ((text == null || text.trim().isEmpty())
                && lastOwnCopy != null && !lastOwnCopy.isEmpty()
                && SystemClock.elapsedRealtime() - lastOwnCopyAt <= 60000L) {
            text = lastOwnCopy;
        }
        Page page = currentPage();
        if (text != null && !text.trim().isEmpty() && composition.isEmpty()
                && (page == Page.CN_QWERTY || page == Page.T9
                || page == Page.FOURTEEN || page == Page.WUBI
                || page == Page.CANGJIE || page == Page.STROKE
                || page == Page.MORSE
                || page == Page.HANDWRITING
                || page == Page.EN_QWERTY)) {
            // The paste offer takes precedence over idle next-character
            // predictions; typing will dismiss it and resume normal candidates.
            nextCharCandidates = Collections.emptyList();
            currentCandidates = Collections.emptyList();
            view.setCandidates(Collections.emptyList(), "", "");
        }
        view.setClipboardSuggestion(text == null ? "" : text);
    }

    private boolean isPasswordInput(int inputType) {
        int variation = inputType & InputType.TYPE_MASK_VARIATION;
        return (inputType & InputType.TYPE_MASK_CLASS) == InputType.TYPE_CLASS_TEXT
                && (variation == InputType.TYPE_TEXT_VARIATION_PASSWORD
                || variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
                || variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
    }

    @Override
    public void onCopy() {
        clearVoicePeriodPending();
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) {
            toast("当前没有输入框");
            return;
        }
        CharSequence selected = ic.getSelectedText(0);
        boolean hasSelection = selected != null && selected.length() > 0;
        String text;
        if (hasSelection) {
            text = selected.toString();
            // Collapse the selection after copying. Otherwise the first paste
            // replaces the selected range with the exact same clipboard text
            // and appears to do nothing until the user moves the cursor.
            try {
                CharSequence before = ic.getTextBeforeCursor(200000, 0);
                int start = before == null ? 0 : before.length();
                int end = start + selected.length();
                ic.setSelection(end, end);
            } catch (RuntimeException ignored) {
            }
        } else {
            CharSequence before = ic.getTextBeforeCursor(4096, 0);
            CharSequence after = ic.getTextAfterCursor(4096, 0);
            if ((before == null || before.length() == 0)
                    && (after == null || after.length() == 0)) {
                toast("没有可复制的文字");
                return;
            }
            text = (before == null ? "" : before.toString())
                    + (after == null ? "" : after.toString());
            if (text.length() > 8192) text = text.substring(0, 8192);
        }
        try {
            ClipboardManager cm = clipboardManager();
            if (cm == null) {
                toast("剪贴板不可用");
                return;
            }
            clipboardOwnWriteAt = SystemClock.elapsedRealtime();
            cm.setPrimaryClip(ClipData.newPlainText("墨海输入法", text));
            rememberClip(text);
            lastOwnCopy = text;
            lastOwnCopyAt = SystemClock.elapsedRealtime();
            offerClipboardSuggestionFromIme();
            toast(hasSelection ? "已复制选中文字" : "已复制全部内容");
        } catch (Throwable t) {
            Log.w(TAG, "clipboard write failed", t);
            toast("复制失败");
        }
    }

    @Override
    public void onPaste() {
        clearVoicePeriodPending();
        clipboardSuggestionPending = false;
        String text = readPrimaryClipboard();
        if (text == null || text.isEmpty()) {
            // Some hosts do not expose a just-written clip immediately (or
            // deny the first read). Fall back to the text this IME copied
            // moments ago so the first paste still works.
            if (lastOwnCopy != null && !lastOwnCopy.isEmpty()
                    && SystemClock.elapsedRealtime() - lastOwnCopyAt <= 60000L) {
                text = lastOwnCopy;
            }
        }
        if (text == null || text.isEmpty()) {
            toast("剪贴板为空");
            return;
        }
        finalizeCompositionForModeSwitch();
        if (commitDirect(text)) {
            recordInsertedText(text);
            learnManualTitlesIn(text);
        }
        rememberClip(text);
        if (view != null) view.setClipboardSuggestion("");
        updateCandidatesUi();
        toast("已粘贴");
    }

    @Override
    public void onOpenClipboard() {
        if (currentPage() == Page.CLIPBOARD) {
            reloadClipboardPanel();
            return;
        }
        leaveCurrentPageForSwitch();
        panelPage = Page.CLIPBOARD;
        String current = readPrimaryClipboard();
        if (current != null && !current.isEmpty()) rememberClip(current);
        refreshAll();
        reloadClipboardPanel();
    }

    private float effectiveHeightScale(boolean landscape) {
        float base = Prefs.heightScale(this, landscape);
        return floating ? base * floatingScale : base;
    }

    @Override
    public void onFloatingChanged(boolean on) {
        floating = on;
        floatingPositionValid = false;
        if (view != null) {
            view.setFloating(on);
            view.setFloatingScalePercent(Prefs.getFloatingScalePercent(this));
            boolean landscape = getResources().getConfiguration().orientation
                    == Configuration.ORIENTATION_LANDSCAPE;
            view.setHeightScale(effectiveHeightScale(landscape));
            view.post(this::applyFloatingWindow);
        }
        applyFloatingWindow();
    }

    @Override
    public void onFloatingResize(int deltaPercent) {
        if (!floating) return;
        onFloatingResizeTo(Prefs.getFloatingScalePercent(this) + deltaPercent);
    }

    @Override
    public void onFloatingResizeTo(int percent) {
        if (!floating) return;
        int current = Prefs.getFloatingScalePercent(this);
        int next = Math.max(Prefs.MIN_FLOATING_SCALE,
                Math.min(Prefs.MAX_FLOATING_SCALE, percent));
        if (next == current) return;
        Prefs.setFloatingScalePercent(this, next);
        floatingScale = next / 100f;
        if (view != null) {
            view.setFloatingScalePercent(next);
            boolean landscape = getResources().getConfiguration().orientation
                    == Configuration.ORIENTATION_LANDSCAPE;
            view.setHeightScale(effectiveHeightScale(landscape));
            view.post(this::applyFloatingWindow);
        }
    }

    @Override
    public void onFloatingMove(int dx, int dy) {
        if (!floating) return;
        floatingX += dx;
        floatingY += dy;
        floatingPositionValid = true;
        applyFloatingWindow();
    }

    private void applyFloatingWindow() {
        Window window = getWindow() == null ? null : getWindow().getWindow();
        if (window == null) return;
        DisplayMetrics dm = getResources().getDisplayMetrics();
        WindowManager.LayoutParams lp = window.getAttributes();
        if (floating) {
            int width = Math.round(dm.widthPixels * floatingScale);
            lp.gravity = Gravity.TOP | Gravity.START;
            lp.width = width;
            lp.height = WindowManager.LayoutParams.WRAP_CONTENT;
            int height = view == null ? 0 : view.getHeight();
            if (height <= 0) height = dm.heightPixels / 2;
            if (!floatingPositionValid) {
                floatingX = Math.max(0, dm.widthPixels - width - Math.round(8 * dm.density));
                floatingY = Math.max(0, dm.heightPixels - height - Math.round(24 * dm.density));
                floatingPositionValid = true;
            }
            floatingX = Math.max(0, Math.min(floatingX, Math.max(0, dm.widthPixels - width)));
            floatingY = Math.max(0, Math.min(floatingY, Math.max(0, dm.heightPixels - height)));
            lp.x = floatingX;
            lp.y = floatingY;
        } else {
            lp.gravity = Gravity.BOTTOM;
            lp.width = WindowManager.LayoutParams.MATCH_PARENT;
            lp.height = WindowManager.LayoutParams.WRAP_CONTENT;
            lp.x = 0;
            lp.y = 0;
            floatingPositionValid = false;
        }
        window.setAttributes(lp);
        window.setBackgroundDrawable(new ColorDrawable(
                floating ? Color.TRANSPARENT : currentPalette().keyboardBg));
    }

    @Override
    public void onOpenEmoji() {
        if (panelPage == Page.EMOJI) return;
        leaveCurrentPageForSwitch();
        panelPage = Page.EMOJI;
        refreshAll();
    }

    private void reloadClipboardPanel() {
        if (view == null) return;
        view.setClipboardEntries(new ArrayList<>(clipHistory));
    }

    @Override
    public void onClipboardItem(String text) {
        clearVoicePeriodPending();
        clipboardSuggestionPending = false;
        if (text == null) return;
        if (commitDirect(text)) {
            recordInsertedText(text);
            learnManualTitlesIn(text);
        }
        if (view != null) view.setClipboardSuggestion("");
        panelPage = null;
        refreshAll();
    }

    @Override
    public void onClipboardClear() {
        clipHistory.clear();
        reloadClipboardPanel();
    }

    @Override
    public void onClipboardClose() {
        if (panelPage != Page.CLIPBOARD) return;
        panelPage = null;
        refreshAll();
    }

    @Override
    public void onOpenTranslate() {
        if (currentPage() == Page.TRANSLATE) {
            closeTranslatePage();
            return;
        }
        leaveCurrentPageForSwitch();
        panelPage = Page.TRANSLATE;
        translateSeq++;
        translateBusy = false;
        translateSourceCode = "auto";
        translateTargetCode = null;
        translateSource = "";
        translateResultText = "";
        refreshAll();
        loadTranslateSource();
    }

    private void closeTranslatePage() {
        translateSeq++;
        translateBusy = false;
        if (voiceForTranslate) cancelOfflineVoice();
        translateSource = "";
        translateSourceCode = "auto";
        translateTargetCode = null;
        translateResultText = "";
        if (panelPage == Page.TRANSLATE) panelPage = null;
        refreshAll();
    }

    private void loadTranslateSource() {
        if (view == null) return;
        InputConnection ic = getCurrentInputConnection();
        String scope = "输入框全文";
        String source = "";
        boolean selection = false;
        String error = null;
        if (ic == null) {
            error = "当前没有可用的输入框";
        } else {
            CharSequence sel = ic.getSelectedText(0);
            if (sel != null && sel.length() > 0) {
                selection = true;
                scope = "选中文字";
                if (sel.length() > TRANSLATE_MAX) {
                    error = "选中文字超过 " + TRANSLATE_MAX + " 字，请少选一点再翻译";
                } else {
                    source = sel.toString();
                }
            } else {
                CharSequence before = ic.getTextBeforeCursor(TRANSLATE_MAX + 1, 0);
                CharSequence after = ic.getTextAfterCursor(TRANSLATE_MAX + 1, 0);
                if (before == null || after == null) {
                    error = "这个输入框不允许读取文字，无法翻译";
                } else if (before.length() > TRANSLATE_MAX || after.length() > TRANSLATE_MAX
                        || before.length() + after.length() > TRANSLATE_MAX) {
                    error = "输入框文字超过 " + TRANSLATE_MAX + " 字，请先选中一部分再翻译";
                } else {
                    source = before.toString() + after;
                }
            }
        }
        translateSource = source;
        translateScopeSelection = selection;
        translateResultText = "";
        if (view != null) {
            view.setTranslateSource(source, scope, selection);
            if (error != null) view.setTranslateError(error);
        }
    }

    @Override
    public void onTranslateSource(String sourceCode) {
        if (currentPage() != Page.TRANSLATE || translateBusy) return;
        translateSourceCode = (sourceCode == null || sourceCode.isEmpty())
                ? "auto" : sourceCode;
        translateTargetCode = null;
        translateResultText = "";
    }

    @Override
    public void onTranslateTarget(String targetCode) {
        if (currentPage() != Page.TRANSLATE || translateBusy) return;
        translateTargetCode = targetCode;
        if (translateSource == null || translateSource.trim().isEmpty()) {
            if (view != null) view.setTranslateError("没有可翻译的文字");
            return;
        }
        String sourceLang = "auto".equals(translateSourceCode)
                ? detectTranslationLanguage(translateSource)
                : translationLanguageForCode(translateSourceCode);
        String targetLang = translationLanguageForCode(targetCode);
        String label = TranslateClient.labelForCode(targetCode);
        if (sourceLang.equals(targetLang)) {
            if (view != null) view.setTranslateError("原文已经是" + label);
            return;
        }
        if (isZhVariant(sourceLang) && isZhVariant(targetLang)) {
            final boolean toTraditional = "zh-Hant".equals(targetLang);
            final String src = translateSource;
            translateBusy = true;
            translateResultText = "";
            final int seq = ++translateSeq;
            if (view != null) view.setTranslateBusy(label);
            if (translateExecutor == null) {
                translateBusy = false;
                if (view != null) view.setTranslateError("翻译线程未启动");
                return;
            }
            translateExecutor.execute(() -> {
                String translated = "";
                String error = "";
                try {
                    ZhVariantConverter converter = getZhVariantConverter();
                    translated = toTraditional
                            ? converter.toTraditional(src)
                            : converter.toSimplified(src);
                } catch (Throwable t) {
                    error = "简繁转换失败：" + shortError(t);
                }
                deliverTranslateResult(seq, label, translated, error);
            });
            return;
        }
        String neuralSource = neuralLanguage(sourceLang);
        String neuralTarget = neuralLanguage(targetLang);
        OfflineModel directPlugin = ModelCatalog.translationPluginFor(neuralSource, neuralTarget);
        OfflineModel firstPlugin = directPlugin;
        OfflineModel secondPlugin = null;
        if (directPlugin != null) {
            if (!ModelStore.isInstalled(this, directPlugin)) {
                String message = "「" + directPlugin.title
                        + "」离线模型未安装，请先到 设置 → 语音与翻译模型 下载。";
                if (view != null) view.setTranslateError(message);
                toast(message);
                return;
            }
        } else {
            // All non-English language plugins are built around English.
            // Use English as an on-device pivot when no direct pair exists.
            if ("en".equals(neuralSource) || "en".equals(neuralTarget)) {
                String unsupported = "暂不支持 " + ModelCatalog.languageLabel(sourceLang)
                        + " → " + ModelCatalog.languageLabel(targetLang);
                if ("ko".equals(targetLang)) {
                    unsupported += "（English → 한국어 离线模型暂不可用；韩语目前只能作为原文）";
                }
                if (view != null) view.setTranslateError(unsupported);
                return;
            }
            firstPlugin = ModelCatalog.translationPluginFor(neuralSource, "en");
            secondPlugin = ModelCatalog.translationPluginFor("en", neuralTarget);
            if (firstPlugin == null || secondPlugin == null) {
                String unsupported = "暂不支持 " + ModelCatalog.languageLabel(sourceLang)
                        + " → " + ModelCatalog.languageLabel(targetLang);
                if ("ko".equals(targetLang)) {
                    unsupported += "（English → 한국어 离线模型暂不可用；韩语目前只能作为原文）";
                }
                if (view != null) view.setTranslateError(unsupported);
                return;
            }
            boolean firstOk = ModelStore.isInstalled(this, firstPlugin);
            boolean secondOk = ModelStore.isInstalled(this, secondPlugin);
            if (!firstOk || !secondOk) {
                StringBuilder missing = new StringBuilder();
                if (!firstOk) missing.append("「").append(firstPlugin.title).append("」");
                if (!secondOk) {
                    if (missing.length() > 0) missing.append("、");
                    missing.append("「").append(secondPlugin.title).append("」");
                }
                String message = "这次翻译需要先下载" + missing
                        + "；请到 设置 → 语音与翻译模型 下载。";
                if (view != null) view.setTranslateError(message);
                toast(message);
                return;
            }
        }
        final String src = translateSource;
        final String firstDirection = neuralSource + "-"
                + (directPlugin != null ? neuralTarget : "en");
        final String secondDirection = directPlugin != null ? null : "en-" + neuralTarget;
        final boolean convertSource = "zh-Hant".equals(sourceLang);
        final boolean convertTarget = "zh-Hant".equals(targetLang);
        translateBusy = true;
        translateResultText = "";
        final int seq = ++translateSeq;
        if (view != null) view.setTranslateBusy(label);
        if (translateExecutor == null) {
            translateBusy = false;
            if (view != null) view.setTranslateError("翻译线程未启动");
            return;
        }
        translateExecutor.execute(() -> {
            String translated = "";
            String error = "";
            try {
                ZhVariantConverter converter = null;
                if (convertSource || convertTarget) converter = getZhVariantConverter();
                String preparedSource = convertSource ? converter.toSimplified(src) : src;
                OpusMtEngine.Result result = getTranslationEngine(firstDirection)
                        .translate(preparedSource);
                if (!result.ok) {
                    error = result.error;
                } else if (secondDirection != null) {
                    OpusMtEngine.Result second = getTranslationEngine(secondDirection)
                            .translate(result.text);
                    if (second.ok) {
                        translated = second.text;
                    } else {
                        error = second.error;
                    }
                } else {
                    translated = result.text;
                }
                if (error.isEmpty() && convertTarget && !translated.isEmpty()) {
                    if (converter == null) converter = getZhVariantConverter();
                    translated = converter.toTraditional(translated);
                }
            } catch (Throwable t) {
                error = "离线翻译失败：" + shortError(t);
            }
            deliverTranslateResult(seq, label, translated, error);
        });
    }

    private void deliverTranslateResult(int seq, String label, String resultText, String error) {
        final String value = resultText;
        final String err = error;
        mainHandler.post(() -> {
            if (seq != translateSeq || currentPage() != Page.TRANSLATE) return;
            translateBusy = false;
            if (!value.isEmpty()) {
                translateResultText = value;
                if (view != null) view.setTranslateResult(value, label);
            } else {
                translateResultText = "";
                if (view != null) {
                    view.setTranslateError(err.isEmpty() ? "离线翻译没有返回结果" : err);
                }
            }
        });
    }

    private static boolean isZhVariant(String lang) {
        return "zh-Hans".equals(lang) || "zh-Hant".equals(lang);
    }

    private static String neuralLanguage(String lang) {
        return isZhVariant(lang) ? "zh" : lang;
    }

    private static String translationLanguageForCode(String code) {
        if (code == null) return "";
        if ("zh-CN".equals(code) || "zh-Hans".equals(code)) return "zh-Hans";
        if ("zh-Hant".equals(code)) return "zh-Hant";
        if ("en".equals(code)) return "en";
        return code;
    }

    private void ensureVoiceCorrectorInit() {
        if (voiceCorrectorInitStarted) return;
        voiceCorrectorInitStarted = true;
        if (voiceCorrectorExecutor == null) return;
        voiceCorrectorExecutor.execute(() -> {
            MacBertCorrector created = null;
            try {
                created = new MacBertCorrector(this);
                synchronized (languageDetectorLock) {
                    voiceCorrector = created;
                    voiceCorrectorReady = true;
                }
            } catch (Throwable t) {
                Log.e(TAG, "voice context correction init failed", t);
                new VoiceDiagnostics.Record("MacBERT 初始化")
                        .field("错误", throwableChain(t))
                        .save(this);
            }
        });
    }

    private String correctVoiceWithContext(String text) {
        if (text == null || text.isEmpty()) return text;
        if (!voiceCorrectorReady) {
            ensureVoiceCorrectorInit();
            return text;
        }
        MacBertCorrector corrector;
        synchronized (languageDetectorLock) { corrector = voiceCorrector; }
        if (corrector == null) return text;
        try {
            String contextBefore = voiceContextBefore != null
                    ? voiceContextBefore : committedBefore(96);
            String contextAfter = voiceContextAfter != null
                    ? voiceContextAfter : committedAfter(64);
            String corrected = corrector.correct(text, contextBefore, contextAfter);
            return VoiceText.hasSpokenContent(corrected) ? corrected : text;
        } catch (Throwable t) {
            Log.w(TAG, "voice context correction failed", t);
            return text;
        }
    }

    private void ensureVoicePunctuationInit() {
        if (!ModelStore.isInstalled(this, ModelCatalog.voiceBase())) return;
        if (voicePunctuationInitStarted) return;
        voicePunctuationInitStarted = true;
        if (voicePunctuationExecutor == null) return;
        voicePunctuationExecutor.execute(() -> {
            boolean ready = false;
            String fireRedNote = "未尝试";
            String selfTestNote = "";
            try {
                VoicePunctuation created = new VoicePunctuation(this);
                String selfTest = created.punctuate("今天天气很好我们去公园吧");
                selfTestNote = selfTest == null ? "" : selfTest;
                if (selfTest == null || !selfTest.contains("，")) {
                    try { created.close(); } catch (Throwable ignored) {}
                    throw new IllegalStateException("FireRedPunc 自检未产生标点");
                }
                synchronized (languageDetectorLock) {
                    voicePunctuation = created;
                    voicePunctuationReady = true;
                }
                ready = true;
                fireRedNote = "成功";
            } catch (Throwable t) {
                fireRedNote = "失败：" + throwableChain(t);
                Log.e(TAG, "FireRedPunc init/self-test failed, trying ct-punc fallback", t);
            }
            // Always keep the ct-punc fallback ready: some devices pass the
            // FireRedPunc load/self-test but produce no labels for particular
            // text. It is only used when FireRedPunc returns no punctuation.
            String ctNote = "未尝试";
            try {
                FallbackPunctuation fallback = new FallbackPunctuation(this);
                synchronized (languageDetectorLock) {
                    fallbackPunctuation = fallback;
                    voicePunctuationReady = true;
                }
                ready = true;
                ctNote = "成功";
            } catch (Throwable t) {
                ctNote = "失败：" + throwableChain(t);
                Log.e(TAG, "ct-punc fallback init failed", t);
            }
            VoiceDiagnostics.Record initRecord =
                    new VoiceDiagnostics.Record("标点模型初始化");
            initRecord.field("FireRed", fireRedNote)
                    .field("FireRed自检", selfTestNote)
                    .field("ct-punc", ctNote)
                    .field("可用于补标点", ready);
            if (ready) {
                // The correction model is loaded only after punctuation has
                // secured its memory/runtime.
                if (VOICE_CONTEXT_CORRECTION_ENABLED) {
                    ensureVoiceCorrectorInit();
                    initRecord.field("MacBERT", "已启动加载");
                } else {
                    initRecord.field("MacBERT", "已停用（会误改正确文字）");
                }
            } else if (!voicePunctuationFailureToastShown) {
                voicePunctuationFailureToastShown = true;
                mainHandler.post(() -> toast("语音标点模型加载失败"));
            }
            initRecord.save(this);
            voicePunctuationLatch.countDown();
        });
    }

    private String voicePunctuationStatus() {
        boolean fireRed;
        boolean ctPunc;
        synchronized (languageDetectorLock) {
            fireRed = voicePunctuation != null;
            ctPunc = fallbackPunctuation != null;
        }
        return "FireRed=" + (fireRed ? "就绪" : "无")
                + "，ct-punc=" + (ctPunc ? "就绪" : "无")
                + "，ready=" + (voicePunctuationReady ? "是" : "否");
    }

    private String smartPunctuationStatus() {
        if (!Prefs.isSmartPunctuationEnabled(this)) return "关";
        return "开（语音标点=" + (Prefs.isSmartPunctuationVoiceEnabled(this) ? "开" : "关")
                + "，书名号=" + (Prefs.isSmartPunctuationTitlesEnabled(this) ? "开" : "关")
                + "，冒号=" + (Prefs.isSmartPunctuationColonEnabled(this) ? "开" : "关")
                + "，引号=" + (Prefs.isSmartPunctuationQuotesEnabled(this) ? "开" : "关")
                + "，省略号=" + (Prefs.isSmartPunctuationEllipsisEnabled(this) ? "开" : "关")
                + "）";
    }

    private PunctuationRefiner.Options smartPunctuationOptions() {
        PunctuationRefiner.Options options = new PunctuationRefiner.Options();
        boolean master = Prefs.isSmartPunctuationEnabled(this);
        options.titles = master && Prefs.isSmartPunctuationTitlesEnabled(this);
        options.colon = master && Prefs.isSmartPunctuationColonEnabled(this);
        options.quotes = master && Prefs.isSmartPunctuationQuotesEnabled(this);
        options.ellipsis = master && Prefs.isSmartPunctuationEllipsisEnabled(this);
        options.customTitles = options.titles ? Prefs.getCustomTitles(this)
                : Collections.emptyList();
        return options;
    }

    private static boolean hasSymbolPunctuation(PunctuationRefiner.Options options) {
        return options != null && (options.titles || options.colon || options.quotes
                || options.ellipsis);
    }

    private String correctVoiceClassical(String text) {
        if (text == null || text.isEmpty()) return text;
        if (!classicalPhraseCorrectorLoaded) {
            classicalPhraseCorrectorLoaded = true;
            try (InputStream in = getAssets().open("dict/classical-quotes.txt")) {
                classicalPhraseCorrector = ClassicalPhraseCorrector.fromAsset(in);
            } catch (Throwable t) {
                Log.e(TAG, "classical phrase list load failed", t);
            }
        }
        if (classicalPhraseCorrector == null) return text;
        try {
            return classicalPhraseCorrector.correct(text);
        } catch (Throwable t) {
            Log.e(TAG, "classical phrase correction failed", t);
            return text;
        }
    }

    private String punctuateVoiceText(String text, VoiceDiagnostics.Record diag,
                                      PunctuationRefiner.Options options) {
        if (text == null || text.isEmpty()) return text;
        if (!voicePunctuationReady) {
            ensureVoicePunctuationInit();
            try {
                // The first final voice result can arrive while the 102MB
                // punctuation model is still being extracted/loaded. Keep the
                // live preview on screen and give it a chance to finish.
                voicePunctuationLatch.await(8, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            if (!voicePunctuationReady) {
                diag.field("标点模型", "未就绪（等待 8 秒后仍未加载）");
                toast("语音标点模型未就绪");
                return text;
            }
        }
        VoicePunctuation p;
        FallbackPunctuation fallback;
        synchronized (languageDetectorLock) {
            p = voicePunctuation;
            fallback = fallbackPunctuation;
        }
        if (p == null && fallback == null) {
            diag.field("标点模型", "无可用模型");
            return text;
        }
        String restored = p != null ? p.punctuate(text) : fallback.punctuate(text);
        String source = p != null ? "FireRed" : "ct-punc";
        if (restored == null || restored.isEmpty()) restored = text;
        if (p != null && fallback != null && !hasInternalPunctuation(restored)) {
            String alt = fallback.punctuate(text);
            if (alt != null && hasInternalPunctuation(alt)) {
                restored = alt;
                source = "ct-punc（FireRed 无内部标点，兜底采用）";
            }
        }
        String modelOutput = restored;
        String refined = PunctuationRefiner.refine(restored, options);
        if (refined != null && !refined.isEmpty()) restored = refined;
        diag.field("标点模型", source);
        diag.field("模型是否改动文本", !modelOutput.equals(text));
        diag.field("句末与标点增强", !restored.equals(modelOutput) ? "已按句义调整" : "无");
        return restored;
    }

    private static boolean hasInternalPunctuation(String text) {
        if (text == null) return false;
        int lastContent = -1;
        for (int i = 0; i < text.length(); i++) {
            if (!isPunctuationChar(text.charAt(i)) && !Character.isWhitespace(text.charAt(i))) {
                lastContent = i;
            }
        }
        if (lastContent < 0) return false;
        for (int i = 0; i < lastContent; i++) {
            if (isPunctuationChar(text.charAt(i))) return true;
        }
        return false;
    }

    private static boolean isPunctuationChar(char c) {
        return c == '，' || c == '。' || c == '？' || c == '！' || c == '、'
                || c == '；' || c == '：' || c == ',' || c == '.' || c == '?'
                || c == '!' || c == ';' || c == ':' || c == '…';
    }

    private static final class BoundaryResult {
        static final BoundaryResult NONE = new BoundaryResult("", false, -1, 0);
        final String prefix;
        final boolean deletePrevious;
        final int previousPos;
        final int previousCount;

        BoundaryResult(String prefix, boolean deletePrevious, int previousPos, int previousCount) {
            this.prefix = prefix == null ? "" : prefix;
            this.deletePrevious = deletePrevious;
            this.previousPos = previousPos;
            this.previousCount = previousCount;
        }
    }

    private static boolean isTrailingPunctuationAt(String text, int pos, int count) {
        if (text == null || pos < 0 || count <= 0 || pos + count > text.length()) return false;
        if (!isPunctuationChar(text.charAt(pos))) return false;
        for (int i = 1; i < count; i++) {
            char c = text.charAt(pos + i);
            if (c != ' ' && c != '\t') return false;
        }
        return true;
    }

    private BoundaryResult addVoiceBoundaryPunctuation(String text, VoiceDiagnostics.Record diag,
                                                       int previousAutoPos,
                                                       int previousAutoCount) {
        if (text == null || text.isEmpty()) {
            diag.field("边界处理", "当前文本为空");
            return BoundaryResult.NONE;
        }
        String before = voiceContextBefore != null
                ? voiceContextBefore : committedBefore(200000);
        if (before == null) before = "";
        boolean reviseAuto = previousAutoCount > 0
                && isTrailingPunctuationAt(before, previousAutoPos, previousAutoCount);
        String beforeModel = before;
        if (reviseAuto) {
            beforeModel = before.substring(0, before.length() - previousAutoCount);
        }
        int end = beforeModel.length();
        while (end > 0 && (beforeModel.charAt(end - 1) == ' '
                || beforeModel.charAt(end - 1) == '\t')) {
            end--;
        }
        beforeModel = beforeModel.substring(0, end);
        if (beforeModel.isEmpty()) {
            diag.field("边界处理", reviseAuto ? "自动标点前无前文" : "无前文");
            return BoundaryResult.NONE;
        }
        if (beforeModel.endsWith("\n") || beforeModel.endsWith("\r")) {
            diag.field("边界处理", "前文以换行结尾，跳过");
            return BoundaryResult.NONE;
        }
        if (VoiceText.endsWithPunctuation(beforeModel)) {
            diag.field("边界处理", reviseAuto ? "自动标点前已有标点，保留" : "前文已有标点，跳过");
            return BoundaryResult.NONE;
        }
        if (!text.isEmpty() && isPunctuationChar(text.charAt(0))) {
            if (reviseAuto) {
                diag.field("边界处理", "当前文本以标点开头，删掉上一句自动标点");
                return new BoundaryResult("", true, previousAutoPos, previousAutoCount);
            }
            diag.field("边界处理", "结果已以标点开头");
            return BoundaryResult.NONE;
        }
        if (!voicePunctuationReady) {
            diag.field("边界处理", "模型未就绪，等待加载");
            ensureVoicePunctuationInit();
            try {
                voicePunctuationLatch.await(8, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            if (!voicePunctuationReady) {
                diag.field("边界处理", "模型等待超时");
                return BoundaryResult.NONE;
            }
        }
        VoicePunctuation p;
        FallbackPunctuation fallback;
        synchronized (languageDetectorLock) {
            p = voicePunctuation;
            fallback = fallbackPunctuation;
        }
        if (p == null && fallback == null) {
            diag.field("边界处理", "无可用模型");
            return BoundaryResult.NONE;
        }
        String tail = beforeModel.length() > 160
                ? beforeModel.substring(beforeModel.length() - 160) : beforeModel;
        String punctuation = "";
        String source = "";
        if (p != null) {
            String got = p.boundaryPunctuation(tail, text);
            if (got != null && !got.isEmpty()) {
                punctuation = got;
                source = "FireRedPunc";
            }
        }
        if (punctuation.isEmpty() && fallback != null) {
            String got = fallback.boundaryPunctuation(tail, text);
            if (got != null && !got.isEmpty()) {
                punctuation = got;
                source = "ct-punc";
            }
        }
        diag.field("边界模型", source.isEmpty() ? "未判定" : source);
        if (reviseAuto) {
            String old = String.valueOf(before.charAt(previousAutoPos));
            if (punctuation.isEmpty()) {
                diag.field("边界处理", "删掉上一句自动标点「" + old + "」（模型判定不需要）");
                return new BoundaryResult("", true, previousAutoPos, previousAutoCount);
            }
            diag.field("边界处理", "用「" + punctuation + "」替换上一句自动标点「" + old
                    + "」（" + source + "）");
            return new BoundaryResult(punctuation, true, previousAutoPos, previousAutoCount);
        }
        diag.field("边界处理", punctuation.isEmpty()
                ? "未补（模型判定不需要）"
                : "补「" + punctuation + "」（" + source + "）");
        return new BoundaryResult(punctuation, false, -1, 0);
    }

    private void ensureLanguageDetectorInit() {
        if (languageDetectorInitStarted) return;
        languageDetectorInitStarted = true;
        if (languageDetectorExecutor == null) return;
        languageDetectorExecutor.execute(() -> {
            FastTextLanguageDetector created = null;
            try {
                created = new FastTextLanguageDetector(getAssets());
                synchronized (languageDetectorLock) {
                    languageDetector = created;
                    languageDetectorReady = true;
                }
            } catch (Throwable t) {
                Log.e(TAG, "language detector init failed", t);
                new VoiceDiagnostics.Record("Java ORT 初始化（语言检测）")
                        .field("错误", throwableChain(t))
                        .save(this);
            }
        });
    }

    private String detectTranslationLanguage(String text) {
        boolean han = false;
        boolean kana = false;
        boolean hangul = false;
        boolean cyrillic = false;
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            Character.UnicodeScript script = Character.UnicodeScript.of(cp);
            if (script == Character.UnicodeScript.HIRAGANA
                    || script == Character.UnicodeScript.KATAKANA) {
                kana = true;
            } else if (script == Character.UnicodeScript.HANGUL) {
                hangul = true;
            } else if (script == Character.UnicodeScript.HAN) {
                han = true;
            } else if (script == Character.UnicodeScript.CYRILLIC) {
                cyrillic = true;
            }
        }
        if (kana) return "ja";
        if (hangul) return "ko";
        if (han) {
            ZhVariantConverter converter = zhVariantConverter;
            if (converter != null && converter.looksTraditional(text)) return "zh-Hant";
            return "zh-Hans";
        }
        if (cyrillic) return "ru";
        FastTextLanguageDetector detector;
        synchronized (languageDetectorLock) { detector = languageDetector; }
        if (detector != null && languageDetectorReady) {
            try {
                String detected = detector.detectLatin(text);
                if (detected != null && !detected.isEmpty()) return detected;
            } catch (Throwable t) {
                Log.w(TAG, "language detector failed", t);
            }
        }
        return "en";
    }

    private OpusMtEngine getTranslationEngine(String direction) throws Exception {
        synchronized (translationEngineLock) {
            if (translationEngine != null
                    && direction.equals(translationEngineDirection)) {
                return translationEngine;
            }
            if (translationEngine != null) {
                try {
                    translationEngine.close();
                } catch (Throwable ignored) {
                }
                translationEngine = null;
                translationEngineDirection = null;
            }
            int dash = direction == null ? -1 : direction.indexOf('-');
            if (dash <= 0 || dash >= direction.length() - 1) {
                throw new IOException("翻译方向无效：" + direction);
            }
            OfflineModel plugin = ModelCatalog.translationPluginFor(
                    direction.substring(0, dash), direction.substring(dash + 1));
            if (plugin == null) throw new IOException("缺少翻译模型：" + direction);
            File modelDir = new File(ModelStore.translationDir(this, plugin), direction);
            OpusMtEngine engine = new OpusMtEngine(modelDir.getAbsolutePath());
            translationEngine = engine;
            translationEngineDirection = direction;
            return engine;
        }
    }

    @Override
    public void onTranslateCopy() {
        if (translateResultText == null || translateResultText.isEmpty()) return;
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            clipboardOwnWriteAt = SystemClock.elapsedRealtime();
            cm.setPrimaryClip(ClipData.newPlainText("翻译", translateResultText));
            lastOwnCopy = translateResultText;
            lastOwnCopyAt = SystemClock.elapsedRealtime();
            offerClipboardSuggestionFromIme();
            toast("已复制译文");
        }
    }

    @Override
    public void onTranslateReplace() {
        clearVoicePeriodPending();
        if (currentPage() != Page.TRANSLATE || translateBusy) return;
        if (translateResultText == null || translateResultText.isEmpty()) {
            toast("还没有译文");
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) {
            if (view != null) view.setTranslateError("输入框已不可用，无法替换");
            return;
        }
        if (translateScopeSelection) {
            CharSequence selected = ic.getSelectedText(0);
            if (selected == null || !selected.toString().equals(translateSource)) {
                if (view != null) view.setTranslateError("选区已变化，请返回输入后重新打开翻译");
                return;
            }
            ic.commitText(translateResultText, 1);
        } else {
            String current = readWholeField(ic);
            if (current == null || !current.equals(translateSource)) {
                if (view != null) view.setTranslateError("输入框文字已变化，请返回输入后重新打开翻译");
                return;
            }
            ic.beginBatchEdit();
            try {
                deleteAllBefore(ic);
                deleteAllAfter(ic);
                ic.commitText(translateResultText, 1);
            } finally {
                ic.endBatchEdit();
            }
        }
        closeTranslatePage();
        toast("已替换为译文");
    }

    private String readWholeField(InputConnection ic) {
        CharSequence before = ic.getTextBeforeCursor(TRANSLATE_MAX + 1, 0);
        CharSequence after = ic.getTextAfterCursor(TRANSLATE_MAX + 1, 0);
        if (before == null || after == null) return null;
        if (before.length() > TRANSLATE_MAX || after.length() > TRANSLATE_MAX
                || before.length() + after.length() > TRANSLATE_MAX) return null;
        return before.toString() + after;
    }

    private void deleteAllBefore(InputConnection ic) {
        for (int rounds = 0; rounds < 250; rounds++) {
            CharSequence before = ic.getTextBeforeCursor(8192, 0);
            if (before == null || before.length() == 0) break;
            int len = before.length();
            if (len > 1 && Character.isHighSurrogate(before.charAt(len - 1))) len--;
            if (len <= 0) break;
            ic.deleteSurroundingText(len, 0);
        }
    }

    private void deleteAllAfter(InputConnection ic) {
        for (int rounds = 0; rounds < 250; rounds++) {
            CharSequence after = ic.getTextAfterCursor(8192, 0);
            if (after == null || after.length() == 0) break;
            int len = after.length();
            if (len > 1 && Character.isLowSurrogate(after.charAt(0))) len--;
            if (len <= 0) break;
            ic.deleteSurroundingText(0, len);
        }
    }

    @Override
    public void onTranslateClose() {
        if (currentPage() != Page.TRANSLATE) return;
        closeTranslatePage();
    }

    @Override
    public void onTranslateVoiceStart() {
        if (currentPage() != Page.TRANSLATE || translateBusy) return;
        startVoiceGesture(true);
    }

    @Override
    public void onTranslateVoiceEnd() {
        if (!voiceForTranslate) return;
        if (voiceGestureActive) voiceGestureActive = false;
        voicePendingAction = VoicePanelView.ACTION_NONE;
        if (!voiceListening) return;
        if (voiceUsingTinyAsr) {
            if (tinyAsrSpeech != null) tinyAsrSpeech.stop();
        } else if (voiceUsingXAsr) {
            if (xAsrSpeech != null) xAsrSpeech.stop();
        } else if (voiceUsingVosk) {
            if (voskSpeech != null) voskSpeech.stop();
        } else if (offlineSpeech != null) {
            offlineSpeech.stop();
        }
        if (view != null) view.setTranslateVoiceStatus("正在识别…");
    }

    @Override
    public void onOpenSettings() {
        cancelVoiceInput();
        Intent intent = new Intent(this, SettingsActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(intent);
    }

    private void openModelManager() {
        Intent intent = new Intent(this, ModelManagerActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(intent);
    }

    // ------------------------------------------------------------------
    // hold-space voice input (downloaded SenseVoice/X-ASR model packs)
    // ------------------------------------------------------------------

    private void preloadOfflineSpeech() {
        String engine = Prefs.getVoiceEngine(this);
        if (Prefs.VOICE_ENGINE_TINYASR.equals(engine)) {
            if (!ModelStore.isInstalled(this, ModelCatalog.tinyAsrBase())) return;
            if (tinyAsrSpeech != null) tinyAsrSpeech.preload(englishMode);
            return;
        }
        if (Prefs.VOICE_ENGINE_XASR.equals(engine)) {
            if (!ModelStore.isInstalled(this, ModelCatalog.voiceBase())) return;
            if (xAsrSpeech != null) xAsrSpeech.preload();
            return;
        }
        VoiceSelection selection = VoiceSelection.resolve(this, englishMode);
        if (selection.error != null) return;
        if (selection.senseVoice) {
            if (offlineSpeech != null) offlineSpeech.preload(selection.senseVoiceHint);
        } else if (voskSpeech != null && selection.modelDir != null) {
            voskSpeech.preload(selection.modelDir.getAbsolutePath());
        }
    }

    @Override
    public void onVoiceStart() {
        startVoiceGesture(false);
    }

    private void startVoiceGesture(boolean forTranslate) {
        if (voiceGestureActive || voiceListening) return;
        clearVoicePeriodReplacementOnly();
        String voiceKeyHint = forTranslate ? "语音键" : "空格";
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            toast("请先允许麦克风权限，返回后再次按住" + voiceKeyHint);
            Intent intent = new Intent(this, VoicePermissionActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            return;
        }
        final String engine = Prefs.getVoiceEngine(this);
        final boolean useXAsr = Prefs.VOICE_ENGINE_XASR.equals(engine);
        final boolean useTinyAsr = Prefs.VOICE_ENGINE_TINYASR.equals(engine);
        if (useTinyAsr) {
            if (!ModelStore.isInstalled(this, ModelCatalog.tinyAsrBase())) {
                toast("请先下载 TinyASR 中/英轻量语音包");
                openModelManager();
                return;
            }
        } else if (!ModelStore.isInstalled(this, ModelCatalog.voiceBase())) {
            toast("请先下载语音基础包");
            openModelManager();
            return;
        }
        ensureVoicePunctuationInit();
        preloadOfflineSpeech();
        VoiceSelection selection = (useXAsr || useTinyAsr) ? null
                : VoiceSelection.resolve(this, englishMode);
        if (!useXAsr && !useTinyAsr && selection.error != null) {
            toast(selection.error);
            if (selection.error.startsWith("请先")) openModelManager();
            return;
        }
        if (useXAsr) {
            if (xAsrSpeech == null) return;
            if (!xAsrSpeech.isReady()) {
                xAsrSpeech.preload();
                String error = xAsrSpeech.getLastError();
                if (error != null && !error.isEmpty()) {
                    toast("X-ASR 语音不可用：" + error);
                } else {
                    toast("X-ASR 模型正在加载，请稍候再按住" + voiceKeyHint);
                }
                return;
            }
        } else if (useTinyAsr) {
            if (tinyAsrSpeech == null) return;
            if (!tinyAsrSpeech.isReady(englishMode)) {
                tinyAsrSpeech.preload(englishMode);
                String error = tinyAsrSpeech.getLastError();
                if (error != null && !error.isEmpty()) {
                    toast("TinyASR 语音不可用：" + error);
                } else {
                    toast("TinyASR 模型正在加载，请稍候再按住" + voiceKeyHint);
                }
                return;
            }
        } else if (selection.senseVoice) {
            if (offlineSpeech == null) return;
            if (!offlineSpeech.isReady(selection.senseVoiceHint)) {
                offlineSpeech.preload(selection.senseVoiceHint);
                String error = offlineSpeech.getLastError();
                if (error != null && !error.isEmpty()) {
                    toast("离线语音不可用：" + error);
                } else {
                    toast("离线语音模型正在加载，请稍候再按住" + voiceKeyHint);
                }
                return;
            }
        } else {
            if (voskSpeech == null || selection.modelDir == null) return;
            String path = selection.modelDir.getAbsolutePath();
            if (!voskSpeech.isReady(path)) {
                voskSpeech.preload(path);
                String error = voskSpeech.getLastError();
                if (error != null && !error.isEmpty()) {
                    toast("离线语音不可用：" + error);
                } else {
                    toast("语音模型正在加载，请稍候再按住" + voiceKeyHint);
                }
                return;
            }
        }
        if (forTranslate) {
            dismissClipboardSuggestion();
            clearVoicePeriodReplacementOnly();
            beginVoiceLiveSession();
            voiceGestureActive = true;
            voicePendingAction = VoicePanelView.ACTION_NONE;
            voiceForTranslate = true;
            if (view != null) view.setTranslateVoiceStatus("正在听…");
        } else {
            finalizeCompositionForModeSwitch();
            updateCandidatesUi();
            dismissClipboardSuggestion();
            clearVoicePeriodReplacementOnly();
            beginVoiceLiveSession();
            voiceGestureActive = true;
            voicePendingAction = VoicePanelView.ACTION_NONE;
            voiceForTranslate = false;
            if (view != null) view.showVoicePanel();
        }
        startOfflineVoice(selection);
    }

    private final class VoiceCallbacks implements OfflineSpeech.Listener, VoskSpeech.Listener,
            XAsrSpeech.Listener, TinyAsrSpeech.Listener {
        private final int gen;

        VoiceCallbacks(int gen) {
            this.gen = gen;
        }

        @Override
        public void onPartial(String text) {
            showVoicePartial(gen, text);
        }

        @Override
        public void onResult(String text) {
            finishOfflineVoiceResult(gen, text);
        }

        @Override
        public void onError(String message) {
            finishOfflineVoiceError(gen, message);
        }
    }

    private void startOfflineVoice(VoiceSelection selection) {
        final int gen = ++voiceGeneration;
        final String engineName = Prefs.getVoiceEngine(this);
        final boolean useXAsr = Prefs.VOICE_ENGINE_XASR.equals(engineName);
        final boolean useTinyAsr = Prefs.VOICE_ENGINE_TINYASR.equals(engineName);
        voiceListening = true;
        voiceUsingVosk = !useXAsr && !useTinyAsr && selection != null && !selection.senseVoice;
        voiceUsingXAsr = useXAsr;
        voiceUsingTinyAsr = useTinyAsr;
        String engine = useTinyAsr ? "TinyASR"
                : (useXAsr ? "X-ASR" : (voiceUsingVosk ? "Vosk" : "SenseVoice"));
        VoiceDiagnostics.Record startRecord = new VoiceDiagnostics.Record("语音开始");
        startRecord.field("gen", gen)
                .field("引擎", engine)
                .field("智能标点", smartPunctuationStatus())
                .field("标点模型", voicePunctuationStatus())
                .field("边界检查", "仅语音标点开")
                .field("上句自动标点", voiceAutoTrailingPending ? "有" : "无");
        VoiceCallbacks callbacks = new VoiceCallbacks(gen);
        boolean started;
        if (useXAsr) {
            started = xAsrSpeech != null && xAsrSpeech.start(callbacks);
        } else if (useTinyAsr) {
            started = tinyAsrSpeech != null
                    && tinyAsrSpeech.start(callbacks, englishMode);
        } else if (selection.senseVoice) {
            started = offlineSpeech.start(selection.senseVoiceHint, callbacks);
        } else {
            started = voskSpeech.start(selection.modelDir.getAbsolutePath(), callbacks);
        }
        if (!started) {
            voiceListening = false;
            voiceGestureActive = false;
            voiceForTranslate = false;
            finishVoiceLiveSession(true);
            if (view != null) view.hideVoicePanel();
            String error;
            if (useXAsr) {
                error = xAsrSpeech == null ? "X-ASR 引擎未初始化" : xAsrSpeech.getLastError();
            } else if (useTinyAsr) {
                error = tinyAsrSpeech == null
                        ? "TinyASR 引擎未初始化" : tinyAsrSpeech.getLastError();
            } else {
                error = selection.senseVoice
                        ? offlineSpeech.getLastError() : voskSpeech.getLastError();
            }
            startRecord.field("启动", "失败").field("错误", error);
            startRecord.save(this);
            toast(error == null || error.isEmpty() ? "离线语音启动失败"
                    : "离线语音不可用：" + error);
            updateCandidatesUi();
        } else {
            startRecord.field("启动", "成功");
            startRecord.save(this);
        }
    }

    @Override
    public void onVoiceMove(float x, float y) {
        if (!voiceGestureActive || view == null) return;
        view.setVoiceAction(view.voiceActionAt(x, y));
    }

    @Override
    public void onVoiceEnd(float x, float y) {
        if (!voiceGestureActive) {
            if (view != null) view.hideVoicePanel();
            return;
        }
        voiceGestureActive = false;
        int action = view == null ? VoicePanelView.ACTION_NONE
                : view.voiceActionAt(x, y);
        if (view != null) view.hideVoicePanel();
        if (action == VoicePanelView.ACTION_CANCEL) {
            cancelOfflineVoice();
            return;
        }
        voicePendingAction = action;
        boolean engineMissing = voiceUsingTinyAsr ? tinyAsrSpeech == null
                : (voiceUsingXAsr ? xAsrSpeech == null
                : (voiceUsingVosk ? voskSpeech == null : offlineSpeech == null));
        if (!voiceListening || engineMissing) {
            if (action == VoicePanelView.ACTION_NEWLINE) {
                finishVoiceLiveSessionWithNewline();
                updateCandidatesUi();
            }
            return;
        }
        if (voiceUsingTinyAsr) {
            tinyAsrSpeech.stop();
        } else if (voiceUsingXAsr) {
            xAsrSpeech.stop();
        } else if (voiceUsingVosk) {
            voskSpeech.stop();
        } else {
            offlineSpeech.stop();
        }
        if (view != null) {
            view.setCandidates(Collections.emptyList(), "", "正在识别…");
        }
    }

    @Override
    public void onVoiceCancel() {
        voiceGestureActive = false;
        if (view != null) view.hideVoicePanel();
        cancelOfflineVoice();
    }

    private void cancelVoiceInput() {
        voiceGestureActive = false;
        if (view != null) view.hideVoicePanel();
        cancelOfflineVoice();
        voicePendingAction = VoicePanelView.ACTION_NONE;
    }

    private void cancelOfflineVoice() {
        voiceGeneration++;
        if (offlineSpeech != null) offlineSpeech.cancel();
        if (voskSpeech != null) voskSpeech.cancel();
        if (xAsrSpeech != null) xAsrSpeech.cancel();
        if (tinyAsrSpeech != null) tinyAsrSpeech.cancel();
        finishVoiceLiveSession(true);
        voiceListening = false;
        voiceUsingTinyAsr = false;
        voiceForTranslate = false;
        voicePendingAction = VoicePanelView.ACTION_NONE;
    }

    /**
     * If the engine finished without usable final text (or a shorter prefix)
     * while live partials were already shown, keep the last partial instead of
     * clearing everything the user saw.
     */
    private String keepVoicePartial(String text) {
        String partial = voicePartialText;
        if (!VoiceText.hasSpokenContent(partial)) return text;
        if (!VoiceText.hasSpokenContent(text)) return partial;
        if (text.length() < partial.length() && partial.startsWith(text)) return partial;
        return text;
    }

    private void finishOfflineVoiceResult(int gen, String text) {
        if (gen != voiceGeneration) return;
        boolean forTranslate = voiceForTranslate;
        voiceForTranslate = false;
        int action = voicePendingAction;
        voicePendingAction = VoicePanelView.ACTION_NONE;
        String engine = voiceUsingTinyAsr ? "TinyASR"
                : (voiceUsingXAsr ? "X-ASR"
                : (voiceUsingVosk ? "Vosk" : "SenseVoice"));
        boolean smartPunctuation = Prefs.isSmartPunctuationEnabled(this);
        boolean voicePunctuation = smartPunctuation
                && Prefs.isSmartPunctuationVoiceEnabled(this);
        PunctuationRefiner.Options punctuationOptions = smartPunctuationOptions();
        boolean otherPunctuation = hasSymbolPunctuation(punctuationOptions);
        boolean previousAutoTrailing = voiceAutoTrailingPending;
        int previousAutoTrailingPos = voiceAutoTrailingPos;
        int previousAutoTrailingCount = voiceAutoTrailingCount;
        String lastPartial = voicePartialText;
        VoiceDiagnostics.Record diag = new VoiceDiagnostics.Record("语音结果");
        diag.field("gen", gen)
                .field("引擎", engine)
                .field("智能标点", smartPunctuationStatus())
                .field("标点模型", voicePunctuationStatus())
                .field("动作", voiceActionLabel(action))
                .field("边界检查", "仅语音标点开")
                .field("上句自动标点", previousAutoTrailing ? "有" : "无")
                .field("最后预览", lastPartial);
        voiceListening = false;
        voiceUsingXAsr = false;
        voiceUsingVosk = false;
        voiceUsingTinyAsr = false;
        clearVoicePeriodPending();
        if (text == null) text = "";
        text = text.trim();
        if (!VoiceText.hasSpokenContent(text)) text = "";
        String rawText = text;
        text = keepVoicePartial(text);
        diag.field("识别原文", rawText)
                .field("保留预览", !text.equals(rawText));
        String beforeClassical = text;
        text = correctVoiceClassical(text);
        if (!text.equals(beforeClassical)) {
            diag.field("古典名句纠错", text);
        }
        if (text.isEmpty()) {
            diag.field("结果", "空").save(this);
            if (forTranslate) {
                finishVoiceLiveSession(false);
                if (view != null) view.setTranslateError("没听清，请再说一次");
                updateCandidatesUi();
                return;
            }
            if (action == VoicePanelView.ACTION_NEWLINE) {
                finishVoiceLiveSessionWithNewline();
                updateCandidatesUi();
            } else {
                finishVoiceLiveSession(true);
                toast("没听清，请再说一次");
                updateCandidatesUi();
            }
            return;
        }
        String beforeAutoPunctuation = text;
        if (smartPunctuation && !voicePunctuation) {
            // The per-voice punctuation option is off: strip trailing
            // punctuation that the ASR model itself emitted.
            text = VoiceText.stripTrailingPunctuation(text);
        }
        BoundaryResult boundary = BoundaryResult.NONE;
        if (!smartPunctuation) {
            // Master switch off means no punctuation at all: remove punctuation
            // emitted by the ASR model itself and do not run the boundary pass.
            text = VoiceText.stripPunctuation(text);
            diag.field("标点处理", "关闭：去除识别器标点，不做边界补标点");
        } else if (voicePunctuation) {
            text = punctuateVoiceText(text, diag, punctuationOptions);
            diag.field("标点处理", "开：语音标点"
                    + (otherPunctuation ? " + 其他标点符号" : "") + "；边界模型仍运行");
            boundary = addVoiceBoundaryPunctuation(text, diag,
                    previousAutoTrailing ? previousAutoTrailingPos : -1,
                    previousAutoTrailing ? previousAutoTrailingCount : 0);
        } else if (otherPunctuation) {
            text = PunctuationRefiner.enhanceSymbols(text, punctuationOptions);
            diag.field("标点处理", "仅其他标点符号识别；不做语音/边界补标点");
        } else {
            diag.field("标点处理", "语音标点关闭：不做语音/边界补标点");
        }
        if (VOICE_CONTEXT_CORRECTION_ENABLED) {
            String beforeCorrection = text;
            text = correctVoiceWithContext(text);
            if (!text.equals(beforeCorrection)) diag.field("纠错后", text);
        } else {
            diag.field("纠错", "停用（MacBERT 会误改正确文字）");
        }
        text = VoiceText.collapseRepeatedPunctuation(text);
        text = VoiceText.normalizePunctuationSpacing(text);
        // Keep the live composing preview visible during the heavier final
        // correction/punctuation pass, then replace it once. Clearing it
        // before the pass made the whole text flash away and come back.
        finishVoiceLiveSession(false);
        if (boundary.deletePrevious) {
            if (forTranslate) {
                diag.field("边界删除", "翻译模式：不改动上一句自动标点");
                boundary = BoundaryResult.NONE;
            } else if (!deleteVoiceTrailingPunctuation(
                    boundary.previousPos, boundary.previousCount, diag)) {
                boundary = BoundaryResult.NONE;
            }
        }
        if (!boundary.prefix.isEmpty()) {
            text = VoiceText.normalizePunctuationSpacing(
                    VoiceText.collapseRepeatedPunctuation(boundary.prefix + text));
        }
        if (forTranslate) {
            translateSource = text;
            translateScopeSelection = false;
            translateSourceCode = "auto";
            translateResultText = "";
            if (view != null) view.setTranslateVoiceSource(text);
            String target = translateTargetCode;
            if (target != null && !target.isEmpty()) {
                onTranslateTarget(target);
            }
            diag.field("翻译原文", text).save(this);
            updateCandidatesUi();
            return;
        }
        String before = committedBefore(8);
        if (action == VoicePanelView.ACTION_TRANSLATE) {
            diag.field("最终提交", text).save(this);
            commitAndSelect(text);
            learnNextChars(before, text);
            updateCandidatesUi();
            onOpenTranslate();
            return;
        }
        String commitText = action == VoicePanelView.ACTION_NONE
                ? (voicePunctuation
                ? VoiceText.addSentenceEndingIfNeeded(text, englishMode, punctuationOptions)
                : text) : text;
        boolean autoTrailingPunctuation = voicePunctuation
                && !VoiceText.endsWithPunctuation(beforeAutoPunctuation)
                && VoiceText.endsWithPunctuation(commitText)
                && !VoiceText.endsWithEllipsis(commitText);
        diag.field("最终提交", commitText).save(this);
        commitDirect(commitText);
        learnNextChars(before, commitText);
        if (action == VoicePanelView.ACTION_NEWLINE) {
            commitDirect("\n");
        } else {
            armVoicePeriodReplacement(commitText);
            armVoiceAutoTrailing(commitText, autoTrailingPunctuation);
        }
        updateCandidatesUi();
    }

    private static String voiceActionLabel(int action) {
        if (action == VoicePanelView.ACTION_TRANSLATE) return "翻译";
        if (action == VoicePanelView.ACTION_NEWLINE) return "换行";
        if (action == VoicePanelView.ACTION_CANCEL) return "取消";
        return "直接输入";
    }

    private void finishOfflineVoiceError(int gen, String message) {
        if (gen != voiceGeneration) return;
        String engine = voiceUsingTinyAsr ? "TinyASR"
                : (voiceUsingXAsr ? "X-ASR"
                : (voiceUsingVosk ? "Vosk" : "SenseVoice"));
        VoiceDiagnostics.Record diag = new VoiceDiagnostics.Record("语音错误");
        diag.field("gen", gen)
                .field("引擎", engine)
                .field("智能标点", smartPunctuationStatus())
                .field("标点模型", voicePunctuationStatus())
                .field("错误", message)
                .field("预览", voicePartialText);
        if (VoiceText.hasSpokenContent(voicePartialText)) {
            diag.field("处理", "改用预览文本").save(this);
            finishOfflineVoiceResult(gen, voicePartialText);
            return;
        }
        diag.field("处理", "丢弃").save(this);
        boolean forTranslate = voiceForTranslate;
        voiceForTranslate = false;
        voiceListening = false;
        voiceUsingXAsr = false;
        voiceUsingVosk = false;
        voiceUsingTinyAsr = false;
        int action = voicePendingAction;
        voicePendingAction = VoicePanelView.ACTION_NONE;
        clearVoicePeriodReplacementOnly();
        if (view != null) view.hideVoicePanel();
        if (forTranslate) {
            if (view != null) {
                view.setTranslateError(message == null || message.isEmpty()
                        ? "语音识别失败" : message);
            }
            finishVoiceLiveSession(false);
            updateCandidatesUi();
            return;
        }
        if (action == VoicePanelView.ACTION_NEWLINE) {
            finishVoiceLiveSessionWithNewline();
            updateCandidatesUi();
            return;
        }
        finishVoiceLiveSession(true);
        updateCandidatesUi();
        toast(message == null || message.isEmpty() ? "离线语音识别失败" : message);
    }

    private void beginVoiceLiveSession() {
        voiceLiveEnabled = false;
        voiceComposingActive = false;
        voicePartialText = "";
        voiceContextBefore = committedBefore(200000);
        voiceContextAfter = committedAfter(64);
        voiceSelectionText = null;
        voiceSelectionStart = -1;
        voiceSelectionEnd = -1;
        voiceSelectionDisplaced = false;
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        // Remember a selection so it can be restored if the gesture is
        // cancelled. While speaking, the composing preview intentionally
        // replaces it; the final result will replace it permanently.
        CharSequence selected = ic.getSelectedText(0);
        if (selected != null && selected.length() > 0) {
            voiceSelectionText = selected.toString();
            CharSequence before = ic.getTextBeforeCursor(200000, 0);
            voiceSelectionStart = before == null ? 0 : before.length();
            voiceSelectionEnd = voiceSelectionStart + voiceSelectionText.length();
        }
        voiceLiveEnabled = true;
    }

    private void showVoicePartial(int gen, String text) {
        if (gen != voiceGeneration || !voiceLiveEnabled) return;
        if (text == null || text.isEmpty()) return;
        text = text.trim();
        if (!Prefs.isSmartPunctuationEnabled(this)) {
            text = VoiceText.stripPunctuation(text);
        } else if (!Prefs.isSmartPunctuationVoiceEnabled(this)) {
            text = VoiceText.stripTrailingPunctuation(text);
        }
        if (text.isEmpty() || text.equals(voicePartialText)) return;
        if (voiceForTranslate) {
            voicePartialText = text;
            if (view != null) view.setTranslateVoicePartial(text);
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        try {
            boolean replaced = ic.setComposingText(text, 1);
            voiceComposingActive = true;
            voicePartialText = text;
            if (replaced && voiceSelectionText != null) voiceSelectionDisplaced = true;
        } catch (RuntimeException ignored) {
        }
    }

    private void clearVoiceLiveText() {
        if (voiceComposingActive) {
            InputConnection ic = getCurrentInputConnection();
            if (ic != null) {
                try { ic.setComposingText("", 1); } catch (RuntimeException ignored) {}
                try { ic.finishComposingText(); } catch (RuntimeException ignored) {}
            }
        }
        voiceLiveEnabled = false;
        voiceComposingActive = false;
        voicePartialText = "";
    }

    /** Restore text that a live composing preview replaced, then forget the gesture. */
    private void finishVoiceLiveSession(boolean restoreSelection) {
        clearVoiceLiveText();
        if (restoreSelection && voiceSelectionDisplaced
                && voiceSelectionText != null && voiceSelectionStart >= 0) {
            InputConnection ic = getCurrentInputConnection();
            if (ic != null) {
                try {
                    ic.setSelection(voiceSelectionStart, voiceSelectionStart);
                    ic.commitText(voiceSelectionText, 1);
                    ic.setSelection(voiceSelectionStart, voiceSelectionEnd);
                } catch (RuntimeException ignored) {
                }
            }
        }
        voiceSelectionText = null;
        voiceSelectionStart = -1;
        voiceSelectionEnd = -1;
        voiceSelectionDisplaced = false;
        voiceContextBefore = null;
        voiceContextAfter = null;
    }

    private void finishVoiceLiveSessionWithNewline() {
        boolean restore = voiceSelectionDisplaced;
        int end = voiceSelectionEnd;
        finishVoiceLiveSession(true);
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (restore) {
            try { ic.setSelection(end, end); } catch (RuntimeException ignored) {}
        }
        try { ic.commitText("\n", 1); } catch (RuntimeException ignored) {}
    }

    /**
     * Remember the sentence-ending punctuation from voice so the next chosen
     * punctuation can replace it. This covers the auto comma/period, questions,
     * exclamations and the two-character Chinese ellipsis. English auto-comma
     * includes a trailing space, so remember how many characters to remove.
     */
    private void armVoicePeriodReplacement(String text) {
        clearVoicePeriodPending();
        if (text == null || text.isEmpty()) return;
        int deleteCount = 1;
        char end = text.charAt(text.length() - 1);
        if (end == ' ' && text.length() >= 2) {
            char prev = text.charAt(text.length() - 2);
            if (prev == ',' || prev == '，') {
                end = prev;
                deleteCount = 2;
            } else {
                return;
            }
        }
        if (end == '…' && text.length() >= 2 && text.charAt(text.length() - 2) == '…') {
            deleteCount = 2;
        }
        if (end != '。' && end != '.' && end != '．'
                && end != '，' && end != ',' && end != '？' && end != '?'
                && end != '！' && end != '!' && end != '…') {
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        CharSequence before = ic.getTextBeforeCursor(200000, 0);
        if (before == null || before.length() < deleteCount) return;
        voicePeriodPos = before.length() - deleteCount;
        voicePunctuationDeleteCount = deleteCount;
        voicePeriodPending = true;
    }

    /** Remember punctuation added by the whole-sentence model at the end of this result. */
    private void armVoiceAutoTrailing(String text, boolean autoTrailing) {
        voiceAutoTrailingPending = false;
        voiceAutoTrailingPos = -1;
        voiceAutoTrailingCount = 1;
        if (!autoTrailing || text == null || text.isEmpty()) return;
        int end = text.length();
        while (end > 0 && (text.charAt(end - 1) == ' ' || text.charAt(end - 1) == '\t')) end--;
        if (end <= 0 || !isPunctuationChar(text.charAt(end - 1))) return;
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        CharSequence before = ic.getTextBeforeCursor(200000, 0);
        if (before == null) return;
        int count = text.length() - end + 1;
        int pos = before.length() - count;
        if (pos < 0) return;
        if (!isTrailingPunctuationAt(before.toString(), pos, count)) return;
        voiceAutoTrailingPending = true;
        voiceAutoTrailingPos = pos;
        voiceAutoTrailingCount = count;
    }

    private boolean deleteVoiceTrailingPunctuation(int pos, int count,
                                                  VoiceDiagnostics.Record diag) {
        if (pos < 0 || count <= 0) return false;
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) {
            diag.field("边界删除", "无输入连接");
            return false;
        }
        CharSequence selected = ic.getSelectedText(0);
        if (selected != null && selected.length() > 0) {
            diag.field("边界删除", "存在选区");
            return false;
        }
        CharSequence before = ic.getTextBeforeCursor(200000, 0);
        if (before == null || before.length() != pos + count) {
            diag.field("边界删除", "前文长度变化");
            return false;
        }
        String field = before.toString();
        if (!isTrailingPunctuationAt(field, pos, count)) {
            diag.field("边界删除", "标点已变化");
            return false;
        }
        try {
            ic.deleteSurroundingText(count, 0);
            diag.field("边界删除", "已删掉自动标点 " + count + " 字符");
            return true;
        } catch (RuntimeException e) {
            diag.field("边界删除", "删除失败");
            return false;
        }
    }

    private void clearVoicePeriodReplacementOnly() {
        voicePeriodPending = false;
        voicePeriodPos = -1;
        voicePunctuationDeleteCount = 1;
    }

    private void clearVoicePeriodPending() {
        clearVoicePeriodReplacementOnly();
        voiceAutoTrailingPending = false;
        voiceAutoTrailingPos = -1;
        voiceAutoTrailingCount = 1;
    }

    private boolean replaceVoicePeriodWithPunctuation(String punctuation) {
        if (!voicePeriodPending) return false;
        int expectedPos = voicePeriodPos;
        int deleteCount = voicePunctuationDeleteCount;
        clearVoicePeriodPending();
        if (punctuation == null || punctuation.isEmpty() || expectedPos < 0) return false;
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return false;
        CharSequence selected = ic.getSelectedText(0);
        if (selected != null && selected.length() > 0) return false;
        CharSequence before = ic.getTextBeforeCursor(200000, 0);
        if (before == null || before.length() != expectedPos + deleteCount) return false;
        char last = before.charAt(expectedPos);
        if (last != '。' && last != '.' && last != '．'
                && last != '，' && last != ',' && last != '？' && last != '?'
                && last != '！' && last != '!' && last != '…') return false;
        if (last == '…' && deleteCount == 2
                && before.charAt(expectedPos + 1) != '…') return false;
        try {
            ic.deleteSurroundingText(deleteCount, 0);
            return true;
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    /** True for punctuation/symbols inserted from symbol panels or alternate keys. */
    private boolean isPunctuationInput(String text) {
        if (text == null || text.isEmpty()) return false;
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            if (Character.isLetterOrDigit(cp) || Character.isWhitespace(cp)) return false;
            if (cp < 128) continue;
            int type = Character.getType(cp);
            if (type != Character.OTHER_PUNCTUATION
                    && type != Character.DASH_PUNCTUATION
                    && type != Character.START_PUNCTUATION
                    && type != Character.END_PUNCTUATION
                    && type != Character.CONNECTOR_PUNCTUATION
                    && type != Character.INITIAL_QUOTE_PUNCTUATION
                    && type != Character.FINAL_QUOTE_PUNCTUATION
                    && type != Character.CURRENCY_SYMBOL
                    && type != Character.MATH_SYMBOL
                    && type != Character.MODIFIER_SYMBOL
                    && type != Character.OTHER_SYMBOL) {
                return false;
            }
        }
        return true;
    }

    private void commitAndSelect(String text) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        CharSequence before = ic.getTextBeforeCursor(200000, 0);
        int start = before == null ? 0 : before.length();
        ic.commitText(text, 1);
        try {
            ic.setSelection(start, start + text.length());
        } catch (RuntimeException ignored) {
        }
    }

    @Override
    public void onSelectAll() {
        clearVoicePeriodPending();
        finalizeCompositionForModeSwitch();
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        boolean ok = ic.performContextMenuAction(android.R.id.selectAll);
        toast(ok ? "已全选，点「复制」即可复制" : "当前输入框不支持全选");
    }

    // ------------------------------------------------------------------
    // handwriting
    // ------------------------------------------------------------------

    @Override
    public void onHandwritingStroke(float[] points, int[] counts,
                                    byte[] gray, int width, int height) {
        dismissClipboardSuggestion();
        clearVoicePeriodPending();
        if (currentPage() != Page.HANDWRITING) return;
        ensureHandwritingInit();
        pendingHandPoints = points;
        pendingHandCounts = counts;
        pendingHandGray = gray;
        pendingHandW = width;
        pendingHandH = height;
        if (handReady) {
            processPendingHandwriting();
        } else {
            handCandidates.clear();
            handStatus = handError != null ? "手写模型不可用" : "手写模型加载中…";
            updateCandidatesUi();
        }
    }

    @Override
    public void onHandwritingEmpty() {
        handCandidates.clear();
        handStatus = null;
        pendingHandGray = null;
        pendingHandW = 0;
        pendingHandH = 0;
        pendingHandPoints = null;
        pendingHandCounts = null;
        handRequestSeq++;
        updateCandidatesUi();
    }

    @Override
    public void onHandwritingSpace() {
        if (currentPage() != Page.HANDWRITING) {
            onSpace();
            return;
        }
        if (!handCandidates.isEmpty()) {
            commitHandwritingCandidate(handCandidates.get(0));
        } else {
            commitUndoableSpace();
            updateCandidatesUi();
        }
    }

    @Override
    public void onHandwritingEnter() {
        if (currentPage() != Page.HANDWRITING) {
            onEnter();
            return;
        }
        if (!handCandidates.isEmpty()) {
            commitHandwritingCandidate(handCandidates.get(0));
        }
        performEnterAction();
        updateCandidatesUi();
    }

    @Override
    public void onHandwritingDeleteText() {
        clearVoicePeriodPending();
        deleteHostCharacter();
        updateCandidatesUi();
    }

    private void toast(String message) {
        try {
            Toast.makeText(getApplicationContext(), message, Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
        }
    }
}
