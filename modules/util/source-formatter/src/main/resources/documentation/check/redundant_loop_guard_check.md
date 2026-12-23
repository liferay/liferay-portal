## RedundantLoopGuardCheck

Do not check whether a collection, map or array is empty only to skip a for-loop
over it. The loop already does nothing when it is empty.

### Example

Incorrect:

```java
public void deleteEntries(List<Long> entryIds) {
    if (!entryIds.isEmpty()) {
        for (long entryId : entryIds) {
            deleteEntry(entryId);
        }
    }

    reindex();
}
```

Correct:

```java
public void deleteEntries(List<Long> entryIds) {
    for (long entryId : entryIds) {
        deleteEntry(entryId);
    }

    reindex();
}
```

### Example

Incorrect:

```java
public void deleteEntries(List<List<Long>> entryIdsList) {
    for (List<Long> entryIds : entryIdsList) {
        if (entryIds.isEmpty()) {
            continue;
        }

        for (long entryId : entryIds) {
            deleteEntry(entryId);
        }
    }
}
```

Correct:

```java
public void deleteEntries(List<List<Long>> entryIdsList) {
    for (List<Long> entryIds : entryIdsList) {
        for (long entryId : entryIds) {
            deleteEntry(entryId);
        }
    }
}
```

The empty check is one of `isEmpty()`, `!isEmpty()`, `size() == 0`,
`size() > 0`, `size() != 0`, `length == 0`, `length > 0` or `length != 0`.
The loop iterates over the same variable, or over its `entrySet()`,
`keySet()` or `values()`.

An if-statement without an `else` is flagged when it only holds the loop, or
when it only holds `continue;` or `return;` and nothing runs after the loop
right after it. For `continue;`, the loop must be the last statement of the
enclosing loop body. For `return;`, it must be the last statement of the
method, constructor or lambda. The loop can also sit inside `if`, `else`, `try`
or `catch` blocks, as long as each of them is the last statement too.

The check does not flag empty checks made with utility methods such as
`ListUtil.isNotEmpty`, because they also return `false` for `null`, so removing
them could cause a `NullPointerException`.