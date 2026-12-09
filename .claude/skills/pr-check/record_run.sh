#!/usr/bin/env bash

function main {
	local skill_dir

	skill_dir=$(cd "$(dirname "${0}")" && pwd -P)

	cd "$(git rev-parse --show-toplevel)" || exit 1

	local session_file

	session_file=$(find "${CLAUDE_CONFIG_DIR:-${HOME}/.claude}/projects" -maxdepth 2 -name "${CLAUDE_CODE_SESSION_ID:-none}.jsonl" 2> /dev/null | head --lines=1)

	local main_tokens=null
	local minutes=null
	local model=null
	local subagent_tokens=null

	if [[ ! -z ${session_file} ]] && [ -f build/pr-check/run-id.txt ]
	then
		local run_line

		run_line="pr-check run $(cat build/pr-check/run-id.txt)"

		local runner_file

		runner_file=$(_get_runner_file "${session_file}" "${run_line}")

		local start

		if [[ ! -z ${runner_file} ]]
		then
			start=$(_get_start "${runner_file}" "${run_line}")
		fi

		if [[ ! -z ${start} ]]
		then
			main_tokens=$(jq --arg start "${start}" --compact-output 'select(.timestamp >= $start)' "${runner_file}" | _sum_tokens)
			minutes=$(jq --arg start "${start}" --null-input '(now - ($start | sub("\\.[0-9]+Z$"; "Z") | fromdateiso8601)) / 60 | round')
			model=$(jq --arg start "${start}" --slurp 'map(select(.type == "assistant" and .timestamp >= $start) | .message.model) | last' "${runner_file}")
			subagent_tokens=$(_sum_subagent_tokens "${session_file}" "${runner_file}" "${start}")
		fi
	fi

	local reviewer_tokens=null

	if [ -f build/pr-check/run-id.txt ] && [ -d build/pr-check/pr-reviewer ]
	then
		local reviewer_files

		reviewer_files=$(find build/pr-check/pr-reviewer -name "*.json" -newer build/pr-check/run-id.txt)

		if [[ ! -z ${reviewer_files} ]]
		then
			reviewer_tokens=$(echo "${reviewer_files}" | xargs cat | jq --slurp 'map(.tokens.input + .tokens.cache_write + .tokens.cache_read) | add')
		fi
	fi

	jq \
		--arg sha "$(git rev-parse HEAD)" \
		--arg skill "$(find "${skill_dir}" -type f -print0 | sort --zero-terminated | xargs --null cat | git hash-object --stdin)" \
		--argjson main "${main_tokens}" \
		--argjson minutes "${minutes}" \
		--argjson model "${model}" \
		--argjson reviewer "${reviewer_tokens}" \
		--argjson subagents "${subagent_tokens}" \
		--compact-output \
		--null-input \
		'{minutes: $minutes, model: $model, sha: $sha, skill: $skill, tokens: {main: $main, reviewer: $reviewer, subagents: $subagents}}' > build/pr-check/run.json || exit 1
}

function _get_agent_id {
	local file=${1}

	basename "${file}" .jsonl | sed "s/^agent-//"
}

function _get_runner_file {
	local session_file=${1}
	local run_line=${2}

	local candidate_files

	candidate_files=$(
		echo "${session_file}"

		find "${session_file%.jsonl}/subagents" -maxdepth 1 -name "agent-*.jsonl" 2> /dev/null
	)

	local best_file
	local best_timestamp
	local candidate_file
	local timestamp

	while read -r candidate_file
	do
		if ! grep --files-with-matches --fixed-strings -- "${run_line}" "${candidate_file}" > /dev/null
		then
			continue
		fi

		timestamp=$(jq --arg line "${run_line}" --raw-output --slurp 'map(select(.type == "user" and any(.message.content | arrays | .[]; .type == "tool_result" and (tostring | contains($line))))) | first | .timestamp // empty' "${candidate_file}")

		if [[ -z ${timestamp} ]]
		then
			continue
		fi

		if [[ -z ${best_timestamp} ]] || [[ ${timestamp} < ${best_timestamp} ]]
		then
			best_file=${candidate_file}
			best_timestamp=${timestamp}
		fi
	done <<< "${candidate_files}"

	echo "${best_file}"
}

function _get_start {
	local runner_file=${1}
	local run_line=${2}

	jq --arg line "${run_line}" --raw-output --slurp '(map(select(.type == "user") | .message.content | arrays | .[] | select(.type == "tool_result" and (tostring | contains($line))) | .tool_use_id) | first) as $id | map(select(.type == "assistant" and any(.message.content[]?; .id? == $id))) | first | .timestamp // empty' "${runner_file}"
}

function _sum_subagent_tokens {
	local session_file=${1}
	local runner_file=${2}
	local start=${3}

	local runner_id=null

	if [[ ${runner_file} != ${session_file} ]]
	then
		runner_id=$(_get_agent_id "${runner_file}")
	fi

	local agent_files

	agent_files=$(find "${session_file%.jsonl}/subagents" -maxdepth 1 -name "agent-*.jsonl" 2> /dev/null)

	if [[ -z ${agent_files} ]]
	then
		echo 0

		return
	fi

	local agent_file
	local first_timestamp
	local meta_file
	local parent_id

	while read -r agent_file
	do
		meta_file=${agent_file%.jsonl}.meta.json

		if [[ ! -f ${meta_file} ]]
		then
			continue
		fi

		parent_id=$(jq --raw-output '.parentAgentId // "null"' "${meta_file}")

		if [[ ${parent_id} != ${runner_id} ]]
		then
			continue
		fi

		if [[ ${runner_id} == null ]] && [[ $(jq '.spawnDepth' "${meta_file}") != 1 ]]
		then
			continue
		fi

		first_timestamp=$(jq --raw-output --slurp 'map(.timestamp // empty) | min // empty' "${agent_file}")

		if [[ -z ${first_timestamp} ]] || [[ ${first_timestamp} < ${start} ]]
		then
			continue
		fi

		cat "${agent_file}"
	done <<< "${agent_files}" | _sum_tokens
}

function _sum_tokens {
	jq --slurp 'map(select(.type == "assistant" and (.requestId // .message.id)) | {key: (.requestId // .message.id), value: .message.usage}) | from_entries | map(.input_tokens + .cache_creation_input_tokens + .cache_read_input_tokens) | add // 0'
}

main "${@}"