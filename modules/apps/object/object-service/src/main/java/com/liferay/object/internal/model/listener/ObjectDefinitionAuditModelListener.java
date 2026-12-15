/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.model.listener;

import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.object.tree.Node;
import com.liferay.object.tree.ObjectDefinitionTreeFactory;
import com.liferay.object.tree.Tree;
import com.liferay.portal.kernel.exception.ModelListenerException;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.search.Indexer;
import com.liferay.portal.kernel.search.IndexerRegistryUtil;

import java.util.Iterator;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Marcela Cunha
 */
@Component(service = ModelListener.class)
public class ObjectDefinitionAuditModelListener
	extends BaseAuditModelListener<ObjectDefinition> {

	@Override
	public void onAfterUpdate(
			ObjectDefinition originalObjectDefinition,
			ObjectDefinition objectDefinition)
		throws ModelListenerException {

		if (!objectDefinition.isRootNode()) {
			return;
		}

		ObjectDefinitionTreeFactory objectDefinitionTreeFactory =
			new ObjectDefinitionTreeFactory(
				_objectDefinitionLocalService, _objectRelationshipLocalService);

		try {
			Tree tree = objectDefinitionTreeFactory.create(
				objectDefinition.getObjectDefinitionId());

			Iterator<Node> iterator = tree.iterator();

			while (iterator.hasNext()) {
				Node node = iterator.next();

				Indexer<ObjectDefinition> indexer =
					IndexerRegistryUtil.nullSafeGetIndexer(
						ObjectDefinition.class);

				indexer.reindex(
					_objectDefinitionLocalService.getObjectDefinition(
						node.getPrimaryKey()));
			}
		}
		catch (Exception exception) {
			throw new ModelListenerException(exception);
		}
	}

	@Override
	protected String[] getAttributeNames() {
		return new String[] {
			"active", "descriptionObjectFieldId", "labelMap", "name",
			"panelAppOrder", "panelCategoryKey", "pluralLabelMap", "portlet",
			"scope", "titleObjectFieldId"
		};
	}

	@Override
	protected void putAdditionalInfo(
		JSONObject additionalInfoJSONObject,
		ObjectDefinition objectDefinition) {

		additionalInfoJSONObject.put(
			"active", objectDefinition.isActive()
		).put(
			"labelMap", objectDefinition.getLabelMap()
		).put(
			"name", objectDefinition.getName()
		).put(
			"scope", objectDefinition.getScope()
		);
	}

	@Reference
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Reference
	private ObjectRelationshipLocalService _objectRelationshipLocalService;

}