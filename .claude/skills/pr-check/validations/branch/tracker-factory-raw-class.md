# Tracker Factory Raw Class

Flags a double cast that the branch adds around a call to a tracker factory method: `ServiceTrackerFactory.create` and `open`, `ServiceTrackerListFactory.open`, and the `open*` methods of `ServiceTrackerMapFactory`, such as `openSingleValueMap` and `openMultiValueMap`. These methods take the class of the service as `Class<? super S>`. A raw type is a supertype of each of its parameterizations, so a generic service is tracked by passing its raw class literal, such as `AMRequestHandler.class`, rather than `(Class<AMRequestHandler<?>>)(Class<?>)AMRequestHandler.class`. The result needs no cast through its raw type either when it is assigned to a variable of the parameterized type, because the declared type drives the inference of the service type.

## Source Formatter Candidate

This validation stands in for a Source Formatter check. Source Formatter catches the same code at format time and in CI without a pr-check run, so the check is the intended home of this rule, and this validation is the guard until it lands. When the check lands in `modules/util/source-formatter`, delete this file and its entry in `SKILL.md`.

- Check: `JavaServiceTrackerFactoryRawClassCheck`
- Source Formatter pull request: https://github.com/ling-alan-huang/liferay-portal/pull/4445
- Ticket: LPD-118440

## Match

`\.java$ &! ^modules/third-party/`

## Command

This check is static and needs no build. It walks each changed Java file that the branch keeps and that names one of the three factories, and it reads every call to one of the methods above, skipping a name that is part of a longer name. It reports two shapes, each at the line where its cast starts, and only when the branch adds that line, so a branch that leaves an existing cast alone does not fail on it.

- `class`: the second argument of the call, counted at the top level of the call and skipping string and character literals, is a double cast of a class literal, `(Class<X<...>>)(Class<?>)X.class`, where the outer cast and the class literal name the same type `X`, even when the cast wraps across lines.
- `result`: the call follows `= (X<...>)(X)`, a cast of the result through its raw type `X` in an assignment with `=`.

A double cast passed to any other method or constructor, such as `BundleContext.registerService`, `BundleContext.getServiceReferences`, `ServiceTracker`, or `Snapshot`, is not read, because those still take `Class<S>`. A single raw cast of the result, such as `(ServiceTrackerMap)ServiceTrackerMapFactory.openSingleValueMap(...)`, is not read either.

The check uses `command grep` so each file is searched by the system grep rather than the shell's `grep` wrapper, which some environments route to another tool with its own defaults. Each finding prints as `<path>:<line>: <shape>: <factory>.<method>`.

```bash
SCAN='
	function name(s) {
		gsub(/[[:space:]]/, "", s)

		return s
	}

	{
		text = text $0 "\n"
	}

	END {
		line = 1
		n = length(text)

		for (i = 1; i <= n; i++) {
			ch = substr(text, i, 1)

			if (ch == "\n") {
				line++

				continue
			}

			if (ch != "S") {
				continue
			}

			if ((i > 1) && (substr(text, i - 1, 1) ~ /[[:alnum:]_$.]/)) {
				continue
			}

			rest = substr(text, i, 120)

			if (!match(rest, /^ServiceTracker(List|Map)?Factory[[:space:]]*\.[[:space:]]*[[:alnum:]_]+\(/)) {
				continue
			}

			callLength = RLENGTH
			call = name(substr(rest, 1, callLength - 1))
			factory = substr(call, 1, index(call, ".") - 1)
			method = substr(call, index(call, ".") + 1)

			if (!(((factory == "ServiceTrackerFactory") && ((method == "create") || (method == "open"))) || ((factory == "ServiceTrackerListFactory") && (method == "open")) || ((factory == "ServiceTrackerMapFactory") && (method ~ /^open/)))) {
				continue
			}

			start = (i > 400) ? i - 400 : 1
			before = substr(text, start, i - start)

			if (match(before, /=[[:space:]]*\([[:space:]]*[[:alnum:]_]+[[:space:]]*<[^()]+>[[:space:]]*\)[[:space:]]*\([[:space:]]*[[:alnum:]_]+[[:space:]]*\)[[:space:]]*$/) && (substr(before, RSTART - 1, 1) !~ /[!%&*+\/<=>^|-]/)) {
				cast = substr(before, RSTART + 1)
				outer = cast

				sub(/^[[:space:]]*\(/, "", outer)
				sub(/<.*/, "", outer)

				inner = cast

				sub(/^.*\)[[:space:]]*\(/, "", inner)
				sub(/\).*/, "", inner)

				if (name(outer) == name(inner)) {
					sub(/^[[:space:]]*/, "", cast)

					print (line - gsub(/\n/, "\n", cast)) "\tresult\t" call
				}
			}

			argument = ""
			argumentLine = line
			count = 1
			depth = 0
			second = ""
			secondLine = 0

			for (j = i + callLength; j <= n; j++) {
				c = substr(text, j, 1)

				if (c == "\n") {
					argumentLine++
				}

				if ((c == "\"") || (c == "\047")) {
					argument = argument c

					for (j++; (j <= n) && (substr(text, j, 1) != c); j++) {
						if (substr(text, j, 1) == "\\") {
							argument = argument substr(text, j, 1)
							j++
						}

						argument = argument substr(text, j, 1)
					}

					argument = argument c

					continue
				}

				if ((c == "(") || (c == "[") || (c == "{")) {
					depth++
				}
				else if ((c == ")") || (c == "]") || (c == "}")) {
					if (depth == 0) {
						break
					}

					depth--
				}
				else if ((c == ",") && (depth == 0)) {
					count++
					argument = ""

					if (count > 2) {
						break
					}

					continue
				}

				if ((c !~ /[[:space:]]/) && (count == 2) && (secondLine == 0)) {
					secondLine = argumentLine
				}

				argument = argument c

				if (count == 2) {
					second = argument
				}
			}

			if (second !~ /^[[:space:]]*\([[:space:]]*Class[[:space:]]*<[[:space:]]*[[:alnum:]_.]+[[:space:]]*<[^()]+>[[:space:]]*>[[:space:]]*\)[[:space:]]*\([[:space:]]*Class[[:space:]]*<[[:space:]]*\?[[:space:]]*>[[:space:]]*\)[[:space:]]*[[:alnum:]_.]+[[:space:]]*\.[[:space:]]*class[[:space:]]*$/) {
				continue
			}

			outer = second

			sub(/^[[:space:]]*\([[:space:]]*Class[[:space:]]*<[[:space:]]*/, "", outer)
			sub(/[[:space:]]*<.*/, "", outer)

			literal = second

			sub(/^.*\)[[:space:]]*/, "", literal)
			sub(/[[:space:]]*\.[[:space:]]*class[[:space:]]*$/, "", literal)

			if (name(outer) == name(literal)) {
				print secondLine "\tclass\t" call
			}
		}
	}
'

FINDINGS=$(
	bash "${SKILL_DIR}/select_paths.sh" "${MERGE_BASE}" "${VALIDATION_FILE}" | while IFS= read -r FILE
	do
		[[ -f ${FILE} ]] || continue

		command grep --extended-regexp --quiet --regexp='ServiceTracker(List|Map)?Factory' "${FILE}" || continue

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

		awk "${SCAN}" "${FILE}" | while IFS=$'\t' read -r LINE SHAPE CALL
		do
			if command grep --fixed-strings --line-regexp --quiet "${LINE}" <<< "${ADDED}"
			then
				echo "${FILE}:${LINE}: ${SHAPE}: ${CALL}"
			fi
		done
	done
)

printf '%s' "${FINDINGS}"
```

**Judge this from `${FINDINGS}` and never from the exit status**, which carries no verdict in either direction. The loop's status is whatever its last iteration happened to leave behind, so it reports on the diff's last file rather than on the diff.

Run the loop from `${REPO_ROOT}`. The changed paths are relative to the repository root, so from any directory below it, every file test fails and the check passes without scanning anything.

Use `while read` rather than a `for` over an unquoted substitution, so a path holding whitespace stays one file rather than splitting into several.

When `${FINDINGS}` is empty, the branch adds no double cast around a tracker factory call, so the validation passes.

Otherwise, judge each line:

- A `class` line is always a finding.
- A `result` line is a finding only when the variable that the result is assigned to is declared with the same parameterized type as the outer cast, such as a field `ServiceTrackerMap<String, TextExtractor<?>> _serviceTrackerMap` assigned `(ServiceTrackerMap<String, TextExtractor<?>>)(ServiceTrackerMap)ServiceTrackerMapFactory.openSingleValueMap(...)`. Read the declaration in the file. When the declared type differs, the cast is not redundant and the line is not a finding.

When any line is a finding, the validation fails. Report the message below to the developer with one row for each finding, giving the path and the line as the finding prints them, and return it as the failure note.

```markdown
**A tracker factory call carries a double cast it does not need.** The tracker factory methods take the class of the service as `Class<? super S>`, so pass the raw class literal of a generic service, such as `AMRequestHandler.class`, instead of `(Class<AMRequestHandler<?>>)(Class<?>)AMRequestHandler.class`. When the result is assigned to a variable declared with the parameterized type, drop the casts of the result too, so the declared type drives the inference.

| File | Line | Shape |
| --- | --- | --- |
| <file> | <line> | <class or result> |
```

## Time Estimate

~10-30 sec (static, no build).