/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.rest.internal.manager.v1_0;

import com.liferay.account.exception.NoSuchGroupException;
import com.liferay.asset.entry.rel.service.AssetEntryAssetCategoryRelLocalService;
import com.liferay.asset.kernel.service.AssetCategoryLocalService;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.asset.kernel.service.AssetTagLocalService;
import com.liferay.asset.kernel.service.AssetVocabularyLocalService;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.model.DepotEntryModel;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.document.library.kernel.service.DLAppService;
import com.liferay.exportimport.attachment.ExportImportAttachmentManager;
import com.liferay.exportimport.kernel.lar.ExportImportThreadLocal;
import com.liferay.friendly.url.service.FriendlyURLEntryLocalService;
import com.liferay.object.action.engine.ObjectActionEngine;
import com.liferay.object.comment.ObjectEntryComment;
import com.liferay.object.configuration.ObjectConfiguration;
import com.liferay.object.constants.ObjectActionKeys;
import com.liferay.object.constants.ObjectActionTriggerConstants;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectFieldSettingConstants;
import com.liferay.object.constants.ObjectFolderConstants;
import com.liferay.object.constants.ObjectRelationshipConstants;
import com.liferay.object.entry.folder.subscription.util.ObjectEntryFolderSubscriptionUtil;
import com.liferay.object.entry.scope.provider.ObjectEntryScopeProvider;
import com.liferay.object.entry.scope.provider.ObjectEntryScopeProviderRegistry;
import com.liferay.object.entry.util.ObjectEntryDTOConverterUtil;
import com.liferay.object.entry.util.ObjectEntryThreadLocal;
import com.liferay.object.exception.NoSuchObjectEntryException;
import com.liferay.object.exception.ObjectEntryValuesException;
import com.liferay.object.field.attachment.AttachmentManager;
import com.liferay.object.field.business.type.ObjectFieldBusinessType;
import com.liferay.object.field.business.type.ObjectFieldBusinessTypeRegistry;
import com.liferay.object.field.setting.util.ObjectFieldSettingUtil;
import com.liferay.object.field.util.ObjectFieldUtil;
import com.liferay.object.model.ObjectAction;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.model.ObjectEntryTable;
import com.liferay.object.model.ObjectEntryVersion;
import com.liferay.object.model.ObjectEntryVersionTable;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectFolder;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.model.ObjectRelationshipModel;
import com.liferay.object.model.bag.ObjectFieldBag;
import com.liferay.object.related.models.ObjectRelatedModelsProvider;
import com.liferay.object.related.models.ObjectRelatedModelsProviderRegistry;
import com.liferay.object.relationship.util.ObjectRelationshipUtil;
import com.liferay.object.rest.dto.v1_0.FileEntry;
import com.liferay.object.rest.dto.v1_0.Folder;
import com.liferay.object.rest.dto.v1_0.ObjectEntry;
import com.liferay.object.rest.dto.v1_0.Status;
import com.liferay.object.rest.dto.v1_0.SystemProperties;
import com.liferay.object.rest.filter.factory.FilterFactory;
import com.liferay.object.rest.filter.parser.ObjectDefinitionFilterParser;
import com.liferay.object.rest.internal.loader.AssetCategorizationLoader;
import com.liferay.object.rest.internal.loader.FriendlyURLEntryUrlTitlesLoader;
import com.liferay.object.rest.internal.loader.UsersLoader;
import com.liferay.object.rest.internal.resource.v1_0.ObjectEntryRelatedObjectsResourceImpl;
import com.liferay.object.rest.internal.resource.v1_0.ObjectEntryResourceImpl;
import com.liferay.object.rest.internal.util.ObjectEntryValuesUtil;
import com.liferay.object.rest.internal.util.ServiceContextUtil;
import com.liferay.object.rest.manager.v1_0.BaseObjectEntryManager;
import com.liferay.object.rest.manager.v1_0.DefaultObjectEntryManager;
import com.liferay.object.rest.manager.v1_0.ObjectEntryManager;
import com.liferay.object.rest.manager.v1_0.ObjectEntryManagerRegistry;
import com.liferay.object.rest.manager.v1_0.ObjectRelationshipElementsParser;
import com.liferay.object.rest.manager.v1_0.ObjectRelationshipElementsParserRegistry;
import com.liferay.object.rest.manager.v1_0.util.ObjectEntryManagerUtil;
import com.liferay.object.scope.ObjectScopeProvider;
import com.liferay.object.scope.ObjectScopeProviderRegistry;
import com.liferay.object.service.ObjectActionLocalService;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryFolderLocalService;
import com.liferay.object.service.ObjectEntryFolderService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectEntryService;
import com.liferay.object.service.ObjectEntryVersionLocalService;
import com.liferay.object.service.ObjectEntryVersionService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.object.service.ObjectRelationshipService;
import com.liferay.object.system.SystemObjectDefinitionManager;
import com.liferay.object.system.SystemObjectDefinitionManagerRegistry;
import com.liferay.object.util.comparator.ObjectEntryVersionVersionComparator;
import com.liferay.petra.function.UnsafeFunction;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.io.StreamUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.sql.dsl.Column;
import com.liferay.petra.sql.dsl.Table;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.lazy.referencing.LazyReferencingThreadLocal;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.BaseModel;
import com.liferay.portal.kernel.model.ExternalReferenceCodeModel;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupedModel;
import com.liferay.portal.kernel.model.PersistedModel;
import com.liferay.portal.kernel.search.BooleanClauseOccur;
import com.liferay.portal.kernel.search.Field;
import com.liferay.portal.kernel.search.Sort;
import com.liferay.portal.kernel.search.filter.BooleanFilter;
import com.liferay.portal.kernel.search.filter.Filter;
import com.liferay.portal.kernel.search.filter.TermFilter;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.InlineSQLHelper;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermissionRegistryUtil;
import com.liferay.portal.kernel.security.permission.resource.PortletResourcePermission;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.PersistedModelLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.permission.ModelPermissions;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.Base64;
import com.liferay.portal.kernel.util.DateUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.GroupThreadLocal;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.InetAddressUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.OrderByComparator;
import com.liferay.portal.kernel.util.OrderByComparatorFactoryUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.UniqueUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.odata.filter.expression.Expression;
import com.liferay.portal.search.aggregation.Aggregations;
import com.liferay.portal.search.aggregation.bucket.FilterAggregation;
import com.liferay.portal.search.aggregation.bucket.NestedAggregation;
import com.liferay.portal.search.legacy.searcher.SearchRequestBuilderFactory;
import com.liferay.portal.search.query.QueriesUtil;
import com.liferay.portal.search.searcher.SearchRequestBuilder;
import com.liferay.portal.service.PersistedModelLocalServiceRegistryUtil;
import com.liferay.portal.vulcan.aggregation.Aggregation;
import com.liferay.portal.vulcan.aggregation.Facet;
import com.liferay.portal.vulcan.dto.converter.DTOConverter;
import com.liferay.portal.vulcan.dto.converter.DTOConverterContext;
import com.liferay.portal.vulcan.dto.converter.DTOConverterRegistry;
import com.liferay.portal.vulcan.dto.converter.DefaultDTOConverterContext;
import com.liferay.portal.vulcan.fields.NestedFieldsSupplier;
import com.liferay.portal.vulcan.pagination.Page;
import com.liferay.portal.vulcan.pagination.Pagination;
import com.liferay.portal.vulcan.permission.ModelPermissionsUtil;
import com.liferay.portal.vulcan.scope.Scope;
import com.liferay.portal.vulcan.util.ActionUtil;
import com.liferay.portal.vulcan.util.ObjectMapperUtil;
import com.liferay.portal.vulcan.util.SearchUtil;
import com.liferay.portlet.documentlibrary.constants.DLConstants;
import com.liferay.sharing.configuration.SharingConfiguration;
import com.liferay.sharing.configuration.SharingConfigurationFactory;
import com.liferay.sharing.security.permission.SharingPermission;
import com.liferay.subscription.service.SubscriptionLocalService;
import com.liferay.trash.TrashHelper;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.UriInfo;

import java.io.IOException;
import java.io.Serializable;

import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URL;
import java.net.URLConnection;
import java.net.UnknownHostException;

import java.text.ParseException;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Javier de Arcos
 */
@Component(
	property = "object.entry.manager.storage.type=" + ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT,
	service = ObjectEntryManager.class
)
public class DefaultObjectEntryManagerImpl
	extends BaseObjectEntryManager implements DefaultObjectEntryManager {

	@Override
	public ObjectEntry addObjectEntry(
			DTOConverterContext dtoConverterContext,
			ObjectDefinition objectDefinition, ObjectEntry objectEntry,
			String scopeKey)
		throws Exception {

		if (objectDefinition.isModifiableAndSystem() &&
			Validator.isNull(scopeKey)) {

			ObjectEntryScopeProvider objectEntryScopeProvider =
				_objectEntryScopeProviderRegistry.getObjectEntryScopeProvider(
					objectDefinition.getExternalReferenceCode());

			if (objectEntryScopeProvider != null) {
				scopeKey = objectEntryScopeProvider.getGroupId(
					dtoConverterContext.getUser());
			}
		}

		ServiceContext serviceContext = _createServiceContext(
			dtoConverterContext, objectDefinition, objectEntry, scopeKey);

		Map<String, Serializable> values = _toObjectValues(
			0L, dtoConverterContext.getLocale(), objectDefinition, objectEntry,
			scopeKey, serviceContext);

		return _addObjectEntry(
			dtoConverterContext, objectDefinition, objectEntry, scopeKey,
			serviceContext, values);
	}

	@Override
	public ObjectEntry addObjectRelationshipMappingTableValues(
			DTOConverterContext dtoConverterContext,
			ObjectRelationship objectRelationship, long primaryKey1,
			long primaryKey2)
		throws Exception {

		_objectRelationshipService.addObjectRelationshipMappingTableValues(
			objectRelationship.getObjectRelationshipId(), primaryKey1,
			primaryKey2, ServiceContextUtil.createServiceContext(primaryKey2));

		return getObjectEntry(
			dtoConverterContext,
			_objectDefinitionLocalService.getObjectDefinition(
				objectRelationship.getObjectDefinitionId2()),
			primaryKey2);
	}

	@Override
	public ObjectEntry addRelatedObjectEntry(
			DTOConverterContext dtoConverterContext, ObjectEntry objectEntry,
			long objectEntryId, ObjectRelationship objectRelationship)
		throws Exception {

		return _addRelatedObjectEntry(
			dtoConverterContext, objectEntry, objectEntryId, objectRelationship,
			null);
	}

	@Override
	public ObjectEntry addRelatedObjectEntry(
			DTOConverterContext dtoConverterContext,
			String externalReferenceCode, ObjectEntry objectEntry,
			ObjectRelationship objectRelationship, String scopeKey)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				objectRelationship.getObjectDefinitionId1());

		com.liferay.object.model.ObjectEntry parentObjectEntry =
			_objectEntryService.getObjectEntry(
				externalReferenceCode, getGroupId(objectDefinition, scopeKey),
				objectDefinition.getObjectDefinitionId());

		return _addRelatedObjectEntry(
			dtoConverterContext, objectEntry,
			parentObjectEntry.getObjectEntryId(), objectRelationship, scopeKey);
	}

	@Override
	public Object addSystemObjectRelationshipMappingTableValues(
			ObjectDefinition objectDefinition,
			ObjectRelationship objectRelationship, long primaryKey1,
			long primaryKey2)
		throws Exception {

		_objectRelationshipService.addObjectRelationshipMappingTableValues(
			objectRelationship.getObjectRelationshipId(), primaryKey1,
			primaryKey2, new ServiceContext());

		SystemObjectDefinitionManager systemObjectDefinitionManager =
			_systemObjectDefinitionManagerRegistry.
				getSystemObjectDefinitionManager(objectDefinition.getName());

		PersistedModelLocalService persistedModelLocalService =
			PersistedModelLocalServiceRegistryUtil.
				getPersistedModelLocalService(
					systemObjectDefinitionManager.getModelClassName());

		return _toDTO(
			(BaseModel<?>)persistedModelLocalService.getPersistedModel(
				primaryKey2),
			_objectEntryService.getObjectEntry(primaryKey1),
			systemObjectDefinitionManager);
	}

	@Override
	public ObjectEntry copyObjectEntry(
			DTOConverterContext dtoConverterContext, long objectEntryId,
			long objectEntryFolderId, boolean replace)
		throws Exception {

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryService.getObjectEntry(objectEntryId);

		_checkObjectEntryStatus(serviceBuilderObjectEntry);

		ObjectEntry objectEntry = _objectEntryDTOConverter.toDTO(
			dtoConverterContext, serviceBuilderObjectEntry);

		if (replace &&
			(serviceBuilderObjectEntry.getObjectEntryFolderId() ==
				objectEntryFolderId)) {

			return objectEntry;
		}

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				serviceBuilderObjectEntry.getObjectDefinitionId());

		ObjectEntryFolder objectEntryFolder =
			_objectEntryFolderService.getObjectEntryFolder(objectEntryFolderId);

		Group group = _groupLocalService.getGroup(
			objectEntryFolder.getGroupId());

		ServiceContext serviceContext = _createServiceContext(
			dtoConverterContext, objectDefinition, objectEntry,
			group.getGroupKey());

		Map<String, Serializable> values = _toObjectValues(
			0L, dtoConverterContext.getLocale(), objectDefinition, objectEntry,
			group.getGroupKey(), serviceContext);

		_updateDuplicateObjectEntryName(
			objectDefinition, objectEntryFolder,
			serviceBuilderObjectEntry.getDefaultLanguageId(), values, replace);

		return _objectEntryDTOConverter.toDTO(
			dtoConverterContext,
			_objectEntryService.copyObjectEntry(
				objectEntryId, objectEntryFolderId, values, serviceContext));
	}

	@Override
	public ObjectEntry copyObjectEntryByVersion(
			DTOConverterContext dtoConverterContext,
			String externalReferenceCode, ObjectDefinition objectDefinition,
			String scopeKey, int version)
		throws Exception {

		if (!objectDefinition.isEnableObjectEntryVersioning()) {
			throw new UnsupportedOperationException();
		}

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryService.getObjectEntry(
				externalReferenceCode, getGroupId(objectDefinition, scopeKey),
				objectDefinition.getObjectDefinitionId());

		_checkObjectEntryStatus(serviceBuilderObjectEntry);

		ObjectEntry objectEntry = _getObjectEntryByVersion(
			dtoConverterContext, externalReferenceCode, objectDefinition,
			scopeKey, version);

		objectEntry.setExpirationDate(() -> null);
		objectEntry.setExternalReferenceCode(() -> null);
		objectEntry.setId(() -> null);

		_removeReadOnlyProperties(
			objectDefinition.getObjectDefinitionId(),
			objectEntry.getProperties());

		ServiceContext serviceContext = _createServiceContext(
			dtoConverterContext, objectDefinition, objectEntry,
			objectEntry.getScopeKey());

		if (objectDefinition.isEnableObjectEntryDraft()) {
			serviceContext.setWorkflowAction(
				WorkflowConstants.ACTION_SAVE_DRAFT);
		}

		Map<String, Serializable> values = _toObjectValues(
			0L, dtoConverterContext.getLocale(), objectDefinition, objectEntry,
			objectEntry.getScopeKey(), serviceContext);

		ObjectField titleObjectField =
			_objectFieldLocalService.fetchObjectField(
				objectDefinition.getTitleObjectFieldId());

		_replaceValues(
			objectDefinition, objectEntry.getScopeKey(), titleObjectField,
			values);

		return _addObjectEntry(
			dtoConverterContext, objectDefinition, objectEntry,
			objectEntry.getScopeKey(), serviceContext, values);
	}

	@Override
	public void deleteObjectEntry(
			long companyId, DTOConverterContext dtoConverterContext,
			String externalReferenceCode, ObjectDefinition objectDefinition,
			String scopeKey)
		throws Exception {

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryService.getObjectEntry(
				externalReferenceCode, getGroupId(objectDefinition, scopeKey),
				objectDefinition.getObjectDefinitionId());

		_deleteObjectEntry(objectDefinition, serviceBuilderObjectEntry);
	}

	@Override
	public void deleteObjectEntry(
			ObjectDefinition objectDefinition, long objectEntryId)
		throws Exception {

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryService.getObjectEntry(objectEntryId);

		_deleteObjectEntry(objectDefinition, serviceBuilderObjectEntry);
	}

	@Override
	public void deleteObjectEntryByVersion(
			String externalReferenceCode, ObjectDefinition objectDefinition,
			String scopeKey, int version)
		throws Exception {

		if (!objectDefinition.isEnableObjectEntryVersioning()) {
			throw new UnsupportedOperationException();
		}

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryService.getObjectEntry(
				externalReferenceCode, getGroupId(objectDefinition, scopeKey),
				objectDefinition.getObjectDefinitionId());

		_checkHeadObjectEntry(serviceBuilderObjectEntry);
		_checkObjectEntryObjectDefinitionId(
			objectDefinition, serviceBuilderObjectEntry);
		_checkObjectEntryStatus(serviceBuilderObjectEntry);

		_objectEntryVersionService.deleteObjectEntryVersion(
			serviceBuilderObjectEntry.getObjectEntryId(), version);
	}

	@Override
	public void deleteRelatedObjectEntry(
			long objectEntryId, ObjectRelationship objectRelationship,
			long parentObjectEntryId)
		throws Exception {

		_deleteRelateObjectEntry(
			_objectDefinitionLocalService.getObjectDefinition(
				objectRelationship.getObjectDefinitionId2()),
			objectRelationship,
			_objectEntryService.getObjectEntry(objectEntryId),
			parentObjectEntryId);
	}

	@Override
	public void deleteRelatedObjectEntry(
			String externalReferenceCode, ObjectRelationship objectRelationship,
			String parentExternalReferenceCode, String scopeKey)
		throws Exception {

		ObjectDefinition objectDefinition1 =
			_objectDefinitionLocalService.getObjectDefinition(
				objectRelationship.getObjectDefinitionId1());

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryService.getObjectEntry(
				parentExternalReferenceCode,
				getGroupId(objectDefinition1, scopeKey),
				objectDefinition1.getObjectDefinitionId());

		ObjectDefinition objectDefinition2 =
			_objectDefinitionLocalService.getObjectDefinition(
				objectRelationship.getObjectDefinitionId2());

		_deleteRelateObjectEntry(
			objectDefinition2, objectRelationship,
			_objectEntryService.getObjectEntry(
				externalReferenceCode, getGroupId(objectDefinition2, scopeKey),
				objectDefinition2.getObjectDefinitionId()),
			serviceBuilderObjectEntry.getObjectEntryId());
	}

	@Override
	public void disassociateRelatedModel(
			DTOConverterContext dtoConverterContext,
			String externalReferenceCode, ObjectDefinition objectDefinition,
			ObjectRelationship objectRelationship,
			String relatedExternalReferenceCode, String scopeKey)
		throws Exception {

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryService.getObjectEntry(
				externalReferenceCode, getGroupId(objectDefinition, scopeKey),
				objectDefinition.getObjectDefinitionId());

		ObjectDefinition relatedObjectDefinition =
			ObjectRelationshipUtil.getRelatedObjectDefinition(
				objectDefinition, objectRelationship);

		com.liferay.object.model.ObjectEntry serviceBuilderRelatedObjectEntry =
			_objectEntryService.getObjectEntry(
				relatedExternalReferenceCode,
				getGroupId(relatedObjectDefinition, scopeKey),
				relatedObjectDefinition.getObjectDefinitionId());

		_disassociateRelatedModels(
			objectDefinition, objectRelationship,
			serviceBuilderObjectEntry.getObjectEntryId(),
			new long[] {serviceBuilderRelatedObjectEntry.getObjectEntryId()},
			relatedObjectDefinition, dtoConverterContext.getUserId());
	}

	@Override
	public void disassociateRelatedModels(
			DTOConverterContext dtoConverterContext,
			ObjectDefinition objectDefinition,
			ObjectRelationship objectRelationship, long primaryKey,
			ObjectDefinition relatedObjectDefinition, long userId)
		throws Exception {

		_disassociateRelatedModels(
			objectDefinition, objectRelationship, primaryKey,
			TransformUtil.transformToLongArray(
				_getRelatedModels(
					objectDefinition, objectRelationship, primaryKey,
					relatedObjectDefinition),
				BaseModel::getPrimaryKeyObj),
			relatedObjectDefinition, userId);
	}

	@Override
	public void executeObjectAction(
			DTOConverterContext dtoConverterContext, String objectActionName,
			ObjectDefinition objectDefinition, long objectEntryId)
		throws Exception {

		_executeObjectAction(
			dtoConverterContext, objectActionName, objectDefinition,
			objectEntryLocalService.getObjectEntry(objectEntryId));
	}

	@Override
	public void executeObjectAction(
			long companyId, DTOConverterContext dtoConverterContext,
			String externalReferenceCode, String objectActionName,
			ObjectDefinition objectDefinition, String scopeKey)
		throws Exception {

		_executeObjectAction(
			dtoConverterContext, objectActionName, objectDefinition,
			objectEntryLocalService.getObjectEntry(
				externalReferenceCode, getGroupId(objectDefinition, scopeKey),
				objectDefinition.getObjectDefinitionId()));
	}

	@Override
	public ObjectEntry expireObjectEntry(
			DTOConverterContext dtoConverterContext,
			String externalReferenceCode, ObjectDefinition objectDefinition,
			String scopeKey)
		throws Exception {

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryService.getObjectEntry(
				externalReferenceCode, getGroupId(objectDefinition, scopeKey),
				objectDefinition.getObjectDefinitionId());

		serviceBuilderObjectEntry = _objectEntryService.expireObjectEntry(
			serviceBuilderObjectEntry.getObjectEntryId(),
			ServiceContextUtil.createServiceContext(
				serviceBuilderObjectEntry.getObjectEntryId()));

		_checkObjectEntryStatus(serviceBuilderObjectEntry);

		_objectEntryVersionService.expireObjectEntryVersions(
			serviceBuilderObjectEntry,
			ServiceContextUtil.createServiceContext(
				serviceBuilderObjectEntry.getObjectEntryId()));

		return _objectEntryDTOConverter.toDTO(
			dtoConverterContext, serviceBuilderObjectEntry);
	}

	@Override
	public ObjectEntry expireObjectEntryByVersion(
			DTOConverterContext dtoConverterContext,
			String externalReferenceCode, ObjectDefinition objectDefinition,
			String scopeKey, int version)
		throws Exception {

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryService.getObjectEntry(
				externalReferenceCode, getGroupId(objectDefinition, scopeKey),
				objectDefinition.getObjectDefinitionId());

		_checkHeadObjectEntry(serviceBuilderObjectEntry);
		_checkObjectEntryObjectDefinitionId(
			objectDefinition, serviceBuilderObjectEntry);
		_checkObjectEntryStatus(serviceBuilderObjectEntry);

		if (serviceBuilderObjectEntry.getVersion() == version) {
			_objectEntryService.expireObjectEntry(
				serviceBuilderObjectEntry.getObjectEntryId(),
				ServiceContextUtil.createServiceContext(
					serviceBuilderObjectEntry.getObjectEntryId()));
		}

		_objectEntryVersionService.expireObjectEntryVersion(
			serviceBuilderObjectEntry,
			ServiceContextUtil.createServiceContext(
				serviceBuilderObjectEntry.getObjectEntryId()),
			version);

		ObjectEntryVersion objectEntryVersion =
			_objectEntryVersionService.getObjectEntryVersion(
				serviceBuilderObjectEntry.getObjectEntryId(), version);

		dtoConverterContext.setAttribute(
			"objectEntryVersion", objectEntryVersion);

		return _objectEntryDTOConverter.toDTO(
			_getObjectEntryVersionDTOConverterContext(
				dtoConverterContext, objectDefinition, objectEntryVersion,
				serviceBuilderObjectEntry),
			serviceBuilderObjectEntry);
	}

	@Override
	public ObjectEntry fetchObjectEntry(
			DTOConverterContext dtoConverterContext,
			ObjectDefinition objectDefinition, long objectEntryId)
		throws Exception {

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryService.fetchObjectEntry(objectEntryId);

		if (serviceBuilderObjectEntry == null) {
			return null;
		}

		if (objectDefinition == null) {
			objectDefinition =
				_objectDefinitionLocalService.getObjectDefinition(
					serviceBuilderObjectEntry.getObjectDefinitionId());
		}

		return _toObjectEntry(
			dtoConverterContext, objectDefinition, serviceBuilderObjectEntry,
			null);
	}

	@Override
	public ObjectEntry fetchObjectEntry(
			DTOConverterContext dtoConverterContext,
			String externalReferenceCode, ObjectDefinition objectDefinition,
			String scopeKey)
		throws Exception {

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryService.fetchObjectEntry(
				externalReferenceCode, getGroupId(objectDefinition, scopeKey),
				objectDefinition.getObjectDefinitionId());

		if (serviceBuilderObjectEntry == null) {
			return null;
		}

		return _toObjectEntry(
			dtoConverterContext, objectDefinition, serviceBuilderObjectEntry,
			null);
	}

	@Override
	public ObjectEntry fetchRelatedObjectEntry(
			DTOConverterContext dtoConverterContext,
			ObjectDefinition objectDefinition, Long objectEntryId,
			String objectRelationshipName)
		throws Exception {

		ObjectRelationship objectRelationship =
			_objectRelationshipLocalService.
				getObjectRelationshipByObjectDefinitionId(
					objectDefinition.getObjectDefinitionId(),
					objectRelationshipName);

		ObjectDefinition relatedObjectDefinition = _getRelatedObjectDefinition(
			objectDefinition, objectRelationship);

		ObjectRelatedModelsProvider objectRelatedModelsProvider =
			_objectRelatedModelsProviderRegistry.getObjectRelatedModelsProvider(
				relatedObjectDefinition.getClassName(),
				relatedObjectDefinition.getCompanyId(),
				objectRelationship.getType());

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			(com.liferay.object.model.ObjectEntry)
				objectRelatedModelsProvider.fetchRelatedModel(
					GroupThreadLocal.getGroupId(),
					objectRelationship.getObjectRelationshipId(),
					objectEntryId);

		if (serviceBuilderObjectEntry == null) {
			return null;
		}

		return _toObjectEntry(
			dtoConverterContext, relatedObjectDefinition,
			serviceBuilderObjectEntry, null);
	}

	@Override
	public Page<ObjectEntry> getApprovedObjectEntries(
			long companyId, ObjectDefinition objectDefinition, String scopeKey,
			Aggregation aggregation, DTOConverterContext dtoConverterContext,
			String filterString, Pagination pagination, String search,
			Sort[] sorts)
		throws Exception {

		dtoConverterContext.setAttribute("preferApproved", Boolean.TRUE);

		return getObjectEntries(
			companyId, objectDefinition, scopeKey, aggregation,
			dtoConverterContext,
			_objectDefinitionFilterParser.parse(filterString, objectDefinition),
			pagination, search, sorts);
	}

	@Override
	public ObjectEntry getApprovedObjectEntry(
			long companyId, DTOConverterContext dtoConverterContext,
			String externalReferenceCode, ObjectDefinition objectDefinition,
			String scopeKey)
		throws Exception {

		dtoConverterContext.setAttribute("preferApproved", Boolean.TRUE);

		return getObjectEntry(
			companyId, dtoConverterContext, externalReferenceCode,
			objectDefinition, scopeKey);
	}

	@Override
	public Page<ObjectEntry> getObjectEntries(
			long companyId, ObjectDefinition objectDefinition, String scopeKey,
			Aggregation aggregation, DTOConverterContext dtoConverterContext,
			Expression filterExpression, Pagination pagination, String search,
			Sort[] sorts)
		throws Exception {

		ObjectScopeProvider objectScopeProvider =
			_objectScopeProviderRegistry.getObjectScopeProvider(
				objectDefinition.getScope());

		long groupId = getGroupId(
			objectDefinition, objectScopeProvider, scopeKey, false);

		Long[] groupIds = _getGroupIds(
			groupId, objectDefinition, objectScopeProvider);

		Predicate predicate = _filterFactory.create(
			filterExpression, groupIds, objectDefinition);

		Page<com.liferay.object.model.ObjectEntry>
			serviceBuilderObjectEntriesPage = _getServiceBuilderObjectEntries(
				companyId, objectDefinition, groupIds, dtoConverterContext,
				predicate, pagination, search, sorts);

		List<ObjectEntry> objectEntries = _getObjectEntries(
			dtoConverterContext, objectDefinition,
			serviceBuilderObjectEntriesPage.getItems());

		return Page.of(
			HashMapBuilder.put(
				"create",
				ActionUtil.addAction(
					"ADD_OBJECT_ENTRY", ObjectEntryResourceImpl.class, 0L,
					"postObjectEntry", null, objectDefinition.getUserId(),
					objectDefinition.getResourceName(), groupId,
					dtoConverterContext.getUriInfo())
			).put(
				"createBatch",
				ActionUtil.addAction(
					"ADD_OBJECT_ENTRY", ObjectEntryResourceImpl.class, 0L,
					"postObjectEntryBatch", null, objectDefinition.getUserId(),
					objectDefinition.getResourceName(), groupId,
					dtoConverterContext.getUriInfo())
			).put(
				"deleteBatch",
				ActionUtil.addAction(
					ActionKeys.DELETE, ObjectEntryResourceImpl.class, 0L,
					"deleteObjectEntryBatch", null,
					objectDefinition.getUserId(),
					objectDefinition.getClassName(), groupId,
					dtoConverterContext.getUriInfo())
			).put(
				"get",
				ActionUtil.addAction(
					ActionKeys.VIEW, ObjectEntryResourceImpl.class, 0L,
					"getObjectEntriesPage", null, objectDefinition.getUserId(),
					objectDefinition.getClassName(), groupId,
					dtoConverterContext.getUriInfo())
			).put(
				"updateBatch",
				ActionUtil.addAction(
					ActionKeys.UPDATE, ObjectEntryResourceImpl.class, 0L,
					"putObjectEntryBatch", null, objectDefinition.getUserId(),
					objectDefinition.getClassName(), groupId,
					dtoConverterContext.getUriInfo())
			).build(),
			_getFacets(
				aggregation,
				aggregationTerm -> objectEntryLocalService.getAggregationCounts(
					groupId, objectDefinition.getObjectDefinitionId(),
					aggregationTerm, predicate,
					GetterUtil.getBoolean(
						dtoConverterContext.getAttribute("preferApproved")))),
			objectEntries, pagination,
			serviceBuilderObjectEntriesPage.getTotalCount());
	}

	@Override
	public Page<ObjectEntry> getObjectEntries(
			long companyId, ObjectDefinition objectDefinition, String scopeKey,
			Aggregation aggregation, DTOConverterContext dtoConverterContext,
			Filter filter, Pagination pagination, String search, Sort[] sorts)
		throws Exception {

		long groupId = getGroupId(objectDefinition, scopeKey);

		return SearchUtil.search(
			HashMapBuilder.put(
				"create",
				ActionUtil.addAction(
					"ADD_OBJECT_ENTRY", ObjectEntryResourceImpl.class, 0L,
					"postObjectEntry", null, objectDefinition.getUserId(),
					objectDefinition.getResourceName(), groupId,
					dtoConverterContext.getUriInfo())
			).put(
				"get",
				ActionUtil.addAction(
					ActionKeys.VIEW, ObjectEntryResourceImpl.class, 0L,
					"getObjectEntriesPage", null, objectDefinition.getUserId(),
					objectDefinition.getResourceName(), groupId,
					dtoConverterContext.getUriInfo())
			).build(),
			booleanQuery -> {
				BooleanFilter booleanFilter =
					booleanQuery.getPreBooleanFilter();

				booleanFilter.add(
					new TermFilter(
						"objectDefinitionId",
						String.valueOf(
							objectDefinition.getObjectDefinitionId())),
					BooleanClauseOccur.MUST);
			},
			filter, objectDefinition.getClassName(), search, pagination,
			queryConfig -> queryConfig.setSelectedFieldNames(
				Field.ENTRY_CLASS_PK),
			searchContext -> {
				searchContext.addVulcanAggregation(aggregation);
				searchContext.setAttribute(
					Field.STATUS, WorkflowConstants.STATUS_ANY);
				searchContext.setAttribute(
					"objectDefinitionId",
					objectDefinition.getObjectDefinitionId());

				UriInfo uriInfo = dtoConverterContext.getUriInfo();

				if (uriInfo != null) {
					MultivaluedMap<String, String> queryParameters =
						uriInfo.getQueryParameters();

					searchContext.setAttribute(
						"searchByObjectView",
						queryParameters.containsKey("searchByObjectView"));
				}

				searchContext.setCompanyId(companyId);
				searchContext.setGroupIds(new long[] {groupId});
				searchContext.setLocale(dtoConverterContext.getLocale());

				SearchRequestBuilder searchRequestBuilder =
					_searchRequestBuilderFactory.builder(searchContext);

				_processVulcanAggregation(
					_aggregations, searchRequestBuilder, aggregation);
			},
			sorts,
			document -> getObjectEntry(
				dtoConverterContext, objectDefinition,
				GetterUtil.getLong(document.get(Field.ENTRY_CLASS_PK))));
	}

	@Override
	public Page<ObjectEntry> getObjectEntries(
			long companyId, ObjectDefinition objectDefinition, String scopeKey,
			Aggregation aggregation, DTOConverterContext dtoConverterContext,
			String filterString, Pagination pagination, String search,
			Sort[] sorts)
		throws Exception {

		return getObjectEntries(
			companyId, objectDefinition, scopeKey, aggregation,
			dtoConverterContext,
			_objectDefinitionFilterParser.parse(filterString, objectDefinition),
			pagination, search, sorts);
	}

	@Override
	public ObjectEntry getObjectEntry(
			DTOConverterContext dtoConverterContext,
			ObjectDefinition objectDefinition, long objectEntryId)
		throws Exception {

		return _getObjectEntry(
			dtoConverterContext, objectDefinition,
			_objectEntryService.getObjectEntry(objectEntryId));
	}

	@Override
	public ObjectEntry getObjectEntry(
			DTOConverterContext dtoConverterContext,
			ObjectDefinition objectDefinition,
			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry)
		throws Exception {

		if (!ObjectEntryThreadLocal.isSkipObjectEntryResourcePermission()) {
			_objectEntryService.checkModelResourcePermission(
				serviceBuilderObjectEntry, ActionKeys.VIEW);
		}

		return _getObjectEntry(
			dtoConverterContext, objectDefinition, serviceBuilderObjectEntry);
	}

	@Override
	public ObjectEntry getObjectEntry(
			long companyId, DTOConverterContext dtoConverterContext,
			String externalReferenceCode, ObjectDefinition objectDefinition,
			String scopeKey)
		throws Exception {

		return _getObjectEntry(
			dtoConverterContext, objectDefinition,
			_objectEntryService.getObjectEntry(
				externalReferenceCode, getGroupId(objectDefinition, scopeKey),
				objectDefinition.getObjectDefinitionId()));
	}

	@Override
	public ObjectEntry getObjectEntryByVersion(
			DTOConverterContext dtoConverterContext,
			String externalReferenceCode, ObjectDefinition objectDefinition,
			String scopeKey, int version)
		throws Exception {

		ObjectEntry objectEntry = getObjectEntry(
			objectDefinition.getCompanyId(), dtoConverterContext,
			externalReferenceCode, objectDefinition, scopeKey);

		ObjectEntryVersion objectEntryVersion =
			_objectEntryVersionService.getObjectEntryVersion(
				objectEntry.getId(), version);

		dtoConverterContext.setAttribute(
			"objectEntryVersion", objectEntryVersion);

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryService.getObjectEntry(objectEntry.getId());

		return _objectEntryDTOConverter.toDTO(
			_getObjectEntryVersionDTOConverterContext(
				dtoConverterContext, objectDefinition, objectEntryVersion,
				serviceBuilderObjectEntry),
			serviceBuilderObjectEntry);
	}

	@Override
	public Page<ObjectEntry> getRelatedObjectEntries(
			Aggregation aggregation, DTOConverterContext dtoConverterContext,
			String externalReferenceCode, String filterString,
			ObjectRelationship objectRelationship, Pagination pagination,
			String scopeKey, String search, Sort[] sorts)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				objectRelationship.getObjectDefinitionId1());

		return _getRelatedObjectEntries(
			aggregation, dtoConverterContext, filterString,
			_objectDefinitionLocalService.getObjectDefinition(
				objectRelationship.getObjectDefinitionId2()),
			objectRelationship, pagination, objectDefinition, search,
			_objectEntryService.getObjectEntry(
				externalReferenceCode, getGroupId(objectDefinition, scopeKey),
				objectDefinition.getObjectDefinitionId()),
			sorts);
	}

	@Override
	public Page<ObjectEntry> getRelatedObjectEntries(
			DTOConverterContext dtoConverterContext, long objectEntryId,
			ObjectRelationship objectRelationship, Pagination pagination)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				objectRelationship.getObjectDefinitionId1());

		ObjectDefinition relatedObjectDefinition = _getRelatedObjectDefinition(
			objectDefinition, objectRelationship);

		if (objectDefinition.isUnmodifiableSystemObject()) {
			return _getSystemObjectRelatedObjectEntries(
				dtoConverterContext, objectDefinition, objectEntryId,
				objectRelationship,
				_objectRelatedModelsProviderRegistry.
					getObjectRelatedModelsProvider(
						relatedObjectDefinition.getClassName(),
						relatedObjectDefinition.getCompanyId(),
						objectRelationship.getType()),
				pagination);
		}

		return _getRelatedObjectEntries(
			null, dtoConverterContext, null, relatedObjectDefinition,
			objectRelationship, pagination, objectDefinition, null,
			_objectEntryService.getObjectEntry(objectEntryId), null);
	}

	@Override
	public ObjectEntry getRelatedObjectEntry(
			DTOConverterContext dtoConverterContext, long objectEntryId,
			ObjectRelationship objectRelationship, long parentObjectEntryId)
		throws Exception {

		return _getRelatedObjectEntry(
			dtoConverterContext,
			_objectDefinitionLocalService.getObjectDefinition(
				objectRelationship.getObjectDefinitionId2()),
			objectRelationship,
			_objectEntryService.getObjectEntry(objectEntryId),
			_objectEntryService.getObjectEntry(parentObjectEntryId));
	}

	@Override
	public ObjectEntry getRelatedObjectEntry(
			DTOConverterContext dtoConverterContext,
			String externalReferenceCode, ObjectRelationship objectRelationship,
			String parentExternalReferenceCode, String scopeKey)
		throws Exception {

		ObjectDefinition objectDefinition1 =
			_objectDefinitionLocalService.getObjectDefinition(
				objectRelationship.getObjectDefinitionId1());

		ObjectDefinition objectDefinition2 =
			_objectDefinitionLocalService.getObjectDefinition(
				objectRelationship.getObjectDefinitionId2());

		return _getRelatedObjectEntry(
			dtoConverterContext, objectDefinition2, objectRelationship,
			_objectEntryService.getObjectEntry(
				externalReferenceCode, getGroupId(objectDefinition2, scopeKey),
				objectDefinition2.getObjectDefinitionId()),
			_objectEntryService.getObjectEntry(
				parentExternalReferenceCode,
				getGroupId(objectDefinition1, scopeKey),
				objectDefinition1.getObjectDefinitionId()));
	}

	@Override
	public Page<Object> getRelatedSystemObjectEntries(
			ObjectDefinition objectDefinition, Long objectEntryId,
			String objectRelationshipName, Pagination pagination)
		throws Exception {

		ObjectRelationship objectRelationship =
			_objectRelationshipService.getObjectRelationship(
				objectDefinition.getObjectDefinitionId(),
				objectRelationshipName);

		ObjectDefinition relatedObjectDefinition = _getRelatedObjectDefinition(
			objectDefinition, objectRelationship);

		ObjectRelatedModelsProvider objectRelatedModelsProvider =
			_objectRelatedModelsProviderRegistry.getObjectRelatedModelsProvider(
				relatedObjectDefinition.getClassName(),
				relatedObjectDefinition.getCompanyId(),
				objectRelationship.getType());

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryService.getObjectEntry(objectEntryId);

		return Page.of(
			TransformUtil.transform(
				(List<BaseModel<?>>)
					objectRelatedModelsProvider.getRelatedModels(
						serviceBuilderObjectEntry.getGroupId(),
						objectRelationship.getObjectRelationshipId(), null,
						false, serviceBuilderObjectEntry.getPrimaryKey(), null,
						_getStartPosition(pagination),
						_getEndPosition(pagination), null),
				baseModel -> _toDTO(
					baseModel, serviceBuilderObjectEntry,
					_systemObjectDefinitionManagerRegistry.
						getSystemObjectDefinitionManager(
							relatedObjectDefinition.getName()))),
			pagination,
			objectRelatedModelsProvider.getRelatedModelsCount(
				serviceBuilderObjectEntry.getGroupId(),
				objectRelationship.getObjectRelationshipId(), null,
				serviceBuilderObjectEntry.getPrimaryKey(), null));
	}

	@Override
	public Page<com.liferay.object.model.ObjectEntry>
			getServiceBuilderObjectEntries(
				long companyId, ObjectDefinition objectDefinition,
				String scopeKey, DTOConverterContext dtoConverterContext,
				String filterString, Pagination pagination, String search,
				Sort[] sorts)
		throws Exception {

		ObjectScopeProvider objectScopeProvider =
			_objectScopeProviderRegistry.getObjectScopeProvider(
				objectDefinition.getScope());

		Long[] groupIds = _getGroupIds(
			getGroupId(objectDefinition, objectScopeProvider, scopeKey, false),
			objectDefinition, objectScopeProvider);

		return _getServiceBuilderObjectEntries(
			companyId, objectDefinition, groupIds, dtoConverterContext,
			_filterFactory.create(
				_objectDefinitionFilterParser.parse(
					filterString, objectDefinition),
				groupIds, objectDefinition),
			pagination, search, sorts);
	}

	@Override
	public String getStorageLabel(Locale locale) {
		return language.get(
			locale, ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT);
	}

	@Override
	public String getStorageType() {
		return ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT;
	}

	@Override
	public Object getSystemObjectEntry(
			DTOConverterContext dtoConverterContext,
			ObjectDefinition objectDefinition, long primaryKey)
		throws Exception {

		if (!objectDefinition.isUnmodifiableSystemObject()) {
			return null;
		}

		SystemObjectDefinitionManager systemObjectDefinitionManager =
			_systemObjectDefinitionManagerRegistry.
				getSystemObjectDefinitionManager(objectDefinition.getName());

		return ObjectEntryDTOConverterUtil.toDTO(
			systemObjectDefinitionManager.getBaseModelByExternalReferenceCode(
				systemObjectDefinitionManager.getBaseModelExternalReferenceCode(
					primaryKey),
				objectDefinition.getCompanyId()),
			_dtoConverterRegistry, systemObjectDefinitionManager,
			dtoConverterContext.getUser());
	}

	@Override
	public Page<ObjectEntry> getVersionedObjectEntries(
			DTOConverterContext dtoConverterContext,
			String externalReferenceCode, ObjectDefinition objectDefinition,
			String scopeKey, Pagination pagination, Sort[] sorts)
		throws Exception {

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			objectEntryLocalService.getObjectEntry(
				externalReferenceCode, getGroupId(objectDefinition, scopeKey),
				objectDefinition.getObjectDefinitionId());

		_checkHeadObjectEntry(serviceBuilderObjectEntry);
		_checkObjectEntryObjectDefinitionId(
			objectDefinition, serviceBuilderObjectEntry);

		return Page.of(
			TransformUtil.transform(
				_objectEntryVersionService.getObjectEntryVersions(
					serviceBuilderObjectEntry.getObjectEntryId(),
					_getStartPosition(pagination), _getEndPosition(pagination),
					_getOrderByComparator(sorts)),
				objectEntryVersion -> _objectEntryDTOConverter.toDTO(
					_getObjectEntryVersionDTOConverterContext(
						dtoConverterContext, objectDefinition,
						objectEntryVersion, serviceBuilderObjectEntry),
					serviceBuilderObjectEntry)),
			pagination,
			_objectEntryVersionService.getObjectEntryVersionsCount(
				serviceBuilderObjectEntry.getObjectEntryId()));
	}

	@Override
	public ObjectEntry moveObjectEntry(
			DTOConverterContext dtoConverterContext, long objectEntryId,
			long objectEntryFolderId, boolean replace)
		throws Exception {

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryService.getObjectEntry(objectEntryId);

		_checkObjectEntryStatus(serviceBuilderObjectEntry);

		ObjectEntry objectEntry = _objectEntryDTOConverter.toDTO(
			dtoConverterContext, serviceBuilderObjectEntry);

		if (serviceBuilderObjectEntry.getObjectEntryFolderId() ==
				objectEntryFolderId) {

			return objectEntry;
		}

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				serviceBuilderObjectEntry.getObjectDefinitionId());

		ObjectEntryFolder objectEntryFolder =
			_objectEntryFolderService.getObjectEntryFolder(objectEntryFolderId);

		Group group = _groupLocalService.getGroup(
			objectEntryFolder.getGroupId());

		ServiceContext serviceContext = _createServiceContext(
			dtoConverterContext, objectDefinition, objectEntry,
			group.getGroupKey());

		Map<String, Serializable> values = _toObjectValues(
			0L, dtoConverterContext.getLocale(), objectDefinition, objectEntry,
			group.getGroupKey(), serviceContext);

		_updateDuplicateObjectEntryName(
			objectDefinition, objectEntryFolder,
			serviceBuilderObjectEntry.getDefaultLanguageId(), values, replace);

		return _objectEntryDTOConverter.toDTO(
			dtoConverterContext,
			_objectEntryService.moveObjectEntry(
				objectEntryId, objectEntryFolderId, values, serviceContext));
	}

	@Override
	public ObjectEntry partialUpdateObjectEntry(
			DTOConverterContext dtoConverterContext,
			ObjectDefinition objectDefinition, long objectEntryId,
			ObjectEntry objectEntry)
		throws Exception {

		ObjectEntry existingObjectEntry =
			ObjectEntryManagerUtil.partialUpdateObjectEntry(
				getObjectEntry(
					dtoConverterContext, objectDefinition, objectEntryId),
				objectDefinition.getObjectDefinitionId(), objectEntry);

		return _updateObjectEntry(
			0L, dtoConverterContext, objectDefinition, existingObjectEntry,
			objectEntryId, true, false);
	}

	@Override
	public ObjectEntry partialUpdateObjectEntry(
			long companyId, DTOConverterContext dtoConverterContext,
			String externalReferenceCode, ObjectDefinition objectDefinition,
			ObjectEntry objectEntry, String scopeKey)
		throws Exception {

		ObjectEntry existingObjectEntry =
			ObjectEntryManagerUtil.partialUpdateObjectEntry(
				getObjectEntry(
					companyId, dtoConverterContext, externalReferenceCode,
					objectDefinition, scopeKey),
				objectDefinition.getObjectDefinitionId(), objectEntry);

		return _updateObjectEntry(
			companyId, dtoConverterContext, externalReferenceCode,
			objectDefinition, existingObjectEntry, true, scopeKey);
	}

	@Override
	public ObjectEntry partialUpdateRelatedObjectEntry(
			DTOConverterContext dtoConverterContext, ObjectEntry objectEntry,
			long objectEntryId, ObjectRelationship objectRelationship,
			long parentObjectEntryId)
		throws Exception {

		ObjectDefinition objectDefinition2 =
			_objectDefinitionLocalService.getObjectDefinition(
				objectRelationship.getObjectDefinitionId2());

		return _updateRelatedObjectEntry(
			dtoConverterContext,
			ObjectEntryManagerUtil.partialUpdateObjectEntry(
				getRelatedObjectEntry(
					dtoConverterContext, objectEntryId, objectRelationship,
					parentObjectEntryId),
				objectDefinition2.getObjectDefinitionId(), objectEntry),
			objectEntryId, objectRelationship, parentObjectEntryId, true);
	}

	@Override
	public ObjectEntry partialUpdateRelatedObjectEntry(
			DTOConverterContext dtoConverterContext,
			String externalReferenceCode, ObjectEntry objectEntry,
			ObjectRelationship objectRelationship,
			String parentExternalReferenceCode, String scopeKey)
		throws Exception {

		ObjectDefinition objectDefinition2 =
			_objectDefinitionLocalService.getObjectDefinition(
				objectRelationship.getObjectDefinitionId2());

		return _updateRelatedObjectEntry(
			dtoConverterContext, externalReferenceCode,
			ObjectEntryManagerUtil.partialUpdateObjectEntry(
				getRelatedObjectEntry(
					dtoConverterContext, externalReferenceCode,
					objectRelationship, parentExternalReferenceCode, scopeKey),
				objectDefinition2.getObjectDefinitionId(), objectEntry),
			objectRelationship, parentExternalReferenceCode, true, scopeKey);
	}

	@Override
	public ObjectEntry restoreObjectEntry(
			DTOConverterContext dtoConverterContext,
			String externalReferenceCode, ObjectDefinition objectDefinition,
			String scopeKey)
		throws Exception {

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryService.getObjectEntry(
				externalReferenceCode, getGroupId(objectDefinition, scopeKey),
				objectDefinition.getObjectDefinitionId());

		return _toObjectEntry(
			dtoConverterContext, objectDefinition,
			_objectEntryService.restoreObjectEntryFromTrash(
				serviceBuilderObjectEntry,
				ServiceContextUtil.createServiceContext(
					serviceBuilderObjectEntry.getObjectEntryId())),
			null);
	}

	@Override
	public ObjectEntry restoreObjectEntryByVersion(
			DTOConverterContext dtoConverterContext,
			String externalReferenceCode, ObjectDefinition objectDefinition,
			String scopeKey, int version)
		throws Exception {

		ObjectEntry objectEntry = _getObjectEntryByVersion(
			dtoConverterContext, externalReferenceCode, objectDefinition,
			scopeKey, version);

		_removeReadOnlyProperties(
			objectDefinition.getObjectDefinitionId(),
			objectEntry.getProperties());

		ObjectEntryVersion objectEntryVersion =
			_objectEntryVersionService.getObjectEntryVersion(
				objectEntry.getId(), version);

		if (FeatureFlagManagerUtil.isEnabled(
				objectDefinition.getCompanyId(), "LPD-116183") &&
			objectDefinition.isRootNode()) {

			ObjectEntry contentObjectEntry = ObjectEntry.unsafeToDTO(
				objectEntryVersion.getContent());

			Map<String, Object> properties = contentObjectEntry.getProperties();

			MapUtil.merge(
				_getNestedObjectEntriesProperties(
					objectDefinition.getObjectDefinitionId(),
					(Map<String, Object>)properties.get("properties")),
				objectEntry.getProperties());
		}

		updateObjectEntry(
			dtoConverterContext, objectDefinition, objectEntry.getId(),
			objectEntry);

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryService.getObjectEntry(objectEntry.getId());

		return _toObjectEntry(
			_getObjectEntryVersionDTOConverterContext(
				dtoConverterContext, objectDefinition, objectEntryVersion,
				serviceBuilderObjectEntry),
			objectDefinition, serviceBuilderObjectEntry, null);
	}

	@Override
	public void subscribeObjectEntry(
			String externalReferenceCode, ObjectDefinition objectDefinition,
			String scopeKey)
		throws Exception {

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryService.getObjectEntry(
				externalReferenceCode, getGroupId(objectDefinition, scopeKey),
				objectDefinition.getObjectDefinitionId());

		_objectEntryService.subscribeObjectEntry(
			getGroupId(objectDefinition, scopeKey),
			serviceBuilderObjectEntry.getObjectEntryId());
	}

	@Override
	public void unsubscribeObjectEntry(
			String externalReferenceCode, ObjectDefinition objectDefinition,
			String scopeKey)
		throws Exception {

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryService.getObjectEntry(
				externalReferenceCode, getGroupId(objectDefinition, scopeKey),
				objectDefinition.getObjectDefinitionId());

		_objectEntryService.unsubscribeObjectEntry(
			serviceBuilderObjectEntry.getObjectEntryId());
	}

	@Override
	public ObjectEntry updateObjectEntry(
			DTOConverterContext dtoConverterContext,
			ObjectDefinition objectDefinition, long objectEntryId,
			ObjectEntry objectEntry)
		throws Exception {

		return _updateObjectEntry(
			0L, dtoConverterContext, objectDefinition, objectEntry,
			objectEntryId, false, false);
	}

	@Override
	public ObjectEntry updateObjectEntry(
			DTOConverterContext dtoConverterContext,
			ObjectDefinition objectDefinition, ObjectEntry objectEntry,
			String scopeKey,
			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry)
		throws Exception {

		_checkObjectEntryStatus(serviceBuilderObjectEntry);

		validateReadOnlyObjectFields(
			objectDefinition, objectEntry, serviceBuilderObjectEntry);

		ServiceContext serviceContext = _createServiceContext(
			dtoConverterContext, objectDefinition, objectEntry, scopeKey);

		serviceContext.setCompanyId(serviceBuilderObjectEntry.getCompanyId());

		return _toUpdatedObjectEntry(
			dtoConverterContext, objectDefinition, objectEntry, false, scopeKey,
			_objectEntryService.updateObjectEntry(
				serviceBuilderObjectEntry.getObjectEntryId(),
				_getObjectEntryFolderId(
					objectDefinition.getCompanyId(),
					getGroupId(objectDefinition, scopeKey), objectEntry,
					objectDefinition, serviceContext),
				_toObjectValues(
					0L, dtoConverterContext.getLocale(), objectDefinition,
					objectEntry, scopeKey, serviceContext),
				serviceContext),
			serviceContext);
	}

	@Override
	public ObjectEntry updateObjectEntry(
			long companyId, DTOConverterContext dtoConverterContext,
			String externalReferenceCode, ObjectDefinition objectDefinition,
			ObjectEntry objectEntry, String scopeKey)
		throws Exception {

		return _updateObjectEntry(
			companyId, dtoConverterContext, externalReferenceCode,
			objectDefinition, objectEntry, false, scopeKey);
	}

	public ObjectEntry updateRelatedObjectEntry(
			DTOConverterContext dtoConverterContext, ObjectEntry objectEntry,
			long objectEntryId, ObjectRelationship objectRelationship,
			long parentObjectEntryId)
		throws Exception {

		return _updateRelatedObjectEntry(
			dtoConverterContext, objectEntry, objectEntryId, objectRelationship,
			parentObjectEntryId, false);
	}

	@Override
	public ObjectEntry updateRelatedObjectEntry(
			DTOConverterContext dtoConverterContext,
			String externalReferenceCode, ObjectEntry objectEntry,
			ObjectRelationship objectRelationship,
			String parentExternalReferenceCode, String scopeKey)
		throws Exception {

		return _updateRelatedObjectEntry(
			dtoConverterContext, externalReferenceCode, objectEntry,
			objectRelationship, parentExternalReferenceCode, false, scopeKey);
	}

	@Override
	public void validateObjectEntry(
			DTOConverterContext dtoConverterContext,
			ObjectDefinition objectDefinition, ObjectEntry objectEntry,
			List<String> objectValidationRuleExternalReferenceCodes,
			String scopeKey)
		throws Exception {

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			objectEntryLocalService.createObjectEntry(0L);

		serviceBuilderObjectEntry.setObjectDefinitionId(
			objectDefinition.getObjectDefinitionId());
		serviceBuilderObjectEntry.setDefaultLanguageId(
			_language.getLanguageId(
				_portal.getSiteDefaultLocale(GetterUtil.getLong(scopeKey))));
		serviceBuilderObjectEntry.setStatus(WorkflowConstants.STATUS_APPROVED);
		serviceBuilderObjectEntry.setValues(
			_toObjectValues(
				0L, dtoConverterContext.getLocale(), objectDefinition,
				objectEntry, scopeKey,
				_createServiceContext(
					dtoConverterContext, objectDefinition, objectEntry,
					scopeKey)));

		_objectEntryService.validate(
			getGroupId(objectDefinition, scopeKey), serviceBuilderObjectEntry,
			objectValidationRuleExternalReferenceCodes,
			_createServiceContext(
				dtoConverterContext, objectDefinition, objectEntry, scopeKey));
	}

	private Map<String, String> _addAction(
			String actionName, DTOConverterContext dtoConverterContext,
			String methodNamePrefix,
			ModelResourcePermission<?> modelResourcePermission,
			ObjectDefinition objectDefinition,
			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry,
			com.liferay.object.model.ObjectEntry
				serviceBuilderParentObjectEntry)
		throws Exception {

		if (serviceBuilderParentObjectEntry == null) {
			return _addAction(
				actionName, methodNamePrefix + "ObjectEntry",
				modelResourcePermission, serviceBuilderObjectEntry,
				dtoConverterContext.getUriInfo());
		}

		String methodName = StringBundler.concat(
			methodNamePrefix,
			"ScopeScopeKeyByExternalReferenceCodeCurrentExternalReferenceCode",
			"ObjectRelationshipNameRelatedExternalReferenceCode");

		ObjectScopeProvider objectScopeProvider =
			_objectScopeProviderRegistry.getObjectScopeProvider(
				objectDefinition.getScope());

		if (!objectScopeProvider.isGroupAware()) {
			methodName = StringUtil.removeSubstring(
				methodName, "ScopeScopeKey");
		}

		return ActionUtil.addAction(
			actionName, ObjectEntryRelatedObjectsResourceImpl.class,
			serviceBuilderObjectEntry.getHeadObjectEntryId(), methodName, null,
			modelResourcePermission,
			HashMapBuilder.put(
				"currentExternalReferenceCode",
				serviceBuilderParentObjectEntry.getExternalReferenceCode()
			).put(
				"relatedExternalReferenceCode",
				serviceBuilderObjectEntry.getExternalReferenceCode()
			).put(
				"scopeKey",
				() -> {
					if (!objectScopeProvider.isGroupAware()) {
						return null;
					}

					return String.valueOf(
						serviceBuilderParentObjectEntry.getGroupId());
				}
			).build(),
			dtoConverterContext.getUriInfo());
	}

	private Map<String, String> _addAction(
			String actionName, String methodName,
			ModelResourcePermission<?> modelResourcePermission,
			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry,
			Map<String, String> templateParameterMap, UriInfo uriInfo)
		throws Exception {

		if (serviceBuilderObjectEntry.isRootDescendantNode()) {
			return null;
		}

		return ActionUtil.addAction(
			actionName, ObjectEntryResourceImpl.class,
			serviceBuilderObjectEntry.getHeadObjectEntryId(), methodName, null,
			modelResourcePermission, templateParameterMap, uriInfo);
	}

	private Map<String, String> _addAction(
			String actionName, String methodName,
			ModelResourcePermission<?> modelResourcePermission,
			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry,
			UriInfo uriInfo)
		throws Exception {

		return _addAction(
			actionName, methodName, modelResourcePermission,
			serviceBuilderObjectEntry, null, uriInfo);
	}

	private Map<String, String> _addAction(
		String actionName, String methodName, ObjectDefinition objectDefinition,
		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry,
		Map<String, String> templateParameterMap, UriInfo uriInfo) {

		if (serviceBuilderObjectEntry.isRootDescendantNode()) {
			return null;
		}

		return ActionUtil.addAction(
			actionName, ObjectEntryResourceImpl.class, 0L, methodName, null,
			objectDefinition.getUserId(), objectDefinition.getResourceName(),
			serviceBuilderObjectEntry.getGroupId(),
			HashMapBuilder.put(
				"externalReferenceCode",
				serviceBuilderObjectEntry.getExternalReferenceCode()
			).putAll(
				templateParameterMap
			).build(),
			uriInfo);
	}

	private Map<String, String> _addAction(
			String actionName, String[] methodNames,
			ModelResourcePermission<?> modelResourcePermission,
			ObjectDefinition objectDefinition,
			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry,
			Map<String, String> templateParameterMap, UriInfo uriInfo)
		throws Exception {

		ObjectScopeProvider objectScopeProvider =
			_objectScopeProviderRegistry.getObjectScopeProvider(
				objectDefinition.getScope());

		if (!objectScopeProvider.isGroupAware()) {
			return _addAction(
				actionName, methodNames[0], modelResourcePermission,
				serviceBuilderObjectEntry,
				HashMapBuilder.put(
					"externalReferenceCode",
					serviceBuilderObjectEntry.getExternalReferenceCode()
				).putAll(
					templateParameterMap
				).build(),
				uriInfo);
		}

		return _addAction(
			actionName, methodNames[1], modelResourcePermission,
			serviceBuilderObjectEntry,
			HashMapBuilder.put(
				"externalReferenceCode",
				serviceBuilderObjectEntry.getExternalReferenceCode()
			).put(
				"scopeKey",
				String.valueOf(serviceBuilderObjectEntry.getGroupId())
			).putAll(
				templateParameterMap
			).build(),
			uriInfo);
	}

	private ObjectEntry _addObjectEntry(
			DTOConverterContext dtoConverterContext,
			ObjectDefinition objectDefinition, ObjectEntry objectEntry,
			String scopeKey, ServiceContext serviceContext,
			Map<String, Serializable> values)
		throws Exception {

		_checkAllowStandaloneObjectEntry(objectDefinition, values);

		validateReadOnlyObjectFields(
			null, getGroupId(objectDefinition, scopeKey), objectDefinition,
			objectEntry);

		long groupId = getGroupId(objectDefinition, scopeKey);

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryService.addObjectEntry(
				groupId, objectDefinition.getObjectDefinitionId(),
				_getObjectEntryFolderId(
					objectDefinition.getCompanyId(), groupId, objectEntry,
					objectDefinition, serviceContext),
				objectEntry.getDefaultLanguageId(), values, serviceContext);

		return _toObjectEntry(
			dtoConverterContext, objectDefinition,
			_addOrUpdateNestedObjectEntries(
				dtoConverterContext, objectDefinition, objectEntry,
				_getObjectRelationships(objectDefinition, objectEntry), false,
				scopeKey, serviceBuilderObjectEntry),
			null);
	}

	private com.liferay.object.model.ObjectEntry
			_addOrUpdateNestedObjectEntries(
				DTOConverterContext dtoConverterContext,
				ObjectDefinition objectDefinition, ObjectEntry objectEntry,
				Map<String, ObjectRelationship> objectRelationships,
				boolean partialUpdate, String scopeKey,
				com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry)
		throws Exception {

		if (objectRelationships.isEmpty()) {
			return serviceBuilderObjectEntry;
		}

		if (ObjectEntryThreadLocal.getMissingObjectEntryIds() != null) {
			return _doAddOrUpdateNestedObjectEntries(
				dtoConverterContext, objectDefinition, objectEntry,
				objectRelationships, partialUpdate, scopeKey,
				serviceBuilderObjectEntry);
		}

		List<Long> missingObjectEntryIds = new ArrayList<>();

		try (SafeCloseable safeCloseable =
				ObjectEntryThreadLocal.
					setMissingObjectEntryIdsWithSafeCloseable(
						missingObjectEntryIds)) {

			serviceBuilderObjectEntry = _doAddOrUpdateNestedObjectEntries(
				dtoConverterContext, objectDefinition, objectEntry,
				objectRelationships, partialUpdate, scopeKey,
				serviceBuilderObjectEntry);
		}

		try (SafeCloseable safeCloseable =
				ObjectEntryThreadLocal.
					setSkipRootObjectEntryVersionWithSafeCloseable(true)) {

			for (long missingObjectEntryId : missingObjectEntryIds) {
				_objectEntryService.deleteObjectEntry(missingObjectEntryId);
			}
		}

		if (!ObjectEntryThreadLocal.isSkipRootObjectEntryVersion()) {
			objectEntryLocalService.updateLatestRootObjectEntryVersion(
				dtoConverterContext.getUserId(),
				serviceBuilderObjectEntry.getObjectEntryId());
		}

		if (missingObjectEntryIds.isEmpty()) {
			return serviceBuilderObjectEntry;
		}

		return objectEntryLocalService.getObjectEntry(
			serviceBuilderObjectEntry.getPrimaryKey());
	}

	private ObjectEntry _addOrUpdateNestedObjectEntry(
			DTOConverterContext dtoConverterContext,
			boolean hasRelationshipObjectField, ObjectEntry nestedObjectEntry,
			ObjectDefinition objectDefinition,
			ObjectEntryManager objectEntryManager,
			ObjectRelationship objectRelationship, boolean partialUpdate,
			ObjectDefinition relatedObjectDefinition, String scopeKey,
			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry)
		throws Exception {

		if (hasRelationshipObjectField) {
			Map<String, Object> nestedObjectEntryProperties =
				nestedObjectEntry.getProperties();

			nestedObjectEntryProperties.put(
				ObjectRelationshipUtil.getObjectRelationshipFieldName(
					objectDefinition, objectRelationship.getName()),
				serviceBuilderObjectEntry.getPrimaryKey());
		}

		long groupId = 0;
		String nestedScopeKey = scopeKey;

		if (!Objects.equals(
				relatedObjectDefinition.getScope(),
				ObjectDefinitionConstants.SCOPE_COMPANY)) {

			if (Objects.equals(
					objectDefinition.getScope(),
					ObjectDefinitionConstants.SCOPE_COMPANY)) {

				nestedScopeKey = MapUtil.getString(
					nestedObjectEntry.getProperties(), "scopeKey", null);

				groupId = getGroupId(relatedObjectDefinition, nestedScopeKey);
			}
			else {
				groupId = serviceBuilderObjectEntry.getGroupId();
			}
		}

		// Root model check must precede lazy reference check

		if (objectRelationship.isEdge()) {
			com.liferay.object.model.ObjectEntry
				nestedServiceBuilderObjectEntry =
					_objectEntryService.fetchObjectEntry(
						nestedObjectEntry.getExternalReferenceCode(), groupId,
						relatedObjectDefinition.getObjectDefinitionId());

			try (SafeCloseable safeCloseable =
					ObjectEntryThreadLocal.
						setSkipRootObjectEntryVersionWithSafeCloseable(true)) {

				if (nestedServiceBuilderObjectEntry == null) {
					nestedObjectEntry = addRelatedObjectEntry(
						dtoConverterContext,
						serviceBuilderObjectEntry.getExternalReferenceCode(),
						nestedObjectEntry, objectRelationship, nestedScopeKey);
				}
				else {
					nestedObjectEntry = _updateRelatedObjectEntry(
						dtoConverterContext,
						nestedObjectEntry.getExternalReferenceCode(),
						nestedObjectEntry, objectRelationship,
						serviceBuilderObjectEntry.getExternalReferenceCode(),
						partialUpdate, nestedScopeKey);
				}
			}
		}
		else if (LazyReferencingThreadLocal.isEnabled()) {
			nestedObjectEntry = _toObjectEntry(
				dtoConverterContext, relatedObjectDefinition,
				_objectEntryService.getOrAddEmptyObjectEntry(
					nestedObjectEntry.getExternalReferenceCode(), groupId,
					relatedObjectDefinition.getObjectDefinitionId()),
				null);
		}
		else {
			com.liferay.object.model.ObjectEntry
				nestedServiceBuilderObjectEntry = null;

			if (partialUpdate) {
				nestedServiceBuilderObjectEntry =
					_objectEntryService.fetchObjectEntry(
						nestedObjectEntry.getExternalReferenceCode(), groupId,
						relatedObjectDefinition.getObjectDefinitionId());
			}

			if (nestedServiceBuilderObjectEntry == null) {
				nestedObjectEntry = objectEntryManager.updateObjectEntry(
					objectDefinition.getCompanyId(), dtoConverterContext,
					nestedObjectEntry.getExternalReferenceCode(),
					relatedObjectDefinition, nestedObjectEntry, nestedScopeKey);
			}
			else {
				nestedObjectEntry = _updateObjectEntry(
					0L, dtoConverterContext, relatedObjectDefinition,
					nestedObjectEntry,
					nestedServiceBuilderObjectEntry.getObjectEntryId(), true,
					true);
			}
		}

		if (!hasRelationshipObjectField) {
			_relateNestedObjectEntry(
				objectDefinition, objectRelationship,
				serviceBuilderObjectEntry.getPrimaryKey(),
				nestedObjectEntry.getId(),
				ServiceContextUtil.createServiceContext(
					objectDefinition.getCompanyId(),
					relatedObjectDefinition.isEnableCategorization(), groupId,
					nestedObjectEntry, dtoConverterContext.getUserId()));
		}

		return nestedObjectEntry;
	}

	private long _addOrUpdateNestedSystemObjectEntry(
			DTOConverterContext dtoConverterContext,
			Map<String, Object> nestedObjectEntry,
			ObjectDefinition relatedObjectDefinition,
			SystemObjectDefinitionManager systemObjectDefinitionManager)
		throws Exception {

		try {
			return systemObjectDefinitionManager.upsertBaseModel(
				String.valueOf(nestedObjectEntry.get("externalReferenceCode")),
				relatedObjectDefinition.getCompanyId(),
				dtoConverterContext.getUser(), nestedObjectEntry);
		}
		catch (PortalException portalException) {
			if (!LazyReferencingThreadLocal.isEnabled()) {
				throw portalException;
			}

			BaseModel<?> baseModel =
				systemObjectDefinitionManager.getOrAddEmptyBaseModel(
					String.valueOf(
						nestedObjectEntry.get("externalReferenceCode")),
					dtoConverterContext.getUser());

			return (long)baseModel.getPrimaryKeyObj();
		}
	}

	private ObjectEntry _addRelatedObjectEntry(
			DTOConverterContext dtoConverterContext, ObjectEntry objectEntry,
			long objectEntryId, ObjectRelationship objectRelationship,
			String scopeKey)
		throws Exception {

		if (!objectRelationship.isEdge()) {
			throw new UnsupportedOperationException();
		}

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				objectRelationship.getObjectDefinitionId2());

		long groupId = getGroupId(objectDefinition, scopeKey);

		ObjectField objectField = _objectFieldLocalService.getObjectField(
			objectRelationship.getObjectFieldId2());

		Map<String, Object> properties = objectEntry.getProperties();

		properties.put(objectField.getName(), objectEntryId);

		ServiceContext serviceContext = _createServiceContext(
			dtoConverterContext, objectDefinition, objectEntry, scopeKey);

		return _toObjectEntry(
			dtoConverterContext, objectDefinition,
			_addOrUpdateNestedObjectEntries(
				dtoConverterContext, objectDefinition, objectEntry,
				_getObjectRelationships(objectDefinition, objectEntry), false,
				scopeKey,
				_objectEntryService.addObjectEntry(
					groupId, objectDefinition.getObjectDefinitionId(),
					GetterUtil.getLong(objectEntry.getObjectEntryFolderId()),
					objectEntry.getDefaultLanguageId(),
					_toObjectValues(
						objectField.getObjectFieldId(),
						dtoConverterContext.getLocale(), objectDefinition,
						objectEntry, scopeKey, serviceContext),
					serviceContext)),
			_objectEntryService.fetchObjectEntry(objectEntryId));
	}

	private void _checkAddDocumentPermission(
			long groupId, ObjectDefinition objectDefinition, String scopeKey,
			ServiceContext serviceContext)
		throws Exception {

		if (groupId == getGroupId(objectDefinition, scopeKey, true)) {
			return;
		}

		_dlPortletResourcePermission.check(
			permissionCheckerFactory.create(
				userLocalService.getUser(serviceContext.getUserId())),
			groupId, ActionKeys.ADD_DOCUMENT);
	}

	private void _checkAllowStandaloneObjectEntry(
			ObjectDefinition objectDefinition, Map<String, Serializable> values)
		throws Exception {

		if (objectDefinition.isAllowStandaloneObjectEntry() ||
			!objectDefinition.isRootDescendantNode()) {

			return;
		}

		for (ObjectRelationship objectRelationship :
				_objectRelationshipLocalService.
					getObjectRelationshipsByObjectDefinitionId2(
						objectDefinition.getObjectDefinitionId(), true)) {

			ObjectField objectField = _objectFieldLocalService.getObjectField(
				objectRelationship.getObjectFieldId2());

			if (MapUtil.getLong(values, objectField.getName()) != 0) {
				return;
			}
		}

		throw new ObjectEntryValuesException.NotAllowedStandaloneObjectEntry(
			objectDefinition.getShortName());
	}

	private void _checkApprovedObjectEntry(
			boolean preferApproved,
			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry)
		throws Exception {

		if (!preferApproved) {
			if (!serviceBuilderObjectEntry.isTypeDraft()) {
				_checkHeadObjectEntry(serviceBuilderObjectEntry);
			}

			return;
		}

		if (serviceBuilderObjectEntry.isApproved()) {
			return;
		}

		throw new NoSuchObjectEntryException();
	}

	private void _checkHeadObjectEntry(
			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry)
		throws Exception {

		if (serviceBuilderObjectEntry.isHead()) {
			return;
		}

		throw new NoSuchObjectEntryException();
	}

	private void _checkObjectEntryObjectDefinitionId(
			ObjectDefinition objectDefinition,
			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry)
		throws Exception {

		if (objectDefinition.getObjectDefinitionId() !=
				serviceBuilderObjectEntry.getObjectDefinitionId()) {

			throw new NoSuchObjectEntryException();
		}
	}

	private void _checkObjectEntryStatus(
			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry)
		throws Exception {

		if (serviceBuilderObjectEntry.isInTrash()) {
			throw new NoSuchObjectEntryException(
				StringBundler.concat(
					"No ObjectEntry exists with the key {objectEntryId=",
					serviceBuilderObjectEntry.getObjectEntryId(), ", status=",
					WorkflowConstants.STATUS_IN_TRASH, "}"));
		}
	}

	private void _checkRootDescendantNode(
			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry,
			boolean skipCheckRootDescendantNode)
		throws Exception {

		if (serviceBuilderObjectEntry.isRootDescendantNode() &&
			!skipCheckRootDescendantNode) {

			throw new NoSuchObjectEntryException(
				StringBundler.concat(
					"No ObjectEntry exists with the key {objectEntryId=",
					serviceBuilderObjectEntry.getObjectEntryId(),
					", rootObjectEntryId=0}"));
		}
	}

	private ServiceContext _createServiceContext(
			DTOConverterContext dtoConverterContext,
			ObjectDefinition objectDefinition, ObjectEntry objectEntry,
			String scopeKey)
		throws Exception {

		ModelPermissions modelPermissions = null;

		if (objectEntry.getPermissions() != null) {
			modelPermissions = ModelPermissionsUtil.toModelPermissions(
				objectDefinition.getCompanyId(), objectEntry.getPermissions(),
				objectDefinition.getClassName(), _roleLocalService);
		}

		List<ObjectEntryComment> objectEntryComments = null;

		SystemProperties systemProperties = objectEntry.getSystemProperties();

		if ((systemProperties != null) &&
			(systemProperties.getComments() != null) &&
			(Objects.equals(
				objectDefinition.getScope(),
				ObjectDefinitionConstants.SCOPE_SITE) ||
			 FeatureFlagManagerUtil.isEnabled(
				 objectDefinition.getCompanyId(), "LPD-43996"))) {

			objectEntryComments = TransformUtil.transformToList(
				systemProperties.getComments(),
				comment -> new ObjectEntryComment(
					comment.getExternalReferenceCode(),
					comment.getParentCommentExternalReferenceCode(),
					comment.getText()));
		}

		return ServiceContextUtil.createServiceContext(
			objectDefinition.getCompanyId(),
			objectDefinition.isEnableCategorization(),
			objectDefinition.isEnableFriendlyURLCustomization(),
			getGroupId(objectDefinition, scopeKey),
			dtoConverterContext.getLocale(), modelPermissions, objectEntry,
			objectEntryComments, dtoConverterContext.getUserId());
	}

	private byte[] _decode(String fileBase64) {
		try {
			return Base64.decode(fileBase64);
		}
		catch (Exception exception) {
			throw new IllegalArgumentException(
				"Unable to decode Base64 file", exception);
		}
	}

	private void _deleteObjectEntry(
			ObjectDefinition objectDefinition,
			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry)
		throws Exception {

		if (!serviceBuilderObjectEntry.isTypeDraft()) {
			_checkHeadObjectEntry(serviceBuilderObjectEntry);
		}

		_checkObjectEntryObjectDefinitionId(
			objectDefinition, serviceBuilderObjectEntry);
		_checkRootDescendantNode(serviceBuilderObjectEntry, false);

		DepotEntry depotEntry = _depotEntryLocalService.fetchGroupDepotEntry(
			serviceBuilderObjectEntry.getGroupId());

		if ((depotEntry != null) && !serviceBuilderObjectEntry.isTypeDraft() &&
			_trashHelper.isTrashEnabled(
				serviceBuilderObjectEntry.getGroupId()) &&
			(serviceBuilderObjectEntry.getStatus() !=
				WorkflowConstants.STATUS_IN_TRASH)) {

			_objectEntryService.moveObjectEntryToTrash(
				serviceBuilderObjectEntry,
				ServiceContextUtil.createServiceContext(
					serviceBuilderObjectEntry.getObjectEntryId()));
		}
		else {
			_objectEntryService.deleteObjectEntry(
				serviceBuilderObjectEntry.getObjectEntryId());
		}
	}

	private void _deleteRelateObjectEntry(
			ObjectDefinition objectDefinition,
			ObjectRelationship objectRelationship,
			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry,
			long parentObjectEntryId)
		throws Exception {

		_checkHeadObjectEntry(serviceBuilderObjectEntry);
		_checkObjectEntryObjectDefinitionId(
			objectDefinition, serviceBuilderObjectEntry);

		ObjectField objectField = _objectFieldLocalService.getObjectField(
			objectRelationship.getObjectFieldId2());

		if (!Objects.equals(
				MapUtil.getLong(
					serviceBuilderObjectEntry.getValues(),
					objectField.getName()),
				parentObjectEntryId)) {

			throw new NoSuchObjectEntryException(
				StringBundler.concat(
					"No ObjectEntry exists with the key {",
					objectField.getName(), "=", parentObjectEntryId,
					", objectEntryId=",
					serviceBuilderObjectEntry.getObjectEntryId(), "}"));
		}

		_objectEntryService.deleteObjectEntry(
			serviceBuilderObjectEntry.getObjectEntryId());
	}

	private void _disassociateRelatedModels(
			ObjectDefinition objectDefinition,
			ObjectRelationship objectRelationship, long primaryKey1,
			long[] primaryKeys2, ObjectDefinition relatedObjectDefinition,
			long userId)
		throws Exception {

		if (ArrayUtil.isEmpty(primaryKeys2)) {
			return;
		}

		ObjectRelatedModelsProvider<?> objectRelatedModelsProvider = null;

		if (_hasRelationshipObjectField(
				relatedObjectDefinition, objectRelationship,
				objectDefinition)) {

			objectRelatedModelsProvider =
				_objectRelatedModelsProviderRegistry.
					getObjectRelatedModelsProvider(
						objectDefinition.getClassName(),
						objectDefinition.getCompanyId(),
						objectRelationship.getType());

			objectRelatedModelsProvider.disassociateRelatedModels(
				userId, objectRelationship.getObjectRelationshipId(),
				primaryKeys2[0], primaryKey1);
		}
		else {
			objectRelatedModelsProvider =
				_objectRelatedModelsProviderRegistry.
					getObjectRelatedModelsProvider(
						relatedObjectDefinition.getClassName(),
						relatedObjectDefinition.getCompanyId(),
						objectRelationship.getType());

			if ((objectRelationship.getObjectDefinitionId1() !=
					objectDefinition.getObjectDefinitionId()) &&
				Objects.equals(
					ObjectRelationshipConstants.TYPE_MANY_TO_MANY,
					objectRelationship.getType())) {

				objectRelationship =
					_objectRelationshipLocalService.getObjectRelationship(
						objectDefinition.getObjectDefinitionId(),
						objectRelationship.getName());
			}

			for (long primaryKey2 : primaryKeys2) {
				objectRelatedModelsProvider.disassociateRelatedModels(
					userId, objectRelationship.getObjectRelationshipId(),
					primaryKey1, primaryKey2);
			}
		}
	}

	private com.liferay.object.model.ObjectEntry
			_doAddOrUpdateNestedObjectEntries(
				DTOConverterContext dtoConverterContext,
				ObjectDefinition objectDefinition, ObjectEntry objectEntry,
				Map<String, ObjectRelationship> objectRelationships,
				boolean partialUpdate, String scopeKey,
				com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry)
		throws Exception {

		Map<String, Object> properties = objectEntry.getProperties();

		for (Map.Entry<String, ObjectRelationship> entry :
				objectRelationships.entrySet()) {

			ObjectRelationship objectRelationship = objectRelationships.get(
				entry.getKey());

			ObjectDefinition relatedObjectDefinition =
				_getRelatedObjectDefinition(
					objectDefinition, objectRelationship);

			ObjectRelationshipElementsParser objectRelationshipElementsParser =
				_objectRelationshipElementsParserRegistry.
					getObjectRelationshipElementsParser(
						relatedObjectDefinition.getClassName(),
						relatedObjectDefinition.getCompanyId(),
						objectRelationship.getType());

			List<?> nestedObjectEntries =
				objectRelationshipElementsParser.parse(
					objectRelationship, properties.get(entry.getKey()));

			if (Objects.equals(
					objectRelationship.getType(),
					ObjectRelationshipConstants.TYPE_ONE_TO_ONE)) {

				_disassociateRelatedModels(
					objectDefinition, objectRelationship,
					serviceBuilderObjectEntry.getPrimaryKey(),
					_getMissingPrimaryKeys(
						_getExternalReferenceCodes(
							nestedObjectEntries, relatedObjectDefinition),
						objectDefinition, objectRelationship,
						relatedObjectDefinition, serviceBuilderObjectEntry),
					relatedObjectDefinition, dtoConverterContext.getUserId());
			}

			List<String> nestedExternalReferenceCodes = new ArrayList<>();

			boolean hasRelationshipObjectField = _hasRelationshipObjectField(
				objectDefinition, objectRelationship, relatedObjectDefinition);

			if (relatedObjectDefinition.isUnmodifiableSystemObject()) {
				SystemObjectDefinitionManager systemObjectDefinitionManager =
					_systemObjectDefinitionManagerRegistry.
						getSystemObjectDefinitionManager(
							relatedObjectDefinition.getName());

				for (Object item : nestedObjectEntries) {
					long nestedObjectEntryId =
						_addOrUpdateNestedSystemObjectEntry(
							dtoConverterContext, (Map<String, Object>)item,
							relatedObjectDefinition,
							systemObjectDefinitionManager);

					_relateNestedObjectEntry(
						objectDefinition, objectRelationship,
						serviceBuilderObjectEntry.getPrimaryKey(),
						nestedObjectEntryId, new ServiceContext());

					nestedExternalReferenceCodes.add(
						systemObjectDefinitionManager.
							getBaseModelExternalReferenceCode(
								nestedObjectEntryId));
				}
			}
			else {
				ObjectEntryManager objectEntryManager =
					_objectEntryManagerRegistry.getObjectEntryManager(
						objectDefinition.getCompanyId(),
						relatedObjectDefinition.getStorageType());

				for (Object item : nestedObjectEntries) {
					ObjectEntry nestedObjectEntry =
						_addOrUpdateNestedObjectEntry(
							dtoConverterContext, hasRelationshipObjectField,
							(ObjectEntry)item, objectDefinition,
							objectEntryManager, objectRelationship,
							partialUpdate, relatedObjectDefinition, scopeKey,
							serviceBuilderObjectEntry);

					nestedExternalReferenceCodes.add(
						nestedObjectEntry.getExternalReferenceCode());
				}
			}

			long[] missingPrimaryKeys = _getMissingPrimaryKeys(
				nestedExternalReferenceCodes, objectDefinition,
				objectRelationship, relatedObjectDefinition,
				serviceBuilderObjectEntry);

			if (objectRelationship.isEdge() && hasRelationshipObjectField) {
				for (long objectEntryId : missingPrimaryKeys) {
					ObjectEntryThreadLocal.addMissingObjectEntryId(
						objectEntryId);
				}
			}
			else {
				_disassociateRelatedModels(
					objectDefinition, objectRelationship,
					serviceBuilderObjectEntry.getPrimaryKey(),
					missingPrimaryKeys, relatedObjectDefinition,
					dtoConverterContext.getUserId());
			}

			if (!properties.containsKey(entry.getKey())) {
				continue;
			}

			NestedFieldsSupplier.addNestedField(entry.getKey());
		}

		return objectEntryLocalService.getObjectEntry(
			serviceBuilderObjectEntry.getPrimaryKey());
	}

	private void _executeObjectAction(
			DTOConverterContext dtoConverterContext, String objectActionName,
			ObjectDefinition objectDefinition,
			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry)
		throws Exception {

		_objectEntryService.checkModelResourcePermission(
			serviceBuilderObjectEntry, objectActionName);

		_objectActionEngine.executeObjectAction(
			objectActionName, ObjectActionTriggerConstants.KEY_STANDALONE,
			objectDefinition.getObjectDefinitionId(),
			JSONUtil.put(
				"classPK", serviceBuilderObjectEntry.getObjectEntryId()
			).put(
				"objectEntry",
				HashMapBuilder.putAll(
					serviceBuilderObjectEntry.getModelAttributes()
				).put(
					"values", serviceBuilderObjectEntry.getValues()
				).build()
			).put(
				"objectEntryDTO" + objectDefinition.getShortName(),
				() -> {
					dtoConverterContext.setAttribute(
						"addActions", Boolean.FALSE);

					JSONObject jsonObject = _jsonFactory.createJSONObject(
						_jsonFactory.looseSerializeDeep(
							_toObjectEntry(
								dtoConverterContext, objectDefinition,
								serviceBuilderObjectEntry, null)));

					return jsonObject.toMap();
				}
			),
			dtoConverterContext.getUserId());
	}

	private com.liferay.portal.kernel.repository.model.FileEntry
			_fetchServiceBuilderFileEntry(
				FileEntry fileEntry, ObjectDefinition objectDefinition,
				String scopeKey)
		throws Exception {

		if (Validator.isNotNull(fileEntry.getExternalReferenceCode())) {
			return _dlAppService.fetchFileEntryByExternalReferenceCode(
				fileEntry.getExternalReferenceCode(),
				_getFileEntryGroupId(
					_getGroupExternalReferenceCode(fileEntry), objectDefinition,
					scopeKey));
		}

		if (fileEntry.getId() != null) {
			return _dlAppService.fetchFileEntry(fileEntry.getId());
		}

		return null;
	}

	private String _getDateString(Date date) {
		if (date == null) {
			return StringPool.BLANK;
		}

		return DateUtil.getDate(date, "yyyy-MM-dd HH:mm", LocaleUtil.US);
	}

	private int _getEndPosition(Pagination pagination) {
		if (pagination != null) {
			return pagination.getEndPosition();
		}

		return QueryUtil.ALL_POS;
	}

	private List<String> _getExternalReferenceCodes(
		List<?> nestedObjectEntries, ObjectDefinition relatedObjectDefinition) {

		if (relatedObjectDefinition.isUnmodifiableSystemObject()) {
			return TransformUtil.transform(
				nestedObjectEntries,
				nestedObjectEntry -> MapUtil.getString(
					(Map<String, Object>)nestedObjectEntry,
					"externalReferenceCode"));
		}

		return TransformUtil.transform(
			nestedObjectEntries,
			nestedObjectEntry -> {
				ObjectEntry objectEntry = (ObjectEntry)nestedObjectEntry;

				return objectEntry.getExternalReferenceCode();
			});
	}

	private List<Facet> _getFacets(
			Aggregation aggregation,
			UnsafeFunction<String, Map<Object, Long>, Exception> unsafeFunction)
		throws Exception {

		List<Facet> facets = new ArrayList<>();

		if ((aggregation == null) ||
			(aggregation.getAggregationTerms() == null)) {

			return facets;
		}

		Map<String, String> aggregationTerms =
			aggregation.getAggregationTerms();

		for (Map.Entry<String, String> entry1 : aggregationTerms.entrySet()) {
			List<Facet.FacetValue> facetValues = new ArrayList<>();

			Map<Object, Long> aggregationCounts = unsafeFunction.apply(
				entry1.getKey());

			for (Map.Entry<Object, Long> entry2 :
					aggregationCounts.entrySet()) {

				Long value = entry2.getValue();

				facetValues.add(
					new Facet.FacetValue(
						value.intValue(), String.valueOf(entry2.getKey())));
			}

			facets.add(new Facet(entry1.getKey(), facetValues));
		}

		return facets;
	}

	private long _getFileEntryGroupId(
			String groupExternalReferenceCode,
			ObjectDefinition objectDefinition, String scopeKey)
		throws Exception {

		if (Validator.isNotNull(groupExternalReferenceCode)) {
			Group group = groupLocalService.fetchGroupByExternalReferenceCode(
				groupExternalReferenceCode, objectDefinition.getCompanyId());

			if (group != null) {
				return group.getGroupId();
			}
		}

		return getGroupId(objectDefinition, scopeKey, true);
	}

	private String _getGroupExternalReferenceCode(FileEntry fileEntry) {
		Scope scope = fileEntry.getScope();

		if (scope != null) {
			return scope.getExternalReferenceCode();
		}

		return null;
	}

	private Long[] _getGroupIds(
			long groupId, ObjectDefinition objectDefinition,
			ObjectScopeProvider objectScopeProvider)
		throws Exception {

		List<Long> groupIdsList = new ArrayList<>();

		if (objectScopeProvider.isValidGroupId(groupId)) {
			groupIdsList.add(groupId);
		}

		if (StringUtil.equals(
				objectDefinition.getScope(),
				ObjectDefinitionConstants.SCOPE_DEPOT)) {

			groupIdsList.addAll(
				TransformUtil.transform(
					_depotEntryLocalService.getGroupConnectedDepotEntries(
						groupId, DepotConstants.TYPE_ANY, QueryUtil.ALL_POS,
						QueryUtil.ALL_POS),
					DepotEntryModel::getGroupId));
		}

		if (objectScopeProvider.isGroupAware() &&
			ListUtil.isEmpty(groupIdsList)) {

			throw new NoSuchGroupException();
		}

		return groupIdsList.toArray(new Long[0]);
	}

	private long[] _getMissingPrimaryKeys(
			List<String> nestedExternalReferenceCodes,
			ObjectDefinition objectDefinition,
			ObjectRelationship objectRelationship,
			ObjectDefinition relatedObjectDefinition,
			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry)
		throws Exception {

		return TransformUtil.transformToLongArray(
			_getRelatedModels(
				objectDefinition, objectRelationship,
				serviceBuilderObjectEntry.getPrimaryKey(),
				relatedObjectDefinition),
			relatedModel -> {
				ExternalReferenceCodeModel externalReferenceCodeModel =
					(ExternalReferenceCodeModel)relatedModel;

				if (nestedExternalReferenceCodes.contains(
						externalReferenceCodeModel.
							getExternalReferenceCode())) {

					return null;
				}

				return relatedModel.getPrimaryKeyObj();
			});
	}

	private Map<String, Object> _getNestedObjectEntriesProperties(
		long objectDefinitionId, Map<String, Object> properties) {

		Map<String, Object> nestedObjectEntriesProperties = new HashMap<>();

		for (ObjectRelationship objectRelationship :
				_objectRelationshipLocalService.getObjectRelationships(
					objectDefinitionId, true)) {

			Object value = properties.get(objectRelationship.getName());

			if (!(value instanceof Object[])) {
				continue;
			}

			nestedObjectEntriesProperties.put(
				objectRelationship.getName(),
				TransformUtil.transformToList(
					(Object[])value,
					nestedObjectEntryProperties ->
						_getNestedObjectEntryProperties(
							(Map<String, Object>)nestedObjectEntryProperties,
							objectRelationship.getObjectDefinitionId2())));
		}

		return nestedObjectEntriesProperties;
	}

	private Map<String, Object> _getNestedObjectEntryProperties(
		Map<String, Object> nestedObjectEntryProperties,
		long objectDefinitionId) {

		Map<String, Object> properties =
			(Map<String, Object>)nestedObjectEntryProperties.get("properties");

		for (ObjectRelationship objectRelationship :
				_objectRelationshipLocalService.getObjectRelationships(
					objectDefinitionId, false)) {

			properties.remove(objectRelationship.getName());
		}

		_removeReadOnlyProperties(objectDefinitionId, properties);

		properties.put(
			"externalReferenceCode",
			nestedObjectEntryProperties.get("externalReferenceCode"));
		properties.putAll(
			_getNestedObjectEntriesProperties(objectDefinitionId, properties));

		return properties;
	}

	private String _getNewValue(
			long groupId, ObjectDefinition objectDefinition,
			ObjectField objectField, String value)
		throws Exception {

		Table<?> table = _objectFieldLocalService.getTable(
			objectDefinition.getObjectDefinitionId(), objectField.getName());

		Column<?, String> objectFieldColumn =
			(Column<?, String>)table.getColumn(objectField.getDBColumnName());

		return UniqueUtil.getUniqueValue(
			"copy",
			uniqueValue -> {
				long count = objectEntryLocalService.getValuesListCount(
					new Long[] {groupId}, objectDefinition.getCompanyId(),
					objectDefinition.getUserId(),
					objectDefinition.getObjectDefinitionId(),
					objectFieldColumn.eq(uniqueValue), false, null);

				if (count == 0) {
					return true;
				}

				return false;
			},
			value);
	}

	private List<ObjectEntry> _getObjectEntries(
		DTOConverterContext dtoConverterContext,
		ObjectDefinition objectDefinition,
		Collection<com.liferay.object.model.ObjectEntry>
			serviceBuilderObjectEntries) {

		long classNameId = _classNameLocalService.getClassNameId(
			objectDefinition.getClassName());
		long[] objectEntryIds = TransformUtil.transformToLongArray(
			serviceBuilderObjectEntries,
			com.liferay.object.model.ObjectEntry::getObjectEntryId);

		dtoConverterContext.setAttribute(
			"assetCategorizationLoader",
			new AssetCategorizationLoader(
				_assetCategoryLocalService,
				_assetEntryAssetCategoryRelLocalService,
				_assetEntryLocalService, _assetTagLocalService,
				_assetVocabularyLocalService, classNameId,
				objectDefinition.getCompanyId(), objectEntryIds));
		dtoConverterContext.setAttribute(
			"friendlyURLEntryUrlTitlesLoader",
			new FriendlyURLEntryUrlTitlesLoader(
				classNameId, _friendlyURLEntryLocalService, objectEntryIds));

		dtoConverterContext.setAttribute(
			"usersLoader",
			new UsersLoader(
				TransformUtil.transformToLongArray(
					serviceBuilderObjectEntries,
					com.liferay.object.model.ObjectEntry::getUserId),
				_userLocalService));

		try {
			return TransformUtil.transform(
				serviceBuilderObjectEntries,
				serviceBuilderObjectEntry -> _getObjectEntry(
					dtoConverterContext, objectDefinition,
					serviceBuilderObjectEntry));
		}
		finally {
			dtoConverterContext.removeAttribute("assetCategorizationLoader");
			dtoConverterContext.removeAttribute(
				"friendlyURLEntryUrlTitlesLoader");
			dtoConverterContext.removeAttribute("usersLoader");
		}
	}

	private ObjectEntry _getObjectEntry(
			DTOConverterContext dtoConverterContext,
			ObjectDefinition objectDefinition,
			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry)
		throws Exception {

		_checkApprovedObjectEntry(
			GetterUtil.getBoolean(
				dtoConverterContext.getAttribute("preferApproved")),
			serviceBuilderObjectEntry);
		_checkObjectEntryObjectDefinitionId(
			objectDefinition, serviceBuilderObjectEntry);
		_checkRootDescendantNode(serviceBuilderObjectEntry, false);

		_setLatestApprovedObjectEntryVersionAttribute(
			dtoConverterContext, objectDefinition, serviceBuilderObjectEntry);

		try {
			return _toObjectEntry(
				dtoConverterContext, objectDefinition,
				serviceBuilderObjectEntry, null);
		}
		finally {
			dtoConverterContext.removeAttribute(
				"latestApprovedObjectEntryVersion");
		}
	}

	private ObjectEntry _getObjectEntryByVersion(
			DTOConverterContext dtoConverterContext,
			String externalReferenceCode, ObjectDefinition objectDefinition,
			String scopeKey, int version)
		throws Exception {

		ObjectEntry objectEntry = getObjectEntry(
			objectDefinition.getCompanyId(), dtoConverterContext,
			externalReferenceCode, objectDefinition, scopeKey);

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryService.getObjectEntry(objectEntry.getId());

		return _objectEntryDTOConverter.toDTO(
			_getObjectEntryVersionDTOConverterContext(
				dtoConverterContext, objectDefinition,
				_objectEntryVersionService.getObjectEntryVersion(
					objectEntry.getId(), version),
				serviceBuilderObjectEntry),
			serviceBuilderObjectEntry);
	}

	private String _getObjectEntryFolderExternalReferenceCode(
		long groupId, ObjectDefinition objectDefinition) {

		if ((groupId == 0) ||
			!StringUtil.equals(
				objectDefinition.getScope(),
				ObjectDefinitionConstants.SCOPE_DEPOT)) {

			return null;
		}

		Group group = _groupLocalService.fetchGroup(groupId);

		if ((group == null) || !group.isDepot()) {
			return null;
		}

		DepotEntry depotEntry = _depotEntryLocalService.fetchGroupDepotEntry(
			groupId);

		if ((depotEntry == null) ||
			(depotEntry.getType() != DepotConstants.TYPE_SPACE)) {

			return null;
		}

		ObjectFolder objectFolder = objectDefinition.getObjectFolder();

		if ((objectFolder != null) &&
			Objects.equals(
				objectFolder.getExternalReferenceCode(),
				ObjectFolderConstants.EXTERNAL_REFERENCE_CODE_FILE_TYPES)) {

			return ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_FILES;
		}

		return ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS;
	}

	private long _getObjectEntryFolderId(
			long companyId, long groupId, ObjectEntry objectEntry,
			ObjectDefinition objectDefinition, ServiceContext serviceContext)
		throws Exception {

		String objectEntryFolderExternalReferenceCode =
			objectEntry.getObjectEntryFolderExternalReferenceCode();

		if (Validator.isNull(objectEntryFolderExternalReferenceCode)) {
			long objectEntryFolderId = GetterUtil.getLong(
				objectEntry.getObjectEntryFolderId());

			if (objectEntryFolderId != 0) {
				return objectEntryFolderId;
			}

			objectEntryFolderExternalReferenceCode =
				_getObjectEntryFolderExternalReferenceCode(
					groupId, objectDefinition);

			if (Validator.isNull(objectEntryFolderExternalReferenceCode)) {
				return objectEntryFolderId;
			}
		}

		ObjectEntryFolder objectEntryFolder =
			_objectEntryFolderLocalService.
				fetchObjectEntryFolderByExternalReferenceCode(
					objectEntryFolderExternalReferenceCode, groupId, companyId);

		if (objectEntryFolder == null) {
			objectEntryFolder =
				_objectEntryFolderService.getOrAddEmptyObjectEntryFolder(
					objectEntryFolderExternalReferenceCode, groupId, companyId,
					serviceContext);
		}

		return objectEntryFolder.getObjectEntryFolderId();
	}

	private DTOConverterContext _getObjectEntryVersionDTOConverterContext(
			DTOConverterContext dtoConverterContext,
			ObjectDefinition objectDefinition,
			ObjectEntryVersion objectEntryVersion,
			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry)
		throws Exception {

		Map<String, Map<String, String>> actions = GetterUtil.getObject(
			dtoConverterContext.getActions(), Collections::emptyMap);

		if (GetterUtil.getBoolean(
				dtoConverterContext.getAttribute("addActions"), true)) {

			boolean latestObjectEntryVersion =
				_objectEntryVersionLocalService.isLatestObjectEntryVersion(
					serviceBuilderObjectEntry.getObjectEntryId(),
					objectEntryVersion.getVersion());
			Map<String, String> templateParameterMap = HashMapBuilder.put(
				"version", String.valueOf(objectEntryVersion.getVersion())
			).build();

			actions = HashMapBuilder.create(
				actions
			).<String, Map<String, String>>put(
				"addToLaunch",
				() -> {
					if (!FeatureFlagManagerUtil.isEnabled(
							serviceBuilderObjectEntry.getCompanyId(),
							"LPD-72278") ||
						!objectEntryVersion.isApproved()) {

						return null;
					}

					return _addAction(
						ActionKeys.UPDATE,
						new String[] {
							"getByExternalReferenceCodeByVersion",
							"getScopeScopeKeyByExternalReferenceCodeByVersion"
						},
						_objectEntryService.getModelResourcePermission(
							serviceBuilderObjectEntry.getObjectDefinitionId()),
						objectDefinition, serviceBuilderObjectEntry,
						templateParameterMap, dtoConverterContext.getUriInfo());
				}
			).put(
				"copy",
				() -> {
					if (!objectEntryVersion.isApproved() &&
						!objectEntryVersion.isDraft()) {

						return null;
					}

					long objectEntryFolderId =
						serviceBuilderObjectEntry.getObjectEntryFolderId();

					if (objectEntryFolderId !=
							ObjectEntryFolderConstants.
								PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT) {

						return ActionUtil.addAction(
							ActionKeys.ADD_ENTRY, ObjectEntryResourceImpl.class,
							objectEntryFolderId,
							"postScopeScopeKeyByExternalReferenceCodeBy" +
								"VersionCopy",
							null, _objectEntryFolderModelResourcePermission,
							HashMapBuilder.put(
								"externalReferenceCode",
								serviceBuilderObjectEntry.
									getExternalReferenceCode()
							).put(
								"scopeKey",
								String.valueOf(
									serviceBuilderObjectEntry.getGroupId())
							).putAll(
								templateParameterMap
							).build(),
							dtoConverterContext.getUriInfo());
					}

					ObjectScopeProvider objectScopeProvider =
						_objectScopeProviderRegistry.getObjectScopeProvider(
							objectDefinition.getScope());

					if (!objectScopeProvider.isGroupAware()) {
						return _addAction(
							ObjectActionKeys.ADD_OBJECT_ENTRY,
							"postByExternalReferenceCodeByVersionCopy",
							objectDefinition, serviceBuilderObjectEntry,
							templateParameterMap,
							dtoConverterContext.getUriInfo());
					}

					return _addAction(
						ObjectActionKeys.ADD_OBJECT_ENTRY,
						"postScopeScopeKeyByExternalReferenceCodeByVersionCopy",
						objectDefinition, serviceBuilderObjectEntry,
						HashMapBuilder.put(
							"scopeKey",
							String.valueOf(
								serviceBuilderObjectEntry.getGroupId())
						).putAll(
							templateParameterMap
						).build(),
						dtoConverterContext.getUriInfo());
				}
			).put(
				"delete",
				() -> {
					if (latestObjectEntryVersion) {
						return null;
					}

					return _addAction(
						ActionKeys.DELETE,
						new String[] {
							"deleteByExternalReferenceCodeByVersion",
							"deleteScopeScopeKeyByExternalReferenceCodeBy" +
								"Version"
						},
						_objectEntryService.getModelResourcePermission(
							serviceBuilderObjectEntry.getObjectDefinitionId()),
						objectDefinition, serviceBuilderObjectEntry,
						templateParameterMap, dtoConverterContext.getUriInfo());
				}
			).put(
				"expire",
				() -> {
					if (objectEntryVersion.isExpired() ||
						objectEntryVersion.isDraft() ||
						objectEntryVersion.isPending()) {

						return null;
					}

					return _addAction(
						ActionKeys.UPDATE,
						new String[] {
							"postByExternalReferenceCodeByVersionExpire",
							"postScopeScopeKeyByExternalReferenceCodeBy" +
								"VersionExpire"
						},
						_objectEntryService.getModelResourcePermission(
							serviceBuilderObjectEntry.getObjectDefinitionId()),
						objectDefinition, serviceBuilderObjectEntry,
						templateParameterMap, dtoConverterContext.getUriInfo());
				}
			).put(
				"get",
				_addAction(
					ActionKeys.VIEW,
					new String[] {
						"getByExternalReferenceCodeByVersion",
						"getScopeScopeKeyByExternalReferenceCodeByVersion"
					},
					_objectEntryService.getModelResourcePermission(
						serviceBuilderObjectEntry.getObjectDefinitionId()),
					objectDefinition, serviceBuilderObjectEntry,
					templateParameterMap, dtoConverterContext.getUriInfo())
			).put(
				"restore",
				() -> {
					if (latestObjectEntryVersion ||
						objectEntryVersion.isExpired()) {

						return null;
					}

					return _addAction(
						ActionKeys.UPDATE,
						new String[] {
							"putByExternalReferenceCodeByVersionRestore",
							"putScopeScopeKeyByExternalReferenceCodeBy" +
								"VersionRestore"
						},
						_objectEntryService.getModelResourcePermission(
							serviceBuilderObjectEntry.getObjectDefinitionId()),
						objectDefinition, serviceBuilderObjectEntry,
						templateParameterMap, dtoConverterContext.getUriInfo());
				}
			).build();
		}

		DefaultDTOConverterContext defaultDTOConverterContext =
			new DefaultDTOConverterContext(
				dtoConverterContext.isAcceptAllLanguages(), actions,
				dtoConverterContext.getDTOConverterRegistry(),
				dtoConverterContext.getHttpServletRequest(),
				serviceBuilderObjectEntry.getObjectEntryId(),
				dtoConverterContext.getLocale(),
				dtoConverterContext.getUriInfo(),
				dtoConverterContext.getUser());

		defaultDTOConverterContext.setAttribute(
			"objectEntryVersion", objectEntryVersion);

		return defaultDTOConverterContext;
	}

	private Map<String, ObjectRelationship> _getObjectRelationships(
			ObjectDefinition objectDefinition, ObjectEntry objectEntry)
		throws Exception {

		Map<String, ObjectRelationship> objectRelationships =
			new LinkedHashMap<>();

		ObjectFieldBag objectFieldBag = objectDefinition.getObjectFieldBag();

		Map<String, Object> properties = objectEntry.getProperties();

		for (String key : properties.keySet()) {
			if (objectFieldBag.getObjectField(key) != null) {
				continue;
			}

			ObjectRelationship objectRelationship =
				_objectRelationshipLocalService.
					fetchObjectRelationshipByObjectDefinitionId(
						objectDefinition.getObjectDefinitionId(), key);

			if (objectRelationship == null) {
				continue;
			}

			objectRelationships.put(key, objectRelationship);
		}

		return objectRelationships;
	}

	private OrderByComparator<ObjectEntryVersion> _getOrderByComparator(
		Sort[] sorts) {

		if (ArrayUtil.isEmpty(sorts)) {
			return null;
		}

		List<Object> columns = new ArrayList<>();

		for (Sort sort : sorts) {
			columns.add(sort.getFieldName());
			columns.add(!sort.isReverse());
		}

		return OrderByComparatorFactoryUtil.create(
			ObjectEntryVersionTable.INSTANCE.getTableName(), columns.toArray());
	}

	private BaseModel<ExternalReferenceCodeModel> _getRelatedModel(
			ObjectRelationship objectRelationship, long primaryKey,
			ObjectDefinition relatedObjectDefinition)
		throws Exception {

		if (relatedObjectDefinition.isUnmodifiableSystemObject()) {
			ObjectRelatedModelsProvider objectRelatedModelsProvider =
				_objectRelatedModelsProviderRegistry.
					getObjectRelatedModelsProvider(
						relatedObjectDefinition.getClassName(),
						relatedObjectDefinition.getCompanyId(),
						objectRelationship.getType());

			return objectRelatedModelsProvider.fetchRelatedModel(
				relatedObjectDefinition.getCompanyId(),
				objectRelationship.getObjectRelationshipId(), primaryKey);
		}

		ObjectRelatedModelsProvider objectRelatedModelsProvider =
			_objectRelatedModelsProviderRegistry.getObjectRelatedModelsProvider(
				relatedObjectDefinition.getClassName(),
				relatedObjectDefinition.getCompanyId(),
				objectRelationship.getType());

		return objectRelatedModelsProvider.fetchRelatedModel(
			GroupThreadLocal.getGroupId(),
			objectRelationship.getObjectRelationshipId(), primaryKey);
	}

	private List<? extends BaseModel<?>> _getRelatedModels(
			ObjectDefinition objectDefinition,
			ObjectRelationship objectRelationship, long primaryKey,
			ObjectDefinition relatedObjectDefinition)
		throws Exception {

		if (_hasRelationshipObjectField(
				relatedObjectDefinition, objectRelationship,
				objectDefinition)) {

			BaseModel<?> baseModel = _getRelatedModel(
				objectRelationship, primaryKey, relatedObjectDefinition);

			if (baseModel == null) {
				return new ArrayList<>();
			}

			return Collections.singletonList(baseModel);
		}

		ObjectRelatedModelsProvider<?> objectRelatedModelsProvider =
			_objectRelatedModelsProviderRegistry.getObjectRelatedModelsProvider(
				relatedObjectDefinition.getClassName(),
				relatedObjectDefinition.getCompanyId(),
				objectRelationship.getType());

		if ((objectRelationship.getObjectDefinitionId1() !=
				objectDefinition.getObjectDefinitionId()) &&
			Objects.equals(
				ObjectRelationshipConstants.TYPE_MANY_TO_MANY,
				objectRelationship.getType())) {

			objectRelationship =
				_objectRelationshipLocalService.getObjectRelationship(
					objectDefinition.getObjectDefinitionId(),
					objectRelationship.getName());
		}

		return objectRelatedModelsProvider.getRelatedModels(
			GroupThreadLocal.getGroupId(),
			objectRelationship.getObjectRelationshipId(), null, false,
			primaryKey, null, -1, -1, null);
	}

	private ObjectDefinition _getRelatedObjectDefinition(
			ObjectDefinition objectDefinition,
			ObjectRelationship objectRelationship)
		throws Exception {

		ObjectDefinition relatedObjectDefinition =
			ObjectRelationshipUtil.getRelatedObjectDefinition(
				objectDefinition, objectRelationship);

		if (!relatedObjectDefinition.isActive()) {
			throw new BadRequestException(
				"Object definition " +
					relatedObjectDefinition.getObjectDefinitionId() +
						" is inactive");
		}

		return relatedObjectDefinition;
	}

	private Page<ObjectEntry> _getRelatedObjectEntries(
			Aggregation aggregation, DTOConverterContext dtoConverterContext,
			String filterString, ObjectDefinition objectDefinition,
			ObjectRelationship objectRelationship, Pagination pagination,
			ObjectDefinition parentObjectDefinition, String search,
			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry,
			Sort[] sorts)
		throws Exception {

		long groupId = getGroupId(
			objectDefinition,
			String.valueOf(serviceBuilderObjectEntry.getGroupId()));

		ObjectRelatedModelsProvider objectRelatedModelsProvider =
			_objectRelatedModelsProviderRegistry.getObjectRelatedModelsProvider(
				objectDefinition.getClassName(),
				objectDefinition.getCompanyId(), objectRelationship.getType());

		Predicate predicate = _filterFactory.create(
			_objectDefinitionFilterParser.parse(filterString, objectDefinition),
			objectDefinition);

		int start = _getStartPosition(pagination);
		int end = _getEndPosition(pagination);

		return Page.of(
			HashMapBuilder.put(
				"get",
				ActionUtil.addAction(
					ActionKeys.VIEW,
					ObjectEntryRelatedObjectsResourceImpl.class,
					serviceBuilderObjectEntry.getObjectEntryId(),
					"getCurrentObjectEntriesObjectRelationshipNamePage", null,
					serviceBuilderObjectEntry.getUserId(),
					parentObjectDefinition.getClassName(), groupId,
					dtoConverterContext.getUriInfo())
			).build(),
			_getFacets(
				aggregation,
				aggregationTerm ->
					objectEntryLocalService.getOneToManyAggregationCounts(
						groupId, objectDefinition.getObjectDefinitionId(),
						serviceBuilderObjectEntry.getObjectEntryId(),
						objectRelationship.getObjectRelationshipId(),
						aggregationTerm, predicate, true, search)),
			_toObjectEntries(
				dtoConverterContext,
				objectRelatedModelsProvider.getRelatedModels(
					groupId, objectRelationship.getObjectRelationshipId(),
					predicate, false, serviceBuilderObjectEntry.getPrimaryKey(),
					search, start, end, sorts),
				serviceBuilderObjectEntry),
			pagination,
			objectRelatedModelsProvider.getRelatedModelsCount(
				groupId, objectRelationship.getObjectRelationshipId(),
				predicate, serviceBuilderObjectEntry.getPrimaryKey(), search));
	}

	private ObjectEntry _getRelatedObjectEntry(
			DTOConverterContext dtoConverterContext,
			ObjectDefinition objectDefinition,
			ObjectRelationship objectRelationship,
			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry,
			com.liferay.object.model.ObjectEntry
				serviceBuilderParentObjectEntry)
		throws Exception {

		if (!objectRelationship.isEdge()) {
			throw new UnsupportedOperationException();
		}

		ObjectField objectField = _objectFieldLocalService.getObjectField(
			objectRelationship.getObjectFieldId2());

		if (!Objects.equals(
				MapUtil.getLong(
					serviceBuilderObjectEntry.getValues(),
					objectField.getName()),
				serviceBuilderParentObjectEntry.getObjectEntryId())) {

			throw new NoSuchObjectEntryException(
				StringBundler.concat(
					"No ObjectEntry exists with the key {",
					objectField.getName(), "=",
					serviceBuilderParentObjectEntry.getObjectEntryId(),
					", objectEntryId=",
					serviceBuilderObjectEntry.getObjectEntryId(), "}"));
		}

		return _toObjectEntry(
			dtoConverterContext, objectDefinition, serviceBuilderObjectEntry,
			serviceBuilderParentObjectEntry);
	}

	private Page<com.liferay.object.model.ObjectEntry>
			_getServiceBuilderObjectEntries(
				long companyId, ObjectDefinition objectDefinition,
				Long[] groupIds, DTOConverterContext dtoConverterContext,
				Predicate predicate, Pagination pagination, String search,
				Sort[] sorts)
		throws Exception {

		int start = _getStartPosition(pagination);
		int end = _getEndPosition(pagination);

		boolean preferApproved = GetterUtil.getBoolean(
			dtoConverterContext.getAttribute("preferApproved"));

		List<com.liferay.object.model.ObjectEntry> serviceBuilderObjectEntries =
			null;
		int objectEntriesCount = 0;

		if (_isUseComplexQuery(
				groupIds, objectDefinition, predicate, preferApproved, search,
				sorts)) {

			List<Long> primaryKeys = objectEntryLocalService.getPrimaryKeys(
				groupIds, companyId, dtoConverterContext.getUserId(),
				objectDefinition.getObjectDefinitionId(), predicate,
				preferApproved, search, start, end, sorts);

			Map<Serializable, com.liferay.object.model.ObjectEntry>
				objectEntries = objectEntryLocalService.fetchPersistedModels(
					new HashSet<>(primaryKeys));

			ModelResourcePermission<com.liferay.object.model.ObjectEntry>
				modelResourcePermission =
					ModelResourcePermissionRegistryUtil.
						getModelResourcePermission(
							objectDefinition.getClassName());

			serviceBuilderObjectEntries = TransformUtil.transform(
				primaryKeys,
				primaryKey -> {
					com.liferay.object.model.ObjectEntry
						serviceBuilderObjectEntry = objectEntries.get(
							primaryKey);

					if ((serviceBuilderObjectEntry != null) &&
						!ObjectEntryThreadLocal.
							isSkipObjectEntryResourcePermission()) {

						_objectEntryService.checkModelResourcePermission(
							modelResourcePermission, serviceBuilderObjectEntry,
							ActionKeys.VIEW);
					}

					return serviceBuilderObjectEntry;
				});

			objectEntriesCount = objectEntryLocalService.getValuesListCount(
				groupIds, companyId, dtoConverterContext.getUserId(),
				objectDefinition.getObjectDefinitionId(), predicate,
				preferApproved, search);
		}
		else {
			serviceBuilderObjectEntries = _objectEntryService.getObjectEntries(
				groupIds[0], objectDefinition.getObjectDefinitionId(),
				WorkflowConstants.STATUS_ANY, start, end);
			objectEntriesCount = _objectEntryService.getObjectEntriesCount(
				groupIds[0], objectDefinition.getObjectDefinitionId(),
				WorkflowConstants.STATUS_ANY);
		}

		objectEntryLocalService.loadValues(
			objectDefinition, serviceBuilderObjectEntries);

		return Page.of(
			serviceBuilderObjectEntries, pagination, objectEntriesCount);
	}

	private int _getStartPosition(Pagination pagination) {
		if (pagination != null) {
			return pagination.getStartPosition();
		}

		return QueryUtil.ALL_POS;
	}

	private Map<String, Map<String, String>> _getSubscriptionActions(
			DTOConverterContext dtoConverterContext,
			ModelResourcePermission<?> modelResourcePermission,
			ObjectDefinition objectDefinition,
			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry)
		throws Exception {

		if (!objectDefinition.isEnableObjectEntrySubscription() ||
			ObjectEntryFolderSubscriptionUtil.isSubscribedToObjectEntryFolder(
				serviceBuilderObjectEntry.getCompanyId(),
				serviceBuilderObjectEntry.getGroupId(),
				serviceBuilderObjectEntry.getObjectEntryFolderId(),
				dtoConverterContext.getUserId())) {

			return Collections.emptyMap();
		}

		if (!_subscriptionLocalService.isSubscribed(
				serviceBuilderObjectEntry.getCompanyId(),
				dtoConverterContext.getUserId(),
				serviceBuilderObjectEntry.getModelClassName(),
				serviceBuilderObjectEntry.getObjectEntryId())) {

			return Collections.singletonMap(
				"subscribe",
				_addAction(
					ActionKeys.SUBSCRIBE,
					new String[] {
						"postByExternalReferenceCodeSubscribe",
						"postScopeScopeKeyByExternalReferenceCodeSubscribe"
					},
					modelResourcePermission, objectDefinition,
					serviceBuilderObjectEntry, null,
					dtoConverterContext.getUriInfo()));
		}

		return Collections.singletonMap(
			"unsubscribe",
			_addAction(
				ActionKeys.SUBSCRIBE,
				new String[] {
					"postByExternalReferenceCodeUnsubscribe",
					"postScopeScopeKeyByExternalReferenceCodeUnsubscribe"
				},
				modelResourcePermission, objectDefinition,
				serviceBuilderObjectEntry, null,
				dtoConverterContext.getUriInfo()));
	}

	private Page<ObjectEntry> _getSystemObjectRelatedObjectEntries(
			DTOConverterContext dtoConverterContext,
			ObjectDefinition objectDefinition, long objectEntryId,
			ObjectRelationship objectRelationship,
			ObjectRelatedModelsProvider objectRelatedModelsProvider,
			Pagination pagination)
		throws Exception {

		long groupId = GroupThreadLocal.getGroupId();

		SystemObjectDefinitionManager systemObjectDefinitionManager =
			_systemObjectDefinitionManagerRegistry.
				getSystemObjectDefinitionManager(objectDefinition.getName());

		PersistedModel persistedModel =
			systemObjectDefinitionManager.getPersistedModel(objectEntryId);

		if (Objects.equals(
				systemObjectDefinitionManager.getScope(),
				ObjectDefinitionConstants.SCOPE_SITE) &&
			(persistedModel instanceof GroupedModel)) {

			GroupedModel groupedModel = (GroupedModel)persistedModel;

			groupId = groupedModel.getGroupId();
		}

		return Page.of(
			Collections.emptyMap(),
			_toObjectEntries(
				dtoConverterContext,
				objectRelatedModelsProvider.getRelatedModels(
					groupId, objectRelationship.getObjectRelationshipId(), null,
					false, objectEntryId, null, _getStartPosition(pagination),
					_getEndPosition(pagination), null),
				null),
			pagination,
			objectRelatedModelsProvider.getRelatedModelsCount(
				groupId, objectRelationship.getObjectRelationshipId(), null,
				objectEntryId, null));
	}

	private String _getTitleValue(
			ObjectField titleObjectField, Map<String, Serializable> values)
		throws Exception {

		if (titleObjectField.isLocalized()) {
			Map<String, Object> i18nValues = (Map<String, Object>)values.get(
				titleObjectField.getI18nObjectFieldName());

			String languageId = LocaleUtil.toLanguageId(
				LocaleUtil.getSiteDefault());

			return GetterUtil.getString(i18nValues.get(languageId));
		}

		return GetterUtil.getString(values.get(titleObjectField.getName()));
	}

	private Serializable _getValue(
		Locale locale, ObjectField objectField, Object value) {

		if (Objects.equals(
				objectField.getDBType(), ObjectFieldConstants.DB_TYPE_DATE)) {

			return _toDate(locale, String.valueOf(value));
		}

		return (Serializable)value;
	}

	private boolean _hasRelationshipObjectField(
		ObjectDefinition objectDefinition,
		ObjectRelationship objectRelationship,
		ObjectDefinition relatedObjectDefinition) {

		if (objectRelationship.hasRelationshipObjectField() &&
			(objectRelationship.getObjectDefinitionId1() ==
				objectDefinition.getObjectDefinitionId()) &&
			(objectRelationship.getObjectDefinitionId2() ==
				relatedObjectDefinition.getObjectDefinitionId())) {

			return true;
		}

		return false;
	}

	private boolean _isDefaultSort(Sort[] sorts) {
		if (sorts == null) {
			return true;
		}

		if (sorts.length != 1) {
			return false;
		}

		Sort sort = sorts[0];

		if (Objects.equals(sort.getFieldName(), "id") && !sort.isReverse()) {
			return true;
		}

		return false;
	}

	private boolean _isObjectEntryDraft(Status status) {
		if ((status != null) &&
			(status.getCode() == WorkflowConstants.STATUS_DRAFT)) {

			return true;
		}

		return false;
	}

	private boolean _isUniqueName(
			ObjectDefinition objectDefinition,
			ObjectEntryFolder objectEntryFolder,
			Column<?, String> objectFieldColumn, String titleValue)
		throws PortalException {

		long count = objectEntryLocalService.getValuesListCount(
			new Long[] {objectEntryFolder.getGroupId()},
			objectDefinition.getCompanyId(), objectDefinition.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			objectFieldColumn.eq(
				titleValue
			).and(
				ObjectEntryTable.INSTANCE.objectEntryFolderId.eq(
					objectEntryFolder.getObjectEntryFolderId())
			),
			false, null);

		if (count == 0) {
			return true;
		}

		return false;
	}

	private boolean _isUseComplexQuery(
		Long[] groupIds, ObjectDefinition objectDefinition, Predicate predicate,
		boolean preferApproved, String search, Sort[] sorts) {

		if ((predicate != null) || preferApproved ||
			Validator.isNotNull(search) || !_isDefaultSort(sorts) ||
			ArrayUtil.isNotEmpty(
				objectDefinition.getRootObjectDefinitionIds()) ||
			(groupIds.length != 1)) {

			return true;
		}

		if ((PermissionThreadLocal.getPermissionChecker() != null) &&
			_inlineSQLHelper.isEnabled(
				objectDefinition.getCompanyId(), groupIds[0])) {

			return true;
		}

		return false;
	}

	private long _processAttachment(
			ObjectDefinition objectDefinition, ObjectField objectField,
			Object propertyValue, String scopeKey,
			ServiceContext serviceContext)
		throws Exception {

		if (!(propertyValue instanceof Map<?, ?>)) {
			return 0;
		}

		FileEntry fileEntry = ObjectMapperUtil.readValue(
			FileEntry.class, propertyValue);

		if ((fileEntry == null) ||
			((fileEntry.getExternalReferenceCode() == null) &&
			 (fileEntry.getFileBase64() == null) &&
			 (fileEntry.getFileURL() == null) && (fileEntry.getId() == null))) {

			return 0;
		}

		Set<String> allowedFileSources =
			ObjectFieldSettingUtil.getAllowedFileSources();
		String fileSource = ObjectFieldSettingUtil.getValue(
			ObjectFieldSettingConstants.NAME_FILE_SOURCE, objectField);

		if (!allowedFileSources.contains(fileSource)) {
			throw new UnsupportedOperationException(
				"File source " + fileSource + " is not supported");
		}

		com.liferay.portal.kernel.repository.model.FileEntry
			serviceBuilderFileEntry = _fetchServiceBuilderFileEntry(
				fileEntry, objectDefinition, scopeKey);

		if ((serviceBuilderFileEntry != null) &&
			(objectField.getCompanyId() ==
				serviceBuilderFileEntry.getCompanyId())) {

			return serviceBuilderFileEntry.getFileEntryId();
		}

		boolean documentLibraryFileSource = false;

		if (StringUtil.equals(
				fileSource,
				ObjectFieldSettingConstants.VALUE_CMS_BASIC_DOCUMENT) ||
			StringUtil.equals(
				fileSource, ObjectFieldSettingConstants.VALUE_DOCS_AND_MEDIA)) {

			documentLibraryFileSource = true;
		}

		String groupExternalReferenceCode = _getGroupExternalReferenceCode(
			fileEntry);
		long groupId = 0;

		if (!documentLibraryFileSource) {
			groupId = _getFileEntryGroupId(
				groupExternalReferenceCode, objectDefinition, scopeKey);

			_checkAddDocumentPermission(
				groupId, objectDefinition, scopeKey, serviceContext);
		}

		byte[] fileContent = {};

		if (fileEntry.getFileBase64() != null) {
			fileContent = _decode(fileEntry.getFileBase64());
		}
		else if (fileEntry.getFileURL() != null) {
			try {
				URL url = _exportImportAttachmentManager.getURL(
					fileEntry.getFileURL());

				_validateFileURL(
					objectField.getCompanyId(), fileEntry.getFileURL(), url);

				URLConnection urlConnection = url.openConnection();

				if (urlConnection instanceof
						HttpURLConnection httpURLConnection) {

					httpURLConnection.setInstanceFollowRedirects(false);

					if (httpURLConnection.getResponseCode() !=
							HttpURLConnection.HTTP_OK) {

						throw new IllegalArgumentException(
							StringBundler.concat(
								"Unable to download file from ",
								fileEntry.getFileURL(),
								" because of unexpected HTTP response code ",
								httpURLConnection.getResponseCode()));
					}
				}

				fileContent = StreamUtil.toByteArray(
					urlConnection.getInputStream());
			}
			catch (IOException ioException) {
				_log.error(ioException);

				throw new IllegalArgumentException(
					"Unable to download file from " + fileEntry.getFileURL(),
					ioException);
			}
		}

		if (((fileEntry.getFileBase64() != null) ||
			 (fileEntry.getFileURL() != null)) &&
			ArrayUtil.isEmpty(fileContent)) {

			throw new IllegalArgumentException("File content is empty");
		}

		if (documentLibraryFileSource) {
			Folder folder = fileEntry.getFolder();

			String folderExternalReferenceCode = null;
			long folderGroupId = 0;

			if ((folder == null) || Validator.isNull(folder.getSiteId())) {
				folderGroupId = _getFileEntryGroupId(
					groupExternalReferenceCode, objectDefinition, scopeKey);
			}
			else {
				folderExternalReferenceCode = folder.getExternalReferenceCode();

				Group group = groupLocalService.getGroup(folder.getSiteId());

				if (group.getCompanyId() != objectField.getCompanyId()) {
					throw new NoSuchGroupException();
				}

				folderGroupId = group.getGroupId();
			}

			serviceBuilderFileEntry = _attachmentManager.getOrAddFileEntry(
				objectField.getCompanyId(),
				fileEntry.getExternalReferenceCode(), fileContent,
				fileEntry.getName(), folderExternalReferenceCode, folderGroupId,
				objectField.getObjectFieldId(), serviceContext);
		}
		else {
			serviceBuilderFileEntry = _attachmentManager.getOrAddFileEntry(
				objectField.getCompanyId(),
				fileEntry.getExternalReferenceCode(), fileContent,
				fileEntry.getName(), groupId, objectField.getObjectFieldId(),
				serviceContext);
		}

		return serviceBuilderFileEntry.getFileEntryId();
	}

	private void _processAttachment(
			ObjectDefinition objectDefinition, ObjectField objectField,
			String scopeKey, ServiceContext serviceContext,
			Map<String, Object> values)
		throws Exception {

		if (objectField.isLocalized()) {
			Object value = values.get(objectField.getI18nObjectFieldName());

			if ((value != null) && (value instanceof Map<?, ?>)) {
				Map<String, Serializable> localizedValues =
					(Map<String, Serializable>)value;

				for (Map.Entry<String, Serializable> entry :
						localizedValues.entrySet()) {

					long fileEntryId = _processAttachment(
						objectDefinition, objectField, entry.getValue(),
						scopeKey, serviceContext);

					if (fileEntryId <= 0) {
						continue;
					}

					entry.setValue(fileEntryId);
				}

				return;
			}
		}

		long fileEntryId = _processAttachment(
			objectDefinition, objectField, values.get(objectField.getName()),
			scopeKey, serviceContext);

		if (fileEntryId > 0) {
			values.put(objectField.getName(), fileEntryId);
		}
	}

	private void _processVulcanAggregation(
		Aggregations aggregations, SearchRequestBuilder searchRequestBuilder,
		Aggregation vulcanAggregation) {

		if (vulcanAggregation == null) {
			return;
		}

		Map<String, String> aggregationTerms =
			vulcanAggregation.getAggregationTerms();

		for (Map.Entry<String, String> entry : aggregationTerms.entrySet()) {
			String value = entry.getValue();

			if (!value.startsWith("nestedFieldArray")) {
				continue;
			}

			NestedAggregation nestedAggregation = aggregations.nested(
				entry.getKey(), "nestedFieldArray");

			String[] valueParts = value.split(StringPool.POUND);

			FilterAggregation filterAggregation = aggregations.filter(
				"filterAggregation",
				QueriesUtil.term("nestedFieldArray.fieldName", valueParts[1]));

			filterAggregation.addChildAggregation(
				aggregations.terms(entry.getKey(), valueParts[0]));

			nestedAggregation.addChildAggregation(filterAggregation);

			searchRequestBuilder.addAggregation(nestedAggregation);
		}
	}

	private void _relateNestedObjectEntry(
			ObjectDefinition objectDefinition,
			ObjectRelationship objectRelationship, long primaryKey,
			long relatedPrimaryKey, ServiceContext serviceContext)
		throws Exception {

		long primaryKey1 = relatedPrimaryKey;
		long primaryKey2 = primaryKey;

		if (objectDefinition.getObjectDefinitionId() ==
				objectRelationship.getObjectDefinitionId1()) {

			primaryKey1 = primaryKey;
			primaryKey2 = relatedPrimaryKey;
		}

		_objectRelationshipService.addObjectRelationshipMappingTableValues(
			objectRelationship.getObjectRelationshipId(), primaryKey1,
			primaryKey2, serviceContext);
	}

	private void _removeReadOnlyProperties(
		long objectDefinitionId, Map<String, Object> properties) {

		List<ObjectField> objectFields =
			_objectFieldLocalService.getCustomObjectFields(objectDefinitionId);

		for (ObjectField objectField : objectFields) {
			if (!ObjectFieldUtil.isReadOnly(
					ddmExpressionFactory, objectField, properties)) {

				continue;
			}

			properties.remove(objectField.getName());
		}
	}

	private void _replaceValues(
			ObjectDefinition objectDefinition, String scopeKey,
			ObjectField objectField, Map<String, Serializable> values)
		throws Exception {

		if ((objectField == null) ||
			!Objects.equals(
				objectField.getBusinessType(),
				ObjectFieldConstants.BUSINESS_TYPE_TEXT)) {

			return;
		}

		long groupId = getGroupId(objectDefinition, scopeKey);

		if (objectField.isLocalized()) {
			Map<String, Object> i18nValues = (Map<String, Object>)values.get(
				objectField.getI18nObjectFieldName());

			String languageId = LocaleUtil.toLanguageId(
				LocaleUtil.getSiteDefault());

			String value = GetterUtil.getString(i18nValues.get(languageId));

			i18nValues.put(
				languageId,
				_getNewValue(groupId, objectDefinition, objectField, value));
		}
		else {
			String value = GetterUtil.getString(
				values.get(objectField.getName()));

			values.put(
				objectField.getName(),
				_getNewValue(groupId, objectDefinition, objectField, value));
		}
	}

	private void _setLatestApprovedObjectEntryVersionAttribute(
		DTOConverterContext dtoConverterContext,
		ObjectDefinition objectDefinition,
		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry) {

		if (!objectDefinition.isEnableObjectEntryVersioning()) {
			return;
		}

		ObjectEntryVersion latestApprovedObjectEntryVersion =
			_objectEntryVersionLocalService.
				fetchLatestApprovedObjectEntryVersion(
					serviceBuilderObjectEntry.getObjectEntryId(),
					ObjectEntryVersionVersionComparator.getInstance(false));

		if (latestApprovedObjectEntryVersion != null) {
			dtoConverterContext.setAttribute(
				"latestApprovedObjectEntryVersion",
				latestApprovedObjectEntryVersion);
		}
	}

	private Object _toDTO(
			BaseModel<?> baseModel,
			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry,
			SystemObjectDefinitionManager systemObjectDefinitionManager)
		throws Exception {

		return ObjectEntryDTOConverterUtil.toDTO(
			baseModel, _dtoConverterRegistry, systemObjectDefinitionManager,
			_userLocalService.getUser(serviceBuilderObjectEntry.getUserId()));
	}

	private Date _toDate(Locale locale, String valueString) {
		if (Validator.isNull(valueString)) {
			return null;
		}

		try {
			return DateUtil.parseDate(
				"yyyy-MM-dd'T'HH:mm:ss'Z'", valueString, locale);
		}
		catch (ParseException parseException1) {
			if (_log.isDebugEnabled()) {
				_log.debug(parseException1);
			}

			try {
				return DateUtil.parseDate("yyyy-MM-dd", valueString, locale);
			}
			catch (ParseException parseException2) {
				throw new BadRequestException(
					"Unable to parse date that does not conform to ISO-8601",
					parseException2);
			}
		}
	}

	private List<ObjectEntry> _toObjectEntries(
		DTOConverterContext dtoConverterContext,
		List<com.liferay.object.model.ObjectEntry> serviceBuilderObjectEntries,
		com.liferay.object.model.ObjectEntry serviceBuilderParentObjectEntry) {

		return TransformUtil.transform(
			serviceBuilderObjectEntries,
			serviceBuilderObjectEntry -> _toObjectEntry(
				dtoConverterContext,
				_objectDefinitionLocalService.getObjectDefinition(
					serviceBuilderObjectEntry.getObjectDefinitionId()),
				serviceBuilderObjectEntry, serviceBuilderParentObjectEntry));
	}

	private ObjectEntry _toObjectEntry(
			DTOConverterContext dtoConverterContext,
			ObjectDefinition objectDefinition,
			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry,
			com.liferay.object.model.ObjectEntry
				serviceBuilderParentObjectEntry)
		throws Exception {

		Map<String, Map<String, String>> actions = GetterUtil.getObject(
			dtoConverterContext.getActions(), Collections::emptyMap);

		if (GetterUtil.getBoolean(
				dtoConverterContext.getAttribute("addActions"), true)) {

			actions = HashMapBuilder.create(
				actions
			).<String, Map<String, String>>put(
				"addToLaunch",
				() -> {
					if (!FeatureFlagManagerUtil.isEnabled(
							serviceBuilderObjectEntry.getCompanyId(),
							"LPD-72278") ||
						!serviceBuilderObjectEntry.isDraft()) {

						return null;
					}

					return _addAction(
						ActionKeys.UPDATE, "getObjectEntry",
						_objectEntryService.getModelResourcePermission(
							serviceBuilderObjectEntry.getObjectDefinitionId()),
						serviceBuilderObjectEntry,
						dtoConverterContext.getUriInfo());
				}
			).put(
				"copy",
				() -> _addAction(
					ActionKeys.UPDATE, "postObjectEntryByObjectEntryFolderCopy",
					_objectEntryService.getModelResourcePermission(
						serviceBuilderObjectEntry.getObjectDefinitionId()),
					serviceBuilderObjectEntry, dtoConverterContext.getUriInfo())
			).put(
				"copy-replace",
				() -> _addAction(
					ActionKeys.UPDATE,
					"postObjectEntryByObjectEntryFolderCopyReplace",
					_objectEntryService.getModelResourcePermission(
						serviceBuilderObjectEntry.getObjectDefinitionId()),
					serviceBuilderObjectEntry, dtoConverterContext.getUriInfo())
			).put(
				"delete",
				() -> _addAction(
					ActionKeys.DELETE, dtoConverterContext, "delete",
					_objectEntryService.getModelResourcePermission(
						serviceBuilderObjectEntry.getObjectDefinitionId()),
					objectDefinition, serviceBuilderObjectEntry,
					serviceBuilderParentObjectEntry)
			).put(
				"duplicate",
				() -> _addAction(
					ActionKeys.UPDATE, "postObjectEntryByObjectEntryFolderCopy",
					_objectEntryService.getModelResourcePermission(
						serviceBuilderObjectEntry.getObjectDefinitionId()),
					serviceBuilderObjectEntry,
					HashMapBuilder.put(
						"objectEntryFolderId",
						String.valueOf(
							serviceBuilderObjectEntry.getObjectEntryFolderId())
					).build(),
					dtoConverterContext.getUriInfo())
			).put(
				"expire",
				() -> {
					if (serviceBuilderObjectEntry.isDraft() ||
						serviceBuilderObjectEntry.isExpired() ||
						serviceBuilderObjectEntry.isPending()) {

						return null;
					}

					return _addAction(
						ActionKeys.UPDATE,
						new String[] {
							"postByExternalReferenceCodeExpire",
							"postScopeScopeKeyByExternalReferenceCodeExpire"
						},
						_objectEntryService.getModelResourcePermission(
							serviceBuilderObjectEntry.getObjectDefinitionId()),
						objectDefinition, serviceBuilderObjectEntry, null,
						dtoConverterContext.getUriInfo());
				}
			).put(
				"get",
				() -> _addAction(
					ActionKeys.VIEW, dtoConverterContext, "get",
					_objectEntryService.getModelResourcePermission(
						serviceBuilderObjectEntry.getObjectDefinitionId()),
					objectDefinition, serviceBuilderObjectEntry,
					serviceBuilderParentObjectEntry)
			).put(
				"get-by-scope",
				() -> ActionUtil.addAction(
					ActionKeys.VIEW, ObjectEntryResourceImpl.class,
					serviceBuilderObjectEntry.getObjectEntryId(),
					"getScopeScopeKeyPage", null,
					_objectEntryService.getModelResourcePermission(
						serviceBuilderObjectEntry.getObjectDefinitionId()),
					HashMapBuilder.put(
						"scopeKey",
						String.valueOf(serviceBuilderObjectEntry.getGroupId())
					).build(),
					dtoConverterContext.getUriInfo())
			).put(
				"move",
				() -> _addAction(
					ActionKeys.UPDATE, "postObjectEntryByObjectEntryFolderMove",
					_objectEntryService.getModelResourcePermission(
						serviceBuilderObjectEntry.getObjectDefinitionId()),
					serviceBuilderObjectEntry, dtoConverterContext.getUriInfo())
			).put(
				"move-replace",
				() -> _addAction(
					ActionKeys.UPDATE,
					"postObjectEntryByObjectEntryFolderMoveReplace",
					_objectEntryService.getModelResourcePermission(
						serviceBuilderObjectEntry.getObjectDefinitionId()),
					serviceBuilderObjectEntry, dtoConverterContext.getUriInfo())
			).put(
				"permissions",
				_addAction(
					ActionKeys.PERMISSIONS, "getObjectEntryPermissionsPage",
					_objectEntryService.getModelResourcePermission(
						serviceBuilderObjectEntry.getObjectDefinitionId()),
					serviceBuilderObjectEntry, dtoConverterContext.getUriInfo())
			).put(
				"replace",
				_addAction(
					ActionKeys.UPDATE, "putObjectEntry",
					_objectEntryService.getModelResourcePermission(
						serviceBuilderObjectEntry.getObjectDefinitionId()),
					serviceBuilderObjectEntry, dtoConverterContext.getUriInfo())
			).put(
				"restore",
				() -> {
					if (!serviceBuilderObjectEntry.isInTrash()) {
						return null;
					}

					return _addAction(
						ActionKeys.DELETE,
						new String[] {
							"putByExternalReferenceCodeRestore",
							"putScopeScopeKeyByExternalReferenceCodeRestore"
						},
						_objectEntryService.getModelResourcePermission(
							serviceBuilderObjectEntry.getObjectDefinitionId()),
						objectDefinition, serviceBuilderObjectEntry, null,
						dtoConverterContext.getUriInfo());
				}
			).put(
				"share",
				() -> {
					Group group = groupLocalService.fetchGroup(
						serviceBuilderObjectEntry.getGroupId());

					if (group == null) {
						return null;
					}

					SharingConfiguration sharingConfiguration =
						_sharingConfigurationFactory.
							getGroupSharingConfiguration(group);

					if (!sharingConfiguration.isEnabled() ||
						!_sharingPermission.containsSharePermission(
							PermissionThreadLocal.getPermissionChecker(),
							_classNameLocalService.getClassNameId(
								serviceBuilderObjectEntry.getModelClassName()),
							serviceBuilderObjectEntry.getObjectEntryId(),
							group.getGroupId())) {

						return null;
					}

					return _addAction(
						ActionKeys.UPDATE, "getObjectEntry",
						_objectEntryService.getModelResourcePermission(
							serviceBuilderObjectEntry.getObjectDefinitionId()),
						serviceBuilderObjectEntry,
						dtoConverterContext.getUriInfo());
				}
			).put(
				"update",
				() -> _addAction(
					ActionKeys.UPDATE, dtoConverterContext, "patch",
					_objectEntryService.getModelResourcePermission(
						serviceBuilderObjectEntry.getObjectDefinitionId()),
					objectDefinition, serviceBuilderObjectEntry,
					serviceBuilderParentObjectEntry)
			).put(
				"versions",
				_addAction(
					ActionKeys.UPDATE,
					new String[] {
						"getByExternalReferenceCodeVersionsPage",
						"getScopeScopeKeyByExternalReferenceCodeVersionsPage"
					},
					_objectEntryService.getModelResourcePermission(
						serviceBuilderObjectEntry.getObjectDefinitionId()),
					objectDefinition, serviceBuilderObjectEntry, null,
					dtoConverterContext.getUriInfo())
			).putAll(
				_getSubscriptionActions(
					dtoConverterContext,
					_objectEntryService.getModelResourcePermission(
						serviceBuilderObjectEntry.getObjectDefinitionId()),
					objectDefinition, serviceBuilderObjectEntry)
			).build();

			for (ObjectAction objectAction :
					_objectActionLocalService.getObjectActions(
						objectDefinition.getObjectDefinitionId(),
						ObjectActionTriggerConstants.KEY_STANDALONE)) {

				actions.put(
					objectAction.getName(),
					_addAction(
						objectAction.getName(),
						new String[] {
							"putByExternalReferenceCodeObjectActionObject" +
								"ActionName",
							"putScopeScopeKeyByExternalReferenceCodeObject" +
								"ActionObjectActionName"
						},
						_objectEntryService.getModelResourcePermission(
							serviceBuilderObjectEntry.getObjectDefinitionId()),
						objectDefinition, serviceBuilderObjectEntry,
						Collections.singletonMap(
							"objectActionName", objectAction.getName()),
						dtoConverterContext.getUriInfo()));
			}
		}

		return _objectEntryDTOConverter.toDTO(
			new DefaultDTOConverterContext(
				dtoConverterContext.isAcceptAllLanguages(), actions,
				HashMapBuilder.<String, Object>put(
					"objectDefinition", objectDefinition
				).putAll(
					dtoConverterContext.getAttributes()
				).build(),
				dtoConverterContext.getDTOConverterRegistry(),
				dtoConverterContext.getHttpServletRequest(),
				serviceBuilderObjectEntry.getObjectEntryId(),
				dtoConverterContext.getLocale(),
				dtoConverterContext.getUriInfo(),
				dtoConverterContext.getUser()),
			serviceBuilderObjectEntry);
	}

	private Map<String, Serializable> _toObjectValues(
			long allowedRelationshipObjectFieldId, Locale locale,
			ObjectDefinition objectDefinition, ObjectEntry objectEntry,
			String scopeKey, ServiceContext serviceContext)
		throws Exception {

		Map<String, Serializable> values = new HashMap<>();

		Map<String, Object> properties = HashMapBuilder.<String, Object>putAll(
			objectEntry.getProperties()
		).put(
			"displayDate", _getDateString(objectEntry.getDisplayDate())
		).put(
			"expirationDate", _getDateString(objectEntry.getExpirationDate())
		).put(
			"reviewDate", _getDateString(objectEntry.getReviewDate())
		).build();

		List<Long> relationshipObjectFieldIds = TransformUtil.transform(
			_objectRelationshipLocalService.
				getObjectRelationshipsByObjectDefinitionId2(
					objectDefinition.getObjectDefinitionId(), true),
			ObjectRelationshipModel::getObjectFieldId2);

		relationshipObjectFieldIds.remove(allowedRelationshipObjectFieldId);

		ObjectFieldBag objectFieldBag = objectDefinition.getObjectFieldBag();

		for (ObjectField objectField : objectFieldBag.getObjectFields()) {
			if (relationshipObjectFieldIds.contains(
					objectField.getObjectFieldId())) {

				continue;
			}

			if (Objects.equals(
					objectField.getBusinessType(),
					ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT)) {

				_processAttachment(
					objectDefinition, objectField, scopeKey, serviceContext,
					properties);
			}

			if (objectField.isLocalized()) {
				ObjectFieldBusinessType objectFieldBusinessType =
					_objectFieldBusinessTypeRegistry.getObjectFieldBusinessType(
						objectField.getBusinessType());

				Map<String, Object> localizedValues =
					objectFieldBusinessType.getLocalizedValues(
						getGroupId(objectDefinition, scopeKey), objectField,
						serviceContext.getUserId(), properties);

				if (localizedValues != null) {
					values.put(
						objectField.getI18nObjectFieldName(),
						(Serializable)localizedValues);

					continue;
				}
			}

			Object value = ObjectEntryValuesUtil.getValue(
				getGroupId(objectDefinition, scopeKey),
				_objectDefinitionLocalService, objectEntryLocalService,
				objectField, _objectFieldBusinessTypeRegistry,
				serviceContext.getUserId(), properties);

			if (Objects.equals(
					objectField.getName(), "externalReferenceCode") &&
				Validator.isNull(value) &&
				Validator.isNotNull(objectEntry.getExternalReferenceCode())) {

				values.put(
					objectField.getName(),
					(Serializable)objectEntry.getExternalReferenceCode());

				continue;
			}

			if (objectField.isLocalized()) {
				if (value != null) {
					String defaultLanguageId =
						objectEntry.getDefaultLanguageId();

					if (Validator.isNull(defaultLanguageId)) {
						defaultLanguageId = _language.getLanguageId(
							_portal.getSiteDefaultLocale(
								GetterUtil.getLong(scopeKey)));
					}

					values.put(
						objectField.getI18nObjectFieldName(),
						HashMapBuilder.put(
							defaultLanguageId,
							_getValue(locale, objectField, value)
						).build());
				}

				continue;
			}

			if (!Objects.equals(
					objectField.getDBType(),
					ObjectFieldConstants.DB_TYPE_DATE_TIME) &&
				(value == null) &&
				(!objectField.isRequired() ||
				 _isObjectEntryDraft(objectEntry.getStatus()))) {

				continue;
			}

			values.put(
				objectField.getName(), _getValue(locale, objectField, value));
		}

		return values;
	}

	private ObjectEntry _toUpdatedObjectEntry(
			DTOConverterContext dtoConverterContext,
			ObjectDefinition objectDefinition, ObjectEntry objectEntry,
			boolean partialUpdateNestedObjectEntries, String scopeKey,
			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry,
			ServiceContext serviceContext)
		throws Exception {

		return _toObjectEntry(
			dtoConverterContext, objectDefinition,
			_addOrUpdateNestedObjectEntries(
				dtoConverterContext, objectDefinition, objectEntry,
				_getObjectRelationships(objectDefinition, objectEntry),
				partialUpdateNestedObjectEntries, scopeKey,
				_updateStatus(
					dtoConverterContext, objectEntry, serviceBuilderObjectEntry,
					serviceContext)),
			null);
	}

	private void _updateDuplicateObjectEntryName(
			ObjectDefinition objectDefinition,
			ObjectEntryFolder objectEntryFolder, String languageId,
			Map<String, Serializable> values, boolean replace)
		throws Exception {

		ObjectField titleObjectField =
			_objectFieldLocalService.fetchObjectField(
				objectDefinition.getTitleObjectFieldId());

		Table<?> table = _objectFieldLocalService.getTable(
			objectDefinition.getObjectDefinitionId(),
			titleObjectField.getName());

		Column<?, String> objectFieldColumn =
			(Column<?, String>)table.getColumn(
				titleObjectField.getDBColumnName());

		String titleValue = _getTitleValue(titleObjectField, values);

		if (replace) {
			for (long primaryKey :
					objectEntryLocalService.getPrimaryKeys(
						new Long[] {objectEntryFolder.getGroupId()},
						objectDefinition.getCompanyId(),
						objectDefinition.getUserId(),
						objectDefinition.getObjectDefinitionId(),
						objectFieldColumn.eq(
							titleValue
						).and(
							ObjectEntryTable.INSTANCE.objectEntryFolderId.eq(
								objectEntryFolder.getObjectEntryFolderId())
						),
						false, null, QueryUtil.ALL_POS, QueryUtil.ALL_POS,
						null)) {

				_objectEntryService.deleteObjectEntry(primaryKey);
			}

			return;
		}
		else if (_isUniqueName(
					objectDefinition, objectEntryFolder, objectFieldColumn,
					titleValue)) {

			return;
		}

		if (titleObjectField.isLocalized()) {
			Map<String, Object> i18nValues = (Map<String, Object>)values.get(
				titleObjectField.getI18nObjectFieldName());

			i18nValues.put(
				languageId,
				UniqueUtil.getUniqueValue(
					"copy",
					uniqueValue -> _isUniqueName(
						objectDefinition, objectEntryFolder, objectFieldColumn,
						uniqueValue),
					titleValue));
		}
		else {
			values.put(
				titleObjectField.getName(),
				UniqueUtil.getUniqueValue(
					"copy",
					uniqueValue -> _isUniqueName(
						objectDefinition, objectEntryFolder, objectFieldColumn,
						uniqueValue),
					titleValue));
		}
	}

	private ObjectEntry _updateObjectEntry(
			long allowedRelationshipObjectFieldId,
			DTOConverterContext dtoConverterContext,
			ObjectDefinition objectDefinition, ObjectEntry objectEntry,
			long objectEntryId, boolean partialUpdate,
			boolean skipCheckRootDescendantNode)
		throws Exception {

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryService.getObjectEntry(objectEntryId);

		_checkObjectEntryObjectDefinitionId(
			objectDefinition, serviceBuilderObjectEntry);
		_checkObjectEntryStatus(serviceBuilderObjectEntry);
		_checkRootDescendantNode(
			serviceBuilderObjectEntry, skipCheckRootDescendantNode);

		validateReadOnlyObjectFields(
			objectDefinition, objectEntry, serviceBuilderObjectEntry);

		String scopeKey = String.valueOf(
			serviceBuilderObjectEntry.getGroupId());

		ServiceContext serviceContext = _createServiceContext(
			dtoConverterContext, objectDefinition, objectEntry, scopeKey);

		Map<String, Serializable> values = _toObjectValues(
			allowedRelationshipObjectFieldId, dtoConverterContext.getLocale(),
			objectDefinition, objectEntry, scopeKey, serviceContext);

		if (partialUpdate) {
			Set<Map.Entry<String, Serializable>> entries = values.entrySet();

			Map<String, Object> properties = objectEntry.getProperties();

			entries.removeIf(
				entry ->
					(entry.getValue() == null) &&
					!properties.containsKey(entry.getKey()));

			serviceBuilderObjectEntry =
				_objectEntryService.partialUpdateObjectEntry(
					objectEntryId,
					_getObjectEntryFolderId(
						serviceBuilderObjectEntry.getCompanyId(),
						serviceBuilderObjectEntry.getGroupId(), objectEntry,
						objectDefinition, serviceContext),
					values, serviceContext);
		}
		else {
			serviceBuilderObjectEntry = _objectEntryService.updateObjectEntry(
				objectEntryId,
				_getObjectEntryFolderId(
					serviceBuilderObjectEntry.getCompanyId(),
					serviceBuilderObjectEntry.getGroupId(), objectEntry,
					objectDefinition, serviceContext),
				values, serviceContext);
		}

		return _toUpdatedObjectEntry(
			dtoConverterContext, objectDefinition, objectEntry, partialUpdate,
			scopeKey, serviceBuilderObjectEntry, serviceContext);
	}

	private ObjectEntry _updateObjectEntry(
			long companyId, DTOConverterContext dtoConverterContext,
			String externalReferenceCode, ObjectDefinition objectDefinition,
			ObjectEntry objectEntry, boolean partialUpdateNestedObjectEntries,
			String scopeKey)
		throws Exception {

		long groupId = getGroupId(objectDefinition, scopeKey);

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			objectEntryLocalService.fetchObjectEntry(
				externalReferenceCode, groupId,
				objectDefinition.getObjectDefinitionId());

		if (serviceBuilderObjectEntry == null) {
			validateReadOnlyObjectFields(
				externalReferenceCode, groupId, objectDefinition, objectEntry);
		}
		else {
			_checkObjectEntryStatus(serviceBuilderObjectEntry);

			validateReadOnlyObjectFields(
				objectDefinition, objectEntry, serviceBuilderObjectEntry);
		}

		ServiceContext serviceContext = _createServiceContext(
			dtoConverterContext, objectDefinition, objectEntry, scopeKey);

		serviceContext.setCompanyId(companyId);

		return _toUpdatedObjectEntry(
			dtoConverterContext, objectDefinition, objectEntry,
			partialUpdateNestedObjectEntries, scopeKey,
			_objectEntryService.addOrUpdateObjectEntry(
				externalReferenceCode, groupId,
				objectDefinition.getObjectDefinitionId(),
				_getObjectEntryFolderId(
					objectDefinition.getCompanyId(), groupId, objectEntry,
					objectDefinition, serviceContext),
				_toObjectValues(
					0L, dtoConverterContext.getLocale(), objectDefinition,
					objectEntry, scopeKey, serviceContext),
				serviceContext),
			serviceContext);
	}

	private ObjectEntry _updateRelatedObjectEntry(
			DTOConverterContext dtoConverterContext, ObjectEntry objectEntry,
			long objectEntryId, ObjectRelationship objectRelationship,
			long parentObjectEntryId, boolean partialUpdate)
		throws Exception {

		Map<String, Object> properties = objectEntry.getProperties();

		ObjectField objectField = _objectFieldLocalService.getObjectField(
			objectRelationship.getObjectFieldId2());

		properties.put(objectField.getName(), parentObjectEntryId);

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryService.getObjectEntry(objectEntryId);

		if (!Objects.equals(
				MapUtil.getLong(
					serviceBuilderObjectEntry.getValues(),
					objectField.getName()),
				parentObjectEntryId)) {

			throw new NoSuchObjectEntryException(
				String.format(
					"No ObjectEntry exists with the key {%s=%s, " +
						"objectEntryId=%s}",
					objectField.getName(), parentObjectEntryId, objectEntryId));
		}

		return _updateObjectEntry(
			objectRelationship.getObjectFieldId2(), dtoConverterContext,
			_objectDefinitionLocalService.getObjectDefinition(
				objectRelationship.getObjectDefinitionId2()),
			objectEntry, objectEntryId, partialUpdate, true);
	}

	private ObjectEntry _updateRelatedObjectEntry(
			DTOConverterContext dtoConverterContext,
			String externalReferenceCode, ObjectEntry objectEntry,
			ObjectRelationship objectRelationship,
			String parentExternalReferenceCode, boolean partialUpdate,
			String scopeKey)
		throws Exception {

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryService.getObjectEntry(
				externalReferenceCode,
				getGroupId(
					_objectDefinitionLocalService.getObjectDefinition(
						objectRelationship.getObjectDefinitionId2()),
					scopeKey),
				objectRelationship.getObjectDefinitionId2());
		com.liferay.object.model.ObjectEntry parentServiceBuilderObjectEntry =
			_objectEntryService.getObjectEntry(
				parentExternalReferenceCode,
				getGroupId(
					_objectDefinitionLocalService.getObjectDefinition(
						objectRelationship.getObjectDefinitionId1()),
					scopeKey),
				objectRelationship.getObjectDefinitionId1());

		return _updateRelatedObjectEntry(
			dtoConverterContext, objectEntry,
			serviceBuilderObjectEntry.getObjectEntryId(), objectRelationship,
			parentServiceBuilderObjectEntry.getObjectEntryId(), partialUpdate);
	}

	private com.liferay.object.model.ObjectEntry _updateStatus(
			DTOConverterContext dtoConverterContext, ObjectEntry objectEntry,
			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry,
			ServiceContext serviceContext)
		throws Exception {

		if (!ExportImportThreadLocal.isImportInProcess() ||
			(serviceBuilderObjectEntry.getStatus() !=
				WorkflowConstants.STATUS_EMPTY)) {

			return serviceBuilderObjectEntry;
		}

		Status status = objectEntry.getStatus();

		if (status == null) {
			return serviceBuilderObjectEntry;
		}

		return _objectEntryLocalService.updateStatus(
			dtoConverterContext.getUserId(),
			serviceBuilderObjectEntry.getObjectEntryId(), status.getCode(),
			serviceContext);
	}

	private void _validateFileURL(long companyId, String fileURL, URL url)
		throws Exception {

		String protocol = url.getProtocol();

		if (Objects.equals(protocol, "lar")) {
			return;
		}

		if (!Objects.equals(protocol, Http.HTTP) &&
			!Objects.equals(protocol, Http.HTTPS)) {

			throw new UnsupportedOperationException(
				StringBundler.concat(
					"Unable to download file from ", fileURL,
					" because protocol ", protocol, " is not supported"));
		}

		String host = url.getHost();

		if (Validator.isBlank(host)) {
			throw new IllegalArgumentException(
				"Unable to download file from " + fileURL +
					" because host is not defined");
		}

		ObjectConfiguration objectConfiguration =
			_configurationProvider.getCompanyConfiguration(
				ObjectConfiguration.class, companyId);

		String[] attachmentFileURLHostsAllowed =
			objectConfiguration.attachmentFileURLHostsAllowed();

		if (ArrayUtil.isNotEmpty(attachmentFileURLHostsAllowed) &&
			!ArrayUtil.contains(attachmentFileURLHostsAllowed, host, true)) {

			throw new IllegalArgumentException(
				StringBundler.concat(
					"Unable to download file from ", fileURL, " because host ",
					host, " is not allowed"));
		}

		if (objectConfiguration.attachmentFileURLLocalNetworkAccessEnabled()) {
			return;
		}

		try {
			InetAddress inetAddress = InetAddressUtil.getInetAddressByName(
				host);

			if ((inetAddress == null) ||
				InetAddressUtil.isLocalInetAddress(inetAddress)) {

				throw new IllegalArgumentException(
					StringBundler.concat(
						"Unable to download file from ", fileURL,
						" because host ", host, " is not allowed"));
			}
		}
		catch (UnknownHostException unknownHostException) {
			if (_log.isWarnEnabled()) {
				_log.warn(unknownHostException);
			}

			throw new IllegalArgumentException(
				StringBundler.concat(
					"Unable to download file from ", fileURL, " because host ",
					host, " is unknown"));
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		DefaultObjectEntryManagerImpl.class);

	@Reference
	private Aggregations _aggregations;

	@Reference
	private AssetCategoryLocalService _assetCategoryLocalService;

	@Reference
	private AssetEntryAssetCategoryRelLocalService
		_assetEntryAssetCategoryRelLocalService;

	@Reference
	private AssetEntryLocalService _assetEntryLocalService;

	@Reference
	private AssetTagLocalService _assetTagLocalService;

	@Reference
	private AssetVocabularyLocalService _assetVocabularyLocalService;

	@Reference
	private AttachmentManager _attachmentManager;

	@Reference
	private ClassNameLocalService _classNameLocalService;

	@Reference
	private ConfigurationProvider _configurationProvider;

	@Reference
	private DepotEntryLocalService _depotEntryLocalService;

	@Reference
	private DLAppService _dlAppService;

	@Reference(target = "(resource.name=" + DLConstants.RESOURCE_NAME + ")")
	private PortletResourcePermission _dlPortletResourcePermission;

	@Reference
	private DTOConverterRegistry _dtoConverterRegistry;

	@Reference
	private ExportImportAttachmentManager _exportImportAttachmentManager;

	@Reference(
		target = "(filter.factory.key=" + ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT + ")"
	)
	private FilterFactory<Predicate> _filterFactory;

	@Reference
	private FriendlyURLEntryLocalService _friendlyURLEntryLocalService;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private InlineSQLHelper _inlineSQLHelper;

	@Reference
	private JSONFactory _jsonFactory;

	@Reference
	private Language _language;

	@Reference
	private ObjectActionEngine _objectActionEngine;

	@Reference
	private ObjectActionLocalService _objectActionLocalService;

	@Reference
	private ObjectDefinitionFilterParser _objectDefinitionFilterParser;

	@Reference
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Reference(
		target = "(component.name=com.liferay.object.rest.internal.dto.v1_0.converter.ObjectEntryDTOConverter)"
	)
	private DTOConverter<com.liferay.object.model.ObjectEntry, ObjectEntry>
		_objectEntryDTOConverter;

	@Reference
	private ObjectEntryFolderLocalService _objectEntryFolderLocalService;

	@Reference(
		target = "(model.class.name=com.liferay.object.model.ObjectEntryFolder)"
	)
	private ModelResourcePermission<ObjectEntryFolder>
		_objectEntryFolderModelResourcePermission;

	@Reference
	private ObjectEntryFolderService _objectEntryFolderService;

	@Reference
	private ObjectEntryLocalService _objectEntryLocalService;

	@Reference
	private ObjectEntryManagerRegistry _objectEntryManagerRegistry;

	@Reference
	private ObjectEntryScopeProviderRegistry _objectEntryScopeProviderRegistry;

	@Reference
	private ObjectEntryService _objectEntryService;

	@Reference
	private ObjectEntryVersionLocalService _objectEntryVersionLocalService;

	@Reference
	private ObjectEntryVersionService _objectEntryVersionService;

	@Reference
	private ObjectFieldBusinessTypeRegistry _objectFieldBusinessTypeRegistry;

	@Reference
	private ObjectFieldLocalService _objectFieldLocalService;

	@Reference
	private ObjectRelatedModelsProviderRegistry
		_objectRelatedModelsProviderRegistry;

	@Reference
	private ObjectRelationshipElementsParserRegistry
		_objectRelationshipElementsParserRegistry;

	@Reference
	private ObjectRelationshipLocalService _objectRelationshipLocalService;

	@Reference
	private ObjectRelationshipService _objectRelationshipService;

	@Reference
	private ObjectScopeProviderRegistry _objectScopeProviderRegistry;

	@Reference
	private Portal _portal;

	@Reference
	private RoleLocalService _roleLocalService;

	@Reference
	private SearchRequestBuilderFactory _searchRequestBuilderFactory;

	@Reference
	private SharingConfigurationFactory _sharingConfigurationFactory;

	@Reference
	private SharingPermission _sharingPermission;

	@Reference
	private SubscriptionLocalService _subscriptionLocalService;

	@Reference
	private SystemObjectDefinitionManagerRegistry
		_systemObjectDefinitionManagerRegistry;

	@Reference
	private TrashHelper _trashHelper;

	@Reference
	private UserLocalService _userLocalService;

}