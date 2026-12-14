/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.dynamic.data.mapping.form.web.internal.portlet.action;

import com.liferay.dynamic.data.mapping.form.field.type.DDMFormFieldTypeServicesRegistry;
import com.liferay.dynamic.data.mapping.form.field.type.DDMFormFieldValueRenderer;
import com.liferay.dynamic.data.mapping.form.field.type.constants.DDMFormFieldTypeConstants;
import com.liferay.dynamic.data.mapping.io.exporter.DDMFormInstanceRecordWriter;
import com.liferay.dynamic.data.mapping.io.exporter.DDMFormInstanceRecordWriterRegistry;
import com.liferay.dynamic.data.mapping.io.exporter.DDMFormInstanceRecordWriterRequest;
import com.liferay.dynamic.data.mapping.io.exporter.DDMFormInstanceRecordWriterResponse;
import com.liferay.dynamic.data.mapping.model.DDMForm;
import com.liferay.dynamic.data.mapping.model.DDMFormField;
import com.liferay.dynamic.data.mapping.model.DDMFormInstanceRecord;
import com.liferay.dynamic.data.mapping.model.DDMFormInstanceRecordVersion;
import com.liferay.dynamic.data.mapping.model.DDMFormInstanceVersion;
import com.liferay.dynamic.data.mapping.model.DDMStructureVersion;
import com.liferay.dynamic.data.mapping.model.LocalizedValue;
import com.liferay.dynamic.data.mapping.model.UnlocalizedValue;
import com.liferay.dynamic.data.mapping.service.DDMFormInstanceRecordLocalService;
import com.liferay.dynamic.data.mapping.service.DDMFormInstanceVersionLocalService;
import com.liferay.dynamic.data.mapping.storage.DDMFormFieldValue;
import com.liferay.dynamic.data.mapping.storage.DDMFormValues;
import com.liferay.dynamic.data.mapping.test.util.DDMFormTestUtil;
import com.liferay.dynamic.data.mapping.test.util.DDMFormValuesTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.FastDateFormatFactoryUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HtmlUtil;
import com.liferay.portal.kernel.util.LinkedHashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.OrderByComparator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.util.FastDateFormatFactoryImpl;

import java.text.Format;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.InOrder;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Leonardo Barros
 */
public class ExportFormInstanceMVCResourceCommandTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		_setUpDDMFormFieldTypeServicesRegistry();
		_setUpFastDateFormatFactoryUtil();
		_setUpHtmlUtilMockedStatic();
		_setUpLanguageUtil();
	}

	@After
	public void tearDown() throws Exception {
		_htmlUtilMockedStatic.close();
	}

	@Test
	public void testExport() throws Exception {
		ReflectionTestUtil.setFieldValue(
			_exportFormInstanceMVCResourceCommand,
			"_ddmFormInstanceRecordLocalService",
			_ddmFormInstanceRecordLocalService);
		ReflectionTestUtil.setFieldValue(
			_exportFormInstanceMVCResourceCommand,
			"_ddmFormInstanceRecordWriterRegistry",
			_ddmFormInstanceRecordWriterRegistry);
		ReflectionTestUtil.setFieldValue(
			_exportFormInstanceMVCResourceCommand,
			"_ddmFormInstanceVersionLocalService",
			_ddmFormInstanceVersionLocalService);
		ReflectionTestUtil.setFieldValue(
			_exportFormInstanceMVCResourceCommand, "_language", _language);

		Locale locale = Locale.of("pt", "BR");

		Mockito.when(
			_language.get(locale, "author")
		).thenReturn(
			"Autor"
		);

		Mockito.when(
			_language.get(locale, "default-language")
		).thenReturn(
			"Idioma"
		);

		Mockito.when(
			_language.get(locale, "modified-date")
		).thenReturn(
			"Data de Modificação"
		);

		Mockito.when(
			_language.get(locale, "status")
		).thenReturn(
			"Estado"
		);

		Mockito.when(
			_ddmFormFieldValueRenderer.render(
				Mockito.any(DDMFormFieldValue.class), Mockito.any(Locale.class))
		).thenReturn(
			"value1"
		);

		Mockito.when(
			_language.get(locale, "approved")
		).thenReturn(
			"aprovado"
		);

		DDMForm ddmForm = DDMFormTestUtil.createDDMForm();

		DDMFormField ddmFormField = new DDMFormField(
			"field1", DDMFormFieldTypeConstants.TEXT);

		ddmFormField.setDataType("string");
		ddmFormField.setFieldReference("reference1");

		LocalizedValue localizedValue = new LocalizedValue();

		localizedValue.addString(locale, "Campo 1");

		ddmFormField.setLabel(localizedValue);

		ddmForm.addDDMFormField(ddmFormField);

		DDMFormInstanceVersion ddmFormInstanceVersion = Mockito.mock(
			DDMFormInstanceVersion.class);

		DDMStructureVersion ddmStructureVersion = Mockito.mock(
			DDMStructureVersion.class);

		Mockito.when(
			ddmStructureVersion.getDDMForm()
		).thenReturn(
			ddmForm
		);

		Mockito.when(
			ddmFormInstanceVersion.getStructureVersion()
		).thenReturn(
			ddmStructureVersion
		);

		Mockito.when(
			_ddmFormInstanceVersionLocalService.getFormInstanceVersions(
				1, QueryUtil.ALL_POS, QueryUtil.ALL_POS, null)
		).thenReturn(
			ListUtil.fromArray(ddmFormInstanceVersion)
		);

		DDMFormValues ddmFormValues = DDMFormValuesTestUtil.createDDMFormValues(
			ddmForm);

		ddmFormValues.addDDMFormFieldValue(
			DDMFormValuesTestUtil.createDDMFormFieldValueWithReference(
				"field1", "reference1", new UnlocalizedValue("value1")));

		DDMFormInstanceRecord ddmFormInstanceRecord = Mockito.mock(
			DDMFormInstanceRecord.class);

		DDMFormInstanceRecordVersion ddmFormInstanceRecordVersion =
			Mockito.mock(DDMFormInstanceRecordVersion.class);

		Date statusDate = new Date();

		Mockito.when(
			ddmFormInstanceRecordVersion.getStatus()
		).thenReturn(
			WorkflowConstants.STATUS_APPROVED
		);

		Mockito.when(
			ddmFormInstanceRecordVersion.getStatusDate()
		).thenReturn(
			statusDate
		);

		Mockito.when(
			ddmFormInstanceRecordVersion.getUserName()
		).thenReturn(
			"User Name"
		);

		Mockito.when(
			ddmFormInstanceRecord.getDDMFormValues()
		).thenReturn(
			ddmFormValues
		);

		Mockito.when(
			ddmFormInstanceRecord.getFormInstanceRecordVersion()
		).thenReturn(
			ddmFormInstanceRecordVersion
		);

		OrderByComparator<DDMFormInstanceRecord> orderByComparator =
			Mockito.mock(OrderByComparator.class);

		Mockito.when(
			_ddmFormInstanceRecordLocalService.getFormInstanceRecords(
				1, WorkflowConstants.STATUS_APPROVED, QueryUtil.ALL_POS,
				QueryUtil.ALL_POS, orderByComparator)
		).thenReturn(
			ListUtil.fromArray(ddmFormInstanceRecord)
		);

		DDMFormInstanceRecordWriter ddmFormInstanceRecordWriter = Mockito.mock(
			DDMFormInstanceRecordWriter.class);

		Mockito.when(
			ddmFormInstanceRecordWriter.write(
				Mockito.any(DDMFormInstanceRecordWriterRequest.class))
		).thenAnswer(
			invocation -> {
				DDMFormInstanceRecordWriterRequest
					ddmFormInstanceRecordWriterRequest = invocation.getArgument(
						0);

				String content = StringBundler.concat(
					ddmFormInstanceRecordWriterRequest.getDDMFormFieldsLabel(),
					StringPool.NEW_LINE,
					ddmFormInstanceRecordWriterRequest.getDDMFormFieldValues());

				return DDMFormInstanceRecordWriterResponse.Builder.newBuilder(
					content.getBytes()
				).build();
			}
		);

		Mockito.when(
			_ddmFormInstanceRecordWriterRegistry.getDDMFormInstanceRecordWriter(
				"csv")
		).thenReturn(
			ddmFormInstanceRecordWriter
		);

		String expectedContent = StringBundler.concat(
			LinkedHashMapBuilder.put(
				"reference1", "Campo 1"
			).put(
				"author", "Autor"
			).put(
				"languageId", "Idioma"
			).put(
				"modifiedDate", "Data de Modificação"
			).put(
				"status", "Estado"
			).build(),
			StringPool.NEW_LINE,
			Collections.singletonList(
				LinkedHashMapBuilder.put(
					"reference1", "value1"
				).put(
					"author", "User Name"
				).put(
					"languageId", LocaleUtil.toLanguageId(LocaleUtil.US)
				).put(
					"modifiedDate",
					() -> {
						Format dateTimeFormat =
							FastDateFormatFactoryUtil.getDateTime(locale);

						return dateTimeFormat.format(statusDate);
					}
				).put(
					"status", "aprovado"
				).build()));

		Assert.assertArrayEquals(
			expectedContent.getBytes(),
			(byte[])ReflectionTestUtil.invoke(
				_exportFormInstanceMVCResourceCommand, "_export",
				new Class<?>[] {
					long.class, Locale.class, OrderByComparator.class,
					String.class
				},
				1L, locale, orderByComparator, "csv"));
	}

	@Test
	public void testGetDDMFormFieldValue() throws Exception {
		DDMFormFieldValue ddmFormFieldValue = Mockito.mock(
			DDMFormFieldValue.class);

		String value = RandomTestUtil.randomString();

		Mockito.when(
			_ddmFormFieldValueRenderer.render(
				ddmFormFieldValue, LocaleUtil.BRAZIL)
		).thenReturn(
			value
		);

		_testGetDDMFormFieldValue(ddmFormFieldValue, 1, value);

		Mockito.when(
			_ddmFormFieldValueRenderer.render(
				ddmFormFieldValue, LocaleUtil.BRAZIL)
		).thenReturn(
			null
		);

		_testGetDDMFormFieldValue(ddmFormFieldValue, 2, StringPool.BLANK);
	}

	@Test
	public void testGetDDMFormFieldValues() throws Exception {
		ReflectionTestUtil.setFieldValue(
			_exportFormInstanceMVCResourceCommand, "_language", _language);

		Locale locale = Locale.of("pt", "BR");

		List<DDMFormInstanceRecord> ddmFormInstanceRecords = new ArrayList<>();

		DDMFormInstanceRecord ddmFormInstanceRecord = Mockito.mock(
			DDMFormInstanceRecord.class);

		ddmFormInstanceRecords.add(ddmFormInstanceRecord);

		DDMForm ddmForm = DDMFormTestUtil.createDDMForm();

		DDMFormField ddmFormField1 = new DDMFormField("field1", "text");

		ddmFormField1.setFieldReference("reference1");

		ddmForm.addDDMFormField(ddmFormField1);

		DDMFormField ddmFormField2 = new DDMFormField("field2", "text");

		ddmFormField2.setFieldReference("reference2");

		ddmForm.addDDMFormField(ddmFormField2);

		Map<String, DDMFormField> ddmFormFields =
			HashMapBuilder.<String, DDMFormField>put(
				"reference1", ddmFormField1
			).put(
				"reference2", ddmFormField2
			).build();

		DDMFormValues ddmFormValues1 =
			DDMFormValuesTestUtil.createDDMFormValues(ddmForm);

		DDMFormFieldValue ddmFormFieldValue2 =
			DDMFormValuesTestUtil.createDDMFormFieldValueWithReference(
				"field2", "reference2", new UnlocalizedValue("value2"));

		ddmFormValues1.addDDMFormFieldValue(ddmFormFieldValue2);

		DDMFormInstanceRecordVersion ddmFormInstanceRecordVersion =
			Mockito.mock(DDMFormInstanceRecordVersion.class);

		Mockito.when(
			ddmFormInstanceRecord.getDDMFormValues()
		).thenReturn(
			ddmFormValues1
		);

		Mockito.when(
			_ddmFormFieldValueRenderer.render(
				Mockito.any(DDMFormFieldValue.class), Mockito.any(Locale.class))
		).thenReturn(
			"value"
		);

		Mockito.when(
			ddmFormInstanceRecord.getFormInstanceRecordVersion()
		).thenReturn(
			ddmFormInstanceRecordVersion
		);

		Mockito.when(
			ddmFormInstanceRecordVersion.getStatus()
		).thenReturn(
			WorkflowConstants.STATUS_APPROVED
		);

		Date statusDate = new Date();

		Mockito.when(
			ddmFormInstanceRecordVersion.getStatusDate()
		).thenReturn(
			statusDate
		);

		Mockito.when(
			ddmFormInstanceRecordVersion.getUserName()
		).thenReturn(
			"User Name"
		);

		Mockito.when(
			_language.get(locale, "approved")
		).thenReturn(
			"aprovado"
		);

		List<Map<String, String>> ddmFormFieldValues =
			ReflectionTestUtil.invoke(
				_exportFormInstanceMVCResourceCommand, "_getDDMFormFieldValues",
				new Class<?>[] {Map.class, List.class, Locale.class},
				ddmFormFields, ddmFormInstanceRecords, locale);

		Map<String, String> valuesMap = ddmFormFieldValues.get(0);

		Assert.assertEquals("User Name", valuesMap.get("author"));
		Assert.assertEquals(
			LocaleUtil.US.toString(), valuesMap.get("languageId"));

		Format dateTimeFormat = FastDateFormatFactoryUtil.getDateTime(locale);

		String modifiedDate = dateTimeFormat.format(statusDate);

		Assert.assertEquals(modifiedDate, valuesMap.get("modifiedDate"));

		Assert.assertEquals(StringPool.BLANK, valuesMap.get("reference1"));
		Assert.assertEquals("value", valuesMap.get("reference2"));
		Assert.assertEquals("aprovado", valuesMap.get("status"));

		InOrder inOrder = Mockito.inOrder(
			_ddmFormFieldValueRenderer, _language, ddmFormInstanceRecord,
			ddmFormInstanceRecordVersion);

		inOrder.verify(
			ddmFormInstanceRecord, Mockito.times(1)
		).getDDMFormValues();

		inOrder.verify(
			_ddmFormFieldValueRenderer, Mockito.times(1)
		).render(
			Mockito.any(DDMFormFieldValue.class), Mockito.any(Locale.class)
		);

		inOrder.verify(
			ddmFormInstanceRecord, Mockito.times(1)
		).getFormInstanceRecordVersion();

		inOrder.verify(
			ddmFormInstanceRecordVersion, Mockito.times(1)
		).getUserName();

		inOrder.verify(
			ddmFormInstanceRecordVersion, Mockito.times(1)
		).getStatusDate();

		inOrder.verify(
			ddmFormInstanceRecordVersion, Mockito.times(1)
		).getStatus();

		inOrder.verify(
			_language, Mockito.times(1)
		).get(
			locale, "approved"
		);
	}

	@Test
	public void testGetDDMFormFieldsLabel() {
		ReflectionTestUtil.setFieldValue(
			_exportFormInstanceMVCResourceCommand, "_language", _language);

		Locale locale = Locale.of("pt", "BR");

		Mockito.when(
			_language.get(locale, "status")
		).thenReturn(
			"Estado"
		);

		Mockito.when(
			_language.get(locale, "modified-date")
		).thenReturn(
			"Data de Modificação"
		);

		Mockito.when(
			_language.get(locale, "author")
		).thenReturn(
			"Autor"
		);

		Mockito.when(
			_language.get(locale, "default-language")
		).thenReturn(
			"Idioma"
		);

		LocalizedValue localizedValue1 = new LocalizedValue();

		localizedValue1.addString(locale, "Campo 1");

		Map<String, String> ddmFormFieldsLabel = ReflectionTestUtil.invoke(
			_exportFormInstanceMVCResourceCommand, "_getDDMFormFieldsLabel",
			new Class<?>[] {Map.class, Locale.class},
			HashMapBuilder.<String, DDMFormField>put(
				"field1",
				() -> {
					DDMFormField ddmFormField1 = new DDMFormField(
						"field1", "text");

					ddmFormField1.setFieldReference("reference1");
					ddmFormField1.setLabel(localizedValue1);

					return ddmFormField1;
				}
			).put(
				"field2",
				() -> {
					DDMFormField ddmFormField2 = new DDMFormField(
						"field2", "text");

					ddmFormField2.setFieldReference("reference2");

					LocalizedValue localizedValue2 = new LocalizedValue();

					localizedValue2.addString(locale, "Campo 2");

					ddmFormField2.setLabel(localizedValue2);

					return ddmFormField2;
				}
			).build(),
			locale);

		Assert.assertEquals("Autor", ddmFormFieldsLabel.get("author"));
		Assert.assertEquals("Idioma", ddmFormFieldsLabel.get("languageId"));
		Assert.assertEquals(
			"Data de Modificação", ddmFormFieldsLabel.get("modifiedDate"));
		Assert.assertEquals("Campo 1", ddmFormFieldsLabel.get("reference1"));
		Assert.assertEquals("Campo 2", ddmFormFieldsLabel.get("reference2"));
		Assert.assertEquals("Estado", ddmFormFieldsLabel.get("status"));
	}

	@Test
	public void testGetDistinctFields() throws Exception {
		ReflectionTestUtil.setFieldValue(
			_exportFormInstanceMVCResourceCommand,
			"_ddmFormInstanceVersionLocalService",
			_ddmFormInstanceVersionLocalService);

		DDMFormField ddmFormField1 = new DDMFormField("field1", "text");

		ddmFormField1.setDataType("string");
		ddmFormField1.setFieldReference("reference1");

		DDMFormField ddmFormField2 = new DDMFormField("field2", "text");

		ddmFormField2.setDataType("string");
		ddmFormField2.setFieldReference("reference2");

		DDMForm ddmForm = DDMFormTestUtil.createDDMForm();

		ddmForm.addDDMFormField(ddmFormField1);
		ddmForm.addDDMFormField(ddmFormField2);

		DDMFormInstanceVersion ddmFormInstanceVersion = Mockito.mock(
			DDMFormInstanceVersion.class);

		DDMStructureVersion ddmStructureVersion = Mockito.mock(
			DDMStructureVersion.class);

		Mockito.when(
			ddmStructureVersion.getDDMForm()
		).thenReturn(
			ddmForm
		);

		Mockito.when(
			ddmFormInstanceVersion.getStructureVersion()
		).thenReturn(
			ddmStructureVersion
		);

		Mockito.when(
			_ddmFormInstanceVersionLocalService.getFormInstanceVersions(
				1, QueryUtil.ALL_POS, QueryUtil.ALL_POS, null)
		).thenReturn(
			ListUtil.fromArray(ddmFormInstanceVersion)
		);

		Map<String, DDMFormField> distinctFields = ReflectionTestUtil.invoke(
			_exportFormInstanceMVCResourceCommand, "_getDistinctFields",
			new Class<?>[] {long.class}, 1L);

		Assert.assertEquals(ddmFormField1, distinctFields.get("reference1"));
		Assert.assertEquals(ddmFormField2, distinctFields.get("reference2"));

		InOrder inOrder = Mockito.inOrder(
			_ddmFormInstanceVersionLocalService, ddmFormInstanceVersion,
			ddmStructureVersion);

		inOrder.verify(
			_ddmFormInstanceVersionLocalService, Mockito.times(1)
		).getFormInstanceVersions(
			1, QueryUtil.ALL_POS, QueryUtil.ALL_POS, null
		);

		inOrder.verify(
			ddmFormInstanceVersion, Mockito.times(1)
		).getStructureVersion();

		inOrder.verify(
			ddmStructureVersion, Mockito.times(1)
		).getDDMForm();
	}

	@Test
	public void testGetNontransientDDMFormFieldsReferencesMap() {
		DDMStructureVersion ddmStructureVersion = Mockito.mock(
			DDMStructureVersion.class);

		DDMForm ddmForm = Mockito.mock(DDMForm.class);

		Mockito.when(
			ddmStructureVersion.getDDMForm()
		).thenReturn(
			ddmForm
		);

		ReflectionTestUtil.invoke(
			_exportFormInstanceMVCResourceCommand,
			"_getNontransientDDMFormFieldsReferencesMap",
			new Class<?>[] {DDMStructureVersion.class}, ddmStructureVersion);

		InOrder inOrder = Mockito.inOrder(ddmStructureVersion, ddmForm);

		inOrder.verify(
			ddmStructureVersion, Mockito.times(1)
		).getDDMForm();

		inOrder.verify(
			ddmForm, Mockito.times(1)
		).getNontransientDDMFormFieldsReferencesMap(
			true
		);
	}

	@Test
	public void testGetStructureVersions() throws Exception {
		ReflectionTestUtil.setFieldValue(
			_exportFormInstanceMVCResourceCommand,
			"_ddmFormInstanceVersionLocalService",
			_ddmFormInstanceVersionLocalService);

		List<DDMFormInstanceVersion> ddmFormInstanceVersions =
			new ArrayList<>();

		DDMFormInstanceVersion ddmFormInstanceVersion = Mockito.mock(
			DDMFormInstanceVersion.class);

		ddmFormInstanceVersions.add(ddmFormInstanceVersion);

		Mockito.when(
			_ddmFormInstanceVersionLocalService.getFormInstanceVersions(
				1, QueryUtil.ALL_POS, QueryUtil.ALL_POS, null)
		).thenReturn(
			ddmFormInstanceVersions
		);

		DDMStructureVersion ddmStructureVersion = Mockito.mock(
			DDMStructureVersion.class);

		Mockito.when(
			ddmFormInstanceVersion.getStructureVersion()
		).thenReturn(
			ddmStructureVersion
		);

		List<DDMStructureVersion> ddmStructureVersions =
			ReflectionTestUtil.invoke(
				_exportFormInstanceMVCResourceCommand, "_getStructureVersions",
				new Class<?>[] {long.class}, 1L);

		Assert.assertEquals(ddmStructureVersion, ddmStructureVersions.get(0));

		InOrder inOrder = Mockito.inOrder(
			_ddmFormInstanceVersionLocalService, ddmFormInstanceVersion);

		inOrder.verify(
			_ddmFormInstanceVersionLocalService, Mockito.times(1)
		).getFormInstanceVersions(
			1, QueryUtil.ALL_POS, QueryUtil.ALL_POS, null
		);

		inOrder.verify(
			ddmFormInstanceVersion, Mockito.times(1)
		).getStructureVersion();
	}

	@Test
	public void testWrite() throws Exception {
		ReflectionTestUtil.setFieldValue(
			_exportFormInstanceMVCResourceCommand,
			"_ddmFormInstanceRecordWriterRegistry",
			_ddmFormInstanceRecordWriterRegistry);

		DDMFormInstanceRecordWriter ddmFormInstanceRecordWriter = Mockito.mock(
			DDMFormInstanceRecordWriter.class);

		Mockito.when(
			_ddmFormInstanceRecordWriterRegistry.getDDMFormInstanceRecordWriter(
				"txt")
		).thenReturn(
			ddmFormInstanceRecordWriter
		);

		DDMFormInstanceRecordWriterResponse.Builder builder =
			DDMFormInstanceRecordWriterResponse.Builder.newBuilder(
				new byte[] {1, 2, 3});

		Mockito.when(
			ddmFormInstanceRecordWriter.write(
				Mockito.any(DDMFormInstanceRecordWriterRequest.class))
		).thenReturn(
			builder.build()
		);

		byte[] content = ReflectionTestUtil.invoke(
			_exportFormInstanceMVCResourceCommand, "_write",
			new Class<?>[] {Map.class, Map.class, List.class, String.class},
			Collections.emptyMap(), Collections.emptyMap(),
			Collections.emptyList(), "txt");

		Assert.assertArrayEquals(new byte[] {1, 2, 3}, content);

		InOrder inOrder = Mockito.inOrder(
			_ddmFormInstanceRecordWriterRegistry, ddmFormInstanceRecordWriter);

		inOrder.verify(
			_ddmFormInstanceRecordWriterRegistry, Mockito.times(1)
		).getDDMFormInstanceRecordWriter(
			"txt"
		);

		inOrder.verify(
			ddmFormInstanceRecordWriter, Mockito.times(1)
		).write(
			Mockito.any(DDMFormInstanceRecordWriterRequest.class)
		);
	}

	private void _setUpDDMFormFieldTypeServicesRegistry() throws Exception {
		Mockito.when(
			_ddmFormFieldTypeServicesRegistry.getDDMFormFieldValueRenderer(
				DDMFormFieldTypeConstants.TEXT)
		).thenReturn(
			_ddmFormFieldValueRenderer
		);

		ReflectionTestUtil.setFieldValue(
			_exportFormInstanceMVCResourceCommand,
			"_ddmFormFieldTypeServicesRegistry",
			_ddmFormFieldTypeServicesRegistry);
	}

	private void _setUpFastDateFormatFactoryUtil() {
		FastDateFormatFactoryUtil fastDateFormatFactoryUtil =
			new FastDateFormatFactoryUtil();

		fastDateFormatFactoryUtil.setFastDateFormatFactory(
			new FastDateFormatFactoryImpl());
	}

	private void _setUpHtmlUtilMockedStatic() throws Exception {
		_htmlUtilMockedStatic.when(
			() -> HtmlUtil.unescape(Mockito.anyString())
		).thenAnswer(
			invocation -> invocation.getArguments()[0]
		);
	}

	private void _setUpLanguageUtil() {
		LanguageUtil languageUtil = new LanguageUtil();

		languageUtil.setLanguage(_language);
	}

	private void _testGetDDMFormFieldValue(
			DDMFormFieldValue ddmFormFieldValue, int expectedTimes,
			String expectedValue)
		throws Exception {

		DDMFormField ddmFormField = new DDMFormField(
			RandomTestUtil.randomString(), DDMFormFieldTypeConstants.TEXT);

		Assert.assertEquals(
			expectedValue,
			ReflectionTestUtil.invoke(
				_exportFormInstanceMVCResourceCommand, "_getDDMFormFieldValue",
				new Class<?>[] {DDMFormField.class, Map.class, Locale.class},
				ddmFormField,
				Collections.singletonMap(
					ddmFormField.getFieldReference(),
					ListUtil.fromArray(ddmFormFieldValue)),
				LocaleUtil.BRAZIL));

		Mockito.verify(
			_ddmFormFieldTypeServicesRegistry, Mockito.times(expectedTimes)
		).getDDMFormFieldValueRenderer(
			DDMFormFieldTypeConstants.TEXT
		);

		Mockito.verify(
			_ddmFormFieldValueRenderer, Mockito.times(expectedTimes)
		).render(
			ddmFormFieldValue, LocaleUtil.BRAZIL
		);

		_htmlUtilMockedStatic.verify(() -> HtmlUtil.unescape(expectedValue));
	}

	private final DDMFormFieldTypeServicesRegistry
		_ddmFormFieldTypeServicesRegistry = Mockito.mock(
			DDMFormFieldTypeServicesRegistry.class);
	private final DDMFormFieldValueRenderer _ddmFormFieldValueRenderer =
		Mockito.mock(DDMFormFieldValueRenderer.class);
	private final DDMFormInstanceRecordLocalService
		_ddmFormInstanceRecordLocalService = Mockito.mock(
			DDMFormInstanceRecordLocalService.class);
	private final DDMFormInstanceRecordWriterRegistry
		_ddmFormInstanceRecordWriterRegistry = Mockito.mock(
			DDMFormInstanceRecordWriterRegistry.class);
	private final DDMFormInstanceVersionLocalService
		_ddmFormInstanceVersionLocalService = Mockito.mock(
			DDMFormInstanceVersionLocalService.class);
	private final ExportFormInstanceMVCResourceCommand
		_exportFormInstanceMVCResourceCommand =
			new ExportFormInstanceMVCResourceCommand();
	private final MockedStatic<HtmlUtil> _htmlUtilMockedStatic =
		Mockito.mockStatic(HtmlUtil.class);
	private final Language _language = Mockito.mock(Language.class);

}