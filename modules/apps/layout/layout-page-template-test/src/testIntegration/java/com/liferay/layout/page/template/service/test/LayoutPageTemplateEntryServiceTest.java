/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.page.template.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.admin.constants.LayoutAdminPortletKeys;
import com.liferay.layout.page.template.constants.LayoutPageTemplateActionKeys;
import com.liferay.layout.page.template.constants.LayoutPageTemplateCollectionTypeConstants;
import com.liferay.layout.page.template.constants.LayoutPageTemplateConstants;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.exception.LayoutPageTemplateEntryNameException;
import com.liferay.layout.page.template.exception.LayoutPageTemplateEntryPlidException;
import com.liferay.layout.page.template.exception.LayoutPageTemplateEntryPreviewFileEntryIdException;
import com.liferay.layout.page.template.model.LayoutPageTemplateCollection;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateCollectionLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryService;
import com.liferay.layout.page.template.service.persistence.LayoutPageTemplateEntryPersistence;
import com.liferay.layout.page.template.service.persistence.impl.constants.LayoutPersistenceConstants;
import com.liferay.layout.page.template.test.util.LayoutPageTemplateTestUtil;
import com.liferay.layout.test.util.DesignLibraryTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.MasterLayoutException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutPrototype;
import com.liferay.portal.kernel.model.LayoutSetPrototype;
import com.liferay.portal.kernel.model.Repository;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.ResourcePermission;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.portletfilerepository.PortletFileRepository;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.repository.model.FileVersion;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.LayoutPrototypeLocalService;
import com.liferay.portal.kernel.service.LayoutSetPrototypeLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.transaction.Propagation;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.test.rule.PersistenceTestRule;
import com.liferay.portal.test.rule.TransactionalTestRule;
import com.liferay.segments.service.SegmentsExperienceLocalService;
import com.liferay.sites.kernel.util.Sites;

import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Jürgen Kappler
 */
@RunWith(Arquillian.class)
public class LayoutPageTemplateEntryServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE,
			PersistenceTestRule.INSTANCE,
			new TransactionalTestRule(
				Propagation.REQUIRED,
				LayoutPersistenceConstants.BUNDLE_SYMBOLIC_NAME));

	@Before
	public void setUp() throws Exception {
		_group1 = GroupTestUtil.addGroup();

		_layoutPageTemplateCollection =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateCollection(
				_group1.getGroupId());

		_serviceContext = ServiceContextTestUtil.getServiceContext(
			_group1, TestPropsValues.getUserId());
	}

	@FeatureFlag("LPD-57283")
	@Test
	@TestInfo({"LPD-109973", "LPD-116161"})
	public void testAddLayoutPageTemplateEntry() throws Exception {
		FeatureFlagTestUtil.invokeFeatureFlagListeners(
			_group1.getCompanyId(), true, "LPD-57283");

		_testAddLayoutPageTemplateEntry();
		_testAddLayoutPageTemplateEntryByTypeAndStatus();
		_testAddLayoutPageTemplateEntryWithDesignLibraryMasterLayout();
		_testAddLayoutPageTemplateEntryWithDuplicateDisplayPageName();
		_testAddLayoutPageTemplateEntryWithLayoutPrototype();
		_testAddLayoutPageTemplateEntryWithPlid();
		_testAddLayoutPageTemplateEntryWithPlidFromAnotherGroup();
		_testAddLayoutPageTemplateEntryWithPlidWithLayoutSetPrototype();
		_testAddLayoutPageTemplateEntryWithPlidWithOwnerPermission();
		_testAddLayoutPageTemplateEntryWithPlidWithoutPermissions();
		_testAddLayoutPageTemplateEntryWithPreviewFileEntryFromDifferentGroup();
		_testAddLayoutPageTemplateEntryWithSameLayoutPageTemplateCollection();
		_testAddLayoutPageTemplateEntryWithoutAddPermission();
	}

	@Test
	public void testCopyLayoutPageTemplateEntry() throws Exception {
		_testCopyLayoutPageTemplateEntry();
		_testCopyLayoutPageTemplateEntryWithPermissions();
		_testCopyLayoutPageTemplateEntryWithPreviewFileEntry();
		_testCopyLayoutPageTemplateEntryWithoutPermissions();
	}

	@Test
	public void testCreateLayoutPageTemplateEntryFromLayout() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(_group1);

		RoleTestUtil.removeResourcePermission(
			RoleConstants.GUEST, Layout.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(layout.getPlid()), ActionKeys.VIEW);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_addUser())) {

			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() ->
					_layoutPageTemplateEntryService.
						createLayoutPageTemplateEntryFromLayout(
							_segmentsExperienceLocalService.
								fetchDefaultSegmentsExperienceId(
									layout.getPlid()),
							layout, RandomTestUtil.randomString(),
							_layoutPageTemplateCollection.
								getLayoutPageTemplateCollectionId(),
							_serviceContext));
		}
	}

	@Test
	public void testDeleteLayoutPageTemplateEntries() throws Exception {
		LayoutPageTemplateEntry layoutPageTemplateEntry1 =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId());

		LayoutPageTemplateEntry layoutPageTemplateEntry2 =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId());

		_layoutPageTemplateEntryService.deleteLayoutPageTemplateEntries(
			new long[] {
				layoutPageTemplateEntry1.getLayoutPageTemplateEntryId(),
				layoutPageTemplateEntry2.getLayoutPageTemplateEntryId()
			});

		Assert.assertNull(
			_layoutPageTemplateEntryPersistence.fetchByPrimaryKey(
				layoutPageTemplateEntry1.getLayoutPageTemplateEntryId()));

		Assert.assertNull(
			_layoutPageTemplateEntryPersistence.fetchByPrimaryKey(
				layoutPageTemplateEntry2.getLayoutPageTemplateEntryId()));
	}

	@Test
	public void testDeleteLayoutPageTemplateEntry() throws Exception {
		_testDeleteLayoutPageTemplateEntry();
		_testDeleteLayoutPageTemplateEntryByExternalReferenceCode();
		_testDeleteLayoutPageTemplateEntryByExternalReferenceCodeWithoutDeletePermission();
		_testDeleteLayoutPageTemplateEntryWithLayoutPrototype();
	}

	@Test
	public void testGetLayoutPageCollectionsAndLayoutPageTemplateEntries()
		throws Exception {

		_testGetLayoutPageCollectionsAndLayoutPageTemplateEntries();
		_testGetLayoutPageCollectionsAndLayoutPageTemplateEntriesWithKeywordsAndApprovedStatus();
		_testGetLayoutPageCollectionsAndLayoutPageTemplateEntriesWithKeywordsAndParentLayoutPageCollection();
		_testGetLayoutPageCollectionsAndLayoutPageTemplateEntriesWithKeywordsAndParentLayoutPageCollectionDefault();
	}

	@Test
	public void testGetLayoutPageTemplateEntryByExternalReferenceCode()
		throws Exception {

		_testGetLayoutPageTemplateEntryByExternalReferenceCode();
		_testGetLayoutPageTemplateEntryByExternalReferenceCodeWithoutPermissions();
	}

	@Test
	public void testUpdateLayoutPageTemplateEntry() throws Exception {
		_testUpdateLayoutPageTemplateEntryDefaultTemplate();
		_testUpdateLayoutPageTemplateEntryName();
		_testUpdateLayoutPageTemplateEntryWithPreviewFileEntryFromDifferentGroup();
	}

	@Test
	public void testUpdateStatus() throws PortalException {
		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId());

		layoutPageTemplateEntry = _layoutPageTemplateEntryService.updateStatus(
			layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
			WorkflowConstants.STATUS_PENDING);

		LayoutPageTemplateEntry persistedLayoutPageTemplateEntry =
			_layoutPageTemplateEntryPersistence.fetchByPrimaryKey(
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId());

		Assert.assertEquals(
			WorkflowConstants.STATUS_PENDING,
			persistedLayoutPageTemplateEntry.getStatus());
	}

	private LayoutPageTemplateEntry _addLayoutPageTemplateEntry(long plid)
		throws Exception {

		return _layoutPageTemplateEntryService.addLayoutPageTemplateEntry(
			null, _group1.getGroupId(),
			_layoutPageTemplateCollection.getLayoutPageTemplateCollectionId(),
			null, 0, null, RandomTestUtil.randomString(),
			LayoutPageTemplateEntryTypeConstants.BASIC, 0, false, plid, 0,
			WorkflowConstants.STATUS_DRAFT, _serviceContext);
	}

	private FileEntry _addPreviewFileEntry(Group group) throws Exception {
		Repository repository = _portletFileRepository.addPortletRepository(
			group.getGroupId(), LayoutAdminPortletKeys.GROUP_PAGES,
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));

		return _portletFileRepository.addPortletFileEntry(
			group.getGroupId(), TestPropsValues.getUserId(), null, 0,
			LayoutAdminPortletKeys.GROUP_PAGES, repository.getDlFolderId(),
			new byte[0], RandomTestUtil.randomString() + ".png",
			ContentTypes.IMAGE_PNG, false);
	}

	private User _addUser() throws Exception {
		User user = UserTestUtil.addUser();

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_roleLocalService.addUserRole(user.getUserId(), role.getRoleId());

		RoleTestUtil.addResourcePermission(
			role, LayoutPageTemplateConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_GROUP, String.valueOf(_group1.getGroupId()),
			LayoutPageTemplateActionKeys.ADD_LAYOUT_PAGE_TEMPLATE_ENTRY);

		return user;
	}

	private void _testAddLayoutPageTemplateEntry() throws Exception {
		String name = RandomTestUtil.randomString();

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				name);

		LayoutPageTemplateEntry persistedLayoutPageTemplateEntry =
			_layoutPageTemplateEntryPersistence.fetchByPrimaryKey(
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId());

		Assert.assertEquals(name, persistedLayoutPageTemplateEntry.getName());

		LayoutSetPrototype layoutSetPrototype =
			LayoutTestUtil.addLayoutSetPrototype(RandomTestUtil.randomString());

		LayoutPageTemplateCollection layoutPageTemplateCollection =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateCollection(
				layoutSetPrototype.getGroupId());

		LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
			layoutPageTemplateCollection.getLayoutPageTemplateCollectionId(),
			name);

		AssertUtils.assertFailure(
			LayoutPageTemplateEntryNameException.MustNotBeDuplicate.class,
			StringBundler.concat(
				"Duplicate layout page template for group ",
				_group1.getGroupId(), " with name ", name),
			() -> LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				name));
		AssertUtils.assertFailure(
			LayoutPageTemplateEntryNameException.MustNotBeDuplicate.class,
			StringBundler.concat(
				"Duplicate layout page template for group ",
				layoutSetPrototype.getGroupId(), " with name ", name),
			() -> LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				name));
		AssertUtils.assertFailure(
			LayoutPageTemplateEntryNameException.MustNotBeNull.class,
			"Name must not be null",
			() -> LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				StringPool.BLANK));
		AssertUtils.assertFailure(
			LayoutPageTemplateEntryNameException.MustNotBeNull.class,
			"Name must not be null",
			() -> LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				null));
		AssertUtils.assertFailure(
			LayoutPageTemplateEntryNameException.
				MustNotContainInvalidCharacters.class,
			"Invalid character in name &",
			() -> LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				"Test %&# Name"));

		LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
			_layoutPageTemplateCollection.getLayoutPageTemplateCollectionId(),
			"你好andこんにちは");
		LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
			_layoutPageTemplateCollection.getLayoutPageTemplateCollectionId(),
			name, LayoutPageTemplateEntryTypeConstants.WIDGET_PAGE,
			WorkflowConstants.STATUS_APPROVED);
	}

	private void _testAddLayoutPageTemplateEntryByTypeAndStatus()
		throws Exception {

		String name = RandomTestUtil.randomString();

		LayoutPageTemplateCollection layoutPageTemplateCollection =
			_layoutPageTemplateCollectionLocalService.
				addLayoutPageTemplateCollection(
					null, TestPropsValues.getUserId(), _group1.getGroupId(),
					LayoutPageTemplateConstants.
						PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
					null, RandomTestUtil.randomString(), StringPool.BLANK,
					LayoutPageTemplateCollectionTypeConstants.DISPLAY_PAGE,
					_serviceContext);

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				name, LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
				WorkflowConstants.STATUS_DRAFT);

		Assert.assertEquals(name, layoutPageTemplateEntry.getName());
		Assert.assertEquals(
			LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
			layoutPageTemplateEntry.getType());
		Assert.assertEquals(
			WorkflowConstants.STATUS_DRAFT,
			layoutPageTemplateEntry.getStatus());
	}

	private void _testAddLayoutPageTemplateEntryWithDesignLibraryMasterLayout()
		throws Exception {

		Group designLibraryGroup = DesignLibraryTestUtil.addDesignLibraryGroup(
			_group1.getGroupId(), true);

		LayoutPageTemplateEntry designLibraryMasterLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				designLibraryGroup.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
				WorkflowConstants.STATUS_APPROVED);

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryService.addLayoutPageTemplateEntry(
				null, _group1.getGroupId(),
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.BASIC,
				designLibraryMasterLayoutPageTemplateEntry.getPlid(),
				WorkflowConstants.STATUS_DRAFT, _serviceContext);

		LayoutTestUtil.assertMasterLayout(
			_layoutLocalService.getLayout(layoutPageTemplateEntry.getPlid()),
			designLibraryMasterLayoutPageTemplateEntry.
				getExternalReferenceCode(),
			designLibraryGroup.getExternalReferenceCode(),
			designLibraryMasterLayoutPageTemplateEntry.getPlid());

		LayoutPageTemplateEntry designLibraryBasicLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				designLibraryGroup.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.BASIC,
				WorkflowConstants.STATUS_APPROVED);

		Assert.assertThrows(
			MasterLayoutException.class,
			() -> _layoutPageTemplateEntryService.addLayoutPageTemplateEntry(
				null, _group1.getGroupId(),
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.BASIC,
				designLibraryBasicLayoutPageTemplateEntry.getPlid(),
				WorkflowConstants.STATUS_DRAFT, _serviceContext));

		Group disconnectedDesignLibraryGroup =
			DesignLibraryTestUtil.addDesignLibraryGroup(
				_group1.getGroupId(), false);

		LayoutPageTemplateEntry
			disconnectedDesignLibraryMasterLayoutPageTemplateEntry =
				LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
					disconnectedDesignLibraryGroup.getGroupId(),
					LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
					WorkflowConstants.STATUS_APPROVED);

		Assert.assertThrows(
			MasterLayoutException.class,
			() -> _layoutPageTemplateEntryService.addLayoutPageTemplateEntry(
				null, _group1.getGroupId(), 0, null,
				_portal.getClassNameId(Group.class.getName()), null,
				RandomTestUtil.randomString(),
				disconnectedDesignLibraryMasterLayoutPageTemplateEntry.
					getPlid(),
				WorkflowConstants.STATUS_DRAFT, _serviceContext));
		Assert.assertThrows(
			MasterLayoutException.class,
			() -> _layoutPageTemplateEntryService.addLayoutPageTemplateEntry(
				null, _group1.getGroupId(),
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.BASIC,
				disconnectedDesignLibraryMasterLayoutPageTemplateEntry.
					getPlid(),
				WorkflowConstants.STATUS_DRAFT, _serviceContext));
	}

	private void _testAddLayoutPageTemplateEntryWithDuplicateDisplayPageName()
		throws Exception {

		String name = RandomTestUtil.randomString();

		LayoutPageTemplateCollection layoutPageTemplateCollection =
			_layoutPageTemplateCollectionLocalService.
				addLayoutPageTemplateCollection(
					null, TestPropsValues.getUserId(), _group1.getGroupId(),
					LayoutPageTemplateConstants.
						PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
					null, RandomTestUtil.randomString(), StringPool.BLANK,
					LayoutPageTemplateCollectionTypeConstants.DISPLAY_PAGE,
					_serviceContext);

		LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
			layoutPageTemplateCollection.getLayoutPageTemplateCollectionId(),
			name, LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
			WorkflowConstants.STATUS_DRAFT);

		LayoutPageTemplateCollection targetLayoutPageTemplateCollection =
			_layoutPageTemplateCollectionLocalService.
				addLayoutPageTemplateCollection(
					null, TestPropsValues.getUserId(), _group1.getGroupId(),
					LayoutPageTemplateConstants.
						PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
					null, RandomTestUtil.randomString(), StringPool.BLANK,
					LayoutPageTemplateCollectionTypeConstants.DISPLAY_PAGE,
					_serviceContext);

		LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
			targetLayoutPageTemplateCollection.
				getLayoutPageTemplateCollectionId(),
			name, LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
			WorkflowConstants.STATUS_DRAFT);

		Assert.assertEquals(
			2,
			_layoutPageTemplateEntryService.getLayoutPageTemplateEntriesCount(
				_group1.getGroupId(), name,
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE));

		try {
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				targetLayoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				name, LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
				WorkflowConstants.STATUS_DRAFT);

			Assert.fail();
		}
		catch (LayoutPageTemplateEntryNameException.MustNotBeDuplicate
					layoutPageTemplateEntryNameException) {

			if (_log.isDebugEnabled()) {
				_log.debug(layoutPageTemplateEntryNameException);
			}
		}
	}

	private void _testAddLayoutPageTemplateEntryWithLayoutPrototype()
		throws Exception {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.WIDGET_PAGE,
				WorkflowConstants.STATUS_APPROVED);

		LayoutPageTemplateEntry persistedLayoutPageTemplateEntry =
			_layoutPageTemplateEntryPersistence.fetchByPrimaryKey(
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId());

		Assert.assertEquals(
			layoutPageTemplateEntry.getName(),
			persistedLayoutPageTemplateEntry.getName());

		Assert.assertNotEquals(
			0, layoutPageTemplateEntry.getLayoutPrototypeId());

		LayoutPrototype layoutPrototype =
			_layoutPrototypeLocalService.fetchLayoutPrototype(
				layoutPageTemplateEntry.getLayoutPrototypeId());

		Assert.assertNotNull(layoutPrototype);
		Assert.assertEquals(
			layoutPageTemplateEntry.getName(),
			layoutPrototype.getName(LocaleUtil.getMostRelevantLocale()));
	}

	private void _testAddLayoutPageTemplateEntryWithPlid() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(_group1);

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_addLayoutPageTemplateEntry(layout.getPlid());

		Assert.assertEquals(
			layout.getPlid(), layoutPageTemplateEntry.getPlid());
	}

	private void _testAddLayoutPageTemplateEntryWithPlidFromAnotherGroup()
		throws Exception {

		_group2 = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group2);

		try {
			_addLayoutPageTemplateEntry(layout.getPlid());

			Assert.fail();
		}
		catch (LayoutPageTemplateEntryPlidException
					layoutPageTemplateEntryPlidException) {

			Assert.assertEquals(
				layout.getPlid(), layoutPageTemplateEntryPlidException.plid);
		}
	}

	private void _testAddLayoutPageTemplateEntryWithPlidWithLayoutSetPrototype()
		throws Exception {

		LayoutSetPrototype layoutSetPrototype =
			LayoutTestUtil.addLayoutSetPrototype(RandomTestUtil.randomString());

		UnicodeProperties settingsUnicodeProperties =
			layoutSetPrototype.getSettingsProperties();

		settingsUnicodeProperties.setProperty("layoutsUpdateable", "false");

		layoutSetPrototype.setSettingsProperties(settingsUnicodeProperties);

		layoutSetPrototype =
			_layoutSetPrototypeLocalService.updateLayoutSetPrototype(
				layoutSetPrototype);

		_sites.updateLayoutSetPrototypesLinks(
			_group1, layoutSetPrototype.getLayoutSetPrototypeId(), 0, true,
			false);

		User user = _addUser();

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			user.getUserId(), _group1);

		Layout layoutSetPrototypeLayout = LayoutTestUtil.addTypeContentLayout(
			layoutSetPrototype.getGroup(), true, false);

		layout.setLayoutSetPrototypeLayoutERC(
			layoutSetPrototypeLayout.getExternalReferenceCode());

		layout = _layoutLocalService.updateLayout(layout);

		Assert.assertFalse(layout.isLayoutUpdateable());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			LayoutPageTemplateEntry layoutPageTemplateEntry =
				_addLayoutPageTemplateEntry(layout.getPlid());

			Assert.assertEquals(
				layout.getPlid(), layoutPageTemplateEntry.getPlid());
		}
	}

	private void _testAddLayoutPageTemplateEntryWithPlidWithOwnerPermission()
		throws Exception {

		User user = _addUser();

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			user.getUserId(), _group1);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			LayoutPageTemplateEntry layoutPageTemplateEntry =
				_addLayoutPageTemplateEntry(layout.getPlid());

			Assert.assertEquals(
				layout.getPlid(), layoutPageTemplateEntry.getPlid());
		}
	}

	private void _testAddLayoutPageTemplateEntryWithPlidWithoutPermissions()
		throws Exception {

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group1);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_addUser())) {

			_addLayoutPageTemplateEntry(layout.getPlid());

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
		}
	}

	private void _testAddLayoutPageTemplateEntryWithPreviewFileEntryFromDifferentGroup()
		throws Exception {

		FileEntry fileEntry = _addPreviewFileEntry(GroupTestUtil.addGroup());

		try {
			_layoutPageTemplateEntryService.addLayoutPageTemplateEntry(
				null, _group1.getGroupId(),
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				null, 0, null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.BASIC,
				fileEntry.getFileEntryId(), false, 0, 0,
				WorkflowConstants.STATUS_APPROVED, _serviceContext);

			Assert.fail();
		}
		catch (LayoutPageTemplateEntryPreviewFileEntryIdException
					layoutPageTemplateEntryPreviewFileEntryIdException) {
		}
	}

	private void _testAddLayoutPageTemplateEntryWithSameLayoutPageTemplateCollection()
		throws Exception {

		List<LayoutPageTemplateEntry> originalLayoutPageTemplateEntries =
			_layoutPageTemplateEntryPersistence.findByG_L(
				_layoutPageTemplateCollection.getGroupId(),
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId());

		LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
			_layoutPageTemplateCollection.getLayoutPageTemplateCollectionId());

		LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
			_layoutPageTemplateCollection.getLayoutPageTemplateCollectionId());

		List<LayoutPageTemplateEntry> actualLayoutPageTemplateEntries =
			_layoutPageTemplateEntryPersistence.findByG_L(
				_layoutPageTemplateCollection.getGroupId(),
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId());

		Assert.assertEquals(
			actualLayoutPageTemplateEntries.toString(),
			originalLayoutPageTemplateEntries.size() + 2,
			actualLayoutPageTemplateEntries.size());
	}

	private void _testAddLayoutPageTemplateEntryWithoutAddPermission()
		throws Exception {

		try {
			UserTestUtil.setUser(
				UserTestUtil.addGroupUser(_group1, RoleConstants.SITE_MEMBER));

			_layoutPageTemplateEntryService.addLayoutPageTemplateEntry(
				RandomTestUtil.randomString(), _group1.getGroupId(),
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.BASIC, 0,
				WorkflowConstants.STATUS_DRAFT, _serviceContext);

			Assert.fail();
		}
		catch (PrincipalException principalException) {
		}
		finally {
			UserTestUtil.setUser(TestPropsValues.getUser());
		}
	}

	private void _testCopyLayoutPageTemplateEntry() throws Exception {
		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId());

		LayoutPageTemplateEntry copiedLayoutPageTemplateEntry =
			_layoutPageTemplateEntryService.copyLayoutPageTemplateEntry(
				_group1.getGroupId(),
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId(), false,
				ServiceContextTestUtil.getServiceContext(_group1.getGroupId()));

		Assert.assertEquals(
			layoutPageTemplateEntry.getGroupId(),
			copiedLayoutPageTemplateEntry.getGroupId());
		Assert.assertEquals(
			layoutPageTemplateEntry.getCompanyId(),
			copiedLayoutPageTemplateEntry.getCompanyId());
		Assert.assertEquals(
			layoutPageTemplateEntry.getLayoutPageTemplateCollectionId(),
			copiedLayoutPageTemplateEntry.getLayoutPageTemplateCollectionId());
		Assert.assertNotEquals(
			layoutPageTemplateEntry.getLayoutPageTemplateEntryKey(),
			copiedLayoutPageTemplateEntry.getLayoutPageTemplateEntryKey());
		Assert.assertEquals(
			layoutPageTemplateEntry.getClassNameId(),
			copiedLayoutPageTemplateEntry.getClassNameId());
		Assert.assertEquals(
			layoutPageTemplateEntry.getClassTypeId(),
			copiedLayoutPageTemplateEntry.getClassTypeId());
		Assert.assertTrue(
			StringUtil.startsWith(
				copiedLayoutPageTemplateEntry.getName(),
				StringBundler.concat(
					layoutPageTemplateEntry.getName(), " (",
					_language.get(LocaleUtil.getSiteDefault(), "copy"), ")")));
		Assert.assertEquals(
			layoutPageTemplateEntry.getType(),
			copiedLayoutPageTemplateEntry.getType());
		Assert.assertEquals(
			0, copiedLayoutPageTemplateEntry.getPreviewFileEntryId());
		Assert.assertNotEquals(
			layoutPageTemplateEntry.getPlid(),
			copiedLayoutPageTemplateEntry.getPlid());
	}

	private void _testCopyLayoutPageTemplateEntryWithPermissions()
		throws Exception {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId());

		LayoutPageTemplateEntry copiedLayoutPageTemplateEntry =
			_layoutPageTemplateEntryService.copyLayoutPageTemplateEntry(
				_group1.getGroupId(),
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId(), true,
				ServiceContextTestUtil.getServiceContext(_group1.getGroupId()));

		Assert.assertEquals(
			layoutPageTemplateEntry.getGroupId(),
			copiedLayoutPageTemplateEntry.getGroupId());
		Assert.assertEquals(
			layoutPageTemplateEntry.getCompanyId(),
			copiedLayoutPageTemplateEntry.getCompanyId());
		Assert.assertEquals(
			layoutPageTemplateEntry.getLayoutPageTemplateCollectionId(),
			copiedLayoutPageTemplateEntry.getLayoutPageTemplateCollectionId());
		Assert.assertNotEquals(
			layoutPageTemplateEntry.getLayoutPageTemplateEntryKey(),
			copiedLayoutPageTemplateEntry.getLayoutPageTemplateEntryKey());
		Assert.assertEquals(
			layoutPageTemplateEntry.getClassNameId(),
			copiedLayoutPageTemplateEntry.getClassNameId());
		Assert.assertEquals(
			layoutPageTemplateEntry.getClassTypeId(),
			copiedLayoutPageTemplateEntry.getClassTypeId());
		Assert.assertTrue(
			StringUtil.startsWith(
				copiedLayoutPageTemplateEntry.getName(),
				StringBundler.concat(
					layoutPageTemplateEntry.getName(), " (",
					_language.get(LocaleUtil.getDefault(), "copy"), ")")));
		Assert.assertEquals(
			layoutPageTemplateEntry.getType(),
			copiedLayoutPageTemplateEntry.getType());
		Assert.assertEquals(
			0, copiedLayoutPageTemplateEntry.getPreviewFileEntryId());
		Assert.assertNotEquals(
			layoutPageTemplateEntry.getPlid(),
			copiedLayoutPageTemplateEntry.getPlid());

		List<ResourcePermission> expectedResourcePermissions =
			_resourcePermissionLocalService.getResourcePermissions(
				layoutPageTemplateEntry.getCompanyId(),
				LayoutPageTemplateEntry.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(
					layoutPageTemplateEntry.getLayoutPageTemplateEntryId()));

		int actualResourcePermissionsCount =
			_resourcePermissionLocalService.getResourcePermissionsCount(
				copiedLayoutPageTemplateEntry.getCompanyId(),
				LayoutPageTemplateEntry.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(
					copiedLayoutPageTemplateEntry.
						getLayoutPageTemplateEntryId()));

		Assert.assertEquals(
			expectedResourcePermissions.toString(),
			expectedResourcePermissions.size(), actualResourcePermissionsCount);
	}

	private void _testCopyLayoutPageTemplateEntryWithPreviewFileEntry()
		throws Exception {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId());

		FileEntry fileEntry = _addPreviewFileEntry(_group1);

		layoutPageTemplateEntry =
			_layoutPageTemplateEntryService.updateLayoutPageTemplateEntry(
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
				fileEntry.getFileEntryId());

		LayoutPageTemplateEntry copiedLayoutPageTemplateEntry =
			_layoutPageTemplateEntryService.copyLayoutPageTemplateEntry(
				_group1.getGroupId(),
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId(), false,
				ServiceContextTestUtil.getServiceContext(_group1.getGroupId()));

		Assert.assertNotEquals(
			layoutPageTemplateEntry.getPreviewFileEntryId(),
			copiedLayoutPageTemplateEntry.getPreviewFileEntryId());

		FileEntry copiedFileEntry = _portletFileRepository.getPortletFileEntry(
			copiedLayoutPageTemplateEntry.getPreviewFileEntryId());

		Assert.assertEquals(
			copiedLayoutPageTemplateEntry.getLayoutPageTemplateEntryId() +
				"_preview.png",
			copiedFileEntry.getFileName());
		Assert.assertEquals(
			fileEntry.getExtension(), copiedFileEntry.getExtension());

		FileVersion copiedFileVersion = copiedFileEntry.getFileVersion();

		Assert.assertEquals(
			WorkflowConstants.STATUS_APPROVED, copiedFileVersion.getStatus());
	}

	private void _testCopyLayoutPageTemplateEntryWithoutPermissions()
		throws Exception {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId());

		RoleTestUtil.removeResourcePermission(
			RoleConstants.GUEST, LayoutPageTemplateEntry.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId()),
			ActionKeys.VIEW);

		User user = UserTestUtil.addUser();

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_roleLocalService.addUserRole(user.getUserId(), role.getRoleId());

		RoleTestUtil.addResourcePermission(
			role, LayoutPageTemplateConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_GROUP, String.valueOf(_group1.getGroupId()),
			LayoutPageTemplateActionKeys.ADD_LAYOUT_PAGE_TEMPLATE_ENTRY);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			_layoutPageTemplateEntryService.copyLayoutPageTemplateEntry(
				_group1.getGroupId(),
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId(), false,
				ServiceContextTestUtil.getServiceContext(_group1.getGroupId()));

			Assert.fail();
		}
		catch (PrincipalException principalException) {
		}
	}

	private void _testDeleteLayoutPageTemplateEntry() throws Exception {
		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId());

		_layoutPageTemplateEntryService.deleteLayoutPageTemplateEntry(
			layoutPageTemplateEntry.getLayoutPageTemplateEntryId());

		Assert.assertNull(
			_layoutPageTemplateEntryPersistence.fetchByPrimaryKey(
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId()));
	}

	private void _testDeleteLayoutPageTemplateEntryByExternalReferenceCode()
		throws Exception {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId());

		_layoutPageTemplateEntryService.deleteLayoutPageTemplateEntry(
			layoutPageTemplateEntry.getExternalReferenceCode(),
			layoutPageTemplateEntry.getGroupId());

		Assert.assertNull(
			_layoutPageTemplateEntryLocalService.fetchLayoutPageTemplateEntry(
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId()));
	}

	private void _testDeleteLayoutPageTemplateEntryByExternalReferenceCodeWithoutDeletePermission()
		throws Exception {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId());

		try {
			UserTestUtil.setUser(
				UserTestUtil.addGroupUser(_group1, RoleConstants.SITE_MEMBER));

			_layoutPageTemplateEntryService.deleteLayoutPageTemplateEntry(
				layoutPageTemplateEntry.getExternalReferenceCode(),
				layoutPageTemplateEntry.getGroupId());

			Assert.fail();
		}
		catch (PrincipalException principalException) {
		}
		finally {
			UserTestUtil.setUser(TestPropsValues.getUser());
		}
	}

	private void _testDeleteLayoutPageTemplateEntryWithLayoutPrototype()
		throws Exception {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.WIDGET_PAGE,
				WorkflowConstants.STATUS_APPROVED);

		_layoutPageTemplateEntryService.deleteLayoutPageTemplateEntry(
			layoutPageTemplateEntry.getLayoutPageTemplateEntryId());

		Assert.assertNull(
			_layoutPageTemplateEntryPersistence.fetchByPrimaryKey(
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId()));
		Assert.assertNull(
			_layoutPrototypeLocalService.fetchLayoutPrototype(
				layoutPageTemplateEntry.getLayoutPrototypeId()));
	}

	private void _testGetLayoutPageCollectionsAndLayoutPageTemplateEntries()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		LayoutPageTemplateCollection layoutPageTemplateCollection =
			_layoutPageTemplateCollectionLocalService.
				addLayoutPageTemplateCollection(
					null, TestPropsValues.getUserId(), group.getGroupId(),
					LayoutPageTemplateConstants.
						PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
					null, RandomTestUtil.randomString(), null,
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
					serviceContext);

		LayoutPageTemplateCollection parentLayoutPageTemplateCollection =
			_layoutPageTemplateCollectionLocalService.
				addLayoutPageTemplateCollection(
					null, TestPropsValues.getUserId(), group.getGroupId(),
					layoutPageTemplateCollection.
						getLayoutPageTemplateCollectionId(),
					null, RandomTestUtil.randomString(), null,
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
					serviceContext);

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), group.getGroupId(),
				parentLayoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE, 0,
				WorkflowConstants.STATUS_APPROVED, serviceContext);

		List<Object> layoutPageCollectionsAndLayoutPageTemplateEntries =
			_layoutPageTemplateEntryService.
				getLayoutPageCollectionsAndLayoutPageTemplateEntries(
					group.getGroupId(),
					LayoutPageTemplateConstants.
						PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
					QueryUtil.ALL_POS, QueryUtil.ALL_POS, null);

		Assert.assertTrue(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				layoutPageTemplateCollection));
		Assert.assertFalse(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				parentLayoutPageTemplateCollection));
		Assert.assertFalse(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				layoutPageTemplateEntry));

		Assert.assertEquals(
			1,
			_layoutPageTemplateEntryService.
				getLayoutPageCollectionsAndLayoutPageTemplateEntriesCount(
					group.getGroupId(),
					LayoutPageTemplateConstants.
						PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE));

		layoutPageCollectionsAndLayoutPageTemplateEntries =
			_layoutPageTemplateEntryService.
				getLayoutPageCollectionsAndLayoutPageTemplateEntries(
					group.getGroupId(),
					layoutPageTemplateCollection.
						getLayoutPageTemplateCollectionId(),
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
					QueryUtil.ALL_POS, QueryUtil.ALL_POS, null);

		Assert.assertFalse(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				layoutPageTemplateCollection));
		Assert.assertTrue(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				parentLayoutPageTemplateCollection));
		Assert.assertFalse(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				layoutPageTemplateEntry));

		Assert.assertEquals(
			1,
			_layoutPageTemplateEntryService.
				getLayoutPageCollectionsAndLayoutPageTemplateEntriesCount(
					group.getGroupId(),
					layoutPageTemplateCollection.
						getLayoutPageTemplateCollectionId(),
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE));

		layoutPageCollectionsAndLayoutPageTemplateEntries =
			_layoutPageTemplateEntryService.
				getLayoutPageCollectionsAndLayoutPageTemplateEntries(
					group.getGroupId(),
					parentLayoutPageTemplateCollection.
						getLayoutPageTemplateCollectionId(),
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
					QueryUtil.ALL_POS, QueryUtil.ALL_POS, null);

		Assert.assertFalse(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				layoutPageTemplateCollection));
		Assert.assertFalse(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				parentLayoutPageTemplateCollection));
		Assert.assertTrue(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				layoutPageTemplateEntry));

		Assert.assertEquals(
			1,
			_layoutPageTemplateEntryService.
				getLayoutPageCollectionsAndLayoutPageTemplateEntriesCount(
					group.getGroupId(),
					parentLayoutPageTemplateCollection.
						getLayoutPageTemplateCollectionId(),
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE));
	}

	private void _testGetLayoutPageCollectionsAndLayoutPageTemplateEntriesWithKeywordsAndApprovedStatus()
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group1.getGroupId());

		LayoutPageTemplateCollection layoutPageTemplateCollection =
			_layoutPageTemplateCollectionLocalService.
				addLayoutPageTemplateCollection(
					null, TestPropsValues.getUserId(), _group1.getGroupId(),
					LayoutPageTemplateConstants.
						PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
					null, "Layout Page Template Collection", null,
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
					serviceContext);

		LayoutPageTemplateCollection parentLayoutPageTemplateCollection =
			_layoutPageTemplateCollectionLocalService.
				addLayoutPageTemplateCollection(
					null, TestPropsValues.getUserId(), _group1.getGroupId(),
					layoutPageTemplateCollection.
						getLayoutPageTemplateCollectionId(),
					null, "Parent Layout Page Template Collection", null,
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
					serviceContext);

		LayoutPageTemplateCollection parentParentLayoutPageTemplateCollection =
			_layoutPageTemplateCollectionLocalService.
				addLayoutPageTemplateCollection(
					null, TestPropsValues.getUserId(), _group1.getGroupId(),
					parentLayoutPageTemplateCollection.
						getLayoutPageTemplateCollectionId(),
					null, "Parent Parent Layout Page Template Collection", null,
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
					serviceContext);

		LayoutPageTemplateEntry layoutPageTemplateEntry1 =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), _group1.getGroupId(),
				parentLayoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				null, "Layout Page Template Entry One",
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE, 0,
				WorkflowConstants.STATUS_APPROVED, serviceContext);

		LayoutPageTemplateEntry layoutPageTemplateEntry2 =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), _group1.getGroupId(),
				parentLayoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				null, "Layout Page Template Entry Two",
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE, 0,
				WorkflowConstants.STATUS_DRAFT, serviceContext);

		List<Object> layoutPageCollectionsAndLayoutPageTemplateEntries =
			_layoutPageTemplateEntryService.
				getLayoutPageCollectionsAndLayoutPageTemplateEntries(
					_group1.getGroupId(),
					parentLayoutPageTemplateCollection.
						getLayoutPageTemplateCollectionId(),
					0, 0, "Entry",
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
					WorkflowConstants.STATUS_APPROVED, QueryUtil.ALL_POS,
					QueryUtil.ALL_POS, null);

		Assert.assertFalse(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				layoutPageTemplateCollection));
		Assert.assertFalse(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				parentLayoutPageTemplateCollection));
		Assert.assertFalse(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				parentParentLayoutPageTemplateCollection));
		Assert.assertTrue(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				layoutPageTemplateEntry1));
		Assert.assertFalse(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				layoutPageTemplateEntry2));

		Assert.assertEquals(
			1,
			_layoutPageTemplateEntryService.
				getLayoutPageCollectionsAndLayoutPageTemplateEntriesCount(
					_group1.getGroupId(),
					parentLayoutPageTemplateCollection.
						getLayoutPageTemplateCollectionId(),
					0, 0, "Entry",
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
					WorkflowConstants.STATUS_APPROVED));
	}

	private void _testGetLayoutPageCollectionsAndLayoutPageTemplateEntriesWithKeywordsAndParentLayoutPageCollection()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		LayoutPageTemplateCollection layoutPageTemplateCollection =
			_layoutPageTemplateCollectionLocalService.
				addLayoutPageTemplateCollection(
					null, TestPropsValues.getUserId(), group.getGroupId(),
					LayoutPageTemplateConstants.
						PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
					null, "Layout Page Template Collection", null,
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
					serviceContext);

		LayoutPageTemplateCollection parentLayoutPageTemplateCollection =
			_layoutPageTemplateCollectionLocalService.
				addLayoutPageTemplateCollection(
					null, TestPropsValues.getUserId(), group.getGroupId(),
					layoutPageTemplateCollection.
						getLayoutPageTemplateCollectionId(),
					null, "Parent Layout Page Template Collection", null,
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
					serviceContext);

		LayoutPageTemplateCollection parentParentLayoutPageTemplateCollection =
			_layoutPageTemplateCollectionLocalService.
				addLayoutPageTemplateCollection(
					null, TestPropsValues.getUserId(), group.getGroupId(),
					parentLayoutPageTemplateCollection.
						getLayoutPageTemplateCollectionId(),
					null, "Parent Parent Layout Page Template Collection", null,
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
					serviceContext);

		LayoutPageTemplateEntry layoutPageTemplateEntry1 =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), group.getGroupId(),
				parentLayoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				null, "Layout Page Template Entry One",
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE, 0,
				WorkflowConstants.STATUS_APPROVED, serviceContext);

		LayoutPageTemplateEntry layoutPageTemplateEntry2 =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), group.getGroupId(),
				parentLayoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				null, "Layout Page Template Entry Two",
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE, 0,
				WorkflowConstants.STATUS_DRAFT, serviceContext);

		List<Object> layoutPageCollectionsAndLayoutPageTemplateEntries =
			_layoutPageTemplateEntryService.
				getLayoutPageCollectionsAndLayoutPageTemplateEntries(
					group.getGroupId(),
					parentLayoutPageTemplateCollection.
						getLayoutPageTemplateCollectionId(),
					0, 0, "Layout",
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
					WorkflowConstants.STATUS_ANY, QueryUtil.ALL_POS,
					QueryUtil.ALL_POS, null);

		Assert.assertFalse(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				layoutPageTemplateCollection));
		Assert.assertFalse(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				parentLayoutPageTemplateCollection));
		Assert.assertTrue(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				parentParentLayoutPageTemplateCollection));
		Assert.assertTrue(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				layoutPageTemplateEntry1));
		Assert.assertTrue(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				layoutPageTemplateEntry2));

		Assert.assertEquals(
			3,
			_layoutPageTemplateEntryService.
				getLayoutPageCollectionsAndLayoutPageTemplateEntriesCount(
					group.getGroupId(),
					parentLayoutPageTemplateCollection.
						getLayoutPageTemplateCollectionId(),
					0, 0, "Layout",
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
					WorkflowConstants.STATUS_ANY));

		layoutPageCollectionsAndLayoutPageTemplateEntries =
			_layoutPageTemplateEntryService.
				getLayoutPageCollectionsAndLayoutPageTemplateEntries(
					group.getGroupId(),
					parentLayoutPageTemplateCollection.
						getLayoutPageTemplateCollectionId(),
					0, 0, "Entry",
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
					WorkflowConstants.STATUS_ANY, QueryUtil.ALL_POS,
					QueryUtil.ALL_POS, null);

		Assert.assertFalse(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				layoutPageTemplateCollection));
		Assert.assertFalse(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				parentLayoutPageTemplateCollection));
		Assert.assertFalse(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				parentParentLayoutPageTemplateCollection));
		Assert.assertTrue(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				layoutPageTemplateEntry1));
		Assert.assertTrue(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				layoutPageTemplateEntry2));

		Assert.assertEquals(
			2,
			_layoutPageTemplateEntryService.
				getLayoutPageCollectionsAndLayoutPageTemplateEntriesCount(
					group.getGroupId(),
					parentLayoutPageTemplateCollection.
						getLayoutPageTemplateCollectionId(),
					0, 0, "Entry",
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
					WorkflowConstants.STATUS_ANY));
	}

	private void _testGetLayoutPageCollectionsAndLayoutPageTemplateEntriesWithKeywordsAndParentLayoutPageCollectionDefault()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		LayoutPageTemplateCollection layoutPageTemplateCollection =
			_layoutPageTemplateCollectionLocalService.
				addLayoutPageTemplateCollection(
					null, TestPropsValues.getUserId(), group.getGroupId(),
					LayoutPageTemplateConstants.
						PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
					null, "Layout Page Template Collection", null,
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
					serviceContext);

		LayoutPageTemplateCollection parentLayoutPageTemplateCollection =
			_layoutPageTemplateCollectionLocalService.
				addLayoutPageTemplateCollection(
					null, TestPropsValues.getUserId(), group.getGroupId(),
					layoutPageTemplateCollection.
						getLayoutPageTemplateCollectionId(),
					null, "Parent Layout Page Template Collection", null,
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
					serviceContext);

		LayoutPageTemplateCollection parentParentLayoutPageTemplateCollection =
			_layoutPageTemplateCollectionLocalService.
				addLayoutPageTemplateCollection(
					null, TestPropsValues.getUserId(), group.getGroupId(),
					parentLayoutPageTemplateCollection.
						getLayoutPageTemplateCollectionId(),
					null, "Parent Parent Layout Page Template Collection", null,
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
					serviceContext);

		LayoutPageTemplateEntry layoutPageTemplateEntry1 =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), group.getGroupId(),
				parentLayoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				null, "Layout Page Template Entry One",
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE, 0,
				WorkflowConstants.STATUS_APPROVED, serviceContext);

		LayoutPageTemplateEntry layoutPageTemplateEntry2 =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), group.getGroupId(),
				parentLayoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				null, "Layout Page Template Entry Two",
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE, 0,
				WorkflowConstants.STATUS_DRAFT, serviceContext);

		List<Object> layoutPageCollectionsAndLayoutPageTemplateEntries =
			_layoutPageTemplateEntryService.
				getLayoutPageCollectionsAndLayoutPageTemplateEntries(
					group.getGroupId(), -1, 0, 0, "Layout",
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
					WorkflowConstants.STATUS_ANY, QueryUtil.ALL_POS,
					QueryUtil.ALL_POS, null);

		Assert.assertTrue(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				layoutPageTemplateCollection));
		Assert.assertTrue(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				parentLayoutPageTemplateCollection));
		Assert.assertTrue(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				parentParentLayoutPageTemplateCollection));
		Assert.assertTrue(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				layoutPageTemplateEntry1));
		Assert.assertTrue(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				layoutPageTemplateEntry2));

		Assert.assertEquals(
			5,
			_layoutPageTemplateEntryService.
				getLayoutPageCollectionsAndLayoutPageTemplateEntriesCount(
					group.getGroupId(), -1, 0, 0, "Layout",
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
					WorkflowConstants.STATUS_ANY));

		layoutPageCollectionsAndLayoutPageTemplateEntries =
			_layoutPageTemplateEntryService.
				getLayoutPageCollectionsAndLayoutPageTemplateEntries(
					group.getGroupId(), -1, 0, 0, "Entry",
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
					WorkflowConstants.STATUS_ANY, QueryUtil.ALL_POS,
					QueryUtil.ALL_POS, null);

		Assert.assertFalse(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				layoutPageTemplateCollection));
		Assert.assertFalse(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				parentLayoutPageTemplateCollection));
		Assert.assertFalse(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				parentParentLayoutPageTemplateCollection));
		Assert.assertTrue(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				layoutPageTemplateEntry1));
		Assert.assertTrue(
			layoutPageCollectionsAndLayoutPageTemplateEntries.contains(
				layoutPageTemplateEntry2));

		Assert.assertEquals(
			2,
			_layoutPageTemplateEntryService.
				getLayoutPageCollectionsAndLayoutPageTemplateEntriesCount(
					group.getGroupId(), -1, 0, 0, "Entry",
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
					WorkflowConstants.STATUS_ANY));
	}

	private void _testGetLayoutPageTemplateEntryByExternalReferenceCode()
		throws Exception {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId());

		LayoutPageTemplateEntry curLayoutPageTemplateEntry =
			_layoutPageTemplateEntryService.
				getLayoutPageTemplateEntryByExternalReferenceCode(
					layoutPageTemplateEntry.getExternalReferenceCode(),
					layoutPageTemplateEntry.getGroupId());

		Assert.assertEquals(
			layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
			curLayoutPageTemplateEntry.getLayoutPageTemplateEntryId());
	}

	private void _testGetLayoutPageTemplateEntryByExternalReferenceCodeWithoutPermissions()
		throws Exception {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId());

		RoleTestUtil.removeResourcePermission(
			RoleConstants.GUEST, LayoutPageTemplateEntry.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId()),
			ActionKeys.VIEW);
		RoleTestUtil.removeResourcePermission(
			RoleConstants.SITE_MEMBER, LayoutPageTemplateEntry.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId()),
			ActionKeys.VIEW);

		try {
			UserTestUtil.setUser(
				UserTestUtil.addGroupUser(_group1, RoleConstants.SITE_MEMBER));

			_layoutPageTemplateEntryService.
				getLayoutPageTemplateEntryByExternalReferenceCode(
					layoutPageTemplateEntry.getExternalReferenceCode(),
					layoutPageTemplateEntry.getGroupId());

			Assert.fail();
		}
		catch (PrincipalException principalException) {
		}
		finally {
			UserTestUtil.setUser(TestPropsValues.getUser());
		}
	}

	private void _testUpdateLayoutPageTemplateEntryDefaultTemplate()
		throws Exception {

		LayoutPageTemplateCollection layoutPageTemplateCollection =
			_layoutPageTemplateCollectionLocalService.
				addLayoutPageTemplateCollection(
					null, TestPropsValues.getUserId(), _group1.getGroupId(),
					LayoutPageTemplateConstants.
						PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
					null, RandomTestUtil.randomString(), StringPool.BLANK,
					LayoutPageTemplateCollectionTypeConstants.DISPLAY_PAGE,
					_serviceContext);

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), _group1.getGroupId(),
				layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE, 0,
				WorkflowConstants.STATUS_APPROVED, _serviceContext);

		_layoutPageTemplateEntryService.updateLayoutPageTemplateEntry(
			layoutPageTemplateEntry.getLayoutPageTemplateEntryId(), true);

		LayoutPageTemplateEntry persistedLayoutPageTemplateEntry =
			_layoutPageTemplateEntryPersistence.fetchByPrimaryKey(
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId());

		Assert.assertTrue(persistedLayoutPageTemplateEntry.isDefaultTemplate());
	}

	private void _testUpdateLayoutPageTemplateEntryName() throws Exception {
		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				"tiger");

		LayoutPageTemplateEntry persistedLayoutPageTemplateEntry =
			_layoutPageTemplateEntryPersistence.fetchByPrimaryKey(
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId());

		Assert.assertEquals(
			"tiger",
			persistedLayoutPageTemplateEntry.getLayoutPageTemplateEntryKey());
		Assert.assertEquals(
			"tiger", persistedLayoutPageTemplateEntry.getName());

		_layoutPageTemplateEntryService.updateLayoutPageTemplateEntry(
			layoutPageTemplateEntry.getLayoutPageTemplateEntryId(), "leopard");

		Assert.assertEquals(
			"leopard",
			persistedLayoutPageTemplateEntry.getLayoutPageTemplateEntryKey());
		Assert.assertEquals(
			"leopard", persistedLayoutPageTemplateEntry.getName());
	}

	private void _testUpdateLayoutPageTemplateEntryWithPreviewFileEntryFromDifferentGroup()
		throws Exception {

		FileEntry fileEntry = _addPreviewFileEntry(GroupTestUtil.addGroup());
		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId());

		try {
			_layoutPageTemplateEntryService.updateLayoutPageTemplateEntry(
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
				fileEntry.getFileEntryId());

			Assert.fail();
		}
		catch (LayoutPageTemplateEntryPreviewFileEntryIdException
					layoutPageTemplateEntryPreviewFileEntryIdException) {
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		LayoutPageTemplateEntryServiceTest.class);

	@DeleteAfterTestRun
	private Group _group1;

	@DeleteAfterTestRun
	private Group _group2;

	@Inject
	private Language _language;

	@Inject
	private LayoutLocalService _layoutLocalService;

	private LayoutPageTemplateCollection _layoutPageTemplateCollection;

	@Inject
	private LayoutPageTemplateCollectionLocalService
		_layoutPageTemplateCollectionLocalService;

	@Inject
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Inject
	private LayoutPageTemplateEntryPersistence
		_layoutPageTemplateEntryPersistence;

	@Inject
	private LayoutPageTemplateEntryService _layoutPageTemplateEntryService;

	@Inject
	private LayoutPrototypeLocalService _layoutPrototypeLocalService;

	@Inject
	private LayoutSetPrototypeLocalService _layoutSetPrototypeLocalService;

	@Inject
	private Portal _portal;

	@Inject
	private PortletFileRepository _portletFileRepository;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	private ServiceContext _serviceContext;

	@Inject
	private Sites _sites;

}