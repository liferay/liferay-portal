---

alwaysApply: true
description: General Liferay standards, architectural principles, and rule routing for AI agents in a Liferay Workspace

---

# Liferay Workspace Rules

This file is the entry point for any AI agent operating inside this workspace. It establishes the runtime context every skill below depends on.

## Establish Context First

Before answering, identify three things:

1. **Workspace root**: the directory containing `gradle.properties` and `settings.gradle`. If neither exists, the user has not initialized a workspace; invoke the `liferay-managed-workspace-init` skill.

1. **DXP version**: read `liferay.workspace.product` from `gradle.properties`. Quarterly releases (`-Qx`) and 7.4 lines use the modern path (Client Extensions, Objects, Fragments). Versions below 7.4 use legacy OSGi modules. **This pack is the same for every release**, so a 2026.Q1 workspace reads text verified on later quarters. Each skill states a release difference where it describes the feature ("on 2026.Q1 and 2026.Q2", or a heading prefixed `DXP 2026.Q3+:`); compare it with this version before acting. A `Verified on 2026.QN` note means that the text was not verified on any earlier quarter, and `Verified on 2026.Q2.7` means that it was verified on that patch only. "From source" means that the text was read from the master source, not run.

1. **Bundle state**: the `bundles` directory exists when `blade server init` has run. The Tomcat install lives at `bundles/tomcat*`. The active HTTP port is the `port` attribute on the `<Connector protocol="HTTP/1.1">` element in `bundles/tomcat*/conf/server.xml`. The default is 8080.

## Project Paths

| Purpose | Path |
| --- | --- |
| Client extensions | `client-extensions` |
| OSGi modules | `modules` |
| Themes | `themes` |
| Per environment properties | `configs/{common,local,dev,uat,prod,docker}` |
| Runtime OSGi configs | `bundles/osgi/configs` |
| Logs | `bundles/tomcat*/logs/catalina.out` and `bundles/logs/liferay.<YYYY-MM-DD>.log` |
| Deployed bundles | `bundles/osgi/modules` and `bundles/osgi/client-extensions` |

`configs/common` holds shared settings. `configs/local` is the default for development. The promotion order is `local` to `dev` to `uat` to `prod`.

## Tooling

Use Blade as the primary CLI. Prefer `blade gw <task>` over invoking Gradle directly; this guarantees that the workspace Gradle wrapper is used. The key commands are:

- `blade init` to scaffold a workspace
- `blade server init` to download the bundle
- `blade server start --tail` to start Tomcat and tail the log
- `blade gw deploy` to package and deploy a module or client extension
- `blade gw tasks` to list available Gradle tasks

## AI Agent Guidelines

- **CLI capability check**: before using a CLI tool to scaffold or initialize a project, verify what it supports (e.g., `blade --help`, `blade <command> --help`) rather than assuming. Do not assume a command supports a given task without checking first.
- **Parallel execution**: when tailing logs during deployment, run the deploy command as a nonblocking background process so log watching can happen concurrently. Use whatever background execution mechanism your tool provides.
- **Verification**: success is defined by runtime activation (`STARTED` log status), not just a successful command exit code.

## Server Restarts — Ask Once per Session

Stopping a running Liferay server interrupts the user: sessions end, open editors lose work, and the MCP connection drops without reconnecting. The **user** therefore decides how restarts are handled, once per session.

**Covered:** any stop, restart, or kill of a running Tomcat or Liferay container — `shutdown.sh`/`startup.sh`, `blade server stop`, `docker compose down`/`restart`. It also covers anything that requires one, such as clearing `bundles/osgi/state`. **Not covered:** starting a server that is not running, when the user asked for it or a setup skill calls for it.

**The first time a restart is needed in a session**, stop and ask which behavior the user wants for the rest of the session:

1. **Confirm each time.** Before every restart, say what changed and why, then wait for a yes.

1. **Permission to restart.** Restart when needed without asking again, but still say what is being restarted and why, before doing it.

Keep the answer for the current session only. Do not write it to a file or to memory unless the user asks. A new session asks again.

Whatever the choice:

- **Check that a restart is really needed first.** Many changes take effect live (a flag toggled in the Feature Flags UI, OSGi `.config` files, CET redeploys). A change that did not work is more often the wrong endpoint or a stale zip than a missing restart. A Deprecation flag that a new database stored as off is not changed by a restart either (`rules/liferay-managed-feature-flags-catalog.md`).
- **Never stop a process this session did not start** — another workspace holding port 8080, for example — without asking, even under permission 2.
- **Every environment except local always needs confirmation** (dev, UAT, prod, Liferay Cloud), whatever was chosen; see `liferay-managed-production-standards`.
- **After any restart,** wait for the server to answer, then prompt the user to reconnect MCP if it is in use (`skills/liferay-managed-mcp-server/SKILL.md`).

Skills that restart the server (`liferay-managed-feature-flags`, `liferay-managed-deploy-and-verify`, `liferay-managed-build-site`, `liferay-managed-workspace-init`, `liferay-managed-manage-environments`) apply this policy instead of restarting on their own.

## Preflight Rule for New Code Generation

Before writing the **first line** of any artifact below, load its skill. Load it every time, and before authoring rather than after something fails. Glob based autoloading does not fire on an empty workspace, so nothing else will surface these.

| About to Author | Load First |
| --- | --- |
| Object definition, field, picklist, relationship | `liferay-managed-manage-objects` |
| Object action, notification template, workflow | `liferay-managed-manage-object-logic` |
| Page, `page-definition.json`, navigation menu | `liferay-managed-manage-pages` |
| Fragment (`fragment.json`, `index.html`) | `liferay-managed-scaffold-fragment` |
| Theme, style book, master page | `liferay-managed-theme-and-design` |
| Any `client-extension.yaml` | `liferay-managed-scaffold-client-extension` |
| Role, or any `resource-permissions.json` grant | `liferay-managed-manage-roles-permissions` |
| Commerce product or SKU | `liferay-managed-commerce-catalogs` |
| Form Container, or a form that saves to an object | `liferay-managed-manage-form-containers` |
| Data Set definition or Data Set fragment | `liferay-managed-manage-data-sets` |
| `Analytics.track` call or segment lookup | `liferay-managed-manage-analytics` |

Most real tasks match two or more rows — load all of them. Skipping one is not the smaller risk: much of what these skills document are failures that are **silent**, where the build succeeds and the defect only shows later, and the skill is the only place that behavior is written down. Reading portal source instead is not a substitute — the source shows what the code does, not which of its behaviors have already cost someone a day.

If a skill turns out to be wrong or to omit the answer, fix the skill as part of the task rather than working around it locally.

## Deliver Through Client Extensions

What you build is delivered as the workspace's client extension projects, not as changes to the running portal. Anything that belongs to the site or the instance you hand over goes into a client extension:

- **The `siteInitializer` tree** for the site and what it holds: pages, master pages, style books, fragments, navigation menus, objects and their fields, picklists, relationships and seed entries, notification templates, workflow definitions, roles, and permissions (`rules/liferay-managed-site-initializer-format.md`).
- **A `batch` CET** for company level data with no site of its own, and for object actions.
- **A `frontend` CET** for the theme, favicon, and global CSS or JS, bound from the master page's `settings`.
- **A `microservice` CET** for logic that runs outside the portal.

Deploy the client extension and confirm the result on the running portal. A change made over REST, through an MCP write, or in the UI exists only in that one database: the next reprovision or a fresh environment loses it, and nobody can review it.

Use REST, MCP writes, and the UI on the live instance only for:

- reading state and verifying what a deploy did;
- test or scratch data that is not part of the deliverable;
- the settings no client extension can carry. Each skill names them where they come up, for example `skills/liferay-managed-theme-and-design/SKILL.md` → "Mark It as the Site Default".

When a live change is unavoidable, script it next to the client extension, run it after each deploy, and tell the user it is a step that follows deployment. A REST example in a skill shows an API's shape; when the skill also shows a client extension route, take that route. Fix a defect in the client extension and redeploy, never on the live instance alone.

## MCP Server

Liferay provides an MCP server for AI agent integration, gated by a feature flag and available in specific DXP versions. When present and enabled, prefer MCP over raw `curl` for reading and verifying content, pages, and objects, and for the live operations "Deliver Through Client Extensions" allows. See `skills/liferay-managed-mcp-server/SKILL.md` for setup, transport details, version requirements, and quirks.

## Skill Router

Every skill lives under `skills` and owns one workflow. Match the user's intent to a skill below and load it on demand — even in an empty workspace (see the Preflight Rule above).

The prefix `liferay-managed` is reserved for skills and rules managed by Liferay and must not be modified. Custom skills and rules created by the user must not use the prefix `liferay-managed`.

| User Intent | Skill |
| --- | --- |
| First time user: a guided first run creating a workspace and starting the server | `liferay-managed-initial-setup-guide` |
| Set up, initialize, or repair a workspace and bundle | `liferay-managed-workspace-init` |
| Check, prompt for, or enable a required feature flag | `liferay-managed-feature-flags` |
| Deploy a target and confirm it started | `liferay-managed-deploy-and-verify` |
| Set up the MCP server or diagnose an MCP call | `liferay-managed-mcp-server` |
| Enforce production readiness on code bound for a nonlocal environment | `liferay-managed-production-standards` |
| Create or change an object definition, field, relationship, picklist, or validation | `liferay-managed-manage-objects` |
| Add object business logic — actions, workflows, notifications | `liferay-managed-manage-object-logic` |
| Create the OAuth application a client extension needs, or call a CET from browser code | `liferay-managed-setup-oauth` |
| Back an object with an external REST, database, or SaaS data source | `liferay-managed-integrate-external-data` |
| Build a page fragment or reusable page component | `liferay-managed-scaffold-fragment` |
| Build a form field fragment that binds to an object field | `liferay-managed-scaffold-form-fragment` |
| Create pages, navigation, SEO, or page and display templates | `liferay-managed-manage-pages` |
| Change the theme, colors, fonts, master page, or style book | `liferay-managed-theme-and-design` |
| Build a React based Custom Element widget | `liferay-managed-react-custom-elements` |
| Scaffold any client extension type | `liferay-managed-scaffold-client-extension` |
| Walk a beginner through a first client extension | `liferay-managed-guided-client-extension` |
| Create roles or grant permissions on objects, pages, or sites | `liferay-managed-manage-roles-permissions` |
| Manage environment configs, promote to UAT, or capture a site initializer | `liferay-managed-manage-environments` |
| Manage Commerce catalogs, products, SKUs, or B2B accounts | `liferay-managed-commerce-catalogs` |
| Build a form that creates or edits an object entry, or fix one that renders nothing | `liferay-managed-manage-form-containers` |
| Show object entries as a table, list, or cards with filters, sort, and row actions | `liferay-managed-manage-data-sets` |
| Connect DXP to Analytics Cloud / LDP, track a custom event, read real time segments, or verify an event in an Event Analysis | `liferay-managed-manage-analytics` |
| Deploy and operate a Liferay Cloud (LXC) project via `lcp` | `liferay-managed-manage-cloud-project` |
| Build an entire site experience from one prompt (orchestrator; calls the others) | `liferay-managed-build-site` |
| Author a new workspace skill from source code or a spec doc | `liferay-managed-author-skill` |
| Commit a workspace skill to liferay-portal | `liferay-managed-commit-skill` |

Site building is **site initializer first**: the `siteInitializer` CET tree is the single source of truth. Build by triggering the initializer, then iterate by editing the source tree and applying each change live (theme, objects, fragments) or by firing the initializer again with a clean redeploy, which updates the existing site (pages). Reprovision only to remove pages. See `rules/liferay-managed-site-initializer-format.md`.

## Reference Cards

Reference cards under `rules` hold the data skills look up. Skills cite the card path explicitly. A card with `paths` frontmatter loads on its own once you read or edit a file it covers; until then, read it from `.claude/rules/<card>` when a skill cites it or the list below names the topic. A card states the **fact** and routes to the skill that holds the **procedure** — read the card, then load the skill it names.

- `rules/liferay-managed-client-extension-types.md` — client extension types, their YAML, and which types may share a project
- `rules/liferay-managed-feature-flags-catalog.md` — flag table with defaults and dependencies
- `rules/liferay-managed-guest-access.md` — what an anonymous visitor can and cannot read; read before building anything public
- `rules/liferay-managed-headless-apis.md` — REST modules, base URIs, and OAuth scopes
- `rules/liferay-managed-oauth-scopes.md` — `Liferay.*` scope strings for `oAuthApplicationHeadlessServer` blocks in CET scaffolding
- `rules/liferay-managed-object-actions-catalog.md` — triggers, conditions, and action types
- `rules/liferay-managed-page-types.md` — page types and their applicable APIs
- `rules/liferay-managed-site-initializer-format.md` — site initializer directory tree and per entity file formats

## Information Sources

The authoritative documentation is [learn.liferay.com](https://learn.liferay.com); search `site:learn.liferay.com <topic>` to find a topic.

The Liferay Portal source code at [github.com/liferay/liferay-portal](https://github.com/liferay/liferay-portal) is canonical for architectural patterns and code samples; working client extension examples live at [workspaces/liferay-sample-workspace/client-extensions](https://github.com/liferay/liferay-portal/tree/master/workspaces/liferay-sample-workspace/client-extensions).