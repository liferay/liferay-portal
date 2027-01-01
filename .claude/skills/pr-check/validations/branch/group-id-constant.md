# Group ID Constant

Flags a `CompanyConstants.SYSTEM` that the branch adds where the value is a group ID. `CompanyConstants.SYSTEM` stands for the system scope where a company ID is expected. A group ID is compared with and written as `GroupConstants.DEFAULT_PARENT_GROUP_ID`. The replacement changes nothing at run time because both constants are 0. It makes the code name the kind of ID that it holds.

## Source Formatter Candidate

This validation stands in for a Source Formatter check. Source Formatter catches the same code at format time and in CI without a pr-check run, so the check is the intended home of this rule, and this validation is the guard until it lands. When the check lands in `modules/util/source-formatter`, delete this file and its entry in `SKILL.md`.

- Check: `GroupIdConstantCheck`
- Source Formatter pull request: https://github.com/ling-alan-huang/liferay-portal/pull/4484
- Ticket: LPD-124711

## Match

`\.(java|jsp|jspf|jspx|tag)$ &! ^(modules/third-party|modules/util/source-formatter/src/test|workspaces)/`

The match leaves out `modules/third-party`, whose sources follow their upstream projects, `workspaces`, and the test cases of Source Formatter, which hold such code on purpose.

## Command

This check is static and needs no build. It reads each changed file the branch keeps, joins it into one text, and finds each `CompanyConstants.SYSTEM` that touches a line the branch adds. A group ID below is an expression whose last name is `groupId` or ends with `GroupId`, such as `_groupId`, `companyGroupId`, or `group.getGroupId()`. The command prints the constant in these places:

- `assigned to a group ID`: It is the value of a variable or field that is a group ID.
- `compared with a group ID`: A group ID is on the other side of `==` or `!=`, or is another argument of the same `assertEquals` call.
- `listed as a group ID`: It is an element of an array initializer that has a group ID as another element or that is assigned to a list of group IDs, or it is an argument of `ArrayUtil.append` or `ArrayUtil.contains` whose first argument is a list of group IDs. The last name of such a list is `groupIds` or ends with `GroupIds`.
- `value of a group ID key`: It is the argument right after the string `"groupId"` or a string that ends with `GroupId`.
- `argument <position> of <call>`: It is an argument of any other method or constructor, and the parameter at that position, counted from 1, is a group ID or a list of group IDs. The command leaves out a call whose name refers to a company, such as `setCompanyId`, and the argument right after the string `"companyId"` or a string that ends with `CompanyId`.

To read the name of a parameter, the command looks for the declarations of the method with the same number of parameters. It reads the changed file when the call has no receiver and `<Class>.java` when the call is a constructor or a static call. For any other call, it reads the file named after the variable, such as `GroupLocalService.java` for `_groupLocalService`. It prints nothing when no declaration takes a group ID at that position. It adds ` (judge)` to the line when only some of them do or when it finds no declaration.

Each finding prints as `<path>:<line>: <place>`.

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
	function flatten(text) {
		gsub(/"([^"\\]|\\.)*"/, "", text)
		gsub(/[[:space:]]+/, " ", text)

		while (gsub(/\([^()]*\)|\[[^][]*\]|\{[^{}]*\}|<[A-Za-z0-9_?., ]*>/, "", text)) {
		}

		return text
	}

	function getArgumentUse(call, constructor, count, name, position,    declarations, edge, groupIdDeclarations, parameters, start, text) {
		start = 1
		text = getDeclaringText(call, constructor)

		while (match(substr(text, start), "[^A-Za-z0-9_.]" name "[[:space:]]*\\(")) {
			start += RSTART + RLENGTH - 1
			edge = getEdge(start - 1, 1, text)

			if ((split(flatten(substr(text, start, edge - start)), parameters, ",") != count) || (parameters[position] !~ /([A-Za-z0-9_]|\.\.\.) [A-Za-z0-9_]+ ?$/) || (parameters[position] ~ /^ ?new /)) {
				continue
			}

			declarations++

			if (parameters[position] ~ /((^|[^A-Za-z0-9])g|G)roupIds? ?$/) {
				groupIdDeclarations++
			}
		}

		if (declarations && !groupIdDeclarations) {
			return ""
		}

		return "argument " position " of " call ((declarations && (declarations == groupIdDeclarations)) ? "" : " (judge)")
	}

	function getDeclaringText(call, constructor,    command, count, file, line, name, names, text) {
		count = split(call, names, ".")

		if (!constructor && (count == 1)) {
			return all
		}

		name = names[constructor ? count : count - 1]

		sub(/^_/, "", name)

		command = "git ls-files \"*/" toupper(substr(name, 1, 1)) substr(name, 2) ".java\""

		while ((command | getline file) > 0) {
			while ((getline line < file) > 0) {
				text = text line "\n"
			}

			close(file)
		}

		close(command)

		return text
	}

	function getEdge(position, step, text,    c, depth, size) {
		size = length(text)

		for (position += step; (position >= 1) && (position <= size); position += step) {
			c = substr(text, position, 1)

			if (c == "\"") {
				position += step

				while ((position > 1) && (position < size) && ((substr(text, position, 1) != "\"") || (substr(text, position - 1, 1) == "\\"))) {
					position += step
				}
			}
			else if (index((step > 0) ? "([{" : ")]}", c)) {
				depth++
			}
			else if (index((step > 0) ? ")]}" : "([{", c)) {
				if (depth == 0) {
					break
				}

				depth--
			}
			else if (((c == ";") && (depth == 0)) || (substr(text, position, 2) ~ /^(<%|%>)$/)) {
				break
			}
		}

		return position
	}

	function getRow(position,    text) {
		text = substr(all, 1, position)

		return 1 + gsub(/\n/, "", text)
	}

	function getUse(start, end,    after, arguments, before, call, closing, constructor, count, grouped, i, name, opening) {
		closing = getEdge(end, 1, all)
		opening = getEdge(start, -1, all)

		before = substr(all, opening + 1, start - opening - 1)

		if (before ~ /"([A-Za-z0-9_]*G|g)roupId"[[:space:]]*,[[:space:]]*$/) {
			return "value of a group ID key"
		}

		if (before ~ /"([A-Za-z0-9_]*C|c)ompanyId"[[:space:]]*,[[:space:]]*$/) {
			return ""
		}

		after = flatten(substr(all, end + 1, closing - end - 1))
		before = flatten(before)

		if (sub(/ ?[!=]= ?$/, "", before)) {
			return isGroupId(before) ? "compared with a group ID" : ""
		}

		if (sub(/^ ?[!=]= ?/, "", after)) {
			sub(/[^A-Za-z0-9_. ].*$/, "", after)

			return isGroupId(after) ? "compared with a group ID" : ""
		}

		if (sub(/ ?= ?$/, "", before)) {
			return isGroupId(before) ? "assigned to a group ID" : ""
		}

		call = substr(all, 1, opening - 1)
		count = split(before "." after, arguments, ",")
		grouped = (call ~ /((^|[^A-Za-z0-9])g|G)roupIds[[:space:]]*=[[:space:]]*(new[[:space:]]+[A-Za-z]+\[\][[:space:]]*)?$/)

		for (i = 1; i <= count; i++) {
			if (isGroupId(arguments[i])) {
				grouped = 1
			}
		}

		if (substr(all, opening, 1) == "{") {
			return (grouped && (substr(all, closing, 1) == "}")) ? "listed as a group ID" : ""
		}

		if (substr(all, opening, 1) != "(") {
			return ""
		}

		sub(/(<[][A-Za-z0-9_?., <>]*>)?[[:space:]]*$/, "", call)

		constructor = (call ~ /[^A-Za-z0-9_]new[[:space:]]+[A-Za-z0-9_.]+$/)

		sub(/^.*[^A-Za-z0-9_.]/, "", call)

		name = call

		sub(/^.*\./, "", name)

		if (name == "assertEquals") {
			return grouped ? "compared with a group ID" : ""
		}

		if ((call ~ /^ArrayUtil\.(append|contains)$/) && (arguments[1] ~ /((^|[^A-Za-z0-9])g|G)roupIds ?$/)) {
			return "listed as a group ID"
		}

		if ((name == "") || (name ~ /^(if|return|while)$/) || (name ~ /[Cc]ompan(ies|y)/)) {
			return ""
		}

		return getArgumentUse(call, constructor, count, name, split(before ".", arguments, ","))
	}

	function isAdded(first, last,    row) {
		for (row = first; row <= last; row++) {
			if (index(added, "," row ",")) {
				return 1
			}
		}

		return 0
	}

	function isGroupId(text) {
		return (text ~ /((^|[^A-Za-z0-9])g|G)roupId ?$/)
	}

	{
		all = all $0 "\n"
	}

	END {
		position = 1

		while (match(substr(all, position), /CompanyConstants\.[[:space:]]*SYSTEM/)) {
			start = position + RSTART - 1
			end = start + RLENGTH - 1
			position = end + 1

			if ((substr(all, position, 1) ~ /[A-Za-z0-9_]/) || !isAdded(getRow(start), getRow(end))) {
				continue
			}

			use = getUse(start, end)

			if (use != "") {
				print FILENAME ":" getRow(start) ": " use
			}
		}
	}
'

FINDINGS=$(
	bash "${SKILL_DIR}/select_paths.sh" "${MERGE_BASE}" "${VALIDATION_FILE}" | while IFS= read -r FILE
	do
		[[ -f ${FILE} ]] || continue

		command grep --fixed-strings --quiet 'CompanyConstants.' "${FILE}" || continue

		ADDED_LINES=$(git diff --unified=0 "${MERGE_BASE}...HEAD" -- "${FILE}" | awk "${ADDED}")

		[[ ${ADDED_LINES} != , ]] || continue

		awk -v added="${ADDED_LINES}" "${SCAN}" "${FILE}"
	done
)

printf '%s' "${FINDINGS}"
```

**Judge this from `${FINDINGS}` and never from the exit status**, which carries no verdict in either direction. The loop's status is whatever its last iteration happened to leave behind, so a clean branch can exit nonzero and a branch with findings can exit zero.

Run the command from `${REPO_ROOT}`, with the branch checked out and the working tree clean. The scan reads the files of the working tree and compares their paths with the diff, which names every path from the repository root, so from any directory below it, no path matches and the check passes without reporting anything.

When `${FINDINGS}` is empty, the branch adds no `CompanyConstants.SYSTEM` that can be a group ID, so the validation passes.

Otherwise, judge each line:

- A line without `(judge)` is a finding.
- A line with `(judge)` is a finding when the called method takes a group ID at that position. Open its declaration to read the name of the parameter. When the call only passes the value on, such as `String.valueOf` or the `thenReturn` of a mock, the line is a finding when the value ends up as a group ID, such as the return value of a mocked `getGroupId()`.

When no line is a finding, the validation passes. Otherwise, the validation fails. Replace the constant with `GroupConstants.DEFAULT_PARENT_GROUP_ID`, import `com.liferay.portal.kernel.model.GroupConstants`, and remove the import of `CompanyConstants` when nothing else in the file uses it. Report the message below to the developer with one row for each finding and return it as the failure note.

```markdown
**`CompanyConstants.SYSTEM` is used as a group ID.** It stands for the system scope where a company ID is expected, so use `GroupConstants.DEFAULT_PARENT_GROUP_ID` for a group ID. Nothing changes at run time because both constants are 0. For additional questions, use #t-core-infrastructure on Slack.

| File | Line | Place | Fix |
| --- | --- | --- | --- |
| <file> | <line> | <place> | GroupConstants.DEFAULT_PARENT_GROUP_ID |
```

## Time Estimate

~1-5 sec for the command (static, no build), plus reading the code behind each line it marks with `(judge)`.