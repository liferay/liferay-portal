# Append Replacement Loop

Flags a `Matcher.appendReplacement` call that the branch adds in hand written Java whose module compiles at Java 9 or later. `Matcher.replaceAll(Function<MatchResult, String>)` resets the matcher, calls the function once for each match in order, and appends the text between the matches, so a `while (matcher.find())` loop that appends one replacement per match and ends with `appendTail` is the same work in one expression, without the `StringBuffer`, `StringBuilder` or `StringBundler` the loop needs.

## Source Formatter Candidate

This validation stands in for a Source Formatter check. Source Formatter catches the same code at format time and in CI without a pr-check run, so the check is the intended home of this rule, and this validation is the guard until it lands. When the check lands in `modules/util/source-formatter`, delete this file and its entry in `SKILL.md`.

- Check: `JavaAppendReplacementCheck`
- Source Formatter pull request: https://github.com/ling-alan-huang/liferay-portal/pull/4458
- Ticket: LPD-120099

## Match

`\.java$ &! ^modules/third-party/`

The match leaves out `modules/third-party`, whose sources follow their upstream projects.

## Command

This check is static and needs no build. It reads each changed Java file the branch keeps, skips a file that carries the `@generated` marker and a file whose closest `build.gradle` sets `sourceCompatibility` below Java 9 (`"1.x"` or `JavaVersion.VERSION_1_x`, because `replaceAll` with a `Function` needs Java 9), drops comments and string literals, and reports each `appendReplacement(` on a line the branch adds. Each finding prints as `<path>:<line>: calls appendReplacement, which Matcher.replaceAll with a Function can replace`.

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
		if (removeCommentsAndLiterals($0) ~ /(^|[^A-Za-z0-9_$])appendReplacement[[:space:]]*\(/) {
			print FILENAME ":" FNR ": calls appendReplacement, which Matcher.replaceAll with a Function can replace"
		}
	}
'

FINDINGS=$(
	bash "${SKILL_DIR}/select_paths.sh" "${MERGE_BASE}" "${VALIDATION_FILE}" | while IFS= read -r FILE
	do
		[[ -f ${FILE} ]] || continue

		command grep --fixed-strings --quiet 'appendReplacement' "${FILE}" || continue

		command grep --fixed-strings --quiet '@generated' "${FILE}" && continue

		DIRECTORY=$(dirname "${FILE}")

		while [[ ${DIRECTORY} != "." ]] &&
			[[ ! -f ${DIRECTORY}/build.gradle ]]
		do
			DIRECTORY=$(dirname "${DIRECTORY}")
		done

		if [[ -f ${DIRECTORY}/build.gradle ]] &&
			command grep --extended-regexp --quiet --regexp='^sourceCompatibility = ("1\.[0-9]+"|JavaVersion\.VERSION_1_[0-9]+)' "${DIRECTORY}/build.gradle"
		then
			continue
		fi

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

When `${FINDINGS}` is empty, the branch adds no `appendReplacement` call to Java 9 or later code, so the validation passes.

Otherwise, read the loop around each line. A line is not a finding when the loop cannot become one `replaceAll` call:

- Its body throws a checked exception, which the `Function` cannot throw.
- It stops before the last match, such as a `break`, a `return` or a single `find()` instead of a loop.
- The builder also receives text other than the replacements and the text between the matches, or the loop reads the builder's length.
- It moves the matcher with `region`, `reset` or `find(int)`, or reads the matcher's position for something other than the replacement.
- Work that runs after the `appendReplacement` call in the same iteration would run before the replacement is appended, and the order is visible.

Every other line is a finding, and the validation fails. Report the message below to the developer with one row for each finding and return it as the failure note.

```markdown
**An `appendReplacement` loop repeats what `Matcher.replaceAll` does.** Replace each loop below with `matcher.replaceAll(matchResult -> ...)` and keep every `Matcher.quoteReplacement` call, because `replaceAll` reads `$` and `\` in the returned replacement the same way `appendReplacement` does. For additional questions, use #t-core-infrastructure on Slack.

| File | Line | Fix |
| --- | --- | --- |
| <file> | <line> | <replace the loop with matcher.replaceAll(matchResult -> ...)> |
```

## Time Estimate

~1-5 sec for the command (static, no build), plus reading each loop it prints.