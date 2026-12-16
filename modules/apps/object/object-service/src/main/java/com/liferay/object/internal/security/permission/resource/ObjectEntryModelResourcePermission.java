/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.security.permission.resource;

import com.liferay.account.constants.AccountConstants;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.service.AccountEntryLocalService;
import com.liferay.account.service.AccountEntryOrganizationRelLocalService;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.model.DepotEntryGroupRel;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.object.constants.ObjectActionTriggerConstants;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectFolderConstants;
import com.liferay.object.internal.security.permission.util.ObjectEntryPermissionUtil;
import com.liferay.object.model.ObjectAction;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectField;
import com.liferay.object.service.ObjectActionLocalService;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.petra.lang.HashUtil;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.NoSuchResourcePermissionException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.ResourceActionsUtil;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermissionLogic;
import com.liferay.portal.kernel.security.permission.resource.PortletResourcePermission;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.UserGroupRoleLocalService;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;

import java.io.Serializable;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * @author Marco Leo
 * @author Brian Wing Shun Chan
 */
public class ObjectEntryModelResourcePermission
	implements ModelResourcePermission<ObjectEntry> {

	public ObjectEntryModelResourcePermission(
		AccountEntryLocalService accountEntryLocalService,
		AccountEntryOrganizationRelLocalService
			accountEntryOrganizationRelLocalService,
		DepotEntryGroupRelLocalService depotEntryGroupRelLocalService,
		DepotEntryLocalService depotEntryLocalService,
		GroupLocalService groupLocalService, String modelName,
		ObjectActionLocalService objectActionLocalService,
		ObjectDefinitionLocalService objectDefinitionLocalService,
		ObjectEntryLocalService objectEntryLocalService,
		Supplier<ModelResourcePermissionLogic<ObjectEntry>>
			objectEntryModelResourcePermissionLogicSupplier,
		ObjectFieldLocalService objectFieldLocalService,
		PortletResourcePermission portletResourcePermission,
		ResourcePermissionLocalService resourcePermissionLocalService,
		UserGroupRoleLocalService userGroupRoleLocalService) {

		_accountEntryLocalService = accountEntryLocalService;
		_accountEntryOrganizationRelLocalService =
			accountEntryOrganizationRelLocalService;
		_depotEntryGroupRelLocalService = depotEntryGroupRelLocalService;
		_depotEntryLocalService = depotEntryLocalService;
		_groupLocalService = groupLocalService;
		_modelName = modelName;
		_objectActionLocalService = objectActionLocalService;
		_objectDefinitionLocalService = objectDefinitionLocalService;
		_objectEntryLocalService = objectEntryLocalService;
		_objectEntryModelResourcePermissionLogicSupplier =
			objectEntryModelResourcePermissionLogicSupplier;
		_objectFieldLocalService = objectFieldLocalService;
		_portletResourcePermission = portletResourcePermission;
		_resourcePermissionLocalService = resourcePermissionLocalService;
		_userGroupRoleLocalService = userGroupRoleLocalService;
	}

	@Override
	public void check(
			PermissionChecker permissionChecker, long objectEntryId,
			String actionId)
		throws PortalException {

		if (!contains(permissionChecker, objectEntryId, actionId)) {
			_throwPrincipalException(
				actionId,
				_objectEntryLocalService.getObjectEntry(objectEntryId),
				permissionChecker);
		}
	}

	@Override
	public void check(
			PermissionChecker permissionChecker, ObjectEntry objectEntry,
			String actionId)
		throws PortalException {

		if (!contains(permissionChecker, objectEntry, actionId)) {
			_throwPrincipalException(actionId, objectEntry, permissionChecker);
		}
	}

	@Override
	public boolean contains(
			PermissionChecker permissionChecker, long objectEntryId,
			String actionId)
		throws PortalException {

		return contains(
			permissionChecker,
			_objectEntryLocalService.getObjectEntry(objectEntryId), actionId);
	}

	@Override
	public boolean contains(
			PermissionChecker permissionChecker, ObjectEntry objectEntry,
			String actionId)
		throws PortalException {

		if (objectEntry.isTypeDraft() &&
			Objects.equals(actionId, ActionKeys.VIEW)) {

			return contains(permissionChecker, objectEntry, ActionKeys.UPDATE);
		}

		if ((objectEntry.getRootObjectEntryId() != 0) &&
			!_isObjectActionName(
				actionId, objectEntry.getObjectDefinitionId()) &&
			!_isObjectFieldName(
				actionId, objectEntry.getObjectDefinitionId())) {

			ObjectEntry rootObjectEntry =
				_objectEntryLocalService.fetchObjectEntry(
					objectEntry.getRootObjectEntryId());

			if (rootObjectEntry == null) {
				return true;
			}

			objectEntry = rootObjectEntry;
		}

		ObjectDefinition objectDefinition = objectEntry.getObjectDefinition();

		if (Objects.equals(actionId, ActionKeys.DOWNLOAD) &&
			Objects.equals(
				objectDefinition.getObjectFolderExternalReferenceCode(),
				ObjectFolderConstants.EXTERNAL_REFERENCE_CODE_FILE_TYPES)) {

			return contains(permissionChecker, objectEntry, "DOWNLOAD_FILE");
		}

		User user = permissionChecker.getUser();

		if (_hasAssigneeUpdatePermission(
				actionId, objectDefinition, objectEntry, user)) {

			return true;
		}

		if (user.isGuestUser()) {
			return _hasPermission(
				actionId, false, objectDefinition, objectEntry,
				permissionChecker);
		}

		if (_hasScopePermission(
				actionId, objectDefinition, objectEntry, permissionChecker) ||
			permissionChecker.hasOwnerPermission(
				permissionChecker.getCompanyId(),
				objectDefinition.getClassName(),
				objectEntry.getHeadObjectEntryId(), objectEntry.getUserId(),
				actionId) ||
			_hasPermission(
				actionId, true, objectDefinition, objectEntry,
				permissionChecker)) {

			return true;
		}

		if (!objectEntry.isHead()) {
			objectEntry = _objectEntryLocalService.fetchObjectEntry(
				objectEntry.getHeadObjectEntryId());
		}

		if (!objectDefinition.isAccountEntryRestricted()) {
			return false;
		}

		ObjectField objectField = _objectFieldLocalService.getObjectField(
			objectDefinition.getAccountEntryRestrictedObjectFieldId());

		long accountEntryId = MapUtil.getLong(
			objectEntry.getValues(), objectField.getName());

		if (accountEntryId == 0) {
			return false;
		}

		AccountEntry accountEntry = _accountEntryLocalService.getAccountEntry(
			accountEntryId);

		if (Objects.equals(actionId, ActionKeys.VIEW)) {
			return ArrayUtil.contains(
				ListUtil.toLongArray(
					_accountEntryLocalService.getUserAccountEntries(
						permissionChecker.getUserId(),
						AccountConstants.PARENT_ACCOUNT_ENTRY_ID_DEFAULT, null,
						AccountConstants.
							ACCOUNT_ENTRY_TYPES_DEFAULT_ALLOWED_TYPES,
						WorkflowConstants.STATUS_APPROVED, QueryUtil.ALL_POS,
						QueryUtil.ALL_POS),
					AccountEntry::getAccountEntryId),
				accountEntryId);
		}

		return ObjectEntryPermissionUtil.hasAccountEntryPermission(
			accountEntry, actionId, objectDefinition.getClassName(),
			permissionChecker);
	}

	@Override
	public String getModelName() {
		return _modelName;
	}

	@Override
	public PortletResourcePermission getPortletResourcePermission() {
		return _portletResourcePermission;
	}

	private boolean _hasAssigneeUpdatePermission(
			String actionId, ObjectDefinition objectDefinition,
			ObjectEntry objectEntry, User user)
		throws PortalException {

		if (!actionId.equals(ActionKeys.UPDATE)) {
			return false;
		}

		ObjectField objectField =
			_objectFieldLocalService.fetchObjectFieldByBusinessType(
				objectDefinition.getObjectDefinitionId(),
				ObjectFieldConstants.BUSINESS_TYPE_ASSIGNEE, null);

		if (objectField == null) {
			return false;
		}

		Map<String, Serializable> values = objectEntry.getValues();

		Map<String, Long> assigneeMap = (Map<String, Long>)values.get(
			objectField.getName());

		if (MapUtil.isEmpty(assigneeMap)) {
			return false;
		}

		String className = PortalUtil.fetchClassName(
			GetterUtil.getLong(assigneeMap.get("classNameId")));
		long classPK = GetterUtil.getLong(assigneeMap.get("classPK"));

		if (StringUtil.equals(className, Role.class.getName())) {
			if (ListUtil.exists(
					user.getAllRoles(), role -> role.getRoleId() == classPK)) {

				return true;
			}

			return false;
		}
		else if (StringUtil.equals(className, User.class.getName()) &&
				 (user.getUserId() == classPK)) {

			return true;
		}

		return false;
	}

	private boolean _hasGroupPermission(
			String actionId, ObjectDefinition objectDefinition,
			ObjectEntry objectEntry, PermissionChecker permissionChecker)
		throws PortalException {

		if (permissionChecker.hasPermission(
				objectEntry.getGroupId(), objectDefinition.getClassName(),
				objectEntry.getHeadObjectEntryId(), actionId)) {

			return true;
		}

		if (!Objects.equals(
				objectDefinition.getScope(),
				ObjectDefinitionConstants.SCOPE_DEPOT)) {

			return false;
		}

		DepotEntry depotEntry = _depotEntryLocalService.fetchGroupDepotEntry(
			objectEntry.getGroupId());

		if (depotEntry == null) {
			return false;
		}

		List<DepotEntryGroupRel> depotEntryGroupRels =
			_depotEntryGroupRelLocalService.getDepotEntryGroupRels(depotEntry);

		for (DepotEntryGroupRel depotEntryGroupRel : depotEntryGroupRels) {
			if (permissionChecker.hasPermission(
					depotEntryGroupRel.getToGroupId(),
					objectDefinition.getClassName(),
					objectEntry.getHeadObjectEntryId(), actionId)) {

				return true;
			}
		}

		return false;
	}

	private boolean _hasPermission(
			String actionId, boolean includeSharing,
			ObjectDefinition objectDefinition, ObjectEntry objectEntry,
			PermissionChecker permissionChecker)
		throws PortalException {

		try {
			if (_hasGroupPermission(
					actionId, objectDefinition, objectEntry,
					permissionChecker)) {

				return true;
			}

			if (includeSharing) {
				return _hasSharingPermission(
					actionId, objectDefinition, objectEntry, permissionChecker);
			}
		}
		catch (IllegalArgumentException illegalArgumentException) {
			Throwable throwable = illegalArgumentException.getCause();

			if (!(throwable instanceof NoSuchResourcePermissionException)) {
				throw illegalArgumentException;
			}

			if (_log.isWarnEnabled()) {
				_log.warn(
					"No individual resource permissions exist for " +
						throwable.getMessage());
			}
		}

		return false;
	}

	private boolean _hasScopePermission(
			String actionId, ObjectDefinition objectDefinition,
			ObjectEntry objectEntry, PermissionChecker permissionChecker)
		throws PortalException {

		if (objectEntry.getCompanyId() != permissionChecker.getCompanyId()) {
			return false;
		}

		CacheKey cacheKey = new CacheKey(
			actionId, objectDefinition.getClassName(),
			objectEntry.getGroupId());
		Map<Object, Object> permissionChecksMap =
			permissionChecker.getPermissionChecksMap();

		Boolean hasScopePermission = (Boolean)permissionChecksMap.get(cacheKey);

		if (hasScopePermission == null) {
			hasScopePermission = _hasScopePermission(
				actionId, objectDefinition.getClassName(),
				objectEntry.getCompanyId(), objectEntry.getGroupId(),
				permissionChecker);

			permissionChecksMap.put(cacheKey, hasScopePermission);
		}

		return hasScopePermission;
	}

	private boolean _hasScopePermission(
			String actionId, String className, long companyId, long groupId,
			PermissionChecker permissionChecker)
		throws PortalException {

		List<String> modelResourceActions =
			ResourceActionsUtil.getModelResourceActions(className);

		if (!modelResourceActions.contains(actionId)) {
			return false;
		}

		if (groupId > 0) {
			Group group = _groupLocalService.fetchGroup(groupId);

			if ((group == null) || (group.getCompanyId() != companyId) ||
				group.isLayout() || group.isStagingGroup() || group.isUser() ||
				group.isUserPersonalSite()) {

				return false;
			}
		}

		if (permissionChecker.isCompanyAdmin(companyId)) {
			return true;
		}

		long[] roleIds = permissionChecker.getRoleIds(
			permissionChecker.getUserId(), groupId);

		if (_resourcePermissionLocalService.hasResourcePermission(
				companyId, className, ResourceConstants.SCOPE_COMPANY,
				String.valueOf(companyId), roleIds, actionId)) {

			return true;
		}

		if (groupId <= 0) {
			return false;
		}

		if (_resourcePermissionLocalService.hasResourcePermission(
				companyId, className, ResourceConstants.SCOPE_GROUP,
				String.valueOf(groupId), roleIds, actionId) ||
			_resourcePermissionLocalService.hasResourcePermission(
				companyId, className, ResourceConstants.SCOPE_GROUP_TEMPLATE,
				String.valueOf(GroupConstants.DEFAULT_PARENT_GROUP_ID), roleIds,
				actionId)) {

			return true;
		}

		return false;
	}

	private boolean _hasSharingPermission(
			String actionId, ObjectDefinition objectDefinition,
			ObjectEntry objectEntry, PermissionChecker permissionChecker)
		throws PortalException {

		ModelResourcePermissionLogic<ObjectEntry>
			objectEntryModelResourcePermissionLogic =
				_objectEntryModelResourcePermissionLogicSupplier.get();

		if (objectEntryModelResourcePermissionLogic == null) {
			return false;
		}

		if (!objectEntry.isHead()) {
			objectEntry = _objectEntryLocalService.fetchObjectEntry(
				objectEntry.getHeadObjectEntryId());
		}

		if (actionId.equals(ActionKeys.VIEW) && !objectEntry.isApproved()) {
			return false;
		}

		return Objects.equals(
			objectEntryModelResourcePermissionLogic.contains(
				permissionChecker, objectDefinition.getClassName(), objectEntry,
				actionId),
			Boolean.TRUE);
	}

	private boolean _isObjectActionName(
		String actionId, long objectDefinitionId) {

		for (ObjectAction objectAction :
				_objectActionLocalService.getObjectActions(
					objectDefinitionId,
					ObjectActionTriggerConstants.KEY_STANDALONE)) {

			if (Objects.equals(objectAction.getName(), actionId)) {
				return true;
			}
		}

		return false;
	}

	private boolean _isObjectFieldName(
		String actionId, long objectDefinitionId) {

		for (ObjectField objectField :
				_objectFieldLocalService.getObjectFieldsByBusinessType(
					objectDefinitionId,
					ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT)) {

			if (Objects.equals(
					objectField.getAttachmentDownloadActionKey(), actionId)) {

				return true;
			}
		}

		return false;
	}

	private void _throwPrincipalException(
			String actionId, ObjectEntry objectEntry,
			PermissionChecker permissionChecker)
		throws PortalException {

		if (objectEntry.getRootObjectEntryId() != 0) {
			objectEntry = _objectEntryLocalService.getObjectEntry(
				objectEntry.getRootObjectEntryId());

			ObjectDefinition objectDefinition =
				_objectDefinitionLocalService.getObjectDefinition(
					objectEntry.getObjectDefinitionId());

			throw new PrincipalException.MustHavePermission(
				permissionChecker, objectDefinition.getClassName(),
				objectEntry.getHeadObjectEntryId(), actionId);
		}

		throw new PrincipalException.MustHavePermission(
			permissionChecker, _modelName, objectEntry.getHeadObjectEntryId(),
			actionId);
	}

	private static final Log _log = LogFactoryUtil.getLog(
		ObjectEntryModelResourcePermission.class);

	private final AccountEntryLocalService _accountEntryLocalService;
	private final AccountEntryOrganizationRelLocalService
		_accountEntryOrganizationRelLocalService;
	private final DepotEntryGroupRelLocalService
		_depotEntryGroupRelLocalService;
	private final DepotEntryLocalService _depotEntryLocalService;
	private final GroupLocalService _groupLocalService;
	private final String _modelName;
	private final ObjectActionLocalService _objectActionLocalService;
	private final ObjectDefinitionLocalService _objectDefinitionLocalService;
	private final ObjectEntryLocalService _objectEntryLocalService;
	private final Supplier<ModelResourcePermissionLogic<ObjectEntry>>
		_objectEntryModelResourcePermissionLogicSupplier;
	private final ObjectFieldLocalService _objectFieldLocalService;
	private final PortletResourcePermission _portletResourcePermission;
	private final ResourcePermissionLocalService
		_resourcePermissionLocalService;
	private final UserGroupRoleLocalService _userGroupRoleLocalService;

	private static class CacheKey {

		@Override
		public boolean equals(Object object) {
			if (this == object) {
				return true;
			}

			if (!(object instanceof CacheKey)) {
				return false;
			}

			CacheKey cacheKey = (CacheKey)object;

			if (Objects.equals(_actionId, cacheKey._actionId) &&
				Objects.equals(_className, cacheKey._className) &&
				(_groupId == cacheKey._groupId)) {

				return true;
			}

			return false;
		}

		@Override
		public int hashCode() {
			int hash = HashUtil.hash(0, _actionId);

			hash = HashUtil.hash(hash, _className);

			return HashUtil.hash(hash, _groupId);
		}

		private CacheKey(String actionId, String className, long groupId) {
			_actionId = actionId;
			_className = className;
			_groupId = groupId;
		}

		private final String _actionId;
		private final String _className;
		private final long _groupId;

	}

}