/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.depot.service.impl;

import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.constants.DepotRolesConstants;
import com.liferay.depot.exception.DepotEntryGroupException;
import com.liferay.depot.exception.DepotEntryNameException;
import com.liferay.depot.exception.DepotEntryStagedException;
import com.liferay.depot.internal.util.DepotRoleNameUtil;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.model.DepotEntryGroupRel;
import com.liferay.depot.model.DepotEntryTable;
import com.liferay.depot.service.DepotAppCustomizationLocalService;
import com.liferay.depot.service.DepotEntryPinLocalService;
import com.liferay.depot.service.base.DepotEntryLocalServiceBaseImpl;
import com.liferay.depot.service.persistence.DepotEntryGroupRelPersistence;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.sql.dsl.DSLQueryFactoryUtil;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.aop.AopService;
import com.liferay.portal.kernel.exception.GroupKeyException;
import com.liferay.portal.kernel.exception.LocaleException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Groups_OrgsTable;
import com.liferay.portal.kernel.model.Groups_UserGroupsTable;
import com.liferay.portal.kernel.model.ModelHintsUtil;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.Users_GroupsTable;
import com.liferay.portal.kernel.model.Users_OrgsTable;
import com.liferay.portal.kernel.model.Users_UserGroupsTable;
import com.liferay.portal.kernel.search.Indexable;
import com.liferay.portal.kernel.search.IndexableType;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ResourceLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserGroupRoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.kernel.util.Validator;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Brian Wing Shun Chan
 */
@Component(
	property = "model.class.name=com.liferay.depot.model.DepotEntry",
	service = AopService.class
)
public class DepotEntryLocalServiceImpl extends DepotEntryLocalServiceBaseImpl {

	@Override
	public DepotEntry addDepotEntry(Group group, ServiceContext serviceContext)
		throws PortalException {

		if (!group.isDepot() ||
			!ParamUtil.getBoolean(serviceContext, "staging")) {

			throw new DepotEntryGroupException(
				"Unable to create staged depot entry for group " +
					group.getGroupId());
		}

		_validateNameMap(group.getNameMap(), LocaleUtil.getDefault());

		DepotEntry depotEntry = depotEntryPersistence.create(
			counterLocalService.increment());

		depotEntry.setUuid(serviceContext.getUuid());
		depotEntry.setGroupId(group.getGroupId());
		depotEntry.setCompanyId(serviceContext.getCompanyId());
		depotEntry.setUserId(serviceContext.getUserId());
		depotEntry.setType(
			GetterUtil.getInteger(
				group.getTypeSettingsProperty("depotEntryType"),
				DepotConstants.TYPE_ASSET_LIBRARY));

		depotEntry = depotEntryPersistence.update(depotEntry);

		_resourceLocalService.addResources(
			serviceContext.getCompanyId(), 0, serviceContext.getUserId(),
			DepotEntry.class.getName(), depotEntry.getDepotEntryId(), false,
			false, false);

		return depotEntry;
	}

	@Override
	public DepotEntry addDepotEntry(
			Map<Locale, String> nameMap, Map<Locale, String> descriptionMap,
			int type, ServiceContext serviceContext)
		throws PortalException {

		_validateNameMap(nameMap, LocaleUtil.getDefault());

		DepotEntry depotEntry = depotEntryPersistence.create(
			counterLocalService.increment());

		depotEntry.setUuid(serviceContext.getUuid());

		String friendlyURL = null;

		if (type != DepotConstants.TYPE_SPACE) {
			friendlyURL = "/asset-library-" + depotEntry.getDepotEntryId();
		}

		Group group = _groupLocalService.addGroup(
			GetterUtil.getString(
				serviceContext.getAttribute("groupExternalReferenceCode")),
			serviceContext.getUserId(), GroupConstants.DEFAULT_PARENT_GROUP_ID,
			DepotEntry.class.getName(), depotEntry.getDepotEntryId(),
			GroupConstants.DEFAULT_LIVE_GROUP_ID, nameMap, descriptionMap,
			GroupConstants.TYPE_DEPOT, null, true,
			GroupConstants.DEFAULT_MEMBERSHIP_RESTRICTION, friendlyURL, false,
			false, true, serviceContext);

		group = _groupLocalService.updateGroup(
			group,
			UnicodePropertiesBuilder.create(
				group.getTypeSettingsProperties(), true
			).put(
				"depotEntryType", type
			).buildString());

		String depotEntryFriendlyURL = GetterUtil.getString(
			serviceContext.getAttribute("depotEntryFriendlyURL"));

		if (Validator.isNotNull(depotEntryFriendlyURL)) {
			group = _groupLocalService.updateFriendlyURL(
				group, depotEntryFriendlyURL);
		}

		_userLocalService.addGroupUsers(
			group.getGroupId(), new long[] {serviceContext.getUserId()});

		User user = _userLocalService.getUser(serviceContext.getUserId());

		if (!user.isGuestUser()) {
			Role role = _roleLocalService.getRole(
				group.getCompanyId(),
				DepotRoleNameUtil.getOwnerRoleName(
					group.getCompanyId(),
					DepotRolesConstants.getSubtype(type)));

			_userGroupRoleLocalService.addUserGroupRoles(
				user.getUserId(), group.getGroupId(),
				new long[] {role.getRoleId()});

			_userLocalService.addGroupUsers(
				group.getGroupId(), new long[] {user.getUserId()});
		}

		depotEntry.setGroupId(group.getGroupId());
		depotEntry.setCompanyId(serviceContext.getCompanyId());
		depotEntry.setUserId(serviceContext.getUserId());
		depotEntry.setType(type);

		depotEntry = depotEntryPersistence.update(depotEntry);

		depotEntry.setGroup(group);

		_resourceLocalService.addResources(
			serviceContext.getCompanyId(), 0, serviceContext.getUserId(),
			DepotEntry.class.getName(), depotEntry.getDepotEntryId(), false,
			false, false);

		return depotEntry;
	}

	@Override
	public DepotEntry deleteDepotEntry(DepotEntry depotEntry)
		throws PortalException {

		if (_isStaged(depotEntry)) {
			throw new DepotEntryStagedException(
				"Unstage depot entry " + depotEntry.getDepotEntryId() +
					" before deleting it");
		}

		depotEntryPersistence.remove(depotEntry);

		_resourceLocalService.deleteResource(
			depotEntry, ResourceConstants.SCOPE_INDIVIDUAL);

		_depotEntryPinLocalService.deleteDepotEntryDepotEntryPins(
			depotEntry.getDepotEntryId());

		return depotEntry;
	}

	@Override
	public DepotEntry deleteDepotEntry(long depotEntryId)
		throws PortalException {

		return deleteDepotEntry(
			depotEntryPersistence.fetchByPrimaryKey(depotEntryId));
	}

	@Override
	public DepotEntry fetchGroupDepotEntry(long groupId) {
		return depotEntryPersistence.fetchByGroupId(groupId);
	}

	@Override
	public List<DepotEntry> getDepotEntries(long companyId, int type) {
		return depotEntryPersistence.findByC_T(companyId, type);
	}

	@Override
	public int getDepotEntriesCount(long companyId, int type) {
		return depotEntryPersistence.countByC_T(companyId, type);
	}

	@Override
	public List<Long> getDepotEntryGroupIds(long companyId, int type) {
		return dslQuery(
			DSLQueryFactoryUtil.selectDistinct(
				DepotEntryTable.INSTANCE.groupId
			).from(
				DepotEntryTable.INSTANCE
			).where(
				DepotEntryTable.INSTANCE.companyId.eq(
					companyId
				).and(
					() -> {
						if (type != DepotConstants.TYPE_ANY) {
							return DepotEntryTable.INSTANCE.type.eq(type);
						}

						return null;
					}
				).and(
					DepotEntryTable.INSTANCE.groupId.isNotNull()
				)
			));
	}

	@Override
	public List<Long> getDepotEntryGroupIds(
		long companyId, long userId, int type) {

		return getDepotEntryGroupIds(companyId, userId, type, false);
	}

	@Override
	public List<Long> getDepotEntryGroupIds(
		long companyId, long userId, int type, boolean dynamicInheritanceOnly) {

		return dslQuery(
			DSLQueryFactoryUtil.selectDistinct(
				DepotEntryTable.INSTANCE.groupId
			).from(
				DepotEntryTable.INSTANCE
			).leftJoinOn(
				Users_GroupsTable.INSTANCE,
				() -> {
					if (dynamicInheritanceOnly) {
						return null;
					}

					return Users_GroupsTable.INSTANCE.groupId.eq(
						DepotEntryTable.INSTANCE.groupId
					).and(
						Users_GroupsTable.INSTANCE.userId.eq(userId)
					);
				}
			).leftJoinOn(
				Groups_OrgsTable.INSTANCE,
				Groups_OrgsTable.INSTANCE.groupId.eq(
					DepotEntryTable.INSTANCE.groupId)
			).leftJoinOn(
				Users_OrgsTable.INSTANCE,
				Users_OrgsTable.INSTANCE.organizationId.eq(
					Groups_OrgsTable.INSTANCE.organizationId
				).and(
					Users_OrgsTable.INSTANCE.userId.eq(userId)
				)
			).leftJoinOn(
				Groups_UserGroupsTable.INSTANCE,
				Groups_UserGroupsTable.INSTANCE.groupId.eq(
					DepotEntryTable.INSTANCE.groupId)
			).leftJoinOn(
				Users_UserGroupsTable.INSTANCE,
				Users_UserGroupsTable.INSTANCE.userGroupId.eq(
					Groups_UserGroupsTable.INSTANCE.userGroupId
				).and(
					Users_UserGroupsTable.INSTANCE.userId.eq(userId)
				)
			).where(
				DepotEntryTable.INSTANCE.companyId.eq(
					companyId
				).and(
					() -> {
						if (type != DepotConstants.TYPE_ANY) {
							return DepotEntryTable.INSTANCE.type.eq(type);
						}

						return null;
					}
				).and(
					() -> {
						if (dynamicInheritanceOnly) {
							return Predicate.withParentheses(
								Users_OrgsTable.INSTANCE.userId.isNotNull(
								).or(
									Users_UserGroupsTable.INSTANCE.userId.
										isNotNull()
								));
						}

						return Predicate.withParentheses(
							Users_GroupsTable.INSTANCE.userId.isNotNull(
							).or(
								Users_OrgsTable.INSTANCE.userId.isNotNull()
							).or(
								Users_UserGroupsTable.INSTANCE.userId.
									isNotNull()
							));
					}
				)
			));
	}

	@Override
	public List<DepotEntry> getGroupConnectedDepotEntries(
			long groupId, boolean ddmStructuresAvailable, int start, int end)
		throws PortalException {

		return TransformUtil.transform(
			_depotEntryGroupRelPersistence.findByDDMSA_TGI(
				ddmStructuresAvailable, groupId, start, end),
			depotEntryGroupRel -> depotEntryPersistence.findByPrimaryKey(
				depotEntryGroupRel.getDepotEntryId()));
	}

	@Override
	public List<DepotEntry> getGroupConnectedDepotEntries(
			long groupId, int type, int start, int end)
		throws PortalException {

		return TransformUtil.transform(
			_getDepotEntryGroupRels(groupId, type, start, end),
			depotEntryGroupRel -> depotEntryPersistence.findByPrimaryKey(
				depotEntryGroupRel.getDepotEntryId()));
	}

	@Override
	public int getGroupConnectedDepotEntriesCount(long groupId, int type) {
		if (type == DepotConstants.TYPE_ANY) {
			return _depotEntryGroupRelPersistence.countByToGroupId(groupId);
		}

		return _depotEntryGroupRelPersistence.countByTGI_T(groupId, type);
	}

	@Override
	public DepotEntry getGroupDepotEntry(long groupId) throws PortalException {
		return depotEntryPersistence.findByGroupId(groupId);
	}

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public DepotEntry updateDepotEntry(
			long depotEntryId, Map<Locale, String> nameMap,
			Map<Locale, String> descriptionMap,
			Map<String, Boolean> depotAppCustomizationMap, String friendlyURL,
			UnicodeProperties typeSettingsUnicodeProperties,
			ServiceContext serviceContext)
		throws PortalException {

		DepotEntry depotEntry = getDepotEntry(depotEntryId);

		depotEntry.setModifiedDate(serviceContext.getModifiedDate());

		depotEntry = depotEntryPersistence.update(depotEntry);

		for (Map.Entry<String, Boolean> entry :
				depotAppCustomizationMap.entrySet()) {

			_depotAppCustomizationLocalService.updateDepotAppCustomization(
				depotEntryId, entry.getValue(), entry.getKey());
		}

		_validateTypeSettingsProperties(
			depotEntry, typeSettingsUnicodeProperties);

		for (String name : nameMap.values()) {
			_validateName(name);
		}

		Group group = _groupLocalService.getGroup(depotEntry.getGroupId());

		UnicodeProperties currentTypeSettingsUnicodeProperties =
			group.getTypeSettingsProperties();

		boolean inheritLocales = GetterUtil.getBoolean(
			currentTypeSettingsUnicodeProperties.getProperty("inheritLocales"),
			true);

		inheritLocales = GetterUtil.getBoolean(
			typeSettingsUnicodeProperties.getProperty("inheritLocales"),
			inheritLocales);

		if (inheritLocales) {
			typeSettingsUnicodeProperties.setProperty(
				PropsKeys.LOCALES,
				StringUtil.merge(
					LocaleUtil.toLanguageIds(_language.getAvailableLocales())));
		}

		currentTypeSettingsUnicodeProperties.putAll(
			typeSettingsUnicodeProperties);

		Locale locale = LocaleUtil.fromLanguageId(
			currentTypeSettingsUnicodeProperties.getProperty("languageId"));

		String defaultName = _getDefaultName(nameMap, locale);

		if (defaultName != null) {
			nameMap.put(locale, defaultName);
		}

		if (Validator.isNull(friendlyURL)) {
			friendlyURL = group.getFriendlyURL();
		}

		group = _groupLocalService.updateGroup(
			depotEntry.getGroupId(), group.getParentGroupId(), nameMap,
			descriptionMap, group.getType(), null, group.isManualMembership(),
			group.getMembershipRestriction(), friendlyURL,
			group.isInheritContent(), group.isActive(), serviceContext);

		_groupLocalService.updateGroup(
			group, currentTypeSettingsUnicodeProperties.toString());

		return depotEntry;
	}

	private String _getDefaultName(
		Map<Locale, String> nameMap, Locale defaultLocale) {

		if (Validator.isNotNull(nameMap.get(defaultLocale))) {
			return null;
		}

		return _language.get(defaultLocale, "unnamed-asset-library");
	}

	private List<DepotEntryGroupRel> _getDepotEntryGroupRels(
		long groupId, int type, int start, int end) {

		if (type == DepotConstants.TYPE_ANY) {
			return _depotEntryGroupRelPersistence.findByToGroupId(
				groupId, start, end);
		}

		return _depotEntryGroupRelPersistence.findByTGI_T(
			groupId, type, start, end);
	}

	private boolean _isStaged(DepotEntry depotEntry) throws PortalException {
		if (depotEntry == null) {
			return false;
		}

		Group group = _groupLocalService.fetchGroup(depotEntry.getGroupId());

		if (group == null) {
			return false;
		}

		return group.isStaged();
	}

	private void _validateName(String name) throws PortalException {
		int groupKeyMaxLength = ModelHintsUtil.getMaxLength(
			Group.class.getName(), "name");

		if (Validator.isNotNull(name) &&
			(Validator.isNumber(name) || name.contains(StringPool.STAR) ||
			 name.contains(_ORGANIZATION_NAME_SUFFIX) ||
			 (name.length() > groupKeyMaxLength))) {

			throw new GroupKeyException();
		}
	}

	private void _validateNameMap(
			Map<Locale, String> nameMap, Locale defaultLocale)
		throws DepotEntryNameException {

		if (MapUtil.isEmpty(nameMap) ||
			Validator.isNull(nameMap.get(defaultLocale))) {

			throw new DepotEntryNameException();
		}
	}

	private void _validateTypeSettingsProperties(
			DepotEntry depotEntry,
			UnicodeProperties typeSettingsUnicodeProperties)
		throws LocaleException {

		if (!typeSettingsUnicodeProperties.containsKey("inheritLocales")) {
			return;
		}

		if (typeSettingsUnicodeProperties.containsKey(PropsKeys.LOCALES) &&
			Validator.isNull(
				typeSettingsUnicodeProperties.getProperty(PropsKeys.LOCALES))) {

			throw new LocaleException(
				LocaleException.TYPE_DEFAULT,
				"Must have at least one valid locale for asset library " +
					depotEntry.getGroupId());
		}

		boolean inheritLocales = GetterUtil.getBoolean(
			typeSettingsUnicodeProperties.getProperty("inheritLocales"));

		if (!inheritLocales &&
			!typeSettingsUnicodeProperties.containsKey(PropsKeys.LOCALES)) {

			throw new LocaleException(
				LocaleException.TYPE_DEFAULT,
				"Must have at least one valid locale for asset library " +
					depotEntry.getGroupId());
		}
	}

	private static final String _ORGANIZATION_NAME_SUFFIX = " LFR_ORGANIZATION";

	@Reference
	private DepotAppCustomizationLocalService
		_depotAppCustomizationLocalService;

	@Reference
	private DepotEntryGroupRelPersistence _depotEntryGroupRelPersistence;

	@Reference
	private DepotEntryPinLocalService _depotEntryPinLocalService;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private Language _language;

	@Reference
	private ResourceLocalService _resourceLocalService;

	@Reference
	private RoleLocalService _roleLocalService;

	@Reference
	private UserGroupRoleLocalService _userGroupRoleLocalService;

	@Reference
	private UserLocalService _userLocalService;

}