# Class New Instance

Flags a `Class.newInstance()` call that the branch adds in hand written Java. `Class.newInstance()` has been deprecated since Java 9 because it rethrows a checked exception thrown by the constructor without declaring it. `ReflectionUtil.newInstance(Class)` from `com.liferay.petra.reflect` does the same work and declares what it throws, and where a module cannot depend on `petra-reflect`, `getDeclaredConstructor()` followed by `newInstance()` on the constructor does.

## Source Formatter Candidate

This validation stands in for a Source Formatter check. Source Formatter catches the same code at format time and in CI without a pr-check run, so the check is the intended home of this rule, and this validation is the guard until it lands. When the check lands in `modules/util/source-formatter`, delete this file and its entry in `SKILL.md`.

- Check: `JavaClassNewInstanceCheck`
- Source Formatter pull request: https://github.com/ling-alan-huang/liferay-portal/pull/4460
- Ticket: LPD-120102

## Match

`\.java$ &! ^(modules/third-party|workspaces)/`

The match leaves out `modules/third-party`, whose sources follow their upstream projects, and `workspaces`, whose projects set their own Java level.

## Command

This check is static and needs no build. It reads each changed Java file the branch keeps, skips generated files and files of a module that compiles below Java 9, drops comments and string literals, and reports each zero argument `.newInstance()` whose receiver is a `Class` when the call touches a line the branch adds. The call is matched on text, so a call that Source Formatter wrapped onto the next line is found too.

A receiver is a `Class` when it is `Class.forName(...)`, when it is `X.class`, or when it is a bare name that the same file declares as `Class<...> name` or `Class name`, as a local variable, a parameter, or a field. When the file declares the name more than once, the nearest declaration above the call decides. A receiver declared as `Constructor<...>`, a static factory on a type name such as `DocumentBuilderFactory.newInstance()`, a call with arguments such as `ReflectionUtil.newInstance(clazz)`, and a receiver that is a longer chain such as `this.clazz` or `foo.getClass()` are left out.

A generated file carries the `@generated` Javadoc marker. The scan matches it case insensitively, so the `@Generated` annotation on REST Builder output is covered too.

A module compiles below Java 9 when the nearest `build.gradle` above the file sets `sourceCompatibility` to `1.x` or to the matching `JavaVersion` constant. The scan skips such a module because the method is not deprecated there.

Each finding prints as `<path>:<line>: <receiver>.newInstance() -> ReflectionUtil.newInstance(<receiver>)`, where the line is the one that holds the `.newInstance()` call.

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

	function getTypeName(end,    level, start, typeEnd) {
		while ((end > 1) && (substr(all, end - 1, 1) ~ /[[:space:]]/)) {
			end--
		}

		typeEnd = end

		if ((end > 1) && (substr(all, end - 1, 1) == ">")) {
			level = 0

			for (start = end - 1; start >= 1; start--) {
				if (substr(all, start, 1) == ">") {
					level++
				}
				else if (substr(all, start, 1) == "<") {
					level--

					if (level == 0) {
						break
					}
				}
			}

			if (start < 1) {
				return ""
			}

			end = start
		}

		while ((end > 1) && isIdentifierPart(substr(all, end - 1, 1))) {
			end--
		}

		return substr(all, end, typeEnd - end)
	}

	function isAdded(first, last,    row) {
		for (row = first; row <= last; row++) {
			if (index(added, "," row ",")) {
				return 1
			}
		}

		return 0
	}

	function isClassVariable(position, name,    current, found, offset, pattern, start, typeName) {
		pattern = name

		gsub(/\$/, "\\$", pattern)

		pattern = "[[:space:]]" pattern "[[:space:]]*[;=),:]"
		found = 0
		offset = 1
		typeName = ""

		while (match(substr(all, offset), pattern)) {
			start = offset + RSTART - 1
			offset = start + 1
			current = getTypeName(start + 1)

			if ((current == "") || (current ~ /^(assert|case|else|new|return|throw|yield)$/)) {
				continue
			}

			if (found && (start > position)) {
				break
			}

			typeName = current
			found = 1

			if (start > position) {
				break
			}
		}

		sub(/<.*$/, "", typeName)

		return (typeName == "Class") || (typeName == "java.lang.Class")
	}

	function isIdentifierPart(c) {
		return (c ~ /[A-Za-z0-9_$.]/)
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
		raw = raw $0 "\n"
	}

	END {
		position = 1

		while (match(substr(all, position), /\.[[:space:]]*newInstance[[:space:]]*\([[:space:]]*\)/)) {
			dot = position + RSTART - 1
			callEnd = dot + RLENGTH - 1
			position = callEnd + 1
			end = dot - 1

			while ((end >= 1) && (substr(all, end, 1) ~ /[[:space:]]/)) {
				end--
			}

			if (end < 1) {
				continue
			}

			if (substr(all, end, 1) == ")") {
				depth = 0

				for (open = end; open >= 1; open--) {
					c = substr(all, open, 1)

					if (c == ")") {
						depth++
					}
					else if (c == "(") {
						depth--

						if (depth == 0) {
							break
						}
					}
				}

				if ((open < 14) || (substr(all, open - 13, 13) != "Class.forName")) {
					continue
				}

				if ((open > 14) && isIdentifierPart(substr(all, open - 14, 1))) {
					continue
				}

				start = open - 13
			}
			else {
				for (start = end; (start > 1) && isIdentifierPart(substr(all, start - 1, 1)); start--) {
				}

				receiver = substr(all, start, end - start + 1)

				if ((receiver == "") || (substr(receiver, 1, 1) == ".")) {
					continue
				}

				if (receiver !~ /\.class$/) {
					if ((receiver ~ /\./) || !isClassVariable(start, receiver)) {
						continue
					}
				}
			}

			if (isAdded(getRow(start), getRow(callEnd))) {
				receiver = substr(raw, start, end - start + 1)

				gsub(/[[:space:]]+/, " ", receiver)

				print FILENAME ":" getRow(dot) ": " receiver ".newInstance() -> ReflectionUtil.newInstance(" receiver ")"
			}
		}
	}
'

FINDINGS=$(
	bash "${SKILL_DIR}/select_paths.sh" "${MERGE_BASE}" "${VALIDATION_FILE}" | while IFS= read -r FILE
	do
		[[ -f ${FILE} ]] || continue

		command grep --fixed-strings --quiet 'newInstance' "${FILE}" || continue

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
				--regexp='sourceCompatibility[[:space:]]*=[[:space:]]*("1\.[0-9]+"|JavaVersion\.VERSION_1_[0-9]+([^0-9]|$))' \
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

When `${FINDINGS}` is empty, the branch adds no `Class.newInstance()` call, so the validation passes.

Otherwise, read the code around each line. A line is not a finding when the receiver is not a `java.lang.Class`, such as a type of the project that is also named `Class`, or a bare name that the nearest declaration types as something else.

Every other line is a finding, and the validation fails. When the module depends on `petra-reflect`, replace the call with `ReflectionUtil.newInstance(<receiver>)` from `com.liferay.petra.reflect`. When the module cannot depend on `petra-reflect`, call `getDeclaredConstructor()` and then `newInstance()` on the constructor, and rethrow the cause of the `InvocationTargetException` if callers must see the constructor's own exception. Report the message below to the developer with one row for each finding and return it as the failure note.

```markdown
**`Class.newInstance()` has been deprecated since Java 9.** Replace each call below with `ReflectionUtil.newInstance(clazz)` from `com.liferay.petra.reflect`. Where the module cannot depend on `petra-reflect`, call `getDeclaredConstructor()` and then `newInstance()` on the constructor, and rethrow the cause of the `InvocationTargetException` if callers must see the constructor's own exception.

| File | Line | Call | Fix |
| --- | --- | --- | --- |
| <file> | <line> | <receiver>.newInstance() | ReflectionUtil.newInstance(<receiver>) |
```

## Time Estimate

~1-5 sec for the command (static, no build), plus reading each line it prints.