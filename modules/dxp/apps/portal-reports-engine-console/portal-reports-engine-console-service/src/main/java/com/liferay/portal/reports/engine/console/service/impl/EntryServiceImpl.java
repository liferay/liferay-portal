/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.reports.engine.console.service.impl;

import com.liferay.document.library.kernel.exception.NoSuchFileException;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.aop.AopService;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.OrderByComparator;
import com.liferay.portal.reports.engine.console.model.Definition;
import com.liferay.portal.reports.engine.console.model.Entry;
import com.liferay.portal.reports.engine.console.service.base.EntryServiceBaseImpl;
import com.liferay.portal.reports.engine.console.service.permission.ReportsActionKeys;

import java.io.InputStream;

import java.util.Date;
import java.util.List;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gavin Wan
 */
@Component(
	property = {
		"json.web.service.context.name=reports",
		"json.web.service.context.path=Entry"
	},
	service = AopService.class
)
public class EntryServiceImpl extends EntryServiceBaseImpl {

	@Override
	public Entry addEntry(
			long groupId, long definitionId, String format,
			boolean schedulerRequest, Date startDate, Date endDate,
			boolean repeating, String recurrence, String emailNotifications,
			String emailDelivery, String portletId, String pageURL,
			String reportName, String reportParameters,
			ServiceContext serviceContext)
		throws PortalException {

		_definitionModelResourcePermission.check(
			getPermissionChecker(), definitionId, ReportsActionKeys.ADD_REPORT);

		return entryLocalService.addEntry(
			getUserId(), groupId, definitionId, format, schedulerRequest,
			startDate, endDate, repeating, recurrence, emailNotifications,
			emailDelivery, portletId, pageURL, reportName, reportParameters,
			serviceContext);
	}

	/**
	 * @deprecated As of Cavanaugh (7.4.x), replaced by {@link
	 *             #deleteAttachment(long, String)}
	 */
	@Deprecated
	@Override
	public void deleteAttachment(long companyId, long entryId, String fileName)
		throws PortalException {

		deleteAttachment(entryId, fileName);
	}

	@Override
	public void deleteAttachment(long entryId, String fileName)
		throws PortalException {

		Entry entry = entryPersistence.findByPrimaryKey(entryId);

		_entryModelResourcePermission.check(
			getPermissionChecker(), entry, ActionKeys.DELETE);

		_validateAttachment(entry, fileName);

		entryLocalService.deleteAttachment(entry.getCompanyId(), fileName);
	}

	@Override
	public Entry deleteEntry(long entryId) throws PortalException {
		_entryModelResourcePermission.check(
			getPermissionChecker(), entryId, ActionKeys.DELETE);

		return entryLocalService.deleteEntry(entryId);
	}

	@Override
	public InputStream getAttachmentAsStream(long entryId, String fileName)
		throws PortalException {

		Entry entry = entryPersistence.findByPrimaryKey(entryId);

		_entryModelResourcePermission.check(
			getPermissionChecker(), entry, ActionKeys.VIEW);

		_validateAttachment(entry, fileName);

		return entryLocalService.getAttachmentAsStream(
			entry.getCompanyId(), fileName);
	}

	@Override
	public List<Entry> getEntries(
			long groupId, String definitionName, String userName,
			Date createDateGT, Date createDateLT, boolean andSearch, int start,
			int end, OrderByComparator<Entry> orderByComparator)
		throws PortalException {

		return entryFinder.filterFindByG_CD_N_SN(
			groupId, definitionName, userName, createDateGT, createDateLT,
			andSearch, start, end, orderByComparator);
	}

	@Override
	public int getEntriesCount(
			long groupId, String definitionName, String userName,
			Date createDateGT, Date createDateLT, boolean andSearch)
		throws PortalException {

		return entryFinder.filterCountByG_CD_N_SN(
			groupId, definitionName, userName, createDateGT, createDateLT,
			andSearch);
	}

	@Override
	public void sendEmails(
			long entryId, String fileName, String[] emailAddresses,
			boolean notification)
		throws PortalException {

		Entry entry = entryPersistence.findByPrimaryKey(entryId);

		_entryModelResourcePermission.check(
			getPermissionChecker(), entry, ActionKeys.VIEW);

		_validateAttachment(entry, fileName);

		entryLocalService.sendEmails(
			entryId, fileName, emailAddresses, notification);
	}

	@Override
	public void unscheduleEntry(long entryId) throws PortalException {
		_entryModelResourcePermission.check(
			getPermissionChecker(), entryId, ActionKeys.DELETE);

		entryLocalService.unscheduleEntry(entryId);
	}

	private void _validateAttachment(Entry entry, String fileName)
		throws PortalException {

		if (!ArrayUtil.contains(entry.getAttachmentsFileNames(), fileName)) {
			throw new NoSuchFileException(
				StringBundler.concat(
					"Entry ", entry.getEntryId(),
					" does not have the attachment ", fileName));
		}
	}

	@Reference(
		target = "(model.class.name=com.liferay.portal.reports.engine.console.model.Definition)"
	)
	private ModelResourcePermission<Definition>
		_definitionModelResourcePermission;

	@Reference(
		target = "(model.class.name=com.liferay.portal.reports.engine.console.model.Entry)"
	)
	private ModelResourcePermission<Entry> _entryModelResourcePermission;

}