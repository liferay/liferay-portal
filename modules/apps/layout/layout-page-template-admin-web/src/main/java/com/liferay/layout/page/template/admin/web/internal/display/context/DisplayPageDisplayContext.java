/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.page.template.admin.web.internal.display.context;

import com.liferay.design.library.util.DesignLibraryUtil;
import com.liferay.info.item.InfoItemClassDetails;
import com.liferay.info.item.InfoItemFormVariation;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.item.provider.InfoItemFormVariationsProvider;
import com.liferay.layout.page.template.admin.constants.LayoutPageTemplateAdminPortletKeys;
import com.liferay.layout.page.template.admin.web.internal.util.LayoutPageTemplatePortletUtil;
import com.liferay.layout.page.template.admin.web.internal.util.MappingTypesUtil;
import com.liferay.layout.page.template.constants.LayoutPageTemplateConstants;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.info.item.capability.DisplayPageInfoItemCapability;
import com.liferay.layout.page.template.model.LayoutPageTemplateCollection;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateCollectionLocalServiceUtil;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryServiceUtil;
import com.liferay.layout.page.template.util.LayoutPageTemplateEntryUtil;
import com.liferay.layout.page.template.util.comparator.LayoutPageTemplateCollectionLayoutPageTemplateEntryCreateDateComparator;
import com.liferay.layout.page.template.util.comparator.LayoutPageTemplateCollectionLayoutPageTemplateEntryModifiedDateComparator;
import com.liferay.layout.page.template.util.comparator.LayoutPageTemplateCollectionLayoutPageTemplateEntryNameComparator;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.kernel.dao.search.EmptyOnClickRowChecker;
import com.liferay.portal.kernel.dao.search.SearchContainer;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.portlet.LiferayPortletRequest;
import com.liferay.portal.kernel.portlet.LiferayPortletResponse;
import com.liferay.portal.kernel.portlet.SearchOrderByUtil;
import com.liferay.portal.kernel.portlet.url.builder.PortletURLBuilder;
import com.liferay.portal.kernel.servlet.taglib.ui.BreadcrumbEntry;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Accessor;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.OrderByComparator;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.site.navigation.taglib.servlet.taglib.util.BreadcrumbEntryBuilder;
import com.liferay.site.navigation.taglib.servlet.taglib.util.BreadcrumbEntryListBuilder;

import jakarta.portlet.PortletURL;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @author Jürgen Kappler
 */
public class DisplayPageDisplayContext {

	public DisplayPageDisplayContext(
		HttpServletRequest httpServletRequest,
		InfoItemServiceRegistry infoItemServiceRegistry,
		LiferayPortletRequest liferayPortletRequest,
		LiferayPortletResponse liferayPortletResponse) {

		_httpServletRequest = httpServletRequest;
		_infoItemServiceRegistry = infoItemServiceRegistry;
		_liferayPortletRequest = liferayPortletRequest;
		_liferayPortletResponse = liferayPortletResponse;

		_themeDisplay = (ThemeDisplay)httpServletRequest.getAttribute(
			WebKeys.THEME_DISPLAY);
	}

	public boolean existsMappedContentType(
		LayoutPageTemplateEntry layoutPageTemplateEntry) {

		return _isContentTypeInMap(
			_getClassNameIdsMap(), layoutPageTemplateEntry);
	}

	public SearchContainer<?> getDisplayPagesSearchContainer() {
		if (_displayPagesSearchContainer != null) {
			return _displayPagesSearchContainer;
		}

		if (isSearch()) {
			SearchContainer<Object> displayPagesSearchContainer =
				new SearchContainer<>(
					_liferayPortletRequest, getPortletURL(), null,
					"there-are-no-display-page-templates");

			displayPagesSearchContainer.setId(
				"displayPages" + getLayoutPageTemplateCollectionId());
			displayPagesSearchContainer.setOrderByCol(getOrderByCol());
			displayPagesSearchContainer.setOrderByComparator(
				_getOrderByComparator());
			displayPagesSearchContainer.setOrderByType(getOrderByType());

			displayPagesSearchContainer.setResultsAndTotal(
				() ->
					LayoutPageTemplateEntryServiceUtil.
						getLayoutPageCollectionsAndLayoutPageTemplateEntries(
							_themeDisplay.getScopeGroupId(),
							_ALL_LAYOUT_PAGE_TEMPLATE_COLLECTIONS_ID, 0, 0,
							getKeywords(),
							LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
							-1, displayPagesSearchContainer.getStart(),
							displayPagesSearchContainer.getEnd(),
							displayPagesSearchContainer.getOrderByComparator()),
				LayoutPageTemplateEntryServiceUtil.
					getLayoutPageCollectionsAndLayoutPageTemplateEntriesCount(
						_themeDisplay.getScopeGroupId(),
						_ALL_LAYOUT_PAGE_TEMPLATE_COLLECTIONS_ID, 0, 0,
						getKeywords(),
						LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE, -1));

			displayPagesSearchContainer.setRowChecker(
				new EmptyOnClickRowChecker(_liferayPortletResponse));

			_displayPagesSearchContainer = displayPagesSearchContainer;

			return _displayPagesSearchContainer;
		}

		SearchContainer<Object> displayPagesSearchContainer =
			new SearchContainer<>(
				_liferayPortletRequest, getPortletURL(), null,
				"there-are-no-display-page-templates");

		displayPagesSearchContainer.setId(
			"displayPages" + getLayoutPageTemplateCollectionId());
		displayPagesSearchContainer.setOrderByCol(getOrderByCol());
		displayPagesSearchContainer.setOrderByComparator(
			_getOrderByComparator());
		displayPagesSearchContainer.setOrderByType(getOrderByType());

		displayPagesSearchContainer.setResultsAndTotal(
			() ->
				LayoutPageTemplateEntryServiceUtil.
					getLayoutPageCollectionsAndLayoutPageTemplateEntries(
						_themeDisplay.getScopeGroupId(),
						getLayoutPageTemplateCollectionId(),
						LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
						displayPagesSearchContainer.getStart(),
						displayPagesSearchContainer.getEnd(),
						displayPagesSearchContainer.getOrderByComparator()),
			LayoutPageTemplateEntryServiceUtil.
				getLayoutPageCollectionsAndLayoutPageTemplateEntriesCount(
					_themeDisplay.getScopeGroupId(),
					getLayoutPageTemplateCollectionId(),
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE));

		displayPagesSearchContainer.setRowChecker(
			new EmptyOnClickRowChecker(_liferayPortletResponse));

		_displayPagesSearchContainer = displayPagesSearchContainer;

		return _displayPagesSearchContainer;
	}

	public String getKeywords() {
		if (_keywords != null) {
			return _keywords;
		}

		_keywords = ParamUtil.getString(_httpServletRequest, "keywords");

		return _keywords;
	}

	public List<BreadcrumbEntry> getLayoutPageTemplateBreadcrumbEntries() {
		LayoutPageTemplateCollection layoutPageTemplateCollection =
			LayoutPageTemplateCollectionLocalServiceUtil.
				fetchLayoutPageTemplateCollection(
					getLayoutPageTemplateCollectionId());

		return BreadcrumbEntryListBuilder.add(
			breadcrumbEntry -> {
				breadcrumbEntry.setTitle(
					LanguageUtil.get(_httpServletRequest, "home"));
				breadcrumbEntry.setURL(
					PortletURLBuilder.createRenderURL(
						_liferayPortletResponse
					).setTabs1(
						"display-page-templates"
					).setParameter(
						"layoutPageTemplateCollectionId",
						LayoutPageTemplateConstants.
							PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT
					).buildString());
			}
		).addAll(
			() -> layoutPageTemplateCollection != null,
			() -> {
				List<LayoutPageTemplateCollection>
					layoutPageTemplateCollections =
						layoutPageTemplateCollection.getAncestors();

				Collections.reverse(layoutPageTemplateCollections);

				return TransformUtil.transform(
					layoutPageTemplateCollections,
					curLayoutPageTemplateCollection ->
						BreadcrumbEntryBuilder.setTitle(
							curLayoutPageTemplateCollection.getName()
						).setURL(
							PortletURLBuilder.createRenderURL(
								_liferayPortletResponse
							).setTabs1(
								"display-page-templates"
							).setParameter(
								"layoutPageTemplateCollectionId",
								curLayoutPageTemplateCollection.
									getLayoutPageTemplateCollectionId()
							).buildString()
						).build());
			}
		).build();
	}

	public long getLayoutPageTemplateCollectionId() {
		if (_layoutPageTemplateCollectionId != null) {
			return _layoutPageTemplateCollectionId;
		}

		LayoutPageTemplateCollection layoutPageTemplateCollection =
			LayoutPageTemplatePortletUtil.fetchLayoutPageTemplateCollection(
				_httpServletRequest, _themeDisplay.getScopeGroupId());

		if (layoutPageTemplateCollection == null) {
			_layoutPageTemplateCollectionId = ParamUtil.getLong(
				_httpServletRequest, "layoutPageTemplateCollectionId",
				LayoutPageTemplateConstants.
					PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT);
		}
		else {
			_layoutPageTemplateCollectionId =
				layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId();
		}

		return _layoutPageTemplateCollectionId;
	}

	public long getLayoutPageTemplateEntryId() {
		if (Validator.isNotNull(_layoutPageTemplateEntryId)) {
			return _layoutPageTemplateEntryId;
		}

		_layoutPageTemplateEntryId = ParamUtil.getLong(
			_httpServletRequest, "layoutPageTemplateEntryId");

		return _layoutPageTemplateEntryId;
	}

	public JSONArray getMappingTypesJSONArray() {
		if (_mappingTypesJSONArray != null) {
			return _mappingTypesJSONArray;
		}

		_mappingTypesJSONArray = MappingTypesUtil.getMappingTypesJSONArray(
			_themeDisplay.getScopeGroupId(), _infoItemServiceRegistry,
			_themeDisplay.getLocale(), _themeDisplay.getPermissionChecker());

		return _mappingTypesJSONArray;
	}

	public String getOrderByCol() {
		if (Validator.isNotNull(_orderByCol)) {
			return _orderByCol;
		}

		_orderByCol = SearchOrderByUtil.getOrderByCol(
			_httpServletRequest,
			LayoutPageTemplateAdminPortletKeys.LAYOUT_PAGE_TEMPLATES,
			"display-page-order-by-col", "create-date");

		return _orderByCol;
	}

	public String getOrderByType() {
		if (Validator.isNotNull(_orderByType)) {
			return _orderByType;
		}

		_orderByType = SearchOrderByUtil.getOrderByType(
			_httpServletRequest,
			LayoutPageTemplateAdminPortletKeys.LAYOUT_PAGE_TEMPLATES,
			"display-page-order-by-type", "asc");

		return _orderByType;
	}

	public PortletURL getPortletURL() {
		return PortletURLBuilder.createRenderURL(
			_liferayPortletResponse
		).setMVCPath(
			"/view_display_pages.jsp"
		).setRedirect(
			_themeDisplay.getURLCurrent()
		).setKeywords(
			() -> {
				String keywords = getKeywords();

				if (Validator.isNotNull(keywords)) {
					return keywords;
				}

				return null;
			}
		).setTabs1(
			"display-page-templates"
		).setParameter(
			"orderByCol",
			() -> {
				String orderByCol = getOrderByCol();

				if (Validator.isNotNull(orderByCol)) {
					return orderByCol;
				}

				return null;
			}
		).setParameter(
			"orderByType",
			() -> {
				String orderByType = getOrderByType();

				if (Validator.isNotNull(orderByType)) {
					return orderByType;
				}

				return null;
			}
		).buildPortletURL();
	}

	public boolean isAllowedMappedContentType(
		LayoutPageTemplateEntry layoutPageTemplateEntry) {

		return _isContentTypeInMap(
			_getAllowedClassNameIdsMap(), layoutPageTemplateEntry);
	}

	public boolean isSearch() {
		return Validator.isNotNull(getKeywords());
	}

	public boolean isShowBreadcrumb() {
		return !DesignLibraryUtil.isDesignLibraryScope(
			_themeDisplay.getScopeGroup());
	}

	private Map<Long, Long[]> _getAllowedClassNameIdsMap() {
		if (_allowedClassNameIdsMap != null) {
			return _allowedClassNameIdsMap;
		}

		Map<Long, Long[]> classNameIdsMap = new HashMap<>();

		JSONArray mappingTypesJSONArray = getMappingTypesJSONArray();

		for (int i = 0; i < mappingTypesJSONArray.length(); i++) {
			JSONObject typeJSONObject = mappingTypesJSONArray.getJSONObject(i);

			JSONArray subtypesJSONArray = typeJSONObject.getJSONArray(
				"subtypes");

			Long[] classTypeIds = new Long[subtypesJSONArray.length()];

			for (int j = 0; j < subtypesJSONArray.length(); j++) {
				JSONObject subtypeJSONObject = subtypesJSONArray.getJSONObject(
					j);

				classTypeIds[j] = GetterUtil.getLong(
					subtypeJSONObject.getString("id"));
			}

			classNameIdsMap.put(
				GetterUtil.getLong(typeJSONObject.getString("id")),
				classTypeIds);
		}

		_allowedClassNameIdsMap = classNameIdsMap;

		return _allowedClassNameIdsMap;
	}

	private Map<Long, Long[]> _getClassNameIdsMap() {
		if (_classNameIdsMap != null) {
			return _classNameIdsMap;
		}

		Map<Long, Long[]> classNameIdsMap = new HashMap<>();

		for (InfoItemClassDetails infoItemClassDetails :
				_infoItemServiceRegistry.getInfoItemClassDetails(
					DisplayPageInfoItemCapability.KEY)) {

			classNameIdsMap.put(
				PortalUtil.getClassNameId(infoItemClassDetails.getClassName()),
				_getInfoFormVariationIds(infoItemClassDetails));
		}

		_classNameIdsMap = classNameIdsMap;

		return _classNameIdsMap;
	}

	private Long[] _getInfoFormVariationIds(
		InfoItemClassDetails infoItemClassDetails) {

		InfoItemFormVariationsProvider<?> infoItemFormVariationsProvider =
			_infoItemServiceRegistry.getFirstInfoItemService(
				InfoItemFormVariationsProvider.class,
				infoItemClassDetails.getClassName());

		if (infoItemFormVariationsProvider == null) {
			return new Long[0];
		}

		return ListUtil.toArray(
			ListUtil.fromCollection(
				infoItemFormVariationsProvider.getInfoItemFormVariations(
					_themeDisplay.getScopeGroupId())),
			new Accessor<InfoItemFormVariation, Long>() {

				@Override
				public Long get(InfoItemFormVariation infoItemFormVariation) {
					return Long.valueOf(infoItemFormVariation.getKey());
				}

				@Override
				public Class<Long> getAttributeClass() {
					return Long.class;
				}

				@Override
				public Class<InfoItemFormVariation> getTypeClass() {
					return InfoItemFormVariation.class;
				}

			});
	}

	private OrderByComparator<Object> _getOrderByComparator() {
		boolean orderByAsc = false;

		if (Objects.equals(getOrderByType(), "asc")) {
			orderByAsc = true;
		}

		if (Objects.equals(getOrderByCol(), "create-date")) {
			return LayoutPageTemplateCollectionLayoutPageTemplateEntryCreateDateComparator.
				getInstance(orderByAsc);
		}
		else if (Objects.equals(getOrderByCol(), "modified-date")) {
			return LayoutPageTemplateCollectionLayoutPageTemplateEntryModifiedDateComparator.
				getInstance(orderByAsc);
		}
		else if (Objects.equals(getOrderByCol(), "name")) {
			return LayoutPageTemplateCollectionLayoutPageTemplateEntryNameComparator.
				getInstance(orderByAsc);
		}

		return null;
	}

	private boolean _isContentTypeInMap(
		Map<Long, Long[]> classNameIdsMap,
		LayoutPageTemplateEntry layoutPageTemplateEntry) {

		if ((layoutPageTemplateEntry.getClassNameId() == 0) ||
			!classNameIdsMap.containsKey(
				layoutPageTemplateEntry.getClassNameId())) {

			return false;
		}

		long classTypeId = LayoutPageTemplateEntryUtil.getClassTypeId(
			layoutPageTemplateEntry);
		Long[] classTypeIds = classNameIdsMap.get(
			layoutPageTemplateEntry.getClassNameId());

		if (((classTypeId == 0) && ArrayUtil.isEmpty(classTypeIds)) ||
			ArrayUtil.contains(classTypeIds, classTypeId)) {

			return true;
		}

		return false;
	}

	private static final long _ALL_LAYOUT_PAGE_TEMPLATE_COLLECTIONS_ID = -1;

	private Map<Long, Long[]> _allowedClassNameIdsMap;
	private Map<Long, Long[]> _classNameIdsMap;
	private SearchContainer<?> _displayPagesSearchContainer;
	private final HttpServletRequest _httpServletRequest;
	private final InfoItemServiceRegistry _infoItemServiceRegistry;
	private String _keywords;
	private Long _layoutPageTemplateCollectionId;
	private Long _layoutPageTemplateEntryId;
	private final LiferayPortletRequest _liferayPortletRequest;
	private final LiferayPortletResponse _liferayPortletResponse;
	private JSONArray _mappingTypesJSONArray;
	private String _orderByCol;
	private String _orderByType;
	private final ThemeDisplay _themeDisplay;

}