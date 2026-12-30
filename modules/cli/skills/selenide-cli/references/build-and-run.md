# Install, sessions & daemon lifecycle

## Requirements

- JDK 17+. If `JAVA_HOME` is set, it takes precedence over `PATH`, so it must point to JDK 17+ (or be unset).
  Otherwise `java` is taken from `PATH` (`java -version`).
- A browser (Chrome/Chromium, Firefox, Edge, or Safari on macOS). Selenium Manager downloads the driver on first run;
  Safari uses the driver built into macOS (enable it once with `safaridriver --enable`).

## Install

```bash
npm install -g @selenide/cli
selenide --version
```

## How the daemon is started

`open` starts the daemon as a **detached background JVM**, which keeps running after the command exits.
The daemon binds a loopback port and records it in `~/.selenide-cli/<session>.port`; its stdout/stderr
go to `~/.selenide-cli/<session>.log`.

## Session lifecycle

```bash
selenide open https://example.com     # start default session
selenide -s work open https://work.example.com

selenide list                          # e.g.  default  running / work  running
selenide close                         # stop default session
selenide -s work close                 # stop the 'work' session
selenide close-all                     # stop everything
```

## Troubleshooting

- **`command not found: selenide`** → install it (see above), or add npm's global executables directory to `PATH`:
  `export PATH="$(npm prefix -g)/bin:$PATH"` on macOS/Linux; on Windows, the directory printed by
  `npm prefix -g` itself (without `bin`).
- **`Java 17+ is required`** or **`UnsupportedClassVersionError`** → install JDK 17+. If `JAVA_HOME` is set,
  make it point to that JDK or unset it: an old or missing JDK in `JAVA_HOME` is used even if `PATH` has a newer one.
- **`No open session '<name>'`** → run `selenide open <url>` first (for that `-s` name).
- **Stale session** (daemon died) → `selenide list` shows `stale`; `selenide -s <name> open <url>`
  cleans it up and starts fresh, or delete `~/.selenide-cli/<name>.port`.
- **Daemon won't start** → check `~/.selenide-cli/<session>.log` (browser/driver errors appear there).
- **Browser/driver errors** → ensure a browser is installed; `--browser-binary=<path>` for a custom
  location; Selenium Manager resolves the driver.
- **Zombie browsers** → `selenide close-all`; if needed, kill leftover `java`/browser processes and
  remove `~/.selenide-cli/*.port`.
