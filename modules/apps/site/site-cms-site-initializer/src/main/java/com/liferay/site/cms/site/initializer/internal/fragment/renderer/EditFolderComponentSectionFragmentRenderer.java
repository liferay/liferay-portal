/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.fragment.renderer;

import com.liferay.depot.model.DepotEntry;
import com.liferay.fragment.renderer.FragmentRenderer;
import com.liferay.fragment.renderer.FragmentRendererContext;
import com.liferay.info.constants.InfoDisplayWebKeys;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.rest.filter.factory.FilterFactory;
import com.liferay.object.service.ObjectEntryFolderLocalService;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.site.cms.site.initializer.util.CMSDefaultValueUtil;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Map;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Ambrín Chaudhary
 */
@Component(service = FragmentRenderer.class)
public class EditFolderComponentSectionFragmentRenderer
	extends BaseComponentSectionFragmentRenderer {

	@Override
	public String getCollectionKey() {
		return "sections";
	}

	@Override
	protected String getComponentName() {
		if (FeatureFlagManagerUtil.isEnabled(
				CompanyThreadLocal.getCompanyId(), "LPD-112761")) {

			return "EditFolderDefaultValues";
		}

		return "EditFolder";
	}

	@Override
	protected String getLabelKey() {
		return "edit-folder";
	}

	@Override
	protected Map<String, Object> getProps(
		FragmentRendererContext fragmentRendererContext,
		HttpServletRequest httpServletRequest) {

		ObjectEntryFolder objectEntryFolder = _getObjectEntryFolder(
			httpServletRequest);

		return HashMapBuilder.<String, Object>put(
			"backURL",
			PortalUtil.escapeRedirect(
				ParamUtil.getString(httpServletRequest, "redirect"))
		).put(
			"defaultValues",
			() -> {
				if ((objectEntryFolder == null) ||
					!FeatureFlagManagerUtil.isEnabled(
						objectEntryFolder.getCompanyId(), "LPD-112761")) {

					return null;
				}

				return _getDefaultValuesJSONObject(
					httpServletRequest, objectEntryFolder);
			}
		).put(
			"folderId",
			() -> {
				if (objectEntryFolder == null) {
					return null;
				}

				return objectEntryFolder.getObjectEntryFolderId();
			}
		).put(
			"navigation", ParamUtil.getString(httpServletRequest, "navigation")
		).build();
	}

	private JSONObject _getDefaultValuesJSONObject(
		HttpServletRequest httpServletRequest,
		ObjectEntryFolder objectEntryFolder) {

		try {
			ThemeDisplay themeDisplay =
				(ThemeDisplay)httpServletRequest.getAttribute(
					WebKeys.THEME_DISPLAY);

			if (!_objectEntryFolderModelResourcePermission.contains(
					themeDisplay.getPermissionChecker(), objectEntryFolder,
					ActionKeys.UPDATE)) {

				return null;
			}

			ObjectEntry objectEntry = CMSDefaultValueUtil.fetchObjectEntry(
				objectEntryFolder.getExternalReferenceCode(),
				ObjectEntryFolder.class.getName(),
				objectEntryFolder.getCompanyId(), _filterFactory,
				objectEntryFolder.getGroupId());

			return JSONUtil.put(
				"externalReferenceCode",
				() -> {
					if (objectEntry == null) {
						return null;
					}

					return objectEntry.getExternalReferenceCode();
				}
			).put(
				"folderExternalReferenceCode",
				objectEntryFolder.getExternalReferenceCode()
			).put(
				"groupId", objectEntryFolder.getGroupId()
			).put(
				"inheritedItems",
				_getInheritedItemsJSONArray(objectEntryFolder, themeDisplay)
			).put(
				"items",
				CMSDefaultValueUtil.getDefaultValuesJSONArray(
					objectEntryFolder.getExternalReferenceCode(),
					ObjectEntryFolder.class.getName(),
					objectEntryFolder.getCompanyId(), _filterFactory,
					objectEntryFolder.getGroupId())
			);
		}
		catch (Exception exception) {
			_log.error(exception);

			return null;
		}
	}

	private JSONArray _getInheritedItemsJSONArray(
			ObjectEntryFolder objectEntryFolder, ThemeDisplay themeDisplay)
		throws Exception {

		Map<String, JSONObject> inheritedDefaultValues =
			CMSDefaultValueUtil.getInheritedDefaultValues(
				_filterFactory, objectEntryFolder.getGroupId(),
				objectEntryFolder.getParentObjectEntryFolderId());

		return JSONUtil.toJSONArray(
			inheritedDefaultValues.values(),
			jsonObject -> {
				JSONObject sourceJSONObject = jsonObject.getJSONObject(
					"source");

				if (Objects.equals(
						sourceJSONObject.getString("className"),
						DepotEntry.class.getName())) {

					Group group = _groupLocalService.getGroup(
						objectEntryFolder.getGroupId());

					sourceJSONObject.put(
						"name", group.getName(themeDisplay.getLocale()));

					return jsonObject;
				}

				ObjectEntryFolder sourceObjectEntryFolder =
					_objectEntryFolderLocalService.
						fetchObjectEntryFolderByExternalReferenceCode(
							sourceJSONObject.getString("externalReferenceCode"),
							objectEntryFolder.getGroupId(),
							objectEntryFolder.getCompanyId());

				if (sourceObjectEntryFolder == null) {
					return jsonObject;
				}

				sourceJSONObject.put(
					"editFolderURL",
					HttpComponentsUtil.addParameter(
						StringBundler.concat(
							themeDisplay.getPathFriendlyURLPublic(),
							GroupConstants.CMS_FRIENDLY_URL, "/e/edit-folder/",
							PortalUtil.getClassNameId(ObjectEntryFolder.class),
							"/",
							sourceObjectEntryFolder.getObjectEntryFolderId(),
							"?navigation=default-values"),
						"redirect",
						HttpComponentsUtil.setParameter(
							themeDisplay.getURLCurrent(), "navigation",
							"default-values"))
				).put(
					"name",
					sourceObjectEntryFolder.getLabel(themeDisplay.getLocale())
				);

				return jsonObject;
			});
	}

	private ObjectEntryFolder _getObjectEntryFolder(
		HttpServletRequest httpServletRequest) {

		Object object = httpServletRequest.getAttribute(
			InfoDisplayWebKeys.INFO_ITEM);

		if (object instanceof ObjectEntryFolder) {
			return (ObjectEntryFolder)object;
		}

		return null;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		EditFolderComponentSectionFragmentRenderer.class);

	@Reference(
		target = "(filter.factory.key=" + ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT + ")"
	)
	private FilterFactory<Predicate> _filterFactory;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private ObjectEntryFolderLocalService _objectEntryFolderLocalService;

	@Reference(
		target = "(model.class.name=com.liferay.object.model.ObjectEntryFolder)"
	)
	private ModelResourcePermission<ObjectEntryFolder>
		_objectEntryFolderModelResourcePermission;

}