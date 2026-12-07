#!/usr/bin/env bash

source "$(dirname "${0}")/../../_common.sh"

function main {
	_set_up "${1}"

	local base=${MERGE_BASE}

	if [ -f build-working-dir.xml ]
	then
		base=pr-check-base-private

		git branch --force "${base}" "${MERGE_BASE}"
	fi

	(cd "${REPO_ROOT}/portal-impl" && ANT_OPTS="-Xmx2560m -Dgit.working.branch.name=${base} -Dworking.dir.private.branch.name=${base}" ant format-source-current-branch -Dvalidate.commit.messages=true) > "${LOG_DIR}/check.log" 2>&1

	local source_format_exit_code=${?}

	if [ -f build-working-dir.xml ]
	then
		git branch --delete --force "${base}" > /dev/null
	fi

	grep --extended-regexp "\[java\] [0-9]+: |ERROR: Dependency|The commit message" "${LOG_DIR}/check.log" > "${LOG_DIR}/violations.txt"

	if grep --fixed-strings "Not executing Source Formatter task" "${LOG_DIR}/check.log" > /dev/null
	then
		return 1
	fi

	if [ ${source_format_exit_code} -ne 0 ]
	then
		git log --format= --grep="Apply pr-reviewer rules$" --max-count=1 --name-only "${MERGE_BASE}..HEAD" > "${LOG_DIR}/pr-reviewer-files.txt"

		if [ ! -s ${LOG_DIR}/violations.txt ] ||
		   grep --file="${LOG_DIR}/pr-reviewer-files.txt" --fixed-strings "${LOG_DIR}/violations.txt" > /dev/null
		then
			return 1
		fi
	fi

	git diff --name-only > "${LOG_DIR}/formatted-files.txt"

	if [ -s ${LOG_DIR}/formatted-files.txt ]
	then
		local file

		while IFS= read -r file
		do
			if git diff --quiet "${MERGE_BASE}" -- "${file}"
			then
				return 1
			fi
		done < "${LOG_DIR}/formatted-files.txt"

		_commit_changes --update SF || return 1
	fi

	if [ ${source_format_exit_code} -eq 0 ]
	then
		echo "PASS"
	else
		echo "FAIL: Source Formatter reported these violations:"

		cat "${LOG_DIR}/violations.txt"
	fi
}

main "${@}"