/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.batch.exportimport.internal.dxp.entity.rest.dto.v1_0.converter.test;

import com.liferay.analytics.dxp.entity.rest.dto.v1_0.DXPEntity;
import com.liferay.analytics.dxp.entity.rest.dto.v1_0.Field;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.dao.orm.EntityCache;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.BaseModel;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.vulcan.dto.converter.DTOConverter;

import java.util.concurrent.FutureTask;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Rachael Koestartyo
 */
@RunWith(Arquillian.class)
public class DXPEntityDTOConverterTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testToDTO() throws Exception {
		_group = GroupTestUtil.addGroup();
		_user = UserTestUtil.addUser();

		_userLocalService.addGroupUser(_group.getGroupId(), _user.getUserId());

		DXPEntity dxpEntity = _dxpEntityDTOConverter.toDTO(
			null, _userLocalService.getUser(_user.getUserId()));

		Field field = _getField(dxpEntity, "groupIds");

		_entityCache.clearCache(_group.getClass());

		FutureTask<String> futureTask = new FutureTask<>(field::getValue);

		Thread thread = new Thread(futureTask);

		thread.start();

		Assert.assertTrue(
			ArrayUtil.contains(
				JSONUtil.toLongArray(
					_jsonFactory.createJSONArray(futureTask.get())),
				_group.getGroupId()));
	}

	private Field _getField(DXPEntity dxpEntity, String name) {
		for (Field field : dxpEntity.getFields()) {
			if (StringUtil.equals(field.getName(), name)) {
				return field;
			}
		}

		throw new AssertionError("No field was found with name " + name);
	}

	@Inject(
		filter = "dto.class.name=com.liferay.analytics.dxp.entity.rest.dto.v1_0.DXPEntity"
	)
	private DTOConverter<BaseModel<?>, DXPEntity> _dxpEntityDTOConverter;

	@Inject
	private EntityCache _entityCache;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private JSONFactory _jsonFactory;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}