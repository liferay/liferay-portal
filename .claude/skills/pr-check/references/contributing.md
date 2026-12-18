# Contributing to PR Check

Read this before you add or change a validation, a script, or a rule in `SKILL.md`. It says how a run works, how a validation is written, how the scripts select the validations a branch needs, and how to prove a change works before you send it. `SKILL.md` is read on every run, so anything only a contributor needs belongs here rather than there.

## How a Run Works

A run takes four steps, which **Steps** in `SKILL.md` lists:

1. [set_up_branch.sh](../set_up_branch.sh) checks that the branch is a clean feature branch, rebases it onto the latest base branch, checks that `ci:forward` can merge it, names the run for `record_run.sh`, and prints the commit messages for the wording check. A branch that already holds commits of the forward target that the base branch lacks is rebased onto the forward target instead, and its diff is taken against that, which `${BASE_REF}` records. The script takes the `liferay-portal-ee` `master-private` settings only when a remote points at that repository and the branch shares history with local `master-private`. It takes the `liferay-portal-ee` `master` settings when `upstream` points at that repository, or when a remote points at it and none points at `liferay-portal`, since both repositories share the history of `master`. It fetches the forward target from a remote that points at it before trying its public URL, because `brianchandotcom/liferay-portal-ee` is private. When it finds a remote for the base, it refuses a branch that shares no history with the base or adds more than 500 commits over it, since such a branch did not start from the base. It looks for the base branch on `upstream` first, then on any remote that points at the repository. With neither, it rebases nothing and runs neither check, and it stops unless the branch already sits on the local base branch.

1. [set_up_validations.sh](../set_up_validations.sh) selects the validations the diff needs, writes the sections each one runs, and runs the shared builds they need.

1. Each selected validation runs in a `pr-check-validation` subagent, defined in [pr-check-validation.md](../../../agents/pr-check-validation.md), apart from what [run_static_validations.sh](../run_static_validations.sh) and [run_validation_scripts.sh](../run_validation_scripts.sh) decide alone.

1. The runner writes the Results Summary, and [record_run.sh](../record_run.sh) records what the run cost for the hidden marker the `pr` and `pr-check-publish` skills write.

Pass 2 in `SKILL.md` groups the validations that still need a model into as few subagents as it can. One runs those from **Instance Wrapper Build** through **PR Reviewer** that have no script, one runs the static validations that `run_static_validations.sh` hands back, and one runs the rest, including those whose script stopped. Each subagent costs the runner a request to dispatch it and another to read its result, so keep a new validation in these batches rather than giving it a subagent of its own.

The four scripts the runner calls to set up and run validations, `run_static_validations.sh`, `run_validation_scripts.sh`, `set_up_branch.sh`, and `set_up_validations.sh`, exit 0 to continue and 1 to stop. On 1, such a script prints a message that says why it stopped and, where there is one, what to do next, and the runner stops the run and relays it. Keep that contract when you change one, so the runner never has to read an exit code for its meaning. A script beside a validation follows a different contract, which **Writing a Script** describes.

A run keeps its working files under `${REPO_ROOT}/build/pr-check`, which `.gitignore` covers:

- `pr-reviewer` holds PR Reviewer's verdicts, which `record_run.sh` reads for its token count. Only the verdicts newer than `run-id.txt` count, so a run that skips PR Reviewer never inherits the previous run's tokens.

- `run-id.txt` holds the run ID that `set_up_branch.sh` printed as `pr-check run <id>`, which `record_run.sh` uses to find the transcript of the run.

- `run.json` holds what `record_run.sh` recorded for the run alone, which is the tested SHA, the minutes, the model, a hash of the skill, and the tokens of the runner, the subagents, and PR Reviewer. `hash_skill.sh` hashes the list of the Git blob SHA and path of every file in the skill, sorted by path, so `set_up_branch.sh` and the webhook can compute the same hash for the skill on `master` from a single GitHub tree request. Keep `set_up_branch.sh`, `record_run.sh`, and the webhook on that one definition. The runner is the transcript whose tool result first held the `pr-check run` line, which is a subagent when pr-check runs inside one. The run starts at the request that made that tool call, and `minutes` counts from there. `tokens.main` counts the runner's requests from there on, `tokens.subagents` counts the subagents the runner started from there on, including any it started for something other than pr-check, and `model` is the runner's model on its last request. A figure is `null` when `record_run.sh` cannot find the run in the transcripts.

- `sections/<folder>/<validation file name>` holds the **Command** and **Autocommit** sections of each validation, which is all its subagent reads.

- `selection.txt` holds a line for every validation the **Skipped Validations** setting leaves in, selected or not, once for each changed workspace for a workspace validation, and the **Preconditions** and **Time Estimate** sections of each selected one.

- `shared-preconditions` holds a log for each command the shared builds run.

- `static-validations` holds the script and the error output of each static validation that `run_static_validations.sh` ran.

- `<validation>` holds the logs of each validation that builds, as **Logs** in `pr-check-validation.md` describes, and the logs and lists of its script, when it has one. A workspace validation keeps its logs in `<validation>/<workspace>`.

## Writing a Validation

### Where It Goes

Put each validation in its own Markdown file. The folder decides what the validation sees, as **Routing** below describes:

- `validations/branch` sees every changed path and checks the branch as a whole.

- `validations/portal` sees every changed path outside a workspace.

- `validations/workspaces` runs once for each workspace the branch changed and sees that workspace's paths.

Add the file to the numbered list under **Pass 2: Execute** in `SKILL.md`. The list is the order the validations run in, so place it by what it depends on: drift first, then formatting, then build, then tests. A validation that is not in the list is still selected, since `set_up_validations.sh` reads every file in the folder, but nothing runs it, so it stays `NOT RUN` and fails the run.

A validation can also carry a script beside it that decides it without a model, as **Writing a Script** describes.

Mark the entry `(static)` when the validation needs no build, no shared precondition, and no commit. `run_static_validations.sh` then runs its **Command** without a model when the **Command** is a single block that sets `${FINDINGS}`, and otherwise hands it to the one subagent that every static validation shares. Either way it costs far less than a subagent of its own.

### Sections

Start the file with a `# <Name>` heading and one paragraph saying what the validation catches and why it matters. Then add these sections, in this order:

- **`## Source Formatter Candidate`** marks a validation that stands in for a Source Formatter check until the check lands. It names the check and, once they exist, its pull request and ticket, and says to delete the validation and its entry in `SKILL.md` once the check lands.

- **`## Match`** (required) is the regex that decides which changed paths select the validation. Write it on one line, in backticks, after a blank line, since `select_paths.sh` reads only that line and strips its first and last character. ` &! ` splits it into an include side and an exclude side. Keep it as narrow as the check needs, since every path it matches costs a run.

- **`## Preconditions`** names the shared builds the validation needs, one per line as `- <Name>`. The names are **Portal Classpath**, **Portal Snapshots**, and **SDK**, which **Shared Preconditions** in `SKILL.md` describes. `set_up_validations.sh` runs each one once before any validation starts and stops the run on a name it does not know, so the **Command** never performs that setup itself. A new shared build needs a change to `set_up_validations.sh` as well.

- **`## Command`** (required) is what the subagent runs and how it judges the result. It is all the subagent sees besides **Autocommit**, so it must say which result to report in each case and what note to return. Build paths, modules, and projects with `select_paths.sh` and `find_modules.sh` rather than from lists of your own.

- **`## Autocommit`** says what to stage and the commit title to use when the validation repairs the tree. Leave it out when the validation only reads, and `set_up_validations.sh` writes one saying that no commit is made.

- **`## Notes`** holds what a reader of the file needs and no run reads, such as why the validation sits where it does in the list. The runner never opens a validation file, and the subagent sees only **Command** and **Autocommit**.

- **`## Checklist`** holds a fenced list of checkbox items for the pull request, such as `- [ ] Baseline`. Some validations carry one, and no script or run reads it.

- **`## Time Estimate`** (required) is how long a run takes, such as `~1 min.` or `~10-30 sec (static, no build).`, which Pass 1 sums to decide whether to ask the developer before starting.

### Writing the Command

The subagent sees the **Command** and **Autocommit** sections and nothing else from the file, so write them to stand alone. The runner gives it these values and tells it which shared preconditions ran and that they are satisfied. A **Command** uses no other value, apart from one it reads from the environment for itself, as PR Reviewer reads `LIFERAY_PR_REVIEWER_HOME`:

- `${BASE_BRANCH}`, the branch the pull request targets, such as `master`.

- `${BUILD_ROOT}`, for a workspace validation, the absolute path of its workspace directory, which its commands run from.

- `${MERGE_BASE}`, the commit the diff is taken from.

- `${REPO_ROOT}`, the root of the checkout.

- `${SKILL_DIR}` and `${VALIDATION_FILE}`, for a branch or portal validation, the absolute paths of the skill and of the validation file, which `select_paths.sh` needs.

- `${SOURCE_SHA}`, the **Rules Commit** setting, which is the commit the skill and its validations were read from.

- `<TICKET>`, the ticket from the branch name, which the **Autocommit** section writes into its commit title.

The subagent follows the rules in `pr-check-validation.md`, so a **Command** does not repeat them. In short, it runs every command in the foreground, keeps a log per build under `${REPO_ROOT}/build/pr-check/<validation>`, judges from the whole log rather than its tail, returns the decisive lines verbatim, and reports a nonzero exit as `FAIL` unless the log shows that the run could not proceed. Say in the **Command** when one of its own cases calls for something else, such as a `NOT VERIFIED` on a known message.

A static **Command** that `run_static_validations.sh` can run alone is one fenced `bash` block holding a line that is exactly `FINDINGS=$(`, which ends by printing the findings with `printf '%s' "${FINDINGS}"`. The script prints `<name> PASS` when the output is empty and the block wrote nothing to standard error, and `<name> needs a subagent` otherwise, so say after the block how to judge each finding. The script does not check for the `printf`, so a block without it passes on every diff. Judge from `${FINDINGS}` and never from an exit status, since a loop's status is whatever its last iteration left behind. The script runs the block under `bash` from `${REPO_ROOT}`, with standard input from `/dev/null`, and exports only `${MERGE_BASE}`, `${SKILL_DIR}`, and `${VALIDATION_FILE}`, so such a block uses no other value. It keeps the block and its error output in `build/pr-check/static-validations` as `<validation>.sh` and `<validation>.err`.

Run the commands from `${REPO_ROOT}`, or from `${BUILD_ROOT}` in a workspace, since `select_paths.sh` prints paths relative to it. Use `command grep` rather than `grep`, since some shells route `grep` to a function with its own defaults. Write nothing outside the log directory, and restore any tracked file a build rewrote as a side effect.

### Writing a Script

A branch or portal validation whose **Command** is mostly mechanical, such as a build whose result needs no reading, can carry a script that decides it without a model. Name the script after the validation file, with underscores in place of hyphens, such as `per_module_compile.sh` beside `per-module-compile.md`. [run_validation_scripts.sh](../run_validation_scripts.sh) finds it by that name and runs it once the first batch has returned, in the order of the list in `SKILL.md`. A validation from **Instance Wrapper Build** through **PR Reviewer** therefore leaves the first batch once it has a script, as **Service Builder** has, so that it runs after PR Reviewer's fixes. Give a workspace validation no script, since it runs once for each workspace and `run_validation_scripts.sh` never finds it selected.

A script takes the merge base as its only argument. It sources [_common.sh](../_common.sh) and calls `_set_up`, which sets `${MERGE_BASE}`, `${REPO_ROOT}`, `${SKILL_DIR}`, and `${VALIDATION_FILE}`, and empties `${LOG_DIR}`, which is `${REPO_ROOT}/build/pr-check/<validation>`. Reuse the helpers there rather than writing your own. `_get_changed_files` prints the paths `select_paths.sh` selects, `_get_modules` turns paths on standard input into modules, `_get_changed_modules` prints the modules under `modules` that the selected paths belong to, `_get_gradle_paths` turns modules into Gradle project paths, `_get_consumer_files` finds the files that use a Java type, `_join_lines` joins lines into a comma separated list for a note, `_is_selected` says whether a portal validation was selected, and `_commit_changes` makes an **Autocommit** commit. `_commit_changes` takes the `git add` argument, such as `--update` or `--all`, and the title without the ticket, and it fails without committing when the branch name holds no ticket, so follow it with `|| return 1`.

The script follows the steps of the **Command** and **Autocommit** that need no judgment, and stops at the first one that does:

- When it decides, it prints the result and exits 0. The result is a bare `PASS` or `NOT APPLICABLE`, or a result with a note of one sentence, such as `NO COVERAGE: No unit test covers Foo.` or `PASS: Compiled 12 of 30 consumers.`, as **Results** describes, or a result with a qualifier, such as Baseline's `PASS (baseline-all + ...)`. It prints nothing else but the lines its note introduces, such as the violations under Source Format's `FAIL`, since `run_validation_scripts.sh` publishes its whole output after the name.

- When a step needs judgment, such as a failed build, a log that does not match a known case, or a result the **Command** leaves to the subagent, it returns 1 and prints nothing. `run_validation_scripts.sh` prints `<name> needs a subagent`, and the validation runs from its **Command** in the second batch, as if it had no script.

A stop is not a failure. The subagent runs the validation again from the start and reaches its own result, so a script that stops whenever it is unsure costs time but never a wrong result, while a script that decides a case it should not reports a wrong one. Stop on anything the **Command** does not describe.

Before a stop, undo any change the script made that would change what the subagent finds. The subagent clears `${LOG_DIR}` and builds again, so it never reads what the script tried, and a repair the script left behind reads to it as the branch's own. A change the subagent's own run makes again, such as a formatter's repairs or regenerated files, can stay. `baseline.sh` restores the `bnd.bnd` and `packageinfo` repairs of `baseline-all` before it stops for this reason, since otherwise the subagent's own `baseline-all` would find nothing to report.

Write the output of each build and each list the script builds to a file in `${LOG_DIR}`, such as `check.log` or `changed-files.txt`, and test the file, so that each `if` tests one thing and the developer can read what the script did. Keep `.log` for a command's raw output and `.txt` for a list the script reads back, and keep hyphens in those names and underscores in the names of scripts.

Change the script in the same commit as its **Command** and **Autocommit**, and say under **Notes** in the validation file that the script carries out those steps, since the two must reach the same results. A change to either comes with the tests in **Validation Scripts** below.

### Results

A **Command** reports one of the five results that `pr-check-validation.md` defines. Choose with care, because only `FAIL` blocks:

- `FAIL` means the change has a real defect.

- `NO COVERAGE` means nothing could ever check the change. Report it rather than `PASS` when the command cannot fail on any content of the diff.

- `NOT APPLICABLE` means the work set came out empty.

- `NOT VERIFIED` means the check could have run and this run did not.

- `PASS` means the validation examined the change and found nothing wrong.

`FAIL`, `NO COVERAGE`, and `NOT VERIFIED` carry a note of one short sentence naming what failed or what went unexamined. `NOT APPLICABLE` carries none, since the Results Summary moves it out of the table onto a single line. A `PASS` carries one only when the run left something unexamined. The note is published verbatim on the pull request, so leave out why a gap is acceptable and how the run went.

A selected validation that never ran stays in the table as `NOT RUN` and fails the run, so a validation cannot drop out of a run unnoticed.

### Autocommits

A subagent commits only where the **Autocommit** section says to, and only on a `FAIL` or a `PASS`, so a formatter's repairs are kept even when an unfixable violation blocks the branch. The commit title is the whole message, with no body and no attribution.

A validation that autocommits runs with nothing else writing to the working tree, since `git add --all` cannot tell its repair from another validation's. A commit can widen the diff, as Baseline's `packageinfo` and `bnd.bnd` repairs do, and the runner then selects again and runs whatever is newly selected and has not already run. When a new validation's commit can add a path the branch did not change, name it beside Baseline in that rule in **Pass 2: Execute** of `SKILL.md`, since the runner never reads the validation file.

### Ownership

Some validations need an owner's approval to change. Shuyang Zhou approves every change to **Baseline**, as its file says. Check the top of a validation for such a line before you change it.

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

In every workspace other than `liferay-sample-workspace`, a changed path that `workspaces/refresh_other_workspaces.sh` regenerates is seen only by [Generated Workspace File](../validations/workspaces/generated-file.md). Such a path may change only through a refresh, and building it would only repeat what the sample workspace already checks. A path is regenerated when it does not match the regex `select_paths.sh` builds from the script's `--exclude` patterns. A workspace whose changed paths are all regenerated therefore runs no other workspace validation. Generated Workspace File in turn sees only regenerated paths, so it runs only for a workspace where the branch changed a regenerated path. A checkout without `workspaces/refresh_other_workspaces.sh`, such as `master-private`, regenerates nothing, so every changed path of a workspace goes to the other workspace validations and Generated Workspace File never runs.

On `master`, `set_up_validations.sh` skips the workspace Source Format, since the branch Source Format already formats every changed file, workspace files included. When the base branch is `master-private`, it skips the branch Source Format and every validation under `validations/portal` instead, since that branch has no `portal-impl`, and the workspace Source Format formats each changed workspace, as CI's `ci:test:sf` does there.

### Match

Each validation in the branch and portal scopes is selected by the changed paths, relative to the repository root, that match the regex under its `## Match`. ` &! ` splits a regex into an include side and an exclude side, and a path has to match the first and not the second. A workspace validation's regex also runs on the path relative to the repository root, before `select_paths.sh` strips the workspace directory, so anchor it on `/` rather than `^`.

The script [select_paths.sh](../select_paths.sh) beside `SKILL.md` applies the routing and the regex. Given the merge base, a validation file, and, for a workspace validation, the workspace directory name, it prints the paths that the validation selects and exits 1 when it selects none. It prints a workspace validation's paths relative to the workspace.

### Module

The script [find_modules.sh](../find_modules.sh) beside `SKILL.md` takes the merge base as its argument, reads paths relative to the repository root on standard input, and runs from any directory inside it. It reads a deleted module's marker files from the merge base. For each path, it finds the module and writes one line, `<module> <path>`, such as `modules/apps/blogs/blogs-api modules/apps/blogs/blogs-api/src/main/java/Foo.java`. A **Command** that works on modules pipes its paths through it.

- **Module** is the outermost directory above the path that the path's build root builds as a project. In a workspace, that is a directory holding `bnd.bnd` or `client-extension.yaml`, the rule the workspace Gradle plugin uses. The plugin also builds themes, wars, and JavaScript portlets, which no validation selects yet. Everywhere else, it is a directory holding `bnd.bnd`, `build.xml`, `gulpfile.js`, `src/main/resources/application.properties`, or a `package.json` with a `liferayTheme` key, not counting `modules` itself, the rule the Gradle settings plugin uses. It is `-` when there is none. A module under `modules` also has a Gradle project path, the directory without the leading `modules` and with `:` for `/`, such as `apps:blogs:blogs-api`.

### Build Root

The build root of a changed path is its workspace directory when it belongs to a workspace, and `${REPO_ROOT}` otherwise. A validation that needs a place to search, such as a sweep for references, searches the build root of the path it is examining. Every workspace validation runs its commands from `${BUILD_ROOT}`, which is the absolute path of its workspace directory.

## Testing a Change

A change to this skill is prose, so reading it proves nothing. Test it by running the text against changes planted for the purpose on a branch that is never pushed. Judge the result from git and from the logs rather than from the summary a run prints.

Work in a directory of your own, and keep there a copy of the skill as it stands on the base branch, so that every check runs once with the base rules and once with the change:

```bash
WORK_DIR=$(mktemp -d)

mkdir -p "${WORK_DIR}/base"

git archive "${MERGE_BASE}" .claude | tar --directory "${WORK_DIR}/base" --extract
```

Make every throwaway repository with `git init` under `${WORK_DIR}` and commit with `git -c commit.gpgsign=false commit`.

### Selection

When a change touches a `## Match` section, the routing, the list in `SKILL.md`, a validation's folder, or `select_paths.sh`, compare what the base rules and the change select over the paths of recent commits:

1. Collect the paths that the last 200 commits of the base branch changed:

	```bash
	git log --format= --max-count=200 --name-only --no-renames "${MERGE_BASE}" | sort --unique > "${WORK_DIR}/paths.txt"
	```

1. Add a path the change must now select and a path it must not select, so that a comparison that broke reads as a difference rather than as agreement.

1. Plant every path as an empty file in a throwaway repository, in a commit after an empty first commit. Copy in `workspaces/refresh_other_workspaces.sh` as well, since `select_paths.sh` reads it.

1. From inside that repository, run `set_up_validations.sh` once from the base copy and once from the change, with the first commit as the merge base, and keep a copy of the lines each run prints, since `selection.txt` names each file by its absolute path and so differs between the two copies on every line. A run that selects a validation with a precondition then stops at the shared builds, which the repository cannot run. For every validation selected in either one, run `select_paths.sh` from both and compare the paths it prints.

Account for every validation that selects differently. A difference in a validation whose `## Match` and folder the change leaves alone is a defect. Running `select_paths.sh` on a single validation is the quickest check of what it selects, and piping a single path into `find_modules.sh` the quickest check of its module.

### Scripts

When a change touches a script, test it in a throwaway repository that plants the marker files each case needs, and compare every line the script prints, from the base copy and from the change, with the line you expect. None of the scripts carries committed test cases. Run each under the macOS `/bin/bash`, which is 3.2, as well as a current one, since a developer may have no other.

For `find_modules.sh`, cover:

- A file at the repository root.

- A module deleted on the branch, which resolves through the merge base.

- A nested module, which resolves to the outermost.

- A path under `src/main`, `src/test`, `src/testIntegration`, and `src/jmh`.

- A `.groovy` resource and a path with a space.

- In a workspace, a client extension, a module, and a theme, which is no module there.

- `modules/.releng`.

- `modules/test/playwright`, which is no module.

- Poshi and `portal-web/test`.

For `record_run.sh`, build a fixture `CLAUDE_CONFIG_DIR` with a session file at `projects/<project>/<session>.jsonl` and, for each subagent, `<session>/subagents/agent-<id>.jsonl` beside an `agent-<id>.meta.json` that holds `parentAgentId` when the subagent is below depth 1. Give every request a unique `requestId` and print `pr-check run <id>` in a tool result, in the transcript of the runner, right after the assistant entry that holds its `tool_use`. Run it with `CLAUDE_CODE_SESSION_ID` set to the fixture session from a temporary repository whose `build/pr-check/run-id.txt` holds that ID, under `/bin/bash`, and confirm that the figures in `build/pr-check/run.json` match a hand sum for each of these cases:

- A top level session that runs pr-check twice counts only the second run, and only the subagents started after it.

- A subagent runner counts its own requests from the run on and its own subagents started after that, and leaves out its requests before the run and its subagents started before it.

- A subagent runner stays the runner when the parent's transcript also holds the `pr-check run` line, in the result of an Agent call the parent made before the run started, since the runner's own tool result holds the line first.

- A runner that ran `set_up_branch.sh` in the background starts at the request whose Read or TaskOutput result first held the `pr-check run` line.

- Two subagent runners at once, run from two checkouts with their own `run-id.txt`, never count each other's requests or subagents.

- A session with no `subagents` directory writes `0` for `tokens.subagents` and prints nothing on stderr.

- With no session, no `run-id.txt`, or a run ID that no transcript holds, it writes `null` for `minutes`, `model`, `tokens.main`, and `tokens.subagents` rather than a count.

- A PR Reviewer verdict older than `run-id.txt` is not counted, and a newer one is.

For `run_static_validations.sh`, run it after `set_up_validations.sh` on a branch that selects every static validation and on one that plants a finding for one of them. Confirm that it prints a line for every selected validation marked static in `SKILL.md`, which is `<name> PASS` for each clean one, and `<name> needs a subagent` for the planted one and for one whose **Command** it cannot run. Confirm too that it stops on a merge base that does not resolve and when no selection exists. When a change touches a static validation's **Command**, run it on the same branches, since a block that stops setting `${FINDINGS}` drops out of the script and goes back to a subagent.

For `run_validation_scripts.sh`, run it after `set_up_validations.sh`, and confirm that it prints a line for each selected validation with a script, in the order of the list in `SKILL.md`, and none for a validation that was not selected or has no script. Confirm too that it stops when no selection exists.

For `select_paths.sh`, cover:

- A branch, a portal, and a workspace validation.

- A `## Match` with an ` &! ` exclude side.

- A portal validation, which must not see workspace paths.

- The regenerated and owned paths of a workspace other than `liferay-sample-workspace`.

- The five errors, which are a merge base that does not resolve, a file with no `## Match`, an unknown folder, a workspace validation without a workspace name, and a `refresh_other_workspaces.sh` with no `--exclude` pattern.

For `set_up_branch.sh`, cover a detached `HEAD`, a dirty working tree, a branch behind the base, a rebase that conflicts, a branch that `ci:forward` would refuse, a branch that changes nothing, a branch that shares no history with the base, a branch that adds more than 500 commits, and a source file hidden by an ignore rule outside the repository. For the `liferay-portal-ee` settings, cover these checkouts. A clone of `liferay-portal` with an extra remote for `liferay-portal-ee` and a branch from `master` takes the `liferay-portal` settings, with or without a local `master-private` that shares no history with the branch. A clone of `liferay-portal-ee` with a branch from `master-private` takes the `master-private` settings. A clone of `liferay-portal-ee` with a branch from `master` takes the `liferay-portal-ee` `master` settings, both with and without a remote for `brianchandotcom/liferay-portal-ee`, and so does a checkout whose only Liferay remote is `liferay-portal-ee` under a name other than `upstream`, and one whose `upstream` is `liferay-portal-ee` beside a remote for `liferay-portal`. Name the bare repositories `liferay/liferay-portal.git`, `liferay/liferay-portal-ee.git`, and so on, since the script picks the settings from the remote URLs. Make the remotes bare repositories under `${WORK_DIR}` and set `GIT_ALLOW_PROTOCOL=file`, so that no case reaches the network, and confirm the `BASE_BRANCH`, `FORWARD_TIP`, and `REPOSITORY` each one prints, or its stop. Point each forward target at a local repository with `git config url.<path>.insteadOf https://github.com/brianchandotcom/<repository>.git`, or every case without a remote for it fetches the real one. Cover too a checkout with no remote for the base, `master-private` skills copied from a stale `master`, and a remote other than `upstream` that points at the repository. Set `SHARED_GRADLE_CACHE` to a directory under `${WORK_DIR}`, or every case links its build cache to the one in your home directory. Confirm that each stop exits 1 with a message that says why it stopped.

For `set_up_validations.sh`, cover a validation that is selected, one that is not, a workspace validation in a branch that changed two workspaces, `master-private` as the base branch, which it takes as its second argument and which must select the workspace Source Format and neither the branch Source Format nor the **SDK** precondition, a precondition name it does not know, and a build that rewrites a tracked file, which it must restore. To reach the shared builds without running them, put a directory first on the `PATH` holding an `ant` that exits 0, or one that fails, replace `gradlew` with a stub that does the same, since **Portal Classpath** calls it by its path, and plant the jars and `.m2` snapshots that **Portal Snapshots** checks for, or it stops after a stubbed build. Then compare the selection and the messages it prints.

Add a case for whatever the change does that the lists do not cover. Then break the changed rule in a copy of the script and confirm that a case fails, since a case that can never fail does not read as coverage.

### Validation Scripts

When a change touches a script beside a validation, or the **Command** or **Autocommit** it carries out, run the script from the base copy and from the change on the same commits, after `set_up_validations.sh`, and compare what it prints, its exit status, and every file it writes to `${LOG_DIR}`. Copy `${LOG_DIR}` aside after each run, since the next run empties it. Expect a difference only where the change means one, and account for every other.

Cover a case for each result the script can print, a case for each stop, and a case where its validation is selected with nothing for it to do. Confirm that every stop exits 1 and prints nothing, and that a stop after a build or a repair leaves the working tree as the subagent needs to find it. Confirm that an **Autocommit** commit carries only the files it names, under the title the section gives.

To reach a build's success or failure without running it, put an `ant` that exits 0, or one that fails, first on the `PATH`, and in a throwaway checkout replace `gradlew` with a stub that does the same, since the scripts call it by its path. Then run the real build once on a case that passes and once on a planted failure, since a stub cannot show that a script reads the real log correctly.

### Commands

When a change touches a `## Command` or `## Autocommit` section, or `pr-check-validation.md`, test what a subagent makes of it:

1. Extract each changed section whole, from its heading to the next `## ` heading, from the change and from the base copy, the way `set_up_validations.sh` writes it for a subagent. Confirm that the extract carries the change and nothing else from the file. A validation the change adds has no base, so use an empty section in its place.

1. Write a planted diff on which the two texts should reach different verdicts, from what the change is meant to do. Write a second, on which they should agree.

1. Give each text to a reader that knows nothing about the change, with the same planted diff, from an empty directory, so that it cannot read the branch:

	```bash
	(cd "${WORK_DIR}/blind" && claude --disallowedTools Bash Edit Write --print "<prompt>")
	```

	The prompt holds the agent definition from `pr-check-validation.md`, the extracted sections, the values the runner gives a subagent, the planted diff, and the output each command would print on it. Ask for the verdict and the sentence that decided it, quoted verbatim, and say that nothing is to be run.

A change that works splits the verdicts on the first diff and not on the second. Identical verdicts on the first mean the change made no difference where it is read.

When a command reimplements a rule another tool enforces, run both against the same planted cases and require them to agree, including a case that must fail on both sides. A command that crashes prints nothing, which reads as a pass, so check its exit status as well as its output.

Run every shell command in a validation under both zsh and bash. The Bash tool runs zsh on macOS, and zsh does not split an unquoted variable or command substitution into words, so under zsh a command that builds its arguments in a variable passes them to the tool as a single argument.

### Whole Runs

The checks above cannot reach a change to `SKILL.md` outside the list under **Pass 2: Execute**, such as a precondition, a rule for Pass 2, or the Results Summary, since only a whole run reads that text.

Run `/pr-check` from the root of a worktree that holds the planted changes, for example with `claude --print "/pr-check"`. Start the session there, since Claude Code registers the `pr-check-validation` agent only from the checkout's own `.claude/agents`, and a subagent spawned without it runs on the runner's model instead. A headless session cannot answer the question Pass 1 asks when the estimate exceeds 20 minutes, so say in the prompt to proceed without asking, and to continue past the commit message check. Plant one change for each outcome to prove, each in its own commit, and check the verdicts against git, for example against the `<TICKET> SF` commit a formatter makes. Keep a clean branch and a branch with a planted failure, such as a failing unit test, since only a failing run reaches PR Reviewer's fixes, its second review, and Baseline's recompute.

A branch in this repository always carries the rule change in its own diff, so a test run here also reports on the `.claude` files the change touched. That is expected. To test the change against a branch that does not carry it, copy the skill into a frozen clone of another branch without committing it, mark the copies of tracked files with `git update-index --skip-worktree`, and list each new file in `.git/info/exclude`, so that `set_up_branch.sh` still sees a clean working tree.

To test the rules as the private repository runs them on `master-private`, copy `pr`, `pr-check`, and `pr-check-publish` from the branch holding the change into a worktree of `liferay-portal-ee` on a feature branch from `master-private`. The copies do not come from local `master`, so name the rules commit in the prompt. On `liferay-portal-ee` `master`, the rules live in the checkout, so cherry-pick the change onto a feature branch from that `master` instead.

### Measurements

A change that can alter how long a run takes or how many tokens it uses, such as a new precondition, a narrower `## Match`, a different **Command**, or a change to a script, the runner's steps, or `pr-reviewer`, comes with numbers. Run `/pr-check` twice on each reference case below, once with the rules on the base branch and once with the change, and put both sets of numbers side by side in the pull request description. A number without its base run says nothing about the change.

The reference cases keep every contributor's numbers comparable. Each is the commits of a merged ticket, copied with `git cherry-pick` onto `d62339a47ed32`, and each reaches a different part of a run:

| Ticket | What It Reaches |
| --- | --- |
| LPD-109441 | A compile failure, which Per-Module Compile reports |
| LPD-110360 | REST Builder, and PR Reviewer fixes that Source Format can reject |
| LPD-113834 | A `portal.properties` change that the formatter undoes |
| LPD-115154 | A JavaScript only diff, which PR Reviewer skips |
| LPD-116161 | Service Builder and its regeneration |

Make each one as its own branch, and copy the skill onto it as **Whole Runs** describes:

```bash
git switch --create <ticket> d62339a47ed32

git cherry-pick $(git log --format=%H --grep="^<ticket> " --reverse master)
```

Report, for every case and both sides, the total tokens, the sum of `tokens.main`, `tokens.reviewer`, and `tokens.subagents` in `build/pr-check/run.json`, the wall time, and the verdict of each validation. Explain in the pull request description any case whose total tokens rise by more than 10% and any verdict that changes. A verdict that changes is a regression unless the base run had it wrong, so name the case and say why.

For each run, record the wall time of the whole run and of each shared precondition, and the tokens the runner, the subagents, and PR Reviewer used. `build/pr-check/run.json` holds those counts for the run that wrote it. `run.json` counts from the request that ran `set_up_branch.sh`, so work done earlier in the session is not part of it. To count them another way, a headless session writes its transcript to `~/.claude/projects/<project>/<session>.jsonl` and each subagent's to `~/.claude/projects/<project>/<session>/subagents`, and the sum of the input, cache write, and cache read tokens of each distinct request across those files is the total. That sums the whole session, so it exceeds `run.json` by the requests before `set_up_branch.sh` and after `record_run.sh`, even in a session that did nothing else. PR Reviewer's `review.sh` sessions keep no transcript, and its `--json` output carries their tokens instead.

Identical runs differ, mostly in how many requests the subagents make, so a difference of a few hundred thousand tokens in the subagents can be noise. Run each side more than once when the difference you claim is that small.

Run both on an idle machine and record its load average, since a build under load can take several times as long and reads as a slower change. Start both from the same Gradle build cache, empty or full, and say which, since a full cache hides most of what a build costs.