/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.manager.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.cdn.manager.CDNPurgeManager;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.test.util.LayoutPageTemplateTestUtil;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.layout.utility.page.kernel.constants.LayoutUtilityPageEntryConstants;
import com.liferay.layout.utility.page.model.LayoutUtilityPageEntry;
import com.liferay.layout.utility.page.service.LayoutUtilityPageEntryLocalService;
import com.liferay.petra.io.StreamUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.test.util.CompanyConfigurationTemporarySwapper;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.transaction.Propagation;
import com.liferay.portal.kernel.transaction.TransactionConfig;
import com.liferay.portal.kernel.transaction.TransactionInvokerUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import com.sun.net.httpserver.HttpServer;

import java.io.InputStream;

import java.net.InetSocketAddress;

import java.util.Arrays;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Gianmarco Brunialti Masera
 */
@RunWith(Arquillian.class)
public class CDNPurgeManagerImplTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_httpServer = HttpServer.create(
			new InetSocketAddress("127.0.0.1", 0), 0);

		_httpServer.createContext(
			"/purge",
			httpExchange -> {
				try (InputStream inputStream = httpExchange.getRequestBody()) {
					_bodies.add(
						new String(StreamUtil.toByteArray(inputStream)));
				}

				httpExchange.sendResponseHeaders(200, -1);

				httpExchange.close();
			});

		_httpServer.start();

		_companyConfigurationTemporarySwapper =
			_getCDNCompanyConfigurationTemporarySwapper();
	}

	@After
	public void tearDown() throws Exception {
		_companyConfigurationTemporarySwapper.close();

		_httpServer.stop(0);
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-118900")
	public void testPurgeByCacheTags() throws Throwable {
		long companyId = TestPropsValues.getCompanyId();

		Assert.assertTrue(_cdnPurgeManager.isEnabled(companyId));

		String cacheTag1 = RandomTestUtil.randomString();
		String cacheTag2 = RandomTestUtil.randomString();

		TransactionInvokerUtil.invoke(
			_transactionConfig,
			() -> {
				_cdnPurgeManager.purgeByCacheTags(
					Arrays.asList(cacheTag1), companyId);
				_cdnPurgeManager.purgeByCacheTags(
					Arrays.asList(cacheTag2), companyId);

				Assert.assertNull(_bodies.poll(1, TimeUnit.SECONDS));

				return null;
			});

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
			_bodies.poll(30, TimeUnit.SECONDS));

		JSONArray jsonArray = jsonObject.getJSONArray("tags");

		Assert.assertEquals(cacheTag1, jsonArray.getString(0));
		Assert.assertEquals(cacheTag2, jsonArray.getString(1));

		Assert.assertNull(_bodies.poll(2, TimeUnit.SECONDS));

		String cacheTag3 = RandomTestUtil.randomString();

		Assert.assertThrows(
			IllegalStateException.class,
			() -> TransactionInvokerUtil.invoke(
				_transactionConfig,
				() -> {
					_cdnPurgeManager.purgeByCacheTags(
						Arrays.asList(cacheTag3), companyId);

					throw new IllegalStateException();
				}));

		Assert.assertNull(_bodies.poll(2, TimeUnit.SECONDS));
	}

	@FeatureFlag(enable = false, value = "LPD-107638")
	@Test
	@TestInfo("LPD-118900")
	public void testPurgeByCacheTagsWithFeatureFlagDisabled() throws Exception {
		long companyId = TestPropsValues.getCompanyId();

		Assert.assertFalse(_cdnPurgeManager.isEnabled(companyId));

		_cdnPurgeManager.purgeByCacheTags(
			Arrays.asList(RandomTestUtil.randomString()), companyId);

		Assert.assertNull(_bodies.poll(2, TimeUnit.SECONDS));
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-118900")
	public void testPurgeOnLayoutUpdate() throws Exception {
		Group group = GroupTestUtil.addGroup();

		Layout contentLayout = LayoutTestUtil.addTypeContentLayout(group);

		_testPurgeOnLayoutUpdate(contentLayout, false);

		ContentLayoutTestUtil.publishLayout(
			contentLayout.fetchDraftLayout(), contentLayout);

		_testPurgeOnLayoutUpdate(contentLayout, true);

		Layout privateContentLayout = LayoutTestUtil.addTypeContentLayout(
			group, true, false);

		_testPurgeOnLayoutUpdate(privateContentLayout, false);

		ContentLayoutTestUtil.publishLayout(
			privateContentLayout.fetchDraftLayout(), privateContentLayout);

		_testPurgeOnLayoutUpdate(privateContentLayout, false);

		_testPurgeOnLayoutUpdate(
			LayoutTestUtil.addTypePortletLayout(group), true);
		_testPurgeOnLayoutUpdate(
			LayoutTestUtil.addTypePortletLayout(group, true), false);

		LayoutPageTemplateEntry basicLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				group.getGroupId(), LayoutPageTemplateEntryTypeConstants.BASIC,
				WorkflowConstants.STATUS_APPROVED);

		_testPurgeOnLayoutUpdate(
			_layoutLocalService.getLayout(
				basicLayoutPageTemplateEntry.getPlid()),
			false);

		LayoutPageTemplateEntry displayPageLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				group.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
				WorkflowConstants.STATUS_APPROVED);

		_testPurgeOnLayoutUpdate(
			_layoutLocalService.getLayout(
				displayPageLayoutPageTemplateEntry.getPlid()),
			true);

		LayoutPageTemplateEntry masterLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				group.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
				WorkflowConstants.STATUS_APPROVED);

		_testPurgeOnLayoutUpdate(
			_layoutLocalService.getLayout(
				masterLayoutPageTemplateEntry.getPlid()),
			true);

		LayoutPageTemplateEntry widgetPageLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				group.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.WIDGET_PAGE,
				WorkflowConstants.STATUS_APPROVED);

		_testPurgeOnLayoutUpdate(
			_layoutLocalService.getLayout(
				widgetPageLayoutPageTemplateEntry.getPlid()),
			true);

		LayoutUtilityPageEntry layoutUtilityPageEntry =
			_layoutUtilityPageEntryLocalService.addLayoutUtilityPageEntry(
				null, TestPropsValues.getUserId(), group.getGroupId(), 0, 0,
				true, RandomTestUtil.randomString(),
				LayoutUtilityPageEntryConstants.TYPE_SC_INTERNAL_SERVER_ERROR,
				null, ServiceContextTestUtil.getServiceContext());

		_testPurgeOnLayoutUpdate(
			_layoutLocalService.getLayout(layoutUtilityPageEntry.getPlid()),
			true);
	}

	private CompanyConfigurationTemporarySwapper
			_getCDNCompanyConfigurationTemporarySwapper()
		throws Exception {

		InetSocketAddress inetSocketAddress = _httpServer.getAddress();

		return new CompanyConfigurationTemporarySwapper(
			TestPropsValues.getCompanyId(),
			"com.liferay.cdn.configuration.CDNConfiguration",
			HashMapDictionaryBuilder.<String, Object>put(
				"coalesceWindow", 100L
			).put(
				"enabled", true
			).put(
				"endpoint",
				StringBundler.concat(
					"http://127.0.0.1:", inetSocketAddress.getPort(), "/purge")
			).put(
				"namespace", _NAMESPACE
			).put(
				"providerKey", "webhook"
			).build());
	}

	private void _testPurgeOnLayoutUpdate(Layout layout, boolean expectPurge)
		throws Exception {

		while (_bodies.poll(500, TimeUnit.MILLISECONDS) != null);

		_layoutLocalService.updateName(
			_layoutLocalService.getLayout(layout.getPlid()),
			RandomTestUtil.randomString(),
			LocaleUtil.toLanguageId(LocaleUtil.getSiteDefault()));

		String body = _bodies.poll(2, TimeUnit.SECONDS);

		if (!expectPurge) {
			Assert.assertNull(body);

			return;
		}

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(body);

		JSONArray jsonArray = jsonObject.getJSONArray("tags");

		Assert.assertEquals(
			_NAMESPACE + "layout" + layout.getPlid(), jsonArray.getString(0));
		Assert.assertEquals(1, jsonArray.length());
	}

	private static final String _NAMESPACE = RandomTestUtil.randomString();

	private static final TransactionConfig _transactionConfig =
		TransactionConfig.Factory.create(
			Propagation.REQUIRED, new Class<?>[] {Exception.class});

	private final BlockingQueue<String> _bodies = new LinkedBlockingQueue<>();

	@Inject
	private CDNPurgeManager _cdnPurgeManager;

	private CompanyConfigurationTemporarySwapper
		_companyConfigurationTemporarySwapper;
	private HttpServer _httpServer;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutUtilityPageEntryLocalService
		_layoutUtilityPageEntryLocalService;

}