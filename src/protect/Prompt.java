package protect;

import android.content.Context;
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
    private final String action, profile;
    private final Panel.Review review;
    private final boolean blocked, disarming;
    private final Answer answer;
    private View current;
    private final StringBuilder pin = new StringBuilder();

    Prompt(Panel panel, String action, String active, Panel.Review review, boolean blocked, Answer answer) {
        this.panel = panel;
        this.action = action;
        this.review = review;
        this.blocked = blocked;
        this.answer = answer;
        disarming = action.equals("Disarm");
        profile = disarming ? active : action;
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
        body.setPadding(p, p, p, p);
        root.addView(body);
        boolean warning = blocked || review.warning();
        if (!panel.live)
            line(body, t, tr("previewNoCommand"), 13, "primary");
        String title = disarming ? tr("disarmPrefix") : tr("askArm");
        if (!review.name.isEmpty())
            line(body, t, review.name, 15, "onSurfaceVariant");
        line(body, t, title + profile + "?", 22, "onSurface");
        warnings(body, t, tr("reviewSensorSetup"), review.invalid);
        warnings(body, t, tr("unavailableContacts"), review.unknown);
        warnings(body, t, tr("tamperingDetected"), review.tamper);
        warnings(body, t, tr("tamperUnavailable"), review.unavailable);
        if (!review.open.isEmpty()) {
            line(body, t, tr("openContacts") + " (" + review.open.size() + ")", 16,
                    "error");
            for (String name : review.open.values()) line(body, t, "•  " + name, 16, "onSurface");
            if (!blocked)
                line(body, t, tr("mayRefuse"),
                        14, "onSurfaceVariant");
        } else if (!warning && !disarming) {
            line(body, t,
                    review.total == 0 ? tr("noContacts")
                                      : tr("contactsCheckedAndClosed")
                                    + " (" + review.total + ")",
                    16, "onSurfaceVariant");
        }
        boolean keypad = disarming && panel.live;
        if (keypad)
            addKeys(body, t);
        String confirm = disarming ? tr("disarm")
                : warning          ? tr("armAnyway")
                                   : tr("armPrefix") + profile;
        if (!panel.live)
            confirm = tr("simulate") + " · " + confirm;
        if (!blocked) {
            TextView ok = button(body, t, confirm, true);
            ok.setOnClickListener(v -> {
                if (root != current || keypad && pin.length() == 0)
                    return;
                String code = pin.toString();
                reset();
                answer.reply(code);
            });
        }
        button(body, t, blocked ? tr("close") : tr("cancel"), false)
                .setOnClickListener(v -> {
                    reset();
                    answer.reply(null);
                });
    }

    private void warnings(
            LinearLayout body, KsTheme theme, String title, java.util.Map<String, String> entries) {
        if (entries.isEmpty())
            return;
        line(body, theme, title, 16, "error");
        for (String label : entries.values()) line(body, theme, "•  " + label, 16, "onSurface");
    }

    private String pinLabel() {
        return pin.length() == 0 ? tr("enterPin")
                                 : "••••••••".substring(0, pin.length());
    }

    private void addKeys(LinearLayout body, KsTheme t) {
        TextView dots = line(body, t, pinLabel(), 18, "primary");
        dots.setGravity(Gravity.CENTER);
        for (String keys : new String[] {"123", "456", "789", "C0⌫"}) {
            LinearLayout row = new LinearLayout(body.getContext());
            body.addView(row);
            for (char key : keys.toCharArray()) {
                TextView b = button(row, t, String.valueOf(key), false);
                b.setMinimumWidth(0);
                b.setMinWidth(0);
                b.setPadding(0, 0, 0, 0);
                b.setLayoutParams(new LinearLayout.LayoutParams(0, t.px(50), 1));
                t.styleText(b, 20, 600, "onSurface");
                b.setOnClickListener(v -> {
                    if (key == 'C')
                        reset();
                    else if (key == '⌫') {
                        if (pin.length() > 0) {
                            pin.setCharAt(pin.length() - 1, '0');
                            pin.setLength(pin.length() - 1);
                        }
                    } else if (pin.length() < 8)
                        pin.append(key);
                    dots.setText(pinLabel());
                });
            }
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
