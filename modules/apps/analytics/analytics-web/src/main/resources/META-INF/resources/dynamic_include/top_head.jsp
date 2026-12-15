<%--
/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */
--%>

<%@ include file="/init.jsp" %>

<meta content="<%= (String)request.getAttribute(AnalyticsWebKeys.ANALYTICS_CLIENT_READABLE_CONTENT) %>" name="data-analytics-readable-content" />

<aui:script senna="temporary" type="text/javascript">
	var runMiddlewares = function () {
		<liferay-util:dynamic-include key="/dynamic_include/top_head.jsp#analytics" />
	};

	var analyticsClientChannelId =
		'<%= HtmlUtil.escapeJS((String)request.getAttribute(AnalyticsWebKeys.ANALYTICS_CLIENT_CHANNEL_ID)) %>';
	var analyticsClientGroupIds =
		<%= (String)request.getAttribute(AnalyticsWebKeys.ANALYTICS_CLIENT_GROUP_IDS) %>;
	var analyticsCookiesConsentMode =
		<%= (boolean)request.getAttribute(AnalyticsWebKeys.ANALYTICS_COOKIES_EXPLICIT_CONSENT_MODE) %>;
	var analyticsExternalReferenceCode =
		'<%= HtmlUtil.escapeJS((String)request.getAttribute(AnalyticsWebKeys.ANALYTICS_EXTERNAL_REFERENCE_CODE)) %>';

	// Snapshot the page title in the same script block that publishes
	// themeDisplay, so both are refreshed at the same point of a SPA
	// transition. Reading document.title when the event is created instead
	// pairs the incoming page's title with the outgoing page's canonical URL,
	// because SPA updates the title before it re-evaluates this block.

	var analyticsPageTitle = document.title;
</aui:script>

<aui:script id="liferayAnalyticsScript" senna="permanent" type="text/javascript">
	var analyticsConfig =
		<%= (String)request.getAttribute(AnalyticsWebKeys.ANALYTICS_CLIENT_CONFIG) %>;

	var analyticsCookieManagers = [
		{
			checkConsent: () => {
				var OptanonActiveGroups = window.OptanonActiveGroups;

				return (
					!!OptanonActiveGroups && OptanonActiveGroups.includes('C0002')
				);
			},
			enabled: () => {
				if (!window.OneTrustStub && !window.OneTrust) {
					return Promise.resolve(false);
				}

				return new Promise((resolve) => {
					var startTime = Date.now();

					var checkObject = () => {
						if (window.OneTrust) {
							resolve(true);
						}
						else if (Date.now() - startTime >= 5000) {
							resolve(false);
						}
						else {
							setTimeout(checkObject, 100);
						}
					};

					checkObject();
				});
			},
			name: 'cookie.onetrust',
			onConsentChange: (callbackFn) => {
				window.OneTrust.OnConsentChanged(callbackFn);
			},
		},
		{
			checkConsent: () => {
				var performanceCookieEnabled = Liferay.Util.Cookie.get(
					Liferay.Util.Cookie.TYPES.PERFORMANCE
				);

				if (performanceCookieEnabled === 'false') {
					return false;
				}

				if (
					!analyticsCookiesConsentMode &&
					typeof performanceCookieEnabled === 'undefined'
				) {
					return true;
				}

				return performanceCookieEnabled === 'true';
			},
			enabled: () => {
				return Promise.resolve(true);
			},
			name: 'cookie.liferay',
			onConsentChange: (callbackFn) => {
				Liferay.on('cookieBannerSetCookie', callbackFn);
			},
		},
	];

	var analyticsCookieManager;
	var analyticsRunning = false;
	var analyticsSDKState = 'unloaded';
	var analyticsSPAPath;

	function <portlet:namespace />hasAnalyticsConsent() {
		return !analyticsCookieManager || analyticsCookieManager.checkConsent();
	}

	function <portlet:namespace />loadAnalyticsSDK(callbackFn) {
		var script = document.createElement('script');

		Object.assign(
			script,
			<%= (String)request.getAttribute(AnalyticsWebKeys.ANALYTICS_CLIENT_SCRIPT_ATTRIBUTES) %>,
			{
				async: true,
				onload: callbackFn,
			}
		);

		var firstScript = document.getElementsByTagName('script')[0];

		firstScript.parentNode.insertBefore(script, firstScript);
	}

	function <portlet:namespace />startAnalytics() {
		<portlet:namespace />stopAnalytics();

		if (
			analyticsSPAPath &&
			(themeDisplay.isControlPanel() ||
				analyticsClientGroupIds.indexOf(
					String(themeDisplay.getScopeGroupIdOrLiveGroupId())
				) < 0)
		) {
			return;
		}

		var dxpMiddleware = function (request) {
			request.context.canonicalUrl = themeDisplay.getCanonicalURL();
			request.context.channelId = analyticsClientChannelId;
			request.context.groupId = themeDisplay.getScopeGroupIdOrLiveGroupId();
			request.context.layoutExternalReferenceCode =
				analyticsExternalReferenceCode;
			request.context.title = analyticsPageTitle;

			return request;
		};

		Analytics.create(analyticsConfig, [dxpMiddleware]);

		if (themeDisplay.isSignedIn()) {
			Analytics.setIdentity({
				email: themeDisplay.getUserEmailAddress(),
				name: themeDisplay.getUserName(),
			});
		}

		runMiddlewares();

		var properties = {
			externalReferenceCode: analyticsExternalReferenceCode,
		};

		if (analyticsSPAPath) {
			properties.page = analyticsSPAPath;
		}

		Analytics.send('pageViewed', 'Page', properties);

		analyticsRunning = true;
	}

	function <portlet:namespace />stopAnalytics() {
		if (analyticsRunning) {
			Analytics.dispose();

			analyticsRunning = false;
		}
	}

	function <portlet:namespace />trackAnalytics() {
		if (analyticsSDKState === 'loaded') {
			<portlet:namespace />startAnalytics();
		}
		else if (analyticsSDKState === 'unloaded') {
			analyticsSDKState = 'loading';

			<portlet:namespace />loadAnalyticsSDK(() => {
				analyticsSDKState = 'loaded';

				if (<portlet:namespace />hasAnalyticsConsent()) {
					<portlet:namespace />startAnalytics();
				}
			});
		}
	}

	Promise.all(
		analyticsCookieManagers.map((cookieManager) => cookieManager.enabled())
	).then((enabledResults) => {
		analyticsCookieManager =
			analyticsCookieManagers[enabledResults.indexOf(true)];

		if (analyticsCookieManager) {
			analyticsCookieManager.onConsentChange(() => {
				if (!<portlet:namespace />hasAnalyticsConsent()) {
					<portlet:namespace />stopAnalytics();
				}
				else if (!analyticsRunning) {
					<portlet:namespace />trackAnalytics();
				}
			});
		}

		if (<portlet:namespace />hasAnalyticsConsent()) {
			<portlet:namespace />trackAnalytics();
		}

		<c:if test="<%= FrontendSPAUtil.isEnabled(company.getCompanyId()) %>">
			Liferay.on('endNavigate', (event) => {
				analyticsSPAPath = event.path;

				if (<portlet:namespace />hasAnalyticsConsent()) {
					<portlet:namespace />trackAnalytics();
				}
				else {
					<portlet:namespace />stopAnalytics();
				}
			});
		</c:if>
	});
</aui:script>

<liferay-util:dynamic-include key="com.liferay.analytics.web#/dynamic_include/top_head.jsp#post" />