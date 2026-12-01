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

	if [[ ! -z ${session_file} ]]
	then
		main_tokens=$(_sum_tokens < "${session_file}")
		minutes=$(jq --slurp 'map(.timestamp // empty | sub("\\.[0-9]+Z$"; "Z") | fromdateiso8601) | (now - min) / 60 | round' "${session_file}")
		model=$(jq --slurp 'map(select(.type == "assistant") | .message.model) | last' "${session_file}")
		subagent_tokens=$(cat "$(dirname "${session_file}")/${CLAUDE_CODE_SESSION_ID}/subagents"/*.jsonl 2> /dev/null | _sum_tokens)
	fi

	local reviewer_tokens=null

	if ls build/pr-check/pr-reviewer/*.json > /dev/null 2>&1
	then
		reviewer_tokens=$(jq --slurp 'map(.tokens.input + .tokens.cache_write + .tokens.cache_read) | add' build/pr-check/pr-reviewer/*.json)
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

function _sum_tokens {
	jq --slurp 'map(select(.type == "assistant" and (.requestId // .message.id)) | {key: (.requestId // .message.id), value: .message.usage}) | from_entries | map(.input_tokens + .cache_creation_input_tokens + .cache_read_input_tokens) | add // 0'
}

main "${@}"