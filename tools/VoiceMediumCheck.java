import com.local.qingyuime.model.ModelCatalog;
import com.local.qingyuime.model.OfflineModel;

/** Verifies that the medium voice tier resolves every offered language. */
public final class VoiceMediumCheck {
    private static int failed;

    public static void main(String[] args) {
        OfflineModel sense = ModelCatalog.voiceMedium();
        check(sense != null && sense.title.contains("多语言")
                        && sense.subtitle.contains("日本語") && sense.subtitle.contains("한국어"),
                "SenseVoice medium advertises Japanese and Korean");
        check(sense != null && !sense.bundled && sense.zipUrl != null,
                "SenseVoice medium is a downloadable pack");
        for (String language : new String[]{"ru", "fr", "de", "es"}) {
            OfflineModel model = ModelCatalog.voiceModel(language, OfflineModel.Tier.MEDIUM);
            check(model != null && ("vosk-medium-" + language).equals(model.id) && !model.bundled,
                    "medium " + language + " uses " + (model == null ? "null" : model.id));
        }
        check(ModelCatalog.voiceModel("ja", OfflineModel.Tier.MEDIUM) == sense,
                "Japanese medium falls back to the SenseVoice model");
        check(ModelCatalog.voiceModel("ko", OfflineModel.Tier.MEDIUM) == sense,
                "Korean medium falls back to the SenseVoice model");
        System.out.println(failed == 0 ? "VOICE MEDIUM ALL PASS" : "VOICE MEDIUM FAIL " + failed);
        if (failed != 0) System.exit(1);
    }

    private static void check(boolean ok, String what) {
        System.out.println((ok ? "OK   " : "FAIL ") + what);
        if (!ok) failed++;
    }
}
