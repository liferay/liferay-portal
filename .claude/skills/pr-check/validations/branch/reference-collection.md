# Reference Collection

Flags an `@Reference` annotation that a branch adds to a `List`, `Collection`, or `Set` field in module code. Declarative Services fills such a field with every matching service when the component activates, and a component with a static greedy reference restarts whenever one of those services comes or goes. The fix is a `ServiceTrackerList` that the `@Activate` method opens with `ServiceTrackerListFactory.open` and the `@Deactivate` method closes, which starts tracking the services on first use and follows them without restarting the component.

## Source Formatter Candidate

This validation stands in for a Source Formatter check. Source Formatter catches the same code at format time and in CI without a pr-check run, so the check is the intended home of this rule, and this validation is the guard until it lands. When the check lands in `modules/util/source-formatter`, delete this file and its entry in `SKILL.md`. The check will skip the same file through the `reference.collection.excludes` property in `source-formatter.properties`.

- Check: `JavaReferenceCollectionCheck`

## Match

`^modules/.*/src/main/java/.*\.java$ &! ^modules/test/scr-reference-dynamic-greedy-test-impl/src/main/java/com/liferay/scr/reference/dynamic/greedy/test/internal/DynamicGreedyFieldReplaceComponent\.java$`

## Command

This check is static and needs no build. It reads each changed Java file under `src/main/java` in `modules` that the branch keeps, drops comments and string literals, and reports each `@Reference` annotation, with or without attributes, that annotates a field that is not `static` and whose type is `Collection`, `List`, `NavigableSet`, `Set`, or `SortedSet`, with or without an initializer, when the branch adds a line of the annotation or of the field. A `Map` field is not reported. The **Match** leaves out `DynamicGreedyFieldReplaceComponent.java` under `modules/test/scr-reference-dynamic-greedy-test-impl`, which tests how Declarative Services replaces such a field. Each finding prints as `<path>:<line>: uses @Reference on a collection field`.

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
	function closingIndex(open,    c, i, level) {
		level = 0

		for (i = open + 1; i <= length(all); i++) {
			c = substr(all, i, 1)

			if (c == "(") {
				level++
			}
			else if ((c == ")") && (level-- == 0)) {
				return i
			}
		}

		return 0
	}

	function getRow(position,    text) {
		text = substr(all, 1, position)

		return 1 + gsub(/\n/, "", text)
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

					c = " "
					i = j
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
		size = split(lines, values, " ")

		for (i = 1; i <= size; i++) {
			added[values[i]] = 1
		}

		position = 1

		while (match(substr(all, position), /@Reference[^A-Za-z0-9_$]/)) {
			start = position + RSTART - 1
			end = start + 10
			position = end

			if (match(substr(all, end), /^[[:space:]]*\(/)) {
				end = closingIndex(end + RLENGTH - 1)

				if (end == 0) {
					break
				}

				end++
			}

			declaration = substr(all, end)

			semicolon = index(declaration, ";")

			if (semicolon == 0) {
				break
			}

			declaration = substr(declaration, 1, semicolon)

			gsub(/[[:space:]]+/, " ", declaration)

			if (declaration !~ /^ ?((final|private|protected|public|transient|volatile) )*(java\.util\.)?(Collection|List|NavigableSet|Set|SortedSet)( ?<.*>)? [A-Za-z_$][A-Za-z0-9_$]* ?(= ?[^;]*)?;$/) {
				continue
			}

			first = getRow(start)
			last = getRow(end + semicolon - 1)

			for (row = first; row <= last; row++) {
				if (row in added) {
					print FILENAME ":" first ": uses @Reference on a collection field"

					break
				}
			}
		}
	}
'

FINDINGS=$(
	bash "${SKILL_DIR}/select_paths.sh" "${MERGE_BASE}" "${VALIDATION_FILE}" | while IFS= read -r FILE
	do
		[[ -f ${FILE} ]] || continue

		command grep --fixed-strings --quiet '@Reference' "${FILE}" || continue

		LINES=$(git diff --unified=0 "${MERGE_BASE}...HEAD" -- "${FILE}" | awk "${ADDED}")

		[[ -z ${LINES} ]] && continue

		awk -v lines="$(echo "${LINES}" | paste -d " " -s -)" "${SCAN}" "${FILE}"
	done
)

printf '%s' "${FINDINGS}"
```

**Judge this from `${FINDINGS}` and never from the exit status**, which carries no verdict in either direction. The loop's status is whatever its last iteration happened to leave behind, so a clean branch and a branch with findings can both exit 0.

Run the command from `${REPO_ROOT}`, with the branch checked out and the working tree clean. The scan reads the files of the working tree and compares their paths with the diff, which names every path from the repository root, so from any directory below it, no path matches and the check passes without reporting anything.

Use `while read` rather than a `for` over an unquoted substitution, so a path holding whitespace stays one file rather than splitting into several.

An empty `${FINDINGS}` means that the branch adds no `@Reference` collection field to module code, and the validation passes.

Otherwise, read the code that each line names. A line is not a finding when the code tests how Declarative Services fills or replaces such a field, which belongs in the exclusions of the **Match** instead. Every other line is a finding, and the validation fails. Report the message below to the developer with one row for each finding and return it as the failure note.

```markdown
**A component uses `@Reference` on a collection field.** Replace the field with a `ServiceTrackerList` that the `@Activate` method opens with `ServiceTrackerListFactory.open` and the `@Deactivate` method closes. A `ServiceTrackerList` without a comparator returns the services by descending service ranking, so pass `Comparator.naturalOrder()` where the code relies on the ascending order of the Declarative Services list. For additional questions, use #t-core-infrastructure on Slack.

| File | Line | Fix |
| --- | --- | --- |
| <file> | <line> | <the ServiceTrackerList field with its open and close calls> |
```

## Time Estimate

~1-5 sec for the command (static, no build), plus reading each line it prints.