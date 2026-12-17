/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.depot.internal.security.permission.wrapper;

import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.constants.DepotRolesConstants;
import com.liferay.depot.internal.util.DepotRoleNameUtil;
import com.liferay.depot.internal.util.PermissionUtil;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.model.DepotEntryGroupRel;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.exportimport.kernel.staging.StagingUtil;
import com.liferay.petra.function.UnsafeFunction;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserGroupRole;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.security.permission.wrapper.PermissionCheckerWrapper;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserGroupRoleLocalService;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.security.permission.PermissionCacheUtil;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * @author Cristina González
 */
public class DepotPermissionCheckerWrapper extends PermissionCheckerWrapper {

	public DepotPermissionCheckerWrapper(
		DepotEntryGroupRelLocalService depotEntryGroupRelLocalService,
		DepotEntryLocalService depotEntryLocalService,
		GroupLocalService groupLocalService,
		ModelResourcePermission<DepotEntry> depotEntryModelResourcePermission,
		ModelResourcePermission<Role> roleModelResourcePermission,
		PermissionChecker permissionChecker, RoleLocalService roleLocalService,
		UserGroupRoleLocalService userGroupRoleLocalService) {

		super(permissionChecker);

		_depotEntryGroupRelLocalService = depotEntryGroupRelLocalService;
		_depotEntryLocalService = depotEntryLocalService;
		_groupLocalService = groupLocalService;
		_depotEntryModelResourcePermission = depotEntryModelResourcePermission;
		_roleModelResourcePermission = roleModelResourcePermission;
		_roleLocalService = roleLocalService;
		_userGroupRoleLocalService = userGroupRoleLocalService;
	}

	@Override
	public boolean hasPermission(
		Group group, String name, long primKey, String actionId) {

		if (_isDepotGroupOwner(group)) {
			return true;
		}

		Boolean hasPermission = _hasPermission(
			_getGroupId(group), name, primKey, actionId);

		if (hasPermission != null) {
			return hasPermission;
		}

		return permissionChecker.hasPermission(group, name, primKey, actionId);
	}

	@Override
	public boolean hasPermission(
		Group group, String name, String primKey, String actionId) {

		if (_isDepotGroupOwner(group)) {
			return true;
		}

		Boolean hasPermission = _hasPermission(
			_getGroupId(group), name, GetterUtil.getLong(primKey), actionId);

		if (hasPermission != null) {
			return hasPermission;
		}

		return permissionChecker.hasPermission(group, name, primKey, actionId);
	}

	@Override
	public boolean hasPermission(
		long groupId, String name, long primKey, String actionId) {

		if (_isDepotGroupOwner(groupId)) {
			return true;
		}

		Boolean hasPermission = _hasPermission(
			groupId, name, primKey, actionId);

		if (hasPermission != null) {
			return hasPermission;
		}

		return permissionChecker.hasPermission(
			groupId, name, primKey, actionId);
	}

	@Override
	public boolean hasPermission(
		long groupId, String name, String primKey, String actionId) {

		if (_isDepotGroupOwner(groupId)) {
			return true;
		}

		Boolean hasPermission = _hasPermission(
			groupId, name, GetterUtil.getLong(primKey), actionId);

		if (hasPermission != null) {
			return hasPermission;
		}

		return permissionChecker.hasPermission(
			groupId, name, primKey, actionId);
	}

	@Override
	public boolean isContentReviewer(long companyId, long groupId) {
		try {
			if (!isSignedIn()) {
				return false;
			}

			if (permissionChecker.isContentReviewer(companyId, groupId) ||
				isGroupAdmin(groupId)) {

				return true;
			}

			Group group = _groupLocalService.fetchGroup(groupId);

			return _isOrAddToPermissionCache(
				group,
				DepotRoleNameUtil.getContentReviewerRoleName(
					companyId, _getSubtype(group)),
				this::_isContentReviewer);
		}
		catch (Exception exception) {
			_log.error(exception);
		}

		return false;
	}

	@Override
	public boolean isGroupAdmin(long groupId) {
		try {
			if (!isSignedIn()) {
				return false;
			}

			if (permissionChecker.isGroupAdmin(groupId)) {
				return true;
			}

			Group group = _groupLocalService.fetchGroup(groupId);

			if (group == null) {
				return false;
			}

			if (_isCMSAdministrator(group)) {
				return true;
			}

			return _isOrAddToPermissionCache(
				group,
				DepotRoleNameUtil.getAdministratorRoleName(
					group.getCompanyId(), _getSubtype(group)),
				this::_isGroupAdmin);
		}
		catch (Exception exception) {
			_log.error(exception);

			return false;
		}
	}

	@Override
	public boolean isGroupMember(long groupId) {
		try {
			if (!isSignedIn()) {
				return false;
			}

			if (permissionChecker.isGroupMember(groupId)) {
				return true;
			}

			return _isGroupMember(_groupLocalService.fetchGroup(groupId));
		}
		catch (Exception exception) {
			_log.error(exception);

			return false;
		}
	}

	@Override
	public boolean isGroupOwner(long groupId) {
		try {
			if (!isSignedIn()) {
				return false;
			}

			if (permissionChecker.isGroupOwner(groupId)) {
				return true;
			}

			Group group = _groupLocalService.fetchGroup(groupId);

			if (group == null) {
				return false;
			}

			return _isOrAddToPermissionCache(
				group,
				DepotRoleNameUtil.getOwnerRoleName(
					group.getCompanyId(), _getSubtype(group)),
				this::_isGroupOwner);
		}
		catch (Exception exception) {
			_log.error(exception);

			return false;
		}
	}

	private long _getGroupId(Group group) {
		if (group == null) {
			return 0;
		}

		return group.getGroupId();
	}

	private String _getSubtype(Group group) {
		if (group == null) {
			return null;
		}

		return DepotRolesConstants.getSubtype(
			GetterUtil.getInteger(
				group.getTypeSettingsProperty("depotEntryType"),
				DepotConstants.TYPE_ASSET_LIBRARY));
	}

	private Boolean _hasPermission(
		long groupId, String name, long primKey, String actionId) {

		if (StringUtil.equals(name, Group.class.getName())) {
			Group group = _groupLocalService.fetchGroup(primKey);

			if (group == null) {
				return null;
			}

			if (group.isDepot()) {
				try {
					if (!_supportedActionIds.contains(actionId)) {
						return false;
					}

					if (_isCMSAdministrator(group) ||
						(_isGroupAdmin(group) &&
						 !StringUtil.equals(
							 actionId, ActionKeys.ASSIGN_USER_ROLES))) {

						return true;
					}

					return _depotEntryModelResourcePermission.contains(
						this, group.getClassPK(), actionId);
				}
				catch (PortalException portalException) {
					_log.error(portalException);

					return false;
				}
			}
			else if (actionId.equals(ActionKeys.VIEW) && group.isSite()) {
				try {
					if (PermissionUtil.hasCMSAdministratorRole(
							group.getCompanyId(), getUserId()) ||
						_isConnectedDepotGroupAdmin(group.getGroupId())) {

						return true;
					}
				}
				catch (PortalException portalException) {
					_log.error(portalException);

					return false;
				}
			}
		}
		else if (StringUtil.equals(name, Role.class.getName())) {
			Role role = _roleLocalService.fetchRole(primKey);

			if ((role != null) && (role.getCompanyId() != getCompanyId())) {
				return null;
			}

			if ((role != null) &&
				(role.getType() == RoleConstants.TYPE_DEPOT)) {

				try {
					if (PermissionUtil.hasCMSAdministratorRole(
							getCompanyId(), getUserId())) {

						return true;
					}

					if (!_supportedRoleActionIds.contains(actionId) ||
						((groupId == 0) &&
						 StringUtil.equals(
							 actionId, ActionKeys.ASSIGN_MEMBERS))) {

						return null;
					}

					if (_isDepotGroupAdmin(groupId)) {
						if (StringUtil.equals(
								actionId, ActionKeys.ASSIGN_MEMBERS) &&
							_isAdministratorOrOwnerRoleName(groupId, role)) {

							return null;
						}

						return true;
					}
				}
				catch (PortalException portalException) {
					_log.error(portalException);

					return false;
				}
			}
		}
		else if (StringUtil.equals(name, User.class.getName()) &&
				 StringUtil.equals(actionId, ActionKeys.VIEW)) {

			try {
				if (primKey == 0) {
					if (_isDepotGroupAdmin(groupId)) {
						return true;
					}
				}
				else if (_isDepotGroupAdmin(groupId, primKey)) {
					return true;
				}
			}
			catch (PortalException portalException) {
				_log.error(portalException);

				return false;
			}
		}

		return null;
	}

	private boolean _hasRole(long companyId, long[] roleIds, String roleName)
		throws Exception {

		Role role = _roleLocalService.getRole(companyId, roleName);

		if (Arrays.binarySearch(roleIds, role.getRoleId()) >= 0) {
			return true;
		}

		return false;
	}

	private boolean _isAdministratorOrOwnerRoleName(long groupId, Role role) {
		String subtype = _getSubtype(_groupLocalService.fetchGroup(groupId));

		if ((!Objects.equals(subtype, DepotRolesConstants.SUBTYPE_PROJECT) &&
			 Objects.equals(
				 DepotRoleNameUtil.getAdministratorRoleName(
					 getCompanyId(), subtype),
				 role.getName())) ||
			Objects.equals(
				DepotRoleNameUtil.getOwnerRoleName(getCompanyId(), subtype),
				role.getName())) {

			return true;
		}

		return false;
	}

	private boolean _isCMSAdministrator(Group group) throws PortalException {
		if ((group == null) || !group.isDepot()) {
			return false;
		}

		long depotEntryType = GetterUtil.getInteger(
			group.getTypeSettingsProperty("depotEntryType"),
			DepotConstants.TYPE_ASSET_LIBRARY);

		if ((depotEntryType != DepotConstants.TYPE_PROJECT) &&
			(depotEntryType != DepotConstants.TYPE_SPACE)) {

			return false;
		}

		return PermissionUtil.hasCMSAdministratorRole(
			group.getCompanyId(), getUserId());
	}

	private boolean _isConnectedDepotGroupAdmin(long groupId)
		throws PortalException {

		for (UserGroupRole userGroupRole :
				_userGroupRoleLocalService.getUserGroupRoles(getUserId())) {

			Group group = _groupLocalService.fetchGroup(
				userGroupRole.getGroupId());

			if (!_isDepotGroupAdmin(group)) {
				continue;
			}

			DepotEntry depotEntry =
				_depotEntryLocalService.fetchGroupDepotEntry(
					group.getGroupId());

			if (depotEntry == null) {
				continue;
			}

			DepotEntryGroupRel depotEntryGroupRel =
				_depotEntryGroupRelLocalService.
					fetchDepotEntryGroupRelByDepotEntryIdToGroupId(
						depotEntry.getDepotEntryId(), groupId);

			if (depotEntryGroupRel != null) {
				return true;
			}
		}

		return false;
	}

	private boolean _isContentReviewer(Group group) throws PortalException {
		if ((group == null) || !group.isDepot()) {
			return false;
		}

		Group liveGroup = StagingUtil.getLiveGroup(group);

		return _userGroupRoleLocalService.hasUserGroupRole(
			getUserId(), liveGroup.getGroupId(),
			DepotRoleNameUtil.getContentReviewerRoleName(
				liveGroup.getCompanyId(), _getSubtype(liveGroup)),
			true);
	}

	private boolean _isDepotGroupAdmin(Group group) throws PortalException {
		if ((group != null) && group.isDepot() &&
			isGroupAdmin(group.getGroupId())) {

			return true;
		}

		return false;
	}

	private boolean _isDepotGroupAdmin(Group group, long userId)
		throws PortalException {

		if (!_isDepotGroupAdmin(group)) {
			return false;
		}

		return _groupLocalService.hasUserGroup(
			userId, StagingUtil.getLiveGroupId(group.getGroupId()));
	}

	private boolean _isDepotGroupAdmin(long groupId) throws PortalException {
		if (groupId != 0) {
			return _isDepotGroupAdmin(_groupLocalService.fetchGroup(groupId));
		}

		List<UserGroupRole> userGroupRoles =
			_userGroupRoleLocalService.getUserGroupRoles(getUserId());

		for (UserGroupRole userGroupRole : userGroupRoles) {
			if (_isDepotGroupAdmin(
					_groupLocalService.fetchGroup(
						userGroupRole.getGroupId()))) {

				return true;
			}
		}

		return false;
	}

	private boolean _isDepotGroupAdmin(long groupId, long userId)
		throws PortalException {

		if (groupId != 0) {
			return _isDepotGroupAdmin(
				_groupLocalService.fetchGroup(groupId), userId);
		}

		List<UserGroupRole> userGroupRoles =
			_userGroupRoleLocalService.getUserGroupRoles(getUserId());

		for (UserGroupRole userGroupRole : userGroupRoles) {
			if (_isDepotGroupAdmin(
					_groupLocalService.fetchGroup(userGroupRole.getGroupId()),
					userId)) {

				return true;
			}
		}

		return false;
	}

	private boolean _isDepotGroupOwner(Group group) {
		if ((group != null) && group.isDepot() &&
			isGroupOwner(group.getGroupId())) {

			return true;
		}

		return false;
	}

	private boolean _isDepotGroupOwner(long groupId) {
		if (groupId <= 0) {
			return false;
		}

		return _isDepotGroupOwner(_groupLocalService.fetchGroup(groupId));
	}

	private boolean _isGroupAdmin(Group group) throws PortalException {
		if ((group == null) || !group.isDepot()) {
			return false;
		}

		Group liveGroup = StagingUtil.getLiveGroup(group);

		String subtype = _getSubtype(liveGroup);

		if (_userGroupRoleLocalService.hasUserGroupRole(
				getUserId(), liveGroup.getGroupId(),
				DepotRoleNameUtil.getAdministratorRoleName(
					liveGroup.getCompanyId(), subtype),
				true) ||
			_userGroupRoleLocalService.hasUserGroupRole(
				getUserId(), liveGroup.getGroupId(),
				DepotRoleNameUtil.getOwnerRoleName(
					liveGroup.getCompanyId(), subtype),
				true)) {

			return true;
		}

		Group parentGroup = liveGroup;

		while (!parentGroup.isRoot()) {
			parentGroup = parentGroup.getParentGroup();

			if (permissionChecker.hasPermission(
					parentGroup, Group.class.getName(),
					String.valueOf(parentGroup.getGroupId()),
					ActionKeys.MANAGE_SUBGROUPS)) {

				return true;
			}
		}

		return false;
	}

	private boolean _isGroupMember(Group group) throws Exception {
		if ((group == null) || !group.isDepot()) {
			return false;
		}

		Group liveGroup = StagingUtil.getLiveGroup(group);

		long[] roleIds = getRoleIds(getUserId(), liveGroup.getGroupId());

		if (_hasRole(
				liveGroup.getCompanyId(), roleIds,
				DepotRolesConstants.ASSET_LIBRARY_CONNECTED_SITE_MEMBER) ||
			_hasRole(
				liveGroup.getCompanyId(), roleIds,
				DepotRoleNameUtil.getMemberRoleName(
					liveGroup.getCompanyId(), _getSubtype(liveGroup)))) {

			return true;
		}

		return false;
	}

	private boolean _isGroupOwner(Group group) throws PortalException {
		if ((group == null) || !group.isDepot()) {
			return false;
		}

		Group liveGroup = StagingUtil.getLiveGroup(group);

		return _userGroupRoleLocalService.hasUserGroupRole(
			getUserId(), liveGroup.getGroupId(),
			DepotRoleNameUtil.getOwnerRoleName(
				liveGroup.getCompanyId(), _getSubtype(liveGroup)),
			true);
	}

	private boolean _isOrAddToPermissionCache(
			Group group, String roleName,
			UnsafeFunction<Group, Boolean, Exception> unsafeFunction)
		throws Exception {

		if (group == null) {
			return false;
		}

		Boolean value = PermissionCacheUtil.getUserPrimaryKeyRole(
			getUserId(), group.getGroupId(), roleName);

		if (value != null) {
			return value;
		}

		value = unsafeFunction.apply(group);

		PermissionCacheUtil.putUserPrimaryKeyRole(
			getUserId(), group.getGroupId(), roleName, value);

		return value;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		DepotPermissionCheckerWrapper.class);

	private static final Set<String> _supportedActionIds = new HashSet<>(
		Arrays.asList(
			ActionKeys.ASSIGN_MEMBERS, ActionKeys.ASSIGN_USER_ROLES,
			ActionKeys.DELETE, ActionKeys.PUBLISH_STAGING, ActionKeys.UPDATE,
			ActionKeys.VIEW, ActionKeys.VIEW_MEMBERS,
			ActionKeys.VIEW_SITE_ADMINISTRATION, ActionKeys.VIEW_STAGING));
	private static final Set<String> _supportedRoleActionIds = new HashSet<>(
		Arrays.asList(ActionKeys.ASSIGN_MEMBERS, ActionKeys.VIEW));

	private final DepotEntryGroupRelLocalService
		_depotEntryGroupRelLocalService;
	private final DepotEntryLocalService _depotEntryLocalService;
	private final ModelResourcePermission<DepotEntry>
		_depotEntryModelResourcePermission;
	private final GroupLocalService _groupLocalService;
	private final RoleLocalService _roleLocalService;
	private final ModelResourcePermission<Role> _roleModelResourcePermission;
	private final UserGroupRoleLocalService _userGroupRoleLocalService;

}