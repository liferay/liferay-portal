/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.cms.internal.resource.v1_0;

import com.liferay.headless.cms.dto.v1_0.AssetCreator;
import com.liferay.headless.cms.internal.odata.entity.v1_0.AssetCreatorEntityModel;
import com.liferay.headless.cms.resource.v1_0.AssetCreatorResource;
import com.liferay.object.constants.ObjectFolderConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.service.ObjectDefinitionService;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.search.BooleanClause;
import com.liferay.portal.kernel.search.BooleanClauseOccur;
import com.liferay.portal.kernel.search.BooleanQuery;
import com.liferay.portal.kernel.search.Field;
import com.liferay.portal.kernel.search.MatchAllQuery;
import com.liferay.portal.kernel.search.filter.BooleanFilter;
import com.liferay.portal.kernel.search.filter.Filter;
import com.liferay.portal.kernel.search.filter.TermsFilter;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.odata.entity.EntityModel;
import com.liferay.portal.search.aggregation.Aggregations;
import com.liferay.portal.search.aggregation.bucket.TermsAggregation;
import com.liferay.portal.search.aggregation.bucket.TermsAggregationResult;
import com.liferay.portal.search.searcher.SearchRequestBuilderFactory;
import com.liferay.portal.search.searcher.SearchResponse;
import com.liferay.portal.search.searcher.Searcher;
import com.liferay.portal.vulcan.pagination.Page;
import com.liferay.portal.vulcan.pagination.Pagination;
import com.liferay.site.cms.site.initializer.constants.CMSWorkflowConstants;

import jakarta.ws.rs.core.MultivaluedMap;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ServiceScope;

/**
 * @author David Reyes
 */
@Component(
	properties = "OSGI-INF/liferay/rest/v1_0/asset-creator.properties",
	scope = ServiceScope.PROTOTYPE, service = AssetCreatorResource.class
)
public class AssetCreatorResourceImpl extends BaseAssetCreatorResourceImpl {

	@Override
	public Page<AssetCreator> getAssetCreatorsPage(
			String search, Filter filter, Pagination pagination)
		throws Exception {

		if (contextUser.isGuestUser()) {
			throw new PrincipalException.MustBeAuthenticated(
				contextUser.getUserId());
		}

		List<AssetCreator> assetCreators = transform(
			_getCreatorUserIds(filter),
			userId -> {
				User user = _userLocalService.fetchUser(userId);

				if (user == null) {
					return null;
				}

				String fullName = StringUtil.toLowerCase(user.getFullName());

				if (Validator.isNotNull(search) &&
					!fullName.contains(StringUtil.toLowerCase(search))) {

					return null;
				}

				return new AssetCreator() {
					{
						setId(user::getUserId);
						setName(user::getFullName);
					}
				};
			});

		assetCreators.sort(Comparator.comparing(AssetCreator::getName));

		return Page.of(
			ListUtil.subList(
				assetCreators, pagination.getStartPosition(),
				pagination.getEndPosition()),
			pagination, assetCreators.size());
	}

	@Override
	public EntityModel getEntityModel(MultivaluedMap multivaluedMap) {
		return _entityModel;
	}

	private BooleanClause<?> _getBooleanClause(Filter filter) {
		BooleanQuery booleanQuery = new BooleanQuery();

		booleanQuery.add(new MatchAllQuery(), BooleanClauseOccur.MUST);

		BooleanFilter booleanFilter = new BooleanFilter();

		if (filter != null) {
			booleanFilter.add(filter, BooleanClauseOccur.MUST);
		}

		TermsFilter termsFilter = new TermsFilter("cms_section");

		termsFilter.addValues("contents", "files");

		booleanFilter.add(termsFilter, BooleanClauseOccur.MUST);

		booleanFilter.addRequiredTerm("rootDescendantNode", false);

		booleanQuery.setPreBooleanFilter(booleanFilter);

		return new BooleanClause<>(booleanQuery, BooleanClauseOccur.MUST);
	}

	private List<Long> _getCreatorUserIds(Filter filter) throws Exception {
		List<ObjectDefinition> objectDefinitions =
			_objectDefinitionService.getCMSObjectDefinitions(
				contextCompany.getCompanyId(),
				new String[] {
					ObjectFolderConstants.
						EXTERNAL_REFERENCE_CODE_CONTENT_STRUCTURES,
					ObjectFolderConstants.EXTERNAL_REFERENCE_CODE_FILE_TYPES
				});

		if (objectDefinitions.isEmpty()) {
			return Collections.emptyList();
		}

		String[] classNames = transformToArray(
			objectDefinitions, ObjectDefinition::getClassName, String.class);

		TermsAggregation termsAggregation = _aggregations.terms(
			"creators", Field.USER_ID);

		termsAggregation.setSize(10000);

		SearchResponse searchResponse = _searcher.search(
			_searchRequestBuilderFactory.builder(
			).addAggregation(
				termsAggregation
			).companyId(
				contextCompany.getCompanyId()
			).emptySearchEnabled(
				true
			).entryClassNames(
				classNames
			).modelIndexerClassNames(
				classNames
			).size(
				0
			).withSearchContext(
				searchContext -> {
					searchContext.setAttribute(
						Field.STATUS,
						ArrayUtil.toArray(CMSWorkflowConstants.STATUSES));
					searchContext.setBooleanClauses(
						new BooleanClause[] {_getBooleanClause(filter)});
					searchContext.setUserId(contextUser.getUserId());
				}
			).build());

		TermsAggregationResult termsAggregationResult =
			(TermsAggregationResult)searchResponse.getAggregationResult(
				"creators");

		if (termsAggregationResult == null) {
			return Collections.emptyList();
		}

		return transform(
			termsAggregationResult.getBuckets(),
			bucket -> GetterUtil.getLong(bucket.getKey()));
	}

	private static final EntityModel _entityModel =
		new AssetCreatorEntityModel();

	@Reference
	private Aggregations _aggregations;

	@Reference
	private ObjectDefinitionService _objectDefinitionService;

	@Reference
	private SearchRequestBuilderFactory _searchRequestBuilderFactory;

	@Reference
	private Searcher _searcher;

	@Reference
	private UserLocalService _userLocalService;

}