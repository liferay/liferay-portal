/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.web.internal.object.entries.portlet.action;

import com.liferay.object.exception.ObjectEntryGroupIdException;
import com.liferay.object.exception.ObjectEntryValuesException;
import com.liferay.object.service.ObjectRelationshipService;
import com.liferay.portal.kernel.portlet.bridges.mvc.BaseMVCActionCommand;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.servlet.SessionErrors;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.ParamUtil;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;

/**
 * @author Marco Leo
 */
public class EditObjectEntryRelatedModelMVCActionCommand
	extends BaseMVCActionCommand {

	public EditObjectEntryRelatedModelMVCActionCommand(
		ObjectRelationshipService objectRelationshipService) {

		_objectRelationshipService = objectRelationshipService;
	}

	@Override
	protected void doProcessAction(
			ActionRequest actionRequest, ActionResponse actionResponse)
		throws Exception {

		String cmd = ParamUtil.getString(actionRequest, Constants.CMD);

		if (cmd.equals(Constants.ASSIGN)) {
			_addObjectRelationshipMappingTableValues(
				actionRequest, actionResponse);
		}
	}

	private void _addObjectRelationshipMappingTableValues(
			ActionRequest actionRequest, ActionResponse actionResponse)
		throws Exception {

		try {
			_objectRelationshipService.addObjectRelationshipMappingTableValues(
				ParamUtil.getLong(actionRequest, "objectRelationshipId"),
				ParamUtil.getLong(actionRequest, "objectEntryId"),
				ParamUtil.getLong(
					actionRequest, "objectRelationshipPrimaryKey2"),
				new ServiceContext());
		}
		catch (Exception exception) {
			if (exception instanceof ObjectEntryGroupIdException ||
				exception instanceof ObjectEntryValuesException) {

				SessionErrors.add(actionRequest, exception.getClass());

				String redirect = ParamUtil.getString(
					actionRequest, "redirect");

				sendRedirect(actionRequest, actionResponse, redirect);
			}
			else if (exception instanceof
						PrincipalException.MustHavePermission) {

				SessionErrors.add(actionRequest, exception.getClass());

				hideDefaultErrorMessage(actionRequest);

				sendRedirect(
					actionRequest, actionResponse,
					ParamUtil.getString(actionRequest, "redirect"));
			}
			else {
				throw exception;
			}
		}
	}

	private final ObjectRelationshipService _objectRelationshipService;

}