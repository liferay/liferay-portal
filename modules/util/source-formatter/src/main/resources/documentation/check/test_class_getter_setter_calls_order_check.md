## TestClassGetterSetterCallsOrderCheck

In tests, when a variable is assigned from a getter call on a `ThemeDisplay` or
a mock request, the assignment and the statements that use the variable come
before the setter calls on the same object.

### Examples

`ThemeDisplay`:

```java
ThemeDisplay themeDisplay = new ThemeDisplay();

PortletDisplay portletDisplay = themeDisplay.getPortletDisplay();

portletDisplay.setPortletName(BlogsPortletKeys.BLOGS);

themeDisplay.setCompany(company);
themeDisplay.setLayout(layout);
```

Instead of

```java
ThemeDisplay themeDisplay = new ThemeDisplay();

themeDisplay.setCompany(company);
themeDisplay.setLayout(layout);

PortletDisplay portletDisplay = themeDisplay.getPortletDisplay();

portletDisplay.setPortletName(BlogsPortletKeys.BLOGS);
```

---

`MockHttpServletRequest`:

```java
ThemeDisplay themeDisplay =
    (ThemeDisplay)mockHttpServletRequest.getAttribute(
        WebKeys.THEME_DISPLAY);

mockHttpServletRequest.setParameter("className", className);
mockHttpServletRequest.setRequestURI(layout.getFriendlyURL());
```

Instead of

```java
mockHttpServletRequest.setParameter("className", className);
mockHttpServletRequest.setRequestURI(layout.getFriendlyURL());

ThemeDisplay themeDisplay =
    (ThemeDisplay)mockHttpServletRequest.getAttribute(
        WebKeys.THEME_DISPLAY);
```

---

A getter and a setter with the same suffix, such as `getAttribute` and
`setAttribute`, are compared by their first argument. The getter comes first
when the keys are different string literals or constants:

```java
ThemeDisplay themeDisplay =
    (ThemeDisplay)mockHttpServletRequest.getAttribute(
        WebKeys.THEME_DISPLAY);

mockHttpServletRequest.setAttribute(
    "ORIGINAL_HTTP_SERVLET_REQUEST", mockHttpServletRequest);
```

Instead of

```java
mockHttpServletRequest.setAttribute(
    "ORIGINAL_HTTP_SERVLET_REQUEST", mockHttpServletRequest);

ThemeDisplay themeDisplay =
    (ThemeDisplay)mockHttpServletRequest.getAttribute(
        WebKeys.THEME_DISPLAY);
```

The getter stays where it is when it may read what the setter wrote, because
the keys are the same or one of them is a variable:

```java
mockHttpServletRequest.setAttribute(WebKeys.THEME_DISPLAY, themeDisplay);

ThemeDisplay curThemeDisplay =
    (ThemeDisplay)mockHttpServletRequest.getAttribute(
        WebKeys.THEME_DISPLAY);
```