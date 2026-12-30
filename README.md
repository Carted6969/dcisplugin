# ClockTicks (Paper 26.3 — IST / Mumbai Only)

An Indian Standard Time (`Asia/Kolkata`, UTC+05:30) clocktower command scheduler for **Minecraft 26.3 (Paper)** built with **Java 25** and Paper's native **Dialog API**.

## Commands

- `/clockerticks add default <name> run <command>` — Runs `<command>` every **12:00 AM** and **12:00 PM IST**.
- `/clockerticks add custom <name> run <command>` — Opens an in-game **Dialog Box** to set hour, minute, AM/PM, and repeat schedule.
- `/clockerticks list` — Lists active timers with their custom names, schedules, and commands.
- `/clockerticks delete <name>` — Deletes an active timer.

*(Alias `/clockticks` is also supported. Permission: `clockticks.admin`, default: OP.)*

## Building with GitHub Actions

1. Push all files (including `.github/workflows/build.yml`) to the root of a GitHub repository.
2. Open the **Actions** tab in your repository and click the latest **Build ClockTicks** workflow run.
3. Under **Artifacts**, download **`ClockTicks-1.0.0`** and extract `ClockTicks-1.0.0.jar` into your Paper 26.3 server's `plugins/` folder.
