# Useless Volatile

Flags a `volatile` that the branch adds to a private instance field of an OSGi Declarative Services `@Component` class when the field is written only while the component activates. SCR publishes the activated instance safely to every thread that obtains the component, so a field assigned only in its initializer, a constructor, or an `@Activate` method needs no `volatile`, and the modifier does nothing but add a memory barrier to every read. A field that a `@Modified` method assigns is the opposite case: it changes while other threads use the component, so it needs `volatile`, and Source Formatter's `JavaVariableTypeCheck` adds the modifier there and keeps it.

## Source Formatter Candidate

This validation stands in for a Source Formatter check. Source Formatter catches the same code at format time and in CI without a pr-check run, so the check is the intended home of this rule, and this validation is the guard until it lands. When the check lands in `modules/util/source-formatter`, delete this file and its entry in `SKILL.md`.

- Check: `JavaVariableTypeCheck`
- Source Formatter pull request: <not sent>
- Ticket: <none>

## Match

`\.java$`

## Command

This check is static and needs no build. It walks each changed Java file, skips generated files and files without a class level `@Component` annotation, and prints each line the branch adds that declares a `volatile` field without `static` or `final`. The pattern allows exactly one whitespace character before `private`, so it matches only the fields of the top level class, which Source Formatter indents with one tab, and skips the fields of nested classes. A field whose declaration the branch leaves alone can still turn useless when the branch deletes the last assignment outside activation, so for a file whose diff removes a `@Modified` line, it also prints every such `volatile` field of the file. It uses `command grep` so each file is searched by the system grep rather than the shell's `grep` wrapper, which some environments route to another tool with its own defaults.

A generated file carries the `@generated` Javadoc marker that Service Builder and the other code generators stamp on every file they produce. The scan matches it case insensitively, so the `@Generated` annotation on REST Builder output is covered too, and any file carrying it is excluded before the scan.

```bash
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

		command grep --extended-regexp --quiet --regexp='^@Component([(]|$)' "${FILE}" || continue

		DIFF=$(git diff --unified=0 "${MERGE_BASE}...HEAD" -- "${FILE}")

		ADDED=$(
			awk '
				/^@@/ {
					size = split(substr($3, 2), range, ",")

					count = (size > 1) ? range[2] : 1

					for (i = 0; i < count; i++) {
						print range[1] + i
					}
				}
			' <<< "${DIFF}"
		)

		MODIFIED_REMOVED=false

		if command grep --extended-regexp --quiet --regexp='^-[[:space:]]*@Modified([(]|$)' <<< "${DIFF}"
		then
			MODIFIED_REMOVED=true
		fi

		command grep \
			--extended-regexp \
			--line-number \
			--regexp='^[[:space:]]private[[:space:]]+([a-z]+[[:space:]]+)*volatile[[:space:]]' \
			"${FILE}" \
			| command grep --extended-regexp --invert-match --regexp='[[:space:]](final|static)[[:space:]]' \
			| while IFS=: read -r LINE TEXT
			do
				if [[ ${MODIFIED_REMOVED} == true ]] || command grep --fixed-strings --line-regexp --quiet "${LINE}" <<< "${ADDED}"
				then
					echo "${FILE}:${LINE}:${TEXT}"
				fi
			done
	done
)

printf '%s' "${FINDINGS}"
```

**Judge this from `${FINDINGS}` and never from the exit status**, which carries no verdict in either direction. The loop's status is whatever its last iteration happened to leave behind.

Run the loop from `${REPO_ROOT}`. The changed paths are relative to the repository root, so from any directory below it, every file test fails and the check passes without scanning anything.

When `${FINDINGS}` is empty, the branch adds no `volatile` field to a component, so the validation passes.

Otherwise, each printed line is a candidate, not a finding. The field name may sit on the next line when the declaration wraps. Read the whole top level class and find every assignment to the field: `<field> =`, `this.<field> =`, a compound assignment such as `+=`, and `++` or `--`, but not a comparison such as `==`. A candidate is a finding when the field is declared directly in the top level `@Component` class, carries no annotation, and every assignment is in one of these places:

- The field's own initializer.
- A constructor of the class.
- A method annotated `@Activate` and not `@Modified`, which no other method calls and no method reference names.
- A private method without annotations that only the methods in this list call directly, never through a method reference.

An assignment in one of those places still disqualifies the field when it sits inside a lambda or an anonymous class, since that code can run on another thread after activation, such as a service tracker customizer or a task handed to an executor.

Everything else is not a finding. In particular, the field keeps its `volatile` when any assignment is in a `@Modified` method, including an `@Activate @Modified` method and an `@Activate` method that a `@Modified` method calls, since Source Formatter's `JavaVariableTypeCheck` adds `volatile` there and requires it. It also keeps it when an assignment is in a `@Deactivate` method, a reference bind, unbind, or updated method, a nested class, or any other method, when the field is a dynamic `@Reference` or carries any other annotation, and when an integration test reads or writes the field through reflection on the running component (`git grep -n '"<field>"'`). A unit test that reflects on an instance it created itself runs on one thread and does not need the modifier.

Report every finding as a FAIL and return the block below as the failure note.

```markdown
**A component field is written only during activation but is declared `volatile`.** SCR publishes the activated instance safely to every thread that obtains the component, so the field needs no `volatile`. Remove the modifier. Keep it only when a `@Modified` method, a `@Deactivate` method, a bind method, or code that runs after activation assigns the field.

| File | Line | Field | Assigned In |
| --- | --- | --- | --- |
| <file> | <line> | <field> | <methods> |
```

## Time Estimate

~10-30 sec (static, no build).