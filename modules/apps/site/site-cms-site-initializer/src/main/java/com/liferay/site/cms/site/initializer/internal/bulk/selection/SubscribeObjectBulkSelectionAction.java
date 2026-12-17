/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.bulk.selection;

import com.liferay.bulk.selection.BulkSelection;
import com.liferay.bulk.selection.BulkSelectionAction;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.service.ObjectEntryFolderService;
import com.liferay.object.service.ObjectEntryService;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.site.cms.site.initializer.bulk.selection.BaseObjectBulkSelectionAction;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Jan Brychta
 */
@Component(
	property = "bulk.selection.action.key=subscribe.object",
	service = BulkSelectionAction.class
)
public class SubscribeObjectBulkSelectionAction
	extends BaseObjectBulkSelectionAction {

	@Override
	protected void doExecute(
			User user, Map<String, Serializable> inputMap, Object object)
		throws Exception {

		try {
			if (object instanceof ObjectEntryFolder) {
				ObjectEntryFolder objectEntryFolder = (ObjectEntryFolder)object;

				_objectEntryFolderService.subscribeObjectEntryFolder(
					objectEntryFolder.getGroupId(),
					objectEntryFolder.getObjectEntryFolderId());
			}
			else if (object instanceof ObjectEntry) {
				ObjectEntry objectEntry = (ObjectEntry)object;

				_objectEntryService.subscribeObjectEntry(
					objectEntry.getGroupId(), objectEntry.getObjectEntryId());
			}
			else {
				throw new IllegalArgumentException(
					"Unsupported object " + object);
			}
		}
		catch (UnsupportedOperationException unsupportedOperationException) {
			if (_log.isDebugEnabled()) {
				_log.debug(unsupportedOperationException);
			}
		}
	}

	@Override
	protected List<Object> getItems(
			User user, BulkSelection<Object> bulkSelection)
		throws PortalException {

		List<Object> items = new ArrayList<>();

		if (!FeatureFlagManagerUtil.isEnabled(
				user.getCompanyId(), "LPD-103654")) {

			return items;
		}

		List<ObjectEntryFolder> objectEntryFolders = new ArrayList<>();
		List<Object> objects = new ArrayList<>();

		bulkSelection.forEach(
			object -> {
				if (object instanceof ObjectEntryFolder) {
					objectEntryFolders.add((ObjectEntryFolder)object);
				}
				else {
					objects.add(object);
				}
			});

		objectEntryFolders.sort(
			Comparator.comparingInt(
				objectEntryFolder -> StringUtil.count(
					objectEntryFolder.getTreePath(), StringPool.SLASH)));

		items.addAll(objectEntryFolders);
		items.addAll(objects);

		return items;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		SubscribeObjectBulkSelectionAction.class);

	@Reference
	private ObjectEntryFolderService _objectEntryFolderService;

	@Reference
	private ObjectEntryService _objectEntryService;

}