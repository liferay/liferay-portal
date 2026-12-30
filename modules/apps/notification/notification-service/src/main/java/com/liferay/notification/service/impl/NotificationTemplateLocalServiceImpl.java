/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.notification.service.impl;

import com.liferay.notification.constants.NotificationConstants;
import com.liferay.notification.constants.NotificationRecipientConstants;
import com.liferay.notification.constants.NotificationRecipientSettingConstants;
import com.liferay.notification.constants.NotificationTemplateConstants;
import com.liferay.notification.context.NotificationContext;
import com.liferay.notification.exception.NotificationTemplateDescriptionException;
import com.liferay.notification.exception.NotificationTemplateEditorTypeException;
import com.liferay.notification.exception.NotificationTemplateExternalReferenceCodeException;
import com.liferay.notification.exception.NotificationTemplateNameException;
import com.liferay.notification.exception.NotificationTemplateSubjectException;
import com.liferay.notification.internal.template.util.NotificationTemplateUtil;
import com.liferay.notification.model.NotificationQueueEntry;
import com.liferay.notification.model.NotificationRecipient;
import com.liferay.notification.model.NotificationRecipientSetting;
import com.liferay.notification.model.NotificationTemplate;
import com.liferay.notification.model.NotificationTemplateAttachment;
import com.liferay.notification.service.NotificationRecipientLocalService;
import com.liferay.notification.service.NotificationRecipientSettingLocalService;
import com.liferay.notification.service.NotificationTemplateAttachmentLocalService;
import com.liferay.notification.service.base.NotificationTemplateLocalServiceBaseImpl;
import com.liferay.notification.service.persistence.NotificationQueueEntryPersistence;
import com.liferay.notification.service.persistence.NotificationTemplateAttachmentPersistence;
import com.liferay.notification.type.NotificationType;
import com.liferay.notification.type.NotificationTypeServiceTracker;
import com.liferay.notification.util.NotificationRecipientSettingUtil;
import com.liferay.object.definition.util.ObjectDefinitionUtil;
import com.liferay.portal.aop.AopService;
import com.liferay.portal.kernel.dao.orm.ActionableDynamicQuery;
import com.liferay.portal.kernel.dao.orm.RestrictionsFactoryUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.ResourceAction;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.ResourcePermission;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.SystemEventConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.search.Indexable;
import com.liferay.portal.kernel.search.IndexableType;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.PermissionService;
import com.liferay.portal.kernel.service.ResourceActionLocalService;
import com.liferay.portal.kernel.service.ResourceLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.permission.ModelPermissions;
import com.liferay.portal.kernel.systemevent.SystemEvent;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gabriel Albuquerque
 * @author Gustavo Lima
 */
@Component(
	property = "model.class.name=com.liferay.notification.model.NotificationTemplate",
	service = AopService.class
)
public class NotificationTemplateLocalServiceImpl
	extends NotificationTemplateLocalServiceBaseImpl {

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public NotificationTemplate addAssigneeNotificationTemplate(
			String externalReferenceCode, long userId, String termName)
		throws PortalException {

		User user = _userLocalService.getUser(userId);

		NotificationTemplate notificationTemplate = _addNotificationTemplate(
			externalReferenceCode, user,
			_language.get(
				LocaleUtil.getDefault(), "you-have-been-assigned-to-an-entry"),
			"Assignee Notification", NotificationRecipientConstants.TYPE_TERM,
			_language.get(LocaleUtil.getDefault(), "you-have-a-new-assignment"),
			true, NotificationConstants.TYPE_USER_NOTIFICATION);

		NotificationRecipient notificationRecipient =
			_notificationRecipientLocalService.addNotificationRecipient(
				user.getUserId(),
				_portal.getClassNameId(NotificationTemplate.class),
				notificationTemplate.getNotificationTemplateId());

		_notificationRecipientSettingLocalService.
			addNotificationRecipientSetting(
				user.getUserId(),
				notificationRecipient.getNotificationRecipientId(),
				NotificationRecipientSettingConstants.NAME_TERM, termName);

		return notificationTemplate;
	}

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public NotificationTemplate addNotificationTemplate(
			NotificationContext notificationContext)
		throws PortalException {

		NotificationTemplate notificationTemplate =
			notificationContext.getNotificationTemplate();

		NotificationTemplateUtil.validateInvokerBundle(
			"Only allowed bundles can add system notification templates",
			notificationTemplate.isSystem());

		_validate(notificationContext);

		notificationTemplate.setNotificationTemplateId(
			counterLocalService.increment());
		notificationTemplate.setNew(true);

		notificationTemplate = notificationTemplatePersistence.update(
			notificationTemplate);

		_resourceLocalService.addResources(
			notificationTemplate.getCompanyId(),
			GroupConstants.DEFAULT_PARENT_GROUP_ID,
			notificationTemplate.getUserId(),
			NotificationTemplate.class.getName(),
			notificationTemplate.getNotificationTemplateId(), false, true,
			true);

		_updateResourcePermissions(notificationContext, notificationTemplate);

		NotificationRecipient notificationRecipient =
			notificationContext.getNotificationRecipient();

		notificationRecipient.setNotificationRecipientId(
			counterLocalService.increment());
		notificationRecipient.setClassNameId(
			_portal.getClassNameId(NotificationTemplate.class));
		notificationRecipient.setClassPK(
			notificationTemplate.getNotificationTemplateId());

		notificationRecipient =
			_notificationRecipientLocalService.updateNotificationRecipient(
				notificationRecipient);

		for (NotificationRecipientSetting notificationRecipientSetting :
				notificationContext.getNotificationRecipientSettings()) {

			notificationRecipientSetting.setNotificationRecipientSettingId(
				counterLocalService.increment());
			notificationRecipientSetting.setNotificationRecipientId(
				notificationRecipient.getNotificationRecipientId());

			_notificationRecipientSettingLocalService.
				updateNotificationRecipientSetting(
					notificationRecipientSetting);
		}

		for (long attachmentObjectFieldId :
				notificationContext.getAttachmentObjectFieldIds()) {

			_notificationTemplateAttachmentLocalService.
				addNotificationTemplateAttachment(
					notificationTemplate.getCompanyId(),
					notificationTemplate.getNotificationTemplateId(),
					attachmentObjectFieldId);
		}

		return notificationTemplate;
	}

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public NotificationTemplate addNotificationTemplate(
			String externalReferenceCode, long userId, String type)
		throws PortalException {

		User user = _userLocalService.getUser(userId);

		NotificationTemplate notificationTemplate = _addNotificationTemplate(
			externalReferenceCode, user, null, externalReferenceCode, null,
			null, false, type);

		NotificationRecipient notificationRecipient =
			_notificationRecipientLocalService.addNotificationRecipient(
				user.getUserId(),
				_portal.getClassNameId(NotificationTemplate.class),
				notificationTemplate.getNotificationTemplateId());

		_notificationRecipientSettingLocalService.
			addNotificationRecipientSetting(
				user.getUserId(),
				notificationRecipient.getNotificationRecipientId(),
				NotificationRecipientSettingConstants.NAME_FROM,
				externalReferenceCode);
		_notificationRecipientSettingLocalService.
			addNotificationRecipientSetting(
				user.getUserId(),
				notificationRecipient.getNotificationRecipientId(),
				NotificationRecipientSettingConstants.NAME_FROM_NAME,
				LocalizedMapUtil.getLocalizedMap(externalReferenceCode));
		_notificationRecipientSettingLocalService.
			addNotificationRecipientSetting(
				user.getUserId(),
				notificationRecipient.getNotificationRecipientId(),
				NotificationRecipientSettingConstants.NAME_TO,
				LocalizedMapUtil.getLocalizedMap(externalReferenceCode));

		return notificationTemplate;
	}

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public NotificationTemplate addSubscriptionNotificationTemplate(
			String externalReferenceCode, long userId)
		throws PortalException {

		Map<String, Map<String, String>> subscriptionNotificationTemplates =
			NotificationTemplateConstants.
				getSubscriptionNotificationTemplates();
		User user = _userLocalService.getUser(userId);

		NotificationTemplate notificationTemplate = _addNotificationTemplate(
			externalReferenceCode, user,
			MapUtil.getString(
				subscriptionNotificationTemplates.get(externalReferenceCode),
				"body"),
			MapUtil.getString(
				subscriptionNotificationTemplates.get(externalReferenceCode),
				"name"),
			NotificationRecipientConstants.TYPE_EMAIL,
			MapUtil.getString(
				subscriptionNotificationTemplates.get(externalReferenceCode),
				"subject"),
			true, NotificationConstants.TYPE_EMAIL);

		NotificationRecipient notificationRecipient =
			_notificationRecipientLocalService.addNotificationRecipient(
				user.getUserId(),
				_portal.getClassNameId(NotificationTemplate.class),
				notificationTemplate.getNotificationTemplateId());

		_notificationRecipientSettingLocalService.
			addNotificationRecipientSetting(
				user.getUserId(),
				notificationRecipient.getNotificationRecipientId(),
				NotificationRecipientSettingConstants.NAME_FROM,
				"team@liferay.com");
		_notificationRecipientSettingLocalService.
			addNotificationRecipientSetting(
				user.getUserId(),
				notificationRecipient.getNotificationRecipientId(),
				NotificationRecipientSettingConstants.NAME_FROM_NAME,
				LocalizedMapUtil.getLocalizedMap("Liferay Team"));
		_notificationRecipientSettingLocalService.
			addNotificationRecipientSetting(
				user.getUserId(),
				notificationRecipient.getNotificationRecipientId(),
				NotificationRecipientSettingConstants.NAME_SINGLE_RECIPIENT,
				Boolean.TRUE.toString());
		_notificationRecipientSettingLocalService.
			addNotificationRecipientSetting(
				user.getUserId(),
				notificationRecipient.getNotificationRecipientId(),
				NotificationRecipientSettingConstants.NAME_TO_TYPE,
				NotificationRecipientConstants.TYPE_SUBSCRIBERS);

		return notificationTemplate;
	}

	@Override
	public void deleteCompanyNotificationTemplates(long companyId)
		throws PortalException {

		ActionableDynamicQuery actionableDynamicQuery =
			getActionableDynamicQuery();

		actionableDynamicQuery.setAddCriteriaMethod(
			dynamicQuery -> dynamicQuery.add(
				RestrictionsFactoryUtil.eq("companyId", companyId)));
		actionableDynamicQuery.setPerformActionMethod(
			(NotificationTemplate notificationTemplate) ->
				deleteNotificationTemplate(notificationTemplate));

		actionableDynamicQuery.performActions();
	}

	@Override
	public NotificationTemplate deleteNotificationTemplate(
			long notificationTemplateId)
		throws PortalException {

		NotificationTemplate notificationTemplate =
			notificationTemplatePersistence.findByPrimaryKey(
				notificationTemplateId);

		return notificationTemplateLocalService.deleteNotificationTemplate(
			notificationTemplate);
	}

	@Indexable(type = IndexableType.DELETE)
	@Override
	@SystemEvent(type = SystemEventConstants.TYPE_DELETE)
	public NotificationTemplate deleteNotificationTemplate(
			NotificationTemplate notificationTemplate)
		throws PortalException {

		NotificationTemplateUtil.validateInvokerBundle(
			"Only allowed bundles can delete system notification templates",
			notificationTemplate.isSystem());

		notificationTemplate = notificationTemplatePersistence.remove(
			notificationTemplate);

		_resourceLocalService.deleteResource(
			notificationTemplate, ResourceConstants.SCOPE_INDIVIDUAL);

		NotificationRecipient notificationRecipient =
			notificationTemplate.fetchNotificationRecipient();

		if (notificationRecipient != null) {
			_notificationRecipientLocalService.deleteNotificationRecipient(
				notificationRecipient);

			for (NotificationRecipientSetting notificationRecipientSetting :
					notificationRecipient.getNotificationRecipientSettings()) {

				_notificationRecipientSettingLocalService.
					deleteNotificationRecipientSetting(
						notificationRecipientSetting);
			}
		}

		List<NotificationQueueEntry> notificationQueueEntries =
			_notificationQueueEntryPersistence.findByNotificationTemplateId(
				notificationTemplate.getNotificationTemplateId());

		for (NotificationQueueEntry notificationQueueEntry :
				notificationQueueEntries) {

			notificationQueueEntry.setNotificationTemplateId(0);

			_notificationQueueEntryPersistence.update(notificationQueueEntry);
		}

		_notificationTemplateAttachmentPersistence.
			removeByNotificationTemplateId(
				notificationTemplate.getNotificationTemplateId());

		return notificationTemplate;
	}

	@Override
	public NotificationTemplate getNotificationTemplate(
			long notificationTemplateId)
		throws PortalException {

		return notificationTemplatePersistence.findByPrimaryKey(
			notificationTemplateId);
	}

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public NotificationTemplate updateNotificationTemplate(
			NotificationContext notificationContext)
		throws PortalException {

		NotificationTemplate notificationTemplate =
			notificationContext.getNotificationTemplate();

		String name = notificationTemplate.getName();

		notificationTemplate = notificationTemplatePersistence.findByPrimaryKey(
			notificationTemplate.getNotificationTemplateId());

		_validate(notificationContext);

		NotificationRecipient notificationRecipient =
			_notificationRecipientLocalService.updateNotificationRecipient(
				notificationContext.getNotificationRecipient());

		if (notificationTemplate.isSystem() &&
			!ObjectDefinitionUtil.isInvokerBundleAllowed()) {

			notificationTemplate.setName(name);

			Map<String, Object> notificationRecipientSettings =
				NotificationRecipientSettingUtil.toMap(
					notificationContext.getNotificationRecipientSettings());

			_notificationRecipientSettingLocalService.
				updateNotificationRecipientSetting(
					notificationRecipient.getNotificationRecipientId(),
					NotificationRecipientSettingConstants.NAME_FROM,
					notificationRecipientSettings.get(
						NotificationRecipientSettingConstants.NAME_FROM));
			_notificationRecipientSettingLocalService.
				updateNotificationRecipientSetting(
					notificationRecipient.getNotificationRecipientId(),
					NotificationRecipientSettingConstants.NAME_FROM_NAME,
					notificationRecipientSettings.get(
						NotificationRecipientSettingConstants.NAME_FROM_NAME));

			return notificationTemplatePersistence.update(notificationTemplate);
		}

		for (NotificationRecipientSetting notificationRecipientSetting :
				notificationRecipient.getNotificationRecipientSettings()) {

			_notificationRecipientSettingLocalService.
				deleteNotificationRecipientSetting(
					notificationRecipientSetting.
						getNotificationRecipientSettingId());
		}

		for (NotificationRecipientSetting notificationRecipientSetting :
				notificationContext.getNotificationRecipientSettings()) {

			notificationRecipientSetting.setNotificationRecipientSettingId(
				counterLocalService.increment());

			_notificationRecipientSettingLocalService.
				updateNotificationRecipientSetting(
					notificationRecipientSetting);
		}

		notificationTemplate = notificationTemplatePersistence.update(
			notificationContext.getNotificationTemplate());

		List<Long> oldAttachmentObjectFieldIds = new ArrayList<>();

		for (NotificationTemplateAttachment notificationTemplateAttachment :
				_notificationTemplateAttachmentPersistence.
					findByNotificationTemplateId(
						notificationTemplate.getNotificationTemplateId())) {

			if (ListUtil.exists(
					notificationContext.getAttachmentObjectFieldIds(),
					attachmentObjectFieldId -> Objects.equals(
						attachmentObjectFieldId,
						notificationTemplateAttachment.getObjectFieldId()))) {

				oldAttachmentObjectFieldIds.add(
					notificationTemplateAttachment.getObjectFieldId());

				continue;
			}

			_notificationTemplateAttachmentPersistence.remove(
				notificationTemplateAttachment);
		}

		for (long attachmentObjectFieldId :
				ListUtil.remove(
					notificationContext.getAttachmentObjectFieldIds(),
					oldAttachmentObjectFieldIds)) {

			_notificationTemplateAttachmentLocalService.
				addNotificationTemplateAttachment(
					notificationTemplate.getCompanyId(),
					notificationTemplate.getNotificationTemplateId(),
					attachmentObjectFieldId);
		}

		_updateResourcePermissions(notificationContext, notificationTemplate);

		return notificationTemplate;
	}

	private NotificationTemplate _addNotificationTemplate(
			String externalReferenceCode, User user, String body, String name,
			String recipientType, String subject, boolean system, String type)
		throws PortalException {

		NotificationTemplate notificationTemplate =
			notificationTemplatePersistence.create(
				counterLocalService.increment());

		notificationTemplate.setExternalReferenceCode(externalReferenceCode);
		notificationTemplate.setCompanyId(user.getCompanyId());
		notificationTemplate.setUserId(user.getUserId());
		notificationTemplate.setUserName(user.getFullName());

		if (body != null) {
			notificationTemplate.setBodyMap(
				LocalizedMapUtil.getLocalizedMap(body));
		}

		notificationTemplate.setEditorType(
			NotificationTemplateConstants.EDITOR_TYPE_RICH_TEXT);
		notificationTemplate.setName(name);

		if (recipientType != null) {
			notificationTemplate.setRecipientType(recipientType);
		}

		if (subject != null) {
			notificationTemplate.setSubjectMap(
				LocalizedMapUtil.getLocalizedMap(subject));
		}

		notificationTemplate.setSystem(system);
		notificationTemplate.setType(type);

		notificationTemplate = notificationTemplatePersistence.update(
			notificationTemplate);

		_resourceLocalService.addResources(
			notificationTemplate.getCompanyId(), 0,
			notificationTemplate.getUserId(),
			NotificationTemplate.class.getName(),
			notificationTemplate.getNotificationTemplateId(), false, true,
			true);

		return notificationTemplate;
	}

	private void _updateResourcePermissions(
			NotificationContext notificationContext,
			NotificationTemplate notificationTemplate)
		throws PortalException {

		ModelPermissions modelPermissions =
			notificationContext.getModelPermissions();

		if (modelPermissions == null) {
			return;
		}

		String permissionName = NotificationTemplate.class.getName();
		String primKey = String.valueOf(
			notificationTemplate.getNotificationTemplateId());

		_permissionService.checkPermission(
			GroupConstants.DEFAULT_PARENT_GROUP_ID, permissionName, primKey);

		List<ResourceAction> resourceActions =
			_resourceActionLocalService.getResourceActions(permissionName);
		Collection<String> roleNames = modelPermissions.getRoleNames();

		for (ResourcePermission resourcePermission :
				_resourcePermissionLocalService.getResourcePermissions(
					notificationTemplate.getCompanyId(), permissionName,
					ResourceConstants.SCOPE_INDIVIDUAL, primKey)) {

			Role role = _roleLocalService.fetchRole(
				resourcePermission.getRoleId());

			if ((role == null) || roleNames.contains(role.getName())) {
				continue;
			}

			for (ResourceAction resourceAction : resourceActions) {
				_resourcePermissionLocalService.removeResourcePermission(
					notificationTemplate.getCompanyId(), permissionName,
					ResourceConstants.SCOPE_INDIVIDUAL, primKey,
					role.getRoleId(), resourceAction.getActionId());
			}
		}

		_resourcePermissionLocalService.updateResourcePermissions(
			notificationTemplate.getCompanyId(),
			GroupConstants.DEFAULT_PARENT_GROUP_ID, permissionName, primKey,
			modelPermissions);
	}

	private void _validate(NotificationContext notificationContext)
		throws PortalException {

		NotificationTemplate notificationTemplate =
			notificationContext.getNotificationTemplate();

		if (!FeatureFlagManagerUtil.isEnabled(
				notificationContext.getCompanyId(), "LPD-62272") &&
			!notificationTemplate.isSystem() &&
			StringUtil.startsWith(
				notificationTemplate.getExternalReferenceCode(),
				NotificationTemplateConstants.
					EXTERNAL_REFERENCE_CODE_PREFIX_SYSTEM_NOTIFICATION_TEMPLATE)) {

			Group group = _groupLocalService.fetchGroup(
				notificationContext.getCompanyId(), GroupConstants.DSR);

			if (group == null) {
				throw new NotificationTemplateExternalReferenceCodeException.
					MustNotStartWithPrefix();
			}
		}

		String description = notificationTemplate.getDescription();

		if (description.length() > 255) {
			throw new NotificationTemplateDescriptionException(
				"The description cannot contain more than 255 characters");
		}

		if (Validator.isNull(notificationTemplate.getEditorType())) {
			throw new NotificationTemplateEditorTypeException(
				"Editor type is null");
		}

		if (Validator.isNull(notificationTemplate.getName())) {
			throw new NotificationTemplateNameException("Name is null");
		}

		if (Validator.isNull(notificationTemplate.getSubject())) {
			throw new NotificationTemplateSubjectException("Subject is null");
		}

		NotificationType notificationType =
			_notificationTypeServiceTracker.getNotificationType(
				notificationContext.getType());

		if (notificationType != null) {
			notificationType.validateNotificationTemplate(notificationContext);
		}
	}

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private Language _language;

	@Reference
	private NotificationQueueEntryPersistence
		_notificationQueueEntryPersistence;

	@Reference
	private NotificationRecipientLocalService
		_notificationRecipientLocalService;

	@Reference
	private NotificationRecipientSettingLocalService
		_notificationRecipientSettingLocalService;

	@Reference
	private NotificationTemplateAttachmentLocalService
		_notificationTemplateAttachmentLocalService;

	@Reference
	private NotificationTemplateAttachmentPersistence
		_notificationTemplateAttachmentPersistence;

	@Reference
	private NotificationTypeServiceTracker _notificationTypeServiceTracker;

	@Reference
	private PermissionService _permissionService;

	@Reference
	private Portal _portal;

	@Reference
	private ResourceActionLocalService _resourceActionLocalService;

	@Reference
	private ResourceLocalService _resourceLocalService;

	@Reference
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Reference
	private RoleLocalService _roleLocalService;

	@Reference
	private UserLocalService _userLocalService;

}