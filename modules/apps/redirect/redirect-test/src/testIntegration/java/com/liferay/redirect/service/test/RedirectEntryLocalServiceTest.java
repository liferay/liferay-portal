/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.redirect.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.LayoutFriendlyURLException;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.TransactionTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.DateUtil;
import com.liferay.portal.kernel.util.FriendlyURLNormalizer;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.redirect.constants.RedirectEntryConstants;
import com.liferay.redirect.exception.CircularRedirectEntryException;
import com.liferay.redirect.exception.DuplicateRedirectEntrySourceURLException;
import com.liferay.redirect.exception.RedirectEntryDestinationURLException;
import com.liferay.redirect.exception.RedirectEntryExpirationDateException;
import com.liferay.redirect.exception.RedirectEntrySourceURLException;
import com.liferay.redirect.exception.RedirectEntryTypeException;
import com.liferay.redirect.exception.RedirectEntryUserAgentException;
import com.liferay.redirect.exception.RequiredRedirectEntryDestinationURLException;
import com.liferay.redirect.exception.RequiredRedirectEntrySourceURLException;
import com.liferay.redirect.model.RedirectEntry;
import com.liferay.redirect.model.RedirectNotFoundEntry;
import com.liferay.redirect.service.RedirectEntryLocalService;
import com.liferay.redirect.service.RedirectNotFoundEntryLocalService;
import com.liferay.redirect.service.persistence.RedirectNotFoundEntryUtil;

import java.time.Instant;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Alejandro Tardín
 * @author Roberto Díaz
 */
@RunWith(Arquillian.class)
public class RedirectEntryLocalServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		UserTestUtil.setUser(TestPropsValues.getUser());

		_group = GroupTestUtil.addGroup();
	}

	@Test
	public void testAddRedirectEntryDeletesRedirectNotFoundEntry()
		throws Exception {

		_redirectNotFoundEntry =
			_redirectNotFoundEntryLocalService.addOrUpdateRedirectNotFoundEntry(
				_groupLocalService.getGroup(_group.getGroupId()), _URL_SOURCE);

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, false, _URL_SOURCE,
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		Assert.assertNull(
			TransactionTestUtil.invoke(
				RedirectNotFoundEntryUtil.getPersistence(),
				redirectNotFoundEntryPersistence ->
					redirectNotFoundEntryPersistence.fetchByG_U(
						_group.getGroupId(), _URL_SOURCE)));
	}

	@Test
	public void testAddRedirectEntryDoesNotFixAChainByDestinationURL()
		throws Exception {

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, false, _URL_SOURCE,
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		_chainedRedirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _appendGroupBaseURL(_URL_SOURCE), null,
			_URL_GROUP_BASE, false, _URL_ANOTHER_SOURCE, false,
			ServiceContextTestUtil.getServiceContext());

		Assert.assertEquals(
			_friendlyURLNormalizer.normalizeWithEncoding(_URL_ANOTHER_SOURCE),
			_chainedRedirectEntry.getSourceURL());

		Assert.assertEquals(
			_appendGroupBaseURL(_URL_SOURCE),
			_chainedRedirectEntry.getDestinationURL());
	}

	@Test
	public void testAddRedirectEntryDoesNotFixAChainBySourceURL()
		throws Exception {

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(),
			_appendGroupBaseURL(_URL_INTERMEDIATE_DESTINATION), null, false,
			_URL_SOURCE, RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		_chainedRedirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_FINAL_DESTINATION, null, _URL_GROUP_BASE,
			false, _URL_INTERMEDIATE_DESTINATION, false,
			ServiceContextTestUtil.getServiceContext());

		Assert.assertEquals(
			_friendlyURLNormalizer.normalizeWithEncoding(
				_URL_INTERMEDIATE_DESTINATION),
			_chainedRedirectEntry.getSourceURL());

		Assert.assertEquals(
			_URL_FINAL_DESTINATION, _chainedRedirectEntry.getDestinationURL());

		_redirectEntry = _redirectEntryLocalService.fetchRedirectEntry(
			_redirectEntry.getRedirectEntryId());

		Assert.assertEquals(
			_friendlyURLNormalizer.normalizeWithEncoding(_URL_SOURCE),
			_redirectEntry.getSourceURL());

		Assert.assertEquals(
			_appendGroupBaseURL(_URL_INTERMEDIATE_DESTINATION),
			_redirectEntry.getDestinationURL());
	}

	@Test
	public void testAddRedirectEntryDoesNotFixAPatternChain() throws Exception {
		String destinationURL = _appendGroupBaseURL(
			_friendlyURLNormalizer.normalizeWithEncoding(_URL_SOURCE));

		RedirectEntry redirectEntry =
			_redirectEntryLocalService.addRedirectEntry(
				_group.getGroupId(), destinationURL, null, false,
				RandomTestUtil.randomString(),
				RedirectEntryConstants.TYPE_PATTERN,
				RedirectEntryConstants.USER_AGENT_ALL,
				ServiceContextTestUtil.getServiceContext());

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, _URL_GROUP_BASE, false,
			_URL_SOURCE, true, ServiceContextTestUtil.getServiceContext());

		redirectEntry = _redirectEntryLocalService.getRedirectEntry(
			redirectEntry.getRedirectEntryId());

		Assert.assertEquals(destinationURL, redirectEntry.getDestinationURL());
	}

	@Test(expected = DuplicateRedirectEntrySourceURLException.class)
	public void testAddRedirectEntryFailsWhenDuplicateSourceURL()
		throws Exception {

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, false, _URL_SOURCE,
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		_redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, false, _URL_SOURCE,
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());
	}

	@Test(expected = DuplicateRedirectEntrySourceURLException.class)
	public void testAddRedirectEntryFailsWhenDuplicateSourceURLAndDifferentType()
		throws Exception {

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, true, _URL_SOURCE,
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		_redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, false, _URL_SOURCE,
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());
	}

	@Test(expected = DuplicateRedirectEntrySourceURLException.class)
	public void testAddRedirectEntryFailsWhenDuplicateSourceURLAndExpirationDate()
		throws Exception {

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, new Date(), true,
			_URL_SOURCE, RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		_redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, new Date(), false,
			_URL_SOURCE, RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());
	}

	@Test(expected = DuplicateRedirectEntrySourceURLException.class)
	public void testAddRedirectEntryFailsWhenDuplicateSourceURLDiffersUpperCaseLowerCase()
		throws Exception {

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _appendGroupBaseURL(_URL_DESTINATION), null,
			false, StringUtil.toUpperCase(_URL_SOURCE),
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, false,
			StringUtil.toLowerCase(_URL_SOURCE),
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());
	}

	@Test(
		expected = CircularRedirectEntryException.MustNotFormALoopWithAnotherRedirectEntry.class
	)
	public void testAddRedirectEntryFailsWhenRedirectLoop() throws Exception {
		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(),
			_appendGroupBaseURL(
				_friendlyURLNormalizer.normalizeWithEncoding(_URL_DESTINATION)),
			null, false, _URL_SOURCE, RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		_chainedRedirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(),
			_appendGroupBaseURL(
				_friendlyURLNormalizer.normalizeWithEncoding(_URL_SOURCE)),
			null, _URL_GROUP_BASE, false, _URL_DESTINATION, false,
			ServiceContextTestUtil.getServiceContext());
	}

	@Test(
		expected = CircularRedirectEntryException.MustNotFormALoopWithAnotherRedirectEntry.class
	)
	public void testAddRedirectEntryFailsWhenRedirectLoopSourceURLDiffersUpperCaseLowerCase()
		throws Exception {

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _appendGroupBaseURL(_URL_DESTINATION), null,
			false, StringUtil.toUpperCase(_URL_SOURCE),
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		_chainedRedirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(),
			_appendGroupBaseURL(StringUtil.toLowerCase(_URL_SOURCE)), null,
			_URL_GROUP_BASE, false, _URL_DESTINATION, false,
			ServiceContextTestUtil.getServiceContext());
	}

	@Test(
		expected = CircularRedirectEntryException.DestinationURLMustNotBeEqualToSourceURL.class
	)
	public void testAddRedirectEntryFailsWhenSameDestinationAndSourceURL()
		throws Exception {

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _appendGroupBaseURL(_URL_SOURCE), null,
			_URL_GROUP_BASE, false, _URL_SOURCE, false,
			ServiceContextTestUtil.getServiceContext());
	}

	@Test(expected = LayoutFriendlyURLException.class)
	public void testAddRedirectEntryFailsWhenSourceURLDoubleSlash()
		throws Exception {

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, false, "a//a",
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());
	}

	@Test(expected = LayoutFriendlyURLException.class)
	public void testAddRedirectEntryFailsWhenSourceURLEndSlash()
		throws Exception {

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, false, "a/",
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());
	}

	@Test(expected = LayoutFriendlyURLException.class)
	public void testAddRedirectEntryFailsWhenSourceURLFriendlyURLMapper()
		throws Exception {

		_redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), "http://www.liferay.com", null, false,
			"questions", RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	@Test(expected = LayoutFriendlyURLException.class)
	public void testAddRedirectEntryFailsWhenSourceURLLayoutFriendlyUrlKeywordsProperty()
		throws Exception {

		_redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), "http://www.liferay.com", null, false,
			"tunnel-web", RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	@Test(expected = RequiredRedirectEntrySourceURLException.class)
	public void testAddRedirectEntryFailsWhenSourceURLNull() throws Exception {
		_redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), "http://www.liferay.com", null, false,
			StringPool.BLANK, RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	@Test(expected = LayoutFriendlyURLException.class)
	public void testAddRedirectEntryFailsWhenSourceURLOneCharacterLong()
		throws Exception {

		_redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), "http://www.liferay.com", null, false, "a",
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	@Test(expected = LayoutFriendlyURLException.class)
	public void testAddRedirectEntryFailsWhenSourceURLPortalFriendlyURLSeparator()
		throws Exception {

		_redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), "http://www.liferay.com", null, false,
			"-/test", RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	@Test(expected = LayoutFriendlyURLException.class)
	public void testAddRedirectEntryFailsWhenSourceURLStartSlash()
		throws Exception {

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, false, "/a",
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());
	}

	@Test(expected = LayoutFriendlyURLException.class)
	public void testAddRedirectEntryFailsWhenSourceURLTooLong()
		throws Exception {

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, false,
			StringUtil.randomString(256), RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());
	}

	@Test(expected = LayoutFriendlyURLException.class)
	public void testAddRedirectEntryFailsWhenSourceURLURLSeparator()
		throws Exception {

		_redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), "http://www.liferay.com", null, false, "/b/",
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	@Test(expected = LayoutFriendlyURLException.class)
	public void testAddRedirectEntryFailsWhenSourceURLURLanguagePath()
		throws Exception {

		_redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), "http://www.liferay.com", null, false,
			"es/test", RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	@Test(
		expected = CircularRedirectEntryException.MustNotFormALoopWithAnotherRedirectEntry.class
	)
	public void testAddRedirectEntryFailsWhenUpdateChainedRedirectEntriesCausesARedirectLoop()
		throws Exception {

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(),
			_appendGroupBaseURL(
				_friendlyURLNormalizer.normalizeWithEncoding(
					_URL_INTERMEDIATE)),
			null, false, _URL_SOURCE, RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		_chainedRedirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(),
			_appendGroupBaseURL(
				_friendlyURLNormalizer.normalizeWithEncoding(_URL_SOURCE)),
			null, _URL_GROUP_BASE, false, _URL_DESTINATION, false,
			ServiceContextTestUtil.getServiceContext());

		_intermediateRedirectEntry =
			_redirectEntryLocalService.addRedirectEntry(
				_group.getGroupId(),
				_appendGroupBaseURL(
					_friendlyURLNormalizer.normalizeWithEncoding(
						_URL_DESTINATION)),
				null, _URL_GROUP_BASE, false, _URL_INTERMEDIATE, true,
				ServiceContextTestUtil.getServiceContext());
	}

	@Test(expected = RedirectEntryUserAgentException.class)
	public void testAddRedirectEntryFailsWhenUserAgentNotAll()
		throws Exception {

		_redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, false, _URL_SOURCE,
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_BOT,
			ServiceContextTestUtil.getServiceContext());
	}

	@Test
	public void testAddRedirectEntryFixesAChainByDestinationURL()
		throws Exception {

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, false, _URL_SOURCE,
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		_chainedRedirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(),
			_appendGroupBaseURL(
				_friendlyURLNormalizer.normalizeWithEncoding(_URL_SOURCE)),
			null, _URL_GROUP_BASE, false, _URL_ANOTHER_SOURCE, true,
			ServiceContextTestUtil.getServiceContext());

		Assert.assertEquals(
			_friendlyURLNormalizer.normalizeWithEncoding(_URL_ANOTHER_SOURCE),
			_chainedRedirectEntry.getSourceURL());

		Assert.assertEquals(
			_URL_DESTINATION, _chainedRedirectEntry.getDestinationURL());
	}

	@Test
	public void testAddRedirectEntryFixesAChainBySourceURL() throws Exception {
		String normalizedIntermediateDestinationURL =
			_friendlyURLNormalizer.normalizeWithEncoding(
				_URL_INTERMEDIATE_DESTINATION);

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(),
			_appendGroupBaseURL(normalizedIntermediateDestinationURL), null,
			false, _URL_SOURCE, RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		_chainedRedirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_FINAL_DESTINATION, null, _URL_GROUP_BASE,
			false, _URL_INTERMEDIATE_DESTINATION, true,
			ServiceContextTestUtil.getServiceContext());

		Assert.assertEquals(
			normalizedIntermediateDestinationURL,
			_chainedRedirectEntry.getSourceURL());

		Assert.assertEquals(
			_URL_FINAL_DESTINATION, _chainedRedirectEntry.getDestinationURL());

		_redirectEntry = _redirectEntryLocalService.fetchRedirectEntry(
			_redirectEntry.getRedirectEntryId());

		Assert.assertEquals(
			_friendlyURLNormalizer.normalizeWithEncoding(_URL_SOURCE),
			_redirectEntry.getSourceURL());

		Assert.assertEquals(
			_URL_FINAL_DESTINATION, _redirectEntry.getDestinationURL());
	}

	@Test
	public void testAddRedirectEntryNormalizesSourceURLOnce() throws Exception {
		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, _URL_GROUP_BASE, false,
			"über-mİch", false, ServiceContextTestUtil.getServiceContext());

		Assert.assertEquals(
			_friendlyURLNormalizer.normalizeWithEncoding("über-mİch"),
			_redirectEntry.getSourceURL());
	}

	@Test
	public void testAddRedirectEntryNormalizesSourceURLOnceWhenFixingAChainByDestinationURL()
		throws Exception {

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, false, _URL_SOURCE,
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		_chainedRedirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(),
			_appendGroupBaseURL(
				_friendlyURLNormalizer.normalizeWithEncoding(_URL_SOURCE)),
			null, _URL_GROUP_BASE, false, "über-mİch", true,
			ServiceContextTestUtil.getServiceContext());

		Assert.assertEquals(
			_URL_DESTINATION, _chainedRedirectEntry.getDestinationURL());
		Assert.assertEquals(
			_friendlyURLNormalizer.normalizeWithEncoding("über-mİch"),
			_chainedRedirectEntry.getSourceURL());
	}

	@Test
	public void testAddRedirectEntryNormalizesSourceURLOnceWhenFixingAChainBySourceURL()
		throws Exception {

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(),
			_appendGroupBaseURL(
				_friendlyURLNormalizer.normalizeWithEncoding(
					_URL_INTERMEDIATE_DESTINATION)),
			null, false, "über-mİch", RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		_chainedRedirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_FINAL_DESTINATION, null, _URL_GROUP_BASE,
			false, _URL_INTERMEDIATE_DESTINATION, true,
			ServiceContextTestUtil.getServiceContext());

		_redirectEntry = _redirectEntryLocalService.fetchRedirectEntry(
			_redirectEntry.getRedirectEntryId());

		Assert.assertEquals(
			_URL_FINAL_DESTINATION, _redirectEntry.getDestinationURL());
		Assert.assertEquals(
			_friendlyURLNormalizer.normalizeWithEncoding("über-mİch"),
			_redirectEntry.getSourceURL());
	}

	@Test
	public void testAddRedirectEntryNotNormalizedSourceURL() throws Exception {
		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, false, "attaché",
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		Assert.assertEquals(
			_friendlyURLNormalizer.normalizeWithEncoding("attaché"),
			_redirectEntry.getSourceURL());
	}

	@Test
	public void testAddRedirectEntryWithTwoStepRedirectLoop() throws Exception {
		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _appendGroupBaseURL(_URL_INTERMEDIATE), null,
			false, _URL_SOURCE, RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		_chainedRedirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _appendGroupBaseURL(_URL_SOURCE), null,
			_URL_GROUP_BASE, false, _URL_DESTINATION, false,
			ServiceContextTestUtil.getServiceContext());

		_intermediateRedirectEntry =
			_redirectEntryLocalService.addRedirectEntry(
				_group.getGroupId(), _appendGroupBaseURL(_URL_DESTINATION),
				null, _URL_GROUP_BASE, false, _URL_INTERMEDIATE, false,
				ServiceContextTestUtil.getServiceContext());

		_redirectEntry = _redirectEntryLocalService.fetchRedirectEntry(
			_redirectEntry.getRedirectEntryId());

		Assert.assertEquals(
			_friendlyURLNormalizer.normalizeWithEncoding(_URL_SOURCE),
			_redirectEntry.getSourceURL());

		Assert.assertEquals(
			_appendGroupBaseURL(_URL_INTERMEDIATE),
			_redirectEntry.getDestinationURL());

		_chainedRedirectEntry = _redirectEntryLocalService.fetchRedirectEntry(
			_chainedRedirectEntry.getRedirectEntryId());

		Assert.assertEquals(
			_friendlyURLNormalizer.normalizeWithEncoding(_URL_DESTINATION),
			_chainedRedirectEntry.getSourceURL());

		Assert.assertEquals(
			_appendGroupBaseURL(_URL_SOURCE),
			_chainedRedirectEntry.getDestinationURL());

		Assert.assertEquals(
			_friendlyURLNormalizer.normalizeWithEncoding(_URL_INTERMEDIATE),
			_intermediateRedirectEntry.getSourceURL());

		Assert.assertEquals(
			_appendGroupBaseURL(_URL_DESTINATION),
			_intermediateRedirectEntry.getDestinationURL());
	}

	@Test
	public void testAddRedirectEntryWithTypePattern() throws Exception {
		RedirectEntry redirectEntry1 = _addPatternRedirectEntry(
			"/blog/(.*)", RedirectEntryConstants.USER_AGENT_ALL);

		Assert.assertEquals(0, redirectEntry1.getPriority());
		Assert.assertEquals("^blog/(.*)", redirectEntry1.getSourceURL());
		Assert.assertEquals(
			RedirectEntryConstants.TYPE_PATTERN, redirectEntry1.getType());
		Assert.assertEquals(
			RedirectEntryConstants.USER_AGENT_ALL,
			redirectEntry1.getUserAgent());

		RedirectEntry redirectEntry2 = _addPatternRedirectEntry(
			"^blog/(.*)", RedirectEntryConstants.USER_AGENT_BOT);

		Assert.assertEquals(1, redirectEntry2.getPriority());
		Assert.assertEquals("^blog/(.*)", redirectEntry2.getSourceURL());

		AssertUtils.assertFailure(
			DuplicateRedirectEntrySourceURLException.class, null,
			() -> _addPatternRedirectEntry(
				"^/blog/(.*)", RedirectEntryConstants.USER_AGENT_ALL));
		AssertUtils.assertFailure(
			DuplicateRedirectEntrySourceURLException.class, null,
			() -> _addPatternRedirectEntry(
				"blog/(.*)", RedirectEntryConstants.USER_AGENT_ALL));
		AssertUtils.assertFailure(
			RedirectEntryDestinationURLException.MustNotExceedMaximumLength.
				class,
			"Destination URL must not have more than 4000 characters",
			() -> _redirectEntryLocalService.addRedirectEntry(
				_group.getGroupId(), RandomTestUtil.randomString(4001), null,
				false, RandomTestUtil.randomString(),
				RedirectEntryConstants.TYPE_PATTERN,
				RedirectEntryConstants.USER_AGENT_ALL,
				ServiceContextTestUtil.getServiceContext()));

		Instant instant = Instant.now();

		Date expirationDate = Date.from(instant.minusSeconds(3600));

		AssertUtils.assertFailure(
			RedirectEntryExpirationDateException.class,
			"Expiration date " + expirationDate + " is in the past",
			() -> _redirectEntryLocalService.addRedirectEntry(
				_group.getGroupId(), _URL_DESTINATION, expirationDate, false,
				RandomTestUtil.randomString(),
				RedirectEntryConstants.TYPE_PATTERN,
				RedirectEntryConstants.USER_AGENT_ALL,
				ServiceContextTestUtil.getServiceContext()));

		AssertUtils.assertFailure(
			RedirectEntrySourceURLException.MustBeValidPattern.class,
			"Source URL \"^blog/(\" must be a valid regular expression",
			() -> _addPatternRedirectEntry(
				"blog/(", RedirectEntryConstants.USER_AGENT_ALL));
		AssertUtils.assertFailure(
			RedirectEntrySourceURLException.MustNotExceedMaximumLength.class,
			"Source URL must not have more than 4000 characters",
			() -> _addPatternRedirectEntry(
				RandomTestUtil.randomString(4000),
				RedirectEntryConstants.USER_AGENT_ALL));
		AssertUtils.assertFailure(
			RedirectEntryTypeException.class, "Invalid type 2",
			() -> _redirectEntryLocalService.addRedirectEntry(
				_group.getGroupId(), _URL_DESTINATION, null, false,
				RandomTestUtil.randomString(), 2,
				RedirectEntryConstants.USER_AGENT_ALL,
				ServiceContextTestUtil.getServiceContext()));

		String userAgent = RandomTestUtil.randomString();

		AssertUtils.assertFailure(
			RedirectEntryUserAgentException.class,
			"Invalid user agent \"" + userAgent + "\"",
			() -> _addPatternRedirectEntry(
				RandomTestUtil.randomString(), userAgent));

		AssertUtils.assertFailure(
			RequiredRedirectEntryDestinationURLException.class, null,
			() -> _redirectEntryLocalService.addRedirectEntry(
				_group.getGroupId(), StringPool.BLANK, null, false,
				RandomTestUtil.randomString(),
				RedirectEntryConstants.TYPE_PATTERN,
				RedirectEntryConstants.USER_AGENT_ALL,
				ServiceContextTestUtil.getServiceContext()));
		AssertUtils.assertFailure(
			RequiredRedirectEntrySourceURLException.class, null,
			() -> _addPatternRedirectEntry(
				StringPool.BLANK, RedirectEntryConstants.USER_AGENT_ALL));

		Assert.assertEquals(
			2,
			_redirectEntryLocalService.getRedirectEntriesCount(
				_group.getGroupId(), RedirectEntryConstants.TYPE_PATTERN));
	}

	@Test
	public void testFetchExpiredRedirectEntry() throws Exception {
		Instant instant = Instant.now();

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION,
			Date.from(instant.minusSeconds(3600)), false, _URL_SOURCE,
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		Assert.assertNull(
			_redirectEntryLocalService.fetchRedirectEntry(
				_group.getGroupId(), _URL_SOURCE));
	}

	@Test
	public void testFetchNotExpiredRedirectEntry() throws Exception {
		Instant instant = Instant.now();

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION,
			Date.from(instant.plusSeconds(3600)), false, _URL_SOURCE,
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		Assert.assertEquals(
			_redirectEntry,
			_redirectEntryLocalService.fetchRedirectEntry(
				_group.getGroupId(),
				_friendlyURLNormalizer.normalizeWithEncoding(_URL_SOURCE)));
	}

	@Test
	public void testFetchRedirectEntry() throws Exception {
		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, false, _URL_SOURCE,
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		Assert.assertEquals(
			_redirectEntry,
			_redirectEntryLocalService.fetchRedirectEntry(
				_group.getGroupId(),
				_friendlyURLNormalizer.normalizeWithEncoding(_URL_SOURCE)));

		RedirectEntry redirectEntry = _addPatternRedirectEntry(
			RandomTestUtil.randomString(),
			RedirectEntryConstants.USER_AGENT_ALL);

		Assert.assertNull(
			_redirectEntryLocalService.fetchRedirectEntry(
				_group.getGroupId(), redirectEntry.getSourceURL()));
	}

	@Test
	public void testFetchRedirectEntryDoesNotUpdateTheLastOccurrenceDate()
		throws Exception {

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, false, _URL_SOURCE,
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		Assert.assertNull(_redirectEntry.getLastOccurrenceDate());

		_redirectEntry = _redirectEntryLocalService.fetchRedirectEntry(
			_group.getGroupId(),
			_friendlyURLNormalizer.normalizeWithEncoding(_URL_SOURCE));

		Assert.assertNull(_redirectEntry.getLastOccurrenceDate());
	}

	@Test
	public void testFetchRedirectEntryUpdatesTheLastOccurrenceDate()
		throws Exception {

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, false, _URL_SOURCE,
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		Assert.assertNull(_redirectEntry.getLastOccurrenceDate());

		_redirectEntry = _redirectEntryLocalService.fetchRedirectEntry(
			_group.getGroupId(),
			_friendlyURLNormalizer.normalizeWithEncoding(_URL_SOURCE), true);

		Date lastOccurrenceDate = _redirectEntry.getLastOccurrenceDate();

		Assert.assertTrue(lastOccurrenceDate.before(DateUtil.newDate()));
	}

	@Test
	public void testFetchRedirectEntryUpdatesTheLastOccurrenceDateOnceADay()
		throws Exception {

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, false, _URL_SOURCE,
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		Assert.assertNull(_redirectEntry.getLastOccurrenceDate());

		_redirectEntry = _redirectEntryLocalService.fetchRedirectEntry(
			_group.getGroupId(),
			_friendlyURLNormalizer.normalizeWithEncoding(_URL_SOURCE), true);

		Date lastOccurrenceDate = _redirectEntry.getLastOccurrenceDate();

		_redirectEntry = _redirectEntryLocalService.fetchRedirectEntry(
			_group.getGroupId(),
			_friendlyURLNormalizer.normalizeWithEncoding(_URL_SOURCE), true);

		Assert.assertTrue(
			DateUtil.equals(
				lastOccurrenceDate, _redirectEntry.getLastOccurrenceDate()));
	}

	@Test
	public void testGetRedirectEntriesCount() throws Exception {
		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, false, _URL_SOURCE,
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		_addPatternRedirectEntry(
			RandomTestUtil.randomString(),
			RedirectEntryConstants.USER_AGENT_ALL);

		Assert.assertEquals(
			2,
			_redirectEntryLocalService.getRedirectEntriesCount(
				_group.getGroupId()));
	}

	@Test
	public void testGetRedirectEntriesIgnoresPatterns() throws Exception {
		_redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _appendGroupBaseURL(_URL_SOURCE), null, false,
			RandomTestUtil.randomString(), RedirectEntryConstants.TYPE_PATTERN,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		Assert.assertEquals(
			Collections.emptyList(),
			_redirectEntryLocalService.getRedirectEntries(
				_group.getGroupId(), _appendGroupBaseURL(_URL_SOURCE)));
	}

	@Test
	public void testUpdatePriority() throws Exception {
		RedirectEntry redirectEntry1 = _addPatternRedirectEntry(
			RandomTestUtil.randomString(),
			RedirectEntryConstants.USER_AGENT_ALL);
		RedirectEntry redirectEntry2 = _addPatternRedirectEntry(
			RandomTestUtil.randomString(),
			RedirectEntryConstants.USER_AGENT_ALL);
		RedirectEntry redirectEntry3 = _addPatternRedirectEntry(
			RandomTestUtil.randomString(),
			RedirectEntryConstants.USER_AGENT_ALL);
		RedirectEntry redirectEntry4 = _addPatternRedirectEntry(
			RandomTestUtil.randomString(),
			RedirectEntryConstants.USER_AGENT_ALL);

		_redirectEntryLocalService.updatePriority(
			redirectEntry3.getRedirectEntryId(), 0);

		_assertPatternRedirectEntries(
			redirectEntry3, redirectEntry1, redirectEntry2, redirectEntry4);

		_redirectEntryLocalService.updatePriority(
			redirectEntry3.getRedirectEntryId(), Integer.MAX_VALUE);

		_assertPatternRedirectEntries(
			redirectEntry1, redirectEntry2, redirectEntry4, redirectEntry3);

		_redirectEntryLocalService.updatePriority(
			redirectEntry2.getRedirectEntryId(), 0);

		_assertPatternRedirectEntries(
			redirectEntry2, redirectEntry1, redirectEntry4, redirectEntry3);

		_redirectEntryLocalService.updatePriority(
			redirectEntry1.getRedirectEntryId(), 2);

		_assertPatternRedirectEntries(
			redirectEntry2, redirectEntry4, redirectEntry1, redirectEntry3);

		_redirectEntryLocalService.deleteRedirectEntry(redirectEntry4);

		_assertPatternRedirectEntries(
			redirectEntry2, redirectEntry1, redirectEntry3);

		RedirectEntry redirectEntry5 = _addPatternRedirectEntry(
			RandomTestUtil.randomString(),
			RedirectEntryConstants.USER_AGENT_ALL);

		_assertPatternRedirectEntries(
			redirectEntry2, redirectEntry1, redirectEntry3, redirectEntry5);

		_redirectEntryLocalService.deleteRedirectEntry(redirectEntry2);

		_assertPatternRedirectEntries(
			redirectEntry1, redirectEntry3, redirectEntry5);

		RedirectEntry redirectEntry6 =
			_redirectEntryLocalService.addRedirectEntry(
				_group.getGroupId(), _URL_DESTINATION, null, false, _URL_SOURCE,
				RedirectEntryConstants.TYPE_ALIAS,
				RedirectEntryConstants.USER_AGENT_ALL,
				ServiceContextTestUtil.getServiceContext());

		AssertUtils.assertFailure(
			RedirectEntryTypeException.class,
			"Redirect entry " + redirectEntry6.getRedirectEntryId() +
				" is not a pattern",
			() -> _redirectEntryLocalService.updatePriority(
				redirectEntry6.getRedirectEntryId(),
				RandomTestUtil.randomInt()));
	}

	@Test
	public void testUpdateRedirectEntryDoesNotFixAChainByDestinationURL()
		throws Exception {

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, false, _URL_SOURCE,
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		_chainedRedirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _appendGroupBaseURL(_URL_SOURCE), null,
			_URL_GROUP_BASE, false, _URL_ANOTHER_SOURCE, false,
			ServiceContextTestUtil.getServiceContext());

		_chainedRedirectEntry = _redirectEntryLocalService.updateRedirectEntry(
			_chainedRedirectEntry.getRedirectEntryId(),
			_appendGroupBaseURL(_URL_SOURCE), null, _URL_GROUP_BASE, false,
			_URL_ANOTHER_SOURCE, false);

		Assert.assertEquals(
			_friendlyURLNormalizer.normalizeWithEncoding(_URL_ANOTHER_SOURCE),
			_chainedRedirectEntry.getSourceURL());

		Assert.assertEquals(
			_appendGroupBaseURL(_URL_SOURCE),
			_chainedRedirectEntry.getDestinationURL());
	}

	@Test
	public void testUpdateRedirectEntryDoesNotFixAChainBySourceURL()
		throws Exception {

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(),
			_appendGroupBaseURL(_URL_INTERMEDIATE_DESTINATION), null, false,
			_URL_SOURCE, RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		_chainedRedirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_FINAL_DESTINATION, null, _URL_GROUP_BASE,
			false, _URL_INTERMEDIATE_DESTINATION, false,
			ServiceContextTestUtil.getServiceContext());

		_chainedRedirectEntry = _redirectEntryLocalService.updateRedirectEntry(
			_chainedRedirectEntry.getRedirectEntryId(), _URL_FINAL_DESTINATION,
			null, _URL_GROUP_BASE, false, _URL_INTERMEDIATE_DESTINATION, false);

		Assert.assertEquals(
			_friendlyURLNormalizer.normalizeWithEncoding(
				_URL_INTERMEDIATE_DESTINATION),
			_chainedRedirectEntry.getSourceURL());

		Assert.assertEquals(
			_URL_FINAL_DESTINATION, _chainedRedirectEntry.getDestinationURL());

		_redirectEntry = _redirectEntryLocalService.fetchRedirectEntry(
			_redirectEntry.getRedirectEntryId());

		Assert.assertEquals(
			_friendlyURLNormalizer.normalizeWithEncoding(_URL_SOURCE),
			_redirectEntry.getSourceURL());

		Assert.assertEquals(
			_appendGroupBaseURL(_URL_INTERMEDIATE_DESTINATION),
			_redirectEntry.getDestinationURL());
	}

	@Test(
		expected = CircularRedirectEntryException.DestinationURLMustNotBeEqualToSourceURL.class
	)
	public void testUpdateRedirectEntryFailsWhenSameDestinationAndSourceURL()
		throws Exception {

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _appendGroupBaseURL(_URL_DESTINATION), null,
			_URL_GROUP_BASE, false, _URL_SOURCE, false,
			ServiceContextTestUtil.getServiceContext());

		Assert.assertEquals(
			_friendlyURLNormalizer.normalizeWithEncoding(_URL_SOURCE),
			_redirectEntry.getSourceURL());
		Assert.assertEquals(
			_appendGroupBaseURL(_URL_DESTINATION),
			_redirectEntry.getDestinationURL());

		_redirectEntry = _redirectEntryLocalService.updateRedirectEntry(
			_redirectEntry.getRedirectEntryId(),
			_appendGroupBaseURL(_URL_SOURCE), null, _URL_GROUP_BASE, false,
			_URL_SOURCE, false);
	}

	@Test(expected = RedirectEntryUserAgentException.class)
	public void testUpdateRedirectEntryFailsWhenUserAgentNotAll()
		throws Exception {

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, false, _URL_SOURCE,
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		_redirectEntryLocalService.updateRedirectEntry(
			_redirectEntry.getRedirectEntryId(), _URL_DESTINATION, null, false,
			_URL_SOURCE, RedirectEntryConstants.USER_AGENT_BOT);
	}

	@Test
	public void testUpdateRedirectEntryFixesAChainByDestinationURL()
		throws Exception {

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, false, _URL_SOURCE,
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		String groupSourceURL = _appendGroupBaseURL(
			_friendlyURLNormalizer.normalizeWithEncoding(_URL_SOURCE));

		_chainedRedirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), groupSourceURL, null, _URL_GROUP_BASE, false,
			_URL_ANOTHER_SOURCE, false,
			ServiceContextTestUtil.getServiceContext());

		_chainedRedirectEntry = _redirectEntryLocalService.updateRedirectEntry(
			_chainedRedirectEntry.getRedirectEntryId(), groupSourceURL, null,
			_URL_GROUP_BASE, false, _URL_ANOTHER_SOURCE, true);

		Assert.assertEquals(
			_friendlyURLNormalizer.normalizeWithEncoding(_URL_ANOTHER_SOURCE),
			_chainedRedirectEntry.getSourceURL());

		Assert.assertEquals(
			_URL_DESTINATION, _chainedRedirectEntry.getDestinationURL());
	}

	@Test
	public void testUpdateRedirectEntryFixesAChainBySourceURL()
		throws Exception {

		String normalizedIntermediateDestinationURL =
			_friendlyURLNormalizer.normalizeWithEncoding(
				_URL_INTERMEDIATE_DESTINATION);

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(),
			_appendGroupBaseURL(normalizedIntermediateDestinationURL), null,
			false, _URL_SOURCE, RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		_chainedRedirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_FINAL_DESTINATION, null, _URL_GROUP_BASE,
			false, _URL_INTERMEDIATE_DESTINATION, false,
			ServiceContextTestUtil.getServiceContext());

		_chainedRedirectEntry = _redirectEntryLocalService.updateRedirectEntry(
			_chainedRedirectEntry.getRedirectEntryId(), _URL_FINAL_DESTINATION,
			null, _URL_GROUP_BASE, false, _URL_INTERMEDIATE_DESTINATION, true);

		Assert.assertEquals(
			normalizedIntermediateDestinationURL,
			_chainedRedirectEntry.getSourceURL());

		Assert.assertEquals(
			_URL_FINAL_DESTINATION, _chainedRedirectEntry.getDestinationURL());

		_redirectEntry = _redirectEntryLocalService.fetchRedirectEntry(
			_redirectEntry.getRedirectEntryId());

		Assert.assertEquals(
			_friendlyURLNormalizer.normalizeWithEncoding(_URL_SOURCE),
			_redirectEntry.getSourceURL());

		Assert.assertEquals(
			_URL_FINAL_DESTINATION, _redirectEntry.getDestinationURL());
	}

	@Test
	public void testUpdateRedirectEntryNormalizedSourceURL() throws Exception {
		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, false, _URL_SOURCE,
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		_redirectEntry = _redirectEntryLocalService.updateRedirectEntry(
			_redirectEntry.getRedirectEntryId(), _URL_DESTINATION, null, false,
			"attaché", RedirectEntryConstants.USER_AGENT_ALL);

		Assert.assertEquals(
			_friendlyURLNormalizer.normalizeWithEncoding("attaché"),
			_redirectEntry.getSourceURL());
	}

	@Test
	public void testUpdateRedirectEntryNormalizesSourceURLOnce()
		throws Exception {

		_redirectEntry = _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, _URL_GROUP_BASE, false,
			_URL_SOURCE, false, ServiceContextTestUtil.getServiceContext());

		_redirectEntry = _redirectEntryLocalService.updateRedirectEntry(
			_redirectEntry.getRedirectEntryId(), _URL_DESTINATION, null,
			_URL_GROUP_BASE, false, "über-mİch", false);

		Assert.assertEquals(
			_friendlyURLNormalizer.normalizeWithEncoding("über-mİch"),
			_redirectEntry.getSourceURL());
	}

	@Test
	public void testUpdateRedirectEntryWithTypePattern() throws Exception {
		RedirectEntry redirectEntry1 = _addPatternRedirectEntry(
			RandomTestUtil.randomString(),
			RedirectEntryConstants.USER_AGENT_ALL);

		Instant instant = Instant.now();

		Date expirationDate = Date.from(instant.minusSeconds(3600));

		redirectEntry1 = _redirectEntryLocalService.updateRedirectEntry(
			redirectEntry1.getRedirectEntryId(), "/c/$1", expirationDate, true,
			"/c/(.*)", RedirectEntryConstants.USER_AGENT_HUMAN);

		Assert.assertEquals("/c/$1", redirectEntry1.getDestinationURL());
		Assert.assertEquals(expirationDate, redirectEntry1.getExpirationDate());
		Assert.assertTrue(redirectEntry1.isPermanent());
		Assert.assertEquals(0, redirectEntry1.getPriority());
		Assert.assertEquals("^c/(.*)", redirectEntry1.getSourceURL());
		Assert.assertEquals(
			RedirectEntryConstants.USER_AGENT_HUMAN,
			redirectEntry1.getUserAgent());

		_redirectEntryLocalService.updateRedirectEntry(
			redirectEntry1.getRedirectEntryId(), _URL_DESTINATION, null, false,
			"^c/(.*)", RedirectEntryConstants.USER_AGENT_HUMAN);

		RedirectEntry redirectEntry2 = _addPatternRedirectEntry(
			RandomTestUtil.randomString(),
			RedirectEntryConstants.USER_AGENT_ALL);

		long redirectEntryId = redirectEntry2.getRedirectEntryId();

		AssertUtils.assertFailure(
			DuplicateRedirectEntrySourceURLException.class, null,
			() -> _redirectEntryLocalService.updateRedirectEntry(
				redirectEntryId, _URL_DESTINATION, null, false, "c/(.*)",
				RedirectEntryConstants.USER_AGENT_HUMAN));
		AssertUtils.assertFailure(
			RedirectEntrySourceURLException.MustBeValidPattern.class,
			"Source URL \"^b(\" must be a valid regular expression",
			() -> _redirectEntryLocalService.updateRedirectEntry(
				redirectEntryId, _URL_DESTINATION, null, false, "b(",
				RedirectEntryConstants.USER_AGENT_ALL));
		AssertUtils.assertFailure(
			RedirectEntryTypeException.class,
			"Redirect entry " + redirectEntryId + " is not an alias",
			() -> _redirectEntryLocalService.updateRedirectEntry(
				redirectEntryId, _URL_DESTINATION, null, _URL_GROUP_BASE, false,
				_URL_SOURCE, false));
	}

	private RedirectEntry _addPatternRedirectEntry(
			String sourceURL, String userAgent)
		throws Exception {

		return _redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), _URL_DESTINATION, null, false, sourceURL,
			RedirectEntryConstants.TYPE_PATTERN, userAgent,
			ServiceContextTestUtil.getServiceContext());
	}

	private String _appendGroupBaseURL(String url) {
		return _URL_GROUP_BASE + StringPool.SLASH + url;
	}

	private void _assertPatternRedirectEntries(
		RedirectEntry... expectedRedirectEntries) {

		List<RedirectEntry> redirectEntries =
			_redirectEntryLocalService.getRedirectEntries(
				_group.getGroupId(), RedirectEntryConstants.TYPE_PATTERN,
				QueryUtil.ALL_POS, QueryUtil.ALL_POS);

		Assert.assertEquals(
			Arrays.asList(expectedRedirectEntries), redirectEntries);

		for (int i = 0; i < redirectEntries.size(); i++) {
			RedirectEntry redirectEntry = redirectEntries.get(i);

			Assert.assertEquals(i, redirectEntry.getPriority());
		}
	}

	private static final String _URL_ANOTHER_SOURCE =
		RandomTestUtil.randomString();

	private static final String _URL_DESTINATION =
		RandomTestUtil.randomString();

	private static final String _URL_FINAL_DESTINATION =
		RandomTestUtil.randomString();

	private static final String _URL_GROUP_BASE = RandomTestUtil.randomString();

	private static final String _URL_INTERMEDIATE =
		RandomTestUtil.randomString();

	private static final String _URL_INTERMEDIATE_DESTINATION =
		RandomTestUtil.randomString();

	private static final String _URL_SOURCE = RandomTestUtil.randomString();

	@DeleteAfterTestRun
	private RedirectEntry _chainedRedirectEntry;

	@Inject
	private FriendlyURLNormalizer _friendlyURLNormalizer;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private GroupLocalService _groupLocalService;

	@DeleteAfterTestRun
	private RedirectEntry _intermediateRedirectEntry;

	@DeleteAfterTestRun
	private RedirectEntry _redirectEntry;

	@Inject
	private RedirectEntryLocalService _redirectEntryLocalService;

	@DeleteAfterTestRun
	private RedirectNotFoundEntry _redirectNotFoundEntry;

	@Inject
	private RedirectNotFoundEntryLocalService
		_redirectNotFoundEntryLocalService;

}