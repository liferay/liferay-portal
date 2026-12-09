---

paths:
  - "**/client-extension.yaml"

---

# Client Extension Types

> **Before authoring:** Load `liferay-managed-scaffold-client-extension` before writing any `client-extension.yaml`, and `liferay-managed-theme-and-design` for `themeCSS` / `globalCSS`.

Sourced from `modules/sdk/gradle-plugins-workspace/src/main/resources/com/liferay/gradle/plugins/workspace/internal/client/extension/client-extension.properties`.

Each entry in `client-extension.yaml` must have a `type` value matching one of the keys below. Classification groups them by what they extend.

## Which Types May Share a Project

The classifications below are not just documentation — the workspace Gradle plugin enforces them. A project's set of classifications must be a subset of **one** allowed group:

| Allowed grouping | Covers |
| --- | --- |
| `configuration` | OAuth apps and `instanceSettings` alone |
| `configuration` + `batch` | A `batch` or `siteInitializer` CET with its OAuth companion |
| `configuration` + `frontend` | Theme, CSS, JS, custom elements, with OAuth if needed |
| `configuration` + `microservice` | Handlers (`objectAction`, `notificationType`, …) with OAuth |

`batch`, `frontend`, and `microservice` can **never** be combined with each other. So a `siteInitializer` may be joined by its `oAuthApplicationHeadlessServer` and nothing else — adding a `themeCSS` or an `objectAction` to that project fails the build:

```text
The combination of client extensions in [configuration, batch, frontend] cannot be
grouped in a single project. The following groupings are allowed:
[batch, configuration][configuration, frontend][configuration, microservice]
```

**A complete site is therefore several sibling projects, not one.** Expect at least: the initializer plus its OAuth entry, a frontend project for theme and global CSS, and a microservice project per handler group. Never tell a caller that a single project can carry a whole site — it cannot, and the failure appears only at `createClientExtensionConfig`, after the assemble tasks have already reported success.

Two further rules apply to a `batch`/`siteInitializer` project: it must contain **exactly one** `oAuthApplicationHeadlessServer`, and **at most one** `batch` or `siteInitializer` entry.

### Where a `siteInitializer` Tree Comes From

Verified on 2026.Q3 with workspace plugin 17.1.5:

- **The project must have its own `site-initializer` directory.** `validateClientExtensions` fails without one: `A "site-initializer" directory is required for client extension <id> with type siteInitializer` (`ClientExtensionProjectConfigurator._validateRequiredDirectory`).
- **The portal imports only `site-initializer/site-initializer.json` and the inner `site-initializer/site-initializer.zip`** (`SiteInitializerClientExtension._initialize`). `buildSiteInitializerZip` builds that inner zip from `project.file("site-initializer")`, a fixed path. The tree an `assemble` block copies into the CX zip is never read, so `assemble: [{from: ../shared/site-initializer, into: site-initializer}]` cannot feed an import, even past validation.
- **To deploy one tree to several sites** (one project per site, since each holds one `siteInitializer` entry with one ERC), give each project a **relative symlink** `site-initializer -> ../<shared>/site-initializer`. `File.isDirectory()` and the Zip task follow it: two projects linked to one shared tree built complete inner zips, and each imported the same pages onto its own site. A directory with no `client-extension.yaml` under `client-extensions` is not a project, so the shared tree needs no yaml of its own. A short `build.gradle` adding the shared directory to `buildSiteInitializerZip` (`tasks.named("buildSiteInitializerZip") { from("../<shared>/site-initializer") }`, beside a real `site-initializer` holding at least one file) also builds a complete inner zip; it was built, not imported.
- **Git and a fresh clone keep the link** (mode `120000`, checked out relative and resolving), and the import upserts the same pages onto each site. **But tooling that walks the tree does not follow it:** macOS's BSD `grep --recursive` given `client-extensions/*/site-initializer` reads nothing through a linked one (it follows no symlink by default, command line included), nor does Python's `Path.rglob`. A script that greps the trees for `LXC:` keys still finds the shared tree's only because the shared directory itself lies under `client-extensions`, so keep it there. A dangling link fails the build only when that project is reached, after earlier initializers have run, so check it up front.
- **A link deeper in a real tree is followed too.** To share one page, not a whole tree, link just its directory: `site-initializer/layouts/90-search -> <elsewhere>/layouts/90-search`. `buildSiteInitializerZip` packed the link's two files into the inner zip, and the page imported on each site (verified on 2026.Q2 with workspace plugin 17.1.5). A generator that rewrites the tree with Python's `shutil.rmtree` unlinks such a link and leaves its target alone, so it must write the link again on every run.
- **A symlinked project directory is not a project at all.** The workspace plugin discovers projects with a `Files.walkFileTree` that does not follow links, so `client-extensions/<name> -> <other workspace>/client-extensions/<name>` gets no Gradle tasks in this workspace. Deploy it from the workspace that owns it, forcing the target: `(cd <owner> && ./gradlew :client-extensions:<name>:deploy -Pliferay.workspace.home.dir=<this workspace's bundle home>)`.

Source: `CreateClientExtensionConfigTask` in `modules/sdk/gradle-plugins-workspace`.

## Frontend

These CETs inject UI artifacts into the browser.

| Type | Purpose | Required YAML Fields | OAuth |
| --- | --- | --- | --- |
| `customElement` | React/Vue/Web Component widget rendered in an iframe or inline | `htmlElementName`, `urls` | No |
| `globalCSS` | CSS file injected on every page | `url` | No |
| `globalJS` | JS file injected on every page | `scriptElementAttributes`, `url` | No |
| `iframe` | Portlet rendered as an iframe pointing to an external URL | `portletCategoryName`, `url` | No |
| `themeCSS` | Clay Design System variable overrides; replaces legacy theme WAR | `mainURL` | No |
| `themeFavicon` | Custom favicon | `url` | No |
| `themeSpritemap` | Custom Clay icon SVG spritemap | `url` | No |
| `staticContent` | Static file(s) served from the portal's CDN path | — | No |
| `jsImportMapsEntry` | Registers an ES module in the browser's import map | `bareSpecifier`, `url` | No |
| `editorConfigContributor` | Adds toolbar buttons or config to CKEditor instances | `editorConfigKeys`, `url` | No |
| `fdsCellRenderer` | Custom cell renderer for FDS (Frontend Data Set) tables — a column references it as `renderer: "LXC:<key>"`, `rendererType: "clientExtension"` (`liferay-managed-manage-data-sets`) | `name`, `url` | No |
| `fdsFilter` | Custom filter component for FDS tables — referenced as `clientExtensionEntryERC: "LXC:<key>"`; without `LXC:` it is silently dropped | `name`, `url` | No |
| `commerceCheckoutStep` | Custom step injected into the Commerce checkout flow | `label`, `name`, `order`, `url` | No |

> **`globalJS`/`globalCSS` injection gotchas (verified on 2026.Q2):** (1) The resource is only injected across the instance when the entry declares **`scope: company`** (the default is `layout`) — without it the file serves fine over HTTP and the CX registers, but no page ever loads it. Alternatively, bind it per site/master via the `settings.globalJSClientExtensions`/`globalCSSClientExtensions` of the master's `page-definition.json` (ERC `LXC:<key>`) — use that, not `scope: company`, when the JS/CSS belongs to one site. (2) **One project injects only ONE resource per type** — two `globalJS` (or two `globalCSS`) entries in one `client-extension.yaml` result in only the ERC that sorts first alphabetically being injected; the other silently drops. Give each injected JS/CSS resource its own CX project with a single entry.

## Microservice

These CETs expose an HTTP endpoint that Liferay calls inbound. They require an `oAuthApplicationUserAgent` companion entry. The companion entry carries `.serviceAddress` and `.serviceScheme`; each CET entry carries `resourcePath` for its specific handler path.

| Type | Purpose | Required YAML Fields | OAuth |
| --- | --- | --- | --- |
| `objectAction` | Handler called when an object action fires | `oAuth2ApplicationExternalReferenceCode`, `resourcePath` | Yes — `c_<name>.everything` for each object it calls |
| `objectValidationRule` | Validation on the server for object entries | `oAuth2ApplicationExternalReferenceCode`, `resourcePath` | Yes — `c_<name>.everything` for each object it calls |
| `objectEntryManager` | Full storage backend for an object with `storageType` `function#<cet-erc>` (needs flag `LPS-135430`) | `oAuth2ApplicationExternalReferenceCode`, `resourcePath` | Yes — `c_<name>.everything` for each object it calls |
| `workflowAction` | Handler called at a Kaleo workflow action node | `oAuth2ApplicationExternalReferenceCode`, `resourcePath` | Yes — `Liferay.Headless.Admin.Workflow.everything` if it transitions the task, plus `c_<name>.everything` for each object it calls |
| `notificationType` | Custom notification channel (e.g. SMS, push) | `oAuth2ApplicationExternalReferenceCode`, `resourcePath` | Yes — `c_<name>.everything` for each object it calls |
| `captcha` | Custom CAPTCHA provider | `resourcePath` | No |
| `commercePaymentIntegration` | Custom payment gateway | `oAuth2ApplicationExternalReferenceCode`, `resourcePath` | Yes |
| `commerceShippingEngine` | Custom shipping rate calculator | `oAuth2ApplicationExternalReferenceCode`, `resourcePath` | Yes |
| `commerceTaxEngine` | Custom tax calculation engine | `oAuth2ApplicationExternalReferenceCode`, `resourcePath` | Yes |

## Configuration

These CETs register OAuth applications or portal configuration entries. No microservice or URL is required.

| Type | Purpose | Required YAML Fields | OAuth |
| --- | --- | --- | --- |
| `oAuthApplicationHeadlessServer` | Service account OAuth app used by microservice CETs | `scopes` | N/A (is the OAuth entry) |
| `oAuthApplicationUserAgent` | User delegated OAuth app for frontend CETs calling Headless APIs | `scopes` | N/A |
| `instanceSettings` | Typed OSGi configuration deployed as a `.config` file | `ddmFormFields`, `scope` | No |

## Batch

These CETs import bulk data or initialize a full site.

| Type | Purpose | Required YAML Fields | OAuth |
| --- | --- | --- | --- |
| `batch` | Headless Batch Engine data import (JSON files) | `oAuthApplicationHeadlessServer` | Yes — `Liferay.Headless.Batch.Engine.everything` |
| `siteInitializer` | Full site setup: pages, fragments, objects, roles, content | `oAuthApplicationHeadlessServer` | Yes — `Liferay.Headless.Site.everything` |

## Minimal `client-extension.yaml` Examples

### Custom Element

```yaml
<workspace-id>-my-widget:
    cssURLs:
        - css/main.css
    htmlElementName: my-widget
    name: My Widget
    portletCategoryName: category.client-extensions
    type: customElement
    urls:
        - js/main.js
```

### Global CSS

```yaml
<workspace-id>-global-css:
    name: My Global CSS
    scope: company
    type: globalCSS
    url: global.*.css
```

### Object Action Microservice

```yaml
<workspace-id>-oauth:
    .serviceAddress: localhost:8081
    .serviceScheme: http
    name: <WorkspaceId> OAuth
    scopes:
        - c_<name>.everything
    type: oAuthApplicationUserAgent

<workspace-id>-on-create:
    name: On Create Handler
    oAuth2ApplicationExternalReferenceCode: <workspace-id>-oauth
    resourcePath: /object/action/on-create
    type: objectAction
```

### Site Initializer

```yaml
<workspace-id>-site-init:
    name: <WorkspaceId> Site Initializer
    oAuthApplicationHeadlessServer: <workspace-id>-site-oauth
    siteExternalReferenceCode: <workspace-id>
    siteName: <WorkspaceId> Site
    type: siteInitializer

<workspace-id>-site-oauth:
    .serviceAddress: localhost:8080
    .serviceScheme: http
    name: <WorkspaceId> Site OAuth
    scopes:
        - Liferay.Headless.Site.everything
    type: oAuthApplicationHeadlessServer
```

## References

- `skills/liferay-managed-scaffold-client-extension/SKILL.md` and `skills/liferay-managed-guided-client-extension/SKILL.md` — the primary consumers of this card.
- `rules/liferay-managed-oauth-scopes.md` — scopes required per CET type.
- `rules/liferay-managed-site-initializer-format.md` — the `siteInitializer` CET tree.
- Client extensions: `https://learn.liferay.com/w/dxp/development/client-extensions`