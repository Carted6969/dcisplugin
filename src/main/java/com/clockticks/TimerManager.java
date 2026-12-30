package com.clockticks;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class TimerManager {

    private static final DateTimeFormatter MINUTE_KEY_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private final ClockTicksPlugin plugin;
    private final File storageFile;
    private final Map<String, ClockTimer> timers = new LinkedHashMap<>();
    private final Map<String, String> lastFiredMinute = new HashMap<>();

    public TimerManager(ClockTicksPlugin plugin) {
        this.plugin = plugin;
        this.storageFile = new File(plugin.getDataFolder(), "timers.yml");
    }

    public boolean exists(String name) {
        return timers.containsKey(name.toLowerCase(Locale.ROOT));
    }

    public boolean addTimer(ClockTimer timer) {
        String key = timer.key();
        if (timers.containsKey(key)) {
            return false;
        }
        timers.put(key, timer);
        save();
        return true;
    }

    public ClockTimer deleteTimer(String name) {
        String key = name.toLowerCase(Locale.ROOT);
        ClockTimer removed = timers.remove(key);
        if (removed != null) {
            lastFiredMinute.remove(key);
            save();
        }
        return removed;
    }

    public Collection<ClockTimer> getTimers() {
        return Collections.unmodifiableCollection(timers.values());
    }

    public void tick(ZonedDateTime istNow) {
        if (timers.isEmpty()) {
            return;
        }

        String currentMinuteKey = istNow.format(MINUTE_KEY_FORMAT);
        List<String> oneTimeToRemove = new ArrayList<>();

        for (ClockTimer timer : new ArrayList<>(timers.values())) {
            if (!timer.matches(istNow)) {
                continue;
            }

            String key = timer.key();
            if (currentMinuteKey.equals(lastFiredMinute.get(key))) {
                continue; // Already fired during this IST minute
            }

            lastFiredMinute.put(key, currentMinuteKey);
            plugin.getLogger().info("[IST " + istNow.format(ClockTicksPlugin.DISPLAY_CLOCK_FORMAT)
                    + "] Firing timer '" + timer.name() + "': /" + timer.command());

            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), timer.command());

            if (timer.scheduleType() == ClockTimer.ScheduleType.CUSTOM_ONCE) {
                oneTimeToRemove.add(key);
            }
        }

        if (!oneTimeToRemove.isEmpty()) {
            for (String key : oneTimeToRemove) {
                timers.remove(key);
                lastFiredMinute.remove(key);
            }
            save();
        }
    }

    public void load() {
        timers.clear();
        lastFiredMinute.clear();

        if (!storageFile.exists()) {
            return;
        }

        YamlConfiguration config = YamlConfiguration.loadConfiguration(storageFile);
        ConfigurationSection section = config.getConfigurationSection("timers");
        if (section == null) {
            return;
        }

        for (String key : section.getKeys(false)) {
            ConfigurationSection entry = section.getConfigurationSection(key);
            if (entry == null) {
                continue;
            }

            String name = entry.getString("name", key);
            String typeRaw = entry.getString("type", ClockTimer.ScheduleType.DEFAULT_12_AM_PM.name());
            int hour24 = entry.getInt("hour24", 0);
            int minute = entry.getInt("minute", 0);
            String command = entry.getString("command", "");

            if (command.isBlank()) {
                continue;
            }

            ClockTimer.ScheduleType type;
            try {
                type = ClockTimer.ScheduleType.valueOf(typeRaw);
            } catch (IllegalArgumentException ex) {
                plugin.getLogger().warning("Skipping timer '" + name + "' with invalid type: " + typeRaw);
                continue;
            }

            ClockTimer timer = new ClockTimer(name, type, hour24, minute, command);
            timers.put(timer.key(), timer);
        }
    }

    public void save() {
        if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs()) {
            plugin.getLogger().warning("Could not create plugin data folder for ClockTicks.");
            return;
        }

        YamlConfiguration config = new YamlConfiguration();
        for (ClockTimer timer : timers.values()) {
            String path = "timers." + timer.key();
            config.set(path + ".name", timer.name());
            config.set(path + ".type", timer.scheduleType().name());
            config.set(path + ".hour24", timer.hour24());
            config.set(path + ".minute", timer.minute());
            config.set(path + ".command", timer.command());
        }

        try {
            config.save(storageFile);
        } catch (IOException ex) {
            plugin.getLogger().severe("Failed to save timers.yml: " + ex.getMessage());
        }
    }
}
