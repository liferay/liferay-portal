/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.portlet.action;

import com.liferay.fragment.entry.processor.helper.FragmentEntryProcessorHelper;
import com.liferay.info.item.ERCInfoItemIdentifier;
import com.liferay.info.item.InfoItemIdentifier;
import com.liferay.info.item.InfoItemReference;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.item.provider.InfoItemFormProvider;
import com.liferay.info.item.provider.InfoItemObjectProvider;
import com.liferay.layout.content.page.editor.constants.ContentPageEditorPortletKeys;
import com.liferay.layout.content.page.editor.web.internal.util.InfoItemPermissionUtil;
import com.liferay.layout.content.page.editor.web.internal.util.MappingContentUtil;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.portlet.JSONPortletResponseUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.BaseMVCResourceCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;

import jakarta.portlet.ResourceRequest;
import jakarta.portlet.ResourceResponse;

import java.util.Locale;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Alvaro Fernandez Gonzalez
 */
@Component(
	property = {
		"jakarta.portlet.name=" + ContentPageEditorPortletKeys.CONTENT_PAGE_EDITOR_PORTLET,
		"mvc.command.name=/layout_content_page_editor/get_image_description_fields"
	},
	service = MVCResourceCommand.class
)
public class GetImageDescriptionFieldsMVCResourceCommand
	extends BaseMVCResourceCommand {

	@Override
	protected void doServeResource(
			ResourceRequest resourceRequest, ResourceResponse resourceResponse)
		throws Exception {

		ThemeDisplay themeDisplay = (ThemeDisplay)resourceRequest.getAttribute(
			WebKeys.THEME_DISPLAY);

		try {
			long fileEntryId = ParamUtil.getLong(
				resourceRequest, "fileEntryId");

			if (fileEntryId <= 0) {
				fileEntryId = _getFileEntryId(
					themeDisplay.getLocale(), resourceRequest);
			}

			JSONPortletResponseUtil.writeJSON(
				resourceRequest, resourceResponse,
				_getImageDescriptionFieldsJSONArray(
					fileEntryId, themeDisplay.getLocale(),
					themeDisplay.getPermissionChecker()));
		}
		catch (Exception exception) {
			_log.error("Unable to get image description fields", exception);

			JSONPortletResponseUtil.writeJSON(
				resourceRequest, resourceResponse,
				JSONUtil.put(
					"error",
					_language.get(
						themeDisplay.getRequest(),
						"an-unexpected-error-occurred")));
		}
	}

	private JSONObject _fetchFieldJSONObject(JSONArray jsonArray, String key) {
		for (int i = 0; i < jsonArray.length(); i++) {
			JSONObject jsonObject = jsonArray.getJSONObject(i);

			if (jsonObject.has("fields")) {
				jsonObject = _fetchFieldJSONObject(
					jsonObject.getJSONArray("fields"), key);

				if (jsonObject != null) {
					return jsonObject;
				}
			}
			else if (Objects.equals(jsonObject.getString("key"), key)) {
				return jsonObject;
			}
		}

		return null;
	}

	private long _getFileEntryId(
		Locale locale, ResourceRequest resourceRequest) {

		long classNameId = ParamUtil.getLong(resourceRequest, "classNameId");

		if (classNameId == 0) {
			return 0;
		}

		long classPK = ParamUtil.getLong(resourceRequest, "classPK");
		String externalReferenceCode = ParamUtil.getString(
			resourceRequest, "externalReferenceCode");
		String fieldId = ParamUtil.getString(resourceRequest, "fieldId");

		if ((classPK > 0) || Validator.isNull(externalReferenceCode)) {
			return _fragmentEntryProcessorHelper.getFileEntryId(
				new InfoItemReference(
					_portal.getClassName(classNameId), classPK),
				fieldId, locale);
		}

		return _fragmentEntryProcessorHelper.getFileEntryId(
			new InfoItemReference(
				_portal.getClassName(classNameId),
				new ERCInfoItemIdentifier(
					externalReferenceCode,
					ParamUtil.getString(
						resourceRequest, "scopeExternalReferenceCode", null))),
			fieldId, locale);
	}

	private JSONArray _getImageDescriptionFieldsJSONArray(
			long fileEntryId, Locale locale,
			PermissionChecker permissionChecker)
		throws Exception {

		if (fileEntryId <= 0) {
			return JSONUtil.putAll();
		}

		InfoItemReference infoItemReference =
			_fragmentEntryProcessorHelper.getImageFieldsInfoItemReference(
				fileEntryId);

		if (!InfoItemPermissionUtil.hasViewPermission(
				infoItemReference, _infoItemServiceRegistry,
				permissionChecker)) {

			return JSONUtil.putAll();
		}

		InfoItemIdentifier infoItemIdentifier =
			infoItemReference.getInfoItemIdentifier();

		InfoItemFormProvider<Object> infoItemFormProvider =
			_infoItemServiceRegistry.getFirstInfoItemService(
				InfoItemFormProvider.class, infoItemReference.getClassName());
		InfoItemObjectProvider<Object> infoItemObjectProvider =
			_infoItemServiceRegistry.getFirstInfoItemService(
				InfoItemObjectProvider.class, infoItemReference.getClassName(),
				infoItemIdentifier.getInfoItemServiceFilter());

		if ((infoItemFormProvider == null) ||
			(infoItemObjectProvider == null)) {

			return JSONUtil.putAll();
		}

		JSONArray jsonArray = MappingContentUtil.getMappingFieldsJSONArray(
			infoItemFormProvider.getInfoForm(
				infoItemObjectProvider.getInfoItem(infoItemIdentifier)),
			locale);

		_markDefaultField(jsonArray);

		return jsonArray;
	}

	private void _markDefaultField(JSONArray jsonArray) {
		for (String defaultFieldKey :
				new String[] {"FileEntry_description", "ObjectField_title"}) {

			JSONObject jsonObject = _fetchFieldJSONObject(
				jsonArray, defaultFieldKey);

			if (jsonObject != null) {
				jsonObject.put("default", true);

				return;
			}
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		GetImageDescriptionFieldsMVCResourceCommand.class);

	@Reference
	private FragmentEntryProcessorHelper _fragmentEntryProcessorHelper;

	@Reference
	private InfoItemServiceRegistry _infoItemServiceRegistry;

	@Reference
	private Language _language;

	@Reference
	private Portal _portal;

}