/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.exportimport.kernel.configuration.ExportImportConfigurationSettingsMapFactoryUtil;
import com.liferay.exportimport.kernel.configuration.constants.ExportImportConfigurationConstants;
import com.liferay.exportimport.kernel.model.ExportImportConfiguration;
import com.liferay.exportimport.kernel.service.ExportImportConfigurationLocalServiceUtil;
import com.liferay.exportimport.kernel.service.ExportImportServiceUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.io.unsync.UnsyncByteArrayInputStream;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.GroupLocalServiceUtil;
import com.liferay.portal.kernel.service.RoleLocalServiceUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PortletKeys;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.io.Serializable;

import java.util.HashMap;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Adolfo Pérez
 */
@RunWith(Arquillian.class)
public class ExportImportServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupLocalServiceUtil.getCompanyGroup(
			TestPropsValues.getCompanyId());
	}

	@Test
	@TestInfo({"LPD-78893", "LPD-118092"})
	public void testExportLayoutsAsFileInBackground() throws Exception {
		_testExportLayoutsAsFileInBackgroundWithControlPanelPermission();
		_testExportLayoutsAsFileInBackgroundWithOtherGroupConfiguration();
		_testExportLayoutsAsFileInBackgroundWithoutPermission();
	}

	@Test
	@TestInfo("LPD-118092")
	public void testExportPortletInfoAsFileInBackground() throws Exception {
		Group group = GroupTestUtil.addGroup();
		Group otherGroup = GroupTestUtil.addGroup();

		ExportImportConfiguration exportImportConfiguration =
			_copyExportImportConfiguration(
				_addExportImportConfiguration(
					otherGroup,
					ExportImportConfigurationSettingsMapFactoryUtil.
						buildExportPortletSettingsMap(
							TestPropsValues.getUser(), 0,
							otherGroup.getGroupId(),
							RandomTestUtil.randomString(), new HashMap<>(),
							RandomTestUtil.randomString()),
					ExportImportConfigurationConstants.TYPE_EXPORT_PORTLET),
				ExportImportConfigurationSettingsMapFactoryUtil.
					buildExportPortletSettingsMap(
						TestPropsValues.getUser(), 0, group.getGroupId(),
						RandomTestUtil.randomString(), new HashMap<>(),
						RandomTestUtil.randomString()));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addGroupAdminUser(group))) {

			Assert.assertThrows(
				PrincipalException.class,
				() ->
					ExportImportServiceUtil.exportPortletInfoAsFileInBackground(
						exportImportConfiguration));
		}
	}

	@Test
	@TestInfo("LPD-118092")
	public void testImportLayoutsInBackground() throws Exception {
		Group group = GroupTestUtil.addGroup();
		Group otherGroup = GroupTestUtil.addGroup();

		ExportImportConfiguration exportImportConfiguration =
			_copyExportImportConfiguration(
				_addExportImportConfiguration(
					otherGroup,
					ExportImportConfigurationSettingsMapFactoryUtil.
						buildImportLayoutSettingsMap(
							TestPropsValues.getUser(), otherGroup.getGroupId(),
							false, new long[0], new HashMap<>()),
					ExportImportConfigurationConstants.TYPE_IMPORT_LAYOUT),
				ExportImportConfigurationSettingsMapFactoryUtil.
					buildImportLayoutSettingsMap(
						TestPropsValues.getUser(), group.getGroupId(), false,
						new long[0], new HashMap<>()));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addGroupAdminUser(group))) {

			Assert.assertThrows(
				PrincipalException.class,
				() -> ExportImportServiceUtil.importLayoutsInBackground(
					exportImportConfiguration,
					FileUtil.createTempFile(new byte[0])));
			Assert.assertThrows(
				PrincipalException.class,
				() -> ExportImportServiceUtil.importLayoutsInBackground(
					exportImportConfiguration,
					new UnsyncByteArrayInputStream(new byte[0])));
		}
	}

	@Test
	@TestInfo("LPD-119359")
	public void testImportPortletInfo() throws Exception {
		Group group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypePortletLayout(
			GroupTestUtil.addGroup());

		ExportImportConfiguration exportImportConfiguration =
			_addImportPortletExportImportConfiguration(group, layout.getPlid());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addGroupAdminUser(group))) {

			Assert.assertThrows(
				PrincipalException.class,
				() -> ExportImportServiceUtil.importPortletInfo(
					exportImportConfiguration,
					FileUtil.createTempFile(new byte[0])));
			Assert.assertThrows(
				PrincipalException.class,
				() -> ExportImportServiceUtil.importPortletInfo(
					exportImportConfiguration,
					new UnsyncByteArrayInputStream(new byte[0])));
		}
	}

	@Test
	@TestInfo({"LPD-118092", "LPD-119359"})
	public void testImportPortletInfoInBackground() throws Exception {
		_testImportPortletInfoInBackgroundWithOtherGroupConfiguration();
		_testImportPortletInfoInBackgroundWithOtherGroupLayout();
	}

	@Test
	@TestInfo("LPD-119359")
	public void testValidateImportPortletInfo() throws Exception {
		_testValidateImportPortletInfoWithControlPanelLayout();
		_testValidateImportPortletInfoWithGroupLayout();
		_testValidateImportPortletInfoWithOtherCompanyControlPanelLayout();
		_testValidateImportPortletInfoWithOtherGroupLayout();
	}

	private ExportImportConfiguration _addExportImportConfiguration(
			Group group, Map<String, Serializable> settingsMap, int type)
		throws Exception {

		return ExportImportConfigurationLocalServiceUtil.
			addExportImportConfiguration(
				TestPropsValues.getUserId(), group.getGroupId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				type, settingsMap,
				ServiceContextTestUtil.getServiceContext(group.getGroupId()));
	}

	private ExportImportConfiguration _addExportImportConfiguration(User user)
		throws Exception {

		Map<String, Serializable> settingsMap =
			ExportImportConfigurationSettingsMapFactoryUtil.
				buildExportLayoutSettingsMap(
					user.getUserId(), _group.getGroupId(), false, new long[0],
					new HashMap<>(), user.getLocale(), user.getTimeZone());

		return ExportImportConfigurationLocalServiceUtil.
			addExportImportConfiguration(
				user.getUserId(), _group.getGroupId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				ExportImportConfigurationConstants.TYPE_EXPORT_LAYOUT,
				settingsMap,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), user.getUserId()));
	}

	private ExportImportConfiguration
			_addImportPortletExportImportConfiguration(Group group, long plid)
		throws Exception {

		return _addExportImportConfiguration(
			group,
			ExportImportConfigurationSettingsMapFactoryUtil.
				buildImportPortletSettingsMap(
					TestPropsValues.getUser(), plid, group.getGroupId(),
					RandomTestUtil.randomString(), new HashMap<>()),
			ExportImportConfigurationConstants.TYPE_IMPORT_PORTLET);
	}

	private User _addUserWithControlPanelPermission(String portletId)
		throws Exception {

		User user = UserTestUtil.addUser();
		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		RoleLocalServiceUtil.addUserRole(user.getUserId(), role.getRoleId());

		RoleTestUtil.addResourcePermission(
			role, portletId, ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			ActionKeys.ACCESS_IN_CONTROL_PANEL);

		return user;
	}

	private ExportImportConfiguration _copyExportImportConfiguration(
		ExportImportConfiguration exportImportConfiguration,
		Map<String, Serializable> settingsMap) {

		ExportImportConfiguration copyExportImportConfiguration =
			(ExportImportConfiguration)exportImportConfiguration.clone();

		copyExportImportConfiguration.setSettings(
			JSONFactoryUtil.serialize(settingsMap));

		return copyExportImportConfiguration;
	}

	private void _testExportLayoutsAsFileInBackgroundWithControlPanelPermission()
		throws Exception {

		User user = _addUserWithControlPanelPermission(
			PortletKeys.COMPANY_EXPORT);

		ExportImportConfiguration exportImportConfiguration =
			_addExportImportConfiguration(user);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			long backgroundTaskId =
				ExportImportServiceUtil.exportLayoutsAsFileInBackground(
					exportImportConfiguration);

			Assert.assertTrue(backgroundTaskId > 0);
		}
	}

	private void _testExportLayoutsAsFileInBackgroundWithOtherGroupConfiguration()
		throws Exception {

		Group group = GroupTestUtil.addGroup();
		Group otherGroup = GroupTestUtil.addGroup();

		ExportImportConfiguration exportImportConfiguration =
			_copyExportImportConfiguration(
				_addExportImportConfiguration(
					otherGroup,
					ExportImportConfigurationSettingsMapFactoryUtil.
						buildExportLayoutSettingsMap(
							TestPropsValues.getUser(), otherGroup.getGroupId(),
							false, new long[0], new HashMap<>()),
					ExportImportConfigurationConstants.TYPE_EXPORT_LAYOUT),
				ExportImportConfigurationSettingsMapFactoryUtil.
					buildExportLayoutSettingsMap(
						TestPropsValues.getUser(), group.getGroupId(), false,
						new long[0], new HashMap<>()));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addGroupAdminUser(group))) {

			Assert.assertThrows(
				PrincipalException.class,
				() -> ExportImportServiceUtil.exportLayoutsAsFileInBackground(
					exportImportConfiguration));
		}
	}

	private void _testExportLayoutsAsFileInBackgroundWithoutPermission()
		throws Exception {

		User user = UserTestUtil.addUser();

		ExportImportConfiguration exportImportConfiguration =
			_addExportImportConfiguration(user);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			Assert.assertThrows(
				PrincipalException.class,
				() -> ExportImportServiceUtil.exportLayoutsAsFileInBackground(
					exportImportConfiguration));
		}
	}

	private void _testImportPortletInfoInBackgroundWithOtherGroupConfiguration()
		throws Exception {

		Group group = GroupTestUtil.addGroup();
		Group otherGroup = GroupTestUtil.addGroup();

		ExportImportConfiguration exportImportConfiguration =
			_copyExportImportConfiguration(
				_addExportImportConfiguration(
					otherGroup,
					ExportImportConfigurationSettingsMapFactoryUtil.
						buildImportPortletSettingsMap(
							TestPropsValues.getUser(), 0,
							otherGroup.getGroupId(),
							RandomTestUtil.randomString(), new HashMap<>()),
					ExportImportConfigurationConstants.TYPE_IMPORT_PORTLET),
				ExportImportConfigurationSettingsMapFactoryUtil.
					buildImportPortletSettingsMap(
						TestPropsValues.getUser(), 0, group.getGroupId(),
						RandomTestUtil.randomString(), new HashMap<>()));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addGroupAdminUser(group))) {

			Assert.assertThrows(
				PrincipalException.class,
				() -> ExportImportServiceUtil.importPortletInfoInBackground(
					exportImportConfiguration,
					FileUtil.createTempFile(new byte[0])));
			Assert.assertThrows(
				PrincipalException.class,
				() -> ExportImportServiceUtil.importPortletInfoInBackground(
					exportImportConfiguration,
					new UnsyncByteArrayInputStream(new byte[0])));
		}
	}

	private void _testImportPortletInfoInBackgroundWithOtherGroupLayout()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypePortletLayout(
			GroupTestUtil.addGroup());

		ExportImportConfiguration exportImportConfiguration =
			_addImportPortletExportImportConfiguration(group, layout.getPlid());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addGroupAdminUser(group))) {

			Assert.assertThrows(
				PrincipalException.class,
				() -> ExportImportServiceUtil.importPortletInfoInBackground(
					exportImportConfiguration,
					FileUtil.createTempFile(new byte[0])));
			Assert.assertThrows(
				PrincipalException.class,
				() -> ExportImportServiceUtil.importPortletInfoInBackground(
					exportImportConfiguration,
					new UnsyncByteArrayInputStream(new byte[0])));
		}
	}

	private void _testValidateImportPortletInfo(Group group, long plid)
		throws Exception {

		ExportImportConfiguration exportImportConfiguration =
			_addImportPortletExportImportConfiguration(group, plid);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addGroupAdminUser(group))) {

			ExportImportServiceUtil.validateImportPortletInfo(
				exportImportConfiguration,
				FileUtil.createTempFile(new byte[0]));
		}
		catch (Exception exception) {
			Assert.assertFalse(exception instanceof PrincipalException);
		}
	}

	private void _testValidateImportPortletInfoWithControlPanelLayout()
		throws Exception {

		_testValidateImportPortletInfo(
			GroupTestUtil.addGroup(),
			PortalUtil.getControlPanelPlid(TestPropsValues.getCompanyId()));
	}

	private void _testValidateImportPortletInfoWithGroupLayout()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypePortletLayout(group);

		_testValidateImportPortletInfo(group, layout.getPlid());
	}

	private void _testValidateImportPortletInfoWithOtherCompanyControlPanelLayout()
		throws Exception {

		Company company = CompanyTestUtil.addCompany();

		_testValidateImportPortletInfoWithoutPermission(
			GroupTestUtil.addGroup(),
			PortalUtil.getControlPanelPlid(company.getCompanyId()));
	}

	private void _testValidateImportPortletInfoWithOtherGroupLayout()
		throws Exception {

		Layout layout = LayoutTestUtil.addTypePortletLayout(
			GroupTestUtil.addGroup());

		_testValidateImportPortletInfoWithoutPermission(
			GroupTestUtil.addGroup(), layout.getPlid());
	}

	private void _testValidateImportPortletInfoWithoutPermission(
			Group group, long plid)
		throws Exception {

		ExportImportConfiguration exportImportConfiguration =
			_addImportPortletExportImportConfiguration(group, plid);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addGroupAdminUser(group))) {

			Assert.assertThrows(
				PrincipalException.class,
				() -> ExportImportServiceUtil.validateImportPortletInfo(
					exportImportConfiguration,
					FileUtil.createTempFile(new byte[0])));
			Assert.assertThrows(
				PrincipalException.class,
				() -> ExportImportServiceUtil.validateImportPortletInfo(
					exportImportConfiguration,
					new UnsyncByteArrayInputStream(new byte[0])));
		}
	}

	private Group _group;

}