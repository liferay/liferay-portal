/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.model.listener;

import com.liferay.message.boards.model.MBMessage;
import com.liferay.portal.kernel.comment.Comment;
import com.liferay.portal.kernel.exception.ModelListenerException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.BaseModelListener;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.subscription.service.SubscriptionLocalService;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Jan Brychta
 */
@Component(service = ModelListener.class)
public class MBMessageModelListener extends BaseModelListener<MBMessage> {

	@Override
	public void onAfterRemove(MBMessage mbMessage)
		throws ModelListenerException {

		if (!mbMessage.isDiscussion()) {
			return;
		}

		try {
			_subscriptionLocalService.deleteSubscriptions(
				mbMessage.getCompanyId(), Comment.class.getName(),
				mbMessage.getMessageId());
		}
		catch (PortalException portalException) {
			throw new ModelListenerException(portalException);
		}
	}

	@Reference
	private SubscriptionLocalService _subscriptionLocalService;

}