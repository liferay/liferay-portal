# OSGi Commands Marker

Flags a Gogo command that a class registers without the `OSGiCommands` marker. Source Formatter's `OSGiCommandsCheck` checks the name of a Gogo command class against `<scope>OSGiCommands`, its public methods against `osgi.command.function`, and each declared function for a method, but only when the class implements `OSGiCommands`. Any other class that declares `osgi.command.*` properties escapes every one of those rules, as `AntivirusAsyncFileStoreSchedulerJobConfiguration` did when `04e99372065c4` made its `scan` method private and left `antivirus:scan` with nothing to call. So `osgi.command.*` properties belong only on a component that implements `OSGiCommands` and registers under `OSGiCommands.class`, and a `registerService` call that passes them registers under `OSGiCommands.class`.

## Match

`^modules/.*/src/main/java/.*\.java$|^portal-(impl|kernel)/src/.*\.java$ &! ^modules/third-party/`

## Command

This check is static and needs no build. It reads each changed Java file that the branch keeps and that mentions `osgi.command.`, and reports two kinds of lines:

- **Component.** The first `@Component` annotation of the file sets an `osgi.command.*` property, and either the top level class does not implement `OSGiCommands` directly, through the import of `com.liferay.osgi.util.osgi.commands.OSGiCommands` or by its full name, or the annotation sets a `service` that neither lists `OSGiCommands.class` nor is empty. An empty `service = {}` is allowed for a component that registers itself under `OSGiCommands.class` at the end of its activation: the empty list keeps the component immediate, and the properties stay in `@Component`, where `OSGiCommandsCheck` reads them. The line is reported whichever lines of the file the branch changed, so a branch that touches such a class must move it to the marker or drop its `osgi.command.*` properties.
- **Registration.** A `registerService` call on a line the branch adds passes an `osgi.command.*` property in the call itself, and its first argument is not `OSGiCommands.class`.

Each finding prints as `<path>:<line>: <reason>`.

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
	function closingIndex(open,    c, i, level, quote) {
		level = 0
		quote = 0

		for (i = open + 1; i <= length(all); i++) {
			c = substr(all, i, 1)

			if (quote) {
				if (c == "\\") {
					i++
				}
				else if (c == "\"") {
					quote = 0
				}
			}
			else if (c == "\"") {
				quote = 1
			}
			else if (c == "(") {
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

	function isAdded(first, last,    row) {
		for (row = first; row <= last; row++) {
			if (row in added) {
				return 1
			}
		}

		return 0
	}

	function removeComments(line,    c, i, j, size, text) {
		if (!comment && (line !~ /["\/\047]/)) {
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
			else if (substr(line, i, 2) == "//") {
				return text
			}
			else if (substr(line, i, 2) == "/*") {
				comment = 1
				i++
			}
			else {
				c = substr(line, i, 1)

				if ((c == "\"") || (c == "\047")) {
					for (j = i + 1; (j <= size) && (substr(line, j, 1) != c); j++) {
						if (substr(line, j, 1) == "\\") {
							j++
						}
					}

					c = substr(line, i, j - i + 1)
					i = j
				}

				text = text c
			}
		}

		return text
	}

	function report(    annotation, argument, call, closing, header, marker, open, position, services, start) {
		header = ""

		if (match(all, /\n[A-Za-z ]*class[[:space:]]+[A-Za-z0-9_$]+[^{]*\{/)) {
			header = substr(all, RSTART, RLENGTH)

			while (gsub(/<[^<>]*>/, "", header)) {
			}
		}

		marker = (header ~ /[^A-Za-z0-9_$]implements[^{]*[^A-Za-z0-9_$.]com[.]liferay[.]osgi[.]util[.]osgi[.]commands[.]OSGiCommands[^A-Za-z0-9_$.]/) || ((header ~ /[^A-Za-z0-9_$]implements[^{]*[^A-Za-z0-9_$.]OSGiCommands[^A-Za-z0-9_$.]/) && (imports["OSGiCommands"] == "com.liferay.osgi.util.osgi.commands.OSGiCommands"))

		if (match(all, /@Component[[:space:]]*\(/)) {
			start = RSTART
			open = RSTART + RLENGTH - 1

			closing = closingIndex(open)

			annotation = (closing == 0) ? "" : substr(all, open, closing - open + 1)

			if (annotation ~ /"osgi[.]command[.]/) {
				services = ""

				if (match(annotation, /[^A-Za-z0-9_$.]service[[:space:]]*=[[:space:]]*(\{[^}]*\}|[A-Za-z0-9_$.]+[.]class)/)) {
					services = substr(annotation, RSTART, RLENGTH)
				}

				if (!marker) {
					print FILENAME ":" getRow(start) ": declares osgi.command.* properties on a class that does not implement OSGiCommands"
				}
				else if ((services != "") && (services !~ /=[[:space:]]*\{[[:space:]]*\}$/) && (services !~ /[^A-Za-z0-9_$.](com[.]liferay[.]osgi[.]util[.]osgi[.]commands[.])?OSGiCommands[.]class/)) {
					print FILENAME ":" getRow(start) ": declares osgi.command.* properties on a component whose service neither lists OSGiCommands.class nor is empty"
				}
			}
		}

		position = 1

		while (match(substr(all, position), /registerService[[:space:]]*\(/)) {
			start = position + RSTART - 1
			open = start + RLENGTH - 1
			position = open + 1

			closing = closingIndex(open)

			if (closing == 0) {
				break
			}

			call = substr(all, open + 1, closing - open - 1)

			if ((call !~ /"osgi[.]command[.]/) || !isAdded(getRow(start), getRow(closing))) {
				continue
			}

			argument = call

			sub(/,.*/, "", argument)
			gsub(/[[:space:]]+/, "", argument)

			if (argument !~ /^(com[.]liferay[.]osgi[.]util[.]osgi[.]commands[.])?OSGiCommands[.]class$/) {
				print FILENAME ":" getRow(start) ": registers osgi.command.* properties under " argument " rather than OSGiCommands.class"
			}
		}
	}

	BEGIN {
		size = split(lines, values, "\n")

		for (i = 1; i <= size; i++) {
			added[values[i]] = 1
		}
	}

	{
		line = removeComments($0)

		all = all line "\n"

		if (line ~ /^import[[:space:]]+[A-Za-z0-9_$.]+[[:space:]]*;/) {
			name = line

			sub(/^import[[:space:]]+/, "", name)
			sub(/[[:space:]]*;.*$/, "", name)

			simple = name

			sub(/.*\./, "", simple)

			imports[simple] = name
		}
	}

	END {
		if (NR > 0) {
			report()
		}
	}
'

FINDINGS=$(
	bash "${SKILL_DIR}/select_paths.sh" "${MERGE_BASE}" "${VALIDATION_FILE}" | while IFS= read -r FILE
	do
		[[ -f ${FILE} ]] || continue

		command grep --fixed-strings --quiet 'osgi.command.' "${FILE}" || continue

		LINES=$(git diff --unified=0 "${MERGE_BASE}...HEAD" -- "${FILE}" | awk "${ADDED}")

		[[ -z ${LINES} ]] && continue

		awk -v lines="${LINES}" "${SCAN}" "${FILE}"
	done
)

printf '%s' "${FINDINGS}"
```

**Judge this from `${FINDINGS}` and never from the exit status**, which carries no verdict in either direction. The loop's status is whatever its last iteration happened to leave behind, so a clean branch and a branch with findings can both exit 0.

Run the command from `${REPO_ROOT}`, with the branch checked out and the working tree clean. The scan reads the files of the working tree and compares their paths with the diff, which names every path from the repository root, so from any directory below it, no path matches and the check passes without reporting anything.

Use `while read` rather than a `for` over an unquoted substitution, so a path holding whitespace stays one file rather than splitting into several.

An empty `${FINDINGS}` means that every Gogo command the branch declares or registers carries the `OSGiCommands` marker, and the validation passes.

Otherwise, read the code that each line names and decide it from the first row of this table that applies:

| Line | Verdict |
| --- | --- |
| The `osgi.command.*` text sits in a string that is not a service property, such as a log message or a property name compared at run time | Not a finding |
| `registers ... under <argument>`, and the argument is a variable that holds `OSGiCommands.class` | Not a finding |
| Any other line, including a class that inherits `OSGiCommands` from a superclass rather than implementing it, which `OSGiCommandsCheck` does not see | Finding, and the validation fails |

Report the message below to the developer with one row for each finding and return it as the failure note.

```markdown
**A Gogo command is registered without the `OSGiCommands` marker.** Only a class that implements `OSGiCommands` and registers under `OSGiCommands.class` may carry `osgi.command.*` properties, so that Source Formatter's `OSGiCommandsCheck` checks its name, its public methods, and a method for each declared function. Move the command into a `<scope>OSGiCommands` class that implements `OSGiCommands`, or remove the `osgi.command.*` properties when the command is not needed. For additional questions, use #t-core-infrastructure on Slack.

| File | Line | Fix |
| --- | --- | --- |
| <file> | <line> | <implement OSGiCommands and register under OSGiCommands.class, or remove the osgi.command.* properties> |
```

## Time Estimate

~1-5 sec for the command (static, no build), plus reading each line it prints.