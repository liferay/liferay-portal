# Integration Test Rule Once

Flags a test class whose own rule field applies `LiferayIntegrationTestRule` a second time. JUnit applies every `@ClassRule` and `@Rule` field of a test class and of its superclasses, and it skips a superclass field only when a subclass declares a rule field of the same name. Every `Base*ResourceTestCase` that REST Builder generates declares `liferayIntegrationTestRule`, so a resource test that adds a rule field under another name, such as an `aggregateTestRule` holding `new LiferayIntegrationTestRule()`, runs the whole rule chain twice. With one chain nested inside the other, `LanguageIdsTestRule` restored the wrong company locales after the headless-admin-site `SiteResourceTest` and `NavigationMenuResourceTest`, which broke later test classes.

It also flags a rule field that adds one of the rules `LiferayIntegrationTestRule` chains, such as `SynchronousDestinationTestRule.INSTANCE`, in a class that applies `LiferayIntegrationTestRule`, since the chain already runs that same instance. A rule passed to `skipTestRule` in the body of an anonymous `LiferayIntegrationTestRule` subclass switches that rule off, so it is not flagged.

The validation judges the branch, not the repository. It reads each test class the branch changes as a whole, so a branch that touches any line of an offender fails, and an offender on the merge base that the branch leaves alone does not.

## Match

`(-test[^/]*/|/test/|/testIntegration/|^portal-test/).*\.java$`

The match takes test code only, which is any Java file under a module whose name holds `-test`, a `test` or `testIntegration` directory, or `portal-test`.

## Command

This check is static and needs no build. It walks each changed test file that declares a rule field, skips generated files, reads the rule fields of the class, and follows the class up through its superclasses. It uses `command grep` so each file is searched by the system grep rather than the shell's `grep` wrapper, which some environments route to another tool with its own defaults. It reads the code this way:

- A rule field is a field of the top level class annotated `@ClassRule` or `@Rule`, with each annotation on its own line as Source Formatter lays it out. Its line is the first line of the declaration after the annotations.
- A rule field applies `LiferayIntegrationTestRule` when its initializer names that class anywhere.
- A rule field adds a chained rule when its initializer is `<Rule>.INSTANCE` or `new <Rule>(...)`, or a `new AggregateTestRule(...)` that passes one of them as its own argument, also through a nested `AggregateTestRule`. A rule named inside another argument, such as in a `skipTestRule` call in the body of an anonymous `LiferayIntegrationTestRule` subclass, does not count.
- The chained rules are the `testRules.add(<Rule>.INSTANCE)` lines of `portal-test/src/com/liferay/portal/test/rule/LiferayIntegrationTestRule.java` on the branch, so the list follows the chain. When the command finds none, it prints `Unable to read the rules that LiferayIntegrationTestRule chains.`
- The superclass is found by its name: through its import or its qualified name, else as `<Superclass>.java` in the same directory, else in the same package in another directory. A path outside the same directory comes from `git ls-files`. The walk goes on as far as files resolve, so a superclass outside the repository, such as a JUnit class, ends it.
- A superclass rule field counts only when no class below it declares a rule field of the same name, which is how JUnit skips it.

It reports two kinds of lines:

- A rule field of the changed class that applies `LiferayIntegrationTestRule` while a superclass rule field that counts applies it too, or while an earlier rule field of the same class applies it. It prints as `<path>:<line>: adds a second LiferayIntegrationTestRule; <path> already declares <field>`, naming the closest superclass that declares one, or the class itself.
- A rule field of the changed class that adds a chained rule while the class applies `LiferayIntegrationTestRule` through its own rule fields or a superclass rule field that counts. It prints as `<path>:<line>: adds <Rule>, which LiferayIntegrationTestRule already runs`, once for each rule.

The scan drops comments and string literals before it reads a file, so a rule in a comment is never counted. It judges only the classes the branch changes, so a branch that adds a `LiferayIntegrationTestRule` field to a superclass and leaves the subclasses alone is not reported.

A generated file carries the `@generated` Javadoc marker that Service Builder and the other code generators stamp on every file they produce. The scan matches it case insensitively, so the `@Generated` annotation on REST Builder output is covered too, and any changed file carrying it is excluded before the scan. A generated superclass, such as every `Base*ResourceTestCase`, is still read for its rule fields. Anchor that match to a Javadoc tag or an annotation rather than searching the whole file for the bare word, or a class that only mentions `@generated` in prose drops out of the scan entirely.

```bash
RULES='
	function code(line,    c, i, j, size, text) {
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

	function finish(    name, value) {
		inside = 0
		name = declaration
		declaration = ""
		value = ""

		sub(/;[[:space:]]*$/, "", name)

		if (index(name, "=") > 0) {
			value = substr(name, index(name, "=") + 1)
			name = substr(name, 1, index(name, "=") - 1)
		}

		match(name, /[A-Za-z_$][A-Za-z0-9_$]*[[:space:]]*$/)

		name = substr(name, RSTART, RLENGTH)

		sub(/[[:space:]]+$/, "", name)

		print FILENAME "\tfield\t" start "\t" name "\t" (value ~ /(^|[^[:alnum:]_$])LiferayIntegrationTestRule([^[:alnum:]_$]|$)/) "\t" substr(scan(value), 2)
	}

	function scan(expression,    c, found, i, nesting, start) {
		gsub(/^[[:space:]]+|[[:space:]]+$/, "", expression)

		if (match(expression, /^new[[:space:]]+([A-Za-z_$][A-Za-z0-9_$]*[[:space:]]*\.[[:space:]]*)*AggregateTestRule[[:space:]]*\(/)) {
			found = ""
			nesting = 0
			start = RLENGTH + 1

			for (i = start; i <= length(expression); i++) {
				c = substr(expression, i, 1)

				if ((c == "(") || (c == "[") || (c == "{")) {
					nesting++
				}
				else if ((c == ")") || (c == "]") || (c == "}")) {
					if (nesting-- == 0) {
						return found scan(substr(expression, start, i - start))
					}
				}
				else if ((c == ",") && (nesting == 0)) {
					found = found scan(substr(expression, start, i - start))
					start = i + 1
				}
			}

			return found
		}

		for (i = 1; i <= total; i++) {
			if ((expression ~ ("^([A-Za-z_$][A-Za-z0-9_$]*[[:space:]]*\\.[[:space:]]*)*" chain[i] "[[:space:]]*\\.[[:space:]]*INSTANCE$")) || (expression ~ ("^new[[:space:]]+([A-Za-z_$][A-Za-z0-9_$]*[[:space:]]*\\.[[:space:]]*)*" chain[i] "[[:space:]]*\\("))) {
				return " " chain[i]
			}
		}

		return ""
	}

	BEGIN {
		depth = 0
		total = split(chained, chain, "|")
	}

	{
		text = code($0)

		copy = text
		level = depth

		depth += gsub(/\{/, "", copy) - gsub(/\}/, "", copy)
	}

	(level == 0) && (text ~ /^[[:space:]]*package[[:space:]]/) {
		package = text

		sub(/^[[:space:]]*package[[:space:]]+/, "", package)
		sub(/[[:space:]]*;.*$/, "", package)

		next
	}

	(level == 0) && (text ~ /^[[:space:]]*import[[:space:]]/) && (text !~ /^[[:space:]]*import[[:space:]]+static[[:space:]]/) {
		name = text

		sub(/^[[:space:]]*import[[:space:]]+/, "", name)
		sub(/[[:space:]]*;.*$/, "", name)

		match(name, /[^.]*$/)

		imports[substr(name, RSTART)] = name

		next
	}

	!opened && (level == 0) {
		header = header "\n" text

		if (match(header, /(^|[^.[:alnum:]_$])class[[:space:]]+[A-Za-z_$][A-Za-z0-9_$]*/)) {
			rest = substr(header, RSTART + RLENGTH)

			if (index(rest, "{") > 0) {
				opened = 1
				rest = substr(rest, 1, index(rest, "{") - 1)

				while (rest ~ /<[^<>]*>/) {
					gsub(/<[^<>]*>/, " ", rest)
				}

				if (match(rest, /(^|[^[:alnum:]_$])extends[[:space:]]+[A-Za-z_$][A-Za-z0-9_$.]*/)) {
					superclass = substr(rest, RSTART, RLENGTH)

					sub(/^.*extends[[:space:]]+/, "", superclass)
				}
			}
		}
	}

	(level == 1) && !inside && (text ~ /^[[:space:]]*@/) {
		if (text ~ /^[[:space:]]*@(ClassRule|Rule)[[:space:]]*$/) {
			annotated = 1
		}

		next
	}

	(level == 1) && !inside && (text ~ /[^[:space:]]/) {
		if (annotated) {
			inside = 1
			start = NR
		}

		annotated = 0
	}

	inside {
		declaration = declaration "\n" text

		if ((depth == 1) && (text ~ /;[[:space:]]*$/)) {
			finish()
		}
	}

	END {
		if (superclass ~ /\./) {
			print FILENAME "\tclass\t" superclass "\t" superclass "\tqualified"
		}
		else if (superclass in imports) {
			print FILENAME "\tclass\t" superclass "\t" imports[superclass] "\timport"
		}
		else if ((superclass != "") && (package != "")) {
			print FILENAME "\tclass\t" superclass "\t" package "." superclass "\tpackage"
		}
		else {
			print FILENAME "\tclass"
		}
	}
'

JUDGE='
	BEGIN {
		FS = "\t"
	}

	!($1 in levels) {
		levels[$1] = ++files
		paths[files] = $1
	}

	$2 == "field" {
		k = levels[$1]

		count[k]++

		chained[k, count[k]] = $6
		integration[k, count[k]] = $5
		lines[k, count[k]] = $3
		names[k, count[k]] = $4
	}

	END {
		for (j = 1; j <= count[1]; j++) {
			declared[names[1, j]] = 1
		}

		inherited = ""

		for (k = 2; k <= files; k++) {
			for (j = 1; j <= count[k]; j++) {
				if ((inherited == "") && integration[k, j] && !(names[k, j] in declared)) {
					inherited = paths[k] " already declares " names[k, j]
				}
			}

			for (j = 1; j <= count[k]; j++) {
				declared[names[k, j]] = 1
			}
		}

		own = 0

		for (j = 1; j <= count[1]; j++) {
			if (!integration[1, j]) {
				continue
			}

			if (inherited != "") {
				print paths[1] ":" lines[1, j] ": adds a second LiferayIntegrationTestRule; " inherited
			}
			else if (own > 0) {
				print paths[1] ":" lines[1, j] ": adds a second LiferayIntegrationTestRule; " paths[1] " already declares " names[1, own]
			}
			else {
				own = j
			}
		}

		if ((own == 0) && (inherited == "")) {
			exit
		}

		for (j = 1; j <= count[1]; j++) {
			size = split(chained[1, j], rules, " ")

			for (i = 1; i <= size; i++) {
				print paths[1] ":" lines[1, j] ": adds " rules[i] ", which LiferayIntegrationTestRule already runs"
			}
		}
	}
'

CHAINED=$(
	sed \
		-e 's/^[[:space:]]*testRules\.add(\([A-Za-z0-9_]*\)\.INSTANCE);[[:space:]]*$/\1/p' \
		-n \
		portal-test/src/com/liferay/portal/test/rule/LiferayIntegrationTestRule.java \
		| paste -d '|' -s -
)

if [[ -z ${CHAINED} ]]
then
	echo "Unable to read the rules that LiferayIntegrationTestRule chains." >&2
fi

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

		command grep \
			--extended-regexp \
			--quiet \
			--regexp='^[[:space:]]*@(ClassRule|Rule)[[:space:]]*$' \
			"${FILE}" || continue

		CLASS=${FILE}

		while [[ -n ${CLASS} ]]
		do
			PARSED=$(awk -v chained="${CHAINED}" "${RULES}" "${CLASS}")

			printf '%s\n' "${PARSED}"

			IFS=$'\t' read -r _ _ SUPERCLASS QUALIFIED SOURCE <<< "${PARSED##*$'\n'}"

			if [[ -z ${SUPERCLASS} ]]
			then
				CLASS=""
			elif [[ ${SOURCE} == package && -f $(dirname "${CLASS}")/${SUPERCLASS}.java ]]
			then
				CLASS=$(dirname "${CLASS}")/${SUPERCLASS}.java
			else
				CLASS=$(git ls-files -- "*/${QUALIFIED//.//}.java" | head --lines=1)
			fi
		done | awk "${JUDGE}"
	done
)

printf '%s' "${FINDINGS}"
```

**Judge this from `${FINDINGS}` and never from the exit status**, which carries no verdict in either direction. The loop's status is whatever its last iteration happened to leave behind.

Run the command from `${REPO_ROOT}`, with the branch checked out. The changed paths and the path of `LiferayIntegrationTestRule` are relative to the repository root, so from any directory below it, the chained rules cannot be read and every file test fails.

Use `while read` rather than a `for` over an unquoted substitution, so a path holding whitespace stays one file rather than splitting into several.

When `${FINDINGS}` is empty and the command printed no error, no changed test class applies `LiferayIntegrationTestRule` twice or adds a rule it chains, so the validation passes.

When `${FINDINGS}` is empty and the command printed `Unable to read the rules that LiferayIntegrationTestRule chains.`, the chained rules went unchecked, so report **NOT VERIFIED** and quote that line.

Otherwise, the validation fails. Report the message below to the developer with one row for each finding, giving the path and the line as the finding prints them, and return it as the failure note.

```markdown
**A test class applies `LiferayIntegrationTestRule` or a rule it chains twice.** JUnit runs every rule field of a test class and of its superclasses, and skips a superclass field only when a subclass field has the same name. Remove the repeated rule from each field below. Keep the other rules, as one field such as `permissionCheckerMethodTestRule = PermissionCheckerMethodTestRule.INSTANCE` when only one is left, and delete the field when none is left. When the class needs its own `LiferayIntegrationTestRule`, such as one that calls `skipTestRule`, give its field the name of the superclass field instead, so that only the subclass field runs. For additional questions, use #t-core-infrastructure on Slack.

| File | Line | Repeated Rule | Already Applied by |
| --- | --- | --- | --- |
| <file> | <line> | <rule> | <the path and field that already declare LiferayIntegrationTestRule, or LiferayIntegrationTestRule for a chained rule> |
```

## Time Estimate

~10-30 sec (static, no build).