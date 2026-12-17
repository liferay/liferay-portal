# Delete After Test Run

Flags an integration test that deletes a fixture model by hand at the end of an `@After` method when the field could carry `@DeleteAfterTestRun` instead. `LiferayIntegrationTestRule` processes that annotation after every `@After` method has run, so the annotation does the same delete, and the teardown code and its service reference can go. A delete stays explicit when moving it would change the order in which the models are deleted.

The scan reads only `.java` files under `src/testIntegration` or `test/integration` and skips a file that holds `@generated`. It reads an `@After` method declared `public void <name>()`, with an optional `throws` clause, and these private instance fields of the class, which may be `final` and may carry annotations: a field of type `X`, `Collection<X>`, `List<X>`, `Set<X>`, or `X[]` holds the model `X`.

A statement of the method is a convertible delete of a field `_f` with model `X` when it is one of the shapes below, where `<service>` is a `_<name>LocalService` field, a `<Name>LocalServiceUtil` class, or `GroupTestUtil`, and `X` is both the model of the field and the name after `delete`. A `Company` delete is never convertible.

- `<service>.deleteX(_f);` or `<service>.deleteX(_f.getXId());`
- `if (_f != null) { <service>.deleteX(_f); }`, also with a `.get...Id()` argument
- `for (X x : _f) { <service>.deleteX(x); }`, also with `x.get...Id()`

The movable set is the longest run of convertible deletes at the end of the method. The method is reported when all of these hold:

- `DeleteAfterTestRun` deletes the models it holds in this order: first every model outside the list below, then `User`, `Organization`, `Role`, `UserGroup`, `Group`, `LayoutPrototype`, `LayoutSetPrototype`, and `Company`, and fields of the same model in declaration order. Two different models outside the list have no order. The movable fields keep their relative order under it, and each one is deleted before every other field of the class that already carries `@DeleteAfterTestRun`.
- The method does not end up empty while it has `@Override`.
- When the class has an `extends` clause, the first statement of the method is `super.<name>();`.

The validation judges the branch, not the repository. It reports a method only when the branch changes a line of it or adds the file.

## Source Formatter Candidate

This validation stands in for a Source Formatter check. Source Formatter catches the same code at format time and in CI without a pr-check run, so the check is the intended home of this rule, and this validation is the guard until it lands. When the check lands in `modules/util/source-formatter`, delete this file and its entry in `SKILL.md`.

- Check: `JavaDeleteAfterTestRunCheck`
- Source Formatter pull request: https://github.com/ling-alan-huang/liferay-portal/pull/4473
- Ticket: LPD-122439

## Match

`(/src/testIntegration/|/test/integration/).*\.java$`

The match takes the Java files of integration tests, which sit in a `testIntegration` source set or in `portal-impl/test/integration`.

## Command

This check is static and needs no build. It reads every changed integration test with one `awk` program. The program drops comments and string literals, keeping a `#` where a comment was so that a comment inside the method stops a run of deletes, splits the class into members, and prints one line for each `@After` method that passes the rules above, with the lines the method spans. The command prints a line only when the diff against the merge base touches those lines. The program uses only POSIX `awk` features.

- A finding prints as `<path>:<line>: <Class>.<method> deletes <fields> that @DeleteAfterTestRun can delete`, where `<line>` is the line of the method.
- A candidate for judgment prints with `candidate,` after the line number. It is an `@After` method that ends with a delete whose arguments name a private instance field, in a shape the scan cannot read, or an `@After` method whose declaration the scan cannot read.

```bash
SCAN='
	BEGIN {
		split("User Organization Role UserGroup Group LayoutPrototype LayoutSetPrototype Company", order, " ")

		for (i in order) {
			rank[order[i]] = i + 0
		}
	}

	function addStatement(text) {
		gsub(/[[:space:]]+/, " ", text)
		sub(/^ /, "", text)
		sub(/ $/, "", text)

		gsub(/\( /, "(", text)
		gsub(/ \)/, ")", text)
		gsub(/\. /, ".", text)
		gsub(/ \./, ".", text)

		if (text != "") {
			statements[++statementCount] = text
		}
	}

	function before(a, b,    ra, rb) {
		if (fmodel[a] == fmodel[b]) {
			return a < b
		}

		ra = rank[fmodel[a]] + 0
		rb = rank[fmodel[b]] + 0

		if ((ra == 0) && (rb == 0)) {
			return 0
		}

		return ra < rb
	}

	function evaluate(k,    d, i, j, moved, names, run, text) {
		splitStatements(mbody[k])

		for (i = 1; i <= statementCount; i++) {
			if (readStatement(statements[i])) {
				targets[i] = matched
			}
			else {
				targets[i] = 0
			}
		}

		run = statementCount

		while ((run > 0) && targets[run]) {
			run--
		}

		moved = statementCount - run

		if (moved == 0) {
			candidate = ""

			text = statements[statementCount]

			if ((statementCount > 0) && match(text, /\.delete[A-Za-z0-9_]*\(/)) {
				text = substr(text, RSTART + RLENGTH)

				for (i = 1; i <= nfields; i++) {
					if ((fmodel[i] != "") && (fmodel[i] !~ /^(Boolean|Company|Double|File|Integer|Long|Object|ServiceContext|String)$/) && !fstatic[i] && (text ~ ("(^|[^A-Za-z0-9_$])" fname[i] "([^A-Za-z0-9_$]|$)"))) {
						candidate = fname[i]

						break
					}
				}
			}

			return ""
		}

		for (i = run + 1; i <= statementCount; i++) {
			for (j = i + 1; j <= statementCount; j++) {
				if (!before(targets[i], targets[j])) {
					return ""
				}
			}
		}

		for (d = 1; d <= nfields; d++) {
			if (!fdat[d] || fstatic[d] || (fmodel[d] == "")) {
				continue
			}

			for (i = run + 1; i <= statementCount; i++) {
				if (targets[i] == d) {
					break
				}
			}

			if (i <= statementCount) {
				continue
			}

			for (i = run + 1; i <= statementCount; i++) {
				if (!before(targets[i], d)) {
					return ""
				}
			}
		}

		if ((moved == statementCount) && mover[k]) {
			return ""
		}

		if (extending && (statements[1] != ("super." mname[k] "();"))) {
			return ""
		}

		names = ""

		for (i = run + 1; i <= statementCount; i++) {
			names = names ", " fname[targets[i]]
		}

		return substr(names, 3)
	}

	function getModel(type) {
		if (type ~ /^(Collection|List|Set)<[A-Za-z0-9_]+>$/) {
			sub(/^[A-Za-z]+</, "", type)
			sub(/>$/, "", type)

			return type
		}

		if (type ~ /^[A-Za-z0-9_]+\[\]$/) {
			sub(/\[\]$/, "", type)

			return type
		}

		if (type ~ /^[A-Za-z0-9_]+$/) {
			return type
		}

		return ""
	}

	function getRow(position,    text) {
		text = substr(all, 1, position)

		return 1 + gsub(/\n/, "", text)
	}

	function hasAnnotation(name,    i) {
		for (i = 1; i <= count; i++) {
			if (annotations[i] == name) {
				return 1
			}
		}

		return 0
	}

	function parseAnnotations(text,    c, i, level, name) {
		split("", annotations)

		count = 0

		gsub(/#/, " ", text)
		sub(/^[[:space:]]+/, "", text)

		while (substr(text, 1, 1) == "@") {
			match(text, /^@[A-Za-z0-9_$.]+/)

			name = substr(text, 2, RLENGTH - 1)

			sub(/^.*\./, "", name)

			annotations[++count] = name
			text = substr(text, RLENGTH + 1)

			sub(/^[[:space:]]+/, "", text)

			if (substr(text, 1, 1) == "(") {
				level = 0

				for (i = 1; i <= length(text); i++) {
					c = substr(text, i, 1)

					if (c == "(") {
						level++
					}
					else if ((c == ")") && (--level == 0)) {
						break
					}
				}

				text = substr(text, i + 1)

				sub(/^[[:space:]]+/, "", text)
			}
		}

		return text
	}

	function readCall(call,    rest) {
		if (call !~ /^(_[A-Za-z0-9_]+LocalService|[A-Za-z0-9_]+LocalServiceUtil|GroupTestUtil)\.delete[A-Za-z0-9_]+\([A-Za-z_][A-Za-z0-9_]*(\.get[A-Za-z0-9_]+Id\(\))?\);$/) {
			return 0
		}

		rest = call

		sub(/^[A-Za-z0-9_]+\.delete/, "", rest)

		callModel = rest

		sub(/\(.*$/, "", callModel)

		rest = substr(rest, length(callModel) + 2)

		callArgument = rest

		sub(/[^A-Za-z0-9_].*$/, "", callArgument)

		callGetter = ""

		if (rest ~ /\.get/) {
			callGetter = rest

			sub(/^[A-Za-z0-9_]+\.get/, "", callGetter)
			sub(/Id\(\).*$/, "", callGetter)
		}

		return 1
	}

	function readMember(from, to, open, equals,    head, name, text, type) {
		if (open && !equals) {
			head = parseAnnotations(substr(all, from, open - from))

			if (!hasAnnotation("After")) {
				return
			}

			sub(/[[:space:]]+$/, "", head)

			if (head !~ /^public[[:space:]]+void[[:space:]]+[A-Za-z_$][A-Za-z0-9_$]*[[:space:]]*\([[:space:]]*\)([[:space:]]+throws[[:space:]]+[A-Za-z0-9_$.,[:space:]]+)?$/) {
				if (head ~ /(^|[[:space:]])static[[:space:]]/) {
					return
				}

				unreadable[++nunreadable] = getRow(from + match(substr(all, from, to - from), /[^#[:space:]]/) - 1)

				return
			}

			name = head

			sub(/^public[[:space:]]+void[[:space:]]+/, "", name)
			sub(/[[:space:]]*\(.*$/, "", name)

			nmethods++

			mbody[nmethods] = substr(all, open + 1, to - open - 1)
			mname[nmethods] = name
			mover[nmethods] = hasAnnotation("Override")

			text = substr(all, from, to - from + 1)

			match(text, /[^#[:space:]]/)

			mfirst[nmethods] = getRow(from + RSTART - 1)

			match(text, "(^|[^A-Za-z0-9_$])void[[:space:]]+" name "[[:space:]]*\\(")

			mline[nmethods] = getRow(from + RSTART + RLENGTH - 2)
			mlast[nmethods] = getRow(to)

			return
		}

		head = parseAnnotations(substr(all, from, to - from + 1))

		if (index(head, "=") > 0) {
			head = substr(head, 1, index(head, "=") - 1)
		}

		sub(/;.*$/, "", head)
		gsub(/[[:space:]]+/, " ", head)
		sub(/ $/, "", head)

		if (head !~ /^private /) {
			return
		}

		sub(/^private /, "", head)

		nfields++

		fdat[nfields] = hasAnnotation("DeleteAfterTestRun")
		fstatic[nfields] = 0

		while (head ~ /^(final|static|transient|volatile) /) {
			if (head ~ /^static /) {
				fstatic[nfields] = 1
			}

			sub(/^[a-z]+ /, "", head)
		}

		name = head
		type = head

		sub(/^.* /, "", name)
		sub(/ [^ ]*$/, "", type)

		fmodel[nfields] = (type == head) ? "" : getModel(type)
		fname[nfields] = name

		if (!(name in findex)) {
			findex[name] = nfields
		}
	}

	function readStatement(statement,    inner, name, type, variable) {
		matched = 0

		if (statement ~ /^if \(_[A-Za-z0-9_]+ != null\) \{ .* \}$/) {
			name = statement

			sub(/^if \(/, "", name)
			sub(/ != null\).*$/, "", name)

			inner = statement

			sub(/^if \([^)]*\) \{ /, "", inner)
			sub(/ \}$/, "", inner)

			if (!readCall(inner) || (callArgument != name)) {
				return 0
			}

			return setField(name, callModel)
		}

		if (statement ~ /^for \([A-Za-z0-9_]+ [A-Za-z_][A-Za-z0-9_]* : _[A-Za-z0-9_]+\) \{ .* \}$/) {
			type = statement

			sub(/^for \(/, "", type)
			sub(/ .*$/, "", type)

			variable = statement

			sub(/^for \([A-Za-z0-9_]+ /, "", variable)
			sub(/ .*$/, "", variable)

			name = statement

			sub(/^[^:]*: /, "", name)
			sub(/\).*$/, "", name)

			inner = statement

			sub(/^for \([^)]*\) \{ /, "", inner)
			sub(/ \}$/, "", inner)

			if (!readCall(inner) || (callArgument != variable) || (callModel != type)) {
				return 0
			}

			return setField(name, type)
		}

		if (!readCall(statement) || (callArgument !~ /^_/)) {
			return 0
		}

		if ((callGetter != "") && (callGetter != callModel)) {
			return 0
		}

		return setField(callArgument, callModel)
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
				return text "#"
			}
			else if (substr(line, i, 2) == "/*") {
				comment = 1
				i++
				text = text "#"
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

	function setField(name, model) {
		if (!(name in findex) || (model == "Company") || (fmodel[findex[name]] != model) || fstatic[findex[name]]) {
			return 0
		}

		matched = findex[name]

		return 1
	}

	function splitStatements(body,    brace, c, i, paren, size, text) {
		statementCount = 0

		brace = 0
		paren = 0
		size = length(body)
		text = ""

		for (i = 1; i <= size; i++) {
			c = substr(body, i, 1)
			text = text c

			if (c == "(") {
				paren++
			}
			else if (c == ")") {
				paren--
			}
			else if (c == "{") {
				brace++
			}
			else if ((c == "}") || (c == ";")) {
				if (c == "}") {
					brace--
				}

				if ((paren == 0) && (brace == 0)) {
					addStatement(text)

					text = ""
				}
			}
		}

		addStatement(text)
	}

	{
		if (index($0, "@generated") > 0) {
			generated = 1
		}

		all = all removeCommentsAndLiterals($0) "\n"
	}

	END {
		if (generated) {
			exit
		}

		size = length(all)

		brace = 0
		equals = 0
		from = 1
		open = 0
		paren = 0

		for (i = 1; i <= size; i++) {
			c = substr(all, i, 1)

			if (c == "(") {
				paren++
			}
			else if (c == ")") {
				paren--
			}
			else if (paren > 0) {
				continue
			}
			else if (c == "{") {
				if (brace == 0) {
					head = parseAnnotations(substr(all, from, i - from))

					if (head !~ /(^|[[:space:]])class[[:space:]]+[A-Za-z_$]/) {
						exit
					}

					match(head, /(^|[[:space:]])class[[:space:]]+[A-Za-z_$][A-Za-z0-9_$]*/)

					class = substr(head, RSTART, RLENGTH)

					sub(/^.*[[:space:]]/, "", class)

					head = substr(head, RSTART + RLENGTH)

					while (sub(/<[^<>]*>/, "", head)) {
					}

					extending = (head ~ /(^|[[:space:]])extends[[:space:]]/)
					from = i + 1
				}
				else if ((brace == 1) && !open) {
					open = i
				}

				brace++
			}
			else if (c == "}") {
				brace--

				if (brace == 0) {
					break
				}

				if ((brace == 1) && !equals) {
					readMember(from, i, open, equals)

					from = i + 1
					equals = 0
					open = 0
				}
			}
			else if (c == ";") {
				if (brace == 0) {
					from = i + 1
				}
				else if (brace == 1) {
					readMember(from, i, open, equals)

					from = i + 1
					equals = 0
					open = 0
				}
			}
			else if ((c == "=") && (brace == 1)) {
				equals = 1
			}
		}

		for (k = 1; k <= nmethods; k++) {
			candidate = ""

			fields = evaluate(k)

			if (fields != "") {
				print "finding\t" mline[k] "\t" mfirst[k] "\t" mlast[k] "\t" class "." mname[k] " deletes " fields " that @DeleteAfterTestRun can delete"
			}
			else if (candidate != "") {
				print "candidate\t" mline[k] "\t" mfirst[k] "\t" mlast[k] "\t" class "." mname[k] " ends with a delete of " candidate " in a shape the scan cannot read"
			}
		}

		for (k = 1; k <= nunreadable; k++) {
			print "candidate\t" unreadable[k] "\t" unreadable[k] "\t" unreadable[k] "\tan @After method has a shape the scan cannot read"
		}
	}
'

TOUCHED='
	/^@@/ {
		size = split(substr($3, 2), range, ",")

		count = (size > 1) ? range[2] + 0 : 1
		start = range[1] + 0

		if (count == 0) {
			if ((start >= first) && (start < last)) {
				touched = 1
			}
		}
		else if ((start <= last) && ((start + count - 1) >= first)) {
			touched = 1
		}
	}

	END {
		exit !touched
	}
'

CHANGED=$(bash "${SKILL_DIR}/select_paths.sh" "${MERGE_BASE}" "${VALIDATION_FILE}")

FINDINGS=$(
	printf '%s\n' "${CHANGED}" | while IFS= read -r FILE
	do
		[[ -f ${FILE} ]] || continue

		DIFF=$(git diff --unified=0 "${MERGE_BASE}...HEAD" -- "${FILE}")

		awk "${SCAN}" "${FILE}" | while IFS=$'\t' read -r KIND LINE FIRST LAST TEXT
		do
			if awk -v first="${FIRST}" -v last="${LAST}" "${TOUCHED}" <<< "${DIFF}"
			then
				if [[ ${KIND} == candidate ]]
				then
					echo "${FILE}:${LINE}: candidate, ${TEXT}"
				else
					echo "${FILE}:${LINE}: ${TEXT}"
				fi
			fi
		done
	done | sort --unique
)

printf '%s' "${FINDINGS}"
```

**Judge this from `${FINDINGS}` and never from the exit status**, which carries no verdict in either direction. The status is whatever the last iteration of the loop left behind.

Run the command from `${REPO_ROOT}`, with the branch checked out and the working tree clean. The scan reads the files of the working tree and compares their paths with the diff, which names every path from the repository root, so from any directory below it, no path matches and the check passes without reporting anything.

When `${FINDINGS}` is empty, the branch leaves no touched teardown that deletes a fixture model `@DeleteAfterTestRun` could delete, so the validation passes.

Otherwise, a line without `candidate,` is a finding as printed. A line with it is a candidate, not a finding. Read the method it names and apply the rules at the top of this file by hand. The candidate is a finding when the trailing run of the method deletes, through the local service of the model, a private instance field that holds that model, and the order that the rules require holds. A delete of anything other than a held model, such as a configuration, a file, a service, or a `Company`, is not a finding.

When every line is a candidate and none is a finding, the validation passes.

When any line is a finding, the validation fails. Report the message below to the developer with one row for each finding and return it as the failure note.

```markdown
**A test deletes by hand in `@After` the fixtures that `@DeleteAfterTestRun` can delete.** Annotate each field with `@DeleteAfterTestRun` and remove its delete from the `@After` method. Remove the method too when nothing else is left in it and it has no `@Override`, and remove the service reference when nothing else uses it. The annotation deletes after every `@After` method has run, so a delete that must happen earlier, or that the order of models does not allow, stays in the method. For additional questions, use #t-core-infrastructure on Slack.

| File | Line | Method | Fields |
| --- | --- | --- | --- |
| <file> | <line> | <class>.<method> | <fields> |
```

## Time Estimate

~5-15 sec for the command (static, no build), plus reading each candidate.