## CollectionAssertionOrderCheck

In tests, assert the elements of a collection first, and assert the whole
collection (`keySet()`, `length`, `length()`, or `size()`) after the last
statement that uses its elements.

### Examples

`keySet()` of a `Map`:

```java
Map<String, Map<String, Object>[]> actions =
    (Map<String, Map<String, Object>[]>)props.get("actions");

_assertActions(actions.get("CONTENTS"), contentsClassName);
_assertActions(actions.get("FILES"), filesClassName);
Assert.assertEquals(
    SetUtil.fromArray("CONTENTS", "FILES"), actions.keySet());
```

Instead of

```java
Map<String, Map<String, Object>[]> actions =
    (Map<String, Map<String, Object>[]>)props.get("actions");

Assert.assertEquals(
    SetUtil.fromArray("CONTENTS", "FILES"), actions.keySet());

_assertActions(actions.get("CONTENTS"), contentsClassName);
_assertActions(actions.get("FILES"), filesClassName);
```

---

`length` of an array:

```java
File[] files = dir.listFiles();

Assert.assertEquals("a.txt", files[0].getName());
Assert.assertEquals("b.txt", files[1].getName());
Assert.assertEquals(2, files.length);
```

Instead of

```java
File[] files = dir.listFiles();

Assert.assertEquals(2, files.length);
Assert.assertEquals("a.txt", files[0].getName());
Assert.assertEquals("b.txt", files[1].getName());
```

---

`length()` of a `JSONArray`:

```java
JSONArray optionsJSONArray = questionJSONObject.getJSONArray("options");

_assertOptionJSONObject("First", optionsJSONArray.getJSONObject(0));
_assertOptionJSONObject("Second", optionsJSONArray.getJSONObject(1));
Assert.assertEquals(2, optionsJSONArray.length());
```

Instead of

```java
JSONArray optionsJSONArray = questionJSONObject.getJSONArray("options");

Assert.assertEquals(2, optionsJSONArray.length());

_assertOptionJSONObject("First", optionsJSONArray.getJSONObject(0));
_assertOptionJSONObject("Second", optionsJSONArray.getJSONObject(1));
```

---

`size()`:

```java
List<String> names = _getNames();

Assert.assertEquals("Alice", names.get(0));
Assert.assertEquals("Bob", names.get(1));
Assert.assertEquals(names.toString(), 2, names.size());
```

Instead of

```java
List<String> names = _getNames();

Assert.assertEquals(names.toString(), 2, names.size());
Assert.assertEquals("Alice", names.get(0));
Assert.assertEquals("Bob", names.get(1));
```