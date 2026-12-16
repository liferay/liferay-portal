/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.forms.service.impl;

import com.liferay.dynamic.data.mapping.service.DDMStructureService;
import com.liferay.dynamic.data.mapping.service.DDMTemplateService;
import com.liferay.portal.aop.AopService;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.security.permission.resource.PortletResourcePermission;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.util.OrderByComparator;
import com.liferay.portal.workflow.kaleo.forms.constants.KaleoFormsActionKeys;
import com.liferay.portal.workflow.kaleo.forms.constants.KaleoFormsConstants;
import com.liferay.portal.workflow.kaleo.forms.model.KaleoProcess;
import com.liferay.portal.workflow.kaleo.forms.model.KaleoTaskFormPairs;
import com.liferay.portal.workflow.kaleo.forms.service.base.KaleoProcessServiceBaseImpl;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * Provides the remote service for accessing, adding, deleting, and updating
 * Kaleo processes. This class's methods include permission checks.
 *
 * @author Marcellus Tavares
 */
@Component(
	property = {
		"json.web.service.context.name=kaleoforms",
		"json.web.service.context.path=KaleoProcess"
	},
	service = AopService.class
)
public class KaleoProcessServiceImpl extends KaleoProcessServiceBaseImpl {

	/**
	 * Adds a kaleo process.
	 *
	 * @param  groupId the primary key of the Kaleo process's group
	 * @param  ddmStructureId the primary key of the Kaleo process's DDM
	 *         structure
	 * @param  nameMap the Kaleo process's locales and localized names
	 * @param  descriptionMap the Kaleo process's locales and localized
	 *         descriptions
	 * @param  ddmTemplateId the primary key of the Kaleo process's DDM template
	 * @param  workflowDefinitionName the Kaleo process's workflow definition
	 *         name
	 * @param  workflowDefinitionVersion the Kaleo process's workflow definition
	 *         version
	 * @param  kaleoTaskFormPairs the Kaleo task form pairs. For more
	 *         information, see the <code>portal.workflow.kaleo.forms.api</code>
	 *         module's <code>KaleoTaskFormPairs</code> class.
	 * @param  serviceContext the service context to be applied. This can set
	 *         guest permissions and group permissions for the Kaleo process.
	 * @return the Kaleo process
	 * @throws PortalException if a portal exception occurred
	 */
	@Override
	public KaleoProcess addKaleoProcess(
			long groupId, long ddmStructureId, Map<Locale, String> nameMap,
			Map<Locale, String> descriptionMap, long ddmTemplateId,
			String workflowDefinitionName, int workflowDefinitionVersion,
			KaleoTaskFormPairs kaleoTaskFormPairs,
			ServiceContext serviceContext)
		throws PortalException {

		_portletResourcePermission.check(
			getPermissionChecker(), groupId, KaleoFormsActionKeys.ADD_PROCESS);

		_ddmStructureService.getStructure(ddmStructureId);
		_ddmTemplateService.getTemplate(ddmTemplateId);

		return kaleoProcessLocalService.addKaleoProcess(
			getUserId(), groupId, ddmStructureId, nameMap, descriptionMap,
			ddmTemplateId, workflowDefinitionName, workflowDefinitionVersion,
			kaleoTaskFormPairs, serviceContext);
	}

	/**
	 * Deletes the Kaleo process and its resources.
	 *
	 * @param  kaleoProcessId the primary key of the kaleo process to delete
	 * @return the deleted Kaleo process
	 * @throws PortalException if a portal exception occurred
	 */
	@Override
	public KaleoProcess deleteKaleoProcess(long kaleoProcessId)
		throws PortalException {

		_kaleoProcessModelResourcePermission.check(
			getPermissionChecker(), kaleoProcessId, ActionKeys.DELETE);

		return kaleoProcessLocalService.deleteKaleoProcess(kaleoProcessId);
	}

	/**
	 * Returns the Kaleo process with the primary key.
	 *
	 * @param  kaleoProcessId the primary key of the Kaleo process
	 * @return the Kaleo process
	 * @throws PortalException if a Kaleo process with the primary key could not
	 *         be found
	 */
	@Override
	public KaleoProcess getKaleoProcess(long kaleoProcessId)
		throws PortalException {

		if (!_kaleoProcessModelResourcePermission.contains(
				getPermissionChecker(), kaleoProcessId, ActionKeys.VIEW)) {

			_kaleoProcessModelResourcePermission.check(
				getPermissionChecker(), kaleoProcessId, ActionKeys.SUBMIT);
		}

		return kaleoProcessLocalService.getKaleoProcess(kaleoProcessId);
	}

	/**
	 * Returns an ordered range of all Kaleo processes matching the parameters,
	 * including a keywords parameter for matching String values to the Kaleo
	 * process's name or description.
	 *
	 * <p>
	 * Useful when paginating results. Returns a maximum of <code>end -
	 * start</code> instances. <code>start</code> and <code>end</code> are not
	 * primary keys, they are indexes in the result set. Thus, <code>0</code>
	 * refers to the first result in the set. Setting both <code>start</code>
	 * and <code>end</code> to <code>QueryUtil#ALL_POS</code>, which resides in
	 * <code>portal-kernel</code>, will return the full result set.
	 * </p>
	 *
	 * @param  groupId the primary key of the Kaleo process's group
	 * @param  keywords the keywords (space separated) to look for and match in
	 *         the Kaleo process name or description (optionally
	 *         <code>null</code>). If the keywords value is not
	 *         <code>null</code>, the search uses the <code>OR</code> operator
	 *         for connecting query criteria; otherwise it uses the
	 *         <code>AND</code> operator.
	 * @param  start the lower bound of the range of Kaleo processes to return
	 * @param  end the upper bound of the range of Kaleo processes to return
	 *         (not inclusive)
	 * @param  orderByComparator the comparator to order the Kaleo processes
	 * @return the range of matching Kaleo processes ordered by the comparator
	 */
	@Override
	public List<KaleoProcess> search(
		long groupId, String keywords, int start, int end,
		OrderByComparator<KaleoProcess> orderByComparator) {

		return kaleoProcessFinder.filterFindByKeywords(
			groupId, keywords, start, end, orderByComparator);
	}

	/**
	 * Returns the number of Kaleo processes matching the parameters. The
	 * keywords parameter is used for matching String values to the Kaleo
	 * process's name or description.
	 *
	 * @param  groupId the primary key of the Kaleo process's group
	 * @param  keywords the keywords (space separated) to match in the Kaleo
	 *         process name or description (optionally <code>null</code>). If
	 *         the keywords value is not <code>null</code>, the <code>OR</code>
	 *         operator is used for connecting query criteria; otherwise it uses
	 *         the <code>AND</code> operator.
	 * @return the number of matching Kaleo processes
	 */
	@Override
	public int searchCount(long groupId, String keywords) {
		return kaleoProcessFinder.filterCountByKeywords(groupId, keywords);
	}

	/**
	 * Updates the Kaleo process.
	 *
	 * @param  kaleoProcessId the primary key of the Kaleo process
	 * @param  ddmStructureId the primary key of the Kaleo process's DDM
	 *         structure
	 * @param  nameMap the Kaleo process's locales and localized names
	 * @param  descriptionMap the Kaleo process's locales and localized
	 *         descriptions
	 * @param  ddmTemplateId the primary key of the Kaleo process's DDM template
	 * @param  workflowDefinitionName the Kaleo process's workflow definition
	 *         name
	 * @param  workflowDefinitionVersion the Kaleo process's workflow definition
	 *         version
	 * @param  kaleoTaskFormPairs the Kaleo task form pairs. For more
	 *         information, see the <code>portal.workflow.kaleo.forms.api</code>
	 *         module's <code>KaleoTaskFormPairs</code> class.
	 * @param  serviceContext the service context to be applied. This can set
	 *         guest permissions and group permissions for the Kaleo process.
	 * @return the Kaleo process
	 * @throws PortalException if a portal exception occurred
	 */
	@Override
	public KaleoProcess updateKaleoProcess(
			long kaleoProcessId, long ddmStructureId,
			Map<Locale, String> nameMap, Map<Locale, String> descriptionMap,
			long ddmTemplateId, String workflowDefinitionName,
			int workflowDefinitionVersion,
			KaleoTaskFormPairs kaleoTaskFormPairs,
			ServiceContext serviceContext)
		throws PortalException {

		_kaleoProcessModelResourcePermission.check(
			getPermissionChecker(), kaleoProcessId, ActionKeys.UPDATE);

		_ddmStructureService.getStructure(ddmStructureId);
		_ddmTemplateService.getTemplate(ddmTemplateId);

		return kaleoProcessLocalService.updateKaleoProcess(
			kaleoProcessId, ddmStructureId, nameMap, descriptionMap,
			ddmTemplateId, workflowDefinitionName, workflowDefinitionVersion,
			kaleoTaskFormPairs, serviceContext);
	}

	@Reference
	private DDMStructureService _ddmStructureService;

	@Reference
	private DDMTemplateService _ddmTemplateService;

	@Reference(
		target = "(model.class.name=com.liferay.portal.workflow.kaleo.forms.model.KaleoProcess)"
	)
	private ModelResourcePermission<KaleoProcess>
		_kaleoProcessModelResourcePermission;

	@Reference(
		target = "(resource.name=" + KaleoFormsConstants.RESOURCE_NAME + ")"
	)
	private PortletResourcePermission _portletResourcePermission;

}