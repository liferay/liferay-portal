# Company Admin Request Company

Flags a `PermissionChecker.isCompanyAdmin(long companyId)` call that the branch adds with the company of the request or of the permission checker's own user as its argument. The request user always belongs to the request company, so such a call makes the same check as `isCompanyAdmin()`. Keep `isCompanyAdmin(long companyId)` for the company of a model.

## Source Formatter Candidate

This validation stands in for a Source Formatter check. Source Formatter catches the same code at format time and in CI without a pr-check run, so the check is the intended home of this rule, and this validation is the guard until it lands. When the check lands in `modules/util/source-formatter`, delete this file and its entry in `SKILL.md`.

- Check: `CompanyAdminRequestCompanyCheck`
- Source Formatter pull request: https://github.com/ling-alan-huang/liferay-portal/pull/4474
- Ticket: LPD-122695

## Match

`\.(java|jsp|jspf|jspx|tag)$ &! ^(modules/third-party|modules/util/source-formatter/src/test|workspaces)/`

The match leaves out `modules/third-party`, whose sources follow their upstream projects, `workspaces`, and the test cases of Source Formatter, which hold such calls on purpose.

## Command

This check is static and needs no build. It reads each changed file the branch keeps, joins it into one text, and finds each `.isCompanyAdmin(` call with one argument that touches a line the branch adds. It prints the call when the argument, with its whitespace removed, has one of these shapes:

- `getCompanyId()`, `getCompany().getCompanyId()` or `getUser().getCompanyId()` on a variable that the file declares as `ThemeDisplay`, or, in a JSP, on `themeDisplay`.
- `getCompanyId(<request>)`, `getCompany(<request>).getCompanyId()` or `getUser(<request>).getCompanyId()` on `PortalUtil` or on a variable that the file declares as `Portal`.
- `getCompanyId()` or `getUser().getCompanyId()` on the receiver of the call itself.
- In a JSP, `company.getCompanyId()` or `user.getCompanyId()`, unless the JSP declares its own `company` or `user` variable.
- A plain identifier. The scan cannot tell where it comes from, so it marks the line with `(judge)`.

Each finding prints as `<path>:<line>: isCompanyAdmin(<argument>)`, followed by ` (judge)` for a plain identifier.

```bash
ADDED='
	/^@@/ {
		size = split(substr($3, 2), range, ",")

		count = (size > 1) ? range[2] : 1

		for (i = 0; i < count; i++) {
			printf ",%d", range[1] + i
		}
	}

	END {
		print ","
	}
'

SCAN='
	function getRow(position,    text) {
		text = substr(all, 1, position)

		return 1 + gsub(/\n/, "", text)
	}

	function isAdded(first, last,    row) {
		for (row = first; row <= last; row++) {
			if (index(added, "," row ",")) {
				return 1
			}
		}

		return 0
	}

	function isDeclared(type, name) {
		return (all ~ ("(^|[^A-Za-z0-9_.])" type "[[:space:]]+" name "[[:space:]]*[=;,)]"))
	}

	function isRequestCompany(argument, receiver,    name) {
		if ((argument == receiver ".getCompanyId()") || (argument == receiver ".getUser().getCompanyId()")) {
			return 1
		}

		if (match(argument, /^[A-Za-z_][A-Za-z0-9_]*\.(getCompany\(\)\.|getUser\(\)\.)?getCompanyId\(\)$/)) {
			name = argument

			sub(/\..*$/, "", name)

			if (jsp) {
				if (name == "themeDisplay") {
					return 1
				}

				if (((name == "company") || (name == "user")) && (argument == name ".getCompanyId()")) {
					return !isDeclared("[A-Z][A-Za-z0-9_]*", name)
				}

				return 0
			}

			return isDeclared("ThemeDisplay", name)
		}

		if (match(argument, /^[A-Za-z_][A-Za-z0-9_]*\.(getCompanyId\([^(),]+\)|(getCompany|getUser)\([^(),]+\)\.getCompanyId\(\))$/)) {
			name = argument

			sub(/\..*$/, "", name)

			return (name == "PortalUtil") || isDeclared("Portal", name)
		}

		return 0
	}

	{
		all = all $0 "\n"
	}

	END {
		jsp = (FILENAME !~ /\.java$/)
		position = 1
		size = length(all)

		while (match(substr(all, position), /\.isCompanyAdmin[[:space:]]*\(/)) {
			start = position + RSTART - 1
			open = start + RLENGTH - 1
			position = open + 1

			receiverStart = start

			while ((receiverStart > 1) && (substr(all, receiverStart - 1, 1) ~ /[A-Za-z0-9_.()]/)) {
				receiverStart--
			}

			receiver = substr(all, receiverStart, start - receiverStart)

			sub(/^[(]+/, "", receiver)

			depth = 0

			for (callEnd = open; callEnd <= size; callEnd++) {
				c = substr(all, callEnd, 1)

				if (c == "(") {
					depth++
				}
				else if (c == ")") {
					depth--

					if (depth == 0) {
						break
					}
				}
			}

			argument = substr(all, open + 1, callEnd - open - 1)

			gsub(/[[:space:]]/, "", argument)

			if ((argument == "") || (argument ~ /,/) || !isAdded(getRow(start), getRow(callEnd))) {
				continue
			}

			if (isRequestCompany(argument, receiver)) {
				print FILENAME ":" getRow(start) ": isCompanyAdmin(" argument ")"
			}
			else if (argument ~ /^[A-Za-z_][A-Za-z0-9_]*$/) {
				print FILENAME ":" getRow(start) ": isCompanyAdmin(" argument ") (judge)"
			}
		}
	}
'

FINDINGS=$(
	bash "${SKILL_DIR}/select_paths.sh" "${MERGE_BASE}" "${VALIDATION_FILE}" | while IFS= read -r FILE
	do
		[[ -f ${FILE} ]] || continue

		command grep --fixed-strings --quiet '.isCompanyAdmin(' "${FILE}" || continue

		ADDED_LINES=$(git diff --unified=0 "${MERGE_BASE}...HEAD" -- "${FILE}" | awk "${ADDED}")

		[[ ${ADDED_LINES} != , ]] || continue

		awk -v added="${ADDED_LINES}" "${SCAN}" "${FILE}"
	done
)

printf '%s' "${FINDINGS}"
```

**Judge this from `${FINDINGS}` and never from the exit status**, which carries no verdict in either direction. The loop's status is whatever its last iteration happened to leave behind, so a clean branch can exit nonzero and a branch with findings can exit zero.

Run the command from `${REPO_ROOT}`, with the branch checked out and the working tree clean. The scan reads the files of the working tree and compares their paths with the diff, which names every path from the repository root, so from any directory below it, no path matches and the check passes without reporting anything.

When `${FINDINGS}` is empty, the branch adds no `isCompanyAdmin` call with the company of the request or of the permission checker's user, so the validation passes.

Otherwise, read the code around each line:

- A line without `(judge)` is a finding, unless its receiver is not a `PermissionChecker`.
- A line with `(judge)` is a finding when the identifier is a local variable that is assigned only once, from one of the shapes above, or a parameter of a private method that every call of the method in the class passes one of the shapes for. It is not a finding when the identifier holds the company of a model, a company that the request names as a parameter, `CompanyThreadLocal.getCompanyId()`, `ServiceContext.getCompanyId()`, or a parameter of a method that is not private.

Each finding fails the validation. Replace the call with `isCompanyAdmin()` and remove the variable, parameter or import that the replacement leaves unused. Report the message below to the developer with one row for each finding and return it as the failure note.

```markdown
**`isCompanyAdmin(long companyId)` is called with the company of the request or of the permission checker's user.** The request user always belongs to the request company, so call `isCompanyAdmin()` instead, and keep `isCompanyAdmin(long companyId)` for the company of a model. For additional questions, use #t-core-infrastructure on Slack.

| File | Line | Call | Fix |
| --- | --- | --- | --- |
| <file> | <line> | isCompanyAdmin(<argument>) | isCompanyAdmin() |
```

## Time Estimate

~1-5 sec for the command (static, no build), plus reading each line it prints.