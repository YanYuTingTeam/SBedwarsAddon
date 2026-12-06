package cn.mcyyt.sbedwarsaddon.addon;

import io.github.bedwarsrel.game.Game;
import io.github.bedwarsrel.game.GameState;
import cn.mcyyt.sbedwarsaddon.Main;
import cn.mcyyt.sbedwarsaddon.arena.Arena;
import cn.mcyyt.sbedwarsaddon.arena.ArenaTask;
import cn.mcyyt.sbedwarsaddon.config.Config;
import cn.mcyyt.sbedwarsaddon.utils.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.logging.Level;

/**
 * Owns the event schedule for one match. All scheduling and effects run on the server thread.
 */
public class TimeTask {

    private final Game game;
    private final Arena arena;
    private final ScoreBoard scoreBoard;
    private final NavigableMap<Integer, Deque<TimedEvent>> pending = new TreeMap<>(Comparator.reverseOrder());
    private final Set<List<?>> executed = new HashSet<>();
    private final Map<List<?>, Integer> lastAttempt = new HashMap<>();
    private final List<TimelinePlan> plans = new ArrayList<>();
    private final List<TimelinePlan> activePlans = new ArrayList<>();
    private final NavigableSet<Integer> planBoundaries = new TreeSet<>();
    private final Map<String, Integer> healthTimes = new LinkedHashMap<>();
    private final Map<String, Integer> resourceTimes = new LinkedHashMap<>();

    private ArenaTask nextTask;
    private int generation;
    private int phaseTime;
    private Integer nextPlanBoundary;
    private boolean displayPrepared;
    private boolean running;
    private boolean processing;
    private boolean reloadRequested;

    public TimeTask(Arena arena) {
        this.arena = arena;
        this.game = arena.getGame();
        this.scoreBoard = arena.getScoreBoard();
    }

    private static List<String> configuredSound(List<String> sound) {
        return Config.play_sound_enabled ? new ArrayList<>(sound) : Collections.emptyList();
    }

    static String formatCountdown(long seconds) {
        long remaining = Math.max(0, seconds);
        long remainder = remaining % 60;
        return remaining / 60 + (remainder < 10 ? ":0" : ":") + remainder;
    }

    public boolean isRunning() {
        return running && !arena.isOver() && game.getState() == GameState.RUNNING;
    }

    public void prepareDisplay() {
        if (displayPrepared || arena.isOver() || game.getState() != GameState.RUNNING) return;
        loadTimeline();
        selectPhase(game.getTimeLeft());
        displayPrepared = true;
    }

    boolean isDisplayPrepared() {
        return displayPrepared;
    }

    public void start() {
        if (running || arena.isOver() || game.getState() != GameState.RUNNING) return;
        prepareDisplay();
        running = true;
        activateTimeline(true);
    }

    public void reload() {
        if (arena.isOver() || game.getState() != GameState.RUNNING) return;
        if (!running) {
            displayPrepared = false;
            prepareDisplay();
        } else if (processing) {
            reloadRequested = true;
        } else {
            reloadTimeline();
        }
    }

    public void stop() {
        running = false;
        reloadRequested = false;
        cancelNextTask();
        pending.clear();
        activePlans.clear();
        clearPlanDisplay();
    }

    private void reloadTimeline() {
        cancelNextTask();
        reloadRequested = false;
        loadTimeline();
        activateTimeline(false);
    }

    private void loadTimeline() {
        pending.clear();
        planBoundaries.clear();
        plans.clear();

        ConfigurationSection config = Main.getInstance().getConfig();
        loadPlans(config.getConfigurationSection("planinfo"));
        loadCommands(config.getConfigurationSection("timecommand"));
        loadWitherBow();
        loadHealth(config.getConfigurationSection("sethealth"));
        loadBedProtection();
        loadResources(config.getConfigurationSection("resourceupgrade"));
        loadDeathMode();
    }

    private void activateTimeline(boolean starting) {
        arena.getNoBreakBed().syncProtection();
        selectPhase(game.getTimeLeft());
        processing = true;
        try {
            if (starting) {
                dispatchCommands(new ArrayList<>(Config.timecommand_startcommand));
            }
            runDueEvents(starting);
        } finally {
            finishProcessing();
        }
    }

    private void loadPlans(ConfigurationSection section) {
        if (section == null) return;
        for (String name : section.getKeys(false)) {
            ConfigurationSection node = section.getConfigurationSection(name);
            if (node == null) continue;
            int start = node.getInt("start_time");
            int end = node.getInt("end_time");
            if (start <= end) continue;

            Map<String, String> lines = new LinkedHashMap<>();
            ConfigurationSection lineConfig = node.getConfigurationSection("plans");
            if (lineConfig != null) {
                for (String key : lineConfig.getKeys(false)) {
                    String line = lineConfig.getString(key);
                    if (line != null) lines.put(key, line);
                }
            }

            String displayName = node.getString("name", "");
            if (displayName == null || displayName.isEmpty()) {
                displayName = node.getString("plans.plan_1", name);
            }

            plans.add(new TimelinePlan(name, displayName, start, end, lines));
            planBoundaries.add(start);
            planBoundaries.add(end);
            scoreBoard.getTimer_placeholder().putIfAbsent("{plan_timer_" + name + "}", "0:00");
            scoreBoard.getTimer_placeholder().putIfAbsent("{plan_timer_sec_" + name + "}", "0");
            lines.keySet().forEach(key -> scoreBoard.getPlan_infos().putIfAbsent(key, ""));
        }
    }

    private void loadCommands(ConfigurationSection section) {
        if (section == null) return;
        for (String name : section.getKeys(false)) {
            ConfigurationSection node = section.getConfigurationSection(name);
            if (node == null || !node.isInt("gametime")) continue;
            List<String> commands = node.getStringList("command");
            if (!commands.isEmpty()) {
                addEvent("command", name, node.getInt("gametime"), true,
                        () -> dispatchCommands(commands), commands);
            }
        }
    }

    private void loadWitherBow() {
        if (!Config.witherbow_enabled) return;
        WitherBow bow = arena.getWitherBow();
        int time = Config.witherbow_gametime;
        for (int offset : Config.witherbow_remind_times) {
            long reminderTime = (long) time + offset;
            if (offset < 0 || reminderTime > Integer.MAX_VALUE || reminderTime < 0) continue;
            String message = WitherBow.formatMessage(offset);
            addEvent("witherbow-reminder", String.valueOf(offset), (int) reminderTime, true,
                    () -> bow.sendReminder(message), message);
        }
        List<String> sound = configuredSound(Config.play_sound_sound_enable_witherbow);
        addEvent("witherbow", "", time, false, bow::enable,
                Config.witherbow_title, Config.witherbow_subtitle, Config.witherbow_message,
                Config.bwrelPrefix, sound);
    }

    private void loadHealth(ConfigurationSection section) {
        healthTimes.replaceAll((name, time) -> null);
        if (section == null) return;
        for (String name : section.getKeys(false)) {
            ConfigurationSection node = section.getConfigurationSection(name);
            if ("start".equals(name) || node == null || !node.isInt("gametime")) continue;
            int time = node.getInt("gametime");
            int health = node.getInt("health");
            String title = node.getString("title");
            String subtitle = node.getString("subtitle");
            String message = node.getString("message");
            List<String> sound = configuredSound(Config.play_sound_sound_sethealth);
            healthTimes.put(name, time);
            addEvent("health", name, time, false,
                    () -> arena.getHealthLevel().applyStage(health, title, subtitle, message, sound),
                    health, title, subtitle, message, sound);
        }
    }

    private void loadBedProtection() {
        NoBreakBed protection = arena.getNoBreakBed();
        if (Config.nobreakbed_enabled) {
            addEvent("bed-protection", "", Config.nobreakbed_gametime, false, protection::release,
                    Config.nobreakbed_title, Config.nobreakbed_subtitle, Config.nobreakbed_message);
        }
    }

    private void loadResources(ConfigurationSection section) {
        resourceTimes.replaceAll((name, time) -> null);
        if (section == null) return;
        for (String name : section.getKeys(false)) {
            ConfigurationSection node = section.getConfigurationSection(name);
            if (node == null || !node.isInt("gametime")) continue;
            int time = node.getInt("gametime");
            if (time < 0) {
                resourceTimes.put(name, null);
                continue;
            }
            List<String> upgrades = node.getStringList("upgrade");
            String title = node.getString("title");
            String subtitle = node.getString("subtitle");
            String message = node.getString("message");
            List<String> sound = configuredSound(Config.play_sound_sound_upgrade);
            resourceTimes.put(name, time);
            addEvent("resource", name, time, false,
                    () -> arena.getResourceUpgrade().applyStage(upgrades, title, subtitle, message, sound),
                    upgrades, title, subtitle, message, sound);
        }
    }

    private void loadDeathMode() {
        if (!Config.deathmode_enabled) return;
        int time = Config.deathmode_gametime;
        List<?> version = Arrays.asList("death-mode", time, Config.deathmode_title, Config.deathmode_subtitle,
                Config.deathmode_message, Config.deathmode_explosion_effect, Config.deathmode_border_enabled,
                Config.deathmode_border_seconds, Config.deathmode_border_size, Config.deathmode_border_damage,
                Config.deathmode_border_warningdistance, configuredSound(Config.play_sound_sound_deathmode));
        addPending(time, new TimedEvent(version, false, arena.getDeathMode()::enable));
    }

    private void addEvent(String type, String name, int time, boolean transientEvent, Runnable action,
                          Object... parameters) {
        List<?> version = Arrays.asList(type, name, time, Arrays.asList(parameters));
        addPending(time, new TimedEvent(version, transientEvent, () -> {
            action.run();
            return true;
        }));
    }

    private void addPending(int time, TimedEvent event) {
        if (time < 0 || executed.contains(event.version)) return;
        pending.computeIfAbsent(time, key -> new ArrayDeque<>()).addLast(event);
    }

    private void runDueEvents(boolean starting) {
        while (isRunning() && !reloadRequested && !pending.isEmpty()) {
            int now = game.getTimeLeft();
            updatePhase(now);
            int deadline = pending.firstKey();
            if (deadline < now) return;
            Deque<TimedEvent> events = pending.firstEntry().getValue();
            TimedEvent event = events.removeFirst();
            if (events.isEmpty()) pending.pollFirstEntry();
            if (!executed.add(event.version)) continue;

            // A match may begin below a configured command or reminder (e.g. a shorter game).
            if (starting && event.transientEvent && deadline > now) continue;
            try {
                Integer attemptedAt = lastAttempt.get(event.version);
                if ((attemptedAt != null && attemptedAt == now) || !event.action.getAsBoolean()) {
                    executed.remove(event.version);
                    lastAttempt.put(event.version, now);
                    if (isRunning()) addPending(now - 1, event);
                } else {
                    lastAttempt.remove(event.version);
                }
            } catch (RuntimeException exception) {
                Main.getInstance().getLogger().log(Level.WARNING,
                        "Timed event failed in " + game.getName() + ": " + event.version, exception);
            }
        }
        if (isRunning()) updatePhase(game.getTimeLeft());
    }

    private void finishProcessing() {
        processing = false;
        if (!isRunning()) return;
        if (reloadRequested) {
            schedule(1L, this::reloadTimeline);
            return;
        }

        int now = game.getTimeLeft();
        Integer boundary = planBoundaries.lower(now);
        if (!pending.isEmpty()) {
            int deadline = pending.firstKey();
            boundary = boundary == null ? deadline : Math.max(boundary, deadline);
        }
        if (!activePlans.isEmpty() && now > 0 && (boundary == null || boundary < now)) {
            schedulePlanCountdown(boundary == null ? 0 : Math.max(0, boundary));
        } else if (boundary != null && boundary >= 0) {
            long seconds = (long) now - boundary;
            schedule(Math.max(1L, 20L * seconds), this::processScheduledEvents);
        }
    }

    private void schedulePlanCountdown(int boundary) {
        int scheduledGeneration = generation;
        nextTask = arena.getTasks().repeat(task -> {
            if (generation != scheduledGeneration) return;
            if (!isRunning()) {
                cancelNextTask();
                return;
            }

            int now = game.getTimeLeft();
            if (now <= boundary || now > phaseTime) {
                cancelNextTask();
                processScheduledEvents();
            } else {
                updatePlanTimers(now);
            }
        }, 20L, 20L);
    }

    private void processScheduledEvents() {
        processing = true;
        try {
            runDueEvents(false);
        } finally {
            finishProcessing();
        }
    }

    private void schedule(long delay, Runnable action) {
        int scheduledGeneration = generation;
        nextTask = arena.getTasks().later(() -> {
            if (generation != scheduledGeneration) return;
            nextTask = null;
            if (isRunning()) action.run();
        }, delay);
    }

    private void cancelNextTask() {
        generation++;
        if (nextTask != null) {
            nextTask.cancel();
            nextTask = null;
        }
    }

    private void updatePhase(int now) {
        if (now > phaseTime || nextPlanBoundary != null && now <= nextPlanBoundary) selectPhase(now);
    }

    private void selectPhase(int now) {
        phaseTime = now;
        nextPlanBoundary = planBoundaries.lower(now);
        activePlans.clear();
        clearPlanDisplay();
        for (TimelinePlan plan : plans) {
            if (now <= plan.start && now > plan.end) {
                activePlans.add(plan);
                scoreBoard.getPlan_infos().putAll(plan.lines);
            }
        }
        updatePlanTimers(now);
    }

    private void clearPlanDisplay() {
        scoreBoard.getPlan_infos().replaceAll((key, value) -> "");
        scoreBoard.getTimer_placeholder().replaceAll((key, value) -> key.startsWith("{plan_timer_sec_") ? "0" : "0:00");
    }

    void renderPlans() {
        if (!isRunning()) return;
        int now = game.getTimeLeft();
        updatePhase(now);
        updatePlanTimers(now);
    }

    private void updatePlanTimers(int now) {
        Map<String, String> timers = scoreBoard.getTimer_placeholder();
        for (TimelinePlan plan : activePlans) {
            long seconds = (long) now - plan.end;
            timers.put("{plan_timer_" + plan.name + "}", formatCountdown(seconds));
            timers.put("{plan_timer_sec_" + plan.name + "}", String.valueOf(seconds));
        }
    }

    Map<String, String> healthCountdowns() {
        return healthCountdowns(game.getTimeLeft());
    }

    Map<String, String> healthCountdowns(int now) {
        return countdowns(healthTimes, now);
    }

    Map<String, String> resourceCountdowns() {
        return resourceCountdowns(game.getTimeLeft());
    }

    Map<String, String> resourceCountdowns(int now) {
        return countdowns(resourceTimes, now);
    }

    private Map<String, String> countdowns(Map<String, Integer> times, int now) {
        Map<String, String> result = new LinkedHashMap<>();
        times.forEach((name, time) -> result.put(name, time == null ? "0:00" : formatCountdown((long) now - time)));
        return result;
    }

    private void dispatchCommands(List<String> commands) {
        for (String command : commands) {
            if (!isRunning()) return;
            if (command == null || command.isEmpty()) continue;
            String colored = ColorUtil.color(command);
            if (command.contains("{player}")) {
                for (Player player : new ArrayList<>(game.getPlayers())) {
                    if (!isRunning()) return;
                    dispatch(colored.replace("{player}", player.getName()));
                }
            } else {
                dispatch(colored.replace("{gamename}", game.getName()));
            }
        }
    }

    private void dispatch(String command) {
        try {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
        } catch (RuntimeException exception) {
            Main.getInstance().getLogger().log(Level.WARNING, "Timed command failed in " + game.getName(), exception);
        }
    }

    private static final class TimedEvent {
        private final List<?> version;
        private final boolean transientEvent;
        private final BooleanSupplier action;

        private TimedEvent(List<?> version, boolean transientEvent, BooleanSupplier action) {
            this.version = version;
            this.transientEvent = transientEvent;
            this.action = action;
        }
    }

    private static final class TimelinePlan {
        private final String name;
        private final String displayName;
        private final int start;
        private final int end;
        private final Map<String, String> lines;

        private TimelinePlan(String name, String displayName, int start, int end, Map<String, String> lines) {
            this.name = name;
            this.displayName = displayName;
            this.start = start;
            this.end = end;
            this.lines = lines;
        }
    }

    /**
     * 下一个时间轴事件的秒数(距离现在), 没有事件返回 -1.
     */
    public long secondsToNextEvent(int now) {
        Integer boundary = planBoundaries.lower(now);
        if (boundary == null) {
            return -1L;
        }
        return Math.max(0L, (long) now - boundary);
    }

    /**
     * 下一个即将开始的事件名称(planinfo 的 name 或 plans.plan_1).
     */
    public String nextEventName(int now) {
        Integer boundary = planBoundaries.lower(now);
        if (boundary == null) {
            return "";
        }
        for (TimelinePlan plan : plans) {
            if (plan.start == boundary) {
                return plan.displayName == null ? "" : plan.displayName;
            }
        }
        return "";
    }

    /**
     * 把秒数格式化成中文倒计时, 例如 4分58秒 / 12秒.
     */
    public static String formatChineseCountdown(long seconds) {
        if (seconds <= 0) {
            return "0秒";
        }
        long minutes = seconds / 60;
        long rest = seconds % 60;
        if (minutes <= 0) {
            return rest + "秒";
        }
        return minutes + "分" + rest + "秒";
    }
}
