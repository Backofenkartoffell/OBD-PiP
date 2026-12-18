package de.e91.kuehlmittel;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * One setting in the settings screen, always built the same way: name on the left, value on the right.
 * <ul>
 *   <li>On/off ({@link #toggle}): tap or press the knob to switch.</li>
 *   <li>Choice or number: ‹ and › change the value by touch. With the car controller the row is
 *       a single stop: press the knob to edit, turn to change the value, press again (or Back) to finish.</li>
 * </ul>
 */
final class SettingRow extends LinearLayout implements Ui.Editable {
    interface Names { String get(int v); }
    interface Change { void on(int v); }

    static final int ACCENT = 0xFFFF9F0A;

    private final int min, max;
    private final boolean wrap, toggle;
    private final Names names;
    private final Change change;
    private final TextView label, hint, valueText, prev, next;
    private final String hintText;
    private int value;
    private boolean editing;

    private SettingRow(Context c, String name, String hintText, int min, int max, int value,
                       boolean wrap, boolean toggle, Names names, Change change) {
        super(c);
        this.min = min; this.max = max; this.wrap = wrap; this.toggle = toggle;
        this.names = names; this.change = change; this.hintText = hintText;
        this.value = Math.max(min, Math.min(max, value));
        boolean narrow = !toggle && c.getResources().getConfiguration().screenWidthDp < 520;
        setOrientation(narrow ? VERTICAL : HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setMinimumHeight(Ui.dp(c, 60));
        setPadding(Ui.dp(c, 12), Ui.dp(c, 6), Ui.dp(c, 8), Ui.dp(c, 6));
        setFocusable(true);
        setClickable(true);
        Ui.ring(this);

        LinearLayout left = new LinearLayout(c);
        left.setOrientation(VERTICAL);
        label = new TextView(c);
        label.setText(name);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        label.setTextColor(0xFFF2F2F2);
        left.addView(label);
        hint = new TextView(c);
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        hint.setTextColor(0xFF9AA0A6);
        left.addView(hint);
        showHint(false);
        addView(left, narrow ? new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
                : new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));

        LinearLayout right = new LinearLayout(c);
        right.setOrientation(HORIZONTAL);
        right.setGravity(Gravity.CENTER_VERTICAL);
        prev = arrow(c, "‹", -1);
        next = arrow(c, "›", 1);
        valueText = new TextView(c);
        valueText.setGravity(Gravity.CENTER);
        valueText.setTypeface(Typeface.DEFAULT_BOLD);
        if (toggle) {
            valueText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            valueText.setMinWidth(Ui.dp(c, 64));
            valueText.setPadding(Ui.dp(c, 12), Ui.dp(c, 6), Ui.dp(c, 12), Ui.dp(c, 6));
            right.addView(valueText);
        } else {
            valueText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
            valueText.setMaxLines(2);
            valueText.setPadding(Ui.dp(c, 4), 0, Ui.dp(c, 4), 0);
            right.addView(prev);
            // Same width in every row, so all ‹ › line up.
            right.addView(valueText, new LayoutParams(Ui.dp(c, 170), LayoutParams.WRAP_CONTENT));
            right.addView(next);
        }
        LayoutParams rp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        if (narrow) rp.gravity = Gravity.END;
        addView(right, rp);

        setOnClickListener(v -> {
            // Touch only; the knob is handled by the activity (press = edit / switch).
            if (!isInTouchMode()) return;
            if (this.toggle || this.wrap) step(1);
        });
        show();
    }

    /** On/off. */
    static SettingRow toggle(Context c, String name, String hint, boolean on, Change change) {
        return new SettingRow(c, name, hint, 0, 1, on ? 1 : 0, true, true,
                v -> v == 1 ? T.t("On", "An") : T.t("Off", "Aus"), change);
    }

    /** One of several named choices; goes round at the end. */
    static SettingRow choice(Context c, String name, String hint, String[] choices, int value, Change change) {
        return new SettingRow(c, name, hint, 0, choices.length - 1, value, true, false, v -> choices[v], change);
    }

    /** A number or level from min to max; stops at both ends. */
    static SettingRow number(Context c, String name, String hint, int min, int max, int value, Names names, Change change) {
        return new SettingRow(c, name, hint, min, max, value, false, false, names, change);
    }

    private TextView arrow(Context c, String s, int d) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30);
        t.setGravity(Gravity.CENTER);
        t.setTextColor(0xFFDDDDDD);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF2E333A);
        g.setCornerRadius(Ui.dp(c, 10));
        t.setBackground(g);
        t.setOnClickListener(v -> step(d));
        t.setFocusable(false);   // the knob stops on the whole row, not on each arrow
        LayoutParams lp = new LayoutParams(Ui.dp(c, 52), Ui.dp(c, 48));
        t.setLayoutParams(lp);
        return t;
    }

    int value() { return value; }
    boolean isToggle() { return toggle; }
    boolean isOn() { return value == 1; }
    /** Number of choices of a choice row (0 for numbers): two choices switch with one press. */
    int choices() { return wrap ? max - min + 1 : 0; }

    @Override public void step(int d) {
        int nv = value + d;
        if (wrap) nv = min + Math.floorMod(nv - min, max - min + 1);
        else nv = Math.max(min, Math.min(max, nv));
        if (nv == value) return;
        value = nv;
        show();
        if (change != null) change.on(value);
    }

    @Override public void setEditing(boolean on) {
        editing = on;
        show();
    }

    @Override public void setEnabled(boolean on) {
        super.setEnabled(on);
        setFocusable(on);
        setAlpha(on ? 1f : 0.4f);
        prev.setEnabled(on);
        next.setEnabled(on);
    }

    private void showHint(boolean edit) {
        String s = edit ? T.t("Turn to change · press to confirm", "Drehen zum Ändern · Drücken zum Bestätigen") : hintText;
        hint.setText(s == null ? "" : s);
        hint.setTextColor(edit ? ACCENT : 0xFF9AA0A6);
        hint.setVisibility(s == null || s.isEmpty() ? GONE : VISIBLE);
    }

    private void show() {
        String s = names.get(value);
        valueText.setText(s);
        setContentDescription(label.getText() + ": " + s);
        if (toggle) {
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(Ui.dp(getContext(), 16));
            g.setColor(value == 1 ? 0xFF2E7D32 : 0xFF3A3F46);
            valueText.setBackground(g);
            valueText.setTextColor(value == 1 ? 0xFFFFFFFF : 0xFFB0B4B8);
        } else {
            valueText.setTextColor(editing ? ACCENT : 0xFFFFFFFF);
            prev.setAlpha(!wrap && value == min ? 0.35f : 1f);
            next.setAlpha(!wrap && value == max ? 0.35f : 1f);
            prev.setTextColor(editing ? ACCENT : 0xFFDDDDDD);
            next.setTextColor(editing ? ACCENT : 0xFFDDDDDD);
        }
        setBackground(editing ? Ui.round(getContext(), 0x33FF9F0A, 10) : null);
        showHint(editing);
    }
}

/** Shared look of the settings screen. */
final class Ui {
    /** A control that the knob can edit: press to start, turn to change, press to stop. */
    interface Editable {
        void step(int d);
        void setEditing(boolean on);
    }

    static int dp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics());
    }

    static GradientDrawable round(Context c, int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    /** Bright frame around the control that the knob is on; invisible when using touch. */
    static <V extends View> V ring(V v) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(0x22FF9F0A);
        g.setStroke(dp(v.getContext(), 3), SettingRow.ACCENT);
        g.setCornerRadius(dp(v.getContext(), 10));
        StateListDrawable st = new StateListDrawable();
        st.addState(new int[]{android.R.attr.state_focused}, g);
        st.addState(new int[]{}, new ColorDrawable(0));
        v.setForeground(st);
        return v;
    }

    static Drawable buttonBg(Context c, int color) {
        StateListDrawable st = new StateListDrawable();
        st.addState(new int[]{android.R.attr.state_pressed}, round(c, (color & 0x00FFFFFF) | 0xAA000000, 10));
        st.addState(new int[]{}, round(c, color, 10));
        return st;
    }
}
