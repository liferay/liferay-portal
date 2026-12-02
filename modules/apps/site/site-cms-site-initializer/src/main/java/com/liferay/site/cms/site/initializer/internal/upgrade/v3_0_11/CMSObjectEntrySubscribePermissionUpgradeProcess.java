/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.upgrade.v3_0_11;

import com.liferay.depot.constants.DepotRolesConstants;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.constants.ObjectFolderConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectFolder;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectFolderLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.dao.jdbc.AutoBatchPreparedStatementUtil;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.ResourceAction;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ResourceActionLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;

import java.io.Serializable;

import java.sql.PreparedStatement;
import java.sql.ResultSet;

import java.util.Collections;
import java.util.Map;

/**
 * @author Mikel Lorza
 */
public class CMSObjectEntrySubscribePermissionUpgradeProcess
	extends UpgradeProcess {

	public CMSObjectEntrySubscribePermissionUpgradeProcess(
		CompanyLocalService companyLocalService, JSONFactory jsonFactory,
		ObjectDefinitionLocalService objectDefinitionLocalService,
		ObjectEntryLocalService objectEntryLocalService,
		ObjectFolderLocalService objectFolderLocalService,
		ResourceActionLocalService resourceActionLocalService) {

		_companyLocalService = companyLocalService;
		_jsonFactory = jsonFactory;
		_objectDefinitionLocalService = objectDefinitionLocalService;
		_objectEntryLocalService = objectEntryLocalService;
		_objectFolderLocalService = objectFolderLocalService;
		_resourceActionLocalService = resourceActionLocalService;
	}

	@Override
	protected void doUpgrade() throws Exception {
		_companyLocalService.forEachCompanyId(this::_upgradeCompany);
	}

	private void _addSubscribeActionId(JSONObject jsonObject) {
		if (jsonObject == null) {
			return;
		}

		for (String roleName : _ROLE_NAMES) {
			JSONArray actionIdsJSONArray = jsonObject.getJSONArray(roleName);

			if ((actionIdsJSONArray == null) ||
				!JSONUtil.hasValue(actionIdsJSONArray, ActionKeys.VIEW) ||
				JSONUtil.hasValue(actionIdsJSONArray, ActionKeys.SUBSCRIBE)) {

				continue;
			}

			actionIdsJSONArray.put(ActionKeys.SUBSCRIBE);
		}
	}

	private void _updateResourcePermissions(
			String className, long companyId, long subscribeBitwiseValue,
			long viewBitwiseValue)
		throws Exception {

		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				StringBundler.concat(
					"select ResourcePermission.resourcePermissionId, ",
					"ResourcePermission.actionIds from ResourcePermission ",
					"inner join Role_ on Role_.roleId = ",
					"ResourcePermission.roleId and Role_.ctCollectionId = 0 ",
					"where ResourcePermission.companyId = ? and ",
					"ResourcePermission.ctCollectionId = 0 and ",
					"ResourcePermission.name = ? and ResourcePermission.scope ",
					"= ? and Role_.name in (?, ?, ?, ?, ?)"));
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					"update ResourcePermission set actionIds = ? where " +
						"resourcePermissionId = ? and ctCollectionId = 0")) {

			preparedStatement1.setLong(1, companyId);
			preparedStatement1.setString(2, className);
			preparedStatement1.setInt(3, ResourceConstants.SCOPE_INDIVIDUAL);

			for (int i = 0; i < _ROLE_NAMES.length; i++) {
				preparedStatement1.setString(i + 4, _ROLE_NAMES[i]);
			}

			try (ResultSet resultSet = preparedStatement1.executeQuery()) {
				while (resultSet.next()) {
					long actionIds = resultSet.getLong("actionIds");

					if (((actionIds & subscribeBitwiseValue) != 0) ||
						((actionIds & viewBitwiseValue) == 0)) {

						continue;
					}

					preparedStatement2.setLong(
						1, actionIds | subscribeBitwiseValue);
					preparedStatement2.setLong(
						2, resultSet.getLong("resourcePermissionId"));

					preparedStatement2.addBatch();
				}
			}

			preparedStatement2.executeBatch();
		}
	}

	private void _upgradeCMSDefaultPermissions(long companyId)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				fetchObjectDefinitionByExternalReferenceCode(
					"L_CMS_DEFAULT_PERMISSION", companyId);

		if (objectDefinition == null) {
			return;
		}

		for (ObjectEntry objectEntry :
				_objectEntryLocalService.getObjectEntries(
					0, objectDefinition.getObjectDefinitionId(),
					QueryUtil.ALL_POS, QueryUtil.ALL_POS)) {

			Map<String, Serializable> values = objectEntry.getValues();

			JSONObject defaultPermissionsJSONObject =
				_jsonFactory.createJSONObject(
					GetterUtil.getString(
						values.get("defaultPermissions"), "{}"));

			String defaultPermissionsJSON =
				defaultPermissionsJSONObject.toString();

			_addSubscribeActionId(
				defaultPermissionsJSONObject.getJSONObject(
					ObjectEntryFolderConstants.
						EXTERNAL_REFERENCE_CODE_CONTENTS));
			_addSubscribeActionId(
				defaultPermissionsJSONObject.getJSONObject(
					ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_FILES));

			if (defaultPermissionsJSON.equals(
					defaultPermissionsJSONObject.toString())) {

				continue;
			}

			_objectEntryLocalService.updateObjectEntry(
				objectEntry.getUserId(), objectEntry.getObjectEntryId(),
				objectEntry.getObjectEntryFolderId(),
				HashMapBuilder.<String, Serializable>putAll(
					values
				).put(
					"defaultPermissions",
					defaultPermissionsJSONObject.toString()
				).build(),
				new ServiceContext());
		}
	}

	private void _upgradeCompany(long companyId) throws Exception {
		_upgradeObjectFolder(
			companyId,
			ObjectFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENT_STRUCTURES);
		_upgradeObjectFolder(
			companyId,
			ObjectFolderConstants.EXTERNAL_REFERENCE_CODE_FILE_TYPES);

		_upgradeCMSDefaultPermissions(companyId);
	}

	private void _upgradeObjectFolder(
			long companyId, String externalReferenceCode)
		throws Exception {

		ObjectFolder objectFolder =
			_objectFolderLocalService.fetchObjectFolderByExternalReferenceCode(
				externalReferenceCode, companyId);

		if (objectFolder == null) {
			return;
		}

		for (ObjectDefinition objectDefinition :
				_objectDefinitionLocalService.getObjectFolderObjectDefinitions(
					objectFolder.getObjectFolderId())) {

			if (!objectDefinition.isEnableObjectEntrySubscription()) {
				continue;
			}

			_resourceActionLocalService.checkResourceActions(
				objectDefinition.getClassName(),
				Collections.singletonList(ActionKeys.SUBSCRIBE));

			ResourceAction subscribeResourceAction =
				_resourceActionLocalService.getResourceAction(
					objectDefinition.getClassName(), ActionKeys.SUBSCRIBE);
			ResourceAction viewResourceAction =
				_resourceActionLocalService.getResourceAction(
					objectDefinition.getClassName(), ActionKeys.VIEW);

			_updateResourcePermissions(
				objectDefinition.getClassName(), companyId,
				subscribeResourceAction.getBitwiseValue(),
				viewResourceAction.getBitwiseValue());
		}
	}

	private static final String[] _ROLE_NAMES = {
		DepotRolesConstants.ASSET_LIBRARY_ADMINISTRATOR,
		DepotRolesConstants.ASSET_LIBRARY_CONTENT_REVIEWER,
		DepotRolesConstants.ASSET_LIBRARY_MEMBER,
		RoleConstants.CMS_ADMINISTRATOR, RoleConstants.OWNER
	};

	private final CompanyLocalService _companyLocalService;
	private final JSONFactory _jsonFactory;
	private final ObjectDefinitionLocalService _objectDefinitionLocalService;
	private final ObjectEntryLocalService _objectEntryLocalService;
	private final ObjectFolderLocalService _objectFolderLocalService;
	private final ResourceActionLocalService _resourceActionLocalService;

}