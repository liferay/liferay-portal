# Panel App Portlet ID

Flags a `getPortletId()` method that a branch adds to a panel app whose `getPortlet()` returns the portlet of that ID. `PanelApp.getPortletId()` returns the ID of the portlet that `getPortlet()` returns, so such an override only repeats the name in the `jakarta.portlet.name` target that binds the portlet, and the two can drift apart. The fix removes the override.

## Source Formatter Candidate

This validation stands in for a Source Formatter check. Source Formatter catches the same code at format time and in CI without a pr-check run and removes it, so the check is the intended home of this rule, and this validation is the guard until it lands. When the check lands in `modules/util/source-formatter`, delete this file and its entry in `SKILL.md`.

- Check: `JavaPanelAppPortletIdCheck`, which removes each `getPortletId()` override that returns the name in the `jakarta.portlet.name` target of the `Portlet` field that `getPortlet()` returns

## Match

`^modules/.*\.java$ &! ^modules/sdk/project-templates/`

## Command

This check is static and needs no build. It reads each changed Java file under `modules` that the branch keeps and whose class extends `BasePanelApp` or another class whose name ends in `PanelApp`, or implements `PanelApp`, and reports each `String getPortletId(` on a line the branch adds, outside comments and string literals. Code under `workspaces` lies outside `modules`, and the **Match** leaves out the project templates under `modules/sdk/project-templates`, because both compile against released versions of `PanelApp` whose `getPortletId()` has no default. Each finding prints as `<path>:<line>: overrides getPortletId() in a panel app`.

```bash
ADDED='
	/^@@/ {
		size = split(substr($3, 2), range, ",")

		count = (size > 1) ? range[2] + 0 : 1

		for (i = 0; i < count; i++) {
			print range[1] + i
		}
	}
'

SCAN='
	function removeCommentsAndLiterals(line,    c, i, j, size, text) {
		if (!block && !comment && (line !~ /["\/\047]/)) {
			return line
		}

		size = length(line)
		text = ""

		for (i = 1; i <= size; i++) {
			if (comment) {
				j = index(substr(line, i), "*/")

				if (j == 0) {
					return text
				}

				comment = 0
				i += j
			}
			else if (block) {
				j = index(substr(line, i), "\"\"\"")

				if (j == 0) {
					return text
				}

				block = 0
				i += j + 1
				text = text " "
			}
			else if (substr(line, i, 2) == "//") {
				return text
			}
			else if (substr(line, i, 2) == "/*") {
				comment = 1
				i++
			}
			else if (substr(line, i, 3) == "\"\"\"") {
				block = 1
				i += 2
			}
			else {
				c = substr(line, i, 1)

				if ((c == "\"") || (c == "\047")) {
					for (j = i + 1; (j <= size) && (substr(line, j, 1) != c); j++) {
						if (substr(line, j, 1) == "\\") {
							j++
						}
					}

					c = " "
					i = j
				}

				text = text c
			}
		}

		return text
	}

	{
		line = removeCommentsAndLiterals($0)

		all = all " " line

		if (line ~ /(^|[^A-Za-z0-9_$.])String[[:space:]]+getPortletId[[:space:]]*\(/) {
			rows = rows FNR "\n"
		}
	}

	END {
		if ((all ~ /[^A-Za-z0-9_$]extends[[:space:]]+[A-Za-z0-9_$.]*PanelApp[^A-Za-z0-9_$]/) || (all ~ /[^A-Za-z0-9_$]implements[^{]*[^A-Za-z0-9_$]PanelApp[^A-Za-z0-9_$]/)) {
			printf "%s", rows
		}
	}
'

FINDINGS=$(
	bash "${SKILL_DIR}/select_paths.sh" "${MERGE_BASE}" "${VALIDATION_FILE}" | while IFS= read -r FILE
	do
		[[ -f ${FILE} ]] || continue

		command grep --fixed-strings --quiet 'getPortletId' "${FILE}" || continue

		LINES=$(git diff --unified=0 "${MERGE_BASE}...HEAD" -- "${FILE}" | awk "${ADDED}")

		[[ -z ${LINES} ]] && continue

		awk "${SCAN}" "${FILE}" | while IFS= read -r LINE
		do
			if command grep --fixed-strings --line-regexp --quiet "${LINE}" <<< "${LINES}"
			then
				echo "${FILE}:${LINE}: overrides getPortletId() in a panel app"
			fi
		done
	done
)

printf '%s' "${FINDINGS}"
```

**Judge this from `${FINDINGS}` and never from the exit status**, which carries no verdict in either direction. The loop's status is whatever its last iteration happened to leave behind, so a clean branch and a branch with findings can both exit 0.

Run the command from `${REPO_ROOT}`, with the branch checked out and the working tree clean. The scan reads the files of the working tree and compares their paths with the diff, which names every path from the repository root, so from any directory below it, no path matches and the check passes without reporting anything.

Use `while read` rather than a `for` over an unquoted substitution, so a path holding whitespace stays one file rather than splitting into several.

An empty `${FINDINGS}` means that the branch adds no `getPortletId()` override to a panel app, and the validation passes.

Otherwise, read the code that each line names. A line is a finding when `getPortlet()` returns the portlet of the ID that `getPortletId()` returns, such as a `Portlet` field bound by `@Reference(target = "(jakarta.portlet.name=" + X + ")")` while `getPortletId()` returns `X`, which is the code that the check removes. A line is not a finding when `getPortlet()` does not return a portlet bound to that ID, such as a `getPortlet()` that builds a placeholder portlet, or one that resolves its portlet lazily while `getPortletId()` takes the ID from another source, such as a constructor argument or a model. A line in an anonymous or nested class, or an abstract declaration, is not a finding either. Every other line is a finding, and the validation fails. Report the message below to the developer with one row for each finding and return it as the failure note.

```markdown
**A panel app overrides `getPortletId()` with the ID of its own portlet.** Remove the override: `PanelApp.getPortletId()` returns the ID of the portlet that `getPortlet()` returns. For additional questions, use #t-core-infrastructure on Slack.

| File | Line | Fix |
| --- | --- | --- |
| <file> | <line> | <the getPortletId() method to remove> |
```

## Time Estimate

~1-5 sec for the command (static, no build), plus reading each line it prints.