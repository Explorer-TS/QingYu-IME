package com.local.qingyuime;

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.local.qingyuime.ime.ChineseLayout;
import com.local.qingyuime.model.ModelCatalog;
import com.local.qingyuime.model.ModelDownloadManager;
import com.local.qingyuime.model.ModelStore;
import com.local.qingyuime.model.OfflineModel;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * First-run guide. It only asks two things: which optional voice/translation
 * models to download, and which input modes to enable/order. Everything can be
 * changed later in Settings.
 */
public final class OnboardingActivity extends Activity {
    private UiPalette p;
    private int step = 1;
    private final Set<String> selectedModels = new HashSet<>();
    private final List<OfflineModel> modelList = new ArrayList<>();
    private final List<ChineseLayout> modeOrder = new ArrayList<>();
    private final Set<ChineseLayout> enabledModes = new HashSet<>();
    private TextView downloadSummary;
    private CheckBox xasrBaseCheck;
    private CheckBox tinyAsrBaseCheck;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        final boolean dark = Prefs.isDark(this);
        setTheme(dark ? R.style.MohaiThemeDark : R.style.MohaiThemeLight);
        p = UiPalette.of(dark);
        super.onCreate(savedInstanceState);
        applySystemBars();
        getWindow().setBackgroundDrawable(new ColorDrawable(p.windowBg));

        List<ChineseLayout> saved = Prefs.getInputModeOrder(this);
        modeOrder.addAll(saved);
        for (ChineseLayout mode : Prefs.INPUT_MODES) {
            if (!modeOrder.contains(mode)) modeOrder.add(mode);
        }
        enabledModes.addAll(saved);
        buildModelList();

        int resumed = savedInstanceState == null ? 1
                : savedInstanceState.getInt("step", 1);
        step = resumed == 2 ? 2 : 1;
        if (step == 1) showStep1(); else showStep2();
    }

    private void buildModelList() {
        modelList.clear();
        OfflineModel base = ModelCatalog.voiceBase();
        if (base != null) modelList.add(base);
        OfflineModel tiny = ModelCatalog.tinyAsrBase();
        if (tiny != null) modelList.add(tiny);
        OfflineModel sense = ModelCatalog.voiceMedium();
        if (sense != null) modelList.add(sense);
        for (OfflineModel model : ModelCatalog.voiceModels()) {
            if (model.id.startsWith("vosk-small-")
                    || model.id.startsWith("vosk-medium-")
                    || model.id.startsWith("vosk-large-")) {
                modelList.add(model);
            }
        }
        for (OfflineModel model : ModelCatalog.translationModels()) {
            if (model.kind == OfflineModel.Kind.TRANSLATION && !model.bundled) {
                modelList.add(model);
            }
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("step", step);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (step == 2) {
            showStep1();
        } else {
            finish();
        }
    }

    private void applySystemBars() {
        Window window = getWindow();
        window.setStatusBarColor(p.windowBg);
        window.setNavigationBarColor(p.windowBg);
        View decor = window.getDecorView();
        int flags = decor.getSystemUiVisibility();
        if (p.dark) {
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
        } else {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
        }
        decor.setSystemUiVisibility(flags);
    }

    private void showStep1() {
        step = 1;
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(p.windowBg);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(20), dp(18), dp(28));
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        addTitle(root, "欢迎使用墨海输入法", "1 / 2 · 选择要下载的模型");
        addNote(root, "不下载也能离线打字；之后可补下载。");

        addSection(root, "语音基础包（推荐）");
        addSectionHint(root, "X-ASR 与 TinyASR 二选一；勾选后设为默认引擎，也可跳过。");
        LinearLayout voiceBaseCard = groupCard();
        xasrBaseCheck = addVoiceBaseRow(voiceBaseCard, ModelCatalog.voiceBase(),
                Prefs.VOICE_ENGINE_XASR);
        tinyAsrBaseCheck = addVoiceBaseRow(voiceBaseCard, ModelCatalog.tinyAsrBase(),
                Prefs.VOICE_ENGINE_TINYASR);
        if (voiceBaseCard.getChildCount() > 0) {
            root.addView(voiceBaseCard, cardParams());
        }

        addSection(root, "语音识别模型（可选）");
        LinearLayout senseCard = groupCard();
        addModelRow(senseCard, ModelCatalog.voiceMedium());
        if (senseCard.getChildCount() > 0) {
            root.addView(senseCard, cardParams());
        }

        addSubsection(root, "Vosk 小模型（按语言选择）");
        LinearLayout smallCard = groupCard();
        for (OfflineModel model : modelList) {
            if (model.id.startsWith("vosk-small-")) addModelRow(smallCard, model);
        }
        if (smallCard.getChildCount() > 0) {
            root.addView(smallCard, cardParams());
        }

        addSubsection(root, "Vosk 中模型（俄/法/德/西）");
        LinearLayout mediumCard = groupCard();
        for (OfflineModel model : modelList) {
            if (model.id.startsWith("vosk-medium-")) addModelRow(mediumCard, model);
        }
        if (mediumCard.getChildCount() > 0) {
            root.addView(mediumCard, cardParams());
        }

        addSubsection(root, "Vosk 大模型（按需下载）");
        LinearLayout largeCard = groupCard();
        for (OfflineModel model : modelList) {
            if (model.id.startsWith("vosk-large-")) addModelRow(largeCard, model);
        }
        if (largeCard.getChildCount() > 0) {
            root.addView(largeCard, cardParams());
        }

        addSection(root, "翻译模型（可选）");
        LinearLayout translationCard = groupCard();
        for (OfflineModel model : modelList) {
            if (model.kind == OfflineModel.Kind.TRANSLATION) {
                addModelRow(translationCard, model);
            }
        }
        if (translationCard.getChildCount() > 0) {
            root.addView(translationCard, cardParams());
        }

        downloadSummary = new TextView(this);
        downloadSummary.setTextColor(p.accent);
        downloadSummary.setTextSize(13f);
        downloadSummary.setPadding(0, dp(12), 0, dp(4));
        root.addView(downloadSummary);
        updateDownloadSummary();

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button next = makeButton("下一步", true);
        next.setOnClickListener(v -> showStep2());
        actions.addView(next, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams actionsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actionsLp.topMargin = dp(16);
        root.addView(actions, actionsLp);
        setContentView(scroll);
    }

    private void showStep2() {
        step = 2;
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(p.windowBg);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(20), dp(18), dp(28));
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        addTitle(root, "欢迎使用墨海输入法", "2 / 2 · 选择要用的输入法");
        addNote(root, "勾选启用，↑↓ 调整顺序，至少保留一个；之后可在设置中修改。");

        addSection(root, "输入法");
        final LinearLayout modeList = groupCard();
        final Runnable[] render = new Runnable[1];
        render[0] = () -> {
            modeList.removeAllViews();
            for (int i = 0; i < modeOrder.size(); i++) {
                final int position = i;
                final ChineseLayout mode = modeOrder.get(i);
                if (i > 0) addDivider(modeList);
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setMinimumHeight(dp(48));
                row.setPadding(dp(2), dp(2), dp(2), dp(2));
                CheckBox check = new CheckBox(this);
                check.setText(Prefs.inputModeLabel(mode));
                check.setTextColor(p.text);
                check.setTextSize(14.5f);
                check.setChecked(enabledModes.contains(mode));
                check.setOnCheckedChangeListener((buttonView, isChecked) -> {
                    if (isChecked) enabledModes.add(mode);
                    else enabledModes.remove(mode);
                });
                row.addView(check, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                Button up = makeSmallArrow("↑");
                up.setContentDescription("上移");
                up.setEnabled(position > 0);
                up.setOnClickListener(v -> {
                    if (position > 0) {
                        java.util.Collections.swap(modeOrder, position, position - 1);
                        render[0].run();
                    }
                });
                row.addView(up, new LinearLayout.LayoutParams(dp(40), dp(36)));
                Button down = makeSmallArrow("↓");
                down.setContentDescription("下移");
                down.setEnabled(position < modeOrder.size() - 1);
                down.setOnClickListener(v -> {
                    if (position < modeOrder.size() - 1) {
                        java.util.Collections.swap(modeOrder, position, position + 1);
                        render[0].run();
                    }
                });
                LinearLayout.LayoutParams downLp = new LinearLayout.LayoutParams(dp(40), dp(36));
                downLp.leftMargin = dp(4);
                row.addView(down, downLp);
                makeRowClickable(row, check);
                modeList.addView(row, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
            }
        };
        render[0].run();
        root.addView(modeList, cardParams());

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button back = makeButton("上一步", false);
        back.setOnClickListener(v -> showStep1());
        LinearLayout.LayoutParams backLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        backLp.rightMargin = dp(8);
        actions.addView(back, backLp);
        Button finish = makeButton("完成", true);
        finish.setOnClickListener(v -> finishOnboarding());
        actions.addView(finish, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams actionsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actionsLp.topMargin = dp(16);
        root.addView(actions, actionsLp);
        setContentView(scroll);
    }

    private void finishOnboarding() {
        List<ChineseLayout> save = new ArrayList<>();
        for (ChineseLayout mode : modeOrder) {
            if (enabledModes.contains(mode)) save.add(mode);
        }
        if (save.isEmpty()) {
            Toast.makeText(this, "至少保留一个输入法", Toast.LENGTH_SHORT).show();
            return;
        }
        StringBuilder raw = new StringBuilder();
        for (ChineseLayout mode : save) {
            if (raw.length() > 0) raw.append('\n');
            raw.append(mode.name());
        }
        Prefs.setInputModeOrder(this, raw.toString());
        Prefs.setOnboardingShown(this, true);
        Prefs.setVoicePackPromptShown(this, true);
        if (xasrBaseCheck != null && xasrBaseCheck.isChecked()) {
            Prefs.setVoiceEngine(this, Prefs.VOICE_ENGINE_XASR);
        } else if (tinyAsrBaseCheck != null && tinyAsrBaseCheck.isChecked()) {
            Prefs.setVoiceEngine(this, Prefs.VOICE_ENGINE_TINYASR);
        }

        int started = 0;
        ModelDownloadManager manager = ModelDownloadManager.get(this);
        for (OfflineModel model : modelList) {
            if (!selectedModels.contains(model.id)) continue;
            if (ModelStore.isInstalled(this, model)) continue;
            manager.download(model);
            started++;
        }
        if (started > 0) {
            Toast.makeText(this,
                    "已开始下载 " + started + " 个模型，可在「语音与翻译模型」查看进度",
                    Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this,
                    "未选择下载；以后可在「语音与翻译模型」里下载",
                    Toast.LENGTH_LONG).show();
        }
        finish();
    }

    private void addTitle(LinearLayout root, String titleText, String stepText) {
        TextView title = new TextView(this);
        title.setText(titleText);
        title.setTextColor(p.text);
        title.setTextSize(25f);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setLineSpacing(dp(1), 1.06f);
        title.setPadding(0, 0, 0, dp(6));
        root.addView(title);
        TextView step = new TextView(this);
        step.setText(stepText);
        step.setTextColor(p.accent);
        step.setTextSize(13f);
        step.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        step.setPadding(0, 0, 0, dp(14));
        root.addView(step);
    }

    private void addNote(LinearLayout root, String text) {
        TextView note = new TextView(this);
        note.setText(text);
        note.setTextColor(p.subText);
        note.setTextSize(12.5f);
        note.setLineSpacing(dp(2), 1.16f);
        note.setPadding(0, 0, 0, dp(8));
        root.addView(note);
    }

    private void addSection(LinearLayout root, String text) {
        TextView section = new TextView(this);
        section.setText(text);
        section.setTextColor(p.text);
        section.setTextSize(16f);
        section.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        section.setPadding(0, dp(18), 0, dp(6));
        root.addView(section);
    }

    private void addSubsection(LinearLayout root, String text) {
        TextView sub = new TextView(this);
        sub.setText(text);
        sub.setTextColor(p.subText);
        sub.setTextSize(13.5f);
        sub.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        sub.setPadding(0, dp(14), 0, dp(4));
        root.addView(sub);
    }

    private void addSectionHint(LinearLayout root, String text) {
        TextView hint = new TextView(this);
        hint.setText(text);
        hint.setTextColor(p.hintText);
        hint.setTextSize(12f);
        hint.setLineSpacing(dp(1), 1.14f);
        hint.setPadding(0, 0, 0, dp(8));
        root.addView(hint);
    }

    private CheckBox addVoiceBaseRow(LinearLayout card, OfflineModel model, String engine) {
        if (model == null) return null;
        boolean installed = ModelStore.isInstalled(this, model);
        boolean busy = ModelDownloadManager.get(this).isBusy(model.id);
        final boolean xasr = Prefs.VOICE_ENGINE_XASR.equals(engine);
        final CheckBox check = new CheckBox(this);
        check.setText(model.title);
        check.setTextColor(p.text);
        check.setTextSize(14.5f);
        check.setChecked(selectedModels.contains(model.id)
                || (installed && engine.equals(Prefs.getVoiceEngine(this))));
        check.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                CheckBox other = xasr ? tinyAsrBaseCheck : xasrBaseCheck;
                if (other != null) other.setChecked(false);
                selectedModels.add(model.id);
            } else {
                selectedModels.remove(model.id);
            }
            updateDownloadSummary();
        });

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.addView(check, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView desc = new TextView(this);
        desc.setText(xasr
                ? "流式识别 · 中英标点 · 约 " + ModelCatalog.humanSize(model.bytes)
                : "轻量包 · 实时流式识别 · 约 " + ModelCatalog.humanSize(model.bytes));
        desc.setTextColor(p.subText);
        desc.setTextSize(12f);
        desc.setPadding(dp(30), 0, dp(2), dp(2));
        labels.addView(desc);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(48));
        row.setPadding(dp(2), dp(6), dp(2), dp(6));
        row.addView(labels, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        String status = installed ? "已下载" : busy ? "下载中" : "";
        if (!status.isEmpty()) {
            TextView statusView = new TextView(this);
            statusView.setText(status);
            statusView.setTextColor(installed ? p.subText : p.accent);
            statusView.setTextSize(11.5f);
            statusView.setPadding(dp(8), 0, dp(2), 0);
            row.addView(statusView);
        }
        makeRowClickable(row, check);
        addToCard(card, row);
        return check;
    }

    private void addModelRow(LinearLayout card, OfflineModel model) {
        if (model == null) return;
        boolean installed = ModelStore.isInstalled(this, model);
        boolean busy = ModelDownloadManager.get(this).isBusy(model.id);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(48));
        row.setPadding(dp(2), dp(6), dp(2), dp(6));

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        CheckBox check = new CheckBox(this);
        check.setText(model.title);
        check.setTextColor(p.text);
        check.setTextSize(14f);
        check.setEnabled(!installed);
        check.setChecked(installed || selectedModels.contains(model.id));
        check.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (installed) return;
            if (isChecked) selectedModels.add(model.id);
            else selectedModels.remove(model.id);
            updateDownloadSummary();
        });
        labels.addView(check, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        String subtitle = onboardingSubtitle(model);
        if (subtitle != null && !subtitle.isEmpty()) {
            TextView desc = new TextView(this);
            desc.setText(subtitle);
            desc.setTextColor(p.subText);
            desc.setTextSize(12f);
            desc.setPadding(dp(30), 0, dp(2), dp(2));
            desc.setMaxLines(1);
            desc.setEllipsize(android.text.TextUtils.TruncateAt.END);
            labels.addView(desc);
        }
        row.addView(labels, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView statusView = new TextView(this);
        statusView.setText(installed ? "已下载"
                : busy ? "下载中" : ModelCatalog.humanSize(model.bytes));
        statusView.setTextColor(installed ? p.subText
                : busy ? p.accent : p.hintText);
        statusView.setTextSize(11.5f);
        statusView.setGravity(Gravity.END);
        statusView.setSingleLine(true);
        statusView.setPadding(dp(8), 0, dp(2), 0);
        row.addView(statusView);
        if (!installed) {
            makeRowClickable(row, check);
        }
        addToCard(card, row);
    }

    private void updateDownloadSummary() {
        if (downloadSummary == null) return;
        int count = 0;
        long bytes = 0;
        for (OfflineModel model : modelList) {
            if (selectedModels.contains(model.id)
                    && !ModelStore.isInstalled(this, model)) {
                count++;
                bytes += model.bytes;
            }
        }
        if (count == 0) {
            downloadSummary.setText("未选择下载，可直接下一步。");
        } else {
            downloadSummary.setText("已选 " + count + " 项，约 "
                    + ModelCatalog.humanSize(bytes) + "。");
        }
    }

    /**
     * 引导页只显示一眼能看懂的关键差异；下载/切换提示留给设置页，避免每行重复。
     */
    private String onboardingSubtitle(OfflineModel model) {
        String id = model.id;
        if (id == null) return null;
        if ("sensevoice-medium".equals(id)) return "中/英/日/韩";
        if (id.startsWith("vosk-large-")) return "体积大、加载慢";
        if (id.startsWith("vosk-")) return null;
        if ("trans-en-ja".equals(id)) return "中→日经 English 中转";
        if ("trans-ko-en".equals(id)) return "英文→韩文暂未提供";
        if (model.kind == OfflineModel.Kind.TRANSLATION) return null;
        return model.subtitle;
    }

    private void makeRowClickable(LinearLayout row, CheckBox check) {
        row.setClickable(true);
        row.setFocusable(true);
        TypedValue selectable = new TypedValue();
        if (getTheme().resolveAttribute(
                android.R.attr.selectableItemBackground, selectable, true)) {
            row.setBackgroundResource(selectable.resourceId);
        }
        row.setOnClickListener(v -> check.toggle());
    }

    private void addToCard(LinearLayout card, View row) {
        if (card.getChildCount() > 0) addDivider(card);
        card.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void addDivider(LinearLayout parent) {
        View divider = new View(this);
        divider.setBackgroundColor(p.cardStroke);
        parent.addView(divider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1))));
    }

    private LinearLayout groupCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(2), dp(14), dp(2));
        card.setBackground(rounded(p.cardBg, p.cardStroke, 14f));
        return card;
    }

    private LinearLayout.LayoutParams cardParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(6);
        return lp;
    }

    private Button makeButton(String label, boolean primary) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(15f);
        button.setTextColor(primary ? p.primaryButtonText : p.buttonText);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setBackground(rounded(primary ? p.primaryButtonBg : p.buttonBg,
                primary ? p.primaryButtonBg : p.buttonStroke, 12f));
        button.setGravity(Gravity.CENTER);
        button.setMinHeight(dp(46));
        button.setMinimumHeight(dp(46));
        button.setPadding(dp(12), dp(8), dp(12), dp(8));
        button.setStateListAnimator(null);
        return button;
    }

    private Button makeSmallArrow(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(14f);
        button.setTextColor(p.buttonText);
        button.setPadding(0, 0, 0, 0);
        button.setBackground(rounded(p.buttonBg, p.buttonStroke, 10f));
        return button;
    }

    private GradientDrawable rounded(int fill, int stroke, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(Math.round(radiusDp)));
        d.setStroke(Math.max(1, dp(1)), stroke);
        return d;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
