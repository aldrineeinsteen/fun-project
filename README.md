# Fun Project

Fun Project is a Java-based console application that moves your mouse pointer around your screen to keep the system
active till a specified time. It also ships a Signature Selector that copies a random signature (time-aware template, professional or
fun) to the clipboard via global shortcuts.

Features are plugins: each one is discovered at runtime from a `plugin.yaml` on the classpath.

## Getting Started

Clone the repository using git:

```shell
git clone https://github.com/aldrineeinsteen/fun-project.git
```

## Prerequisites

- Java JDK 21 or later
- Apache Maven (or the bundled Maven wrapper, `mvnw` / `mvnw.cmd`)
- A desktop session (the keep-alive timer uses `java.awt.Robot`, which needs a display)

## Building and Running

### Launcher scripts

The project includes `start.sh` (macOS/Linux) and `start.cmd` (Windows). The scripts:

1. Run `target/fun-project.jar` directly if it already exists.
2. Otherwise, on the `main` branch, download the latest `fun-project-distribution.zip` from
   [GitHub Releases](https://github.com/aldrineeinsteen/fun-project/releases) and run it.
   If that fails they fall back to a local build.
3. On any other branch, build locally with `./mvnw clean install` and then run the jar.

The scripts stop with a non-zero exit code if the build fails. Output is appended to `runtime.log`.

By default the scripts turn **everything on**: keep-alive (`-k`), the signature selector (`--sign`), the dashboard
(`--dash`) and an end time of **18:30**. The only setting you can change through the scripts is the end time:

```shell
chmod +x start.sh
./start.sh                 # keep-alive + signature selector + dashboard until 18:30
./start.sh -e 17:00        # same, until 17:00 (also accepts --end-time 1700)
```

```bat
start.cmd
start.cmd -e 17:00
```

The scripts ignore any other argument (for example `--seconds`), and the default features can't be switched off from
them. To set other options, run the jar directly (below).

### Manual Build

From the project root:

```shell
./mvnw clean install
```

This produces `target/fun-project.jar`, its dependencies in `target/lib/` and the plugin jars in `target/plugins/`.
It also builds the release archives `distribution/target/fun-project-distribution.zip` and `.tar.gz`.

### Manual Run

```shell
java -cp "target/lib/*:target/plugins/*:target/fun-project.jar" com.aldrineeinsteen.fun.Main -k -e 18:00 -sign
```

On Windows, use semicolons instead of colons:

```shell
java -cp "target/lib/*;target/plugins/*;target/fun-project.jar" com.aldrineeinsteen.fun.Main -k -e 18:00 -sign
```

This keeps the system active until 6pm and enables the signature shortcut.

## Options

| Option | Description |
| --- | --- |
| `-h`, `--help` | Show the help text, then exit. |
| `-k`, `--keep-alive` | Start the keep-alive timer (moves the mouse periodically). |
| `-e`, `--end-time <time>` | End time for keep-alive, as `HH:mm` or `HHmm` (e.g. `18:30` or `1830`). Default `18:30`. An end time more than 12 hours behind the current time means tomorrow, so starting at 23:00 with `-e 01:00` runs overnight. An invalid value is logged and ignored. |
| `-sec`, `--seconds <n>` | Seconds between mouse moves, `1`–`3600`. Default `30`. An out-of-range value is logged and ignored. |
| `-sign`, `--signature` | Enable the Signature Selector. |
| `-dash`, `--dashboard` | Show the TUI dashboard instead of plain log output (`--dash` also works). |

`-e` and `-sec` only matter when `-k` is given.

### Keep-alive behaviour

- Every interval (default 30 s) the pointer moves one pixel diagonally, on whichever monitor it is currently on
  (multi-monitor aware).
- If you moved the mouse yourself since the last tick, that tick is skipped.
- At the end time the timer stops moving the pointer and waits quietly (dashboard: *Waiting for activity*).
  If you leave the app running, it starts again the first time you move the mouse once the next day's end time
  is ahead, and runs until that end time. It doesn't move the pointer overnight. Ctrl+C exits.

### Signature Selector shortcuts

With `-sign`, press `Ctrl+Shift+Alt+<key>` (Windows/Linux) or `Ctrl+Opt+Shift+<key>` / `⌘⇧⌥<key>`
(macOS) to copy a weighted random signature to the clipboard:

| Key | Category | Example |
| --- | --- | --- |
| `T` | Template: filled in from the current time | "Have a Lovely Evening", "Happy Friday" |
| `S` | Professional | "Kind Regards", "Methodically Meticulous" |
| `F` | Fun / quirky | "Your Sidekick", "Visionary Vibes" |
| `R` | Random from all three | |

Signatures live in `plugins/signature-selector/src/main/resources/signatures.yaml`, each with a `tag` of `template`,
`professional` or `fun` and a `weight` (weights compete only within their category). Template signatures can use:

- `{timeOfDay}`: `Morning` (05:00–11:59), `Afternoon` (12:00–16:59), `Evening` (17:00–20:59), `Night` (21:00–04:59)
- `{dayOfWeek}`: `Monday` … `Sunday`

## Dashboard Mode

The TUI dashboard replaces log output in the console with a display that refreshes every second.

```shell
java -cp "target/lib/*:target/plugins/*:target/fun-project.jar" com.aldrineeinsteen.fun.Main -k -e 18:00 --dash
```

Each running plugin gets its own panel. Example (values and widths will differ):

```
FunProject v1.3.1
────────────────────────────────────────────────────────────────────────────────
Current Time: 14:23:45

┌──────────────────────────────────────┬───────────────────────────────────────┐
│ SignatureSelector                    │ KeepAliveTimer                        │
├──────────────────────────────────────┼───────────────────────────────────────┤
│ Status: ✓ Enabled                    │ Monitor: 2560x1440                    │
│ Template: Ctrl+Opt+Shift+T           │ End Time: 18:00                       │
│ Professional: Ctrl+Opt+Shift+S       │ Delay: 30s                            │
│ Fun: Ctrl+Opt+Shift+F                │ Status: ✓ Active                      │
│ Random: Ctrl+Opt+Shift+R             │ Time Remaining: 3h 36m                │
│ Loaded: 10 T / 103 P / 61 F          │                                       │
│ Last Selection: None                 │                                       │
└──────────────────────────────────────┴───────────────────────────────────────┘

────────────────────────────────────────────────────────────────────────────────
Press Ctrl+C to exit
```

### Plugin Dashboard Integration

Plugins contribute a panel by implementing `DashboardRenderer` and configuring it in their `plugin.yaml`:

```yaml
dashboard:
  enabled: true
  position: 10   # ordering; lower numbers first
  column: 2      # grid column
  row: 1         # grid row
```

## Development

Run the tests with `./mvnw clean install`. Tests that need a display are skipped in headless environments, and CI runs
them under `xvfb`. Architecture notes are in [`ARCHITECTURE.MD`](ARCHITECTURE.MD) and
[`.github/copilot-instructions.md`](.github/copilot-instructions.md).

## Releasing

A release is cut from a tag; CI never commits. From an up-to-date `main`:

```shell
git tag v1.3.4 && git push origin v1.3.4
```

The `Release` workflow (`.github/workflows/release.yml`) builds and tests once with `-Drevision=1.3.4`. Only if that
passes does it publish the GitHub Release (notes generated from merged PRs) with `fun-project-distribution.zip` /
`.tar.gz` and their `.sha256` files, then deploy to Maven Central. Don't start a release with `gh release create`: it
publishes the release before the tests run, so a failure leaves an empty "latest" release that the launchers download
from. A failed build leaves only the tag; delete it (`git push --delete origin v1.3.4 && git tag -d v1.3.4`), fix, and
tag again. If only the Central step fails, run the workflow by hand (**Actions → Release → Run workflow**) with the tag.

## License

This project is licensed under the Apache License, Version 2.0. See the `LICENSE` file for details.

Copyright 2017-2025 Aldrine Einsteen
