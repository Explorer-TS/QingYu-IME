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
import android.widget.FrameLayout;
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
    private static final String GROUP_VOICE_DOWNLOADED = "voice-downloaded";
    private static final String GROUP_TRANSLATION_DOWNLOADED = "translation-downloaded";
    private static final String GROUP_CORE = "core";
    private static final String GROUP_LARGE = "large";
    private static final String GROUP_MEDIUM = "medium";
    private static final String GROUP_SMALL = "small";
    private static final String GROUP_TRANSLATION = "translation";

    private static final String SECTION_VOICE = "section-voice";
    private static final String SECTION_TRANSLATION = "section-translation";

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

    private static final class Section {
        String key;
        boolean expanded;
        LinearLayout content;
        View header;
        TextView titleView;
        TextView count;
    }

    private UiPalette p;
    private final Map<String, Row> rows = new LinkedHashMap<>();
    private final Map<String, Group> groups = new LinkedHashMap<>();
    private final Map<String, Section> sections = new LinkedHashMap<>();
    private ModelDownloadManager downloads;
    private FrameLayout snackbarHost;
    private View snackbar;
    private Runnable snackbarHide;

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
        dismissSnackbar();
        downloads.removeListener(this);
        super.onStop();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(p.windowBg);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(20), dp(18), dp(28));
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(p.windowBg);
        frame.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        snackbarHost = frame;
        setContentView(frame);

        TextView title = new TextView(this);
        title.setText("语音与翻译模型");
        title.setTextSize(24f);
        title.setTextColor(p.text);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setLineSpacing(dp(1), 1.06f);
        root.addView(title);

        LinearLayout tabBar = new LinearLayout(this);
        tabBar.setOrientation(LinearLayout.HORIZONTAL);
        tabBar.setBackground(rounded(p.cardBg, p.cardStroke, 14f));
        tabBar.setPadding(dp(4), dp(4), dp(4), dp(4));
        LinearLayout.LayoutParams tabBarLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tabBarLp.topMargin = dp(14);
        root.addView(tabBar, tabBarLp);

        LinearLayout voiceContent =
                createSection(root, tabBar, SECTION_VOICE, "语音输入模型", true);
        createGroup(voiceContent, GROUP_CORE, "语音基础包",
                "X-ASR 或 TinyASR，二选一；不下载也能离线打字。",
                true);
        createGroup(voiceContent, GROUP_VOICE_DOWNLOADED, "语音已下载",
                null, true);
        createGroup(voiceContent, GROUP_LARGE, "大模型",
                "体积大、加载慢、占内存。",
                false);
        createGroup(voiceContent, GROUP_MEDIUM, "中模型",
                "中/英/日/韩用 SenseVoice；俄法德西为 Vosk 轻量。",
                false);
        createGroup(voiceContent, GROUP_SMALL, "小模型",
                "按语种分别下载；语音档位选「小模型」时使用。",
                false);

        LinearLayout translationContent =
                createSection(root, tabBar, SECTION_TRANSLATION, "翻译模型", false);
        createGroup(translationContent, GROUP_TRANSLATION_DOWNLOADED, "翻译已下载",
                null, true);
        createGroup(translationContent, GROUP_TRANSLATION, "翻译模型",
                "非英语互译经英语中转；韩语仅 →English 单向。",
                false);

        for (OfflineModel m : ModelCatalog.packModels()) createRow(m);
        for (OfflineModel m : ModelCatalog.voiceModels()) createRow(m);
        for (OfflineModel m : ModelCatalog.translationModels()) createRow(m);
        rebuildGroupContents();

        TextView footer = new TextView(this);
        footer.setText("下载时可点「取消」；请保持本页打开以查看进度。");
        footer.setTextSize(11.5f);
        footer.setTextColor(p.hintText);
        footer.setLineSpacing(dp(1), 1.12f);
        footer.setPadding(0, dp(16), 0, 0);
        root.addView(footer);

        Button back = makeButton("返回设置", false);
        back.setOnClickListener(v -> finish());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(16);
        back.setMinHeight(dp(46));
        back.setMinimumHeight(dp(46));
        root.addView(back, lp);
    }

    /**
     * Creates a top-level tab (语音输入模型 / 翻译模型) in the shared tab bar and
     * returns the container where the section's child groups should be added.
     * Expanding a section keeps the page focused on one side: the other
     * top-level section is collapsed.
     */
    private LinearLayout createSection(LinearLayout parent, LinearLayout tabBar, String key,
                                       String title, boolean expanded) {
        Section section = new Section();
        section.key = key;
        section.expanded = expanded;

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setGravity(Gravity.CENTER);
        header.setMinimumHeight(dp(48));
        header.setPadding(dp(6), dp(6), dp(6), dp(6));
        header.setClickable(true);
        header.setFocusable(true);

        TextView titleView = new TextView(this);
        titleView.setText(title);
        titleView.setTextSize(14.5f);
        titleView.setTextColor(p.text);
        titleView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        titleView.setGravity(Gravity.CENTER);
        header.addView(titleView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView count = new TextView(this);
        count.setTextColor(p.subText);
        count.setTextSize(11f);
        count.setGravity(Gravity.CENTER);
        count.setPadding(0, dp(1), 0, 0);
        header.addView(count, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        tabBar.addView(header, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams contentLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        contentLp.topMargin = dp(12);
        parent.addView(content, contentLp);
        content.setVisibility(expanded ? View.VISIBLE : View.GONE);

        section.content = content;
        section.header = header;
        section.titleView = titleView;
        section.count = count;
        sections.put(key, section);
        final Section target = section;
        header.setOnClickListener(v -> toggleSection(target));
        refreshSectionStyle(section);
        return content;
    }

    private void refreshSectionStyle(Section section) {
        if (section.expanded) {
            section.header.setBackground(rounded(p.chipBg, 0, 10f));
            section.titleView.setTextColor(p.accent);
        } else {
            section.header.setBackground(null);
            section.titleView.setTextColor(p.subText);
        }
        section.titleView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        section.count.setTextColor(section.expanded ? p.subText : p.hintText);
    }

    private void createGroup(LinearLayout parent, String key, String title, String note,
                             boolean expanded) {
        Group group = new Group();
        group.key = key;
        group.expanded = expanded;

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(p.cardBg, p.cardStroke, 14f));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setMinimumHeight(dp(48));
        header.setPadding(dp(14), dp(8), dp(14), dp(8));
        header.setClickable(true);
        header.setFocusable(true);

        TextView arrow = new TextView(this);
        arrow.setText(expanded ? "▾" : "▸");
        arrow.setTextColor(p.accent);
        arrow.setTextSize(14f);
        arrow.setGravity(Gravity.CENTER);
        arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        header.addView(arrow, new LinearLayout.LayoutParams(dp(18),
                ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView titleView = new TextView(this);
        titleView.setText(title);
        titleView.setTextSize(14.5f);
        titleView.setTextColor(p.text);
        titleView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        header.addView(titleView, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView count = new TextView(this);
        count.setTextColor(p.hintText);
        count.setTextSize(11.5f);
        count.setPadding(dp(8), 0, 0, 0);
        header.addView(count, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        card.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(14), 0, dp(14), dp(6));
        card.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView noteView = null;
        if (note != null && !note.isEmpty()) {
            noteView = new TextView(this);
            noteView.setText(note);
            noteView.setTextSize(12f);
            noteView.setTextColor(p.subText);
            noteView.setLineSpacing(dp(1), 1.12f);
            noteView.setPadding(0, 0, 0, dp(8));
        }

        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.bottomMargin = dp(10);
        parent.addView(card, cardLp);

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
        card.setPadding(0, dp(10), 0, dp(10));
        card.setMinimumHeight(dp(48));
        card.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);

        LinearLayout titleLine = new LinearLayout(this);
        titleLine.setOrientation(LinearLayout.HORIZONTAL);
        titleLine.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        String suffix = model.experimental ? " · 需大内存" : "";
        title.setText(model.title + suffix);
        title.setTextSize(14.5f);
        title.setTextColor(p.text);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        titleLine.addView(title, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView size = new TextView(this);
        size.setText(ModelCatalog.humanSize(model.bytes));
        size.setTextSize(11.5f);
        size.setTextColor(p.hintText);
        size.setGravity(Gravity.END);
        size.setSingleLine(true);
        size.setPadding(dp(8), 0, 0, 0);
        titleLine.addView(size, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        texts.addView(titleLine, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        if (model.subtitle != null && !model.subtitle.isEmpty()) {
            TextView subtitle = new TextView(this);
            subtitle.setText(model.subtitle);
            subtitle.setTextSize(12f);
            subtitle.setTextColor(p.subText);
            subtitle.setLineSpacing(dp(1), 1.1f);
            subtitle.setPadding(0, dp(2), 0, 0);
            subtitle.setMaxLines(2);
            subtitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
            texts.addView(subtitle, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        TextView status = new TextView(this);
        status.setTextSize(11.5f);
        status.setPadding(0, dp(3), 0, 0);
        texts.addView(status, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(texts, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button button = makeButton("下载", true);
        LinearLayout.LayoutParams buttonLp = new LinearLayout.LayoutParams(dp(72), dp(36));
        buttonLp.leftMargin = dp(12);
        card.addView(button, buttonLp);

        Row row = new Row();
        row.model = model;
        row.card = card;
        row.status = status;
        row.button = button;
        rows.put(model.id, row);

        if (model.bundled) {
            status.setText("已内置");
            status.setTextColor(p.subText);
            button.setVisibility(View.GONE);
        } else {
            status.setText("未下载");
            status.setTextColor(p.subText);
            button.setOnClickListener(v -> onRowButton(row));
        }
    }

    private String groupKeyFor(OfflineModel model) {
        // PACK models are the voice base packs. TinyASR base packs (ids starting
        // with "tinyasr-") belong there too, even if they are catalogued under a
        // different Kind later.
        if (model.kind == OfflineModel.Kind.PACK
                || (model.id != null && model.id.startsWith("tinyasr-"))) {
            return GROUP_CORE;
        }
        if (model.kind == OfflineModel.Kind.TRANSLATION) return GROUP_TRANSLATION;
        if (model.tier == OfflineModel.Tier.LARGE) return GROUP_LARGE;
        if (model.tier == OfflineModel.Tier.SMALL) return GROUP_SMALL;
        return GROUP_MEDIUM;
    }

    /** Downloaded models go to the downloaded group of their own top-level side. */
    private String downloadedGroupKey(OfflineModel model) {
        return model.kind == OfflineModel.Kind.TRANSLATION
                ? GROUP_TRANSLATION_DOWNLOADED
                : GROUP_VOICE_DOWNLOADED;
    }

    private String sectionKeyFor(OfflineModel model) {
        return model.kind == OfflineModel.Kind.TRANSLATION
                ? SECTION_TRANSLATION
                : SECTION_VOICE;
    }

    /**
     * A downloaded model is shown only in its side's 已下载 group; not-yet-downloaded
     * models stay in their category. Row views are reused so progress text/buttons
     * are kept.
     */
    private void rebuildGroupContents() {
        for (Group group : groups.values()) {
            group.content.removeAllViews();
            if (group.note != null) group.content.addView(group.note);
        }
        Map<String, Integer> counts = new HashMap<>();
        Map<String, Integer> sectionCounts = new HashMap<>();
        for (Row row : rows.values()) {
            OfflineModel model = row.model;
            boolean installed = ModelStore.isInstalled(this, model);
            String key;
            if (!model.bundled && installed) {
                key = downloadedGroupKey(model);
            } else {
                key = groupKeyFor(model);
            }
            Group group = groups.get(key);
            if (group == null) continue;
            if (group.content.getChildCount() > 0) addDivider(group.content);
            group.content.addView(row.card);
            Integer old = counts.get(key);
            counts.put(key, old == null ? 1 : old + 1);
            String sectionKey = sectionKeyFor(model);
            Integer sectionOld = sectionCounts.get(sectionKey);
            sectionCounts.put(sectionKey, sectionOld == null ? 1 : sectionOld + 1);
        }
        for (Group group : groups.values()) {
            int count = 0;
            Integer value = counts.get(group.key);
            if (value != null) count = value;
            group.count.setText(count + " 项");
            if (count == 0) {
                TextView empty = new TextView(this);
                if (group.key.equals(GROUP_VOICE_DOWNLOADED)
                        || group.key.equals(GROUP_TRANSLATION_DOWNLOADED)) {
                    empty.setText("暂无已下载模型，下载完成后会出现在这里。");
                } else if (group.key.equals(GROUP_CORE)) {
                    empty.setText("语音基础包已下载，见「语音已下载」。");
                } else {
                    empty.setText("该分类下的模型已全部下载。");
                }
                empty.setTextSize(11.5f);
                empty.setTextColor(p.hintText);
                empty.setPadding(0, dp(8), 0, dp(8));
                if (group.content.getChildCount() > 0) addDivider(group.content);
                group.content.addView(empty);
            }
        }
        for (Section section : sections.values()) {
            int count = 0;
            Integer value = sectionCounts.get(section.key);
            if (value != null) count = value;
            section.count.setText(count + " 项");
        }
    }

    private void toggleGroup(Group group) {
        group.expanded = !group.expanded;
        group.content.setVisibility(group.expanded ? View.VISIBLE : View.GONE);
        group.arrow.setText(group.expanded ? "▾" : "▸");
    }

    /**
     * Top-level sections behave like an accordion: opening one collapses the other
     * so the page shows only the relevant family of groups. Any section can be
     * collapsed by tapping it again.
     */
    private void toggleSection(Section section) {
        boolean expand = !section.expanded;
        if (expand) {
            for (Section other : sections.values()) {
                if (other != section && other.expanded) {
                    setSectionExpanded(other, false);
                }
            }
        }
        setSectionExpanded(section, expand);
    }

    private void setSectionExpanded(Section section, boolean expanded) {
        section.expanded = expanded;
        section.content.setVisibility(expanded ? View.VISIBLE : View.GONE);
        refreshSectionStyle(section);
    }

    private void onRowButton(Row row) {
        if (downloads.isBusy(row.model.id)) {
            downloads.cancel(row.model.id);
            refreshRow(row);
            return;
        }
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
            row.status.setTextColor(p.subText);
            row.button.setVisibility(View.GONE);
            return;
        }
        ModelDownloadManager.State state = downloads.getState(model.id);
        boolean installed = ModelStore.isInstalled(this, model);
        if (state.busy) {
            boolean cancelling = "取消中".equals(state.stage);
            row.button.setEnabled(!cancelling);
            row.button.setAlpha(cancelling ? 0.6f : 1f);
            row.button.setText(cancelling ? "取消中" : "取消");
            if ("取消中".equals(state.stage)) {
                row.status.setText("正在取消…");
            } else if ("下载".equals(state.stage)) {
                row.status.setText("下载中 " + state.percent + "%");
            } else if ("解压".equals(state.stage)) {
                row.status.setText("下载完成，正在解压…");
            } else {
                row.status.setText(state.stage == null ? "正在准备…" : state.stage + "…");
            }
            row.status.setTextColor(p.accent);
            applyButtonStyle(row.button, false);
        } else if (installed) {
            row.button.setEnabled(true);
            row.button.setAlpha(1f);
            row.button.setText("删除");
            row.status.setText("已下载");
            row.status.setTextColor(p.subText);
            applyButtonStyle(row.button, false);
        } else {
            row.button.setEnabled(true);
            row.button.setAlpha(1f);
            row.button.setText("下载");
            if (state.error != null && !state.error.isEmpty()) {
                row.status.setText("下载失败：" + state.error);
                row.status.setTextColor(p.statusBad);
            } else {
                row.status.setText("未下载");
                row.status.setTextColor(p.subText);
            }
            applyButtonStyle(row.button, true);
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
            String downloadedGroup = row != null
                    && row.model.kind == OfflineModel.Kind.TRANSLATION
                    ? "翻译已下载"
                    : "语音已下载";
            Toast.makeText(this, (row == null ? "模型" : row.model.title)
                    + " 下载完成，已移到「" + downloadedGroup + "」",
                    Toast.LENGTH_SHORT).show();
        } else {
            refreshRow(row);
            Toast.makeText(this, "下载失败：" + (error == null ? "未知错误" : error),
                    Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onModelCancelled(String modelId) {
        Row row = rows.get(modelId);
        refreshRows();
        if (row == null) return;
        showSnackbar("已取消下载「" + row.model.title + "」", "重新下载", () -> {
            downloads.download(row.model);
            refreshRow(row);
        });
    }

    /**
     * Bottom action bar (Snackbar pattern): a short message plus one recovery
     * action. It auto-dismisses, and a newer message replaces the old one.
     */
    private void showSnackbar(String message, String actionText, Runnable action) {
        if (snackbarHost == null) return;
        dismissSnackbar();
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(rounded(p.primaryButtonBg, 0, 12f));
        bar.setElevation(dp(6));
        bar.setPadding(dp(16), dp(10), dp(6), dp(10));

        TextView text = new TextView(this);
        text.setText(message);
        text.setTextColor(p.primaryButtonText);
        text.setTextSize(13f);
        text.setLineSpacing(dp(1), 1.1f);
        bar.addView(text, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (actionText != null && !actionText.isEmpty()) {
            TextView actionView = new TextView(this);
            actionView.setText(actionText);
            actionView.setTextColor(p.primaryButtonText);
            actionView.setTextSize(13f);
            actionView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            actionView.setPadding(dp(14), dp(8), dp(10), dp(8));
            actionView.setClickable(true);
            actionView.setFocusable(true);
            actionView.setOnClickListener(v -> {
                dismissSnackbar();
                if (action != null) action.run();
            });
            bar.addView(actionView, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.BOTTOM;
        lp.setMargins(dp(16), dp(16), dp(16), dp(16));
        snackbarHost.addView(bar, lp);
        snackbar = bar;
        snackbarHide = () -> dismissSnackbar();
        bar.postDelayed(snackbarHide, 5000L);
    }

    private void dismissSnackbar() {
        if (snackbar != null) {
            if (snackbarHide != null) snackbar.removeCallbacks(snackbarHide);
            if (snackbar.getParent() instanceof ViewGroup) {
                ((ViewGroup) snackbar.getParent()).removeView(snackbar);
            }
        }
        snackbar = null;
        snackbarHide = null;
    }

    private Button makeButton(String label, boolean primary) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(13f);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setGravity(Gravity.CENTER);
        button.setMinWidth(0);
        button.setMinHeight(dp(38));
        button.setMinimumHeight(dp(38));
        button.setPadding(dp(10), dp(6), dp(10), dp(6));
        button.setStateListAnimator(null);
        applyButtonStyle(button, primary);
        return button;
    }

    private void applyButtonStyle(Button button, boolean primary) {
        Object tag = button.getTag();
        if (tag instanceof Boolean && ((Boolean) tag).booleanValue() == primary) return;
        button.setTag(primary);
        button.setTextColor(primary ? p.primaryButtonText : p.buttonText);
        button.setBackground(rounded(primary ? p.primaryButtonBg : p.buttonBg,
                primary ? 0 : p.buttonStroke, 12f));
    }

    private void addDivider(LinearLayout parent) {
        View divider = new View(this);
        divider.setBackgroundColor(p.cardStroke);
        parent.addView(divider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1))));
    }

    private GradientDrawable rounded(int fill, int stroke, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        if (stroke != 0) g.setStroke(dp(1), stroke);
        return g;
    }
}
