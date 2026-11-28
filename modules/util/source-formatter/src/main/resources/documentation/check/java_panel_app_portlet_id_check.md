## JavaPanelAppPortletIdCheck

`PanelApp.getPortletId()` returns the ID of the portlet that `getPortlet()`
returns. A panel app whose `getPortlet()` returns a `Portlet` field bound with
`@Reference(target = "(jakarta.portlet.name=" + X + ")")` does not need to
override `getPortletId()` to return `X`: the portlet is registered under its
name, which is its ID. The check removes such an override.

The override stays when it returns anything else, when `getPortlet()` does more
than return the field, when the field has no such `@Reference` target, and in
anonymous or nested classes. Code under `workspaces` and in subrepositories is
not changed, because it compiles against released versions of `PanelApp`.

### Example

Incorrect:

```java
@Component(service = PanelApp.class)
public class FooPanelApp extends BasePanelApp {

	@Override
	public Portlet getPortlet() {
		return _portlet;
	}

	@Override
	public String getPortletId() {
		return FooPortletKeys.FOO;
	}

	@Reference(target = "(jakarta.portlet.name=" + FooPortletKeys.FOO + ")")
	private Portlet _portlet;

}
```

Correct:

```java
@Component(service = PanelApp.class)
public class FooPanelApp extends BasePanelApp {

	@Override
	public Portlet getPortlet() {
		return _portlet;
	}

	@Reference(target = "(jakarta.portlet.name=" + FooPortletKeys.FOO + ")")
	private Portlet _portlet;

}
```