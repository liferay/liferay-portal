#!/usr/bin/env bash

source "$(dirname "${0}")/../../_common.sh"

function main {
	_set_up "${1}"

	local changed_modules

	changed_modules=$(_get_changed_modules)

	local module
	local sibling

	{
		for module in ${changed_modules}
		do
			for sibling in "$(dirname "${module}")"/*-test
			do
				if [ -d ${sibling}/src/testIntegration ]
				then
					echo "${sibling} compileTestIntegrationJava"
				fi
			done

			git grep --cached --files-with-matches --fixed-strings "project(\":$(echo "${module}" | _get_gradle_paths)\")" -- "*.gradle" | _get_modules | grep -- "-test$" | sed -e "s/$/ compileTestIntegrationJava/"
		done

		local file

		for file in $(_get_changed_files | grep --extended-regexp "^(portal-impl/src/.*|portal-kernel/src/.*|modules/.*-api/src/main/.*|modules/.*/src/main/.*(Constants|Service|Util))\.java$")
		do
			if [ -f ${file} ]
			then
				_get_consumer_files "${file}" "modules/*.java"
			fi
		done | \
			bash "${SKILL_DIR}/find_modules.sh" "${MERGE_BASE}" | \
			while read -r module file
			do
				if [[ ${file} == */src/test/* ]] && [[ ${module} == modules/* ]]
				then
					echo "${module} compileTestJava"
				elif [[ ${file} == */src/testIntegration/* ]] && [[ ${module} == *-test ]]
				then
					echo "${module} compileTestIntegrationJava"
				elif [[ ${file} == */src/main/* ]] && [ -e ${module}/.lfrbuild-portal-deprecated ]
				then
					echo "${module} compileJava deprecated"
				fi
			done
	} | grep --extended-regexp --invert-match "^(modules/dxp/apps/saml/saml-admin-rest-test|modules/sdk/)" | sort --unique > "${LOG_DIR}/consumer-tasks.txt"

	if [ ! -s ${LOG_DIR}/consumer-tasks.txt ]
	then
		echo "NO COVERAGE: No test or deprecated module uses $(echo "${changed_modules}" | _get_gradle_paths | _join_lines)."

		return
	fi

	local deprecated_tasks_count
	local test_tasks_count

	deprecated_tasks_count=$(grep --count " deprecated$" "${LOG_DIR}/consumer-tasks.txt")
	test_tasks_count=$(grep --count --invert-match " deprecated$" "${LOG_DIR}/consumer-tasks.txt")

	if [ ${test_tasks_count} -gt 0 ]
	then
		if ! "${REPO_ROOT}/gradlew" --console=plain --continue --parallel --project-dir "${REPO_ROOT}/modules" $(grep --invert-match " deprecated$" "${LOG_DIR}/consumer-tasks.txt" | _get_rerun_tasks) > "${LOG_DIR}/check.log" 2>&1
		then
			return 1
		fi

		if [ $(grep --count --extended-regexp "^> Task :.*:compileTest(Integration)?Java$" "${LOG_DIR}/check.log") -ne ${test_tasks_count} ] ||
		   grep --fixed-strings "only showing the first" "${LOG_DIR}/check.log" > /dev/null
		then
			return 1
		fi
	fi

	if [ ${deprecated_tasks_count} -gt 0 ]
	then
		if ! "${REPO_ROOT}/gradlew" --console=plain --continue --parallel --project-dir "${REPO_ROOT}/modules" -Dbuild.profile=portal-deprecated $(grep " deprecated$" "${LOG_DIR}/consumer-tasks.txt" | _get_rerun_tasks) > "${LOG_DIR}/deprecated.log" 2>&1
		then
			return 1
		fi
	fi

	echo "PASS"
}

function _get_rerun_tasks {
	_get_gradle_paths | sed -e "s#^\([^ ]*\) \([^ ]*\).*#:\1:\2 --rerun#"
}

main "${@}"