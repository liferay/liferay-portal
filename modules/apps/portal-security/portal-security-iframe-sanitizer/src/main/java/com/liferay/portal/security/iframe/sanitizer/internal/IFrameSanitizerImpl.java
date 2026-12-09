/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.iframe.sanitizer.internal;

import com.liferay.osgi.util.configuration.ConfigurationTrackerMap;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.configuration.module.configuration.ScopedConfigurationTrackerMapFactory;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.sanitizer.Sanitizer;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.security.iframe.sanitizer.configuration.IFrameConfiguration;

import java.util.Collections;
import java.util.Dictionary;
import java.util.Map;
import java.util.Set;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;

import org.osgi.framework.BundleContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;

/**
 * @author Roberto Díaz
 */
@Component(property = "sanitizer.order:Integer=10", service = Sanitizer.class)
public class IFrameSanitizerImpl implements Sanitizer {

	@Override
	public String sanitize(
		long companyId, long groupId, long userId, String className,
		long classPK, String contentType, String[] modes, String content,
		Map<String, Object> options) {

		CompanyIFrameConfiguration companyIFrameConfiguration =
			_configurationTrackerMap.getService(companyId);

		IFrameConfiguration iFrameConfiguration =
			companyIFrameConfiguration.getIFrameConfiguration();

		if (!iFrameConfiguration.enabled() || Validator.isNull(content) ||
			Validator.isNull(contentType) ||
			!contentType.equals(ContentTypes.TEXT_HTML) ||
			_isWhitelisted(
				companyIFrameConfiguration.getBlacklist(), className, classPK,
				companyIFrameConfiguration.getWhitelist())) {

			return content;
		}

		Document document = _getDocument(content);

		for (Element iFrameElement : document.getElementsByTag("iframe")) {
			if (iFrameConfiguration.removeIFrameTags()) {
				iFrameElement.remove();
			}
			else {
				iFrameElement.attr(
					"sandbox",
					StringUtil.merge(
						iFrameConfiguration.sandboxAttributeValues(),
						StringPool.SPACE));
			}
		}

		Element bodyElement = document.body();

		StringBundler sb = new StringBundler(bodyElement.childNodeSize());

		for (Node childNode : bodyElement.childNodes()) {
			sb.append(childNode.toString());
		}

		return sb.toString();
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_configurationTrackerMap =
			ScopedConfigurationTrackerMapFactory.openScopedSingleValueMap(
				bundleContext, IFrameConfiguration.class,
				(dictionary, emitter) -> {
					long companyId = GetterUtil.getLong(
						dictionary.get("companyId"));

					if (companyId != CompanyConstants.SYSTEM) {
						emitter.emit(companyId);
					}
				},
				this::_createCompanyIFrameConfiguration);
	}

	@Deactivate
	protected void deactivate() {
		_configurationTrackerMap.close();
	}

	private CompanyIFrameConfiguration _createCompanyIFrameConfiguration(
		Dictionary<String, ?> dictionary) {

		IFrameConfiguration iFrameConfiguration =
			ConfigurableUtil.createConfigurable(
				IFrameConfiguration.class, dictionary);

		Set<String> blacklist = SetUtil.fromArray(
			iFrameConfiguration.blacklist());
		Set<String> whitelist = SetUtil.fromArray(
			iFrameConfiguration.whitelist());

		long companyId = GetterUtil.getLong(dictionary.get("companyId"));

		if (companyId == CompanyConstants.SYSTEM) {
			return new CompanyIFrameConfiguration(
				blacklist, iFrameConfiguration, whitelist);
		}

		return new CompanyIFrameConfiguration(
			_getClassNames(blacklist), iFrameConfiguration,
			_getClassNames(whitelist));
	}

	private Set<String> _getClassNames(Set<String> classNames) {
		if (SetUtil.isEmpty(classNames)) {
			return Collections.emptySet();
		}

		for (String className : classNames) {
			className = className.trim();

			if (className.isEmpty()) {
				continue;
			}

			className = _stripTrailingStar(className);

			classNames.add(className);
		}

		return classNames;
	}

	private Document _getDocument(String content) {
		Document document = Jsoup.parseBodyFragment(content);

		document.outputSettings(
			new Document.OutputSettings() {
				{
					prettyPrint(false);
				}
			});

		return document;
	}

	private boolean _isWhitelisted(
		Set<String> blacklist, String className, long classPK,
		Set<String> whitelist) {

		String classNameAndClassPK = className + StringPool.POUND + classPK;

		for (String blacklistItem : blacklist) {
			if (blacklistItem.equals(StringPool.STAR) ||
				classNameAndClassPK.startsWith(blacklistItem)) {

				return false;
			}
		}

		for (String whitelistItem : whitelist) {
			if (whitelistItem.equals(StringPool.STAR) ||
				classNameAndClassPK.startsWith(whitelistItem)) {

				return true;
			}
		}

		return false;
	}

	private String _stripTrailingStar(String item) {
		if (item.equals(StringPool.STAR)) {
			return item;
		}

		char c = item.charAt(item.length() - 1);

		if (c == CharPool.STAR) {
			return item.substring(0, item.length() - 1);
		}

		return item;
	}

	private ConfigurationTrackerMap<Long, CompanyIFrameConfiguration>
		_configurationTrackerMap;

	private static class CompanyIFrameConfiguration {

		public CompanyIFrameConfiguration(
			Set<String> blacklist, IFrameConfiguration iFrameConfiguration,
			Set<String> whitelist) {

			_blacklist = blacklist;
			_iFrameConfiguration = iFrameConfiguration;
			_whitelist = whitelist;
		}

		public Set<String> getBlacklist() {
			return _blacklist;
		}

		public IFrameConfiguration getIFrameConfiguration() {
			return _iFrameConfiguration;
		}

		public Set<String> getWhitelist() {
			return _whitelist;
		}

		private final Set<String> _blacklist;
		private final IFrameConfiguration _iFrameConfiguration;
		private final Set<String> _whitelist;

	}

}