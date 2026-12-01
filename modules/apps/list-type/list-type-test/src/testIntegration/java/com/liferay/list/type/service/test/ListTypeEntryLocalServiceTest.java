/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.list.type.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.list.type.exception.DuplicateListTypeEntryException;
import com.liferay.list.type.exception.DuplicateListTypeEntryExternalReferenceCodeException;
import com.liferay.list.type.exception.ListTypeEntryKeyException;
import com.liferay.list.type.exception.ListTypeEntryPriorityException;
import com.liferay.list.type.exception.ListTypeEntrySystemException;
import com.liferay.list.type.exception.NoSuchListTypeDefinitionException;
import com.liferay.list.type.exception.NoSuchListTypeEntryException;
import com.liferay.list.type.model.ListTypeDefinition;
import com.liferay.list.type.model.ListTypeEntry;
import com.liferay.list.type.service.ListTypeDefinitionLocalService;
import com.liferay.list.type.service.ListTypeEntryLocalService;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.lazy.referencing.LazyReferencingThreadLocal;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.SystemProperties;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Arrays;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Gabriel Albuquerque
 */
@RunWith(Arquillian.class)
public class ListTypeEntryLocalServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_listTypeDefinition =
			_listTypeDefinitionLocalService.addListTypeDefinition(
				null, TestPropsValues.getUserId(),
				Collections.singletonMap(
					LocaleUtil.US, RandomTestUtil.randomString()),
				false, Collections.emptyList(), new ServiceContext());

		_listTypeEntry = _listTypeEntryLocalService.addListTypeEntry(
			null, TestPropsValues.getUserId(),
			_listTypeDefinition.getListTypeDefinitionId(), "able",
			Collections.singletonMap(LocaleUtil.US, "Able"), 0,
			_listTypeDefinition.isSystem());

		_systemListTypeDefinition =
			_listTypeDefinitionLocalService.addListTypeDefinition(
				null, TestPropsValues.getUserId(),
				Collections.singletonMap(
					LocaleUtil.US, RandomTestUtil.randomString()),
				true, Collections.emptyList(), new ServiceContext());

		_systemListTypeEntry = _listTypeEntryLocalService.addListTypeEntry(
			null, TestPropsValues.getUserId(),
			_systemListTypeDefinition.getListTypeDefinitionId(), "able",
			Collections.singletonMap(LocaleUtil.US, "Able"), 0,
			_systemListTypeDefinition.isSystem());
	}

	@After
	public void tearDown() throws Exception {
		_listTypeDefinitionLocalService.deleteListTypeDefinition(
			_listTypeDefinition);
	}

	@Test
	public void testAddListTypeEntry() throws Exception {
		String externalReferenceCode =
			_listTypeEntry.getExternalReferenceCode();

		Assert.assertEquals(_listTypeEntry.getUuid(), externalReferenceCode);

		Assert.assertEquals(1000, _listTypeEntry.getPriority());

		AssertUtils.assertFailure(
			DuplicateListTypeEntryException.class, "Duplicate key able",
			() -> _testAddListTypeEntry(
				_listTypeDefinition.getListTypeDefinitionId(), "able", 0,
				_listTypeDefinition.isSystem()));
		AssertUtils.assertFailure(
			DuplicateListTypeEntryExternalReferenceCodeException.class,
			"Duplicate external reference code " + externalReferenceCode,
			() -> _listTypeEntryLocalService.addListTypeEntry(
				externalReferenceCode, TestPropsValues.getUserId(),
				_listTypeDefinition.getListTypeDefinitionId(),
				RandomTestUtil.randomString(),
				Collections.singletonMap(
					LocaleUtil.US, RandomTestUtil.randomString()),
				0, _listTypeDefinition.isSystem()));
		AssertUtils.assertFailure(
			ListTypeEntryKeyException.class, "Key is null",
			() -> _testAddListTypeEntry(
				_listTypeDefinition.getListTypeDefinitionId(), null, 0,
				_listTypeDefinition.isSystem()));
		AssertUtils.assertFailure(
			ListTypeEntryKeyException.class,
			"Key must only contain letters and digits",
			() -> _testAddListTypeEntry(
				_listTypeDefinition.getListTypeDefinitionId(), " able ", 0,
				_listTypeDefinition.isSystem()));
		AssertUtils.assertFailure(
			ListTypeEntryPriorityException.class,
			"Priority must not be negative",
			() -> _testAddListTypeEntry(
				_listTypeDefinition.getListTypeDefinitionId(), "baker", -1,
				_listTypeDefinition.isSystem()));
		AssertUtils.assertFailure(
			ListTypeEntrySystemException.class, false,
			"Only allowed bundles can add system list type entries",
			() -> _testAddListTypeEntry(
				_systemListTypeDefinition.getListTypeDefinitionId(), "baker", 0,
				_systemListTypeDefinition.isSystem()));
		AssertUtils.assertFailure(
			ListTypeEntrySystemException.class, true,
			"System list type entries cannot be added to custom list type " +
				"definitions",
			() -> _testAddListTypeEntry(
				_listTypeDefinition.getListTypeDefinitionId(), "baker", 0,
				true));
		AssertUtils.assertFailure(
			NoSuchListTypeDefinitionException.class,
			"No ListTypeDefinition exists with the primary key 0",
			() -> _testAddListTypeEntry(0, "able", 0, false));

		ListTypeEntry listTypeEntry = _addListTypeEntry(
			_listTypeDefinition.getListTypeDefinitionId(), 0);

		_assertListTypeEntry(
			"externalReferenceCode", "baker", "Baker", 2000, listTypeEntry);

		listTypeEntry = _addListTypeEntry(
			_listTypeDefinition.getListTypeDefinitionId(), 500);

		_assertListTypeEntry(
			"externalReferenceCode", "baker", "Baker", 500, listTypeEntry);

		_listTypeEntryLocalService.addListTypeEntry(
			null, TestPropsValues.getUserId(),
			_listTypeDefinition.getListTypeDefinitionId(), "charlie",
			Collections.singletonMap(LocaleUtil.US, "Charlie"),
			Integer.MAX_VALUE - 1, _listTypeDefinition.isSystem());

		listTypeEntry = _addListTypeEntry(
			_listTypeDefinition.getListTypeDefinitionId(), 0);

		_assertListTypeEntry(
			"externalReferenceCode", "baker", "Baker", Integer.MAX_VALUE,
			listTypeEntry);

		listTypeEntry = _addListTypeEntry(
			_systemListTypeDefinition.getListTypeDefinitionId(), 0);

		_assertListTypeEntry(
			"externalReferenceCode", "baker", "Baker", 2000, listTypeEntry);
	}

	@Test
	public void testDeleteListTypeEntry() throws Exception {
		AssertUtils.assertFailure(
			ListTypeEntrySystemException.class, false,
			"Only allowed bundles can delete system list type entries",
			() -> _listTypeEntryLocalService.deleteListTypeEntry(
				_systemListTypeEntry.getListTypeEntryId()));
	}

	@Test
	public void testFetchListTypeEntry() throws Exception {
		ListTypeEntry listTypeEntry =
			_listTypeEntryLocalService.fetchListTypeEntry(
				_listTypeEntry.getListTypeEntryId());

		Assert.assertNotNull(listTypeEntry);

		listTypeEntry = _listTypeEntryLocalService.fetchListTypeEntry(0);

		Assert.assertNull(listTypeEntry);

		listTypeEntry =
			_listTypeEntryLocalService.
				fetchListTypeEntryByExternalReferenceCode(
					_listTypeEntry.getExternalReferenceCode(),
					_listTypeEntry.getCompanyId(),
					_listTypeDefinition.getListTypeDefinitionId());

		Assert.assertNotNull(listTypeEntry);

		listTypeEntry =
			_listTypeEntryLocalService.
				fetchListTypeEntryByExternalReferenceCode(
					null, _listTypeEntry.getCompanyId(),
					_listTypeDefinition.getListTypeDefinitionId());

		Assert.assertNull(listTypeEntry);
	}

	@Test
	public void testGetListTypeEntries() throws Exception {
		ListTypeEntry listTypeEntry = _addListTypeEntry(
			_listTypeDefinition.getListTypeDefinitionId(), 0);

		Assert.assertEquals(
			Arrays.asList(_listTypeEntry, listTypeEntry),
			_listTypeEntryLocalService.getListTypeEntries(
				_listTypeDefinition.getListTypeDefinitionId()));

		listTypeEntry.setPriority(500);

		listTypeEntry = _listTypeEntryLocalService.updateListTypeEntry(
			listTypeEntry);

		Assert.assertEquals(
			Arrays.asList(listTypeEntry, _listTypeEntry),
			_listTypeEntryLocalService.getListTypeEntries(
				_listTypeDefinition.getListTypeDefinitionId()));

		listTypeEntry.setPriority(1000);

		listTypeEntry = _listTypeEntryLocalService.updateListTypeEntry(
			listTypeEntry);

		Assert.assertEquals(
			Arrays.asList(_listTypeEntry, listTypeEntry),
			_listTypeEntryLocalService.getListTypeEntries(
				_listTypeDefinition.getListTypeDefinitionId()));
	}

	@Test
	public void testGetListTypeEntry() throws Exception {
		try {
			_listTypeEntryLocalService.getListTypeEntry(0, "able");
		}
		catch (NoSuchListTypeEntryException noSuchListTypeEntryException) {
			Assert.assertNotNull(noSuchListTypeEntryException);
		}

		Assert.assertNotNull(
			_listTypeEntryLocalService.getListTypeEntry(
				_listTypeDefinition.getListTypeDefinitionId(),
				_listTypeEntry.getKey()));
	}

	@Test
	@TestInfo("LPD-55656")
	public void testGetOrAddEmptyListTypeEntry() throws Exception {

		// Lazy referencing disabled

		try {
			_listTypeEntryLocalService.getOrAddEmptyListTypeEntry(
				TestPropsValues.getUserId(),
				_listTypeDefinition.getListTypeDefinitionId(),
				RandomTestUtil.randomString());

			Assert.fail();
		}
		catch (NoSuchListTypeEntryException noSuchListTypeEntryException) {
			Assert.assertNotNull(noSuchListTypeEntryException);
		}

		// Lazy referencing enabled

		try (SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			_testGetOrAddEmptyListTypeEntry(_listTypeDefinition);
			_testGetOrAddEmptyListTypeEntry(_systemListTypeDefinition);
		}
	}

	@Test
	public void testUpdateListTypeEntry() throws Exception {
		String externalReferenceCode = "externalReferenceCode";

		Map<Locale, String> nameMap = Collections.singletonMap(
			LocaleUtil.US, "Updated Able");

		ListTypeEntry listTypeEntry =
			_listTypeEntryLocalService.updateListTypeEntry(
				externalReferenceCode, _listTypeEntry.getListTypeEntryId(),
				nameMap, 0);

		Assert.assertEquals(
			externalReferenceCode, listTypeEntry.getExternalReferenceCode());

		Assert.assertEquals(nameMap, listTypeEntry.getNameMap());
		Assert.assertEquals(1000, listTypeEntry.getPriority());

		AssertUtils.assertFailure(
			ListTypeEntryPriorityException.class,
			"Priority must not be negative",
			() -> _listTypeEntryLocalService.updateListTypeEntry(
				null, _listTypeEntry.getListTypeEntryId(), nameMap, -1));

		listTypeEntry = _listTypeEntryLocalService.updateListTypeEntry(
			externalReferenceCode, _listTypeEntry.getListTypeEntryId(), nameMap,
			500);

		Assert.assertEquals(500, listTypeEntry.getPriority());

		externalReferenceCode = "externalReferenceCode2";

		String liferayMode = SystemProperties.get("liferay.mode");

		SystemProperties.clear("liferay.mode");

		try {
			_systemListTypeEntry =
				_listTypeEntryLocalService.updateListTypeEntry(
					externalReferenceCode,
					_systemListTypeEntry.getListTypeEntryId(), nameMap, 3000);
		}
		finally {
			SystemProperties.set("liferay.mode", liferayMode);
		}

		Assert.assertNotEquals(
			externalReferenceCode,
			_systemListTypeEntry.getExternalReferenceCode());

		Assert.assertEquals(nameMap, _systemListTypeEntry.getNameMap());
		Assert.assertEquals(3000, _systemListTypeEntry.getPriority());

		listTypeEntry = _addListTypeEntry(
			_systemListTypeDefinition.getListTypeDefinitionId(), 0);

		externalReferenceCode = RandomTestUtil.randomString();
		String name = RandomTestUtil.randomString();

		_assertListTypeEntry(
			externalReferenceCode, "baker", name, 4000,
			_listTypeEntryLocalService.updateListTypeEntry(
				externalReferenceCode, listTypeEntry.getListTypeEntryId(),
				Collections.singletonMap(LocaleUtil.US, name), 0));
	}

	private ListTypeEntry _addListTypeEntry(
			long listTypeDefinitionId, int priority)
		throws Exception {

		return _listTypeEntryLocalService.addListTypeEntry(
			"externalReferenceCode", TestPropsValues.getUserId(),
			listTypeDefinitionId, "baker",
			Collections.singletonMap(LocaleUtil.US, "Baker"), priority, false);
	}

	private void _assertListTypeEntry(
			String expectedExternalReferenceCode, String expectedKey,
			String expectedName, int expectedPriority,
			ListTypeEntry listTypeEntry)
		throws Exception {

		Assert.assertEquals(
			expectedExternalReferenceCode,
			listTypeEntry.getExternalReferenceCode());
		Assert.assertEquals(expectedKey, listTypeEntry.getKey());
		Assert.assertEquals(
			Collections.singletonMap(LocaleUtil.US, expectedName),
			listTypeEntry.getNameMap());
		Assert.assertEquals(expectedPriority, listTypeEntry.getPriority());

		_listTypeEntryLocalService.deleteListTypeEntry(listTypeEntry);
	}

	private void _testAddListTypeEntry(
			long listTypeDefinitionId, String key, int priority, boolean system)
		throws Exception {

		ListTypeEntry listTypeEntry = null;

		try {
			listTypeEntry = _listTypeEntryLocalService.addListTypeEntry(
				null, TestPropsValues.getUserId(), listTypeDefinitionId, key,
				Collections.singletonMap(
					LocaleUtil.US, RandomTestUtil.randomString()),
				priority, system);
		}
		finally {
			if (listTypeEntry != null) {
				_listTypeEntryLocalService.deleteListTypeEntry(listTypeEntry);
			}
		}
	}

	private void _testGetOrAddEmptyListTypeEntry(
			ListTypeDefinition listTypeDefinition)
		throws Exception {

		String key = RandomTestUtil.randomString();

		ListTypeEntry listTypeEntry =
			_listTypeEntryLocalService.getOrAddEmptyListTypeEntry(
				TestPropsValues.getUserId(),
				listTypeDefinition.getListTypeDefinitionId(), key);

		Assert.assertEquals(key, listTypeEntry.getKey());
		Assert.assertEquals(key, listTypeEntry.getName(LocaleUtil.US));

		Assert.assertEquals(
			WorkflowConstants.STATUS_EMPTY, listTypeEntry.getStatus());

		Map<Locale, String> nameMap = RandomTestUtil.randomLocaleStringMap();

		listTypeEntry = _listTypeEntryLocalService.updateListTypeEntry(
			listTypeEntry.getExternalReferenceCode(),
			listTypeEntry.getListTypeEntryId(), nameMap, 0);

		Assert.assertEquals(key, listTypeEntry.getKey());
		Assert.assertEquals(nameMap, listTypeEntry.getNameMap());

		Assert.assertEquals(
			WorkflowConstants.STATUS_APPROVED, listTypeEntry.getStatus());
	}

	private ListTypeDefinition _listTypeDefinition;

	@Inject
	private ListTypeDefinitionLocalService _listTypeDefinitionLocalService;

	private ListTypeEntry _listTypeEntry;

	@Inject
	private ListTypeEntryLocalService _listTypeEntryLocalService;

	private ListTypeDefinition _systemListTypeDefinition;
	private ListTypeEntry _systemListTypeEntry;

}