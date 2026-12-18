#!/usr/bin/env bash

function main {
	set -o pipefail

	if [ ${#} -eq 1 ]
	then
		_get_manifest "${1}" | git hash-object --stdin
	elif [ -d "${1}" ]
	then
		git -C "${1}" ls-tree -r --format="%(objectname) %(path)" "${2}" . | git hash-object --stdin
	else
		gh api \
			--jq '.tree | map(select(.type == "blob")) | sort_by(.path) | .[] | "\(.sha) \(.path)"' \
			"repos/${1}/git/trees/${2}:.claude/skills/pr-check?recursive=1" | \
			git hash-object --stdin
	fi
}

function _get_manifest {
	cd "${1}" || exit 1

	local file

	find . -name .DS_Store -prune -o -type f -print | \
		sed "s#^\./##" | \
		LC_ALL=C sort | \
		while IFS= read -r file
		do
			echo "$(git hash-object "${file}") ${file}"
		done
}

main "${@}"