/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.rest.internal.odata.filter.expression.field.predicate.provider;

import com.liferay.asset.entry.rel.model.AssetEntryAssetCategoryRelTable;
import com.liferay.asset.kernel.model.AssetEntryTable;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.odata.filter.expression.field.predicate.provider.FieldPredicateProvider;
import com.liferay.object.rest.internal.util.BinaryExpressionConverterUtil;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.sql.dsl.Column;
import com.liferay.petra.sql.dsl.DSLQueryFactoryUtil;
import com.liferay.petra.sql.dsl.expression.Expression;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.odata.filter.expression.BinaryExpression;

import java.util.List;
import java.util.function.Function;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Alejandro Tardín
 */
@Component(
	property = "field.predicate.provider.key=taxonomyCategoryIds",
	service = FieldPredicateProvider.class
)
public class TaxonomyCategoryIdsFieldPredicateProvider
	implements FieldPredicateProvider {

	@Override
	public Predicate getBinaryExpressionPredicate(
		Object left, ObjectDefinition objectDefinition,
		Function<String, Column<?, ?>> objectDefinitionColumnSupplier,
		BinaryExpression.Operation operation, Object right) {

		return _getTaxonomyCategoryIdsPredicate(
			objectDefinition, objectDefinitionColumnSupplier,
			BinaryExpressionConverterUtil.getExpressionPredicate(
				AssetEntryAssetCategoryRelTable.INSTANCE.assetCategoryId,
				operation, (Long)right));
	}

	@Override
	public Predicate getContainsPredicate(
		String fieldName, Object fieldValue, ObjectDefinition objectDefinition,
		Function<String, Column<?, ?>> objectDefinitionColumnSupplier) {

		throw new UnsupportedOperationException(
			"Unsupported method getContainsPredicate for taxonomyCategoryIds");
	}

	@Override
	public Predicate getInPredicate(
		Object left, ObjectDefinition objectDefinition,
		Function<String, Column<?, ?>> objectDefinitionColumnSupplier,
		List<Object> rights) {

		return _getTaxonomyCategoryIdsPredicate(
			objectDefinition, objectDefinitionColumnSupplier,
			AssetEntryAssetCategoryRelTable.INSTANCE.assetCategoryId.in(
				TransformUtil.transformToArray(
					rights, assetCategoryId -> (Long)assetCategoryId,
					Long.class)));
	}

	@Override
	public Predicate getIsNotEmptyPredicate(
		String fieldName, ObjectDefinition objectDefinition,
		Function<String, Column<?, ?>> objectDefinitionColumnSupplier) {

		return _getTaxonomyCategoryIdsPredicate(
			objectDefinition, objectDefinitionColumnSupplier, null);
	}

	@Override
	public Predicate getStartsWithPredicate(
		String fieldName, Object fieldValue, ObjectDefinition objectDefinition,
		Function<String, Column<?, ?>> objectDefinitionColumnSupplier) {

		throw new UnsupportedOperationException(
			"Unsupported method getStartsWithPredicate for " +
				"taxonomyCategoryIds");
	}

	private Predicate _getClassNameIdPredicate(
		ObjectDefinition objectDefinition) {

		return AssetEntryTable.INSTANCE.classNameId.eq(
			_classNameLocalService.getClassNameId(
				objectDefinition.getClassName()));
	}

	private Predicate _getTaxonomyCategoryIdsPredicate(
		ObjectDefinition objectDefinition,
		Function<String, Column<?, ?>> objectDefinitionColumnSupplier,
		Expression<Boolean> valueExpression) {

		Column<?, ?> column = objectDefinitionColumnSupplier.apply("id");

		return column.in(
			DSLQueryFactoryUtil.select(
				AssetEntryTable.INSTANCE.classPK
			).from(
				AssetEntryTable.INSTANCE
			).innerJoinON(
				AssetEntryAssetCategoryRelTable.INSTANCE,
				AssetEntryTable.INSTANCE.entryId.eq(
					AssetEntryAssetCategoryRelTable.INSTANCE.assetEntryId
				).and(
					valueExpression
				).and(
					_getClassNameIdPredicate(objectDefinition)
				)
			));
	}

	@Reference
	private ClassNameLocalService _classNameLocalService;

}