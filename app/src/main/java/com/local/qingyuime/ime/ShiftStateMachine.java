package com.local.qingyuime.ime;

/**
 * Caps/Shift state for the English keyboard.
 *
 * <p>Tap once  -> next letter is uppercase (ONCE).
 * Tap twice -> uppercase stays on (LOCKED).
 * Tap again -> off (OFF).
 * Typing a letter consumes ONCE, while LOCKED survives until the next Shift tap.
 */
public final class ShiftStateMachine {
    public static final int OFF = 0;
    public static final int ONCE = 1;
    public static final int LOCKED = 2;

    private int state = OFF;

    public int get() {
        return state;
    }

    public int tap() {
        if (state == OFF) {
            state = ONCE;
        } else if (state == ONCE) {
            state = LOCKED;
        } else {
            state = OFF;
        }
        return state;
    }

    public void reset() {
        state = OFF;
    }

    public boolean isUpperCase() {
        return state != OFF;
    }

    /** Returns whether this letter is uppercase and consumes a one-shot shift. */
    public boolean consumeForLetter() {
        boolean upper = state != OFF;
        if (state == ONCE) state = OFF;
        return upper;
    }
}
