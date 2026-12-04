#!/usr/bin/env bash

source "$(dirname "${0}")/../../_common.sh"

function main {
	_set_up "${1}"

	if _is_selected full-portal-build ||
	   ! git diff --quiet "${MERGE_BASE}...HEAD" -- "*bnd.bnd" "*packageinfo"
	then
		return 1
	fi

	if ! _run_baselines
	then
		_restore_repairs

		return 1
	fi
}

function _has_warnings {
	grep --extended-regexp "VERSION INCREASE|MISSING PACKAGEINFO|UNNECESSARY PACKAGEINFO|Baseline Warning|Could not resolve" "${1}" > /dev/null
}

function _restore_repairs {
	git checkout --quiet -- "*bnd.bnd" "*packageinfo"
	git clean --force --quiet -- "*packageinfo"
}

function _run_baselines {
	(cd "${REPO_ROOT}" && ant baseline-all) > "${LOG_DIR}/baseline-all.log" 2>&1

	if _has_warnings "${LOG_DIR}/baseline-all.log" ||
	   [[ ! -z $(git status --porcelain --untracked-files=all -- "*bnd.bnd" "*packageinfo") ]]
	then
		return 1
	fi

	local project
	local projects_count=0

	for project in portal-impl portal-kernel portal-test util-bridges util-java util-slf4j util-taglib
	do
		_run_standalone_baseline "${project}" "1 executed" || return 1

		((++projects_count))
	done

	local module
	local modules_count=0

	for module in $(_get_changed_modules)
	do
		if grep "^Export-Package" "${module}/bnd.bnd" > /dev/null 2>&1 ||
		   git show "${MERGE_BASE}:${module}/bnd.bnd" 2> /dev/null | grep "^Export-Package" > /dev/null
		then
			_run_standalone_baseline "${module}" "> Task :$(echo "${module}" | _get_gradle_paths):baseline" || return 1

			((++modules_count))
		elif [[ ${module} == *-api ]] &&
		     git diff "${MERGE_BASE}...HEAD" -- "${module}/src/main/java" | grep --extended-regexp "^[-+][[:space:]]*(public|protected)\b" > /dev/null
		then
			return 1
		fi
	done

	if [[ ! -z $(git status --porcelain --untracked-files=all -- "*bnd.bnd" "*packageinfo") ]]
	then
		return 1
	fi

	echo "PASS (baseline-all + ${projects_count} Ant projects + ${modules_count} changed exporting modules)"
}

function _run_standalone_baseline {
	local log_file

	log_file=${LOG_DIR}/$(basename "${1}").log

	"${REPO_ROOT}/gradlew" --console=plain --project-dir "${REPO_ROOT}/${1}" baseline --rerun > "${log_file}" 2>&1

	grep --fixed-strings "${2}" "${log_file}" > /dev/null && ! _has_warnings "${log_file}"
}

main "${@}"