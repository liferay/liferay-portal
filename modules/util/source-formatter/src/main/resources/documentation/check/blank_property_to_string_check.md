## BlankPropertyToStringCheck

With a blank or null property name (`StringPool.BLANK`, `""`, `(String)null`
or `StringPool.NULL`), `ListUtil.toString(list, property)`,
`ListUtil.toString(list, property, delimiter)`,
`ArrayUtil.toString(array, property)` and
`ArrayUtil.toString(array, property, delimiter)` join `String.valueOf` of each
element. Use `StringUtil.merge` instead. The delimiter can be left out when it
is missing or `StringPool.COMMA`, the default of `StringUtil.merge`.

The calls are reported, not rewritten, because `StringUtil.merge` differs in
two ways that the caller has to accept:

- It returns `null` for a `null` list or array, where `toString` returned an
  empty string.
- The `StringUtil.merge` of `com.liferay.portal.kernel.util.StringUtil` trims
  each value when two or more values are joined. The `StringUtil.merge` of
  `com.liferay.petra.string.StringUtil` does not trim, and has no overload
  without a delimiter, so pass `StringPool.COMMA` when using it.

Calls with a real property name, such as `"descriptiveName"`, are not reported,
and neither are the calls in `ArrayUtilTest` and `ListUtilTest`, which test
`toString` itself.

Calls in comments are reported too, so commented out code and examples do not
keep the old form.

### Example

Instead of:

```java
String groupIdsString = ListUtil.toString(groupIds, StringPool.BLANK);

String organizationTypesString = ListUtil.toString(
    organizationTypes, StringPool.NULL, "', '");
```

We should do:

```java
String groupIdsString = StringUtil.merge(groupIds);

String organizationTypesString = StringUtil.merge(organizationTypes, "', '");
```