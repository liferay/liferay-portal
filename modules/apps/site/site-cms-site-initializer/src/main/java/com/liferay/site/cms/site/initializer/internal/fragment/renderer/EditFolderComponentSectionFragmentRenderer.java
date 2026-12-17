/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.fragment.renderer;

import com.liferay.depot.model.DepotEntry;
import com.liferay.fragment.renderer.FragmentRenderer;
import com.liferay.fragment.renderer.FragmentRendererContext;
import com.liferay.info.constants.InfoDisplayWebKeys;
import com.liferay.list.type.model.ListTypeDefinition;
import com.liferay.list.type.model.ListTypeEntry;
import com.liferay.list.type.service.ListTypeDefinitionLocalService;
import com.liferay.list.type.service.ListTypeEntryLocalService;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectFolderConstants;
import com.liferay.object.field.business.type.ObjectFieldBusinessType;
import com.liferay.object.field.business.type.ObjectFieldBusinessTypeRegistry;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.model.ObjectField;
import com.liferay.object.rest.filter.factory.FilterFactory;
import com.liferay.object.service.ObjectDefinitionService;
import com.liferay.object.service.ObjectEntryFolderLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerList;
import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerListFactory;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.editor.configuration.EditorConfiguration;
import com.liferay.portal.kernel.editor.configuration.EditorConfigurationFactoryUtil;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.portlet.RequestBackedPortletURLFactoryUtil;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.site.cms.site.initializer.contributor.CMSStructureObjectFolderContributor;
import com.liferay.site.cms.site.initializer.internal.util.ActionUtil;
import com.liferay.site.cms.site.initializer.internal.util.ObjectEntryFolderUtil;
import com.liferay.site.cms.site.initializer.util.CMSDefaultValueUtil;

import jakarta.servlet.http.HttpServletRequest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.osgi.framework.BundleContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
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

	@Activate
	protected void activate(BundleContext bundleContext) {
		_cmsStructureObjectFolderContributors = ServiceTrackerListFactory.open(
			bundleContext, CMSStructureObjectFolderContributor.class,
			Comparator.naturalOrder());
	}

	@Deactivate
	protected void deactivate() {
		_cmsStructureObjectFolderContributors.close();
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

	private JSONObject _getAvailableObjectFieldJSONObject(
			ListTypeDefinition listTypeDefinition, Locale locale,
			ObjectField objectField)
		throws Exception {

		JSONObject jsonObject = JSONUtil.put(
			"label", objectField.getLabel(locale)
		).put(
			"localized", objectField.isLocalized()
		).put(
			"name", objectField.getName()
		).put(
			"type", objectField.getBusinessType()
		).put(
			"typeLabel",
			() -> {
				ObjectFieldBusinessType objectFieldBusinessType =
					_objectFieldBusinessTypeRegistry.getObjectFieldBusinessType(
						objectField.getBusinessType());

				if (objectFieldBusinessType == null) {
					return objectField.getBusinessType();
				}

				return objectFieldBusinessType.getLabel(locale);
			}
		);

		if (objectField.compareBusinessType(
				ObjectFieldConstants.BUSINESS_TYPE_LONG_TEXT) ||
			objectField.compareBusinessType(
				ObjectFieldConstants.BUSINESS_TYPE_TEXT)) {

			jsonObject.put(
				"maxLength", CMSDefaultValueUtil.getMaxLength(objectField));
		}

		if (listTypeDefinition == null) {
			return jsonObject;
		}

		return jsonObject.put(
			"listTypeDefinitionERC",
			listTypeDefinition.getExternalReferenceCode()
		).put(
			"listTypeDefinitionName", listTypeDefinition.getName(locale)
		).put(
			"options",
			JSONUtil.toJSONArray(
				_listTypeEntryLocalService.getListTypeEntries(
					listTypeDefinition.getListTypeDefinitionId()),
				(ListTypeEntry listTypeEntry) -> JSONUtil.put(
					"key", listTypeEntry.getKey()
				).put(
					"label", listTypeEntry.getName(locale)
				))
		);
	}

	private JSONArray _getAvailableObjectFieldsJSONArray(
			Locale locale, ObjectEntryFolder objectEntryFolder)
		throws Exception {

		ObjectEntryFolder rootObjectEntryFolder =
			_objectEntryFolderLocalService.fetchObjectEntryFolder(
				com.liferay.object.entry.folder.util.ObjectEntryFolderUtil.
					getRootObjectEntryFolderId(
						objectEntryFolder.getObjectEntryFolderId()));

		if (rootObjectEntryFolder == null) {
			return JSONUtil.putAll();
		}

		Set<String> defaultValueExcludedObjectFieldNames =
			Collections.emptySet();
		String objectFolderExternalReferenceCode = null;

		String rootObjectEntryFolderExternalReferenceCode =
			rootObjectEntryFolder.getExternalReferenceCode();

		if (Objects.equals(
				rootObjectEntryFolderExternalReferenceCode,
				ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS)) {

			objectFolderExternalReferenceCode =
				ObjectFolderConstants.
					EXTERNAL_REFERENCE_CODE_CONTENT_STRUCTURES;
		}
		else if (Objects.equals(
					rootObjectEntryFolderExternalReferenceCode,
					ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_FILES)) {

			objectFolderExternalReferenceCode =
				ObjectFolderConstants.EXTERNAL_REFERENCE_CODE_FILE_TYPES;
		}
		else {
			for (CMSStructureObjectFolderContributor
					cmsStructureObjectFolderContributor :
						_cmsStructureObjectFolderContributors) {

				if (Objects.equals(
						rootObjectEntryFolderExternalReferenceCode,
						cmsStructureObjectFolderContributor.
							getObjectEntryFolderExternalReferenceCode())) {

					defaultValueExcludedObjectFieldNames =
						cmsStructureObjectFolderContributor.
							getDefaultValueExcludedObjectFieldNames();
					objectFolderExternalReferenceCode =
						cmsStructureObjectFolderContributor.
							getObjectFolderExternalReferenceCode();

					break;
				}
			}
		}

		if (Validator.isNull(objectFolderExternalReferenceCode)) {
			return JSONUtil.putAll();
		}

		Map<String, JSONObject> availableFields = new LinkedHashMap<>();
		Set<String> excludedObjectFieldKeys = new HashSet<>();

		for (ObjectDefinition objectDefinition :
				_objectDefinitionService.getCMSObjectDefinitions(
					objectEntryFolder.getCompanyId(),
					new String[] {objectFolderExternalReferenceCode})) {

			List<Long> acceptedDepotEntryGroupIds =
				ActionUtil.getAcceptedDepotEntryGroupIds(
					List.of(objectEntryFolder.getGroupId()),
					objectDefinition.getObjectDefinitionId());

			if (acceptedDepotEntryGroupIds.isEmpty()) {
				continue;
			}

			for (ObjectField objectField :
					_objectFieldLocalService.getObjectFields(
						objectDefinition.getObjectDefinitionId())) {

				ListTypeDefinition listTypeDefinition = null;

				if (objectField.getListTypeDefinitionId() > 0) {
					listTypeDefinition =
						_listTypeDefinitionLocalService.fetchListTypeDefinition(
							objectField.getListTypeDefinitionId());
				}

				String listTypeDefinitionExternalReferenceCode = null;

				if (listTypeDefinition != null) {
					listTypeDefinitionExternalReferenceCode =
						listTypeDefinition.getExternalReferenceCode();
				}

				String objectFieldKey = CMSDefaultValueUtil.getObjectFieldKey(
					listTypeDefinitionExternalReferenceCode,
					objectField.getName(), objectField.getBusinessType());

				if (defaultValueExcludedObjectFieldNames.contains(
						objectField.getName()) ||
					!CMSDefaultValueUtil.isAvailableObjectField(objectField)) {

					excludedObjectFieldKeys.add(objectFieldKey);

					continue;
				}

				JSONObject availableFieldJSONObject = availableFields.get(
					objectFieldKey);

				if (availableFieldJSONObject != null) {
					if (availableFieldJSONObject.has("maxLength")) {
						availableFieldJSONObject.put(
							"maxLength",
							Math.min(
								availableFieldJSONObject.getInt("maxLength"),
								CMSDefaultValueUtil.getMaxLength(objectField)));
					}

					continue;
				}

				availableFields.put(
					objectFieldKey,
					_getAvailableObjectFieldJSONObject(
						listTypeDefinition, locale, objectField));
			}
		}

		for (String excludedObjectFieldKey : excludedObjectFieldKeys) {
			availableFields.remove(excludedObjectFieldKey);
		}

		List<JSONObject> jsonObjects = new ArrayList<>(
			availableFields.values());

		jsonObjects.sort(
			Comparator.comparing(
				jsonObject -> jsonObject.getString("label"),
				String.CASE_INSENSITIVE_ORDER));

		return JSONUtil.toJSONArray(jsonObjects, jsonObject -> jsonObject);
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

			JSONArray availableFieldsJSONArray =
				_getAvailableObjectFieldsJSONArray(
					themeDisplay.getLocale(), objectEntryFolder);
			JSONArray inheritedItemsJSONArray = _getInheritedItemsJSONArray(
				objectEntryFolder, themeDisplay);
			JSONArray itemsJSONArray =
				CMSDefaultValueUtil.getDefaultValuesJSONArray(
					objectEntryFolder.getExternalReferenceCode(),
					ObjectEntryFolder.class.getName(),
					objectEntryFolder.getCompanyId(), _filterFactory,
					objectEntryFolder.getGroupId());

			JSONObject jsonObject = JSONUtil.put(
				"availableFields", availableFieldsJSONArray
			).put(
				"entriesCount",
				ObjectEntryFolderUtil.getObjectEntriesCount(
					objectEntryFolder.getGroupId(),
					objectEntryFolder.getTreePath())
			).put(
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
				"inheritedItems", inheritedItemsJSONArray
			).put(
				"items", itemsJSONArray
			).put(
				"subfoldersCount",
				ObjectEntryFolderUtil.getObjectEntryFoldersCount(
					objectEntryFolder)
			);

			for (JSONArray jsonArray :
					new JSONArray[] {
						availableFieldsJSONArray, inheritedItemsJSONArray,
						itemsJSONArray
					}) {

				for (int i = 0; i < jsonArray.length(); i++) {
					JSONObject fieldJSONObject = jsonArray.getJSONObject(i);

					if (!Objects.equals(
							fieldJSONObject.getString("type"),
							ObjectFieldConstants.BUSINESS_TYPE_RICH_TEXT)) {

						continue;
					}

					EditorConfiguration editorConfiguration =
						EditorConfigurationFactoryUtil.getEditorConfiguration(
							StringPool.BLANK, "rich_text", "ckeditor5_classic",
							HashMapBuilder.<String, Object>put(
								"liferay-ui:input-editor:name",
								"defaultValueRichText"
							).build(),
							themeDisplay,
							RequestBackedPortletURLFactoryUtil.create(
								httpServletRequest));

					Map<String, Object> data = editorConfiguration.getData();

					jsonObject.put("editorConfig", data.get("editorConfig"));

					return jsonObject;
				}
			}

			return jsonObject;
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

	private ServiceTrackerList<CMSStructureObjectFolderContributor>
		_cmsStructureObjectFolderContributors;

	@Reference(
		target = "(filter.factory.key=" + ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT + ")"
	)
	private FilterFactory<Predicate> _filterFactory;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private ListTypeDefinitionLocalService _listTypeDefinitionLocalService;

	@Reference
	private ListTypeEntryLocalService _listTypeEntryLocalService;

	@Reference
	private ObjectDefinitionService _objectDefinitionService;

	@Reference
	private ObjectEntryFolderLocalService _objectEntryFolderLocalService;

	@Reference(
		target = "(model.class.name=com.liferay.object.model.ObjectEntryFolder)"
	)
	private ModelResourcePermission<ObjectEntryFolder>
		_objectEntryFolderModelResourcePermission;

	@Reference
	private ObjectFieldBusinessTypeRegistry _objectFieldBusinessTypeRegistry;

	@Reference
	private ObjectFieldLocalService _objectFieldLocalService;

}