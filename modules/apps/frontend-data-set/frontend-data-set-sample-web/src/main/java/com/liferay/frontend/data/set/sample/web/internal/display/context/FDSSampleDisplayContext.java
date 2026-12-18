/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.frontend.data.set.sample.web.internal.display.context;

import com.liferay.client.extension.constants.ClientExtensionEntryConstants;
import com.liferay.client.extension.type.FDSVisualizationModeCET;
import com.liferay.client.extension.type.manager.CETManager;
import com.liferay.frontend.data.set.sample.web.internal.display.context.helper.FDSRequestHelper;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.CreationMenu;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.CreationMenuBuilder;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.DropdownItemBuilder;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.DropdownItemListBuilder;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.vulcan.pagination.Pagination;

import jakarta.portlet.RenderResponse;

import jakarta.servlet.http.HttpServletRequest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @author Javier Gamarra
 * @author Javier de Arcos
 */
public class FDSSampleDisplayContext {

	public FDSSampleDisplayContext(
		CETManager cetManager, HttpServletRequest httpServletRequest,
		RenderResponse renderResponse) {

		_cetManager = cetManager;
		_renderResponse = renderResponse;

		_fdsRequestHelper = new FDSRequestHelper(httpServletRequest);
	}

	public String getAPIURL() {
		return "/o/c/fdssamples?sort=title:asc";
	}

	public CreationMenu getCreationMenu() throws Exception {
		return CreationMenuBuilder.addPrimaryDropdownItem(
			DropdownItemBuilder.putData(
				"id", "singleItemGroup"
			).setDropdownItems(
				DropdownItemListBuilder.add(
					DropdownItemBuilder.putData(
						"id", "newEntry"
					).setHref(
						"#"
					).setLabel(
						LanguageUtil.get(
							_fdsRequestHelper.getRequest(), "new-entry")
					).setTarget(
						"link"
					).build()
				).build()
			).setLabel(
				LanguageUtil.get(_fdsRequestHelper.getRequest(), "more")
			).setType(
				"contextual"
			).build()
		).build();
	}

	public Map<String, Object> getEmptyState() {
		return HashMapBuilder.<String, Object>put(
			"filtered",
			JSONUtil.put(
				"search",
				JSONUtil.put(
					"description",
					LanguageUtil.get(
						_fdsRequestHelper.getRequest(), "custom-description")
				).put(
					"symbol", "empty-state"
				).put(
					"title",
					LanguageUtil.get(
						_fdsRequestHelper.getRequest(), "custom-title")
				))
		).build();
	}

	public Map<String, Object> getFDSVisualizationModeCETAdditionalProps()
		throws Exception {

		List<Map<String, Object>> fdsVisualizationModeCETs = new ArrayList<>();

		for (FDSVisualizationModeCET fdsVisualizationModeCET :
				_getFDSVisualizationModeCETs()) {

			fdsVisualizationModeCETs.add(
				HashMapBuilder.<String, Object>put(
					"externalReferenceCode",
					fdsVisualizationModeCET.getExternalReferenceCode()
				).put(
					"icon", fdsVisualizationModeCET.getIcon()
				).put(
					"label",
					fdsVisualizationModeCET.getName(
						_fdsRequestHelper.getLocale())
				).put(
					"url", fdsVisualizationModeCET.getURL()
				).build());
		}

		return HashMapBuilder.<String, Object>put(
			"fdsVisualizationModeCETs", fdsVisualizationModeCETs
		).build();
	}

	// The visualization modes the developer deployed, which are not read only,
	// and the read only ones of the samples, whose external reference codes
	// share a prefix. A new sample needs no change here.

	private List<FDSVisualizationModeCET> _getFDSVisualizationModeCETs()
		throws Exception {

		List<FDSVisualizationModeCET> fdsVisualizationModeCETs =
			(List)_cetManager.getCETs(
				CompanyThreadLocal.getCompanyId(), null,
				ClientExtensionEntryConstants.TYPE_FDS_VISUALIZATION_MODE,
				Pagination.of(QueryUtil.ALL_POS, QueryUtil.ALL_POS), null);

		List<FDSVisualizationModeCET> filteredFDSVisualizationModeCETs =
			new ArrayList<>();

		for (FDSVisualizationModeCET fdsVisualizationModeCET :
				fdsVisualizationModeCETs) {

			if (fdsVisualizationModeCET.isReadOnly() &&
				!StringUtil.startsWith(
					fdsVisualizationModeCET.getExternalReferenceCode(),
					_SAMPLE_EXTERNAL_REFERENCE_CODE_PREFIX)) {

				continue;
			}

			filteredFDSVisualizationModeCETs.add(fdsVisualizationModeCET);
		}

		return filteredFDSVisualizationModeCETs;
	}

	private static final String _SAMPLE_EXTERNAL_REFERENCE_CODE_PREFIX =
		"LXC:liferay-sample-fds-visualization-mode";

	private final CETManager _cetManager;
	private final FDSRequestHelper _fdsRequestHelper;
	private final RenderResponse _renderResponse;

}