/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.batch.engine.internal.bundle;

import com.liferay.batch.engine.internal.instance.lifecycle.MultiCompanyBatchEngineUnitPortalInstanceLifecycleListener;
import com.liferay.batch.engine.internal.unit.MultiCompanyBatchEngineUnitProcessor;
import com.liferay.batch.engine.unit.BatchEngineUnit;
import com.liferay.batch.engine.unit.BatchEngineUnitMetaInfo;
import com.liferay.batch.engine.unit.BatchEngineUnitProcessor;
import com.liferay.batch.engine.unit.BatchEngineUnitReader;
import com.liferay.osgi.service.tracker.collections.ActivationScope;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.instance.lifecycle.PortalInstanceLifecycleListener;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.module.util.ServiceLatch;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.servlet.InitialRequestSyncUtil;
import com.liferay.portal.kernel.upgrade.util.UpgradeProcessUtil;
import com.liferay.portal.kernel.util.MapUtil;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Dictionary;
import java.util.List;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.BundleEvent;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.util.tracker.BundleTracker;
import org.osgi.util.tracker.BundleTrackerCustomizer;

/**
 * @author Raymond Augé
 */
@Component(service = {})
public class BatchEngineBundleTracker {

	@Activate
	protected void activate(BundleContext bundleContext) {
		InitialRequestSyncUtil.registerSyncCallable(
			() -> {
				ServiceLatch serviceLatch = new ServiceLatch(bundleContext);

				serviceLatch.waitFor(
					BatchEngineUnitProcessor.class,
					batchEngineUnitProcessor ->
						_batchEngineUnitProcessor = batchEngineUnitProcessor
				).waitFor(
					BatchEngineUnitReader.class,
					batchEngineUnitReader ->
						_batchEngineUnitReader = batchEngineUnitReader
				).openOn(
					() -> {
						_multiCompanyBatchEngineUnitProcessor =
							new MultiCompanyBatchEngineUnitProcessor(
								_batchEngineUnitProcessor,
								_companyLocalService);

						_activationScope.add(
							bundleContext.registerService(
								PortalInstanceLifecycleListener.class,
								new MultiCompanyBatchEngineUnitPortalInstanceLifecycleListener(
									_multiCompanyBatchEngineUnitProcessor),
								MapUtil.singletonDictionary(
									"service.ranking", Integer.MIN_VALUE)));

						BundleTracker<Bundle> bundleTracker =
							_activationScope.add(
								new BundleTracker<>(
									bundleContext, Bundle.ACTIVE,
									new BatchEngineBundleTrackerCustomizer()),
								BundleTracker::close);

						bundleTracker.open();
					}
				);

				return null;
			});
	}

	@Deactivate
	protected void deactivate() {
		_activationScope.close();
	}

	private static final Log _log = LogFactoryUtil.getLog(
		BatchEngineBundleTracker.class);

	private final ActivationScope _activationScope = new ActivationScope();
	private BatchEngineUnitProcessor _batchEngineUnitProcessor;
	private BatchEngineUnitReader _batchEngineUnitReader;

	@Reference
	private CompanyLocalService _companyLocalService;

	private MultiCompanyBatchEngineUnitProcessor
		_multiCompanyBatchEngineUnitProcessor;

	private class BatchEngineBundleTrackerCustomizer
		implements BundleTrackerCustomizer<Bundle> {

		@Override
		public Bundle addingBundle(Bundle bundle, BundleEvent bundleEvent) {
			if (UpgradeProcessUtil.isUpgradeClient()) {
				return null;
			}

			Dictionary<String, String> headers = bundle.getHeaders(
				StringPool.BLANK);

			if (headers.get("Liferay-Client-Extension-Batch") == null) {
				return null;
			}

			Collection<BatchEngineUnit> batchEngineUnits =
				_batchEngineUnitReader.getBatchEngineUnits(bundle);

			if (batchEngineUnits.isEmpty()) {
				return null;
			}

			List<BatchEngineUnit> multiCompanyBatchEngineUnits =
				new ArrayList<>();
			List<BatchEngineUnit> singleCompanyBatchEngineUnits =
				new ArrayList<>();

			for (BatchEngineUnit batchEngineUnit : batchEngineUnits) {
				try {
					BatchEngineUnitMetaInfo batchEngineUnitMetaInfo =
						batchEngineUnit.getBatchEngineUnitMetaInfo();

					if (batchEngineUnitMetaInfo.isMultiCompany()) {
						multiCompanyBatchEngineUnits.add(batchEngineUnit);
					}
					else {
						singleCompanyBatchEngineUnits.add(batchEngineUnit);
					}
				}
				catch (Exception exception) {
					throw new RuntimeException(exception);
				}
			}

			try {
				_batchEngineUnitProcessor.processBatchEngineUnits(
					singleCompanyBatchEngineUnits);
			}
			catch (Exception exception) {
				_log.error(
					"Unable to process batch engine units of bundle " +
						bundle.getSymbolicName(),
					exception);
			}

			if (multiCompanyBatchEngineUnits.isEmpty()) {
				return null;
			}

			_multiCompanyBatchEngineUnitProcessor.registerBatchEngineUnits(
				bundle, multiCompanyBatchEngineUnits);

			return bundle;
		}

		@Override
		public void modifiedBundle(
			Bundle bundle, BundleEvent bundleEvent, Bundle unusedBundle) {
		}

		@Override
		public void removedBundle(
			Bundle bundle, BundleEvent bundleEvent, Bundle unusedBundle) {

			_multiCompanyBatchEngineUnitProcessor.unregister(bundle);
		}

	}

}