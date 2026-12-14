/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.document.library.kernel.exception.NoSuchFileEntryException;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFileEntryTypeConstants;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLFileEntryLocalService;
import com.liferay.layout.seo.model.LayoutSEOSite;
import com.liferay.layout.seo.service.LayoutSEOSiteLocalService;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.io.unsync.UnsyncByteArrayInputStream;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;
import jakarta.portlet.PortletException;

import java.util.Collections;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Víctor Galán
 */
@RunWith(Arquillian.class)
public class EditOpenGraphSiteSettingsMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testDoProcessAction() throws Exception {
		_testDoProcessAction();
		_testDoProcessActionWithMissingOpenGraphImageFileEntry();
		_testDoProcessActionWithOpenGraphImageFileEntryFromDifferentGroup();
	}

	private DLFileEntry _addDLFileEntry(long groupId) throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(groupId);

		serviceContext.setAddGroupPermissions(false);
		serviceContext.setAddGuestPermissions(false);

		return _dlFileEntryLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), groupId, groupId,
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), ContentTypes.IMAGE_JPEG,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			StringPool.BLANK, StringPool.BLANK,
			DLFileEntryTypeConstants.COMPANY_ID_BASIC_DOCUMENT,
			Collections.emptyMap(), null,
			new UnsyncByteArrayInputStream(new byte[0]), 0, null, null, null,
			serviceContext);
	}

	private MockLiferayPortletActionRequest _getMockLiferayPortletActionRequest(
			Group group, long openGraphImageFileEntryId)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		Layout layout = LayoutTestUtil.addTypePortletLayout(group);

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY,
			ContentLayoutTestUtil.getThemeDisplay(
				_companyLocalService.getCompany(group.getCompanyId()), group,
				layout));

		mockLiferayPortletActionRequest.setParameter(
			"openGraphImageFileEntryId",
			String.valueOf(openGraphImageFileEntryId));

		return mockLiferayPortletActionRequest;
	}

	private void _processAction(Group group, long openGraphImageFileEntryId)
		throws Exception {

		ReflectionTestUtil.invoke(
			_mvcActionCommand, "doProcessAction",
			new Class<?>[] {ActionRequest.class, ActionResponse.class},
			_getMockLiferayPortletActionRequest(
				group, openGraphImageFileEntryId),
			new MockLiferayPortletActionResponse());
	}

	private void _testDoProcessAction() throws Exception {
		Group group = GroupTestUtil.addGroup();

		DLFileEntry dlFileEntry = _addDLFileEntry(group.getGroupId());

		_processAction(group, dlFileEntry.getFileEntryId());

		LayoutSEOSite layoutSEOSite =
			_layoutSEOSiteLocalService.fetchLayoutSEOSiteByGroupId(
				group.getGroupId());

		Assert.assertEquals(
			dlFileEntry.getFileEntryId(),
			layoutSEOSite.getOpenGraphImageFileEntryId());
	}

	private void _testDoProcessActionWithMissingOpenGraphImageFileEntry()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		long openGraphImageFileEntryId = RandomTestUtil.randomLong();

		try {
			_processAction(group, openGraphImageFileEntryId);

			Assert.fail();
		}
		catch (PortletException portletException) {
			Throwable throwable = portletException.getCause();

			Assert.assertTrue(throwable instanceof NoSuchFileEntryException);
			Assert.assertEquals(
				"No file entry exists with file entry ID " +
					openGraphImageFileEntryId,
				throwable.getMessage());
		}

		LayoutSEOSite layoutSEOSite =
			_layoutSEOSiteLocalService.fetchLayoutSEOSiteByGroupId(
				group.getGroupId());

		Assert.assertNull(layoutSEOSite);
	}

	private void _testDoProcessActionWithOpenGraphImageFileEntryFromDifferentGroup()
		throws Exception {

		Group group1 = GroupTestUtil.addGroup();

		Group group2 = GroupTestUtil.addGroup();

		DLFileEntry dlFileEntry = _addDLFileEntry(group2.getGroupId());

		User user = UserTestUtil.addGroupAdminUser(group1);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			_processAction(group1, dlFileEntry.getFileEntryId());

			Assert.fail();
		}
		catch (PortletException portletException) {
			Assert.assertTrue(
				portletException.getCause() instanceof PrincipalException);
		}

		LayoutSEOSite layoutSEOSite =
			_layoutSEOSiteLocalService.fetchLayoutSEOSiteByGroupId(
				group1.getGroupId());

		Assert.assertNull(layoutSEOSite);
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private DLFileEntryLocalService _dlFileEntryLocalService;

	@Inject
	private LayoutSEOSiteLocalService _layoutSEOSiteLocalService;

	@Inject(filter = "mvc.command.name=/layout/edit_open_graph_site_settings")
	private MVCActionCommand _mvcActionCommand;

}