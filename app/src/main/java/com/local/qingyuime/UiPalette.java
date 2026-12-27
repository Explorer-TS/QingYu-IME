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
    public final int seal;

    private UiPalette(boolean dark) {
        this.dark = dark;
        this.windowBg = dark ? 0xFF141414 : 0xFFF2F2F2;
        this.keyboardBg = dark ? 0xFF1C1C1C : 0xFFE5E5E5;
        this.barBg = dark ? 0xFF222222 : 0xFFF8F8F8;
        this.candidateBg = dark ? 0xFF222222 : 0xFFF7F7F7;
        this.utilityBarBg = dark ? 0xFF181818 : 0xFFDEDEDE;
        this.panelBg = dark ? 0xFF1D1D1D : 0xFFF2F2F2;
        this.keyBg = dark ? 0xFF2B2B2B : 0xFFFCFCFC;
        this.keyStroke = dark ? 0xFF3B3B3B : 0xFFCFCFCF;
        this.functionKeyBg = dark ? 0xFF313131 : 0xFFDFDFDF;
        this.pressedKeyBg = dark ? 0xFF394650 : 0xFFC9D0D8;
        this.accent = dark ? 0xFFA8B7C2 : 0xFF475A66;
        this.text = dark ? 0xFFF0F0F0 : 0xFF1D2022;
        this.subText = dark ? 0xFFB8B8B8 : 0xFF5A5F62;
        this.hintText = dark ? 0xFF8E8E8E : 0xFF727779;
        this.chipBg = dark ? 0xFF2D2D2D : 0xFFE2E2E2;
        this.chipActiveBg = dark ? 0xFFB14536 : 0xFFA94334;
        this.chipText = dark ? 0xFFE8E8E8 : 0xFF2A2D2F;
        this.chipActiveText = 0xFFF8F8F8;
        this.divider = dark ? 0xFF3A3A3A : 0xFFCFCFCF;
        this.cardBg = dark ? 0xFF1D1D1D : 0xFFFAFAFA;
        this.cardStroke = dark ? 0xFF333333 : 0xFFD7D7D7;
        this.inputBg = dark ? 0xFF171717 : 0xFFFDFDFD;
        this.inputStroke = dark ? 0xFF3A3A3A : 0xFFD0D0D0;
        this.buttonBg = dark ? 0xFF262626 : 0xFFF5F5F5;
        this.buttonText = dark ? 0xFFCEDBE3 : 0xFF40525F;
        this.buttonStroke = dark ? 0xFF383838 : 0xFFD0D0D0;
        this.primaryButtonBg = dark ? 0xFF475A66 : 0xFF475A66;
        this.primaryButtonText = 0xFFF8FAFB;
        this.entryBg = dark ? 0xFF1B1B1B : 0xFFFCFCFC;
        this.entryStroke = dark ? 0xFF383838 : 0xFFD0D0D0;
        this.statusGood = dark ? 0xFF8AB296 : 0xFF4F705B;
        this.statusWarn = dark ? 0xFFC9B183 : 0xFF7C6A4E;
        this.statusBad = dark ? 0xFFD98C78 : 0xFFA94334;
        this.icon = dark ? 0xFFE8E8E8 : 0xFF24282A;
        this.padBg = dark ? 0xFF1B1B1B : 0xFFFCFCFC;
        this.padGrid = dark ? 0xFF373737 : 0xFFDDDDDD;
        this.padHint = dark ? 0xFF8F8F8F : 0xFF727779;
        this.padInk = dark ? 0xFFEEEEEE : 0xFF1B1F21;
        this.railBg = dark ? 0xFF2D2D2D : 0xFFE0E0E0;
        this.railActiveBg = dark ? 0xFF3A4650 : 0xFFCBD3DA;
        this.seal = dark ? 0xFFB14536 : 0xFFA94334;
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
