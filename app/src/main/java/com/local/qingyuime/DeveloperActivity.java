package com.local.qingyuime;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.local.qingyuime.model.ModelCatalog;
import com.local.qingyuime.model.ModelStore;

/** Small developer-only page for testing selectable engine models. */
public final class DeveloperActivity extends Activity {
    private UiPalette palette;
    private TextView handModelValue;
    private TextView voiceModelValue;
    private TextView imeLmValue;
    private TextView autoPunctuationValue;
    private TextView smartPunctuationVoiceValue;
    private TextView smartPunctuationTitlesValue;
    private TextView smartPunctuationColonValue;
    private TextView smartPunctuationQuotesValue;
    private TextView smartPunctuationEllipsisValue;
    private TextView voiceDiagValue;
    private TextView packBaseValue;
    private TextView swipeDownValue;
    private TextView deleteSwipeValue;
    private TextView deleteScopeValue;
    private LinearLayout smartPunctuationVoiceRow;
    private LinearLayout smartPunctuationTitlesRow;
    private LinearLayout smartPunctuationColonRow;
    private LinearLayout smartPunctuationQuotesRow;
    private LinearLayout smartPunctuationEllipsisRow;
    private LinearLayout deleteScopeRow;

    private static final String HELP_TEXT =
            "• 手写模型切换后下一笔生效；语音模型切换后需重新长按空格；4M/8M 候选重排开启后异步加载。\n\n"
            + "• TinyASR 流式识别，边录边出文字预览。X-ASR 与语音标点需要语音基础包；TinyASR、SenseVoice 也各自需要下载对应语音包。\n\n"
            + "• 智能标点默认关闭；关闭时五个子项隐藏且都不生效，语音结果会去掉识别器自带标点，不做边界补标点。开启后可分别控制语音输入后的标点识别、书名号识别、冒号识别、双引号（对话）识别、省略号识别，五项默认都开。单独关闭“语音输入后的标点识别”时，会去掉识别器末尾标点，并停止语音/边界补标点，其他子项仍按设置生效。\n\n"
            + "• 手势开关立即生效：关闭下滑收起后，任意键或符号面板下滑不再收起键盘；关闭删除键上滑删除后不再触发上滑全删，长按连续删除保留；上滑删除范围默认只删光标前的内容，可改为输入框全部内容。\n\n"
            + "• 模型包下载源默认 GitHub Release，可在本页修改。语音诊断记录可查看、复制或清空。旧的 MacBERT 语音上下文纠错暂时停用（会误改正确文字）。";

    private GradientDrawable cardBackground() {
        GradientDrawable g = new GradientDrawable();
        g.setColor(palette.cardBg);
        g.setCornerRadius(dp(14));
        g.setStroke(dp(1), palette.cardStroke);
        return g;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        boolean dark = Prefs.isDark(this);
        setTheme(dark ? R.style.MohaiThemeDark : R.style.MohaiThemeLight);
        palette = UiPalette.of(dark);
        super.onCreate(savedInstanceState);
        getWindow().setBackgroundDrawable(new ColorDrawable(palette.windowBg));
        buildUi();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(palette.windowBg);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(28));
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);

        TextView title = new TextView(this);
        title.setText("开发者模式");
        title.setTextSize(28f);
        title.setTextColor(palette.text);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("测试选项，日常使用不需要改动");
        subtitle.setTextSize(13f);
        subtitle.setTextColor(palette.subText);
        subtitle.setPadding(0, dp(6), 0, dp(18));
        root.addView(subtitle);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(cardBackground());
        card.setClipToOutline(true);
        card.setPadding(0, dp(6), 0, dp(6));

        // 顺序：手写/语音/重排 → 智能标点（5 个子项）→ 诊断与下载 → 手势 → 说明。
        LinearLayout handRow = addRow(card, "手写模型",
                Prefs.handwritingModelLabel(this), this::chooseHandModel);
        handModelValue = valueAt(handRow);

        LinearLayout voiceRow = addRow(card, "语音模型",
                Prefs.voiceEngineLabel(this), this::chooseVoiceEngine);
        voiceModelValue = valueAt(voiceRow);

        LinearLayout lmRow = addRow(card, "候选重排模型（4M/8M，实验）",
                Prefs.imeLmSelectionLabel(this), this::chooseImeLm);
        imeLmValue = valueAt(lmRow);

        LinearLayout autoPunctRow = addRow(card, "智能标点",
                Prefs.isSmartPunctuationEnabled(this) ? "开" : "关",
                this::chooseAutoPunctuation);
        autoPunctuationValue = valueAt(autoPunctRow);

        smartPunctuationVoiceRow = addRow(card, "语音输入后的标点识别",
                Prefs.isSmartPunctuationVoiceEnabled(this) ? "开" : "关",
                this::chooseSmartPunctuationVoice, true);
        smartPunctuationVoiceValue = valueAt(smartPunctuationVoiceRow);

        smartPunctuationTitlesRow = addRow(card, "书名号识别",
                Prefs.isSmartPunctuationTitlesEnabled(this) ? "开" : "关",
                this::chooseSmartPunctuationTitles, true);
        smartPunctuationTitlesValue = valueAt(smartPunctuationTitlesRow);

        smartPunctuationColonRow = addRow(card, "冒号识别",
                Prefs.isSmartPunctuationColonEnabled(this) ? "开" : "关",
                this::chooseSmartPunctuationColon, true);
        smartPunctuationColonValue = valueAt(smartPunctuationColonRow);

        smartPunctuationQuotesRow = addRow(card, "双引号（对话）识别",
                Prefs.isSmartPunctuationQuotesEnabled(this) ? "开" : "关",
                this::chooseSmartPunctuationQuotes, true);
        smartPunctuationQuotesValue = valueAt(smartPunctuationQuotesRow);

        smartPunctuationEllipsisRow = addRow(card, "省略号识别",
                Prefs.isSmartPunctuationEllipsisEnabled(this) ? "开" : "关",
                this::chooseSmartPunctuationEllipsis, true);
        smartPunctuationEllipsisValue = valueAt(smartPunctuationEllipsisRow);

        LinearLayout diagRow = addRow(card, "语音诊断",
                voiceDiagnosticSummary(), this::showVoiceDiagnostics);
        voiceDiagValue = valueAt(diagRow);

        LinearLayout packBaseRow = addRow(card, "模型包下载源",
                packBaseLabel(), this::chooseModelPackBaseUrl);
        packBaseValue = valueAt(packBaseRow);

        LinearLayout swipeDownRow = addRow(card, "下滑收起键盘",
                Prefs.isSwipeDownHideEnabled(this) ? "开" : "关",
                this::chooseSwipeDownHide);
        swipeDownValue = valueAt(swipeDownRow);

        LinearLayout deleteSwipeRow = addRow(card, "删除键上滑删除",
                Prefs.isDeleteSwipeUpEnabled(this) ? "开" : "关",
                this::chooseDeleteSwipe);
        deleteSwipeValue = valueAt(deleteSwipeRow);

        deleteScopeRow = addRow(card, "上滑删除范围",
                Prefs.isDeleteSwipeUpAllEnabled(this) ? "输入框全部内容" : "光标前的内容",
                this::chooseDeleteScope);
        deleteScopeValue = valueAt(deleteScopeRow);

        root.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setSmartPunctuationSubRowsVisible(Prefs.isSmartPunctuationEnabled(this));
        setRowVisible(deleteScopeRow, Prefs.isDeleteSwipeUpEnabled(this));

        // 说明收进页面底部的一个紧凑入口，正文不再堆长段。
        LinearLayout helpCard = new LinearLayout(this);
        helpCard.setOrientation(LinearLayout.VERTICAL);
        helpCard.setBackground(cardBackground());
        helpCard.setClipToOutline(true);
        helpCard.setPadding(0, dp(6), 0, dp(6));
        addRow(helpCard, "说明", "查看", this::showHelp);
        LinearLayout.LayoutParams helpLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        helpLp.topMargin = dp(14);
        root.addView(helpCard, helpLp);
    }

    private void showHelp() {
        new AlertDialog.Builder(this)
                .setTitle("说明")
                .setMessage(HELP_TEXT)
                .setPositiveButton("知道了", null)
                .show();
    }

    private LinearLayout addRow(LinearLayout card, String title, String value,
                                Runnable action) {
        return addRow(card, title, value, action, false);
    }

    private LinearLayout addRow(LinearLayout card, String title, String value,
                                Runnable action, boolean indent) {
        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        if (card.getChildCount() > 0) {
            View divider = new View(this);
            divider.setBackgroundColor(palette.divider);
            LinearLayout.LayoutParams dividerLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
            dividerLp.leftMargin = dp(16);
            dividerLp.rightMargin = dp(16);
            wrapper.addView(divider, dividerLp);
        }

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(48));
        row.setPadding(indent ? dp(30) : dp(16), 0, dp(14), 0);
        TextView label = new TextView(this);
        label.setText(title);
        label.setTextSize(15f);
        label.setTextColor(palette.text);
        row.addView(label, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView valueView = new TextView(this);
        valueView.setText(value);
        valueView.setTextSize(13f);
        valueView.setTextColor("开".equals(value) ? palette.accent : palette.subText);
        valueView.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        valueView.setSingleLine(true);
        valueView.setEllipsize(TextUtils.TruncateAt.END);
        valueView.setMaxWidth(dp(160));
        valueView.setPadding(dp(10), 0, 0, 0);
        row.addView(valueView);
        if (action != null) {
            TextView arrow = new TextView(this);
            arrow.setText("›");
            arrow.setTextSize(18f);
            arrow.setTextColor(palette.hintText);
            arrow.setPadding(dp(6), 0, 0, 0);
            arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            row.addView(arrow);

            row.setClickable(true);
            row.setFocusable(true);
            android.util.TypedValue selectable = new android.util.TypedValue();
            if (getTheme().resolveAttribute(
                    android.R.attr.selectableItemBackground, selectable, true)) {
                row.setBackgroundResource(selectable.resourceId);
            }
            row.setOnClickListener(v -> action.run());
        }
        wrapper.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        wrapper.setTag(valueView);
        card.addView(wrapper, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return wrapper;
    }

    private TextView valueAt(LinearLayout row) {
        Object tag = row.getTag();
        return tag instanceof TextView ? (TextView) tag : null;
    }

    private void setRowVisible(LinearLayout row, boolean visible) {
        if (row == null) return;
        row.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private void chooseVoiceEngine() {
        final String[] labels = {
                "SenseVoice",
                "X-ASR（480ms 流式，中英标点）",
                "TinyASR（中/英轻量语音包）"
        };
        final String[] values = {
                Prefs.VOICE_ENGINE_SENSEVOICE,
                Prefs.VOICE_ENGINE_XASR,
                Prefs.VOICE_ENGINE_TINYASR
        };
        String current = Prefs.getVoiceEngine(this);
        int checked = 1;
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(current)) {
                checked = i;
                break;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle("语音模型")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    Prefs.setVoiceEngine(this, values[which]);
                    if (voiceModelValue != null) voiceModelValue.setText(labels[which]);
                    if (values[which].equals(Prefs.VOICE_ENGINE_SENSEVOICE)
                            && !ModelStore.isInstalled(this, ModelCatalog.voiceMedium())) {
                        toast("SenseVoice 尚未下载，语音时会提示下载");
                    } else if (values[which].equals(Prefs.VOICE_ENGINE_XASR)
                            && !ModelStore.isInstalled(this, ModelCatalog.voiceBase())) {
                        toast("语音基础包尚未下载，语音时会提示下载");
                    } else if (values[which].equals(Prefs.VOICE_ENGINE_TINYASR)
                            && !ModelStore.isInstalled(
                                    this, ModelCatalog.tinyAsrBase())) {
                        toast("TinyASR 中/英轻量语音包尚未下载，语音时会提示下载");
                    }
                    dialog.dismiss();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private String packBaseLabel() {
        return Prefs.getModelPackBaseUrl(this).equals(Prefs.DEFAULT_MODEL_PACK_BASE_URL)
                ? "GitHub 默认" : "自定义";
    }

    private void updatePackBaseLabel() {
        if (packBaseValue != null) packBaseValue.setText(packBaseLabel());
    }

    private void chooseModelPackBaseUrl() {
        final EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setText(Prefs.getModelPackBaseUrl(this));
        input.setSelection(input.getText().length());
        LinearLayout wrap = new LinearLayout(this);
        wrap.setPadding(dp(20), dp(8), dp(20), 0);
        wrap.addView(input, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        new AlertDialog.Builder(this)
                .setTitle("模型包下载源")
                .setMessage("语音基础包与 SenseVoice 包会从这个目录下载。默认指向 GitHub Release；国内网络不稳定时可以换成可用的镜像目录。")
                .setView(wrap)
                .setPositiveButton("保存", (dialog, which) -> {
                    String value = input.getText().toString().trim();
                    if (!value.startsWith("http://") && !value.startsWith("https://")) {
                        toast("下载源需要以 http:// 或 https:// 开头");
                        return;
                    }
                    Prefs.setModelPackBaseUrl(this, value);
                    updatePackBaseLabel();
                    toast("下载源已保存");
                })
                .setNeutralButton("恢复默认", (dialog, which) -> {
                    Prefs.setModelPackBaseUrl(this, "");
                    updatePackBaseLabel();
                    toast("已恢复默认下载源");
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void chooseImeLm() {
        final String[] labels = {"关", "4M", "8M"};
        int checked = !Prefs.isImeLmEnabled(this) ? 0
                : (Prefs.IME_LM_MODEL_8M.equals(Prefs.getImeLmModel(this)) ? 2 : 1);
        new AlertDialog.Builder(this)
                .setTitle("候选重排模型（4M/8M，实验）")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    Prefs.setImeLmChoice(this, which != 0,
                            which == 2 ? Prefs.IME_LM_MODEL_8M : Prefs.IME_LM_MODEL_4M);
                    if (imeLmValue != null) imeLmValue.setText(labels[which]);
                    dialog.dismiss();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void chooseAutoPunctuation() {
        final String[] labels = {"关", "开"};
        int checked = Prefs.isSmartPunctuationEnabled(this) ? 1 : 0;
        new AlertDialog.Builder(this)
                .setTitle("智能标点")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    boolean enabled = which == 1;
                    Prefs.setSmartPunctuationEnabled(this, enabled);
                    if (autoPunctuationValue != null) autoPunctuationValue.setText(labels[which]);
                    setSmartPunctuationSubRowsVisible(enabled);
                    dialog.dismiss();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void setSmartPunctuationSubRowsVisible(boolean visible) {
        setRowVisible(smartPunctuationVoiceRow, visible);
        setRowVisible(smartPunctuationTitlesRow, visible);
        setRowVisible(smartPunctuationColonRow, visible);
        setRowVisible(smartPunctuationQuotesRow, visible);
        setRowVisible(smartPunctuationEllipsisRow, visible);
    }

    private void chooseSmartPunctuationVoice() {
        final String[] labels = {"关", "开"};
        int checked = Prefs.isSmartPunctuationVoiceEnabled(this) ? 1 : 0;
        new AlertDialog.Builder(this)
                .setTitle("语音输入后的标点识别")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    Prefs.setSmartPunctuationVoiceEnabled(this, which == 1);
                    if (smartPunctuationVoiceValue != null) {
                        smartPunctuationVoiceValue.setText(labels[which]);
                    }
                    dialog.dismiss();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void chooseSmartPunctuationTitles() {
        final String[] labels = {"关", "开"};
        int checked = Prefs.isSmartPunctuationTitlesEnabled(this) ? 1 : 0;
        new AlertDialog.Builder(this)
                .setTitle("书名号识别")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    Prefs.setSmartPunctuationTitlesEnabled(this, which == 1);
                    if (smartPunctuationTitlesValue != null) {
                        smartPunctuationTitlesValue.setText(labels[which]);
                    }
                    dialog.dismiss();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void chooseSmartPunctuationColon() {
        final String[] labels = {"关", "开"};
        int checked = Prefs.isSmartPunctuationColonEnabled(this) ? 1 : 0;
        new AlertDialog.Builder(this)
                .setTitle("冒号识别")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    Prefs.setSmartPunctuationColonEnabled(this, which == 1);
                    if (smartPunctuationColonValue != null) {
                        smartPunctuationColonValue.setText(labels[which]);
                    }
                    dialog.dismiss();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void chooseSmartPunctuationQuotes() {
        final String[] labels = {"关", "开"};
        int checked = Prefs.isSmartPunctuationQuotesEnabled(this) ? 1 : 0;
        new AlertDialog.Builder(this)
                .setTitle("双引号（对话）识别")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    Prefs.setSmartPunctuationQuotesEnabled(this, which == 1);
                    if (smartPunctuationQuotesValue != null) {
                        smartPunctuationQuotesValue.setText(labels[which]);
                    }
                    dialog.dismiss();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void chooseSmartPunctuationEllipsis() {
        final String[] labels = {"关", "开"};
        int checked = Prefs.isSmartPunctuationEllipsisEnabled(this) ? 1 : 0;
        new AlertDialog.Builder(this)
                .setTitle("省略号识别")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    Prefs.setSmartPunctuationEllipsisEnabled(this, which == 1);
                    if (smartPunctuationEllipsisValue != null) {
                        smartPunctuationEllipsisValue.setText(labels[which]);
                    }
                    dialog.dismiss();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void chooseSwipeDownHide() {
        final String[] labels = {"关", "开"};
        int checked = Prefs.isSwipeDownHideEnabled(this) ? 1 : 0;
        new AlertDialog.Builder(this)
                .setTitle("下滑收起键盘")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    Prefs.setSwipeDownHideEnabled(this, which == 1);
                    if (swipeDownValue != null) swipeDownValue.setText(labels[which]);
                    dialog.dismiss();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void chooseDeleteSwipe() {
        final String[] labels = {"关", "开"};
        int checked = Prefs.isDeleteSwipeUpEnabled(this) ? 1 : 0;
        new AlertDialog.Builder(this)
                .setTitle("删除键上滑删除")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    boolean enabled = which == 1;
                    Prefs.setDeleteSwipeUpEnabled(this, enabled);
                    if (deleteSwipeValue != null) deleteSwipeValue.setText(labels[which]);
                    setRowVisible(deleteScopeRow, enabled);
                    dialog.dismiss();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void chooseDeleteScope() {
        final String[] labels = {"光标前的内容（默认）", "输入框全部内容"};
        int checked = Prefs.isDeleteSwipeUpAllEnabled(this) ? 1 : 0;
        new AlertDialog.Builder(this)
                .setTitle("上滑删除范围")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    boolean all = which == 1;
                    Prefs.setDeleteSwipeUpAllEnabled(this, all);
                    if (deleteScopeValue != null) {
                        deleteScopeValue.setText(all ? "输入框全部内容" : "光标前的内容");
                    }
                    dialog.dismiss();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private String voiceDiagnosticSummary() {
        int count = VoiceDiagnostics.count(this);
        return count == 0 ? "暂无" : count + " 条 · 查看/复制";
    }

    private void showVoiceDiagnostics() {
        final String records = VoiceDiagnostics.load(this);
        if (records.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setTitle("语音诊断")
                    .setMessage("暂无语音诊断记录。\n\n先在键盘长按空格说几句，再回到这里查看。")
                    .setPositiveButton("知道了", null)
                    .show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("语音诊断（最近 " + VoiceDiagnostics.count(this) + " 条）")
                .setMessage(records)
                .setPositiveButton("复制", (dialog, which) -> copyVoiceDiagnostics(records))
                .setNeutralButton("清空", (dialog, which) -> {
                    VoiceDiagnostics.clear(this);
                    if (voiceDiagValue != null) {
                        voiceDiagValue.setText(voiceDiagnosticSummary());
                    }
                    toast("语音诊断已清空");
                })
                .setNegativeButton("关闭", null)
                .show();
    }

    private void copyVoiceDiagnostics(String records) {
        ClipboardManager clipboard =
                (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("墨海语音诊断", records));
        }
        toast("语音诊断已复制");
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void chooseHandModel() {
        final String[] labels = {
                "Handwritten（旧 NCNN，3755 字）",
                "ochwpro（新 ONNX，7356 字）"
        };
        final String[] values = {
                Prefs.HANDWRITING_LEGACY,
                Prefs.HANDWRITING_OCHWPRO
        };
        int checked = Prefs.HANDWRITING_LEGACY.equals(
                Prefs.getHandwritingModel(this)) ? 0 : 1;
        new AlertDialog.Builder(this)
                .setTitle("手写模型")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    Prefs.setHandwritingModel(this, values[which]);
                    handModelValue.setText(labels[which]);
                    dialog.dismiss();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
