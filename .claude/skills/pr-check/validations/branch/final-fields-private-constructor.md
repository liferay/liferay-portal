# Final Fields Private Constructor

Flags a class whose constructors assign different groups of private fields while nothing else ever assigns them, in a class that the branch adds or changes. Such a field is effectively final, but a constructor that leaves it at its default keeps it from being declared `final`, which hides that the class is immutable. The fix is one private constructor that assigns every field, with the other constructors delegating to it through `this(...)`, so that every field becomes `final`. Exception classes are left out because they follow their own constructor conventions. Fields with annotations are left out too, and so is every class that imports Jackson, JAXB, XStream, or Kryo, because a library may populate such fields by reflection.

## Source Formatter Candidate

This validation stands in for a Source Formatter check. Source Formatter catches the same code at format time and in CI without a pr-check run, so the check is the intended home of this rule, and this validation is the guard until it lands. When the check lands in `modules/util/source-formatter`, delete this file and its entry in `SKILL.md`.

- Check: `JavaVariableTypeCheck`
- Source Formatter pull request: https://github.com/ling-alan-huang/liferay-portal/pull/4464
- Ticket: LPD-121833

## Match

`\.java$ &! ^modules/third-party/`

## Command

This check is static and needs no build. It walks each changed Java file, skips generated files, and splits the file into tokens with comments, string literals, and character literals left out. It finds every named class, enum, interface, and record, its constructors, and its fields. A field is a candidate when it is `private` and neither `static`, `final`, `transient`, nor `volatile`, and carries no annotation. A class is skipped when its name, or the name of the class it extends, ends with `Exception`, `Error`, or `Throwable`, and every class of a file that imports `com.esotericsoftware.kryo`, `com.fasterxml.jackson`, `com.thoughtworks.xstream`, `jakarta.xml.bind`, or `javax.xml.bind` is skipped.

A constructor delegates when its body starts with `this(`. An assignment is `=`, a compound assignment, `++`, or `--`, and an initial value on the declaration does not count as one. A candidate field is reported when all of these hold:

- At least one constructor that does not delegate leaves the field unassigned.
- Each constructor that assigns the field does so exactly once, as a top level statement of its body.
- Either only constructors that do not delegate or only constructors that delegate assign the field.
- Every assignment to the field sits in a constructor of its own class.

Inside a nested class that declares a field of the same name, an unqualified or `this.` assignment belongs to that nested field and is ignored. A class is also skipped when its constructors that do not delegate call different `super(...)` constructors, which one private constructor cannot express. A field that every constructor assigns is left to Source Formatter, which adds `final` by itself.

A finding is reported only when the branch adds or changes a line between the class declaration and its closing brace. A generated file carries the `@generated` Javadoc marker and is excluded before the scan. The match ignores case, so the `@Generated` annotation on REST Builder output is covered too. The check uses `command grep` so each file is searched by the system grep rather than the shell's `grep` wrapper, which some environments route to another tool with its own defaults. Each finding prints as `<path>:<line>: "<class>" must assign <fields> in a private constructor that the other constructors call through this(...)`.

```bash
FINAL_FIELDS='
	/^import (static )?(com\.esotericsoftware\.kryo|com\.fasterxml\.jackson|com\.thoughtworks\.xstream|jakarta\.xml\.bind|javax\.xml\.bind)\./ {
		reflective = 1
	}

	{
		line = $0
		token = ""

		for (c = 1; c <= length(line); c++) {
			ch = substr(line, c, 1)
			two = substr(line, c, 2)

			if (comment) {
				if (two == "*/") {
					comment = 0
					c++
				}

				continue
			}

			if (textBlock) {
				if (substr(line, c, 3) == "\"\"\"") {
					textBlock = 0
					c += 2
				}

				continue
			}

			if (ch ~ /[[:alnum:]_$]/) {
				token = token ch

				continue
			}

			if (token != "") {
				add(token)

				token = ""
			}

			if (two == "//") {
				break
			}

			if (two == "/*") {
				comment = 1
				c++
			}
			else if (substr(line, c, 3) == "\"\"\"") {
				textBlock = 1
				c += 2
			}
			else if ((ch == "\"") || (ch == "\047")) {
				for (c++; (c <= length(line)) && (substr(line, c, 1) != ch); c++) {
					if (substr(line, c, 1) == "\\") {
						c++
					}
				}

				add("literal")
			}
			else if (ch !~ /[[:space:]]/) {
				add(ch)
			}
		}

		if (token != "") {
			add(token)
		}
	}

	function add(t) {
		n++
		tok[n] = t
		ln[n] = NR
	}

	function isAssign(k) {
		if ((tok[k + 1] == "=") && (tok[k + 2] != "=")) {
			return 1
		}

		if ((tok[k + 1] ~ /^[-+*\/%&|^]$/) && (tok[k + 2] == "=")) {
			return 1
		}

		if ((tok[k + 1] ~ /^[<>]$/) && (tok[k + 2] == tok[k + 1]) && ((tok[k + 3] == "=") || ((tok[k + 1] == ">") && (tok[k + 3] == ">") && (tok[k + 4] == "=")))) {
			return 1
		}

		if (((tok[k + 1] == "+") && (tok[k + 2] == "+")) || ((tok[k + 1] == "-") && (tok[k + 2] == "-"))) {
			return 1
		}

		if (((tok[k - 1] == "+") && (tok[k - 2] == "+")) || ((tok[k - 1] == "-") && (tok[k - 2] == "-"))) {
			return 1
		}

		return 0
	}

	function isThrowable(name) {
		return name ~ /(Error|Exception|Throwable)$/
	}

	function ownerClass(k,    c, best) {
		best = 0

		for (c = 1; c <= classes; c++) {
			if ((classOpen[c] < k) && (k < classClose[c]) && ((best == 0) || (classOpen[c] > classOpen[best]))) {
				best = c
			}
		}

		return best
	}

	function shadowed(k, c, name,    o) {
		for (o = ownerClass(k); (o != 0) && (o != c); o = classParent[o]) {
			if (declares[o, name]) {
				return 1
			}
		}

		return 0
	}

	END {
		depth = 0

		for (k = 1; k <= n; k++) {
			if (tok[k] ~ /^[([{]$/) {
				stack[++depth] = k
			}
			else if ((tok[k] ~ /^[])}]$/) && (depth > 0)) {
				pair[k] = stack[depth]
				pair[stack[depth]] = k
				depth--
			}
		}

		classes = 0

		for (k = 2; k < n; k++) {
			if ((tok[k] !~ /^(class|enum|interface|record)$/) || (tok[k - 1] == ".") || (tok[k - 1] == "@") || (tok[k + 1] !~ /^[[:alpha:]_$]/)) {
				continue
			}

			for (b = k + 2; (b <= n) && (tok[b] != "{") && (tok[b] != ";"); b++) {
			}

			if ((tok[b] != "{") || !pair[b]) {
				continue
			}

			classes++
			classKind[classes] = tok[k]
			className[classes] = tok[k + 1]
			classLine[classes] = ln[k]
			classOpen[classes] = b
			classClose[classes] = pair[b]
			classThrowable[classes] = isThrowable(tok[k + 1])

			for (j = k + 2; j < b; j++) {
				if (tok[j] == "extends") {
					for (q = j + 1; (q < b) && (tok[q + 1] == "."); q += 2) {
					}

					if (isThrowable(tok[q])) {
						classThrowable[classes] = 1
					}
				}
			}
		}

		for (c = 1; c <= classes; c++) {
			classParent[c] = ownerClass(classOpen[c])
		}

		fields = 0
		constructors = 0

		for (c = 1; c <= classes; c++) {
			start = classOpen[c] + 1

			if (classKind[c] == "enum") {
				for (start = classOpen[c] + 1; (start < classClose[c]) && (tok[start] != ";"); start++) {
					if ((tok[start] ~ /^[({]$/) && pair[start]) {
						start = pair[start]
					}
				}

				start++
			}

			memberStart = start

			for (k = start; k < classClose[c]; k++) {
				if (tok[k] == "@") {
					for (k++; tok[k + 1] == "."; k += 2) {
					}

					if ((tok[k + 1] == "(") && pair[k + 1]) {
						k = pair[k + 1]
					}

					continue
				}

				if (tok[k] ~ /^(class|enum|interface|record)$/) {
					for (; (k < classClose[c]) && (tok[k] != "{"); k++) {
					}

					k = pair[k]
					memberStart = k + 1

					continue
				}

				if (tok[k] == "(") {
					name = tok[k - 1]

					for (b = pair[k] + 1; (b < classClose[c]) && (tok[b] !~ /^[;{]$/); b++) {
					}

					if ((tok[b] == "{") && (name == className[c])) {
						constructors++
						ctorClass[constructors] = c
						ctorOpen[constructors] = b
						ctorClose[constructors] = pair[b]
						ctorDelegating[constructors] = ((tok[b + 1] == "this") && (tok[b + 2] == "("))

						if (!ctorDelegating[constructors]) {
							superCall = "super()"

							if ((tok[b + 1] == "super") && (tok[b + 2] == "(")) {
								superCall = ""

								for (q = b + 1; q <= pair[b + 2]; q++) {
									superCall = superCall tok[q]
								}
							}

							if (!((c, superCall) in superCalls)) {
								superCalls[c, superCall] = 1
								superCallCount[c]++
							}
						}
					}

					k = (tok[b] == "{") ? pair[b] : b
					memberStart = k + 1

					continue
				}

				if (tok[k] == "{") {
					k = pair[k]
					memberStart = k + 1

					continue
				}

				if ((tok[k] == "=") || (tok[k] == ";")) {
					name = tok[k - 1]
					modifiers = " "

					for (q = memberStart; q < k - 1; q++) {
						modifiers = modifiers tok[q] " "
					}

					fields++
					fieldClass[fields] = c
					fieldName[fields] = name
					fieldToken[fields] = k - 1
					fieldReportable[fields] = (modifiers ~ / private /) && (modifiers !~ / (final|static|transient|volatile|@) /)
					declares[c, name] = 1

					if (tok[k] == "=") {
						for (; (k < classClose[c]) && (tok[k] != ";"); k++) {
							if ((tok[k] ~ /^[([{]$/) && pair[k]) {
								k = pair[k]
							}
						}
					}

					memberStart = k + 1
				}
			}
		}

		for (f = 1; f <= fields; f++) {
			c = fieldClass[f]

			if (!fieldReportable[f] || reflective || classThrowable[c] || (superCallCount[c] > 1)) {
				continue
			}

			name = fieldName[f]
			assigned = 0
			excluded = 0
			split("", ctorCount)
			split("", ctorPlain)

			for (k = 1; k <= n; k++) {
				if ((tok[k] != name) || (k == fieldToken[f]) || !isAssign(k)) {
					continue
				}

				if (shadowed(k, c, name) && ((tok[k - 1] != ".") || ((tok[k - 2] == "this") && (tok[k - 3] != ".")))) {
					continue
				}

				inCtor = 0

				for (t = 1; t <= constructors; t++) {
					if ((ctorClass[t] == c) && (ctorOpen[t] < k) && (k < ctorClose[t])) {
						inCtor = t
					}
				}

				if (!inCtor) {
					excluded = 1

					break
				}

				ctorCount[inCtor]++

				s = (tok[k - 1] == ".") ? k - 3 : k - 1

				if ((tok[k - 1] == ".") && (tok[k - 2] != "this")) {
					s = 0
				}

				if ((s > 0) && (tok[s] ~ /^[;{}]$/) && (ownerClass(k) == c)) {
					d = 0

					for (q = ctorOpen[inCtor] + 1; q < k; q++) {
						if (tok[q] == "{") {
							d++
						}
						else if (tok[q] == "}") {
							d--
						}
					}

					if ((d == 0) && (tok[k + 1] == "=")) {
						ctorPlain[inCtor] = 1
					}
				}
			}

			if (excluded) {
				continue
			}

			delegatingAssigned = 0
			unassigned = 0

			for (t = 1; t <= constructors; t++) {
				if (ctorClass[t] != c) {
					continue
				}

				if (ctorCount[t] == 0) {
					if (!ctorDelegating[t]) {
						unassigned = 1
					}
				}
				else if ((ctorCount[t] > 1) || !ctorPlain[t]) {
					excluded = 1
				}
				else if (ctorDelegating[t]) {
					delegatingAssigned = 1
				}
				else {
					assigned = 1
				}
			}

			if (!excluded && unassigned && (assigned != delegatingAssigned)) {
				names[c] = names[c] ((names[c] == "") ? "" : ", ") "\"" name "\""
			}
		}

		for (c = 1; c <= classes; c++) {
			if (names[c] != "") {
				print classLine[c] "\t" ln[classClose[c]] "\t" className[c] "\t" names[c]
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

		awk "${FINAL_FIELDS}" "${FILE}" | while IFS=$'\t' read -r START END CLASS FIELDS
		do
			if awk -v end="${END}" -v start="${START}" '($1 >= start) && ($1 <= end) { found = 1; exit } END { exit !found }' <<< "${ADDED}"
			then
				echo "${FILE}:${START}: \"${CLASS}\" must assign ${FIELDS} in a private constructor that the other constructors call through this(...)"
			fi
		done
	done
)

printf '%s' "${FINDINGS}"
```

**Judge this from `${FINDINGS}` and never from the exit status**, which carries no verdict in either direction. The loop's status is whatever its last iteration happened to leave behind, so it reports on the diff's last file rather than on the diff.

Run the loop from `${REPO_ROOT}`. The changed paths are relative to the repository root, so from any directory below it, every file test fails and the check passes without scanning anything.

Use `while read` rather than a `for` over an unquoted substitution, so a path holding whitespace stays one file rather than splitting into several.

When `${FINDINGS}` is empty, no class that the branch adds or changes leaves a field that only its constructors assign without `final`, so the validation passes.

Otherwise, the validation fails. Report the message below to the developer with one row for each finding, giving the path, the line, the class, and the fields as the finding prints them, and return it as the failure note.

```markdown
**Constructors assign different groups of fields that are never changed afterward.** Add one private constructor that assigns every field, make the other constructors delegate to it with `this(...)`, passing the default value for each field they do not set, and make the fields `final`. Move an initial value on a field declaration into the arguments that the delegating constructors pass. For additional questions, use #t-core-infrastructure on Slack.

| File | Line | Class | Fields |
| --- | --- | --- | --- |
| <file> | <line> | <class> | <fields> |
```

## Time Estimate

~10-30 sec (static, no build).