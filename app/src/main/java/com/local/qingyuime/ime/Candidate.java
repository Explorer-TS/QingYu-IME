package com.local.qingyuime.ime;

/** One selectable item shown in the candidate strip. */
public final class Candidate {
    public final String text;
    /** How many letters/digits of the current composition this candidate consumes. */
    public final int consume;
    /** True for spelling/nasal correction suggestions. */
    public final boolean corrected;
    /** Small annotation above the candidate: tone-marked pinyin, or an English meaning. */
    public final String reading;
    /** Toneless pinyin letters for a Morse Chinese candidate; empty for other modes. */
    public final String pinyin;
    /** Concatenated dot/dash Morse code for the candidate. */
    public final String morse;

    public Candidate(String text, int consume) {
        this(text, consume, false, "");
    }

    public Candidate(String text, int consume, boolean corrected) {
        this(text, consume, corrected, "");
    }

    public Candidate(String text, int consume, boolean corrected, String reading) {
        this(text, consume, corrected, reading, "", "");
    }

    public Candidate(String text, int consume, boolean corrected, String reading,
                     String pinyin, String morse) {
        this.text = text;
        this.consume = consume;
        this.corrected = corrected;
        this.reading = reading == null ? "" : reading;
        this.pinyin = pinyin == null ? "" : pinyin;
        this.morse = morse == null ? "" : morse;
    }

    @Override
    public String toString() {
        return text + "(" + consume + ")";
    }
}
