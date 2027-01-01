package protect;

import java.lang.reflect.Field;
import java.util.*;
import org.json.JSONObject;
import java.nio.file.*;
import me.jxl.kiosk.plugins.*;

public final class AlarmTest implements PluginHost {
    private static final String PANEL = "alarm_control_panel.lab_alarm";
    private static final String CODE = "0185";
    private final AlarmPlugin plugin = new AlarmPlugin();
    private final List<Map<String, Object>> sent = new ArrayList<>();
    private String monitor, read, catalog, result, setupMessage;
    private List<Map<String, Object>> choices;
    private Prompt prompt;
    private volatile Map<String, Object> ui;

    public void showWindow(String title, String message, String button) {
        throw new AssertionError();
    }
    public void hideWindow() {}
    public void log(String message) {
        throw new AssertionError("Unexpected logging");
    }
    public void publishCardData(String key, Map<String, Object> data) {
        assert key.equals("panel");
        ui = data;
    }
    public void haSubscribe(String key, Map<String, Object> message, CommandCallback cb) {
        assert "render_template".equals(message.get("type"));
        assert !message.toString().contains(CODE);
        if (key.startsWith("monitor"))
            monitor = key;
        else if (key.startsWith("catalog")) {
            assert message.get("template").equals(Panel.CATALOG);
            assert catalog == null;
            catalog = key;
        } else {
            assert read == null;
            read = key;
        }
        cb.onResult(true, null, null);
    }
    public void haUnsubscribe(String key) {
        if (key.equals(monitor))
            monitor = null;
        if (key.equals(catalog))
            catalog = null;
        if (key.equals(read))
            read = null;
    }
    public void haCall(Map<String, Object> message, CommandCallback cb) {
        assert Collections.singletonMap("entity_id", PANEL).equals(message.get("target"));
        assert "protect_alarm".equals(message.get("domain"));
        sent.add(message);
        cb.onResult(true, null, null);
    }
    public void setSettingChoices(String key, List<Map<String, Object>> choices) {
        assert key.equals("linkedPanel");
        this.choices = choices;
    }
    public boolean setupResult(String run, String state, String message) {
        result = run + "-" + state;
        setupMessage = message;
        return true;
    }
    public void showOverlay(String key, OverlaySpec spec, OverlayFactory factory) {
        prompt = (Prompt) factory;
    }
    public void hideOverlay(String key) {
        prompt = null;
    }

    private void event(String key, List<?> data) {
        assert key != null;
        Map<String, Object> payload = new HashMap<>();
        payload.put("type", "event");
        payload.put("event", Collections.singletonMap("result", data));
        plugin.onEvent("ks.ha.subscription." + key, payload);
    }
    private void tap(String... args) {
        plugin.execute("request", Collections.singletonMap("args", Arrays.asList(args)));
    }
    private Object field(String key) throws Exception {
        Field f = Prompt.class.getDeclaredField(key);
        f.setAccessible(true);
        return f.get(prompt);
    }
    private Prompt.Answer answer() throws Exception {
        return (Prompt.Answer) field("answer");
    }

    private final Map<String, Object> samples;
    AlarmTest() throws Exception {
        samples = new JSONObject(new String(Files.readAllBytes(Paths.get("tests/states.json")), "UTF-8"))
                          .toMap();
    }
    private List<?> state(String key) {
        return (List<?>) samples.get(key);
    }
    private Map<String, Object> config(boolean live) {
        Map<String, Object> settings = new HashMap<>();
        settings.put("language", "Italiano");
        settings.put("linkedPanel", PANEL);
        settings.put("commands", live);
        return settings;
    }
    private void run() throws Exception {
        assert Panel.CATALOG.equals(
                new String(Files.readAllBytes(Paths.get("tests/catalog.jinja")), "UTF-8").trim());
        Panel panel = new Panel(config(false));
        assert !new Panel(Collections.singletonMap("linkedPanel", "alarm_control_panel.bad'")).valid;
        assert !new Panel(Collections.singletonMap("panel", PANEL)).valid;
        assert !panel.new Reading(state("conflict")).permits("Disarm");
        Overview view = new Overview(panel);
        assert view.data(panel.new Reading(state("night"))).toString().contains("Stima 1/1");
        assert view.data(panel.new Reading(state("away"))).toString().contains("Stima 1/2");
        view.select("0");
        Panel.Reading closed = panel.new Reading(state("closedLater"));
        long activation = closed.rows.get(0).eventAt;
        assert activation > 0 && activation == panel.new Reading(state("open")).rows.get(0).eventAt;
        String detail = view.data(closed, activation * 1000).toString();
        assert detail.contains("Ultima apertura · adesso") && detail.contains("Fonte dell’evento · Home Assistant");
        assert detail.contains("All’inserimento · Aperta") && detail.contains("Chiusa")
                && detail.contains("Da verificare");
        assert detail.contains("94%") && detail.contains("Piano terra");
        plugin.start(this, config(false));
        plugin.onEvent("settings.page", Collections.singletonMap("open", true));
        String old = catalog;
        Map<String, Object> request = new HashMap<>();
        request.put("key", "linkedPanel");
        request.put("run", "r1");
        plugin.onEvent("settings.choices", request);
        event(old, Collections.emptyList());
        assert choices == null && catalog != null;
        plugin.onEvent("settings.cancel", request);
        assert catalog == null && result == null;
        // Settings stay in English even when the dashboard uses Italian.
        plugin.onEvent("settings.choices", request);
        event(catalog, Collections.emptyList());
        assert result.equals("r1-error") && choices.isEmpty();
        assert "Set up or update Protect Alarm in HA".equals(setupMessage);
        plugin.onEvent("settings.choices", request);
        event(catalog,
                Arrays.asList(Arrays.asList(PANEL, "Lab"), Arrays.asList(PANEL, "Duplicate"),
                        Arrays.asList("sensor.test", "Unexpected")));
        assert result.equals("r1-success") && choices.size() == 1 && catalog == null;
        assert "Panels found · 1".equals(setupMessage);
        assert choices.get(0).get("id").equals(PANEL) && choices.get(0).get("label").equals("Lab");
        event(monitor, state("off"));
        tap("Night");
        event(read, state("off"));
        answer().reply("");
        event(read, state("off"));
        assert sent.isEmpty();
        plugin.configure(config(true));
        event(monitor, state("off"));
        tap("Night");
        event(read, state("off"));
        Prompt.Answer stale = answer();
        assert "Tutto a posto".equals(prompt.closedSummary());
        event(monitor, state("tamper"));
        assert prompt.closedSummary().isEmpty();
        Panel.Review warning = (Panel.Review) field("review");
        assert warning.tamper.size() == 1
                && warning.tamper.values().iterator().next().contains("Piano terra");
        assert warning.name.equals("Lab alarm");
        stale.reply("");
        assert read == null && prompt != null;
        event(monitor, state("noTamperData"));
        assert prompt.closedSummary().isEmpty();
        assert ((Panel.Review) field("review")).unavailable.size() == 1;
        event(monitor, state("open"));
        assert prompt.closedSummary().isEmpty();
        assert ((Panel.Review) field("review")).open.size() == 1;
        answer().reply(null);
        event(monitor, state("off"));
        tap("Away");
        event(read, state("off"));
        answer().reply("");
        event(read, state("open"));
        assert sent.isEmpty() && ((Panel.Review) field("review")).open.size() == 1;
        answer().reply("");
        event(read, state("open"));
        assert sent.size() == 1;
        Map<?,?> target=(Map<?,?>)sent.get(0).get("service_data");
        assert target.get("profile").equals("Away")
                && target.get("opened").equals(Arrays.asList("binary_sensor.entry"));
        assert !target.containsKey("code") && target.containsKey("reviewed_at");
        assert ((List<?>) target.get("tampered")).isEmpty();
        event(monitor, state("away"));
        tap("Disarm");
        event(read, state("away"));
        Prompt.Answer expired = answer();
        event(monitor, state("night"));
        expired.reply(CODE);
        assert read == null;
        tap("Disarm");
        event(read, state("night"));
        assert prompt.closedSummary().isEmpty();
        assert "Inserisci il PIN".equals(prompt.pinLabel());
        for (char key : "012345678".toCharArray())
            prompt.pressKey(key);
        assert "●●●●●●●●".equals(prompt.pinLabel());
        prompt.pressKey('⌫');
        assert "●●●●●●●".equals(prompt.pinLabel());
        prompt.pressKey('C');
        prompt.pressKey('⌫');
        assert "Inserisci il PIN".equals(prompt.pinLabel());
        prompt.pressKey('0');
        prompt.pressKey('1');
        assert "●●○○".equals(prompt.pinLabel());
        plugin.onEvent("settings.choices", request);
        plugin.onEvent("ks.ha.subscription." + catalog, Collections.singletonMap("type", "disconnected"));
        assert result.equals("r1-error") && prompt != null && choices.size() == 1;
        assert "Check the HA connection".equals(setupMessage);
        answer().reply(CODE);
        event(read, state("night"));
        assert sent.size() == 2 && "disarm".equals(sent.get(1).get("service"));
        Map<?,?> disarm=(Map<?,?>)sent.get(1).get("service_data");
        assert CODE.equals(disarm.get("code")) && disarm.get("profile").equals("Night");
        assert disarm.get("generation").equals(((Map<?,?>)state("night").get(1)).get("generation"));
        event(monitor, state("off"));
        tap("Away");
        event(read, state("unknown"));
        assert prompt == null && sent.size() == 2;
        event(monitor, state("unknown"));
        tap("Away");
        event(read, state("unknown"));
        assert (Boolean) field("blocked");
        assert prompt.closedSummary().isEmpty();
        answer().reply("");
        assert read == null;
        event(monitor, state("off"));
        tap("Away");
        event(read, state("off"));
        expired = answer();
        plugin.onEvent("ks.ha.subscription." + monitor, Collections.singletonMap("type", "disconnected"));
        expired.reply("");
        assert read == null && prompt == null;
        event(monitor, Arrays.asList());
        tap("Night");
        assert read == null;
        event(monitor, state("night"));
        plugin.execute("overview", Collections.singletonMap("args", Arrays.asList("Disarm")));
        assert sent.size() == 2 && read == null;
        event(monitor, state("tamper"));
        tap("Night");
        event(read, state("tamper"));
        answer().reply("");
        event(read, state("tamper"));
        assert sent.size() == 3;
        assert ((Map<?,?>)sent.get(2).get("service_data")).get("tampered").equals(Arrays.asList("binary_sensor.entry"));
        plugin.onEvent("ks.ha.subscription." + monitor, Collections.singletonMap("type", "too_large"));
        Thread.sleep(240);
        assert "too_large".equals(ui.get("status"));
        Map<Object, Object> older=new HashMap<>((Map<?, ?>)state("off").get(1));
        older.put("version", 2);
        older.remove("checks");
        event(monitor, Arrays.asList("disarmed", older));
        tap("Night");
        assert read == null && prompt == null && sent.size() == 3;
        Thread.sleep(240);
        assert "incompatible".equals(ui.get("status"));
        event(monitor, Arrays.asList("disarmed", Collections.singletonMap("version", 99)));
        Thread.sleep(240);
        assert "incompatible".equals(ui.get("status"));
        tap("Night");
        assert read == null;
        event(monitor, state("off"));
        Thread.sleep(240);
        assert "Lab alarm".equals(ui.get("name")) && "disarmed".equals(ui.get("status"));
        // Stopping before the coalesced redraw runs must not freeze the next start.
        synchronized (plugin) {
            event(monitor, state("night"));
            plugin.stop();
            ui = null;
            plugin.start(this, config(false));
            event(monitor, state("off"));
        }
        for (int i = 0; i < 50 && ui == null; i++) Thread.sleep(20);
        assert ui != null && "disarmed".equals(ui.get("status")) : "No panel after restart";
        System.out.println("OK: HA to Android, review changes, PIN, estimates, preview, offline, conflict "
                           + "and stale actions");
    }
    public static void main(String[] args) throws Exception {
        AlarmTest t = new AlarmTest();
        try {
            t.run();
        } finally {
            t.plugin.stop();
        }
    }
}
