# Locale Of

Flags a `Locale` constructor call that the branch adds in hand written Java. The `Locale` constructors have been deprecated since Java 19. `Locale.of` takes the same arguments and returns an equal `Locale`, but it can return a shared instance where the constructor always returns a new one, so `Locale.of("en", "US")` is `Locale.US` and `Locale.of("")` is `Locale.ROOT`.

## Source Formatter Candidate

This validation stands in for a Source Formatter check. Source Formatter catches the same code at format time and in CI without a pr-check run, so the check is the intended home of this rule, and this validation is the guard until it lands. When the check lands in `modules/util/source-formatter`, delete this file and its entry in `SKILL.md`.

- Check: `JavaLocaleOfCheck`
- Source Formatter pull request: https://github.com/ling-alan-huang/liferay-portal/pull/4466
- Ticket: LPD-122238

## Match

`\.java$ &! ^(modules/third-party|workspaces)/`

The match leaves out `modules/third-party`, whose sources follow their upstream projects, and `workspaces`, whose projects set their own Java level.

## Command

This check is static and needs no build. It reads each changed Java file the branch keeps, skips generated files and files of a module that compiles below Java 19, drops comments and string literals, and reports each `new Locale(` or `new java.util.Locale(` call when the call touches a line the branch adds. The call is matched on text, so a call that Source Formatter wrapped onto the next line is found too.

A `new Locale(` call counts only when the file imports `java.util.Locale`, since otherwise the simple name names another class. Two kinds of call are left out, because `Locale.of` would change what they mean:

- The call is an operand of `==` or `!=`.
- The call is assigned to a variable or field that the same file compares with `==` or `!=` to anything other than `null`, such as a sentinel that must not be identical to any other `Locale`.

A generated file carries the `@generated` Javadoc marker. The scan matches it case insensitively, so the `@Generated` annotation on REST Builder output is covered too.

A module compiles below Java 19 when the nearest `build.gradle` above the file sets `sourceCompatibility` or `targetCompatibility` to a lower version, such as `"1.8"`, `"17"`, or the matching `JavaVersion` constant. The scan skips such a module because `Locale.of` does not exist there.

Each finding prints as `<path>:<line>: new <class>(...) -> <class>.of(...)`, where `<class>` is `Locale` or `java.util.Locale` and the line is the one that holds `new`.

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

	function hasNonNullOperand(pattern, operandAfter,    offset, operand) {
		offset = 1

		while (match(substr(all, offset), pattern)) {
			operand = substr(all, offset + RSTART - 1, RLENGTH)
			offset += RSTART + RLENGTH - 1

			if (operandAfter) {
				sub(/^.*[!=]=[[:space:]]*/, "", operand)
			}
			else {
				sub(/[[:space:]]*[!=]=.*$/, "", operand)
			}

			if (operand != "null") {
				return 1
			}
		}

		return 0
	}

	function isAdded(first, last,    row) {
		for (row = first; row <= last; row++) {
			if (index(added, "," row ",")) {
				return 1
			}
		}

		return 0
	}

	function isComparedByIdentity(name,    pattern) {
		pattern = name

		gsub(/\$/, "\\$", pattern)

		if (hasNonNullOperand("(^|[^A-Za-z0-9_$])" pattern "[[:space:]]*[!=]=[[:space:]]*[A-Za-z0-9_$]*", 1)) {
			return 1
		}

		return hasNonNullOperand("[A-Za-z0-9_$]*[[:space:]]*[!=]=[[:space:]]*" pattern "([^A-Za-z0-9_$]|$)", 0)
	}

	function isIdentifierPart(c) {
		return (c ~ /[A-Za-z0-9_$]/)
	}

	function removeCommentsAndLiterals(line,    c, i, j, size, text) {
		if (!block && !comment && (line !~ /["\/\047]/)) {
			return line
		}

		size = length(line)
		text = ""

		for (i = 1; i <= size; i++) {
			c = substr(line, i, 1)

			if (comment) {
				if (substr(line, i, 2) == "*/") {
					comment = 0
					text = text "  "
					i++
				}
				else {
					text = text " "
				}
			}
			else if (block) {
				if (substr(line, i, 3) == "\"\"\"") {
					block = 0
					text = text "   "
					i += 2
				}
				else {
					text = text " "
				}
			}
			else if (substr(line, i, 2) == "//") {
				for (; i <= size; i++) {
					text = text " "
				}
			}
			else if (substr(line, i, 2) == "/*") {
				comment = 1
				text = text "  "
				i++
			}
			else if (substr(line, i, 3) == "\"\"\"") {
				block = 1
				text = text "   "
				i += 2
			}
			else if ((c == "\"") || (c == "\047")) {
				for (j = i + 1; (j <= size) && (substr(line, j, 1) != c); j++) {
					if (substr(line, j, 1) == "\\") {
						j++
					}
				}

				if (j > size) {
					j = size
				}

				for (; i <= j; i++) {
					text = text " "
				}

				i--
			}
			else {
				text = text c
			}
		}

		return text
	}

	{
		all = all removeCommentsAndLiterals($0) "\n"
	}

	END {
		imported = (all ~ /(^|\n)import[[:space:]]+java\.util\.Locale[[:space:]]*;/)
		position = 1
		size = length(all)

		while (match(substr(all, position), /new[[:space:]]+(java\.util\.)?Locale[[:space:]]*\(/)) {
			start = position + RSTART - 1
			open = start + RLENGTH - 1
			position = open + 1

			if ((start > 1) && isIdentifierPart(substr(all, start - 1, 1))) {
				continue
			}

			className = substr(all, start, RLENGTH)

			sub(/^new[[:space:]]+/, "", className)
			sub(/[[:space:]]*\($/, "", className)

			if ((className == "Locale") && !imported) {
				continue
			}

			before = start - 1

			while ((before >= 1) && (substr(all, before, 1) ~ /[[:space:]]/)) {
				before--
			}

			if ((before > 1) && (substr(all, before - 1, 2) ~ /^[!=]=$/)) {
				continue
			}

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

			after = callEnd + 1

			while ((after <= size) && (substr(all, after, 1) ~ /[[:space:]]/)) {
				after++
			}

			if (substr(all, after, 2) ~ /^[!=]=$/) {
				continue
			}

			if ((before > 1) && (substr(all, before, 1) == "=") && (substr(all, before - 1, 1) !~ /[!=<>]/)) {
				nameEnd = before - 1

				while ((nameEnd >= 1) && (substr(all, nameEnd, 1) ~ /[[:space:]]/)) {
					nameEnd--
				}

				for (nameStart = nameEnd + 1; (nameStart > 1) && isIdentifierPart(substr(all, nameStart - 1, 1)); nameStart--) {
				}

				if ((nameStart <= nameEnd) && isComparedByIdentity(substr(all, nameStart, nameEnd - nameStart + 1))) {
					continue
				}
			}

			if (isAdded(getRow(start), getRow(callEnd))) {
				print FILENAME ":" getRow(start) ": new " className "(...) -> " className ".of(...)"
			}
		}
	}
'

FINDINGS=$(
	bash "${SKILL_DIR}/select_paths.sh" "${MERGE_BASE}" "${VALIDATION_FILE}" | while IFS= read -r FILE
	do
		[[ -f ${FILE} ]] || continue

		command grep --fixed-strings --quiet 'Locale' "${FILE}" || continue

		if command grep \
			--extended-regexp \
			--ignore-case \
			--quiet \
			--regexp='^[[:space:]]*(\*[[:space:]]*@generated|@generated\()' \
			"${FILE}"
		then
			continue
		fi

		DIR=$(dirname "${FILE}")

		while [[ ${DIR} != . ]] && [[ ! -f ${DIR}/build.gradle ]]
		do
			DIR=$(dirname "${DIR}")
		done

		if [[ -f ${DIR}/build.gradle ]] &&
			command grep \
				--extended-regexp \
				--quiet \
				--regexp='(source|target)Compatibility[[:space:]]*=[[:space:]]*(JavaVersion\.VERSION_|[^0-9[:space:]]?)([1-9]|1[0-8]|1[._][0-9]+)([^0-9._]|$)' \
				"${DIR}/build.gradle"
		then
			continue
		fi

		ADDED_LINES=$(git diff --unified=0 "${MERGE_BASE}...HEAD" -- "${FILE}" | awk "${ADDED}")

		[[ ${ADDED_LINES} != , ]] || continue

		awk -v added="${ADDED_LINES}" "${SCAN}" "${FILE}"
	done
)

printf '%s' "${FINDINGS}"
```

**Judge this from `${FINDINGS}` and never from the exit status**, which carries no verdict in either direction. The loop's status is whatever its last iteration happened to leave behind, so a clean branch can exit nonzero and a branch with findings can exit zero.

Run the command from `${REPO_ROOT}`, with the branch checked out and the working tree clean. The scan reads the files of the working tree and compares their paths with the diff, which names every path from the repository root, so from any directory below it, no path matches and the check passes without reporting anything.

Use `while read` rather than a `for` over an unquoted substitution, so a path holding whitespace stays one file rather than splitting into several.

When `${FINDINGS}` is empty, the branch adds no `Locale` constructor call that `Locale.of` can replace, so the validation passes.

Otherwise, read the code around each line. A line is not a finding when the `Locale` it creates must stay a distinct object, such as one that is passed to code that compares it with `==`, keeps it in an `IdentityHashMap`, or checks it with `assertNotSame`.

Every other line is a finding, and the validation fails. Replace `new Locale(` with `Locale.of(` and `new java.util.Locale(` with `java.util.Locale.of(`, and keep the arguments. Report the message below to the developer with one row for each finding and return it as the failure note.

```markdown
**The `Locale` constructors have been deprecated since Java 19.** Replace each call below with `Locale.of`, which takes the same arguments and returns an equal `Locale`. For additional questions, use #t-core-infrastructure on Slack.

| File | Line | Call | Fix |
| --- | --- | --- | --- |
| <file> | <line> | new <class>(...) | <class>.of(...) |
```

## Time Estimate

~1-5 sec for the command (static, no build), plus reading each line it prints.