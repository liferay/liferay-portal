/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.segments.web.internal.portlet.action;

import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.ClassedModel;
import com.liferay.portal.kernel.model.ShardedModel;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.JSONPortletResponseUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.BaseMVCResourceCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.permission.UserPermissionUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.segments.constants.SegmentsPortletKeys;
import com.liferay.segments.field.customizer.SegmentsFieldCustomizer;
import com.liferay.segments.field.customizer.SegmentsFieldCustomizerRegistry;

import jakarta.portlet.ResourceRequest;
import jakarta.portlet.ResourceResponse;

import java.util.Locale;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author David Arques
 * @author Eduardo García
 */
@Component(
	property = {
		"jakarta.portlet.name=" + SegmentsPortletKeys.SEGMENTS,
		"mvc.command.name=/segments/get_segments_field_value_name"
	},
	service = MVCResourceCommand.class
)
public class GetSegmentsFieldValueNameMVCResourceCommand
	extends BaseMVCResourceCommand {

	@Override
	protected void doServeResource(
			ResourceRequest resourceRequest, ResourceResponse resourceResponse)
		throws Exception {

		ThemeDisplay themeDisplay = (ThemeDisplay)resourceRequest.getAttribute(
			WebKeys.THEME_DISPLAY);

		JSONPortletResponseUtil.writeJSON(
			resourceRequest, resourceResponse,
			getFieldValueNameJSONObject(
				themeDisplay.getCompanyId(),
				ParamUtil.getString(resourceRequest, "entityName"),
				ParamUtil.getString(resourceRequest, "fieldName"),
				ParamUtil.getString(resourceRequest, "fieldValue"),
				_portal.getLocale(resourceRequest),
				themeDisplay.getScopeGroupId()));
	}

	protected JSONObject getFieldValueNameJSONObject(
		long companyId, String entityName, String fieldName, String fieldValue,
		Locale locale, long scopeGroupId) {

		return JSONUtil.put(
			"fieldValueName",
			_getFieldValueName(
				companyId, entityName, fieldName, fieldValue, locale,
				scopeGroupId));
	}

	private String _getFieldValueName(
		long companyId, String entityName, String fieldName, String fieldValue,
		Locale locale, long scopeGroupId) {

		SegmentsFieldCustomizer segmentsFieldCustomizer =
			_segmentsFieldCustomizerRegistry.getSegmentsFieldCustomizer(
				entityName, fieldName);

		if (segmentsFieldCustomizer == null) {
			return null;
		}

		if (!_hasViewPermission(
				segmentsFieldCustomizer.getClassedModel(fieldValue), companyId,
				scopeGroupId)) {

			return fieldValue;
		}

		return segmentsFieldCustomizer.getFieldValueName(fieldValue, locale);
	}

	private boolean _hasViewPermission(
		ClassedModel classedModel, long companyId, long scopeGroupId) {

		if (classedModel instanceof ShardedModel) {
			ShardedModel shardedModel = (ShardedModel)classedModel;

			if (shardedModel.getCompanyId() != companyId) {
				return false;
			}
		}

		if (classedModel instanceof User) {
			User user = (User)classedModel;

			if (!UserPermissionUtil.contains(
					PermissionThreadLocal.getPermissionChecker(),
					user.getUserId(), ActionKeys.VIEW) &&
				!_userLocalService.hasGroupUser(
					scopeGroupId, user.getUserId())) {

				return false;
			}
		}

		return true;
	}

	@Reference
	private Portal _portal;

	@Reference
	private SegmentsFieldCustomizerRegistry _segmentsFieldCustomizerRegistry;

	@Reference
	private UserLocalService _userLocalService;

}