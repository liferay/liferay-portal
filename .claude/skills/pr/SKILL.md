---

allowed-tools: [Agent, Bash, Glob, Grep, Read, Skill]
argument-hint: "[optional target-org/repo, message hint, --skip-pr-check, or --skip-pr-reviewer <reason>]"
description: Create a GitHub PR for the current branch. Use when the user asks to create a PR, send a PR, or invokes /pr.
name: pr

---

# Create a Pull Request

Create a GitHub PR for the current branch, transition the linked Jira tickets to review, and record the PR URL on those tickets.

## Repository Settings

The base branch is `master` in `liferay/liferay-portal`, and `master` or `master-private` in `liferay/liferay-portal-ee`. Take both from the `pr-check` run: its `set_up_branch.sh` prints them as `BASE_BRANCH` and `REPOSITORY`, after picking them from the remotes and the history of the branch as its **Repository Settings** describe. When `pr-check` was skipped, pick them by the same rules, since `master` alone does not say which repository the branch belongs to.

Below, `${BASE_BRANCH}` stands for that base branch, and `<repository>` stands for that repository without its organization, such as `liferay-portal`.

## Preconditions

- At least one commit adds tests. When none do, ask the user for a rationale and refuse to proceed without one. The only exceptions are PRs with no code changes (e.g., language key updates or markdown changes).

- The current branch is a development branch, not `${BASE_BRANCH}` or any other protected branch.

- The `pr-check` skill must pass. Skip only when `${ARGUMENTS}` contains `--skip-pr-check`. A skip requires a reason: take it from the text following the flag when present, otherwise prompt the user for one. The reason is recorded in the **PR Check** section, which is written for a skip rather than omitted. When `${ARGUMENTS}` contains `--skip-pr-reviewer`, pass the flag and the text following it to `pr-check`, which skips only its PR Reviewer validation.

## Input

### Branch

The current Git branch must contain the commits ready to ship.

### Jira Tickets

A branch may span more than one ticket. Resolve the **ticket set** — every ticket the PR touches.

The ticket key follows the pattern `LPD-12345`, `LCD-12345`, `LRCI-1234`, and similar forms (uppercase letters, hyphen, digits).

Collect every distinct ticket key from the subjects of the branch's commits relative to `${BASE_BRANCH}`. Each subject is prefixed with its ticket (`LPD-12345 <subject>`); extract every distinct key, in commit order (oldest first). When no commit carries a ticket, prompt the user for one.

Fetch the summary, security level, labels, and links of each ticket in the set once the set is resolved, for **Security Mode** and for the wording check under **Pull Request**, but never its description, which for a security ticket usually holds the reproduction. Never change a ticket here. When a fetch fails, name the ticket that went unchecked, and ask the user whether the branch is a security change.

### Security Mode

A security change must not stand out on the public pull request. Its title, body, and commit messages read like any other change to the same code, and the details of the vulnerability stay in the private ticket. Decide on every run whether the branch is a security change, and treat it as one, without asking the user, when either of these holds:

- A commit message on the branch names a vulnerability, or the commit message report from `pr-check` flagged or noted it.
- A ticket in the set has a security level, a label, or a link that marks it as a security finding, or a summary that describes a vulnerability.

When neither holds but the diff adds or changes a permission or access check, input validation, escaping or sanitization, path handling, deserialization, or token or CSRF handling, ask the user whether the branch is a security change, since routine work touches this code too. Ask as well when in doubt. A false positive costs only a plainer description, while a miss can publish the details. Tell the user that security mode is on and which of these set it, and never say so in the PR.

### Target Repository

The target repository defaults to `<fork-owner>/<repository>`. When `${ARGUMENTS}` names a different `org/repo`, use that; when it matches an alias below, expand the alias; otherwise, ask the user to choose `<fork-owner>` from the teams below, leaving out any team that has no fork of `<repository>`:

- `liferay-ac`
- `liferay-appsec`
- `liferay-bpm`
- `liferay-commerce`
- `liferay-content-management`
- `liferay-core-infra`
- `liferay-database-infra`
- `liferay-devtools`
- `liferay-frontend`
- `liferay-headless`
- `liferay-page-management`
- `liferay-platform-experience`
- `liferay-search`
- `liferay-site-management`

When **Repository Settings** resolve to `master` in `liferay/liferay-portal-ee`, the target repository defaults to `liferay/liferay-portal-ee` instead. Ask the user to choose one or more of the teams above as reviewers, unless the user already named them, and present the target repository together with the title and body. When the user asks to send to a team's repository, use `<team>/<repository>`.

When the `pr-check` run reports that the branch sits on the forward target and `${ARGUMENTS}` names no repository, use the forward target instead of asking.

The following short aliases resolve to a target repository:

- `brian` → `brianchandotcom/<repository>`

The PR head is `<github-username>:<branch-name>` (the GitHub username is read from the user's `origin` remote URL — for example, `git@github.com:brianchandotcom/liferay-portal.git` yields `brianchandotcom`), and the base is `${BASE_BRANCH}`.

## Expected Output

### Pushed Branch

Push the current branch to the user's remote when it has not been pushed yet or when new local commits exist. Push only after the user approves the title and body, since a reword under **Pull Request** changes the commits.

### Pull Request

The title is concise (under 72 characters) and prefixed with the key of the first ticket in the set:

```
LPD-83847 Fix OutOfMemoryError during batch engine import
```

The body follows this format, with one `browse` link per ticket in the set. Include the `Review` line only when the target repository is `liferay/liferay-portal-ee` and the base is `master`, with every reviewing team on it:

```markdown
Review: @<team>

https://liferay.atlassian.net/browse/TICKET-ID-1
https://liferay.atlassian.net/browse/TICKET-ID-2

## What Is Being Fixed

Explain the problem or bug that motivated the change — what was going wrong or what was missing. In security mode, state what the code now does instead, as the paragraphs below explain.

## How It Is Being Fixed

Explain the approach taken across all commits. Describe the key changes and the reasoning behind the approach. Write in plain prose rather than bullet points.

## Why Are There No Tests?

This optional section is only included when the commits do not add any tests. It should contain the rationale provided by the user.

## PR Check

<pr-check Results Summary>

<!-- pr-check {"result": "<state>", "sha": "<tested-SHA>"} -->
```

The **PR Check** section is the Results Summary block emitted by the `pr-check` skill that ran as the precondition — the overall state line, the tested SHA, the table of validations, and every note appended below it, since any row can carry a note, a `PASS` included — pasted verbatim, followed by a hidden marker. The marker is an HTML comment, invisible in rendered Markdown, whose payload is a JSON object of the form `<!-- pr-check {"result": "<state>", "sha": "<tested-SHA>"} -->`, where `<state>` is `success` when the overall state is `PASS` and `failure` when it is `FAIL`, so a run carrying `NO COVERAGE` or `NOT VERIFIED` rows records `success`, and `<tested-SHA>` is the full 40-character SHA from the Results Summary. The webhook reads the `result` and `sha` fields to apply the `pr-check` commit status to that SHA and the `pr-check - <state>` label to the PR, so this skill records no status or label itself.

When `build/test-plan/result.json` exists and its `head` is the tested SHA, add a `Test plan: <count> run, <passed> passed.` line between the Results Summary block and the marker. Leave it out otherwise. Put a blank line before and after it. `<count>` is the number of entries in `tests`. `<passed>` is the number of those entries whose `result` is `passed`.

When `build/pr-check/run.json` exists and its `sha` is the tested SHA, add its `minutes`, `model`, `skill`, and `tokens` fields to the marker, keeping the keys alphabetical, such as `<!-- pr-check {"minutes": 14, "model": "claude-opus-5-5", "result": "success", "sha": "<tested-SHA>", "skill": "<skill-hash>", "tokens": {"main": 895378, "reviewer": 707952, "subagents": 380217}} -->`. Leave them out otherwise. The webhook reads `result`, `sha`, and `skill`, and turns a `success` into a failure when `skill` is missing or matches neither the skill on `master` of the canonical repository nor the skill in the tested commit, so a run with an outdated copy of the skill never passes. The other fields record what the pr-check run alone cost, from `set_up_branch.sh` to `record_run.sh`, as `pr-check/SKILL.md` describes.

When pr-check was skipped via `--skip-pr-check`, still write the section, but as a skip rather than a run. Under the same `## PR Check` heading, the body is a single `**pr-check: SKIPPED** — <reason>` line with no table, and the marker payload adds a `reason` field alongside `result` (set to `skipped`) and the PR head SHA. The JSON object keys are alphabetical (`reason`, `result`, `sha`).

```markdown
**pr-check: SKIPPED** — <reason>

<!-- pr-check {"reason": "<reason>", "result": "skipped", "sha": "<head-SHA>"} -->
```

The webhook applies the status and label when it processes the `pull_request` event for the newly opened PR, so no publish step is needed at creation. Use the `pr-check-publish` skill only to record a later pr-check run on an existing PR.

In security mode, have a subagent write the title and the **What Is Being Fixed** and **How It Is Being Fixed** sections. Give it only the diff, this paragraph, and the titles of the commits that the commit message report from `pr-check` neither flagged nor noted and that the check below would not flag. The tickets, this session, and any flagged or noted title hold the details of the vulnerability, and an instruction to ignore what is already in context is no barrier. It describes the change the way the same diff would read as routine maintenance: the classes and methods it touches, how it changes them, and which test classes it adds, rather than the protection it adds or who may now do what. Under **What Is Being Fixed**, it says what the code now does, never what was wrong before. It takes each verb from the change itself rather than a stock phrase, and keeps every statement true, so that a change in behavior is never called a refactor. It leaves out how the defect could be exploited, what could reach it, what it allowed, any word that labels the change as a vulnerability fix, and any placeholder such as a pointer to the ticket.

Before presenting the title and the body, check them and the summary of each ticket in the set for the details that **Security Changes** in [commit.md](../../rules/commit.md) says to leave out, and suggest a wording for each one that follows that section. In security mode, also flag any sentence that says what was wrong before the change, names a protection the change adds, or says who may now do what. When pr-check was skipped, check the message of every commit on the branch as well. Present the findings with the proposed title and body, together with any commit message report pr-check showed, and say that nothing here blocks the PR and that the user decides. In every mode, never copy a ticket summary into the title or the body. Never change a ticket, since the user changes it in Jira when they agree, and never copy a finding into the PR.

In security mode, also have the same subagent propose a new message, written from the commit's diff alone and never from its current message, for each commit that has not been pushed yet and whose message the commit message report from `pr-check` flagged or noted, or the check above would flag. Reword a commit only once the user approves its new message, keep its tree unchanged, and run pr-check again before creating the PR, since its Results Summary names the SHA it tested. Leave pushed commits as they are.

Use a direct, to-the-point style. Avoid being verbose. Present the proposed title and body to the user before submitting, and proceed once they approve.

Create the pull request with `--body-file`, or with `--body` from a quoted-heredoc variable; either keeps the marker's literal `!` off the command line, where it could otherwise trigger history expansion and corrupt the marker. Use `mktemp` for the file so it stays out of the working tree, and remove it afterward.

```bash
body_file=$(mktemp)

gh pr create \
	--base "${BASE_BRANCH}" \
	--body-file "${body_file}" \
	--head <github-username>:<branch-name> \
	--repo <target-org/repo> \
	--title "<title>"

rm "${body_file}"
```

### Transitioned Jira Tickets

Apply the steps below to **every ticket in the ticket set**, recording the outcome per ticket and continuing on failure.

For each ticket, fetch it (issue type, status, subtasks) and resolve the **target ticket** — the one whose status reflects active work and on which the PR URL is recorded:

| Ticket Type | Target |
| --- | --- |
| Bug (`10004`) | The bug itself |
| Task (`10002`) | Its Technical Task (`10153`) subtask |
| Technical Task (`10153`) | Itself |

When the target is not already in an in-progress status, transition it first:

| Target Type | Destination | Transition ID |
| --- | --- | --- |
| Bug | In Progress | `61` |
| Technical Task | In Progress | `41` |

Then transition it to review:

| Target Type | Destination | Transition ID |
| --- | --- | --- |
| Bug | In Review | `71` |
| Technical Task | In Peer Review | `31` |

When the review transition fails (for example, because the ticket is already in a later status), still proceed to record the PR URL.

Set the **Git Pull Request** field (`customfield_10201`) on the target ticket to the new PR URL.

### Existing Pull Request

This handling applies per target ticket, while recording the PR URL above.

When the **Git Pull Request** field already holds one or more PR URLs, ask the user whether the new PR **supersedes** the existing one or is **added** alongside it.

When the user chooses **supersede**:

1. Overwrite **Git Pull Request** with the new PR URL, dropping the previous value.

1. Add a comment on the previous PR, linking to the new one (for example, `Superseded by <new-pr-url>.`).

1. Close the previous PR when possible. When the user lacks permission to close it directly, add a `ci:close` comment instead, so the CI bot closes it.

When the user chooses **add**:

1. Append the new PR URL to the existing value, separating each URL with a comma and a space.

### Summary

Report back to the user with:

- Each ticket in the set, with its resulting status and link.
- The PR URL.