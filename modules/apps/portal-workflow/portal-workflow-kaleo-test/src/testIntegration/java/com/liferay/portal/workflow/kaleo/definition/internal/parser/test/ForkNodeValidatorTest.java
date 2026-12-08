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
import com.liferay.portal.workflow.kaleo.definition.Fork;
import com.liferay.portal.workflow.kaleo.definition.Join;
import com.liferay.portal.workflow.kaleo.definition.Node;
import com.liferay.portal.workflow.kaleo.definition.State;
import com.liferay.portal.workflow.kaleo.definition.Transition;
import com.liferay.portal.workflow.kaleo.definition.parser.NodeValidator;

import java.util.HashMap;

import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Feliphe Marinho
 */
@RunWith(Arquillian.class)
public class ForkNodeValidatorTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testValidate() throws Exception {
		Fork fork = new Fork(
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		_addTransition(
			new State(
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				true),
			fork);

		Join join = new Join(
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		for (int i = 0; i < 2; i++) {
			Node node = new Node(
				null, RandomTestUtil.randomString(),
				RandomTestUtil.randomString()) {

				@Override
				public String getKey() {
					return RandomTestUtil.randomString();
				}

			};

			_addTransition(fork, node);
			_addTransition(node, join);
		}

		_nodeValidator.validate(
			new Definition(
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), 1),
			fork);
	}

	private void _addTransition(Node sourceNode, Node targetNode) {
		Transition transition = new Transition(
			false, new HashMap<>(), RandomTestUtil.randomString(), sourceNode,
			targetNode);

		sourceNode.addOutgoingTransition(transition);
		targetNode.addIncomingTransition(transition);
	}

	@Inject(
		filter = "component.name=com.liferay.portal.workflow.kaleo.definition.internal.parser.ForkNodeValidator"
	)
	private NodeValidator<Fork> _nodeValidator;

}