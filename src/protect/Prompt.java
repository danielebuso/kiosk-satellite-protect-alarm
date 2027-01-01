package protect;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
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
        if (disarming || blocked || review.blocked() || review.warning() || review.total == 0)
            return "";
        return tr("allClear");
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
            badge.setBackground(tile(t, "primaryContainer", 26));
            badge.setScaleType(ImageView.ScaleType.CENTER);
            header.addView(badge, t.px(52), t.px(52));
        }
        LinearLayout labels = new LinearLayout(body.getContext());
        labels.setOrientation(LinearLayout.VERTICAL);
        if (symbol != null)
            labels.setPaddingRelative(t.px(14), 0, 0, 0);
        header.addView(labels, -1, -2);
        String title = tr(blocked ? "armingTitle" : "askArm").replace("{profile}", action);
        line(labels, t, title, 22, "onSurface").setPadding(0, 0, 0, 0);
        String summary = closedSummary();
        if (!summary.isEmpty()) {
            TextView ok = line(labels, t, summary, 16, "success");
            ok.setPadding(0, t.px(4), 0, 0);
            ok.setGravity(Gravity.CENTER_VERTICAL);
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
        if (!panel.live)
            confirm = tr("simulate") + " · " + confirm;
        TextView ok = actionButtons(body, t, confirm, warning || !panel.live);
        ok.setOnClickListener(v -> answer.reply(""));
    }

    private TextView actionButtons(LinearLayout body, KsTheme t, String label, boolean stacked) {
        LinearLayout actions = new LinearLayout(body.getContext());
        actions.setOrientation(stacked ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        actions.setBaselineAligned(false);
        actions.setPadding(0, t.px(disarming ? 16 : 8), 0, 0);
        body.addView(actions, -1, -2);
        TextView cancel = button(actions, t, tr("cancel"), false);
        cancel.setOnClickListener(v -> {
            reset();
            answer.reply(null);
        });
        TextView ok = button(actions, t, label, true);
        if (stacked) {
            actions.bringChildToFront(cancel);
            ((LinearLayout.LayoutParams) cancel.getLayoutParams()).topMargin = t.px(6);
        } else {
            cancel.setLayoutParams(new LinearLayout.LayoutParams(0, -1, 1));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, 1);
            params.setMarginStart(t.px(12));
            ok.setLayoutParams(params);
            GradientDrawable outline = tile(t, "surfaceContainerHigh", 100);
            outline.setStroke(Math.max(1, t.px(1)), t.color("outline"));
            cancel.setBackground(touchFeedback(t, outline));
            cancel.setTextColor(t.color("onSurface"));
        }
        return ok;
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

    private RippleDrawable touchFeedback(KsTheme t, Drawable background) {
        int color = (t.color("onSurface") & 0x00ffffff) | 0x20000000;
        return new RippleDrawable(ColorStateList.valueOf(color), background, null);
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
        TextView dots = line(body, t, "", 20, "onSurface");
        dots.setMinHeight(t.px(52));
        dots.setPadding(0, 0, 0, 0);
        dots.setGravity(Gravity.CENTER);
        dots.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        return dots;
    }

    private TextView disarmButton(LinearLayout body, KsTheme t) {
        TextView ok = actionButtons(body, t, tr("disarm"), false);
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
            b.setBackground(touchFeedback(t, tile(t, "surfaceContainerHighest", 18)));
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
        ok.setTextColor(t.color(ok.isEnabled() ? "onPrimary" : "onSurfaceVariant"));
    }

    private TextView line(LinearLayout box, KsTheme t, String label, int size, String role) {
        TextView v = new TextView(box.getContext());
        t.styleText(v, size, size > 18 ? 600 : 500, role);
        v.setIncludeFontPadding(false);
        v.setText(label);
        v.setPadding(0, 0, 0, t.px(9));
        box.addView(v, -1, -2);
        return v;
    }

    private TextView button(LinearLayout box, KsTheme t, String label, boolean filled) {
        Button b = new Button(box.getContext());
        t.stylePill(b, filled);
        b.setIncludeFontPadding(false);
        b.setTextSize(16);
        b.setMinHeight(t.px(52));
        b.setPadding(t.px(8), t.px(8), t.px(8), t.px(8));
        b.setText(label);
        b.setFilterTouchesWhenObscured(true);
        box.addView(b, -1, -2);
        return b;
    }
}
