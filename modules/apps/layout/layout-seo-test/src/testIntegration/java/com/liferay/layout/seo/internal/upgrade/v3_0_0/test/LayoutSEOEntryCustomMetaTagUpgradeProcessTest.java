/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.internal.upgrade.v3_0_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.change.tracking.model.CTCollection;
import com.liferay.change.tracking.service.CTCollectionLocalService;
import com.liferay.change.tracking.service.CTCollectionService;
import com.liferay.change.tracking.test.util.BaseCTUpgradeProcessTestCase;
import com.liferay.dynamic.data.mapping.model.DDMForm;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.model.LocalizedValue;
import com.liferay.dynamic.data.mapping.model.UnlocalizedValue;
import com.liferay.dynamic.data.mapping.model.Value;
import com.liferay.dynamic.data.mapping.service.DDMStructureLocalService;
import com.liferay.dynamic.data.mapping.storage.DDMFormFieldValue;
import com.liferay.dynamic.data.mapping.storage.DDMFormValues;
import com.liferay.dynamic.data.mapping.storage.DDMStorageEngineManager;
import com.liferay.dynamic.data.mapping.test.util.DDMFormValuesTestUtil;
import com.liferay.dynamic.data.mapping.util.DefaultDDMStructureHelper;
import com.liferay.layout.seo.model.LayoutSEOEntry;
import com.liferay.layout.seo.model.LayoutSEOEntryCustomMetaTag;
import com.liferay.layout.seo.service.LayoutSEOEntryLocalService;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.cache.MultiVMPool;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.dao.db.DB;
import com.liferay.portal.kernel.dao.db.DBInspector;
import com.liferay.portal.kernel.dao.db.DBManagerUtil;
import com.liferay.portal.kernel.dao.jdbc.DataAccess;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.change.tracking.CTModel;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.change.tracking.CTService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.upgrade.UpgradeException;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.portal.upgrade.test.util.UpgradeTestUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;

import org.junit.After;
import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Eudaldo Alonso
 */
@RunWith(Arquillian.class)
public class LayoutSEOEntryCustomMetaTagUpgradeProcessTest
	extends BaseCTUpgradeProcessTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@BeforeClass
	public static void setUpClass() throws Exception {
		_db = DBManagerUtil.getDB();

		_addDDMStorageIdColumn();
	}

	@AfterClass
	public static void tearDownClass() throws Exception {
		_dropDDMStorageIdColumn();
	}

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId());

		serviceContext.setAddGroupPermissions(true);
		serviceContext.setAddGuestPermissions(true);
		serviceContext.setScopeGroupId(_group.getGroupId());

		Group companyGroup = _groupLocalService.getCompanyGroup(
			TestPropsValues.getCompanyId());

		Class<?> clazz = getClass();

		_defaultDDMStructureHelper.addDDMStructures(
			TestPropsValues.getUserId(), companyGroup.getGroupId(),
			_classNameLocalService.getClassNameId(LayoutSEOEntry.class),
			clazz.getClassLoader(),
			"com/liferay/layout/seo/internal/upgrade/v3_0_0/test/dependencies" +
				"/custom-meta-tags-structure.xml",
			serviceContext);

		_ddmStructure = _ddmStructureLocalService.getStructure(
			companyGroup.getGroupId(),
			_classNameLocalService.getClassNameId(
				LayoutSEOEntry.class.getName()),
			"custom-meta-tags");

		_ddmStorageId = _ddmStorageEngineManager.create(
			companyGroup.getCompanyId(), _ddmStructure.getStructureId(),
			_createDDMFormValues(_ddmStructure.getDDMForm()), serviceContext);
	}

	@After
	public void tearDown() throws Exception {
		_db.runSQL("update LayoutSEOEntry set DDMStorageId = 0");

		_multiVMPool.clear();
	}

	@Test
	public void testUpgrade() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		LayoutSEOEntry layoutSEOEntry =
			_layoutSEOEntryLocalService.updateLayoutSEOEntry(
				layout.getUserId(), layout.getGroupId(),
				layout.isPrivateLayout(), layout.getLayoutId(), false,
				Collections.emptyMap(),
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

		_updateDDMStorageId(
			_ddmStorageId, layoutSEOEntry.getLayoutSEOEntryId());

		runUpgrade();

		Assert.assertNull(
			_ddmStructureLocalService.fetchStructure(
				_ddmStructure.getStructureId()));

		List<LayoutSEOEntryCustomMetaTag> layoutSEOEntryCustomMetaTags =
			_layoutSEOEntryLocalService.getLayoutSEOEntryCustomMetaTags(
				layoutSEOEntry.getGroupId(),
				layoutSEOEntry.getLayoutSEOEntryId());

		Assert.assertFalse(layoutSEOEntryCustomMetaTags.isEmpty());

		LayoutSEOEntryCustomMetaTag firstLayoutSEOEntryCustomMetaTag =
			layoutSEOEntryCustomMetaTags.get(0);

		Assert.assertEquals(
			"property1", firstLayoutSEOEntryCustomMetaTag.getProperty());
		Assert.assertEquals(
			"content1",
			firstLayoutSEOEntryCustomMetaTag.getContent(
				LocaleUtil.getSiteDefault()));
		Assert.assertEquals(
			"contenido1",
			firstLayoutSEOEntryCustomMetaTag.getContent(LocaleUtil.SPAIN));

		LayoutSEOEntryCustomMetaTag secondLayoutSEOEntryCustomMetaTag =
			layoutSEOEntryCustomMetaTags.get(1);

		Assert.assertEquals(
			"property2", secondLayoutSEOEntryCustomMetaTag.getProperty());
		Assert.assertEquals(
			"content2",
			secondLayoutSEOEntryCustomMetaTag.getContent(
				LocaleUtil.getSiteDefault()));
		Assert.assertEquals(
			"contenido2",
			secondLayoutSEOEntryCustomMetaTag.getContent(LocaleUtil.SPAIN));

		Assert.assertEquals(
			layoutSEOEntryCustomMetaTags.toString(), 2,
			layoutSEOEntryCustomMetaTags.size());
	}

	@Test
	public void testUpgradeWithDDMStorageClearedInPublication()
		throws Exception {

		LayoutSEOEntry layoutSEOEntry = _addLayoutSEOEntry();

		_updateDDMStorageId(
			_ddmStorageId, layoutSEOEntry.getLayoutSEOEntryId());

		CTCollection ctCollection = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_updateLayoutSEOEntry(layoutSEOEntry);
		}

		Assert.assertEquals(
			1,
			_getCount(
				StringBundler.concat(
					"select count(*) from LayoutSEOEntry where ctCollectionId ",
					"= ", ctCollection.getCtCollectionId(),
					" and (DDMStorageId is null or DDMStorageId = 0)")));

		runUpgrade();

		_assertLayoutSEOEntryCustomMetaTags(
			layoutSEOEntry, "property1", "property2");

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_assertLayoutSEOEntryCustomMetaTags(layoutSEOEntry);
		}

		_ctCollectionService.publishCTCollection(
			TestPropsValues.getUserId(), ctCollection.getCtCollectionId());

		_assertLayoutSEOEntryCustomMetaTags(layoutSEOEntry);
	}

	@Test
	public void testUpgradeWithDDMStorageInInProgressPublication()
		throws Exception {

		CTCollection ctCollection = _addCTCollection();

		long ddmStorageId = 0;
		LayoutSEOEntry layoutSEOEntry = null;

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			layoutSEOEntry = _addLayoutSEOEntry();

			ddmStorageId = _ddmStorageEngineManager.create(
				TestPropsValues.getCompanyId(), _ddmStructure.getStructureId(),
				_createDDMFormValues(
					_ddmStructure.getDDMForm(), "property3",
					RandomTestUtil.randomString()),
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));
		}

		_updateDDMStorageId(ddmStorageId, layoutSEOEntry.getLayoutSEOEntryId());

		runUpgrade();

		Assert.assertEquals(
			0,
			_getCount(
				"select count(*) from DDMStorageLink where classPK = " +
					ddmStorageId));

		_assertLayoutSEOEntryCustomMetaTags(layoutSEOEntry);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_assertLayoutSEOEntryCustomMetaTags(layoutSEOEntry, "property3");
		}

		_ctCollectionService.publishCTCollection(
			TestPropsValues.getUserId(), ctCollection.getCtCollectionId());

		_assertLayoutSEOEntryCustomMetaTags(layoutSEOEntry, "property3");
	}

	@Test
	public void testUpgradeWithDDMStorageLinkDeletedByFailedUpgrade()
		throws Exception {

		LayoutSEOEntry layoutSEOEntry = _addLayoutSEOEntry();

		_updateDDMStorageId(
			_ddmStorageId, layoutSEOEntry.getLayoutSEOEntryId());

		_addLayoutSEOEntryCustomMetaTag(
			layoutSEOEntry, "property3", RandomTestUtil.randomString());

		_db.runSQL(
			"delete from DDMStorageLink where classPK = " + _ddmStorageId);

		runUpgrade();

		_assertLayoutSEOEntryCustomMetaTags(layoutSEOEntry, "property3");

		Assert.assertEquals(
			0,
			_getCount(
				"select count(*) from DDMField where storageId = " +
					_ddmStorageId));
		Assert.assertEquals(
			0,
			_getCount(
				"select count(*) from DDMFieldAttribute where storageId = " +
					_ddmStorageId));
	}

	@Test
	public void testUpgradeWithDDMStorageModifiedInPublication()
		throws Exception {

		LayoutSEOEntry layoutSEOEntry = _addLayoutSEOEntry();

		CTCollection ctCollection = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_ddmStorageEngineManager.update(
				_ddmStorageId,
				_createDDMFormValues(
					_ddmStructure.getDDMForm(), "property3",
					RandomTestUtil.randomString()),
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

			_updateLayoutSEOEntry(layoutSEOEntry);
		}

		_updateDDMStorageId(
			_ddmStorageId, layoutSEOEntry.getLayoutSEOEntryId());

		runUpgrade();

		Assert.assertEquals(
			0,
			_getCount(
				"select count(*) from DDMField where storageId = " +
					_ddmStorageId));

		_assertLayoutSEOEntryCustomMetaTags(
			layoutSEOEntry, "property1", "property2");

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_assertLayoutSEOEntryCustomMetaTags(layoutSEOEntry, "property3");
		}

		_ctCollectionService.publishCTCollection(
			TestPropsValues.getUserId(), ctCollection.getCtCollectionId());

		_assertLayoutSEOEntryCustomMetaTags(layoutSEOEntry, "property3");
	}

	@Test
	public void testUpgradeWithDDMStorageModifiedInPublicationAfterFailedUpgrade()
		throws Exception {

		LayoutSEOEntry layoutSEOEntry = _addLayoutSEOEntry();

		_addLayoutSEOEntryCustomMetaTag(
			layoutSEOEntry, "property1", RandomTestUtil.randomString());

		CTCollection ctCollection = _addCTCollection();

		long ddmStorageId = 0;

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_updateLayoutSEOEntry(layoutSEOEntry);

			ddmStorageId = _ddmStorageEngineManager.create(
				TestPropsValues.getCompanyId(), _ddmStructure.getStructureId(),
				_createDDMFormValues(
					_ddmStructure.getDDMForm(), "property3",
					RandomTestUtil.randomString()),
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));
		}

		_updateDDMStorageId(ddmStorageId, layoutSEOEntry.getLayoutSEOEntryId());

		_db.runSQL(
			StringBundler.concat(
				"update LayoutSEOEntry set DDMStorageId = ", Long.MAX_VALUE,
				" where ctCollectionId = 0 and layoutSEOEntryId = ",
				layoutSEOEntry.getLayoutSEOEntryId()));

		_multiVMPool.clear();

		runUpgrade();

		_assertLayoutSEOEntryCustomMetaTags(layoutSEOEntry, "property1");

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_assertLayoutSEOEntryCustomMetaTags(layoutSEOEntry, "property3");
		}

		_ctCollectionService.publishCTCollection(
			TestPropsValues.getUserId(), ctCollection.getCtCollectionId());

		_assertLayoutSEOEntryCustomMetaTags(layoutSEOEntry, "property3");
	}

	@Test
	public void testUpgradeWithDDMStorageWithoutDDMStorageLink()
		throws Exception {

		_db.runSQL(
			"delete from DDMStorageLink where classPK = " + _ddmStorageId);

		runUpgrade();

		Assert.assertEquals(
			0,
			_getCount(
				"select count(*) from DDMField where storageId = " +
					_ddmStorageId));
		Assert.assertEquals(
			0,
			_getCount(
				"select count(*) from DDMFieldAttribute where storageId = " +
					_ddmStorageId));
	}

	@Test
	public void testUpgradeWithLayoutDeletedInPublication() throws Exception {
		LayoutSEOEntry layoutSEOEntry = _addLayoutSEOEntry();

		_updateDDMStorageId(
			_ddmStorageId, layoutSEOEntry.getLayoutSEOEntryId());

		CTCollection ctCollection = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_layoutLocalService.deleteLayout(
				layoutSEOEntry.getGroupId(), layoutSEOEntry.isPrivateLayout(),
				layoutSEOEntry.getLayoutId(),
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));
		}

		runUpgrade();

		_assertLayoutSEOEntryCustomMetaTags(
			layoutSEOEntry, "property1", "property2");

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_assertLayoutSEOEntryCustomMetaTags(layoutSEOEntry);
		}

		_ctCollectionService.publishCTCollection(
			TestPropsValues.getUserId(), ctCollection.getCtCollectionId());

		_assertLayoutSEOEntryCustomMetaTags(layoutSEOEntry);
	}

	@Test
	public void testUpgradeWithLayoutSEOEntryCustomMetaTagsFromFailedUpgrade()
		throws Exception {

		LayoutSEOEntry layoutSEOEntry1 = _addLayoutSEOEntry();

		_updateDDMStorageId(
			Long.MAX_VALUE, layoutSEOEntry1.getLayoutSEOEntryId());

		_addLayoutSEOEntryCustomMetaTag(
			layoutSEOEntry1, "property3", RandomTestUtil.randomString());

		LayoutSEOEntry layoutSEOEntry2 = _addLayoutSEOEntry();

		_updateDDMStorageId(
			_ddmStorageId, layoutSEOEntry2.getLayoutSEOEntryId());

		_addLayoutSEOEntryCustomMetaTag(
			layoutSEOEntry2, "property1", RandomTestUtil.randomString());

		runUpgrade();

		_assertLayoutSEOEntryCustomMetaTags(layoutSEOEntry1, "property3");
		_assertLayoutSEOEntryCustomMetaTags(
			layoutSEOEntry2, "property1", "property2");
	}

	@Test
	public void testUpgradeWithLayoutSEOEntryModifiedInPublication()
		throws Exception {

		LayoutSEOEntry layoutSEOEntry = _addLayoutSEOEntry();

		CTCollection ctCollection = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_updateLayoutSEOEntry(layoutSEOEntry);
		}

		_updateDDMStorageId(
			_ddmStorageId, layoutSEOEntry.getLayoutSEOEntryId());

		runUpgrade();

		_assertLayoutSEOEntryCustomMetaTags(
			layoutSEOEntry, "property1", "property2");

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_assertLayoutSEOEntryCustomMetaTags(
				layoutSEOEntry, "property1", "property2");
		}

		_ctCollectionService.publishCTCollection(
			TestPropsValues.getUserId(), ctCollection.getCtCollectionId());

		_assertLayoutSEOEntryCustomMetaTags(
			layoutSEOEntry, "property1", "property2");
	}

	@Test
	public void testUpgradeWithPublishedPublication() throws Exception {
		LayoutSEOEntry layoutSEOEntry = _addLayoutSEOEntry();

		CTCollection ctCollection = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_updateLayoutSEOEntry(layoutSEOEntry);
		}

		_ctCollectionService.publishCTCollection(
			TestPropsValues.getUserId(), ctCollection.getCtCollectionId());

		_updateDDMStorageId(
			_ddmStorageId, layoutSEOEntry.getLayoutSEOEntryId());

		Assert.assertEquals(
			1,
			_getCount(
				StringBundler.concat(
					"select count(*) from LayoutSEOEntry where ctCollectionId ",
					"= ", ctCollection.getCtCollectionId(),
					" and DDMStorageId = ", _ddmStorageId)));

		runUpgrade();

		_assertLayoutSEOEntryCustomMetaTags(
			layoutSEOEntry, "property1", "property2");
	}

	@Test
	public void testUpgradeWithUnreadableDDMStorage() throws Exception {
		LayoutSEOEntry layoutSEOEntry1 = _addLayoutSEOEntry();

		_updateDDMStorageId(
			_ddmStorageId, layoutSEOEntry1.getLayoutSEOEntryId());

		LayoutSEOEntry layoutSEOEntry2 = _addLayoutSEOEntry();

		_updateDDMStorageId(
			Long.MAX_VALUE, layoutSEOEntry2.getLayoutSEOEntryId());

		_db.runSQL(
			StringBundler.concat(
				"insert into DDMStorageLink (mvccVersion, ctCollectionId, ",
				"uuid_, storageLinkId, companyId, classNameId, classPK, ",
				"structureId, structureVersionId) values (0, 0, '",
				RandomTestUtil.randomString(), "', ", RandomTestUtil.nextLong(),
				", ", TestPropsValues.getCompanyId(), ", 0, ", Long.MAX_VALUE,
				", 0, 0)"));

		try {
			runUpgrade();

			Assert.fail();
		}
		catch (UpgradeException upgradeException) {
			Assert.assertEquals(
				1,
				_getCount(
					"select count(*) from DDMStorageLink where classPK = " +
						_ddmStorageId));
		}
		finally {
			_db.runSQL(
				"delete from DDMStorageLink where classPK = " + Long.MAX_VALUE);
		}
	}

	@Test
	public void testUpgradeWithoutDDMStorageIdColumn() throws Exception {
		_db.runSQLTemplate(
			"alter table LayoutSEOEntry drop column DDMStorageId;", true);

		try {
			runUpgrade();
		}
		finally {
			_db.runSQLTemplate(
				"alter table LayoutSEOEntry add DDMStorageId LONG;", true);
		}
	}

	@Override
	protected CTModel<?> addCTModel() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		return _layoutSEOEntryLocalService.updateLayoutSEOEntry(
			layout.getUserId(), layout.getGroupId(), layout.isPrivateLayout(),
			layout.getLayoutId(), false, Collections.emptyMap(),
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId()));
	}

	@Override
	protected CTService<?> getCTService() {
		return _layoutSEOEntryLocalService;
	}

	@Override
	protected void runUpgrade() throws Exception {
		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				_CLASS_NAME, LoggerTestUtil.OFF)) {

			UpgradeProcess upgradeProcess = UpgradeTestUtil.getUpgradeStep(
				_upgradeStepRegistrator, _CLASS_NAME);

			upgradeProcess.upgrade();
		}
	}

	@Override
	protected CTModel<?> updateCTModel(CTModel<?> ctModel) throws Exception {
		LayoutSEOEntry layoutSEOEntry = (LayoutSEOEntry)ctModel;

		layoutSEOEntry = _layoutSEOEntryLocalService.updateLayoutSEOEntry(
			layoutSEOEntry.getUserId(), layoutSEOEntry.getGroupId(),
			layoutSEOEntry.isPrivateLayout(), layoutSEOEntry.getLayoutId(),
			true, RandomTestUtil.randomLocaleStringMap(),
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId()));

		_updateDDMStorageId(
			_ddmStorageId, layoutSEOEntry.getLayoutSEOEntryId());

		return layoutSEOEntry;
	}

	private static void _addDDMStorageIdColumn() throws Exception {
		_ddmStorageIdColumnsAdded = false;

		try (Connection connection = DataAccess.getConnection()) {
			DBInspector dbInspector = new DBInspector(connection);

			if (!dbInspector.hasColumn("LayoutSEOEntry", "DDMStorageId")) {
				_db.runSQLTemplate(
					"alter table LayoutSEOEntry add DDMStorageId LONG;", true);

				_ddmStorageIdColumnsAdded = true;
			}
		}
	}

	private static void _dropDDMStorageIdColumn() throws Exception {
		if (!_ddmStorageIdColumnsAdded) {
			return;
		}

		try (Connection connection = DataAccess.getConnection()) {
			DBInspector dbInspector = new DBInspector(connection);

			if (dbInspector.hasColumn("LayoutSEOEntry", "DDMStorageId")) {
				_db.runSQLTemplate(
					"alter table LayoutSEOEntry drop column DDMStorageId;",
					true);
			}
		}
	}

	private CTCollection _addCTCollection() throws Exception {
		return _ctCollectionLocalService.addCTCollection(
			null, TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
			0, RandomTestUtil.randomString(), RandomTestUtil.randomString());
	}

	private LayoutSEOEntry _addLayoutSEOEntry() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		return _layoutSEOEntryLocalService.updateLayoutSEOEntry(
			layout.getUserId(), layout.getGroupId(), layout.isPrivateLayout(),
			layout.getLayoutId(), false, Collections.emptyMap(),
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId()));
	}

	private void _addLayoutSEOEntryCustomMetaTag(
			LayoutSEOEntry layoutSEOEntry, String property, String content)
		throws Exception {

		_db.runSQL(
			StringBundler.concat(
				"insert into LayoutSEOEntryCustomMetaTag (mvccVersion, ",
				"ctCollectionId, groupId, companyId, ",
				"layoutSEOEntryCustomMetaTagId, layoutSEOEntryId, property, ",
				"content) values (0, 0, ", layoutSEOEntry.getGroupId(), ", ",
				layoutSEOEntry.getCompanyId(), ", ", RandomTestUtil.nextLong(),
				", ", layoutSEOEntry.getLayoutSEOEntryId(), ", '", property,
				"', '", content, "')"));
	}

	private void _assertLayoutSEOEntryCustomMetaTags(
			LayoutSEOEntry layoutSEOEntry, String... properties)
		throws Exception {

		_multiVMPool.clear();

		Assert.assertEquals(
			Arrays.asList(properties),
			ListUtil.toList(
				_layoutSEOEntryLocalService.getLayoutSEOEntryCustomMetaTags(
					layoutSEOEntry.getGroupId(),
					layoutSEOEntry.getLayoutSEOEntryId()),
				LayoutSEOEntryCustomMetaTag::getProperty));
	}

	private DDMFormValues _createDDMFormValues(DDMForm ddmForm) {
		DDMFormValues ddmFormValues = DDMFormValuesTestUtil.createDDMFormValues(
			ddmForm);

		DDMFormFieldValue firstPropertyDDMFormFieldValue =
			DDMFormValuesTestUtil.createDDMFormFieldValue(
				"property", new UnlocalizedValue("property1"));

		Value firstValue = new LocalizedValue(LocaleUtil.getSiteDefault());

		firstValue.addString(LocaleUtil.getSiteDefault(), "content1");
		firstValue.addString(LocaleUtil.SPAIN, "contenido1");

		firstPropertyDDMFormFieldValue.setNestedDDMFormFields(
			ListUtil.fromArray(
				DDMFormValuesTestUtil.createDDMFormFieldValue(
					"content", firstValue)));

		ddmFormValues.addDDMFormFieldValue(firstPropertyDDMFormFieldValue);

		DDMFormFieldValue secondPropertyDDMFormFieldValue =
			DDMFormValuesTestUtil.createDDMFormFieldValue(
				"property", new UnlocalizedValue("property2"));

		Value secondValue = new LocalizedValue(LocaleUtil.getSiteDefault());

		secondValue.addString(LocaleUtil.getSiteDefault(), "content2");
		secondValue.addString(LocaleUtil.SPAIN, "contenido2");

		secondPropertyDDMFormFieldValue.setNestedDDMFormFields(
			ListUtil.fromArray(
				DDMFormValuesTestUtil.createDDMFormFieldValue(
					"content", secondValue)));

		ddmFormValues.addDDMFormFieldValue(secondPropertyDDMFormFieldValue);

		ddmFormValues.setAvailableLocales(
			new LinkedHashSet<>(
				Arrays.asList(LocaleUtil.getSiteDefault(), LocaleUtil.SPAIN)));

		return ddmFormValues;
	}

	private DDMFormValues _createDDMFormValues(
		DDMForm ddmForm, String property, String content) {

		DDMFormValues ddmFormValues = DDMFormValuesTestUtil.createDDMFormValues(
			ddmForm);

		DDMFormFieldValue propertyDDMFormFieldValue =
			DDMFormValuesTestUtil.createDDMFormFieldValue(
				"property", new UnlocalizedValue(property));

		Value value = new LocalizedValue(LocaleUtil.getSiteDefault());

		value.addString(LocaleUtil.getSiteDefault(), content);

		propertyDDMFormFieldValue.setNestedDDMFormFields(
			ListUtil.fromArray(
				DDMFormValuesTestUtil.createDDMFormFieldValue(
					"content", value)));

		ddmFormValues.addDDMFormFieldValue(propertyDDMFormFieldValue);

		return ddmFormValues;
	}

	private int _getCount(String sql) throws Exception {
		try (Connection connection = DataAccess.getConnection();

			PreparedStatement preparedStatement = connection.prepareStatement(
				sql);

			ResultSet resultSet = preparedStatement.executeQuery()) {

			resultSet.next();

			return resultSet.getInt(1);
		}
	}

	private void _updateDDMStorageId(long ddmStorageId, long layoutSEOEntryId)
		throws Exception {

		_db.runSQL(
			StringBundler.concat(
				"update LayoutSEOEntry set DDMStorageId = ", ddmStorageId,
				" where layoutSEOEntryId = ", layoutSEOEntryId));

		_multiVMPool.clear();
	}

	private void _updateLayoutSEOEntry(LayoutSEOEntry layoutSEOEntry)
		throws Exception {

		_layoutSEOEntryLocalService.updateLayoutSEOEntry(
			layoutSEOEntry.getUserId(), layoutSEOEntry.getGroupId(),
			layoutSEOEntry.isPrivateLayout(), layoutSEOEntry.getLayoutId(),
			true, RandomTestUtil.randomLocaleStringMap(),
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId()));
	}

	private static final String _CLASS_NAME =
		"com.liferay.layout.seo.internal.upgrade.v3_0_0." +
			"LayoutSEOEntryCustomMetaTagUpgradeProcess";

	private static DB _db;
	private static boolean _ddmStorageIdColumnsAdded;

	@Inject
	private ClassNameLocalService _classNameLocalService;

	@Inject
	private CTCollectionLocalService _ctCollectionLocalService;

	@Inject
	private CTCollectionService _ctCollectionService;

	@Inject
	private DDMStorageEngineManager _ddmStorageEngineManager;

	private long _ddmStorageId;
	private DDMStructure _ddmStructure;

	@Inject
	private DDMStructureLocalService _ddmStructureLocalService;

	@Inject
	private DefaultDDMStructureHelper _defaultDDMStructureHelper;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutSEOEntryLocalService _layoutSEOEntryLocalService;

	@Inject
	private MultiVMPool _multiVMPool;

	@Inject(
		filter = "(&(component.name=com.liferay.layout.seo.internal.upgrade.registry.LayoutSEOServiceUpgradeStepRegistrator))"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}