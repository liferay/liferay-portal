/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.runtime.internal;

import com.liferay.petra.io.unsync.UnsyncByteArrayInputStream;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.aop.AopService;
import com.liferay.portal.kernel.change.tracking.CTAware;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.WorkflowDefinitionLink;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactory;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.security.permission.resource.PortletResourcePermission;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.transaction.Isolation;
import com.liferay.portal.kernel.transaction.Propagation;
import com.liferay.portal.kernel.transaction.TransactionCallbackUtil;
import com.liferay.portal.kernel.transaction.Transactional;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.uuid.PortalUUIDUtil;
import com.liferay.portal.kernel.workflow.RequiredWorkflowDefinitionException;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.kernel.workflow.WorkflowDefinition;
import com.liferay.portal.kernel.workflow.WorkflowDefinitionFileException;
import com.liferay.portal.kernel.workflow.WorkflowException;
import com.liferay.portal.kernel.workflow.WorkflowInstance;
import com.liferay.portal.workflow.constants.WorkflowDefinitionConstants;
import com.liferay.portal.workflow.kaleo.KaleoWorkflowModelConverter;
import com.liferay.portal.workflow.kaleo.definition.Condition;
import com.liferay.portal.workflow.kaleo.definition.Definition;
import com.liferay.portal.workflow.kaleo.definition.ExecutionType;
import com.liferay.portal.workflow.kaleo.definition.Node;
import com.liferay.portal.workflow.kaleo.definition.State;
import com.liferay.portal.workflow.kaleo.definition.Task;
import com.liferay.portal.workflow.kaleo.definition.Transition;
import com.liferay.portal.workflow.kaleo.definition.exception.KaleoDefinitionValidationException;
import com.liferay.portal.workflow.kaleo.definition.parser.WorkflowModelParser;
import com.liferay.portal.workflow.kaleo.definition.parser.WorkflowValidator;
import com.liferay.portal.workflow.kaleo.model.KaleoDefinition;
import com.liferay.portal.workflow.kaleo.model.KaleoDefinitionVersion;
import com.liferay.portal.workflow.kaleo.model.KaleoInstance;
import com.liferay.portal.workflow.kaleo.model.KaleoInstanceToken;
import com.liferay.portal.workflow.kaleo.model.KaleoNode;
import com.liferay.portal.workflow.kaleo.model.KaleoTaskAssignment;
import com.liferay.portal.workflow.kaleo.model.KaleoTaskAssignmentInstance;
import com.liferay.portal.workflow.kaleo.model.KaleoTaskInstanceToken;
import com.liferay.portal.workflow.kaleo.model.KaleoTimer;
import com.liferay.portal.workflow.kaleo.model.KaleoTimerInstanceToken;
import com.liferay.portal.workflow.kaleo.runtime.ExecutionContext;
import com.liferay.portal.workflow.kaleo.runtime.KaleoSignaler;
import com.liferay.portal.workflow.kaleo.runtime.WorkflowEngine;
import com.liferay.portal.workflow.kaleo.runtime.action.KaleoActionExecutor;
import com.liferay.portal.workflow.kaleo.runtime.assignment.AggregateKaleoTaskAssignmentSelector;
import com.liferay.portal.workflow.kaleo.runtime.notification.KaleoNotificationSender;
import com.liferay.portal.workflow.kaleo.runtime.util.WorkflowContextUtil;
import com.liferay.portal.workflow.kaleo.service.KaleoDefinitionService;
import com.liferay.portal.workflow.kaleo.service.KaleoDefinitionVersionService;
import com.liferay.portal.workflow.kaleo.service.KaleoInstanceService;
import com.liferay.portal.workflow.kaleo.service.KaleoLogLocalService;
import com.liferay.portal.workflow.kaleo.service.KaleoTaskInstanceTokenLocalService;

import java.io.InputStream;
import java.io.Serializable;

import java.nio.charset.StandardCharsets;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Michael C. Han
 */
@Component(service = AopService.class)
@CTAware
@Transactional(
	isolation = Isolation.PORTAL, propagation = Propagation.REQUIRED,
	rollbackFor = Exception.class
)
public class DefaultWorkflowEngineImpl
	extends BaseKaleoBean implements AopService, WorkflowEngine {

	@Override
	@Transactional(enabled = false)
	public void deleteWorkflowDefinition(
			String name, int version, ServiceContext serviceContext)
		throws WorkflowException {

		try {
			KaleoDefinition kaleoDefinition =
				kaleoDefinitionLocalService.fetchKaleoDefinition(
					name, serviceContext);

			if (kaleoDefinition != null) {
				List<WorkflowDefinitionLink> workflowDefinitionLinks =
					workflowDefinitionLinkLocalService.
						getWorkflowDefinitionLinks(
							serviceContext.getCompanyId(),
							kaleoDefinition.getName(),
							kaleoDefinition.getVersion());

				if (ListUtil.isNotEmpty(workflowDefinitionLinks)) {
					throw new RequiredWorkflowDefinitionException(
						workflowDefinitionLinks);
				}

				_kaleoDefinitionService.deleteKaleoDefinition(
					name, serviceContext);
			}
			else {
				_kaleoDefinitionVersionService.deleteKaleoDefinitionVersions(
					serviceContext.getCompanyId(), name);
			}
		}
		catch (WorkflowException workflowException) {
			throw workflowException;
		}
		catch (Exception exception) {
			throw new WorkflowException(exception);
		}
	}

	@Override
	@Transactional(enabled = false)
	public void deleteWorkflowInstance(long workflowInstanceId)
		throws PortalException {

		_kaleoInstanceService.deleteKaleoInstance(workflowInstanceId);
	}

	@Override
	@Transactional(enabled = false)
	public void deleteWorkflowInstance(
			long workflowInstanceId, ServiceContext serviceContext)
		throws WorkflowException {

		try {
			kaleoInstanceLocalService.deleteKaleoInstance(workflowInstanceId);
		}
		catch (WorkflowException workflowException) {
			throw workflowException;
		}
		catch (Exception exception) {
			throw new WorkflowException(exception);
		}
	}

	@Override
	public WorkflowDefinition deployWorkflowDefinition(
			String externalReferenceCode, String title, String name,
			String scope, boolean system, InputStream inputStream,
			ServiceContext serviceContext)
		throws WorkflowException {

		try {
			_checkPermissions(scope, serviceContext);

			Definition definition = _workflowModelParser.parse(
				serviceContext.getCompanyId(), inputStream);

			if (_workflowValidator != null) {
				_workflowValidator.validate(definition);
			}

			String definitionName = _getDefinitionName(definition, name);

			KaleoDefinition kaleoDefinition = _fetchKaleoDefinition(
				externalReferenceCode, definitionName, serviceContext);

			WorkflowDefinition workflowDefinition = _deploy(
				externalReferenceCode, title, definitionName, scope, system,
				definition, serviceContext);

			_updateWorkflowDefinitionLinks(
				serviceContext.getCompanyId(), kaleoDefinition,
				workflowDefinition);

			return workflowDefinition;
		}
		catch (WorkflowException workflowException) {
			throw workflowException;
		}
		catch (PortalException portalException) {
			throw new WorkflowException(portalException);
		}
	}

	@Override
	public ExecutionContext executeTimerWorkflowInstance(
			long kaleoTimerInstanceTokenId, ServiceContext serviceContext,
			Map<String, Serializable> workflowContext)
		throws WorkflowException {

		String name = PrincipalThreadLocal.getName();
		PermissionChecker permissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		try {
			KaleoTimerInstanceToken kaleoTimerInstanceToken =
				kaleoTimerInstanceTokenLocalService.getKaleoTimerInstanceToken(
					kaleoTimerInstanceTokenId);

			KaleoInstanceToken kaleoInstanceToken =
				kaleoTimerInstanceToken.getKaleoInstanceToken();

			ExecutionContext executionContext = new ExecutionContext(
				kaleoInstanceToken, kaleoTimerInstanceToken, workflowContext,
				serviceContext);

			if (kaleoTimerInstanceToken.isCompleted()) {
				return executionContext;
			}

			if (PrincipalThreadLocal.getUserId() == 0) {
				PrincipalThreadLocal.setName(serviceContext.getUserId());
			}

			if (permissionChecker == null) {
				PermissionThreadLocal.setPermissionChecker(
					_defaultPermissionCheckerFactory.create(
						_userLocalService.getUser(serviceContext.getUserId())));
			}

			executionContext.setKaleoTaskInstanceToken(
				kaleoTimerInstanceToken.getKaleoTaskInstanceToken());

			_executeTimer(executionContext);

			kaleoTimerInstanceToken =
				kaleoTimerInstanceTokenLocalService.getKaleoTimerInstanceToken(
					kaleoTimerInstanceTokenId);

			if (!kaleoTimerInstanceToken.isCompleted()) {
				kaleoTimerInstanceToken.setWorkflowContext(
					WorkflowContextUtil.convert(
						executionContext.getWorkflowContext()));

				kaleoTimerInstanceTokenLocalService.
					updateKaleoTimerInstanceToken(kaleoTimerInstanceToken);
			}

			TransactionCallbackUtil.registerCommitCallback(
				() -> {
					_kaleoSignaler.signalExecute(
						kaleoInstanceToken.getCurrentKaleoNode(),
						executionContext);

					return null;
				});

			return executionContext;
		}
		catch (WorkflowException workflowException) {
			throw workflowException;
		}
		catch (Exception exception) {
			throw new WorkflowException(exception);
		}
		finally {
			PrincipalThreadLocal.setName(name);

			PermissionThreadLocal.setPermissionChecker(permissionChecker);
		}
	}

	@Override
	@Transactional(enabled = false)
	public WorkflowInstance liberalStartWorkflowInstance(
			String workflowDefinitionName, Integer workflowDefinitionVersion,
			String transitionName, Map<String, Serializable> workflowContext,
			ServiceContext serviceContext, boolean waitForCompletion)
		throws WorkflowException {

		try {
			return _kaleoWorkflowModelConverter.toWorkflowInstance(
				kaleoInstanceLocalService.addKaleoInstance(
					workflowDefinitionName, workflowDefinitionVersion,
					transitionName, workflowContext, serviceContext,
					waitForCompletion),
				workflowContext);
		}
		catch (WorkflowException workflowException) {
			throw workflowException;
		}
		catch (Exception exception) {
			throw new WorkflowException(exception);
		}
	}

	@Override
	public WorkflowDefinition saveWorkflowDefinition(
			String externalReferenceCode, String title, String name,
			String scope, boolean system, byte[] bytes,
			ServiceContext serviceContext)
		throws WorkflowException {

		try {
			Definition definition = _getDefinition(bytes);

			String definitionName = _getDefinitionName(
				definition, name, serviceContext);

			KaleoDefinition kaleoDefinition = _fetchKaleoDefinition(
				externalReferenceCode, definitionName, serviceContext);

			WorkflowDefinition workflowDefinition = _save(
				externalReferenceCode, title, definitionName, scope, system,
				definition, serviceContext);

			_updateWorkflowDefinitionLinks(
				serviceContext.getCompanyId(), kaleoDefinition,
				workflowDefinition);

			return workflowDefinition;
		}
		catch (WorkflowException workflowException) {
			throw workflowException;
		}
		catch (Exception exception) {
			throw new WorkflowException(exception);
		}
	}

	@Override
	@Transactional(enabled = false)
	public WorkflowInstance signalWorkflowInstance(
			long workflowInstanceId, String transitionName,
			Map<String, Serializable> workflowContext,
			ServiceContext serviceContext)
		throws WorkflowException {

		return signalWorkflowInstance(
			workflowInstanceId, transitionName, workflowContext, serviceContext,
			false);
	}

	@Override
	@Transactional(enabled = false)
	public WorkflowInstance signalWorkflowInstance(
			long workflowInstanceId, String transitionName,
			Map<String, Serializable> workflowContext,
			ServiceContext serviceContext, boolean waitForCompletion)
		throws WorkflowException {

		try {
			KaleoInstance kaleoInstance =
				_kaleoInstanceService.updateKaleoInstance(
					workflowInstanceId, workflowContext);

			KaleoInstanceToken kaleoInstanceToken =
				kaleoInstance.getRootKaleoInstanceToken(serviceContext);

			if (Validator.isNotNull(transitionName)) {

				// Validate that the transition actually exists before moving
				// forward

				KaleoNode currentKaleoNode =
					kaleoInstanceToken.getCurrentKaleoNode();

				currentKaleoNode.getKaleoTransition(transitionName);
			}

			serviceContext.setScopeGroupId(kaleoInstanceToken.getGroupId());

			ExecutionContext executionContext = new ExecutionContext(
				kaleoInstanceToken, workflowContext, serviceContext);

			TransactionCallbackUtil.registerCommitCallback(
				() -> {
					try {
						_kaleoSignaler.signalExit(
							transitionName, executionContext,
							waitForCompletion);
					}
					catch (Exception exception) {
						throw new WorkflowException(
							"Unable to signal next transition", exception);
					}

					return null;
				});

			return _kaleoWorkflowModelConverter.toWorkflowInstance(
				kaleoInstance, workflowContext);
		}
		catch (WorkflowException workflowException) {
			throw workflowException;
		}
		catch (Exception exception) {
			throw new WorkflowException(exception);
		}
	}

	@Override
	@Transactional(enabled = false)
	public WorkflowInstance startWorkflowInstance(
			String workflowDefinitionName, Integer workflowDefinitionVersion,
			String transitionName, Map<String, Serializable> workflowContext,
			ServiceContext serviceContext)
		throws WorkflowException {

		return startWorkflowInstance(
			workflowDefinitionName, workflowDefinitionVersion, transitionName,
			workflowContext, serviceContext, false);
	}

	@Override
	@Transactional(enabled = false)
	public WorkflowInstance startWorkflowInstance(
			String workflowDefinitionName, Integer workflowDefinitionVersion,
			String transitionName, Map<String, Serializable> workflowContext,
			ServiceContext serviceContext, boolean waitForCompletion)
		throws WorkflowException {

		try {
			return _kaleoWorkflowModelConverter.toWorkflowInstance(
				_kaleoInstanceService.addKaleoInstance(
					workflowDefinitionName, workflowDefinitionVersion,
					transitionName, workflowContext, serviceContext,
					waitForCompletion),
				workflowContext);
		}
		catch (WorkflowException workflowException) {
			throw workflowException;
		}
		catch (Exception exception) {
			throw new WorkflowException(exception);
		}
	}

	@Override
	@Transactional(enabled = false)
	public WorkflowInstance updateContext(
			long workflowInstanceId, Map<String, Serializable> workflowContext)
		throws PortalException {

		return _kaleoWorkflowModelConverter.toWorkflowInstance(
			_kaleoInstanceService.updateKaleoInstance(
				workflowInstanceId, workflowContext));
	}

	@Override
	@Transactional(enabled = false)
	public WorkflowInstance updateContext(
			long workflowInstanceId, Map<String, Serializable> workflowContext,
			ServiceContext serviceContext)
		throws WorkflowException {

		try {
			KaleoInstance kaleoInstance = _updateContext(
				workflowInstanceId, workflowContext);

			return _kaleoWorkflowModelConverter.toWorkflowInstance(
				kaleoInstance);
		}
		catch (WorkflowException workflowException) {
			throw workflowException;
		}
		catch (Exception exception) {
			throw new WorkflowException(exception);
		}
	}

	@Override
	@Transactional(enabled = false)
	public WorkflowInstance updateWorkflowInstanceActive(
			long userId, long companyId, long workflowInstanceId,
			boolean active)
		throws WorkflowException {

		try {
			ServiceContext serviceContext = new ServiceContext();

			serviceContext.setCompanyId(companyId);
			serviceContext.setUserId(userId);

			KaleoInstance kaleoInstance =
				kaleoInstanceLocalService.updateActive(
					userId, workflowInstanceId, active);

			return _kaleoWorkflowModelConverter.toWorkflowInstance(
				kaleoInstance);
		}
		catch (PortalException portalException) {
			throw new WorkflowException(portalException);
		}
	}

	@Override
	@Transactional(enabled = false)
	public void validateWorkflowDefinition(InputStream inputStream)
		throws WorkflowException {

		try {
			if (_workflowValidator != null) {
				Definition definition = _workflowModelParser.parse(inputStream);

				_workflowValidator.validate(definition);
			}
		}
		catch (WorkflowException workflowException) {
			throw workflowException;
		}
		catch (Exception exception) {
			throw new WorkflowException(exception);
		}
	}

	private KaleoDefinition _addOrUpdateKaleoDefinition(
			String externalReferenceCode, String title, String name,
			String scope, boolean system, Definition definition,
			ServiceContext serviceContext)
		throws PortalException {

		KaleoDefinition kaleoDefinition = null;

		if (Validator.isNotNull(externalReferenceCode)) {
			kaleoDefinition =
				kaleoDefinitionLocalService.
					fetchKaleoDefinitionByExternalReferenceCode(
						externalReferenceCode, serviceContext.getCompanyId());
		}

		if (kaleoDefinition == null) {
			kaleoDefinition = kaleoDefinitionLocalService.fetchKaleoDefinition(
				name, serviceContext);
		}

		if (kaleoDefinition == null) {
			return _kaleoDefinitionService.addKaleoDefinition(
				externalReferenceCode, name, title, definition.getDescription(),
				definition.getContent(), scope, system, 1, serviceContext);
		}

		return _kaleoDefinitionService.updateKaleoDefinition(
			externalReferenceCode, kaleoDefinition.getKaleoDefinitionId(),
			title, definition.getDescription(), definition.getContent(), system,
			serviceContext);
	}

	private void _checkPermissions(String scope, ServiceContext serviceContext)
		throws PrincipalException {

		PermissionChecker permissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		if (permissionChecker == null) {
			return;
		}

		long groupId = WorkflowConstants.DEFAULT_GROUP_ID;

		if (Objects.equals(scope, WorkflowDefinitionConstants.SCOPE_AI)) {
			groupId = serviceContext.getScopeGroupId();
		}

		_portletResourcePermission.check(
			permissionChecker, groupId, ActionKeys.ADD_DEFINITION);
	}

	private WorkflowDefinition _deploy(
			String externalReferenceCode, String title, String name,
			String scope, boolean system, Definition definition,
			ServiceContext serviceContext)
		throws PortalException {

		KaleoDefinition kaleoDefinition = _addOrUpdateKaleoDefinition(
			externalReferenceCode, title, name, scope, system, definition,
			serviceContext);

		KaleoDefinitionVersion kaleoDefinitionVersion =
			kaleoDefinitionVersionLocalService.
				fetchLatestKaleoDefinitionVersion(
					kaleoDefinition.getCompanyId(), kaleoDefinition.getName());

		long kaleoDefinitionVersionId =
			kaleoDefinitionVersion.getKaleoDefinitionVersionId();

		Map<String, KaleoNode> kaleoNodesMap = new HashMap<>();

		for (Node node : definition.getNodes()) {
			KaleoNode kaleoNode = kaleoNodeLocalService.addKaleoNode(
				kaleoDefinition.getKaleoDefinitionId(),
				kaleoDefinitionVersionId, node, serviceContext);

			kaleoNodesMap.put(node.getName(), kaleoNode);

			if (node instanceof Condition condition) {
				kaleoConditionLocalService.addKaleoCondition(
					kaleoDefinition.getKaleoDefinitionId(),
					kaleoDefinitionVersionId, kaleoNode.getKaleoNodeId(),
					condition, serviceContext);
			}
			else if (node instanceof Task task) {
				kaleoTaskLocalService.addKaleoTask(
					kaleoDefinition.getKaleoDefinitionId(),
					kaleoDefinitionVersionId, kaleoNode.getKaleoNodeId(), task,
					serviceContext);
			}
		}

		for (Node node : definition.getNodes()) {
			KaleoNode kaleoNode = kaleoNodesMap.get(node.getName());

			for (Transition transition : node.getOutgoingTransitionsList()) {
				Node sourceNode = transition.getSourceNode();

				KaleoNode sourceKaleoNode = kaleoNodesMap.get(
					sourceNode.getName());

				if (sourceKaleoNode == null) {
					throw new KaleoDefinitionValidationException.
						MustSetSourceNode(sourceNode.getDefaultLabel());
				}

				Node targetNode = transition.getTargetNode();

				KaleoNode targetKaleoNode = kaleoNodesMap.get(
					targetNode.getName());

				if (targetKaleoNode == null) {
					throw new KaleoDefinitionValidationException.
						MustSetTargetNode(targetNode.getDefaultLabel());
				}

				kaleoTransitionLocalService.addKaleoTransition(
					kaleoNode.getKaleoDefinitionId(),
					kaleoNode.getKaleoDefinitionVersionId(),
					kaleoNode.getKaleoNodeId(), transition, sourceKaleoNode,
					targetKaleoNode, serviceContext);
			}
		}

		State initialState = definition.getInitialState();

		if (initialState == null) {
			throw new KaleoDefinitionValidationException.
				MustSetInitialStateNode();
		}

		KaleoNode kaleoNode = kaleoNodesMap.get(initialState.getName());

		kaleoDefinitionLocalService.activateKaleoDefinition(
			kaleoDefinition.getKaleoDefinitionId(), kaleoDefinitionVersionId,
			kaleoNode.getKaleoNodeId(), serviceContext);

		kaleoDefinitionVersion =
			kaleoDefinitionVersionLocalService.fetchKaleoDefinitionVersion(
				kaleoDefinitionVersionId);

		kaleoDefinitionVersion.getKaleoNodeKaleoActions(0L);
		kaleoDefinitionVersion.getKaleoNodeKaleoNotifications(0L);
		kaleoDefinitionVersion.getKaleoNodeKaleoTransitions(0L);

		return _kaleoWorkflowModelConverter.toWorkflowDefinition(
			kaleoDefinitionLocalService.getKaleoDefinition(
				kaleoDefinition.getKaleoDefinitionId()));
	}

	private void _executeTimer(ExecutionContext executionContext)
		throws PortalException {

		KaleoTimerInstanceToken kaleoTimerInstanceToken =
			executionContext.getKaleoTimerInstanceToken();

		KaleoTimer kaleoTimer = kaleoTimerInstanceToken.getKaleoTimer();

		_kaleoActionExecutor.executeKaleoActions(
			KaleoTimer.class.getName(), kaleoTimer.getKaleoTimerId(),
			ExecutionType.ON_TIMER, executionContext);

		List<KaleoTaskAssignment> kaleoTaskReassignments =
			kaleoTimer.getKaleoTaskReassignments();

		if (ListUtil.isNotEmpty(kaleoTaskReassignments)) {
			_reassignKaleoTask(kaleoTaskReassignments, executionContext);
		}

		_kaleoNotificationSender.sendNotifications(
			KaleoTimer.class.getName(), kaleoTimer.getKaleoTimerId(),
			ExecutionType.ON_TIMER, executionContext);

		if (!kaleoTimer.isRecurring()) {
			kaleoTimerInstanceTokenLocalService.completeKaleoTimerInstanceToken(
				kaleoTimerInstanceToken.getKaleoTimerInstanceTokenId(),
				executionContext.getServiceContext());
		}
	}

	private KaleoDefinition _fetchKaleoDefinition(
		String externalReferenceCode, String name,
		ServiceContext serviceContext) {

		KaleoDefinition kaleoDefinition = null;

		if (Validator.isNotNull(externalReferenceCode)) {
			kaleoDefinition =
				kaleoDefinitionLocalService.
					fetchKaleoDefinitionByExternalReferenceCode(
						externalReferenceCode, serviceContext.getCompanyId());
		}

		if (kaleoDefinition == null) {
			kaleoDefinition = kaleoDefinitionLocalService.fetchKaleoDefinition(
				name, serviceContext);
		}

		return kaleoDefinition;
	}

	private Definition _getDefinition(byte[] bytes) throws WorkflowException {
		try {
			_workflowModelParser.setValidate(false);

			return _workflowModelParser.parse(
				new UnsyncByteArrayInputStream(bytes));
		}
		catch (WorkflowDefinitionFileException
					workflowDefinitionFileException) {

			if (_log.isDebugEnabled()) {
				_log.debug(workflowDefinitionFileException);
			}

			return new Definition(
				StringPool.BLANK, StringPool.BLANK,
				new String(bytes, StandardCharsets.UTF_8), 0);
		}
		catch (WorkflowException workflowException) {
			throw workflowException;
		}
		finally {
			_workflowModelParser.setValidate(true);
		}
	}

	private String _getDefinitionName(Definition definition, String name) {
		if (Validator.isNotNull(name)) {
			return name;
		}

		if (Validator.isNotNull(definition.getName())) {
			return definition.getName();
		}

		return PortalUUIDUtil.generate();
	}

	private String _getDefinitionName(
		Definition definition, String name, ServiceContext serviceContext) {

		if (Validator.isNotNull(name)) {
			return name;
		}

		if (Validator.isNotNull(definition.getName())) {
			KaleoDefinition kaleoDefinition =
				kaleoDefinitionLocalService.fetchKaleoDefinition(
					definition.getName(), serviceContext);

			if ((kaleoDefinition != null) && kaleoDefinition.isActive()) {
				return PortalUUIDUtil.generate();
			}

			return definition.getName();
		}

		return PortalUUIDUtil.generate();
	}

	private void _reassignKaleoTask(
			List<KaleoTaskAssignment> kaleoTaskAssignments,
			ExecutionContext executionContext)
		throws PortalException {

		KaleoTaskInstanceToken kaleoTaskInstanceToken =
			executionContext.getKaleoTaskInstanceToken();

		List<KaleoTaskAssignmentInstance> previousTaskAssignmentInstances =
			kaleoTaskInstanceToken.getKaleoTaskAssignmentInstances();

		kaleoTaskInstanceToken =
			_kaleoTaskInstanceTokenLocalService.assignKaleoTaskInstanceToken(
				kaleoTaskInstanceToken.getKaleoTaskInstanceTokenId(),
				_aggregateKaleoTaskAssignmentSelector.getKaleoTaskAssignments(
					kaleoTaskAssignments, executionContext),
				executionContext.getWorkflowContext(),
				executionContext.getServiceContext());

		_kaleoLogLocalService.addTaskAssignmentKaleoLogs(
			previousTaskAssignmentInstances, kaleoTaskInstanceToken, null,
			executionContext.getWorkflowContext(),
			executionContext.getServiceContext());
	}

	private WorkflowDefinition _save(
			String externalReferenceCode, String title, String name,
			String scope, boolean system, Definition definition,
			ServiceContext serviceContext)
		throws PortalException {

		KaleoDefinition kaleoDefinition = _addOrUpdateKaleoDefinition(
			externalReferenceCode, title, name, scope, system, definition,
			serviceContext);

		return _kaleoWorkflowModelConverter.toWorkflowDefinition(
			kaleoDefinition);
	}

	private KaleoInstance _updateContext(
			long workflowInstanceId, Map<String, Serializable> workflowContext)
		throws Exception {

		return kaleoInstanceLocalService.updateKaleoInstance(
			workflowInstanceId, workflowContext);
	}

	private void _updateWorkflowDefinitionLinks(
		long companyId, KaleoDefinition kaleoDefinition,
		WorkflowDefinition workflowDefinition) {

		if (kaleoDefinition == null) {
			return;
		}

		List<WorkflowDefinitionLink> workflowDefinitionLinks =
			workflowDefinitionLinkLocalService.getWorkflowDefinitionLinks(
				companyId, kaleoDefinition.getName(),
				kaleoDefinition.getVersion());

		for (WorkflowDefinitionLink workflowDefinitionLink :
				workflowDefinitionLinks) {

			workflowDefinitionLink.setWorkflowDefinitionVersion(
				workflowDefinition.getVersion());

			workflowDefinitionLinkLocalService.updateWorkflowDefinitionLink(
				workflowDefinitionLink);
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		DefaultWorkflowEngineImpl.class);

	@Reference
	private AggregateKaleoTaskAssignmentSelector
		_aggregateKaleoTaskAssignmentSelector;

	@Reference
	private PermissionCheckerFactory _defaultPermissionCheckerFactory;

	@Reference
	private KaleoActionExecutor _kaleoActionExecutor;

	@Reference
	private KaleoDefinitionService _kaleoDefinitionService;

	@Reference
	private KaleoDefinitionVersionService _kaleoDefinitionVersionService;

	@Reference
	private KaleoInstanceService _kaleoInstanceService;

	@Reference
	private KaleoLogLocalService _kaleoLogLocalService;

	@Reference
	private KaleoNotificationSender _kaleoNotificationSender;

	@Reference
	private KaleoSignaler _kaleoSignaler;

	@Reference
	private KaleoTaskInstanceTokenLocalService
		_kaleoTaskInstanceTokenLocalService;

	@Reference
	private KaleoWorkflowModelConverter _kaleoWorkflowModelConverter;

	@Reference(
		target = "(resource.name=" + WorkflowConstants.RESOURCE_NAME + ")"
	)
	private PortletResourcePermission _portletResourcePermission;

	@Reference
	private UserLocalService _userLocalService;

	@Reference
	private WorkflowModelParser _workflowModelParser;

	@Reference
	private WorkflowValidator _workflowValidator;

}