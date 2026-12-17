# JSPRenderer Usage

Flags a use of `com.liferay.frontend.taglib.servlet.taglib.util.JSPRenderer` that the branch adds. `JSPRenderer` is a component that only includes a JSP through `RequestDispatcherUtil`, so a class that references it to render a JSP holds a service reference for nothing. Call `RequestDispatcherUtil.include` from `portal-kernel` instead: `include(httpServletRequest, httpServletResponse, path)` includes the JSP from the servlet context of the request's portlet, and `include(httpServletRequest, httpServletResponse, path, servletContext)` includes it from the given servlet context.

## Source Formatter Candidate

This validation stands in for a Source Formatter check. Source Formatter catches the same code at format time and in CI without a pr-check run, so the check is the intended home of this rule, and this validation is the guard until it lands. When the check lands in `modules/util/source-formatter`, delete this file and its entry in `SKILL.md`.

- Check: `UpgradeJavaJSPRendererCheck`
- Source Formatter pull request: https://github.com/ling-alan-huang/liferay-portal/pull/4472
- Ticket: LPD-122638

## Match

`\.java$ &! ^(modules/third-party|workspaces)/`

The match leaves out `modules/third-party`, whose sources follow their upstream projects, and `workspaces`, whose projects compile against released versions of `JSPRenderer`.

## Command

This check is static and needs no build. It walks each changed Java file that the branch keeps and that imports `com.liferay.frontend.taglib.servlet.taglib.util.JSPRenderer`, names it by its fully qualified name, or sits in its package, and reports each added line of the branch diff that names `JSPRenderer` as a whole word. A class named `JSPRenderer` in another package does not match.

The check uses `command grep` so each file is searched by the system grep rather than the shell's `grep` wrapper, which some environments route to another tool with its own defaults. Each finding prints as `<path>:<line>:<added line>`.

```bash
FINDINGS=$(
	bash "${SKILL_DIR}/select_paths.sh" "${MERGE_BASE}" "${VALIDATION_FILE}" | while IFS= read -r FILE
	do
		[[ -f ${FILE} ]] || continue

		command grep \
			--extended-regexp \
			--quiet \
			--regexp='com\.liferay\.frontend\.taglib\.servlet\.taglib\.util\.JSPRenderer([^[:alnum:]_]|$)' \
			--regexp='^package com\.liferay\.frontend\.taglib\.servlet\.taglib\.util;$' \
			"${FILE}" || continue

		git diff --unified=0 "${MERGE_BASE}...HEAD" -- "${FILE}" \
			| awk \
				-v file="${FILE}" \
				'
					/^@@ / {
						split($3, range, ",")

						hunk = 1
						line = substr(range[1], 2) + 0

						next
					}

					hunk && /^\+/ {
						if ($0 ~ /(^|[^[:alnum:]_])JSPRenderer([^[:alnum:]_]|$)/) {
							print file ":" line ":" substr($0, 2)
						}

						line++
					}
				'
	done
)

printf '%s' "${FINDINGS}"
```

**Judge this from `${FINDINGS}` and never from the exit status**, which carries no verdict in either direction. The loop's status is whatever its last iteration happened to leave behind, so it reports on the diff's last file rather than on the diff.

Run the loop from `${REPO_ROOT}`. The changed paths are relative to the repository root, so from any directory below it, every file test fails and the check passes without scanning anything.

Use `while read` rather than a `for` over an unquoted substitution, so a path holding whitespace stays one file rather than splitting into several.

When `${FINDINGS}` is empty, the branch adds no use of `JSPRenderer`, so the validation passes.

Otherwise, every line is a finding. The validation fails. Report the message below to the developer with one row for each finding, giving the path and the line as the finding prints them, and return it as the failure note.

```markdown
**A class uses `JSPRenderer` to include a JSP.** Call `RequestDispatcherUtil.include` from `portal-kernel` instead, and drop the `JSPRenderer` field and its `@Reference`.

| File | Line | Added Line |
| --- | --- | --- |
| <file> | <line> | <added line> |
```

## Time Estimate

~5-20 sec (static, no build).