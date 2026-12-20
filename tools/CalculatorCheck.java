import com.local.qingyuime.ime.ArithmeticEvaluator;

public final class CalculatorCheck {
    public static void main(String[] args) {
        check("1+2", "3");
        check("1 + 2 × 3", "7");
        check("(2+3)*4", "20");
        check("0.1+0.2", "0.3");
        check("10/3", "3.3333333333");
        check("2×3.5", "7");
        check("10÷4", "2.5");
        check("-3+5", "2");
        check("0*5", "0");
        check("1-1", "0");
        check("（1+2）*4", "12");
        check("10%4", "2");
        check("１２+３", "15");
        check("1+2=", null);
        check("1/0", null);
        check("1+", null);
        check("(1+2", null);
        check("", null);
        checkExpression("价格：12+3=", "12+3");
        checkExpression("1+2=", "1+2");
        checkExpression("1+2", null);
        System.out.println("CalculatorCheck OK");
    }

    private static void check(String expr, String expected) {
        String actual = ArithmeticEvaluator.evaluate(expr);
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(expr + " => " + actual + " (expected " + expected + ")");
        }
    }

    private static void checkExpression(String before, String expected) {
        String actual = ArithmeticEvaluator.expressionBeforeEquals(before);
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(before + " => " + actual + " (expected " + expected + ")");
        }
    }
}
