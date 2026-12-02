#!/usr/bin/env bash

source "$(dirname "${0}")/../../_common.sh"

function main {
	_set_up "${1}"

	_get_changed_files > "${LOG_DIR}/changed-files.txt"

	if [[ -z $(grep --invert-match "ModelImpl\.java$" "${LOG_DIR}/changed-files.txt") ]]
	then
		echo "NOT VERIFIED: The next regeneration overwrites the hand edits to $(_join_lines < "${LOG_DIR}/changed-files.txt")."

		return
	fi

	if ! (cd "${REPO_ROOT}/portal-impl" && ant build-services) > "${LOG_DIR}/check.log" 2>&1
	then
		return 1
	fi

	if [[ ! -z $(git status --porcelain) ]]
	then
		_commit_changes --all buildServices || return 1
	fi

	echo "PASS"
}

main "${@}"