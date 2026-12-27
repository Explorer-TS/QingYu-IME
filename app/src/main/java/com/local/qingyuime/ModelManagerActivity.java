package com.local.qingyuime;

import android.app.Activity;
import android.app.AlertDialog;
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
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.local.qingyuime.model.ModelCatalog;
import com.local.qingyuime.model.ModelDownloadManager;
import com.local.qingyuime.model.ModelStore;
import com.local.qingyuime.model.OfflineModel;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Settings sub-page listing optional voice and translation models. */
public final class ModelManagerActivity extends Activity implements ModelDownloadManager.Listener {
    private static final String GROUP_DOWNLOADED = "downloaded";
    private static final String GROUP_CORE = "core";
    private static final String GROUP_LARGE = "large";
    private static final String GROUP_MEDIUM = "medium";
    private static final String GROUP_SMALL = "small";
    private static final String GROUP_TRANSLATION = "translation";

    private static final class Row {
        OfflineModel model;
        View card;
        TextView status;
        Button button;
    }

    private static final class Group {
        String key;
        boolean expanded;
        LinearLayout content;
        TextView arrow;
        TextView count;
        TextView note;
    }

    private UiPalette p;
    private final Map<String, Row> rows = new HashMap<>();
    private final Map<String, Group> groups = new LinkedHashMap<>();
    private ModelDownloadManager downloads;

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable inkWashBackground() {
        return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{p.windowBg, p.utilityBarBg});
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
        downloads = ModelDownloadManager.get(this);
        buildUi();
    }

    @Override
    protected void onStart() {
        super.onStart();
        downloads.addListener(this);
        rebuildGroupContents();
        refreshRows();
    }

    @Override
    protected void onStop() {
        downloads.removeListener(this);
        super.onStop();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackground(inkWashBackground());
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(14), dp(16), dp(28));
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);

        TextView title = new TextView(this);
        title.setText("语音与翻译模型");
        title.setTextSize(21f);
        title.setTextColor(p.text);
        title.setTypeface(Typeface.create("serif", Typeface.BOLD));
        root.addView(title);

        TextView intro = new TextView(this);
        intro.setText("点击分类标题可以折叠或展开。下载完成的模型会自动移到最上面的「已下载」，删除后会回到原分类。默认语音 X-ASR 和语音标点需要先下载「语音基础包」；SenseVoice 多语言中模型、Vosk 和翻译模型都按需下载到本机应用私有目录；简繁转换词典已经内置。");
        intro.setTextSize(12f);
        intro.setTextColor(p.subText);
        intro.setLineSpacing(dp(1), 1.12f);
        intro.setPadding(0, dp(6), 0, dp(10));
        root.addView(intro);

        createGroup(root, GROUP_CORE, "语音基础包",
                "默认语音输入需要下载语音基础包（X-ASR + FireRedPunc + ct-punc，约 259MB）。不下载也可以离线打字；下载完成后语音与标点可用。",
                true);
        createGroup(root, GROUP_DOWNLOADED, "已下载",
                "已经下载完成的模型集中在这里；点“删除”会把它移回对应分类。",
                true);
        createGroup(root, GROUP_LARGE, "大模型",
                "服务器级大模型，约 1–2GB；加载慢、占用大量内存，设备性能不足时请使用中小模型。",
                false);
        createGroup(root, GROUP_MEDIUM, "中模型",
                "SenseVoice 多语言中模型可选下载（中文/English/日本語/한국어）；俄/法/德/西中档使用轻量 Vosk 模型，需在此下载。语音档位选“中模型”时使用。",
                false);
        createGroup(root, GROUP_SMALL, "小模型",
                "Vosk 小模型，按语种分别下载；在上一页把语音模型档位选为“小模型”并使用对应语言。",
                false);
        createGroup(root, GROUP_TRANSLATION, "翻译模型",
                "本机离线翻译；简繁转换已经内置，无需下载。其他翻译模型在首次翻译时如果未安装会提示下载；非 English 语种之间会自动经 English 中转，可能需要下载两个插件。한국어 目前只提供 →English 单向插件。",
                false);

        for (OfflineModel m : ModelCatalog.packModels()) createRow(m);
        for (OfflineModel m : ModelCatalog.voiceModels()) createRow(m);
        for (OfflineModel m : ModelCatalog.translationModels()) createRow(m);
        rebuildGroupContents();

        TextView footer = new TextView(this);
        footer.setText("点分类标题可以折叠/展开；模型下载完成后会自动归入「已下载」。语音语言和档位在上一页选择；下载中请保持本页打开，不要退出应用。");
        footer.setTextSize(11.5f);
        footer.setTextColor(p.hintText);
        footer.setLineSpacing(dp(1), 1.12f);
        footer.setPadding(0, dp(14), 0, 0);
        root.addView(footer);

        Button back = makeButton("返回设置", false);
        back.setOnClickListener(v -> finish());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(14);
        root.addView(back, lp);
    }

    private void createGroup(LinearLayout parent, String key, String title, String note,
                             boolean expanded) {
        Group group = new Group();
        group.key = key;
        group.expanded = expanded;

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setMinimumHeight(dp(40));
        header.setPadding(dp(10), dp(8), dp(10), dp(8));
        header.setBackground(rounded(p.cardBg, p.cardStroke, 10f));
        header.setClickable(true);
        header.setFocusable(true);

        TextView arrow = new TextView(this);
        arrow.setText(expanded ? "▾" : "▸");
        arrow.setTextColor(p.accent);
        arrow.setTextSize(16f);
        arrow.setGravity(Gravity.CENTER);
        header.addView(arrow, new LinearLayout.LayoutParams(dp(20),
                ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView titleView = new TextView(this);
        titleView.setText(title);
        titleView.setTextSize(15f);
        titleView.setTextColor(p.accent);
        titleView.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        header.addView(titleView, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView count = new TextView(this);
        count.setTextColor(p.subText);
        count.setTextSize(11f);
        count.setPadding(dp(8), 0, 0, 0);
        header.addView(count, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout.LayoutParams headerLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        headerLp.topMargin = dp(8);
        parent.addView(header, headerLp);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(2), 0, dp(2), dp(4));
        LinearLayout.LayoutParams contentLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        contentLp.topMargin = dp(4);
        parent.addView(content, contentLp);

        TextView noteView = new TextView(this);
        noteView.setText(note);
        noteView.setTextSize(11.5f);
        noteView.setTextColor(p.subText);
        noteView.setLineSpacing(dp(1), 1.1f);
        noteView.setPadding(0, dp(2), 0, dp(4));

        group.content = content;
        group.arrow = arrow;
        group.count = count;
        group.note = noteView;
        groups.put(key, group);
        content.setVisibility(expanded ? View.VISIBLE : View.GONE);
        final Group target = group;
        header.setOnClickListener(v -> toggleGroup(target));
    }

    private void createRow(OfflineModel model) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(10), dp(8), dp(8), dp(8));
        card.setBackground(rounded(p.cardBg, p.cardStroke, 10f));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.bottomMargin = dp(7);
        card.setLayoutParams(cardLp);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        String suffix = model.experimental ? "  ·  需大内存" : "";
        title.setText(model.title + suffix + "  ·  " + ModelCatalog.humanSize(model.bytes));
        title.setTextSize(13.5f);
        title.setTextColor(p.text);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        texts.addView(title);
        TextView subtitle = new TextView(this);
        subtitle.setText(model.subtitle);
        subtitle.setTextSize(10.5f);
        subtitle.setTextColor(p.subText);
        subtitle.setPadding(0, dp(2), 0, 0);
        texts.addView(subtitle);
        TextView status = new TextView(this);
        status.setTextSize(10.5f);
        status.setPadding(0, dp(2), 0, 0);
        texts.addView(status);
        card.addView(texts, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button button = makeButton("下载", true);
        LinearLayout.LayoutParams buttonLp = new LinearLayout.LayoutParams(dp(68), dp(36));
        buttonLp.leftMargin = dp(8);
        card.addView(button, buttonLp);

        Row row = new Row();
        row.model = model;
        row.card = card;
        row.status = status;
        row.button = button;
        rows.put(model.id, row);

        if (model.bundled) {
            status.setText("已内置");
            status.setTextColor(p.statusGood);
            button.setVisibility(View.GONE);
        } else {
            button.setOnClickListener(v -> onRowButton(row));
        }
    }

    private String groupKeyFor(OfflineModel model) {
        if (model.kind == OfflineModel.Kind.PACK) return GROUP_CORE;
        if (model.kind == OfflineModel.Kind.TRANSLATION) return GROUP_TRANSLATION;
        if (model.tier == OfflineModel.Tier.LARGE) return GROUP_LARGE;
        if (model.tier == OfflineModel.Tier.SMALL) return GROUP_SMALL;
        return GROUP_MEDIUM;
    }

    /**
     * A downloaded model is shown only in 已下载; not-yet-downloaded models stay
     * in their category. Cards are reused so progress text/buttons are kept.
     */
    private void rebuildGroupContents() {
        for (Group group : groups.values()) {
            group.content.removeAllViews();
            if (group.note != null) group.content.addView(group.note);
        }
        Map<String, Integer> counts = new HashMap<>();
        for (Row row : rows.values()) {
            OfflineModel model = row.model;
            boolean installed = ModelStore.isInstalled(this, model);
            String key;
            if (!model.bundled && installed) {
                key = GROUP_DOWNLOADED;
            } else {
                key = groupKeyFor(model);
            }
            Group group = groups.get(key);
            if (group == null) continue;
            group.content.addView(row.card);
            Integer old = counts.get(key);
            counts.put(key, old == null ? 1 : old + 1);
        }
        for (Group group : groups.values()) {
            int count = 0;
            Integer value = counts.get(group.key);
            if (value != null) count = value;
            group.count.setText(count + " 项");
            if (count == 0) {
                TextView empty = new TextView(this);
                empty.setText(group.key.equals(GROUP_DOWNLOADED)
                        ? "暂无已下载模型，下载完成后会出现在这里。"
                        : group.key.equals(GROUP_CORE)
                        ? "语音基础包已下载。"
                        : "该分类下的模型已全部下载。");
                empty.setTextSize(11.5f);
                empty.setTextColor(p.hintText);
                empty.setPadding(dp(2), dp(6), dp(2), dp(6));
                group.content.addView(empty);
            }
        }
    }

    private void toggleGroup(Group group) {
        group.expanded = !group.expanded;
        group.content.setVisibility(group.expanded ? View.VISIBLE : View.GONE);
        group.arrow.setText(group.expanded ? "▾" : "▸");
    }

    private void onRowButton(Row row) {
        if (downloads.isBusy(row.model.id)) return;
        if (ModelStore.isInstalled(this, row.model)) {
            new AlertDialog.Builder(this)
                    .setTitle("删除模型")
                    .setMessage("确定删除「" + row.model.title + "」吗？")
                    .setNegativeButton("取消", null)
                    .setPositiveButton("删除", (d, w) -> {
                        ModelStore.delete(this, row.model);
                        rebuildGroupContents();
                        refreshRows();
                    })
                    .show();
        } else {
            downloads.download(row.model);
            refreshRow(row);
        }
    }

    private void refreshRows() {
        for (Row row : rows.values()) refreshRow(row);
    }

    private void refreshRow(Row row) {
        if (row == null || row.status == null || row.button == null) return;
        OfflineModel model = row.model;
        if (model.bundled) {
            row.status.setText("已内置");
            row.status.setTextColor(p.statusGood);
            row.button.setVisibility(View.GONE);
            return;
        }
        ModelDownloadManager.State state = downloads.getState(model.id);
        boolean installed = ModelStore.isInstalled(this, model);
        if (state.busy) {
            row.button.setEnabled(false);
            row.button.setText(state.stage == null ? "下载中" : state.stage);
            if ("下载".equals(state.stage)) {
                row.status.setText("下载中 " + state.percent + "%");
            } else if ("解压".equals(state.stage)) {
                row.status.setText("下载完成，正在解压…");
            } else {
                row.status.setText(state.stage == null ? "正在准备…" : state.stage + "…");
            }
            row.status.setTextColor(p.accent);
        } else if (installed) {
            row.button.setEnabled(true);
            row.button.setText("删除");
            row.status.setText("已下载");
            row.status.setTextColor(p.statusGood);
        } else {
            row.button.setEnabled(true);
            row.button.setText("下载");
            if (state.error != null && !state.error.isEmpty()) {
                row.status.setText("下载失败：" + state.error);
                row.status.setTextColor(p.statusBad);
            } else {
                row.status.setText("未下载");
                row.status.setTextColor(p.subText);
            }
        }
    }

    @Override
    public void onModelProgress(String modelId, String stage, int percent) {
        refreshRow(rows.get(modelId));
    }

    @Override
    public void onModelFinished(String modelId, boolean success, String error) {
        Row row = rows.get(modelId);
        if (success) {
            rebuildGroupContents();
            refreshRows();
            Toast.makeText(this, row == null ? "模型下载完成，已移到「已下载」"
                    : row.model.title + " 下载完成，已移到「已下载」",
                    Toast.LENGTH_SHORT).show();
        } else {
            refreshRow(row);
            Toast.makeText(this, "下载失败：" + (error == null ? "未知错误" : error),
                    Toast.LENGTH_LONG).show();
        }
    }

    private Button makeButton(String label, boolean primary) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(12f);
        button.setMinWidth(0);
        button.setMinHeight(0);
        button.setPadding(dp(4), 0, dp(4), 0);
        button.setTextColor(primary ? p.primaryButtonText : p.buttonText);
        button.setBackground(rounded(primary ? p.primaryButtonBg : p.buttonBg,
                primary ? 0 : p.buttonStroke, 7f));
        return button;
    }

    private GradientDrawable rounded(int fill, int stroke, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        if (stroke != 0) g.setStroke(dp(1), stroke);
        return g;
    }
}
