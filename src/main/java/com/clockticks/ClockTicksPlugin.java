package com.clockticks;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

public final class ClockTicksPlugin extends JavaPlugin {

    // Locked exclusively to Indian Standard Time (Mumbai / UTC+05:30)
    public static final ZoneId IST_ZONE = ZoneId.of("Asia/Kolkata");
    public static final DateTimeFormatter DISPLAY_CLOCK_FORMAT =
            DateTimeFormatter.ofPattern("hh:mm:ss a");

    private TimerManager timerManager;

    @Override
    public void onEnable() {
        this.timerManager = new TimerManager(this);
        this.timerManager.load();

        PluginCommand command = getCommand("clockerticks");
        if (command != null) {
            ClockTicksCommand executor = new ClockTicksCommand(this, timerManager);
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        }

        // Check every second (20 ticks) against live Mumbai IST time
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            ZonedDateTime istNow = ZonedDateTime.now(IST_ZONE);
            timerManager.tick(istNow);
        }, 20L, 20L);

        ZonedDateTime now = ZonedDateTime.now(IST_ZONE);
        getLogger().info("ClockTicks enabled! Locked to IST (Mumbai). Current time: "
                + now.format(DISPLAY_CLOCK_FORMAT) + " IST");
    }

    @Override
    public void onDisable() {
        if (timerManager != null) {
            timerManager.save();
        }
    }
}
