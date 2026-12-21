## BuilderChainingCheck

Chain the method calls that return the builder itself on a local `*.Builder`
variable.

When the variable is only used for those method calls, followed by a single
`build()` call, chain the method calls and inline the variable.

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

---

When the variable is still needed afterwards, chain the method calls that
directly follow its definition into the definition.

### Example

Incorrect:

```java
public TransactionConfig getTransactionConfig(boolean readOnly) {
    TransactionConfig.Builder builder = new TransactionConfig.Builder();

    builder.setPropagation(Propagation.SUPPORTS);

    if (readOnly) {
        builder.setReadOnly(true);
    }

    return builder.build();
}
```

Correct:

```java
public TransactionConfig getTransactionConfig(boolean readOnly) {
    TransactionConfig.Builder builder = new TransactionConfig.Builder(
    ).setPropagation(
        Propagation.SUPPORTS
    );

    if (readOnly) {
        builder.setReadOnly(true);
    }

    return builder.build();
}
```