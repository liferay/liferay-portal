# 308: Chain Objects.equals for a Few Literals

To test a value against a small fixed set of literals, chain `Objects.equals` calls, as in `Objects.equals(value, "a") || Objects.equals(value, "b")`, rather than building an array only for the check, as in `ArrayUtil.contains(new String[] {"a", "b"}, value)`. Rule 303 still applies when the array already exists, such as a field, a constant, or a parameter.

**Rationale:** An inline array allocates on every call only to be discarded, which is the same waste rule 303 removes from `Arrays.asList(array).contains(value)`. A chain of `Objects.equals` calls names each accepted value at the point of the check, with no allocation and no extra utility in the way.

A violation is `ArrayUtil.contains`, `Arrays.asList(...).contains`, `List.of(...).contains`, or `Set.of(...).contains` whose collection is written inline from a few literals or constants only for that one check. Do not flag a check against an array or collection that is stored in a field, a constant, or a variable used elsewhere, and do not flag a set too large to read as a chain, such as more than five values.

**Example:** commit `97ba0a0` (`LPD-118197`) replaced an inline array in `SearchIteratorTag.getPage` with a chain of `Objects.equals` calls.

```diff
-if (!ArrayUtil.contains(new String[] {"a", "b", "c"}, foo)) {
+if (!Objects.equals(foo, "a") && !Objects.equals(foo, "b") &&
+	!Objects.equals(foo, "c")) {
```