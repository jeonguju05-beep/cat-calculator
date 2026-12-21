package com.example.calculator;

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
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final int BG = 0xFF101014;
    private static final int KEY_NUM = 0xFF2A2A31;
    private static final int KEY_FN = 0xFF4A4A52;
    private static final int KEY_OP = 0xFFFF9F0A;
    private static final int TEXT_MAIN = 0xFFF5F5F7;
    private static final int TEXT_DIM = 0xFF8E8E96;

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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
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
        display.addView(resultView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(96)));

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

        setContentView(root);
        render();
    }

    private Button makeKey(String key) {
        Button b = new Button(this);
        b.setText(key);
        b.setAllCaps(false);
        b.setStateListAnimator(null);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, key.equals("AC") ? 24 : 30);
        b.setTextColor(TEXT_MAIN);
        b.setContentDescription("key " + key);

        int color = isOperator(key) || key.equals("=") ? KEY_OP
                : (key.equals("AC") || key.equals("⌫") || key.equals("%")) ? KEY_FN
                : KEY_NUM;
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(24));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), shape, null));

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

    private void onKey(String key) {
        switch (key) {
            case "AC": calc.clear(); break;
            case "⌫": calc.backspace(); break;
            case "%": calc.percent(); break;
            case "±": calc.toggleSign(); break;
            case ".": calc.dot(); break;
            case "=": calc.equals(); break;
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
