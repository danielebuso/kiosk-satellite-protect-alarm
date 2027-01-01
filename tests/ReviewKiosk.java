package protect;

import java.util.*;

/** Checks the actual data sent to Security Overview, without an Android device. */
public final class ReviewKiosk {
    private static final Panel panel =
            new Panel(Collections.<String, Object>singletonMap("language", "Italiano"));
    private static int failed;

    private static Map<String, Object> sensor(String id, String profile, int visible, String tamper) {
        Map<String, Object> row = new HashMap<>();
        row.put("id", "binary_sensor." + id);
        row.put("name", id);
        row.put("zone", "Piano terra");
        row.put("state", "off");
        row.put("kind", "contact");
        row.put("profile", profile);
        row.put("visible", visible);
        row.put("tamper", tamper);
        row.put("initial", "off");
        row.put("badge", profile.equals("Night") ? (tamper.equals("on") ? "check" : "Night") : "");
        return row;
    }

    private static Panel.Reading reading(Map<String, Object> contact) {
        Map<String, Object> data = new HashMap<>();
        data.put("version", 2);
        data.put("time_zone", "Europe/Rome");
        data.put("generation", "abcdabcdabcdabcdabcdabcdabcdabcd");
        data.put("status", "armed_night");
        data.put("active", "Night");
        data.put("consistent", 1);
        data.put("estimate_known", 1);
        data.put("enabled", 0);
        data.put("rows", Arrays.asList(contact, sensor("garage", "Away", 1, "off")));
        return panel.new Reading(Arrays.asList("armed_night", data));
    }

    private static void check(boolean passed, String label) {
        if (!passed)
            failed++;
        System.out.println((passed ? "PASS " : "FAIL ") + label);
    }

    private static Map<?, ?> firstRow(Map<String, Object> overview) {
        List<?> zones = (List<?>) overview.get("zones");
        Map<?,?> zone = (Map<?,?>)zones.get(0);
        return (Map<?,?>)((List<?>)zone.get("rows")).get(0);
    }

    public static void main(String[] args) {
        Overview view = new Overview(panel);
        Map<String, Object> hidden = view.data(reading(sensor("porta", "Night", 0, "off")));
        check(!hidden.toString().contains("porta"), "Hidden contact stays hidden");
        String summary = (String) hidden.get("summary");
        check(!summary.contains("Nessun sensore associato"),
                "Hidden does not mean unassigned. Actual: " + summary);
        Map<?, ?> row = firstRow(view.data(reading(sensor("porta", "Night", 1, "on"))));
        check(Boolean.TRUE.equals(row.get("alert")), "Tampering sets the alert flag");
        check(row.get("state").toString().toLowerCase(Locale.ROOT).contains("manomissione"),
                "Tampering is explicit in the collapsed row. Actual: " + row.get("state"));
        Map<String,Object> door = sensor("porta","Night",1,"off");
        Calendar at = Calendar.getInstance(TimeZone.getTimeZone("Europe/Rome"));
        at.set(2026,Calendar.DECEMBER,31,22,19,0);
        long seconds = at.getTimeInMillis()/1000;
        long now = (seconds+120)*1000;
        door.put("changed","31/12 22:20");
        check("".equals(firstRow(view.data(reading(door),now)).get("event")), "Missing history stays blank");
        door.put("event_at",seconds);
        door.put("event_source","protect");
        check("".equals(firstRow(view.data(reading(door),now)).get("event")), "Contact status is not an opening");
        door.put("event_source","ha");
        view.select("0");
        Map<?,?> shown = firstRow(view.data(reading(door),now));
        check("Ultima apertura · 2 min fa".equals(shown.get("event")), "Observed opening");
        String detail=shown.get("detail").toString();
        check(detail.contains("22:19") && detail.contains("22:20") && detail.contains("Home Assistant"),
                "Opening and closing remain distinct");
        door.put("kind","motion");
        door.put("event_source","protect");
        shown=firstRow(view.data(reading(door),now+86400000));
        check("Ultimo movimento · ieri 22:19".equals(shown.get("event"))
                && shown.get("detail").toString().contains("UniFi Protect"), "Motion across New Year");
        check("".equals(firstRow(view.data(reading(door),now-300000)).get("event")), "Ignore future times");
        Panel other = new Panel(Collections.<String,Object>singletonMap("language", "unknown"));
        check("Last motion".equals(other.tr("lastMotion")), "Unknown language falls back to English");
        Panel.Review review = new Panel.Review("Lab");
        Prompt confirm = new Prompt(panel, "Night", review, false, code -> {});
        check(confirm.closedSummary().isEmpty(), "No green check without configured contacts");
        review.total = 3;
        check("Tutto a posto".equals(confirm.closedSummary()), "All clear for a clean review");
        check("All clear".equals(new Prompt(other, "Away", review, false, code -> {}).closedSummary()),
                "English summary");
        check(new Prompt(panel, "Night", review, true, code -> {}).closedSummary().isEmpty(),
                "Blocked profiles never show a green check");
        review.unknown.put("a", "Garage");
        check(confirm.closedSummary().isEmpty(), "Unavailable sensors cannot produce an all clear");
        review.unknown.clear();
        review.invalid.put("b", "Entrance");
        check(confirm.closedSummary().isEmpty(), "Missing sensors cannot produce an all clear");
        review.invalid.clear();
        if (failed > 0)
            throw new AssertionError(failed + " failed checks");
    }
}
