package com.local.qingyuime.ime;

/**
 * Offline pre-processing applied to recorded speech before it is fed to SenseVoice.
 * Quiet speech is the common failure mode of small offline models; this is a
 * conservative automatic level control that raises only non-silent speech and
 * never clips the result.
 */
public final class VoiceAudio {
    /** Target RMS for speech frames (about -19 dBFS). */
    static final float TARGET_RMS = 3500f;
    /** Hard ceiling for the amplified signal to avoid clipping. */
    static final float TARGET_PEAK = 30000f;
    /** Never amplify frames whose strongest level is below this. */
    static final float MIN_SPEECH_RMS = 40f;
    /** Below this raw level the microphone is almost certainly only picking up room noise. */
    static final float MIN_RECOGNITION_RMS = 120f;
    static final float MAX_GAIN = 30f;
    private static final int FRAME = 320; // 20 ms at 16 kHz

    private VoiceAudio() {
    }

    public static short[] normalize(short[] input, int length) {
        if (input == null || length <= 0) return new short[0];
        if (length > input.length) length = input.length;
        double mean = 0;
        for (int i = 0; i < length; i++) mean += input[i];
        mean /= length;

        double rms;
        double peak = 0;
        for (int i = 0; i < length; i++) {
            double v = input[i] - mean;
            if (Math.abs(v) > peak) peak = Math.abs(v);
        }
        int frames = length / FRAME;
        if (frames < 1) {
            double sum = 0;
            for (int i = 0; i < length; i++) {
                double v = input[i] - mean;
                sum += v * v;
            }
            rms = Math.sqrt(sum / length);
        } else {
            double[] levels = new double[frames];
            double max = 0;
            for (int f = 0; f < frames; f++) {
                double sum = 0;
                int start = f * FRAME;
                for (int i = start; i < start + FRAME; i++) {
                    double v = input[i] - mean;
                    sum += v * v;
                }
                levels[f] = Math.sqrt(sum / FRAME);
                if (levels[f] > max) max = levels[f];
            }
            double threshold = Math.max(MIN_SPEECH_RMS, max * 0.25);
            double sum = 0;
            int count = 0;
            for (double level : levels) {
                if (level >= threshold) {
                    sum += level * level;
                    count++;
                }
            }
            rms = count == 0 ? max : Math.sqrt(sum / count);
            if (max < MIN_SPEECH_RMS) rms = 0;
        }
        double gain = 1.0;
        if (rms >= MIN_SPEECH_RMS) {
            gain = Math.min(MAX_GAIN, TARGET_RMS / rms);
            if (peak > 0) gain = Math.min(gain, TARGET_PEAK / peak);
            if (gain < 1.0) gain = 1.0;
        }
        short[] out = new short[length];
        for (int i = 0; i < length; i++) {
            double v = (input[i] - mean) * gain;
            if (v > 32767) v = 32767;
            if (v < -32768) v = -32768;
            out[i] = (short) Math.round(v);
        }
        return out;
    }

    public static short[] normalize(short[] input) {
        return normalize(input, input == null ? 0 : input.length);
    }

    /**
     * A cheap pre-decode gate. Small offline models like to invent words such
     * as "yeah okay" when fed amplified room noise; this rejects recordings
     * that never contain a speech-level frame.
     */
    public static boolean hasSpeechForRecognition(short[] input, int length) {
        if (input == null || length <= 0) return false;
        if (length > input.length) length = input.length;
        if (length <= 0) return false;
        double mean = 0;
        for (int i = 0; i < length; i++) mean += input[i];
        mean /= length;
        double maxFrame = 0;
        int frames = length / FRAME;
        if (frames < 1) {
            double sum = 0;
            for (int i = 0; i < length; i++) {
                double v = input[i] - mean;
                sum += v * v;
            }
            maxFrame = Math.sqrt(sum / length);
        } else {
            for (int f = 0; f < frames; f++) {
                double sum = 0;
                int start = f * FRAME;
                for (int i = start; i < start + FRAME; i++) {
                    double v = input[i] - mean;
                    sum += v * v;
                }
                double level = Math.sqrt(sum / FRAME);
                if (level > maxFrame) maxFrame = level;
            }
        }
        return maxFrame >= MIN_RECOGNITION_RMS;
    }
}
