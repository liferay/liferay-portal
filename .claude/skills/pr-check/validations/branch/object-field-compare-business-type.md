# Object Field Compare Business Type

Flags a business type comparison that the branch adds on a `com.liferay.object.model.ObjectField` in one of four shapes: `Objects.equals(objectField.getBusinessType(), X)`, `StringUtil.equals(objectField.getBusinessType(), X)`, `X.equals(objectField.getBusinessType())` with `X` a constant or a string literal, and `objectField.getBusinessType().equals(X)`. The first two shapes also match with their arguments swapped. `ObjectField.compareBusinessType(String)` returns `Objects.equals(getBusinessType(), businessType)`, so `objectField.compareBusinessType(X)` says the same in one call, and a `!` in front of the comparison stays in front of it.

## Source Formatter Candidate

This validation stands in for a Source Formatter check. Source Formatter catches the same code at format time and in CI without a pr-check run, so the check is the intended home of this rule, and this validation is the guard until it lands. When the check lands in `modules/util/source-formatter`, delete this file and its entry in `SKILL.md`.

- Check: `JavaObjectFieldCompareBusinessTypeCheck`
- Source Formatter pull request: https://github.com/ling-alan-huang/liferay-portal/pull/4465
- Ticket: LPD-122023

## Match

`\.java$ &! ^modules/third-party/`

## Command

This check is static and needs no build. It reads each changed Java file that the branch keeps and that calls `getBusinessType`, and finds the four shapes above, also when Source Formatter wraps the call as `getBusinessType(` with its `)` on the next line. `X` is a string literal or a name with optional dots, never a method call, so the rewrite keeps the order of evaluation. `Objects` must be imported from `java.util` and `StringUtil` from `com.liferay.portal.kernel.util`.

The receiver is a plain variable name that must be declared as the model `ObjectField`, imported from `com.liferay.object.model` or written fully qualified. The command reads the member that holds the call, which starts at the nearest line above it that Source Formatter indents with one tab, and the fields of the top level class:

- Every declaration of the name in the member is of the model type, without type arguments or array brackets.
- A field of the top level class with the name must be of the model type, and then no declaration in the member needs to come before the call. Without such a field, a declaration in the member must come before the call.
- A lambda parameter without a type that has the name and whose body holds the call leaves the type unknown, so the call is not reported. Such a parameter elsewhere in the member does not count.

That keeps out the REST DTO `com.liferay.object.admin.rest.dto.v1_0.ObjectField`, whose `getBusinessType()` returns an enum; `ObjectFieldModel`, which has no `compareBusinessType`; and `ObjectFieldImpl`, which implements `compareBusinessType` with its own `getBusinessType()`.

A comparison is reported at the line where it starts, and only when the branch adds one of its lines, so a branch that leaves an existing comparison alone does not fail on it. The check uses `command grep` so each file is searched by the system grep rather than the shell's `grep` wrapper, which some environments route to another tool with its own defaults. Each finding prints as `<path>:<line>: <shape>: <receiver>`, where `<shape>` is `Objects.equals`, `StringUtil.equals`, `X.equals`, or `getBusinessType().equals`.

```bash
SCAN='
	function argument_end(offset, character, next_offset) {
		character = substr(text, offset, 1)

		if (character == "\"") {
			for (offset++; offset <= text_length; offset++) {
				character = substr(text, offset, 1)

				if (character == "\\") {
					offset++
				}
				else if (character == "\n") {
					return 0
				}
				else if (character == "\"") {
					return offset
				}
			}

			return 0
		}

		if (!is_word_character(character)) {
			return 0
		}

		while (1) {
			while (is_word_character(substr(text, offset + 1, 1))) {
				offset++
			}

			next_offset = skip_space_forward(offset + 1)

			if (substr(text, next_offset, 1) != ".") {
				return offset
			}

			next_offset = skip_space_forward(next_offset + 1)

			if (!is_word_character(substr(text, next_offset, 1))) {
				return offset
			}

			offset = next_offset
		}
	}

	function argument_start(offset, character, previous_offset) {
		character = substr(text, offset, 1)

		if (character == "\"") {
			for (offset--; offset >= 1; offset--) {
				character = substr(text, offset, 1)

				if (character == "\n") {
					return 0
				}

				if ((character == "\"") && (substr(text, offset - 1, 1) != "\\")) {
					return offset
				}
			}

			return 0
		}

		if (!is_word_character(character)) {
			return 0
		}

		while (1) {
			while ((offset > 1) && is_word_character(substr(text, offset - 1, 1))) {
				offset--
			}

			previous_offset = skip_space_backward(offset - 1)

			if (substr(text, previous_offset, 1) != ".") {
				return offset
			}

			previous_offset = skip_space_backward(previous_offset - 1)

			if (!is_word_character(substr(text, previous_offset, 1))) {
				return offset
			}

			offset = previous_offset
		}
	}

	function check(offset, after, before, character, class_name, end, end_line, line, receiver, receiver_start, shape, start, start_line, x, y) {
		receiver_start = offset

		while ((receiver_start > 1) && is_word_character(substr(text, receiver_start - 1, 1))) {
			receiver_start--
		}

		if ((receiver_start == offset) || (substr(text, receiver_start - 1, 1) == ".")) {
			return
		}

		after = skip_space_forward(offset + length(".getBusinessType("))

		if (substr(text, after, 1) != ")") {
			return
		}

		after++
		receiver = substr(text, receiver_start, offset - receiver_start)
		start = 0
		x = skip_space_forward(after)

		if (substr(text, x, 8) == ".equals(") {
			x = argument_end(skip_space_forward(x + 8))

			if (x > 0) {
				end = skip_space_forward(x + 1)

				if (substr(text, end, 1) == ")") {
					shape = "getBusinessType().equals"
					start = receiver_start
				}
			}
		}
		else {
			before = skip_space_backward(receiver_start - 1)
			character = substr(text, before, 1)

			if (character == "(") {
				class_name = equals_class_name(before)

				if (class_name != "") {
					x = skip_space_forward(after)

					if (substr(text, x, 1) == ",") {
						y = argument_end(skip_space_forward(x + 1))

						if (y > 0) {
							end = skip_space_forward(y + 1)

							if (substr(text, end, 1) == ")") {
								shape = class_name ".equals"
								start = before - length(class_name ".equals")
							}
						}
					}
				}
				else if (substr(text, before - 7, 7) == ".equals") {
					y = before - 8
					x = argument_start(y)

					if ((x > 0) && !is_word_character(substr(text, x - 1, 1)) && (substr(text, x - 1, 1) != ".") && ((substr(text, x, 1) == "\"") || is_constant(y))) {
						end = skip_space_forward(after)

						if (substr(text, end, 1) == ")") {
							shape = "X.equals"
							start = x
						}
					}
				}
			}
			else if (character == ",") {
				x = argument_start(skip_space_backward(before - 1))

				if (x > 0) {
					y = skip_space_backward(x - 1)

					if (substr(text, y, 1) == "(") {
						class_name = equals_class_name(y)

						if (class_name != "") {
							end = skip_space_forward(after)

							if (substr(text, end, 1) == ")") {
								shape = class_name ".equals"
								start = y - length(class_name ".equals")
							}
						}
					}
				}
			}
		}

		if ((start == 0) || ((shape == "Objects.equals") && !objects_imported) || ((shape == "StringUtil.equals") && !string_util_imported)) {
			return
		}

		start_line = line_number(start)

		if (!is_object_field(receiver, start, start_line)) {
			return
		}

		end_line = line_number(end)

		for (line = start_line; line <= end_line; line++) {
			if (line in added_lines) {
				print path ":" start_line ": " shape ": " receiver

				return
			}
		}
	}

	function declaration_kind(offset, character, end, start, type_name) {
		end = skip_space_backward(offset - 1)

		if (end == (offset - 1)) {
			return ""
		}

		character = substr(text, end, 1)

		if (character == ">") {
			if (substr(text, end - 1, 1) ~ /^[]A-Za-z0-9_$>?]$/) {
				return "other"
			}

			return ""
		}

		if ((character == "]") || (substr(text, end - 2, 3) == "...")) {
			return "other"
		}

		if (!is_word_character(character)) {
			return ""
		}

		start = end

		while ((start > 1) && (substr(text, start - 1, 1) ~ /^[A-Za-z0-9_$.]$/)) {
			start--
		}

		if (substr(text, start - 1, 1) == "@") {
			return ""
		}

		type_name = substr(text, start, end - start + 1)

		if (type_name ~ /^(assert|case|do|else|return|throw|yield)$/) {
			return ""
		}

		if ((type_name == "com.liferay.object.model.ObjectField") || ((type_name == "ObjectField") && object_field_imported)) {
			return "model"
		}

		return "other"
	}

	function equals_class_name(offset, character) {
		if (substr(text, offset - 14, 14) == "Objects.equals") {
			character = substr(text, offset - 15, 1)

			if (!is_word_character(character) && (character != ".")) {
				return "Objects"
			}
		}

		if (substr(text, offset - 17, 17) == "StringUtil.equals") {
			character = substr(text, offset - 18, 1)

			if (!is_word_character(character) && (character != ".")) {
				return "StringUtil"
			}
		}

		return ""
	}

	function field_kind(name, kind, line, offset) {
		for (line = 1; line <= line_count; line++) {
			if (lines[line] !~ /^\t[^\t]/) {
				continue
			}

			offset = next_word(name, line_starts[line], line_starts[line] + length(lines[line]) - 1)

			if (offset == 0) {
				continue
			}

			if (substr(lines[line], offset - line_starts[line] + 1 + length(name)) !~ /^[[:space:]]*(;|=([^=]|$))/) {
				continue
			}

			kind = declaration_kind(offset)

			if (kind != "") {
				return kind
			}
		}

		return ""
	}

	function is_constant(offset, start) {
		start = offset

		while ((start > 1) && is_word_character(substr(text, start - 1, 1))) {
			start--
		}

		return substr(text, start, offset - start + 1) ~ /^_?[A-Z][A-Z0-9_]*$/
	}

	function is_object_field(name, site, site_line, end_line, field, kind, model_before, offset, region_end, region_start, start_line) {
		start_line = site_line

		while ((start_line > 1) && (lines[start_line] !~ /^\t[^\t]/)) {
			start_line--
		}

		end_line = site_line + 1

		while ((end_line <= line_count) && (lines[end_line] !~ /^\t[^\t]/)) {
			end_line++
		}

		if ((end_line <= line_count) && (lines[end_line] != "\t}")) {
			end_line--
		}

		region_start = line_starts[start_line]
		region_end = (end_line < line_count) ? (line_starts[end_line + 1] - 1) : text_length
		model_before = 0

		for (offset = next_word(name, region_start, region_end); offset > 0; offset = next_word(name, offset + 1, region_end)) {
			if (lambda_contains(name, offset, site)) {
				return 0
			}

			kind = declaration_kind(offset)

			if (kind == "other") {
				return 0
			}

			if ((kind == "model") && (offset < site)) {
				model_before = 1
			}
		}

		field = field_kind(name)

		if (field != "") {
			return field == "model"
		}

		return model_before
	}

	function is_word_character(character) {
		return character ~ /^[A-Za-z0-9_$]$/
	}

	function lambda_contains(name, offset, site, arrow, character, start, x) {
		arrow = skip_space_forward(offset + length(name))

		if (substr(text, arrow, 2) == "->") {
			if (substr(text, offset - 1, 1) == ".") {
				return 0
			}

			return (offset < site) && (site < lambda_end(arrow + 2))
		}

		x = offset + length(name)

		while (1) {
			x = skip_space_forward(x)
			character = substr(text, x, 1)

			if (character == ")") {
				break
			}

			if (character != ",") {
				return 0
			}

			x = skip_space_forward(x + 1)

			if (!is_word_character(substr(text, x, 1))) {
				return 0
			}

			while (is_word_character(substr(text, x, 1))) {
				x++
			}
		}

		arrow = skip_space_forward(x + 1)

		if (substr(text, arrow, 2) != "->") {
			return 0
		}

		start = skip_space_backward(offset - 1)

		while (1) {
			character = substr(text, start, 1)

			if (character == "(") {
				break
			}

			if (character != ",") {
				return 0
			}

			start = skip_space_backward(start - 1)

			if (!is_word_character(substr(text, start, 1))) {
				return 0
			}

			while ((start > 1) && is_word_character(substr(text, start - 1, 1))) {
				start--
			}

			start = skip_space_backward(start - 1)
		}

		return (start < site) && (site < lambda_end(arrow + 2))
	}

	function lambda_end(offset, character, level) {
		level = 0

		while (offset <= text_length) {
			character = substr(text, offset, 1)

			if ((character == "\"") || (character == "\047")) {
				offset = quote_end(offset, character)
			}
			else if ((character == "(") || (character == "[") || (character == "{")) {
				level++
			}
			else if ((character == ")") || (character == "]") || (character == "}")) {
				if (level == 0) {
					return offset
				}

				level--
			}
			else if (((character == ",") || (character == ";")) && (level == 0)) {
				return offset
			}

			offset++
		}

		return text_length + 1
	}

	function line_number(offset, high, low, middle) {
		low = 1
		high = line_count

		while (low < high) {
			middle = int((low + high + 1) / 2)

			if (line_starts[middle] <= offset) {
				low = middle
			}
			else {
				high = middle - 1
			}
		}

		return low
	}

	function next_word(name, from, to, index_offset, offset) {
		while (from <= to) {
			index_offset = index(substr(text, from, to - from + 1), name)

			if (index_offset == 0) {
				return 0
			}

			offset = from + index_offset - 1

			if (!is_word_character(substr(text, offset - 1, 1)) && !is_word_character(substr(text, offset + length(name), 1))) {
				return offset
			}

			from = offset + 1
		}

		return 0
	}

	function quote_end(offset, quote, character) {
		for (offset++; offset <= text_length; offset++) {
			character = substr(text, offset, 1)

			if (character == "\\") {
				offset++
			}
			else if ((character == quote) || (character == "\n")) {
				return offset
			}
		}

		return offset
	}

	function skip_space_backward(offset) {
		while ((offset >= 1) && (substr(text, offset, 1) ~ /^[[:space:]]$/)) {
			offset--
		}

		return offset
	}

	function skip_space_forward(offset) {
		while ((offset <= text_length) && (substr(text, offset, 1) ~ /^[[:space:]]$/)) {
			offset++
		}

		return offset
	}

	FNR == 1 {
		file_number++
	}

	file_number == 1 {
		added_lines[$0] = 1

		next
	}

	{
		line_count = FNR
		lines[FNR] = $0
		line_starts[FNR] = text_length + 1
		text = text $0 "\n"
		text_length += length($0) + 1

		if ($0 == "import com.liferay.object.model.ObjectField;") {
			object_field_imported = 1
		}
		else if ($0 == "import com.liferay.portal.kernel.util.StringUtil;") {
			string_util_imported = 1
		}
		else if ($0 == "import java.util.Objects;") {
			objects_imported = 1
		}
	}

	END {
		position = 1

		while ((index_offset = index(substr(text, position), ".getBusinessType(")) > 0) {
			offset = position + index_offset - 1
			position = offset + 1

			check(offset)
		}
	}
'

FINDINGS=$(
	bash "${SKILL_DIR}/select_paths.sh" "${MERGE_BASE}" "${VALIDATION_FILE}" | while IFS= read -r FILE
	do
		[[ -f ${FILE} ]] || continue

		command grep --fixed-strings --quiet --regexp='.getBusinessType(' "${FILE}" || continue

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

		[[ -n ${ADDED} ]] || continue

		awk -v path="${FILE}" "${SCAN}" - "${FILE}" <<< "${ADDED}"
	done
)

printf '%s' "${FINDINGS}"
```

**Judge this from `${FINDINGS}` and never from the exit status**, which carries no verdict in either direction. The loop's status is whatever its last iteration happened to leave behind, so it reports on the diff's last file rather than on the diff.

Run the loop from `${REPO_ROOT}`. The changed paths are relative to the repository root, so from any directory below it, every file test fails and the check passes without scanning anything.

Use `while read` rather than a `for` over an unquoted substitution, so a path holding whitespace stays one file rather than splitting into several.

The added line numbers go to `awk` on its standard input, not through `-v`, because some `awk` builds overflow on a `-v` value as long as the line list of a large new file.

When `${FINDINGS}` is empty, the branch adds no business type comparison that `compareBusinessType` replaces, so the validation passes.

Otherwise, every line is a finding, since the command already confirmed the shape, the imports, and the receiver type. The validation fails. Report the message below to the developer with one row for each finding, giving the path and the line as the finding prints them, and return it as the failure note.

```markdown
**An object field's business type is compared with `equals`.** `ObjectField.compareBusinessType(String)` returns `Objects.equals(getBusinessType(), businessType)`, so call `objectField.compareBusinessType(X)` instead, and keep any `!` in front of it. For additional questions, use #t-core-infrastructure on Slack.

| File | Line | Shape | Receiver |
| --- | --- | --- | --- |
| <file> | <line> | <shape> | <receiver> |
```

## Time Estimate

~10-30 sec (static, no build).