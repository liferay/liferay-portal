/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.delivery.resource.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.list.constants.AssetListEntryTypeConstants;
import com.liferay.asset.list.model.AssetListEntry;
import com.liferay.asset.list.service.AssetListEntryLocalService;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.headless.delivery.client.dto.v1_0.ContentSet;
import com.liferay.headless.delivery.client.pagination.Page;
import com.liferay.headless.delivery.client.pagination.Pagination;
import com.liferay.headless.delivery.client.resource.v1_0.ContentSetResource;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.Inject;

import java.util.Arrays;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Thiago Buarque
 */
@RunWith(Arquillian.class)
public class ContentSetResourceTest extends BaseContentSetResourceTestCase {

	@Override
	@Test
	public void testGetSiteContentSetsPage() throws Exception {
		super.testGetSiteContentSetsPage();

		_testGetSiteContentSetsPageWhenAssetListEntryAssetEntryTypeIsDLFileEntry();
		_testGetSiteContentSetsPageWhenAssetListEntryAssetEntryTypeIsNotSupported();
		_testGetSiteContentSetsPageWithSearch();
		_testGetSiteContentSetsPageWithoutAssetListEntryViewPermission();
		_testGetSiteContentSetsPageWithoutViewPermission();
	}

	@Override
	protected String[] getAdditionalAssertFieldNames() {
		return new String[] {
			"classNameId", "externalReferenceCode", "id", "itemSubtype",
			"itemType", "title"
		};
	}

	@Override
	protected ContentSet testGetSiteContentSetsPage_addContentSet(
			Long siteId, ContentSet contentSet)
		throws Exception {

		return _toContentSet(_addAssetListEntry(siteId, contentSet.getTitle()));
	}

	private AssetListEntry _addAssetListEntry(long groupId, String title)
		throws Exception {

		return _assetListEntryLocalService.addAssetListEntry(
			null, TestPropsValues.getUserId(), groupId, title,
			AssetListEntryTypeConstants.TYPE_DYNAMIC,
			ServiceContextTestUtil.getServiceContext(groupId));
	}

	private void _assertNotContains(
		ContentSet contentSet, List<ContentSet> contentSets) {

		Assert.assertFalse(
			ListUtil.exists(
				contentSets,
				curContentSet -> equals(contentSet, curContentSet)));
	}

	private ContentSetResource _getContentSetResource(
		String password, User user) {

		return ContentSetResource.builder(
		).authentication(
			user.getEmailAddress(), password
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).locale(
			LocaleUtil.getDefault()
		).build();
	}

	private void _removeViewPermission(
			AssetListEntry assetListEntry, String roleName)
		throws Exception {

		Role role = _roleLocalService.getRole(
			testCompany.getCompanyId(), roleName);

		_resourcePermissionLocalService.removeResourcePermission(
			testCompany.getCompanyId(), AssetListEntry.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(assetListEntry.getAssetListEntryId()),
			role.getRoleId(), ActionKeys.VIEW);
	}

	private void _testGetSiteContentSetsPageWhenAssetListEntryAssetEntryTypeIsDLFileEntry()
		throws Exception {

		AssetListEntry assetListEntry = _addAssetListEntry(
			testGroup.getGroupId(), RandomTestUtil.randomString());

		assetListEntry.setAssetEntryType(DLFileEntry.class.getName());

		assetListEntry = _assetListEntryLocalService.updateAssetListEntry(
			assetListEntry);

		Page<ContentSet> page = contentSetResource.getSiteContentSetsPage(
			testGroup.getGroupId(), null, Pagination.of(1, 500));

		assertContains(
			_toContentSet(assetListEntry), (List<ContentSet>)page.getItems());
	}

	private void _testGetSiteContentSetsPageWhenAssetListEntryAssetEntryTypeIsNotSupported()
		throws Exception {

		AssetListEntry assetListEntry = _addAssetListEntry(
			testGroup.getGroupId(), RandomTestUtil.randomString());

		assetListEntry.setAssetEntryType(DLFileEntry.class.getName());

		assetListEntry = _assetListEntryLocalService.updateAssetListEntry(
			assetListEntry);

		Page<ContentSet> page = contentSetResource.getSiteContentSetsPage(
			testGroup.getGroupId(), null, Pagination.of(1, 500));

		assertContains(
			_toContentSet(assetListEntry), (List<ContentSet>)page.getItems());

		assetListEntry.setAssetEntryType(RandomTestUtil.randomString());

		assetListEntry = _assetListEntryLocalService.updateAssetListEntry(
			assetListEntry);

		page = contentSetResource.getSiteContentSetsPage(
			testGroup.getGroupId(), null, Pagination.of(1, 500));

		_assertNotContains(
			_toContentSet(assetListEntry), (List<ContentSet>)page.getItems());
	}

	private void _testGetSiteContentSetsPageWithSearch() throws Exception {
		String search = StringUtil.toLowerCase(RandomTestUtil.randomString());

		AssetListEntry assetListEntry = _addAssetListEntry(
			testGroup.getGroupId(),
			StringBundler.concat(
				"b", StringUtil.toLowerCase(RandomTestUtil.randomString()),
				search, StringUtil.toLowerCase(RandomTestUtil.randomString())));

		assetListEntry.setAssetEntrySubtype(RandomTestUtil.randomString());

		ContentSet contentSet1 = _toContentSet(
			_assetListEntryLocalService.updateAssetListEntry(assetListEntry));

		ContentSet contentSet2 = _toContentSet(
			_addAssetListEntry(
				testGroup.getGroupId(),
				StringBundler.concat(
					"a", StringUtil.toLowerCase(RandomTestUtil.randomString()),
					search,
					StringUtil.toLowerCase(RandomTestUtil.randomString()))));

		_addAssetListEntry(
			testGroup.getGroupId(), RandomTestUtil.randomString());

		Page<ContentSet> page = contentSetResource.getSiteContentSetsPage(
			testGroup.getGroupId(), search, Pagination.of(1, 10));

		Assert.assertEquals(2, page.getTotalCount());

		assertEquals(
			Arrays.asList(contentSet2, contentSet1),
			(List<ContentSet>)page.getItems());
	}

	private void _testGetSiteContentSetsPageWithoutAssetListEntryViewPermission()
		throws Exception {

		AssetListEntry assetListEntry = _addAssetListEntry(
			testGroup.getGroupId(), RandomTestUtil.randomString());

		String password = RandomTestUtil.randomString();

		User user = UserTestUtil.addUser(testCompany, password);

		_userLocalService.addGroupUsers(
			testGroup.getGroupId(), new long[] {user.getUserId()});

		ContentSetResource userContentSetResource = _getContentSetResource(
			password, user);

		Page<ContentSet> page = userContentSetResource.getSiteContentSetsPage(
			testGroup.getGroupId(), null, Pagination.of(1, 500));

		assertContains(
			_toContentSet(assetListEntry), (List<ContentSet>)page.getItems());

		_removeViewPermission(assetListEntry, RoleConstants.GUEST);
		_removeViewPermission(assetListEntry, RoleConstants.SITE_MEMBER);

		ContentSet contentSet = _toContentSet(
			_addAssetListEntry(
				testGroup.getGroupId(), RandomTestUtil.randomString()));

		page = userContentSetResource.getSiteContentSetsPage(
			testGroup.getGroupId(), null, Pagination.of(1, 500));

		List<ContentSet> contentSets = (List<ContentSet>)page.getItems();

		assertContains(contentSet, contentSets);
		_assertNotContains(_toContentSet(assetListEntry), contentSets);
	}

	private void _testGetSiteContentSetsPageWithoutViewPermission()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		group.setType(GroupConstants.TYPE_SITE_PRIVATE);

		group = _groupLocalService.updateGroup(group);

		String password = RandomTestUtil.randomString();

		User user = UserTestUtil.addUser(testCompany, password);

		_userLocalService.addGroupUsers(
			group.getGroupId(), new long[] {user.getUserId()});

		ContentSetResource userContentSetResource = _getContentSetResource(
			password, user);

		assertHttpResponseStatusCode(
			200,
			userContentSetResource.getSiteContentSetsPageHttpResponse(
				group.getGroupId(), null, Pagination.of(1, 10)));

		_userLocalService.deleteGroupUser(group.getGroupId(), user);

		assertHttpResponseStatusCode(
			404,
			userContentSetResource.getSiteContentSetsPageHttpResponse(
				group.getGroupId(), null, Pagination.of(1, 10)));
	}

	private ContentSet _toContentSet(AssetListEntry assetListEntry) {
		return new ContentSet() {
			{
				classNameId = _portal.getClassNameId(AssetListEntry.class);
				externalReferenceCode =
					assetListEntry.getExternalReferenceCode();
				id = assetListEntry.getAssetListEntryId();
				itemSubtype = assetListEntry.getAssetEntrySubtype();
				itemType = assetListEntry.getAssetEntryType();
				title = assetListEntry.getTitle();
			}
		};
	}

	@Inject
	private AssetListEntryLocalService _assetListEntryLocalService;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private Portal _portal;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private UserLocalService _userLocalService;

}