#!/usr/bin/env bash

source "$(dirname "${0}")/../../_common.sh"

function main {
	_set_up "${1}"

	_get_changed_files > "${LOG_DIR}/changed-files.txt"

	if [ ! -s ${LOG_DIR}/changed-files.txt ] ||
	   _is_selected full-portal-build ||
	   grep --extended-regexp "(^|/)package\.json$|^modules/node-scripts\.config\.js$|^modules/frontend-sdk/" "${LOG_DIR}/changed-files.txt" > /dev/null ||
	   bash "${SKILL_DIR}/find_modules.sh" "${MERGE_BASE}" < "${LOG_DIR}/changed-files.txt" | grep "^- " > /dev/null
	then
		return 1
	fi

	local changed_modules

	changed_modules=$(_get_modules < "${LOG_DIR}/changed-files.txt" | grep "^modules/")

	local module

	for module in ${changed_modules}
	do
		git cat-file -e "HEAD:${module}" 2> /dev/null || return 1
	done

	local file

	for file in $(grep "\.java$" "${LOG_DIR}/changed-files.txt")
	do
		[ -f ${file} ] || continue

		if [[ ! -z $(_get_removed_member_lines "${file}") ]]
		then
			_get_consumer_files "${file}" "*.java"
		fi
	done | \
		_get_modules | \
		grep "^modules/" | \
		grep --extended-regexp --invert-match -- "-test(-util)?$" | \
		grep --fixed-strings --invert-match --line-regexp --regexp="${changed_modules:-/}" | \
		while IFS= read -r module
		do
			if [ ! -e ${module}/.lfrbuild-portal-deprecated ]
			then
				echo "${module}"
			fi
		done > "${LOG_DIR}/consumers.txt"

	local changed_modules_count
	local consumers_count

	changed_modules_count=$(echo "${changed_modules}" | grep --count .)
	consumers_count=$(grep --count . "${LOG_DIR}/consumers.txt")

	if [ $((changed_modules_count + consumers_count)) -gt 40 ]
	then
		return 1
	fi

	{
		echo "${changed_modules}"

		head --lines=12 "${LOG_DIR}/consumers.txt"
	} | _get_gradle_paths | sed -e "s/..*/:&:deploy/p" -n > "${LOG_DIR}/deploy-tasks.txt"

	if ! "${REPO_ROOT}/gradlew" --continue --parallel --project-dir "${REPO_ROOT}/modules" $(cat "${LOG_DIR}/deploy-tasks.txt") > "${LOG_DIR}/check.log" 2>&1
	then
		return 1
	fi

	local compiled_consumers_count=$(($(grep --count . "${LOG_DIR}/deploy-tasks.txt") - changed_modules_count))

	if [ ${compiled_consumers_count} -lt ${consumers_count} ]
	then
		echo "PASS: Compiled ${compiled_consumers_count} of ${consumers_count} consumers."
	else
		echo "PASS"
	fi
}

function _get_member_lines {
	git diff "${MERGE_BASE}...HEAD" -- "${1}" | grep --extended-regexp "^[${2}]\s*(public|protected)\b" | sed -e "s/^.[[:space:]]*//" | sort --unique
}

function _get_removed_member_lines {
	comm -23 <(_get_member_lines "${1}" -) <(_get_member_lines "${1}" +)
}

main "${@}"