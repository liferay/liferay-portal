/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.segments.internal.upgrade.v4_2_2.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.change.tracking.constants.CTConstants;
import com.liferay.change.tracking.model.CTCollection;
import com.liferay.change.tracking.model.CTEntry;
import com.liferay.change.tracking.service.CTCollectionLocalService;
import com.liferay.change.tracking.service.CTCollectionService;
import com.liferay.change.tracking.service.CTEntryLocalService;
import com.liferay.change.tracking.service.CTProcessLocalService;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructure;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructureRel;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureRelLocalService;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.cache.MultiVMPool;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.dao.db.DB;
import com.liferay.portal.kernel.dao.db.DBManagerUtil;
import com.liferay.portal.kernel.dao.jdbc.DataAccess;
import com.liferay.portal.kernel.dao.orm.EntityCache;
import com.liferay.portal.kernel.exception.ModelListenerException;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.model.BaseModelListener;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutConstants;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.upgrade.UpgradeException;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.uuid.PortalUUIDUtil;
import com.liferay.portal.kernel.version.Version;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.portal.upgrade.test.util.UpgradeTestUtil;
import com.liferay.segments.model.SegmentsEntry;
import com.liferay.segments.model.SegmentsExperience;
import com.liferay.segments.service.SegmentsExperienceLocalService;
import com.liferay.segments.test.util.SegmentsTestUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Georgel Pop
 */
@RunWith(Arquillian.class)
public class SegmentsExperienceUpgradeProcessTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		try (Connection connection = DataAccess.getConnection()) {
			_db.alterTableAddColumn(
				connection, "SegmentsExperience", "segmentsEntryId", "LONG");
		}
	}

	@After
	public void tearDown() throws Exception {
		try (Connection connection = DataAccess.getConnection()) {
			_db.alterTableDropColumn(
				connection, "SegmentsExperience", "segmentsEntryId");
		}
	}

	@Test
	@TestInfo(
		{
			"LPD-113912", "LPD-116678", "LPD-116679", "LPD-116680",
			"LPD-116681", "LPD-117723"
		}
	)
	public void testUpgrade() throws Exception {
		_testUpgradeFrom3_1_1WithCTCollectionAddedLayout();
		_testUpgradeFrom3_1_1WithCTCollectionDeletedSegmentsExperience();
		_testUpgradeFrom3_1_1WithCTCollectionDeletedSegmentsExperiencePriorities();
		_testUpgradeFrom3_1_1WithCTCollectionModifiedSegmentsExperience();
		_testUpgradeFrom3_1_1WithCTCollectionSegmentsExperiences();
		_testUpgradeFrom3_1_1WithPublishedCTCollectionBeforeUpgradeDeletedSegmentsExperience();
		_testUpgradeWithCTCollectionAddedLayout();
		_testUpgradeWithCTCollectionAddedLayoutDuplicateSegmentsExperiencePriority();
		_testUpgradeWithCTCollectionAddedLayoutsAfterFailedUpgrade();
		_testUpgradeWithCTCollectionAddedSegmentsExperience();
		_testUpgradeWithCTCollectionDeletedDraftSegmentsExperience();
		_testUpgradeWithCTCollectionDeletedLayout();
		_testUpgradeWithCTCollectionDeletedSegmentsExperience();
		_testUpgradeWithCTCollectionDeletedSegmentsExperienceAddedLayoutPageTemplateStructureRel();
		_testUpgradeWithCTCollectionDeletedSegmentsExperienceAddedResourcePermission();
		_testUpgradeWithCTCollectionDeletedSegmentsExperienceAfterFailedUpgrade();
		_testUpgradeWithCTCollectionDraftLayout();
		_testUpgradeWithCTCollectionDraftLayoutPageTemplateStructureRel();
		_testUpgradeWithCTCollectionDuplicateDraftLayoutSegmentsExperiencePriority();
		_testUpgradeWithCTCollectionDuplicateDraftSegmentsExperience();
		_testUpgradeWithCTCollectionDuplicateSegmentsExperiencePriority();
		_testUpgradeWithCTCollectionModifiedDraftLayout();
		_testUpgradeWithCTCollectionModifiedDraftSegmentsExperienceWithoutCTEntry();
		_testUpgradeWithCTCollectionModifiedSegmentsExperience();
		_testUpgradeWithCTCollectionModifiedSegmentsExperiencesAfterFailedUpgrade();
		_testUpgradeWithCTCollectionSegmentsExperienceWithoutCTEntry();
		_testUpgradeWithCTCollectionSegmentsExperiences();
		_testUpgradeWithCTCollectionsDeletedSegmentsExperience();
		_testUpgradeWithClassPKColumns();
		_testUpgradeWithPublishedCTCollection();
		_testUpgradeWithPublishedCTCollectionBeforeUpgradeAddedLayout();
		_testUpgradeWithPublishedCTCollectionBeforeUpgradeAddedSegmentsExperience();
		_testUpgradeWithPublishedCTCollectionBeforeUpgradeAddedSegmentsExperienceWithSamePriority();
		_testUpgradeWithPublishedCTCollectionBeforeUpgradeAppendedSegmentsExperienceWithSamePriority();
		_testUpgradeWithPublishedCTCollectionBeforeUpgradeDeletedLayout();
		_testUpgradeWithPublishedCTCollectionBeforeUpgradeDeletedSegmentsExperience();
		_testUpgradeWithPublishedCTCollectionBeforeUpgradeDeletedSegmentsExperienceDuplicateLayoutPageTemplateStructureRel();
		_testUpgradeWithPublishedCTCollectionBeforeUpgradeDeletedSegmentsExperienceWithoutDraftSegmentsExperience();
		_testUpgradeWithPublishedCTCollectionBeforeUpgradeDeletedSegmentsExperiencesAfterFailedUpgrade();
		_testUpgradeWithPublishedCTCollectionBeforeUpgradeDuplicateLayoutPageTemplateStructureRel();
		_testUpgradeWithPublishedCTCollectionBeforeUpgradeModifiedDraftSegmentsExperience();
		_testUpgradeWithPublishedCTCollectionBeforeUpgradeModifiedSegmentsExperience();
		_testUpgradeWithPublishedCTCollectionBeforeUpgradeModifiedSegmentsExperiencePriority();
		_testUpgradeWithPublishedCTCollectionBeforeUpgradeModifiedSegmentsExperienceWithSamePriority();
		_testUpgradeWithPublishedCTCollectionBeforeUpgradeSwappedSegmentsExperiencePriorities();
		_testUpgradeWithPublishedCTCollectionsBeforeUpgradeDeletedSegmentsExperience();
		_testUpgradeWithPublishedCTCollectionsBeforeUpgradeModifiedSegmentsExperience();
		_testUpgradeWithPublishedCTCollectionsBeforeUpgradeModifiedSegmentsExperienceName();
		_testUpgradeWithPublishedCTCollectionsDraftSegmentsExperience();
		_testUpgradeWithPublishedCTCollectionsInReverseOrderBeforeUpgradeModifiedSegmentsExperienceName();
		_testUpgradeWithScheduledCTCollectionAddedLayout();
		_testUpgradeWithScheduledCTCollectionAddedSegmentsExperience();
		_testUpgradeWithScheduledCTCollectionDeletedSegmentsExperience();
		_testUpgradeWithUndoneCTCollection();
		_testUpgradeWithUndoneCTCollectionBeforeUpgradeDeletedSegmentsExperience();
		_testUpgradeWithoutCTCollectionIdAndSegmentsExperienceIdColumns();
		_testUpgradeWithoutSegmentsExperienceResourcePermissions();
	}

	private CTCollection _addCTCollection() throws Exception {
		return _ctCollectionLocalService.addCTCollection(
			null, _group.getCompanyId(), TestPropsValues.getUserId(), 0,
			RandomTestUtil.randomString(), RandomTestUtil.randomString());
	}

	private FragmentEntryLink _addFragmentEntryLink(
			Layout layout, long segmentsExperienceId)
		throws Exception {

		try {
			ServiceContextThreadLocal.pushServiceContext(
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

			return ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				JSONFactoryUtil.getNullJSON(), layout, segmentsExperienceId);
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}
	}

	private void _addLayout() throws Exception {
		_group = GroupTestUtil.addGroup();

		_layout = LayoutTestUtil.addTypeContentLayout(_group);

		Layout draftLayout = _layout.fetchDraftLayout();

		_draftSegmentsExperienceId1 =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				draftLayout.getPlid());

		_fragmentEntryLink1 = _addFragmentEntryLink(
			draftLayout, _draftSegmentsExperienceId1);

		_layoutPageTemplateStructureRel1 = _fetchLayoutPageTemplateStructureRel(
			draftLayout.getPlid(), _draftSegmentsExperienceId1);

		_publishedSegmentsExperienceId1 =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				_layout.getPlid());

		SegmentsExperience draftSegmentsExperience =
			SegmentsTestUtil.addSegmentsExperience(
				_group.getGroupId(), draftLayout.getPlid());

		_draftSegmentsExperienceId2 =
			draftSegmentsExperience.getSegmentsExperienceId();

		_fragmentEntryLink2 = _addFragmentEntryLink(
			draftLayout, _draftSegmentsExperienceId2);

		_layoutPageTemplateStructureRel2 = _fetchLayoutPageTemplateStructureRel(
			draftLayout.getPlid(), _draftSegmentsExperienceId2);

		ContentLayoutTestUtil.publishLayout(draftLayout, _layout);

		SegmentsExperience publishedSegmentsExperience =
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				_group.getGroupId(),
				draftSegmentsExperience.getSegmentsExperienceKey(),
				_layout.getPlid());

		_publishedSegmentsExperienceId2 =
			publishedSegmentsExperience.getSegmentsExperienceId();
	}

	private Layout _addLayoutWithoutDraftSegmentsExperience(
			CTCollection ctCollection)
		throws Exception {

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

			Layout draftLayout = layout.fetchDraftLayout();

			SegmentsExperience segmentsExperience =
				_segmentsExperienceLocalService.getSegmentsExperience(
					_segmentsExperienceLocalService.
						fetchDefaultSegmentsExperienceId(
							draftLayout.getPlid()));

			_addFragmentEntryLink(
				draftLayout, segmentsExperience.getSegmentsExperienceId());

			_deleteCTEntry(ctCollection, segmentsExperience);

			_resourcePermissionLocalService.deleteResourcePermissions(
				_group.getCompanyId(), SegmentsExperience.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				segmentsExperience.getSegmentsExperienceId());

			long newSegmentsExperienceId =
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(layout.getPlid());
			long oldSegmentsExperienceId =
				segmentsExperience.getSegmentsExperienceId();

			_db.runSQL(
				StringBundler.concat(
					"update FragmentEntryLink set segmentsExperienceId = ",
					newSegmentsExperienceId, " where segmentsExperienceId = ",
					oldSegmentsExperienceId));
			_db.runSQL(
				StringBundler.concat(
					"update LayoutPageTemplateStructureRel set ",
					"segmentsExperienceId = ", newSegmentsExperienceId,
					" where segmentsExperienceId = ", oldSegmentsExperienceId));

			_db.runSQL(
				"delete from SegmentsExperience where segmentsExperienceId = " +
					oldSegmentsExperienceId);

			_entityCache.clearCache();
			_multiVMPool.clear();

			return layout;
		}
	}

	private SegmentsExperience _addSegmentsExperience(
		CTCollection ctCollection, long plid,
		SegmentsExperience segmentsExperience) {

		SegmentsExperience ctCollectionSegmentsExperience =
			(SegmentsExperience)segmentsExperience.clone();

		ctCollectionSegmentsExperience.setUuid(PortalUUIDUtil.generate());
		ctCollectionSegmentsExperience.setExternalReferenceCode(
			PortalUUIDUtil.generate());
		ctCollectionSegmentsExperience.setSegmentsExperienceId(
			RandomTestUtil.nextLong());
		ctCollectionSegmentsExperience.setPlid(plid);
		ctCollectionSegmentsExperience.setNew(true);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			return _segmentsExperienceLocalService.addSegmentsExperience(
				ctCollectionSegmentsExperience);
		}
	}

	private SegmentsExperience _addSegmentsExperience(
		long plid, SegmentsExperience segmentsExperience) {

		SegmentsExperience ctCollectionSegmentsExperience =
			(SegmentsExperience)segmentsExperience.clone();

		ctCollectionSegmentsExperience.setUuid(PortalUUIDUtil.generate());
		ctCollectionSegmentsExperience.setExternalReferenceCode(
			PortalUUIDUtil.generate());
		ctCollectionSegmentsExperience.setSegmentsExperienceId(
			RandomTestUtil.nextLong());
		ctCollectionSegmentsExperience.setSegmentsExperienceKey(
			RandomTestUtil.randomString());
		ctCollectionSegmentsExperience.setPlid(plid);
		ctCollectionSegmentsExperience.setNew(true);

		return _segmentsExperienceLocalService.addSegmentsExperience(
			ctCollectionSegmentsExperience);
	}

	private SegmentsExperience _addSegmentsExperienceWithoutCTEntry(
			CTCollection ctCollection)
		throws Exception {

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			Layout draftLayout = _layout.fetchDraftLayout();

			SegmentsExperience segmentsExperience =
				SegmentsTestUtil.addSegmentsExperience(
					_group.getGroupId(), draftLayout.getPlid());

			_addFragmentEntryLink(
				draftLayout, segmentsExperience.getSegmentsExperienceId());

			_deleteCTEntry(ctCollection, segmentsExperience);

			return segmentsExperience;
		}
	}

	private SegmentsExperience _addSegmentsExperienceWithoutCTEntry(
			CTCollection ctCollection, long plid,
			SegmentsExperience segmentsExperience)
		throws Exception {

		SegmentsExperience ctCollectionSegmentsExperience =
			_addSegmentsExperience(ctCollection, plid, segmentsExperience);

		_deleteCTEntry(ctCollection, ctCollectionSegmentsExperience);

		return ctCollectionSegmentsExperience;
	}

	private SegmentsExperience _addSegmentsExperienceWithoutCTEntry(int status)
		throws Exception {

		CTCollection ctCollection = _addCTCollection();
		SegmentsExperience segmentsExperience = null;

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			Layout draftLayout = _layout.fetchDraftLayout();

			segmentsExperience = SegmentsTestUtil.addSegmentsExperience(
				_group.getGroupId(), draftLayout.getPlid());

			_deleteCTEntry(ctCollection, segmentsExperience);
		}

		_updateCTCollectionStatus(ctCollection, status);

		return segmentsExperience;
	}

	private SegmentsExperience _appendSegmentsExperience(long plid)
		throws Exception {

		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());

		return _segmentsExperienceLocalService.appendSegmentsExperience(
			TestPropsValues.getUserId(), _group.getGroupId(),
			segmentsEntry.getExternalReferenceCode(), null, plid,
			RandomTestUtil.randomLocaleStringMap(), true,
			new UnicodeProperties(true),
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	private void _assertCTCollectionSegmentsExperienceId(
			CTCollection ctCollection, long expectedSegmentsExperienceId)
		throws Exception {

		Assert.assertEquals(
			expectedSegmentsExperienceId,
			_getSegmentsExperienceId(
				ctCollection.getCtCollectionId(),
				_fragmentEntryLink1.getFragmentEntryLinkId(),
				"fragmentEntryLinkId", "FragmentEntryLink"));
		Assert.assertEquals(
			expectedSegmentsExperienceId,
			_getSegmentsExperienceId(
				ctCollection.getCtCollectionId(),
				_layoutPageTemplateStructureRel1.
					getLayoutPageTemplateStructureRelId(),
				"lPageTemplateStructureRelId",
				"LayoutPageTemplateStructureRel"));
	}

	private void _assertDraftLayoutSegmentsExperience(Layout layout) {
		Layout draftLayout = layout.fetchDraftLayout();

		SegmentsExperience segmentsExperience =
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(draftLayout.getPlid()));

		_multiVMPool.clear();

		Assert.assertNotNull(
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				segmentsExperience.getSegmentsExperienceId()));

		List<FragmentEntryLink> fragmentEntryLinks =
			_fragmentEntryLinkLocalService.
				getFragmentEntryLinksBySegmentsExperienceId(
					_group.getGroupId(),
					segmentsExperience.getSegmentsExperienceId(),
					segmentsExperience.getPlid());

		Assert.assertEquals(
			3,
			_resourcePermissionLocalService.getResourcePermissionsCount(
				_group.getCompanyId(), SegmentsExperience.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(segmentsExperience.getSegmentsExperienceId())));
		Assert.assertEquals(
			fragmentEntryLinks.toString(), 1, fragmentEntryLinks.size());
		Assert.assertNotNull(
			_fetchLayoutPageTemplateStructureRel(
				draftLayout.getPlid(),
				segmentsExperience.getSegmentsExperienceId()));
	}

	private void _assertDraftSegmentsExperience(
			CTCollection ctCollection, long duplicateSegmentsExperienceId,
			String name)
		throws Exception {

		_assertDraftSegmentsExperience(ctCollection, name);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			Assert.assertNull(
				_segmentsExperienceLocalService.fetchSegmentsExperience(
					duplicateSegmentsExperienceId));
		}
	}

	private void _assertDraftSegmentsExperience(
			CTCollection ctCollection, String name)
		throws Exception {

		_assertDraftSegmentsExperienceIds(ctCollection);

		Assert.assertEquals(
			Collections.emptyMap(),
			_ctCollectionLocalService.checkConflicts(ctCollection));

		CTEntry ctEntry = _ctEntryLocalService.fetchCTEntry(
			ctCollection.getCtCollectionId(),
			PortalUtil.getClassNameId(SegmentsExperience.class),
			_draftSegmentsExperienceId2);

		Assert.assertEquals(
			CTConstants.CT_CHANGE_TYPE_MODIFICATION, ctEntry.getChangeType());

		SegmentsExperience segmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2);

		Assert.assertNotEquals(
			name, segmentsExperience.getName(LocaleUtil.getSiteDefault()));

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			segmentsExperience =
				_segmentsExperienceLocalService.getSegmentsExperience(
					_draftSegmentsExperienceId2);

			Assert.assertEquals(
				name, segmentsExperience.getName(LocaleUtil.getSiteDefault()));
		}
	}

	private void _assertDraftSegmentsExperienceIds(CTCollection ctCollection) {
		_assertSegmentsExperienceId(
			_draftSegmentsExperienceId1, _fragmentEntryLink1,
			_layoutPageTemplateStructureRel1);
		_assertSegmentsExperienceId(
			_draftSegmentsExperienceId2, _fragmentEntryLink2,
			_layoutPageTemplateStructureRel2);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_assertSegmentsExperienceId(
				_draftSegmentsExperienceId1, _fragmentEntryLink1,
				_layoutPageTemplateStructureRel1);
			_assertSegmentsExperienceId(
				_draftSegmentsExperienceId2, _fragmentEntryLink2,
				_layoutPageTemplateStructureRel2);
		}
	}

	private void _assertDraftSegmentsExperiencePriority(
			CTCollection ctCollection, int priority)
		throws Exception {

		SegmentsExperience segmentsExperience = _fetchDraftSegmentsExperience(
			ctCollection);

		Assert.assertEquals(priority, segmentsExperience.getPriority());
	}

	private void _assertLayoutPageTemplateStructureRel(
		CTCollection ctCollection, String data,
		LayoutPageTemplateStructureRel layoutPageTemplateStructureRel) {

		Assert.assertNull(
			_ctEntryLocalService.fetchCTEntry(
				ctCollection.getCtCollectionId(),
				PortalUtil.getClassNameId(LayoutPageTemplateStructureRel.class),
				layoutPageTemplateStructureRel.
					getLayoutPageTemplateStructureRelId()));

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			Assert.assertNull(
				_layoutPageTemplateStructureRelLocalService.
					fetchLayoutPageTemplateStructureRel(
						layoutPageTemplateStructureRel.
							getLayoutPageTemplateStructureRelId()));

			Layout draftLayout = _layout.fetchDraftLayout();

			layoutPageTemplateStructureRel =
				_fetchLayoutPageTemplateStructureRel(
					draftLayout.getPlid(), _draftSegmentsExperienceId2);

			Assert.assertEquals(
				_layoutPageTemplateStructureRel2.
					getLayoutPageTemplateStructureRelId(),
				layoutPageTemplateStructureRel.
					getLayoutPageTemplateStructureRelId());
			Assert.assertEquals(data, layoutPageTemplateStructureRel.getData());
		}
	}

	private void _assertPublishedSegmentsExperience(
		SegmentsExperience segmentsExperience) {

		_multiVMPool.clear();

		Assert.assertNotNull(
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				segmentsExperience.getSegmentsExperienceId()));

		List<FragmentEntryLink> fragmentEntryLinks =
			_fragmentEntryLinkLocalService.
				getFragmentEntryLinksBySegmentsExperienceId(
					_group.getGroupId(),
					segmentsExperience.getSegmentsExperienceId(),
					segmentsExperience.getPlid());

		Assert.assertEquals(
			fragmentEntryLinks.toString(), 1, fragmentEntryLinks.size());
	}

	private void _assertSegmentsExperience(
		SegmentsExperience segmentsExperience) {

		CTEntry ctEntry = _ctEntryLocalService.fetchCTEntry(
			segmentsExperience.getCtCollectionId(),
			PortalUtil.getClassNameId(SegmentsExperience.class),
			segmentsExperience.getSegmentsExperienceId());

		Assert.assertEquals(
			CTConstants.CT_CHANGE_TYPE_ADDITION, ctEntry.getChangeType());

		Assert.assertNull(
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				segmentsExperience.getSegmentsExperienceId()));

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					segmentsExperience.getCtCollectionId())) {

			Assert.assertNotNull(
				_segmentsExperienceLocalService.fetchSegmentsExperience(
					segmentsExperience.getSegmentsExperienceId()));
		}
	}

	private void _assertSegmentsExperienceCTEntries(CTCollection ctCollection)
		throws Exception {

		try (Connection connection = DataAccess.getConnection();

			PreparedStatement preparedStatement = connection.prepareStatement(
				StringBundler.concat(
					"select count(*) as count from CTEntry where ",
					"ctCollectionId = ? and modelClassNameId = ? and ",
					"changeType != ? and not exists (select 1 from ",
					"SegmentsExperience where ",
					"SegmentsExperience.ctCollectionId = ",
					"CTEntry.ctCollectionId and ",
					"SegmentsExperience.segmentsExperienceId = ",
					"CTEntry.modelClassPK)"))) {

			preparedStatement.setLong(1, ctCollection.getCtCollectionId());
			preparedStatement.setLong(
				2, PortalUtil.getClassNameId(SegmentsExperience.class));
			preparedStatement.setInt(3, CTConstants.CT_CHANGE_TYPE_DELETION);

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				Assert.assertTrue(resultSet.next());
				Assert.assertEquals(0, resultSet.getLong("count"));
			}
		}
	}

	private void _assertSegmentsExperienceId(
		long expectedSegmentsExperienceId, FragmentEntryLink fragmentEntryLink,
		LayoutPageTemplateStructureRel layoutPageTemplateStructureRel) {

		fragmentEntryLink =
			_fragmentEntryLinkLocalService.fetchFragmentEntryLink(
				fragmentEntryLink.getFragmentEntryLinkId());

		Assert.assertEquals(
			expectedSegmentsExperienceId,
			fragmentEntryLink.getSegmentsExperienceId());

		layoutPageTemplateStructureRel =
			_layoutPageTemplateStructureRelLocalService.
				fetchLayoutPageTemplateStructureRel(
					layoutPageTemplateStructureRel.
						getLayoutPageTemplateStructureRelId());

		Assert.assertEquals(
			expectedSegmentsExperienceId,
			layoutPageTemplateStructureRel.getSegmentsExperienceId());
	}

	private void _assertSegmentsExperienceNames(String name) throws Exception {
		SegmentsExperience draftSegmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2);

		Assert.assertEquals(
			name, draftSegmentsExperience.getName(LocaleUtil.getSiteDefault()));

		ContentLayoutTestUtil.publishLayout(
			_layout.fetchDraftLayout(), _layout);

		_multiVMPool.clear();

		SegmentsExperience publishedSegmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_publishedSegmentsExperienceId2);

		Assert.assertEquals(
			name,
			publishedSegmentsExperience.getName(LocaleUtil.getSiteDefault()));
	}

	private void _assertSegmentsExperiences(
		SegmentsExperience segmentsExperience1,
		SegmentsExperience segmentsExperience2,
		SegmentsExperience segmentsExperience3,
		SegmentsExperience segmentsExperience4) {

		_assertSegmentsExperience(segmentsExperience1);
		_assertSegmentsExperience(segmentsExperience2);
		_assertSegmentsExperience(segmentsExperience3);

		Assert.assertNull(
			_ctEntryLocalService.fetchCTEntry(
				segmentsExperience4.getCtCollectionId(),
				PortalUtil.getClassNameId(SegmentsExperience.class),
				segmentsExperience4.getSegmentsExperienceId()));
	}

	private void _assertUpgradeException(ModelListener<CTEntry> modelListener)
		throws Exception {

		Bundle bundle = FrameworkUtil.getBundle(
			SegmentsExperienceUpgradeProcessTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		ServiceRegistration<?> serviceRegistration =
			bundleContext.registerService(
				ModelListener.class, modelListener, null);

		try {
			Assert.assertThrows(UpgradeException.class, this::_runUpgrade);
		}
		finally {
			serviceRegistration.unregister();
		}
	}

	private void _deleteCTEntry(
			CTCollection ctCollection, SegmentsExperience segmentsExperience)
		throws Exception {

		_ctEntryLocalService.deleteCTEntry(
			_ctEntryLocalService.fetchCTEntry(
				ctCollection.getCtCollectionId(),
				PortalUtil.getClassNameId(SegmentsExperience.class),
				segmentsExperience.getSegmentsExperienceId()));
	}

	private SegmentsExperience _fetchDraftSegmentsExperience(
			CTCollection ctCollection)
		throws Exception {

		SegmentsExperience segmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			Layout draftLayout = _layout.fetchDraftLayout();

			return _segmentsExperienceLocalService.fetchSegmentsExperience(
				_group.getGroupId(),
				segmentsExperience.getSegmentsExperienceKey(),
				draftLayout.getPlid());
		}
	}

	private LayoutPageTemplateStructureRel _fetchLayoutPageTemplateStructureRel(
		long plid, long segmentsExperienceId) {

		LayoutPageTemplateStructure layoutPageTemplateStructure =
			_layoutPageTemplateStructureLocalService.
				fetchLayoutPageTemplateStructure(_group.getGroupId(), plid);

		return _layoutPageTemplateStructureRelLocalService.
			fetchLayoutPageTemplateStructureRel(
				layoutPageTemplateStructure.getLayoutPageTemplateStructureId(),
				segmentsExperienceId);
	}

	private ModelListener<CTEntry> _getModelListener(
		int changeType, String segmentsExperienceKey) {

		return new BaseModelListener<CTEntry>() {

			@Override
			public void onBeforeCreate(CTEntry ctEntry)
				throws ModelListenerException {

				if ((ctEntry.getChangeType() != changeType) ||
					(ctEntry.getModelClassNameId() != PortalUtil.getClassNameId(
						SegmentsExperience.class))) {

					return;
				}

				try (SafeCloseable safeCloseable =
						CTCollectionThreadLocal.
							setCTCollectionIdWithSafeCloseable(
								ctEntry.getCtCollectionId())) {

					SegmentsExperience segmentsExperience =
						_segmentsExperienceLocalService.fetchSegmentsExperience(
							ctEntry.getModelClassPK());

					if (Objects.equals(
							segmentsExperience.getSegmentsExperienceKey(),
							segmentsExperienceKey)) {

						throw new ModelListenerException();
					}
				}
			}

		};
	}

	private ModelListener<CTEntry> _getModelListener(Layout layout) {
		return new BaseModelListener<CTEntry>() {

			@Override
			public void onBeforeCreate(CTEntry ctEntry)
				throws ModelListenerException {

				if (ctEntry.getModelClassNameId() != PortalUtil.getClassNameId(
						SegmentsExperience.class)) {

					return;
				}

				try (SafeCloseable safeCloseable =
						CTCollectionThreadLocal.
							setCTCollectionIdWithSafeCloseable(
								ctEntry.getCtCollectionId())) {

					Layout draftLayout = layout.fetchDraftLayout();
					SegmentsExperience segmentsExperience =
						_segmentsExperienceLocalService.fetchSegmentsExperience(
							ctEntry.getModelClassPK());

					if (segmentsExperience.getPlid() == draftLayout.getPlid()) {
						throw new ModelListenerException();
					}
				}
			}

		};
	}

	private long _getSegmentsExperienceId(
			long ctCollectionId, long primaryKey, String primaryKeyColumnName,
			String tableName)
		throws Exception {

		try (Connection connection = DataAccess.getConnection();

			PreparedStatement preparedStatement = connection.prepareStatement(
				StringBundler.concat(
					"select segmentsExperienceId from ", tableName,
					" where ctCollectionId = ? and ", primaryKeyColumnName,
					" = ?"))) {

			preparedStatement.setLong(1, ctCollectionId);
			preparedStatement.setLong(2, primaryKey);

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				Assert.assertTrue(resultSet.next());

				return resultSet.getLong("segmentsExperienceId");
			}
		}
	}

	private void _publishCTCollection(CTCollection ctCollection)
		throws Exception {

		_ctCollectionService.publishCTCollection(
			TestPropsValues.getUserId(), ctCollection.getCtCollectionId());

		_multiVMPool.clear();

		ctCollection = _ctCollectionLocalService.getCTCollection(
			ctCollection.getCtCollectionId());

		Assert.assertEquals(
			WorkflowConstants.STATUS_APPROVED, ctCollection.getStatus());
	}

	private void _runUpgrade() throws Exception {
		_runUpgrade(new Version(4, 2, 2));
	}

	private void _runUpgrade(Version version) throws Exception {
		UpgradeProcess[] upgradeProcesses = UpgradeTestUtil.getUpgradeSteps(
			_upgradeStepRegistrator, version);

		for (UpgradeProcess upgradeProcess : upgradeProcesses) {
			upgradeProcess.upgrade();
		}

		_entityCache.clearCache();
		_multiVMPool.clear();
	}

	private void _testUpgradeFrom3_1_1WithCTCollectionAddedLayout()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();

		Layout layout = _addLayoutWithoutDraftSegmentsExperience(ctCollection);

		_runUpgrade(new Version(3, 2, 0));

		_runUpgrade(new Version(4, 2, 2));

		_publishCTCollection(ctCollection);

		_assertDraftLayoutSegmentsExperience(layout);
	}

	private void _testUpgradeFrom3_1_1WithCTCollectionDeletedSegmentsExperience()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_segmentsExperienceLocalService.deleteSegmentsExperience(
				_publishedSegmentsExperienceId2);
		}

		_runUpgrade(new Version(3, 2, 0));

		_runUpgrade(new Version(4, 2, 2));

		_publishCTCollection(ctCollection);

		Assert.assertNull(
			_fragmentEntryLinkLocalService.fetchFragmentEntryLink(
				_fragmentEntryLink2.getFragmentEntryLinkId()));
		Assert.assertNull(
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				_draftSegmentsExperienceId2));
	}

	private void _testUpgradeFrom3_1_1WithCTCollectionDeletedSegmentsExperiencePriorities()
		throws Exception {

		_addLayout();

		SegmentsExperience publishedSegmentsExperience =
			SegmentsTestUtil.addSegmentsExperience(
				_group.getGroupId(), _layout.getPlid());

		CTCollection ctCollection = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_segmentsExperienceLocalService.deleteSegmentsExperience(
				_publishedSegmentsExperienceId2);
		}

		_runUpgrade(new Version(3, 2, 0));

		_runUpgrade(new Version(4, 2, 2));

		_publishCTCollection(ctCollection);

		Layout draftLayout = _layout.fetchDraftLayout();

		SegmentsExperience draftSegmentsExperience =
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				_group.getGroupId(),
				publishedSegmentsExperience.getSegmentsExperienceKey(),
				draftLayout.getPlid());

		Assert.assertEquals(-1, draftSegmentsExperience.getPriority());

		publishedSegmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				publishedSegmentsExperience.getSegmentsExperienceId());

		Assert.assertEquals(-1, publishedSegmentsExperience.getPriority());
	}

	private void _testUpgradeFrom3_1_1WithCTCollectionModifiedSegmentsExperience()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();
		String name = RandomTestUtil.randomString();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_updateSegmentsExperienceIds();

			_updateSegmentsExperience(name, _publishedSegmentsExperienceId2);
		}

		_runUpgrade(new Version(3, 2, 0));

		_runUpgrade(new Version(4, 2, 2));

		_publishCTCollection(ctCollection);

		_assertSegmentsExperienceNames(name);
	}

	private void _testUpgradeFrom3_1_1WithCTCollectionSegmentsExperiences()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_updateSegmentsExperienceIds();

			_segmentsExperienceLocalService.updateSegmentsExperience(
				_segmentsExperienceLocalService.getSegmentsExperience(
					_publishedSegmentsExperienceId2));
		}

		SegmentsExperience segmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2);

		_addSegmentsExperienceWithoutCTEntry(
			ctCollection, segmentsExperience.getPlid(), segmentsExperience);

		_runUpgrade(new Version(3, 2, 0));

		_runUpgrade(new Version(4, 2, 2));

		_publishCTCollection(ctCollection);

		_assertSegmentsExperienceId(
			_draftSegmentsExperienceId1, _fragmentEntryLink1,
			_layoutPageTemplateStructureRel1);
		_assertSegmentsExperienceId(
			_draftSegmentsExperienceId2, _fragmentEntryLink2,
			_layoutPageTemplateStructureRel2);
	}

	private void _testUpgradeFrom3_1_1WithPublishedCTCollectionBeforeUpgradeDeletedSegmentsExperience()
		throws Exception {

		_addLayout();

		CTCollection ctCollection1 = _addCTCollection();

		Layout layout = _addLayoutWithoutDraftSegmentsExperience(ctCollection1);

		_publishCTCollection(ctCollection1);

		Layout draftLayout = layout.fetchDraftLayout();
		SegmentsExperience segmentsExperience = _appendSegmentsExperience(
			layout.getPlid());

		_addFragmentEntryLink(
			draftLayout, segmentsExperience.getSegmentsExperienceId());

		CTCollection ctCollection2 = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection2.getCtCollectionId())) {

			_segmentsExperienceLocalService.deleteSegmentsExperience(
				segmentsExperience.getSegmentsExperienceId());
		}

		_publishCTCollection(ctCollection2);

		_runUpgrade(new Version(3, 2, 0));

		_runUpgrade();
		_runUpgrade();

		_publishCTCollection(
			_ctCollectionService.undoCTCollection(
				ctCollection2.getCtCollectionId(), TestPropsValues.getUserId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString()));

		_entityCache.clearCache();

		SegmentsExperience draftSegmentsExperience =
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				_group.getGroupId(),
				segmentsExperience.getSegmentsExperienceKey(),
				draftLayout.getPlid());

		List<FragmentEntryLink> fragmentEntryLinks =
			_fragmentEntryLinkLocalService.
				getFragmentEntryLinksBySegmentsExperienceId(
					_group.getGroupId(),
					draftSegmentsExperience.getSegmentsExperienceId(),
					draftLayout.getPlid());

		Assert.assertEquals(
			fragmentEntryLinks.toString(), 1, fragmentEntryLinks.size());

		Assert.assertEquals(
			3,
			_resourcePermissionLocalService.getResourcePermissionsCount(
				_group.getCompanyId(), SegmentsExperience.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(
					draftSegmentsExperience.getSegmentsExperienceId())));
	}

	private void _testUpgradeWithCTCollectionAddedLayout() throws Exception {
		_addLayout();

		CTCollection ctCollection = _addCTCollection();

		Layout layout = _addLayoutWithoutDraftSegmentsExperience(ctCollection);

		_runUpgrade();
		_runUpgrade();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_assertDraftLayoutSegmentsExperience(layout);
		}

		_publishCTCollection(ctCollection);

		_assertDraftLayoutSegmentsExperience(layout);

		Layout draftLayout = layout.fetchDraftLayout();

		Assert.assertNotNull(
			_segmentsExperienceLocalService.
				fetchSegmentsExperienceByExternalReferenceCode(
					draftLayout.getExternalReferenceCode() +
						LayoutConstants.EXTERNAL_REFERENCE_CODE_SUFFIX_DEFAULT,
					_group.getGroupId()));
	}

	private void _testUpgradeWithCTCollectionAddedLayoutDuplicateSegmentsExperiencePriority()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();

		Layout layout = _addLayoutWithoutDraftSegmentsExperience(ctCollection);

		Layout draftLayout = null;
		SegmentsExperience segmentsExperience = null;

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			draftLayout = layout.fetchDraftLayout();

			segmentsExperience = _addSegmentsExperience(
				draftLayout.getPlid(),
				_segmentsExperienceLocalService.getSegmentsExperience(
					_segmentsExperienceLocalService.
						fetchDefaultSegmentsExperienceId(layout.getPlid())));
		}

		_runUpgrade();
		_runUpgrade();

		_assertSegmentsExperienceCTEntries(ctCollection);

		_publishCTCollection(ctCollection);

		_assertDraftLayoutSegmentsExperience(layout);

		segmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				segmentsExperience.getSegmentsExperienceId());

		Assert.assertEquals(0, segmentsExperience.getPriority());

		SegmentsExperience defaultSegmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(draftLayout.getPlid()));

		Assert.assertEquals(-1, defaultSegmentsExperience.getPriority());
	}

	private void _testUpgradeWithCTCollectionAddedLayoutsAfterFailedUpgrade()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();

		Layout layout1 = _addLayoutWithoutDraftSegmentsExperience(ctCollection);

		Layout layout2 = _addLayoutWithoutDraftSegmentsExperience(ctCollection);

		_assertUpgradeException(_getModelListener(layout2));

		_assertSegmentsExperienceCTEntries(ctCollection);

		_runUpgrade();

		_publishCTCollection(ctCollection);

		_assertDraftLayoutSegmentsExperience(layout1);
		_assertDraftLayoutSegmentsExperience(layout2);
	}

	private void _testUpgradeWithCTCollectionAddedSegmentsExperience()
		throws Exception {

		_addLayout();

		SegmentsExperience segmentsExperience =
			_addSegmentsExperienceWithoutCTEntry(
				WorkflowConstants.STATUS_DRAFT);

		_runUpgrade();
		_runUpgrade();

		_publishCTCollection(
			_ctCollectionLocalService.getCTCollection(
				segmentsExperience.getCtCollectionId()));

		Assert.assertNotNull(
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				segmentsExperience.getSegmentsExperienceId()));
	}

	private void _testUpgradeWithCTCollectionDeletedDraftSegmentsExperience()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_segmentsExperienceLocalService.deleteSegmentsExperience(
				_draftSegmentsExperienceId2);

			_updateSegmentsExperience(
				RandomTestUtil.randomString(), _publishedSegmentsExperienceId2);
		}

		_runUpgrade();

		Assert.assertNull(_fetchDraftSegmentsExperience(ctCollection));

		_runUpgrade();

		Assert.assertNull(_fetchDraftSegmentsExperience(ctCollection));
	}

	private void _testUpgradeWithCTCollectionDeletedLayout() throws Exception {
		_addLayout();

		CTCollection ctCollection1 = _addCTCollection();

		Layout layout = _addLayoutWithoutDraftSegmentsExperience(ctCollection1);

		_publishCTCollection(ctCollection1);

		CTCollection ctCollection2 = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection2.getCtCollectionId())) {

			_layoutLocalService.deleteLayout(layout.getPlid());
		}

		_runUpgrade();
		_runUpgrade();

		Layout draftLayout = layout.fetchDraftLayout();

		long segmentsExperienceId =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				draftLayout.getPlid());

		_publishCTCollection(ctCollection2);

		Assert.assertNull(
			_layoutLocalService.fetchLayout(draftLayout.getPlid()));
		Assert.assertNull(_layoutLocalService.fetchLayout(layout.getPlid()));
		Assert.assertEquals(
			0,
			_resourcePermissionLocalService.getResourcePermissionsCount(
				_group.getCompanyId(), SegmentsExperience.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(segmentsExperienceId)));
		Assert.assertNull(
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				segmentsExperienceId));
	}

	private void _testUpgradeWithCTCollectionDeletedSegmentsExperience()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();
		FragmentEntryLink fragmentEntryLink = null;

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			fragmentEntryLink = _addFragmentEntryLink(
				_layout.fetchDraftLayout(), _draftSegmentsExperienceId2);

			_fragmentEntryLink2.setCss(RandomTestUtil.randomString());

			_fragmentEntryLink2 =
				_fragmentEntryLinkLocalService.updateFragmentEntryLink(
					_fragmentEntryLink2);

			_updateSegmentsExperience(
				RandomTestUtil.randomString(), _draftSegmentsExperienceId2);

			_segmentsExperienceLocalService.deleteSegmentsExperience(
				_publishedSegmentsExperienceId2);

			_layoutPageTemplateStructureRelLocalService.
				deleteLayoutPageTemplateStructureRel(
					_layoutPageTemplateStructureRel2);
		}

		_runUpgrade();
		_runUpgrade();

		_publishCTCollection(ctCollection);

		Assert.assertNull(
			_fragmentEntryLinkLocalService.fetchFragmentEntryLink(
				_fragmentEntryLink2.getFragmentEntryLinkId()));
		Assert.assertNull(
			_fragmentEntryLinkLocalService.fetchFragmentEntryLink(
				fragmentEntryLink.getFragmentEntryLinkId()));
		Assert.assertNull(
			_layoutPageTemplateStructureRelLocalService.
				fetchLayoutPageTemplateStructureRel(
					_layoutPageTemplateStructureRel2.
						getLayoutPageTemplateStructureRelId()));
		Assert.assertEquals(
			0,
			_resourcePermissionLocalService.getResourcePermissionsCount(
				_group.getCompanyId(), SegmentsExperience.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(_draftSegmentsExperienceId2)));
		Assert.assertNull(
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				_draftSegmentsExperienceId2));
		Assert.assertNull(
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				_publishedSegmentsExperienceId2));
	}

	private void _testUpgradeWithCTCollectionDeletedSegmentsExperienceAddedLayoutPageTemplateStructureRel()
		throws Exception {

		_addLayout();

		_layoutPageTemplateStructureRelLocalService.
			deleteLayoutPageTemplateStructureRel(
				_layoutPageTemplateStructureRel2);

		CTCollection ctCollection = _addCTCollection();
		LayoutPageTemplateStructureRel layoutPageTemplateStructureRel = null;

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			Layout draftLayout = _layout.fetchDraftLayout();

			LayoutPageTemplateStructure layoutPageTemplateStructure =
				_layoutPageTemplateStructureLocalService.
					fetchLayoutPageTemplateStructure(
						_group.getGroupId(), draftLayout.getPlid());

			layoutPageTemplateStructureRel =
				_layoutPageTemplateStructureRelLocalService.
					addLayoutPageTemplateStructureRel(
						TestPropsValues.getUserId(), _group.getGroupId(),
						layoutPageTemplateStructure.
							getLayoutPageTemplateStructureId(),
						_draftSegmentsExperienceId2,
						RandomTestUtil.randomString(),
						ServiceContextTestUtil.getServiceContext(
							_group.getGroupId()));

			_segmentsExperienceLocalService.deleteSegmentsExperience(
				_publishedSegmentsExperienceId2);
		}

		_runUpgrade();
		_runUpgrade();

		_publishCTCollection(ctCollection);

		Assert.assertNull(
			_layoutPageTemplateStructureRelLocalService.
				fetchLayoutPageTemplateStructureRel(
					layoutPageTemplateStructureRel.
						getLayoutPageTemplateStructureRelId()));
		Assert.assertNull(
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				_draftSegmentsExperienceId2));
	}

	private void _testUpgradeWithCTCollectionDeletedSegmentsExperienceAddedResourcePermission()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();
		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_resourcePermissionLocalService.setResourcePermissions(
				_group.getCompanyId(), SegmentsExperience.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(_draftSegmentsExperienceId2), role.getRoleId(),
				new String[] {ActionKeys.VIEW});

			_segmentsExperienceLocalService.deleteSegmentsExperience(
				_publishedSegmentsExperienceId2);
		}

		_runUpgrade();
		_runUpgrade();

		_publishCTCollection(ctCollection);

		Assert.assertEquals(
			0,
			_resourcePermissionLocalService.getResourcePermissionsCount(
				_group.getCompanyId(), SegmentsExperience.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(_draftSegmentsExperienceId2)));
		Assert.assertNull(
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				_draftSegmentsExperienceId2));
	}

	private void _testUpgradeWithCTCollectionDeletedSegmentsExperienceAfterFailedUpgrade()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();
		FragmentEntryLink fragmentEntryLink = _addFragmentEntryLink(
			_layout.fetchDraftLayout(), _draftSegmentsExperienceId2);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			fragmentEntryLink.setCss(RandomTestUtil.randomString());

			fragmentEntryLink =
				_fragmentEntryLinkLocalService.updateFragmentEntryLink(
					fragmentEntryLink);

			_fragmentEntryLink2.setCss(RandomTestUtil.randomString());

			_fragmentEntryLink2 =
				_fragmentEntryLinkLocalService.updateFragmentEntryLink(
					_fragmentEntryLink2);

			_segmentsExperienceLocalService.deleteSegmentsExperience(
				_publishedSegmentsExperienceId2);
		}

		_assertUpgradeException(
			new BaseModelListener<CTEntry>() {

				@Override
				public void onBeforeUpdate(
						CTEntry originalCTEntry, CTEntry ctEntry)
					throws ModelListenerException {

					if ((ctEntry.getChangeType() ==
							CTConstants.CT_CHANGE_TYPE_DELETION) &&
						(ctEntry.getModelClassPK() ==
							_fragmentEntryLink2.getFragmentEntryLinkId())) {

						throw new ModelListenerException();
					}
				}

			});

		_runUpgrade();

		_publishCTCollection(ctCollection);

		Assert.assertNull(
			_fragmentEntryLinkLocalService.fetchFragmentEntryLink(
				_fragmentEntryLink2.getFragmentEntryLinkId()));
		Assert.assertNull(
			_fragmentEntryLinkLocalService.fetchFragmentEntryLink(
				fragmentEntryLink.getFragmentEntryLinkId()));
	}

	private void _testUpgradeWithCTCollectionDraftLayout() throws Exception {
		_addLayout();

		CTCollection ctCollection = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_updateSegmentsExperience(
				RandomTestUtil.randomString(), _draftSegmentsExperienceId2);
			_updateSegmentsExperience(
				RandomTestUtil.randomString(), _publishedSegmentsExperienceId2);

			_updateSegmentsExperienceIds();
		}

		_runUpgrade();

		_assertDraftSegmentsExperienceIds(ctCollection);

		_runUpgrade();

		_assertDraftSegmentsExperienceIds(ctCollection);
	}

	private void _testUpgradeWithCTCollectionDraftLayoutPageTemplateStructureRel()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();
		String data = RandomTestUtil.randomString();
		LayoutPageTemplateStructureRel layoutPageTemplateStructureRel = null;

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_updateSegmentsExperienceIds();

			Layout draftLayout = _layout.fetchDraftLayout();

			LayoutPageTemplateStructure layoutPageTemplateStructure =
				_layoutPageTemplateStructureLocalService.
					fetchLayoutPageTemplateStructure(
						_group.getGroupId(), draftLayout.getPlid());

			layoutPageTemplateStructureRel =
				_layoutPageTemplateStructureRelLocalService.
					addLayoutPageTemplateStructureRel(
						TestPropsValues.getUserId(), _group.getGroupId(),
						layoutPageTemplateStructure.
							getLayoutPageTemplateStructureId(),
						_draftSegmentsExperienceId2, data,
						ServiceContextTestUtil.getServiceContext(
							_group.getGroupId()));
		}

		_runUpgrade();

		_assertLayoutPageTemplateStructureRel(
			ctCollection, data, layoutPageTemplateStructureRel);

		_runUpgrade();

		_assertLayoutPageTemplateStructureRel(
			ctCollection, data, layoutPageTemplateStructureRel);
	}

	private void _testUpgradeWithCTCollectionDuplicateDraftLayoutSegmentsExperiencePriority()
		throws Exception {

		_addLayout();

		Layout draftLayout = _layout.fetchDraftLayout();

		SegmentsTestUtil.addSegmentsExperience(
			_group.getGroupId(), draftLayout.getPlid());

		CTCollection ctCollection = _addCTCollection();
		SegmentsExperience segmentsExperience = null;

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			segmentsExperience = SegmentsTestUtil.addSegmentsExperience(
				_group.getGroupId(), _layout.getPlid());

			_addFragmentEntryLink(
				draftLayout, segmentsExperience.getSegmentsExperienceId());
		}

		_runUpgrade();

		_publishCTCollection(ctCollection);

		Assert.assertNotNull(
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				_group.getGroupId(),
				segmentsExperience.getSegmentsExperienceKey(),
				draftLayout.getPlid()));
	}

	private void _testUpgradeWithCTCollectionDuplicateDraftSegmentsExperience()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();
		long duplicateSegmentsExperienceId = RandomTestUtil.nextLong();

		_db.runSQL(
			StringBundler.concat(
				"insert into SegmentsExperience (mvccVersion, ctCollectionId, ",
				"uuid_, externalReferenceCode, segmentsExperienceId, groupId, ",
				"companyId, userId, userName, createDate, modifiedDate, ",
				"segmentsEntryERC, segmentsEntryScopeERC, ",
				"segmentsExperienceKey, plid, name, priority, active_, ",
				"typeSettings, lastPublishDate) select mvccVersion, ",
				ctCollection.getCtCollectionId(), ", '",
				RandomTestUtil.randomString(), "', '",
				RandomTestUtil.randomString(), "', ",
				duplicateSegmentsExperienceId,
				", groupId, companyId, userId, userName, createDate, ",
				"modifiedDate, segmentsEntryERC, segmentsEntryScopeERC, ",
				"segmentsExperienceKey, plid, name, priority, active_, ",
				"typeSettings, lastPublishDate from SegmentsExperience where ",
				"ctCollectionId = 0 and segmentsExperienceId = ",
				_draftSegmentsExperienceId2));

		String name = RandomTestUtil.randomString();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_updateSegmentsExperience(name, _publishedSegmentsExperienceId2);

			_fragmentEntryLink2 = _updateSegmentsExperienceId(
				_fragmentEntryLink2, duplicateSegmentsExperienceId);
			_layoutPageTemplateStructureRel2 = _updateSegmentsExperienceId(
				_layoutPageTemplateStructureRel2,
				duplicateSegmentsExperienceId);
		}

		_runUpgrade();

		_assertDraftSegmentsExperience(
			ctCollection, duplicateSegmentsExperienceId, name);

		_runUpgrade();

		_assertDraftSegmentsExperience(
			ctCollection, duplicateSegmentsExperienceId, name);
	}

	private void _testUpgradeWithCTCollectionDuplicateSegmentsExperiencePriority()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();
		Layout draftLayout = _layout.fetchDraftLayout();
		String name = RandomTestUtil.randomString();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			SegmentsExperience segmentsExperience =
				SegmentsTestUtil.addSegmentsExperience(
					_group.getGroupId(), _layout.getPlid());

			_segmentsExperienceLocalService.updateSegmentsExperiencePriority(
				TestPropsValues.getUserId(), _publishedSegmentsExperienceId2,
				segmentsExperience.getPriority());

			_updateSegmentsExperience(name, _publishedSegmentsExperienceId2);

			SegmentsTestUtil.addSegmentsExperience(
				_group.getGroupId(), draftLayout.getPlid());
		}

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.segments.internal.upgrade.v4_2_2." +
					"SegmentsExperienceUpgradeProcess",
				LoggerTestUtil.WARN)) {

			_runUpgrade();

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				StringBundler.concat(
					"Priority of segments experience ",
					_draftSegmentsExperienceId2, " for PLID ",
					draftLayout.getPlid(), " in CT collection ",
					ctCollection.getCtCollectionId(), " changed from -2 to -3"),
				logEntry.getMessage());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}

		_assertDraftSegmentsExperience(ctCollection, name);
		_assertDraftSegmentsExperiencePriority(ctCollection, -3);

		_runUpgrade();

		_assertDraftSegmentsExperience(ctCollection, name);
		_assertDraftSegmentsExperiencePriority(ctCollection, -3);
	}

	private void _testUpgradeWithCTCollectionModifiedDraftLayout()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();
		Layout draftLayout = _layout.fetchDraftLayout();
		SegmentsExperience segmentsExperience = null;

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			segmentsExperience = _addSegmentsExperience(
				_layout.getPlid(),
				_segmentsExperienceLocalService.getSegmentsExperience(
					_publishedSegmentsExperienceId2));

			_addFragmentEntryLink(
				draftLayout, segmentsExperience.getSegmentsExperienceId());

			draftLayout.setExternalReferenceCode(RandomTestUtil.randomString());

			draftLayout = _layoutLocalService.updateLayout(draftLayout);
		}

		_runUpgrade();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			Assert.assertNotNull(
				_segmentsExperienceLocalService.fetchSegmentsExperience(
					_group.getGroupId(),
					segmentsExperience.getSegmentsExperienceKey(),
					draftLayout.getPlid()));
		}
	}

	private void _testUpgradeWithCTCollectionModifiedDraftSegmentsExperienceWithoutCTEntry()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_updateSegmentsExperienceIds();
		}

		String name = RandomTestUtil.randomString();

		_updateCTCollectionSegmentsExperienceName(
			ctCollection,
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2),
			name);

		_runUpgrade();
		_runUpgrade();

		_publishCTCollection(ctCollection);

		_assertSegmentsExperienceNames(name);
	}

	private void _testUpgradeWithCTCollectionModifiedSegmentsExperience()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();
		String name = RandomTestUtil.randomString();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_updateSegmentsExperience(name, _publishedSegmentsExperienceId2);

			_updateSegmentsExperienceIds();
		}

		_runUpgrade();

		_assertDraftSegmentsExperience(ctCollection, name);

		_runUpgrade();

		_assertDraftSegmentsExperience(ctCollection, name);
	}

	private void _testUpgradeWithCTCollectionModifiedSegmentsExperiencesAfterFailedUpgrade()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();
		String name = RandomTestUtil.randomString();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_updateSegmentsExperience(name, _publishedSegmentsExperienceId1);
			_updateSegmentsExperience(name, _publishedSegmentsExperienceId2);
		}

		SegmentsExperience segmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_publishedSegmentsExperienceId2);

		_assertUpgradeException(
			_getModelListener(
				CTConstants.CT_CHANGE_TYPE_MODIFICATION,
				segmentsExperience.getSegmentsExperienceKey()));

		_assertSegmentsExperienceCTEntries(ctCollection);

		_runUpgrade();

		_publishCTCollection(ctCollection);

		_assertSegmentsExperienceNames(name);
	}

	private void _testUpgradeWithCTCollectionSegmentsExperienceWithoutCTEntry()
		throws Exception {

		_addLayout();

		SegmentsExperience segmentsExperience1 =
			_addSegmentsExperienceWithoutCTEntry(
				WorkflowConstants.STATUS_DRAFT);
		SegmentsExperience segmentsExperience2 =
			_addSegmentsExperienceWithoutCTEntry(
				WorkflowConstants.STATUS_EXPIRED);
		SegmentsExperience segmentsExperience3 =
			_addSegmentsExperienceWithoutCTEntry(
				WorkflowConstants.STATUS_SCHEDULED);
		SegmentsExperience segmentsExperience4 =
			_addSegmentsExperienceWithoutCTEntry(
				WorkflowConstants.STATUS_APPROVED);

		_runUpgrade();

		_assertSegmentsExperiences(
			segmentsExperience1, segmentsExperience2, segmentsExperience3,
			segmentsExperience4);

		_runUpgrade();

		_assertSegmentsExperiences(
			segmentsExperience1, segmentsExperience2, segmentsExperience3,
			segmentsExperience4);

		_db.runSQL(
			"delete from SegmentsExperience where ctCollectionId = " +
				segmentsExperience4.getCtCollectionId());
	}

	private void _testUpgradeWithCTCollectionSegmentsExperiences()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_updateSegmentsExperienceIds();

			_segmentsExperienceLocalService.updateSegmentsExperience(
				_segmentsExperienceLocalService.getSegmentsExperience(
					_publishedSegmentsExperienceId2));
		}

		SegmentsExperience segmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2);

		_addSegmentsExperienceWithoutCTEntry(
			ctCollection, segmentsExperience.getPlid(), segmentsExperience);

		_runUpgrade();
		_runUpgrade();

		_assertDraftSegmentsExperienceIds(ctCollection);

		String name = RandomTestUtil.randomString();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			SegmentsExperience ctCollectionSegmentsExperience =
				_segmentsExperienceLocalService.fetchSegmentsExperience(
					_group.getGroupId(),
					segmentsExperience.getSegmentsExperienceKey(),
					segmentsExperience.getPlid());

			Assert.assertEquals(
				segmentsExperience, ctCollectionSegmentsExperience);

			ctCollectionSegmentsExperience.setName(
				name, LocaleUtil.getSiteDefault());

			_segmentsExperienceLocalService.updateSegmentsExperience(
				ctCollectionSegmentsExperience);
		}

		_publishCTCollection(ctCollection);

		_assertSegmentsExperienceId(
			_draftSegmentsExperienceId1, _fragmentEntryLink1,
			_layoutPageTemplateStructureRel1);
		_assertSegmentsExperienceId(
			_draftSegmentsExperienceId2, _fragmentEntryLink2,
			_layoutPageTemplateStructureRel2);

		segmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2);

		Assert.assertEquals(
			name, segmentsExperience.getName(LocaleUtil.getSiteDefault()));
	}

	private void _testUpgradeWithCTCollectionsDeletedSegmentsExperience()
		throws Exception {

		_addLayout();

		CTCollection ctCollection1 = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection1.getCtCollectionId())) {

			_segmentsExperienceLocalService.deleteSegmentsExperience(
				_publishedSegmentsExperienceId2);
		}

		CTCollection ctCollection2 = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection2.getCtCollectionId())) {

			_segmentsExperienceLocalService.deleteSegmentsExperience(
				_publishedSegmentsExperienceId2);
		}

		_runUpgrade();
		_runUpgrade();

		CTEntry ctEntry1 = _ctEntryLocalService.fetchCTEntry(
			ctCollection1.getCtCollectionId(),
			PortalUtil.getClassNameId(SegmentsExperience.class),
			_draftSegmentsExperienceId2);

		Assert.assertEquals(
			CTConstants.CT_CHANGE_TYPE_DELETION, ctEntry1.getChangeType());

		CTEntry ctEntry2 = _ctEntryLocalService.fetchCTEntry(
			ctCollection2.getCtCollectionId(),
			PortalUtil.getClassNameId(SegmentsExperience.class),
			_draftSegmentsExperienceId2);

		Assert.assertEquals(
			CTConstants.CT_CHANGE_TYPE_DELETION, ctEntry2.getChangeType());

		_publishCTCollection(ctCollection1);

		Assert.assertNull(
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				_draftSegmentsExperienceId2));
	}

	private void _testUpgradeWithClassPKColumns() throws Exception {
		_addLayout();

		CTCollection ctCollection = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_updateSegmentsExperienceIds();
		}

		try (Connection connection = DataAccess.getConnection()) {
			try {
				_db.alterColumnName(
					connection, "FragmentEntryLink", "plid", "plid2 LONG");
				_db.alterColumnName(
					connection, "LayoutPageTemplateStructure", "plid",
					"classPK LONG");

				_runUpgrade();
				_runUpgrade();
			}
			finally {
				_db.alterColumnName(
					connection, "FragmentEntryLink", "plid2", "plid LONG");
				_db.alterColumnName(
					connection, "LayoutPageTemplateStructure", "classPK",
					"plid LONG");
			}
		}

		_assertDraftSegmentsExperienceIds(ctCollection);
	}

	private void _testUpgradeWithPublishedCTCollection() throws Exception {
		_addLayout();

		CTCollection ctCollection1 = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection1.getCtCollectionId())) {

			_updateSegmentsExperienceIds();
		}

		_publishCTCollection(ctCollection1);

		CTCollection ctCollection2 = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection2.getCtCollectionId())) {

			FragmentEntryLink fragmentEntryLink =
				_fragmentEntryLinkLocalService.getFragmentEntryLink(
					_fragmentEntryLink2.getFragmentEntryLinkId());

			fragmentEntryLink.setCss(RandomTestUtil.randomString());

			_fragmentEntryLinkLocalService.updateFragmentEntryLink(
				fragmentEntryLink);

			LayoutPageTemplateStructureRel layoutPageTemplateStructureRel =
				_layoutPageTemplateStructureRelLocalService.
					getLayoutPageTemplateStructureRel(
						_layoutPageTemplateStructureRel2.
							getLayoutPageTemplateStructureRelId());

			layoutPageTemplateStructureRel.setData(
				RandomTestUtil.randomString());

			_layoutPageTemplateStructureRelLocalService.
				updateLayoutPageTemplateStructureRel(
					layoutPageTemplateStructureRel);
		}

		_publishCTCollection(ctCollection2);

		_runUpgrade();
		_runUpgrade();

		_assertSegmentsExperienceId(
			_publishedSegmentsExperienceId2, _fragmentEntryLink2,
			_layoutPageTemplateStructureRel2);

		_publishCTCollection(
			_ctCollectionLocalService.undoCTCollection(
				ctCollection2.getCtCollectionId(), TestPropsValues.getUserId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString()));

		_assertSegmentsExperienceId(
			_draftSegmentsExperienceId2, _fragmentEntryLink2,
			_layoutPageTemplateStructureRel2);
	}

	private void _testUpgradeWithPublishedCTCollectionBeforeUpgradeAddedLayout()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();

		Layout layout = _addLayoutWithoutDraftSegmentsExperience(ctCollection);

		_publishCTCollection(ctCollection);

		_runUpgrade();
		_runUpgrade();

		_assertDraftLayoutSegmentsExperience(layout);
	}

	private void _testUpgradeWithPublishedCTCollectionBeforeUpgradeAddedSegmentsExperience()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();

		SegmentsExperience segmentsExperience =
			_addSegmentsExperienceWithoutCTEntry(ctCollection);

		SegmentsExperience publishedSegmentsExperience = _addSegmentsExperience(
			ctCollection, _layout.getPlid(), segmentsExperience);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			for (FragmentEntryLink fragmentEntryLink :
					_fragmentEntryLinkLocalService.
						getFragmentEntryLinksBySegmentsExperienceId(
							_group.getGroupId(),
							segmentsExperience.getSegmentsExperienceId(),
							segmentsExperience.getPlid())) {

				_updateSegmentsExperienceId(
					fragmentEntryLink,
					publishedSegmentsExperience.getSegmentsExperienceId());
			}
		}

		_publishCTCollection(ctCollection);

		_runUpgrade();

		_assertPublishedSegmentsExperience(segmentsExperience);

		_runUpgrade();

		_assertPublishedSegmentsExperience(segmentsExperience);
	}

	private void _testUpgradeWithPublishedCTCollectionBeforeUpgradeAddedSegmentsExperienceWithSamePriority()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();

		SegmentsExperience segmentsExperience =
			_addSegmentsExperienceWithoutCTEntry(ctCollection);

		_addSegmentsExperience(
			ctCollection, _layout.getPlid(), segmentsExperience);

		_publishCTCollection(ctCollection);

		Layout draftLayout = _layout.fetchDraftLayout();

		SegmentsExperience draftSegmentsExperience =
			SegmentsTestUtil.addSegmentsExperience(
				_group.getGroupId(), draftLayout.getPlid());

		_runUpgrade();
		_runUpgrade();

		_assertPublishedSegmentsExperience(segmentsExperience);

		segmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				segmentsExperience.getSegmentsExperienceId());

		Assert.assertEquals(-3, segmentsExperience.getPriority());

		draftSegmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				draftSegmentsExperience.getSegmentsExperienceId());

		Assert.assertEquals(-2, draftSegmentsExperience.getPriority());
	}

	private void _testUpgradeWithPublishedCTCollectionBeforeUpgradeAppendedSegmentsExperienceWithSamePriority()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();
		Layout draftLayout = _layout.fetchDraftLayout();
		SegmentsExperience segmentsExperience = null;

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			segmentsExperience = _appendSegmentsExperience(
				draftLayout.getPlid());

			_addFragmentEntryLink(
				draftLayout, segmentsExperience.getSegmentsExperienceId());
		}

		_deleteCTEntry(ctCollection, segmentsExperience);

		_addSegmentsExperience(
			ctCollection, _layout.getPlid(), segmentsExperience);

		_publishCTCollection(ctCollection);

		SegmentsExperience draftSegmentsExperience = _appendSegmentsExperience(
			draftLayout.getPlid());

		_runUpgrade();
		_runUpgrade();

		_assertPublishedSegmentsExperience(segmentsExperience);

		segmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				segmentsExperience.getSegmentsExperienceId());

		Assert.assertEquals(2, segmentsExperience.getPriority());

		draftSegmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				draftSegmentsExperience.getSegmentsExperienceId());

		Assert.assertEquals(1, draftSegmentsExperience.getPriority());
	}

	private void _testUpgradeWithPublishedCTCollectionBeforeUpgradeDeletedLayout()
		throws Exception {

		_addLayout();

		CTCollection ctCollection1 = _addCTCollection();

		Layout layout = _addLayoutWithoutDraftSegmentsExperience(ctCollection1);

		_publishCTCollection(ctCollection1);

		CTCollection ctCollection2 = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection2.getCtCollectionId())) {

			_layoutLocalService.deleteLayout(layout.getPlid());
		}

		_publishCTCollection(ctCollection2);

		_runUpgrade();
		_runUpgrade();

		_publishCTCollection(
			_ctCollectionService.undoCTCollection(
				ctCollection2.getCtCollectionId(), TestPropsValues.getUserId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString()));

		_entityCache.clearCache();

		_assertDraftLayoutSegmentsExperience(
			_layoutLocalService.getLayout(layout.getPlid()));
	}

	private void _testUpgradeWithPublishedCTCollectionBeforeUpgradeDeletedSegmentsExperience()
		throws Exception {

		_addLayout();

		SegmentsExperience draftSegmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2);

		_segmentsExperienceLocalService.deleteSegmentsExperience(
			draftSegmentsExperience);

		CTCollection ctCollection = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_segmentsExperienceLocalService.deleteSegmentsExperience(
				_publishedSegmentsExperienceId2);
		}

		SegmentsExperience segmentsExperience =
			_addSegmentsExperienceWithoutCTEntry(
				ctCollection, draftSegmentsExperience.getPlid(),
				draftSegmentsExperience);

		_publishCTCollection(ctCollection);

		_runUpgrade();
		_runUpgrade();

		Assert.assertNull(
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				segmentsExperience.getSegmentsExperienceId()));
	}

	private void _testUpgradeWithPublishedCTCollectionBeforeUpgradeDeletedSegmentsExperienceDuplicateLayoutPageTemplateStructureRel()
		throws Exception {

		_addLayout();

		Layout draftLayout = _layout.fetchDraftLayout();

		LayoutPageTemplateStructure layoutPageTemplateStructure =
			_layoutPageTemplateStructureLocalService.
				fetchLayoutPageTemplateStructure(
					_group.getGroupId(), draftLayout.getPlid());

		_layoutPageTemplateStructureRelLocalService.
			addLayoutPageTemplateStructureRel(
				TestPropsValues.getUserId(), _group.getGroupId(),
				layoutPageTemplateStructure.getLayoutPageTemplateStructureId(),
				_publishedSegmentsExperienceId2, RandomTestUtil.randomString(),
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		SegmentsExperience draftSegmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2);

		_segmentsExperienceLocalService.deleteSegmentsExperience(
			draftSegmentsExperience);

		CTCollection ctCollection = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_segmentsExperienceLocalService.deleteSegmentsExperience(
				_publishedSegmentsExperienceId2);
		}

		SegmentsExperience segmentsExperience =
			_addSegmentsExperienceWithoutCTEntry(
				ctCollection, draftLayout.getPlid(), draftSegmentsExperience);
		String data = RandomTestUtil.randomString();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			LayoutPageTemplateStructureRel draftLayoutPageTemplateStructureRel =
				_layoutPageTemplateStructureRelLocalService.
					addLayoutPageTemplateStructureRel(
						TestPropsValues.getUserId(), _group.getGroupId(),
						layoutPageTemplateStructure.
							getLayoutPageTemplateStructureId(),
						segmentsExperience.getSegmentsExperienceId(), data,
						ServiceContextTestUtil.getServiceContext(
							_group.getGroupId()));

			_ctEntryLocalService.deleteCTEntry(
				_ctEntryLocalService.fetchCTEntry(
					ctCollection.getCtCollectionId(),
					PortalUtil.getClassNameId(
						LayoutPageTemplateStructureRel.class),
					draftLayoutPageTemplateStructureRel.
						getLayoutPageTemplateStructureRelId()));
		}

		_publishCTCollection(ctCollection);

		_runUpgrade();
		_runUpgrade();

		_publishCTCollection(
			_ctCollectionService.undoCTCollection(
				ctCollection.getCtCollectionId(), TestPropsValues.getUserId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString()));

		_entityCache.clearCache();

		draftSegmentsExperience =
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				_group.getGroupId(),
				draftSegmentsExperience.getSegmentsExperienceKey(),
				draftLayout.getPlid());

		LayoutPageTemplateStructureRel layoutPageTemplateStructureRel =
			_fetchLayoutPageTemplateStructureRel(
				draftLayout.getPlid(),
				draftSegmentsExperience.getSegmentsExperienceId());

		Assert.assertEquals(data, layoutPageTemplateStructureRel.getData());
	}

	private void _testUpgradeWithPublishedCTCollectionBeforeUpgradeDeletedSegmentsExperienceWithoutDraftSegmentsExperience()
		throws Exception {

		_addLayout();

		CTCollection ctCollection1 = _addCTCollection();

		Layout layout = _addLayoutWithoutDraftSegmentsExperience(ctCollection1);

		_publishCTCollection(ctCollection1);

		Layout draftLayout = layout.fetchDraftLayout();
		SegmentsExperience segmentsExperience = _appendSegmentsExperience(
			layout.getPlid());

		_addFragmentEntryLink(
			draftLayout, segmentsExperience.getSegmentsExperienceId());

		CTCollection ctCollection2 = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection2.getCtCollectionId())) {

			_segmentsExperienceLocalService.deleteSegmentsExperience(
				segmentsExperience.getSegmentsExperienceId());
		}

		_publishCTCollection(ctCollection2);

		_runUpgrade();
		_runUpgrade();

		_publishCTCollection(
			_ctCollectionService.undoCTCollection(
				ctCollection2.getCtCollectionId(), TestPropsValues.getUserId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString()));

		_entityCache.clearCache();

		SegmentsExperience draftSegmentsExperience =
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				_group.getGroupId(),
				segmentsExperience.getSegmentsExperienceKey(),
				draftLayout.getPlid());

		List<FragmentEntryLink> fragmentEntryLinks =
			_fragmentEntryLinkLocalService.
				getFragmentEntryLinksBySegmentsExperienceId(
					_group.getGroupId(),
					draftSegmentsExperience.getSegmentsExperienceId(),
					draftLayout.getPlid());

		Assert.assertEquals(
			fragmentEntryLinks.toString(), 1, fragmentEntryLinks.size());

		Assert.assertEquals(
			3,
			_resourcePermissionLocalService.getResourcePermissionsCount(
				_group.getCompanyId(), SegmentsExperience.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(
					draftSegmentsExperience.getSegmentsExperienceId())));
	}

	private void _testUpgradeWithPublishedCTCollectionBeforeUpgradeDeletedSegmentsExperiencesAfterFailedUpgrade()
		throws Exception {

		_addLayout();

		CTCollection ctCollection1 = _addCTCollection();

		Layout layout = _addLayoutWithoutDraftSegmentsExperience(ctCollection1);

		_publishCTCollection(ctCollection1);

		Layout draftLayout = layout.fetchDraftLayout();
		SegmentsExperience segmentsExperience1 = _appendSegmentsExperience(
			layout.getPlid());

		_addFragmentEntryLink(
			draftLayout, segmentsExperience1.getSegmentsExperienceId());

		SegmentsExperience segmentsExperience2 = _appendSegmentsExperience(
			layout.getPlid());

		_addFragmentEntryLink(
			draftLayout, segmentsExperience2.getSegmentsExperienceId());

		CTCollection ctCollection2 = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection2.getCtCollectionId())) {

			_segmentsExperienceLocalService.deleteSegmentsExperience(
				segmentsExperience1.getSegmentsExperienceId());
			_segmentsExperienceLocalService.deleteSegmentsExperience(
				segmentsExperience2.getSegmentsExperienceId());
		}

		_publishCTCollection(ctCollection2);

		_assertUpgradeException(
			_getModelListener(
				CTConstants.CT_CHANGE_TYPE_DELETION,
				segmentsExperience2.getSegmentsExperienceKey()));

		_runUpgrade();

		_publishCTCollection(
			_ctCollectionService.undoCTCollection(
				ctCollection2.getCtCollectionId(), TestPropsValues.getUserId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString()));

		_entityCache.clearCache();

		Assert.assertNotNull(
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				_group.getGroupId(),
				segmentsExperience1.getSegmentsExperienceKey(),
				draftLayout.getPlid()));
		Assert.assertNotNull(
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				_group.getGroupId(),
				segmentsExperience2.getSegmentsExperienceKey(),
				draftLayout.getPlid()));
	}

	private void _testUpgradeWithPublishedCTCollectionBeforeUpgradeDuplicateLayoutPageTemplateStructureRel()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();
		Layout draftLayout = _layout.fetchDraftLayout();

		SegmentsExperience segmentsExperience =
			_addSegmentsExperienceWithoutCTEntry(
				ctCollection, draftLayout.getPlid(),
				_segmentsExperienceLocalService.getSegmentsExperience(
					_draftSegmentsExperienceId2));

		String data = RandomTestUtil.randomString();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			LayoutPageTemplateStructure layoutPageTemplateStructure =
				_layoutPageTemplateStructureLocalService.
					fetchLayoutPageTemplateStructure(
						_group.getGroupId(), segmentsExperience.getPlid());

			_layoutPageTemplateStructureRelLocalService.
				addLayoutPageTemplateStructureRel(
					TestPropsValues.getUserId(), _group.getGroupId(),
					layoutPageTemplateStructure.
						getLayoutPageTemplateStructureId(),
					segmentsExperience.getSegmentsExperienceId(), data,
					ServiceContextTestUtil.getServiceContext(
						_group.getGroupId()));
		}

		_publishCTCollection(ctCollection);

		Assert.assertNotNull(
			_fetchLayoutPageTemplateStructureRel(
				segmentsExperience.getPlid(),
				segmentsExperience.getSegmentsExperienceId()));

		_runUpgrade();
		_runUpgrade();

		LayoutPageTemplateStructureRel layoutPageTemplateStructureRel =
			_fetchLayoutPageTemplateStructureRel(
				segmentsExperience.getPlid(), _draftSegmentsExperienceId2);

		Assert.assertEquals(data, layoutPageTemplateStructureRel.getData());
	}

	private void _testUpgradeWithPublishedCTCollectionBeforeUpgradeModifiedDraftSegmentsExperience()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();
		String name = RandomTestUtil.randomString();
		SegmentsExperience segmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2);

		_updateCTCollectionSegmentsExperienceName(
			ctCollection, segmentsExperience, name);

		Date date = new Date();

		segmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2);

		segmentsExperience.setModifiedDate(
			new Date(date.getTime() + Time.SECOND));
		segmentsExperience.setName(
			RandomTestUtil.randomString(), LocaleUtil.getSiteDefault());

		_segmentsExperienceLocalService.updateSegmentsExperience(
			segmentsExperience);

		_publishCTCollection(ctCollection);

		ctCollection = _ctCollectionLocalService.getCTCollection(
			ctCollection.getCtCollectionId());

		ctCollection.setStatusDate(
			new Date(date.getTime() + (2 * Time.SECOND)));

		_ctCollectionLocalService.updateCTCollection(ctCollection);

		_multiVMPool.clear();

		_runUpgrade();
		_runUpgrade();

		segmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2);

		Assert.assertEquals(
			name, segmentsExperience.getName(LocaleUtil.getSiteDefault()));
	}

	private void _testUpgradeWithPublishedCTCollectionBeforeUpgradeModifiedSegmentsExperience()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();
		String name = RandomTestUtil.randomString();

		_updateSegmentsExperience(
			ctCollection, name, _publishedSegmentsExperienceId2);

		SegmentsExperience draftSegmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2);

		draftSegmentsExperience.setName(name, LocaleUtil.getSiteDefault());

		SegmentsExperience segmentsExperience =
			_addSegmentsExperienceWithoutCTEntry(
				ctCollection, draftSegmentsExperience.getPlid(),
				draftSegmentsExperience);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_fragmentEntryLink2 = _updateSegmentsExperienceId(
				_fragmentEntryLink2,
				segmentsExperience.getSegmentsExperienceId());
			_layoutPageTemplateStructureRel2 = _updateSegmentsExperienceId(
				_layoutPageTemplateStructureRel2,
				segmentsExperience.getSegmentsExperienceId());
		}

		_publishCTCollection(ctCollection);

		_assertSegmentsExperienceId(
			segmentsExperience.getSegmentsExperienceId(), _fragmentEntryLink2,
			_layoutPageTemplateStructureRel2);

		_runUpgrade();
		_runUpgrade();

		Assert.assertNull(
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				segmentsExperience.getSegmentsExperienceId()));

		_assertSegmentsExperienceId(
			_draftSegmentsExperienceId2, _fragmentEntryLink2,
			_layoutPageTemplateStructureRel2);
		_assertSegmentsExperienceNames(name);
	}

	private void _testUpgradeWithPublishedCTCollectionBeforeUpgradeModifiedSegmentsExperiencePriority()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();
		SegmentsExperience draftSegmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2);

		_updateCTCollectionSegmentsExperiencePriority(
			ctCollection, draftSegmentsExperience, -2);

		_publishCTCollection(ctCollection);

		_runUpgrade();
		_runUpgrade();

		draftSegmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2);

		Assert.assertEquals(-2, draftSegmentsExperience.getPriority());
	}

	private void _testUpgradeWithPublishedCTCollectionBeforeUpgradeModifiedSegmentsExperienceWithSamePriority()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();
		String name = RandomTestUtil.randomString();

		_updateSegmentsExperience(
			ctCollection, name, _publishedSegmentsExperienceId2);

		SegmentsExperience segmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2);

		segmentsExperience.setName(name, LocaleUtil.getSiteDefault());
		segmentsExperience.setPriority(0);

		_addSegmentsExperienceWithoutCTEntry(
			ctCollection, segmentsExperience.getPlid(), segmentsExperience);

		_publishCTCollection(ctCollection);

		_runUpgrade();
		_runUpgrade();

		segmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2);

		Assert.assertEquals(
			name, segmentsExperience.getName(LocaleUtil.getSiteDefault()));
		Assert.assertEquals(-1, segmentsExperience.getPriority());
	}

	private void _testUpgradeWithPublishedCTCollectionBeforeUpgradeSwappedSegmentsExperiencePriorities()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();

		SegmentsExperience draftSegmentsExperience1 =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId1);
		SegmentsExperience draftSegmentsExperience2 =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2);

		draftSegmentsExperience1.setPriority(-1);
		draftSegmentsExperience2.setPriority(0);

		_addSegmentsExperienceWithoutCTEntry(
			ctCollection, draftSegmentsExperience1.getPlid(),
			draftSegmentsExperience1);
		_addSegmentsExperienceWithoutCTEntry(
			ctCollection, draftSegmentsExperience2.getPlid(),
			draftSegmentsExperience2);

		_updateSegmentsExperience(
			ctCollection, RandomTestUtil.randomString(),
			_publishedSegmentsExperienceId1);

		_publishCTCollection(ctCollection);

		_runUpgrade();
		_runUpgrade();

		draftSegmentsExperience1 =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId1);

		Assert.assertEquals(-1, draftSegmentsExperience1.getPriority());

		draftSegmentsExperience2 =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2);

		Assert.assertEquals(0, draftSegmentsExperience2.getPriority());
	}

	private void _testUpgradeWithPublishedCTCollectionsBeforeUpgradeDeletedSegmentsExperience()
		throws Exception {

		_addLayout();

		CTCollection ctCollection1 = _addCTCollection();

		Layout layout = _addLayoutWithoutDraftSegmentsExperience(ctCollection1);

		_publishCTCollection(ctCollection1);

		Layout draftLayout = layout.fetchDraftLayout();
		SegmentsExperience segmentsExperience = _appendSegmentsExperience(
			layout.getPlid());

		_addFragmentEntryLink(
			draftLayout, segmentsExperience.getSegmentsExperienceId());

		CTCollection ctCollection2 = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection2.getCtCollectionId())) {

			_segmentsExperienceLocalService.deleteSegmentsExperience(
				segmentsExperience.getSegmentsExperienceId());
		}

		_publishCTCollection(ctCollection2);

		_publishCTCollection(
			_ctCollectionService.undoCTCollection(
				ctCollection2.getCtCollectionId(), TestPropsValues.getUserId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString()));

		_entityCache.clearCache();

		CTCollection ctCollection3 = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection3.getCtCollectionId())) {

			_segmentsExperienceLocalService.deleteSegmentsExperience(
				segmentsExperience.getSegmentsExperienceId());
		}

		_publishCTCollection(ctCollection3);

		_runUpgrade();
		_runUpgrade();

		_publishCTCollection(
			_ctCollectionService.undoCTCollection(
				ctCollection3.getCtCollectionId(), TestPropsValues.getUserId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString()));

		_entityCache.clearCache();

		SegmentsExperience draftSegmentsExperience =
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				_group.getGroupId(),
				segmentsExperience.getSegmentsExperienceKey(),
				draftLayout.getPlid());

		List<FragmentEntryLink> fragmentEntryLinks =
			_fragmentEntryLinkLocalService.
				getFragmentEntryLinksBySegmentsExperienceId(
					_group.getGroupId(),
					draftSegmentsExperience.getSegmentsExperienceId(),
					draftLayout.getPlid());

		Assert.assertEquals(
			fragmentEntryLinks.toString(), 1, fragmentEntryLinks.size());
	}

	private void _testUpgradeWithPublishedCTCollectionsBeforeUpgradeModifiedSegmentsExperience()
		throws Exception {

		_addLayout();

		CTCollection ctCollection1 = _addCTCollection();
		SegmentsExperience segmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2);

		_updateCTCollectionSegmentsExperiencePriority(
			ctCollection1, segmentsExperience,
			segmentsExperience.getPriority() - 1);

		CTCollection ctCollection2 = _addCTCollection();

		_updateCTCollectionSegmentsExperiencePriority(
			ctCollection2, segmentsExperience,
			segmentsExperience.getPriority());

		_publishCTCollection(ctCollection1);
		_publishCTCollection(ctCollection2);

		_segmentsExperienceLocalService.deleteSegmentsExperience(
			segmentsExperience);

		_runUpgrade();
		_runUpgrade();

		Assert.assertEquals(
			2,
			_segmentsExperienceLocalService.getSegmentsExperiencesCount(
				_group.getGroupId(), segmentsExperience.getPlid()));
	}

	private void _testUpgradeWithPublishedCTCollectionsBeforeUpgradeModifiedSegmentsExperienceName()
		throws Exception {

		_addLayout();

		CTCollection ctCollection1 = _addCTCollection();
		SegmentsExperience segmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2);

		_updateCTCollectionSegmentsExperienceName(
			ctCollection1, segmentsExperience, RandomTestUtil.randomString());

		CTCollection ctCollection2 = _addCTCollection();
		String name = RandomTestUtil.randomString();

		_updateCTCollectionSegmentsExperienceName(
			ctCollection2, segmentsExperience, name);

		_publishCTCollection(ctCollection1);
		_publishCTCollection(ctCollection2);

		_runUpgrade();

		segmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2);

		Assert.assertEquals(
			name, segmentsExperience.getName(LocaleUtil.getSiteDefault()));

		_runUpgrade();

		_assertSegmentsExperienceNames(name);
	}

	private void _testUpgradeWithPublishedCTCollectionsDraftSegmentsExperience()
		throws Exception {

		_addLayout();

		SegmentsExperience segmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2);

		CTCollection ctCollection1 = _addCTCollection();

		_db.runSQL(
			StringBundler.concat(
				"update SegmentsExperience set ctCollectionId = ",
				ctCollection1.getCtCollectionId(),
				" where segmentsExperienceId = ", _draftSegmentsExperienceId2));

		CTCollection ctCollection2 = _addCTCollection();

		segmentsExperience = _addSegmentsExperienceWithoutCTEntry(
			ctCollection2, segmentsExperience.getPlid(), segmentsExperience);

		Layout draftLayout = _layout.fetchDraftLayout();

		FragmentEntryLink fragmentEntryLink = _addFragmentEntryLink(
			draftLayout, segmentsExperience.getSegmentsExperienceId());

		LayoutPageTemplateStructureRel layoutPageTemplateStructureRel =
			_fetchLayoutPageTemplateStructureRel(
				draftLayout.getPlid(),
				segmentsExperience.getSegmentsExperienceId());

		_updateCTCollectionStatus(
			ctCollection1, WorkflowConstants.STATUS_APPROVED);
		_updateCTCollectionStatus(
			ctCollection2, WorkflowConstants.STATUS_APPROVED);

		_multiVMPool.clear();

		Assert.assertNull(
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				_draftSegmentsExperienceId2));

		_runUpgrade();
		_runUpgrade();

		SegmentsExperience draftSegmentsExperience =
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				_group.getGroupId(),
				segmentsExperience.getSegmentsExperienceKey(),
				draftLayout.getPlid());

		Assert.assertEquals(
			_draftSegmentsExperienceId2,
			draftSegmentsExperience.getSegmentsExperienceId());

		_assertSegmentsExperienceId(
			_draftSegmentsExperienceId2, _fragmentEntryLink2,
			_layoutPageTemplateStructureRel2);

		Assert.assertNull(
			_layoutPageTemplateStructureRelLocalService.
				fetchLayoutPageTemplateStructureRel(
					layoutPageTemplateStructureRel.
						getLayoutPageTemplateStructureRelId()));

		fragmentEntryLink = _fragmentEntryLinkLocalService.getFragmentEntryLink(
			fragmentEntryLink.getFragmentEntryLinkId());

		Assert.assertEquals(
			_draftSegmentsExperienceId2,
			fragmentEntryLink.getSegmentsExperienceId());
	}

	private void _testUpgradeWithPublishedCTCollectionsInReverseOrderBeforeUpgradeModifiedSegmentsExperienceName()
		throws Exception {

		_addLayout();

		CTCollection ctCollection1 = _addCTCollection();
		String name = RandomTestUtil.randomString();
		SegmentsExperience segmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2);

		_updateCTCollectionSegmentsExperienceName(
			ctCollection1, segmentsExperience, name);

		CTCollection ctCollection2 = _addCTCollection();

		_updateCTCollectionSegmentsExperienceName(
			ctCollection2, segmentsExperience, RandomTestUtil.randomString());

		_publishCTCollection(ctCollection1);
		_publishCTCollection(ctCollection2);

		ctCollection1 = _ctCollectionLocalService.getCTCollection(
			ctCollection1.getCtCollectionId());

		ctCollection2 = _ctCollectionLocalService.getCTCollection(
			ctCollection2.getCtCollectionId());

		Date statusDate = ctCollection2.getStatusDate();

		ctCollection1.setStatusDate(
			new Date(statusDate.getTime() + Time.SECOND));

		_ctCollectionLocalService.updateCTCollection(ctCollection1);

		_multiVMPool.clear();

		_runUpgrade();
		_runUpgrade();

		segmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2);

		Assert.assertEquals(
			name, segmentsExperience.getName(LocaleUtil.getSiteDefault()));
	}

	private void _testUpgradeWithScheduledCTCollectionAddedLayout()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();

		Layout layout = _addLayoutWithoutDraftSegmentsExperience(ctCollection);

		ctCollection.setStatus(WorkflowConstants.STATUS_SCHEDULED);

		ctCollection = _ctCollectionLocalService.updateCTCollection(
			ctCollection);

		_runUpgrade();
		_runUpgrade();

		_ctProcessLocalService.addCTProcess(
			TestPropsValues.getUserId(), ctCollection.getCtCollectionId());

		_assertDraftLayoutSegmentsExperience(layout);
	}

	private void _testUpgradeWithScheduledCTCollectionAddedSegmentsExperience()
		throws Exception {

		_addLayout();

		SegmentsExperience segmentsExperience =
			_addSegmentsExperienceWithoutCTEntry(
				WorkflowConstants.STATUS_SCHEDULED);

		_runUpgrade();
		_runUpgrade();

		_ctProcessLocalService.addCTProcess(
			TestPropsValues.getUserId(),
			segmentsExperience.getCtCollectionId());

		_multiVMPool.clear();

		Assert.assertNotNull(
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				segmentsExperience.getSegmentsExperienceId()));
	}

	private void _testUpgradeWithScheduledCTCollectionDeletedSegmentsExperience()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();
		FragmentEntryLink fragmentEntryLink = null;

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			fragmentEntryLink = _addFragmentEntryLink(
				_layout.fetchDraftLayout(), _draftSegmentsExperienceId2);

			_segmentsExperienceLocalService.deleteSegmentsExperience(
				_publishedSegmentsExperienceId2);
		}

		_updateCTCollectionStatus(
			ctCollection, WorkflowConstants.STATUS_SCHEDULED);

		_runUpgrade();
		_runUpgrade();

		_ctProcessLocalService.addCTProcess(
			TestPropsValues.getUserId(), ctCollection.getCtCollectionId());

		_multiVMPool.clear();

		Assert.assertNull(
			_fragmentEntryLinkLocalService.fetchFragmentEntryLink(
				fragmentEntryLink.getFragmentEntryLinkId()));
		Assert.assertEquals(
			0,
			_resourcePermissionLocalService.getResourcePermissionsCount(
				_group.getCompanyId(), SegmentsExperience.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(_draftSegmentsExperienceId2)));
		Assert.assertNull(
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				_draftSegmentsExperienceId2));
	}

	private void _testUpgradeWithUndoneCTCollection() throws Exception {
		_addLayout();

		CTCollection ctCollection = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_updateSegmentsExperience(
				RandomTestUtil.randomString(), _draftSegmentsExperienceId1);
			_updateSegmentsExperience(
				RandomTestUtil.randomString(), _publishedSegmentsExperienceId1);

			_fragmentEntryLink1.setCss(RandomTestUtil.randomString());

			_fragmentEntryLink1 =
				_fragmentEntryLinkLocalService.updateFragmentEntryLink(
					_fragmentEntryLink1);

			_layoutPageTemplateStructureRel1.setData(
				RandomTestUtil.randomString());

			_layoutPageTemplateStructureRel1 =
				_layoutPageTemplateStructureRelLocalService.
					updateLayoutPageTemplateStructureRel(
						_layoutPageTemplateStructureRel1);
		}

		_publishCTCollection(ctCollection);

		_db.runSQL(
			StringBundler.concat(
				"update FragmentEntryLink set segmentsExperienceId = ",
				_publishedSegmentsExperienceId1, " where ctCollectionId = ",
				ctCollection.getCtCollectionId(), " and fragmentEntryLinkId = ",
				_fragmentEntryLink1.getFragmentEntryLinkId()));
		_db.runSQL(
			StringBundler.concat(
				"update LayoutPageTemplateStructureRel set ",
				"segmentsExperienceId = ", _publishedSegmentsExperienceId1,
				" where ctCollectionId = ", ctCollection.getCtCollectionId(),
				" and lPageTemplateStructureRelId = ",
				_layoutPageTemplateStructureRel1.
					getLayoutPageTemplateStructureRelId()));

		_assertCTCollectionSegmentsExperienceId(
			ctCollection, _publishedSegmentsExperienceId1);

		_runUpgrade();
		_runUpgrade();

		_assertSegmentsExperienceId(
			_draftSegmentsExperienceId1, _fragmentEntryLink1,
			_layoutPageTemplateStructureRel1);
		_assertCTCollectionSegmentsExperienceId(
			ctCollection, _draftSegmentsExperienceId1);

		_publishCTCollection(
			_ctCollectionService.undoCTCollection(
				ctCollection.getCtCollectionId(), TestPropsValues.getUserId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString()));

		_entityCache.clearCache();

		_assertSegmentsExperienceId(
			_draftSegmentsExperienceId1, _fragmentEntryLink1,
			_layoutPageTemplateStructureRel1);
	}

	private void _testUpgradeWithUndoneCTCollectionBeforeUpgradeDeletedSegmentsExperience()
		throws Exception {

		_addLayout();

		CTCollection ctCollection1 = _addCTCollection();

		Layout layout = _addLayoutWithoutDraftSegmentsExperience(ctCollection1);

		_publishCTCollection(ctCollection1);

		Layout draftLayout = layout.fetchDraftLayout();
		SegmentsExperience segmentsExperience = _appendSegmentsExperience(
			layout.getPlid());

		FragmentEntryLink fragmentEntryLink = _addFragmentEntryLink(
			draftLayout, segmentsExperience.getSegmentsExperienceId());

		CTCollection ctCollection2 = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection2.getCtCollectionId())) {

			_segmentsExperienceLocalService.deleteSegmentsExperience(
				segmentsExperience.getSegmentsExperienceId());
		}

		_publishCTCollection(ctCollection2);

		_publishCTCollection(
			_ctCollectionService.undoCTCollection(
				ctCollection2.getCtCollectionId(), TestPropsValues.getUserId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString()));

		_runUpgrade();
		_runUpgrade();

		SegmentsExperience draftSegmentsExperience =
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				_group.getGroupId(),
				segmentsExperience.getSegmentsExperienceKey(),
				draftLayout.getPlid());

		fragmentEntryLink = _fragmentEntryLinkLocalService.getFragmentEntryLink(
			fragmentEntryLink.getFragmentEntryLinkId());

		Assert.assertEquals(
			draftSegmentsExperience.getSegmentsExperienceId(),
			fragmentEntryLink.getSegmentsExperienceId());
	}

	private void _testUpgradeWithoutCTCollectionIdAndSegmentsExperienceIdColumns()
		throws Exception {

		_addLayout();

		_updateSegmentsExperienceIds();

		try (Connection connection = DataAccess.getConnection()) {
			try {
				_db.alterColumnName(
					connection, "FragmentEntryLink", "ctCollectionId",
					"ctCollectionId2 LONG default 0 not null");
				_db.alterColumnName(
					connection, "FragmentEntryLink", "segmentsExperienceId",
					"segmentsExperienceId2 LONG");
				_db.alterColumnName(
					connection, "LayoutPageTemplateStructure", "plid",
					"classPK LONG");
				_db.alterColumnName(
					connection, "LayoutPageTemplateStructureRel",
					"ctCollectionId",
					"ctCollectionId2 LONG default 0 not null");

				_runUpgrade();
				_runUpgrade();
			}
			finally {
				_db.alterColumnName(
					connection, "FragmentEntryLink", "ctCollectionId2",
					"ctCollectionId LONG default 0 not null");
				_db.alterColumnName(
					connection, "FragmentEntryLink", "segmentsExperienceId2",
					"segmentsExperienceId LONG");
				_db.alterColumnName(
					connection, "LayoutPageTemplateStructure", "classPK",
					"plid LONG");
				_db.alterColumnName(
					connection, "LayoutPageTemplateStructureRel",
					"ctCollectionId2",
					"ctCollectionId LONG default 0 not null");
			}
		}

		_assertSegmentsExperienceId(
			_publishedSegmentsExperienceId1, _fragmentEntryLink1,
			_layoutPageTemplateStructureRel1);
	}

	private void _testUpgradeWithoutSegmentsExperienceResourcePermissions()
		throws Exception {

		_addLayout();

		_resourcePermissionLocalService.deleteResourcePermissions(
			_group.getCompanyId(), SegmentsExperience.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL, _draftSegmentsExperienceId2);

		_runUpgrade();
		_runUpgrade();

		Assert.assertEquals(
			3,
			_resourcePermissionLocalService.getResourcePermissionsCount(
				_group.getCompanyId(), SegmentsExperience.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(_draftSegmentsExperienceId2)));
	}

	private void _updateCTCollectionSegmentsExperienceName(
			CTCollection ctCollection,
			SegmentsExperience draftSegmentsExperience, String name)
		throws Exception {

		_updateSegmentsExperience(
			ctCollection, name, _publishedSegmentsExperienceId2);

		SegmentsExperience ctCollectionSegmentsExperience =
			(SegmentsExperience)draftSegmentsExperience.clone();

		ctCollectionSegmentsExperience.setName(
			name, LocaleUtil.getSiteDefault());

		_addSegmentsExperienceWithoutCTEntry(
			ctCollection, draftSegmentsExperience.getPlid(),
			ctCollectionSegmentsExperience);
	}

	private void _updateCTCollectionSegmentsExperiencePriority(
			CTCollection ctCollection,
			SegmentsExperience draftSegmentsExperience, int priority)
		throws Exception {

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			SegmentsExperience publishedSegmentsExperience =
				_segmentsExperienceLocalService.getSegmentsExperience(
					_publishedSegmentsExperienceId2);

			publishedSegmentsExperience.setPriority(priority);

			_segmentsExperienceLocalService.updateSegmentsExperience(
				publishedSegmentsExperience);
		}

		SegmentsExperience ctCollectionSegmentsExperience =
			(SegmentsExperience)draftSegmentsExperience.clone();

		ctCollectionSegmentsExperience.setPriority(priority);

		_addSegmentsExperienceWithoutCTEntry(
			ctCollection, draftSegmentsExperience.getPlid(),
			ctCollectionSegmentsExperience);
	}

	private void _updateCTCollectionStatus(
		CTCollection ctCollection, int status) {

		ctCollection.setStatus(status);
		ctCollection.setStatusDate(new Date());

		_ctCollectionLocalService.updateCTCollection(ctCollection);
	}

	private void _updateSegmentsExperience(
			CTCollection ctCollection, String name, long segmentsExperienceId)
		throws Exception {

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_updateSegmentsExperience(name, segmentsExperienceId);
		}
	}

	private void _updateSegmentsExperience(
			String name, long segmentsExperienceId)
		throws Exception {

		SegmentsExperience segmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				segmentsExperienceId);

		segmentsExperience.setName(name, LocaleUtil.getSiteDefault());

		_segmentsExperienceLocalService.updateSegmentsExperience(
			segmentsExperience);
	}

	private FragmentEntryLink _updateSegmentsExperienceId(
		FragmentEntryLink fragmentEntryLink, long segmentsExperienceId) {

		fragmentEntryLink.setSegmentsExperienceId(segmentsExperienceId);

		return _fragmentEntryLinkLocalService.updateFragmentEntryLink(
			fragmentEntryLink);
	}

	private LayoutPageTemplateStructureRel _updateSegmentsExperienceId(
		LayoutPageTemplateStructureRel layoutPageTemplateStructureRel,
		long segmentsExperienceId) {

		layoutPageTemplateStructureRel.setSegmentsExperienceId(
			segmentsExperienceId);

		return _layoutPageTemplateStructureRelLocalService.
			updateLayoutPageTemplateStructureRel(
				layoutPageTemplateStructureRel);
	}

	private void _updateSegmentsExperienceIds() {
		_fragmentEntryLink1 = _updateSegmentsExperienceId(
			_fragmentEntryLink1, _publishedSegmentsExperienceId1);
		_fragmentEntryLink2 = _updateSegmentsExperienceId(
			_fragmentEntryLink2, _publishedSegmentsExperienceId2);
		_layoutPageTemplateStructureRel1 = _updateSegmentsExperienceId(
			_layoutPageTemplateStructureRel1, _publishedSegmentsExperienceId1);
		_layoutPageTemplateStructureRel2 = _updateSegmentsExperienceId(
			_layoutPageTemplateStructureRel2, _publishedSegmentsExperienceId2);
	}

	@Inject
	private CTCollectionLocalService _ctCollectionLocalService;

	@Inject
	private CTCollectionService _ctCollectionService;

	@Inject
	private CTEntryLocalService _ctEntryLocalService;

	@Inject
	private CTProcessLocalService _ctProcessLocalService;

	private final DB _db = DBManagerUtil.getDB();
	private long _draftSegmentsExperienceId1;
	private long _draftSegmentsExperienceId2;

	@Inject
	private EntityCache _entityCache;

	private FragmentEntryLink _fragmentEntryLink1;
	private FragmentEntryLink _fragmentEntryLink2;

	@Inject
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	private Group _group;
	private Layout _layout;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutPageTemplateStructureLocalService
		_layoutPageTemplateStructureLocalService;

	private LayoutPageTemplateStructureRel _layoutPageTemplateStructureRel1;
	private LayoutPageTemplateStructureRel _layoutPageTemplateStructureRel2;

	@Inject
	private LayoutPageTemplateStructureRelLocalService
		_layoutPageTemplateStructureRelLocalService;

	@Inject
	private MultiVMPool _multiVMPool;

	private long _publishedSegmentsExperienceId1;
	private long _publishedSegmentsExperienceId2;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	@Inject(
		filter = "(&(component.name=com.liferay.segments.internal.upgrade.registry.SegmentsServiceUpgradeStepRegistrator))"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}