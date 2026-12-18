## AppendReplacementCheck

Java 9 adds `Matcher.replaceAll(Function<MatchResult, String>)`. It resets the matcher, calls the function once for each match in order and appends the text between the matches, so a `while (matcher.find())` loop that appends one replacement per match and ends with `appendTail` is the same work in one expression, without the `StringBuffer` or `StringBuilder` the loop needs.

The check reports an `appendReplacement` call when:

- It is the last statement of a `while (matcher.find())` loop on the same matcher.
- The matcher is a local variable that is not used before the loop, because `replaceAll` resets it first.
- The loop has no `break`, `continue`, `return` or `throw`, and does not call `find`, `region`, `reset` or `usePattern` on the matcher.
- The builder is a local variable created empty in the same block as the loop, the statement right after the loop is a standalone `appendTail` call with it, and it is only used after that through `toString()`. A builder that also gets `append`, `insert`, `length` or `setLength` calls is left alone.
- The method declares no `throws` clause, because the `Function` cannot throw a checked exception.

Keep every `Matcher.quoteReplacement` call, because `replaceAll` reads `$` and `\` in the returned replacement the same way `appendReplacement` does.

Files of a module whose `build.gradle` sets `sourceCompatibility` below 9 are skipped.

### Example

Incorrect:

```java
Matcher matcher = _pattern.matcher(content);

StringBuffer sb = new StringBuffer();

while (matcher.find()) {
    matcher.appendReplacement(
        sb, Matcher.quoteReplacement(_getValue(matcher.group(1))));
}

matcher.appendTail(sb);

return sb.toString();
```

Correct:

```java
Matcher matcher = _pattern.matcher(content);

return matcher.replaceAll(
    matchResult -> Matcher.quoteReplacement(_getValue(matchResult.group(1))));
```