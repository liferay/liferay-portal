/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.admin.web.internal.configuration.admin.display.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.configuration.admin.display.ConfigurationScreen;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.NoSuchGroupException;
import com.liferay.portal.kernel.exception.NoSuchLayoutSetPrototypeException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.LayoutSet;
import com.liferay.portal.kernel.model.LayoutSetPrototype;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.LayoutSetLocalService;
import com.liferay.portal.kernel.service.LayoutSetPrototypeLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapDictionary;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortletKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.sites.kernel.util.Sites;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Dictionary;
import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Alejandro Tardín
 */
@RunWith(Arquillian.class)
public class LayoutsSiteSettingsConfigurationScreenWrapperTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testExportProperties() throws Exception {
		_testExportPropertiesWithPrivateLayoutSet();
		_testExportPropertiesWithPublicLayoutSet();
		_testExportPropertiesWithStagedGroup();
		_testExportPropertiesWithUnlinkedGroup();
	}

	@Test
	public void testImportProperties() throws Exception {
		_testImportPropertiesWithCustomLocales();
		_testImportPropertiesWithExportedProperties();
		_testImportPropertiesWithGroupAdminUser();
		_testImportPropertiesWithGroupExternalReferenceCode();
		_testImportPropertiesWithInactiveLayoutSetPrototype();
		_testImportPropertiesWithLayoutSetPrototypeLinkEnabled();
		_testImportPropertiesWithLayouts();
		_testImportPropertiesWithLinkedGroup();
		_testImportPropertiesWithPrivateLayoutSet();
		_testImportPropertiesWithStagedGroup();
		_testImportPropertiesWithoutProperties();
	}

	private Group _addGroup() throws Exception {
		Group group = GroupTestUtil.addGroup();

		_groups.add(group);

		return group;
	}

	private LayoutSetPrototype _addLayoutSetPrototype() throws Exception {
		LayoutSetPrototype layoutSetPrototype =
			LayoutTestUtil.addLayoutSetPrototype(RandomTestUtil.randomString());

		_layoutSetPrototypes.add(layoutSetPrototype);

		return layoutSetPrototype;
	}

	private void _assertImportProperties(
		String expectedMessage, Group group,
		Dictionary<String, Object> properties) {

		PortalException portalException = Assert.assertThrows(
			PortalException.class,
			() -> _configurationScreen.importProperties(
				properties, group.getGroupId()));

		Assert.assertEquals(expectedMessage, portalException.getMessage());
	}

	private void _assertLayoutSet(
			LayoutSetPrototype expectedLayoutSetPrototype,
			boolean expectedLayoutSetPrototypeLinkEnabled, Group group,
			boolean privateLayout)
		throws Exception {

		LayoutSet layoutSet = _layoutSetLocalService.getLayoutSet(
			group.getGroupId(), privateLayout);

		Assert.assertEquals(
			expectedLayoutSetPrototypeLinkEnabled,
			layoutSet.isLayoutSetPrototypeLinkEnabled());
		Assert.assertEquals(
			(expectedLayoutSetPrototype == null) ? StringPool.BLANK :
				expectedLayoutSetPrototype.getUuid(),
			GetterUtil.getString(layoutSet.getLayoutSetPrototypeUuid()));
	}

	private String _getGroupExternalReferenceCode(
			LayoutSetPrototype layoutSetPrototype)
		throws Exception {

		Group group = layoutSetPrototype.getGroup();

		return group.getExternalReferenceCode();
	}

	private void _testExportPropertiesWithPrivateLayoutSet() throws Exception {
		Group group = _addGroup();
		LayoutSetPrototype layoutSetPrototype = _addLayoutSetPrototype();

		_sites.updateLayoutSetPrototypesLinks(
			group, false, 0, layoutSetPrototype.getLayoutSetPrototypeId(),
			false, true);

		Dictionary<String, Object> properties =
			_configurationScreen.exportProperties(group.getGroupId());

		Assert.assertTrue(
			(boolean)properties.get("privateLayoutSetPrototypeLinkEnabled"));
		Assert.assertEquals(
			_getGroupExternalReferenceCode(layoutSetPrototype),
			properties.get(
				"privateLayoutSetPrototypeSiteExternalReferenceCode"));
		Assert.assertEquals(2, properties.size());
	}

	private void _testExportPropertiesWithPublicLayoutSet() throws Exception {
		Group group = _addGroup();
		LayoutSetPrototype layoutSetPrototype = _addLayoutSetPrototype();

		_sites.updateLayoutSetPrototypesLinks(
			group, false, layoutSetPrototype.getLayoutSetPrototypeId(), 0, true,
			false);

		Dictionary<String, Object> properties =
			_configurationScreen.exportProperties(group.getGroupId());

		Assert.assertTrue(
			(boolean)properties.get("publicLayoutSetPrototypeLinkEnabled"));
		Assert.assertEquals(
			_getGroupExternalReferenceCode(layoutSetPrototype),
			properties.get(
				"publicLayoutSetPrototypeSiteExternalReferenceCode"));
		Assert.assertEquals(2, properties.size());
	}

	private void _testExportPropertiesWithStagedGroup() throws Exception {
		Group group = _addGroup();

		GroupTestUtil.enableLocalStaging(group);

		LayoutSetPrototype layoutSetPrototype = _addLayoutSetPrototype();

		_sites.updateLayoutSetPrototypesLinks(
			group.getStagingGroup(), false,
			layoutSetPrototype.getLayoutSetPrototypeId(), 0, false, false);

		Dictionary<String, Object> properties =
			_configurationScreen.exportProperties(group.getGroupId());

		Assert.assertFalse(
			(boolean)properties.get("publicLayoutSetPrototypeLinkEnabled"));
		Assert.assertEquals(
			_getGroupExternalReferenceCode(layoutSetPrototype),
			properties.get(
				"publicLayoutSetPrototypeSiteExternalReferenceCode"));
	}

	private void _testExportPropertiesWithUnlinkedGroup() throws Exception {
		Group group = _addGroup();

		Dictionary<String, Object> properties =
			_configurationScreen.exportProperties(group.getGroupId());

		Assert.assertTrue(properties.isEmpty());
	}

	private void _testImportPropertiesWithCustomLocales() throws Exception {
		Group group = _addGroup();
		LayoutSetPrototype layoutSetPrototype = _addLayoutSetPrototype();

		GroupTestUtil.updateDisplaySettings(
			group.getGroupId(), Collections.singleton(LocaleUtil.US),
			LocaleUtil.US);

		_assertImportProperties(
			"A layout set prototype cannot be linked to a group with custom " +
				"locales",
			group,
			HashMapDictionaryBuilder.<String, Object>put(
				"publicLayoutSetPrototypeSiteExternalReferenceCode",
				_getGroupExternalReferenceCode(layoutSetPrototype)
			).build());

		_assertLayoutSet(null, false, group, false);

		group = _addGroup();

		_sites.updateLayoutSetPrototypesLinks(
			group, false, layoutSetPrototype.getLayoutSetPrototypeId(), 0,
			false, false);

		GroupTestUtil.updateDisplaySettings(
			group.getGroupId(), Collections.singleton(LocaleUtil.US),
			LocaleUtil.US);

		_assertImportProperties(
			"The layout set prototype link cannot be enabled for a group " +
				"with custom locales",
			group,
			HashMapDictionaryBuilder.<String, Object>put(
				"publicLayoutSetPrototypeLinkEnabled", true
			).build());

		_assertLayoutSet(layoutSetPrototype, false, group, false);
	}

	private void _testImportPropertiesWithExportedProperties()
		throws Exception {

		LayoutSetPrototype layoutSetPrototype = _addLayoutSetPrototype();
		Group sourceGroup = _addGroup();

		_sites.updateLayoutSetPrototypesLinks(
			sourceGroup, false, layoutSetPrototype.getLayoutSetPrototypeId(), 0,
			true, false);

		Dictionary<String, Object> properties =
			_configurationScreen.exportProperties(sourceGroup.getGroupId());

		Group targetGroup = _addGroup();

		_configurationScreen.importProperties(
			properties, targetGroup.getGroupId());

		_assertLayoutSet(layoutSetPrototype, true, targetGroup, false);

		LayoutTestUtil.addTypePortletLayout(targetGroup);

		_configurationScreen.importProperties(
			properties, targetGroup.getGroupId());

		_assertLayoutSet(layoutSetPrototype, true, targetGroup, false);
	}

	private void _testImportPropertiesWithGroupAdminUser() throws Exception {
		Group group = _addGroup();
		LayoutSetPrototype layoutSetPrototype = _addLayoutSetPrototype();

		_sites.updateLayoutSetPrototypesLinks(
			group, false, layoutSetPrototype.getLayoutSetPrototypeId(), 0,
			false, false);

		User user = UserTestUtil.addGroupAdminUser(group);

		_users.add(user);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			Assert.assertThrows(
				PrincipalException.class,
				() -> _configurationScreen.importProperties(
					HashMapDictionaryBuilder.<String, Object>put(
						"publicLayoutSetPrototypeLinkEnabled", true
					).build(),
					group.getGroupId()));
		}

		_assertLayoutSet(layoutSetPrototype, false, group, false);

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_roles.add(role);

		RoleTestUtil.addResourcePermission(
			role, PortletKeys.PORTAL, ResourceConstants.SCOPE_COMPANY,
			String.valueOf(group.getCompanyId()),
			ActionKeys.UNLINK_LAYOUT_SET_PROTOTYPE);

		_roleLocalService.addUserRole(user.getUserId(), role);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			_configurationScreen.importProperties(
				HashMapDictionaryBuilder.<String, Object>put(
					"publicLayoutSetPrototypeLinkEnabled", true
				).build(),
				group.getGroupId());
		}

		_assertLayoutSet(layoutSetPrototype, true, group, false);
	}

	private void _testImportPropertiesWithGroupExternalReferenceCode()
		throws Exception {

		Group group = _addGroup();

		Assert.assertThrows(
			NoSuchGroupException.class,
			() -> _configurationScreen.importProperties(
				HashMapDictionaryBuilder.<String, Object>put(
					"publicLayoutSetPrototypeSiteExternalReferenceCode",
					RandomTestUtil.randomString()
				).build(),
				group.getGroupId()));

		Assert.assertThrows(
			NoSuchLayoutSetPrototypeException.class,
			() -> _configurationScreen.importProperties(
				HashMapDictionaryBuilder.<String, Object>put(
					"publicLayoutSetPrototypeSiteExternalReferenceCode",
					() -> {
						Group siteGroup = _addGroup();

						return siteGroup.getExternalReferenceCode();
					}
				).build(),
				group.getGroupId()));

		_assertLayoutSet(null, false, group, false);

		LayoutSetPrototype layoutSetPrototype = _addLayoutSetPrototype();

		_configurationScreen.importProperties(
			HashMapDictionaryBuilder.<String, Object>put(
				"publicLayoutSetPrototypeSiteExternalReferenceCode",
				_getGroupExternalReferenceCode(layoutSetPrototype)
			).build(),
			group.getGroupId());

		_assertLayoutSet(layoutSetPrototype, true, group, false);
	}

	private void _testImportPropertiesWithInactiveLayoutSetPrototype()
		throws Exception {

		LayoutSetPrototype layoutSetPrototype = _addLayoutSetPrototype();

		layoutSetPrototype.setActive(false);

		layoutSetPrototype =
			_layoutSetPrototypeLocalService.updateLayoutSetPrototype(
				layoutSetPrototype);

		Group group = _addGroup();

		_assertImportProperties(
			"The layout set prototype with ID " +
				layoutSetPrototype.getLayoutSetPrototypeId() + " is inactive",
			group,
			HashMapDictionaryBuilder.<String, Object>put(
				"publicLayoutSetPrototypeSiteExternalReferenceCode",
				_getGroupExternalReferenceCode(layoutSetPrototype)
			).build());

		_assertLayoutSet(null, false, group, false);
	}

	private void _testImportPropertiesWithLayoutSetPrototypeLinkEnabled()
		throws Exception {

		Group group = _addGroup();

		_assertImportProperties(
			"The layout set prototype link cannot be enabled without a " +
				"layout set prototype",
			group,
			HashMapDictionaryBuilder.<String, Object>put(
				"publicLayoutSetPrototypeLinkEnabled", true
			).build());

		_assertLayoutSet(null, false, group, false);

		LayoutSetPrototype layoutSetPrototype = _addLayoutSetPrototype();

		_sites.updateLayoutSetPrototypesLinks(
			group, false, layoutSetPrototype.getLayoutSetPrototypeId(), 0,
			false, false);

		_configurationScreen.importProperties(
			HashMapDictionaryBuilder.<String, Object>put(
				"publicLayoutSetPrototypeLinkEnabled", true
			).build(),
			group.getGroupId());

		_assertLayoutSet(layoutSetPrototype, true, group, false);

		_configurationScreen.importProperties(
			HashMapDictionaryBuilder.<String, Object>put(
				"publicLayoutSetPrototypeLinkEnabled", false
			).build(),
			group.getGroupId());

		_assertLayoutSet(layoutSetPrototype, false, group, false);
	}

	private void _testImportPropertiesWithLayouts() throws Exception {
		Group group = _addGroup();

		LayoutTestUtil.addTypePortletLayout(group);

		_assertImportProperties(
			"A layout set prototype cannot be linked to a layout set that " +
				"has layouts or is linked to another layout set prototype",
			group,
			HashMapDictionaryBuilder.<String, Object>put(
				"publicLayoutSetPrototypeSiteExternalReferenceCode",
				_getGroupExternalReferenceCode(_addLayoutSetPrototype())
			).build());

		_assertLayoutSet(null, false, group, false);
	}

	private void _testImportPropertiesWithLinkedGroup() throws Exception {
		Group group = _addGroup();
		LayoutSetPrototype layoutSetPrototype = _addLayoutSetPrototype();

		_sites.updateLayoutSetPrototypesLinks(
			group, false, layoutSetPrototype.getLayoutSetPrototypeId(), 0, true,
			false);

		_assertImportProperties(
			"A layout set prototype cannot be linked to a layout set that " +
				"has layouts or is linked to another layout set prototype",
			group,
			HashMapDictionaryBuilder.<String, Object>put(
				"publicLayoutSetPrototypeSiteExternalReferenceCode",
				_getGroupExternalReferenceCode(_addLayoutSetPrototype())
			).build());

		_assertLayoutSet(layoutSetPrototype, true, group, false);
	}

	private void _testImportPropertiesWithPrivateLayoutSet() throws Exception {
		Group group = _addGroup();
		LayoutSetPrototype layoutSetPrototype = _addLayoutSetPrototype();

		_configurationScreen.importProperties(
			HashMapDictionaryBuilder.<String, Object>put(
				"privateLayoutSetPrototypeLinkEnabled", true
			).put(
				"privateLayoutSetPrototypeSiteExternalReferenceCode",
				_getGroupExternalReferenceCode(layoutSetPrototype)
			).build(),
			group.getGroupId());

		_assertLayoutSet(layoutSetPrototype, true, group, true);

		_assertLayoutSet(null, false, group, false);
	}

	private void _testImportPropertiesWithStagedGroup() throws Exception {
		Group group = _addGroup();

		GroupTestUtil.enableLocalStaging(group);

		LayoutSetPrototype layoutSetPrototype = _addLayoutSetPrototype();

		_assertImportProperties(
			"The layout set prototype link cannot be enabled or disabled for " +
				"a staged group",
			group,
			HashMapDictionaryBuilder.<String, Object>put(
				"publicLayoutSetPrototypeLinkEnabled", true
			).put(
				"publicLayoutSetPrototypeSiteExternalReferenceCode",
				_getGroupExternalReferenceCode(layoutSetPrototype)
			).build());

		_assertLayoutSet(null, false, group.getStagingGroup(), false);

		_configurationScreen.importProperties(
			HashMapDictionaryBuilder.<String, Object>put(
				"publicLayoutSetPrototypeSiteExternalReferenceCode",
				_getGroupExternalReferenceCode(layoutSetPrototype)
			).build(),
			group.getGroupId());

		_assertLayoutSet(
			layoutSetPrototype, false, group.getStagingGroup(), false);
	}

	private void _testImportPropertiesWithoutProperties() throws Exception {
		Group group = _addGroup();

		_configurationScreen.importProperties(
			new HashMapDictionary<>(), group.getGroupId());

		Dictionary<String, Object> properties =
			_configurationScreen.exportProperties(group.getGroupId());

		Assert.assertTrue(properties.isEmpty());
	}

	@Inject(
		filter = "component.name=com.liferay.site.admin.web.internal.configuration.admin.display.LayoutsSiteSettingsConfigurationScreenWrapper"
	)
	private ConfigurationScreen _configurationScreen;

	@DeleteAfterTestRun
	private final List<Group> _groups = new ArrayList<>();

	@Inject
	private LayoutSetLocalService _layoutSetLocalService;

	@Inject
	private LayoutSetPrototypeLocalService _layoutSetPrototypeLocalService;

	@DeleteAfterTestRun
	private final List<LayoutSetPrototype> _layoutSetPrototypes =
		new ArrayList<>();

	@Inject
	private RoleLocalService _roleLocalService;

	@DeleteAfterTestRun
	private final List<Role> _roles = new ArrayList<>();

	@Inject
	private Sites _sites;

	@DeleteAfterTestRun
	private final List<User> _users = new ArrayList<>();

}