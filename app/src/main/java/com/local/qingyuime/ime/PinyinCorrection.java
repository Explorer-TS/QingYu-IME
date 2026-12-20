package com.local.qingyuime.ime;

/** One spelling correction for the pinyin currently being composed. */
public final class PinyinCorrection {
    public final String typed;
    public final String corrected;
    /** Range in typed that should be underlined as wrong. */
    public final int markStart;
    public final int markEnd;
    /** True when two adjacent letters were typed in the wrong order. */
    public final boolean swap;

    public PinyinCorrection(String typed, String corrected, int markStart,
                            int markEnd, boolean swap) {
        this.typed = typed == null ? "" : typed;
        this.corrected = corrected == null ? "" : corrected;
        this.markStart = markStart;
        this.markEnd = markEnd;
        this.swap = swap;
    }
}
