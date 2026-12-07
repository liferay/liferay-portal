/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.dynamic.data.mapping.internal.security.permission.resource;

import com.liferay.dynamic.data.mapping.constants.DDMActionKeys;
import com.liferay.dynamic.data.mapping.constants.DDMConstants;
import com.liferay.dynamic.data.mapping.model.DDMFormInstance;
import com.liferay.dynamic.data.mapping.model.DDMFormInstanceRecord;
import com.liferay.dynamic.data.mapping.model.DDMFormInstanceRecordVersion;
import com.liferay.dynamic.data.mapping.service.DDMFormInstanceRecordLocalService;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.resource.BaseModelResourcePermissionWrapper;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermissionFactory;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermissionLogic;
import com.liferay.portal.kernel.security.permission.resource.PortletResourcePermission;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.kernel.workflow.permission.WorkflowPermissionUtil;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Rafael Praxedes
 */
@Component(
	property = "model.class.name=com.liferay.dynamic.data.mapping.model.DDMFormInstanceRecord",
	service = ModelResourcePermission.class
)
public class DDMFormInstanceRecordModelResourcePermissionWrapper
	extends BaseModelResourcePermissionWrapper<DDMFormInstanceRecord> {

	@Override
	protected ModelResourcePermission<DDMFormInstanceRecord>
		doGetModelResourcePermission() {

		return ModelResourcePermissionFactory.create(
			DDMFormInstanceRecord.class,
			DDMFormInstanceRecord::getFormInstanceRecordId,
			_ddmFormInstanceRecordLocalService::getDDMFormInstanceRecord,
			_portletResourcePermission,
			(modelResourcePermission, consumer) -> {
				consumer.accept(
					new DDMFormInstanceRecordAutosavedModelResourcePermissionLogic());
				consumer.accept(
					new DDMFormInstanceRecordOwnerModelResourcePermissionLogic());
				consumer.accept(
					new DDMFormInstanceRecordWorkflowedModelResourcePermissionLogic());
				consumer.accept(
					new DDMFormInstanceRecordInheritanceModelResourcePermissionLogic());
			});
	}

	@Reference(
		target = "(model.class.name=com.liferay.dynamic.data.mapping.model.DDMFormInstance)"
	)
	private ModelResourcePermission<DDMFormInstance>
		_ddmFormInstanceModelResourcePermission;

	@Reference
	private DDMFormInstanceRecordLocalService
		_ddmFormInstanceRecordLocalService;

	@Reference(target = "(resource.name=" + DDMConstants.RESOURCE_NAME + ")")
	private PortletResourcePermission _portletResourcePermission;

	private class DDMFormInstanceRecordAutosavedModelResourcePermissionLogic
		implements ModelResourcePermissionLogic<DDMFormInstanceRecord> {

		@Override
		public Boolean contains(
				PermissionChecker permissionChecker, String name,
				DDMFormInstanceRecord formInstanceRecord, String actionId)
			throws PortalException {

			if (!actionId.equals(ActionKeys.UPDATE)) {
				return null;
			}

			if ((formInstanceRecord.getStatus() ==
					WorkflowConstants.STATUS_DRAFT) &&
				(formInstanceRecord.getUserId() ==
					permissionChecker.getUserId())) {

				return true;
			}

			return null;
		}

	}

	private class DDMFormInstanceRecordInheritanceModelResourcePermissionLogic
		implements ModelResourcePermissionLogic<DDMFormInstanceRecord> {

		@Override
		public Boolean contains(
				PermissionChecker permissionChecker, String name,
				DDMFormInstanceRecord formInstanceRecord, String actionId)
			throws PortalException {

			return _ddmFormInstanceModelResourcePermission.contains(
				permissionChecker, formInstanceRecord.getFormInstance(),
				actionId);
		}

	}

	private class DDMFormInstanceRecordOwnerModelResourcePermissionLogic
		implements ModelResourcePermissionLogic<DDMFormInstanceRecord> {

		@Override
		public Boolean contains(
				PermissionChecker permissionChecker, String name,
				DDMFormInstanceRecord formInstanceRecord, String actionId)
			throws PortalException {

			if (!actionId.equals(ActionKeys.UPDATE) ||
				(formInstanceRecord.getUserId() !=
					permissionChecker.getUserId()) ||
				!permissionChecker.isSignedIn()) {

				return null;
			}

			if (_ddmFormInstanceModelResourcePermission.contains(
					permissionChecker, formInstanceRecord.getFormInstance(),
					DDMActionKeys.ADD_FORM_INSTANCE_RECORD)) {

				return true;
			}

			return null;
		}

	}

	private class DDMFormInstanceRecordWorkflowedModelResourcePermissionLogic
		implements ModelResourcePermissionLogic<DDMFormInstanceRecord> {

		@Override
		public Boolean contains(
				PermissionChecker permissionChecker, String name,
				DDMFormInstanceRecord formInstanceRecord, String actionId)
			throws PortalException {

			if (!actionId.equals(ActionKeys.UPDATE) ||
				!permissionChecker.isSignedIn()) {

				return null;
			}

			DDMFormInstanceRecordVersion ddmFormInstanceRecordVersion =
				formInstanceRecord.getFormInstanceRecordVersion();

			if (ddmFormInstanceRecordVersion.isPending() &&
				_ddmFormInstanceModelResourcePermission.contains(
					permissionChecker, formInstanceRecord.getFormInstance(),
					DDMActionKeys.ADD_FORM_INSTANCE_RECORD) &&
				GetterUtil.getBoolean(
					WorkflowPermissionUtil.hasPermission(
						permissionChecker,
						ddmFormInstanceRecordVersion.getCompanyId(),
						ddmFormInstanceRecordVersion.getGroupId(), name,
						ddmFormInstanceRecordVersion.
							getFormInstanceRecordVersionId(),
						actionId))) {

				return true;
			}

			return null;
		}

	}

}