/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.commerce.admin.catalog.resource.v1_0.test;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.util.ISO8601DateFormat;

import com.liferay.headless.commerce.admin.catalog.client.dto.v1_0.ProductSubscriptionConfiguration;
import com.liferay.headless.commerce.admin.catalog.client.http.HttpInvoker;
import com.liferay.headless.commerce.admin.catalog.client.pagination.Page;
import com.liferay.headless.commerce.admin.catalog.client.resource.v1_0.ProductSubscriptionConfigurationResource;
import com.liferay.headless.commerce.admin.catalog.client.serdes.v1_0.ProductSubscriptionConfigurationSerDes;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.reflect.ReflectionUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalServiceUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.JAXRSWhiteboardTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.FastDateFormatFactoryUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.odata.entity.EntityField;
import com.liferay.portal.odata.entity.EntityModel;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.vulcan.resource.EntityModelResource;

import jakarta.annotation.Generated;

import jakarta.ws.rs.core.MultivaluedHashMap;

import java.lang.reflect.Method;

import java.text.Format;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Zoltán Takács
 * @generated
 */
@Generated("")
public abstract class BaseProductSubscriptionConfigurationResourceTestCase {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@BeforeClass
	public static void setUpClass() throws Exception {
		_format = FastDateFormatFactoryUtil.getSimpleDateFormat(
			"yyyy-MM-dd'T'HH:mm:ss'Z'");

		JAXRSWhiteboardTestUtil.ensureReady();
	}

	@Before
	public void setUp() throws Exception {
		irrelevantGroup = GroupTestUtil.addGroup();
		testGroup = GroupTestUtil.addGroup();

		testCompany = CompanyLocalServiceUtil.getCompany(
			testGroup.getCompanyId());

		_productSubscriptionConfigurationResource.setContextCompany(
			testCompany);

		_testCompanyAdminUser = UserTestUtil.getAdminUser(
			testCompany.getCompanyId());

		productSubscriptionConfigurationResource =
			ProductSubscriptionConfigurationResource.builder(
			).authentication(
				_testCompanyAdminUser.getEmailAddress(),
				PropsValues.DEFAULT_ADMIN_PASSWORD
			).endpoint(
				testCompany.getVirtualHostname(),
				PortalUtil.getPortalServerPort(false), "http"
			).locale(
				LocaleUtil.getDefault()
			).build();
	}

	@After
	public void tearDown() throws Exception {
		GroupTestUtil.deleteGroup(irrelevantGroup);
		GroupTestUtil.deleteGroup(testGroup);
	}

	@Test
	public void testClientSerDesToDTO() throws Exception {
		ObjectMapper objectMapper = getClientSerDesObjectMapper();

		ProductSubscriptionConfiguration productSubscriptionConfiguration1 =
			randomProductSubscriptionConfiguration();

		String json = objectMapper.writeValueAsString(
			productSubscriptionConfiguration1);

		ProductSubscriptionConfiguration productSubscriptionConfiguration2 =
			ProductSubscriptionConfigurationSerDes.toDTO(json);

		Assert.assertTrue(
			equals(
				productSubscriptionConfiguration1,
				productSubscriptionConfiguration2));
	}

	@Test
	public void testClientSerDesToJSON() throws Exception {
		ObjectMapper objectMapper = getClientSerDesObjectMapper();

		ProductSubscriptionConfiguration productSubscriptionConfiguration =
			randomProductSubscriptionConfiguration();

		String json1 = objectMapper.writeValueAsString(
			productSubscriptionConfiguration);
		String json2 = ProductSubscriptionConfigurationSerDes.toJSON(
			productSubscriptionConfiguration);

		Assert.assertEquals(
			objectMapper.readTree(json1), objectMapper.readTree(json2));
	}

	protected ObjectMapper getClientSerDesObjectMapper() {
		return new ObjectMapper() {
			{
				configure(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY, true);
				configure(
					SerializationFeature.WRITE_ENUMS_USING_TO_STRING, true);
				enable(SerializationFeature.INDENT_OUTPUT);
				setDateFormat(new ISO8601DateFormat());
				setSerializationInclusion(JsonInclude.Include.NON_EMPTY);
				setSerializationInclusion(JsonInclude.Include.NON_NULL);
				setVisibility(
					PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY);
				setVisibility(
					PropertyAccessor.GETTER, JsonAutoDetect.Visibility.NONE);
			}
		};
	}

	@Test
	public void testEscapeRegexInStringFields() throws Exception {
		String regex = "^[0-9]+(\\.[0-9]{1,2})\"?";

		ProductSubscriptionConfiguration productSubscriptionConfiguration =
			randomProductSubscriptionConfiguration();

		String json = ProductSubscriptionConfigurationSerDes.toJSON(
			productSubscriptionConfiguration);

		Assert.assertFalse(json.contains(regex));

		productSubscriptionConfiguration =
			ProductSubscriptionConfigurationSerDes.toDTO(json);
	}

	@Test
	public void testGetProductByExternalReferenceCodeSubscriptionConfiguration()
		throws Exception {

		Assert.assertTrue(false);
	}

	@Test
	public void testGraphQLGetProductByExternalReferenceCodeSubscriptionConfiguration()
		throws Exception {

		Assert.assertTrue(false);
	}

	@Test
	public void testGraphQLGetProductByExternalReferenceCodeSubscriptionConfigurationNotFound()
		throws Exception {

		Assert.assertTrue(true);
	}

	@Test
	public void testGetProductIdSubscriptionConfiguration() throws Exception {
		Assert.assertTrue(false);
	}

	@Test
	public void testGraphQLGetProductIdSubscriptionConfiguration()
		throws Exception {

		Assert.assertTrue(false);
	}

	@Test
	public void testGraphQLGetProductIdSubscriptionConfigurationNotFound()
		throws Exception {

		Assert.assertTrue(true);
	}

	@Test
	public void testPatchProductByExternalReferenceCodeSubscriptionConfiguration()
		throws Exception {

		Assert.assertTrue(false);
	}

	@Test
	public void testPatchProductIdSubscriptionConfiguration() throws Exception {
		Assert.assertTrue(false);
	}

	protected void assertContains(
		ProductSubscriptionConfiguration productSubscriptionConfiguration,
		List<ProductSubscriptionConfiguration>
			productSubscriptionConfigurations) {

		boolean contains = false;

		for (ProductSubscriptionConfiguration item :
				productSubscriptionConfigurations) {

			if (equals(productSubscriptionConfiguration, item)) {
				contains = true;

				break;
			}
		}

		Assert.assertTrue(
			productSubscriptionConfigurations + " does not contain " +
				productSubscriptionConfiguration,
			contains);
	}

	protected void assertHttpResponseStatusCode(
		int expectedHttpResponseStatusCode,
		HttpInvoker.HttpResponse actualHttpResponse) {

		Assert.assertEquals(
			expectedHttpResponseStatusCode, actualHttpResponse.getStatusCode());
	}

	protected void assertEquals(
		ProductSubscriptionConfiguration productSubscriptionConfiguration1,
		ProductSubscriptionConfiguration productSubscriptionConfiguration2) {

		Assert.assertTrue(
			productSubscriptionConfiguration1 + " does not equal " +
				productSubscriptionConfiguration2,
			equals(
				productSubscriptionConfiguration1,
				productSubscriptionConfiguration2));
	}

	protected void assertEquals(
		List<ProductSubscriptionConfiguration>
			productSubscriptionConfigurations1,
		List<ProductSubscriptionConfiguration>
			productSubscriptionConfigurations2) {

		Assert.assertEquals(
			productSubscriptionConfigurations1.size(),
			productSubscriptionConfigurations2.size());

		for (int i = 0; i < productSubscriptionConfigurations1.size(); i++) {
			ProductSubscriptionConfiguration productSubscriptionConfiguration1 =
				productSubscriptionConfigurations1.get(i);
			ProductSubscriptionConfiguration productSubscriptionConfiguration2 =
				productSubscriptionConfigurations2.get(i);

			assertEquals(
				productSubscriptionConfiguration1,
				productSubscriptionConfiguration2);
		}
	}

	protected void assertEqualsIgnoringOrder(
		List<ProductSubscriptionConfiguration>
			productSubscriptionConfigurations1,
		List<ProductSubscriptionConfiguration>
			productSubscriptionConfigurations2) {

		Assert.assertEquals(
			productSubscriptionConfigurations1.size(),
			productSubscriptionConfigurations2.size());

		for (ProductSubscriptionConfiguration
				productSubscriptionConfiguration1 :
					productSubscriptionConfigurations1) {

			boolean contains = false;

			for (ProductSubscriptionConfiguration
					productSubscriptionConfiguration2 :
						productSubscriptionConfigurations2) {

				if (equals(
						productSubscriptionConfiguration1,
						productSubscriptionConfiguration2)) {

					contains = true;

					break;
				}
			}

			Assert.assertTrue(
				productSubscriptionConfigurations2 + " does not contain " +
					productSubscriptionConfiguration1,
				contains);
		}
	}

	protected void assertValid(
			ProductSubscriptionConfiguration productSubscriptionConfiguration)
		throws Exception {

		boolean valid = true;

		for (String additionalAssertFieldName :
				getAdditionalAssertFieldNames()) {

			if (Objects.equals(
					"deliverySubscriptionEnable", additionalAssertFieldName)) {

				if (productSubscriptionConfiguration.
						getDeliverySubscriptionEnable() == null) {

					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"deliverySubscriptionLength", additionalAssertFieldName)) {

				if (productSubscriptionConfiguration.
						getDeliverySubscriptionLength() == null) {

					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"deliverySubscriptionNumberOfLength",
					additionalAssertFieldName)) {

				if (productSubscriptionConfiguration.
						getDeliverySubscriptionNumberOfLength() == null) {

					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"deliverySubscriptionType", additionalAssertFieldName)) {

				if (productSubscriptionConfiguration.
						getDeliverySubscriptionType() == null) {

					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"deliverySubscriptionTypeSettings",
					additionalAssertFieldName)) {

				if (productSubscriptionConfiguration.
						getDeliverySubscriptionTypeSettings() == null) {

					valid = false;
				}

				continue;
			}

			if (Objects.equals("enable", additionalAssertFieldName)) {
				if (productSubscriptionConfiguration.getEnable() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("length", additionalAssertFieldName)) {
				if (productSubscriptionConfiguration.getLength() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("numberOfLength", additionalAssertFieldName)) {
				if (productSubscriptionConfiguration.getNumberOfLength() ==
						null) {

					valid = false;
				}

				continue;
			}

			if (Objects.equals("subscriptionType", additionalAssertFieldName)) {
				if (productSubscriptionConfiguration.getSubscriptionType() ==
						null) {

					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"subscriptionTypeSettings", additionalAssertFieldName)) {

				if (productSubscriptionConfiguration.
						getSubscriptionTypeSettings() == null) {

					valid = false;
				}

				continue;
			}

			throw new IllegalArgumentException(
				"Invalid additional assert field name " +
					additionalAssertFieldName);
		}

		Assert.assertTrue(valid);
	}

	protected void assertValid(Page<ProductSubscriptionConfiguration> page) {
		assertValid(page, Collections.emptyMap());
	}

	protected void assertValid(
		Page<ProductSubscriptionConfiguration> page,
		Map<String, Map<String, String>> expectedActions) {

		boolean valid = false;

		java.util.Collection<ProductSubscriptionConfiguration>
			productSubscriptionConfigurations = page.getItems();

		int size = productSubscriptionConfigurations.size();

		if ((page.getLastPage() > 0) && (page.getPage() > 0) &&
			(page.getPageSize() > 0) && (page.getTotalCount() > 0) &&
			(size > 0)) {

			valid = true;
		}

		Assert.assertTrue(valid);

		assertValid(page.getActions(), expectedActions);
	}

	protected void assertValid(
		Map<String, Map<String, String>> actions1,
		Map<String, Map<String, String>> actions2) {

		for (String key : actions2.keySet()) {
			Map action = actions1.get(key);

			Assert.assertNotNull(key + " does not contain an action", action);

			Map<String, String> expectedAction = actions2.get(key);

			Assert.assertEquals(
				expectedAction.get("method"), action.get("method"));
			Assert.assertEquals(expectedAction.get("href"), action.get("href"));
		}
	}

	protected String[] getAdditionalAssertFieldNames() {
		return new String[0];
	}

	protected List<GraphQLField> getGraphQLFields() throws Exception {
		List<GraphQLField> graphQLFields = new ArrayList<>();

		for (java.lang.reflect.Field field :
				getDeclaredFields(
					com.liferay.headless.commerce.admin.catalog.dto.v1_0.
						ProductSubscriptionConfiguration.class)) {

			if (!ArrayUtil.contains(
					getAdditionalAssertFieldNames(), field.getName())) {

				continue;
			}

			graphQLFields.addAll(getGraphQLFields(field));
		}

		return graphQLFields;
	}

	protected List<GraphQLField> getGraphQLFields(
			java.lang.reflect.Field... fields)
		throws Exception {

		List<GraphQLField> graphQLFields = new ArrayList<>();

		for (java.lang.reflect.Field field : fields) {
			com.liferay.portal.vulcan.graphql.annotation.GraphQLField
				vulcanGraphQLField = field.getAnnotation(
					com.liferay.portal.vulcan.graphql.annotation.GraphQLField.
						class);

			if (vulcanGraphQLField != null) {
				Class<?> clazz = field.getType();

				if (clazz.isArray()) {
					clazz = clazz.getComponentType();
				}

				List<GraphQLField> childrenGraphQLFields = getGraphQLFields(
					getDeclaredFields(clazz));

				graphQLFields.add(
					new GraphQLField(field.getName(), childrenGraphQLFields));
			}
		}

		return graphQLFields;
	}

	protected String[] getIgnoredEntityFieldNames() {
		return new String[0];
	}

	protected boolean equals(
		ProductSubscriptionConfiguration productSubscriptionConfiguration1,
		ProductSubscriptionConfiguration productSubscriptionConfiguration2) {

		if (productSubscriptionConfiguration1 ==
				productSubscriptionConfiguration2) {

			return true;
		}

		for (String additionalAssertFieldName :
				getAdditionalAssertFieldNames()) {

			if (Objects.equals(
					"deliverySubscriptionEnable", additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						productSubscriptionConfiguration1.
							getDeliverySubscriptionEnable(),
						productSubscriptionConfiguration2.
							getDeliverySubscriptionEnable())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"deliverySubscriptionLength", additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						productSubscriptionConfiguration1.
							getDeliverySubscriptionLength(),
						productSubscriptionConfiguration2.
							getDeliverySubscriptionLength())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"deliverySubscriptionNumberOfLength",
					additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						productSubscriptionConfiguration1.
							getDeliverySubscriptionNumberOfLength(),
						productSubscriptionConfiguration2.
							getDeliverySubscriptionNumberOfLength())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"deliverySubscriptionType", additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						productSubscriptionConfiguration1.
							getDeliverySubscriptionType(),
						productSubscriptionConfiguration2.
							getDeliverySubscriptionType())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"deliverySubscriptionTypeSettings",
					additionalAssertFieldName)) {

				if (!equals(
						(Map)
							productSubscriptionConfiguration1.
								getDeliverySubscriptionTypeSettings(),
						(Map)
							productSubscriptionConfiguration2.
								getDeliverySubscriptionTypeSettings())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("enable", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						productSubscriptionConfiguration1.getEnable(),
						productSubscriptionConfiguration2.getEnable())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("length", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						productSubscriptionConfiguration1.getLength(),
						productSubscriptionConfiguration2.getLength())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("numberOfLength", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						productSubscriptionConfiguration1.getNumberOfLength(),
						productSubscriptionConfiguration2.
							getNumberOfLength())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("subscriptionType", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						productSubscriptionConfiguration1.getSubscriptionType(),
						productSubscriptionConfiguration2.
							getSubscriptionType())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"subscriptionTypeSettings", additionalAssertFieldName)) {

				if (!equals(
						(Map)
							productSubscriptionConfiguration1.
								getSubscriptionTypeSettings(),
						(Map)
							productSubscriptionConfiguration2.
								getSubscriptionTypeSettings())) {

					return false;
				}

				continue;
			}

			throw new IllegalArgumentException(
				"Invalid additional assert field name " +
					additionalAssertFieldName);
		}

		return true;
	}

	protected boolean equals(
		Map<String, Object> map1, Map<String, Object> map2) {

		if (Objects.equals(map1.keySet(), map2.keySet())) {
			for (Map.Entry<String, Object> entry : map1.entrySet()) {
				if (entry.getValue() instanceof Map) {
					if (!equals(
							(Map)entry.getValue(),
							(Map)map2.get(entry.getKey()))) {

						return false;
					}
				}
				else if (!Objects.deepEquals(
							entry.getValue(), map2.get(entry.getKey()))) {

					return false;
				}
			}

			return true;
		}

		return false;
	}

	protected java.lang.reflect.Field[] getDeclaredFields(Class clazz)
		throws Exception {

		if (clazz.getClassLoader() == null) {
			return new java.lang.reflect.Field[0];
		}

		return TransformUtil.transform(
			ReflectionUtil.getDeclaredFields(clazz),
			field -> {
				if (field.isSynthetic()) {
					return null;
				}

				return field;
			},
			java.lang.reflect.Field.class);
	}

	protected java.util.Collection<EntityField> getEntityFields()
		throws Exception {

		if (!(_productSubscriptionConfigurationResource instanceof
				EntityModelResource)) {

			throw new UnsupportedOperationException(
				"Resource is not an instance of EntityModelResource");
		}

		EntityModelResource entityModelResource =
			(EntityModelResource)_productSubscriptionConfigurationResource;

		EntityModel entityModel = entityModelResource.getEntityModel(
			new MultivaluedHashMap());

		if (entityModel == null) {
			return Collections.emptyList();
		}

		Map<String, EntityField> entityFieldsMap =
			entityModel.getEntityFieldsMap();

		return entityFieldsMap.values();
	}

	protected List<EntityField> getEntityFields(EntityField.Type type)
		throws Exception {

		return TransformUtil.transform(
			getEntityFields(),
			entityField -> {
				if (!Objects.equals(entityField.getType(), type) ||
					ArrayUtil.contains(
						getIgnoredEntityFieldNames(), entityField.getName())) {

					return null;
				}

				return entityField;
			});
	}

	protected String getFilterString(
		EntityField entityField, String operator,
		ProductSubscriptionConfiguration productSubscriptionConfiguration) {

		StringBundler sb = new StringBundler();

		String entityFieldName = entityField.getName();

		sb.append(entityFieldName);

		sb.append(" ");
		sb.append(operator);
		sb.append(" ");

		if (entityFieldName.equals("deliverySubscriptionEnable")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("deliverySubscriptionLength")) {
			sb.append(
				String.valueOf(
					productSubscriptionConfiguration.
						getDeliverySubscriptionLength()));

			return sb.toString();
		}

		if (entityFieldName.equals("deliverySubscriptionNumberOfLength")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("deliverySubscriptionType")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("deliverySubscriptionTypeSettings")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("enable")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("length")) {
			sb.append(
				String.valueOf(productSubscriptionConfiguration.getLength()));

			return sb.toString();
		}

		if (entityFieldName.equals("numberOfLength")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("subscriptionType")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("subscriptionTypeSettings")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		throw new IllegalArgumentException(
			"Invalid entity field " + entityFieldName);
	}

	protected String invoke(String query) throws Exception {
		HttpInvoker httpInvoker = HttpInvoker.newHttpInvoker();

		httpInvoker.body(
			JSONUtil.put(
				"query", query
			).toString(),
			"application/json");
		httpInvoker.httpMethod(HttpInvoker.HttpMethod.POST);
		httpInvoker.path(
			"http://localhost:" + PortalUtil.getPortalServerPort(false) +
				"/o/graphql");
		httpInvoker.userNameAndPassword(
			"test@liferay.com:" + PropsValues.DEFAULT_ADMIN_PASSWORD);

		HttpInvoker.HttpResponse httpResponse = httpInvoker.invoke();

		return httpResponse.getContent();
	}

	protected JSONObject invokeGraphQLMutation(GraphQLField graphQLField)
		throws Exception {

		GraphQLField mutationGraphQLField = new GraphQLField(
			"mutation", graphQLField);

		return JSONFactoryUtil.createJSONObject(
			invoke(mutationGraphQLField.toString()));
	}

	protected JSONObject invokeGraphQLQuery(GraphQLField graphQLField)
		throws Exception {

		GraphQLField queryGraphQLField = new GraphQLField(
			"query", graphQLField);

		return JSONFactoryUtil.createJSONObject(
			invoke(queryGraphQLField.toString()));
	}

	protected ProductSubscriptionConfiguration
			randomProductSubscriptionConfiguration()
		throws Exception {

		return new ProductSubscriptionConfiguration() {
			{
				deliverySubscriptionEnable = RandomTestUtil.randomBoolean();
				deliverySubscriptionLength = RandomTestUtil.randomInt();
				deliverySubscriptionNumberOfLength =
					RandomTestUtil.randomLong();
				enable = RandomTestUtil.randomBoolean();
				length = RandomTestUtil.randomInt();
				numberOfLength = RandomTestUtil.randomLong();
			}
		};
	}

	protected ProductSubscriptionConfiguration
			randomIrrelevantProductSubscriptionConfiguration()
		throws Exception {

		ProductSubscriptionConfiguration
			randomIrrelevantProductSubscriptionConfiguration =
				randomProductSubscriptionConfiguration();

		return randomIrrelevantProductSubscriptionConfiguration;
	}

	protected ProductSubscriptionConfiguration
			randomPatchProductSubscriptionConfiguration()
		throws Exception {

		return randomProductSubscriptionConfiguration();
	}

	protected ProductSubscriptionConfigurationResource
		productSubscriptionConfigurationResource;
	protected com.liferay.portal.kernel.model.Group irrelevantGroup;
	protected com.liferay.portal.kernel.model.Company testCompany;
	protected com.liferay.portal.kernel.model.Group testGroup;

	protected static class BeanTestUtil {

		public static void copyProperties(Object source, Object target)
			throws Exception {

			Class<?> sourceClass = source.getClass();

			Class<?> targetClass = target.getClass();

			for (java.lang.reflect.Field field :
					_getAllDeclaredFields(sourceClass)) {

				if (field.isSynthetic()) {
					continue;
				}

				Method getMethod = _getMethod(
					sourceClass, field.getName(), "get");

				try {
					Method setMethod = _getMethod(
						targetClass, field.getName(), "set",
						getMethod.getReturnType());

					setMethod.invoke(target, getMethod.invoke(source));
				}
				catch (Exception e) {
					continue;
				}
			}
		}

		public static boolean hasProperty(Object bean, String name) {
			Method setMethod = _getMethod(
				bean.getClass(), "set" + StringUtil.upperCaseFirstLetter(name));

			if (setMethod != null) {
				return true;
			}

			return false;
		}

		public static void setProperty(Object bean, String name, Object value)
			throws Exception {

			Class<?> clazz = bean.getClass();

			Method setMethod = _getMethod(
				clazz, "set" + StringUtil.upperCaseFirstLetter(name));

			if (setMethod == null) {
				throw new NoSuchMethodException();
			}

			Class<?>[] parameterTypes = setMethod.getParameterTypes();

			setMethod.invoke(bean, _translateValue(parameterTypes[0], value));
		}

		private static List<java.lang.reflect.Field> _getAllDeclaredFields(
			Class<?> clazz) {

			List<java.lang.reflect.Field> fields = new ArrayList<>();

			while ((clazz != null) && (clazz != Object.class)) {
				for (java.lang.reflect.Field field :
						clazz.getDeclaredFields()) {

					fields.add(field);
				}

				clazz = clazz.getSuperclass();
			}

			return fields;
		}

		private static Method _getMethod(Class<?> clazz, String name) {
			for (Method method : clazz.getMethods()) {
				if (name.equals(method.getName()) &&
					(method.getParameterCount() == 1) &&
					_parameterTypes.contains(method.getParameterTypes()[0])) {

					return method;
				}
			}

			return null;
		}

		private static Method _getMethod(
				Class<?> clazz, String fieldName, String prefix,
				Class<?>... parameterTypes)
			throws Exception {

			return clazz.getMethod(
				prefix + StringUtil.upperCaseFirstLetter(fieldName),
				parameterTypes);
		}

		private static Object _translateValue(
			Class<?> parameterType, Object value) {

			if ((value instanceof Integer) &&
				parameterType.equals(Long.class)) {

				Integer intValue = (Integer)value;

				return intValue.longValue();
			}

			return value;
		}

		private static final Set<Class<?>> _parameterTypes = new HashSet<>(
			Arrays.asList(
				Boolean.class, Date.class, Double.class, Integer.class,
				Long.class, Map.class, String.class));

	}

	protected class GraphQLField {

		public GraphQLField(String key, GraphQLField... graphQLFields) {
			this(key, new HashMap<>(), graphQLFields);
		}

		public GraphQLField(String key, List<GraphQLField> graphQLFields) {
			this(key, new HashMap<>(), graphQLFields);
		}

		public GraphQLField(
			String key, Map<String, Object> parameterMap,
			GraphQLField... graphQLFields) {

			_key = key;
			_parameterMap = parameterMap;
			_graphQLFields = Arrays.asList(graphQLFields);
		}

		public GraphQLField(
			String key, Map<String, Object> parameterMap,
			List<GraphQLField> graphQLFields) {

			_key = key;
			_parameterMap = parameterMap;
			_graphQLFields = graphQLFields;
		}

		@Override
		public String toString() {
			StringBuilder sb = new StringBuilder(_key);

			if (!_parameterMap.isEmpty()) {
				sb.append("(");

				for (Map.Entry<String, Object> entry :
						_parameterMap.entrySet()) {

					sb.append(entry.getKey());
					sb.append(": ");
					sb.append(entry.getValue());
					sb.append(", ");
				}

				sb.setLength(sb.length() - 2);

				sb.append(")");
			}

			if (!_graphQLFields.isEmpty()) {
				sb.append("{");

				for (GraphQLField graphQLField : _graphQLFields) {
					sb.append(graphQLField.toString());
					sb.append(", ");
				}

				sb.setLength(sb.length() - 2);

				sb.append("}");
			}

			return sb.toString();
		}

		private final List<GraphQLField> _graphQLFields;
		private final String _key;
		private final Map<String, Object> _parameterMap;

	}

	private static final com.liferay.portal.kernel.log.Log _log =
		LogFactoryUtil.getLog(
			BaseProductSubscriptionConfigurationResourceTestCase.class);

	private static Format _format;

	private com.liferay.portal.kernel.model.User _testCompanyAdminUser;

	@Inject
	private com.liferay.headless.commerce.admin.catalog.resource.v1_0.
		ProductSubscriptionConfigurationResource
			_productSubscriptionConfigurationResource;

}
// LIFERAY-REST-BUILDER-HASH:-580948506