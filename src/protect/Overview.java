package protect;

import java.text.SimpleDateFormat;
import java.util.*;

final class Overview {
    private final Panel panel;
    private boolean highlights;
    private int expanded = -1;

    Overview(Panel panel) {
        this.panel = panel;
    }
    void select(String target) {
        if ("all".equals(target) || "issues".equals(target)) {
            highlights = "issues".equals(target);
            expanded = -1;
        } else if (target.matches("[0-9]{1,2}")) {
            int index = Integer.parseInt(target);
            expanded = expanded == index ? -1 : index;
        }
    }

    private String tr(String key) {
        return panel.tr(key);
    }
    private String value(String state, boolean motion) {
        if (state.equals("on"))
            return motion ? tr("motion") : tr("open");
        if (state.equals("off"))
            return motion ? tr("idle") : tr("closed");
        if (state.equals("tamper"))
            return tr("tampering");
        return tr("nA");
    }

    private String eventTime(Panel.Sensor sensor, Calendar now, boolean exact) {
        long seconds = sensor.eventAt;
        long age = now.getTimeInMillis() / 1000 - seconds;
        if (sensor.invalid || seconds <= 0 || age < 0
                || !("ha".equals(sensor.eventSource)
                        || ("motion".equals(sensor.kind) && "protect".equals(sensor.eventSource))))
            return "";

        Calendar event = (Calendar) now.clone();
        event.setTimeInMillis(seconds * 1000);
        Calendar yesterday = (Calendar) now.clone();
        yesterday.add(Calendar.DAY_OF_YEAR, -1);
        boolean today = sameDay(event, now);
        if (!exact && today && age < 3600)
            return age < 60 ? tr("justNow") : tr("minutesAgo").replace("{n}", Long.toString(age / 60));

        String prefix = "";
        String pattern = "HH:mm";
        if (today)
            prefix = exact ? tr("today") + " " : "";
        else if (sameDay(event, yesterday))
            prefix = tr("yesterday") + " ";
        else
            pattern = event.get(Calendar.YEAR) == now.get(Calendar.YEAR) ? "dd/MM HH:mm" : "dd/MM/yyyy HH:mm";
        SimpleDateFormat format = new SimpleDateFormat(pattern, Locale.ROOT);
        format.setTimeZone(now.getTimeZone());
        return prefix + format.format(event.getTime());
    }

    private static boolean sameDay(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }

    Map<String, Object> data(Panel.Reading r) {
        return data(r, System.currentTimeMillis());
    }

    Map<String, Object> data(Panel.Reading r, long nowMillis) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("filter", highlights);
        if (r == null || r.rows.isEmpty()) {
            result.put("summary",
                    r == null ? tr("checkPanel")
                              : tr("setUpSensorsInHa"));
            return result;
        }
        Map<String, List<Map<String, Object>>> groups = new LinkedHashMap<>();
        Calendar now = Calendar.getInstance(r.timeZone, Locale.ROOT);
        now.setTimeInMillis(nowMillis);
        int count = 0, uncertain = 0, visible = 0;
        boolean hiddenMatches = false;
        for (int i = 0; i < r.rows.size(); i++) {
            Panel.Sensor s = r.rows.get(i);
            if (!s.visible) {
                if (s.matches(r.active))
                    hiddenMatches = true;
                continue;
            }
            visible++;
            boolean motion = s.kind.equals("motion"), available = !s.state.equals("unknown");
            String badge = r.compatible ? s.badge : "";
            if (!badge.isEmpty())
                count++;
            if ("check".equals(badge))
                uncertain++;
            boolean alert = s.invalid || !"off".equals(s.state) || "on".equals(s.tamper)
                    || "unknown".equals(s.tamper);
            if (highlights && !alert && !"check".equals(badge))
                continue;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", Integer.toString(i));
            row.put("name", s.name);
            row.put("icon",
                    !available                        ? "mdi:wifi-off"
                            : motion                  ? "mdi:motion-sensor"
                            : s.kind.equals("garage") ? "mdi:garage"
                            : s.state.equals("on")    ? "mdi:door-open"
                                                      : "mdi:door-closed");
            row.put("badge", badge);
            row.put("motion", motion);
            row.put("alert", alert);
            row.put("state",
                    s.invalid                              ? tr("reviewSetup")
                            : "on".equals(s.tamper)      ? tr("tampering")
                            : "unknown".equals(s.tamper) ? tr("tamperNA")
                                                           : value(s.state, motion));
            String event = eventTime(s, now, false);
            String label = motion ? tr("lastMotion") : tr("lastOpen");
            row.put("event", event.isEmpty() ? "" : label + " · " + event);
            if (expanded == i) {
                String note =
                        s.profile.equals("None") ? tr("displayOnly") : s.profile;
                if (!badge.isEmpty()) {
                    note += " · "
                            + (s.initial.isEmpty() ? tr("armingNotObserved")
                                                   : tr("atArming")
                                                    + value(s.initial, motion));
                    note += "\n"
                            + (badge.equals("check") ? tr("checkSensor")
                                                     : tr("estimatedParticipation"));
                }
                if (s.battery.matches("[0-9]{1,3}([.][0-9]+)?"))
                    note += "\n" + tr("battery") + s.battery + "%";
                if ("off".equals(s.tamper))
                    note += " · " + tr("noTampering");
                if ("on".equals(s.tamper) || "unknown".equals(s.tamper))
                    note += "\n" + value(s.state, motion) + " · "
                            + ("on".equals(s.tamper)
                                            ? tr("tampering")
                                            : tr("tamperUnavailable"));
                String detail = label + " · " + (event.isEmpty() ? "—" : eventTime(s, now, true));
                if (!event.isEmpty())
                    detail += "\n" + tr("source") + " · "
                            + ("protect".equals(s.eventSource) ? "UniFi Protect" : "Home Assistant");
                detail += "\n" + tr("lastChange") + " · " + (s.changed.isEmpty() ? "—" : s.changed);
                row.put("detail", detail + "\n" + note);
            }
            String area = s.zone.isEmpty() ? tr("other") : s.zone;
            if (!groups.containsKey(area))
                groups.put(area, new ArrayList<>());
            groups.get(area).add(row);
        }
        List<Map<String, Object>> zones = new ArrayList<>();
        for (Map.Entry<String, List<Map<String, Object>>> e : groups.entrySet()) {
            Map<String, Object> zone = new LinkedHashMap<>();
            zone.put("name", e.getKey());
            zone.put("rows", e.getValue());
            zones.add(zone);
        }
        String summary = "";
        if (!r.compatible)
            summary = tr("checkHaPanels");
        else if (visible == 0)
            summary = tr("noVisibleSensors");
        else if (count > 0)
            summary = r.active
                    + (r.estimate ? tr("estimate") + (count - uncertain) + "/" + count
                                            + (uncertain > 0 ? " · " + uncertain
                                                                    + tr("checkSuffix")
                                                             : "")
                                  : tr("noEstimateSuffix"));
        else if (r.status.equals("arming"))
            summary = tr("arming");
        else if (!r.active.isEmpty() && !r.status.equals("disarming"))
            summary = r.active
                    + (hiddenMatches ? tr("noVisibleSuffix")
                                     : tr("noLinkedSensors"));
        result.put("summary", summary);
        result.put("zones", zones);
        result.put("empty", highlights && groups.isEmpty() && visible > 0 && r.compatible);
        return result;
    }
}
