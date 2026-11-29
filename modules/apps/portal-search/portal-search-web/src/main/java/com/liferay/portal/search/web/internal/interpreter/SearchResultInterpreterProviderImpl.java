/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.web.internal.interpreter;

import com.liferay.portal.search.web.interpreter.SearchResultInterpreter;
import com.liferay.portal.search.web.interpreter.SearchResultInterpreterProvider;

import org.osgi.service.component.annotations.Component;

/**
 * @author Wade Cao
 */
@Component(service = SearchResultInterpreterProvider.class)
public class SearchResultInterpreterProviderImpl
	implements SearchResultInterpreterProvider {

	@Override
	public SearchResultInterpreter getSearchResultInterpreter(
		String portletName) {

		return _assetRendererSearchResultInterpreter;
	}

	private final AssetRendererSearchResultInterpreter
		_assetRendererSearchResultInterpreter =
			new AssetRendererSearchResultInterpreter();

}