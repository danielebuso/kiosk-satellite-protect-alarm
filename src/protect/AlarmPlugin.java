package protect;

import java.util.*;
import java.util.concurrent.*;
import me.jxl.kiosk.plugins.*;

public final class AlarmPlugin implements KioskPlugin {
    private PluginHost host;
    private ScheduledExecutorService clock;
    private Panel panel;
    private Panel.Reading reading;
    private Overview overview;
    private String generation;
    private String monitor, check, action, requestedProfile, pin, notice;
    private String catalog, catalogRun;
    private long catalogSequence;
    private Panel.Review accepted, displayed;
    private String failureStatus = "offline";
    private long reviewedAt;
    private boolean sending, publishing, offline;
    private long sequence, dialog, expiry;
    private int revision;

    @Override
    public synchronized void start(PluginHost h, Map<String, Object> settings) {
        host = h;
        clock = Executors.newSingleThreadScheduledExecutor();
        configure(settings);
        clock.scheduleWithFixedDelay(() -> {
            synchronized (this) {
                if (host == null || reading == null) return;
                for (Panel.Sensor sensor : reading.rows) {
                    if (sensor.visible && sensor.eventAt > 0) {
                        publish();
                        return;
                    }
                }
            }
        }, 30, 30, TimeUnit.SECONDS);
    }

    @Override
    public synchronized void configure(Map<String, Object> settings) {
        revision++;
        clear();
        if (monitor != null)
            host.haUnsubscribe(monitor);
        monitor = null;
        reading = null;
        notice = "";
        panel = new Panel(settings);
        overview = new Overview(panel);
        offline = false;
        if (panel.valid)
            followPanel();
        publish();
    }

    private void followPanel() {
        monitor = "monitor" + (++sequence);
        subscribe(monitor, panel.template());
    }

    private void subscribe(String key, String template) {
        Map<String, Object> message = new HashMap<>();
        message.put("type", "render_template");
        message.put("template", template);
        message.put("report_errors", true);
        try {
            host.haSubscribe(key, message, (ok, data, error) -> {
                if (!ok)
                    failed(key);
            });
        } catch (RuntimeException unavailable) {
            failed(key);
        }
    }

    private void failed(String key) {
        failed(key, "offline");
    }

    private synchronized void failed(String key, String reason) {
        if (host == null)
            return;
        if (key.equals(catalog)) {
            catalogResult(null);
            return;
        }
        if (key.equals(monitor)) {
            reading = null;
            failureStatus = reason;
            offline = true;
            // KS normally reconnects automatically. Replace the subscription if it never recovers.
            clock.schedule(() -> {
                synchronized (this) {
                    if (host == null || !offline || !key.equals(monitor))
                        return;
                    host.haUnsubscribe(key);
                    followPanel();
                }
            }, 30, TimeUnit.SECONDS);
        } else if (!key.equals(check))
            return;
        finish("too_large".equals(reason) ? panel.tr("haDataTooLarge")
                        : "incompatible".equals(reason)
                        ? panel.tr("updateProtectAlarm")
                        : panel.tr("haCheckFailed"));
    }

    // Settings refreshes must not interrupt a PIN dialog or an in-flight command.
    private void refreshCatalog(String run) {
        if (catalog != null) {
            if (run.isEmpty())
                return;
            cancelCatalog();
        }
        String key = catalog = "catalog" + (++catalogSequence);
        catalogRun = run;
        clock.schedule(() -> {
            synchronized (this) {
                if (host != null && key.equals(catalog))
                    catalogResult(null);
            }
        }, 8, TimeUnit.SECONDS);
        subscribe(key, Panel.CATALOG);
    }

    private void cancelCatalog() {
        String key = catalog;
        catalog = catalogRun = null;
        if (key != null)
            host.haUnsubscribe(key);
    }

    private void catalogResult(Object result) {
        String run = catalogRun;
        cancelCatalog();
        boolean success = false;
        // Plugin Manager uses English independently of the dashboard language.
        String message = Translations.text("en", "checkTheHaConnection");
        try {
            List<Map<String, Object>> choices = Panel.choices(result);
            host.setSettingChoices("linkedPanel", choices);
            success = !choices.isEmpty();
            message = success ? Translations.text("en", "panelsFound") + " · " + choices.size()
                              : Translations.text("en", "setUpOrUpdate");
        } catch (IllegalArgumentException | IllegalStateException ignored) {
            // Leave the last successful list intact if the connection failed.
        }
        if (!run.isEmpty())
            host.setupResult(run, success ? "success" : "error", message);
    }

    @Override
    public synchronized void onEvent(String event, Map<String, Object> payload) {
        final String prefix = "ks.ha.subscription.";
        if (host == null)
            return;
        if ("settings.page".equals(event) && Boolean.TRUE.equals(payload.get("open")))
            refreshCatalog("");
        if ("settings.choices".equals(event) && "linkedPanel".equals(payload.get("key")))
            refreshCatalog(Panel.text(payload.get("run")));
        if ("settings.cancel".equals(event) && catalogRun != null && catalogRun.equals(payload.get("run")))
            cancelCatalog();
        if (!event.startsWith(prefix))
            return;
        String key = event.substring(prefix.length());
        if ("resubscribed".equals(payload.get("type")) && key.equals(monitor))
            return;
        if (!key.equals(monitor) && !key.equals(check) && !key.equals(catalog))
            return;
        if (!"event".equals(payload.get("type")) || !(payload.get("event") instanceof Map)) {
            failed(key, "too_large".equals(payload.get("type")) ? "too_large" : "offline");
            return;
        }
        if (key.equals(catalog)) {
            catalogResult(((Map<?,?>)payload.get("event")).get("result"));
            return;
        }
        Panel.Reading next;
        try {
            next = panel.new Reading(((Map<?,?>)payload.get("event")).get("result"));
        } catch (IllegalArgumentException malformed) {
            failed(key, "incompatible");
            return;
        }
        if (next.legacy) {
            failed(key, "incompatible");
            return;
        }
        if (key.equals(monitor)) {
            boolean recovered = offline;
            offline = false;
            boolean changed = reading != null
                    && (!reading.status.equals(next.status) || !reading.generation.equals(next.generation));
            reading = next;
            if (changed || recovered)
                notice = "";
            if (sending && next.completed(action))
                finish("");
            else if (sending && "Disarm".equals(action) && "disarming".equals(next.status) && next.compatible
                    && requestedProfile.equals(next.active))
                publish();
            else if (action != null && (!next.generation.equals(generation) || panel.live && !next.enabled))
                finish(changedMessage());
            else if (!sending && action != null
                    && (!next.permits(action) || !next.active.equals(requestedProfile)))
                finish(changedMessage());
            else if (dialog != 0 && !"Disarm".equals(action) && !next.review(action).sameAs(displayed)) {
                // A fresh token invalidates callbacks from the outgoing Android view.
                Panel.Review current = next.review(action);
                show(current, current.blocked());
            } else
                publish();
            return;
        }
        // A one-shot subscription gives a new HA reading after the user confirms.
        unsubscribeCheck();
        if (!next.generation.equals(generation) || panel.live && !next.enabled || System.nanoTime() > expiry
                || !next.permits(action) || reading == null || !reading.permits(action)
                || !requestedProfile.equals(next.active)) {
            finish(changedMessage());
            return;
        }
        Panel.Review review = next.review(action);
        if (review.blocked()) {
            show(review, true);
        } else if (!review.sameAs(accepted)) {
            show(review, false);
        } else if (!panel.live) {
            finish(panel.tr("previewCompleteNothingSent"));
        } else {
            send(next);
        }
    }

    private String changedMessage() {
        return panel.tr("stateChangedTryAgain");
    }

    @Override
    public synchronized void execute(String command, Map<String, Object> arguments) {
        if (host == null || reading == null || action != null)
            return;
        Object args = arguments.get("args");
        if (!(args instanceof List) || ((List<?>) args).size() != 1)
            return;
        String requested = Panel.text(((List<?>) args).get(0));
        if ("overview".equals(command)) {
            overview.select(requested);
            publish();
            return;
        }
        if (!"request".equals(command))
            return;
        if (!reading.permits(requested) || panel.live && !reading.enabled)
            return;
        generation = reading.generation;
        notice = "";
        action = requested;
        requestedProfile = reading.active;
        verify();
    }

    private void verify() {
        check = "read" + (++sequence);
        waitFor(6, panel.tr("haDidNotRespond"));
        subscribe(check, panel.template());
        publish();
    }

    private void show(Panel.Review review, boolean blocked) {
        pin = null;
        accepted = null;
        displayed = review;
        reviewedAt = System.currentTimeMillis() / 1000;
        long token = dialog = ++sequence;
        waitFor(30, "");
        try {
            host.showOverlay("review",
                    OverlaySpec.at(OverlaySpec.CENTER)
                            .size(394, OverlaySpec.WRAP)
                            .inset(14)
                            .enter(OverlaySpec.SCALE)
                            .closeOnBack(true),
                    new Prompt(panel, action, review, blocked,
                            code -> answer(token, review, blocked, code)));
        } catch (RuntimeException e) {
            finish(panel.tr("confirmationUnavailable"));
        }
        publish();
    }

    private synchronized void answer(long token, Panel.Review review, boolean blocked, String code) {
        if (host == null || token != dialog)
            return;
        dialog = 0;
        displayed = null;
        host.hideOverlay("review");
        if (code == null || blocked || System.nanoTime() > expiry) {
            finish("");
            return;
        }
        if (panel.live && action.equals("Disarm") && !code.matches("[0-9]{4,8}")) {
            finish(panel.tr("pinLength"));
            return;
        }
        pin = code;
        accepted = review;
        verify();
    }

    private void send(Panel.Reading next) {
        Map<String, Object> message = panel.service(next, action, pin, accepted, reviewedAt);
        pin = null;
        sending = true;
        waitFor(12, panel.tr("unconfirmed"));
        long token = sequence;
        try {
            host.haCall(message, (ok, data, error) -> {
                synchronized (this) {
                    if (host == null || !sending || token != sequence)
                        return;
                    // HA may accept a service call that does nothing. Only a state change confirms it.
                    if (!ok)
                        finish(commandError(data, error));
                }
            });
        } catch (RuntimeException unavailable) {
            finish(panel.tr("sendFailed"));
        }
        publish();
    }

    private String commandError(Object data, String error) {
        String reason = error == null ? "" : error;
        if (data instanceof Map) reason+=" "+Panel.text(((Map<?,?>)data).get("message"));
        java.util.regex.Matcher delay = java.util.regex.Pattern.compile("PA_WAIT_([0-9]+)").matcher(reason);
        if (delay.find())
            return panel.tr("unconfirmedWait") + delay.group(1) + " s";
        if (reason.contains("PA_LOCKED"))
            return panel.tr("pinPaused");
        if (reason.contains("PA_PIN"))
            return panel.tr("incorrectPin");
        if (reason.contains("PA_BUSY"))
            return panel.tr("commandInProgress");
        if (reason.contains("PA_DISABLED"))
            return panel.tr("controlDisabled");
        if (reason.contains("PA_BLOCKED"))
            return panel.tr("reviewSensorsInHa");
        if (reason.contains("PA_EXPIRED"))
            return panel.tr("reviewExpired");
        if (reason.contains("PA_CHANGED"))
            return changedMessage();
        if (reason.contains("PA_REJECTED"))
            return panel.tr("refusedCheckProtect");
        return panel.tr("uncertain");
    }

    private void waitFor(int seconds, String error) {
        long token = ++sequence;
        expiry = System.nanoTime() + TimeUnit.SECONDS.toNanos(seconds);
        clock.schedule(() -> {
            synchronized (this) {
                if (host != null && sequence == token)
                    finish(error);
            }
        }, seconds, TimeUnit.SECONDS);
    }

    private void unsubscribeCheck() {
        if (check == null)
            return;
        String key = check;
        check = null;
        host.haUnsubscribe(key);
    }

    private void clear() {
        sequence++;
        action = null;
        pin = null;
        accepted = displayed = null;
        sending = false;
        if (dialog != 0) {
            dialog = 0;
            host.hideOverlay("review");
        }
        unsubscribeCheck();
    }

    private void finish(String message) {
        clear();
        notice = message;
        publish();
        if (message.isEmpty())
            return;
        int previous = ++revision;
        clock.schedule(() -> {
            synchronized (this) {
                if (host != null && previous == revision && message.equals(notice)) {
                    notice = "";
                    publish();
                }
            }
        }, 6, TimeUnit.SECONDS);
    }

    private void publish() {
        if (publishing || host == null)
            return;
        publishing = true;
        ScheduledExecutorService owner = clock;
        owner.schedule(() -> {
            synchronized (this) {
                if (clock != owner)
                    return;
                publishing = false;
                Map<String, Object> ui = new HashMap<>();
                ui.put("language", panel.language);
                ui.put("live", panel.live);
                ui.put("name", reading == null ? "" : reading.name);
                ui.put("readOnly", reading != null && panel.live && !reading.enabled);
                ui.put("status",
                        reading != null        ? reading.status
                                : !panel.valid ? "setup"
                                : offline      ? failureStatus
                                               : "loading");
                ui.put("active", reading == null ? "" : reading.active);
                boolean allow = reading != null && (!panel.live || reading.enabled);
                ui.put("arm", allow && reading.permits("Night"));
                ui.put("disarm", allow && reading.permits("Disarm"));
                ui.put("locked", reading != null && !reading.compatible);
                ui.put("busy", action != null);
                if (overview != null)
                    ui.put("overview", overview.data(reading));
                ui.put("note",
                        sending ? panel.tr("waitingForHa")
                                : check != null ? panel.tr("checking")
                                                : notice);
                try {
                    host.publishCardData("panel", ui);
                } catch (IllegalStateException stopped) { /* Host revoked before stop. */
                }
            }
        }, 110, TimeUnit.MILLISECONDS);
    }

    @Override
    public synchronized void stop() {
        host = null;
        // The host may reuse this instance after cancelling a pending publish.
        publishing = false;
        monitor = check = catalog = catalogRun = null;
        dialog = 0;
        clear();
        reading = null;
        overview = null;
        if (clock != null) {
            clock.shutdownNow();
            clock = null;
        }
    }
}
