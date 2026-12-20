import com.local.qingyuime.offline.translation.OpusMtEngine;

import java.util.Arrays;
import java.util.Locale;

/**
 * Host-side smoke test for the offline Opus-MT engine (NOT part of the Android build).
 *
 * <p>Compile from the repository root. On desktop Java use the standard ONNX Runtime
 * jar (it bundles the native libraries for linux-x64) and an org.json jar:</p>
 *
 * <pre>
 * javac -encoding UTF-8 -source 8 -target 8 \
 *   -cp app/libs/onnxruntime-1.28.0.jar:app/libs/json-20240303.jar \
 *   -d out/engine-test \
 *   app/src/main/java/com/local/qingyuime/offline/translation/*.java \
 *   tools/TranslationSmokeTest.java
 *
 * java -cp out/engine-test:app/libs/onnxruntime-1.28.0.jar:app/libs/json-20240303.jar \
 *   TranslationSmokeTest /path/to/opus-mt-zh-en "生活就像一盒巧克力。"
 * </pre>
 *
 * <p>Download URLs for those host jars are in the agent report / tools notes:
 * onnxruntime 1.28.0 and org.json 20240303 from Maven Central.</p>
 */
public final class TranslationSmokeTest {

    private TranslationSmokeTest() {
    }

    public static void main(String[] args) {
        if (args.length < 1) {
            System.err.println("usage: TranslationSmokeTest <modelDir> [text ...]");
            System.exit(2);
        }
        String modelDir = args[0];
        String[] texts;
        if (args.length > 1) {
            texts = Arrays.copyOfRange(args, 1, args.length);
        } else if (modelDir.toLowerCase(Locale.ROOT).contains("en-zh")) {
            texts = new String[]{"The weather is nice today."};
        } else {
            texts = new String[]{"今天天气很好。"};
        }

        int failures = 0;
        long loadStart = System.nanoTime();
        try (OpusMtEngine engine = new OpusMtEngine(modelDir)) {
            long loadMs = (System.nanoTime() - loadStart) / 1000000L;
            System.out.println("engine loaded in " + loadMs + " ms: " + modelDir);
            for (String text : texts) {
                long start = System.nanoTime();
                OpusMtEngine.Result result = engine.translate(text);
                long elapsedMs = (System.nanoTime() - start) / 1000000L;
                if (result.ok) {
                    System.out.println("[OK]   " + text + " => " + result.text
                            + "  (" + elapsedMs + " ms)");
                } else {
                    failures++;
                    System.out.println("[FAIL] " + text + " => " + result.error
                            + "  (" + elapsedMs + " ms)");
                }
            }
        } catch (Throwable t) {
            failures++;
            System.out.println("[FAIL] engine load: " + t);
            t.printStackTrace(System.out);
        }
        if (failures > 0) {
            System.exit(1);
        }
    }
}
