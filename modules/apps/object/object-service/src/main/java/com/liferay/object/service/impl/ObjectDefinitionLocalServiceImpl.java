/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.service.impl;

import com.liferay.account.service.AccountEntryLocalService;
import com.liferay.account.service.AccountEntryOrganizationRelLocalService;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.asset.list.service.AssetListEntryLocalService;
import com.liferay.depot.constants.DepotRolesConstants;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.document.library.kernel.service.DLFileEntryLocalService;
import com.liferay.document.library.text.DLFileEntryTextProvider;
import com.liferay.exportimport.kernel.empty.model.EmptyModelManager;
import com.liferay.exportimport.kernel.empty.model.EmptyModelManagerUtil;
import com.liferay.fragment.cache.FragmentEntryLinkCache;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.friendly.url.separator.util.FriendlyURLSeparatorUtil;
import com.liferay.friendly.url.service.FriendlyURLEntryLocalService;
import com.liferay.layout.model.LayoutClassedModelUsage;
import com.liferay.layout.service.LayoutClassedModelUsageLocalService;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectDefinitionSettingConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectFieldSettingConstants;
import com.liferay.object.constants.ObjectRelationshipConstants;
import com.liferay.object.constants.ObjectValidationRuleSettingConstants;
import com.liferay.object.definition.setting.util.ObjectDefinitionSettingUtil;
import com.liferay.object.definition.tree.util.ObjectDefinitionTreeUtil;
import com.liferay.object.definition.util.ObjectDefinitionThreadLocal;
import com.liferay.object.definition.util.ObjectDefinitionUtil;
import com.liferay.object.definition.util.ObjectDefinitionValidationThreadLocal;
import com.liferay.object.deployer.ObjectDefinitionDeployer;
import com.liferay.object.entry.scope.provider.ObjectEntryScopeProvider;
import com.liferay.object.entry.scope.provider.ObjectEntryScopeProviderRegistry;
import com.liferay.object.entry.util.ObjectEntryThreadLocal;
import com.liferay.object.exception.DuplicateObjectDefinitionExternalReferenceCodeException;
import com.liferay.object.exception.NoSuchObjectFieldException;
import com.liferay.object.exception.ObjectDefinitionAccountEntryRestrictedException;
import com.liferay.object.exception.ObjectDefinitionAccountEntryRestrictedObjectFieldIdException;
import com.liferay.object.exception.ObjectDefinitionActiveException;
import com.liferay.object.exception.ObjectDefinitionClassNameException;
import com.liferay.object.exception.ObjectDefinitionEnableCategorizationException;
import com.liferay.object.exception.ObjectDefinitionEnableCommentsException;
import com.liferay.object.exception.ObjectDefinitionEnableFormContainerException;
import com.liferay.object.exception.ObjectDefinitionEnableFriendlyURLCustomizationException;
import com.liferay.object.exception.ObjectDefinitionEnableObjectEntryHistoryException;
import com.liferay.object.exception.ObjectDefinitionEnableObjectEntryScheduleException;
import com.liferay.object.exception.ObjectDefinitionEnableObjectEntrySubscriptionException;
import com.liferay.object.exception.ObjectDefinitionEnableObjectEntryVersioningException;
import com.liferay.object.exception.ObjectDefinitionExternalReferenceCodeException;
import com.liferay.object.exception.ObjectDefinitionFriendlyURLSeparatorException;
import com.liferay.object.exception.ObjectDefinitionLabelException;
import com.liferay.object.exception.ObjectDefinitionModifiableException;
import com.liferay.object.exception.ObjectDefinitionNameException;
import com.liferay.object.exception.ObjectDefinitionPluralLabelException;
import com.liferay.object.exception.ObjectDefinitionScopeException;
import com.liferay.object.exception.ObjectDefinitionSettingNameException;
import com.liferay.object.exception.ObjectDefinitionSettingValueException;
import com.liferay.object.exception.ObjectDefinitionStatusException;
import com.liferay.object.exception.ObjectDefinitionSystemException;
import com.liferay.object.exception.ObjectDefinitionValidationException;
import com.liferay.object.exception.ObjectDefinitionValidationException.ValidationError;
import com.liferay.object.exception.ObjectDefinitionVersionException;
import com.liferay.object.exception.ObjectFieldBusinessTypeException;
import com.liferay.object.exception.ObjectFieldRelationshipTypeException;
import com.liferay.object.exception.ObjectRelationshipEdgeException;
import com.liferay.object.exception.RequiredObjectDefinitionException;
import com.liferay.object.field.builder.DateObjectFieldBuilder;
import com.liferay.object.field.builder.DateTimeObjectFieldBuilder;
import com.liferay.object.field.builder.LongIntegerObjectFieldBuilder;
import com.liferay.object.field.builder.ObjectFieldBuilder;
import com.liferay.object.field.builder.TextObjectFieldBuilder;
import com.liferay.object.field.business.type.ObjectFieldBusinessTypeRegistry;
import com.liferay.object.field.setting.builder.ObjectFieldSettingBuilder;
import com.liferay.object.field.util.ObjectFieldUtil;
import com.liferay.object.internal.dao.db.ObjectDBManagerUtil;
import com.liferay.object.internal.definition.security.permission.resource.util.ObjectDefinitionResourcePermissionUtil;
import com.liferay.object.internal.deployer.InactiveObjectDefinitionDeployerUtil;
import com.liferay.object.internal.deployer.ObjectDefinitionDeployerImpl;
import com.liferay.object.model.ObjectAction;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectDefinitionSetting;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectEntryTable;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectFolder;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.model.ObjectValidationRuleSetting;
import com.liferay.object.model.impl.ObjectDefinitionImpl;
import com.liferay.object.petra.sql.dsl.DynamicObjectDefinitionLocalizationTable;
import com.liferay.object.petra.sql.dsl.DynamicObjectDefinitionLocalizationTableFactory;
import com.liferay.object.petra.sql.dsl.DynamicObjectDefinitionTable;
import com.liferay.object.petra.sql.dsl.DynamicObjectDefinitionTableFactory;
import com.liferay.object.scope.ObjectScopeProvider;
import com.liferay.object.scope.ObjectScopeProviderRegistry;
import com.liferay.object.service.ObjectActionLocalService;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectDefinitionLocalServiceUtil;
import com.liferay.object.service.ObjectDefinitionSettingLocalService;
import com.liferay.object.service.ObjectEntryFolderLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectEntryService;
import com.liferay.object.service.ObjectEntryVersionLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.object.service.ObjectFolderItemLocalService;
import com.liferay.object.service.ObjectFolderLocalService;
import com.liferay.object.service.ObjectLayoutLocalService;
import com.liferay.object.service.ObjectLayoutTabLocalService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.object.service.ObjectValidationRuleLocalService;
import com.liferay.object.service.ObjectViewLocalService;
import com.liferay.object.service.base.ObjectDefinitionLocalServiceBaseImpl;
import com.liferay.object.service.persistence.ObjectDefinitionSettingPersistence;
import com.liferay.object.service.persistence.ObjectEntryPersistence;
import com.liferay.object.service.persistence.ObjectFieldPersistence;
import com.liferay.object.service.persistence.ObjectFolderPersistence;
import com.liferay.object.service.persistence.ObjectRelationshipPersistence;
import com.liferay.object.service.persistence.ObjectValidationRuleSettingPersistence;
import com.liferay.object.system.SystemObjectDefinitionManager;
import com.liferay.osgi.service.tracker.collections.EagerServiceTrackerCustomizer;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMapFactory;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.sql.dsl.Column;
import com.liferay.petra.sql.dsl.Table;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.aop.AopService;
import com.liferay.portal.db.partition.util.DBPartitionUtil;
import com.liferay.portal.kernel.cluster.ClusterExecutorUtil;
import com.liferay.portal.kernel.cluster.ClusterRequest;
import com.liferay.portal.kernel.dao.jdbc.CurrentConnection;
import com.liferay.portal.kernel.dao.orm.ActionableDynamicQuery;
import com.liferay.portal.kernel.dao.orm.DefaultActionableDynamicQuery;
import com.liferay.portal.kernel.dao.orm.FinderCacheUtil;
import com.liferay.portal.kernel.dao.orm.Property;
import com.liferay.portal.kernel.dao.orm.PropertyFactoryUtil;
import com.liferay.portal.kernel.dao.orm.RestrictionsFactoryUtil;
import com.liferay.portal.kernel.dao.orm.Session;
import com.liferay.portal.kernel.dependency.manager.DependencyManagerSyncUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.lazy.referencing.LazyReferencingThreadLocal;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.mass.delete.MassDeleteCacheThreadLocal;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Portlet;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.SystemEventConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.WorkflowDefinitionLink;
import com.liferay.portal.kernel.model.WorkflowDefinitionLinkModel;
import com.liferay.portal.kernel.model.WorkflowInstanceLink;
import com.liferay.portal.kernel.module.framework.service.IdentifiableOSGiService;
import com.liferay.portal.kernel.portlet.FriendlyURLResolver;
import com.liferay.portal.kernel.portlet.FriendlyURLResolverRegistryUtil;
import com.liferay.portal.kernel.search.Indexable;
import com.liferay.portal.kernel.search.IndexableType;
import com.liferay.portal.kernel.security.RandomUtil;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.security.permission.ResourceActions;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ListTypeLocalService;
import com.liferay.portal.kernel.service.OrganizationLocalService;
import com.liferay.portal.kernel.service.PersistedModelLocalService;
import com.liferay.portal.kernel.service.PortletLocalService;
import com.liferay.portal.kernel.service.ResourceLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.SystemEventLocalService;
import com.liferay.portal.kernel.service.UserGroupRoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.WorkflowDefinitionLinkLocalService;
import com.liferay.portal.kernel.service.WorkflowInstanceLinkLocalService;
import com.liferay.portal.kernel.service.persistence.ResourcePermissionPersistence;
import com.liferay.portal.kernel.systemevent.SystemEvent;
import com.liferay.portal.kernel.transaction.TransactionCallbackUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.FriendlyURLNormalizer;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.MethodHandler;
import com.liferay.portal.kernel.util.MethodKey;
import com.liferay.portal.kernel.util.OrderByComparator;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalRunMode;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.TextFormatter;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.kernel.workflow.WorkflowInstanceManager;
import com.liferay.portal.language.override.service.PLOEntryLocalService;
import com.liferay.portal.search.localization.SearchLocalizationHelper;
import com.liferay.portal.search.ml.embedding.text.TextEmbeddingDocumentContributor;
import com.liferay.portal.search.spi.model.query.contributor.ModelPreFilterContributor;
import com.liferay.portal.service.impl.LayoutLocalServiceHelper;
import com.liferay.portal.util.PortalInstances;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;
import com.liferay.portal.workflow.constants.WorkflowDefinitionConstants;
import com.liferay.portal.workflow.kaleo.model.KaleoDefinition;
import com.liferay.portal.workflow.kaleo.service.KaleoDefinitionLocalService;
import com.liferay.sharing.security.permission.resource.SharingModelResourcePermissionConfigurator;
import com.liferay.sharing.service.SharingEntryLocalService;
import com.liferay.subscription.service.SubscriptionLocalService;
import com.liferay.trash.service.TrashEntryLocalService;

import java.sql.PreparedStatement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceReference;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Marco Leo
 * @author Brian Wing Shun Chan
 */
@Component(
	property = "model.class.name=com.liferay.object.model.ObjectDefinition",
	service = AopService.class
)
public class ObjectDefinitionLocalServiceImpl
	extends ObjectDefinitionLocalServiceBaseImpl {

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public ObjectDefinition addCustomObjectDefinition(
			String externalReferenceCode, long userId, long objectFolderId,
			String className, Map<Locale, String> descriptionMap,
			boolean enableCategorization, boolean enableComments,
			boolean enableFormContainer, boolean enableFriendlyURLCustomization,
			boolean enableIndexSearch, boolean enableObjectEntryDraft,
			boolean enableObjectEntrySchedule,
			boolean enableObjectEntrySubscription,
			boolean enableObjectEntryVersioning, String friendlyURLSeparator,
			Map<Locale, String> labelMap, String name, String panelAppOrder,
			String panelCategoryKey, Map<Locale, String> pluralLabelMap,
			boolean portlet, String scope, String storageType,
			List<ObjectDefinitionSetting> objectDefinitionSettings,
			List<ObjectField> objectFields,
			List<WorkflowDefinitionLink> workflowDefinitionLinks,
			ServiceContext serviceContext)
		throws PortalException {

		return _addObjectDefinition(
			externalReferenceCode, userId, objectFolderId, className, null,
			descriptionMap, enableCategorization, enableComments,
			enableFormContainer, enableFriendlyURLCustomization,
			enableIndexSearch, enableObjectEntryDraft, false,
			enableObjectEntrySchedule, enableObjectEntrySubscription,
			enableObjectEntryVersioning, friendlyURLSeparator, labelMap, true,
			name, panelAppOrder, panelCategoryKey, null, null, pluralLabelMap,
			portlet, scope, storageType, false, null, 0,
			WorkflowConstants.STATUS_DRAFT, objectDefinitionSettings,
			objectFields, workflowDefinitionLinks, serviceContext);
	}

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public ObjectDefinition addObjectDefinition(
			String externalReferenceCode, long userId, long objectFolderId,
			boolean modifiable, String scope, boolean system)
		throws PortalException {

		return _addObjectDefinition(
			externalReferenceCode, userId, objectFolderId, modifiable, scope,
			system ||
			externalReferenceCode.startsWith(
				ObjectDefinitionConstants.
					EXTERNAL_REFERENCE_CODE_PREFIX_SYSTEM_OBJECT_DEFINITION));
	}

	@Override
	public void addOrUpdateObjectDefinitionPLOEntries(
			ObjectDefinition objectDefinition)
		throws PortalException {

		try {
			for (Locale locale : _language.getAvailableLocales()) {
				String languageId = LocaleUtil.toLanguageId(locale);

				_ploEntryLocalService.addOrUpdatePLOEntry(
					null, objectDefinition.getCompanyId(),
					objectDefinition.getUserId(),
					"model.resource." + objectDefinition.getClassName(),
					languageId, objectDefinition.getLabel(locale));
				_ploEntryLocalService.addOrUpdatePLOEntry(
					null, objectDefinition.getCompanyId(),
					objectDefinition.getUserId(),
					"model.resource." + objectDefinition.getResourceName(),
					languageId, objectDefinition.getPluralLabel(locale));
			}
		}
		catch (PortalException portalException) {
			_handleException(portalException, null, null);
		}
	}

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public ObjectDefinition addOrUpdateSystemObjectDefinition(
			long companyId, long objectFolderId,
			SystemObjectDefinitionManager systemObjectDefinitionManager)
		throws PortalException {

		ObjectDefinition objectDefinition =
			objectDefinitionPersistence.fetchByC_N(
				companyId, systemObjectDefinitionManager.getName());

		long userId = _userLocalService.getGuestUserId(companyId);

		if (objectDefinition == null) {
			Table table = systemObjectDefinitionManager.getTable();
			Column<?, Long> primaryKeyColumn =
				systemObjectDefinitionManager.getPrimaryKeyColumn();

			objectDefinition = addSystemObjectDefinition(
				systemObjectDefinitionManager.getExternalReferenceCode(),
				userId, objectFolderId,
				systemObjectDefinitionManager.getModelClassName(),
				table.getTableName(), null, false, false, false, false, true,
				false, false, false, false, false, null,
				systemObjectDefinitionManager.getLabelMap(), false,
				systemObjectDefinitionManager.getName(), null, null,
				primaryKeyColumn.getName(), primaryKeyColumn.getName(),
				systemObjectDefinitionManager.getPluralLabelMap(), false,
				systemObjectDefinitionManager.getScope(),
				systemObjectDefinitionManager.getTitleObjectFieldName(),
				systemObjectDefinitionManager.getVersion(),
				WorkflowConstants.STATUS_APPROVED, Collections.emptyList(),
				systemObjectDefinitionManager.getObjectFields(),
				Collections.emptyList());

			_addOrUpdateObjectActions(
				userId, objectDefinition.getObjectDefinitionId(),
				systemObjectDefinitionManager.getObjectActions());

			return objectDefinition;
		}

		objectDefinition.setObjectFolderId(objectFolderId);
		objectDefinition.setLabelMap(
			systemObjectDefinitionManager.getLabelMap());
		objectDefinition.setPluralLabelMap(
			systemObjectDefinitionManager.getPluralLabelMap());

		objectDefinition = objectDefinitionPersistence.update(objectDefinition);

		List<ObjectField> newObjectFields =
			systemObjectDefinitionManager.getObjectFields();

		List<ObjectField> oldObjectFields =
			_objectFieldPersistence.findByODI_DTN(
				objectDefinition.getObjectDefinitionId(),
				objectDefinition.getDBTableName());

		for (ObjectField oldObjectField : oldObjectFields) {
			if (!oldObjectField.isSystem() ||
				ObjectFieldUtil.isMetadata(oldObjectField.getName()) ||
				_hasObjectField(newObjectFields, oldObjectField)) {

				continue;
			}

			_objectFieldPersistence.remove(oldObjectField);
		}

		boolean updateVersion = true;

		for (ObjectField newObjectField : newObjectFields) {
			ObjectField oldObjectField = _objectFieldPersistence.fetchByODI_N(
				objectDefinition.getObjectDefinitionId(),
				newObjectField.getName());

			if (oldObjectField == null) {
				_objectFieldLocalService.addSystemObjectField(
					newObjectField.getExternalReferenceCode(), userId,
					newObjectField.getListTypeDefinitionId(),
					objectDefinition.getObjectDefinitionId(),
					newObjectField.getBusinessType(),
					newObjectField.getDBColumnName(),
					objectDefinition.getDBTableName(),
					newObjectField.getDBType(),
					newObjectField.getDescriptionMap(), false, false, "",
					newObjectField.getLabelMap(), newObjectField.isLocalized(),
					newObjectField.getName(), newObjectField.getReadOnly(),
					newObjectField.getReadOnlyConditionExpression(),
					newObjectField.isRequired(), newObjectField.isState(),
					newObjectField.getObjectFieldSettings());
			}
			else if (!oldObjectField.isSystem()) {
				_log.error(
					StringBundler.concat(
						"Unable to add system object field \"",
						newObjectField.getName(), "\" to object definition \"",
						objectDefinition.getName(),
						"\" because a custom object field has the same name"));

				updateVersion = false;
			}
			else if (!Objects.equals(
						oldObjectField.getDBType(),
						newObjectField.getDBType()) ||
					 !Objects.equals(
						 oldObjectField.isRequired(),
						 newObjectField.isRequired())) {

				oldObjectField.setBusinessType(
					newObjectField.getBusinessType());
				oldObjectField.setDBType(newObjectField.getDBType());
				oldObjectField.setRequired(newObjectField.isRequired());

				_objectFieldPersistence.update(oldObjectField);
			}
		}

		_addOrUpdateObjectActions(
			userId, objectDefinition.getObjectDefinitionId(),
			systemObjectDefinitionManager.getObjectActions());

		if (updateVersion) {
			objectDefinition.setVersion(
				systemObjectDefinitionManager.getVersion());

			objectDefinition = objectDefinitionPersistence.update(
				objectDefinition);
		}

		return objectDefinition;
	}

	@Override
	public void addOrUpdateWorkflowDefinitionLinks(
			ObjectDefinition objectDefinition,
			List<WorkflowDefinitionLink> workflowDefinitionLinks)
		throws PortalException {

		_validateWorkflowDefinitionLinks(
			objectDefinition.getObjectDefinitionSettings(),
			objectDefinition.getScope(), workflowDefinitionLinks);

		_addOrUpdateWorkflowDefinitionLinks(
			objectDefinition, workflowDefinitionLinks);
	}

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public ObjectDefinition addSystemObjectDefinition(
			String externalReferenceCode, long userId, long objectFolderId,
			String className, String dbTableName,
			Map<Locale, String> descriptionMap, boolean enableCategorization,
			boolean enableComments, boolean enableFormContainer,
			boolean enableFriendlyURLCustomization, boolean enableIndexSearch,
			boolean enableObjectEntryDraft, boolean enableObjectEntryHistory,
			boolean enableObjectEntrySchedule,
			boolean enableObjectEntrySubscription,
			boolean enableObjectEntryVersioning, String friendlyURLSeparator,
			Map<Locale, String> labelMap, boolean modifiable, String name,
			String panelAppOrder, String panelCategoryKey,
			String pkObjectFieldDBColumnName, String pkObjectFieldName,
			Map<Locale, String> pluralLabelMap, boolean portlet, String scope,
			String titleObjectFieldName, int version, int status,
			List<ObjectDefinitionSetting> objectDefinitionSettings,
			List<ObjectField> objectFields,
			List<WorkflowDefinitionLink> workflowDefinitionLinks)
		throws PortalException {

		return _addObjectDefinition(
			externalReferenceCode, userId, objectFolderId, className,
			dbTableName, descriptionMap, enableCategorization, enableComments,
			enableFormContainer, enableFriendlyURLCustomization,
			enableIndexSearch, enableObjectEntryDraft, enableObjectEntryHistory,
			enableObjectEntrySchedule, enableObjectEntrySubscription,
			enableObjectEntryVersioning, friendlyURLSeparator, labelMap,
			modifiable, name, panelAppOrder, panelCategoryKey,
			pkObjectFieldDBColumnName, pkObjectFieldName, pluralLabelMap,
			portlet, scope, ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT,
			true, titleObjectFieldName, version, status,
			objectDefinitionSettings, objectFields, workflowDefinitionLinks,
			new ServiceContext());
	}

	@Override
	public void deleteCompanyObjectDefinitions(long companyId)
		throws PortalException {

		List<ObjectDefinition> objectDefinitions =
			objectDefinitionPersistence.findByCompanyId(companyId);

		for (ObjectDefinition objectDefinition : objectDefinitions) {
			objectDefinitionLocalService.deleteObjectDefinition(
				objectDefinition);
		}
	}

	@Indexable(type = IndexableType.DELETE)
	@Override
	public ObjectDefinition deleteObjectDefinition(long objectDefinitionId)
		throws PortalException {

		ObjectDefinition objectDefinition =
			objectDefinitionPersistence.findByPrimaryKey(objectDefinitionId);

		return deleteObjectDefinition(objectDefinition);
	}

	@Indexable(type = IndexableType.DELETE)
	@Override
	@SystemEvent(
		action = SystemEventConstants.ACTION_SKIP,
		type = SystemEventConstants.TYPE_DELETE
	)
	public ObjectDefinition deleteObjectDefinition(
			ObjectDefinition objectDefinition)
		throws PortalException {

		if (!PortalInstances.isCurrentCompanyInDeletionProcess() &&
			!PortalRunMode.isTestMode() &&
			objectDefinition.isUnmodifiableSystemObject()) {

			throw new RequiredObjectDefinitionException();
		}

		if (!PortalInstances.isCurrentCompanyInDeletionProcess() &&
			ArrayUtil.isNotEmpty(
				objectDefinition.getRootObjectDefinitionIds())) {

			throw new ObjectRelationshipEdgeException(
				"To delete this object, you must first disable inheritance " +
					"and delete its relationships",
				"to-delete-this-object-you-must-first-disable-inheritance-" +
					"and-delete-its-relationships");
		}

		if (objectDefinition.isSystem() &&
			!ObjectDefinitionUtil.isInvokerBundleAllowed()) {

			throw new ObjectDefinitionSystemException(
				"Only allowed bundles can delete system object definitions");
		}

		_objectActionLocalService.deleteObjectActions(
			objectDefinition.getObjectDefinitionId());

		if (!objectDefinition.isUnmodifiableSystemObject()) {
			_deleteObjectDefinitionPLOEntries(objectDefinition);

			ActionableDynamicQuery actionableDynamicQuery =
				new DefaultActionableDynamicQuery() {

					@Override
					protected void intervalCompleted(
							long startPrimaryKey, long endPrimaryKey)
						throws PortalException {

						Session portletSession =
							_objectEntryPersistence.openSession();

						portletSession.flush();

						portletSession.clear();

						Session portalSession =
							_resourcePermissionPersistence.openSession();

						portalSession.flush();

						portalSession.clear();
					}

				};

			actionableDynamicQuery.setAddCriteriaMethod(
				dynamicQuery -> {
					Property nameProperty = PropertyFactoryUtil.forName(
						"objectDefinitionId");

					dynamicQuery.add(
						nameProperty.eq(
							objectDefinition.getObjectDefinitionId()));
				});
			actionableDynamicQuery.setBaseLocalService(
				_objectEntryLocalService);
			actionableDynamicQuery.setClassLoader(getClassLoader());
			actionableDynamicQuery.setModelClass(ObjectEntry.class);

			AtomicBoolean deletedMarker = new AtomicBoolean();

			actionableDynamicQuery.setPerformActionMethod(
				(ObjectEntry objectEntry) -> {
					deletedMarker.set(true);

					_objectEntryLocalService.deleteObjectEntry(objectEntry);
				});

			actionableDynamicQuery.setPrimaryKeyPropertyName("objectEntryId");

			try (SafeCloseable safeCloseable =
					ObjectDefinitionThreadLocal.
						setDeleteObjectDefinitionIdWithSafeCloseable(
							objectDefinition.getObjectDefinitionId())) {

				actionableDynamicQuery.performActions();

				if (deletedMarker.get()) {
					_resourcePermissionLocalService.deleteResourcePermissions(
						objectDefinition.getCompanyId(),
						objectDefinition.getClassName(),
						ResourceConstants.SCOPE_INDIVIDUAL);

					_assetEntryLocalService.deleteEntries(
						objectDefinition.getCompanyId(),
						objectDefinition.getClassName());

					_friendlyURLEntryLocalService.
						deleteCompanyFriendlyURLEntries(
							objectDefinition.getCompanyId(),
							_classNameLocalService.getClassNameId(
								objectDefinition.getClassName()));

					_objectEntryVersionLocalService.
						deleteObjectEntryVersionByObjectDefinitionId(
							objectDefinition.getObjectDefinitionId());

					_sharingEntryLocalService.deleteCompanySharingEntries(
						objectDefinition.getCompanyId(),
						_classNameLocalService.getClassNameId(
							objectDefinition.getClassName()));

					_subscriptionLocalService.deleteSubscriptions(
						objectDefinition.getCompanyId(),
						objectDefinition.getClassName());
					_trashEntryLocalService.deleteTrashEntries(
						objectDefinition.getCompanyId(),
						objectDefinition.getClassName());

					_deleteFromTable(objectDefinition.getDBTableName());

					_deleteFromTable(
						objectDefinition.getExtensionDBTableName());

					DynamicObjectDefinitionLocalizationTable
						dynamicObjectDefinitionLocalizationTable =
							DynamicObjectDefinitionLocalizationTableFactory.
								create(
									objectDefinition, _objectFieldLocalService);

					if (dynamicObjectDefinitionLocalizationTable != null) {
						_deleteFromTable(
							objectDefinition.getLocalizationDBTableName());
					}
				}
			}
		}

		try (SafeCloseable safeCloseable =
				ObjectDefinitionThreadLocal.
					setDeleteObjectDefinitionIdWithSafeCloseable(
						objectDefinition.getObjectDefinitionId())) {

			_objectDefinitionSettingLocalService.
				deleteObjectDefinitionSettingByObjectDefinitionId(
					objectDefinition.getObjectDefinitionId());

			_objectFieldLocalService.deleteObjectFieldByObjectDefinitionId(
				objectDefinition.getObjectDefinitionId());

			_objectFolderItemLocalService.
				deleteObjectFolderItemByObjectDefinitionId(
					objectDefinition.getObjectDefinitionId());

			_objectLayoutLocalService.deleteObjectLayouts(
				objectDefinition.getObjectDefinitionId());

			for (ObjectRelationship objectRelationship :
					_objectRelationshipPersistence.findByODI1_R(
						objectDefinition.getObjectDefinitionId(), false)) {

				_deleteCompositeKeyObjectValidationRule(
					objectRelationship.getObjectFieldId2());

				_objectRelationshipLocalService.deleteObjectRelationship(
					objectRelationship);
			}

			_objectValidationRuleLocalService.deleteObjectValidationRules(
				objectDefinition.getObjectDefinitionId());

			for (ObjectRelationship objectRelationship :
					_objectRelationshipPersistence.findByODI2_R(
						objectDefinition.getObjectDefinitionId(), false)) {

				_objectRelationshipLocalService.deleteObjectRelationship(
					objectRelationship);
			}

			_objectViewLocalService.deleteObjectViews(
				objectDefinition.getObjectDefinitionId());

			_resourceLocalService.deleteResource(
				objectDefinition.getCompanyId(),
				ObjectDefinition.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				objectDefinition.getObjectDefinitionId());

			_workflowDefinitionLinkLocalService.deleteWorkflowDefinitionLinks(
				objectDefinition.getCompanyId(),
				objectDefinition.getClassName());
		}

		if (objectDefinition.isUnmodifiableSystemObject()) {
			_dropTable(objectDefinition.getExtensionDBTableName());
		}
		else {
			boolean approved = objectDefinition.isApproved();

			if (approved) {
				_assetListEntryLocalService.updateAssetListEntryTypeSettings(
					objectDefinition.getCompanyId(),
					_classNameLocalService.getClassNameId(
						objectDefinition.getClassName()));

				_portletLocalService.removePortletModelResources(
					objectDefinition.getCompanyId(),
					objectDefinition.getPortletId());

				try (SafeCloseable safeCloseable = CompanyThreadLocal.lock(
						objectDefinition.getCompanyId())) {

					ObjectDefinitionResourcePermissionUtil.
						removeResourceActions(
							_objectActionLocalService, objectDefinition,
							_objectFieldLocalService, _resourceActions);
				}
				catch (Exception exception) {
					throw new PortalException(exception);
				}
			}

			_undeployObjectDefinition(objectDefinition, approved);
		}

		objectDefinitionPersistence.remove(objectDefinition);

		Set<String> names = MassDeleteCacheThreadLocal.getMassDeleteCache(
			ResourcePermissionLocalService.class.getName(), HashSet::new);

		if (names != null) {
			for (String name : names) {
				_resourcePermissionLocalService.deleteResourcePermissions(name);
			}
		}

		return objectDefinition;
	}

	@Override
	public void deployInactiveObjectDefinition(
		ObjectDefinition objectDefinition) {

		undeployObjectDefinition(objectDefinition);

		_inactiveServiceRegistrationsMap.computeIfAbsent(
			DBPartitionUtil.getPartitionKey(
				objectDefinition.getObjectDefinitionId()),
			objectDefinitionId -> InactiveObjectDefinitionDeployerUtil.deploy(
				_bundleContext, _objectEntryService, _objectFieldLocalService,
				_objectRelationshipLocalService, objectDefinition));
	}

	@Override
	public void deployObjectDefinition(ObjectDefinition objectDefinition) {
		undeployObjectDefinition(objectDefinition);

		_deploy(
			_objectDefinitionDeployer,
			_objectDefinitionDeployerServiceRegistrationsMap, objectDefinition);

		for (ObjectDefinitionDeployer objectDefinitionDeployer :
				_serviceTrackerMap.keySet()) {

			_deploy(
				objectDefinitionDeployer,
				_serviceTrackerMap.getService(objectDefinitionDeployer),
				objectDefinition);
		}
	}

	@Override
	public ObjectDefinition enableAccountEntryRestricted(
			ObjectRelationship objectRelationship)
		throws PortalException {

		ObjectDefinition objectDefinition1 = getObjectDefinition(
			objectRelationship.getObjectDefinitionId1());

		if (!Objects.equals(objectDefinition1.getShortName(), "AccountEntry")) {
			throw new ObjectDefinitionAccountEntryRestrictedException(
				"Custom object definitions can only be restricted by account " +
					"entry");
		}

		ObjectDefinition objectDefinition2 = getObjectDefinition(
			objectRelationship.getObjectDefinitionId2());

		if (objectDefinition2.isAccountEntryRestricted()) {
			return objectDefinition2;
		}

		objectDefinition2.setAccountEntryRestrictedObjectFieldId(
			objectRelationship.getObjectFieldId2());

		objectDefinition2.setAccountEntryRestricted(true);

		objectDefinition2 = objectDefinitionPersistence.update(
			objectDefinition2);

		_objectFieldLocalService.updateRequired(
			objectRelationship.getObjectFieldId2(), true);

		return objectDefinition2;
	}

	@Override
	public ObjectDefinition
			enableAccountEntryRestrictedForNondefaultStorageType(
				ObjectField objectField)
		throws PortalException {

		if (!objectField.compareBusinessType(
				ObjectFieldConstants.BUSINESS_TYPE_INTEGER) &&
			!objectField.compareBusinessType(
				ObjectFieldConstants.BUSINESS_TYPE_LONG_INTEGER) &&
			!objectField.compareBusinessType(
				ObjectFieldConstants.BUSINESS_TYPE_TEXT)) {

			throw new ObjectDefinitionAccountEntryRestrictedException(
				"Custom object definitions can only be restricted by an " +
					"integer, long integer, or text field");
		}

		ObjectDefinition objectDefinition = getObjectDefinition(
			objectField.getObjectDefinitionId());

		if (objectDefinition.isDefaultStorageType()) {
			throw new UnsupportedOperationException();
		}

		objectDefinition.setAccountEntryRestrictedObjectFieldId(
			objectField.getObjectFieldId());
		objectDefinition.setAccountEntryRestricted(true);

		return objectDefinitionPersistence.update(objectDefinition);
	}

	@Override
	public ObjectDefinition fetchObjectDefinition(long companyId, String name) {
		return objectDefinitionPersistence.fetchByC_N(companyId, name);
	}

	@Override
	public ObjectDefinition fetchObjectDefinitionByClassName(
		long companyId, String className) {

		return objectDefinitionPersistence.fetchByC_C(companyId, className);
	}

	@Override
	public ObjectDefinition fetchSystemObjectDefinition(
		long companyId, String name) {

		for (ObjectDefinition systemObjectDefinition :
				getSystemObjectDefinitions()) {

			if (Objects.equals(systemObjectDefinition.getName(), name) &&
				Objects.equals(
					systemObjectDefinition.getCompanyId(), companyId)) {

				return systemObjectDefinition;
			}
		}

		return null;
	}

	@Override
	public Class<?>[] getAopInterfaces() {
		return new Class<?>[] {
			IdentifiableOSGiService.class, PersistedModelLocalService.class,

			// LPD-49994 ObjectDefinitionLocalService must come after
			// PersistedModelLocalService

			ObjectDefinitionLocalService.class
		};
	}

	@Override
	public List<ObjectDefinition> getCustomObjectDefinitions(int status) {
		return objectDefinitionPersistence.findByS_S(false, status);
	}

	@Override
	public ObjectDefinition getObjectDefinition(long objectDefinitionId)
		throws PortalException {

		return objectDefinitionPersistence.findByPrimaryKey(objectDefinitionId);
	}

	@Override
	public ObjectDefinition getObjectDefinition(long companyId, String name)
		throws PortalException {

		return objectDefinitionPersistence.findByC_N(companyId, name);
	}

	@Override
	public ObjectDefinition getObjectDefinitionByClassName(
			long companyId, String className)
		throws PortalException {

		return objectDefinitionPersistence.findByC_C(companyId, className);
	}

	@Override
	public List<ObjectDefinition> getObjectDefinitions(
		boolean accountEntryRestricted) {

		return objectDefinitionPersistence.findByAccountEntryRestricted(
			accountEntryRestricted);
	}

	@Override
	public List<ObjectDefinition> getObjectDefinitions(
		long companyId, boolean active, boolean system, int status) {

		return objectDefinitionPersistence.findByC_A_S_S(
			companyId, active, system, status);
	}

	@Override
	public List<ObjectDefinition> getObjectDefinitions(
		long companyId, boolean active, boolean system, int status, int start,
		int end, OrderByComparator<ObjectDefinition> orderByComparator) {

		return objectDefinitionPersistence.findByC_A_S_S(
			companyId, active, system, status, start, end, orderByComparator);
	}

	@Override
	public List<ObjectDefinition> getObjectDefinitions(
		long companyId, boolean active, int status) {

		return objectDefinitionPersistence.findByC_A_S(
			companyId, active, status);
	}

	@Override
	public List<ObjectDefinition> getObjectDefinitions(
		long companyId, int status) {

		return objectDefinitionPersistence.findByC_S(companyId, status);
	}

	@Override
	public int getObjectDefinitionsCount(long companyId)
		throws PortalException {

		return objectDefinitionPersistence.countByCompanyId(companyId);
	}

	@Override
	public int getObjectDefinitionsCount(
			long companyId, boolean active, boolean system, int status)
		throws PortalException {

		return objectDefinitionPersistence.countByC_A_S_S(
			companyId, active, system, status);
	}

	@Override
	public List<ObjectDefinition> getObjectFolderObjectDefinitions(
		long objectFolderId) {

		return objectDefinitionPersistence.findByObjectFolderId(objectFolderId);
	}

	@Override
	public int getObjectFolderObjectDefinitionsCount(long objectFolderId)
		throws PortalException {

		return objectDefinitionPersistence.countByObjectFolderId(
			objectFolderId);
	}

	@Indexable(type = IndexableType.REINDEX)
	public ObjectDefinition getOrAddEmptyObjectDefinition(
			String externalReferenceCode, long companyId, long userId,
			long objectFolderId, boolean modifiable, String scope,
			boolean system)
		throws PortalException {

		return _emptyModelManager.getOrAddEmptyModel(
			ObjectDefinition.class, companyId,
			() -> objectDefinitionLocalService.addObjectDefinition(
				externalReferenceCode, userId, objectFolderId, modifiable,
				scope, system),
			externalReferenceCode,
			this::fetchObjectDefinitionByExternalReferenceCode,
			this::getObjectDefinitionByExternalReferenceCode,
			ObjectDefinition.class.getName());
	}

	@Override
	public List<ObjectDefinition> getSystemObjectDefinitions() {
		return objectDefinitionPersistence.findBySystem(true);
	}

	@Override
	public List<ObjectDefinition> getUnmodifiableSystemObjectDefinitions(
		long companyId) {

		return objectDefinitionPersistence.findByC_M_S(companyId, false, true);
	}

	@Override
	public boolean hasObjectRelationship(long objectDefinitionId) {
		int countByObjectDefinitionId1 =
			_objectRelationshipPersistence.countByObjectDefinitionId1(
				objectDefinitionId);
		int countByObjectDefinitionId2 =
			_objectRelationshipPersistence.countByObjectDefinitionId2(
				objectDefinitionId);

		if ((countByObjectDefinitionId1 > 0) ||
			(countByObjectDefinitionId2 > 0)) {

			return true;
		}

		return false;
	}

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public ObjectDefinition publishCustomObjectDefinition(
			long userId, long objectDefinitionId)
		throws PortalException {

		ObjectDefinition objectDefinition =
			objectDefinitionPersistence.findByPrimaryKey(objectDefinitionId);

		if (objectDefinition.isUnmodifiableSystemObject()) {
			throw new ObjectDefinitionStatusException(
				"Unmodifiable system object definition cannot be published");
		}

		return _publishObjectDefinition(userId, objectDefinition);
	}

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public ObjectDefinition publishSystemObjectDefinition(
			long userId, long objectDefinitionId)
		throws PortalException {

		ObjectDefinition objectDefinition =
			objectDefinitionPersistence.findByPrimaryKey(objectDefinitionId);

		return _publishObjectDefinition(userId, objectDefinition);
	}

	@Override
	public void setAopProxy(Object aopProxy) {
		super.setAopProxy(aopProxy);

		_objectDefinitionDeployer = new ObjectDefinitionDeployerImpl(
			_accountEntryLocalService, _accountEntryOrganizationRelLocalService,
			_assetEntryLocalService, _bundleContext,
			_depotEntryGroupRelLocalService, _depotEntryLocalService,
			_dlFileEntryLocalService, _dlFileEntryTextProvider,
			_groupLocalService, _kaleoDefinitionLocalService,
			_listTypeLocalService, _objectActionLocalService,
			objectDefinitionLocalService, _objectEntryFolderLocalService,
			_objectEntryLocalService, _objectEntryService,
			_objectFieldBusinessTypeRegistry, _objectFieldLocalService,
			_objectFolderLocalService, _objectLayoutLocalService,
			_objectLayoutTabLocalService, _objectRelationshipLocalService,
			_objectScopeProviderRegistry, _objectViewLocalService,
			_organizationLocalService, _portal, _portletLocalService,
			_resourceActions, _userLocalService,
			_resourcePermissionLocalService, _searchLocalizationHelper,
			_sharingModelResourcePermissionConfigurator,
			_systemEventLocalService, _textEmbeddingDocumentContributor,
			_workflowDefinitionLinkLocalService,
			_workflowStatusModelPreFilterContributor,
			_userGroupRoleLocalService);

		_companyLocalService.forEachCompanyId(
			companyId -> {
				List<ObjectDefinition> objectDefinitions =
					objectDefinitionLocalService.getObjectDefinitions(
						companyId, WorkflowConstants.STATUS_APPROVED);

				_objectDefinitionDeployerServiceRegistrationsMap.putAll(
					_objectDefinitionDeployer.deploy(
						companyId,
						ListUtil.filter(
							objectDefinitions,
							objectDefinition -> objectDefinition.isActive())));

				for (ObjectDefinition objectDefinition : objectDefinitions) {
					if (objectDefinition.isActive()) {
						continue;
					}

					_inactiveServiceRegistrationsMap.put(
						DBPartitionUtil.getPartitionKey(
							objectDefinition.getObjectDefinitionId()),
						InactiveObjectDefinitionDeployerUtil.deploy(
							_bundleContext, _objectEntryService,
							_objectFieldLocalService,
							_objectRelationshipLocalService, objectDefinition));
				}
			});

		DependencyManagerSyncUtil.registerSyncCallable(
			() -> {
				_serviceTrackerMap =
					ServiceTrackerMapFactory.openSingleValueMap(
						_bundleContext, ObjectDefinitionDeployer.class, null,
						(serviceReference, emitter) -> emitter.emit(
							_bundleContext.getService(serviceReference)),
						new ObjectDefinitionDeployerServiceTrackerCustomizer());

				return null;
			});
	}

	@Override
	public void undeployObjectDefinition(ObjectDefinition objectDefinition) {
		if (objectDefinition.isUnmodifiableSystemObject()) {
			return;
		}

		try (SafeCloseable safeCloseable = CompanyThreadLocal.lock(
				objectDefinition.getCompanyId())) {

			_undeploy(
				_objectDefinitionDeployer,
				_objectDefinitionDeployerServiceRegistrationsMap,
				objectDefinition);

			for (ObjectDefinitionDeployer objectDefinitionDeployer :
					_serviceTrackerMap.keySet()) {

				_undeploy(
					objectDefinitionDeployer,
					_serviceTrackerMap.getService(objectDefinitionDeployer),
					objectDefinition);
			}

			_unregister(objectDefinition, _inactiveServiceRegistrationsMap);

			_invalidatePortalCache(objectDefinition);
		}
	}

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public ObjectDefinition updateClassName(long objectDefinitionId)
		throws PortalException {

		ObjectDefinition objectDefinition =
			objectDefinitionPersistence.findByPrimaryKey(objectDefinitionId);

		String className = _getUniqueClassName(
			objectDefinition.getClassName(), objectDefinition.isModifiable(),
			objectDefinition.isSystem());

		if (StringUtil.equals(objectDefinition.getClassName(), className)) {
			return objectDefinition;
		}

		objectDefinition.setClassName(className);

		return objectDefinitionPersistence.update(objectDefinition);
	}

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public ObjectDefinition updateCustomObjectDefinition(
			String externalReferenceCode, long objectDefinitionId,
			long accountEntryRestrictedObjectFieldId,
			long descriptionObjectFieldId, long objectFolderId,
			long titleObjectFieldId, boolean accountEntryRestricted,
			boolean active, String className,
			Map<Locale, String> descriptionMap, boolean enableCategorization,
			boolean enableComments, boolean enableFormContainer,
			boolean enableFriendlyURLCustomization, boolean enableIndexSearch,
			boolean enableObjectEntryDraft, boolean enableObjectEntryHistory,
			boolean enableObjectEntrySchedule,
			boolean enableObjectEntrySubscription,
			boolean enableObjectEntryVersioning, String friendlyURLSeparator,
			Map<Locale, String> labelMap, String name, String panelAppOrder,
			String panelCategoryKey, boolean portlet,
			Map<Locale, String> pluralLabelMap, String scope, int status,
			List<ObjectDefinitionSetting> objectDefinitionSettings,
			List<ObjectField> objectFields,
			List<WorkflowDefinitionLink> workflowDefinitionLinks,
			ServiceContext serviceContext)
		throws PortalException {

		ObjectDefinition objectDefinition =
			objectDefinitionPersistence.findByPrimaryKey(objectDefinitionId);

		if (objectDefinition.isUnmodifiableSystemObject()) {
			throw new ObjectDefinitionStatusException(
				"Object definition " + objectDefinition);
		}

		return _updateObjectDefinition(
			externalReferenceCode, objectDefinition,
			accountEntryRestrictedObjectFieldId, descriptionObjectFieldId,
			objectFolderId, titleObjectFieldId, accountEntryRestricted, active,
			className, null, descriptionMap, enableCategorization,
			enableComments, enableFormContainer, enableFriendlyURLCustomization,
			enableIndexSearch, enableObjectEntryDraft, enableObjectEntryHistory,
			enableObjectEntrySchedule, enableObjectEntrySubscription,
			enableObjectEntryVersioning, friendlyURLSeparator, labelMap, name,
			panelAppOrder, panelCategoryKey, portlet, null, null,
			pluralLabelMap, scope, status, objectDefinitionSettings,
			objectFields, workflowDefinitionLinks, serviceContext);
	}

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public ObjectDefinition updateExternalReferenceCode(
			long objectDefinitionId, String externalReferenceCode)
		throws PortalException {

		ObjectDefinition objectDefinition =
			objectDefinitionPersistence.findByPrimaryKey(objectDefinitionId);

		_validateExternalReferenceCode(
			externalReferenceCode, objectDefinition.isSystem());

		objectDefinition.setExternalReferenceCode(externalReferenceCode);

		return objectDefinitionPersistence.update(objectDefinition);
	}

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public ObjectDefinition updateObjectFolderId(
			long objectDefinitionId, long objectFolderId)
		throws PortalException {

		ObjectDefinition objectDefinition =
			objectDefinitionPersistence.findByPrimaryKey(objectDefinitionId);

		long oldObjectFolderId = objectDefinition.getObjectFolderId();

		if (objectFolderId == oldObjectFolderId) {
			return objectDefinition;
		}

		long newObjectFolderId = _getObjectFolderId(
			objectDefinition.getCompanyId(), objectFolderId);

		if (newObjectFolderId == oldObjectFolderId) {
			return objectDefinition;
		}

		objectDefinition.setObjectFolderId(newObjectFolderId);

		objectDefinition = objectDefinitionPersistence.update(objectDefinition);

		_objectFolderItemLocalService.updateObjectFolderObjectFolderItem(
			objectDefinitionId, objectDefinition.getObjectFolderId(),
			oldObjectFolderId);

		return objectDefinition;
	}

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public ObjectDefinition updateSystemObjectDefinition(
			String externalReferenceCode, long objectDefinitionId,
			long objectFolderId, long titleObjectFieldId,
			List<ObjectDefinitionSetting> objectDefinitionSettings,
			List<ObjectField> objectFields,
			List<WorkflowDefinitionLink> workflowDefinitionLinks)
		throws PortalException {

		ObjectDefinition objectDefinition =
			objectDefinitionPersistence.fetchByPrimaryKey(objectDefinitionId);

		_validateExternalReferenceCode(
			externalReferenceCode, objectDefinition.isSystem());
		_validateObjectFieldId(objectDefinition, titleObjectFieldId);
		_validateWorkflowDefinitionLinks(
			objectDefinitionSettings, objectDefinition.getScope(),
			workflowDefinitionLinks);

		long oldObjectFolderId = objectDefinition.getObjectFolderId();

		objectDefinition.setExternalReferenceCode(externalReferenceCode);
		objectDefinition.setObjectFolderId(
			_getObjectFolderId(
				objectDefinition.getCompanyId(), objectFolderId));
		objectDefinition.setTitleObjectFieldId(titleObjectFieldId);

		objectDefinition = _update(objectDefinition);

		_addOrUpdateObjectDefinitionSettings(
			objectDefinition, objectDefinitionSettings);

		_updateObjectFields(false, objectDefinition, objectFields);

		_objectFolderItemLocalService.updateObjectFolderObjectFolderItem(
			objectDefinitionId, objectDefinition.getObjectFolderId(),
			oldObjectFolderId);

		_addOrUpdateWorkflowDefinitionLinks(
			objectDefinition, workflowDefinitionLinks);

		_throwObjectDefinitionValidationException(objectDefinition);

		return objectDefinition;
	}

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public ObjectDefinition updateTitleObjectFieldId(
			long objectDefinitionId, long titleObjectFieldId)
		throws PortalException {

		ObjectDefinition objectDefinition =
			objectDefinitionPersistence.fetchByPrimaryKey(objectDefinitionId);

		_validateObjectFieldId(objectDefinition, titleObjectFieldId);

		objectDefinition.setTitleObjectFieldId(titleObjectFieldId);

		return objectDefinitionPersistence.update(objectDefinition);
	}

	@Override
	public void updateUserId(long companyId, long oldUserId, long newUserId)
		throws PortalException {

		for (ObjectDefinition objectDefinition :
				objectDefinitionPersistence.findByC_U(companyId, oldUserId)) {

			objectDefinition.setUserId(newUserId);

			objectDefinitionPersistence.update(objectDefinition);
		}
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_bundleContext = bundleContext;
	}

	@Deactivate
	@Override
	protected void deactivate() {
		super.deactivate();

		if (_serviceTrackerMap != null) {
			_serviceTrackerMap.close();
		}
	}

	@Override
	protected void runSQL(String sql) {
		if (_log.isDebugEnabled()) {
			_log.debug("SQL: " + sql);
		}

		super.runSQL(sql);
	}

	private ObjectDefinition _addObjectDefinition(
			String externalReferenceCode, long userId, long objectFolderId,
			boolean modifiable, String scope, boolean system)
		throws PortalException {

		_validateExternalReferenceCode(externalReferenceCode, system);

		ObjectDefinition objectDefinition = objectDefinitionPersistence.create(
			counterLocalService.increment());

		objectDefinition.setExternalReferenceCode(externalReferenceCode);

		User user = _userLocalService.getUser(userId);

		objectDefinition.setCompanyId(user.getCompanyId());
		objectDefinition.setUserId(user.getUserId());
		objectDefinition.setUserName(user.getFullName());
		objectDefinition.setObjectFolderId(
			_getObjectFolderId(user.getCompanyId(), objectFolderId));

		objectDefinition.setActive(false);
		objectDefinition.setLabel(externalReferenceCode);
		objectDefinition.setModifiable(modifiable);
		objectDefinition.setName(externalReferenceCode);
		objectDefinition.setPluralLabel(externalReferenceCode);
		objectDefinition.setScope(scope);
		objectDefinition.setStorageType(
			ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT);
		objectDefinition.setSystem(system);
		objectDefinition.setStatus(WorkflowConstants.STATUS_EMPTY);

		if (objectDefinition.isUnmodifiableSystemObject() || !modifiable) {
			throw new ObjectDefinitionModifiableException.MustBeModifiable();
		}

		objectDefinition = objectDefinitionPersistence.update(objectDefinition);

		_resourceLocalService.addResources(
			objectDefinition.getCompanyId(), 0, objectDefinition.getUserId(),
			ObjectDefinition.class.getName(),
			objectDefinition.getObjectDefinitionId(), false, true, true);

		_objectFolderItemLocalService.addObjectFolderItem(
			userId, objectDefinition.getObjectDefinitionId(),
			objectDefinition.getObjectFolderId(), 0, 0);

		_addSystemObjectFields(
			ObjectEntryTable.INSTANCE.getTableName(), objectDefinition,
			ObjectEntryTable.INSTANCE.objectEntryId.getName(), userId);

		return _updateTitleObjectFieldId(objectDefinition, null);
	}

	private ObjectDefinition _addObjectDefinition(
			String externalReferenceCode, long userId, long objectFolderId,
			String className, String dbTableName,
			Map<Locale, String> descriptionMap, boolean enableCategorization,
			boolean enableComments, boolean enableFormContainer,
			boolean enableFriendlyURLCustomization, boolean enableIndexSearch,
			boolean enableObjectEntryDraft, boolean enableObjectEntryHistory,
			boolean enableObjectEntrySchedule,
			boolean enableObjectEntrySubscription,
			boolean enableObjectEntryVersioning, String friendlyURLSeparator,
			Map<Locale, String> labelMap, boolean modifiable, String name,
			String panelAppOrder, String panelCategoryKey,
			String pkObjectFieldDBColumnName, String pkObjectFieldName,
			Map<Locale, String> pluralLabelMap, boolean portlet, String scope,
			String storageType, boolean system, String titleObjectFieldName,
			int version, int status,
			List<ObjectDefinitionSetting> objectDefinitionSettings,
			List<ObjectField> objectFields,
			List<WorkflowDefinitionLink> workflowDefinitionLinks,
			ServiceContext serviceContext)
		throws PortalException {

		User user = _userLocalService.getUser(userId);

		name = _getName(name, system);

		String shortName = ObjectDefinitionImpl.getShortName(name);

		dbTableName = _getDBTableName(
			dbTableName, modifiable, name, system, user.getCompanyId(),
			shortName);

		storageType = Validator.isNotNull(storageType) ? storageType :
			ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT;

		friendlyURLSeparator = _getFriendlyURLSeparator(
			friendlyURLSeparator, modifiable, name, storageType, system);

		pkObjectFieldName = _getPKObjectFieldName(
			pkObjectFieldName, modifiable, system, shortName);

		pkObjectFieldDBColumnName = _getPKObjectFieldDBColumnName(
			pkObjectFieldDBColumnName, pkObjectFieldName, modifiable, system);

		_validateExternalReferenceCode(externalReferenceCode, system);
		_validateClassName(
			0, user.getCompanyId(), className, modifiable, system);
		_validateEnableCategorization(
			enableCategorization, modifiable, storageType, system);
		_validateEnableComments(
			enableComments, modifiable, storageType, system);
		_validateEnableFormContainer(enableFormContainer, modifiable, system);
		_validateEnableFriendlyURLCustomization(
			enableFriendlyURLCustomization, friendlyURLSeparator, modifiable,
			storageType, system);
		_validateEnableObjectEntryHistory(
			enableObjectEntryHistory, modifiable, storageType, system);
		_validateEnableObjectEntrySchedule(
			enableObjectEntrySchedule, modifiable, null, system);
		_validateEnableObjectEntrySubscription(
			enableObjectEntrySubscription, modifiable, system);
		_validateEnableObjectEntryVersioning(
			enableObjectEntryVersioning, modifiable, null, system);
		_validateLabel(labelMap);
		_validateName(0, user.getCompanyId(), modifiable, name, system);
		_validatePluralLabel(pluralLabelMap);
		_validateScope(panelCategoryKey, scope, storageType);
		_validateVersion(system, version);
		_validateWorkflowDefinitionLinks(
			objectDefinitionSettings, scope, workflowDefinitionLinks);

		ObjectDefinition objectDefinition = objectDefinitionPersistence.create(
			counterLocalService.increment());

		objectDefinition.setExternalReferenceCode(externalReferenceCode);
		objectDefinition.setCompanyId(user.getCompanyId());
		objectDefinition.setUserId(user.getUserId());
		objectDefinition.setUserName(user.getFullName());
		objectDefinition.setObjectFolderId(
			_getObjectFolderId(user.getCompanyId(), objectFolderId));
		objectDefinition.setActive(
			_isUnmodifiableSystemObject(modifiable, system));
		objectDefinition.setClassName(
			_getUniqueClassName(className, modifiable, system));
		objectDefinition.setDBTableName(dbTableName);
		objectDefinition.setDescriptionMap(
			descriptionMap, LocaleUtil.getSiteDefault());
		objectDefinition.setEnableCategorization(enableCategorization);
		objectDefinition.setEnableComments(enableComments);
		objectDefinition.setEnableFormContainer(enableFormContainer);
		objectDefinition.setEnableFriendlyURLCustomization(
			enableFriendlyURLCustomization);
		objectDefinition.setEnableIndexSearch(enableIndexSearch);
		objectDefinition.setEnableObjectEntryDraft(enableObjectEntryDraft);
		objectDefinition.setEnableObjectEntryHistory(enableObjectEntryHistory);

		objectDefinition.setEnableObjectEntrySchedule(
			enableObjectEntrySchedule);
		objectDefinition.setEnableObjectEntryVersioning(
			enableObjectEntryVersioning);

		objectDefinition.setEnableObjectEntrySubscription(
			enableObjectEntrySubscription);

		objectDefinition.setFriendlyURLSeparator(friendlyURLSeparator);
		objectDefinition.setLabelMap(labelMap, LocaleUtil.getSiteDefault());
		objectDefinition.setModifiable(modifiable);
		objectDefinition.setName(name);
		objectDefinition.setPanelAppOrder(panelAppOrder);
		objectDefinition.setPanelCategoryKey(panelCategoryKey);
		objectDefinition.setPKObjectFieldDBColumnName(
			pkObjectFieldDBColumnName);
		objectDefinition.setPKObjectFieldName(pkObjectFieldName);
		objectDefinition.setPluralLabelMap(pluralLabelMap);
		objectDefinition.setPortlet(portlet);
		objectDefinition.setScope(scope);
		objectDefinition.setStorageType(
			Validator.isNotNull(storageType) ? storageType :
				ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT);
		objectDefinition.setSystem(system);
		objectDefinition.setVersion(version);
		objectDefinition.setStatus(status);
		objectDefinition.setDescriptionCurrentLanguageId(
			serviceContext.getLanguageId());
		objectDefinition.setLabelCurrentLanguageId(
			serviceContext.getLanguageId());
		objectDefinition.setPluralLabelCurrentLanguageId(
			serviceContext.getLanguageId());

		objectDefinition = _update(objectDefinition);

		_resourceLocalService.addResources(
			objectDefinition.getCompanyId(), 0, objectDefinition.getUserId(),
			ObjectDefinition.class.getName(),
			objectDefinition.getObjectDefinitionId(), false, true, true);

		if (objectDefinition.isModifiable() ||
			!objectDefinition.isUnmodifiableSystemObject()) {

			addOrUpdateObjectDefinitionPLOEntries(objectDefinition);

			dbTableName = "ObjectEntry";
		}

		_addOldClassNameObjectDefinitionSettings(className, objectDefinition);

		_addOrUpdateObjectDefinitionSettings(
			objectDefinition, objectDefinitionSettings);

		if (objectDefinition.isEnableObjectEntrySubscription()) {
			_objectActionLocalService.addOrUpdateSubscriptionObjectActions(
				objectDefinition);
		}

		_addSystemObjectFields(
			dbTableName, objectDefinition, pkObjectFieldName, userId);

		if (objectFields != null) {
			for (ObjectField objectField : objectFields) {
				if (objectDefinition.isUnmodifiableSystemObject() ||
					objectField.isSystem()) {

					_objectFieldLocalService.addOrUpdateSystemObjectField(
						objectField.getExternalReferenceCode(), userId,
						objectField.getListTypeDefinitionId(),
						objectDefinition.getObjectDefinitionId(),
						objectField.getBusinessType(),
						objectField.getDBColumnName(),
						objectDefinition.getDBTableName(),
						objectField.getDBType(),
						objectField.getDescriptionMap(),
						objectField.isIndexed(),
						objectField.isIndexedAsKeyword(),
						objectField.getIndexedLanguageId(),
						objectField.getLabelMap(), objectField.isLocalized(),
						objectField.getName(), objectField.getReadOnly(),
						objectField.getReadOnlyConditionExpression(),
						objectField.isRequired(), objectField.isState(),
						objectField.getObjectFieldSettings());
				}
				else {
					_objectFieldLocalService.addCustomObjectField(
						objectField.getExternalReferenceCode(), userId,
						objectField.getListTypeDefinitionId(),
						objectDefinition.getObjectDefinitionId(),
						objectField.getBusinessType(), objectField.getDBType(),
						objectField.getDescriptionMap(),
						objectField.isIndexed(),
						objectField.isIndexedAsKeyword(),
						objectField.getIndexedLanguageId(),
						objectField.getLabelMap(), objectField.isLocalized(),
						objectField.getName(), objectField.getReadOnly(),
						objectField.getReadOnlyConditionExpression(),
						objectField.isRequired(), objectField.isState(),
						objectField.getObjectFieldSettings());
				}

				_setValidationErrorEntryKey(
					ObjectField.class.getName(), objectField.getName());
			}
		}

		_objectFolderItemLocalService.addObjectFolderItem(
			userId, objectDefinition.getObjectDefinitionId(),
			objectDefinition.getObjectFolderId(), 0, 0);

		objectDefinition = _updateTitleObjectFieldId(
			objectDefinition, titleObjectFieldName);

		_addOrUpdateWorkflowDefinitionLinks(
			objectDefinition, workflowDefinitionLinks);

		ObjectDefinitionResourcePermissionUtil.updateResourcePermissions(
			objectDefinition.getCompanyId(),
			GroupConstants.DEFAULT_PARENT_GROUP_ID,
			ObjectDefinition.class.getName(),
			objectDefinition.getObjectDefinitionId(), serviceContext);

		if (objectDefinition.isUnmodifiableSystemObject()) {
			_createTable(
				DynamicObjectDefinitionTableFactory.createExtension(
					objectDefinition, _objectFieldLocalService));
		}

		_throwObjectDefinitionValidationException(objectDefinition);

		return objectDefinition;
	}

	private void _addOldClassNameObjectDefinitionSettings(
			String className, ObjectDefinition objectDefinition)
		throws PortalException {

		if (Validator.isNull(className) ||
			StringUtil.equals(className, objectDefinition.getClassName())) {

			return;
		}

		if (objectDefinition.isSystem()) {
			ObjectDefinition existingObjectDefinition =
				objectDefinitionPersistence.fetchByC_C(
					objectDefinition.getCompanyId(), className);

			if (existingObjectDefinition != null) {
				if (_log.isInfoEnabled()) {
					_log.info(
						StringBundler.concat(
							"Object definition ",
							objectDefinition.getExternalReferenceCode(),
							" uses class name ",
							objectDefinition.getClassName(),
							" because object definition ",
							existingObjectDefinition.getExternalReferenceCode(),
							" uses class name ", className, " in company ",
							objectDefinition.getCompanyId()));
				}

				return;
			}
		}

		ObjectDefinitionSetting objectDefinitionSetting =
			_objectDefinitionSettingPersistence.fetchByODI_N(
				objectDefinition.getObjectDefinitionId(),
				ObjectDefinitionSettingConstants.NAME_OLD_CLASS_NAME);

		if (objectDefinitionSetting != null) {
			return;
		}

		_objectDefinitionSettingLocalService.addObjectDefinitionSetting(
			objectDefinition.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			ObjectDefinitionSettingConstants.NAME_OLD_CLASS_NAME, className);

		for (long classNameId : _getClassNameIds(className)) {
			_objectDefinitionSettingLocalService.addObjectDefinitionSetting(
				objectDefinition.getUserId(),
				objectDefinition.getObjectDefinitionId(),
				ObjectDefinitionSettingConstants.NAME_OLD_CLASS_NAME_ID,
				String.valueOf(classNameId));
		}
	}

	private void _addOrUpdateObjectActions(
			long userId, long objectDefinitionId,
			List<ObjectAction> objectActions)
		throws PortalException {

		for (ObjectAction objectAction : objectActions) {
			_objectActionLocalService.addOrUpdateObjectAction(
				objectAction.getExternalReferenceCode(), 0, userId,
				objectDefinitionId, objectAction.isActive(),
				objectAction.getConditionExpression(),
				objectAction.getDescriptionMap(),
				objectAction.getErrorMessageMap(), objectAction.getLabelMap(),
				objectAction.getName(),
				objectAction.getObjectActionExecutorKey(),
				objectAction.getObjectActionTriggerKey(),
				objectAction.getParametersUnicodeProperties(),
				objectAction.isSystem());
		}
	}

	private void _addOrUpdateObjectDefinitionSettings(
			ObjectDefinition objectDefinition,
			List<ObjectDefinitionSetting> objectDefinitionSettings)
		throws PortalException {

		Map<String, String> objectDefinitionSettingsValuesMap = new HashMap<>();

		for (ObjectDefinitionSetting objectDefinitionSetting :
				objectDefinitionSettings) {

			if (objectDefinitionSetting.isReadOnly()) {
				continue;
			}

			objectDefinitionSettingsValuesMap.put(
				objectDefinitionSetting.getName(),
				objectDefinitionSetting.getValue());
		}

		if (!_hasEdgeObjectRelationship(objectDefinition)) {
			objectDefinitionSettingsValuesMap.remove(
				ObjectDefinitionSettingConstants.
					NAME_ALLOW_STANDALONE_OBJECT_ENTRY);
		}

		_validateObjectDefinitionSettings(
			objectDefinition, objectDefinitionSettingsValuesMap);

		String acceptedGroupIds = objectDefinitionSettingsValuesMap.get(
			ObjectDefinitionSettingConstants.NAME_ACCEPTED_GROUP_IDS);

		if (Validator.isNotNull(acceptedGroupIds)) {
			ActionableDynamicQuery actionableDynamicQuery =
				_objectEntryLocalService.getActionableDynamicQuery();

			actionableDynamicQuery.setAddCriteriaMethod(
				dynamicQuery -> {
					Property groupId = PropertyFactoryUtil.forName("groupId");

					dynamicQuery.add(
						RestrictionsFactoryUtil.not(
							groupId.in(
								TransformUtil.transform(
									acceptedGroupIds.split("\\s*,\\s*"),
									GetterUtil::getLong, Long.class))));

					Property objectDefinitionId = PropertyFactoryUtil.forName(
						"objectDefinitionId");

					dynamicQuery.add(
						objectDefinitionId.eq(
							objectDefinition.getObjectDefinitionId()));
				});
			actionableDynamicQuery.setPerformActionMethod(
				(ObjectEntry objectEntry) ->
					_objectEntryLocalService.deleteObjectEntry(objectEntry));

			try (SafeCloseable safeCloseable =
					ObjectEntryThreadLocal.
						setDisassociateRelatedModelsWithSafeCloseable(true)) {

				actionableDynamicQuery.performActions();
			}
		}

		for (ObjectDefinitionSetting oldObjectDefinitionSetting :
				_objectDefinitionSettingPersistence.findByObjectDefinitionId(
					objectDefinition.getObjectDefinitionId())) {

			if (oldObjectDefinitionSetting.isReadOnly()) {
				continue;
			}

			if (!objectDefinitionSettingsValuesMap.containsKey(
					oldObjectDefinitionSetting.getName())) {

				if (StringUtil.equals(
						ObjectDefinitionSettingConstants.
							NAME_ALLOW_STANDALONE_OBJECT_ENTRY,
						oldObjectDefinitionSetting.getName())) {

					continue;
				}

				_objectDefinitionSettingLocalService.
					deleteObjectDefinitionSetting(oldObjectDefinitionSetting);

				continue;
			}

			oldObjectDefinitionSetting.setValue(
				objectDefinitionSettingsValuesMap.get(
					oldObjectDefinitionSetting.getName()));

			oldObjectDefinitionSetting =
				_objectDefinitionSettingLocalService.
					updateObjectDefinitionSetting(oldObjectDefinitionSetting);

			objectDefinitionSettingsValuesMap.remove(
				oldObjectDefinitionSetting.getName());
		}

		for (Map.Entry<String, String> entry :
				objectDefinitionSettingsValuesMap.entrySet()) {

			_objectDefinitionSettingLocalService.addObjectDefinitionSetting(
				objectDefinition.getUserId(),
				objectDefinition.getObjectDefinitionId(), entry.getKey(),
				entry.getValue());
		}

		objectDefinition.setObjectDefinitionSettings(
			_objectDefinitionSettingPersistence.findByObjectDefinitionId(
				objectDefinition.getObjectDefinitionId()));
	}

	private void _addOrUpdateWorkflowDefinitionLinks(
			ObjectDefinition objectDefinition,
			List<WorkflowDefinitionLink> workflowDefinitionLinks)
		throws PortalException {

		if (workflowDefinitionLinks == null) {
			return;
		}

		Set<Long> oldWorkflowDefinitionLinkIds = new HashSet<>(
			TransformUtil.transform(
				_workflowDefinitionLinkLocalService.getWorkflowDefinitionLinks(
					objectDefinition.getCompanyId(),
					objectDefinition.getClassName()),
				WorkflowDefinitionLinkModel::getWorkflowDefinitionLinkId));

		ServiceContext serviceContext = new ServiceContext();

		serviceContext.setCompanyId(objectDefinition.getCompanyId());

		for (WorkflowDefinitionLink workflowDefinitionLink :
				workflowDefinitionLinks) {

			String workflowDefinitionName =
				workflowDefinitionLink.getWorkflowDefinitionName();

			KaleoDefinition kaleoDefinition =
				_kaleoDefinitionLocalService.fetchKaleoDefinition(
					workflowDefinitionName, serviceContext);

			if (kaleoDefinition == null) {
				kaleoDefinition =
					_kaleoDefinitionLocalService.addKaleoDefinition(
						workflowDefinitionName, workflowDefinitionName,
						workflowDefinitionName, null, null,
						WorkflowDefinitionConstants.SCOPE_ALL, false, 1,
						serviceContext);
			}

			WorkflowDefinitionLink existingWorkflowDefinitionLink =
				_workflowDefinitionLinkLocalService.fetchWorkflowDefinitionLink(
					objectDefinition.getCompanyId(),
					workflowDefinitionLink.getGroupId(),
					objectDefinition.getClassName(), 0, 0, true);

			if (existingWorkflowDefinitionLink == null) {
				_workflowDefinitionLinkLocalService.addWorkflowDefinitionLink(
					null, workflowDefinitionLink.getUserId(),
					objectDefinition.getCompanyId(),
					workflowDefinitionLink.getGroupId(),
					objectDefinition.getClassName(), 0, 0,
					kaleoDefinition.getName(), kaleoDefinition.getVersion());

				continue;
			}

			if (!Objects.equals(
					existingWorkflowDefinitionLink.getWorkflowDefinitionName(),
					workflowDefinitionLink.getWorkflowDefinitionName())) {

				existingWorkflowDefinitionLink.setWorkflowDefinitionName(
					kaleoDefinition.getName());
				existingWorkflowDefinitionLink.setWorkflowDefinitionVersion(
					kaleoDefinition.getVersion());

				existingWorkflowDefinitionLink =
					_workflowDefinitionLinkLocalService.
						updateWorkflowDefinitionLink(
							existingWorkflowDefinitionLink);
			}

			oldWorkflowDefinitionLinkIds.remove(
				existingWorkflowDefinitionLink.getWorkflowDefinitionLinkId());
		}

		for (Long oldWorkflowDefinitionLinkId : oldWorkflowDefinitionLinkIds) {
			_workflowDefinitionLinkLocalService.deleteWorkflowDefinitionLink(
				oldWorkflowDefinitionLinkId);
		}
	}

	private ObjectField _addSystemObjectField(ObjectField objectField)
		throws PortalException {

		return _objectFieldLocalService.addSystemObjectField(
			objectField.getExternalReferenceCode(), objectField.getUserId(),
			objectField.getListTypeDefinitionId(),
			objectField.getObjectDefinitionId(), objectField.getBusinessType(),
			objectField.getDBColumnName(), objectField.getDBTableName(),
			objectField.getDBType(), objectField.getDescriptionMap(),
			objectField.isIndexed(), objectField.isIndexedAsKeyword(),
			objectField.getIndexedLanguageId(), objectField.getLabelMap(),
			objectField.isLocalized(), objectField.getName(),
			objectField.getReadOnly(),
			objectField.getReadOnlyConditionExpression(),
			objectField.isRequired(), objectField.isState(),
			objectField.getObjectFieldSettings());
	}

	private void _addSystemObjectFields(
			String dbTableName, ObjectDefinition objectDefinition,
			String pkObjectFieldName, long userId)
		throws PortalException {

		_addSystemObjectField(
			new TextObjectFieldBuilder(
			).dbColumnName(
				ObjectEntryTable.INSTANCE.userName.getName()
			).dbTableName(
				dbTableName
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(
					_language.get(LocaleUtil.getDefault(), "author"))
			).name(
				"creator"
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).userId(
				userId
			).build());

		_addSystemObjectField(
			new DateObjectFieldBuilder(
			).dbColumnName(
				ObjectEntryTable.INSTANCE.createDate.getName()
			).dbTableName(
				dbTableName
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(
					_language.get(LocaleUtil.getDefault(), "create-date"))
			).name(
				"createDate"
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).userId(
				userId
			).build());

		_addSystemObjectField(
			new TextObjectFieldBuilder(
			).dbColumnName(
				ObjectEntryTable.INSTANCE.externalReferenceCode.getName()
			).dbTableName(
				dbTableName
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(
					_language.get(
						LocaleUtil.getDefault(), "external-reference-code"))
			).name(
				"externalReferenceCode"
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).userId(
				userId
			).build());

		String dbColumnName = ObjectEntryTable.INSTANCE.objectEntryId.getName();

		if (objectDefinition.isUnmodifiableSystemObject()) {
			dbColumnName = pkObjectFieldName;
		}
		else {
			_addSystemObjectField(
				new DateTimeObjectFieldBuilder(
				).dbColumnName(
					ObjectEntryTable.INSTANCE.displayDate.getName()
				).dbTableName(
					dbTableName
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						_language.get(LocaleUtil.getDefault(), "display-date"))
				).name(
					"displayDate"
				).objectDefinitionId(
					objectDefinition.getObjectDefinitionId()
				).objectFieldSettings(
					Collections.singletonList(
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.NAME_TIME_STORAGE
						).value(
							ObjectFieldSettingConstants.VALUE_CONVERT_TO_UTC
						).build())
				).userId(
					userId
				).build());
			_addSystemObjectField(
				new DateTimeObjectFieldBuilder(
				).dbColumnName(
					ObjectEntryTable.INSTANCE.expirationDate.getName()
				).dbTableName(
					dbTableName
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						_language.get(
							LocaleUtil.getDefault(), "expiration-date"))
				).name(
					"expirationDate"
				).objectDefinitionId(
					objectDefinition.getObjectDefinitionId()
				).objectFieldSettings(
					Collections.singletonList(
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.NAME_TIME_STORAGE
						).value(
							ObjectFieldSettingConstants.VALUE_CONVERT_TO_UTC
						).build())
				).userId(
					userId
				).build());
			_addSystemObjectField(
				new DateTimeObjectFieldBuilder(
				).dbColumnName(
					ObjectEntryTable.INSTANCE.reviewDate.getName()
				).dbTableName(
					dbTableName
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						_language.get(LocaleUtil.getDefault(), "review-date"))
				).name(
					"reviewDate"
				).objectDefinitionId(
					objectDefinition.getObjectDefinitionId()
				).objectFieldSettings(
					Collections.singletonList(
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.NAME_TIME_STORAGE
						).value(
							ObjectFieldSettingConstants.VALUE_CONVERT_TO_UTC
						).build())
				).userId(
					userId
				).build());
		}

		_addSystemObjectField(
			new LongIntegerObjectFieldBuilder(
			).dbColumnName(
				dbColumnName
			).dbTableName(
				dbTableName
			).indexed(
				true
			).indexedAsKeyword(
				true
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(
					_language.get(LocaleUtil.getDefault(), "id"))
			).name(
				"id"
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).userId(
				userId
			).build());
		_addSystemObjectField(
			new DateObjectFieldBuilder(
			).dbColumnName(
				ObjectEntryTable.INSTANCE.modifiedDate.getName()
			).dbTableName(
				dbTableName
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(
					_language.get(LocaleUtil.getDefault(), "modified-date"))
			).name(
				"modifiedDate"
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).userId(
				userId
			).build());
		_addSystemObjectField(
			new ObjectFieldBuilder(
			).businessType(
				ObjectFieldConstants.BUSINESS_TYPE_TEXT
			).dbColumnName(
				ObjectEntryTable.INSTANCE.status.getName()
			).dbTableName(
				dbTableName
			).dbType(
				ObjectFieldConstants.DB_TYPE_INTEGER
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(
					_language.get(LocaleUtil.getDefault(), "status"))
			).name(
				"status"
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).userId(
				userId
			).build());
	}

	private void _createLocalizationTable(
		DynamicObjectDefinitionLocalizationTable
			dynamicObjectDefinitionLocalizedTable) {

		if (dynamicObjectDefinitionLocalizedTable == null) {
			return;
		}

		runSQL(dynamicObjectDefinitionLocalizedTable.getCreateTableSQL());
	}

	private void _createTable(
			DynamicObjectDefinitionTable dynamicObjectDefinitionTable)
		throws PortalException {

		runSQL(dynamicObjectDefinitionTable.getCreateTableSQL());

		for (ObjectField objectField :
				dynamicObjectDefinitionTable.getObjectFields()) {

			if (!StringUtil.equals(
					objectField.getBusinessType(),
					ObjectFieldConstants.BUSINESS_TYPE_RELATIONSHIP)) {

				continue;
			}

			ObjectDBManagerUtil.createIndexMetadata(
				_currentConnection.getConnection(
					objectDefinitionPersistence.getDataSource()),
				dynamicObjectDefinitionTable.getTableName(), false,
				objectField.getDBColumnName());
		}
	}

	private void _deleteCompositeKeyObjectValidationRule(long objectFieldId)
		throws PortalException {

		ObjectValidationRuleSetting objectValidationRuleSetting =
			_objectValidationRuleSettingPersistence.fetchByN_V(
				ObjectValidationRuleSettingConstants.
					NAME_COMPOSITE_KEY_OBJECT_FIELD_ID,
				String.valueOf(objectFieldId));

		if (objectValidationRuleSetting != null) {
			_objectValidationRuleLocalService.deleteObjectValidationRule(
				objectValidationRuleSetting.getObjectValidationRuleId());
		}
	}

	private void _deleteFromTable(String dbTableName) throws PortalException {
		Session session = objectDefinitionPersistence.openSession();

		try {
			session.apply(
				connection -> {
					try (PreparedStatement preparedStatement =
							connection.prepareStatement(
								"delete from " + dbTableName)) {

						preparedStatement.executeUpdate();
					}
				});
		}
		finally {
			objectDefinitionPersistence.closeSession(session);
		}

		FinderCacheUtil.clearDSLQueryCache(dbTableName);
	}

	private void _deleteObjectDefinitionPLOEntries(
		ObjectDefinition objectDefinition) {

		_ploEntryLocalService.deletePLOEntries(
			objectDefinition.getCompanyId(),
			"model.resource." + objectDefinition.getResourceName());
		_ploEntryLocalService.deletePLOEntries(
			objectDefinition.getCompanyId(),
			"model.resource." + objectDefinition.getClassName());
	}

	private void _deploy(
		ObjectDefinitionDeployer objectDefinitionDeployer,
		Map<String, List<ServiceRegistration<?>>> serviceRegistrationsMap,
		ObjectDefinition objectDefinition) {

		try (SafeCloseable safeCloseable = CompanyThreadLocal.lock(
				objectDefinition.getCompanyId())) {

			serviceRegistrationsMap.computeIfAbsent(
				DBPartitionUtil.getPartitionKey(
					objectDefinition.getObjectDefinitionId()),
				objectDefinitionId -> objectDefinitionDeployer.deploy(
					objectDefinition));
		}
	}

	private void _dropTable(String dbTableName) {
		runSQL("DROP_TABLE_IF_EXISTS(" + dbTableName + ")");
	}

	private Set<Long> _getClassNameIds(String className) {
		Set<Long> classNameIds = new HashSet<>();

		_companyLocalService.forEachCompanyId(
			companyId -> {
				ObjectDefinition objectDefinition =
					objectDefinitionPersistence.fetchByC_C(
						companyId, className);

				if ((objectDefinition != null) &&
					objectDefinition.isApproved()) {

					classNameIds.add(
						_classNameLocalService.getClassNameId(
							objectDefinition.getClassName()));
				}
			});

		return classNameIds;
	}

	private String _getDBTableName(
		String dbTableName, boolean modifiable, String name, boolean system,
		Long companyId, String shortName) {

		if (Validator.isNotNull(dbTableName)) {
			return dbTableName;
		}

		if (_isUnmodifiableSystemObject(modifiable, system)) {
			return name;
		}

		// See DBInspector.java#isObjectTable

		String prefix = "O_";

		if (modifiable && system) {
			prefix =
				ObjectDefinitionConstants.
					EXTERNAL_REFERENCE_CODE_PREFIX_SYSTEM_OBJECT_DEFINITION;
		}

		return StringBundler.concat(
			prefix, companyId, StringPool.UNDERLINE, shortName);
	}

	private Map<Locale, String> _getDescriptionMap(
		Map<Locale, String> descriptionMap) {

		if (MapUtil.isEmpty(descriptionMap)) {
			return null;
		}

		return descriptionMap;
	}

	private String _getFriendlyURLSeparator(
		String friendlyURLSeparator, boolean modifiable, String name,
		String storageType, boolean system) {

		if (_isUnmodifiableSystemObject(modifiable, system) ||
			!StringUtil.equals(
				storageType, ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT)) {

			return null;
		}

		if (Validator.isNull(friendlyURLSeparator)) {
			return _friendlyURLNormalizer.normalizeWithPeriodsAndSlashes(name);
		}

		return _friendlyURLNormalizer.normalizeWithPeriodsAndSlashes(
			friendlyURLSeparator);
	}

	private String _getName(String name, boolean system) {
		name = StringUtil.trim(name);

		if (!system) {
			name = "C_" + name;
		}

		return name;
	}

	private int _getObjectDefinitionsCountByClassName(String className) {
		long currentCompanyId = CompanyThreadLocal.getCompanyId();

		AtomicInteger atomicInteger = new AtomicInteger(
			objectDefinitionPersistence.countByClassName(className));

		_companyLocalService.forEachCompanyId(
			companyId -> {
				if (companyId == currentCompanyId) {
					return;
				}

				atomicInteger.addAndGet(
					objectDefinitionPersistence.countByClassName(className));
			});

		return atomicInteger.get();
	}

	private long _getObjectFolderId(long companyId, long objectFolderId)
		throws PortalException {

		if (objectFolderId == 0) {
			ObjectFolder objectFolder =
				_objectFolderLocalService.getDefaultObjectFolder(companyId);

			return objectFolder.getObjectFolderId();
		}

		_objectFolderPersistence.findByPrimaryKey(objectFolderId);

		return objectFolderId;
	}

	private String _getPKObjectFieldDBColumnName(
		String pkObjectFieldDBColumnName, String pkObjectFieldName,
		boolean modifiable, boolean system) {

		if (Validator.isNotNull(pkObjectFieldDBColumnName)) {
			return pkObjectFieldDBColumnName;
		}

		if (_isUnmodifiableSystemObject(modifiable, system)) {
			return pkObjectFieldName;
		}

		return pkObjectFieldName + StringPool.UNDERLINE;
	}

	private String _getPKObjectFieldName(
		String pkObjectFieldName, boolean modifiable, boolean system,
		String shortName) {

		if (Validator.isNotNull(pkObjectFieldName)) {
			return pkObjectFieldName;
		}

		pkObjectFieldName = TextFormatter.format(
			shortName + "Id", TextFormatter.I);

		if (_isUnmodifiableSystemObject(modifiable, system)) {
			return pkObjectFieldName;
		}

		if (modifiable && system) {
			String prefix =
				ObjectDefinitionConstants.
					EXTERNAL_REFERENCE_CODE_PREFIX_SYSTEM_OBJECT_DEFINITION;

			return StringUtil.toLowerCase(prefix) + pkObjectFieldName;
		}

		return "c_" + pkObjectFieldName;
	}

	private String _getUniqueClassName(
		String className, boolean modifiable, boolean system) {

		if (_isUnmodifiableSystemObject(modifiable, system) ||
			(Validator.isNotNull(className) &&
			 _isClassNameAvailable(className))) {

			return className;
		}

		while (true) {
			String randomClassName = StringBundler.concat(
				ObjectDefinitionConstants.
					CLASS_NAME_PREFIX_CUSTOM_OBJECT_DEFINITION,
				StringUtil.toUpperCase(StringUtil.randomId(1)),
				RandomUtil.nextInt(10),
				StringUtil.toUpperCase(StringUtil.randomId(1)),
				RandomUtil.nextInt(10));

			if (_isClassNameAvailable(randomClassName)) {
				return randomClassName;
			}
		}
	}

	private <E extends Exception> void _handleException(
			E exception, String propertyName, Object propertyValue)
		throws E {

		if (!ObjectDefinitionValidationThreadLocal.isAccumulateError()) {
			throw exception;
		}

		ObjectDefinitionValidationThreadLocal.addValidationError(
			ObjectDefinition.class.getName(), exception, propertyName,
			propertyValue);
	}

	private boolean _hasEdgeObjectRelationship(
		ObjectDefinition objectDefinition) {

		int count = _objectRelationshipPersistence.countByODI2_E(
			objectDefinition.getObjectDefinitionId(), true);

		if (count > 0) {
			return true;
		}

		return false;
	}

	private boolean _hasObjectField(
		List<ObjectField> newObjectFields, ObjectField oldObjectField) {

		for (ObjectField newObjectField : newObjectFields) {
			if (Objects.equals(
					newObjectField.getName(), oldObjectField.getName())) {

				return true;
			}
		}

		return false;
	}

	private void _invalidatePortalCache(ObjectDefinition objectDefinition) {
		List<LayoutClassedModelUsage> layoutClassedModelUsages =
			_layoutClassedModelUsageLocalService.getLayoutClassedModelUsages(
				objectDefinition.getCompanyId(),
				_classNameLocalService.getClassNameId(
					objectDefinition.getClassName()),
				_portal.getClassNameId(FragmentEntryLink.class));

		for (LayoutClassedModelUsage layoutClassedModelUsage :
				layoutClassedModelUsages) {

			_fragmentEntryLinkCache.removeFragmentEntryLinkCache(
				GetterUtil.getLong(layoutClassedModelUsage.getContainerKey()));
		}
	}

	private boolean _isClassNameAvailable(String className) {
		if (_getObjectDefinitionsCountByClassName(className) != 0) {
			return false;
		}

		Portlet portlet = _portletLocalService.getPortletById(
			ObjectDefinitionUtil.getPortletId(className));

		if (portlet == null) {
			return true;
		}

		return false;
	}

	private boolean _isUnmodifiableSystemObject(
		boolean modifiable, boolean system) {

		if (!modifiable && system) {
			return true;
		}

		return false;
	}

	private ObjectDefinition _publishObjectDefinition(
			long userId, ObjectDefinition objectDefinition)
		throws PortalException {

		if (objectDefinition.isApproved()) {
			_handleException(
				new ObjectDefinitionStatusException(
					"The object definition is already published",
					"the-object-definition-is-already-published"),
				"status", objectDefinition.getStatus());
		}

		List<ObjectField> objectFields =
			_objectFieldPersistence.findByObjectDefinitionId(
				objectDefinition.getObjectDefinitionId());

		if (!ListUtil.exists(
				objectFields, objectField -> !objectField.isMetadata())) {

			_handleException(
				new ObjectDefinitionStatusException(
					"At least one object field must be added when publishing " +
						"the object definition",
					"at-least-one-object-field-must-be-added"),
				null, null);
		}

		_validateFriendlyURLSeparator(objectDefinition);

		objectDefinition.setActive(true);
		objectDefinition.setStatus(WorkflowConstants.STATUS_APPROVED);

		objectDefinition = objectDefinitionPersistence.update(objectDefinition);

		ObjectDefinitionTreeUtil.updateNodeObjectDefinition(
			objectDefinition, objectDefinitionLocalService,
			objectDefinitionPersistence, _objectDefinitionSettingLocalService,
			_objectRelationshipLocalService, _objectRelationshipPersistence);

		for (ObjectField objectField : objectFields) {
			if (objectField.compareBusinessType(
					ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT)) {

				_objectFieldLocalService.addOrUpdateObjectFieldPLOEntries(
					objectField);
			}

			if (objectField.isSystem() ||
				Objects.equals(
					objectField.getDBTableName(),
					objectDefinition.getDBTableName())) {

				continue;
			}

			objectField.setDBTableName(objectDefinition.getDBTableName());

			_objectFieldPersistence.update(objectField);
		}

		_createLocalizationTable(
			DynamicObjectDefinitionLocalizationTableFactory.create(
				objectDefinition, _objectFieldLocalService));
		_createTable(
			DynamicObjectDefinitionTableFactory.create(
				objectDefinition, _objectFieldLocalService));
		_createTable(
			DynamicObjectDefinitionTableFactory.createExtension(
				objectDefinition, _objectFieldLocalService));

		for (ObjectRelationship objectRelationship :
				_objectRelationshipLocalService.getObjectRelationships(
					objectDefinition.getObjectDefinitionId(),
					ObjectRelationshipConstants.TYPE_MANY_TO_MANY)) {

			_objectRelationshipLocalService.
				createManyToManyObjectRelationshipTable(
					userId, objectRelationship);
		}

		deployObjectDefinition(objectDefinition);

		if (!objectDefinition.isRootNode()) {
			for (long rootObjectDefinitionId :
					objectDefinition.getRootObjectDefinitionIds()) {

				deployObjectDefinition(
					objectDefinitionPersistence.fetchByPrimaryKey(
						rootObjectDefinitionId));
			}
		}

		_registerTransactionCallbackForCluster(
			_deployObjectDefinitionMethodKey, objectDefinition);

		return objectDefinition;
	}

	private void _registerTransactionCallbackForCluster(
		MethodKey methodKey, ObjectDefinition objectDefinition) {

		if (ClusterExecutorUtil.isEnabled()) {
			TransactionCallbackUtil.registerCommitCallback(
				() -> {
					ClusterRequest clusterRequest =
						ClusterRequest.createMulticastRequest(
							new MethodHandler(methodKey, objectDefinition),
							true);

					clusterRequest.setFireAndForget(true);

					ClusterExecutorUtil.execute(clusterRequest);

					return null;
				});
		}
	}

	private void _setValidationErrorEntryKey(
		String entryClassName, String entryKey) {

		List<ValidationError> validationErrors =
			ObjectDefinitionValidationThreadLocal.getValidationErrors();

		if (ListUtil.isEmpty(validationErrors)) {
			return;
		}

		for (ValidationError validationError : validationErrors) {
			if (!entryClassName.equals(validationError.getEntryClassName()) ||
				Validator.isNotNull(validationError.getEntryKey())) {

				continue;
			}

			validationError.setEntryKey(entryKey);
		}
	}

	private void _throwObjectDefinitionValidationException(
			ObjectDefinition objectDefinition)
		throws ObjectDefinitionValidationException {

		List<ValidationError> validationErrors =
			ObjectDefinitionValidationThreadLocal.getValidationErrors();

		if (ListUtil.isEmpty(validationErrors)) {
			return;
		}

		_setValidationErrorEntryKey(
			ObjectDefinition.class.getName(), objectDefinition.getShortName());

		throw new ObjectDefinitionValidationException() {
			{
				setValidationErrors(validationErrors);
			}
		};
	}

	private void _undeploy(
		ObjectDefinitionDeployer objectDefinitionDeployer,
		Map<String, List<ServiceRegistration<?>>> serviceRegistrationsMap,
		ObjectDefinition objectDefinition) {

		objectDefinitionDeployer.undeploy(objectDefinition);

		_unregister(objectDefinition, serviceRegistrationsMap);
	}

	private void _undeployObjectDefinition(
		ObjectDefinition objectDefinition, boolean approved) {

		String dbTableName = objectDefinition.getDBTableName();

		if (Validator.isNotNull(dbTableName)) {
			_dropTable(dbTableName);
			_dropTable(objectDefinition.getExtensionDBTableName());
			_dropTable(objectDefinition.getLocalizationDBTableName());
		}

		if (!approved) {
			Portlet portlet = _portletLocalService.getPortletById(
				objectDefinition.getPortletId());

			if (portlet == null) {
				return;
			}
		}

		undeployObjectDefinition(objectDefinition);

		_registerTransactionCallbackForCluster(
			_undeployObjectDefinitionMethodKey, objectDefinition);
	}

	private void _unregister(
		ObjectDefinition objectDefinition,
		Map<String, List<ServiceRegistration<?>>> serviceRegistrationsMap) {

		List<ServiceRegistration<?>> serviceRegistrations =
			serviceRegistrationsMap.remove(
				DBPartitionUtil.getPartitionKey(
					objectDefinition.getObjectDefinitionId()));

		if (serviceRegistrations == null) {
			return;
		}

		for (ServiceRegistration<?> serviceRegistration :
				serviceRegistrations) {

			serviceRegistration.unregister();
		}
	}

	private ObjectDefinition _update(ObjectDefinition objectDefinition) {
		try {
			return objectDefinitionPersistence.update(objectDefinition);
		}
		catch (DuplicateObjectDefinitionExternalReferenceCodeException
					duplicateObjectDefinitionExternalReferenceCodeException) {

			_handleException(
				duplicateObjectDefinitionExternalReferenceCodeException,
				"externalReferenceCode",
				objectDefinition.getExternalReferenceCode());

			objectDefinition.setExternalReferenceCode(null);

			return objectDefinitionPersistence.update(objectDefinition);
		}
	}

	private ObjectDefinition _updateObjectDefinition(
			String externalReferenceCode, ObjectDefinition objectDefinition,
			long accountEntryRestrictedObjectFieldId,
			long descriptionObjectFieldId, long objectFolderId,
			long titleObjectFieldId, boolean accountEntryRestricted,
			boolean active, String className, String dbTableName,
			Map<Locale, String> descriptionMap, boolean enableCategorization,
			boolean enableComments, boolean enableFormContainer,
			boolean enableFriendlyURLCustomization, boolean enableIndexSearch,
			boolean enableObjectEntryDraft, boolean enableObjectEntryHistory,
			boolean enableObjectEntrySchedule,
			boolean enableObjectEntrySubscription,
			boolean enableObjectEntryVersioning, String friendlyURLSeparator,
			Map<Locale, String> labelMap, String name, String panelAppOrder,
			String panelCategoryKey, boolean portlet,
			String pkObjectFieldDBColumnName, String pkObjectFieldName,
			Map<Locale, String> pluralLabelMap, String scope, int status,
			List<ObjectDefinitionSetting> objectDefinitionSettings,
			List<ObjectField> objectFields,
			List<WorkflowDefinitionLink> workflowDefinitionLinks,
			ServiceContext serviceContext)
		throws PortalException {

		if (!objectDefinition.isApproved()) {
			name = _getName(name, objectDefinition.isSystem());
		}
		else {
			name = objectDefinition.getName();
		}

		friendlyURLSeparator = _getFriendlyURLSeparator(
			friendlyURLSeparator, objectDefinition.isModifiable(), name,
			objectDefinition.getStorageType(), objectDefinition.isSystem());

		long oldObjectFolderId = objectDefinition.getObjectFolderId();
		boolean oldActive = objectDefinition.isActive();
		String oldClassName = objectDefinition.getClassName();
		boolean oldEnableObjectEntrySubscription =
			objectDefinition.isEnableObjectEntrySubscription();

		boolean addSystemObjectFields = false;

		if (LazyReferencingThreadLocal.isEnabled() &&
			(objectDefinition.getStatus() == WorkflowConstants.STATUS_EMPTY)) {

			addSystemObjectFields = true;
		}

		_validateExternalReferenceCode(
			externalReferenceCode, objectDefinition.isSystem());
		_validateAccountEntryRestrictedObjectFieldId(
			accountEntryRestrictedObjectFieldId, accountEntryRestricted,
			objectDefinition);
		_validateObjectFieldId(objectDefinition, descriptionObjectFieldId);
		_validateObjectFieldId(objectDefinition, titleObjectFieldId);
		_validateActive(active, status);

		if (Validator.isNull(oldClassName)) {
			_validateClassName(
				objectDefinition.getObjectDefinitionId(),
				objectDefinition.getCompanyId(), className,
				objectDefinition.isModifiable(), objectDefinition.isSystem());
		}

		_validateEnableCategorization(
			enableCategorization, objectDefinition.isModifiable(),
			objectDefinition.getStorageType(), objectDefinition.isSystem());
		_validateEnableComments(
			enableComments, objectDefinition.isModifiable(),
			objectDefinition.getStorageType(), objectDefinition.isSystem());
		_validateEnableFormContainer(
			enableFormContainer, objectDefinition.isModifiable(),
			objectDefinition.isSystem());
		_validateEnableFriendlyURLCustomization(
			enableFriendlyURLCustomization, friendlyURLSeparator,
			objectDefinition.isModifiable(), objectDefinition.getStorageType(),
			objectDefinition.isSystem());
		_validateEnableObjectEntryHistory(
			objectDefinition.isEnableObjectEntryHistory() !=
				enableObjectEntryHistory,
			objectDefinition.isModifiable(), objectDefinition.getStorageType(),
			objectDefinition.isSystem());
		_validateEnableObjectEntrySchedule(
			enableObjectEntrySchedule, objectDefinition.isModifiable(),
			objectDefinition, objectDefinition.isSystem());
		_validateEnableObjectEntrySubscription(
			enableObjectEntrySubscription, objectDefinition.isModifiable(),
			objectDefinition.isSystem());
		_validateEnableObjectEntryVersioning(
			enableObjectEntryVersioning, objectDefinition.isModifiable(),
			objectDefinition, objectDefinition.isSystem());
		_validateLabel(labelMap);
		_validatePluralLabel(pluralLabelMap);
		_validateScope(
			panelCategoryKey, scope, objectDefinition.getStorageType());
		_validateWorkflowDefinitionLinks(
			objectDefinitionSettings, scope, workflowDefinitionLinks);

		if (objectDefinition.getAccountEntryRestrictedObjectFieldId() != 0) {
			_objectFieldLocalService.updateRequired(
				objectDefinition.getAccountEntryRestrictedObjectFieldId(),
				false);
		}

		if (accountEntryRestricted &&
			(accountEntryRestrictedObjectFieldId > 0)) {

			_objectFieldLocalService.updateRequired(
				accountEntryRestrictedObjectFieldId, true);
		}

		objectDefinition.setExternalReferenceCode(externalReferenceCode);
		objectDefinition.setAccountEntryRestrictedObjectFieldId(
			accountEntryRestrictedObjectFieldId);
		objectDefinition.setDescriptionObjectFieldId(descriptionObjectFieldId);
		objectDefinition.setObjectFolderId(
			_getObjectFolderId(
				objectDefinition.getCompanyId(), objectFolderId));
		objectDefinition.setTitleObjectFieldId(titleObjectFieldId);
		objectDefinition.setAccountEntryRestricted(accountEntryRestricted);
		objectDefinition.setActive(active);

		if (Validator.isNull(oldClassName)) {
			objectDefinition.setClassName(
				_getUniqueClassName(
					className, objectDefinition.isModifiable(),
					objectDefinition.isSystem()));
		}

		objectDefinition.setDescriptionMap(
			_getDescriptionMap(descriptionMap),
			objectDefinition.getDefaultLocale());
		objectDefinition.setEnableCategorization(enableCategorization);
		objectDefinition.setEnableComments(enableComments);
		objectDefinition.setEnableFormContainer(enableFormContainer);
		objectDefinition.setEnableFriendlyURLCustomization(
			enableFriendlyURLCustomization);
		objectDefinition.setEnableObjectEntryDraft(enableObjectEntryDraft);
		objectDefinition.setEnableObjectEntryHistory(enableObjectEntryHistory);

		objectDefinition.setEnableObjectEntrySchedule(
			enableObjectEntrySchedule);
		objectDefinition.setEnableObjectEntryVersioning(
			enableObjectEntryVersioning);

		objectDefinition.setEnableObjectEntrySubscription(
			enableObjectEntrySubscription);

		objectDefinition.setFriendlyURLSeparator(friendlyURLSeparator);
		objectDefinition.setLabelMap(
			labelMap, objectDefinition.getDefaultLocale());
		objectDefinition.setPanelAppOrder(panelAppOrder);
		objectDefinition.setPanelCategoryKey(panelCategoryKey);
		objectDefinition.setPluralLabelMap(pluralLabelMap);
		objectDefinition.setPortlet(portlet);
		objectDefinition.setDescriptionCurrentLanguageId(
			serviceContext.getLanguageId());
		objectDefinition.setLabelCurrentLanguageId(
			serviceContext.getLanguageId());
		objectDefinition.setPluralLabelCurrentLanguageId(
			serviceContext.getLanguageId());

		_addOldClassNameObjectDefinitionSettings(className, objectDefinition);

		_addOrUpdateObjectDefinitionSettings(
			objectDefinition, objectDefinitionSettings);

		if (!objectDefinition.isUnmodifiableSystemObject()) {
			addOrUpdateObjectDefinitionPLOEntries(objectDefinition);
		}

		if (objectDefinition.isEnableObjectEntrySubscription() !=
				oldEnableObjectEntrySubscription) {

			_objectActionLocalService.addOrUpdateSubscriptionObjectActions(
				objectDefinition);
		}

		_addOrUpdateWorkflowDefinitionLinks(
			objectDefinition, workflowDefinitionLinks);

		ObjectDefinitionResourcePermissionUtil.updateResourcePermissions(
			objectDefinition.getCompanyId(),
			GroupConstants.DEFAULT_PARENT_GROUP_ID,
			ObjectDefinition.class.getName(),
			objectDefinition.getObjectDefinitionId(), serviceContext);

		if (objectDefinition.isApproved()) {
			if (!active && oldActive) {
				objectDefinitionLocalService.deployInactiveObjectDefinition(
					objectDefinition);
			}
			else if (active) {
				if (!StringUtil.equals(
						objectDefinition.getFriendlyURLSeparator(),
						friendlyURLSeparator)) {

					_validateFriendlyURLSeparator(objectDefinition);
				}

				objectDefinitionLocalService.deployObjectDefinition(
					objectDefinition);

				_registerTransactionCallbackForCluster(
					_deployObjectDefinitionMethodKey, objectDefinition);
			}

			if (active != oldActive) {
				_updateWorkflowInstances(objectDefinition);
			}

			objectDefinition = _update(objectDefinition);

			_updateObjectFields(
				addSystemObjectFields, objectDefinition, objectFields);

			_objectFolderItemLocalService.updateObjectFolderObjectFolderItem(
				objectDefinition.getObjectDefinitionId(),
				objectDefinition.getObjectFolderId(), oldObjectFolderId);

			_throwObjectDefinitionValidationException(objectDefinition);

			return objectDefinition;
		}

		String shortName = ObjectDefinitionImpl.getShortName(name);

		dbTableName = _getDBTableName(
			dbTableName, objectDefinition.isModifiable(), name,
			objectDefinition.isSystem(), objectDefinition.getCompanyId(),
			shortName);

		pkObjectFieldName = _getPKObjectFieldName(
			pkObjectFieldName, objectDefinition.isModifiable(),
			objectDefinition.isSystem(), shortName);

		pkObjectFieldDBColumnName = _getPKObjectFieldDBColumnName(
			pkObjectFieldDBColumnName, pkObjectFieldName,
			objectDefinition.isModifiable(), objectDefinition.isSystem());

		_validateName(
			objectDefinition.getObjectDefinitionId(),
			objectDefinition.getCompanyId(), objectDefinition.isModifiable(),
			name, objectDefinition.isSystem());

		objectDefinition.setDBTableName(dbTableName);
		objectDefinition.setEnableIndexSearch(enableIndexSearch);
		objectDefinition.setName(name);
		objectDefinition.setPKObjectFieldDBColumnName(
			pkObjectFieldDBColumnName);
		objectDefinition.setPKObjectFieldName(pkObjectFieldName);
		objectDefinition.setScope(scope);
		objectDefinition.setStatus(
			EmptyModelManagerUtil.solveEmptyModel(
				externalReferenceCode, objectDefinition.getModelClassName(),
				objectDefinition.getCompanyId(), 0,
				objectDefinition.getStatus(),
				() -> {
					if (status == WorkflowConstants.STATUS_DRAFT) {
						return status;
					}

					return WorkflowConstants.STATUS_EMPTY;
				}));

		objectDefinition = _update(objectDefinition);

		for (ObjectField objectField :
				_objectFieldLocalService.getObjectFields(
					objectDefinition.getObjectDefinitionId(),
					StringPool.BLANK)) {

			objectField.setDBTableName(objectDefinition.getDBTableName());

			_objectFieldLocalService.updateObjectField(objectField);
		}

		_updateObjectFields(
			addSystemObjectFields, objectDefinition, objectFields);

		_objectFolderItemLocalService.updateObjectFolderObjectFolderItem(
			objectDefinition.getObjectDefinitionId(),
			objectDefinition.getObjectFolderId(), oldObjectFolderId);

		_throwObjectDefinitionValidationException(objectDefinition);

		return objectDefinition;
	}

	private void _updateObjectFields(
			boolean addSystemObjectFields, ObjectDefinition objectDefinition,
			List<ObjectField> objectFields)
		throws PortalException {

		if (objectFields == null) {
			return;
		}

		for (ObjectField objectField : objectFields) {
			if (objectDefinition.isModifiableAndSystem() &&
				ObjectDefinitionUtil.isInvokerBundleAllowed()) {

				if (!objectField.isSystem()) {
					continue;
				}
			}
			else if (objectField.isSystem()) {
				ObjectField existingObjectField =
					_objectFieldLocalService.fetchObjectField(
						objectField.getExternalReferenceCode(),
						objectDefinition.getObjectDefinitionId());

				if (existingObjectField != null) {
					_objectFieldLocalService.updateObjectField(
						existingObjectField.getExternalReferenceCode(),
						existingObjectField.getObjectFieldId(),
						existingObjectField.getUserId(),
						existingObjectField.getListTypeDefinitionId(),
						existingObjectField.getObjectDefinitionId(),
						existingObjectField.getBusinessType(),
						existingObjectField.getDBColumnName(),
						existingObjectField.getDBTableName(),
						existingObjectField.getDBType(),
						objectField.getDescriptionMap(),
						existingObjectField.isIndexed(),
						objectField.isIndexedAsKeyword(),
						objectField.getIndexedLanguageId(),
						objectField.getLabelMap(),
						existingObjectField.isLocalized(),
						existingObjectField.getName(),
						existingObjectField.getReadOnly(),
						existingObjectField.getReadOnlyConditionExpression(),
						existingObjectField.isRequired(),
						existingObjectField.isState(),
						existingObjectField.isSystem(),
						objectField.getObjectFieldSettings());

					continue;
				}

				if (!addSystemObjectFields) {
					continue;
				}
			}

			if (objectField.compareBusinessType(
					ObjectFieldConstants.BUSINESS_TYPE_AGGREGATION)) {

				continue;
			}

			if (objectField.compareBusinessType(
					ObjectFieldConstants.BUSINESS_TYPE_RELATIONSHIP)) {

				ObjectField existingObjectField =
					_objectFieldLocalService.fetchObjectField(
						objectField.getExternalReferenceCode(),
						objectDefinition.getObjectDefinitionId());

				if (existingObjectField == null) {
					continue;
				}
			}

			_objectFieldLocalService.updateObjectField(
				objectField.getExternalReferenceCode(),
				objectField.getObjectFieldId(), objectDefinition.getUserId(),
				objectField.getListTypeDefinitionId(),
				objectDefinition.getObjectDefinitionId(),
				objectField.getBusinessType(), null, null,
				objectField.getDBType(), objectField.getDescriptionMap(),
				objectField.isIndexed(), objectField.isIndexedAsKeyword(),
				objectField.getIndexedLanguageId(), objectField.getLabelMap(),
				objectField.isLocalized(), objectField.getName(),
				objectField.getReadOnly(),
				objectField.getReadOnlyConditionExpression(),
				objectField.isRequired(), objectField.isState(),
				objectField.isSystem(), objectField.getObjectFieldSettings());

			_setValidationErrorEntryKey(
				ObjectField.class.getName(), objectField.getName());
		}
	}

	private ObjectDefinition _updateTitleObjectFieldId(
			ObjectDefinition objectDefinition, String titleObjectFieldName)
		throws PortalException {

		if (Validator.isNull(titleObjectFieldName)) {
			titleObjectFieldName = "externalReferenceCode";
		}

		ObjectField objectField = _objectFieldPersistence.findByODI_N(
			objectDefinition.getObjectDefinitionId(), titleObjectFieldName);

		_validateObjectFieldId(
			objectDefinition, objectField.getObjectFieldId());

		objectDefinition.setTitleObjectFieldId(objectField.getObjectFieldId());

		return objectDefinitionPersistence.update(objectDefinition);
	}

	private void _updateWorkflowInstances(ObjectDefinition objectDefinition)
		throws PortalException {

		ActionableDynamicQuery actionableDynamicQuery =
			_objectEntryLocalService.getActionableDynamicQuery();

		actionableDynamicQuery.setAddCriteriaMethod(
			dynamicQuery -> {
				Property objectDefinitionIdProperty =
					PropertyFactoryUtil.forName("objectDefinitionId");

				dynamicQuery.add(
					objectDefinitionIdProperty.eq(
						objectDefinition.getObjectDefinitionId()));

				Property statusProperty = PropertyFactoryUtil.forName("status");

				dynamicQuery.add(
					statusProperty.ne(WorkflowConstants.STATUS_APPROVED));
			});
		actionableDynamicQuery.setParallel(true);
		actionableDynamicQuery.setPerformActionMethod(
			(ObjectEntry objectEntry) -> {
				WorkflowInstanceLink workflowInstanceLink =
					_workflowInstanceLinkLocalService.fetchWorkflowInstanceLink(
						objectEntry.getCompanyId(),
						objectEntry.getNonzeroGroupId(),
						objectDefinition.getClassName(),
						objectEntry.getObjectEntryId());

				if (workflowInstanceLink != null) {
					_workflowInstanceManager.updateActive(
						objectDefinition.getUserId(),
						objectDefinition.getCompanyId(),
						workflowInstanceLink.getWorkflowInstanceId(),
						objectDefinition.isActive());
				}
			});

		actionableDynamicQuery.performActions();
	}

	private void _validateAccountEntryRestrictedObjectFieldId(
			long accountEntryRestrictedObjectFieldId,
			boolean accountEntryRestricted, ObjectDefinition objectDefinition)
		throws ObjectDefinitionAccountEntryRestrictedException,
			   ObjectDefinitionAccountEntryRestrictedObjectFieldIdException {

		if (accountEntryRestricted &&
			(accountEntryRestrictedObjectFieldId == 0)) {

			_handleException(
				new ObjectDefinitionAccountEntryRestrictedObjectFieldIdException(),
				"accountEntryRestrictedObjectFieldId",
				accountEntryRestrictedObjectFieldId);
		}

		if (FeatureFlagManagerUtil.isEnabled(
				objectDefinition.getCompanyId(), "LPD-108620") &&
			accountEntryRestricted &&
			(accountEntryRestrictedObjectFieldId > 0)) {

			ObjectField objectField = _objectFieldPersistence.fetchByPrimaryKey(
				accountEntryRestrictedObjectFieldId);

			if ((objectField != null) &&
				Validator.isNotNull(objectField.getRelationshipType()) &&
				!Objects.equals(
					objectField.getRelationshipType(),
					ObjectRelationshipConstants.TYPE_ONE_TO_MANY)) {

				_handleException(
					new ObjectDefinitionAccountEntryRestrictedObjectFieldIdException(),
					"accountEntryRestrictedObjectFieldId",
					accountEntryRestrictedObjectFieldId);
			}
		}

		if (objectDefinition.isApproved() &&
			objectDefinition.isAccountEntryRestricted() &&
			!accountEntryRestricted) {

			_handleException(
				new ObjectDefinitionAccountEntryRestrictedException(
					"Account entry restriction cannot be disabled when the " +
						"object definition is published"),
				"accountEntryRestricted", false);
		}
	}

	private void _validateActive(boolean active, int status)
		throws PortalException {

		if (active &&
			!Objects.equals(WorkflowConstants.STATUS_APPROVED, status)) {

			_handleException(
				new ObjectDefinitionActiveException(
					"Object definitions must be published before being " +
						"activated"),
				"active", true);
		}
	}

	private void _validateBooleanObjectDefinitionSettingsValue(
			ObjectDefinition objectDefinition,
			Map.Entry<String, String> objectDefinitionSettingsValue)
		throws PortalException {

		String value = objectDefinitionSettingsValue.getValue();

		if (!Validator.isBoolean(value)) {
			_handleException(
				new ObjectDefinitionSettingValueException.InvalidValue(
					objectDefinition.getShortName(),
					objectDefinitionSettingsValue.getKey(), value),
				"objectDefinitionSettings", null);
		}
	}

	private void _validateClassName(
			long objectDefinitionId, long companyId, String className,
			boolean modifiable, boolean system)
		throws PortalException {

		if (Validator.isNull(className) && modifiable && system) {
			_handleException(
				new ObjectDefinitionClassNameException.MustNotBeNull(),
				"className", className);
		}

		if (Validator.isNull(className) ||
			_isUnmodifiableSystemObject(modifiable, system)) {

			return;
		}

		if (!system) {
			ObjectDefinition existingObjectDefinition =
				objectDefinitionPersistence.fetchByC_C(companyId, className);

			if ((existingObjectDefinition != null) &&
				(existingObjectDefinition.getObjectDefinitionId() !=
					objectDefinitionId)) {

				_handleException(
					new ObjectDefinitionClassNameException.MustNotBeDuplicate(
						className),
					"className", className);
			}
		}

		if (!StringUtil.startsWith(
				className,
				ObjectDefinitionConstants.
					CLASS_NAME_PREFIX_CUSTOM_OBJECT_DEFINITION)) {

			_handleException(
				new ObjectDefinitionClassNameException.MustStartWithPrefix(),
				"className", className);
		}
	}

	private void _validateEnableCategorization(
			boolean enableCategorization, boolean modifiable,
			String storageType, boolean system)
		throws PortalException {

		if (enableCategorization &&
			_isUnmodifiableSystemObject(modifiable, system)) {

			_handleException(
				new ObjectDefinitionEnableCategorizationException(
					"Enable categorization is not allowed for unmodifiable " +
						"system object definitions"),
				"enableCategorization", true);
		}

		if (enableCategorization &&
			!StringUtil.equals(
				storageType, ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT)) {

			_handleException(
				new ObjectDefinitionEnableCategorizationException(
					"Enable categorization is only allowed for object " +
						"definitions with the default storage type"),
				"enableCategorization", true);
		}
	}

	private void _validateEnableComments(
			boolean enableComments, boolean modifiable, String storageType,
			boolean system)
		throws PortalException {

		if (enableComments && _isUnmodifiableSystemObject(modifiable, system)) {
			_handleException(
				new ObjectDefinitionEnableCommentsException(
					"Enable comments is not allowed for system object " +
						"definitions"),
				"enableComments", true);
		}

		if (enableComments &&
			!StringUtil.equals(
				storageType, ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT)) {

			_handleException(
				new ObjectDefinitionEnableCommentsException(
					"Enable comments is only allowed for object definitions " +
						"with the default storage type"),
				"enableComments", true);
		}
	}

	private void _validateEnableFormContainer(
			boolean enableFormContainer, boolean modifiable, boolean system)
		throws PortalException {

		if (enableFormContainer &&
			_isUnmodifiableSystemObject(modifiable, system)) {

			_handleException(
				new ObjectDefinitionEnableFormContainerException(
					"Enable form container is not allowed for unmodifiable " +
						"system object definitions"),
				"enableFormContainer", true);
		}
	}

	private void _validateEnableFriendlyURLCustomization(
			boolean enableFriendlyURLCustomization, String friendlyURLSeparator,
			boolean modifiable, String storageType, boolean system)
		throws PortalException {

		if (!enableFriendlyURLCustomization) {
			return;
		}

		if (_isUnmodifiableSystemObject(modifiable, system)) {
			_handleException(
				new ObjectDefinitionEnableFriendlyURLCustomizationException(
					"Enable friendly URL customization is not allowed for " +
						"unmodifiable system object definitions"),
				"enableFriendlyURLCustomization", true);
		}

		if (ObjectDefinitionUtil.isDefaultFriendlyURLSeparator(
				friendlyURLSeparator)) {

			_handleException(
				new ObjectDefinitionEnableFriendlyURLCustomizationException(
					"Enable friendly URL customization is not allowed when " +
						"using the default friendly URL separator"),
				"enableFriendlyURLCustomization", true);
		}

		if (!StringUtil.equals(
				storageType, ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT)) {

			_handleException(
				new ObjectDefinitionEnableFriendlyURLCustomizationException(
					"Enable friendly URL customization is only allowed for " +
						"object definitions with the default storage type"),
				"enableFriendlyURLCustomization", true);
		}
	}

	private void _validateEnableObjectEntryHistory(
			boolean enableObjectEntryHistoryChanged, boolean modifiable,
			String storageType, boolean system)
		throws PortalException {

		if (!enableObjectEntryHistoryChanged) {
			return;
		}

		if (_isUnmodifiableSystemObject(modifiable, system)) {
			_handleException(
				new ObjectDefinitionEnableObjectEntryHistoryException(
					"Enable object entry history is not allowed for " +
						"unmodifiable system object definitions"),
				"enableObjectEntryHistoryChanged", true);
		}

		if (!StringUtil.equals(
				storageType, ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT)) {

			_handleException(
				new ObjectDefinitionEnableObjectEntryHistoryException(
					"Enable object entry history is only allowed for object " +
						"definitions with the default storage type"),
				"enableObjectEntryHistoryChanged", true);
		}
	}

	private void _validateEnableObjectEntrySchedule(
			boolean enableObjectEntrySchedule, boolean modifiable,
			ObjectDefinition objectDefinition, boolean system)
		throws PortalException {

		if (enableObjectEntrySchedule &&
			_isUnmodifiableSystemObject(modifiable, system)) {

			_handleException(
				new ObjectDefinitionEnableObjectEntryScheduleException(
					"Enable object entry schedule is not allowed for " +
						"unmodifiable system object definitions"),
				"enableObjectEntrySchedule", true);
		}

		if ((objectDefinition != null) && objectDefinition.isApproved() &&
			objectDefinition.isEnableObjectEntrySchedule() &&
			!enableObjectEntrySchedule) {

			_handleException(
				new ObjectDefinitionEnableObjectEntryScheduleException(
					"Object entry schedule cannot be disabled when the " +
						"object definition is published"),
				"enableObjectEntrySchedule", false);
		}
	}

	private void _validateEnableObjectEntrySubscription(
			boolean enableObjectEntrySubscription, boolean modifiable,
			boolean system)
		throws PortalException {

		if (enableObjectEntrySubscription &&
			_isUnmodifiableSystemObject(modifiable, system)) {

			_handleException(
				new ObjectDefinitionEnableObjectEntrySubscriptionException(
					"Enable object entry subscription is not allowed for " +
						"unmodifiable system object definitions"),
				"enableObjectEntrySubscription", true);
		}
	}

	private void _validateEnableObjectEntryVersioning(
			boolean enableObjectEntryVersioning, boolean modifiable,
			ObjectDefinition objectDefinition, boolean system)
		throws PortalException {

		if (enableObjectEntryVersioning &&
			_isUnmodifiableSystemObject(modifiable, system)) {

			_handleException(
				new ObjectDefinitionEnableObjectEntryVersioningException(
					"Enable object entry versioning is not allowed for " +
						"unmodifiable system object definitions"),
				"enableObjectEntryVersioning", true);
		}

		if ((objectDefinition != null) && objectDefinition.isApproved() &&
			objectDefinition.isEnableObjectEntryVersioning() &&
			!enableObjectEntryVersioning) {

			_handleException(
				new ObjectDefinitionEnableObjectEntryVersioningException(
					"Object entry versioning cannot be disabled when the " +
						"object definition is published"),
				"enableObjectEntryVersioning", false);
		}
	}

	private void _validateExternalReferenceCode(
			String externalReferenceCode, boolean system)
		throws PortalException {

		if (Validator.isNull(externalReferenceCode)) {
			return;
		}

		char[] externalReferenceCodeCharArray =
			externalReferenceCode.toCharArray();

		if (externalReferenceCodeCharArray.length > 75) {
			_handleException(
				new ObjectDefinitionExternalReferenceCodeException.
					MustBeLessThan75Characters(),
				"externalReferenceCode", externalReferenceCode);
		}

		if (!system &&
			externalReferenceCode.startsWith(
				ObjectDefinitionConstants.
					EXTERNAL_REFERENCE_CODE_PREFIX_SYSTEM_OBJECT_DEFINITION)) {

			_handleException(
				new ObjectDefinitionExternalReferenceCodeException.
					MustNotStartWithPrefix(),
				"externalReferenceCode", externalReferenceCode);
		}
	}

	private void _validateFriendlyURLSeparator(
			ObjectDefinition objectDefinition)
		throws PortalException {

		if (Validator.isNull(objectDefinition.getFriendlyURLSeparator()) ||
			ObjectDefinitionUtil.isDefaultFriendlyURLSeparator(
				objectDefinition.getFriendlyURLSeparator())) {

			return;
		}

		List<String> friendlyURLSeparators = new ArrayList<>();

		for (FriendlyURLResolver friendlyURLResolver :
				FriendlyURLResolverRegistryUtil.
					getFriendlyURLResolversAsCollection(
						objectDefinition.getCompanyId())) {

			if (!friendlyURLResolver.isURLSeparatorConfigurable()) {
				continue;
			}

			friendlyURLSeparators.add(friendlyURLResolver.getURLSeparator());
		}

		String message = FriendlyURLSeparatorUtil.validate(
			objectDefinition.getCompanyId(),
			StringUtil.replace(
				objectDefinition.getClassName(), CharPool.POUND,
				CharPool.PERIOD),
			StringUtil.quote(
				objectDefinition.getFriendlyURLSeparator(), CharPool.SLASH),
			friendlyURLSeparators, _layoutLocalServiceHelper,
			LocaleUtil.getSiteDefault());

		if (message == null) {
			return;
		}

		_handleException(
			new ObjectDefinitionFriendlyURLSeparatorException(message),
			"friendlyURLSeparator", objectDefinition.getFriendlyURLSeparator());
	}

	private void _validateLabel(Map<Locale, String> labelMap)
		throws PortalException {

		Locale locale = LocaleUtil.getSiteDefault();

		if ((labelMap == null) || Validator.isNull(labelMap.get(locale))) {
			_handleException(
				new ObjectDefinitionLabelException(
					"Label is null for locale " + locale.getDisplayName()),
				"label", null);
		}
	}

	private void _validateName(
			long objectDefinitionId, long companyId, boolean modifiable,
			String name, boolean system)
		throws PortalException {

		if (modifiable && system &&
			!ObjectDefinitionUtil.isAllowedModifiableSystemObjectDefinitionName(
				name)) {

			_handleException(
				new ObjectDefinitionNameException.
					ForbiddenModifiableSystemObjectDefinitionName(name),
				"name", name);
		}

		if (Validator.isNull(name) || (!system && name.equals("C_"))) {
			_handleException(
				new ObjectDefinitionNameException.MustNotBeNull(), "name",
				name);
		}

		if (_isUnmodifiableSystemObject(modifiable, system) &&
			(name.startsWith("C_") || name.startsWith("c_"))) {

			_handleException(
				new ObjectDefinitionNameException.
					MustNotStartWithCAndUnderscoreForSystemObject(),
				"name", name);
		}
		else if (!system && !name.startsWith("C_")) {
			_handleException(
				new ObjectDefinitionNameException.
					MustStartWithCAndUnderscoreForCustomObject(),
				"name", name);
		}

		char[] nameCharArray = name.toCharArray();

		for (int i = 0; i < nameCharArray.length; i++) {
			if (modifiable || !system) {

				// Skip C_

				if ((i == 0) || (i == 1)) {
					continue;
				}
			}

			char c = nameCharArray[i];

			if (Validator.isChar(c) || Validator.isDigit(c)) {
				continue;
			}

			_handleException(
				new ObjectDefinitionNameException.
					MustOnlyContainLettersAndDigits(),
				"name", name);
		}

		if ((system && !Character.isUpperCase(nameCharArray[0])) ||
			(!system && !Character.isUpperCase(nameCharArray[2]))) {

			_handleException(
				new ObjectDefinitionNameException.
					MustBeginWithUpperCaseLetter(),
				"name", name);
		}

		if ((system && (nameCharArray.length > 41)) ||
			(!system && (nameCharArray.length > 43))) {

			_handleException(
				new ObjectDefinitionNameException.MustBeLessThan41Characters(),
				"name", name);
		}

		ObjectDefinition objectDefinition =
			objectDefinitionPersistence.fetchByC_N(companyId, name);

		if ((objectDefinition != null) &&
			(objectDefinition.getObjectDefinitionId() != objectDefinitionId)) {

			_handleException(
				new ObjectDefinitionNameException.MustNotBeDuplicate(name),
				"name", name);
		}
	}

	private void _validateObjectDefinitionSettings(
			ObjectDefinition objectDefinition,
			Map<String, String> objectDefinitionSettingsValuesMap)
		throws PortalException {

		if (objectDefinitionSettingsValuesMap.isEmpty()) {
			return;
		}

		Set<String> invalidObjectDefinitionSettingsNames = new HashSet<>(
			objectDefinitionSettingsValuesMap.keySet());

		invalidObjectDefinitionSettingsNames.removeAll(
			_allowedObjectDefinitionSettingNames);

		if (objectDefinition.isModifiableAndSystem()) {
			invalidObjectDefinitionSettingsNames.removeAll(
				_allowedModifiableSystemObjectDefinitionSettingNames);
		}

		if (!invalidObjectDefinitionSettingsNames.isEmpty()) {
			_handleException(
				new ObjectDefinitionSettingNameException.NotAllowedNames(
					objectDefinition.getShortName(),
					invalidObjectDefinitionSettingsNames),
				"objectDefinitionSettings", null);
		}

		for (Map.Entry<String, String> objectDefinitionSettingsValue :
				objectDefinitionSettingsValuesMap.entrySet()) {

			if (StringUtil.equals(
					ObjectDefinitionSettingConstants.
						NAME_ALLOW_STANDALONE_OBJECT_ENTRY,
					objectDefinitionSettingsValue.getKey())) {

				_validateBooleanObjectDefinitionSettingsValue(
					objectDefinition, objectDefinitionSettingsValue);

				if (StringUtil.equals(
						objectDefinitionSettingsValue.getValue(),
						StringPool.FALSE) &&
					objectDefinition.isAllowStandaloneObjectEntry() &&
					objectDefinition.isApproved()) {

					long count = _objectEntryLocalService.getObjectEntriesCount(
						0, null, objectDefinition,
						ObjectEntryTable.INSTANCE.rootObjectEntryId.eq(0L));

					if (count > 0) {
						_handleException(
							new ObjectDefinitionSettingValueException.
								StandaloneObjectEntriesAlreadyExist(
									objectDefinition.getShortName()),
							"objectDefinitionSettings", null);
					}
				}

				continue;
			}

			if (StringUtil.equals(
					ObjectDefinitionSettingConstants.
						NAME_AUTOGENERATED_GROUP_ID,
					objectDefinitionSettingsValue.getKey())) {

				String autogeneratedGroupId =
					objectDefinitionSettingsValue.getValue();

				if (!GetterUtil.getBoolean(autogeneratedGroupId)) {
					continue;
				}

				ObjectEntryScopeProvider objectEntryScopeProvider =
					_objectEntryScopeProviderRegistry.
						getObjectEntryScopeProvider(
							objectDefinition.getExternalReferenceCode());

				if (objectEntryScopeProvider != null) {
					continue;
				}

				_handleException(
					new ObjectDefinitionSettingValueException.InvalidValue(
						objectDefinition.getShortName(),
						ObjectDefinitionSettingConstants.
							NAME_AUTOGENERATED_GROUP_ID,
						autogeneratedGroupId),
					"objectDefinitionSettings", null);
			}

			if (StringUtil.equals(
					ObjectDefinitionSettingConstants.NAME_DOMAIN,
					objectDefinitionSettingsValue.getKey())) {

				if (!StringUtil.equals(
						objectDefinition.getScope(),
						ObjectDefinitionConstants.SCOPE_DEPOT)) {

					_handleException(
						new ObjectDefinitionSettingNameException.
							NotAllowedNames(
								objectDefinition.getShortName(),
								objectDefinitionSettingsValuesMap.keySet()),
						"objectDefinitionSettings", null);

					continue;
				}

				String domain = objectDefinitionSettingsValue.getValue();

				if (!StringUtil.equals(
						domain, DepotRolesConstants.SUBTYPE_DESIGN_LIBRARY) &&
					!StringUtil.equals(
						domain, DepotRolesConstants.SUBTYPE_PROJECT) &&
					!StringUtil.equals(
						domain, DepotRolesConstants.SUBTYPE_SPACE)) {

					_handleException(
						new ObjectDefinitionSettingValueException.InvalidValue(
							objectDefinition.getShortName(),
							ObjectDefinitionSettingConstants.NAME_DOMAIN,
							domain),
						"objectDefinitionSettings", null);
				}

				continue;
			}

			if (StringUtil.equals(
					ObjectDefinitionSettingConstants.
						NAME_ROOT_OBJECT_DEFINITION_EXTERNAL_REFERENCE_CODES,
					objectDefinitionSettingsValue.getKey())) {

				continue;
			}

			if (StringUtil.equals(
					ObjectDefinitionSettingConstants.NAME_SITEMAPABLE,
					objectDefinitionSettingsValue.getKey())) {

				_validateBooleanObjectDefinitionSettingsValue(
					objectDefinition, objectDefinitionSettingsValue);

				continue;
			}

			if (StringUtil.equals(
					ObjectDefinitionSettingConstants.NAME_VISIBLE,
					objectDefinitionSettingsValue.getKey())) {

				continue;
			}

			if (!StringUtil.equals(
					objectDefinition.getScope(),
					ObjectDefinitionConstants.SCOPE_DEPOT)) {

				_handleException(
					new ObjectDefinitionSettingNameException.NotAllowedNames(
						objectDefinition.getShortName(),
						objectDefinitionSettingsValuesMap.keySet()),
					"objectDefinitionSettings", null);
			}

			String acceptAllGroups = objectDefinitionSettingsValuesMap.get(
				ObjectDefinitionSettingConstants.NAME_ACCEPT_ALL_GROUPS);

			if ((acceptAllGroups != null) &&
				!StringUtil.equals(acceptAllGroups, StringPool.TRUE)) {

				_handleException(
					new ObjectDefinitionSettingValueException.InvalidValue(
						objectDefinition.getShortName(),
						ObjectDefinitionSettingConstants.NAME_ACCEPT_ALL_GROUPS,
						acceptAllGroups),
					"objectDefinitionSettings", null);
			}

			if (!objectDefinitionSettingsValuesMap.containsKey(
					ObjectDefinitionSettingConstants.NAME_ACCEPTED_GROUP_IDS)) {

				continue;
			}

			if (acceptAllGroups != null) {
				_handleException(
					new ObjectDefinitionSettingNameException.NotAllowedNames(
						objectDefinition.getShortName(),
						Set.of(
							ObjectDefinitionSettingConstants.
								NAME_ACCEPTED_GROUP_IDS)),
					"objectDefinitionSettings", null);
			}

			ObjectScopeProvider objectScopeProvider =
				_objectScopeProviderRegistry.getObjectScopeProvider(
					objectDefinition.getScope());

			String acceptedGroupIds = objectDefinitionSettingsValuesMap.get(
				ObjectDefinitionSettingConstants.NAME_ACCEPTED_GROUP_IDS);

			for (String acceptedGroupId : acceptedGroupIds.split("\\s*,\\s*")) {
				if (objectScopeProvider.isValidGroupId(
						GetterUtil.getLong(acceptedGroupId))) {

					continue;
				}

				_handleException(
					new ObjectDefinitionSettingValueException.InvalidValue(
						objectDefinition.getShortName(),
						ObjectDefinitionSettingConstants.
							NAME_ACCEPTED_GROUP_IDS,
						acceptedGroupId),
					"objectDefinitionSettings", null);
			}
		}
	}

	private void _validateObjectFieldId(
			ObjectDefinition objectDefinition, long objectFieldId)
		throws PortalException {

		if (objectFieldId <= 0) {
			return;
		}

		ObjectField objectField = _objectFieldPersistence.fetchByPrimaryKey(
			objectFieldId);

		if ((objectField == null) ||
			(objectField.getObjectDefinitionId() !=
				objectDefinition.getObjectDefinitionId())) {

			_handleException(
				new NoSuchObjectFieldException(), "titleObjectFieldId",
				objectFieldId);

			return;
		}

		if (objectField.compareBusinessType(
				ObjectFieldConstants.BUSINESS_TYPE_LOCATION)) {

			_handleException(
				new ObjectFieldBusinessTypeException(
					"Business type location cannot be used as the title " +
						"object field"),
				"titleObjectFieldId", objectFieldId);
		}

		if (Validator.isNotNull(objectField.getRelationshipType())) {
			_handleException(
				new ObjectFieldRelationshipTypeException(
					"Description and title object fields cannot have a " +
						"relationship type"),
				"titleObjectFieldId", objectFieldId);
		}
	}

	private void _validatePluralLabel(Map<Locale, String> pluralLabelMap)
		throws PortalException {

		Locale locale = LocaleUtil.getSiteDefault();

		if ((pluralLabelMap == null) ||
			Validator.isNull(pluralLabelMap.get(locale))) {

			_handleException(
				new ObjectDefinitionPluralLabelException(
					"Plural label is null for locale " +
						locale.getDisplayName()),
				"pluralLabel", null);
		}
	}

	private void _validateScope(
			String panelCategoryKey, String scope, String storageType)
		throws PortalException {

		if (Validator.isNull(scope)) {
			_handleException(
				new ObjectDefinitionScopeException("Scope is null"), "scope",
				scope);
		}

		try {
			_objectScopeProviderRegistry.getObjectScopeProvider(scope);
		}
		catch (IllegalArgumentException illegalArgumentException) {
			_handleException(
				new ObjectDefinitionScopeException(
					illegalArgumentException.getMessage()),
				"scope", scope);
		}

		if (StringUtil.equals(scope, ObjectDefinitionConstants.SCOPE_DEPOT) &&
			Validator.isNotNull(panelCategoryKey)) {

			_handleException(
				new ObjectDefinitionScopeException(
					"Scope \"depot\" cannot be associated with a panel " +
						"category key"),
				"panelCategoryKey", panelCategoryKey);
		}

		if (StringUtil.equals(scope, ObjectDefinitionConstants.SCOPE_SITE) &&
			StringUtil.equals(
				storageType,
				ObjectDefinitionConstants.STORAGE_TYPE_SALESFORCE)) {

			_handleException(
				new ObjectDefinitionScopeException(
					StringBundler.concat(
						"Scope \"", ObjectDefinitionConstants.SCOPE_SITE,
						"\" cannot be associated with storage type \"",
						ObjectDefinitionConstants.STORAGE_TYPE_SALESFORCE)),
				"scope", scope);
		}
	}

	private void _validateVersion(boolean system, int version)
		throws PortalException {

		if (system) {
			if (version <= 0) {
				_handleException(
					new ObjectDefinitionVersionException(
						"System object definition versions must greater than " +
							"0"),
					"version", version);
			}
		}
		else {
			if (version != 0) {
				_handleException(
					new ObjectDefinitionVersionException(
						"Custom object definition versions must be 0"),
					"version", version);
			}
		}
	}

	private void _validateWorkflowDefinitionLinks(
			List<ObjectDefinitionSetting> objectDefinitionSettings,
			String scope, List<WorkflowDefinitionLink> workflowDefinitionLinks)
		throws PortalException {

		if (workflowDefinitionLinks == null) {
			return;
		}

		for (WorkflowDefinitionLink workflowDefinitionLink :
				workflowDefinitionLinks) {

			if (workflowDefinitionLink.getGroupId() == 0) {
				continue;
			}

			ObjectScopeProvider objectScopeProvider =
				_objectScopeProviderRegistry.getObjectScopeProvider(scope);

			if (!objectScopeProvider.isValidGroupId(
					workflowDefinitionLink.getGroupId())) {

				_handleException(
					new ObjectDefinitionScopeException(
						"An object definition can only be linked to a " +
							"workflow definition within the same scope"),
					"workflowDefinitionLinks", null);
			}

			if (!StringUtil.equals(
					scope, ObjectDefinitionConstants.SCOPE_DEPOT) ||
				GetterUtil.getBoolean(
					ObjectDefinitionSettingUtil.getValue(
						ObjectDefinitionSettingConstants.NAME_ACCEPT_ALL_GROUPS,
						objectDefinitionSettings))) {

				continue;
			}

			String acceptedGroupIds = ObjectDefinitionSettingUtil.getValue(
				ObjectDefinitionSettingConstants.NAME_ACCEPTED_GROUP_IDS,
				objectDefinitionSettings);

			if (Validator.isNotNull(acceptedGroupIds) &&
				ArrayUtil.exists(
					acceptedGroupIds.split("\\s*,\\s*"),
					acceptedGroupId -> acceptedGroupId.equals(
						String.valueOf(workflowDefinitionLink.getGroupId())))) {

				continue;
			}

			_handleException(
				new ObjectDefinitionScopeException(
					StringBundler.concat(
						"The group ", workflowDefinitionLink.getGroupId(),
						" is not included in the object definition scope")),
				"workflowDefinitionLinks", null);
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		ObjectDefinitionLocalServiceImpl.class);

	private static final MethodKey _deployObjectDefinitionMethodKey =
		new MethodKey(
			ObjectDefinitionLocalServiceUtil.class, "deployObjectDefinition",
			ObjectDefinition.class);
	private static final MethodKey _undeployObjectDefinitionMethodKey =
		new MethodKey(
			ObjectDefinitionLocalServiceUtil.class, "undeployObjectDefinition",
			ObjectDefinition.class);

	@Reference
	private AccountEntryLocalService _accountEntryLocalService;

	@Reference
	private AccountEntryOrganizationRelLocalService
		_accountEntryOrganizationRelLocalService;

	private final Set<String>
		_allowedModifiableSystemObjectDefinitionSettingNames = Set.of(
			ObjectDefinitionSettingConstants.NAME_AUTOGENERATED_GROUP_ID,
			ObjectDefinitionSettingConstants.NAME_SITEMAPABLE,
			ObjectDefinitionSettingConstants.NAME_VISIBLE);
	private final Set<String> _allowedObjectDefinitionSettingNames = Set.of(
		ObjectDefinitionSettingConstants.NAME_ACCEPT_ALL_GROUPS,
		ObjectDefinitionSettingConstants.NAME_ACCEPTED_GROUP_IDS,
		ObjectDefinitionSettingConstants.NAME_ALLOW_STANDALONE_OBJECT_ENTRY,
		ObjectDefinitionSettingConstants.NAME_DOMAIN,
		ObjectDefinitionSettingConstants.
			NAME_ROOT_OBJECT_DEFINITION_EXTERNAL_REFERENCE_CODES);

	@Reference
	private AssetEntryLocalService _assetEntryLocalService;

	@Reference
	private AssetListEntryLocalService _assetListEntryLocalService;

	private BundleContext _bundleContext;

	@Reference
	private ClassNameLocalService _classNameLocalService;

	@Reference
	private CompanyLocalService _companyLocalService;

	@Reference
	private CurrentConnection _currentConnection;

	@Reference
	private DepotEntryGroupRelLocalService _depotEntryGroupRelLocalService;

	@Reference
	private DepotEntryLocalService _depotEntryLocalService;

	@Reference
	private DLFileEntryLocalService _dlFileEntryLocalService;

	@Reference
	private DLFileEntryTextProvider _dlFileEntryTextProvider;

	@Reference
	private EmptyModelManager _emptyModelManager;

	@Reference
	private FragmentEntryLinkCache _fragmentEntryLinkCache;

	@Reference
	private FriendlyURLEntryLocalService _friendlyURLEntryLocalService;

	@Reference
	private FriendlyURLNormalizer _friendlyURLNormalizer;

	@Reference
	private GroupLocalService _groupLocalService;

	private final Map<String, List<ServiceRegistration<?>>>
		_inactiveServiceRegistrationsMap = new ConcurrentHashMap<>();

	@Reference
	private KaleoDefinitionLocalService _kaleoDefinitionLocalService;

	@Reference
	private Language _language;

	@Reference
	private LayoutClassedModelUsageLocalService
		_layoutClassedModelUsageLocalService;

	@Reference
	private LayoutLocalServiceHelper _layoutLocalServiceHelper;

	@Reference
	private ListTypeLocalService _listTypeLocalService;

	@Reference
	private ObjectActionLocalService _objectActionLocalService;

	private ObjectDefinitionDeployer _objectDefinitionDeployer;
	private final Map<String, List<ServiceRegistration<?>>>
		_objectDefinitionDeployerServiceRegistrationsMap =
			new ConcurrentHashMap<>();

	@Reference
	private ObjectDefinitionSettingLocalService
		_objectDefinitionSettingLocalService;

	@Reference
	private ObjectDefinitionSettingPersistence
		_objectDefinitionSettingPersistence;

	@Reference
	private ObjectEntryFolderLocalService _objectEntryFolderLocalService;

	@Reference
	private ObjectEntryLocalService _objectEntryLocalService;

	@Reference
	private ObjectEntryPersistence _objectEntryPersistence;

	@Reference
	private ObjectEntryScopeProviderRegistry _objectEntryScopeProviderRegistry;

	@Reference
	private ObjectEntryService _objectEntryService;

	@Reference
	private ObjectEntryVersionLocalService _objectEntryVersionLocalService;

	@Reference
	private ObjectFieldBusinessTypeRegistry _objectFieldBusinessTypeRegistry;

	@Reference
	private ObjectFieldLocalService _objectFieldLocalService;

	@Reference
	private ObjectFieldPersistence _objectFieldPersistence;

	@Reference
	private ObjectFolderItemLocalService _objectFolderItemLocalService;

	@Reference
	private ObjectFolderLocalService _objectFolderLocalService;

	@Reference
	private ObjectFolderPersistence _objectFolderPersistence;

	@Reference
	private ObjectLayoutLocalService _objectLayoutLocalService;

	@Reference
	private ObjectLayoutTabLocalService _objectLayoutTabLocalService;

	@Reference
	private ObjectRelationshipLocalService _objectRelationshipLocalService;

	@Reference
	private ObjectRelationshipPersistence _objectRelationshipPersistence;

	@Reference
	private ObjectScopeProviderRegistry _objectScopeProviderRegistry;

	@Reference
	private ObjectValidationRuleLocalService _objectValidationRuleLocalService;

	@Reference
	private ObjectValidationRuleSettingPersistence
		_objectValidationRuleSettingPersistence;

	@Reference
	private ObjectViewLocalService _objectViewLocalService;

	@Reference
	private OrganizationLocalService _organizationLocalService;

	@Reference
	private PLOEntryLocalService _ploEntryLocalService;

	@Reference
	private Portal _portal;

	@Reference
	private PortletLocalService _portletLocalService;

	@Reference
	private ResourceActions _resourceActions;

	@Reference
	private ResourceLocalService _resourceLocalService;

	@Reference
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Reference
	private ResourcePermissionPersistence _resourcePermissionPersistence;

	@Reference
	private SearchLocalizationHelper _searchLocalizationHelper;

	private volatile ServiceTrackerMap
		<ObjectDefinitionDeployer, Map<String, List<ServiceRegistration<?>>>>
			_serviceTrackerMap;

	@Reference
	private SharingEntryLocalService _sharingEntryLocalService;

	@Reference
	private SharingModelResourcePermissionConfigurator
		_sharingModelResourcePermissionConfigurator;

	@Reference
	private SubscriptionLocalService _subscriptionLocalService;

	@Reference
	private SystemEventLocalService _systemEventLocalService;

	@Reference
	private TextEmbeddingDocumentContributor _textEmbeddingDocumentContributor;

	@Reference
	private TrashEntryLocalService _trashEntryLocalService;

	@Reference
	private UserGroupRoleLocalService _userGroupRoleLocalService;

	@Reference
	private UserLocalService _userLocalService;

	@Reference
	private WorkflowDefinitionLinkLocalService
		_workflowDefinitionLinkLocalService;

	@Reference
	private WorkflowInstanceLinkLocalService _workflowInstanceLinkLocalService;

	@Reference
	private WorkflowInstanceManager _workflowInstanceManager;

	@Reference(target = "(model.pre.filter.contributor.id=WorkflowStatus)")
	private ModelPreFilterContributor _workflowStatusModelPreFilterContributor;

	private class ObjectDefinitionDeployerServiceTrackerCustomizer
		implements EagerServiceTrackerCustomizer
			<ObjectDefinitionDeployer,
			 Map<String, List<ServiceRegistration<?>>>> {

		@Override
		public Map<String, List<ServiceRegistration<?>>> addingService(
			ServiceReference<ObjectDefinitionDeployer> serviceReference) {

			ObjectDefinitionDeployer objectDefinitionDeployer =
				_bundleContext.getService(serviceReference);

			Map<String, List<ServiceRegistration<?>>> serviceRegistrationsMap =
				new ConcurrentHashMap<>();

			_companyLocalService.forEachCompanyId(
				companyId -> {
					List<ObjectDefinition> objectDefinitions =
						objectDefinitionLocalService.getObjectDefinitions(
							companyId, WorkflowConstants.STATUS_APPROVED);

					serviceRegistrationsMap.putAll(
						objectDefinitionDeployer.deploy(
							companyId,
							ListUtil.filter(
								objectDefinitions,
								ObjectDefinition::isActive)));
				});

			_bundleContext.ungetService(serviceReference);

			return serviceRegistrationsMap;
		}

		@Override
		public void modifiedService(
			ServiceReference<ObjectDefinitionDeployer> serviceReference,
			Map<String, List<ServiceRegistration<?>>> serviceRegistrationsMap) {
		}

		@Override
		public void removedService(
			ServiceReference<ObjectDefinitionDeployer> serviceReference,
			Map<String, List<ServiceRegistration<?>>> serviceRegistrationsMap) {

			ObjectDefinitionDeployer objectDefinitionDeployer =
				_bundleContext.getService(serviceReference);

			_companyLocalService.forEachCompanyId(
				companyId -> {
					for (ObjectDefinition objectDefinition :
							objectDefinitionLocalService.getObjectDefinitions(
								companyId, WorkflowConstants.STATUS_APPROVED)) {

						if (!objectDefinition.isActive()) {
							continue;
						}

						objectDefinitionDeployer.undeploy(objectDefinition);
					}
				});

			for (List<ServiceRegistration<?>> serviceRegistrations :
					serviceRegistrationsMap.values()) {

				for (ServiceRegistration<?> serviceRegistration :
						serviceRegistrations) {

					serviceRegistration.unregister();
				}
			}

			_bundleContext.ungetService(serviceReference);
		}

	}

}