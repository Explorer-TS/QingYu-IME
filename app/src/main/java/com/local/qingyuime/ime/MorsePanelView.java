package com.local.qingyuime.ime;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.StyleSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.local.qingyuime.UiPalette;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Multi-line prediction panel for the Morse input mode.
 *
 * English: each candidate shows the predicted word and its Morse code below.
 * Chinese: the candidate row shows text + pinyin (matching pinyin in bold),
 * followed by the selected pinyin and that character's Morse code. The raw
 * dot/dash input row is intentionally not shown. Both modes use the same
 * 36dp total panel height.
 */
public final class MorsePanelView extends LinearLayout {
    public interface Listener {
        void onMorseCandidate(Candidate candidate);
    }

    private static final float EN_CANDIDATE_HEIGHT_DP = 26f;
    private static final float EN_DETAIL_HEIGHT_DP = 10f;
    // Both modes use the same 36dp total panel height as the standard
    // candidate strip: Chinese = 18 + 9 + 9, English = 26 + 10.
    private static final float CN_CANDIDATE_HEIGHT_DP = 18f;
    private static final float CN_DETAIL_HEIGHT_DP = 9f;

    private UiPalette palette;
    private final Listener listener;
    private final HorizontalScrollView candidateScroll;
    private final LinearLayout candidateRow;
    private final TextView emptyHint;
    private final TextView pinyinLine;
    private final TextView morseLine;
    private final TextView rawLine;
    private float heightScale = 1f;
    private boolean chinese;
    private List<Candidate> candidates = Collections.emptyList();
    private String raw = "";
    private String hint = "";

    public MorsePanelView(Context context, UiPalette palette, Listener listener) {
        super(context);
        this.palette = palette == null ? UiPalette.DARK : palette;
        this.listener = listener;
        setOrientation(VERTICAL);
        setBackgroundColor(this.palette.candidateBg);
        setPadding(0, 0, 0, 0);

        candidateScroll = new HorizontalScrollView(context);
        candidateScroll.setHorizontalScrollBarEnabled(false);
        candidateScroll.setFillViewport(false);
        candidateRow = new LinearLayout(context);
        candidateRow.setOrientation(HORIZONTAL);
        candidateRow.setGravity(Gravity.CENTER_VERTICAL);
        candidateScroll.addView(candidateRow, new HorizontalScrollView.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
        addView(candidateScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(EN_CANDIDATE_HEIGHT_DP)));

        emptyHint = new TextView(context);
        emptyHint.setTextColor(this.palette.subText);
        emptyHint.setTextSize(12.5f);
        emptyHint.setGravity(Gravity.CENTER_VERTICAL);
        emptyHint.setPadding(dp(10), 0, dp(10), 0);
        emptyHint.setSingleLine(true);
        emptyHint.setEllipsize(TextUtils.TruncateAt.END);
        emptyHint.setIncludeFontPadding(false);
        emptyHint.setVisibility(GONE);
        addView(emptyHint, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(EN_CANDIDATE_HEIGHT_DP)));

        pinyinLine = makeDetailLine();
        morseLine = makeDetailLine();
        rawLine = makeDetailLine();
        addView(pinyinLine, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(EN_DETAIL_HEIGHT_DP)));
        addView(morseLine, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(EN_DETAIL_HEIGHT_DP)));
        addView(rawLine, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(EN_DETAIL_HEIGHT_DP)));
        setState(Collections.emptyList(), "", "", false);
    }

    private TextView makeDetailLine() {
        TextView tv = new TextView(getContext());
        tv.setTextColor(palette.subText);
        tv.setTextSize(10.5f);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setIncludeFontPadding(false);
        tv.setPadding(dp(10), 0, dp(10), 0);
        tv.setVisibility(GONE);
        return tv;
    }

    public void setPalette(UiPalette p) {
        if (p == null) return;
        palette = p;
        setBackgroundColor(p.candidateBg);
        emptyHint.setTextColor(p.subText);
        pinyinLine.setTextColor(p.subText);
        morseLine.setTextColor(p.subText);
        rawLine.setTextColor(p.subText);
        render();
    }

    public void setHeightScale(float scale) {
        if (scale < 0.5f) scale = 0.5f;
        if (scale > 2f) scale = 2f;
        if (Math.abs(scale - heightScale) < 0.0001f) return;
        heightScale = scale;
        render();
    }

    private void updateRowHeights() {
        float candidateDp = chinese ? CN_CANDIDATE_HEIGHT_DP : EN_CANDIDATE_HEIGHT_DP;
        float detailDp = chinese ? CN_DETAIL_HEIGHT_DP : EN_DETAIL_HEIGHT_DP;
        int candidateHeight = dp(candidateDp * heightScale);
        int detailHeight = dp(detailDp * heightScale);
        candidateScroll.getLayoutParams().height = candidateHeight;
        emptyHint.getLayoutParams().height = candidateHeight;
        pinyinLine.getLayoutParams().height = detailHeight;
        morseLine.getLayoutParams().height = detailHeight;
        rawLine.getLayoutParams().height = detailHeight;
        candidateScroll.requestLayout();
        emptyHint.requestLayout();
        pinyinLine.requestLayout();
        morseLine.requestLayout();
        rawLine.requestLayout();
        requestLayout();
    }

    public void setState(List<Candidate> candidates, String raw, String hint, boolean chinese) {
        this.candidates = candidates == null
                ? Collections.emptyList() : new ArrayList<>(candidates);
        this.raw = raw == null ? "" : raw;
        this.hint = hint == null ? "" : hint;
        this.chinese = chinese;
        render();
    }

    private void render() {
        updateRowHeights();
        emptyHint.setTextSize((chinese ? 9f : 12.5f) * heightScale);
        float detailSp = (chinese ? 7.5f : 8f) * heightScale;
        pinyinLine.setTextSize(detailSp);
        morseLine.setTextSize(detailSp);
        rawLine.setTextSize(detailSp);
        candidateRow.removeAllViews();
        if (candidates.isEmpty()) {
            candidateScroll.setVisibility(GONE);
            emptyHint.setVisibility(VISIBLE);
            emptyHint.setText(hint);
        } else {
            candidateScroll.setVisibility(VISIBLE);
            emptyHint.setVisibility(GONE);
            String firstReading = candidates.get(0).reading;
            String firstBase = firstReading == null ? "" : stripReading(firstReading);
            for (int i = 0; i < candidates.size(); i++) {
                final Candidate candidate = candidates.get(i);
                LinearLayout item = new LinearLayout(getContext());
                item.setOrientation(VERTICAL);
                item.setGravity(Gravity.CENTER);
                item.setClickable(true);
                item.setPadding(dp(5), 0, dp(5), 0);
                item.setOnClickListener(v -> {
                    if (listener != null) listener.onMorseCandidate(candidate);
                });
                if (chinese) {
                    item.setOrientation(HORIZONTAL);
                    item.setPadding(dp(4), 0, dp(4), 0);
                    TextView tv = new TextView(getContext());
                    tv.setText(candidate.text);
                    tv.setTextSize(13f * heightScale);
                    tv.setTextColor(i == 0 ? palette.accent : palette.text);
                    if (i == 0) {
                        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                    }
                    tv.setGravity(Gravity.CENTER);
                    tv.setSingleLine(true);
                    tv.setEllipsize(TextUtils.TruncateAt.END);
                    tv.setIncludeFontPadding(false);
                    tv.setMaxWidth(Math.round(dp(140f * heightScale)));
                    item.addView(tv, new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT));
                    String reading = candidate.reading == null ? "" : candidate.reading;
                    if (!reading.isEmpty()) {
                        TextView readingView = new TextView(getContext());
                        readingView.setText(reading);
                        readingView.setTextSize(8f * heightScale);
                        readingView.setTextColor(palette.subText);
                        if (!firstBase.isEmpty()
                                && firstBase.equals(stripReading(reading))) {
                            readingView.setTypeface(Typeface.create(
                                    "sans-serif", Typeface.BOLD));
                            readingView.setTextColor(palette.text);
                        }
                        readingView.setGravity(Gravity.CENTER);
                        readingView.setSingleLine(true);
                        readingView.setEllipsize(TextUtils.TruncateAt.END);
                        readingView.setIncludeFontPadding(false);
                        readingView.setPadding(dp(2), 0, 0, 0);
                        readingView.setMaxWidth(Math.round(dp(130f * heightScale)));
                        item.addView(readingView, new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT));
                    }
                } else {
                    TextView tv = new TextView(getContext());
                    tv.setText(candidate.text);
                    tv.setTextSize(13f * heightScale);
                    tv.setTextColor(i == 0 ? palette.accent : palette.text);
                    if (i == 0) {
                        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                    }
                    tv.setGravity(Gravity.CENTER);
                    tv.setSingleLine(true);
                    tv.setEllipsize(TextUtils.TruncateAt.END);
                    tv.setIncludeFontPadding(false);
                    tv.setMaxWidth(Math.round(dp(220f * heightScale)));
                    item.addView(tv, new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT));
                    TextView code = new TextView(getContext());
                    code.setText(MorseEngine.display(candidate.morse));
                    code.setTextSize(7.5f * heightScale);
                    code.setTextColor(palette.subText);
                    code.setGravity(Gravity.CENTER);
                    code.setSingleLine(true);
                    code.setEllipsize(TextUtils.TruncateAt.END);
                    code.setIncludeFontPadding(false);
                    code.setMaxWidth(Math.round(dp(220f * heightScale)));
                    item.addView(code, new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT));
                }
                candidateRow.addView(item, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
            }
            candidateScroll.scrollTo(0, 0);
        }

        Candidate first = candidates.isEmpty() ? null : candidates.get(0);
        if (chinese) {
            String py = first == null ? ""
                    : (first.pinyin == null || first.pinyin.isEmpty()
                    ? stripReading(first.reading) : first.pinyin);
            SpannableStringBuilder pinyinText = new SpannableStringBuilder("拼音  ");
            if (py.isEmpty()) {
                pinyinText.append("—");
            } else {
                int start = pinyinText.length();
                pinyinText.append(py);
                pinyinText.setSpan(new StyleSpan(Typeface.BOLD), start,
                        pinyinText.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            pinyinLine.setText(pinyinText);
            pinyinLine.setVisibility(VISIBLE);
            String code = first == null ? "" : MorseEngine.display(first.morse);
            morseLine.setText("摩斯  " + (code.isEmpty() ? "—" : code));
            morseLine.setVisibility(VISIBLE);
            rawLine.setVisibility(GONE);
        } else {
            pinyinLine.setVisibility(GONE);
            morseLine.setVisibility(GONE);
            rawLine.setText("输入  " + MorseEngine.display(raw));
            rawLine.setVisibility(VISIBLE);
        }
        requestLayout();
    }

    private static String stripReading(String reading) {
        if (reading == null) return "";
        String nfd = java.text.Normalizer.normalize(reading, java.text.Normalizer.Form.NFD);
        StringBuilder out = new StringBuilder(nfd.length());
        for (int i = 0; i < nfd.length(); i++) {
            char c = nfd.charAt(i);
            if (Character.getType(c) == Character.NON_SPACING_MARK) continue;
            if (Character.isWhitespace(c)) continue;
            out.append(Character.toLowerCase(c));
        }
        return out.toString();
    }

    private int dp(float value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                getResources().getDisplayMetrics()));
    }
}
