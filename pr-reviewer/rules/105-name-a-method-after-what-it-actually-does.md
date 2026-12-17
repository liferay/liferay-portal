# 105: Name a Method After What It Actually Does

Name a method for the operation it actually performs, not a convenient paraphrase that overstates or misstates it. When a name is not technically accurate, rename it to match the real work, taking the wording from the operation the body carries out, often the call it delegates to. A helper that creates an account entry user relation associates a user, so `_associateUser` is accurate where `_addUserToAccount` is not, since the method never adds a user to an account.

Two consequences follow. A method name begins with a verb — `get`, `set`, `is`, `has`, `add`, `delete`, `verify` — because a method is an action; a noun only name such as `_osgiAware` reads as a field rather than a call, and the boolean form takes `is` or `has` per rule 102, so it is `_isOSGiAware`. And the verb is the one the body performs: a helper whose body destroys an entity through a `delete*` service call is `_delete*`, not `_remove*`, so the helper's verb matches the persistence operation, and its call sites are renamed with it. When a method's name includes the entity that it acts on, the name spells out the entity's full simple class name, prefix included, as rule 103 does for variables: a helper returning a `DLFileEntryType` is `_addDLFileEntryType`, not `_addFileEntryType`, which reads as the kernel `FileEntry`. The same holds for the public methods of a class that manages one type, such as a manager or a service, even though the class name already states the type: a `FooBarManager` has `createFooBar` and `fetchFooBar`, not `createBar` and `fetchBar`. A method that acts on something other than the type, such as `updatePassword`, needs no type name.

**Rationale:** A name that misdescribes the work sends the reader to the wrong mental model and hides what the method really changes, which is worse than a plainer but accurate name. Wording the name from the actual operation keeps it honest and traceable to what the method does.

A violation is a method name that does not match what its body does, a convenient or higher level description where a precise one, drawn from the operation the method performs, would be accurate; a method name with no leading verb; a `_remove*` helper whose body calls a `delete*` service; or a method, whether a private helper or a public method of a manager or a service, whose name drops part of the class name of the entity that it acts on.

**Example:** commit `5b3a53d` renamed the test helper `_addUserToAccount` to `_associateUser`, because the old name was not technically accurate: the method creates an account entry user relation rather than adding a user to an account. A helper that deletes through the service takes the service's verb, and a noun only name gains its verb. In https://github.com/brianchandotcom/liferay-portal/pull/186548 Brian Chan asked to rename `_addFileEntryType` to `_addDLFileEntryType`, "just to not confuse with the FileEntry stuff in kernel". In https://github.com/brianchandotcom/liferay-portal-ee/pull/54159 he asked to rename `fetchKey` to `fetchCaptchaKey` in `CaptchaKeyManager`, and in https://github.com/brianchandotcom/liferay-portal-ee/pull/54253 he pointed at `createKey`, `deleteKey`, and `updateKey` and said, "I gave one example... there are many cases".

```diff
-private void _removeStaleFoos(Map<Long, List<String>> deletedIdsMap)
+private void _deleteStaleFoos(Map<Long, List<String>> deletedIdsMap)
 		throws Exception {

 	for (Foo foo : _getStaleFoos(deletedIdsMap)) {
 		_fooLocalService.deleteFoo(foo);
 	}
 }
```

```diff
-private boolean _osgiAware() {
+private boolean _isOSGiAware() {
 	return _bundleContext != null;
 }
```

```diff
 public interface FooBarManager {

-	public String createBar(long companyId, String name) throws Exception;
+	public String createFooBar(long companyId, String name) throws Exception;

-	public void deleteBar(long companyId, String id) throws Exception;
+	public void deleteFooBar(long companyId, String id) throws Exception;

-	public FooBar fetchBar(long companyId, String id) throws Exception;
+	public FooBar fetchFooBar(long companyId, String id) throws Exception;

 }
```