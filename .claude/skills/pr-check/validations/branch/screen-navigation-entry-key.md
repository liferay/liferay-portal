# Screen Navigation Entry Key

Flags a `getEntryKey()` override that the branch adds to a screen navigation entry when the override only returns `getCategoryKey()`. `ScreenNavigationEntry.getEntryKey()` is a default method that returns `getCategoryKey()`, so such an override repeats the default and should be removed. An override that returns any other key, including a different constant, stays.

## Source Formatter Candidate

This validation stands in for a Source Formatter check. Source Formatter catches the same code at format time and in CI without a pr-check run, so the check is the intended home of this rule, and this validation is the guard until it lands. When the check lands in `modules/util/source-formatter`, delete this file and its entry in `SKILL.md`.

- Check: `JavaScreenNavigationEntryKeyCheck`
- Source Formatter pull request: https://github.com/ling-alan-huang/liferay-portal/pull/4468
- Ticket: LPD-122433

## Match

`\.java$ &! ^(modules/third-party|workspaces)/`

Code under `workspaces` compiles against released versions of `ScreenNavigationEntry`, where `getEntryKey()` may still be abstract, so it keeps its overrides.

## Command

This check is static and needs no build. It walks each changed Java file that the branch keeps and that declares `getEntryKey()`, and it reads every `public String getEntryKey()` method whose whole body is `return getCategoryKey();`. It reports the line of that `return` statement, and only when the branch adds that line, so a branch that leaves an existing override alone does not fail on it.

The check uses `command grep` so each file is searched by the system grep rather than the shell's `grep` wrapper, which some environments route to another tool with its own defaults. Each finding prints as `<path>:<line>: category-key`.

```bash
SCAN='
	/^[[:space:]]*public String getEntryKey\(\)[[:space:]]*\{[[:space:]]*$/ {
		state = 1

		next
	}

	state == 1 {
		state = 0

		if ($0 ~ /^[[:space:]]*return getCategoryKey\(\);[[:space:]]*$/) {
			returnLine = NR
			state = 2
		}

		next
	}

	state == 2 {
		state = 0

		if ($0 ~ /^[[:space:]]*\}[[:space:]]*$/) {
			print returnLine
		}
	}
'

FINDINGS=$(
	bash "${SKILL_DIR}/select_paths.sh" "${MERGE_BASE}" "${VALIDATION_FILE}" | while IFS= read -r FILE
	do
		[[ -f ${FILE} ]] || continue

		command grep --fixed-strings --quiet --regexp='getEntryKey()' "${FILE}" || continue

		ADDED=$(
			git diff --unified=0 "${MERGE_BASE}...HEAD" -- "${FILE}" \
				| awk '
					/^@@/ {
						size = split(substr($3, 2), range, ",")

						count = (size > 1) ? range[2] : 1

						for (i = 0; i < count; i++) {
							print range[1] + i
						}
					}
				'
		)

		awk "${SCAN}" "${FILE}" | while IFS= read -r LINE
		do
			if command grep --fixed-strings --line-regexp --quiet "${LINE}" <<< "${ADDED}"
			then
				echo "${FILE}:${LINE}: category-key"
			fi
		done
	done
)

printf '%s' "${FINDINGS}"
```

**Judge this from `${FINDINGS}` and never from the exit status**, which carries no verdict in either direction. The loop's status is whatever its last iteration happened to leave behind, so it reports on the diff's last file rather than on the diff.

Run the loop from `${REPO_ROOT}`. The changed paths are relative to the repository root, so from any directory below it, every file test fails and the check passes without scanning anything.

Use `while read` rather than a `for` over an unquoted substitution, so a path holding whitespace stays one file rather than splitting into several.

When `${FINDINGS}` is empty, the branch adds no `getEntryKey()` override that repeats the default, so the validation passes.

Otherwise, judge each line. A line is a finding when the method belongs to a top level class that implements `ScreenNavigationEntry`, directly or through its superclasses, and no superclass between the class and the interface declares `getEntryKey()` with any other body. Read the class declaration and its superclasses. When the class is not a screen navigation entry, or a superclass returns another key, the override is needed and the line is not a finding.

When any line is a finding, the validation fails. Report the message below to the developer with one row for each finding, giving the path and the line as the finding prints them, and return it as the failure note.

```markdown
**A screen navigation entry overrides `getEntryKey()` only to return its category key.** `ScreenNavigationEntry.getEntryKey()` already returns `getCategoryKey()` by default, so remove the override. For additional questions, use #t-core-infrastructure on Slack.

| File | Line |
| --- | --- |
| <file> | <line> |
```

## Time Estimate

~5-15 sec for the command (static, no build), plus reading each line it prints.