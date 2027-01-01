package com.local.qingyuime.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Catalog of optional offline voice and text-translation models. */
public final class ModelCatalog {
    private static final String HF_MIRROR = "https://hf-mirror.com/";
    private static final String HF_OFFICIAL = "https://huggingface.co/";
    private static final String VOSK_MIRROR =
            "https://hf-mirror.com/localstack/vosk-models/resolve/main/";
    private static final String VOSK_OFFICIAL =
            "https://alphacephei.com/vosk/models/";
    private static final String RESOLVE = "/resolve/main/";

    private static final String[][] VOICE_LANGUAGES = {
            {"zh", "中文"},
            {"en", "English"},
            {"ko", "한국어"},
            {"ja", "日本語"},
            {"ru", "Русский"},
            {"fr", "Français"},
            {"de", "Deutsch"},
            {"es", "Español"}
    };

    private static final String[][] SMALL_FILES = {
            {"zh", "vosk-model-small-cn-0.22.zip", "43898754"},
            {"en", "vosk-model-small-en-us-0.15.zip", "41205931"},
            {"ko", "vosk-model-small-ko-0.22.zip", "86914329"},
            {"ja", "vosk-model-small-ja-0.22.zip", "49704573"},
            {"ru", "vosk-model-small-ru-0.22.zip", "46236750"},
            {"fr", "vosk-model-small-fr-0.22.zip", "42233323"},
            {"de", "vosk-model-small-de-0.15.zip", "46499967"},
            {"es", "vosk-model-small-es-0.42.zip", "39817833"}
    };

    // SenseVoice covers zh/en/ja/ko. For other languages the "medium" tier
    // uses the corresponding lightweight Vosk model, exposed as its own model
    // so it appears in the medium group and is selected automatically.
    private static final String[][] MEDIUM_FILES = {
            {"ru", "vosk-model-small-ru-0.22.zip", "46236750"},
            {"fr", "vosk-model-small-fr-0.22.zip", "42233323"},
            {"de", "vosk-model-small-de-0.15.zip", "46499967"},
            {"es", "vosk-model-small-es-0.42.zip", "39817833"}
    };

    private static final String[][] LARGE_FILES = {
            {"zh", "vosk-model-cn-0.22.zip", "1358736686"},
            {"en", "vosk-model-en-us-0.22.zip", "1913365522"},
            {"ko", "", "0"},
            {"ja", "vosk-model-ja-0.22.zip", "1045975323"},
            {"ru", "vosk-model-ru-0.42.zip", "1937602113"},
            {"fr", "vosk-model-fr-0.22.zip", "1523026348"},
            {"de", "vosk-model-de-0.21.zip", "2031717803"},
            {"es", "vosk-model-es-0.42.zip", "1484681703"}
    };

    private static final List<OfflineModel> VOICE_MODELS = buildVoiceModels();
    private static final List<OfflineModel> TRANSLATION_MODELS = buildTranslationModels();
    private static final List<OfflineModel> PACK_MODELS = buildPackModels();

    private ModelCatalog() {
    }

    private static final class OpusDir {
        final String dir;
        final String repo;
        final long configBytes;
        final long tokenizerBytes;
        final long generationBytes;
        final long encoderBytes;
        final long decoderBytes;
        final String encoderName;
        final String decoderName;

        OpusDir(String dir, String repo, long configBytes, long tokenizerBytes,
                long generationBytes, long encoderBytes, long decoderBytes,
                String encoderName, String decoderName) {
            this.dir = dir;
            this.repo = repo;
            this.configBytes = configBytes;
            this.tokenizerBytes = tokenizerBytes;
            this.generationBytes = generationBytes;
            this.encoderBytes = encoderBytes;
            this.decoderBytes = decoderBytes;
            this.encoderName = encoderName;
            this.decoderName = decoderName;
        }
    }

    private static List<OfflineModel> buildVoiceModels() {
        List<OfflineModel> out = new ArrayList<>();
        out.add(new OfflineModel("sensevoice-medium",
                OfflineModel.Kind.VOICE, OfflineModel.Tier.MEDIUM, "zh-en-ja-ko",
                "SenseVoice 多语言中模型",
                "中文 / English / 日本語 / 한국어；可选下载，下载后可在开发者模式切换使用",
                160308527L, false, false,
                "pack:qingyu-ime-4.0.0-sensevoice.zip", null, null,
                "6a60f837a532fe276215a181bdd0b0422e13481abae12a07f4cd981f771b8794"));
        for (String[] row : SMALL_FILES) {
            String lang = row[0];
            String fileName = row[1];
            long bytes = Long.parseLong(row[2]);
            out.add(new OfflineModel("vosk-small-" + lang,
                    OfflineModel.Kind.VOICE, OfflineModel.Tier.SMALL, lang,
                    "Vosk " + languageLabel(lang) + " 小模型",
                    "轻量快速，适合日常短句；下载后可在设置中选择使用",
                    bytes, false, false,
                    VOSK_MIRROR + fileName, VOSK_OFFICIAL + fileName, null));
        }
        for (String[] row : MEDIUM_FILES) {
            String lang = row[0];
            String fileName = row[1];
            long bytes = Long.parseLong(row[2]);
            out.add(new OfflineModel("vosk-medium-" + lang,
                    OfflineModel.Kind.VOICE, OfflineModel.Tier.MEDIUM, lang,
                    "Vosk " + languageLabel(lang) + " 中模型",
                    "中档使用轻量 Vosk 模型；下载后可在设置中选择使用",
                    bytes, false, false,
                    VOSK_MIRROR + fileName, VOSK_OFFICIAL + fileName, null));
        }
        for (String[] row : LARGE_FILES) {
            String lang = row[0];
            String fileName = row[1];
            long bytes = Long.parseLong(row[2]);
            if (fileName.isEmpty()) continue;
            out.add(new OfflineModel("vosk-large-" + lang,
                    OfflineModel.Kind.VOICE, OfflineModel.Tier.LARGE, lang,
                    "Vosk " + languageLabel(lang) + " 大模型",
                    "服务器级大模型：文件很大、加载慢并占用大量内存",
                    bytes, false, true,
                    VOSK_OFFICIAL + fileName, null, null));
        }
        return Collections.unmodifiableList(out);
    }

    private static List<OfflineModel> buildPackModels() {
        List<OfflineModel> out = new ArrayList<>();
        out.add(new OfflineModel("voice-base",
                OfflineModel.Kind.PACK, null, "zh-en",
                "语音基础包（X-ASR + 语音标点）",
                "约 259MB；下载后默认 X-ASR 语音与语音标点可用",
                258714902L, false, false,
                "pack:qingyu-ime-4.0.0-voice-base.zip", null, null,
                "e8f1804e1ae21ac6ce5c99d09a480fc2e45e499eb5d5a649f1d658e4a4faf009"));
        // Optional lightweight voice base: TinyASR's zh + en/es/it/pt models
        // plus its Silero VAD. All three are gzip-compressed on HuggingFace and
        // installed as individual files, so no zip pack is downloaded.
        String tinyRepo = "TelegramMessenger/TinyASR" + RESOLVE + "models/";
        List<OfflineModel.FileSpec> tinyFiles = new ArrayList<>();
        tinyFiles.add(new OfflineModel.FileSpec("tinyasr/zh.tzf.gz",
                HF_MIRROR + tinyRepo + "zh.tzf.gz",
                HF_OFFICIAL + tinyRepo + "zh.tzf.gz", 37248428L));
        tinyFiles.add(new OfflineModel.FileSpec("tinyasr/en-es-it-pt.tzf.gz",
                HF_MIRROR + tinyRepo + "en-es-it-pt.tzf.gz",
                HF_OFFICIAL + tinyRepo + "en-es-it-pt.tzf.gz", 32201841L));
        tinyFiles.add(new OfflineModel.FileSpec("tinyasr/silero_vad.onnx.gz",
                HF_MIRROR + tinyRepo + "silero_vad.onnx.gz",
                HF_OFFICIAL + tinyRepo + "silero_vad.onnx.gz", 1936861L));
        long tinyBytes = 37248428L + 32201841L + 1936861L;
        out.add(new OfflineModel("tinyasr-base",
                OfflineModel.Kind.PACK, null, "zh-en",
                "TinyASR 中/英轻量语音包",
                "约 70MB；可选语音基础包，下载后可在首次引导或开发者模式选为默认语音引擎",
                tinyBytes, false, false, null, null, tinyFiles));
        return Collections.unmodifiableList(out);
    }

    private static List<OfflineModel> buildTranslationModels() {
        List<OfflineModel> out = new ArrayList<>();
        addPlugin(out, "trans-zh-en", "中英互译", "zh-en",
                "中→英、英→中；Opus-MT 离线神经翻译，默认不安装",
                dir("zh-en", "Xenova/opus-mt-zh-en",
                        1389, 6381339, 52726552, 60013017),
                dir("en-zh", "Xenova/opus-mt-en-zh",
                        1503, 6380952, 52726553, 60013018));
        out.add(new OfflineModel("zh-variant", OfflineModel.Kind.TRANSLATION,
                null, "zh-Hans-zh-Hant",
                "简繁转换", "简体中文 ↔ 繁體中文；内置词典，无需下载",
                1076489L, true, false, null, null, null));
        addPlugin(out, "trans-en-fr", "English ↔ Français", "en-fr",
                "English → Français / Français → English",
                dir("en-fr", "Xenova/opus-mt-en-fr",
                        1400, 6400000, 49917209, 57181726),
                dir("fr-en", "Xenova/opus-mt-fr-en",
                        1400, 6400000, 49917209, 57181726));
        addPlugin(out, "trans-en-de", "English ↔ Deutsch", "en-de",
                "English → Deutsch / Deutsch → English",
                dir("en-de", "Xenova/opus-mt-en-de",
                        1400, 6400000, 49193752, 56452617),
                dir("de-en", "Xenova/opus-mt-de-en",
                        1400, 6400000, 49193753, 56452618));
        addPlugin(out, "trans-en-es", "English ↔ Español", "en-es",
                "English → Español / Español → English",
                dir("en-es", "Xenova/opus-mt-en-es",
                        1500, 6400000, 52726553, 60013018),
                dir("es-en", "Xenova/opus-mt-es-en",
                        1500, 6400000, 52726552, 60013017));
        addPlugin(out, "trans-en-ru", "English ↔ Русский", "en-ru",
                "English → Русский / Русский → English",
                dir("en-ru", "Xenova/opus-mt-en-ru",
                        1400, 6400000, 51455257, 58731790),
                dir("ru-en", "Xenova/opus-mt-ru-en",
                        1400, 6400000, 51455257, 58731790));
        addPlugin(out, "trans-en-ja", "English ↔ 日本語", "en-ja",
                "English → 日本語 / 日本語 → English；中↔日本語 经 English 中转",
                dir("en-ja", "Xenova/opus-mt-en-jap",
                        1400, 6400000, 43139353, 50350918),
                dir("ja-en", "Xenova/opus-mt-ja-en",
                        1400, 6400000, 50532633, 57801958));
        // The only available English->Korean ONNX export needs a separate
        // SentencePiece source vocabulary and produces unstable mobile output.
        // Keep the validated Korean->English direction; Korean->Chinese/other
        // languages work through English. Target Korean is therefore not
        // offered until a reliable en->ko model is available.
        addPlugin(out, "trans-ko-en", "한국어 → English（单向）", "ko-en",
                "한국어 → English；English → 한국어 暂未提供（中→韩 / 英→韩暂不可用）",
                dir("ko-en", "Xenova/opus-mt-ko-en",
                        1500, 6400000, 52726553, 60013018),
                null);
        return Collections.unmodifiableList(out);
    }

    private static OpusDir dir(String dir, String repo, long configBytes,
                               long tokenizerBytes, long encoderBytes,
                               long decoderBytes) {
        return new OpusDir(dir, repo, configBytes, tokenizerBytes, 293,
                encoderBytes, decoderBytes,
                "encoder_model_int8.onnx", "decoder_model_merged_int8.onnx");
    }

    private static void addPlugin(List<OfflineModel> out, String id, String title,
                                  String pair, String subtitle,
                                  OpusDir first, OpusDir second) {
        List<OfflineModel.FileSpec> files = new ArrayList<>();
        addOpusDir(files, first);
        if (second != null) addOpusDir(files, second);
        long total = 0L;
        for (OfflineModel.FileSpec f : files) total += f.bytes;
        out.add(new OfflineModel(id,
                OfflineModel.Kind.TRANSLATION, null, pair,
                title, subtitle, total, false, false, null, null, files));
    }

    private static void addOpusDir(List<OfflineModel.FileSpec> out, OpusDir d) {
        String mirror = HF_MIRROR + d.repo + RESOLVE;
        String official = HF_OFFICIAL + d.repo + RESOLVE;
        addFile(out, d, "config.json", "config.json", d.configBytes, mirror, official);
        addFile(out, d, "tokenizer.json", "tokenizer.json", d.tokenizerBytes, mirror, official);
        addFile(out, d, "generation_config.json", "generation_config.json",
                d.generationBytes, mirror, official);
        addFile(out, d, d.encoderName, "onnx/" + d.encoderName,
                d.encoderBytes, mirror, official);
        addFile(out, d, d.decoderName, "onnx/" + d.decoderName,
                d.decoderBytes, mirror, official);
    }

    private static void addFile(List<OfflineModel.FileSpec> out, OpusDir d,
                                String localName, String remoteName,
                                long bytes, String mirror, String official) {
        out.add(new OfflineModel.FileSpec(d.dir + "/" + localName,
                mirror + remoteName, official + remoteName, bytes));
    }

    public static List<OfflineModel> voiceModels() {
        return VOICE_MODELS;
    }

    public static List<OfflineModel> translationModels() {
        return TRANSLATION_MODELS;
    }

    public static List<OfflineModel> packModels() {
        return PACK_MODELS;
    }

    public static OfflineModel voiceMedium() {
        return findById("sensevoice-medium");
    }

    public static OfflineModel voiceBase() {
        return findById("voice-base");
    }

    public static OfflineModel tinyAsrBase() {
        return findById("tinyasr-base");
    }

    public static OfflineModel voiceModel(String language, OfflineModel.Tier tier) {
        if (language == null || tier == null) return null;
        if (tier == OfflineModel.Tier.MEDIUM) {
            OfflineModel alias = findById("vosk-medium-" + language);
            return alias != null ? alias : voiceMedium();
        }
        String id = "vosk-" + tier.name().toLowerCase(Locale.ROOT) + "-" + language;
        return findById(id);
    }

    public static OfflineModel findById(String id) {
        if (id == null) return null;
        for (OfflineModel m : VOICE_MODELS) {
            if (id.equals(m.id)) return m;
        }
        for (OfflineModel m : TRANSLATION_MODELS) {
            if (id.equals(m.id)) return m;
        }
        for (OfflineModel m : PACK_MODELS) {
            if (id.equals(m.id)) return m;
        }
        return null;
    }

    public static OfflineModel translationZhEn() {
        return findById("trans-zh-en");
    }

    /**
     * Returns the plugin that owns the two directions between these language
     * tags (a language pair plugin contains both directions).
     */
    public static OfflineModel translationPluginFor(String first, String second) {
        if (first == null || second == null) return null;
        for (OfflineModel m : TRANSLATION_MODELS) {
            if (hasDirection(m, first, second)) return m;
        }
        return null;
    }

    private static boolean hasDirection(OfflineModel model, String first, String second) {
        String prefix = first + "-" + second + "/";
        for (OfflineModel.FileSpec f : model.files) {
            if (f.relativePath.startsWith(prefix)) return true;
        }
        return false;
    }

    public static String languageLabel(String code) {
        if (code == null) return "";
        if ("zh-Hans".equals(code) || "zh-CN".equals(code)) return "简体中文";
        if ("zh-Hant".equals(code)) return "繁體中文";
        for (String[] row : VOICE_LANGUAGES) {
            if (row[0].equals(code)) return row[1];
        }
        return code;
    }

    public static String tierLabel(OfflineModel.Tier tier) {
        if (tier == null) return "";
        switch (tier) {
            case SMALL:
                return "小模型";
            case LARGE:
                return "大模型";
            default:
                return "中模型";
        }
    }

    public static String humanSize(long bytes) {
        if (bytes >= 1000L * 1000L * 1000L) {
            return String.format(Locale.ROOT, "%.1f GB", bytes / 1000000000.0);
        }
        if (bytes >= 1000L * 1000L) {
            return Math.round(bytes / 1000000.0) + " MB";
        }
        if (bytes >= 1000L) return Math.round(bytes / 1000.0) + " KB";
        return bytes + " B";
    }
}
