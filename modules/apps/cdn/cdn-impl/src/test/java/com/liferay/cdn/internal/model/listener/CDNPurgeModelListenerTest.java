/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.manager.CDNPurgeManager;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Lourdes Fernández Besada
 */
public class CDNPurgeModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-120955")
	public void testGetModelClass() {
		Assert.assertEquals(
			Group.class, _cdnPurgeModelListener.getModelClass());
	}

	@Test
	@TestInfo("LPD-120955")
	public void testOnAfterCreate() {
		Group group = Mockito.mock(Group.class);

		_cdnPurgeModelListener.onAfterCreate(group);

		Mockito.verify(
			_cdnPurgeManager
		).purge(
			group, null
		);
	}

	@Test
	@TestInfo("LPD-120955")
	public void testOnAfterRemove() {
		Group group = Mockito.mock(Group.class);

		_cdnPurgeModelListener.onAfterRemove(group);

		Mockito.verify(
			_cdnPurgeManager
		).purge(
			null, group
		);
	}

	@Test
	@TestInfo("LPD-120955")
	public void testOnAfterUpdate() {
		Group group = Mockito.mock(Group.class);
		Group originalGroup = Mockito.mock(Group.class);

		_cdnPurgeModelListener.onAfterUpdate(originalGroup, group);

		Mockito.verify(
			_cdnPurgeManager
		).purge(
			group, originalGroup
		);
	}

	private final CDNPurgeManager _cdnPurgeManager = Mockito.mock(
		CDNPurgeManager.class);
	private final CDNPurgeModelListener<Group> _cdnPurgeModelListener =
		new CDNPurgeModelListener<>(_cdnPurgeManager, Group.class);

}