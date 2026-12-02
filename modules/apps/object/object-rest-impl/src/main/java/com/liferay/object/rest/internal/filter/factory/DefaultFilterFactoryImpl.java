/**
 * SPDX-FileCopyrightText: (c) 2023 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.rest.internal.filter.factory;

import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.field.business.type.ObjectFieldBusinessTypeRegistry;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.related.models.ObjectRelatedModelsPredicateProviderRegistry;
import com.liferay.object.rest.filter.factory.BaseFilterFactory;
import com.liferay.object.rest.filter.factory.FilterFactory;
import com.liferay.object.rest.internal.odata.filter.expression.PredicateExpressionVisitorImpl;
import com.liferay.object.rest.internal.odata.filter.expression.field.predicate.provider.AssigneeFieldPredicateProvider;
import com.liferay.object.rest.internal.odata.filter.expression.field.predicate.provider.FieldPredicateProvider;
import com.liferay.object.rest.internal.odata.filter.expression.field.predicate.provider.KeywordsFieldPredicateProvider;
import com.liferay.object.rest.internal.odata.filter.expression.field.predicate.provider.MultiselectPicklistFieldPredicateProvider;
import com.liferay.object.rest.internal.odata.filter.expression.field.predicate.provider.SystemDateFieldPredicateProvider;
import com.liferay.object.rest.internal.odata.filter.expression.field.predicate.provider.TaxonomyCategoryIdsFieldPredicateProvider;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.odata.entity.EntityModel;
import com.liferay.portal.odata.filter.expression.ExpressionVisitor;

import java.util.Map;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Marco Leo
 * @author Brian Wing Shun Chan
 */
@Component(
	property = "filter.factory.key=" + ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT,
	service = FilterFactory.class
)
public class DefaultFilterFactoryImpl
	extends BaseFilterFactory<Predicate> implements FilterFactory<Predicate> {

	@Override
	public ExpressionVisitor<Object> getExpressionVisitor(
		EntityModel entityModel, Long[] groupIds,
		ObjectDefinition objectDefinition) {

		return new PredicateExpressionVisitorImpl(
			entityModel, entityModelProvider, _fieldPredicateProviders,
			groupIds, objectDefinition, _objectFieldBusinessTypeRegistry,
			_objectFieldLocalService,
			_objectRelatedModelsPredicateProviderRegistry);
	}

	@Override
	public ExpressionVisitor<Object> getExpressionVisitor(
		EntityModel entityModel, ObjectDefinition objectDefinition) {

		return new PredicateExpressionVisitorImpl(
			entityModel, entityModelProvider, _fieldPredicateProviders,
			objectDefinition, _objectFieldBusinessTypeRegistry,
			_objectFieldLocalService,
			_objectRelatedModelsPredicateProviderRegistry);
	}

	@Activate
	protected void activate() {
		SystemDateFieldPredicateProvider systemDateFieldPredicateProvider =
			new SystemDateFieldPredicateProvider();

		_fieldPredicateProviders =
			HashMapBuilder.<String, FieldPredicateProvider>put(
				ObjectFieldConstants.BUSINESS_TYPE_ASSIGNEE,
				new AssigneeFieldPredicateProvider(
					_objectFieldLocalService, _portal, _userLocalService)
			).put(
				ObjectFieldConstants.BUSINESS_TYPE_MULTISELECT_PICKLIST,
				new MultiselectPicklistFieldPredicateProvider()
			).put(
				"dateCreated", systemDateFieldPredicateProvider
			).put(
				"dateModified", systemDateFieldPredicateProvider
			).put(
				"keywords",
				new KeywordsFieldPredicateProvider(_classNameLocalService)
			).put(
				"taxonomyCategoryIds",
				new TaxonomyCategoryIdsFieldPredicateProvider(
					_classNameLocalService)
			).build();
	}

	@Reference
	private ClassNameLocalService _classNameLocalService;

	private Map<String, FieldPredicateProvider> _fieldPredicateProviders;

	@Reference
	private ObjectFieldBusinessTypeRegistry _objectFieldBusinessTypeRegistry;

	@Reference
	private ObjectFieldLocalService _objectFieldLocalService;

	@Reference
	private ObjectRelatedModelsPredicateProviderRegistry
		_objectRelatedModelsPredicateProviderRegistry;

	@Reference
	private Portal _portal;

	@Reference
	private UserLocalService _userLocalService;

}