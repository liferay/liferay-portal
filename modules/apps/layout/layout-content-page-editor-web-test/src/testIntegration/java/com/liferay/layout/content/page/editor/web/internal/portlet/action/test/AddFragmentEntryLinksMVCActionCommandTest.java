/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.constants.FragmentEntryLinkConstants;
import com.liferay.fragment.entry.processor.constants.FragmentEntryProcessorConstants;
import com.liferay.fragment.model.FragmentCollection;
import com.liferay.fragment.model.FragmentComposition;
import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.renderer.DefaultFragmentRendererContext;
import com.liferay.fragment.renderer.FragmentRendererController;
import com.liferay.fragment.service.FragmentCollectionLocalService;
import com.liferay.fragment.service.FragmentCompositionLocalService;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.fragment.service.FragmentEntryLocalService;
import com.liferay.layout.manager.LayoutLockManager;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructure;
import com.liferay.layout.page.template.serializer.LayoutStructureItemJSONSerializer;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureLocalServiceUtil;
import com.liferay.layout.provider.LayoutStructureProvider;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.layout.util.structure.LayoutStructure;
import com.liferay.layout.util.structure.LayoutStructureItem;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.field.util.ObjectFieldUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.constants.FeatureFlagConstants;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.ScopeUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.props.test.util.PropsTemporarySwapper;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Lourdes Fernández Besada
 */
@RunWith(Arquillian.class)
public class AddFragmentEntryLinksMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	@TestInfo(
		{
			"LPD-46069", "LPD-61879", "LPD-65377", "LPD-98690", "LPD-117585",
			"LPD-120968"
		}
	)
	public void testDoTransactionalCommand() throws Exception {
		_group = GroupTestUtil.addGroup();

		_company = _companyLocalService.getCompany(_group.getCompanyId());

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		_layout = layout.fetchDraftLayout();

		ServiceContextThreadLocal.pushServiceContext(
			ServiceContextTestUtil.getServiceContext(
				_group, TestPropsValues.getUserId()));

		_testDoTransactionalCommand();
		_testDoTransactionalCommandWithDeletedFragmentComposition();
		_testDoTransactionalCommandWithFormStyledLayoutStructureItem();
		_testDoTransactionalCommandWithFragmentDropZoneLayoutStructureItem();
		_testDoTransactionalCommandWithInputFragmentEntryLink();
		_testDoTransactionalCommandWithNamespaceInEditableID();
		_testDoTransactionalCommandWithoutPermissions();

		ServiceContextThreadLocal.popServiceContext();
	}

	private FragmentComposition _addFragmentComposition(
			String editableValues, Set<String> fieldTypes,
			int fragmentEntryType, String html, int numberOfFragmentEntryLinks)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextThreadLocal.getServiceContext();

		FragmentEntry fragmentEntry = _addFragmentEntry(
			fieldTypes, fragmentEntryType, html, serviceContext);

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		long defaultSegmentsExperienceId =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				layout.getPlid());

		LayoutStructure layoutStructure = new LayoutStructure();

		LayoutStructureItem rootLayoutStructureItem =
			layoutStructure.addRootLayoutStructureItem();

		LayoutStructureItem containerStyledLayoutStructureItem =
			layoutStructure.addContainerStyledLayoutStructureItem(
				rootLayoutStructureItem.getItemId(), 0);

		for (int i = 0; i < numberOfFragmentEntryLinks; i++) {
			FragmentEntryLink fragmentEntryLink =
				_fragmentEntryLinkLocalService.addFragmentEntryLink(
					null, TestPropsValues.getUserId(), _group.getGroupId(),
					null, fragmentEntry.getExternalReferenceCode(),
					ScopeUtil.getItemScopeExternalReferenceCode(
						fragmentEntry.getGroupId(), _group.getGroupId()),
					defaultSegmentsExperienceId, layout.getPlid(),
					fragmentEntry.getCss(), fragmentEntry.getHtml(),
					fragmentEntry.getJs(), fragmentEntry.getConfiguration(),
					editableValues, StringPool.BLANK, 0, null,
					fragmentEntry.getType(), serviceContext);

			layoutStructure.addFragmentStyledLayoutStructureItem(
				fragmentEntryLink.getFragmentEntryLinkId(),
				containerStyledLayoutStructureItem.getItemId(), -1);
		}

		_layoutPageTemplateStructureLocalService.
			updateLayoutPageTemplateStructureData(
				TestPropsValues.getUserId(), _group.getGroupId(),
				layout.getPlid(), defaultSegmentsExperienceId,
				layoutStructure.toString());

		String layoutStructureItemJSON =
			_layoutStructureItemJSONSerializer.toJSONString(
				layout, containerStyledLayoutStructureItem.getItemId(), true,
				true, defaultSegmentsExperienceId);

		return _fragmentCompositionLocalService.addFragmentComposition(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			fragmentEntry.getFragmentCollectionId(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), layoutStructureItemJSON, 0,
			WorkflowConstants.STATUS_APPROVED, serviceContext);
	}

	private FragmentComposition _addFragmentComposition(
			String editableValues, String html, int numberOfFragmentEntryLinks)
		throws Exception {

		return _addFragmentComposition(
			editableValues, Collections.emptySet(),
			FragmentConstants.TYPE_COMPONENT, html, numberOfFragmentEntryLinks);
	}

	private FragmentComposition _addFragmentCompositionWithFragmentEntries(
			long... groupIds)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextThreadLocal.getServiceContext();

		FragmentCollection fragmentCollection =
			_fragmentCollectionLocalService.addFragmentCollection(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				StringUtil.randomString(), StringPool.BLANK, serviceContext);

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		LayoutStructure layoutStructure = new LayoutStructure();

		LayoutStructureItem rootLayoutStructureItem =
			layoutStructure.addRootLayoutStructureItem();

		LayoutStructureItem containerStyledLayoutStructureItem =
			layoutStructure.addContainerStyledLayoutStructureItem(
				rootLayoutStructureItem.getItemId(), 0);

		long segmentsExperienceId =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				layout.getPlid());

		List<LayoutStructureItem> layoutStructureItems =
			_addFragmentStyledLayoutStructureItems(
				layout, layoutStructure,
				containerStyledLayoutStructureItem.getItemId(),
				segmentsExperienceId,
				TransformUtil.transform(
					groupIds,
					groupId -> _addFragmentEntry(
						Collections.emptySet(),
						FragmentConstants.TYPE_COMPONENT,
						RandomTestUtil.randomString(),
						ServiceContextTestUtil.getServiceContext(
							groupId, TestPropsValues.getUserId())),
					FragmentEntry.class));

		Assert.assertEquals(
			layoutStructureItems.toString(), groupIds.length,
			layoutStructureItems.size());

		_layoutPageTemplateStructureLocalService.
			updateLayoutPageTemplateStructureData(
				TestPropsValues.getUserId(), _group.getGroupId(),
				layout.getPlid(), segmentsExperienceId,
				layoutStructure.toString());

		String layoutStructureItemJSON =
			_layoutStructureItemJSONSerializer.toJSONString(
				layout, containerStyledLayoutStructureItem.getItemId(), true,
				true, segmentsExperienceId);

		return _fragmentCompositionLocalService.addFragmentComposition(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			fragmentCollection.getFragmentCollectionId(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), layoutStructureItemJSON, 0,
			WorkflowConstants.STATUS_APPROVED, serviceContext);
	}

	private FragmentEntry _addFragmentEntry(
			Set<String> fieldTypes, int fragmentEntryType, String html,
			ServiceContext serviceContext)
		throws PortalException {

		FragmentCollection fragmentCollection =
			_fragmentCollectionLocalService.addFragmentCollection(
				null, TestPropsValues.getUserId(),
				serviceContext.getScopeGroupId(), StringUtil.randomString(),
				StringPool.BLANK, serviceContext);

		return _fragmentEntryLocalService.addFragmentEntry(
			null, TestPropsValues.getUserId(), serviceContext.getScopeGroupId(),
			fragmentCollection.getFragmentCollectionId(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			StringPool.BLANK, html, StringPool.BLANK, false, StringPool.BLANK,
			null, 0, false, false, fragmentEntryType,
			JSONUtil.toString(JSONUtil.put("fieldTypes", fieldTypes)),
			WorkflowConstants.STATUS_APPROVED, serviceContext);
	}

	private List<LayoutStructureItem> _addFragmentStyledLayoutStructureItems(
		Layout layout, LayoutStructure layoutStructure, String parentItemId,
		long segmentsExperienceId, FragmentEntry... fragmentEntries) {

		return TransformUtil.transform(
			ListUtil.fromArray(fragmentEntries),
			fragmentEntry -> {
				FragmentEntryLink fragmentEntryLink =
					_fragmentEntryLinkLocalService.addFragmentEntryLink(
						null, TestPropsValues.getUserId(), _group.getGroupId(),
						null, fragmentEntry.getExternalReferenceCode(),
						ScopeUtil.getItemScopeExternalReferenceCode(
							fragmentEntry.getGroupId(), _group.getGroupId()),
						segmentsExperienceId, layout.getPlid(),
						fragmentEntry.getCss(), fragmentEntry.getHtml(),
						fragmentEntry.getJs(), fragmentEntry.getConfiguration(),
						StringPool.BLANK, StringPool.BLANK, 0, null,
						fragmentEntry.getType(),
						ServiceContextThreadLocal.getServiceContext());

				return layoutStructure.addFragmentStyledLayoutStructureItem(
					fragmentEntryLink.getFragmentEntryLinkId(), parentItemId,
					-1);
			});
	}

	private void _assertFragmentEntryLinksContent(
		JSONObject fragmentEntryLinksJSONObject,
		MockLiferayPortletActionRequest mockLiferayPortletActionRequest,
		MockLiferayPortletActionResponse mockLiferayPortletActionResponse) {

		HttpServletRequest httpServletRequest = _portal.getHttpServletRequest(
			mockLiferayPortletActionRequest);
		HttpServletResponse httpServletResponse =
			_portal.getHttpServletResponse(mockLiferayPortletActionResponse);
		Locale locale = LocaleUtil.getMostRelevantLocale();

		for (String fragmentEntryLinkId :
				fragmentEntryLinksJSONObject.keySet()) {

			FragmentEntryLink fragmentEntryLink =
				_fragmentEntryLinkLocalService.fetchFragmentEntryLink(
					Long.valueOf(fragmentEntryLinkId));

			Assert.assertNotNull(fragmentEntryLink);

			DefaultFragmentRendererContext defaultFragmentRendererContext =
				new DefaultFragmentRendererContext(fragmentEntryLink);

			defaultFragmentRendererContext.setLocale(locale);
			defaultFragmentRendererContext.setMode(
				FragmentEntryLinkConstants.EDIT);

			JSONObject fragmentEntryLinkJSONObject =
				fragmentEntryLinksJSONObject.getJSONObject(fragmentEntryLinkId);

			Assert.assertEquals(
				_removeUniqueId(
					_fragmentRendererController.render(
						defaultFragmentRendererContext, httpServletRequest,
						httpServletResponse)),
				_removeUniqueId(
					fragmentEntryLinkJSONObject.getString("content")));
		}
	}

	private void _assertLayoutData(JSONObject jsonObject) {
		LayoutPageTemplateStructure layoutPageTemplateStructure =
			_layoutPageTemplateStructureLocalService.
				fetchLayoutPageTemplateStructure(
					_group.getGroupId(), _layout.getPlid());

		LayoutStructure updatedLayoutStructure = LayoutStructure.of(
			layoutPageTemplateStructure.getDefaultSegmentsExperienceData());

		JSONObject updatedLayoutDataJSONObject =
			updatedLayoutStructure.toJSONObject();

		JSONObject layoutDataJSONObject = jsonObject.getJSONObject(
			"layoutData");

		Assert.assertEquals(
			updatedLayoutDataJSONObject.toString(),
			layoutDataJSONObject.toString());
	}

	private void _assertLogEntries(
		List<String> expectedMessageSuffixes, List<LogEntry> logEntries) {

		for (int i = 0; i < logEntries.size(); i++) {
			LogEntry logEntry = logEntries.get(i);

			String message = logEntry.getMessage();

			Assert.assertTrue(
				message, message.endsWith(expectedMessageSuffixes.get(i)));
		}

		Assert.assertEquals(
			logEntries.toString(), expectedMessageSuffixes.size(),
			logEntries.size());
	}

	private MockLiferayPortletActionRequest _getMockLiferayPortletActionRequest(
			String fragmentEntryKey, String parentItemId, User user)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			ContentLayoutTestUtil.getMockLiferayPortletActionRequest(
				_company, _group, _layout);

		mockLiferayPortletActionRequest.addParameter(
			"fragmentEntryKey", fragmentEntryKey);

		mockLiferayPortletActionRequest.addParameter(
			"groupId", String.valueOf(_group.getGroupId()));

		long defaultSegmentsExperienceId =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				_layout.getPlid());

		mockLiferayPortletActionRequest.addParameter(
			"segmentsExperienceId",
			String.valueOf(defaultSegmentsExperienceId));

		if (Validator.isNull(parentItemId)) {
			LayoutPageTemplateStructure layoutPageTemplateStructure =
				LayoutPageTemplateStructureLocalServiceUtil.
					fetchLayoutPageTemplateStructure(
						_layout.getGroupId(), _layout.getPlid());

			LayoutStructure layoutStructure = LayoutStructure.of(
				layoutPageTemplateStructure.getData(
					defaultSegmentsExperienceId));

			parentItemId = layoutStructure.getMainItemId();
		}

		mockLiferayPortletActionRequest.addParameter(
			"parentItemId", parentItemId);

		ThemeDisplay themeDisplay =
			(ThemeDisplay)mockLiferayPortletActionRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		themeDisplay.setRealUser(user);
		themeDisplay.setUser(user);

		HttpServletRequest httpServletRequest = _portal.getHttpServletRequest(
			mockLiferayPortletActionRequest);

		themeDisplay.setRequest(httpServletRequest);

		httpServletRequest.setAttribute(WebKeys.THEME_DISPLAY, themeDisplay);

		return mockLiferayPortletActionRequest;
	}

	private String _removeUniqueId(String content) {
		Document document = Jsoup.parseBodyFragment(content);

		Element bodyElement = document.body();

		Element element = bodyElement.firstElementSibling();

		element.attr("id", StringPool.BLANK);

		return element.outerHtml();
	}

	private void _testDoTransactionalCommand() throws Exception {
		int numberOfFragmentEntryLinks = RandomTestUtil.randomInt(1, 3);

		_testDoTransactionalCommand(
			StringPool.BLANK, RandomTestUtil.randomString(),
			numberOfFragmentEntryLinks);

		DepotEntry depotEntry = _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			Collections.emptyMap(), DepotConstants.TYPE_DESIGN_LIBRARY,
			ServiceContextThreadLocal.getServiceContext());

		FragmentComposition fragmentComposition =
			_addFragmentCompositionWithFragmentEntries(
				depotEntry.getGroupId(), _group.getGroupId());

		try (PropsTemporarySwapper propsTemporarySwapper =
				new PropsTemporarySwapper(
					FeatureFlagConstants.getKey("LPD-57283"),
					Boolean.TRUE.toString())) {

			_testDoTransactionalCommand(
				Collections.singletonList(
					"was ignored because its design library is not connected " +
						"to this site."),
				fragmentComposition.getFragmentCompositionKey(),
				_group.getGroupId());

			_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
				depotEntry.getDepotEntryId(), _group.getGroupId());

			_testDoTransactionalCommand(
				Collections.emptyList(),
				fragmentComposition.getFragmentCompositionKey(),
				_group.getGroupId(), depotEntry.getGroupId());
		}

		try (PropsTemporarySwapper propsTemporarySwapper =
				new PropsTemporarySwapper(
					FeatureFlagConstants.getKey("LPD-57283"),
					Boolean.FALSE.toString())) {

			_testDoTransactionalCommand(
				Collections.singletonList(
					"was ignored because it does not exist."),
				fragmentComposition.getFragmentCompositionKey(),
				_group.getGroupId());
		}
	}

	private void _testDoTransactionalCommand(
			List<String> expectedMessageSuffixes, String fragmentCompositionKey,
			long... groupIds)
		throws Exception {

		JSONObject fragmentEntryLinksJSONObject = null;

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.layout.internal.importer.LayoutsImporterImpl",
				LoggerTestUtil.WARN)) {

			JSONObject jsonObject = ReflectionTestUtil.invoke(
				_mvcActionCommand, "doTransactionalCommand",
				new Class<?>[] {ActionRequest.class, ActionResponse.class},
				_getMockLiferayPortletActionRequest(
					fragmentCompositionKey, null, TestPropsValues.getUser()),
				new MockLiferayPortletActionResponse());

			fragmentEntryLinksJSONObject = jsonObject.getJSONObject(
				"fragmentEntryLinks");

			_assertLogEntries(
				expectedMessageSuffixes, logCapture.getLogEntries());
		}

		long[] actualGroupIds = TransformUtil.transformToLongArray(
			fragmentEntryLinksJSONObject.keySet(),
			fragmentEntryLinkId -> {
				FragmentEntryLink fragmentEntryLink =
					_fragmentEntryLinkLocalService.getFragmentEntryLink(
						Long.valueOf(fragmentEntryLinkId));

				FragmentEntry fragmentEntry =
					fragmentEntryLink.fetchFragmentEntry();

				return fragmentEntry.getGroupId();
			});

		Assert.assertTrue(
			Arrays.toString(actualGroupIds),
			ArrayUtil.containsAll(actualGroupIds, groupIds));
		Assert.assertEquals(
			Arrays.toString(actualGroupIds), groupIds.length,
			actualGroupIds.length);
	}

	private void _testDoTransactionalCommand(
			String fragmentCompositionKey, int numberOfFragmentEntryLinks,
			String parentItemId, User user)
		throws Exception {

		List<FragmentEntryLink> originalFragmentEntryLinks =
			_fragmentEntryLinkLocalService.getFragmentEntryLinksByPlid(
				_group.getGroupId(), _layout.getPlid());

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			_getMockLiferayPortletActionRequest(
				fragmentCompositionKey, parentItemId, user);
		MockLiferayPortletActionResponse mockLiferayPortletActionResponse =
			new MockLiferayPortletActionResponse();

		JSONObject jsonObject = ReflectionTestUtil.invoke(
			_mvcActionCommand, "doTransactionalCommand",
			new Class<?>[] {ActionRequest.class, ActionResponse.class},
			mockLiferayPortletActionRequest, mockLiferayPortletActionResponse);

		List<FragmentEntryLink> fragmentEntryLinks =
			_fragmentEntryLinkLocalService.getFragmentEntryLinksByPlid(
				_group.getGroupId(), _layout.getPlid());

		Assert.assertEquals(
			fragmentEntryLinks.toString(),
			originalFragmentEntryLinks.size() + numberOfFragmentEntryLinks,
			fragmentEntryLinks.size());

		JSONObject fragmentEntryLinksJSONObject = jsonObject.getJSONObject(
			"fragmentEntryLinks");

		Assert.assertEquals(
			fragmentEntryLinksJSONObject.toString(), numberOfFragmentEntryLinks,
			fragmentEntryLinksJSONObject.length());

		_assertFragmentEntryLinksContent(
			fragmentEntryLinksJSONObject, mockLiferayPortletActionRequest,
			mockLiferayPortletActionResponse);

		_assertLayoutData(jsonObject);
	}

	private void _testDoTransactionalCommand(
			String editableValues, String html, int numberOfFragmentEntryLinks)
		throws Exception {

		FragmentComposition fragmentComposition = _addFragmentComposition(
			editableValues, html, numberOfFragmentEntryLinks);

		User user = UserTestUtil.addCompanyAdminUser(_company);

		try {
			ServiceContextThreadLocal.pushServiceContext(
				ServiceContextTestUtil.getServiceContext(
					_group, user.getUserId()));

			UserTestUtil.setUser(user);

			_layoutLockManager.getLock(_layout, user.getUserId());

			_testDoTransactionalCommand(
				fragmentComposition.getFragmentCompositionKey(),
				numberOfFragmentEntryLinks, null, user);
		}
		finally {
			_layoutLockManager.unlock(_layout, user.getUserId());

			ServiceContextThreadLocal.popServiceContext();

			UserTestUtil.setUser(TestPropsValues.getUser());
		}
	}

	private void _testDoTransactionalCommandWithDeletedFragmentComposition()
		throws Exception {

		FragmentComposition fragmentComposition = _addFragmentComposition(
			StringPool.BLANK, RandomTestUtil.randomString(), 1);

		_fragmentCompositionLocalService.deleteFragmentComposition(
			fragmentComposition);

		_testDoTransactionalCommandWithException(
			fragmentComposition.getFragmentCompositionKey(),
			"the-fragment-can-no-longer-be-added-because-it-has-been-deleted");
	}

	private void _testDoTransactionalCommandWithException(
			String fragmentCompositionKey, String key)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			_getMockLiferayPortletActionRequest(
				fragmentCompositionKey, null, TestPropsValues.getUser());

		try {
			ReflectionTestUtil.invoke(
				_mvcActionCommand, "doTransactionalCommand",
				new Class<?>[] {ActionRequest.class, ActionResponse.class},
				mockLiferayPortletActionRequest,
				new MockLiferayPortletActionResponse());

			Assert.fail();
		}
		catch (Exception exception) {
			JSONObject jsonObject = ReflectionTestUtil.invoke(
				_mvcActionCommand, "processException",
				new Class<?>[] {ActionRequest.class, Exception.class},
				mockLiferayPortletActionRequest, exception);

			Assert.assertEquals(
				_language.get(_portal.getSiteDefaultLocale(_group), key),
				jsonObject.getString("error"));

			Assert.assertEquals(jsonObject.toString(), 1, jsonObject.length());
		}
	}

	private void _testDoTransactionalCommandWithFormStyledLayoutStructureItem()
		throws Exception {

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		LayoutStructure layoutStructure = new LayoutStructure();

		LayoutStructureItem rootLayoutStructureItem =
			layoutStructure.addRootLayoutStructureItem();

		LayoutStructureItem containerStyledLayoutStructureItem =
			layoutStructure.addContainerStyledLayoutStructureItem(
				rootLayoutStructureItem.getItemId(), 0);

		LayoutStructureItem formStyledLayoutStructureItem =
			layoutStructure.addFormStyledLayoutStructureItem(
				containerStyledLayoutStructureItem.getItemId(), 0);

		FragmentEntry fragmentEntry = _addFragmentEntry(
			SetUtil.fromArray("text"), FragmentConstants.TYPE_INPUT,
			"<div></div>", ServiceContextThreadLocal.getServiceContext());

		long segmentsExperienceId =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				layout.getPlid());

		_addFragmentStyledLayoutStructureItems(
			layout, layoutStructure,
			containerStyledLayoutStructureItem.getItemId(),
			segmentsExperienceId, fragmentEntry);
		_addFragmentStyledLayoutStructureItems(
			layout, layoutStructure, formStyledLayoutStructureItem.getItemId(),
			segmentsExperienceId, fragmentEntry);

		_layoutPageTemplateStructureLocalService.
			updateLayoutPageTemplateStructureData(
				TestPropsValues.getUserId(), _group.getGroupId(),
				layout.getPlid(), segmentsExperienceId,
				layoutStructure.toString());

		FragmentComposition fragmentComposition =
			_fragmentCompositionLocalService.addFragmentComposition(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				fragmentEntry.getFragmentCollectionId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(),
				_layoutStructureItemJSONSerializer.toJSONString(
					layout, formStyledLayoutStructureItem.getItemId(), true,
					true, segmentsExperienceId),
				0, WorkflowConstants.STATUS_APPROVED,
				ServiceContextThreadLocal.getServiceContext());

		_testDoTransactionalCommand(
			fragmentComposition.getFragmentCompositionKey(), 1, null,
			TestPropsValues.getUser());

		fragmentComposition =
			_fragmentCompositionLocalService.addFragmentComposition(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				fragmentEntry.getFragmentCollectionId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(),
				_layoutStructureItemJSONSerializer.toJSONString(
					layout, containerStyledLayoutStructureItem.getItemId(),
					true, true, segmentsExperienceId),
				0, WorkflowConstants.STATUS_APPROVED,
				ServiceContextThreadLocal.getServiceContext());

		_testDoTransactionalCommandWithException(
			fragmentComposition.getFragmentCompositionKey(),
			"this-form-component-can-only-be-placed-inside-a-mapped-form-" +
				"container");
	}

	private void _testDoTransactionalCommandWithFragmentDropZoneLayoutStructureItem()
		throws Exception {

		int numberOfFragmentEntryLinks = RandomTestUtil.randomInt(1, 3);

		_testDoTransactionalCommand(
			StringPool.BLANK, "<div><lfr-drop-zone></lfr-drop-zone></div>",
			numberOfFragmentEntryLinks);
	}

	private void _testDoTransactionalCommandWithInputFragmentEntryLink()
		throws Exception {

		FragmentComposition fragmentComposition = _addFragmentComposition(
			StringPool.BLANK, SetUtil.fromArray("text"),
			FragmentConstants.TYPE_INPUT, "<div></div>", 1);

		_testDoTransactionalCommandWithException(
			fragmentComposition.getFragmentCompositionKey(),
			"this-form-component-can-only-be-placed-inside-a-mapped-form-" +
				"container");

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Collections.singletonList(
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING, "First Name",
						"firstName")),
				false);

		JSONObject jsonObject = ContentLayoutTestUtil.addFormToLayout(
			false,
			String.valueOf(
				_portal.getClassNameId(objectDefinition.getClassName())),
			"0", _layout, _layoutStructureProvider,
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				_layout.getPlid()));

		_testDoTransactionalCommand(
			fragmentComposition.getFragmentCompositionKey(), 1,
			jsonObject.getString("addedItemId"), TestPropsValues.getUser());

		fragmentComposition = _addFragmentComposition(
			StringPool.BLANK, SetUtil.fromArray("localizationSelect"),
			FragmentConstants.TYPE_INPUT, "<div>localizationSelect</div>", 1);

		_testDoTransactionalCommand(
			fragmentComposition.getFragmentCompositionKey(), 1, null,
			TestPropsValues.getUser());
	}

	private void _testDoTransactionalCommandWithNamespaceInEditableID()
		throws Exception {

		JSONObject editableValuesJSONObject1 = JSONUtil.put(
			FragmentEntryProcessorConstants.
				KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
			JSONUtil.put(
				"[$NAMESPACE$]-element-text",
				JSONUtil.put(
					LocaleUtil.toLanguageId(
						_portal.getSiteDefaultLocale(_group)),
					RandomTestUtil.randomString()))
		).put(
			FragmentEntryProcessorConstants.
				KEY_FREEMARKER_FRAGMENT_ENTRY_PROCESSOR,
			JSONUtil.put(
				RandomTestUtil.randomString(), RandomTestUtil.randomString())
		);

		FragmentComposition fragmentComposition = _addFragmentComposition(
			editableValuesJSONObject1.toString(), null,
			FragmentConstants.TYPE_COMPONENT,
			"<div> data-lfr-editable-id=\"${fragmentEntryLinkNamespace}-" +
				"element-text\"\n\tdata-lfr-editable-type=\"text\">\n" +
					"\tHeading Example</div>",
			1);

		JSONObject jsonObject = ReflectionTestUtil.invoke(
			_mvcActionCommand, "doTransactionalCommand",
			new Class<?>[] {ActionRequest.class, ActionResponse.class},
			_getMockLiferayPortletActionRequest(
				fragmentComposition.getFragmentCompositionKey(), null,
				TestPropsValues.getUser()),
			new MockLiferayPortletActionResponse());

		JSONObject fragmentEntryLinksJSONObject = jsonObject.getJSONObject(
			"fragmentEntryLinks");

		Set<String> fragmentEntryLinkIds =
			fragmentEntryLinksJSONObject.keySet();

		for (String fragmentEntryLinkId : fragmentEntryLinkIds) {
			FragmentEntryLink fragmentEntryLink =
				_fragmentEntryLinkLocalService.getFragmentEntryLink(
					GetterUtil.getLong(fragmentEntryLinkId));

			String editableValues = fragmentEntryLink.getEditableValues();

			Assert.assertTrue(
				editableValues.contains(
					fragmentEntryLink.getNamespace() + "-element-text"));

			JSONObject editableProcessorJSONObject1 =
				editableValuesJSONObject1.getJSONObject(
					FragmentEntryProcessorConstants.
						KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR);

			JSONObject editableValuesJSONObject2 =
				fragmentEntryLink.getEditableValuesJSONObject();

			JSONObject editableProcessorJSONObject2 =
				editableValuesJSONObject2.getJSONObject(
					FragmentEntryProcessorConstants.
						KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR);

			Assert.assertEquals(
				editableProcessorJSONObject1.length(),
				editableProcessorJSONObject2.length());
		}
	}

	private void _testDoTransactionalCommandWithoutPermissions()
		throws Exception {

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			_company.getCompanyId(), Layout.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(_layout.getClassPK()), role.getRoleId(),
			new String[] {ActionKeys.UPDATE_LAYOUT_CONTENT, ActionKeys.VIEW});
		_resourcePermissionLocalService.setResourcePermissions(
			_company.getCompanyId(), Layout.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(_layout.getPlid()), role.getRoleId(),
			new String[] {ActionKeys.UPDATE_LAYOUT_CONTENT, ActionKeys.VIEW});

		User user = UserTestUtil.addUser();

		_roleLocalService.addUserRole(user.getUserId(), role);

		FragmentComposition fragmentComposition = _addFragmentComposition(
			StringPool.BLANK, RandomTestUtil.randomString(), 1);

		List<FragmentEntryLink> originalFragmentEntryLinks =
			_fragmentEntryLinkLocalService.getFragmentEntryLinksByPlid(
				_group.getGroupId(), _layout.getPlid());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() -> ReflectionTestUtil.invoke(
					_mvcActionCommand, "doTransactionalCommand",
					new Class<?>[] {ActionRequest.class, ActionResponse.class},
					_getMockLiferayPortletActionRequest(
						fragmentComposition.getFragmentCompositionKey(), null,
						user),
					new MockLiferayPortletActionResponse()));
		}

		List<FragmentEntryLink> fragmentEntryLinks =
			_fragmentEntryLinkLocalService.getFragmentEntryLinksByPlid(
				_group.getGroupId(), _layout.getPlid());

		Assert.assertEquals(
			fragmentEntryLinks.toString(), originalFragmentEntryLinks.size(),
			fragmentEntryLinks.size());
	}

	private Company _company;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private DepotEntryGroupRelLocalService _depotEntryGroupRelLocalService;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject
	private FragmentCollectionLocalService _fragmentCollectionLocalService;

	@Inject
	private FragmentCompositionLocalService _fragmentCompositionLocalService;

	@Inject
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@Inject
	private FragmentEntryLocalService _fragmentEntryLocalService;

	@Inject
	private FragmentRendererController _fragmentRendererController;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private Language _language;

	private Layout _layout;

	@Inject
	private LayoutLockManager _layoutLockManager;

	@Inject
	private LayoutPageTemplateStructureLocalService
		_layoutPageTemplateStructureLocalService;

	@Inject
	private LayoutStructureItemJSONSerializer
		_layoutStructureItemJSONSerializer;

	@Inject
	private LayoutStructureProvider _layoutStructureProvider;

	@Inject(
		filter = "mvc.command.name=/layout_content_page_editor/add_fragment_entry_links"
	)
	private MVCActionCommand _mvcActionCommand;

	@Inject
	private Portal _portal;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}