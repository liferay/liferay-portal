# Source Format

## Match

`.`

## Preconditions

- SDK

## Command

Run the source formatter in `current-branch` mode, with `LOG_DIR` and `LOG_CHECK` set as your **Logs** section describes, and capture its exit status on the very next line, before any grep, tail, or commit:

```bash
BASE=${MERGE_BASE}

if [ -f "${REPO_ROOT}/build-working-dir.xml" ]
then
	BASE=pr-check-base-private

	git branch --force "${BASE}" "${MERGE_BASE}"
fi

(cd "${REPO_ROOT}/portal-impl" && ANT_OPTS="-Xmx2560m -Dgit.working.branch.name=${BASE} -Dworking.dir.private.branch.name=${BASE}" ant format-source-current-branch -Dvalidate.commit.messages=true) > "${LOG_CHECK}" 2>&1
SOURCE_FORMAT_EXIT_CODE=${?}
echo "SOURCE_FORMAT_EXIT_CODE=${SOURCE_FORMAT_EXIT_CODE}"

if [ -f "${REPO_ROOT}/build-working-dir.xml" ]
then
	git branch --delete --force "${BASE}"
fi
```

**The verdict is `SOURCE_FORMAT_EXIT_CODE`, and nothing else in the log changes it:**

| `SOURCE_FORMAT_EXIT_CODE` | Verdict | Note |
| --- | --- | --- |
| `0` (`BUILD SUCCESSFUL`) | **`PASS`**, also when the formatter changed files | none; the repairs go into the autocommit |
| nonzero (`BUILD FAILED`) | **`FAIL`**, also when the formatter repaired some files | name the unfixable violations |

The formatter exits `0` when it repaired every violation it found and nonzero when at least one is left. It prints a line for every file it **repaired** as well, in the form `path (SourceCheck:JavaTermOrderCheck)` with no line number. Those lines are repairs, not violations, and never a reason to report `FAIL`. An exit of `0` proves nothing when the formatter never ran. This validation is only selected on a nonempty diff, so if the log says `Not executing Source Formatter task`, Ant failed to list the changed files and skipped the check: report `NOT VERIFIED` and quote that line, never `PASS`. Check for it with `command grep --fixed-strings 'Not executing Source Formatter task' "${LOG_CHECK}"`. Report `NOT VERIFIED` instead of `FAIL` only on positive evidence that the formatter could not run at all, such as a failed download or a killed process. A nonzero exit is otherwise a finding, however much its last lines look like a broken toolchain: an unfixable yarn violation ends in `Unable to execute Gradle task: :portalYarnFormatCurrentBranch`.

On a nonzero exit, quote the unfixable violations from the middle of the log; a tail of any size shows the terminal error and hides the cause. Two formatters and the commit message check report violations, and each looks different:

```bash
command grep --extended-regexp '\[java\] [0-9]+: ' "${LOG_CHECK}"
command grep --fixed-strings 'ERROR: Dependency' "${LOG_CHECK}"
command grep --fixed-strings 'The commit message' "${LOG_CHECK}"
```

The first matches the numbered Java summary, such as `1: > 80: ./modules/.../Foo.java 72 (SourceCheck:JavaLongLinesCheck)`. The second matches the yarn side, which Ant prefixes with `[exec]` and indents, so none of the patterns is anchored. The third matches a commit message violation, such as `The commit message is missing a reference to a required JIRA project`, which prints no numbered line.

The yarn side does not always run. `portal-impl/build.xml` sets `skip.node.task` when no changed file matches the frontend regex in `build.properties`, which covers `js`, `json`, `jsp`, `jspf`, `scss`, `ts`, and `tsx`, so a diff of none of those skips `downloadNode`, `yarnInstall` and the yarn formatter entirely. That changes nothing about the verdict, which still comes from `SOURCE_FORMAT_EXIT_CODE`.

A violation on a line that the `<TICKET> Apply pr-reviewer rules` commit changed means the formatter rejects that fix, most often a blank line that rule 909 removed and `MissingEmptyLineCheck` requires. The code was clean before the fix, so restore the file with `git checkout -- <file>`, undo the commit's change to it with `git diff <commit>~1 <commit> -- <file> | git apply --reverse`, rerun the formatter, and take the verdict from the rerun. Never edit the file with `sed -i`, which leaves a backup file beside it on macOS. The autocommit carries the undo, and the note names each file whose fixes were undone. When the rerun still rejects a fix there, report the violation as the formatter prints it. Undo only the fixes on the lines the formatter flags, and treat any other violation in the file as the branch's own.

`-Dvalidate.commit.messages=true` is passed explicitly because `format-source-current-branch` never sets it and only the `format-source` target does, so the commit message rules CI enforces go unchecked without it. A violation of those rules also exits nonzero.

Pass `git.working.branch.name` in `ANT_OPTS` rather than on the command line, since the yarn side lists its files through a separate `ant git-util` call that inherits nothing else. Pass `${MERGE_BASE}` rather than a branch tip, since the formatter compares the working tree with that commit, and a tip newer than the branch shows its later changes as reversed.

In `liferay-portal-ee`, the **SDK** precondition first lays `liferay-portal` over the checkout with `build-working-dir.xml`, which is how CI gets the `portal-impl` it runs this same command from. There, `portal-impl` reads the base from `working.dir.private.branch.name` rather than `git.working.branch.name`, and the formatter rejects every changed file unless the base is a branch whose name ends in `-private`, so the command passes a temporary branch at `${MERGE_BASE}` in both properties.

## Autocommit

When `git status --porcelain` is nonempty after the formatter (fixable subset applied to the working tree), stage the tracked modifications with `git add --update` and create a commit titled `<TICKET> SF`.

Use `--update` rather than `--all`. The formatter edits files that already exist, so `--update` covers everything it does, while `--all` also sweeps in whatever else is untracked in the tree at that moment. The **SDK** precondition runs `ant setup-sdk` before the formatter, which reaches `downloadNode` and `yarnInstall` on the way, and the output of all three stays out of the commit only because `.gitignore` happens to cover it. List the staged files against the paths the formatter named before committing, and report any it did not.

When the commit fails, record the failure and continue to the next validation.

The autocommit runs on `PASS` and on `FAIL` alike. On a `FAIL` it captures the repaired subset, and the unfixable violations still fail the validation.

A repair can undo every change the branch made to a file, as when `PropertiesFeatureFlagsCheck` removes a feature flag that no code reads yet. Commit it and keep the verdict from `SOURCE_FORMAT_EXIT_CODE`, but return a note that names the file, the check that repaired it, and the branch commits the autocommit undoes, since the developer would otherwise miss that a change of theirs is gone. Find such a file with `git diff --quiet "${MERGE_BASE}" -- <file>`, which exits `0` once the file matches the merge base again.

## Notes

[source_format.sh](source_format.sh) carries out the steps of this **Command** and **Autocommit** that need no judgment. Change it in the same commit as those steps, or the two give different results.

Run **after** all drift validations so the formatter sees the regenerated tree.

## Time Estimate

~2-4 min. It scales with the number of changed files.