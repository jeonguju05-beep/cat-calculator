package com.example.calculator;

import java.math.BigDecimal;

/** Special results that earn a message (and sometimes confetti). */
public final class EasterEggs {
    public static final class Egg {
        public final String message;
        public final boolean confetti;

        Egg(String message, boolean confetti) {
            this.message = message;
            this.confetti = confetti;
        }
    }

    private static final BigDecimal HUNDRED_MILLION = new BigDecimal("100000000");

    private EasterEggs() {}

    /** The egg for a result just produced by "=", or null. */
    public static Egg forResult(String result) {
        switch (result) {
            case "1004": return new Egg("천사 😇", true);
            case "777": return new Egg("🎰 잭팟! 🎰", true);
            case "42": return new Egg("삶, 우주, 그리고 모든 것에 대한 해답 🌌", false);
            case "8282": return new Egg("빨리빨리! 🏃💨", false);
            case "2027": return new Egg("새해 복 많이 받으세요 🎍", true);
            case "0": return new Egg("텅… 🫥", false);
        }
        if (result.startsWith("3.14")) return new Egg("π 냄새가 나요 🥧", false);
        try {
            BigDecimal v = new BigDecimal(result);
            if (v.abs().compareTo(HUNDRED_MILLION) >= 0) {
                return v.signum() > 0 ? new Egg("부자다! 💰💰💰", true) : new Egg("빚이 너무 많아요… 😱", false);
            }
        } catch (NumberFormatException ignored) {
        }
        return null;
    }

    public static final String DIVIDE_BY_ZERO = "0으로 나누면 우주가 멸망해요 💥";
}
