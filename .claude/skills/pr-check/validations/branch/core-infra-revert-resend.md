# Core Infra Revert Resend

Flags a branch that resends a change Core Infrastructure reverted: a ticket key that leads a branch commit subject also names a commit by a Core Infrastructure member in the history of the merge base, either a revert of that ticket's commits or a commit under the ticket itself, such as the rework series that replaces a reverted change. A change that Core Infrastructure took back must come back through Core Infrastructure, so a resend passes only when someone in `core-infra.txt` runs pr-check, or when this exact commit is the head of an open pull request on `liferay-core-infra/liferay-portal`, from which Core Infrastructure forwards it with `ci:forward` after the review.

## Match

`.`

## Command

This check is static and needs no build. It takes every ticket key that leads a branch commit subject, such as both keys of `LPD-98545 LPD-98544 Fix the audit screen`, and searches the history of the merge base once for commits whose message names any of those keys. A matching commit is a finding when its subject has one of these forms and its author is a Core Infrastructure member:

- Git's default revert of a commit of the ticket, also behind a new ticket, such as `Revert "LPD-34438 Add optimizer hint"` or `LPD-56081 Revert "LPD-34438 Rename"`.
- A custom revert that names the ticket, such as `LPD-104965 Revert LPD-35723 (1aea67ebe5bb0) "Mute system event during bulk delete"`.
- Any commit under the ticket itself, where the ticket is one of the leading keys of the subject, when someone outside Core Infrastructure opened the ticket: the oldest commit of the history whose subject leads with the ticket has an author email that is not in the list. Core Infrastructure sometimes takes a change back with a rework series under the original ticket, such as `LPD-98545 Remove the per-instance configuration lookups`, and only the title of the pull request says that it reverts. A ticket that Core Infrastructure opened itself is its own work, so its commits under that ticket are not findings, while its explicit reverts of that ticket still are.

The members are listed in `core-infra.txt` next to `SKILL.md`, one per line as `<github-login> <email>`. A commit is by a member when its author email is in the list, which covers every author name a member commits under. A revert by any other email also counts when `gh` resolves the GitHub login of its author on `brianchandotcom/liferay-portal` to a login in the list. When `gh` cannot answer, the email match alone decides. A commit under the ticket itself is matched by email only, so a ticket with a long history by other authors costs no GitHub calls. It uses `command grep` so the subjects are filtered by the system grep rather than the shell's `grep` wrapper, which some environments route to another tool with its own defaults.

```bash
KEYS=$(
	git log --format=%s "${MERGE_BASE}..HEAD" \
		| command grep \
			--extended-regexp \
			--only-matching \
			--regexp='^([A-Z][A-Z0-9]+-[0-9]+( |$))+' \
		| tr ' ' '\n' \
		| command grep \
			--extended-regexp \
			--regexp='^[A-Z][A-Z0-9]+-[0-9]+$' \
		| sort --unique
)

FINDINGS=$(
	if [[ -n ${KEYS} ]]
	then
		GREP_ARGUMENTS=()

		for KEY in ${KEYS}
		do
			GREP_ARGUMENTS+=("--grep=${KEY}([^0-9]|$)")
		done

		COMMITS=$(
			git log \
				"${GREP_ARGUMENTS[@]}" \
				--abbrev=13 \
				--date=short \
				--extended-regexp \
				--format='%h%x09%ad%x09%an%x09%ae%x09%s' \
				"${MERGE_BASE}"
		)

		CORE_INFRA_FILE="${SKILL_DIR}/core-infra.txt"

		EMAILS=" $(cut --delimiter=' ' --fields=2 "${CORE_INFRA_FILE}" | tr '\n' ' ') "
		LOGINS=" $(cut --delimiter=' ' --fields=1 "${CORE_INFRA_FILE}" | tr '\n' ' ') "

		for KEY in ${KEYS}
		do
			OPENER_EMAIL=""

			while IFS=$'\t' read -r COMMIT DATE AUTHOR EMAIL SUBJECT
			do
				if [[ ${SUBJECT} =~ ^([A-Z][A-Z0-9]+-[0-9]+\ )*${KEY}([^0-9]|$) ]]
				then
					OPENER_EMAIL="${EMAIL}"
				fi
			done <<< "${COMMITS}"

			while IFS=$'\t' read -r COMMIT DATE AUTHOR EMAIL SUBJECT
			do
				if [[ ${SUBJECT} =~ Revert\ \"?${KEY}([^0-9]|$) ]]
				then
					if [[ ${EMAILS} == *" ${EMAIL} "* ]]
					then
						echo "${KEY}: ${COMMIT} ${DATE} ${AUTHOR} ${SUBJECT}"
					else
						LOGIN=$(
							gh api \
								"repos/brianchandotcom/liferay-portal/commits/${COMMIT}" \
								--jq '.author.login' 2> /dev/null
						)

						if [[ -n ${LOGIN} ]] &&
						   [[ ${LOGINS} == *" ${LOGIN} "* ]]
						then
							echo "${KEY}: ${COMMIT} ${DATE} ${LOGIN} ${SUBJECT}"
						fi
					fi
				elif [[ ${SUBJECT} =~ ^([A-Z][A-Z0-9]+-[0-9]+\ )*${KEY}([^0-9]|$) ]] &&
					 [[ ${EMAILS} == *" ${EMAIL} "* ]] &&
					 [[ ${EMAILS} != *" ${OPENER_EMAIL} "* ]]
				then
					echo "${KEY}: ${COMMIT} ${DATE} ${AUTHOR} ${SUBJECT}"
				fi
			done <<< "${COMMITS}"
		done
	fi
)

printf '%s' "${FINDINGS}"
```

Run the command from `${REPO_ROOT}`. Git resolves `${MERGE_BASE}` and `HEAD` from the repository of the current directory, so from outside the repository it finds no ticket and the check passes without reporting anything.

The search walks the history once for all keys and keeps the matching commits, newest first, so the last commit that leads with a ticket is the one that opened it. The subjects are tested in the shell rather than with a grep that stops at the first match, so `git log` never ends with `SIGPIPE`, which under `pipefail` would drop the findings that follow. On a current master the search takes about 10 to 25 seconds, plus one GitHub call per revert by an author whose email is not in the list.

When `${FINDINGS}` is empty, the branch resends no change that Core Infrastructure reverted, so the validation passes.

Otherwise, resolve the GitHub login of the person running pr-check with `gh api user --jq '.login'` and check it against the logins in the first column of `core-infra.txt`. The validation passes when that login is in the list. Change the roster in `core-infra.txt`, one member per line, never in this file.

When the login is not in the list, check whether this exact commit is the head of an open pull request on `liferay-core-infra/liferay-portal`. The validation passes when the command below prints the commit.

```bash
HEAD_SHA=$(git rev-parse HEAD)

gh pr list \
	--jq ".[] | select(.headRefOid == \"${HEAD_SHA}\") | .headRefOid" \
	--json headRefOid \
	--limit 1000 \
	--repo liferay-core-infra/liferay-portal \
	--state open
```

The validation fails in every other case, including when `gh` cannot resolve the login or list the pull requests, such as when it is not authenticated, so an unknown initiator never passes. When it fails, report the message below to the developer, with each finding line in `<commits>` and each `@<github-login>` from `core-infra.txt` in `<reviewers>`, and return it as the failure note.

```markdown
**Resending a change that Core Infrastructure reverted requires Core Infrastructure review.** This branch carries tickets whose changes Core Infrastructure reverted or reworked in these commits:

<commits>

Please send this pull request to @liferay-core-infra and request review from <reviewers>; after the review, Core Infrastructure forwards it with `ci:forward`. For additional questions, use #t-core-infrastructure on Slack.
```

## Time Estimate

~10-30 sec (static, no build).