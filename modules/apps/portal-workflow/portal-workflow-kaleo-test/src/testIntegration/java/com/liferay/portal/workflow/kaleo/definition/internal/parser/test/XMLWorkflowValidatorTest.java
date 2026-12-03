/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.definition.internal.parser.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.workflow.kaleo.definition.Definition;
import com.liferay.portal.workflow.kaleo.definition.Node;
import com.liferay.portal.workflow.kaleo.definition.parser.NodeValidator;
import com.liferay.portal.workflow.kaleo.definition.parser.WorkflowModelParser;
import com.liferay.portal.workflow.kaleo.definition.parser.WorkflowValidator;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Feliphe Marinho
 */
@RunWith(Arquillian.class)
public class XMLWorkflowValidatorTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		Class<?> clazz = getClass();

		ClassLoader classLoader = clazz.getClassLoader();

		_definition = _workflowModelParser.parse(
			classLoader.getResourceAsStream(
				"com/liferay/portal/workflow/kaleo/dependencies" +
					"/single-approver-workflow-definition.xml"));

		_node = new Node(
			null, RandomTestUtil.randomString(),
			RandomTestUtil.randomString()) {

			@Override
			public String getKey() {
				return _KEY;
			}

		};

		_definition.addNode(_node);
	}

	@Test
	public void testValidateNodeWithNodeValidator() throws Exception {
		Bundle bundle = FrameworkUtil.getBundle(XMLWorkflowValidatorTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		AtomicReference<Node> nodeAtomicReference = new AtomicReference<>();

		ServiceRegistration<NodeValidator<Node>> serviceRegistration =
			bundleContext.registerService(
				(Class<NodeValidator<Node>>)(Class<?>)NodeValidator.class,
				new NodeValidator<Node>() {

					@Override
					public String getKey() {
						return _KEY;
					}

					@Override
					public void validate(Definition definition, Node node) {
						nodeAtomicReference.set(node);
					}

				},
				null);

		try {
			_workflowValidator.validate(_definition);

			Assert.assertSame(_node, nodeAtomicReference.get());
		}
		finally {
			serviceRegistration.unregister();
		}
	}

	@Test
	public void testValidateNodeWithoutNodeValidator() throws Exception {
		_workflowValidator.validate(_definition);
	}

	private static final String _KEY = RandomTestUtil.randomString();

	private Definition _definition;
	private Node _node;

	@Inject
	private WorkflowModelParser _workflowModelParser;

	@Inject
	private WorkflowValidator _workflowValidator;

}