## BlankPropertyToStringCheck

With a blank or null property name (`StringPool.BLANK`, `""`, `(String)null` or `StringPool.NULL`), `ListUtil.toString(list, property)`, `ListUtil.toString(list, property, delimiter)`, `ArrayUtil.toString(array, property)` and `ArrayUtil.toString(array, property, delimiter)` join `String.valueOf` of each element. Use `StringUtil.merge` instead. The delimiter is left out when it is missing or `StringPool.COMMA`, the default of `StringUtil.merge`.

`StringUtil.merge` differs in two ways:

- It returns `null` for a `null` list or array, where `toString` returned an empty string.
- The `StringUtil.merge` of `com.liferay.portal.kernel.util.StringUtil` trims each value when two or more values are joined. The `StringUtil.merge` of `com.liferay.petra.string.StringUtil` does not trim, and has no overload without a delimiter, so a file that imports it gets an explicit `StringPool.COMMA`.

Calls with a real property name, such as `"descriptiveName"`, are left alone, and so are the calls in `ArrayUtilTest` and `ListUtilTest`, which test `toString` itself.

### Example

Incorrect:

```java
String groupIdsString = ListUtil.toString(groupIds, StringPool.BLANK);

String organizationTypesString = ListUtil.toString(
	organizationTypes, StringPool.NULL, "', '");
```

Correct:

```java
String groupIdsString = StringUtil.merge(groupIds);

String organizationTypesString = StringUtil.merge(organizationTypes, "', '");
```