/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.changeset.web.internal.portlet.data.handler.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.blogs.model.BlogsEntry;
import com.liferay.exportimport.changeset.constants.ChangesetPortletKeys;
import com.liferay.exportimport.kernel.lar.PortletDataContext;
import com.liferay.exportimport.kernel.lar.PortletDataContextFactoryUtil;
import com.liferay.exportimport.kernel.lar.PortletDataHandler;
import com.liferay.exportimport.kernel.lar.StagedModelType;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.zip.ZipWriter;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Alejandro Tardín
 */
@RunWith(Arquillian.class)
public class ChangesetPortletDataHandlerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testExportData() throws Exception {
		ReflectionTestUtil.invoke(
			_portletDataHandler, "setDeletionSystemEventStagedModelTypes",
			new Class<?>[] {StagedModelType[].class},
			(Object)new StagedModelType[] {new StagedModelType(User.class)});

		StagedModelType stagedModelType = new StagedModelType(BlogsEntry.class);

		PortletDataContext portletDataContext =
			PortletDataContextFactoryUtil.createExportPortletDataContext(
				TestPropsValues.getCompanyId(), TestPropsValues.getGroupId(),
				HashMapBuilder.put(
					"stagedModelTypes",
					new String[] {
						String.valueOf(stagedModelType),
						String.valueOf(new StagedModelType(User.class))
					}
				).build(),
				null, null, new ZipWriter());

		portletDataContext.setPortletId(ChangesetPortletKeys.CHANGESET);

		_portletDataHandler.exportData(
			portletDataContext, ChangesetPortletKeys.CHANGESET, null);

		Assert.assertArrayEquals(
			new StagedModelType[] {stagedModelType},
			_portletDataHandler.getDeletionSystemEventStagedModelTypes());
	}

	@Inject(filter = "jakarta.portlet.name=" + ChangesetPortletKeys.CHANGESET)
	private PortletDataHandler _portletDataHandler;

}