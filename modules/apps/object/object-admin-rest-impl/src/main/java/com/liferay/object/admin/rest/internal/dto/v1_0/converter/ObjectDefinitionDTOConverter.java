/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.admin.rest.internal.dto.v1_0.converter;

import com.liferay.headless.delivery.dto.v1_0.util.CreatorUtil;
import com.liferay.notification.service.NotificationTemplateLocalService;
import com.liferay.object.admin.rest.dto.v1_0.ObjectAction;
import com.liferay.object.admin.rest.dto.v1_0.ObjectDefinition;
import com.liferay.object.admin.rest.dto.v1_0.ObjectDefinitionSetting;
import com.liferay.object.admin.rest.dto.v1_0.ObjectField;
import com.liferay.object.admin.rest.dto.v1_0.ObjectLayout;
import com.liferay.object.admin.rest.dto.v1_0.ObjectRelationship;
import com.liferay.object.admin.rest.dto.v1_0.ObjectValidationRule;
import com.liferay.object.admin.rest.dto.v1_0.ObjectView;
import com.liferay.object.admin.rest.dto.v1_0.Status;
import com.liferay.object.admin.rest.dto.v1_0.WorkflowDefinitionLink;
import com.liferay.object.admin.rest.dto.v1_0.util.ObjectActionUtil;
import com.liferay.object.admin.rest.internal.dto.v1_0.converter.constants.DTOConverterConstants;
import com.liferay.object.admin.rest.internal.dto.v1_0.util.ObjectLayoutUtil;
import com.liferay.object.constants.ObjectDefinitionSettingConstants;
import com.liferay.object.label.key.provider.ObjectDefinitionLabelKeyProvider;
import com.liferay.object.service.ObjectActionLocalService;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.object.service.ObjectLayoutLocalService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.object.service.ObjectValidationRuleLocalService;
import com.liferay.object.service.ObjectViewLocalService;
import com.liferay.object.system.JaxRsApplicationDescriptor;
import com.liferay.object.system.SystemObjectDefinitionManager;
import com.liferay.object.system.SystemObjectDefinitionManagerRegistry;
import com.liferay.object.util.comparator.ObjectFieldCreateDateComparator;
import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerList;
import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerListFactory;
import com.liferay.petra.function.UnsafeFunction;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.PermissionService;
import com.liferay.portal.kernel.service.ResourceActionLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.WorkflowDefinitionLinkLocalService;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.Localization;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.kernel.workflow.WorkflowDefinition;
import com.liferay.portal.kernel.workflow.WorkflowException;
import com.liferay.portal.language.LanguageResources;
import com.liferay.portal.vulcan.dto.converter.DTOConverter;
import com.liferay.portal.vulcan.dto.converter.DTOConverterContext;
import com.liferay.portal.vulcan.dto.converter.DefaultDTOConverterContext;
import com.liferay.portal.vulcan.fields.NestedFieldsSupplier;
import com.liferay.portal.vulcan.permission.Permission;
import com.liferay.portal.vulcan.permission.PermissionUtil;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;
import com.liferay.portal.workflow.manager.WorkflowDefinitionManager;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

import org.osgi.framework.BundleContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Marco Leo
 */
@Component(
	property = {
		"default=true",
		"dto.class.name=com.liferay.object.model.ObjectDefinition"
	},
	service = DTOConverter.class
)
public class ObjectDefinitionDTOConverter
	implements DTOConverter
		<com.liferay.object.model.ObjectDefinition, ObjectDefinition> {

	@Override
	public String getContentType() {
		return ObjectDefinition.class.getSimpleName();
	}

	@Override
	public ObjectDefinition toDTO(
			DTOConverterContext dtoConverterContext,
			com.liferay.object.model.ObjectDefinition
				serviceBuilderObjectDefinition)
		throws Exception {

		if (serviceBuilderObjectDefinition == null) {
			return null;
		}

		SystemObjectDefinitionManager systemObjectDefinitionManager =
			_systemObjectDefinitionManagerRegistry.
				getSystemObjectDefinitionManager(
					serviceBuilderObjectDefinition.getName());

		String restContextPath = StringPool.BLANK;

		if (serviceBuilderObjectDefinition.isUnmodifiableSystemObject()) {
			if (systemObjectDefinitionManager != null) {
				JaxRsApplicationDescriptor jaxRsApplicationDescriptor =
					systemObjectDefinitionManager.
						getJaxRsApplicationDescriptor();

				restContextPath =
					"/o/" + jaxRsApplicationDescriptor.getRESTContextPath();
			}
		}
		else {
			restContextPath =
				"/o" + serviceBuilderObjectDefinition.getRESTContextPath();
		}

		String finalRESTContextPath = restContextPath;

		Locale locale = dtoConverterContext.getLocale();
		User user = dtoConverterContext.getUser();

		return new ObjectDefinition() {
			{
				setAccountEntryRestricted(
					serviceBuilderObjectDefinition::isAccountEntryRestricted);
				setAccountEntryRestrictedObjectFieldName(
					() -> {
						com.liferay.object.model.ObjectField
							serviceBuilderObjectField =
								_objectFieldLocalService.fetchObjectField(
									serviceBuilderObjectDefinition.
										getAccountEntryRestrictedObjectFieldId());

						if (serviceBuilderObjectField == null) {
							return "";
						}

						return serviceBuilderObjectField.getName();
					});
				setActions(dtoConverterContext::getActions);
				setActive(serviceBuilderObjectDefinition::isActive);
				setClassName(serviceBuilderObjectDefinition::getClassName);
				setCreator(
					() -> CreatorUtil.toCreator(
						null, _portal,
						_userLocalService.fetchUser(
							serviceBuilderObjectDefinition.getUserId())));
				setDateCreated(serviceBuilderObjectDefinition::getCreateDate);
				setDateModified(
					serviceBuilderObjectDefinition::getModifiedDate);
				setDefaultLanguageId(
					() -> _localization.getDefaultLanguageId(
						serviceBuilderObjectDefinition.getLabel()));
				setDescription(
					() -> LocalizedMapUtil.getLanguageIdMap(
						serviceBuilderObjectDefinition.getDescriptionMap()));
				setEnableCategorization(
					serviceBuilderObjectDefinition::isEnableCategorization);
				setEnableComments(
					serviceBuilderObjectDefinition::isEnableComments);
				setEnableFormContainer(
					serviceBuilderObjectDefinition::isEnableFormContainer);
				setEnableFriendlyURLCustomization(
					serviceBuilderObjectDefinition::
						isEnableFriendlyURLCustomization);
				setEnableIndexSearch(
					serviceBuilderObjectDefinition::isEnableIndexSearch);
				setEnableLocalization(
					() -> {
						if (serviceBuilderObjectDefinition.
								isUnmodifiableSystemObject()) {

							if (systemObjectDefinitionManager == null) {
								return false;
							}

							return systemObjectDefinitionManager.
								isEnableLocalization();
						}

						return true;
					});
				setEnableObjectEntryDraft(
					serviceBuilderObjectDefinition::isEnableObjectEntryDraft);
				setEnableObjectEntryHistory(
					serviceBuilderObjectDefinition::isEnableObjectEntryHistory);
				setEnableObjectEntrySchedule(
					serviceBuilderObjectDefinition::
						isEnableObjectEntrySchedule);
				setEnableObjectEntrySubscription(
					serviceBuilderObjectDefinition::
						isEnableObjectEntrySubscription);
				setEnableObjectEntryVersioning(
					serviceBuilderObjectDefinition::
						isEnableObjectEntryVersioning);
				setExternalReferenceCode(
					serviceBuilderObjectDefinition::getExternalReferenceCode);
				setFriendlyURLSeparator(
					serviceBuilderObjectDefinition::getFriendlyURLSeparator);
				setId(serviceBuilderObjectDefinition::getObjectDefinitionId);
				setLabel(
					() -> LocalizedMapUtil.getLanguageIdMap(
						_getLabelMap(serviceBuilderObjectDefinition)));
				setModifiable(serviceBuilderObjectDefinition::isModifiable);
				setName(serviceBuilderObjectDefinition::getShortName);
				setObjectActions(
					() -> TransformUtil.transformToArray(
						_objectActionLocalService.getObjectActions(
							serviceBuilderObjectDefinition.
								getObjectDefinitionId()),
						objectAction -> ObjectActionUtil.toObjectAction(
							null, locale, _notificationTemplateLocalService,
							_objectDefinitionLocalService, objectAction),
						ObjectAction.class));
				setObjectDefinitionSettings(
					() -> TransformUtil.transformToArray(
						serviceBuilderObjectDefinition.
							getObjectDefinitionSettings(),
						serviceBuilderObjectDefinitionSetting ->
							_toObjectDefinitionSetting(
								serviceBuilderObjectDefinitionSetting),
						ObjectDefinitionSetting.class));
				setObjectFields(
					() -> TransformUtil.transformToArray(
						_objectFieldLocalService.getObjectFields(
							serviceBuilderObjectDefinition.
								getObjectDefinitionId(),
							QueryUtil.ALL_POS, QueryUtil.ALL_POS,
							ObjectFieldCreateDateComparator.getInstance(true)),
						serviceBuilderObjectField ->
							_objectFieldDTOConverter.toDTO(
								new DefaultDTOConverterContext(
									false, null, null, null, locale, null,
									null),
								serviceBuilderObjectField),
						ObjectField.class));
				setObjectFolderExternalReferenceCode(
					serviceBuilderObjectDefinition::
						getObjectFolderExternalReferenceCode);
				setObjectLayouts(
					() -> TransformUtil.transformToArray(
						_objectLayoutLocalService.getObjectLayouts(
							serviceBuilderObjectDefinition.
								getObjectDefinitionId()),
						objectLayout -> ObjectLayoutUtil.toObjectLayout(
							null, _objectDefinitionLocalService,
							_objectFieldLocalService,
							_objectRelationshipLocalService, objectLayout),
						ObjectLayout.class));
				setObjectRelationships(
					() -> TransformUtil.transformToArray(
						_objectRelationshipLocalService.getObjectRelationships(
							serviceBuilderObjectDefinition.
								getObjectDefinitionId(),
							QueryUtil.ALL_POS, QueryUtil.ALL_POS),
						objectRelationship ->
							_objectRelationshipDTOConverter.toDTO(
								new DefaultDTOConverterContext(
									false, null, null, null, locale, null,
									null),
								objectRelationship),
						ObjectRelationship.class));
				setObjectValidationRules(
					() -> TransformUtil.transformToArray(
						_objectValidationRuleLocalService.
							getObjectValidationRules(
								serviceBuilderObjectDefinition.
									getObjectDefinitionId()),
						objectValidationRule ->
							_objectValidationRuleDTOConverter.toDTO(
								new DefaultDTOConverterContext(
									false, null, null, null, locale, null,
									null),
								objectValidationRule),
						ObjectValidationRule.class));
				setObjectViews(
					() -> TransformUtil.transformToArray(
						_objectViewLocalService.getObjectViews(
							serviceBuilderObjectDefinition.
								getObjectDefinitionId()),
						objectView -> _objectViewDTOConverter.toDTO(
							new DefaultDTOConverterContext(
								false, null, null, null, locale, null, null),
							objectView),
						ObjectView.class));
				setPanelCategoryKey(
					serviceBuilderObjectDefinition::getPanelCategoryKey);
				setParameterRequired(
					() -> finalRESTContextPath.matches(".*/\\{\\w+}/.*"));
				setPermissions(
					() -> NestedFieldsSupplier.supply(
						"permissions",
						nestedFieldNames -> {
							String permissionName =
								com.liferay.object.model.ObjectDefinition.class.
									getName();

							_permissionService.checkPermission(
								user.getGroupId(), permissionName,
								serviceBuilderObjectDefinition.
									getObjectDefinitionId());

							Collection<Permission> permissions =
								PermissionUtil.getPermissions(
									serviceBuilderObjectDefinition.
										getCompanyId(),
									_resourceActionLocalService.
										getResourceActions(permissionName),
									serviceBuilderObjectDefinition.
										getObjectDefinitionId(),
									permissionName, null);

							return permissions.toArray(new Permission[0]);
						}));
				setPluralLabel(
					() -> LocalizedMapUtil.getLanguageIdMap(
						serviceBuilderObjectDefinition.getPluralLabelMap()));
				setPortlet(serviceBuilderObjectDefinition::isPortlet);
				setRestContextPath(() -> finalRESTContextPath);
				setRootObjectDefinitionExternalReferenceCode(
					serviceBuilderObjectDefinition::
						getRootObjectDefinitionExternalReferenceCode);
				setScope(serviceBuilderObjectDefinition::getScope);
				setStatus(
					() -> new Status() {
						{
							setCode(serviceBuilderObjectDefinition::getStatus);
							setLabel(
								() -> WorkflowConstants.getStatusLabel(
									serviceBuilderObjectDefinition.
										getStatus()));
							setLabel_i18n(
								() -> LanguageUtil.get(
									LanguageResources.getResourceBundle(locale),
									WorkflowConstants.getStatusLabel(
										serviceBuilderObjectDefinition.
											getStatus())));
						}
					});
				setStorageType(
					() -> {
						if (!FeatureFlagManagerUtil.isEnabled(
								serviceBuilderObjectDefinition.getCompanyId(),
								"LPS-135430")) {

							return null;
						}

						return serviceBuilderObjectDefinition.getStorageType();
					});
				setSystem(serviceBuilderObjectDefinition::isSystem);
				setTitleObjectFieldName(
					() -> {
						com.liferay.object.model.ObjectField
							serviceBuilderObjectField =
								_objectFieldLocalService.fetchObjectField(
									serviceBuilderObjectDefinition.
										getTitleObjectFieldId());

						if (serviceBuilderObjectField == null) {
							return null;
						}

						return serviceBuilderObjectField.getName();
					});
				setWorkflowDefinitionLinks(
					() -> {
						List
							<com.liferay.portal.kernel.model.
								WorkflowDefinitionLink>
									serviceBuilderWorkflowDefinitionLinks =
										_workflowDefinitionLinkLocalService.
											getWorkflowDefinitionLinks(
												serviceBuilderObjectDefinition.
													getCompanyId(),
												serviceBuilderObjectDefinition.
													getClassName());
						boolean workflowDefinitionExternalReferenceCodeEnabled =
							FeatureFlagManagerUtil.isEnabled(
								serviceBuilderObjectDefinition.getCompanyId(),
								"LPD-49856");

						return TransformUtil.transformToArray(
							serviceBuilderWorkflowDefinitionLinks,
							serviceBuilderWorkflowDefinitionLink ->
								new WorkflowDefinitionLink() {
									{
										setGroupExternalReferenceCode(
											() -> {
												Group group =
													_groupLocalService.
														fetchGroup(
															serviceBuilderWorkflowDefinitionLink.
																getGroupId());

												if (group != null) {
													return group.
														getExternalReferenceCode();
												}

												return StringPool.BLANK;
											});
										setWorkflowDefinitionExternalReferenceCode(
											() -> {
												if (!workflowDefinitionExternalReferenceCodeEnabled) {
													return null;
												}

												return _getWorkflowDefinitionExternalReferenceCode(
													serviceBuilderObjectDefinition.
														getCompanyId(),
													serviceBuilderWorkflowDefinitionLink.
														getWorkflowDefinitionName());
											});
										setWorkflowDefinitionName(
											serviceBuilderWorkflowDefinitionLink::
												getWorkflowDefinitionName);
									}
								},
							WorkflowDefinitionLink.class);
					});
			}
		};
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_serviceTrackerList = ServiceTrackerListFactory.open(
			bundleContext, ObjectDefinitionLabelKeyProvider.class);
	}

	@Deactivate
	protected void deactivate() {
		_serviceTrackerList.close();
	}

	private Map<Locale, String> _getLabelMap(
		com.liferay.object.model.ObjectDefinition
			serviceBuilderObjectDefinition) {

		Map<Locale, String> labelMap =
			serviceBuilderObjectDefinition.getLabelMap();

		if (!serviceBuilderObjectDefinition.isModifiableAndSystem()) {
			return labelMap;
		}

		for (ObjectDefinitionLabelKeyProvider objectDefinitionLabelKeyProvider :
				_serviceTrackerList) {

			String objectDefinitionLabelKey =
				objectDefinitionLabelKeyProvider.getObjectDefinitionLabelKey(
					serviceBuilderObjectDefinition.getExternalReferenceCode());

			if (Validator.isNull(objectDefinitionLabelKey)) {
				continue;
			}

			for (Locale availableLocale : LanguageUtil.getAvailableLocales()) {
				labelMap.putIfAbsent(
					availableLocale,
					LanguageUtil.get(
						availableLocale, objectDefinitionLabelKey));
			}
		}

		return labelMap;
	}

	private String _getWorkflowDefinitionExternalReferenceCode(
		long companyId, String workflowDefinitionName) {

		try {
			WorkflowDefinition workflowDefinition =
				_workflowDefinitionManager.liberalGetLatestWorkflowDefinition(
					companyId, workflowDefinitionName);

			return workflowDefinition.getExternalReferenceCode();
		}
		catch (WorkflowException workflowException) {
			if (_log.isDebugEnabled()) {
				_log.debug(workflowException);
			}

			return null;
		}
	}

	private ObjectDefinitionSetting _toObjectDefinitionSetting(
		com.liferay.object.model.ObjectDefinitionSetting
			serviceBuilderObjectDefinitionSetting) {

		if (serviceBuilderObjectDefinitionSetting == null) {
			return null;
		}

		if (StringUtil.equals(
				ObjectDefinitionSettingConstants.NAME_ACCEPTED_GROUP_IDS,
				serviceBuilderObjectDefinitionSetting.getName())) {

			return _toObjectDefinitionSetting(
				ObjectDefinitionSettingConstants.
					NAME_ACCEPTED_GROUP_EXTERNAL_REFERENCE_CODES,
				groupId -> {
					Group group = _groupLocalService.getGroup(
						GetterUtil.getLong(groupId));

					return group.getExternalReferenceCode();
				},
				serviceBuilderObjectDefinitionSetting.getValue());
		}
		else if (StringUtil.equals(
					ObjectDefinitionSettingConstants.
						NAME_ROOT_OBJECT_DEFINITION_IDS,
					serviceBuilderObjectDefinitionSetting.getName())) {

			return _toObjectDefinitionSetting(
				ObjectDefinitionSettingConstants.
					NAME_ROOT_OBJECT_DEFINITION_EXTERNAL_REFERENCE_CODES,
				rootObjectDefinitionId -> {
					com.liferay.object.model.ObjectDefinition
						serviceBuilderObjectDefinition =
							_objectDefinitionLocalService.getObjectDefinition(
								GetterUtil.getLong(rootObjectDefinitionId));

					return serviceBuilderObjectDefinition.
						getExternalReferenceCode();
				},
				serviceBuilderObjectDefinitionSetting.getValue());
		}

		ObjectDefinitionSetting objectDefinitionSetting =
			new ObjectDefinitionSetting();

		objectDefinitionSetting.setName(
			serviceBuilderObjectDefinitionSetting::getName);
		objectDefinitionSetting.setValue(
			serviceBuilderObjectDefinitionSetting::getValue);

		return objectDefinitionSetting;
	}

	private ObjectDefinitionSetting _toObjectDefinitionSetting(
		String name, UnsafeFunction<String, String, Exception> unsafeFunction,
		String value) {

		if (Objects.equals(value, StringPool.BLANK)) {
			return null;
		}

		ObjectDefinitionSetting objectDefinitionSetting =
			new ObjectDefinitionSetting();

		objectDefinitionSetting.setName(() -> name);
		objectDefinitionSetting.setValue(
			() -> StringUtil.merge(
				TransformUtil.transform(
					_commaSeparatorPattern.split(value), unsafeFunction,
					String.class)));

		return objectDefinitionSetting;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		ObjectDefinitionDTOConverter.class);

	private static final Pattern _commaSeparatorPattern = Pattern.compile(
		"\\s*,\\s*");

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private Localization _localization;

	@Reference
	private NotificationTemplateLocalService _notificationTemplateLocalService;

	@Reference
	private ObjectActionLocalService _objectActionLocalService;

	@Reference
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Reference(target = DTOConverterConstants.OBJECT_FIELD_DTO_CONVERTER)
	private DTOConverter<com.liferay.object.model.ObjectField, ObjectField>
		_objectFieldDTOConverter;

	@Reference
	private ObjectFieldLocalService _objectFieldLocalService;

	@Reference
	private ObjectLayoutLocalService _objectLayoutLocalService;

	@Reference(target = DTOConverterConstants.OBJECT_RELATIONSHIP_DTO_CONVERTER)
	private DTOConverter
		<com.liferay.object.model.ObjectRelationship, ObjectRelationship>
			_objectRelationshipDTOConverter;

	@Reference
	private ObjectRelationshipLocalService _objectRelationshipLocalService;

	@Reference(
		target = DTOConverterConstants.OBJECT_VALIDATION_RULE_DTO_CONVERTER
	)
	private DTOConverter
		<com.liferay.object.model.ObjectValidationRule, ObjectValidationRule>
			_objectValidationRuleDTOConverter;

	@Reference
	private ObjectValidationRuleLocalService _objectValidationRuleLocalService;

	@Reference(target = DTOConverterConstants.OBJECT_VIEW_DTO_CONVERTER)
	private DTOConverter<com.liferay.object.model.ObjectView, ObjectView>
		_objectViewDTOConverter;

	@Reference
	private ObjectViewLocalService _objectViewLocalService;

	@Reference
	private PermissionService _permissionService;

	@Reference
	private Portal _portal;

	@Reference
	private ResourceActionLocalService _resourceActionLocalService;

	private ServiceTrackerList<ObjectDefinitionLabelKeyProvider>
		_serviceTrackerList;

	@Reference
	private SystemObjectDefinitionManagerRegistry
		_systemObjectDefinitionManagerRegistry;

	@Reference
	private UserLocalService _userLocalService;

	@Reference
	private WorkflowDefinitionLinkLocalService
		_workflowDefinitionLinkLocalService;

	@Reference
	private WorkflowDefinitionManager _workflowDefinitionManager;

}