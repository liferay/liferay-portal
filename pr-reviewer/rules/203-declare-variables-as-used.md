# 203: Declare Variables as They Are Used

Declare each local variable immediately before its first use, set off by a blank line, rather than grouping declarations at the top of the method or block. A declaration and the statement that uses it form one short paragraph, and the next variable begins the next paragraph.

The exception is a wrapping object: most often the value the method builds and returns, but also any local whose sole purpose is to receive another local through a setter, and any mock whose stub returns another local mock or the value that looks one up. Declare the wrapper first, build the inner value, and close with the return statement, the setter call, or the stub that returns the inner mock. The wrapper envelopes the steps that fill it — the wrapper is the tortilla and the build steps are the filling ("burrito") — and the variables between the opening declaration and the closing return, setter, or stub are still ordered as they are used.

The burrito extends to any depth. When A wraps B wraps C, declare every object up front from outer to inner, then configure them from innermost to outermost, rather than interleaving declaration and configuration down the chain. A Mockito test follows the same shape for local mocks: declare the mocks of a chain first, the one that wraps or receives the others first even though its own stub comes last, then write the `Mockito.when` stubs from innermost to outermost, so the chain closes with the stub that hands the inner mock to its outer object. A mock whose stub returns another mock is the outer object of that chain: a service mock whose `getFoo` stub returns the `foo` mock is declared before `foo`, even when its only use is that closing stub. So is a mock whose stub returns the value that looks up another mock: when the `foo.getBarId()` stub returns the ID that the `_barService.getBar(barId)` stub turns into the `bar` mock, `foo` wraps `bar`, the two mocks are one chain, `foo` is declared first and set off from `bar` by a blank line, and the `foo` stubs and the stub that returns `foo` come after the `bar` stubs and the `getBar` stub. When a test builds several separate chains, such as two mocks that two different services return and that no value links, finish one chain before starting the next: declare the mocks of a chain just before its own stubs, as used, rather than batched with the mocks of the other chains. A mock held in a field has no declaration in the method to wrap, so its stubs follow the order in which the system under test reaches them: the stub that returns the field mock comes before the stubs on the field mock. Everywhere else, between stubs and between chains, the order is the order in which the system under test exercises the mocks, with alphabetical order breaking ties. When a mock is injected into the subject under test, as with `ReflectionTestUtil.setFieldValue(subject, "_field", mock)`, the injection follows that mock's own stubs directly, before the next mock is created, rather than batching every injection after all the mocks are built; each injection is its own paragraph, set off by a blank line.

Three refinements follow from declaring as used. A local used only inside a `try` belongs inside it; hoisting it above the `try` is warranted only when the `catch` or `finally` needs it. A default override stays next to the declaration it patches: when a local is declared and then immediately replaced if null or unsuitable, the `if` follows the declaration directly, as one "compute alpha" step, rather than trailing an unrelated block of declarations. And declarations in a rule 201 grouped block usually stay together: do not split the block only to bring one declaration closer to its first use.

A local declared with a default and reassigned by a later conditional is the value the block computes, so it is a wrapper too: declare it before any input that only the conditional reads, rather than moving it down next to the conditional. An input that is also used after the conditional is not part of that step and stays where it is.

**Rationale:** A declaration next to its use can be read in place, without scrolling to a separate block, and the variable's span is obvious. Declaring the returned object first and returning it last frames the whole method around what it produces: the reader sees what the method yields, then the steps that build it in running order, then the value handed back, mirroring the data flow. Ordering by use, rather than alphabetically, keeps each value beside the code that needs it.

A violation is a local variable declared far from its first use, other than the outer object of a burrito, or batched with unrelated declarations at the top of the block; or, for a wrapping object (the returned value, a local that absorbs another local through a setter, or a mock whose stub returns another local mock or the value that looks one up), the reverse — declaring it in the middle, after the helpers that populate it, instead of first. A local hoisted above a `try` that alone uses it, a default override `if` separated from the declaration it patches, a containment chain that interleaves declaration and configuration, a test that declares the mocks of several unlinked chains together, a test that separates the stub closing one chain from the rest of that chain with the stubs of another chain, a test that stubs a field mock before the stub that returns it, or a run of `ReflectionTestUtil.setFieldValue` injections batched after several mocks instead of each one following the stubs of the mock it injects is the same violation.

**Example:** commit `0294083` (`BaseFDSSerializer`) moved the `ownedObjectEntries` and `sharedObjectEntries` lists that the method serializes into its returned `jsonArray` up to the top of the body, and pushed `objectEntryManager` down to just before its use. It corrected an earlier change that had moved the first used helper to the top instead of the returned lists. Commit `aa720a9` extends the burrito to wrapping helpers in test setup: `LanguageUtil languageUtil = new LanguageUtil();` is declared before `Language language = Mockito.mock(...)` is built, then closed by `languageUtil.setLanguage(language);`. The same shape covers `SAXReaderUtil saxReaderUtil = new SAXReaderUtil();` wrapping `SAXReaderImpl secureSAXReaderImpl = new SAXReaderImpl();` via `saxReaderUtil.setSAXReader(secureSAXReaderImpl);`. Commit `08e239b4ea912` (`BaseDownstreamBuildTest`) finishes one Mockito chain before starting the next: it moved the stub that returns `downstreamBuildReport` up to the end of that mock's own chain, and moved the declaration of `topLevelBuild` down to the start of its chain. Commit `960172b61d26f` (`AssetListDisplayContextTest`) moved the stub of `httpServletRequest.getAttribute(WebKeys.THEME_DISPLAY)`, which returns the `_themeDisplay` field mock, above the stubs on `_themeDisplay`. In PR 53623 (`LPD-119206`) in `brianchandotcom/liferay-portal-ee`, Brian Chan did not understand the order of a test that stubbed an `accountEntry` mock and a `group` mock in no clear order. The resent PR 53669 fixed it in commit `e5ee3d8a131ea`: `accountEntry`, whose `getAccountEntryGroupId` stub returns the ID that `_groupLocalService.getGroup` turns into `group`, is declared first, then `group`, and the stubs run from `group` out to the `fetchAccountEntry` stub that returns `accountEntry`. Brian Chan merged it and added only the blank line between the two declarations, in commit `f22f5c1e8d34d`. The diffs below move a local into the `try` that alone uses it, keep a default override beside its declaration, and apply the burrito to a containment chain, to Mockito mocks, to several Mockito chains, and to a field mock, and, as in commit `d1292ab` (`BlogsEntryCTEventListenerTest`), move each mock's injection into the subject up to just after that mock's stubs.

```diff
-Foo foo = makeFoo();
-
 try {
+	Foo foo = makeFoo();
+
 	foo.consume();
 }
 catch (Exception exception) {
 	_log.error("Failed", exception);
 }
```

```diff
 String alpha = source.getAlpha();
+
+if (alpha == null) {
+	alpha = fallback.getAlpha();
+}
+
 String beta = null;
 String gamma = null;
 Date delta = source.getDelta();
-
-if (alpha == null) {
-	alpha = fallback.getAlpha();
-}
```

```diff
+ContainerA containerA = new ContainerA();
+ContainerB containerB = new ContainerB();
+
 ContainerC containerC = new ContainerC();

 containerC.setContent(content);

-ContainerB containerB = new ContainerB();
-
 containerB.setContainerC(containerC);

-ContainerA containerA = new ContainerA();
-
 containerA.setContainerB(containerB);
```

```diff
+OuterMock outerMock = Mockito.mock(OuterMock.class);
+
 InnerMock innerMock = Mockito.mock(InnerMock.class);

 Mockito.when(
 	innerMock.getValue()
 ).thenReturn(
 	value
 );

-OuterMock outerMock = Mockito.mock(OuterMock.class);
-
 Mockito.when(
 	outerMock.getInner()
 ).thenReturn(
 	innerMock
 );
```

```diff
 FooService fooService = Mockito.mock(FooService.class);

 Mockito.when(
 	fooService.fetchFoo(Mockito.anyLong())
 ).thenReturn(
 	foo
 );

+ReflectionTestUtil.setFieldValue(subject, "_fooService", fooService);
+
 BarService barService = Mockito.mock(BarService.class);

 Mockito.when(
 	barService.getBars()
 ).thenReturn(
 	bars
 );

-ReflectionTestUtil.setFieldValue(subject, "_fooService", fooService);
 ReflectionTestUtil.setFieldValue(subject, "_barService", barService);
```

```diff
 Foo foo = Mockito.mock(Foo.class);
-Bar bar = Mockito.mock(Bar.class);

 Mockito.when(
 	foo.getId()
 ).thenReturn(
 	fooId
 );

+Mockito.when(
+	_fooService.getFoo()
+).thenReturn(
+	foo
+);
+
+Bar bar = Mockito.mock(Bar.class);
+
 Mockito.when(
 	bar.getName()
 ).thenReturn(
 	barName
 );

 Mockito.when(
 	_barService.getBar()
 ).thenReturn(
 	bar
 );
-
-Mockito.when(
-	_fooService.getFoo()
-).thenReturn(
-	foo
-);
```

```diff
+Mockito.when(
+	_foo.getBar()
+).thenReturn(
+	_bar
+);
+
 Mockito.when(
 	_bar.getId()
 ).thenReturn(
 	barId
 );
-
-Mockito.when(
-	_foo.getBar()
-).thenReturn(
-	_bar
-);
```