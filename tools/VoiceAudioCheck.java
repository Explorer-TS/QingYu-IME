import com.local.qingyuime.ime.VoiceAudio;

public class VoiceAudioCheck {
    static int failed = 0;
    static void check(boolean ok, String msg) {
        System.out.println((ok ? "OK  " : "FAIL") + " " + msg);
        if (!ok) failed++;
    }
    static double rms(short[] a) {
        double s = 0;
        for (short v : a) s += (double) v * v;
        return Math.sqrt(s / Math.max(1, a.length));
    }
    static short[] tone(int n, double amp) {
        short[] a = new short[n];
        for (int i = 0; i < n; i++) a[i] = (short) Math.round(Math.sin(2 * Math.PI * 440 * i / 16000.0) * amp);
        return a;
    }
    public static void main(String[] args) {
        short[] quiet = tone(16000, 150);
        short[] boosted = VoiceAudio.normalize(quiet);
        check(rms(boosted) > rms(quiet) * 2.5, "quiet voice is boosted");
        check(rms(boosted) <= 5000, "boosted level is sane");

        short[] loud = tone(16000, 12000);
        short[] loudOut = VoiceAudio.normalize(loud);
        check(rms(loudOut) < rms(loud) * 1.5, "loud voice is not over-amplified");
        check(rms(loudOut) <= 13000, "loud voice stays bounded");

        short[] silent = new short[16000];
        check(rms(VoiceAudio.normalize(silent)) == 0, "silence stays silent");

        short[] burst = new short[16000];
        short[] tone = tone(8000, 120);
        System.arraycopy(tone, 0, burst, 4000, tone.length);
        short[] burstOut = VoiceAudio.normalize(burst);
        check(rms(burstOut) > rms(burst) * 2.0, "speech burst is amplified");

        System.out.println(failed == 0 ? "ALL PASS" : ("FAILED " + failed));
        if (failed != 0) System.exit(1);
    }
}
