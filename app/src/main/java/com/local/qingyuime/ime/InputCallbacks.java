package com.local.qingyuime.ime;

/** All keyboard/panel events consumed by the IME service. */
public interface InputCallbacks {
    void onLetter(char c);

    void onT9Digit(int digit);

    void onShift();

    void onBackspace();

    void onUndo();

    /** Long-press backspace then swipe up: delete everything before the caret. */
    void onDeleteAllBeforeCursor();

    void onSpace();

    void onEnter();

    void onPunctuation(String text);

    void onInsertText(String text);

    /** A tap on the pinyin composition row; index is a character offset. */
    void onPinyinTap(int index);

    void onOpenSymbols();

    void onOpenNumbers();

    void onToggleLanguage();

    void onOpenHandwriting();

    void onOpenCnQwerty();

    void onOpenCnT9();

    void onOpenCnFourteen();

    void onOpenCnWubi();

    void onOpenCnCangjie();

    void onOpenCnStroke();

    void onOpenCnMorse();

    void onBack();

    void onSymbolMore();

    void onSwitchInputMode();

    void onCandidate(Candidate candidate);

    void onCandidateBack();

    void onCopy();

    void onPaste();

    void onOpenClipboard();

    void onClipboardItem(String text);

    void onClipboardClear();

    void onClipboardClose();

    void onOpenEmoji();

    void onFloatingChanged(boolean floating);

    void onFloatingMove(int dx, int dy);

    void onFloatingResize(int deltaPercent);

    void onFloatingResizeTo(int percent);

    void onOpenTranslate();

    void onTranslateTarget(String targetCode);

    void onTranslateSource(String sourceCode);

    void onTranslateReplace();

    void onTranslateCopy();

    void onTranslateClose();

    void onTranslateVoiceStart();

    void onTranslateVoiceEnd();

    void onOpenSettings();

    /** Horizontal cursor trackpad: -1 moves left, +1 moves right. */
    void onCursorSlide(int direction);

    void onVoiceStart();

    void onVoiceMove(float x, float y);

    void onVoiceEnd(float x, float y);

    void onVoiceCancel();

    void onSelectAll();

    void onHandwritingStroke(float[] points, int[] counts,
                             byte[] gray, int width, int height);

    void onHandwritingEmpty();

    void onHandwritingSpace();

    void onHandwritingEnter();

    void onHandwritingDeleteText();

    void onHideKeyboard();

    void onClearComposition();

    /** Number-page equals key: insert =, or complete a trailing expression. */
    void onEquals();

}
