# 115: Name Shell Scripts With Underscores

Separate the words in the name of a shell script with underscores, as in `run_on_boot.sh` and `wait_for_elasticsearch.sh`, never with hyphens, as in `wait-for-elasticsearch.sh`. This holds for every `*.sh` file in the repository, wherever it lives. The one exception is `workspaces/**/scripts/bootstrap/post-start.sh`, which the `start.sh` beside it sources by that name, so it keeps its hyphen.

Fix a violation by renaming the file with `git mv` to the same words joined by underscores, and by replacing the old name in every file that refers to it, such as Helm templates and values, Terraform, Go code, and other scripts, found with `git grep --cached` for the old file name. Use `git mv` rather than `mv`, so the new path is staged together with the removal of the old one; a plain `mv` leaves the new path untracked, and a commit made with `git add --update` drops it.

**Rationale:** Underscores are the form nearly every shell script in the repository already takes, and they match how the same scripts name their functions and variables. One separator lets a reader, a listing of `git ls-files '*.sh'`, and a template that calls a script all expect the same name, so nobody has to check which form a directory happens to follow before naming or calling a script.

A violation is a `*.sh` file that the diff adds, or renames to, a name with a hyphen in it, which the diff shows under a `new file` or `rename to` header, other than a file at `workspaces/**/scripts/bootstrap/post-start.sh`. Do not flag a hyphen in a directory name, such as `installer-ami` or `liferay-subchart-backup-restore`, a script without the `.sh` extension, or an existing script that the diff only edits.

**Example:** https://github.com/brianchandotcom/liferay-portal/pull/188129, Brian Chan listed the shell scripts under `cloud`, pointed at `terraform/aws/installer-ami/run_on_boot.sh` as the form they are all supposed to take, and asked for `x_y_z.sh` and not `x-y-z.sh`.

```diff
-foo/scripts/wait-for-bar.sh
+foo/scripts/wait_for_bar.sh
```

```diff
 initScripts:
-  -   wait-for-bar.sh
+  -   wait_for_bar.sh
```