/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.commerce.admin.channel.resource.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.model.CommerceShippingMethod;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.service.CommerceShippingMethodLocalServiceUtil;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.headless.commerce.admin.channel.client.dto.v1_0.ShippingMethod;
import com.liferay.headless.commerce.admin.channel.client.problem.Problem;
import com.liferay.headless.commerce.core.util.LanguageUtils;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.StringUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Andrea Sbarra
 * @author Crescenzo Rega
 */
@RunWith(Arquillian.class)
public class ShippingMethodResourceTest
	extends BaseShippingMethodResourceTestCase {

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		_user = UserTestUtil.addUser(testCompany);

		_commerceCurrency = CommerceCurrencyTestUtil.addCommerceCurrency(
			testGroup.getCompanyId());

		_commerceChannel = CommerceTestUtil.addCommerceChannel(
			testGroup.getGroupId(), _commerceCurrency.getCode());

		_shippingMethods = new ArrayList<>(
			Arrays.asList(
				new ShippingMethod() {
					{
						active = Boolean.TRUE;
						description = LanguageUtils.getLanguageIdMap(
							Collections.singletonMap(
								LocaleUtil.US, "fedex-description"));
						engineKey = "fedex";
						name = LanguageUtils.getLanguageIdMap(
							Collections.singletonMap(LocaleUtil.US, "fedex"));
					}
				},
				new ShippingMethod() {
					{
						active = Boolean.TRUE;
						description = LanguageUtils.getLanguageIdMap(
							Collections.singletonMap(
								LocaleUtil.US, "fixed-shipping-description"));
						engineKey = "fixed";
						name = LanguageUtils.getLanguageIdMap(
							Collections.singletonMap(
								LocaleUtil.US, "flat-rate"));
					}
				},
				new ShippingMethod() {
					{
						active = Boolean.TRUE;
						description = LanguageUtils.getLanguageIdMap(
							Collections.singletonMap(
								LocaleUtil.US, "by-weight-description"));
						engineKey = "by-weight";
						name = LanguageUtils.getLanguageIdMap(
							Collections.singletonMap(
								LocaleUtil.US, "variable-rate"));
					}
				}));
	}

	@After
	@Override
	public void tearDown() throws Exception {
		super.tearDown();

		_shippingMethods.clear();
	}

	@Override
	@Test
	public void testPatchShippingMethodByExternalReferenceCode()
		throws Exception {

		ShippingMethod postShippingMethod = _postChannelShippingMethod(
			randomShippingMethod());

		ShippingMethod randomPatchShippingMethod = randomPatchShippingMethod();

		shippingMethodResource.patchShippingMethodByExternalReferenceCode(
			postShippingMethod.getExternalReferenceCode(),
			randomPatchShippingMethod);

		ShippingMethod expectedPatchShippingMethod = postShippingMethod.clone();

		expectedPatchShippingMethod.setActive(
			randomPatchShippingMethod.getActive());
		expectedPatchShippingMethod.setDescription(
			randomPatchShippingMethod.getDescription());
		expectedPatchShippingMethod.setName(
			randomPatchShippingMethod.getName());
		expectedPatchShippingMethod.setPriority(
			randomPatchShippingMethod.getPriority());
		expectedPatchShippingMethod.setTrackingURL(
			randomPatchShippingMethod.getTrackingURL());

		ShippingMethod getShippingMethod =
			shippingMethodResource.getShippingMethodByExternalReferenceCode(
				postShippingMethod.getExternalReferenceCode());

		assertEquals(expectedPatchShippingMethod, getShippingMethod);
		assertValid(getShippingMethod);
	}

	@Override
	@Test
	public void testPostChannelShippingMethod() throws Exception {
		super.testPostChannelShippingMethod();

		_testPostChannelShippingMethodWithDuplicateEngineKey();
		_testPostChannelShippingMethodWithExistingExternalReferenceCode();
	}

	@Override
	protected String[] getAdditionalAssertFieldNames() {
		return new String[] {
			"active", "description", "engineKey", "externalReferenceCode",
			"name", "trackingURL"
		};
	}

	@Override
	protected ShippingMethod randomPatchShippingMethod() throws Exception {
		return new ShippingMethod() {
			{
				active = RandomTestUtil.randomBoolean();
				description = LanguageUtils.getLanguageIdMap(
					Collections.singletonMap(
						LocaleUtil.US, RandomTestUtil.randomString()));
				name = LanguageUtils.getLanguageIdMap(
					Collections.singletonMap(
						LocaleUtil.US, RandomTestUtil.randomString()));
				priority = RandomTestUtil.randomDouble();
				trackingURL = RandomTestUtil.randomString();
			}
		};
	}

	@Override
	protected ShippingMethod randomShippingMethod() throws Exception {
		Random random = new Random();

		ShippingMethod shippingMethod = _shippingMethods.remove(
			random.nextInt(_shippingMethods.size()));

		shippingMethod.setExternalReferenceCode(
			() -> StringUtil.toLowerCase(RandomTestUtil.randomString()));
		shippingMethod.setTrackingURL(RandomTestUtil::randomString);

		return shippingMethod;
	}

	@Override
	protected ShippingMethod
			testGetChannelByExternalReferenceCodeShippingMethodsPage_addShippingMethod(
				String externalReferenceCode, ShippingMethod shippingMethod)
		throws Exception {

		return shippingMethodResource.
			postChannelByExternalReferenceCodeShippingMethod(
				externalReferenceCode, shippingMethod);
	}

	@Override
	protected String
			testGetChannelByExternalReferenceCodeShippingMethodsPage_getExternalReferenceCode()
		throws Exception {

		return _commerceChannel.getExternalReferenceCode();
	}

	@Override
	protected ShippingMethod
			testGetChannelShippingMethodsPage_addShippingMethod(
				Long channelId, ShippingMethod shippingMethod)
		throws Exception {

		CommerceShippingMethod commerceShippingMethod =
			CommerceShippingMethodLocalServiceUtil.addCommerceShippingMethod(
				null, _user.getUserId(), _commerceChannel.getGroupId(),
				LanguageUtils.getLocalizedMap(shippingMethod.getName()),
				LanguageUtils.getLocalizedMap(shippingMethod.getDescription()),
				shippingMethod.getActive(), shippingMethod.getEngineKey(), null,
				1, RandomTestUtil.randomString());

		_commerceShippingMethods.add(commerceShippingMethod);

		return new ShippingMethod() {
			{
				active = commerceShippingMethod.isActive();
				description = LanguageUtils.getLanguageIdMap(
					commerceShippingMethod.getDescriptionMap());
				engineKey = commerceShippingMethod.getEngineKey();
				externalReferenceCode =
					commerceShippingMethod.getExternalReferenceCode();
				name = LanguageUtils.getLanguageIdMap(
					commerceShippingMethod.getNameMap());
				trackingURL = commerceShippingMethod.getTrackingURL();
			}
		};
	}

	@Override
	protected Long testGetChannelShippingMethodsPage_getChannelId()
		throws Exception {

		return _commerceChannel.getCommerceChannelId();
	}

	@Override
	protected ShippingMethod
			testGetShippingMethodByExternalReferenceCode_addShippingMethod()
		throws Exception {

		return _postChannelShippingMethod(randomShippingMethod());
	}

	@Override
	protected Long testGraphQLChannelShippingMethod_getChannelId()
		throws Exception {

		return _commerceChannel.getCommerceChannelId();
	}

	@Override
	protected ShippingMethod
			testGraphQLGetChannelByExternalReferenceCodeShippingMethodsPageChannelShippingMethod_addShippingMethod(
				String externalReferenceCode, ShippingMethod shippingMethod)
		throws Exception {

		return testGetChannelByExternalReferenceCodeShippingMethodsPage_addShippingMethod(
			externalReferenceCode, shippingMethod);
	}

	@Override
	protected Long
			testGraphQLPostChannelByExternalReferenceCodeShippingMethod_getChannelId()
		throws Exception {

		return _commerceChannel.getCommerceChannelId();
	}

	@Override
	protected Long testGraphQLPostChannelShippingMethod_getChannelId()
		throws Exception {

		return _commerceChannel.getCommerceChannelId();
	}

	@Override
	protected ShippingMethod testGraphQLShippingMethod_addShippingMethod()
		throws Exception {

		return _postChannelShippingMethod(randomShippingMethod());
	}

	@Override
	protected ShippingMethod
			testPostChannelByExternalReferenceCodeShippingMethod_addShippingMethod(
				ShippingMethod shippingMethod)
		throws Exception {

		return shippingMethodResource.
			postChannelByExternalReferenceCodeShippingMethod(
				_commerceChannel.getExternalReferenceCode(), shippingMethod);
	}

	private ShippingMethod _postChannelShippingMethod(
			ShippingMethod shippingMethod)
		throws Exception {

		return shippingMethodResource.postChannelShippingMethod(
			_commerceChannel.getCommerceChannelId(), shippingMethod);
	}

	private void _testPostChannelShippingMethodWithDuplicateEngineKey()
		throws Exception {

		ShippingMethod shippingMethod1 = _postChannelShippingMethod(
			randomShippingMethod());

		ShippingMethod shippingMethod2 = randomPatchShippingMethod();

		shippingMethod2.setEngineKey(shippingMethod1::getEngineKey);

		try {
			_postChannelShippingMethod(shippingMethod2);

			Assert.fail();
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("CONFLICT", problem.getStatus());
		}
	}

	private void _testPostChannelShippingMethodWithExistingExternalReferenceCode()
		throws Exception {

		ShippingMethod shippingMethod1 = _postChannelShippingMethod(
			randomShippingMethod());

		ShippingMethod shippingMethod2 = randomPatchShippingMethod();

		shippingMethod2.setEngineKey(RandomTestUtil::randomString);
		shippingMethod2.setExternalReferenceCode(
			shippingMethod1::getExternalReferenceCode);

		ShippingMethod postShippingMethod = _postChannelShippingMethod(
			shippingMethod2);

		Assert.assertEquals(
			shippingMethod1.getEngineKey(), postShippingMethod.getEngineKey());
		Assert.assertEquals(
			shippingMethod1.getId(), postShippingMethod.getId());
		Assert.assertEquals(
			shippingMethod2.getName(), postShippingMethod.getName());
		Assert.assertEquals(
			shippingMethod2.getTrackingURL(),
			postShippingMethod.getTrackingURL());
	}

	@DeleteAfterTestRun
	private CommerceChannel _commerceChannel;

	@DeleteAfterTestRun
	private CommerceCurrency _commerceCurrency;

	@DeleteAfterTestRun
	private List<CommerceShippingMethod> _commerceShippingMethods =
		new ArrayList<>();

	private List<ShippingMethod> _shippingMethods;

	@DeleteAfterTestRun
	private User _user;

}