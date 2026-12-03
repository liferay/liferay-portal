## OSGiCommandsCheck

Gogo commands are registered with the `osgi.command.scope` and `osgi.command.function` service properties. Every Gogo command must be a service of type `OSGiCommands`, so that all commands are found in one place and follow the same rules.

The check reports the following:

- A top level `@Component` class that declares an `osgi.command.function` or `osgi.command.scope` property, including a value built from the class's own constants, and does not implement `OSGiCommands`.
- A `registerService` call that passes an `osgi.command.function` or `osgi.command.scope` property and does not register the service as `OSGiCommands.class`.

For a class that implements `OSGiCommands`, the check also verifies the following:

- The class name is the `osgi.command.scope` value followed by `OSGiCommands`.
- Every public method is named after one of the `osgi.command.function` values.
- Every `osgi.command.function` value has a public method with the same name.
- No class references an `*OSGiCommands` class with `@Reference`.

### Example

Incorrect:

```java
@Component(
    property = {"osgi.command.function=scan", "osgi.command.scope=foo"},
    service = SchedulerJobConfiguration.class
)
public class FooSchedulerJobConfiguration
    implements SchedulerJobConfiguration {
}
```

```java
bundleContext.registerService(
    FooCommands.class, new FooCommands(),
    HashMapDictionaryBuilder.put(
        "osgi.command.function", "scan"
    ).put(
        "osgi.command.scope", "foo"
    ).build());
```

Correct:

```java
@Component(
    property = {"osgi.command.function=scan", "osgi.command.scope=foo"},
    service = OSGiCommands.class
)
public class FooOSGiCommands implements OSGiCommands {

    public void scan() {
    }

}
```

```java
bundleContext.registerService(
    OSGiCommands.class, new FooOSGiCommands(),
    HashMapDictionaryBuilder.put(
        "osgi.command.function", "scan"
    ).put(
        "osgi.command.scope", "foo"
    ).build());
```