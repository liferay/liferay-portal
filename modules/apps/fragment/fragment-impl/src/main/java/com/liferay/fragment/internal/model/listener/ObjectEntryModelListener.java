/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.internal.model.listener;

import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.portal.kernel.model.ModelListener;

import org.osgi.service.component.annotations.Component;

/**
 * @author Alvaro Fernandez Gonzalez
 */
@Component(service = ModelListener.class)
public class ObjectEntryModelListener
	extends BaseFragmentEntryLinkCacheModelListener<ObjectEntry> {

	@Override
	public void onAfterUpdate(
		ObjectEntry originalObjectEntry, ObjectEntry objectEntry) {

		if (objectEntry.isTypeDraft()) {
			return;
		}

		ObjectDefinition objectDefinition = objectEntry.getObjectDefinition();

		if (!objectDefinition.isCMS()) {
			return;
		}

		removeFragmentEntryLinkCaches(
			portal.getClassNameId(objectDefinition.getClassName()),
			objectEntry.getObjectEntryId());
	}

}