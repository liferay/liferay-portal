# 116: Prefix a Fully Qualified Type Only in a Class Where Its Name Clashes

When a class must write a type fully qualified because another type of the same simple name is imported, such as the type a REST Builder DTO maps beside the DTO in a `*ResourceImpl`, choose one name for the variables of the fully qualified type and use it in every method of the class. When no method of the class holds a variable of the other type under the plain name, name every variable of the fully qualified type after the type alone, as rule 103 asks. An `ImportUploadResourceImpl` that returns the `ImportUpload` DTO but never holds one in a variable names `com.liferay.exportimport.upload.ImportUpload importUpload`, and a `WorkflowTaskResourceImpl` that never holds a `WorkflowTask` DTO in a variable names `com.liferay.portal.kernel.workflow.WorkflowTask workflowTask`.

When any method of the class holds a parameter, local, or lambda parameter of the other type under the plain name, prefix every variable of the fully qualified type in the class, including those in methods where the other type is not in scope, so that one type keeps one name throughout the class. The prefix names where the fully qualified type comes from:

- A Service Builder entity, a model that a `service.xml` generates, takes `serviceBuilder`, as in `serviceBuilderRole` for `com.liferay.portal.kernel.model.Role`. A class may keep that prefix on a Service Builder entity even where no method holds a DTO variable, as many `*ResourceImpl` classes do.

- Any other type takes the part of its package that sets it apart: `kernel` for a type under `com.liferay.portal.kernel`, as in `kernelComment` for `com.liferay.portal.kernel.comment.Comment`; `oData` for a type under `com.liferay.portal.odata`, as in `oDataFilter`; and `vulcan` for a type under `com.liferay.portal.vulcan`, as in `vulcanField`.

Never prefix a type that Service Builder does not generate with `serviceBuilder`. An API interface such as `com.liferay.portal.kernel.comment.Comment` or `com.liferay.exportimport.upload.ImportUpload` is not a Service Builder entity, even when a Service Builder entity backs its implementation.

**Rationale:** A prefix exists to tell two values with one plain name apart, so in a class where they never meet it adds length and no meaning. Once a class needs the prefix, using it everywhere keeps one name for one type, so the reader never has to check whether `comment` in one method is the same kind of value as `kernelComment` in the next. A prefix that names the wrong origin is worse than none: `serviceBuilderComment` tells the reader to look for a Service Builder entity that does not exist, and it reads as the same kind of value as a real `serviceBuilderObjectEntry` beside it.

A violation is a variable named with `serviceBuilder` whose type is not a Service Builder entity; a class that names variables of one fully qualified type with the prefix in some methods and without it in others; a prefix on a fully qualified type that is not a Service Builder entity in a class where no method holds a variable of the other type under the plain name; or a prefix that does not name the origin of the type, such as `apiComment` or `otherComment`.

**Example:** commit `1b19522f` renamed `serviceBuilderComment` in `CommentResourceImpl` and `ObjectEntryResourceCommentTest`, because `com.liferay.portal.kernel.comment.Comment` is a portal kernel API rather than a Service Builder entity. `CommentResourceImpl` names it `kernelComment` in every method, because four of its public methods and `_updateComment` also hold the `Comment` DTO as `comment`. `ObjectEntryResourceCommentTest` names it `comment`, because none of its methods holds a `Comment` DTO in a variable.

```diff
 public void deleteByExternalReferenceCodeComment(
 		String externalReferenceCode, String commentExternalReferenceCode)
 	throws Exception {

 	ObjectEntry objectEntry = _getObjectEntry(externalReferenceCode, null);

-	com.liferay.portal.kernel.comment.Comment serviceBuilderComment =
-		_fetchComment(
-			_className, objectEntry.getId(), commentExternalReferenceCode,
-			_getNonzeroGroupId(objectEntry.getId()));
+	com.liferay.portal.kernel.comment.Comment kernelComment = _fetchComment(
+		_className, objectEntry.getId(), commentExternalReferenceCode,
+		_getNonzeroGroupId(objectEntry.getId()));
```

```diff
 public Comment putByExternalReferenceCodeComment(
 		String externalReferenceCode, String commentExternalReferenceCode,
 		Comment comment)
 	throws Exception {

 	...

-	com.liferay.portal.kernel.comment.Comment serviceBuilderComment =
-		_fetchComment(
-			_className, objectEntry.getId(), commentExternalReferenceCode,
-			groupId);
+	com.liferay.portal.kernel.comment.Comment kernelComment = _fetchComment(
+		_className, objectEntry.getId(), commentExternalReferenceCode,
+		groupId);

-	if (serviceBuilderComment != null) {
-		return _updateComment(comment, serviceBuilderComment);
+	if (kernelComment != null) {
+		return _updateComment(comment, kernelComment);
 	}
```