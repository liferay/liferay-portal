/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.audit.router.internal;

import com.liferay.osgi.service.tracker.collections.ActivationScope;
import com.liferay.osgi.util.configuration.ConfigurationTrackerMap;
import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.configuration.module.configuration.ScopedConfigurationTrackerMapFactory;
import com.liferay.portal.kernel.audit.AuditMessage;
import com.liferay.portal.kernel.change.tracking.CTTransactionException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.util.BatchProcessor;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.security.audit.AuditEventManager;
import com.liferay.portal.security.audit.AuditMessageProcessor;
import com.liferay.portal.security.audit.router.configuration.PersistentAuditMessageProcessorCompanyConfiguration;
import com.liferay.portal.security.audit.router.configuration.PersistentAuditMessageProcessorConfiguration;

import java.util.Collections;
import java.util.Dictionary;
import java.util.Map;

import org.osgi.framework.BundleContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Mika Koivisto
 * @author Brian Wing Shun Chan
 */
@Component(
	configurationPid = "com.liferay.portal.security.audit.router.configuration.PersistentAuditMessageProcessorConfiguration",
	property = "eventTypes=*", service = AuditMessageProcessor.class
)
public class PersistentAuditMessageProcessor implements AuditMessageProcessor {

	@Override
	public void process(AuditMessage auditMessage) {
		try {
			doProcess(auditMessage);
		}
		catch (CTTransactionException ctTransactionException) {
			throw ctTransactionException;
		}
		catch (Exception exception) {
			_log.fatal(
				"Unable to process audit message " + auditMessage, exception);
		}
	}

	@Activate
	protected void activate(
		BundleContext bundleContext, Map<String, Object> properties) {

		PersistentAuditMessageProcessorConfiguration
			persistentAuditMessageProcessorConfiguration =
				ConfigurableUtil.createConfigurable(
					PersistentAuditMessageProcessorConfiguration.class,
					properties);

		if (!persistentAuditMessageProcessorConfiguration.enabled()) {
			return;
		}

		_batchProcessor = _activationScope.add(
			new BatchProcessor<>(
				persistentAuditMessageProcessorConfiguration.flushInterval(),
				persistentAuditMessageProcessorConfiguration.bufferSize(),
				_auditEventManager::addAuditEvents,
				PersistentAuditMessageProcessor.class.getName()),
			BatchProcessor::close);

		PersistentAuditMessageProcessorCompanyConfiguration
			persistentAuditMessageProcessorCompanyConfiguration =
				ConfigurableUtil.createConfigurable(
					PersistentAuditMessageProcessorCompanyConfiguration.class,
					Collections.emptyMap());

		_defaultCompanyEnabled =
			persistentAuditMessageProcessorCompanyConfiguration.enabled();

		_configurationTrackerMap = _activationScope.add(
			ScopedConfigurationTrackerMapFactory.openScopedSingleValueMap(
				bundleContext,
				PersistentAuditMessageProcessorCompanyConfiguration.class,
				(dictionary, emitter) -> {
					long companyId = GetterUtil.getLong(
						dictionary.get("companyId"));

					if (companyId != CompanyConstants.SYSTEM) {
						emitter.emit(companyId);
					}
				},
				this::_isEnabled));
	}

	@Deactivate
	protected void deactivate() {
		_activationScope.close();
	}

	protected void doProcess(AuditMessage auditMessage) throws Exception {
		if ((_batchProcessor == null) ||
			!_isCompanyEnabled(auditMessage.getCompanyId())) {

			return;
		}

		_batchProcessor.add(auditMessage);
	}

	private boolean _isCompanyEnabled(long companyId) {
		if ((companyId == CompanyConstants.SYSTEM) ||
			GetterUtil.getBoolean(
				_configurationTrackerMap.getService(companyId),
				_defaultCompanyEnabled)) {

			return true;
		}

		return !FeatureFlagManagerUtil.isEnabled(companyId, "LPD-114718");
	}

	private boolean _isEnabled(Dictionary<String, ?> dictionary) {
		PersistentAuditMessageProcessorCompanyConfiguration
			persistentAuditMessageProcessorCompanyConfiguration =
				ConfigurableUtil.createConfigurable(
					PersistentAuditMessageProcessorCompanyConfiguration.class,
					dictionary);

		return persistentAuditMessageProcessorCompanyConfiguration.enabled();
	}

	private static final Log _log = LogFactoryUtil.getLog(
		PersistentAuditMessageProcessor.class);

	private final ActivationScope _activationScope = new ActivationScope();

	@Reference
	private AuditEventManager _auditEventManager;

	private BatchProcessor<AuditMessage> _batchProcessor;
	private ConfigurationTrackerMap<Long, Boolean> _configurationTrackerMap;
	private boolean _defaultCompanyEnabled;

}