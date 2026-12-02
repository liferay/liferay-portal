# Activation Scope

Flags a `@Deactivate` method that the branch adds or changes when its body is only two or more `_field.close();` or `_field.unregister();` statements on fields that the `@Activate` method assigns. Such a teardown closes the trackers and registrations in the order it lists them, which is often the order the `@Activate` method opened them, so a tracker can close while a registered service that reads it is still visible. Wrap each call that opens a tracker or registers a service in `_activationScope.add(...)` instead, make the teardown `_activationScope.close();`, and add `private final ActivationScope _activationScope = new ActivationScope();`, so the teardown runs in reverse order of opening by construction.

## Source Formatter Candidate

This validation stands in for a Source Formatter check. Source Formatter catches the same code at format time and in CI without a pr-check run, so the check is the intended home of this rule, and this validation is the guard until it lands. When the check lands in `modules/util/source-formatter`, delete this file and its entry in `SKILL.md`.

- Check: `JavaActivationScopeCheck`
- Source Formatter pull request: https://github.com/ling-alan-huang/liferay-portal/pull/4446
- Ticket: LPD-118441

## Match

`\.java$ &! ^modules/third-party/`

## Command

This check is static and needs no build. It walks each changed Java file that the branch keeps and that names `@Deactivate`. For every `@Deactivate` method, it splits the body into statements, skipping whitespace, and reports the method when every statement is `_field.close()` or `_field.unregister()`, there are at least two of them, and the `@Activate` method assigns each of those fields with `=`. It reports a method only when the branch adds a line between its `@Deactivate` annotation and its closing brace, so a branch that leaves an existing teardown alone does not fail on it.

The check uses `command grep` so each file is searched by the system grep rather than the shell's `grep` wrapper, which some environments route to another tool with its own defaults. Each finding prints as `<path>:<line>: <class>`, where the line is the `@Deactivate` annotation.

```bash
SCAN='
	function strip(s) {
		gsub(/[[:space:]]/, "", s)

		return s
	}

	{
		lines[NR] = $0
	}

	END {
		activate = ""

		for (i = 1; i <= NR; i++) {
			if (lines[i] != "\t@Activate") {
				continue
			}

			for (j = i + 1; (j <= NR) && (lines[j] != "\t}"); j++) {
				activate = activate lines[j] "\n"
			}
		}

		for (i = 1; i <= NR; i++) {
			if (lines[i] != "\t@Deactivate") {
				continue
			}

			body = ""
			inBody = 0

			for (j = i + 1; (j <= NR) && (lines[j] != "\t}"); j++) {
				if (inBody) {
					body = body lines[j] "\n"
				}
				else if (lines[j] ~ /\{[[:space:]]*$/) {
					inBody = 1
				}
			}

			count = split(body, statements, ";")
			fields = 0
			pure = 1

			for (k = 1; k <= count; k++) {
				statement = strip(statements[k])

				if (statement == "") {
					continue
				}

				if (statement !~ /^_[[:alnum:]_]+\.(close|unregister)\(\)$/) {
					pure = 0

					break
				}

				field = substr(statement, 1, index(statement, ".") - 1)

				if (!match(activate, "(^|[^[:alnum:]_.])" field "[[:space:]]*=[^=]")) {
					pure = 0

					break
				}

				fields++
			}

			if (pure && (fields >= 2)) {
				print i "\t" j
			}
		}
	}
'

FINDINGS=$(
	bash "${SKILL_DIR}/select_paths.sh" "${MERGE_BASE}" "${VALIDATION_FILE}" | while IFS= read -r FILE
	do
		[[ -f ${FILE} ]] || continue

		command grep --fixed-strings --quiet --regexp='@Deactivate' "${FILE}" || continue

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

		awk "${SCAN}" "${FILE}" | while IFS=$'\t' read -r START END
		do
			for ((LINE = START; LINE <= END; LINE++))
			do
				if command grep --fixed-strings --line-regexp --quiet "${LINE}" <<< "${ADDED}"
				then
					echo "${FILE}:${START}: $(basename "${FILE}" .java)"

					break
				fi
			done
		done
	done
)

printf '%s' "${FINDINGS}"
```

**Judge this from `${FINDINGS}` and never from the exit status**, which carries no verdict in either direction. The loop's status is whatever its last iteration happened to leave behind, so it reports on the diff's last file rather than on the diff.

Run the loop from `${REPO_ROOT}`. The changed paths are relative to the repository root, so from any directory below it, every file test fails and the check passes without scanning anything.

Use `while read` rather than a `for` over an unquoted substitution, so a path holding whitespace stays one file rather than splitting into several.

When `${FINDINGS}` is empty, the branch adds or changes no teardown of this shape, so the validation passes.

Otherwise, judge each line. A line is a finding when each field that the teardown closes is assigned in the `@Activate` method by a top level statement that opens a tracker or registers a service, such as `ServiceTrackerFactory.open`, `ServiceTrackerListFactory.open`, `ServiceTrackerMapFactory.open*`, `new ServiceTracker`, or `registerService`. Read the `@Activate` method in the file. When a field is assigned conditionally, such as inside an `if`, a loop, a `try`, or a lambda, or when another method, such as a `@Modified` method, assigns it too, the line is not a finding.

When any line is a finding, the validation fails. Report the message below to the developer with one row for each finding, giving the path and the line as the finding prints them, and return it as the failure note.

```markdown
**A `@Deactivate` method closes its trackers and registrations one field at a time.** Wrap each call in the `@Activate` method that opens a tracker or registers a service in `_activationScope.add(...)`, make the `@Deactivate` method `_activationScope.close();`, and add `private final ActivationScope _activationScope = new ActivationScope();`, so the teardown runs in reverse order of opening. Drop a field that only the teardown reads, and keep its call as a bare `_activationScope.add(...)` statement.

| File | Line | Class |
| --- | --- | --- |
| <file> | <line> | <class> |
```

## Time Estimate

~10-30 sec (static, no build).