package com.example.calculator;

/** Reads a plain decimal number string aloud in Korean, e.g. "12345" → "만 이천삼백사십오". */
public final class KoreanNumber {
    private static final String[] DIGITS = {"영", "일", "이", "삼", "사", "오", "육", "칠", "팔", "구"};
    private static final String[] SMALL = {"", "십", "백", "천"};
    private static final String[] BIG = {"", "만", "억", "조", "경", "해"};

    private KoreanNumber() {}

    /** Returns the Korean reading, or null if the value can't be read (scientific notation, too large). */
    public static String read(String number) {
        if (number == null || number.isEmpty() || number.contains("E")) return null;
        boolean negative = number.startsWith("-");
        String body = negative ? number.substring(1) : number;
        int dot = body.indexOf('.');
        String intPart = dot >= 0 ? body.substring(0, dot) : body;
        String frac = dot >= 0 ? body.substring(dot + 1) : "";
        intPart = intPart.replaceFirst("^0+(?=.)", "");
        if (intPart.length() > BIG.length * 4) return null;

        StringBuilder sb = new StringBuilder();
        if (negative) sb.append("마이너스 ");
        sb.append(readInteger(intPart));
        if (!frac.isEmpty()) {
            sb.append(" 점 ");
            for (int i = 0; i < frac.length(); i++) sb.append(DIGITS[frac.charAt(i) - '0']);
        }
        return sb.toString();
    }

    private static String readInteger(String s) {
        if (s.equals("0")) return "영";
        StringBuilder out = new StringBuilder();
        int groups = (s.length() + 3) / 4;
        for (int g = groups - 1; g >= 0; g--) {
            int end = s.length() - g * 4;
            int start = Math.max(0, end - 4);
            int value = Integer.parseInt(s.substring(start, end));
            if (value == 0) continue;
            String part = readGroup(value);
            // Korean drops the leading "일" in "일만" (10,000 is read "만").
            if (g == 1 && value == 1 && out.length() == 0) part = "";
            if (out.length() > 0) out.append(' ');
            out.append(part).append(BIG[g]);
        }
        return out.toString();
    }

    /** Reads 1..9999; "일" is dropped before 십/백/천 (10 → 십, 100 → 백). */
    private static String readGroup(int value) {
        StringBuilder sb = new StringBuilder();
        for (int pos = 3; pos >= 0; pos--) {
            int d = (value / (int) Math.pow(10, pos)) % 10;
            if (d == 0) continue;
            if (!(d == 1 && pos > 0)) sb.append(DIGITS[d]);
            sb.append(SMALL[pos]);
        }
        return sb.toString();
    }
}
