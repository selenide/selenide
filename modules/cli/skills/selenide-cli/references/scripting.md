# Scripting & CI

Because every command is a separate process against a persistent daemon, a flow is just a sequence
of `selenide` invocations in a script.

## A scripted flow

```bash
#!/usr/bin/env bash
set -euo pipefail
mkdir -p build

selenide open --headless https://the-internet.herokuapp.com/login
selenide setValue "#username" tomsmith
selenide setValue "#password" "$TEST_PASSWORD" > /dev/null   # do not print the password
selenide undo                                               # do not record it either
selenide click "button[type=submit]"
selenide should "text=You logged into a secure area!" visible
selenide code > build/login-flow.java     # write the generated code to a file
selenide close
```

The script takes the password from the `TEST_PASSWORD` environment variable (in CI, a secret). It is not in the generated
code: add `$("#password").setValue(withText(System.getenv("TEST_PASSWORD")).sensitive());` there by hand
(`withText` is from `com.codeborne.selenide.SetValueOptions`; `sensitive()` masks the value in logs and reports).

Each action exits non-zero on failure, so `set -e` aborts the script at the first broken step.

## Capture the generated code

```bash
mkdir -p build
selenide code > build/GeneratedFlow.java     # stdout is just the snippet
# or let the daemon write it:
selenide save build/GeneratedFlow.java
```

Prefer `code >` in scripts. `save` resolves the path against the directory where the **daemon was started**, which
may differ from the current one if `open` reused a running session. It also does not create missing directories.

## Parallel / isolated sessions

Use `-s <name>` to run independent browsers concurrently (separate cookies, storage, recording):

```bash
selenide -s a open "https://app.com?variant=a" &
selenide -s b open "https://app.com?variant=b" &
wait
selenide -s a screenshot
selenide -s b screenshot
selenide close-all
```

## Notes for CI

- Always pass `--headless` on `open`.
- The daemon needs a browser installed and (on first run) network access for the Selenium Manager
  driver download, or a pre-provisioned driver.
- Client stdout = command result / generated code; errors go to stderr with a non-zero exit code —
  gate your CI on exit codes.
- Always `close` (or `close-all`) at the end of a job so no browser/daemon is left running; clean up
  `~/.selenide-cli/` between jobs if your runner is reused.
- Daemon logs are at `~/.selenide-cli/<session>.log` — surface them on failure.
