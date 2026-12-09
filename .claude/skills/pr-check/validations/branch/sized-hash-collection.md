# Sized Hash Collection

Flags a `new HashMap<>(n)`, `new HashSet<>(n)`, `new LinkedHashMap<>(n)`, or `new LinkedHashSet<>(n)` that the branch adds in hand written Java whose module compiles at Java 19 or later, when its one argument is an entry count (`x.size()`, `x.length()`, or `x.length`) or a capacity computed by hand from one (`x * 4 / 3`, `(int)(x / .75)`). The constructor reads its argument as a table capacity, so filling the collection with that many entries resizes it once whenever the count falls in the upper quarter of a power of two band. `HashMap.newHashMap(n)`, `HashSet.newHashSet(n)`, `LinkedHashMap.newLinkedHashMap(n)`, and `LinkedHashSet.newLinkedHashSet(n)` take the entry count and size the table so that the entries fit.

## Source Formatter Candidate

This validation stands in for a Source Formatter check. Source Formatter catches the same code at format time and in CI without a pr-check run, so the check is the intended home of this rule, and this validation is the guard until it lands. When the check lands in `modules/util/source-formatter`, delete this file and its entry in `SKILL.md`.

- Check: `JavaSizedHashCollectionCheck`
- Source Formatter pull request: https://github.com/ling-alan-huang/liferay-portal/pull/4459
- Ticket: LPD-120101

## Match

`\.java$ &! ^(modules/third-party|workspaces)/`

The match leaves out `modules/third-party`, whose sources follow their upstream projects, and `workspaces`, whose projects set their own Java level.

## Command

This check is static and needs no build. It reads each changed Java file the branch keeps, skips generated files and files of a module that compiles below Java 19, drops comments and string literals, and reports each sized constructor whose argument is an entry count or a capacity computed from one, when the constructor touches a line the branch adds. The constructor is matched on text, so an argument that Source Formatter wrapped onto the next line is found too. A constructor followed by a class body, which makes an anonymous subclass, is left out, and so are a copy constructor, a constructor with two or three arguments, and an argument that is a plain variable or a number.

A generated file carries the `@generated` Javadoc marker. The scan matches it case insensitively, so the `@Generated` annotation on REST Builder output is covered too.

A module compiles below Java 19 when the nearest `build.gradle` above the file sets `sourceCompatibility` to `1.x`, `9` through `18`, or the matching `JavaVersion` constant.

Each finding prints as `<path>:<line>: new <Class><>(<argument>) -> <Class>.new<Class>(<count>)`, where the line is the one that starts the constructor and `<count>` is `<entry count>` when the argument is a hand computed capacity.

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
		position = 1
		size = length(all)

		while (match(substr(all, position), /new[[:space:]]+(java\.util\.)?(Linked)?Hash(Map|Set)[[:space:]]*<[^()]*>[[:space:]]*\(/)) {
			start = position + RSTART - 1
			head = substr(all, start, RLENGTH)
			position = start + RLENGTH

			if ((start > 1) && (substr(all, start - 1, 1) ~ /[.A-Za-z0-9_$]/)) {
				continue
			}

			depth = 1

			for (end = position; (end <= size) && (depth > 0); end++) {
				c = substr(all, end, 1)

				if (c == "(") {
					depth++
				}
				else if (c == ")") {
					depth--
				}
			}

			if (depth > 0) {
				continue
			}

			if (substr(all, end) ~ /^[[:space:]]*\{/) {
				continue
			}

			argument = substr(all, position, end - position - 1)

			gsub(/[[:space:]]+/, "", argument)

			if (argument ~ /^[][A-Za-z0-9_$.()]*\.(size\(\)|length\(\)|length)$/) {
				count = argument
			}
			else if ((argument !~ /,/) && (argument ~ /(\.75|1\.4|\*4\/3|Math\.ceil)/) && (argument ~ /(size\(\)|length)/)) {
				count = "<entry count>"
			}
			else {
				continue
			}

			className = head

			sub(/^new[[:space:]]+(java\.util\.)?/, "", className)
			sub(/[[:space:]]*<.*$/, "", className)

			if (isAdded(getRow(start), getRow(end - 1))) {
				print FILENAME ":" getRow(start) ": new " className "<>(" argument ") -> " className ".new" className "(" count ")"
			}
		}
	}
'

FINDINGS=$(
	bash "${SKILL_DIR}/select_paths.sh" "${MERGE_BASE}" "${VALIDATION_FILE}" | while IFS= read -r FILE
	do
		[[ -f ${FILE} ]] || continue

		command grep \
			--extended-regexp \
			--quiet \
			--regexp='new[[:space:]]+(java\.util\.)?(Linked)?Hash(Map|Set)[[:space:]]*<' \
			"${FILE}" || continue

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
				--regexp='sourceCompatibility[[:space:]]*=[[:space:]]*("1\.[0-9]+"|"(9|1[0-8])"|JavaVersion\.VERSION_(1_[0-9]+|9|1[0-8])([^0-9]|$))' \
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

**Judge this from `${FINDINGS}` and never from the exit status**, which carries no verdict in either direction. The loop's status is whatever its last iteration happened to leave behind, so a clean branch can exit nonzero and a branch with findings can exit zero.

Run the command from `${REPO_ROOT}`, with the branch checked out and the working tree clean. The scan reads the files of the working tree and compares their paths with the diff, which names every path from the repository root, so from any directory below it, no path matches and the check passes without reporting anything.

Use `while read` rather than a `for` over an unquoted substitution, so a path holding whitespace stays one file rather than splitting into several.

When `${FINDINGS}` is empty, the branch adds no sized hash collection, so the validation passes.

Otherwise, read the code around each line. A line is not a finding when the argument is not the number of entries the collection receives, such as a capacity chosen for another reason or the count of something else. A `HashMap` or `HashSet` that receives exactly the given count ends up with the same table either way. With fewer entries the factory's table can be larger, and the iteration order, which neither class defines, can change.

Every other line is a finding, and the validation fails. Report the message below to the developer with one row for each finding and return it as the failure note.

```markdown
**A hash collection is sized by capacity instead of by entry count.** Replace each constructor below with the matching factory and pass the plain entry count: `HashMap.newHashMap(n)`, `HashSet.newHashSet(n)`, `LinkedHashMap.newLinkedHashMap(n)`, or `LinkedHashSet.newLinkedHashSet(n)`. For additional questions, use #t-core-infrastructure on Slack.

| File | Line | Constructor | Fix |
| --- | --- | --- | --- |
| <file> | <line> | <constructor> | <factory call> |
```

## Time Estimate

~1-5 sec for the command (static, no build), plus reading each line it prints.