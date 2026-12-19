## BuilderChainingCheck

When a local `*.Builder` variable is only used to call methods that return the
builder itself, followed by a single `build()` call, chain the method calls and
inline the variable.

### Example

Incorrect:

```java
public TransactionConfig getTransactionConfig() {
    TransactionConfig.Builder builder = new TransactionConfig.Builder();

    builder.setPropagation(Propagation.SUPPORTS);
    builder.setReadOnly(true);

    return builder.build();
}
```

Correct:

```java
public TransactionConfig getTransactionConfig() {
    return new TransactionConfig.Builder(
    ).setPropagation(
        Propagation.SUPPORTS
    ).setReadOnly(
        true
    ).build();
}
```