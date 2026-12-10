# 909: Separate Logical Groups With Blank Lines

A blank line marks the boundary of a logical group; the statements inside a group read as one step. Statements that already form one step (parallel declarations, parallel assertions on parallel results, a run of setter calls on one receiver, consecutive calls to the same helper that set up the same fixture, such as two `mockFoo(registry, ...)` calls, independent permission or guard checks at the top of a method) sit on adjacent lines with no blank line between them, and within the group the order is deterministic: alphabetical, argument order, or call order, per rules 201 and 202. When statements cannot be ordered, split them into separate groups with a blank line so the reader knows the order is intentional rather than arbitrary. When one setup block finishes (configuring a context object, stubbing a service, building a fixture), a single blank line closes it so the next block reads as a new paragraph.

This rule and rule 203 divide the work: rule 203 sets a declaration off from the statement that consumes it with a blank line, so the declaration and its use form two short paragraphs, while this rule keeps sibling statements of the same kind together inside one paragraph. Two parallel declarations are therefore adjacent, and the blank line comes after the pair, before the first statement that uses either of them. A wrapping declaration is not a parallel declaration: in a rule 203 burrito, including a mock whose stub returns the value that looks up another mock, the declaration of the outer object and the declaration of the object it wraps are separate paragraphs, so the blank line between them stays. Two mock declarations in a row are such a burrito, not a parallel pair, whenever a later stub links them: the first mock's stub returns the second mock, or returns the ID that a service stub turns into the second mock. Before calling two adjacent mock declarations parallel, read the stubs below them. Where the source formatter's own blank line checks disagree with either rule, the formatter wins.

The formatter requires one blank line this rule would otherwise remove. Checkstyle's `MissingEmptyLineCheck` demands a blank line after the statement that references a local variable for the last time ("There should be an empty line before line N, as we finished referencing variable X"), so two sibling assertions, setter calls, or declarations stay apart when the first one holds the last reference to a local.

**Rationale:** Blank lines are the only paragraph marks Java gives a method body. Used consistently they let a reader see the shape of the method (setup, action, assertions) before reading a word of it, and they encode which statements belong together. A blank line inside a pair that reads as one step breaks the pair into two unrelated thoughts; a missing blank line between two setup blocks runs two thoughts together.

A violation is a blank line between two statements that form one step (paired declarations, paired assertions on parallel values, consecutive setter calls on one object, consecutive permission checks whose order does not matter), the absence of a blank line where one logical setup block ends and the next begins, a group of unrelated statements packed together in no order the reader can verify, or a blank line left behind when a change removes the `if` or loop that used to separate two statements of one step. Never flag a blank line that follows a statement holding the last reference to any local variable, even between two parallel assertions or setter calls: the source formatter fails the build without it. In the example below, `Assert.assertEquals(sourceFileEntry.getTitle(), targetFileEntry.getTitle())` is the last statement that references `sourceFileEntry`, so the blank line before `_assertStatus(targetFileEntry, ...)` is required. The same holds between parallel declarations: below, `objectEntryAA2` holds the last reference to `objectFieldName`, so `objectEntryAA3` stays apart from the pair. Do not flag a blank line between a declaration and its first use, or between a wrapping declaration and the declaration of the object it wraps, such as `Foo foo = Mockito.mock(Foo.class);` above `Bar bar = Mockito.mock(Bar.class);` when the stubs return `bar` from a `foo` value, both of which rule 203 requires, a blank line between consecutive `ReflectionTestUtil.setFieldValue` injections into a test subject, which rule 203 also requires because each injection is its own paragraph, a blank line after a wrapper declaration (rule 203), which includes a local declared with a default value that a later `if` reassigns, such as `String key = "x";` followed by `int status = ...;` and an `if (status ...)` that sets `key`, or spacing the source formatter produced.

```java
_assertStatus(sourceFileEntry, WorkflowConstants.STATUS_DRAFT);
Assert.assertEquals(sourceFileEntry.getTitle(), targetFileEntry.getTitle());

_assertStatus(targetFileEntry, WorkflowConstants.STATUS_APPROVED);
```

```java
ObjectEntry objectEntryAA1 = _addObjectEntry(
	objectDefinitionAA, Map.of(objectFieldName, objectEntryA1.getObjectEntryId()));
ObjectEntry objectEntryAA2 = _addObjectEntry(
	objectDefinitionAA, Map.of(objectFieldName, objectEntryA2.getObjectEntryId()));

ObjectEntry objectEntryAA3 = _addObjectEntry(objectDefinitionAA, Map.of());
```

**Example:** `Foo first = create("first");` and `Foo second = create("second");` lost the blank line between them, two `Assert.assertEquals` calls on `alpha` and `beta` did the same, and a blank line was added between the last setter on `foo` and the `Bar` declaration that starts the next block, while the blank line between `Bar bar = new Bar();` and its first setter stays, per rule 203. In https://github.com/brianchandotcom/liferay-portal/commit/5abb796e27f21c6f1d21d40f85ae8ee598553f0c Brian Chan removed the blank line between two consecutive `mockDeployedFile(hashedFilesRegistry, ...)` calls, left over after the `if` around the second call was removed. Commit `0a47aec` (LPD-116133, from BChan #188172) sorted two independent permission checks per rule 202 and dropped the blank line between them. Brian Chan added the blank line that rule 203 requires between two mock declarations in commit `e08301f9781a0` (`HTTPRequestNodeExecutorTest`), where the `kaleoTransition.getTargetKaleoNode()` stub returns `targetKaleoNode`, and in commit `f22f5c1e8d34d` (`EditAgentDefinitionDisplayContextTest`), where the `accountEntry.getAccountEntryGroupId()` stub returns the ID that `_groupLocalService.getGroup` turns into `group`.

```diff
 Foo first = create("first");
-
 Foo second = create("second");
```

```diff
 Assert.assertEquals("alpha", alpha.getName());
-
 Assert.assertEquals("beta", beta.getName());
```

The blank line below stays, because the first assertion holds the last reference to `externalReferenceCode`:

```java
Assert.assertEquals(
	externalReferenceCode,
	LayoutPageTemplateEntryUtil.getScopeERC(_designLibraryGroup));

Assert.assertEquals(
	StringPool.BLANK, LayoutPageTemplateEntryUtil.getScopeERC(null));
```

```diff
 foo.setAlpha(alpha);
 foo.setBeta(beta);
+
 Bar bar = new Bar();

 bar.setGamma(gamma);
```

```diff
-_ddmTemplateModelResourcePermission.check(
-	getPermissionChecker(), sourceTemplate, ActionKeys.VIEW);
-
 _ddmPermissionSupport.checkAddTemplatePermission(
 	getPermissionChecker(), sourceTemplate.getGroupId(),
 	sourceTemplate.getClassNameId(),
 	sourceTemplate.getResourceClassName());
+_ddmTemplateModelResourcePermission.check(
+	getPermissionChecker(), sourceTemplate, ActionKeys.VIEW);
```