/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.fips.test.util;

import com.liferay.osgi.util.ServiceTrackerFactory;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.reflect.ReflectionUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.instance.lifecycle.PortalInstanceLifecycleListener;
import com.liferay.portal.kernel.dao.orm.ActionableDynamicQuery;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.module.util.BundleUtil;
import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.service.UserLocalServiceUtil;
import com.liferay.portal.kernel.test.util.BundleContextTestUtil;
import com.liferay.portal.kernel.test.util.FIPSModeTestUtil;
import com.liferay.portal.kernel.test.util.PropsValuesTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;

import java.lang.reflect.Constructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeoutException;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.service.component.runtime.ServiceComponentRuntime;
import org.osgi.service.component.runtime.dto.ComponentDescriptionDTO;
import org.osgi.util.promise.Promise;
import org.osgi.util.tracker.ServiceTracker;

/**
 * @author Jorge García Jiménez
 * @author Lucas Miranda
 */
public class FIPSTestUtil {

	public static PortalInstanceLifecycleListener
			createFIPSMigrationPortalInstanceLifecycleListener()
		throws Exception {

		Bundle bundle = BundleUtil.getBundle(
			BundleContextTestUtil.getBundleContext(FIPSTestUtil.class),
			"com.liferay.portal.security.fips.impl");

		Class<?> clazz = bundle.loadClass(
			_CLASS_NAME_FIPS_MIGRATION_PORTAL_INSTANCE_LIFECYCLE_LISTENER);

		Constructor<?> constructor = clazz.getConstructor();

		return (PortalInstanceLifecycleListener)constructor.newInstance();
	}

	public static SafeCloseable enableFIPSModeWithSafeCloseable()
		throws Exception {

		SafeCloseable safeCloseable = PropsValuesTestUtil.swapWithSafeCloseable(
			"FIPS_ENABLED", true);

		_setGatedComponentsEnabled(true);

		return () -> {
			try {
				_setGatedComponentsEnabled(false);
			}
			catch (Exception exception) {
				ReflectionUtil.throwException(exception);
			}
			finally {
				safeCloseable.close();
			}
		};
	}

	public static List<JSONObject> getAuditLogFieldsJSONObjects(
			long companyId, String eventType)
		throws Exception {

		return TransformUtil.transform(
			FIPSModeTestUtil.getAuditLogJSONObjects(),
			jsonObject -> {
				JSONObject fieldsJSONObject = jsonObject.getJSONObject(
					"fields");

				if ((fieldsJSONObject.getLong("company-id") != companyId) ||
					!Objects.equals(
						jsonObject.getString("event-type"), eventType)) {

					return null;
				}

				return fieldsJSONObject;
			});
	}

	public static void portalInstanceRegistered(Company company)
		throws Exception {

		String filterString = StringBundler.concat(
			"(&(component.name=com.liferay.portal.security.fips.internal.",
			"instance.lifecycle.FIPSPortalInstanceLifecycleListener)",
			"(objectClass=", PortalInstanceLifecycleListener.class.getName(),
			"))");

		ServiceTracker
			<PortalInstanceLifecycleListener, PortalInstanceLifecycleListener>
				serviceTracker = ServiceTrackerFactory.open(
					BundleContextTestUtil.getBundleContext(FIPSTestUtil.class),
					filterString);

		try {
			int timeout = 10000;

			PortalInstanceLifecycleListener portalInstanceLifecycleListener =
				serviceTracker.waitForService(timeout);

			if (portalInstanceLifecycleListener == null) {
				throw new TimeoutException(
					StringBundler.concat(
						"Timeout on waiting for ", filterString, " after ",
						timeout, "ms"));
			}

			portalInstanceLifecycleListener.portalInstanceRegistered(company);
		}
		finally {
			serviceTracker.close();
		}
	}

	public static SafeCloseable swapPasswordsWithSafeCloseable(long companyId)
		throws Exception {

		List<User> users = new ArrayList<>();

		ActionableDynamicQuery actionableDynamicQuery =
			UserLocalServiceUtil.getActionableDynamicQuery();

		actionableDynamicQuery.setCompanyId(companyId);
		actionableDynamicQuery.setPerformActionMethod(
			(User user) -> {
				if (user.isGuestUser()) {
					return;
				}

				users.add((User)user.clone());

				user.setPassword("{}");
				user.setPasswordEncrypted(true);

				UserLocalServiceUtil.updateUser(user);
			});

		actionableDynamicQuery.performActions();

		return () -> {
			for (User user : users) {
				User currentUser = UserLocalServiceUtil.fetchUser(
					user.getUserId());

				currentUser.setPassword(user.getPassword());
				currentUser.setPasswordEncrypted(user.isPasswordEncrypted());

				UserLocalServiceUtil.updateUser(currentUser);
			}
		};
	}

	private static void _setGatedComponentsEnabled(boolean enabled)
		throws Exception {

		SystemBundleUtil.callService(
			ServiceComponentRuntime.class,
			serviceComponentRuntime -> {
				_setGatedComponentsEnabled(enabled, serviceComponentRuntime);

				return null;
			});
	}

	private static void _setGatedComponentsEnabled(
			boolean enabled, ServiceComponentRuntime serviceComponentRuntime)
		throws Exception {

		BundleContext bundleContext = BundleContextTestUtil.getBundleContext(
			FIPSTestUtil.class);

		for (Bundle bundle : bundleContext.getBundles()) {
			if (!ArrayUtil.contains(
					_BUNDLE_SYMBOLIC_NAMES, bundle.getSymbolicName())) {

				continue;
			}

			for (ComponentDescriptionDTO componentDescriptionDTO :
					serviceComponentRuntime.getComponentDescriptionDTOs(
						bundle)) {

				if (componentDescriptionDTO.defaultEnabled ||
					Objects.equals(
						componentDescriptionDTO.name,
						_CLASS_NAME_FIPS_MIGRATION_PORTAL_INSTANCE_LIFECYCLE_LISTENER)) {

					continue;
				}

				Promise<Void> promise = null;

				if (enabled) {
					promise = serviceComponentRuntime.enableComponent(
						componentDescriptionDTO);
				}
				else {
					promise = serviceComponentRuntime.disableComponent(
						componentDescriptionDTO);
				}

				promise.getValue();
			}
		}
	}

	private static final String[] _BUNDLE_SYMBOLIC_NAMES = {
		"com.liferay.portal.security.fips.impl",
		"com.liferay.portal.security.fips.web"
	};

	private static final String
		_CLASS_NAME_FIPS_MIGRATION_PORTAL_INSTANCE_LIFECYCLE_LISTENER =
			"com.liferay.portal.security.fips.internal.instance.lifecycle." +
				"FIPSMigrationPortalInstanceLifecycleListener";

}