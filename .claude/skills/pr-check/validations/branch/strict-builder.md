# Strict Builder

Flags new real builders in hand written Java that break the strict builder pattern, and leaves every other class alone whatever its name. A class `B` is a real builder of a class `T` when all of these hold:

- **A terminal product.** `B` has a terminal method, usually `build()`, that returns a new `T`. It may take context arguments, but `T`'s state comes from `B`'s fields.
- **A holder of `T`'s state.** The values `B` holds are `T`'s own state and go into `T` as they are, through `new T(this)`, `T`'s constructor arguments, copies into `T`'s fields, or `T`'s setters.
- **An owned target.** `T` is declared in hand written code of this repository. It is not generated, and it is not a JDK or third party type, a collection, a map, a `String`, an array, a boxed primitive, or `Object`.
- **Not a service or SPI.** `B` is not an OSGi `@Component` or a registered service, and does not implement an interface whose build method takes the real inputs as its parameters.

A class named `XxxBuilder` that misses any of these is not a builder and is never a finding: an assembler or factory that computes its product from services, requests, contexts, configurations, readers, or writers, a row collector whose methods only append, a writer or stream, a string joiner, a map wrapper, an SPI strategy, a subclass or an implementation of a third party builder, and the fluent utilities such as `HashMapBuilder`. A class that is not named `Builder` but meets all four, such as a nested class with fluent setters and `build()`, is a real builder.

A strict builder is a `public static class Builder` nested in the class it builds. It holds every field of that class, takes only the mandatory parameters in its public constructor, sets each optional parameter with a fluent setter that returns `this`, and builds through `public T build()`, which returns `new T(this)` through a `private` outer constructor that takes the `Builder` as its only argument. The built class keeps its fields `private final`, validation lives in the `Builder` or in the outer constructor, and every instance is named `builder`. A class whose fields are all mandatory gets a public constructor that takes all of them and no builder, since a builder with only `build()` is ceremony. Builder interface and implementation pairs, builder factories, and top level `XxxBuilder` classes are not allowed.

## Match

`\.java$`

## Command

This check is static and needs no build. It walks each changed Java file, skips generated files, and reports each added line of the branch diff that declares, implements, creates, or hands out something that may be a builder, after it drops the lines a static test can prove are not one. Whether a candidate is a real builder is decided in the judgment below, not by the command. A name such as `FooBuilderTest` or `FooBuilderRegistry`, or a mere reference to an existing `XxxBuilderFactory` in an import, a field, or an argument, is not a candidate. It uses `command grep` so the generated file test runs on the system grep rather than the shell's `grep` wrapper, which some environments route to another tool with its own defaults.

A generated file carries the `@generated` Javadoc marker that Service Builder and the other code generators stamp on every file they produce (for example every `*ModelImpl` class with its `*CacheModel`). The scan matches it case insensitively, so the `@Generated` annotation on REST Builder output is covered too. That annotation is machine written boilerplate, not hand written builder code, so any file carrying it is excluded before the scan.

Anchor that match to a Javadoc tag or an annotation rather than searching the whole file for the bare word, or a class that only mentions `@generated` in prose drops out of the scan entirely.

The scan numbers each added line with its line number in the file. Before it tests a line, it blanks out every name from the fluent utility families below, so their ordinary use never becomes a candidate:

- `BaseMapBuilder`, `ConcurrentHashMapBuilder`, `HashMapBuilder`, `HashMapDictionaryBuilder`, `LinkedHashMapBuilder`, and `TreeMapBuilder`.
- `ProcessBuilder` and `StringBuilder` from the JDK.
- `UnicodePropertiesBuilder`.

`StringBundler`, the DSL query steps, and every `.build()` call carry no name the scan looks for, so they never become a candidate either.

The scan keeps the lines that contain any of these:

- `class`, `enum`, `interface`, or `record` followed by a name that ends in `Builder`, `BuilderImpl`, `BuilderFactory`, or `BuilderFactoryImpl`, which covers `static class Builder`, a top level `FooBuilder`, a `FooBuilder` interface with its `FooBuilderImpl`, and a `FooBuilderFactory`.
- `extends` or `implements` followed later on the line by a name with one of those endings.
- `new` of a class whose name ends in `Builder`, such as `new FooBuilder(` or `new Foo.Builder<>(`, assigned to a variable or a field that is not named `builder`.
- A `build(` method declaration, which is `build(` after a type name and whitespace rather than after a `.`, and not after `return`.
- A static method that returns a type whose name ends in `Builder`, or that is named `builder` or `newBuilder`, which is a builder factory.

A removed line is never a candidate.

The scan then reads the whole file and drops the candidates below, since each one is provably not a builder. The annotations of a declaration are the lines above it up to the nearest blank line, a line that ends a Javadoc comment, or a line that ends in `;`, which Source Formatter keeps in place around every member.

- A `class`, `enum`, `interface`, or `record` declaration, or its `extends` or `implements` line, whose annotations include `@Component`. An OSGi component is a service, not a builder, whatever its name.
- A `build(` declaration that is `static`. A builder's terminal method reads the builder's own fields, so a static `build` is a factory method.
- A `build(` declaration that takes parameters and is annotated `@Override`. It implements an interface or base class method that takes the real inputs as parameters, which is an SPI strategy. When the class is named `XxxBuilder`, its declaration line stays a candidate.
- A `build(` declaration inside a class whose annotations include `@Component`. A method of a service is not the terminal method of a builder, whatever it returns.
- An abstract `build(` declaration that takes parameters, inside an interface whose name does not end in `Builder`. It declares an SPI strategy, and the `@Override` methods that implement it are dropped by the rule above.
- A `build(` declaration that returns `void`, a primitive, a boxed primitive, `String`, `CharSequence`, `Object`, an array, `Optional`, a stream, or a JDK collection or map. A builder's product is a class declared in this repository.

Each candidate prints as `<path>:<line>:<added line>`.

```bash
FINDINGS=$(
	bash "${SKILL_DIR}/select_paths.sh" "${MERGE_BASE}" "${VALIDATION_FILE}" | while IFS= read -r FILE
	do
		[[ -f ${FILE} ]] || continue

		if command grep \
			--extended-regexp \
			--ignore-case \
			--quiet \
			--regexp='^[[:space:]]*(\*[[:space:]]*@generated|@generated\()' \
			"${FILE}"
		then
			continue
		fi

		git diff --unified=0 "${MERGE_BASE}...HEAD" -- "${FILE}" \
			| awk -v file="${FILE}" '
				function annotations(number,    k, text) {
					text = ""

					for (k = number - 1; k > 0; k--) {
						if ((source[k] ~ /^[[:space:]]*$/) || (source[k] ~ /(\*\/|;)[[:space:]]*$/)) {
							break
						}

						text = source[k] "\n" text
					}

					return text
				}

				function declaration(number,    k) {
					for (k = number; (k > 0) && (number - k < 3); k--) {
						if (source[k] ~ /(^|[^A-Za-z0-9_])(class|enum|interface|record)[[:space:]]+[A-Za-z0-9_]/) {
							return k
						}
					}

					return number
				}

				function enclosing_type(number,    k, target) {
					target = match(source[number], /[^\t]/) - 1

					for (k = number - 1; k > 0; k--) {
						if ((source[k] ~ /(^|[^A-Za-z0-9_])(class|enum|interface|record)[[:space:]]+[A-Za-z0-9_]/) &&
							((match(source[k], /[^\t]/) - 1) < target)) {

							return k
						}
					}

					return 0
				}

				function returns_jdk_type(text,    type) {
					type = text

					sub(/[[:space:]]+build[[:space:]]*\(.*$/, "", type)

					while (gsub(/<[^<>]*>/, "", type)) {
					}

					sub(/^.*[[:space:]]/, "", type)

					if (type ~ /\[\]$/) {
						return 1
					}

					sub(/^.*\./, "", type)

					return type ~ /^(Boolean|Byte|CharSequence|Character|Collection|Double|Float|Integer|Iterable|Long|Object|Optional|Short|Stream|String|boolean|byte|char|double|float|int|long|short|void|((Array|Concurrent|ConcurrentHash|ConcurrentSkipList|CopyOnWriteArray|Enum|Hash|Identity|LinkedHash|Linked|Navigable|Sorted|Tree|Weak|WeakHash)?(Deque|List|Map|Queue|Set)))$/
				}

				BEGIN {
					while ((getline row < file) > 0) {
						source[++count] = row
					}

					close(file)
				}

				/^@@ / {
					split($3, range, ",")

					line = substr(range[1], 2) + 0

					hunk = 1

					next
				}

				hunk && /^\+/ {
					text = substr($0, 2)

					scan = text

					gsub(/(BaseMap|ConcurrentHashMap|HashMap|HashMapDictionary|LinkedHashMap|Process|String|TreeMap|UnicodeProperties)Builder/, "_", scan)

					if ((scan ~ /(^|[^A-Za-z0-9_])(class|enum|interface|record)[[:space:]]+[A-Za-z0-9_]*Builder(Factory)?(Impl)?([^A-Za-z0-9_]|$)/) ||
						(scan ~ /(^|[^A-Za-z0-9_])(extends|implements)[[:space:]].*Builder(Factory)?(Impl)?([^A-Za-z0-9_]|$)/) ||
						((scan ~ /=[[:space:]]*new[[:space:]]+[A-Za-z0-9_.]*Builder[[:space:]]*(<[^(]*>)?[[:space:]]*\(/) &&
						 (scan !~ /(^|[^A-Za-z0-9_])builder[[:space:]]*=[[:space:]]*new[[:space:]]/)) ||
						((scan ~ /[]A-Za-z0-9_>][[:space:]]+build[[:space:]]*\(/) &&
						 (scan !~ /(^|[^A-Za-z0-9_])return[[:space:]]+build[[:space:]]*\(/)) ||
						(scan ~ /(^|[^A-Za-z0-9_])static[[:space:]].*Builder(<.*>)?[[:space:]]+[A-Za-z0-9_]+[[:space:]]*\(/) ||
						(scan ~ /(^|[^A-Za-z0-9_])static[[:space:]].*[[:space:]](builder|newBuilder)[[:space:]]*\(/)) {

						declared = (scan ~ /(^|[^A-Za-z0-9_])(class|enum|interface|record|extends|implements)[[:space:]]/)

						build = ((scan ~ /[]A-Za-z0-9_>][[:space:]]+build[[:space:]]*\(/) &&
							 (scan !~ /(^|[^A-Za-z0-9_])return[[:space:]]+build[[:space:]]*\(/))

						parameters = text

						sub(/^.*[^.A-Za-z0-9_]build[[:space:]]*\(/, "", parameters)

						if (declared &&
							(annotations(declaration(line)) ~ /(^|\n)[[:space:]]*@Component([^A-Za-z0-9_]|$)/)) {

							line++

							next
						}

						if (build &&
							((scan ~ /(^|[^A-Za-z0-9_])static[[:space:]]/) ||
							 (returns_jdk_type(scan)) ||
							 ((parameters !~ /^[[:space:]]*\)/) &&
							  (annotations(line) ~ /(^|\n)[[:space:]]*@Override([^A-Za-z0-9_]|$)/)))) {

							line++

							next
						}

						if (build) {
							enclosing = enclosing_type(line)

							if ((enclosing > 0) &&
								((annotations(enclosing) ~ /(^|\n)[[:space:]]*@Component([^A-Za-z0-9_]|$)/) ||
								 ((source[enclosing] ~ /(^|[^A-Za-z0-9_])interface[[:space:]]+[A-Za-z0-9_]/) &&
								  (source[enclosing] !~ /(^|[^A-Za-z0-9_])interface[[:space:]]+[A-Za-z0-9_]*Builder([^A-Za-z0-9_]|$)/) &&
								  (parameters !~ /^[[:space:]]*\)/) &&
								  (text ~ /;[[:space:]]*$/)))) {

								line++

								next
							}
						}

						print file ":" line ":" text
					}

					line++
				}
			'
	done
)

printf '%s' "${FINDINGS}"
```

**Judge this from `${FINDINGS}` and never from the exit status**, which carries no verdict in either direction. The loop's status is whatever its last iteration happened to leave behind, so it reports on the diff's last Java file rather than on the diff. `continue` returns 0, so a diff whose last Java file is generated exits 0 whatever preceded it, and a diff whose last Java file adds no candidate exits 0 as well. Both verdicts end with the same status.

Run the loop from `${REPO_ROOT}`. The changed paths are relative to the repository root, so from any directory below it, every file test fails and the check passes without scanning anything.

Use `while read` rather than a `for` over an unquoted substitution, so a path holding whitespace stays one file rather than splitting into several.

When `${FINDINGS}` is empty, the branch adds no builder, so the validation passes.

Otherwise, each printed line is a candidate, not a finding. Judge each one in two steps, and never on its name.

First, decide whether the class behind the candidate is a real builder. That is the class the line declares or implements, or, for a `new` or a factory line, the class it creates or hands out. Read that class in full, with its fields, constructors, and the private methods its terminal method calls, and read in full the class its terminal method returns. For a builder interface, read its implementations as well. Then apply the tests below in order and stop at the first one that fails.

1. **Not a service or SPI.** The class is not annotated `@Component` and is not registered as a service. It does not extend a class, or implement a builder interface, declared outside this repository, such as the `ArgumentBuilder` of graphql-java or the plugin `Builder` of Log4j, whose shape the library dictates. Its terminal method does not implement an interface or base class method that takes the real inputs as parameters, such as `build(String field, String keywords)` on a field query builder, which is a strategy the caller feeds on every call.

1. **A terminal product.** An instance method, usually `build()`, returns a new object: `return new T(...)`, a `T` it creates, fills, and returns, or a `T` the class created when it was constructed, such as `private final T _t = new T();`, that its fluent setters fill. A class that extends a real builder and inherits its `build()` is a builder as well. In a step builder, the step whose `build()` returns the product is the terminal, and the state its steps carry counts as its own. A method that returns what another builder, a service, or a helper made from the class's inputs is not a terminal product, and neither is a method that returns a collection or a map the class holds.

1. **An owned target.** The class the terminal method creates is declared in hand written code of this repository. A `String`, a `byte[]` or any other array, `Object`, a boxed primitive, a collection, a map, `Optional`, and every JDK or third party type, such as the workbook of a spreadsheet library, are not. A Service Builder model or another generated class is not either, since it cannot take a private constructor or final fields, so a builder of one, such as `ObjectFieldBuilder` of `ObjectField`, is not checked.

1. **A holder of the product's state.** The class's fields reach `T` as they are, through `new T(this)`, `T`'s constructor arguments, copies into `T`'s fields, `T`'s setters, or an anonymous subclass of `T` that returns them, or, for a `T` created when the class was constructed, its fluent setters write their arguments into that `T`. A builder base class may hold the fields for its subclasses. The test fails when:
	- the fields are inputs the terminal method computes `T` from, that is services, requests, responses, contexts, configurations, readers, writers, or other collaborators it calls methods on, as an assembler that turns an `HttpServletRequest` and injected services into a `SearchContext` or a display context does;
	- the class is a row collector, whose fields are collections created at their declaration, or the collections of a `T` it holds, and whose other methods only add to them;
	- the class has no instance fields, neither its own nor those of a builder base class it extends, so the product comes from the terminal method's arguments;
	- most of its fields never reach `T`.

A class that is not named `Builder` is a builder only when its terminal method is named `build` and it can be configured before that call, through a fluent setter, a setter, or a constructor with parameters. A value object with a `buildXxx()` helper that converts itself is not a builder.

A candidate whose class fails any of these tests is not a finding, whatever its name. Drop it and never check it against the mistakes below.

Second, check each real builder against the known mistakes below. A candidate is not a finding when it only uses an existing builder, or only imports, renames, reformats, or moves existing code. A strict builder as described above is not a finding either.

1. **A builder that is not nested.** The branch adds a top level `XxxBuilder` class, or a builder nested anywhere other than as a `public static class Builder` in the class it builds.

1. **A builder interface and its implementation.** The branch adds a builder interface, an implementation of one, or a class that extends a builder base class declared in this repository, instead of one concrete nested `Builder`.

1. **A builder factory.** The branch adds an `XxxBuilderFactory`, or a static method such as `builder()`, `newBuilder()`, or `create()` that hands out a builder, instead of the public `Builder` constructor.

1. **Built fields that are not `private final`.** A field of the built class is not `private final`, so the built instance can change after `build()` returns.

1. **A public outer constructor or setters.** The built class keeps a public or package private constructor, or setters, so callers can bypass the builder or change the built instance.

1. **No mandatory parameter `Builder` constructor.** The `Builder` constructor is missing, is not public, takes an optional parameter, or leaves a mandatory parameter to a setter, so a caller can build an instance without it.

1. **A builder for an all mandatory class.** Every field of the built class is mandatory, so the `Builder` only carries `build()`. The class takes a public constructor with all of its fields instead, and has no builder.

1. **A `build()` not through a private constructor.** `build()` does not return `new T(this)` through a `private` outer constructor that takes the `Builder` as its only argument, for example because it copies the fields through a public constructor or setters.

1. **A non fluent optional setter.** A setter for an optional parameter does not return `this`, or the `Builder` does not hold every field of the built class.

1. **An instance not named `builder`.** A variable or field that holds an `Xxx.Builder` instance is named anything other than `builder`.

When any candidate repeats a known mistake, the validation fails. Report the message below to the developer with one row for each mistake, giving the path and the line as the candidate prints them, and return it as the failure note.

```markdown
**Builder usage does not follow the strict builder pattern.** Fix each line below before requesting review. For additional questions, use #t-core-infrastructure on Slack.

| File | Line | Mistake |
| --- | --- | --- |
| <file> | <line> | <mistake> |
```

When no candidate repeats a known mistake, the validation passes.

## Time Estimate

~10-30 sec (static, no build).