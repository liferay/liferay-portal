/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.admin.list.type.resource.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.headless.admin.list.type.client.dto.v1_0.Creator;
import com.liferay.headless.admin.list.type.client.dto.v1_0.ListTypeEntry;
import com.liferay.headless.admin.list.type.client.pagination.Page;
import com.liferay.headless.admin.list.type.client.pagination.Pagination;
import com.liferay.list.type.model.ListTypeDefinition;
import com.liferay.list.type.service.ListTypeDefinitionLocalServiceUtil;
import com.liferay.list.type.service.ListTypeEntryLocalService;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.odata.entity.EntityField;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;
import com.liferay.portal.vulcan.util.TransformUtil;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Ignore;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Gabriel Albuquerque
 */
@FeatureFlag("LPD-106273")
@RunWith(Arquillian.class)
public class ListTypeEntryResourceTest
	extends BaseListTypeEntryResourceTestCase {

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		_listTypeDefinition =
			ListTypeDefinitionLocalServiceUtil.addListTypeDefinition(
				null, TestPropsValues.getUserId(),
				Collections.singletonMap(LocaleUtil.getDefault(), "test"),
				false, Collections.emptyList(), new ServiceContext());
		_systemListTypeDefinition =
			ListTypeDefinitionLocalServiceUtil.addListTypeDefinition(
				null, TestPropsValues.getUserId(),
				Collections.singletonMap(
					LocaleUtil.getDefault(), RandomTestUtil.randomString()),
				true, Collections.emptyList(), new ServiceContext());
	}

	@Override
	@Test
	public void testDeleteListTypeEntry() throws Exception {
		super.testDeleteListTypeEntry();

		ListTypeEntry listTypeEntry = _addListTypeEntry(
			_systemListTypeDefinition);

		assertHttpResponseStatusCode(
			204,
			listTypeEntryResource.deleteListTypeEntryHttpResponse(
				listTypeEntry.getId()));

		assertHttpResponseStatusCode(
			404,
			listTypeEntryResource.getListTypeEntryHttpResponse(
				listTypeEntry.getId()));
	}

	@Override
	@Test
	public void testGetListTypeDefinitionByExternalReferenceCodeListTypeEntriesPageWithSortInteger()
		throws Exception {

		testGetListTypeDefinitionByExternalReferenceCodeListTypeEntriesPageWithSort(
			EntityField.Type.INTEGER,
			(entityField, listTypeEntry1, listTypeEntry2) -> {
				if (BeanTestUtil.hasProperty(
						listTypeEntry1, entityField.getName())) {

					BeanTestUtil.setProperty(
						listTypeEntry1, entityField.getName(), 1);
				}

				if (BeanTestUtil.hasProperty(
						listTypeEntry2, entityField.getName())) {

					BeanTestUtil.setProperty(
						listTypeEntry2, entityField.getName(), 2);
				}
			});
	}

	@Override
	@Test
	public void testGetListTypeDefinitionListTypeEntriesPage()
		throws Exception {

		super.testGetListTypeDefinitionListTypeEntriesPage();

		ListTypeEntry customListTypeEntry = _addListTypeEntry(
			_systemListTypeDefinition, false);
		ListTypeEntry systemListTypeEntry = _addListTypeEntry(
			_systemListTypeDefinition, true);

		Page<ListTypeEntry> page =
			listTypeEntryResource.getListTypeDefinitionListTypeEntriesPage(
				_systemListTypeDefinition.getListTypeDefinitionId(), null, null,
				null, Pagination.of(1, 10), null);

		List<ListTypeEntry> listTypeEntries =
			(List<ListTypeEntry>)page.getItems();

		Map<String, Map<String, String>> customListTypeEntryActions =
			_getActions(listTypeEntries, customListTypeEntry.getId());

		Assert.assertTrue(customListTypeEntryActions.containsKey("delete"));
		Assert.assertTrue(customListTypeEntryActions.containsKey("get"));
		Assert.assertTrue(customListTypeEntryActions.containsKey("update"));
		Assert.assertEquals(
			customListTypeEntryActions.toString(), 3,
			customListTypeEntryActions.size());

		Map<String, Map<String, String>> systemListTypeEntryActions =
			_getActions(listTypeEntries, systemListTypeEntry.getId());

		Assert.assertTrue(systemListTypeEntryActions.containsKey("get"));
		Assert.assertTrue(systemListTypeEntryActions.containsKey("update"));
		Assert.assertEquals(
			systemListTypeEntryActions.toString(), 2,
			systemListTypeEntryActions.size());

		listTypeEntryResource.deleteListTypeEntry(customListTypeEntry.getId());
		listTypeEntryResource.deleteListTypeEntry(systemListTypeEntry.getId());

		_testGetListTypeDefinitionListTypeEntriesPagePriority();
	}

	@Override
	@Test
	public void testGetListTypeDefinitionListTypeEntriesPageWithSortInteger()
		throws Exception {

		testGetListTypeDefinitionListTypeEntriesPageWithSort(
			EntityField.Type.INTEGER,
			(entityField, listTypeEntry1, listTypeEntry2) -> {
				if (BeanTestUtil.hasProperty(
						listTypeEntry1, entityField.getName())) {

					BeanTestUtil.setProperty(
						listTypeEntry1, entityField.getName(), 1);
				}

				if (BeanTestUtil.hasProperty(
						listTypeEntry2, entityField.getName())) {

					BeanTestUtil.setProperty(
						listTypeEntry2, entityField.getName(), 2);
				}
			});
	}

	@Override
	@Test
	public void testGetListTypeEntry() throws Exception {
		super.testGetListTypeEntry();

		_testGetListTypeEntryPriority();
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLGetListTypeDefinitionByExternalReferenceCodeListTypeEntriesPage()
		throws Exception {

		super.
			testGraphQLGetListTypeDefinitionByExternalReferenceCodeListTypeEntriesPage();
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLGetListTypeDefinitionListTypeEntriesPage()
		throws Exception {

		super.testGraphQLGetListTypeDefinitionListTypeEntriesPage();
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLPostListTypeDefinitionByExternalReferenceCodeListTypeEntry()
		throws Exception {

		super.
			testGraphQLPostListTypeDefinitionByExternalReferenceCodeListTypeEntry();
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLPostListTypeDefinitionListTypeEntry()
		throws Exception {

		super.testGraphQLPostListTypeDefinitionListTypeEntry();
	}

	@Override
	@Test
	public void testPostListTypeDefinitionListTypeEntry() throws Exception {
		super.testPostListTypeDefinitionListTypeEntry();

		// Creator

		User user = TestPropsValues.getUser();

		ListTypeEntry listTypeEntry =
			testPostListTypeDefinitionListTypeEntry_addListTypeEntry(
				randomListTypeEntry());

		Creator creator = listTypeEntry.getCreator();

		Assert.assertEquals(
			user.getExternalReferenceCode(),
			creator.getExternalReferenceCode());

		user = UserTestUtil.addUser();

		com.liferay.list.type.model.ListTypeEntry serviceBuilderListTypeEntry =
			_listTypeEntryLocalService.addListTypeEntry(
				RandomTestUtil.randomString(), user.getUserId(),
				_listTypeDefinition.getListTypeDefinitionId(),
				StringUtil.toLowerCase(RandomTestUtil.randomString()),
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				0, false);

		listTypeEntry = listTypeEntryResource.getListTypeEntry(
			serviceBuilderListTypeEntry.getListTypeEntryId());

		creator = listTypeEntry.getCreator();

		Assert.assertEquals(
			user.getExternalReferenceCode(),
			creator.getExternalReferenceCode());

		// Name

		listTypeEntry = randomListTypeEntry();

		listTypeEntry.setName(RandomTestUtil.randomString());
		listTypeEntry.setName_i18n((Map<String, String>)null);

		_assertListTypeEntryNameLocalizedMap(
			testPostListTypeDefinitionListTypeEntry_addListTypeEntry(
				listTypeEntry));

		listTypeEntry = _addListTypeEntry(_systemListTypeDefinition);

		assertEquals(
			listTypeEntry,
			listTypeEntryResource.getListTypeEntry(listTypeEntry.getId()));

		_testPostListTypeDefinitionListTypeEntryPriority();
	}

	@Override
	@Test
	public void testPutListTypeEntry() throws Exception {
		super.testPutListTypeEntry();

		ListTypeEntry listTypeEntry = testPutListTypeEntry_addListTypeEntry();

		listTypeEntry.setName(RandomTestUtil.randomString());
		listTypeEntry.setName_i18n((Map<String, String>)null);

		_assertListTypeEntryNameLocalizedMap(
			listTypeEntryResource.putListTypeEntry(
				listTypeEntry.getId(), listTypeEntry));

		listTypeEntry = _addListTypeEntry(_systemListTypeDefinition);

		listTypeEntry.setExternalReferenceCode(RandomTestUtil.randomString());

		assertEquals(
			listTypeEntry,
			listTypeEntryResource.putListTypeEntry(
				listTypeEntry.getId(), listTypeEntry));

		_testPutListTypeEntryPriority();
	}

	@Override
	protected String[] getAdditionalAssertFieldNames() {
		return new String[] {"priority"};
	}

	@Override
	protected ListTypeEntry randomListTypeEntry() throws Exception {
		return _randomListTypeEntry(false);
	}

	@Override
	protected ListTypeEntry testDeleteListTypeEntry_addListTypeEntry()
		throws Exception {

		return _addListTypeEntry(_listTypeDefinition);
	}

	@Override
	protected ListTypeEntry
			testGetListTypeDefinitionByExternalReferenceCodeListTypeEntriesPage_addListTypeEntry(
				String externalReferenceCode, ListTypeEntry listTypeEntry)
		throws Exception {

		return listTypeEntryResource.
			postListTypeDefinitionByExternalReferenceCodeListTypeEntry(
				externalReferenceCode, listTypeEntry);
	}

	@Override
	protected String
			testGetListTypeDefinitionByExternalReferenceCodeListTypeEntriesPage_getExternalReferenceCode()
		throws Exception {

		return _listTypeDefinition.getExternalReferenceCode();
	}

	@Override
	protected Long
		testGetListTypeDefinitionListTypeEntriesPage_getListTypeDefinitionId() {

		return _listTypeDefinition.getListTypeDefinitionId();
	}

	@Override
	protected ListTypeEntry testGetListTypeEntry_addListTypeEntry()
		throws Exception {

		return _addListTypeEntry(_listTypeDefinition);
	}

	@Override
	protected ListTypeEntry testGraphQLListTypeEntry_addListTypeEntry()
		throws Exception {

		return _addListTypeEntry(_listTypeDefinition);
	}

	@Override
	protected ListTypeEntry
			testPostListTypeDefinitionByExternalReferenceCodeListTypeEntry_addListTypeEntry(
				ListTypeEntry listTypeEntry)
		throws Exception {

		return listTypeEntryResource.
			postListTypeDefinitionByExternalReferenceCodeListTypeEntry(
				_listTypeDefinition.getExternalReferenceCode(), listTypeEntry);
	}

	@Override
	protected ListTypeEntry testPutListTypeEntry_addListTypeEntry()
		throws Exception {

		return _addListTypeEntry(_listTypeDefinition);
	}

	private ListTypeEntry _addListTypeEntry(
			ListTypeDefinition listTypeDefinition)
		throws Exception {

		return _addListTypeEntry(listTypeDefinition, false);
	}

	private ListTypeEntry _addListTypeEntry(
			ListTypeDefinition listTypeDefinition, boolean system)
		throws Exception {

		return listTypeEntryResource.postListTypeDefinitionListTypeEntry(
			listTypeDefinition.getListTypeDefinitionId(),
			_randomListTypeEntry(system));
	}

	private ListTypeEntry _addListTypeEntry(
			ListTypeDefinition listTypeDefinition, Integer priority)
		throws Exception {

		ListTypeEntry listTypeEntry = randomListTypeEntry();

		listTypeEntry.setPriority(priority);

		return listTypeEntryResource.postListTypeDefinitionListTypeEntry(
			listTypeDefinition.getListTypeDefinitionId(), listTypeEntry);
	}

	private void _assertListTypeEntryNameLocalizedMap(
		ListTypeEntry listTypeEntry) {

		Map<Locale, String> nameLocalizedMap = LocalizedMapUtil.getLocalizedMap(
			listTypeEntry.getName_i18n());

		Assert.assertEquals(
			listTypeEntry.getName(),
			nameLocalizedMap.get(LocaleUtil.getSiteDefault()));
	}

	private Map<String, Map<String, String>> _getActions(
		List<ListTypeEntry> listTypeEntries, long listTypeEntryId) {

		for (ListTypeEntry listTypeEntry : listTypeEntries) {
			if (Objects.equals(listTypeEntry.getId(), listTypeEntryId)) {
				return listTypeEntry.getActions();
			}
		}

		return null;
	}

	private List<Long> _getListTypeEntryIds(
			ListTypeDefinition listTypeDefinition, String sortString)
		throws Exception {

		Page<ListTypeEntry> listTypeEntriesPage =
			listTypeEntryResource.getListTypeDefinitionListTypeEntriesPage(
				listTypeDefinition.getListTypeDefinitionId(), null, null, null,
				Pagination.of(1, 10), sortString);

		return TransformUtil.transform(
			listTypeEntriesPage.getItems(), ListTypeEntry::getId);
	}

	private ListTypeEntry _randomListTypeEntry(boolean system)
		throws Exception {

		ListTypeEntry listTypeEntry = super.randomListTypeEntry();

		listTypeEntry.setName_i18n(
			Collections.singletonMap("en-US", RandomTestUtil.randomString()));
		listTypeEntry.setSystem(system);

		return listTypeEntry;
	}

	private void _testGetListTypeDefinitionListTypeEntriesPagePriority()
		throws Exception {

		ListTypeDefinition listTypeDefinition =
			ListTypeDefinitionLocalServiceUtil.addListTypeDefinition(
				null, TestPropsValues.getUserId(),
				Collections.singletonMap(
					LocaleUtil.getDefault(), RandomTestUtil.randomString()),
				false, Collections.emptyList(), new ServiceContext());

		ListTypeEntry listTypeEntry1 = _addListTypeEntry(
			listTypeDefinition, 3000);
		ListTypeEntry listTypeEntry2 = _addListTypeEntry(
			listTypeDefinition, 2000);
		ListTypeEntry listTypeEntry3 = _addListTypeEntry(
			listTypeDefinition, 2000);

		Assert.assertEquals(
			Arrays.asList(
				listTypeEntry2.getId(), listTypeEntry3.getId(),
				listTypeEntry1.getId()),
			_getListTypeEntryIds(listTypeDefinition, null));

		List<Long> listTypeEntryIds = _getListTypeEntryIds(
			listTypeDefinition, "priority:desc");

		Assert.assertEquals(listTypeEntry1.getId(), listTypeEntryIds.get(0));

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					false, "LPD-106273")) {

			Assert.assertEquals(
				Arrays.asList(
					listTypeEntry1.getId(), listTypeEntry2.getId(),
					listTypeEntry3.getId()),
				_getListTypeEntryIds(listTypeDefinition, null));
		}

		ListTypeDefinitionLocalServiceUtil.deleteListTypeDefinition(
			listTypeDefinition);
	}

	private void _testGetListTypeEntryPriority() throws Exception {
		ListTypeEntry postListTypeEntry =
			testGetListTypeEntry_addListTypeEntry();

		com.liferay.list.type.model.ListTypeEntry serviceBuilderListTypeEntry =
			_listTypeEntryLocalService.getListTypeEntry(
				postListTypeEntry.getId());

		serviceBuilderListTypeEntry.setPriority(RandomTestUtil.randomInt());

		serviceBuilderListTypeEntry =
			_listTypeEntryLocalService.updateListTypeEntry(
				serviceBuilderListTypeEntry);

		ListTypeEntry listTypeEntry = listTypeEntryResource.getListTypeEntry(
			postListTypeEntry.getId());

		Assert.assertEquals(
			Integer.valueOf(serviceBuilderListTypeEntry.getPriority()),
			listTypeEntry.getPriority());

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					false, "LPD-106273")) {

			listTypeEntry = listTypeEntryResource.getListTypeEntry(
				postListTypeEntry.getId());

			Assert.assertNull(listTypeEntry.getPriority());
		}
	}

	private void _testPostListTypeDefinitionListTypeEntryPriority()
		throws Exception {

		ListTypeDefinition listTypeDefinition =
			ListTypeDefinitionLocalServiceUtil.addListTypeDefinition(
				null, TestPropsValues.getUserId(),
				Collections.singletonMap(
					LocaleUtil.getDefault(), RandomTestUtil.randomString()),
				false, Collections.emptyList(), new ServiceContext());

		ListTypeEntry listTypeEntry = randomListTypeEntry();

		listTypeEntry.setPriority(-1);

		assertHttpResponseStatusCode(
			400,
			listTypeEntryResource.
				postListTypeDefinitionListTypeEntryHttpResponse(
					listTypeDefinition.getListTypeDefinitionId(),
					listTypeEntry));

		listTypeEntry = _addListTypeEntry(listTypeDefinition, 5000);

		Assert.assertEquals(Integer.valueOf(5000), listTypeEntry.getPriority());

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					false, "LPD-106273")) {

			listTypeEntry = _addListTypeEntry(
				listTypeDefinition, RandomTestUtil.randomInt());

			Assert.assertNull(listTypeEntry.getPriority());

			com.liferay.list.type.model.ListTypeEntry
				serviceBuilderListTypeEntry =
					_listTypeEntryLocalService.getListTypeEntry(
						listTypeEntry.getId());

			Assert.assertEquals(
				6000, serviceBuilderListTypeEntry.getPriority());
		}

		ListTypeDefinitionLocalServiceUtil.deleteListTypeDefinition(
			listTypeDefinition);
	}

	private void _testPutListTypeEntryPriority() throws Exception {
		ListTypeEntry listTypeEntry = testPutListTypeEntry_addListTypeEntry();

		listTypeEntry.setPriority(-1);

		assertHttpResponseStatusCode(
			400,
			listTypeEntryResource.putListTypeEntryHttpResponse(
				listTypeEntry.getId(), listTypeEntry));

		listTypeEntry.setPriority(500);

		listTypeEntry = listTypeEntryResource.putListTypeEntry(
			listTypeEntry.getId(), listTypeEntry);

		Assert.assertEquals(Integer.valueOf(500), listTypeEntry.getPriority());

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					false, "LPD-106273")) {

			listTypeEntry.setPriority(RandomTestUtil.randomInt());

			listTypeEntry = listTypeEntryResource.putListTypeEntry(
				listTypeEntry.getId(), listTypeEntry);

			Assert.assertNull(listTypeEntry.getPriority());

			com.liferay.list.type.model.ListTypeEntry
				serviceBuilderListTypeEntry =
					_listTypeEntryLocalService.getListTypeEntry(
						listTypeEntry.getId());

			Assert.assertEquals(500, serviceBuilderListTypeEntry.getPriority());
		}
	}

	@DeleteAfterTestRun
	private ListTypeDefinition _listTypeDefinition;

	@Inject
	private ListTypeEntryLocalService _listTypeEntryLocalService;

	@DeleteAfterTestRun
	private ListTypeDefinition _systemListTypeDefinition;

}