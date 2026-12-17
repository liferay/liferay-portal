/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.akismet.internal.client;

import com.liferay.akismet.model.AkismetEntry;
import com.liferay.akismet.service.AkismetEntryLocalService;
import com.liferay.message.boards.model.MBMessage;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.security.key.secret.SecretResolver;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

/**
 * @author Jorge Avalos
 */
public class AkismetClientImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		_akismetClientImpl.activate(
			HashMapBuilder.<String, Object>put(
				"akismetApiKey", _AKISMET_API_KEY
			).put(
				"messageBoardsEnabled", true
			).build());

		ReflectionTestUtil.setFieldValue(
			_akismetClientImpl, "_akismetEntryLocalService",
			Mockito.mock(
				AkismetEntryLocalService.class, Mockito.RETURNS_MOCKS));

		ReflectionTestUtil.setFieldValue(
			_akismetClientImpl, "_companyLocalService",
			Mockito.mock(CompanyLocalService.class, Mockito.RETURNS_MOCKS));

		Mockito.when(
			_http.URLtoString(Mockito.any(Http.Options.class))
		).thenReturn(
			"valid"
		);

		ReflectionTestUtil.setFieldValue(_akismetClientImpl, "_http", _http);

		ReflectionTestUtil.setFieldValue(
			_akismetClientImpl, "_portal", Mockito.mock(Portal.class));

		SecretResolver secretResolver = Mockito.mock(SecretResolver.class);

		Mockito.when(
			secretResolver.resolve(Mockito.anyLong(), Mockito.anyString())
		).thenAnswer(
			invocation -> invocation.getArgument(1)
		);

		ReflectionTestUtil.setFieldValue(
			_akismetClientImpl, "_secretResolver", secretResolver);

		ReflectionTestUtil.setFieldValue(
			_akismetClientImpl, "_userLocalService",
			Mockito.mock(UserLocalService.class, Mockito.RETURNS_MOCKS));
	}

	@Test
	public void testIsSpam() throws Exception {
		_akismetClientImpl.isSpam(
			RandomTestUtil.randomLong(), RandomTestUtil.randomString(),
			Mockito.mock(AkismetEntry.class));

		_assertURLtoString(
			"https://" + _AKISMET_API_KEY +
				".rest.akismet.com/1.1/comment-check");
	}

	@Test
	public void testSubmitHam() throws Exception {
		_akismetClientImpl.submitHam(Mockito.mock(MBMessage.class));

		_assertURLtoString(
			"https://" + _AKISMET_API_KEY + ".rest.akismet.com/1.1/submit-ham");
	}

	@Test
	public void testSubmitSpam() throws Exception {
		_akismetClientImpl.submitSpam(Mockito.mock(MBMessage.class));

		_assertURLtoString(
			"https://" + _AKISMET_API_KEY + ".rest.akismet.com/1.1/submit-spam",
			"https://rest.akismet.com/1.1/verify-key");
	}

	private void _assertURLtoString(String... locations) throws Exception {
		ArgumentCaptor<Http.Options> argumentCaptor = ArgumentCaptor.forClass(
			Http.Options.class);

		Mockito.verify(
			_http, Mockito.times(locations.length)
		).URLtoString(
			argumentCaptor.capture()
		);

		List<Http.Options> optionsList = argumentCaptor.getAllValues();

		for (int i = 0; i < locations.length; i++) {
			Http.Options options = optionsList.get(i);

			Assert.assertFalse(options.isFollowRedirects());
			Assert.assertEquals(locations[i], options.getLocation());
		}
	}

	private static final String _AKISMET_API_KEY =
		RandomTestUtil.randomString();

	private final AkismetClientImpl _akismetClientImpl =
		new AkismetClientImpl();
	private final Http _http = Mockito.mock(Http.class);

}