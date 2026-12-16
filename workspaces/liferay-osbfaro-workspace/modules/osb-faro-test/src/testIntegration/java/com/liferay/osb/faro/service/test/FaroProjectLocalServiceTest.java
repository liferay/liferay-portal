/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.osb.faro.constants.FaroProjectConstants;
import com.liferay.osb.faro.constants.FaroUserConstants;
import com.liferay.osb.faro.helper.WorkspaceSiteHelper;
import com.liferay.osb.faro.model.FaroProject;
import com.liferay.osb.faro.provisioning.client.constants.ProductConstants;
import com.liferay.osb.faro.service.FaroProjectLocalService;
import com.liferay.osb.faro.service.FaroUserLocalService;
import com.liferay.petra.io.unsync.UnsyncByteArrayInputStream;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HtmlUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.mail.MailMessage;
import com.liferay.portal.test.mail.MailServiceTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.SynchronousMailTestRule;

import jakarta.mail.internet.MimeUtility;

import java.util.Collections;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Eudaldo Alonso
 */
@RunWith(Arquillian.class)
public class FaroProjectLocalServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(), SynchronousMailTestRule.INSTANCE);

	@Test
	public void testAddFaroProject() throws Exception {
		_testAddFaroProject();
		_testAddFaroProjectWithLDPPlan();
	}

	@Test
	public void testSendCreatedWorkspaceEmail() throws Exception {
		String name = "<b>" + RandomTestUtil.randomString() + "</b>";
		String weDeployKey = RandomTestUtil.randomString();

		FaroProject faroProject = _faroProjectLocalService.addFaroProject(
			TestPropsValues.getUserId(), name, null, null, null, null,
			Collections.emptyList(), null, null, null, null, null,
			FaroProjectConstants.STATE_READY, StringPool.BLANK, StringPool.UTC,
			weDeployKey);

		Role role = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(), RoleConstants.SITE_OWNER);
		User user = UserTestUtil.addUser();

		_faroUserLocalService.addFaroUser(
			TestPropsValues.getUserId(), faroProject.getGroupId(),
			user.getUserId(), role.getRoleId(), user.getEmailAddress(),
			FaroUserConstants.STATUS_APPROVED, false);

		_faroProjectLocalService.sendCreatedWorkspaceEmail(weDeployKey);

		MailMessage mailMessage = MailServiceTestUtil.getLastMailMessage();

		String body = mailMessage.getBody();

		body = StringUtil.read(
			MimeUtility.decode(
				new UnsyncByteArrayInputStream(body.getBytes()),
				"quoted-printable"));

		Assert.assertTrue(body.contains(HtmlUtil.escape(name)));
		Assert.assertFalse(body.contains(name));
	}

	@Test
	public void testUpdateFaroProject() throws Exception {
		_testUpdateFaroProject();
		_testUpdateSubscription();
	}

	private void _assertFaviconFileEntryERC(
			String faviconFileEntryERC, long groupId,
			String layoutPageTemplateEntryKey)
		throws Exception {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.fetchLayoutPageTemplateEntry(
				groupId, layoutPageTemplateEntryKey);

		Layout layout = _layoutLocalService.getLayout(
			layoutPageTemplateEntry.getPlid());

		Assert.assertEquals(
			faviconFileEntryERC, layout.getFaviconFileEntryERC());
	}

	private void _testAddFaroProject() throws Exception {
		FaroProject faroProject = _faroProjectLocalService.addFaroProject(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(), null,
			null, null, null, Collections.emptyList(), null, null, null, null,
			null, FaroProjectConstants.STATE_READY, StringPool.BLANK,
			StringPool.UTC, null);

		_workspaceSiteHelper.initialize(faroProject);

		_assertFaviconFileEntryERC(
			"AC_FAVICON", faroProject.getGroupId(),
			"liferay-data-platform-editor-master");
		_assertFaviconFileEntryERC(
			"AC_FAVICON", faroProject.getGroupId(),
			"liferay-data-platform-master");
		_assertFaviconFileEntryERC(
			"AC_FAVICON", faroProject.getGroupId(),
			"liferay-data-platform-settings-master");
	}

	private void _testAddFaroProjectWithLDPPlan() throws Exception {
		FaroProject faroProject = _faroProjectLocalService.addFaroProject(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(), null,
			null, null, null, Collections.emptyList(), null, null, null, null,
			null, FaroProjectConstants.STATE_READY,
			JSONUtil.put(
				"name", ProductConstants.PRODUCT_ENTRY_NAME_DATA_PLATFORM
			).toString(),
			StringPool.UTC, null);

		_workspaceSiteHelper.initialize(faroProject);

		_assertFaviconFileEntryERC(
			"LDP_FAVICON", faroProject.getGroupId(),
			"liferay-data-platform-editor-master");
		_assertFaviconFileEntryERC(
			"LDP_FAVICON", faroProject.getGroupId(),
			"liferay-data-platform-master");
		_assertFaviconFileEntryERC(
			"LDP_FAVICON", faroProject.getGroupId(),
			"liferay-data-platform-settings-master");
	}

	private void _testUpdateFaroProject() throws Exception {
		FaroProject faroProject = _faroProjectLocalService.addFaroProject(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(), null,
			null, null, null, Collections.emptyList(), null, null, null, null,
			null, FaroProjectConstants.STATE_READY, StringPool.BLANK,
			StringPool.UTC, null);

		_workspaceSiteHelper.initialize(faroProject);

		_assertFaviconFileEntryERC(
			"AC_FAVICON", faroProject.getGroupId(),
			"liferay-data-platform-editor-master");
		_assertFaviconFileEntryERC(
			"AC_FAVICON", faroProject.getGroupId(),
			"liferay-data-platform-master");
		_assertFaviconFileEntryERC(
			"AC_FAVICON", faroProject.getGroupId(),
			"liferay-data-platform-settings-master");

		faroProject.setSubscription(
			JSONUtil.put(
				"name", ProductConstants.PRODUCT_ENTRY_NAME_DATA_PLATFORM
			).toString());

		faroProject = _faroProjectLocalService.updateFaroProject(faroProject);

		_assertFaviconFileEntryERC(
			"LDP_FAVICON", faroProject.getGroupId(),
			"liferay-data-platform-editor-master");
		_assertFaviconFileEntryERC(
			"LDP_FAVICON", faroProject.getGroupId(),
			"liferay-data-platform-master");
		_assertFaviconFileEntryERC(
			"LDP_FAVICON", faroProject.getGroupId(),
			"liferay-data-platform-settings-master");

		faroProject.setSubscription(StringPool.BLANK);

		faroProject = _faroProjectLocalService.updateFaroProject(faroProject);

		_assertFaviconFileEntryERC(
			"AC_FAVICON", faroProject.getGroupId(),
			"liferay-data-platform-editor-master");
		_assertFaviconFileEntryERC(
			"AC_FAVICON", faroProject.getGroupId(),
			"liferay-data-platform-master");
		_assertFaviconFileEntryERC(
			"AC_FAVICON", faroProject.getGroupId(),
			"liferay-data-platform-settings-master");
	}

	private void _testUpdateSubscription() throws Exception {
		FaroProject faroProject = _faroProjectLocalService.addFaroProject(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(), null,
			null, null, null, Collections.emptyList(), null, null, null, null,
			null, FaroProjectConstants.STATE_READY, StringPool.BLANK,
			StringPool.UTC, null);

		_workspaceSiteHelper.initialize(faroProject);

		faroProject = _faroProjectLocalService.updateSubscription(
			faroProject.getFaroProjectId(),
			JSONUtil.put(
				"name", ProductConstants.PRODUCT_ENTRY_NAME_DATA_PLATFORM
			).toString());

		_assertFaviconFileEntryERC(
			"LDP_FAVICON", faroProject.getGroupId(),
			"liferay-data-platform-editor-master");
		_assertFaviconFileEntryERC(
			"LDP_FAVICON", faroProject.getGroupId(),
			"liferay-data-platform-master");
		_assertFaviconFileEntryERC(
			"LDP_FAVICON", faroProject.getGroupId(),
			"liferay-data-platform-settings-master");
	}

	@Inject
	private FaroProjectLocalService _faroProjectLocalService;

	@Inject
	private FaroUserLocalService _faroUserLocalService;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private WorkspaceSiteHelper _workspaceSiteHelper;

}