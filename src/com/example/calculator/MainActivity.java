package com.example.calculator;

import android.animation.ObjectAnimator;
import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.WindowInsets;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    // Pastel night theme
    private static final int KEY_NUM = 0x24FFFFFF;
    private static final int KEY_NUM_EDGE = 0x33FFFFFF;
    private static final int KEY_FN = 0xFFCBBDFF;
    private static final int KEY_OP = 0xFFFF9EB5;
    private static final int KEY_EQ_END = 0xFFFFC59E;
    private static final int TEXT_MAIN = 0xFFFFFFFF;
    private static final int TEXT_ON_FN = 0xFF2B2452;
    private static final int TEXT_DIM = 0xFFB9B0DD;
    private static final int TEXT_KOREAN = 0xFFD7C9FF;
    private static final int TEXT_FUN = 0xFFFFC2D1;

    private static final String[][] KEYS = {
            {"AC", "⌫", "%", Calculator.DIV},
            {"7", "8", "9", Calculator.MUL},
            {"4", "5", "6", Calculator.SUB},
            {"1", "2", "3", Calculator.ADD},
            {"±", "0", ".", "="},
    };

    private final Calculator calc = new Calculator();
    private TextView expressionView;
    private TextView resultView;
    private TextView koreanView;
    private TextView funView;
    private ConfettiView confetti;
    private CatView cat;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(new StarryBackground(getResources().getDisplayMetrics().density));
        int pad = dp(16);
        root.setPadding(pad, pad, pad, pad);
        applySystemBarInsets(root, pad);

        // Display area: fills the space above the keypad, text anchored to the bottom-right.
        LinearLayout display = new LinearLayout(this);
        display.setOrientation(LinearLayout.VERTICAL);
        display.setGravity(Gravity.BOTTOM | Gravity.END);
        display.setPadding(dp(8), 0, dp(8), dp(16));
        root.addView(display, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // Easter-egg message, shown only after a special result.
        funView = new TextView(this);
        funView.setTextColor(TEXT_FUN);
        funView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        funView.setGravity(Gravity.END);
        funView.setContentDescription("fun");
        funView.setVisibility(View.GONE);
        LinearLayout.LayoutParams funLp = matchWrap();
        funLp.bottomMargin = dp(12);
        display.addView(funView, funLp);

        expressionView = new TextView(this);
        expressionView.setTextColor(TEXT_DIM);
        expressionView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        expressionView.setGravity(Gravity.END);
        expressionView.setMaxLines(2);
        expressionView.setContentDescription("expression");
        display.addView(expressionView, matchWrap());

        resultView = new TextView(this);
        resultView.setTextColor(TEXT_MAIN);
        resultView.setGravity(Gravity.END | Gravity.BOTTOM);
        resultView.setMaxLines(1);
        resultView.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        resultView.setAutoSizeTextTypeUniformWithConfiguration(28, 80, 2, TypedValue.COMPLEX_UNIT_SP);
        resultView.setContentDescription("result");
        LinearLayout.LayoutParams resultLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(96));
        resultLp.topMargin = dp(78); // headroom for the cat that lives on the number
        display.addView(resultView, resultLp);

        // The current number read aloud in Korean (e.g. 12,345 → 만 이천삼백사십오).
        koreanView = new TextView(this);
        koreanView.setTextColor(TEXT_KOREAN);
        koreanView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        koreanView.setGravity(Gravity.END);
        koreanView.setMaxLines(2);
        koreanView.setContentDescription("korean");
        display.addView(koreanView, matchWrap());

        // Keypad: 5 rows x 4 columns of square-ish rounded keys.
        LinearLayout keypad = new LinearLayout(this);
        keypad.setOrientation(LinearLayout.VERTICAL);
        int gap = dp(6);
        for (String[] row : KEYS) {
            LinearLayout rowView = new LinearLayout(this);
            rowView.setOrientation(LinearLayout.HORIZONTAL);
            for (String key : row) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(76), 1f);
                lp.setMargins(gap, gap, gap, gap);
                rowView.addView(makeKey(key), lp);
            }
            keypad.addView(rowView, matchWrap());
        }
        root.addView(keypad, matchWrap());

        // Confetti overlay sits above everything and lets touches through.
        FrameLayout frame = new FrameLayout(this);
        frame.addView(root);
        cat = new CatView(this);
        cat.setStage(resultView);
        frame.addView(cat);
        confetti = new ConfettiView(this);
        frame.addView(confetti);
        setContentView(frame);
        render();
    }

    private Button makeKey(String key) {
        Button b = new Button(this);
        b.setText(key);
        b.setAllCaps(false);
        b.setStateListAnimator(null);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, key.equals("AC") ? 24 : 30);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        b.setContentDescription("key " + key);

        boolean fn = key.equals("AC") || key.equals("⌫") || key.equals("%");
        GradientDrawable shape = new GradientDrawable();
        if (key.equals("=")) {
            shape.setOrientation(GradientDrawable.Orientation.TL_BR);
            shape.setColors(new int[]{KEY_OP, KEY_EQ_END});
        } else if (isOperator(key)) {
            shape.setColor(KEY_OP);
        } else if (fn) {
            shape.setColor(KEY_FN);
        } else {
            shape.setColor(KEY_NUM);
            shape.setStroke(dp(1), KEY_NUM_EDGE);
        }
        b.setTextColor(fn ? TEXT_ON_FN : TEXT_MAIN);
        shape.setCornerRadius(dp(28));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), shape, null));

        b.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            onKey(key);
        });
        if (key.equals("⌫")) {
            b.setOnLongClickListener(v -> {
                calc.clear();
                render();
                return true;
            });
        }
        return b;
    }

    @Override
    protected void onResume() {
        super.onResume();
        cat.start();
    }

    @Override
    protected void onPause() {
        cat.stop();
        super.onPause();
    }

    private void onKey(String key) {
        hideFun();
        cat.onKeyPressed();
        switch (key) {
            case "AC": calc.clear(); break;
            case "⌫": calc.backspace(); break;
            case "%": calc.percent(); break;
            case "±": calc.toggleSign(); break;
            case ".": calc.dot(); break;
            case "=":
                calc.equals();
                celebrate();
                break;
            default:
                if (isOperator(key)) calc.operator(key);
                else calc.digit(key.charAt(0));
        }
        render();
    }

    private void render() {
        expressionView.setText(calc.getExpression());
        String d = calc.getDisplay();
        resultView.setText(calc.isError() ? d : Calculator.format(d));
        String korean = calc.isError() || d.equals("0") ? null : KoreanNumber.read(d);
        koreanView.setText(korean == null ? "" : korean);
    }

    private void celebrate() {
        if (calc.isError()) {
            showFun(EasterEggs.DIVIDE_BY_ZERO);
            cat.startle();
            ObjectAnimator.ofFloat(resultView, View.TRANSLATION_X, 0, 30, -30, 24, -24, 12, -12, 0)
                    .setDuration(500).start();
            resultView.performHapticFeedback(HapticFeedbackConstants.REJECT);
            return;
        }
        EasterEggs.Egg egg = EasterEggs.forResult(calc.getDisplay());
        if (egg == null) return;
        showFun(egg.message);
        cat.celebrate();
        if (egg.confetti) {
            confetti.burst();
            resultView.setPivotX(resultView.getWidth());
            resultView.setPivotY(resultView.getHeight());
            resultView.setScaleX(0.6f);
            resultView.setScaleY(0.6f);
            resultView.animate().scaleX(1f).scaleY(1f)
                    .setInterpolator(new OvershootInterpolator(3f)).setDuration(450).start();
        }
    }

    private void showFun(String message) {
        funView.setText(message);
        funView.setVisibility(View.VISIBLE);
        funView.setAlpha(0f);
        funView.setTranslationY(dp(12));
        funView.animate().alpha(1f).translationY(0).setDuration(300).start();
    }

    private void hideFun() {
        funView.animate().cancel();
        funView.setVisibility(View.GONE);
    }

    private static boolean isOperator(String k) {
        return k.equals(Calculator.ADD) || k.equals(Calculator.SUB)
                || k.equals(Calculator.MUL) || k.equals(Calculator.DIV);
    }

    /** Target SDK 35+ draws edge-to-edge, so keep content clear of the status and nav bars. */
    private static void applySystemBarInsets(View root, int basePad) {
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int top, bottom, left, right;
            if (Build.VERSION.SDK_INT >= 30) {
                Insets i = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                top = i.top; bottom = i.bottom; left = i.left; right = i.right;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
                left = insets.getSystemWindowInsetLeft();
                right = insets.getSystemWindowInsetRight();
            }
            v.setPadding(basePad + left, basePad + top, basePad + right, basePad + bottom);
            return insets;
        });
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
