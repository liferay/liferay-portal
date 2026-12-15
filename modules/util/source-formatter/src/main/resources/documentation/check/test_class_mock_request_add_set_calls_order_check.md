## TestClassMockRequestAddSetCallsOrderCheck

In tests, the add calls on a mock request, such as `addParameter`, come before
the setter calls on the same object.

### Examples

```java
MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
    new MockLiferayPortletActionRequest();

mockLiferayPortletActionRequest.addParameter(
    "fileEntryId", String.valueOf(fileEntryId));

ThemeDisplay themeDisplay = new ThemeDisplay();

themeDisplay.setScopeGroupId(groupId);

mockLiferayPortletActionRequest.setAttribute(
    WebKeys.THEME_DISPLAY, themeDisplay);
```

Instead of

```java
MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
    new MockLiferayPortletActionRequest();

ThemeDisplay themeDisplay = new ThemeDisplay();

themeDisplay.setScopeGroupId(groupId);

mockLiferayPortletActionRequest.setAttribute(
    WebKeys.THEME_DISPLAY, themeDisplay);

mockLiferayPortletActionRequest.addParameter(
    "fileEntryId", String.valueOf(fileEntryId));
```

---

The add call goes right below the definition of the request when no statement
in between uses the request or a name from the add call's arguments. Otherwise,
it goes right before the setter calls:

```java
MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
    new MockLiferayPortletActionRequest();

ThemeDisplay themeDisplay = new ThemeDisplay();

themeDisplay.setRequest(
    mockLiferayPortletActionRequest.getHttpServletRequest());

mockLiferayPortletActionRequest.addParameter("name", "value");
mockLiferayPortletActionRequest.setAttribute(
    WebKeys.THEME_DISPLAY, themeDisplay);
```

Instead of

```java
MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
    new MockLiferayPortletActionRequest();

ThemeDisplay themeDisplay = new ThemeDisplay();

themeDisplay.setRequest(
    mockLiferayPortletActionRequest.getHttpServletRequest());

mockLiferayPortletActionRequest.setAttribute(
    WebKeys.THEME_DISPLAY, themeDisplay);

mockLiferayPortletActionRequest.addParameter("name", "value");
```

---

The add call stays where it is when moving it could change the result: when a
setter call or an earlier add call for the same data, such as `setParameter`,
`addParameter`, or `addParameters`, may write the same key, when a statement in
between uses the request in another way or through a variable derived from it,
or when a statement in between uses a name from the add call's arguments:

```java
mockHttpServletRequest.setParameter("name", "value1");

mockHttpServletRequest.addParameter("name", "value2");
```

```java
mockHttpServletRequest.addParameter("name", "value1");
mockHttpServletRequest.setMethod("GET");
mockHttpServletRequest.addParameter("name", "value2");
```

```java
MockHttpServletRequest mockHttpServletRequest =
    (MockHttpServletRequest)
        mockLiferayPortletActionRequest.getHttpServletRequest();

mockLiferayPortletActionRequest.setAttribute(
    WebKeys.THEME_DISPLAY, themeDisplay);

mockHttpServletRequest.setParameter("name", "value1");

mockLiferayPortletActionRequest.addParameter("name", "value2");
```

```java
mockHttpServletRequest.setMethod("GET");

assertEquals("GET", mockHttpServletRequest.getMethod());

mockHttpServletRequest.addParameter("name", "value");
```

```java
mockHttpServletRequest.setMethod("GET");

String value = "value";

mockHttpServletRequest.addParameter("name", value);
```

`addHeader` calls are skipped, because headers such as `Content-Type` and
`Accept-Language` are also written by setters such as `setContentType`:

```java
mockHttpServletRequest.setContentType("text/html");

mockHttpServletRequest.addHeader("Content-Type", "application/json");
```