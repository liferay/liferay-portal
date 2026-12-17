## JavaScreenNavigationEntryKeyCheck

`ScreenNavigationEntry.getEntryKey()` is a default method that returns
`getCategoryKey()`. A screen navigation entry that overrides `getEntryKey()`
only to return `getCategoryKey()` repeats the default. The check removes such
an override.

The override stays when it returns anything else, including the same value as
`getCategoryKey()` under another expression, when a superclass declares
`getEntryKey()` with any other body, when a superclass or an implemented
interface other than `ScreenNavigationCategory` cannot be read from the source
tree, and in anonymous or nested classes. Code under `workspaces` and in
subrepositories is not changed, because it compiles against released versions
of `ScreenNavigationEntry`.

### Example

Incorrect:

```java
@Component(service = ScreenNavigationEntry.class)
public class FooScreenNavigationEntry
    extends FooScreenNavigationCategory
    implements ScreenNavigationEntry<User> {

    @Override
    public String getEntryKey() {
        return getCategoryKey();
    }

    @Override
    public void render(
            HttpServletRequest httpServletRequest,
            HttpServletResponse httpServletResponse)
        throws IOException {

        _jspRenderer.renderJSP(
            httpServletRequest, httpServletResponse, "/foo.jsp");
    }

    @Reference
    private JSPRenderer _jspRenderer;

}
```

Correct:

```java
@Component(service = ScreenNavigationEntry.class)
public class FooScreenNavigationEntry
    extends FooScreenNavigationCategory
    implements ScreenNavigationEntry<User> {

    @Override
    public void render(
            HttpServletRequest httpServletRequest,
            HttpServletResponse httpServletResponse)
        throws IOException {

        _jspRenderer.renderJSP(
            httpServletRequest, httpServletResponse, "/foo.jsp");
    }

    @Reference
    private JSPRenderer _jspRenderer;

}
```