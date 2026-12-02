# CLAUDE.md

Guidance for Claude Code when working in this repository. User-facing docs live in `README.md`;
a longer architecture write-up lives in `.github/copilot-instructions.md`.

## What this is

A Java 21, Maven multi-module console app that keeps a machine awake by nudging the mouse until an
end time, plus a clipboard "signature selector". Features are plugins discovered at runtime from
`plugin.yaml` files on the classpath.

| Module | Role |
| --- | --- |
| `fun-core` | Entry point `com.aldrineeinsteen.fun.Main`, plugin loading (`PluginRepository`, `PluginYamlParser`, `PluginLoader`), help text, TUI dashboard (`Dashboard*`), global hotkeys (`GlobalInputListener`) |
| `plugins/plugin-core` | `PluginTemplate` (singleton plugins), `DashboardRenderer` |
| `plugins/utility-core` | `UtilityTemplate` (runnable utilities) |
| `plugins/keep-alive-timer` | `KeepAliveTimer` + `MonitorManager`, `MousePositionTracker`, `DisplayModeWrapper` |
| `plugins/signature-selector` | `SignatureSelector`, weighted signatures from `signatures.yaml` |
| `jacoco-aggregate` | Aggregated coverage report |
| `distribution` | `maven-assembly-plugin` builds `fun-project-distribution.zip` / `.tar.gz` (release assets; not deployed) |

## Commands

```bash
./mvnw clean install                                   # full build + tests; outputs target/fun-project.jar, target/lib/, target/plugins/, distribution/target/*.zip
./mvnw -pl plugins/keep-alive-timer -am test           # one module (and what it depends on)
./mvnw -pl plugins/keep-alive-timer -am test -Dtest=KeepAliveTimerTest -Dsurefire.failIfNoSpecifiedTests=false
java -cp "target/lib/*:target/plugins/*:target/fun-project.jar" com.aldrineeinsteen.fun.Main -h
./start.sh            # launcher; see README for its defaults (Windows: start.cmd)
```

## How CLI options actually flow

- Each plugin's `plugin.yaml` declares `option` (enables the plugin) and `params` (values).
  `PluginRepository` registers them with Commons CLI; `-h/--help` and `-dash/--dashboard` are added in core.
- Despite the "zero core changes" claim in `copilot-instructions.md`, **`Main` still hard-codes plugin
  wiring**: `shouldStartPlugin` maps plugin name → enabling option (`k`, `sign`), and
  `applyUtilityRuntimeParameters` pushes `-e` / `-sec` into `KeepAliveTimer` by reflection
  (`setEndTimeFromString`, `setDelaySecondsFromString`). A new plugin or new param needs a matching
  change there.
- Short option names are multi-letter in places: seconds is `-sec`, signature is `-sign`. Not `-s`.
- End time accepts `H:mm` or `HHmm` (e.g. `18:30`, `1830`). Invalid values are logged and ignored, not fatal.

## Testing notes

- Anything touching `java.awt.Robot` needs a display. Those tests guard with
  `Assumptions.assumeFalse(GraphicsEnvironment.isHeadless())`, so they are **skipped**, not passed,
  headless. CI runs Maven under `xvfb` (`.github/workflows/maven-build.yml`).
- Time-of-day logic is fragile around midnight. Don't build test times with `LocalTime.now().minusHours(..)`;
  pass a fixed `java.time.Clock` instead (see `FIXED_14_00` in `KeepAliveTimerTest`).
- To check the headless path locally: `JAVA_TOOL_OPTIONS=-Djava.awt.headless=true ./mvnw -pl plugins/keep-alive-timer -am test`
  (`-DargLine=...` does not reach the test JVM here).

## `KeepAliveTimer` lifecycle

- States: `ACTIVE` (moves the pointer every delay until the deadline) → `WAITING` (no moves, polls the pointer
  every 5 s, logs once) → back to `ACTIVE` on the first user mouse movement once a later deadline is ahead.
  `stopTimer()` → `STOPPED` within about 1 s. Don't reintroduce a fixed restart loop; it spammed logs and moved
  the pointer all night (review 2026-12-02).
- `resolveDeadline(now, endTime)` is the **single** end-time rule (an end time more than 12 h in the past means
  tomorrow). The loop and the dashboard must both use it.
- Sleep with `sleepInterruptibly` (1 s slices), not `Robot.delay`, which throws above 60 000 ms. `-sec` is 1–3600.
- Time comes from the injected `Clock`; tests use the package-private `KeepAliveTimer(int, LocalTime, Clock)`.

## Conventions

- Java sources carry the Apache 2.0 licence header (see `Main.java`); keep it on new files.
- Logging is SLF4J/Logback (`fun-core/src/main/resources/logback.xml`); files go to `logs/`. Don't `System.out`
  except for help output and the dashboard.
- The version is CI-friendly `${revision}` (root POM property, default `X.Y.Z-SNAPSHOT`); every child's `<parent>`
  uses `${revision}` and inter-module dependencies use `${project.version}`. `flatten-maven-plugin` writes the real
  version into the installed/deployed POMs (`.flattened-pom.xml`, git-ignored). A release passes `-Drevision=X.Y.Z`.
- Maven groupId is `com.aldrineeinsteen` (the namespace verified on the Central Portal), matching the Java packages.
  1.3.2 alone was published under `io.github.aldrineeinsteen`. Every module POM needs its own `<name>` or Central rejects the bundle.
- Releases come from a tag, and CI never commits: `git tag vX.Y.Z && git push origin vX.Y.Z` on `main` runs
  `release.yml`. Its `build` job tests once and, only if that passes, publishes the GitHub Release with the distribution
  archives + `.sha256`; its `central` job deploys with `-Pmaven-central`. Push the tag; don't use `gh release create`,
  which publishes before the tests run (a failure leaves an empty "latest" release, which the launchers download). `workflow_dispatch` with the tag re-runs only the Central deploy.
  Tags before 1.3.4 were `fun-project-X.Y.Z` (maven-release-plugin). GitHub Packages is no longer published to.
- Git flow: feature branch → `dev` → release branch → PR to `main`, raised with the `gh` CLI.
  CI builds on pushes to `dev` and PRs to `main`.
- Logs and `target/` are git-ignored.
