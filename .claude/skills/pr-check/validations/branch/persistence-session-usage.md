# Persistence Session Usage

Flags a new explicit call that changes when a persistence session writes or which entities it holds, in hand written Java: `flush()` on a persistence or on an ORM session, and `clear()`, `evict(...)`, or `refresh(...)` on an ORM session. Such a call almost always works around one of two causes. The first is a lost entity reference: a caller drops the entity that a service returned, or passes only its ID, and the callee loads a copy that a later automatic flush leaves stale. The second is a wrong execution order, which reordering the calls avoids. The call hides its cause instead of fixing it, so Shuyang Zhou and the Core Infrastructure team must approve every new case.

## Match

`\.java$`

## Command

This check is static and needs no build. It walks each changed Java file, skips generated files, and reports each added line of the branch diff that flushes a persistence or an ORM session, or clears, evicts from, or refreshes an ORM session. It uses `command grep` so the diff is filtered by the system grep rather than the shell's `grep` wrapper, which some environments route to another tool with its own defaults.

A generated file carries the `@generated` Javadoc marker that Service Builder and the other code generators stamp on every file they produce (for example every `*PersistenceImpl` class). The scan matches it case insensitively, so the `@Generated` annotation on REST Builder output is covered too. That annotation is machine written boilerplate, not hand written persistence code, so any file carrying it is excluded before the scan.

Anchor that match to a Javadoc tag or an annotation rather than searching the whole file for the bare word, or a class that only mentions `@generated` in prose drops out of the scan entirely.

The scan numbers each added line with its line number in the file and keeps the lines that contain any of these:

- `Persistence.flush(` or `Persistence().flush(`, with the `P` in either case, which covers `groupPersistence.flush()`, `getPersistence().flush()`, and `_persistence.flush()`.
- `session.clear(`, `session.evict(`, `session.flush(`, or `session.refresh(` on any receiver whose name ends in `session` or `Session`, and the same calls on a `getCurrentSession()` or any other method whose name ends in `Session`.

Each candidate prints as `<path>:<line>:<added line>`.

```bash
FINDINGS=$(
	bash "${SKILL_DIR}/select_paths.sh" "${MERGE_BASE}" "${VALIDATION_FILE}" | while IFS= read -r FILE
	do
		[[ -f ${FILE} ]] || continue

		if command grep \
			--extended-regexp \
			--ignore-case \
			--quiet \
			--regexp='^[[:space:]]*(\*[[:space:]]*@generated|@generated\()' \
			"${FILE}"
		then
			continue
		fi

		CHANGED_LINES=$(
			git diff --unified=0 "${MERGE_BASE}...HEAD" -- "${FILE}" \
				| awk -v file="${FILE}" '
					/^@@ / {
						split($3, range, ",")

						line = substr(range[1], 2) + 0

						hunk = 1

						next
					}

					hunk && /^\+/ {
						print file ":" line ":" substr($0, 2)

						line++
					}
				'
		)

		command grep \
			--extended-regexp \
			--regexp='[Pp]ersistence(\(\))?\.flush\(' \
			--regexp='[Ss]ession(\(\))?\.(clear|evict|flush|refresh)\(' \
			<<< "${CHANGED_LINES}"
	done
)

printf '%s' "${FINDINGS}"
```

**Judge this from `${FINDINGS}` and never from the exit status**, which carries no verdict in either direction. The loop's status is whatever its last iteration happened to leave behind, so it reports on the diff's last Java file rather than on the diff. A clean branch can end on a `command grep` that matched nothing and exits 1. A branch that adds a call in an early file and ends on a clean one also exits 1. `continue` returns 0, so a diff whose last Java file is generated exits 0 whatever preceded it. Both statuses occur on both verdicts.

Run the loop from `${REPO_ROOT}`. The changed paths are relative to the repository root, so from any directory below it, every file test fails and the check passes without scanning anything.

Use `while read` rather than a `for` over an unquoted substitution, so a path holding whitespace stays one file rather than splitting into several.

When `${FINDINGS}` is empty, the branch adds no persistence session call, so the validation passes.

Otherwise, resolve the GitHub login of the person running pr-check with `gh api user --jq '.login'` and check it against the whitelist below. The validation passes only when that login is on the whitelist, and fails for everyone else. It also fails when the login cannot be resolved, for example when `gh` is not authenticated, so an unknown initiator never passes. Add one login per line as the roster changes.

```
shuyangzhou
```

When the validation fails, report the message below to the developer with one row for each candidate, giving the path and the line as the candidate prints them, and return it as the failure note.

```markdown
**Persistence session usage requires Core Infrastructure review.** A new `flush()`, `clear()`, `evict(...)`, or `refresh(...)` on a persistence or an ORM session usually hides a lost entity reference or a wrong execution order. Pass along the entity that the service returned instead of its ID, or reorder the calls, and then remove the call. If the call is still needed after team review, please send this pull request to @liferay-core-infra and request review from @shuyangzhou. For additional questions, use #t-core-infrastructure on Slack.

| File | Line |
| --- | --- |
| <file> | <line> |
```

## Time Estimate

~10-20 sec (static, no build).