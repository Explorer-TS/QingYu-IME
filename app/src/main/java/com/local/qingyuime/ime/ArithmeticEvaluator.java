package com.local.qingyuime.ime;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * Small arithmetic evaluator for the number-page "=" key.
 *
 * <p>Supports decimal numbers, + - * /, parentheses and unary signs. Chinese
 * multiplication/division signs and full-width variants are accepted. The
 * result is rounded to at most 10 decimal places and printed without
 * scientific notation.</p>
 */
public final class ArithmeticEvaluator {
    private static final MathContext MC = MathContext.DECIMAL128;
    private static final int RESULT_SCALE = 10;

    private ArithmeticEvaluator() {
    }

    /** Returns the contiguous arithmetic expression immediately before a trailing "=". */
    public static String expressionBeforeEquals(String beforeCursor) {
        if (beforeCursor == null || !beforeCursor.endsWith("=")) return null;
        int end = beforeCursor.length() - 1;
        int start = end;
        while (start > 0 && isExpressionChar(beforeCursor.charAt(start - 1))) {
            start--;
        }
        String expression = beforeCursor.substring(start, end).trim();
        return expression.isEmpty() ? null : expression;
    }

    /** Returns a formatted result, or null for an incomplete/invalid expression. */
    public static String evaluate(String expression) {
        if (expression == null) return null;
        String normalized = normalize(expression);
        if (normalized.trim().isEmpty()) return null;
        try {
            Parser parser = new Parser(normalized);
            BigDecimal value = parser.parseExpression();
            parser.skipSpaces();
            if (!parser.atEnd()) return null;
            return format(value);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static boolean isExpressionChar(char c) {
        return (c >= '0' && c <= '9')
                || (c >= '\uff10' && c <= '\uff19')
                || c == '.'
                || c == '+' || c == '-' || c == '*' || c == '/' || c == '%'
                || c == '\u00d7' || c == '\u00f7' // × ÷
                || c == '\uff0b' || c == '\uff0d' || c == '\uff0a' || c == '\uff0f'
                || c == '\uff08' || c == '\uff09'
                || c == '(' || c == ')'
                || c == ' ' || c == '\t';
    }

    private static String normalize(String expression) {
        StringBuilder out = new StringBuilder(expression.length());
        for (int i = 0; i < expression.length(); i++) {
            char c = expression.charAt(i);
            switch (c) {
                case '\u00d7':
                case '\uff0a':
                    out.append('*');
                    break;
                case '\u00f7':
                case '\uff0f':
                    out.append('/');
                    break;
                case '\uff0b':
                    out.append('+');
                    break;
                case '\uff0d':
                    out.append('-');
                    break;
                case '\uff08':
                    out.append('(');
                    break;
                case '\uff09':
                    out.append(')');
                    break;
                default:
                    if (c >= '\uff10' && c <= '\uff19') {
                        out.append((char) ('0' + (c - '\uff10')));
                    } else {
                        out.append(c);
                    }
                    break;
            }
        }
        return out.toString();
    }

    private static String format(BigDecimal value) {
        BigDecimal rounded = value.setScale(RESULT_SCALE, RoundingMode.HALF_UP);
        BigDecimal stripped = rounded.stripTrailingZeros();
        if (stripped.scale() < 0) stripped = stripped.setScale(0, RoundingMode.UNNECESSARY);
        return stripped.toPlainString();
    }

    private static final class Parser {
        private final String s;
        private int pos;

        Parser(String s) {
            this.s = s;
        }

        boolean atEnd() {
            return pos >= s.length();
        }

        void skipSpaces() {
            while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) pos++;
        }

        BigDecimal parseExpression() {
            BigDecimal value = parseTerm();
            while (true) {
                skipSpaces();
                if (pos >= s.length()) return value;
                char op = s.charAt(pos);
                if (op != '+' && op != '-') return value;
                pos++;
                BigDecimal rhs = parseTerm();
                value = op == '+' ? value.add(rhs, MC) : value.subtract(rhs, MC);
            }
        }

        BigDecimal parseTerm() {
            BigDecimal value = parseFactor();
            while (true) {
                skipSpaces();
                if (pos >= s.length()) return value;
                char op = s.charAt(pos);
                if (op != '*' && op != '/' && op != '%') return value;
                pos++;
                BigDecimal rhs = parseFactor();
                if (op == '/') {
                    if (rhs.signum() == 0) throw new ArithmeticException("division by zero");
                    value = value.divide(rhs, MC);
                } else if (op == '%') {
                    if (rhs.signum() == 0) throw new ArithmeticException("division by zero");
                    value = value.remainder(rhs, MC);
                } else {
                    value = value.multiply(rhs, MC);
                }
            }
        }

        BigDecimal parseFactor() {
            skipSpaces();
            if (pos >= s.length()) throw new IllegalArgumentException("missing operand");
            char c = s.charAt(pos);
            if (c == '+' || c == '-') {
                pos++;
                BigDecimal value = parseFactor();
                return c == '-' ? value.negate() : value;
            }
            if (c == '(') {
                pos++;
                BigDecimal value = parseExpression();
                skipSpaces();
                if (pos >= s.length() || s.charAt(pos) != ')') {
                    throw new IllegalArgumentException("missing closing parenthesis");
                }
                pos++;
                return value;
            }
            int start = pos;
            boolean digit = false;
            boolean dot = false;
            while (pos < s.length()) {
                char ch = s.charAt(pos);
                if (ch >= '0' && ch <= '9') {
                    digit = true;
                    pos++;
                } else if (ch == '.' && !dot) {
                    dot = true;
                    pos++;
                } else {
                    break;
                }
            }
            if (!digit) throw new IllegalArgumentException("missing number");
            return new BigDecimal(s.substring(start, pos));
        }
    }
}
