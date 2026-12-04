/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.product.navigation.product.menu.web.internal.portlet.action;

import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.LayoutTypeException;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.portlet.JSONPortletResponseUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.BaseMVCActionCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.LayoutService;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.product.navigation.product.menu.constants.ProductNavigationProductMenuPortletKeys;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Ming-Gih Lam
 * @author Hugo Huijser
 */
@Component(
	property = {
		"jakarta.portlet.name=" + ProductNavigationProductMenuPortletKeys.PRODUCT_NAVIGATION_PRODUCT_MENU,
		"mvc.command.name=/product_navigation_product_menu/move_layout"
	},
	service = MVCActionCommand.class
)
public class MoveLayoutMVCActionCommand extends BaseMVCActionCommand {

	@Override
	protected void doProcessAction(
			ActionRequest actionRequest, ActionResponse actionResponse)
		throws Exception {

		long plid = ParamUtil.getLong(actionRequest, "plid");

		try {
			_layoutService.updateParentLayoutIdAndPriority(
				plid, ParamUtil.getLong(actionRequest, "parentPlid"),
				ParamUtil.getInteger(actionRequest, "priority"));

			JSONPortletResponseUtil.writeJSON(
				actionRequest, actionResponse,
				JSONUtil.put("status", HttpServletResponse.SC_OK));
		}
		catch (LayoutTypeException layoutTypeException) {
			JSONObject jsonObject = JSONUtil.put(
				"message",
				_getLayoutTypeExceptionMessage(
					_portal.getHttpServletRequest(actionRequest),
					layoutTypeException));

			if ((layoutTypeException.getType() ==
					LayoutTypeException.FIRST_LAYOUT) &&
				(plid > 0)) {

				Layout layout = _layoutLocalService.getLayout(plid);

				jsonObject.put(
					"groupId", layout.getGroupId()
				).put(
					"layoutId", layout.getLayoutId()
				).put(
					"originalParentLayoutId", layout.getParentLayoutId()
				).put(
					"originalParentPlid", layout.getParentPlid()
				).put(
					"originalPriority", layout.getPriority()
				).put(
					"plid", plid
				).put(
					"status", HttpServletResponse.SC_BAD_REQUEST
				);
			}

			JSONPortletResponseUtil.writeJSON(
				actionRequest, actionResponse, jsonObject);
		}

		hideDefaultSuccessMessage(actionRequest);
	}

	private String _getLayoutTypeExceptionMessage(
		HttpServletRequest httpServletRequest,
		LayoutTypeException layoutTypeException) {

		if (layoutTypeException.getType() == LayoutTypeException.FIRST_LAYOUT) {
			return _language.format(
				httpServletRequest,
				"you-cannot-move-this-page-because-the-resulting-order-would-" +
					"place-a-page-of-type-x-as-the-first-page",
				"layout.types." + layoutTypeException.getLayoutType());
		}

		if (layoutTypeException.getType() ==
				LayoutTypeException.FIRST_LAYOUT_PERMISSION) {

			return _language.get(
				httpServletRequest,
				"the-first-page-should-be-visible-for-guest-users");
		}

		if (layoutTypeException.getType() ==
				LayoutTypeException.NOT_PARENTABLE) {

			return _language.get(
				httpServletRequest,
				"a-page-cannot-become-a-child-of-a-page-that-is-not-" +
					"parentable");
		}

		return StringPool.BLANK;
	}

	@Reference
	private Language _language;

	@Reference
	private LayoutLocalService _layoutLocalService;

	@Reference
	private LayoutService _layoutService;

	@Reference
	private Portal _portal;

}