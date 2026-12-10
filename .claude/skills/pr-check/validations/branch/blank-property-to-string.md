# Blank Property to String

Flags an `ArrayUtil.toString` or `ListUtil.toString` call whose property is blank or null (`StringPool.BLANK`, `""`, `(String)null` or `StringPool.NULL`), as in `ListUtil.toString(groupIds, StringPool.BLANK)`. With a blank property these overloads join `String.valueOf` of each element, which is what `StringUtil.merge` does without a bean property lookup, so the call joins through `StringUtil.merge` instead, as in `StringUtil.merge(groupIds)`, and leaves out a `StringPool.COMMA` delimiter, the merge default.

## Source Formatter Candidate

This validation stands in for a Source Formatter check. Source Formatter catches the same code at format time and in CI without a pr-check run, so the check is the intended home of this rule, and this validation is the guard until it lands. When the check lands in `modules/util/source-formatter`, delete this file and its entry in `SKILL.md`.

- Check: `BlankPropertyToStringCheck`
- Source Formatter pull request: https://github.com/ling-alan-huang/liferay-portal/pull/4461
- Ticket: LPD-120702

## Match

`\.(java|jsp|jspf)$`

## Command

This check is static and needs no build. It reads each changed Java, JSP and JSPF file the branch keeps, drops comments, and reports each `ArrayUtil.toString` or `ListUtil.toString` call that starts on a line the branch adds when it has two or three arguments and its second argument, without whitespace, is `StringPool.BLANK`, `""`, `(String)null` or `StringPool.NULL`.

String literals are kept as they are, so a real property name such as `"descriptiveName"` never reads as blank, and the arguments are split only at the top level, so a blank literal inside a nested call is never taken for the property. A call with a real property name, an `Accessor` or a `Function` is not reported, a qualified call such as `com.liferay.portal.kernel.util.ListUtil.toString` or a call on another class whose name ends in `ListUtil` is not either, and neither are the calls in `ArrayUtilTest` and `ListUtilTest`, which test `toString` itself. Each finding prints as `<path>:<line>: joins <class>.toString with a blank property, which StringUtil.merge does without a bean property lookup`.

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
	function getRow(position,    text) {
		text = substr(all, 1, position)

		return 1 + gsub(/\n/, "", text)
	}

	function isBlank(argument) {
		gsub(/[[:space:]]+/, "", argument)

		return (argument == "StringPool.BLANK") || (argument == "\"\"") ||
			(argument == "(String)null") || (argument == "StringPool.NULL")
	}

	function parseArguments(open,    c, i, level, quote, size) {
		count = 1
		level = 0
		second = ""
		size = length(all)

		for (i = open + 1; i <= size; i++) {
			c = substr(all, i, 1)

			if ((c == "\"") || (c == "\047")) {
				quote = c

				if (count == 2) {
					second = second c
				}

				for (i++; (i <= size) && (substr(all, i, 1) != quote); i++) {
					if (count == 2) {
						second = second substr(all, i, 1)
					}

					if (substr(all, i, 1) == "\\") {
						i++

						if (count == 2) {
							second = second substr(all, i, 1)
						}
					}
				}

				if (count == 2) {
					second = second quote
				}

				continue
			}

			if ((c == "(") || (c == "[") || (c == "{")) {
				level++
			}
			else if ((c == ")") || (c == "]") || (c == "}")) {
				if (level == 0) {
					return 1
				}

				level--
			}
			else if ((c == ",") && (level == 0)) {
				count++

				continue
			}

			if (count == 2) {
				second = second c
			}
		}

		return 0
	}

	function removeComments(line,    c, i, j, quote, size, text) {
		if (!comment && (line !~ /\//)) {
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

				continue
			}

			c = substr(line, i, 1)

			if ((c == "\"") || (c == "\047")) {
				quote = c
				text = text c

				for (i++; (i <= size) && (substr(line, i, 1) != quote); i++) {
					text = text substr(line, i, 1)

					if (substr(line, i, 1) == "\\") {
						i++
						text = text substr(line, i, 1)
					}
				}

				text = text quote

				continue
			}

			if (substr(line, i, 2) == "//") {
				return text
			}

			if (substr(line, i, 2) == "/*") {
				comment = 1
				i++

				continue
			}

			text = text c
		}

		return text
	}

	{
		all = all removeComments($0) "\n"
	}

	END {
		p = 0
		rest = all

		while (match(rest, /(ArrayUtil|ListUtil)[[:space:]]*\.[[:space:]]*toString[[:space:]]*\(/)) {
			start = p + RSTART
			p += RSTART + RLENGTH - 1
			rest = substr(rest, RSTART + RLENGTH)

			if ((start > 1) && (substr(all, start - 1, 1) ~ /[A-Za-z0-9_$.]/)) {
				continue
			}

			if (!parseArguments(p) || ((count != 2) && (count != 3)) || !isBlank(second)) {
				continue
			}

			className = (substr(all, start, 9) == "ArrayUtil") ? "ArrayUtil" : "ListUtil"

			print FILENAME ":" getRow(start) ": joins " className ".toString with a blank property, which StringUtil.merge does without a bean property lookup"
		}
	}
'

FINDINGS=$(
	bash "${SKILL_DIR}/select_paths.sh" "${MERGE_BASE}" "${VALIDATION_FILE}" | while IFS= read -r FILE
	do
		[[ -f ${FILE} ]] || continue

		if [[ ${FILE} == */ArrayUtilTest.java ]] || [[ ${FILE} == */ListUtilTest.java ]]
		then
			continue
		fi

		command grep --extended-regexp --quiet '(ArrayUtil|ListUtil)[[:space:]]*\.[[:space:]]*toString' "${FILE}" || continue

		LINES=$(git diff --unified=0 "${MERGE_BASE}...HEAD" -- "${FILE}" | awk "${ADDED}")

		[[ -z ${LINES} ]] && continue

		awk "${SCAN}" "${FILE}" | while IFS= read -r FINDING
		do
			LINE=${FINDING#"${FILE}":}
			LINE=${LINE%%:*}

			if command grep --fixed-strings --line-regexp --quiet "${LINE}" <<< "${LINES}"
			then
				echo "${FINDING}"
			fi
		done
	done
)

printf '%s' "${FINDINGS}"
```

**Judge this from `${FINDINGS}` and never from the exit status**, which carries no verdict in either direction. The loop's status is whatever its last iteration happened to leave behind, so a clean branch and a branch with findings can both exit 0.

Run the command from `${REPO_ROOT}`, with the branch checked out and the working tree clean. The scan reads the files of the working tree and compares their paths with the diff, which names every path from the repository root, so from any directory below it, no path matches and the check passes without reporting anything.

Use `while read` rather than a `for` over an unquoted substitution, so a path holding whitespace stays one file rather than splitting into several.

When `${FINDINGS}` is empty, the branch adds no `ArrayUtil.toString` or `ListUtil.toString` call with a blank property, so the validation passes.

Otherwise, read the code each line names. A line is not a finding when the call sits inside a JSP comment, which the scan does not drop. Every other line is a finding, and the validation fails. Report the message below to the developer with one row for each finding and return it as the failure note.

```markdown
**A blank property is joined through a bean property lookup.** Join the values with `StringUtil.merge` instead of `ArrayUtil.toString` or `ListUtil.toString` with a blank or null property, and leave out a `StringPool.COMMA` delimiter, the merge default. `StringUtil.merge` returns `null` for a `null` list or array, where `toString` returned an empty string. For additional questions, use #t-core-infrastructure on Slack.

| File | Line | Call | Fix |
| --- | --- | --- | --- |
| <file> | <line> | <call> | <StringUtil.merge(list) or StringUtil.merge(list, delimiter)> |
```

## Time Estimate

~1-5 sec for the command (static, no build), plus reading each line it prints.