/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.k8s.agent.internal.environment;

import com.liferay.portal.k8s.agent.environment.KubernetesEnvironment;
import com.liferay.portal.k8s.agent.environment.KubernetesEnvironmentDetector;
import com.liferay.portal.k8s.agent.environment.KubernetesEnvironmentReason;
import com.liferay.portal.k8s.agent.environment.LiferayEnvironment;
import com.liferay.portal.k8s.agent.environment.LiferayEnvironmentCondition;
import com.liferay.portal.k8s.agent.environment.LiferayEnvironmentProvider;
import com.liferay.portal.k8s.agent.environment.OnlineActivationOutcome;
import com.liferay.portal.k8s.agent.environment.OnlineActivationOutcomeStatus;
import com.liferay.portal.k8s.agent.environment.OnlineActivationSubmission;
import com.liferay.portal.k8s.agent.environment.OnlineActivationSubmissionStatus;
import com.liferay.portal.k8s.agent.environment.OnlineActivationSubmitter;
import com.liferay.portal.k8s.agent.internal.constants.ResourceDefinitionContextConstants;
import com.liferay.portal.kernel.lock.Lock;
import com.liferay.portal.kernel.lock.LockManager;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.uuid.PortalUUIDUtil;

import io.fabric8.kubernetes.api.model.GenericKubernetesResource;
import io.fabric8.kubernetes.api.model.GenericKubernetesResourceList;
import io.fabric8.kubernetes.api.model.ObjectMeta;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.KubernetesClientException;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Brian Greenwald
 */
@Component(service = OnlineActivationSubmitter.class)
public class OnlineActivationSubmitterImpl
	implements OnlineActivationSubmitter {

	public OnlineActivationSubmitterImpl() {
		this(new KubernetesClientProvider());
	}

	public OnlineActivationSubmitterImpl(
		KubernetesClientProvider kubernetesClientProvider) {

		_kubernetesClientProvider = kubernetesClientProvider;
	}

	@Override
	public OnlineActivationOutcome getOnlineActivationOutcome(
		String workflowName) {

		LiferayEnvironment liferayEnvironment =
			_liferayEnvironmentProvider.getLiferayEnvironment();

		if (liferayEnvironment != null) {
			LiferayEnvironmentCondition liferayEnvironmentCondition =
				liferayEnvironment.getLiferayEnvironmentCondition("Activated");

			if (liferayEnvironment.getActivatedDate() != null) {
				return _toOnlineActivationOutcome(
					liferayEnvironmentCondition,
					OnlineActivationOutcomeStatus.ACCEPTED);
			}

			if ((liferayEnvironmentCondition != null) &&
				Objects.equals(
					liferayEnvironment.getLastActivationWorkflowName(),
					workflowName) &&
				Objects.equals(
					liferayEnvironmentCondition.getReason(),
					"ActivationRejected")) {

				return _toOnlineActivationOutcome(
					liferayEnvironmentCondition,
					OnlineActivationOutcomeStatus.REJECTED);
			}
		}

		Map<?, ?> workflowStatus = _getWorkflowStatus(workflowName);

		Object phase = workflowStatus.get("phase");

		if (Objects.equals(phase, "Error") || Objects.equals(phase, "Failed")) {
			return new OnlineActivationOutcome(
				GetterUtil.getString(workflowStatus.get("message")),
				OnlineActivationOutcomeStatus.FAILED,
				GetterUtil.getString(phase));
		}

		return new OnlineActivationOutcome(
			null, OnlineActivationOutcomeStatus.PENDING, null);
	}

	@Override
	public OnlineActivationSubmission submit(String activationCode) {
		if (Validator.isBlank(StringUtil.trim(activationCode))) {
			return new OnlineActivationSubmission(
				OnlineActivationSubmissionStatus.INVALID_ACTIVATION_CODE, null);
		}

		KubernetesEnvironment kubernetesEnvironment =
			_kubernetesEnvironmentDetector.getKubernetesEnvironment();

		if (kubernetesEnvironment.getKubernetesEnvironmentReason() !=
				KubernetesEnvironmentReason.OPERATOR_VALID) {

			return new OnlineActivationSubmission(
				OnlineActivationSubmissionStatus.OPERATOR_UNAVAILABLE, null);
		}

		String namespace = _kubernetesClientProvider.getNamespace();

		if (namespace == null) {
			return new OnlineActivationSubmission(
				OnlineActivationSubmissionStatus.OPERATOR_UNAVAILABLE, null);
		}

		String owner = PortalUUIDUtil.generate();

		try {
			_lock(namespace, owner);

			return _submit(activationCode.trim(), namespace);
		}
		catch (InterruptedException interruptedException) {
			if (_log.isDebugEnabled()) {
				_log.debug(interruptedException);
			}

			Thread currentThread = Thread.currentThread();

			currentThread.interrupt();
		}
		catch (KubernetesClientException kubernetesClientException) {
			int code = kubernetesClientException.getCode();

			if ((code == 401) || (code == 403)) {
				return new OnlineActivationSubmission(
					OnlineActivationSubmissionStatus.ACCESS_DENIED, null);
			}

			if (_log.isDebugEnabled()) {
				_log.debug(
					"Unable to submit the online activation workflow with " +
						"status code " + code);
			}
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				Class<?> clazz = exception.getClass();

				_log.debug(
					"Unable to submit the online activation workflow: " +
						clazz.getName());
			}
		}
		finally {
			_lockManager.unlock(
				OnlineActivationSubmitter.class.getName(), namespace, owner);
		}

		return new OnlineActivationSubmission(
			OnlineActivationSubmissionStatus.API_UNAVAILABLE, null);
	}

	@Deactivate
	protected void deactivate() {
		_kubernetesClientProvider.close();
	}

	private Map<?, ?> _getMap(String key, Map<?, ?> map) {
		Object value = map.get(key);

		if (value instanceof Map) {
			return (Map<?, ?>)value;
		}

		return Collections.emptyMap();
	}

	private Map<String, Object> _getParameter(String name, String value) {
		return HashMapBuilder.<String, Object>put(
			"name", name
		).put(
			"value", value
		).build();
	}

	private Map<String, Object> _getSpec(
		String activationCode, String liferayEnvironmentName,
		String workflowTemplateName) {

		return HashMapBuilder.<String, Object>put(
			"arguments",
			Collections.singletonMap(
				"parameters",
				Arrays.asList(
					_getParameter("activation-code", activationCode),
					_getParameter(
						"liferay-environment-name", liferayEnvironmentName)))
		).put(
			"workflowTemplateRef",
			Collections.singletonMap("name", workflowTemplateName)
		).build();
	}

	private Map<?, ?> _getWorkflowStatus(String workflowName) {
		if (Validator.isNull(workflowName)) {
			return Collections.emptyMap();
		}

		try {
			KubernetesClient kubernetesClient =
				_kubernetesClientProvider.getKubernetesClient();

			if (kubernetesClient == null) {
				return Collections.emptyMap();
			}

			GenericKubernetesResource genericKubernetesResource =
				kubernetesClient.genericKubernetesResources(
					ResourceDefinitionContextConstants.WORKFLOW
				).inNamespace(
					_kubernetesClientProvider.getNamespace()
				).withName(
					workflowName
				).get();

			if (genericKubernetesResource == null) {
				return Collections.emptyMap();
			}

			return _getMap(
				"status", genericKubernetesResource.getAdditionalProperties());
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(
					"Unable to get workflow \"" + workflowName + "\"",
					exception);
			}

			return Collections.emptyMap();
		}
	}

	private String _getWorkflowTemplateName(ObjectMeta objectMeta) {
		Map<String, String> annotations = objectMeta.getAnnotations();

		if (annotations != null) {
			String workflowTemplateName = annotations.get(
				"licensing.liferay.com/online-activation-workflow-template");

			if (Validator.isNotNull(workflowTemplateName)) {
				return workflowTemplateName;
			}
		}

		return "online-activation-workflow-template";
	}

	private boolean _isRejected(Map<?, ?> status, String workflowName) {
		if (!Objects.equals(
				status.get("lastActivationWorkflowName"), workflowName)) {

			return false;
		}

		Object conditions = status.get("conditions");

		if (!(conditions instanceof List)) {
			return false;
		}

		for (Object condition : (List<?>)conditions) {
			if (!(condition instanceof Map)) {
				continue;
			}

			Map<?, ?> conditionMap = (Map<?, ?>)condition;

			if (Objects.equals(conditionMap.get("type"), "Activated")) {
				return Objects.equals(
					conditionMap.get("reason"), "ActivationRejected");
			}
		}

		return false;
	}

	private void _lock(String namespace, String owner)
		throws InterruptedException {

		String expectedOwner = null;

		while (true) {
			Lock lock = _lockManager.lock(
				OnlineActivationSubmitter.class.getName(), namespace,
				expectedOwner, owner);

			if (owner.equals(lock.getOwner())) {
				return;
			}

			Date createDate = lock.getCreateDate();

			if ((System.currentTimeMillis() - createDate.getTime()) >
					Time.MINUTE) {

				expectedOwner = lock.getOwner();

				continue;
			}

			expectedOwner = null;

			Thread.sleep(Time.SECOND / 4);
		}
	}

	private OnlineActivationSubmission _submit(
		String activationCode, String namespace) {

		KubernetesClient kubernetesClient =
			_kubernetesClientProvider.getKubernetesClient();

		if (kubernetesClient == null) {
			return new OnlineActivationSubmission(
				OnlineActivationSubmissionStatus.OPERATOR_UNAVAILABLE, null);
		}

		GenericKubernetesResourceList liferayEnvironmentList =
			kubernetesClient.genericKubernetesResources(
				ResourceDefinitionContextConstants.LIFERAY_ENVIRONMENT
			).inNamespace(
				namespace
			).list();

		List<GenericKubernetesResource> liferayEnvironments =
			liferayEnvironmentList.getItems();

		if (liferayEnvironments.isEmpty()) {
			return new OnlineActivationSubmission(
				OnlineActivationSubmissionStatus.OPERATOR_UNAVAILABLE, null);
		}

		GenericKubernetesResource liferayEnvironmentGenericKubernetesResource =
			liferayEnvironments.get(0);

		Map<String, Object> additionalProperties =
			liferayEnvironmentGenericKubernetesResource.
				getAdditionalProperties();

		Map<?, ?> status = _getMap("status", additionalProperties);

		if (status.get("activatedAt") != null) {
			return new OnlineActivationSubmission(
				OnlineActivationSubmissionStatus.ALREADY_ACTIVATED, null);
		}

		Map<?, ?> spec = _getMap("spec", additionalProperties);

		if (GetterUtil.getBoolean(spec.get("offline"))) {
			return new OnlineActivationSubmission(
				OnlineActivationSubmissionStatus.OFFLINE_ENVIRONMENT, null);
		}

		ObjectMeta liferayEnvironmentObjectMeta =
			liferayEnvironmentGenericKubernetesResource.getMetadata();

		String workflowTemplateName = _getWorkflowTemplateName(
			liferayEnvironmentObjectMeta);

		GenericKubernetesResource workflowTemplateGenericKubernetesResource =
			kubernetesClient.genericKubernetesResources(
				ResourceDefinitionContextConstants.WORKFLOW_TEMPLATE
			).inNamespace(
				namespace
			).withName(
				workflowTemplateName
			).get();

		if (workflowTemplateGenericKubernetesResource == null) {
			return new OnlineActivationSubmission(
				OnlineActivationSubmissionStatus.WORKFLOW_TEMPLATE_MISSING,
				null);
		}

		GenericKubernetesResourceList workflowList =
			kubernetesClient.genericKubernetesResources(
				ResourceDefinitionContextConstants.WORKFLOW
			).inNamespace(
				namespace
			).withoutLabel(
				"workflows.argoproj.io/completed", "true"
			).list();

		for (GenericKubernetesResource workflowGenericKubernetesResource :
				workflowList.getItems()) {

			Map<?, ?> workflowSpec = _getMap(
				"spec",
				workflowGenericKubernetesResource.getAdditionalProperties());

			Map<?, ?> workflowTemplateRef = _getMap(
				"workflowTemplateRef", workflowSpec);

			if (!Objects.equals(
					workflowTemplateRef.get("name"), workflowTemplateName)) {

				continue;
			}

			ObjectMeta workflowObjectMeta =
				workflowGenericKubernetesResource.getMetadata();

			if (!_isRejected(status, workflowObjectMeta.getName())) {
				return new OnlineActivationSubmission(
					OnlineActivationSubmissionStatus.IN_PROGRESS,
					workflowObjectMeta.getName());
			}
		}

		GenericKubernetesResource workflowGenericKubernetesResource =
			new GenericKubernetesResource();

		workflowGenericKubernetesResource.setAdditionalProperty(
			"spec",
			_getSpec(
				activationCode, liferayEnvironmentObjectMeta.getName(),
				workflowTemplateName));
		workflowGenericKubernetesResource.setApiVersion("argoproj.io/v1alpha1");
		workflowGenericKubernetesResource.setKind("Workflow");

		ObjectMeta workflowObjectMeta = new ObjectMeta();

		workflowObjectMeta.setGenerateName(workflowTemplateName + "-");
		workflowObjectMeta.setNamespace(namespace);

		workflowGenericKubernetesResource.setMetadata(workflowObjectMeta);

		workflowGenericKubernetesResource =
			kubernetesClient.genericKubernetesResources(
				ResourceDefinitionContextConstants.WORKFLOW
			).inNamespace(
				namespace
			).create(
				workflowGenericKubernetesResource
			);

		workflowObjectMeta = workflowGenericKubernetesResource.getMetadata();

		return new OnlineActivationSubmission(
			OnlineActivationSubmissionStatus.SUBMITTED,
			workflowObjectMeta.getName());
	}

	private OnlineActivationOutcome _toOnlineActivationOutcome(
		LiferayEnvironmentCondition liferayEnvironmentCondition,
		OnlineActivationOutcomeStatus onlineActivationOutcomeStatus) {

		if (liferayEnvironmentCondition == null) {
			return new OnlineActivationOutcome(
				null, onlineActivationOutcomeStatus, null);
		}

		return new OnlineActivationOutcome(
			liferayEnvironmentCondition.getMessage(),
			onlineActivationOutcomeStatus,
			liferayEnvironmentCondition.getReason());
	}

	private static final Log _log = LogFactoryUtil.getLog(
		OnlineActivationSubmitterImpl.class);

	private final KubernetesClientProvider _kubernetesClientProvider;

	@Reference
	private KubernetesEnvironmentDetector _kubernetesEnvironmentDetector;

	@Reference
	private LiferayEnvironmentProvider _liferayEnvironmentProvider;

	@Reference
	private LockManager _lockManager;

}