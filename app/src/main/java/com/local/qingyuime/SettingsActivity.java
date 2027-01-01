package com.local.qingyuime;

import android.app.Activity;
import android.Manifest;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.method.LinkMovementMethod;
import android.text.style.StyleSpan;
import android.text.util.Linkify;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import com.local.qingyuime.ime.ChineseLayout;
import com.local.qingyuime.ime.ImeView;
import com.local.qingyuime.ime.Page;
import com.local.qingyuime.ime.ShiftStateMachine;
import com.local.qingyuime.ime.UtilityAction;
import com.local.qingyuime.model.ModelCatalog;
import com.local.qingyuime.model.ModelStore;
import com.local.qingyuime.model.OfflineModel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Setup + test + keyboard appearance settings. The keyboard itself lives in
 * ImeService; this Activity only writes preferences and helps the user enable
 * and select the input method.
 */
public final class SettingsActivity extends Activity {
    private UiPalette p;
    private TextView statusView;
    private TextView statusDetail;
    private TextView statusHint;
    private LinearLayout statusCard;
    private Button enableButton;
    private Button pickButton;
    private EditText testInput;
    private static final String STATE_TEST_INPUT = "test_input_text";
    private TextView themeValue;
    private TextView heightValue;
    private SeekBar heightSeek;
    private TextView landscapeHeightValue;
    private SeekBar landscapeHeightSeek;
    private final TextView[] utilitySlotValues = new TextView[4];
    private final TextView[] topUtilitySlotValues = new TextView[6];
    private TextView voiceValue;
    private TextView voiceTierValue;
    private TextView micValue;
    private TextView customEmailValue;
    private TextView customWordValue;
    private TextView modelsValue;
    private TextView modeOrderValue;
    private TextView clipboardHintValue;
    private View heightPreviewPanel;
    private ImeView heightPreviewInline;
    private TextView heightPreviewLabel;
    private boolean heightPreviewLandscape;

    private static final String PRIVACY_TEXT =
            "拼音词库、输入记录、个性化词频、自动联想的“前字→后字”频率和手写识别都在本机处理，不联网上传。\n\n"
            + "只有主动下载语音或翻译模型时才会联网；下载后语音、翻译都在本机离线运行，录音、输入框文字和翻译内容不会发送到服务器。翻译只读取当前输入框内容。\n\n"
            + "剪贴板历史只保存在内存中，服务销毁后清空。密码/验证码输入框不显示、也不记录自动联想频率。\n\n"
            + "语音输入需要麦克风权限，录音只在本机识别，应用不会保存录音文件。";

    private static final String LICENSE_TEXT =
            "感谢以下开源项目与作者，本项目在实现中借鉴或使用了它们：\n\n"
            + "• 手写识别\n"
            + "  ochwpro  https://github.com/ximeiorg/ochwpro\n"
            + "  Handwritten  https://github.com/Ismantic/Handwritten\n"
            + "  NCNN  https://github.com/Tencent/ncnn\n"
            + "• 语音识别\n"
            + "  sherpa-onnx  https://github.com/k2-fsa/sherpa-onnx\n"
            + "  SenseVoice  https://github.com/FunAudioLLM/SenseVoice\n"
            + "  Vosk  https://github.com/alphacep/vosk-api\n"
            + "  X-ASR  https://github.com/Gilgamesh-J/X-ASR\n"
            + "  MacBERT4CSC  https://huggingface.co/shibing624/macbert4csc-base-chinese\n"
            + "  JNA  https://github.com/java-native-access/jna\n"
            + "  TinyASR  https://github.com/dkaraush/tinyasr\n"
            + "  TinyASR 模型  https://huggingface.co/TelegramMessenger/TinyASR\n"
            + "  tinyasr-android  https://github.com/imgndragon/tinyasr-android\n"
            + "• 语言检测\n"
            + "  fastText lid.176  https://github.com/facebookresearch/fastText\n"
            + "• 输入法语言模型\n"
            + "  chinese-ime-lm 4M/8M  https://github.com/metasequoiaime/chinese-ime-lm\n"
            + "• 离线翻译\n"
            + "  ONNX Runtime  https://github.com/microsoft/onnxruntime\n"
            + "  Opus-MT  https://github.com/Helsinki-NLP/Opus-MT\n"
            + "  Xenova  https://huggingface.co/Xenova/opus-mt-zh-en\n"
            + "  M2M100 Java 示例  https://github.com/nwdxlgzs/M2M100_418M_ONNX_Java_AndroidCoreCode\n"
            + "• 简繁转换\n"
            + "  OpenCC  https://github.com/BYVoid/OpenCC\n"
            + "  OpenCC4J  https://github.com/houbb/opencc4j\n"
            + "• 词库与纠错\n"
            + "  THUOCL  https://github.com/thunlp/THUOCL\n"
            + "  chinese-xinhua  https://github.com/pwxcoo/chinese-xinhua\n"
            + "  jieba  https://github.com/fxsjy/jieba\n"
            + "  pypinyin  https://github.com/mozillazg/python-pinyin\n"
            + "  pyspellchecker  https://github.com/barrust/pyspellchecker\n"
            + "  ECDICT  https://github.com/skywind3000/ECDICT\n"
            + "  high-frequency-vocabulary  https://github.com/arstgit/high-frequency-vocabulary\n"
            + "• 输入法码表\n"
            + "  Jackchows/Cangjie5  https://github.com/Jackchows/Cangjie5\n"
            + "  汉字笔顺数据  https://github.com/takushun-wu/han-ideographs-stroke-order\n"
            + "• 运行时\n"
            + "  Kotlin  https://github.com/JetBrains/kotlin\n\n"
            + "完整许可证与第三方声明见应用 assets/licenses/ 及项目 README。";

    private static final String RENAME_TEXT =
            "「墨海输入法」由「轻语输入法」（QingYu IME）官方更名而来，是同一个应用，"
            + "不是盗版、重打包或第三方改版。\n"
            + "包名 com.local.qingyuime 与签名保持不变，原有设置、自定义词、学习记录和模型下载"
            + "都继续有效，旧版用户可直接升级。";

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        final boolean dark = Prefs.isDark(this);
        setTheme(dark ? R.style.MohaiThemeDark : R.style.MohaiThemeLight);
        p = UiPalette.of(dark);
        super.onCreate(savedInstanceState);
        applySystemBars();
        getWindow().setBackgroundDrawable(new ColorDrawable(p.windowBg));
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                | WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);
        buildUi();
        if (savedInstanceState != null && testInput != null) {
            String saved = savedInstanceState.getString(STATE_TEST_INPUT);
            if (saved != null) testInput.setText(saved);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (testInput != null) {
            outState.putString(STATE_TEST_INPUT, testInput.getText().toString());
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

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(p.windowBg);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(28));
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(p.windowBg);
        frame.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(frame);

        // ---- clean modern header: quiet app name + simple page title ----
        TextView appLabel = new TextView(this);
        appLabel.setText("墨海输入法");
        appLabel.setTextSize(13f);
        appLabel.setTextColor(p.subText);
        appLabel.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        appLabel.setLetterSpacing(0.04f);
        appLabel.setPadding(0, 0, 0, dp(6));
        root.addView(appLabel);

        TextView title = new TextView(this);
        title.setText("设置");
        title.setTextSize(30f);
        title.setTextColor(p.text);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setPadding(0, 0, 0, dp(18));
        root.addView(title);

        // ---- developer mode (original top position) ----
        LinearLayout developerCard = card();
        TextView developerValue = valueView();
        developerValue.setText("进入");
        addSettingRow(developerCard, "开发者模式", developerValue,
                () -> startActivity(new Intent(this, DeveloperActivity.class)));
        root.addView(developerCard, cardParams());

        // ---- status card, setup buttons and a short hint ----
        buildStatusArea(root);

        // ---- typing test (original position, right after setup) ----
        addInputTestCard(root);

        // ---- custom input ----
        LinearLayout customCard = card();
        addHeading(customCard, "自定义输入");
        customEmailValue = valueView();
        addSettingRow(customCard, "自定义邮箱", customEmailValue, this::editCustomEmails);
        customWordValue = valueView();
        addSettingRow(customCard, "自定义词汇", customWordValue, this::editCustomWords);
        root.addView(customCard, cardParams());

        // ---- appearance + keyboard settings card (voice stays merged) ----
        LinearLayout settingsCard = card();
        addHeading(settingsCard, "外观与键盘");

        themeValue = valueView();
        addSettingRow(settingsCard, "外观模式", themeValue, this::chooseThemeMode);

        heightValue = valueView();
        addSettingRow(settingsCard, "竖屏键盘高度", heightValue, null);
        heightSeek = new SeekBar(this);
        heightSeek.setMax((Prefs.maxHeight(false) - Prefs.minHeight(false)) / Prefs.HEIGHT_STEP);
        heightSeek.setProgress((Prefs.getHeightPercent(this, false) - Prefs.minHeight(false))
                / Prefs.HEIGHT_STEP);
        heightSeek.setProgressTintList(ColorStateList.valueOf(p.accent));
        heightSeek.setThumbTintList(ColorStateList.valueOf(p.accent));
        heightSeek.setProgressBackgroundTintList(ColorStateList.valueOf(p.divider));
        heightSeek.setContentDescription("竖屏键盘高度");
        heightSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int percent = Prefs.minHeight(false) + progress * Prefs.HEIGHT_STEP;
                heightValue.setText(percent + "%");
                Prefs.setHeightPercent(SettingsActivity.this, percent, false);
                if (fromUser) updateInlineHeightPreview(false, percent);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                showInlineHeightPreview(false, Prefs.getHeightPercent(SettingsActivity.this, false));
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        settingsCard.addView(heightSeek, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        landscapeHeightValue = valueView();
        addSettingRow(settingsCard, "横屏键盘高度", landscapeHeightValue, null);
        landscapeHeightSeek = new SeekBar(this);
        landscapeHeightSeek.setMax((Prefs.maxHeight(true) - Prefs.minHeight(true))
                / Prefs.HEIGHT_STEP);
        landscapeHeightSeek.setProgress((Prefs.getHeightPercent(this, true) - Prefs.minHeight(true))
                / Prefs.HEIGHT_STEP);
        landscapeHeightSeek.setProgressTintList(ColorStateList.valueOf(p.accent));
        landscapeHeightSeek.setThumbTintList(ColorStateList.valueOf(p.accent));
        landscapeHeightSeek.setProgressBackgroundTintList(ColorStateList.valueOf(p.divider));
        landscapeHeightSeek.setContentDescription("横屏键盘高度");
        landscapeHeightSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int percent = Prefs.minHeight(true) + progress * Prefs.HEIGHT_STEP;
                landscapeHeightValue.setText(percent + "%");
                Prefs.setHeightPercent(SettingsActivity.this, percent, true);
                if (fromUser) updateInlineHeightPreview(true, percent);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                showInlineHeightPreview(true, Prefs.getHeightPercent(SettingsActivity.this, true));
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        settingsCard.addView(landscapeHeightSeek, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        addSubheading(settingsCard, "语音与模型");
        micValue = valueView();
        addSettingRow(settingsCard, "麦克风权限", micValue, this::requestMicPermission);
        voiceValue = valueView();
        addSettingRow(settingsCard, "语音识别语言", voiceValue, this::chooseVoiceLanguage);
        voiceTierValue = valueView();
        addSettingRow(settingsCard, "语音模型档位", voiceTierValue, this::chooseVoiceTier);
        modelsValue = valueView();
        addSettingRow(settingsCard, "语音与翻译模型", modelsValue, this::openModelManager);

        addSubheading(settingsCard, "上方功能键（6个）");
        String[] topTitles = {
                "上方功能键 1（最左）", "上方功能键 2", "上方功能键 3",
                "上方功能键 4", "上方功能键 5", "上方功能键 6（最右）"
        };
        for (int i = 0; i < 6; i++) {
            final int slot = i;
            topUtilitySlotValues[i] = valueView();
            addSettingRow(settingsCard, topTitles[i], topUtilitySlotValues[i],
                    () -> chooseTopUtilityAction(slot));
        }
        Button resetTopSlots = makeButton("恢复默认顶部功能键", false);
        resetTopSlots.setOnClickListener(v -> {
            Prefs.resetTopUtilitySlots(this);
            refreshSettingValues();
        });
        LinearLayout.LayoutParams resetTopLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        resetTopLp.topMargin = dp(6);
        resetTopLp.bottomMargin = dp(2);
        settingsCard.addView(resetTopSlots, resetTopLp);

        addSubheading(settingsCard, "复制粘贴提示");
        clipboardHintValue = valueView();
        addSettingRow(settingsCard, "复制后显示粘贴提示", clipboardHintValue,
                this::toggleClipboardPasteHint);

        addSubheading(settingsCard, "下方功能键");
        String[] slotTitles = {
                "下方功能键 1（左）", "下方功能键 2（左）",
                "下方功能键 3（右）", "下方功能键 4（右）"
        };
        for (int i = 0; i < 4; i++) {
            final int slot = i;
            utilitySlotValues[i] = valueView();
            addSettingRow(settingsCard, slotTitles[i], utilitySlotValues[i],
                    () -> chooseUtilityAction(slot));
        }
        Button resetSlots = makeButton("恢复默认底部功能键", false);
        resetSlots.setOnClickListener(v -> {
            Prefs.resetUtilitySlots(this);
            refreshSettingValues();
        });
        LinearLayout.LayoutParams resetLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        resetLp.topMargin = dp(6);
        resetLp.bottomMargin = dp(2);
        settingsCard.addView(resetSlots, resetLp);

        addSubheading(settingsCard, "输入模式");
        modeOrderValue = valueView();
        addSettingRow(settingsCard, "输入模式切换顺序", modeOrderValue, this::editInputModeOrder);
        root.addView(settingsCard, cardParams());

        // ---- about: compact single-line entries; long text lives in dialogs ----
        LinearLayout aboutCard = card();
        addHeading(aboutCard, "关于");
        addSettingRow(aboutCard, "基础使用说明", null, this::showGuideDialog);
        addSettingRow(aboutCard, "隐私说明", null,
                () -> showTextDialog("隐私说明", PRIVACY_TEXT, false));
        addSettingRow(aboutCard, "开源许可与致谢", null,
                () -> showTextDialog("开源许可与致谢", LICENSE_TEXT, true));
        addSettingRow(aboutCard, "关于改名", null,
                () -> showTextDialog("关于改名", RENAME_TEXT, false));
        root.addView(aboutCard, cardParams());

        TextView footer = new TextView(this);
        String version = appVersionName();
        footer.setText("墨海输入法（原名：轻语输入法）"
                + (version.isEmpty() ? "" : "\n版本 " + version));
        footer.setTextSize(11.5f);
        footer.setTextColor(p.hintText);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(6), 0, 0);
        root.addView(footer);

        buildInlineHeightPreview(frame);
        refreshSettingValues();
        refreshStatus();
    }

    private void addInputTestCard(LinearLayout root) {
        LinearLayout testCard = card();
        addHeading(testCard, "打字测试");

        final EditText input = new EditText(this);
        input.setHint("点「开始测试」或直接点这里输入…");
        input.setTextSize(18f);
        input.setTextColor(p.text);
        input.setHintTextColor(p.subText);
        input.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setSingleLine(false);
        input.setMinLines(3);
        input.setPadding(dp(12), dp(10), dp(12), dp(10));
        input.setBackground(rounded(p.inputBg, p.inputStroke, 10f));
        input.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        testInput = input;
        testCard.addView(input);

        LinearLayout testButtons = new LinearLayout(this);
        testButtons.setOrientation(LinearLayout.HORIZONTAL);
        testButtons.setPadding(0, dp(10), 0, 0);
        Button start = makeButton("开始测试", true);
        start.setOnClickListener(v -> {
            input.requestFocus();
            if (input.getText() != null) {
                input.setSelection(input.getText().length());
            }
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showSoftInput(input, InputMethodManager.SHOW_IMPLICIT);
            if (!isOurImeCurrent()) {
                toast("当前输入法还不是墨海输入法，请先启用并选择它");
            }
        });
        Button clear = makeButton("清空", false);
        clear.setOnClickListener(v -> input.setText(""));
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp1.rightMargin = dp(8);
        testButtons.addView(start, lp1);
        testButtons.addView(clear, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        testCard.addView(testButtons);
        root.addView(testCard, cardParams());
    }

    private void editInputModeOrder() {
        final List<ChineseLayout> current = new ArrayList<>(Prefs.getInputModeOrder(this));
        final List<ChineseLayout> rowOrder = new ArrayList<>(current);
        for (ChineseLayout mode : Prefs.INPUT_MODES) {
            if (!rowOrder.contains(mode)) rowOrder.add(mode);
        }
        final Set<ChineseLayout> enabled = new HashSet<>(current);

        final LinearLayout modeList = new LinearLayout(this);
        modeList.setOrientation(LinearLayout.VERTICAL);
        modeList.setPadding(dp(20), dp(8), dp(20), dp(4));
        final Runnable[] render = new Runnable[1];
        render[0] = () -> {
            modeList.removeAllViews();
            for (int i = 0; i < rowOrder.size(); i++) {
                final int position = i;
                final ChineseLayout mode = rowOrder.get(i);
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                CheckBox check = new CheckBox(this);
                check.setText(Prefs.inputModeLabel(mode));
                check.setTextColor(p.text);
                check.setTextSize(14f);
                check.setChecked(enabled.contains(mode));
                check.setOnCheckedChangeListener((buttonView, isChecked) -> {
                    if (isChecked) enabled.add(mode);
                    else enabled.remove(mode);
                });
                row.addView(check, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                Button up = smallArrowButton("↑");
                up.setEnabled(position > 0);
                up.setOnClickListener(v -> {
                    if (position > 0) {
                        Collections.swap(rowOrder, position, position - 1);
                        render[0].run();
                    }
                });
                Button down = smallArrowButton("↓");
                down.setEnabled(position < rowOrder.size() - 1);
                down.setOnClickListener(v -> {
                    if (position < rowOrder.size() - 1) {
                        Collections.swap(rowOrder, position, position + 1);
                        render[0].run();
                    }
                });
                row.addView(up, new LinearLayout.LayoutParams(dp(38), dp(34)));
                LinearLayout.LayoutParams downLp = new LinearLayout.LayoutParams(dp(38), dp(34));
                downLp.leftMargin = dp(4);
                row.addView(down, downLp);
                modeList.addView(row, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
        };
        render[0].run();

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("输入模式")
                .setMessage("勾选要启用的输入模式，用 ↑↓ 调整切换顺序；至少保留一个。")
                .setView(modeList)
                .setPositiveButton("保存", null)
                .setNegativeButton("取消", null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    List<ChineseLayout> save = new ArrayList<>();
                    for (ChineseLayout mode : rowOrder) {
                        if (enabled.contains(mode)) save.add(mode);
                    }
                    if (save.isEmpty()) {
                        Toast.makeText(this, "至少保留一个输入模式", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    StringBuilder raw = new StringBuilder();
                    for (ChineseLayout mode : save) {
                        if (raw.length() > 0) raw.append('\n');
                        raw.append(mode.name());
                    }
                    Prefs.setInputModeOrder(this, raw.toString());
                    refreshSettingValues();
                    dialog.dismiss();
                }));
        dialog.show();
    }

    private Button smallArrowButton(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextSize(15f);
        button.setTextColor(p.buttonText);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setPadding(0, 0, 0, 0);
        button.setBackground(rounded(p.buttonBg, p.buttonStroke, 8f));
        return button;
    }

    private void editCustomEmails() {
        final EditText edit = new EditText(this);
        edit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        edit.setMinLines(4);
        edit.setMaxLines(10);
        edit.setTextColor(p.text);
        edit.setHintTextColor(p.subText);
        edit.setHint("每行一个，例如 me@example.com 或 example.com");
        edit.setText(TextUtils.join("\n", Prefs.getCustomEmails(this)));
        new AlertDialog.Builder(this)
                .setTitle("自定义邮箱")
                .setMessage("填写邮箱地址或域名；输入 @ 后优先显示，选过一次后按正常次数排序。")
                .setView(edit)
                .setPositiveButton("保存", (dialog, which) -> {
                    Prefs.setCustomEmails(this, edit.getText().toString());
                    refreshSettingValues();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void editCustomWords() {
        final EditText edit = new EditText(this);
        edit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        edit.setMinLines(4);
        edit.setMaxLines(10);
        edit.setTextColor(p.text);
        edit.setHintTextColor(p.subText);
        edit.setHint("每行一个中文词或短语，例如 墨海输入法");
        edit.setText(TextUtils.join("\n", Prefs.getCustomWords(this)));
        new AlertDialog.Builder(this)
                .setTitle("自定义词汇")
                .setMessage("每行一个；输入对应拼音或九键时优先显示，使用一次后转为正常词频并参与联想。")
                .setView(edit)
                .setPositiveButton("保存", (dialog, which) -> {
                    Prefs.setCustomWords(this, edit.getText().toString());
                    refreshSettingValues();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void refreshSettingValues() {
        themeValue.setText(Prefs.themeLabel(this));
        heightValue.setText(Prefs.getHeightPercent(this, false) + "%");
        if (heightSeek != null) heightSeek.setProgress((Prefs.getHeightPercent(this, false)
                - Prefs.minHeight(false)) / Prefs.HEIGHT_STEP);
        landscapeHeightValue.setText(Prefs.getHeightPercent(this, true) + "%");
        if (landscapeHeightSeek != null) landscapeHeightSeek.setProgress(
                (Prefs.getHeightPercent(this, true) - Prefs.minHeight(true))
                        / Prefs.HEIGHT_STEP);
        for (int i = 0; i < 4; i++) {
            utilitySlotValues[i].setText(Prefs.getUtilitySlot(this, i).label);
        }
        for (int i = 0; i < topUtilitySlotValues.length; i++) {
            if (topUtilitySlotValues[i] != null) {
                topUtilitySlotValues[i].setText(Prefs.getTopUtilitySlot(this, i).label);
            }
        }
        voiceValue.setText(Prefs.VOICE_LANGUAGES[Prefs.getVoiceLanguageIndex(this)]);
        if (voiceTierValue != null) {
            voiceTierValue.setText(Prefs.VOICE_TIER_LABELS[Prefs.getVoiceTierIndex(this)]);
        }
        boolean mic = checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
        micValue.setText(mic ? "已允许" : "未允许");
        if (customEmailValue != null) {
            int n = Prefs.getCustomEmails(this).size();
            customEmailValue.setText(n == 0 ? "未设置" : n + " 条");
        }
        if (customWordValue != null) {
            int n = Prefs.getCustomWords(this).size();
            customWordValue.setText(n == 0 ? "未设置" : n + " 条");
        }
        if (modeOrderValue != null) {
            List<ChineseLayout> modes = Prefs.getInputModeOrder(this);
            StringBuilder order = new StringBuilder();
            for (ChineseLayout mode : modes) {
                if (order.length() > 0) order.append(" → ");
                order.append(Prefs.inputModeLabel(mode));
            }
            modeOrderValue.setText(order.toString());
        }
        if (clipboardHintValue != null) {
            clipboardHintValue.setText(Prefs.isClipboardPasteHintEnabled(this) ? "开启" : "关闭");
        }
    }

    private void toggleClipboardPasteHint() {
        boolean enabled = !Prefs.isClipboardPasteHintEnabled(this);
        Prefs.setClipboardPasteHintEnabled(this, enabled);
        refreshSettingValues();
        Toast.makeText(this, enabled ? "已开启复制后粘贴提示" : "已关闭复制后粘贴提示",
                Toast.LENGTH_SHORT).show();
    }

    private void buildInlineHeightPreview(FrameLayout host) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(rounded(p.panelBg, p.cardStroke, 12f));
        panel.setPadding(dp(8), dp(6), dp(8), dp(8));
        panel.setElevation(dp(8));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        heightPreviewLabel = new TextView(this);
        heightPreviewLabel.setTextColor(p.text);
        heightPreviewLabel.setTextSize(13f);
        header.addView(heightPreviewLabel, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button close = new Button(this);
        close.setText("收起");
        close.setAllCaps(false);
        close.setTextSize(12f);
        close.setTextColor(p.buttonText);
        close.setMinWidth(0);
        close.setMinimumWidth(0);
        close.setPadding(0, 0, 0, 0);
        close.setBackground(rounded(p.buttonBg, p.buttonStroke, 8f));
        close.setOnClickListener(v -> panel.setVisibility(View.GONE));
        header.addView(close, new LinearLayout.LayoutParams(dp(56), dp(32)));
        panel.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        heightPreviewInline = new ImeView(this, p);
        heightPreviewInline.setMode(Page.CN_QWERTY, false, ChineseLayout.QWERTY,
                ShiftStateMachine.OFF, 0);
        heightPreviewInline.setHeightScale(Prefs.heightScale(this, false));
        panel.addView(heightPreviewInline, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM);
        lp.setMargins(dp(10), 0, dp(10), dp(10));
        host.addView(panel, lp);
        panel.setVisibility(View.GONE);
        heightPreviewPanel = panel;
    }

    private void showInlineHeightPreview(boolean landscape, int percent) {
        boolean currentLandscape = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        if (currentLandscape != landscape) {
            Toast.makeText(this, landscape
                    ? "请先把手机旋转到横屏，再调整横屏键盘高度"
                    : "请先把手机旋转到竖屏，再调整竖屏键盘高度",
                    Toast.LENGTH_LONG).show();
            return;
        }
        if (heightPreviewPanel == null || heightPreviewInline == null) return;
        heightPreviewLandscape = landscape;
        heightPreviewLabel.setText("键盘高度预览 · " + (landscape ? "横屏" : "竖屏")
                + " " + percent + "%");
        heightPreviewInline.setHeightScale(Prefs.heightScaleForPercent(percent, landscape));
        heightPreviewPanel.setVisibility(View.VISIBLE);
        heightPreviewPanel.bringToFront();
    }

    private void updateInlineHeightPreview(boolean landscape, int percent) {
        if (heightPreviewPanel == null || heightPreviewInline == null
                || heightPreviewPanel.getVisibility() != View.VISIBLE
                || heightPreviewLandscape != landscape) return;
        heightPreviewLabel.setText("键盘高度预览 · " + (landscape ? "横屏" : "竖屏")
                + " " + percent + "%");
        heightPreviewInline.setHeightScale(Prefs.heightScaleForPercent(percent, landscape));
    }

    private void requestMicPermission() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "麦克风权限已允许", Toast.LENGTH_SHORT).show();
            return;
        }
        requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 5101);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        refreshSettingValues();
        if (requestCode == 5101) {
            boolean granted = grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            Toast.makeText(this, granted ? "麦克风权限已允许" : "麦克风权限未允许",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void chooseVoiceLanguage() {
        int current = Prefs.getVoiceLanguageIndex(this);
        new AlertDialog.Builder(this)
                .setTitle("语音识别语言")
                .setSingleChoiceItems(Prefs.VOICE_LANGUAGES, current, (dialog, which) -> {
                    Prefs.setVoiceLanguageIndex(this, which);
                    dialog.dismiss();
                    refreshSettingValues();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void chooseVoiceTier() {
        int current = Prefs.getVoiceTierIndex(this);
        new AlertDialog.Builder(this)
                .setTitle("语音模型档位")
                .setSingleChoiceItems(Prefs.VOICE_TIER_LABELS, current, (dialog, which) -> {
                    Prefs.setVoiceTierIndex(this, which);
                    dialog.dismiss();
                    refreshSettingValues();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void openModelManager() {
        startActivity(new Intent(this, ModelManagerActivity.class));
    }

    private void refreshModelManagerStatus() {
        if (modelsValue == null) return;
        OfflineModel base = ModelCatalog.voiceBase();
        boolean installed = base != null && ModelStore.isInstalled(this, base);
        modelsValue.setText(installed ? "下载 / 删除" : "语音包未下载");
    }

    private void maybeShowOnboarding() {
        if (Prefs.isOnboardingShown(this)) return;
        if (Prefs.isVoicePackPromptShown(this)) {
            // Existing installs already saw the old voice-pack prompt; do not
            // surprise them with the full first-run guide after an update.
            Prefs.setOnboardingShown(this, true);
            return;
        }
        Prefs.setOnboardingShown(this, true);
        Prefs.setVoicePackPromptShown(this, true);
        try {
            startActivity(new Intent(this, OnboardingActivity.class));
        } catch (Throwable ignored) {
            // The setup page remains usable even if the guide cannot open.
        }
    }

    private TextView valueView() {
        TextView tv = new TextView(this);
        tv.setTextColor(p.accent);
        tv.setTextSize(13.5f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tv.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setMaxWidth(dp(150));
        return tv;
    }

    private void addSettingRow(LinearLayout parent, String title, TextView value, Runnable action) {
        if (parent.getChildCount() > 0
                && !"heading".equals(parent.getChildAt(parent.getChildCount() - 1).getTag())) {
            addDivider(parent);
        }
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(48));
        row.setPadding(dp(2), dp(9), dp(2), dp(9));
        TextView label = new TextView(this);
        label.setText(title);
        label.setTextColor(p.text);
        label.setTextSize(14.5f);
        row.addView(label, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (value != null) {
            row.addView(value, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        if (action != null) {
            TextView chevron = new TextView(this);
            chevron.setText("›");
            chevron.setTextSize(19f);
            chevron.setTextColor(p.hintText);
            chevron.setGravity(Gravity.CENTER_VERTICAL);
            chevron.setIncludeFontPadding(false);
            LinearLayout.LayoutParams chevronLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            chevronLp.leftMargin = dp(6);
            row.addView(chevron, chevronLp);
            row.setClickable(true);
            row.setFocusable(true);
            TypedValue selectable = new TypedValue();
            if (getTheme().resolveAttribute(
                    android.R.attr.selectableItemBackground, selectable, true)) {
                row.setBackgroundResource(selectable.resourceId);
            }
            row.setOnClickListener(v -> action.run());
        }
        parent.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void addDivider(LinearLayout parent) {
        View divider = new View(this);
        divider.setBackgroundColor(p.cardStroke);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
        parent.addView(divider, lp);
    }

    private void addHeading(LinearLayout parent, String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(16.5f);
        tv.setTextColor(p.text);
        tv.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        tv.setPadding(0, 0, 0, dp(8));
        tv.setTag("heading");
        parent.addView(tv);
    }

    private void addSubheading(LinearLayout parent, String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(13.5f);
        tv.setTextColor(p.accent);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tv.setPadding(0, dp(14), 0, dp(6));
        tv.setTag("heading");
        parent.addView(tv);
    }

    private void buildStatusArea(LinearLayout root) {
        statusCard = card();
        statusCard.setPadding(dp(20), dp(18), dp(20), dp(16));
        statusCard.setElevation(dp(2));

        TextView eyebrow = new TextView(this);
        eyebrow.setText("输入法状态");
        eyebrow.setTextSize(12f);
        eyebrow.setTextColor(p.accent);
        eyebrow.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        eyebrow.setLetterSpacing(0.08f);
        statusCard.addView(eyebrow);

        statusView = new TextView(this);
        statusView.setText("正在检查输入法状态…");
        statusView.setTextSize(21f);
        statusView.setTextColor(p.text);
        statusView.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        statusView.setPadding(0, dp(6), 0, 0);
        statusCard.addView(statusView);

        statusDetail = new TextView(this);
        statusDetail.setTextSize(13.5f);
        statusDetail.setTextColor(p.subText);
        statusDetail.setPadding(0, dp(4), 0, 0);
        statusDetail.setLineSpacing(dp(1), 1.18f);
        statusCard.addView(statusDetail);

        enableButton = makeButton("启用墨海输入法", true);
        enableButton.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS));
            } catch (Throwable t) {
                toast("无法打开输入法设置：" + t.getClass().getSimpleName());
            }
        });
        LinearLayout.LayoutParams enableLp = buttonParams();
        enableLp.topMargin = dp(12);
        statusCard.addView(enableButton, enableLp);

        pickButton = makeButton("选择当前输入法", true);
        pickButton.setOnClickListener(v -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showInputMethodPicker();
        });
        LinearLayout.LayoutParams pickLp = buttonParams();
        pickLp.topMargin = dp(12);
        statusCard.addView(pickButton, pickLp);

        statusHint = new TextView(this);
        statusHint.setText("启用或切换后返回本页，状态会自动刷新。");
        statusHint.setTextSize(12.5f);
        statusHint.setTextColor(p.subText);
        statusHint.setPadding(0, dp(4), 0, 0);
        statusHint.setLineSpacing(dp(1), 1.18f);
        statusCard.addView(statusHint);

        root.addView(statusCard, cardParams());
    }

    private void chooseThemeMode() {
        final int[] modes = {Prefs.THEME_SYSTEM, Prefs.THEME_LIGHT, Prefs.THEME_DARK};
        final String[] labels = {"跟随系统（浅色/深色自动切换）", "浅色", "深色"};
        int checked = Prefs.getThemeMode(this);
        new AlertDialog.Builder(this)
                .setTitle("外观模式")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    Prefs.setThemeMode(this, modes[which]);
                    dialog.dismiss();
                    recreate();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void chooseUtilityAction(final int slot) {
        List<UtilityAction> selectable = new ArrayList<>();
        for (UtilityAction value : UtilityAction.values()) selectable.add(value);
        final UtilityAction[] values = selectable.toArray(new UtilityAction[0]);
        String[] labels = new String[values.length];
        for (int i = 0; i < values.length; i++) labels[i] = values[i].label;
        UtilityAction current = Prefs.getUtilitySlot(this, slot);
        int checked = 0;
        for (int i = 0; i < values.length; i++) {
            if (values[i] == current) {
                checked = i;
                break;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle("底部功能键 " + (slot + 1))
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    Prefs.setUtilitySlot(this, slot, values[which]);
                    dialog.dismiss();
                    refreshSettingValues();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void chooseTopUtilityAction(final int slot) {
        final UtilityAction[] values = UtilityAction.values();
        String[] labels = new String[values.length];
        for (int i = 0; i < values.length; i++) labels[i] = values[i].label;
        UtilityAction current = Prefs.getTopUtilitySlot(this, slot);
        int checked = 0;
        for (int i = 0; i < values.length; i++) {
            if (values[i] == current) {
                checked = i;
                break;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle("上方功能键 " + (slot + 1))
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    Prefs.setTopUtilitySlot(this, slot, values[which]);
                    dialog.dismiss();
                    refreshSettingValues();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(16), dp(18), dp(16));
        card.setBackground(rounded(p.cardBg, p.cardStroke, 16f));
        card.setElevation(dp(1));
        return card;
    }

    private LinearLayout.LayoutParams cardParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(14);
        return lp;
    }

    private LinearLayout.LayoutParams buttonParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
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
        button.setMinHeight(dp(48));
        button.setMinimumHeight(dp(48));
        button.setPadding(dp(14), dp(10), dp(14), dp(10));
        button.setStateListAnimator(null);
        return button;
    }

    private GradientDrawable rounded(int fill, int stroke, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radiusDp));
        d.setStroke(Math.max(1, dp(1)), stroke);
        return d;
    }

    private void showGuideDialog() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(12), dp(20), dp(8));
        addBasicGuide(content);
        scroll.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        new AlertDialog.Builder(this)
                .setTitle("基础使用说明")
                .setView(scroll)
                .setPositiveButton("关闭", null)
                .show();
    }

    private void showTextDialog(String title, String text, boolean linkify) {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        TextView body = new TextView(this);
        body.setText(text);
        body.setTextSize(14f);
        body.setTextColor(p.text);
        body.setLineSpacing(dp(2), 1.25f);
        body.setPadding(dp(20), dp(12), dp(20), dp(8));
        if (linkify) {
            body.setAutoLinkMask(Linkify.WEB_URLS);
            body.setMovementMethod(LinkMovementMethod.getInstance());
        }
        scroll.addView(body, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(scroll)
                .setPositiveButton("关闭", null)
                .show();
    }

    private void addBasicGuide(LinearLayout parent) {
        TextView intro = new TextView(this);
        intro.setText("启用并设为当前输入法后，在任意输入框都能使用。下面按使用场景说明常用操作。");
        intro.setTextSize(13f);
        intro.setTextColor(p.subText);
        intro.setLineSpacing(dp(1), 1.18f);
        intro.setPadding(0, 0, 0, dp(2));
        parent.addView(intro);

        addSubheading(parent, "几个独特用法");
        addBullet(parent, "**任意输入键按住向下拉**：直接收起键盘；**按住删除键向上滑**：删除光标前的全部内容。");
        addBullet(parent, "**复制键没有选中文字时**：默认复制当前输入框的全部文本。");
        addBullet(parent, "**等号键**：先输出等号；再按一次等号，会对前面的算式进行计算并追加结果。");
        addBullet(parent, "**撤回键**：按动作顺序撤销最近输入——普通空格可先撤回，删除内容随后恢复。");

        addSubheading(parent, "一、开始使用");
        addBullet(parent, "首次安装打开设置页会进入两步新手指引：选择要下载的语音/翻译模型，勾选要启用的输入法并调整切换顺序；之后可在本页随时修改，旧版升级不会重复弹出。");
        addBullet(parent, "在系统输入法列表中启用「墨海输入法」并设为当前输入法后，点任意输入框即可输入；本页状态卡会显示是否已启用、是否为当前输入法。");
        addBullet(parent, "中文拼音输入时点候选上屏；26 键全拼在拼音未选时按空格保留已输入的英文字母并补空格，切换到英文时未完成的字母也原样提交；没有拼音时空格仍是空格，长按空格开始语音。");
        addBullet(parent, "开发者模式可切换手写模型（Handwritten / ochwpro）、语音引擎（X-ASR / TinyASR / SenseVoice）和候选重排（关 / 4M / 8M，默认 4M）。");

        addSubheading(parent, "二、中文输入");
        addBullet(parent, "26 键输入全拼；整串拼音不是已知词时按词或音节分段给出候选，最多显示 100 个。九键按 2–9 输入拼音，支持词组和逐字选择。");
        addBullet(parent, "仓颉为 26 键布局，键帽只显示仓颉字根，Z 位改为「重」清空编码；笔画为四行布局；摩斯顶部为左右点/横大键，逗号键长按并左右滑动可选五种标点，默认输出英文，点「中/英」切换到中文。");
        addBullet(parent, "手写默认 Handwritten（3755 字），可在开发者模式切到 ochwpro（7356 字）；最多给出 16 个候选，抬笔约 1 秒后墨迹自动淡出清空。");
        addBullet(parent, "候选会结合光标前后的文字和本机使用习惯，提交汉字后直接显示下一个字；移动光标或退格会更新，空格、标点等会断开。");
        addBullet(parent, "个性化学习：手工添加到「自定义词汇」的词首次即优先；词库里没有的生词第一次只暂存计数，第二次输入后才加入个性化词库。");
        addBullet(parent, "纠错支持前后鼻音互推、漏打、错打和相邻字母打反；英文输入会给出拼写纠正与补全。拼音行可点按或拖动放置光标后再修改，九键同样支持。");

        addSubheading(parent, "三、英文、标点与编辑");
        addBullet(parent, "英文 QWERTY：当前单词和补全预测合并显示，已匹配字母加粗，预测后缀用灰蓝强调色；空格结束当前单词，输入与预测不一致时只输入用户输入的词。");
        addBullet(parent, "⇧ 单击下一个字母大写、双击大写锁定、再点取消；删除短按一字、长按连续删除；任意输入键向下滑可收起键盘，按住删除键向上滑可删除光标前全部内容（开发者模式可分别开关）。");
        addBullet(parent, "符号页按常用、中文、英文、网络分类；123 进入数字输入；等号连按两次计算前面的算式；编辑器请求「完成」时统一显示「回车」并插入换行。");
        addBullet(parent, "输入 @ 后会列出常用邮箱后缀，选得越多越靠前；「自定义输入」里可填自定义邮箱和中文词汇，数据只保存在本机。");
        addBullet(parent, "智能标点：左括号自动补全并停在中间，空括号中间按删除一次删掉一对；光标后面先遇到对应右括号时输入左括号只插入左括号。");
        addBullet(parent, "剪贴板：复制后第一次打开输入法会在上方显示一次可点击的粘贴内容，右侧有「返回」关闭，密码框不显示；设置里的「复制后显示粘贴提示」可关闭自动提示。");

        addSubheading(parent, "四、语音、翻译与模型");
        addBullet(parent, "长按空格开始语音，单击空格仍是空格；按住后可滑到「取消」「翻译」「换行」松手选择。首次语音需允许麦克风权限。");
        addBullet(parent, "X-ASR（流式，约 259MB 基础包）与 TinyASR（中/英轻量包约 70MB，流式识别，边录边出字）在首次引导中二选一，之后可在开发者模式切换；SenseVoice 多语言模型与 Vosk 俄/法/德/西轻量模型按需下载，不下载也能离线打字。");
        addBullet(parent, "开发者模式的「智能标点」默认关闭；关闭时语音结果会去掉识别器自带标点，不做补标点和边界标点。开启后可分别控制语音输入后的标点识别，以及书名号、冒号、双引号、省略号识别；单独关闭“语音输入后的标点识别”时，会去掉识别器末尾标点，并停止语音/边界补标点，其他子项仍生效。提交前会用古典名句表做保守纠错。");
        addBullet(parent, "翻译：把底部功能键设为「翻译」后打开，支持简体中文、繁體中文、English、한국어、日本語、Русский、Français、Deutsch、Español；简繁互转内置，其他模型按需下载，韩语仅作原文。");
        addBullet(parent, "模型管理：「语音与翻译模型」顶层分为「语音输入模型」和「翻译模型」，下载完成的模型归入对应「已下载」，删除后回到原分类；TinyASR 与 X-ASR 基础包并列可选。");

        addSubheading(parent, "五、键盘与设置");
        addBullet(parent, "上方 6 个功能键默认：表情、复制、粘贴、悬浮键盘、撤回、收起键盘；下方 4 个功能键可设为切换输入模式、复制、粘贴、剪贴板、手写、各输入法、表情、悬浮键盘、收起键盘、翻译、设置或「无」。");
        addBullet(parent, "输入模式：把功能键设为「切换输入模式」后按设置中的顺序循环，默认中文拼音 → 9键 → 14键 → 五笔 → 仓颉 → 笔画 → 摩斯 → 手写；可在设置里勾选启用并用 ↑↓ 调整顺序。");
        addBullet(parent, "外观与高度：浅色为灰白水墨、墨色文字、灰蓝点缀与朱红印章，深色为中性墨灰；竖屏 60%–150%、横屏 80%–120% 分别保存，拖动当前方向的滑块会在本页底部弹出内嵌键盘并实时预览。");
        addBullet(parent, "悬浮键盘可拖动移动并用 −/+ 整体缩放（60%–100%）；表情面板有 832 个常用表情、分 9 类；横屏下部分输入法的前三行左右分体。");
    }

    private void addBullet(LinearLayout parent, String text) {
        TextView tv = new TextView(this);
        tv.setText(boldBullet("• " + text));
        tv.setTextSize(13f);
        tv.setTextColor(p.subText);
        tv.setLineSpacing(dp(1), 1.18f);
        tv.setPadding(0, 0, 0, dp(6));
        parent.addView(tv);
    }

    /** Convert **important** markers into bold spans. */
    private CharSequence boldBullet(String text) {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        String[] parts = text.split("\\*\\*", -1);
        for (int i = 0; i < parts.length; i++) {
            int start = sb.length();
            sb.append(parts[i]);
            if ((i & 1) == 1 && sb.length() > start) {
                sb.setSpan(new StyleSpan(Typeface.BOLD), start, sb.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        return sb;
    }

    private String appVersionName() {
        try {
            PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            return info.versionName == null ? "" : info.versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "";
        }
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    private boolean isOurImeCurrent() {
        String current = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.DEFAULT_INPUT_METHOD);
        if (current == null) return false;
        ComponentName cn = ComponentName.unflattenFromString(current);
        return cn != null && getPackageName().equals(cn.getPackageName())
                && ImeService.class.getName().equals(cn.getClassName());
    }

    private boolean isOurImeEnabled() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm == null) return false;
        List<InputMethodInfo> list = imm.getEnabledInputMethodList();
        if (list == null) return false;
        for (InputMethodInfo info : list) {
            if (getPackageName().equals(info.getPackageName())) return true;
        }
        return false;
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
        refreshSettingValues();
        refreshModelManagerStatus();
        maybeShowOnboarding();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) refreshStatus();
    }

    private void refreshStatus() {
        if (statusView == null || statusDetail == null || statusHint == null
                || statusCard == null || enableButton == null || pickButton == null) return;
        boolean enabled = isOurImeEnabled();
        boolean current = isOurImeCurrent();
        if (enabled && current) {
            statusView.setText("已启用 · 当前输入法");
            statusView.setTextColor(p.text);
            statusDetail.setText("墨海输入法可以正常使用，在任意输入框都能直接输入。");
            statusHint.setText("点下方按钮可随时切换输入法。");
            enableButton.setVisibility(View.GONE);
            pickButton.setText("选择输入法");
            pickButton.setVisibility(View.VISIBLE);
            statusCard.setBackground(rounded(p.cardBg, p.cardStroke, 16f));
        } else if (enabled) {
            statusView.setText("尚未设为当前输入法");
            statusView.setTextColor(p.statusWarn);
            statusDetail.setText("墨海输入法已启用，但当前输入法不是它。");
            statusHint.setText("点下方按钮，在系统列表中选择「墨海输入法」。");
            enableButton.setVisibility(View.GONE);
            pickButton.setText("选择当前输入法");
            pickButton.setVisibility(View.VISIBLE);
            statusCard.setBackground(rounded(p.cardBg, p.statusWarn, 16f));
        } else {
            statusView.setText("墨海输入法尚未启用");
            statusView.setTextColor(p.statusBad);
            statusDetail.setText("在系统输入法列表中打开「墨海输入法」的开关。");
            statusHint.setText("点下方按钮，打开开关后返回本页。");
            enableButton.setVisibility(View.VISIBLE);
            pickButton.setVisibility(View.GONE);
            statusCard.setBackground(rounded(p.cardBg, p.statusBad, 16f));
        }
    }
}
