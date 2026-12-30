# Install, sessions & daemon lifecycle

## Requirements

- JDK 17+ on `PATH` (`java -version`), or `JAVA_HOME` pointing at one.
- A browser (Chrome/Chromium, Firefox, or Edge). Selenium Manager downloads the driver on first run.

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

- **`command not found: selenide`** → install it (see above), or add npm's global bin directory to `PATH`:
  `export PATH="$(npm prefix -g)/bin:$PATH"`.
- **`Java 17+ is required`** → install JDK 17+, or point `JAVA_HOME` at one.
- **`No open session '<name>'`** → run `selenide open <url>` first (for that `-s` name).
- **Stale session** (daemon died) → `selenide list` shows `stale`; `selenide -s <name> open <url>`
  cleans it up and starts fresh, or delete `~/.selenide-cli/<name>.port`.
- **Daemon won't start** → check `~/.selenide-cli/<session>.log` (browser/driver errors appear there).
- **Browser/driver errors** → ensure a browser is installed; `--browser-binary=<path>` for a custom
  location; Selenium Manager resolves the driver.
- **Zombie browsers** → `selenide close-all`; if needed, kill leftover `java`/browser processes and
  remove `~/.selenide-cli/*.port`.
