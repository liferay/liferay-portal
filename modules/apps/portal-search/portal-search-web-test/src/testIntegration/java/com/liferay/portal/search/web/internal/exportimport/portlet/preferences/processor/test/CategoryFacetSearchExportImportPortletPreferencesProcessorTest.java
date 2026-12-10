/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.web.internal.exportimport.portlet.preferences.processor.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.service.AssetVocabularyLocalServiceUtil;
import com.liferay.asset.test.util.AssetTestUtil;
import com.liferay.exportimport.kernel.lar.ExportImportThreadLocal;
import com.liferay.exportimport.kernel.lar.PortletDataContext;
import com.liferay.exportimport.portlet.preferences.processor.ExportImportPortletPreferencesProcessor;
import com.liferay.exportimport.test.util.ExportImportTestUtil;
import com.liferay.layout.exporter.PortletPreferencesPortletConfigurationExporter;
import com.liferay.layout.importer.PortletPreferencesPortletConfigurationImporter;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.portlet.PortletPreferencesFactoryUtil;
import com.liferay.portal.kernel.service.GroupLocalServiceUtil;
import com.liferay.portal.kernel.service.LayoutLocalServiceUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.search.test.util.exportimport.BaseExportImportPortletPreferencesProcessorTestCase;
import com.liferay.portal.search.web.internal.category.facet.constants.CategoryFacetPortletKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.portlet.PortletPreferences;

import java.io.File;

import java.util.HashMap;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Gustavo Lima
 * @author Joshua Cords
 */
@RunWith(Arquillian.class)
public class CategoryFacetSearchExportImportPortletPreferencesProcessorTest
	extends BaseExportImportPortletPreferencesProcessorTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		UserTestUtil.setUser(TestPropsValues.getUser());

		_group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypePortletLayout(
			_group.getGroupId());

		LayoutTestUtil.addPortletToLayout(
			TestPropsValues.getUserId(), layout,
			CategoryFacetPortletKeys.CATEGORY_FACET, "column-1",
			new HashMap<String, String[]>());

		_portletDataContextExport =
			ExportImportTestUtil.getExportPortletDataContext(
				_group.getCompanyId(), _group.getGroupId(),
				new HashMap<String, String[]>(), null, null);

		_portletDataContextExport.setPlid(layout.getPlid());
		_portletDataContextExport.setPortletId(
			CategoryFacetPortletKeys.CATEGORY_FACET);

		_portletDataContextImport =
			ExportImportTestUtil.getImportPortletDataContext(
				_group.getGroupId());

		_portletDataContextImport.setPlid(layout.getPlid());
		_portletDataContextImport.setPortletId(
			CategoryFacetPortletKeys.CATEGORY_FACET);

		_portletPreferences =
			PortletPreferencesFactoryUtil.getStrictPortletSetup(
				layout, CategoryFacetPortletKeys.CATEGORY_FACET);
	}

	@Test
	@TestInfo("LPD-108488")
	public void testExportImportWithCompanyGroupAssetVocabulary()
		throws Exception {

		Group companyGroup = GroupLocalServiceUtil.getCompanyGroup(
			_group.getCompanyId());

		_assetVocabulary = AssetTestUtil.addVocabulary(
			companyGroup.getGroupId());

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		String portletId = LayoutTestUtil.addPortletToLayout(
			layout, CategoryFacetPortletKeys.CATEGORY_FACET,
			HashMapBuilder.put(
				"groupVocabularyExternalReferenceCodes",
				new String[] {
					companyGroup.getExternalReferenceCode() + "&&" +
						_assetVocabulary.getExternalReferenceCode()
				}
			).build());

		ExportImportThreadLocal.setPortletStagingInProcess(true);

		Map<String, Object> portletConfiguration =
			_portletPreferencesPortletConfigurationExporter.
				getPortletConfiguration(layout.getPlid(), portletId);

		Assert.assertEquals(
			companyGroup.getExternalReferenceCode() + "&&" +
				_assetVocabulary.getExternalReferenceCode(),
			portletConfiguration.get("groupVocabularyExternalReferenceCodes"));

		Layout importedLayout = LayoutTestUtil.addTypePortletLayout(_group);

		_portletPreferencesPortletConfigurationImporter.
			importPortletConfiguration(
				importedLayout.getPlid(), portletId, portletConfiguration);

		PortletPreferences portletPreferences =
			LayoutTestUtil.getPortletPreferences(importedLayout, portletId);

		Assert.assertEquals(
			companyGroup.getExternalReferenceCode() + "&&" +
				_assetVocabulary.getExternalReferenceCode(),
			portletPreferences.getValue(
				"groupVocabularyExternalReferenceCodes", ""));

		ExportImportThreadLocal.setPortletStagingInProcess(false);
	}

	@Test
	@TestInfo("LPD-120544")
	public void testImportContentPageCategoryFacetWithOtherSiteAssetVocabulary()
		throws Exception {

		Group otherGroup = GroupTestUtil.addGroup();

		AssetVocabulary assetVocabulary = AssetTestUtil.addVocabulary(
			otherGroup.getGroupId());

		String groupVocabularyExternalReferenceCodes =
			otherGroup.getExternalReferenceCode() + "&&" +
				assetVocabulary.getExternalReferenceCode();

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		String portletId = _addCategoryFacetToContentLayout(
			groupVocabularyExternalReferenceCodes, layout);

		Group targetGroup = GroupTestUtil.addGroup();

		_addAssetVocabulary(
			assetVocabulary.getExternalReferenceCode(),
			targetGroup.getGroupId());

		Layout importedLayout = _exportImportLayout(targetGroup, layout);

		Assert.assertEquals(
			groupVocabularyExternalReferenceCodes,
			_getGroupVocabularyExternalReferenceCodes(
				importedLayout, portletId));
	}

	@Test
	@TestInfo("LPD-120544")
	public void testImportContentPageCategoryFacetWithSameSiteAssetVocabulary()
		throws Exception {

		AssetVocabulary assetVocabulary = AssetTestUtil.addVocabulary(
			_group.getGroupId());

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		String portletId = _addCategoryFacetToContentLayout(
			_group.getExternalReferenceCode() + "&&" +
				assetVocabulary.getExternalReferenceCode(),
			layout);

		Group targetGroup = GroupTestUtil.addGroup();

		_addAssetVocabulary(
			assetVocabulary.getExternalReferenceCode(),
			targetGroup.getGroupId());

		Layout importedLayout = _exportImportLayout(targetGroup, layout);

		Assert.assertEquals(
			targetGroup.getExternalReferenceCode() + "&&" +
				assetVocabulary.getExternalReferenceCode(),
			_getGroupVocabularyExternalReferenceCodes(
				importedLayout, portletId));
	}

	@Test
	public void testProcessAssetVocabularyIdWithMissingReference()
		throws Exception {

		AssetVocabulary assetVocabulary = AssetTestUtil.addVocabulary(
			_group.getGroupId());

		_setCategoryFacetPortletPreferences(assetVocabulary);

		PortletPreferences exportedPortletPreferences =
			_exportImportPortletPreferencesProcessor.
				processExportPortletPreferences(
					_portletDataContextExport, _portletPreferences);

		String exportedGroupVocabularyExternalReferenceCodes =
			exportedPortletPreferences.getValue(
				"groupVocabularyExternalReferenceCodes", "");

		Assert.assertEquals(
			StringBundler.concat(
				assetVocabulary.getExternalReferenceCode(), StringPool.POUND,
				_group.getGroupId(), StringPool.POUND,
				_group.getExternalReferenceCode()),
			exportedGroupVocabularyExternalReferenceCodes);

		AssetVocabularyLocalServiceUtil.deleteVocabulary(
			assetVocabulary.getVocabularyId());

		_assertImportedPortletPreference(
			assetVocabulary, exportedPortletPreferences);
	}

	@Test
	public void testProcessAssetVocabularyIdWithReference() throws Exception {
		AssetVocabulary assetVocabulary = AssetTestUtil.addVocabulary(
			_group.getGroupId());

		_setCategoryFacetPortletPreferences(assetVocabulary);

		PortletPreferences exportedPortletPreferences =
			_exportImportPortletPreferencesProcessor.
				processExportPortletPreferences(
					_portletDataContextExport, _portletPreferences);

		String exportedGroupVocabularyExternalReferenceCodes =
			exportedPortletPreferences.getValue(
				"groupVocabularyExternalReferenceCodes", "");

		Assert.assertEquals(
			StringBundler.concat(
				assetVocabulary.getExternalReferenceCode(), StringPool.POUND,
				_group.getGroupId(), StringPool.POUND,
				_group.getExternalReferenceCode()),
			exportedGroupVocabularyExternalReferenceCodes);

		_assertImportedPortletPreference(
			assetVocabulary, exportedPortletPreferences);
	}

	@Test
	public void testProcessAssetVocabularyIdWithReplacedReference()
		throws Exception {

		AssetVocabulary assetVocabulary = AssetTestUtil.addVocabulary(
			_group.getGroupId());

		_setCategoryFacetPortletPreferences(assetVocabulary);

		PortletPreferences exportedPortletPreferences =
			_exportImportPortletPreferencesProcessor.
				processExportPortletPreferences(
					_portletDataContextExport, _portletPreferences);

		String exportedGroupVocabularyExternalReferenceCodes =
			exportedPortletPreferences.getValue(
				"groupVocabularyExternalReferenceCodes", "");

		Assert.assertEquals(
			StringBundler.concat(
				assetVocabulary.getExternalReferenceCode(), StringPool.POUND,
				_group.getGroupId(), StringPool.POUND,
				_group.getExternalReferenceCode()),
			exportedGroupVocabularyExternalReferenceCodes);

		AssetVocabularyLocalServiceUtil.deleteVocabulary(
			assetVocabulary.getVocabularyId());

		AssetVocabulary importedAssetVocabulary = AssetTestUtil.addVocabulary(
			_group.getGroupId());

		importedAssetVocabulary.setExternalReferenceCode(
			exportedGroupVocabularyExternalReferenceCodes.substring(
				0,
				exportedGroupVocabularyExternalReferenceCodes.indexOf(
					CharPool.POUND)));

		importedAssetVocabulary =
			AssetVocabularyLocalServiceUtil.updateAssetVocabulary(
				importedAssetVocabulary);

		_assertImportedPortletPreference(
			importedAssetVocabulary, exportedPortletPreferences);
	}

	@Test
	public void testProcessLegacyAssetVocabularyIdWithReplacedReference()
		throws Exception {

		AssetVocabulary assetVocabulary = AssetTestUtil.addVocabulary(
			_group.getGroupId());

		_setCategoryFacetPortletPreferences(assetVocabulary);

		PortletPreferences exportedPortletPreferences =
			_exportImportPortletPreferencesProcessor.
				processExportPortletPreferences(
					_portletDataContextExport, _portletPreferences);

		String exportedGroupVocabularyExternalReferenceCodes =
			exportedPortletPreferences.getValue(
				"groupVocabularyExternalReferenceCodes", "");

		_portletPreferences.setValue(
			"vocabularyIds",
			_portletPreferences.getValue(
				"groupVocabularyExternalReferenceCodes", ""));

		_portletPreferences.reset("groupVocabularyExternalReferenceCodes");

		AssetVocabularyLocalServiceUtil.deleteVocabulary(
			assetVocabulary.getVocabularyId());

		AssetVocabulary importedAssetVocabulary = AssetTestUtil.addVocabulary(
			_group.getGroupId());

		importedAssetVocabulary.setExternalReferenceCode(
			exportedGroupVocabularyExternalReferenceCodes.substring(
				0,
				exportedGroupVocabularyExternalReferenceCodes.indexOf(
					CharPool.POUND)));

		importedAssetVocabulary =
			AssetVocabularyLocalServiceUtil.updateAssetVocabulary(
				importedAssetVocabulary);

		_assertImportedPortletPreference(
			importedAssetVocabulary, exportedPortletPreferences);
	}

	@Override
	protected ExportImportPortletPreferencesProcessor
		getExportImportPortletPreferencesProcessor() {

		return _exportImportPortletPreferencesProcessor;
	}

	private void _addAssetVocabulary(String externalReferenceCode, long groupId)
		throws Exception {

		AssetVocabulary assetVocabulary = AssetTestUtil.addVocabulary(groupId);

		assetVocabulary.setExternalReferenceCode(externalReferenceCode);

		AssetVocabularyLocalServiceUtil.updateAssetVocabulary(assetVocabulary);
	}

	private String _addCategoryFacetToContentLayout(
			String groupVocabularyExternalReferenceCodes, Layout layout)
		throws Exception {

		String instanceId = JSONUtil.getValueAsString(
			ContentLayoutTestUtil.addPortletToLayout(
				layout, CategoryFacetPortletKeys.CATEGORY_FACET),
			"JSONObject/fragmentEntryLink", "JSONObject/editableValues",
			"Object/instanceId");

		String portletId = PortletIdCodec.encode(
			CategoryFacetPortletKeys.CATEGORY_FACET, instanceId);

		PortletPreferences portletPreferences =
			PortletPreferencesFactoryUtil.getStrictPortletSetup(
				layout, portletId);

		portletPreferences.setValue(
			"groupVocabularyExternalReferenceCodes",
			groupVocabularyExternalReferenceCodes);

		portletPreferences.store();

		return portletId;
	}

	private void _assertImportedPortletPreference(
			AssetVocabulary assetVocabulary,
			PortletPreferences exportedPortletPreferences)
		throws Exception {

		_portletDataContextImport.setImportDataRootElement(
			_portletDataContextExport.getExportDataRootElement());

		PortletPreferences importedPortletPreferences =
			_exportImportPortletPreferencesProcessor.
				processImportPortletPreferences(
					_portletDataContextImport, exportedPortletPreferences);

		String importedGroupVocabularyExternalReferenceCodes =
			importedPortletPreferences.getValue(
				"groupVocabularyExternalReferenceCodes", "");

		Assert.assertEquals(
			_group.getExternalReferenceCode() + "&&" +
				assetVocabulary.getExternalReferenceCode(),
			importedGroupVocabularyExternalReferenceCodes);
	}

	private Layout _exportImportLayout(Group group, Layout layout)
		throws Exception {

		File larFile = ExportImportTestUtil.exportLayoutsAsFile(_group, layout);

		ExportImportTestUtil.assertBackgroundTaskSuccessful(
			ExportImportTestUtil.importLayoutsInBackground(group, larFile));

		return LayoutLocalServiceUtil.getLayoutByUuidAndGroupId(
			layout.getUuid(), group.getGroupId(), false);
	}

	private String _getGroupVocabularyExternalReferenceCodes(
			Layout layout, String portletId)
		throws Exception {

		PortletPreferences portletPreferences =
			LayoutTestUtil.getPortletPreferences(layout, portletId);

		return portletPreferences.getValue(
			"groupVocabularyExternalReferenceCodes", "");
	}

	private void _setCategoryFacetPortletPreferences(
			AssetVocabulary assetVocabulary)
		throws Exception {

		_portletPreferences.setValue(
			"groupVocabularyExternalReferenceCodes",
			_group.getExternalReferenceCode() + "&&" +
				assetVocabulary.getExternalReferenceCode());

		_portletPreferences.store();
	}

	@DeleteAfterTestRun
	private AssetVocabulary _assetVocabulary;

	@Inject(
		filter = "jakarta.portlet.name=" + CategoryFacetPortletKeys.CATEGORY_FACET
	)
	private ExportImportPortletPreferencesProcessor
		_exportImportPortletPreferencesProcessor;

	@DeleteAfterTestRun
	private Group _group;

	private PortletDataContext _portletDataContextExport;
	private PortletDataContext _portletDataContextImport;
	private PortletPreferences _portletPreferences;

	@Inject
	private PortletPreferencesPortletConfigurationExporter
		_portletPreferencesPortletConfigurationExporter;

	@Inject
	private PortletPreferencesPortletConfigurationImporter
		_portletPreferencesPortletConfigurationImporter;

}