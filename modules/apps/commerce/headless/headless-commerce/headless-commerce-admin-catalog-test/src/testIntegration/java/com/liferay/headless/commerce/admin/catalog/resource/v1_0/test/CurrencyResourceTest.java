/**
 * SPDX-FileCopyrightText: (c) 2023 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.commerce.admin.catalog.resource.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.service.CommerceCurrencyLocalService;
import com.liferay.headless.commerce.admin.catalog.client.dto.v1_0.Creator;
import com.liferay.headless.commerce.admin.catalog.client.dto.v1_0.Currency;
import com.liferay.headless.commerce.admin.catalog.client.pagination.Page;
import com.liferay.headless.commerce.admin.catalog.client.pagination.Pagination;
import com.liferay.headless.commerce.admin.catalog.client.resource.v1_0.CurrencyResource;
import com.liferay.headless.commerce.admin.catalog.client.serdes.v1_0.CurrencySerDes;
import com.liferay.headless.commerce.core.util.LanguageUtils;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.Inject;

import java.math.BigDecimal;

import java.util.Arrays;
import java.util.List;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Zoltán Takács
 */
@RunWith(Arquillian.class)
public class CurrencyResourceTest extends BaseCurrencyResourceTestCase {

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		_primaryCommerceCurrency =
			_commerceCurrencyLocalService.fetchPrimaryCommerceCurrency(
				testCompany.getCompanyId());
	}

	@After
	@Override
	public void tearDown() throws Exception {
		super.tearDown();

		if (_primaryCommerceCurrency != null) {
			_commerceCurrencyLocalService.setPrimary(
				_primaryCommerceCurrency.getCommerceCurrencyId(), true);
		}
	}

	@Override
	@Test
	public void testGetCurrenciesPage() throws Exception {
		Page<Currency> page = currencyResource.getCurrenciesPage(
			null, null, Pagination.of(1, -1), null);

		long totalCount = page.getTotalCount();

		Currency currency1 = testGetCurrenciesPage_addCurrency(
			randomCurrency());

		Currency currency2 = testGetCurrenciesPage_addCurrency(
			randomCurrency());

		page = currencyResource.getCurrenciesPage(
			null, null, Pagination.of(1, -1), null);

		Assert.assertEquals(totalCount + 2, page.getTotalCount());

		assertContains(currency1, (List<Currency>)page.getItems());
		assertContains(currency2, (List<Currency>)page.getItems());
		assertValid(page, testGetCurrenciesPage_getExpectedActions());

		page = currencyResource.getCurrenciesPage(
			null, "id eq " + currency1.getId(), Pagination.of(1, -1), null);

		Assert.assertEquals(1, page.getTotalCount());
		assertContains(currency1, (List<Currency>)page.getItems());

		page = currencyResource.getCurrenciesPage(
			null, "not (id in (" + currency1.getId() + "))",
			Pagination.of(1, -1), null);

		Assert.assertEquals(totalCount + 1, page.getTotalCount());
		assertContains(currency2, (List<Currency>)page.getItems());

		currencyResource.deleteCurrency(currency1.getId());
		currencyResource.deleteCurrency(currency2.getId());
	}

	@Override
	@Test
	public void testGraphQLGetCurrenciesPage() throws Exception {

		// Namespace headlessCommerceAdminCatalog_v1_0

		GraphQLField graphQLField = new GraphQLField(
			"currencies",
			HashMapBuilder.<String, Object>put(
				"page", 1
			).put(
				"pageSize",
				() -> {
					List<CommerceCurrency> commerceCurrencies =
						_commerceCurrencyLocalService.getCommerceCurrencies(
							TestPropsValues.getCompanyId(), QueryUtil.ALL_POS,
							QueryUtil.ALL_POS, null);

					return commerceCurrencies.size() + 10;
				}
			).build(),
			new GraphQLField("items", getGraphQLFields()),
			new GraphQLField("page"), new GraphQLField("totalCount"));

		JSONObject currenciesJSONObject = JSONUtil.getValueAsJSONObject(
			invokeGraphQLQuery(
				new GraphQLField(
					"headlessCommerceAdminCatalog_v1_0", graphQLField)),
			"JSONObject/data", "JSONObject/headlessCommerceAdminCatalog_v1_0",
			"JSONObject/currencies");

		long totalCount = currenciesJSONObject.getLong("totalCount");

		Currency currency1 = testGraphQLCurrency_addCurrency(randomCurrency());
		Currency currency2 = testGraphQLCurrency_addCurrency(randomCurrency());

		currenciesJSONObject = JSONUtil.getValueAsJSONObject(
			invokeGraphQLQuery(
				new GraphQLField(
					"headlessCommerceAdminCatalog_v1_0", graphQLField)),
			"JSONObject/data", "JSONObject/headlessCommerceAdminCatalog_v1_0",
			"JSONObject/currencies");

		Assert.assertEquals(
			totalCount + 2, currenciesJSONObject.getLong("totalCount"));

		assertContains(
			currency1,
			Arrays.asList(
				CurrencySerDes.toDTOs(
					currenciesJSONObject.getString("items"))));
		assertContains(
			currency2,
			Arrays.asList(
				CurrencySerDes.toDTOs(
					currenciesJSONObject.getString("items"))));

		// No namespace

		currenciesJSONObject = JSONUtil.getValueAsJSONObject(
			invokeGraphQLQuery(graphQLField), "JSONObject/data",
			"JSONObject/currencies");

		Assert.assertEquals(
			totalCount + 2, currenciesJSONObject.getLong("totalCount"));

		assertContains(
			currency1,
			Arrays.asList(
				CurrencySerDes.toDTOs(
					currenciesJSONObject.getString("items"))));
		assertContains(
			currency2,
			Arrays.asList(
				CurrencySerDes.toDTOs(
					currenciesJSONObject.getString("items"))));
	}

	@Override
	@Test
	public void testPostCurrency() throws Exception {
		super.testPostCurrency();

		_testPostCurrencyWithCreator();
	}

	@Override
	@Test
	public void testPutCurrencyByExternalReferenceCode() throws Exception {
		super.testPutCurrencyByExternalReferenceCode();

		_testPutCurrencyByExternalReferenceCodeWithPartialCurrency();
	}

	@Override
	protected String[] getAdditionalAssertFieldNames() {
		return new String[] {"active", "name", "symbol"};
	}

	@Override
	protected String[] getIgnoredEntityFieldNames() {
		return new String[] {"name", "formatPattern"};
	}

	@Override
	protected Currency randomCurrency() throws Exception {
		return new Currency() {
			{
				active = Boolean.TRUE;
				code = StringUtil.toLowerCase(RandomTestUtil.randomString());
				externalReferenceCode = RandomTestUtil.randomString();
				formatPattern = LanguageUtils.getLanguageIdMap(
					RandomTestUtil.randomLocaleStringMap());
				id = RandomTestUtil.randomLong();
				maxFractionDigits = RandomTestUtil.randomInt();
				minFractionDigits = RandomTestUtil.randomInt();
				name = LanguageUtils.getLanguageIdMap(
					RandomTestUtil.randomLocaleStringMap());
				primary = RandomTestUtil.randomBoolean();
				priority = RandomTestUtil.randomDouble();
				rate = BigDecimal.valueOf(RandomTestUtil.randomDouble());
				roundingMode = RandomTestUtil.randomEnum(RoundingMode.class);
				symbol = StringUtil.toLowerCase(RandomTestUtil.randomString());
			}
		};
	}

	@Override
	protected Currency testDeleteCurrency_addCurrency() throws Exception {
		return _addCommerceCurrency(randomCurrency());
	}

	@Override
	protected Currency testDeleteCurrencyByExternalReferenceCode_addCurrency()
		throws Exception {

		return _addCommerceCurrency(randomCurrency());
	}

	@Override
	protected Currency testGetCurrenciesPage_addCurrency(Currency currency)
		throws Exception {

		return _addCommerceCurrency(currency);
	}

	@Override
	protected Currency testGetCurrency_addCurrency() throws Exception {
		return _addCommerceCurrency(randomCurrency());
	}

	@Override
	protected Currency testGetCurrencyByExternalReferenceCode_addCurrency()
		throws Exception {

		return _addCommerceCurrency(randomCurrency());
	}

	@Override
	protected Currency testGraphQLCurrency_addCurrency() throws Exception {
		return _addCommerceCurrency(randomCurrency());
	}

	@Override
	protected Currency testPatchCurrency_addCurrency() throws Exception {
		return _addCommerceCurrency(randomCurrency());
	}

	@Override
	protected Currency testPatchCurrencyByExternalReferenceCode_addCurrency()
		throws Exception {

		return _addCommerceCurrency(randomCurrency());
	}

	@Override
	protected Currency testPostCurrency_addCurrency(Currency currency)
		throws Exception {

		return _addCommerceCurrency(currency);
	}

	@Override
	protected Currency testPutCurrencyByExternalReferenceCode_addCurrency()
		throws Exception {

		return _addCommerceCurrency(randomCurrency());
	}

	private Currency _addCommerceCurrency(Currency currency) throws Exception {
		CommerceCurrency commerceCurrency =
			_commerceCurrencyLocalService.addCommerceCurrency(
				currency.getExternalReferenceCode(),
				TestPropsValues.getUserId(), currency.getCode(),
				LanguageUtils.getLocalizedMap(currency.getName()),
				currency.getSymbol(), currency.getRate(),
				LanguageUtils.getLocalizedMap(currency.getFormatPattern()),
				currency.getMaxFractionDigits(),
				currency.getMinFractionDigits(),
				currency.getRoundingModeAsString(), currency.getPrimary(),
				currency.getPriority(), currency.getActive());

		return new Currency() {
			{
				active = commerceCurrency.isActive();
				code = commerceCurrency.getCode();
				dateCreated = commerceCurrency.getCreateDate();
				dateModified = commerceCurrency.getModifiedDate();
				externalReferenceCode =
					commerceCurrency.getExternalReferenceCode();
				formatPattern = LanguageUtils.getLanguageIdMap(
					commerceCurrency.getFormatPatternMap());
				id = commerceCurrency.getCommerceCurrencyId();
				maxFractionDigits = commerceCurrency.getMaxFractionDigits();
				minFractionDigits = commerceCurrency.getMinFractionDigits();
				name = LanguageUtils.getLanguageIdMap(
					commerceCurrency.getNameMap());
				primary = commerceCurrency.isPrimary();
				priority = commerceCurrency.getPriority();
				rate = commerceCurrency.getRate();
				roundingMode = RoundingMode.valueOf(
					commerceCurrency.getRoundingMode());
				symbol = commerceCurrency.getSymbol();
			}
		};
	}

	private void _testPostCurrencyWithCreator() throws Exception {
		String password = RandomTestUtil.randomString();
		User user = UserTestUtil.addOmniadminUser();

		_userLocalService.updatePassword(
			user.getUserId(), password, password, false, true);

		CurrencyResource currencyResource = CurrencyResource.builder(
		).authentication(
			user.getEmailAddress(), password
		).locale(
			LocaleUtil.getDefault()
		).parameters(
			"nestedFields", "creator"
		).build();

		Currency postCurrency = currencyResource.postCurrency(randomCurrency());

		Creator creator = postCurrency.getCreator();

		Assert.assertEquals(
			user.getExternalReferenceCode(),
			creator.getExternalReferenceCode());
	}

	private void _testPutCurrencyByExternalReferenceCodeWithPartialCurrency()
		throws Exception {

		Currency currency = _addCommerceCurrency(randomCurrency());

		Currency putCurrency =
			currencyResource.putCurrencyByExternalReferenceCode(
				currency.getExternalReferenceCode(),
				new Currency() {
					{
						code = currency.getCode();
						externalReferenceCode = RandomTestUtil.randomString();
						name = currency.getName();
						rate = BigDecimal.ONE;
					}
				});

		Assert.assertEquals(
			currency.getExternalReferenceCode(),
			putCurrency.getExternalReferenceCode());
		Assert.assertEquals(
			Integer.valueOf(2), putCurrency.getMaxFractionDigits());
		Assert.assertEquals(
			Integer.valueOf(2), putCurrency.getMinFractionDigits());
		Assert.assertEquals(Double.valueOf(0), putCurrency.getPriority());
	}

	@Inject
	private CommerceCurrencyLocalService _commerceCurrencyLocalService;

	private CommerceCurrency _primaryCommerceCurrency;

	@Inject
	private UserLocalService _userLocalService;

}