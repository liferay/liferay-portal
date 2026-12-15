# Servlet Context Reference

Flags a `getServletContext()` override and its `ServletContext` field that the branch adds to a subclass. The subclass's base class already finds the servlet context of the subclass's own bundle. Such a base class looks up the servlet context registered under the `Bundle-SymbolicName` of the bundle that holds the subclass, so a subclass that overrides `getServletContext()` only to return a field bound with `@Reference(target = "(osgi.web.symbolicname=<its own Bundle-SymbolicName>)")` repeats what the base class already does. Drop the override and the field.

The base classes are listed in `BASE_CLASS_NAMES` in the command below:

- `com.liferay.frontend.taglib.form.navigator.BaseJSPFormNavigatorEntry`
- `com.liferay.portal.kernel.servlet.taglib.BaseJSPDynamicInclude`

## Source Formatter Candidate

This validation stands in for a Source Formatter check. Source Formatter catches the same code at format time and in CI without a pr-check run, so the check is the intended home of this rule, and this validation is the guard until it lands. When the check lands in `modules/util/source-formatter`, delete this file and its entry in `SKILL.md`.

- Check: `JavaServletContextReferenceCheck`
- Source Formatter pull request: https://github.com/ling-alan-huang/liferay-portal/pull/4463, https://github.com/ling-alan-huang/liferay-portal/pull/4467
- Ticket: LPD-121825, LPD-122430

## Match

`\.java$ &! ^(modules/third-party|workspaces)/`

## Command

This check is static and needs no build. It walks each changed Java file that the branch keeps and that names `ServletContext getServletContext()`, and reads the top level class of the file, which Source Formatter indents with one tab. It pairs two shapes by the name of the field:

- `override`: an `@Override` method `getServletContext()`, public or protected, whose body is only `return <field>;`.
- `reference`: a field `private ServletContext <field>;` annotated with `@Reference(target = "(osgi.web.symbolicname=<name>)")`, with or without `unbind = "-"`, on one line or across lines.

A pair is reported only when `<name>` is the `Bundle-SymbolicName` of the nearest `bnd.bnd` above the file, the field name appears exactly twice in the file (its declaration and the `return`), and the class extends one of the base classes in `BASE_CLASS_NAMES`, directly or through other classes. The command follows the `extends` clause through the import, the same package, or the class's own fully qualified name, and finds each class in between by its path in the repository. Each shape is reported at the line where it starts, and only when the branch adds that line, so a branch that leaves an existing override alone does not fail on it. Code under `workspaces` is not matched, because it compiles against released versions of the base classes.

The check uses `command grep` so each file is searched by the system grep rather than the shell's `grep` wrapper, which some environments route to another tool with its own defaults. Each finding prints as `<path>:<line>: <shape>: <field>`.

```bash
BASE_CLASS_NAMES='
com.liferay.frontend.taglib.form.navigator.BaseJSPFormNavigatorEntry
com.liferay.portal.kernel.servlet.taglib.BaseJSPDynamicInclude
'

SCAN='
	{
		lines[NR] = $0
	}

	END {
		for (i = 1; i <= NR; i++) {
			if ((lines[i] ~ /^\t(public|protected) ServletContext getServletContext\(\) \{$/) && (lines[i - 1] == "\t@Override") && (lines[i + 1] ~ /^\t\treturn [[:alnum:]_]+;$/) && (lines[i + 2] == "\t}")) {
				field = lines[i + 1]

				sub(/^\t\treturn /, "", field)
				sub(/;$/, "", field)

				print (i - 1) "\toverride\t" field "\t"
			}

			if (lines[i] !~ /^\t@Reference\(/) {
				continue
			}

			block = lines[i]

			for (j = i + 1; (j <= NR) && ((lines[j] ~ /^\t\t/) || (lines[j] == "\t)")); j++) {
				block = block lines[j]
			}

			if (lines[j] !~ /^\tprivate ServletContext [[:alnum:]_]+;$/) {
				continue
			}

			gsub(/[[:space:]]/, "", block)

			if (block !~ /^@Reference\(target="\(osgi\.web\.symbolicname=[^"()]+\)"(,unbind="-")?\)$/) {
				continue
			}

			name = block

			sub(/^@Reference\(target="\(osgi\.web\.symbolicname=/, "", name)
			sub(/\)".*$/, "", name)

			field = lines[j]

			sub(/^\tprivate ServletContext /, "", field)
			sub(/;$/, "", field)

			print i "\treference\t" field "\t" name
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

		command grep --fixed-strings --quiet --regexp='ServletContext getServletContext()' "${FILE}" || continue

		BND_DIR=$(dirname "${FILE}")

		while [[ ${BND_DIR} != . ]] && [[ ! -f ${BND_DIR}/bnd.bnd ]]
		do
			BND_DIR=$(dirname "${BND_DIR}")
		done

		[[ -f ${BND_DIR}/bnd.bnd ]] || continue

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

		BUNDLE_SYMBOLIC_NAME=$(sed -e 's/^Bundle-SymbolicName:[[:space:]]*\([^[:space:]]*\).*$/\1/p' -n "${BND_DIR}/bnd.bnd" | head --lines=1)

		while IFS=$'\t' read -r LINE SHAPE FIELD NAME
		do
			[[ ${SHAPE} == override ]] || continue

			REFERENCE=$(awk -F '\t' -v field="${FIELD}" '($2 == "reference") && ($3 == field) {print $1 "\t" $4}' <<< "${SHAPES}" | head --lines=1)

			[[ ! -z ${REFERENCE} ]] || continue

			[[ ${REFERENCE#*$'\t'} == "${BUNDLE_SYMBOLIC_NAME}" ]] || continue

			[ $(command grep --only-matching --regexp="${FIELD}" --word-regexp "${FILE}" | wc -l) -eq 2 ] || continue

			for PAIR in "${LINE}"$'\t'override "${REFERENCE%%$'\t'*}"$'\t'reference
			do
				if command grep --fixed-strings --line-regexp --quiet "${PAIR%%$'\t'*}" <<< "${ADDED}"
				then
					echo "${FILE}:${PAIR%%$'\t'*}: ${PAIR#*$'\t'}: ${FIELD}"
				fi
			done
		done <<< "${SHAPES}"
	done
)

printf '%s' "${FINDINGS}"
```

**Judge this from `${FINDINGS}` and never from the exit status**, which carries no verdict in either direction. The loop's status is whatever its last iteration happened to leave behind, so it reports on the diff's last file rather than on the diff.

Run the loop from `${REPO_ROOT}`. The changed paths are relative to the repository root, so from any directory below it, every file test fails and the check passes without scanning anything.

Use `while read` rather than a `for` over an unquoted substitution, so a path holding whitespace stays one file rather than splitting into several.

When `${FINDINGS}` is empty, the branch adds no redundant servlet context reference, so the validation passes.

Otherwise, every line is a finding, since the command already confirmed the base class, the bundle, and that nothing else uses the field. The validation fails. Report the message below to the developer with one row for each finding, giving the path and the line as the finding prints them, and return it as the failure note.

```markdown
**A class references its own bundle's servlet context that its base class already finds.** The base class looks up the servlet context registered under the `Bundle-SymbolicName` of the bundle that holds the class, so remove the `getServletContext()` override and the `@Reference(target = "(osgi.web.symbolicname=...)")` `ServletContext` field.

| File | Line | Shape |
| --- | --- | --- |
| <file> | <line> | <override or reference> |
```

## Time Estimate

~10-30 sec (static, no build).