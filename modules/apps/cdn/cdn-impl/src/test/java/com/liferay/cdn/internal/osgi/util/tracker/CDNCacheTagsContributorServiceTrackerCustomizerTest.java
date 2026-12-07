/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.osgi.util.tracker;

import com.liferay.cdn.cache.tag.contributor.CDNCacheTagsContributor;
import com.liferay.cdn.internal.model.listener.CDNPurgeModelListener;
import com.liferay.cdn.manager.CDNPurgeManager;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceReference;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Lourdes Fernández Besada
 */
public class CDNCacheTagsContributorServiceTrackerCustomizerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		ReflectionTestUtil.setFieldValue(
			_cdnCacheTagsContributorServiceTrackerCustomizer, "_bundleContext",
			_bundleContext);
		ReflectionTestUtil.setFieldValue(
			_cdnCacheTagsContributorServiceTrackerCustomizer,
			"_cdnPurgeManager", _cdnPurgeManager);
	}

	@Test
	@TestInfo("LPD-118900")
	public void testAddingService() {
		ServiceReference<CDNCacheTagsContributor<?>> firstServiceReference =
			_mockServiceReference(Layout.class);

		String firstModelClassName =
			_cdnCacheTagsContributorServiceTrackerCustomizer.addingService(
				firstServiceReference);

		ServiceReference<CDNCacheTagsContributor<?>> secondServiceReference =
			_mockServiceReference(Layout.class);

		String secondModelClassName =
			_cdnCacheTagsContributorServiceTrackerCustomizer.addingService(
				secondServiceReference);

		Assert.assertEquals(Layout.class.getName(), firstModelClassName);
		Assert.assertEquals(Layout.class.getName(), secondModelClassName);

		Mockito.verify(
			_bundleContext, Mockito.times(1)
		).registerService(
			Mockito.eq(ModelListener.class.getName()),
			Mockito.any(CDNPurgeModelListener.class), Mockito.isNull()
		);

		_testAddingServiceWithInvalidModelClass(Object.class);
		_testAddingServiceWithInvalidModelClass(null);
	}

	@Test
	@TestInfo("LPD-118900")
	public void testRemovedService() {
		ServiceRegistration<?> serviceRegistration = Mockito.mock(
			ServiceRegistration.class);

		Mockito.doReturn(
			serviceRegistration
		).when(
			_bundleContext
		).registerService(
			Mockito.eq(ModelListener.class.getName()),
			Mockito.any(CDNPurgeModelListener.class), Mockito.isNull()
		);

		ServiceReference<CDNCacheTagsContributor<?>> firstServiceReference =
			_mockServiceReference(Layout.class);

		_cdnCacheTagsContributorServiceTrackerCustomizer.addingService(
			firstServiceReference);

		ServiceReference<CDNCacheTagsContributor<?>> secondServiceReference =
			_mockServiceReference(Layout.class);

		_cdnCacheTagsContributorServiceTrackerCustomizer.addingService(
			secondServiceReference);

		_cdnCacheTagsContributorServiceTrackerCustomizer.removedService(
			firstServiceReference, Layout.class.getName());

		Mockito.verify(
			serviceRegistration, Mockito.never()
		).unregister();

		_cdnCacheTagsContributorServiceTrackerCustomizer.removedService(
			secondServiceReference, Layout.class.getName());

		Mockito.verify(
			serviceRegistration
		).unregister();
	}

	private <T> ServiceReference<CDNCacheTagsContributor<?>>
		_mockServiceReference(Class<T> modelClass) {

		CDNCacheTagsContributor<?> cdnCacheTagsContributor = Mockito.mock(
			CDNCacheTagsContributor.class);

		Mockito.doReturn(
			modelClass
		).when(
			cdnCacheTagsContributor
		).getModelClass();

		return _mockServiceReferenceForContributor(cdnCacheTagsContributor);
	}

	private ServiceReference<CDNCacheTagsContributor<?>>
		_mockServiceReferenceForContributor(
			CDNCacheTagsContributor<?> cdnCacheTagsContributor) {

		@SuppressWarnings("unchecked")
		ServiceReference<CDNCacheTagsContributor<?>> serviceReference =
			Mockito.mock(ServiceReference.class);

		Mockito.doReturn(
			cdnCacheTagsContributor
		).when(
			_bundleContext
		).getService(
			serviceReference
		);

		return serviceReference;
	}

	private void _testAddingServiceWithInvalidModelClass(Class<?> modelClass) {
		Mockito.clearInvocations(_bundleContext);

		CDNCacheTagsContributor<?> cdnCacheTagsContributor = Mockito.mock(
			CDNCacheTagsContributor.class);

		Mockito.doReturn(
			modelClass
		).when(
			cdnCacheTagsContributor
		).getModelClass();

		ServiceReference<CDNCacheTagsContributor<?>> serviceReference =
			_mockServiceReferenceForContributor(cdnCacheTagsContributor);

		Assert.assertNull(
			_cdnCacheTagsContributorServiceTrackerCustomizer.addingService(
				serviceReference));

		Mockito.verify(
			_bundleContext
		).ungetService(
			serviceReference
		);

		Mockito.verify(
			_bundleContext, Mockito.never()
		).registerService(
			Mockito.anyString(), Mockito.any(), Mockito.any()
		);
	}

	private final BundleContext _bundleContext = Mockito.mock(
		BundleContext.class);
	private final CDNCacheTagsContributorServiceTrackerCustomizer
		_cdnCacheTagsContributorServiceTrackerCustomizer =
			new CDNCacheTagsContributorServiceTrackerCustomizer();
	private final CDNPurgeManager _cdnPurgeManager = Mockito.mock(
		CDNPurgeManager.class);

}