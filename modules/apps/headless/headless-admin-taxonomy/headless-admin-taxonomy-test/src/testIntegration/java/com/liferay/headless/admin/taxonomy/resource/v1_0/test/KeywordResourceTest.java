/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.admin.taxonomy.resource.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.model.AssetTag;
import com.liferay.asset.kernel.model.AssetTagGroupRel;
import com.liferay.asset.kernel.service.AssetTagGroupRelLocalService;
import com.liferay.asset.kernel.service.AssetTagLocalServiceUtil;
import com.liferay.asset.test.util.AssetTestUtil;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.constants.DepotRolesConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.headless.admin.taxonomy.client.dto.v1_0.AssetLibrary;
import com.liferay.headless.admin.taxonomy.client.dto.v1_0.Keyword;
import com.liferay.headless.admin.taxonomy.client.dto.v1_0.Project;
import com.liferay.headless.admin.taxonomy.client.http.HttpInvoker;
import com.liferay.headless.admin.taxonomy.client.pagination.Page;
import com.liferay.headless.admin.taxonomy.client.pagination.Pagination;
import com.liferay.headless.admin.taxonomy.client.problem.Problem;
import com.liferay.headless.admin.taxonomy.client.resource.v1_0.KeywordResource;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserGroupRoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.DataGuard;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.Inject;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.Ignore;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Javier Gamarra
 */
@DataGuard(scope = DataGuard.Scope.METHOD)
@RunWith(Arquillian.class)
public class KeywordResourceTest extends BaseKeywordResourceTestCase {

	@Override
	@Test
	public void testDeleteAssetLibraryKeywordByExternalReferenceCode()
		throws Exception {

		super.testDeleteAssetLibraryKeywordByExternalReferenceCode();

		testDeleteAssetLibraryKeywordByExternalReferenceCode_addKeyword();

		String externalReferenceCode = StringUtil.toLowerCase(
			RandomTestUtil.randomString());

		try {
			keywordResource.deleteAssetLibraryKeywordByExternalReferenceCode(
				testDeleteAssetLibraryKeywordByExternalReferenceCode_getAssetLibraryId(),
				externalReferenceCode);

			Assert.fail();
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("NOT_FOUND", problem.getStatus());
			Assert.assertNull(problem.getTitle());
		}
	}

	@Override
	@Test
	public void testDeleteSiteKeywordByExternalReferenceCode()
		throws Exception {

		super.testDeleteSiteKeywordByExternalReferenceCode();

		Keyword keyword =
			testDeleteSiteKeywordByExternalReferenceCode_addKeyword();

		String externalReferenceCode = StringUtil.toLowerCase(
			RandomTestUtil.randomString());

		try {
			keywordResource.deleteSiteKeywordByExternalReferenceCode(
				keyword.getSiteId(), externalReferenceCode);

			Assert.fail();
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("NOT_FOUND", problem.getStatus());
			Assert.assertNull(problem.getTitle());
		}
	}

	@Override
	@Test
	public void testGetAssetLibraryKeywordByExternalReferenceCode()
		throws Exception {

		super.testGetAssetLibraryKeywordByExternalReferenceCode();

		_testGetAssetLibraryKeywordByExternalReferenceCodeWithRegularUser();

		String externalReferenceCode = StringUtil.toLowerCase(
			RandomTestUtil.randomString());

		try {
			keywordResource.getAssetLibraryKeywordByExternalReferenceCode(
				testGetAssetLibraryKeywordByExternalReferenceCode_getAssetLibraryId(),
				externalReferenceCode);

			Assert.fail();
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("NOT_FOUND", problem.getStatus());
			Assert.assertNull(problem.getTitle());
		}
	}

	@Override
	@Test
	public void testGetAssetLibraryKeywordsPage() throws Exception {
		super.testGetAssetLibraryKeywordsPage();

		Keyword keyword = testPostAssetLibraryKeyword_addKeyword(
			randomKeyword());

		keywordResource = KeywordResource.builder(
		).authentication(
			"test@liferay.com", PropsValues.DEFAULT_ADMIN_PASSWORD
		).locale(
			LocaleUtil.getDefault()
		).parameters(
			"fields", "name"
		).build();

		Page<Keyword> page = keywordResource.getAssetLibraryKeywordsPage(
			testDepotEntry.getDepotEntryId(), null, null, null,
			Pagination.of(1, 10), null);

		Assert.assertEquals(1, page.getTotalCount());

		assertEquals(
			new Keyword() {
				{
					name = keyword.getName();
				}
			},
			page.fetchFirstItem());

		assertValid(page);

		keywordResource = KeywordResource.builder(
		).authentication(
			"test@liferay.com", PropsValues.DEFAULT_ADMIN_PASSWORD
		).locale(
			LocaleUtil.getDefault()
		).parameters(
			"restrictFields",
			"actions,assetLibraryKey,creator,dateCreated,dateModified,name," +
				"keywordUsageCount,subscribed"
		).build();

		page = keywordResource.getAssetLibraryKeywordsPage(
			testDepotEntry.getDepotEntryId(), null, null, null,
			Pagination.of(1, 10), null);

		Assert.assertEquals(1, page.getTotalCount());

		assertEquals(
			new Keyword() {
				{
					id = keyword.getId();
				}
			},
			page.fetchFirstItem());

		assertValid(page);

		keywordResource.deleteKeyword(keyword.getId());
	}

	@Override
	@Test
	public void testGetKeyword() throws Exception {
		super.testGetKeyword();

		Keyword postKeyword = testGetKeyword_addKeyword();

		Keyword getKeyword = keywordResource.getKeyword(postKeyword.getId());

		assertValid(
			getKeyword.getActions(),
			HashMapBuilder.<String, Map<String, String>>put(
				"delete",
				HashMapBuilder.put(
					"href",
					StringBundler.concat(
						"http://localhost:",
						PortalUtil.getPortalServerPort(false),
						"/o/headless-admin-taxonomy/v1.0/keywords/",
						getKeyword.getId())
				).put(
					"method", "DELETE"
				).build()
			).put(
				"get",
				HashMapBuilder.put(
					"href",
					StringBundler.concat(
						"http://localhost:",
						PortalUtil.getPortalServerPort(false),
						"/o/headless-admin-taxonomy/v1.0/keywords/",
						getKeyword.getId())
				).put(
					"method", "GET"
				).build()
			).put(
				"replace",
				HashMapBuilder.put(
					"href",
					StringBundler.concat(
						"http://localhost:",
						PortalUtil.getPortalServerPort(false),
						"/o/headless-admin-taxonomy/v1.0/keywords/",
						getKeyword.getId())
				).put(
					"method", "PUT"
				).build()
			).put(
				"subscribe",
				HashMapBuilder.put(
					"href",
					StringBundler.concat(
						"http://localhost:",
						PortalUtil.getPortalServerPort(false),
						"/o/headless-admin-taxonomy/v1.0/keywords/",
						getKeyword.getId(), "/subscribe")
				).put(
					"method", "PUT"
				).build()
			).put(
				"unsubscribe",
				HashMapBuilder.put(
					"href",
					StringBundler.concat(
						"http://localhost:",
						PortalUtil.getPortalServerPort(false),
						"/o/headless-admin-taxonomy/v1.0/keywords/",
						getKeyword.getId(), "/unsubscribe")
				).put(
					"method", "PUT"
				).build()
			).build());

		Keyword keyword = testGetKeyword_addKeyword();

		keywordResource = KeywordResource.builder(
		).authentication(
			"test@liferay.com", PropsValues.DEFAULT_ADMIN_PASSWORD
		).locale(
			LocaleUtil.getDefault()
		).parameters(
			"fields", "name"
		).build();

		assertEquals(
			new Keyword() {
				{
					externalReferenceCode = keyword.getExternalReferenceCode();
					name = keyword.getName();
				}
			},
			keywordResource.getKeyword(keyword.getId()));

		keywordResource.deleteKeyword(keyword.getId());
	}

	@Override
	@Test
	public void testGetKeywordsRankedPage() throws Exception {
		Page<Keyword> page = keywordResource.getKeywordsRankedPage(
			RandomTestUtil.randomString(), testGroup.getGroupId(),
			Pagination.of(1, 2));

		Assert.assertEquals(0, page.getTotalCount());

		Keyword keyword1 = testGetKeywordsRankedPage_addKeyword(
			randomKeyword());
		Keyword keyword2 = testGetKeywordsRankedPage_addKeyword(
			randomKeyword());

		page = keywordResource.getKeywordsRankedPage(
			null, testGroup.getGroupId(), Pagination.of(1, 2));

		Assert.assertEquals(2, page.getTotalCount());

		assertEqualsIgnoringOrder(
			Arrays.asList(keyword1, keyword2), (List<Keyword>)page.getItems());
		assertValid(page, testGetKeywordsRankedPage_getExpectedActions());

		_testGetKeywordsRankedPageWithRegularUser();

		keywordResource.deleteKeyword(keyword1.getId());
		keywordResource.deleteKeyword(keyword2.getId());
	}

	@Override
	@Test
	public void testGetKeywordsRankedPageWithPagination() throws Exception {
		Keyword keyword1 = testGetKeywordsRankedPage_addKeyword(
			randomKeyword());
		Keyword keyword2 = testGetKeywordsRankedPage_addKeyword(
			randomKeyword());
		Keyword keyword3 = testGetKeywordsRankedPage_addKeyword(
			randomKeyword());

		Page<Keyword> page1 = keywordResource.getKeywordsRankedPage(
			null, testGroup.getGroupId(), Pagination.of(1, 2));

		List<Keyword> keywords1 = (List<Keyword>)page1.getItems();

		Assert.assertEquals(keywords1.toString(), 2, keywords1.size());

		Page<Keyword> page2 = keywordResource.getKeywordsRankedPage(
			null, testGroup.getGroupId(), Pagination.of(2, 2));

		Assert.assertEquals(3, page2.getTotalCount());

		List<Keyword> keywords2 = (List<Keyword>)page2.getItems();

		Assert.assertEquals(keywords2.toString(), 1, keywords2.size());

		Page<Keyword> page3 = keywordResource.getKeywordsRankedPage(
			null, testGroup.getGroupId(), Pagination.of(1, 3));

		assertEqualsIgnoringOrder(
			Arrays.asList(keyword1, keyword2, keyword3),
			(List<Keyword>)page3.getItems());
	}

	@Override
	@Test
	public void testGetSiteKeywordByExternalReferenceCode() throws Exception {
		super.testGetSiteKeywordByExternalReferenceCode();

		String externalReferenceCode = StringUtil.toLowerCase(
			RandomTestUtil.randomString());

		try {
			keywordResource.getSiteKeywordByExternalReferenceCode(
				randomKeyword().getSiteId(), externalReferenceCode);

			Assert.fail();
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("NOT_FOUND", problem.getStatus());
			Assert.assertNull(problem.getTitle());
		}
	}

	@Override
	@Test
	@TestInfo("LPD-90751")
	public void testGetSiteKeywordsPage() throws Exception {
		super.testGetSiteKeywordsPage();

		Group originalIrrelevantGroup = irrelevantGroup;
		Group originalTestGroup = testGroup;

		testGroup = _groupLocalService.getGroup(
			TestPropsValues.getCompanyId(), GroupConstants.CMS);

		irrelevantGroup = _groupLocalService.getGroup(
			testDepotEntryGroup.getCompanyId(), GroupConstants.CMS);

		super.testGetSiteKeywordsPage();

		irrelevantGroup = originalIrrelevantGroup;
		testGroup = originalTestGroup;

		_testGetSiteKeywordsPageWithProjectDepotEntry();
		_testGetSiteKeywordsPageWithSpaceDepotEntry();
		_testGetSiteKeywordsPageWithoutAssetTagGroupRels();

		_cmsAdministratorUser = UserTestUtil.addCompanyUser(
			testCompany, RoleConstants.CMS_ADMINISTRATOR);

		_userLocalService.updatePassword(
			_cmsAdministratorUser.getUserId(), "test", "test", false, true);

		_regularUser = UserTestUtil.addUser();

		_userLocalService.updatePassword(
			_regularUser.getUserId(), "test", "test", false, true);

		_testGetSiteKeywordsPageWithUser(_cmsAdministratorUser);
		_testGetSiteKeywordsPageWithUser(_regularUser);
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLGetKeywordsRankedPage() throws Exception {
		super.testGraphQLGetKeywordsRankedPage();
	}

	@Override
	@Test
	public void testPatchSiteKeyword() throws Exception {
		Group originalTestGroup = testGroup;

		testGroup = _groupLocalService.getGroup(
			TestPropsValues.getCompanyId(), GroupConstants.CMS);

		AssetLibrary assetLibrary1 = _randomSpaceAssetLibrary();

		Keyword keyword = _postKeywordWithAssetLibraries(assetLibrary1);

		_assertAssetTagGroupRels(
			DepotConstants.TYPE_SPACE, keyword, assetLibrary1.getId());

		AssetLibrary assetLibrary2 = _randomSpaceAssetLibrary();
		AssetLibrary assetLibrary3 = _randomSpaceAssetLibrary();

		Keyword patchKeyword = _patchKeywordWithAssetLibraries(
			keyword, assetLibrary2, assetLibrary3);

		assertEquals(keyword, patchKeyword);

		_assertAssetTagGroupRels(
			DepotConstants.TYPE_SPACE, patchKeyword, assetLibrary1.getId(),
			assetLibrary2.getId(), assetLibrary3.getId());

		_testPatchSiteKeywordAppendsProjects();
		_testPatchSiteKeywordWithNullAssetLibraries();

		testGroup = originalTestGroup;
	}

	@Override
	@Test
	public void testPostSiteKeyword() throws Exception {
		super.testPostSiteKeyword();

		Group originalTestGroup = testGroup;

		testGroup = _groupLocalService.getGroup(
			TestPropsValues.getCompanyId(), GroupConstants.CMS);

		_cmsAdministratorUser = UserTestUtil.addCompanyUser(
			testCompany, RoleConstants.CMS_ADMINISTRATOR);

		_userLocalService.updatePassword(
			_cmsAdministratorUser.getUserId(), "test", "test", false, true);

		Keyword randomKeyword = randomKeyword();

		KeywordResource cmsAdminKeywordResource = KeywordResource.builder(
		).authentication(
			_cmsAdministratorUser.getEmailAddress(), "test"
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).locale(
			LocaleUtil.getDefault()
		).build();

		Keyword postKeyword = cmsAdminKeywordResource.postSiteKeyword(
			testGroup.getGroupId(), randomKeyword);

		assertEquals(randomKeyword, postKeyword);
		assertValid(postKeyword);

		_assertAssetTagGroupRels(DepotConstants.TYPE_PROJECT, postKeyword);
		_assertAssetTagGroupRels(
			DepotConstants.TYPE_SPACE, postKeyword,
			GroupConstants.ANY_PARENT_GROUP_ID);

		assertHttpResponseStatusCode(
			409,
			cmsAdminKeywordResource.postSiteKeywordHttpResponse(
				testGroup.getGroupId(), randomKeyword));

		_testPostSiteKeywordWithAnyParentGroupIdProject();
		_testPostSiteKeywordWithUnknownProjects();
		_testPostSiteKeywordWithoutProjectManageTagPermission();

		testGroup = originalTestGroup;
	}

	@Test
	public void testPostSiteKeywordAsSpaceContentReviewer() throws Exception {
		Group originalTestGroup = testGroup;

		testGroup = _groupLocalService.getGroup(
			TestPropsValues.getCompanyId(), GroupConstants.CMS);

		DepotEntry space = _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomLocaleStringMap(),
			null, DepotConstants.TYPE_SPACE,
			ServiceContextTestUtil.getServiceContext(testGroup.getGroupId()));

		Group spaceGroup = space.getGroup();

		_spaceContentReviewerUser = _addSpaceContentReviewerUser(spaceGroup);

		KeywordResource spaceContentReviewerKeywordResource =
			_getKeywordResource(_spaceContentReviewerUser);

		Keyword randomKeyword = randomKeyword();

		randomKeyword.setAssetLibraries(
			new AssetLibrary[] {
				new AssetLibrary() {
					{
						id = spaceGroup.getGroupId();
						scopeKey = spaceGroup.getGroupKey();
					}
				}
			});

		Keyword postKeyword =
			spaceContentReviewerKeywordResource.postSiteKeyword(
				testGroup.getGroupId(), randomKeyword);

		assertEquals(randomKeyword, postKeyword);
		assertValid(postKeyword);

		testGroup = originalTestGroup;
	}

	@Override
	@Test
	public void testPutAssetLibraryKeywordByExternalReferenceCode()
		throws Exception {

		super.testPutAssetLibraryKeywordByExternalReferenceCode();

		_testPutAssetLibraryKeywordByExternalReferenceCodeWithNewExternalReferenceCode();
		_testPutAssetLibraryKeywordByExternalReferenceCodeWithNewKeyword();
	}

	@Override
	@Test
	public void testPutKeyword() throws Exception {
		super.testPutKeyword();

		Group originalTestGroup = testGroup;

		testGroup = _groupLocalService.getGroup(
			TestPropsValues.getCompanyId(), GroupConstants.CMS);

		_testPutKeywordWithAssetLibraries();
		_testPutKeywordWithEmptyProjects();
		_testPutKeywordWithNullAssetLibraries();
		_testPutKeywordWithNullProjects();
		_testPutKeywordWithUnknownProjects();
		_testPutKeywordWithoutProjectManageTagPermission();

		testGroup = originalTestGroup;

		_testPutKeywordWithoutAssetLibraryManageTagPermission();
	}

	@Override
	@Test
	public void testPutKeywordMerge() throws Exception {
		Group originalTestGroup = testGroup;

		testGroup = _groupLocalService.getGroup(
			TestPropsValues.getCompanyId(), GroupConstants.CMS);

		Keyword keyword1 = _postKeywordWithAssetLibraries(
			_randomSpaceAssetLibrary());
		Keyword keyword2 = _postKeywordWithAssetLibraries(
			_randomSpaceAssetLibrary());
		Keyword keyword3 = _postKeywordWithAssetLibraries(
			_randomSpaceAssetLibrary());

		keywordResource.putKeywordMerge(
			keyword1.getId(), new Long[] {keyword2.getId(), keyword3.getId()});

		_assertAssetTagGroupRels(
			DepotConstants.TYPE_SPACE, keyword1,
			GroupConstants.ANY_PARENT_GROUP_ID);

		Keyword keyword4 = _postKeywordWithAssetLibraries(
			_randomSpaceAssetLibrary());
		Keyword keyword5 = _postKeywordWithAssetLibraries(
			_randomSpaceAssetLibrary());

		HttpInvoker httpInvoker = HttpInvoker.newHttpInvoker();

		httpInvoker.httpMethod(HttpInvoker.HttpMethod.PUT);
		httpInvoker.path(
			StringBundler.concat(
				"http://localhost:", PortalUtil.getPortalServerPort(false),
				"/o/headless-admin-taxonomy/v1.0/keywords/", keyword1.getId(),
				"/merge?fromKeywordIds=", keyword4.getId(), "&fromKeywordIds=",
				keyword5.getId()));
		httpInvoker.userNameAndPassword(
			"test@liferay.com:" + PropsValues.DEFAULT_ADMIN_PASSWORD);

		HttpInvoker.HttpResponse httpResponse = httpInvoker.invoke();

		Assert.assertEquals(204, httpResponse.getStatusCode());

		_testPutKeywordMergeAppendsProjects();
		_testPutKeywordMergeWithAnyParentGroupIdProject();

		testGroup = originalTestGroup;
	}

	@Override
	@Test
	public void testPutSiteKeywordByExternalReferenceCode() throws Exception {
		super.testPutSiteKeywordByExternalReferenceCode();

		_testPutSiteKeywordByExternalReferenceCodeDuplicateName();
		_testPutSiteKeywordByExternalReferenceCodeUpdatesAssetLibrariesAndProjects();
		_testPutSiteKeywordByExternalReferenceCodeValidKeyword();
	}

	@Override
	protected String[] getAdditionalAssertFieldNames() {
		return new String[] {"name"};
	}

	@Override
	protected Keyword randomKeyword() throws Exception {
		Keyword keyword = super.randomKeyword();

		keyword.setName(StringUtil.toLowerCase(keyword.getName()));

		return keyword;
	}

	@Override
	protected Long
			testDeleteAssetLibraryKeywordByExternalReferenceCode_getAssetLibraryId()
		throws Exception {

		return testDepotEntry.getDepotEntryId();
	}

	@Override
	protected Long
			testGetAssetLibraryKeywordByExternalReferenceCode_getAssetLibraryId()
		throws Exception {

		return testDepotEntry.getDepotEntryId();
	}

	@Override
	protected Keyword testGetKeywordsRankedPage_addKeyword(Keyword keyword)
		throws Exception {

		keyword = testPostSiteKeyword_addKeyword(keyword);

		AssetEntry assetEntry = AssetTestUtil.addAssetEntry(
			testGroup.getGroupId());

		AssetTagLocalServiceUtil.addAssetEntryAssetTag(
			assetEntry.getEntryId(), keyword.getId());

		return keyword;
	}

	@Override
	protected Long testGetSiteKeywordsPage_getIrrelevantSiteId() {
		if (irrelevantGroup.isCMS()) {
			return null;
		}

		return irrelevantGroup.getGroupId();
	}

	@Override
	protected Keyword
			testGraphQLGetAssetLibraryKeywordByExternalReferenceCode_addKeyword()
		throws Exception {

		return testGetAssetLibraryKeywordByExternalReferenceCode_addKeyword();
	}

	@Override
	protected Long
			testGraphQLGetAssetLibraryKeywordByExternalReferenceCode_getAssetLibraryId()
		throws Exception {

		return testDepotEntry.getDepotEntryId();
	}

	@Override
	protected Long
			testPutAssetLibraryKeywordByExternalReferenceCode_getAssetLibraryId()
		throws Exception {

		return testDepotEntry.getDepotEntryId();
	}

	private Group _addDepotEntryGroup(int depotEntryType) throws Exception {
		DepotEntry depotEntry = _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomLocaleStringMap(),
			null, depotEntryType, ServiceContextTestUtil.getServiceContext());

		return depotEntry.getGroup();
	}

	private User _addSpaceContentReviewerUser(Group spaceGroup)
		throws Exception {

		User user = UserTestUtil.addUser();

		_userLocalService.updatePassword(
			user.getUserId(), "test", "test", false, true);

		_groupLocalService.addUserGroup(user.getUserId(), spaceGroup);

		Role contentReviewerRole = _roleLocalService.getRole(
			testCompany.getCompanyId(),
			DepotRolesConstants.ASSET_LIBRARY_CONTENT_REVIEWER);

		_userGroupRoleLocalService.addUserGroupRoles(
			user.getUserId(), spaceGroup.getGroupId(),
			new long[] {contentReviewerRole.getRoleId()});

		return user;
	}

	private void _assertAssetTagGroupRels(
		int depotEntryType, Keyword keyword, long... expectedGroupIds) {

		long[] groupIds = ListUtil.toLongArray(
			_assetTagGroupRelLocalService.
				getAssetTagGroupRelsByTagIdAndDepotEntryType(
					keyword.getId(), depotEntryType),
			AssetTagGroupRel::getGroupId);

		AssertUtils.assertEqualsSorted(
			ArrayUtil.toStringArray(expectedGroupIds),
			ArrayUtil.toStringArray(groupIds));
	}

	private List<String> _getKeywordNames(Page<Keyword> page) {
		return TransformUtil.transform(page.getItems(), Keyword::getName);
	}

	private KeywordResource _getKeywordResource(User user) {
		return KeywordResource.builder(
		).authentication(
			user.getEmailAddress(), "test"
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).locale(
			LocaleUtil.getDefault()
		).build();
	}

	private Keyword _patchKeywordWithAssetLibraries(
			Keyword keyword, AssetLibrary... assetLibraries)
		throws Exception {

		keyword.setAssetLibraries(assetLibraries);

		return keywordResource.patchSiteKeyword(
			testGroup.getGroupId(), keyword);
	}

	private Keyword _patchKeywordWithProjects(
			Keyword keyword, Project... projects)
		throws Exception {

		keyword.setProjects(projects);

		return keywordResource.patchSiteKeyword(
			testGroup.getGroupId(), keyword);
	}

	private Keyword _postKeywordWithAssetLibraries(
			AssetLibrary... assetLibraries)
		throws Exception {

		Keyword keyword = randomKeyword();

		keyword.setAssetLibraries(assetLibraries);

		return keywordResource.postSiteKeyword(testGroup.getGroupId(), keyword);
	}

	private Keyword _postKeywordWithProjects(Project... projects)
		throws Exception {

		Keyword keyword = randomKeyword();

		keyword.setProjects(projects);

		return keywordResource.postSiteKeyword(testGroup.getGroupId(), keyword);
	}

	private Project _randomProject() throws Exception {
		return _toProject(_addDepotEntryGroup(DepotConstants.TYPE_PROJECT));
	}

	private AssetLibrary _randomSpaceAssetLibrary() throws Exception {
		return _toAssetLibrary(_addDepotEntryGroup(DepotConstants.TYPE_SPACE));
	}

	private void _testGetAssetLibraryKeywordByExternalReferenceCodeWithRegularUser()
		throws Exception {

		Long assetLibraryId =
			testGetAssetLibraryKeywordByExternalReferenceCode_getAssetLibraryId();

		Keyword keyword = testPostAssetLibraryKeyword_addKeyword(
			randomKeyword());

		Keyword adminKeyword =
			keywordResource.getAssetLibraryKeywordByExternalReferenceCode(
				assetLibraryId, keyword.getExternalReferenceCode());

		Assert.assertNotNull(adminKeyword.getCreator());

		User user = UserTestUtil.addUser();

		_userLocalService.updatePassword(
			user.getUserId(), "test", "test", false, true);

		KeywordResource userKeywordResource = _getKeywordResource(user);

		Keyword userKeyword =
			userKeywordResource.getAssetLibraryKeywordByExternalReferenceCode(
				assetLibraryId, keyword.getExternalReferenceCode());

		Assert.assertNull(userKeyword.getCreator());

		_userLocalService.deleteUser(user);
	}

	private void _testGetKeywordsRankedPageWithRegularUser() throws Exception {
		Page<Keyword> page = keywordResource.getKeywordsRankedPage(
			null, testGroup.getGroupId(), Pagination.of(1, 2));

		for (Keyword keyword : page.getItems()) {
			Assert.assertNotNull(keyword.getCreator());
		}

		User user = UserTestUtil.addUser();

		_userLocalService.updatePassword(
			user.getUserId(), "test", "test", false, true);

		KeywordResource userKeywordResource = _getKeywordResource(user);

		page = userKeywordResource.getKeywordsRankedPage(
			null, testGroup.getGroupId(), Pagination.of(1, 2));

		Assert.assertEquals(2, page.getTotalCount());

		for (Keyword keyword : page.getItems()) {
			Assert.assertNull(keyword.getCreator());
		}

		_userLocalService.deleteUser(user);
	}

	private void _testGetSiteKeywordsPageWithProjectDepotEntry()
		throws Exception {

		Group originalTestGroup = testGroup;

		testGroup = _groupLocalService.getGroup(
			TestPropsValues.getCompanyId(), GroupConstants.CMS);

		Project project = _randomProject();

		Keyword keyword1 = _postKeywordWithProjects(project);

		Keyword keyword2 = _postKeywordWithProjects(
			_toProject(GroupConstants.ANY_PARENT_GROUP_ID));
		Keyword keyword3 = _postKeywordWithProjects(_randomProject());

		Page<Keyword> page = keywordResource.getSiteKeywordsPage(
			project.getId(), null, null, null, Pagination.of(1, 100), null);

		List<String> keywordNames = _getKeywordNames(page);

		Assert.assertTrue(
			keywordNames.toString(), keywordNames.contains(keyword1.getName()));
		Assert.assertTrue(
			keywordNames.toString(), keywordNames.contains(keyword2.getName()));
		Assert.assertFalse(
			keywordNames.toString(), keywordNames.contains(keyword3.getName()));

		testGroup = originalTestGroup;
	}

	private void _testGetSiteKeywordsPageWithSpaceDepotEntry()
		throws Exception {

		Group originalTestGroup = testGroup;

		testGroup = _groupLocalService.getGroup(
			TestPropsValues.getCompanyId(), GroupConstants.CMS);

		DepotEntry depotEntry = _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomLocaleStringMap(),
			null, DepotConstants.TYPE_SPACE,
			ServiceContextTestUtil.getServiceContext(testGroup.getGroupId()));

		Group depotEntryGroup = depotEntry.getGroup();

		Keyword keyword1 = _postKeywordWithAssetLibraries();
		Keyword keyword2 = _postKeywordWithAssetLibraries(
			new AssetLibrary() {
				{
					id = depotEntryGroup.getGroupId();
					scopeKey = depotEntryGroup.getGroupKey();
				}
			});

		Page<Keyword> page = keywordResource.getSiteKeywordsPage(
			depotEntryGroup.getGroupId(), null, null, null,
			Pagination.of(1, 100), null);

		List<String> keywordNames = _getKeywordNames(page);

		Assert.assertTrue(
			keywordNames.toString(), keywordNames.contains(keyword1.getName()));
		Assert.assertTrue(
			keywordNames.toString(), keywordNames.contains(keyword2.getName()));

		testGroup = originalTestGroup;
	}

	private void _testGetSiteKeywordsPageWithUser(User user) throws Exception {
		KeywordResource userKeywordResource = KeywordResource.builder(
		).authentication(
			user.getEmailAddress(), "test"
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).locale(
			LocaleUtil.getDefault()
		).build();

		Page<Keyword> page = userKeywordResource.getSiteKeywordsPage(
			testGroup.getGroupId(), null, null, null, Pagination.of(1, 10),
			null);

		long originalTotalCount = page.getTotalCount();

		keywordResource.postSiteKeyword(
			testGroup.getGroupId(), randomKeyword());

		page = userKeywordResource.getSiteKeywordsPage(
			testGroup.getGroupId(), null, null, null, Pagination.of(1, 10),
			null);

		Assert.assertEquals(originalTotalCount + 1, page.getTotalCount());
	}

	private void _testGetSiteKeywordsPageWithoutAssetTagGroupRels()
		throws Exception {

		Group originalTestGroup = testGroup;

		testGroup = _groupLocalService.getGroup(
			TestPropsValues.getCompanyId(), GroupConstants.CMS);

		_assetTag = AssetTestUtil.addTag(
			testGroup.getGroupId(),
			StringUtil.toLowerCase(RandomTestUtil.randomString()));

		Project project = _randomProject();

		Keyword keyword = _postKeywordWithProjects(project);

		Page<Keyword> page = keywordResource.getSiteKeywordsPage(
			project.getId(), null, null, null, Pagination.of(1, 100), null);

		List<String> keywordNames = _getKeywordNames(page);

		Assert.assertTrue(
			keywordNames.toString(), keywordNames.contains(keyword.getName()));
		Assert.assertFalse(
			keywordNames.toString(),
			keywordNames.contains(_assetTag.getName()));

		AssetLibrary assetLibrary = _randomSpaceAssetLibrary();

		page = keywordResource.getSiteKeywordsPage(
			assetLibrary.getId(), null, null, null, Pagination.of(1, 100),
			null);

		keywordNames = _getKeywordNames(page);

		Assert.assertTrue(
			keywordNames.toString(),
			keywordNames.contains(_assetTag.getName()));

		testGroup = originalTestGroup;
	}

	private void _testPatchSiteKeywordAppendsProjects() throws Exception {
		Project project1 = _randomProject();

		Keyword keyword = _postKeywordWithProjects(project1);

		_assertAssetTagGroupRels(
			DepotConstants.TYPE_PROJECT, keyword, project1.getId());

		Project project2 = _randomProject();

		Keyword patchKeyword = _patchKeywordWithProjects(keyword, project2);

		_assertAssetTagGroupRels(
			DepotConstants.TYPE_PROJECT, patchKeyword, project1.getId(),
			project2.getId());
	}

	private void _testPatchSiteKeywordWithNullAssetLibraries()
		throws Exception {

		AssetLibrary assetLibrary = _randomSpaceAssetLibrary();

		Keyword keyword = _postKeywordWithAssetLibraries(assetLibrary);

		_assertAssetTagGroupRels(
			DepotConstants.TYPE_SPACE, keyword, assetLibrary.getId());

		Keyword patchKeyword = _patchKeywordWithAssetLibraries(
			keyword, (AssetLibrary[])null);

		_assertAssetTagGroupRels(
			DepotConstants.TYPE_SPACE, patchKeyword,
			GroupConstants.ANY_PARENT_GROUP_ID);
	}

	private void _testPostSiteKeywordWithAnyParentGroupIdProject()
		throws Exception {

		Keyword keyword = _postKeywordWithProjects(
			_toProject(GroupConstants.ANY_PARENT_GROUP_ID));

		_assertAssetTagGroupRels(
			DepotConstants.TYPE_PROJECT, keyword,
			GroupConstants.ANY_PARENT_GROUP_ID);
	}

	private void _testPostSiteKeywordWithUnknownProjects() throws Exception {
		AssetLibrary assetLibrary = _randomSpaceAssetLibrary();

		Keyword keyword1 = _postKeywordWithProjects(
			new Project() {
				{
					id = assetLibrary.getId();
					scopeKey = assetLibrary.getScopeKey();
				}
			});

		_assertAssetTagGroupRels(DepotConstants.TYPE_PROJECT, keyword1);

		Keyword keyword2 = _postKeywordWithProjects(
			_toProject(RandomTestUtil.randomLong()));

		_assertAssetTagGroupRels(DepotConstants.TYPE_PROJECT, keyword2);

		Keyword keyword3 = _postKeywordWithProjects(new Project());

		_assertAssetTagGroupRels(DepotConstants.TYPE_PROJECT, keyword3);

		Project project = _randomProject();

		Keyword keyword4 = _postKeywordWithProjects(
			project, _toProject(RandomTestUtil.randomLong()));

		_assertAssetTagGroupRels(
			DepotConstants.TYPE_PROJECT, keyword4, project.getId());

		Project[] projects = keyword4.getProjects();

		Assert.assertEquals(project.getId(), projects[0].getId());

		Assert.assertEquals(Arrays.toString(projects), 1, projects.length);
	}

	private void _testPostSiteKeywordWithoutProjectManageTagPermission()
		throws Exception {

		Group originalTestGroup = testGroup;

		testGroup = _groupLocalService.getGroup(
			TestPropsValues.getCompanyId(), GroupConstants.CMS);

		DepotEntry space = _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomLocaleStringMap(),
			null, DepotConstants.TYPE_SPACE,
			ServiceContextTestUtil.getServiceContext(testGroup.getGroupId()));

		Group spaceGroup = space.getGroup();

		_spaceContentReviewerUser = _addSpaceContentReviewerUser(spaceGroup);

		KeywordResource spaceContentReviewerKeywordResource =
			_getKeywordResource(_spaceContentReviewerUser);

		Keyword randomKeyword = randomKeyword();

		randomKeyword.setAssetLibraries(
			new AssetLibrary[] {_toAssetLibrary(spaceGroup)});

		Keyword keyword = spaceContentReviewerKeywordResource.postSiteKeyword(
			testGroup.getGroupId(), randomKeyword);

		assertEquals(randomKeyword, keyword);

		randomKeyword.setProjects(new Project[] {_randomProject()});

		Problem.ProblemException problemException = Assert.assertThrows(
			Problem.ProblemException.class,
			() -> spaceContentReviewerKeywordResource.postSiteKeyword(
				testGroup.getGroupId(), randomKeyword));

		Problem problem = problemException.getProblem();

		Assert.assertEquals("FORBIDDEN", problem.getStatus());

		_assertAssetTagGroupRels(DepotConstants.TYPE_PROJECT, keyword);
		_assertAssetTagGroupRels(
			DepotConstants.TYPE_SPACE, keyword, spaceGroup.getGroupId());

		testGroup = originalTestGroup;
	}

	private void _testPutAssetLibraryKeywordByExternalReferenceCodeWithNewExternalReferenceCode()
		throws Exception {

		Keyword keyword =
			testPutAssetLibraryKeywordByExternalReferenceCode_createKeyword();

		Keyword putKeyword1 =
			keywordResource.putAssetLibraryKeywordByExternalReferenceCode(
				testPutAssetLibraryKeywordByExternalReferenceCode_getAssetLibraryId(),
				StringUtil.toLowerCase(RandomTestUtil.randomString()), keyword);

		String externalReferenceCode = StringUtil.toLowerCase(
			RandomTestUtil.randomString());

		Keyword putKeyword2 =
			keywordResource.putAssetLibraryKeywordByExternalReferenceCode(
				testPutAssetLibraryKeywordByExternalReferenceCode_getAssetLibraryId(),
				externalReferenceCode, keyword);

		Assert.assertEquals(putKeyword1.getId(), putKeyword2.getId());
		Assert.assertEquals(
			externalReferenceCode, putKeyword2.getExternalReferenceCode());
	}

	private void _testPutAssetLibraryKeywordByExternalReferenceCodeWithNewKeyword()
		throws Exception {

		String externalReferenceCode = StringUtil.toLowerCase(
			RandomTestUtil.randomString());

		Keyword putKeyword =
			keywordResource.putAssetLibraryKeywordByExternalReferenceCode(
				testPutAssetLibraryKeywordByExternalReferenceCode_getAssetLibraryId(),
				externalReferenceCode,
				testPutAssetLibraryKeywordByExternalReferenceCode_createKeyword());

		Assert.assertEquals(
			externalReferenceCode, putKeyword.getExternalReferenceCode());
		assertValid(putKeyword);
	}

	private void _testPutKeywordMergeAppendsProjects() throws Exception {
		Project project1 = _randomProject();

		Keyword toKeyword = _postKeywordWithProjects(project1);

		Project project2 = _randomProject();

		Keyword fromKeyword = _postKeywordWithProjects(project2);

		keywordResource.putKeywordMerge(
			toKeyword.getId(), new Long[] {fromKeyword.getId()});

		_assertAssetTagGroupRels(
			DepotConstants.TYPE_PROJECT, toKeyword, project1.getId(),
			project2.getId());
	}

	private void _testPutKeywordMergeWithAnyParentGroupIdProject()
		throws Exception {

		Keyword toKeyword = _postKeywordWithProjects(_randomProject());

		Keyword fromKeyword = _postKeywordWithProjects(
			_toProject(GroupConstants.ANY_PARENT_GROUP_ID));

		keywordResource.putKeywordMerge(
			toKeyword.getId(), new Long[] {fromKeyword.getId()});

		_assertAssetTagGroupRels(
			DepotConstants.TYPE_PROJECT, toKeyword,
			GroupConstants.ANY_PARENT_GROUP_ID);
	}

	private void _testPutKeywordWithAssetLibraries() throws Exception {
		Keyword keyword = _postKeywordWithAssetLibraries(
			_randomSpaceAssetLibrary());

		Keyword randomKeyword = randomKeyword();

		randomKeyword.setAssetLibraries(
			new AssetLibrary[] {_randomSpaceAssetLibrary()});

		Keyword putKeyword = keywordResource.putKeyword(
			keyword.getId(), randomKeyword);

		assertEquals(randomKeyword, putKeyword);
	}

	private void _testPutKeywordWithEmptyProjects() throws Exception {
		Project project = _randomProject();

		Keyword keyword = _postKeywordWithProjects(project);

		_assertAssetTagGroupRels(
			DepotConstants.TYPE_PROJECT, keyword, project.getId());

		keyword.setProjects(new Project[0]);

		keywordResource.putKeyword(keyword.getId(), keyword);

		_assertAssetTagGroupRels(DepotConstants.TYPE_PROJECT, keyword);
	}

	private void _testPutKeywordWithNullAssetLibraries() throws Exception {
		AssetLibrary assetLibrary = _randomSpaceAssetLibrary();

		Keyword keyword = _postKeywordWithAssetLibraries(assetLibrary);

		_assertAssetTagGroupRels(
			DepotConstants.TYPE_SPACE, keyword, assetLibrary.getId());

		keyword.setAssetLibraries((AssetLibrary[])null);

		keywordResource.putKeyword(keyword.getId(), keyword);

		_assertAssetTagGroupRels(
			DepotConstants.TYPE_SPACE, keyword,
			GroupConstants.ANY_PARENT_GROUP_ID);
	}

	private void _testPutKeywordWithNullProjects() throws Exception {
		Project project = _randomProject();

		Keyword keyword = _postKeywordWithProjects(project);

		keyword.setProjects((Project[])null);

		keywordResource.putKeyword(keyword.getId(), keyword);

		_assertAssetTagGroupRels(
			DepotConstants.TYPE_PROJECT, keyword, project.getId());
	}

	private void _testPutKeywordWithUnknownProjects() throws Exception {
		Project project = _randomProject();

		Keyword keyword = _postKeywordWithProjects(project);

		keyword.setProjects(
			new Project[] {_toProject(RandomTestUtil.randomLong())});

		keywordResource.putKeyword(keyword.getId(), keyword);

		_assertAssetTagGroupRels(DepotConstants.TYPE_PROJECT, keyword);
	}

	private void _testPutKeywordWithoutAssetLibraryManageTagPermission()
		throws Exception {

		DepotEntry space = _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomLocaleStringMap(),
			null, DepotConstants.TYPE_SPACE,
			ServiceContextTestUtil.getServiceContext(testGroup.getGroupId()));

		Group spaceGroup = space.getGroup();

		DepotEntry otherSpace = _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomLocaleStringMap(),
			null, DepotConstants.TYPE_SPACE,
			ServiceContextTestUtil.getServiceContext(testGroup.getGroupId()));

		_spaceContentReviewerUser = _addSpaceContentReviewerUser(spaceGroup);

		KeywordResource spaceContentReviewerKeywordResource =
			_getKeywordResource(_spaceContentReviewerUser);

		Keyword keyword =
			spaceContentReviewerKeywordResource.postAssetLibraryKeyword(
				space.getDepotEntryId(), randomKeyword());

		Keyword randomKeyword = randomKeyword();

		randomKeyword.setAssetLibraries(
			new AssetLibrary[] {
				_toAssetLibrary(spaceGroup),
				_toAssetLibrary(otherSpace.getGroup())
			});

		Problem.ProblemException problemException = Assert.assertThrows(
			Problem.ProblemException.class,
			() -> spaceContentReviewerKeywordResource.putKeyword(
				keyword.getId(), randomKeyword));

		Problem problem = problemException.getProblem();

		Assert.assertEquals("FORBIDDEN", problem.getStatus());

		List<AssetTagGroupRel> assetTagGroupRels =
			_assetTagGroupRelLocalService.
				getAssetTagGroupRelsByTagIdAndDepotEntryType(
					keyword.getId(), DepotConstants.TYPE_SPACE);

		Assert.assertTrue(
			assetTagGroupRels.toString(), assetTagGroupRels.isEmpty());
	}

	private void _testPutKeywordWithoutProjectManageTagPermission()
		throws Exception {

		AssetLibrary assetLibrary = _randomSpaceAssetLibrary();

		Keyword keyword = _postKeywordWithAssetLibraries(assetLibrary);

		Role role = RoleTestUtil.addRole(
			RandomTestUtil.randomString(), RoleConstants.TYPE_REGULAR,
			"com.liferay.asset.tags", ResourceConstants.SCOPE_GROUP,
			String.valueOf(testGroup.getGroupId()), ActionKeys.MANAGE_TAG);

		_cmsTagManagerUser = UserTestUtil.addCompanyUser(
			testCompany, role.getName());

		_userLocalService.updatePassword(
			_cmsTagManagerUser.getUserId(), "test", "test", false, true);

		KeywordResource cmsTagManagerKeywordResource = _getKeywordResource(
			_cmsTagManagerUser);

		Keyword putKeyword = cmsTagManagerKeywordResource.putKeyword(
			keyword.getId(), randomKeyword());

		_assertAssetTagGroupRels(DepotConstants.TYPE_PROJECT, putKeyword);
		_assertAssetTagGroupRels(
			DepotConstants.TYPE_SPACE, putKeyword,
			GroupConstants.ANY_PARENT_GROUP_ID);

		Keyword randomKeyword = randomKeyword();

		randomKeyword.setProjects(new Project[] {_randomProject()});

		Problem.ProblemException problemException = Assert.assertThrows(
			Problem.ProblemException.class,
			() -> cmsTagManagerKeywordResource.putKeyword(
				keyword.getId(), randomKeyword));

		Problem problem = problemException.getProblem();

		Assert.assertEquals("FORBIDDEN", problem.getStatus());

		assertEquals(putKeyword, keywordResource.getKeyword(keyword.getId()));

		_assertAssetTagGroupRels(DepotConstants.TYPE_PROJECT, putKeyword);
		_assertAssetTagGroupRels(
			DepotConstants.TYPE_SPACE, putKeyword,
			GroupConstants.ANY_PARENT_GROUP_ID);
	}

	private void _testPutSiteKeywordByExternalReferenceCodeDuplicateName()
		throws Exception {

		Keyword keyword =
			testPutSiteKeywordByExternalReferenceCode_createKeyword();

		keywordResource.putSiteKeywordByExternalReferenceCode(
			testGroup.getGroupId(),
			StringUtil.toLowerCase(RandomTestUtil.randomString()), keyword);

		Keyword duplicateNameKeyword =
			keywordResource.putSiteKeywordByExternalReferenceCode(
				testGroup.getGroupId(),
				StringUtil.toLowerCase(RandomTestUtil.randomString()), keyword);

		Assert.assertEquals(keyword.getName(), duplicateNameKeyword.getName());
	}

	private void _testPutSiteKeywordByExternalReferenceCodeUpdatesAssetLibrariesAndProjects()
		throws Exception {

		Group originalTestGroup = testGroup;

		testGroup = _groupLocalService.getGroup(
			TestPropsValues.getCompanyId(), GroupConstants.CMS);

		Keyword postKeyword = keywordResource.postSiteKeyword(
			testGroup.getGroupId(), randomKeyword());

		Keyword randomKeyword = randomKeyword();

		Project project = _randomProject();

		randomKeyword.setProjects(new Project[] {project});

		Keyword putKeyword =
			keywordResource.putSiteKeywordByExternalReferenceCode(
				testGroup.getGroupId(), postKeyword.getExternalReferenceCode(),
				randomKeyword);

		Assert.assertEquals(postKeyword.getId(), putKeyword.getId());

		_assertAssetTagGroupRels(
			DepotConstants.TYPE_PROJECT, putKeyword, project.getId());
		_assertAssetTagGroupRels(
			DepotConstants.TYPE_SPACE, putKeyword,
			GroupConstants.ANY_PARENT_GROUP_ID);

		testGroup = originalTestGroup;
	}

	private void _testPutSiteKeywordByExternalReferenceCodeValidKeyword()
		throws Exception {

		String externalReferenceCode = StringUtil.toLowerCase(
			RandomTestUtil.randomString());

		Keyword keyword =
			testPutSiteKeywordByExternalReferenceCode_createKeyword();

		Keyword putKeyword =
			keywordResource.putSiteKeywordByExternalReferenceCode(
				keyword.getSiteId(), externalReferenceCode, keyword);

		Assert.assertEquals(
			externalReferenceCode, putKeyword.getExternalReferenceCode());
		assertValid(putKeyword);
	}

	private AssetLibrary _toAssetLibrary(Group group) {
		return new AssetLibrary() {
			{
				id = group.getGroupId();
				scopeKey = group.getGroupKey();
			}
		};
	}

	private Project _toProject(Group group) {
		return new Project() {
			{
				id = group.getGroupId();
				scopeKey = group.getGroupKey();
			}
		};
	}

	private Project _toProject(long groupId) {
		return new Project() {
			{
				id = groupId;
			}
		};
	}

	@DeleteAfterTestRun
	private AssetTag _assetTag;

	@Inject
	private AssetTagGroupRelLocalService _assetTagGroupRelLocalService;

	@DeleteAfterTestRun
	private User _cmsAdministratorUser;

	@DeleteAfterTestRun
	private User _cmsTagManagerUser;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject
	private GroupLocalService _groupLocalService;

	@DeleteAfterTestRun
	private User _regularUser;

	@Inject
	private RoleLocalService _roleLocalService;

	@DeleteAfterTestRun
	private User _spaceContentReviewerUser;

	@Inject
	private UserGroupRoleLocalService _userGroupRoleLocalService;

	@Inject
	private UserLocalService _userLocalService;

}