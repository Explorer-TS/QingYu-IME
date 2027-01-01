import com.local.qingyuime.model.ModelCatalog;
import com.local.qingyuime.model.OfflineModel;

/** Checks the metadata of the downloadable 4.0.0 model packs. */
public final class ModelPackCheck {
    private static int failed;

    public static void main(String[] args) {
        OfflineModel voice = ModelCatalog.voiceBase();
        check(voice != null && voice.kind == OfflineModel.Kind.PACK
                        && !voice.bundled,
                "voice base pack is a downloadable PACK");
        check(voice != null && voice.title.contains("语音基础包"),
                "voice base pack title");
        check(voice != null && voice.bytes == 258714902L,
                "voice base pack byte count");
        check(voice != null && voice.zipUrl != null
                        && voice.zipUrl.endsWith("qingyu-ime-4.0.0-voice-base.zip"),
                "voice base pack URL");
        check(voice != null && voice.sha256 != null && voice.sha256.length() == 64,
                "voice base pack SHA-256");

        OfflineModel sense = ModelCatalog.voiceMedium();
        check(sense != null && !sense.bundled,
                "SenseVoice medium is downloadable");
        check(sense != null && sense.bytes == 160308527L,
                "SenseVoice pack byte count");
        check(sense != null && sense.zipUrl != null
                        && sense.zipUrl.endsWith("qingyu-ime-4.0.0-sensevoice.zip"),
                "SenseVoice pack URL");
        check(sense != null && sense.sha256 != null && sense.sha256.length() == 64,
                "SenseVoice pack SHA-256");

        check(ModelCatalog.packModels().size() == 2
                        && ModelCatalog.tinyAsrBase() != null
                        && "tinyasr-base".equals(ModelCatalog.tinyAsrBase().id),
                "voice base and TinyASR base are the two optional base packs");
        System.out.println(failed == 0 ? "MODEL PACK ALL PASS" : "MODEL PACK FAIL " + failed);
        if (failed != 0) System.exit(1);
    }

    private static void check(boolean ok, String what) {
        System.out.println((ok ? "OK   " : "FAIL ") + what);
        if (!ok) failed++;
    }
}
