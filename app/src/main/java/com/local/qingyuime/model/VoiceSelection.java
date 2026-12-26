package com.local.qingyuime.model;

import android.content.Context;

import com.local.qingyuime.Prefs;

import java.io.File;

/** Resolves the user's language/tier choices to SenseVoice or a Vosk model. */
public final class VoiceSelection {
    public final OfflineModel.Tier tier;
    public final OfflineModel model;
    public final String language;
    public final String senseVoiceHint;
    public final File modelDir;
    public final boolean senseVoice;
    public final String error;

    private VoiceSelection(OfflineModel.Tier tier, OfflineModel model, String language,
                           String senseVoiceHint, File modelDir, boolean senseVoice,
                           String error) {
        this.tier = tier;
        this.model = model;
        this.language = language;
        this.senseVoiceHint = senseVoiceHint;
        this.modelDir = modelDir;
        this.senseVoice = senseVoice;
        this.error = error;
    }

    public static VoiceSelection resolve(Context context, boolean englishMode) {
        int tierIndex = Prefs.getVoiceTierIndex(context);
        OfflineModel.Tier tier = tierIndex == 0 ? OfflineModel.Tier.SMALL
                : (tierIndex == 2 ? OfflineModel.Tier.LARGE : OfflineModel.Tier.MEDIUM);
        if (tier == OfflineModel.Tier.MEDIUM) {
            int languageIndex = Prefs.getVoiceLanguageIndex(context);
            if (languageIndex <= 3) {
                OfflineModel senseVoice = ModelCatalog.voiceMedium();
                if (senseVoice == null || !ModelStore.isInstalled(context, senseVoice)) {
                    return new VoiceSelection(tier, senseVoice, "",
                            Prefs.voiceRecognitionHint(context, englishMode), null, true,
                            "请先在设置 → 语音与翻译模型中下载「SenseVoice 多语言中模型」");
                }
                return new VoiceSelection(tier, senseVoice, "",
                        Prefs.voiceRecognitionHint(context, englishMode), null, true, null);
            }
            String language = Prefs.voiceLanguageTag(context, englishMode);
            if ("ja".equals(language) || "ko".equals(language)) {
                // The downloadable SenseVoice medium model also recognizes
                // Japanese and Korean; the language hint keeps it focused.
                OfflineModel senseVoice = ModelCatalog.voiceMedium();
                if (senseVoice == null || !ModelStore.isInstalled(context, senseVoice)) {
                    return new VoiceSelection(tier, senseVoice, language,
                            language, null, true,
                            "请先在设置 → 语音与翻译模型中下载「SenseVoice 多语言中模型」");
                }
                return new VoiceSelection(tier, senseVoice, language,
                        language, null, true, null);
            }
            OfflineModel model = ModelCatalog.voiceModel(language, tier);
            if (model == null) {
                return new VoiceSelection(tier, null, language, null, null, false,
                        ModelCatalog.languageLabel(language) + " 暂无"
                                + ModelCatalog.tierLabel(tier));
            }
            if (!ModelStore.isInstalled(context, model)) {
                return new VoiceSelection(tier, model, language, null, null, false,
                        "请先在设置 → 语音与翻译模型中下载「" + model.title + "」");
            }
            return new VoiceSelection(tier, model, language, null,
                    ModelStore.voiceDir(context, model), false, null);
        }
        String language = Prefs.voiceLanguageTag(context, englishMode);
        OfflineModel model = ModelCatalog.voiceModel(language, tier);
        if (model == null) {
            return new VoiceSelection(tier, null, language, null, null, false,
                    ModelCatalog.languageLabel(language) + " 暂无" + ModelCatalog.tierLabel(tier));
        }
        if (!ModelStore.isInstalled(context, model)) {
            return new VoiceSelection(tier, model, language, null, null, false,
                    "请先在设置 → 语音与翻译模型中下载「" + model.title + "」");
        }
        return new VoiceSelection(tier, model, language, null,
                ModelStore.voiceDir(context, model), false, null);
    }
}
