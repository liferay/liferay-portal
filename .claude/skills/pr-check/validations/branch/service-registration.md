# Service Registration

Catches registration defects that compile cleanly and surface only on a deployed portal. Add a scan here only when a wrong registration is provable from the tree alone, with no build and no false positives to dismiss.

## Match

`\.java$`

## Command

This check is static and needs no build. It runs from `${REPO_ROOT}`, since `git grep` searches from the current directory down, and from anywhere else the sweep silently narrows to a subtree. It runs two scans over the changed Java files.

**Unsatisfied Reference.** `@Component(service = {})` registers under no service type, so an `@Reference` whose field type is such a class can never be satisfied and the referencing component never activates. The scan collects the changed files that declare `@Component` with `service = {}`, and the classes of that kind that a field the diff adds, declared `<Type> _<name>;` on one line or wrapped, refers to. For each, it lists every `@Reference` in the build root of the class and keeps those on a field declared with exactly that type. A workspace compiles against released artifacts rather than this source, so a class from the rest of the repository cannot be referenced from a workspace, and a class from a workspace can be referenced only inside that workspace.

**Redeclared Interface.** REST Builder generates `Base<Tag>ResourceImpl` with the interfaces the resource needs and scaffolds `<Tag>ResourceImpl` to extend it. Redeclaring one of them on the subclass changes how the service is registered. For each changed `*ResourceImpl.java` under a `resource/v<major>_<minor>` package, other than a `Base` class or a file carrying `@generated`, the scan compares the raw type names of its `implements` clause with those of `Base<ClassName>.java` in the same directory.

```bash
function _get_interfaces {
	sed -e '/^public .*class /,/{/p' -n "${1}" \
		| tr '\n' ' ' \
		| sed -E \
			-e 's/\{.*//' \
			-e '/[[:space:]]implements[[:space:]]/!d' \
			-e 's/.*[[:space:]]implements[[:space:]]//' \
			-e ':a' \
			-e 's/<[^<>]*>//' \
			-e 'ta' \
		| tr ',' '\n' \
		| tr -d '[:blank:]' \
		| command grep .
}

REFERENCES='
	BEGIN {
		RS = ";"
	}

	/@Reference/ && ($(NF - 1) == type) {
		print FILENAME ": " $NF " references " type ", which @Component(service = {}) registers under no service type"
	}
'

FILES=$(bash "${SKILL_DIR}/select_paths.sh" "${MERGE_BASE}" "${VALIDATION_FILE}")

FINDINGS=$(
	while IFS= read -r FILE
	do
		[[ -f ${FILE} ]] || continue

		echo "${FILE}"

		git diff "${MERGE_BASE}...HEAD" -- "${FILE}" \
			| sed -e 's/^+//p' -n \
			| awk 'BEGIN {RS = ";"} ($NF ~ /^_/) && ($(NF - 1) ~ /^[A-Z]/) {print $(NF - 1)}' \
			| sort --unique \
			| while IFS= read -r TYPE
		do
			git ls-files -- "*/${TYPE}.java"
		done
	done <<< "${FILES}" \
		| sort --unique \
		| while IFS= read -r CLASS_FILE
	do
		command grep --extended-regexp --quiet 'service[[:space:]]*=[[:space:]]*\{[[:space:]]*\}' "${CLASS_FILE}" || continue

		PATHSPEC=(':/*.java' ':(exclude,glob)workspaces/*-workspace/**')

		if [[ ${CLASS_FILE} == workspaces/*-workspace/* ]]
		then
			PATHSPEC=(":(glob)$(echo "${CLASS_FILE}" | cut -d "/" -f 1-2)/**/*.java")
		fi

		TYPE=$(basename "${CLASS_FILE}" .java)

		git grep \
			--all-match \
			--files-with-matches \
			--fixed-strings \
			--word-regexp \
			-e '@Reference' \
			-e "${TYPE}" \
			-- "${PATHSPEC[@]}" \
			| xargs awk -v type="${TYPE}" "${REFERENCES}"
	done

	while IFS= read -r FILE
	do
		[[ -f ${FILE} ]] || continue

		[[ ${FILE} =~ /resource/v[0-9]+_[0-9]+/[^/]+ResourceImpl\.java$ ]] || continue

		NAME=$(basename "${FILE}" .java)

		BASE_FILE=$(dirname "${FILE}")/Base${NAME}.java

		[[ ${NAME} != Base* ]] || continue

		[[ -f ${BASE_FILE} ]] || continue

		if command grep \
			--extended-regexp \
			--ignore-case \
			--quiet \
			--regexp='^[[:space:]]*(\*[[:space:]]*@generated|@generated\()' \
			"${FILE}"
		then
			continue
		fi

		comm -1 -2 <(_get_interfaces "${FILE}" | sort) <(_get_interfaces "${BASE_FILE}" | sort) \
			| sed -e "s#^#${FILE}: ${NAME} redeclares #" -e "s#\$#, which Base${NAME} already implements#"
	done <<< "${FILES}"
)

printf '%s' "${FINDINGS}"
```

**Judge this from `${FINDINGS}` and never from the exit status**, since `grep` exits 1 precisely when it matches nothing. An empty `${FINDINGS}` means neither scan found anything, and the validation passes. Otherwise, FAIL and name the scan alongside each line it printed.

## Checklist

```
- [ ] Unsatisfied Reference
- [ ] Redeclared Interface
```

## Time Estimate

~10-30 sec, mostly the `@Reference` sweep across the build root.