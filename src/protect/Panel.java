package protect;

import java.util.*;

/** One HA entity is the only source of configuration, status and estimates. */
final class Panel {
    final String id;
    final String language;
    final boolean live, valid;
    static final String BOTH = "Night + Away";
    static final String CATALOG = "{% set ns=namespace(p=[]) %}"
            + "{% for e in integration_entities('protect_alarm')|sort if "
              + "e.startswith('alarm_control_panel.') %}"
            + "{% set d=state_attr(e,'protect_alarm') %}"
            + "{% if d is mapping and d.get('version')==3 %}"
            + "{% set ns.p=ns.p+[[e,(state_attr(e,'friendly_name') or e)[:80]]] %}"
            + "{% endif %}{% endfor %}{{ ns.p }}";

    Panel(Map<String, Object> settings) {
        id = text(settings.get("linkedPanel"));
        language = Translations.language(text(settings.get("language")));
        live = Boolean.TRUE.equals(settings.get("commands"));
        valid = validId(id);
    }

    static boolean validId(String id) {
        return id.matches("alarm_control_panel[.][a-z0-9_]{1,235}");
    }

    static List<Map<String, Object>> choices(Object raw) {
        if (!(raw instanceof List))
            throw new IllegalArgumentException();
        List<Map<String, Object>> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Object item : (List<?>) raw) {
            if (!(item instanceof List) || ((List<?>) item).size() != 2)
                continue;
            List<?> row = (List<?>) item;
            String id = text(row.get(0)), name = text(row.get(1));
            if (!validId(id) || !seen.add(id))
                continue;
            Map<String, Object> choice = new HashMap<>();
            choice.put("id", id);
            choice.put("label",
                    name.isEmpty() || name.length() > 120 ? id.substring(0, Math.min(120, id.length()))
                                                          : name);
            if (id.length() <= 120)
                choice.put("detail", id);
            result.add(choice);
            if (result.size() == 2000)
                break;
        }
        return result;
    }

    static String text(Object value) {
        return value instanceof String ? ((String) value).trim() : "";
    }
    String tr(String key) {
        return Translations.text(language, key);
    }

    String template() {
        if (!valid)
            throw new IllegalStateException();
        return "{% set p='" + id
                + ("' %}{{ [states(p),state_attr(p,'protect_alarm')|to_json|from_json] if p in "
                   + "integration_entities('protect_alarm') else [] }}");
    }

    static boolean flag(Object value) {
        if ("1".equals(String.valueOf(value)))
            return true;
        if ("0".equals(String.valueOf(value)))
            return false;
        throw new IllegalArgumentException();
    }

    static final class Sensor {
        final String id, name, zone, kind, profile, state, badge, initial, changed, tamper, battery;
        final boolean visible, invalid;
        final long eventAt;
        final String eventSource;
        Sensor(Object raw) {
            if (!(raw instanceof Map))
                throw new IllegalArgumentException();
            Map<?,?> m=(Map<?,?>)raw;
            invalid = m.containsKey("invalid") && flag(m.get("invalid"));
            id = text(m.get("id"));
            name = text(m.get("name"));
            zone = text(m.get("zone"));
            profile = text(m.get("profile"));
            kind = text(m.get("kind"));
            state = text(m.get("state"));
            initial = text(m.get("initial"));
            badge = text(m.get("badge"));
            changed = text(m.get("changed"));
            Object timestamp = m.get("event_at");
            eventAt = timestamp instanceof Number ? ((Number) timestamp).longValue() : 0;
            eventSource = text(m.get("event_source"));
            tamper = text(m.get("tamper"));
            battery = text(m.get("battery"));
            visible = flag(m.get("visible"));
            if (!id.matches("binary_sensor[.][a-z0-9_]{1,241}") || name.isEmpty() || name.length() > 160
                    || zone.length() > 120 || !Arrays.asList("contact", "motion", "garage").contains(kind)
                    || !Arrays.asList("Night", "Away", BOTH, "None").contains(profile)
                    || !Arrays.asList("Night", "Away", "check", "").contains(badge)
                    || !Arrays.asList("on", "off", "unknown").contains(state) || changed.length() > 32
                    || battery.length() > 12)
                throw new IllegalArgumentException();
        }
        String label() {
            return name + (zone.isEmpty() ? "" : " · " + zone);
        }
        boolean matches(String action) {
            return profile.equals(action) || profile.equals(BOTH);
        }
    }

    final class Reading {
        final String status, active, generation, name;
        final boolean legacy;
        final TimeZone timeZone;
        final Map<String, Review> reviews = new HashMap<>();
        final boolean compatible, enabled, estimate;
        final List<Sensor> rows = new ArrayList<>();

        Reading(Object result) {
            if (!(result instanceof List) || ((List<?>) result).size() != 2)
                throw new IllegalArgumentException();
            List<?> parts = (List<?>) result;
            if (!(parts.get(1) instanceof Map))
                throw new IllegalArgumentException();
            Map<?,?> data=(Map<?,?>)parts.get(1);
            String zone = text(data.get("time_zone"));
            timeZone = zone.isEmpty() ? TimeZone.getDefault() : TimeZone.getTimeZone(zone);
            legacy = "2".equals(String.valueOf(data.get("version")));
            if (!legacy && !"3".equals(String.valueOf(data.get("version"))))
                throw new IllegalArgumentException();
            name = text(data.get("name"));
            generation = text(data.get("generation"));
            status = text(data.get("status"));
            active = text(data.get("active"));
            enabled = !legacy && flag(data.get("enabled"));
            estimate = flag(data.get("estimate_known"));
            if (!generation.matches("[a-f0-9]{32}") || !Arrays.asList("Night", "Away", "").contains(active)
                    || !(data.get("rows") instanceof List) || ((List<?>) data.get("rows")).size() > 32)
                throw new IllegalArgumentException();
            boolean matches = status.equals("disarmed") ? active.isEmpty()
                    : status.equals("armed_night")      ? active.equals("Night")
                    : status.equals("armed_away")       ? active.equals("Away")
                                                        : !active.isEmpty()
                            && Arrays.asList("pending", "arming", "triggered", "disarming").contains(status);
            compatible = flag(data.get("consistent")) && matches && status.equals(text(parts.get(0)));
            Set<String> seen = new HashSet<>();
            for (Object raw : (List<?>) data.get("rows")) {
                Sensor s = new Sensor(raw);
                if (!seen.add(s.id))
                    throw new IllegalArgumentException();
                rows.add(s);
            }
            if (!legacy) {
                if (!(data.get("checks") instanceof Map))
                    throw new IllegalArgumentException();
                Map<?,?> checks=(Map<?,?>)data.get("checks");
                for (String profile : Arrays.asList("Night", "Away")) {
                    reviews.put(profile, new Review(name, rows, checks.get(profile)));
                }
            }
        }

        boolean permits(String action) {
            if (legacy || !compatible)
                return false;
            if ("Disarm".equals(action))
                return !active.isEmpty() && !"disarming".equals(status);
            return "disarmed".equals(status) && ("Night".equals(action) || "Away".equals(action));
        }
        boolean completed(String action) {
            if (!compatible)
                return false;
            if ("Disarm".equals(action))
                return status.equals("disarmed");
            return active.equals(action)
                    && Arrays.asList("arming", "armed_night", "armed_away").contains(status);
        }
        Review review(String action) {
            if ("Disarm".equals(action))
                return new Review(name);
            return reviews.get(action);
        }
    }

    // HA supplies indices into the same snapshot used to draw the overview.
    static final class Review {
        int total;
        final String name;
        final Map<String, String> open = new LinkedHashMap<>();
        final Map<String, String> unknown = new LinkedHashMap<>();
        final Map<String, String> invalid = new LinkedHashMap<>();
        final Map<String, String> tamper = new LinkedHashMap<>();
        final Map<String, String> unavailable = new LinkedHashMap<>();

        Review(String name) {
            this.name = name;
        }

        Review(String name, List<Sensor> rows, Object raw) {
            this(name);
            if (!(raw instanceof Map))
                throw new IllegalArgumentException();
            Map<?,?> check=(Map<?,?>)raw;
            total = number(check.get("total"), rows.size());
            collect(rows, check.get("open"), open);
            collect(rows, check.get("unknown"), unknown);
            collect(rows, check.get("invalid"), invalid);
            collect(rows, check.get("tamper"), tamper);
            collect(rows, check.get("tamper_unknown"), unavailable);
        }

        private static int number(Object value, int max) {
            if (!(value instanceof Number))
                throw new IllegalArgumentException();
            int number = ((Number) value).intValue();
            if (number < 0 || number > max || number != ((Number) value).doubleValue())
                throw new IllegalArgumentException();
            return number;
        }

        private static void collect(List<Sensor> rows, Object raw, Map<String, String> out) {
            if (!(raw instanceof List))
                throw new IllegalArgumentException();
            for (Object index : (List<?>) raw) {
                Sensor sensor = rows.get(number(index, rows.size() - 1));
                out.put(sensor.id, sensor.label());
            }
        }

        boolean blocked() {
            return !unknown.isEmpty() || !invalid.isEmpty();
        }
        boolean warning() {
            return !open.isEmpty() || !tamper.isEmpty() || !unavailable.isEmpty();
        }
        boolean sameAs(Review other) {
            return other != null && name.equals(other.name) && total == other.total && open.equals(other.open)
                    && unknown.equals(other.unknown) && invalid.equals(other.invalid)
                    && tamper.equals(other.tamper) && unavailable.equals(other.unavailable);
        }
    }

    Map<String, Object> service(Reading r, String action, String pin, Review accepted, long reviewedAt) {
        if (!live || !valid || !r.enabled || !r.permits(action))
            throw new IllegalStateException();
        Map<String, Object> msg = new HashMap<>(), args = new HashMap<>();
        msg.put("type", "call_service");
        msg.put("target", Collections.singletonMap("entity_id", id));
        msg.put("domain", "protect_alarm");
        args.put("generation", r.generation);
        args.put("reviewed_at", reviewedAt);
        if ("Disarm".equals(action)) {
            if (pin == null || !pin.matches("[0-9]{4,8}"))
                throw new IllegalArgumentException();
            msg.put("service", "disarm");
            args.put("profile", r.active);
            args.put("code", pin);
        } else {
            msg.put("service", "arm");
            args.put("profile", action);
            args.put("opened", new ArrayList<>(accepted.open.keySet()));
            args.put("tampered", new ArrayList<>(accepted.tamper.keySet()));
            args.put("tamper_unknown", new ArrayList<>(accepted.unavailable.keySet()));
        }
        msg.put("service_data", args);
        return msg;
    }
}
