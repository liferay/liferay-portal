/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.db.partition.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.function.UnsafeRunnable;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.db.partition.db.DBPartitionDB;
import com.liferay.portal.db.partition.test.util.BaseDBPartitionTestCase;
import com.liferay.portal.db.partition.util.DBPartitionUtil;
import com.liferay.portal.kernel.dao.jdbc.DataAccess;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.instance.PortalInstancePool;
import com.liferay.portal.kernel.messaging.Message;
import com.liferay.portal.kernel.model.ClassName;
import com.liferay.portal.kernel.model.ResourceAction;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.scheduler.SchedulerEngine;
import com.liferay.portal.kernel.scheduler.StorageType;
import com.liferay.portal.kernel.scheduler.TimeUnit;
import com.liferay.portal.kernel.scheduler.Trigger;
import com.liferay.portal.kernel.scheduler.TriggerFactory;
import com.liferay.portal.kernel.scheduler.messaging.SchedulerResponse;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.ResourceActionLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.AssumeTestRule;
import com.liferay.portal.kernel.test.rule.CompanyProviderClassTestRule;
import com.liferay.portal.kernel.test.util.PropsValuesTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.InfrastructureUtil;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import javax.sql.DataSource;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Alberto Chaparro
 */
@RunWith(Arquillian.class)
public class DBPartitionUtilTest extends BaseDBPartitionTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new AssumeTestRule("assume"),
			new LiferayIntegrationTestRule() {
				{
					skipTestRule(CompanyProviderClassTestRule.INSTANCE);
				}
			},
			PermissionCheckerMethodTestRule.INSTANCE);

	@BeforeClass
	public static void setUpClass() throws Exception {
		BaseDBPartitionTestCase.setUpClass();
	}

	@Before
	public void setUp() throws Exception {
		_scheduleJob(PortalInstancePool.getDefaultCompanyId(), _JOB_NAME_1);
		_scheduleJob(PortalInstancePool.getDefaultCompanyId(), _JOB_NAME_2);
	}

	@After
	public void tearDown() throws Exception {
		dropSchemas();

		_schedulerEngine.delete(_JOB_GROUP_NAME, StorageType.PERSISTED);
	}

	@Test
	@TestInfo("LPS-198239")
	public void testAccessCompanyByCompanyThreadLocal() throws Exception {
		for (long companyId : COMPANY_IDS) {
			db.runSQL(
				dbPartitionDB.getCreatePartitionSQL(
					connection, getPartitionName(companyId)));

			try (SafeCloseable safeCloseable =
					CompanyThreadLocal.setRawCompanyIdWithSafeCloseable(
						companyId);

				Connection connection = DataAccess.getConnection();

				Statement statement = connection.createStatement()) {

				createAndPopulateTable(TEST_TABLE_NAME);

				statement.execute("select 1 from " + TEST_TABLE_NAME);
			}
		}
	}

	@Test
	@TestInfo("LPS-198239")
	public void testAccessDefaultCompanyByCompanyThreadLocal()
		throws Exception {

		try (SafeCloseable safeCloseable =
				CompanyThreadLocal.setCompanyIdWithSafeCloseable(
					portal.getDefaultCompanyId());

			Connection connection = DataAccess.getConnection();

			Statement statement = connection.createStatement()) {

			statement.execute("select 1 from CompanyInfo");
		}
	}

	@Test
	@TestInfo("LPS-108239")
	public void testAddDBPartition() throws Exception {
		addDBPartitions();

		try (Statement statement = connection.createStatement()) {
			for (long companyId : COMPANY_IDS) {
				statement.execute(
					"select 1 from " + getPartitionName(companyId) +
						".CompanyInfo");
			}
		}
		finally {
			removeDBPartitions();
		}
	}

	@Test
	@TestInfo("LPD-103344")
	public void testAddDBPartitionExcludesObjectDefinitionRows()
		throws Exception {

		String classNameSuffix = RandomTestUtil.randomString(4);

		String className =
			"com.liferay.object.model.ObjectDefinition#" + classNameSuffix;
		String portletId =
			"com_liferay_object_web_internal_object_definitions_portlet_" +
				"ObjectDefinitionsPortlet_" + classNameSuffix;

		String resourceName =
			"com.liferay.object#" + RandomTestUtil.randomLong();

		ClassName objectDefinitionClassName =
			_classNameLocalService.addClassName(className);
		ResourceAction objectDefinitionModelResourceAction =
			_resourceActionLocalService.addResourceAction(className, "VIEW", 1);
		ResourceAction objectDefinitionPortletResourceAction =
			_resourceActionLocalService.addResourceAction(
				portletId, "ACCESS_IN_CONTROL_PANEL", 1);
		ResourceAction objectDefinitionRootResourceAction =
			_resourceActionLocalService.addResourceAction(
				resourceName, "VIEW", 1);

		try {
			addDBPartitions();

			for (long companyId : COMPANY_IDS) {
				String partitionName = getPartitionName(companyId);

				Assert.assertFalse(
					_hasValue(partitionName, "ClassName_", "value", className));
				Assert.assertFalse(
					_hasValue(
						partitionName, "ResourceAction", "name", className));
				Assert.assertFalse(
					_hasValue(
						partitionName, "ResourceAction", "name", portletId));
				Assert.assertFalse(
					_hasValue(
						partitionName, "ResourceAction", "name", resourceName));
				Assert.assertTrue(
					_hasValue(
						partitionName, "ClassName_", "value",
						User.class.getName()));
			}
		}
		finally {
			removeDBPartitions();

			_classNameLocalService.deleteClassName(objectDefinitionClassName);

			_resourceActionLocalService.deleteResourceAction(
				objectDefinitionModelResourceAction);
			_resourceActionLocalService.deleteResourceAction(
				objectDefinitionPortletResourceAction);
			_resourceActionLocalService.deleteResourceAction(
				objectDefinitionRootResourceAction);
		}
	}

	@Test
	@TestInfo("LPD-110022")
	public void testAddDBPartitionWhenCallsAreConcurrent() throws Exception {
		dropSchemas();
		addDBPartitions();

		long companyId = RandomTestUtil.randomLong();
		CyclicBarrier cyclicBarrier = new CyclicBarrier(2);
		ExecutorService executorService = Executors.newFixedThreadPool(2);

		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					DBPartitionUtil.class, "_dbPartitionDB",
					ProxyUtil.newProxyInstance(
						DBPartitionDB.class.getClassLoader(),
						new Class<?>[] {DBPartitionDB.class},
						(proxy, method, args) -> {
							if (Objects.equals(
									method.getName(),
									"getCreatePartitionSQL")) {

								cyclicBarrier.await(
									30, java.util.concurrent.TimeUnit.SECONDS);
							}

							return method.invoke(dbPartitionDB, args);
						}))) {

			Callable<Boolean> callable = () -> DBPartitionUtil.addDBPartition(
				companyId);

			List<Boolean> results = new ArrayList<>();
			List<Throwable> throwables = new ArrayList<>();

			for (Future<Boolean> future :
					executorService.invokeAll(List.of(callable, callable))) {

				try {
					results.add(future.get());
				}
				catch (ExecutionException executionException) {
					throwables.add(executionException.getCause());
				}
			}

			Assert.assertEquals(List.of(true), results);

			Throwable throwable = throwables.get(0);

			Assert.assertTrue(throwable instanceof PortalException);

			throwable = throwable.getCause();

			Assert.assertTrue(throwable instanceof IllegalArgumentException);

			Assert.assertEquals(throwables.toString(), 1, throwables.size());

			String partitionName = getPartitionName(companyId);

			Assert.assertEquals(
				"Database partition " + partitionName + " already exists",
				throwable.getMessage());

			Assert.assertTrue(
				dbPartitionDB.existsPartition(connection, partitionName));
			Assert.assertEquals(
				_getTablesCount(getPartitionName(COMPANY_IDS[0])),
				_getTablesCount(partitionName));
		}
		finally {
			executorService.shutdownNow();

			removeDBPartitions(new long[] {companyId});

			removeDBPartitions();
		}
	}

	@Test
	@TestInfo("LPS-108239")
	public void testAddDefaultDBPartition() throws PortalException {
		Assert.assertFalse(
			DBPartitionUtil.addDBPartition(portal.getDefaultCompanyId()));
	}

	@Test
	@TestInfo("LPD-23832")
	public void testCopyDBPartition() throws Exception {
		long companyId = RandomTestUtil.randomLong();

		try (SafeCloseable safeCloseable1 =
				CompanyThreadLocal.setCompanyIdWithSafeCloseable(
					PortalInstancePool.getDefaultCompanyId())) {

			addDBPartitions();

			insertPartitionRequiredData();

			_scheduleJob(COMPANY_IDS[0], _JOB_NAME_1);

			String testObjectTableNamePrefix = dbInspector.normalizeName(
				"TestObjectTable_x_");

			try (SafeCloseable safeCloseable2 =
					CompanyThreadLocal.setCompanyIdWithSafeCloseable(
						COMPANY_IDS[0])) {

				createAndPopulateTable(
					testObjectTableNamePrefix + COMPANY_IDS[0]);

				_populateResourcePermissionTable(COMPANY_IDS[0]);
			}

			Assert.assertTrue(
				DBPartitionUtil.copyDBPartition(COMPANY_IDS[0], companyId));

			List<String> fromTableNames = _getObjectNames(
				"TABLE", getPartitionName(COMPANY_IDS[0]));

			Assert.assertTrue(
				fromTableNames.remove(
					testObjectTableNamePrefix + COMPANY_IDS[0]));
			Assert.assertTrue(
				fromTableNames.add(testObjectTableNamePrefix + companyId));

			List<String> toTableNames = _getObjectNames(
				"TABLE", getPartitionName(companyId));

			Assert.assertEquals(
				toTableNames.toString(), fromTableNames.size(),
				toTableNames.size());
			Assert.assertTrue(fromTableNames.containsAll(toTableNames));

			Assert.assertEquals(
				_JOBS_COUNT + 2, _getJobsCount(defaultPartitionName));
			Assert.assertEquals(1, _getJobsCountByCompany(companyId));

			_assertJobMessage(companyId, _JOB_NAME_1);
			_assertJobMessage(COMPANY_IDS[0], _JOB_NAME_1);

			Assert.assertEquals(
				_getObjectNames("VIEW", getPartitionName(COMPANY_IDS[0])),
				_getObjectNames("VIEW", getPartitionName(companyId)));

			for (String fromTableName : fromTableNames) {
				String toTableName = fromTableName;

				if (fromTableName.equals(
						testObjectTableNamePrefix + companyId)) {

					fromTableName = testObjectTableNamePrefix + COMPANY_IDS[0];
				}

				Assert.assertEquals(
					toTableName, _getCount(COMPANY_IDS[0], fromTableName),
					_getCount(companyId, toTableName));
			}

			_assertResourcePermissionTable(companyId);
		}
		finally {
			removeDBPartitions(new long[] {companyId});

			deletePartitionRequiredData();

			removeDBPartitions();
		}
	}

	@Test
	@TestInfo("LPD-110022")
	public void testCopyDBPartitionWhenDBPartitionExists() throws Exception {
		dropSchemas();
		addDBPartitions();

		try {
			String partitionName = getPartitionName(COMPANY_IDS[1]);

			int tablesCount = _getTablesCount(partitionName);

			try {
				DBPartitionUtil.copyDBPartition(COMPANY_IDS[0], COMPANY_IDS[1]);

				Assert.fail();
			}
			catch (PortalException portalException) {
				Throwable throwable = portalException.getCause();

				Assert.assertTrue(
					throwable instanceof IllegalArgumentException);
				Assert.assertEquals(
					"Database partition " + partitionName + " already exists",
					throwable.getMessage());
			}

			Assert.assertTrue(
				dbPartitionDB.existsPartition(connection, partitionName));
			Assert.assertEquals(tablesCount, _getTablesCount(partitionName));
		}
		finally {
			removeDBPartitions();
		}
	}

	@Test
	@TestInfo("LPD-110027")
	public void testCopyDBPartitionWhenSourceIsInUse() throws Exception {
		dropSchemas();
		addDBPartitions();

		long companyId = RandomTestUtil.randomLong();
		String counterName = RandomTestUtil.randomString();

		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					DBPartitionUtil.class, "_dbPartitionDB",
					ProxyUtil.newProxyInstance(
						DBPartitionDB.class.getClassLoader(),
						new Class<?>[] {DBPartitionDB.class},
						(proxy, method, args) -> {
							if (Objects.equals(
									method.getName(), "getCreateTableSQL") &&
								StringUtil.equalsIgnoreCase(
									(String)args[3], "User_")) {

								db.runSQL(
									StringBundler.concat(
										"insert into ",
										getPartitionName(COMPANY_IDS[0]),
										".Counter (name, currentId) values ('",
										counterName, "', ",
										RandomTestUtil.randomLong(), ")"));
							}

							return method.invoke(dbPartitionDB, args);
						}))) {

			Assert.assertTrue(
				DBPartitionUtil.copyDBPartition(COMPANY_IDS[0], companyId));

			Assert.assertTrue(
				_hasValue(
					getPartitionName(companyId), "Counter", "name",
					counterName));
		}
		finally {
			removeDBPartitions(new long[] {companyId});

			removeDBPartitions();
		}
	}

	@Test
	@TestInfo("LPD-93376")
	public void testExistsExportedPartition() throws Exception {
		long companyId = RandomTestUtil.randomLong();

		Assert.assertFalse(DBPartitionUtil.existsExportedPartition(companyId));

		_assertConnectionClosed(
			DBPartitionUtil.getExportedPartitionName(companyId),
			() -> Assert.assertTrue(
				DBPartitionUtil.existsExportedPartition(companyId)));
	}

	@Test
	@TestInfo("LPS-200849")
	public void testExportAndImportDBPartition() throws Exception {
		try {
			long companyCount = _getDefaultSchemaCount("Company");
			long virtualHostCount = _getDefaultSchemaCount("VirtualHost");

			addDBPartitions();
			insertPartitionRequiredData();

			HashMap<Long, List<String>> viewNames = new HashMap<>();
			HashMap<Long, Integer> tablesCount = new HashMap<>();

			for (long companyId : COMPANY_IDS) {
				viewNames.put(
					companyId,
					_getObjectNames("VIEW", getPartitionName(companyId)));
				tablesCount.put(
					companyId, _getTablesCount(getPartitionName(companyId)));

				_scheduleJob(companyId, _JOB_NAME_1);
			}

			Assert.assertEquals(
				COMPANY_IDS.length + _JOBS_COUNT,
				_getJobsCount(defaultPartitionName));

			exportDBPartitions();

			for (long companyId : COMPANY_IDS) {
				Assert.assertEquals(
					COMPANY_IDS.length + _JOBS_COUNT,
					_getJobsCount(getPartitionName(companyId)));
			}

			Assert.assertEquals(
				_JOBS_COUNT + COMPANY_IDS.length,
				_getJobsCount(defaultPartitionName));

			Assert.assertEquals(
				companyCount + COMPANY_IDS.length,
				_getDefaultSchemaCount("Company"));
			Assert.assertEquals(
				virtualHostCount + COMPANY_IDS.length,
				_getDefaultSchemaCount("VirtualHost"));

			try {
				importDBPartitions();

				Assert.fail();
			}
			catch (Exception exception) {
				Assert.assertTrue(
					exception instanceof IllegalArgumentException);

				deletePartitionRequiredData();
				removeDBPartitions();
			}

			importDBPartitions();

			Assert.assertEquals(
				companyCount + COMPANY_IDS.length,
				_getDefaultSchemaCount("Company"));
			Assert.assertEquals(
				virtualHostCount + COMPANY_IDS.length,
				_getDefaultSchemaCount("VirtualHost"));

			for (long companyId : COMPANY_IDS) {
				Assert.assertEquals(
					viewNames.get(companyId),
					_getObjectNames("VIEW", getPartitionName(companyId)));
				Assert.assertEquals(
					(int)tablesCount.get(companyId),
					_getTablesCount(getPartitionName(companyId)));
				Assert.assertEquals(1, _getJobsCountByCompany(companyId));
			}

			Assert.assertEquals(
				COMPANY_IDS.length + _JOBS_COUNT,
				_getJobsCount(defaultPartitionName));
		}
		finally {
			try (SafeCloseable safeCloseable =
					CompanyThreadLocal.setCompanyIdWithSafeCloseable(
						portal.getDefaultCompanyId())) {

				for (long companyId : COMPANY_IDS) {
					db.runSQL(
						dbPartitionDB.getDropPartitionSQL(
							DBPartitionUtil.getExportedPartitionName(
								companyId)));
				}
			}

			deletePartitionRequiredData();
			removeDBPartitions();
		}
	}

	@Test
	@TestInfo("LPD-46407")
	public void testExportCompany() throws Exception {
		long companyId = PortalInstancePool.getDefaultCompanyId();

		try (SafeCloseable safeCloseable1 =
				CompanyThreadLocal.setCompanyIdWithSafeCloseable(
					PortalInstancePool.getDefaultCompanyId())) {

			String sourcePartitionName = getPartitionName(companyId);

			List<String> tableNames = _getObjectNames(
				"TABLE", sourcePartitionName);

			Assert.assertEquals(
				_JOBS_COUNT, _getJobsCount(defaultPartitionName));

			exportCompany(companyId);

			String exportedPartitionName =
				DBPartitionUtil.getExportedPartitionName(companyId);

			Assert.assertEquals(
				tableNames.size(), _getTablesCount(exportedPartitionName));

			Assert.assertEquals(
				tableNames.size(), _getTablesCount(sourcePartitionName));
			Assert.assertEquals(0, _getViewsCount(exportedPartitionName));
			Assert.assertEquals(0, _getViewsCount(sourcePartitionName));

			for (String tableName : tableNames) {
				if (isCopyableQuartzTable(tableName)) {
					Assert.assertEquals(
						tableName + " count",
						_getQuartzTableCount(companyId, tableName),
						_getCount(companyId, exportedPartitionName, tableName));
				}
				else if ((!dbInspector.isControlTable(tableName) &&
						  !StringUtil.equalsIgnoreCase(
							  tableName, "Configuration_")) ||
						 (dbInspector.isControlTable(tableName) &&
						  !StringUtil.startsWith(
							  StringUtil.toLowerCase(tableName), "quartz"))) {

					Assert.assertEquals(
						tableName + " count",
						_getCount(companyId, sourcePartitionName, tableName),
						_getCount(companyId, exportedPartitionName, tableName));

					if (StringUtil.equalsIgnoreCase(
							tableName, "DLFileEntryType")) {

						Assert.assertEquals(
							tableName + " count", 1,
							_getCount(0, exportedPartitionName, tableName));
					}
				}
			}

			Assert.assertEquals(
				_JOBS_COUNT, _getJobsCount(exportedPartitionName));
		}
		finally {
			try (SafeCloseable safeCloseable =
					CompanyThreadLocal.setCompanyIdWithSafeCloseable(
						portal.getDefaultCompanyId())) {

				db.runSQL(
					dbPartitionDB.getDropPartitionSQL(
						DBPartitionUtil.getExportedPartitionName(companyId)));
			}
		}
	}

	@Test
	@TestInfo("LPD-105887")
	public void testExportConfiguration() throws Exception {
		long companyId = RandomTestUtil.randomLong();

		_assertConnectionClosed(
			DBPartitionUtil.getExportedPartitionName(companyId),
			() -> DBPartitionUtil.exportConfiguration(
				companyId, RandomTestUtil.randomString(),
				RandomTestUtil.randomString()));
	}

	@Test
	@TestInfo("LPS-199893")
	public void testExportDBPartition() throws Exception {
		addDBPartitions();

		insertPartitionRequiredData();

		try {
			Map<Long, Integer> tablesCount = new HashMap<>();
			Map<Long, List<String>> viewNames = new HashMap<>();

			for (long companyId : COMPANY_IDS) {
				List<String> companyViewNames = _getObjectNames(
					"VIEW", getPartitionName(companyId));

				viewNames.put(companyId, companyViewNames);

				Assert.assertNotEquals(0, companyViewNames.size());

				tablesCount.put(
					companyId, _getTablesCount(getPartitionName(companyId)));

				_scheduleJob(companyId, _JOB_NAME_1);
			}

			Assert.assertEquals(
				COMPANY_IDS.length + _JOBS_COUNT,
				_getJobsCount(defaultPartitionName));

			exportDBPartitions();

			for (long companyId : COMPANY_IDS) {
				List<String> companyViewNames = viewNames.get(companyId);
				String exportedPartitionName =
					DBPartitionUtil.getExportedPartitionName(companyId);

				Assert.assertEquals(
					tablesCount.get(companyId) + companyViewNames.size(),
					_getTablesCount(exportedPartitionName));

				Assert.assertEquals(
					(int)tablesCount.get(companyId),
					_getTablesCount(getPartitionName(companyId)));
				Assert.assertEquals(0, _getViewsCount(exportedPartitionName));
				Assert.assertEquals(
					companyViewNames.size(),
					_getViewsCount(getPartitionName(companyId)));

				for (String viewName : viewNames.get(companyId)) {
					if (!isCopyableQuartzTable(viewName)) {
						Assert.assertEquals(
							viewName + " count",
							_getCount(
								PortalInstancePool.getDefaultCompanyId(),
								viewName),
							_getCount(
								companyId, exportedPartitionName, viewName));
					}
					else if (StringUtil.equalsIgnoreCase(
								viewName, "QUARTZ_JOB_DETAILS") ||
							 StringUtil.equalsIgnoreCase(
								 viewName, "QUARTZ_SIMPROP_TRIGGERS") ||
							 StringUtil.equalsIgnoreCase(
								 viewName, "QUARTZ_TRIGGERS")) {

						Assert.assertEquals(
							viewName + " count", 1,
							_getCount(
								companyId, exportedPartitionName, viewName));
					}
					else {
						Assert.assertEquals(
							viewName + " count", 0,
							_getCount(
								companyId, exportedPartitionName, viewName));
					}
				}

				Assert.assertEquals(1, _getJobsCount(exportedPartitionName));
			}
		}
		finally {
			try (SafeCloseable safeCloseable =
					CompanyThreadLocal.setCompanyIdWithSafeCloseable(
						portal.getDefaultCompanyId())) {

				for (long companyId : COMPANY_IDS) {
					db.runSQL(
						dbPartitionDB.getDropPartitionSQL(
							DBPartitionUtil.getExportedPartitionName(
								companyId)));
				}
			}

			deletePartitionRequiredData();

			removeDBPartitions();
		}
	}

	@Test
	@TestInfo("LPS-130898")
	public void testForEachCompanyId() throws Exception {
		try {
			addDBPartitions();

			insertPartitionRequiredData();

			try (SafeCloseable safeCloseable =
					PropsValuesTestUtil.swapWithSafeCloseable(
						"DATABASE_PARTITION_THREAD_POOL_ENABLED", false)) {

				_testForEachCompanyId();
			}

			try (SafeCloseable safeCloseable =
					PropsValuesTestUtil.swapWithSafeCloseable(
						"DATABASE_PARTITION_THREAD_POOL_ENABLED", true)) {

				_testForEachCompanyId();
			}
		}
		finally {
			deletePartitionRequiredData();
			removeDBPartitions();
		}
	}

	@Test
	@TestInfo("LPD-105887")
	public void testGetConfigurationPids() throws Exception {
		long companyId = RandomTestUtil.randomLong();

		_assertConnectionClosed(
			getPartitionName(companyId),
			() -> DBPartitionUtil.getConfigurationPids(companyId));
	}

	@Test
	@TestInfo("LPD-105887")
	public void testGetConfigurations() throws Exception {
		long companyId = RandomTestUtil.randomLong();

		_assertConnectionClosed(
			getPartitionName(companyId),
			() -> DBPartitionUtil.getConfigurations(companyId));
	}

	@Test
	public void testIncrementCounter() throws Exception {
		long count = DBPartitionUtil.incrementCounter();

		try (SafeCloseable safeCloseable =
				CompanyThreadLocal.setCompanyIdWithSafeCloseable(
					COMPANY_IDS[0])) {

			Assert.assertEquals(count + 1, DBPartitionUtil.incrementCounter());

			Assert.assertEquals(
				Long.valueOf(COMPANY_IDS[0]),
				CompanyThreadLocal.getCompanyId());
		}
	}

	@Test
	@TestInfo("LPS-137423")
	public void testRemoveDBPartition() throws Exception {
		addDBPartitions();

		for (long companyId : COMPANY_IDS) {
			_scheduleJob(companyId, _JOB_NAME_1);
		}

		Assert.assertEquals(
			COMPANY_IDS.length + _JOBS_COUNT,
			_getJobsCount(defaultPartitionName));

		removeDBPartitions();

		DatabaseMetaData databaseMetaData = connection.getMetaData();

		try (ResultSet resultSet = databaseMetaData.getCatalogs()) {
			while (resultSet.next()) {
				String catalogName = resultSet.getString("TABLE_CAT");

				for (long companyId : COMPANY_IDS) {
					Assert.assertNotEquals(
						getPartitionName(companyId), catalogName);
				}
			}
		}

		try (ResultSet resultSet = databaseMetaData.getSchemas()) {
			while (resultSet.next()) {
				String schemaName = resultSet.getString("TABLE_SCHEM");

				for (long companyId : COMPANY_IDS) {
					Assert.assertNotEquals(
						getPartitionName(companyId), schemaName);
				}
			}
		}

		Assert.assertEquals(_JOBS_COUNT, _getJobsCount(defaultPartitionName));
	}

	private void _assertConnectionClosed(
			String partitionName, UnsafeRunnable<Exception> unsafeRunnable)
		throws Exception {

		DataSource dataSource = InfrastructureUtil.getDataSource();

		List<Connection> connections = new ArrayList<>();

		db.runSQL(
			dbPartitionDB.getCreatePartitionSQL(connection, partitionName));

		try {
			db.runSQL(
				dbPartitionDB.getCreateTableSQL(
					connection, defaultPartitionName, partitionName,
					"Configuration_"));

			InfrastructureUtil.setDataSource(
				(DataSource)ProxyUtil.newProxyInstance(
					ClassLoader.getSystemClassLoader(),
					new Class<?>[] {DataSource.class},
					new DataSourceInvocationHandler(
						connections, dataSource, Thread.currentThread())));

			try {
				unsafeRunnable.run();
			}
			finally {
				InfrastructureUtil.setDataSource(dataSource);
			}

			Connection connection = connections.get(0);

			Assert.assertTrue(connection.isClosed());

			Assert.assertEquals(connections.toString(), 1, connections.size());
		}
		finally {
			for (Connection connection : connections) {
				if (connection.isClosed()) {
					continue;
				}

				connection.close();
			}

			db.runSQL(dbPartitionDB.getDropPartitionSQL(partitionName));
		}
	}

	private void _assertJobMessage(long companyId, String jobName)
		throws Exception {

		String companyJobName = StringBundler.concat(
			jobName, StringPool.AT, companyId);

		SchedulerResponse schedulerResponse = _schedulerEngine.getScheduledJob(
			companyJobName, _JOB_GROUP_NAME, StorageType.PERSISTED);

		Message message = schedulerResponse.getMessage();

		Assert.assertEquals(companyId, message.getLong("companyId"));
		Assert.assertEquals(companyJobName, message.getString("JOB_NAME"));
	}

	private void _assertResourcePermissionTable(long companyId)
		throws Exception {

		try (SafeCloseable safeCloseable =
				CompanyThreadLocal.setCompanyIdWithSafeCloseable(companyId);

			PreparedStatement preparedStatement = connection.prepareStatement(
				"select primKey, primKeyId from ResourcePermission");

			ResultSet resultSet = preparedStatement.executeQuery()) {

			Assert.assertTrue(resultSet.next());

			Assert.assertEquals(companyId, resultSet.getLong("primKey"));
			Assert.assertEquals(companyId, resultSet.getLong("primKeyId"));
		}
	}

	private long _getCount(long companyId, String tableName) throws Exception {
		return _getCount(companyId, getPartitionName(companyId), tableName);
	}

	private long _getCount(
			long companyId, String partitionName, String tableName)
		throws Exception {

		String whereClause = StringPool.BLANK;

		if (dbInspector.hasColumn(tableName, "companyId")) {
			whereClause = " where companyId = " + companyId;
		}

		try (PreparedStatement preparedStatement = connection.prepareStatement(
				StringBundler.concat(
					"select count(1) as count from ", partitionName,
					StringPool.PERIOD, tableName, whereClause));

			ResultSet resultSet = preparedStatement.executeQuery()) {

			if (resultSet.next()) {
				return resultSet.getLong("count");
			}
		}

		throw new Exception("Table does not exist");
	}

	private long _getDefaultSchemaCount(String tableName) throws Exception {
		try (PreparedStatement preparedStatement = connection.prepareStatement(
				"select count(1) as count from " + tableName);

			ResultSet resultSet = preparedStatement.executeQuery()) {

			if (resultSet.next()) {
				return resultSet.getLong("count");
			}
		}

		throw new Exception("Table does not exist");
	}

	private long _getJobsCount(String partitionName) throws Exception {
		try (PreparedStatement preparedStatement = connection.prepareStatement(
				"select count(1) as count from " + partitionName +
					".QUARTZ_JOB_DETAILS where JOB_GROUP = ?")) {

			preparedStatement.setString(1, _JOB_GROUP_NAME);

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				if (resultSet.next()) {
					return resultSet.getLong("count");
				}
			}
		}

		throw new Exception("Table does not exist");
	}

	private long _getJobsCountByCompany(long companyId) throws Exception {
		try (PreparedStatement preparedStatement = connection.prepareStatement(
				StringBundler.concat(
					"select count(1) as count from ",
					getPartitionName(companyId),
					".QUARTZ_JOB_DETAILS where JOB_GROUP = ? and JOB_NAME ",
					"like ?"))) {

			preparedStatement.setString(1, _JOB_GROUP_NAME);
			preparedStatement.setString(2, "%@" + companyId);

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				if (resultSet.next()) {
					return resultSet.getLong("count");
				}
			}
		}

		throw new Exception("Table does not exist");
	}

	private List<String> _getObjectNames(
			String objectType, String partitionName)
		throws Exception {

		List<String> objectNames = new ArrayList<>();

		DatabaseMetaData databaseMetaData = connection.getMetaData();

		try (ResultSet resultSet = databaseMetaData.getTables(
				dbPartitionDB.getCatalog(connection, partitionName),
				dbPartitionDB.getSchema(connection, partitionName), null,
				new String[] {objectType})) {

			while (resultSet.next()) {
				objectNames.add(resultSet.getString("TABLE_NAME"));
			}
		}

		return objectNames;
	}

	private long _getQuartzTableCount(long companyId, String tableName)
		throws Exception {

		String whereClause = null;

		if (StringUtil.endsWith(tableName, "JOB_DETAILS")) {
			whereClause = " where job_name like '%@" + companyId + "'";
		}
		else {
			whereClause = " where trigger_name like '%@" + companyId + "'";
		}

		try (PreparedStatement preparedStatement = connection.prepareStatement(
				StringBundler.concat(
					"select count(1) as count from ",
					getPartitionName(companyId), StringPool.PERIOD, tableName,
					whereClause));

			ResultSet resultSet = preparedStatement.executeQuery()) {

			if (resultSet.next()) {
				return resultSet.getLong("count");
			}
		}

		throw new Exception(
			StringBundler.concat(
				"Company ID ", companyId, " and table name ", tableName,
				" does not exist"));
	}

	private int _getTablesCount(String partitionName) throws Exception {
		List<String> tableNames = _getObjectNames("TABLE", partitionName);

		return tableNames.size();
	}

	private int _getViewsCount(String partitionName) throws Exception {
		List<String> viewNames = _getObjectNames("VIEW", partitionName);

		return viewNames.size();
	}

	private boolean _hasValue(
			String partitionName, String tableName, String columnName,
			String value)
		throws Exception {

		try (PreparedStatement preparedStatement = connection.prepareStatement(
				StringBundler.concat(
					"select ", columnName, " from ", partitionName,
					StringPool.PERIOD, tableName, " where ", columnName,
					" = ?"))) {

			preparedStatement.setString(1, value);

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				return resultSet.next();
			}
		}
	}

	private void _populateResourcePermissionTable(Long companyId)
		throws Exception {

		try (PreparedStatement preparedStatement = connection.prepareStatement(
				"insert into ResourcePermission (resourcePermissionId, " +
					"scope, primKey, primKeyId) values (?, ?, ?, ?)")) {

			preparedStatement.setLong(1, 1);
			preparedStatement.setLong(2, 1);
			preparedStatement.setString(3, companyId.toString());
			preparedStatement.setLong(4, companyId);

			preparedStatement.executeUpdate();
		}
	}

	private void _scheduleJob(long companyId, String jobName) throws Exception {
		String companyJobName = StringBundler.concat(
			jobName, StringPool.AT, companyId);

		Trigger trigger = _triggerFactory.createTrigger(
			companyJobName, _JOB_GROUP_NAME, null, null, 1, TimeUnit.DAY);

		Message message = new Message();

		message.put("JOB_NAME", companyJobName);
		message.put("companyId", companyId);

		_schedulerEngine.schedule(
			trigger, StringPool.BLANK, _JOB_GROUP_NAME, message,
			StorageType.PERSISTED);
	}

	private void _testForEachCompanyId() throws Exception {
		List<Long> companyIds = new CopyOnWriteArrayList<>();

		DBPartitionUtil.forEachCompanyId(
			companyId -> {
				Assert.assertEquals(
					companyId, CompanyThreadLocal.getCompanyId());

				Assert.assertTrue(CompanyThreadLocal.isLocked());

				companyIds.add(companyId);
			});

		Assert.assertEquals(
			companyIds.toString(),
			(Long)PortalInstancePool.getDefaultCompanyId(), companyIds.get(0));

		Assert.assertEquals(
			companyIds.toString(), _getDefaultSchemaCount("Company"),
			companyIds.size());
	}

	private static final String _JOB_GROUP_NAME = "liferay/test";

	private static final String _JOB_NAME_1 = "testjob1";

	private static final String _JOB_NAME_2 = "testjob2";

	private static final int _JOBS_COUNT = 2;

	@Inject
	private ClassNameLocalService _classNameLocalService;

	@Inject
	private ResourceActionLocalService _resourceActionLocalService;

	@Inject(
		filter = "component.name=com.liferay.portal.scheduler.quartz.internal.QuartzSchedulerEngine"
	)
	private SchedulerEngine _schedulerEngine;

	@Inject(
		filter = "component.name=com.liferay.portal.scheduler.quartz.internal.QuartzTriggerFactory"
	)
	private TriggerFactory _triggerFactory;

	private static class DataSourceInvocationHandler
		implements InvocationHandler {

		@Override
		public Object invoke(Object proxy, Method method, Object[] args)
			throws Throwable {

			try {
				Object result = method.invoke(_dataSource, args);

				if ((result instanceof Connection) &&
					(Thread.currentThread() == _thread)) {

					_connections.add((Connection)result);
				}

				return result;
			}
			catch (InvocationTargetException invocationTargetException) {
				throw invocationTargetException.getTargetException();
			}
		}

		private DataSourceInvocationHandler(
			List<Connection> connections, DataSource dataSource,
			Thread thread) {

			_connections = connections;
			_dataSource = dataSource;
			_thread = thread;
		}

		private final List<Connection> _connections;
		private final DataSource _dataSource;
		private final Thread _thread;

	}

}