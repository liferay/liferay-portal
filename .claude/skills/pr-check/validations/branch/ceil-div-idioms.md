# Ceil Div Idioms

Flags integer rounding mistakes and old idioms that `Math.ceilDiv` of JDK 18 replaces. A `Math.ceil` or `Math.floor` around an integer division does nothing, because the division truncates before the call sees it. The ceiling idioms `(int)Math.ceil((double)a / b)`, `(int)Math.ceil(a / 2.0)`, `(a + b - 1) / b`, and `a / b + ((a % b == 0) ? 0 : 1)` state the intent less directly than `Math.ceilDiv(a, b)`.

## Source Formatter Candidate

This validation stands in for a Source Formatter check. Source Formatter catches the same code at format time and in CI without a pr-check run, so the check is the intended home of this rule, and this validation is the guard until it lands. When the check lands in `modules/util/source-formatter`, delete this file and its entry in `SKILL.md`.

- Check: `JavaCeilDivCheck`
- Source Formatter pull request: https://github.com/ling-alan-huang/liferay-portal/pull/4456
- Ticket: LPD-120059

## Match

`\.java$ &! ^modules/third-party/`

The match leaves out `modules/third-party`, whose sources follow their upstream projects.

## Command

This check is static and needs no build. It reads each changed Java file the branch keeps, skips generated files and files of a module that compiles below Java 18, drops comments and string literals, and reports each candidate when the branch adds or changes a line from the start of the candidate through its end. A shell command cannot infer types, so it lists candidates by text and the judgment below decides which ones are findings. It uses `command grep` so each file is searched by the system grep rather than the shell's `grep` wrapper, which some environments route to another tool with its own defaults.

The candidates are matched on text, so a call split over several lines, as Source Formatter wraps a long line, is found too:

- `Math.ceil(...)` and `Math.floor(...)`, with or without `java.lang.`, whose argument holds a `/`. The cast `(int)` or `(long)` in front of the call is printed as `cast=int`, `cast=long`, or `cast=none`.
- `(... - 1) / b`, where the group holds a `- 1` term and the divisor `b`, an identifier, a dotted name, a call without arguments, or a number, is also a term of the group. A group that is the argument of a call is not matched.
- `a % b` compared with `0` by `==`, `!=`, or `>`, in a ternary that yields `0` and `1`, in a statement that also holds `a / b` for the same `a` and `b`.

A generated file carries the `@generated` Javadoc marker. The scan matches it case insensitively, so the `@Generated` annotation on REST Builder output is covered too. Any file carrying it is excluded before the scan, because its code comes from a template that the branch does not edit by hand.

A module compiles below Java 18 when the nearest `build.gradle` above the file sets `sourceCompatibility` to `1.x`, `9` through `17`, or the matching `JavaVersion` constant. The files of such a module are excluded, since `Math.ceilDiv` does not exist there. This covers `modules/test/jenkins-results-parser`, which sets `1.8`.

Each candidate prints as `<path>:<line>: <shape>`, where the line is the one that starts the candidate.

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
	function collapse(text) {
		gsub(/[[:space:]]+/, " ", text)
		sub(/^ /, "", text)
		sub(/ $/, "", text)

		return text
	}

	function escape(text) {
		gsub(/[][\\.()*+?{}|^$]/, "\\\\&", text)

		return text
	}

	function findClose(open,    i, level, c) {
		level = 0

		for (i = open; i <= length(all); i++) {
			c = substr(all, i, 1)

			if (c == "(") {
				level++
			}
			else if (c == ")") {
				level--

				if (level == 0) {
					return i
				}
			}
		}

		return 0
	}

	function findOpen(position,    i, level, c) {
		level = 0

		for (i = position; i >= 1; i--) {
			c = substr(all, i, 1)

			if (c == ")") {
				level++
			}
			else if (c == "(") {
				level--

				if (level == 0) {
					return i
				}
			}
		}

		return 0
	}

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

	function isDividendStart(open,    i, word) {
		i = open - 1

		while ((i >= 1) && (substr(all, i, 1) ~ /[[:space:]]/)) {
			i--
		}

		if (i < 1) {
			return 1
		}

		if (substr(all, i, 1) ~ /[A-Za-z0-9_$]/) {
			word = ""

			while ((i >= 1) && (substr(all, i, 1) ~ /[A-Za-z0-9_$]/)) {
				word = substr(all, i, 1) word
				i--
			}

			return word == "return"
		}

		return substr(all, i, 1) !~ /[].)*\/%]/
	}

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

					i = j
					c = " "
				}

				text = text c
			}
		}

		return text
	}

	{
		all = all removeCommentsAndLiterals($0) "\n"
	}

	END {
		operand = "[A-Za-z0-9_$.]+(\\(\\))?"
		space = "[[:space:]]*"

		rest = all
		offset = 0

		while (match(rest, "Math" space "\\." space "(ceil|floor)" space "\\(")) {
			start = offset + RSTART
			text = substr(rest, RSTART, RLENGTH)
			offset += RSTART
			rest = substr(rest, RSTART + 1)

			if ((start > 1) && (substr(all, start - 1, 1) ~ /[A-Za-z0-9_$]/)) {
				continue
			}

			method = text

			sub(/^Math[[:space:]]*\.[[:space:]]*/, "", method)
			sub(/[[:space:]]*\($/, "", method)

			stop = findClose(start + length(text) - 1)

			if (stop == 0) {
				continue
			}

			argument = substr(all, start + length(text), stop - start - length(text))

			if (argument !~ /\//) {
				continue
			}

			before = substr(all, (start > 40) ? start - 40 : 1, (start > 40) ? 40 : start - 1)

			sub(/java\.lang\.$/, "", before)

			cast = "none"

			if (match(before, /\([[:space:]]*(int|long)[[:space:]]*\)[[:space:]]*$/)) {
				cast = substr(before, RSTART, RLENGTH)

				gsub(/[^a-z]/, "", cast)
			}

			if (isAdded(getRow(start), getRow(stop))) {
				print FILENAME ":" getRow(start) ": Math." method "(" collapse(argument) ") cast=" cast
			}
		}

		rest = all
		offset = 0

		while (match(rest, "\\)" space "/" space operand)) {
			end = offset + RSTART
			text = substr(rest, RSTART, RLENGTH)
			offset += RSTART
			rest = substr(rest, RSTART + 1)

			open = findOpen(end)

			if ((open == 0) || !isDividendStart(open)) {
				continue
			}

			divisor = text

			sub(/^\)[[:space:]]*\/[[:space:]]*/, "", divisor)

			group = collapse(substr(all, open + 1, end - open - 1))

			compact = group

			gsub(/ /, "", compact)

			if (compact !~ /-1($|[-+)])/) {
				continue
			}

			if (compact !~ ("(^|[-+(])" escape(divisor) "($|[-+)])")) {
				continue
			}

			if (isAdded(getRow(open), getRow(end + RLENGTH - 1))) {
				print FILENAME ":" getRow(open) ": (" group ") / " divisor
			}
		}

		rest = all
		offset = 0

		while (match(rest, "\\(*" space operand space "%" space operand space "\\)*" space "(==|!=|>)" space "0" space "\\)*" space "\\?" space "(0" space ":" space "1|1" space ":" space "0)")) {
			start = offset + RSTART
			text = substr(rest, RSTART, RLENGTH)
			offset += RSTART + RLENGTH - 1
			rest = substr(rest, RSTART + RLENGTH)

			ternary = text

			sub(/^[( \t\n]+/, "", ternary)

			match(ternary, "^" operand)

			dividend = substr(ternary, 1, RLENGTH)
			ternary = substr(ternary, RLENGTH + 1)

			sub(/^[ \t\n]*%[ \t\n]*/, "", ternary)

			match(ternary, "^" operand)

			divisor = substr(ternary, 1, RLENGTH)

			first = start

			while ((first > 1) && (substr(all, first - 1, 1) !~ /[;{}]/)) {
				first--
			}

			last = index(substr(all, start), ";")

			last = (last == 0) ? length(all) : start + last - 1

			statement = substr(all, first, last - first + 1)

			if (!match(statement, "(^|[^A-Za-z0-9_$.])" escape(dividend) space "/" space escape(divisor) "($|[^A-Za-z0-9_$.(\\[])")) {
				continue
			}

			if (isAdded(getRow(first), getRow(last))) {
				print FILENAME ":" getRow(start) ": " dividend " / " divisor " + (" dividend " % " divisor " ...)"
			}
		}
	}
'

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

		DIR=$(dirname "${FILE}")

		while [[ ${DIR} != . ]] && [[ ! -f ${DIR}/build.gradle ]]
		do
			DIR=$(dirname "${DIR}")
		done

		if [[ -f ${DIR}/build.gradle ]] &&
			command grep \
				--extended-regexp \
				--quiet \
				--regexp='sourceCompatibility[[:space:]]*=[[:space:]]*("1\.[0-9]+"|"(9|1[0-7])"|JavaVersion\.VERSION_(1_[0-9]+|9|1[0-7])([^0-9]|$))' \
				"${DIR}/build.gradle"
		then
			continue
		fi

		LINES=$(git diff --unified=0 "${MERGE_BASE}...HEAD" -- "${FILE}" | awk "${ADDED}")

		[[ ${LINES} != , ]] || continue

		awk -v added="${LINES}" "${SCAN}" "${FILE}"
	done
)

printf '%s' "${FINDINGS}"
```

**Judge this from `${FINDINGS}` and never from the exit status**, which carries no verdict in either direction. The loop's status is whatever its last iteration happened to leave behind, so a clean branch and a branch with findings can both exit 0.

Run the command from `${REPO_ROOT}`, with the branch checked out and the working tree clean. The scan reads the files of the working tree and compares their paths with the diff, which names every path from the repository root, so from any directory below it, no path matches and the check passes without reporting anything.

Use `while read` rather than a `for` over an unquoted substitution, so a path holding whitespace stays one file rather than splitting into several.

When `${FINDINGS}` is empty, the branch adds none of the candidates, so the validation passes.

Otherwise, read the code each line names. The command only matches text, so find the type of every operand from its local declaration, parameter, or field. An operand is integral when it is an integer literal, a `.length()` or `.size()` call, an array `.length`, a cast to `int`, `long`, `short`, or `byte`, or a variable or field declared as `int`, `long`, `short`, `byte`, or one of their boxed types. A candidate is a finding in one of these cases:

- **`Math.ceil` or `Math.floor` around an integer division.** The argument is `a / b` with both operands integral, with or without an `(int)` or `(long)` cast around the call. The division truncates before the call sees it, so the call does nothing. Never suggest one fix: the right one depends on the intent, which is `Math.ceilDiv`, `Math.floorDiv`, a plain `/`, or a double division.
- **`(int)Math.ceil((double)a / b)`, the `(long)` form, or `(int)Math.ceil(a / (double)b)`.** `a` and `b` are integral and the result is cast back to `int` or `long`. Replace with `Math.ceilDiv(a, b)`. The two agree for every `int` unless `b` is 0: the double form then yields 0, `Integer.MAX_VALUE`, or `Integer.MIN_VALUE`, while `Math.ceilDiv` throws `ArithmeticException`. Say to use it when the divisor is never 0, and treat a positive integer literal as safe.
- **`(int)Math.ceil(a / 2.0)`.** `a` is integral and the divisor is a positive double literal with a zero fraction, such as `2.0`. Replace with `Math.ceilDiv(a, 2)`, which has the same zero divisor rule, and which a positive literal always satisfies.
- **`(a + b - 1) / b`.** The same `b` expression appears as a term of the group and as the divisor, the group holds one `- 1` term, and every operand is integral. Order, grouping, and further terms do not matter. Replace with `Math.ceilDiv(a, b)` only when `a` is never negative and `b` is always positive, because the idiom differs from `Math.ceilDiv` for a negative `a` and for a negative or zero `b`.
- **`a / b + ((a % b == 0) ? 0 : 1)`.** The same `a` and `b` in the division and the remainder, all integral, with the ternary yielding 1 for a non zero remainder, in any of the forms `== 0 ? 0 : 1`, `!= 0 ? 1 : 0`, and `> 0 ? 1 : 0`, and either order of the two summands. It has the same condition for `Math.ceilDiv`: `a` never negative and `b` always positive.

Skip a candidate, and do not report it, when:

- an operand is a `double` or `float`, whether by its declaration, a `(double)` cast on both sides, or a double literal other than the positive zero fraction one, such as `Math.ceil(x / 2.0)` with `double x`, or `(int)Math.ceil(price / 2)` with `double price`;
- the division is `(double)a / b` and the result is not cast back to `int` or `long`, so that the code wants the double value, as in `double ratio = (double)a / b` or `double pages = Math.ceil((double)a / b)`;
- the call is `Math.floor` around a division that has a `(double)` operand, such as `(int)Math.floor((double)a / b)`, which is not a mistake;
- the type of an operand cannot be found, or the operand is a call that returns something other than an integral value;
- the `b` terms differ, as in `(a + b - 1) / c`, `(a + b - 1) / 2` when `b` is not 2, or `(a + b - 2) / b`;
- the `a` or `b` of the remainder differs from the one of the division, or the ternary yields the opposite pair, such as `(a % b == 0) ? 1 : 0`;
- the line is not a candidate of the `Math.ceilDiv` family at all, such as a `Math.ceil` of a value that holds no division.

Every other candidate is a finding, and the validation fails. Report the message below to the developer with one row for each finding and return it as the failure note.

```markdown
**An integer rounding mistake or an old ceiling idiom that `Math.ceilDiv` of JDK 18 replaces is added.** `Math.ceil` or `Math.floor` around an integer division does nothing, because the division truncates first: use `Math.ceilDiv`, `Math.floorDiv`, a plain `/`, or a double division, whichever the code means. `(int)Math.ceil((double)a / b)` and `(int)Math.ceil(a / 2.0)` become `Math.ceilDiv(a, b)` when the divisor is never 0, because `Math.ceilDiv` throws where the double form yields 0, `Integer.MAX_VALUE`, or `Integer.MIN_VALUE`. `(a + b - 1) / b` and `a / b + ((a % b == 0) ? 0 : 1)` become `Math.ceilDiv(a, b)` when `a` is never negative and `b` is always positive. For additional questions, use #t-core-infrastructure on Slack.

| File | Line | Candidate | Fix |
| --- | --- | --- | --- |
| <file> | <line> | <candidate> | <replacement> |
```

## Time Estimate

~1-5 sec for the command (static, no build), plus reading each line it prints.
