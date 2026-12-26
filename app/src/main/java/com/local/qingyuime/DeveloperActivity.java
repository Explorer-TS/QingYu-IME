package com.local.qingyuime;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** Small developer-only page for testing selectable engine models. */
public final class DeveloperActivity extends Activity {
    private UiPalette palette;
    private TextView handModelValue;
    private TextView voiceModelValue;
    private TextView imeLmValue;
    private TextView autoPunctuationValue;
    private TextView voiceDiagValue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        boolean dark = Prefs.isDark(this);
        setTheme(dark ? android.R.style.Theme_DeviceDefault_NoActionBar
                : android.R.style.Theme_DeviceDefault_Light_NoActionBar);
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
        root.setPadding(dp(18), dp(22), dp(18), dp(24));
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);

        TextView title = new TextView(this);
        title.setText("开发者模式");
        title.setTextSize(26f);
        title.setTextColor(palette.text);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("测试选项，日常使用不需要改动");
        subtitle.setTextSize(12.5f);
        subtitle.setTextColor(palette.subText);
        subtitle.setPadding(0, dp(4), 0, dp(16));
        root.addView(subtitle);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundColor(palette.panelBg);
        card.setPadding(dp(14), dp(8), dp(14), dp(8));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), 0, dp(10));
        TextView label = new TextView(this);
        label.setText("手写模型测试");
        label.setTextSize(15f);
        label.setTextColor(palette.text);
        row.addView(label, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        handModelValue = new TextView(this);
        handModelValue.setText(Prefs.handwritingModelLabel(this));
        handModelValue.setTextSize(13f);
        handModelValue.setTextColor(palette.accent);
        handModelValue.setGravity(Gravity.END);
        row.addView(handModelValue);
        row.setClickable(true);
        row.setOnClickListener(v -> chooseHandModel());
        card.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout voiceRow = addRow(card, "语音模型测试",
                Prefs.voiceEngineLabel(this));
        voiceRow.setClickable(true);
        voiceRow.setOnClickListener(v -> chooseVoiceEngine());
        voiceModelValue = valueAt(card, 1);
        LinearLayout lmRow = addRow(card, "候选重排模型（4M，实验）",
                Prefs.isImeLmEnabled(this) ? "开" : "关");
        lmRow.setClickable(true);
        lmRow.setOnClickListener(v -> chooseImeLm());
        imeLmValue = valueAt(card, 2);
        LinearLayout autoPunctRow = addRow(card, "语音自动标点",
                Prefs.isVoiceAutoPunctuationEnabled(this) ? "开" : "关");
        autoPunctRow.setClickable(true);
        autoPunctRow.setOnClickListener(v -> chooseAutoPunctuation());
        autoPunctuationValue = valueAt(card, 3);
        LinearLayout diagRow = addRow(card, "语音诊断（最近记录）",
                voiceDiagnosticSummary());
        diagRow.setClickable(true);
        diagRow.setOnClickListener(v -> showVoiceDiagnostics());
        voiceDiagValue = valueAt(card, 4);
        root.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView note = new TextView(this);
        note.setText("手写切换后下一笔生效；语音切换后重新长按空格；4M 候选重排打开后会异步加载。MacBERT 语音上下文纠错暂时停用（会误改正确文字）。“语音自动标点”默认关：关时不做整段/末尾补标点，但每次语音输入仍调用模型判断上一段与当前段衔接处是否加标点；开启时整段补标点照常运行，下一次语音输入仍由边界模型重判上一句末尾的自动标点——不需要就删除，需要则按模型判定替换为逗号等标点并衔接。");
        note.setTextSize(12f);
        note.setTextColor(palette.subText);
        note.setPadding(dp(2), dp(10), dp(2), 0);
        note.setLineSpacing(0, 1.15f);
        root.addView(note);
    }

    private LinearLayout addRow(LinearLayout card, String title, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), 0, dp(10));
        TextView label = new TextView(this);
        label.setText(title);
        label.setTextSize(15f);
        label.setTextColor(palette.text);
        row.addView(label, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView valueView = new TextView(this);
        valueView.setText(value);
        valueView.setTextSize(13f);
        valueView.setTextColor(palette.accent);
        valueView.setGravity(Gravity.END);
        row.addView(valueView);
        card.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return row;
    }

    private TextView valueAt(LinearLayout card, int index) {
        ViewGroup row = (ViewGroup) card.getChildAt(index);
        return (TextView) row.getChildAt(1);
    }

    private void chooseVoiceEngine() {
        final String[] labels = {
                "SenseVoice",
                "X-ASR（480ms 流式，中英标点）"
        };
        final String[] values = {
                Prefs.VOICE_ENGINE_SENSEVOICE,
                Prefs.VOICE_ENGINE_XASR
        };
        int checked = Prefs.VOICE_ENGINE_XASR.equals(
                Prefs.getVoiceEngine(this)) ? 1 : 0;
        new AlertDialog.Builder(this)
                .setTitle("语音模型测试")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    Prefs.setVoiceEngine(this, values[which]);
                    if (voiceModelValue != null) voiceModelValue.setText(labels[which]);
                    dialog.dismiss();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void chooseImeLm() {
        final String[] labels = {"关", "开"};
        int checked = Prefs.isImeLmEnabled(this) ? 1 : 0;
        new AlertDialog.Builder(this)
                .setTitle("候选重排模型（4M，实验）")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    Prefs.setImeLmEnabled(this, which == 1);
                    if (imeLmValue != null) imeLmValue.setText(labels[which]);
                    dialog.dismiss();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void chooseAutoPunctuation() {
        final String[] labels = {"关", "开"};
        int checked = Prefs.isVoiceAutoPunctuationEnabled(this) ? 1 : 0;
        new AlertDialog.Builder(this)
                .setTitle("语音自动标点")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    Prefs.setVoiceAutoPunctuationEnabled(this, which == 1);
                    if (autoPunctuationValue != null) autoPunctuationValue.setText(labels[which]);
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
            clipboard.setPrimaryClip(ClipData.newPlainText("轻语语音诊断", records));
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
                .setTitle("手写模型测试")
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
