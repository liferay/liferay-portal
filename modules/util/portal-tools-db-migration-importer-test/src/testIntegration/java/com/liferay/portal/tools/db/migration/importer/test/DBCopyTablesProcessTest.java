/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.tools.db.migration.importer.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.function.UnsafeRunnable;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.io.unsync.UnsyncByteArrayOutputStream;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.dao.jdbc.postgresql.PostgreSQLJDBCUtil;
import com.liferay.portal.kernel.dao.db.DB;
import com.liferay.portal.kernel.dao.db.DBFactory;
import com.liferay.portal.kernel.dao.db.DBInspector;
import com.liferay.portal.kernel.dao.db.DBManagerUtil;
import com.liferay.portal.kernel.dao.db.DBType;
import com.liferay.portal.kernel.dao.jdbc.DataAccess;
import com.liferay.portal.kernel.dao.jdbc.DataSourceFactoryUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.InfrastructureUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.tools.db.migration.importer.DBCopyTablesProcess;
import com.liferay.portal.tools.db.migration.importer.jdbc.AutoBatchPreparedStatementUtil;

import java.io.PrintStream;

import java.sql.BatchUpdateException;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.ServiceLoader;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.sql.DataSource;

import org.junit.After;
import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Mariano Álvaro Sáiz
 */
@RunWith(Arquillian.class)
public class DBCopyTablesProcessTest {

	@BeforeClass
	public static void setUpClass() throws Exception {
		Assume.assumeTrue(
			System.getProperty("database.postgresql.driver") != null);

		AutoBatchPreparedStatementUtil.start();

		_targetDataSource = DataSourceFactoryUtil.initDataSource(
			System.getProperty("database.postgresql.driver"),
			System.getProperty("database.postgresql.url"),
			System.getProperty("database.postgresql.username"),
			System.getProperty("database.postgresql.password"),
			StringPool.BLANK);

		DataSource dataSource = InfrastructureUtil.getDataSource();

		_sourceDataSource = ProxyUtil.newDelegateProxyInstance(
			DataSource.class.getClassLoader(), DataSource.class,
			new Object() {

				public Connection getConnection() throws SQLException {
					Connection connection = dataSource.getConnection();

					DatabaseMetaData databaseMetaData =
						connection.getMetaData();

					DatabaseMetaData proxyDatabaseMetaData =
						ProxyUtil.newDelegateProxyInstance(
							DatabaseMetaData.class.getClassLoader(),
							DatabaseMetaData.class,
							new Object() {

								public ResultSet getColumns(
										String catalog, String schemaPattern,
										String tableNamePattern,
										String columnNamePattern)
									throws SQLException {

									return databaseMetaData.getColumns(
										catalog, schemaPattern,
										"%" + _sourceTableName + "%",
										columnNamePattern);
								}

							},
							databaseMetaData);

					return ProxyUtil.newDelegateProxyInstance(
						Connection.class.getClassLoader(), Connection.class,
						new Object() {

							public DatabaseMetaData getMetaData() {
								return proxyDatabaseMetaData;
							}

						},
						connection);
				}

			},
			dataSource);

		try (Connection connection = _targetDataSource.getConnection()) {
			DBInspector dbInspector = new DBInspector(connection);

			_targetTableName = dbInspector.normalizeName("TestTable");
		}
	}

	@AfterClass
	public static void tearDownClass() throws Exception {
		if (System.getProperty("database.postgresql.driver") == null) {
			return;
		}

		AutoBatchPreparedStatementUtil.stop();

		DataSourceFactoryUtil.destroyDataSource(_targetDataSource);
	}

	@Before
	public void setUp() throws Exception {
		_sourceTableName = _normalizeName("TestTable");
	}

	@After
	public void tearDown() throws Exception {
		_sourceDB.runSQL("DROP_TABLE_IF_EXISTS(" + _sourceTableName + ")");

		try (Connection connection = _targetDataSource.getConnection()) {
			_targetDB.runSQL(
				connection,
				"drop table if exists \"" +
					StringUtil.toLowerCase(_sourceTableName) + "\"");
		}
	}

	@Test
	@TestInfo("LPD-110216")
	public void testAddCustomPrimaryKeysAndIndexes() throws Exception {
		_sourceDB.runSQL(
			"create table TestTable (id INTEGER not null primary key, " +
				"charColumn VARCHAR(75), longColumn VARCHAR(700), testColumn " +
					"VARCHAR(75), textColumn VARCHAR(75))");

		String longIndexName = "IX_" + RandomTestUtil.randomString(61);

		_sourceDB.runSQL(
			new String[] {
				"create index " + longIndexName +
					" on TestTable (textColumn, charColumn)",
				"create index IX_TEST1 on TestTable (id, testColumn)",
				"create index IX_TEST2 on TestTable (longColumn)",
				"create index TestTable on TestTable (charColumn)",
				"create unique index IX_TEST3 on TestTable (testColumn)",
				"create unique index IX_TEST4 on TestTable (testColumn, id)",
				"create unique index IX_TEST5 on TestTable (charColumn, id)"
			});

		List<String> expectedCustomIndexInfos = ListUtil.fromArray(
			StringBundler.concat(
				"custom index testtable.",
				StringUtil.toLowerCase(longIndexName),
				": was renamed to ix_906fecd9"),
			"custom index testtable.ix_test2: was created as btree on " +
				"(left(\"longcolumn\", 676))",
			"custom index testtable.ix_test3: was not migrated because",
			"custom index testtable.ix_test5: was not migrated because " +
				"nonunique index ix_test5 already exists on the same columns",
			"custom index testtable.testtable: was renamed to ix_e1d669e2");

		List<String> expectedIndexDefinitions = ListUtil.fromArray(
			"CREATE INDEX ix_906fecd9 ON testtable USING btree (textcolumn, " +
				"charcolumn)",
			"CREATE INDEX ix_e1d669e2 ON testtable USING btree (charcolumn)",
			"CREATE INDEX ix_test1 ON testtable USING btree (id, " +
				"\"left\"((testcolumn)::text, 676))",
			"CREATE INDEX ix_test2 ON testtable USING btree " +
				"(\"left\"((longcolumn)::text, 676))",
			"CREATE INDEX ix_test5 ON testtable USING btree (charcolumn, id)",
			"CREATE UNIQUE INDEX ix_test4 ON testtable USING btree " +
				"(testcolumn, id)",
			"CREATE UNIQUE INDEX testtable_pkey ON testtable USING btree (id)");
		List<String> expectedMessages = ListUtil.fromArray(
			"created index ix_test2 on table testtable in the default schema " +
				"as a btree index on (left(\"longcolumn\", 676))",
			"unable to create unique index ix_test5 on table testtable in " +
				"the default schema because index ix_test5 already exists on " +
					"the same columns");

		DBType dbType = _sourceDB.getDBType();

		if (dbType == DBType.DB2) {
			_sourceDB.runSQL("alter table TestTable add xmlColumn XML");
		}
		else if ((dbType == DBType.MARIADB) || (dbType == DBType.MYSQL)) {
			_sourceDB.runSQL(
				new String[] {
					"create fulltext index IX_TEST7 on TestTable " +
						"(charColumn, longColumn)",
					"create unique index IX_TEST8 on TestTable " +
						"(charColumn(10), textColumn)"
				});

			if (dbType == DBType.MYSQL) {
				_sourceDB.runSQL(
					"create index IX_TEST6 on TestTable ((upper(testColumn)))");

				expectedCustomIndexInfos.add(
					"custom index testtable.ix_test6: was not migrated " +
						"because one of its columns is an expression");
				expectedMessages.add(
					"unable to create index ix_test6 on table testtable in " +
						"the default schema because one of its columns is an " +
							"expression");
			}

			expectedCustomIndexInfos.add(
				"custom index testtable.ix_test7: source fulltext, was " +
					"created as btree on (\"charcolumn\", " +
						"left(\"longcolumn\", 676))");
			expectedCustomIndexInfos.add(
				"custom index testtable.ix_test8: source prefix, was created " +
					"as unique btree on (\"charcolumn\", \"textcolumn\")");
			expectedIndexDefinitions.add(
				"CREATE INDEX ix_test7 ON testtable USING btree (charcolumn, " +
					"\"left\"((longcolumn)::text, 676))");
			expectedIndexDefinitions.add(
				"CREATE UNIQUE INDEX ix_test8 ON testtable USING btree " +
					"(charcolumn, textcolumn)");
			expectedMessages.add(
				"created fulltext index ix_test7 on table testtable in the " +
					"default schema as a btree index on (\"charcolumn\", " +
						"left(\"longcolumn\", 676))");
			expectedMessages.add(
				"created prefix index ix_test8 on table testtable in the " +
					"default schema as a unique btree index on " +
						"(\"charcolumn\", \"textcolumn\")");
		}
		else if (dbType == DBType.ORACLE) {
			_sourceDB.runSQL(
				new String[] {
					"create index IX_TEST6 on TestTable (upper(testColumn))",
					"create index IX_TEST7 on TestTable (textColumn) " +
						"indextype is ctxsys.context"
				});

			expectedCustomIndexInfos.add(
				"custom index testtable.ix_test6: was not migrated because " +
					"one of its columns is an expression");
			expectedCustomIndexInfos.add(
				"custom index testtable.ix_test7: source ctxsys.context, was " +
					"created as btree on (\"textcolumn\")");
			expectedIndexDefinitions.add(
				"CREATE INDEX ix_test7 ON testtable USING btree (textcolumn)");
			expectedMessages.add(
				"created ctxsys.context index ix_test7 on table testtable in " +
					"the default schema as a btree index on (\"textcolumn\")");
			expectedMessages.add(
				"unable to create index ix_test6 on table testtable in the " +
					"default schema because one of its columns is an " +
						"expression");
		}
		else if (dbType == DBType.SQLSERVER) {
			_sourceDB.runSQL(
				"create unique index IX_TEST7 on TestTable (textColumn) " +
					"where textColumn is not null");

			expectedCustomIndexInfos.add(
				"custom index testtable.ix_test7: source filtered, was " +
					"created as btree on (\"textcolumn\")");
			expectedIndexDefinitions.add(
				"CREATE INDEX ix_test7 ON testtable USING btree (textcolumn)");
			expectedMessages.add(
				"created filtered index ix_test7 on table testtable in the " +
					"default schema as a btree index on (\"textcolumn\")");
		}

		String[] values = RandomTestUtil.randomStrings(_TABLE_SIZE);

		_insertValues(values);

		DBCopyTablesProcess dbCopyTablesProcess = new DBCopyTablesProcess(
			_sourceDataSource, _targetDataSource);

		dbCopyTablesProcess.run();

		try (Connection connection = _targetDataSource.getConnection()) {
			_targetDB.runSQL(
				connection,
				new String[] {
					"create index ix_test1 on testtable (id, " +
						"left(testcolumn, 676))",
					"create index ix_test5 on testtable (charcolumn, id)",
					StringBundler.concat(
						"insert into testtable (id, testcolumn) values (",
						_TABLE_SIZE + 1, ", '", values[0], "')")
				});
		}

		PrintStream printStream = System.out;

		UnsyncByteArrayOutputStream unsyncByteArrayOutputStream =
			new UnsyncByteArrayOutputStream();

		System.setOut(new PrintStream(unsyncByteArrayOutputStream, true));

		try {
			dbCopyTablesProcess.addCustomPrimaryKeysAndIndexes();
		}
		finally {
			System.setOut(printStream);
		}

		Assert.assertEquals(
			ListUtil.sort(expectedMessages),
			ListUtil.sort(
				TransformUtil.transformToList(
					StringUtil.splitLines(
						unsyncByteArrayOutputStream.toString()),
					message -> {
						if (message.startsWith("Renaming ") ||
							message.contains(": ")) {

							return null;
						}

						return StringUtil.toLowerCase(message);
					})));

		Assert.assertEquals(
			ListUtil.sort(expectedCustomIndexInfos),
			ListUtil.sort(
				TransformUtil.transform(
					dbCopyTablesProcess.getCustomTableAndColumnInfos(),
					customTableAndColumnInfo -> {
						customTableAndColumnInfo = StringUtil.toLowerCase(
							customTableAndColumnInfo);

						if (!customTableAndColumnInfo.startsWith(
								"custom index ")) {

							return null;
						}

						int index = customTableAndColumnInfo.indexOf(
							" error: ");

						if (index == -1) {
							return customTableAndColumnInfo;
						}

						return customTableAndColumnInfo.substring(0, index);
					})));

		try (Connection connection = _targetDataSource.getConnection();

			PreparedStatement preparedStatement = connection.prepareStatement(
				"select replace(indexdef, current_schema() || '.', '') as " +
					"indexDefinition from pg_indexes where schemaname = " +
						"current_schema() and tablename = ?")) {

			preparedStatement.setString(1, _targetTableName);

			List<String> indexDefinitions = new ArrayList<>();

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				while (resultSet.next()) {
					indexDefinitions.add(
						resultSet.getString("indexDefinition"));
				}
			}

			Assert.assertEquals(
				ListUtil.sort(expectedIndexDefinitions),
				ListUtil.sort(indexDefinitions));
		}
	}

	@Test
	@TestInfo("LPD-110216")
	public void testAddCustomPrimaryKeysAndIndexesInPartition()
		throws Exception {

		_testInPartition(this::testAddCustomPrimaryKeysAndIndexes);
	}

	@Test
	public void testBigDecimalColumn() throws Exception {
		_testColumnTypeOf(
			Function.identity(), GetterUtil::getDouble, "BIGDECIMAL",
			() -> RandomTestUtil.nextDouble() + 0.5);
	}

	@Test
	public void testBlobColumn() throws Exception {
		_createTable("BLOB");

		Object[] values = new Object[_TABLE_SIZE];

		for (int i = 0; i < _TABLE_SIZE; i++) {
			values[i] = RandomTestUtil.randomBytes();
		}

		_insertValues(values);

		_copyTable();

		int total = 0;

		try (Connection connection = _targetDataSource.getConnection();

			PreparedStatement preparedStatement = connection.prepareStatement(
				"select testColumn from " + _targetTableName +
					" order by id ASC")) {

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				while (resultSet.next()) {
					Assert.assertArrayEquals(
						(byte[])values[total++],
						PostgreSQLJDBCUtil.getLargeObject(
							resultSet, "testColumn"));
				}
			}
		}

		Assert.assertEquals(values.length, total);
	}

	@Test
	public void testBooleanColumn() throws Exception {
		_testColumnTypeOf(
			Function.identity(), Function.identity(), "BOOLEAN",
			RandomTestUtil::randomBoolean);
	}

	@Test
	@TestInfo("LPD-118474")
	public void testCopyTableWithInvalidValue() throws Exception {
		_createTable(
			"create table TestTable (id INTEGER, testColumn VARCHAR(75))",
			"create table TestTable (id INTEGER, testColumn TIME)");

		_insertValues(new Object[] {RandomTestUtil.randomString()});

		try {
			_copyTable();

			Assert.fail();
		}
		catch (Exception exception) {
			Assert.assertEquals(
				StringBundler.concat(
					"Unable to copy column ", _normalizeName("testColumn"),
					" of table ", _sourceTableName, " in the default schema"),
				exception.getMessage());
		}
	}

	@Test
	@TestInfo("LPD-110960")
	public void testCopyTableWithTargetCheckConstraint() throws Exception {
		_createTable(
			"create table TestTable (id INTEGER, testColumn VARCHAR(75))",
			StringBundler.concat(
				"create table TestTable (id INTEGER, testColumn VARCHAR(75), ",
				"check (id <> ", RandomTestUtil.randomInt(1, _TABLE_SIZE),
				"))"));

		_insertValues(RandomTestUtil.randomStrings(_TABLE_SIZE));

		try {
			_copyTable();

			Assert.fail();
		}
		catch (Exception exception) {
			Assert.assertTrue(exception instanceof BatchUpdateException);
		}
	}

	@Test
	@TestInfo("LPD-110096")
	public void testCopyTableWithTargetOnlyColumn() throws Exception {
		_createTable(
			"create table TestTable (id INTEGER, testColumn VARCHAR(75))",
			"create table TestTable (id INTEGER, aColumn VARCHAR(75), " +
				"testColumn VARCHAR(75))");

		String[] values = RandomTestUtil.randomStrings(_TABLE_SIZE);

		_insertValues(values);

		_copyTable();

		_assertValues(
			"aColumn", Function.identity(), new Object[_TABLE_SIZE],
			Function.identity());
		_assertValues(
			"testColumn", Function.identity(), values, Function.identity());
	}

	@Test
	public void testDateColumn() throws Exception {
		_testColumnTypeOf(
			Function.identity(), Function.identity(), "DATE",
			RandomTestUtil::nextTimestamp);
	}

	@Test
	public void testDoubleColumn() throws Exception {
		_testColumnTypeOf(
			Function.identity(), GetterUtil::getDouble, "DOUBLE",
			() -> RandomTestUtil.nextDouble() + 0.5);
	}

	@Test
	@TestInfo("LPD-110100")
	public void testGetCustomTableAndColumnInfos() throws Exception {
		_sourceDB.runSQL(
			StringBundler.concat(
				"create table TestTable (id INTEGER, c",
				RandomTestUtil.randomString(63), " INTEGER)"));

		DBCopyTablesProcess dbCopyTablesProcess = _runDBCopyTablesProcess();

		String tableName = StringUtil.toLowerCase(_sourceTableName);

		Assert.assertEquals(
			Arrays.asList(
				"custom tables: none",
				StringBundler.concat(
					"custom table ", tableName,
					": not migrated because its name or the name of one of ",
					"its columns is longer than 63 bytes")),
			ListUtil.toList(
				dbCopyTablesProcess.getCustomTableAndColumnInfos(),
				StringUtil::toLowerCase));

		tearDown();

		String columnDefault = "user";
		String columnDefaultSQL = "USER";
		DBType dbType = _sourceDB.getDBType();
		String typeName = "varchar";

		if ((dbType == DBType.MARIADB) || (dbType == DBType.MYSQL)) {
			columnDefault = "user()";
			columnDefaultSQL = "(user())";
		}
		else if (dbType == DBType.ORACLE) {
			typeName = "varchar2";
		}
		else if (dbType == DBType.SQLSERVER) {
			columnDefault = "(user_name())";
			typeName = "nvarchar";
		}

		_sourceDB.runSQL(
			StringBundler.concat(
				"create table TestTable (testColumn VARCHAR(75), ",
				"defaultColumn VARCHAR(128) default ", columnDefaultSQL, ")"));

		dbCopyTablesProcess = _runDBCopyTablesProcess();

		Assert.assertEquals(
			Arrays.asList(
				"custom tables: " + tableName,
				StringBundler.concat(
					"custom column ", tableName, ".testcolumn: source ",
					typeName, ", created as varchar(75)"),
				StringBundler.concat(
					"custom column ", tableName, ".defaultcolumn: source ",
					typeName, ", created as varchar(128)"),
				StringBundler.concat(
					"custom column ", tableName, ".defaultcolumn: default ",
					columnDefault, " was not migrated because it has no ",
					"postgresql equivalent")),
			ListUtil.toList(
				dbCopyTablesProcess.getCustomTableAndColumnInfos(),
				StringUtil::toLowerCase));

		tearDown();

		List<String> expectedCustomTableAndColumnInfos = ListUtil.fromArray(
			"custom tables: none",
			StringBundler.concat(
				"custom column ", tableName, ".customcolumn: source ", typeName,
				", created as varchar(75)"));
		String fallbackColumnSQL = StringPool.BLANK;

		if (dbType == DBType.ORACLE) {
			fallbackColumnSQL = ", rowidColumn ROWID";

			expectedCustomTableAndColumnInfos.add(
				StringBundler.concat(
					"custom column ", tableName,
					".rowidcolumn: source rowid, created as text (no ",
					"equivalent postgresql type)"));
		}
		else if (dbType == DBType.SQLSERVER) {
			fallbackColumnSQL = ", variantColumn sql_variant";

			expectedCustomTableAndColumnInfos.add(
				StringBundler.concat(
					"custom column ", tableName,
					".variantcolumn: source sql_variant, created as text (no ",
					"equivalent postgresql type)"));
		}

		_createTable(
			StringBundler.concat(
				"create table TestTable (id INTEGER, customColumn ",
				"VARCHAR(75), testColumn VARCHAR(75)", fallbackColumnSQL, ")"),
			"create table TestTable (id INTEGER, testColumn VARCHAR(75))");

		dbCopyTablesProcess = _runDBCopyTablesProcess();

		Assert.assertEquals(
			expectedCustomTableAndColumnInfos,
			ListUtil.toList(
				dbCopyTablesProcess.getCustomTableAndColumnInfos(),
				StringUtil::toLowerCase));
	}

	@Test
	@TestInfo("LPD-110100")
	public void testGetCustomTableAndColumnInfosInPartition() throws Exception {
		_testInPartition(this::testGetCustomTableAndColumnInfos);
	}

	@Test
	public void testIntegerColumn() throws Exception {
		_testColumnTypeOf(
			Function.identity(), Function.identity(), "INTEGER",
			RandomTestUtil::nextInt);
	}

	@Test
	public void testLongColumn() throws Exception {
		_testColumnTypeOf(
			Function.identity(), Function.identity(), "LONG",
			RandomTestUtil::nextLong);
	}

	@Test
	public void testNullChar() throws Exception {
		_testColumnTypeOf(
			object -> StringUtil.removeSubstring(
				(String)object, StringPool.NULL_CHAR),
			Function.identity(), "VARCHAR(20)", () -> "Test\\u0000Test");
	}

	@Test
	@TestInfo({"LPD-110097", "LPD-110098", "LPD-117578", "LPD-118473"})
	public void testRunWithCustomColumns() throws Exception {
		DBType dbType = _sourceDB.getDBType();

		if (dbType == DBType.DB2) {
			_testRunWithCustomColumns(
				"bytea", value -> Arrays.toString((byte[])value),
				value -> Arrays.toString((byte[])value), "binary(16)",
				() -> Arrays.copyOf(RandomTestUtil.randomBytes(), 16));
			_testRunWithCustomColumns(
				"bytea", value -> Arrays.toString((byte[])value),
				value -> Arrays.toString((byte[])value), "varbinary(16)",
				RandomTestUtil::randomBytes);
			_testRunWithCustomColumns(
				"double precision",
				value -> GetterUtil.getDouble(String.valueOf(value)),
				Function.identity(), "real",
				() -> RandomTestUtil.randomInt(0, 99999) / 100F);
			_testRunWithCustomColumns(
				"text", Function.identity(), Function.identity(), "dbclob",
				() -> StringBundler.concat(
					RandomTestUtil.randomString(), StringPool.NEW_LINE,
					RandomTestUtil.randomString()));
			_testRunWithCustomColumns(
				"time without time zone", Function.identity(),
				Function.identity(), "time",
				() -> Time.valueOf(
					LocalTime.ofSecondOfDay(
						RandomTestUtil.randomInt(0, 86399))));
			_testRunWithCustomColumns(
				"timestamp without time zone", Function.identity(),
				Function.identity(), "date",
				() -> Date.valueOf(
					LocalDate.ofEpochDay(RandomTestUtil.randomInt(0, 36524))));
		}
		else if ((dbType == DBType.MARIADB) || (dbType == DBType.MYSQL)) {
			_testRunWithCustomColumns(
				"bytea", value -> Arrays.toString((byte[])value),
				value -> Arrays.toString((byte[])value), "bit(8)",
				() -> new byte[] {(byte)RandomTestUtil.randomInt(2, 255)});
			_testRunWithCustomColumns(
				"bytea", value -> Arrays.toString((byte[])value),
				value -> Arrays.toString((byte[])value), "varbinary(16)",
				RandomTestUtil::randomBytes);
			_testRunWithCustomColumns(
				"double precision",
				value -> GetterUtil.getDouble(String.valueOf(value)),
				Function.identity(), "float",
				() -> RandomTestUtil.randomInt(0, 99999) / 100F);
			_testRunWithCustomColumns(
				"integer", Function.identity(), Function.identity(),
				"tinyint(1)", () -> RandomTestUtil.randomInt(2, 127));
			_testRunWithCustomColumns(
				"time without time zone", Function.identity(),
				Function.identity(), "time",
				() -> Time.valueOf(
					LocalTime.ofSecondOfDay(
						RandomTestUtil.randomInt(0, 86399))));
			_testRunWithCustomColumns(
				"timestamp without time zone", Function.identity(),
				Function.identity(), "date",
				() -> Date.valueOf(
					LocalDate.ofEpochDay(RandomTestUtil.randomInt(0, 36524))));
		}
		else if (dbType == DBType.ORACLE) {
			_testRunWithCustomColumns(
				"bytea", value -> Arrays.toString((byte[])value),
				value -> Arrays.toString((byte[])value), "raw(16)",
				RandomTestUtil::randomBytes);
			_testRunWithCustomColumns(
				"character varying(10)", Function.identity(),
				Function.identity(), "nchar(10)",
				() -> RandomTestUtil.randomString(10));
			_testRunWithCustomColumns(
				"double precision",
				value -> GetterUtil.getDouble(String.valueOf(value)),
				Function.identity(), "binary_float",
				() -> RandomTestUtil.randomInt(0, 99999) / 100F);
			_testRunWithCustomColumns(
				"text", Function.identity(), Function.identity(), "nclob",
				() -> StringBundler.concat(
					RandomTestUtil.randomString(), StringPool.RETURN_NEW_LINE,
					RandomTestUtil.randomString()));
			_testRunWithCustomColumns(
				"timestamp with time zone",
				value -> Timestamp.from(Instant.from((OffsetDateTime)value)),
				Function.identity(), "timestamp with local time zone",
				() -> OffsetDateTime.ofInstant(
					Instant.ofEpochSecond(RandomTestUtil.randomInt()),
					ZoneOffset.ofHours(RandomTestUtil.randomInt(-12, 14))));
			_testRunWithCustomColumns(
				"timestamp with time zone",
				value -> Timestamp.from(Instant.from((OffsetDateTime)value)),
				Function.identity(), "timestamp with time zone",
				() -> OffsetDateTime.ofInstant(
					Instant.ofEpochSecond(RandomTestUtil.randomInt()),
					ZoneOffset.ofHours(RandomTestUtil.randomInt(-12, 14))));
			_testRunWithCustomColumns(
				"timestamp without time zone", Function.identity(),
				Function.identity(), "date",
				() -> Date.valueOf(
					LocalDate.ofEpochDay(RandomTestUtil.randomInt(0, 36524))));
		}
		else if (dbType == DBType.SQLSERVER) {
			_testRunWithCustomColumns(
				"bytea", value -> Arrays.toString((byte[])value),
				value -> Arrays.toString((byte[])value), "varbinary(16)",
				RandomTestUtil::randomBytes);
			_testRunWithCustomColumns(
				"character varying(10)", Function.identity(),
				Function.identity(), "nchar(10)",
				() -> RandomTestUtil.randomString(10));
			_testRunWithCustomColumns(
				"double precision",
				value -> GetterUtil.getDouble(String.valueOf(value)),
				Function.identity(), "real",
				() -> RandomTestUtil.randomInt(0, 99999) / 100F);
			_testRunWithCustomColumns(
				"text", Function.identity(), Function.identity(), "ntext",
				() -> StringBundler.concat(
					RandomTestUtil.randomString(), StringPool.RETURN_NEW_LINE,
					RandomTestUtil.randomString()));
			_testRunWithCustomColumns(
				"time without time zone", Function.identity(),
				Function.identity(), "time",
				() -> Time.valueOf(
					LocalTime.ofSecondOfDay(
						RandomTestUtil.randomInt(0, 86399))));
			_testRunWithCustomColumns(
				"timestamp with time zone",
				value -> Timestamp.from(Instant.from((OffsetDateTime)value)),
				Function.identity(), "datetimeoffset",
				() -> OffsetDateTime.ofInstant(
					Instant.ofEpochSecond(RandomTestUtil.randomInt()),
					ZoneOffset.ofHours(RandomTestUtil.randomInt(-12, 14))));
			_testRunWithCustomColumns(
				"timestamp without time zone", Function.identity(),
				Function.identity(), "date",
				() -> Date.valueOf(
					LocalDate.ofEpochDay(RandomTestUtil.randomInt(0, 36524))));
		}

		_testRunWithCustomColumns(
			"character varying(10)",
			value -> {
				if ((dbType == DBType.MARIADB) || (dbType == DBType.MYSQL)) {
					return value;
				}

				return value + "     ";
			},
			Function.identity(), "char(10)",
			() -> RandomTestUtil.randomString(5));

		_testRunWithCustomColumns();
	}

	@Test
	@TestInfo("LPD-110097")
	public void testRunWithCustomColumnsInPartition() throws Exception {
		_testInPartition(this::_testRunWithCustomColumns);
	}

	@Test
	@TestInfo("LPD-110099")
	public void testRunWithCustomTables() throws Exception {
		_testRunWithCustomTables();
	}

	@Test
	@TestInfo("LPD-110099")
	public void testRunWithCustomTablesInPartition() throws Exception {
		_testInPartition(this::_testRunWithCustomTables);
	}

	@Test
	@TestInfo("LPD-110099")
	public void testRunWithLongTableName() throws Exception {
		String tableName =
			"TestTableWithANameLongerThanTheSixtyThreeBytesPostgreSQLAllowsXX";

		_sourceTableName = _normalizeName(tableName);

		_sourceDB.runSQL("create table " + tableName + " (id INTEGER)");

		_runDBCopyTablesProcess();

		try (Connection connection = _targetDataSource.getConnection();

			PreparedStatement preparedStatement = connection.prepareStatement(
				"select count(*) as count_ from pg_class where relname = ?")) {

			preparedStatement.setString(
				1, StringUtil.toLowerCase(tableName.substring(0, 63)));

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				Assert.assertTrue(resultSet.next());
				Assert.assertEquals(0, resultSet.getInt("count_"));
			}
		}
	}

	@Test
	@TestInfo("LPD-110099")
	public void testRunWithReservedWords() throws Exception {
		_sourceTableName = _normalizeName("verbose");

		try (Connection connection = DataAccess.getConnection()) {
			DatabaseMetaData databaseMetaData = connection.getMetaData();

			String identifierQuoteString =
				databaseMetaData.getIdentifierQuoteString();

			_sourceDB.runSQL(
				StringBundler.concat(
					"create table verbose (id INTEGER, freeze INTEGER, ",
					identifierQuoteString, "order", identifierQuoteString,
					" INTEGER)"));

			_sourceDB.runSQL(
				StringBundler.concat(
					"insert into verbose (id, freeze, ", identifierQuoteString,
					"order", identifierQuoteString, ") values (1, 2, 3)"));
		}

		_runDBCopyTablesProcess();

		try (Connection connection = _targetDataSource.getConnection();

			PreparedStatement preparedStatement = connection.prepareStatement(
				"select \"id\", \"freeze\", \"order\" from \"verbose\"");

			ResultSet resultSet = preparedStatement.executeQuery()) {

			Assert.assertTrue(resultSet.next());
			Assert.assertEquals(2, resultSet.getInt("freeze"));
			Assert.assertEquals(1, resultSet.getInt("id"));
			Assert.assertEquals(3, resultSet.getInt("order"));
			Assert.assertFalse(resultSet.next());
		}
	}

	@Test
	@TestInfo("LPD-110099")
	public void testRunWithToolTables() throws Exception {
		Assume.assumeTrue(_sourceDB.getDBType() == DBType.ORACLE);

		_sourceDB.runSQL(
			"create table TestTable (id INTEGER, testColumn VARCHAR(75))");

		_sourceDB.runSQL(
			"create index TestTable_Text on TestTable (testColumn) indextype " +
				"is ctxsys.context");

		_sourceDB.runSQL(
			"create materialized view log on TestTable with rowid");

		_runDBCopyTablesProcess();

		try (Connection connection = _targetDataSource.getConnection();

			PreparedStatement preparedStatement = connection.prepareStatement(
				"select relname from pg_class where relname like ? order by " +
					"relname")) {

			preparedStatement.setString(1, "%testtable%");

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				Assert.assertTrue(resultSet.next());
				Assert.assertEquals(
					"testtable", resultSet.getString("relname"));
				Assert.assertFalse(resultSet.next());
			}
		}
	}

	@Test
	public void testSblobColumn() throws Exception {
		_createTable("SBLOB");

		Object[] values = new Object[_TABLE_SIZE];

		for (int i = 0; i < _TABLE_SIZE; i++) {
			values[i] = RandomTestUtil.randomBytes();
		}

		_insertValues(values);

		_copyTable();

		int total = 0;

		try (Connection connection = _targetDataSource.getConnection();

			PreparedStatement preparedStatement = connection.prepareStatement(
				"select testColumn from " + _targetTableName +
					" order by id ASC")) {

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				while (resultSet.next()) {
					Assert.assertArrayEquals(
						(byte[])values[total++],
						resultSet.getBytes("testColumn"));
				}
			}
		}

		Assert.assertEquals(values.length, total);
	}

	@Test
	public void testStringColumn() throws Exception {
		_testColumnTypeOf(
			Function.identity(), Function.identity(), "STRING",
			RandomTestUtil::randomString);
	}

	@Test
	@TestInfo("LPD-110961")
	public void testTextColumn() throws Exception {
		_testColumnTypeOf(
			Function.identity(), Function.identity(), "TEXT",
			() -> StringBundler.concat(
				StringPool.NEW_LINE, StringPool.NEW_LINE,
				RandomTestUtil.randomString(), StringPool.RETURN_NEW_LINE,
				RandomTestUtil.randomString(), StringPool.RETURN,
				RandomTestUtil.randomString(), StringPool.NEW_LINE));
	}

	@Test
	public void testVarcharColumn() throws Exception {
		_testColumnTypeOf(
			Function.identity(), Function.identity(), "VARCHAR(10)",
			() -> RandomTestUtil.randomString(10));
	}

	private void _assertColumnDefault(
			String columnName, String expectedColumnDefault)
		throws Exception {

		try (Connection connection = _targetDataSource.getConnection();

			PreparedStatement preparedStatement = connection.prepareStatement(
				"select column_default from information_schema.columns where " +
					"table_schema = current_schema() and table_name = ? and " +
						"column_name = ?")) {

			preparedStatement.setString(1, _targetTableName);
			preparedStatement.setString(2, StringUtil.toLowerCase(columnName));

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				Assert.assertTrue(resultSet.next());
				Assert.assertEquals(
					expectedColumnDefault,
					resultSet.getString("column_default"));
			}
		}
	}

	private void _assertColumnType(String columnName, String expectedColumnType)
		throws Exception {

		try (Connection connection = _targetDataSource.getConnection();

			PreparedStatement preparedStatement = connection.prepareStatement(
				"select format_type(atttypid, atttypmod) || case when " +
					"attnotnull then ' not null' else '' end as columnType " +
						"from pg_attribute where attrelid = ?::regclass and " +
							"attname = ?")) {

			preparedStatement.setString(1, _targetTableName);
			preparedStatement.setString(2, StringUtil.toLowerCase(columnName));

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				Assert.assertTrue(resultSet.next());
				Assert.assertEquals(
					expectedColumnType, resultSet.getString("columnType"));
			}
		}
	}

	private void _assertValues(
			String columnName, Function<Object, Object> expectedFunction,
			Object[] expectedValues, Function<Object, Object> getFunction)
		throws Exception {

		int total = 0;

		try (Connection connection = _targetDataSource.getConnection();

			PreparedStatement preparedStatement = connection.prepareStatement(
				StringBundler.concat(
					"select ", columnName, " from ", _targetTableName,
					" order by id ASC"))) {

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				while (resultSet.next()) {
					Assert.assertEquals(
						expectedFunction.apply(expectedValues[total++]),
						getFunction.apply(resultSet.getObject(columnName)));
				}
			}
		}

		Assert.assertEquals(expectedValues.length, total);
	}

	private void _copyTable() {
		DBCopyTablesProcess dbCopyTablesProcess = new DBCopyTablesProcess(
			_sourceDataSource, _targetDataSource);

		ReflectionTestUtil.invoke(
			dbCopyTablesProcess, "_loadColumnsMetadata", new Class<?>[0]);

		ReflectionTestUtil.invoke(
			dbCopyTablesProcess, "_copyTable",
			new Class<?>[] {String.class, String.class}, _sourceTableName,
			_targetTableName);
	}

	private void _createTable(String columnType) throws Exception {
		String createTableSQL =
			"create table TestTable (id INTEGER, testColumn " + columnType +
				")";

		_createTable(createTableSQL, createTableSQL);
	}

	private void _createTable(
			String sourceCreateTableSQL, String targetCreateTableSQL)
		throws Exception {

		_sourceDB.runSQL(sourceCreateTableSQL);

		try (Connection connection = _targetDataSource.getConnection()) {
			_targetDB.runSQL(connection, targetCreateTableSQL);
		}
	}

	private DB _getDB() {
		ServiceLoader<DBFactory> serviceLoader = ServiceLoader.load(
			DBFactory.class, DBFactory.class.getClassLoader());

		for (DBFactory dbFactory : serviceLoader) {
			if (dbFactory.getDBType() == DBType.POSTGRESQL) {
				return dbFactory.create(0, 0);
			}
		}

		throw new IllegalStateException(
			"Unable to load database type " + DBType.POSTGRESQL);
	}

	private void _insertValues(Object[] values) throws Exception {
		try (Connection connection = DataAccess.getConnection();

			PreparedStatement preparedStatement =
				com.liferay.portal.kernel.dao.jdbc.
					AutoBatchPreparedStatementUtil.autoBatch(
						connection,
						"insert into " + _sourceTableName +
							"(id, testColumn) values(?, ?)")) {

			int id = 0;

			for (Object value : values) {
				preparedStatement.setInt(1, ++id);

				if (value instanceof byte[]) {
					preparedStatement.setBytes(2, (byte[])value);
				}
				else {
					preparedStatement.setObject(2, value);
				}

				preparedStatement.addBatch();
			}

			preparedStatement.executeBatch();
		}
	}

	private String _normalizeName(String name) throws Exception {
		try (Connection connection = DataAccess.getConnection()) {
			DBInspector dbInspector = new DBInspector(connection);

			return dbInspector.normalizeName(name);
		}
	}

	private DBCopyTablesProcess _runDBCopyTablesProcess() throws Exception {
		DBCopyTablesProcess dbCopyTablesProcess = new DBCopyTablesProcess(
			_sourceDataSource, _targetDataSource);

		dbCopyTablesProcess.run();

		return dbCopyTablesProcess;
	}

	private void _testColumnTypeOf(
			Function<Object, Object> expectedFunction,
			Function<Object, Object> getFunction, String type,
			Supplier<Object> valueSupplier)
		throws Exception {

		_createTable(type);

		Object[] values = new Object[_TABLE_SIZE];

		for (int i = 0; i < _TABLE_SIZE; i++) {
			values[i] = valueSupplier.get();
		}

		_insertValues(values);

		_copyTable();

		_assertValues("testColumn", expectedFunction, values, getFunction);
	}

	private void _testInPartition(UnsafeRunnable<Exception> unsafeRunnable)
		throws Exception {

		String partitionName = "test" + RandomTestUtil.randomInt();

		try (Connection connection = _targetDataSource.getConnection()) {
			_targetDB.runSQL(connection, "create schema " + partitionName);
		}

		DataSource targetDataSource = _targetDataSource;

		_targetDataSource = DataSourceFactoryUtil.initDataSource(
			System.getProperty("database.postgresql.driver"),
			System.getProperty("database.postgresql.url") + "?currentSchema=" +
				partitionName,
			System.getProperty("database.postgresql.username"),
			System.getProperty("database.postgresql.password"),
			StringPool.BLANK);

		try {
			unsafeRunnable.run();
		}
		finally {
			DataSourceFactoryUtil.destroyDataSource(_targetDataSource);

			_targetDataSource = targetDataSource;

			try (Connection connection = _targetDataSource.getConnection()) {
				_targetDB.runSQL(
					connection, "drop schema " + partitionName + " cascade");
			}
		}
	}

	private void _testRunWithCustomColumns() throws Exception {
		int longColumnDefaultValue = RandomTestUtil.randomInt();

		_createTable(
			StringBundler.concat(
				"create table TestTable (id INTEGER, charColumn CHAR(10), ",
				"longColumn LONG default ", longColumnDefaultValue,
				", testColumn VARCHAR(75))"),
			"create table TestTable (id INTEGER, testColumn VARCHAR(75))");

		_insertValues(RandomTestUtil.randomStrings(_TABLE_SIZE));

		String charColumnValue = RandomTestUtil.randomString(10);
		long longColumnValue = RandomTestUtil.randomLong();

		_sourceDB.runSQL(
			StringBundler.concat(
				"update TestTable set charColumn = '", charColumnValue,
				"', longColumn = ", longColumnValue));

		_runDBCopyTablesProcess();

		_assertColumnType("charColumn", "character varying(10)");
		_assertColumnDefault(
			"longColumn", String.valueOf(longColumnDefaultValue));

		if (_sourceDB.getDBType() == DBType.ORACLE) {
			_assertColumnType("longColumn", "numeric(30,0)");
		}
		else {
			_assertColumnType("longColumn", "bigint");
		}

		_assertValues(
			"charColumn", value -> charColumnValue, new Object[_TABLE_SIZE],
			Function.identity());
		_assertValues(
			"longColumn", value -> longColumnValue, new Object[_TABLE_SIZE],
			GetterUtil::getLong);
	}

	private void _testRunWithCustomColumns(
			String expectedColumnType,
			Function<Object, Object> expectedFunction,
			Function<Object, Object> getFunction, String type,
			Supplier<Object> valueSupplier)
		throws Exception {

		_createTable(
			"create table TestTable (id INTEGER, testColumn " + type + ")",
			"create table TestTable (id INTEGER)");

		Object[] values = new Object[_TABLE_SIZE];

		for (int i = 0; i < _TABLE_SIZE; i++) {
			values[i] = valueSupplier.get();
		}

		_insertValues(values);

		_runDBCopyTablesProcess();

		_assertColumnType("testColumn", expectedColumnType);

		_assertValues("testColumn", expectedFunction, values, getFunction);

		tearDown();
	}

	private void _testRunWithCustomTables() throws Exception {
		DBType dbType = _sourceDB.getDBType();

		String dateColumnSQL = "DATE default CURRENT_TIMESTAMP";
		String identityColumnSQL = "LONG not null primary key IDENTITY";
		String uuidColumnSQL = "VARCHAR(36)";

		if ((dbType == DBType.MARIADB) || (dbType == DBType.MYSQL)) {
			dateColumnSQL = "datetime(6) default current_timestamp(6)";
			uuidColumnSQL = "VARCHAR(36) default (uuid())";
		}
		else if (dbType == DBType.ORACLE) {
			identityColumnSQL = "LONG generated by default as identity";
		}
		else if (dbType == DBType.SQLSERVER) {
			uuidColumnSQL = "VARCHAR(36) default newid()";
		}

		String quotedDefaultColumnValue = RandomTestUtil.randomString() + "''s";

		_sourceDB.runSQL(
			StringBundler.concat(
				"create table TestTable (id INTEGER, booleanColumn BOOLEAN ",
				"default TRUE, charColumn CHAR(10), dateColumn ", dateColumnSQL,
				", defaultColumn VARCHAR(75) default '",
				quotedDefaultColumnValue, "', identityColumn ",
				identityColumnSQL, ", testColumn VARCHAR(75) not null, ",
				"uuidColumn ", uuidColumnSQL, ")"));

		String[] values = RandomTestUtil.randomStrings(_TABLE_SIZE);

		_insertValues(values);

		_runDBCopyTablesProcess();

		if (dbType == DBType.SQLSERVER) {
			_assertColumnDefault("booleanColumn", "true");
		}
		else {
			_assertColumnDefault("booleanColumn", "1");
		}

		_assertColumnDefault("dateColumn", "CURRENT_TIMESTAMP");
		_assertColumnDefault(
			"defaultColumn",
			"'" + quotedDefaultColumnValue + "'::character varying");

		if ((dbType == DBType.DB2) || (dbType == DBType.ORACLE)) {
			_assertColumnDefault("uuidColumn", null);
		}
		else {
			_assertColumnDefault("uuidColumn", "gen_random_uuid()");
		}

		_assertColumnType("charColumn", "character varying(10)");

		if (dbType == DBType.ORACLE) {
			_assertColumnType("id", "numeric(30,0)");
		}
		else {
			_assertColumnType("id", "integer");
		}

		_assertColumnType("identityColumn", "bigint not null");
		_assertColumnType("testColumn", "character varying(75) not null");

		try (Connection connection = _targetDataSource.getConnection();

			PreparedStatement preparedStatement = connection.prepareStatement(
				"select attname from pg_attribute where attrelid = " +
					"?::regclass and attnum > 0 order by attnum")) {

			preparedStatement.setString(1, _targetTableName);

			List<String> columnNames = new ArrayList<>();

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				while (resultSet.next()) {
					columnNames.add(resultSet.getString("attname"));
				}
			}

			Assert.assertEquals(
				Arrays.asList(
					"id", "booleancolumn", "charcolumn", "datecolumn",
					"defaultcolumn", "identitycolumn", "testcolumn",
					"uuidcolumn"),
				columnNames);
		}

		_assertValues(
			"charColumn", value -> null, new Object[_TABLE_SIZE],
			Function.identity());
		_assertValues(
			"testColumn", Function.identity(), values, Function.identity());

		try (Connection connection = _targetDataSource.getConnection()) {
			_targetDB.runSQL(
				connection,
				StringBundler.concat(
					"insert into ", _targetTableName, " (id, testColumn) ",
					"values (", _TABLE_SIZE + 1, ", '",
					RandomTestUtil.randomString(), "')"));
		}

		try (Connection connection = _targetDataSource.getConnection();

			PreparedStatement preparedStatement = connection.prepareStatement(
				StringBundler.concat(
					"select identityColumn, (select max(identityColumn) from ",
					_targetTableName, " where id <= ?) as maxIdentityColumn ",
					"from ", _targetTableName, " where id = ?"))) {

			preparedStatement.setInt(1, _TABLE_SIZE);
			preparedStatement.setInt(2, _TABLE_SIZE + 1);

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				Assert.assertTrue(resultSet.next());
				Assert.assertEquals(
					resultSet.getLong("maxIdentityColumn") + 1,
					resultSet.getLong("identityColumn"));
			}
		}
	}

	private static final int _TABLE_SIZE = 5000;

	private static DataSource _sourceDataSource;
	private static String _sourceTableName;
	private static DataSource _targetDataSource;
	private static String _targetTableName;

	private final DB _sourceDB = DBManagerUtil.getDB();
	private final DB _targetDB = _getDB();

}