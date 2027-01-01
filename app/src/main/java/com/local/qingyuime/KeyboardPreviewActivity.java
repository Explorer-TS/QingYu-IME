package com.local.qingyuime;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import com.local.qingyuime.ime.ChineseLayout;
import com.local.qingyuime.ime.ImeView;
import com.local.qingyuime.ime.Page;
import com.local.qingyuime.ime.ShiftStateMachine;

/** A live height preview for the keyboard size setting. */
public final class KeyboardPreviewActivity extends Activity {
    private UiPalette p;
    private TextView percentView;
    private ImeView preview;
    private boolean previewLandscape;

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        final boolean dark = Prefs.isDark(this);
        setTheme(dark ? R.style.MohaiThemeDark : R.style.MohaiThemeLight);
        p = UiPalette.of(dark);
        super.onCreate(savedInstanceState);
        Window window = getWindow();
        window.setStatusBarColor(p.windowBg);
        window.setNavigationBarColor(p.windowBg);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            int flags = window.getDecorView().getSystemUiVisibility();
            if (!p.dark) flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            window.getDecorView().setSystemUiVisibility(flags);
        }
        window.setBackgroundDrawable(new ColorDrawable(p.windowBg));
        buildUi();
    }

    private void buildUi() {
        previewLandscape = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        final LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(p.windowBg);

        ScrollView topScroll = new ScrollView(this);
        topScroll.setFillViewport(false);
        topScroll.setVerticalScrollBarEnabled(false);
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.VERTICAL);
        top.setPadding(dp(20), dp(22), dp(20), dp(10));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("键盘高度预览");
        title.setTextSize(28f);
        title.setTextColor(p.text);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        header.addView(title, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button close = new Button(this);
        close.setText("完成");
        close.setAllCaps(false);
        close.setTextSize(13f);
        close.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        close.setTextColor(p.primaryButtonText);
        close.setBackground(rounded(p.primaryButtonBg, 0, 10f));
        close.setMinWidth(0);
        close.setMinimumWidth(0);
        close.setMinHeight(0);
        close.setMinimumHeight(0);
        close.setPadding(0, 0, 0, 0);
        close.setStateListAnimator(null);
        close.setOnClickListener(v -> finish());
        header.addView(close, new LinearLayout.LayoutParams(dp(72), dp(38)));
        top.addView(header);

        TextView note = new TextView(this);
        note.setText("竖屏与横屏分别保存，拖动滑块即时预览。");
        note.setTextSize(13f);
        note.setTextColor(p.subText);
        note.setLineSpacing(dp(1), 1.18f);
        note.setPadding(0, dp(8), 0, dp(16));
        top.addView(note);

        LinearLayout orientationCard = new LinearLayout(this);
        orientationCard.setOrientation(LinearLayout.HORIZONTAL);
        orientationCard.setGravity(Gravity.CENTER_VERTICAL);
        orientationCard.setBackground(rounded(p.cardBg, p.cardStroke, 14f));
        orientationCard.setPadding(dp(16), dp(10), dp(12), dp(10));
        orientationCard.setMinimumHeight(dp(58));
        TextView orientationLabel = new TextView(this);
        orientationLabel.setText("预览方向");
        orientationLabel.setTextSize(14.5f);
        orientationLabel.setTextColor(p.text);
        orientationCard.addView(orientationLabel, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout segment = new LinearLayout(this);
        segment.setOrientation(LinearLayout.HORIZONTAL);
        segment.setBackground(rounded(p.chipBg, 0, 10f));
        segment.setPadding(dp(3), dp(3), dp(3), dp(3));
        Button portraitButton = orientationButton("竖屏", !previewLandscape,
                () -> requestPreviewOrientation(false));
        Button landscapeButton = orientationButton("横屏", previewLandscape,
                () -> requestPreviewOrientation(true));
        segment.addView(portraitButton, new LinearLayout.LayoutParams(dp(60), dp(36)));
        LinearLayout.LayoutParams landscapeLp = new LinearLayout.LayoutParams(dp(60), dp(36));
        landscapeLp.leftMargin = dp(3);
        segment.addView(landscapeButton, landscapeLp);
        orientationCard.addView(segment);
        top.addView(orientationCard, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout heightCard = new LinearLayout(this);
        heightCard.setOrientation(LinearLayout.VERTICAL);
        heightCard.setBackground(rounded(p.cardBg, p.cardStroke, 14f));
        heightCard.setPadding(dp(16), dp(14), dp(16), dp(8));

        LinearLayout valueRow = new LinearLayout(this);
        valueRow.setOrientation(LinearLayout.HORIZONTAL);
        valueRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView label = new TextView(this);
        label.setText(previewLandscape ? "横屏键盘高度" : "竖屏键盘高度");
        label.setTextSize(14.5f);
        label.setTextColor(p.text);
        valueRow.addView(label, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        percentView = new TextView(this);
        percentView.setTextSize(14f);
        percentView.setTextColor(p.accent);
        percentView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        valueRow.addView(percentView);
        heightCard.addView(valueRow);

        final SeekBar seek = new SeekBar(this);
        seek.setMax((Prefs.maxHeight(previewLandscape) - Prefs.minHeight(previewLandscape))
                / Prefs.HEIGHT_STEP);
        seek.setProgress((Prefs.getHeightPercent(this, previewLandscape)
                - Prefs.minHeight(previewLandscape))
                / Prefs.HEIGHT_STEP);
        seek.setProgressTintList(ColorStateList.valueOf(p.accent));
        seek.setThumbTintList(ColorStateList.valueOf(p.accent));
        seek.setProgressBackgroundTintList(ColorStateList.valueOf(p.divider));
        seek.setContentDescription(previewLandscape ? "横屏键盘高度" : "竖屏键盘高度");
        seek.setPadding(0, dp(4), 0, 0);
        heightCard.addView(seek, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout.LayoutParams heightLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        heightLp.topMargin = dp(12);
        top.addView(heightCard, heightLp);

        topScroll.addView(top, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(topScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        TextView previewLabel = new TextView(this);
        previewLabel.setText("实际键盘大小预览");
        previewLabel.setTextSize(12f);
        previewLabel.setTextColor(p.hintText);
        previewLabel.setGravity(Gravity.CENTER);
        previewLabel.setPadding(0, dp(10), 0, dp(6));
        root.addView(previewLabel);

        preview = new ImeView(this, p);
        preview.setMode(Page.CN_QWERTY, false, ChineseLayout.QWERTY, ShiftStateMachine.OFF, 0);
        root.addView(preview, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int percent = Prefs.minHeight(previewLandscape)
                        + progress * Prefs.HEIGHT_STEP;
                percentView.setText(percent + "%");
                Prefs.setHeightPercent(KeyboardPreviewActivity.this, percent, previewLandscape);
                if (preview != null) {
                    preview.setHeightScale(
                            Prefs.heightScaleForPercent(percent, previewLandscape));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        final int initial = Prefs.getHeightPercent(this, previewLandscape);
        percentView.setText(initial + "%");
        preview.setHeightScale(Prefs.heightScaleForPercent(initial, previewLandscape));
        setContentView(root);
    }

    private Button orientationButton(String text, boolean selected, Runnable action) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextSize(12.5f);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setPadding(0, 0, 0, 0);
        button.setGravity(Gravity.CENTER);
        button.setTextColor(selected ? p.primaryButtonText : p.chipText);
        button.setBackground(rounded(selected ? p.primaryButtonBg : 0x00000000, 0, 8f));
        button.setStateListAnimator(null);
        button.setOnClickListener(v -> action.run());
        return button;
    }

    private void requestPreviewOrientation(boolean landscape) {
        int target = landscape ? ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                : ActivityInfo.SCREEN_ORIENTATION_PORTRAIT;
        if (getRequestedOrientation() != target) {
            setRequestedOrientation(target);
        }
    }

    private android.graphics.drawable.GradientDrawable rounded(int fill, int stroke,
                                                                float radiusDp) {
        android.graphics.drawable.GradientDrawable g =
                new android.graphics.drawable.GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        if (stroke != 0) g.setStroke(dp(1), stroke);
        return g;
    }
}
