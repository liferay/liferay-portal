#!/usr/bin/env bash

function main {
	set -o pipefail

	_CALLER_DIR=${PWD}
	_SKILL_DIR=$(cd "$(dirname "${0}")/.." && pwd -P)

	cd "$(git -C "${_SKILL_DIR}" rev-parse --show-toplevel)" || exit 1

	if [[ ! -r ${_SKILL_DIR}/scripts/blocked-words.txt ]] ||
	   [[ ! -r ${PWD}/source-formatter.properties ]]
	then
		_exit_with_error "Unable to read ${_SKILL_DIR}/scripts/blocked-words.txt or ${PWD}/source-formatter.properties"
	fi

	_REMOTE=origin
	_VERDICTS_FILE="${PWD}/build/pr/wording.json"

	_set_up_blocked_word_patterns

	local subcommand=${1}

	shift

	if [[ ${subcommand} == create ]]
	then
		_create "${@}"
	elif [[ ${subcommand} == edit ]]
	then
		_edit "${@}"
	elif [[ ${subcommand} == list ]]
	then
		_list
	elif [[ ${subcommand} == push ]]
	then
		_push "${@}"
	elif [[ ${subcommand} == reword ]]
	then
		_reword "${@}"
	elif [[ ${subcommand} == scan ]]
	then
		_scan "${@}"
	else
		_exit_with_error "Usage: wording_gate.sh create|edit|list|push|reword|scan"
	fi
}

function _check_commits {
	local blocked=0
	local sha

	for sha in "${_COMMITS[@]}"
	do
		local hits=$(_get_message "${sha}" | _find_blocked_words)

		_report "Commit $(git rev-parse --short "${sha}")" "${hits}" "$(_get_verdict "$(_get_message_hash "${sha}")")" || blocked=1
	done

	return "${blocked}"
}

function _check_pull_request_text {
	if _is_outside_gate
	then
		return
	fi

	local blocked=0

	if [[ -n ${1} ]]
	then
		_check_text "The PR title" "${1}" || blocked=1
	fi

	if [[ -n ${2} ]]
	then
		_check_text "The PR body" "${2}" || blocked=1
	fi

	if [ ${blocked} -eq 1 ]
	then
		_exit_blocked
	fi
}

function _check_text {
	if [[ ! -r ${2} ]]
	then
		_exit_with_error "Unable to read ${2}"
	fi

	local hits=$(_get_scanned_text "${2}" | _find_blocked_words)

	_report "${1}" "${hits}" "$(_get_verdict "$(_get_text_hash "${2}")")"
}

function _create {
	local base
	local body_file
	local head
	local repo
	local title_file

	while [ ${#} -gt 0 ]
	do
		if [ ${#} -lt 2 ]
		then
			_exit_with_error "Unable to read a value for ${1}"
		elif [[ ${1} == --base ]]
		then
			base=${2}
		elif [[ ${1} == --body-file ]]
		then
			body_file=$(_get_path "${2}")
		elif [[ ${1} == --head ]]
		then
			head=${2}
		elif [[ ${1} == --repo ]]
		then
			repo=${2}
		elif [[ ${1} == --title-file ]]
		then
			title_file=$(_get_path "${2}")
		else
			_exit_with_error "Unable to use the argument ${1}"
		fi

		shift 2
	done

	if [[ -z ${base} ]] ||
	   [[ -z ${body_file} ]] ||
	   [[ -z ${head} ]] ||
	   [[ -z ${repo} ]] ||
	   [[ -z ${title_file} ]]
	then
		_exit_with_error "Usage: wording_gate.sh create --base <branch> --body-file <file> --head <owner:branch> --repo <org/repo> --title-file <file>"
	fi

	_check_pull_request_text "${title_file}" "${body_file}"

	local title

	title=$(_get_title "${title_file}") || _exit_with_error "Unable to use ${title_file} as the title, since it holds more than one line"

	if ! gh pr create \
			--base "${base}" \
			--body-file "${body_file}" \
			--head "${head}" \
			--repo "${repo}" \
			--title "${title}"
	then
		exit 1
	fi

	rm --force "${body_file}" "${title_file}"
}

function _edit {
	local body_file
	local repo
	local title_file

	while [ ${#} -gt 1 ]
	do
		if [[ ${1} == --body-file ]]
		then
			body_file=$(_get_path "${2}")
		elif [[ ${1} == --repo ]]
		then
			repo=${2}
		elif [[ ${1} == --title-file ]]
		then
			title_file=$(_get_path "${2}")
		else
			_exit_with_error "Unable to use the argument ${1}"
		fi

		shift 2
	done

	if [ ${#} -ne 1 ] ||
	   [[ ! ${1} =~ ^[0-9]+$ ]] ||
	   [[ -z ${repo} ]] ||
	   [[ -z ${body_file} && -z ${title_file} ]]
	then
		_exit_with_error "Usage: wording_gate.sh edit [--body-file <file>] [--title-file <file>] --repo <org/repo> <number>"
	fi

	_check_pull_request_text "${title_file}" "${body_file}"

	local edit_arguments=()

	if [[ -n ${body_file} ]]
	then
		edit_arguments+=(--body-file "${body_file}")
	fi

	edit_arguments+=(--repo "${repo}")

	if [[ -n ${title_file} ]]
	then
		local title

		title=$(_get_title "${title_file}") || _exit_with_error "Unable to use ${title_file} as the title, since it holds more than one line"

		edit_arguments+=(--title "${title}")
	fi

	if ! gh pr edit \
			"${edit_arguments[@]}" \
			"${1}"
	then
		exit 1
	fi

	local file

	for file in "${body_file}" "${title_file}"
	do
		if [[ -n ${file} ]]
		then
			rm --force "${file}"
		fi
	done
}

function _exit_blocked {
	_exit_with_error "Clear each block above, and then run this again"
}

function _exit_with_error {
	echo "${1}" >&2

	exit 1
}

function _find_blocked_words {
	tr "\n\r\t" "   " | \
		sed -e "s/ /  /g" | \
		grep \
			--extended-regexp \
			--ignore-case \
			--only-matching \
			"${_BLOCKED_WORD_ARGUMENTS[@]}" | \
		sed \
			-e "s/^[^[:alnum:]]*//" \
			-e "s/[^[:alnum:]]*$//" \
			-e "s/[[:space:]][[:space:]]*/ /g" | \
		sort --ignore-case --unique | \
		sed -e "s/.*/\"&\"/" | \
		tr "\n" "," | \
		sed \
			-e "s/,$//" \
			-e "s/,/, /g"
}

function _get_blocked_word_list {
	local key="^[[:space:]]*git\.commit\.vulnerability\.keywords[[:space:]]*="

	{
		sed \
			-e "/${key}.*[^\\\\][[:space:]]*$/p" \
			-e "/${key}.*\\\\[[:space:]]*$/,/[^\\\\][[:space:]]*$/p" \
			-n \
			"${PWD}/source-formatter.properties" | \
			sed \
				-e "s/^[^=]*=//" \
				-e "s/\\\\[[:space:]]*$//" | \
			tr "," "\n"

		cat "${_SKILL_DIR}/scripts/blocked-words.txt"

		echo ""
	} | \
		sed \
			-e "s/^[[:space:]]*//" \
			-e "s/[[:space:]]*$//" \
			-e "/^$/d"
}

function _get_blocked_word_patterns {
	_get_blocked_word_list | \
		sed \
			-e "s/[*]$/[[:alnum:]_]*/" \
			-e "s/ /[[:space:]]+/g"

	echo "CVE-[0-9]{4}-[0-9]+"
	echo "CWE-[0-9]+"
	echo "GHSA(-[[:alnum:]]{4}){3}"
	echo "LSV-[0-9]+"
}

function _get_message {
	git show --format=%B --no-patch "${1}"
}

function _get_message_hash {
	_get_message "${1}" | git hash-object --stdin
}

function _get_path {
	if [[ ${1} == /* ]]
	then
		echo "${1}"

		return
	fi

	echo "${_CALLER_DIR}/${1}"
}

function _get_remote {
	git remote --verbose | \
		grep --extended-regexp "^${2:-[^[:space:]]+}[[:space:]].*[:/]${1}(\.git)? \(fetch\)$" | \
		head --lines=1 | \
		cut -f 1
}

function _get_scanned_text {
	sed -e "/^\*\*pr-check:/,/<!-- pr-check /d" "${1}"
}

function _get_text_hash {
	_get_scanned_text "${1}" | git hash-object --stdin
}

function _get_title {
	local title=$(cat "${1}")

	if [[ ${title} == *$'\n'* ]]
	then
		return 1
	fi

	echo "${title}"
}

function _get_verdict {
	if [[ ! -f ${_VERDICTS_FILE} ]]
	then
		return
	fi

	jq \
		--arg hash "${1}" \
		--raw-output \
		'.[$hash].verdict // empty' \
		"${_VERDICTS_FILE}" || echo "Unable to read ${_VERDICTS_FILE}" >&2
}

function _has_line {
	[[ $'\n'${1}$'\n' == *$'\n'"${2}"$'\n'* ]]
}

function _is_outside_gate {
	if [[ -n $(_get_remote liferay/liferay-portal-ee) ]] &&
	   git merge-base HEAD master-private &> /dev/null
	then
		echo "The wording gate checks nothing on a branch from master-private"

		return 0
	fi

	return 1
}

function _list {
	_set_up_commits

	if [ ${#_COMMITS[@]} -eq 0 ]
	then
		echo "The branch adds no commit that ${_REMOTE} lacks"
	fi

	local sha

	for sha in "${_COMMITS[@]}"
	do
		local hits=$(_get_message "${sha}" | _find_blocked_words)
		local line="commit $(git rev-parse --short "${sha}") $(_get_message_hash "${sha}")"

		if [[ -n ${hits} ]]
		then
			line="${line} blocked: ${hits}"
		fi

		echo "${line}"

		_get_message "${sha}"

		echo ""
	done

	_list_file title "${PWD}/build/pr/title.txt"
	_list_file body "${PWD}/build/pr/body.md"
}

function _list_file {
	if [[ ! -f ${2} ]]
	then
		return
	fi

	local hits=$(_get_scanned_text "${2}" | _find_blocked_words)
	local line="${1} $(_get_text_hash "${2}")"

	if [[ -n ${hits} ]]
	then
		line="${line} blocked: ${hits}"
	fi

	echo "${line}"

	_get_scanned_text "${2}"

	echo ""
}

function _push {
	local push_arguments=()

	while [ ${#} -gt 0 ]
	do
		if [[ ${1} == --force-with-lease ]]
		then
			push_arguments+=(--force-with-lease)

			shift
		elif [[ ${1} == --remote ]] && [ ${#} -gt 1 ]
		then
			_REMOTE=${2}

			shift 2
		else
			_exit_with_error "Unable to use the argument ${1}. Usage: wording_gate.sh push [--force-with-lease] [--remote <name>]"
		fi
	done

	_set_up_commits

	_check_commits || _exit_blocked

	git push \
		"${push_arguments[@]}" \
		"${_REMOTE}" \
		"${_BRANCH}"
}

function _report {
	local blocked=0

	if [[ -n ${2} ]]
	then
		echo "Blocked: ${1} holds ${2}"

		blocked=1
	fi

	if [[ -z ${3} ]]
	then
		echo "Blocked: ${1} has no verdict, since the wording check has not read it"

		blocked=1
	elif [[ ${3} == flag ]]
	then
		echo "Blocked: ${1} is flagged"

		blocked=1
	elif [[ ${3} == note ]]
	then
		echo "Blocked: ${1} is noted, and the developer has not chosen to keep it"

		blocked=1
	elif [[ ${3} != accepted ]] && [[ ${3} != none ]]
	then
		echo "Blocked: ${1} has the unknown verdict ${3}"

		blocked=1
	fi

	return "${blocked}"
}

function _restore_head {
	if [[ -d $(git rev-parse --git-path rebase-merge) ]]
	then
		git rebase --abort &> /dev/null
	fi

	git reset --keep --quiet "${1}"
}

function _reword {
	if [ ${#} -eq 0 ] || [ $((${#} % 2)) -ne 0 ]
	then
		_exit_with_error "Usage: wording_gate.sh reword <SHA> <message file> [<SHA> <message file> ...]"
	fi

	if [[ -n $(git status --porcelain) ]]
	then
		_exit_with_error "Unable to reword with changes in the working tree. Commit or remove them first."
	fi

	_set_up_commits

	local message_files=()
	local targets=()

	while [ ${#} -gt 0 ]
	do
		local message_file=$(_get_path "${2}")
		local sha

		sha=$(git rev-parse --verify "${1}^{commit}" 2> /dev/null) || _exit_with_error "Unable to find the commit ${1}"

		local remote_branches=$( \
			git branch \
				--contains "${sha}" \
				--list "${_REMOTE}/*" \
				--remotes)

		if [[ -n ${remote_branches} ]]
		then
			_exit_with_error "Unable to reword ${1}, since it is already on ${_REMOTE}, so its message is public and stays as it is"
		fi

		if ! _has_line "$(printf "%s\n" "${_COMMITS[@]}")" "${sha}"
		then
			_exit_with_error "Unable to reword ${1}, since the branch does not add it"
		fi

		if [[ ! -s ${message_file} ]]
		then
			_exit_with_error "Unable to read the message file ${2}"
		fi

		local hits=$(_find_blocked_words < "${message_file}")

		if [[ -n ${hits} ]]
		then
			_exit_with_error "Unable to use the new message for ${1}, since it holds ${hits}"
		fi

		message_files+=("${message_file}")
		targets+=("${sha}")

		shift 2
	done

	local oldest
	local target

	for oldest in "${_COMMITS[@]}"
	do
		for target in "${targets[@]}"
		do
			if [[ ${oldest} == ${target} ]]
			then
				break 2
			fi
		done
	done

	if [[ -n $(git rev-list --merges "${oldest}^..HEAD") ]]
	then
		_exit_with_error "Unable to reword across the merge commits after ${oldest}, so reword those commits by hand"
	fi

	local index
	local old_head=$(git rev-parse HEAD)

	for index in "${!targets[@]}"
	do
		if ! printf "amend! %s\n\n%s\n" "${targets[${index}]}" "$(cat "${message_files[${index}]}")" | \
				git commit \
					--allow-empty \
					--file - \
					--quiet
		then
			_restore_head "${old_head}"

			_exit_with_error "Unable to commit the new message for ${targets[${index}]}, so the branch is back at ${old_head}"
		fi
	done

	if ! GIT_SEQUENCE_EDITOR=: git rebase \
			--autosquash \
			--interactive \
			--quiet \
			"${oldest}^" > /dev/null
	then
		_restore_head "${old_head}"

		_exit_with_error "Unable to rebase the new messages in, so the branch is back at ${old_head}"
	fi

	local new_commits=($(git rev-list --reverse "${oldest}^..HEAD"))
	local old_commits=($(git rev-list --reverse "${oldest}^..${old_head}"))

	if [ ${#new_commits[@]} -ne ${#old_commits[@]} ]
	then
		_restore_head "${old_head}"

		_exit_with_error "Unable to keep the number of commits, so the branch is back at ${old_head}"
	fi

	for index in "${!old_commits[@]}"
	do
		local expected_hash=$(_get_message_hash "${old_commits[${index}]}")
		local target_index

		for target_index in "${!targets[@]}"
		do
			if [[ ${targets[${target_index}]} == ${old_commits[${index}]} ]]
			then
				expected_hash=$(git stripspace < "${message_files[${target_index}]}" | git hash-object --stdin)
			fi
		done

		if [[ $(_get_message_hash "${new_commits[${index}]}") != ${expected_hash} ]]
		then
			_restore_head "${old_head}"

			_exit_with_error "Unable to give ${old_commits[${index}]} its expected message, so the branch is back at ${old_head}"
		fi

		echo "$(git rev-parse --short "${old_commits[${index}]}") -> $(git rev-parse --short "${new_commits[${index}]}")"
	done
}

function _scan {
	if [ ${#} -eq 0 ]
	then
		_exit_with_error "Usage: wording_gate.sh scan <file> [<file> ...]"
	fi

	local blocked=0
	local file

	for file in "${@}"
	do
		local path=$(_get_path "${file}")

		if [[ ! -r ${path} ]]
		then
			_exit_with_error "Unable to read ${file}"
		fi

		local hits=$(_get_scanned_text "${path}" | _find_blocked_words)

		if [[ -n ${hits} ]]
		then
			echo "Blocked: ${file} holds ${hits}"

			blocked=1
		fi
	done

	return "${blocked}"
}

function _set_up_blocked_word_patterns {
	_BLOCKED_WORD_ARGUMENTS=()

	local pattern

	while IFS= read -r pattern
	do
		_BLOCKED_WORD_ARGUMENTS+=(--regexp "(^|[^[:alnum:]_])_*(${pattern})_*([^[:alnum:]_]|$)")
	done < <(_get_blocked_word_patterns)

	if [[ $(echo "LPD-1 Fix the XSS filter of CVE-2026-0001" | _find_blocked_words) != "\"CVE-2026-0001\", \"XSS\"" ]]
	then
		_exit_with_error "Unable to find a blocked word in a test text, so the tools on this system do not run the check as expected. The gate stops rather than let every text through."
	fi
}

function _set_up_commits {
	_BRANCH=$(git symbolic-ref --quiet --short HEAD) || _exit_with_error "Unable to find the branch, since HEAD is detached"

	_COMMITS=()

	if _is_outside_gate
	then
		return
	fi

	_set_up_excludes

	local commits

	commits=$( \
		git rev-list \
			--first-parent \
			--no-merges \
			--reverse \
			HEAD \
			--not \
			"${_EXCLUDES[@]}" \
			--remotes="${_REMOTE}") || _exit_with_error "Unable to list the commits the branch adds"

	_COMMITS=(${commits})
}

function _set_up_excludes {
	_EXCLUDES=()

	local forward_target=brianchandotcom/liferay-portal
	local repository=liferay/liferay-portal

	if [[ -n $(_get_remote liferay/liferay-portal-ee) ]]
	then
		if [[ $(_get_remote liferay/liferay-portal-ee upstream) == upstream ]] ||
		   [[ -z $(_get_remote liferay/liferay-portal) ]]
		then
			forward_target=brianchandotcom/liferay-portal-ee
			repository=liferay/liferay-portal-ee
		fi
	fi

	local remote

	if git remote get-url upstream &> /dev/null
	then
		remote=upstream
	else
		remote=$(_get_remote "${repository}")
	fi

	local master_ref=refs/heads/master

	if [[ -z ${remote} ]]
	then
		echo "No remote points at ${repository}, so the commits are taken against the local master" >&2
	else
		master_ref="refs/remotes/${remote}/master"

		if ! git fetch \
				--no-tags \
				--quiet \
				"${remote}" \
				"+refs/heads/master:${master_ref}"
		then
			echo "Unable to fetch master from ${remote}, so the commits are taken against the master fetched last" >&2
		fi
	fi

	local master_sha

	master_sha=$(git rev-parse --verify "${master_ref}^{commit}" 2> /dev/null) || _exit_with_error "Unable to find ${master_ref}"

	_EXCLUDES+=("${master_sha}")

	local forward_remote=$(_get_remote "${forward_target}")

	if git fetch \
			--no-tags \
			--quiet \
			"${forward_remote:-https://github.com/${forward_target}.git}" \
			master 2> /dev/null
	then
		_EXCLUDES+=("$(git rev-parse FETCH_HEAD)")
	else
		echo "Unable to fetch ${forward_target}, so the list may hold commits that only it has" >&2
	fi
}

main "${@}"