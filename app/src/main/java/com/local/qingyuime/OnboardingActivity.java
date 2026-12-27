package com.local.qingyuime;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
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
        scroll.setBackground(inkWashBackground());
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(22), dp(18), dp(24));
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        addTitle(root, "欢迎使用墨海输入法", "1 / 2 · 选择要下载的模型");
        addNote(root, "不下载任何模型也可以直接用键盘离线打字。以后可以在「语音与翻译模型」里随时下载或删除；不勾选即先跳过下载。");

        addSection(root, "语音基础包（推荐）");
        addModelRow(root, ModelCatalog.voiceBase(), true);

        addSection(root, "语音识别模型（可选）");
        addModelRow(root, ModelCatalog.voiceMedium(), false);
        addSubsection(root, "Vosk 小模型（按语言选择）");
        for (OfflineModel model : modelList) {
            if (model.id.startsWith("vosk-small-")) addModelRow(root, model, false);
        }
        addSubsection(root, "Vosk 中模型（俄/法/德/西）");
        for (OfflineModel model : modelList) {
            if (model.id.startsWith("vosk-medium-")) addModelRow(root, model, false);
        }
        addSubsection(root, "Vosk 大模型（体积较大，按需下载）");
        for (OfflineModel model : modelList) {
            if (model.id.startsWith("vosk-large-")) addModelRow(root, model, false);
        }

        addSection(root, "翻译模型（可选）");
        for (OfflineModel model : modelList) {
            if (model.kind == OfflineModel.Kind.TRANSLATION) {
                addModelRow(root, model, "trans-zh-en".equals(model.id));
            }
        }
        addNote(root, "同一语言的 Vosk 小/中模型来自同一份上游文件，按需选一个档位即可；其他模型之后也能在「语音与翻译模型」里下载或删除。大模型体积很大，下载前请留够存储空间。");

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
        root.addView(actions, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);
    }

    private void showStep2() {
        step = 2;
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackground(inkWashBackground());
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(22), dp(18), dp(24));
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        addTitle(root, "欢迎使用墨海输入法", "2 / 2 · 选择要用的输入法");
        addNote(root, "勾选要启用的输入法，用 ↑↓ 调整点击「切换输入模式」时的循环顺序；至少保留一个。之后还可以在设置→输入模式切换顺序里修改。");

        final LinearLayout modeList = new LinearLayout(this);
        modeList.setOrientation(LinearLayout.VERTICAL);
        final Runnable[] render = new Runnable[1];
        render[0] = () -> {
            modeList.removeAllViews();
            for (int i = 0; i < modeOrder.size(); i++) {
                final int position = i;
                final ChineseLayout mode = modeOrder.get(i);
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                CheckBox check = new CheckBox(this);
                check.setText(Prefs.inputModeLabel(mode));
                check.setTextColor(p.text);
                check.setTextSize(14f);
                check.setChecked(enabledModes.contains(mode));
                check.setOnCheckedChangeListener((buttonView, isChecked) -> {
                    if (isChecked) enabledModes.add(mode);
                    else enabledModes.remove(mode);
                });
                row.addView(check, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                Button up = makeSmallArrow("↑");
                up.setEnabled(position > 0);
                up.setOnClickListener(v -> {
                    if (position > 0) {
                        java.util.Collections.swap(modeOrder, position, position - 1);
                        render[0].run();
                    }
                });
                row.addView(up, new LinearLayout.LayoutParams(dp(38), dp(34)));
                Button down = makeSmallArrow("↓");
                down.setEnabled(position < modeOrder.size() - 1);
                down.setOnClickListener(v -> {
                    if (position < modeOrder.size() - 1) {
                        java.util.Collections.swap(modeOrder, position, position + 1);
                        render[0].run();
                    }
                });
                LinearLayout.LayoutParams downLp = new LinearLayout.LayoutParams(dp(38), dp(34));
                downLp.leftMargin = dp(4);
                row.addView(down, downLp);
                modeList.addView(row, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
            }
        };
        render[0].run();
        root.addView(modeList, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button back = makeButton("上一步", false);
        back.setOnClickListener(v -> showStep1());
        actions.addView(back, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams backLp = (LinearLayout.LayoutParams) back.getLayoutParams();
        backLp.rightMargin = dp(8);
        Button finish = makeButton("完成", true);
        finish.setOnClickListener(v -> finishOnboarding());
        actions.addView(finish, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(actions, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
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
        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText(titleText);
        title.setTextColor(p.text);
        title.setTextSize(26f);
        title.setTypeface(Typeface.create("serif", Typeface.BOLD));
        titleRow.addView(title, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView seal = new TextView(this);
        seal.setText("墨");
        seal.setTextSize(16f);
        seal.setTextColor(p.primaryButtonText);
        seal.setTypeface(Typeface.create("serif", Typeface.BOLD));
        seal.setGravity(Gravity.CENTER);
        seal.setIncludeFontPadding(false);
        GradientDrawable sealBg = new GradientDrawable();
        sealBg.setColor(p.seal);
        sealBg.setCornerRadius(dp(7));
        seal.setBackground(sealBg);
        titleRow.addView(seal, new LinearLayout.LayoutParams(dp(36), dp(36)));
        root.addView(titleRow);
        TextView step = new TextView(this);
        step.setText(stepText);
        step.setTextColor(p.accent);
        step.setTextSize(14f);
        step.setPadding(0, dp(4), 0, dp(12));
        root.addView(step);
    }

    private void addNote(LinearLayout root, String text) {
        TextView note = new TextView(this);
        note.setText(text);
        note.setTextColor(p.subText);
        note.setTextSize(12.5f);
        note.setLineSpacing(dp(2), 1.12f);
        note.setPadding(0, 0, 0, dp(10));
        root.addView(note);
    }

    private void addSection(LinearLayout root, String text) {
        TextView section = new TextView(this);
        section.setText(text);
        section.setTextColor(p.text);
        section.setTextSize(15f);
        section.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        section.setPadding(0, dp(12), 0, dp(2));
        root.addView(section);
    }

    private void addSubsection(LinearLayout root, String text) {
        TextView sub = new TextView(this);
        sub.setText(text);
        sub.setTextColor(p.subText);
        sub.setTextSize(12.5f);
        sub.setPadding(0, dp(8), 0, dp(2));
        root.addView(sub);
    }

    private void addModelRow(LinearLayout parent, OfflineModel model, boolean recommended) {
        if (model == null) return;
        boolean installed = ModelStore.isInstalled(this, model);
        boolean busy = ModelDownloadManager.get(this).isBusy(model.id);
        CheckBox check = new CheckBox(this);
        String suffix = installed ? "（已下载）"
                : busy ? "（下载中）"
                : recommended ? "（推荐）" : "";
        check.setText(model.title + "  ·  " + ModelCatalog.humanSize(model.bytes) + suffix);
        check.setTextColor(p.text);
        check.setTextSize(13.5f);
        check.setEnabled(!installed);
        check.setChecked(installed || selectedModels.contains(model.id));
        check.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (installed) return;
            if (isChecked) selectedModels.add(model.id);
            else selectedModels.remove(model.id);
            updateDownloadSummary();
        });
        parent.addView(check, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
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
            downloadSummary.setText("未选择下载；可以直接下一步，之后在设置里下载。");
        } else {
            downloadSummary.setText("已选 " + count + " 项，约 "
                    + ModelCatalog.humanSize(bytes) + "；完成后可在「语音与翻译模型」查看。");
        }
    }

    private Button makeButton(String label, boolean primary) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(15f);
        button.setTextColor(primary ? p.primaryButtonText : p.buttonText);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(10));
        bg.setColor(primary ? p.primaryButtonBg : p.buttonBg);
        if (!primary) bg.setStroke(Math.max(1, dp(1)), p.buttonStroke);
        button.setBackground(bg);
        button.setPadding(dp(8), dp(10), dp(8), dp(10));
        return button;
    }

    private Button makeSmallArrow(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(14f);
        button.setTextColor(p.buttonText);
        button.setPadding(0, 0, 0, 0);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(8));
        bg.setColor(p.buttonBg);
        bg.setStroke(Math.max(1, dp(1)), p.buttonStroke);
        button.setBackground(bg);
        return button;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable inkWashBackground() {
        return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{p.windowBg, p.utilityBarBg});
    }
}
