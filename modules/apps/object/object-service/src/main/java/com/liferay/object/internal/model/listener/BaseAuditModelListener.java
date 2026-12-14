/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.model.listener;

import com.liferay.portal.kernel.audit.AuditMessage;
import com.liferay.portal.kernel.audit.AuditRouter;
import com.liferay.portal.kernel.exception.ModelListenerException;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.BaseModel;
import com.liferay.portal.kernel.model.BaseModelListener;
import com.liferay.portal.security.audit.event.generators.constants.EventTypes;
import com.liferay.portal.security.audit.event.generators.util.AttributesBuilder;
import com.liferay.portal.security.audit.event.generators.util.AuditMessageBuilder;

import org.osgi.service.component.annotations.Reference;

/**
 * @author Shuyang Zhou
 */
public abstract class BaseAuditModelListener<T extends BaseModel<T>>
	extends BaseModelListener<T> {

	@Override
	public void onBeforeCreate(T model) throws ModelListenerException {
		_route(EventTypes.ADD, model);
	}

	@Override
	public void onBeforeRemove(T model) throws ModelListenerException {
		_route(EventTypes.DELETE, model);
	}

	@Override
	public void onBeforeUpdate(T originalModel, T model)
		throws ModelListenerException {

		try {
			AttributesBuilder attributesBuilder = new AttributesBuilder(
				model, originalModel);

			for (String attributeName : getAttributeNames()) {
				attributesBuilder.add(attributeName);
			}

			auditRouter.route(
				AuditMessageBuilder.buildAuditMessage(
					model.getModelClassName(), (Long)model.getPrimaryKeyObj(),
					EventTypes.UPDATE, attributesBuilder.getAttributes()));
		}
		catch (Exception exception) {
			throw new ModelListenerException(exception);
		}
	}

	protected abstract String[] getAttributeNames();

	protected abstract void putAdditionalInfo(
		JSONObject additionalInfoJSONObject, T model);

	@Reference
	protected AuditRouter auditRouter;

	private void _route(String eventType, T model)
		throws ModelListenerException {

		try {
			AuditMessage auditMessage = AuditMessageBuilder.buildAuditMessage(
				model.getModelClassName(), (Long)model.getPrimaryKeyObj(),
				eventType, null);

			putAdditionalInfo(auditMessage.getAdditionalInfo(), model);

			auditRouter.route(auditMessage);
		}
		catch (Exception exception) {
			throw new ModelListenerException(exception);
		}
	}

}