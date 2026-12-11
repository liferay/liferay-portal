/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.blogs.internal.linkback;

import com.liferay.blogs.linkback.LinkbackConsumer;
import com.liferay.portal.kernel.comment.CommentManager;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.InetAddressUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.io.IOException;

import java.net.InetAddress;

import org.junit.After;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author André de Oliveira
 */
public class LinkbackConsumerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		_linkbackConsumer = new LinkbackConsumerImpl();

		ReflectionTestUtil.setFieldValue(
			_linkbackConsumer, "_commentManager", _commentManager);
		ReflectionTestUtil.setFieldValue(_linkbackConsumer, "_http", _http);
	}

	@After
	public void tearDown() {
		_inetAddressUtilMockedStatic.close();
	}

	@Test
	public void testDeleteCommentIfBlogEntryURLNotInReferrer()
		throws Exception {

		String url = "http://" + RandomTestUtil.randomString();

		Mockito.when(
			_http.URLtoString(_matchOptions(url))
		).thenReturn(
			RandomTestUtil.randomString()
		);

		long commentId = RandomTestUtil.randomLong();

		_linkbackConsumer.addNewTrackback(
			commentId, url, RandomTestUtil.randomString());

		_linkbackConsumer.verifyNewTrackbacks();

		Mockito.verify(
			_commentManager
		).deleteComment(
			commentId
		);

		Mockito.verify(
			_http
		).URLtoString(
			_matchOptions(url)
		);
	}

	@Test
	public void testDeleteCommentIfReferrerIsUnreachable() throws Exception {
		String url = "http://" + RandomTestUtil.randomString();

		Mockito.doThrow(
			IOException.class
		).when(
			_http
		).URLtoString(
			_matchOptions(url)
		);

		long commentId = RandomTestUtil.randomLong();

		_linkbackConsumer.addNewTrackback(
			commentId, url, RandomTestUtil.randomString());

		_linkbackConsumer.verifyNewTrackbacks();

		Mockito.verify(
			_commentManager
		).deleteComment(
			commentId
		);

		Mockito.verify(
			_http
		).URLtoString(
			_matchOptions(url)
		);
	}

	@Test
	public void testDeleteCommentIfURLIsNotAllowed() throws Exception {
		String localHost = RandomTestUtil.randomString();

		InetAddress localInetAddress = Mockito.mock(InetAddress.class);

		_inetAddressUtilMockedStatic.when(
			() -> InetAddressUtil.getInetAddressByName(localHost)
		).thenReturn(
			localInetAddress
		);

		_inetAddressUtilMockedStatic.when(
			() -> InetAddressUtil.isLocalInetAddress(localInetAddress)
		).thenReturn(
			true
		);

		long commentId = RandomTestUtil.randomLong();

		_linkbackConsumer.addNewTrackback(
			commentId, "http://" + localHost, RandomTestUtil.randomString());

		_linkbackConsumer.addNewTrackback(
			commentId, RandomTestUtil.randomString(),
			RandomTestUtil.randomString());

		_linkbackConsumer.addNewTrackback(
			commentId, "ftp://" + RandomTestUtil.randomString(),
			RandomTestUtil.randomString());

		_linkbackConsumer.verifyNewTrackbacks();

		Mockito.verify(
			_commentManager, Mockito.times(3)
		).deleteComment(
			commentId
		);

		Mockito.verifyNoInteractions(_http);
	}

	@Test
	public void testPreserveCommentIfBlogEntryURLIsInReferrer()
		throws Exception {

		String url = "http://" + RandomTestUtil.randomString();

		Mockito.when(
			_http.URLtoString(_matchOptions(url))
		).thenReturn(
			"__URLtoString_containing_**entryUrl**__"
		);

		_linkbackConsumer.addNewTrackback(
			RandomTestUtil.randomLong(), url, "**entryUrl**");

		_linkbackConsumer.verifyNewTrackbacks();

		Mockito.verifyNoInteractions(_commentManager);

		Mockito.verify(
			_http
		).URLtoString(
			_matchOptions(url)
		);
	}

	private Http.Options _matchOptions(String url) {
		return Mockito.argThat(
			options ->
				(options != null) && !options.isFollowRedirects() &&
				url.equals(options.getLocation()));
	}

	private final CommentManager _commentManager = Mockito.mock(
		CommentManager.class);
	private final Http _http = Mockito.mock(Http.class);
	private final MockedStatic<InetAddressUtil> _inetAddressUtilMockedStatic =
		Mockito.mockStatic(InetAddressUtil.class);
	private LinkbackConsumer _linkbackConsumer;

}