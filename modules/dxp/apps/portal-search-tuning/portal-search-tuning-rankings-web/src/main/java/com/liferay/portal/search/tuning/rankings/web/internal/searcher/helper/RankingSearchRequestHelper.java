/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.tuning.rankings.web.internal.searcher.helper;

import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.search.filter.ComplexQueryPart;
import com.liferay.portal.search.query.IdsQuery;
import com.liferay.portal.search.query.QueriesUtil;
import com.liferay.portal.search.query.Query;
import com.liferay.portal.search.searcher.SearchRequestBuilder;
import com.liferay.portal.search.tuning.rankings.helper.RankingHelper;
import com.liferay.portal.search.tuning.rankings.index.Ranking;

import java.util.List;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author André de Oliveira
 */
@Component(service = RankingSearchRequestHelper.class)
public class RankingSearchRequestHelper {

	public void contribute(
		SearchRequestBuilder searchRequestBuilder, Ranking ranking) {

		List<ComplexQueryPart> complexQueryParts =
			_getPinnedDocumentIdsQueryParts(ranking);

		ComplexQueryPart complexQueryPart = _getHiddenDocumentIdsQueryPart(
			ranking);

		if (complexQueryPart != null) {
			complexQueryParts.add(complexQueryPart);
		}

		complexQueryParts.forEach(searchRequestBuilder::addComplexQueryPart);
	}

	@Reference
	protected RankingHelper rankingHelper;

	private ComplexQueryPart _getHiddenDocumentIdsQueryPart(Ranking ranking) {
		List<String> ids = ranking.getHiddenDocumentIds();

		if (ids.isEmpty()) {
			return null;
		}

		return new ComplexQueryPart.Builder(
		).additive(
			true
		).query(
			_getIdsQuery(ids)
		).occur(
			"must_not"
		).build();
	}

	private IdsQuery _getIdsQuery(List<String> ids) {
		if (ids.isEmpty()) {
			return null;
		}

		IdsQuery idsQuery = QueriesUtil.ids();

		idsQuery.addIds(
			ArrayUtil.toStringArray(rankingHelper.translateDocumentIds(ids)));

		return idsQuery;
	}

	private IdsQuery _getIdsQuery(Ranking.Pin pin, int size) {
		IdsQuery idsQuery = QueriesUtil.ids();

		String id = rankingHelper.getDocumentId(pin.getDocumentId());

		if (!Validator.isBlank(id)) {
			idsQuery.addIds(id);

			idsQuery.setBoost((size - pin.getPosition()) * 10000F);
		}

		return idsQuery;
	}

	private ComplexQueryPart _getPinIdsQueryPart(Query query) {
		return new ComplexQueryPart.Builder(
		).additive(
			true
		).query(
			query
		).occur(
			"should"
		).build();
	}

	private List<ComplexQueryPart> _getPinnedDocumentIdsQueryParts(
		Ranking ranking) {

		List<Ranking.Pin> pins = ranking.getPins();

		return TransformUtil.transform(
			pins, pin -> _getPinIdsQueryPart(_getIdsQuery(pin, pins.size())));
	}

}