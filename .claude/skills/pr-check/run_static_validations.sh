#!/usr/bin/env bash

function main {
	export SKILL_DIR

	SKILL_DIR=$(cd "$(dirname "${0}")" && pwd -P)

	cd "$(git rev-parse --show-toplevel)" || exit 1

	if ! git rev-parse --quiet --verify "${1}^{commit}" > /dev/null
	then
		echo "Unable to resolve the merge base \"${1}\"" >&2

		exit 1
	fi

	if [ ! -f build/pr-check/ledger.txt ]
	then
		echo "Unable to find \"build/pr-check/ledger.txt\". Run \"set_up_validations.sh\" first." >&2

		exit 1
	fi

	export MERGE_BASE=${1}

	local output_dir=build/pr-check/static-validations

	rm -fr "${output_dir}"

	mkdir -p "${output_dir}"

	local static_validations

	static_validations=$(sed -e "s/^1\. \[[^]]*\](\(validations\/[^)]*\)) (static)$/\1/p" -n "${SKILL_DIR}/SKILL.md")

	local validation_file

	sed -e "s/^== \(.*\.md\)  ([0-9]* paths)$/\1/p" -n build/pr-check/ledger.txt | while IFS= read -r validation_file
	do
		if ! grep --fixed-strings --line-regexp "validations/$(basename "$(dirname "${validation_file}")")/$(basename "${validation_file}")" <<< "${static_validations}" > /dev/null
		then
			continue
		fi

		local name

		name=$(sed -e "s/^# //p" -n "${validation_file}" | head --lines=1)

		local command

		command=$(awk '/^## / {in_command = ($0 == "## Command")} in_command' "${validation_file}")

		if [ $(echo "${command}" | grep --count "^\`\`\`bash$") -ne 1 ] ||
		   ! echo "${command}" | grep --fixed-strings --line-regexp 'FINDINGS=$(' > /dev/null
		then
			echo "CHECK ${name}: it needs a subagent"

			continue
		fi

		export VALIDATION_FILE=${validation_file}

		local error_file
		local script_file

		error_file=${output_dir}/$(basename "${validation_file}" .md).err
		script_file=${output_dir}/$(basename "${validation_file}" .md).sh

		echo "${command}" | awk '/^```bash$/ {in_block = 1; next} /^```$/ {in_block = 0} in_block' > "${script_file}"

		if [[ ! -z $(bash "${script_file}" 2> "${error_file}" < /dev/null) ]]
		then
			echo "CHECK ${name}: it found something"
		elif [ -s ${error_file} ]
		then
			echo "CHECK ${name}: it printed errors to ${error_file}"
		else
			echo "PASS ${name}"
		fi
	done
}

main "${@}"