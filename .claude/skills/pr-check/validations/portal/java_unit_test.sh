#!/usr/bin/env bash

source "$(dirname "${0}")/../../_common.sh"

function main {
	_set_up "${1}"

	_get_changed_files > "${LOG_DIR}/changed-files.txt"

	if grep --extended-regexp "^(portal-impl|portal-kernel)/" "${LOG_DIR}/changed-files.txt" > /dev/null
	then
		return 1
	fi

	local file

	while IFS= read -r file
	do
		[ -f ${file} ] || continue

		local module

		module=$(echo "${file}" | _get_modules)

		if [[ ${file} == */src/test/* ]]
		then
			grep --fixed-strings "@Test" "${file}" > /dev/null || return 1

			_add_test_class "${module}" "${file}"

			continue
		fi

		local counterpart

		counterpart=$(git ls-files -- "${module}/src/test/java/*/$(basename "${file}" .java)Test.java" | head --lines=1)

		if [[ -z ${counterpart} ]]
		then
			basename "${file}" .java >> "${LOG_DIR}/untested-classes.txt"
		else
			_add_test_class "${module}" "${counterpart}"
		fi
	done < "${LOG_DIR}/changed-files.txt"

	local note=""

	if [ -s ${LOG_DIR}/untested-classes.txt ]
	then
		note="No unit test covers $(_join_lines < "${LOG_DIR}/untested-classes.txt")."
	fi

	if [ ! -s ${LOG_DIR}/test-classes.txt ]
	then
		git diff --ignore-all-space --unified=0 "${MERGE_BASE}...HEAD" -- $(cat "${LOG_DIR}/changed-files.txt") | sed -e "/^+++ /d" -e "/^--- /d" -e "s/^[-+][[:space:]]*//p" -n | grep --extended-regexp --invert-match "^$|^//|^/\*|^\*|^import .*;$|^package .*;$" > "${LOG_DIR}/changed-code-lines.txt"

		if [ ! -s ${LOG_DIR}/changed-code-lines.txt ]
		then
			echo "NOT APPLICABLE"
		elif [[ -z ${note} ]]
		then
			return 1
		else
			echo "NO COVERAGE: ${note}"
		fi

		return
	fi

	for module in $(cut -d " " -f 1 "${LOG_DIR}/test-classes.txt" | sort --unique)
	do
		rm -fr "${module}/test-results"

		"${REPO_ROOT}/gradlew" --continue --project-dir "${REPO_ROOT}/modules" -Dtest.ignore.failures=false ":$(echo "${module}" | _get_gradle_paths):test" $(sed -e "s#^${module} #--tests #p" -n "${LOG_DIR}/test-classes.txt" | sort --unique) > "${LOG_DIR}/$(basename "${module}").log" 2>&1

		local failures_count
		local tests_count

		read -r tests_count failures_count < <(cat "${module}"/test-results/unit/test/TEST-*.xml 2> /dev/null | sed -e 's/.*<testsuite [^>]* tests="\([0-9]*\)"[^>]* failures="\([0-9]*\)" errors="\([0-9]*\)".*/\1 \2 \3/p' -n | awk '{tests += $1; failures += $2 + $3} END {print tests + 0, failures + 0}')

		if [ ${tests_count} -eq 0 ] || [ ${failures_count} -ne 0 ]
		then
			return 1
		fi
	done

	if [[ -z ${note} ]]
	then
		echo "PASS"
	else
		echo "PASS: ${note}"
	fi
}

function _add_test_class {
	echo "${1} $(echo "${2}" | sed -e "s#.*/src/test/java/##" -e "s#\.java\$##" -e "s#/#.#g")" >> "${LOG_DIR}/test-classes.txt"
}

main "${@}"