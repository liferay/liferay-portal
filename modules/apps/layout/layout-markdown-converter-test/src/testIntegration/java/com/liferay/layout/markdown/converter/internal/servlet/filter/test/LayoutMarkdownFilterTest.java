/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.markdown.converter.internal.servlet.filter.test;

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
		_testDoFilter(
			StringPool.BLANK, StringPool.SLASH + RandomTestUtil.randomString());
		_testDoFilter(
			StringPool.SLASH + RandomTestUtil.randomString(), StringPool.BLANK);
		_testDoFilterWithCTCollection();
		_testDoFilterWithDisabledMarkdown();
		_testDoFilterWithInvalidPathPrefix();
		_testDoFilterWithLocalizedFriendlyURL();
		_testDoFilterWithRepublishedLayout();
		_testDoFilterWithSystemLayout();
		_testDoFilterWithoutGuestViewPermission();
		_testDoFilterWithoutMarkdownSuffix();
	}

	@FeatureFlag(enable = false, value = "LPD-100037")
	@Test
	@TestInfo("LPD-118941")
	public void testDoFilterWithDisabledFeatureFlag() throws Exception {
		Assert.assertEquals(
			_UNFILTERED_CONTENT,
			_getContent(
				"<h1>" + RandomTestUtil.randomString() + "</h1>", true,
				StringPool.BLANK));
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

	private String _getContent(MockHttpServletRequest mockHttpServletRequest)
		throws Exception {

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_filter.doFilter(
			mockHttpServletRequest, mockHttpServletResponse,
			(servletRequest, servletResponse) -> {
				PrintWriter printWriter = servletResponse.getWriter();

				printWriter.write(_UNFILTERED_CONTENT);
			});

		return mockHttpServletResponse.getContentAsString();
	}

	private String _getContent(String requestURI) throws Exception {
		return _getContent(new MockHttpServletRequest("GET", requestURI));
	}

	private String _getContent(
			String html, boolean markdownEnabled, String prefix)
		throws Exception {

		return _getContent(
			_getRequestURI(_addLayout(html, markdownEnabled), prefix));
	}

	private MockHttpServletRequest _getMockHttpServletRequest(
		Locale locale, String requestURI) {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest("GET", requestURI);

		mockHttpServletRequest.setAttribute(
			WebKeys.I18N_LANGUAGE_ID, LocaleUtil.toLanguageId(locale));

		return mockHttpServletRequest;
	}

	private String _getRequestURI(Layout layout) {
		return _getRequestURI(layout, StringPool.BLANK);
	}

	private String _getRequestURI(Layout layout, String prefix) {
		return StringBundler.concat(
			prefix, "/web", _group.getFriendlyURL(), layout.getFriendlyURL(),
			".md");
	}

	private void _testDoFilter() throws Exception {
		String heading = RandomTestUtil.randomString();
		String paragraph = RandomTestUtil.randomString();

		Layout layout = _addLayout(
			StringBundler.concat(
				"<h1>", heading, "</h1><p>", paragraph, "</p>"),
			true);

		String content = _getContent(_getRequestURI(layout));

		Assert.assertTrue(content.contains("# " + heading));
		Assert.assertFalse(content.contains("<h1>"));
		Assert.assertFalse(content.contains("<html"));
		Assert.assertTrue(content.contains(paragraph));
	}

	private void _testDoFilter(String pathContext, String pathProxy)
		throws Exception {

		String heading = RandomTestUtil.randomString();

		Layout layout = _addLayout("<h1>" + heading + "</h1>", true);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest(
				"GET", pathContext + _getRequestURI(layout));

		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					_filter, "_portal",
					new PortalImpl() {

						@Override
						public String getPathFriendlyURLPublic() {
							return pathProxy + pathContext +
								super.getPathFriendlyURLPublic();
						}

						@Override
						public String getPathProxy() {
							return pathProxy;
						}

					})) {

			String content = _getContent(mockHttpServletRequest);

			Assert.assertTrue(content.contains("# " + heading));
		}
	}

	private void _testDoFilterWithCTCollection() throws Exception {
		String text = RandomTestUtil.randomString();

		Layout layout = _addLayout("<p>" + text + "</p>", true);

		CTCollection ctCollection = _ctCollectionLocalService.addCTCollection(
			null, TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
			0, RandomTestUtil.randomString(), null);

		String ctCollectionText = RandomTestUtil.randomString();
		String content = null;

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_addFragmentEntryLinkToLayout(
				StringPool.BLANK, "<p>" + ctCollectionText + "</p>", layout);

			content = _getContent(_getRequestURI(layout));
		}

		Assert.assertFalse(content.contains(ctCollectionText));
		Assert.assertTrue(content.contains(text));
	}

	private void _testDoFilterWithDisabledMarkdown() throws Exception {
		Assert.assertEquals(
			_UNFILTERED_CONTENT,
			_getContent(
				"<h1>" + RandomTestUtil.randomString() + "</h1>", false,
				StringPool.BLANK));
	}

	private void _testDoFilterWithInvalidPathPrefix() throws Exception {
		Assert.assertEquals(
			_UNFILTERED_CONTENT,
			_getContent(
				"<h1>" + RandomTestUtil.randomString() + "</h1>", true,
				StringPool.SLASH + RandomTestUtil.randomString()));
	}

	private void _testDoFilterWithLocalizedFriendlyURL() throws Exception {
		GroupTestUtil.updateDisplaySettings(
			_group.getGroupId(), Arrays.asList(LocaleUtil.SPAIN, LocaleUtil.US),
			LocaleUtil.US);

		String esHeading = RandomTestUtil.randomString();
		String usHeading = RandomTestUtil.randomString();

		Layout layout = _addLayout(
			JSONUtil.put(
				FragmentEntryProcessorConstants.
					KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
				JSONUtil.put(
					"element-text",
					JSONUtil.put(
						LocaleUtil.toLanguageId(LocaleUtil.SPAIN), esHeading
					).put(
						LocaleUtil.toLanguageId(LocaleUtil.US), usHeading
					))
			).toString(),
			StringBundler.concat(
				"<h1 data-lfr-editable-id=\"element-text\" ",
				"data-lfr-editable-type=\"text\">",
				RandomTestUtil.randomString(), "</h1>"),
			true);

		String friendlyURL = StringPool.SLASH + RandomTestUtil.randomString();

		_layoutFriendlyURLLocalService.updateLayoutFriendlyURL(
			TestPropsValues.getUserId(), TestPropsValues.getCompanyId(),
			_group.getGroupId(), layout.getPlid(), false, friendlyURL,
			LocaleUtil.toLanguageId(LocaleUtil.SPAIN), new ServiceContext());

		Layout updatedLayout = _layoutLocalService.getLayout(layout.getPlid());

		Assert.assertNotEquals(friendlyURL, updatedLayout.getFriendlyURL());

		String requestURI = StringBundler.concat(
			"/web", _group.getFriendlyURL(), friendlyURL, ".md");

		String content = _getContent(requestURI);

		Assert.assertFalse(content.contains(esHeading));
		Assert.assertTrue(content.contains("# " + usHeading));

		content = _getContent(
			_getMockHttpServletRequest(LocaleUtil.SPAIN, requestURI));

		Assert.assertTrue(content.contains("# " + esHeading));
		Assert.assertFalse(content.contains(usHeading));

		content = _getContent(
			_getMockHttpServletRequest(
				LocaleUtil.SPAIN, _getRequestURI(layout)));

		Assert.assertTrue(content.contains("# " + esHeading));
		Assert.assertFalse(content.contains(usHeading));
	}

	private void _testDoFilterWithRepublishedLayout() throws Exception {
		String heading = RandomTestUtil.randomString();

		Layout layout = _addLayout("<h1>" + heading + "</h1>", true);

		String text = RandomTestUtil.randomString();

		_addFragmentEntryLinkToLayout(
			StringPool.BLANK, "<p>" + text + "</p>", layout);

		String content = _getContent(_getRequestURI(layout));

		Assert.assertTrue(content.contains("# " + heading));
		Assert.assertTrue(content.contains(text));
	}

	private void _testDoFilterWithSystemLayout() throws Exception {
		Layout layout = _addLayout(
			"<h1>" + RandomTestUtil.randomString() + "</h1>", true);

		layout.setSystem(true);

		layout = _layoutLocalService.updateLayout(layout);

		Assert.assertEquals(
			_UNFILTERED_CONTENT, _getContent(_getRequestURI(layout)));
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
			_UNFILTERED_CONTENT, _getContent(_getRequestURI(layout)));
	}

	private void _testDoFilterWithoutMarkdownSuffix() throws Exception {
		Layout layout = _addLayout(
			"<h1>" + RandomTestUtil.randomString() + "</h1>", true);

		Assert.assertEquals(
			_UNFILTERED_CONTENT,
			_getContent(
				"/web" + _group.getFriendlyURL() + layout.getFriendlyURL()));
	}

	private static final String _UNFILTERED_CONTENT =
		RandomTestUtil.randomString();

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