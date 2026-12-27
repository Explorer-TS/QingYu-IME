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
import com.local.qingyuime.model.ModelDownloadManager;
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
        scroll.setBackground(inkWashBackground());
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(22), dp(18), dp(24));
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(p.windowBg);
        frame.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(frame);

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("墨海输入法");
        title.setTextSize(30f);
        title.setTextColor(p.text);
        title.setTypeface(Typeface.create("serif", Typeface.BOLD));
        titleRow.addView(title, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView seal = new TextView(this);
        seal.setText("墨");
        seal.setTextSize(18f);
        seal.setTextColor(p.primaryButtonText);
        seal.setTypeface(Typeface.create("serif", Typeface.BOLD));
        seal.setGravity(Gravity.CENTER);
        seal.setIncludeFontPadding(false);
        seal.setBackground(rounded(p.seal, p.seal, 8f));
        titleRow.addView(seal, new LinearLayout.LayoutParams(dp(40), dp(40)));
        root.addView(titleRow);

        TextView subtitle = new TextView(this);
        subtitle.setText("中文输入法");
        subtitle.setTextSize(13f);
        subtitle.setTextColor(p.subText);
        subtitle.setPadding(0, dp(4), 0, dp(16));
        root.addView(subtitle);

        LinearLayout developerCard = card();
        TextView developerValue = valueView();
        developerValue.setText("进入");
        addSettingRow(developerCard, "开发者模式", developerValue,
                () -> startActivity(new Intent(this, DeveloperActivity.class)));
        root.addView(developerCard, cardParams());

        // ---- status card ----
        LinearLayout statusCard = card();
        statusView = new TextView(this);
        statusView.setText("正在检查输入法状态…");
        statusView.setTextSize(17f);
        statusView.setTextColor(p.text);
        statusView.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        statusCard.addView(statusView);
        statusDetail = new TextView(this);
        statusDetail.setTextSize(13f);
        statusDetail.setTextColor(p.subText);
        statusDetail.setPadding(0, dp(6), 0, 0);
        statusDetail.setLineSpacing(0, 1.15f);
        statusCard.addView(statusDetail);
        root.addView(statusCard, cardParams());

        // ---- setup buttons ----
        Button enable = makeButton("① 启用墨海输入法", true);
        enable.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS));
            } catch (Throwable t) {
                toast("无法打开输入法设置：" + t.getClass().getSimpleName());
            }
        });
        root.addView(enable, buttonParams());

        Button pick = makeButton("② 选择当前输入法", false);
        pick.setOnClickListener(v -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showInputMethodPicker();
        });
        root.addView(pick, buttonParams());
        TextView stepNote = new TextView(this);
        stepNote.setText("在系统列表中勾选「墨海输入法」，然后选择它。完成后回到本页即可看到状态更新。");
        stepNote.setTextSize(12f);
        stepNote.setTextColor(p.subText);
        stepNote.setPadding(dp(4), 0, dp(4), dp(14));
        root.addView(stepNote);

        // ---- one shared input test card for both orientations ----
        addInputTestCard(root);

        // ---- custom email and vocabulary ----
        LinearLayout customCard = card();
        addHeading(customCard, "自定义输入");
        customEmailValue = valueView();
        addSettingRow(customCard, "自定义邮箱", customEmailValue, this::editCustomEmails);
        customWordValue = valueView();
        addSettingRow(customCard, "自定义词汇", customWordValue, this::editCustomWords);
        TextView customNote = new TextView(this);
        customNote.setText("自定义邮箱可填 me@example.com 或 example.com，输入 @ 后会优先出现；选过一次后按正常使用次数排序。自定义词汇每行填写一个中文词或短语，输入对应拼音/9键/14键时会优先出现；使用一次后转为正常词频，并参与后续联想。");
        customNote.setTextSize(11.5f);
        customNote.setTextColor(p.subText);
        customNote.setLineSpacing(dp(1), 1.12f);
        customCard.addView(customNote);
        root.addView(customCard, cardParams());

        // ---- appearance + keyboard settings card ----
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

        TextView heightNote = new TextView(this);
        heightNote.setText("竖屏和横屏各自保存：竖屏 60%–150%（100% 为原 135% 高度），横屏 80%–120%（100% 为原 95% 高度），互不影响；拖动当前方向的滑块时，会在本页底部弹出内嵌键盘并实时变化，不再跳转页面。调到另一方向的滑块时，会先提示把手机旋转到对应方向。");
        heightNote.setTextSize(11.5f);
        heightNote.setTextColor(p.subText);
        heightNote.setPadding(dp(4), 0, dp(4), dp(8));
        settingsCard.addView(heightNote);
        addDivider(settingsCard);

        micValue = valueView();
        addSettingRow(settingsCard, "麦克风权限", micValue, this::requestMicPermission);
        voiceValue = valueView();
        addSettingRow(settingsCard, "语音识别语言", voiceValue, this::chooseVoiceLanguage);
        voiceTierValue = valueView();
        addSettingRow(settingsCard, "语音模型档位", voiceTierValue, this::chooseVoiceTier);
        modelsValue = valueView();
        addSettingRow(settingsCard, "语音与翻译模型", modelsValue, this::openModelManager);
        TextView voiceNote = new TextView(this);
        voiceNote.setText("长按空格开始语音、松手结束；单击空格仍是空格。默认语音 X-ASR 和语音标点需要先在「语音与翻译模型」中下载语音基础包（约 259MB，不下载也可一直离线打字）；SenseVoice 多语言模型、Vosk 小/中/大模型和翻译模型都按需下载。录音会先自动增益再识别，说话时识别文字会实时显示在输入框；首次使用需允许麦克风权限。");
        voiceNote.setTextSize(11.5f);
        voiceNote.setTextColor(p.subText);
        voiceNote.setPadding(dp(4), 0, dp(4), dp(8));
        settingsCard.addView(voiceNote);
        addDivider(settingsCard);

        addHeading(settingsCard, "上方功能键（6个）");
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
        resetTopLp.bottomMargin = dp(8);
        settingsCard.addView(resetTopSlots, resetTopLp);
        TextView topNote = new TextView(this);
        topNote.setText("默认从左到右：表情、复制、粘贴、悬浮键盘、撤回、收起键盘。每个位置都可以设为「无」；输入拼音时顶部栏隐藏，候选条只显示候选读音和候选字，不再单独显示输入拼音行；首个候选读音及同音候选读音加粗；五笔、仓颉、笔画编码行保留；摩斯模式用多行预测面板替代候选条和顶部功能栏，中文与英文面板同为 36dp；语音输入时顶部功能栏始终保留；字符联想时最右侧有“返回”可回到功能键。粘贴建议出现时优先显示粘贴。");
        topNote.setTextSize(11.5f);
        topNote.setTextColor(p.subText);
        topNote.setLineSpacing(dp(1), 1.12f);
        settingsCard.addView(topNote);

        addSubheading(settingsCard, "复制粘贴提示");
        clipboardHintValue = valueView();
        addSettingRow(settingsCard, "复制后显示粘贴提示", clipboardHintValue,
                this::toggleClipboardPasteHint);
        TextView clipboardHintNote = new TextView(this);
        clipboardHintNote.setText("开启后，在输入法内复制，或从外部复制后再打开输入法，会在上方文本框显示一次可点击的粘贴内容；右侧有返回按钮可关闭。关闭后不再自动显示，仍可用顶部粘贴键或剪贴板面板手动粘贴。");
        clipboardHintNote.setTextSize(11.5f);
        clipboardHintNote.setTextColor(p.subText);
        clipboardHintNote.setLineSpacing(dp(1), 1.12f);
        clipboardHintNote.setPadding(dp(4), 0, dp(4), dp(8));
        settingsCard.addView(clipboardHintNote);
        addDivider(settingsCard);

        addHeading(settingsCard, "下方功能键");
        String[] slotTitles = {
                "功能键 1（滑动区左侧）", "功能键 2（滑动区左侧）",
                "功能键 3（滑动区右侧）", "功能键 4（滑动区右侧）"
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
        resetLp.bottomMargin = dp(8);
        settingsCard.addView(resetSlots, resetLp);

        modeOrderValue = valueView();
        addSettingRow(settingsCard, "输入模式切换顺序", modeOrderValue, this::editInputModeOrder);
        TextView modeOrderNote = new TextView(this);
        modeOrderNote.setText("点「切换输入模式」时按这个顺序循环；可在「输入模式切换顺序」里勾选启用、用 ↑↓ 调整顺序，至少保留一个模式。");
        modeOrderNote.setTextSize(11.5f);
        modeOrderNote.setTextColor(p.subText);
        modeOrderNote.setLineSpacing(dp(1), 1.12f);
        settingsCard.addView(modeOrderNote);

        TextView keyNote = new TextView(this);
        keyNote.setText("上下两排功能键都能单独选功能，也可以设为「无」；下方四个位置仍可任意分配。上方默认：表情、复制、粘贴、悬浮键盘、撤回、收起键盘；下方默认：切换输入模式、翻译、设置、剪贴板（最右）。");
        keyNote.setTextSize(11.5f);
        keyNote.setTextColor(p.subText);
        keyNote.setLineSpacing(dp(1), 1.12f);
        settingsCard.addView(keyNote);
        root.addView(settingsCard, cardParams());

        // ---- usage guide card ----
        LinearLayout features = card();
        addBasicGuide(features);
        root.addView(features, cardParams());

        // ---- privacy card ----
        LinearLayout privacy = card();
        addHeading(privacy, "隐私说明");
        TextView privacyText = new TextView(this);
        privacyText.setText("拼音词库、输入记录、个性化词频、自动联想的“前字→后字”频率和手写识别都在本机处理，不联网上传。\n\n"
                + "只有主动下载语音或翻译模型时才会联网；下载后语音、翻译都在本机离线运行，录音、输入框文字和翻译内容不会发送到服务器。翻译只读取当前输入框内容。\n\n"
                + "剪贴板历史只保存在内存中，服务销毁后清空。密码/验证码输入框不显示、也不记录自动联想频率。\n\n"
                + "语音输入需要麦克风权限，录音只在本机识别，应用不会保存录音文件。");
        privacyText.setTextSize(12.5f);
        privacyText.setTextColor(p.subText);
        privacyText.setLineSpacing(dp(2), 1.15f);
        privacy.addView(privacyText);
        root.addView(privacy, cardParams());

        // ---- acknowledgements ----
        LinearLayout thanks = card();
        addHeading(thanks, "致谢");
        TextView thanksText = new TextView(this);
        thanksText.setText("感谢以下开源项目与作者，本项目在实现中借鉴或使用了它们：\n\n"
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
                + "• 语言检测\n"
                + "  fastText lid.176  https://github.com/facebookresearch/fastText\n"
                + "• 输入法语言模型\n"
                + "  chinese-ime-lm  https://github.com/metasequoiaime/chinese-ime-lm\n"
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
                + "完整许可证与第三方声明见应用 assets/licenses/ 及项目 README。");
        thanksText.setTextSize(12.5f);
        thanksText.setTextColor(p.subText);
        thanksText.setLineSpacing(dp(2), 1.15f);
        thanksText.setAutoLinkMask(Linkify.WEB_URLS);
        thanksText.setMovementMethod(LinkMovementMethod.getInstance());
        thanks.addView(thanksText);
        root.addView(thanks, cardParams());

        // Keep the old name visible at the very bottom so an upgrade is not
        // mistaken for a repackaged or unofficial app.
        LinearLayout renameCard = card();
        addHeading(renameCard, "关于改名");
        TextView renameText = new TextView(this);
        renameText.setText("「墨海输入法」由「轻语输入法」（QingYu IME）官方更名而来，是同一个应用，"
                + "不是盗版、重打包或第三方改版。\n"
                + "包名 com.local.qingyuime 与签名保持不变，原有设置、自定义词、学习记录和模型下载"
                + "都继续有效，旧版用户可直接升级。");
        renameText.setTextSize(12.5f);
        renameText.setTextColor(p.subText);
        renameText.setLineSpacing(dp(2), 1.15f);
        renameCard.addView(renameText);
        root.addView(renameCard, cardParams());

        TextView footer = new TextView(this);
        String version = appVersionName();
        footer.setText("墨海输入法（原名：轻语输入法）\n离线打字、中文纠错、可调四功能键和手写识别都在一个安装包内；语音与标点大模型按需下载"
                + (version.isEmpty() ? "" : "\n版本 " + version));
        footer.setTextSize(11.5f);
        footer.setTextColor(p.hintText);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(6), 0, 0);
        root.addView(footer);

        buildInlineHeightPreview(frame);
        refreshSettingValues();
    }

    private void addInputTestCard(LinearLayout root) {
        LinearLayout testCard = card();
        TextView testTitle = new TextView(this);
        testTitle.setText("打字测试");
        testTitle.setTextSize(17f);
        testTitle.setTextColor(p.text);
        testTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        testCard.addView(testTitle);
        TextView testNote = new TextView(this);
        testNote.setText("竖屏、横屏通用：旋转手机后继续使用这个输入框；键盘高度仍可按竖屏/横屏分别保存。点「开始测试」或直接点输入框，支持英文、中文 26 键全拼、九键、14 键、五笔、仓颉、笔画、摩斯、手写、标点、数字、删除、复制粘贴与输入模式切换。");
        testNote.setTextSize(12f);
        testNote.setTextColor(p.subText);
        testNote.setPadding(0, dp(4), 0, dp(10));
        testCard.addView(testNote);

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
                toast("当前输入法还不是墨海输入法，请先完成上面两步");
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
        tv.setTextSize(14f);
        tv.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        tv.setSingleLine(true);
        return tv;
    }

    private void addSettingRow(LinearLayout parent, String title, TextView value, Runnable action) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(44));
        row.setPadding(dp(4), dp(8), dp(4), dp(8));
        TextView label = new TextView(this);
        label.setText(title);
        label.setTextColor(p.text);
        label.setTextSize(14.5f);
        row.addView(label, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(value, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (action != null) {
            row.setClickable(true);
            row.setFocusable(true);
            row.setOnClickListener(v -> action.run());
        }
        parent.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (action != null) addDivider(parent);
    }

    private void addDivider(LinearLayout parent) {
        View divider = new View(this);
        divider.setBackgroundColor(p.cardStroke);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
        parent.addView(divider, lp);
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
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.setBackground(rounded(p.cardBg, p.cardStroke, 14f));
        return card;
    }

    private LinearLayout.LayoutParams cardParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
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

    private LinearLayout.LayoutParams buttonParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        return lp;
    }

    private GradientDrawable rounded(int fill, int stroke, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radiusDp));
        d.setStroke(Math.max(1, dp(1)), stroke);
        return d;
    }

    private GradientDrawable inkWashBackground() {
        return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{p.windowBg, p.utilityBarBg});
    }

    private void addSubheading(LinearLayout parent, String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(14.5f);
        tv.setTextColor(p.accent);
        tv.setTypeface(Typeface.create("serif", Typeface.BOLD));
        tv.setPadding(0, dp(9), 0, dp(4));
        parent.addView(tv);
    }

    private void addBasicGuide(LinearLayout parent) {
        addHeading(parent, "基础使用说明");
        TextView intro = new TextView(this);
        intro.setText("启用并设为当前输入法后，在任意输入框都能使用。下面按使用场景说明常用操作。");
        intro.setTextSize(12.5f);
        intro.setTextColor(p.subText);
        intro.setLineSpacing(dp(1), 1.12f);
        intro.setPadding(0, 0, 0, dp(2));
        parent.addView(intro);

        addSubheading(parent, "几个独特用法");
        addBullet(parent, "**任意输入键按住向下拉**：直接收起键盘；**按住删除键向上滑**：删除光标前的全部内容。");
        addBullet(parent, "**复制键没有选中文字时**：默认复制当前输入框的全部文本。");
        addBullet(parent, "**等号键**：先输出等号；再按一次等号，会对前面的算式进行计算并追加结果。");
        addBullet(parent, "**撤回键**：按动作顺序撤销最近输入——普通空格可先撤回，删除内容（普通退格、选区、长按连续删除和删除键上滑全删）随后恢复。");

        addSubheading(parent, "一、开始使用");
        addBullet(parent, "设置页最上方有「开发者模式」：默认 Handwritten + X-ASR + 4M 重排开；第一项手写模型测试可切换 Handwritten / ochwpro，第二项语音模型测试可切换 X-ASR / SenseVoice，第三项可开关 4M 候选重排（实验）。");
        addBullet(parent, "在本页上方启用「墨海输入法」并设为当前输入法；竖屏和横屏各有一个独立打字测试，点任一「开始测试」或任意输入框即可试用。");
        addBullet(parent, "中文拼音输入时，点候选上屏，空格输入首选词；没有拼音时，空格仍然输入空格，长按空格开始语音。");

        addSubheading(parent, "二、中文输入");
        addBullet(parent, "26 键：输入全拼，点候选上屏；整串拼音不是已知词时，会按词或音节分段给出候选，最多显示 100 个。");
        addBullet(parent, "九键：按 2–9 输入拼音，支持词组和逐字选择；左侧标点、数字角标、重输/0 与底行功能键都可直接点按。");
        addBullet(parent, "手写：默认使用 Handwritten 旧模型（3755 字），可在开发者模式的手写模型测试中切到 ochwpro（7356 字）；最多给出 16 个候选；抬笔约 1 秒后墨迹自动淡出清空。");
        addBullet(parent, "候选与联想：候选栏只在输入拼音或出现候选时显示，空闲时不显示，也不会遮挡应用内输入框；候选会结合光标前后的文字和本机使用习惯，提交汉字后直接显示下一个字，同一前字后接某字越频繁，它就越靠前。移动光标或退格会更新，空格、标点等会断开。");
        addBullet(parent, "个性化学习：选中的完整词、逐字组出的词句会按原拼音记住；下次输入同样拼音时更容易排在前面。");
        addBullet(parent, "纠错：中文支持前后鼻音互推以及漏打、错打、相邻字母打反；英文输入会给出拼写纠正与补全。");
        addBullet(parent, "拼音修改：点按或拖动拼音行可放置光标，再输入或退格修改；九键同样支持。");

        addSubheading(parent, "三、英文、标点与编辑");
        addBullet(parent, "英文 QWERTY：直接输入；单词拼错时会给出候选，点选会替换当前单词，不会悄悄改字。");
        addBullet(parent, "大写与删除：点一次 ⇧ 下一个字母大写，点两次大写锁定，再点一次取消；短按删除一字，长按连续删除；任意输入键（字母、九键、数字、符号、删除等）向下滑可收起键盘，按住删除键向上滑可删除光标前全部文字。");
        addBullet(parent, "撤回：顶部第五个默认功能键是撤回，能按动作顺序撤回普通空格，并恢复普通退格、选区、空括号对、长按连续退格和上滑全删的文字；输入其他文字或切换输入框后历史清空。");
        addBullet(parent, "符号与数字：符号页按常用、中文、英文、网络分类，4×5 网格可上下滚动；左侧的 **123** 键用于进入数字输入；选择符号后返回键盘。123 页左侧有 + - × / = 和缩小的符号键，底行有空格/语音键（长按空格开始语音）；等号连点两下可完成计算。");
        addBullet(parent, "回车键：编辑器请求“完成”时，输入法统一显示“回车”并插入换行，不再显示完成键；搜索、发送、前往、下一项等原有动作键保持不变。");
        addBullet(parent, "邮箱联想：在普通输入框里输入 @ 后（符号页也会显示候选栏），候选栏会列出 qq.com、gmail.com、163.com、outlook.com、foxmail.com 等常用邮箱后缀；点选后把后缀补在 @ 后面。每个后缀的选择次数会保存在本机，选得越多越靠前；密码/验证码输入框不显示。");
        addBullet(parent, "翻译页：语言选项与底部三个按钮之间有「语音输入（按住）」键，说出的话会直接作为原文并在已选目标语言时自动翻译；源语言选「自动」时会用内置 fastText 模型判断语言。");
        addBullet(parent, "自定义输入：设置→自定义输入可以填写自定义邮箱（邮箱地址或域名，每行一个）和自定义词汇（中文词/短语，每行一个）。自定义邮箱后缀第一次输入 @ 时优先出现，自定义词汇第一次输入对应拼音/9键/14键时优先出现，并在首次联想中优先；使用一次后按正常词频排序，自定义词的相邻字会进入正常联想。数据都只保存在本机。");
        addBullet(parent, "14键与五笔：14键按参考布局排列：QW/ER/TY/UI/OP（小字 1–5）、AS/DF/GH/JK/L（小字 6–0）、⇧/ZX/CV/BN/M/⌫，底行为 符号/中英/，/空格/。/123/换行；Shift 在 14 键模式下可切英文。五笔使用内置五笔 86 码表，输入编码后从候选选字。");
        addBullet(parent, "仓颉与笔画：仓颉使用 26 键布局，键帽只显示仓颉字根（日、月、金、木、水、火、土、竹、戈、十、大、中、一、弓、人、心、手、口、尸、廿、山、女、田、難、卜），不再标注拉丁字母；不用的 Z 位改为「重」清空当前编码；字根字号已缩小，键帽高度与其他布局一致。输入完整仓颉编码后从候选选字。笔画改为四行：上排一/丨/丿，下排丶/乙居中，第三行单独放重输/删除，底层放符号、123、空格、中/英、换行；四行高度与其他输入法一致（46dp/行），笔画字根与新按键字体已适当放大。两种模式的候选条都保留编码行。");
        addBullet(parent, "摩斯：顶部三行改为左右各半的点/横大键（点=短、横=长）；底行从左到右为符号、123、逗号、空格、中/英、换行、删除（最右）。逗号键长按默认选句号，长按后左右滑动可选逗号/句号/省略号/叹号/问号；原句号位并入空格键，空格轻点输入空格、长按语音。默认输出英文，点「中/英」切换到中文；英文按单词或单个字母的摩斯码前缀预测，中文按拼音字母的摩斯前缀预测汉字/词。候选面板里英文候选下方显示对应摩斯码；中文显示候选字/词及其拼音（匹配的拼音加粗）和对应摩斯码，输入点横行已取消；中文与英文面板同为 36dp，匹配普通候选条高度。");
        addBullet(parent, "剪贴板：支持复制、粘贴和本次会话历史；在输入法内复制后，或从外部复制后再打开输入法，会在上方文本框显示一次可点击的粘贴内容（剪贴板预览），最右侧有「返回」可立即关闭，只显示一次，密码框不显示；摩斯页和手写页同样显示。设置中的「复制后显示粘贴提示」可关闭自动提示，关闭后仍可用顶部粘贴键或剪贴板面板手动粘贴。");
        addBullet(parent, "智能标点：输入左括号会自动补全并停在中间；在空括号中间按删除会一次删掉一对；已有右括号时再次输入会跳过。");

        addSubheading(parent, "四、语音、翻译与模型");
        addBullet(parent, "语音：长按空格开始，单击空格仍是空格；按住后可滑到「取消」「翻译」「换行」松手选择，其他位置松手直接输入识别结果。语音面板打开时，上方的功能键栏始终保留，便于随时收起、撤回或操作。默认 X-ASR（480ms 流式，中英标点）需要先下载「语音基础包」（约 259MB）；SenseVoice 多语言中模型（中文/English/日本語/한국어）是可选下载包；中档的俄/法/德/西使用按需下载的轻量 Vosk 模型，小/大模型也可按需下载。不下载语音包时键盘仍可离线打字。");
        addBullet(parent, "语音结果：说话时实时预览，松手后定稿；语音自动标点默认关。开启时由 FireRedPunc/ct-punc 整段补标点，并在有实际文字、模型没有给句末标点时按句义补句号、问号、感叹号或省略号（英文仍保留逗号兜底）；中文整段会结合模型问号置信度和保守规则识别问句/感叹句/省略号，并给常见书名、影视名、歌曲名补《》。关闭时不做整段/末尾补标点、保留识别器自带标点。无论开关开/关，每次语音输入都会调用模型判断上一句与本句衔接处是否需要补标点；开启时还会重判上一句末尾的自动标点，不需要就删除，需要则按模型判定替换标点并衔接。提交前会去掉中文标点旁多余空格。之后按任意标点键可替换末尾自动句末标点；静音或只有标点时不插入内容。");
        addBullet(parent, "翻译：把底部功能键设为「翻译」后可打开面板，选择识别语种和目标语种，在当前输入框或选中文字上本机翻译。支持简体中文、繁體中文、English、한국어、日本語、Русский、Français、Deutsch、Español；简繁互转直接使用内置词典，无需下载；其他翻译首次使用需下载所需模型。韩语目前仅支持作为原文。");
        addBullet(parent, "模型管理：在「语音与翻译模型」里，语音基础包、大/中/小模型和翻译模型可点标题折叠；简繁转换已内置，无需下载；下载完成的模型集中显示在「已下载」，删除后回到原分类。");

        addSubheading(parent, "五、键盘与设置");
        addBullet(parent, "新手指引：首次安装打开设置页会进入两步引导，选择要下载的语音/翻译模型，以及要启用的输入法和切换顺序；之后可在设置里随时调整，模型也可以在「语音与翻译模型」里下载或删除。");
        addBullet(parent, "上方功能栏：6 个功能键，默认从左到右为 **表情、复制、粘贴、悬浮键盘、撤回、收起键盘**；每个位置都可以设为「无」，可在设置里改。输入拼音、九键、14 键时这一排隐藏，候选条只显示候选读音和候选字，不再单独显示输入拼音行；首个候选读音及同音候选读音加粗；五笔、仓颉、笔画编码行保留；摩斯模式用多行预测面板替代候选条和顶部功能栏；字符联想时最右侧有“返回”可回到功能键；粘贴建议出现时优先显示粘贴并隐藏这一排。");
        addBullet(parent, "悬浮与表情：悬浮键盘顶部把手可拖动移动窗口，旁边 **−/+** 按钮按整体比例缩小/放大（范围 **60%–100%**，默认 96%，设置会记住）；再点悬浮键恢复贴底。表情按钮打开 6 列 emoji 面板，顶部 9 个分类（笑脸/手势/爱心/动物/食物/运动/出行/物品/符号）可跳转，共 832 个常用表情，可上下滚动；底部左边「返回」、右边「删除」。横屏下 26键/英文/九键/14键/五笔/仓颉的字母行左右分体，左右键组更窄并靠近两侧。");
        addBullet(parent, "底部功能栏：四个功能键可分别设置为切换输入模式、复制、粘贴、剪贴板、手写、26 键、九键、14 键、五笔、仓颉、笔画、摩斯、表情、悬浮键盘、收起键盘、翻译、设置或「无」；中间滑动区可移动拼音光标或输入框光标。");
        addBullet(parent, "输入模式：把功能键设为「切换输入模式」后，按设置中的输入模式切换顺序循环，默认中文拼音 → 9键 → 14键 → 五笔 → 仓颉 → 笔画 → 摩斯 → 手写；可在设置里勾选启用并用 ↑↓ 调整顺序；普通中文输入时中/英键用于切换语言，摩斯页中/英键用于切换摩斯的英文/中文输出。");
        addBullet(parent, "字母提示与长按：字母上方显示数字/符号提示；长按字母可选择大写、符号或小写。");
        addBullet(parent, "外观与高度：自动跟随系统或手动选择浅色/深色；浅色为灰白水墨、墨色文字、灰蓝点缀与朱红印章，深色为中性墨灰、浅灰白文字与灰蓝，设置页、新手引导、键盘、候选条和桌面控件统一使用墨海风格；竖屏键盘高度 60%–150%（100% 为原 135% 高度），横屏 80%–120%（100% 为原 95% 高度），分别保存、互不影响；拖动当前方向的高度滑块时会在本页底部弹出内嵌键盘并实时变化，不再跳转页面；调到另一方向时会提示先旋转手机。");
    }

    private String appVersionName() {
        try {
            PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            return info.versionName == null ? "" : info.versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "";
        }
    }

    private void addHeading(LinearLayout parent, String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(17f);
        tv.setTextColor(p.text);
        tv.setTypeface(Typeface.create("serif", Typeface.BOLD));
        tv.setPadding(0, 0, 0, dp(8));
        parent.addView(tv);
    }

    private void addBullet(LinearLayout parent, String text) {
        TextView tv = new TextView(this);
        tv.setText(boldBullet("• " + text));
        tv.setTextSize(13f);
        tv.setTextColor(p.subText);
        tv.setLineSpacing(dp(1), 1.12f);
        tv.setPadding(0, 0, 0, dp(5));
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
        boolean enabled = isOurImeEnabled();
        boolean current = isOurImeCurrent();
        if (current) {
            statusView.setText("✅ 墨海输入法已启用，且为当前输入法");
            statusView.setTextColor(p.statusGood);
            statusDetail.setText("可以直接点下方任一「开始测试」或点输入框试用。也可以随时在任意输入框里切换到本输入法。");
        } else if (enabled) {
            statusView.setText("✅ 已启用，但尚未设为当前输入法");
            statusView.setTextColor(p.statusWarn);
            statusDetail.setText("点上面「选择当前输入法」，在系统列表中选择「墨海输入法」。");
        } else {
            statusView.setText("尚未启用");
            statusView.setTextColor(p.statusBad);
            statusDetail.setText("点上面「启用墨海输入法」，在系统输入法列表里打开开关，然后返回选择它。");
        }
        refreshModelManagerStatus();
        maybeShowOnboarding();
    }
}
