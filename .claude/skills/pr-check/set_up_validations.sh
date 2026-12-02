#!/usr/bin/env bash

function main {
	local skill_dir

	skill_dir=$(cd "$(dirname "${0}")" && pwd -P)

	cd "$(git rev-parse --show-toplevel)" || exit 1

	if ! git rev-parse --quiet --verify "${1}^{commit}" > /dev/null
	then
		_exit_with_error "Unable to resolve the merge base \"${1}\""
	fi

	local skipped_validations_regex="/workspaces/source-format\.md$"

	if git remote --verbose | grep --extended-regexp "[:/]liferay/liferay-portal-ee(\.git)? " > /dev/null &&
	   { ! git rev-parse --quiet --verify master-private > /dev/null || git merge-base HEAD master-private > /dev/null; }
	then
		skipped_validations_regex="/(branch/source-format\.md|portal/[^/]*)$"
	fi

	mkdir -p build/pr-check

	local validation_file

	{
		for validation_file in "${skill_dir}/validations/branch"/*.md "${skill_dir}/validations/portal"/*.md
		do
			if [[ ! ${validation_file} =~ ${skipped_validations_regex} ]]
			then
				_print_validation "${skill_dir}" "${1}" "${validation_file}"
			fi
		done

		local workspace

		git diff --name-only --no-renames "${1}...HEAD" | \
			sed -e "s#^workspaces/\([^/]*-workspace\)/.*#\1#p" -n | \
			sort --unique | \
			while IFS= read -r workspace
			do
				for validation_file in "${skill_dir}/validations/workspaces"/*.md
				do
					if [[ ! ${validation_file} =~ ${skipped_validations_regex} ]]
					then
						_print_validation "${skill_dir}" "${1}" "${validation_file}" "${workspace}"
					fi
				done
			done
	} > build/pr-check/selection.txt

	grep --invert-match "^-- " build/pr-check/selection.txt | sed -e "s#${skill_dir}/validations/##"

	echo "$(grep --count "^-- " build/pr-check/selection.txt) validations were not selected"

	local unknown_preconditions

	unknown_preconditions=$( \
		awk '/^## / {in_preconditions = ($0 == "## Preconditions")} in_preconditions && /^- /' build/pr-check/selection.txt | \
			sort --unique | \
			grep --invert-match --line-regexp --regexp="- Portal Classpath" --regexp="- Portal Snapshots" --regexp="- SDK")

	if [[ ! -z ${unknown_preconditions} ]]
	then
		_exit_with_error "Unable to set up these preconditions, which no shared build provides: $(echo "${unknown_preconditions}" | sed -e "s/^- \(.*\)$/\"\1\"/" | paste -d " " -s -)"
	fi

	for validation_file in "${skill_dir}/validations"/*/*.md
	do
		local sections_file

		sections_file=build/pr-check/sections/$(basename "$(dirname "${validation_file}")")/$(basename "${validation_file}")

		mkdir -p "$(dirname "${sections_file}")"

		awk '/^## / {print_section = ($0 == "## Autocommit" || $0 == "## Command")} print_section' "${validation_file}" > "${sections_file}"

		if ! grep --line-regexp "## Autocommit" "${validation_file}" > /dev/null
		then
			{
				echo "## Autocommit"
				echo ""
				echo "None. This validation makes no commit."
			} >> "${sections_file}"
		fi
	done

	local log_dir=build/pr-check/shared-preconditions

	rm -fr "${log_dir}"

	mkdir -p "${log_dir}"

	export ANT_OPTS="-Xmx2560m"

	local project

	if grep --line-regexp -- "- Portal Snapshots" build/pr-check/selection.txt > /dev/null
	then
		_run "${log_dir}/portal-snapshots.log" ant compile install-portal-snapshots

		local missing_projects=""

		for project in portal-impl portal-kernel portal-test util-bridges util-java util-slf4j util-taglib
		do
			local artifact
			local version

			artifact=com.liferay.$(echo "${project}" | tr - .)
			version=$(sed -e "s/^Bundle-Version: //p" -n "${project}/bnd.bnd")

			if [ ! -f ${project}/${project}.jar ] || [ ! -f .m2/com/liferay/portal/${artifact}/${version}-SNAPSHOT/${artifact}-${version}-SNAPSHOT.jar ]
			then
				missing_projects="${missing_projects} ${project}"
			fi
		done

		if [[ ! -z ${missing_projects} ]]
		then
			_exit_with_error "Unable to find the jar or the snapshot of these projects at the version their \"bnd.bnd\" declares:${missing_projects}"
		fi
	fi

	if grep --line-regexp -- "- Portal Classpath" build/pr-check/selection.txt > /dev/null
	then
		_run "${log_dir}/portal-classpath-additional-jars.log" ant deploy-additional-jars

		for project in portal-impl portal-kernel portal-test util-java util-taglib
		do
			_run "${log_dir}/portal-classpath-${project}.log" ant -buildfile "${project}/build.xml" deploy
		done

		_run "${log_dir}/portal-classpath-core.log" ./gradlew --parallel --project-dir modules/core deploy
	fi

	if grep --line-regexp -- "- SDK" build/pr-check/selection.txt > /dev/null
	then
		_run "${log_dir}/sdk.log" ant setup-sdk
	fi
}

function _exit_with_error {
	echo "${*}" >&2

	exit 1
}

function _print_validation {
	local paths

	paths=$(bash "${1}/select_paths.sh" "${2}" "${3}" "${4}")

	if [[ -z ${paths} ]]
	then
		echo "-- ${3} ${4} (not selected)"

		return
	fi

	echo "== ${3} ${4} ($(echo "${paths}" | wc -l | tr -d " ") paths)"

	awk '/^## / {print_section = ($0 == "## Preconditions" || $0 == "## Time Estimate")} print_section' "${3}"

	echo ""
}

function _run {
	local changed_files

	changed_files=$(git diff --name-only)

	"${@:2}" > "${1}" 2>&1

	local exit_code=${?}

	local rewritten_files

	rewritten_files=$(git diff --name-only | grep --fixed-strings --invert-match --line-regexp --regexp="${changed_files:-/}")

	if [[ ! -z ${rewritten_files} ]]
	then
		echo "${rewritten_files}" | tr "\n" "\0" | xargs --null git checkout --

		echo "The files that \"${*:2}\" rewrote as a side effect were restored: $(echo "${rewritten_files}" | paste -d " " -s -)"
	fi

	if [ ${exit_code} -ne 0 ]
	then
		echo "Unable to run \"${*:2}\". See ${1}." >&2

		grep --extended-regexp "BUILD FAILED|Could not|error:|FAILURE" "${1}" | head --lines=20

		exit 1
	fi
}

main "${@}"