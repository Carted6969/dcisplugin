package com.clockticks;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.SingleOptionDialogInput.OptionEntry;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.List;

public final class CustomTimerDialog {

    private CustomTimerDialog() {
    }

    public static void open(
            ClockTicksPlugin plugin,
            TimerManager timerManager,
            Player player,
            String timerName,
            String command
    ) {
        ZonedDateTime istNow = ZonedDateTime.now(ClockTicksPlugin.IST_ZONE);
        String currentClock = istNow.format(ClockTicksPlugin.DISPLAY_CLOCK_FORMAT);

        ClickCallback.Options callbackOptions = ClickCallback.Options.builder()
                .uses(1)
                .lifetime(Duration.ofMinutes(5))
                .build();

        ActionButton saveButton = ActionButton.builder(
                        Component.text("Save IST Timer", NamedTextColor.GREEN, TextDecoration.BOLD))
                .tooltip(Component.text("Create timer '" + timerName + "' in Indian Standard Time (Mumbai)"))
                .width(150)
                .action(DialogAction.customClick((response, audience) ->
                        handleSave(plugin, timerManager, response, audience, timerName, command),
                        callbackOptions))
                .build();

        ActionButton cancelButton = ActionButton.builder(
                        Component.text("Cancel", NamedTextColor.RED))
                .tooltip(Component.text("Close without creating this timer"))
                .width(150)
                .action(DialogAction.customClick((response, audience) ->
                        audience.sendMessage(Component.text(
                                "[ClockTicks] Cancelled custom timer '" + timerName + "'.",
                                NamedTextColor.GRAY)),
                        callbackOptions))
                .build();

        Dialog dialog = Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(
                                Component.text("ClockTicks — Custom IST Timer", NamedTextColor.GOLD, TextDecoration.BOLD))
                        .canCloseWithEscape(true)
                        .body(List.of(
                                DialogBody.plainMessage(Component.text()
                                        .append(Component.text("Timer Name: ", NamedTextColor.GRAY))
                                        .append(Component.text(timerName, NamedTextColor.YELLOW))
                                        .appendNewline()
                                        .append(Component.text("Command: ", NamedTextColor.GRAY))
                                        .append(Component.text("/" + command, NamedTextColor.AQUA))
                                        .appendNewline()
                                        .append(Component.text("Timezone: ", NamedTextColor.GRAY))
                                        .append(Component.text("Indian Standard Time (Mumbai, UTC+05:30)", NamedTextColor.GREEN))
                                        .appendNewline()
                                        .append(Component.text("Current IST Time: ", NamedTextColor.GRAY))
                                        .append(Component.text(currentClock + " IST", NamedTextColor.WHITE))
                                        .build())
                        ))
                        .inputs(List.of(
                                DialogInput.numberRange(
                                        "hour",
                                        220,
                                        Component.text("Hour (1–12)"),
                                        "%s: %s",
                                        1.0f,
                                        12.0f,
                                        12.0f,
                                        1.0f
                                ),
                                DialogInput.numberRange(
                                        "minute",
                                        220,
                                        Component.text("Minute (0–59)"),
                                        "%s: %s",
                                        0.0f,
                                        59.0f,
                                        0.0f,
                                        1.0f
                                ),
                                DialogInput.singleOption(
                                        "meridiem",
                                        220,
                                        List.of(
                                                OptionEntry.create("AM", Component.text("AM"), true),
                                                OptionEntry.create("PM", Component.text("PM"), false)
                                        ),
                                        Component.text("AM / PM"),
                                        true
                                ),
                                DialogInput.singleOption(
                                        "repeat",
                                        220,
                                        List.of(
                                                OptionEntry.create("DAILY", Component.text("Daily (Once per day)"), true),
                                                OptionEntry.create("TWICE_DAILY", Component.text("Both AM & PM (Every 12h)"), false),
                                                OptionEntry.create("HOURLY", Component.text("Every Hour (at selected :MM)"), false),
                                                OptionEntry.create("ONCE", Component.text("Once (Auto-delete after firing)"), false)
                                        ),
                                        Component.text("Repeat Schedule"),
                                        true
                                )
                        ))
                        .build())
                .type(DialogType.confirmation(saveButton, cancelButton))
        );

        player.showDialog(dialog);
    }

    private static void handleSave(
            ClockTicksPlugin plugin,
            TimerManager timerManager,
            DialogResponseView response,
            Audience audience,
            String timerName,
            String command
    ) {
        Float rawHour = response.getFloat("hour");
        Float rawMinute = response.getFloat("minute");
        String meridiem = response.getText("meridiem");
        String repeat = response.getText("repeat");

        int hour12 = rawHour != null ? Math.clamp(Math.round(rawHour), 1, 12) : 12;
        int minute = rawMinute != null ? Math.clamp(Math.round(rawMinute), 0, 59) : 0;
        String safeMeridiem = "PM".equalsIgnoreCase(meridiem) ? "PM" : "AM";

        int hour24;
        if ("AM".equals(safeMeridiem)) {
            hour24 = (hour12 == 12) ? 0 : hour12;
        } else {
            hour24 = (hour12 == 12) ? 12 : hour12 + 12;
        }

        ClockTimer.ScheduleType scheduleType = switch (repeat != null ? repeat : "DAILY") {
            case "TWICE_DAILY" -> ClockTimer.ScheduleType.CUSTOM_TWICE_DAILY;
            case "HOURLY" -> ClockTimer.ScheduleType.CUSTOM_HOURLY;
            case "ONCE" -> ClockTimer.ScheduleType.CUSTOM_ONCE;
            default -> ClockTimer.ScheduleType.CUSTOM_DAILY;
        };

        ClockTimer timer = new ClockTimer(timerName, scheduleType, hour24, minute, command);

        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!timerManager.addTimer(timer)) {
                audience.sendMessage(Component.text(
                        "[ClockTicks] A timer named '" + timerName + "' already exists.",
                        NamedTextColor.RED));
                return;
            }

            audience.sendMessage(Component.text()
                    .append(Component.text("[ClockTicks] ", NamedTextColor.GOLD))
                    .append(Component.text("Created timer ", NamedTextColor.GREEN))
                    .append(Component.text(timer.name(), NamedTextColor.YELLOW))
                    .append(Component.text(" — " + timer.describeSchedule(), NamedTextColor.WHITE))
                    .appendNewline()
                    .append(Component.text("  Command: ", NamedTextColor.GRAY))
                    .append(Component.text("/" + timer.command(), NamedTextColor.AQUA))
                    .build());
        });
    }
}
