/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.fragment.renderer;

import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.renderer.DefaultFragmentRendererContext;
import com.liferay.fragment.renderer.FragmentRenderer;
import com.liferay.fragment.renderer.FragmentRendererContext;
import com.liferay.fragment.renderer.FragmentRendererRegistry;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.petra.io.unsync.UnsyncStringWriter;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.license.util.App;
import com.liferay.portal.kernel.license.util.LicenseManagerUtil;
import com.liferay.portal.kernel.servlet.PipingServletResponse;
import com.liferay.site.cms.site.initializer.internal.display.context.ViewTasksDisplayContext;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Jan Brychta
 */
@Component(service = FragmentRenderer.class)
public class ViewTasksJSPSectionFragmentRenderer
	extends BaseJSPSectionFragmentRenderer<ViewTasksDisplayContext> {

	@Override
	public String getLabelKey() {
		return "tasks";
	}

	@Override
	public void render(
			FragmentRendererContext fragmentRendererContext,
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse)
		throws IOException {

		if (fragmentRendererContext.isDisablePortletRender() ||
			fragmentRendererContext.isIndexMode()) {

			return;
		}

		try {
			RequestDispatcher requestDispatcher =
				servletContext.getRequestDispatcher(getJSPPath());

			ViewTasksDisplayContext viewTasksDisplayContext = getDisplayContext(
				httpServletRequest);

			if (LicenseManagerUtil.isAppEnabled(App.CMP)) {
				_setCMPTasksHTML(
					viewTasksDisplayContext, httpServletRequest,
					httpServletResponse);
			}

			httpServletRequest.setAttribute(
				ViewTasksDisplayContext.class.getName(),
				viewTasksDisplayContext);

			requestDispatcher.include(httpServletRequest, httpServletResponse);
		}
		catch (IOException | RuntimeException exception) {
			throw exception;
		}
		catch (Exception exception) {
			throw new IOException(exception);
		}
	}

	@Override
	protected ViewTasksDisplayContext getDisplayContext(
		HttpServletRequest httpServletRequest) {

		return new ViewTasksDisplayContext(httpServletRequest);
	}

	@Override
	protected String getJSPPath() {
		return "/view_tasks.jsp";
	}

	private String _renderFragment(
			String key, HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse)
		throws Exception {

		FragmentRenderer fragmentRenderer =
			_fragmentRendererRegistry.getFragmentRenderer(key);

		if (fragmentRenderer == null) {
			return StringPool.BLANK;
		}

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.createFragmentEntryLink(0);

		UnsyncStringWriter unsyncStringWriter = new UnsyncStringWriter();

		fragmentRenderer.render(
			new DefaultFragmentRendererContext(fragmentEntryLink),
			httpServletRequest,
			new PipingServletResponse(httpServletResponse, unsyncStringWriter));

		return unsyncStringWriter.toString();
	}

	private void _setCMPTasksHTML(
			ViewTasksDisplayContext viewTasksDisplayContext,
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse)
		throws Exception {

		FragmentRenderer allTasksFragmentRenderer =
			_fragmentRendererRegistry.getFragmentRenderer(
				_FRAGMENT_RENDERER_KEY_ALL_TASKS);

		if (allTasksFragmentRenderer == null) {
			return;
		}

		viewTasksDisplayContext.setCMPTasksHTML(
			_renderFragment(
				_FRAGMENT_RENDERER_KEY_ALL_TASKS, httpServletRequest,
				httpServletResponse),
			_renderFragment(
				_FRAGMENT_RENDERER_KEY_PROJECT_TASKS, httpServletRequest,
				httpServletResponse),
			_renderFragment(
				_FRAGMENT_RENDERER_KEY_WORKFLOW_TASKS, httpServletRequest,
				httpServletResponse),
			_renderFragment(
				_FRAGMENT_RENDERER_KEY_WORKFLOW_TASKS_OVERVIEW,
				httpServletRequest, httpServletResponse));
	}

	private static final String _FRAGMENT_RENDERER_KEY_ALL_TASKS =
		ViewTasksJSPSectionFragmentRenderer._FRAGMENT_RENDERER_KEY_PREFIX +
			"ViewAllTasksJSPSectionFragmentRenderer";

	private static final String _FRAGMENT_RENDERER_KEY_PREFIX =
		"com.liferay.content.marketing.platform.web.internal.fragment." +
			"renderer.";

	private static final String _FRAGMENT_RENDERER_KEY_PROJECT_TASKS =
		_FRAGMENT_RENDERER_KEY_PREFIX +
			"ViewProjectTasksJSPSectionFragmentRenderer";

	private static final String _FRAGMENT_RENDERER_KEY_WORKFLOW_TASKS =
		_FRAGMENT_RENDERER_KEY_PREFIX +
			"ViewWorkflowTasksJSPSectionFragmentRenderer";

	private static final String _FRAGMENT_RENDERER_KEY_WORKFLOW_TASKS_OVERVIEW =
		_FRAGMENT_RENDERER_KEY_PREFIX +
			"WorkflowTasksOverviewComponentSectionFragmentRenderer";

	@Reference
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@Reference
	private FragmentRendererRegistry _fragmentRendererRegistry;

}