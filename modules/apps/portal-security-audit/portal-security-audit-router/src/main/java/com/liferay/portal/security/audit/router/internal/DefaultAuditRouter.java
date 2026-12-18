/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.audit.router.internal;

import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMapFactory;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.kernel.audit.AuditException;
import com.liferay.portal.kernel.audit.AuditMessage;
import com.liferay.portal.kernel.audit.AuditRouter;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserGroupGroupRole;
import com.liferay.portal.kernel.model.UserGroupRole;
import com.liferay.portal.kernel.security.permission.UserBag;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserGroupGroupRoleLocalService;
import com.liferay.portal.kernel.service.UserGroupRoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.security.audit.AuditMessageProcessor;
import com.liferay.portal.security.audit.configuration.AuditConfiguration;
import com.liferay.portal.security.audit.constants.AuditEventConstants;
import com.liferay.portal.security.audit.event.generators.constants.EventTypes;
import com.liferay.portal.security.audit.router.internal.constants.AuditConstants;
import com.liferay.portal.security.permission.UserBagFactoryUtil;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.osgi.framework.BundleContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Michael C. Han
 * @author Brian Wing Shun Chan
 * @author Brian Greenwald
 * @author Prathima Shreenath
 */
@Component(
	configurationPid = "com.liferay.portal.security.audit.configuration.AuditConfiguration",
	service = AuditRouter.class
)
public class DefaultAuditRouter implements AuditRouter {

	@Override
	public boolean isDeployed() {
		Set<String> keys = _serviceTrackerMap.keySet();

		return !keys.isEmpty();
	}

	@Override
	public void route(AuditMessage auditMessage) throws AuditException {
		if (!_auditEnabled &&
			!Objects.equals(
				auditMessage.getEventType(), EventTypes.AUDIT_CONFIG_CHANGE)) {

			if (_log.isDebugEnabled()) {
				_log.debug(
					"Audit disabled, not processing message: " + auditMessage);
			}

			return;
		}

		_populateAuditMessage(auditMessage);

		List<AuditMessageProcessor> globalAuditMessageProcessors =
			_serviceTrackerMap.getService(StringPool.STAR);

		if (globalAuditMessageProcessors != null) {
			for (AuditMessageProcessor globalAuditMessageProcessor :
					globalAuditMessageProcessors) {

				globalAuditMessageProcessor.process(auditMessage);
			}
		}

		List<AuditMessageProcessor> auditMessageProcessors =
			_serviceTrackerMap.getService(auditMessage.getEventType());

		if (auditMessageProcessors != null) {
			for (AuditMessageProcessor auditMessageProcessor :
					auditMessageProcessors) {

				auditMessageProcessor.process(auditMessage);
			}
		}
	}

	@Activate
	protected void activate(
		BundleContext bundleContext, Map<String, Object> properties) {

		modified(properties);

		_serviceTrackerMap = ServiceTrackerMapFactory.openMultiValueMap(
			bundleContext, AuditMessageProcessor.class,
			AuditConstants.EVENT_TYPES);
	}

	@Deactivate
	protected void deactivate() {
		_serviceTrackerMap.close();
	}

	@Modified
	protected void modified(Map<String, Object> properties) {
		AuditConfiguration auditConfiguration =
			ConfigurableUtil.createConfigurable(
				AuditConfiguration.class, properties);

		_auditEnabled = auditConfiguration.enabled();
	}

	private String _getRoleNamesJSON(User user) throws PortalException {
		UserBag userBag = UserBagFactoryUtil.create(user);

		Set<Long> roleIds = SetUtil.fromArray(userBag.getRoleIds());

		for (UserGroupRole userGroupRole :
				_userGroupRoleLocalService.getUserGroupRoles(
					user.getUserId())) {

			if (!userGroupRole.hasOrganizationRole() &&
				!userGroupRole.hasSiteRole()) {

				continue;
			}

			roleIds.add(userGroupRole.getRoleId());
		}

		for (long userGroupId : userBag.getUserUserGroupsIds()) {
			for (UserGroupGroupRole userGroupGroupRole :
					_userGroupGroupRoleLocalService.getUserGroupGroupRoles(
						userGroupId)) {

				roleIds.add(userGroupGroupRole.getRoleId());
			}
		}

		Set<String> roleNames = new TreeSet<>(
			TransformUtil.transform(
				roleIds,
				roleId -> {
					Role role = _roleLocalService.getRole(roleId);

					return role.getName();
				}));

		return String.valueOf(JSONUtil.putAll(roleNames.toArray()));
	}

	private String _normalize(String name, String value) {
		if (Validator.isNull(value)) {
			return "unknown";
		}

		Matcher matcher = _invalidCharsPattern.matcher(value);

		if (!matcher.find()) {
			return StringUtil.toLowerCase(value);
		}

		String normalizedValue = StringUtil.toLowerCase(
			matcher.replaceAll(StringPool.UNDERLINE));

		if (_log.isWarnEnabled()) {
			_log.warn(
				StringBundler.concat(
					name, StringPool.SPACE, value, " was normalized to ",
					normalizedValue));
		}

		return normalizedValue;
	}

	private void _populateAuditMessage(AuditMessage auditMessage)
		throws AuditException {

		if (Validator.isNull(auditMessage.getContextName())) {
			auditMessage.setContextName(
				AuditEventConstants.CONTEXT_NAME_INSTANCE);
		}

		if (Validator.isNull(auditMessage.getRoles()) &&
			(auditMessage.getUserId() > 0)) {

			try {
				User user = _userLocalService.fetchUser(
					auditMessage.getUserId());

				if (user != null) {
					auditMessage.setRoles(_getRoleNamesJSON(user));
				}
			}
			catch (Exception exception) {
				if (_log.isWarnEnabled()) {
					_log.warn(
						"Unable to get the roles of user " +
							auditMessage.getUserId(),
						exception);
				}
			}
		}

		String action = auditMessage.getAction();
		String resourceAction = auditMessage.getResourceAction();
		String resourceType = auditMessage.getResourceType();

		if (Validator.isNull(resourceAction)) {
			if (Validator.isNull(action)) {
				action = _normalize("Action", auditMessage.getEventType());
			}

			if (Validator.isNull(resourceType)) {
				String className = GetterUtil.getString(
					auditMessage.getClassName());

				resourceType = _normalize(
					"Resource type",
					className.substring(
						className.lastIndexOf(CharPool.PERIOD) + 1));
			}

			resourceAction = StringBundler.concat(
				_normalize("Context name", auditMessage.getContextName()),
				StringPool.PERIOD, resourceType, StringPool.PERIOD, action);
		}

		_validateResourceAction(action, resourceAction, resourceType);

		auditMessage.setResourceAction(resourceAction);

		String[] parts = StringUtil.split(resourceAction, CharPool.PERIOD);

		auditMessage.setAction(parts[2]);
		auditMessage.setResourceType(parts[1]);
	}

	private void _validateResourceAction(
			String action, String resourceAction, String resourceType)
		throws AuditException {

		Matcher matcher = _resourceActionPattern.matcher(resourceAction);

		if (!matcher.matches()) {
			throw new AuditException(
				StringBundler.concat(
					"Resource action ", resourceAction,
					" does not match format ",
					"\"<contextName>.<resourceType>.<action>\""));
		}

		String[] parts = StringUtil.split(resourceAction, CharPool.PERIOD);

		if (Validator.isNotNull(action) && !action.equals(parts[2])) {
			throw new AuditException(
				StringBundler.concat(
					"Action ", action, " does not match resource action ",
					resourceAction));
		}

		if (Validator.isNotNull(resourceType) &&
			!resourceType.equals(parts[1])) {

			throw new AuditException(
				StringBundler.concat(
					"Resource type ", resourceType,
					" does not match resource action ", resourceAction));
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		DefaultAuditRouter.class);

	private static final Pattern _invalidCharsPattern = Pattern.compile("\\W");
	private static final Pattern _resourceActionPattern = Pattern.compile(
		"[a-z0-9_]+\\.[a-z0-9_]+\\.[a-z0-9_]+");

	private volatile boolean _auditEnabled;

	@Reference
	private RoleLocalService _roleLocalService;

	private ServiceTrackerMap<String, List<AuditMessageProcessor>>
		_serviceTrackerMap;

	@Reference
	private UserGroupGroupRoleLocalService _userGroupGroupRoleLocalService;

	@Reference
	private UserGroupRoleLocalService _userGroupRoleLocalService;

	@Reference
	private UserLocalService _userLocalService;

}