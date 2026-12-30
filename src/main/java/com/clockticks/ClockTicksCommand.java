package com.clockticks;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public final class ClockTicksCommand implements CommandExecutor, TabCompleter {

    private static final Pattern VALID_NAME = Pattern.compile("^[A-Za-z0-9_-]{1,32}$");

    private final ClockTicksPlugin plugin;
    private final TimerManager timerManager;

    public ClockTicksCommand(ClockTicksPlugin plugin, TimerManager timerManager) {
        this.plugin = plugin;
        this.timerManager = timerManager;
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        if (!sender.hasPermission("clockticks.admin")) {
            sender.sendMessage(Component.text("You don't have permission to use ClockTicks.", NamedTextColor.RED));
            return true;
        }

        if (args.length == 0) {
            sendUsage(sender, label);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "add" -> handleAdd(sender, label, args);
            case "list" -> handleList(sender);
            case "delete" -> handleDelete(sender, label, args);
            default -> sendUsage(sender, label);
        }
        return true;
    }

    private void handleAdd(CommandSender sender, String label, String[] args) {
        // Expected: /clockerticks add <default|custom> <name> run <command...>
        if (args.length < 5 || !"run".equalsIgnoreCase(args[3])) {
            sender.sendMessage(Component.text(
                    "Usage: /" + label + " add <default|custom> <name> run <command>",
                    NamedTextColor.RED));
            return;
        }

        String mode = args[1].toLowerCase(Locale.ROOT);
        if (!mode.equals("default") && !mode.equals("custom")) {
            sender.sendMessage(Component.text(
                    "Mode must be 'default' or 'custom'.",
                    NamedTextColor.RED));
            return;
        }

        String timerName = args[2];
        if (!VALID_NAME.matcher(timerName).matches()) {
            sender.sendMessage(Component.text(
                    "Timer name must be 1–32 characters using only letters, numbers, '_' or '-'.",
                    NamedTextColor.RED));
            return;
        }

        if (timerManager.exists(timerName)) {
            sender.sendMessage(Component.text(
                    "[ClockTicks] A timer named '" + timerName + "' already exists. Delete it first.",
                    NamedTextColor.RED));
            return;
        }

        String targetCommand = String.join(" ", Arrays.copyOfRange(args, 4, args.length)).trim();
        if (targetCommand.startsWith("/")) {
            targetCommand = targetCommand.substring(1).trim();
        }
        if (targetCommand.isEmpty()) {
            sender.sendMessage(Component.text("You must provide a command after 'run'.", NamedTextColor.RED));
            return;
        }

        if (mode.equals("default")) {
            ClockTimer timer = new ClockTimer(
                    timerName,
                    ClockTimer.ScheduleType.DEFAULT_12_AM_PM,
                    0,
                    0,
                    targetCommand
            );
            timerManager.addTimer(timer);

            sender.sendMessage(Component.text()
                    .append(Component.text("[ClockTicks] ", NamedTextColor.GOLD))
                    .append(Component.text("Created timer ", NamedTextColor.GREEN))
                    .append(Component.text(timer.name(), NamedTextColor.YELLOW))
                    .append(Component.text(" — " + timer.describeSchedule(), NamedTextColor.WHITE))
                    .appendNewline()
                    .append(Component.text("  Command: ", NamedTextColor.GRAY))
                    .append(Component.text("/" + timer.command(), NamedTextColor.AQUA))
                    .build());
            return;
        }

        // Custom mode opens the native Paper 26.3 Dialog Box
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text(
                    "[ClockTicks] Custom mode opens an in-game dialog box and must be run by a player.",
                    NamedTextColor.RED));
            return;
        }

        CustomTimerDialog.open(plugin, timerManager, player, timerName, targetCommand);
    }

    private void handleList(CommandSender sender) {
        ZonedDateTime now = ZonedDateTime.now(ClockTicksPlugin.IST_ZONE);
        Collection<ClockTimer> timers = timerManager.getTimers();

        sender.sendMessage(Component.text()
                .append(Component.text("=== ClockTicks Timers ", NamedTextColor.GOLD, TextDecoration.BOLD))
                .append(Component.text("(Mumbai IST: "
                        + now.format(ClockTicksPlugin.DISPLAY_CLOCK_FORMAT) + ")", NamedTextColor.GRAY))
                .build());

        if (timers.isEmpty()) {
            sender.sendMessage(Component.text("  No active timers set.", NamedTextColor.GRAY));
            return;
        }

        for (ClockTimer timer : timers) {
            sender.sendMessage(Component.text()
                    .append(Component.text(" • ", NamedTextColor.GOLD))
                    .append(Component.text(timer.name(), NamedTextColor.YELLOW, TextDecoration.BOLD))
                    .append(Component.text(" — " + timer.describeSchedule(), NamedTextColor.WHITE))
                    .appendNewline()
                    .append(Component.text("    runs: ", NamedTextColor.GRAY))
                    .append(Component.text("/" + timer.command(), NamedTextColor.AQUA))
                    .build());
        }
    }

    private void handleDelete(CommandSender sender, String label, String[] args) {
        if (args.length != 2) {
            sender.sendMessage(Component.text(
                    "Usage: /" + label + " delete <name>",
                    NamedTextColor.RED));
            return;
        }

        ClockTimer removed = timerManager.deleteTimer(args[1]);
        if (removed == null) {
            sender.sendMessage(Component.text(
                    "[ClockTicks] No active timer found named '" + args[1] + "'.",
                    NamedTextColor.RED));
            return;
        }

        sender.sendMessage(Component.text()
                .append(Component.text("[ClockTicks] ", NamedTextColor.GOLD))
                .append(Component.text("Deleted timer ", NamedTextColor.GREEN))
                .append(Component.text(removed.name(), NamedTextColor.YELLOW))
                .append(Component.text(".", NamedTextColor.GREEN))
                .build());
    }

    private void sendUsage(CommandSender sender, String label) {
        sender.sendMessage(Component.text()
                .append(Component.text("ClockTicks (IST / Mumbai Only)", NamedTextColor.GOLD, TextDecoration.BOLD))
                .appendNewline()
                .append(Component.text(" /" + label + " add default <name> run <command>", NamedTextColor.YELLOW))
                .append(Component.text(" — Runs at 12:00 AM & 12:00 PM IST", NamedTextColor.GRAY))
                .appendNewline()
                .append(Component.text(" /" + label + " add custom <name> run <command>", NamedTextColor.YELLOW))
                .append(Component.text(" — Opens custom IST time dialog", NamedTextColor.GRAY))
                .appendNewline()
                .append(Component.text(" /" + label + " list", NamedTextColor.YELLOW))
                .append(Component.text(" — View active timers", NamedTextColor.GRAY))
                .appendNewline()
                .append(Component.text(" /" + label + " delete <name>", NamedTextColor.YELLOW))
                .append(Component.text(" — Delete an active timer", NamedTextColor.GRAY))
                .build());
    }

    @Override
    public @Nullable List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String alias,
            @NotNull String[] args
    ) {
        if (!sender.hasPermission("clockticks.admin")) {
            return List.of();
        }

        if (args.length == 1) {
            return filterPrefix(List.of("add", "list", "delete"), args[0]);
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("add")) {
            return switch (args.length) {
                case 2 -> filterPrefix(List.of("default", "custom"), args[1]);
                case 3 -> List.of("<timer_name>");
                case 4 -> filterPrefix(List.of("run"), args[3]);
                case 5 -> List.of("<command>");
                default -> List.of();
            };
        }

        if (sub.equals("delete") && args.length == 2) {
            List<String> names = timerManager.getTimers().stream()
                    .map(ClockTimer::name)
                    .toList();
            return filterPrefix(names, args[1]);
        }

        return List.of();
    }

    private List<String> filterPrefix(List<String> options, String typed) {
        String lower = typed.toLowerCase(Locale.ROOT);
        return options.stream()
                .filter(opt -> opt.toLowerCase(Locale.ROOT).startsWith(lower))
                .toList();
    }
}
