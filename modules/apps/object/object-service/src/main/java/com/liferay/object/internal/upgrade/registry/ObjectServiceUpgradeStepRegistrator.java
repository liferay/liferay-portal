/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.upgrade.registry;

import com.liferay.application.list.constants.PanelCategoryKeys;
import com.liferay.friendly.url.configuration.manager.FriendlyURLSeparatorConfigurationManager;
import com.liferay.friendly.url.service.FriendlyURLEntryLocalService;
import com.liferay.notification.service.NotificationTemplateLocalService;
import com.liferay.object.constants.ObjectEntryConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectFieldSettingConstants;
import com.liferay.object.constants.ObjectValidationRuleSettingConstants;
import com.liferay.object.internal.upgrade.v10_0_1.ObjectDefinitionPortletIdUpgradeProcess;
import com.liferay.object.internal.upgrade.v10_1_1.ObjectDefinitionStaleUserIdUpgradeProcess;
import com.liferay.object.internal.upgrade.v10_1_1.ObjectFieldStaleUserIdUpgradeProcess;
import com.liferay.object.internal.upgrade.v10_1_1.ObjectRelationshipStaleUserIdUpgradeProcess;
import com.liferay.object.internal.upgrade.v10_23_0.ObjectEntryFolderPermissionUpgradeProcess;
import com.liferay.object.internal.upgrade.v10_4_0.util.ObjectEntryFolderTable;
import com.liferay.object.internal.upgrade.v10_5_0.ObjectEntryDefaultLanguageIdUpgradeProcess;
import com.liferay.object.internal.upgrade.v10_8_0.util.ObjectDefinitionSettingTable;
import com.liferay.object.internal.upgrade.v10_8_1.ObjectEntryAssetEntryTitleUpgradeProcess;
import com.liferay.object.internal.upgrade.v10_9_0.util.ObjectEntryVersionTable;
import com.liferay.object.internal.upgrade.v10_9_1.ClassNameUpgradeProcess;
import com.liferay.object.internal.upgrade.v13_12_0.ObjectActionDescriptionUpgradeProcess;
import com.liferay.object.internal.upgrade.v13_13_2.ObjectEntryExtensionTableUpgradeProcess;
import com.liferay.object.internal.upgrade.v13_13_3.ObjectEntryGroupIdUpgradeProcess;
import com.liferay.object.internal.upgrade.v13_15_0.ObjectFieldPriorityUpgradeProcess;
import com.liferay.object.internal.upgrade.v13_16_0.ObjectRelationshipPriorityUpgradeProcess;
import com.liferay.object.internal.upgrade.v13_3_0.AttachmentObjectFieldDownloadPermissionUpgradeProcess;
import com.liferay.object.internal.upgrade.v13_8_0.LayoutPageTemplateEntryClassNameIdUpgradeProcess;
import com.liferay.object.internal.upgrade.v1_2_0.util.ObjectViewColumnTable;
import com.liferay.object.internal.upgrade.v1_2_0.util.ObjectViewTable;
import com.liferay.object.internal.upgrade.v2_1_0.ObjectFieldBusinessTypeUpgradeProcess;
import com.liferay.object.internal.upgrade.v2_2_0.util.ObjectValidationRuleTable;
import com.liferay.object.internal.upgrade.v2_3_0.util.ObjectFieldSettingTable;
import com.liferay.object.internal.upgrade.v2_4_0.util.ObjectViewSortColumnTable;
import com.liferay.object.internal.upgrade.v3_17_0.util.ObjectStateFlowTable;
import com.liferay.object.internal.upgrade.v3_17_0.util.ObjectStateTable;
import com.liferay.object.internal.upgrade.v3_17_0.util.ObjectStateTransitionTable;
import com.liferay.object.internal.upgrade.v3_19_0.util.ObjectFilterTable;
import com.liferay.object.internal.upgrade.v3_21_0.ObjectDefinitionUpgradeProcess;
import com.liferay.object.internal.upgrade.v3_22_0.ObjectFieldUpgradeProcess;
import com.liferay.object.internal.upgrade.v3_24_0.ObjectFieldSettingUpgradeProcess;
import com.liferay.object.internal.upgrade.v3_27_0.ObjectActionUpgradeProcess;
import com.liferay.object.internal.upgrade.v3_3_0.util.ObjectViewFilterColumnTable;
import com.liferay.object.internal.upgrade.v3_9_0.ObjectLayoutBoxUpgradeProcess;
import com.liferay.object.internal.upgrade.v6_0_0.util.ObjectValidationRuleSettingTable;
import com.liferay.object.internal.upgrade.v9_0_1.ObjectFolderUpgradeProcess;
import com.liferay.object.model.impl.ObjectFieldSettingModelImpl;
import com.liferay.object.system.SystemObjectDefinitionManagerRegistry;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ResourceActionLocalService;
import com.liferay.portal.kernel.service.ResourceLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.upgrade.BaseExternalReferenceCodeUpgradeProcess;
import com.liferay.portal.kernel.upgrade.DummyUpgradeStep;
import com.liferay.portal.kernel.upgrade.UpgradeProcessFactory;
import com.liferay.portal.kernel.util.Localization;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.language.override.service.PLOEntryLocalService;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Marco Leo
 */
@Component(service = UpgradeStepRegistrator.class)
public class ObjectServiceUpgradeStepRegistrator
	implements UpgradeStepRegistrator {

	@Override
	public void register(Registry registry) {
		registry.register(
			"1.0.0", "1.1.0",
			UpgradeProcessFactory.addColumns(
				"ObjectDefinition", "portlet BOOLEAN"));

		registry.register(
			"1.1.0", "1.2.0", ObjectViewTable.create(),
			ObjectViewColumnTable.create());

		registry.register(
			"1.2.0", "2.0.0",
			UpgradeProcessFactory.addColumns(
				"ObjectField", "businessType VARCHAR(75) null"),
			UpgradeProcessFactory.alterColumnName(
				"ObjectField", "type_", "dbType"));

		registry.register(
			"2.0.0", "2.1.0", new ObjectFieldBusinessTypeUpgradeProcess());

		registry.register("2.1.0", "2.2.0", ObjectValidationRuleTable.create());

		registry.register("2.2.0", "2.3.0", ObjectFieldSettingTable.create());

		registry.register("2.3.0", "2.4.0", ObjectViewSortColumnTable.create());

		registry.register(
			"2.4.0", "2.5.0",
			UpgradeProcessFactory.addColumns(
				"ObjectViewColumn", "label STRING null"));

		registry.register(
			"2.5.0", "3.0.0",
			UpgradeProcessFactory.dropColumns(
				"ObjectFieldSetting", "required"));

		registry.register(
			"3.0.0", "3.1.0",
			new com.liferay.object.internal.upgrade.v3_1_0.
				ObjectFieldBusinessTypeUpgradeProcess());

		registry.register(
			"3.1.0", "3.2.0",
			UpgradeProcessFactory.addColumns(
				"ObjectValidationRule", "name STRING null"));

		registry.register(
			"3.2.0", "3.3.0", ObjectViewFilterColumnTable.create());

		registry.register(
			"3.3.0", "3.4.0",
			UpgradeProcessFactory.addColumns(
				"ObjectAction", "description VARCHAR(75) null"));

		registry.register(
			"3.4.0", "3.5.0",
			new com.liferay.object.internal.upgrade.v3_5_0.
				ObjectDefinitionUpgradeProcess());

		registry.register(
			"3.5.0", "3.6.0",
			new com.liferay.object.internal.upgrade.v3_6_0.
				ObjectFieldUpgradeProcess());

		registry.register(
			"3.6.0", "3.7.0",
			UpgradeProcessFactory.addColumns(
				"ObjectAction", "conditionExpression TEXT null"));

		registry.register("3.7.0", "3.8.0", new DummyUpgradeStep());

		registry.register(
			"3.8.0", "3.8.1", new ObjectLayoutBoxUpgradeProcess());

		registry.register(
			"3.8.1", "3.9.0",
			new com.liferay.object.internal.upgrade.v3_9_0.
				ObjectViewColumnUpgradeProcess());

		registry.register(
			"3.9.0", "3.10.0",
			UpgradeProcessFactory.addColumns(
				"ObjectDefinition", "accountERObjectFieldId LONG",
				"accountEntryRestricted BOOLEAN"));

		registry.register(
			"3.10.0", "3.11.0",
			UpgradeProcessFactory.addColumns("ObjectAction", "status INTEGER"));

		registry.register(
			"3.11.0", "3.12.0",
			new com.liferay.object.internal.upgrade.v3_13_0.
				ObjectDefinitionUpgradeProcess());

		registry.register(
			"3.12.0", "3.13.0",
			new BaseExternalReferenceCodeUpgradeProcess() {

				@Override
				protected String[] getTableNames() {
					return new String[] {"ObjectEntry", "ObjectField"};
				}

			});

		registry.register(
			"3.13.0", "3.14.0",
			UpgradeProcessFactory.addColumns(
				"ObjectField", "defaultValue VARCHAR(75)"));

		registry.register(
			"3.14.0", "3.15.0",
			UpgradeProcessFactory.addColumns(
				"ObjectRelationship", "parameterObjectFieldId LONG"));

		registry.register(
			"3.15.0", "3.16.0",
			UpgradeProcessFactory.addColumns("ObjectField", "state_ BOOLEAN"));

		registry.register(
			"3.16.0", "3.17.0", ObjectStateFlowTable.create(),
			ObjectStateTable.create(), ObjectStateTransitionTable.create());

		registry.register(
			"3.17.0", "3.18.0",
			new com.liferay.object.internal.upgrade.v3_18_0.
				ObjectFieldUpgradeProcess());

		registry.register("3.18.0", "3.19.0", ObjectFilterTable.create());

		registry.register(
			"3.19.0", "3.19.1",
			UpgradeProcessFactory.alterColumnType(
				"ObjectFieldSetting", "value", "VARCHAR(255) null"));

		registry.register(
			"3.19.1", "3.19.2",
			new com.liferay.object.internal.upgrade.v3_19_2.
				ObjectFieldUpgradeProcess());

		registry.register(
			"3.19.2", "3.19.3",
			new com.liferay.object.internal.upgrade.v3_19_3.
				ObjectFieldUpgradeProcess());

		registry.register(
			"3.19.3", "3.20.0",
			UpgradeProcessFactory.alterColumnType(
				"ObjectViewFilterColumn", "json", "TEXT"));

		registry.register(
			"3.20.0", "3.21.0", new ObjectDefinitionUpgradeProcess());

		registry.register("3.21.0", "3.22.0", new ObjectFieldUpgradeProcess());

		registry.register(
			"3.22.0", "3.23.0",
			new BaseExternalReferenceCodeUpgradeProcess() {

				@Override
				protected String[] getTableNames() {
					return new String[] {"ObjectDefinition"};
				}

			});

		registry.register(
			"3.23.0", "3.23.1",
			UpgradeProcessFactory.runSQL(
				"update ObjectField set indexed = [$TRUE$], indexedAsKeyword " +
					"= [$TRUE$] where indexed = [$FALSE$] and name = 'id' " +
						"and system_ = [$TRUE$]"));

		registry.register(
			"3.23.1", "3.24.0", new ObjectFieldSettingUpgradeProcess());

		registry.register(
			"3.24.0", "3.25.0",
			UpgradeProcessFactory.addColumns(
				"ObjectDefinition", "enableObjectEntryHistory BOOLEAN"));

		registry.register(
			"3.25.0", "3.26.0",
			new com.liferay.object.internal.upgrade.v3_26_0.
				ObjectFieldSettingUpgradeProcess());

		registry.register(
			"3.26.0", "3.26.1",
			UpgradeProcessFactory.alterColumnType(
				"ObjectDefinition", "className", "VARCHAR(255) null"));

		registry.register("3.26.1", "3.27.0", new ObjectActionUpgradeProcess());

		registry.register(
			"3.27.0", "3.27.1",
			UpgradeProcessFactory.runSQL(
				StringBundler.concat(
					"update ", ObjectFieldSettingModelImpl.TABLE_NAME,
					" set name = '",
					ObjectFieldSettingConstants.
						NAME_OBJECT_RELATIONSHIP_ERC_OBJECT_FIELD_NAME,
					"' where name like 'objectRelationshipERCFieldName'")));

		registry.register(
			"3.27.1", "3.28.0",
			new BaseExternalReferenceCodeUpgradeProcess() {

				@Override
				protected String[] getTableNames() {
					return new String[] {"ObjectAction"};
				}

			});

		registry.register(
			"3.28.0", "4.0.0",
			UpgradeProcessFactory.alterColumnType(
				"ObjectAction", "description", "VARCHAR(75) null"),
			UpgradeProcessFactory.alterColumnType(
				"ObjectValidationRule", "script", "TEXT null"));

		registry.register(
			"4.0.0", "4.1.0",
			new com.liferay.object.internal.upgrade.v4_1_0.
				ObjectDefinitionUpgradeProcess());

		registry.register(
			"4.1.0", "4.1.1",
			new com.liferay.object.internal.upgrade.v4_1_1.
				ObjectViewUpgradeProcess());

		registry.register(
			"4.1.1", "5.0.0",
			new com.liferay.object.internal.upgrade.v5_0_0.
				ObjectFieldSettingUpgradeProcess());

		registry.register(
			"5.0.0", "5.1.0",
			new com.liferay.object.internal.upgrade.v5_1_0.
				ObjectDefinitionUpgradeProcess());

		registry.register(
			"5.1.0", "5.1.1",
			new com.liferay.object.internal.upgrade.v5_1_1.
				ObjectFieldUpgradeProcess());

		registry.register(
			"5.1.1", "5.2.0",
			new com.liferay.object.internal.upgrade.v5_2_0.
				ObjectRelationshipUpgradeProcess());

		registry.register(
			"5.2.0", "5.3.0",
			new com.liferay.object.internal.upgrade.v5_3_0.
				ObjectFieldUpgradeProcess());

		registry.register(
			"5.3.0", "5.3.1",
			new com.liferay.object.internal.upgrade.v5_3_1.
				SchemaUpgradeProcess());

		registry.register(
			"5.3.1", "5.3.2",
			new com.liferay.object.internal.upgrade.v6_0_0.
				ObjectValidationRuleUpgradeProcess());

		registry.register(
			"5.3.2", "6.0.0", ObjectValidationRuleSettingTable.create());

		registry.register(
			"6.0.0", "7.0.0",
			new com.liferay.object.internal.upgrade.v7_0_0.
				ObjectDefinitionUpgradeProcess(
					_companyLocalService, _resourceLocalService));

		registry.register(
			"7.0.0", "7.1.0",
			new com.liferay.object.internal.upgrade.v7_1_0.
				SchemaUpgradeProcess());

		registry.register(
			"7.1.0", "7.1.1",
			UpgradeProcessFactory.alterColumnType(
				"ObjectAction", "objectActionExecutorKey", "VARCHAR(255) null"),
			UpgradeProcessFactory.alterColumnType(
				"ObjectDefinition", "storageType", "VARCHAR(255) null"),
			UpgradeProcessFactory.alterColumnType(
				"ObjectValidationRule", "engine", "VARCHAR(255) null"));

		registry.register("7.1.1", "7.1.2", new DummyUpgradeStep());

		registry.register("7.1.2", "7.2.0", new DummyUpgradeStep());

		registry.register("7.2.0", "7.2.1", new DummyUpgradeStep());

		registry.register(
			"7.2.1", "8.0.0",
			new com.liferay.object.internal.upgrade.v8_0_0.
				ObjectFolderItemUpgradeProcess());

		registry.register(
			"8.0.0", "8.1.0",
			UpgradeProcessFactory.addColumns(
				"ObjectDefinition", "enableObjectEntryDraft BOOLEAN"));

		registry.register(
			"8.1.0", "8.2.0",
			UpgradeProcessFactory.runSQL(
				"update ObjectValidationRuleSetting set name = '" +
					ObjectValidationRuleSettingConstants.
						NAME_OUTPUT_OBJECT_FIELD_ID + "'"));

		registry.register(
			"8.2.0", "8.3.0",
			new com.liferay.object.internal.upgrade.v8_3_0.
				ObjectValidationRuleUpgradeProcess());

		registry.register(
			"8.3.0", "8.4.0",
			new BaseExternalReferenceCodeUpgradeProcess() {

				@Override
				protected String[] getTableNames() {
					return new String[] {"ObjectValidationRule"};
				}

			});

		registry.register(
			"8.4.0", "8.5.0",
			new com.liferay.object.internal.upgrade.v8_5_0.
				ObjectRelationshipUpgradeProcess());

		registry.register(
			"8.5.0", "8.6.0",
			new com.liferay.object.internal.upgrade.v8_6_0.
				ObjectActionUpgradeProcess());

		registry.register("8.6.0", "8.6.1", new DummyUpgradeStep());

		registry.register("8.6.1", "8.6.2", new DummyUpgradeStep());

		registry.register("8.6.2", "8.7.0", new DummyUpgradeStep());

		registry.register("8.7.0", "8.7.1", new DummyUpgradeStep());

		registry.register(
			"8.7.1", "8.8.0",
			new BaseExternalReferenceCodeUpgradeProcess() {

				@Override
				protected String[] getTableNames() {
					return new String[] {"ObjectRelationship"};
				}

			});

		registry.register(
			"8.8.0", "8.8.1",
			UpgradeProcessFactory.runSQL(
				StringBundler.concat(
					"update ObjectFieldSetting set name = '",
					ObjectFieldSettingConstants.
						NAME_OBJECT_DEFINITION_1_SHORT_NAME,
					"' where name = 'ObjectDefinition1ShortName'")));

		registry.register(
			"8.8.1", "8.8.2",
			new com.liferay.object.internal.upgrade.v8_8_2.
				SchemaUpgradeProcess());

		registry.register("8.8.2", "8.8.3", new DummyUpgradeStep());

		registry.register("8.8.3", "8.8.4", new DummyUpgradeStep());

		registry.register(
			"8.8.4", "9.0.0",
			new com.liferay.object.internal.upgrade.v9_0_0.
				ObjectFieldUpgradeProcess());

		registry.register(
			"9.0.0", "9.0.1",
			new ObjectFolderUpgradeProcess(
				_companyLocalService, _resourcePermissionLocalService,
				_roleLocalService));

		registry.register(
			"9.0.1", "9.0.2",
			new com.liferay.object.internal.upgrade.v9_0_2.
				ObjectFolderUpgradeProcess());

		registry.register(
			"9.0.2", "9.1.0",
			UpgradeProcessFactory.addColumns(
				"ObjectEntry", "rootObjectEntryId LONG"));

		registry.register(
			"9.1.0", "9.1.1",
			UpgradeProcessFactory.runSQL(
				StringBundler.concat(
					"update ObjectField set indexed = [$FALSE$] where ",
					"businessType in ('",
					ObjectFieldConstants.BUSINESS_TYPE_AGGREGATION, "', '",
					ObjectFieldConstants.BUSINESS_TYPE_FORMULA, "')")));

		registry.register(
			"9.1.1", "9.2.0",
			new com.liferay.object.internal.upgrade.v9_2_0.
				ObjectDefinitionUpgradeProcess());

		registry.register(
			"9.2.0", "9.2.1",
			new com.liferay.object.internal.upgrade.v9_2_1.
				ObjectActionUpgradeProcess(_notificationTemplateLocalService));

		registry.register(
			"9.2.1", "9.2.2",
			new com.liferay.object.internal.upgrade.v9_2_2.
				SchemaUpgradeProcess());

		registry.register(
			"9.2.2", "10.0.0",
			new com.liferay.object.internal.upgrade.v10_0_0.
				ObjectDefinitionUpgradeProcess());

		registry.register(
			"10.0.0", "10.0.1", new ObjectDefinitionPortletIdUpgradeProcess());

		registry.register(
			"10.0.1", "10.1.0",
			UpgradeProcessFactory.alterColumnType(
				"ObjectEntry", "externalReferenceCode", "VARCHAR(1000)"));

		registry.register(
			"10.1.0", "10.1.0.step-1",
			new ObjectDefinitionStaleUserIdUpgradeProcess(_userLocalService));

		registry.register(
			"10.1.0.step-1", "10.1.0.step-2",
			new ObjectFieldStaleUserIdUpgradeProcess(_userLocalService));

		registry.register(
			"10.1.0.step-2", "10.1.1",
			new ObjectRelationshipStaleUserIdUpgradeProcess(_userLocalService));

		registry.register(
			"10.1.1", "10.2.0",
			UpgradeProcessFactory.runSQL(
				"update ObjectField set dbType = 'Integer' where " +
					"dbColumnName = 'status'"));

		registry.register(
			"10.2.0", "10.3.0",
			UpgradeProcessFactory.addColumns(
				"ObjectDefinition", "enableFriendlyURLCustomization BOOLEAN"));

		registry.register(
			"10.3.0", "10.4.0", ObjectEntryFolderTable.create(),
			UpgradeProcessFactory.addColumns(
				"ObjectEntry", "objectEntryFolderId LONG", "treePath STRING"),
			UpgradeProcessFactory.runSQL(
				"update ObjectEntry set objectEntryFolderId = 0, treePath = " +
					"'/'"));

		registry.register(
			"10.4.0", "10.4.1", new ObjectDefinitionPortletIdUpgradeProcess());

		registry.register(
			"10.4.1", "10.5.0",
			UpgradeProcessFactory.alterColumnType(
				"ObjectEntry", "externalReferenceCode", "VARCHAR(1000)"));

		registry.register(
			"10.5.0", "10.5.0.step-1",
			new ObjectDefinitionStaleUserIdUpgradeProcess(_userLocalService));

		registry.register(
			"10.5.0.step-1", "10.5.0.step-2",
			new ObjectFieldStaleUserIdUpgradeProcess(_userLocalService));

		registry.register(
			"10.5.0.step-2", "10.5.1",
			new ObjectRelationshipStaleUserIdUpgradeProcess(_userLocalService));

		registry.register(
			"10.5.1", "10.6.0",
			UpgradeProcessFactory.runSQL(
				"update ObjectField set dbType = 'Integer' where " +
					"dbColumnName = 'status'"));

		registry.register(
			"10.6.0", "10.7.0",
			new ObjectEntryDefaultLanguageIdUpgradeProcess(_groupLocalService));

		registry.register(
			"10.7.0", "10.8.0", ObjectDefinitionSettingTable.create());

		registry.register(
			"10.8.0", "10.8.1",
			new ObjectEntryAssetEntryTitleUpgradeProcess(
				_classNameLocalService, _localization,
				_systemObjectDefinitionManagerRegistry));

		registry.register(
			"10.8.1", "10.9.0", ObjectEntryVersionTable.create(),
			UpgradeProcessFactory.addColumns("ObjectEntry", "version INTEGER"));

		registry.register("10.9.0", "10.9.1", new ClassNameUpgradeProcess());

		registry.register(
			"10.9.1", "10.10.0",
			UpgradeProcessFactory.addColumns(
				"ObjectDefinition", "enableObjectEntryVersioning BOOLEAN"));

		registry.register(
			"10.10.0", "10.11.0",
			UpgradeProcessFactory.addColumns(
				"ObjectEntryVersion", "objectDefinitionId LONG"));

		registry.register(
			"10.11.0", "10.12.0",
			UpgradeProcessFactory.addColumns(
				"ObjectEntry", "expirationDate DATE null"));

		registry.register(
			"10.12.0", "10.13.0",
			UpgradeProcessFactory.addColumns(
				"ObjectEntryVersion", "expirationDate DATE null",
				"statusByUserId LONG", "statusByUserName VARCHAR(75) null",
				"statusDate DATE null"));

		registry.register(
			"10.13.0", "10.14.0",
			UpgradeProcessFactory.addColumns(
				"ObjectEntryFolder", "description STRING null"));

		registry.register(
			"10.14.0", "10.14.1",
			UpgradeProcessFactory.alterColumnType(
				"ObjectAction", "description", "STRING null"));

		registry.register(
			"10.14.1", "10.15.0",
			new com.liferay.object.internal.upgrade.v10_15_0.
				ObjectDefinitionUpgradeProcess(
					_friendlyURLSeparatorConfigurationManager));

		registry.register(
			"10.15.0", "10.16.0",
			UpgradeProcessFactory.addColumns(
				"ObjectEntry", "displayDate DATE null",
				"reviewDate DATE null"));

		registry.register(
			"10.16.0", "10.17.0",
			UpgradeProcessFactory.addColumns(
				"ObjectEntryVersion", "displayDate DATE null",
				"reviewDate DATE null"));

		registry.register(
			"10.17.0", "10.18.0",
			new com.liferay.object.internal.upgrade.v10_18_0.
				ObjectFieldUpgradeProcess());

		registry.register(
			"10.18.0", "10.19.0",
			new com.liferay.object.internal.upgrade.v10_19_0.
				ObjectDefinitionUpgradeProcess());

		registry.register(
			"10.19.0", "10.20.0",
			new com.liferay.object.internal.upgrade.v10_20_0.
				ObjectFieldUpgradeProcess());

		registry.register(
			"10.20.0", "10.21.0",
			UpgradeProcessFactory.addColumns(
				"ObjectEntryFolder", "status INTEGER"),
			UpgradeProcessFactory.runSQL(
				"update ObjectEntryFolder set status = 0"));

		registry.register(
			"10.21.0", "10.22.0",
			UpgradeProcessFactory.addColumns(
				"ObjectDefinition", "enableObjectEntrySubscription BOOLEAN"));

		registry.register(
			"10.22.0", "10.22.1",
			UpgradeProcessFactory.runSQL(
				"update ObjectEntry set rootObjectEntryId = 0 where " +
					"rootObjectEntryId is null"));

		registry.register(
			"10.22.1", "10.23.0",
			new ObjectEntryFolderPermissionUpgradeProcess(
				_resourceActionLocalService, _resourcePermissionLocalService));

		registry.register(
			"10.23.0", "10.24.0",
			new com.liferay.object.internal.upgrade.v10_24_0.
				ObjectDefinitionUpgradeProcess());

		registry.register(
			"10.24.0", "10.25.0",
			new com.liferay.object.internal.upgrade.v10_25_0.
				SchemaUpgradeProcess());

		registry.register(
			"10.25.0", "10.25.1",
			UpgradeProcessFactory.alterColumnType(
				"ObjectFieldSetting", "value", "TEXT"));

		registry.register(
			"10.25.1", "10.26.0",
			UpgradeProcessFactory.dropColumns(
				"ObjectDefinition", "enableLocalization"));

		registry.register(
			"10.26.0", "10.27.0",
			UpgradeProcessFactory.addColumns("ObjectFolder", "status INTEGER"),
			UpgradeProcessFactory.runSQL("update ObjectFolder set status = 0"));

		registry.register(
			"10.27.0", "11.0.0",
			UpgradeProcessFactory.runSQL(
				"update ObjectFieldSetting set name = 'showFilesInLibrary' " +
					"where name = 'showFilesInDocumentsAndMedia'"),
			UpgradeProcessFactory.runSQL(
				"update ObjectFieldSetting set value = " +
					"'userComputerToDocumentsAndMedia' where name = " +
						"'fileSource' and value like 'userComputer'"));

		registry.register(
			"11.0.0", "12.0.0",
			new com.liferay.object.internal.upgrade.v12_0_0.
				ObjectFieldUpgradeProcess());

		registry.register("12.0.0", "12.0.1", new DummyUpgradeStep());

		registry.register("12.0.1", "12.0.2", new DummyUpgradeStep());

		registry.register("12.0.2", "12.0.3", new DummyUpgradeStep());

		registry.register("12.0.3", "12.0.4", new DummyUpgradeStep());

		registry.register("12.0.4", "12.0.5", new DummyUpgradeStep());

		registry.register("12.0.5", "12.0.6", new DummyUpgradeStep());

		registry.register(
			"12.0.6", "12.1.0",
			new com.liferay.object.internal.upgrade.v12_1_0.
				ObjectDefinitionSettingUpgradeProcess());

		registry.register(
			"12.1.0", "12.1.1",
			new com.liferay.object.internal.upgrade.v12_1_1.
				ObjectEntryPicklistDefaultValueUpgradeProcess());

		registry.register(
			"12.1.1", "13.0.0",
			new com.liferay.object.internal.upgrade.v13_0_0.
				ObjectEntryIndexedColumnSizeUpgradeProcess());

		registry.register(
			"13.0.0", "13.1.0",
			new com.liferay.object.internal.upgrade.v13_1_0.
				ObjectDefinitionExternalReferenceCodeUpgradeProcess(
					_systemObjectDefinitionManagerRegistry));

		registry.register("13.1.0", "13.2.0", new DummyUpgradeStep());

		registry.register("13.2.0", "13.2.1", new DummyUpgradeStep());

		registry.register("13.2.1", "13.2.2", new DummyUpgradeStep());

		registry.register("13.2.2", "13.2.3", new DummyUpgradeStep());

		registry.register("13.2.3", "13.2.4", new DummyUpgradeStep());

		registry.register("13.2.4", "13.2.5", new DummyUpgradeStep());

		registry.register(
			"13.2.5", "13.3.0",
			new com.liferay.object.internal.upgrade.v13_2_0.
				ObjectDefinitionExternalReferenceCodeUpgradeProcess(
					_systemObjectDefinitionManagerRegistry));

		registry.register(
			"13.3.0", "13.4.0",
			new AttachmentObjectFieldDownloadPermissionUpgradeProcess(
				_language, _localization, _ploEntryLocalService,
				_resourceActionLocalService));

		registry.register(
			"13.4.0", "13.5.0",
			new BaseExternalReferenceCodeUpgradeProcess() {

				@Override
				protected String[] getTableNames() {
					return new String[] {"ObjectView"};
				}

			});

		registry.register(
			"13.5.0", "13.6.0",
			UpgradeProcessFactory.runSQL(
				"delete from PLOEntry where key_ = 'model.resource.'"),
			UpgradeProcessFactory.runSQL(
				StringBundler.concat(
					"update ObjectField set readOnly = '",
					ObjectFieldConstants.READ_ONLY_FALSE,
					"' where readOnly not in ('",
					ObjectFieldConstants.READ_ONLY_CONDITIONAL, "', '",
					ObjectFieldConstants.READ_ONLY_FALSE, "', '",
					ObjectFieldConstants.READ_ONLY_TRUE, "')")));

		registry.register(
			"13.6.0", "13.7.0",
			UpgradeProcessFactory.runSQL(
				StringBundler.concat(
					"update ObjectDefinition set panelCategoryKey = '",
					PanelCategoryKeys.CONTROL_PANEL_OBJECT,
					"' where panelCategoryKey in ('",
					StringUtil.merge(_REMOVED_PANEL_CATEGORY_KEYS, "', '"),
					"')")));

		registry.register(
			"13.7.0", "13.8.0",
			new LayoutPageTemplateEntryClassNameIdUpgradeProcess(
				_companyLocalService));

		registry.register(
			"13.8.0", "13.8.1",
			new com.liferay.object.internal.upgrade.v13_8_1.
				SchemaUpgradeProcess());

		registry.register(
			"13.8.1", "13.9.0",
			UpgradeProcessFactory.addColumns(
				"ObjectField", "description STRING null"));

		registry.register(
			"13.9.0", "13.10.0",
			UpgradeProcessFactory.addColumns(
				"ObjectDefinition", "description STRING null"));

		registry.register(
			"13.10.0", "13.11.0",
			UpgradeProcessFactory.addColumns(
				"ObjectRelationship", "description STRING null"));

		registry.register(
			"13.11.0", "13.12.0", new ObjectActionDescriptionUpgradeProcess());

		registry.register(
			"13.12.0", "13.13.0",
			UpgradeProcessFactory.runSQL(
				StringBundler.concat(
					"update ObjectDefinition set panelCategoryKey = '",
					PanelCategoryKeys.CONTROL_PANEL_OBJECT,
					"' where panelCategoryKey = ",
					"'control_panel.configuration'")));

		registry.register(
			"13.13.0", "13.13.1",
			UpgradeProcessFactory.alterColumnType(
				"ObjectDefinition", "label", "TEXT null"),
			UpgradeProcessFactory.alterColumnType(
				"ObjectDefinition", "pluralLabel", "TEXT null"),
			UpgradeProcessFactory.alterColumnType(
				"ObjectField", "label", "TEXT null"));

		registry.register(
			"13.13.1", "13.13.2",
			new ObjectEntryExtensionTableUpgradeProcess());

		registry.register(
			"13.13.2", "13.13.3",
			new ObjectEntryGroupIdUpgradeProcess(
				_classNameLocalService, _companyLocalService,
				_friendlyURLEntryLocalService));

		registry.register(
			"13.13.3", "13.14.0",
			UpgradeProcessFactory.addColumns("ObjectEntry", "type_ INTEGER"),
			UpgradeProcessFactory.runSQL(
				"update ObjectEntry set type_ = " +
					ObjectEntryConstants.TYPE_DEFAULT),
			UpgradeProcessFactory.runSQL(
				StringBundler.concat(
					"update ObjectEntry set type_ = ",
					ObjectEntryConstants.TYPE_LATEST_APPROVED,
					" where objectEntryId != headObjectEntryId")));

		registry.register(
			"13.14.0", "13.15.0", new ObjectFieldPriorityUpgradeProcess());

		registry.register(
			"13.15.0", "13.16.0",
			new ObjectRelationshipPriorityUpgradeProcess());
	}

	private static final String[] _REMOVED_PANEL_CATEGORY_KEYS = {
		"applications_menu.applications.batch_planner",
		"applications_menu.applications.commerce",
		"applications_menu.applications.communication",
		"applications_menu.applications.content",
		"applications_menu.applications.custom.apps",
		"applications_menu.applications.design",
		"applications_menu.applications.personalization",
		"applications_menu.applications.publications",
		"control_panel.search_experiences", "control_panel.search_tuning"
	};

	@Reference
	private ClassNameLocalService _classNameLocalService;

	@Reference
	private CompanyLocalService _companyLocalService;

	@Reference
	private FriendlyURLEntryLocalService _friendlyURLEntryLocalService;

	@Reference
	private FriendlyURLSeparatorConfigurationManager
		_friendlyURLSeparatorConfigurationManager;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private Language _language;

	@Reference
	private Localization _localization;

	@Reference
	private NotificationTemplateLocalService _notificationTemplateLocalService;

	@Reference
	private PLOEntryLocalService _ploEntryLocalService;

	@Reference
	private ResourceActionLocalService _resourceActionLocalService;

	@Reference
	private ResourceLocalService _resourceLocalService;

	@Reference
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Reference
	private RoleLocalService _roleLocalService;

	@Reference
	private SystemObjectDefinitionManagerRegistry
		_systemObjectDefinitionManagerRegistry;

	@Reference
	private UserLocalService _userLocalService;

}