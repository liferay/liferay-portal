/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.metrics.internal.search.index;

import com.liferay.portal.search.document.Document;
import com.liferay.portal.search.document.DocumentBuilder;
import com.liferay.portal.search.document.DocumentBuilderFactory;
import com.liferay.portal.search.index.IndexNameBuilder;
import com.liferay.portal.workflow.metrics.internal.search.constants.WorkflowMetricsIndexTypeConstants;
import com.liferay.portal.workflow.metrics.model.AddTransitionRequest;
import com.liferay.portal.workflow.metrics.model.DeleteTransitionRequest;
import com.liferay.portal.workflow.metrics.search.index.TransitionWorkflowMetricsIndexer;
import com.liferay.portal.workflow.metrics.search.index.constants.WorkflowMetricsIndexNameConstants;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Inácio Nery
 */
@Component(service = TransitionWorkflowMetricsIndexer.class)
public class TransitionWorkflowMetricsIndexerImpl
	extends BaseWorkflowMetricsIndexer
	implements TransitionWorkflowMetricsIndexer {

	@Override
	public Document addTransition(AddTransitionRequest addTransitionRequest) {
		DocumentBuilder documentBuilder = DocumentBuilderFactory.builder();

		Document document = documentBuilder.setLong(
			"companyId", addTransitionRequest.getCompanyId()
		).setDate(
			"createDate", getDate(addTransitionRequest.getCreateDate())
		).setValue(
			"deleted", false
		).setDate(
			"modifiedDate", getDate(addTransitionRequest.getModifiedDate())
		).setString(
			"name", addTransitionRequest.getName()
		).setLong(
			"nodeId", addTransitionRequest.getNodeId()
		).setLong(
			"processId", addTransitionRequest.getProcessId()
		).setLong(
			"sourceNodeId", addTransitionRequest.getSourceNodeId()
		).setString(
			"sourceNodeName", addTransitionRequest.getSourceNodeName()
		).setLong(
			"targetNodeId", addTransitionRequest.getTargetNodeId()
		).setString(
			"targetNodeName", addTransitionRequest.getTargetNodeName()
		).setString(
			"uid",
			digest(
				addTransitionRequest.getCompanyId(),
				addTransitionRequest.getTransitionId())
		).setLong(
			"userId", addTransitionRequest.getUserId()
		).setString(
			"version", addTransitionRequest.getProcessVersion()
		).build();

		workflowMetricsPortalExecutor.execute(() -> addDocument(document));

		return document;
	}

	@Override
	public void deleteTransition(
		DeleteTransitionRequest deleteTransitionRequest) {

		DocumentBuilder documentBuilder = DocumentBuilderFactory.builder();

		documentBuilder.setLong(
			"companyId", deleteTransitionRequest.getCompanyId()
		).setLong(
			"transitionId", deleteTransitionRequest.getTransitionId()
		).setString(
			"uid",
			digest(
				deleteTransitionRequest.getCompanyId(),
				deleteTransitionRequest.getTransitionId())
		);

		workflowMetricsPortalExecutor.execute(
			() -> deleteDocument(documentBuilder));
	}

	@Override
	public String getIndexName(long companyId) {
		return WorkflowMetricsIndexUtil.getIndexName(
			companyId, _indexNameBuilder,
			WorkflowMetricsIndexNameConstants.SUFFIX_TRANSITION);
	}

	@Override
	public String getIndexType() {
		return WorkflowMetricsIndexTypeConstants.TRANSITION_TYPE;
	}

	@Reference
	private IndexNameBuilder _indexNameBuilder;

}