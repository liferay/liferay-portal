/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.rest.internal.manager.v1_0.test;

import com.liferay.account.constants.AccountConstants;
import com.liferay.account.constants.AccountRoleConstants;
import com.liferay.account.exception.NoSuchGroupException;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.model.AccountEntryUserRel;
import com.liferay.account.service.AccountEntryLocalService;
import com.liferay.account.service.AccountEntryOrganizationRelLocalService;
import com.liferay.account.service.AccountEntryUserRelLocalService;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.entry.rel.service.AssetEntryAssetCategoryRelLocalService;
import com.liferay.asset.kernel.exception.NoSuchCategoryException;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetCategoryConstants;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.model.AssetVocabularyConstants;
import com.liferay.asset.kernel.service.AssetCategoryLocalService;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.asset.kernel.service.AssetVocabularyLocalService;
import com.liferay.commerce.product.model.CPDefinition;
import com.liferay.commerce.product.model.CommerceCatalog;
import com.liferay.commerce.product.test.util.CPTestUtil;
import com.liferay.commerce.product.type.simple.constants.SimpleCPTypeConstants;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.document.library.helper.DLURLHelper;
import com.liferay.document.library.kernel.exception.NoSuchFileEntryException;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFileEntryTypeConstants;
import com.liferay.document.library.kernel.model.DLFolder;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppService;
import com.liferay.document.library.kernel.service.DLFileEntryLocalService;
import com.liferay.document.library.kernel.service.DLFileEntryService;
import com.liferay.document.library.kernel.service.DLFolderService;
import com.liferay.document.library.test.util.DLTestUtil;
import com.liferay.exportimport.kernel.lar.ExportImportThreadLocal;
import com.liferay.exportimport.report.constants.ExportImportReportEntryConstants;
import com.liferay.exportimport.report.exception.NoSuchExportImportReportEntryException;
import com.liferay.exportimport.report.model.ExportImportReportEntry;
import com.liferay.exportimport.report.service.ExportImportReportEntryLocalService;
import com.liferay.exportimport.test.util.ExportImportConfigurationTemporarySwapper;
import com.liferay.headless.delivery.dto.v1_0.Creator;
import com.liferay.list.type.entry.util.ListTypeEntryUtil;
import com.liferay.list.type.model.ListTypeDefinition;
import com.liferay.list.type.model.ListTypeEntry;
import com.liferay.list.type.service.ListTypeEntryLocalService;
import com.liferay.object.action.util.ObjectActionThreadLocal;
import com.liferay.object.constants.ObjectActionExecutorConstants;
import com.liferay.object.constants.ObjectActionKeys;
import com.liferay.object.constants.ObjectActionTriggerConstants;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectDefinitionSettingConstants;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectFieldSettingConstants;
import com.liferay.object.constants.ObjectFieldValidationConstants;
import com.liferay.object.constants.ObjectFilterConstants;
import com.liferay.object.constants.ObjectRelationshipConstants;
import com.liferay.object.exception.NoSuchObjectEntryException;
import com.liferay.object.exception.NoSuchObjectEntryFolderException;
import com.liferay.object.exception.ObjectDefinitionAccountEntryRestrictedException;
import com.liferay.object.exception.ObjectDefinitionScopeException;
import com.liferay.object.exception.ObjectEntryDefaultLanguageIdException;
import com.liferay.object.exception.ObjectEntryValuesException;
import com.liferay.object.exception.ObjectRelationshipDeletionTypeException;
import com.liferay.object.exception.RequiredObjectEntryVersionException;
import com.liferay.object.exception.RequiredObjectRelationshipException;
import com.liferay.object.field.builder.AggregationObjectFieldBuilder;
import com.liferay.object.field.builder.AssigneeObjectFieldBuilder;
import com.liferay.object.field.builder.AttachmentObjectFieldBuilder;
import com.liferay.object.field.builder.BooleanObjectFieldBuilder;
import com.liferay.object.field.builder.DateObjectFieldBuilder;
import com.liferay.object.field.builder.DateTimeObjectFieldBuilder;
import com.liferay.object.field.builder.DecimalObjectFieldBuilder;
import com.liferay.object.field.builder.FormulaObjectFieldBuilder;
import com.liferay.object.field.builder.IntegerObjectFieldBuilder;
import com.liferay.object.field.builder.LongIntegerObjectFieldBuilder;
import com.liferay.object.field.builder.LongTextObjectFieldBuilder;
import com.liferay.object.field.builder.MultiselectPicklistObjectFieldBuilder;
import com.liferay.object.field.builder.PicklistObjectFieldBuilder;
import com.liferay.object.field.builder.PrecisionDecimalObjectFieldBuilder;
import com.liferay.object.field.builder.RichTextObjectFieldBuilder;
import com.liferay.object.field.builder.TextObjectFieldBuilder;
import com.liferay.object.field.setting.builder.ObjectFieldSettingBuilder;
import com.liferay.object.field.setting.util.ObjectFieldSettingUtil;
import com.liferay.object.field.util.ObjectFieldUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectDefinitionSetting;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.model.ObjectEntryVersion;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectFieldSetting;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.rest.dto.v1_0.Assignee;
import com.liferay.object.rest.dto.v1_0.FileEntry;
import com.liferay.object.rest.dto.v1_0.Link;
import com.liferay.object.rest.dto.v1_0.ListEntry;
import com.liferay.object.rest.dto.v1_0.ObjectEntry;
import com.liferay.object.rest.dto.v1_0.ParentTaxonomyCategory;
import com.liferay.object.rest.dto.v1_0.ParentTaxonomyVocabulary;
import com.liferay.object.rest.dto.v1_0.Status;
import com.liferay.object.rest.dto.v1_0.SubscribedObjectEntryFolderBrief;
import com.liferay.object.rest.dto.v1_0.SystemProperties;
import com.liferay.object.rest.dto.v1_0.TaxonomyCategoryBrief;
import com.liferay.object.rest.dto.v1_0.Version;
import com.liferay.object.rest.manager.v1_0.DefaultObjectEntryManager;
import com.liferay.object.rest.manager.v1_0.ObjectEntryManager;
import com.liferay.object.rest.test.util.BaseObjectEntryManagerImplTestCase;
import com.liferay.object.rest.test.util.ObjectEntryTestUtil;
import com.liferay.object.rest.test.util.ObjectRelationshipTestUtil;
import com.liferay.object.service.ObjectActionLocalService;
import com.liferay.object.service.ObjectDefinitionSettingLocalService;
import com.liferay.object.service.ObjectEntryFolderLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectEntryVersionLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.object.service.ObjectFieldService;
import com.liferay.object.service.ObjectFieldSettingLocalService;
import com.liferay.object.service.ObjectFilterLocalService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.object.test.util.ObjectEntryFolderTestUtil;
import com.liferay.object.test.util.TreeTestUtil;
import com.liferay.object.tree.Edge;
import com.liferay.object.tree.Node;
import com.liferay.object.tree.Tree;
import com.liferay.object.tree.constants.TreeConstants;
import com.liferay.petra.function.UnsafeBiFunction;
import com.liferay.petra.function.UnsafeConsumer;
import com.liferay.petra.function.UnsafeTriConsumer;
import com.liferay.petra.function.UnsafeTriFunction;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.NoSuchRoleException;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.lazy.referencing.LazyReferencingThreadLocal;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Organization;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.search.Field;
import com.liferay.portal.kernel.search.Sort;
import com.liferay.portal.kernel.search.SortFactoryUtil;
import com.liferay.portal.kernel.search.filter.Filter;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.GroupLocalServiceUtil;
import com.liferay.portal.kernel.service.OrganizationLocalService;
import com.liferay.portal.kernel.service.PersistedModelLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserGroupRoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.WorkflowDefinitionLinkLocalService;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.constants.TestDataConstants;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.OrganizationTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.DateFormatFactoryUtil;
import com.liferay.portal.kernel.util.DateUtil;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HtmlParserUtil;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.LinkedHashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.MimeTypesUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.TempFileEntryUtil;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.search.document.Document;
import com.liferay.portal.search.hits.SearchHit;
import com.liferay.portal.search.hits.SearchHits;
import com.liferay.portal.search.searcher.SearchRequestBuilderFactory;
import com.liferay.portal.search.searcher.SearchResponse;
import com.liferay.portal.search.searcher.Searcher;
import com.liferay.portal.security.script.management.test.rule.ScriptManagementConfigurationTestRule;
import com.liferay.portal.service.PersistedModelLocalServiceRegistryUtil;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.FeatureFlags;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.vulcan.aggregation.Aggregation;
import com.liferay.portal.vulcan.aggregation.Facet;
import com.liferay.portal.vulcan.dto.converter.DTOConverterContext;
import com.liferay.portal.vulcan.dto.converter.DefaultDTOConverterContext;
import com.liferay.portal.vulcan.fields.NestedFieldsContext;
import com.liferay.portal.vulcan.fields.NestedFieldsContextThreadLocal;
import com.liferay.portal.vulcan.pagination.Page;
import com.liferay.portal.vulcan.pagination.Pagination;
import com.liferay.portal.vulcan.permission.Permission;
import com.liferay.portal.vulcan.scope.Scope;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;
import com.liferay.subscription.service.SubscriptionLocalService;

import jakarta.ws.rs.core.MultivaluedHashMap;
import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.PathSegment;
import jakarta.ws.rs.core.UriBuilder;
import jakarta.ws.rs.core.UriInfo;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.Serializable;

import java.math.BigDecimal;

import java.net.URI;

import java.sql.Timestamp;

import java.text.DateFormat;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;

import org.hamcrest.CoreMatchers;

import org.junit.After;
import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestName;
import org.junit.runner.RunWith;

import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;

/**
 * @author Feliphe Marinho
 */
@FeatureFlags(
	featureFlags = {
		@FeatureFlag(value = "LPS-164801"), @FeatureFlag("LPS-172017")
	}
)
@RunWith(Arquillian.class)
public class DefaultObjectEntryManagerImplTest
	extends BaseObjectEntryManagerImplTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE,
			ScriptManagementConfigurationTestRule.INSTANCE);

	@BeforeClass
	public static void setUpClass() throws Exception {
		companyId = TestPropsValues.getCompanyId();

		_accountEntryObjectDefinition =
			objectDefinitionLocalService.fetchObjectDefinition(
				companyId, "AccountEntry");

		_defaultObjectEntryManager =
			(DefaultObjectEntryManager)_objectEntryManager;
		_group = GroupTestUtil.addGroup();
		_originalName = PrincipalThreadLocal.getName();
		_originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();
		_simpleDateFormat = DateFormatFactoryUtil.getSimpleDateFormat(
			"yyyy-MM-dd");

		adminUser = TestPropsValues.getUser();

		_simpleDTOConverterContext = new DefaultDTOConverterContext(
			false, Collections.emptyMap(), dtoConverterRegistry, null,
			LocaleUtil.getDefault(), null, adminUser);

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(adminUser));

		PrincipalThreadLocal.setName(adminUser.getUserId());

		_companyObjectDefinitionA = _addObjectDefinition();
		_companyObjectDefinitionAA = _addObjectDefinition();

		_companyObjectRelationshipA_AA = TreeTestUtil.bind(
			_companyObjectDefinitionA.getObjectDefinitionId(),
			_companyObjectDefinitionAA.getObjectDefinitionId(),
			_objectRelationshipLocalService);

		_companyObjectDefinitionB = _addObjectDefinition();

		_companyObjectRelationshipB_AA = TreeTestUtil.bind(
			_companyObjectDefinitionB.getObjectDefinitionId(),
			_companyObjectDefinitionAA.getObjectDefinitionId(),
			_objectRelationshipLocalService);

		_companyObjectEntryA = _addObjectEntry(
			_companyObjectDefinitionA, Collections.emptyMap());
		_companyObjectEntryB = _addObjectEntry(
			_companyObjectDefinitionB, Collections.emptyMap());

		_companyObjectRelationshipA_AAObjectField2 =
			_objectFieldLocalService.getObjectField(
				_companyObjectRelationshipA_AA.getObjectFieldId2());
		_companyObjectRelationshipB_AAObjectField2 =
			_objectFieldLocalService.getObjectField(
				_companyObjectRelationshipB_AA.getObjectFieldId2());

		_siteObjectDefinitionA =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Collections.singletonList(
					new TextObjectFieldBuilder(
					).indexed(
						true
					).labelMap(
						RandomTestUtil.randomLocaleStringMap()
					).name(
						"textObjectFieldName"
					).build()),
				ObjectDefinitionConstants.SCOPE_SITE);
		_siteObjectDefinitionAA =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Collections.singletonList(
					new TextObjectFieldBuilder(
					).indexed(
						true
					).labelMap(
						RandomTestUtil.randomLocaleStringMap()
					).name(
						"textObjectFieldName"
					).build()),
				ObjectDefinitionConstants.SCOPE_SITE);

		_siteObjectRelationshipA_AA = TreeTestUtil.bind(
			_siteObjectDefinitionA.getObjectDefinitionId(),
			_siteObjectDefinitionAA.getObjectDefinitionId(),
			_objectRelationshipLocalService);

		_siteObjectDefinitionB =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Collections.singletonList(
					new TextObjectFieldBuilder(
					).labelMap(
						RandomTestUtil.randomLocaleStringMap()
					).name(
						"textObjectFieldName"
					).build()),
				ObjectDefinitionConstants.SCOPE_SITE);

		_siteObjectRelationshipB_AA = TreeTestUtil.bind(
			_siteObjectDefinitionB.getObjectDefinitionId(),
			_siteObjectDefinitionAA.getObjectDefinitionId(),
			_objectRelationshipLocalService);

		_siteObjectEntryA = _addObjectEntry(
			_siteObjectDefinitionA,
			new ObjectEntry() {
				{
					properties = new HashMap<>(Collections.emptyMap());
				}
			},
			_group.getGroupKey());
		_siteObjectEntryB = _addObjectEntry(
			_siteObjectDefinitionB,
			new ObjectEntry() {
				{
					properties = new HashMap<>(Collections.emptyMap());
				}
			},
			_group.getGroupKey());

		_siteObjectRelationshipA_AAObjectField2 =
			_objectFieldLocalService.getObjectField(
				_siteObjectRelationshipA_AA.getObjectFieldId2());
		_siteObjectRelationshipB_AAObjectField2 =
			_objectFieldLocalService.getObjectField(
				_siteObjectRelationshipB_AA.getObjectFieldId2());
	}

	@AfterClass
	public static void tearDownClass() throws Exception {
		TreeTestUtil.deleteObjectDefinitionHierarchy(
			objectDefinitionLocalService,
			new String[] {
				_companyObjectDefinitionA.getName(),
				_companyObjectDefinitionB.getName(),
				_companyObjectDefinitionAA.getName()
			},
			_objectEntryLocalService, _objectRelationshipLocalService);
		TreeTestUtil.deleteObjectDefinitionHierarchy(
			objectDefinitionLocalService,
			new String[] {
				_siteObjectDefinitionA.getName(),
				_siteObjectDefinitionB.getName(),
				_siteObjectDefinitionAA.getName()
			},
			_objectEntryLocalService, _objectRelationshipLocalService);

		GroupLocalServiceUtil.deleteGroup(_group);

		PermissionThreadLocal.setPermissionChecker(_originalPermissionChecker);

		PrincipalThreadLocal.setName(_originalName);
	}

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		_depotEntry = _addDepotEntry();

		listTypeDefinition =
			listTypeDefinitionLocalService.addListTypeDefinition(
				null, adminUser.getUserId(),
				Collections.singletonMap(
					LocaleUtil.US, RandomTestUtil.randomString()),
				false, Collections.emptyList(), new ServiceContext());

		_listTypeEntryKey1 = _addListTypeEntry();
		_listTypeEntryKey2 = _addListTypeEntry();
		_listTypeEntryKey3 = _addListTypeEntry();
		_listTypeEntryKey4 = _addListTypeEntry();

		_localizedMultiselectPicklistObjectFieldName =
			"a" + RandomTestUtil.randomString();

		_localizedObjectFieldI18nValues = HashMapBuilder.<String, Object>put(
			_localizedMultiselectPicklistObjectFieldName + "_i18n",
			HashMapBuilder.put(
				"en_US", Arrays.asList(_listTypeEntryKey3, _listTypeEntryKey4)
			).put(
				"pt_BR", Arrays.asList(_listTypeEntryKey4)
			).build()
		).put(
			"localizedBooleanObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US", true
			).put(
				"pt_BR", false
			).build()
		).put(
			"localizedDateObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US", "2024-01-01"
			).put(
				"pt_BR", "2025-01-01"
			).build()
		).put(
			"localizedDateTimeObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US", "2024-04-04T04:04:04.000Z"
			).put(
				"pt_BR", "2025-05-05T05:05:05.000Z"
			).build()
		).put(
			"localizedDecimalObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US", 5.0
			).put(
				"pt_BR", 2.7
			).build()
		).put(
			"localizedIntegerObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US", 50
			).put(
				"pt_BR", 27
			).build()
		).put(
			"localizedLongIntegerObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US", 50L
			).put(
				"pt_BR", 27L
			).build()
		).put(
			"localizedLongTextObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US", "en_US localizedLongTextObjectFieldValue"
			).put(
				"pt_BR", "pt_BR localizedLongTextObjectFieldValue"
			).build()
		).put(
			"localizedPicklistObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US",
				HashMapBuilder.put(
					"key", _listTypeEntryKey1
				).build()
			).put(
				"pt_BR",
				HashMapBuilder.put(
					"key", _listTypeEntryKey2
				).build()
			).build()
		).put(
			"localizedPrecisionDecimalObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US", new BigDecimal("0.18775433729")
			).put(
				"pt_BR", new BigDecimal("0.03750624632")
			).build()
		).put(
			"localizedRichTextObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US", "en_US <i>localizedRichTextObjectFieldValue</i>"
			).put(
				"pt_BR", "pt_BR <i>localizedRichTextObjectFieldValue</i>"
			).build()
		).put(
			"localizedTextObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US", "en_US localizedTextObjectFieldValue1"
			).put(
				"pt_BR", "pt_BR localizedTextObjectFieldValue1"
			).build()
		).build();

		_objectDefinition1 = _addObjectDefinition(
			Arrays.asList(
				new RichTextObjectFieldBuilder(
				).indexed(
					true
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"richTextObjectFieldName"
				).build(),
				new TextObjectFieldBuilder(
				).indexed(
					true
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"textObjectFieldName"
				).build()));

		ObjectFieldUtil.addCustomObjectField(
			new TextObjectFieldBuilder(
			).userId(
				adminUser.getUserId()
			).indexed(
				true
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"textObjectFieldNameExtension"
			).objectDefinitionId(
				_objectDefinition1.getObjectDefinitionId()
			).build());

		_objectDefinition2 = _addObjectDefinition(
			Arrays.asList(
				new AttachmentObjectFieldBuilder(
				).indexed(
					true
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"attachmentObjectFieldName"
				).objectFieldSettings(
					Arrays.asList(
						_createObjectFieldSetting(
							"acceptedFileExtensions", "txt"),
						_createObjectFieldSetting(
							"fileSource", "documentsAndMedia"),
						_createObjectFieldSetting("maximumFileSize", "100"))
				).readOnly(
					"conditional"
				).readOnlyConditionExpression(
					"attachmentObjectFieldName != \"\" "
				).build(),
				new BooleanObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).localized(
					true
				).name(
					"localizedBooleanObjectFieldName"
				).build(),
				new DateObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"dateObjectFieldName"
				).build(),
				new DateObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).localized(
					true
				).name(
					"localizedDateObjectFieldName"
				).build(),
				new DateTimeObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"dateTimeObjectFieldName"
				).objectFieldSettings(
					Collections.singletonList(
						_createObjectFieldSetting(
							ObjectFieldSettingConstants.NAME_TIME_STORAGE,
							ObjectFieldSettingConstants.
								VALUE_USE_INPUT_AS_ENTERED))
				).build(),
				new DateTimeObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"dateTimeUTCObjectFieldName"
				).objectFieldSettings(
					Collections.singletonList(
						_createObjectFieldSetting(
							ObjectFieldSettingConstants.NAME_TIME_STORAGE,
							ObjectFieldSettingConstants.VALUE_CONVERT_TO_UTC))
				).build(),
				new DateTimeObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).localized(
					true
				).name(
					"localizedDateTimeObjectFieldName"
				).objectFieldSettings(
					Collections.singletonList(
						_createObjectFieldSetting(
							ObjectFieldSettingConstants.NAME_TIME_STORAGE,
							ObjectFieldSettingConstants.
								VALUE_USE_INPUT_AS_ENTERED))
				).build(),
				new DecimalObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"decimalObjectFieldName"
				).build(),
				new DecimalObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).localized(
					true
				).name(
					"localizedDecimalObjectFieldName"
				).build(),
				new FormulaObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"formulaObjectFieldName"
				).objectFieldSettings(
					Arrays.asList(
						_createObjectFieldSetting("output", "Decimal"),
						_createObjectFieldSetting(
							"script",
							"integerObjectFieldName / " +
								"longIntegerObjectFieldName"))
				).build(),
				new IntegerObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"integerObjectFieldName"
				).build(),
				new IntegerObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).localized(
					true
				).name(
					"localizedIntegerObjectFieldName"
				).build(),
				new LongIntegerObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"longIntegerObjectFieldName"
				).build(),
				new LongIntegerObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).localized(
					true
				).name(
					"localizedLongIntegerObjectFieldName"
				).build(),
				new LongTextObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).localized(
					true
				).name(
					"localizedLongTextObjectFieldName"
				).build(),
				new MultiselectPicklistObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).listTypeDefinitionId(
					listTypeDefinition.getListTypeDefinitionId()
				).localized(
					true
				).name(
					_localizedMultiselectPicklistObjectFieldName
				).build(),
				new MultiselectPicklistObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).listTypeDefinitionId(
					listTypeDefinition.getListTypeDefinitionId()
				).name(
					"multiselectPicklistObjectFieldName"
				).build(),
				new PicklistObjectFieldBuilder(
				).indexed(
					true
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).listTypeDefinitionId(
					listTypeDefinition.getListTypeDefinitionId()
				).localized(
					true
				).name(
					"localizedPicklistObjectFieldName"
				).build(),
				new PicklistObjectFieldBuilder(
				).indexed(
					true
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).listTypeDefinitionId(
					listTypeDefinition.getListTypeDefinitionId()
				).name(
					"picklistObjectFieldName"
				).readOnly(
					"conditional"
				).readOnlyConditionExpression(
					"picklistObjectFieldName != \"\" "
				).build(),
				new PrecisionDecimalObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"precisionDecimalObjectFieldName"
				).build(),
				new PrecisionDecimalObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).localized(
					true
				).name(
					"localizedPrecisionDecimalObjectFieldName"
				).build(),
				new RichTextObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"richTextObjectFieldName"
				).build(),
				new RichTextObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).localized(
					true
				).name(
					"localizedRichTextObjectFieldName"
				).build(),
				new TextObjectFieldBuilder(
				).indexed(
					true
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"textObjectFieldName"
				).build(),
				new TextObjectFieldBuilder(
				).indexed(
					true
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).localized(
					true
				).name(
					"localizedTextObjectFieldName"
				).build()));

		ObjectRelationship objectRelationship1 =
			_objectRelationshipLocalService.addObjectRelationship(
				null, adminUser.getUserId(),
				_objectDefinition1.getObjectDefinitionId(),
				_objectDefinition2.getObjectDefinitionId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_CASCADE, null, false,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				"oneToManyRelationshipName", false,
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY, null);

		_objectRelationshipName = objectRelationship1.getName();

		_addAggregationObjectField(
			"precisionDecimalObjectFieldName", "AVERAGE",
			_objectDefinition1.getObjectDefinitionId(),
			"averageAggregationObjectFieldName", _objectRelationshipName);
		_addAggregationObjectField(
			null, "COUNT", _objectDefinition1.getObjectDefinitionId(),
			"countAggregationObjectFieldName1", _objectRelationshipName);
		_addAggregationObjectField(
			"integerObjectFieldName", "MAX",
			_objectDefinition1.getObjectDefinitionId(),
			"maxAggregationObjectFieldName", _objectRelationshipName);
		_addAggregationObjectField(
			"longIntegerObjectFieldName", "MIN",
			_objectDefinition1.getObjectDefinitionId(),
			"minAggregationObjectFieldName", _objectRelationshipName);
		_addAggregationObjectField(
			"decimalObjectFieldName", "SUM",
			_objectDefinition1.getObjectDefinitionId(),
			"sumAggregationObjectFieldName", _objectRelationshipName);

		ObjectField objectField = objectFieldLocalService.getObjectField(
			objectRelationship1.getObjectFieldId2());

		_objectRelationshipERCObjectFieldName =
			_getObjectRelationshipERCObjectFieldName(objectField);
		_objectRelationshipFieldName = objectField.getName();

		_objectDefinition3 =
			objectDefinitionLocalService.addCustomObjectDefinition(
				null, adminUser.getUserId(), 0, null, null, true, false, true,
				false, true, false, false, false, false, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				ObjectDefinitionTestUtil.getRandomName(), null, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				true, ObjectDefinitionConstants.SCOPE_COMPANY,
				ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT,
				Collections.emptyList(),
				ListUtil.fromArray(
					new TextObjectFieldBuilder(
					).indexed(
						true
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"textObjectFieldName1"
					).build(),
					new TextObjectFieldBuilder(
					).indexed(
						true
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"textObjectFieldName2"
					).build()),
				Collections.emptyList(), new ServiceContext());

		ObjectDefinition accountEntryObjectDefinition =
			objectDefinitionLocalService.fetchObjectDefinition(
				companyId, "AccountEntry");

		ObjectRelationship objectRelationship2 =
			_objectRelationshipLocalService.addObjectRelationship(
				null, adminUser.getUserId(),
				accountEntryObjectDefinition.getObjectDefinitionId(),
				_objectDefinition3.getObjectDefinitionId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_CASCADE, null, false,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				"oneToManyRelationshipName1", false,
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY, null);

		_objectDefinition3.setAccountEntryRestrictedObjectFieldId(
			objectRelationship2.getObjectFieldId2());

		_objectDefinition3.setAccountEntryRestricted(true);

		_objectDefinition3 =
			objectDefinitionLocalService.updateObjectDefinition(
				_objectDefinition3);

		_objectDefinition3 =
			objectDefinitionLocalService.publishCustomObjectDefinition(
				adminUser.getUserId(),
				_objectDefinition3.getObjectDefinitionId());

		_objectDefinition4 = ObjectDefinitionTestUtil.publishObjectDefinition(
			Collections.singletonList(
				new TextObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"textObjectFieldName"
				).build()),
			ObjectDefinitionConstants.SCOPE_SITE);

		_objectDefinition4.setEnableObjectEntryVersioning(true);

		_objectDefinition4 =
			objectDefinitionLocalService.updateObjectDefinition(
				_objectDefinition4);

		_objectDefinition5 = _addObjectDefinition(
			Arrays.asList(
				new TextObjectFieldBuilder(
				).indexed(
					true
				).indexedLanguageId(
					LanguageUtil.getLanguageId(LocaleUtil.getDefault())
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"textObjectFieldName"
				).build(),
				new TextObjectFieldBuilder(
				).indexed(
					true
				).indexedLanguageId(
					LanguageUtil.getLanguageId(LocaleUtil.getDefault())
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).localized(
					true
				).name(
					"localizedTextObjectFieldName"
				).build()));

		_objectDefinition5.setEnableObjectEntryVersioning(true);

		_objectDefinition5 =
			objectDefinitionLocalService.updateObjectDefinition(
				_objectDefinition5);

		_objectDefinition6 = _addObjectDefinition(
			Arrays.asList(
				new TextObjectFieldBuilder(
				).indexed(
					true
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"textObjectFieldName"
				).build()),
			ObjectDefinitionConstants.SCOPE_DEPOT);

		_objectDefinition6.setEnableObjectEntryVersioning(true);

		_objectDefinition6 =
			objectDefinitionLocalService.updateObjectDefinition(
				_objectDefinition6);

		_objectDefinitionSettingLocalService.addObjectDefinitionSetting(
			TestPropsValues.getUserId(),
			_objectDefinition6.getObjectDefinitionId(),
			ObjectDefinitionSettingConstants.NAME_ACCEPTED_GROUP_IDS,
			String.valueOf(_depotEntry.getGroupId()));

		_objectDefinition7 = _addObjectDefinition(
			Arrays.asList(
				new TextObjectFieldBuilder(
				).indexed(
					true
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"textObjectFieldName"
				).build()),
			ObjectDefinitionConstants.SCOPE_DEPOT);

		_objectDefinition7.setEnableObjectEntryVersioning(true);

		ObjectField titleObjectField = objectFieldLocalService.fetchObjectField(
			_objectDefinition7.getObjectDefinitionId(), "textObjectFieldName");

		_objectDefinition7.setTitleObjectFieldId(
			titleObjectField.getObjectFieldId());

		_objectDefinition7 =
			objectDefinitionLocalService.updateObjectDefinition(
				_objectDefinition7);

		_accountAdministratorRole = _roleLocalService.getRole(
			companyId,
			AccountRoleConstants.REQUIRED_ROLE_NAME_ACCOUNT_ADMINISTRATOR);
		_accountManagerRole = _roleLocalService.getRole(
			companyId, AccountRoleConstants.REQUIRED_ROLE_NAME_ACCOUNT_MANAGER);
		_buyerRole = _roleLocalService.getRole(companyId, "Buyer");

		_originalNestedFieldsContext =
			NestedFieldsContextThreadLocal.getNestedFieldsContext();

		NestedFieldsContextThreadLocal.setNestedFieldsContext(
			new NestedFieldsContext(
				1, null,
				Arrays.asList(
					StringUtil.removeLast(
						StringUtil.removeFirst(
							_objectDefinition1.getPKObjectFieldName(), "c_"),
						"Id")),
				null, null, null));

		_tree = TreeTestUtil.createObjectDefinitionTree(
			objectDefinitionLocalService, _objectRelationshipLocalService, true,
			LinkedHashMapBuilder.put(
				"A", new String[] {"AA", "AB"}
			).put(
				"AA", new String[] {"AAA", "AAB"}
			).put(
				"AB", new String[0]
			).put(
				"AAA", new String[0]
			).put(
				"AAB", new String[0]
			).build());

		Node rootNode = _tree.getRootNode();

		_rootObjectDefinition =
			objectDefinitionLocalService.enableAccountEntryRestricted(
				_objectRelationshipLocalService.addObjectRelationship(
					null, adminUser.getUserId(),
					accountEntryObjectDefinition.getObjectDefinitionId(),
					rootNode.getPrimaryKey(), 0,
					ObjectRelationshipConstants.DELETION_TYPE_CASCADE, null,
					false,
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString()),
					"oneToManyRelationshipName2", false,
					ObjectRelationshipConstants.TYPE_ONE_TO_MANY, null));
	}

	@After
	public void tearDown() throws Exception {
		NestedFieldsContextThreadLocal.setNestedFieldsContext(
			_originalNestedFieldsContext);

		TreeTestUtil.deleteObjectDefinitionHierarchy(
			objectDefinitionLocalService,
			new String[] {"C_A", "C_AA", "C_AB", "C_AAA", "C_AAB"},
			_objectEntryLocalService, _objectRelationshipLocalService);
	}

	@Test
	public void testAddObjectEntryWithAccountEntryRestricted1()
		throws Exception {

		// Account entry restricted scope

		AccountEntry accountEntry1 = _addAccountEntry();

		_user = _addUser();

		_assignAccountEntryRole(accountEntry1, _buyerRole, _user);

		_addResourcePermission(ObjectActionKeys.ADD_OBJECT_ENTRY, _buyerRole);

		AccountEntry accountEntry2 = _addAccountEntry();

		_addRoleUser(
			new String[] {ActionKeys.VIEW}, _accountEntryObjectDefinition,
			_user);

		AssertUtils.assertFailure(
			ObjectDefinitionAccountEntryRestrictedException.class,
			StringBundler.concat(
				"User ", _user.getUserId(),
				" does not have access to account entry ",
				accountEntry2.getAccountEntryId()),
			() -> _addObjectEntry(accountEntry2));

		// Account entry restricted with organization scope

		Organization organization1 = OrganizationTestUtil.addOrganization();

		_addAccountEntryOrganizationRel(accountEntry1, organization1);

		_user = _addUser();

		_assignOrganizationRole(organization1, _accountManagerRole, _user);

		_addResourcePermission(
			ObjectActionKeys.ADD_OBJECT_ENTRY, _accountManagerRole);

		_addRoleUser(
			new String[] {ActionKeys.VIEW}, _accountEntryObjectDefinition,
			_user);

		AssertUtils.assertFailure(
			ObjectDefinitionAccountEntryRestrictedException.class,
			StringBundler.concat(
				"User ", _user.getUserId(),
				" does not have access to account entry ",
				accountEntry2.getAccountEntryId()),
			() -> _addObjectEntry(accountEntry2));

		_deleteAccountEntryOrganizationRel(accountEntry1, organization1);

		// Account entry restricted with suborganization scope

		Organization suborganization1 = OrganizationTestUtil.addOrganization(
			organization1.getOrganizationId(), RandomTestUtil.randomString(),
			false);

		_addAccountEntryOrganizationRel(accountEntry1, suborganization1);

		_user = _addUser();

		_assignOrganizationRole(organization1, _accountManagerRole, _user);

		_addRoleUser(
			new String[] {ActionKeys.VIEW}, _accountEntryObjectDefinition,
			_user);

		AssertUtils.assertFailure(
			ObjectDefinitionAccountEntryRestrictedException.class,
			StringBundler.concat(
				"User ", _user.getUserId(),
				" does not have access to account entry ",
				accountEntry2.getAccountEntryId()),
			() -> _addObjectEntry(accountEntry2));

		_deleteAccountEntryOrganizationRel(accountEntry1, suborganization1);

		_removeResourcePermission(
			ObjectActionKeys.ADD_OBJECT_ENTRY, _accountManagerRole);

		// Check account entry permission

		_user = _addUser();

		_testAddObjectEntryAccountEntryRestriction(accountEntry1);
		_testAddObjectEntryAccountEntryRestriction(accountEntry2);

		// Check account entry permission with organization

		_addAccountEntryOrganizationRel(accountEntry1, organization1);

		_user = _addUser();

		_assignOrganizationRole(organization1, _accountManagerRole, _user);

		_addRoleUser(
			new String[] {ActionKeys.VIEW}, _accountEntryObjectDefinition,
			_user);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(),
				" must have ADD_OBJECT_ENTRY permission for ",
				_objectDefinition3.getResourceName(), StringPool.SPACE),
			() -> _addObjectEntry(accountEntry1));

		_assignOrganizationRole(
			organization1,
			_roleLocalService.getRole(
				companyId, RoleConstants.ORGANIZATION_ADMINISTRATOR),
			_user);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(),
				" must have ADD_OBJECT_ENTRY permission for ",
				_objectDefinition3.getResourceName(), StringPool.SPACE),
			() -> _addObjectEntry(accountEntry1));

		Role organizationUserRole = _roleLocalService.getRole(
			companyId, RoleConstants.ORGANIZATION_USER);

		_addResourcePermission(
			ObjectActionKeys.ADD_OBJECT_ENTRY, organizationUserRole);

		Assert.assertNotNull(_addObjectEntry(accountEntry1));

		_removeResourcePermission(
			ObjectActionKeys.ADD_OBJECT_ENTRY, organizationUserRole);

		_addResourcePermission(
			ObjectActionKeys.ADD_OBJECT_ENTRY, _accountManagerRole);

		Assert.assertNotNull(_addObjectEntry(accountEntry1));

		_removeResourcePermission(
			ObjectActionKeys.ADD_OBJECT_ENTRY, _accountManagerRole);

		// Check account entry permission with suborganization

		Organization organization2 = OrganizationTestUtil.addOrganization();

		Organization suborganization2 = OrganizationTestUtil.addOrganization(
			organization2.getOrganizationId(), RandomTestUtil.randomString(),
			false);

		_addAccountEntryOrganizationRel(accountEntry2, suborganization2);

		_user = _addUser();

		_assignOrganizationRole(organization1, _accountManagerRole, _user);

		_addRoleUser(
			new String[] {ActionKeys.VIEW}, _accountEntryObjectDefinition,
			_user);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(),
				" must have ADD_OBJECT_ENTRY permission for ",
				_objectDefinition3.getResourceName(), StringPool.SPACE),
			() -> _addObjectEntry(accountEntry1));

		_addResourcePermission(
			ObjectActionKeys.ADD_OBJECT_ENTRY, _accountManagerRole);

		Assert.assertNotNull(_addObjectEntry(accountEntry1));

		// Regular roles' company scope permissions should not be restricted by
		// account entry

		_user = _addUser();

		Role role = _addRoleUser(
			new String[] {ObjectActionKeys.ADD_OBJECT_ENTRY},
			_objectDefinition3, _user);

		_addRoleUser(
			new String[] {ActionKeys.VIEW}, _accountEntryObjectDefinition,
			_user);

		Assert.assertNotNull(_addObjectEntry(accountEntry1));

		_resourcePermissionLocalService.removeResourcePermission(
			companyId, _objectDefinition3.getResourceName(),
			ResourceConstants.SCOPE_COMPANY, String.valueOf(companyId),
			role.getRoleId(), ObjectActionKeys.ADD_OBJECT_ENTRY);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(),
				" must have ADD_OBJECT_ENTRY permission for ",
				_objectDefinition3.getResourceName(), StringPool.SPACE),
			() -> _addObjectEntry(accountEntry1));
	}

	@Test
	public void testAddObjectEntryWithAccountEntryRestricted2()
		throws Exception {

		// Object definitions inherit account entry restricted from the root
		// object definition

		_addResourcePermission(
			ObjectActionKeys.ADD_OBJECT_ENTRY, _rootObjectDefinition,
			_buyerRole);

		AccountEntry accountEntry = _addAccountEntry();

		_user = _addUser();

		_assignAccountEntryRole(accountEntry, _buyerRole, _user);

		Node rootNode = _tree.getRootNode();

		ObjectEntry objectEntry = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext,
			objectDefinitionLocalService.getObjectDefinition(
				rootNode.getPrimaryKey()),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"r_oneToManyRelationshipName2_accountEntryId",
						accountEntry.getAccountEntryId()
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectDefinition objectDefinition =
			objectDefinitionLocalService.fetchObjectDefinition(
				companyId, "C_AA");

		Node childNode = _tree.getNode(
			objectDefinition.getObjectDefinitionId());

		Edge edge = childNode.getEdge();

		ObjectRelationship objectRelationship =
			_objectRelationshipLocalService.getObjectRelationship(
				edge.getObjectRelationshipId());

		_defaultObjectEntryManager.addRelatedObjectEntry(
			_simpleDTOConverterContext,
			new ObjectEntry() {
				{
					properties = new HashMap<>();
				}
			},
			objectEntry.getId(), objectRelationship);

		_user = _addUser();

		_assignAccountEntryRole(accountEntry, _buyerRole, _user);

		_removeResourcePermission(
			ObjectActionKeys.ADD_OBJECT_ENTRY, _rootObjectDefinition,
			_buyerRole);

		_addResourcePermission(
			ActionKeys.UPDATE, _rootObjectDefinition, _buyerRole);

		_defaultObjectEntryManager.addRelatedObjectEntry(
			_simpleDTOConverterContext,
			new ObjectEntry() {
				{
					properties = new HashMap<>();
				}
			},
			objectEntry.getId(), objectRelationship);

		_removeResourcePermission(
			ActionKeys.UPDATE, _rootObjectDefinition, _buyerRole);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(),
				" must have ADD_OBJECT_ENTRY permission for ",
				_rootObjectDefinition.getResourceName(), StringPool.SPACE),
			() -> _defaultObjectEntryManager.addRelatedObjectEntry(
				_simpleDTOConverterContext,
				new ObjectEntry() {
					{
						properties = new HashMap<>();
					}
				},
				objectEntry.getId(), objectRelationship));
		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(),
				" must have ADD_OBJECT_ENTRY permission for ",
				_rootObjectDefinition.getResourceName(), StringPool.SPACE),
			() -> _defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext,
				objectDefinitionLocalService.getObjectDefinition(
					rootNode.getPrimaryKey()),
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"r_oneToManyRelationshipName2_accountEntryId",
							accountEntry.getAccountEntryId()
						).build();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY));
	}

	@Test
	public void testAddObjectEntryWithAccountEntryRestricted3()
		throws Exception {

		// Account entry restricted with implicit role Organization User

		AccountEntry accountEntry = _addAccountEntry();

		Organization organization = _addUserOrganization();

		_addAccountEntryOrganizationRel(accountEntry, organization);

		Role organizationUserRole = _roleLocalService.getRole(
			companyId, RoleConstants.ORGANIZATION_USER);

		_addResourcePermission(
			ActionKeys.VIEW, _objectDefinition3, organizationUserRole);

		_addRoleUser(
			new String[] {ActionKeys.VIEW}, _accountEntryObjectDefinition,
			_user);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(),
				" must have ADD_OBJECT_ENTRY permission for ",
				_objectDefinition3.getResourceName(), StringPool.SPACE),
			() -> _addObjectEntry(accountEntry));

		_addResourcePermission(
			ObjectActionKeys.ADD_OBJECT_ENTRY, _objectDefinition3,
			organizationUserRole);

		_addObjectEntry(accountEntry);
	}

	@Test
	public void testAddObjectEntryWithAllowStandaloneObjectEntry()
		throws Exception {

		// Allow standalone object entry setting is disabled

		_companyObjectDefinitionAA =
			objectDefinitionLocalService.getObjectDefinition(
				_companyObjectDefinitionAA.getObjectDefinitionId());

		ObjectDefinitionSetting objectDefinitionSetting =
			_objectDefinitionSettingLocalService.fetchObjectDefinitionSetting(
				_companyObjectDefinitionAA.getObjectDefinitionId(),
				ObjectDefinitionSettingConstants.
					NAME_ALLOW_STANDALONE_OBJECT_ENTRY);

		String originalAllowStandaloneObjectEntryValue =
			objectDefinitionSetting.getValue();

		objectDefinitionSetting.setValue(StringPool.FALSE);

		objectDefinitionSetting =
			_objectDefinitionSettingLocalService.updateObjectDefinitionSetting(
				objectDefinitionSetting);

		AssertUtils.assertFailure(
			ObjectEntryValuesException.NotAllowedStandaloneObjectEntry.class,
			StringBundler.concat(
				"Standalone object entry is not allowed for object definition ",
				"\"", _companyObjectDefinitionAA.getShortName(), "\""),
			() -> _addObjectEntry(
				objectDefinitionLocalService.getObjectDefinition(
					_companyObjectDefinitionAA.getObjectDefinitionId()),
				Collections.emptyMap()));

		ObjectEntry relatedObjectEntry =
			_defaultObjectEntryManager.addRelatedObjectEntry(
				_simpleDTOConverterContext,
				new ObjectEntry() {
					{
						properties = new HashMap<>();
					}
				},
				_companyObjectEntryA.getId(), _companyObjectRelationshipA_AA);

		Assert.assertNotNull(relatedObjectEntry);

		// Allow standalone object entry setting is enabled

		objectDefinitionSetting.setValue(StringPool.TRUE);

		objectDefinitionSetting =
			_objectDefinitionSettingLocalService.updateObjectDefinitionSetting(
				objectDefinitionSetting);

		ObjectEntry objectEntry = _addObjectEntry(
			objectDefinitionLocalService.getObjectDefinition(
				_companyObjectDefinitionAA.getObjectDefinitionId()),
			Collections.emptyMap());

		Assert.assertNotNull(objectEntry);

		objectDefinitionSetting.setValue(
			originalAllowStandaloneObjectEntryValue);

		_objectDefinitionSettingLocalService.updateObjectDefinitionSetting(
			objectDefinitionSetting);

		_objectEntryLocalService.deleteObjectEntry(objectEntry.getId());
		_objectEntryLocalService.deleteObjectEntry(relatedObjectEntry.getId());
	}

	@Test
	public void testAddObjectEntryWithAssigneeObjectField() throws Exception {
		ObjectFieldUtil.addCustomObjectField(
			new AssigneeObjectFieldBuilder(
			).labelMap(
				RandomTestUtil.randomLocaleStringMap()
			).name(
				"assignee"
			).objectDefinitionId(
				_objectDefinition1.getObjectDefinitionId()
			).required(
				true
			).userId(
				TestPropsValues.getUserId()
			).build());

		try (SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			String externalReferenceCode = RandomTestUtil.randomString();
			String name = RandomTestUtil.randomString();

			_addObjectEntryWithAssigneeObjectField(
				HashMapBuilder.put(
					"externalReferenceCode", externalReferenceCode
				).put(
					"name", name
				).put(
					"type", "Role"
				).build());

			Role role = _roleLocalService.fetchRoleByExternalReferenceCode(
				externalReferenceCode, TestPropsValues.getCompanyId());

			Assert.assertEquals(name, role.getName());
		}

		Role guestRole = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(), RoleConstants.GUEST);

		AssertUtils.assertFailure(
			ObjectEntryValuesException.InvalidValue.class,
			"The value is invalid for object field \"assignee\"",
			() -> _addObjectEntryWithAssigneeObjectField(
				HashMapBuilder.put(
					"externalReferenceCode",
					guestRole.getExternalReferenceCode()
				).put(
					"type", "Role"
				).build()));

		AssertUtils.assertFailure(
			ObjectEntryValuesException.InvalidValue.class,
			"The value is invalid for object field \"assignee\"",
			() -> _addObjectEntryWithAssigneeObjectField(
				HashMapBuilder.put(
					"externalReferenceCode", RandomTestUtil.randomString()
				).put(
					"type", "Role"
				).build()));
		AssertUtils.assertFailure(
			ObjectEntryValuesException.InvalidValue.class,
			"The value is invalid for object field \"assignee\"",
			() -> _addObjectEntryWithAssigneeObjectField(
				HashMapBuilder.put(
					"externalReferenceCode", RandomTestUtil.randomString()
				).put(
					"type", "User"
				).build()));
		AssertUtils.assertFailure(
			ObjectEntryValuesException.Required.class,
			"No value was provided for required object field \"assignee\"",
			() -> _addObjectEntryWithAssigneeObjectField(
				Collections.emptyMap()));
	}

	@Test
	public void testAddObjectEntryWithAttachmentObjectField() throws Exception {

		// Administrator

		String dlFolderName = RandomTestUtil.randomString();

		ObjectDefinition objectDefinition = _addObjectDefinition(
			Collections.singletonList(
				new AttachmentObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"attachmentObjectFieldName"
				).objectFieldSettings(
					Arrays.asList(
						_createObjectFieldSetting(
							ObjectFieldSettingConstants.
								NAME_ACCEPTED_FILE_EXTENSIONS,
							"txt"),
						_createObjectFieldSetting(
							ObjectFieldSettingConstants.NAME_FILE_SOURCE,
							ObjectFieldSettingConstants.
								VALUE_USER_COMPUTER_TO_DOCS_AND_MEDIA),
						_createObjectFieldSetting(
							ObjectFieldSettingConstants.NAME_MAX_FILE_SIZE,
							"100"),
						_createObjectFieldSetting(
							ObjectFieldSettingConstants.
								NAME_SHOW_FILES_IN_LIBRARY,
							"true"),
						_createObjectFieldSetting(
							ObjectFieldSettingConstants.
								NAME_STORAGE_DL_FOLDER_PATH,
							"/" + dlFolderName))
				).build()),
			ObjectDefinitionConstants.SCOPE_SITE);

		Group group = _groupLocalService.getGroup(
			companyId, GroupConstants.GUEST);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		serviceContext.setAddGroupPermissions(false);
		serviceContext.setAddGuestPermissions(false);

		byte[] bytes = DLTestUtil.randomTextFileBytes();

		String dlFileEntryExternalReferenceCode = RandomTestUtil.randomString();

		DLFileEntry dlFileEntry = _dlFileEntryLocalService.addFileEntry(
			dlFileEntryExternalReferenceCode, adminUser.getUserId(),
			group.getGroupId(), group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString() + ".txt", ContentTypes.TEXT_PLAIN,
			RandomTestUtil.randomString(), StringPool.BLANK, StringPool.BLANK,
			StringPool.BLANK,
			DLFileEntryTypeConstants.FILE_ENTRY_TYPE_ID_BASIC_DOCUMENT, null,
			null, new ByteArrayInputStream(bytes), bytes.length, null, null,
			null, serviceContext);

		long fileEntryId = dlFileEntry.getFileEntryId();

		Assert.assertNotNull(
			_defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, objectDefinition,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"attachmentObjectFieldName",
							HashMapBuilder.<String, Object>put(
								"externalReferenceCode",
								dlFileEntryExternalReferenceCode
							).build()
						).build();
					}
				},
				String.valueOf(group.getGroupId())));
		Assert.assertNotNull(
			_defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, objectDefinition,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"attachmentObjectFieldName",
							HashMapBuilder.<String, Object>put(
								"id", fileEntryId
							).build()
						).build();
					}
				},
				String.valueOf(group.getGroupId())));

		// Regular user with permissions

		_user = _addUser();

		_addRoleUser(
			new String[] {
				ObjectActionKeys.ADD_OBJECT_ENTRY, ActionKeys.PERMISSIONS
			},
			objectDefinition, _user);

		String fileName = RandomTestUtil.randomString() + ".txt";

		_defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, objectDefinition,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"attachmentObjectFieldName",
						() -> {
							com.liferay.portal.kernel.repository.model.FileEntry
								fileEntry = TempFileEntryUtil.addTempFileEntry(
									group.getGroupId(), _user.getUserId(),
									objectDefinition.getPortletId(),
									TempFileEntryUtil.getTempFileName(fileName),
									FileUtil.createTempFile(
										DLTestUtil.randomTextFileBytes()),
									ContentTypes.TEXT_PLAIN);

							return fileEntry.getFileEntryId();
						}
					).put(
						"externalReferenceCode", RandomTestUtil.randomString()
					).build();
				}
			},
			String.valueOf(group.getGroupId()));

		DLFolder dlFolder = _dlFolderService.getFolder(
			group.getGroupId(), 0, dlFolderName);

		Assert.assertNotNull(
			_dlFileEntryService.getFileEntryByFileName(
				group.getGroupId(), dlFolder.getFolderId(), fileName));

		// Regular user without permissions

		Assert.assertThrows(
			PrincipalException.class,
			() -> _defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, objectDefinition,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"attachmentObjectFieldName",
							HashMapBuilder.<String, Object>put(
								"externalReferenceCode",
								dlFileEntryExternalReferenceCode
							).build()
						).build();
					}
				},
				String.valueOf(group.getGroupId())));
		Assert.assertThrows(
			PrincipalException.class,
			() -> _defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, objectDefinition,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"attachmentObjectFieldName",
							HashMapBuilder.<String, Object>put(
								"id", fileEntryId
							).build()
						).build();
					}
				},
				String.valueOf(group.getGroupId())));
		Assert.assertThrows(
			PrincipalException.class,
			() -> _defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, objectDefinition,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"attachmentObjectFieldName",
							String.valueOf(fileEntryId)
						).build();
					}
				},
				String.valueOf(group.getGroupId())));
		Assert.assertThrows(
			PrincipalException.class,
			() -> _defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, objectDefinition,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"attachmentObjectFieldName", fileEntryId
						).build();
					}
				},
				String.valueOf(group.getGroupId())));

		objectDefinitionLocalService.deleteObjectDefinition(
			objectDefinition.getObjectDefinitionId());
	}

	@Test
	public void testAddObjectEntryWithBooleanObjectField() throws Exception {
		ObjectDefinition objectDefinition = _addObjectDefinition(
			Arrays.asList(
				new BooleanObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"booleanObjectFieldName1"
				).objectFieldSettings(
					Arrays.asList(
						_createObjectFieldSetting(
							ObjectFieldSettingConstants.NAME_DEFAULT_VALUE,
							"false"),
						_createObjectFieldSetting(
							ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE,
							ObjectFieldSettingConstants.VALUE_INPUT_AS_VALUE))
				).build(),
				new BooleanObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"booleanObjectFieldName2"
				).objectFieldSettings(
					Arrays.asList(
						_createObjectFieldSetting(
							ObjectFieldSettingConstants.NAME_DEFAULT_VALUE,
							"false"),
						_createObjectFieldSetting(
							ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE,
							ObjectFieldSettingConstants.VALUE_INPUT_AS_VALUE))
				).build(),
				new BooleanObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"booleanObjectFieldName3"
				).objectFieldSettings(
					Arrays.asList(
						_createObjectFieldSetting(
							ObjectFieldSettingConstants.NAME_DEFAULT_VALUE,
							"true"),
						_createObjectFieldSetting(
							ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE,
							ObjectFieldSettingConstants.VALUE_INPUT_AS_VALUE))
				).build(),
				new BooleanObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"booleanObjectFieldName4"
				).objectFieldSettings(
					Arrays.asList(
						_createObjectFieldSetting(
							ObjectFieldSettingConstants.NAME_DEFAULT_VALUE,
							"isEmailAddress(textObjectFieldName)"),
						_createObjectFieldSetting(
							ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE,
							ObjectFieldSettingConstants.
								VALUE_EXPRESSION_BUILDER))
				).build(),
				new TextObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"textObjectFieldName"
				).build()),
			ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectEntry objectEntry = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, objectDefinition,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"booleanObjectFieldName1", true
					).put(
						"textObjectFieldName", RandomTestUtil.randomString()
					).build();
				}
			},
			null);

		Assert.assertTrue(
			MapUtil.getBoolean(
				objectEntry.getProperties(), "booleanObjectFieldName1"));
		Assert.assertFalse(
			MapUtil.getBoolean(
				objectEntry.getProperties(), "booleanObjectFieldName2"));
		Assert.assertTrue(
			MapUtil.getBoolean(
				objectEntry.getProperties(), "booleanObjectFieldName3"));
		Assert.assertFalse(
			MapUtil.getBoolean(
				objectEntry.getProperties(), "booleanObjectFieldName4"));

		objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);
	}

	@Test
	public void testAddObjectEntryWithDefaultLanguageId() throws Exception {
		_testAddObjectEntryWithDefaultLanguageId(
			ObjectDefinitionTestUtil.publishObjectDefinition());
		_testAddObjectEntryWithDefaultLanguageId(
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Collections.singletonList(
					new TextObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"a" + RandomTestUtil.randomString()
					).build()),
				ObjectDefinitionConstants.SCOPE_SITE));
	}

	@Test
	@TestInfo("LPD-75616")
	public void testAddObjectEntryWithDefaultObjectEntryFolder()
		throws Exception {

		_depotEntry = _addDepotEntry(DepotConstants.TYPE_SPACE);

		Group group = _depotEntry.getGroup();

		_testAddObjectEntryWithDefaultObjectEntryFolder(
			"L_CMS_BASIC_DOCUMENT",
			ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_FILES,
			HashMapBuilder.<String, Object>put(
				"file",
				_addTempFileEntry(
					group.getGroupKey(), RandomTestUtil.randomString())
			).put(
				"title", RandomTestUtil.randomString()
			).build());

		_testAddObjectEntryWithDefaultObjectEntryFolder(
			"L_CMS_BASIC_WEB_CONTENT",
			ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS,
			HashMapBuilder.<String, Object>put(
				"title", RandomTestUtil.randomString()
			).build());
	}

	@Test
	public void testAddObjectEntryWithDefaultValue() throws Exception {
		ObjectDefinition objectDefinition = _addObjectDefinition(
			Arrays.asList(
				new BooleanObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).localized(
					true
				).name(
					"localizedBooleanObjectFieldName"
				).build(),
				new PicklistObjectFieldBuilder(
				).indexed(
					true
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).listTypeDefinitionId(
					listTypeDefinition.getListTypeDefinitionId()
				).localized(
					true
				).name(
					"localizedPicklistObjectFieldName"
				).build()));

		ObjectEntry objectEntry = _addObjectEntry(
			objectDefinition,
			HashMapBuilder.<String, Object>put(
				"localizedBooleanObjectFieldName_i18n", () -> null
			).put(
				"localizedPicklistObjectFieldName_i18n", () -> null
			).build());

		Map<String, Object> properties = objectEntry.getProperties();

		Assert.assertEquals(
			Collections.emptyMap(),
			properties.get("localizedBooleanObjectFieldName_i18n"));
		Assert.assertEquals(
			Collections.emptyMap(),
			properties.get("localizedPicklistObjectFieldName_i18n"));

		Map<String, Object> localizedObjectFieldI18nValues =
			HashMapBuilder.<String, Object>put(
				"localizedBooleanObjectFieldName_i18n",
				HashMapBuilder.<String, Object>put(
					"en_US", RandomTestUtil.randomBoolean()
				).put(
					"pt_BR", RandomTestUtil.randomBoolean()
				).build()
			).put(
				"localizedPicklistObjectFieldName_i18n",
				HashMapBuilder.<String, Object>put(
					"en_US", _listTypeEntryKey1
				).put(
					"pt_BR", _listTypeEntryKey2
				).build()
			).build();

		assertEquals(
			_addObjectEntry(objectDefinition, localizedObjectFieldI18nValues),
			new ObjectEntry() {
				{
					properties = localizedObjectFieldI18nValues;
				}
			});

		_addObjectFieldSettingWithDefaultValue(
			StringPool.TRUE, objectDefinition,
			"localizedBooleanObjectFieldName");
		_addObjectFieldSettingWithDefaultValue(
			_listTypeEntryKey1, objectDefinition,
			"localizedPicklistObjectFieldName");

		assertEquals(
			_addObjectEntry(
				objectDefinition,
				HashMapBuilder.<String, Object>put(
					"localizedBooleanObjectFieldName_i18n", () -> null
				).put(
					"localizedPicklistObjectFieldName_i18n", () -> null
				).build()),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"localizedBooleanObjectFieldName_i18n",
						HashMapBuilder.<String, Object>put(
							"en_US", true
						).build()
					).put(
						"localizedPicklistObjectFieldName_i18n",
						HashMapBuilder.<String, Object>put(
							"en_US", _listTypeEntryKey1
						).build()
					).build();
				}
			});
		assertEquals(
			_addObjectEntry(
				objectDefinition,
				HashMapBuilder.<String, Object>put(
					"localizedBooleanObjectFieldName_i18n",
					HashMapBuilder.<String, Object>put(
						"pt_BR", true
					).build()
				).put(
					"localizedPicklistObjectFieldName_i18n",
					HashMapBuilder.<String, Object>put(
						"pt_BR", _listTypeEntryKey2
					).build()
				).build()),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"localizedBooleanObjectFieldName_i18n",
						HashMapBuilder.<String, Object>put(
							"en_US", true
						).put(
							"pt_BR", true
						).build()
					).put(
						"localizedPicklistObjectFieldName_i18n",
						HashMapBuilder.<String, Object>put(
							"en_US", _listTypeEntryKey1
						).put(
							"pt_BR", _listTypeEntryKey2
						).build()
					).build();
				}
			});

		objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);
	}

	@Test
	public void testAddObjectEntryWithDynamicObjectFieldValues()
		throws Exception {

		// Aggregation field with filters

		String objectFieldName1 = "a" + RandomTestUtil.randomString();
		String objectFieldName2 = "a" + RandomTestUtil.randomString();

		_addAggregationObjectField(
			objectFieldName2, "MAX", _objectDefinition1.getObjectDefinitionId(),
			objectFieldName1, _objectRelationshipName);

		ObjectField objectField1 = objectFieldLocalService.getObjectField(
			_objectDefinition1.getObjectDefinitionId(), objectFieldName1);

		_objectFilterLocalService.addObjectFilter(
			adminUser.getUserId(), objectField1.getObjectFieldId(),
			objectFieldName2, ObjectFilterConstants.TYPE_NOT_EQUALS,
			"{\"ne\": \"25\"}");

		_addCustomObjectField(
			new IntegerObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				objectFieldName2
			).objectDefinitionId(
				_objectDefinition2.getObjectDefinitionId()
			).build());

		ObjectEntry parentObjectEntry1 =
			_defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, _objectDefinition1,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"externalReferenceCode", "newExternalReferenceCode"
						).put(
							"textObjectFieldName", RandomTestUtil.randomString()
						).build();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectEntry childObjectEntry1 =
			_defaultObjectEntryManager.addObjectEntry(
				dtoConverterContext, _objectDefinition2,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							_objectRelationshipERCObjectFieldName,
							"newExternalReferenceCode"
						).put(
							objectFieldName2, 15
						).put(
							"dateObjectFieldName", "2020-01-02"
						).put(
							"decimalObjectFieldName", 15.7
						).put(
							"longIntegerObjectFieldName", 100L
						).put(
							"picklistObjectFieldName", _addListTypeEntry()
						).put(
							"precisionDecimalObjectFieldName",
							new BigDecimal("0.9876543217654321")
						).build();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY);

		String listTypeEntryKey = _addListTypeEntry();

		ObjectEntry childObjectEntry2 =
			_defaultObjectEntryManager.addObjectEntry(
				dtoConverterContext, _objectDefinition2,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							_objectRelationshipERCObjectFieldName,
							"newExternalReferenceCode"
						).put(
							objectFieldName2, 10
						).put(
							"attachmentObjectFieldName",
							_getAttachmentObjectFieldValue()
						).put(
							"dateObjectFieldName", "2022-01-01"
						).put(
							"decimalObjectFieldName", 15.5
						).put(
							"longIntegerObjectFieldName", 50000L
						).put(
							"picklistObjectFieldName", listTypeEntryKey
						).put(
							"precisionDecimalObjectFieldName",
							new BigDecimal("0.1234567891234567")
						).put(
							"richTextObjectFieldName",
							StringBundler.concat(
								"<i>", RandomTestUtil.randomString(), "</i>")
						).put(
							"textObjectFieldName", RandomTestUtil.randomString()
						).build();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY);

		// Aggregation field with filter (date range with date and time)

		String currentDateString = _simpleDateFormat.format(new Date());
		ObjectField objectField2 = objectFieldLocalService.getObjectField(
			_objectDefinition1.getObjectDefinitionId(),
			"countAggregationObjectFieldName1");

		_objectFilterLocalService.addObjectFilter(
			adminUser.getUserId(), objectField2.getObjectFieldId(),
			"createDate", ObjectFilterConstants.TYPE_DATE_RANGE,
			StringBundler.concat(
				"{\"le\": \"", currentDateString, "\", \"ge\": \"",
				currentDateString, "\"}"));
		_objectFilterLocalService.addObjectFilter(
			adminUser.getUserId(), objectField2.getObjectFieldId(),
			"modifiedDate", ObjectFilterConstants.TYPE_DATE_RANGE,
			StringBundler.concat(
				"{\"le\": \"", currentDateString, "\", \"ge\": \"",
				currentDateString, "\"}"));

		_assertCountAggregationObjectFieldValue(2, parentObjectEntry1);

		// Aggregation field with filter (date range with date only)

		_objectFilterLocalService.addObjectFilter(
			adminUser.getUserId(), objectField2.getObjectFieldId(),
			"dateObjectFieldName", ObjectFilterConstants.TYPE_DATE_RANGE,
			"{\"le\": \"2020-01-02\", \"ge\": \"2020-01-02\"}");

		_assertCountAggregationObjectFieldValue(1, parentObjectEntry1);

		// Aggregation field with filter (equals and not equals)

		_objectFilterLocalService.addObjectFilter(
			adminUser.getUserId(), objectField2.getObjectFieldId(),
			objectFieldName2, ObjectFilterConstants.TYPE_EQUALS,
			"{\"eq\": \"15\"}");

		_assertCountAggregationObjectFieldValue(1, parentObjectEntry1);

		_objectFilterLocalService.addObjectFilter(
			adminUser.getUserId(), objectField2.getObjectFieldId(),
			objectFieldName2, ObjectFilterConstants.TYPE_NOT_EQUALS,
			"{\"ne\":\"15\"}");

		_assertCountAggregationObjectFieldValue(0, parentObjectEntry1);

		_objectFilterLocalService.deleteObjectFieldObjectFilter(
			objectField2.getObjectFieldId());

		ObjectEntry childObjectEntry3 =
			_defaultObjectEntryManager.addObjectEntry(
				dtoConverterContext, _objectDefinition2,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							_objectRelationshipERCObjectFieldName,
							"newExternalReferenceCode"
						).put(
							objectFieldName2, 25
						).build();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY);

		assertEquals(
			_defaultObjectEntryManager.getObjectEntry(
				_simpleDTOConverterContext, _objectDefinition1,
				parentObjectEntry1.getId()),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						objectFieldName1, "15"
					).build();
				}
			});

		_objectEntryLocalService.deleteObjectEntry(childObjectEntry3.getId());

		_objectFilterLocalService.deleteObjectFieldObjectFilter(
			objectField1.getObjectFieldId());

		// Aggregation field with filter (excludes and includes with a string)

		_objectFilterLocalService.addObjectFilter(
			adminUser.getUserId(), objectField2.getObjectFieldId(),
			"picklistObjectFieldName", ObjectFilterConstants.TYPE_EXCLUDES,
			"{\"not\":{\"in\":[\"" + listTypeEntryKey + "\"]}}");

		_assertCountAggregationObjectFieldValue(1, parentObjectEntry1);

		_objectFilterLocalService.addObjectFilter(
			adminUser.getUserId(), objectField2.getObjectFieldId(),
			"picklistObjectFieldName", ObjectFilterConstants.TYPE_INCLUDES,
			"{\"in\":[\"" + listTypeEntryKey + "\"]}");

		_assertCountAggregationObjectFieldValue(0, parentObjectEntry1);

		_objectFilterLocalService.deleteObjectFieldObjectFilter(
			objectField2.getObjectFieldId());

		// Aggregation field with filter (excludes and includes with an int)

		_objectFilterLocalService.addObjectFilter(
			adminUser.getUserId(), objectField2.getObjectFieldId(), "status",
			ObjectFilterConstants.TYPE_EXCLUDES,
			"{\"not\":{\"in\": [" + WorkflowConstants.STATUS_APPROVED + "]}}");

		_assertCountAggregationObjectFieldValue(0, parentObjectEntry1);

		_objectFilterLocalService.deleteObjectFieldObjectFilter(
			objectField2.getObjectFieldId());

		_objectFilterLocalService.addObjectFilter(
			adminUser.getUserId(), objectField2.getObjectFieldId(), "status",
			ObjectFilterConstants.TYPE_INCLUDES,
			"{\"in\": [" + WorkflowConstants.STATUS_APPROVED + "]}");

		_assertCountAggregationObjectFieldValue(2, parentObjectEntry1);

		_objectFilterLocalService.deleteObjectFieldObjectFilter(
			objectField2.getObjectFieldId());

		// Aggregation field without filters

		assertEquals(
			_defaultObjectEntryManager.getObjectEntry(
				_simpleDTOConverterContext, _objectDefinition1,
				parentObjectEntry1.getId()),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						objectFieldName1, "15"
					).put(
						"averageAggregationObjectFieldName",
						"0.5555555554444444"
					).put(
						"countAggregationObjectFieldName1", "2"
					).put(
						"minAggregationObjectFieldName", "100"
					).put(
						"sumAggregationObjectFieldName", "31.2"
					).put(
						"textObjectFieldName",
						MapUtil.getString(
							parentObjectEntry1.getProperties(),
							"textObjectFieldName")
					).build();
				}
			});

		_defaultObjectEntryManager.deleteObjectEntry(
			_objectDefinition2, childObjectEntry1.getId());

		assertEquals(
			_defaultObjectEntryManager.getObjectEntry(
				_simpleDTOConverterContext, _objectDefinition1,
				parentObjectEntry1.getId()),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						objectFieldName1, "10"
					).put(
						"averageAggregationObjectFieldName",
						"0.1234567891234567"
					).put(
						"countAggregationObjectFieldName1", "1"
					).put(
						"minAggregationObjectFieldName", "50000"
					).put(
						"sumAggregationObjectFieldName", "15.5"
					).put(
						"textObjectFieldName",
						MapUtil.getString(
							parentObjectEntry1.getProperties(),
							"textObjectFieldName")
					).build();
				}
			});

		_defaultObjectEntryManager.deleteObjectEntry(
			_objectDefinition2, childObjectEntry2.getId());

		assertEquals(
			_defaultObjectEntryManager.getObjectEntry(
				_simpleDTOConverterContext, _objectDefinition1,
				parentObjectEntry1.getId()),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						objectFieldName1, "0"
					).put(
						"averageAggregationObjectFieldName", "0"
					).put(
						"countAggregationObjectFieldName1", "0"
					).put(
						"minAggregationObjectFieldName", "0"
					).put(
						"sumAggregationObjectFieldName", "0"
					).put(
						"textObjectFieldName",
						MapUtil.getString(
							parentObjectEntry1.getProperties(),
							"textObjectFieldName")
					).build();
				}
			});

		// Aggregation field without filters (many to many self relationship)

		ObjectRelationship objectRelationship =
			_objectRelationshipLocalService.addObjectRelationship(
				null, adminUser.getUserId(),
				_objectDefinition1.getObjectDefinitionId(),
				_objectDefinition1.getObjectDefinitionId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_CASCADE, null, false,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				StringUtil.randomId(), false,
				ObjectRelationshipConstants.TYPE_MANY_TO_MANY, null);

		_addAggregationObjectField(
			null, "COUNT", _objectDefinition1.getObjectDefinitionId(),
			"countAggregationObjectFieldName2", objectRelationship.getName());

		_objectDefinition1 = objectDefinitionLocalService.getObjectDefinition(
			_objectDefinition1.getObjectDefinitionId());

		ObjectEntry parentObjectEntry2 =
			_defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, _objectDefinition1,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"textObjectFieldName", RandomTestUtil.randomString()
						).build();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectEntry childObjectEntry4 =
			_defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, _objectDefinition1,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"textObjectFieldName", RandomTestUtil.randomString()
						).build();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectRelationshipTestUtil.relateObjectEntries(
			parentObjectEntry2.getId(), childObjectEntry4.getId(),
			objectRelationship, adminUser.getUserId());

		ObjectEntry childObjectEntry5 =
			_defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, _objectDefinition1,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"textObjectFieldName", RandomTestUtil.randomString()
						).build();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectRelationshipTestUtil.relateObjectEntries(
			parentObjectEntry2.getId(), childObjectEntry5.getId(),
			objectRelationship, adminUser.getUserId());

		assertEquals(
			_defaultObjectEntryManager.getObjectEntry(
				_simpleDTOConverterContext, _objectDefinition1,
				parentObjectEntry2.getId()),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"countAggregationObjectFieldName2", "2"
					).build();
				}
			});

		_defaultObjectEntryManager.deleteObjectEntry(
			_objectDefinition1, childObjectEntry4.getId());

		assertEquals(
			_defaultObjectEntryManager.getObjectEntry(
				_simpleDTOConverterContext, _objectDefinition1,
				parentObjectEntry2.getId()),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"countAggregationObjectFieldName2", "1"
					).build();
				}
			});

		_defaultObjectEntryManager.deleteObjectEntry(
			_objectDefinition1, childObjectEntry5.getId());

		assertEquals(
			_defaultObjectEntryManager.getObjectEntry(
				_simpleDTOConverterContext, _objectDefinition1,
				parentObjectEntry2.getId()),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"countAggregationObjectFieldName2", "0"
					).build();
				}
			});

		// Date time

		LocalDateTime nowLocalDateTime = LocalDateTime.now();

		LocalDateTime localDateTime = nowLocalDateTime.truncatedTo(
			ChronoUnit.MILLIS);

		String localDateTimeString = localDateTime.format(
			DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS"));

		assertEquals(
			_defaultObjectEntryManager.addObjectEntry(
				dtoConverterContext, _objectDefinition2,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"dateTimeObjectFieldName", localDateTimeString
						).build();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"dateTimeObjectFieldName", localDateTimeString
					).build();
				}
			});

		User user = UserTestUtil.addOmniadminUser();

		user.setTimeZoneId("America/Sao_Paulo");

		user = _userLocalService.updateUser(user);

		DateTimeFormatter utcDateTimeFormatter = DateTimeFormatter.ofPattern(
			"yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");

		ZonedDateTime zonedDateTime = localDateTime.atZone(
			ZoneId.of(user.getTimeZoneId()));

		LocalDateTime utcLocalDateTime = LocalDateTime.from(
			zonedDateTime.withZoneSameInstant(ZoneId.of(StringPool.UTC)));

		String dateTimeString1 = utcDateTimeFormatter.format(utcLocalDateTime);

		assertEquals(
			_defaultObjectEntryManager.addObjectEntry(
				new DefaultDTOConverterContext(
					false, Collections.emptyMap(), dtoConverterRegistry, null,
					LocaleUtil.getDefault(), null, user),
				_objectDefinition2,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"dateTimeUTCObjectFieldName", localDateTimeString
						).build();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"dateTimeUTCObjectFieldName", dateTimeString1
					).build();
				}
			});

		_userLocalService.deleteUser(user);

		// Date time with filters

		String dateTimeString2 = utcDateTimeFormatter.format(
			utcLocalDateTime.plusHours(1));

		_objectEntryManager.addObjectEntry(
			dtoConverterContext, _objectDefinition2,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"dateTimeUTCObjectFieldName", dateTimeString2
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		_assertFilteredObjectEntriesSize(
			"dateTimeUTCObjectFieldName eq null", _objectDefinition2, 1);
		_assertFilteredObjectEntriesSize(
			"dateTimeUTCObjectFieldName eq " + dateTimeString1,
			_objectDefinition2, 1);
		_assertFilteredObjectEntriesSize(
			"dateTimeUTCObjectFieldName ge " + dateTimeString1,
			_objectDefinition2, 2);
		_assertFilteredObjectEntriesSize(
			"dateTimeUTCObjectFieldName gt " + dateTimeString1,
			_objectDefinition2, 1);
		_assertFilteredObjectEntriesSize(
			"dateTimeUTCObjectFieldName le " + dateTimeString2,
			_objectDefinition2, 2);
		_assertFilteredObjectEntriesSize(
			"dateTimeUTCObjectFieldName lt " + dateTimeString2,
			_objectDefinition2, 1);
		_assertFilteredObjectEntriesSize(
			"dateTimeUTCObjectFieldName ne null ", _objectDefinition2, 2);
		_assertFilteredObjectEntriesSize(
			String.format(
				"dateTimeUTCObjectFieldName ne %s or " +
					"dateTimeUTCObjectFieldName eq null",
				dateTimeString1),
			_objectDefinition2, 2);

		// Formula field

		assertEquals(
			_defaultObjectEntryManager.addObjectEntry(
				dtoConverterContext, _objectDefinition2,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"integerObjectFieldName", 3
						).put(
							"longIntegerObjectFieldName", 2
						).build();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"formulaObjectFieldName", 1.5
					).build();
				}
			});

		// Picklist by list entry

		ListTypeEntry listTypeEntry =
			_listTypeEntryLocalService.addListTypeEntry(
				null, adminUser.getUserId(),
				listTypeDefinition.getListTypeDefinitionId(),
				RandomTestUtil.randomString(),
				Collections.singletonMap(
					LocaleUtil.US, RandomTestUtil.randomString()),
				0, listTypeDefinition.isSystem());

		ListEntry listEntry = new ListEntry() {
			{
				key = listTypeEntry.getKey();
				name = listTypeEntry.getName(LocaleUtil.US);
			}
		};

		_assertPicklistObjectField(listEntry, listEntry);

		// Picklist by list type entry key

		_assertPicklistObjectField(listEntry, listTypeEntry.getKey());

		// Picklist by map

		_assertPicklistObjectField(
			listEntry,
			HashMapBuilder.put(
				"key", listTypeEntry.getKey()
			).put(
				"name", listTypeEntry.getName(LocaleUtil.US)
			).build());

		// Relationship

		String newExternalReferenceCode = RandomTestUtil.randomString();

		AssertUtils.assertFailure(
			NoSuchObjectEntryException.class,
			StringBundler.concat(
				"No ObjectEntry exists with the key ",
				"{externalReferenceCode=", newExternalReferenceCode,
				", groupId=0, companyId=", companyId, ", objectDefinitionId=",
				_objectDefinition1.getObjectDefinitionId(), "}"),
			() -> _defaultObjectEntryManager.addObjectEntry(
				dtoConverterContext, _objectDefinition2,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							_objectRelationshipERCObjectFieldName,
							newExternalReferenceCode
						).build();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY));
	}

	@Test
	public void testAddObjectEntryWithLocalizedAttachmentObjectField()
		throws Exception {

		_enableObjectEntryVersioning();

		ObjectFieldUtil.addCustomObjectField(
			new AttachmentObjectFieldBuilder(
			).labelMap(
				RandomTestUtil.randomLocaleStringMap()
			).localized(
				true
			).name(
				"localizedAttachment"
			).objectDefinitionId(
				_objectDefinition1.getObjectDefinitionId()
			).objectFieldSettings(
				Arrays.asList(
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.
							NAME_ACCEPTED_FILE_EXTENSIONS
					).value(
						"txt"
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_FILE_SOURCE
					).value(
						ObjectFieldSettingConstants.
							VALUE_USER_COMPUTER_TO_DOCS_AND_MEDIA
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_MAX_FILE_SIZE
					).value(
						"100"
					).build())
			).userId(
				TestPropsValues.getUserId()
			).build());

		ObjectEntry objectEntry = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, _objectDefinition1,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"localizedAttachment_i18n",
						HashMapBuilder.<String, Object>put(
							"en_US",
							_addTempFileEntry(
								_objectDefinition1.getPortletId(),
								StringUtil.randomString())
						).build()
					).build();
				}
			},
			null);

		FileEntry fileEntry = (FileEntry)_getLocalizedPropertyValue(
			"en_US", objectEntry, "localizedAttachment");

		Assert.assertNotNull(
			_dlAppLocalService.getFileEntry(fileEntry.getId()));
	}

	@Test
	public void testAddObjectEntryWithLocalizedRichTextObjectField()
		throws Exception {

		ObjectEntry objectEntry = null;

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.security.antisamy.internal." +
					"AntiSamySanitizerImpl",
				LoggerTestUtil.WARN)) {

			objectEntry = _defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, _objectDefinition2,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"localizedRichTextObjectFieldName_i18n",
							HashMapBuilder.<String, Object>put(
								"en_US",
								"en_US <script>console.log('XSS');</script>"
							).put(
								"pt_BR",
								"pt_BR <script>console.log('XSS');</script>"
							).build()
						).build();
					}
				},
				null);

			List<LogEntry> logEntries = logCapture.getLogEntries();

			Assert.assertEquals(logEntries.toString(), 2, logEntries.size());

			for (LogEntry logEntry : logEntries) {
				Assert.assertEquals(
					LoggerTestUtil.WARN, logEntry.getPriority());
				Assert.assertEquals(
					"The script tag is not allowed for security reasons. " +
						"This tag should not affect the display of the input. ",
					logEntry.getMessage());
				Assert.assertNull(logEntry.getThrowable());
			}
		}

		Assert.assertEquals(
			"en_US",
			_getLocalizedPropertyValue(
				"en_US", objectEntry, "localizedRichTextObjectFieldName"));
		Assert.assertEquals(
			"pt_BR",
			_getLocalizedPropertyValue(
				"pt_BR", objectEntry, "localizedRichTextObjectFieldName"));
	}

	@Test
	@TestInfo("LPD-56833")
	public void testAddObjectEntryWithMissingObjectEntryFolderReference()
		throws Exception {

		String externalReferenceCode = RandomTestUtil.randomString();

		AssertUtils.assertFailure(
			NoSuchObjectEntryFolderException.class,
			String.format(
				"No ObjectEntryFolder exists with the key {externalReference" +
					"Code=%s, groupId=%s, companyId=%s}",
				externalReferenceCode, 0, TestPropsValues.getCompanyId()),
			() ->
				_objectEntryFolderLocalService.
					getObjectEntryFolderByExternalReferenceCode(
						externalReferenceCode, 0,
						TestPropsValues.getCompanyId()));

		try (SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			ObjectEntry objectEntry = new ObjectEntry();

			objectEntry.setObjectEntryFolderExternalReferenceCode(
				externalReferenceCode);

			_defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, _objectDefinition1, objectEntry,
				ObjectDefinitionConstants.SCOPE_COMPANY);
		}

		ObjectEntryFolder objectEntryFolder =
			_objectEntryFolderLocalService.
				getObjectEntryFolderByExternalReferenceCode(
					externalReferenceCode, 0, TestPropsValues.getCompanyId());

		AssertUtils.assertEquals(
			WorkflowConstants.STATUS_EMPTY, objectEntryFolder.getStatus());

		_objectEntryFolderLocalService.deleteObjectEntryFolder(
			objectEntryFolder);
	}

	@Test
	@TestInfo("LPD-55658")
	public void testAddObjectEntryWithMissingParentObjectEntryReference()
		throws Throwable {

		String externalReferenceCode = RandomTestUtil.randomString();

		_testAddObjectEntryWithMissingParentObjectEntryReference(
			_objectDefinition2,
			HashMapBuilder.<String, Object>put(
				_objectRelationshipERCObjectFieldName, externalReferenceCode
			).build(),
			0, externalReferenceCode, _objectDefinition1, new HashMap<>());

		String requiredObjectFieldName = "a" + RandomTestUtil.randomString();

		ObjectDefinition parentObjectDefinition = _addObjectDefinition(
			Arrays.asList(
				new TextObjectFieldBuilder(
				).indexed(
					true
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					requiredObjectFieldName
				).required(
					true
				).build()));

		String objectRelationshipName = "a" + RandomTestUtil.randomString();

		_objectRelationshipLocalService.addObjectRelationship(
			null, adminUser.getUserId(),
			parentObjectDefinition.getObjectDefinitionId(),
			_objectDefinition1.getObjectDefinitionId(), 0,
			ObjectRelationshipConstants.DELETION_TYPE_CASCADE, null, false,
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			objectRelationshipName, false,
			ObjectRelationshipConstants.TYPE_ONE_TO_MANY, null);

		externalReferenceCode = RandomTestUtil.randomString();

		_testAddObjectEntryWithMissingParentObjectEntryReference(
			_objectDefinition1,
			HashMapBuilder.<String, Object>put(
				objectRelationshipName,
				HashMapBuilder.put(
					"externalReferenceCode", externalReferenceCode
				).build()
			).build(),
			0, externalReferenceCode, parentObjectDefinition,
			HashMapBuilder.<String, Object>put(
				requiredObjectFieldName, RandomTestUtil.randomString()
			).build());

		ObjectField objectField = new TextObjectFieldBuilder(
		).indexed(
			true
		).labelMap(
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
		).name(
			"a" + RandomTestUtil.randomString()
		).required(
			false
		).build();

		parentObjectDefinition = _addObjectDefinition(
			Collections.singletonList(objectField),
			ObjectDefinitionConstants.SCOPE_SITE);

		ObjectDefinition childObjectDefinition = _addObjectDefinition(
			Collections.singletonList(objectField),
			ObjectDefinitionConstants.SCOPE_SITE);

		ObjectRelationship objectRelationship =
			_objectRelationshipLocalService.addObjectRelationship(
				null, adminUser.getUserId(),
				parentObjectDefinition.getObjectDefinitionId(),
				childObjectDefinition.getObjectDefinitionId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_CASCADE, null, false,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				"a" + RandomTestUtil.randomString(), false,
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY, null);

		String objectRelationshipERCObjectFieldName =
			_getObjectRelationshipERCObjectFieldName(
				objectFieldLocalService.getObjectField(
					objectRelationship.getObjectFieldId2()));

		externalReferenceCode = RandomTestUtil.randomString();
		Group group = GroupTestUtil.addGroup();

		_testAddObjectEntryWithMissingParentObjectEntryReference(
			childObjectDefinition,
			HashMapBuilder.<String, Object>put(
				objectRelationshipERCObjectFieldName, externalReferenceCode
			).build(),
			group.getGroupId(), externalReferenceCode, parentObjectDefinition,
			Collections.emptyMap());
	}

	@Test
	@TestInfo("LPD-58490")
	public void testAddObjectEntryWithMissingRoleReference() throws Exception {

		// Lazy referencing disabled

		Permission permission = new Permission() {
			{
				actionIds = new String[] {ActionKeys.UPDATE};
				roleExternalReferenceCode = RandomTestUtil.randomString();
				roleName = RandomTestUtil.randomString();
			}
		};

		AssertUtils.assertFailure(
			NoSuchRoleException.class,
			String.format(
				"No Role exists with the key {externalReferenceCode=%s, " +
					"companyId=%s}",
				permission.getRoleExternalReferenceCode(),
				_objectDefinition1.getCompanyId()),
			() -> _defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, _objectDefinition1,
				new ObjectEntry() {
					{
						setPermissions(new Permission[] {permission});
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY));

		// Lazy referencing enabled

		try (SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			ObjectEntry objectEntry = _defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, _objectDefinition1,
				new ObjectEntry() {
					{
						setPermissions(new Permission[] {permission});
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY);

			Role role = _roleLocalService.fetchRoleByExternalReferenceCode(
				permission.getRoleExternalReferenceCode(),
				_objectDefinition1.getCompanyId());

			Assert.assertEquals(Role.class.getName(), role.getClassName());
			Assert.assertEquals(permission.getRoleName(), role.getName());
			Assert.assertEquals(
				WorkflowConstants.STATUS_EMPTY, role.getStatus());

			Assert.assertTrue(
				_resourcePermissionLocalService.hasResourcePermission(
					_objectDefinition1.getCompanyId(),
					_objectDefinition1.getClassName(),
					ResourceConstants.SCOPE_INDIVIDUAL,
					String.valueOf(objectEntry.getId()), role.getRoleId(),
					ActionKeys.UPDATE));
		}
	}

	@Test
	public void testAddObjectEntryWithMissingTaxonomyCategoryBriefReference()
		throws Exception {

		// Lazy referencing disabled

		Group companyGroup = _groupLocalService.getCompanyGroup(
			TestPropsValues.getCompanyId());
		String parentTaxonomyCategoryExternalReferenceCode =
			RandomTestUtil.randomString();
		String taxonomyCategoryExternalReferenceCode1 =
			RandomTestUtil.randomString();
		String taxonomyCategoryExternalReferenceCode2 =
			RandomTestUtil.randomString();
		String taxonomyVocabularyExternalReferenceCode =
			RandomTestUtil.randomString();

		ObjectEntry objectEntry = new ObjectEntry() {
			{
				setTaxonomyCategoryBriefs(
					new TaxonomyCategoryBrief[] {
						new TaxonomyCategoryBrief() {
							{
								scope = Scope.of(
									companyGroup, LocaleUtil.getDefault());
								taxonomyCategoryExternalReferenceCode =
									taxonomyCategoryExternalReferenceCode1;

								setParentTaxonomyCategory(
									new ParentTaxonomyCategory() {
										{
											setExternalReferenceCode(
												parentTaxonomyCategoryExternalReferenceCode);
										}
									});
							}
						},
						new TaxonomyCategoryBrief() {
							{
								scope = Scope.of(
									companyGroup, LocaleUtil.getDefault());
								taxonomyCategoryExternalReferenceCode =
									taxonomyCategoryExternalReferenceCode2;

								setParentTaxonomyVocabulary(
									new ParentTaxonomyVocabulary() {
										{
											setExternalReferenceCode(
												taxonomyVocabularyExternalReferenceCode);
										}
									});
							}
						}
					});
			}
		};

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.object.rest.internal.util.ServiceContextUtil",
				LoggerTestUtil.ERROR)) {

			_defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, _objectDefinition1, objectEntry,
				ObjectDefinitionConstants.SCOPE_COMPANY);

			Assert.fail();
		}
		catch (Exception exception) {
			Assert.assertTrue(
				exception.getCause() instanceof NoSuchCategoryException);
		}

		// Lazy referencing enabled

		try (SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			objectEntry = _defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, _objectDefinition1, objectEntry,
				ObjectDefinitionConstants.SCOPE_COMPANY);

			AssetCategory assetCategory1 =
				_assetCategoryLocalService.
					fetchAssetCategoryByExternalReferenceCode(
						taxonomyCategoryExternalReferenceCode1,
						companyGroup.getGroupId());

			Assert.assertEquals(
				AssetVocabularyConstants.EMPTY_VOCABULARY_ID,
				assetCategory1.getVocabularyId());
			Assert.assertEquals(
				WorkflowConstants.STATUS_EMPTY, assetCategory1.getStatus());

			AssetCategory parentAssetCategory =
				_assetCategoryLocalService.
					getAssetCategoryByExternalReferenceCode(
						parentTaxonomyCategoryExternalReferenceCode,
						companyGroup.getGroupId());

			Assert.assertEquals(
				assetCategory1.getParentCategoryId(),
				parentAssetCategory.getCategoryId());
			Assert.assertEquals(
				WorkflowConstants.STATUS_EMPTY,
				parentAssetCategory.getStatus());

			AssetCategory assetCategory2 =
				_assetCategoryLocalService.
					fetchAssetCategoryByExternalReferenceCode(
						taxonomyCategoryExternalReferenceCode2,
						companyGroup.getGroupId());

			Assert.assertEquals(
				AssetCategoryConstants.DEFAULT_PARENT_CATEGORY_ID,
				assetCategory2.getParentCategoryId());
			Assert.assertEquals(
				WorkflowConstants.STATUS_EMPTY, assetCategory2.getStatus());

			AssetVocabulary assetVocabulary =
				_assetVocabularyLocalService.
					fetchAssetVocabularyByExternalReferenceCode(
						taxonomyVocabularyExternalReferenceCode,
						companyGroup.getGroupId());

			Assert.assertEquals(
				assetCategory2.getVocabularyId(),
				assetVocabulary.getVocabularyId());
			Assert.assertEquals(
				WorkflowConstants.STATUS_EMPTY, assetVocabulary.getStatus());

			AssetEntry assetEntry = _assetEntryLocalService.getEntry(
				_objectDefinition1.getClassName(), objectEntry.getId());

			Assert.assertArrayEquals(
				ArrayUtil.sortedUnique(
					new long[] {
						assetCategory1.getCategoryId(),
						assetCategory2.getCategoryId()
					}),
				ArrayUtil.sortedUnique(
					_assetEntryAssetCategoryRelLocalService.
						getAssetCategoryPrimaryKeys(assetEntry.getEntryId())));
		}
	}

	@FeatureFlag("LPD-108620")
	@Test
	public void testAddObjectEntryWithOneToOneObjectRelationship()
		throws Exception {

		ObjectDefinition parentObjectDefinition = _addObjectDefinition();

		ObjectEntry parentObjectEntry = _addObjectEntry(
			parentObjectDefinition, new HashMap<>());

		ObjectDefinition childObjectDefinition = _addObjectDefinition();

		ObjectRelationship objectRelationship =
			ObjectRelationshipTestUtil.addObjectRelationship(
				parentObjectDefinition, childObjectDefinition,
				adminUser.getUserId(),
				ObjectRelationshipConstants.TYPE_ONE_TO_ONE);

		ObjectField objectField = objectFieldLocalService.getObjectField(
			objectRelationship.getObjectFieldId2());

		ObjectEntry childObjectEntry = _addObjectEntry(
			childObjectDefinition,
			HashMapBuilder.<String, Object>put(
				objectField.getName(), parentObjectEntry.getId()
			).build());

		Map<String, Object> properties = childObjectEntry.getProperties();

		Assert.assertEquals(
			parentObjectEntry.getExternalReferenceCode(),
			properties.get(
				_getObjectRelationshipERCObjectFieldName(objectField)));
		Assert.assertEquals(
			GetterUtil.getLong(parentObjectEntry.getId()),
			GetterUtil.getLong(properties.get(objectField.getName())));
	}

	@Test
	public void testAddObjectEntryWithPortletImportInProcess()
		throws Exception {

		ExportImportThreadLocal.setPortletImportInProcess(true);

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_APPROVED,
			_addObjectEntry(
				objectDefinition, WorkflowConstants.STATUS_APPROVED));
		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_APPROVED,
			_addObjectEntry(objectDefinition, WorkflowConstants.STATUS_DRAFT));
		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_APPROVED,
			_addObjectEntry(
				objectDefinition, WorkflowConstants.STATUS_EXPIRED));
		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_APPROVED,
			_addObjectEntry(
				objectDefinition, WorkflowConstants.STATUS_PENDING));
		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_APPROVED,
			_addObjectEntry(
				objectDefinition, WorkflowConstants.STATUS_SCHEDULED));

		objectDefinition.setEnableObjectEntryDraft(true);

		objectDefinition = objectDefinitionLocalService.updateObjectDefinition(
			objectDefinition);

		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_APPROVED,
			_addObjectEntry(
				objectDefinition, WorkflowConstants.STATUS_APPROVED));
		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_APPROVED,
			_addObjectEntry(
				objectDefinition, WorkflowConstants.STATUS_EXPIRED));
		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_APPROVED,
			_addObjectEntry(
				objectDefinition, WorkflowConstants.STATUS_SCHEDULED));
		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_DRAFT,
			_addObjectEntry(objectDefinition, WorkflowConstants.STATUS_DRAFT));
		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_DRAFT,
			_addObjectEntry(
				objectDefinition, WorkflowConstants.STATUS_PENDING));

		objectDefinition.setEnableObjectEntrySchedule(true);

		objectDefinition = objectDefinitionLocalService.updateObjectDefinition(
			objectDefinition);

		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_APPROVED,
			_addObjectEntry(
				objectDefinition, WorkflowConstants.STATUS_APPROVED));
		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_DRAFT,
			_addObjectEntry(objectDefinition, WorkflowConstants.STATUS_DRAFT));
		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_DRAFT,
			_addObjectEntry(
				objectDefinition, WorkflowConstants.STATUS_PENDING));
		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_EXPIRED,
			_addObjectEntry(
				objectDefinition, WorkflowConstants.STATUS_EXPIRED));
		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_SCHEDULED,
			_addObjectEntry(
				objectDefinition, WorkflowConstants.STATUS_SCHEDULED));

		ExportImportThreadLocal.setPortletImportInProcess(false);
	}

	@Test
	public void testAddObjectEntryWithRelationshipObjectField()
		throws Exception {

		ObjectEntry objectEntry = _addObjectEntry(
			_objectDefinition1,
			HashMapBuilder.<String, Object>put(
				"textObjectFieldName", RandomTestUtil.randomString()
			).build());

		_user = _addUser();

		Role role = _addRoleUser(
			new String[] {ObjectActionKeys.ADD_OBJECT_ENTRY},
			_objectDefinition2, _user);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have VIEW permission for ",
				_objectDefinition1.getClassName(), StringPool.SPACE,
				objectEntry.getId()),
			() -> _addObjectEntry(
				_objectDefinition2,
				HashMapBuilder.<String, Object>put(
					_objectRelationshipFieldName, objectEntry.getId()
				).build()));

		_resourcePermissionLocalService.setResourcePermissions(
			companyId, _objectDefinition1.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry.getId()), role.getRoleId(),
			new String[] {ActionKeys.VIEW});

		assertEquals(
			_addObjectEntry(
				_objectDefinition2,
				HashMapBuilder.<String, Object>put(
					_objectRelationshipFieldName, objectEntry.getId()
				).build()),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						_objectRelationshipFieldName, objectEntry.getId()
					).build();
				}
			});
	}

	@Test
	public void testAddObjectEntryWithRequiredRelationshipObjectField()
		throws Exception {

		ObjectField objectField = _objectFieldLocalService.fetchObjectField(
			_objectDefinition2.getObjectDefinitionId(),
			_objectRelationshipFieldName);

		_objectFieldLocalService.updateRequired(
			objectField.getObjectFieldId(), true);

		AssertUtils.assertFailure(
			ObjectEntryValuesException.Required.class,
			"No value was provided for required object field \"" +
				_objectRelationshipFieldName + "\"",
			() -> _addObjectEntry(
				_objectDefinition2,
				HashMapBuilder.<String, Object>put(
					_objectRelationshipFieldName, 0
				).build()));
		AssertUtils.assertFailure(
			ObjectEntryValuesException.Required.class,
			"No value was provided for required object field \"" +
				_objectRelationshipFieldName + "\"",
			() -> _addObjectEntry(
				_objectDefinition2,
				HashMapBuilder.<String, Object>put(
					_objectRelationshipFieldName, 0L
				).build()));
		AssertUtils.assertFailure(
			ObjectEntryValuesException.Required.class,
			"No value was provided for required object field \"" +
				_objectRelationshipFieldName + "\"",
			() -> _addObjectEntry(_objectDefinition2, new HashMap<>()));

		ObjectEntry objectEntry1 = _addObjectEntry(
			_objectDefinition1,
			HashMapBuilder.<String, Object>put(
				"textObjectFieldName", RandomTestUtil.randomString()
			).build());

		ObjectEntry objectEntry2 = _addObjectEntry(
			_objectDefinition2,
			HashMapBuilder.<String, Object>put(
				_objectRelationshipFieldName, objectEntry1.getId()
			).build());

		Assert.assertEquals(
			GetterUtil.getLong(objectEntry1.getId()),
			GetterUtil.getLong(
				objectEntry2.getProperties(
				).get(
					_objectRelationshipFieldName
				)));
	}

	@Test
	public void testAddObjectEntryWithRichTextObjectField() throws Exception {
		ObjectDefinition objectDefinition = _addObjectDefinition(
			Collections.singletonList(
				new RichTextObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"richTextObjectFieldName"
				).build()),
			ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectEntry objectEntry = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, objectDefinition,
			new ObjectEntry() {
				{
					properties = Collections.emptyMap();
				}
			},
			null);

		Assert.assertEquals(
			MapUtil.getString(
				objectEntry.getProperties(), "richTextObjectFieldName"),
			StringPool.BLANK);

		String value = RandomTestUtil.randomString();

		objectEntry = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, objectDefinition,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"richTextObjectFieldName", value
					).build();
				}
			},
			null);

		Assert.assertEquals(
			MapUtil.getString(
				objectEntry.getProperties(), "richTextObjectFieldName"),
			value);

		objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);
	}

	@Test
	public void testAddObjectEntryWithScheduleDates() throws Exception {

		// User non-UTC timezone

		ObjectDefinition objectDefinition = _addObjectDefinition(
			Collections.singletonList(
				new TextObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"textObjectFieldName"
				).build()));

		LocalDateTime localDateTime = LocalDateTime.now(
		).plusDays(
			1
		).truncatedTo(
			ChronoUnit.MINUTES
		);

		Timestamp timestamp = Timestamp.valueOf(localDateTime);

		User user = UserTestUtil.addOmniadminUser();

		user.setTimeZoneId("America/Sao_Paulo");

		user = _userLocalService.updateUser(user);

		ZonedDateTime zonedDateTime = localDateTime.atZone(
			ZoneId.of(user.getTimeZoneId()));

		Timestamp zonedTimestamp = Timestamp.from(zonedDateTime.toInstant());

		ObjectEntry objectEntry2 = _defaultObjectEntryManager.addObjectEntry(
			new DefaultDTOConverterContext(
				false, Collections.emptyMap(), dtoConverterRegistry, null,
				LocaleUtil.getDefault(), null, user),
			objectDefinition,
			new ObjectEntry() {
				{
					setDisplayDate(zonedTimestamp);
					setExpirationDate(zonedTimestamp);
					setReviewDate(zonedTimestamp);
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		assertEquals(
			objectEntry2,
			new ObjectEntry() {
				{
					setDisplayDate(timestamp);
					setExpirationDate(timestamp);
					setReviewDate(timestamp);
				}
			});

		Assert.assertNotEquals(
			objectEntry2,
			new ObjectEntry() {
				{
					setDisplayDate(zonedTimestamp);
					setExpirationDate(zonedTimestamp);
					setReviewDate(zonedTimestamp);
				}
			});

		_userLocalService.deleteUser(user);

		// User UTC Timezone

		ObjectEntry objectEntry1 = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, objectDefinition,
			new ObjectEntry() {
				{
					setDisplayDate(timestamp);
					setExpirationDate(timestamp);
					setProperties(
						HashMapBuilder.<String, Object>put(
							"textObjectFieldName", RandomTestUtil.randomString()
						).build());
					setReviewDate(timestamp);
				}
			},
			null);

		Assert.assertEquals(timestamp, objectEntry1.getDisplayDate());
		Assert.assertEquals(timestamp, objectEntry1.getExpirationDate());
		Assert.assertEquals(timestamp, objectEntry1.getReviewDate());
	}

	@Test
	public void testAddObjectEntryWithStaticObjectFieldValues()
		throws Exception {

		assertEquals(
			_defaultObjectEntryManager.addObjectEntry(
				dtoConverterContext, _objectDefinition2,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"dateObjectFieldName", "2020-01-02"
						).put(
							"decimalObjectFieldName", 15.7
						).put(
							"integerObjectFieldName", 15
						).put(
							"longIntegerObjectFieldName", 100L
						).put(
							"textObjectFieldName", "textObjectFieldValue"
						).putAll(
							_localizedObjectFieldI18nValues
						).build();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"dateObjectFieldName", "2020-01-02"
					).put(
						"decimalObjectFieldName", 15.7
					).put(
						"integerObjectFieldName", 15
					).put(
						"longIntegerObjectFieldName", 100L
					).put(
						"textObjectFieldName", "textObjectFieldValue"
					).putAll(
						_localizedObjectFieldI18nValues
					).build();
				}
			});
	}

	@Test
	public void testAddOrUpdateObjectEntryWithFriendlyURL() throws Exception {
		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		objectDefinition.setFriendlyURLSeparator("test");

		objectDefinition = objectDefinitionLocalService.updateObjectDefinition(
			objectDefinition);

		ObjectEntry objectEntry = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, objectDefinition,
			new ObjectEntry() {
				{
					setFriendlyUrlPath(RandomTestUtil.randomString());
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		Assert.assertEquals(
			objectEntry.getExternalReferenceCode(),
			objectEntry.getFriendlyUrlPath());

		objectDefinition.setEnableFriendlyURLCustomization(true);

		objectDefinition = objectDefinitionLocalService.updateObjectDefinition(
			objectDefinition);

		objectEntry = _defaultObjectEntryManager.updateObjectEntry(
			_simpleDTOConverterContext, objectDefinition, objectEntry.getId(),
			new ObjectEntry() {
				{
					setFriendlyUrlPath("Test URL");
				}
			});

		Assert.assertEquals("test-url", objectEntry.getFriendlyUrlPath());

		objectEntry = _defaultObjectEntryManager.updateObjectEntry(
			_simpleDTOConverterContext, objectDefinition, objectEntry.getId(),
			new ObjectEntry() {
				{
					setFriendlyUrlPath("Accès aux crédits");
				}
			});

		Assert.assertEquals(
			"accès-aux-crédits", objectEntry.getFriendlyUrlPath());

		objectEntry = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, objectDefinition,
			new ObjectEntry() {
				{
					setFriendlyUrlPath_i18n(
						HashMapBuilder.put(
							"en_US", "Test URL"
						).put(
							"es_ES", "Test URL Spanish"
						).put(
							"fr_FR", "Accès aux crédits"
						).put(
							"pt_BR", ""
						).build());
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		AssertUtils.assertEquals(
			HashMapBuilder.put(
				"en_US", "test-url-1"
			).put(
				"es_ES", "test-url-spanish"
			).put(
				"fr_FR", "accès-aux-crédits-1"
			).build(),
			objectEntry.getFriendlyUrlPath_i18n());

		objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);
	}

	@Test
	public void testAddOrUpdateObjectEntryWithObjectAction() throws Exception {
		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Collections.singletonList(
					new IntegerObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"integerObjectField"
					).build()),
				false);

		Class<?> clazz = getClass();

		UnicodeProperties parametersUnicodeProperties =
			UnicodePropertiesBuilder.create(
				true
			).put(
				"script",
				StringUtil.read(
					clazz,
					StringBundler.concat(
						"dependencies/", clazz.getSimpleName(),
						StringPool.PERIOD, testName.getMethodName(), ".groovy"))
			).build();

		_addObjectAction(
			objectDefinition, ObjectActionExecutorConstants.KEY_GROOVY,
			ObjectActionTriggerConstants.KEY_ON_AFTER_ADD,
			parametersUnicodeProperties);
		_addObjectAction(
			objectDefinition, ObjectActionExecutorConstants.KEY_GROOVY,
			ObjectActionTriggerConstants.KEY_ON_AFTER_UPDATE,
			parametersUnicodeProperties);

		int randomInt1 = RandomTestUtil.randomInt();

		ObjectEntry objectEntry = _addObjectEntry(
			objectDefinition,
			HashMapBuilder.<String, Object>put(
				"integerObjectField", randomInt1
			).build());

		objectEntry = _defaultObjectEntryManager.getObjectEntry(
			_simpleDTOConverterContext, objectDefinition, objectEntry.getId());

		Assert.assertEquals(
			randomInt1 + 2,
			MapUtil.getInteger(
				objectEntry.getProperties(), "integerObjectField"));

		ThreadLocal<Map<Long, Set<Long>>> threadLocal =
			ReflectionTestUtil.getFieldValue(
				ObjectActionThreadLocal.class, "_objectEntryIdsMap");

		threadLocal.set(new HashMap<>());

		int randomInt2 = RandomTestUtil.randomInt();

		objectEntry = _defaultObjectEntryManager.updateObjectEntry(
			_simpleDTOConverterContext, objectDefinition, objectEntry.getId(),
			new ObjectEntry() {
				{
					setProperties(
						HashMapBuilder.<String, Object>put(
							"integerObjectField", randomInt2
						).build());
				}
			});

		Assert.assertEquals(
			randomInt2 + 1,
			MapUtil.getInteger(
				objectEntry.getProperties(), "integerObjectField"));

		objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);
	}

	@Test
	public void testAddOrUpdateObjectEntryWithPicklistObjectField()
		throws Exception {

		ListTypeDefinition listTypeDefinition =
			listTypeDefinitionLocalService.addListTypeDefinition(
				null, TestPropsValues.getUserId(),
				Collections.singletonMap(
					LocaleUtil.getDefault(), RandomTestUtil.randomString()),
				false,
				ListUtil.fromArray(
					ListTypeEntryUtil.createListTypeEntry(
						"listTypeEntryKey1",
						Collections.singletonMap(
							LocaleUtil.US, RandomTestUtil.randomString())),
					ListTypeEntryUtil.createListTypeEntry(
						"listTypeEntryKey2",
						Collections.singletonMap(
							LocaleUtil.US, RandomTestUtil.randomString()))),
				new ServiceContext());

		ObjectDefinition objectDefinition = _addObjectDefinition(
			Collections.singletonList(
				new PicklistObjectFieldBuilder(
				).indexed(
					true
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).listTypeDefinitionId(
					listTypeDefinition.getListTypeDefinitionId()
				).name(
					"picklistObjectFieldName"
				).build()));

		long objectEntryId1 = _addAndAssertObjectEntryWithPicklistObjectField(
			null, StringPool.BLANK, objectDefinition);
		long objectEntryId2 = _addAndAssertObjectEntryWithPicklistObjectField(
			StringPool.BLANK, StringPool.BLANK, objectDefinition);
		long objectEntryId3 = _addAndAssertObjectEntryWithPicklistObjectField(
			"listTypeEntryKey1", "listTypeEntryKey1", objectDefinition);
		long objectEntryId4 = _addAndAssertObjectEntryWithPicklistObjectField(
			"listTypeEntryKey2", "listTypeEntryKey2", objectDefinition);

		_addObjectFieldSettingWithDefaultValue(
			"listTypeEntryKey1", objectDefinition, "picklistObjectFieldName");

		ListEntry listEntry = _getListEntry(
			_defaultObjectEntryManager.getObjectEntry(
				_simpleDTOConverterContext, objectDefinition, objectEntryId2));

		Assert.assertEquals(StringPool.BLANK, listEntry.getKey());
		Assert.assertEquals(StringPool.BLANK, listEntry.getName());

		_updateAndAssertObjectEntryWithPicklistObjectField(
			StringPool.BLANK, StringPool.BLANK, objectDefinition,
			objectEntryId1);
		_updateAndAssertObjectEntryWithPicklistObjectField(
			StringPool.BLANK, StringPool.BLANK, objectDefinition,
			objectEntryId2);
		_updateAndAssertObjectEntryWithPicklistObjectField(
			"listTypeEntryKey1", "listTypeEntryKey1", objectDefinition,
			objectEntryId3);
		_updateAndAssertObjectEntryWithPicklistObjectField(
			"listTypeEntryKey2", "listTypeEntryKey2", objectDefinition,
			objectEntryId4);

		Assert.assertEquals(
			StringPool.BLANK,
			_getListEntryName(
				_defaultObjectEntryManager.getObjectEntry(
					_simpleDTOConverterContext, objectDefinition,
					objectEntryId1)));

		_addAndAssertObjectEntryWithPicklistObjectField(
			null, "listTypeEntryKey1", objectDefinition);
		_addAndAssertObjectEntryWithPicklistObjectField(
			StringPool.BLANK, StringPool.BLANK, objectDefinition);
		_addAndAssertObjectEntryWithPicklistObjectField(
			"listTypeEntryKey1", "listTypeEntryKey1", objectDefinition);
		_addAndAssertObjectEntryWithPicklistObjectField(
			"listTypeEntryKey2", "listTypeEntryKey2", objectDefinition);

		objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);
	}

	@Test
	public void testAddRelatedObjectEntry() throws Exception {
		_testAddRelatedObjectEntry(
			_companyObjectDefinitionAA, _companyObjectEntryA,
			_companyObjectRelationshipA_AA,
			_companyObjectRelationshipA_AAObjectField2,
			_companyObjectRelationshipB_AAObjectField2,
			ObjectDefinitionConstants.SCOPE_COMPANY,
			(objectEntry1, objectEntry2, objectRelationship) ->
				_defaultObjectEntryManager.addRelatedObjectEntry(
					_createDTOConverterContext(),
					objectEntry1.getExternalReferenceCode(), objectEntry2,
					objectRelationship, null));
		_testAddRelatedObjectEntry(
			_companyObjectDefinitionAA, _companyObjectEntryA,
			_companyObjectRelationshipA_AA,
			_companyObjectRelationshipA_AAObjectField2,
			_companyObjectRelationshipB_AAObjectField2,
			ObjectDefinitionConstants.SCOPE_COMPANY,
			(objectEntry1, objectEntry2, objectRelationship) ->
				_defaultObjectEntryManager.addRelatedObjectEntry(
					_createDTOConverterContext(), objectEntry2,
					objectEntry1.getId(), objectRelationship));
		_testAddRelatedObjectEntry(
			_siteObjectDefinitionAA, _siteObjectEntryA,
			_siteObjectRelationshipA_AA,
			_siteObjectRelationshipA_AAObjectField2,
			_siteObjectRelationshipB_AAObjectField2, _group.getGroupKey(),
			(objectEntry1, objectEntry2, objectRelationship) ->
				_defaultObjectEntryManager.addRelatedObjectEntry(
					_createDTOConverterContext(),
					objectEntry1.getExternalReferenceCode(), objectEntry2,
					objectRelationship, _group.getGroupKey()));
	}

	@Test
	public void testAddRelatedObjectEntryWithoutObjectEntryFolder()
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry(DepotConstants.TYPE_SPACE);

		ObjectDefinition parentObjectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Collections.singletonList(
					new TextObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"title"
					).build()),
				ObjectDefinitionConstants.SCOPE_DEPOT);

		_objectDefinitionSettingLocalService.addObjectDefinitionSetting(
			TestPropsValues.getUserId(),
			parentObjectDefinition.getObjectDefinitionId(),
			ObjectDefinitionSettingConstants.NAME_ACCEPT_ALL_GROUPS,
			StringPool.TRUE);

		ObjectDefinition childObjectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Collections.singletonList(
					new TextObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"title"
					).build()),
				ObjectDefinitionConstants.SCOPE_DEPOT);

		_objectDefinitionSettingLocalService.addObjectDefinitionSetting(
			TestPropsValues.getUserId(),
			childObjectDefinition.getObjectDefinitionId(),
			ObjectDefinitionSettingConstants.NAME_ACCEPT_ALL_GROUPS,
			StringPool.TRUE);

		ObjectRelationship objectRelationship =
			_objectRelationshipLocalService.addObjectRelationship(
				null, TestPropsValues.getUserId(),
				parentObjectDefinition.getObjectDefinitionId(),
				childObjectDefinition.getObjectDefinitionId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_CASCADE, null, true,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				StringUtil.randomId(), false,
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY, null);

		String scopeKey = String.valueOf(depotEntry.getGroupId());

		ObjectEntry parentObjectEntry =
			_defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, parentObjectDefinition,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"title", RandomTestUtil.randomString()
						).build();
					}
				},
				scopeKey);

		com.liferay.object.model.ObjectEntry serviceBuilderParentObjectEntry =
			_objectEntryLocalService.getObjectEntry(parentObjectEntry.getId());

		Assert.assertNotEquals(
			0, serviceBuilderParentObjectEntry.getObjectEntryFolderId());

		ObjectEntry childObjectEntry =
			_defaultObjectEntryManager.addRelatedObjectEntry(
				_simpleDTOConverterContext,
				parentObjectEntry.getExternalReferenceCode(),
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"title", RandomTestUtil.randomString()
						).build();
					}
				},
				objectRelationship, scopeKey);

		com.liferay.object.model.ObjectEntry serviceBuilderChildObjectEntry =
			_objectEntryLocalService.getObjectEntry(childObjectEntry.getId());

		Assert.assertEquals(
			0, serviceBuilderChildObjectEntry.getObjectEntryFolderId());

		objectRelationship =
			_objectRelationshipLocalService.updateObjectRelationship(
				objectRelationship.getExternalReferenceCode(),
				objectRelationship.getObjectRelationshipId(),
				objectRelationship.getParameterObjectFieldId(),
				objectRelationship.getDeletionType(), null, false,
				objectRelationship.getLabelMap(), null);

		_objectRelationshipLocalService.deleteObjectRelationship(
			objectRelationship);

		objectDefinitionLocalService.deleteObjectDefinition(
			childObjectDefinition);
		objectDefinitionLocalService.deleteObjectDefinition(
			parentObjectDefinition);
	}

	@FeatureFlag("LPD-108620")
	@Test
	public void testCopyObjectEntry() throws Exception {
		DepotEntry depotEntry = _addDepotEntry();

		ObjectDefinitionSetting objectDefinitionSetting =
			_objectDefinitionSettingLocalService.addObjectDefinitionSetting(
				TestPropsValues.getUserId(),
				_objectDefinition7.getObjectDefinitionId(),
				ObjectDefinitionSettingConstants.NAME_ACCEPTED_GROUP_IDS,
				String.valueOf(depotEntry.getGroupId()));

		ObjectEntryFolder objectEntryFolder1 =
			_objectEntryFolderLocalService.addObjectEntryFolder(
				RandomTestUtil.randomString(), depotEntry.getGroupId(),
				adminUser.getUserId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null, null, RandomTestUtil.randomString(),
				ServiceContextTestUtil.getServiceContext());

		ObjectEntryFolder objectEntryFolder2 =
			_objectEntryFolderLocalService.addObjectEntryFolder(
				RandomTestUtil.randomString(), depotEntry.getGroupId(),
				adminUser.getUserId(),
				objectEntryFolder1.getObjectEntryFolderId(), null, null,
				RandomTestUtil.randomString(),
				ServiceContextTestUtil.getServiceContext());

		_testCopyObjectEntry(
			depotEntry.getGroupId(), objectEntryFolder1, objectEntryFolder2);

		_testCopyObjectEntryDuplicateName(
			depotEntry.getGroupId(), objectEntryFolder1);
		_testCopyObjectEntryReplace(
			depotEntry.getGroupId(), objectEntryFolder1, objectEntryFolder2);

		_testCopyObjectEntryGroup(
			depotEntry.getGroupId(), objectDefinitionSetting);
		_testCopyObjectEntryWithAttachmentObjectField(
			depotEntry.getGroupId(), objectEntryFolder1);
		_testCopyObjectEntryWithRelatedObjectEntries(
			depotEntry.getGroupId(), objectEntryFolder1);
	}

	@Test
	public void testCopyObjectEntryByVersion() throws Exception {

		// Company scope

		_enableObjectEntryVersioning();

		ObjectEntry objectEntry = _updateObjectEntryVersion(
			_objectDefinition1,
			_addObjectEntry(
				_objectDefinition1,
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null, 1),
			2);

		ObjectEntry copyObjectEntry1 =
			_defaultObjectEntryManager.copyObjectEntryByVersion(
				_createDTOConverterContext(adminUser),
				objectEntry.getExternalReferenceCode(), _objectDefinition1,
				null, 2);

		assertEquals(
			_defaultObjectEntryManager.getObjectEntryByVersion(
				_createDTOConverterContext(adminUser),
				objectEntry.getExternalReferenceCode(), _objectDefinition1,
				null, 2),
			_defaultObjectEntryManager.getObjectEntryByVersion(
				_createDTOConverterContext(adminUser),
				copyObjectEntry1.getExternalReferenceCode(), _objectDefinition1,
				null, 1));

		// Site scope

		objectEntry = _updateObjectEntryVersion(
			_objectDefinition4,
			_addObjectEntry(
				_objectDefinition4,
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				_group.getGroupKey(), 1),
			2);

		ObjectEntry copyObjectEntry2 =
			_defaultObjectEntryManager.copyObjectEntryByVersion(
				_createDTOConverterContext(adminUser),
				objectEntry.getExternalReferenceCode(), _objectDefinition4,
				_group.getGroupKey(), 2);

		assertEquals(
			_defaultObjectEntryManager.getObjectEntryByVersion(
				_createDTOConverterContext(adminUser),
				objectEntry.getExternalReferenceCode(), _objectDefinition4,
				_group.getGroupKey(), 2),
			_defaultObjectEntryManager.getObjectEntryByVersion(
				_createDTOConverterContext(adminUser),
				copyObjectEntry2.getExternalReferenceCode(), _objectDefinition4,
				_group.getGroupKey(), 1));

		// Status draft

		_objectDefinition4.setEnableObjectEntryDraft(true);

		_objectDefinition4 =
			objectDefinitionLocalService.updateObjectDefinition(
				_objectDefinition4);

		ObjectEntry copyObjectEntry3 =
			_defaultObjectEntryManager.copyObjectEntryByVersion(
				_createDTOConverterContext(adminUser),
				objectEntry.getExternalReferenceCode(), _objectDefinition4,
				_group.getGroupKey(), 1);

		Status status = copyObjectEntry3.getStatus();

		AssertUtils.assertEquals(
			WorkflowConstants.STATUS_DRAFT, status.getCode());

		// Status expired

		_objectDefinition4.setEnableObjectEntryDraft(false);

		_objectDefinition4 =
			objectDefinitionLocalService.updateObjectDefinition(
				_objectDefinition4);

		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_EXPIRED,
			_defaultObjectEntryManager.expireObjectEntryByVersion(
				_createDTOConverterContext(adminUser),
				objectEntry.getExternalReferenceCode(), _objectDefinition4,
				_group.getGroupKey(), 2));

		ObjectEntry copyObjectEntry4 =
			_defaultObjectEntryManager.copyObjectEntryByVersion(
				_createDTOConverterContext(adminUser),
				objectEntry.getExternalReferenceCode(), _objectDefinition4,
				_group.getGroupKey(), 2);

		status = copyObjectEntry4.getStatus();

		AssertUtils.assertEquals(
			WorkflowConstants.STATUS_APPROVED, status.getCode());

		// Status in trash

		_assertFailureWithStatusInTrash(
			objectEntryExternalReferenceCode ->
				_defaultObjectEntryManager.copyObjectEntryByVersion(
					dtoConverterContext, objectEntryExternalReferenceCode,
					_objectDefinition4, _group.getGroupKey(), 1));
	}

	@Test
	public void testCopyObjectEntryByVersionWithTextObjectField()
		throws Exception {

		ObjectEntry objectEntry = _defaultObjectEntryManager.addObjectEntry(
			dtoConverterContext, _objectDefinition5,
			new ObjectEntry() {
				{
					externalReferenceCode = RandomTestUtil.randomString();
					keywords = new String[] {RandomTestUtil.randomString()};
					properties = HashMapBuilder.<String, Object>put(
						"localizedTextObjectFieldName_i18n",
						HashMapBuilder.put(
							"en_US", "en_US localizedTextObjectFieldValue1"
						).put(
							"pt_BR", "pt_BR localizedTextObjectFieldValue1"
						).build()
					).put(
						"textObjectFieldName", "textObjectFieldValue"
					).build();
					systemProperties = new SystemProperties() {
						{
							version = new Version() {
								{
									number = 1;
								}
							};
						}
					};
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectField objectField = objectFieldLocalService.fetchObjectField(
			_objectDefinition5.getObjectDefinitionId(),
			"localizedTextObjectFieldName");

		_objectDefinition5.setTitleObjectFieldId(
			objectField.getObjectFieldId());

		_objectDefinition5 =
			objectDefinitionLocalService.updateObjectDefinition(
				_objectDefinition5);

		_assertLocalizedTextObjectFieldValueCopy(
			"en_US localizedTextObjectFieldValue1 (Copy)",
			_defaultObjectEntryManager.copyObjectEntryByVersion(
				dtoConverterContext, objectEntry.getExternalReferenceCode(),
				_objectDefinition5, ObjectDefinitionConstants.SCOPE_COMPANY, 1),
			objectField);

		_assertLocalizedTextObjectFieldValueCopy(
			"en_US localizedTextObjectFieldValue1 (Copy 1)",
			_defaultObjectEntryManager.copyObjectEntryByVersion(
				dtoConverterContext, objectEntry.getExternalReferenceCode(),
				_objectDefinition5, ObjectDefinitionConstants.SCOPE_COMPANY, 1),
			objectField);

		objectField = objectFieldLocalService.fetchObjectField(
			_objectDefinition5.getObjectDefinitionId(), "textObjectFieldName");

		_objectDefinition5.setTitleObjectFieldId(
			objectField.getObjectFieldId());

		_objectDefinition5 =
			objectDefinitionLocalService.updateObjectDefinition(
				_objectDefinition5);

		_assertTextObjectFieldValueCopy(
			"textObjectFieldValue (Copy)",
			_defaultObjectEntryManager.copyObjectEntryByVersion(
				dtoConverterContext, objectEntry.getExternalReferenceCode(),
				_objectDefinition5, ObjectDefinitionConstants.SCOPE_COMPANY,
				1));

		_assertTextObjectFieldValueCopy(
			"textObjectFieldValue (Copy 1)",
			_defaultObjectEntryManager.copyObjectEntryByVersion(
				dtoConverterContext, objectEntry.getExternalReferenceCode(),
				_objectDefinition5, ObjectDefinitionConstants.SCOPE_COMPANY,
				1));
	}

	@Test
	public void testDeleteObjectEntry() throws Exception {
		ObjectDefinition objectDefinition1 = _addObjectDefinition(
			Collections.singletonList(
				new TextObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"textObjectFieldName"
				).build()));
		ObjectDefinition objectDefinition2 = _addObjectDefinition(
			Collections.singletonList(
				new TextObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"a" + RandomTestUtil.randomString()
				).build()));

		// Relationship type cascade

		ObjectRelationship objectRelationship =
			_objectRelationshipLocalService.addObjectRelationship(
				null, adminUser.getUserId(),
				objectDefinition1.getObjectDefinitionId(),
				objectDefinition2.getObjectDefinitionId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_CASCADE, null, false,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				"oneToManyRelationship", false,
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY, null);

		_addRelatedObjectEntries(
			objectDefinition1, objectDefinition2, "externalReferenceCode1",
			"externalReferenceCode2", objectRelationship);

		_user = _addUser();

		Role role = _addRoleUser(
			new String[] {
				ActionKeys.DELETE, ActionKeys.PERMISSIONS, ActionKeys.UPDATE,
				ActionKeys.VIEW
			},
			objectDefinition1, _user);

		ObjectRelationshipDeletionTypeException
			objectRelationshipDeletionTypeException = Assert.assertThrows(
				ObjectRelationshipDeletionTypeException.class,
				() -> _defaultObjectEntryManager.deleteObjectEntry(
					companyId, _simpleDTOConverterContext,
					"externalReferenceCode1", objectDefinition1, null));

		Assert.assertThat(
			objectRelationshipDeletionTypeException.getMessage(),
			CoreMatchers.containsString(
				StringBundler.concat(
					"User ", _user.getUserId(),
					" must have DELETE permission for ",
					objectDefinition2.getClassName())));

		// Relationship type disassociate

		objectRelationship =
			_objectRelationshipLocalService.updateObjectRelationship(
				objectRelationship.getExternalReferenceCode(),
				objectRelationship.getObjectRelationshipId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_DISASSOCIATE, null,
				false, objectRelationship.getLabelMap(), null);

		_defaultObjectEntryManager.deleteObjectEntry(
			companyId, _simpleDTOConverterContext, "externalReferenceCode1",
			objectDefinition1, null);

		Assert.assertThrows(
			NoSuchObjectEntryException.class,
			() -> _defaultObjectEntryManager.getObjectEntry(
				companyId, _simpleDTOConverterContext, "externalReferenceCode1",
				objectDefinition1, null));

		PrincipalThreadLocal.setName(adminUser.getUserId());
		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(adminUser));

		Assert.assertNotNull(
			_defaultObjectEntryManager.getObjectEntry(
				companyId, _simpleDTOConverterContext, "externalReferenceCode2",
				objectDefinition2, null));

		_addRelatedObjectEntries(
			objectDefinition1, objectDefinition2, "externalReferenceCode3",
			"externalReferenceCode4", objectRelationship);

		PrincipalThreadLocal.setName(_user.getUserId());
		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(_user));

		// Relationship type prevent

		objectRelationship =
			_objectRelationshipLocalService.updateObjectRelationship(
				objectRelationship.getExternalReferenceCode(),
				objectRelationship.getObjectRelationshipId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_PREVENT, null, false,
				objectRelationship.getLabelMap(), null);

		AssertUtils.assertFailure(
			RequiredObjectRelationshipException.class,
			StringBundler.concat(
				"Object relationship ",
				objectRelationship.getObjectRelationshipId(),
				" does not allow deletes"),
			() -> _defaultObjectEntryManager.deleteObjectEntry(
				companyId, _simpleDTOConverterContext, "externalReferenceCode3",
				objectDefinition1, null));

		_roleLocalService.deleteRole(role.getRoleId());

		_objectRelationshipLocalService.deleteObjectRelationship(
			objectRelationship.getObjectRelationshipId());

		objectDefinitionLocalService.deleteObjectDefinition(
			objectDefinition1.getObjectDefinitionId());
		objectDefinitionLocalService.deleteObjectDefinition(
			objectDefinition2.getObjectDefinitionId());
	}

	@Test
	public void testDeleteObjectEntryByVersion() throws Exception {

		// Company scope

		_enableObjectEntryVersioning();

		ObjectEntry objectEntry1 = _addObjectEntry(
			_objectDefinition1,
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null, 1);

		AssertUtils.assertFailure(
			RequiredObjectEntryVersionException.MustHaveOneVersion.class,
			"At least one version must remain",
			() -> _defaultObjectEntryManager.deleteObjectEntryByVersion(
				objectEntry1.getExternalReferenceCode(), _objectDefinition1,
				null, 1));

		_updateObjectEntryVersion(_objectDefinition1, objectEntry1, 2);

		Page<ObjectEntry> page =
			_defaultObjectEntryManager.getVersionedObjectEntries(
				dtoConverterContext, objectEntry1.getExternalReferenceCode(),
				_objectDefinition1, null, null, null);

		Collection<ObjectEntry> items = page.getItems();

		Assert.assertEquals(items.toString(), 2, items.size());

		AssertUtils.assertFailure(
			RequiredObjectEntryVersionException.MustNotDeleteLatestVersion.
				class,
			"The latest version cannot be deleted",
			() -> _defaultObjectEntryManager.deleteObjectEntryByVersion(
				objectEntry1.getExternalReferenceCode(), _objectDefinition1,
				null, 2));

		_defaultObjectEntryManager.deleteObjectEntryByVersion(
			objectEntry1.getExternalReferenceCode(), _objectDefinition1, null,
			1);

		page = _defaultObjectEntryManager.getVersionedObjectEntries(
			dtoConverterContext, objectEntry1.getExternalReferenceCode(),
			_objectDefinition1, null, null, null);

		items = page.getItems();

		Assert.assertEquals(items.toString(), 1, items.size());

		// Site scope

		ObjectEntry objectEntry2 = _addObjectEntry(
			_objectDefinition4,
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			_group.getGroupKey(), 1);

		AssertUtils.assertFailure(
			RequiredObjectEntryVersionException.MustHaveOneVersion.class,
			"At least one version must remain",
			() -> _defaultObjectEntryManager.deleteObjectEntryByVersion(
				objectEntry2.getExternalReferenceCode(), _objectDefinition4,
				_group.getGroupKey(), 1));

		_updateObjectEntryVersion(_objectDefinition4, objectEntry2, 2);

		page = _defaultObjectEntryManager.getVersionedObjectEntries(
			dtoConverterContext, objectEntry2.getExternalReferenceCode(),
			_objectDefinition4, _group.getGroupKey(), null, null);

		items = page.getItems();

		Assert.assertEquals(items.toString(), 2, items.size());

		AssertUtils.assertFailure(
			RequiredObjectEntryVersionException.MustNotDeleteLatestVersion.
				class,
			"The latest version cannot be deleted",
			() -> _defaultObjectEntryManager.deleteObjectEntryByVersion(
				objectEntry2.getExternalReferenceCode(), _objectDefinition4,
				_group.getGroupKey(), 2));

		_defaultObjectEntryManager.deleteObjectEntryByVersion(
			objectEntry2.getExternalReferenceCode(), _objectDefinition4,
			_group.getGroupKey(), 1);

		page = _defaultObjectEntryManager.getVersionedObjectEntries(
			dtoConverterContext, objectEntry2.getExternalReferenceCode(),
			_objectDefinition4, _group.getGroupKey(), null, null);

		items = page.getItems();

		Assert.assertEquals(items.toString(), 1, items.size());

		// Status in trash

		_assertFailureWithStatusInTrash(
			objectEntryExternalReferenceCode ->
				_defaultObjectEntryManager.deleteObjectEntryByVersion(
					objectEntryExternalReferenceCode, _objectDefinition4,
					_group.getGroupKey(), 2));
	}

	@Test
	public void testDeleteObjectEntryWithAccountEntryRestricted1()
		throws Exception {

		// Regular roles' company scope permissions should not be restricted by
		// account entry

		AccountEntry accountEntry1 = _addAccountEntry();

		ObjectEntry objectEntry1 = _addObjectEntry(accountEntry1);

		AccountEntry accountEntry2 = _addAccountEntry();

		ObjectEntry objectEntry2 = _addObjectEntry(accountEntry2);

		_user = _addUser();

		Role role = _addRoleUser(
			new String[] {ActionKeys.DELETE, ActionKeys.VIEW},
			_objectDefinition3, _user);

		_defaultObjectEntryManager.deleteObjectEntry(
			_objectDefinition3, objectEntry1.getId());

		_resourcePermissionLocalService.removeResourcePermission(
			companyId, _objectDefinition3.getClassName(),
			ResourceConstants.SCOPE_COMPANY, String.valueOf(companyId),
			role.getRoleId(), ActionKeys.DELETE);

		AssertUtils.assertFailure(
			Exception.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have DELETE permission for ",
				_objectDefinition3.getClassName(), StringPool.SPACE,
				objectEntry2.getId()),
			() -> _defaultObjectEntryManager.deleteObjectEntry(
				_objectDefinition3, objectEntry2.getId()));

		// Regular roles' individual permissions should not be restricted by
		// account entry

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(adminUser));

		PrincipalThreadLocal.setName(adminUser.getUserId());

		ObjectEntry objectEntry3 = _addObjectEntry(accountEntry1);

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(_user));

		PrincipalThreadLocal.setName(_user.getUserId());

		_resourcePermissionLocalService.setResourcePermissions(
			companyId, _objectDefinition3.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry3.getId()), role.getRoleId(),
			new String[] {ActionKeys.DELETE});

		_defaultObjectEntryManager.deleteObjectEntry(
			_objectDefinition3, objectEntry3.getId());

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(adminUser));

		PrincipalThreadLocal.setName(adminUser.getUserId());

		ObjectEntry objectEntry4 = _addObjectEntry(accountEntry1);

		// Account entry scope

		_user = _addUser();

		_accountEntryUserRelLocalService.addAccountEntryUserRel(
			accountEntry1.getAccountEntryId(), _user.getUserId());
		_accountEntryUserRelLocalService.addAccountEntryUserRel(
			accountEntry2.getAccountEntryId(), _user.getUserId());

		_addResourcePermission(ActionKeys.DELETE, _accountAdministratorRole);
		_addResourcePermission(ActionKeys.VIEW, _accountAdministratorRole);

		_userGroupRoleLocalService.addUserGroupRole(
			_user.getUserId(), accountEntry1.getAccountEntryGroupId(),
			_accountAdministratorRole.getRoleId());

		_addResourcePermission(ActionKeys.VIEW, _buyerRole);

		_userGroupRoleLocalService.addUserGroupRole(
			_user.getUserId(), accountEntry2.getAccountEntryGroupId(),
			_buyerRole.getRoleId());

		_defaultObjectEntryManager.deleteObjectEntry(
			_objectDefinition3, objectEntry4.getId());

		AssertUtils.assertFailure(
			Exception.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have DELETE permission for ",
				_objectDefinition3.getClassName(), StringPool.SPACE,
				objectEntry2.getId()),
			() -> _defaultObjectEntryManager.deleteObjectEntry(
				_objectDefinition3, objectEntry2.getId()));

		// Organization scope

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(adminUser));

		PrincipalThreadLocal.setName(adminUser.getUserId());

		ObjectEntry objectEntry5 = _addObjectEntry(accountEntry1);

		_user = _addUser();

		Organization organization1 = OrganizationTestUtil.addOrganization();

		_addResourcePermission(ActionKeys.VIEW, _accountManagerRole);

		_assignOrganizationRole(organization1, _accountManagerRole, _user);

		_addAccountEntryOrganizationRel(accountEntry1, organization1);

		Organization organization2 = OrganizationTestUtil.addOrganization();

		_addAccountEntryOrganizationRel(accountEntry2, organization2);

		_assertObjectEntriesSize1(1);

		AssertUtils.assertFailure(
			Exception.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have DELETE permission for ",
				_objectDefinition3.getClassName(), StringPool.SPACE,
				objectEntry5.getId()),
			() -> _defaultObjectEntryManager.deleteObjectEntry(
				_objectDefinition3, objectEntry5.getId()));

		_assertObjectEntriesSize1(1);

		_addResourcePermission(ActionKeys.DELETE, _accountManagerRole);

		_defaultObjectEntryManager.deleteObjectEntry(
			_objectDefinition3, objectEntry5.getId());

		_assertObjectEntriesSize1(0);

		_deleteAccountEntryOrganizationRel(accountEntry1, organization1);
		_deleteAccountEntryOrganizationRel(accountEntry2, organization2);

		// Suborganization scope

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(adminUser));

		PrincipalThreadLocal.setName(adminUser.getUserId());

		ObjectEntry objectEntry6 = _addObjectEntry(accountEntry1);

		_user = _addUser();

		_assignOrganizationRole(organization1, _accountManagerRole, _user);

		Organization suborganization1 = OrganizationTestUtil.addOrganization(
			organization1.getOrganizationId(), RandomTestUtil.randomString(),
			false);

		_addAccountEntryOrganizationRel(accountEntry1, suborganization1);

		Organization suborganization2 = OrganizationTestUtil.addOrganization(
			organization2.getOrganizationId(), RandomTestUtil.randomString(),
			false);

		_addAccountEntryOrganizationRel(accountEntry2, suborganization2);

		_assertObjectEntriesSize1(1);

		_removeResourcePermission(ActionKeys.DELETE, _accountManagerRole);

		AssertUtils.assertFailure(
			Exception.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have DELETE permission for ",
				_objectDefinition3.getClassName(), StringPool.SPACE,
				objectEntry6.getId()),
			() -> _defaultObjectEntryManager.deleteObjectEntry(
				_objectDefinition3, objectEntry6.getId()));

		_assertObjectEntriesSize1(1);

		_addResourcePermission(ActionKeys.DELETE, _accountManagerRole);

		_defaultObjectEntryManager.deleteObjectEntry(
			_objectDefinition3, objectEntry6.getId());

		_assertObjectEntriesSize1(0);
	}

	@Test
	public void testDeleteObjectEntryWithAccountEntryRestricted2()
		throws Exception {

		// Object definitions inherit account entry restricted from the root
		// object definition

		AccountEntry accountEntry1 = _addAccountEntry();

		Tree tree = _createObjectEntryTree(accountEntry1, StringPool.BLANK);

		_user = _addUser();

		_assignAccountEntryRole(accountEntry1, _buyerRole, _user);

		_testDeleteObjectEntryWithAccountEntryRestricted2(
			ActionKeys.DELETE, tree);

		// Users can delete object entries from accounts that they belong to

		_addResourcePermission(
			ActionKeys.DELETE, _rootObjectDefinition, _buyerRole);

		Node rootNode = tree.getRootNode();

		Iterator<Node> iterator = tree.iterator(
			TreeConstants.ITERATOR_TYPE_POST_ORDER);

		while (iterator.hasNext()) {
			Node node = iterator.next();

			Node parentNode = node.getParentNode();

			if (parentNode == null) {
				com.liferay.object.model.ObjectEntry rootObjectEntry =
					_objectEntryLocalService.getObjectEntry(
						rootNode.getPrimaryKey());

				_defaultObjectEntryManager.deleteObjectEntry(
					objectDefinitionLocalService.fetchObjectDefinition(
						rootObjectEntry.getObjectDefinitionId()),
					rootNode.getPrimaryKey());

				continue;
			}

			Edge edge = node.getEdge();

			_defaultObjectEntryManager.deleteRelatedObjectEntry(
				node.getPrimaryKey(),
				_objectRelationshipLocalService.getObjectRelationship(
					edge.getObjectRelationshipId()),
				parentNode.getPrimaryKey());
		}

		// Users cannot delete object entries from accounts that they do not
		// belong to

		tree = _createObjectEntryTree(accountEntry1, StringPool.BLANK);

		AccountEntry accountEntry2 = _addAccountEntry();

		_user = _addUser();

		_assignAccountEntryRole(accountEntry2, _accountManagerRole, _user);

		_addResourcePermission(
			ActionKeys.DELETE, _rootObjectDefinition, _accountManagerRole);

		_testDeleteObjectEntryWithAccountEntryRestricted2(
			ActionKeys.VIEW, tree);

		_addResourcePermission(
			ActionKeys.VIEW, _rootObjectDefinition, _accountManagerRole);

		_testDeleteObjectEntryWithAccountEntryRestricted2(
			ActionKeys.VIEW, tree);
	}

	@Test
	public void testDeleteObjectEntryWithAccountEntryRestricted3()
		throws Exception {

		// Account entry restricted with implicit role Organization User

		AccountEntry accountEntry = _addAccountEntry();

		ObjectEntry objectEntry = _addObjectEntry(accountEntry);

		Organization organization = _addUserOrganization();

		_addAccountEntryOrganizationRel(accountEntry, organization);

		Role organizationUserRole = _roleLocalService.getRole(
			companyId, RoleConstants.ORGANIZATION_USER);

		_addResourcePermission(
			ActionKeys.VIEW, _objectDefinition3, organizationUserRole);

		_addRoleUser(
			new String[] {ActionKeys.VIEW}, _accountEntryObjectDefinition,
			_user);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have DELETE permission for ",
				_objectDefinition3.getClassName(), StringPool.SPACE,
				objectEntry.getId()),
			() -> _defaultObjectEntryManager.deleteObjectEntry(
				_objectDefinition3, objectEntry.getId()));

		_addResourcePermission(
			ActionKeys.DELETE, _objectDefinition3, organizationUserRole);

		_defaultObjectEntryManager.deleteObjectEntry(
			_objectDefinition3, objectEntry.getId());
	}

	@FeatureFlag("LPD-72278")
	@Test
	public void testDeleteObjectEntryWithNonheadObjectEntries()
		throws Exception {

		_enableObjectEntryDraft(_objectDefinition6);

		ObjectEntry objectEntry = _addObjectEntry(
			_objectDefinition6,
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			String.valueOf(_depotEntry.getGroupId()), 1);

		com.liferay.object.model.ObjectEntry serviceBuilderDraftObjectEntry =
			_objectEntryLocalService.addDraftObjectEntry(
				TestPropsValues.getUserId(), objectEntry.getId(),
				RandomTestUtil.randomInt(), Collections.emptyMap(),
				ServiceContextTestUtil.getServiceContext());

		_defaultObjectEntryManager.deleteObjectEntry(
			_objectDefinition6,
			serviceBuilderDraftObjectEntry.getObjectEntryId());

		Assert.assertNull(
			_objectEntryLocalService.fetchObjectEntry(
				serviceBuilderDraftObjectEntry.getObjectEntryId()));

		com.liferay.object.model.ObjectEntry
			serviceBuilderLatestApprovedObjectEntry =
				_objectEntryLocalService.addLatestApprovedObjectEntry(
					null, _depotEntry.getGroupId(), TestPropsValues.getUserId(),
					objectEntry.getId(), _objectDefinition6,
					ObjectEntryFolderConstants.
						PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
					_objectDefinition6.getDefaultLanguageId(),
					RandomTestUtil.randomInt(), Collections.emptyMap());

		AssertUtils.assertFailure(
			NoSuchObjectEntryException.class, null,
			() -> _defaultObjectEntryManager.deleteObjectEntry(
				_objectDefinition6,
				serviceBuilderLatestApprovedObjectEntry.getObjectEntryId()));
	}

	@Test
	public void testDeleteObjectEntryWithRelatedObjectEntries()
		throws Exception {

		ObjectDefinition objectDefinition1 = _addObjectDefinition(
			ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectEntry objectEntry1 = _addObjectEntry(
			objectDefinition1, Collections.emptyMap());

		ObjectDefinition objectDefinition2 = _addObjectDefinition(
			ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectRelationship objectRelationship1 =
			ObjectRelationshipTestUtil.addObjectRelationship(
				ObjectRelationshipConstants.DELETION_TYPE_CASCADE,
				objectDefinition1, objectDefinition2,
				TestPropsValues.getUserId(),
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY);

		ObjectField objectField1 = objectFieldLocalService.getObjectField(
			objectRelationship1.getObjectFieldId2());

		ObjectEntry objectEntry2 = _addObjectEntry(
			objectDefinition2,
			HashMapBuilder.<String, Object>put(
				objectField1.getName(), objectEntry1.getId()
			).build());

		ObjectDefinition objectDefinition3 = _addObjectDefinition(
			ObjectDefinitionConstants.SCOPE_SITE);

		ObjectEntry objectEntry3 = _addObjectEntry(
			objectDefinition3,
			new ObjectEntry() {
				{
					properties = Collections.emptyMap();
					scopeId = _group.getGroupId();
				}
			},
			_group.getGroupKey());

		ObjectDefinition objectDefinition4 = _addObjectDefinition(
			ObjectDefinitionConstants.SCOPE_SITE);

		ObjectRelationship objectRelationship2 =
			ObjectRelationshipTestUtil.addObjectRelationship(
				ObjectRelationshipConstants.DELETION_TYPE_CASCADE,
				objectDefinition1, objectDefinition4,
				TestPropsValues.getUserId(),
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY);

		ObjectField objectField2 = objectFieldLocalService.getObjectField(
			objectRelationship2.getObjectFieldId2());

		ObjectRelationship objectRelationship3 =
			ObjectRelationshipTestUtil.addObjectRelationship(
				ObjectRelationshipConstants.DELETION_TYPE_CASCADE,
				objectDefinition3, objectDefinition4,
				TestPropsValues.getUserId(),
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY);

		ObjectField objectField3 = objectFieldLocalService.getObjectField(
			objectRelationship3.getObjectFieldId2());

		ObjectEntry objectEntry4 = _addObjectEntry(
			objectDefinition4,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						objectField2.getName(), objectEntry1.getId()
					).put(
						objectField3.getName(), objectEntry3.getId()
					).build();
					scopeId = _group.getGroupId();
				}
			},
			_group.getGroupKey());

		_defaultObjectEntryManager.deleteObjectEntry(
			companyId, _simpleDTOConverterContext,
			objectEntry1.getExternalReferenceCode(), objectDefinition1, null);

		Assert.assertNull(
			_objectEntryLocalService.fetchObjectEntry(objectEntry1.getId()));
		Assert.assertNull(
			_objectEntryLocalService.fetchObjectEntry(objectEntry2.getId()));
		Assert.assertNotNull(
			_objectEntryLocalService.fetchObjectEntry(objectEntry3.getId()));
		Assert.assertNull(
			_objectEntryLocalService.fetchObjectEntry(objectEntry4.getId()));
	}

	@Test
	public void testDeleteRelatedObjectEntry() throws Exception {
		_testDeleteRelatedObjectEntry(
			_companyObjectDefinitionAA, _companyObjectEntryA,
			_companyObjectEntryB, _companyObjectRelationshipA_AA,
			_companyObjectRelationshipB_AA,
			_companyObjectRelationshipA_AAObjectField2,
			_companyObjectRelationshipB_AAObjectField2,
			ObjectDefinitionConstants.SCOPE_COMPANY,
			(objectEntry1, objectEntry2, objectRelationship) ->
				_defaultObjectEntryManager.deleteRelatedObjectEntry(
					objectEntry2.getId(), objectRelationship,
					objectEntry1.getId()));
		_testDeleteRelatedObjectEntry(
			_companyObjectDefinitionAA, _companyObjectEntryA,
			_companyObjectEntryB, _companyObjectRelationshipA_AA,
			_companyObjectRelationshipB_AA,
			_companyObjectRelationshipA_AAObjectField2,
			_companyObjectRelationshipB_AAObjectField2,
			ObjectDefinitionConstants.SCOPE_COMPANY,
			(objectEntry1, objectEntry2, objectRelationship) ->
				_defaultObjectEntryManager.deleteRelatedObjectEntry(
					objectEntry2.getExternalReferenceCode(), objectRelationship,
					objectEntry1.getExternalReferenceCode(), null));
		_testDeleteRelatedObjectEntry(
			_siteObjectDefinitionAA, _siteObjectEntryA, _siteObjectEntryB,
			_siteObjectRelationshipA_AA, _siteObjectRelationshipB_AA,
			_siteObjectRelationshipA_AAObjectField2,
			_siteObjectRelationshipB_AAObjectField2, _group.getGroupKey(),
			(objectEntry1, objectEntry2, objectRelationship) ->
				_defaultObjectEntryManager.deleteRelatedObjectEntry(
					objectEntry2.getExternalReferenceCode(), objectRelationship,
					objectEntry1.getExternalReferenceCode(),
					_group.getGroupKey()));
	}

	@Test
	public void testExpireObjectEntry() throws Exception {
		_enableObjectEntryVersioning();

		ObjectEntry objectEntry = _updateObjectEntryVersion(
			_objectDefinition1,
			_addObjectEntry(
				_objectDefinition1,
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null, 1),
			2);

		objectEntry = _defaultObjectEntryManager.expireObjectEntry(
			dtoConverterContext, objectEntry.getExternalReferenceCode(),
			_objectDefinition1, StringPool.BLANK);

		Status status = objectEntry.getStatus();

		AssertUtils.assertEquals(
			WorkflowConstants.STATUS_EXPIRED, status.getCode());

		ObjectEntryVersion objectEntryVersion =
			_objectEntryVersionLocalService.getObjectEntryVersion(
				objectEntry.getId(), 1);

		AssertUtils.assertEquals(
			WorkflowConstants.STATUS_EXPIRED, objectEntryVersion.getStatus());

		objectEntryVersion =
			_objectEntryVersionLocalService.getObjectEntryVersion(
				objectEntry.getId(), 2);

		AssertUtils.assertEquals(
			WorkflowConstants.STATUS_EXPIRED, objectEntryVersion.getStatus());
	}

	@Test
	public void testExpireObjectEntryByVersion() throws Exception {

		// Company scope

		_enableObjectEntryVersioning();

		ObjectEntry objectEntry = _updateObjectEntryVersion(
			_objectDefinition1,
			_addObjectEntry(
				_objectDefinition1,
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null, 1),
			2);

		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_EXPIRED,
			_defaultObjectEntryManager.expireObjectEntryByVersion(
				dtoConverterContext, objectEntry.getExternalReferenceCode(),
				_objectDefinition1, null, 1));

		ObjectEntryVersion objectEntryVersion =
			_objectEntryVersionLocalService.getObjectEntryVersion(
				objectEntry.getId(), 2);

		AssertUtils.assertEquals(
			WorkflowConstants.STATUS_APPROVED, objectEntryVersion.getStatus());

		objectEntry = _defaultObjectEntryManager.getObjectEntry(
			_simpleDTOConverterContext, _objectDefinition1,
			objectEntry.getId());

		Status status = objectEntry.getStatus();

		AssertUtils.assertEquals(
			WorkflowConstants.STATUS_APPROVED, status.getCode());

		objectEntry = _updateObjectEntryVersion(
			_objectDefinition1,
			_addObjectEntry(
				_objectDefinition1,
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null, 1),
			2);

		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_EXPIRED,
			_defaultObjectEntryManager.expireObjectEntryByVersion(
				dtoConverterContext, objectEntry.getExternalReferenceCode(),
				_objectDefinition1, null, 2));

		objectEntryVersion =
			_objectEntryVersionLocalService.getObjectEntryVersion(
				objectEntry.getId(), 1);

		AssertUtils.assertEquals(
			WorkflowConstants.STATUS_APPROVED, objectEntryVersion.getStatus());

		objectEntry = _defaultObjectEntryManager.getObjectEntry(
			_simpleDTOConverterContext, _objectDefinition1,
			objectEntry.getId());

		status = objectEntry.getStatus();

		AssertUtils.assertEquals(
			WorkflowConstants.STATUS_EXPIRED, status.getCode());

		// Site scope

		objectEntry = _updateObjectEntryVersion(
			_objectDefinition4,
			_addObjectEntry(
				_objectDefinition4,
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				_group.getGroupKey(), 1),
			2);

		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_EXPIRED,
			_defaultObjectEntryManager.expireObjectEntryByVersion(
				dtoConverterContext, objectEntry.getExternalReferenceCode(),
				_objectDefinition4, _group.getGroupKey(), 1));

		objectEntryVersion =
			_objectEntryVersionLocalService.getObjectEntryVersion(
				objectEntry.getId(), 2);

		AssertUtils.assertEquals(
			WorkflowConstants.STATUS_APPROVED, objectEntryVersion.getStatus());

		objectEntry = _defaultObjectEntryManager.getObjectEntry(
			_objectDefinition4.getCompanyId(), _simpleDTOConverterContext,
			objectEntry.getExternalReferenceCode(), _objectDefinition4,
			_group.getGroupKey());

		status = objectEntry.getStatus();

		AssertUtils.assertEquals(
			WorkflowConstants.STATUS_APPROVED, status.getCode());

		objectEntry = _updateObjectEntryVersion(
			_objectDefinition4,
			_addObjectEntry(
				_objectDefinition4,
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				_group.getGroupKey(), 1),
			2);

		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_EXPIRED,
			_defaultObjectEntryManager.expireObjectEntryByVersion(
				dtoConverterContext, objectEntry.getExternalReferenceCode(),
				_objectDefinition4, _group.getGroupKey(), 2));

		objectEntryVersion =
			_objectEntryVersionLocalService.getObjectEntryVersion(
				objectEntry.getId(), 1);

		AssertUtils.assertEquals(
			WorkflowConstants.STATUS_APPROVED, objectEntryVersion.getStatus());

		objectEntry = _defaultObjectEntryManager.getObjectEntry(
			_objectDefinition4.getCompanyId(), _simpleDTOConverterContext,
			objectEntry.getExternalReferenceCode(), _objectDefinition4,
			_group.getGroupKey());

		status = objectEntry.getStatus();

		AssertUtils.assertEquals(
			WorkflowConstants.STATUS_EXPIRED, status.getCode());

		// Status in trash

		_assertFailureWithStatusInTrash(
			objectEntryExternalReferenceCode ->
				_defaultObjectEntryManager.expireObjectEntryByVersion(
					dtoConverterContext, objectEntryExternalReferenceCode,
					_objectDefinition4, _group.getGroupKey(), 1));
	}

	@Test
	public void testGetApprovedObjectEntries() throws Exception {
		_assertApprovedObjectEntries();

		ObjectEntry objectEntry1 = _addObjectEntry(
			_objectDefinition1, Collections.emptyMap());

		_assertApprovedObjectEntries(objectEntry1);

		ObjectEntry objectEntry2 = _addObjectEntry(
			_objectDefinition1, Collections.emptyMap());

		_assertApprovedObjectEntries(objectEntry1, objectEntry2);

		_defaultObjectEntryManager.expireObjectEntry(
			_createDTOConverterContext(),
			objectEntry1.getExternalReferenceCode(), _objectDefinition1,
			StringPool.BLANK);

		_assertApprovedObjectEntries(objectEntry2);

		_defaultObjectEntryManager.expireObjectEntry(
			_createDTOConverterContext(),
			objectEntry2.getExternalReferenceCode(), _objectDefinition1,
			StringPool.BLANK);

		_assertApprovedObjectEntries();

		_enableObjectEntryVersioning();

		ObjectEntry objectEntry3 = _updateObjectEntryVersion(
			_objectDefinition1,
			_addObjectEntry(
				_objectDefinition1,
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null, 1),
			2);

		_assertApprovedObjectEntries(objectEntry3);

		_defaultObjectEntryManager.expireObjectEntryByVersion(
			_createDTOConverterContext(),
			objectEntry3.getExternalReferenceCode(), _objectDefinition1, null,
			2);

		_assertApprovedObjectEntries(
			_getLatestApprovedObjectEntry(
				objectEntry3.getId(), _objectDefinition1));

		_defaultObjectEntryManager.expireObjectEntryByVersion(
			_createDTOConverterContext(),
			objectEntry3.getExternalReferenceCode(), _objectDefinition1, null,
			1);

		_assertApprovedObjectEntries();

		ObjectEntry objectEntry4 = _updateObjectEntryVersion(
			_objectDefinition1,
			_addObjectEntry(
				_objectDefinition1,
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null, 1),
			2);

		_defaultObjectEntryManager.expireObjectEntryByVersion(
			_createDTOConverterContext(),
			objectEntry4.getExternalReferenceCode(), _objectDefinition1, null,
			2);

		_user = _addUser();

		Role role = _addRoleUser(
			new String[] {ActionKeys.VIEW}, _objectDefinition1, _user);

		_assertApprovedObjectEntries(
			_getLatestApprovedObjectEntry(
				objectEntry4.getId(), _objectDefinition1));

		_resourcePermissionLocalService.removeResourcePermission(
			companyId, _objectDefinition1.getClassName(),
			ResourceConstants.SCOPE_COMPANY, String.valueOf(companyId),
			role.getRoleId(), ActionKeys.VIEW);

		_assertApprovedObjectEntries();

		_resourcePermissionLocalService.setResourcePermissions(
			companyId, _objectDefinition1.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry4.getId()), role.getRoleId(),
			new String[] {ActionKeys.VIEW});

		_assertApprovedObjectEntries(
			_getLatestApprovedObjectEntry(
				objectEntry4.getId(), _objectDefinition1));
	}

	@Test
	public void testGetApprovedObjectEntriesWithNestedFields()
		throws Exception {

		_enableObjectEntryVersioning();

		ObjectEntry objectEntry1 = _addObjectEntry(
			_objectDefinition1, Collections.emptyMap());

		ObjectDefinition objectDefinition2 =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				false, false, true,
				Collections.singletonList(
					new TextObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"a" + RandomTestUtil.randomString()
					).build()),
				ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectRelationship objectRelationship1 =
			ObjectRelationshipTestUtil.addObjectRelationship(
				_objectDefinition1, objectDefinition2,
				TestPropsValues.getUserId(),
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY);

		ObjectField objectField1 = objectFieldLocalService.getObjectField(
			objectRelationship1.getObjectFieldId2());

		ObjectEntry objectEntry2 = _updateObjectEntryVersion(
			objectDefinition2,
			_addObjectEntry(
				objectDefinition2,
				HashMapBuilder.<String, Object>put(
					objectField1.getName(), objectEntry1.getId()
				).build()),
			objectField1.getName(), objectEntry1.getId(), 2);

		_defaultObjectEntryManager.expireObjectEntryByVersion(
			_createDTOConverterContext(),
			objectEntry2.getExternalReferenceCode(), objectDefinition2, null,
			2);

		ObjectDefinition objectDefinition3 =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				false, false, true,
				Collections.singletonList(
					new TextObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"a" + RandomTestUtil.randomString()
					).build()),
				ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectRelationship objectRelationship2 =
			ObjectRelationshipTestUtil.addObjectRelationship(
				objectDefinition2, objectDefinition3,
				TestPropsValues.getUserId(),
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY);

		ObjectField objectField2 = objectFieldLocalService.getObjectField(
			objectRelationship2.getObjectFieldId2());

		ObjectEntry objectEntry3 = _updateObjectEntryVersion(
			objectDefinition3,
			_addObjectEntry(
				objectDefinition3,
				HashMapBuilder.<String, Object>put(
					objectField2.getName(), objectEntry2.getId()
				).build()),
			objectField2.getName(), objectEntry2.getId(), 2);

		_workflowDefinitionLinkLocalService.updateWorkflowDefinitionLink(
			TestPropsValues.getUserId(), TestPropsValues.getCompanyId(), 0,
			objectDefinition3.getClassName(), 0, 0, "Single Approver", 1);

		objectEntry3 = _updateObjectEntryVersion(
			objectDefinition3, objectEntry3, objectField2.getName(),
			objectEntry2.getId(), 2);

		NestedFieldsContext originalNestedFieldsContext =
			NestedFieldsContextThreadLocal.getNestedFieldsContext();

		NestedFieldsContextThreadLocal.setNestedFieldsContext(
			new NestedFieldsContext(
				3, null,
				Arrays.asList(
					objectRelationship1.getName(),
					objectRelationship2.getName()),
				null, null, null));

		Page<ObjectEntry> page =
			_defaultObjectEntryManager.getApprovedObjectEntries(
				companyId, _objectDefinition1, null, null, dtoConverterContext,
				null, null, null, null);

		List<ObjectEntry> approvedObjectEntries =
			(List<ObjectEntry>)page.getItems();

		ObjectEntry approvedObjectEntry = approvedObjectEntries.get(0);

		ObjectEntry[] nestedApprovedObjectEntries =
			(ObjectEntry[])approvedObjectEntry.getPropertyValue(
				objectRelationship1.getName());

		ObjectEntry nestedApprovedObjectEntry = nestedApprovedObjectEntries[0];

		assertEquals(
			_getLatestApprovedObjectEntry(
				objectEntry2.getId(), objectDefinition2),
			nestedApprovedObjectEntry);

		ObjectEntry[] nestedObjectEntries =
			(ObjectEntry[])nestedApprovedObjectEntry.getPropertyValue(
				objectRelationship2.getName());

		assertEquals(
			_getLatestApprovedObjectEntry(
				objectEntry3.getId(), objectDefinition3),
			nestedObjectEntries[0]);

		Assert.assertEquals(
			approvedObjectEntries.toString(), 1, approvedObjectEntries.size());

		NestedFieldsContextThreadLocal.setNestedFieldsContext(
			originalNestedFieldsContext);
	}

	@Test
	public void testGetApprovedObjectEntry() throws Exception {
		ObjectEntry objectEntry1 = _addObjectEntry(
			_objectDefinition1, Collections.emptyMap());

		assertEquals(
			objectEntry1,
			_defaultObjectEntryManager.getApprovedObjectEntry(
				companyId, dtoConverterContext,
				objectEntry1.getExternalReferenceCode(), _objectDefinition1,
				null));

		_defaultObjectEntryManager.expireObjectEntry(
			_createDTOConverterContext(),
			objectEntry1.getExternalReferenceCode(), _objectDefinition1,
			StringPool.BLANK);

		AssertUtils.assertFailure(
			NoSuchObjectEntryException.class, null,
			() -> _defaultObjectEntryManager.getApprovedObjectEntry(
				companyId, dtoConverterContext,
				objectEntry1.getExternalReferenceCode(), _objectDefinition1,
				null));

		_enableObjectEntryVersioning();

		ObjectEntry objectEntry2 = _updateObjectEntryVersion(
			_objectDefinition1,
			_addObjectEntry(
				_objectDefinition1,
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null, 1),
			2);

		assertEquals(
			objectEntry2,
			_defaultObjectEntryManager.getApprovedObjectEntry(
				companyId, dtoConverterContext,
				objectEntry2.getExternalReferenceCode(), _objectDefinition1,
				null));

		_defaultObjectEntryManager.expireObjectEntryByVersion(
			_createDTOConverterContext(),
			objectEntry2.getExternalReferenceCode(), _objectDefinition1, null,
			2);

		AssertUtils.assertFailure(
			NoSuchObjectEntryException.class, null,
			() -> _defaultObjectEntryManager.getApprovedObjectEntry(
				companyId, dtoConverterContext,
				objectEntry2.getExternalReferenceCode(), _objectDefinition1,
				null));

		_user = _addUser();

		Role role = _addRoleUser(
			new String[] {ActionKeys.VIEW}, _objectDefinition1, _user);

		Assert.assertNotNull(
			_getLatestApprovedObjectEntry(
				objectEntry2.getId(), _objectDefinition1));

		_resourcePermissionLocalService.removeResourcePermission(
			companyId, _objectDefinition1.getClassName(),
			ResourceConstants.SCOPE_COMPANY, String.valueOf(companyId),
			role.getRoleId(), ActionKeys.VIEW);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have VIEW permission for ",
				_objectDefinition1.getClassName(), StringPool.SPACE,
				objectEntry2.getId()),
			() -> _getLatestApprovedObjectEntry(
				objectEntry2.getId(), _objectDefinition1));

		_resourcePermissionLocalService.setResourcePermissions(
			companyId, _objectDefinition1.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry2.getId()), role.getRoleId(),
			new String[] {ActionKeys.VIEW});

		Assert.assertNotNull(
			_getLatestApprovedObjectEntry(
				objectEntry2.getId(), _objectDefinition1));
	}

	@Test
	public void testGetObjectEntries() throws Exception {
		testGetObjectEntries(Collections.emptyMap());

		String picklistObjectFieldValue1 = _addListTypeEntry();

		ObjectEntry parentObjectEntry1 =
			_defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, _objectDefinition1,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"richTextObjectFieldName",
							"<i>richTextObjectFieldNameValue</i>"
						).put(
							"textObjectFieldName", "Able"
						).put(
							"textObjectFieldNameExtension", "Baker"
						).build();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectEntry childObjectEntry1 =
			_defaultObjectEntryManager.addObjectEntry(
				dtoConverterContext, _objectDefinition2,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							_objectRelationshipFieldName,
							parentObjectEntry1.getId()
						).put(
							"attachmentObjectFieldName",
							_getAttachmentObjectFieldValue()
						).put(
							"localizedDateObjectFieldName", "2024-01-01"
						).put(
							"longIntegerObjectFieldName", 21394167160L
						).put(
							"picklistObjectFieldName", picklistObjectFieldValue1
						).put(
							"textObjectFieldName", "aaa"
						).putAll(
							_localizedObjectFieldI18nValues
						).build();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY);

		assertEquals(
			childObjectEntry1,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						_localizedMultiselectPicklistObjectFieldName,
						Arrays.asList(_listTypeEntryKey3, _listTypeEntryKey4)
					).put(
						_objectRelationshipFieldName, parentObjectEntry1.getId()
					).put(
						"attachmentObjectFieldName",
						_getFileEntryId(childObjectEntry1)
					).put(
						"localizedBooleanObjectFieldName", true
					).put(
						"localizedDateObjectFieldName", "2024-01-01"
					).put(
						"localizedDateTimeObjectFieldName",
						"2024-04-04T04:04:04.000"
					).put(
						"localizedDecimalObjectFieldName", 5.0
					).put(
						"localizedIntegerObjectFieldName", 50
					).put(
						"localizedLongIntegerObjectFieldName", 50L
					).put(
						"localizedLongTextObjectFieldName",
						"en_US localizedLongTextObjectFieldValue"
					).put(
						"localizedPicklistObjectFieldName", _listTypeEntryKey1
					).put(
						"localizedPrecisionDecimalObjectFieldName",
						new BigDecimal("0.18775433729")
					).put(
						"localizedRichTextObjectFieldName",
						"en_US <i>localizedRichTextObjectFieldValue</i>"
					).put(
						"localizedRichTextObjectFieldNameRawText",
						"en_US localizedRichTextObjectFieldValue"
					).put(
						"localizedTextObjectFieldName",
						"en_US localizedTextObjectFieldValue1"
					).put(
						"picklistObjectFieldName", picklistObjectFieldValue1
					).put(
						"textObjectFieldName", "aaa"
					).putAll(
						_localizedObjectFieldI18nValues
					).build();
				}
			});

		// Sleep for 1 second to ensure that child object entry 1 and child
		// object entry 2 are created 1 second apart

		Thread.sleep(1000);

		ObjectEntry parentObjectEntry2 =
			_defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, _objectDefinition1,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"textObjectFieldName", RandomTestUtil.randomString()
						).build();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY);

		String picklistObjectFieldValue2 = _addListTypeEntry();

		_localizedObjectFieldI18nValues = HashMapBuilder.<String, Object>put(
			_localizedMultiselectPicklistObjectFieldName + "_i18n",
			HashMapBuilder.put(
				"en_US", Arrays.asList(_listTypeEntryKey3)
			).put(
				"pt_BR", Arrays.asList(_listTypeEntryKey3, _listTypeEntryKey4)
			).build()
		).put(
			"localizedBooleanObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US", false
			).put(
				"pt_BR", true
			).build()
		).put(
			"localizedDateObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US", "2022-01-01"
			).put(
				"pt_BR", "2023-01-01"
			).build()
		).put(
			"localizedDateTimeObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US", "2022-02-02T02:02:02.000"
			).put(
				"pt_BR", "2023-03-03T03:03:03.000"
			).build()
		).put(
			"localizedDecimalObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US", 10.0
			).put(
				"pt_BR", 5.4
			).build()
		).put(
			"localizedIntegerObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US", 100
			).put(
				"pt_BR", 54
			).build()
		).put(
			"localizedLongIntegerObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US", 100L
			).put(
				"pt_BR", 54L
			).build()
		).put(
			"localizedPicklistObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US",
				HashMapBuilder.put(
					"key", _listTypeEntryKey2
				).build()
			).put(
				"pt_BR",
				HashMapBuilder.put(
					"key", _listTypeEntryKey1
				).build()
			).build()
		).put(
			"localizedPrecisionDecimalObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US", new BigDecimal("0.28775433729")
			).put(
				"pt_BR", new BigDecimal("0.33750624632")
			).build()
		).put(
			"localizedTextObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US", "en_US localizedTextObjectFieldValue2"
			).put(
				"pt_BR", "pt_BR localizedTextObjectFieldValue2"
			).build()
		).build();

		ObjectEntry childObjectEntry2 =
			_defaultObjectEntryManager.addObjectEntry(
				dtoConverterContext, _objectDefinition2,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							_objectRelationshipFieldName,
							parentObjectEntry2.getId()
						).put(
							"localizedLongTextObjectFieldName",
							"en_US localizedLongTextObjectFieldValue"
						).put(
							"longIntegerObjectFieldName", 200L
						).put(
							"picklistObjectFieldName", picklistObjectFieldValue2
						).put(
							"textObjectFieldName", "aab"
						).putAll(
							_localizedObjectFieldI18nValues
						).build();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY);

		assertEquals(
			childObjectEntry2,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						_objectRelationshipFieldName, parentObjectEntry2.getId()
					).put(
						"localizedLongTextObjectFieldName",
						"en_US localizedLongTextObjectFieldValue"
					).put(
						"localizedTextObjectFieldName",
						"en_US localizedTextObjectFieldValue2"
					).put(
						"picklistObjectFieldName", picklistObjectFieldValue2
					).put(
						"textObjectFieldName", "aab"
					).putAll(
						_localizedObjectFieldI18nValues
					).build();
				}
			});

		// And/or with parentheses

		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				StringBundler.concat(
					buildEqualsExpressionFilterString(
						"picklistObjectFieldName", picklistObjectFieldValue1),
					" and (",
					buildEqualsExpressionFilterString(
						"picklistObjectFieldName", picklistObjectFieldValue1),
					" or ",
					buildEqualsExpressionFilterString(
						"picklistObjectFieldName", picklistObjectFieldValue2),
					")")
			).build(),
			childObjectEntry1);

		// Contains expression

		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildContainsExpressionFilterString(
					_objectRelationshipERCObjectFieldName,
					parentObjectEntry1.getExternalReferenceCode())
			).build(),
			childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildContainsExpressionFilterString(
					_objectRelationshipERCObjectFieldName,
					parentObjectEntry2.getExternalReferenceCode())
			).build(),
			childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildContainsExpressionFilterString(
					"id", RandomTestUtil.randomString())
			).build());
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildContainsExpressionFilterString(
					"id", String.valueOf(childObjectEntry1.getId()))
			).build(),
			childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildContainsExpressionFilterString(
					"id", String.valueOf(childObjectEntry2.getId()))
			).build(),
			childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildContainsExpressionFilterString(
					"localizedLongTextObjectFieldName",
					RandomTestUtil.randomString())
			).build());
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildContainsExpressionFilterString(
					"localizedLongTextObjectFieldName", "en_US")
			).build(),
			childObjectEntry1, childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildContainsExpressionFilterString(
					"localizedLongTextObjectFieldName", "localizedLongText")
			).build(),
			childObjectEntry1, childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildContainsExpressionFilterString(
					"textObjectFieldName", RandomTestUtil.randomString())
			).build());
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildContainsExpressionFilterString(
					"textObjectFieldName", "Aab")
			).build(),
			childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildContainsExpressionFilterString(
					"textObjectFieldName", "aa")
			).build(),
			childObjectEntry1, childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildContainsExpressionFilterString("textObjectFieldName", "b")
			).build(),
			childObjectEntry2);

		// Equals expression

		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				buildEqualsExpressionFilterString(
					_objectRelationshipFieldName,
					String.valueOf(parentObjectEntry1.getId()))
			).build(),
			childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				buildEqualsExpressionFilterString(
					"longIntegerObjectFieldName", 21394167160L)
			).build(),
			childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				buildEqualsExpressionFilterString(
					"picklistObjectFieldName", picklistObjectFieldValue1)
			).put(
				"search", "aa"
			).build(),
			childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				buildEqualsExpressionFilterString(
					"picklistObjectFieldName", picklistObjectFieldValue2)
			).put(
				"search", "aa"
			).build(),
			childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				buildEqualsExpressionFilterString(
					_objectRelationshipERCObjectFieldName,
					parentObjectEntry1.getExternalReferenceCode())
			).build(),
			childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				buildEqualsExpressionFilterString(
					_objectRelationshipERCObjectFieldName,
					parentObjectEntry2.getExternalReferenceCode())
			).build(),
			childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				buildEqualsExpressionFilterString(
					"localizedBooleanObjectFieldName", true)
			).build(),
			childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				buildEqualsExpressionFilterString(
					"localizedDateObjectFieldName", _getTimestamp("2024-01-01"))
			).build(),
			childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				buildEqualsExpressionFilterString(
					"localizedDateTimeObjectFieldName",
					_getLocalDateTime("2024-04-04T04:04:04.000"))
			).build(),
			childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				buildEqualsExpressionFilterString(
					"localizedDecimalObjectFieldName", 5.0)
			).build(),
			childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				buildEqualsExpressionFilterString(
					"localizedIntegerObjectFieldName", 50)
			).build(),
			childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				buildEqualsExpressionFilterString(
					"localizedLongIntegerObjectFieldName", 50L)
			).build(),
			childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				buildEqualsExpressionFilterString(
					"localizedPicklistObjectFieldName", _listTypeEntryKey1)
			).build(),
			childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				buildEqualsExpressionFilterString(
					"localizedPrecisionDecimalObjectFieldName",
					new BigDecimal("0.18775433729"))
			).build(),
			childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				buildEqualsExpressionFilterString(
					"localizedTextObjectFieldName",
					"en_US localizedTextObjectFieldValue1")
			).build(),
			childObjectEntry1);

		// In expression

		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildInExpressionFilterString(
					"id", true, childObjectEntry1.getId())
			).build(),
			childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildInExpressionFilterString(
					"id", false, childObjectEntry1.getId())
			).build(),
			childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildInExpressionFilterString(
					"picklistObjectFieldName", true, picklistObjectFieldValue1)
			).build(),
			childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildInExpressionFilterString(
					"picklistObjectFieldName", false, picklistObjectFieldValue1)
			).build(),
			childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildInExpressionFilterString(
					_objectRelationshipERCObjectFieldName, true,
					parentObjectEntry1.getExternalReferenceCode())
			).build(),
			childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildInExpressionFilterString(
					_objectRelationshipERCObjectFieldName, false,
					parentObjectEntry1.getExternalReferenceCode())
			).build(),
			childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildInExpressionFilterString(
					_objectRelationshipFieldName.substring(
						_objectRelationshipFieldName.lastIndexOf("_") + 1),
					true, parentObjectEntry1.getId())
			).build(),
			childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildInExpressionFilterString(
					_objectRelationshipFieldName.substring(
						_objectRelationshipFieldName.lastIndexOf("_") + 1),
					false, parentObjectEntry1.getId())
			).build(),
			childObjectEntry2);

		// Lambda expression

		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				buildEqualsExpressionFilterString(
					"creatorId", adminUser.getUserId())
			).build(),
			childObjectEntry1, childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildLambdaExpressionFilterString(
					"status", true, WorkflowConstants.STATUS_APPROVED)
			).build(),
			childObjectEntry1, childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildLambdaExpressionFilterString(
					"status", false, WorkflowConstants.STATUS_APPROVED)
			).build());

		// Range expression

		String pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'";

		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				buildRangeExpression(
					childObjectEntry2.getDateCreated(), new Date(),
					"dateCreated", pattern)
			).build(),
			childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				buildRangeExpression(
					childObjectEntry2.getDateModified(), new Date(),
					"dateModified", pattern)
			).build(),
			childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				buildRangeExpression(
					childObjectEntry2.getDateModified(), new Date(),
					"dateModified", pattern)
			).build(),
			childObjectEntry2);

		testGetObjectEntries(
			HashMapBuilder.put(
				"search", "en_US"
			).build(),
			childObjectEntry1, childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"search", "pt_BR"
			).build());
		testGetObjectEntries(
			HashMapBuilder.put(
				"search", String.valueOf(childObjectEntry1.getId())
			).build(),
			childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"search", String.valueOf(childObjectEntry2.getId())
			).build(),
			childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"search", _listTypeEntryKey1
			).build(),
			childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"search", _listTypeEntryKey2
			).build(),
			childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"search", picklistObjectFieldValue1
			).build(),
			childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"search", picklistObjectFieldValue2
			).build(),
			childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"search", "aa"
			).build(),
			childObjectEntry1, childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"sort", "createDate:asc"
			).build(),
			childObjectEntry1, childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"sort", "createDate:desc"
			).build(),
			childObjectEntry2, childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"sort", "id:asc"
			).build(),
			childObjectEntry1, childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"sort", "id:desc"
			).build(),
			childObjectEntry2, childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"sort", "localizedBooleanObjectFieldName:asc"
			).build(),
			childObjectEntry2, childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"sort", "localizedBooleanObjectFieldName:desc"
			).build(),
			childObjectEntry1, childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"sort", "localizedDateObjectFieldName:asc"
			).build(),
			childObjectEntry2, childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"sort", "localizedDateObjectFieldName:desc"
			).build(),
			childObjectEntry1, childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"sort", "localizedDateTimeObjectFieldName:asc"
			).build(),
			childObjectEntry2, childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"sort", "localizedDateTimeObjectFieldName:desc"
			).build(),
			childObjectEntry1, childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"sort", "localizedDecimalObjectFieldName:asc"
			).build(),
			childObjectEntry1, childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"sort", "localizedDecimalObjectFieldName:desc"
			).build(),
			childObjectEntry2, childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"sort", "localizedIntegerObjectFieldName:asc"
			).build(),
			childObjectEntry1, childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"sort", "localizedIntegerObjectFieldName:desc"
			).build(),
			childObjectEntry2, childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"sort", "localizedLongIntegerObjectFieldName:asc"
			).build(),
			childObjectEntry1, childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"sort", "localizedLongIntegerObjectFieldName:desc"
			).build(),
			childObjectEntry2, childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"sort", "localizedPrecisionDecimalObjectFieldName:asc"
			).build(),
			childObjectEntry1, childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"sort", "localizedPrecisionDecimalObjectFieldName:desc"
			).build(),
			childObjectEntry2, childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"sort", "localizedTextObjectFieldName:asc"
			).build(),
			childObjectEntry1, childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"sort", "localizedTextObjectFieldName:desc"
			).build(),
			childObjectEntry2, childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"sort", "textObjectFieldName:asc"
			).build(),
			childObjectEntry1, childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"sort", "textObjectFieldName:desc"
			).build(),
			childObjectEntry2, childObjectEntry1);

		// Search

		testGetObjectEntries(
			HashMapBuilder.put(
				"search", String.valueOf(parentObjectEntry1.getId())
			).build(),
			childObjectEntry1);

		ObjectField objectField = objectFieldLocalService.fetchObjectField(
			_objectDefinition1.getObjectDefinitionId(), "textObjectFieldName");

		_objectDefinition1.setTitleObjectFieldId(
			objectField.getObjectFieldId());

		_objectDefinition1 =
			objectDefinitionLocalService.updateObjectDefinition(
				_objectDefinition1);

		testGetObjectEntries(
			HashMapBuilder.put(
				"search", "Able"
			).build(),
			childObjectEntry1);

		objectField = objectFieldLocalService.fetchObjectField(
			_objectDefinition1.getObjectDefinitionId(),
			"textObjectFieldNameExtension");

		_objectDefinition1.setTitleObjectFieldId(
			objectField.getObjectFieldId());

		_objectDefinition1 =
			objectDefinitionLocalService.updateObjectDefinition(
				_objectDefinition1);

		testGetObjectEntries(
			HashMapBuilder.put(
				"search", "Baker"
			).build(),
			childObjectEntry1);

		objectField = objectFieldLocalService.getObjectField(
			_objectDefinition1.getObjectDefinitionId(),
			"externalReferenceCode");

		_objectDefinition1.setTitleObjectFieldId(
			objectField.getObjectFieldId());

		_objectDefinition1 =
			objectDefinitionLocalService.updateObjectDefinition(
				_objectDefinition1);

		testGetObjectEntries(
			HashMapBuilder.put(
				"search", parentObjectEntry1.getExternalReferenceCode()
			).build(),
			childObjectEntry1);

		objectField = objectFieldLocalService.fetchObjectField(
			_objectDefinition2.getObjectDefinitionId(),
			"attachmentObjectFieldName");

		_objectDefinition2.setTitleObjectFieldId(
			objectField.getObjectFieldId());

		objectDefinitionLocalService.updateObjectDefinition(_objectDefinition2);

		long originalTitleObjectFieldId =
			_objectDefinition1.getTitleObjectFieldId();

		objectField = objectFieldLocalService.fetchObjectField(
			_objectDefinition1.getObjectDefinitionId(),
			"richTextObjectFieldName");

		_objectDefinition1.setTitleObjectFieldId(
			objectField.getObjectFieldId());

		_objectDefinition1 =
			objectDefinitionLocalService.updateObjectDefinition(
				_objectDefinition1);

		testGetObjectEntries(
			HashMapBuilder.put(
				"search", "richTextObjectFieldNameValue"
			).build(),
			childObjectEntry1);

		_objectDefinition1.setTitleObjectFieldId(originalTitleObjectFieldId);

		_objectDefinition1 =
			objectDefinitionLocalService.updateObjectDefinition(
				_objectDefinition1);

		com.liferay.portal.kernel.repository.model.FileEntry fileEntry =
			_dlAppLocalService.getFileEntry(_getFileEntryId(childObjectEntry1));

		testGetObjectEntries(
			HashMapBuilder.put(
				"search", fileEntry.getTitle()
			).build(),
			childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"search", StringUtil.toLowerCase(fileEntry.getTitle())
			).build(),
			childObjectEntry1);

		// "Starts with" expression

		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildStartsWithExpressionFilterString(
					_objectRelationshipERCObjectFieldName,
					parentObjectEntry1.getExternalReferenceCode())
			).build(),
			childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildStartsWithExpressionFilterString(
					_objectRelationshipERCObjectFieldName,
					parentObjectEntry2.getExternalReferenceCode())
			).build(),
			childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildStartsWithExpressionFilterString(
					"id", RandomTestUtil.randomString())
			).build());
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildStartsWithExpressionFilterString(
					"id", String.valueOf(childObjectEntry1.getId()))
			).build(),
			childObjectEntry1);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildStartsWithExpressionFilterString(
					"id", String.valueOf(childObjectEntry2.getId()))
			).build(),
			childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildStartsWithExpressionFilterString(
					"localizedLongTextObjectFieldName",
					RandomTestUtil.randomString())
			).build());
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildStartsWithExpressionFilterString(
					"localizedLongTextObjectFieldName", "en_US")
			).build(),
			childObjectEntry1, childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildStartsWithExpressionFilterString(
					"localizedLongTextObjectFieldName", "localizedLongText")
			).build());
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildStartsWithExpressionFilterString(
					"textObjectFieldName", RandomTestUtil.randomString())
			).build());
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildStartsWithExpressionFilterString(
					"textObjectFieldName", "aa")
			).build(),
			childObjectEntry1, childObjectEntry2);
		testGetObjectEntries(
			HashMapBuilder.put(
				"filter",
				_buildStartsWithExpressionFilterString(
					"textObjectFieldName", "b")
			).build());
	}

	@Test
	@TestInfo("LPD-93952")
	public void testGetObjectEntriesFilterByEmptyRelationshipExternalReferenceCode()
		throws Exception {

		ObjectEntry parentObjectEntry =
			_defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, _objectDefinition1,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"textObjectFieldName", RandomTestUtil.randomString()
						).build();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectEntry linkedObjectEntry =
			_defaultObjectEntryManager.addObjectEntry(
				dtoConverterContext, _objectDefinition2,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							_objectRelationshipFieldName,
							parentObjectEntry.getId()
						).put(
							"textObjectFieldName", RandomTestUtil.randomString()
						).build();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectEntry unlinkedObjectEntry =
			_defaultObjectEntryManager.addObjectEntry(
				dtoConverterContext, _objectDefinition2,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"textObjectFieldName", RandomTestUtil.randomString()
						).build();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY);

		_testGetObjectEntriesFilterByEmptyRelationshipExternalReferenceCode(
			buildEqualsExpressionFilterString(
				_objectRelationshipERCObjectFieldName, StringPool.BLANK),
			unlinkedObjectEntry.getId());

		_testGetObjectEntriesFilterByEmptyRelationshipExternalReferenceCode(
			buildEqualsExpressionFilterString(
				_objectRelationshipERCObjectFieldName,
				parentObjectEntry.getExternalReferenceCode()),
			linkedObjectEntry.getId());
	}

	@Test
	@TestInfo("LPD-115089")
	public void testGetObjectEntriesFilterBySystemObjectRelationshipExternalReferenceCode()
		throws Exception {

		ObjectDefinition objectDefinition = _addObjectDefinition();

		ObjectRelationship objectRelationship =
			_objectRelationshipLocalService.addObjectRelationship(
				null, adminUser.getUserId(),
				_accountEntryObjectDefinition.getObjectDefinitionId(),
				objectDefinition.getObjectDefinitionId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_CASCADE, null, false,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				"a" + RandomTestUtil.randomString(), false,
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY, null);

		ObjectField objectField = _objectFieldLocalService.getObjectField(
			objectRelationship.getObjectFieldId2());

		AccountEntry accountEntry = _addAccountEntry();

		ObjectEntry objectEntry = _addObjectEntry(
			objectDefinition,
			HashMapBuilder.<String, Object>put(
				objectField.getName(), accountEntry.getAccountEntryId()
			).build());

		_addObjectEntry(objectDefinition, Collections.emptyMap());

		String objectRelationshipERCObjectFieldName =
			_getObjectRelationshipERCObjectFieldName(objectField);

		_testGetObjectEntriesFilterBySystemObjectRelationshipExternalReferenceCode(
			buildEqualsExpressionFilterString(
				objectRelationshipERCObjectFieldName,
				RandomTestUtil.randomString()),
			objectDefinition);
		_testGetObjectEntriesFilterBySystemObjectRelationshipExternalReferenceCode(
			buildEqualsExpressionFilterString(
				objectRelationshipERCObjectFieldName,
				String.valueOf(accountEntry.getAccountEntryId())),
			objectDefinition);
		_testGetObjectEntriesFilterBySystemObjectRelationshipExternalReferenceCode(
			buildEqualsExpressionFilterString(
				objectRelationshipERCObjectFieldName,
				accountEntry.getExternalReferenceCode()),
			objectDefinition, objectEntry.getId());
	}

	@Test
	public void testGetObjectEntriesWithAccountEntryRestricted1()
		throws Exception {

		// Regular roles permissions should not be restricted by account entry

		AccountEntry accountEntry1 = _addAccountEntry();

		ObjectEntry objectEntry1 = _addObjectEntry(accountEntry1);

		AccountEntry accountEntry2 = _addAccountEntry();

		_addObjectEntry(accountEntry2);

		_user = _addUser();

		_assertObjectEntriesSize1(0);

		Role role = _addRoleUser(
			new String[] {ActionKeys.VIEW}, _objectDefinition3, _user);

		_assertObjectEntriesSize1(2);

		_resourcePermissionLocalService.removeResourcePermission(
			companyId, _objectDefinition3.getClassName(),
			ResourceConstants.SCOPE_COMPANY, String.valueOf(companyId),
			role.getRoleId(), ActionKeys.VIEW);

		// Regular roles' individual permissions should not be restricted by
		// account entry

		_resourcePermissionLocalService.setResourcePermissions(
			companyId, _objectDefinition3.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry1.getId()), role.getRoleId(),
			new String[] {ActionKeys.VIEW});

		_assertObjectEntriesSize1(1);

		_userLocalService.deleteRoleUser(role.getRoleId(), _user);

		_assertObjectEntriesSize1(0);

		// User should be able to view object entries for account entry 1
		// because he is a member of account entry 1

		Assert.assertTrue(
			AccountRoleConstants.isSharedRole(_accountAdministratorRole));

		AccountEntryUserRel accountEntryUserRel =
			_accountEntryUserRelLocalService.addAccountEntryUserRel(
				accountEntry1.getAccountEntryId(), _user.getUserId());

		_assertObjectEntriesSize1(1);

		_accountEntryUserRelLocalService.deleteAccountEntryUserRel(
			accountEntryUserRel);

		_assertObjectEntriesSize1(0);

		// User should be able to view object entries for account entry 1 and
		// account entry 2 because he is a member of an organization that
		// contains account entry 1 and account entry 2.

		Organization organization1 = OrganizationTestUtil.addOrganization();

		_addAccountEntryOrganizationRel(accountEntry1, organization1);
		_addAccountEntryOrganizationRel(accountEntry2, organization1);

		_user = _addUser();

		_organizationLocalService.addUserOrganization(
			_user.getUserId(), organization1.getOrganizationId());

		_assertObjectEntriesSize1(2);

		_deleteAccountEntryOrganizationRel(accountEntry2, organization1);

		_assertObjectEntriesSize1(1);

		_organizationLocalService.deleteUserOrganization(
			_user.getUserId(), organization1.getOrganizationId());

		_assertObjectEntriesSize1(0);

		_deleteAccountEntryOrganizationRel(accountEntry1, organization1);

		// Check suborganizations

		Organization suborganization1 = OrganizationTestUtil.addOrganization(
			organization1.getOrganizationId(), RandomTestUtil.randomString(),
			false);

		_addAccountEntryOrganizationRel(accountEntry1, suborganization1);

		Organization organization2 = OrganizationTestUtil.addOrganization();

		Organization suborganization2 = OrganizationTestUtil.addOrganization(
			organization2.getOrganizationId(), RandomTestUtil.randomString(),
			false);

		_addAccountEntryOrganizationRel(accountEntry2, suborganization2);

		_user = _addUser();

		_organizationLocalService.addUserOrganization(
			_user.getUserId(), organization1.getOrganizationId());

		_assertObjectEntriesSize1(1);

		_organizationLocalService.addUserOrganization(
			_user.getUserId(), suborganization2.getOrganizationId());

		_assertObjectEntriesSize1(2);

		_organizationLocalService.deleteUserOrganization(
			_user.getUserId(), suborganization2.getOrganizationId());

		_assertObjectEntriesSize1(1);

		_organizationLocalService.deleteUserOrganization(
			_user.getUserId(), organization1.getOrganizationId());

		_assertObjectEntriesSize1(0);
	}

	@Test
	public void testGetObjectEntriesWithAccountEntryRestricted2()
		throws Exception {

		// Object definitions inherit account entry restricted from the root
		// object definition

		AccountEntry accountEntry1 = _addAccountEntry();

		Tree objectEntryTree1 = _createObjectEntryTree(accountEntry1, "1");

		AccountEntry accountEntry2 = _addAccountEntry();

		Tree objectEntryTree2 = _createObjectEntryTree(accountEntry2, "2");

		_user = _addUser();

		_testGetObjectEntriesWithAccountEntryRestricted2(
			objectEntryTree1, 0, 0);
		_testGetObjectEntriesWithAccountEntryRestricted2(
			objectEntryTree2, 0, 0);

		_assignAccountEntryRole(accountEntry1, _buyerRole, _user);

		_testGetObjectEntriesWithAccountEntryRestricted2(
			objectEntryTree1, 1, 1);
		_testGetObjectEntriesWithAccountEntryRestricted2(
			objectEntryTree2, 1, 0);

		_assignAccountEntryRole(accountEntry2, _buyerRole, _user);

		_testGetObjectEntriesWithAccountEntryRestricted2(
			objectEntryTree1, 2, 1);
		_testGetObjectEntriesWithAccountEntryRestricted2(
			objectEntryTree2, 2, 1);
	}

	@Test
	public void testGetObjectEntriesWithAccountEntryRestricted3()
		throws Exception {

		// Regular roles permissions should not be restricted by account entry

		AccountEntry accountEntry1 = _addAccountEntry();

		ObjectEntry objectEntry1 = _addObjectEntry(accountEntry1);

		AccountEntry accountEntry2 = _addAccountEntry();

		_addObjectEntry(accountEntry2);

		_user = _addUser();

		_assertObjectEntriesSize2(0);

		Role role = _addRoleUser(
			new String[] {ActionKeys.VIEW}, _objectDefinition3, _user);

		_assertObjectEntriesSize2(2);

		_resourcePermissionLocalService.removeResourcePermission(
			companyId, _objectDefinition3.getClassName(),
			ResourceConstants.SCOPE_COMPANY, String.valueOf(companyId),
			role.getRoleId(), ActionKeys.VIEW);

		// Regular roles' individual permissions should not be restricted by
		// account entry

		_resourcePermissionLocalService.setResourcePermissions(
			companyId, _objectDefinition3.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry1.getId()), role.getRoleId(),
			new String[] {ActionKeys.VIEW});

		_assertObjectEntriesSize2(1);

		_userLocalService.deleteRoleUser(role.getRoleId(), _user);

		_assertObjectEntriesSize2(0);

		// User should be able to view object entries for account entry 1
		// because he is a member of account entry 1

		Assert.assertTrue(
			AccountRoleConstants.isSharedRole(_accountAdministratorRole));

		AccountEntryUserRel accountEntryUserRel =
			_accountEntryUserRelLocalService.addAccountEntryUserRel(
				accountEntry1.getAccountEntryId(), _user.getUserId());

		_assertObjectEntriesSize2(1);

		_accountEntryUserRelLocalService.deleteAccountEntryUserRel(
			accountEntryUserRel);

		_assertObjectEntriesSize2(0);

		// User should be able to view object entries for account entry 1 and
		// account entry 2 because he is a member of an organization that
		// contains account entry 1 and account entry 2.

		Organization organization1 = OrganizationTestUtil.addOrganization();

		_user = _addUser();

		_organizationLocalService.addUserOrganization(
			_user.getUserId(), organization1.getOrganizationId());

		_addAccountEntryOrganizationRel(accountEntry1, organization1);
		_addAccountEntryOrganizationRel(accountEntry2, organization1);

		_assertObjectEntriesSize2(2);

		_deleteAccountEntryOrganizationRel(accountEntry2, organization1);

		_assertObjectEntriesSize2(1);

		_organizationLocalService.deleteUserOrganization(
			_user.getUserId(), organization1.getOrganizationId());

		_assertObjectEntriesSize2(0);

		_deleteAccountEntryOrganizationRel(accountEntry1, organization1);

		// Check suborganizations

		Organization suborganization1 = OrganizationTestUtil.addOrganization(
			organization1.getOrganizationId(), RandomTestUtil.randomString(),
			false);

		_addAccountEntryOrganizationRel(accountEntry1, suborganization1);

		Organization organization2 = OrganizationTestUtil.addOrganization();

		Organization suborganization2 = OrganizationTestUtil.addOrganization(
			organization2.getOrganizationId(), RandomTestUtil.randomString(),
			false);

		_addAccountEntryOrganizationRel(accountEntry2, suborganization2);

		_user = _addUser();

		_organizationLocalService.addUserOrganization(
			_user.getUserId(), organization1.getOrganizationId());

		_assertObjectEntriesSize2(1);

		_organizationLocalService.addUserOrganization(
			_user.getUserId(), suborganization2.getOrganizationId());

		_assertObjectEntriesSize2(2);

		_organizationLocalService.deleteUserOrganization(
			_user.getUserId(), suborganization2.getOrganizationId());

		_assertObjectEntriesSize2(1);

		_organizationLocalService.deleteUserOrganization(
			_user.getUserId(), organization1.getOrganizationId());

		_assertObjectEntriesSize2(0);
	}

	@Test
	public void testGetObjectEntriesWithAggregationFacets() throws Exception {
		String textObjectFieldValue = RandomTestUtil.randomString();

		ObjectEntry parentObjectEntry1 = _addObjectEntry(
			_objectDefinition1,
			HashMapBuilder.<String, Object>put(
				"textObjectFieldName", textObjectFieldValue
			).build());
		ObjectEntry parentObjectEntry2 = _addObjectEntry(
			_objectDefinition1,
			HashMapBuilder.<String, Object>put(
				"textObjectFieldName", textObjectFieldValue
			).build());

		_user = _addUser();

		_addRoleUser(new String[] {ActionKeys.VIEW}, _objectDefinition1, _user);

		Page<ObjectEntry> page = _getPage(
			Collections.singletonMap("textObjectFieldName", StringPool.BLANK),
			_objectDefinition1, null);

		List<Facet> expectedFacets = List.of(
			new Facet(
				"textObjectFieldName",
				List.of(new Facet.FacetValue(2, textObjectFieldValue))));

		assertFacets(page.getFacets(), expectedFacets);

		page = _getPage(
			Collections.singletonMap("textObjectFieldName", StringPool.BLANK),
			_objectDefinition1, Pagination.of(2, 1));

		assertFacets(page.getFacets(), expectedFacets);

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(adminUser));

		PrincipalThreadLocal.setName(adminUser.getUserId());

		_addObjectEntry(
			_objectDefinition2,
			HashMapBuilder.<String, Object>put(
				_objectRelationshipFieldName, parentObjectEntry1.getId()
			).build());
		_addObjectEntry(
			_objectDefinition2,
			HashMapBuilder.<String, Object>put(
				_objectRelationshipFieldName, parentObjectEntry2.getId()
			).build());

		ObjectEntry childObjectEntry = _addObjectEntry(
			_objectDefinition2,
			HashMapBuilder.<String, Object>put(
				_objectRelationshipFieldName, parentObjectEntry2.getId()
			).build());

		_addRoleUser(new String[] {ActionKeys.VIEW}, _objectDefinition2, _user);

		page = _getPage(
			Collections.singletonMap(
				_objectRelationshipFieldName, StringPool.BLANK),
			_objectDefinition2, null);

		expectedFacets = List.of(
			new Facet(
				_objectRelationshipFieldName,
				List.of(
					new Facet.FacetValue(
						1, String.valueOf(parentObjectEntry1.getId())),
					new Facet.FacetValue(
						2, String.valueOf(parentObjectEntry2.getId())))));

		assertFacets(page.getFacets(), expectedFacets);

		page = _getPage(
			Collections.singletonMap(
				_objectRelationshipFieldName, StringPool.BLANK),
			_objectDefinition2, Pagination.of(2, 1));

		assertFacets(page.getFacets(), expectedFacets);

		_defaultObjectEntryManager.updateObjectEntry(
			_simpleDTOConverterContext, _objectDefinition2,
			childObjectEntry.getId(),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						_objectRelationshipFieldName, parentObjectEntry1.getId()
					).build();
				}
			});

		page = _getPage(
			Collections.singletonMap(
				_objectRelationshipFieldName, StringPool.BLANK),
			_objectDefinition2, null);

		assertFacets(
			page.getFacets(),
			List.of(
				new Facet(
					_objectRelationshipFieldName,
					List.of(
						new Facet.FacetValue(
							2, String.valueOf(parentObjectEntry1.getId())),
						new Facet.FacetValue(
							1, String.valueOf(parentObjectEntry2.getId()))))));

		_defaultObjectEntryManager.deleteObjectEntry(
			_objectDefinition2, childObjectEntry.getId());

		page = _getPage(
			Collections.singletonMap(
				_objectRelationshipFieldName, StringPool.BLANK),
			_objectDefinition2, null);

		assertFacets(
			page.getFacets(),
			List.of(
				new Facet(
					_objectRelationshipFieldName,
					List.of(
						new Facet.FacetValue(
							1, String.valueOf(parentObjectEntry1.getId())),
						new Facet.FacetValue(
							1, String.valueOf(parentObjectEntry2.getId()))))));
	}

	@FeatureFlag("LPD-72278")
	@Test
	public void testGetObjectEntriesWithNonheadObjectEntries()
		throws Exception {

		_objectDefinition1 = _enableObjectEntryVersioning();

		_enableObjectEntryDraft(_objectDefinition1);

		ObjectEntry objectEntry1 = _addObjectEntry(
			_objectDefinition1, WorkflowConstants.STATUS_APPROVED);

		_objectEntryLocalService.addDraftObjectEntry(
			TestPropsValues.getUserId(), objectEntry1.getId(),
			RandomTestUtil.randomInt(), Collections.emptyMap(),
			ServiceContextTestUtil.getServiceContext());

		ObjectEntry objectEntry2 = _addObjectEntry(
			_objectDefinition1, WorkflowConstants.STATUS_APPROVED);

		_objectEntryLocalService.addLatestApprovedObjectEntry(
			null, 0, TestPropsValues.getUserId(), objectEntry2.getId(),
			_objectDefinition1,
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			_objectDefinition1.getDefaultLanguageId(),
			RandomTestUtil.randomInt(), Collections.emptyMap());

		assertEquals(
			_defaultObjectEntryManager.getObjectEntries(
				companyId, _objectDefinition1, null, null, dtoConverterContext,
				(String)null, null, null, null),
			Page.of(ListUtil.fromArray(objectEntry1, objectEntry2), null, 2));
	}

	@Test
	public void testGetObjectEntriesWithPreferredLocale() throws Exception {
		_objectEntryManager.addObjectEntry(
			dtoConverterContext, _objectDefinition2,
			new ObjectEntry() {
				{
					properties = new HashMap<>(_localizedObjectFieldI18nValues);
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		_testGetObjectEntriesWithPreferredLocale(
			LocaleUtil.BRAZIL, _objectDefinition2, "pt_BR", 1);
		_testGetObjectEntriesWithPreferredLocale(
			LocaleUtil.US, _objectDefinition2, "pt_BR", 0);
	}

	@Test
	public void testGetObjectEntriesWithRelatedObjectEntries()
		throws Exception {

		Group group1 = GroupTestUtil.addGroup();

		ObjectDefinition objectDefinition1 = _addObjectDefinition(
			ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectEntry objectEntry1 = _addObjectEntry(
			objectDefinition1,
			HashMapBuilder.<String, Object>put(
				"textObjectFieldName", RandomTestUtil.randomString()
			).build());

		ObjectDefinition objectDefinition2 = _addObjectDefinition(
			ObjectDefinitionConstants.SCOPE_SITE);

		ObjectEntry objectEntry2 = _addObjectEntry(
			objectDefinition2,
			new ObjectEntry() {
				{
					properties = Collections.emptyMap();
					scopeId = group1.getGroupId();
				}
			},
			group1.getGroupKey());

		ObjectDefinition objectDefinition3 = _addObjectDefinition(
			ObjectDefinitionConstants.SCOPE_SITE);

		ObjectRelationship objectRelationship1 =
			ObjectRelationshipTestUtil.addObjectRelationship(
				objectDefinition1, objectDefinition3,
				TestPropsValues.getUserId(),
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY);

		ObjectField objectField1 = objectFieldLocalService.getObjectField(
			objectRelationship1.getObjectFieldId2());

		ObjectRelationship objectRelationship2 =
			ObjectRelationshipTestUtil.addObjectRelationship(
				objectDefinition2, objectDefinition3,
				TestPropsValues.getUserId(),
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY);

		ObjectField objectField2 = objectFieldLocalService.getObjectField(
			objectRelationship2.getObjectFieldId2());

		ObjectEntry objectEntry3 = _addObjectEntry(
			objectDefinition3,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						objectField1.getName(), objectEntry1.getId()
					).put(
						objectField2.getName(), objectEntry2.getId()
					).put(
						"textObjectFieldName", RandomTestUtil.randomString()
					).build();
					scopeId = group1.getGroupId();
				}
			},
			group1.getGroupKey());

		Group group2 = GroupTestUtil.addGroup();

		ObjectEntry objectEntry4 = _addObjectEntry(
			objectDefinition2,
			new ObjectEntry() {
				{
					properties = Collections.emptyMap();
					scopeId = group2.getGroupId();
				}
			},
			group2.getGroupKey());

		ObjectEntry objectEntry5 = _addObjectEntry(
			objectDefinition3,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						objectField1.getName(), objectEntry1.getId()
					).put(
						objectField2.getName(), objectEntry4.getId()
					).put(
						"textObjectFieldName", RandomTestUtil.randomString()
					).build();
					scopeId = group2.getGroupId();
				}
			},
			group2.getGroupKey());

		Page<ObjectEntry> page = _objectEntryManager.getObjectEntries(
			TestPropsValues.getCompanyId(), objectDefinition3,
			group1.getGroupKey(), null, _createDTOConverterContext(),
			(String)null, null, null, null);

		assertEquals(
			(List<ObjectEntry>)page.getItems(),
			List.of(
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							_getObjectRelationshipERCObjectFieldName(
								objectField1),
							objectEntry1.getExternalReferenceCode()
						).put(
							_getObjectRelationshipERCObjectFieldName(
								objectField2),
							objectEntry2.getExternalReferenceCode()
						).putAll(
							objectEntry3.getProperties()
						).build();
					}
				}));

		page = _objectEntryManager.getObjectEntries(
			TestPropsValues.getCompanyId(), objectDefinition3,
			group2.getGroupKey(), null, _createDTOConverterContext(),
			(String)null, null, null, null);

		assertEquals(
			(List<ObjectEntry>)page.getItems(),
			List.of(
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							_getObjectRelationshipERCObjectFieldName(
								objectField1),
							objectEntry1.getExternalReferenceCode()
						).put(
							_getObjectRelationshipERCObjectFieldName(
								objectField2),
							objectEntry4.getExternalReferenceCode()
						).putAll(
							objectEntry5.getProperties()
						).build();
					}
				}));
	}

	@Test
	public void testGetObjectEntriesWithScopeDepot() throws Exception {
		ObjectDefinition objectDefinition = _addObjectDefinition(
			Collections.singletonList(
				new TextObjectFieldBuilder(
				).labelMap(
					RandomTestUtil.randomLocaleStringMap()
				).name(
					"textObjectFieldName"
				).build()),
			ObjectDefinitionConstants.SCOPE_DEPOT);

		DepotEntry depotEntry1 = _addDepotEntry();
		DepotEntry depotEntry2 = _addDepotEntry();

		_objectDefinitionSettingLocalService.addObjectDefinitionSetting(
			TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			ObjectDefinitionSettingConstants.NAME_ACCEPTED_GROUP_IDS,
			StringUtil.merge(
				Arrays.asList(
					depotEntry1.getGroupId(), depotEntry2.getGroupId())));

		ObjectEntry objectEntry1 = _addObjectEntry(
			objectDefinition,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"textObjectFieldName", RandomTestUtil.randomString()
					).build();
				}
			},
			String.valueOf(depotEntry1.getGroupId()));
		ObjectEntry objectEntry2 = _addObjectEntry(
			objectDefinition,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"textObjectFieldName", RandomTestUtil.randomString()
					).build();
				}
			},
			String.valueOf(depotEntry2.getGroupId()));

		assertEquals(
			_getObjectEntries(
				objectDefinition, String.valueOf(depotEntry1.getGroupId())),
			Collections.singletonList(objectEntry1));
		assertEquals(
			_getObjectEntries(
				objectDefinition, String.valueOf(depotEntry2.getGroupId())),
			Collections.singletonList(objectEntry2));

		Group group = GroupTestUtil.addGroup();

		_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
			depotEntry1.getDepotEntryId(), group.getGroupId());

		assertEquals(
			_getObjectEntries(objectDefinition, group.getGroupKey()),
			Collections.singletonList(objectEntry1));

		AssertUtils.assertFailure(
			NoSuchGroupException.class, null,
			() -> {
				Group invalidGroup = GroupTestUtil.addGroup();

				_getObjectEntries(objectDefinition, invalidGroup.getGroupKey());
			});
	}

	@Test
	public void testGetObjectEntry() throws Exception {

		// Company scope

		ObjectEntry objectEntry = _addObjectEntry(
			_objectDefinition1, WorkflowConstants.STATUS_APPROVED);

		_assertObjectEntry(
			objectEntry,
			_defaultObjectEntryManager.getObjectEntry(
				dtoConverterContext, _objectDefinition1,
				_objectEntryLocalService.getObjectEntry(objectEntry.getId())));

		// Site scope

		ObjectEntry siteObjectEntry = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, _objectDefinition4,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"textObjectFieldName", RandomTestUtil.randomString()
					).build();
				}
			},
			_group.getGroupKey());

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryLocalService.getObjectEntry(siteObjectEntry.getId());

		_assertObjectEntry(
			siteObjectEntry,
			_defaultObjectEntryManager.getObjectEntry(
				dtoConverterContext, _objectDefinition4,
				serviceBuilderObjectEntry));

		// Without view permission

		_user = _addUser();

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have VIEW permission for ",
				_objectDefinition4.getClassName(), StringPool.SPACE,
				siteObjectEntry.getId()),
			() -> _defaultObjectEntryManager.getObjectEntry(
				dtoConverterContext, _objectDefinition4,
				serviceBuilderObjectEntry));
	}

	@Test
	public void testGetObjectEntryByVersion() throws Exception {

		// Company scope

		_enableObjectEntryVersioning();

		ObjectEntry objectEntry = _addObjectEntry(
			_objectDefinition1,
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null, 1);

		_assertObjectEntry(
			objectEntry,
			_defaultObjectEntryManager.getObjectEntryByVersion(
				dtoConverterContext, objectEntry.getExternalReferenceCode(),
				_objectDefinition1, null, 1));

		objectEntry = _updateObjectEntryVersion(
			_objectDefinition1, objectEntry, 2);

		_assertObjectEntry(
			objectEntry,
			_defaultObjectEntryManager.getObjectEntryByVersion(
				dtoConverterContext, objectEntry.getExternalReferenceCode(),
				_objectDefinition1, null, 2));

		// Site scope

		objectEntry = _addObjectEntry(
			_objectDefinition4,
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			_group.getGroupKey(), 1);

		_assertObjectEntry(
			objectEntry,
			_defaultObjectEntryManager.getObjectEntryByVersion(
				dtoConverterContext, objectEntry.getExternalReferenceCode(),
				_objectDefinition4, _group.getGroupKey(), 1));

		objectEntry = _updateObjectEntryVersion(
			_objectDefinition4, objectEntry, 2);

		_assertObjectEntry(
			objectEntry,
			_defaultObjectEntryManager.getObjectEntryByVersion(
				dtoConverterContext, objectEntry.getExternalReferenceCode(),
				_objectDefinition4, _group.getGroupKey(), 2));
	}

	@Test
	public void testGetObjectEntryByVersionWithAssigneeObjectField()
		throws Exception {

		_enableObjectEntryVersioning();

		ObjectFieldUtil.addCustomObjectField(
			new AssigneeObjectFieldBuilder(
			).labelMap(
				RandomTestUtil.randomLocaleStringMap()
			).name(
				"assignee"
			).objectDefinitionId(
				_objectDefinition1.getObjectDefinitionId()
			).userId(
				TestPropsValues.getUserId()
			).build());

		User user = UserTestUtil.addUser();

		ObjectEntry objectEntry = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, _objectDefinition1,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"assignee",
						HashMapBuilder.put(
							"externalReferenceCode",
							user.getExternalReferenceCode()
						).put(
							"type", "User"
						).build()
					).build();
				}
			},
			null);

		objectEntry = _defaultObjectEntryManager.getObjectEntryByVersion(
			dtoConverterContext, objectEntry.getExternalReferenceCode(),
			_objectDefinition1, null, 1);

		Map<String, Object> properties = objectEntry.getProperties();

		Assignee assignee = (Assignee)properties.get("assignee");

		Assert.assertEquals(
			user.getExternalReferenceCode(),
			assignee.getExternalReferenceCode());
		Assert.assertEquals(user.getFullName(), assignee.getName());
		Assert.assertEquals("User", assignee.getTypeAsString());
	}

	@FeatureFlag("LPD-116183")
	@Test
	public void testGetObjectEntryByVersionWithHierarchy() throws Exception {
		List<ObjectField> objectFields = Collections.singletonList(
			new TextObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"textObjectFieldName"
			).build());

		ObjectDefinition objectDefinitionA =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				false, false, true, objectFields,
				ObjectDefinitionConstants.SCOPE_COMPANY);
		ObjectDefinition objectDefinitionAA =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				false, false, true, objectFields,
				ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectRelationship objectRelationshipA_AA = TreeTestUtil.bind(
			objectDefinitionA.getObjectDefinitionId(),
			objectDefinitionAA.getObjectDefinitionId(),
			_objectRelationshipLocalService);

		ObjectDefinition objectDefinitionAAA =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				false, false, true, objectFields,
				ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectRelationship objectRelationshipAA_AAA = TreeTestUtil.bind(
			objectDefinitionAA.getObjectDefinitionId(),
			objectDefinitionAAA.getObjectDefinitionId(),
			_objectRelationshipLocalService);

		objectDefinitionA = objectDefinitionLocalService.getObjectDefinition(
			objectDefinitionA.getObjectDefinitionId());

		ObjectEntry objectEntry = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, objectDefinitionA,
			new ObjectEntry() {
				{
					externalReferenceCode = "A1";
					properties = HashMapBuilder.<String, Object>put(
						"textObjectFieldName", "textObjectFieldValue1"
					).put(
						objectRelationshipA_AA.getName(),
						Arrays.asList(
							HashMapBuilder.<String, Object>put(
								"externalReferenceCode", "AA1"
							).put(
								"textObjectFieldName", "textObjectFieldValue1"
							).put(
								objectRelationshipAA_AAA.getName(),
								Collections.singletonList(
									HashMapBuilder.<String, Object>put(
										"externalReferenceCode", "AAA1"
									).put(
										"textObjectFieldName",
										"textObjectFieldValue1"
									).build())
							).build(),
							HashMapBuilder.<String, Object>put(
								"externalReferenceCode", "AA2"
							).put(
								"textObjectFieldName", "textObjectFieldValue1"
							).build())
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		_defaultObjectEntryManager.updateObjectEntry(
			_simpleDTOConverterContext, objectDefinitionA, objectEntry.getId(),
			new ObjectEntry() {
				{
					externalReferenceCode = "A1";
					properties = HashMapBuilder.<String, Object>put(
						"textObjectFieldName", "textObjectFieldValue2"
					).put(
						objectRelationshipA_AA.getName(),
						Arrays.asList(
							HashMapBuilder.<String, Object>put(
								"externalReferenceCode", "AA1"
							).put(
								"textObjectFieldName", "textObjectFieldValue2"
							).put(
								objectRelationshipAA_AAA.getName(),
								Collections.singletonList(
									HashMapBuilder.<String, Object>put(
										"externalReferenceCode", "AAA1"
									).put(
										"textObjectFieldName",
										"textObjectFieldValue2"
									).build())
							).build(),
							HashMapBuilder.<String, Object>put(
								"externalReferenceCode", "AA3"
							).put(
								"textObjectFieldName", "textObjectFieldValue2"
							).build())
					).build();
				}
			});

		NestedFieldsContextThreadLocal.setNestedFieldsContext(
			new NestedFieldsContext(
				1, null,
				Collections.singletonList(objectRelationshipA_AA.getName()),
				null, null, null));

		JSONAssert.assertEquals(
			JSONUtil.put(
				"properties",
				JSONUtil.put(
					"textObjectFieldName", "textObjectFieldValue1"
				).put(
					objectRelationshipA_AA.getName(),
					JSONUtil.putAll(
						JSONUtil.put(
							"externalReferenceCode", "AA1"
						).put(
							"properties",
							JSONUtil.put(
								"textObjectFieldName", "textObjectFieldValue1"
							).put(
								objectRelationshipAA_AAA.getName(),
								JSONUtil.putAll(
									JSONUtil.put(
										"externalReferenceCode", "AAA1"
									).put(
										"properties",
										JSONUtil.put(
											"textObjectFieldName",
											"textObjectFieldValue1")
									))
							)
						),
						JSONUtil.put(
							"externalReferenceCode", "AA2"
						).put(
							"properties",
							JSONUtil.put(
								"textObjectFieldName", "textObjectFieldValue1")
						))
				)
			).toString(),
			String.valueOf(
				_defaultObjectEntryManager.getObjectEntryByVersion(
					dtoConverterContext, "A1", objectDefinitionA, null, 1)),
			JSONCompareMode.LENIENT);

		TreeTestUtil.deleteObjectDefinitionHierarchy(
			objectDefinitionLocalService,
			new String[] {
				objectDefinitionA.getName(), objectDefinitionAA.getName(),
				objectDefinitionAAA.getName()
			},
			_objectEntryLocalService, _objectRelationshipLocalService);
	}

	@Test
	public void testGetObjectEntryDocument() throws Exception {
		_objectEntryLocalService.addObjectEntry(
			0, adminUser.getUserId(),
			_objectDefinition1.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				"richTextObjectFieldName", "<i>richTextObjectFieldNameValue</i>"
			).put(
				"textObjectFieldName", StringUtil.randomId()
			).put(
				"textObjectFieldNameExtension", StringUtil.randomId()
			).build(),
			ServiceContextTestUtil.getServiceContext());

		SearchResponse searchResponse = _searcher.search(
			_searchRequestBuilderFactory.builder(
			).emptySearchEnabled(
				true
			).entryClassNames(
				_objectDefinition1.getClassName()
			).withSearchContext(
				searchContext -> {
					searchContext.setAttribute(
						Field.STATUS, WorkflowConstants.STATUS_ANY);
					searchContext.setAttribute(
						"objectDefinitionId",
						_objectDefinition1.getObjectDefinitionId());
					searchContext.setCompanyId(
						_objectDefinition1.getCompanyId());
					searchContext.setGroupIds(new long[] {0});
				}
			).build());

		SearchHits searchHits = searchResponse.getSearchHits();

		List<SearchHit> searchHitList = searchHits.getSearchHits();

		SearchHit searchHit = searchHitList.get(0);

		Document document = searchHit.getDocument();

		JSONObject objectEntryContentJSONObject =
			JSONFactoryUtil.createJSONObject(
				"{" + document.getString("objectEntryContent") + "}");

		for (ObjectField objectField :
				objectFieldLocalService.getObjectFields(
					_objectDefinition1.getObjectDefinitionId(), false)) {

			Assert.assertEquals(
				objectField.isIndexed(),
				objectEntryContentJSONObject.has(objectField.getName()));
		}
	}

	@Test
	public void testGetObjectEntryWithDifferentUser() throws Exception {
		_enableObjectEntryVersioning();

		ObjectEntry objectEntry = _addObjectEntry(
			_objectDefinition1,
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null, 1);

		User user = UserTestUtil.addOmniadminUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			objectEntry = _defaultObjectEntryManager.updateObjectEntry(
				TestPropsValues.getCompanyId(),
				_createDTOConverterContext(user),
				objectEntry.getExternalReferenceCode(), _objectDefinition1,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"textObjectFieldName", RandomTestUtil.randomString()
						).build();
						systemProperties = new SystemProperties() {
							{
								version = new Version() {
									{
										number = 2;
									}
								};
							}
						};
					}
				},
				objectEntry.getScopeKey());
		}

		objectEntry = _defaultObjectEntryManager.getObjectEntry(
			dtoConverterContext, _objectDefinition1, objectEntry.getId());

		Creator creator = objectEntry.getCreator();

		Assert.assertEquals(Long.valueOf(user.getUserId()), creator.getId());
		Assert.assertEquals(user.getFullName(), creator.getName());
	}

	@FeatureFlag("LPD-72278")
	@Test
	public void testGetObjectEntryWithNonheadObjectEntries() throws Exception {
		_objectDefinition1 = _enableObjectEntryVersioning();

		_enableObjectEntryDraft(_objectDefinition1);

		ObjectEntry headObjectEntry = _addObjectEntry(
			_objectDefinition1, WorkflowConstants.STATUS_APPROVED);

		AssertUtils.assertFailure(
			NoSuchObjectEntryException.class, null,
			() -> _defaultObjectEntryManager.getObjectEntry(
				dtoConverterContext, _objectDefinition1,
				_objectEntryLocalService.addLatestApprovedObjectEntry(
					null, 0, TestPropsValues.getUserId(),
					headObjectEntry.getId(), _objectDefinition1,
					ObjectEntryFolderConstants.
						PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
					_objectDefinition1.getDefaultLanguageId(),
					RandomTestUtil.randomInt(), Collections.emptyMap())));

		String textObjectFieldValue = RandomTestUtil.randomString();

		ObjectEntry draftObjectEntry =
			_defaultObjectEntryManager.getObjectEntry(
				dtoConverterContext, _objectDefinition1,
				_objectEntryLocalService.addDraftObjectEntry(
					TestPropsValues.getUserId(), headObjectEntry.getId(),
					RandomTestUtil.randomInt(),
					HashMapBuilder.<String, Serializable>put(
						"textObjectFieldName", textObjectFieldValue
					).build(),
					ServiceContextTestUtil.getServiceContext()));

		Assert.assertEquals(
			textObjectFieldValue,
			MapUtil.getString(
				draftObjectEntry.getProperties(), "textObjectFieldName"));
	}

	@Test
	public void testGetObjectEntryWithSubscribedObjectEntryFolder()
		throws Exception {

		ObjectDefinition objectDefinition = _addObjectDefinition(
			true,
			Collections.singletonList(
				new TextObjectFieldBuilder(
				).labelMap(
					RandomTestUtil.randomLocaleStringMap()
				).name(
					"textObjectFieldName"
				).build()),
			ObjectDefinitionConstants.SCOPE_SITE);

		ObjectEntryFolder objectEntryFolder1 =
			ObjectEntryFolderTestUtil.addObjectEntryFolder(_group.getGroupId());

		ObjectEntryFolder objectEntryFolder2 =
			ObjectEntryFolderTestUtil.addObjectEntryFolder(
				_group.getGroupId(),
				objectEntryFolder1.getObjectEntryFolderId());

		ObjectEntry objectEntry = _addObjectEntry(
			objectDefinition,
			new ObjectEntry() {
				{
					objectEntryFolderExternalReferenceCode =
						objectEntryFolder2.getExternalReferenceCode();
					properties = Collections.emptyMap();
				}
			},
			_group.getGroupKey());

		_assertActions(
			ListUtil.fromArray("subscribe"), ListUtil.fromArray("unsubscribe"),
			objectDefinition, objectEntry.getId());
		_testGetObjectEntryWithSubscribedObjectEntryFolder(
			null, objectDefinition, objectEntry.getId());

		_objectEntryFolderLocalService.subscribeObjectEntryFolder(
			adminUser.getUserId(), _group.getGroupId(),
			objectEntryFolder1.getObjectEntryFolderId());

		_assertActions(
			null, ListUtil.fromArray("subscribe", "unsubscribe"),
			objectDefinition, objectEntry.getId());
		_testGetObjectEntryWithSubscribedObjectEntryFolder(
			objectEntryFolder1, objectDefinition, objectEntry.getId());

		_objectEntryFolderLocalService.unsubscribeObjectEntryFolder(
			adminUser.getUserId(), _group.getGroupId(),
			objectEntryFolder1.getObjectEntryFolderId());

		_assertActions(
			ListUtil.fromArray("subscribe"), ListUtil.fromArray("unsubscribe"),
			objectDefinition, objectEntry.getId());
		_testGetObjectEntryWithSubscribedObjectEntryFolder(
			null, objectDefinition, objectEntry.getId());

		_objectEntryFolderLocalService.subscribeObjectEntryFolder(
			adminUser.getUserId(), _group.getGroupId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT);

		_assertActions(
			null, ListUtil.fromArray("subscribe", "unsubscribe"),
			objectDefinition, objectEntry.getId());
		_testGetObjectEntryWithSubscribedObjectEntryFolder(
			null, objectDefinition, objectEntry.getId());

		_objectEntryFolderLocalService.unsubscribeObjectEntryFolder(
			adminUser.getUserId(), _group.getGroupId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT);

		_objectEntryFolderLocalService.subscribeObjectEntryFolder(
			adminUser.getUserId(), _group.getGroupId(),
			objectEntryFolder2.getObjectEntryFolderId());

		_objectEntryFolderLocalService.subscribeObjectEntryFolder(
			adminUser.getUserId(), _group.getGroupId(),
			objectEntryFolder1.getObjectEntryFolderId());

		_testGetObjectEntryWithSubscribedObjectEntryFolder(
			objectEntryFolder1, objectDefinition, objectEntry.getId());

		_objectEntryFolderLocalService.unsubscribeObjectEntryFolder(
			adminUser.getUserId(), _group.getGroupId(),
			objectEntryFolder1.getObjectEntryFolderId());
		_objectEntryFolderLocalService.unsubscribeObjectEntryFolder(
			adminUser.getUserId(), _group.getGroupId(),
			objectEntryFolder2.getObjectEntryFolderId());

		_objectEntryFolderLocalService.subscribeObjectEntryFolder(
			adminUser.getUserId(), _group.getGroupId(),
			objectEntryFolder1.getObjectEntryFolderId());

		objectDefinition.setEnableObjectEntrySubscription(false);

		objectDefinition = objectDefinitionLocalService.updateObjectDefinition(
			objectDefinition);

		_testGetObjectEntryWithSubscribedObjectEntryFolder(
			null, objectDefinition, objectEntry.getId());

		objectDefinition.setEnableObjectEntrySubscription(true);

		objectDefinition = objectDefinitionLocalService.updateObjectDefinition(
			objectDefinition);

		NestedFieldsContextThreadLocal.setNestedFieldsContext(null);

		objectEntry = _defaultObjectEntryManager.getObjectEntry(
			dtoConverterContext, objectDefinition, objectEntry.getId());

		SystemProperties systemProperties = objectEntry.getSystemProperties();

		Assert.assertNull(
			systemProperties.getSubscribedObjectEntryFolderBrief());

		_objectEntryFolderLocalService.unsubscribeObjectEntryFolder(
			adminUser.getUserId(), _group.getGroupId(),
			objectEntryFolder1.getObjectEntryFolderId());
	}

	@Test
	public void testGetRelatedObjectEntries() throws Exception {
		_testGetRelatedObjectEntries(
			_companyObjectEntryA, _companyObjectRelationshipA_AA, null,
			(filter, search, sorts) ->
				_defaultObjectEntryManager.getRelatedObjectEntries(
					null, _createDTOConverterContext(),
					_companyObjectEntryA.getExternalReferenceCode(), filter,
					_companyObjectRelationshipA_AA, null, null, search, sorts));
		_testGetRelatedObjectEntries(
			_siteObjectEntryA, _siteObjectRelationshipA_AA,
			_group.getGroupKey(),
			(filter, search, sorts) ->
				_defaultObjectEntryManager.getRelatedObjectEntries(
					null, _createDTOConverterContext(),
					_siteObjectEntryA.getExternalReferenceCode(), filter,
					_siteObjectRelationshipA_AA, null, _group.getGroupKey(),
					search, sorts));
	}

	@Test
	public void testGetRelatedObjectEntriesWithAccountEntryRestricted()
		throws Exception {

		// Account entry restricted scope

		ObjectDefinition childObjectDefinition = _addObjectDefinition(
			Arrays.asList(
				new TextObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"textObjectFieldName"
				).build()));

		ObjectRelationship objectRelationship1 =
			_objectRelationshipLocalService.addObjectRelationship(
				null, adminUser.getUserId(),
				_objectDefinition3.getObjectDefinitionId(),
				childObjectDefinition.getObjectDefinitionId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_CASCADE, null, false,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				StringUtil.randomId(), false,
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY, null);

		ObjectDefinition accountEntryObjectDefinition =
			objectDefinitionLocalService.fetchObjectDefinition(
				companyId, "AccountEntry");

		ObjectRelationship objectRelationship2 =
			_objectRelationshipLocalService.addObjectRelationship(
				null, adminUser.getUserId(),
				accountEntryObjectDefinition.getObjectDefinitionId(),
				childObjectDefinition.getObjectDefinitionId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_CASCADE, null, false,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				StringUtil.randomId(), false,
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY, null);

		childObjectDefinition.setAccountEntryRestrictedObjectFieldId(
			objectRelationship2.getObjectFieldId2());

		childObjectDefinition.setAccountEntryRestricted(true);

		childObjectDefinition =
			objectDefinitionLocalService.updateObjectDefinition(
				childObjectDefinition);

		AccountEntry accountEntry = _addAccountEntry();

		ObjectEntry objectEntry1 = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, _objectDefinition3,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"r_oneToManyRelationshipName1_accountEntryId",
						accountEntry.getAccountEntryId()
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectField objectField1 = objectFieldLocalService.getObjectField(
			objectRelationship1.getObjectFieldId2());
		ObjectField objectField2 = objectFieldLocalService.getObjectField(
			objectRelationship2.getObjectFieldId2());

		_defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, childObjectDefinition,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						objectField1.getName(), objectEntry1.getId()
					).put(
						objectField2.getName(), accountEntry.getAccountEntryId()
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		_defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, childObjectDefinition,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						objectField1.getName(), objectEntry1.getId()
					).put(
						objectField2.getName(),
						_addAccountEntry().getAccountEntryId()
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		_user = _addUser();

		_accountEntryUserRelLocalService.addAccountEntryUserRel(
			accountEntry.getAccountEntryId(), _user.getUserId());

		Page<ObjectEntry> page =
			_defaultObjectEntryManager.getRelatedObjectEntries(
				_simpleDTOConverterContext, objectEntry1.getId(),
				objectRelationship1, null);

		Collection<ObjectEntry> objectEntries = page.getItems();

		Assert.assertEquals(objectEntries.toString(), 1, objectEntries.size());

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(adminUser));

		PrincipalThreadLocal.setName(adminUser.getUserId());

		_defaultObjectEntryManager.deleteObjectEntry(
			_objectDefinition3, objectEntry1.getId());

		// Organization scope

		ObjectEntry objectEntry2 = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, _objectDefinition3,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"r_oneToManyRelationshipName1_accountEntryId",
						accountEntry.getAccountEntryId()
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		_defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, childObjectDefinition,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						objectField1.getName(), objectEntry2.getId()
					).put(
						objectField2.getName(), accountEntry.getAccountEntryId()
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		_defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, childObjectDefinition,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						objectField1.getName(), objectEntry2.getId()
					).put(
						objectField2.getName(),
						_addAccountEntry().getAccountEntryId()
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		Organization organization = OrganizationTestUtil.addOrganization();

		_addAccountEntryOrganizationRel(accountEntry, organization);

		User user = _addUser();

		_organizationLocalService.addUserOrganization(
			user.getUserId(), organization.getOrganizationId());

		page = _defaultObjectEntryManager.getRelatedObjectEntries(
			_simpleDTOConverterContext, objectEntry2.getId(),
			objectRelationship1, null);

		objectEntries = page.getItems();

		Assert.assertEquals(objectEntries.toString(), 1, objectEntries.size());

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(adminUser));

		PrincipalThreadLocal.setName(adminUser.getUserId());

		// Many to many relationships

		ObjectRelationship objectRelationship3 =
			_objectRelationshipLocalService.addObjectRelationship(
				null, adminUser.getUserId(),
				_objectDefinition3.getObjectDefinitionId(),
				childObjectDefinition.getObjectDefinitionId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_CASCADE, null, false,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				StringUtil.randomId(), false,
				ObjectRelationshipConstants.TYPE_MANY_TO_MANY, null);

		ObjectEntry objectEntry3 = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, _objectDefinition3,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"r_oneToManyRelationshipName1_accountEntryId",
						accountEntry.getAccountEntryId()
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectEntry objectEntry4 = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, childObjectDefinition,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						objectField2.getName(), accountEntry.getAccountEntryId()
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectRelationshipTestUtil.relateObjectEntries(
			objectEntry3.getId(), objectEntry4.getId(), objectRelationship3,
			adminUser.getUserId());

		objectEntry4 = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, childObjectDefinition,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						objectField2.getName(),
						_addAccountEntry().getAccountEntryId()
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectRelationshipTestUtil.relateObjectEntries(
			objectEntry3.getId(), objectEntry4.getId(), objectRelationship3,
			adminUser.getUserId());

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));

		PrincipalThreadLocal.setName(user.getUserId());

		page = _defaultObjectEntryManager.getRelatedObjectEntries(
			_simpleDTOConverterContext, objectEntry3.getId(),
			objectRelationship3, null);

		objectEntries = page.getItems();

		Assert.assertEquals(objectEntries.toString(), 1, objectEntries.size());
	}

	@Test
	public void testGetRelatedObjectEntriesWithAggregationFacets()
		throws Exception {

		String textObjectFieldValue = RandomTestUtil.randomString();

		ObjectEntry objectEntryAA1 =
			_defaultObjectEntryManager.addRelatedObjectEntry(
				_simpleDTOConverterContext,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"textObjectFieldName", textObjectFieldValue
						).build();
					}
				},
				_companyObjectEntryA.getId(), _companyObjectRelationshipA_AA);
		ObjectEntry objectEntryAA2 =
			_defaultObjectEntryManager.addRelatedObjectEntry(
				_simpleDTOConverterContext,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"textObjectFieldName", textObjectFieldValue
						).build();
					}
				},
				_companyObjectEntryA.getId(), _companyObjectRelationshipA_AA);

		List<Facet> expectedFacets = List.of(
			new Facet(
				"textObjectFieldName",
				List.of(new Facet.FacetValue(2, textObjectFieldValue))));

		Page<ObjectEntry> page = _getRelatedObjectEntriesPage(null);

		assertFacets(page.getFacets(), expectedFacets);

		page = _getRelatedObjectEntriesPage(Pagination.of(2, 1));

		assertFacets(page.getFacets(), expectedFacets);

		_objectEntryLocalService.deleteObjectEntry(objectEntryAA1.getId());
		_objectEntryLocalService.deleteObjectEntry(objectEntryAA2.getId());
	}

	@Test
	public void testGetRelatedObjectEntriesWithCommerceProduct()
		throws Exception {

		ObjectDefinition childObjectDefinition = _addObjectDefinition(
			Arrays.asList(
				new TextObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"textObjectFieldName"
				).build()));

		CommerceCatalog commerceCatalog = CPTestUtil.getSystemCommerceCatalog(
			TestPropsValues.getCompanyId());

		CPDefinition cpDefinition = CPTestUtil.addCPDefinitionFromCatalog(
			commerceCatalog.getGroupId(), SimpleCPTypeConstants.NAME, true,
			true);

		ObjectDefinition cpDefinitionObjectDefinition =
			objectDefinitionLocalService.fetchSystemObjectDefinition(
				companyId, "CPDefinition");

		ObjectRelationship objectRelationship =
			_objectRelationshipLocalService.addObjectRelationship(
				null, adminUser.getUserId(),
				cpDefinitionObjectDefinition.getObjectDefinitionId(),
				childObjectDefinition.getObjectDefinitionId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_CASCADE, null, false,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				StringUtil.randomId(), false,
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY, null);

		ObjectField objectField = objectFieldLocalService.getObjectField(
			objectRelationship.getObjectFieldId2());

		_defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, childObjectDefinition,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						objectField.getName(), cpDefinition.getCProductId()
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		Page<ObjectEntry> page =
			_defaultObjectEntryManager.getRelatedObjectEntries(
				_simpleDTOConverterContext, cpDefinition.getCProductId(),
				objectRelationship, null);

		Collection<ObjectEntry> objectEntries = page.getItems();

		Assert.assertEquals(objectEntries.toString(), 1, objectEntries.size());

		PersistedModelLocalService persistedModelLocalService =
			PersistedModelLocalServiceRegistryUtil.
				getPersistedModelLocalService(CPDefinition.class.getName());

		persistedModelLocalService.deletePersistedModel(cpDefinition);

		_objectRelationshipLocalService.deleteObjectRelationship(
			objectRelationship);

		objectDefinitionLocalService.deleteObjectDefinition(
			childObjectDefinition.getObjectDefinitionId());
	}

	@Test
	public void testGetRelatedObjectEntriesWithRootObjectEntryId()
		throws Exception {

		_testGetRelatedObjectEntriesWithRootObjectEntryId(
			_companyObjectDefinitionA, _companyObjectDefinitionAA,
			_companyObjectDefinitionB, _companyObjectEntryA,
			_companyObjectEntryB, _companyObjectRelationshipA_AA,
			_companyObjectRelationshipB_AA,
			ObjectDefinitionConstants.SCOPE_COMPANY,
			(objectEntry, objectRelationship) ->
				_defaultObjectEntryManager.getRelatedObjectEntries(
					null, _createDTOConverterContext(),
					objectEntry.getExternalReferenceCode(), null,
					objectRelationship, null, null, null, null));
		_testGetRelatedObjectEntriesWithRootObjectEntryId(
			_companyObjectDefinitionA, _companyObjectDefinitionAA,
			_companyObjectDefinitionB, _companyObjectEntryA,
			_companyObjectEntryB, _companyObjectRelationshipA_AA,
			_companyObjectRelationshipB_AA,
			ObjectDefinitionConstants.SCOPE_COMPANY,
			(objectEntry, objectRelationship) ->
				_defaultObjectEntryManager.getRelatedObjectEntries(
					_createDTOConverterContext(), objectEntry.getId(),
					objectRelationship, null));
		_testGetRelatedObjectEntriesWithRootObjectEntryId(
			_siteObjectDefinitionA, _siteObjectDefinitionAA,
			_siteObjectDefinitionB, _siteObjectEntryA, _siteObjectEntryB,
			_siteObjectRelationshipA_AA, _siteObjectRelationshipB_AA,
			_group.getGroupKey(),
			(objectEntry, objectRelationship) ->
				_defaultObjectEntryManager.getRelatedObjectEntries(
					null, _createDTOConverterContext(),
					objectEntry.getExternalReferenceCode(), null,
					objectRelationship, null, _group.getGroupKey(), null,
					null));
	}

	@Test
	public void testGetRelatedObjectEntry() throws Exception {
		_testGetRelatedObjectEntry(
			(objectEntry1, objectEntry2, objectRelationship) ->
				_defaultObjectEntryManager.getRelatedObjectEntry(
					_simpleDTOConverterContext, objectEntry2.getId(),
					objectRelationship, objectEntry1.getId()));
		_testGetRelatedObjectEntry(
			(objectEntry1, objectEntry2, objectRelationship) ->
				_defaultObjectEntryManager.getRelatedObjectEntry(
					_simpleDTOConverterContext,
					objectEntry2.getExternalReferenceCode(), objectRelationship,
					objectEntry1.getExternalReferenceCode(), null));
	}

	@Test
	public void testGetServiceBuilderObjectEntries() throws Exception {
		ObjectEntry objectEntry1 = _addObjectEntry(
			_objectDefinition1, WorkflowConstants.STATUS_APPROVED);
		ObjectEntry objectEntry2 = _addObjectEntry(
			_objectDefinition1, WorkflowConstants.STATUS_APPROVED);

		Page<com.liferay.object.model.ObjectEntry> page =
			_defaultObjectEntryManager.getServiceBuilderObjectEntries(
				TestPropsValues.getCompanyId(), _objectDefinition1, null,
				dtoConverterContext, null, Pagination.of(1, 20), null, null);

		Assert.assertEquals(2, page.getTotalCount());

		List<com.liferay.object.model.ObjectEntry> serviceBuilderObjectEntries =
			new ArrayList<>(page.getItems());

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry1 =
			serviceBuilderObjectEntries.get(0);

		Assert.assertEquals(
			objectEntry1.getId(),
			Long.valueOf(serviceBuilderObjectEntry1.getObjectEntryId()));
		Assert.assertEquals(
			_objectEntryLocalService.getValues(
				serviceBuilderObjectEntry1.getObjectEntryId()),
			serviceBuilderObjectEntry1.getValues());

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry2 =
			serviceBuilderObjectEntries.get(1);

		Assert.assertEquals(
			objectEntry2.getId(),
			Long.valueOf(serviceBuilderObjectEntry2.getObjectEntryId()));
		Assert.assertEquals(
			_objectEntryLocalService.getValues(
				serviceBuilderObjectEntry2.getObjectEntryId()),
			serviceBuilderObjectEntry2.getValues());

		Assert.assertEquals(
			serviceBuilderObjectEntries.toString(), 2,
			serviceBuilderObjectEntries.size());
	}

	@Test
	public void testGetVersionedObjectEntries() throws Exception {

		// Company scope

		_objectDefinition1 = _enableObjectEntryVersioning();

		ObjectEntry objectEntry1 = _addObjectEntry(
			_objectDefinition1,
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null, 1);

		Page<ObjectEntry> page =
			_defaultObjectEntryManager.getVersionedObjectEntries(
				dtoConverterContext, objectEntry1.getExternalReferenceCode(),
				_objectDefinition1, null, null, null);

		assertEquals(
			(List<ObjectEntry>)page.getItems(),
			ListUtil.fromArray(
				_defaultObjectEntryManager.getObjectEntryByVersion(
					dtoConverterContext,
					objectEntry1.getExternalReferenceCode(), _objectDefinition1,
					null, 1)));

		ObjectEntry objectEntry2 = _updateObjectEntryVersion(
			_objectDefinition1, objectEntry1, 2);

		page = _defaultObjectEntryManager.getVersionedObjectEntries(
			dtoConverterContext, objectEntry2.getExternalReferenceCode(),
			_objectDefinition1, null, null, null);

		objectEntry1 = _defaultObjectEntryManager.getObjectEntryByVersion(
			dtoConverterContext, objectEntry1.getExternalReferenceCode(),
			_objectDefinition1, null, 1);

		assertEquals(
			(List<ObjectEntry>)page.getItems(),
			ListUtil.fromArray(
				_defaultObjectEntryManager.getObjectEntryByVersion(
					dtoConverterContext,
					objectEntry1.getExternalReferenceCode(), _objectDefinition1,
					null, 1),
				_defaultObjectEntryManager.getObjectEntryByVersion(
					dtoConverterContext,
					objectEntry2.getExternalReferenceCode(), _objectDefinition1,
					null, 2)));

		Sort[] sorts = {new Sort("version", Sort.INT_TYPE, true)};

		page = _defaultObjectEntryManager.getVersionedObjectEntries(
			dtoConverterContext, objectEntry2.getExternalReferenceCode(),
			_objectDefinition1, null, null, sorts);

		assertEquals(
			(List<ObjectEntry>)page.getItems(),
			ListUtil.fromArray(
				_defaultObjectEntryManager.getObjectEntryByVersion(
					dtoConverterContext,
					objectEntry2.getExternalReferenceCode(), _objectDefinition1,
					null, 2),
				_defaultObjectEntryManager.getObjectEntryByVersion(
					dtoConverterContext,
					objectEntry1.getExternalReferenceCode(), _objectDefinition1,
					null, 1)));

		// Friendly URL path with customization disabled

		_objectDefinition1.setEnableFriendlyURLCustomization(false);

		ObjectField textObjectField = objectFieldLocalService.fetchObjectField(
			_objectDefinition1.getObjectDefinitionId(), "textObjectFieldName");

		_objectDefinition1.setTitleObjectFieldId(
			textObjectField.getObjectFieldId());

		_objectDefinition1 =
			objectDefinitionLocalService.updateObjectDefinition(
				_objectDefinition1);

		ObjectEntry objectEntry3 = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, _objectDefinition1,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"textObjectFieldName", "Version One"
					).build();

					setExternalReferenceCode(RandomTestUtil.randomString());
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		Assert.assertEquals("version-one", objectEntry3.getFriendlyUrlPath());

		objectEntry3 = _updateObjectEntryVersion(
			_objectDefinition1, objectEntry3, "textObjectFieldName",
			"Version Two", 2);

		Assert.assertEquals("version-two", objectEntry3.getFriendlyUrlPath());

		ObjectEntry version1ObjectEntry =
			_defaultObjectEntryManager.getObjectEntryByVersion(
				dtoConverterContext, objectEntry3.getExternalReferenceCode(),
				_objectDefinition1, null, 1);

		Assert.assertEquals(
			"version-one", version1ObjectEntry.getFriendlyUrlPath());

		Map<String, String> version1FriendlyUrlPathI18n =
			version1ObjectEntry.getFriendlyUrlPath_i18n();

		Assert.assertEquals(
			"version-one",
			version1FriendlyUrlPathI18n.get(
				LocaleUtil.toLanguageId(LocaleUtil.getDefault())));

		ObjectEntry version2ObjectEntry =
			_defaultObjectEntryManager.getObjectEntryByVersion(
				dtoConverterContext, objectEntry3.getExternalReferenceCode(),
				_objectDefinition1, null, 2);

		Assert.assertEquals(
			"version-two", version2ObjectEntry.getFriendlyUrlPath());

		Map<String, String> version2FriendlyUrlPathI18n =
			version2ObjectEntry.getFriendlyUrlPath_i18n();

		Assert.assertEquals(
			"version-two",
			version2FriendlyUrlPathI18n.get(
				LocaleUtil.toLanguageId(LocaleUtil.getDefault())));

		// Friendly URL path with customization enabled

		_objectDefinition1.setEnableFriendlyURLCustomization(true);

		_objectDefinition1 =
			objectDefinitionLocalService.updateObjectDefinition(
				_objectDefinition1);

		objectEntry3 = _defaultObjectEntryManager.updateObjectEntry(
			TestPropsValues.getCompanyId(),
			_createDTOConverterContext(adminUser),
			objectEntry3.getExternalReferenceCode(), _objectDefinition1,
			new ObjectEntry() {
				{
					systemProperties = new SystemProperties() {
						{
							version = new Version() {
								{
									number = 3;
								}
							};
						}
					};

					setFriendlyUrlPath("Version Three");
				}
			},
			objectEntry3.getScopeKey());

		Assert.assertEquals("version-three", objectEntry3.getFriendlyUrlPath());

		objectEntry3 = _defaultObjectEntryManager.updateObjectEntry(
			TestPropsValues.getCompanyId(),
			_createDTOConverterContext(adminUser),
			objectEntry3.getExternalReferenceCode(), _objectDefinition1,
			new ObjectEntry() {
				{
					systemProperties = new SystemProperties() {
						{
							version = new Version() {
								{
									number = 4;
								}
							};
						}
					};

					setFriendlyUrlPath("Version Four");
				}
			},
			objectEntry3.getScopeKey());

		Assert.assertEquals("version-four", objectEntry3.getFriendlyUrlPath());

		ObjectEntry version3ObjectEntry =
			_defaultObjectEntryManager.getObjectEntryByVersion(
				dtoConverterContext, objectEntry3.getExternalReferenceCode(),
				_objectDefinition1, null, 3);

		Assert.assertEquals(
			"version-three", version3ObjectEntry.getFriendlyUrlPath());

		Map<String, String> version3FriendlyUrlPathI18n =
			version3ObjectEntry.getFriendlyUrlPath_i18n();

		Assert.assertEquals(
			"version-three",
			version3FriendlyUrlPathI18n.get(
				LocaleUtil.toLanguageId(LocaleUtil.getDefault())));

		ObjectEntry version4ObjectEntry =
			_defaultObjectEntryManager.getObjectEntryByVersion(
				dtoConverterContext, objectEntry3.getExternalReferenceCode(),
				_objectDefinition1, null, 4);

		Assert.assertEquals(
			"version-four", version4ObjectEntry.getFriendlyUrlPath());

		Map<String, String> version4FriendlyUrlPathI18n =
			version4ObjectEntry.getFriendlyUrlPath_i18n();

		Assert.assertEquals(
			"version-four",
			version4FriendlyUrlPathI18n.get(
				LocaleUtil.toLanguageId(LocaleUtil.getDefault())));

		// Site scope

		objectEntry1 = _addObjectEntry(
			_objectDefinition4,
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			_group.getGroupKey(), 1);

		page = _defaultObjectEntryManager.getVersionedObjectEntries(
			dtoConverterContext, objectEntry1.getExternalReferenceCode(),
			_objectDefinition4, _group.getGroupKey(), null, null);

		assertEquals(
			(List<ObjectEntry>)page.getItems(),
			ListUtil.fromArray(
				_defaultObjectEntryManager.getObjectEntryByVersion(
					dtoConverterContext,
					objectEntry1.getExternalReferenceCode(), _objectDefinition4,
					_group.getGroupKey(), 1)));

		objectEntry2 = _updateObjectEntryVersion(
			_objectDefinition4, objectEntry1, 2);

		page = _defaultObjectEntryManager.getVersionedObjectEntries(
			dtoConverterContext, objectEntry2.getExternalReferenceCode(),
			_objectDefinition4, _group.getGroupKey(), null, null);

		objectEntry1 = _defaultObjectEntryManager.getObjectEntryByVersion(
			dtoConverterContext, objectEntry1.getExternalReferenceCode(),
			_objectDefinition4, _group.getGroupKey(), 1);

		assertEquals(
			(List<ObjectEntry>)page.getItems(),
			ListUtil.fromArray(
				_defaultObjectEntryManager.getObjectEntryByVersion(
					dtoConverterContext,
					objectEntry1.getExternalReferenceCode(), _objectDefinition4,
					_group.getGroupKey(), 1),
				_defaultObjectEntryManager.getObjectEntryByVersion(
					dtoConverterContext,
					objectEntry2.getExternalReferenceCode(), _objectDefinition4,
					_group.getGroupKey(), 2)));

		page = _defaultObjectEntryManager.getVersionedObjectEntries(
			dtoConverterContext, objectEntry2.getExternalReferenceCode(),
			_objectDefinition4, _group.getGroupKey(), null, sorts);

		assertEquals(
			(List<ObjectEntry>)page.getItems(),
			ListUtil.fromArray(
				_defaultObjectEntryManager.getObjectEntryByVersion(
					dtoConverterContext,
					objectEntry2.getExternalReferenceCode(), _objectDefinition4,
					_group.getGroupKey(), 2),
				_defaultObjectEntryManager.getObjectEntryByVersion(
					dtoConverterContext,
					objectEntry1.getExternalReferenceCode(), _objectDefinition4,
					_group.getGroupKey(), 1)));
	}

	@Test
	public void testGetVersionedObjectEntriesWithCopyAction() throws Exception {

		// Company scope using the default object entry folder

		_enableObjectEntryVersioning();

		ObjectEntry objectEntry = _updateObjectEntryVersion(
			_objectDefinition1,
			_addObjectEntry(
				_objectDefinition1,
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null, 1),
			2);

		_user = _addUser();

		_addRoleUser(
			new String[] {ActionKeys.UPDATE, ActionKeys.VIEW},
			_objectDefinition1, _user);

		Role role = _addRoleUser(
			new String[] {ObjectActionKeys.ADD_OBJECT_ENTRY},
			_objectDefinition1, _user);

		DTOConverterContext dtoConverterContext = _createDTOConverterContext(
			_getUriInfo(), _user);

		_assertVersionedObjectEntriesCopyAction(
			dtoConverterContext, _objectDefinition1, objectEntry, null, true);

		_resourcePermissionLocalService.removeResourcePermission(
			companyId, _objectDefinition1.getResourceName(),
			ResourceConstants.SCOPE_COMPANY, String.valueOf(companyId),
			role.getRoleId(), ObjectActionKeys.ADD_OBJECT_ENTRY);

		_assertVersionedObjectEntriesCopyAction(
			dtoConverterContext, _objectDefinition1, objectEntry, null, false);

		// Depot scope using a custom object entry folder

		PrincipalThreadLocal.setName(adminUser.getUserId());
		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(adminUser));

		ObjectEntryFolder objectEntryFolder =
			_objectEntryFolderLocalService.addObjectEntryFolder(
				RandomTestUtil.randomString(), _depotEntry.getGroupId(),
				adminUser.getUserId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null, null, RandomTestUtil.randomString(),
				ServiceContextTestUtil.getServiceContext());

		objectEntry = _addObjectEntry(
			_objectDefinition6, objectEntryFolder.getObjectEntryFolderId(),
			String.valueOf(_depotEntry.getGroupId()), 1);

		_user = _addUser();

		_userLocalService.addGroupUsers(
			_depotEntry.getGroupId(), new long[] {_user.getUserId()});

		_addRoleUser(
			new String[] {ActionKeys.UPDATE, ActionKeys.VIEW},
			_objectDefinition6, _user);

		role = _roleLocalService.getRole(companyId, RoleConstants.USER);

		_resourcePermissionLocalService.setResourcePermissions(
			companyId, ObjectEntryFolder.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntryFolder.getObjectEntryFolderId()),
			role.getRoleId(),
			new String[] {ActionKeys.ADD_ENTRY, ActionKeys.VIEW});

		_assertVersionedObjectEntriesCopyAction(
			dtoConverterContext, _objectDefinition6, objectEntry,
			String.valueOf(_depotEntry.getGroupId()), true);

		_resourcePermissionLocalService.removeResourcePermission(
			companyId, ObjectEntryFolder.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntryFolder.getObjectEntryFolderId()),
			role.getRoleId(), ActionKeys.ADD_ENTRY);

		_assertVersionedObjectEntriesCopyAction(
			dtoConverterContext, _objectDefinition6, objectEntry,
			String.valueOf(_depotEntry.getGroupId()), false);

		role = _addRoleUser(
			new String[] {ObjectActionKeys.ADD_OBJECT_ENTRY},
			_objectDefinition6, _user);

		_assertVersionedObjectEntriesCopyAction(
			dtoConverterContext, _objectDefinition6, objectEntry,
			String.valueOf(_depotEntry.getGroupId()), false);

		_resourcePermissionLocalService.removeResourcePermission(
			companyId, _objectDefinition6.getResourceName(),
			ResourceConstants.SCOPE_COMPANY, String.valueOf(companyId),
			role.getRoleId(), ObjectActionKeys.ADD_OBJECT_ENTRY);

		// Depot scope using the default object entry folder

		PrincipalThreadLocal.setName(adminUser.getUserId());
		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(adminUser));

		objectEntry = _addObjectEntry(
			_objectDefinition6,
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			String.valueOf(_depotEntry.getGroupId()), 1);

		_user = _addUser();

		_userLocalService.addGroupUsers(
			_depotEntry.getGroupId(), new long[] {_user.getUserId()});

		_addRoleUser(
			new String[] {ActionKeys.UPDATE, ActionKeys.VIEW},
			_objectDefinition6, _user);

		role = _addRoleUser(
			new String[] {ObjectActionKeys.ADD_OBJECT_ENTRY},
			_objectDefinition6, _user);

		_assertVersionedObjectEntriesCopyAction(
			dtoConverterContext, _objectDefinition6, objectEntry,
			String.valueOf(_depotEntry.getGroupId()), true);

		_resourcePermissionLocalService.removeResourcePermission(
			companyId, _objectDefinition6.getResourceName(),
			ResourceConstants.SCOPE_COMPANY, String.valueOf(companyId),
			role.getRoleId(), ObjectActionKeys.ADD_OBJECT_ENTRY);

		_assertVersionedObjectEntriesCopyAction(
			dtoConverterContext, _objectDefinition6, objectEntry,
			String.valueOf(_depotEntry.getGroupId()), false);

		PermissionThreadLocal.setPermissionChecker(_originalPermissionChecker);
		PrincipalThreadLocal.setName(_originalName);
	}

	@Test
	@TestInfo("LPD-89977")
	public void testMoveObjectEntry() throws Exception {
		DepotEntry depotEntry = _addDepotEntry();

		ObjectDefinitionSetting objectDefinitionSetting =
			_objectDefinitionSettingLocalService.addObjectDefinitionSetting(
				TestPropsValues.getUserId(),
				_objectDefinition7.getObjectDefinitionId(),
				ObjectDefinitionSettingConstants.NAME_ACCEPTED_GROUP_IDS,
				String.valueOf(depotEntry.getGroupId()));

		ObjectEntry objectEntry = _addObjectEntry(
			_objectDefinition7,
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			String.valueOf(depotEntry.getGroupId()), 1);

		ObjectEntryFolder objectEntryFolder1 =
			_objectEntryFolderLocalService.addObjectEntryFolder(
				RandomTestUtil.randomString(), depotEntry.getGroupId(),
				adminUser.getUserId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null, null, RandomTestUtil.randomString(),
				ServiceContextTestUtil.getServiceContext());

		_testMoveObjectEntry(
			objectEntry.getPropertyValue("textObjectFieldName"),
			objectEntryFolder1.getObjectEntryFolderId(), objectEntry.getId());

		objectEntry = _defaultObjectEntryManager.expireObjectEntry(
			dtoConverterContext, objectEntry.getExternalReferenceCode(),
			_objectDefinition7, String.valueOf(depotEntry.getGroupId()));

		ObjectEntryFolder objectEntryFolder2 =
			_objectEntryFolderLocalService.addObjectEntryFolder(
				RandomTestUtil.randomString(), depotEntry.getGroupId(),
				adminUser.getUserId(),
				objectEntryFolder1.getObjectEntryFolderId(), null, null,
				RandomTestUtil.randomString(),
				ServiceContextTestUtil.getServiceContext());

		_testMoveObjectEntry(
			objectEntry.getPropertyValue("textObjectFieldName"),
			objectEntryFolder2.getObjectEntryFolderId(), objectEntry.getId());
		_testMoveObjectEntryDuplicateName(
			depotEntry.getGroupId(), objectEntryFolder2, objectEntryFolder1);
		_testMoveObjectEntryReplace(
			depotEntry.getGroupId(), objectEntryFolder1, objectEntryFolder2);

		_testMoveObjectEntryGroup(
			depotEntry.getGroupId(), objectDefinitionSetting);
		_testMoveObjectEntryWithDifferentUser(depotEntry.getGroupId());
	}

	@Test
	public void testMoveObjectEntryToTrash() throws Exception {
		ObjectEntry objectEntry = _addObjectEntry(
			_objectDefinition6,
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			String.valueOf(_depotEntry.getGroupId()), 1);

		_updateObjectEntryVersion(_objectDefinition6, objectEntry, 2);

		_assertObjectEntryVersions(
			2, WorkflowConstants.STATUS_APPROVED, objectEntry);

		_defaultObjectEntryManager.deleteObjectEntry(
			_objectDefinition6, objectEntry.getId());

		objectEntry = _defaultObjectEntryManager.getObjectEntry(
			dtoConverterContext, _objectDefinition6, objectEntry.getId());

		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_IN_TRASH, objectEntry);

		Assert.assertNotNull(objectEntry.getRemovedBy());
		Assert.assertNotNull(objectEntry.getRemovedDate());

		_assertObjectEntryVersions(
			2, WorkflowConstants.STATUS_IN_TRASH, objectEntry);

		_assertObjectEntriesSize3(
			_objectDefinition6, String.valueOf(_depotEntry.getGroupId()), 0);

		_defaultObjectEntryManager.deleteObjectEntry(
			_objectDefinition6, objectEntry.getId());

		Long objectEntryId = objectEntry.getId();

		AssertUtils.assertFailure(
			NoSuchObjectEntryException.class,
			"No ObjectEntry exists with the primary key " + objectEntryId,
			() -> _defaultObjectEntryManager.getObjectEntry(
				dtoConverterContext, _objectDefinition6, objectEntryId));
	}

	@Test
	public void testPartialUpdateObjectEntry() throws Exception {
		ObjectEntry objectEntry1 = _defaultObjectEntryManager.addObjectEntry(
			dtoConverterContext, _objectDefinition2,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"dateObjectFieldName",
						_simpleDateFormat.format(RandomTestUtil.nextDate())
					).put(
						"dateTimeObjectFieldName",
						LocalDateTime.now(
						).truncatedTo(
							ChronoUnit.MILLIS
						).format(
							DateTimeFormatter.ofPattern(
								"yyyy-MM-dd'T'HH:mm:ss.SSS")
						)
					).put(
						"decimalObjectFieldName", RandomTestUtil.randomDouble()
					).put(
						"integerObjectFieldName", RandomTestUtil.randomInt()
					).put(
						"longIntegerObjectFieldName",
						RandomTestUtil.randomLong(
							ObjectFieldValidationConstants.
								BUSINESS_TYPE_LONG_VALUE_MIN,
							ObjectFieldValidationConstants.
								BUSINESS_TYPE_LONG_VALUE_MAX)
					).put(
						"multiselectPicklistObjectFieldName",
						Collections.singletonList(_addListTypeEntry())
					).put(
						"precisionDecimalObjectFieldName",
						new BigDecimal(
							String.valueOf(RandomTestUtil.randomDouble()))
					).put(
						"richTextObjectFieldName",
						StringBundler.concat(
							"<i>", RandomTestUtil.randomString(), "</i>")
					).put(
						"textObjectFieldName", "textObjectFieldValue"
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		Map<String, Object> objectEntryProperties =
			HashMapBuilder.<String, Object>put(
				"dateObjectFieldName", "2023-08-20"
			).put(
				"dateTimeObjectFieldName", "2023-08-20T21:00:00.000"
			).put(
				"decimalObjectFieldName", 2.7
			).put(
				"integerObjectFieldName", 25
			).put(
				"longIntegerObjectFieldName", 200L
			).put(
				"multiselectPicklistObjectFieldName",
				() -> {
					ListTypeEntry listTypeEntry =
						_listTypeEntryLocalService.addListTypeEntry(
							null, adminUser.getUserId(),
							listTypeDefinition.getListTypeDefinitionId(),
							RandomTestUtil.randomString(),
							Collections.singletonMap(
								LocaleUtil.US, RandomTestUtil.randomString()),
							0, listTypeDefinition.isSystem());

					return Collections.singletonList(
						new ListEntry() {
							{
								key = listTypeEntry.getKey();
								name = listTypeEntry.getName(LocaleUtil.US);
							}
						});
				}
			).put(
				"precisionDecimalObjectFieldName",
				new BigDecimal("0.8755445767")
			).put(
				"richTextObjectFieldName", "<i>richTextObjectFieldNameValue</i>"
			).build();
		ObjectEntry parentObjectEntry1 = _addObjectEntry(
			_objectDefinition1,
			HashMapBuilder.<String, Object>put(
				"textObjectFieldName", RandomTestUtil.randomString()
			).build());

		assertEquals(
			_defaultObjectEntryManager.partialUpdateObjectEntry(
				_simpleDTOConverterContext, _objectDefinition2,
				objectEntry1.getId(),
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>putAll(
							objectEntryProperties
						).put(
							_objectRelationshipFieldName,
							parentObjectEntry1.getId()
						).build();
					}
				}),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>putAll(
						objectEntryProperties
					).put(
						_objectRelationshipERCObjectFieldName,
						parentObjectEntry1.getExternalReferenceCode()
					).put(
						_objectRelationshipFieldName, parentObjectEntry1.getId()
					).put(
						"textObjectFieldName", "textObjectFieldValue"
					).build();
				}
			});

		ObjectEntry parentObjectEntry2 = _addObjectEntry(
			_objectDefinition1,
			HashMapBuilder.<String, Object>put(
				"textObjectFieldName", RandomTestUtil.randomString()
			).build());

		assertEquals(
			_defaultObjectEntryManager.partialUpdateObjectEntry(
				_simpleDTOConverterContext, _objectDefinition2,
				objectEntry1.getId(),
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							_objectRelationshipERCObjectFieldName,
							parentObjectEntry2.getExternalReferenceCode()
						).put(
							_objectRelationshipFieldName,
							parentObjectEntry2.getId()
						).put(
							"dateObjectFieldName", () -> null
						).put(
							"dateTimeObjectFieldName", () -> null
						).build();
					}
				}),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>putAll(
						objectEntryProperties
					).put(
						_objectRelationshipERCObjectFieldName,
						parentObjectEntry2.getExternalReferenceCode()
					).put(
						_objectRelationshipFieldName, parentObjectEntry2.getId()
					).put(
						"dateObjectFieldName", () -> null
					).put(
						"dateTimeObjectFieldName", () -> null
					).build();
				}
			});

		assertEquals(
			_defaultObjectEntryManager.partialUpdateObjectEntry(
				_simpleDTOConverterContext, _objectDefinition2,
				objectEntry1.getId(),
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							_objectRelationshipERCObjectFieldName,
							parentObjectEntry1.getExternalReferenceCode()
						).put(
							_objectRelationshipFieldName,
							parentObjectEntry1.getId()
						).build();
					}
				}),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>putAll(
						objectEntryProperties
					).put(
						_objectRelationshipERCObjectFieldName,
						parentObjectEntry1.getExternalReferenceCode()
					).put(
						_objectRelationshipFieldName, parentObjectEntry1.getId()
					).build();
				}
			});
		assertEquals(
			_defaultObjectEntryManager.partialUpdateObjectEntry(
				_simpleDTOConverterContext, _objectDefinition2,
				objectEntry1.getId(),
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							_objectRelationshipERCObjectFieldName,
							parentObjectEntry2.getExternalReferenceCode()
						).put(
							_objectRelationshipFieldName,
							parentObjectEntry2.getId()
						).build();
					}
				}),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>putAll(
						objectEntryProperties
					).put(
						_objectRelationshipERCObjectFieldName,
						parentObjectEntry2.getExternalReferenceCode()
					).put(
						_objectRelationshipFieldName, parentObjectEntry2.getId()
					).build();
				}
			});

		ObjectEntryFolder objectEntryFolder =
			ObjectEntryFolderTestUtil.addObjectEntryFolder(_group.getGroupId());

		ObjectEntry objectEntry2 = _addObjectEntry(
			_objectDefinition4, objectEntryFolder.getObjectEntryFolderId(),
			_group.getGroupKey(), 1);

		String textObjectFieldValue = RandomTestUtil.randomString();

		assertEquals(
			_defaultObjectEntryManager.partialUpdateObjectEntry(
				_simpleDTOConverterContext, _objectDefinition4,
				objectEntry2.getId(),
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"textObjectFieldName", textObjectFieldValue
						).build();
					}
				}),
			new ObjectEntry() {
				{
					objectEntryFolderId =
						objectEntryFolder.getObjectEntryFolderId();
					properties = HashMapBuilder.<String, Object>put(
						"textObjectFieldName", textObjectFieldValue
					).build();
				}
			});
		assertEquals(
			_defaultObjectEntryManager.partialUpdateObjectEntry(
				_simpleDTOConverterContext, _objectDefinition4,
				objectEntry2.getId(),
				new ObjectEntry() {
					{
						objectEntryFolderId =
							ObjectEntryFolderConstants.
								PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT;
					}
				}),
			new ObjectEntry() {
				{
					objectEntryFolderId =
						ObjectEntryFolderConstants.
							PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT;
					properties = HashMapBuilder.<String, Object>put(
						"textObjectFieldName", textObjectFieldValue
					).build();
				}
			});
	}

	@Test
	public void testPartialUpdateObjectEntryWithAttachmentObjectField()
		throws Exception {

		ObjectDefinition objectDefinition = _addObjectDefinition(
			Collections.singletonList(
				new AttachmentObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"attachmentObjectFieldName"
				).objectFieldSettings(
					Arrays.asList(
						_createObjectFieldSetting(
							ObjectFieldSettingConstants.
								NAME_ACCEPTED_FILE_EXTENSIONS,
							"txt"),
						_createObjectFieldSetting(
							ObjectFieldSettingConstants.NAME_FILE_SOURCE,
							ObjectFieldSettingConstants.
								VALUE_USER_COMPUTER_TO_DOCS_AND_MEDIA),
						_createObjectFieldSetting(
							ObjectFieldSettingConstants.NAME_MAX_FILE_SIZE,
							"100"))
				).build()),
			ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectEntry objectEntry = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, objectDefinition,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"attachmentObjectFieldName",
						_getAttachmentObjectFieldValue()
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		long expectedFileEntryId = _getFileEntryId(objectEntry);

		Role role = _roleLocalService.getRole(
			companyId, RoleConstants.ADMINISTRATOR);

		User user = _addUser();

		_userLocalService.addRoleUser(role.getRoleId(), user);

		objectEntry = _defaultObjectEntryManager.partialUpdateObjectEntry(
			_simpleDTOConverterContext, objectDefinition, objectEntry.getId(),
			new ObjectEntry() {
				{
					properties = Collections.emptyMap();
				}
			});

		Assert.assertEquals(expectedFileEntryId, _getFileEntryId(objectEntry));

		objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);
	}

	@Test
	public void testPartialUpdateObjectEntryWithLocalizedAttachmentObjectField()
		throws Exception {

		ObjectDefinition objectDefinition = _addObjectDefinition(
			Collections.singletonList(
				new AttachmentObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap("localizedAttachment")
				).localized(
					true
				).name(
					"localizedAttachment"
				).objectFieldSettings(
					Arrays.asList(
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.
								NAME_ACCEPTED_FILE_EXTENSIONS
						).value(
							"txt"
						).build(),
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.NAME_FILE_SOURCE
						).value(
							ObjectFieldSettingConstants.
								VALUE_USER_COMPUTER_TO_DOCS_AND_MEDIA
						).build(),
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.NAME_MAX_FILE_SIZE
						).value(
							"100"
						).build())
				).build()));

		long tempFileEntryId1 = _addTempFileEntry(
			objectDefinition.getPortletId(), StringUtil.randomString());

		ObjectEntry objectEntry = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, objectDefinition,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"localizedAttachment_i18n",
						HashMapBuilder.put(
							"en_US", tempFileEntryId1
						).put(
							"pt_BR", tempFileEntryId1
						).build()
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		AssertUtils.assertFailure(
			NoSuchFileEntryException.class,
			StringBundler.concat(
				"No FileEntry exists with the key {fileEntryId=",
				tempFileEntryId1, "}"),
			() -> _dlAppLocalService.getFileEntry(tempFileEntryId1));

		FileEntry fileEntry1 = (FileEntry)_getLocalizedPropertyValue(
			"en_US", objectEntry, "localizedAttachment");

		Assert.assertNotNull(
			_dlAppLocalService.getFileEntry(fileEntry1.getId()));

		long tempFileEntryId2 = _addTempFileEntry(
			objectDefinition.getPortletId(), StringUtil.randomString());

		objectEntry = _defaultObjectEntryManager.partialUpdateObjectEntry(
			_simpleDTOConverterContext, objectDefinition, objectEntry.getId(),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"localizedAttachment_i18n",
						HashMapBuilder.put(
							"en_US", fileEntry1.getId()
						).put(
							"pt_BR", tempFileEntryId2
						).build()
					).build();
				}
			});

		AssertUtils.assertFailure(
			NoSuchFileEntryException.class,
			StringBundler.concat(
				"No FileEntry exists with the key {fileEntryId=",
				tempFileEntryId2, "}"),
			() -> _dlAppLocalService.getFileEntry(tempFileEntryId2));

		Assert.assertNotNull(
			_dlAppLocalService.getFileEntry(fileEntry1.getId()));

		FileEntry fileEntry2 = (FileEntry)_getLocalizedPropertyValue(
			"pt_BR", objectEntry, "localizedAttachment");

		Assert.assertNotNull(
			_dlAppLocalService.getFileEntry(fileEntry2.getId()));

		objectEntry = _defaultObjectEntryManager.partialUpdateObjectEntry(
			_simpleDTOConverterContext, objectDefinition, objectEntry.getId(),
			new ObjectEntry() {
				{
					properties = Collections.emptyMap();
				}
			});

		Assert.assertNotNull(
			_dlAppLocalService.getFileEntry(fileEntry1.getId()));
		Assert.assertNotNull(
			_dlAppLocalService.getFileEntry(fileEntry2.getId()));

		objectEntry = _defaultObjectEntryManager.partialUpdateObjectEntry(
			_simpleDTOConverterContext, objectDefinition, objectEntry.getId(),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"localizedAttachment_i18n",
						HashMapBuilder.put(
							"en_US", 0L
						).put(
							"pt_BR", fileEntry2.getId()
						).build()
					).build();
				}
			});

		AssertUtils.assertFailure(
			NoSuchFileEntryException.class,
			StringBundler.concat(
				"No FileEntry exists with the key {fileEntryId=",
				fileEntry1.getId(), "}"),
			() -> _dlAppLocalService.getFileEntry(fileEntry1.getId()));
		Assert.assertNotNull(
			_dlAppLocalService.getFileEntry(fileEntry2.getId()));

		_defaultObjectEntryManager.deleteObjectEntry(
			objectDefinition, objectEntry.getId());

		AssertUtils.assertFailure(
			NoSuchFileEntryException.class,
			StringBundler.concat(
				"No FileEntry exists with the key {fileEntryId=",
				fileEntry2.getId(), "}"),
			() -> _dlAppLocalService.getFileEntry(fileEntry2.getId()));

		objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);
	}

	@FeatureFlag("LPD-108620")
	@Test
	public void testPartialUpdateObjectEntryWithNestedObjectEntry()
		throws Exception {

		ObjectDefinition parentObjectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		ObjectEntry parentObjectEntry =
			_defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, parentObjectDefinition,
				new ObjectEntry() {
					{
						properties = new HashMap<>();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectDefinition childObjectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		ObjectEntry childObjectEntry1 =
			_defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, childObjectDefinition,
				new ObjectEntry() {
					{
						properties = new HashMap<>();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY);
		ObjectEntry childObjectEntry2 =
			_defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, childObjectDefinition,
				new ObjectEntry() {
					{
						properties = new HashMap<>();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectRelationship objectRelationship =
			ObjectRelationshipTestUtil.addObjectRelationship(
				ObjectRelationshipConstants.DELETION_TYPE_DISASSOCIATE,
				parentObjectDefinition, childObjectDefinition,
				TestPropsValues.getUserId(),
				ObjectRelationshipConstants.TYPE_ONE_TO_ONE);

		_defaultObjectEntryManager.partialUpdateObjectEntry(
			_simpleDTOConverterContext, parentObjectDefinition,
			parentObjectEntry.getId(),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						objectRelationship.getName(),
						HashMapBuilder.<String, Object>put(
							"externalReferenceCode",
							childObjectEntry1.getExternalReferenceCode()
						).build()
					).build();
				}
			});

		ObjectField objectField = objectFieldLocalService.getObjectField(
			objectRelationship.getObjectFieldId2());

		Assert.assertEquals(
			GetterUtil.getLong(parentObjectEntry.getId()),
			MapUtil.getLong(
				_objectEntryLocalService.getValues(childObjectEntry1.getId()),
				objectField.getName()));

		_defaultObjectEntryManager.partialUpdateObjectEntry(
			_simpleDTOConverterContext, parentObjectDefinition,
			parentObjectEntry.getId(),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						objectRelationship.getName(),
						HashMapBuilder.<String, Object>put(
							"externalReferenceCode",
							childObjectEntry2.getExternalReferenceCode()
						).build()
					).build();
				}
			});

		Assert.assertEquals(
			0,
			MapUtil.getLong(
				_objectEntryLocalService.getValues(childObjectEntry1.getId()),
				objectField.getName()));
		Assert.assertEquals(
			GetterUtil.getLong(parentObjectEntry.getId()),
			MapUtil.getLong(
				_objectEntryLocalService.getValues(childObjectEntry2.getId()),
				objectField.getName()));

		_defaultObjectEntryManager.partialUpdateObjectEntry(
			_simpleDTOConverterContext, parentObjectDefinition,
			parentObjectEntry.getId(),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						objectRelationship.getName(), new HashMap<>()
					).build();
				}
			});

		Assert.assertEquals(
			0,
			MapUtil.getLong(
				_objectEntryLocalService.getValues(childObjectEntry1.getId()),
				objectField.getName()));
		Assert.assertEquals(
			0,
			MapUtil.getLong(
				_objectEntryLocalService.getValues(childObjectEntry2.getId()),
				objectField.getName()));
	}

	@Test
	public void testPartialUpdateObjectEntryWithNestedObjectEntryObjectAction()
		throws Exception {

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Arrays.asList(
					new TextObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"textObjectField"
					).build(),
					new TextObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"untouchedTextObjectField"
					).build()),
				false);

		String predefinedValue = RandomTestUtil.randomString();

		_addObjectAction(
			objectDefinition,
			ObjectActionExecutorConstants.KEY_UPDATE_OBJECT_ENTRY,
			ObjectActionTriggerConstants.KEY_ON_AFTER_UPDATE,
			UnicodePropertiesBuilder.create(
				true
			).put(
				"objectDefinitionId",
				String.valueOf(objectDefinition.getObjectDefinitionId())
			).put(
				"predefinedValues",
				JSONUtil.putAll(
					JSONUtil.put(
						"inputAsValue", true
					).put(
						"name", "textObjectField"
					).put(
						"value", predefinedValue
					)
				).toString()
			).build());

		ObjectRelationship objectRelationship =
			ObjectRelationshipTestUtil.addObjectRelationship(
				ObjectRelationshipConstants.DELETION_TYPE_CASCADE,
				_objectDefinition1, objectDefinition,
				TestPropsValues.getUserId(),
				ObjectRelationshipConstants.TYPE_MANY_TO_MANY);

		String untouchedValue = RandomTestUtil.randomString();

		ObjectEntry relatedObjectEntry =
			_defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, objectDefinition,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"textObjectField", RandomTestUtil.randomString()
						).put(
							"untouchedTextObjectField", untouchedValue
						).build();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectEntry objectEntry = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, _objectDefinition1,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"textObjectFieldName", RandomTestUtil.randomString()
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		_defaultObjectEntryManager.partialUpdateObjectEntry(
			_simpleDTOConverterContext, _objectDefinition1, objectEntry.getId(),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						objectRelationship.getName(),
						Collections.singletonList(
							HashMapBuilder.<String, Object>put(
								"externalReferenceCode",
								relatedObjectEntry.getExternalReferenceCode()
							).build())
					).build();
				}
			});

		ObjectEntry updatedRelatedObjectEntry =
			_defaultObjectEntryManager.getObjectEntry(
				_simpleDTOConverterContext, objectDefinition,
				relatedObjectEntry.getId());

		Assert.assertEquals(
			predefinedValue,
			MapUtil.getString(
				updatedRelatedObjectEntry.getProperties(), "textObjectField"));
		Assert.assertEquals(
			untouchedValue,
			MapUtil.getString(
				updatedRelatedObjectEntry.getProperties(),
				"untouchedTextObjectField"));

		objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);
	}

	@Test
	public void testPartialUpdateObjectEntryWithPortletImportInProcess()
		throws Exception {

		_testUpdateObjectEntryWithPortletImportInProcess(
			(objectDefinition, objectEntryId, objectEntry) ->
				_defaultObjectEntryManager.partialUpdateObjectEntry(
					_simpleDTOConverterContext, objectDefinition, objectEntryId,
					objectEntry));
	}

	@Test
	public void testPartialUpdateObjectEntryWithReadOnlyFields()
		throws Exception {

		ObjectEntry objectEntry = _defaultObjectEntryManager.addObjectEntry(
			dtoConverterContext, _objectDefinition2,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"attachmentObjectFieldName",
						_getAttachmentObjectFieldValue()
					).put(
						"picklistObjectFieldName", _addListTypeEntry()
					).put(
						"textObjectFieldName", "Foo"
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		Object value1 = objectEntry.getPropertyValue(
			"attachmentObjectFieldName");
		Object value2 = objectEntry.getPropertyValue("picklistObjectFieldName");

		objectEntry = _defaultObjectEntryManager.updateObjectEntry(
			TestPropsValues.getCompanyId(), dtoConverterContext,
			objectEntry.getExternalReferenceCode(), _objectDefinition2,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.put(
						"attachmentObjectFieldName", value1
					).put(
						"picklistObjectFieldName", value2
					).put(
						"textObjectFieldName", "Edited"
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		Assert.assertEquals(
			"Edited", objectEntry.getPropertyValue("textObjectFieldName"));
	}

	@Test
	public void testPartialUpdateObjectEntryWithRequiredObjectField()
		throws Exception {

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Arrays.asList(
					new TextObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"requiredTextObjectField"
					).required(
						true
					).build(),
					new TextObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"textObjectField"
					).build()),
				false);

		String requiredTextObjectFieldValue = RandomTestUtil.randomString();

		ObjectEntry objectEntry = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, objectDefinition,
			new ObjectEntry() {
				{
					displayDate = RandomTestUtil.nextDate();
					properties = HashMapBuilder.<String, Object>put(
						"requiredTextObjectField", requiredTextObjectFieldValue
					).put(
						"textObjectField", RandomTestUtil.randomString()
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		String textObjectFieldValue = RandomTestUtil.randomString();

		ObjectEntry updatedObjectEntry =
			_defaultObjectEntryManager.partialUpdateObjectEntry(
				_simpleDTOConverterContext, objectDefinition,
				objectEntry.getId(),
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"textObjectField", textObjectFieldValue
						).build();
					}
				});

		Assert.assertNotNull(objectEntry.getDisplayDate());
		Assert.assertEquals(
			objectEntry.getDisplayDate(), updatedObjectEntry.getDisplayDate());
		Assert.assertEquals(
			requiredTextObjectFieldValue,
			MapUtil.getString(
				updatedObjectEntry.getProperties(), "requiredTextObjectField"));
		Assert.assertEquals(
			textObjectFieldValue,
			MapUtil.getString(
				updatedObjectEntry.getProperties(), "textObjectField"));

		objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);
	}

	@Test
	public void testRestoreObjectEntryByVersion() throws Exception {

		// Company scope

		_enableObjectEntryVersioning();

		ObjectEntry objectEntry1 = _addObjectEntry(
			_objectDefinition1,
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null, 1);

		_updateObjectEntryVersion(_objectDefinition1, objectEntry1, 2);

		assertEquals(
			_defaultObjectEntryManager.restoreObjectEntryByVersion(
				dtoConverterContext, objectEntry1.getExternalReferenceCode(),
				_objectDefinition1, null, 1),
			new ObjectEntry() {
				{
					setExternalReferenceCode(
						objectEntry1::getExternalReferenceCode);
					setKeywords(objectEntry1::getKeywords);
					setProperties(objectEntry1::getProperties);
					setSystemProperties(
						() -> new SystemProperties() {
							{
								setVersion(
									() -> new Version() {
										{
											number = 3;
										}
									});
							}
						});
				}
			});

		// Immutable object field

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Arrays.asList(
					new TextObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"immutableTextObjectFieldName"
					).readOnly(
						ObjectFieldConstants.READ_ONLY_TRUE
					).required(
						true
					).build(),
					new TextObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"textObjectFieldName"
					).build()));

		objectDefinition.setEnableObjectEntryVersioning(true);

		objectDefinition = objectDefinitionLocalService.updateObjectDefinition(
			objectDefinition);

		String immutableTextValue = RandomTestUtil.randomString();
		String textValue = RandomTestUtil.randomString();

		ObjectEntry objectEntry2 = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, objectDefinition,
			new ObjectEntry() {
				{
					externalReferenceCode = RandomTestUtil.randomString();
					properties = HashMapBuilder.<String, Object>put(
						"immutableTextObjectFieldName", immutableTextValue
					).put(
						"textObjectFieldName", textValue
					).build();
				}
			},
			null);

		_defaultObjectEntryManager.updateObjectEntry(
			TestPropsValues.getCompanyId(),
			_createDTOConverterContext(adminUser),
			objectEntry2.getExternalReferenceCode(), objectDefinition,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"immutableTextObjectFieldName", immutableTextValue
					).put(
						"textObjectFieldName", RandomTestUtil.randomString()
					).build();
				}
			},
			null);

		ObjectEntry restoredObjectEntry =
			_defaultObjectEntryManager.restoreObjectEntryByVersion(
				dtoConverterContext, objectEntry2.getExternalReferenceCode(),
				objectDefinition, null, 1);

		Map<String, Object> properties = restoredObjectEntry.getProperties();

		Assert.assertEquals(
			immutableTextValue, properties.get("immutableTextObjectFieldName"));
		Assert.assertEquals(textValue, properties.get("textObjectFieldName"));

		objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);

		// Site scope

		ObjectEntry objectEntry3 = _addObjectEntry(
			_objectDefinition4,
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			_group.getGroupKey(), 1);

		_updateObjectEntryVersion(_objectDefinition4, objectEntry3, 2);

		assertEquals(
			_defaultObjectEntryManager.restoreObjectEntryByVersion(
				dtoConverterContext, objectEntry3.getExternalReferenceCode(),
				_objectDefinition4, _group.getGroupKey(), 1),
			new ObjectEntry() {
				{
					setExternalReferenceCode(
						objectEntry3::getExternalReferenceCode);
					setKeywords(objectEntry3::getKeywords);
					setProperties(objectEntry3::getProperties);
					setScopeKey(objectEntry3::getScopeKey);
					setSystemProperties(
						() -> new SystemProperties() {
							{
								setVersion(
									() -> new Version() {
										{
											number = 3;
										}
									});
							}
						});
				}
			});

		// Status in trash

		_assertFailureWithStatusInTrash(
			objectEntryExternalReferenceCode ->
				_defaultObjectEntryManager.restoreObjectEntryByVersion(
					dtoConverterContext, objectEntryExternalReferenceCode,
					_objectDefinition4, _group.getGroupKey(), 1));
	}

	@FeatureFlag("LPD-116183")
	@Test
	public void testRestoreObjectEntryByVersionWithHierarchy()
		throws Exception {

		List<ObjectField> objectFields = Collections.singletonList(
			new TextObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"textObjectFieldName"
			).build());

		ObjectDefinition objectDefinitionA =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				false, false, true, objectFields,
				ObjectDefinitionConstants.SCOPE_COMPANY);
		ObjectDefinition objectDefinitionAA =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				false, false, true, objectFields,
				ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectRelationship objectRelationshipA_AA = TreeTestUtil.bind(
			objectDefinitionA.getObjectDefinitionId(),
			objectDefinitionAA.getObjectDefinitionId(),
			_objectRelationshipLocalService);

		ObjectDefinition objectDefinitionAAA =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				false, false, true, objectFields,
				ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectRelationship objectRelationshipAA_AAA = TreeTestUtil.bind(
			objectDefinitionAA.getObjectDefinitionId(),
			objectDefinitionAAA.getObjectDefinitionId(),
			_objectRelationshipLocalService);

		objectDefinitionA = objectDefinitionLocalService.getObjectDefinition(
			objectDefinitionA.getObjectDefinitionId());

		ObjectEntry objectEntry = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, objectDefinitionA,
			new ObjectEntry() {
				{
					externalReferenceCode = "A1";
					properties = HashMapBuilder.<String, Object>put(
						"textObjectFieldName", "textObjectFieldValue1"
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		_defaultObjectEntryManager.updateObjectEntry(
			_simpleDTOConverterContext, objectDefinitionA, objectEntry.getId(),
			new ObjectEntry() {
				{
					externalReferenceCode = "A1";
					properties = HashMapBuilder.<String, Object>put(
						"textObjectFieldName", "textObjectFieldValue1"
					).put(
						objectRelationshipA_AA.getName(),
						Arrays.asList(
							HashMapBuilder.<String, Object>put(
								"externalReferenceCode", "AA1"
							).put(
								"textObjectFieldName", "textObjectFieldValue1"
							).put(
								objectRelationshipAA_AAA.getName(),
								Collections.singletonList(
									HashMapBuilder.<String, Object>put(
										"externalReferenceCode", "AAA1"
									).put(
										"textObjectFieldName",
										"textObjectFieldValue1"
									).build())
							).build(),
							HashMapBuilder.<String, Object>put(
								"externalReferenceCode", "AA2"
							).put(
								"textObjectFieldName", "textObjectFieldValue1"
							).build())
					).build();
				}
			});

		_defaultObjectEntryManager.updateObjectEntry(
			_simpleDTOConverterContext, objectDefinitionA, objectEntry.getId(),
			new ObjectEntry() {
				{
					externalReferenceCode = "A1";
					properties = HashMapBuilder.<String, Object>put(
						"textObjectFieldName", "textObjectFieldValue2"
					).put(
						objectRelationshipA_AA.getName(),
						Arrays.asList(
							HashMapBuilder.<String, Object>put(
								"externalReferenceCode", "AA1"
							).put(
								"textObjectFieldName", "textObjectFieldValue2"
							).put(
								objectRelationshipAA_AAA.getName(),
								Collections.singletonList(
									HashMapBuilder.<String, Object>put(
										"externalReferenceCode", "AAA1"
									).put(
										"textObjectFieldName",
										"textObjectFieldValue2"
									).build())
							).build(),
							HashMapBuilder.<String, Object>put(
								"externalReferenceCode", "AA3"
							).put(
								"textObjectFieldName", "textObjectFieldValue2"
							).build())
					).build();
				}
			});

		_defaultObjectEntryManager.restoreObjectEntryByVersion(
			_simpleDTOConverterContext, "A1", objectDefinitionA, null, 2);

		TreeTestUtil.assertRootObjectEntryVersion(
			JSONUtil.put(
				"externalReferenceCode", "A1"
			).put(
				"properties",
				JSONUtil.put(
					"textObjectFieldName", "textObjectFieldValue1"
				).put(
					objectRelationshipA_AA.getName(),
					JSONUtil.putAll(
						JSONUtil.put(
							"externalReferenceCode", "AA1"
						).put(
							"properties",
							JSONUtil.put(
								"textObjectFieldName", "textObjectFieldValue1"
							).put(
								objectRelationshipAA_AAA.getName(),
								JSONUtil.putAll(
									JSONUtil.put(
										"externalReferenceCode", "AAA1"
									).put(
										"properties",
										JSONUtil.put(
											"textObjectFieldName",
											"textObjectFieldValue1")
									))
							)
						),
						JSONUtil.put(
							"externalReferenceCode", "AA2"
						).put(
							"properties",
							JSONUtil.put(
								"textObjectFieldName", "textObjectFieldValue1")
						))
				)
			),
			4, 4, objectEntry.getId(), _objectEntryVersionLocalService);

		_defaultObjectEntryManager.restoreObjectEntryByVersion(
			_simpleDTOConverterContext, "A1", objectDefinitionA, null, 1);

		TreeTestUtil.assertRootObjectEntryVersion(
			JSONUtil.put(
				"externalReferenceCode", "A1"
			).put(
				"properties",
				JSONUtil.put(
					"textObjectFieldName", "textObjectFieldValue1"
				).put(
					objectRelationshipA_AA.getName(), JSONUtil.putAll()
				)
			),
			5, 5, objectEntry.getId(), _objectEntryVersionLocalService);

		TreeTestUtil.deleteObjectDefinitionHierarchy(
			objectDefinitionLocalService,
			new String[] {
				objectDefinitionA.getName(), objectDefinitionAA.getName(),
				objectDefinitionAAA.getName()
			},
			_objectEntryLocalService, _objectRelationshipLocalService);
	}

	@FeatureFlag("LPD-116183")
	@Test
	public void testRestoreObjectEntryByVersionWithHierarchyAndAttachmentObjectFields()
		throws Exception {

		ObjectDefinition objectDefinitionA =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				false, false, true,
				Collections.singletonList(
					new TextObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"textObjectFieldName"
					).build()),
				ObjectDefinitionConstants.SCOPE_COMPANY);
		ObjectDefinition objectDefinitionAA =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				false, false, true,
				Arrays.asList(
					new AttachmentObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"attachmentObjectFieldName"
					).objectFieldSettings(
						Arrays.asList(
							_createObjectFieldSetting(
								ObjectFieldSettingConstants.
									NAME_ACCEPTED_FILE_EXTENSIONS,
								"txt"),
							_createObjectFieldSetting(
								ObjectFieldSettingConstants.NAME_FILE_SOURCE,
								ObjectFieldSettingConstants.
									VALUE_USER_COMPUTER_TO_DOCS_AND_MEDIA),
							_createObjectFieldSetting(
								ObjectFieldSettingConstants.NAME_MAX_FILE_SIZE,
								"100"))
					).build(),
					new AttachmentObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).localized(
						true
					).name(
						"localizedAttachmentObjectFieldName"
					).objectFieldSettings(
						Arrays.asList(
							_createObjectFieldSetting(
								ObjectFieldSettingConstants.
									NAME_ACCEPTED_FILE_EXTENSIONS,
								"txt"),
							_createObjectFieldSetting(
								ObjectFieldSettingConstants.NAME_FILE_SOURCE,
								ObjectFieldSettingConstants.
									VALUE_USER_COMPUTER_TO_DOCS_AND_MEDIA),
							_createObjectFieldSetting(
								ObjectFieldSettingConstants.NAME_MAX_FILE_SIZE,
								"100"))
					).build()),
				ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectRelationship objectRelationshipA_AA = TreeTestUtil.bind(
			objectDefinitionA.getObjectDefinitionId(),
			objectDefinitionAA.getObjectDefinitionId(),
			_objectRelationshipLocalService);

		objectDefinitionA = objectDefinitionLocalService.getObjectDefinition(
			objectDefinitionA.getObjectDefinitionId());

		ObjectEntry objectEntry = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, objectDefinitionA,
			new ObjectEntry() {
				{
					externalReferenceCode = "A1";
					properties = HashMapBuilder.<String, Object>put(
						"textObjectFieldName", "textObjectFieldValue"
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		_defaultObjectEntryManager.updateObjectEntry(
			_simpleDTOConverterContext, objectDefinitionA, objectEntry.getId(),
			new ObjectEntry() {
				{
					externalReferenceCode = "A1";
					properties = HashMapBuilder.<String, Object>put(
						"textObjectFieldName", "textObjectFieldValue"
					).put(
						objectRelationshipA_AA.getName(),
						Arrays.asList(
							HashMapBuilder.<String, Object>put(
								"attachmentObjectFieldName",
								_addTempFileEntry(
									objectDefinitionAA.getPortletId(),
									RandomTestUtil.randomString())
							).put(
								"externalReferenceCode", "AA1"
							).put(
								"localizedAttachmentObjectFieldName_i18n",
								HashMapBuilder.<String, Object>put(
									"en_US",
									_addTempFileEntry(
										objectDefinitionAA.getPortletId(),
										RandomTestUtil.randomString())
								).build()
							).build(),
							HashMapBuilder.<String, Object>put(
								"attachmentObjectFieldName",
								_addTempFileEntry(
									objectDefinitionAA.getPortletId(),
									RandomTestUtil.randomString())
							).put(
								"externalReferenceCode", "AA2"
							).put(
								"localizedAttachmentObjectFieldName_i18n",
								HashMapBuilder.<String, Object>put(
									"en_US",
									_addTempFileEntry(
										objectDefinitionAA.getPortletId(),
										RandomTestUtil.randomString())
								).build()
							).build())
					).build();
				}
			});

		Map<String, Serializable> values = _getValues(
			"AA2", objectDefinitionAA);

		_defaultObjectEntryManager.updateObjectEntry(
			_simpleDTOConverterContext, objectDefinitionA, objectEntry.getId(),
			new ObjectEntry() {
				{
					externalReferenceCode = "A1";
					properties = HashMapBuilder.<String, Object>put(
						"textObjectFieldName", "textObjectFieldValue"
					).put(
						objectRelationshipA_AA.getName(),
						Collections.singletonList(
							HashMapBuilder.<String, Object>put(
								"attachmentObjectFieldName",
								_addTempFileEntry(
									objectDefinitionAA.getPortletId(),
									RandomTestUtil.randomString())
							).put(
								"externalReferenceCode", "AA2"
							).put(
								"localizedAttachmentObjectFieldName_i18n",
								HashMapBuilder.<String, Object>put(
									"en_US",
									_addTempFileEntry(
										objectDefinitionAA.getPortletId(),
										RandomTestUtil.randomString())
								).build()
							).build())
					).build();
				}
			});

		_defaultObjectEntryManager.restoreObjectEntryByVersion(
			_simpleDTOConverterContext, "A1", objectDefinitionA, null, 2);

		TreeTestUtil.assertRootObjectEntryVersion(
			JSONUtil.put(
				"externalReferenceCode", "A1"
			).put(
				"properties",
				JSONUtil.put(
					"textObjectFieldName", "textObjectFieldValue"
				).put(
					objectRelationshipA_AA.getName(),
					JSONUtil.putAll(
						JSONUtil.put("externalReferenceCode", "AA1"),
						JSONUtil.put("externalReferenceCode", "AA2"))
				)
			),
			4, 4, objectEntry.getId(), _objectEntryVersionLocalService);

		Map<String, Serializable> restoredValues = _getValues(
			"AA1", objectDefinitionAA);

		Assert.assertEquals(
			0L, restoredValues.get("attachmentObjectFieldName"));

		Map<String, Serializable> localizedValues =
			(Map<String, Serializable>)restoredValues.get(
				"localizedAttachmentObjectFieldName_i18n");

		Assert.assertNull(localizedValues.get("en_US"));

		restoredValues = _getValues("AA2", objectDefinitionAA);

		Assert.assertEquals(
			values.get("attachmentObjectFieldName"),
			restoredValues.get("attachmentObjectFieldName"));
		Assert.assertEquals(
			values.get("localizedAttachmentObjectFieldName_i18n"),
			restoredValues.get("localizedAttachmentObjectFieldName_i18n"));

		TreeTestUtil.deleteObjectDefinitionHierarchy(
			objectDefinitionLocalService,
			new String[] {
				objectDefinitionA.getName(), objectDefinitionAA.getName()
			},
			_objectEntryLocalService, _objectRelationshipLocalService);
	}

	@Test
	public void testRestoreObjectEntryFromTrash() throws Exception {
		_enableObjectEntryVersioning();

		ObjectEntry objectEntry = _addObjectEntry(
			_objectDefinition6,
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			String.valueOf(_depotEntry.getGroupId()), 1);

		_updateObjectEntryVersion(_objectDefinition6, objectEntry, 2);

		_defaultObjectEntryManager.deleteObjectEntry(
			_objectDefinition6, objectEntry.getId());

		_assertActions(
			ListUtil.fromArray("delete", "restore"), null, _objectDefinition6,
			objectEntry.getId());

		objectEntry = _defaultObjectEntryManager.restoreObjectEntry(
			dtoConverterContext, objectEntry.getExternalReferenceCode(),
			_objectDefinition6, String.valueOf(_depotEntry.getGroupId()));

		_assertActions(
			ListUtil.fromArray("delete"), ListUtil.fromArray("restore"),
			_objectDefinition6, objectEntry.getId());

		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_APPROVED, objectEntry);
		_assertObjectEntryVersions(
			2, WorkflowConstants.STATUS_APPROVED, objectEntry);

		_assertObjectEntriesSize3(
			_objectDefinition6, String.valueOf(_depotEntry.getGroupId()), 1);
	}

	@Test
	public void testSearchObjectEntriesWithAccountEntryRestricted()
		throws Exception {

		AccountEntry accountEntry1 = _addAccountEntry();

		_objectEntryLocalService.addObjectEntry(
			0, adminUser.getUserId(),
			_objectDefinition3.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				"r_oneToManyRelationshipName1_accountEntryId",
				accountEntry1.getAccountEntryId()
			).put(
				"textObjectFieldName1", "Able"
			).put(
				"textObjectFieldName2", "Baker"
			).build(),
			ServiceContextTestUtil.getServiceContext());

		AccountEntry accountEntry2 = _addAccountEntry();

		_objectEntryLocalService.addObjectEntry(
			0, adminUser.getUserId(),
			_objectDefinition3.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				"r_oneToManyRelationshipName1_accountEntryId",
				accountEntry2.getAccountEntryId()
			).put(
				"textObjectFieldName1", "Charlie"
			).put(
				"textObjectFieldName2", "Delta"
			).build(),
			ServiceContextTestUtil.getServiceContext());

		_assignAccountEntryRole(accountEntry1, _buyerRole, _addUser());

		_user = _addUser();

		_assignAccountEntryRole(accountEntry2, _buyerRole, _user);

		_assertObjectEntriesSize1(_objectDefinition3, "Able", 0);
		_assertObjectEntriesSize1(_objectDefinition3, "Baker", 0);
		_assertObjectEntriesSize1(_objectDefinition3, "Charlie", 1);
		_assertObjectEntriesSize1(_objectDefinition3, "Delta", 1);
	}

	@Test
	public void testSubscribeObjectEntry() throws Exception {
		ObjectDefinition objectDefinition = _addObjectDefinition(
			true,
			Collections.singletonList(
				new TextObjectFieldBuilder(
				).labelMap(
					RandomTestUtil.randomLocaleStringMap()
				).name(
					"textObjectFieldName"
				).build()),
			ObjectDefinitionConstants.SCOPE_SITE);
		ObjectEntryFolder objectEntryFolder =
			ObjectEntryFolderTestUtil.addObjectEntryFolder(_group.getGroupId());

		ObjectEntry objectEntry1 = _addObjectEntry(
			objectDefinition,
			new ObjectEntry() {
				{
					objectEntryFolderExternalReferenceCode =
						objectEntryFolder.getExternalReferenceCode();
					properties = Collections.emptyMap();
				}
			},
			_group.getGroupKey());
		ObjectEntry objectEntry2 = _addObjectEntry(
			objectDefinition,
			new ObjectEntry() {
				{
					objectEntryFolderExternalReferenceCode =
						objectEntryFolder.getExternalReferenceCode();
					properties = Collections.emptyMap();
				}
			},
			_group.getGroupKey());

		_objectEntryFolderLocalService.subscribeObjectEntryFolder(
			adminUser.getUserId(), _group.getGroupId(),
			objectEntryFolder.getObjectEntryFolderId());

		_assertActions(
			null, ListUtil.fromArray("subscribe", "unsubscribe"),
			objectDefinition, objectEntry1.getId());
		_assertActions(
			null, ListUtil.fromArray("subscribe", "unsubscribe"),
			objectDefinition, objectEntry2.getId());

		_objectEntryFolderLocalService.unsubscribeObjectEntryFolder(
			adminUser.getUserId(), _group.getGroupId(),
			objectEntryFolder.getObjectEntryFolderId());

		_assertActions(
			ListUtil.fromArray("subscribe"), ListUtil.fromArray("unsubscribe"),
			objectDefinition, objectEntry1.getId());
		_assertActions(
			ListUtil.fromArray("subscribe"), ListUtil.fromArray("unsubscribe"),
			objectDefinition, objectEntry2.getId());

		_defaultObjectEntryManager.subscribeObjectEntry(
			objectEntry1.getExternalReferenceCode(), objectDefinition,
			objectEntry1.getScopeKey());
		_defaultObjectEntryManager.subscribeObjectEntry(
			objectEntry2.getExternalReferenceCode(), objectDefinition,
			objectEntry2.getScopeKey());

		_assertActions(
			ListUtil.fromArray("unsubscribe"), ListUtil.fromArray("subscribe"),
			objectDefinition, objectEntry1.getId());
		_assertActions(
			ListUtil.fromArray("unsubscribe"), ListUtil.fromArray("subscribe"),
			objectDefinition, objectEntry2.getId());

		Assert.assertTrue(
			_subscriptionLocalService.isSubscribed(
				objectDefinition.getCompanyId(), adminUser.getUserId(),
				objectDefinition.getClassName(), objectEntry1.getId()));
		Assert.assertTrue(
			_subscriptionLocalService.isSubscribed(
				objectDefinition.getCompanyId(), adminUser.getUserId(),
				objectDefinition.getClassName(), objectEntry2.getId()));

		_user = _addUser();

		Role role = _addRoleUser(
			new String[] {ActionKeys.VIEW}, objectDefinition, _user);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(),
				" must have SUBSCRIBE permission for ",
				objectDefinition.getClassName(), StringPool.SPACE,
				objectEntry1.getId()),
			() -> _defaultObjectEntryManager.subscribeObjectEntry(
				objectEntry1.getExternalReferenceCode(), objectDefinition,
				objectEntry1.getScopeKey()));

		_resourcePermissionLocalService.addResourcePermission(
			companyId, objectDefinition.getClassName(),
			ResourceConstants.SCOPE_COMPANY, String.valueOf(companyId),
			role.getRoleId(), ActionKeys.SUBSCRIBE);

		_defaultObjectEntryManager.subscribeObjectEntry(
			objectEntry1.getExternalReferenceCode(), objectDefinition,
			objectEntry1.getScopeKey());
		_defaultObjectEntryManager.subscribeObjectEntry(
			objectEntry2.getExternalReferenceCode(), objectDefinition,
			objectEntry2.getScopeKey());

		Assert.assertTrue(
			_subscriptionLocalService.isSubscribed(
				objectDefinition.getCompanyId(), _user.getUserId(),
				objectDefinition.getClassName(), objectEntry1.getId()));
		Assert.assertTrue(
			_subscriptionLocalService.isSubscribed(
				objectDefinition.getCompanyId(), _user.getUserId(),
				objectDefinition.getClassName(), objectEntry2.getId()));

		_objectEntryLocalService.deleteObjectEntry(objectEntry1.getId());

		Assert.assertFalse(
			_subscriptionLocalService.isSubscribed(
				objectDefinition.getCompanyId(), adminUser.getUserId(),
				objectDefinition.getClassName(), objectEntry1.getId()));
		Assert.assertFalse(
			_subscriptionLocalService.isSubscribed(
				objectDefinition.getCompanyId(), _user.getUserId(),
				objectDefinition.getClassName(), objectEntry1.getId()));
		Assert.assertTrue(
			_subscriptionLocalService.isSubscribed(
				objectDefinition.getCompanyId(), adminUser.getUserId(),
				objectDefinition.getClassName(), objectEntry2.getId()));
		Assert.assertTrue(
			_subscriptionLocalService.isSubscribed(
				objectDefinition.getCompanyId(), _user.getUserId(),
				objectDefinition.getClassName(), objectEntry2.getId()));

		objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);

		Assert.assertFalse(
			_subscriptionLocalService.isSubscribed(
				objectDefinition.getCompanyId(), adminUser.getUserId(),
				objectDefinition.getClassName(), objectEntry2.getId()));
		Assert.assertFalse(
			_subscriptionLocalService.isSubscribed(
				objectDefinition.getCompanyId(), _user.getUserId(),
				objectDefinition.getClassName(), objectEntry2.getId()));
	}

	@Test
	public void testSubscribeObjectEntryWithHierarchy() throws Exception {
		ObjectDefinition objectDefinitionA = _addObjectDefinition(
			true,
			List.of(
				new TextObjectFieldBuilder(
				).labelMap(
					RandomTestUtil.randomLocaleStringMap()
				).name(
					"textObjectFieldName"
				).build()),
			ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectEntry objectEntryA = _addObjectEntry(objectDefinitionA, Map.of());

		_defaultObjectEntryManager.subscribeObjectEntry(
			objectEntryA.getExternalReferenceCode(), objectDefinitionA,
			objectEntryA.getScopeKey());

		Assert.assertTrue(
			_subscriptionLocalService.isSubscribed(
				objectDefinitionA.getCompanyId(), adminUser.getUserId(),
				objectDefinitionA.getClassName(), objectEntryA.getId()));

		_defaultObjectEntryManager.unsubscribeObjectEntry(
			objectEntryA.getExternalReferenceCode(), objectDefinitionA,
			objectEntryA.getScopeKey());

		Assert.assertFalse(
			_subscriptionLocalService.isSubscribed(
				objectDefinitionA.getCompanyId(), adminUser.getUserId(),
				objectDefinitionA.getClassName(), objectEntryA.getId()));

		ObjectDefinition objectDefinitionAA = _addObjectDefinition(
			true,
			List.of(
				new TextObjectFieldBuilder(
				).labelMap(
					RandomTestUtil.randomLocaleStringMap()
				).name(
					"textObjectFieldName"
				).build()),
			ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectEntry objectEntryAA =
			_defaultObjectEntryManager.addRelatedObjectEntry(
				_simpleDTOConverterContext,
				new ObjectEntry() {
					{
						properties = new HashMap<>();
					}
				},
				objectEntryA.getId(),
				TreeTestUtil.bind(
					objectDefinitionA.getObjectDefinitionId(),
					objectDefinitionAA.getObjectDefinitionId(),
					_objectRelationshipLocalService));

		AssertUtils.assertFailure(
			UnsupportedOperationException.class, null,
			() -> _defaultObjectEntryManager.subscribeObjectEntry(
				objectEntryAA.getExternalReferenceCode(), objectDefinitionAA,
				objectEntryAA.getScopeKey()));

		TreeTestUtil.deleteObjectDefinitionHierarchy(
			objectDefinitionLocalService,
			new String[] {
				objectDefinitionA.getName(), objectDefinitionAA.getName()
			},
			_objectEntryLocalService, _objectRelationshipLocalService);
	}

	@Test
	public void testToObjectEntry() throws Exception {

		// Approved

		String objectFieldName = "c" + RandomTestUtil.randomString();

		ObjectDefinition objectDefinition = _addObjectDefinition(
			Collections.singletonList(
				new TextObjectFieldBuilder(
				).labelMap(
					RandomTestUtil.randomLocaleStringMap()
				).name(
					objectFieldName
				).build()),
			ObjectDefinitionConstants.SCOPE_COMPANY);

		objectDefinition.setEnableObjectEntryDraft(true);

		objectDefinition = objectDefinitionLocalService.updateObjectDefinition(
			objectDefinition);

		Map<String, Map<String, String>> objectEntryActions =
			HashMapBuilder.<String, Map<String, String>>put(
				"copy", Collections.emptyMap()
			).put(
				"copy-replace", Collections.emptyMap()
			).put(
				"delete", Collections.emptyMap()
			).put(
				"duplicate", Collections.emptyMap()
			).put(
				"expire", Collections.emptyMap()
			).put(
				"get", Collections.emptyMap()
			).put(
				"get-by-scope", Collections.emptyMap()
			).put(
				"move", Collections.emptyMap()
			).put(
				"move-replace", Collections.emptyMap()
			).put(
				"permissions", Collections.emptyMap()
			).put(
				"replace", Collections.emptyMap()
			).put(
				"restore", Collections.emptyMap()
			).put(
				"share", Collections.emptyMap()
			).put(
				"update", Collections.emptyMap()
			).put(
				"versions", Collections.emptyMap()
			).build();

		String objectFieldValue = RandomTestUtil.randomString();

		assertEquals(
			_defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, objectDefinition,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							objectFieldName, objectFieldValue
						).build();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY),
			new ObjectEntry() {
				{
					actions = objectEntryActions;
					properties = HashMapBuilder.<String, Object>put(
						objectFieldName, objectFieldValue
					).build();
					status = new Status() {
						{
							code = WorkflowConstants.STATUS_APPROVED;
						}
					};
				}
			});

		// Draft

		Map<String, Map<String, String>> objectEntryActionsWithoutExpire =
			HashMapBuilder.<String, Map<String, String>>putAll(
				objectEntryActions
			).build();

		objectEntryActionsWithoutExpire.remove("expire");

		assertEquals(
			_defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, objectDefinition,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							objectFieldName, objectFieldValue
						).build();
						status = new Status() {
							{
								code = WorkflowConstants.STATUS_DRAFT;
							}
						};
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY),
			new ObjectEntry() {
				{
					actions = objectEntryActionsWithoutExpire;
					properties = HashMapBuilder.<String, Object>put(
						objectFieldName, objectFieldValue
					).build();
					status = new Status() {
						{
							code = WorkflowConstants.STATUS_DRAFT;
						}
					};
				}
			});

		// Expired

		ObjectEntry objectEntry = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, objectDefinition,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						objectFieldName, objectFieldValue
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		assertEquals(
			_defaultObjectEntryManager.expireObjectEntry(
				_simpleDTOConverterContext,
				objectEntry.getExternalReferenceCode(), objectDefinition,
				StringPool.BLANK),
			new ObjectEntry() {
				{
					actions = objectEntryActionsWithoutExpire;
					properties = HashMapBuilder.<String, Object>put(
						objectFieldName, objectFieldValue
					).build();
					status = new Status() {
						{
							code = WorkflowConstants.STATUS_EXPIRED;
						}
					};
				}
			});

		// Pending

		_workflowDefinitionLinkLocalService.updateWorkflowDefinitionLink(
			TestPropsValues.getUserId(), TestPropsValues.getCompanyId(), 0,
			objectDefinition.getClassName(), 0, 0, "Single Approver", 1);

		assertEquals(
			_defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, objectDefinition,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							objectFieldName, objectFieldValue
						).build();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY),
			new ObjectEntry() {
				{
					actions = objectEntryActionsWithoutExpire;
					properties = HashMapBuilder.<String, Object>put(
						objectFieldName, objectFieldValue
					).build();
					status = new Status() {
						{
							code = WorkflowConstants.STATUS_PENDING;
						}
					};
				}
			});
	}

	@Test
	public void testUpdateObjectEntry() throws Exception {
		ObjectEntry objectEntry1 = _objectEntryManager.addObjectEntry(
			dtoConverterContext, _objectDefinition2,
			new ObjectEntry() {
				{
					properties = new HashMap<>(_localizedObjectFieldI18nValues);
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		Role role = _roleLocalService.getRole(
			companyId, RoleConstants.ADMINISTRATOR);

		_user = _addUser();

		_userLocalService.addRoleUser(role.getRoleId(), _user);

		_assertLocalizedValues(
			HashMapBuilder.<String, Object>put(
				_localizedMultiselectPicklistObjectFieldName,
				Arrays.asList(_listTypeEntryKey3, _listTypeEntryKey4)
			).put(
				"localizedBooleanObjectFieldName", true
			).put(
				"localizedDateObjectFieldName", "2024-01-01"
			).put(
				"localizedDateTimeObjectFieldName", "2024-04-04T04:04:04.000"
			).put(
				"localizedLongTextObjectFieldName",
				"en_US localizedLongTextObjectFieldValue"
			).put(
				"localizedPicklistObjectFieldName", _listTypeEntryKey1
			).put(
				"localizedRichTextObjectFieldName",
				"en_US <i>localizedRichTextObjectFieldValue</i>"
			).put(
				"localizedRichTextObjectFieldNameRawText",
				"en_US localizedRichTextObjectFieldValue"
			).put(
				"localizedTextObjectFieldName",
				"en_US localizedTextObjectFieldValue1"
			).putAll(
				_localizedObjectFieldI18nValues
			).build(),
			"en_US", objectEntry1.getId());
		_assertLocalizedValues(
			HashMapBuilder.<String, Object>put(
				_localizedMultiselectPicklistObjectFieldName,
				Arrays.asList(_listTypeEntryKey4)
			).put(
				"localizedBooleanObjectFieldName", false
			).put(
				"localizedDateObjectFieldName", "2025-01-01"
			).put(
				"localizedDateTimeObjectFieldName", "2025-05-05T05:05:05.000"
			).put(
				"localizedLongTextObjectFieldName",
				"pt_BR localizedLongTextObjectFieldValue"
			).put(
				"localizedPicklistObjectFieldName", _listTypeEntryKey2
			).put(
				"localizedRichTextObjectFieldName",
				"pt_BR <i>localizedRichTextObjectFieldValue</i>"
			).put(
				"localizedRichTextObjectFieldNameRawText",
				"pt_BR localizedRichTextObjectFieldValue"
			).put(
				"localizedTextObjectFieldName",
				"pt_BR localizedTextObjectFieldValue1"
			).putAll(
				_localizedObjectFieldI18nValues
			).build(),
			"pt_BR", objectEntry1.getId());

		_localizedObjectFieldI18nValues = HashMapBuilder.<String, Object>put(
			"localizedLongTextObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US", "en_US localizedLongTextObjectFieldValue"
			).put(
				"invalid_languageId", ""
			).build()
		).put(
			"localizedRichTextObjectFieldName_i18n",
			HashMapBuilder.put(
				"ar_SA", "ar_SA localizedRichTextObjectFieldValue"
			).build()
		).build();

		_updateLocalizedObjectEntryValues(
			_objectDefinition2, objectEntry1.getId(),
			_localizedObjectFieldI18nValues);

		_localizedObjectFieldI18nValues.putAll(
			HashMapBuilder.<String, Object>put(
				"localizedLongTextObjectFieldName_i18n",
				HashMapBuilder.put(
					"en_US", "en_US localizedLongTextObjectFieldValue"
				).build()
			).put(
				"localizedTextObjectFieldName_i18n", new HashMap<>()
			).build());

		_assertLocalizedValues(
			HashMapBuilder.<String, Object>put(
				"localizedBooleanObjectFieldName", false
			).put(
				"localizedLongTextObjectFieldName",
				"en_US localizedLongTextObjectFieldValue"
			).put(
				"localizedRichTextObjectFieldName",
				"ar_SA localizedRichTextObjectFieldValue"
			).put(
				"localizedRichTextObjectFieldNameRawText",
				"ar_SA localizedRichTextObjectFieldValue"
			).put(
				"localizedTextObjectFieldName", ""
			).putAll(
				_localizedObjectFieldI18nValues
			).build(),
			"ar_SA", objectEntry1.getId());
		_assertLocalizedValues(
			HashMapBuilder.<String, Object>put(
				"localizedBooleanObjectFieldName", false
			).put(
				"localizedLongTextObjectFieldName",
				"en_US localizedLongTextObjectFieldValue"
			).put(
				"localizedRichTextObjectFieldName", ""
			).put(
				"localizedRichTextObjectFieldNameRawText", ""
			).put(
				"localizedTextObjectFieldName", ""
			).putAll(
				_localizedObjectFieldI18nValues
			).build(),
			"en_US", objectEntry1.getId());
		_assertLocalizedValues(
			HashMapBuilder.<String, Object>put(
				"localizedBooleanObjectFieldName", false
			).put(
				"localizedLongTextObjectFieldName",
				"en_US localizedLongTextObjectFieldValue"
			).put(
				"localizedRichTextObjectFieldName", ""
			).put(
				"localizedRichTextObjectFieldNameRawText", ""
			).put(
				"localizedTextObjectFieldName", ""
			).putAll(
				_localizedObjectFieldI18nValues
			).build(),
			"pt_BR", objectEntry1.getId());

		_localizedObjectFieldI18nValues = HashMapBuilder.<String, Object>put(
			_localizedMultiselectPicklistObjectFieldName + "_i18n",
			HashMapBuilder.put(
				"en_US", Arrays.asList(_listTypeEntryKey3)
			).put(
				"pt_BR", Arrays.asList(_listTypeEntryKey3, _listTypeEntryKey4)
			).build()
		).put(
			"localizedBooleanObjectFieldName_i18n",
			HashMapBuilder.put(
				"ar_SA", false
			).put(
				"ca_ES", false
			).put(
				"en_US", true
			).put(
				"pt_BR", true
			).build()
		).put(
			"localizedDateObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US", "2024-02-02"
			).put(
				"pt_BR", "2025-02-02"
			).build()
		).put(
			"localizedDateTimeObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US", "2022-02-02T02:02:02.000"
			).put(
				"pt_BR", "2023-03-03T03:03:03.000"
			).build()
		).put(
			"localizedLongTextObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US", "en_US localizedLongTextObjectFieldValue"
			).put(
				"pt_BR", ""
			).build()
		).put(
			"localizedPicklistObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US", _listTypeEntryKey2
			).put(
				"pt_BR", _listTypeEntryKey1
			).build()
		).put(
			"localizedRichTextObjectFieldName_i18n",
			HashMapBuilder.put(
				"ar_SA", "ar_SA localizedRichTextObjectFieldValue"
			).put(
				"ca_ES", "ca_ES localizedRichTextObjectFieldValue"
			).put(
				"en_US", "en_US <i>localizedRichTextObjectFieldValue</i>"
			).build()
		).put(
			"localizedTextObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US", "en_US localizedTextObjectFieldValue1"
			).put(
				"pt_BR", "pt_BR localizedTextObjectFieldValue1"
			).build()
		).build();

		_updateLocalizedObjectEntryValues(
			_objectDefinition2, objectEntry1.getId(),
			_localizedObjectFieldI18nValues);

		_localizedObjectFieldI18nValues.put(
			"localizedLongTextObjectFieldName_i18n",
			HashMapBuilder.put(
				"en_US", "en_US localizedLongTextObjectFieldValue"
			).build());

		_assertLocalizedValues(
			HashMapBuilder.<String, Object>put(
				"localizedBooleanObjectFieldName", false
			).put(
				"localizedLongTextObjectFieldName",
				"en_US localizedLongTextObjectFieldValue"
			).put(
				"localizedRichTextObjectFieldName",
				"ar_SA localizedRichTextObjectFieldValue"
			).put(
				"localizedRichTextObjectFieldNameRawText",
				"ar_SA localizedRichTextObjectFieldValue"
			).put(
				"localizedTextObjectFieldName",
				"en_US localizedTextObjectFieldValue1"
			).putAll(
				_localizedObjectFieldI18nValues
			).build(),
			"ar_SA", objectEntry1.getId());
		_assertLocalizedValues(
			HashMapBuilder.<String, Object>put(
				"localizedBooleanObjectFieldName", false
			).put(
				"localizedLongTextObjectFieldName",
				"en_US localizedLongTextObjectFieldValue"
			).put(
				"localizedRichTextObjectFieldName",
				"ca_ES localizedRichTextObjectFieldValue"
			).put(
				"localizedRichTextObjectFieldNameRawText",
				"ca_ES localizedRichTextObjectFieldValue"
			).put(
				"localizedTextObjectFieldName",
				"en_US localizedTextObjectFieldValue1"
			).putAll(
				_localizedObjectFieldI18nValues
			).build(),
			"ca_ES", objectEntry1.getId());
		_assertLocalizedValues(
			HashMapBuilder.<String, Object>put(
				_localizedMultiselectPicklistObjectFieldName,
				Arrays.asList(_listTypeEntryKey3)
			).put(
				"localizedBooleanObjectFieldName", true
			).put(
				"localizedDateObjectFieldName", "2024-02-02"
			).put(
				"localizedDateTimeObjectFieldName", "2022-02-02T02:02:02.000"
			).put(
				"localizedLongTextObjectFieldName",
				"en_US localizedLongTextObjectFieldValue"
			).put(
				"localizedPicklistObjectFieldName", _listTypeEntryKey2
			).put(
				"localizedRichTextObjectFieldName",
				"en_US <i>localizedRichTextObjectFieldValue</i>"
			).put(
				"localizedRichTextObjectFieldNameRawText",
				"en_US localizedRichTextObjectFieldValue"
			).put(
				"localizedTextObjectFieldName",
				"en_US localizedTextObjectFieldValue1"
			).putAll(
				_localizedObjectFieldI18nValues
			).build(),
			"en_US", objectEntry1.getId());
		_assertLocalizedValues(
			HashMapBuilder.<String, Object>put(
				_localizedMultiselectPicklistObjectFieldName,
				Arrays.asList(_listTypeEntryKey3, _listTypeEntryKey4)
			).put(
				"localizedBooleanObjectFieldName", true
			).put(
				"localizedDateObjectFieldName", "2025-02-02"
			).put(
				"localizedDateTimeObjectFieldName", "2023-03-03T03:03:03.000"
			).put(
				"localizedLongTextObjectFieldName",
				"en_US localizedLongTextObjectFieldValue"
			).put(
				"localizedPicklistObjectFieldName", _listTypeEntryKey1
			).put(
				"localizedRichTextObjectFieldName",
				"en_US <i>localizedRichTextObjectFieldValue</i>"
			).put(
				"localizedRichTextObjectFieldNameRawText",
				"en_US localizedRichTextObjectFieldValue"
			).put(
				"localizedTextObjectFieldName",
				"pt_BR localizedTextObjectFieldValue1"
			).putAll(
				_localizedObjectFieldI18nValues
			).build(),
			"pt_BR", objectEntry1.getId());

		ObjectEntry objectEntry2 = _addObjectEntry(
			_objectDefinition4,
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			_group.getGroupKey(), 1);

		ObjectEntryFolder objectEntryFolder =
			ObjectEntryFolderTestUtil.addObjectEntryFolder(
				objectEntry2.getScopeId());

		String textObjectFieldValue = RandomTestUtil.randomString();

		assertEquals(
			_defaultObjectEntryManager.updateObjectEntry(
				_simpleDTOConverterContext, _objectDefinition4,
				objectEntry2.getId(),
				new ObjectEntry() {
					{
						objectEntryFolderId =
							objectEntryFolder.getObjectEntryFolderId();
						properties = HashMapBuilder.<String, Object>put(
							"textObjectFieldName", textObjectFieldValue
						).build();
					}
				}),
			new ObjectEntry() {
				{
					objectEntryFolderId =
						objectEntryFolder.getObjectEntryFolderId();
					properties = HashMapBuilder.<String, Object>put(
						"textObjectFieldName", textObjectFieldValue
					).build();
				}
			});
	}

	@Test
	public void testUpdateObjectEntryWithAccountEntryRestricted1()
		throws Exception {

		// Regular roles' company scope permissions should not be restricted by
		// account entry

		AccountEntry accountEntry1 = _addAccountEntry();

		ObjectEntry objectEntry1 = _addObjectEntry(accountEntry1);

		AccountEntry accountEntry2 = _addAccountEntry();

		ObjectEntry objectEntry2 = _addObjectEntry(accountEntry2);

		_user = _addUser();

		Role role = _addRoleUser(
			new String[] {ActionKeys.UPDATE, ActionKeys.VIEW},
			_objectDefinition3, _user);

		_addRoleUser(
			new String[] {ActionKeys.VIEW}, _accountEntryObjectDefinition,
			_user);

		_defaultObjectEntryManager.updateObjectEntry(
			_simpleDTOConverterContext, _objectDefinition3,
			objectEntry1.getId(), objectEntry1);

		_defaultObjectEntryManager.updateObjectEntry(
			_simpleDTOConverterContext, _objectDefinition3,
			objectEntry2.getId(), objectEntry2);

		_resourcePermissionLocalService.removeResourcePermission(
			companyId, _objectDefinition3.getClassName(),
			ResourceConstants.SCOPE_COMPANY, String.valueOf(companyId),
			role.getRoleId(), ActionKeys.UPDATE);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have UPDATE permission for ",
				_objectDefinition3.getClassName(), StringPool.SPACE,
				objectEntry1.getId()),
			() -> _defaultObjectEntryManager.updateObjectEntry(
				_simpleDTOConverterContext, _objectDefinition3,
				objectEntry1.getId(), objectEntry1));
		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have UPDATE permission for ",
				_objectDefinition3.getClassName(), StringPool.SPACE,
				objectEntry2.getId()),
			() -> _defaultObjectEntryManager.updateObjectEntry(
				_simpleDTOConverterContext, _objectDefinition3,
				objectEntry2.getId(), objectEntry2));

		// Regular roles' individual permissions should not be restricted by
		// account entry

		_resourcePermissionLocalService.setResourcePermissions(
			companyId, _objectDefinition3.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry1.getId()), role.getRoleId(),
			new String[] {ActionKeys.UPDATE});

		_defaultObjectEntryManager.updateObjectEntry(
			_simpleDTOConverterContext, _objectDefinition3,
			objectEntry1.getId(), objectEntry1);

		// Account entry scope

		_addResourcePermission(ActionKeys.UPDATE, _accountAdministratorRole);
		_addResourcePermission(ActionKeys.VIEW, _accountAdministratorRole);

		_user = _addUser();

		_assignAccountEntryRole(
			accountEntry1, _accountAdministratorRole, _user);

		_addResourcePermission(ActionKeys.VIEW, _buyerRole);

		_assignAccountEntryRole(accountEntry2, _buyerRole, _user);

		_assertObjectEntriesSize1(2);

		_defaultObjectEntryManager.updateObjectEntry(
			_simpleDTOConverterContext, _objectDefinition3,
			objectEntry1.getId(), objectEntry1);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have UPDATE permission for ",
				_objectDefinition3.getClassName(), StringPool.SPACE,
				objectEntry2.getId()),
			() -> _defaultObjectEntryManager.updateObjectEntry(
				_simpleDTOConverterContext, _objectDefinition3,
				objectEntry2.getId(), objectEntry2));

		// Organization scope

		_user = _addUser();

		Organization organization1 = OrganizationTestUtil.addOrganization();

		_addResourcePermission(ActionKeys.VIEW, _accountManagerRole);

		_assignOrganizationRole(organization1, _accountManagerRole, _user);

		_addAccountEntryOrganizationRel(accountEntry1, organization1);

		Organization organization2 = OrganizationTestUtil.addOrganization();

		_addAccountEntryOrganizationRel(accountEntry2, organization2);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have UPDATE permission for ",
				_objectDefinition3.getClassName(), StringPool.SPACE,
				objectEntry1.getId()),
			() -> _defaultObjectEntryManager.updateObjectEntry(
				_simpleDTOConverterContext, _objectDefinition3,
				objectEntry1.getId(), objectEntry1));

		_addResourcePermission(ActionKeys.UPDATE, _accountManagerRole);

		_defaultObjectEntryManager.updateObjectEntry(
			_simpleDTOConverterContext, _objectDefinition3,
			objectEntry1.getId(), objectEntry1);

		_removeResourcePermission(ActionKeys.UPDATE, _accountManagerRole);

		// Suborganization scope

		Organization suborganization1 = OrganizationTestUtil.addOrganization(
			organization1.getOrganizationId(), RandomTestUtil.randomString(),
			false);

		_addAccountEntryOrganizationRel(accountEntry1, suborganization1);

		Organization suborganization2 = OrganizationTestUtil.addOrganization(
			organization2.getOrganizationId(), RandomTestUtil.randomString(),
			false);

		_addAccountEntryOrganizationRel(accountEntry2, suborganization2);

		_user = _addUser();

		_assignOrganizationRole(organization1, _accountManagerRole, _user);

		_assertObjectEntriesSize1(1);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have UPDATE permission for ",
				_objectDefinition3.getClassName(), StringPool.SPACE,
				objectEntry1.getId()),
			() -> _defaultObjectEntryManager.updateObjectEntry(
				_simpleDTOConverterContext, _objectDefinition3,
				objectEntry1.getId(), objectEntry1));

		Role organizationRole = RoleTestUtil.addRole(
			RoleConstants.TYPE_ORGANIZATION);

		_resourcePermissionLocalService.addResourcePermission(
			companyId, Organization.class.getName(),
			ResourceConstants.SCOPE_GROUP_TEMPLATE, "0",
			organizationRole.getRoleId(), ActionKeys.MANAGE_SUBORGANIZATIONS);

		_assignOrganizationRole(organization1, organizationRole, _user);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have UPDATE permission for ",
				_objectDefinition3.getClassName(), StringPool.SPACE,
				objectEntry1.getId()),
			() -> _defaultObjectEntryManager.updateObjectEntry(
				_simpleDTOConverterContext, _objectDefinition3,
				objectEntry1.getId(), objectEntry1));

		_addResourcePermission(ActionKeys.UPDATE, _accountManagerRole);

		_defaultObjectEntryManager.updateObjectEntry(
			_simpleDTOConverterContext, _objectDefinition3,
			objectEntry1.getId(), objectEntry1);
	}

	@Test
	public void testUpdateObjectEntryWithAccountEntryRestricted2()
		throws Exception {

		// Object definitions inherit account entry restricted from the root
		// object definition

		AccountEntry accountEntry1 = _addAccountEntry();

		Tree tree = _createObjectEntryTree(accountEntry1, StringPool.BLANK);

		_user = _addUser();

		_assignAccountEntryRole(accountEntry1, _buyerRole, _user);

		_testUpdateObjectEntryWithAccountEntryRestricted2(
			ActionKeys.UPDATE, tree);

		// Users can delete object entries from accounts that they belong to

		_addResourcePermission(
			ActionKeys.UPDATE, _rootObjectDefinition, _buyerRole);

		Iterator<Node> iterator = tree.iterator();

		Node rootNode = iterator.next();

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryLocalService.getObjectEntry(rootNode.getPrimaryKey());

		ObjectDefinition rootObjectDefinition =
			objectDefinitionLocalService.fetchObjectDefinition(
				serviceBuilderObjectEntry.getObjectDefinitionId());

		_defaultObjectEntryManager.updateObjectEntry(
			_simpleDTOConverterContext, rootObjectDefinition,
			rootNode.getPrimaryKey(),
			_defaultObjectEntryManager.getObjectEntry(
				_simpleDTOConverterContext, rootObjectDefinition,
				rootNode.getPrimaryKey()));

		while (iterator.hasNext()) {
			Node node = iterator.next();

			Edge edge = node.getEdge();

			ObjectRelationship objectRelationship =
				_objectRelationshipLocalService.getObjectRelationship(
					edge.getObjectRelationshipId());

			Node parentNode = node.getParentNode();

			_defaultObjectEntryManager.updateRelatedObjectEntry(
				_simpleDTOConverterContext,
				_defaultObjectEntryManager.getRelatedObjectEntry(
					_simpleDTOConverterContext, node.getPrimaryKey(),
					objectRelationship, parentNode.getPrimaryKey()),
				node.getPrimaryKey(), objectRelationship,
				parentNode.getPrimaryKey());
		}

		// Users cannot delete object entries from accounts that they do not
		// belong to

		AccountEntry accountEntry2 = _addAccountEntry();

		_user = _addUser();

		_assignAccountEntryRole(accountEntry2, _accountManagerRole, _user);

		_addResourcePermission(
			ActionKeys.UPDATE, _rootObjectDefinition, _accountManagerRole);

		_testUpdateObjectEntryWithAccountEntryRestricted2(
			ActionKeys.VIEW, tree);

		_addResourcePermission(
			ActionKeys.VIEW, _rootObjectDefinition, _accountManagerRole);

		_testUpdateObjectEntryWithAccountEntryRestricted2(
			ActionKeys.VIEW, tree);
	}

	@Test
	public void testUpdateObjectEntryWithAccountEntryRestricted3()
		throws Exception {

		// Account roles' permissions should not be restricted by account entry

		ObjectDefinition objectDefinition = _addObjectDefinition(
			Arrays.asList(
				new TextObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"textObjectFieldName"
				).build()));

		ObjectDefinition accountEntryObjectDefinition =
			objectDefinitionLocalService.fetchObjectDefinition(
				companyId, "AccountEntry");

		ObjectRelationship objectRelationship1 =
			_objectRelationshipLocalService.addObjectRelationship(
				null, adminUser.getUserId(),
				accountEntryObjectDefinition.getObjectDefinitionId(),
				objectDefinition.getObjectDefinitionId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_CASCADE, null, false,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				"oneToManyRelationship", false,
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY, null);

		objectDefinition.setAccountEntryRestrictedObjectFieldId(
			objectRelationship1.getObjectFieldId2());

		objectDefinition.setAccountEntryRestricted(true);

		objectDefinition = objectDefinitionLocalService.updateObjectDefinition(
			objectDefinition);

		_addResourcePermission(ActionKeys.UPDATE, _accountAdministratorRole);
		_addResourcePermission(ActionKeys.VIEW, _accountAdministratorRole);
		_addResourcePermission(
			ObjectActionKeys.ADD_OBJECT_ENTRY, _accountAdministratorRole);

		_addResourcePermission(
			ActionKeys.UPDATE, objectDefinition, _accountAdministratorRole);
		_addResourcePermission(
			ActionKeys.VIEW, objectDefinition, _accountAdministratorRole);
		_addResourcePermission(
			ObjectActionKeys.ADD_OBJECT_ENTRY, objectDefinition,
			_accountAdministratorRole);

		AccountEntry accountEntry1 = _addAccountEntry();
		AccountEntry accountEntry2 = _addAccountEntry();

		_user = _addUser();

		_assignAccountEntryRole(
			accountEntry1, _accountAdministratorRole, _user);
		_assignAccountEntryRole(
			accountEntry2, _accountAdministratorRole, _user);

		ObjectRelationship objectRelationship2 =
			_objectRelationshipLocalService.addObjectRelationship(
				null, adminUser.getUserId(),
				_objectDefinition3.getObjectDefinitionId(),
				objectDefinition.getObjectDefinitionId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_CASCADE, null, false,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				StringUtil.randomId(), false,
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY, null);

		ObjectEntry objectEntry1 = _addObjectEntry(accountEntry1);

		ObjectEntry objectEntry2 = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, objectDefinition,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"r_oneToManyRelationship_accountEntryId",
						accountEntry2.getAccountEntryId()
					).put(
						"textObjectFieldName", RandomTestUtil.randomString()
					).put(
						() -> {
							ObjectField objectField =
								_objectFieldLocalService.getObjectField(
									objectRelationship2.getObjectFieldId2());

							return objectField.getName();
						},
						objectEntry1.getId()
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		String textObjectFieldName = RandomTestUtil.randomString();

		Map<String, Object> customObjectEntryProperties =
			HashMapBuilder.<String, Object>put(
				"textObjectFieldName", textObjectFieldName
			).build();

		assertEquals(
			_defaultObjectEntryManager.updateObjectEntry(
				_simpleDTOConverterContext, objectDefinition,
				objectEntry2.getId(),
				new ObjectEntry() {
					{
						properties = new HashMap<>(customObjectEntryProperties);
					}
				}),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"textObjectFieldName", textObjectFieldName
					).build();
				}
			});
	}

	@Test
	public void testUpdateObjectEntryWithAccountEntryRestricted4()
		throws Exception {

		// Account entry restricted with implicit role Organization User

		AccountEntry accountEntry = _addAccountEntry();

		ObjectEntry objectEntry = _addObjectEntry(accountEntry);

		Organization organization = _addUserOrganization();

		_addAccountEntryOrganizationRel(accountEntry, organization);

		Role organizationUserRole = _roleLocalService.getRole(
			companyId, RoleConstants.ORGANIZATION_USER);

		_addResourcePermission(
			ActionKeys.VIEW, _objectDefinition3, organizationUserRole);

		_addRoleUser(
			new String[] {ActionKeys.VIEW}, _accountEntryObjectDefinition,
			_user);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have UPDATE permission for ",
				_objectDefinition3.getClassName(), StringPool.SPACE,
				objectEntry.getId()),
			() -> _defaultObjectEntryManager.updateObjectEntry(
				_simpleDTOConverterContext, _objectDefinition3,
				objectEntry.getId(), objectEntry));

		_addResourcePermission(
			ActionKeys.UPDATE, _objectDefinition3, organizationUserRole);

		_defaultObjectEntryManager.updateObjectEntry(
			_simpleDTOConverterContext, _objectDefinition3, objectEntry.getId(),
			objectEntry);
	}

	@Test
	public void testUpdateObjectEntryWithAssigneeObjectField()
		throws Exception {

		ObjectFieldUtil.addCustomObjectField(
			new AssigneeObjectFieldBuilder(
			).labelMap(
				RandomTestUtil.randomLocaleStringMap()
			).name(
				"assignee"
			).objectDefinitionId(
				_objectDefinition1.getObjectDefinitionId()
			).userId(
				TestPropsValues.getUserId()
			).build());

		User user = UserTestUtil.addUser();

		ObjectEntry objectEntry = _addObjectEntryWithAssigneeObjectField(
			HashMapBuilder.put(
				"externalReferenceCode", user.getExternalReferenceCode()
			).put(
				"type", "User"
			).build());

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));
		PrincipalThreadLocal.setName(user.getUserId());

		_updateObjectEntryWithAssigneeObjectField(
			HashMapBuilder.put(
				"externalReferenceCode",
				() -> {
					Role role = _addRoleUser(
						new String[] {ActionKeys.VIEW}, _objectDefinition1,
						user);

					return role.getExternalReferenceCode();
				}
			).put(
				"type", "Role"
			).build(),
			objectEntry.getId());
		_updateObjectEntryWithAssigneeObjectField(
			HashMapBuilder.put(
				"externalReferenceCode",
				() -> {
					Organization organization =
						OrganizationTestUtil.addOrganization();

					_assignOrganizationRole(
						organization, _accountManagerRole, user);

					return _accountManagerRole.getExternalReferenceCode();
				}
			).put(
				"type", "Role"
			).build(),
			objectEntry.getId());
		_updateObjectEntryWithAssigneeObjectField(
			Collections.emptyMap(), objectEntry.getId());

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", user.getUserId(), " must have UPDATE permission for ",
				_objectDefinition1.getClassName(), StringPool.SPACE,
				objectEntry.getId()),
			() -> _defaultObjectEntryManager.updateObjectEntry(
				_simpleDTOConverterContext, _objectDefinition1,
				objectEntry.getId(), objectEntry));

		PermissionThreadLocal.setPermissionChecker(_originalPermissionChecker);
		PrincipalThreadLocal.setName(_originalName);
	}

	@Test
	@TestInfo("LPD-89977")
	public void testUpdateObjectEntryWithDifferentUser() throws Exception {
		DepotEntry depotEntry = _addDepotEntry();

		_objectDefinitionSettingLocalService.addObjectDefinitionSetting(
			TestPropsValues.getUserId(),
			_objectDefinition7.getObjectDefinitionId(),
			ObjectDefinitionSettingConstants.NAME_ACCEPTED_GROUP_IDS,
			String.valueOf(depotEntry.getGroupId()));

		PrincipalThreadLocal.setName(adminUser.getUserId());
		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(adminUser));

		ObjectEntry objectEntry = _addObjectEntry(
			_objectDefinition7,
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			String.valueOf(depotEntry.getGroupId()), 1);

		_assertObjectEntryVersionUser(
			adminUser, objectEntry.getId(), adminUser);

		User user = UserTestUtil.addOmniadminUser();

		PrincipalThreadLocal.setName(user.getUserId());
		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));

		objectEntry = _defaultObjectEntryManager.updateObjectEntry(
			_createDTOConverterContext(user), _objectDefinition7,
			objectEntry.getId(),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"textObjectFieldName", RandomTestUtil.randomString()
					).build();
				}
			});

		_assertObjectEntryVersionUser(adminUser, objectEntry.getId(), user);
	}

	@FeatureFlag("LPD-72278")
	@Test
	public void testUpdateObjectEntryWithDraftObjectEntry() throws Exception {
		_objectDefinition1 = _enableObjectEntryVersioning();

		_enableObjectEntryDraft(_objectDefinition1);

		ObjectEntry headObjectEntry = _addObjectEntry(
			_objectDefinition1, WorkflowConstants.STATUS_APPROVED);

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryLocalService.addDraftObjectEntry(
				TestPropsValues.getUserId(), headObjectEntry.getId(),
				RandomTestUtil.randomInt(), Collections.emptyMap(),
				ServiceContextTestUtil.getServiceContext());

		String textObjectFieldValue = RandomTestUtil.randomString();

		ObjectEntry draftObjectEntry =
			_defaultObjectEntryManager.updateObjectEntry(
				dtoConverterContext, _objectDefinition1,
				serviceBuilderObjectEntry.getObjectEntryId(),
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"textObjectFieldName", textObjectFieldValue
						).build();
					}
				});

		Assert.assertEquals(
			textObjectFieldValue,
			MapUtil.getString(
				draftObjectEntry.getProperties(), "textObjectFieldName"));

		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_DRAFT, draftObjectEntry);
	}

	@Test
	public void testUpdateObjectEntryWithHierarchy() throws Exception {
		ObjectDefinition objectDefinitionA = _addObjectDefinition();
		ObjectDefinition objectDefinitionAA = _addObjectDefinition();

		ObjectRelationship objectRelationshipA_AA = TreeTestUtil.bind(
			objectDefinitionA.getObjectDefinitionId(),
			objectDefinitionAA.getObjectDefinitionId(),
			_objectRelationshipLocalService);

		ObjectDefinition objectDefinitionAB = _addObjectDefinition();

		ObjectRelationship objectRelationshipA_AB = TreeTestUtil.bind(
			objectDefinitionA.getObjectDefinitionId(),
			objectDefinitionAB.getObjectDefinitionId(),
			_objectRelationshipLocalService);

		ObjectDefinition objectDefinitionAAA = _addObjectDefinition();

		ObjectRelationship objectRelationshipAA_AAA = TreeTestUtil.bind(
			objectDefinitionAA.getObjectDefinitionId(),
			objectDefinitionAAA.getObjectDefinitionId(),
			_objectRelationshipLocalService);

		ObjectEntry objectEntryA = _addObjectEntry(
			objectDefinitionA, Collections.emptyMap());

		ObjectEntry objectEntryAA1 = _addRelatedObjectEntry(
			objectEntryA, objectRelationshipA_AA);
		ObjectEntry objectEntryAA2 = _addRelatedObjectEntry(
			objectEntryA, objectRelationshipA_AA);
		ObjectEntry objectEntryAB = _addRelatedObjectEntry(
			objectEntryA, objectRelationshipA_AB);

		ObjectEntry objectEntryAAA1 = _addRelatedObjectEntry(
			objectEntryAA1, objectRelationshipAA_AAA);
		ObjectEntry objectEntryAAA2 = _addRelatedObjectEntry(
			objectEntryAA1, objectRelationshipAA_AAA);
		ObjectEntry objectEntryAAA3 = _addRelatedObjectEntry(
			objectEntryAA2, objectRelationshipAA_AAA);

		AssertUtils.assertFailure(
			ObjectEntryValuesException.ExceedsTextMaxLength.class,
			"Object entry value exceeds the maximum length of 280 characters " +
				"for object field \"textObjectFieldName\"",
			() -> _defaultObjectEntryManager.updateObjectEntry(
				_simpleDTOConverterContext, objectDefinitionA,
				objectEntryA.getId(),
				new ObjectEntry() {
					{
						properties = LinkedHashMapBuilder.<String, Object>put(
							objectRelationshipA_AA.getName(),
							List.of(
								HashMapBuilder.<String, Object>put(
									"externalReferenceCode",
									objectEntryAA1.getExternalReferenceCode()
								).put(
									objectRelationshipAA_AAA.getName(),
									List.of(
										HashMapBuilder.<String, Object>put(
											"externalReferenceCode",
											objectEntryAAA1.
												getExternalReferenceCode()
										).build())
								).build())
						).put(
							objectRelationshipA_AB.getName(),
							List.of(
								HashMapBuilder.<String, Object>put(
									"externalReferenceCode",
									objectEntryAB.getExternalReferenceCode()
								).put(
									"textObjectFieldName",
									RandomTestUtil.randomString(281)
								).build())
						).build();
					}
				}));

		Assert.assertNotNull(
			_objectEntryLocalService.fetchObjectEntry(objectEntryAA2.getId()));
		Assert.assertNotNull(
			_objectEntryLocalService.fetchObjectEntry(objectEntryAAA2.getId()));

		_defaultObjectEntryManager.updateObjectEntry(
			_simpleDTOConverterContext, objectDefinitionA, objectEntryA.getId(),
			new ObjectEntry() {
				{
					properties = LinkedHashMapBuilder.<String, Object>put(
						objectRelationshipA_AA.getName(),
						List.of(
							HashMapBuilder.<String, Object>put(
								"externalReferenceCode",
								objectEntryAA1.getExternalReferenceCode()
							).put(
								objectRelationshipAA_AAA.getName(),
								List.of(
									HashMapBuilder.<String, Object>put(
										"externalReferenceCode",
										objectEntryAAA1.
											getExternalReferenceCode()
									).build())
							).build())
					).build();
				}
			});

		Assert.assertNotNull(
			_objectEntryLocalService.fetchObjectEntry(objectEntryAA1.getId()));
		Assert.assertNull(
			_objectEntryLocalService.fetchObjectEntry(objectEntryAA2.getId()));
		Assert.assertNotNull(
			_objectEntryLocalService.fetchObjectEntry(objectEntryAAA1.getId()));
		Assert.assertNull(
			_objectEntryLocalService.fetchObjectEntry(objectEntryAAA2.getId()));
		Assert.assertNull(
			_objectEntryLocalService.fetchObjectEntry(objectEntryAAA3.getId()));
		Assert.assertNotNull(
			_objectEntryLocalService.fetchObjectEntry(objectEntryAB.getId()));

		TreeTestUtil.deleteObjectDefinitionHierarchy(
			objectDefinitionLocalService,
			new String[] {
				objectDefinitionA.getName(), objectDefinitionAA.getName(),
				objectDefinitionAAA.getName(), objectDefinitionAB.getName()
			},
			_objectEntryLocalService, _objectRelationshipLocalService);
	}

	@FeatureFlag("LPD-116183")
	@Test
	public void testUpdateObjectEntryWithHierarchyAndObjectEntryVersioning()
		throws Exception {

		List<ObjectField> objectFields = Collections.singletonList(
			new TextObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"textObjectFieldName"
			).build());

		ObjectDefinition objectDefinitionA =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				false, false, true, objectFields,
				ObjectDefinitionConstants.SCOPE_COMPANY);
		ObjectDefinition objectDefinitionAA =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				false, false, true, objectFields,
				ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectRelationship objectRelationshipA_AA = TreeTestUtil.bind(
			objectDefinitionA.getObjectDefinitionId(),
			objectDefinitionAA.getObjectDefinitionId(),
			_objectRelationshipLocalService);

		ObjectDefinition objectDefinitionAAA =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				false, false, true, objectFields,
				ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectRelationship objectRelationshipAA_AAA = TreeTestUtil.bind(
			objectDefinitionAA.getObjectDefinitionId(),
			objectDefinitionAAA.getObjectDefinitionId(),
			_objectRelationshipLocalService);

		objectDefinitionA = objectDefinitionLocalService.getObjectDefinition(
			objectDefinitionA.getObjectDefinitionId());

		ObjectEntry objectEntry = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, objectDefinitionA,
			new ObjectEntry() {
				{
					externalReferenceCode = "A1";
					properties = HashMapBuilder.<String, Object>put(
						"textObjectFieldName", "textObjectFieldValue1"
					).put(
						objectRelationshipA_AA.getName(),
						Collections.singletonList(
							HashMapBuilder.<String, Object>put(
								"externalReferenceCode", "AA1"
							).put(
								"textObjectFieldName", "textObjectFieldValue1"
							).put(
								objectRelationshipAA_AAA.getName(),
								Collections.singletonList(
									HashMapBuilder.<String, Object>put(
										"externalReferenceCode", "AAA1"
									).put(
										"textObjectFieldName",
										"textObjectFieldValue1"
									).build())
							).build())
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		TreeTestUtil.assertRootObjectEntryVersion(
			JSONUtil.put(
				"externalReferenceCode", "A1"
			).put(
				"properties",
				JSONUtil.put(
					"textObjectFieldName", "textObjectFieldValue1"
				).put(
					objectRelationshipA_AA.getName(),
					JSONUtil.putAll(
						JSONUtil.put(
							"externalReferenceCode", "AA1"
						).put(
							"properties",
							JSONUtil.put(
								"textObjectFieldName", "textObjectFieldValue1"
							).put(
								objectRelationshipAA_AAA.getName(),
								JSONUtil.putAll(
									JSONUtil.put(
										"externalReferenceCode", "AAA1"
									).put(
										"properties",
										JSONUtil.put(
											"textObjectFieldName",
											"textObjectFieldValue1")
									))
							)
						))
				)
			),
			1, 1, objectEntry.getId(), _objectEntryVersionLocalService);

		_defaultObjectEntryManager.updateObjectEntry(
			_simpleDTOConverterContext, objectDefinitionA, objectEntry.getId(),
			new ObjectEntry() {
				{
					externalReferenceCode = "A1";
					properties = HashMapBuilder.<String, Object>put(
						"textObjectFieldName", "textObjectFieldValue2"
					).put(
						objectRelationshipA_AA.getName(),
						Collections.singletonList(
							HashMapBuilder.<String, Object>put(
								"externalReferenceCode", "AA1"
							).put(
								"textObjectFieldName", "textObjectFieldValue2"
							).put(
								objectRelationshipAA_AAA.getName(),
								Collections.singletonList(
									HashMapBuilder.<String, Object>put(
										"externalReferenceCode", "AAA1"
									).put(
										"textObjectFieldName",
										"textObjectFieldValue2"
									).build())
							).build())
					).build();
				}
			});

		TreeTestUtil.assertRootObjectEntryVersion(
			JSONUtil.put(
				"externalReferenceCode", "A1"
			).put(
				"properties",
				JSONUtil.put(
					"textObjectFieldName", "textObjectFieldValue2"
				).put(
					objectRelationshipA_AA.getName(),
					JSONUtil.putAll(
						JSONUtil.put(
							"externalReferenceCode", "AA1"
						).put(
							"properties",
							JSONUtil.put(
								"textObjectFieldName", "textObjectFieldValue2"
							).put(
								objectRelationshipAA_AAA.getName(),
								JSONUtil.putAll(
									JSONUtil.put(
										"externalReferenceCode", "AAA1"
									).put(
										"properties",
										JSONUtil.put(
											"textObjectFieldName",
											"textObjectFieldValue2")
									))
							)
						))
				)
			),
			2, 2, objectEntry.getId(), _objectEntryVersionLocalService);

		TreeTestUtil.deleteObjectDefinitionHierarchy(
			objectDefinitionLocalService,
			new String[] {
				objectDefinitionA.getName(), objectDefinitionAA.getName(),
				objectDefinitionAAA.getName()
			},
			_objectEntryLocalService, _objectRelationshipLocalService);
	}

	@Test
	public void testUpdateObjectEntryWithObjectEntryFolder() throws Exception {
		ObjectEntryFolder objectEntryFolder =
			_objectEntryFolderLocalService.addObjectEntryFolder(
				null, _group.getGroupId(), TestPropsValues.getUserId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				StringUtil.randomString(),
				HashMapBuilder.put(
					LocaleUtil.getDefault(), StringUtil.randomString()
				).build(),
				StringUtil.randomString(),
				ServiceContextTestUtil.getServiceContext());

		ObjectEntry objectEntry = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, _objectDefinition4,
			new ObjectEntry() {
				{
					objectEntryFolderExternalReferenceCode =
						objectEntryFolder.getExternalReferenceCode();
					objectEntryFolderId =
						objectEntryFolder.getObjectEntryFolderId();
					properties = Collections.emptyMap();
				}
			},
			_group.getGroupKey());

		RoleTestUtil.removeResourcePermission(
			RoleConstants.USER, ObjectEntryFolder.class.getName(),
			ResourceConstants.SCOPE_GROUP, String.valueOf(_group.getGroupId()),
			ActionKeys.VIEW);
		RoleTestUtil.addResourcePermission(
			RoleConstants.USER, _objectDefinition4.getClassName(),
			ResourceConstants.SCOPE_GROUP, String.valueOf(_group.getGroupId()),
			ActionKeys.UPDATE);
		RoleTestUtil.addResourcePermission(
			RoleConstants.USER, _objectDefinition4.getClassName(),
			ResourceConstants.SCOPE_GROUP, String.valueOf(_group.getGroupId()),
			ActionKeys.VIEW);

		_user = _addUser();

		ObjectEntry updatedObjectEntry =
			_defaultObjectEntryManager.updateObjectEntry(
				_simpleDTOConverterContext, _objectDefinition4,
				objectEntry.getId(), objectEntry);

		Assert.assertEquals(
			Long.valueOf(objectEntryFolder.getObjectEntryFolderId()),
			updatedObjectEntry.getObjectEntryFolderId());
	}

	@Test
	public void testUpdateObjectEntryWithPortletImportInProcess()
		throws Exception {

		_testUpdateObjectEntryWithPortletImportInProcess(
			(objectDefinition, objectEntryId, objectEntry) ->
				_defaultObjectEntryManager.updateObjectEntry(
					_simpleDTOConverterContext, objectDefinition, objectEntryId,
					objectEntry));
	}

	@Test
	public void testUpdateObjectEntryWithScheduleDates() throws Exception {
		ObjectDefinition objectDefinition = _addObjectDefinition(
			Collections.singletonList(
				new TextObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"textObjectFieldName"
				).build()));

		Timestamp timestamp = Timestamp.valueOf(
			LocalDateTime.now(
			).plusDays(
				1
			).truncatedTo(
				ChronoUnit.MINUTES
			));

		ObjectEntry objectEntry = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, objectDefinition,
			new ObjectEntry() {
				{
					setDisplayDate(timestamp);
					setExpirationDate(timestamp);
					setProperties(
						HashMapBuilder.<String, Object>put(
							"textObjectFieldName", RandomTestUtil.randomString()
						).build());
					setReviewDate(timestamp);
				}
			},
			null);

		objectEntry = _defaultObjectEntryManager.updateObjectEntry(
			_simpleDTOConverterContext, objectDefinition, objectEntry.getId(),
			new ObjectEntry() {
				{
					setDisplayDate((Date)null);
					setExpirationDate((Date)null);
					setProperties(
						HashMapBuilder.<String, Object>put(
							"textObjectFieldName", RandomTestUtil.randomString()
						).build());
					setReviewDate((Date)null);
				}
			});

		Assert.assertNull(objectEntry.getDisplayDate());
		Assert.assertNull(objectEntry.getExpirationDate());
		Assert.assertNull(objectEntry.getReviewDate());
	}

	@Test
	public void testUpdateRelatedObjectEntry() throws Exception {

		// Partial update

		_testUpdateRelatedObjectEntry(
			_companyObjectEntryA, _companyObjectRelationshipA_AA,
			_companyObjectRelationshipA_AAObjectField2,
			_companyObjectRelationshipB_AAObjectField2,
			ObjectDefinitionConstants.SCOPE_COMPANY,
			(objectEntry, serviceBuilderObjectEntry) ->
				_defaultObjectEntryManager.partialUpdateRelatedObjectEntry(
					_createDTOConverterContext(), objectEntry,
					serviceBuilderObjectEntry.getObjectEntryId(),
					_companyObjectRelationshipA_AA,
					_companyObjectEntryA.getId()));
		_testUpdateRelatedObjectEntry(
			_companyObjectEntryA, _companyObjectRelationshipA_AA,
			_companyObjectRelationshipA_AAObjectField2,
			_companyObjectRelationshipB_AAObjectField2,
			ObjectDefinitionConstants.SCOPE_COMPANY,
			(objectEntry, serviceBuilderObjectEntry) ->
				_defaultObjectEntryManager.partialUpdateRelatedObjectEntry(
					_createDTOConverterContext(),
					serviceBuilderObjectEntry.getExternalReferenceCode(),
					objectEntry, _companyObjectRelationshipA_AA,
					_companyObjectEntryA.getExternalReferenceCode(), null));
		_testUpdateRelatedObjectEntry(
			_siteObjectEntryA, _siteObjectRelationshipA_AA,
			_siteObjectRelationshipA_AAObjectField2,
			_siteObjectRelationshipB_AAObjectField2, _group.getGroupKey(),
			(objectEntry, serviceBuilderObjectEntry) ->
				_defaultObjectEntryManager.partialUpdateRelatedObjectEntry(
					_createDTOConverterContext(),
					serviceBuilderObjectEntry.getExternalReferenceCode(),
					objectEntry, _siteObjectRelationshipA_AA,
					_siteObjectEntryA.getExternalReferenceCode(),
					_group.getGroupKey()));

		// Update

		_testUpdateRelatedObjectEntry(
			_companyObjectEntryA, _companyObjectRelationshipA_AA,
			_companyObjectRelationshipA_AAObjectField2,
			_companyObjectRelationshipB_AAObjectField2,
			ObjectDefinitionConstants.SCOPE_COMPANY,
			(objectEntry, serviceBuilderObjectEntry) ->
				_defaultObjectEntryManager.updateRelatedObjectEntry(
					_createDTOConverterContext(), objectEntry,
					serviceBuilderObjectEntry.getObjectEntryId(),
					_companyObjectRelationshipA_AA,
					_companyObjectEntryA.getId()));
		_testUpdateRelatedObjectEntry(
			_companyObjectEntryA, _companyObjectRelationshipA_AA,
			_companyObjectRelationshipA_AAObjectField2,
			_companyObjectRelationshipB_AAObjectField2,
			ObjectDefinitionConstants.SCOPE_COMPANY,
			(objectEntry, serviceBuilderObjectEntry) ->
				_defaultObjectEntryManager.updateRelatedObjectEntry(
					_createDTOConverterContext(),
					serviceBuilderObjectEntry.getExternalReferenceCode(),
					objectEntry, _companyObjectRelationshipA_AA,
					_companyObjectEntryA.getExternalReferenceCode(), null));
		_testUpdateRelatedObjectEntry(
			_siteObjectEntryA, _siteObjectRelationshipA_AA,
			_siteObjectRelationshipA_AAObjectField2,
			_siteObjectRelationshipB_AAObjectField2, _group.getGroupKey(),
			(objectEntry, serviceBuilderObjectEntry) ->
				_defaultObjectEntryManager.updateRelatedObjectEntry(
					_createDTOConverterContext(),
					serviceBuilderObjectEntry.getExternalReferenceCode(),
					objectEntry, _siteObjectRelationshipA_AA,
					_siteObjectEntryA.getExternalReferenceCode(),
					_group.getGroupKey()));
	}

	@Rule
	public TestName testName = new TestName();

	@Override
	protected void assertObjectEntryProperties(
			ObjectEntry actualObjectEntry,
			Map<String, Object> actualObjectEntryProperties,
			Map.Entry<String, Object> expectedEntry)
		throws Exception {

		NestedFieldsContext nestedFieldsContext =
			NestedFieldsContextThreadLocal.getNestedFieldsContext();

		if ((nestedFieldsContext != null) &&
			(ListUtil.exists(
				nestedFieldsContext.getNestedFields(),
				nestedField -> Objects.equals(
					nestedField, expectedEntry.getKey())) ||
			 StringUtil.startsWith(expectedEntry.getKey(), "r_"))) {

			return;
		}

		if (Objects.equals(
				expectedEntry.getKey(),
				_localizedMultiselectPicklistObjectFieldName)) {

			_assertListEntries(
				(List<ListEntry>)actualObjectEntryProperties.get(
					expectedEntry.getKey()),
				(List<Object>)expectedEntry.getValue());
		}
		else if (Objects.equals(
					expectedEntry.getKey(),
					_localizedMultiselectPicklistObjectFieldName + "_i18n")) {

			Map<String, Object> actualValues =
				(Map<String, Object>)actualObjectEntryProperties.get(
					expectedEntry.getKey());
			Map<String, Object> expectedValues =
				(Map<String, Object>)expectedEntry.getValue();

			for (Map.Entry<String, Object> entry : expectedValues.entrySet()) {
				_assertListEntries(
					(List<ListEntry>)actualValues.get(entry.getKey()),
					(List<Object>)entry.getValue());
			}
		}
		else if (Objects.equals(
					expectedEntry.getKey(),
					_objectRelationshipERCObjectFieldName)) {

			Assert.assertEquals(
				expectedEntry.getValue(),
				actualObjectEntryProperties.get(expectedEntry.getKey()));

			assertEquals(
				_objectEntryManager.getObjectEntry(
					_objectDefinition1.getCompanyId(),
					_simpleDTOConverterContext,
					GetterUtil.getString(expectedEntry.getValue()),
					_objectDefinition1, null),
				(ObjectEntry)actualObjectEntryProperties.get(
					StringUtil.replaceLast(
						_objectRelationshipFieldName, "Id", StringPool.BLANK)));
		}
		else if (Objects.equals(
					expectedEntry.getKey(), "attachmentObjectFieldName")) {

			Object expectedValue = expectedEntry.getValue();
			FileEntry fileEntry = (FileEntry)actualObjectEntryProperties.get(
				expectedEntry.getKey());

			if ((expectedValue == null) && (fileEntry == null)) {
				return;
			}

			if (Validator.isNumber(expectedValue.toString())) {
				Assert.assertEquals(expectedValue, fileEntry.getId());
			}
			else {
				FileEntry expectedEntryFileEntry = (FileEntry)expectedValue;

				Assert.assertEquals(
					expectedEntryFileEntry.getId(), fileEntry.getId());
			}

			DLFileEntry dlFileEntry = _dlFileEntryLocalService.getFileEntry(
				fileEntry.getId());

			Assert.assertEquals(fileEntry.getName(), dlFileEntry.getFileName());

			Link link = fileEntry.getLink();

			Assert.assertEquals(link.getLabel(), dlFileEntry.getFileName());

			com.liferay.portal.kernel.repository.model.FileEntry
				repositoryFileEntry = _dlAppService.getFileEntry(
					fileEntry.getId());

			String url = _dlURLHelper.getDownloadURL(
				repositoryFileEntry, repositoryFileEntry.getFileVersion(), null,
				StringPool.BLANK);

			url = HttpComponentsUtil.addParameter(
				url, "groupExternalReferenceCode", StringPool.BLANK);
			url = HttpComponentsUtil.addParameter(
				url, "objectDefinitionExternalReferenceCode",
				_objectDefinition2.getExternalReferenceCode());
			url = HttpComponentsUtil.addParameter(
				url, "objectEntryExternalReferenceCode",
				actualObjectEntry.getExternalReferenceCode());

			ObjectField objectField = _objectFieldLocalService.fetchObjectField(
				_objectDefinition2.getObjectDefinitionId(),
				"attachmentObjectFieldName");

			url = HttpComponentsUtil.addParameter(
				url, "objectFieldExternalReferenceCode",
				objectField.getExternalReferenceCode());

			Assert.assertEquals(url, link.getHref());
		}
		else if (Objects.equals(
					expectedEntry.getKey(), "dateObjectFieldName") ||
				 Objects.equals(
					 expectedEntry.getKey(), "localizedDateObjectFieldName")) {

			if ((expectedEntry.getValue() == null) &&
				(actualObjectEntryProperties.get(expectedEntry.getKey()) ==
					null)) {

				return;
			}

			String expectedEntryValue = String.valueOf(
				expectedEntry.getValue());

			if (!StringUtil.endsWith(expectedEntryValue, "T00:00:00.000Z")) {
				expectedEntryValue += "T00:00:00.000Z";
			}

			Assert.assertEquals(
				expectedEntry.getKey(), expectedEntryValue,
				String.valueOf(
					actualObjectEntryProperties.get(expectedEntry.getKey())));
		}
		else if (Objects.equals(
					expectedEntry.getKey(),
					"localizedDateObjectFieldName_i18n")) {

			Map<String, Object> actualValues =
				(Map<String, Object>)actualObjectEntryProperties.get(
					expectedEntry.getKey());
			Map<String, Object> expectedValues =
				(Map<String, Object>)expectedEntry.getValue();

			for (Map.Entry<String, Object> entry : expectedValues.entrySet()) {
				Assert.assertEquals(
					_getTimestamp(String.valueOf(entry.getValue())),
					_getTimestamp(
						String.valueOf(actualValues.get(entry.getKey()))));
			}
		}
		else if (Objects.equals(
					expectedEntry.getKey(),
					"localizedDateTimeObjectFieldName_i18n")) {

			Map<String, Object> actualValues =
				(Map<String, Object>)actualObjectEntryProperties.get(
					expectedEntry.getKey());
			Map<String, Object> expectedValues =
				(Map<String, Object>)expectedEntry.getValue();

			for (Map.Entry<String, Object> entry : expectedValues.entrySet()) {
				Object expectedValue = entry.getValue();

				if (expectedValue instanceof String) {
					expectedValue = Timestamp.valueOf(
						_getLocalDateTime(String.valueOf(expectedValue)));
				}

				Assert.assertEquals(
					expectedValue,
					Timestamp.valueOf(
						_getLocalDateTime(
							String.valueOf(actualValues.get(entry.getKey())))));
			}
		}
		else if (Objects.equals(
					expectedEntry.getKey(),
					"localizedPicklistObjectFieldName") ||
				 Objects.equals(
					 expectedEntry.getKey(), "picklistObjectFieldName")) {

			_assertListEntry(
				(ListEntry)actualObjectEntryProperties.get(
					expectedEntry.getKey()),
				expectedEntry.getValue());
		}
		else if (Objects.equals(
					expectedEntry.getKey(),
					"localizedPicklistObjectFieldName_i18n")) {

			Map<String, Object> actualValues =
				(Map<String, Object>)actualObjectEntryProperties.get(
					expectedEntry.getKey());
			Map<String, Object> expectedValues =
				(Map<String, Object>)expectedEntry.getValue();

			for (Map.Entry<String, Object> entry : expectedValues.entrySet()) {
				_assertListEntry(
					(ListEntry)actualValues.get(entry.getKey()),
					entry.getValue());
			}
		}
		else if (Objects.equals(
					expectedEntry.getKey(), "richTextObjectFieldNameRawText")) {

			Assert.assertEquals(
				HtmlParserUtil.extractText(
					String.valueOf(expectedEntry.getValue())),
				String.valueOf(
					actualObjectEntryProperties.get(expectedEntry.getKey())));
		}
		else {
			super.assertObjectEntryProperties(
				actualObjectEntry, actualObjectEntryProperties, expectedEntry);
		}
	}

	@Override
	protected Page<ObjectEntry> getObjectEntries(
			Map<String, String> context, Sort[] sorts)
		throws Exception {

		return _defaultObjectEntryManager.getObjectEntries(
			companyId, _objectDefinition2, null, null, dtoConverterContext,
			context.get("filter"), null, context.get("search"), sorts);
	}

	private static ObjectDefinition _addObjectDefinition() throws Exception {
		return _addObjectDefinition(
			List.of(
				new TextObjectFieldBuilder(
				).indexed(
					true
				).labelMap(
					RandomTestUtil.randomLocaleStringMap()
				).name(
					"textObjectFieldName"
				).build()),
			ObjectDefinitionConstants.SCOPE_COMPANY);
	}

	private static ObjectDefinition _addObjectDefinition(
			boolean enableObjectEntrySubscription,
			List<ObjectField> objectFields, String scope)
		throws Exception {

		ObjectDefinition objectDefinition =
			objectDefinitionLocalService.addCustomObjectDefinition(
				null, adminUser.getUserId(), 0, null, null, true, false, true,
				false, true, false, false, enableObjectEntrySubscription, false,
				null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				ObjectDefinitionTestUtil.getRandomName(), null, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				true, scope, ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT,
				Collections.emptyList(), objectFields, Collections.emptyList(),
				new ServiceContext());

		return objectDefinitionLocalService.publishCustomObjectDefinition(
			adminUser.getUserId(), objectDefinition.getObjectDefinitionId());
	}

	private static ObjectDefinition _addObjectDefinition(
			List<ObjectField> objectFields, String scope)
		throws Exception {

		return _addObjectDefinition(false, objectFields, scope);
	}

	private static ObjectEntry _addObjectEntry(
			ObjectDefinition objectDefinition, Map<String, Object> values)
		throws Exception {

		return _addObjectEntry(
			objectDefinition,
			new ObjectEntry() {
				{
					properties = new HashMap<>(values);
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);
	}

	private static ObjectEntry _addObjectEntry(
			ObjectDefinition objectDefinition, ObjectEntry objectEntry,
			String scopeKey)
		throws Exception {

		return _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, objectDefinition, objectEntry,
			scopeKey);
	}

	private AccountEntry _addAccountEntry() throws Exception {
		return _accountEntryLocalService.addAccountEntry(
			StringPool.BLANK, adminUser.getUserId(), 0L,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), null,
			null, null, RandomTestUtil.randomString(),
			AccountConstants.ACCOUNT_ENTRY_TYPE_BUSINESS,
			WorkflowConstants.STATUS_APPROVED,
			ServiceContextTestUtil.getServiceContext());
	}

	private void _addAccountEntryOrganizationRel(
			AccountEntry accountEntry, Organization organization)
		throws Exception {

		_accountEntryOrganizationRelLocalService.addAccountEntryOrganizationRel(
			accountEntry.getAccountEntryId(), organization.getOrganizationId());
	}

	private void _addAggregationObjectField(
			String argumentObjectFieldName, String functionName,
			long objectDefinitionId, String objectFieldName,
			String objectRelationshipName)
		throws Exception {

		List<ObjectFieldSetting> objectFieldSettings = new ArrayList<>();

		objectFieldSettings.add(
			_createObjectFieldSetting(
				ObjectFieldSettingConstants.NAME_FUNCTION, functionName));

		if (!Objects.equals(
				functionName, ObjectFieldSettingConstants.VALUE_COUNT)) {

			objectFieldSettings.add(
				_createObjectFieldSetting(
					ObjectFieldSettingConstants.NAME_OBJECT_FIELD_NAME,
					argumentObjectFieldName));
		}

		objectFieldSettings.add(
			_createObjectFieldSetting(
				ObjectFieldSettingConstants.NAME_OBJECT_RELATIONSHIP_NAME,
				objectRelationshipName));

		_addCustomObjectField(
			new AggregationObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				objectFieldName
			).objectDefinitionId(
				objectDefinitionId
			).objectFieldSettings(
				objectFieldSettings
			).build());
	}

	private long _addAndAssertObjectEntryWithPicklistObjectField(
			String actualPicklistObjectFieldValue,
			String expectedPicklistObjectFieldValue,
			ObjectDefinition objectDefinition)
		throws Exception {

		ObjectEntry objectEntry = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, objectDefinition,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"picklistObjectFieldName",
						actualPicklistObjectFieldValue
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		_assertObjectEntryWithPicklistObjectField(
			expectedPicklistObjectFieldValue, objectEntry);

		return objectEntry.getId();
	}

	private void _addCustomObjectField(ObjectField objectField)
		throws Exception {

		_objectFieldService.addCustomObjectField(
			objectField.getExternalReferenceCode(),
			objectField.getListTypeDefinitionId(),
			objectField.getObjectDefinitionId(), objectField.getBusinessType(),
			objectField.getDBType(), objectField.getDescriptionMap(),
			objectField.isIndexed(), objectField.isIndexedAsKeyword(),
			objectField.getIndexedLanguageId(), objectField.getLabelMap(),
			objectField.isLocalized(), objectField.getName(),
			objectField.getReadOnly(),
			objectField.getReadOnlyConditionExpression(),
			objectField.isRequired(), objectField.isState(),
			objectField.getObjectFieldSettings());
	}

	private DepotEntry _addDepotEntry() throws Exception {
		return _addDepotEntry(DepotConstants.TYPE_ASSET_LIBRARY);
	}

	private DepotEntry _addDepotEntry(int type) throws Exception {
		return _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			type, ServiceContextTestUtil.getServiceContext());
	}

	private String _addListTypeEntry() throws Exception {
		ListTypeEntry listTypeEntry =
			_listTypeEntryLocalService.addListTypeEntry(
				null, adminUser.getUserId(),
				listTypeDefinition.getListTypeDefinitionId(),
				RandomTestUtil.randomString(),
				Collections.singletonMap(
					LocaleUtil.US, RandomTestUtil.randomString()),
				0, listTypeDefinition.isSystem());

		return listTypeEntry.getKey();
	}

	private void _addObjectAction(
			ObjectDefinition objectDefinition, String objectActionExecutorKey,
			String objectActionTriggerKey,
			UnicodeProperties parametersUnicodeProperties)
		throws Exception {

		_objectActionLocalService.addObjectAction(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(), true, null,
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			RandomTestUtil.randomString(), objectActionExecutorKey,
			objectActionTriggerKey, parametersUnicodeProperties, false);
	}

	private ObjectDefinition _addObjectDefinition(
			List<ObjectField> objectFields)
		throws Exception {

		return _addObjectDefinition(
			objectFields, ObjectDefinitionConstants.SCOPE_COMPANY);
	}

	private ObjectDefinition _addObjectDefinition(String scope)
		throws Exception {

		return _addObjectDefinition(
			Collections.singletonList(
				new TextObjectFieldBuilder(
				).indexed(
					true
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"textObjectFieldName"
				).build()),
			scope);
	}

	private ObjectEntry _addObjectEntry(AccountEntry accountEntry)
		throws Exception {

		return _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, _objectDefinition3,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"r_oneToManyRelationshipName1_accountEntryId",
						accountEntry.getAccountEntryId()
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);
	}

	private ObjectEntry _addObjectEntry(
			ObjectDefinition objectDefinition, int statusCode)
		throws Exception {

		return _addObjectEntry(
			objectDefinition,
			new ObjectEntry() {
				{
					properties = Collections.emptyMap();
					status = new Status() {
						{
							code = statusCode;
						}
					};
				}
			},
			null);
	}

	private ObjectEntry _addObjectEntry(
			ObjectDefinition objectDefinition, long objectEntryFolderId,
			String scopeKey, int versionNumber)
		throws Exception {

		ObjectEntry objectEntry = new ObjectEntry() {
			{
				externalReferenceCode = RandomTestUtil.randomString();
				keywords = new String[] {RandomTestUtil.randomString()};
				properties = HashMapBuilder.<String, Object>put(
					"textObjectFieldName", RandomTestUtil.randomString()
				).build();
				systemProperties = new SystemProperties() {
					{
						version = new Version() {
							{
								number = versionNumber;
							}
						};
					}
				};
			}
		};

		objectEntry.setObjectEntryFolderId(objectEntryFolderId);

		return _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, objectDefinition, objectEntry,
			scopeKey);
	}

	private ObjectEntry _addObjectEntryWithAssigneeObjectField(
			Map<String, String> assigneeMap)
		throws Exception {

		return _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, _objectDefinition1,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"assignee", assigneeMap
					).build();
				}
			},
			null);
	}

	private void _addObjectFieldSettingWithDefaultValue(
			String defaultValue, ObjectDefinition objectDefinition,
			String objectFieldName)
		throws Exception {

		ObjectField objectField = _objectFieldLocalService.fetchObjectField(
			objectDefinition.getObjectDefinitionId(), objectFieldName);

		_objectFieldSettingLocalService.addObjectFieldSetting(
			TestPropsValues.getUserId(), objectField.getObjectFieldId(),
			ObjectFieldSettingConstants.NAME_DEFAULT_VALUE, defaultValue);
		_objectFieldSettingLocalService.addObjectFieldSetting(
			TestPropsValues.getUserId(), objectField.getObjectFieldId(),
			ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE,
			ObjectFieldSettingConstants.VALUE_INPUT_AS_VALUE);
	}

	private void _addRelatedObjectEntries(
			ObjectDefinition objectDefinition1,
			ObjectDefinition objectDefinition2,
			String objectEntryExternalReferenceCode1,
			String objectEntryExternalReferenceCode2,
			ObjectRelationship objectRelationship)
		throws Exception {

		_defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, objectDefinition1,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"externalReferenceCode",
						objectEntryExternalReferenceCode1
					).put(
						"textObjectFieldName", RandomTestUtil.randomString()
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);

		String objectRelationshipERCObjectFieldName = StringBundler.concat(
			"r_", objectRelationship.getName(), "_",
			StringUtil.replaceLast(
				objectDefinition1.getPKObjectFieldName(), "Id", "ERC"));

		_defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, objectDefinition2,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						objectRelationshipERCObjectFieldName,
						objectEntryExternalReferenceCode1
					).put(
						"externalReferenceCode",
						objectEntryExternalReferenceCode2
					).build();
				}
			},
			ObjectDefinitionConstants.SCOPE_COMPANY);
	}

	private ObjectEntry _addRelatedObjectEntry(
			ObjectEntry objectEntry, ObjectRelationship objectRelationship)
		throws Exception {

		return _defaultObjectEntryManager.addRelatedObjectEntry(
			_simpleDTOConverterContext,
			new ObjectEntry() {
				{
					properties = new HashMap<>();
				}
			},
			objectEntry.getId(), objectRelationship);
	}

	private void _addResourcePermission(
			String actionId, ObjectDefinition objectDefinition, Role role)
		throws Exception {

		String name = objectDefinition.getClassName();

		if (Objects.equals(actionId, ObjectActionKeys.ADD_OBJECT_ENTRY)) {
			name = objectDefinition.getResourceName();
		}

		_resourcePermissionLocalService.addResourcePermission(
			companyId, name, ResourceConstants.SCOPE_GROUP_TEMPLATE, "0",
			role.getRoleId(), actionId);
	}

	private void _addResourcePermission(String actionId, Role role)
		throws Exception {

		_addResourcePermission(actionId, _objectDefinition3, role);
	}

	private Role _addRoleUser(
			String[] actionIds, ObjectDefinition objectDefinition, User user)
		throws Exception {

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		String name = objectDefinition.getClassName();

		if (ArrayUtil.contains(actionIds, ObjectActionKeys.ADD_OBJECT_ENTRY)) {
			name = objectDefinition.getResourceName();
		}

		_resourcePermissionLocalService.setResourcePermissions(
			companyId, name, ResourceConstants.SCOPE_COMPANY,
			String.valueOf(companyId), role.getRoleId(), actionIds);

		_userLocalService.addRoleUser(role.getRoleId(), user);

		return role;
	}

	private long _addTempFileEntry(String folderName, String title)
		throws Exception {

		com.liferay.portal.kernel.repository.model.FileEntry fileEntry =
			TempFileEntryUtil.addTempFileEntry(
				TestPropsValues.getGroupId(), TestPropsValues.getUserId(),
				folderName, TempFileEntryUtil.getTempFileName(title + ".txt"),
				FileUtil.createTempFile(DLTestUtil.randomTextFileBytes()),
				ContentTypes.TEXT_PLAIN);

		return fileEntry.getFileEntryId();
	}

	private User _addUser() throws Exception {
		User user = UserTestUtil.addUser();

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));

		PrincipalThreadLocal.setName(user.getUserId());

		return user;
	}

	private Organization _addUserOrganization() throws Exception {
		Organization organization = OrganizationTestUtil.addOrganization();

		_user = _addUser();

		_organizationLocalService.addUserOrganization(
			_user.getUserId(), organization.getOrganizationId());

		return organization;
	}

	private void _assertActions(
			List<String> actions1, List<String> actions2,
			ObjectDefinition objectDefinition, long objectEntryId)
		throws Exception {

		ObjectEntry objectEntry = _defaultObjectEntryManager.getObjectEntry(
			dtoConverterContext, objectDefinition, objectEntryId);

		Map<String, Map<String, String>> objectEntryActions =
			objectEntry.getActions();

		ListUtil.isNotEmptyForEach(
			actions1,
			action1 -> Assert.assertTrue(
				objectEntryActions.containsKey(action1)));
		ListUtil.isNotEmptyForEach(
			actions2,
			action2 -> Assert.assertFalse(
				objectEntryActions.containsKey(action2)));
	}

	private void _assertApprovedObjectEntries(
			ObjectEntry... expectedObjectEntries)
		throws Exception {

		assertEquals(
			_defaultObjectEntryManager.getApprovedObjectEntries(
				companyId, _objectDefinition1, null, null,
				_createDTOConverterContext(), null, null, null, null),
			Page.of(
				ListUtil.fromArray(expectedObjectEntries), null,
				expectedObjectEntries.length));
	}

	private void _assertCountAggregationObjectFieldValue(
			int expectedValue, ObjectEntry objectEntry)
		throws Exception {

		assertEquals(
			_defaultObjectEntryManager.getObjectEntry(
				_simpleDTOConverterContext, _objectDefinition1,
				objectEntry.getId()),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"countAggregationObjectFieldName1",
						String.valueOf(expectedValue)
					).build();
				}
			});
	}

	private void _assertFailureWithStatusInTrash(
			UnsafeConsumer<String, Exception> unsafeConsumer)
		throws Exception {

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryLocalService.moveObjectEntryToTrash(
				TestPropsValues.getUserId(),
				ObjectEntryTestUtil.addObjectEntry(
					_group.getGroupId(), _objectDefinition4,
					Collections.emptyMap()),
				ServiceContextTestUtil.getServiceContext());

		Assert.assertEquals(
			WorkflowConstants.STATUS_IN_TRASH,
			serviceBuilderObjectEntry.getStatus());

		AssertUtils.assertFailure(
			NoSuchObjectEntryException.class,
			StringBundler.concat(
				"No ObjectEntry exists with the key {objectEntryId=",
				serviceBuilderObjectEntry.getObjectEntryId(), ", status=",
				WorkflowConstants.STATUS_IN_TRASH, "}"),
			() -> unsafeConsumer.accept(
				serviceBuilderObjectEntry.getExternalReferenceCode()));
	}

	private void _assertFilteredObjectEntriesSize(
			String filterString, ObjectDefinition objectDefinition, long size)
		throws Exception {

		Page<ObjectEntry> page = _defaultObjectEntryManager.getObjectEntries(
			companyId, objectDefinition, null, null,
			_createDTOConverterContext(), filterString, null, null, null);

		Collection<ObjectEntry> objectEntries = page.getItems();

		Assert.assertEquals(
			objectEntries.toString(), size, objectEntries.size());
	}

	private void _assertListEntries(
		List<ListEntry> listEntries, List<Object> values) {

		if (ListUtil.isEmpty(values)) {
			return;
		}

		for (Object value : values) {
			Assert.assertTrue(
				ListUtil.exists(
					listEntries,
					listEntry -> {
						if (value instanceof String) {
							return Objects.equals(value, listEntry.getKey());
						}

						return Objects.equals(value, listEntry);
					}));
		}
	}

	private void _assertListEntry(ListEntry listEntry, Object value) {
		if (value instanceof String) {
			Assert.assertEquals(value, listEntry.getKey());
		}
		else {
			Assert.assertEquals(value, listEntry);
		}
	}

	private void _assertLocalizedTextObjectFieldValueCopy(
		String expectedValue, ObjectEntry objectEntry,
		ObjectField objectField) {

		Map<String, Object> properties = objectEntry.getProperties();

		Map<String, Object> i18nValues = (Map<String, Object>)properties.get(
			objectField.getI18nObjectFieldName());

		String language = LocaleUtil.toLanguageId(LocaleUtil.getSiteDefault());

		Assert.assertEquals(
			expectedValue, String.valueOf(i18nValues.get(language)));
	}

	private void _assertLocalizedValues(
			Map<String, Object> expectedLocalizedValues, String languageId,
			long objectEntryId)
		throws Exception {

		// DTOConverterContext#getLocale

		assertEquals(
			_defaultObjectEntryManager.getObjectEntry(
				new DefaultDTOConverterContext(
					false, Collections.emptyMap(), dtoConverterRegistry, null,
					LocaleUtil.fromLanguageId(languageId), null, _user),
				_objectDefinition2, objectEntryId),
			new ObjectEntry() {
				{
					properties = new HashMap<>(expectedLocalizedValues);
				}
			});

		// User#getLanguageId

		String originalLanguageId = _user.getLanguageId();

		_user.setLanguageId(languageId);

		_user = _userLocalService.updateUser(_user);

		assertEquals(
			_defaultObjectEntryManager.getObjectEntry(
				new DefaultDTOConverterContext(
					false, Collections.emptyMap(), dtoConverterRegistry, null,
					null, null, _user),
				_objectDefinition2, objectEntryId),
			new ObjectEntry() {
				{
					properties = new HashMap<>(expectedLocalizedValues);
				}
			});

		_user.setLanguageId(originalLanguageId);

		_user = _userLocalService.updateUser(_user);
	}

	private void _assertObjectEntriesSize1(long size) throws Exception {
		_assertObjectEntriesSize1(_objectDefinition3, size);
	}

	private void _assertObjectEntriesSize1(
			ObjectDefinition objectDefinition, long size)
		throws Exception {

		_assertObjectEntriesSize1(objectDefinition, null, size);
	}

	private void _assertObjectEntriesSize1(
			ObjectDefinition objectDefinition, String search, long size)
		throws Exception {

		Page<ObjectEntry> page = _defaultObjectEntryManager.getObjectEntries(
			companyId, objectDefinition, null, null,
			new DefaultDTOConverterContext(
				false, Collections.emptyMap(), dtoConverterRegistry, null,
				LocaleUtil.getDefault(), null, _user),
			StringPool.BLANK, null, search, null);

		Collection<ObjectEntry> objectEntries = page.getItems();

		Assert.assertEquals(
			objectEntries.toString(), size, objectEntries.size());
	}

	private void _assertObjectEntriesSize2(long size) throws Exception {
		Page<ObjectEntry> page = _defaultObjectEntryManager.getObjectEntries(
			companyId, _objectDefinition3, null, null,
			new DefaultDTOConverterContext(
				false, Collections.emptyMap(), dtoConverterRegistry, null,
				LocaleUtil.getDefault(), null, _user),
			(Filter)null, null, StringPool.BLANK, null);

		Collection<ObjectEntry> objectEntries = page.getItems();

		Assert.assertEquals(
			objectEntries.toString(), size, objectEntries.size());
	}

	private void _assertObjectEntriesSize3(
			ObjectDefinition objectDefinition, String scopeKey, long size)
		throws Exception {

		Page<ObjectEntry> page = _defaultObjectEntryManager.getObjectEntries(
			companyId, objectDefinition, scopeKey, null,
			new DefaultDTOConverterContext(
				false, Collections.emptyMap(), dtoConverterRegistry, null,
				LocaleUtil.getDefault(), null, _user),
			StringPool.BLANK, null, StringPool.BLANK, null);

		Collection<ObjectEntry> objectEntries = page.getItems();

		Assert.assertEquals(
			objectEntries.toString(), size, objectEntries.size());
	}

	private void _assertObjectEntry(
		ObjectEntry actualObjectEntry, ObjectEntry expectedObjectEntry) {

		Assert.assertEquals(
			expectedObjectEntry.getProperties(),
			actualObjectEntry.getProperties());

		Assert.assertEquals(
			expectedObjectEntry.getStatus(), actualObjectEntry.getStatus());
	}

	private void _assertObjectEntryStatus(
			int expectedStatusCode, ObjectEntry objectEntry)
		throws Exception {

		Status status = objectEntry.getStatus();

		AssertUtils.assertEquals(expectedStatusCode, status.getCode());
	}

	private void _assertObjectEntryVersionUser(
			User creatorUser, long objectEntryId, User user)
		throws Exception {

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryLocalService.getObjectEntry(objectEntryId);

		Assert.assertEquals(
			creatorUser.getUserId(), serviceBuilderObjectEntry.getUserId());

		ObjectEntryVersion objectEntryVersion =
			_objectEntryVersionLocalService.getObjectEntryVersion(
				objectEntryId, serviceBuilderObjectEntry.getVersion());

		Assert.assertEquals(user.getUserId(), objectEntryVersion.getUserId());
		Assert.assertEquals(
			user.getFullName(), objectEntryVersion.getUserName());
	}

	private void _assertObjectEntryVersions(
		int expectedSize, int expectedStatus, ObjectEntry objectEntry) {

		List<ObjectEntryVersion> objectEntryVersions =
			_objectEntryVersionLocalService.getObjectEntryVersions(
				objectEntry.getId());

		Assert.assertEquals(
			objectEntryVersions.toString(), expectedSize,
			objectEntryVersions.size());

		ListUtil.isNotEmptyForEach(
			objectEntryVersions,
			objectEntryVersion -> Assert.assertEquals(
				expectedStatus, objectEntryVersion.getStatus()));
	}

	private void _assertObjectEntryWithPicklistObjectField(
		String expectedPicklistObjectFieldValue, ObjectEntry objectEntry) {

		if (expectedPicklistObjectFieldValue == null) {
			Map<String, Object> properties = objectEntry.getProperties();

			Assert.assertNull(properties.get("picklistObjectFieldName"));
		}
		else {
			Assert.assertEquals(
				expectedPicklistObjectFieldValue,
				_getListEntryKey(objectEntry));
		}
	}

	private void _assertPicklistObjectField(
			ListEntry expectedListEntry, Object picklistObjectFieldValue)
		throws Exception {

		assertEquals(
			_defaultObjectEntryManager.addObjectEntry(
				dtoConverterContext, _objectDefinition2,
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"picklistObjectFieldName", picklistObjectFieldValue
						).build();
					}
				},
				ObjectDefinitionConstants.SCOPE_COMPANY),
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"picklistObjectFieldName", expectedListEntry
					).build();
				}
			});
	}

	private void _assertTextObjectFieldValueCopy(
		String expectedValue, ObjectEntry objectEntry) {

		Map<String, Object> properties = objectEntry.getProperties();

		Assert.assertEquals(
			expectedValue, properties.get("textObjectFieldName"));
	}

	private void _assertVersionedObjectEntriesCopyAction(
			DTOConverterContext dtoConverterContext,
			ObjectDefinition objectDefinition, ObjectEntry objectEntry,
			String scopeKey, boolean expected)
		throws Exception {

		Page<ObjectEntry> page =
			_defaultObjectEntryManager.getVersionedObjectEntries(
				dtoConverterContext, objectEntry.getExternalReferenceCode(),
				objectDefinition, scopeKey, null, null);

		for (ObjectEntry versionedObjectEntry : page.getItems()) {
			Map<String, Map<String, String>> actions =
				versionedObjectEntry.getActions();

			Assert.assertEquals(expected, actions.containsKey("copy"));
		}
	}

	private void _assignAccountEntryRole(
			AccountEntry accountEntry, Role role, User user)
		throws Exception {

		_accountEntryUserRelLocalService.addAccountEntryUserRel(
			accountEntry.getAccountEntryId(), user.getUserId());

		_userGroupRoleLocalService.addUserGroupRole(
			user.getUserId(), accountEntry.getAccountEntryGroupId(),
			role.getRoleId());
	}

	private void _assignOrganizationRole(
			Organization organization, Role role, User user)
		throws Exception {

		_organizationLocalService.addUserOrganization(
			user.getUserId(), organization.getOrganizationId());

		Group group = _groupLocalService.getOrganizationGroup(
			companyId, organization.getOrganizationId());

		_userGroupRoleLocalService.addUserGroupRole(
			user.getUserId(), group.getGroupId(), role.getRoleId());
	}

	private String _buildContainsExpressionFilterString(
		String fieldName, String value) {

		return StringBundler.concat("contains( ", fieldName, ",'", value, "')");
	}

	private String _buildInExpressionFilterString(
		String fieldName, boolean includes, Object... values) {

		List<String> valuesList = new ArrayList<>();

		for (Object value : values) {
			valuesList.add(StringUtil.quote(String.valueOf(value)));
		}

		String filterString = StringBundler.concat(
			"(", fieldName, " in (",
			StringUtil.merge(valuesList, StringPool.COMMA_AND_SPACE), "))");

		if (includes) {
			return filterString;
		}

		return StringBundler.concat("(not ", filterString, ")");
	}

	private String _buildLambdaExpressionFilterString(
		String fieldName, boolean includes, int... values) {

		List<String> valuesList = new ArrayList<>();

		for (int value : values) {
			valuesList.add(
				StringBundler.concat(
					"(x ", includes ? "eq " : "ne ", value, ")"));
		}

		return StringBundler.concat(
			"(", fieldName, "/any(x:",
			StringUtil.merge(valuesList, includes ? " or " : " and "), "))");
	}

	private String _buildStartsWithExpressionFilterString(
		String fieldName, String value) {

		return StringBundler.concat(
			"startswith( ", fieldName, ",'", value, "')");
	}

	private DTOConverterContext _createDTOConverterContext() {
		return _createDTOConverterContext(_user);
	}

	private DTOConverterContext _createDTOConverterContext(
		UriInfo uriInfo, User user) {

		return new DefaultDTOConverterContext(
			false, Collections.emptyMap(), dtoConverterRegistry, null,
			LocaleUtil.getDefault(), uriInfo, user);
	}

	private DTOConverterContext _createDTOConverterContext(User user) {
		return _createDTOConverterContext(null, user);
	}

	private Tree _createObjectEntryTree(
			AccountEntry accountEntry, String externalReferenceCodeSuffix)
		throws Exception {

		return TreeTestUtil.createObjectEntryTree(
			accountEntry.getAccountEntryId(), externalReferenceCodeSuffix,
			objectDefinitionLocalService, _objectEntryLocalService,
			objectFieldLocalService, _objectRelationshipLocalService,
			_rootObjectDefinition.getObjectDefinitionId());
	}

	private ObjectFieldSetting _createObjectFieldSetting(
		String name, String value) {

		ObjectFieldSetting objectFieldSetting =
			_objectFieldSettingLocalService.createObjectFieldSetting(0L);

		objectFieldSetting.setName(name);
		objectFieldSetting.setValue(value);

		return objectFieldSetting;
	}

	private void _deleteAccountEntryOrganizationRel(
			AccountEntry accountEntry, Organization organization)
		throws Exception {

		_accountEntryOrganizationRelLocalService.
			deleteAccountEntryOrganizationRel(
				accountEntry.getAccountEntryId(),
				organization.getOrganizationId());
	}

	private void _enableObjectEntryDraft(ObjectDefinition objectDefinition) {
		objectDefinition.setEnableObjectEntryDraft(true);

		objectDefinitionLocalService.updateObjectDefinition(objectDefinition);
	}

	private ObjectDefinition _enableObjectEntryVersioning() {
		_objectDefinition1.setEnableObjectEntryVersioning(true);

		return objectDefinitionLocalService.updateObjectDefinition(
			_objectDefinition1);
	}

	private Long _getAttachmentObjectFieldValue() throws Exception {
		byte[] bytes = TestDataConstants.TEST_BYTE_ARRAY;

		InputStream inputStream = new ByteArrayInputStream(bytes);

		DLFileEntry dlFileEntry = _dlFileEntryLocalService.addFileEntry(
			null, _group.getCreatorUserId(), _group.getGroupId(),
			_group.getGroupId(), DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString() + ".txt",
			MimeTypesUtil.getExtensionContentType("txt"),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			StringPool.BLANK, StringPool.BLANK,
			DLFileEntryTypeConstants.FILE_ENTRY_TYPE_ID_BASIC_DOCUMENT, null,
			null, inputStream, bytes.length, null, null, null,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		return dlFileEntry.getFileEntryId();
	}

	private ExportImportReportEntry _getExportImportReportEntry(
			long exportImportConfigurationId, ObjectEntry objectEntry,
			ObjectDefinition objectDefinition)
		throws Exception {

		for (ExportImportReportEntry exportImportReportEntry :
				_exportImportReportEntryLocalService.
					getExportImportReportEntries(
						TestPropsValues.getCompanyId(),
						exportImportConfigurationId)) {

			if (Objects.equals(
					objectEntry.getExternalReferenceCode(),
					exportImportReportEntry.getClassExternalReferenceCode()) &&
				Objects.equals(
					_portal.getClassNameId(objectDefinition.getClassName()),
					exportImportReportEntry.getClassNameId()) &&
				(objectEntry.getScopeId() ==
					exportImportReportEntry.getGroupId()) &&
				(ExportImportReportEntryConstants.TYPE_EMPTY ==
					exportImportReportEntry.getType())) {

				return exportImportReportEntry;
			}
		}

		throw new NoSuchExportImportReportEntryException();
	}

	private long _getFileEntryId(ObjectEntry objectEntry) {
		Map<String, Object> properties = objectEntry.getProperties();

		FileEntry fileEntry = (FileEntry)properties.get(
			"attachmentObjectFieldName");

		return fileEntry.getId();
	}

	private ObjectEntry _getLatestApprovedObjectEntry(
			long headObjectEntryId, ObjectDefinition objectDefinition)
		throws Exception {

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryLocalService.fetchObjectEntryByHeadObjectEntryId(
				headObjectEntryId);

		if (serviceBuilderObjectEntry == null) {
			return null;
		}

		return _defaultObjectEntryManager.getApprovedObjectEntry(
			companyId, _createDTOConverterContext(),
			serviceBuilderObjectEntry.getExternalReferenceCode(),
			objectDefinition, null);
	}

	private ListEntry _getListEntry(ObjectEntry objectEntry) {
		Map<String, Object> properties = objectEntry.getProperties();

		return (ListEntry)properties.get("picklistObjectFieldName");
	}

	private String _getListEntryKey(ObjectEntry objectEntry) {
		ListEntry listEntry = _getListEntry(objectEntry);

		return listEntry.getKey();
	}

	private String _getListEntryName(ObjectEntry objectEntry) {
		ListEntry listEntry = _getListEntry(objectEntry);

		return listEntry.getName();
	}

	private LocalDateTime _getLocalDateTime(String dateTimeString) {
		return LocalDateTime.parse(
			dateTimeString,
			DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS"));
	}

	private Object _getLocalizedPropertyValue(
		String languageId, ObjectEntry objectEntry, String objectFieldName) {

		Map<String, Serializable> localizedValues =
			(Map<String, Serializable>)objectEntry.getPropertyValue(
				objectFieldName + "_i18n");

		return localizedValues.get(languageId);
	}

	private List<ObjectEntry> _getObjectEntries(
			ObjectDefinition objectDefinition, String scopeKey)
		throws Exception {

		Page<ObjectEntry> page = _defaultObjectEntryManager.getObjectEntries(
			companyId, objectDefinition, scopeKey, null, dtoConverterContext,
			StringPool.BLANK, null, StringPool.BLANK,
			new Sort[] {SortFactoryUtil.create("createDate", false)});

		return (List<ObjectEntry>)page.getItems();
	}

	private String _getObjectRelationshipERCObjectFieldName(
		ObjectField objectField) {

		return ObjectFieldSettingUtil.getValue(
			ObjectFieldSettingConstants.
				NAME_OBJECT_RELATIONSHIP_ERC_OBJECT_FIELD_NAME,
			objectField);
	}

	private Page<ObjectEntry> _getPage(
			Map<String, String> aggregationTerms,
			ObjectDefinition objectDefinition, Pagination pagination)
		throws Exception {

		return _defaultObjectEntryManager.getObjectEntries(
			companyId, objectDefinition, null,
			new Aggregation() {
				{
					setAggregationTerms(aggregationTerms);
				}
			},
			new DefaultDTOConverterContext(
				false, Collections.emptyMap(), dtoConverterRegistry, null,
				LocaleUtil.getDefault(), null, _user),
			StringPool.BLANK, pagination, null, null);
	}

	private Page<ObjectEntry> _getRelatedObjectEntriesPage(
			Pagination pagination)
		throws Exception {

		return _defaultObjectEntryManager.getRelatedObjectEntries(
			new Aggregation() {
				{
					setAggregationTerms(
						Collections.singletonMap(
							"textObjectFieldName", StringPool.BLANK));
				}
			},
			_createDTOConverterContext(),
			_companyObjectEntryA.getExternalReferenceCode(), null,
			_companyObjectRelationshipA_AA, pagination, null, null, null);
	}

	private Timestamp _getTimestamp(String dateString) throws Exception {
		Date date = DateUtil.parseDate(
			"yyyy-MM-dd", dateString, LocaleUtil.getSiteDefault());

		return new Timestamp(date.getTime());
	}

	private UriInfo _getUriInfo() {
		return new UriInfo() {

			@Override
			public URI getAbsolutePath() {
				return null;
			}

			@Override
			public UriBuilder getAbsolutePathBuilder() {
				return null;
			}

			@Override
			public URI getBaseUri() {
				return URI.create(
					"http://localhost:" +
						PortalUtil.getPortalServerPort(false) + "/o/c/");
			}

			@Override
			public UriBuilder getBaseUriBuilder() {
				return UriBuilder.fromUri(
					"http://localhost:" +
						PortalUtil.getPortalServerPort(false) + "/o/c/");
			}

			@Override
			public List<Object> getMatchedResources() {
				return Collections.emptyList();
			}

			@Override
			public List<String> getMatchedURIs() {
				return Collections.emptyList();
			}

			@Override
			public List<String> getMatchedURIs(boolean decode) {
				return Collections.emptyList();
			}

			@Override
			public String getPath() {
				return null;
			}

			@Override
			public String getPath(boolean decode) {
				return null;
			}

			@Override
			public MultivaluedMap<String, String> getPathParameters() {
				return new MultivaluedHashMap<>();
			}

			@Override
			public MultivaluedMap<String, String> getPathParameters(
				boolean decode) {

				return new MultivaluedHashMap<>();
			}

			@Override
			public List<PathSegment> getPathSegments() {
				return Collections.emptyList();
			}

			@Override
			public List<PathSegment> getPathSegments(boolean decode) {
				return Collections.emptyList();
			}

			@Override
			public MultivaluedMap<String, String> getQueryParameters() {
				return new MultivaluedHashMap<>();
			}

			@Override
			public MultivaluedMap<String, String> getQueryParameters(
				boolean decode) {

				return new MultivaluedHashMap<>();
			}

			@Override
			public URI getRequestUri() {
				return null;
			}

			@Override
			public UriBuilder getRequestUriBuilder() {
				return null;
			}

			@Override
			public URI relativize(URI uri) {
				return null;
			}

			@Override
			public URI resolve(URI uri) {
				return null;
			}

		};
	}

	private Map<String, Serializable> _getValues(
			String externalReferenceCode, ObjectDefinition objectDefinition)
		throws Exception {

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryLocalService.getObjectEntry(
				externalReferenceCode, 0,
				objectDefinition.getObjectDefinitionId());

		return serviceBuilderObjectEntry.getValues();
	}

	private void _removeResourcePermission(
			String actionId, ObjectDefinition objectDefinition, Role role)
		throws Exception {

		String name = objectDefinition.getClassName();

		if (Objects.equals(actionId, ObjectActionKeys.ADD_OBJECT_ENTRY)) {
			name = objectDefinition.getResourceName();
		}

		_resourcePermissionLocalService.removeResourcePermission(
			companyId, name, ResourceConstants.SCOPE_GROUP_TEMPLATE, "0",
			role.getRoleId(), actionId);
	}

	private void _removeResourcePermission(String actionId, Role role)
		throws Exception {

		_removeResourcePermission(actionId, _objectDefinition3, role);
	}

	private void _testAddObjectEntryAccountEntryRestriction(
			AccountEntry accountEntry)
		throws Exception {

		_accountEntryUserRelLocalService.addAccountEntryUserRel(
			accountEntry.getAccountEntryId(), _user.getUserId());

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(),
				" must have ADD_OBJECT_ENTRY permission for ",
				_objectDefinition3.getResourceName(), StringPool.SPACE),
			() -> _addObjectEntry(accountEntry));

		_addResourcePermission(ObjectActionKeys.ADD_OBJECT_ENTRY, _buyerRole);

		_userGroupRoleLocalService.addUserGroupRole(
			_user.getUserId(), accountEntry.getAccountEntryGroupId(),
			_buyerRole.getRoleId());

		Assert.assertNotNull(_addObjectEntry(accountEntry));

		_userGroupRoleLocalService.deleteUserGroupRolesByUserId(
			_user.getUserId());

		_removeResourcePermission(
			ObjectActionKeys.ADD_OBJECT_ENTRY, _buyerRole);
	}

	private void _testAddObjectEntryWithDefaultLanguageId(
			ObjectDefinition publishedObjectDefinition)
		throws Exception {

		String scopeKey;

		if (StringUtil.equals(
				publishedObjectDefinition.getScope(),
				ObjectDefinitionConstants.SCOPE_COMPANY)) {

			scopeKey = ObjectDefinitionConstants.SCOPE_COMPANY;
		}
		else {
			Group group = GroupTestUtil.addGroup();

			scopeKey = String.valueOf(group.getGroupId());
		}

		String invalidLanguageId = RandomTestUtil.randomString();

		AssertUtils.assertFailure(
			ObjectEntryDefaultLanguageIdException.class,
			"Language ID " + invalidLanguageId + " is not available",
			() -> _defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, publishedObjectDefinition,
				new ObjectEntry() {
					{
						defaultLanguageId = invalidLanguageId;
						properties = Collections.emptyMap();
					}
				},
				scopeKey));

		ObjectFieldUtil.addCustomObjectField(
			new IntegerObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).localized(
				true
			).name(
				"requiredLocalizedLongInteger"
			).objectDefinitionId(
				publishedObjectDefinition.getObjectDefinitionId()
			).required(
				true
			).userId(
				TestPropsValues.getUserId()
			).build());

		ObjectDefinition objectDefinition =
			objectDefinitionLocalService.getObjectDefinition(
				publishedObjectDefinition.getObjectDefinitionId());

		AssertUtils.assertFailure(
			ObjectEntryValuesException.RequiredLanguageId.class,
			"No value was provided for the language ID \"pt_BR\" in the " +
				"required object field \"requiredLocalizedLongInteger\".",
			() -> _defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, objectDefinition,
				new ObjectEntry() {
					{
						defaultLanguageId = "pt_BR";
						properties = Collections.emptyMap();
					}
				},
				scopeKey));
		AssertUtils.assertFailure(
			ObjectEntryValuesException.RequiredLanguageId.class,
			"No value was provided for the language ID \"pt_BR\" in the " +
				"required object field \"requiredLocalizedLongInteger\".",
			() -> _defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, objectDefinition,
				new ObjectEntry() {
					{
						defaultLanguageId = "pt_BR";
						properties = HashMapBuilder.<String, Object>put(
							"requiredLocalizedLongInteger_i18n",
							HashMapBuilder.put(
								"pt_BR", StringPool.BLANK
							).build()
						).build();
					}
				},
				scopeKey));

		Locale defaultLocale = LocaleUtil.getDefault();

		try {
			if (StringUtil.equals(
					ObjectDefinitionConstants.SCOPE_COMPANY, scopeKey)) {

				LocaleUtil.setDefault(
					LocaleUtil.BRAZIL.getLanguage(),
					LocaleUtil.BRAZIL.getCountry(),
					LocaleUtil.BRAZIL.getVariant());
			}
			else {
				GroupTestUtil.updateDisplaySettings(
					GetterUtil.getLong(scopeKey),
					Arrays.asList(LocaleUtil.BRAZIL, LocaleUtil.US),
					LocaleUtil.BRAZIL);
			}

			// No value provided for the default language ID in the required
			// object field of a draft object entry

			objectDefinition.setEnableObjectEntryDraft(true);

			objectDefinitionLocalService.updateObjectDefinition(
				objectDefinition);

			assertEquals(
				_defaultObjectEntryManager.addObjectEntry(
					_simpleDTOConverterContext, objectDefinition,
					new ObjectEntry() {
						{
							properties = Collections.emptyMap();
							status = new Status() {
								{
									code = WorkflowConstants.STATUS_DRAFT;
								}
							};
						}
					},
					scopeKey),
				new ObjectEntry() {
					{
						properties = Collections.emptyMap();
					}
				});

			// No value provided for the default language ID in the required
			// object field of a published object entry

			AssertUtils.assertFailure(
				ObjectEntryValuesException.RequiredLanguageId.class,
				"No value was provided for the language ID \"pt_BR\" in the " +
					"required object field \"requiredLocalizedLongInteger\".",
				() -> _defaultObjectEntryManager.addObjectEntry(
					_simpleDTOConverterContext, objectDefinition,
					new ObjectEntry() {
						{
							properties = Collections.emptyMap();
						}
					},
					scopeKey));
			AssertUtils.assertFailure(
				ObjectEntryValuesException.RequiredLanguageId.class,
				"No value was provided for the language ID \"pt_BR\" in the " +
					"required object field \"requiredLocalizedLongInteger\".",
				() -> _defaultObjectEntryManager.addObjectEntry(
					_simpleDTOConverterContext, objectDefinition,
					new ObjectEntry() {
						{
							properties = HashMapBuilder.<String, Object>put(
								"requiredLocalizedLongInteger_i18n",
								HashMapBuilder.put(
									"pt_BR", StringPool.BLANK
								).build()
							).build();
						}
					},
					scopeKey));

			assertEquals(
				_defaultObjectEntryManager.addObjectEntry(
					_simpleDTOConverterContext, objectDefinition,
					new ObjectEntry() {
						{
							defaultLanguageId = "en_US";
							properties = HashMapBuilder.<String, Object>put(
								"requiredLocalizedLongInteger", 0
							).build();
						}
					},
					scopeKey),
				new ObjectEntry() {
					{
						defaultLanguageId = "en_US";
						properties = HashMapBuilder.<String, Object>put(
							"requiredLocalizedLongInteger_i18n",
							HashMapBuilder.<String, Object>put(
								"en_US", 0
							).build()
						).build();
					}
				});
			assertEquals(
				_defaultObjectEntryManager.addObjectEntry(
					_simpleDTOConverterContext, objectDefinition,
					new ObjectEntry() {
						{
							properties = HashMapBuilder.<String, Object>put(
								"requiredLocalizedLongInteger", 0
							).build();
						}
					},
					scopeKey),
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"requiredLocalizedLongInteger_i18n",
							HashMapBuilder.<String, Object>put(
								"pt_BR", 0
							).build()
						).build();
					}
				});

			// Value provided for the default language ID in the required
			// object field of a published object entry

			int randomInt = RandomTestUtil.randomInt();

			assertEquals(
				_defaultObjectEntryManager.addObjectEntry(
					_simpleDTOConverterContext, objectDefinition,
					new ObjectEntry() {
						{
							properties = HashMapBuilder.<String, Object>put(
								"requiredLocalizedLongInteger_i18n",
								HashMapBuilder.put(
									"pt_BR", randomInt
								).build()
							).build();
						}
					},
					scopeKey),
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"requiredLocalizedLongInteger_i18n",
							HashMapBuilder.<String, Object>put(
								"pt_BR", randomInt
							).build()
						).build();
					}
				});
		}
		finally {
			if (scopeKey.equals(ObjectDefinitionConstants.SCOPE_COMPANY)) {
				LocaleUtil.setDefault(
					defaultLocale.getLanguage(), defaultLocale.getCountry(),
					defaultLocale.getVariant());
			}
			else {
				_groupLocalService.deleteGroup(GetterUtil.getLong(scopeKey));
			}

			objectDefinitionLocalService.deleteObjectDefinition(
				objectDefinition);
		}
	}

	private void _testAddObjectEntryWithDefaultObjectEntryFolder(
			String objectDefinitionExternalReferenceCode,
			String objectEntryFolderExternalReferenceCode,
			Map<String, Object> objectEntryProperties)
		throws Exception {

		ObjectEntry objectEntry = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext,
			objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					objectDefinitionExternalReferenceCode, companyId),
			new ObjectEntry() {
				{
					properties = objectEntryProperties;
				}
			},
			String.valueOf(_depotEntry.getGroupId()));

		Assert.assertEquals(
			objectEntryFolderExternalReferenceCode,
			objectEntry.getObjectEntryFolderExternalReferenceCode());
	}

	private void _testAddObjectEntryWithMissingParentObjectEntryReference(
			ObjectDefinition childObjectDefinition,
			Map<String, Object> childValues, long groupId,
			String parentExternalReferenceCode,
			ObjectDefinition parentObjectDefinition,
			Map<String, Object> parentValues)
		throws Exception {

		String scopeKey = String.valueOf(groupId);

		AssertUtils.assertFailure(
			NoSuchObjectEntryException.class,
			String.format(
				"No ObjectEntry exists with the key {externalReference" +
					"Code=%s, groupId=%s, companyId=%s, objectDefinitionId=%s}",
				parentExternalReferenceCode, groupId,
				parentObjectDefinition.getCompanyId(),
				parentObjectDefinition.getObjectDefinitionId()),
			() -> _defaultObjectEntryManager.getObjectEntry(
				parentObjectDefinition.getCompanyId(),
				_simpleDTOConverterContext, parentExternalReferenceCode,
				parentObjectDefinition, scopeKey));

		long exportImportConfigurationId = RandomTestUtil.randomLong();

		try (AutoCloseable autoCloseable =
				new ExportImportConfigurationTemporarySwapper(
					exportImportConfigurationId)) {

			_addObjectEntry(
				childObjectDefinition,
				new ObjectEntry() {
					{
						properties = new HashMap<>(childValues);
						scopeId = groupId;
					}
				},
				scopeKey);
		}

		ObjectEntry objectEntry = _defaultObjectEntryManager.getObjectEntry(
			TestPropsValues.getCompanyId(), _simpleDTOConverterContext,
			parentExternalReferenceCode, parentObjectDefinition, scopeKey);

		AssertUtils.assertEquals(groupId, objectEntry.getScopeId());

		_assertObjectEntryStatus(WorkflowConstants.STATUS_EMPTY, objectEntry);

		ExportImportReportEntry exportImportReportEntry =
			_getExportImportReportEntry(
				exportImportConfigurationId, objectEntry,
				parentObjectDefinition);

		Assert.assertEquals(
			ExportImportReportEntryConstants.STATUS_UNRESOLVED,
			exportImportReportEntry.getStatus());

		objectEntry = _defaultObjectEntryManager.updateObjectEntry(
			parentObjectDefinition.getCompanyId(), _simpleDTOConverterContext,
			parentExternalReferenceCode, parentObjectDefinition,
			new ObjectEntry() {
				{
					properties = parentValues;
				}
			},
			scopeKey);

		AssertUtils.assertEquals(groupId, objectEntry.getScopeId());

		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_APPROVED, objectEntry);

		exportImportReportEntry = _getExportImportReportEntry(
			exportImportConfigurationId, objectEntry, parentObjectDefinition);

		Assert.assertEquals(
			ExportImportReportEntryConstants.STATUS_RESOLVED,
			exportImportReportEntry.getStatus());
	}

	private void _testAddRelatedObjectEntry(
			ObjectDefinition objectDefinitionAA, ObjectEntry objectEntryA,
			ObjectRelationship objectRelationshipA_AA,
			ObjectField objectRelationshipA_AAObjectField2,
			ObjectField objectRelationshipB_AAObjectField2, String scopeKey,
			UnsafeTriFunction
				<ObjectEntry, ObjectEntry, ObjectRelationship, ObjectEntry,
				 Exception> unsafeTriFunction)
		throws Exception {

		// Add object entry

		ObjectEntry objectEntry = new ObjectEntry() {
			{
				properties = HashMapBuilder.<String, Object>put(
					objectRelationshipA_AAObjectField2::getName,
					RandomTestUtil.randomInt()
				).put(
					objectRelationshipB_AAObjectField2::getName,
					RandomTestUtil.randomInt()
				).build();
			}
		};

		ObjectEntry objectEntryAA = _defaultObjectEntryManager.addObjectEntry(
			_createDTOConverterContext(), objectDefinitionAA, objectEntry,
			scopeKey);

		Assert.assertNull(
			objectEntryAA.getPropertyValue(
				objectRelationshipA_AAObjectField2.getName()));
		Assert.assertNull(
			objectEntryAA.getPropertyValue(
				objectRelationshipB_AAObjectField2.getName()));

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryLocalService.getObjectEntry(objectEntryAA.getId());

		Assert.assertEquals(
			0L, serviceBuilderObjectEntry.getRootObjectEntryId());

		_objectEntryLocalService.deleteObjectEntry(objectEntryAA.getId());

		// Add related object entry

		objectEntryAA = unsafeTriFunction.apply(
			objectEntryA, objectEntry, objectRelationshipA_AA);

		Assert.assertEquals(
			objectEntryA.getId(),
			objectEntryAA.getPropertyValue(
				objectRelationshipA_AAObjectField2.getName()));
		Assert.assertNull(
			objectEntryAA.getPropertyValue(
				objectRelationshipB_AAObjectField2.getName()));

		serviceBuilderObjectEntry = _objectEntryLocalService.getObjectEntry(
			objectEntryAA.getId());

		Assert.assertEquals(
			GetterUtil.getLong(objectEntryA.getId()),
			serviceBuilderObjectEntry.getRootObjectEntryId());

		_objectEntryLocalService.deleteObjectEntry(objectEntryAA.getId());
	}

	private void _testCopyObjectEntry(
			long groupId, ObjectEntryFolder destinationObjectEntryFolder,
			ObjectEntryFolder sourceObjectEntryFolder)
		throws Exception {

		ObjectEntry objectEntry1 = _addObjectEntry(
			_objectDefinition7,
			sourceObjectEntryFolder.getObjectEntryFolderId(),
			String.valueOf(groupId), 1);

		ObjectEntry objectEntry2 = _defaultObjectEntryManager.copyObjectEntry(
			_createDTOConverterContext(adminUser), objectEntry1.getId(),
			destinationObjectEntryFolder.getObjectEntryFolderId(), false);

		Assert.assertEquals(
			objectEntry1.getPropertyValue("textObjectFieldName"),
			objectEntry2.getPropertyValue("textObjectFieldName"));
		Assert.assertEquals(
			String.valueOf(
				destinationObjectEntryFolder.getObjectEntryFolderId()),
			String.valueOf(objectEntry2.getObjectEntryFolderId()));
	}

	private void _testCopyObjectEntryDuplicateName(
			long groupId, ObjectEntryFolder objectEntryFolder)
		throws Exception {

		ObjectEntry objectEntry1 = _addObjectEntry(
			_objectDefinition7, objectEntryFolder.getObjectEntryFolderId(),
			String.valueOf(groupId), 1);

		ObjectEntry objectEntry2 = _defaultObjectEntryManager.copyObjectEntry(
			_createDTOConverterContext(adminUser), objectEntry1.getId(),
			objectEntryFolder.getObjectEntryFolderId(), false);

		Assert.assertEquals(
			objectEntry1.getPropertyValue("textObjectFieldName") + " (Copy)",
			objectEntry2.getPropertyValue("textObjectFieldName"));

		Assert.assertEquals(
			String.valueOf(objectEntryFolder.getObjectEntryFolderId()),
			String.valueOf(objectEntry2.getObjectEntryFolderId()));
	}

	private void _testCopyObjectEntryGroup(
			long groupId, ObjectDefinitionSetting objectDefinitionSetting)
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry();

		ObjectEntryFolder objectEntryFolder =
			_objectEntryFolderLocalService.addObjectEntryFolder(
				RandomTestUtil.randomString(), depotEntry.getGroupId(),
				adminUser.getUserId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null, null, RandomTestUtil.randomString(),
				ServiceContextTestUtil.getServiceContext());

		ObjectEntry objectEntry1 = _addObjectEntry(
			_objectDefinition7,
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			String.valueOf(groupId), 1);

		Assert.assertThrows(
			ObjectDefinitionScopeException.class,
			() -> _defaultObjectEntryManager.copyObjectEntry(
				_createDTOConverterContext(adminUser), objectEntry1.getId(),
				objectEntryFolder.getObjectEntryFolderId(), false));

		objectDefinitionSetting.setValue(
			StringBundler.concat(
				groupId, StringPool.COMMA, depotEntry.getGroupId()));

		_objectDefinitionSettingLocalService.updateObjectDefinitionSetting(
			objectDefinitionSetting);

		ObjectEntry objectEntry2 = _defaultObjectEntryManager.copyObjectEntry(
			_createDTOConverterContext(adminUser), objectEntry1.getId(),
			objectEntryFolder.getObjectEntryFolderId(), false);

		Assert.assertEquals(
			String.valueOf(objectEntryFolder.getObjectEntryFolderId()),
			String.valueOf(objectEntry2.getObjectEntryFolderId()));
	}

	private void _testCopyObjectEntryReplace(
			long groupId, ObjectEntryFolder destinationObjectEntryFolder,
			ObjectEntryFolder sourceObjectEntryFolder)
		throws Exception {

		ObjectEntry objectEntry1 = _addObjectEntry(
			_objectDefinition7,
			sourceObjectEntryFolder.getObjectEntryFolderId(),
			String.valueOf(groupId), 1);

		ObjectEntry objectEntry2 = _defaultObjectEntryManager.copyObjectEntry(
			_createDTOConverterContext(adminUser), objectEntry1.getId(),
			destinationObjectEntryFolder.getObjectEntryFolderId(), false);

		Assert.assertEquals(
			objectEntry1.getPropertyValue("textObjectFieldName"),
			objectEntry2.getPropertyValue("textObjectFieldName"));

		ObjectEntry objectEntry3 = _defaultObjectEntryManager.copyObjectEntry(
			_createDTOConverterContext(adminUser), objectEntry1.getId(),
			destinationObjectEntryFolder.getObjectEntryFolderId(), true);

		Assert.assertEquals(
			objectEntry1.getPropertyValue("textObjectFieldName"),
			objectEntry3.getPropertyValue("textObjectFieldName"));

		Assert.assertNull(
			_objectEntryLocalService.fetchObjectEntry(objectEntry2.getId()));
		Assert.assertEquals(
			String.valueOf(
				destinationObjectEntryFolder.getObjectEntryFolderId()),
			String.valueOf(objectEntry3.getObjectEntryFolderId()));
	}

	private void _testCopyObjectEntryWithAttachmentObjectField(
			BiConsumer<Long, Long> fileEntryIdAssertionBiConsumer, long groupId,
			ObjectDefinition objectDefinition,
			ObjectEntryFolder objectEntryFolder, String objectFieldName)
		throws Exception {

		com.liferay.portal.kernel.repository.model.FileEntry
			serviceBuilderFileEntry = TempFileEntryUtil.addTempFileEntry(
				groupId, adminUser.getUserId(), objectDefinition.getPortletId(),
				TempFileEntryUtil.getTempFileName(
					RandomTestUtil.randomString() + ".txt"),
				FileUtil.createTempFile(DLTestUtil.randomTextFileBytes()),
				ContentTypes.TEXT_PLAIN);

		ObjectEntry objectEntry = _defaultObjectEntryManager.addObjectEntry(
			_createDTOConverterContext(adminUser), objectDefinition,
			new ObjectEntry() {
				{
					objectEntryFolderId =
						objectEntryFolder.getObjectEntryFolderId();
					properties = HashMapBuilder.<String, Object>put(
						objectFieldName,
						serviceBuilderFileEntry.getFileEntryId()
					).build();
				}
			},
			String.valueOf(groupId));

		long originalFileEntryId = MapUtil.getLong(
			_objectEntryLocalService.getValues(objectEntry.getId()),
			objectFieldName);

		Assert.assertTrue(originalFileEntryId > 0);

		ObjectEntry copiedObjectEntry =
			_defaultObjectEntryManager.copyObjectEntry(
				_createDTOConverterContext(adminUser), objectEntry.getId(),
				objectEntryFolder.getObjectEntryFolderId(), false);

		long copiedFileEntryId = MapUtil.getLong(
			_objectEntryLocalService.getValues(copiedObjectEntry.getId()),
			objectFieldName);

		Assert.assertTrue(copiedFileEntryId > 0);

		fileEntryIdAssertionBiConsumer.accept(
			originalFileEntryId, copiedFileEntryId);
	}

	private void _testCopyObjectEntryWithAttachmentObjectField(
			long groupId, ObjectEntryFolder objectEntryFolder)
		throws Exception {

		ObjectDefinition objectDefinition = _addObjectDefinition(
			Arrays.asList(
				new AttachmentObjectFieldBuilder(
				).labelMap(
					RandomTestUtil.randomLocaleStringMap()
				).name(
					"attachmentObjectFieldName1"
				).objectFieldSettings(
					Arrays.asList(
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.
								NAME_ACCEPTED_FILE_EXTENSIONS
						).value(
							"txt"
						).build(),
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.NAME_FILE_SOURCE
						).value(
							ObjectFieldSettingConstants.
								VALUE_USER_COMPUTER_TO_CMS_BASIC_DOCUMENT
						).build(),
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.NAME_MAX_FILE_SIZE
						).value(
							"100"
						).build(),
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.
								NAME_SHOW_FILES_IN_LIBRARY
						).value(
							"false"
						).build())
				).build(),
				new AttachmentObjectFieldBuilder(
				).labelMap(
					RandomTestUtil.randomLocaleStringMap()
				).name(
					"attachmentObjectFieldName2"
				).objectFieldSettings(
					Arrays.asList(
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.
								NAME_ACCEPTED_FILE_EXTENSIONS
						).value(
							"txt"
						).build(),
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.NAME_FILE_SOURCE
						).value(
							ObjectFieldSettingConstants.
								VALUE_USER_COMPUTER_TO_CMS_BASIC_DOCUMENT
						).build(),
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.NAME_MAX_FILE_SIZE
						).value(
							"100"
						).build(),
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.
								NAME_SHOW_FILES_IN_LIBRARY
						).value(
							"true"
						).build(),
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.NAME_STORAGE_DEPOT_GROUP
						).value(
							String.valueOf(groupId)
						).build(),
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.
								NAME_STORAGE_DL_FOLDER_PATH
						).value(
							RandomTestUtil.randomString()
						).build())
				).build()),
			ObjectDefinitionConstants.SCOPE_DEPOT);

		_objectDefinitionSettingLocalService.addObjectDefinitionSetting(
			TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			ObjectDefinitionSettingConstants.NAME_ACCEPTED_GROUP_IDS,
			String.valueOf(groupId));

		_testCopyObjectEntryWithAttachmentObjectField(
			(originalFileEntryId, copiedFileEntryId) -> Assert.assertNotEquals(
				(long)originalFileEntryId, (long)copiedFileEntryId),
			groupId, objectDefinition, objectEntryFolder,
			"attachmentObjectFieldName1");
		_testCopyObjectEntryWithAttachmentObjectField(
			(originalFileEntryId, copiedFileEntryId) -> Assert.assertEquals(
				(long)originalFileEntryId, (long)copiedFileEntryId),
			groupId, objectDefinition, objectEntryFolder,
			"attachmentObjectFieldName2");

		objectDefinitionLocalService.deleteObjectDefinition(
			objectDefinition.getObjectDefinitionId());
	}

	private void _testCopyObjectEntryWithObjectRelationship(
			ObjectDefinition childObjectDefinition, long groupId,
			ObjectEntryFolder objectEntryFolder,
			ObjectDefinition parentObjectDefinition,
			int relatedObjectEntriesSize, String type)
		throws Exception {

		// With inheritance

		ObjectRelationship objectRelationship =
			_objectRelationshipLocalService.addObjectRelationship(
				null, adminUser.getUserId(),
				parentObjectDefinition.getObjectDefinitionId(),
				childObjectDefinition.getObjectDefinitionId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_CASCADE, null, true,
				RandomTestUtil.randomLocaleStringMap(), StringUtil.randomId(),
				false, type, null);

		ObjectEntry parentObjectEntry =
			_defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, parentObjectDefinition,
				new ObjectEntry() {
					{
						objectEntryFolderId =
							objectEntryFolder.getObjectEntryFolderId();
						properties = HashMapBuilder.<String, Object>put(
							"textObjectFieldName", RandomTestUtil.randomString()
						).build();
					}
				},
				String.valueOf(groupId));

		for (int i = 0; i < relatedObjectEntriesSize; i++) {
			_defaultObjectEntryManager.addRelatedObjectEntry(
				_simpleDTOConverterContext,
				parentObjectEntry.getExternalReferenceCode(),
				new ObjectEntry() {
					{
						objectEntryFolderId =
							objectEntryFolder.getObjectEntryFolderId();
						properties = HashMapBuilder.<String, Object>put(
							"textObjectFieldName", RandomTestUtil.randomString()
						).build();
					}
				},
				objectRelationship, String.valueOf(groupId));
		}

		ObjectEntry copiedParentObjectEntry =
			_defaultObjectEntryManager.copyObjectEntry(
				_simpleDTOConverterContext, parentObjectEntry.getId(),
				objectEntryFolder.getObjectEntryFolderId(), false);

		Page<ObjectEntry> page =
			_defaultObjectEntryManager.getRelatedObjectEntries(
				_simpleDTOConverterContext, copiedParentObjectEntry.getId(),
				objectRelationship, null);

		Collection<ObjectEntry> objectEntries = page.getItems();

		Assert.assertEquals(
			objectEntries.toString(), relatedObjectEntriesSize,
			objectEntries.size());

		for (ObjectEntry copiedChildObjectEntry : objectEntries) {
			Status status = copiedChildObjectEntry.getStatus();

			AssertUtils.assertEquals(
				WorkflowConstants.STATUS_DRAFT, status.getCode());
		}

		page = _defaultObjectEntryManager.getRelatedObjectEntries(
			_simpleDTOConverterContext, parentObjectEntry.getId(),
			objectRelationship, null);

		objectEntries = page.getItems();

		Assert.assertEquals(
			objectEntries.toString(), relatedObjectEntriesSize,
			objectEntries.size());

		// Without inheritance

		objectRelationship =
			_objectRelationshipLocalService.updateObjectRelationship(
				objectRelationship.getExternalReferenceCode(),
				objectRelationship.getObjectRelationshipId(), 0,
				objectRelationship.getDeletionType(), null, false,
				objectRelationship.getLabelMap(), null);

		copiedParentObjectEntry = _defaultObjectEntryManager.copyObjectEntry(
			_simpleDTOConverterContext, parentObjectEntry.getId(),
			objectEntryFolder.getObjectEntryFolderId(), false);

		page = _defaultObjectEntryManager.getRelatedObjectEntries(
			_simpleDTOConverterContext, copiedParentObjectEntry.getId(),
			objectRelationship, null);

		objectEntries = page.getItems();

		Assert.assertEquals(objectEntries.toString(), 0, objectEntries.size());
	}

	private void _testCopyObjectEntryWithRelatedObjectEntries(
			long groupId, ObjectEntryFolder objectEntryFolder)
		throws Exception {

		// Many to many relationship

		ObjectDefinition parentObjectDefinition = _addObjectDefinition(
			ObjectDefinitionConstants.SCOPE_DEPOT);

		parentObjectDefinition.setEnableObjectEntryDraft(true);

		parentObjectDefinition =
			objectDefinitionLocalService.updateObjectDefinition(
				parentObjectDefinition);

		_objectDefinitionSettingLocalService.addObjectDefinitionSetting(
			TestPropsValues.getUserId(),
			parentObjectDefinition.getObjectDefinitionId(),
			ObjectDefinitionSettingConstants.NAME_ACCEPTED_GROUP_IDS,
			String.valueOf(groupId));

		ObjectDefinition childObjectDefinition = _addObjectDefinition(
			ObjectDefinitionConstants.SCOPE_DEPOT);

		childObjectDefinition.setEnableObjectEntryDraft(true);

		childObjectDefinition =
			objectDefinitionLocalService.updateObjectDefinition(
				childObjectDefinition);

		_objectDefinitionSettingLocalService.addObjectDefinitionSetting(
			TestPropsValues.getUserId(),
			childObjectDefinition.getObjectDefinitionId(),
			ObjectDefinitionSettingConstants.NAME_ACCEPTED_GROUP_IDS,
			String.valueOf(groupId));

		ObjectRelationship manyToManyObjectRelationship =
			_objectRelationshipLocalService.addObjectRelationship(
				null, adminUser.getUserId(),
				parentObjectDefinition.getObjectDefinitionId(),
				childObjectDefinition.getObjectDefinitionId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_DISASSOCIATE, null,
				false, RandomTestUtil.randomLocaleStringMap(),
				StringUtil.randomId(), false,
				ObjectRelationshipConstants.TYPE_MANY_TO_MANY, null);

		ObjectEntry parentObjectEntry =
			_defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, parentObjectDefinition,
				new ObjectEntry() {
					{
						objectEntryFolderId =
							objectEntryFolder.getObjectEntryFolderId();
						properties = HashMapBuilder.<String, Object>put(
							"textObjectFieldName", RandomTestUtil.randomString()
						).build();
					}
				},
				String.valueOf(groupId));

		ObjectEntry childObjectEntry1 =
			_defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, childObjectDefinition,
				new ObjectEntry() {
					{
						objectEntryFolderId =
							objectEntryFolder.getObjectEntryFolderId();
						properties = HashMapBuilder.<String, Object>put(
							"textObjectFieldName", RandomTestUtil.randomString()
						).build();
					}
				},
				String.valueOf(groupId));
		ObjectEntry childObjectEntry2 =
			_defaultObjectEntryManager.addObjectEntry(
				_simpleDTOConverterContext, childObjectDefinition,
				new ObjectEntry() {
					{
						objectEntryFolderId =
							objectEntryFolder.getObjectEntryFolderId();
						properties = HashMapBuilder.<String, Object>put(
							"textObjectFieldName", RandomTestUtil.randomString()
						).build();
					}
				},
				String.valueOf(groupId));

		ObjectRelationshipTestUtil.relateObjectEntries(
			parentObjectEntry.getId(), childObjectEntry1.getId(),
			manyToManyObjectRelationship, adminUser.getUserId());
		ObjectRelationshipTestUtil.relateObjectEntries(
			parentObjectEntry.getId(), childObjectEntry2.getId(),
			manyToManyObjectRelationship, adminUser.getUserId());

		ObjectEntry copiedParentObjectEntry =
			_defaultObjectEntryManager.copyObjectEntry(
				_simpleDTOConverterContext, parentObjectEntry.getId(),
				objectEntryFolder.getObjectEntryFolderId(), false);

		Page<ObjectEntry> page =
			_defaultObjectEntryManager.getRelatedObjectEntries(
				_simpleDTOConverterContext, copiedParentObjectEntry.getId(),
				manyToManyObjectRelationship, null);

		Collection<ObjectEntry> objectEntries = page.getItems();

		Assert.assertEquals(objectEntries.toString(), 2, objectEntries.size());

		page = _defaultObjectEntryManager.getRelatedObjectEntries(
			_simpleDTOConverterContext, parentObjectEntry.getId(),
			manyToManyObjectRelationship, null);

		objectEntries = page.getItems();

		Assert.assertEquals(objectEntries.toString(), 2, objectEntries.size());

		_testCopyObjectEntryWithObjectRelationship(
			childObjectDefinition, groupId, objectEntryFolder,
			parentObjectDefinition, 1,
			ObjectRelationshipConstants.TYPE_ONE_TO_ONE);
		_testCopyObjectEntryWithObjectRelationship(
			childObjectDefinition, groupId, objectEntryFolder,
			parentObjectDefinition, 2,
			ObjectRelationshipConstants.TYPE_ONE_TO_MANY);

		objectDefinitionLocalService.deleteObjectDefinition(
			childObjectDefinition.getObjectDefinitionId());
		objectDefinitionLocalService.deleteObjectDefinition(
			parentObjectDefinition.getObjectDefinitionId());
	}

	private void _testDeleteObjectEntryWithAccountEntryRestricted2(
			String actionId, Tree tree)
		throws Exception {

		Node rootNode = tree.getRootNode();

		Iterator<Node> iterator = tree.iterator(
			TreeConstants.ITERATOR_TYPE_POST_ORDER);

		while (iterator.hasNext()) {
			Node node = iterator.next();

			Node parentNode = node.getParentNode();

			if (parentNode == null) {
				com.liferay.object.model.ObjectEntry rootObjectEntry =
					_objectEntryLocalService.getObjectEntry(
						rootNode.getPrimaryKey());

				AssertUtils.assertFailure(
					PrincipalException.MustHavePermission.class,
					StringBundler.concat(
						"User ", _user.getUserId(), " must have ", actionId,
						" permission for ",
						_rootObjectDefinition.getClassName(), StringPool.SPACE,
						rootNode.getPrimaryKey()),
					() -> _defaultObjectEntryManager.deleteObjectEntry(
						objectDefinitionLocalService.fetchObjectDefinition(
							rootObjectEntry.getObjectDefinitionId()),
						rootNode.getPrimaryKey()));

				continue;
			}

			Edge edge = node.getEdge();

			AssertUtils.assertFailure(
				PrincipalException.MustHavePermission.class,
				StringBundler.concat(
					"User ", _user.getUserId(), " must have ", actionId,
					" permission for ", _rootObjectDefinition.getClassName(),
					StringPool.SPACE, rootNode.getPrimaryKey()),
				() -> _defaultObjectEntryManager.deleteRelatedObjectEntry(
					node.getPrimaryKey(),
					_objectRelationshipLocalService.getObjectRelationship(
						edge.getObjectRelationshipId()),
					parentNode.getPrimaryKey()));
		}
	}

	private void _testDeleteRelatedObjectEntry(
			ObjectDefinition objectDefinitionAA, ObjectEntry objectEntryA,
			ObjectEntry objectEntryB, ObjectRelationship objectRelationshipA_AA,
			ObjectRelationship objectRelationshipB_AA,
			ObjectField objectRelationshipA_AAObjectField2,
			ObjectField objectRelationshipB_AAObjectField2, String scopeKey,
			UnsafeTriConsumer
				<ObjectEntry, ObjectEntry, ObjectRelationship, Exception>
					unsafeTriConsumer)
		throws Exception {

		ObjectEntry objectEntryAA1 = _addObjectEntry(
			objectDefinitionAA,
			new ObjectEntry() {
				{
					properties = new HashMap<>(Collections.emptyMap());
				}
			},
			scopeKey);

		_defaultObjectEntryManager.deleteObjectEntry(
			objectDefinitionAA, objectEntryAA1.getId());

		Assert.assertNull(
			_objectEntryLocalService.fetchObjectEntry(objectEntryAA1.getId()));

		ObjectEntry objectEntryAA2 =
			_defaultObjectEntryManager.addRelatedObjectEntry(
				_createDTOConverterContext(),
				objectEntryA.getExternalReferenceCode(),
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							objectRelationshipA_AAObjectField2::getName,
							objectEntryA.getId()
						).build();
					}
				},
				objectRelationshipA_AA, scopeKey);

		AssertUtils.assertFailure(
			NoSuchObjectEntryException.class,
			StringBundler.concat(
				"No ObjectEntry exists with the key {",
				objectRelationshipB_AAObjectField2.getName(), "=",
				objectEntryB.getId(), ", objectEntryId=",
				objectEntryAA2.getId(), "}"),
			() -> unsafeTriConsumer.accept(
				objectEntryB, objectEntryAA2, objectRelationshipB_AA));

		unsafeTriConsumer.accept(
			objectEntryA, objectEntryAA2, objectRelationshipA_AA);

		Assert.assertNull(
			_objectEntryLocalService.fetchObjectEntry(objectEntryAA2.getId()));
	}

	private void
			_testGetObjectEntriesFilterByEmptyRelationshipExternalReferenceCode(
				String filterString, Long... expectedObjectEntryIds)
		throws Exception {

		Page<ObjectEntry> page = getObjectEntries(
			HashMapBuilder.put(
				"filter", filterString
			).build(),
			null);

		List<Long> actualObjectEntryIds = new ArrayList<>();

		for (ObjectEntry objectEntry : page.getItems()) {
			actualObjectEntryIds.add(objectEntry.getId());
		}

		Assert.assertEquals(
			page.toString(), Arrays.asList(expectedObjectEntryIds),
			actualObjectEntryIds);
	}

	private void
			_testGetObjectEntriesFilterBySystemObjectRelationshipExternalReferenceCode(
				String filterString, ObjectDefinition objectDefinition,
				Long... expectedObjectEntryIds)
		throws Exception {

		Page<ObjectEntry> page = _defaultObjectEntryManager.getObjectEntries(
			companyId, objectDefinition, null, null, dtoConverterContext,
			filterString, null, null, null);

		List<Long> actualObjectEntryIds = TransformUtil.transform(
			page.getItems(), ObjectEntry::getId);

		Assert.assertEquals(
			page.toString(), Arrays.asList(expectedObjectEntryIds),
			actualObjectEntryIds);
	}

	private void _testGetObjectEntriesWithAccountEntryRestricted2(
			Tree tree, int objectEntriesSize, int relatedObjectEntriesSize)
		throws Exception {

		Iterator<Node> iterator = tree.iterator();

		Node rootNode = iterator.next();

		com.liferay.object.model.ObjectEntry objectEntry =
			_objectEntryLocalService.getObjectEntry(rootNode.getPrimaryKey());

		ObjectDefinition rootObjectDefinition =
			objectDefinitionLocalService.getObjectDefinition(
				objectEntry.getObjectDefinitionId());

		_assertObjectEntriesSize1(
			objectDefinitionLocalService.getObjectDefinition(
				objectEntry.getObjectDefinitionId()),
			objectEntriesSize);

		while (iterator.hasNext()) {
			Node node = iterator.next();

			Node parentNode = node.getParentNode();

			Edge edge = node.getEdge();

			ObjectRelationship objectRelationship =
				_objectRelationshipLocalService.getObjectRelationship(
					edge.getObjectRelationshipId());

			if (relatedObjectEntriesSize == 0) {
				AssertUtils.assertFailure(
					PrincipalException.MustHavePermission.class,
					StringBundler.concat(
						"User ", _user.getUserId(),
						" must have VIEW permission for ",
						rootObjectDefinition.getClassName(), StringPool.SPACE,
						rootNode.getPrimaryKey()),
					() -> _defaultObjectEntryManager.getRelatedObjectEntries(
						_createDTOConverterContext(),
						parentNode.getPrimaryKey(), objectRelationship, null));
			}
			else {
				Page<ObjectEntry> objectEntryPage =
					_defaultObjectEntryManager.getRelatedObjectEntries(
						_createDTOConverterContext(),
						parentNode.getPrimaryKey(), objectRelationship, null);

				Assert.assertEquals(
					relatedObjectEntriesSize, objectEntryPage.getTotalCount());
			}
		}
	}

	private void _testGetObjectEntriesWithPreferredLocale(
			Locale locale, ObjectDefinition objectDefinition, String search,
			long size)
		throws Exception {

		Page<ObjectEntry> page = _defaultObjectEntryManager.getObjectEntries(
			companyId, objectDefinition, null, null,
			new DefaultDTOConverterContext(
				false, Collections.emptyMap(), dtoConverterRegistry, null,
				locale, null, adminUser),
			(Filter)null, null, search, null);

		Collection<ObjectEntry> objectEntries = page.getItems();

		Assert.assertEquals(
			objectEntries.toString(), size, objectEntries.size());
	}

	private void _testGetObjectEntryWithSubscribedObjectEntryFolder(
			ObjectEntryFolder expectedObjectEntryFolder,
			ObjectDefinition objectDefinition, long objectEntryId)
		throws Exception {

		NestedFieldsContextThreadLocal.setNestedFieldsContext(
			new NestedFieldsContext(
				1, null,
				Collections.singletonList(
					"systemProperties.subscribedObjectEntryFolderBrief"),
				null, null, null));

		ObjectEntry objectEntry = _defaultObjectEntryManager.getObjectEntry(
			dtoConverterContext, objectDefinition, objectEntryId);

		SystemProperties systemProperties = objectEntry.getSystemProperties();

		if (expectedObjectEntryFolder == null) {
			Assert.assertNull(
				systemProperties.getSubscribedObjectEntryFolderBrief());

			return;
		}

		SubscribedObjectEntryFolderBrief subscribedObjectEntryFolderBrief =
			systemProperties.getSubscribedObjectEntryFolderBrief();

		Assert.assertEquals(
			expectedObjectEntryFolder.getExternalReferenceCode(),
			subscribedObjectEntryFolderBrief.getExternalReferenceCode());
		Assert.assertEquals(
			Long.valueOf(expectedObjectEntryFolder.getObjectEntryFolderId()),
			subscribedObjectEntryFolderBrief.getId());
		Assert.assertEquals(
			expectedObjectEntryFolder.getName(),
			subscribedObjectEntryFolderBrief.getTitle());
	}

	private void _testGetRelatedObjectEntries(
			ObjectEntry objectEntryA, ObjectRelationship objectRelationshipA_AA,
			String scopeKey,
			UnsafeTriFunction
				<String, String, Sort[], Page<ObjectEntry>, Exception>
					unsafeTriFunction)
		throws Exception {

		// Equals expression

		ObjectEntry objectEntryAA1 =
			_defaultObjectEntryManager.addRelatedObjectEntry(
				_simpleDTOConverterContext,
				objectEntryA.getExternalReferenceCode(),
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"textObjectFieldName", "textObjectFieldValue1"
						).build();
					}
				},
				objectRelationshipA_AA, scopeKey);
		ObjectEntry objectEntryAA2 =
			_defaultObjectEntryManager.addRelatedObjectEntry(
				_simpleDTOConverterContext,
				objectEntryA.getExternalReferenceCode(),
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"textObjectFieldName", "textObjectFieldValue2"
						).build();
					}
				},
				objectRelationshipA_AA, scopeKey);

		assertEquals(
			unsafeTriFunction.apply(
				buildEqualsExpressionFilterString(
					"textObjectFieldName", "textObjectFieldValue1"),
				null, null),
			Page.of(List.of(objectEntryAA1), null, 1));
		assertEquals(
			unsafeTriFunction.apply(
				buildEqualsExpressionFilterString(
					"textObjectFieldName", "textObjectFieldValue2"),
				null, null),
			Page.of(List.of(objectEntryAA2), null, 1));

		// Search

		assertEquals(
			unsafeTriFunction.apply(null, "textObjectFieldValue", null),
			Page.of(List.of(objectEntryAA1, objectEntryAA2), null, 2));
		assertEquals(
			unsafeTriFunction.apply(null, "textObjectFieldValue1", null),
			Page.of(List.of(objectEntryAA1), null, 1));

		// Sort

		assertEquals(
			unsafeTriFunction.apply(
				null, null, getSorts("textObjectFieldName:asc")),
			Page.of(List.of(objectEntryAA1, objectEntryAA2), null, 2));
		assertEquals(
			unsafeTriFunction.apply(
				null, null, getSorts("textObjectFieldName:desc")),
			Page.of(List.of(objectEntryAA2, objectEntryAA1), null, 2));

		_objectEntryLocalService.deleteObjectEntry(objectEntryAA1.getId());
		_objectEntryLocalService.deleteObjectEntry(objectEntryAA2.getId());
	}

	private void _testGetRelatedObjectEntriesWithRootObjectEntryId(
			ObjectDefinition objectDefinitionA,
			ObjectDefinition objectDefinitionAA,
			ObjectDefinition objectDefinitionB, ObjectEntry objectEntryA,
			ObjectEntry objectEntryB, ObjectRelationship objectRelationshipA_AA,
			ObjectRelationship objectRelationshipB_AA, String scopeKey,
			UnsafeBiFunction
				<ObjectEntry, ObjectRelationship, Page<ObjectEntry>, Exception>
					unsafeBiFunction)
		throws Exception {

		// User with permission to view object definition A

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(adminUser));

		PrincipalThreadLocal.setName(adminUser.getUserId());

		ObjectEntry objectEntryA_AA =
			_defaultObjectEntryManager.addRelatedObjectEntry(
				_simpleDTOConverterContext,
				objectEntryA.getExternalReferenceCode(),
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"textObjectFieldName", RandomTestUtil.randomString()
						).build();
					}
				},
				objectRelationshipA_AA, scopeKey);

		ObjectEntry objectEntryB_AA =
			_defaultObjectEntryManager.addRelatedObjectEntry(
				_simpleDTOConverterContext,
				objectEntryB.getExternalReferenceCode(),
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							"textObjectFieldName", RandomTestUtil.randomString()
						).build();
					}
				},
				objectRelationshipB_AA, scopeKey);

		ObjectEntry objectEntryAA = _defaultObjectEntryManager.addObjectEntry(
			_simpleDTOConverterContext, objectDefinitionAA,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"textObjectFieldName", RandomTestUtil.randomString()
					).build();
				}
			},
			scopeKey);

		_user = _addUser();

		_addRoleUser(new String[] {ActionKeys.VIEW}, objectDefinitionA, _user);

		assertEquals(
			unsafeBiFunction.apply(objectEntryA, objectRelationshipA_AA),
			Page.of(List.of(objectEntryA_AA), null, 1));
		assertEquals(
			_objectEntryManager.getObjectEntries(
				TestPropsValues.getCompanyId(), objectDefinitionAA, scopeKey,
				null, _createDTOConverterContext(), (String)null, null, null,
				null),
			Page.of(Collections.emptyList(), null, 0));

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have VIEW permission for ",
				objectDefinitionB.getClassName(), StringPool.SPACE,
				objectEntryB.getId()),
			() -> unsafeBiFunction.apply(objectEntryB, objectRelationshipB_AA));

		// User with permission to view object definition AA

		_user = _addUser();

		_addRoleUser(new String[] {ActionKeys.VIEW}, objectDefinitionAA, _user);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have VIEW permission for ",
				objectDefinitionA.getClassName(), StringPool.SPACE,
				objectEntryA.getId()),
			() -> unsafeBiFunction.apply(objectEntryA, objectRelationshipA_AA));

		assertEquals(
			_objectEntryManager.getObjectEntries(
				TestPropsValues.getCompanyId(), objectDefinitionAA, scopeKey,
				null, _createDTOConverterContext(), (String)null, null, null,
				null),
			Page.of(List.of(objectEntryAA), null, 1));

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have VIEW permission for ",
				objectDefinitionB.getClassName(), StringPool.SPACE,
				objectEntryB.getId()),
			() -> unsafeBiFunction.apply(objectEntryB, objectRelationshipB_AA));

		// User with permission to view object definition B

		_user = _addUser();

		_addRoleUser(new String[] {ActionKeys.VIEW}, objectDefinitionB, _user);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have VIEW permission for ",
				objectDefinitionA.getClassName(), StringPool.SPACE,
				objectEntryA.getId()),
			() -> _defaultObjectEntryManager.getRelatedObjectEntries(
				_createDTOConverterContext(), objectEntryA.getId(),
				objectRelationshipA_AA, null));

		assertEquals(
			_objectEntryManager.getObjectEntries(
				TestPropsValues.getCompanyId(), objectDefinitionAA, scopeKey,
				null, _createDTOConverterContext(), (String)null, null, null,
				null),
			Page.of(Collections.emptyList(), null, 0));
		assertEquals(
			unsafeBiFunction.apply(objectEntryB, objectRelationshipB_AA),
			Page.of(List.of(objectEntryB_AA), null, 1));

		// User with permission to view object definitions A, AA, and B

		_user = _addUser();

		_addRoleUser(new String[] {ActionKeys.VIEW}, objectDefinitionA, _user);
		_addRoleUser(new String[] {ActionKeys.VIEW}, objectDefinitionAA, _user);
		_addRoleUser(new String[] {ActionKeys.VIEW}, objectDefinitionB, _user);

		assertEquals(
			unsafeBiFunction.apply(objectEntryA, objectRelationshipA_AA),
			Page.of(List.of(objectEntryA_AA), null, 1));
		assertEquals(
			_objectEntryManager.getObjectEntries(
				TestPropsValues.getCompanyId(), objectDefinitionAA, scopeKey,
				null, _createDTOConverterContext(), (String)null, null, null,
				null),
			Page.of(List.of(objectEntryAA), null, 1));
		assertEquals(
			unsafeBiFunction.apply(objectEntryB, objectRelationshipB_AA),
			Page.of(List.of(objectEntryB_AA), null, 1));

		_objectEntryLocalService.deleteObjectEntry(objectEntryAA.getId());
		_objectEntryLocalService.deleteObjectEntry(objectEntryA_AA.getId());
		_objectEntryLocalService.deleteObjectEntry(objectEntryB_AA.getId());
	}

	private void _testGetRelatedObjectEntry(
			UnsafeTriFunction
				<ObjectEntry, ObjectEntry, ObjectRelationship, ObjectEntry,
				 Exception> unsafeTriFunction)
		throws Exception {

		ObjectEntry objectEntryAA1 = _addObjectEntry(
			_companyObjectDefinitionAA, Collections.emptyMap());

		AssertUtils.assertFailure(
			NoSuchObjectEntryException.class,
			StringBundler.concat(
				"No ObjectEntry exists with the key {",
				_companyObjectRelationshipA_AAObjectField2.getName(), "=",
				_companyObjectEntryA.getId(), ", objectEntryId=",
				objectEntryAA1.getId(), "}"),
			() -> unsafeTriFunction.apply(
				_companyObjectEntryA, objectEntryAA1,
				_companyObjectRelationshipA_AA));
		AssertUtils.assertFailure(
			NoSuchObjectEntryException.class,
			StringBundler.concat(
				"No ObjectEntry exists with the key {",
				_companyObjectRelationshipB_AAObjectField2.getName(), "=",
				_companyObjectEntryB.getId(), ", objectEntryId=",
				objectEntryAA1.getId(), "}"),
			() -> unsafeTriFunction.apply(
				_companyObjectEntryB, objectEntryAA1,
				_companyObjectRelationshipB_AA));

		Assert.assertNotNull(
			_defaultObjectEntryManager.getObjectEntry(
				dtoConverterContext, _companyObjectDefinitionAA,
				objectEntryAA1.getId()));

		ObjectEntry objectEntryAA2 =
			_defaultObjectEntryManager.addRelatedObjectEntry(
				_createDTOConverterContext(),
				_companyObjectEntryA.getExternalReferenceCode(),
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							_companyObjectRelationshipA_AAObjectField2::getName,
							_companyObjectEntryA.getId()
						).build();
					}
				},
				_companyObjectRelationshipA_AA,
				ObjectDefinitionConstants.SCOPE_COMPANY);

		Assert.assertNotNull(
			unsafeTriFunction.apply(
				_companyObjectEntryA, objectEntryAA2,
				_companyObjectRelationshipA_AA));

		AssertUtils.assertFailure(
			NoSuchObjectEntryException.class,
			StringBundler.concat(
				"No ObjectEntry exists with the key {",
				_companyObjectRelationshipB_AAObjectField2.getName(), "=",
				_companyObjectEntryB.getId(), ", objectEntryId=",
				objectEntryAA2.getId(), "}"),
			() -> unsafeTriFunction.apply(
				_companyObjectEntryB, objectEntryAA2,
				_companyObjectRelationshipB_AA));
		AssertUtils.assertFailure(
			NoSuchObjectEntryException.class,
			StringBundler.concat(
				"No ObjectEntry exists with the key {objectEntryId=",
				objectEntryAA2.getId(), ", rootObjectEntryId=0}"),
			() -> _defaultObjectEntryManager.getObjectEntry(
				dtoConverterContext, _companyObjectDefinitionAA,
				objectEntryAA2.getId()));
	}

	private void _testMoveObjectEntry(
			Object expectedObjectFieldValue, long objectEntryFolderId,
			long objectEntryId)
		throws Exception {

		ObjectEntry objectEntry = _defaultObjectEntryManager.moveObjectEntry(
			_createDTOConverterContext(adminUser), objectEntryId,
			objectEntryFolderId, false);

		Assert.assertEquals(
			objectEntryFolderId, (long)objectEntry.getObjectEntryFolderId());
		Assert.assertEquals(
			String.valueOf(expectedObjectFieldValue),
			String.valueOf(
				objectEntry.getPropertyValue("textObjectFieldName")));
	}

	private void _testMoveObjectEntryDuplicateName(
			long groupId, ObjectEntryFolder destinationObjectEntryFolder,
			ObjectEntryFolder sourceObjectEntryFolder)
		throws Exception {

		ObjectEntry objectEntry1 = _addObjectEntry(
			_objectDefinition7,
			destinationObjectEntryFolder.getObjectEntryFolderId(),
			String.valueOf(groupId), 1);

		ObjectEntry objectEntry2 = _defaultObjectEntryManager.copyObjectEntry(
			_createDTOConverterContext(adminUser), objectEntry1.getId(),
			sourceObjectEntryFolder.getObjectEntryFolderId(), false);

		objectEntry2 = _defaultObjectEntryManager.moveObjectEntry(
			_createDTOConverterContext(adminUser), objectEntry2.getId(),
			destinationObjectEntryFolder.getObjectEntryFolderId(), false);

		Assert.assertEquals(
			String.valueOf(
				destinationObjectEntryFolder.getObjectEntryFolderId()),
			String.valueOf(objectEntry2.getObjectEntryFolderId()));
		Assert.assertEquals(
			objectEntry1.getPropertyValue("textObjectFieldName") + " (Copy)",
			objectEntry2.getPropertyValue("textObjectFieldName"));
	}

	private void _testMoveObjectEntryGroup(
			long groupId, ObjectDefinitionSetting objectDefinitionSetting)
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry();

		ObjectEntryFolder objectEntryFolder =
			_objectEntryFolderLocalService.addObjectEntryFolder(
				RandomTestUtil.randomString(), depotEntry.getGroupId(),
				adminUser.getUserId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null, null, RandomTestUtil.randomString(),
				ServiceContextTestUtil.getServiceContext());

		ObjectEntry objectEntry1 = _addObjectEntry(
			_objectDefinition7,
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			String.valueOf(groupId), 1);

		Assert.assertThrows(
			ObjectDefinitionScopeException.class,
			() -> _defaultObjectEntryManager.moveObjectEntry(
				_createDTOConverterContext(adminUser), objectEntry1.getId(),
				objectEntryFolder.getObjectEntryFolderId(), false));

		objectDefinitionSetting.setValue(
			StringBundler.concat(
				groupId, StringPool.COMMA, depotEntry.getGroupId()));

		_objectDefinitionSettingLocalService.updateObjectDefinitionSetting(
			objectDefinitionSetting);

		ObjectEntry objectEntry2 = _defaultObjectEntryManager.moveObjectEntry(
			_createDTOConverterContext(adminUser), objectEntry1.getId(),
			objectEntryFolder.getObjectEntryFolderId(), false);

		Assert.assertEquals(
			String.valueOf(objectEntryFolder.getObjectEntryFolderId()),
			String.valueOf(objectEntry2.getObjectEntryFolderId()));
	}

	private void _testMoveObjectEntryReplace(
			long groupId, ObjectEntryFolder sourceObjectEntryFolder,
			ObjectEntryFolder destinationObjectEntryFolder)
		throws Exception {

		ObjectEntry objectEntry1 = _addObjectEntry(
			_objectDefinition7,
			destinationObjectEntryFolder.getObjectEntryFolderId(),
			String.valueOf(groupId), 1);

		ObjectEntry objectEntry2 = _defaultObjectEntryManager.copyObjectEntry(
			_createDTOConverterContext(adminUser), objectEntry1.getId(),
			sourceObjectEntryFolder.getObjectEntryFolderId(), false);

		objectEntry2 = _defaultObjectEntryManager.moveObjectEntry(
			_createDTOConverterContext(adminUser), objectEntry2.getId(),
			destinationObjectEntryFolder.getObjectEntryFolderId(), true);

		Assert.assertEquals(
			objectEntry1.getPropertyValue("textObjectFieldName"),
			objectEntry2.getPropertyValue("textObjectFieldName"));

		Assert.assertNull(
			_objectEntryLocalService.fetchObjectEntry(objectEntry1.getId()));
		Assert.assertEquals(
			String.valueOf(
				destinationObjectEntryFolder.getObjectEntryFolderId()),
			String.valueOf(objectEntry2.getObjectEntryFolderId()));
	}

	private void _testMoveObjectEntryWithDifferentUser(long groupId)
		throws Exception {

		ObjectEntryFolder objectEntryFolder =
			ObjectEntryFolderTestUtil.addObjectEntryFolder(
				groupId, adminUser.getUserId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT);

		PrincipalThreadLocal.setName(adminUser.getUserId());
		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(adminUser));

		ObjectEntry objectEntry = _addObjectEntry(
			_objectDefinition7,
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			String.valueOf(groupId), 1);

		_assertObjectEntryVersionUser(
			adminUser, objectEntry.getId(), adminUser);

		User user = UserTestUtil.addOmniadminUser();

		PrincipalThreadLocal.setName(user.getUserId());
		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));

		objectEntry = _defaultObjectEntryManager.moveObjectEntry(
			_createDTOConverterContext(user), objectEntry.getId(),
			objectEntryFolder.getObjectEntryFolderId(), false);

		_assertObjectEntryVersionUser(adminUser, objectEntry.getId(), user);

		NestedFieldsContext originalNestedFieldsContext =
			NestedFieldsContextThreadLocal.getNestedFieldsContext();

		NestedFieldsContextThreadLocal.setNestedFieldsContext(
			new NestedFieldsContext(
				1, null, Arrays.asList("modifiedBy"), null, null, null));

		objectEntry = _defaultObjectEntryManager.getObjectEntry(
			_createDTOConverterContext(adminUser), _objectDefinition7,
			objectEntry.getId());

		Creator modifiedBy = objectEntry.getModifiedBy();

		Assert.assertEquals(user.getFullName(), modifiedBy.getName());

		NestedFieldsContextThreadLocal.setNestedFieldsContext(null);

		objectEntry = _defaultObjectEntryManager.getObjectEntry(
			_createDTOConverterContext(adminUser), _objectDefinition7,
			objectEntry.getId());

		Assert.assertNull(objectEntry.getModifiedBy());

		NestedFieldsContextThreadLocal.setNestedFieldsContext(
			originalNestedFieldsContext);
	}

	private void _testUpdateObjectEntryWithAccountEntryRestricted2(
			String actionId, Tree tree)
		throws Exception {

		Iterator<Node> iterator = tree.iterator();

		Node rootNode = iterator.next();

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryLocalService.getObjectEntry(rootNode.getPrimaryKey());

		ObjectDefinition rootObjectDefinition =
			objectDefinitionLocalService.fetchObjectDefinition(
				serviceBuilderObjectEntry.getObjectDefinitionId());

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have ", actionId,
				" permission for ", _rootObjectDefinition.getClassName(),
				StringPool.SPACE, serviceBuilderObjectEntry.getObjectEntryId()),
			() -> _defaultObjectEntryManager.updateObjectEntry(
				_simpleDTOConverterContext, rootObjectDefinition,
				rootNode.getPrimaryKey(),
				_defaultObjectEntryManager.getObjectEntry(
					_simpleDTOConverterContext, rootObjectDefinition,
					rootNode.getPrimaryKey())));

		while (iterator.hasNext()) {
			Node node = iterator.next();

			Edge edge = node.getEdge();

			ObjectRelationship objectRelationship =
				_objectRelationshipLocalService.getObjectRelationship(
					edge.getObjectRelationshipId());

			Node parentNode = node.getParentNode();

			AssertUtils.assertFailure(
				PrincipalException.MustHavePermission.class,
				StringBundler.concat(
					"User ", _user.getUserId(), " must have ", actionId,
					" permission for ", _rootObjectDefinition.getClassName(),
					StringPool.SPACE, rootNode.getPrimaryKey()),
				() -> _defaultObjectEntryManager.updateRelatedObjectEntry(
					_simpleDTOConverterContext,
					_defaultObjectEntryManager.getRelatedObjectEntry(
						_simpleDTOConverterContext, node.getPrimaryKey(),
						objectRelationship, parentNode.getPrimaryKey()),
					node.getPrimaryKey(), objectRelationship,
					parentNode.getPrimaryKey()));
		}
	}

	private void _testUpdateObjectEntryWithPortletImportInProcess(
			UnsafeTriFunction
				<ObjectDefinition, Long, ObjectEntry, ObjectEntry, Exception>
					unsafeTriFunction)
		throws Exception {

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		try (AutoCloseable autoCloseable =
				new ExportImportConfigurationTemporarySwapper(
					RandomTestUtil.randomLong())) {

			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
				_objectEntryLocalService.getOrAddEmptyObjectEntry(
					RandomTestUtil.randomString(), TestPropsValues.getGroupId(),
					TestPropsValues.getUserId(),
					objectDefinition.getObjectDefinitionId());

			Assert.assertEquals(
				WorkflowConstants.STATUS_EMPTY,
				serviceBuilderObjectEntry.getStatus());

			_assertObjectEntryStatus(
				WorkflowConstants.STATUS_EMPTY,
				unsafeTriFunction.apply(
					objectDefinition,
					serviceBuilderObjectEntry.getObjectEntryId(),
					new ObjectEntry()));
			_assertObjectEntryStatus(
				WorkflowConstants.STATUS_APPROVED,
				unsafeTriFunction.apply(
					objectDefinition,
					serviceBuilderObjectEntry.getObjectEntryId(),
					new ObjectEntry() {
						{
							setStatus(
								new Status() {
									{
										setCode(
											WorkflowConstants.STATUS_APPROVED);
									}
								});
						}
					}));
			_assertObjectEntryStatus(
				WorkflowConstants.STATUS_APPROVED,
				unsafeTriFunction.apply(
					objectDefinition,
					serviceBuilderObjectEntry.getObjectEntryId(),
					new ObjectEntry() {
						{
							setStatus(
								new Status() {
									{
										setCode(
											WorkflowConstants.STATUS_EXPIRED);
									}
								});
						}
					}));
		}
	}

	private void _testUpdateRelatedObjectEntry(
			ObjectEntry objectEntryA, ObjectRelationship objectRelationshipA_AA,
			ObjectField objectRelationshipA_AAObjectField2,
			ObjectField objectRelationshipB_AAObjectField2, String scopeKey,
			UnsafeBiFunction
				<ObjectEntry, com.liferay.object.model.ObjectEntry, ObjectEntry,
				 Exception> unsafeBiFunction)
		throws Exception {

		ObjectEntry objectEntryAA =
			_defaultObjectEntryManager.addRelatedObjectEntry(
				_createDTOConverterContext(),
				objectEntryA.getExternalReferenceCode(),
				new ObjectEntry() {
					{
						properties = HashMapBuilder.<String, Object>put(
							objectRelationshipA_AAObjectField2::getName,
							objectEntryA.getId()
						).build();
					}
				},
				objectRelationshipA_AA, scopeKey);

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryLocalService.getObjectEntry(objectEntryAA.getId());

		ObjectEntry objectEntry = new ObjectEntry() {
			{
				properties = HashMapBuilder.<String, Object>put(
					objectRelationshipA_AAObjectField2::getName,
					RandomTestUtil.randomInt()
				).put(
					objectRelationshipB_AAObjectField2::getName,
					RandomTestUtil.randomInt()
				).build();
			}
		};

		objectEntry = unsafeBiFunction.apply(
			objectEntry, serviceBuilderObjectEntry);

		Assert.assertEquals(
			objectEntryA.getId(),
			objectEntry.getPropertyValue(
				objectRelationshipA_AAObjectField2.getName()));
		Assert.assertNull(
			objectEntry.getPropertyValue(
				objectRelationshipB_AAObjectField2.getName()));

		serviceBuilderObjectEntry = _objectEntryLocalService.getObjectEntry(
			objectEntry.getId());

		Assert.assertEquals(
			GetterUtil.getLong(objectEntryA.getId()),
			serviceBuilderObjectEntry.getRootObjectEntryId());

		_objectEntryLocalService.deleteObjectEntry(
			serviceBuilderObjectEntry.getObjectEntryId());
	}

	private void _updateAndAssertObjectEntryWithPicklistObjectField(
			String actualPicklistObjectFieldValue,
			String expectedPicklistObjectFieldValue,
			ObjectDefinition objectDefinition, long objectEntryId)
		throws Exception {

		ObjectEntry objectEntry = _defaultObjectEntryManager.updateObjectEntry(
			_simpleDTOConverterContext, objectDefinition, objectEntryId,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"picklistObjectFieldName",
						actualPicklistObjectFieldValue
					).build();
				}
			});

		_assertObjectEntryWithPicklistObjectField(
			expectedPicklistObjectFieldValue, objectEntry);
	}

	private void _updateLocalizedObjectEntryValues(
			ObjectDefinition objectDefinition, long objectEntryId,
			Map<String, Object> values)
		throws Exception {

		_defaultObjectEntryManager.updateObjectEntry(
			_simpleDTOConverterContext, objectDefinition, objectEntryId,
			new ObjectEntry() {
				{
					properties = new HashMap<>(values);
				}
			});
	}

	private ObjectEntry _updateObjectEntryVersion(
			ObjectDefinition objectDefinition, ObjectEntry objectEntry,
			int versionNumber)
		throws Exception {

		return _updateObjectEntryVersion(
			objectDefinition, objectEntry, "textObjectFieldName",
			RandomTestUtil.randomString(), versionNumber);
	}

	private ObjectEntry _updateObjectEntryVersion(
			ObjectDefinition objectDefinition, ObjectEntry objectEntry,
			String objectFieldName, Object objectFieldValue, int versionNumber)
		throws Exception {

		return _defaultObjectEntryManager.updateObjectEntry(
			TestPropsValues.getCompanyId(),
			_createDTOConverterContext(adminUser),
			objectEntry.getExternalReferenceCode(), objectDefinition,
			new ObjectEntry() {
				{
					keywords = new String[] {RandomTestUtil.randomString()};
					properties = HashMapBuilder.<String, Object>put(
						objectFieldName, objectFieldValue
					).build();
					systemProperties = new SystemProperties() {
						{
							version = new Version() {
								{
									number = versionNumber;
								}
							};
						}
					};
				}
			},
			objectEntry.getScopeKey());
	}

	private void _updateObjectEntryWithAssigneeObjectField(
			Map<String, String> assigneeMap, long objectEntryId)
		throws Exception {

		_defaultObjectEntryManager.updateObjectEntry(
			_simpleDTOConverterContext, _objectDefinition1, objectEntryId,
			new ObjectEntry() {
				{
					properties = HashMapBuilder.<String, Object>put(
						"assignee", assigneeMap
					).build();
				}
			});
	}

	private static ObjectDefinition _accountEntryObjectDefinition;
	private static ObjectDefinition _companyObjectDefinitionA;
	private static ObjectDefinition _companyObjectDefinitionAA;
	private static ObjectDefinition _companyObjectDefinitionB;
	private static ObjectEntry _companyObjectEntryA;
	private static ObjectEntry _companyObjectEntryB;
	private static ObjectRelationship _companyObjectRelationshipA_AA;
	private static ObjectField _companyObjectRelationshipA_AAObjectField2;
	private static ObjectRelationship _companyObjectRelationshipB_AA;
	private static ObjectField _companyObjectRelationshipB_AAObjectField2;
	private static DefaultObjectEntryManager _defaultObjectEntryManager;
	private static Group _group;

	@Inject
	private static ObjectEntryLocalService _objectEntryLocalService;

	@Inject(
		filter = "object.entry.manager.storage.type=" + ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT
	)
	private static ObjectEntryManager _objectEntryManager;

	@Inject
	private static ObjectFieldLocalService _objectFieldLocalService;

	@Inject
	private static ObjectRelationshipLocalService
		_objectRelationshipLocalService;

	private static String _originalName;
	private static PermissionChecker _originalPermissionChecker;
	private static DTOConverterContext _simpleDTOConverterContext;
	private static DateFormat _simpleDateFormat;
	private static ObjectDefinition _siteObjectDefinitionA;
	private static ObjectDefinition _siteObjectDefinitionAA;
	private static ObjectDefinition _siteObjectDefinitionB;
	private static ObjectEntry _siteObjectEntryA;
	private static ObjectEntry _siteObjectEntryB;
	private static ObjectRelationship _siteObjectRelationshipA_AA;
	private static ObjectField _siteObjectRelationshipA_AAObjectField2;
	private static ObjectRelationship _siteObjectRelationshipB_AA;
	private static ObjectField _siteObjectRelationshipB_AAObjectField2;

	private Role _accountAdministratorRole;

	@Inject
	private AccountEntryLocalService _accountEntryLocalService;

	@Inject
	private AccountEntryOrganizationRelLocalService
		_accountEntryOrganizationRelLocalService;

	@Inject
	private AccountEntryUserRelLocalService _accountEntryUserRelLocalService;

	private Role _accountManagerRole;

	@Inject
	private AssetCategoryLocalService _assetCategoryLocalService;

	@Inject
	private AssetEntryAssetCategoryRelLocalService
		_assetEntryAssetCategoryRelLocalService;

	@Inject
	private AssetEntryLocalService _assetEntryLocalService;

	@Inject
	private AssetVocabularyLocalService _assetVocabularyLocalService;

	private Role _buyerRole;

	@DeleteAfterTestRun
	private DepotEntry _depotEntry;

	@Inject
	private DepotEntryGroupRelLocalService _depotEntryGroupRelLocalService;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject
	private DLAppService _dlAppLocalService;

	@Inject
	private DLAppService _dlAppService;

	@Inject
	private DLFileEntryLocalService _dlFileEntryLocalService;

	@Inject
	private DLFileEntryService _dlFileEntryService;

	@Inject
	private DLFolderService _dlFolderService;

	@Inject
	private DLURLHelper _dlURLHelper;

	@Inject
	private ExportImportReportEntryLocalService
		_exportImportReportEntryLocalService;

	@Inject
	private GroupLocalService _groupLocalService;

	private String _listTypeEntryKey1;
	private String _listTypeEntryKey2;
	private String _listTypeEntryKey3;
	private String _listTypeEntryKey4;

	@Inject
	private ListTypeEntryLocalService _listTypeEntryLocalService;

	private String _localizedMultiselectPicklistObjectFieldName;
	private Map<String, Object> _localizedObjectFieldI18nValues;

	@Inject
	private ObjectActionLocalService _objectActionLocalService;

	@DeleteAfterTestRun
	private ObjectDefinition _objectDefinition1;

	@DeleteAfterTestRun
	private ObjectDefinition _objectDefinition2;

	@DeleteAfterTestRun
	private ObjectDefinition _objectDefinition3;

	@DeleteAfterTestRun
	private ObjectDefinition _objectDefinition4;

	@DeleteAfterTestRun
	private ObjectDefinition _objectDefinition5;

	@DeleteAfterTestRun
	private ObjectDefinition _objectDefinition6;

	@DeleteAfterTestRun
	private ObjectDefinition _objectDefinition7;

	@Inject
	private ObjectDefinitionSettingLocalService
		_objectDefinitionSettingLocalService;

	@Inject
	private ObjectEntryFolderLocalService _objectEntryFolderLocalService;

	@Inject
	private ObjectEntryVersionLocalService _objectEntryVersionLocalService;

	@Inject
	private ObjectFieldService _objectFieldService;

	@Inject
	private ObjectFieldSettingLocalService _objectFieldSettingLocalService;

	@Inject
	private ObjectFilterLocalService _objectFilterLocalService;

	private String _objectRelationshipERCObjectFieldName;
	private String _objectRelationshipFieldName;
	private String _objectRelationshipName;

	@Inject
	private OrganizationLocalService _organizationLocalService;

	private NestedFieldsContext _originalNestedFieldsContext;

	@Inject
	private Portal _portal;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	private ObjectDefinition _rootObjectDefinition;

	@Inject
	private SearchRequestBuilderFactory _searchRequestBuilderFactory;

	@Inject
	private Searcher _searcher;

	@Inject
	private SubscriptionLocalService _subscriptionLocalService;

	private Tree _tree;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserGroupRoleLocalService _userGroupRoleLocalService;

	@Inject
	private UserLocalService _userLocalService;

	@Inject
	private WorkflowDefinitionLinkLocalService
		_workflowDefinitionLinkLocalService;

}