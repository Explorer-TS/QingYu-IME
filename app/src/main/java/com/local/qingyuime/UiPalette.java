package com.local.qingyuime;

import android.content.Context;
import android.content.res.Configuration;

/** Two complete palettes for the keyboard and the setup screen. */
public final class UiPalette {
    public final boolean dark;
    public final int windowBg;
    public final int keyboardBg;
    public final int barBg;
    public final int candidateBg;
    public final int utilityBarBg;
    public final int panelBg;
    public final int keyBg;
    public final int keyStroke;
    public final int functionKeyBg;
    public final int pressedKeyBg;
    public final int accent;
    public final int text;
    public final int subText;
    public final int hintText;
    public final int chipBg;
    public final int chipActiveBg;
    public final int chipText;
    public final int chipActiveText;
    public final int divider;
    public final int cardBg;
    public final int cardStroke;
    public final int inputBg;
    public final int inputStroke;
    public final int buttonBg;
    public final int buttonText;
    public final int buttonStroke;
    public final int primaryButtonBg;
    public final int primaryButtonText;
    public final int entryBg;
    public final int entryStroke;
    public final int statusGood;
    public final int statusWarn;
    public final int statusBad;
    public final int icon;
    public final int padBg;
    public final int padGrid;
    public final int padHint;
    public final int padInk;
    public final int railBg;
    public final int railActiveBg;

    private UiPalette(boolean dark) {
        this.dark = dark;
        this.windowBg = dark ? 0xFF0F1115 : 0xFFF2F4F7;
        this.keyboardBg = dark ? 0xFF17191D : 0xFFE8EBF0;
        this.barBg = dark ? 0xFF202328 : 0xFFF6F7F9;
        this.candidateBg = dark ? 0xFF202328 : 0xFFF6F7F9;
        this.utilityBarBg = dark ? 0xFF1C1F24 : 0xFFE8EBF0;
        this.panelBg = dark ? 0xFF1B1E23 : 0xFFF7F8FA;
        this.keyBg = dark ? 0xFF2B3039 : 0xFFFFFFFF;
        this.keyStroke = dark ? 0x00000000 : 0xFFDCE2EA;
        this.functionKeyBg = dark ? 0xFF3A404C : 0xFFD9DDE4;
        this.pressedKeyBg = dark ? 0xFF42618F : 0xFFBCD7FF;
        this.accent = dark ? 0xFF5B9BFF : 0xFF1F7AFF;
        this.text = dark ? 0xFFF4F6FA : 0xFF16191F;
        this.subText = dark ? 0xFFB8C1CE : 0xFF5B6573;
        this.hintText = dark ? 0xFF95A0AE : 0xFF8A93A2;
        this.chipBg = dark ? 0xFF2B3039 : 0xFFE4E8EE;
        this.chipActiveBg = dark ? 0xFF3D6DB3 : 0xFF1F7AFF;
        this.chipText = dark ? 0xFFE7ECF4 : 0xFF2E3540;
        this.chipActiveText = 0xFFFFFFFF;
        this.divider = dark ? 0xFF4A4F58 : 0xFFD3D9E2;
        this.cardBg = dark ? 0xFF1B1F26 : 0xFFFFFFFF;
        this.cardStroke = dark ? 0xFF2A303A : 0xFFE1E6EE;
        this.inputBg = dark ? 0xFF232830 : 0xFFFFFFFF;
        this.inputStroke = dark ? 0xFF3A404C : 0xFFD5DCE6;
        this.buttonBg = dark ? 0xFF282D36 : 0xFFFFFFFF;
        this.buttonText = dark ? 0xFFB9D1FF : 0xFF1E5FBF;
        this.buttonStroke = dark ? 0xFF3A404C : 0xFFD5DCE6;
        this.primaryButtonBg = dark ? 0xFF3D7BE8 : 0xFF1F7AFF;
        this.primaryButtonText = 0xFFFFFFFF;
        this.entryBg = dark ? 0xFF2B3039 : 0xFFFFFFFF;
        this.entryStroke = dark ? 0xFF3A404C : 0xFFDDE2E9;
        this.statusGood = dark ? 0xFF6BD99B : 0xFF1B7F4C;
        this.statusWarn = dark ? 0xFFF0C45A : 0xFF9A6400;
        this.statusBad = dark ? 0xFFFF9A7A : 0xFFB54A2A;
        this.icon = dark ? 0xFFE7ECF4 : 0xFF2B3038;
        this.padBg = dark ? 0xFF22262E : 0xFFFFFFFF;
        this.padGrid = dark ? 0xFF343A44 : 0xFFE2E6EC;
        this.padHint = dark ? 0xFF8791A0 : 0xFF9AA3B2;
        this.padInk = dark ? 0xFFF3F5F8 : 0xFF14171C;
        this.railBg = dark ? 0xFF3A404C : 0xFFD9DDE4;
        this.railActiveBg = dark ? 0xFF4E5665 : 0xFFC3C8D0;
    }

    public static final UiPalette LIGHT = new UiPalette(false);
    public static final UiPalette DARK = new UiPalette(true);

    public static UiPalette of(boolean dark) {
        return dark ? DARK : LIGHT;
    }

    public static boolean isSystemDark(Context context) {
        int mode = context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return mode == Configuration.UI_MODE_NIGHT_YES;
    }
}
