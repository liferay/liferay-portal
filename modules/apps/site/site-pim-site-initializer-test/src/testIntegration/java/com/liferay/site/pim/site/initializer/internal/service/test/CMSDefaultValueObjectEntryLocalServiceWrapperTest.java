/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.pim.site.initializer.internal.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.batch.engine.test.util.BatchEngineTestUtil;
import com.liferay.depot.model.DepotEntry;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.rest.filter.factory.FilterFactory;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryFolderLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.FeatureFlags;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.site.cms.site.initializer.util.CMSDefaultValueUtil;
import com.liferay.site.pim.site.initializer.constants.PIMObjectDefinitionConstants;
import com.liferay.site.pim.site.initializer.test.util.PIMTestUtil;

import java.io.Serializable;

import java.util.Map;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Stefano Motta
 */
@FeatureFlags(
	featureFlags = {@FeatureFlag("LPD-96666"), @FeatureFlag("LPD-112761")}
)
@RunWith(Arquillian.class)
public class CMSDefaultValueObjectEntryLocalServiceWrapperTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@AfterClass
	public static void tearDownClass() throws Exception {
		PIMTestUtil.deleteBasicProductObjectDefinitionTree();
	}

	@Before
	public void setUp() throws Exception {
		BatchEngineTestUtil.processBatchEngineUnits(
			"com.liferay.site.initializer.cms",
			CMSDefaultValueObjectEntryLocalServiceWrapperTest.class,
			new String[] {
				".com.liferay.site.initializer.cms.internal.batch.03.object." +
					"definition"
			});

		PIMTestUtil.getOrAddGroup();

		_depotEntry = PIMTestUtil.addSpaceDepotEntry();

		ObjectEntryFolder productsObjectEntryFolder =
			_objectEntryFolderLocalService.
				getObjectEntryFolderByExternalReferenceCode(
					ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_PRODUCTS,
					_depotEntry.getGroupId(), TestPropsValues.getCompanyId());

		_objectEntryFolder =
			_objectEntryFolderLocalService.addObjectEntryFolder(
				RandomTestUtil.randomString(), _depotEntry.getGroupId(),
				TestPropsValues.getUserId(),
				productsObjectEntryFolder.getObjectEntryFolderId(),
				StringPool.BLANK,
				HashMapBuilder.put(
					LocaleUtil.getDefault(), RandomTestUtil.randomString()
				).build(),
				RandomTestUtil.randomString(),
				ServiceContextTestUtil.getServiceContext(
					_depotEntry.getGroupId()));
	}

	@Test
	public void testAddObjectEntry() throws Exception {
		CMSDefaultValueUtil.addOrUpdateObjectEntry(
			JSONUtil.putAll(
				JSONUtil.put(
					"name", "description"
				).put(
					"type", "RichText"
				).put(
					"value",
					JSONUtil.put(
						"en_US", "Description"
					).put(
						"es_ES", "Descripción"
					)
				),
				JSONUtil.put(
					"name", "title"
				).put(
					"type", "Text"
				).put(
					"value",
					JSONUtil.put(
						"en_US", "Title"
					).put(
						"es_ES", "Título"
					)
				)),
			_filterFactory, _objectEntryFolder, TestPropsValues.getUserId());

		Map<String, Serializable> values = _addPIMBasicProductValues(
			HashMapBuilder.<String, Serializable>put(
				"sku", RandomTestUtil.randomString()
			).build());

		Assert.assertEquals(
			HashMapBuilder.put(
				"en_US", "Description"
			).put(
				"es_ES", "Descripción"
			).build(),
			values.get("description_i18n"));
		Assert.assertEquals(
			HashMapBuilder.put(
				"en_US", "Title"
			).put(
				"es_ES", "Título"
			).build(),
			values.get("title_i18n"));

		values = _addPIMBasicProductValues(
			HashMapBuilder.<String, Serializable>put(
				"sku", RandomTestUtil.randomString()
			).put(
				"title_i18n",
				HashMapBuilder.put(
					"en_US", "Own title"
				).build()
			).build());

		Assert.assertEquals(
			HashMapBuilder.put(
				"en_US", "Description"
			).put(
				"es_ES", "Descripción"
			).build(),
			values.get("description_i18n"));
		Assert.assertEquals(
			HashMapBuilder.put(
				"en_US", "Own title"
			).build(),
			values.get("title_i18n"));
	}

	private Map<String, Serializable> _addPIMBasicProductValues(
			Map<String, Serializable> values)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					PIMObjectDefinitionConstants.
						EXTERNAL_REFERENCE_CODE_BASIC_PRODUCT,
					TestPropsValues.getCompanyId());

		ObjectEntry objectEntry = _objectEntryLocalService.addObjectEntry(
			_depotEntry.getGroupId(), TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			_objectEntryFolder.getObjectEntryFolderId(),
			LocaleUtil.toLanguageId(LocaleUtil.US), values,
			ServiceContextTestUtil.getServiceContext(_depotEntry.getGroupId()));

		return objectEntry.getValues();
	}

	private DepotEntry _depotEntry;

	@Inject(
		filter = "filter.factory.key=" + ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT
	)
	private FilterFactory<Predicate> _filterFactory;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	private ObjectEntryFolder _objectEntryFolder;

	@Inject
	private ObjectEntryFolderLocalService _objectEntryFolderLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

}