/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.fragment.renderer;

import com.liferay.fragment.renderer.FragmentRenderer;
import com.liferay.fragment.renderer.FragmentRendererContext;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.entry.folder.util.ObjectEntryFolderUtil;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.service.ObjectEntryFolderLocalService;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermissionRegistryUtil;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.site.cms.site.initializer.internal.util.PermissionUtil;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Patrick Yeo
 */
@Component(service = FragmentRenderer.class)
public class PermissionsComponentSectionFragmentRenderer
	extends BaseComponentSectionFragmentRenderer {

	@Override
	public String getCollectionKey() {
		return "sections";
	}

	@Override
	public void render(
			FragmentRendererContext fragmentRendererContext,
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse)
		throws IOException {

		ThemeDisplay themeDisplay =
			(ThemeDisplay)httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		if (!FeatureFlagManagerUtil.isEnabled(
				themeDisplay.getCompanyId(), "LPD-114063")) {

			return;
		}

		if (!fragmentRendererContext.isViewMode() ||
			(ParamUtil.getLong(httpServletRequest, "classPK") > 0)) {

			super.render(
				fragmentRendererContext, httpServletRequest,
				httpServletResponse);

			return;
		}

		try {
			httpServletResponse.sendRedirect(
				_portal.getLayoutFullURL(
					_layoutLocalService.getLayoutByFriendlyURL(
						themeDisplay.getScopeGroupId(), false, "/home"),
					themeDisplay));
		}
		catch (PortalException portalException) {
			throw new IOException(portalException);
		}
	}

	@Override
	protected String getComponentName() {
		return "Permissions";
	}

	@Override
	protected String getLabelKey() {
		return "permissions";
	}

	@Override
	protected Map<String, Object> getProps(
			FragmentRendererContext fragmentRendererContext,
			HttpServletRequest httpServletRequest)
		throws Exception {

		String className = ParamUtil.getString(httpServletRequest, "className");

		ModelResourcePermission<?> modelResourcePermission =
			ModelResourcePermissionRegistryUtil.getModelResourcePermission(
				className);

		if (modelResourcePermission == null) {
			throw new PrincipalException();
		}

		ThemeDisplay themeDisplay =
			(ThemeDisplay)httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		long classPK = ParamUtil.getLong(httpServletRequest, "classPK");

		modelResourcePermission.check(
			themeDisplay.getPermissionChecker(), classPK,
			ActionKeys.PERMISSIONS);

		return HashMapBuilder.<String, Object>put(
			"actions",
			() -> {
				if (!Objects.equals(
						className, ObjectEntryFolder.class.getName())) {

					return Collections.emptyMap();
				}

				return PermissionUtil.getActionsMap(
					httpServletRequest, themeDisplay);
			}
		).put(
			"backURL",
			_portal.escapeRedirect(
				ParamUtil.getString(httpServletRequest, "redirect"))
		).put(
			"classExternalReferenceCode",
			() -> {
				if (!Objects.equals(
						className, ObjectEntryFolder.class.getName())) {

					return StringPool.BLANK;
				}

				ObjectEntryFolder objectEntryFolder =
					_objectEntryFolderLocalService.getObjectEntryFolder(
						classPK);

				return objectEntryFolder.getExternalReferenceCode();
			}
		).put(
			"className", className
		).put(
			"classPK", classPK
		).put(
			"defaultSections", _getDefaultSections(className, classPK)
		).put(
			"roles",
			() -> {
				if (!Objects.equals(
						className, ObjectEntryFolder.class.getName())) {

					return new Map[0];
				}

				return PermissionUtil.getRoles(themeDisplay);
			}
		).build();
	}

	private List<String> _getDefaultSections(String className, long classPK) {
		if (!Objects.equals(className, ObjectEntryFolder.class.getName())) {
			return Collections.emptyList();
		}

		ObjectEntryFolder rootObjectEntryFolder =
			_objectEntryFolderLocalService.fetchObjectEntryFolder(
				ObjectEntryFolderUtil.getRootObjectEntryFolderId(classPK));

		if (rootObjectEntryFolder == null) {
			return ListUtil.fromArray("subfolders");
		}

		if (Objects.equals(
				rootObjectEntryFolder.getExternalReferenceCode(),
				ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS)) {

			return ListUtil.fromArray("subfolders", "contents");
		}

		if (Objects.equals(
				rootObjectEntryFolder.getExternalReferenceCode(),
				ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_FILES)) {

			return ListUtil.fromArray("subfolders", "files");
		}

		return ListUtil.fromArray("subfolders");
	}

	@Reference
	private LayoutLocalService _layoutLocalService;

	@Reference
	private ObjectEntryFolderLocalService _objectEntryFolderLocalService;

	@Reference
	private Portal _portal;

}