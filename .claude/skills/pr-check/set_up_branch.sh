#!/usr/bin/env bash

function main {
	set -o pipefail

	local skill_dir

	skill_dir=$(cd "$(dirname "${0}")" && pwd -P)

	cd "$(git rev-parse --show-toplevel)" || exit 1

	local base_branch=master
	local forward_target=brianchandotcom/liferay-portal
	local repository=liferay/liferay-portal

	if [[ ! -z $(_get_remote liferay/liferay-portal-ee) ]]
	then
		if git merge-base HEAD master-private > /dev/null 2>&1
		then
			base_branch=master-private
			forward_target=""
			repository=liferay/liferay-portal-ee
		elif [[ $(_get_remote liferay/liferay-portal-ee upstream) == upstream ]] ||
			 [[ -z $(_get_remote liferay/liferay-portal) ]]
		then
			forward_target=brianchandotcom/liferay-portal-ee
			repository=liferay/liferay-portal-ee
		fi
	fi

	local branch

	branch=$(git symbolic-ref --quiet --short HEAD)

	if [[ -z ${branch} ]] || [[ ${branch} == ${base_branch} ]]
	then
		_exit_with_error "\"pr-check\" runs on a feature branch, and \"HEAD\" is ${branch:-detached}."
	fi

	if [[ ! -z $(git status --porcelain) ]]
	then
		_exit_with_error "The working tree is not clean. Commit or remove the changes first."
	fi

	local remote

	if git ls-remote --exit-code --heads upstream "${base_branch}" > /dev/null 2>&1
	then
		remote=upstream
	fi

	if [[ -z ${remote} ]]
	then
		remote=$(_get_remote "${repository}")
	fi

	local base_ref=${base_branch}
	local forward_tip=""

	if [[ -z ${remote} ]]
	then
		if [[ $(git merge-base HEAD "${base_branch}") != $(git rev-parse "${base_branch}") ]]
		then
			_exit_with_error "No remote points at ${repository}, and the branch is not rebased on local ${base_branch}. Rebase it first."
		fi

		echo "No remote points at ${repository}, so the branch was not checked against the latest ${base_branch}."
	else
		if ! git fetch --quiet "${remote}" "${base_branch}"
		then
			_exit_with_error "Unable to fetch ${base_branch} from ${remote}."
		fi

		local worktree

		worktree=$( \
			git worktree list --porcelain | \
				awk -v branch="refs/heads/${base_branch}" '/^worktree / {worktree = substr($0, 10)} $0 == "branch " branch {print worktree}')

		if [[ ! -z ${worktree} ]]
		then
			if ! git -C "${worktree}" merge --ff-only --quiet "${remote}/${base_branch}"
			then
				_exit_with_error "Unable to fast forward ${base_branch} in ${worktree}. Never continue against a stale base."
			fi
		elif ! git fetch --quiet "${remote}" "${base_branch}:${base_branch}"
		then
			_exit_with_error "Unable to fast forward local ${base_branch}. Never continue against a stale base."
		fi

		if [[ ! -z ${forward_target} ]]
		then
			local forward_remote

			forward_remote=$(_get_remote "${forward_target}")

			if git fetch --no-tags --quiet "${forward_remote:-https://github.com/${forward_target}.git}" "${base_branch}" 2> /dev/null
			then
				forward_tip=$(git rev-parse FETCH_HEAD)
			else
				echo "Unable to fetch ${forward_target}, so the branch was not checked against the forward target."
			fi
		fi

		if [[ ! -z ${forward_tip} ]] &&
		   ! git merge-base --is-ancestor "$(git merge-base HEAD "${forward_tip}")" "${remote}/${base_branch}"
		then
			base_ref=${forward_tip}

			echo "The branch sits on ${forward_target}, so the diff is taken against ${forward_tip} and the pull request goes to ${forward_target}."
		fi

		if ! git merge-base HEAD "${base_ref}" > /dev/null
		then
			_exit_with_error "The branch shares no history with ${base_ref}, so it cannot be rebased onto it."
		fi

		local added_commits

		added_commits=$(git rev-list --count "${base_ref}..HEAD")

		if [ ${added_commits} -gt 500 ]
		then
			_exit_with_error "The branch adds ${added_commits} commits over ${base_ref}, so it did not start from ${base_branch}. \"pr-check\" runs only on a branch from ${base_branch}."
		fi

		if ! git rebase --quiet "${base_ref}" > /dev/null 2>&1
		then
			local unmerged_files

			unmerged_files=$(git diff --diff-filter=U --name-only)

			if [[ -z ${unmerged_files} ]]
			then
				git rebase --abort > /dev/null 2>&1

				_exit_with_error "Unable to rebase onto ${base_ref}."
			fi

			echo "Rebasing onto ${base_ref} conflicts in these files, and the rebase is still in progress:" >&2
			echo "${unmerged_files}" >&2
			echo "" >&2
			echo "Resolve the conflicts, run \"git add\" on the files and \"git rebase --continue\", and run \"pr-check\" again. Otherwise run \"git rebase --abort\"." >&2

			exit 1
		fi

		if [[ ! -z ${forward_tip} ]]
		then
			local conflicted_files

			conflicted_files=$(git merge-tree --name-only --write-tree "${forward_tip}" HEAD | sed -e "1d" -e "/^$/,\$d")

			local exit_code=${?}

			if [ ${exit_code} -eq 1 ]
			then
				echo "\"ci:forward\" would refuse this branch. These files conflict with ${forward_tip}:" >&2
				echo "${conflicted_files}" >&2
				echo "" >&2
				echo "These commits of the forward target touched them:" >&2

				echo "${conflicted_files}" | tr "\n" "\0" | xargs --null git log --format="%h %s" "HEAD..${forward_tip}" -- >&2

				echo "" >&2
				echo "Rebase onto ${forward_target}, resolve the conflicts, and run \"pr-check\" again. Then send the pull request to ${forward_target} directly." >&2

				exit 1
			elif [ ${exit_code} -ne 0 ]
			then
				echo "Unable to check whether \"ci:forward\" can merge the branch."
			fi
		fi
	fi

	local skill_hash

	if ! skill_hash=$(bash "${skill_dir}/hash_skill.sh" "${skill_dir}")
	then
		_exit_with_error "Unable to hash the \"pr-check\" skill in ${skill_dir}."
	fi

	if [[ -z ${remote} ]] ||
	   [[ ${skill_dir} != $(pwd -P)/* ]] ||
	   [[ ${skill_hash} != $(bash "${skill_dir}/hash_skill.sh" "${skill_dir}" HEAD) ]]
	then
		local master_skill_hash

		if ! master_skill_hash=$(bash "${skill_dir}/hash_skill.sh" "${repository}" master)
		then
			_exit_with_error "Unable to read the \"pr-check\" skill on \"master\" of ${repository}. Sign in with \"gh auth login\" and run \"pr-check\" again."
		fi

		if [[ ${skill_hash} != ${master_skill_hash} ]]
		then
			_exit_with_error "The \"pr-check\" skill in ${skill_dir} differs from the one on \"master\" of ${repository}. Delete it and copy \".claude/skills/pr-check\" again from the latest \"master\"."
		fi
	fi

	local merge_base

	merge_base=$(git merge-base HEAD "${base_ref}")

	if [[ -z $(git diff --name-only --no-renames "${merge_base}...HEAD") ]]
	then
		_exit_with_error "The branch changes no files, so there is nothing to check."
	fi

	local hidden_files

	hidden_files=$( \
		git diff --name-only --no-renames "${merge_base}...HEAD" | \
			bash "${skill_dir}/find_modules.sh" "${merge_base}" | \
			cut -d " " -f 1 | \
			grep --invert-match "^-$" | \
			sort --unique | \
			xargs --no-run-if-empty git ls-files --directory --exclude-standard --ignored --others -- | \
			git check-ignore --stdin --verbose | \
			grep --extended-regexp --invert-match "^([^/:][^:]*/)?\.gitignore:" | \
			grep --extended-regexp "\.(bnd|cjs|css|ftl|gradle|java|js|json|jsp|jspf|jsx|mjs|properties|sass|scss|ts|tsx|xml)$")

	if [[ ! -z ${hidden_files} ]]
	then
		echo "These source files are hidden from Git by an ignore rule outside the repository, so CI would never see them. Commit or delete each one:" >&2
		echo "${hidden_files}" >&2

		exit 1
	fi

	local build_cache_dir=.gradle/caches/build-cache-1
	local shared_gradle_cache=${SHARED_GRADLE_CACHE:-${HOME}/.liferay/gradle-build-cache}

	mkdir -p .gradle/caches "${shared_gradle_cache}"

	if [[ $(readlink "${build_cache_dir}") != ${shared_gradle_cache} ]]
	then
		if [ -d ${build_cache_dir} ] && [ ! -L ${build_cache_dir} ]
		then
			if ! rsync --archive --exclude="*.lock" --ignore-existing "${build_cache_dir}/" "${shared_gradle_cache}/"
			then
				_exit_with_error "Unable to copy ${build_cache_dir} to ${shared_gradle_cache}."
			fi

			rm -fr "${build_cache_dir}"
		fi

		ln -fns "${shared_gradle_cache}" "${build_cache_dir}"

		echo "Using ${shared_gradle_cache} as the shared Gradle build cache."
	fi

	mkdir -p build/pr-check

	local run_id

	run_id=$(date +%s)-${$}-${RANDOM}

	echo "${run_id}" > build/pr-check/run-id.txt

	echo "pr-check run ${run_id}"

	echo "These are the messages of the commits the branch adds:"

	if ! git log --first-parent --format="commit %h%n%B" --no-merges --no-show-signature --reverse "${merge_base}..HEAD"
	then
		echo "Unable to read the commit messages."
	fi

	echo "BASE_BRANCH=${base_branch}"
	echo "BASE_REF=${base_ref}"
	echo "FORWARD_TIP=${forward_tip}"
	echo "MERGE_BASE=${merge_base}"
	echo "REPOSITORY=${repository}"
	echo "REPO_ROOT=${PWD}"
}

function _exit_with_error {
	echo "${*}" >&2

	exit 1
}

function _get_remote {
	git remote --verbose | \
		grep --extended-regexp "^${2:-[^[:space:]]+}[[:space:]].*[:/]${1}(\.git)? \(fetch\)$" | \
		head --lines=1 | \
		cut -f 1
}

main "${@}"