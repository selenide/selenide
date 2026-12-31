# selenide-cli command reference

Each command is a separate invocation: `selenide [-s <session>] <command> [args]`. It connects to
the session's daemon, runs one command, prints the result, and exits. Command names are
case-insensitive. Quote any selector/value containing spaces so the shell passes one token.

**Recorded** actions append one statement to the generated code (kept only if the command
succeeds). **Meta** and **lifecycle** commands are never recorded.

## Lifecycle

| Command | Effect |
|---|---|
| `open [options] <url>` | start (or reuse) the session's daemon + browser and navigate to `<url>` |
| `close` | close the browser and stop the daemon |
| `list` | list sessions and whether each is `running` or `stale` |
| `close-all` | close every session |

The first `open` for a session spawns a detached daemon JVM (browser held open); later invocations
reuse it. `open` options (`--browser=`, `--headless`, …) apply at spawn time — see
[configuration.md](configuration.md).

## Recorded actions

| Command | Runs | Generated Java |
|---|---|---|
| `open <url>` | navigate | `open("<url>");` |
| `click <sel>` | `$(sel).click()` | `$(...).click();` |
| `setValue <sel> <text>` (alias `type`) | `$(sel).setValue(text)` | `$(...).setValue("...");` |
| `setValue <sel> --env <VARIABLE>` | type the value of an environment variable (e.g. a password) without printing or recording it | `$(...).setValue(withText(System.getenv("...")).sensitive());` |
| `append <sel> <text>` | `$(sel).append(text)` | `$(...).append("...");` |
| `clear <sel>` | `$(sel).clear()` | `$(...).clear();` |
| `selectOption <sel> <text>` | `$(sel).selectOption(text)` | `$(...).selectOption("...");` |
| `selectRadio <sel> <value>` | `$(sel).selectRadio(value)` | `$(...).selectRadio("...");` |
| `check <sel>` / `uncheck <sel>` | `$(sel).setSelected(b)` | `$(...).setSelected(true\|false);` |
| `setSelected <sel> <true\|false>` | `$(sel).setSelected(b)` | `$(...).setSelected(true);` |
| `hover <sel>` | `$(sel).hover()` | `$(...).hover();` |
| `doubleClick <sel>` | `$(sel).doubleClick()` | `$(...).doubleClick();` |
| `contextClick <sel>` | `$(sel).contextClick()` | `$(...).contextClick();` |
| `scrollTo <sel>` | `$(sel).scrollTo()` | `$(...).scrollTo();` |
| `pressEnter\|pressTab\|pressEscape <sel>` | `$(sel).pressEnter()` … | `$(...).pressEnter();` |
| `should <sel> <cond> [value]` | `$(sel).should(cond)` | `$(...).shouldBe(...);` / `$(...).shouldHave(...);` |
| `back` / `forward` / `refresh` | navigate | `back();` / `forward();` / `refresh();` |
| `screenshot [name]` | save `<name>.png` **and** `<name>.html` (rendered DOM) to `reports-folder` | `screenshot("<name>");` (default `screenshot`) |
| `frame <sel>` | `switchTo().frame($(sel))` | `switchTo().frame($(...));` |
| `defaultContent` | `switchTo().defaultContent()` | `switchTo().defaultContent();` |

Notes:
- A failed command (bad selector, failed assertion) prints an error to stderr, exits non-zero, and
  is **not** recorded — retry without polluting the code.
- Multi-word values arrive as separate argv tokens and are re-joined with single spaces, so
  `setValue "#q" hello world` and `setValue "#q" "hello world"` both record `setValue("hello world")`.

## `should` conditions

| Keyword(s) | Generated | Value |
|---|---|---|
| `visible`, `hidden`, `enabled`, `disabled`, `selected`, `checked`, `editable`, `readonly`, `empty`, `focused` | `shouldBe(<cond>)` | — |
| `exist`, `disappear` | `should(<cond>)` | — |
| `text`, `exactText`, `value`, `exactValue`, `cssClass`, `matchText` | `shouldHave(<cond>("value"))` | required |
| `attribute <name>` / `attribute <name> <value>` | `shouldHave(attribute("name"[, "value"]))` | name (+ optional value) |

```bash
selenide should "#banner" visible
selenide should "#spinner" disappear
selenide should "#title" text "Welcome back"
selenide should "#price" matchText "\d+\.\d{2}"
selenide should "#link" attribute href /home
```

## Inspection (not recorded)

Read-only commands for looking at the page; they never appear in the generated code.

| Command | Effect |
|---|---|
| `tab list` | list tabs: `[0] handle="…" title="…" url="…" (active)` |
| `tab new [url]` | open a new tab (and navigate to `url`); it becomes the active tab |
| `tab select <n>` | switch to the tab with 0-based index `n` (see `tab list`) |
| `tab close [n]` | close tab `n` (default: the active tab) |
| `console [level]` | browser console log; `level` = `ALL` (default), `SEVERE`, `WARNING`, `INFO`. Chromium only |
| `snapshot [--mode=<m>] [--all] [--depth=<n>] [selector]` | compact JSON snapshot of the page DOM. `--mode`: `action` (interactive elements only), `assert` (default: interactive + text), `full`. `--all` includes invisible elements. `selector` (CSS) is the root, default `body` |
| `locator <sel>` | ranked Selenide locators for an element (`Recommended: …`, then `[stable] $("#id") (strategy: id)` …). Each locator is tried on the current page: one that does not find exactly this element is marked (e.g. `[ambiguous: matches 2 elements]`) and never recommended |
| `network [urlPattern]` | list captured requests as `[n] GET url -> status mime time` (newest 100); needs `open --proxy-enabled` |
| `network <n>` | status, duration and headers of request `[n]` |

Notes:
- `network` works only if the session was started with `--proxy-enabled` (see
  [configuration.md](configuration.md)); otherwise it fails with a message saying so.
- A purely numeric `network` argument is a request index, not a URL pattern.
- `tab new|select|close` change the tab that later actions run in, but are not recorded: the generated
  code has no `switchTo()` for them, so add it by hand for multi-tab tests.
- `tab close` on the last tab closes the browser window; run `selenide close` afterwards.

## Codegen / meta (not recorded)

| Command | Effect |
|---|---|
| `code` | print the generated Selenide code so far |
| `save <file>` | write the generated code to `<file>` (on the daemon host) |
| `undo` | remove the most recently recorded step |
| `reset` | clear the whole recording |

## Sessions

`-s <name>` (or `--session <name>`) selects an isolated daemon/browser; the default session is
`default`. State files live in `~/.selenide-cli/` (`<session>.port`, `<session>.log`).

```bash
selenide -s checkout open https://shop.example.com/cart
selenide -s checkout click "#pay"
selenide list
selenide -s checkout close
```
