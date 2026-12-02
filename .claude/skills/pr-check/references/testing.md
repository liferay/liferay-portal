# Testing Changes to PR Check

A change to this skill is prose, so reading it proves nothing. Test it by running the text against changes planted for the purpose on a branch that is never pushed. Judge the result from git and from the logs rather than from the summary a run prints.

## How Selection Works

The scripts beside [SKILL.md](../SKILL.md) apply these rules, so a run never reads them.

### Diff

```bash
MERGE_BASE=$(git merge-base HEAD "${BASE_REF}")

git diff --name-only --no-renames "${MERGE_BASE}...HEAD"
```

Keep `--no-renames`. A detected rename collapses to its new path alone and hides the old one from every validation.

### Routing

The folder a validation file sits in decides its scope. A validation sees only the changed paths its scope covers.

- **Branch.** A file in `validations/branch` checks the branch as a whole and sees every changed path.

- **Portal.** A file in `validations/portal` sees every changed path that belongs to no workspace.

- **Workspaces.** A file in `validations/workspaces` runs once for each workspace the branch changed. A workspace is a directory named `workspaces/<name>-workspace`, and every path beneath it belongs to that workspace. The validation sees those paths relative to the workspace directory.

Paths directly under `workspaces` that sit in no workspace, such as the refresh scripts, belong to the portal scope.

In every workspace other than `liferay-sample-workspace`, a changed path that `workspaces/refresh_other_workspaces.sh` regenerates is seen only by [Generated Workspace File](../validations/workspaces/generated-file.md). Such a path may change only through a refresh, and building it would only repeat what the sample workspace already checks. A path is regenerated when it does not match the regex that validation builds from the script's `--exclude` patterns. A workspace whose changed paths are all regenerated therefore runs no other workspace validation. Generated Workspace File in turn sees only regenerated paths, so it runs only for a workspace where the branch changed a regenerated path. A checkout without `workspaces/refresh_other_workspaces.sh`, such as `liferay-portal-ee`, regenerates nothing, so every changed path of a workspace goes to the other workspace validations and Generated Workspace File never runs.


### Match

Each validation in the branch and portal scopes is selected by the changed paths, relative to the repository root, that match the regex under its `## Match`. ` &! ` splits a regex into an include side and an exclude side, and a path has to match the first and not the second.

The script [select_paths.sh](../select_paths.sh) beside SKILL.md applies the routing and the regex. Given the merge base, a validation file, and, for a workspace validation, the workspace directory name, it prints the paths that the validation selects and exits 1 when it selects none. It prints a workspace validation's paths relative to the workspace.

### Module

The script [find_modules.sh](../find_modules.sh) beside SKILL.md reads paths relative to the repository root on standard input and runs from any directory inside it. For each path, it finds the module and writes one line, `<module> <path>`, such as `modules/apps/blogs/blogs-api modules/apps/blogs/blogs-api/src/main/java/Foo.java`. A **Command** that works on modules pipes its paths through it.

- **Module** is the outermost directory above the path that the path's build root builds as a project. In a workspace, that is a directory holding `bnd.bnd` or `client-extension.yaml`, the rule the workspace Gradle plugin uses. The plugin also builds themes, wars, and JavaScript portlets, which no validation selects yet. Everywhere else, it is a directory holding `bnd.bnd`, `build.xml`, `gulpfile.js`, `src/main/resources/application.properties`, or a `package.json` with a `liferayTheme` key, not counting `modules` itself, the rule the Gradle settings plugin uses. It is `-` when there is none. A module under `modules` also has a Gradle project path, the directory without `modules/` and with `:` for `/`, such as `apps:blogs:blogs-api`.

### Build Root

The build root of a changed path is its workspace directory when it belongs to a workspace, and `${REPO_ROOT}` otherwise. A validation that needs a place to search, such as a sweep for references, searches the build root of the path it is examining. Every workspace validation runs its commands from `${BUILD_ROOT}`, which is the absolute path of its workspace directory.

## Selection

When a change touches a `## Match` section, the routing, the list in `SKILL.md`, or `select_paths.sh`, resolve the paths of recent commits on the base branch and select from them twice, once with the rules on the base branch and once with the change, and account for every validation and path that differs. Include a path the change must select and one it must not, so that a broken comparison reads as a disagreement rather than as agreement. Running `select_paths.sh` on a single validation is the quickest check of what it selects, and piping a single path into `find_modules.sh` the quickest check of its module.

## Scripts

When a change touches `select_paths.sh`, the selection in `set_up_validations.sh`, or `find_modules.sh`, test it locally in a throwaway Git repository, with commit signing turned off, that plants the marker files each case needs, and compare every printed line with the line you expect. None of the scripts carries committed test cases.

For `find_modules.sh`, cover a path under `src/main`, `src/test`, `src/testIntegration`, and `src/jmh`; a `.groovy` resource; a path with a space; a nested module, which resolves to the outermost; a module deleted on the branch, which resolves through the merge base; `modules/.releng`; `modules/test/playwright`, which is no module; Poshi and `portal-web/test`; a file at the repository root; and, in a workspace, a client extension, a module, and a theme, which is no module there.

For `select_paths.sh`, cover a branch, a portal, and a workspace validation; a `## Match` with an ` &! ` exclude side; a portal validation that must not see workspace paths; the regenerated and owned paths of a workspace other than `liferay-sample-workspace`; and the three errors: a file with no `## Match`, an unknown folder, and a workspace validation without a workspace name.

For `run_static_validations.sh`, run it on a branch that selects every static validation it runs and on one that plants a finding for one of them, and confirm that it prints a line for every selected validation marked static in `SKILL.md`: `<name> PASS` for each clean one, and `<name> needs a subagent` for the planted one and for one whose **Command** it cannot run, and that it stops on a merge base that does not resolve and when `set_up_validations.sh` has written no selection. It reads the selection rather than selecting again, so run `set_up_validations.sh` first. When a change touches a static validation's **Command**, run it on the same branches, since a block that stops setting `${FINDINGS}` drops out of the script and goes back to the subagent.

For `record_run.sh`, run it with `CLAUDE_CODE_SESSION_ID` set to a finished session, and confirm that the token counts it writes to `build/pr-check/run.json` match a sum of the same transcripts made another way. Run it again with no session, and confirm that it writes `null` rather than a count.

Break each rule in a copy of the script and confirm that a case fails, so that a case that can never fail does not read as coverage.

## Commands

When a change touches a `## Command` or `## Autocommit` section, extract exactly that section, as the runner hands it to a subagent, and confirm the extract carries the change and nothing from the rest of the file. Set `${SKILL_DIR}`, `${MERGE_BASE}`, and `${VALIDATION_FILE}` the way the runner does, since a **Command** builds its paths, modules, and projects with `select_paths.sh` and has nothing to work on without them. Give the new text and the text on `master` to two subagents that know nothing about the change, with the same planted diff, and ask each for its verdict and the sentence that decided it. A change that works splits the verdicts. Identical verdicts mean the change made no difference where it is read.

When a command reimplements a rule another tool enforces, run both against the same planted cases and require them to agree, including a case that must fail on both sides. A command that crashes prints nothing, which reads as a pass, so check its exit status as well as its output.

Run every shell command in a validation under both zsh and bash. The Bash tool runs zsh on macOS, and zsh does not split an unquoted variable or command substitution into words, so under zsh a command that builds its arguments in a variable passes them to the tool as a single argument.

## Whole Runs

Run `/pr-check` from the root of a worktree that holds the planted changes, for example with `claude -p "/pr-check"`. A headless session cannot answer the question Pass 1 asks when the estimate exceeds 20 minutes, so say in the prompt to proceed without asking. Plant one change for each outcome to prove, each in its own commit, and check the verdicts against git, for example against the `<TICKET> SF` commit a formatter makes.

A branch in this repository always carries the rule change in its own diff, so a test run here also reports on the `.claude` files the change touched. That is expected.

To test the rules as the private repository runs them, copy `pr`, `pr-check`, and `pr-check-publish` from the branch holding the change into a worktree of `liferay-portal-ee` on `master-private`. The copies do not come from local `master`, so name the rules commit in the prompt.

## Measurements

A change that can alter how long a run takes or how many tokens it uses, such as a new precondition, a narrower `## Match`, or a different **Command**, comes with numbers. Run `/pr-check` twice on the same planted branch, once with the rules on the base branch and once with the change, and put both sets of numbers side by side in the pull request description. A number without its base run says nothing about the change.

For each run, record the wall time of the whole run and of each shared precondition, and the tokens the runner and every subagent used together. A headless session writes its transcript to `~/.claude/projects/<project>/<session>.jsonl` and each subagent's to `~/.claude/projects/<project>/<session>/subagents`, and the sum of the `usage` of every message across those files is the total.

Run both on an idle machine and record its load average, since a build under load can take several times as long and reads as a slower change. Start both from the same Gradle build cache, empty or full, and say which, since a full cache hides most of what a build costs.