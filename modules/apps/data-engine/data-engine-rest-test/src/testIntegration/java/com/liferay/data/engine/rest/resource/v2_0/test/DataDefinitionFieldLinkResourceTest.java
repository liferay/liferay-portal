/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.data.engine.rest.resource.v2_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.data.engine.rest.client.dto.v2_0.DataDefinition;
import com.liferay.data.engine.rest.client.dto.v2_0.DataDefinitionField;
import com.liferay.data.engine.rest.client.dto.v2_0.DataDefinitionFieldLink;
import com.liferay.data.engine.rest.client.dto.v2_0.DataLayout;
import com.liferay.data.engine.rest.client.http.HttpInvoker;
import com.liferay.data.engine.rest.client.pagination.Page;
import com.liferay.data.engine.rest.client.resource.v2_0.DataDefinitionFieldLinkResource;
import com.liferay.data.engine.rest.client.resource.v2_0.DataDefinitionResource;
import com.liferay.data.engine.rest.resource.v2_0.test.util.DataDefinitionTestUtil;
import com.liferay.data.engine.rest.resource.v2_0.test.util.content.type.test.util.ModelResourceActionTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.ResourceActions;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.rule.DataGuard;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.test.rule.Inject;

import java.util.Map;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Jeyvison Nascimento
 */
@DataGuard(scope = DataGuard.Scope.METHOD)
@RunWith(Arquillian.class)
public class DataDefinitionFieldLinkResourceTest
	extends BaseDataDefinitionFieldLinkResourceTestCase {

	@BeforeClass
	public static void setUpClass() throws Exception {
		BaseDataDefinitionFieldLinkResourceTestCase.setUpClass();

		ModelResourceActionTestUtil.populateModelResourceAction(
			_resourceActions);
	}

	@AfterClass
	public static void tearDownClass() throws Exception {
		ModelResourceActionTestUtil.deleteModelResourceAction(_resourceActions);
	}

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		_dataDefinition =
			DataDefinitionTestUtil.addDataDefinitionWithDataLayout(
				testGroup.getGroupId());

		DataDefinitionResource.Builder builder =
			DataDefinitionResource.builder();

		_dataDefinitionResource = builder.authentication(
			"test@liferay.com", TestPropsValues.USER_PASSWORD
		).locale(
			LocaleUtil.getDefault()
		).build();
	}

	@Override
	@Test
	public void testGetDataDefinitionDataDefinitionFieldLinksPage()
		throws Exception {

		super.testGetDataDefinitionDataDefinitionFieldLinksPage();

		_testGetDataDefinitionDataDefinitionFieldLinksPageWithoutPermissions();
	}

	@Override
	protected DataDefinitionFieldLink randomDataDefinitionFieldLink()
		throws Exception {

		DataDefinition dataDefinition = DataDefinition.toDTO(
			DataDefinitionTestUtil.read("data-definition-fieldset.json"));

		DataLayout dataLayout = _dataDefinition.getDefaultDataLayout();

		DataDefinitionField[] dataDefinitionFields =
			dataDefinition.getDataDefinitionFields();

		DataDefinitionField dataDefinitionField = dataDefinitionFields[0];

		dataDefinitionField.setCustomProperties(
			HashMapBuilder.<String, Object>put(
				"ddmStructureId", _dataDefinition.getId()
			).put(
				"ddmStructureLayoutId", dataLayout.getId()
			).build());

		DataDefinitionFieldLink dataDefinitionFieldLink =
			new DataDefinitionFieldLink();

		dataDefinitionFieldLink.setDataDefinition(dataDefinition);
		dataDefinitionFieldLink.setDataLayouts(new DataLayout[] {dataLayout});

		return dataDefinitionFieldLink;
	}

	@Override
	protected DataDefinitionFieldLink
			testGetDataDefinitionDataDefinitionFieldLinksPage_addDataDefinitionFieldLink(
				Long dataDefinitionId,
				DataDefinitionFieldLink dataDefinitionFieldLink)
		throws Exception {

		_dataDefinitionResource.postDataDefinitionByContentType(
			"test", dataDefinitionFieldLink.getDataDefinition());

		return dataDefinitionFieldLink;
	}

	@Override
	protected Long
			testGetDataDefinitionDataDefinitionFieldLinksPage_getDataDefinitionId()
		throws Exception {

		return _dataDefinition.getId();
	}

	private DataDefinition _addDataDefinition(long groupId1, long groupId2)
		throws Exception {

		DataDefinition dataDefinition1 =
			_dataDefinitionResource.postSiteDataDefinitionByContentType(
				groupId1, "journal",
				DataDefinition.toDTO(
					DataDefinitionTestUtil.read(
						"data-definition-fieldset-structure.json")));

		DataDefinition dataDefinition2 = DataDefinition.toDTO(
			DataDefinitionTestUtil.read(
				"data-definition-object-structure-with-fieldset.json"));

		for (DataDefinitionField dataDefinitionField :
				dataDefinition2.getDataDefinitionFields()) {

			Map<String, Object> customProperties =
				dataDefinitionField.getCustomProperties();

			customProperties.put("ddmStructureId", dataDefinition1.getId());
		}

		_dataDefinitionResource.postSiteDataDefinitionByContentType(
			groupId2, "journal", dataDefinition2);

		return dataDefinition1;
	}

	private void _testGetDataDefinitionDataDefinitionFieldLinksPageWithoutPermissions()
		throws Exception {

		User user = UserTestUtil.addUser(
			testCompany, RandomTestUtil.randomString());

		_userLocalService.updateEmailAddressVerified(user.getUserId(), true);

		DataDefinitionFieldLinkResource dataDefinitionFieldLinkResource =
			DataDefinitionFieldLinkResource.builder(
			).authentication(
				user.getEmailAddress(), user.getPasswordUnencrypted()
			).endpoint(
				testCompany.getVirtualHostname(),
				PortalUtil.getPortalServerPort(false), "http"
			).locale(
				LocaleUtil.getDefault()
			).build();

		Group group1 = GroupTestUtil.addGroupWithType(
			GroupConstants.TYPE_SITE_PRIVATE);
		Group group2 = GroupTestUtil.addGroupWithType(
			GroupConstants.TYPE_SITE_PRIVATE);

		DataDefinition dataDefinition = _addDataDefinition(
			group1.getGroupId(), group2.getGroupId());

		HttpInvoker.HttpResponse httpResponse =
			dataDefinitionFieldLinkResource.
				getDataDefinitionDataDefinitionFieldLinksPageHttpResponse(
					dataDefinition.getId(), null);

		Assert.assertEquals(404, httpResponse.getStatusCode());

		_userLocalService.addGroupUser(group1.getGroupId(), user.getUserId());

		UserTestUtil.addUserGroupRole(
			user.getUserId(), group1.getGroupId(),
			RoleConstants.SITE_ADMINISTRATOR);

		Page<DataDefinitionFieldLink> page =
			dataDefinitionFieldLinkResource.
				getDataDefinitionDataDefinitionFieldLinksPage(
					dataDefinition.getId(), null);

		Assert.assertEquals(0, page.getTotalCount());

		_userLocalService.addGroupUser(group2.getGroupId(), user.getUserId());

		UserTestUtil.addUserGroupRole(
			user.getUserId(), group2.getGroupId(),
			RoleConstants.SITE_ADMINISTRATOR);

		page =
			dataDefinitionFieldLinkResource.
				getDataDefinitionDataDefinitionFieldLinksPage(
					dataDefinition.getId(), null);

		Assert.assertEquals(1, page.getTotalCount());
	}

	@Inject
	private static ResourceActions _resourceActions;

	private DataDefinition _dataDefinition;
	private DataDefinitionResource _dataDefinitionResource;

	@Inject
	private UserLocalService _userLocalService;

}