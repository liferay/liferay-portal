# Permission Check Coverage

Lists each method that the branch adds or changes and that works with a permission, so that the reader confirms that the permission check covers the entry of the method. A permission check covers an entry when it gets that entry, or its key, and takes the company of the entry into account. A check that covers its entry needs no second comparison of the company next to it. When the method also gets a site, it has to refuse an entry of another site as well. The scan picks the methods and the reader judges them because no pattern tells a check that covers its entry from one that does not.

## Match

`\.java$ &! (^(modules/third-party|portal-test|workspaces)/|(^|/)(test|testIntegration)/|-test(-util)?/)`

The match leaves out `modules/third-party`, whose sources follow their upstream projects, `workspaces`, and tests.

## Command

This check is static and needs no build. It asks Git for the whole members around each change and prints every member that contains `ermission` or `RoleCollection` and every member of a REST resource or an MVC command that calls a local service. For a new class, it prints the class once. It leaves out generated classes and fields.

Each finding prints as `<path>:<line>: <first line of the method>`, followed by ` (removed)` when the branch removes that line, or as `<path>: new class`.

```bash
MEMBER='^	(abstract|default|final|private|protected|public|static|synchronized) '

SCAN='
	function endMember() {
		if (created) {
			return
		}

		if (changed && mentioned && name && (name !~ /^[^(]*[=;]/)) {
			print path ":" row ": " name
		}

		changed = 0
		mentioned = 0
		name = ""
	}

	/^new file mode / {
		created = 1
	}

	/^@@ / {
		endMember()

		annotated = 0

		split(substr($3, 2), range, ",")

		line = range[1]

		next
	}

	!line {
		next
	}

	{
		text = substr($0, 2)

		if (text ~ /^\t@/) {
			if (!annotated) {
				endMember()
			}

			annotated = 1
		}
		else if (text ~ member) {
			if (!annotated) {
				endMember()
			}

			annotated = 0
			name = substr(text, 2) (/^-/ ? " (removed)" : "")
		}

		if (/^[-+]/ && !changed) {
			changed = 1
			row = line
		}

		if ((text ~ /^[^i].*(ermission|RoleCollection)/) || ((path ~ /(MVC[A-Za-z]*Command|ResourceImpl)\.java$/) && (text ~ /LocalService\./))) {
			mentioned = 1
		}

		if (!/^-/) {
			line++
		}
	}

	END {
		endMember()

		if (created && mentioned) {
			print path ": new class"
		}
	}
'

FINDINGS=$(
	bash "${SKILL_DIR}/select_paths.sh" "${MERGE_BASE}" "${VALIDATION_FILE}" | while IFS= read -r FILE
	do
		[[ -f ${FILE} ]] || continue

		command grep --fixed-strings --quiet ' * @generated' "${FILE}" && continue

		git \
			-c core.attributesFile=<(echo '*.java diff=member') \
			-c diff.member.xfuncname="${MEMBER}.*" \
			diff \
			--function-context \
			--no-color \
			--no-ext-diff \
			--no-renames \
			"${MERGE_BASE}...HEAD" \
			-- \
			"${FILE}" | \
			awk -v member="${MEMBER}" -v path="${FILE}" "${SCAN}"
	done
)

printf '%s' "${FINDINGS}"
```

**Judge this from `${FINDINGS}` and never from the exit status**, which carries no verdict in either direction. The loop's status is whatever its last iteration happened to leave behind, so a clean branch can exit nonzero and a branch with findings can exit zero.

Run the command from `${REPO_ROOT}`, with the branch checked out and the working tree clean. The command names every path from the repository root, so from any directory below it, no path matches and the check passes without reporting anything.

When `${FINDINGS}` is empty, the branch changes no method that works with a permission, so the validation passes.

Otherwise, read each listed method and each new class as a whole, together with the methods it calls in the same class. When one mechanical change, such as a rename, produces the lines, judge the change once and read only the methods where it touches a check or a value that a check gets. Answer three questions for each method. An answer of no is a finding.

**Company: Is an entry of another company refused?** Assume an entry whose `getCompanyId()` differs from `permissionChecker.getCompanyId()` and a user who is not an omniadmin, once as an administrator, once as a plain user, and once as a guest. Follow the method until it answers yes or does its work. These take the company of the entry into account:

- A comparison of `<entry>.getCompanyId()` that comes before the first yes, or an entry that was read with the company of the permission checker.
- A permission class that gets the entry itself or its own key and refuses an entry of another company. Open the class to confirm it.
- `hasPermission` on the permission checker with the site of the entry, the name, and the key of the entry itself. The site decides which company counts. Without a site, when it is `null` or 0, the company of the user counts and an administrator gets a yes for every key.
- `isCompanyAdmin(<entry>.getCompanyId())`, or a site or organization role in the site or organization of the entry.

These do not:

- A comparison of two companies when neither is the company of the entry.
- A permission check of something else, such as the site, the account, or another entry of the request.
- A permission class that gets only the key of a related entry, such as the account of a discount. That key can be 0 for every account or for none, and then the answer is about the company of the user. It counts only when the service that writes the key refuses 0.
- A property of the entry, such as its status, its type, or whether it is a default, or an action that is open to everybody.
- The answer of a service or a registry that does not look at the company, including a yes when it finds nothing.
- `hasPermission` or a permission class with a constant key such as 0, because that answer is about the company of the user.
- `isCompanyAdmin()`, or a role in a site that is a parameter of its own.

**Site: Is an entry of another site refused?** Ask this only when the method gets a site and an entry. A query with the site refuses such an entry, and so does a comparison of `<entry>.getGroupId()` with the site, in the method itself or in the local service that gets both. `ModelResourcePermissionUtil.check` and `contains` do not, because they use the site only when the key is 0. A permission check of the site alone does not either.

**Entry: Does the check get the entry?** Ask this for a service method, a REST resource, or an MVC command that takes the ID of an entry. A portlet permission with a site, with 0, or with `null` says nothing about the entry. A REST resource or an MVC command that hands the ID to a remote service has its check there and one that hands it to a local service needs its own.

A name that carries the ID of a row, such as `com.liferay.object#<objectDefinitionId>`, is an entry as well, so a class that gets only the name still needs the company of that row.

A method is fine when it handles no entry, such as a control panel entry that decides whether a menu item shows, when it compares the user with the owner, the assignee, or the recipient of the entry, or when the entry belongs to every company on purpose and the condition names that case.

Each finding fails the validation. Give the permission check the entry and close the gap in the permission class when the class is where the answer comes from. Do not compare the company a second time next to a check that covers the entry. Compare the site after the permission check. An entry of another company throws a `PrincipalException`, and an entry of another site throws the `NoSuch` exception of its model:

```java
if ((<entry>.getCompanyId() != permissionChecker.getCompanyId()) &&
	!permissionChecker.isOmniadmin()) {

	return false;
}
```

```java
_<entry>ModelResourcePermission.check(
	getPermissionChecker(), <entry>, ActionKeys.UPDATE);

if (<entry>.getGroupId() != groupId) {
	throw new NoSuch<Entry>Exception("{<entry>Id=" + <entry>Id + "}");
}
```

```java
_portletResourcePermission.check(
	getPermissionChecker(), <entry>, <Entry>ActionKeys.MANAGE_<ENTRIES>);
```

Report the message below to the developer with one row for each finding and return it as the failure note.

```markdown
**A permission check does not cover its entry.** Give the check the entry itself, so that the company of the entry counts in the answer, and compare the site of the entry when the method names one. For additional questions, use #t-core-infrastructure on Slack.

| File | Line | Method | Not Covered |
| --- | --- | --- | --- |
| <file> | <line> | <method> | <company, site, or entry, and for which user> |
```

## Time Estimate

~1-5 sec for the command (static, no build), plus reading each method it prints.