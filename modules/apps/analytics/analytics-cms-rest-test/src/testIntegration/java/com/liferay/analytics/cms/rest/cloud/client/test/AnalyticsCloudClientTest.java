/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.cms.rest.cloud.client.test;

import com.liferay.analytics.cms.rest.cloud.client.AnalyticsCloudClient;
import com.liferay.analytics.cms.rest.cloud.client.constants.IndividualSegmentConstants;
import com.liferay.analytics.cms.rest.dto.v1_0.IndividualSegment;
import com.liferay.analytics.settings.configuration.AnalyticsConfiguration;
import com.liferay.analytics.settings.rest.manager.AnalyticsSettingsManager;
import com.liferay.analytics.test.util.AnalyticsCloudHttpServer;
import com.liferay.analytics.test.util.AnalyticsCompanyConfigurationTemporarySwapper;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.URLCodec;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.vulcan.pagination.Page;
import com.liferay.portal.vulcan.pagination.Pagination;

import java.util.ArrayList;
import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Marcos Martins
 */
@RunWith(Arquillian.class)
public class AnalyticsCloudClientTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testGetIndividualSegmentsPage() throws Exception {
		_testGetIndividualSegmentsPage();
		_testGetIndividualSegmentsPageWithErrorResponse();
		_testGetIndividualSegmentsPageWithInvalidValues();
	}

	private void _assertParameter(
		String expectedValue, String name, String url) {

		Assert.assertEquals(
			expectedValue,
			URLCodec.decodeURL(
				HttpComponentsUtil.getParameter(url, name, false)));
	}

	private AnalyticsConfiguration _getAnalyticsConfiguration()
		throws Exception {

		return _analyticsSettingsManager.getAnalyticsConfiguration(
			TestPropsValues.getCompanyId());
	}

	private void _testGetIndividualSegmentsPage() throws Exception {
		long channelId = RandomTestUtil.randomLong();
		String dataSourceId = String.valueOf(RandomTestUtil.randomLong());
		String filter = RandomTestUtil.randomString();
		String id = RandomTestUtil.randomString();
		long individualsCount = RandomTestUtil.randomLong();
		String name = RandomTestUtil.randomString();
		long totalCount = RandomTestUtil.randomLong();

		try (AnalyticsCloudHttpServer analyticsCloudHttpServer =
				new AnalyticsCloudHttpServer(
					"/api/1.0/individual-segments",
					() -> JSONUtil.put(
						"_embedded",
						JSONUtil.put(
							"individual-segments",
							JSONUtil.putAll(
								JSONUtil.put(
									"channelId", String.valueOf(channelId)
								).put(
									"filter", filter
								).put(
									"id", id
								).put(
									"individualCount", individualsCount
								).put(
									"name", name
								).put(
									"segmentCategory", "INDIVIDUAL"
								).put(
									"segmentType", "BATCH"
								).put(
									"status", "ACTIVE"
								),
								JSONUtil.put(
									"channelId", String.valueOf(channelId)
								).put(
									"filter", RandomTestUtil.randomString()
								).put(
									"id", RandomTestUtil.randomString()
								).put(
									"individualCount",
									RandomTestUtil.randomLong()
								).put(
									"name", RandomTestUtil.randomString()
								).put(
									"segmentCategory",
									RandomTestUtil.randomString()
								).put(
									"segmentType", RandomTestUtil.randomString()
								).put(
									"status", RandomTestUtil.randomString()
								)))
					).put(
						"page", JSONUtil.put("totalElements", totalCount)
					).toString());

			AnalyticsCompanyConfigurationTemporarySwapper
				analyticsCompanyConfigurationTemporarySwapper =
					new AnalyticsCompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(), dataSourceId, true,
						analyticsCloudHttpServer.getURL())) {

			Page<IndividualSegment> individualSegmentsPage =
				_analyticsCloudClient.getIndividualSegmentsPage(
					_getAnalyticsConfiguration(), channelId,
					Pagination.of(2, 2),
					new String[] {
						IndividualSegmentConstants.SEGMENT_CATEGORY_INDIVIDUAL
					},
					new String[] {
						IndividualSegmentConstants.SEGMENT_TYPE_BATCH
					});

			List<IndividualSegment> individualSegments = new ArrayList<>(
				individualSegmentsPage.getItems());

			IndividualSegment individualSegment = individualSegments.get(0);

			Assert.assertEquals(
				String.valueOf(channelId), individualSegment.getChannelId());
			Assert.assertEquals(filter, individualSegment.getFilter());
			Assert.assertEquals(id, individualSegment.getId());
			Assert.assertEquals(
				Long.valueOf(individualsCount),
				individualSegment.getIndividualsCount());
			Assert.assertEquals(name, individualSegment.getName());
			Assert.assertEquals(
				"INDIVIDUAL", individualSegment.getSegmentCategory());
			Assert.assertEquals("BATCH", individualSegment.getSegmentType());
			Assert.assertEquals("ACTIVE", individualSegment.getStatus());

			Assert.assertEquals(
				individualSegments.toString(), 2, individualSegments.size());

			Assert.assertEquals(
				totalCount, individualSegmentsPage.getTotalCount());

			String location = analyticsCloudHttpServer.getLocation();

			_assertParameter("1", "page", location);
			_assertParameter("2", "size", location);
			_assertParameter(
				StringBundler.concat(
					"channelId eq ", channelId,
					" and (segmentCategory eq 'INDIVIDUAL') and status eq ",
					"'ACTIVE' and (type eq 'BATCH')"),
				"filter", location);
			_assertParameter(dataSourceId, "dataSourceId", location);
		}
	}

	private void _testGetIndividualSegmentsPageWithErrorResponse()
		throws Exception {

		try (AnalyticsCloudHttpServer analyticsCloudHttpServer =
				new AnalyticsCloudHttpServer(
					"/api/1.0/individual-segments",
					() -> {
						throw new Exception();
					});

			AnalyticsCompanyConfigurationTemporarySwapper
				analyticsCompanyConfigurationTemporarySwapper =
					new AnalyticsCompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						RandomTestUtil.randomString(), true,
						analyticsCloudHttpServer.getURL())) {

			_analyticsCloudClient.getIndividualSegmentsPage(
				_getAnalyticsConfiguration(), null,
				Pagination.of(
					RandomTestUtil.randomInt(1, 100),
					RandomTestUtil.randomInt(1, 100)),
				null, null);

			Assert.fail();
		}
		catch (PortalException portalException) {
			Assert.assertEquals(
				"Unable to get individual segments",
				portalException.getMessage());
		}
	}

	private void _testGetIndividualSegmentsPageWithInvalidValues()
		throws Exception {

		try (AnalyticsCloudHttpServer analyticsCloudHttpServer =
				new AnalyticsCloudHttpServer(
					"/api/1.0/individual-segments",
					() -> JSONUtil.put(
						"page",
						JSONUtil.put(
							"totalElements", RandomTestUtil.randomLong())
					).toString());

			AnalyticsCompanyConfigurationTemporarySwapper
				analyticsCompanyConfigurationTemporarySwapper =
					new AnalyticsCompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						RandomTestUtil.randomString(), true,
						analyticsCloudHttpServer.getURL())) {

			AnalyticsConfiguration analyticsConfiguration =
				_getAnalyticsConfiguration();

			try {
				_analyticsCloudClient.getIndividualSegmentsPage(
					analyticsConfiguration, null,
					Pagination.of(
						RandomTestUtil.randomInt(1, 100),
						RandomTestUtil.randomInt(1, 100)),
					new String[] {"INVALID"}, null);

				Assert.fail();
			}
			catch (IllegalArgumentException illegalArgumentException) {
				Assert.assertEquals(
					"Invalid segment category: INVALID",
					illegalArgumentException.getMessage());
			}

			try {
				_analyticsCloudClient.getIndividualSegmentsPage(
					analyticsConfiguration, null,
					Pagination.of(
						RandomTestUtil.randomInt(1, 100),
						RandomTestUtil.randomInt(1, 100)),
					null, new String[] {"INVALID"});

				Assert.fail();
			}
			catch (IllegalArgumentException illegalArgumentException) {
				Assert.assertEquals(
					"Invalid segment type: INVALID",
					illegalArgumentException.getMessage());
			}

			Assert.assertNull(analyticsCloudHttpServer.getLocation());
		}
	}

	@Inject
	private AnalyticsCloudClient _analyticsCloudClient;

	@Inject
	private AnalyticsSettingsManager _analyticsSettingsManager;

}