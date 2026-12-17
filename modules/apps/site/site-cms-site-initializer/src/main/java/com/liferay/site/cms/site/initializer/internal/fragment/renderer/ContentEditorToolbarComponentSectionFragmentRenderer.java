/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.fragment.renderer;

import com.liferay.fragment.renderer.FragmentRenderer;
import com.liferay.fragment.renderer.FragmentRendererContext;
import com.liferay.layout.display.page.LayoutDisplayPageObjectProvider;
import com.liferay.layout.display.page.constants.LayoutDisplayPageWebKeys;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.service.WorkflowDefinitionLinkLocalService;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.DateUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.site.cms.site.initializer.internal.util.InfoItemUtil;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

import java.util.Date;
import java.util.Map;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Sandro Chinea
 */
@Component(service = FragmentRenderer.class)
public class ContentEditorToolbarComponentSectionFragmentRenderer
	extends BaseComponentSectionFragmentRenderer {

	@Override
	public String getCollectionKey() {
		return "content-editor";
	}

	@Override
	public void render(
			FragmentRendererContext fragmentRendererContext,
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse)
		throws IOException {

		String layoutMode = ParamUtil.getString(
			httpServletRequest, "p_l_mode", Constants.VIEW);

		if (Objects.equals(layoutMode, Constants.READ)) {
			return;
		}

		super.render(
			fragmentRendererContext, httpServletRequest, httpServletResponse);
	}

	@Override
	protected String getComponentName() {
		return "ContentEditorToolbar";
	}

	@Override
	protected String getLabelKey() {
		return "content-editor-management-bar";
	}

	@Override
	protected Map<String, Object> getProps(
		FragmentRendererContext fragmentRendererContext,
		HttpServletRequest httpServletRequest) {

		HashMapBuilder.HashMapWrapper<String, Object> hashMapWrapper =
			HashMapBuilder.<String, Object>put(
				"backURL",
				PortalUtil.escapeRedirect(
					ParamUtil.getString(httpServletRequest, "redirect"))
			).put(
				"groupId", InfoItemUtil.getGroupId(httpServletRequest)
			);

		LayoutDisplayPageObjectProvider<?> layoutDisplayPageObjectProvider =
			(LayoutDisplayPageObjectProvider<?>)httpServletRequest.getAttribute(
				LayoutDisplayPageWebKeys.LAYOUT_DISPLAY_PAGE_OBJECT_PROVIDER);

		if (layoutDisplayPageObjectProvider == null) {
			return hashMapWrapper.build();
		}

		Object displayObject =
			layoutDisplayPageObjectProvider.getDisplayObject();

		if (!(displayObject instanceof ObjectEntry)) {
			return hashMapWrapper.build();
		}

		ObjectEntry objectEntry = (ObjectEntry)displayObject;

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.fetchObjectDefinition(
				objectEntry.getObjectDefinitionId());

		ThemeDisplay themeDisplay =
			(ThemeDisplay)httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		String title = _getTitle(
			layoutDisplayPageObjectProvider, objectDefinition, themeDisplay);

		return hashMapWrapper.put(
			"defaultLanguageId",
			() -> LocaleUtil.toLanguageId(
				PortalUtil.getSiteDefaultLocale(objectEntry.getGroupId()))
		).put(
			"displayDate",
			() -> {
				String restoredDisplayDate =
					InfoItemUtil.getRestoredInfoFieldValue(
						httpServletRequest, "ObjectEntry_displayDate");

				if (restoredDisplayDate != null) {
					return restoredDisplayDate;
				}

				Date displayDate = objectEntry.getDisplayDate();

				if (displayDate == null) {
					return null;
				}

				return DateUtil.getDate(
					displayDate, "yyyy-MM-dd'T'HH:mm", themeDisplay.getLocale(),
					themeDisplay.getTimeZone());
			}
		).put(
			"externalReferenceCode", objectEntry.getExternalReferenceCode()
		).put(
			"getPreviewDataURL",
			StringBundler.concat(
				themeDisplay.getPortalURL(), themeDisplay.getPathMain(),
				"/cms/get_preview_data?objectEntryId=",
				objectEntry.getObjectEntryId())
		).put(
			"hasUpdatePermission",
			() -> {
				ModelResourcePermission<ObjectEntry> modelResourcePermission =
					_objectEntryService.getModelResourcePermission(
						objectEntry.getObjectDefinitionId());

				return modelResourcePermission.contains(
					themeDisplay.getPermissionChecker(), objectEntry,
					ActionKeys.UPDATE);
			}
		).put(
			"hasWorkflow",
			() -> {
				if (objectDefinition == null) {
					return null;
				}

				return _workflowDefinitionLinkLocalService.
					hasWorkflowDefinitionLink(
						themeDisplay.getCompanyId(),
						InfoItemUtil.getGroupId(httpServletRequest),
						objectDefinition.getClassName());
			}
		).put(
			"headerTitle",
			() -> {
				Layout layout = themeDisplay.getLayout();

				LayoutPageTemplateEntry layoutPageTemplateEntry =
					_layoutPageTemplateEntryLocalService.
						fetchLayoutPageTemplateEntryByPlid(layout.getPlid());

				String layoutPageTemplateEntryKey =
					layoutPageTemplateEntry.getLayoutPageTemplateEntryKey();

				if (layoutPageTemplateEntryKey.startsWith(
						"LFR_CMS_TRANSLATION_")) {

					return language.format(
						themeDisplay.getLocale(), "translate-x", title);
				}

				if (Objects.equals(
						Constants.ADD,
						ParamUtil.getString(
							httpServletRequest, Constants.CMD))) {

					return language.format(
						themeDisplay.getLocale(), "new-x", title);
				}

				return language.format(
					themeDisplay.getLocale(), "edit-x", title);
			}
		).put(
			"isNew",
			Objects.equals(
				Constants.ADD,
				ParamUtil.getString(httpServletRequest, Constants.CMD))
		).put(
			"objectDefinitionName",
			() -> {
				if (objectDefinition == null) {
					return null;
				}

				return objectDefinition.getName();
			}
		).put(
			"objectFields",
			() -> {
				if (objectDefinition == null) {
					return null;
				}

				return JSONUtil.toJSONArray(
					_objectFieldLocalService.getObjectFields(
						objectDefinition.getObjectDefinitionId()),
					objectField -> {
						if (objectField.isMetadata()) {
							return null;
						}

						return JSONUtil.put(
							"businessType", objectField.getBusinessType()
						).put(
							"label",
							objectField.getLabel(themeDisplay.getLocale())
						).put(
							"localized", objectField.isLocalized()
						).put(
							"name", objectField.getName()
						);
					});
			}
		).put(
			"title", title
		).put(
			"type",
			() -> {
				if (objectDefinition == null) {
					return null;
				}

				return objectDefinition.getLabel(themeDisplay.getLocale());
			}
		).build();
	}

	private String _getTitle(
		LayoutDisplayPageObjectProvider<?> layoutDisplayPageObjectProvider,
		ObjectDefinition objectDefinition, ThemeDisplay themeDisplay) {

		String title = layoutDisplayPageObjectProvider.getTitle(
			themeDisplay.getLocale());

		if (Validator.isNull(title)) {
			return objectDefinition.getLabel(themeDisplay.getLocale());
		}

		return title;
	}

	@Reference
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Reference
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Reference
	private ObjectEntryService _objectEntryService;

	@Reference
	private ObjectFieldLocalService _objectFieldLocalService;

	@Reference
	private WorkflowDefinitionLinkLocalService
		_workflowDefinitionLinkLocalService;

}