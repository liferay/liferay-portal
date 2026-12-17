/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.segments.web.internal.portlet.action;

import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.permission.UserPermissionUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.segments.field.customizer.SegmentsFieldCustomizer;
import com.liferay.segments.field.customizer.SegmentsFieldCustomizerRegistry;

import java.util.Locale;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author David Arques
 */
public class GetSegmentsFieldValueNameMVCResourceCommandTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		ReflectionTestUtil.setFieldValue(
			_getSegmentsFieldValueNameMVCResourceCommand,
			"_segmentsFieldCustomizerRegistry",
			_segmentsFieldCustomizerRegistry);
		ReflectionTestUtil.setFieldValue(
			_getSegmentsFieldValueNameMVCResourceCommand, "_userLocalService",
			_userLocalService);
	}

	@Test
	public void testGetFieldValueNameJSONObjectWithExistingSegmentsFieldCustomizer() {
		String entityName = RandomTestUtil.randomString();
		String fieldName = RandomTestUtil.randomString();
		String fieldValue = RandomTestUtil.randomString();
		String fieldValueName = RandomTestUtil.randomString();
		Locale locale = LocaleUtil.getDefault();

		Mockito.doReturn(
			_createSegmentsFieldCustomizer(fieldValue, fieldValueName, locale)
		).when(
			_segmentsFieldCustomizerRegistry
		).getSegmentsFieldCustomizer(
			entityName, fieldName
		);

		JSONObject jsonObject =
			_getSegmentsFieldValueNameMVCResourceCommand.
				getFieldValueNameJSONObject(
					RandomTestUtil.randomLong(), entityName, fieldName,
					fieldValue, locale, RandomTestUtil.randomLong());

		JSONObject expectedJSONObject = JSONUtil.put(
			"fieldValueName", fieldValueName);

		Assert.assertEquals(
			expectedJSONObject.toString(), jsonObject.toString());

		long companyId = RandomTestUtil.randomLong();

		_testGetFieldValueNameJSONObjectWithUser(
			companyId, false, false, companyId, false);
		_testGetFieldValueNameJSONObjectWithUser(
			companyId, false, true, companyId, true);
		_testGetFieldValueNameJSONObjectWithUser(
			companyId, true, false, RandomTestUtil.randomLong(), true);
		_testGetFieldValueNameJSONObjectWithUser(
			companyId, true, true, companyId, false);
	}

	@Test
	public void testGetFieldValueNameJSONObjectWithNonexistingSegmentsFieldCustomizer() {
		String entityName = RandomTestUtil.randomString();
		String fieldName = RandomTestUtil.randomString();

		Mockito.doReturn(
			null
		).when(
			_segmentsFieldCustomizerRegistry
		).getSegmentsFieldCustomizer(
			entityName, fieldName
		);

		JSONObject jsonObject =
			_getSegmentsFieldValueNameMVCResourceCommand.
				getFieldValueNameJSONObject(
					RandomTestUtil.randomLong(), entityName, fieldName,
					RandomTestUtil.randomString(), LocaleUtil.getDefault(),
					RandomTestUtil.randomLong());

		Assert.assertEquals("{}", jsonObject.toString());
	}

	private SegmentsFieldCustomizer _createSegmentsFieldCustomizer(
		String fieldValue, Object fieldValueName, Locale locale) {

		SegmentsFieldCustomizer segmentsFieldCustomizer = Mockito.mock(
			SegmentsFieldCustomizer.class);

		Mockito.doReturn(
			fieldValueName
		).when(
			segmentsFieldCustomizer
		).getFieldValueName(
			fieldValue, locale
		);

		return segmentsFieldCustomizer;
	}

	private void _testGetFieldValueNameJSONObjectWithUser(
		long companyId, boolean groupUser, boolean resolved, long userCompanyId,
		boolean viewPermission) {

		String fieldValue = RandomTestUtil.randomString();
		String fieldValueName = RandomTestUtil.randomString();
		Locale locale = LocaleUtil.getDefault();

		SegmentsFieldCustomizer segmentsFieldCustomizer =
			_createSegmentsFieldCustomizer(fieldValue, fieldValueName, locale);

		User user = Mockito.mock(User.class);

		Mockito.when(
			user.getCompanyId()
		).thenReturn(
			userCompanyId
		);

		long userId = RandomTestUtil.randomLong();

		Mockito.when(
			user.getUserId()
		).thenReturn(
			userId
		);

		Mockito.when(
			segmentsFieldCustomizer.getClassedModel(fieldValue)
		).thenReturn(
			user
		);

		String entityName = RandomTestUtil.randomString();
		String fieldName = RandomTestUtil.randomString();

		Mockito.when(
			_segmentsFieldCustomizerRegistry.getSegmentsFieldCustomizer(
				entityName, fieldName)
		).thenReturn(
			segmentsFieldCustomizer
		);

		long scopeGroupId = RandomTestUtil.randomLong();

		Mockito.when(
			_userLocalService.hasGroupUser(scopeGroupId, userId)
		).thenReturn(
			groupUser
		);

		try (MockedStatic<UserPermissionUtil> userPermissionUtilMockedStatic =
				Mockito.mockStatic(UserPermissionUtil.class)) {

			userPermissionUtilMockedStatic.when(
				() -> UserPermissionUtil.contains(
					PermissionThreadLocal.getPermissionChecker(), userId,
					ActionKeys.VIEW)
			).thenReturn(
				viewPermission
			);

			JSONObject jsonObject =
				_getSegmentsFieldValueNameMVCResourceCommand.
					getFieldValueNameJSONObject(
						companyId, entityName, fieldName, fieldValue, locale,
						scopeGroupId);

			if (resolved) {
				Assert.assertEquals(
					fieldValueName, jsonObject.getString("fieldValueName"));
			}
			else {
				Assert.assertEquals(
					fieldValue, jsonObject.getString("fieldValueName"));
			}
		}
	}

	private final GetSegmentsFieldValueNameMVCResourceCommand
		_getSegmentsFieldValueNameMVCResourceCommand =
			new GetSegmentsFieldValueNameMVCResourceCommand();
	private final SegmentsFieldCustomizerRegistry
		_segmentsFieldCustomizerRegistry = Mockito.mock(
			SegmentsFieldCustomizerRegistry.class);
	private final UserLocalService _userLocalService = Mockito.mock(
		UserLocalService.class);

}