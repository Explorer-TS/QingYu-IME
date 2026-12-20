import com.local.qingyuime.ime.ShiftStateMachine;

public class ShiftStateCheck {
    static int failed = 0;
    static void eq(String what, int want, int got) {
        if (want != got) { System.out.println("FAIL " + what + " want=" + want + " got=" + got); failed++; }
    }
    public static void main(String[] args) {
        ShiftStateMachine s = new ShiftStateMachine();
        eq("initial", ShiftStateMachine.OFF, s.get());
        eq("tap1", ShiftStateMachine.ONCE, s.tap());
        eq("tap2", ShiftStateMachine.LOCKED, s.tap());
        eq("tap3", ShiftStateMachine.OFF, s.tap());
        eq("tap4", ShiftStateMachine.ONCE, s.tap());
        if (!s.consumeForLetter()) { System.out.println("FAIL ONCE should uppercase"); failed++; }
        eq("after letter", ShiftStateMachine.OFF, s.get());
        if (s.consumeForLetter()) { System.out.println("FAIL OFF should be lowercase"); failed++; }
        s.tap(); s.tap();
        eq("locked", ShiftStateMachine.LOCKED, s.get());
        if (!s.consumeForLetter()) { System.out.println("FAIL locked should uppercase"); failed++; }
        eq("locked survives", ShiftStateMachine.LOCKED, s.get());
        s.tap();
        eq("unlock", ShiftStateMachine.OFF, s.get());
        if (failed == 0) System.out.println("SHIFT ALL PASS"); else System.exit(1);
    }
}
