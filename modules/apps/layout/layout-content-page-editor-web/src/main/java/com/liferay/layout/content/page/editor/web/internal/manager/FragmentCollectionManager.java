/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.manager;

import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.contributor.FragmentCollectionContributor;
import com.liferay.fragment.contributor.FragmentCollectionContributorRegistry;
import com.liferay.fragment.model.FragmentCollection;
import com.liferay.fragment.model.FragmentComposition;
import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.renderer.FragmentRenderer;
import com.liferay.fragment.renderer.FragmentRendererRegistry;
import com.liferay.fragment.service.FragmentCollectionService;
import com.liferay.fragment.service.FragmentCompositionLocalService;
import com.liferay.fragment.service.FragmentEntryLocalService;
import com.liferay.fragment.util.comparator.FragmentCollectionContributorNameComparator;
import com.liferay.info.item.InfoItemClassDetails;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.permission.provider.InfoPermissionProvider;
import com.liferay.layout.content.page.editor.constants.ContentPageEditorPortletKeys;
import com.liferay.layout.content.page.editor.web.internal.constants.ContentPageEditorConstants;
import com.liferay.layout.helper.DropZoneAllowedFragmentEntriesHelper;
import com.liferay.layout.page.template.info.item.capability.EditPageInfoItemCapability;
import com.liferay.layout.util.PortalPreferencesUtil;
import com.liferay.layout.util.structure.DropZoneLayoutStructureItem;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONException;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.portlet.PortalPreferences;
import com.liferay.portal.kernel.portlet.PortletPreferencesFactory;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;

import jakarta.servlet.http.HttpServletRequest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Lourdes Fernández Besada
 */
@Component(service = FragmentCollectionManager.class)
public class FragmentCollectionManager {

	public List<Map<String, Object>> getFragmentCollectionMapsList(
			long groupId, HttpServletRequest httpServletRequest,
			boolean includeEmpty, boolean includeSystem,
			DropZoneLayoutStructureItem masterDropZoneLayoutStructureItem,
			ThemeDisplay themeDisplay)
		throws PortalException {

		List<Map<String, Object>> allFragmentCollectionMapsList =
			new ArrayList<>();

		boolean hideInputFragments = _hideInputFragments(
			themeDisplay.getPermissionChecker());

		PortalPreferences portalPreferences =
			_portletPreferencesFactory.getPortalPreferences(httpServletRequest);

		Set<String> highlightedFragmentEntryKeys = SetUtil.fromArray(
			portalPreferences.getValues(
				ContentPageEditorPortletKeys.CONTENT_PAGE_EDITOR_PORTLET,
				"highlightedFragmentEntryKeys", new String[0]));

		if (includeSystem) {
			allFragmentCollectionMapsList =
				_getSystemFragmentCollectionMapsList(
					hideInputFragments, highlightedFragmentEntryKeys,
					httpServletRequest, masterDropZoneLayoutStructureItem,
					themeDisplay);
		}

		List<FragmentCollection> fragmentCollections =
			_fragmentCollectionService.getFragmentCollections(
				getGroupIds(
					themeDisplay.getCompanyId(),
					themeDisplay.getCompanyGroupId(), groupId));

		Map<Long, Map<String, Object>> scopeMapsByGroupId = new HashMap<>();

		for (FragmentCollection fragmentCollection : fragmentCollections) {
			if (!includeSystem &&
				(fragmentCollection.getGroupId() !=
					themeDisplay.getScopeGroupId())) {

				continue;
			}

			List<Map<String, Object>> fragmentEntryMapsList =
				_getFragmentEntryMapsList(
					hideInputFragments,
					_fragmentEntryLocalService.getFragmentEntries(
						fragmentCollection.getGroupId(),
						fragmentCollection.getFragmentCollectionId(),
						WorkflowConstants.STATUS_APPROVED),
					highlightedFragmentEntryKeys,
					masterDropZoneLayoutStructureItem, themeDisplay);

			fragmentEntryMapsList.addAll(
				_getFragmentCompositionMapsList(
					_fragmentCompositionLocalService.getFragmentCompositions(
						fragmentCollection.getGroupId(),
						fragmentCollection.getFragmentCollectionId(),
						WorkflowConstants.STATUS_APPROVED),
					highlightedFragmentEntryKeys,
					masterDropZoneLayoutStructureItem, themeDisplay));

			if (!includeEmpty && ListUtil.isEmpty(fragmentEntryMapsList)) {
				continue;
			}

			allFragmentCollectionMapsList.add(
				HashMapBuilder.<String, Object>put(
					"fragmentCollectionId",
					fragmentCollection.getFragmentCollectionId()
				).put(
					"fragmentEntries", fragmentEntryMapsList
				).put(
					"name", fragmentCollection.getName()
				).put(
					"scope",
					_getScopeMap(
						themeDisplay.getCompanyGroupId(),
						fragmentCollection.getGroupId(),
						themeDisplay.getLocale(), scopeMapsByGroupId)
				).build());
		}

		List<String> sortedFragmentCollectionKeys =
			getSortedFragmentCollectionKeys(portalPreferences);

		if (!sortedFragmentCollectionKeys.isEmpty()) {
			Map<String, Map<String, Object>> fragmentCollectionMaps =
				new LinkedHashMap<>();

			for (Map<String, Object> fragmentCollectionMap :
					allFragmentCollectionMapsList) {

				fragmentCollectionMaps.put(
					String.valueOf(
						fragmentCollectionMap.get("fragmentCollectionId")),
					fragmentCollectionMap);
			}

			allFragmentCollectionMapsList =
				_getSortedFragmentCollectionMapsList(
					fragmentCollectionMaps, sortedFragmentCollectionKeys);
		}

		if (SetUtil.isNotEmpty(highlightedFragmentEntryKeys)) {
			List<Map<String, Object>> highlightedFragmentMaps =
				new ArrayList<>();

			for (Map<String, Object> fragmentCollectionMap :
					allFragmentCollectionMapsList) {

				List<Map<String, Object>> fragmentEntryMapsList =
					(List<Map<String, Object>>)
						fragmentCollectionMap.computeIfAbsent(
							"fragmentEntries", key -> new LinkedList<>());

				for (Map<String, Object> fragmentEntryMap :
						fragmentEntryMapsList) {

					if (!GetterUtil.getBoolean(
							fragmentEntryMap.get("highlighted"))) {

						continue;
					}

					highlightedFragmentMaps.add(fragmentEntryMap);
				}
			}

			if (!highlightedFragmentMaps.isEmpty()) {
				highlightedFragmentMaps.sort(
					Comparator.comparing(
						highlightedFragmentMap ->
							(String)highlightedFragmentMap.get("name")));

				allFragmentCollectionMapsList.add(
					0,
					HashMapBuilder.<String, Object>put(
						"fragmentCollectionId", "highlighted"
					).put(
						"fragmentEntries", highlightedFragmentMaps
					).put(
						"name",
						() -> _language.get(
							themeDisplay.getLocale(), "favorites")
					).build());
			}
		}

		return allFragmentCollectionMapsList;
	}

	public long[] getGroupIds(long companyId, long companyGroupId, long groupId)
		throws PortalException {

		long[] groupIds = {
			companyGroupId, groupId, GroupConstants.DEFAULT_PARENT_GROUP_ID
		};

		if (!FeatureFlagManagerUtil.isEnabled(companyId, "LPD-57283")) {
			return groupIds;
		}

		return ArrayUtil.append(
			groupIds,
			TransformUtil.transformToLongArray(
				_depotEntryLocalService.getGroupConnectedDepotEntries(
					groupId, DepotConstants.TYPE_DESIGN_LIBRARY,
					QueryUtil.ALL_POS, QueryUtil.ALL_POS),
				DepotEntry::getGroupId));
	}

	public Map<String, List<Map<String, Object>>> getLayoutElementMapsListMap(
		PermissionChecker permissionChecker) {

		Map<String, List<Map<String, Object>>> layoutElementMapsListMap =
			new HashMap<>(ContentPageEditorConstants.layoutElementMapsListMap);

		if (_hideInputFragments(permissionChecker)) {
			layoutElementMapsListMap.remove("INPUTS");
		}

		return layoutElementMapsListMap;
	}

	public List<String> getSortedFragmentCollectionKeys(
		PortalPreferences portalPreferences) {

		return PortalPreferencesUtil.getSortedPortalPreferencesValues(
			portalPreferences,
			ContentPageEditorPortletKeys.CONTENT_PAGE_EDITOR_PORTLET,
			"sortedFragmentCollectionKeys");
	}

	public void updateSortedFragmentCollectionKeys(
		PortalPreferences portalPreferences,
		String[] sortedFragmentCollectionKeys) {

		PortalPreferencesUtil.updateSortedPortalPreferencesValues(
			portalPreferences,
			ContentPageEditorPortletKeys.CONTENT_PAGE_EDITOR_PORTLET,
			"sortedFragmentCollectionKeys", sortedFragmentCollectionKeys);
	}

	private Map<String, Map<String, Object>> _getDynamicFragmentCollectionMaps(
		Map<String, Map<String, Object>> fragmentCollectionMaps,
		boolean hideInputFragments, Set<String> highlightedFragmentEntryKeys,
		HttpServletRequest httpServletRequest,
		DropZoneLayoutStructureItem masterDropZoneLayoutStructureItem,
		ThemeDisplay themeDisplay) {

		for (FragmentRenderer fragmentRenderer :
				_fragmentRendererRegistry.getFragmentRenderers()) {

			if (!fragmentRenderer.isSelectable(httpServletRequest) ||
				!_isAllowedFragmentEntryKey(
					themeDisplay.getCompanyId(), fragmentRenderer.getKey(),
					masterDropZoneLayoutStructureItem,
					themeDisplay.getScopeGroupId())) {

				continue;
			}

			if ((fragmentRenderer.getType() == FragmentConstants.TYPE_INPUT) &&
				hideInputFragments) {

				continue;
			}

			Map<String, Object> dynamicFragmentCollectionMap =
				fragmentCollectionMaps.computeIfAbsent(
					fragmentRenderer.getCollectionKey(),
					key -> HashMapBuilder.<String, Object>put(
						"fragmentCollectionId",
						fragmentRenderer.getCollectionKey()
					).put(
						"name",
						() -> _language.get(
							themeDisplay.getLocale(),
							"fragment.collection.label." +
								fragmentRenderer.getCollectionKey())
					).build());

			List<Map<String, Object>> fragmentEntryMapsList =
				(List<Map<String, Object>>)
					dynamicFragmentCollectionMap.computeIfAbsent(
						"fragmentEntries", key -> new LinkedList<>());

			fragmentEntryMapsList.add(
				HashMapBuilder.<String, Object>put(
					"fieldTypes",
					_getFieldTypesJSONArray(fragmentRenderer.getTypeOptions())
				).put(
					"fragmentEntryKey", fragmentRenderer.getKey()
				).put(
					"highlighted",
					highlightedFragmentEntryKeys.contains(
						fragmentRenderer.getKey())
				).put(
					"icon", fragmentRenderer.getIcon()
				).put(
					"imagePreviewURL",
					fragmentRenderer.getImagePreviewURL(httpServletRequest)
				).put(
					"name", fragmentRenderer.getLabel(themeDisplay.getLocale())
				).put(
					"type",
					FragmentConstants.getTypeLabel(fragmentRenderer.getType())
				).build());
		}

		return fragmentCollectionMaps;
	}

	private JSONArray _getFieldTypesJSONArray(String typeOptions) {
		try {
			JSONObject jsonObject = _jsonFactory.createJSONObject(typeOptions);

			JSONArray jsonArray = jsonObject.getJSONArray("fieldTypes");

			if (jsonArray != null) {
				return jsonArray;
			}
		}
		catch (JSONException jsonException) {
			_log.error(jsonException);
		}

		return _jsonFactory.createJSONArray();
	}

	private Map<String, Map<String, Object>>
		_getFragmentCollectionContributorMaps(
			boolean hideInputFragments,
			Set<String> highlightedFragmentEntryKeys,
			DropZoneLayoutStructureItem masterDropZoneLayoutStructureItem,
			ThemeDisplay themeDisplay) {

		Map<String, Map<String, Object>> fragmentCollectionContributorMaps =
			new LinkedHashMap<>();

		List<FragmentCollectionContributor> fragmentCollectionContributors =
			_fragmentCollectionContributorRegistry.
				getFragmentCollectionContributors();

		Collections.sort(
			fragmentCollectionContributors,
			new FragmentCollectionContributorNameComparator(
				themeDisplay.getLocale()));

		for (FragmentCollectionContributor fragmentCollectionContributor :
				fragmentCollectionContributors) {

			List<FragmentComposition> fragmentCompositions =
				fragmentCollectionContributor.getFragmentCompositions(
					themeDisplay.getLocale());
			List<FragmentEntry> fragmentEntries =
				fragmentCollectionContributor.getFragmentEntries(
					themeDisplay.getLocale());

			if (ListUtil.isEmpty(fragmentCompositions) &&
				ListUtil.isEmpty(fragmentEntries)) {

				continue;
			}

			List<Map<String, Object>> fragmentEntryMapsList =
				_getFragmentEntryMapsList(
					hideInputFragments, fragmentEntries,
					highlightedFragmentEntryKeys,
					masterDropZoneLayoutStructureItem, themeDisplay);

			fragmentEntryMapsList.addAll(
				_getFragmentCompositionMapsList(
					fragmentCompositions, highlightedFragmentEntryKeys,
					masterDropZoneLayoutStructureItem, themeDisplay));

			if (ListUtil.isEmpty(fragmentEntryMapsList)) {
				continue;
			}

			fragmentCollectionContributorMaps.put(
				fragmentCollectionContributor.getFragmentCollectionKey(),
				HashMapBuilder.<String, Object>put(
					"deprecated", fragmentCollectionContributor.isDeprecated()
				).put(
					"fragmentCollectionId",
					fragmentCollectionContributor.getFragmentCollectionKey()
				).put(
					"fragmentEntries", fragmentEntryMapsList
				).put(
					"name",
					fragmentCollectionContributor.getName(
						themeDisplay.getLocale())
				).build());
		}

		return fragmentCollectionContributorMaps;
	}

	private List<Map<String, Object>> _getFragmentCompositionMapsList(
		List<FragmentComposition> fragmentCompositions,
		Set<String> highlightedFragmentEntryKeys,
		DropZoneLayoutStructureItem masterDropZoneLayoutStructureItem,
		ThemeDisplay themeDisplay) {

		return TransformUtil.transform(
			fragmentCompositions,
			fragmentComposition -> {
				if (!_isAllowedFragmentEntryKey(
						themeDisplay.getCompanyId(),
						fragmentComposition.getFragmentCompositionKey(),
						masterDropZoneLayoutStructureItem,
						themeDisplay.getScopeGroupId())) {

					return null;
				}

				return HashMapBuilder.<String, Object>put(
					"fieldTypes", _jsonFactory.createJSONArray()
				).put(
					"fragmentEntryKey",
					fragmentComposition.getFragmentCompositionKey()
				).put(
					"groupId", fragmentComposition.getGroupId()
				).put(
					"highlighted",
					highlightedFragmentEntryKeys.contains(
						_getFragmentUniqueKey(
							fragmentComposition.getFragmentCompositionKey(),
							fragmentComposition.getGroupId()))
				).put(
					"icon", fragmentComposition.getIcon()
				).put(
					"imagePreviewURL",
					fragmentComposition.getImagePreviewURL(themeDisplay)
				).put(
					"name", fragmentComposition.getName()
				).put(
					"type", ContentPageEditorConstants.TYPE_COMPOSITION
				).build();
			});
	}

	private List<Map<String, Object>> _getFragmentEntryMapsList(
		boolean hideInputFragments, List<FragmentEntry> fragmentEntries,
		Set<String> highlightedFragmentEntryKeys,
		DropZoneLayoutStructureItem masterDropZoneLayoutStructureItem,
		ThemeDisplay themeDisplay) {

		return TransformUtil.transform(
			fragmentEntries,
			fragmentEntry -> {
				if (!_isAllowedFragmentEntryKey(
						themeDisplay.getCompanyId(),
						fragmentEntry.getFragmentEntryKey(),
						masterDropZoneLayoutStructureItem,
						themeDisplay.getScopeGroupId()) ||
					((fragmentEntry.isTypeInput() ||
					  Objects.equals(
						  fragmentEntry.getFragmentEntryKey(),
						  "INPUTS-stepper") ||
					  Objects.equals(
						  fragmentEntry.getFragmentEntryKey(),
						  "INPUTS-submit-button")) &&
					 hideInputFragments)) {

					return null;
				}

				return HashMapBuilder.<String, Object>put(
					"fieldTypes",
					_getFieldTypesJSONArray(fragmentEntry.getTypeOptions())
				).put(
					"fragmentEntryKey", fragmentEntry.getFragmentEntryKey()
				).put(
					"groupId", fragmentEntry.getGroupId()
				).put(
					"highlighted",
					highlightedFragmentEntryKeys.contains(
						_getFragmentUniqueKey(
							fragmentEntry.getFragmentEntryKey(),
							fragmentEntry.getGroupId()))
				).put(
					"icon", fragmentEntry.getIcon()
				).put(
					"imagePreviewURL",
					fragmentEntry.getImagePreviewURL(themeDisplay)
				).put(
					"name", fragmentEntry.getName()
				).put(
					"type",
					FragmentConstants.getTypeLabel(fragmentEntry.getType())
				).build();
			});
	}

	private String _getFragmentUniqueKey(
		String fragmentEntryKey, long groupId) {

		if (groupId <= 0) {
			return fragmentEntryKey;
		}

		Group group = _groupLocalService.fetchGroup(groupId);

		if (group == null) {
			return fragmentEntryKey;
		}

		return fragmentEntryKey + StringPool.POUND + group.getGroupKey();
	}

	private Map<String, Object> _getScopeMap(
			long companyGroupId, long groupId, Locale locale,
			Map<Long, Map<String, Object>> scopeMaps)
		throws PortalException {

		if ((groupId > 0) && !scopeMaps.containsKey(groupId)) {
			Group group = _groupLocalService.getGroup(groupId);

			scopeMaps.put(
				groupId,
				HashMapBuilder.<String, Object>put(
					"id", String.valueOf(groupId)
				).put(
					"label", group.getDescriptiveName(locale)
				).put(
					"type", _getScopeType(companyGroupId, group)
				).build());
		}

		return scopeMaps.get(groupId);
	}

	private String _getScopeType(long companyGroupId, Group group) {
		if (group.getGroupId() == companyGroupId) {
			return "global";
		}

		if (group.isDepot()) {
			return "design-library";
		}

		return "site";
	}

	private List<Map<String, Object>> _getSortedFragmentCollectionMapsList(
		Map<String, Map<String, Object>> fragmentCollectionMaps,
		List<String> sortedFragmentCollectionKeys) {

		List<Map<String, Object>> sortedFragmentCollectionMapsList =
			new LinkedList<>();

		for (String collectionKey : sortedFragmentCollectionKeys) {
			Map<String, Object> fragmentCollectionMap =
				fragmentCollectionMaps.remove(collectionKey);

			if (fragmentCollectionMap == null) {
				continue;
			}

			sortedFragmentCollectionMapsList.add(fragmentCollectionMap);
		}

		sortedFragmentCollectionMapsList.addAll(
			fragmentCollectionMaps.values());

		for (Map<String, Object> fragmentCollectionMap :
				sortedFragmentCollectionMapsList) {

			List<Map<String, Object>> fragmentEntries =
				(List<Map<String, Object>>)fragmentCollectionMap.get(
					"fragmentEntries");

			fragmentEntries.sort(
				(fragmentEntryMap1, fragmentEntryMap2) -> {
					String name1 = String.valueOf(
						fragmentEntryMap1.get("name"));
					String name2 = String.valueOf(
						fragmentEntryMap2.get("name"));

					return name1.compareTo(name2);
				});
		}

		return sortedFragmentCollectionMapsList;
	}

	private List<Map<String, Object>> _getSystemFragmentCollectionMapsList(
		boolean hideInputFragments, Set<String> highlightedFragmentEntryKeys,
		HttpServletRequest httpServletRequest,
		DropZoneLayoutStructureItem masterDropZoneLayoutStructureItem,
		ThemeDisplay themeDisplay) {

		Map<String, Map<String, Object>> fragmentCollectionMaps =
			_getFragmentCollectionContributorMaps(
				hideInputFragments, highlightedFragmentEntryKeys,
				masterDropZoneLayoutStructureItem, themeDisplay);

		fragmentCollectionMaps = _getDynamicFragmentCollectionMaps(
			fragmentCollectionMaps, hideInputFragments,
			highlightedFragmentEntryKeys, httpServletRequest,
			masterDropZoneLayoutStructureItem, themeDisplay);

		Map<String, List<Map<String, Object>>> layoutElementMapsListMap =
			getLayoutElementMapsListMap(themeDisplay.getPermissionChecker());

		for (Map.Entry<String, List<Map<String, Object>>> entry :
				layoutElementMapsListMap.entrySet()) {

			List<Map<String, Object>> layoutElementMapsList =
				new LinkedList<>();

			for (Map<String, Object> layoutElementMap : entry.getValue()) {
				String fragmentEntryKey = (String)layoutElementMap.get(
					"fragmentEntryKey");

				if (!_isAllowedFragmentEntryKey(
						themeDisplay.getCompanyId(), fragmentEntryKey,
						masterDropZoneLayoutStructureItem,
						themeDisplay.getScopeGroupId())) {

					continue;
				}

				layoutElementMapsList.add(
					HashMapBuilder.create(
						layoutElementMap
					).put(
						"highlighted",
						highlightedFragmentEntryKeys.contains(fragmentEntryKey)
					).put(
						"name",
						_language.get(
							themeDisplay.getLocale(),
							(String)layoutElementMap.get("languageKey"))
					).build());
			}

			if (layoutElementMapsList.isEmpty()) {
				continue;
			}

			String collectionKey = entry.getKey();

			Map<String, Object> fragmentCollectionMap =
				fragmentCollectionMaps.computeIfAbsent(
					collectionKey,
					key -> HashMapBuilder.<String, Object>put(
						"fragmentCollectionId", collectionKey
					).put(
						"name",
						_language.get(
							themeDisplay.getLocale(),
							"fragment.collection.label." +
								StringUtil.toLowerCase(collectionKey))
					).build());

			List<Map<String, Object>> fragmentEntryMapsList =
				(List<Map<String, Object>>)
					fragmentCollectionMap.computeIfAbsent(
						"fragmentEntries", key -> new LinkedList<>());

			fragmentEntryMapsList.addAll(0, layoutElementMapsList);
		}

		return _getSortedFragmentCollectionMapsList(
			fragmentCollectionMaps,
			ListUtil.fromArray(_SORTED_FRAGMENT_COLLECTION_KEYS));
	}

	private boolean _hideInputFragments(PermissionChecker permissionChecker) {
		for (InfoItemClassDetails infoItemClassDetails :
				_infoItemServiceRegistry.getInfoItemClassDetails(
					EditPageInfoItemCapability.KEY)) {

			InfoPermissionProvider infoPermissionProvider =
				_infoItemServiceRegistry.getFirstInfoItemService(
					InfoPermissionProvider.class,
					infoItemClassDetails.getClassName());

			if ((infoPermissionProvider == null) ||
				infoPermissionProvider.hasViewPermission(permissionChecker)) {

				return false;
			}
		}

		return true;
	}

	private boolean _isAllowedFragmentEntryKey(
		long companyId, String fragmentEntryKey,
		DropZoneLayoutStructureItem masterDropZoneLayoutStructureItem,
		long scopeGroupId) {

		return _dropZoneAllowedFragmentEntriesHelper.isAllowedFragmentEntryKey(
			companyId, masterDropZoneLayoutStructureItem, fragmentEntryKey,
			scopeGroupId);
	}

	private static final String[] _SORTED_FRAGMENT_COLLECTION_KEYS = {
		"layout-elements", "BASIC_COMPONENT", "INPUTS", "content-display"
	};

	private static final Log _log = LogFactoryUtil.getLog(
		FragmentCollectionManager.class);

	@Reference
	private DepotEntryLocalService _depotEntryLocalService;

	@Reference
	private DropZoneAllowedFragmentEntriesHelper
		_dropZoneAllowedFragmentEntriesHelper;

	@Reference
	private FragmentCollectionContributorRegistry
		_fragmentCollectionContributorRegistry;

	@Reference
	private FragmentCollectionService _fragmentCollectionService;

	@Reference
	private FragmentCompositionLocalService _fragmentCompositionLocalService;

	@Reference
	private FragmentEntryLocalService _fragmentEntryLocalService;

	@Reference
	private FragmentRendererRegistry _fragmentRendererRegistry;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private InfoItemServiceRegistry _infoItemServiceRegistry;

	@Reference
	private JSONFactory _jsonFactory;

	@Reference
	private Language _language;

	@Reference
	private PortletPreferencesFactory _portletPreferencesFactory;

}