# Selenide CLI: tabs, console, snapshot, locator, network (issue #3532) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Give the Selenide CLI the MCP capabilities tabs, console logs, DOM snapshot, locator suggestions and network inspection, through code shared with the MCP module.

**Architecture:** New unpublished Gradle subproject `modules/ai-common` (package `com.codeborne.selenide.ai`) holds plain-Java, SDK-free classes that return strings. MCP tools become thin wrappers (tool names and output unchanged). The CLI gets a new non-recorded command group `InspectionCommands`, wired into `SelenideExecutor`. `ai-common` is bundled into the `cli` and `mcp` shadow jars and is NOT published.

**Tech Stack:** Java 17, Gradle (shadow plugin), Selenide core + proxy module (BrowserUp HAR), JUnit 5, AssertJ, Mockito.

**Spec:** conversation design of 2026-12-22 for https://github.com/selenide/selenide/issues/3532 (no separate spec file).

## Global Constraints

- Branch `3532-cli-parity` from `main`; commit messages start with `#3532 ` and end with the attribution line `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>`. No git worktrees.
- 2-space indent, max line 136, no star imports, no unused imports, max cyclomatic complexity 11, static imports preferred, immutable objects preferred.
- Tests: AssertJ only (never JUnit `Assertions`/`Assumptions`); Mockito `WebDriver driver = mock();` style when type is inferable.
- `ai-common` must NOT apply `gradle/publish-module.gradle`.
- Existing MCP tool names, schemas and output text stay byte-identical (existing MCP tool tests must pass unchanged).
- New CLI commands are never recorded in generated code (like `code`, `save`).
- Proxy flags in CLI mirror MCP: `--proxy-enabled`, `--proxy-host=`, `--proxy-port=`.
- Out of scope: `browser_generate_page_object` / page-object skeleton, locator-by-description, selenide.org docs (other repo).

## Review Focus

- `tab close` on the last tab (browser session ends): must report "Closed last tab", not crash the daemon.
- `tab select 99` / negative / non-numeric index: clear error, no state change.
- `network` without `--proxy-enabled`: error text telling the user to `open --proxy-enabled`; `network 999` out of range: clear error.
- `console` on non-Chromium browser (log API unsupported): error, not an empty "No console logs".
- `locator <selector>` for a missing element, and `snapshot` / `locator` / `console` / `tab` never appearing in `selenide code` output.
- Selectors with spaces (`locator text=Sign In` unquoted) work, as for other commands.

---

### Task 0: Branch

- [ ] **Step 1:** `cd /Users/andrei/projects/selenide && git checkout -b 3532-cli-parity`
- [ ] **Step 2:** Commit this plan: `git add docs/superpowers/plans && git commit -m "#3532 plan for CLI/MCP parity"` (with attribution line).

### Task 1: `ai-common` module + Tabs (MCP + CLI)

**Files:**
- Modify: `settings.gradle` (add `include ':modules:ai-common'` before `:modules:mcp`)
- Create: `modules/ai-common/build.gradle`
- Create: `modules/ai-common/src/main/java/com/codeborne/selenide/ai/Tabs.java`
- Create: `modules/ai-common/src/test/java/com/codeborne/selenide/ai/TabsTest.java`
- Modify: `modules/mcp/build.gradle`, `modules/cli/build.gradle` (add `implementation project(':modules:ai-common')`)
- Modify: `modules/mcp/.../tools/TabListTool.java`, `TabNewTool.java`, `TabSelectTool.java`, `TabCloseTool.java`, `McpTool.java` (delegate; remove `resolveWindowHandle`)
- Create: `modules/cli/src/main/java/com/codeborne/selenide/cli/InspectionCommands.java`
- Create: `modules/cli/src/test/java/com/codeborne/selenide/cli/InspectionCommandsTest.java`
- Modify: `modules/cli/.../SelenideExecutor.java`, `SelenideCli.java`
- Modify: `modules/mcp/src/test/java/com/codeborne/selenide/mcp/tools/McpCliParityTest.java`

**Interfaces:**
- Produces (`ai-common`, `public final class Tabs`, utility class with private constructor; all methods static and return the same message text the MCP tools return today):
  - `String list(WebDriver driver)`
  - `String open(SelenideDriver driver, @Nullable String url)` (opens a new tab, navigates when `url` is non-empty)
  - `String select(WebDriver driver, @Nullable Number index, @Nullable String handle)`
  - `String close(WebDriver driver, @Nullable Number index, @Nullable String handle)` (no index/handle = current tab)
  - `String resolveWindowHandle(WebDriver driver, @Nullable Number index, @Nullable String handle)` (moved from `McpTool`, same validation messages)
- Produces (`cli`, package-private `final class InspectionCommands`):
  - `static final Set<String> NAMES` (lower-case: `tab`, later tasks add `console`, `snapshot`, `locator`, `network`)
  - `InspectionCommands(SelenideDriver driver)`
  - `CommandExecutor.Result execute(Args args)` - throws nothing; wraps `CommandException`/`RuntimeException` into `Result.error(firstLine)`.
- Consumed later: every later task adds one `case` to `InspectionCommands.execute` and one name to `NAMES`.

- [ ] **Step 1: Failing test `TabsTest`** (mock `WebDriver` with `RETURNS_DEEP_STUBS`, copy the scenarios from the existing `TabListToolTest`, `TabNewToolTest`, `TabSelectToolTest`, `TabCloseToolTest`): assert `Tabs.list(driver)` contains `[0] handle="h1" title="Page One" url="https://a.test" (active)`; `select` by index out of range throws `IllegalArgumentException` with `Tab index 5 out of range (0..1)`; both/none of index+handle throw `Provide only one of 'index' or 'handle'` / `Provide either 'index' or 'handle'`; `close` of the only tab returns `Closed last tab; no remaining tabs`; `close` otherwise returns `Closed tab: <handle>`.
- [ ] **Step 2:** Run `./gradlew :modules:ai-common:test` - expect FAIL (module/classes missing).
- [ ] **Step 3: Scaffold module.** `build.gradle`: `plugins { id 'java-library' }`, `api project(':modules:core')`, `testImplementation` junit-jupiter / assertj (`$assertjVersion`, `transitive = false`) / mockito (`$mockitoVersion`) exactly like `modules/cli/build.gradle`. No `publish-module.gradle`. Check how other modules get `java` plugin/compile settings from the root `build.gradle` and follow that.
- [ ] **Step 4: Implement `Tabs`** by moving the bodies of the four MCP tools' `execute` methods (and `McpTool.resolveWindowHandle`) verbatim.
- [ ] **Step 5: Rewire MCP.** The four tools call `Tabs.*` and wrap with `success(...)`. Delete `McpTool.resolveWindowHandle`. Run `./gradlew :modules:mcp:test` - existing Tab*ToolTest must pass unchanged.
- [ ] **Step 6: Failing CLI test `InspectionCommandsTest`** (mocked `SelenideDriver` whose `getWebDriver()` returns a deep-stub `WebDriver`): `tab list` -> ok with the list text; `tab select 1` -> ok; `tab select x` -> error mentioning `index`; `tab` with no subcommand -> error `usage: tab list|new [url]|select <n>|close [n]`; `tab bogus` -> same usage error.
- [ ] **Step 7: Implement `InspectionCommands` (`tab` only) and wire:** `SelenideExecutor.execute` checks `InspectionCommands.NAMES.contains(parsed.command())` before the `default` branch (add as a `default`-case pre-check or a `case "tab"` delegating, your choice, keep complexity <= 11); `SelenideCli.isKnownCommand` also accepts `InspectionCommands.NAMES`; `SelenideCli.commandNames()` returns `CommandInterpreter.commandNames()` plus `InspectionCommands.NAMES`. Executor constructs one `InspectionCommands(driver)`.
- [ ] **Step 8: Update `McpCliParityTest`:** add `"tab", "browser_tab_list"` to `RENAMED_ACTIONS`; leave `browser_tab_new/select/close` in `MCP_ONLY` with a comment `// folded into "tab" subcommands`. Run `./gradlew :modules:mcp:test :modules:cli:test :modules:ai-common:test` - all green.
- [ ] **Step 9: Verify packaging.** `./gradlew :modules:cli:shadowJar :modules:mcp:shadowJar`, then `unzip -l modules/cli/build/libs/selenide-cli-*.jar | grep ai/Tabs` shows the class; `./gradlew :modules:cli:generatePomFileForMavenPublication :modules:mcp:generatePomFileForMavenPublication` (task name may differ - list with `./gradlew :modules:cli:tasks --all | grep -i pom`) and confirm the generated POMs do **not** list `ai-common`. If they do, exclude it from the POM (shadow-style `project.shadow` component or `pom.withXml` removal).
- [ ] **Step 10: Commit** `#3532 CLI: tab commands (shared Tabs in new ai-common module)`.

### Task 2: Console logs

**Files:** Create `ai-common/.../ConsoleLogs.java`, `ConsoleLogsTest.java`; modify `mcp/.../tools/ConsoleLogsTool.java`; modify `InspectionCommands.java` (+ test), `McpCliParityTest.java`.

**Interfaces:**
- Produces: `public final class ConsoleLogs { static String read(WebDriver driver, @Nullable String level) }` - `level` one of `ALL|SEVERE|WARNING|INFO` (null = `ALL`); returns `No console logs` or lines `[LEVEL] message`, identical to current MCP output. Unknown level -> `IllegalArgumentException` (from `Level.parse`).
- Consumes: `InspectionCommands.NAMES`/`execute` from Task 1.

- [ ] **Step 1: Failing `ConsoleLogsTest`:** mock driver `manage().logs().get(LogType.BROWSER).getAll()` returning entries at INFO and SEVERE; assert `read(driver, "SEVERE")` is `[SEVERE] boom` only; `read(driver, null)` has both; empty -> `No console logs`.
- [ ] **Step 2:** Run - FAIL. **Step 3:** Implement by moving logic from `ConsoleLogsTool`. **Step 4:** MCP tool delegates; `./gradlew :modules:mcp:test` green.
- [ ] **Step 5: Failing CLI test:** `console` -> ok output; `console SEVERE` filters; `console bogus` -> error.
- [ ] **Step 6:** Add `console` to `NAMES` and `execute`. Parity: add `"console", "browser_console_logs"` to `RENAMED_ACTIONS`, remove `browser_console_logs` from `MCP_ONLY`. Run cli+mcp+ai-common tests.
- [ ] **Step 7: Commit** `#3532 CLI: console command`.

### Task 3: DOM snapshot

**Files:** Move (`git mv`) `mcp/.../SnapshotBuilder.java` -> `ai-common/.../ai/PageSnapshot.java`, `mcp/src/main/resources/.../snapshot.js` -> `ai-common/src/main/resources/com/codeborne/selenide/ai/snapshot.js`, `SnapshotBuilderTest` -> `ai-common/src/test/.../PageSnapshotTest.java`; modify `SnapshotTool`, `InspectionCommands` (+test), parity test.

**Interfaces:**
- Produces: `public final class PageSnapshot { public String build(SelenideDriver driver, @Nullable String selector, String mode, boolean visibleOnly, @Nullable Integer maxDepth) }` (same body as `SnapshotBuilder.buildSnapshot`; resource loaded relative to the new package).
- CLI syntax: `snapshot [selector]` with options `--mode=action|assert|full` (default `assert`), `--all` (include invisible, i.e. `visibleOnly=false`), `--depth=<n>`. Selector is CSS root (as in MCP).

- [ ] **Step 1:** Move files, fix packages, run `./gradlew :modules:ai-common:test` (moved `SnapshotBuilderTest` adapted to `PageSnapshot`) - PASS; update `SnapshotTool` and delete old class; `:modules:mcp:test` green.
- [ ] **Step 2: Failing CLI tests** (mock `SelenideDriver.executeJavaScript` returning `"<snapshot>"`): `snapshot` -> ok `<snapshot>`; `snapshot --mode=full --depth=3 "#main"` passes `("#main","full",true,3)` (verify via `verify(driver).executeJavaScript(contains("snapshot("), eq("#main"), eq("full"), eq(true), eq(3))`); `snapshot --mode=bogus` -> error listing valid modes.
- [ ] **Step 3:** Implement in `InspectionCommands`; add `snapshot` to `NAMES`; parity: remove `browser_snapshot` from `MCP_ONLY` (matches `snapshot` by naming convention).
- [ ] **Step 4:** Run all three modules' tests. **Step 5: Commit** `#3532 CLI: snapshot command`.

### Task 4: Locator suggestions

**Files:** Move `mcp/.../LocatorGenerator.java` -> `ai-common/.../ai/LocatorGenerator.java` and `LocatorGeneratorTest` likewise; create `ai-common/.../ai/LocatorSuggestions.java` + test; modify `GenerateLocatorTool`, `InspectionCommands` (+test), parity test.

**Interfaces:**
- Produces: `public final class LocatorSuggestions { public static String suggest(SelenideElement element) }` - returns the exact text `GenerateLocatorTool` formats today (`Recommended: ...\n\nRanked locators:\n1. [...] ...`); contains the `extractElementInfo`/`formatLocators` code moved from the tool.
- CLI: `locator <selector>` (selector parsed by existing `Locator.parse`, rest-of-line joined via `Args.selectorRest()`), executed as `driver.$(locator.by())`.

- [ ] **Step 1:** Move `LocatorGenerator`(+test); fix imports; tests green.
- [ ] **Step 2: Failing `LocatorSuggestionsTest`:** mock `SelenideElement` (`getTagName()` `input`, `getAttribute("id")` `email`, `getAttribute("data-testid")` `mail`) -> result starts `Recommended: $(byAttribute("data-testid", "mail"))` and contains `[stable] $("#email") (strategy: id)`.
- [ ] **Step 3:** Implement; `GenerateLocatorTool` delegates (`LocatorSuggestions.suggest(session.getDriver().$(resolve(selector)))`); mcp tests green.
- [ ] **Step 4: Failing CLI test:** `locator #email` -> ok containing `Recommended:`; `locator` with no selector -> error; element lookup failure (mock throws `ElementNotFound`) -> `Result.error`, first line only.
- [ ] **Step 5:** Implement; `locator` in `NAMES`; parity: `"locator", "browser_generate_locator"` into `RENAMED_ACTIONS` (now 9 entries; `Map.of` allows 10), remove from `MCP_ONLY`.
- [ ] **Step 6:** Run tests. **Step 7: Commit** `#3532 CLI: locator command`.

### Task 5: Network inspection (+ proxy flags)

**Files:** Create `ai-common/.../ai/NetworkLog.java` + test (move logic/tests from `NetworkRequestsTool`, `NetworkRequestTool`, `HarEntryTestFactory` as needed); modify `ai-common/build.gradle` (`api project(':modules:proxy')`), `cli/build.gradle` (`implementation project(':modules:proxy')`), `NetworkRequestsTool`, `NetworkRequestTool`, `NetworkTools`, `CliConfig` (+`CliConfigTest`), `InspectionCommands` (+test), `help.txt`, `SelenideCli.USAGE`, parity test.

**Interfaces:**
- Produces `public final class NetworkLog`:
  - `static List<HarEntry> entries(BrowserUpProxy proxy)` (creates the HAR with name `selenide` when null, returns empty list then - current `harEntries` behaviour)
  - `static String list(List<HarEntry> entries, @Nullable String urlPattern, boolean withIndex)` - current MCP line format `METHOD url -> status mime Nms`, newest 100; with `withIndex` each line is prefixed `[<index in entries>] `; empty -> `No matching network requests`
  - `static String detail(HarEntry entry)` - current `NetworkRequestTool.format`
  - `static HarEntry latestMatching(List<HarEntry> entries, String urlPattern)` - throws `IllegalArgumentException("No network request matching: ...")`
  - `static SelenideProxyServer requireProxy(SelenideDriver driver, String disabledMessage)`
- CLI: `network [urlPattern]` -> `list(..., true)`; `network <n>` (all digits) -> `detail(entries.get(n))`, out of range -> error `No network request #n (0..max)`; proxy disabled -> error `Network capture requires --proxy-enabled: selenide open --proxy-enabled <url>`.
- `CliConfig.toConfig` handles `--proxy-enabled`, `--proxy-host=`, `--proxy-port=` like `SelenideMcpServer.applyProxyArg`.

- [ ] **Step 1:** Move shared logic into `NetworkLog`, adapting the existing `NetworkRequestsToolTest`/`NetworkRequestToolTest` assertions into `NetworkLogTest` (keep MCP tool tests too); MCP tools delegate; `./gradlew :modules:mcp:test :modules:ai-common:test` green. MCP's `requireProxy` message stays `Network capture requires --proxy-enabled at server startup`.
- [ ] **Step 2: Failing `CliConfigTest` cases:** `--proxy-enabled` sets `proxyEnabled(true)`; `--proxy-port=8081` sets port; `--proxy-port=abc` -> `IllegalArgumentException` with clear message. Implement in `CliConfig` (new `applyProxyArg`, called from `toConfig`).
- [ ] **Step 3: Failing CLI tests** (SelenideDriver mock with `getProxy()` returning a mock `SelenideProxyServer` whose `getProxy().getHar()` returns a HAR built with `HarEntryTestFactory`-style helper - copy that helper into cli tests or expose from `ai-common` testFixtures; copying is fine): `network` lists `[0] GET ...`; `network api` filters; `network 1` prints details; `network 99` -> out-of-range error; proxy disabled (`getProxy()` throws `IllegalStateException`) -> error containing `--proxy-enabled`.
- [ ] **Step 4:** Implement; `network` in `NAMES`; update help/usage text for all new commands (`tab`, `console`, `snapshot`, `locator`, `network`, `open --proxy-enabled`); parity: `"network", "browser_network_requests"` into `RENAMED_ACTIONS` (10 entries), remove `browser_network_requests` from `MCP_ONLY`; `browser_network_request` stays in `MCP_ONLY` with comment `// folded into "network <n>"`.
- [ ] **Step 5:** Run `./gradlew :modules:ai-common:test :modules:cli:test :modules:mcp:test`; re-run the Task 1 Step 9 POM/jar check (proxy classes now bundled in the CLI jar - report the jar size before/after in the final summary).
- [ ] **Step 6: Commit** `#3532 CLI: network command and proxy flags`.

### Task 6: Integration test, docs, final checks

**Files:** Modify `modules/cli/src/test/java/integration/SelenideCliIntegrationTest.java`; `modules/cli/skills/selenide-cli/SKILL.md`, `references/commands.md`, `references/configuration.md` (proxy flags), `references/codegen.md` if it lists non-recorded commands; `modules/cli/README.md`, `modules/mcp/README.md` if they mention the gap.

- [ ] **Step 1: Add integration test** `doesNotRecordInspectionCommands` following the existing pattern (local temp HTML page, `--headless --browser=chrome`): run `tab list`, `console`, `snapshot`, `locator "#go"` (exit 0 each; `locator` output contains `$("#go")`; `snapshot` output contains `Go`), then `code` -> output contains none of `tab`, `snapshot`, `locator`, `console`. Add a second test with `--proxy-enabled` calling `network` (exit 0).  Run: `./gradlew :modules:cli:chrome_headless --tests integration.SelenideCliIntegrationTest` (if the task name differs, check `modules/cli` with `./gradlew :modules:cli:tasks --all | grep -i chrome`). If the proxy test shows an always-empty list because the HAR starts only on first call, fix by starting the HAR at daemon start (`SelenideExecutor` constructor, when `config.proxyEnabled()`), and add a test.
- [ ] **Step 2: Docs.** `SKILL.md`: add a "Inspecting the page (not recorded)" section with the five commands and examples; remove "page snapshots", "tabs", "network inspection" from the "Notes vs. playwright-cli" gap list (keep mocking, tracing, video, storage state) and say element targeting is still by selector (`snapshot` output is for reading, not ref-based targeting). `commands.md`: a new table "Inspection (not recorded)" with each command, args, example output. `configuration.md`: `--proxy-enabled/--proxy-host/--proxy-port`. Remember `modules/cli/npm/skills` is a gitignored copy - do not edit it.
- [ ] **Step 3: Full verification:** `./gradlew check`, `./gradlew :modules:aggregate:test` (ArchUnit), `./gradlew javadocForSite`. All must pass with zero Checkstyle/SpotBugs warnings.
- [ ] **Step 4: Commit** `#3532 CLI: integration tests and docs for new commands`.
- [ ] **Step 5:** Final summary to user: what was added, jar size delta, the selenide.org docs still to update in the other repo, page-object skeleton and locator-by-description deferred.
