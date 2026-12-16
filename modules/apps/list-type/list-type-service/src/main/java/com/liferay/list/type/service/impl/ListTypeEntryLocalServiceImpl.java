/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.list.type.service.impl;

import com.liferay.exportimport.kernel.empty.model.EmptyModelManager;
import com.liferay.exportimport.kernel.empty.model.EmptyModelManagerUtil;
import com.liferay.list.type.exception.DuplicateListTypeEntryException;
import com.liferay.list.type.exception.DuplicateListTypeEntryExternalReferenceCodeException;
import com.liferay.list.type.exception.ListTypeEntryKeyException;
import com.liferay.list.type.exception.ListTypeEntryNameException;
import com.liferay.list.type.exception.ListTypeEntryPriorityException;
import com.liferay.list.type.exception.ListTypeEntrySystemException;
import com.liferay.list.type.internal.entry.util.ListTypeEntryUtil;
import com.liferay.list.type.model.ListTypeDefinition;
import com.liferay.list.type.model.ListTypeEntry;
import com.liferay.list.type.model.ListTypeEntryTable;
import com.liferay.list.type.service.base.ListTypeEntryLocalServiceBaseImpl;
import com.liferay.list.type.service.persistence.ListTypeDefinitionPersistence;
import com.liferay.object.definition.util.ObjectDefinitionUtil;
import com.liferay.petra.sql.dsl.DSLFunctionFactoryUtil;
import com.liferay.petra.sql.dsl.DSLQueryFactoryUtil;
import com.liferay.portal.aop.AopService;
import com.liferay.portal.kernel.dao.orm.ActionableDynamicQuery;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.search.Indexable;
import com.liferay.portal.kernel.search.IndexableType;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.OrderByComparator;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gabriel Albuquerque
 */
@Component(
	property = "model.class.name=com.liferay.list.type.model.ListTypeEntry",
	service = AopService.class
)
public class ListTypeEntryLocalServiceImpl
	extends ListTypeEntryLocalServiceBaseImpl {

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public ListTypeEntry addListTypeEntry(
			String externalReferenceCode, long userId,
			long listTypeDefinitionId, String key, Map<Locale, String> nameMap,
			int priority, boolean system)
		throws PortalException {

		ListTypeDefinition listTypeDefinition =
			_listTypeDefinitionPersistence.findByPrimaryKey(
				listTypeDefinitionId);

		if (listTypeDefinition.isSystem()) {
			ListTypeEntryUtil.validateInvokerBundle(
				"Only allowed bundles can add system list type entries",
				system);
		}
		else if (system) {
			throw new ListTypeEntrySystemException(
				"System list type entries cannot be added to custom list " +
					"type definitions");
		}

		User user = _userLocalService.getUser(userId);

		_validateExternalReferenceCode(
			externalReferenceCode, user.getCompanyId(), listTypeDefinitionId,
			0);

		_validateKey(listTypeDefinitionId, key);
		_validateName(nameMap);
		_validatePriority(priority);

		return _addListTypeEntry(
			externalReferenceCode, user, listTypeDefinitionId, key, nameMap,
			priority, WorkflowConstants.STATUS_APPROVED, system);
	}

	@Override
	public void deleteCompanyListTypeEntries(long companyId)
		throws PortalException {

		ActionableDynamicQuery actionableDynamicQuery =
			getActionableDynamicQuery();

		actionableDynamicQuery.setCompanyId(companyId);
		actionableDynamicQuery.setPerformActionMethod(
			(ListTypeEntry listTypeEntry) -> {
				try {
					listTypeEntryLocalService.deleteListTypeEntry(
						listTypeEntry);
				}
				catch (PortalException portalException) {
					_log.error(
						"Unable to delete list type entry " +
							listTypeEntry.getListTypeEntryId(),
						portalException);
				}
			});

		actionableDynamicQuery.performActions();
	}

	@Indexable(type = IndexableType.DELETE)
	@Override
	public ListTypeEntry deleteListTypeEntry(ListTypeEntry listTypeEntry)
		throws PortalException {

		ListTypeEntryUtil.validateInvokerBundle(
			"Only allowed bundles can delete system list type entries",
			listTypeEntry.isSystem());

		return listTypeEntryPersistence.remove(listTypeEntry);
	}

	@Indexable(type = IndexableType.DELETE)
	@Override
	public ListTypeEntry deleteListTypeEntry(long listTypeEntryId)
		throws PortalException {

		ListTypeEntry listTypeEntry = listTypeEntryPersistence.findByPrimaryKey(
			listTypeEntryId);

		return deleteListTypeEntry(listTypeEntry);
	}

	@Override
	public ListTypeEntry fetchListTypeEntry(
		long listTypeDefinitionId, String key) {

		return listTypeEntryPersistence.fetchByLTDI_K(
			listTypeDefinitionId, key);
	}

	@Override
	public ListTypeEntry fetchListTypeEntryByExternalReferenceCode(
		String externalReferenceCode, long companyId,
		long listTypeDefinitionId) {

		return listTypeEntryPersistence.fetchByERC_C_LTDI(
			externalReferenceCode, companyId, listTypeDefinitionId);
	}

	@Override
	public List<ListTypeEntry> getListTypeEntries(long listTypeDefinitionId) {
		return listTypeEntryPersistence.findByListTypeDefinitionId(
			listTypeDefinitionId);
	}

	@Override
	public List<ListTypeEntry> getListTypeEntries(
		long listTypeDefinitionId, int start, int end) {

		return listTypeEntryPersistence.findByListTypeDefinitionId(
			listTypeDefinitionId, start, end);
	}

	@Override
	public List<ListTypeEntry> getListTypeEntries(
		long listTypeDefinitionId, int start, int end,
		OrderByComparator<ListTypeEntry> orderByComparator) {

		return listTypeEntryPersistence.findByListTypeDefinitionId(
			listTypeDefinitionId, start, end, orderByComparator);
	}

	@Override
	public List<ListTypeEntry> getListTypeEntries(
		long[] listTypeDefinitionIds) {

		return listTypeEntryPersistence.findByListTypeDefinitionId(
			listTypeDefinitionIds);
	}

	@Override
	public int getListTypeEntriesCount(long listTypeDefinitionId) {
		return listTypeEntryPersistence.countByListTypeDefinitionId(
			listTypeDefinitionId);
	}

	@Override
	public ListTypeEntry getListTypeEntry(long listTypeDefinitionId, String key)
		throws PortalException {

		return listTypeEntryPersistence.findByLTDI_K(listTypeDefinitionId, key);
	}

	@Indexable(type = IndexableType.REINDEX)
	public ListTypeEntry getOrAddEmptyListTypeEntry(
			long userId, long listTypeDefinitionId, String key)
		throws PortalException {

		User user = _userLocalService.getUser(userId);

		return _emptyModelManager.getOrAddEmptyModel(
			ListTypeEntry.class, user.getCompanyId(),
			() -> _addListTypeEntry(
				null, user, listTypeDefinitionId, key,
				HashMapBuilder.put(
					LocaleUtil.getSiteDefault(), key
				).build(),
				0, WorkflowConstants.STATUS_EMPTY, false),
			key,
			(externalReferenceCode, companyId) -> fetchListTypeEntry(
				listTypeDefinitionId, key),
			(externalReferenceCode, companyId) -> getListTypeEntry(
				listTypeDefinitionId, key),
			ListTypeEntry.class.getName());
	}

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public ListTypeEntry updateListTypeEntry(
			String externalReferenceCode, long listTypeEntryId,
			Map<Locale, String> nameMap, int priority)
		throws PortalException {

		_validateName(nameMap);
		_validatePriority(priority);

		ListTypeEntry listTypeEntry = listTypeEntryPersistence.findByPrimaryKey(
			listTypeEntryId);

		listTypeEntry.setNameMap(nameMap);

		if (priority != 0) {
			listTypeEntry.setPriority(priority);
		}

		listTypeEntry.setStatus(
			EmptyModelManagerUtil.solveEmptyModel(
				externalReferenceCode, listTypeEntry.getModelClassName(),
				listTypeEntry.getCompanyId(), 0, listTypeEntry.getStatus(),
				() -> WorkflowConstants.STATUS_APPROVED));

		if (listTypeEntry.isSystem() &&
			!ObjectDefinitionUtil.isInvokerBundleAllowed()) {

			return listTypeEntryPersistence.update(listTypeEntry);
		}

		_validateExternalReferenceCode(
			externalReferenceCode, listTypeEntry.getCompanyId(),
			listTypeEntry.getListTypeDefinitionId(), listTypeEntryId);

		listTypeEntry.setExternalReferenceCode(externalReferenceCode);

		return listTypeEntryPersistence.update(listTypeEntry);
	}

	@Override
	public void updateUserId(long companyId, long oldUserId, long newUserId)
		throws PortalException {

		for (ListTypeEntry listTypeEntry :
				listTypeEntryPersistence.findByC_U(companyId, oldUserId)) {

			listTypeEntry.setUserId(newUserId);

			listTypeEntryPersistence.update(listTypeEntry);
		}
	}

	private ListTypeEntry _addListTypeEntry(
		String externalReferenceCode, User user, long listTypeDefinitionId,
		String key, Map<Locale, String> nameMap, int priority, int status,
		boolean system) {

		ListTypeEntry listTypeEntry = listTypeEntryPersistence.create(
			counterLocalService.increment());

		listTypeEntry.setExternalReferenceCode(externalReferenceCode);
		listTypeEntry.setCompanyId(user.getCompanyId());
		listTypeEntry.setUserId(user.getUserId());
		listTypeEntry.setUserName(user.getFullName());
		listTypeEntry.setListTypeDefinitionId(listTypeDefinitionId);
		listTypeEntry.setKey(key);
		listTypeEntry.setNameMap(nameMap);

		if (priority == 0) {
			priority = _getNextPriority(listTypeDefinitionId);
		}

		listTypeEntry.setPriority(priority);

		listTypeEntry.setSystem(system);
		listTypeEntry.setStatus(status);

		return listTypeEntryPersistence.update(listTypeEntry);
	}

	private int _getNextPriority(long listTypeDefinitionId) {
		List<Integer> results = listTypeEntryPersistence.dslQuery(
			DSLQueryFactoryUtil.select(
				DSLFunctionFactoryUtil.max(
					ListTypeEntryTable.INSTANCE.priority
				).as(
					"maxPriority"
				)
			).from(
				ListTypeEntryTable.INSTANCE
			).where(
				ListTypeEntryTable.INSTANCE.listTypeDefinitionId.eq(
					listTypeDefinitionId)
			));

		int maxPriority = GetterUtil.getInteger(results.get(0));

		if (maxPriority > (Integer.MAX_VALUE - 1000)) {
			return Integer.MAX_VALUE;
		}

		return maxPriority + 1000;
	}

	private void _validateExternalReferenceCode(
		String externalReferenceCode, long companyId, long listTypeDefinitionId,
		long listTypeEntryId) {

		if (Validator.isNull(externalReferenceCode)) {
			return;
		}

		ListTypeEntry listTypeEntry =
			listTypeEntryPersistence.fetchByERC_C_LTDI(
				externalReferenceCode, companyId, listTypeDefinitionId);

		if ((listTypeEntry != null) &&
			(listTypeEntry.getListTypeEntryId() != listTypeEntryId)) {

			throw new DuplicateListTypeEntryExternalReferenceCodeException(
				"Duplicate external reference code " + externalReferenceCode);
		}
	}

	private void _validateKey(long listTypeDefinitionId, String key)
		throws PortalException {

		_listTypeDefinitionPersistence.findByPrimaryKey(listTypeDefinitionId);

		if (Validator.isNull(key)) {
			throw new ListTypeEntryKeyException("Key is null");
		}

		char[] keyCharArray = key.toCharArray();

		for (char c : keyCharArray) {
			if (!Validator.isChar(c) && !Validator.isDigit(c)) {
				throw new ListTypeEntryKeyException(
					"Key must only contain letters and digits");
			}
		}

		ListTypeEntry listTypeEntry = listTypeEntryPersistence.fetchByLTDI_K(
			listTypeDefinitionId, key);

		if (listTypeEntry != null) {
			throw new DuplicateListTypeEntryException("Duplicate key " + key);
		}
	}

	private void _validateName(Map<Locale, String> nameMap)
		throws PortalException {

		Locale locale = LocaleUtil.getSiteDefault();

		if ((nameMap == null) || Validator.isNull(nameMap.get(locale))) {
			throw new ListTypeEntryNameException(
				"Name is null for locale " + locale.getDisplayName());
		}
	}

	private void _validatePriority(int priority) throws PortalException {
		if (priority < 0) {
			throw new ListTypeEntryPriorityException(
				"Priority must not be negative");
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		ListTypeEntryLocalServiceImpl.class);

	@Reference
	private EmptyModelManager _emptyModelManager;

	@Reference
	private ListTypeDefinitionPersistence _listTypeDefinitionPersistence;

	@Reference
	private UserLocalService _userLocalService;

}