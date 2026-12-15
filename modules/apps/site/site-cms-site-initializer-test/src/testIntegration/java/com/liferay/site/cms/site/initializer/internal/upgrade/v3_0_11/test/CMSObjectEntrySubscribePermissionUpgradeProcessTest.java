/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.upgrade.v3_0_11.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.constants.DepotRolesConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.rest.filter.factory.FilterFactory;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryFolderLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.portal.kernel.dao.orm.EntityCache;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.upgrade.util.UpgradeProcessUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.portal.upgrade.test.util.UpgradeTestUtil;
import com.liferay.site.cms.site.initializer.util.CMSDefaultPermissionUtil;

import java.io.Serializable;

import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Mikel Lorza
 */
@RunWith(Arquillian.class)
public class CMSObjectEntrySubscribePermissionUpgradeProcessTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	@TestInfo("LPD-118210")
	public void testUpgrade() throws Exception {
		String defaultLanguageId = UpgradeProcessUtil.getDefaultLanguageId(
			TestPropsValues.getCompanyId());

		DepotEntry depotEntry = _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(),
			HashMapBuilder.put(
				LocaleUtil.fromLanguageId(defaultLanguageId),
				RandomTestUtil.randomString()
			).build(),
			HashMapBuilder.put(
				LocaleUtil.fromLanguageId(defaultLanguageId),
				RandomTestUtil.randomString()
			).build(),
			DepotConstants.TYPE_SPACE,
			ServiceContextTestUtil.getServiceContext());

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					"L_CMS_BASIC_WEB_CONTENT", depotEntry.getCompanyId());

		ObjectEntryFolder objectEntryFolder =
			_objectEntryFolderLocalService.
				getObjectEntryFolderByExternalReferenceCode(
					ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS,
					depotEntry.getGroupId(), depotEntry.getCompanyId());

		ObjectEntry objectEntry = _objectEntryLocalService.addObjectEntry(
			depotEntry.getGroupId(), TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			objectEntryFolder.getObjectEntryFolderId(), defaultLanguageId,
			HashMapBuilder.<String, Serializable>put(
				"content_i18n",
				HashMapBuilder.put(
					defaultLanguageId, RandomTestUtil.randomString()
				).build()
			).put(
				"title_i18n",
				HashMapBuilder.put(
					defaultLanguageId, RandomTestUtil.randomString()
				).build()
			).build(),
			ServiceContextTestUtil.getServiceContext(depotEntry.getGroupId()));

		Role role1 = _roleLocalService.getRole(
			depotEntry.getCompanyId(),
			DepotRolesConstants.ASSET_LIBRARY_MEMBER);

		_resourcePermissionLocalService.setResourcePermissions(
			depotEntry.getCompanyId(), objectDefinition.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry.getObjectEntryId()), role1.getRoleId(),
			new String[] {ActionKeys.VIEW});

		Role role2 = _roleLocalService.getRole(
			depotEntry.getCompanyId(),
			DepotRolesConstants.ASSET_LIBRARY_CONTENT_REVIEWER);

		_resourcePermissionLocalService.setResourcePermissions(
			depotEntry.getCompanyId(), objectDefinition.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry.getObjectEntryId()), role2.getRoleId(),
			new String[] {ActionKeys.ADD_DISCUSSION});

		Role role3 = _roleLocalService.getRole(
			depotEntry.getCompanyId(), RoleConstants.USER);

		_resourcePermissionLocalService.setResourcePermissions(
			depotEntry.getCompanyId(), objectDefinition.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry.getObjectEntryId()), role3.getRoleId(),
			new String[] {ActionKeys.VIEW});

		ObjectEntry defaultPermissionObjectEntry =
			CMSDefaultPermissionUtil.fetchObjectEntryByDepotGroupId(
				depotEntry.getCompanyId(), TestPropsValues.getUserId(),
				depotEntry.getGroupId(), depotEntry.getModelClassName(),
				_filterFactory);

		Map<String, Serializable> values =
			defaultPermissionObjectEntry.getValues();

		JSONObject defaultPermissionsJSONObject = _jsonFactory.createJSONObject(
			String.valueOf(values.get("defaultPermissions")));

		JSONObject contentsJSONObject =
			defaultPermissionsJSONObject.getJSONObject(
				ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS);

		contentsJSONObject.put(
			role1.getName(), JSONUtil.putAll(ActionKeys.VIEW)
		).put(
			role2.getName(), JSONUtil.putAll(ActionKeys.ADD_DISCUSSION)
		).put(
			role3.getName(), JSONUtil.putAll(ActionKeys.VIEW)
		);

		_objectEntryLocalService.updateObjectEntry(
			TestPropsValues.getUserId(),
			defaultPermissionObjectEntry.getObjectEntryId(),
			defaultPermissionObjectEntry.getObjectEntryFolderId(),
			HashMapBuilder.<String, Serializable>putAll(
				values
			).put(
				"defaultPermissions", defaultPermissionsJSONObject.toString()
			).build(),
			new ServiceContext());

		UpgradeProcess upgradeProcess = UpgradeTestUtil.getUpgradeStep(
			_upgradeStepRegistrator,
			"com.liferay.site.cms.site.initializer.internal.upgrade.v3_0_11." +
				"CMSObjectEntrySubscribePermissionUpgradeProcess");

		upgradeProcess.upgrade();

		_entityCache.clearCache();

		Assert.assertTrue(
			_resourcePermissionLocalService.hasResourcePermission(
				depotEntry.getCompanyId(), objectDefinition.getClassName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(objectEntry.getObjectEntryId()),
				role1.getRoleId(), ActionKeys.SUBSCRIBE));
		Assert.assertFalse(
			_resourcePermissionLocalService.hasResourcePermission(
				depotEntry.getCompanyId(), objectDefinition.getClassName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(objectEntry.getObjectEntryId()),
				role2.getRoleId(), ActionKeys.SUBSCRIBE));
		Assert.assertFalse(
			_resourcePermissionLocalService.hasResourcePermission(
				depotEntry.getCompanyId(), objectDefinition.getClassName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(objectEntry.getObjectEntryId()),
				role3.getRoleId(), ActionKeys.SUBSCRIBE));

		Group group = depotEntry.getGroup();

		defaultPermissionsJSONObject = CMSDefaultPermissionUtil.getJSONObject(
			depotEntry.getCompanyId(), TestPropsValues.getUserId(),
			group.getExternalReferenceCode(), depotEntry.getModelClassName(),
			_filterFactory);

		contentsJSONObject = defaultPermissionsJSONObject.getJSONObject(
			ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS);

		Assert.assertArrayEquals(
			new String[] {ActionKeys.VIEW, ActionKeys.SUBSCRIBE},
			JSONUtil.toStringArray(
				contentsJSONObject.getJSONArray(role1.getName())));
		Assert.assertArrayEquals(
			new String[] {ActionKeys.ADD_DISCUSSION},
			JSONUtil.toStringArray(
				contentsJSONObject.getJSONArray(role2.getName())));
		Assert.assertArrayEquals(
			new String[] {ActionKeys.VIEW},
			JSONUtil.toStringArray(
				contentsJSONObject.getJSONArray(role3.getName())));
	}

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject
	private EntityCache _entityCache;

	@Inject(
		filter = "filter.factory.key=" + ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT
	)
	private FilterFactory<Predicate> _filterFactory;

	@Inject
	private JSONFactory _jsonFactory;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryFolderLocalService _objectEntryFolderLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject(
		filter = "component.name=com.liferay.site.cms.site.initializer.internal.upgrade.registry.SiteCMSSiteInitializerUpgradeStepRegistrator"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}