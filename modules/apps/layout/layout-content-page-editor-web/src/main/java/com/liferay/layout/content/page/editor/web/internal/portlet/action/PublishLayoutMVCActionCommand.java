/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.portlet.action;

import com.liferay.exportimport.kernel.staging.LayoutStagingUtil;
import com.liferay.layout.admin.kernel.model.LayoutTypePortletConstants;
import com.liferay.layout.constants.LayoutTypeSettingsConstants;
import com.liferay.layout.content.page.editor.constants.ContentPageEditorPortletKeys;
import com.liferay.layout.content.page.editor.web.internal.util.layout.structure.LayoutStructureUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutConstants;
import com.liferay.portal.kernel.model.LayoutRevision;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.search.IndexStatusManagerThreadLocal;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.LayoutRevisionLocalService;
import com.liferay.portal.kernel.service.LayoutService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextFactory;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.WorkflowDefinitionLinkLocalService;
import com.liferay.portal.kernel.service.permission.LayoutPermissionUtil;
import com.liferay.portal.kernel.servlet.MultiSessionMessages;
import com.liferay.portal.kernel.servlet.SessionMessages;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.kernel.workflow.WorkflowHandlerRegistryUtil;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;

import java.util.Collections;
import java.util.Date;
import java.util.Map;
import java.util.Set;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Pavel Savinov
 */
@Component(
	property = {
		"jakarta.portlet.name=" + ContentPageEditorPortletKeys.CONTENT_PAGE_EDITOR_PORTLET,
		"mvc.command.name=/layout_content_page_editor/publish_layout"
	},
	service = MVCActionCommand.class
)
public class PublishLayoutMVCActionCommand
	extends BaseContentPageEditorMVCActionCommand {

	@Override
	protected void doCommand(
			ActionRequest actionRequest, ActionResponse actionResponse)
		throws Exception {

		ThemeDisplay themeDisplay = (ThemeDisplay)actionRequest.getAttribute(
			WebKeys.THEME_DISPLAY);

		Layout draftLayout = _layoutLocalService.getLayout(
			themeDisplay.getPlid());

		if (!draftLayout.isDraftLayout()) {
			return;
		}

		Layout layout = _layoutLocalService.getLayout(draftLayout.getClassPK());

		LayoutPermissionUtil.checkLayoutUpdatePermission(
			themeDisplay.getPermissionChecker(), draftLayout);

		LayoutPermissionUtil.checkLayoutUpdatePermission(
			themeDisplay.getPermissionChecker(), layout);

		ServiceContext serviceContext = ServiceContextFactory.getInstance(
			actionRequest);

		_publishLayout(
			draftLayout, layout, serviceContext, themeDisplay.getUserId());

		String portletId = _portal.getPortletId(actionRequest);

		if (SessionMessages.contains(
				actionRequest,
				portletId.concat(
					SessionMessages.KEY_SUFFIX_HIDE_DEFAULT_SUCCESS_MESSAGE))) {

			SessionMessages.clear(actionRequest);
		}

		if (draftLayout.getLaunchSetId() > 0) {
			return;
		}

		MultiSessionMessages.add(actionRequest, "layoutPublished");
	}

	private void _cleanWidgetLayoutTypeSettings(
		UnicodeProperties typeSettingsUnicodeProperties) {

		typeSettingsUnicodeProperties.remove(
			LayoutConstants.CUSTOMIZABLE_LAYOUT);
		typeSettingsUnicodeProperties.remove(
			LayoutTypePortletConstants.LAYOUT_TEMPLATE_ID);

		Set<Map.Entry<String, String>> entrySet =
			typeSettingsUnicodeProperties.entrySet();

		entrySet.removeIf(
			entry -> {
				String key = entry.getKey();

				return key.startsWith("column-");
			});
	}

	private void _publishLayout(
			Layout draftLayout, Layout layout, ServiceContext serviceContext,
			long userId)
		throws Exception {

		if (draftLayout.getLaunchSetId() > 0) {
			_layoutLocalService.updateStatus(
				userId, draftLayout.getPlid(),
				WorkflowConstants.STATUS_READY_TO_PUBLISH, serviceContext);
		}
		else if (_workflowDefinitionLinkLocalService.hasWorkflowDefinitionLink(
					layout.getCompanyId(), layout.getGroupId(),
					Layout.class.getName())) {

			WorkflowHandlerRegistryUtil.startWorkflowInstance(
				layout.getCompanyId(), layout.getGroupId(), userId,
				Layout.class.getName(), layout.getPlid(), layout,
				serviceContext, Collections.emptyMap());

			layoutLockManager.unlock(draftLayout, userId);
		}
		else {
			UnicodeProperties originalTypeSettingsUnicodeProperties =
				layout.getTypeSettingsProperties();

			boolean indexReadOnly =
				IndexStatusManagerThreadLocal.isIndexReadOnly();

			IndexStatusManagerThreadLocal.setIndexReadOnly(true);

			try {
				_layoutService.copyLayoutContent(draftLayout, layout);
			}
			finally {
				IndexStatusManagerThreadLocal.setIndexReadOnly(indexReadOnly);
			}

			layout = _layoutLocalService.getLayout(layout.getPlid());

			LayoutStructureUtil.deleteMarkedForDeletionItems(
				draftLayout.getGroupId(), draftLayout.getPlid(), userId);

			draftLayout = _layoutLocalService.getLayout(draftLayout.getPlid());

			UnicodeProperties typeSettingsUnicodeProperties =
				draftLayout.getTypeSettingsProperties();

			typeSettingsUnicodeProperties.remove(
				LayoutTypeSettingsConstants.KEY_DESIGN_CONFIGURATION_MODIFIED);

			String portletLayoutPageTemplateEntryERC =
				layout.getPortletLayoutPageTemplateEntryERC();

			if (Validator.isNotNull(portletLayoutPageTemplateEntryERC)) {
				typeSettingsUnicodeProperties.setProperty(
					"portletLayoutPageTemplateEntryERC",
					portletLayoutPageTemplateEntryERC);
				typeSettingsUnicodeProperties.setProperty(
					"portletLayoutPageTemplateEntryScopeERC",
					layout.getPortletLayoutPageTemplateEntryScopeERC());
			}

			typeSettingsUnicodeProperties.put(
				LayoutTypeSettingsConstants.KEY_PUBLISHED,
				Boolean.TRUE.toString());

			_cleanWidgetLayoutTypeSettings(typeSettingsUnicodeProperties);

			draftLayout.setStatus(WorkflowConstants.STATUS_APPROVED);

			draftLayout = _layoutLocalService.updateLayout(draftLayout);

			UnicodeProperties updatedTypeSettingsUnicodeProperties =
				layout.getTypeSettingsProperties();

			String markdownEnabled = originalTypeSettingsUnicodeProperties.get(
				LayoutTypeSettingsConstants.KEY_MARKDOWN_ENABLED);

			if (markdownEnabled != null) {
				updatedTypeSettingsUnicodeProperties.put(
					LayoutTypeSettingsConstants.KEY_MARKDOWN_ENABLED,
					markdownEnabled);
			}

			String sitemapChangefreq =
				originalTypeSettingsUnicodeProperties.get(
					LayoutTypePortletConstants.SITEMAP_CHANGEFREQ);

			if (sitemapChangefreq != null) {
				updatedTypeSettingsUnicodeProperties.put(
					LayoutTypePortletConstants.SITEMAP_CHANGEFREQ,
					sitemapChangefreq);
			}

			String sitemapInclude = originalTypeSettingsUnicodeProperties.get(
				LayoutTypePortletConstants.SITEMAP_INCLUDE);

			if (sitemapInclude != null) {
				updatedTypeSettingsUnicodeProperties.put(
					LayoutTypePortletConstants.SITEMAP_INCLUDE, sitemapInclude);
			}

			String sitemapPriority = originalTypeSettingsUnicodeProperties.get(
				LayoutTypePortletConstants.SITEMAP_PRIORITY);

			if (sitemapPriority != null) {
				updatedTypeSettingsUnicodeProperties.put(
					LayoutTypePortletConstants.SITEMAP_PRIORITY,
					sitemapPriority);
			}

			_cleanWidgetLayoutTypeSettings(
				updatedTypeSettingsUnicodeProperties);

			layout.setType(draftLayout.getType());
			layout.setPortletLayoutPageTemplateEntryERC(null);
			layout.setPortletLayoutPageTemplateEntryScopeERC(null);

			User user = _userLocalService.getUser(userId);

			layout.setStatus(WorkflowConstants.STATUS_APPROVED);
			layout.setStatusByUserId(user.getUserId());
			layout.setStatusByUserName(user.getFullName());
			layout.setStatusDate(serviceContext.getModifiedDate(new Date()));

			layout = _layoutLocalService.updateLayout(layout);

			_updateLayoutRevision(layout, serviceContext);
		}
	}

	private void _updateLayoutRevision(
			Layout layout, ServiceContext serviceContext)
		throws Exception {

		LayoutRevision layoutRevision = LayoutStagingUtil.getLayoutRevision(
			layout);

		if (layoutRevision == null) {
			return;
		}

		_layoutRevisionLocalService.updateLayoutRevision(
			serviceContext.getUserId(), layoutRevision.getLayoutRevisionId(),
			layoutRevision.getLayoutBranchId(), layoutRevision.getName(),
			layoutRevision.getTitle(), layoutRevision.getDescription(),
			layoutRevision.getKeywords(), layoutRevision.getRobots(),
			layoutRevision.getTypeSettings(), layoutRevision.getIconImage(),
			layoutRevision.getIconImageId(), layoutRevision.getThemeId(),
			layoutRevision.getColorSchemeId(), layoutRevision.getCss(),
			serviceContext);
	}

	@Reference
	private LayoutLocalService _layoutLocalService;

	@Reference
	private LayoutRevisionLocalService _layoutRevisionLocalService;

	@Reference
	private LayoutService _layoutService;

	@Reference
	private Portal _portal;

	@Reference
	private UserLocalService _userLocalService;

	@Reference
	private WorkflowDefinitionLinkLocalService
		_workflowDefinitionLinkLocalService;

}