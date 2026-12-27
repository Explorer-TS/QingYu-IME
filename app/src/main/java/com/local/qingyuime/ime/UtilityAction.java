package com.local.qingyuime.ime;

/** Assignable functions for the four bottom utility slots. */
public enum UtilityAction {
    SWITCH_IME("切换输入模式"),
    COPY("复制"),
    PASTE("粘贴"),
    CLIPBOARD("剪贴板"),
    HANDWRITING("手写"),
    CN_QWERTY("26键"),
    CN_T9("九键"),
    CN_FOURTEEN("14键"),
    CN_WUBI("五笔"),
    CN_CANGJIE("仓颉"),
    CN_STROKE("笔画"),
    CN_MORSE("摩斯"),
    EMOJI("表情"),
    FLOATING("悬浮键盘"),
    UNDO("撤回"),
    HIDE_KEYBOARD("收起键盘"),
    TRANSLATE("翻译"),
    SETTINGS("设置"),
    NONE("无");

    public final String label;

    UtilityAction(String label) {
        this.label = label;
    }
}
