package com.example.calculator;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Calculator state machine. Keeps the expression as a token list (numbers and
 * operators) and evaluates it with standard precedence (× ÷ before + −)
 * using BigDecimal, so 0.1 + 0.2 shows 0.3.
 */
public final class Calculator {
    public static final String ADD = "+";
    public static final String SUB = "−";
    public static final String MUL = "×";
    public static final String DIV = "÷";

    private static final int MAX_DIGITS = 15;
    private static final MathContext MC = new MathContext(20, RoundingMode.HALF_EVEN);

    private final List<String> tokens = new ArrayList<>();
    private String current = "0";
    private String history = "";
    private boolean error = false;
    private boolean justEvaluated = false;
    /** True after an operator, until the next number starts. */
    private boolean awaitingOperand = false;

    public String getDisplay() {
        return error ? "오류" : current;
    }

    /** The expression being built, or the last evaluated expression. */
    public String getExpression() {
        if (error || justEvaluated) return history;
        StringBuilder sb = new StringBuilder();
        for (String t : tokens) sb.append(format(t)).append(' ');
        return sb.toString().trim();
    }

    public void digit(char d) {
        startFreshIfNeeded();
        if (awaitingOperand) {
            current = "0";
            awaitingOperand = false;
        }
        if (countDigits(current) >= MAX_DIGITS) return;
        if (current.equals("0")) current = String.valueOf(d);
        else if (current.equals("-0")) current = "-" + d;
        else current += d;
    }

    public void dot() {
        startFreshIfNeeded();
        if (awaitingOperand) {
            current = "0";
            awaitingOperand = false;
        }
        if (!current.contains(".")) current += ".";
    }

    public void operator(String op) {
        if (error) return;
        justEvaluated = false;
        if (awaitingOperand && !tokens.isEmpty()) {
            tokens.set(tokens.size() - 1, op); // replace the previous operator
            return;
        }
        tokens.add(normalize(current));
        tokens.add(op);
        // Show the running result of what has been entered so far.
        try {
            current = normalize(evaluate(tokens.subList(0, tokens.size() - 1)).toPlainString());
        } catch (ArithmeticException e) {
            fail();
            return;
        }
        awaitingOperand = true;
    }

    public void equals() {
        if (error) return;
        if (tokens.isEmpty()) return;
        List<String> expr = new ArrayList<>(tokens);
        if (awaitingOperand) expr.remove(expr.size() - 1); // trailing operator: ignore it
        else expr.add(normalize(current));
        StringBuilder sb = new StringBuilder();
        for (String t : expr) sb.append(format(t)).append(' ');
        sb.append('=');
        try {
            BigDecimal result = evaluate(expr);
            history = sb.toString();
            current = normalize(result.toPlainString());
        } catch (ArithmeticException e) {
            history = sb.toString();
            fail();
            return;
        }
        tokens.clear();
        awaitingOperand = false;
        justEvaluated = true;
    }

    public void clear() {
        tokens.clear();
        current = "0";
        history = "";
        error = false;
        justEvaluated = false;
        awaitingOperand = false;
    }

    public void backspace() {
        if (error || justEvaluated) {
            clear();
            return;
        }
        if (awaitingOperand) return;
        current = current.substring(0, current.length() - 1);
        if (current.isEmpty() || current.equals("-")) current = "0";
    }

    public void toggleSign() {
        if (error) return;
        if (awaitingOperand) {
            current = "0";
            awaitingOperand = false;
        }
        justEvaluated = false;
        current = current.startsWith("-") ? current.substring(1) : "-" + current;
    }

    public void percent() {
        if (error) return;
        if (awaitingOperand) return;
        justEvaluated = false;
        current = normalize(new BigDecimal(current).divide(BigDecimal.valueOf(100), MC).toPlainString());
    }

    public boolean isError() {
        return error;
    }

    // ---------------------------------------------------------------- internals

    private void startFreshIfNeeded() {
        if (error || justEvaluated) {
            clear();
        }
    }

    private void fail() {
        tokens.clear();
        error = true;
        justEvaluated = false;
        awaitingOperand = false;
        current = "0";
    }

    /** Evaluates number/operator tokens with × ÷ binding tighter than + −. */
    static BigDecimal evaluate(List<String> expr) {
        List<BigDecimal> terms = new ArrayList<>();
        List<String> addOps = new ArrayList<>();
        BigDecimal term = new BigDecimal(expr.get(0));
        for (int i = 1; i + 1 < expr.size(); i += 2) {
            String op = expr.get(i);
            BigDecimal next = new BigDecimal(expr.get(i + 1));
            switch (op) {
                case MUL:
                    term = term.multiply(next, MC);
                    break;
                case DIV:
                    if (next.signum() == 0) throw new ArithmeticException("divide by zero");
                    term = term.divide(next, MC);
                    break;
                default:
                    terms.add(term);
                    addOps.add(op);
                    term = next;
            }
        }
        terms.add(term);
        BigDecimal result = terms.get(0);
        for (int i = 0; i < addOps.size(); i++) {
            result = addOps.get(i).equals(ADD)
                    ? result.add(terms.get(i + 1), MC)
                    : result.subtract(terms.get(i + 1), MC);
        }
        return result;
    }

    /** Canonical plain-string form: no trailing dot or zeros, at most MAX_DIGITS significant digits. */
    static String normalize(String s) {
        if (s.endsWith(".")) s = s.substring(0, s.length() - 1);
        BigDecimal v = new BigDecimal(s).round(new MathContext(MAX_DIGITS, RoundingMode.HALF_EVEN));
        if (v.signum() == 0) return "0";
        v = v.stripTrailingZeros();
        // Very large/small values: keep scientific notation instead of a huge plain string.
        if (v.precision() - v.scale() > MAX_DIGITS || v.scale() > MAX_DIGITS + 4) {
            return v.toString().replace("E+", "E");
        }
        return v.toPlainString();
    }

    private static int countDigits(String s) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) if (Character.isDigit(s.charAt(i))) n++;
        return n;
    }

    /** Adds thousands separators to the integer part for display. */
    public static String format(String s) {
        if (s.equals(ADD) || s.equals(SUB) || s.equals(MUL) || s.equals(DIV)) return s;
        if (s.contains("E")) return s;
        boolean neg = s.startsWith("-");
        String body = neg ? s.substring(1) : s;
        int dot = body.indexOf('.');
        String intPart = dot >= 0 ? body.substring(0, dot) : body;
        String frac = dot >= 0 ? body.substring(dot) : "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < intPart.length(); i++) {
            if (i > 0 && (intPart.length() - i) % 3 == 0) sb.append(',');
            sb.append(intPart.charAt(i));
        }
        return (neg ? "-" : "") + sb + frac;
    }
}
