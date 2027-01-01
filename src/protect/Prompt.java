package protect;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ImageSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import me.jxl.kiosk.plugins.KsTheme;
import me.jxl.kiosk.plugins.OverlayFactory;

final class Prompt implements OverlayFactory {
    interface Answer {
        void reply(String code);
    }

    private final Panel panel;
    private final String action;
    private final Panel.Review review;
    private final boolean blocked, disarming;
    private final Answer answer;
    private View current;
    private final StringBuilder pin = new StringBuilder();

    Prompt(Panel panel, String action, Panel.Review review, boolean blocked, Answer answer) {
        this.panel = panel;
        this.action = action;
        this.review = review;
        this.blocked = blocked;
        this.answer = answer;
        disarming = action.equals("Disarm");
    }

    private String tr(String key) {
        return panel.tr(key);
    }

    @Override
    public View create(Context context, KsTheme theme) {
        ScrollView root = new ScrollView(context);
        current = root;
        draw(root, theme);
        return root;
    }

    @Override
    public void onThemeChanged(View view, KsTheme theme) {
        if (view == current)
            draw((ScrollView) view, theme);
    }

    @Override
    public void onDestroy(View view) {
        if (view != current)
            return;
        current = null;
        reset();
        answer.reply(null);
    }

    private void reset() {
        for (int i = 0; i < pin.length(); i++) pin.setCharAt(i, '0');
        pin.setLength(0);
    }

    private void draw(ScrollView root, KsTheme t) {
        root.removeAllViews();
        root.setBackground(t.card());
        LinearLayout body = new LinearLayout(root.getContext());
        body.setOrientation(LinearLayout.VERTICAL);
        int p = t.px(t.inset());
        boolean keypad = disarming && panel.live && !blocked;
        body.setPadding(p, keypad ? t.px(10) : p, p, p);
        root.addView(body);
        if (keypad) {
            addKeys(body, t);
            return;
        }
        if (!panel.live)
            line(body, t, tr("previewNoCommand"), 13, "primary");
        if (disarming)
            line(body, t, tr("disarm"), 22, "onSurface");
        else
            addReview(body, t);
        addActions(body, t);
    }

    String closedSummary() {
        if (disarming || blocked || review.warning() || review.total == 0)
            return "";
        return review.total == 1 ? tr("closedContact")
                : tr("closedContacts").replace("{n}", Integer.toString(review.total));
    }

    private void addReview(LinearLayout body, KsTheme t) {
        LinearLayout header = new LinearLayout(body.getContext());
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, 0, 0, t.px(12));
        body.addView(header, -1, -2);
        String icon = action.equals("Night") ? "mdi:moon-waning-crescent" : "mdi:home-export-outline";
        Drawable symbol = t.icon(icon, "onPrimaryContainer");
        if (symbol != null) {
            ImageView badge = new ImageView(body.getContext());
            badge.setImageDrawable(symbol);
            badge.setBackground(tile(t, "primaryContainer", 23));
            badge.setScaleType(ImageView.ScaleType.CENTER);
            header.addView(badge, t.px(46), t.px(46));
        }
        LinearLayout labels = new LinearLayout(body.getContext());
        labels.setOrientation(LinearLayout.VERTICAL);
        if (symbol != null)
            labels.setPaddingRelative(t.px(12), 0, 0, 0);
        header.addView(labels, -1, -2);
        String title = tr(blocked ? "armingTitle" : "askArm").replace("{profile}", action);
        line(labels, t, title, 22, "onSurface").setPadding(0, 0, 0, 0);
        String summary = closedSummary();
        if (!summary.isEmpty()) {
            TextView ok = line(labels, t, summary, 15, "success");
            ok.setPadding(0, t.px(2), 0, 0);
            Drawable check = t.icon("mdi:check-circle-outline", "success");
            if (check == null) {
                ok.setText("✓  " + summary);
            } else {
                check.setBounds(0, 0, t.px(18), t.px(18));
                ok.setCompoundDrawablesRelative(check, null, null, null);
                ok.setCompoundDrawablePadding(t.px(6));
            }
        }
        warnings(body, t, tr("reviewSensorSetup"), review.invalid);
        warnings(body, t, tr("unavailableContacts"), review.unknown);
        if (!review.unknown.isEmpty())
            line(body, t, tr("blockedContact"), 14, "onSurfaceVariant");
        warnings(body, t, tr("tamperingDetected"), review.tamper);
        warnings(body, t, tr("tamperUnavailable"), review.unavailable);
        if (!review.open.isEmpty()) {
            String label = review.open.size() == 1 ? tr("openContact")
                    : tr("openContacts").replace("{n}", Integer.toString(review.open.size()));
            warnings(body, t, label, review.open);
            if (!blocked)
                line(body, t, tr("mayRefuse"), 14, "onSurfaceVariant");
        } else if (!blocked && review.total == 0) {
            line(body, t, tr("noContacts"), 16, "error");
        }
    }

    private void addActions(LinearLayout body, KsTheme t) {
        if (blocked) {
            button(body, t, tr("close"), false).setOnClickListener(v -> answer.reply(null));
            return;
        }
        boolean warning = !disarming && (review.warning() || review.total == 0);
        String confirm = disarming ? tr("disarm") : warning ? tr("armAnyway") : tr("arm");
        LinearLayout actions = new LinearLayout(body.getContext());
        actions.setPadding(0, t.px(6), 0, 0);
        body.addView(actions, -1, -2);
        boolean stacked = warning || !panel.live;
        actions.setOrientation(stacked ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        if (!panel.live)
            confirm = tr("simulate") + " · " + confirm;
        TextView ok = button(actions, t, confirm, true);
        ok.setOnClickListener(v -> answer.reply(""));
        TextView cancel = button(actions, t, tr("cancel"), false);
        cancel.setOnClickListener(v -> answer.reply(null));
        if (!stacked) {
            actions.bringChildToFront(ok);
            cancel.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
            ok.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.3f));
            ok.setPadding(t.px(8), ok.getPaddingTop(), t.px(8), ok.getPaddingBottom());
            cancel.setPadding(t.px(8), cancel.getPaddingTop(), t.px(8), cancel.getPaddingBottom());
        }
    }

    private void warnings(
            LinearLayout body, KsTheme theme, String title, java.util.Map<String, String> entries) {
        if (entries.isEmpty())
            return;
        line(body, theme, title, 16, "error");
        for (String label : entries.values()) line(body, theme, "•  " + label, 16, "onSurface");
    }

    String pinLabel() {
        int n = pin.length();
        if (n == 0)
            return tr("enterPin");
        return "●●●●●●●●".substring(0, n) + "○○○○".substring(Math.min(n, 4));
    }

    private GradientDrawable tile(KsTheme t, String role, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(t.color(role));
        shape.setCornerRadius(t.px(radius));
        return shape;
    }

    private void addKeys(LinearLayout body, KsTheme t) {
        TextView dots = pinHeader(body, t);
        LinearLayout keys = new LinearLayout(body.getContext());
        keys.setOrientation(LinearLayout.VERTICAL);
        body.addView(keys, -1, -2);
        TextView ok = disarmButton(body, t);
        updatePin(t, dots, ok);
        for (String digits : new String[] {"123", "456", "789", "C0⌫"}) {
            LinearLayout row = new LinearLayout(body.getContext());
            row.setPadding(0, t.px(8), 0, 0);
            keys.addView(row, -1, -2);
            for (char key : digits.toCharArray()) {
                keyButton(row, t, key).setOnClickListener(v -> {
                    pressKey(key);
                    updatePin(t, dots, ok);
                });
            }
        }
    }

    private TextView pinHeader(LinearLayout body, KsTheme t) {
        LinearLayout header = new LinearLayout(body.getContext());
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPaddingRelative(t.px(44), 0, 0, 0);
        body.addView(header, -1, -2);
        TextView dots = line(header, t, "", 20, "onSurface");
        dots.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
        dots.setMinHeight(t.px(52));
        dots.setPadding(0, 0, 0, 0);
        dots.setGravity(Gravity.CENTER);
        dots.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        TextView close = button(header, t, "×", false);
        close.setLayoutParams(new LinearLayout.LayoutParams(t.px(44), t.px(44)));
        close.setPadding(0, 0, 0, 0);
        close.setContentDescription(tr("cancel"));
        t.styleText(close, 26, 500, "onSurfaceVariant");
        close.setOnClickListener(v -> {
            reset();
            answer.reply(null);
        });

        return dots;
    }

    private TextView disarmButton(LinearLayout body, KsTheme t) {
        TextView ok = button(body, t, tr("disarm"), true);
        ok.setContentDescription(tr("disarm"));
        ok.setMinHeight(t.px(54));
        ((LinearLayout.LayoutParams) ok.getLayoutParams()).topMargin = t.px(14);
        StateListDrawable background = new StateListDrawable();
        background.addState(new int[]{-android.R.attr.state_enabled}, tile(t, "surfaceContainerHighest", 28));
        background.addState(new int[]{}, ok.getBackground());
        ok.setBackground(background);
        ok.setOnClickListener(v -> {
            if (current == null || pin.length() < 4)
                return;
            String code = pin.toString();
            reset();
            answer.reply(code);
        });
        return ok;
    }

    private TextView keyButton(LinearLayout row, KsTheme t, char key) {
        TextView b = button(row, t, String.valueOf(key), false);
        b.setMinimumWidth(0);
        b.setMinWidth(0);
        b.setPadding(0, 0, 0, 0);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, t.px(64), 1);
        if (row.getChildCount() > 1)
            params.setMarginStart(t.px(8));
        b.setLayoutParams(params);
        if (Character.isDigit(key)) {
            t.styleText(b, 28, 500, "onSurface");
            int ripple = (t.color("onSurface") & 0x00ffffff) | 0x20000000;
            b.setBackground(new RippleDrawable(ColorStateList.valueOf(ripple),
                    tile(t, "surfaceContainerHighest", 18), null));
        } else {
            t.styleText(b, 22, 500, "onSurfaceVariant");
            b.setContentDescription(tr(key == 'C' ? "clear" : "backspace"));
        }
        return b;
    }

    void pressKey(char key) {
        if (key == 'C')
            reset();
        else if (key == '⌫' && pin.length() > 0) {
            pin.setCharAt(pin.length() - 1, '0');
            pin.setLength(pin.length() - 1);
        } else if (key >= '0' && key <= '9' && pin.length() < 8)
            pin.append(key);
    }

    private void updatePin(KsTheme t, TextView dots, TextView ok) {
        int n = pin.length();
        dots.setText(pinLabel());
        dots.setContentDescription(n == 0 ? tr("enterPin") : tr("digits").replace("{n}", Integer.toString(n)));
        dots.setLetterSpacing(n == 0 ? 0f : 0.14f);
        dots.setTextColor(t.color(n == 0 ? "onSurface" : "primary"));
        ok.setEnabled(n >= 4);
        String role = ok.isEnabled() ? "onPrimary" : "onSurfaceVariant";
        t.styleText(ok, 17, 600, role);
        Drawable lock = t.icon("mdi:lock-open-outline", role);
        if (lock != null) {
            lock.setBounds(0, 0, t.px(20), t.px(20));
            SpannableString label = new SpannableString("\uFFFC\u2002" + tr("disarm"));
            label.setSpan(new ImageSpan(lock), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            ok.setText(label);
        }
    }

    private TextView line(LinearLayout box, KsTheme t, String label, int size, String role) {
        TextView v = new TextView(box.getContext());
        t.styleText(v, size, size > 18 ? 600 : 500, role);
        v.setText(label);
        v.setPadding(0, 0, 0, t.px(9));
        box.addView(v, -1, -2);
        return v;
    }

    private TextView button(LinearLayout box, KsTheme t, String label, boolean filled) {
        Button b = new Button(box.getContext());
        t.stylePill(b, filled);
        b.setText(label);
        b.setFilterTouchesWhenObscured(true);
        box.addView(b, -1, -2);
        return b;
    }
}
