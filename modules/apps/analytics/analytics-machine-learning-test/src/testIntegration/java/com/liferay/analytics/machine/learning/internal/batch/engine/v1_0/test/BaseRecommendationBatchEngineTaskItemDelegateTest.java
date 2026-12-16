/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.machine.learning.internal.batch.engine.v1_0.test;

import com.liferay.analytics.dxp.entity.rest.dto.v1_0.AnalyticsMostViewedContentRecommendation;
import com.liferay.analytics.dxp.entity.rest.dto.v1_0.AnalyticsUserContentRecommendation;
import com.liferay.analytics.machine.learning.content.MostViewedContentRecommendationManager;
import com.liferay.analytics.machine.learning.content.UserContentRecommendationManager;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.batch.engine.BaseBatchEngineTaskItemDelegate;
import com.liferay.batch.engine.BatchEngineTaskItemDelegate;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.service.CompanyLocalServiceUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.Collections;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Adriano Interaminense
 */
@RunWith(Arquillian.class)
public class BaseRecommendationBatchEngineTaskItemDelegateTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		Company company = CompanyLocalServiceUtil.getCompany(
			TestPropsValues.getCompanyId());

		_analyticsAdministratorUser = UserTestUtil.addCompanyUser(
			company, RoleConstants.ANALYTICS_ADMINISTRATOR);

		ReflectionTestUtil.setFieldValue(
			_analyticsMostViewedContentRecommendationBatchEngineTaskItemDelegate,
			"contextCompany", company);
		ReflectionTestUtil.setFieldValue(
			_analyticsUserContentRecommendationBatchEngineTaskItemDelegate,
			"contextCompany", company);

		_mostViewedContentRecommendationManager = _replaceManager(
			_analyticsMostViewedContentRecommendationBatchEngineTaskItemDelegate,
			"_mostViewedContentRecommendationManager",
			MostViewedContentRecommendationManager.class);
		_regularUser = UserTestUtil.addUser();
		_userContentRecommendationManager = _replaceManager(
			_analyticsUserContentRecommendationBatchEngineTaskItemDelegate,
			"_userContentRecommendationManager",
			UserContentRecommendationManager.class);
	}

	@After
	public void tearDown() {
		ReflectionTestUtil.setFieldValue(
			_analyticsMostViewedContentRecommendationBatchEngineTaskItemDelegate,
			"_mostViewedContentRecommendationManager",
			_mostViewedContentRecommendationManager);
		ReflectionTestUtil.setFieldValue(
			_analyticsUserContentRecommendationBatchEngineTaskItemDelegate,
			"_userContentRecommendationManager",
			_userContentRecommendationManager);
	}

	@Test
	public void testCreateItem() throws Exception {
		AnalyticsMostViewedContentRecommendation
			analyticsMostViewedContentRecommendation =
				new AnalyticsMostViewedContentRecommendation();

		analyticsMostViewedContentRecommendation.setRecommendedAssetEntryId(
			RandomTestUtil.randomLong());
		analyticsMostViewedContentRecommendation.setScore(
			RandomTestUtil.randomFloat());

		_testCreateItem(
			_analyticsMostViewedContentRecommendationBatchEngineTaskItemDelegate,
			analyticsMostViewedContentRecommendation);

		AnalyticsUserContentRecommendation analyticsUserContentRecommendation =
			new AnalyticsUserContentRecommendation();

		analyticsUserContentRecommendation.setRecommendedAssetEntryId(
			RandomTestUtil.randomLong());
		analyticsUserContentRecommendation.setScore(
			RandomTestUtil.randomFloat());
		analyticsUserContentRecommendation.setUserId(
			RandomTestUtil.randomLong());

		_testCreateItem(
			_analyticsUserContentRecommendationBatchEngineTaskItemDelegate,
			analyticsUserContentRecommendation);
	}

	private <T> T _replaceManager(
		Object batchEngineTaskItemDelegate, String fieldName,
		Class<T> managerClass) {

		return ReflectionTestUtil.getAndSetFieldValue(
			batchEngineTaskItemDelegate, fieldName,
			managerClass.cast(
				ProxyUtil.newProxyInstance(
					managerClass.getClassLoader(),
					new Class<?>[] {managerClass},
					(proxy, method, args) -> null)));
	}

	private <T> void _testCreateItem(
			BaseBatchEngineTaskItemDelegate<T> batchEngineTaskItemDelegate,
			T item)
		throws Exception {

		UserTestUtil.setUser(TestPropsValues.getUser());

		batchEngineTaskItemDelegate.createItem(item, Collections.emptyMap());

		UserTestUtil.setUser(_analyticsAdministratorUser);

		batchEngineTaskItemDelegate.createItem(item, Collections.emptyMap());

		UserTestUtil.setUser(_regularUser);

		Assert.assertThrows(
			PrincipalException.MustHavePermission.class,
			() -> batchEngineTaskItemDelegate.createItem(
				item, Collections.emptyMap()));
	}

	@DeleteAfterTestRun
	private User _analyticsAdministratorUser;

	@Inject(
		filter = "component.name=com.liferay.analytics.machine.learning.internal.batch.engine.v1_0.AnalyticsMostViewedContentRecommendationBatchEngineTaskItemDelegate",
		type = BatchEngineTaskItemDelegate.class
	)
	private BaseBatchEngineTaskItemDelegate
		<AnalyticsMostViewedContentRecommendation>
			_analyticsMostViewedContentRecommendationBatchEngineTaskItemDelegate;

	@Inject(
		filter = "component.name=com.liferay.analytics.machine.learning.internal.batch.engine.v1_0.AnalyticsUserContentRecommendationBatchEngineTaskItemDelegate",
		type = BatchEngineTaskItemDelegate.class
	)
	private BaseBatchEngineTaskItemDelegate<AnalyticsUserContentRecommendation>
		_analyticsUserContentRecommendationBatchEngineTaskItemDelegate;

	private MostViewedContentRecommendationManager
		_mostViewedContentRecommendationManager;

	@DeleteAfterTestRun
	private User _regularUser;

	private UserContentRecommendationManager _userContentRecommendationManager;

}