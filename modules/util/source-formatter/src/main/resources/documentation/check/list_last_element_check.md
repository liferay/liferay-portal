## ListLastElementCheck

Use `List.getLast` and `List.removeLast`, added in JDK 21, instead of indexing
the last element of a list with `size() - 1`.

### Example

Incorrect:

```java
Layout layout = layouts.get(layouts.size() - 1);

names.remove(names.size() - 1);
```

Correct:

```java
Layout layout = layouts.getLast();

names.removeLast();
```

The check only flags a receiver declared as `java.util.ArrayList`,
`java.util.LinkedList`, `java.util.List` or
`java.util.concurrent.CopyOnWriteArrayList`, so other types with `get(int)` and
`size()` methods, such as `BitSet`, are not flagged.

On an empty list, `getLast` and `removeLast` throw `NoSuchElementException`
instead of `IndexOutOfBoundsException`. The check does not flag a call that sits
in a `try` block catching an `IndexOutOfBoundsException`, in a method whose
annotations or `throws` clause name one, such as
`@Test(expected = IndexOutOfBoundsException.class)`, or in the arguments of a
call that names one, such as `Assert.assertThrows`. It also skips files under
`workspaces`, since each workspace picks its own JDK, and modules whose
`build.gradle` sets a `sourceCompatibility` lower than 21.