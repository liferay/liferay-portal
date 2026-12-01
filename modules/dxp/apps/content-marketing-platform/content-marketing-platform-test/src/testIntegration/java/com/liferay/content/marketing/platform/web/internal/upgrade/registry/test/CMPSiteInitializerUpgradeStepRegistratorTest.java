/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.content.marketing.platform.web.internal.upgrade.registry.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.model.Release;
import com.liferay.portal.kernel.service.ReleaseLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.upgrade.UpgradeStep;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Nícolas Moura
 */
@RunWith(Arquillian.class)
public class CMPSiteInitializerUpgradeStepRegistratorTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_release = _releaseLocalService.fetchRelease(_SERVLET_CONTEXT_NAME_NEW);

		_releaseLocalService.deleteRelease(_release);
	}

	@After
	public void tearDown() throws Exception {
		_deleteRelease(_SERVLET_CONTEXT_NAME_NEW);
		_deleteRelease(_SERVLET_CONTEXT_NAME_OLD);

		_releaseLocalService.addRelease(_release);
	}

	@Test
	public void testRegister() throws Exception {
		_releaseLocalService.addRelease(_SERVLET_CONTEXT_NAME_OLD, "1.0.0");

		List<UpgradeStep> releaseCreationUpgradeSteps = new ArrayList<>();

		_upgradeStepRegistrator.register(
			new UpgradeStepRegistrator.Registry() {

				@Override
				public void register(
					String fromSchemaVersionString,
					String toSchemaVersionString, UpgradeStep... upgradeSteps) {
				}

				@Override
				public void registerReleaseCreationUpgradeSteps(
					UpgradeStep... upgradeSteps) {

					Collections.addAll(
						releaseCreationUpgradeSteps, upgradeSteps);
				}

			});

		for (UpgradeStep upgradeStep : releaseCreationUpgradeSteps) {
			upgradeStep.upgrade();
		}

		Release release = _releaseLocalService.fetchRelease(
			_SERVLET_CONTEXT_NAME_NEW);

		Assert.assertEquals("1.0.0", release.getSchemaVersion());

		Assert.assertNull(
			_releaseLocalService.fetchRelease(_SERVLET_CONTEXT_NAME_OLD));
	}

	private void _deleteRelease(String servletContextName) {
		Release release = _releaseLocalService.fetchRelease(servletContextName);

		if (release != null) {
			_releaseLocalService.deleteRelease(release);
		}
	}

	private static final String _SERVLET_CONTEXT_NAME_NEW =
		"com.liferay.content.marketing.platform.web";

	private static final String _SERVLET_CONTEXT_NAME_OLD =
		"com.liferay.site.cmp.site.initializer";

	private Release _release;

	@Inject
	private ReleaseLocalService _releaseLocalService;

	@Inject(
		filter = "component.name=com.liferay.content.marketing.platform.web.internal.upgrade.registry.CMPSiteInitializerUpgradeStepRegistrator"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}