/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.portlet.action;

import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFileEntryType;
import com.liferay.document.library.kernel.model.DLFileEntryTypeConstants;
import com.liferay.document.library.kernel.service.DLFileEntryLocalService;
import com.liferay.document.library.kernel.service.DLFileEntryTypeLocalService;
import com.liferay.fragment.entry.processor.helper.FragmentEntryProcessorHelper;
import com.liferay.info.item.ClassPKInfoItemIdentifier;
import com.liferay.info.item.InfoItemFieldValues;
import com.liferay.info.item.InfoItemFormVariation;
import com.liferay.info.item.InfoItemIdentifier;
import com.liferay.info.item.InfoItemReference;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.item.provider.InfoItemFieldValuesProvider;
import com.liferay.info.item.provider.InfoItemFormVariationsProvider;
import com.liferay.info.pagination.InfoPage;
import com.liferay.info.pagination.Pagination;
import com.liferay.info.search.InfoSearchClassMapperRegistry;
import com.liferay.layout.content.page.editor.constants.ContentPageEditorPortletKeys;
import com.liferay.layout.content.page.editor.web.internal.util.LayoutObjectReferenceUtil;
import com.liferay.layout.content.page.editor.web.internal.util.MappingContentUtil;
import com.liferay.layout.list.retriever.DefaultLayoutListRetrieverContext;
import com.liferay.layout.list.retriever.LayoutListRetriever;
import com.liferay.layout.list.retriever.LayoutListRetrieverRegistry;
import com.liferay.layout.list.retriever.ListObjectReference;
import com.liferay.layout.list.retriever.ListObjectReferenceFactory;
import com.liferay.layout.list.retriever.ListObjectReferenceFactoryRegistry;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.portlet.JSONPortletResponseUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.BaseMVCResourceCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;

import jakarta.portlet.ResourceRequest;
import jakarta.portlet.ResourceResponse;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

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
			JSONPortletResponseUtil.writeJSON(
				resourceRequest, resourceResponse,
				_getImageDescriptionFieldsJSONArray(
					_getFormVariationKeysMap(resourceRequest, themeDisplay),
					themeDisplay.getScopeGroupId(), themeDisplay.getLocale()));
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

	private Set<Long> _getCollectionFileEntryIds(
			String collectionFieldId, String layoutObjectReferenceJSON,
			int numberOfItems, ThemeDisplay themeDisplay)
		throws Exception {

		Set<Long> fileEntryIds = new LinkedHashSet<>();

		JSONObject layoutObjectReferenceJSONObject =
			_jsonFactory.createJSONObject(layoutObjectReferenceJSON);

		String type = layoutObjectReferenceJSONObject.getString("type");

		LayoutListRetriever<?, ListObjectReference> layoutListRetriever =
			(LayoutListRetriever<?, ListObjectReference>)
				_layoutListRetrieverRegistry.getLayoutListRetriever(type);

		ListObjectReferenceFactory<?> listObjectReferenceFactory =
			_listObjectReferenceFactoryRegistry.getListObjectReference(type);

		if ((layoutListRetriever == null) ||
			(listObjectReferenceFactory == null)) {

			return fileEntryIds;
		}

		ListObjectReference listObjectReference =
			listObjectReferenceFactory.getListObjectReference(
				themeDisplay.getCompanyId(), themeDisplay.getScopeGroupId(),
				layoutObjectReferenceJSONObject);

		InfoItemFieldValuesProvider<Object> infoItemFieldValuesProvider =
			_infoItemServiceRegistry.getFirstInfoItemService(
				InfoItemFieldValuesProvider.class,
				_infoSearchClassMapperRegistry.getClassName(
					listObjectReference.getItemType()));

		if (infoItemFieldValuesProvider == null) {
			return fileEntryIds;
		}

		DefaultLayoutListRetrieverContext defaultLayoutListRetrieverContext =
			new DefaultLayoutListRetrieverContext();

		defaultLayoutListRetrieverContext.setConfiguration(
			LayoutObjectReferenceUtil.getConfiguration(
				layoutObjectReferenceJSONObject));
		defaultLayoutListRetrieverContext.setPagination(
			Pagination.of(numberOfItems, 0));
		defaultLayoutListRetrieverContext.setScopeGroupId(
			themeDisplay.getScopeGroupId());

		InfoPage<?> infoPage = layoutListRetriever.getInfoPage(
			listObjectReference, defaultLayoutListRetrieverContext);

		for (Object item : infoPage.getPageItems()) {
			InfoItemFieldValues infoItemFieldValues =
				infoItemFieldValuesProvider.getInfoItemFieldValues(item);

			long fileEntryId = _fragmentEntryProcessorHelper.getFileEntryId(
				infoItemFieldValues.getInfoItemReference(), collectionFieldId,
				themeDisplay.getLocale());

			if (fileEntryId <= 0) {
				continue;
			}

			fileEntryIds.add(fileEntryId);
		}

		return fileEntryIds;
	}

	private Map<String, Set<String>> _getFileEntriesFormVariationKeysMap(
		Set<Long> fileEntryIds) {

		Map<String, Set<String>> formVariationKeysMap = new LinkedHashMap<>();

		for (long fileEntryId : fileEntryIds) {
			InfoItemReference infoItemReference =
				_fragmentEntryProcessorHelper.getImageFieldsInfoItemReference(
					fileEntryId);

			Set<String> formVariationKeys =
				formVariationKeysMap.computeIfAbsent(
					infoItemReference.getClassName(),
					className -> new LinkedHashSet<>());

			formVariationKeys.add(_getFormVariationKey(infoItemReference));
		}

		return formVariationKeysMap;
	}

	private Set<Long> _getFileEntryIds(
			ResourceRequest resourceRequest, ThemeDisplay themeDisplay)
		throws Exception {

		String layoutObjectReferenceJSON = ParamUtil.getString(
			resourceRequest, "layoutObjectReference");

		if (Validator.isNotNull(layoutObjectReferenceJSON)) {
			return _getCollectionFileEntryIds(
				ParamUtil.getString(resourceRequest, "collectionFieldId"),
				layoutObjectReferenceJSON,
				ParamUtil.getInteger(resourceRequest, "numberOfItems", 20),
				themeDisplay);
		}

		Set<Long> fileEntryIds = new LinkedHashSet<>();

		long fileEntryId = ParamUtil.getLong(resourceRequest, "fileEntryId");

		if (fileEntryId <= 0) {
			fileEntryId = _fragmentEntryProcessorHelper.getFileEntryId(
				ParamUtil.getLong(resourceRequest, "classNameId"),
				ParamUtil.getLong(resourceRequest, "classPK"),
				ParamUtil.getString(resourceRequest, "fieldId"),
				themeDisplay.getLocale());
		}

		if (fileEntryId > 0) {
			fileEntryIds.add(fileEntryId);
		}

		return fileEntryIds;
	}

	private String _getFormVariationKey(InfoItemReference infoItemReference) {
		InfoItemIdentifier infoItemIdentifier =
			infoItemReference.getInfoItemIdentifier();

		if (!Objects.equals(
				infoItemReference.getClassName(), FileEntry.class.getName()) ||
			!(infoItemIdentifier instanceof ClassPKInfoItemIdentifier)) {

			return StringPool.BLANK;
		}

		ClassPKInfoItemIdentifier classPKInfoItemIdentifier =
			(ClassPKInfoItemIdentifier)infoItemIdentifier;

		DLFileEntry dlFileEntry = _dlFileEntryLocalService.fetchDLFileEntry(
			classPKInfoItemIdentifier.getClassPK());

		if (dlFileEntry == null) {
			return StringPool.BLANK;
		}

		return String.valueOf(dlFileEntry.getFileEntryTypeId());
	}

	private Map<String, Set<String>> _getFormVariationKeysMap(
			ResourceRequest resourceRequest, ThemeDisplay themeDisplay)
		throws Exception {

		if (Validator.isNotNull(
				ParamUtil.getString(resourceRequest, "mappedField"))) {

			return _getSiteFormVariationKeysMap(
				themeDisplay.getCompanyId(), themeDisplay.getScopeGroupId());
		}

		return _getFileEntriesFormVariationKeysMap(
			_getFileEntryIds(resourceRequest, themeDisplay));
	}

	private JSONArray _getImageDescriptionFieldsJSONArray(
			Map<String, Set<String>> formVariationKeysMap, long groupId,
			Locale locale)
		throws Exception {

		Map<String, JSONObject> fieldJSONObjects = new LinkedHashMap<>();
		Map<String, Map<String, JSONObject>> fieldSetFieldJSONObjects =
			new LinkedHashMap<>();
		Map<String, String> fieldSetLabels = new LinkedHashMap<>();

		for (Map.Entry<String, Set<String>> entry :
				formVariationKeysMap.entrySet()) {

			for (String formVariationKey : entry.getValue()) {
				_putFieldJSONObjects(
					fieldJSONObjects, fieldSetFieldJSONObjects, fieldSetLabels,
					MappingContentUtil.getMappingFieldsJSONArray(
						formVariationKey, groupId, _infoItemServiceRegistry,
						entry.getKey(), locale));
			}
		}

		JSONArray jsonArray = JSONUtil.toJSONArray(
			fieldJSONObjects.values(), jsonObject -> jsonObject, _log);

		for (Map.Entry<String, Map<String, JSONObject>> entry :
				fieldSetFieldJSONObjects.entrySet()) {

			Map<String, JSONObject> jsonObjects = entry.getValue();

			if (jsonObjects.isEmpty()) {
				continue;
			}

			jsonArray.put(
				JSONUtil.put(
					"fields",
					JSONUtil.toJSONArray(
						jsonObjects.values(), jsonObject -> jsonObject, _log)
				).put(
					"label", fieldSetLabels.get(entry.getKey())
				).put(
					"name", entry.getKey()
				));
		}

		_markDefaultField(jsonArray);

		return jsonArray;
	}

	private Map<String, Set<String>> _getSiteFormVariationKeysMap(
		long companyId, long groupId) {

		Map<String, Set<String>> formVariationKeysMap = new LinkedHashMap<>();

		InfoItemFormVariationsProvider<?> infoItemFormVariationsProvider =
			_infoItemServiceRegistry.getFirstInfoItemService(
				InfoItemFormVariationsProvider.class,
				FileEntry.class.getName());

		if (infoItemFormVariationsProvider != null) {
			Set<String> formVariationKeys = new LinkedHashSet<>();

			for (InfoItemFormVariation infoItemFormVariation :
					infoItemFormVariationsProvider.getInfoItemFormVariations(
						groupId)) {

				DLFileEntryType dlFileEntryType =
					_dlFileEntryTypeLocalService.fetchDLFileEntryType(
						GetterUtil.getLong(infoItemFormVariation.getKey()));

				if ((dlFileEntryType != null) &&
					(dlFileEntryType.getScope() ==
						DLFileEntryTypeConstants.
							FILE_ENTRY_TYPE_SCOPE_SYSTEM)) {

					continue;
				}

				formVariationKeys.add(infoItemFormVariation.getKey());
			}

			formVariationKeysMap.put(
				FileEntry.class.getName(), formVariationKeys);
		}

		for (ObjectDefinition objectDefinition :
				_objectDefinitionLocalService.getObjectDefinitions(
					companyId, true, WorkflowConstants.STATUS_APPROVED)) {

			if (!objectDefinition.isCMS() ||
				ListUtil.isEmpty(
					_objectFieldLocalService.getObjectFieldsByBusinessType(
						objectDefinition.getObjectDefinitionId(),
						ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT))) {

				continue;
			}

			formVariationKeysMap.put(
				objectDefinition.getClassName(),
				Collections.singleton(StringPool.BLANK));
		}

		return formVariationKeysMap;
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

	private void _putFieldJSONObjects(
		Map<String, JSONObject> fieldJSONObjects,
		Map<String, Map<String, JSONObject>> fieldSetFieldJSONObjects,
		Map<String, String> fieldSetLabels, JSONArray mappingFieldsJSONArray) {

		for (int i = 0; i < mappingFieldsJSONArray.length(); i++) {
			JSONObject jsonObject = mappingFieldsJSONArray.getJSONObject(i);

			if (!jsonObject.has("fields")) {
				_putTextFieldJSONObject(fieldJSONObjects, jsonObject);

				continue;
			}

			String name = jsonObject.getString("name");

			fieldSetLabels.putIfAbsent(name, jsonObject.getString("label"));

			Map<String, JSONObject> jsonObjects =
				fieldSetFieldJSONObjects.computeIfAbsent(
					name, fieldSetName -> new LinkedHashMap<>());

			JSONArray fieldsJSONArray = jsonObject.getJSONArray("fields");

			for (int j = 0; j < fieldsJSONArray.length(); j++) {
				_putTextFieldJSONObject(
					jsonObjects, fieldsJSONArray.getJSONObject(j));
			}
		}
	}

	private void _putTextFieldJSONObject(
		Map<String, JSONObject> fieldJSONObjects, JSONObject jsonObject) {

		if (Objects.equals(jsonObject.getString("type"), "text")) {
			fieldJSONObjects.putIfAbsent(
				jsonObject.getString("key"), jsonObject);
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		GetImageDescriptionFieldsMVCResourceCommand.class);

	@Reference
	private DLFileEntryLocalService _dlFileEntryLocalService;

	@Reference
	private DLFileEntryTypeLocalService _dlFileEntryTypeLocalService;

	@Reference
	private FragmentEntryProcessorHelper _fragmentEntryProcessorHelper;

	@Reference
	private InfoItemServiceRegistry _infoItemServiceRegistry;

	@Reference
	private InfoSearchClassMapperRegistry _infoSearchClassMapperRegistry;

	@Reference
	private JSONFactory _jsonFactory;

	@Reference
	private Language _language;

	@Reference
	private LayoutListRetrieverRegistry _layoutListRetrieverRegistry;

	@Reference
	private ListObjectReferenceFactoryRegistry
		_listObjectReferenceFactoryRegistry;

	@Reference
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Reference
	private ObjectFieldLocalService _objectFieldLocalService;

}