# 610: Initialize a Test Field at Its Declaration

In a test class, give an instance field its value where the field is declared, and make it `final`, when that value needs nothing from the setup method, such as `Mockito.mock(Foo.class)`, `new Foo()`, `new HashMap<>()`, or `RandomTestUtil.randomString()`. Do not declare the field bare and assign it in the `@Before` method. JUnit creates a new instance of the test class for every test method, so a field initializer is already fresh for each test. The `@Before` method keeps only the work that wires the fields together: stubbing, injecting with `ReflectionTestUtil.setFieldValue`, and values built from other fields.

**Rationale:** A field declared with its value tells the reader what it holds in one place, and the setup method shrinks to the steps that relate the fixtures to each other. When plain creation is mixed into the setup method, the assignments end up scattered between the stubs in no particular order, and the reader has to scan the whole method to learn which fields exist and what they start as.

A violation is an assignment in a `@Before` method to an instance field of the test class whose right side is a mock, a constructor call, or a random value that reads no other field and no local of the method. Do not flag an assignment that depends on a local or on another field, a value that must be created or released per test through a resource, such as `Mockito.mockStatic(Foo.class)` closed in an `@After` method, which may be opened in either place, a field of a class whose siblings all follow the other convention (rule 001), or the order of the remaining statements in the setup method, which rules 201 and 203 govern.

**Example:** commit `c90d2fa84889b` (`ObjectEntryLayoutDisplayPageProviderTest`) moved three `Mockito.mock` calls from `setUp` into the declarations of the fields they assigned. In PR 53618 (`LPD-117413`) in `brianchandotcom/liferay-portal-ee`, Brian Chan asked for the same change in `HTTPRequestNodeExecutorTest`, where the setup method assigned the executor, the execution context, the workflow context map, the Kaleo node mock, and a random node name in no particular order between its stubs.

```diff
 @Before
 public void setUp() throws Exception {
-	_foo = new Foo();
-
-	_bar = Mockito.mock(Bar.class);
-
 	Mockito.when(
 		_bar.getBaz()
 	).thenReturn(
 		_baz
 	);

 	ReflectionTestUtil.setFieldValue(_foo, "_bar", _bar);
 }

-private Bar _bar;
-private Foo _foo;
+private final Bar _bar = Mockito.mock(Bar.class);
+private final Foo _foo = new Foo();
```