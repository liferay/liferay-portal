/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.markdown.internal.servlet.filter.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.change.tracking.model.CTCollection;
import com.liferay.change.tracking.service.CTCollectionLocalService;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.entry.processor.constants.FragmentEntryProcessorConstants;
import com.liferay.layout.constants.LayoutTypeSettingsConstants;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.LayoutFriendlyURLLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.util.PortalImpl;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import jakarta.servlet.Filter;

import java.io.PrintWriter;

import java.util.Arrays;
import java.util.Locale;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Balázs Sáfrány-Kovalik
 */
@RunWith(Arquillian.class)
public class LayoutMarkdownFilterTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();
	}

	@FeatureFlag("LPD-100037")
	@Test
	@TestInfo("LPD-118941")
	public void testDoFilter() throws Exception {
		_testDoFilter();
		_testDoFilterWithCTCollection();
		_testDoFilterWithDisabledMarkdown();
		_testDoFilterWithInvalidPathPrefix();
		_testDoFilterWithLocalizedFriendlyURL();
		_testDoFilterWithPathContext();
		_testDoFilterWithPathProxy();
		_testDoFilterWithRepublishedLayout();
		_testDoFilterWithSystemLayout();
		_testDoFilterWithoutGuestViewPermission();
		_testDoFilterWithoutMarkdownSuffix();
	}

	@FeatureFlag(enable = false, value = "LPD-100037")
	@Test
	@TestInfo("LPD-118941")
	public void testDoFilterWithDisabledFeatureFlag() throws Exception {
		Layout layout = _addLayout(
			"<h1>" + RandomTestUtil.randomString() + "</h1>", true);

		Assert.assertEquals(
			_CHAIN_CONTENT, _getFilteredContent(_getRequestURI(layout)));
	}

	private void _addFragmentEntryLinkToLayout(
			String editableValues, String html, Layout layout)
		throws Exception {

		Layout draftLayout = layout.fetchDraftLayout();

		ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
			editableValues, StringPool.BLANK, StringPool.BLANK, null, null,
			html, StringPool.BLANK, draftLayout, null,
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				draftLayout.getPlid()),
			FragmentConstants.TYPE_COMPONENT);

		ContentLayoutTestUtil.publishLayout(draftLayout, layout);
	}

	private Layout _addLayout(String html, boolean markdownEnabled)
		throws Exception {

		return _addLayout(StringPool.BLANK, html, markdownEnabled);
	}

	private Layout _addLayout(
			String editableValues, String html, boolean markdownEnabled)
		throws Exception {

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		_addFragmentEntryLinkToLayout(editableValues, html, layout);

		layout = _layoutLocalService.getLayout(layout.getPlid());

		if (!markdownEnabled) {
			return layout;
		}

		UnicodeProperties unicodeProperties =
			layout.getTypeSettingsProperties();

		unicodeProperties.put(
			LayoutTypeSettingsConstants.KEY_MARKDOWN_ENABLED,
			Boolean.TRUE.toString());

		return _layoutLocalService.updateTypeSettings(
			layout, unicodeProperties.toString());
	}

	private String _getFilteredContent(
			MockHttpServletRequest mockHttpServletRequest)
		throws Exception {

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_filter.doFilter(
			mockHttpServletRequest, mockHttpServletResponse,
			(servletRequest, servletResponse) -> {
				PrintWriter printWriter = servletResponse.getWriter();

				printWriter.write(_CHAIN_CONTENT);
			});

		return mockHttpServletResponse.getContentAsString();
	}

	private String _getFilteredContent(String requestURI) throws Exception {
		return _getFilteredContent(
			new MockHttpServletRequest("GET", requestURI));
	}

	private MockHttpServletRequest _getI18nMockHttpServletRequest(
		String requestURI, Locale locale) {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest("GET", requestURI);

		mockHttpServletRequest.setAttribute(
			WebKeys.I18N_LANGUAGE_ID, LocaleUtil.toLanguageId(locale));

		return mockHttpServletRequest;
	}

	private String _getRequestURI(Layout layout) {
		return StringBundler.concat(
			"/web", _group.getFriendlyURL(), layout.getFriendlyURL(), ".md");
	}

	private void _testDoFilter() throws Exception {
		String heading = RandomTestUtil.randomString();
		String paragraph = RandomTestUtil.randomString();

		Layout layout = _addLayout(
			StringBundler.concat(
				"<h1>", heading, "</h1><p>", paragraph, "</p>"),
			true);

		String markdown = _getFilteredContent(_getRequestURI(layout));

		Assert.assertTrue(markdown.contains("# " + heading));
		Assert.assertFalse(markdown.contains("<h1>"));
		Assert.assertFalse(markdown.contains("<html"));
		Assert.assertTrue(markdown.contains(paragraph));
	}

	private void _testDoFilterWithCTCollection() throws Exception {
		String text = RandomTestUtil.randomString();

		Layout layout = _addLayout("<p>" + text + "</p>", true);

		CTCollection ctCollection = _ctCollectionLocalService.addCTCollection(
			null, TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
			0, RandomTestUtil.randomString(), null);

		String ctCollectionText = RandomTestUtil.randomString();
		String markdown = null;

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_addFragmentEntryLinkToLayout(
				StringPool.BLANK, "<p>" + ctCollectionText + "</p>", layout);

			markdown = _getFilteredContent(_getRequestURI(layout));
		}

		Assert.assertFalse(markdown.contains(ctCollectionText));
		Assert.assertTrue(markdown.contains(text));
	}

	private void _testDoFilterWithDisabledMarkdown() throws Exception {
		Layout layout = _addLayout(
			"<h1>" + RandomTestUtil.randomString() + "</h1>", false);

		Assert.assertEquals(
			_CHAIN_CONTENT, _getFilteredContent(_getRequestURI(layout)));
	}

	private void _testDoFilterWithInvalidPathPrefix() throws Exception {
		Layout layout = _addLayout(
			"<h1>" + RandomTestUtil.randomString() + "</h1>", true);

		Assert.assertEquals(
			_CHAIN_CONTENT,
			_getFilteredContent(
				StringPool.SLASH + RandomTestUtil.randomString() +
					_getRequestURI(layout)));
	}

	private void _testDoFilterWithLocalizedFriendlyURL() throws Exception {
		GroupTestUtil.updateDisplaySettings(
			_group.getGroupId(), Arrays.asList(LocaleUtil.SPAIN, LocaleUtil.US),
			LocaleUtil.US);

		String englishHeading = RandomTestUtil.randomString();
		String spanishHeading = RandomTestUtil.randomString();

		Layout layout = _addLayout(
			JSONUtil.put(
				FragmentEntryProcessorConstants.
					KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
				JSONUtil.put(
					"element-text",
					JSONUtil.put(
						LocaleUtil.toLanguageId(LocaleUtil.SPAIN),
						spanishHeading
					).put(
						LocaleUtil.toLanguageId(LocaleUtil.US), englishHeading
					))
			).toString(),
			StringBundler.concat(
				"<h1 data-lfr-editable-id=\"element-text\" ",
				"data-lfr-editable-type=\"text\">",
				RandomTestUtil.randomString(), "</h1>"),
			true);

		String spanishFriendlyURL =
			StringPool.SLASH + RandomTestUtil.randomString();

		_layoutFriendlyURLLocalService.updateLayoutFriendlyURL(
			TestPropsValues.getUserId(), TestPropsValues.getCompanyId(),
			_group.getGroupId(), layout.getPlid(), false, spanishFriendlyURL,
			LocaleUtil.toLanguageId(LocaleUtil.SPAIN), new ServiceContext());

		Layout updatedLayout = _layoutLocalService.getLayout(layout.getPlid());

		Assert.assertNotEquals(
			spanishFriendlyURL, updatedLayout.getFriendlyURL());

		String spanishRequestURI = StringBundler.concat(
			"/web", _group.getFriendlyURL(), spanishFriendlyURL, ".md");

		String markdown = _getFilteredContent(spanishRequestURI);

		Assert.assertTrue(markdown.contains("# " + englishHeading));
		Assert.assertFalse(markdown.contains(spanishHeading));

		markdown = _getFilteredContent(
			_getI18nMockHttpServletRequest(
				spanishRequestURI, LocaleUtil.SPAIN));

		Assert.assertTrue(markdown.contains("# " + spanishHeading));
		Assert.assertFalse(markdown.contains(englishHeading));

		markdown = _getFilteredContent(
			_getI18nMockHttpServletRequest(
				_getRequestURI(layout), LocaleUtil.SPAIN));

		Assert.assertTrue(markdown.contains("# " + spanishHeading));
		Assert.assertFalse(markdown.contains(englishHeading));
	}

	private void _testDoFilterWithPathContext() throws Exception {
		String heading = RandomTestUtil.randomString();

		Layout layout = _addLayout("<h1>" + heading + "</h1>", true);

		String pathContext = StringPool.SLASH + RandomTestUtil.randomString();

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest(
				"GET", pathContext + _getRequestURI(layout));

		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					_filter, "_portal",
					new PortalImpl() {

						@Override
						public String getPathFriendlyURLPublic() {
							return pathContext +
								super.getPathFriendlyURLPublic();
						}

					})) {

			String markdown = _getFilteredContent(mockHttpServletRequest);

			Assert.assertTrue(markdown.contains("# " + heading));
		}
	}

	private void _testDoFilterWithPathProxy() throws Exception {
		String heading = RandomTestUtil.randomString();

		Layout layout = _addLayout("<h1>" + heading + "</h1>", true);

		String pathProxy = StringPool.SLASH + RandomTestUtil.randomString();

		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					_filter, "_portal",
					new PortalImpl() {

						@Override
						public String getPathFriendlyURLPublic() {
							return pathProxy + super.getPathFriendlyURLPublic();
						}

						@Override
						public String getPathProxy() {
							return pathProxy;
						}

					})) {

			String markdown = _getFilteredContent(_getRequestURI(layout));

			Assert.assertTrue(markdown.contains("# " + heading));
		}
	}

	private void _testDoFilterWithRepublishedLayout() throws Exception {
		String heading = RandomTestUtil.randomString();

		Layout layout = _addLayout("<h1>" + heading + "</h1>", true);

		String text = RandomTestUtil.randomString();

		_addFragmentEntryLinkToLayout(
			StringPool.BLANK, "<p>" + text + "</p>", layout);

		String markdown = _getFilteredContent(_getRequestURI(layout));

		Assert.assertTrue(markdown.contains("# " + heading));
		Assert.assertTrue(markdown.contains(text));
	}

	private void _testDoFilterWithSystemLayout() throws Exception {
		Layout layout = _addLayout(
			"<h1>" + RandomTestUtil.randomString() + "</h1>", true);

		layout.setSystem(true);

		layout = _layoutLocalService.updateLayout(layout);

		Assert.assertEquals(
			_CHAIN_CONTENT, _getFilteredContent(_getRequestURI(layout)));
	}

	private void _testDoFilterWithoutGuestViewPermission() throws Exception {
		Layout layout = _addLayout(
			"<h1>" + RandomTestUtil.randomString() + "</h1>", true);

		Role role = _roleLocalService.getRole(
			layout.getCompanyId(), RoleConstants.GUEST);

		_resourcePermissionLocalService.removeResourcePermission(
			layout.getCompanyId(), Layout.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(layout.getPlid()), role.getRoleId(),
			ActionKeys.VIEW);

		Assert.assertEquals(
			_CHAIN_CONTENT, _getFilteredContent(_getRequestURI(layout)));
	}

	private void _testDoFilterWithoutMarkdownSuffix() throws Exception {
		Layout layout = _addLayout(
			"<h1>" + RandomTestUtil.randomString() + "</h1>", true);

		Assert.assertEquals(
			_CHAIN_CONTENT,
			_getFilteredContent(
				"/web" + _group.getFriendlyURL() + layout.getFriendlyURL()));
	}

	private static final String _CHAIN_CONTENT = "FILTER_CHAIN_WAS_INVOKED";

	@Inject
	private CTCollectionLocalService _ctCollectionLocalService;

	@Inject(filter = "servlet-filter-name=Layout Markdown Filter")
	private Filter _filter;

	private Group _group;

	@Inject
	private LayoutFriendlyURLLocalService _layoutFriendlyURLLocalService;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}