# Log Reference

Flags a `getLog()` override and its `Log` field that the branch adds to a subclass. The subclass's base class already finds the log of the subclass by its class. Such a base class returns `LogFactoryUtil.getLog(getClass())`, so a subclass that overrides `getLog()` only to return a `private static final Log` field initialized with `LogFactoryUtil.getLog(<its own class>.class)` repeats what the base class already does. Drop the override, and drop the field when nothing else uses it.

The base classes are listed in `BASE_CLASS_NAMES` in the command below:

- `com.liferay.portal.kernel.servlet.BaseFilter`
- `com.liferay.portal.kernel.servlet.taglib.BaseJSPDynamicInclude`

## Source Formatter Candidate

This validation stands in for a Source Formatter check. Source Formatter catches the same code at format time and in CI without a pr-check run, so the check is the intended home of this rule, and this validation is the guard until it lands. When the check lands in `modules/util/source-formatter`, delete this file and its entry in `SKILL.md`.

- Check: `JavaLogReferenceCheck`
- Source Formatter pull request: https://github.com/ling-alan-huang/liferay-portal/pull/4475
- Ticket: LPD-122939

## Match

`\.java$ &! ^(modules/third-party|workspaces)/`

## Command

This check is static and needs no build. It walks each changed Java file that the branch keeps and that names `Log getLog()`, and reads the top level class of the file, which Source Formatter indents with one tab. It pairs two shapes by the name of the field:

- `override`: an `@Override` method `protected Log getLog()` whose body is only `return <field>;`.
- `field`: a field `private static final Log <field> = LogFactoryUtil.getLog(<name>.class);`, on one line or across two lines.

A pair is considered only when `<name>` is the name of the file's own class and the class extends one of the base classes in `BASE_CLASS_NAMES`, directly or through other classes. The command follows the `extends` clause through the import, the same package, or the class's own fully qualified name, and finds each class in between by its path in the repository. The override is reported for every such pair. The field is reported too when its name appears exactly twice in the file (its declaration and the `return`), since nothing else then uses it. Each shape is reported at the line where it starts, and only when the branch adds that line, so a branch that leaves an existing override alone does not fail on it. Code under `workspaces` is not matched, because it compiles against released versions of the base classes.

The check uses `command grep` so each file is searched by the system grep rather than the shell's `grep` wrapper, which some environments route to another tool with its own defaults. Each finding prints as `<path>:<line>: <shape>: <field>`.

```bash
BASE_CLASS_NAMES='
com.liferay.portal.kernel.servlet.BaseFilter
com.liferay.portal.kernel.servlet.taglib.BaseJSPDynamicInclude
'

SCAN='
	{
		lines[NR] = $0
	}

	END {
		for (i = 1; i <= NR; i++) {
			if ((lines[i] == "\tprotected Log getLog() {") && (lines[i - 1] == "\t@Override") && (lines[i + 1] ~ /^\t\treturn [[:alnum:]_]+;$/) && (lines[i + 2] == "\t}")) {
				field = lines[i + 1]

				sub(/^\t\treturn /, "", field)
				sub(/;$/, "", field)

				print (i - 1) "\toverride\t" field "\t"
			}

			if (lines[i] !~ /^\tprivate static final Log [[:alnum:]_]+ = LogFactoryUtil\.getLog\(/) {
				continue
			}

			block = lines[i]

			if (block !~ /\);$/) {
				block = block lines[i + 1]
			}

			gsub(/[[:space:]]/, "", block)

			if (block !~ /^privatestaticfinalLog[[:alnum:]_]+=LogFactoryUtil\.getLog\([[:alnum:]_]+\.class\);$/) {
				continue
			}

			field = block

			sub(/^privatestaticfinalLog/, "", field)
			sub(/=.*$/, "", field)

			name = block

			sub(/^.*\.getLog\(/, "", name)
			sub(/\.class\);$/, "", name)

			print i "\tfield\t" field "\t" name
		}
	}
'

function _derives_from_base_class {
	local depth=${2}
	local file=${1}

	if [ ${depth} -gt 10 ]
	then
		return 1
	fi

	local class_name

	class_name=$(basename "${file}" .java)

	local extended_class_name

	extended_class_name=$(
		tr '\n' ' ' < "${file}" \
			| command grep \
				--extended-regexp \
				--only-matching \
				--regexp="[[:space:]]class[[:space:]]+${class_name}[[:space:]]*(<[^>{]*>)?[[:space:]]+extends[[:space:]]+[[:alnum:]_.]+" \
			| head --lines=1 \
			| sed -e 's/.*extends[[:space:]]*//'
	)

	if [[ -z ${extended_class_name} ]]
	then
		return 1
	fi

	local full_class_name=${extended_class_name}

	if [[ ${extended_class_name} != *.* ]]
	then
		full_class_name=$(sed -e "s/^import \([[:alnum:]_.]*\.${extended_class_name}\);$/\1/p" -n "${file}" | head --lines=1)

		if [[ -z ${full_class_name} ]]
		then
			full_class_name="$(sed -e 's/^package \([[:alnum:]_.]*\);$/\1/p' -n "${file}" | head --lines=1).${extended_class_name}"
		fi
	fi

	if command grep --fixed-strings --line-regexp --quiet "${full_class_name}" <<< "${BASE_CLASS_NAMES}"
	then
		return 0
	fi

	if [[ ${full_class_name} != com.liferay.* ]]
	then
		return 1
	fi

	local extended_file

	extended_file=$(git ls-files -- "*/${full_class_name//.//}.java" | command grep --invert-match --regexp='^workspaces/' | head --lines=1)

	if [[ -z ${extended_file} ]]
	then
		return 1
	fi

	_derives_from_base_class "${extended_file}" $((depth + 1))
}

FINDINGS=$(
	bash "${SKILL_DIR}/select_paths.sh" "${MERGE_BASE}" "${VALIDATION_FILE}" | while IFS= read -r FILE
	do
		[[ -f ${FILE} ]] || continue

		command grep --fixed-strings --quiet --regexp='Log getLog()' "${FILE}" || continue

		SHAPES=$(awk "${SCAN}" "${FILE}")

		[[ ! -z ${SHAPES} ]] || continue

		_derives_from_base_class "${FILE}" 0 || continue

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

		CLASS_NAME=$(basename "${FILE}" .java)

		while IFS=$'\t' read -r LINE SHAPE FIELD NAME
		do
			[[ ${SHAPE} == override ]] || continue

			DECLARATION=$(awk -F '\t' -v field="${FIELD}" '($2 == "field") && ($3 == field) {print $1 "\t" $4}' <<< "${SHAPES}" | head --lines=1)

			[[ ! -z ${DECLARATION} ]] || continue

			[[ ${DECLARATION#*$'\t'} == "${CLASS_NAME}" ]] || continue

			PAIRS="${LINE}"$'\t'override

			if [ $(command grep --only-matching --regexp="${FIELD}" --word-regexp "${FILE}" | wc -l) -eq 2 ]
			then
				PAIRS="${PAIRS}"$'\n'"${DECLARATION%%$'\t'*}"$'\t'field
			fi

			while IFS= read -r PAIR
			do
				if command grep --fixed-strings --line-regexp --quiet "${PAIR%%$'\t'*}" <<< "${ADDED}"
				then
					echo "${FILE}:${PAIR%%$'\t'*}: ${PAIR#*$'\t'}: ${FIELD}"
				fi
			done <<< "${PAIRS}"
		done <<< "${SHAPES}"
	done
)

printf '%s' "${FINDINGS}"
```

**Judge this from `${FINDINGS}` and never from the exit status**, which carries no verdict in either direction. The loop's status is whatever its last iteration happened to leave behind, so it reports on the diff's last file rather than on the diff.

Run the loop from `${REPO_ROOT}`. The changed paths are relative to the repository root, so from any directory below it, every file test fails and the check passes without scanning anything.

Use `while read` rather than a `for` over an unquoted substitution, so a path holding whitespace stays one file rather than splitting into several.

When `${FINDINGS}` is empty, the branch adds no redundant log override, so the validation passes.

Otherwise, every line is a finding, since the command already confirmed the base class, the class the field logs, and, for a field, that nothing else uses it. The validation fails. Report the message below to the developer with one row for each finding, giving the path and the line as the finding prints them, and return it as the failure note.

```markdown
**A class returns its own log that its base class already finds.** The base class returns `LogFactoryUtil.getLog(getClass())`, so remove the `getLog()` override, and remove the `Log` field when nothing else uses it.

| File | Line | Shape |
| --- | --- | --- |
| <file> | <line> | <override or field> |
```

## Time Estimate

~10-30 sec (static, no build).