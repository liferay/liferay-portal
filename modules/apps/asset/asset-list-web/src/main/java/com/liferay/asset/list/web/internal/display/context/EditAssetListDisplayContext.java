/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.list.web.internal.display.context;

import com.liferay.asset.kernel.AssetRendererFactoryRegistryUtil;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.model.AssetRendererFactory;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.model.ClassType;
import com.liferay.asset.kernel.model.ClassTypeField;
import com.liferay.asset.kernel.model.ClassTypeReader;
import com.liferay.asset.kernel.service.AssetCategoryLocalServiceUtil;
import com.liferay.asset.kernel.service.AssetTagLocalServiceUtil;
import com.liferay.asset.kernel.service.AssetVocabularyServiceUtil;
import com.liferay.asset.list.constants.AssetListPortletKeys;
import com.liferay.asset.list.model.AssetListEntry;
import com.liferay.asset.list.model.AssetListEntryAssetEntryRel;
import com.liferay.asset.list.model.AssetListEntryAudienceEntryRel;
import com.liferay.asset.list.model.AssetListEntrySegmentsEntryRel;
import com.liferay.asset.list.service.AssetListEntryAssetEntryRelLocalServiceUtil;
import com.liferay.asset.list.service.AssetListEntryAudienceEntryRelLocalServiceUtil;
import com.liferay.asset.list.service.AssetListEntryLocalServiceUtil;
import com.liferay.asset.list.service.AssetListEntrySegmentsEntryRelLocalServiceUtil;
import com.liferay.asset.list.util.comparator.ClassNameModelResourceComparator;
import com.liferay.asset.list.web.internal.constants.AssetListWebKeys;
import com.liferay.asset.list.web.internal.util.AssetListEntryAudienceEntryRelUtil;
import com.liferay.asset.list.web.internal.util.AssetListTypePropertiesUtil;
import com.liferay.asset.tags.item.selector.AssetTagsItemSelectorCriterion;
import com.liferay.asset.tags.item.selector.AssetTagsItemSelectorReturnType;
import com.liferay.asset.util.AssetRendererFactoryClassProviderUtil;
import com.liferay.asset.util.comparator.AssetRendererFactoryTypeNameComparator;
import com.liferay.audiences.constants.AudiencesPortletKeys;
import com.liferay.audiences.model.AudiencesEntry;
import com.liferay.audiences.service.AudiencesEntryLocalServiceUtil;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.util.SiteConnectedGroupGroupProviderUtil;
import com.liferay.dynamic.data.mapping.util.DDMIndexer;
import com.liferay.info.search.InfoSearchClassMapperRegistry;
import com.liferay.item.selector.ItemSelector;
import com.liferay.item.selector.ItemSelectorCriterion;
import com.liferay.item.selector.criteria.GroupItemSelectorReturnType;
import com.liferay.item.selector.criteria.group.criterion.GroupItemSelectorCriterion;
import com.liferay.learn.LearnMessageUtil;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.dao.search.SearchContainer;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.module.configuration.ConfigurationException;
import com.liferay.portal.kernel.portlet.LiferayPortletResponse;
import com.liferay.portal.kernel.portlet.LiferayPortletURL;
import com.liferay.portal.kernel.portlet.PortletURLFactoryUtil;
import com.liferay.portal.kernel.portlet.RequestBackedPortletURLFactoryUtil;
import com.liferay.portal.kernel.portlet.url.builder.PortletURLBuilder;
import com.liferay.portal.kernel.search.Field;
import com.liferay.portal.kernel.service.GroupLocalServiceUtil;
import com.liferay.portal.kernel.theme.PortletDisplay;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PropertiesParamUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.segments.configuration.provider.SegmentsConfigurationProvider;
import com.liferay.segments.constants.SegmentsEntryConstants;
import com.liferay.segments.constants.SegmentsPortletKeys;
import com.liferay.segments.item.selector.SegmentsEntryItemSelectorCriterion;
import com.liferay.segments.item.selector.SegmentsEntryItemSelectorReturnType;
import com.liferay.segments.model.SegmentsEntry;
import com.liferay.segments.service.SegmentsEntryLocalServiceUtil;
import com.liferay.segments.service.SegmentsEntryServiceUtil;
import com.liferay.staging.StagingGroupHelper;
import com.liferay.staging.StagingGroupHelperUtil;

import jakarta.portlet.PortletRequest;
import jakarta.portlet.PortletResponse;
import jakarta.portlet.PortletURL;

import jakarta.servlet.http.HttpServletRequest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * @author Pavel Savinov
 */
public class EditAssetListDisplayContext {

	public EditAssetListDisplayContext(
		InfoSearchClassMapperRegistry infoSearchClassMapperRegistry,
		ItemSelector itemSelector,
		ObjectDefinitionLocalService objectDefinitionLocalService,
		PortletRequest portletRequest, PortletResponse portletResponse,
		SegmentsConfigurationProvider segmentsConfigurationProvider,
		UnicodeProperties unicodeProperties) {

		_infoSearchClassMapperRegistry = infoSearchClassMapperRegistry;
		_itemSelector = itemSelector;
		_objectDefinitionLocalService = objectDefinitionLocalService;
		_portletRequest = portletRequest;
		_portletResponse = portletResponse;
		_segmentsConfigurationProvider = segmentsConfigurationProvider;
		_unicodeProperties = unicodeProperties;

		_httpServletRequest = PortalUtil.getHttpServletRequest(portletRequest);

		_themeDisplay = (ThemeDisplay)_httpServletRequest.getAttribute(
			WebKeys.THEME_DISPLAY);
	}

	public String encodeName(
		long ddmStructureId, String fieldReference, Locale locale) {

		DDMIndexer ddmIndexer = (DDMIndexer)_httpServletRequest.getAttribute(
			AssetListWebKeys.DDM_INDEXER);

		return ddmIndexer.encodeName(ddmStructureId, fieldReference, locale);
	}

	public JSONArray getAssetEntryTypesJSONArray() throws Exception {
		AssetListEntry assetListEntry = getAssetListEntry();

		UnicodeProperties unicodeProperties = UnicodePropertiesBuilder.create(
			true
		).fastLoad(
			_getTypeSettings()
		).build();

		long[] classNameIds = GetterUtil.getLongValues(
			StringUtil.split(
				unicodeProperties.getProperty("classNameIds", null)));

		if (classNameIds.length == 0) {
			classNameIds = _getDefaultClassNameIds();
		}

		Map<Long, JSONArray> groupIdsJSONArrays = new HashMap<>();

		return JSONUtil.toJSONArray(
			ArrayUtil.toArray(classNameIds),
			classNameId -> {
				AssetRendererFactory<?> assetRendererFactory =
					AssetRendererFactoryRegistryUtil.
						getAssetRendererFactoryByClassNameId(classNameId);

				if ((assetRendererFactory == null) ||
					!assetRendererFactory.isActive(
						_themeDisplay.getCompanyId()) ||
					!assetRendererFactory.isSelectable()) {

					return null;
				}

				if (!Objects.equals(
						assetListEntry.getAssetEntryType(),
						AssetEntry.class.getName()) &&
					!Objects.equals(
						assetListEntry.getAssetEntryType(),
						assetRendererFactory.getClassName())) {

					return null;
				}

				return JSONUtil.put(
					"classNameId", classNameId
				).put(
					"groupIds",
					_getGroupIdsJSONArray(
						_themeDisplay.getScopeGroupId(), groupIdsJSONArrays,
						assetRendererFactory.getPortletId())
				).put(
					"label",
					assetRendererFactory.getTypeName(_themeDisplay.getLocale())
				);
			});
	}

	public AssetListEntry getAssetListEntry() {
		if (_assetListEntry != null) {
			return _assetListEntry;
		}

		_assetListEntry = AssetListEntryLocalServiceUtil.fetchAssetListEntry(
			getAssetListEntryId());

		return _assetListEntry;
	}

	public long getAssetListEntryId() {
		if (_assetListEntryId != null) {
			return _assetListEntryId;
		}

		_assetListEntryId = ParamUtil.getLong(
			_httpServletRequest, "assetListEntryId");

		return _assetListEntryId;
	}

	public List<AssetListEntrySegmentsEntryRel>
		getAssetListEntrySegmentsEntryRels() {

		if (_assetListEntrySegmentsEntryRels != null) {
			return _assetListEntrySegmentsEntryRels;
		}

		_assetListEntrySegmentsEntryRels =
			AssetListEntrySegmentsEntryRelLocalServiceUtil.
				getAssetListEntrySegmentsEntryRels(
					getAssetListEntryId(), QueryUtil.ALL_POS,
					QueryUtil.ALL_POS);

		return _assetListEntrySegmentsEntryRels;
	}

	public int getAssetListEntryType() {
		if (_assetListEntryType != null) {
			return _assetListEntryType;
		}

		AssetListEntry assetListEntry = getAssetListEntry();

		int assetListEntryType = ParamUtil.getInteger(
			_httpServletRequest, "assetListEntryType");

		if (assetListEntry != null) {
			assetListEntryType = assetListEntry.getType();
		}

		_assetListEntryType = assetListEntryType;

		return _assetListEntryType;
	}

	public String getAudienceEntryERC() {
		if (_audienceEntryERC != null) {
			return _audienceEntryERC;
		}

		_audienceEntryERC =
			AssetListEntryAudienceEntryRelUtil.getAudienceEntryERC(
				_portletRequest);

		return _audienceEntryERC;
	}

	public Map<String, Object> getAudienceVariationsNavProps()
		throws PortalException {

		return HashMapBuilder.<String, Object>put(
			"addAssetListEntryAudienceEntryRelURL",
			() -> PortletURLBuilder.create(
				PortalUtil.getControlPanelPortletURL(
					_httpServletRequest, _themeDisplay.getScopeGroup(),
					AssetListPortletKeys.ASSET_LIST, 0, 0,
					PortletRequest.ACTION_PHASE)
			).setActionName(
				"/asset_list/add_asset_list_entry_audience_entry_rel"
			).setBackURL(
				getBackURL()
			).setParameter(
				"assetListEntryId", getAssetListEntryId()
			).buildString()
		).put(
			"assetListEntryId", getAssetListEntryId()
		).put(
			"assetListEntryValid", _isAssetListEntryValid()
		).put(
			"audiences",
			() -> AssetListEntryAudienceEntryRelUtil.getAudiences(
				getAssetListEntry())
		).put(
			"copyAssetListEntrySegmentsEntryRelURL",
			() -> PortletURLBuilder.create(
				PortalUtil.getControlPanelPortletURL(
					_httpServletRequest, _themeDisplay.getScopeGroup(),
					AssetListPortletKeys.ASSET_LIST, 0, 0,
					PortletRequest.ACTION_PHASE)
			).setActionName(
				"/asset_list/copy_asset_list_entry_segments_entry_rel"
			).setBackURL(
				getBackURL()
			).setParameter(
				"assetListEntryId", getAssetListEntryId()
			).buildString()
		).put(
			"createAudienceURL",
			() -> PortletURLBuilder.create(
				PortalUtil.getControlPanelPortletURL(
					_httpServletRequest, AudiencesPortletKeys.AUDIENCES,
					PortletRequest.RENDER_PHASE)
			).buildString()
		).put(
			"defaultVariation",
			() -> JSONUtil.put(
				"active", Validator.isNull(getAudienceEntryERC())
			).put(
				"editAssetListEntryURL",
				_getEditAssetListEntryAudienceEntryRelURL(StringPool.BLANK)
			).put(
				"id", "default"
			).put(
				"name",
				SegmentsEntryConstants.getDefaultSegmentsEntryName(
					_themeDisplay.getLocale())
			)
		).put(
			"deprecatedVariations", () -> _getDeprecatedVariations()
		).put(
			"getAvailableAudiencesURL", _getAvailableAudiencesURL()
		).put(
			"updateAssetListEntryAudienceEntryRelPrioritiesURL",
			() -> PortletURLBuilder.create(
				PortalUtil.getControlPanelPortletURL(
					_httpServletRequest, _themeDisplay.getScopeGroup(),
					AssetListPortletKeys.ASSET_LIST, 0, 0,
					PortletRequest.ACTION_PHASE)
			).setActionName(
				"/asset_list" +
					"/update_asset_list_entry_audience_entry_rel_priorities"
			).buildString()
		).put(
			"variations",
			_getAssetListEntryAudienceEntryRelJSONArray(
				_getAssetListEntryAudienceEntryRels())
		).build();
	}

	public List<Long> getAvailableClassNameIds() {
		if (_availableClassNameIds != null) {
			return _availableClassNameIds;
		}

		List<Long> availableClassNameIds = ListUtil.fromArray(
			AssetRendererFactoryRegistryUtil.getIndexableClassNameIds(
				_themeDisplay.getCompanyId(), true));

		availableClassNameIds = ListUtil.sort(
			availableClassNameIds,
			new ClassNameModelResourceComparator(
				true, _themeDisplay.getLocale()));

		_availableClassNameIds = availableClassNameIds;

		return _availableClassNameIds;
	}

	public Set<Group> getAvailableGroups() throws PortalException {
		Set<Group> availableGroups = new HashSet<>();

		Company company = _themeDisplay.getCompany();

		availableGroups.add(company.getGroup());

		availableGroups.add(_themeDisplay.getScopeGroup());

		return availableGroups;
	}

	public List<SegmentsEntry> getAvailableSegmentsEntries() {
		if (_availableSegmentsEntries != null) {
			return _availableSegmentsEntries;
		}

		StagingGroupHelper stagingGroupHelper =
			StagingGroupHelperUtil.getStagingGroupHelper();

		Group group = _themeDisplay.getScopeGroup();

		if (!stagingGroupHelper.isStagedPortlet(
				_themeDisplay.getScopeGroupId(),
				SegmentsPortletKeys.SEGMENTS)) {

			group = stagingGroupHelper.getStagedPortletGroup(
				_themeDisplay.getScopeGroup(), SegmentsPortletKeys.SEGMENTS);
		}

		_availableSegmentsEntries = ListUtil.filter(
			SegmentsEntryServiceUtil.getSegmentsEntries(
				group.getGroupId(),
				new String[] {
					SegmentsEntryConstants.SOURCE_ASAH_FARO_BACKEND,
					SegmentsEntryConstants.SOURCE_DEFAULT,
					SegmentsEntryConstants.SOURCE_REFERRED
				},
				new int[] {
					SegmentsEntryConstants.TYPE_BATCH,
					SegmentsEntryConstants.TYPE_DEFAULT
				},
				QueryUtil.ALL_POS, QueryUtil.ALL_POS, null),
			segmentsEntry -> !ArrayUtil.contains(
				getSelectedSegmentsEntryIds(),
				segmentsEntry.getSegmentsEntryId()));

		return _availableSegmentsEntries;
	}

	public String getBackURL() {
		if (Validator.isNotNull(_backURL)) {
			return _backURL;
		}

		String redirect = ParamUtil.getString(_httpServletRequest, "redirect");
		String backURL = ParamUtil.getString(_httpServletRequest, "backURL");

		if (Validator.isNotNull(backURL)) {
			_backURL = backURL;
		}
		else if (Validator.isNotNull(redirect)) {
			_backURL = redirect;
		}
		else {
			LiferayPortletResponse liferayPortletResponse =
				PortalUtil.getLiferayPortletResponse(_portletResponse);

			_backURL = String.valueOf(liferayPortletResponse.createRenderURL());
		}

		return _backURL;
	}

	public String getClassName(AssetRendererFactory<?> assetRendererFactory) {
		Class<? extends AssetRendererFactory<?>> clazz =
			AssetRendererFactoryClassProviderUtil.getClass(
				assetRendererFactory);

		String className = clazz.getName();

		return className.substring(
			className.lastIndexOf(StringPool.PERIOD) + 1);
	}

	public long[] getClassNameIds() {
		if (_classNameIds != null) {
			return _classNameIds;
		}

		List<Long> availableClassNameIds = getAvailableClassNameIds();

		_classNameIds = getClassNameIds(
			_unicodeProperties,
			ArrayUtil.toArray(availableClassNameIds.toArray(new Long[0])));

		return _classNameIds;
	}

	public long[] getClassNameIds(
		UnicodeProperties unicodeProperties, long[] availableClassNameIds) {

		boolean anyAssetType = GetterUtil.getBoolean(
			unicodeProperties.getProperty(
				"anyAssetType", Boolean.TRUE.toString()));
		String selectionStyle = unicodeProperties.getProperty(
			"selectionStyle", "dynamic");

		if (anyAssetType || selectionStyle.equals("manual")) {
			return availableClassNameIds;
		}

		long defaultClassNameId = GetterUtil.getLong(
			unicodeProperties.getProperty("anyAssetType", null));

		if (defaultClassNameId != 0) {
			if (ArrayUtil.contains(availableClassNameIds, defaultClassNameId)) {
				return new long[] {defaultClassNameId};
			}

			return new long[0];
		}

		long[] classNameIds = GetterUtil.getLongValues(
			StringUtil.split(
				unicodeProperties.getProperty(
					"classNameIds", StringPool.BLANK)));

		if (ArrayUtil.isNotEmpty(classNameIds)) {
			return classNameIds;
		}

		return availableClassNameIds;
	}

	public long[] getClassTypeIds() {
		if (_classTypeIds != null) {
			return _classTypeIds;
		}

		long[] classNameIds = getClassNameIds();

		if (ArrayUtil.isEmpty(classNameIds) || (classNameIds.length > 1)) {
			_classTypeIds = new long[0];

			return _classTypeIds;
		}

		AssetRendererFactory<?> assetRendererFactory =
			AssetRendererFactoryRegistryUtil.
				getAssetRendererFactoryByClassNameId(classNameIds[0]);

		if (assetRendererFactory == null) {
			_classTypeIds = new long[0];

			return _classTypeIds;
		}

		String className = getClassName(assetRendererFactory);

		long classTypeId = GetterUtil.getLong(
			_unicodeProperties.getProperty("anyClassType" + className));

		if (classTypeId > 0) {
			return new long[] {classTypeId};
		}

		_classTypeIds = GetterUtil.getLongValues(
			StringUtil.split(
				_unicodeProperties.getProperty(
					"classTypeIds" + className, StringPool.BLANK)));

		return _classTypeIds;
	}

	public Long[] getClassTypeIds(
		UnicodeProperties unicodeProperties, String className,
		List<ClassType> availableClassTypes) {

		Long[] availableClassTypeIds = new Long[availableClassTypes.size()];

		for (int i = 0; i < availableClassTypeIds.length; i++) {
			ClassType classType = availableClassTypes.get(i);

			availableClassTypeIds[i] = classType.getClassTypeId();
		}

		return _getClassTypeIds(
			unicodeProperties, className, availableClassTypeIds);
	}

	public String getConnectedGroupIdsString() throws PortalException {
		return StringUtil.merge(
			SiteConnectedGroupGroupProviderUtil.
				getCurrentAndAncestorSiteAndDepotGroupIds(
					new long[] {_themeDisplay.getScopeGroupId()}));
	}

	public String getDDMStructureDisplayFieldValue() throws Exception {
		if (_ddmStructureDisplayFieldValue != null) {
			return _ddmStructureDisplayFieldValue;
		}

		_setDDMStructure();

		return _ddmStructureDisplayFieldValue;
	}

	public String getDDMStructureFieldLabel() throws Exception {
		if (_ddmStructureFieldLabel != null) {
			return _ddmStructureFieldLabel;
		}

		_setDDMStructure();

		return _ddmStructureFieldLabel;
	}

	public String getDDMStructureFieldName() throws Exception {
		if (_ddmStructureFieldName != null) {
			return _ddmStructureFieldName;
		}

		_setDDMStructure();

		return _ddmStructureFieldName;
	}

	public String getDDMStructureFieldValue() throws Exception {
		if (_ddmStructureFieldValue != null) {
			return _ddmStructureFieldValue;
		}

		_setDDMStructure();

		return _ddmStructureFieldValue;
	}

	public Map<String, Object> getData() {
		return HashMapBuilder.<String, Object>put(
			"assetListEntrySegmentsEntryRels",
			_getAssetListEntrySegmentsEntryRelJSONArray()
		).put(
			"assetListEntryValid", _isAssetListEntryValid()
		).put(
			"isSegmentationEnabled",
			isSegmentationEnabled(_themeDisplay.getCompanyId())
		).put(
			"openSelectSegmentsEntryDialogMethod",
			() -> {
				LiferayPortletResponse liferayPortletResponse =
					PortalUtil.getLiferayPortletResponse(_portletResponse);

				return liferayPortletResponse.getNamespace() +
					"openSelectSegmentsEntryDialog";
			}
		).put(
			"segmentsEntriesAvailables",
			() -> {
				List<SegmentsEntry> availableSegmentsEntries =
					getAvailableSegmentsEntries();

				return !availableSegmentsEntries.isEmpty();
			}
		).put(
			"updateVariationsPriorityURL",
			() -> {
				PortletURL assetListPortletURL =
					PortalUtil.getControlPanelPortletURL(
						_httpServletRequest, _themeDisplay.getScopeGroup(),
						AssetListPortletKeys.ASSET_LIST, 0, 0,
						PortletRequest.ACTION_PHASE);

				return PortletURLBuilder.create(
					assetListPortletURL
				).setActionName(
					"/asset_list/update_variations_priority"
				).buildString();
			}
		).build();
	}

	public List<Map<String, Object>> getFilterMaps() {
		String filtersJSON = _unicodeProperties.getProperty("filters");

		if (Validator.isNull(filtersJSON)) {
			return Collections.emptyList();
		}

		try {
			JSONArray filtersJSONArray = JSONFactoryUtil.createJSONArray(
				filtersJSON);

			List<Map<String, Object>> filterMaps = new ArrayList<>(
				filtersJSONArray.length());

			for (int i = 0; i < filtersJSONArray.length(); i++) {
				JSONObject filterJSONObject = filtersJSONArray.getJSONObject(i);

				Map<String, Object> filterMap = new HashMap<>();

				for (String key : filterJSONObject.keySet()) {
					filterMap.put(key, filterJSONObject.get(key));
				}

				try {
					List<Map<String, Object>> selectedItems =
						_fetchSelectedItems(filterJSONObject);

					if (selectedItems != null) {
						if (selectedItems.isEmpty()) {
							continue;
						}

						filterMap.put("value", selectedItems);
					}
				}
				catch (Exception exception) {
					if (_log.isWarnEnabled()) {
						_log.warn(
							"Unable to resolve filter " + filterJSONObject,
							exception);
					}
				}

				filterMaps.add(filterMap);
			}

			return filterMaps;
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}

			return Collections.emptyList();
		}
	}

	public String getGroupItemSelectorURL() {
		ItemSelectorCriterion itemSelectorCriterion =
			new GroupItemSelectorCriterion();

		itemSelectorCriterion.setDesiredItemSelectorReturnTypes(
			new GroupItemSelectorReturnType());

		return PortletURLBuilder.create(
			_itemSelector.getItemSelectorURL(
				RequestBackedPortletURLFactoryUtil.create(_httpServletRequest),
				getSelectGroupEventName(), itemSelectorCriterion)
		).setPortletResource(
			AssetListPortletKeys.ASSET_LIST
		).buildString();
	}

	public long[] getNonexistentClassNameIds() {
		if (_nonexistentClassNameIds != null) {
			return _nonexistentClassNameIds;
		}

		_nonexistentClassNameIds = getNonexistentClassNameIds(
			_unicodeProperties);

		return _nonexistentClassNameIds;
	}

	public long[] getNonexistentClassNameIds(
		UnicodeProperties unicodeProperties) {

		boolean anyAssetType = GetterUtil.getBoolean(
			unicodeProperties.getProperty(
				"anyAssetType", Boolean.TRUE.toString()));
		String selectionStyle = unicodeProperties.getProperty(
			"selectionStyle", "dynamic");

		if (anyAssetType || selectionStyle.equals("manual")) {
			return new long[0];
		}

		long[] classNameIds = GetterUtil.getLongValues(
			StringUtil.split(
				unicodeProperties.getProperty(
					"classNameIds", StringPool.BLANK)));

		long defaultClassNameId = GetterUtil.getLong(
			unicodeProperties.getProperty("anyAssetType", null));

		if (defaultClassNameId != 0) {
			classNameIds = new long[] {defaultClassNameId};
		}

		return ArrayUtil.filter(
			classNameIds,
			classNameId -> Validator.isNull(
				PortalUtil.fetchClassName(classNameId)));
	}

	public String getOrderByColumn1() {
		if (_orderByColumn1 != null) {
			return _orderByColumn1;
		}

		_orderByColumn1 = _getOrderByColumn(
			"orderByColumn1", Field.MODIFIED_DATE);

		return _orderByColumn1;
	}

	public String getOrderByColumn2() {
		if (_orderByColumn2 != null) {
			return _orderByColumn2;
		}

		_orderByColumn2 = _getOrderByColumn("orderByColumn2", "title");

		return _orderByColumn2;
	}

	public String getOrderByType1() {
		if (_orderByType1 != null) {
			return _orderByType1;
		}

		_orderByType1 = GetterUtil.getString(
			_unicodeProperties.getProperty("orderByType1", "DESC"));

		return _orderByType1;
	}

	public String getOrderByType2() {
		if (_orderByType2 != null) {
			return _orderByType2;
		}

		_orderByType2 = GetterUtil.getString(
			_unicodeProperties.getProperty("orderByType2", "ASC"));

		return _orderByType2;
	}

	public PortletURL getPortletURL() {
		return PortletURLBuilder.create(
			PortletURLFactoryUtil.create(
				_portletRequest, AssetListPortletKeys.ASSET_LIST,
				PortletRequest.RENDER_PHASE)
		).setMVCPath(
			"/edit_asset_list_entry.jsp"
		).setParameter(
			"assetListEntryId", getAssetListEntryId()
		).setParameter(
			"audienceEntryERC", getAudienceEntryERC()
		).setParameter(
			"segmentsEntryId", getSegmentsEntryId()
		).buildPortletURL();
	}

	public long[] getReferencedModelsGroupIds() throws PortalException {

		// Referenced models are asset subtypes, tags or categories that
		// are used to filter assets and can belong to a different scope of
		// the asset they are associated to

		if (_referencedModelsGroupIds != null) {
			return _referencedModelsGroupIds;
		}

		long[] groupIds = getSelectedGroupIds();

		for (Group group : getSelectedGroups()) {
			int depotEntryType = GetterUtil.getInteger(
				group.getTypeSettingsProperty("depotEntryType"));

			if (depotEntryType == DepotConstants.TYPE_SPACE) {
				Group cmsGroup = GroupLocalServiceUtil.getGroup(
					_themeDisplay.getCompanyId(), GroupConstants.CMS);

				groupIds = ArrayUtil.append(groupIds, cmsGroup.getGroupId());

				break;
			}
		}

		_referencedModelsGroupIds =
			PortalUtil.getCurrentAndAncestorSiteGroupIds(groupIds, true);

		return _referencedModelsGroupIds;
	}

	public SearchContainer<AssetListEntryAssetEntryRel> getSearchContainer() {
		if (_searchContainer != null) {
			return _searchContainer;
		}

		SearchContainer<AssetListEntryAssetEntryRel> searchContainer =
			new SearchContainer<>(
				_portletRequest, getPortletURL(), null,
				"there-are-no-asset-entries");

		searchContainer.setResultsAndTotal(
			() ->
				AssetListEntryAssetEntryRelLocalServiceUtil.
					getAssetListEntryAssetEntryRels(
						getAssetListEntryId(), getAudienceEntryERC(),
						getSegmentsEntryId(), searchContainer.getStart(),
						searchContainer.getEnd()),
			AssetListEntryAssetEntryRelLocalServiceUtil.
				getAssetListEntryAssetEntryRelsCount(
					getAssetListEntryId(), getAudienceEntryERC(),
					getSegmentsEntryId()));

		_searchContainer = searchContainer;

		return _searchContainer;
	}

	public String getSegmentsCompanyConfigurationURL() {
		try {
			return _segmentsConfigurationProvider.getCompanyConfigurationURL(
				_httpServletRequest);
		}
		catch (PortalException portalException) {
			_log.error(portalException);
		}

		return StringPool.BLANK;
	}

	public Map<String, Object>
		getSegmentsEntryDeprecationFeatureIndicatorProps() {

		return HashMapBuilder.<String, Object>put(
			"audiencesURL",
			() -> {
				if (!FeatureFlagManagerUtil.isEnabled(
						_themeDisplay.getCompanyId(), "LPD-109242")) {

					return null;
				}

				return PortletURLBuilder.create(
					PortalUtil.getControlPanelPortletURL(
						_httpServletRequest, AudiencesPortletKeys.AUDIENCES,
						PortletRequest.RENDER_PHASE)
				).buildString();
			}
		).put(
			"learnResourceContext",
			LearnMessageUtil.getReactDataJSONObject(
				"frontend-js-components-web")
		).build();
	}

	public long getSegmentsEntryId() {
		if (_segmentsEntryId != null) {
			return _segmentsEntryId;
		}

		_segmentsEntryId = ParamUtil.getLong(
			_httpServletRequest, "segmentsEntryId",
			SegmentsEntryConstants.ID_DEFAULT);

		return _segmentsEntryId;
	}

	public String getSegmentsEntryName(long segmentsEntryId, Locale locale) {
		if (segmentsEntryId == SegmentsEntryConstants.ID_DEFAULT) {
			return SegmentsEntryConstants.getDefaultSegmentsEntryName(locale);
		}

		SegmentsEntry segmentsEntry =
			SegmentsEntryLocalServiceUtil.fetchSegmentsEntry(segmentsEntryId);

		if (segmentsEntry == null) {
			if (_log.isWarnEnabled()) {
				_log.warn("Unable to get segments entry " + segmentsEntryId);
			}

			return StringPool.BLANK;
		}

		return segmentsEntry.getName(locale);
	}

	public String getSelectGroupEventName() {
		return _portletResponse.getNamespace() + "_selectSite";
	}

	public String getSelectSegmentsEntryURL() {
		if (_selectSegmentsEntryURL != null) {
			return _selectSegmentsEntryURL;
		}

		SegmentsEntryItemSelectorCriterion segmentsEntryItemSelectorCriterion =
			new SegmentsEntryItemSelectorCriterion();

		segmentsEntryItemSelectorCriterion.setDesiredItemSelectorReturnTypes(
			Collections.singletonList(
				new SegmentsEntryItemSelectorReturnType()));

		StagingGroupHelper stagingGroupHelper =
			StagingGroupHelperUtil.getStagingGroupHelper();

		Group group = _themeDisplay.getScopeGroup();

		if (!stagingGroupHelper.isStagedPortlet(
				_themeDisplay.getScopeGroupId(),
				SegmentsPortletKeys.SEGMENTS)) {

			group = stagingGroupHelper.getStagedPortletGroup(
				_themeDisplay.getScopeGroup(), SegmentsPortletKeys.SEGMENTS);
		}

		segmentsEntryItemSelectorCriterion.setGroupId(group.getGroupId());

		_selectSegmentsEntryURL = String.valueOf(
			_itemSelector.getItemSelectorURL(
				RequestBackedPortletURLFactoryUtil.create(_portletRequest),
				_portletResponse.getNamespace() + "selectEntity",
				segmentsEntryItemSelectorCriterion));

		return _selectSegmentsEntryURL;
	}

	public long[] getSelectedGroupIds() throws PortalException {
		return TransformUtil.transformToLongArray(
			getSelectedGroups(), Group::getGroupId);
	}

	public List<Group> getSelectedGroups() throws PortalException {
		if (_selectedGroups != null) {
			return _selectedGroups;
		}

		long[] groupIds = GetterUtil.getLongValues(
			StringUtil.split(
				PropertiesParamUtil.getString(
					_unicodeProperties, _httpServletRequest, "groupIds")));

		if (ArrayUtil.isEmpty(groupIds)) {
			_selectedGroups = Collections.singletonList(
				_themeDisplay.getScopeGroup());
		}
		else {
			_selectedGroups = GroupLocalServiceUtil.getGroups(groupIds);
		}

		return _selectedGroups;
	}

	public long[] getSelectedSegmentsEntryIds() {
		if (_selectedSegmentsEntryIds != null) {
			return _selectedSegmentsEntryIds;
		}

		List<AssetListEntrySegmentsEntryRel> assetListEntrySegmentsEntryRels =
			getAssetListEntrySegmentsEntryRels();

		if (assetListEntrySegmentsEntryRels == null) {
			return null;
		}

		_selectedSegmentsEntryIds = TransformUtil.transformToLongArray(
			assetListEntrySegmentsEntryRels,
			AssetListEntrySegmentsEntryRel::getSegmentsEntryId);

		return _selectedSegmentsEntryIds;
	}

	public String getTagSelectorURL() throws Exception {
		AssetTagsItemSelectorCriterion assetTagsItemSelectorCriterion =
			new AssetTagsItemSelectorCriterion();

		assetTagsItemSelectorCriterion.setDesiredItemSelectorReturnTypes(
			new AssetTagsItemSelectorReturnType());
		assetTagsItemSelectorCriterion.setGroupIds(getSelectedGroupIds());
		assetTagsItemSelectorCriterion.setMultiSelection(true);

		return String.valueOf(
			_itemSelector.getItemSelectorURL(
				RequestBackedPortletURLFactoryUtil.create(_httpServletRequest),
				_portletResponse.getNamespace() + "selectTag",
				assetTagsItemSelectorCriterion));
	}

	public JSONArray getTypePropertiesJSONArray() {
		long[] classNameIds = new long[0];

		boolean anyAssetType = GetterUtil.getBoolean(
			_unicodeProperties.getProperty(
				"anyAssetType", Boolean.TRUE.toString()));
		String selectionStyle = _unicodeProperties.getProperty(
			"selectionStyle", "dynamic");

		if (!anyAssetType && !selectionStyle.equals("manual")) {
			classNameIds = getClassNameIds();
		}

		return AssetListTypePropertiesUtil.getTypePropertiesJSONArray(
			classNameIds, _themeDisplay.getCompanyId(),
			_themeDisplay.getLocale());
	}

	public String getTypePropertiesURL() {
		LiferayPortletResponse liferayPortletResponse =
			PortalUtil.getLiferayPortletResponse(_portletResponse);

		LiferayPortletURL getTypePropertiesURL =
			(LiferayPortletURL)liferayPortletResponse.createResourceURL();

		getTypePropertiesURL.setCopyCurrentRenderParameters(false);
		getTypePropertiesURL.setResourceID("/asset_list/get_type_properties");

		return getTypePropertiesURL.toString();
	}

	public UnicodeProperties getUnicodeProperties() {
		return _unicodeProperties;
	}

	public String getVariationName(Locale locale) {
		String audienceEntryERC = getAudienceEntryERC();

		if (Validator.isNotNull(audienceEntryERC)) {
			return _getAudiencesEntryName(audienceEntryERC);
		}

		return getSegmentsEntryName(getSegmentsEntryId(), locale);
	}

	public List<Long> getVocabularyIds() throws PortalException {
		List<AssetVocabulary> assetVocabularies = ListUtil.filter(
			AssetVocabularyServiceUtil.getGroupsVocabularies(
				PortalUtil.getCurrentAndAncestorSiteGroupIds(
					getReferencedModelsGroupIds())),
			vocabulary -> {
				long[] classNameIds = vocabulary.getSelectedClassNameIds();

				for (long classNameId : classNameIds) {
					if (classNameId == 0) {
						return true;
					}

					String className = null;

					try {
						className =
							_infoSearchClassMapperRegistry.getSearchClassName(
								PortalUtil.getClassName(classNameId));
					}
					catch (Exception exception) {
						if (_log.isDebugEnabled()) {
							_log.debug(
								"Unable to get class name for class name ID " +
									classNameId,
								exception);
						}

						continue;
					}

					AssetRendererFactory<?> assetRendererFactory =
						AssetRendererFactoryRegistryUtil.
							getAssetRendererFactoryByClassName(className);

					if (assetRendererFactory == null) {
						if (_log.isDebugEnabled()) {
							_log.debug(
								"Unable to get asset renderer factory for " +
									"class name ID " + classNameId);
						}

						continue;
					}

					if (assetRendererFactory.isSelectable()) {
						return true;
					}
				}

				return false;
			});

		return ListUtil.toList(
			assetVocabularies, AssetVocabulary.VOCABULARY_ID_ACCESSOR);
	}

	public Boolean isAnyAssetType() {
		String anyAssetType = _unicodeProperties.getProperty("anyAssetType");

		if (Validator.isNull(anyAssetType)) {
			return false;
		}

		return GetterUtil.getBoolean(anyAssetType, true);
	}

	public boolean isLiveGroup() {
		if (_liveGroup != null) {
			return _liveGroup;
		}

		Group group = _themeDisplay.getScopeGroup();

		if (group.isLayout()) {
			group = group.getParentGroup();
		}

		StagingGroupHelper stagingGroupHelper =
			StagingGroupHelperUtil.getStagingGroupHelper();

		if (stagingGroupHelper.isLiveGroup(group) &&
			stagingGroupHelper.isStagedPortlet(
				group, AssetListPortletKeys.ASSET_LIST)) {

			_liveGroup = true;

			return _liveGroup;
		}

		_liveGroup = false;

		return _liveGroup;
	}

	public Boolean isNoAssetTypeSelected() {
		String anyAssetType = _unicodeProperties.getProperty("anyAssetType");

		return Validator.isNull(anyAssetType);
	}

	public boolean isSegmentationEnabled(long companyId) {
		try {
			return _segmentsConfigurationProvider.isSegmentationEnabled(
				companyId);
		}
		catch (ConfigurationException configurationException) {
			if (_log.isDebugEnabled()) {
				_log.debug(configurationException);
			}

			return false;
		}
	}

	public boolean isSegmentsEntryDeprecated(long segmentsEntryId) {
		if ((segmentsEntryId == SegmentsEntryConstants.ID_DEFAULT) ||
			!FeatureFlagManagerUtil.isEnabled(
				CompanyConstants.SYSTEM, "LPD-78863")) {

			return false;
		}

		return true;
	}

	public boolean isSubtypeFieldsFilterEnabled() {
		if (_subtypeFieldsFilterEnabled != null) {
			return _subtypeFieldsFilterEnabled;
		}

		long[] classNameIds = getClassNameIds();

		if (ArrayUtil.isEmpty(classNameIds) || (classNameIds.length > 1)) {
			_subtypeFieldsFilterEnabled = false;

			return _subtypeFieldsFilterEnabled;
		}

		String className = getClassName(
			AssetRendererFactoryRegistryUtil.
				getAssetRendererFactoryByClassNameId(classNameIds[0]));

		_subtypeFieldsFilterEnabled = GetterUtil.getBoolean(
			_unicodeProperties.getProperty(
				"subtypeFieldsFilterEnabled" + className,
				Boolean.FALSE.toString()));

		return _subtypeFieldsFilterEnabled;
	}

	private List<Map<String, Object>> _fetchSelectedItems(
			JSONObject filterJSONObject)
		throws PortalException {

		if (!_isCommonFieldFilter(filterJSONObject)) {
			return null;
		}

		String propertyName = filterJSONObject.getString("propertyName");

		if (Objects.equals(propertyName, "assetCategories")) {
			return _getAssetCategorySelectedItems(
				filterJSONObject.getJSONArray("value"));
		}

		if (Objects.equals(propertyName, "assetTags")) {
			return _getAssetTagSelectedItems(
				filterJSONObject.getJSONArray("value"));
		}

		return null;
	}

	private List<AssetCategory> _filterAssetCategories(long[] categoryIds) {
		return TransformUtil.transformToList(
			categoryIds,
			categoryId -> {
				AssetCategory category =
					AssetCategoryLocalServiceUtil.fetchAssetCategory(
						categoryId);

				if (category == null) {
					return null;
				}

				return category;
			});
	}

	private List<Map<String, Object>> _getAssetCategorySelectedItems(
		JSONArray valueJSONArray) {

		return TransformUtil.transform(
			_filterAssetCategories(
				GetterUtil.getLongValues(
					JSONUtil.toStringArray(valueJSONArray, "value"))),
			assetCategory -> HashMapBuilder.<String, Object>put(
				"label", assetCategory.getTitle(_themeDisplay.getLocale())
			).put(
				"value", String.valueOf(assetCategory.getCategoryId())
			).build());
	}

	private JSONArray _getAssetListEntryAudienceEntryRelJSONArray(
		List<AssetListEntryAudienceEntryRel> assetListEntryAudienceEntryRels) {

		LiferayPortletResponse liferayPortletResponse =
			PortalUtil.getLiferayPortletResponse(_portletResponse);

		return JSONUtil.toJSONArray(
			assetListEntryAudienceEntryRels,
			assetListEntryAudienceEntryRel -> JSONUtil.put(
				"active",
				Objects.equals(
					getAudienceEntryERC(),
					assetListEntryAudienceEntryRel.getAudienceEntryERC())
			).put(
				"deleteAssetListEntryVariationURL",
				_getDeleteAssetListEntryAudienceEntryRelURL(
					liferayPortletResponse, assetListEntryAudienceEntryRel)
			).put(
				"editAssetListEntryURL",
				_getEditAssetListEntryAudienceEntryRelURL(
					assetListEntryAudienceEntryRel.getAudienceEntryERC())
			).put(
				"enabled", assetListEntryAudienceEntryRel.isActive()
			).put(
				"id",
				assetListEntryAudienceEntryRel.
					getAssetListEntryAudienceEntryRelId()
			).put(
				"name",
				_getAudiencesEntryName(
					assetListEntryAudienceEntryRel.getAudienceEntryERC())
			).put(
				"updateAssetListEntryAudienceEntryRelURL",
				_getUpdateAssetListEntryAudienceEntryRelURL(
					liferayPortletResponse, assetListEntryAudienceEntryRel)
			),
			_log);
	}

	private List<AssetListEntryAudienceEntryRel>
		_getAssetListEntryAudienceEntryRels() {

		return ListUtil.sort(
			AssetListEntryAudienceEntryRelLocalServiceUtil.
				getAssetListEntryAudienceEntryRels(
					getAssetListEntryId(), QueryUtil.ALL_POS,
					QueryUtil.ALL_POS),
			Comparator.comparingInt(
				AssetListEntryAudienceEntryRel::getPriority));
	}

	private JSONArray _getAssetListEntrySegmentsEntryRelJSONArray() {
		List<AssetListEntrySegmentsEntryRel> assetListEntrySegmentsEntryRels =
			new ArrayList<>(getAssetListEntrySegmentsEntryRels());

		Collections.sort(
			assetListEntrySegmentsEntryRels,
			Comparator.comparingInt(
				AssetListEntrySegmentsEntryRel::getPriority));

		LiferayPortletResponse liferayPortletResponse =
			PortalUtil.getLiferayPortletResponse(_portletResponse);

		return JSONUtil.toJSONArray(
			assetListEntrySegmentsEntryRels,
			assetListEntrySegmentsEntryRel -> JSONUtil.put(
				"active",
				getSegmentsEntryId() ==
					assetListEntrySegmentsEntryRel.getSegmentsEntryId()
			).put(
				"assetListEntrySegmentsEntryRelId",
				assetListEntrySegmentsEntryRel.
					getAssetListEntrySegmentsEntryRelId()
			).put(
				"deleteAssetListEntryVariationURL",
				_getDeleteAssetListEntryVariationURL(
					liferayPortletResponse, assetListEntrySegmentsEntryRel)
			).put(
				"deprecated",
				isSegmentsEntryDeprecated(
					assetListEntrySegmentsEntryRel.getSegmentsEntryId())
			).put(
				"editAssetListEntryURL",
				PortletURLBuilder.createRenderURL(
					liferayPortletResponse
				).setMVCPath(
					"/edit_asset_list_entry.jsp"
				).setBackURL(
					getBackURL()
				).setParameter(
					"assetListEntryId",
					assetListEntrySegmentsEntryRel.getAssetListEntryId()
				).setParameter(
					"backURLTitle",
					() -> {
						PortletDisplay portletDisplay =
							_themeDisplay.getPortletDisplay();

						return portletDisplay.getPortletDisplayName();
					}
				).setParameter(
					"segmentsEntryId",
					assetListEntrySegmentsEntryRel.getSegmentsEntryId()
				).buildString()
			).put(
				"name",
				getSegmentsEntryName(
					assetListEntrySegmentsEntryRel.getSegmentsEntryId(),
					_themeDisplay.getLocale())
			),
			_log);
	}

	private List<Map<String, Object>> _getAssetTagSelectedItems(
			JSONArray valueJSONArray)
		throws PortalException {

		long[] groupIds = getReferencedModelsGroupIds();

		return TransformUtil.transformToList(
			JSONUtil.toStringArray(valueJSONArray, "value"),
			assetTagName -> {
				if (ArrayUtil.isEmpty(
						AssetTagLocalServiceUtil.getTagIds(
							groupIds, assetTagName))) {

					return null;
				}

				return HashMapBuilder.<String, Object>put(
					"label", assetTagName
				).put(
					"value", assetTagName
				).build();
			});
	}

	private String _getAudiencesEntryName(String audienceEntryERC) {
		AudiencesEntry audiencesEntry =
			AudiencesEntryLocalServiceUtil.
				fetchAudiencesEntryByExternalReferenceCode(
					audienceEntryERC, _themeDisplay.getCompanyId());

		if (audiencesEntry == null) {
			return audienceEntryERC;
		}

		return audiencesEntry.getName();
	}

	private String _getAvailableAudiencesURL() {
		LiferayPortletResponse liferayPortletResponse =
			PortalUtil.getLiferayPortletResponse(_portletResponse);

		LiferayPortletURL liferayPortletURL =
			(LiferayPortletURL)liferayPortletResponse.createResourceURL();

		liferayPortletURL.setCopyCurrentRenderParameters(false);
		liferayPortletURL.setParameter(
			"assetListEntryId", String.valueOf(getAssetListEntryId()));
		liferayPortletURL.setResourceID("/asset_list/get_available_audiences");

		return liferayPortletURL.toString();
	}

	private Long[] _getClassTypeIds(
		UnicodeProperties unicodeProperties, String className,
		Long[] availableClassTypeIds) {

		if (GetterUtil.getBoolean(
				unicodeProperties.getProperty(
					"anyClassType" + className, Boolean.TRUE.toString()))) {

			return availableClassTypeIds;
		}

		long defaultClassTypeId = GetterUtil.getLong(
			unicodeProperties.getProperty("anyClassType" + className, null),
			-1);

		if (defaultClassTypeId > -1) {
			return new Long[] {defaultClassTypeId};
		}

		Long[] classTypeIds = ArrayUtil.toArray(
			StringUtil.split(
				unicodeProperties.getProperty("classTypeIds" + className, null),
				0L));

		if (ArrayUtil.isNotEmpty(classTypeIds)) {
			return classTypeIds;
		}

		return availableClassTypeIds;
	}

	private long[] _getDefaultClassNameIds() {
		List<AssetRendererFactory<?>> assetRendererFactories = ListUtil.sort(
			AssetRendererFactoryRegistryUtil.getAssetRendererFactories(
				_themeDisplay.getCompanyId(), true),
			new AssetRendererFactoryTypeNameComparator(
				_themeDisplay.getLocale()));

		return ListUtil.toLongArray(
			assetRendererFactories, AssetRendererFactory::getClassNameId);
	}

	private String _getDeleteAssetListEntryAudienceEntryRelURL(
		LiferayPortletResponse liferayPortletResponse,
		AssetListEntryAudienceEntryRel assetListEntryAudienceEntryRel) {

		if (isLiveGroup()) {
			return StringPool.BLANK;
		}

		return PortletURLBuilder.createActionURL(
			liferayPortletResponse
		).setActionName(
			"/asset_list/delete_asset_list_entry_audience_entry_rel"
		).setBackURL(
			getBackURL()
		).setParameter(
			"assetListEntryId",
			assetListEntryAudienceEntryRel.getAssetListEntryId()
		).setParameter(
			"audienceEntryERC",
			assetListEntryAudienceEntryRel.getAudienceEntryERC()
		).buildString();
	}

	private String _getDeleteAssetListEntryVariationURL(
		LiferayPortletResponse liferayPortletResponse,
		AssetListEntrySegmentsEntryRel assetListEntrySegmentsEntryRel) {

		if ((assetListEntrySegmentsEntryRel.getSegmentsEntryId() ==
				SegmentsEntryConstants.ID_DEFAULT) ||
			isLiveGroup()) {

			return "";
		}

		return PortletURLBuilder.createActionURL(
			liferayPortletResponse
		).setActionName(
			"/asset_list/delete_asset_list_entry_variation"
		).setBackURL(
			getBackURL()
		).setParameter(
			"assetListEntryId",
			assetListEntrySegmentsEntryRel.getAssetListEntryId()
		).setParameter(
			"segmentsEntryId",
			assetListEntrySegmentsEntryRel.getSegmentsEntryId()
		).buildString();
	}

	private List<Map<String, Object>> _getDeprecatedVariations() {
		return TransformUtil.transform(
			getAssetListEntrySegmentsEntryRels(),
			assetListEntrySegmentsEntryRel -> {
				long segmentsEntryId =
					assetListEntrySegmentsEntryRel.getSegmentsEntryId();

				if (segmentsEntryId == SegmentsEntryConstants.ID_DEFAULT) {
					return null;
				}

				return HashMapBuilder.<String, Object>put(
					"label",
					getSegmentsEntryName(
						segmentsEntryId, _themeDisplay.getLocale())
				).put(
					"value", String.valueOf(segmentsEntryId)
				).build();
			});
	}

	private String _getEditAssetListEntryAudienceEntryRelURL(
		String audienceEntryERC) {

		return PortletURLBuilder.createRenderURL(
			PortalUtil.getLiferayPortletResponse(_portletResponse)
		).setMVCPath(
			"/edit_asset_list_entry.jsp"
		).setBackURL(
			getBackURL()
		).setParameter(
			"assetListEntryId", getAssetListEntryId()
		).setParameter(
			"audienceEntryERC", audienceEntryERC
		).setParameter(
			"backURLTitle",
			() -> {
				PortletDisplay portletDisplay =
					_themeDisplay.getPortletDisplay();

				return portletDisplay.getPortletDisplayName();
			}
		).buildString();
	}

	private JSONArray _getGroupIdsJSONArray(
			long groupId, Map<Long, JSONArray> groupIdsJSONArrays,
			String portletId)
		throws PortalException {

		StagingGroupHelper stagingGroupHelper =
			StagingGroupHelperUtil.getStagingGroupHelper();

		long stagedPortletGroupId = stagingGroupHelper.getStagedPortletGroupId(
			groupId, portletId);

		JSONArray groupIdsJSONArray = groupIdsJSONArrays.get(
			stagedPortletGroupId);

		if (groupIdsJSONArray != null) {
			return groupIdsJSONArray;
		}

		long[] groupIds =
			SiteConnectedGroupGroupProviderUtil.
				getCurrentAndAncestorSiteAndDepotGroupIds(
					new long[] {stagedPortletGroupId});

		groupIdsJSONArray = JSONUtil.putAll(ArrayUtil.toArray(groupIds));

		groupIdsJSONArrays.put(stagedPortletGroupId, groupIdsJSONArray);

		return groupIdsJSONArray;
	}

	private String _getOrderByColumn(String key, String defaultOrderByColumn) {
		String orderByColumn = GetterUtil.getString(
			_unicodeProperties.getProperty(key, defaultOrderByColumn));

		if (orderByColumn.equals("modifiedDate")) {
			return Field.MODIFIED_DATE;
		}

		return orderByColumn;
	}

	private String _getTypeSettings() {
		AssetListEntry assetListEntry = getAssetListEntry();

		String audienceEntryERC = getAudienceEntryERC();

		String typeSettings = Validator.isNotNull(audienceEntryERC) ?
			assetListEntry.getTypeSettings(audienceEntryERC) :
				assetListEntry.getTypeSettings(getSegmentsEntryId());

		if (Validator.isNull(typeSettings)) {
			typeSettings = assetListEntry.getTypeSettings(
				SegmentsEntryConstants.ID_DEFAULT);
		}

		return typeSettings;
	}

	private String _getUpdateAssetListEntryAudienceEntryRelURL(
		LiferayPortletResponse liferayPortletResponse,
		AssetListEntryAudienceEntryRel assetListEntryAudienceEntryRel) {

		if (isLiveGroup()) {
			return StringPool.BLANK;
		}

		return PortletURLBuilder.createActionURL(
			liferayPortletResponse
		).setActionName(
			"/asset_list/update_asset_list_entry_audience_entry_rel"
		).setParameter(
			"assetListEntryId",
			assetListEntryAudienceEntryRel.getAssetListEntryId()
		).setParameter(
			"audienceEntryERC",
			assetListEntryAudienceEntryRel.getAudienceEntryERC()
		).buildString();
	}

	private boolean _isAssetListEntryValid() {
		AssetListEntry assetListEntry = getAssetListEntry();

		return Validator.isNotNull(assetListEntry.getAssetEntryType());
	}

	private boolean _isCommonFieldFilter(JSONObject filterJSONObject) {
		if ((filterJSONObject.getLong("classNameId") <= 0) &&
			(filterJSONObject.getLong("classTypeId") <= 0)) {

			return true;
		}

		return false;
	}

	private void _setDDMStructure() throws Exception {
		_ddmStructureDisplayFieldValue = StringPool.BLANK;
		_ddmStructureFieldLabel = StringPool.BLANK;
		_ddmStructureFieldName = StringPool.BLANK;
		_ddmStructureFieldValue = null;

		long[] classNameIds = getClassNameIds();
		long[] classTypeIds = getClassTypeIds();

		if (!isSubtypeFieldsFilterEnabled() || (classNameIds.length != 1) ||
			(classTypeIds.length != 1)) {

			return;
		}

		_ddmStructureDisplayFieldValue = ParamUtil.getString(
			_httpServletRequest, "ddmStructureDisplayFieldValue",
			_unicodeProperties.getProperty(
				"ddmStructureDisplayFieldValue", StringPool.BLANK));

		_ddmStructureFieldName = ParamUtil.getString(
			_httpServletRequest, "ddmStructureFieldName",
			_unicodeProperties.getProperty(
				"ddmStructureFieldName", StringPool.BLANK));
		_ddmStructureFieldValue = ParamUtil.getString(
			_httpServletRequest, "ddmStructureFieldValue",
			_unicodeProperties.getProperty(
				"ddmStructureFieldValue", StringPool.BLANK));

		if (Validator.isNotNull(_ddmStructureFieldName) &&
			Validator.isNotNull(_ddmStructureFieldValue)) {

			AssetRendererFactory<?> assetRendererFactory =
				AssetRendererFactoryRegistryUtil.
					getAssetRendererFactoryByClassNameId(classNameIds[0]);

			ClassTypeReader classTypeReader =
				assetRendererFactory.getClassTypeReader();

			ClassType classType = classTypeReader.getClassType(
				classTypeIds[0], _themeDisplay.getLocale());

			ClassTypeField classTypeField = classType.getClassTypeField(
				_ddmStructureFieldName);

			_ddmStructureFieldLabel = classTypeField.getLabel();
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		EditAssetListDisplayContext.class);

	private AssetListEntry _assetListEntry;
	private Long _assetListEntryId;
	private List<AssetListEntrySegmentsEntryRel>
		_assetListEntrySegmentsEntryRels;
	private Integer _assetListEntryType;
	private String _audienceEntryERC;
	private List<Long> _availableClassNameIds;
	private List<SegmentsEntry> _availableSegmentsEntries;
	private String _backURL;
	private long[] _classNameIds;
	private long[] _classTypeIds;
	private String _ddmStructureDisplayFieldValue;
	private String _ddmStructureFieldLabel;
	private String _ddmStructureFieldName;
	private String _ddmStructureFieldValue;
	private final HttpServletRequest _httpServletRequest;
	private final InfoSearchClassMapperRegistry _infoSearchClassMapperRegistry;
	private final ItemSelector _itemSelector;
	private Boolean _liveGroup;
	private long[] _nonexistentClassNameIds;
	private final ObjectDefinitionLocalService _objectDefinitionLocalService;
	private String _orderByColumn1;
	private String _orderByColumn2;
	private String _orderByType1;
	private String _orderByType2;
	private final PortletRequest _portletRequest;
	private final PortletResponse _portletResponse;
	private long[] _referencedModelsGroupIds;
	private SearchContainer<AssetListEntryAssetEntryRel> _searchContainer;
	private final SegmentsConfigurationProvider _segmentsConfigurationProvider;
	private Long _segmentsEntryId;
	private String _selectSegmentsEntryURL;
	private List<Group> _selectedGroups;
	private long[] _selectedSegmentsEntryIds;
	private Boolean _subtypeFieldsFilterEnabled;
	private final ThemeDisplay _themeDisplay;
	private final UnicodeProperties _unicodeProperties;

}