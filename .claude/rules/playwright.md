---

paths:
    - 'modules/test/playwright/**'

---

# Playwright Tests

These conventions apply to any work on Playwright tests under `modules/test/playwright` — implementing new tests, modifying existing ones, or fixing broken ones.

## Layout

```
modules/test/playwright
├── fixtures        # shared fixtures (loginTest, dataApiHelpersTest, ...)
├── pages           # shared Page classes (PageEditorPage, ...)
├── utils           # shared utilities (clickAndExpectToBeVisible, waitFor*, ...)
├── helpers         # ApiHelpers
└── tests
    └── <module-group>
        └── <project>        # main, permissions, <feature-scope>, ...
            ├── *.spec.ts
            ├── fixtures      # project-specific fixtures
            ├── pages         # project-specific Page classes
            ├── env
            └── config.ts     # declares { name, testDir, dependencies }
```

A "project" is a test scope tied to an environment. `main` is the default set, and new tests go there by default. A separate project exists only when its tests need a different environment from `main` — different `portal-ext.properties`, a custom startup script, specific feature flags enabled at the bundle level, etc. That setup lives in the project's `env` folder (properties files and startup scripts that run before its tests). If the test runs fine under `main`'s environment, add it to `main`; do not create a new project. If it needs a distinct environment, either join an existing project that already provides it or create a new one with its own `env` and `config.ts`.

## Spec File Placement

Specs inside a project are grouped by topic, not by ticket — `repeatableGroups.spec.ts`, `frontendValidations.spec.ts`, `copyPaste.spec.ts`, etc. When adding a new test, look for an existing `.spec.ts` that matches the feature under test and add it there. Create a new file only when no existing one fits, and name it after the feature area (not the ticket) so future related tests can join it.

## Anatomy of a Spec

Tests compose fixtures with `mergeTests(...)`. They almost never use `test` from `@playwright/test` directly:

```typescript
import {mergeTests} from '@playwright/test';
import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {loginTest} from '../../../fixtures/loginTest';
import {myProjectFixture} from './fixtures/myProjectFixture';

const test = mergeTests(loginTest(), dataApiHelpersTest, myProjectFixture);

test('does something', {tag: '@LPD-12345'}, async ({apiHelpers, myPage, page}) => {
	...
});
```

**Always tag the test with the LPD ticket** it covers: `{tag: '@LPD-XXXXX'}`. This is mandatory — it is how tests are linked back to Jira. Pass an array when a single test covers more than one ticket: `{tag: ['@LPD-12345', '@LPD-67890']}`.

Break the body of a test into phases with single-line comments (`// Add fields`, `// Publish the structure`, `// Check validation`) so the flow reads top-down. Do not narrate each statement — the comments mark sections, not lines. For a large test where named phases in the trace and HTML report would aid debugging, wrap each phase in `test.step('Add fields', async () => {...})` instead, so the phase names surface as collapsible steps when a run fails.

Generate unique names with `getRandomInt` / `getRandomString` from `modules/test/playwright/utils` for anything that must not collide across parallel runs (structure labels, names, ERCs, etc.). Tests share an environment; hardcoded names flake.

## Page Classes

Before writing flow logic in a spec, check if the relevant Page class already exposes a method for it (for example `PageEditorPage` for the page editor, the project's own Page class for project-specific UI). If a method exists, use it.

If it does not:

- **Reusable action** (likely useful in other tests) → add a method to the Page class.
- **One-off, specific to this test** → inline it in the spec.

Page classes own the locators (as public readonly properties), a `goto(...)` that navigates and waits for readiness, and high-level actions that wrap several low-level steps.

## Setup

Avoid UI navigation. Use `page.goto(url)` (or a Page method that wraps it) to land directly on the target screen, and create test data via `apiHelpers` rather than clicking through the UI. UI is reserved for the behavior under test — anything else is wasted time and a flake source.

## Cleanup

Leaving the system as you found it is mandatory.

- Anything created through `apiHelpers` is automatically cleaned by the `dataApiHelpersTest` fixture (it tracks creates and deletes them at the end of the test).
- Anything created manually — directly via UI, raw API call, or any path outside `apiHelpers` — must be deleted explicitly at the end of the test.

### Isolated Fixtures

Fixtures under `fixtures/isolated*Test.ts` provision a fresh resource (site, layout, ...) with a random name before the test and delete it after. Everything scoped to that resource is wiped with it, so cleanup is automatic. Merge the fixture into the test and scope work to the exposed resource.

`isolatedSiteTest` is the most common one — it exposes a fresh `site`:

```typescript
const test = mergeTests(loginTest(), isolatedSiteTest, dataApiHelpersTest);

test('does something', {tag: '@LPD-12345'}, async ({site, page}) => {
	...
});
```

Other variants follow the same pattern for different resources — for example `isolatedLayoutTest({type: 'content'})` for a fresh page.

**Default to an isolated fixture unless a dependency forbids it.** A test cannot use one when it relies on preseeded content from another resource — for example, the `cmsSite` or `pageManagementSite` projects, which provision shared fixtures the test reads from. Those tests must run against the resource their project provides. Anything else — small UI checks, isolated flows, tests that build their own data — should run on an isolated fixture.

## Flaky-Proofing

Liferay's JS often loads slower than Playwright fires actions. A naked `click()` after a navigation frequently misses the handler.

Use these utilities from `modules/test/playwright/utils`:

- `clickAndExpectToBeHidden({trigger, target})` — clicks `trigger`, retries until `target` becomes hidden.
- `clickAndExpectToBeVisible({trigger, target})` — clicks `trigger`, retries until `target` becomes visible.
- `hoverAndExpectToBeVisible(...)` — triggers visibility via hover with retry.
- `waitForAlert(page, message)` — waits for a Liferay alert to appear.
- `waitForPageToBeLoaded`, `waitForSPAToBeLoaded` — waits for full JS readiness.

Wait for the UI to settle before acting on something it is about to replace:

- `clickAndExpectToBeVisible` gives each try 100 ms by default. When the trigger is a toggle, such as a dropdown menu button, pass a longer `timeout` (for example `2000`), or a retry fires while the menu is still opening and closes it again.
- After submitting a search, assert the results summary (for example `getByText(/Results? Found for/)`) before clicking a result, since the list that was on screen before the search may already contain a matching row that is about to be replaced.

For arbitrary retry, wrap a block in `expect(async () => { ... }).toPass()` (built into Playwright, not custom). Use it when no canned helper fits. Always pass an explicit `timeout` to every action and assertion inside the block — otherwise each call uses Playwright's 30s default and the retry never kicks in.

## Locators

Keep locators simple and readable. Prefer, in order:

- `getByLabel('Exact label')`
- `getByRole('button', {name: 'Publish'})`
- `getByText('Exact text', {exact: true})`

A single-class `page.locator('.treeview-link', {hasText: 'Text'})` is also fine when the above do not fit — short, stable, easy to read.

Pass `exact: true` whenever the text could collide with another element.

Every locator must match exactly one element in any environment the test may run in, not only in the local one. Hidden duplicates, such as the same label in a collapsed info panel, and rows left by other tests are the usual collisions: scope the locator to its container (`getByTestId('row')`, a dialog, a frame) or filter it with `{visible: true}`.

## Feature Flags

Tests that depend on a feature flag use the `featureFlagsTest` fixture, which enables the flag before the test and disables it after:

```typescript
const test = mergeTests(
	loginTest(),
	featureFlagsTest({'flag-name': {enabled: true}}),
	...
);
```

Declare every flag the test needs this way, and set every widget configuration it depends on, such as an Asset Publisher's selection style, instead of relying on the defaults of the bundle it was written on. A local bundle often has extra flags in `portal-ext.properties` and data from earlier runs, so a spec that passes there can still fail in CI. Run each new spec once against a fresh database with only the default flags before sending it for review.

## Running Locally

CI prepares the portal for each Playwright project before running it, so a spec that passes in CI can fail locally merely because the local bundle lacks what CI deployed: it times out waiting for a sample portlet, misses a client extension, or sees a different page size or a disabled feature. Before running a project locally, or blaming a change for its failures, give the bundle what CI gives it.

What CI does is declared in the `env` directory of the project (`tests/<component>/<variant>/env`) and in the parent `env` directory of `modules/test/playwright`, which applies to every project. When the project has an `env/set_up.sh`, CI runs it instead of the default steps below, so read it. Otherwise, `default_set_up` in `env/common.sh` handles these files, the parent's first:

- `client-extensions.list`: client extensions from `workspaces/liferay-sample-workspace`. Deploy each one from that workspace with `./gradlew :client-extensions:<name>:deploy -Pliferay.workspace.home.dir=<bundles>`.
- `deploy` and `osgi/configs`: files CI copies into the bundle's `deploy` and `osgi/configs` directories.
- `osgi-modules.list`: modules to deploy, one directory name per line, such as sample portlets (`*-sample-web`) and demo data (`users-admin-demo`). The parent list applies to every project. Deploy each one with `<gradlew> deploy` from its directory.
- `portal-ext.properties`: properties CI appends to the bundle's `portal-ext.properties`, such as feature flags and the delta values of search containers. Restart the portal after adding them.

`yarn local:setup <component>/<variant>` and `yarn local:teardown <component>/<variant>` automate part of this: they handle the properties, both lists, and the `deploy` directory, but not `osgi/configs` or a project's own `set_up.sh`. Both also rewrite the bundle's `portal-ext.properties`, so back it up first.

A developer's bundle also carries state from earlier work that CI's does not, and any of it can break specs that pass in CI: properties such as `search.container.page.default.delta`, OSGi configurations, data that earlier runs left behind (such as extra entries of a sample object, which change what later runs count), and the locale of the portal's JVM, which sets the language of names that the server renders, such as the language names in translation menus. Telling which of it matters for a spec is hard. Run specs against the state CI sets up instead, and leave the bundle as it was found:

1. Back up the bundle's `portal-ext.properties` and `osgi/configs`.

1. Replace `portal-ext.properties` with only the properties CI sets: the parent `env/portal-ext.properties` followed by the project's own. Copy the project's `env/osgi/configs` in, and deploy what its lists name.

1. Start Tomcat with an English locale (`LANG=en_US.UTF-8`), as CI runs it.

1. After the run, restore the backups, undeploy what the setup deployed, and restart Tomcat if it was running before.

This does not clean the database. When a spec counts or lists entries, check for leftovers from earlier runs, or run it on a bundle with a fresh database. A feature flag set in `portal-ext.properties` applies only to companies created afterward, because existing companies keep the value stored when they were created, so enable it for an existing company through the UI or the API.

When a local failure might still come from the environment, run the same spec on `master` with the same bundle. A spec that also fails there is not caused by the change.