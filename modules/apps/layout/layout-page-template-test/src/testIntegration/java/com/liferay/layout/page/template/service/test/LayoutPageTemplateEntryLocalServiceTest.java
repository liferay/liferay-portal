/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.page.template.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.document.library.kernel.model.DLFileEntryMetadata;
import com.liferay.document.library.kernel.model.DLFileEntryType;
import com.liferay.document.library.kernel.model.DLFileEntryTypeConstants;
import com.liferay.document.library.kernel.service.DLFileEntryTypeLocalService;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.model.DDMStructureLink;
import com.liferay.dynamic.data.mapping.service.DDMStructureLinkLocalService;
import com.liferay.dynamic.data.mapping.test.util.DDMStructureTestUtil;
import com.liferay.journal.model.JournalArticle;
import com.liferay.layout.page.template.constants.LayoutPageTemplateCollectionTypeConstants;
import com.liferay.layout.page.template.constants.LayoutPageTemplateConstants;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.exception.LayoutPageTemplateEntryDefaultTemplateException;
import com.liferay.layout.page.template.exception.LayoutPageTemplateEntryGroupIdException;
import com.liferay.layout.page.template.exception.LayoutPageTemplateEntryLayoutPageTemplateCollectionIdException;
import com.liferay.layout.page.template.exception.LayoutPageTemplateEntryLayoutPageTemplateEntryKeyException;
import com.liferay.layout.page.template.model.LayoutPageTemplateCollection;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.layout.page.template.test.util.DisplayPageTemplateTestUtil;
import com.liferay.layout.page.template.test.util.LayoutPageTemplateTestUtil;
import com.liferay.layout.test.util.DesignLibraryTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.petra.function.UnsafeBiFunction;
import com.liferay.petra.function.UnsafeFunction;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.DuplicateExternalReferenceCodeException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.constants.FeatureFlagConstants;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.SystemEventConstants;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.LayoutPrototypeLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.SystemEventLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.props.test.util.PropsTemporarySwapper;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.segments.model.SegmentsExperience;
import com.liferay.segments.service.SegmentsExperienceLocalService;
import com.liferay.style.book.model.StyleBookEntry;
import com.liferay.style.book.service.StyleBookEntryLocalService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Lourdes Fernández Besada
 */
@RunWith(Arquillian.class)
public class LayoutPageTemplateEntryLocalServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group1 = GroupTestUtil.addGroup();

		_layoutPageTemplateCollection =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateCollection(
				_group1.getGroupId());

		_serviceContext = ServiceContextTestUtil.getServiceContext(
			_group1, TestPropsValues.getUserId());
	}

	@Test
	@TestInfo({"LPD-74327", "LPD-104240", "LPD-106070"})
	public void testAddLayoutPageTemplateEntry() throws Exception {
		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), _group1.getGroupId(),
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.BASIC, 0,
				WorkflowConstants.STATUS_DRAFT, _serviceContext);

		_assertLayoutPageTemplateEntry(false, layoutPageTemplateEntry);

		Layout layout = _layoutLocalService.getLayout(
			layoutPageTemplateEntry.getPlid());

		Assert.assertFalse(layout.isPublished());

		layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), _group1.getGroupId(),
				LayoutPageTemplateConstants.
					PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
				null, 0, null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT, 0, true, 0,
				0, 0, WorkflowConstants.STATUS_APPROVED, _serviceContext);

		_assertLayoutPageTemplateEntry(true, layoutPageTemplateEntry);

		Assert.assertTrue(layoutPageTemplateEntry.isDefaultTemplate());

		layout = _layoutLocalService.getLayout(
			layoutPageTemplateEntry.getPlid());

		Assert.assertTrue(layout.isPublished());

		try {
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), _group1.getGroupId(),
				LayoutPageTemplateConstants.
					PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
				null, 0, null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT, 0, true, 0,
				0, 0, WorkflowConstants.STATUS_DRAFT, _serviceContext);

			Assert.fail();
		}
		catch (LayoutPageTemplateEntryDefaultTemplateException
					layoutPageTemplateEntryDefaultTemplateException) {

			if (_log.isDebugEnabled()) {
				_log.debug(layoutPageTemplateEntryDefaultTemplateException);
			}
		}

		try {
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				layoutPageTemplateEntry.getExternalReferenceCode(),
				TestPropsValues.getUserId(), _group1.getGroupId(),
				LayoutPageTemplateConstants.
					PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
				null, 0, null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT, 0, false, 0,
				0, 0, WorkflowConstants.STATUS_DRAFT, _serviceContext);

			Assert.fail();
		}
		catch (DuplicateExternalReferenceCodeException
					duplicateExternalReferenceCodeException) {

			if (_log.isDebugEnabled()) {
				_log.debug(duplicateExternalReferenceCodeException);
			}
		}

		_assertLayoutPageTemplateEntry(
			false,
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), _group1.getGroupId(),
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				null, 0, null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.BASIC, 0, false, 0, 0, 0,
				WorkflowConstants.STATUS_APPROVED, _serviceContext));
		_assertLayoutPageTemplateEntry(
			false,
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), _group1.getGroupId(),
				LayoutPageTemplateConstants.
					PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
				null, 0, null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE, 0, false, 0,
				0, 0, WorkflowConstants.STATUS_APPROVED, _serviceContext));

		LayoutPageTemplateCollection displayPageLayoutPageTemplateCollection =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateCollection(
				_group1.getGroupId(),
				LayoutPageTemplateCollectionTypeConstants.DISPLAY_PAGE);

		_assertLayoutPageTemplateEntry(
			true,
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), _group1.getGroupId(),
				displayPageLayoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				null, 0, null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE, 0, true, 0,
				0, 0, WorkflowConstants.STATUS_APPROVED, _serviceContext));

		_assertLayoutPageTemplateEntry(
			false,
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), _group1.getGroupId(),
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				null, 0, null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.WIDGET_PAGE, 0, false, 0,
				0, 0, WorkflowConstants.STATUS_APPROVED, _serviceContext));

		_testAddLayoutPageTemplateEntryLayoutPageTemplateEntryLayoutPageTemplateCollectionIdException(
			_group1.getGroupId(),
			LayoutPageTemplateConstants.
				PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
			LayoutPageTemplateEntryTypeConstants.BASIC);
		_testAddLayoutPageTemplateEntryLayoutPageTemplateEntryLayoutPageTemplateCollectionIdException(
			_group1.getGroupId(),
			_layoutPageTemplateCollection.getLayoutPageTemplateCollectionId(),
			LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT);
		_testAddLayoutPageTemplateEntryLayoutPageTemplateEntryLayoutPageTemplateCollectionIdException(
			_group1.getGroupId(),
			LayoutPageTemplateConstants.
				PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
			LayoutPageTemplateEntryTypeConstants.WIDGET_PAGE);

		Group companyGroup = _groupLocalService.getCompanyGroup(
			TestPropsValues.getCompanyId());

		_testAddLayoutPageTemplateEntryLayoutPageTemplateEntryGroupIdException(
			companyGroup.getGroupId(),
			LayoutPageTemplateEntryTypeConstants.BASIC);
		_testAddLayoutPageTemplateEntryLayoutPageTemplateEntryGroupIdException(
			companyGroup.getGroupId(),
			LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE);
		_testAddLayoutPageTemplateEntryLayoutPageTemplateEntryGroupIdException(
			companyGroup.getGroupId(),
			LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT);

		_assertLayoutPageTemplateEntry(
			false,
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), companyGroup.getGroupId(),
				LayoutPageTemplateConstants.
					PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
				null, 0, null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.WIDGET_PAGE, 0, false, 0,
				0, 0, WorkflowConstants.STATUS_APPROVED, _serviceContext));

		_testAddLayoutPageTemplateEntryLayoutPageTemplateEntryLayoutPageTemplateCollectionIdException(
			companyGroup.getGroupId(), RandomTestUtil.randomLong(),
			LayoutPageTemplateEntryTypeConstants.WIDGET_PAGE);

		_testAddLayoutPageTemplateEntryLayoutPageTemplateEntryGroupIdException(
			DepotConstants.TYPE_ASSET_LIBRARY);
		_testAddLayoutPageTemplateEntryLayoutPageTemplateEntryGroupIdException(
			DepotConstants.TYPE_SPACE);

		_testAddLayoutPageTemplateEntryDefaultTemplate();
		_testAddLayoutPageTemplateEntryWithExternalReferenceCode();

		String layoutPageTemplateEntryKey = RandomTestUtil.randomString();

		layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), _group1.getGroupId(),
				LayoutPageTemplateConstants.
					PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
				layoutPageTemplateEntryKey, 0, null,
				RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT, 0, false, 0,
				0, 0, WorkflowConstants.STATUS_APPROVED, _serviceContext);

		Assert.assertEquals(
			layoutPageTemplateEntryKey,
			layoutPageTemplateEntry.getLayoutPageTemplateEntryKey());

		_testAddLayoutPageTemplateEntryWithInvalidLayoutPageTemplateCollectionKey(
			LayoutPageTemplateEntryLayoutPageTemplateEntryKeyException.
				MustNotBeDuplicate.class,
			layoutPageTemplateEntryKey,
			StringBundler.concat(
				"Duplicate layout page template entry for group ",
				_group1.getGroupId(), " with layout page template entry key ",
				layoutPageTemplateEntryKey));

		layoutPageTemplateEntryKey =
			RandomTestUtil.randomString() + StringPool.AMPERSAND +
				RandomTestUtil.randomString();

		_testAddLayoutPageTemplateEntryWithInvalidLayoutPageTemplateCollectionKey(
			LayoutPageTemplateEntryLayoutPageTemplateEntryKeyException.
				MustNotContainInvalidCharacters.class,
			layoutPageTemplateEntryKey,
			StringBundler.concat(
				"Layout page template entry key ", layoutPageTemplateEntryKey,
				" must contain only alphanumeric characters, dashes, and ",
				"underscores"));

		layoutPageTemplateEntryKey = RandomTestUtil.randomString(80);

		_testAddLayoutPageTemplateEntryWithInvalidLayoutPageTemplateCollectionKey(
			LayoutPageTemplateEntryLayoutPageTemplateEntryKeyException.
				MustNotExceedMaximumSize.class,
			layoutPageTemplateEntryKey,
			StringBundler.concat(
				"Layout page template entry key ", layoutPageTemplateEntryKey,
				" must have fewer than 75 characters"));
	}

	@FeatureFlag("LPD-57283")
	@Test
	@TestInfo({"LPD-104240", "LPD-104557", "LPD-107030"})
	public void testAddLayoutPageTemplateEntryInDesignLibrary()
		throws Exception {

		FeatureFlagTestUtil.invokeFeatureFlagListeners(
			TestPropsValues.getCompanyId(), true, "LPD-57283");

		Group depotGroup = _addDepotGroup(DepotConstants.TYPE_DESIGN_LIBRARY);

		LayoutPageTemplateEntry displayPageLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				depotGroup.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
				WorkflowConstants.STATUS_APPROVED);

		Assert.assertEquals(
			depotGroup.getGroupId(),
			displayPageLayoutPageTemplateEntry.getGroupId());

		Layout displayPageLayout = _layoutLocalService.getLayout(
			displayPageLayoutPageTemplateEntry.getPlid());

		Assert.assertEquals(
			depotGroup.getGroupId(), displayPageLayout.getGroupId());

		LayoutPageTemplateEntry basicLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				depotGroup.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.BASIC,
				WorkflowConstants.STATUS_APPROVED);

		Assert.assertEquals(
			depotGroup.getGroupId(), basicLayoutPageTemplateEntry.getGroupId());

		Layout basicLayout = _layoutLocalService.getLayout(
			basicLayoutPageTemplateEntry.getPlid());

		Assert.assertEquals(depotGroup.getGroupId(), basicLayout.getGroupId());

		LayoutPageTemplateEntry masterLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				depotGroup.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
				WorkflowConstants.STATUS_APPROVED);

		Assert.assertEquals(
			depotGroup.getGroupId(),
			masterLayoutPageTemplateEntry.getGroupId());

		Layout masterLayout = _layoutLocalService.getLayout(
			masterLayoutPageTemplateEntry.getPlid());

		Assert.assertEquals(depotGroup.getGroupId(), masterLayout.getGroupId());

		_testAddLayoutPageTemplateEntryLayoutPageTemplateEntryGroupIdException(
			depotGroup.getGroupId(),
			LayoutPageTemplateEntryTypeConstants.WIDGET_PAGE);

		try (PropsTemporarySwapper propsTemporarySwapper =
				new PropsTemporarySwapper(
					FeatureFlagConstants.getKey("LPD-57283"),
					Boolean.FALSE.toString())) {

			_testAddLayoutPageTemplateEntryLayoutPageTemplateEntryGroupIdException(
				depotGroup.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.BASIC);
			_testAddLayoutPageTemplateEntryLayoutPageTemplateEntryGroupIdException(
				depotGroup.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE);
			_testAddLayoutPageTemplateEntryLayoutPageTemplateEntryGroupIdException(
				depotGroup.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT);
		}

		Group assetLibraryDepotGroup = _addDepotGroup(
			DepotConstants.TYPE_ASSET_LIBRARY);

		_testAddLayoutPageTemplateEntryLayoutPageTemplateEntryGroupIdException(
			assetLibraryDepotGroup.getGroupId(),
			LayoutPageTemplateEntryTypeConstants.BASIC);
		_testAddLayoutPageTemplateEntryLayoutPageTemplateEntryGroupIdException(
			assetLibraryDepotGroup.getGroupId(),
			LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE);
		_testAddLayoutPageTemplateEntryLayoutPageTemplateEntryGroupIdException(
			assetLibraryDepotGroup.getGroupId(),
			LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT);

		Group spaceDepotGroup = _addDepotGroup(DepotConstants.TYPE_SPACE);

		_testAddLayoutPageTemplateEntryLayoutPageTemplateEntryGroupIdException(
			spaceDepotGroup.getGroupId(),
			LayoutPageTemplateEntryTypeConstants.BASIC);
		_testAddLayoutPageTemplateEntryLayoutPageTemplateEntryGroupIdException(
			spaceDepotGroup.getGroupId(),
			LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE);
		_testAddLayoutPageTemplateEntryLayoutPageTemplateEntryGroupIdException(
			spaceDepotGroup.getGroupId(),
			LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT);
	}

	@FeatureFlag("LPD-57283")
	@Test
	@TestInfo("LPD-108823")
	public void testCopyLayoutPageTemplateEntry() throws Exception {
		Group group = GroupTestUtil.addGroup();

		FeatureFlagTestUtil.invokeFeatureFlagListeners(
			group.getCompanyId(), true, "LPD-57283");

		Group designLibraryGroup = DesignLibraryTestUtil.addDesignLibraryGroup(
			group.getGroupId(), true);

		LayoutPageTemplateEntry masterLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				designLibraryGroup.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
				WorkflowConstants.STATUS_APPROVED);

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				group.getGroupId(), LayoutPageTemplateEntryTypeConstants.BASIC,
				WorkflowConstants.STATUS_APPROVED);

		Layout layout = _layoutLocalService.getLayout(
			layoutPageTemplateEntry.getPlid());

		_layoutLocalService.updateMasterLayoutPageTemplateEntry(
			layout.getGroupId(), layout.isPrivateLayout(), layout.getLayoutId(),
			masterLayoutPageTemplateEntry.getExternalReferenceCode(),
			designLibraryGroup.getExternalReferenceCode());

		LayoutPageTemplateEntry copiedLayoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.copyLayoutPageTemplateEntry(
				TestPropsValues.getUserId(), group.getGroupId(),
				layoutPageTemplateEntry.getLayoutPageTemplateCollectionId(),
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId(), false,
				ServiceContextTestUtil.getServiceContext(group.getGroupId()));

		LayoutTestUtil.assertMasterLayout(
			_layoutLocalService.getLayout(
				copiedLayoutPageTemplateEntry.getPlid()),
			masterLayoutPageTemplateEntry.getExternalReferenceCode(),
			designLibraryGroup.getExternalReferenceCode(),
			masterLayoutPageTemplateEntry.getPlid());
	}

	@Test
	@TestInfo("LPD-116161")
	public void testDeleteLayoutPageTemplateEntry() throws Exception {
		_testDeleteLayoutPageTemplateEntryDeletesWidgetPageTemplateLayout();
		_testDeleteLayoutPageTemplateEntryDoesNotDeleteLayoutFromAnotherGroup();
	}

	@Test
	@TestInfo("LPD-67157")
	public void testDeleteLayoutPageTemplateEntryByExternalReferenceCode()
		throws Exception {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				RandomTestUtil.randomString(), TestPropsValues.getUserId(),
				_group1.getGroupId(),
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.BASIC, 0,
				WorkflowConstants.STATUS_DRAFT, _serviceContext);

		_layoutPageTemplateEntryLocalService.deleteLayoutPageTemplateEntry(
			layoutPageTemplateEntry.getExternalReferenceCode(),
			layoutPageTemplateEntry.getGroupId());

		Assert.assertNull(
			_layoutPageTemplateEntryLocalService.fetchLayoutPageTemplateEntry(
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId()));
		Assert.assertNull(
			_systemEventLocalService.fetchSystemEvent(
				_group1.getGroupId(), _portal.getClassNameId(Layout.class),
				layoutPageTemplateEntry.getPlid(),
				SystemEventConstants.TYPE_DELETE));
		Assert.assertNotNull(
			_systemEventLocalService.fetchSystemEvent(
				_group1.getGroupId(),
				_portal.getClassNameId(LayoutPageTemplateEntry.class),
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
				SystemEventConstants.TYPE_DELETE));
	}

	@Test
	@TestInfo("LPD-61203")
	public void testMoveLayoutPageTemplateEntry() throws Exception {
		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId());

		LayoutPageTemplateCollection basicLayoutPageTemplateCollection =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateCollection(
				_group1.getGroupId());

		_testMoveLayoutPageTemplateEntry(
			layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
			basicLayoutPageTemplateCollection.
				getLayoutPageTemplateCollectionId());

		LayoutPageTemplateCollection displayPageLayoutPageTemplateCollection =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateCollection(
				_group1.getGroupId(),
				LayoutPageTemplateCollectionTypeConstants.DISPLAY_PAGE);

		_testMoveLayoutPageTemplateEntryLayoutPageTemplateEntryLayoutPageTemplateCollectionIdException(
			layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
			displayPageLayoutPageTemplateCollection.
				getLayoutPageTemplateCollectionId());

		_testMoveLayoutPageTemplateEntryLayoutPageTemplateEntryLayoutPageTemplateCollectionIdException(
			layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
			LayoutPageTemplateConstants.
				PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT);

		layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_group1.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
				WorkflowConstants.STATUS_DRAFT);

		_testMoveLayoutPageTemplateEntry(
			layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
			displayPageLayoutPageTemplateCollection.
				getLayoutPageTemplateCollectionId());
		_testMoveLayoutPageTemplateEntry(
			layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
			LayoutPageTemplateConstants.
				PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT);
		_testMoveLayoutPageTemplateEntryLayoutPageTemplateEntryLayoutPageTemplateCollectionIdException(
			layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
			basicLayoutPageTemplateCollection.
				getLayoutPageTemplateCollectionId());

		layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_group1.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
				WorkflowConstants.STATUS_DRAFT);

		_testMoveLayoutPageTemplateEntryLayoutPageTemplateEntryLayoutPageTemplateCollectionIdException(
			layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
			basicLayoutPageTemplateCollection.
				getLayoutPageTemplateCollectionId());
		_testMoveLayoutPageTemplateEntryLayoutPageTemplateEntryLayoutPageTemplateCollectionIdException(
			layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
			displayPageLayoutPageTemplateCollection.
				getLayoutPageTemplateCollectionId());

		layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), _group1.getGroupId(),
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.WIDGET_PAGE, 0,
				WorkflowConstants.STATUS_APPROVED, _serviceContext);

		_testMoveLayoutPageTemplateEntry(
			layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
			basicLayoutPageTemplateCollection.
				getLayoutPageTemplateCollectionId());
		_testMoveLayoutPageTemplateEntryLayoutPageTemplateEntryLayoutPageTemplateCollectionIdException(
			layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
			displayPageLayoutPageTemplateCollection.
				getLayoutPageTemplateCollectionId());
		_testMoveLayoutPageTemplateEntryLayoutPageTemplateEntryLayoutPageTemplateCollectionIdException(
			layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
			LayoutPageTemplateConstants.
				PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT);

		Group companyGroup = _groupLocalService.getCompanyGroup(
			TestPropsValues.getCompanyId());

		layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), companyGroup.getGroupId(),
				LayoutPageTemplateConstants.
					PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
				null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.WIDGET_PAGE, 0,
				WorkflowConstants.STATUS_APPROVED,
				ServiceContextTestUtil.getServiceContext(
					companyGroup, TestPropsValues.getUserId()));

		try {
			_testMoveLayoutPageTemplateEntryLayoutPageTemplateEntryLayoutPageTemplateCollectionIdException(
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
				basicLayoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId());
		}
		finally {
			_layoutPageTemplateEntryLocalService.deleteLayoutPageTemplateEntry(
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId());
		}
	}

	@Test
	public void testUpdateLayoutPageTemplateEntryDefaultTemplate()
		throws Exception {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_group1.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
				WorkflowConstants.STATUS_DRAFT);

		try {
			_layoutPageTemplateEntryLocalService.updateLayoutPageTemplateEntry(
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId(), true);

			Assert.fail();
		}
		catch (LayoutPageTemplateEntryDefaultTemplateException
					layoutPageTemplateEntryDefaultTemplateException) {

			if (_log.isDebugEnabled()) {
				_log.debug(layoutPageTemplateEntryDefaultTemplateException);
			}
		}

		layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.updateStatus(
				TestPropsValues.getUserId(),
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
				WorkflowConstants.STATUS_APPROVED);

		layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.updateLayoutPageTemplateEntry(
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId(), true);

		Assert.assertTrue(layoutPageTemplateEntry.isDefaultTemplate());

		try {
			_layoutPageTemplateEntryLocalService.updateStatus(
				TestPropsValues.getUserId(),
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
				WorkflowConstants.STATUS_DRAFT);

			Assert.fail();
		}
		catch (LayoutPageTemplateEntryDefaultTemplateException
					layoutPageTemplateEntryDefaultTemplateException) {

			if (_log.isDebugEnabled()) {
				_log.debug(layoutPageTemplateEntryDefaultTemplateException);
			}
		}

		try {
			_layoutPageTemplateEntryLocalService.updateLayoutPageTemplateEntry(
				TestPropsValues.getUserId(),
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
				RandomTestUtil.randomString(), WorkflowConstants.STATUS_DRAFT);

			Assert.fail();
		}
		catch (LayoutPageTemplateEntryDefaultTemplateException
					layoutPageTemplateEntryDefaultTemplateException) {

			if (_log.isDebugEnabled()) {
				_log.debug(layoutPageTemplateEntryDefaultTemplateException);
			}
		}
	}

	@Test
	public void testUpdateLayoutPageTemplateEntryName() throws Exception {
		LayoutPageTemplateEntry masterLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_group1.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
				WorkflowConstants.STATUS_APPROVED);

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), _group1.getGroupId(),
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.BASIC,
				masterLayoutPageTemplateEntry.getPlid(),
				WorkflowConstants.STATUS_DRAFT, _serviceContext);

		StyleBookEntry styleBookEntry =
			_styleBookEntryLocalService.addStyleBookEntry(
				null, TestPropsValues.getUserId(), _group1.getGroupId(), false,
				StringPool.BLANK, StringPool.BLANK,
				RandomTestUtil.randomString(), StringPool.BLANK,
				RandomTestUtil.randomString(), _serviceContext);

		Layout layout = _layoutLocalService.fetchLayout(
			layoutPageTemplateEntry.getPlid());

		_layoutLocalService.updateStyleBookEntry(
			layout.getGroupId(), layout.isPrivateLayout(), layout.getLayoutId(),
			styleBookEntry.getExternalReferenceCode(), null);

		Layout draftLayout = layout.fetchDraftLayout();

		_layoutLocalService.updateStyleBookEntry(
			draftLayout.getGroupId(), draftLayout.isPrivateLayout(),
			draftLayout.getLayoutId(),
			styleBookEntry.getExternalReferenceCode(), null);

		layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.updateLayoutPageTemplateEntry(
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
				RandomTestUtil.randomString());

		layout = _layoutLocalService.fetchLayout(
			layoutPageTemplateEntry.getPlid());

		Assert.assertEquals(
			masterLayoutPageTemplateEntry.getPlid(),
			layout.getMasterLayoutPlid());
		Assert.assertEquals(
			styleBookEntry.getExternalReferenceCode(),
			layout.getStyleBookEntryERC());

		draftLayout = layout.fetchDraftLayout();

		Assert.assertEquals(
			masterLayoutPageTemplateEntry.getPlid(),
			draftLayout.getMasterLayoutPlid());
		Assert.assertEquals(
			styleBookEntry.getExternalReferenceCode(),
			draftLayout.getStyleBookEntryERC());
	}

	@Test
	@TestInfo("LPD-99704")
	public void testUpdateLayoutPageTemplateEntryWithDDMStructureLink()
		throws Exception {

		_testAddLayoutPageTemplateEntryWithDDMStructureClassType();
		_testAddLayoutPageTemplateEntryWithDLFileEntryTypeClassType();
		_testAddLayoutPageTemplateEntryWithBasicDocumentDLFileEntryTypeClassType();
		_testAddLayoutPageTemplateEntryWithoutDDMStructureClassType();
		_testDeleteLayoutPageTemplateEntryWithDDMStructureClassType();
		_testDeleteLayoutPageTemplateEntryWithoutDDMStructureClassType();
		_testUpdateLayoutPageTemplateEntryClassTypeKey();
		_testUpdateLayoutPageTemplateEntryClassNameId();
	}

	private Group _addDepotGroup(int depotType) throws PortalException {
		DepotEntry depotEntry = _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomLocaleStringMap(),
			RandomTestUtil.randomLocaleStringMap(), depotType, _serviceContext);

		_depotEntries.add(depotEntry);

		return depotEntry.getGroup();
	}

	private LayoutPageTemplateEntry _addLayoutPageTemplateEntry(
			long classNameId, String classTypeKey)
		throws Exception {

		return _layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
			null, TestPropsValues.getUserId(), _group1.getGroupId(),
			LayoutPageTemplateConstants.
				PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
			null, classNameId, classTypeKey, RandomTestUtil.randomString(),
			LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE, 0,
			WorkflowConstants.STATUS_APPROVED, _serviceContext);
	}

	private void _assertDDMStructureLinks(
		LayoutPageTemplateEntry layoutPageTemplateEntry,
		long... expectedStructureIds) {

		List<DDMStructureLink> ddmStructureLinks =
			_ddmStructureLinkLocalService.getStructureLinks(
				_portal.getClassNameId(LayoutPageTemplateEntry.class),
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId());

		for (int i = 0; i < expectedStructureIds.length; i++) {
			DDMStructureLink ddmStructureLink = ddmStructureLinks.get(i);

			Assert.assertEquals(
				expectedStructureIds[i], ddmStructureLink.getStructureId());
		}

		Assert.assertEquals(
			ddmStructureLinks.toString(), expectedStructureIds.length,
			ddmStructureLinks.size());
	}

	private void _assertExternalReferenceCodes(
			Layout layout,
			UnsafeBiFunction<String, String, Boolean, Exception>
				unsafeBiFunction)
		throws Exception {

		Assert.assertTrue(
			layout.getExternalReferenceCode(),
			unsafeBiFunction.apply(
				layout.getExternalReferenceCode(), "-layout"));

		SegmentsExperience segmentsExperience =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperience(
				layout.getPlid());

		Assert.assertTrue(
			segmentsExperience.getExternalReferenceCode(),
			unsafeBiFunction.apply(
				segmentsExperience.getExternalReferenceCode(),
				"-layout-default"));

		Layout draftLayout = layout.fetchDraftLayout();

		Assert.assertTrue(
			draftLayout.getExternalReferenceCode(),
			unsafeBiFunction.apply(
				draftLayout.getExternalReferenceCode(), "-layout-draft"));

		segmentsExperience =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperience(
				draftLayout.getPlid());

		Assert.assertTrue(
			segmentsExperience.getExternalReferenceCode(),
			unsafeBiFunction.apply(
				segmentsExperience.getExternalReferenceCode(),
				"-layout-draft-default"));
	}

	private void _assertLayoutPageTemplateEntry(
		boolean defaultTemplate,
		LayoutPageTemplateEntry layoutPageTemplateEntry) {

		if (defaultTemplate) {
			Assert.assertTrue(layoutPageTemplateEntry.isDefaultTemplate());
		}
		else {
			Assert.assertFalse(layoutPageTemplateEntry.isDefaultTemplate());
		}

		Assert.assertTrue(
			Validator.isNotNull(
				layoutPageTemplateEntry.getExternalReferenceCode()));
	}

	private void _testAddLayoutPageTemplateEntryDefaultTemplate()
		throws Exception {

		long classNameId = _portal.getClassNameId(JournalArticle.class);

		LayoutPageTemplateEntry layoutPageTemplateEntry1 =
			DisplayPageTemplateTestUtil.addDisplayPageTemplate(
				_group1.getGroupId(), classNameId, null, true,
				WorkflowConstants.STATUS_APPROVED);

		Assert.assertTrue(layoutPageTemplateEntry1.isDefaultTemplate());

		LayoutPageTemplateEntry layoutPageTemplateEntry2 =
			DisplayPageTemplateTestUtil.addDisplayPageTemplate(
				_group1.getGroupId(), classNameId, null, true,
				WorkflowConstants.STATUS_APPROVED);

		Assert.assertTrue(layoutPageTemplateEntry2.isDefaultTemplate());

		layoutPageTemplateEntry1 =
			_layoutPageTemplateEntryLocalService.getLayoutPageTemplateEntry(
				layoutPageTemplateEntry1.getLayoutPageTemplateEntryId());

		Assert.assertFalse(layoutPageTemplateEntry1.isDefaultTemplate());
	}

	private void
			_testAddLayoutPageTemplateEntryLayoutPageTemplateEntryGroupIdException(
				int depotType)
		throws PortalException {

		Group depotGroup = _addDepotGroup(depotType);

		_testAddLayoutPageTemplateEntryLayoutPageTemplateEntryGroupIdException(
			depotGroup.getGroupId(),
			LayoutPageTemplateEntryTypeConstants.BASIC);
		_testAddLayoutPageTemplateEntryLayoutPageTemplateEntryGroupIdException(
			depotGroup.getGroupId(),
			LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE);
		_testAddLayoutPageTemplateEntryLayoutPageTemplateEntryGroupIdException(
			depotGroup.getGroupId(),
			LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT);
		_testAddLayoutPageTemplateEntryLayoutPageTemplateEntryGroupIdException(
			depotGroup.getGroupId(),
			LayoutPageTemplateEntryTypeConstants.WIDGET_PAGE);
	}

	private void
			_testAddLayoutPageTemplateEntryLayoutPageTemplateEntryGroupIdException(
				long groupId, int type)
		throws PortalException {

		try {
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), groupId,
				LayoutPageTemplateConstants.
					PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
				null, 0, null, RandomTestUtil.randomString(), type, 0, false, 0,
				0, 0, WorkflowConstants.STATUS_APPROVED, _serviceContext);

			Assert.fail();
		}
		catch (LayoutPageTemplateEntryGroupIdException
					layoutPageTemplateEntryGroupIdException) {

			if (_log.isDebugEnabled()) {
				_log.debug(layoutPageTemplateEntryGroupIdException);
			}
		}
	}

	private void
			_testAddLayoutPageTemplateEntryLayoutPageTemplateEntryLayoutPageTemplateCollectionIdException(
				long groupId, long layoutPageTemplateCollectionId, int type)
		throws Exception {

		try {
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), groupId,
				layoutPageTemplateCollectionId, null, 0, null,
				RandomTestUtil.randomString(), type, 0, false, 0, 0, 0,
				WorkflowConstants.STATUS_APPROVED, _serviceContext);

			Assert.fail();
		}
		catch (LayoutPageTemplateEntryLayoutPageTemplateCollectionIdException
					layoutPageTemplateEntryLayoutPageTemplateCollectionIdException) {

			if (_log.isDebugEnabled()) {
				_log.debug(
					layoutPageTemplateEntryLayoutPageTemplateCollectionIdException);
			}
		}
	}

	private void _testAddLayoutPageTemplateEntryWithBasicDocumentDLFileEntryTypeClassType()
		throws Exception {

		DLFileEntryType dlFileEntryType =
			_dlFileEntryTypeLocalService.getBasicDocumentDLFileEntryType();

		Assert.assertEquals(0, dlFileEntryType.getDataDefinitionId());

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_addLayoutPageTemplateEntry(
				_portal.getClassNameId(FileEntry.class.getName()),
				dlFileEntryType.getFileEntryTypeKey());

		Assert.assertEquals(
			DLFileEntryTypeConstants.FILE_ENTRY_TYPE_ID_BASIC_DOCUMENT,
			layoutPageTemplateEntry.getClassTypeId());

		_assertDDMStructureLinks(layoutPageTemplateEntry);
	}

	private void _testAddLayoutPageTemplateEntryWithDDMStructureClassType()
		throws Exception {

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group1.getGroupId(), JournalArticle.class.getName());

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_addLayoutPageTemplateEntry(
				_portal.getClassNameId(JournalArticle.class.getName()),
				ddmStructure.getStructureKey());

		Assert.assertEquals(
			ddmStructure.getStructureId(),
			layoutPageTemplateEntry.getClassTypeId());

		_assertDDMStructureLinks(
			layoutPageTemplateEntry, ddmStructure.getStructureId());
	}

	private void _testAddLayoutPageTemplateEntryWithDLFileEntryTypeClassType()
		throws Exception {

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group1.getGroupId(), DLFileEntryMetadata.class.getName());

		DLFileEntryType dlFileEntryType =
			_dlFileEntryTypeLocalService.addFileEntryType(
				null, TestPropsValues.getUserId(), _group1.getGroupId(),
				ddmStructure.getStructureId(), null,
				HashMapBuilder.put(
					LocaleUtil.getDefault(), RandomTestUtil.randomString()
				).build(),
				new HashMap<>(),
				DLFileEntryTypeConstants.FILE_ENTRY_TYPE_SCOPE_DEFAULT,
				_serviceContext);

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_addLayoutPageTemplateEntry(
				_portal.getClassNameId(FileEntry.class.getName()),
				dlFileEntryType.getFileEntryTypeKey());

		Assert.assertEquals(
			dlFileEntryType.getFileEntryTypeId(),
			layoutPageTemplateEntry.getClassTypeId());

		_assertDDMStructureLinks(
			layoutPageTemplateEntry, ddmStructure.getStructureId());
	}

	private void _testAddLayoutPageTemplateEntryWithExternalReferenceCode()
		throws Exception {

		_testAddLayoutPageTemplateEntryWithExternalReferenceCode(
			RandomTestUtil.randomString(),
			externalReferenceCode ->
				(curExternalReferenceCode, suffix) -> Objects.equals(
					curExternalReferenceCode, externalReferenceCode + suffix));

		_testAddLayoutPageTemplateEntryWithExternalReferenceCode(
			null,
			externalReferenceCode ->
				(curExternalReferenceCode, suffix) -> Objects.equals(
					curExternalReferenceCode, externalReferenceCode + suffix));

		Map<String, String> expectedExternalReferenceCodesMap =
			HashMapBuilder.put(
				"-layout", RandomTestUtil.randomString()
			).put(
				"-layout-default", RandomTestUtil.randomString()
			).put(
				"-layout-draft", RandomTestUtil.randomString()
			).put(
				"-layout-draft-default", RandomTestUtil.randomString()
			).build();

		_serviceContext.setAttribute(
			"defaultSegmentsExperienceExternalReferenceCode",
			expectedExternalReferenceCodesMap.get("-layout-default"));
		_serviceContext.setAttribute(
			"draftLayoutDefaultSegmentsExperienceExternalReferenceCode",
			expectedExternalReferenceCodesMap.get("-layout-draft-default"));
		_serviceContext.setAttribute(
			"draftLayoutExternalReferenceCode",
			expectedExternalReferenceCodesMap.get("-layout-draft"));
		_serviceContext.setAttribute(
			"layoutExternalReferenceCode",
			expectedExternalReferenceCodesMap.get("-layout"));

		try {
			_testAddLayoutPageTemplateEntryWithExternalReferenceCode(
				RandomTestUtil.randomString(),
				externalReferenceCode ->
					(curExternalReferenceCode, suffix) -> Objects.equals(
						curExternalReferenceCode,
						expectedExternalReferenceCodesMap.get(suffix)));
		}
		finally {
			_serviceContext.removeAttribute(
				"defaultSegmentsExperienceExternalReferenceCode");
			_serviceContext.removeAttribute(
				"draftLayoutDefaultSegmentsExperienceExternalReferenceCode");
			_serviceContext.removeAttribute("draftLayoutExternalReferenceCode");
			_serviceContext.removeAttribute("layoutExternalReferenceCode");
		}
	}

	private void _testAddLayoutPageTemplateEntryWithExternalReferenceCode(
			String externalReferenceCode,
			UnsafeFunction
				<String, UnsafeBiFunction<String, String, Boolean, Exception>,
				 Exception> unsafeFunction)
		throws Exception {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				externalReferenceCode, TestPropsValues.getUserId(),
				_group1.getGroupId(),
				LayoutPageTemplateConstants.
					PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
				RandomTestUtil.randomString(), 0, null,
				RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT, 0, false, 0,
				0, 0, WorkflowConstants.STATUS_APPROVED, _serviceContext);

		if (Validator.isNull(externalReferenceCode)) {
			Assert.assertNotNull(
				layoutPageTemplateEntry.getExternalReferenceCode());
		}
		else {
			Assert.assertEquals(
				externalReferenceCode,
				layoutPageTemplateEntry.getExternalReferenceCode());
		}

		_assertExternalReferenceCodes(
			_layoutLocalService.getLayout(layoutPageTemplateEntry.getPlid()),
			unsafeFunction.apply(
				layoutPageTemplateEntry.getExternalReferenceCode()));
	}

	private void
		_testAddLayoutPageTemplateEntryWithInvalidLayoutPageTemplateCollectionKey(
			Class<?> clazz, String layoutPageTemplateEntryKey, String message) {

		try {
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), _group1.getGroupId(),
				LayoutPageTemplateConstants.
					PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
				layoutPageTemplateEntryKey, 0, null,
				RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT, 0, false, 0,
				0, 0, WorkflowConstants.STATUS_APPROVED, _serviceContext);

			Assert.fail();
		}
		catch (PortalException portalException) {
			Assert.assertEquals(clazz, portalException.getClass());
			Assert.assertEquals(message, portalException.getMessage());
		}
	}

	private void _testAddLayoutPageTemplateEntryWithoutDDMStructureClassType()
		throws Exception {

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_addLayoutPageTemplateEntry(
				_portal.getClassNameId(objectDefinition.getClassName()), null);

		Assert.assertEquals(0, layoutPageTemplateEntry.getClassTypeId());

		_assertDDMStructureLinks(layoutPageTemplateEntry);
	}

	private void _testDeleteLayoutPageTemplateEntryDeletesWidgetPageTemplateLayout()
		throws Exception {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), _group1.getGroupId(),
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				null, 0, null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.WIDGET_PAGE, 0, false, 0,
				0, 0, WorkflowConstants.STATUS_APPROVED, _serviceContext);

		Layout layout = _layoutLocalService.fetchLayout(
			layoutPageTemplateEntry.getPlid());

		Group group = _groupLocalService.fetchGroup(layout.getGroupId());

		Assert.assertTrue(group.isLayoutPrototype());
		Assert.assertEquals(
			layoutPageTemplateEntry.getLayoutPrototypeId(), group.getClassPK());

		Assert.assertNotEquals(
			layoutPageTemplateEntry.getGroupId(), layout.getGroupId());

		_layoutPageTemplateEntryLocalService.deleteLayoutPageTemplateEntry(
			layoutPageTemplateEntry);

		Assert.assertNull(
			_layoutLocalService.fetchLayout(layoutPageTemplateEntry.getPlid()));
		Assert.assertNull(
			_layoutPrototypeLocalService.fetchLayoutPrototype(
				layoutPageTemplateEntry.getLayoutPrototypeId()));
	}

	private void _testDeleteLayoutPageTemplateEntryDoesNotDeleteLayoutFromAnotherGroup()
		throws Exception {

		_group2 = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group2);

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), _group1.getGroupId(),
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				null, 0, null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.BASIC, 0, false, 0, 0, 0,
				WorkflowConstants.STATUS_DRAFT, _serviceContext);

		layoutPageTemplateEntry.setPlid(layout.getPlid());

		layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.updateLayoutPageTemplateEntry(
				layoutPageTemplateEntry);

		_layoutPageTemplateEntryLocalService.deleteLayoutPageTemplateEntry(
			layoutPageTemplateEntry);

		Assert.assertNotNull(_layoutLocalService.fetchLayout(layout.getPlid()));
	}

	private void _testDeleteLayoutPageTemplateEntryWithDDMStructureClassType()
		throws Exception {

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group1.getGroupId(), JournalArticle.class.getName());

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_addLayoutPageTemplateEntry(
				_portal.getClassNameId(JournalArticle.class.getName()),
				ddmStructure.getStructureKey());

		_assertDDMStructureLinks(
			layoutPageTemplateEntry, ddmStructure.getStructureId());

		_layoutPageTemplateEntryLocalService.deleteLayoutPageTemplateEntry(
			layoutPageTemplateEntry.getLayoutPageTemplateEntryId());

		_assertDDMStructureLinks(layoutPageTemplateEntry);
	}

	private void _testDeleteLayoutPageTemplateEntryWithoutDDMStructureClassType()
		throws Exception {

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_addLayoutPageTemplateEntry(
				_portal.getClassNameId(objectDefinition.getClassName()), null);

		_ddmStructureLinkLocalService.addStructureLink(
			_portal.getClassNameId(LayoutPageTemplateEntry.class),
			layoutPageTemplateEntry.getLayoutPageTemplateEntryId(), 0);

		_assertDDMStructureLinks(layoutPageTemplateEntry, 0);

		_layoutPageTemplateEntryLocalService.deleteLayoutPageTemplateEntry(
			layoutPageTemplateEntry.getLayoutPageTemplateEntryId());

		_assertDDMStructureLinks(layoutPageTemplateEntry);
	}

	private void _testMoveLayoutPageTemplateEntry(
			long layoutPageTemplateEntryId, long layoutPageTemplateCollectionId)
		throws Exception {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.moveLayoutPageTemplateEntry(
				layoutPageTemplateEntryId, layoutPageTemplateCollectionId);

		Assert.assertEquals(
			layoutPageTemplateCollectionId,
			layoutPageTemplateEntry.getLayoutPageTemplateCollectionId());
	}

	private void
			_testMoveLayoutPageTemplateEntryLayoutPageTemplateEntryLayoutPageTemplateCollectionIdException(
				long layoutPageTemplateEntryId,
				long layoutPageTemplateCollectionId)
		throws Exception {

		try {
			_layoutPageTemplateEntryLocalService.moveLayoutPageTemplateEntry(
				layoutPageTemplateEntryId, layoutPageTemplateCollectionId);

			Assert.fail();
		}
		catch (LayoutPageTemplateEntryLayoutPageTemplateCollectionIdException
					layoutPageTemplateEntryLayoutPageTemplateCollectionIdException) {

			if (_log.isDebugEnabled()) {
				_log.debug(
					layoutPageTemplateEntryLayoutPageTemplateCollectionIdException);
			}
		}
	}

	private void _testUpdateLayoutPageTemplateEntryClassNameId()
		throws Exception {

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group1.getGroupId(), JournalArticle.class.getName());

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_addLayoutPageTemplateEntry(
				_portal.getClassNameId(JournalArticle.class.getName()),
				ddmStructure.getStructureKey());

		_assertDDMStructureLinks(
			layoutPageTemplateEntry, ddmStructure.getStructureId());

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.updateLayoutPageTemplateEntry(
				TestPropsValues.getUserId(),
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
				_portal.getClassNameId(objectDefinition.getClassName()), null);

		Assert.assertEquals(0, layoutPageTemplateEntry.getClassTypeId());

		_assertDDMStructureLinks(layoutPageTemplateEntry);
	}

	private void _testUpdateLayoutPageTemplateEntryClassTypeKey()
		throws Exception {

		long classNameId = _portal.getClassNameId(
			JournalArticle.class.getName());

		DDMStructure ddmStructure1 = DDMStructureTestUtil.addStructure(
			_group1.getGroupId(), JournalArticle.class.getName());

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_addLayoutPageTemplateEntry(
				classNameId, ddmStructure1.getStructureKey());

		_assertDDMStructureLinks(
			layoutPageTemplateEntry, ddmStructure1.getStructureId());

		DDMStructure ddmStructure2 = DDMStructureTestUtil.addStructure(
			_group1.getGroupId(), JournalArticle.class.getName());

		layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.updateLayoutPageTemplateEntry(
				TestPropsValues.getUserId(),
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
				classNameId, ddmStructure2.getStructureKey());

		Assert.assertEquals(
			ddmStructure2.getStructureId(),
			layoutPageTemplateEntry.getClassTypeId());

		_assertDDMStructureLinks(
			layoutPageTemplateEntry, ddmStructure2.getStructureId());
	}

	private static final Log _log = LogFactoryUtil.getLog(
		LayoutPageTemplateEntryLocalServiceTest.class);

	@Inject
	private DDMStructureLinkLocalService _ddmStructureLinkLocalService;

	@DeleteAfterTestRun
	private final List<DepotEntry> _depotEntries = new ArrayList<>();

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject
	private DLFileEntryTypeLocalService _dlFileEntryTypeLocalService;

	@DeleteAfterTestRun
	private Group _group1;

	@DeleteAfterTestRun
	private Group _group2;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private LayoutLocalService _layoutLocalService;

	private LayoutPageTemplateCollection _layoutPageTemplateCollection;

	@Inject
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Inject
	private LayoutPrototypeLocalService _layoutPrototypeLocalService;

	@Inject
	private Portal _portal;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	private ServiceContext _serviceContext;

	@Inject
	private StyleBookEntryLocalService _styleBookEntryLocalService;

	@Inject
	private SystemEventLocalService _systemEventLocalService;

}