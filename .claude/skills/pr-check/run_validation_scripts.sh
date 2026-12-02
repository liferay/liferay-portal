#!/usr/bin/env bash

function main {
	local skill_dir

	skill_dir=$(cd "$(dirname "${0}")" && pwd -P)

	cd "$(git rev-parse --show-toplevel)" || exit 1

	if [ ! -f build/pr-check/selection.txt ]
	then
		echo "Unable to find \"build/pr-check/selection.txt\". Run \"set_up_validations.sh\" first." >&2

		exit 1
	fi

	local validation_file

	for validation_file in $(sed -e "s/^1\. \[[^]]*\](\(validations\/[^)]*\.md\)).*$/\1/p" -n "${skill_dir}/SKILL.md")
	do
		local script_file

		script_file=${skill_dir}/$(dirname "${validation_file}")/$(basename "${validation_file}" .md | tr - _).sh

		if [ ! -f ${script_file} ] ||
		   ! grep "^== .*/${validation_file}  (" build/pr-check/selection.txt > /dev/null
		then
			continue
		fi

		local name

		name=$(sed -e "s/^# //p" -n "${skill_dir}/${validation_file}" | head --lines=1)

		local output

		if output=$(bash "${script_file}" "${1}")
		then
			echo "${name} ${output}"
		else
			echo "${name} needs a subagent"
		fi
	done
}

main "${@}"