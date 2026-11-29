/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.test.util.mappings;

import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.search.internal.query.field.AssetTagNamesFieldQueryBuilderFactory;
import com.liferay.portal.search.internal.query.field.DescriptionFieldQueryBuilder;
import com.liferay.portal.search.internal.query.field.FieldQueryBuilderFactoryImpl;
import com.liferay.portal.search.internal.query.field.FieldQueryFactoryImpl;
import com.liferay.portal.search.internal.query.field.SubstringFieldQueryBuilder;
import com.liferay.portal.search.internal.query.field.TitleFieldQueryBuilder;
import com.liferay.portal.search.query.field.FieldQueryBuilderFactory;
import com.liferay.portal.search.query.field.FieldQueryFactory;
import com.liferay.portal.search.query.field.QueryPreProcessConfiguration;

import org.mockito.Mockito;

import org.osgi.framework.BundleContext;

/**
 * @author André de Oliveira
 */
public class LiferayFieldQueryFactoryFixture {

	public LiferayFieldQueryFactoryFixture() {
		_descriptionFieldQueryBuilder = createDescriptionFieldQueryBuilder();
		_substringFieldQueryBuilder = createSubstringFieldQueryBuilder();
		_titleFieldQueryBuilder = createTitleFieldQueryBuilder();

		FieldQueryBuilderFactoryImpl fieldQueryBuilderFactoryImpl =
			new FieldQueryBuilderFactoryImpl() {
				{
					descriptionFieldQueryBuilder =
						_descriptionFieldQueryBuilder;
					queryPreProcessConfiguration = Mockito.mock(
						QueryPreProcessConfiguration.class);
					substringFieldQueryBuilder = _substringFieldQueryBuilder;
					titleFieldQueryBuilder = _titleFieldQueryBuilder;
				}
			};

		AssetTagNamesFieldQueryBuilderFactory
			assetTagNamesFieldQueryBuilderFactory =
				new AssetTagNamesFieldQueryBuilderFactory() {
					{
						titleFieldQueryBuilder = _titleFieldQueryBuilder;
					}
				};

		ReflectionTestUtil.setFieldValue(
			_fieldQueryFactory, "_descriptionFieldQueryBuilder",
			_descriptionFieldQueryBuilder);

		BundleContext bundleContext = SystemBundleUtil.getBundleContext();

		bundleContext.registerService(
			FieldQueryBuilderFactory.class,
			assetTagNamesFieldQueryBuilderFactory, null);
		bundleContext.registerService(
			FieldQueryBuilderFactory.class, fieldQueryBuilderFactoryImpl, null);

		ReflectionTestUtil.invoke(
			_fieldQueryFactory, "activate",
			new Class<?>[] {BundleContext.class}, bundleContext);
	}

	public FieldQueryFactory getFieldQueryFactory() {
		return _fieldQueryFactory;
	}

	protected static DescriptionFieldQueryBuilder
		createDescriptionFieldQueryBuilder() {

		return new DescriptionFieldQueryBuilder();
	}

	protected static SubstringFieldQueryBuilder
		createSubstringFieldQueryBuilder() {

		return new SubstringFieldQueryBuilder();
	}

	protected static TitleFieldQueryBuilder createTitleFieldQueryBuilder() {
		return new TitleFieldQueryBuilder();
	}

	private final DescriptionFieldQueryBuilder _descriptionFieldQueryBuilder;
	private final FieldQueryFactory _fieldQueryFactory =
		new FieldQueryFactoryImpl();
	private final SubstringFieldQueryBuilder _substringFieldQueryBuilder;
	private final TitleFieldQueryBuilder _titleFieldQueryBuilder;

}