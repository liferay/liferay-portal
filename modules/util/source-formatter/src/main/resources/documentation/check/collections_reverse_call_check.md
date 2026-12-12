## CollectionsReverseCallCheck

Do not reverse a list in place with `Collections.reverse` only to iterate over
it in the enhanced `for` loop that follows. Iterate over `List.reversed()`,
added in JDK 21, which is a reverse ordered view that leaves the list as it is.

### Example

Incorrect:

```java
List<Folder> ancestorFolders = folder.getAncestors();

Collections.reverse(ancestorFolders);

for (Folder ancestorFolder : ancestorFolders) {
    ...
}
```

Correct:

```java
List<Folder> ancestorFolders = folder.getAncestors();

for (Folder ancestorFolder : ancestorFolders.reversed()) {
    ...
}
```

The check flags a `Collections.reverse` call that is directly followed by an
enhanced `for` loop over the same list. It does not flag the call when later
code may depend on the new order: when the loop body or any later statement in
the same method refers to the list again, or when the call runs more than once
on the same list, so that every run reverses it once more. That is the case when
the call sits in a loop or a lambda that does not also declare the list, in a
method of an anonymous or local class that captures the list, or in a `for` loop
that declares the list in its initializer. It also skips files under
`workspaces`, since each workspace picks its own JDK, and modules whose
`build.gradle` sets a `sourceCompatibility` lower than 21.