# String Bytes Reader

Flags a `String` whose bytes are wrapped in an `InputStream` only to be passed to a consumer that also takes a `Reader` or a `String`, as in `saxReader.read(new UnsyncByteArrayInputStream(content.getBytes()))`. The consumer decodes the bytes back into characters, so the encoding costs a copy and a charset round trip, and the call passes the `String` through `UnsyncStringReader` or the `String` overload instead, as in `saxReader.read(new UnsyncStringReader(content))`.

## Source Formatter Candidate

This validation stands in for a Source Formatter check. Source Formatter catches the same code at format time and in CI without a pr-check run, so the check is the intended home of this rule, and this validation is the guard until it lands. When the check lands in `modules/util/source-formatter`, delete this file and its entry in `SKILL.md`.

- Check: `JavaStringBytesReaderCheck`
- Source Formatter pull request: https://github.com/ling-alan-huang/liferay-portal/pull/4454
- Ticket: LPD-119767

## Match

`\.java$`

## Command

This check is static and needs no build. It reads each changed Java file the branch keeps, drops comments and string literals, and reports each `new ByteArrayInputStream` or `new UnsyncByteArrayInputStream` that starts on a line the branch adds when both of these hold:

- Its argument is the `getBytes` result of a `String`, or a local `byte[]` assigned from one. The receiver of `getBytes` counts as a `String` when it is a literal, a method call on an instance, or a name the file declares as a `String` or does not declare at all. A class name such as `FileUtil` and a name declared with another type do not count.
- The stream is passed, directly or through the local variable it is assigned to, to a call on this list, matched by the type of its receiver, its name, and its number of arguments, so that only the overloads with a `Reader` or `String` counterpart are reported: `new InputSource(InputStream)`, `Jalopy.setInput(InputStream, String)`, `Json.createParser(InputStream)`, `Json.createReader(InputStream)`, `JsonProvider.createParser(InputStream)`, `JsonProvider.createReader(InputStream)`, `PortletResponseUtil.write(MimeResponse, InputStream)`, `PropertiesUtil.load(InputStream, String)`, `SAXReader.read` and `SAXReaderUtil.read` with one or two arguments, `new StreamSource(InputStream)`, `new StreamSource(InputStream, String)`, `UnsecureSAXReaderUtil.read` with one or two arguments, `WorkflowModelParser.parse(InputStream)`, and `WorkflowModelParser.parse(long, InputStream)`. The type of a receiver is its own name when it starts with an uppercase letter, and otherwise the type of its declaration in the file.

Consumers that only take an `InputStream`, such as `ConfigurationHandler.read` or `DLAppService.addFileEntry`, are not reported, and neither is a test that feeds a stream on purpose to an API outside the list, such as `StringUtil.read(InputStream)`. Each finding prints as `<path>:<line>: wraps the bytes of a String in an InputStream for <call>, which also takes a Reader or a String`.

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
	function getArgumentsCount(closing, open,    c, count, i, level) {
		count = 1
		level = 0

		for (i = open + 1; i < closing; i++) {
			c = substr(all, i, 1)

			if ((c == "(") || (c == "[") || (c == "{")) {
				level++
			}
			else if ((c == ")") || (c == "]") || (c == "}")) {
				level--
			}
			else if ((c == ",") && (level == 0)) {
				count++
			}
		}

		return count
	}

	function getClosingIndex(open,    c, i, level) {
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

	function getConsumer(end, start,    call, closing, count, name, open, receiver, rest, type) {
		rest = substr(all, 1, start - 1)

		if (match(rest, /[A-Za-z_$][A-Za-z0-9_$]*[[:space:]]*=[[:space:]]*$/)) {
			name = substr(rest, RSTART, RLENGTH)

			sub(/[[:space:]]*=.*$/, "", name)

			rest = substr(all, end + 1)

			if (!match(rest, "(^|[^A-Za-z0-9_$])" name "([^A-Za-z0-9_$]|$)")) {
				return ""
			}

			start = end + RSTART + 1
		}

		open = getOpeningIndex(start)

		if (open == 0) {
			return ""
		}

		rest = substr(all, 1, open - 1)

		if (!match(rest, /(new[[:space:]]+)?[A-Za-z_$][A-Za-z0-9_$.]*[[:space:]]*$/)) {
			return ""
		}

		call = substr(rest, RSTART, RLENGTH)

		gsub(/[[:space:]]+$/, "", call)
		sub(/^new[[:space:]]+/, "new ", call)

		closing = getClosingIndex(open)

		if (closing == 0) {
			return ""
		}

		count = getArgumentsCount(closing, open)

		if (call ~ /^new /) {
			type = substr(call, 5)

			sub(/^.*\./, "", type)

			return (((type "#" count) in consumers) ? call : "")
		}

		if (index(call, ".") == 0) {
			return ""
		}

		receiver = call

		sub(/\.[^.]*$/, "", receiver)
		sub(/^this\./, "", receiver)
		sub(/^.*\./, "", receiver)

		type = receiver

		if (receiver !~ /^[A-Z]/) {
			type = getType(receiver)
		}

		name = call

		sub(/^.*\./, "", name)

		return (((type "." name "#" count) in consumers) ? call : "")
	}

	function getOpeningIndex(position,    c, i, level) {
		level = 0

		for (i = position - 1; i > 0; i--) {
			c = substr(all, i, 1)

			if (c == ")") {
				level++
			}
			else if (c == "(") {
				if (level == 0) {
					return i
				}

				level--
			}
			else if ((level == 0) && ((c == ";") || (c == "{") || (c == "}"))) {
				return 0
			}
		}

		return 0
	}

	function getRow(position,    text) {
		text = substr(all, 1, position)

		return 1 + gsub(/\n/, "", text)
	}

	function getType(name,    rest, type) {
		rest = all

		while (match(rest, "[A-Za-z_$][A-Za-z0-9_$.]*(<[^;(){}]*>)?(\\[\\])?[[:space:]]+" name "[[:space:]]*[;=,):]")) {
			type = substr(rest, RSTART, RLENGTH)
			rest = substr(rest, RSTART + RLENGTH)

			sub(/[<[[:space:]].*$/, "", type)
			sub(/^.*\./, "", type)

			if (type !~ /^(case|else|final|new|return|throw|yield)$/) {
				return type
			}
		}

		return ""
	}

	function isStringBytes(argument, position,    initializer, receiver, rest, type) {
		gsub(/^[[:space:]]+|[[:space:]]+$/, "", argument)

		if (match(argument, /^[A-Za-z0-9_$.]*(\(\))?[[:space:]]*\.[[:space:]]*getBytes[[:space:]]*\([^()]*\)$/)) {
			receiver = argument

			sub(/[[:space:]]*\.[[:space:]]*getBytes.*$/, "", receiver)

			if ((receiver == "") || ((receiver ~ /\)$/) && (receiver !~ /^[A-Z]/))) {
				return 1
			}

			if (receiver ~ /\)$/) {
				return 0
			}

			if (receiver ~ /^([A-Za-z0-9_$]+\.)*[A-Z][A-Za-z0-9_$]*[a-z][A-Za-z0-9_$]*$/) {
				return 0
			}

			type = getType(receiver)

			return (type == "") || (type == "String")
		}

		if (argument !~ /^[a-z_][A-Za-z0-9_$]*$/) {
			return 0
		}

		initializer = ""
		rest = substr(all, 1, position)

		while (match(rest, "byte[[:space:]]*\\[\\][[:space:]]+" argument "[[:space:]]*=[^;]*;")) {
			initializer = substr(rest, RSTART, RLENGTH)
			rest = substr(rest, RSTART + RLENGTH)
		}

		if (initializer == "") {
			return 0
		}

		sub(/^[^=]*=/, "", initializer)
		sub(/;$/, "", initializer)

		return isStringBytes(initializer, position)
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

	BEGIN {
		size = split("InputSource#1 Jalopy.setInput#2 Json.createParser#1 Json.createReader#1 JsonProvider.createParser#1 JsonProvider.createReader#1 PortletResponseUtil.write#2 PropertiesUtil.load#2 SAXReader.read#1 SAXReader.read#2 SAXReaderUtil.read#1 SAXReaderUtil.read#2 StreamSource#1 StreamSource#2 UnsecureSAXReaderUtil.read#1 UnsecureSAXReaderUtil.read#2 WorkflowModelParser.parse#1 WorkflowModelParser.parse#2", list, " ")

		for (i = 1; i <= size; i++) {
			consumers[list[i]] = 1
		}
	}

	{
		all = all removeCommentsAndLiterals($0) "\n"
	}

	END {
		p = 0
		rest = all

		while (match(rest, /new[[:space:]]+([A-Za-z0-9_$]+\.)*(Unsync)?ByteArrayInputStream[[:space:]]*\(/)) {
			start = p + RSTART
			p += RSTART + RLENGTH - 1
			rest = substr(rest, RSTART + RLENGTH)

			if (substr(all, start - 1, 1) ~ /[A-Za-z0-9_$.]/) {
				continue
			}

			closing = getClosingIndex(p)

			if ((closing == 0) || !isStringBytes(substr(all, p + 1, closing - p - 1), start)) {
				continue
			}

			consumer = getConsumer(closing, start)

			if (consumer != "") {
				print FILENAME ":" getRow(start) ": wraps the bytes of a String in an InputStream for " consumer ", which also takes a Reader or a String"
			}
		}
	}
'

FINDINGS=$(
	bash "${SKILL_DIR}/select_paths.sh" "${MERGE_BASE}" "${VALIDATION_FILE}" | while IFS= read -r FILE
	do
		[[ -f ${FILE} ]] || continue

		command grep --fixed-strings --quiet 'ByteArrayInputStream' "${FILE}" || continue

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

When `${FINDINGS}` is empty, the branch wraps no `String` bytes for a consumer that takes a `Reader` or a `String`, so the validation passes.

Otherwise, read the code each line names. A line is not a finding when the receiver of `getBytes` is not a `String` after all, such as a field of another class that the file does not declare, or when the stream reaches the listed call only as a value that call does not read as the document, such as a second argument. Every other line is a finding, and the validation fails. Report the message below to the developer with one row for each finding and return it as the failure note.

```markdown
**A String is encoded to bytes only to be decoded again.** Pass the `String` through `UnsyncStringReader` or the `String` overload of the consumer instead of wrapping its bytes in a `ByteArrayInputStream` or `UnsyncByteArrayInputStream`. For additional questions, use #t-core-infrastructure on Slack.

| File | Line | Call | Fix |
| --- | --- | --- | --- |
| <file> | <line> | <call> | <pass the String through UnsyncStringReader, or call the String overload> |
```

## Time Estimate

~1-5 sec for the command (static, no build), plus reading each line it prints.