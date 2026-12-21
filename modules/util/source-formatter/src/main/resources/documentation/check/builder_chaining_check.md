## BuilderChainingCheck

When the statement after the definition of a local `*.Builder` variable calls
methods on the variable that return the builder itself, chain those method
calls in the definition.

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

---

When the variable is only used once afterwards, to call methods on it in the
next statement, inline the variable.

### Example

Incorrect:

```java
public TransactionConfig getTransactionConfig() {
    TransactionConfig.Builder builder = new TransactionConfig.Builder(
    ).setPropagation(
        Propagation.SUPPORTS
    );

    return builder.build();
}
```

Correct:

```java
public TransactionConfig getTransactionConfig() {
    return new TransactionConfig.Builder(
    ).setPropagation(
        Propagation.SUPPORTS
    ).build();
}
```