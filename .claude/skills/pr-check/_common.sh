#!/usr/bin/env bash

function _commit_changes {
	local ticket

	ticket=$(git symbolic-ref --short HEAD | grep --extended-regexp --only-matching "[A-Z][A-Z0-9]*-[0-9]+" | head --lines=1)

	[[ ! -z ${ticket} ]] && git add "${1}" && git commit --message "${ticket} ${2}" --quiet
}

function _get_changed_files {
	bash "${SKILL_DIR}/select_paths.sh" "${MERGE_BASE}" "${VALIDATION_FILE}"
}

function _get_changed_modules {
	_get_changed_files | _get_modules | grep "^modules/"
}

function _get_consumer_files {
	local package

	package=$(sed -e "s/^package \(.*\);$/\1/p" -n "${1}" | head --lines=1)

	local type

	type=$(basename "${1}" .java)

	{
		git grep --cached --files-with-matches --fixed-strings --word-regexp "${package}.${type}" -- "${2}"
		git grep --all-match --cached --files-with-matches --fixed-strings --word-regexp -e "package ${package};" -e "${type}" -- "${2}"
	} | grep --fixed-strings --invert-match --line-regexp "${1}" | sort --unique
}

function _get_gradle_paths {
	sed -e "s#^modules/##" -e "s#/#:#g"
}

function _get_modules {
	bash "${SKILL_DIR}/find_modules.sh" "${MERGE_BASE}" | cut -d " " -f 1 | sort --unique
}

function _is_selected {
	grep "^== .*/validations/portal/${1}\.md  (" "${REPO_ROOT}/build/pr-check/selection.txt" > /dev/null 2>&1
}

function _join_lines {
	paste -d "," -s - | sed -e "s/,/, /g"
}

function _set_up {
	SKILL_DIR=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd -P)
	VALIDATION_FILE=$(cd "$(dirname "${0}")" && pwd -P)/$(basename "${0}" .sh | tr _ -).md

	cd "$(git rev-parse --show-toplevel)" || exit 1

	if ! git rev-parse --quiet --verify "${1}^{commit}" > /dev/null
	then
		echo "Unable to resolve the merge base \"${1}\"." >&2

		exit 1
	fi

	LOG_DIR=${PWD}/build/pr-check/$(basename "${VALIDATION_FILE}" .md)
	MERGE_BASE=${1}
	REPO_ROOT=${PWD}

	rm -fr "${LOG_DIR}"

	mkdir -p "${LOG_DIR}"
}