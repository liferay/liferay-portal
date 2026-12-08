/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.test.rule.DataGuard;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.workflow.kaleo.definition.Node;
import com.liferay.portal.workflow.kaleo.model.KaleoNode;

import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Feliphe Marinho
 */
@DataGuard(scope = DataGuard.Scope.METHOD)
@RunWith(Arquillian.class)
public class KaleoNodeLocalServiceTest extends BaseKaleoLocalServiceTestCase {

	@Test
	public void testAddKaleoNode() throws Exception {
		String key = RandomTestUtil.randomString();

		KaleoNode kaleoNode = addKaleoNode(
			addKaleoInstance(),
			new Node(
				null, RandomTestUtil.randomString(),
				RandomTestUtil.randomString()) {

				@Override
				public String getKey() {
					return key;
				}

			});

		Assert.assertEquals(key, kaleoNode.getType());
	}

}