# 609: Call a Method Once per Value

When code does the same work for a few values known in advance, call a method once per value, one statement per call. This applies to production code and to tests, where the method is the assertion or test helper. Do not collect the values in an array, `List.of`, `Arrays.asList`, or another literal built in place only to iterate over it with a `for` loop or `forEach`, and do not repeat a call inside a counted loop over a small fixed number of iterations: call `updateArticle` twice rather than inside `for (int i = 0; i < 2; i++)`. When the body of such a loop is more than one statement, extract a private method that takes the varying value and call it once per value, as rule 601 does for tests. When the loop collects results, pass the collection to that method so that each call adds to it.

**Rationale:** Explicit calls show each value where it is used and take a level of nesting out of the method. The array holds nothing the code needs after the loop, so it costs the reader a loop variable to track and the program an allocation on every run. In a test, explicit calls also read like a table of the cases, form a run that rule 207 can sort, and fail on a line that names the case that broke. A loop hides the cases inside one statement, reports every failure on the same line, and invites a nested loop that multiplies cases nobody chose on purpose.

A violation is a `for` loop or `forEach` whose iterable is an array or collection literal of a few values, written in place or assigned to a local variable that only the loop reads, such as `new String[] {...}`, `List.of(...)`, or `Arrays.asList(...)`, and whose body does the same work with each element, or a counted loop whose fixed count is small enough to write out and whose body repeats the same call. Do not flag a loop over data the code did not write as a literal, such as a parameter, a constant, an enum's `values()`, the items of a page, or a list returned by a method, a literal that is also used for something else or has so many values that separate calls would read worse, a loop whose `break`, `return`, or state carried between iterations separate calls cannot express simply, a loop that builds test fixtures (for example adding several entries before checking a count), or a loop over a range whose size is itself what a test checks. A check of one value against a few literals falls under rule 308.

**Example:** PR 53037 (`LPD-116168`) in `brianchandotcom/liferay-portal-ee`, where Brian Chan asked to "call multiple methods" and not to use an array for a listener test that looped over the names it expected to be refused. The fix replaced every such loop in the class with two private assertion helpers, each called once per value, and turned a nested loop over three original names and three blank names into five explicit calls. In production code, commit `4c17067` (`LPD-124535`) replaced a loop over an array of two class names, which had a second loop nested inside it, with a private method called once for each class name.

```diff
-	for (String bar : new String[] {"", " ", null}) {
-		_assertFoo(originalBaz, bar);
-	}
+	_assertFoo(originalBaz, " ");
+	_assertFoo(originalBaz, "");
+	_assertFoo(originalBaz, null);
```