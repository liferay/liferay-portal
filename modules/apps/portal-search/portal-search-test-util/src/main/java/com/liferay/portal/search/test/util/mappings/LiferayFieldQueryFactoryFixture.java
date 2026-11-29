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

	private final DescriptionFieldQueryBuilder _descriptionFieldQueryBuilder =
		new DescriptionFieldQueryBuilder();
	private final FieldQueryFactory _fieldQueryFactory =
		new FieldQueryFactoryImpl();
	private final SubstringFieldQueryBuilder _substringFieldQueryBuilder =
		new SubstringFieldQueryBuilder();
	private final TitleFieldQueryBuilder _titleFieldQueryBuilder =
		new TitleFieldQueryBuilder();

}