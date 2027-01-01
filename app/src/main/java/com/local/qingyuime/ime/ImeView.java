package com.local.qingyuime.ime;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Layout;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.text.style.UnderlineSpan;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.local.qingyuime.TranslateClient;
import com.local.qingyuime.UiPalette;
import com.local.qingyuime.Prefs;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.text.Normalizer;

/**
 * Root input view: mode toolbar, candidate strip, active page and the two
 * configurable bottom utility keys (switch IME / clipboard by default).
 */
public final class ImeView extends LinearLayout {
    private static final float CANDIDATE_BAR_HEIGHT_DP = 36f;
    private static final float CLIP_SUGGEST_HEIGHT_DP = 36f;
    private static final float INPUT_STRIP_HEIGHT_DP = 36f;
    private static final float COMPACT_CANDIDATE_HEIGHT_DP = 36f;
    private static final float SHORT_CANDIDATE_HEIGHT_DP = 36f;
    private static final float CANDIDATE_BACK_WIDTH_DP = 46f;
    private static final String[][] TRANSLATE_SOURCE_LANGUAGES = {
            {"auto", "自动"},
            {"zh-Hans", "简体中文"},
            {"zh-Hant", "繁體中文"},
            {"en", "English"},
            {"ko", "한국어"},
            {"ja", "日本語"},
            {"ru", "Русский"},
            {"fr", "Français"},
            {"de", "Deutsch"},
            {"es", "Español"}
    };

    private final float density;
    private final float scaledDensity;
    private UiPalette palette;
    private float heightScale = 1f;

    private final HorizontalScrollView toolbarScroll;
    private final LinearLayout toolbar;
    private final LinearLayout candidateBar;
    private final TextView composeText;
    private MorsePanelView morsePanel;
    private boolean morseChinese;
    private final HorizontalScrollView candidateScroll;
    private final LinearLayout candidateRow;
    private final FrameLayout candidateHolder;
    private final TextView emptyHint;
    private final TextView clipSuggestView;
    private final TextView candidateBack;
    private final FrameLayout inputStrip;
    private final LinearLayout inputActionBar;
    private final TextView inputPreview;
    private final UtilityKeyView[] topSlots = new UtilityKeyView[6];
    private final UtilityAction[] topSlotActions = {
            UtilityAction.EMOJI, UtilityAction.COPY, UtilityAction.PASTE,
            UtilityAction.FLOATING, UtilityAction.UNDO, UtilityAction.HIDE_KEYBOARD
    };
    private final FrameLayout content;
    private final EmojiPanelView emojiPanel;
    private final LinearLayout floatingHandle;
    private final TextView floatingDrag;
    private final TextView floatingMinus;
    private final TextView floatingPlus;
    private float floatingDragLastX;
    private float floatingDragLastY;
    private final KeyboardView keyboard;
    private final HandwritingView handwriting;
    private final SymbolPanelView symbolPanel;
    private final LinearLayout clipboardPanel;
    private ScrollView clipScroll;
    private LinearLayout clipList;
    private LinearLayout clipActionsRow;
    private TextView clipTitle;
    private TextView clipNote;
    private final LinearLayout utilityBar;
    private boolean floating;
    private int floatingScalePercent = 96;
    private boolean floatingBorderResizing;
    private boolean floatingBorderHorizontal;
    private boolean floatingBorderLeft;
    private float floatingResizeStartRawX;
    private float floatingResizeStartRawY;
    private float floatingResizeStartWidth;
    private float floatingResizeStartHeight;
    private int floatingResizeStartPercent;
    private final UtilityKeyView[] utilitySlots = new UtilityKeyView[4];
    private final UtilityAction[] slotActions = {
            UtilityAction.SWITCH_IME, UtilityAction.TRANSLATE,
            UtilityAction.SETTINGS, UtilityAction.CLIPBOARD
    };
    private final CursorPadView cursorPad;

    private final TextView langChip;
    private final TextView chip26;
    private final TextView chip9;
    private final TextView chipHand;
    private final TextView chipClipboard;
    private final TextView chipPaste;
    private final List<TextView> chips = new ArrayList<>();
    private final List<View> clipActionButtons = new ArrayList<>();
    private TextView clipSelectAll;
    private TextView clipClear;
    private TextView clipClose;
    private final LinearLayout translatePanel;
    private final VoicePanelView voicePanel;
    private TextView translateTitle;
    private TextView translateMetaView;
    private TextView translateSourceView;
    private TextView translateStatusView;
    private TextView translateResultView;
    private LinearLayout translateChipsRow;
    private final List<TextView> translateChips = new ArrayList<>();
    private LinearLayout translateSourceChipsRow;
    private final List<TextView> translateSourceChips = new ArrayList<>();
    private TextView translateReplaceButton;
    private TextView translateCopyButton;
    private TextView translateCloseButton;
    private TextView translateVoiceButton;
    private String translateTargetCode;
    private String translateSourceCode = "auto";
    private boolean translateRequestBusy;

    private InputCallbacks callback;
    private Page currentPage = Page.CN_QWERTY;
    private boolean currentEnglish = false;
    private List<Candidate> lastCandidates = Collections.emptyList();
    private boolean lastAssociation;
    private String lastComposing = "";
    private String lastHint = "";
    private int composeCaret = -1;
    private PinyinCorrection lastPinyinCorrection;
    private List<String> lastClipEntries = Collections.emptyList();
    private String clipSuggestionText = "";

    public ImeView(Context context, UiPalette palette) {
        super(context);
        this.palette = palette == null ? UiPalette.DARK : palette;
        density = getResources().getDisplayMetrics().density;
        scaledDensity = getResources().getDisplayMetrics().scaledDensity;
        setOrientation(VERTICAL);
        setWillNotDraw(false);

        // ---- top mode toolbar ----
        toolbarScroll = new HorizontalScrollView(context);
        toolbarScroll.setHorizontalScrollBarEnabled(false);
        toolbarScroll.setFillViewport(false);
        toolbarScroll.setBackgroundColor(this.palette.barBg);
        toolbarScroll.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, dp(34)));
        toolbar = new LinearLayout(context);
        toolbar.setOrientation(HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(dp(3), 0, dp(3), 0);
        toolbarScroll.addView(toolbar, new HorizontalScrollView.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
        // The top mode-chip bar was removed at the user's request; the
        // candidate strip is now the first visible row.

        langChip = makeChip("中/英");
        chip26 = makeChip("26");
        chip9 = makeChip("九");
        chipHand = makeChip("手写");
        chipClipboard = makeChip("剪贴板");
        chipPaste = makeChip("粘贴");

        // ---- candidate strip ----
        candidateBar = new LinearLayout(context);
        candidateBar.setOrientation(VERTICAL);
        candidateBar.setBackgroundColor(this.palette.candidateBg);
        candidateBar.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, dp(CANDIDATE_BAR_HEIGHT_DP)));
        candidateBar.setPadding(0, 0, 0, dp(5));
        composeText = new TextView(context);
        composeText.setTextColor(this.palette.accent);
        composeText.setTextSize(11.5f);
        composeText.setGravity(Gravity.CENTER_VERTICAL);
        composeText.setIncludeFontPadding(false);
        composeText.setPadding(dp(10), 0, dp(10), 0);
        composeText.setSingleLine(true);
        composeText.setClickable(true);
        composeText.setOnTouchListener((v, event) -> {
            int action = event.getActionMasked();
            if ((action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE
                    || action == MotionEvent.ACTION_UP)
                    && callback != null && !lastComposing.isEmpty()) {
                callback.onPinyinTap(compositionIndexAt(event.getX(), event.getY()));
            }
            return true;
        });
        candidateBar.addView(composeText, new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, dp(16)));
        candidateHolder = new FrameLayout(context);
        candidateHolder.setLayoutParams(new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, 0, 1f));
        candidateBar.addView(candidateHolder);
        candidateScroll = new HorizontalScrollView(context);
        candidateScroll.setHorizontalScrollBarEnabled(false);
        candidateScroll.setFillViewport(false);
        candidateRow = new LinearLayout(context);
        candidateRow.setOrientation(HORIZONTAL);
        candidateRow.setGravity(Gravity.CENTER_VERTICAL);
        candidateScroll.addView(candidateRow, new HorizontalScrollView.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
        candidateHolder.addView(candidateScroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        emptyHint = new TextView(context);
        emptyHint.setTextSize(12.5f);
        emptyHint.setTextColor(this.palette.subText);
        emptyHint.setGravity(Gravity.CENTER_VERTICAL);
        emptyHint.setPadding(dp(12), 0, dp(12), 0);
        emptyHint.setSingleLine(true);
        emptyHint.setEllipsize(TextUtils.TruncateAt.END);
        candidateHolder.addView(emptyHint, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        clipSuggestView = new TextView(context);
        clipSuggestView.setTextSize(12.5f);
        clipSuggestView.setTextColor(this.palette.text);
        clipSuggestView.setGravity(Gravity.CENTER_VERTICAL);
        clipSuggestView.setPadding(dp(12), 0, dp(12), 0);
        clipSuggestView.setSingleLine(true);
        clipSuggestView.setEllipsize(TextUtils.TruncateAt.END);
        clipSuggestView.setClickable(true);
        clipSuggestView.setVisibility(GONE);
        clipSuggestView.setOnClickListener(v -> {
            if (callback != null) callback.onPaste();
        });
        candidateHolder.addView(clipSuggestView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        candidateBack = new TextView(context);
        candidateBack.setText("返回");
        candidateBack.setTextSize(11.5f);
        candidateBack.setGravity(Gravity.CENTER);
        candidateBack.setClickable(true);
        candidateBack.setVisibility(GONE);
        candidateBack.setOnClickListener(v -> {
            if (callback != null) callback.onCandidateBack();
        });
        candidateHolder.addView(candidateBack, new FrameLayout.LayoutParams(
                dp(CANDIDATE_BACK_WIDTH_DP), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.END));

        // Floating mode gets a drag handle plus -/+ buttons for uniform scaling.
        // It is hidden while docked.
        floatingHandle = new LinearLayout(context);
        floatingHandle.setOrientation(HORIZONTAL);
        floatingHandle.setGravity(Gravity.CENTER_VERTICAL);
        floatingHandle.setPadding(dp(4), 0, dp(2), 0);
        floatingHandle.setVisibility(GONE);
        floatingDrag = new TextView(context);
        floatingDrag.setText("≡ 悬浮键盘 · 拖动/边框缩放");
        floatingDrag.setTextSize(10.5f);
        floatingDrag.setGravity(Gravity.CENTER_VERTICAL);
        floatingDrag.setSingleLine(true);
        floatingDrag.setEllipsize(TextUtils.TruncateAt.END);
        floatingDrag.setOnTouchListener((v, event) -> {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                floatingDragLastX = event.getRawX();
                floatingDragLastY = event.getRawY();
                return true;
            }
            if (action == MotionEvent.ACTION_MOVE) {
                float dx = event.getRawX() - floatingDragLastX;
                float dy = event.getRawY() - floatingDragLastY;
                floatingDragLastX = event.getRawX();
                floatingDragLastY = event.getRawY();
                if (callback != null) {
                    callback.onFloatingMove(Math.round(dx), Math.round(dy));
                }
                return true;
            }
            return action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL;
        });
        floatingMinus = makeFloatingScaleButton("−");
        floatingPlus = makeFloatingScaleButton("+");
        floatingMinus.setOnClickListener(v -> {
            if (callback != null) callback.onFloatingResize(-5);
        });
        floatingPlus.setOnClickListener(v -> {
            if (callback != null) callback.onFloatingResize(5);
        });
        floatingHandle.addView(floatingDrag, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        floatingHandle.addView(floatingMinus, new LinearLayout.LayoutParams(
                dp(42), ViewGroup.LayoutParams.MATCH_PARENT));
        floatingHandle.addView(floatingPlus, new LinearLayout.LayoutParams(
                dp(42), ViewGroup.LayoutParams.MATCH_PARENT));
        floatingHandle.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, dp(28)));
        addView(floatingHandle);
        addView(candidateBar);

        // ---- top function row, replaced by input preview while composing ----
        inputStrip = new FrameLayout(context);
        inputStrip.setBackgroundColor(this.palette.candidateBg);
        inputStrip.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, dp(INPUT_STRIP_HEIGHT_DP)));
        inputActionBar = new LinearLayout(context);
        inputActionBar.setOrientation(HORIZONTAL);
        inputActionBar.setGravity(Gravity.CENTER_VERTICAL);
        inputActionBar.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        for (int i = 0; i < topSlots.length; i++) {
            topSlots[i] = new UtilityKeyView(context);
            topSlots[i].setAction(topSlotActions[i]);
            topSlots[i].setPalette(this.palette);
            topSlots[i].setIconScale(0.8f);
            inputActionBar.addView(topSlots[i], new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        }
        inputStrip.addView(inputActionBar);
        inputPreview = new TextView(context);
        inputPreview.setTextColor(this.palette.accent);
        inputPreview.setTextSize(11.5f);
        inputPreview.setGravity(Gravity.CENTER_VERTICAL);
        inputPreview.setPadding(dp(12), 0, dp(12), 0);
        inputPreview.setSingleLine(true);
        inputPreview.setEllipsize(TextUtils.TruncateAt.END);
        inputPreview.setVisibility(GONE);
        inputStrip.addView(inputPreview, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        addView(inputStrip);
        morsePanel = new MorsePanelView(context, this.palette,
                candidate -> {
                    if (callback != null) callback.onCandidate(candidate);
                });
        morsePanel.setVisibility(GONE);
        addView(morsePanel, new LayoutParams(LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---- page area ----
        content = new FrameLayout(context);
        content.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        addView(content);

        keyboard = new KeyboardView(context);
        keyboard.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        keyboard.setPalette(this.palette);
        content.addView(keyboard);

        handwriting = new HandwritingView(context);
        handwriting.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        handwriting.setPalette(this.palette);
        handwriting.setVisibility(GONE);
        content.addView(handwriting);

        symbolPanel = new SymbolPanelView(context);
        symbolPanel.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        symbolPanel.setPalette(this.palette);
        symbolPanel.setVisibility(GONE);
        content.addView(symbolPanel);

        emojiPanel = new EmojiPanelView(context);
        emojiPanel.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        emojiPanel.setPalette(this.palette);
        emojiPanel.setVisibility(GONE);
        content.addView(emojiPanel);

        clipboardPanel = buildClipboardPanel(context);
        clipboardPanel.setVisibility(GONE);
        content.addView(clipboardPanel);
        translatePanel = buildTranslatePanel(context);
        translatePanel.setVisibility(GONE);
        content.addView(translatePanel);
        voicePanel = new VoicePanelView(context);
        voicePanel.setPalette(this.palette);
        voicePanel.setVisibility(GONE);
        content.addView(voicePanel);
        updateVoicePanelHeight();

        // ---- bottom utility bar: four configurable function slots around cursor pad ----
        utilityBar = new LinearLayout(context);
        utilityBar.setOrientation(HORIZONTAL);
        utilityBar.setGravity(Gravity.CENTER_VERTICAL);
        utilityBar.setPadding(dp(4), 0, dp(4), 0);
        utilityBar.setBackgroundColor(this.palette.utilityBarBg);
        utilityBar.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, dp(36)));
        for (int i = 0; i < utilitySlots.length; i++) {
            utilitySlots[i] = new UtilityKeyView(context);
            utilitySlots[i].setAction(slotActions[i]);
            utilitySlots[i].setPalette(this.palette);
        }
        utilityBar.addView(utilitySlots[0], new LinearLayout.LayoutParams(dp(48),
                ViewGroup.LayoutParams.MATCH_PARENT));
        utilityBar.addView(utilitySlots[1], new LinearLayout.LayoutParams(dp(48),
                ViewGroup.LayoutParams.MATCH_PARENT));
        cursorPad = new CursorPadView(context);
        cursorPad.setPalette(this.palette);
        utilityBar.addView(cursorPad, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        utilityBar.addView(utilitySlots[2], new LinearLayout.LayoutParams(dp(48),
                ViewGroup.LayoutParams.MATCH_PARENT));
        utilityBar.addView(utilitySlots[3], new LinearLayout.LayoutParams(dp(48),
                ViewGroup.LayoutParams.MATCH_PARENT));
        addView(utilityBar);

        applyHeight();
        setPalette(this.palette);
        updateCandidateBarVisibility();
    }

    public void setInputCallbacks(InputCallbacks callbacks) {
        this.callback = callbacks;
        keyboard.setInputCallbacks(callbacks);
        handwriting.setInputCallbacks(callbacks);
        symbolPanel.setInputCallbacks(callbacks);
        emojiPanel.setInputCallbacks(callbacks);
        langChip.setOnClickListener(v -> callbacks.onToggleLanguage());
        chip26.setOnClickListener(v -> callbacks.onOpenCnQwerty());
        chip9.setOnClickListener(v -> callbacks.onOpenCnT9());
        chipHand.setOnClickListener(v -> callbacks.onOpenHandwriting());
        chipClipboard.setOnClickListener(v -> callbacks.onOpenClipboard());
        chipPaste.setOnClickListener(v -> callbacks.onPaste());
        for (int i = 0; i < utilitySlots.length; i++) {
            final int slot = i;
            utilitySlots[i].setOnClickListener(
                    v -> dispatchUtilityAction(slotActions[slot]));
        }
        for (int i = 0; i < topSlots.length; i++) {
            final int slot = i;
            topSlots[i].setOnClickListener(
                    v -> dispatchUtilityAction(topSlotActions[slot]));
        }
        cursorPad.setOnMoveListener(direction -> {
            if (callbacks != null) callbacks.onCursorSlide(direction);
        });
        for (View v : clipActionButtons) {
            v.setOnClickListener(view -> {
                if (view == clipSelectAll) callbacks.onSelectAll();
                else if (view == clipClear) callbacks.onClipboardClear();
                else callbacks.onClipboardClose();
            });
        }
    }

    public void setPalette(UiPalette p) {
        if (p == null) return;
        palette = p;
        setBackgroundColor(floating ? Color.TRANSPARENT : p.keyboardBg);
        toolbarScroll.setBackgroundColor(p.barBg);
        candidateBar.setBackgroundColor(p.candidateBg);
        inputStrip.setBackgroundColor(p.candidateBg);
        inputPreview.setTextColor(p.accent);
        floatingHandle.setBackgroundColor(p.barBg);
        floatingDrag.setTextColor(p.subText);
        floatingMinus.setTextColor(p.subText);
        floatingPlus.setTextColor(p.subText);
        composeText.setTextColor(p.accent);
        emptyHint.setTextColor(p.subText);
        clipSuggestView.setTextColor(p.text);
        candidateBack.setTextColor(p.accent);
        clipboardPanel.setBackgroundColor(p.panelBg);
        clipTitle.setTextColor(p.text);
        clipNote.setTextColor(p.subText);
        utilityBar.setBackgroundColor(p.utilityBarBg);
        keyboard.setPalette(p);
        handwriting.setPalette(p);
        symbolPanel.setPalette(p);
        emojiPanel.setPalette(p);
        if (morsePanel != null) morsePanel.setPalette(p);
        for (UtilityKeyView key : utilitySlots) key.setPalette(p);
        for (UtilityKeyView key : topSlots) key.setPalette(p);
        cursorPad.setPalette(p);
        voicePanel.setPalette(p);
        applyActionButtonStyle();
        applyToolbarChipStyles();
        applyTranslateStyles();
        // Rebuild dynamic rows so every text color follows the palette.
        renderCandidates();
        renderClipboardEntries();
        invalidate();
    }

    public void setHeightScale(float scale) {
        if (scale < 0.5f) scale = 0.5f;
        if (scale > 2.0f) scale = 2.0f;
        if (Math.abs(scale - heightScale) < 0.0001f) return;
        heightScale = scale;
        applyHeight();
        renderCandidates();
        renderClipboardEntries();
    }

    /**
     * Show the last copied/available clipboard text as a one-tap suggestion in
     * the idle candidate strip. The host input is never overwritten implicitly.
     */
    public void setClipboardSuggestion(String text) {
        String value = text == null ? "" : text;
        if (value.equals(clipSuggestionText)) return;
        clipSuggestionText = value;
        renderCandidates();
        updateCandidateBarVisibility();
        updateInputStrip();
    }

    /** True while an idle paste suggestion is waiting to be shown. */
    public boolean hasClipboardSuggestion() {
        return clipSuggestionText != null && !clipSuggestionText.trim().isEmpty();
    }

    private TextView makeFloatingScaleButton(String text) {
        TextView v = new TextView(getContext());
        v.setText(text);
        v.setTextSize(16f);
        v.setGravity(Gravity.CENTER);
        v.setClickable(true);
        v.setFocusable(true);
        v.setContentDescription("+".equals(text) ? "放大悬浮键盘" : "缩小悬浮键盘");
        return v;
    }

    private void applyHeight() {
        toolbarScroll.getLayoutParams().height = dp(34f * heightScale);
        composeText.getLayoutParams().height = dp(16f * heightScale);
        inputStrip.getLayoutParams().height = dp(INPUT_STRIP_HEIGHT_DP * heightScale);
        candidateBar.setPadding(0, 0, 0, dp(5f * heightScale));
        if (morsePanel != null) morsePanel.setHeightScale(heightScale);
        ViewGroup.LayoutParams backLp = candidateBack.getLayoutParams();
        backLp.width = dp(CANDIDATE_BACK_WIDTH_DP * heightScale);
        candidateBack.setLayoutParams(backLp);
        floatingHandle.getLayoutParams().height = dp(28f * heightScale);
        floatingDrag.setTextSize(10.5f * heightScale);
        floatingMinus.setTextSize(18f * heightScale);
        floatingPlus.setTextSize(18f * heightScale);
        clipboardPanel.getLayoutParams().height = dp(240f * heightScale);
        translatePanel.getLayoutParams().height = dp(296f * heightScale);
        clipActionsRow.getLayoutParams().height = dp(36f * heightScale);
        utilityBar.getLayoutParams().height = dp(36f * heightScale);

        int slotWidth = dp(48f * heightScale);
        for (UtilityKeyView key : utilitySlots) {
            ViewGroup.LayoutParams lp = key.getLayoutParams();
            lp.width = slotWidth;
            key.setLayoutParams(lp);
        }

        for (TextView chip : chips) {
            chip.setTextSize(12.5f * heightScale);
            int vpad = Math.round(dp(3f) * heightScale);
            chip.setPadding(dp(7), vpad, dp(7), vpad);
        }
        emptyHint.setTextSize(12f * heightScale);
        composeText.setTextSize(11.5f * heightScale);
        candidateBack.setTextSize(11.5f * heightScale);
        inputPreview.setTextSize(11.5f * heightScale);
        clipSuggestView.setTextSize(12.5f * heightScale);
        clipTitle.setTextSize(15f * heightScale);
        clipNote.setTextSize(11f * heightScale);
        for (View v : clipActionButtons) {
            ((TextView) v).setTextSize(13f * heightScale);
        }
        for (TextView tv : new TextView[]{translateReplaceButton,
                translateCopyButton, translateCloseButton, translateVoiceButton}) {
            tv.setTextSize(13f * heightScale);
        }
        translateTitle.setTextSize(15f * heightScale);
        translateMetaView.setTextSize(10.5f * heightScale);
        translateSourceView.setTextSize(11f * heightScale);
        translateStatusView.setTextSize(11f * heightScale);
        translateResultView.setTextSize(14f * heightScale);
        applyTranslateChipStyles();
        keyboard.setHeightScale(heightScale);
        handwriting.setHeightScale(heightScale);
        symbolPanel.setHeightScale(heightScale);
        emojiPanel.setHeightScale(heightScale);
        for (UtilityKeyView key : utilitySlots) key.setHeightScale(heightScale);
        for (UtilityKeyView key : topSlots) key.setHeightScale(heightScale);
        cursorPad.setHeightScale(heightScale);
        voicePanel.setHeightScale(heightScale);
        updateVoicePanelHeight();
        updateCandidateBarVisibility();
        requestLayout();
        invalidate();
    }

    /**
     * Keep the voice overlay the same height as the keyboard. Without an
     * explicit height its default MATCH_PARENT measurement can take the full
     * IME window, pushing the host's input box off screen and hiding live text.
     */
    private void updateVoicePanelHeight() {
        if (voicePanel == null || keyboard == null) return;
        ViewGroup.LayoutParams lp = voicePanel.getLayoutParams();
        if (lp == null) {
            lp = new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT,
                    keyboard.desiredHeightPx());
        } else {
            lp.height = keyboard.desiredHeightPx();
        }
        voicePanel.setLayoutParams(lp);
    }

    public void setUtilitySlots(UtilityAction[] actions) {
        for (int i = 0; i < utilitySlots.length; i++) {
            if (actions != null && i < actions.length && actions[i] != null) {
                slotActions[i] = actions[i];
            }
            utilitySlots[i].setAction(slotActions[i]);
            utilitySlots[i].setVisibility(
                    slotActions[i] == UtilityAction.NONE ? GONE : VISIBLE);
        }
    }

    public void setTopUtilitySlots(UtilityAction[] actions) {
        for (int i = 0; i < topSlots.length; i++) {
            if (actions != null && i < actions.length && actions[i] != null) {
                topSlotActions[i] = actions[i];
            }
            topSlots[i].setAction(topSlotActions[i]);
            topSlots[i].setVisibility(
                    topSlotActions[i] == UtilityAction.NONE ? GONE : VISIBLE);
        }
    }

    public void setFloatingScalePercent(int percent) {
        floatingScalePercent = percent;
        if (floatingDrag != null) {
            floatingDrag.setText("≡ 悬浮键盘 " + percent + "% · 拖动/边框缩放");
        }
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (floating) {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    if (startFloatingBorderResize(ev)) return true;
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (floatingBorderResizing) {
                        updateFloatingBorderResize(ev);
                        return true;
                    }
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (floatingBorderResizing) {
                        floatingBorderResizing = false;
                        return true;
                    }
                    break;
                default:
                    break;
            }
        }
        return super.dispatchTouchEvent(ev);
    }

    private boolean startFloatingBorderResize(MotionEvent ev) {
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) return false;
        float x = ev.getX();
        float y = ev.getY();
        // The top strip belongs to the drag handle; the other three borders
        // resize the floating window while the service keeps its aspect ratio.
        if (y <= dp(28f * heightScale)) return false;
        float edge = dp(12f);
        boolean left = x <= edge;
        boolean right = x >= width - edge;
        boolean bottom = y >= height - edge;
        if (!left && !right && !bottom) return false;
        floatingBorderHorizontal = left || right;
        floatingBorderLeft = left;
        floatingResizeStartRawX = ev.getRawX();
        floatingResizeStartRawY = ev.getRawY();
        floatingResizeStartWidth = width;
        floatingResizeStartHeight = height;
        floatingResizeStartPercent = floatingScalePercent;
        floatingBorderResizing = true;
        return true;
    }

    private void updateFloatingBorderResize(MotionEvent ev) {
        float factor;
        if (floatingBorderHorizontal) {
            float dx = ev.getRawX() - floatingResizeStartRawX;
            float delta = floatingBorderLeft ? -dx : dx;
            float width = Math.max(1f, floatingResizeStartWidth + delta);
            factor = width / Math.max(1f, floatingResizeStartWidth);
        } else {
            float dy = ev.getRawY() - floatingResizeStartRawY;
            float height = Math.max(1f, floatingResizeStartHeight + dy);
            factor = height / Math.max(1f, floatingResizeStartHeight);
        }
        int percent = Math.round(floatingResizeStartPercent * factor);
        percent = Math.max(Prefs.MIN_FLOATING_SCALE,
                Math.min(Prefs.MAX_FLOATING_SCALE, percent));
        if (percent != floatingScalePercent && callback != null) {
            callback.onFloatingResizeTo(percent);
        }
    }

    public void setFloating(boolean on) {
        floating = on;
        floatingBorderResizing = false;
        floatingHandle.setVisibility(on ? VISIBLE : GONE);
        setPadding(0, 0, 0, 0);
        setBackgroundColor(on ? Color.TRANSPARENT : palette.keyboardBg);
        requestLayout();
        invalidate();
    }

    public boolean isFloating() {
        return floating;
    }

    private void dispatchUtilityAction(UtilityAction action) {
        if (callback == null || action == null) return;
        switch (action) {
            case SWITCH_IME:
                callback.onSwitchInputMode();
                break;
            case COPY:
                callback.onCopy();
                break;
            case PASTE:
                callback.onPaste();
                break;
            case CLIPBOARD:
                callback.onOpenClipboard();
                break;
            case HANDWRITING:
                callback.onOpenHandwriting();
                break;
            case CN_QWERTY:
                callback.onOpenCnQwerty();
                break;
            case CN_T9:
                callback.onOpenCnT9();
                break;
            case CN_FOURTEEN:
                callback.onOpenCnFourteen();
                break;
            case CN_WUBI:
                callback.onOpenCnWubi();
                break;
            case CN_CANGJIE:
                callback.onOpenCnCangjie();
                break;
            case CN_STROKE:
                callback.onOpenCnStroke();
                break;
            case CN_MORSE:
                callback.onOpenCnMorse();
                break;
            case EMOJI:
                callback.onOpenEmoji();
                break;
            case UNDO:
                if (callback != null) callback.onUndo();
                break;
            case FLOATING:
                if (callback != null) callback.onFloatingChanged(!floating);
                break;
            case NONE:
                break;
            case HIDE_KEYBOARD:
                callback.onHideKeyboard();
                break;
            case TRANSLATE:
                callback.onOpenTranslate();
                break;
            case SETTINGS:
                callback.onOpenSettings();
                break;
            default:
                break;
        }
    }

    private TextView makeChip(String label) {
        TextView tv = new TextView(getContext());
        tv.setText(label);
        tv.setTextColor(palette.chipText);
        tv.setTextSize(11f);
        tv.setGravity(Gravity.CENTER);
        tv.setSingleLine(true);
        tv.setPadding(dp(7), dp(3), dp(7), dp(3));
        tv.setBackground(roundRect(palette.chipBg, 0, 6f));
        tv.setClickable(true);
        tv.setFocusable(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = dp(2);
        lp.rightMargin = dp(2);
        tv.setLayoutParams(lp);
        toolbar.addView(tv);
        chips.add(tv);
        return tv;
    }


    private void applyToolbarChipStyles() {
        boolean chineseMode = !currentEnglish && (currentPage == Page.CN_QWERTY
                || currentPage == Page.T9 || currentPage == Page.FOURTEEN
                || currentPage == Page.WUBI || currentPage == Page.CANGJIE
                || currentPage == Page.STROKE || currentPage == Page.HANDWRITING);
        setChipActive(langChip, chineseMode);
        setChipActive(chip26, currentPage == Page.CN_QWERTY && !currentEnglish);
        setChipActive(chip9, currentPage == Page.T9 && !currentEnglish);
        setChipActive(chipHand, currentPage == Page.HANDWRITING && !currentEnglish);
        setChipActive(chipClipboard, currentPage == Page.CLIPBOARD);
        setChipActive(chipPaste, false);
    }

    private void setChipActive(TextView chip, boolean active) {
        chip.setBackground(roundRect(active ? palette.chipActiveBg : palette.chipBg, 0, 6f));
        chip.setTextColor(active ? palette.chipActiveText : palette.chipText);
    }

    private GradientDrawable roundRect(int fill, int stroke, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radiusDp));
        if ((stroke >>> 24) != 0) {
            d.setStroke(Math.max(1, Math.round(density)), stroke);
        }
        return d;
    }

    private int dp(float v) {
        return Math.round(v * density);
    }

    private LinearLayout buildClipboardPanel(Context context) {
        LinearLayout panel = new LinearLayout(context);
        panel.setOrientation(VERTICAL);
        panel.setBackgroundColor(palette.panelBg);
        panel.setPadding(dp(10), dp(8), dp(10), dp(8));
        panel.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(260)));

        clipTitle = new TextView(context);
        clipTitle.setText("剪贴板");
        clipTitle.setTextColor(palette.text);
        clipTitle.setTextSize(15f);
        clipTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        panel.addView(clipTitle);

        clipNote = new TextView(context);
        clipNote.setText("点一项即可粘贴；历史仅保存在本次会话中");
        clipNote.setTextColor(palette.subText);
        clipNote.setTextSize(11f);
        clipNote.setPadding(0, dp(2), 0, dp(4));
        panel.addView(clipNote);

        clipScroll = new ScrollView(context);
        clipScroll.setVerticalScrollBarEnabled(false);
        clipList = new LinearLayout(context);
        clipList.setOrientation(VERTICAL);
        clipScroll.addView(clipList, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        panel.addView(clipScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        clipActionsRow = new LinearLayout(context);
        clipActionsRow.setOrientation(HORIZONTAL);
        clipActionsRow.setGravity(Gravity.CENTER_VERTICAL);
        clipActionsRow.setPadding(0, dp(6), 0, 0);
        clipSelectAll = makeActionButton("全选");
        clipClear = makeActionButton("清空");
        clipClose = makeActionButton("关闭");
        clipActionButtons.add(clipSelectAll);
        clipActionButtons.add(clipClear);
        clipActionButtons.add(clipClose);
        clipActionsRow.addView(clipSelectAll, weightedAction());
        clipActionsRow.addView(clipClear, weightedAction());
        clipActionsRow.addView(clipClose, weightedAction());
        panel.addView(clipActionsRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(36)));
        return panel;
    }

    private LinearLayout buildTranslatePanel(Context context) {
        LinearLayout panel = new LinearLayout(context);
        panel.setOrientation(VERTICAL);
        panel.setBackgroundColor(palette.panelBg);
        panel.setPadding(dp(10), dp(8), dp(10), dp(8));
        panel.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(296)));

        LinearLayout header = new LinearLayout(context);
        header.setOrientation(HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        translateTitle = new TextView(context);
        translateTitle.setText("翻译");
        translateTitle.setTextColor(palette.text);
        translateTitle.setTextSize(15f);
        translateTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        header.addView(translateTitle, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        translateMetaView = new TextView(context);
        translateMetaView.setText("本机离线 · 模型按需下载");
        translateMetaView.setTextColor(palette.subText);
        translateMetaView.setTextSize(10.5f);
        translateMetaView.setGravity(Gravity.END);
        header.addView(translateMetaView);
        panel.addView(header);

        translateSourceView = new TextView(context);
        translateSourceView.setTextColor(palette.subText);
        translateSourceView.setTextSize(11f);
        translateSourceView.setMaxLines(2);
        translateSourceView.setEllipsize(TextUtils.TruncateAt.END);
        translateSourceView.setPadding(0, dp(3), 0, dp(4));
        translateSourceView.setText("翻译当前输入框；选中文字时只翻译选区。");
        panel.addView(translateSourceView);

        LinearLayout sourceArea = new LinearLayout(context);
        sourceArea.setOrientation(HORIZONTAL);
        sourceArea.setGravity(Gravity.CENTER_VERTICAL);
        TextView sourceLabel = new TextView(context);
        sourceLabel.setText("原文");
        sourceLabel.setTextColor(palette.subText);
        sourceLabel.setTextSize(11.5f);
        sourceLabel.setPadding(0, 0, dp(4), 0);
        sourceArea.addView(sourceLabel, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        translateSourceChipsRow = new LinearLayout(context);
        translateSourceChipsRow.setOrientation(VERTICAL);
        sourceArea.addView(translateSourceChipsRow, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        for (int start = 0; start < TRANSLATE_SOURCE_LANGUAGES.length; start += 5) {
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            int count = Math.min(5, TRANSLATE_SOURCE_LANGUAGES.length - start);
            for (int j = 0; j < count; j++) {
                final String code = TRANSLATE_SOURCE_LANGUAGES[start + j][0];
                TextView chip = new TextView(context);
                chip.setText(TRANSLATE_SOURCE_LANGUAGES[start + j][1]);
                chip.setTextColor(palette.chipText);
                chip.setTextSize(12.5f);
                chip.setGravity(Gravity.CENTER);
                chip.setSingleLine(true);
                chip.setPadding(dp(2), dp(2), dp(2), dp(2));
                chip.setClickable(true);
                chip.setBackground(roundRect(palette.chipBg, 0, 6f));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lp.leftMargin = dp(2);
                lp.rightMargin = dp(2);
                chip.setLayoutParams(lp);
                chip.setOnClickListener(v -> {
                    if (translateRequestBusy) return;
                    translateSourceCode = code;
                    translateTargetCode = null;
                    applyTranslateChipStyles();
                    applyTranslateSourceChipStyles();
                    translateResultView.setText("");
                    translateStatusView.setText("已选择原文语言；点一种目标语言开始离线翻译");
                    translateRequestBusy = false;
                    setTranslateButtonEnabled(translateReplaceButton, false);
                    setTranslateButtonEnabled(translateCopyButton, false);
                    if (callback != null) callback.onTranslateSource(code);
                });
                row.addView(chip);
                translateSourceChips.add(chip);
            }
            for (int j = count; j < 5; j++) {
                row.addView(new View(context), new LinearLayout.LayoutParams(
                        0, 1, 1f));
            }
            translateSourceChipsRow.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        panel.addView(sourceArea, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout targetArea = new LinearLayout(context);
        targetArea.setOrientation(HORIZONTAL);
        targetArea.setGravity(Gravity.CENTER_VERTICAL);
        TextView targetLabel = new TextView(context);
        targetLabel.setText("译文");
        targetLabel.setTextColor(palette.subText);
        targetLabel.setTextSize(11.5f);
        targetLabel.setPadding(0, 0, dp(4), 0);
        targetArea.addView(targetLabel, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        translateChipsRow = new LinearLayout(context);
        translateChipsRow.setOrientation(VERTICAL);
        targetArea.addView(translateChipsRow, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        for (int start = 0; start < TranslateClient.LANGUAGES.length; start += 5) {
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            int count = Math.min(5, TranslateClient.LANGUAGES.length - start);
            for (int j = 0; j < count; j++) {
                final String code = TranslateClient.LANGUAGES[start + j][0];
                TextView chip = new TextView(context);
                chip.setText(TranslateClient.LANGUAGES[start + j][1]);
                chip.setTextColor(palette.chipText);
                chip.setTextSize(12.5f);
                chip.setGravity(Gravity.CENTER);
                chip.setSingleLine(true);
                chip.setPadding(dp(2), dp(2), dp(2), dp(2));
                chip.setClickable(true);
                chip.setBackground(roundRect(palette.chipBg, 0, 6f));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lp.leftMargin = dp(2);
                lp.rightMargin = dp(2);
                chip.setLayoutParams(lp);
                chip.setOnClickListener(v -> {
                    if (translateRequestBusy) return;
                    translateTargetCode = code;
                    applyTranslateChipStyles();
                    if (callback != null) callback.onTranslateTarget(code);
                });
                row.addView(chip);
                translateChips.add(chip);
            }
            for (int j = count; j < 5; j++) {
                row.addView(new View(context), new LinearLayout.LayoutParams(
                        0, 1, 1f));
            }
            translateChipsRow.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        panel.addView(targetArea, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        translateStatusView = new TextView(context);
        translateStatusView.setText("点一种目标语言开始离线翻译（首次需下载模型）");
        translateStatusView.setTextColor(palette.subText);
        translateStatusView.setTextSize(11f);
        translateStatusView.setPadding(0, dp(4), 0, dp(2));
        panel.addView(translateStatusView);

        translateVoiceButton = makeActionButton("语音输入（按住）");
        translateVoiceButton.setContentDescription("按住语音输入");
        translateVoiceButton.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    v.setPressed(true);
                    if (callback != null) callback.onTranslateVoiceStart();
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.setPressed(false);
                    if (callback != null) callback.onTranslateVoiceEnd();
                    return true;
                default:
                    return true;
            }
        });
        LinearLayout.LayoutParams voiceLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(30));
        voiceLp.topMargin = dp(3);
        voiceLp.bottomMargin = dp(3);
        panel.addView(translateVoiceButton, voiceLp);

        ScrollView resultScroll = new ScrollView(context);
        resultScroll.setVerticalScrollBarEnabled(false);
        translateResultView = new TextView(context);
        translateResultView.setTextColor(palette.text);
        translateResultView.setTextSize(14f);
        translateResultView.setTextIsSelectable(true);
        resultScroll.addView(translateResultView, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        panel.addView(resultScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout actions = new LinearLayout(context);
        actions.setOrientation(HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        actions.setPadding(0, dp(6), 0, 0);
        translateReplaceButton = makeActionButton("替换输入框");
        translateCopyButton = makeActionButton("复制译文");
        translateCloseButton = makeActionButton("返回输入");
        actions.addView(translateReplaceButton, weightedAction());
        actions.addView(translateCopyButton, weightedAction());
        actions.addView(translateCloseButton, weightedAction());
        translateReplaceButton.setOnClickListener(v -> {
            if (callback != null) callback.onTranslateReplace();
        });
        translateCopyButton.setOnClickListener(v -> {
            if (callback != null) callback.onTranslateCopy();
        });
        translateCloseButton.setOnClickListener(v -> {
            if (callback != null) callback.onTranslateClose();
        });
        panel.addView(actions, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(36)));
        setTranslateButtonEnabled(translateReplaceButton, false);
        setTranslateButtonEnabled(translateCopyButton, false);
        return panel;
    }

    private void setTranslateButtonEnabled(TextView button, boolean enabled) {
        if (button == null) return;
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : 0.45f);
    }

    private void applyTranslateChipStyles() {
        for (int i = 0; i < translateChips.size(); i++) {
            TextView chip = translateChips.get(i);
            String code = TranslateClient.LANGUAGES[i][0];
            boolean active = code.equals(translateTargetCode);
            chip.setBackground(roundRect(active ? palette.chipActiveBg : palette.chipBg, 0, 6f));
            chip.setTextColor(active ? palette.chipActiveText : palette.chipText);
            chip.setTextSize(12.5f * heightScale);
        }
    }

    private void applyTranslateSourceChipStyles() {
        for (int i = 0; i < translateSourceChips.size(); i++) {
            TextView chip = translateSourceChips.get(i);
            String code = TRANSLATE_SOURCE_LANGUAGES[i][0];
            boolean active = code.equals(translateSourceCode);
            chip.setBackground(roundRect(active ? palette.chipActiveBg : palette.chipBg, 0, 6f));
            chip.setTextColor(active ? palette.chipActiveText : palette.chipText);
            chip.setTextSize(11f * heightScale);
        }
    }

    private void applyTranslateStyles() {
        if (translatePanel == null) return;
        translatePanel.setBackgroundColor(palette.panelBg);
        translateTitle.setTextColor(palette.text);
        translateMetaView.setTextColor(palette.subText);
        translateSourceView.setTextColor(palette.subText);
        translateStatusView.setTextColor(palette.subText);
        translateResultView.setTextColor(palette.text);
        for (TextView button : new TextView[]{translateReplaceButton,
                translateCopyButton, translateCloseButton, translateVoiceButton}) {
            button.setBackground(roundRect(palette.buttonBg, palette.buttonStroke, 7f));
            button.setTextColor(palette.buttonText);
        }
        applyTranslateChipStyles();
        applyTranslateSourceChipStyles();
    }

    public void setTranslateSource(String source, String scopeLabel, boolean selectionScope) {
        translateRequestBusy = false;
        translateTargetCode = null;
        translateSourceCode = "auto";
        applyTranslateChipStyles();
        applyTranslateSourceChipStyles();
        translateResultView.setText("");
        translateStatusView.setText("点一种目标语言开始离线翻译（首次需下载模型）");
        translateReplaceButton.setText(selectionScope ? "替换选中文字" : "替换输入框");
        setTranslateButtonEnabled(translateReplaceButton, false);
        setTranslateButtonEnabled(translateCopyButton, false);
        String src = source == null ? "" : source;
        if (src.trim().isEmpty()) {
            translateSourceView.setText("输入框没有文字。\n请先点「返回输入」，在输入框里打字或粘贴（也可选中一段文字），再打开翻译。");
            return;
        }
        String preview = src;
        if (preview.length() > 260) preview = preview.substring(0, 260) + "…";
        translateSourceView.setText(scopeLabel + " · " + src.length() + " 字\n" + preview);
    }

    public void setTranslateBusy(String targetLabel) {
        translateRequestBusy = true;
        translateStatusView.setText("正在翻译成 " + targetLabel + "…");
        translateResultView.setText("");
        setTranslateButtonEnabled(translateReplaceButton, false);
        setTranslateButtonEnabled(translateCopyButton, false);
    }

    public void setTranslateResult(String text, String targetLabel) {
        translateRequestBusy = false;
        String result = text == null ? "" : text;
        translateResultView.setText(result);
        translateStatusView.setText("已翻译为 " + targetLabel + " · 点下方按钮可替换或复制");
        setTranslateButtonEnabled(translateReplaceButton, !result.isEmpty());
        setTranslateButtonEnabled(translateCopyButton, !result.isEmpty());
    }

    public void setTranslateError(String message) {
        translateRequestBusy = false;
        translateStatusView.setText(message == null ? "翻译失败" : message);
        translateResultView.setText("");
        setTranslateButtonEnabled(translateReplaceButton, false);
        setTranslateButtonEnabled(translateCopyButton, false);
    }

    public void setTranslateVoicePartial(String text) {
        translateRequestBusy = false;
        translateResultView.setText("");
        setTranslateButtonEnabled(translateReplaceButton, false);
        setTranslateButtonEnabled(translateCopyButton, false);
        String value = text == null ? "" : text;
        String preview = value;
        if (preview.length() > 260) preview = preview.substring(0, 260) + "…";
        translateSourceView.setText(preview.isEmpty() ? "语音输入 · 正在听…"
                : "语音输入 · " + preview);
        translateStatusView.setText("正在听…");
    }

    /** Replace translation source with a finished voice result; keep target selection. */
    public void setTranslateVoiceSource(String source) {
        translateRequestBusy = false;
        translateSourceCode = "auto";
        applyTranslateSourceChipStyles();
        translateResultView.setText("");
        translateStatusView.setText("语音输入已就绪，点一种目标语言开始离线翻译");
        translateReplaceButton.setText("替换输入框");
        setTranslateButtonEnabled(translateReplaceButton, false);
        setTranslateButtonEnabled(translateCopyButton, false);
        String src = source == null ? "" : source;
        String preview = src;
        if (preview.length() > 260) preview = preview.substring(0, 260) + "…";
        translateSourceView.setText("语音输入 · " + src.length() + " 字\n" + preview);
    }

    public void setTranslateVoiceStatus(String message) {
        translateStatusView.setText(message == null ? "" : message);
    }

    public void showVoicePanel() {
        updateVoicePanelHeight();
        voicePanel.setPlainState();
        voicePanel.setVisibility(VISIBLE);
        // The voice panel is a full-page mode; hide the candidate strip so
        // the normal "26键全拼：输入拼音后点候选字" hint does not peek out
        // above it. It is restored when the panel closes.
        updateCandidateBarVisibility();
        updateInputStrip();
    }

    public void hideVoicePanel() {
        voicePanel.setVisibility(GONE);
        voicePanel.setPlainState();
        updateCandidateBarVisibility();
        updateInputStrip();
    }

    private void updateCandidateBarVisibility() {
        if (candidateBar == null) return;
        if (currentPage == Page.MORSE) {
            boolean hiddenForVoice = voicePanel.getVisibility() == VISIBLE;
            boolean showClip = shouldShowClipSuggestion();
            if (hiddenForVoice) {
                setCandidateBarHeight(0);
                candidateBar.setVisibility(GONE);
                if (morsePanel != null) morsePanel.setVisibility(GONE);
                return;
            }
            if (showClip) {
                setCandidateBarHeight(dp(CANDIDATE_BAR_HEIGHT_DP * heightScale));
                candidateBar.setVisibility(VISIBLE);
                if (morsePanel != null) morsePanel.setVisibility(GONE);
                return;
            }
            setCandidateBarHeight(0);
            candidateBar.setVisibility(GONE);
            // Idle Morse shows the top function keys, just like other modes.
            // The prediction panel only takes the strip while dots/dashes (or
            // candidates for them) are present; once a candidate is committed
            // and the composition is empty, the function row returns.
            boolean morseActive = !lastComposing.isEmpty() || !lastCandidates.isEmpty();
            if (morsePanel != null) {
                morsePanel.setVisibility(morseActive ? VISIBLE : GONE);
            }
            return;
        }
        if (morsePanel != null) morsePanel.setVisibility(GONE);
        // Symbol page normally hides the strip, but show it when an @ email
        // suffix list is waiting there.
        boolean hiddenForPage = (currentPage == Page.SYMBOL && lastCandidates.isEmpty())
                || currentPage == Page.TRANSLATE || currentPage == Page.EMOJI;
        boolean hiddenForVoice = voicePanel.getVisibility() == VISIBLE;
        // No pinyin/composition and no candidate means there is nothing to
        // show in the strip; keep the familiar behavior of hiding it when idle.
        boolean composing = !lastComposing.isEmpty();
        boolean idle = !composing && lastCandidates.isEmpty();
        boolean showClipSuggestion = shouldShowClipSuggestion();
        // On the handwriting page the candidate strip takes over the top
        // function row while ink candidates are showing, like 26-key pinyin.
        // When there are no candidates the function row is shown at the top.
        boolean stableHandwritingStrip = currentPage == Page.HANDWRITING;
        if (hiddenForPage || hiddenForVoice) {
            setCandidateBarHeight(0);
            candidateBar.setVisibility(GONE);
        } else if (stableHandwritingStrip) {
            if (!lastCandidates.isEmpty() || showClipSuggestion) {
                setCandidateBarHeight(dp(INPUT_STRIP_HEIGHT_DP * heightScale));
                candidateBar.setVisibility(VISIBLE);
            } else {
                setCandidateBarHeight(0);
                candidateBar.setVisibility(GONE);
            }
        } else {
            boolean visible = !idle || showClipSuggestion;
            int target = visible
                    ? dp((composing ? (hideComposeRow()
                            ? SHORT_CANDIDATE_HEIGHT_DP
                            : (currentPage == Page.WUBI || currentPage == Page.CANGJIE
                            || currentPage == Page.STROKE)
                            ? CANDIDATE_BAR_HEIGHT_DP
                            : COMPACT_CANDIDATE_HEIGHT_DP)
                            : showClipSuggestion ? CLIP_SUGGEST_HEIGHT_DP
                            : CANDIDATE_BAR_HEIGHT_DP) * heightScale)
                    : 0;
            // No height animation: changing the IME window height while
            // animating made the host input box stutter. The strip still
            // appears only while typing and lets the host reserve its height
            // normally so app text fields are not covered.
            setCandidateBarHeight(target);
            candidateBar.setVisibility(visible ? VISIBLE : GONE);
        }
    }

    private void setCandidateBarHeight(int heightPx) {
        ViewGroup.LayoutParams lp = candidateBar.getLayoutParams();
        if (lp == null) return;
        if (lp.height != heightPx) {
            lp.height = heightPx;
            candidateBar.setLayoutParams(lp);
        }
    }

    public void setVoiceAction(int action) {
        voicePanel.setSelectedAction(action);
    }

    public int voiceActionAt(float x, float y) {
        return voicePanel.actionAt(x, y);
    }

    private LinearLayout.LayoutParams weightedAction() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        lp.leftMargin = dp(3);
        lp.rightMargin = dp(3);
        return lp;
    }

    private TextView makeActionButton(String label) {
        TextView tv = new TextView(getContext());
        tv.setText(label);
        tv.setTextColor(palette.buttonText);
        tv.setTextSize(13f);
        tv.setGravity(Gravity.CENTER);
        tv.setSingleLine(true);
        tv.setBackground(roundRect(palette.buttonBg, palette.buttonStroke, 7f));
        tv.setClickable(true);
        return tv;
    }

    private void applyActionButtonStyle() {
        for (View v : clipActionButtons) {
            TextView tv = (TextView) v;
            tv.setBackground(roundRect(palette.buttonBg, palette.buttonStroke, 7f));
            tv.setTextColor(palette.buttonText);
        }
    }

    public void setMode(Page page, boolean english, ChineseLayout cnLayout,
                        int shiftState, int symbolPage) {
        currentPage = page;
        currentEnglish = english;
        boolean isSymbol = page == Page.SYMBOL;
        boolean isEmoji = page == Page.EMOJI;
        boolean isTranslate = page == Page.TRANSLATE;
        toolbarScroll.setVisibility(GONE);
        updateCandidateBarVisibility();
        boolean showKeyboard = page == Page.EN_QWERTY || page == Page.CN_QWERTY
                || page == Page.T9 || page == Page.FOURTEEN
                || page == Page.WUBI || page == Page.CANGJIE
                || page == Page.STROKE || page == Page.MORSE
                || page == Page.NUMBER;
        keyboard.setVisibility(showKeyboard ? VISIBLE : GONE);
        handwriting.setVisibility(page == Page.HANDWRITING ? VISIBLE : GONE);
        symbolPanel.setVisibility(isSymbol ? VISIBLE : GONE);
        emojiPanel.setVisibility(isEmoji ? VISIBLE : GONE);
        clipboardPanel.setVisibility(page == Page.CLIPBOARD ? VISIBLE : GONE);
        translatePanel.setVisibility(isTranslate ? VISIBLE : GONE);
        if (showKeyboard) {
            keyboard.setMorseChinese(morseChinese);
            keyboard.setKeyboard(page, english, shiftState, symbolPage);
        }
        updateVoicePanelHeight();
        applyToolbarChipStyles();
        updateInputStrip();
    }

    public void setCandidates(List<Candidate> candidates, String composing, String hint) {
        setCandidates(candidates, composing, hint, false);
    }

    public void setMorseChinese(boolean chinese) {
        morseChinese = chinese;
        if (keyboard != null) keyboard.setMorseChinese(chinese);
        if (morsePanel != null && currentPage == Page.MORSE) {
            morsePanel.setState(lastCandidates, lastComposing, lastHint, morseChinese);
        }
    }

    public void setCandidates(List<Candidate> candidates, String composing, String hint,
                              boolean association) {
        lastCandidates = candidates == null
                ? Collections.emptyList() : new ArrayList<>(candidates);
        lastComposing = composing == null ? "" : composing;
        lastHint = hint == null ? "" : hint;
        lastAssociation = association;
        renderCandidates();
        updateCandidateBarVisibility();
        updateInputStrip();
    }

    private void setCandidateBackVisible(boolean visible) {
        if (candidateBack == null) return;
        candidateBack.setVisibility(visible ? VISIBLE : GONE);
        int target = visible ? dp(CANDIDATE_BACK_WIDTH_DP * heightScale) : 0;
        ViewGroup.LayoutParams lp = candidateScroll.getLayoutParams();
        if (lp instanceof FrameLayout.LayoutParams) {
            FrameLayout.LayoutParams flp = (FrameLayout.LayoutParams) lp;
            if (flp.rightMargin != target) {
                flp.rightMargin = target;
                candidateScroll.setLayoutParams(flp);
            }
        }
        ViewGroup.LayoutParams hintLp = emptyHint.getLayoutParams();
        if (hintLp instanceof FrameLayout.LayoutParams) {
            FrameLayout.LayoutParams hlp = (FrameLayout.LayoutParams) hintLp;
            if (hlp.rightMargin != target) {
                hlp.rightMargin = target;
                emptyHint.setLayoutParams(hlp);
            }
        }
    }

    private void updateInputStrip() {
        if (inputPreview == null || inputActionBar == null) return;
        if (voicePanel.getVisibility() == VISIBLE) {
            // Voice input keeps the top function strip visible; the voice
            // panel itself occupies the keyboard area below it.
            inputPreview.setText("");
            inputPreview.setVisibility(GONE);
            inputActionBar.setVisibility(VISIBLE);
            inputStrip.setVisibility(VISIBLE);
            return;
        }
        // The candidate bar's top pinyin row is the preview. While composing
        // (or while a paste suggestion is showing) the function row is hidden,
        // so there is no duplicate pinyin preview row below it.
        if (shouldShowClipSuggestion() || !lastComposing.isEmpty()
                || !lastCandidates.isEmpty()) {
            inputPreview.setText("");
            inputPreview.setVisibility(GONE);
            inputActionBar.setVisibility(GONE);
            inputStrip.setVisibility(GONE);
            return;
        }
        inputStrip.setVisibility(VISIBLE);
        inputPreview.setText("");
        inputPreview.setVisibility(GONE);
        inputActionBar.setVisibility(VISIBLE);
    }

    /** Pinyin candidate strips show readings over each candidate and no encoded
     *  text row; association strips likewise have no pinyin to display. */
    private boolean hideComposeRow() {
        return currentPage == Page.CN_QWERTY || currentPage == Page.T9
                || currentPage == Page.FOURTEEN || currentPage == Page.EN_QWERTY
                || lastAssociation;
    }

    /** Strip tone marks and spaces so different tones of the same reading still match. */
    private static String tonelessReading(String reading) {
        if (reading == null || reading.isEmpty()) return "";
        String nfd = Normalizer.normalize(reading, Normalizer.Form.NFD);
        StringBuilder out = new StringBuilder(nfd.length());
        for (int i = 0; i < nfd.length(); i++) {
            char c = nfd.charAt(i);
            if (Character.getType(c) == Character.NON_SPACING_MARK) continue;
            if (Character.isWhitespace(c)) continue;
            out.append(Character.toLowerCase(c));
        }
        return out.toString();
    }

    private void renderCandidates() {
        if (currentPage == Page.MORSE && !shouldShowClipSuggestion()) {
            if (morsePanel != null) {
                morsePanel.setState(lastCandidates, lastComposing, lastHint, morseChinese);
            }
            return;
        }
        candidateRow.removeAllViews();
        boolean compact = !lastComposing.isEmpty();
        candidateBar.setPadding(0, 0, 0, dp((compact ? 2f : 5f) * heightScale));
        setCandidateBackVisible(shouldShowClipSuggestion()
                || (lastAssociation && !lastCandidates.isEmpty()));
        candidateBar.setOrientation(VERTICAL);
        boolean wubiCompact = compact && (currentPage == Page.WUBI
                || currentPage == Page.CANGJIE || currentPage == Page.STROKE);
        composeText.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp((compact ? (wubiCompact ? 14f : 16f) : 16f) * heightScale)));
        composeText.setTextSize((compact ? (wubiCompact ? 10.5f : 11f) : 11.5f)
                * heightScale);
        candidateHolder.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        renderComposeText();
        composeText.setVisibility(lastComposing.isEmpty() || hideComposeRow()
                ? GONE : VISIBLE);
        if (shouldShowClipSuggestion()) {
            candidateScroll.setVisibility(GONE);
            emptyHint.setVisibility(GONE);
            clipSuggestView.setVisibility(VISIBLE);
            clipSuggestView.setPadding(dp(12), 0,
                    dp(12f + CANDIDATE_BACK_WIDTH_DP * heightScale), 0);
            String preview = clipSuggestionText.replace('\n', ' ').replace('\r', ' ');
            if (preview.length() > 120) preview = preview.substring(0, 120) + "…";
            clipSuggestView.setText("剪贴板：" + preview);
            return;
        }
        clipSuggestView.setVisibility(GONE);
        if (!lastCandidates.isEmpty()) {
            candidateScroll.setVisibility(VISIBLE);
            emptyHint.setVisibility(GONE);
            String firstReading = lastCandidates.get(0).reading;
            if (firstReading == null) firstReading = "";
            String firstBaseReading = tonelessReading(firstReading);
            for (int i = 0; i < lastCandidates.size(); i++) {
                final Candidate candidate = lastCandidates.get(i);
                LinearLayout item = new LinearLayout(getContext());
                item.setOrientation(LinearLayout.VERTICAL);
                item.setGravity(Gravity.CENTER);
                item.setClickable(true);
                item.setPadding(dp(6), 0, dp(6), 0);
                item.setOnClickListener(v -> {
                    if (callback != null) callback.onCandidate(candidate);
                });
                String reading = candidate.reading == null ? "" : candidate.reading;
                if (!reading.isEmpty()) {
                    TextView readingView = new TextView(getContext());
                    readingView.setText(reading);
                    readingView.setTextSize((compact ? 8f : 8.5f) * heightScale);
                    readingView.setTextColor(palette.subText);
                    readingView.setGravity(Gravity.CENTER);
                    readingView.setSingleLine(true);
                    readingView.setEllipsize(TextUtils.TruncateAt.END);
                    readingView.setIncludeFontPadding(false);
                    if (!firstBaseReading.isEmpty()
                            && firstBaseReading.equals(tonelessReading(reading))) {
                        readingView.setTypeface(Typeface.create(
                                "sans-serif", Typeface.BOLD));
                        readingView.setTextColor(palette.text);
                        readingView.setTextSize((compact ? 8.4f : 8.8f) * heightScale);
                    }
                    item.addView(readingView, new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT));
                }
                TextView tv = new TextView(getContext());
                tv.setText(candidate.text);
                tv.setTextSize((compact ? (isHan(candidate.text) ? 15f : 13.5f)
                        : (isHan(candidate.text) ? 16.5f : 15f)) * heightScale);
                tv.setTextColor(i == 0 ? palette.accent : palette.text);
                if (i == 0) tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                tv.setGravity(Gravity.CENTER);
                tv.setSingleLine(true);
                tv.setEllipsize(TextUtils.TruncateAt.END);
                tv.setIncludeFontPadding(false);
                if (currentPage == Page.EN_QWERTY && !lastComposing.isEmpty()) {
                    String typed = lastComposing;
                    int match = 0;
                    int max = Math.min(typed.length(), candidate.text.length());
                    while (match < max
                            && Character.toLowerCase(typed.charAt(match))
                            == Character.toLowerCase(candidate.text.charAt(match))) {
                        match++;
                    }
                    SpannableString styled = new SpannableString(candidate.text);
                    if (match > 0) {
                        styled.setSpan(new StyleSpan(Typeface.BOLD), 0, match,
                                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    }
                    if (match < candidate.text.length()) {
                        styled.setSpan(new ForegroundColorSpan(palette.accent),
                                match, candidate.text.length(),
                                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    }
                    tv.setText(styled);
                    tv.setTextColor(palette.text);
                }
                item.addView(tv, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                candidateRow.addView(item, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
            }
            candidateScroll.scrollTo(0, 0);
        } else {
            candidateScroll.setVisibility(GONE);
            emptyHint.setVisibility(VISIBLE);
            String text = lastHint;
            emptyHint.setText(text);
            emptyHint.setTextColor(palette.subText);
        }
    }

    public void setCompositionCaret(int caret) {
        composeCaret = caret;
        renderComposeText();
    }

    private void renderComposeText() {
        String text = lastComposing == null ? "" : lastComposing;
        boolean validCaret = composeCaret >= 0 && composeCaret <= text.length();
        String display = validCaret
                ? text.substring(0, composeCaret) + "|" + text.substring(composeCaret)
                : text;
        SpannableString styled = new SpannableString(display);
        if (validCaret) {
            styled.setSpan(new ForegroundColorSpan(palette.text), composeCaret, composeCaret + 1,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            styled.setSpan(new StyleSpan(Typeface.BOLD), composeCaret, composeCaret + 1,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            styled.setSpan(new RelativeSizeSpan(1.12f), composeCaret, composeCaret + 1,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        PinyinCorrection corr = lastPinyinCorrection;
        if (corr != null && text.equals(corr.typed)) {
            int start = Math.max(0, Math.min(corr.markStart, text.length()));
            int end = Math.max(start, Math.min(corr.markEnd, text.length()));
            if (end > start) {
                if (validCaret && composeCaret > start && composeCaret < end) {
                    applyCorrectionSpan(styled, start, composeCaret);
                    applyCorrectionSpan(styled, composeCaret + 1, end + 1);
                } else {
                    int shiftStart = validCaret && composeCaret <= start ? 1 : 0;
                    int shiftEnd = validCaret && composeCaret < end ? 1 : 0;
                    applyCorrectionSpan(styled, start + shiftStart, end + shiftEnd);
                }
            }
        }
        composeText.setText(styled);
    }

    private boolean shouldShowClipSuggestion() {
        if (clipSuggestionText == null || clipSuggestionText.trim().isEmpty()) return false;
        if (!lastComposing.isEmpty() || !lastCandidates.isEmpty()) return false;
        return currentPage == Page.CN_QWERTY || currentPage == Page.T9
                || currentPage == Page.FOURTEEN || currentPage == Page.WUBI
                || currentPage == Page.CANGJIE || currentPage == Page.STROKE
                || currentPage == Page.MORSE
                || currentPage == Page.HANDWRITING
                || currentPage == Page.EN_QWERTY;
    }

    private void applyCorrectionSpan(SpannableString styled, int start, int end) {
        if (end <= start) return;
        styled.setSpan(new UnderlineSpan(), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        styled.setSpan(new ForegroundColorSpan(palette.statusBad), start, end,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    public void setPinyinCorrection(PinyinCorrection correction) {
        lastPinyinCorrection = correction;
        renderComposeText();
    }

    /** Translate a touch on the pinyin row into an offset in lastComposing. */
    private int compositionIndexAt(float x, float y) {
        int len = lastComposing.length();
        int index = len;
        Layout layout = composeText.getLayout();
        if (layout != null) {
            int line = layout.getLineForVertical((int) y);
            if (x > layout.getLineRight(line)) {
                index = len + (composeCaret >= 0 && composeCaret <= len ? 1 : 0);
            } else {
                index = layout.getOffsetForHorizontal(line, x);
            }
        }
        if (composeCaret >= 0 && composeCaret <= len && index > composeCaret) {
            index--;
        }
        if (index < 0) index = 0;
        if (index > len) index = len;
        return index;
    }

    private static boolean isHan(String s) {
        for (int i = 0; i < s.length(); i++) {
            Character.UnicodeBlock block = Character.UnicodeBlock.of(s.charAt(i));
            if (block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS
                    || block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A) {
                return true;
            }
        }
        return false;
    }

    public void setClipboardEntries(List<String> entries) {
        lastClipEntries = entries == null ? Collections.emptyList() : new ArrayList<>(entries);
        renderClipboardEntries();
    }

    private void renderClipboardEntries() {
        clipList.removeAllViews();
        if (lastClipEntries.isEmpty()) {
            TextView empty = new TextView(getContext());
            empty.setText("暂无可粘贴的文字");
            empty.setTextColor(palette.subText);
            empty.setTextSize(13f * heightScale);
            empty.setPadding(dp(4), dp(12), dp(4), dp(12));
            clipList.addView(empty);
            return;
        }
        for (final String entry : lastClipEntries) {
            TextView tv = new TextView(getContext());
            tv.setText(entry);
            tv.setTextColor(palette.text);
            tv.setTextSize(14f * heightScale);
            tv.setMaxLines(2);
            tv.setEllipsize(TextUtils.TruncateAt.END);
            tv.setPadding(dp(10), dp(8), dp(10), dp(8));
            tv.setBackground(roundRect(palette.entryBg, palette.entryStroke, 7f));
            tv.setOnClickListener(v -> {
                if (callback != null) callback.onClipboardItem(entry);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(5);
            clipList.addView(tv, lp);
        }
    }

    public void clearHandwriting() {
        handwriting.clearInk();
    }

    public boolean isHandwritingEmpty() {
        return handwriting.isEmpty();
    }

    public void setEnterLabel(String label) {
        keyboard.setEnterLabel(label);
    }

}
