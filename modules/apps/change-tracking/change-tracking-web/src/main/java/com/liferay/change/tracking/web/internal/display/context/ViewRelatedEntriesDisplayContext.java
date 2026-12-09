/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.change.tracking.web.internal.display.context;

import com.liferay.change.tracking.constants.CTConstants;
import com.liferay.change.tracking.model.CTCollection;
import com.liferay.change.tracking.model.CTEntry;
import com.liferay.change.tracking.model.CTEntryTable;
import com.liferay.change.tracking.service.CTCollectionLocalService;
import com.liferay.change.tracking.service.CTEntryLocalService;
import com.liferay.change.tracking.spi.display.CTDisplayRendererRegistry;
import com.liferay.change.tracking.web.internal.constants.CTWebKeys;
import com.liferay.change.tracking.web.internal.security.permission.resource.CTCollectionPermission;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.SelectOption;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructure;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructureRel;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureRelLocalService;
import com.liferay.layout.util.structure.LayoutStructure;
import com.liferay.layout.util.structure.LayoutStructureItem;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.change.tracking.sql.CTSQLModeThreadLocal;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.BaseModel;
import com.liferay.portal.kernel.model.UserTable;
import com.liferay.portal.kernel.portlet.url.builder.PortletURLBuilder;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HtmlUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;

import jakarta.portlet.RenderRequest;
import jakarta.portlet.RenderResponse;
import jakarta.portlet.ResourceURL;

import jakarta.servlet.http.HttpServletRequest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author Samuel Trong Tran
 */
public class ViewRelatedEntriesDisplayContext {

	public ViewRelatedEntriesDisplayContext(
		CTCollectionLocalService ctCollectionLocalService,
		CTDisplayRendererRegistry ctDisplayRendererRegistry,
		CTEntryLocalService ctEntryLocalService,
		HttpServletRequest httpServletRequest,
		LayoutPageTemplateStructureLocalService
			layoutPageTemplateStructureLocalService,
		LayoutPageTemplateStructureRelLocalService
			layoutPageTemplateStructureRelLocalService,
		Portal portal, RenderRequest renderRequest,
		RenderResponse renderResponse, UserLocalService userLocalService) {

		_ctCollectionLocalService = ctCollectionLocalService;
		_ctDisplayRendererRegistry = ctDisplayRendererRegistry;
		_ctEntryLocalService = ctEntryLocalService;
		_httpServletRequest = httpServletRequest;
		_layoutPageTemplateStructureLocalService =
			layoutPageTemplateStructureLocalService;
		_layoutPageTemplateStructureRelLocalService =
			layoutPageTemplateStructureRelLocalService;
		_portal = portal;
		_renderRequest = renderRequest;
		_renderResponse = renderResponse;
		_userLocalService = userLocalService;

		_ctCollectionId = ParamUtil.getLong(renderRequest, "ctCollectionId");
		_ctEntryIds = StringUtil.split(
			ParamUtil.getString(httpServletRequest, "id"), 0L);
		_modelClassNameId = ParamUtil.getLong(
			renderRequest, "modelClassNameId");
		_modelClassPK = ParamUtil.getLong(renderRequest, "modelClassPK");
		_themeDisplay = (ThemeDisplay)httpServletRequest.getAttribute(
			WebKeys.THEME_DISPLAY);
	}

	public long getCTCollectionId() {
		return _ctCollectionId;
	}

	public <T extends BaseModel<T>> Map<String, Object> getReactData()
		throws Exception {

		Map<Long, List<CTEntry>> relatedCTEntriesMap =
			_getRelatedCTEntriesMap();

		Set<CTEntry> ctEntries = new HashSet<>();

		for (List<CTEntry> value : relatedCTEntriesMap.values()) {
			ctEntries.addAll(value);
		}

		JSONArray ctEntriesJSONArray = JSONFactoryUtil.createJSONArray();
		int nonsystemCTEntriesCount = 0;

		for (CTEntry ctEntry : ctEntries) {
			CTSQLModeThreadLocal.CTSQLMode ctSQLMode =
				_ctDisplayRendererRegistry.getCTSQLMode(
					_ctCollectionId, ctEntry);

			T ctModel = _ctDisplayRendererRegistry.fetchCTModel(
				_ctCollectionId, ctSQLMode, ctEntry.getModelClassNameId(),
				ctEntry.getModelClassPK());

			if (ctModel == null) {
				ctModel = _ctDisplayRendererRegistry.fetchCTModel(
					ctEntry.getModelClassNameId(), ctEntry.getModelClassPK());
			}

			if (!isShowHideable() &&
				_ctDisplayRendererRegistry.isHideable(
					ctModel, ctEntry.getModelClassNameId())) {

				continue;
			}

			if (!_ctDisplayRendererRegistry.isHideable(
					ctModel, ctEntry.getModelClassNameId())) {

				nonsystemCTEntriesCount++;
			}

			ResourceURL dataURL = _renderResponse.createResourceURL();

			dataURL.setResourceID("/change_tracking/get_entry_render_data");
			dataURL.setParameter(
				"ctEntryId", String.valueOf(ctEntry.getCtEntryId()));

			ctEntriesJSONArray.put(
				JSONUtil.put(
					"ctEntryId", ctEntry.getCtEntryId()
				).put(
					"dataURL", dataURL.toString()
				).put(
					"description",
					_ctDisplayRendererRegistry.getEntryDescription(
						_httpServletRequest, ctEntry)
				).put(
					"modelClassNameId", ctEntry.getModelClassNameId()
				).put(
					"modelClassPK", ctEntry.getModelClassPK()
				).put(
					"title",
					_ctDisplayRendererRegistry.getTitle(
						ctEntry.getCtCollectionId(), ctEntry,
						_themeDisplay.getLocale())
				).put(
					"userId", ctEntry.getUserId()
				));
		}

		long[] ctEntryIds = _getSelectedCTEntryIds();

		boolean showWarning = false;

		if ((ctEntryIds.length == 1) && (nonsystemCTEntriesCount > 1)) {
			showWarning = true;
		}

		return HashMapBuilder.<String, Object>put(
			"actionType",
			(String)_renderRequest.getAttribute(
				CTWebKeys.VIEW_RELATED_ENTRIES_ACTION_TYPE)
		).put(
			"ctEntriesJSONArray", ctEntriesJSONArray
		).put(
			"showWarning", showWarning
		).put(
			"spritemap", _themeDisplay.getPathThemeSpritemap()
		).put(
			"typeNames",
			DisplayContextUtil.getTypeNamesJSONObject(
				relatedCTEntriesMap.keySet(), _ctDisplayRendererRegistry,
				_themeDisplay)
		).put(
			"userInfo",
			DisplayContextUtil.getUserInfoJSONObject(
				CTEntryTable.INSTANCE.userId.eq(UserTable.INSTANCE.userId),
				CTEntryTable.INSTANCE, _themeDisplay, _userLocalService,
				_getPredicate(new ArrayList<>(ctEntries)))
		).build();
	}

	public String getRedirectURL() {
		String redirect = ParamUtil.getString(_renderRequest, "redirect");

		if (Validator.isNotNull(redirect)) {
			return redirect;
		}

		return PortletURLBuilder.createRenderURL(
			_renderResponse
		).setMVCRenderCommandName(
			"/change_tracking/view_changes"
		).setParameter(
			"ctCollectionId", _ctCollectionId
		).buildString();
	}

	public List<SelectOption> getSelectOptions() throws Exception {
		List<SelectOption> selectOptions = new ArrayList<>();

		List<CTCollection> ctCollections =
			_ctCollectionLocalService.getCTCollections(
				_themeDisplay.getCompanyId(),
				new int[] {
					WorkflowConstants.STATUS_DRAFT,
					WorkflowConstants.STATUS_INCOMPLETE
				},
				QueryUtil.ALL_POS, QueryUtil.ALL_POS, null);

		selectOptions.add(
			new SelectOption(
				LanguageUtil.get(_themeDisplay.getLocale(), "none"),
				StringPool.BLANK));

		for (CTCollection ctCollection : ctCollections) {
			if ((ctCollection.getCtCollectionId() == _ctCollectionId) ||
				!CTCollectionPermission.contains(
					PermissionThreadLocal.getPermissionChecker(), ctCollection,
					ActionKeys.UPDATE)) {

				continue;
			}

			selectOptions.add(
				new SelectOption(
					HtmlUtil.escape(ctCollection.getName()),
					String.valueOf(ctCollection.getCtCollectionId())));
		}

		return selectOptions;
	}

	public String getSubmitDiscardURL() {
		return PortletURLBuilder.createActionURL(
			_renderResponse
		).setActionName(
			"/change_tracking/discard_changes"
		).setRedirect(
			getRedirectURL()
		).setParameter(
			"ctCollectionId", _ctCollectionId
		).setParameter(
			"ctEntryIds", StringUtil.merge(_ctEntryIds)
		).setParameter(
			"modelClassNameId", _modelClassNameId
		).setParameter(
			"modelClassPK", _modelClassPK
		).buildString();
	}

	public String getSubmitMoveURL() {
		return PortletURLBuilder.createActionURL(
			_renderResponse
		).setActionName(
			"/change_tracking/move_changes"
		).setRedirect(
			getRedirectURL()
		).setParameter(
			"ctCollectionId", _ctCollectionId
		).setParameter(
			"ctEntryIds", StringUtil.merge(_ctEntryIds)
		).setParameter(
			"modelClassNameId", _modelClassNameId
		).setParameter(
			"modelClassPK", _modelClassPK
		).buildString();
	}

	public boolean isDiscardable() throws PortalException {
		Map<Long, List<CTEntry>> relatedCTEntriesMap =
			_getRelatedCTEntriesMap();

		for (CTEntry ctEntry :
				_ctEntryLocalService.getCTEntries(_getSelectedCTEntryIds())) {

			List<CTEntry> relatedCTEntries = relatedCTEntriesMap.get(
				ctEntry.getModelClassNameId());

			if ((relatedCTEntries == null) ||
				!relatedCTEntries.contains(ctEntry)) {

				return false;
			}
		}

		List<CTEntry> fragmentEntryLinkCTEntries = relatedCTEntriesMap.get(
			_portal.getClassNameId(FragmentEntryLink.class));

		if (fragmentEntryLinkCTEntries == null) {
			return true;
		}

		for (CTEntry ctEntry : fragmentEntryLinkCTEntries) {
			if ((ctEntry.getChangeType() ==
					CTConstants.CT_CHANGE_TYPE_ADDITION) &&
				_isReferencedByLayoutStructure(ctEntry, relatedCTEntriesMap)) {

				return false;
			}
		}

		return true;
	}

	public boolean isShowHideable() {
		return ParamUtil.getBoolean(_renderRequest, "showHideable");
	}

	private Predicate _getPredicate(List<CTEntry> ctEntries) {
		Predicate predicate = null;

		Long[] ctEntryIds = TransformUtil.transformToArray(
			ctEntries, ctEntry -> ctEntry.getCtEntryId(), Long.class);

		for (int i = 0; i < ctEntryIds.length; i += _BATCH_SIZE) {
			Long[] curCTEntryIds = Arrays.copyOfRange(
				ctEntryIds, i, Math.min(ctEntryIds.length, i + _BATCH_SIZE));

			predicate = Predicate.or(
				predicate, CTEntryTable.INSTANCE.ctEntryId.in(curCTEntryIds));
		}

		return predicate;
	}

	private Map<Long, List<CTEntry>> _getRelatedCTEntriesMap()
		throws PortalException {

		if (_relatedCTEntriesMap != null) {
			return _relatedCTEntriesMap;
		}

		_relatedCTEntriesMap = _ctCollectionLocalService.getRelatedCTEntriesMap(
			_ctCollectionId, _getSelectedCTEntryIds());

		return _relatedCTEntriesMap;
	}

	private long[] _getSelectedCTEntryIds() {
		List<Long> ctEntryIds = ListUtil.fromArray(_ctEntryIds);

		if ((_modelClassNameId > 0) && (_modelClassPK > 0)) {
			CTEntry ctEntry = _ctEntryLocalService.fetchCTEntry(
				_ctCollectionId, _modelClassNameId, _modelClassPK);

			if (ctEntry != null) {
				ctEntryIds.add(ctEntry.getCtEntryId());
			}
		}

		return ListUtil.toLongArray(ctEntryIds, GetterUtil::getLong);
	}

	private boolean _isReferencedByLayoutStructure(
		CTEntry fragmentEntryLinkCTEntry,
		Map<Long, List<CTEntry>> relatedCTEntriesMap) {

		FragmentEntryLink fragmentEntryLink =
			_ctDisplayRendererRegistry.fetchCTModel(
				_ctCollectionId,
				_ctDisplayRendererRegistry.getCTSQLMode(
					_ctCollectionId, fragmentEntryLinkCTEntry),
				fragmentEntryLinkCTEntry.getModelClassNameId(),
				fragmentEntryLinkCTEntry.getModelClassPK());

		if (fragmentEntryLink == null) {
			return false;
		}

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollectionId)) {

			LayoutPageTemplateStructure layoutPageTemplateStructure =
				_layoutPageTemplateStructureLocalService.
					fetchLayoutPageTemplateStructure(
						fragmentEntryLink.getGroupId(),
						fragmentEntryLink.getPlid());

			if (layoutPageTemplateStructure == null) {
				return false;
			}

			LayoutPageTemplateStructureRel layoutPageTemplateStructureRel =
				_layoutPageTemplateStructureRelLocalService.
					fetchLayoutPageTemplateStructureRel(
						layoutPageTemplateStructure.
							getLayoutPageTemplateStructureId(),
						fragmentEntryLink.getSegmentsExperienceId());

			if (layoutPageTemplateStructureRel == null) {
				return false;
			}

			long layoutPageTemplateStructureRelId =
				layoutPageTemplateStructureRel.
					getLayoutPageTemplateStructureRelId();

			if (ListUtil.exists(
					relatedCTEntriesMap.get(
						_portal.getClassNameId(
							LayoutPageTemplateStructureRel.class)),
					ctEntry ->
						ctEntry.getModelClassPK() ==
							layoutPageTemplateStructureRelId)) {

				return false;
			}

			LayoutStructure layoutStructure = LayoutStructure.of(
				layoutPageTemplateStructureRel.getData());

			LayoutStructureItem layoutStructureItem =
				layoutStructure.getLayoutStructureItemByFragmentEntryLinkId(
					fragmentEntryLink.getFragmentEntryLinkId());

			if (layoutStructureItem == null) {
				return false;
			}

			return true;
		}
	}

	private static final int _BATCH_SIZE = 1000;

	private final long _ctCollectionId;
	private final CTCollectionLocalService _ctCollectionLocalService;
	private final CTDisplayRendererRegistry _ctDisplayRendererRegistry;
	private final long[] _ctEntryIds;
	private final CTEntryLocalService _ctEntryLocalService;
	private final HttpServletRequest _httpServletRequest;
	private final LayoutPageTemplateStructureLocalService
		_layoutPageTemplateStructureLocalService;
	private final LayoutPageTemplateStructureRelLocalService
		_layoutPageTemplateStructureRelLocalService;
	private final long _modelClassNameId;
	private final long _modelClassPK;
	private final Portal _portal;
	private Map<Long, List<CTEntry>> _relatedCTEntriesMap;
	private final RenderRequest _renderRequest;
	private final RenderResponse _renderResponse;
	private final ThemeDisplay _themeDisplay;
	private final UserLocalService _userLocalService;

}