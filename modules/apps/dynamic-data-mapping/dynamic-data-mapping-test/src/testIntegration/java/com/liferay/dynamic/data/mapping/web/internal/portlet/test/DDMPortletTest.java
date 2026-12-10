/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.dynamic.data.mapping.web.internal.portlet.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.dynamic.data.mapping.constants.DDMPortletKeys;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.LiferayWindowState;
import com.liferay.portal.kernel.portlet.PortletURLFactory;
import com.liferay.portal.kernel.portlet.url.builder.PortletURLBuilder;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.Base64;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.PortletKeys;
import com.liferay.portal.osgi.web.portlet.container.test.util.PortletContainerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.PortletRequest;

import java.util.Arrays;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Brian Wulbern
 */
@RunWith(Arquillian.class)
public class DDMPortletTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testRenderFormBuilder() throws Exception {
		Group group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypePortletLayout(group);

		LayoutTestUtil.addPortletToLayout(
			TestPropsValues.getUserId(), layout,
			DDMPortletKeys.DYNAMIC_DATA_MAPPING, "column-1", null);

		String name = RandomTestUtil.randomString();

		PortletContainerTestUtil.Response response =
			PortletContainerTestUtil.request(
				PortletURLBuilder.create(
					_portletURLFactory.create(
						PortletContainerTestUtil.getHttpServletRequest(
							group, layout),
						DDMPortletKeys.DYNAMIC_DATA_MAPPING, layout.getPlid(),
						PortletRequest.RENDER_PHASE)
				).setMVCPath(
					"/form_builder.jsp"
				).setParameter(
					"className", DDMStructure.class.getName()
				).setParameter(
					"fieldsJSONArrayString",
					"[{\"name\": \"<b>" + name + "</b>\"}]"
				).setParameter(
					"refererPortletName", PortletKeys.PORTLET_DISPLAY_TEMPLATE
				).setWindowState(
					LiferayWindowState.EXCLUSIVE
				).buildString(),
				HashMapBuilder.put(
					"Authorization",
					() -> {
						User user = TestPropsValues.getUser();

						String credentials =
							user.getEmailAddress() + ":" +
								TestPropsValues.USER_PASSWORD;

						return Arrays.asList(
							"Basic " + Base64.encode(credentials.getBytes()));
					}
				).build());

		String body = response.getBody();

		Assert.assertEquals(body, 200, response.getCode());

		Assert.assertFalse(body.contains("<b>" + name + "</b>"));
		Assert.assertTrue(body.contains("JSON.parse('"));

		_groupLocalService.deleteGroup(group);
	}

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private PortletURLFactory _portletURLFactory;

}