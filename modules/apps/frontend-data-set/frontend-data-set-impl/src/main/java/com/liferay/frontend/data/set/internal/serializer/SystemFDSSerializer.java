/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.frontend.data.set.internal.serializer;

import com.liferay.frontend.data.set.SystemFDSEntry;
import com.liferay.frontend.data.set.SystemFDSEntryRegistry;
import com.liferay.frontend.data.set.action.FDSBulkActions;
import com.liferay.frontend.data.set.action.FDSCreationMenu;
import com.liferay.frontend.data.set.action.FDSCreationMenuRegistry;
import com.liferay.frontend.data.set.action.FDSItemsActions;
import com.liferay.frontend.data.set.action.FDSItemsActionsRegistry;
import com.liferay.frontend.data.set.filter.BaseSelectionFDSFilter;
import com.liferay.frontend.data.set.filter.FDSFilter;
import com.liferay.frontend.data.set.filter.FDSFilterContextContributor;
import com.liferay.frontend.data.set.filter.FDSFilterRegistry;
import com.liferay.frontend.data.set.filter.GroupedFDSFilters;
import com.liferay.frontend.data.set.internal.url.FDSAPIURLBuilder;
import com.liferay.frontend.data.set.model.FDSActionDropdownItem;
import com.liferay.frontend.data.set.model.FDSSortItem;
import com.liferay.frontend.data.set.serializer.FDSSerializer;
import com.liferay.frontend.data.set.sort.FDSSorts;
import com.liferay.frontend.data.set.sort.FDSSortsRegistry;
import com.liferay.frontend.data.set.url.FDSAPIURLResolverRegistry;
import com.liferay.frontend.data.set.url.FDSAPIURLUtil;
import com.liferay.frontend.data.set.view.FDSView;
import com.liferay.frontend.data.set.view.FDSViewContextContributor;
import com.liferay.frontend.data.set.view.FDSViewRegistry;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.CreationMenu;
import com.liferay.object.entry.util.ObjectEntryThreadLocal;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.rest.dto.v1_0.ObjectEntry;
import com.liferay.object.rest.manager.v1_0.DefaultObjectEntryManagerProvider;
import com.liferay.object.rest.manager.v1_0.ObjectEntryManager;
import com.liferay.object.rest.manager.v1_0.ObjectEntryManagerRegistry;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.osgi.service.tracker.collections.ActivationScope;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMapFactory;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserGroup;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.UserGroupLocalService;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.ResourceBundleUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.vulcan.dto.converter.DefaultDTOConverterContext;
import com.liferay.portal.vulcan.pagination.Page;
import com.liferay.sharing.model.SharingEntry;
import com.liferay.sharing.service.SharingEntryLocalService;

import jakarta.servlet.http.HttpServletRequest;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.Set;

import org.osgi.framework.BundleContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Daniel Sanz
 */
@Component(service = FDSSerializer.class)
public class SystemFDSSerializer implements FDSSerializer {

	@Override
	public String serializeAPIURL(
		String fdsName, HttpServletRequest httpServletRequest,
		boolean interpolate, JSONObject tokenResolutionsJSONObject) {

		SystemFDSEntry systemFDSEntry =
			systemFDSEntryRegistry.getSystemFDSEntry(fdsName);

		if (systemFDSEntry == null) {
			return null;
		}

		return _createFDSAPIURLBuilder(
			httpServletRequest, systemFDSEntry.getRESTApplication(),
			systemFDSEntry.getRESTEndpoint(), systemFDSEntry.getRESTSchema()
		).setTokenResolutions(
			tokenResolutionsJSONObject
		).build(
			interpolate
		);
	}

	@Override
	public String serializeAdditionalAPIURLParameters(
		String fdsName, HttpServletRequest httpServletRequest,
		boolean interpolate, JSONObject tokenResolutionsJSONObject) {

		SystemFDSEntry systemFDSEntry =
			systemFDSEntryRegistry.getSystemFDSEntry(fdsName);

		if (systemFDSEntry == null) {
			return null;
		}

		return _createFDSAPIURLBuilder(
			httpServletRequest, systemFDSEntry.getRESTApplication(),
			systemFDSEntry.getRESTEndpoint(), systemFDSEntry.getRESTSchema()
		).addQueryString(
			systemFDSEntry.getAdditionalAPIURLParameters(httpServletRequest)
		).setTokenResolutions(
			tokenResolutionsJSONObject
		).buildQueryString(
			interpolate
		);
	}

	@Override
	public List<FDSActionDropdownItem> serializeBulkActions(
		String fdsName, HttpServletRequest httpServletRequest) {

		FDSBulkActions fdsBulkActions =
			_fdsBulkActionsServiceTrackerMap.getService(fdsName);

		if (fdsBulkActions == null) {
			return Collections.emptyList();
		}

		return fdsBulkActions.getFDSActionDropdownItems(httpServletRequest);
	}

	@Override
	public CreationMenu serializeCreationMenu(
		String fdsName, HttpServletRequest httpServletRequest) {

		FDSCreationMenu fdsCreationMenu =
			fdsCreationMenuRegistry.getFDSCreationMenu(fdsName);

		if (fdsCreationMenu == null) {
			return new CreationMenu();
		}

		return fdsCreationMenu.getCreationMenu(httpServletRequest);
	}

	@Override
	public JSONArray serializeFilters(
		List<FDSFilter> fdsFilters, String fdsName,
		HttpServletRequest httpServletRequest) {

		JSONArray jsonArray = JSONUtil.putAll();

		_serializeFilters(fdsFilters, httpServletRequest, jsonArray, null);
		_serializeFilters(
			fdsFilterRegistry.getFDSFilters(fdsName), httpServletRequest,
			jsonArray, null);

		return jsonArray;
	}

	@Override
	public JSONArray serializeFilters(
		String fdsName, HttpServletRequest httpServletRequest) {

		return serializeFilters(fdsName, httpServletRequest, null);
	}

	@Override
	public JSONArray serializeFilters(
		String fdsName, HttpServletRequest httpServletRequest,
		JSONObject selectionFilterTokenResolutionsJSONObject) {

		JSONArray jsonArray = JSONUtil.putAll();

		_serializeFilters(
			fdsFilterRegistry.getFDSFilters(fdsName), httpServletRequest,
			jsonArray, selectionFilterTokenResolutionsJSONObject);

		return jsonArray;
	}

	@Override
	public JSONArray serializeGroupedFilters(
		String fdsName, HttpServletRequest httpServletRequest) {

		JSONArray jsonArray = JSONUtil.putAll();

		GroupedFDSFilters groupedFDSFilters =
			_groupedFDSFiltersServiceTrackerMap.getService(fdsName);

		if (groupedFDSFilters == null) {
			return jsonArray;
		}

		JSONArray groupedFDSFiltersJSONArray =
			groupedFDSFilters.getGroupedFDSFiltersJSONArray(httpServletRequest);

		for (int i = 0; i < groupedFDSFiltersJSONArray.length(); i++) {
			JSONObject jsonObject = groupedFDSFiltersJSONArray.getJSONObject(i);

			for (String key : jsonObject.keySet()) {
				if (Validator.isBlank(key)) {
					continue;
				}

				jsonArray.put(
					JSONUtil.put(
						"filters", jsonObject.getJSONArray(key)
					).put(
						"label", key
					));
			}
		}

		return jsonArray;
	}

	@Override
	public boolean serializeHideManagementBarInEmptyState(
		String fdsName, HttpServletRequest httpServletRequest) {

		SystemFDSEntry systemFDSEntry =
			systemFDSEntryRegistry.getSystemFDSEntry(fdsName);

		if (systemFDSEntry == null) {
			return _systemFDSEntry.getHideManagementBarInEmptyState();
		}

		return systemFDSEntry.getHideManagementBarInEmptyState();
	}

	@Override
	public List<FDSActionDropdownItem> serializeItemsActions(
		String fdsName, HttpServletRequest httpServletRequest) {

		FDSItemsActions fdsItemsActions =
			fdsItemsActionsRegistry.getFDSItemsActions(fdsName);

		if (fdsItemsActions == null) {
			return Collections.emptyList();
		}

		return fdsItemsActions.getFDSActionDropdownItems(httpServletRequest);
	}

	@Override
	public JSONObject serializePagination(
		String fdsName, HttpServletRequest httpServletRequest) {

		SystemFDSEntry systemFDSEntry =
			systemFDSEntryRegistry.getSystemFDSEntry(fdsName);

		if (systemFDSEntry == null) {
			return null;
		}

		return JSONUtil.put(
			"deltas",
			() -> {
				int[] listOfItemsPerPage =
					systemFDSEntry.getListOfItemsPerPage();

				if (ArrayUtil.isEmpty(listOfItemsPerPage)) {
					listOfItemsPerPage =
						_systemFDSEntry.getListOfItemsPerPage();
				}

				return JSONUtil.toJSONArray(
					ListUtil.fromArray(listOfItemsPerPage),
					itemsPerPage -> {
						if (itemsPerPage > 0) {
							return JSONUtil.put("label", itemsPerPage);
						}

						return null;
					});
			}
		).put(
			"initialDelta",
			() -> {
				if (systemFDSEntry.getDefaultItemsPerPage() > 0) {
					return systemFDSEntry.getDefaultItemsPerPage();
				}

				return _systemFDSEntry.getDefaultItemsPerPage();
			}
		);
	}

	@Override
	public String serializePropsTransformer(
		String fdsName, HttpServletRequest httpServletRequest) {

		SystemFDSEntry systemFDSEntry =
			systemFDSEntryRegistry.getSystemFDSEntry(fdsName);

		if (systemFDSEntry == null) {
			return null;
		}

		return systemFDSEntry.getPropsTransformer();
	}

	@Override
	public boolean serializeSearchAsYouType(
		String fdsName, HttpServletRequest httpServletRequest) {

		SystemFDSEntry systemFDSEntry =
			systemFDSEntryRegistry.getSystemFDSEntry(fdsName);

		if (systemFDSEntry == null) {
			return _systemFDSEntry.getSearchAsYouType();
		}

		return systemFDSEntry.getSearchAsYouType();
	}

	@Override
	public boolean serializeSearchSuggestionsEnabled(
		String fdsName, HttpServletRequest httpServletRequest) {

		SystemFDSEntry systemFDSEntry =
			systemFDSEntryRegistry.getSystemFDSEntry(fdsName);

		if (systemFDSEntry == null) {
			return _systemFDSEntry.getSearchSuggestionsEnabled();
		}

		return systemFDSEntry.getSearchSuggestionsEnabled();
	}

	@Override
	public Map<String, String> serializeSelectionFilterAPIURLs(
		String fdsName, HttpServletRequest httpServletRequest,
		boolean interpolate,
		JSONObject selectionFilterTokenResolutionsJSONObject) {

		Map<String, String> selectionFilterAPIURLs = new LinkedHashMap<>();

		for (FDSFilter fdsFilter : fdsFilterRegistry.getFDSFilters(fdsName)) {
			String selectionFilterAPIURL = _getSelectionFilterAPIURL(
				fdsFilter, httpServletRequest, interpolate,
				selectionFilterTokenResolutionsJSONObject);

			if (Validator.isNull(selectionFilterAPIURL)) {
				continue;
			}

			selectionFilterAPIURLs.put(
				fdsFilter.getId(), selectionFilterAPIURL);
		}

		return selectionFilterAPIURLs;
	}

	@Override
	public boolean serializeShowColumnsVisibility(
		String fdsName, HttpServletRequest httpServletRequest) {

		SystemFDSEntry systemFDSEntry =
			systemFDSEntryRegistry.getSystemFDSEntry(fdsName);

		if (systemFDSEntry == null) {
			return _systemFDSEntry.getShowColumnsVisibility();
		}

		return systemFDSEntry.getShowColumnsVisibility();
	}

	@Override
	public boolean serializeShowPagination(
		String fdsName, HttpServletRequest httpServletRequest) {

		SystemFDSEntry systemFDSEntry =
			systemFDSEntryRegistry.getSystemFDSEntry(fdsName);

		if (systemFDSEntry == null) {
			return _systemFDSEntry.getShowPagination();
		}

		return systemFDSEntry.getShowPagination();
	}

	@Override
	public boolean serializeShowSearch(
		String fdsName, HttpServletRequest httpServletRequest) {

		SystemFDSEntry systemFDSEntry =
			systemFDSEntryRegistry.getSystemFDSEntry(fdsName);

		if (systemFDSEntry == null) {
			return _systemFDSEntry.getShowSearch();
		}

		return systemFDSEntry.getShowSearch();
	}

	@Override
	public JSONArray serializeSnapshots(
		String fdsName, HttpServletRequest httpServletRequest) {

		try {
			ObjectEntryThreadLocal.setSkipObjectEntryResourcePermission(true);

			List<ObjectEntry> ownedObjectEntries = new ArrayList<>();
			List<ObjectEntry> sharedObjectEntries = new ArrayList<>();

			long companyId = portal.getCompanyId(httpServletRequest);

			ObjectDefinition objectDefinition =
				_objectDefinitionLocalService.
					fetchObjectDefinitionByExternalReferenceCode(
						"L_DATA_SET_SNAPSHOT", companyId);

			ObjectEntryManager objectEntryManager =
				DefaultObjectEntryManagerProvider.provide(
					_objectEntryManagerRegistry.getObjectEntryManager(
						objectDefinition.getCompanyId(),
						objectDefinition.getStorageType()));

			long userId = portal.getUserId(httpServletRequest);

			Set<Long> sharingEntriesClassPKs = _getSharingEntriesClassPKs(
				classNameLocalService.getClassNameId(
					objectDefinition.getClassName()),
				userId);

			Page<ObjectEntry> page = objectEntryManager.getObjectEntries(
				companyId, objectDefinition, null, null,
				new DefaultDTOConverterContext(
					false, null, null, null, null,
					LocaleUtil.getMostRelevantLocale(), null, null),
				_getFilterString(fdsName, sharingEntriesClassPKs, userId), null,
				null, null);

			for (ObjectEntry objectEntry : page.getItems()) {
				if (sharingEntriesClassPKs.contains(objectEntry.getId())) {
					sharedObjectEntries.add(objectEntry);
				}
				else {
					ownedObjectEntries.add(objectEntry);
				}
			}

			JSONArray jsonArray = JSONUtil.putAll(
				JSONUtil.put(
					"headerVisible", false
				).put(
					"items", _toJSONArray(ownedObjectEntries)
				).put(
					"label",
					language.get(portal.getLocale(httpServletRequest), "owned")
				));

			if (!sharedObjectEntries.isEmpty()) {
				jsonArray.put(
					JSONUtil.put(
						"headerVisible", true
					).put(
						"items", _toJSONArray(sharedObjectEntries)
					).put(
						"label",
						language.get(
							portal.getLocale(httpServletRequest),
							"shared-with-me")
					));
			}

			return jsonArray;
		}
		catch (Exception exception) {
			if (_log.isWarnEnabled()) {
				_log.warn("Unable to serialize snapshots", exception);
			}

			return JSONUtil.putAll();
		}
		finally {
			ObjectEntryThreadLocal.setSkipObjectEntryResourcePermission(false);
		}
	}

	@Override
	public boolean serializeSnapshotsEnabled(
		String fdsName, HttpServletRequest httpServletRequest) {

		SystemFDSEntry systemFDSEntry =
			systemFDSEntryRegistry.getSystemFDSEntry(fdsName);

		if (systemFDSEntry == null) {
			return false;
		}

		return systemFDSEntry.getSnapshotsEnabled();
	}

	@Override
	public List<FDSSortItem> serializeSorts(
		String fdsName, HttpServletRequest httpServletRequest) {

		FDSSorts fdsSorts = fdsSortsRegistry.getFDSSorts(fdsName);

		if (fdsSorts == null) {
			return Collections.emptyList();
		}

		return fdsSorts.getFDSSortItems(httpServletRequest);
	}

	@Override
	public JSONObject serializeUserConfiguration(
		String fdsName, HttpServletRequest httpServletRequest) {

		try {
			ObjectDefinition objectDefinition =
				_objectDefinitionLocalService.
					fetchObjectDefinitionByExternalReferenceCode(
						"L_DATA_SET_USER_CONFIGURATION",
						portal.getCompanyId(httpServletRequest));

			if (objectDefinition == null) {
				return null;
			}

			User user = portal.getUser(httpServletRequest);

			if (user == null) {
				return null;
			}

			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
				objectEntryLocalService.fetchObjectEntry(
					user.getExternalReferenceCode() + StringPool.UNDERLINE +
						fdsName,
					0, objectDefinition.getObjectDefinitionId());

			if (serviceBuilderObjectEntry == null) {
				return null;
			}

			Map<String, Serializable> values =
				serviceBuilderObjectEntry.getValues();

			String configurationJSON = GetterUtil.getString(
				values.get("configuration"));

			if (Validator.isNull(configurationJSON)) {
				return null;
			}

			return jsonFactory.createJSONObject(configurationJSON);
		}
		catch (Exception exception) {
			if (_log.isWarnEnabled()) {
				_log.warn("Unable to serialize user configuration", exception);
			}

			return null;
		}
	}

	@Override
	public JSONArray serializeViews(
		String fdsName, HttpServletRequest httpServletRequest) {

		JSONArray jsonArray = JSONUtil.putAll();

		for (FDSView fdsView : fdsViewRegistry.getFDSViews(fdsName)) {
			JSONObject jsonObject = JSONUtil.put(
				"contentRenderer", fdsView.getContentRenderer()
			).put(
				"contentRendererModuleURL",
				fdsView.getContentRendererModuleURL()
			).put(
				"default", fdsView.isDefault(fdsName)
			).put(
				"label",
				LanguageUtil.get(
					ResourceBundleUtil.getBundle(
						"content.Language",
						PortalUtil.getLocale(httpServletRequest), getClass()),
					fdsView.getLabel())
			).put(
				"name", fdsView.getName()
			).put(
				"thumbnail", fdsView.getThumbnail()
			);

			List<FDSViewContextContributor> fdsViewContextContributors =
				_fdsViewContextContributorsServiceTrackerMap.getService(
					fdsView.getContentRenderer());

			if (fdsViewContextContributors != null) {
				for (FDSViewContextContributor fdsViewContextContributor :
						fdsViewContextContributors) {

					Map<String, Object> fdsViewContext =
						fdsViewContextContributor.getFDSViewContext(
							fdsView, PortalUtil.getLocale(httpServletRequest));

					if (fdsViewContext == null) {
						continue;
					}

					for (Map.Entry<String, Object> entry :
							fdsViewContext.entrySet()) {

						jsonObject.put(entry.getKey(), entry.getValue());
					}
				}
			}

			jsonArray.put(jsonObject);
		}

		return jsonArray;
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_fdsBulkActionsServiceTrackerMap = _activationScope.add(
			ServiceTrackerMapFactory.openSingleValueMap(
				bundleContext, FDSBulkActions.class, "frontend.data.set.name"));
		_fdsFilterContextContributorsServiceTrackerMap = _activationScope.add(
			ServiceTrackerMapFactory.openMultiValueMap(
				bundleContext, FDSFilterContextContributor.class,
				"frontend.data.set.filter.type"));
		_fdsViewContextContributorsServiceTrackerMap = _activationScope.add(
			ServiceTrackerMapFactory.openMultiValueMap(
				bundleContext, FDSViewContextContributor.class,
				"frontend.data.set.view.name"));
		_groupedFDSFiltersServiceTrackerMap = _activationScope.add(
			ServiceTrackerMapFactory.openSingleValueMap(
				bundleContext, GroupedFDSFilters.class,
				"frontend.data.set.name"));
	}

	@Deactivate
	protected void deactivate() {
		_activationScope.close();
	}

	@Reference
	protected ClassNameLocalService classNameLocalService;

	@Reference
	protected FDSAPIURLResolverRegistry fdsAPIURLResolverRegistry;

	@Reference
	protected FDSCreationMenuRegistry fdsCreationMenuRegistry;

	@Reference
	protected FDSFilterRegistry fdsFilterRegistry;

	@Reference
	protected FDSItemsActionsRegistry fdsItemsActionsRegistry;

	@Reference
	protected FDSSortsRegistry fdsSortsRegistry;

	@Reference
	protected FDSViewRegistry fdsViewRegistry;

	@Reference
	protected JSONFactory jsonFactory;

	@Reference
	protected Language language;

	@Reference
	protected ObjectEntryLocalService objectEntryLocalService;

	@Reference
	protected Portal portal;

	@Reference
	protected SharingEntryLocalService sharingEntryLocalService;

	@Reference
	protected SystemFDSEntryRegistry systemFDSEntryRegistry;

	@Reference
	protected UserGroupLocalService userGroupLocalService;

	private FDSAPIURLBuilder _createFDSAPIURLBuilder(
		HttpServletRequest httpServletRequest, String restApplication,
		String restEndpoint, String restSchema) {

		return new FDSAPIURLBuilder(
			fdsAPIURLResolverRegistry, httpServletRequest, restApplication,
			restEndpoint, restSchema);
	}

	private String _getFilterString(
		String fdsName, Set<Long> sharingEntriesClassPKs, long userId) {

		StringBundler sb = new StringBundler(8);

		sb.append("(fdsName eq '");
		sb.append(fdsName);
		sb.append("' and (creatorId eq ");
		sb.append(userId);

		if (!sharingEntriesClassPKs.isEmpty()) {
			sb.append(" or id in ('");
			sb.append(StringUtil.merge(sharingEntriesClassPKs, "','"));
			sb.append("')");
		}

		sb.append("))");

		return sb.toString();
	}

	private String _getSelectionFilterAPIURL(
		FDSFilter fdsFilter, HttpServletRequest httpServletRequest,
		boolean interpolate,
		JSONObject selectionFilterTokenResolutionsJSONObject) {

		if (!fdsFilter.isEnabled() ||
			!(fdsFilter instanceof BaseSelectionFDSFilter)) {

			return null;
		}

		BaseSelectionFDSFilter baseSelectionFDSFilter =
			(BaseSelectionFDSFilter)fdsFilter;

		if (!baseSelectionFDSFilter.isAutocompleteEnabled()) {
			return null;
		}

		String apiURL = baseSelectionFDSFilter.getAPIURL();

		if (Validator.isNull(apiURL)) {
			return null;
		}

		JSONObject tokenResolutionsJSONObject = null;

		if (selectionFilterTokenResolutionsJSONObject != null) {
			tokenResolutionsJSONObject =
				selectionFilterTokenResolutionsJSONObject.getJSONObject(
					fdsFilter.getId());
		}

		return new FDSAPIURLBuilder(
			apiURL, fdsAPIURLResolverRegistry, httpServletRequest
		).setTokenResolutions(
			tokenResolutionsJSONObject
		).build(
			interpolate
		);
	}

	private Set<Long> _getSharingEntriesClassPKs(
		long classNameId, long userId) {

		Set<Long> sharingEntriesClassPKs = SetUtil.fromCollection(
			TransformUtil.transform(
				sharingEntryLocalService.getToUserSharingEntries(
					userId, classNameId),
				SharingEntry::getClassPK));

		for (UserGroup userGroup :
				userGroupLocalService.getUserUserGroups(userId)) {

			sharingEntriesClassPKs.addAll(
				TransformUtil.transform(
					sharingEntryLocalService.getToUserGroupSharingEntries(
						userGroup.getUserGroupId()),
					sharingEntry -> {
						if (sharingEntry.getClassNameId() != classNameId) {
							return null;
						}

						return sharingEntry.getClassPK();
					}));
		}

		return sharingEntriesClassPKs;
	}

	private void _serializeFilters(
		List<FDSFilter> fdsFilters, HttpServletRequest httpServletRequest,
		JSONArray jsonArray,
		JSONObject selectionFilterTokenResolutionsJSONObject) {

		Locale locale = PortalUtil.getLocale(httpServletRequest);

		ResourceBundle resourceBundle = ResourceBundleUtil.getBundle(
			"content.Language", locale, getClass());

		for (FDSFilter fdsFilter : fdsFilters) {
			if (!fdsFilter.isEnabled()) {
				continue;
			}

			String apiURL = _getSelectionFilterAPIURL(
				fdsFilter, httpServletRequest, true,
				selectionFilterTokenResolutionsJSONObject);

			if (FDSAPIURLUtil.hasTokens(apiURL)) {
				if (_log.isDebugEnabled()) {
					_log.debug(
						StringBundler.concat(
							"Skipping selection filter ", fdsFilter.getId(),
							" because \"apiURL\" has unresolved tokens: ",
							apiURL));
				}

				continue;
			}

			JSONObject jsonObject = JSONUtil.put(
				"entityFieldType", fdsFilter.getEntityFieldType()
			).put(
				"id", fdsFilter.getId()
			).put(
				"label", LanguageUtil.get(resourceBundle, fdsFilter.getLabel())
			).put(
				"preloadedData", fdsFilter.getPreloadedData()
			).put(
				"type", fdsFilter.getType()
			);

			List<FDSFilterContextContributor> fdsFilterContextContributors =
				_fdsFilterContextContributorsServiceTrackerMap.getService(
					fdsFilter.getType());

			if (fdsFilterContextContributors != null) {
				for (FDSFilterContextContributor fdsFilterContextContributor :
						fdsFilterContextContributors) {

					Map<String, Object> fdsFilterContext =
						fdsFilterContextContributor.getFDSFilterContext(
							fdsFilter, locale);

					if (fdsFilterContext == null) {
						continue;
					}

					for (Map.Entry<String, Object> entry :
							fdsFilterContext.entrySet()) {

						jsonObject.put(entry.getKey(), entry.getValue());
					}
				}
			}

			if (Validator.isNotNull(apiURL)) {
				jsonObject.put("apiURL", apiURL);
			}

			jsonArray.put(jsonObject);
		}
	}

	private JSONArray _toJSONArray(List<ObjectEntry> objectEntries)
		throws Exception {

		return JSONUtil.toJSONArray(
			objectEntries,
			(ObjectEntry objectEntry) -> {
				Map<String, Object> properties = objectEntry.getProperties();

				Object viewConfig = properties.get("viewConfig");

				if (Validator.isNull(viewConfig)) {
					return null;
				}

				return JSONUtil.put(
					"configuration", viewConfig
				).put(
					"erc", objectEntry.getExternalReferenceCode()
				).put(
					"id", objectEntry.getId()
				).put(
					"label", String.valueOf(properties.get("label"))
				);
			});
	}

	private static final Log _log = LogFactoryUtil.getLog(
		SystemFDSSerializer.class);

	private static final SystemFDSEntry _systemFDSEntry = new SystemFDSEntry() {

		public int getDefaultItemsPerPage() {
			return SystemFDSEntry.super.getDefaultItemsPerPage();
		}

		@Override
		public String getDescription() {
			return "";
		}

		public int[] getListOfItemsPerPage() {
			return SystemFDSEntry.super.getListOfItemsPerPage();
		}

		@Override
		public String getName() {
			return "";
		}

		@Override
		public String getRESTApplication() {
			return "";
		}

		@Override
		public String getRESTEndpoint() {
			return "";
		}

		@Override
		public String getRESTSchema() {
			return "";
		}

		@Override
		public String getTitle() {
			return "";
		}

	};

	private final ActivationScope _activationScope = new ActivationScope();
	private ServiceTrackerMap<String, FDSBulkActions>
		_fdsBulkActionsServiceTrackerMap;
	private ServiceTrackerMap<String, List<FDSFilterContextContributor>>
		_fdsFilterContextContributorsServiceTrackerMap;
	private ServiceTrackerMap<String, List<FDSViewContextContributor>>
		_fdsViewContextContributorsServiceTrackerMap;
	private ServiceTrackerMap<String, GroupedFDSFilters>
		_groupedFDSFiltersServiceTrackerMap;

	@Reference
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Reference
	private ObjectEntryManagerRegistry _objectEntryManagerRegistry;

}