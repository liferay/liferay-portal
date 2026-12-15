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
		local runner_file
		local start

		_init_run "${session_file}" "pr-check run $(cat build/pr-check/run-id.txt)"

		if [[ ! -z ${start} ]]
		then
			main_tokens=$(jq --arg start "${start}" --compact-output 'select(.timestamp >= $start)' "${runner_file}" | _sum_tokens)
			minutes=$(jq --arg start "${start}" --null-input '(now - ($start | sub("\\.[0-9]+Z$"; "Z") | fromdateiso8601)) / 60 | round')
			model=$(jq --arg start "${start}" --slurp 'map(select(.type == "assistant" and .timestamp >= $start) | .message.model) | last' "${runner_file}")
			subagent_tokens=$(_sum_subagent_tokens "${session_file}" "${runner_file}" "${start}")
		fi
	fi

	jq \
		--arg sha "$(git rev-parse HEAD)" \
		--arg skill "$(find "${skill_dir}" -type f -print0 | LC_ALL=C sort --zero-terminated | xargs --null cat | git hash-object --stdin)" \
		--argjson main "${main_tokens}" \
		--argjson minutes "${minutes}" \
		--argjson model "${model}" \
		--argjson reviewer "$(find build/pr-check/pr-reviewer -name "*.json" -newer build/pr-check/run-id.txt -exec cat {} + 2> /dev/null | jq --slurp 'map(.tokens.input + .tokens.cache_write + .tokens.cache_read) | add')" \
		--argjson subagents "${subagent_tokens}" \
		--compact-output \
		--null-input \
		'{minutes: $minutes, model: $model, sha: $sha, skill: $skill, tokens: {main: $main, reviewer: $reviewer, subagents: $subagents}}' > build/pr-check/run.json || exit 1
}

function _init_run {
	local candidate_file

	read -r start runner_file < <(
		for candidate_file in "${1}" "${1%.jsonl}/subagents"/agent-*.jsonl
		do
			grep --fixed-strings --no-messages --quiet -- "${2}" "${candidate_file}" || continue

			jq \
				--arg file "${candidate_file}" \
				--arg line "${2}" \
				--raw-output \
				--slurp \
				'. as $rows | (map(select(.type == "user") | {id: (.message.content | arrays | .[] | select(.type == "tool_result" and (tostring | contains($line))) | .tool_use_id), timestamp}) | first // empty) as $result | $rows | map(select(.type == "assistant" and any(.message.content[]?; .id? == $result.id))) | first // empty | "\($result.timestamp) \(.timestamp) \($file)"' \
				"${candidate_file}"
		done | LC_ALL=C sort | head --lines=1 | cut -d " " -f 2-
	)
}

function _sum_subagent_tokens {
	local runner_id

	if [[ ${2} != ${1} ]]
	then
		runner_id=$(basename "${2}" .jsonl | sed "s/^agent-//")
	fi

	local agent_file

	for agent_file in "${1%.jsonl}/subagents"/agent-*.jsonl
	do
		[ -f "${agent_file%.jsonl}.meta.json" ] || continue

		[[ $(jq --raw-output '.parentAgentId // empty' "${agent_file%.jsonl}.meta.json") == ${runner_id} ]] || continue

		[[ ! $(jq --raw-output --slurp 'map(.timestamp // empty) | min // empty' "${agent_file}") < ${3} ]] || continue

		cat "${agent_file}"
	done | _sum_tokens
}

function _sum_tokens {
	jq --slurp 'map(select(.type == "assistant" and (.requestId // .message.id)) | {key: (.requestId // .message.id), value: .message.usage}) | from_entries | map(.input_tokens + .cache_creation_input_tokens + .cache_read_input_tokens) | add // 0'
}

main "${@}"