/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.dynamic.data.mapping.form.web.internal.portlet.action;

import com.liferay.dynamic.data.mapping.constants.DDMPortletKeys;
import com.liferay.dynamic.data.mapping.form.field.type.DDMFormFieldTypeServicesRegistry;
import com.liferay.dynamic.data.mapping.form.field.type.DDMFormFieldValueRenderer;
import com.liferay.dynamic.data.mapping.form.web.internal.configuration.DDMFormWebConfiguration;
import com.liferay.dynamic.data.mapping.io.exporter.DDMFormInstanceRecordWriter;
import com.liferay.dynamic.data.mapping.io.exporter.DDMFormInstanceRecordWriterRegistry;
import com.liferay.dynamic.data.mapping.io.exporter.DDMFormInstanceRecordWriterRequest;
import com.liferay.dynamic.data.mapping.io.exporter.DDMFormInstanceRecordWriterResponse;
import com.liferay.dynamic.data.mapping.model.DDMForm;
import com.liferay.dynamic.data.mapping.model.DDMFormField;
import com.liferay.dynamic.data.mapping.model.DDMFormInstance;
import com.liferay.dynamic.data.mapping.model.DDMFormInstanceRecord;
import com.liferay.dynamic.data.mapping.model.DDMFormInstanceRecordVersion;
import com.liferay.dynamic.data.mapping.model.DDMStructureVersion;
import com.liferay.dynamic.data.mapping.model.LocalizedValue;
import com.liferay.dynamic.data.mapping.service.DDMFormInstanceRecordLocalService;
import com.liferay.dynamic.data.mapping.service.DDMFormInstanceService;
import com.liferay.dynamic.data.mapping.service.DDMFormInstanceVersionLocalService;
import com.liferay.dynamic.data.mapping.storage.DDMFormFieldValue;
import com.liferay.dynamic.data.mapping.storage.DDMFormValues;
import com.liferay.dynamic.data.mapping.util.comparator.DDMFormInstanceRecordIdComparator;
import com.liferay.dynamic.data.mapping.util.comparator.DDMFormInstanceRecordModifiedDateComparator;
import com.liferay.dynamic.data.mapping.util.comparator.FormInstanceVersionVersionComparator;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.portlet.PortletResponseUtil;
import com.liferay.portal.kernel.portlet.SearchOrderByUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.BaseMVCResourceCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.FastDateFormatFactoryUtil;
import com.liferay.portal.kernel.util.HtmlUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MimeTypesUtil;
import com.liferay.portal.kernel.util.OrderByComparator;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;

import jakarta.portlet.ResourceRequest;
import jakarta.portlet.ResourceResponse;

import java.text.Format;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Marcellus Tavares
 */
@Component(
	configurationPid = "com.liferay.dynamic.data.mapping.form.web.internal.configuration.DDMFormWebConfiguration",
	property = {
		"jakarta.portlet.name=" + DDMPortletKeys.DYNAMIC_DATA_MAPPING_FORM_ADMIN,
		"mvc.command.name=/dynamic_data_mapping_form/export_form_instance"
	},
	service = MVCResourceCommand.class
)
public class ExportFormInstanceMVCResourceCommand
	extends BaseMVCResourceCommand {

	@Activate
	@Modified
	protected void activate(Map<String, Object> properties) {
		_ddmFormWebConfiguration = ConfigurableUtil.createConfigurable(
			DDMFormWebConfiguration.class, properties);
	}

	@Override
	protected void doServeResource(
			ResourceRequest resourceRequest, ResourceResponse resourceResponse)
		throws Exception {

		String fileExtension = ParamUtil.getString(
			resourceRequest, "fileExtension");

		if (StringUtil.equals(fileExtension, "csv") &&
			StringUtil.equals(
				_ddmFormWebConfiguration.csvExport(), "disabled")) {

			return;
		}

		ThemeDisplay themeDisplay = (ThemeDisplay)resourceRequest.getAttribute(
			WebKeys.THEME_DISPLAY);

		long formInstanceId = ParamUtil.getLong(
			resourceRequest, "formInstanceId");

		byte[] content = null;

		try {
			content = _export(
				formInstanceId, themeDisplay.getLocale(),
				_getOrderByComparator(resourceRequest), fileExtension);
		}
		catch (Exception exception) {
			content = new byte[0];

			_log.error(exception);
		}

		DDMFormInstance formInstance = _ddmFormInstanceService.getFormInstance(
			formInstanceId);

		String fileName =
			formInstance.getName(themeDisplay.getLocale()) + CharPool.PERIOD +
				fileExtension;

		PortletResponseUtil.sendFile(
			resourceRequest, resourceResponse, fileName, content,
			MimeTypesUtil.getContentType(fileName));
	}

	private byte[] _export(
			long ddmFormInstanceId, Locale locale,
			OrderByComparator<DDMFormInstanceRecord> orderByComparator,
			String type)
		throws Exception {

		List<DDMFormInstanceRecord> ddmFormInstanceRecords =
			_ddmFormInstanceRecordLocalService.getFormInstanceRecords(
				ddmFormInstanceId, WorkflowConstants.STATUS_APPROVED,
				QueryUtil.ALL_POS, QueryUtil.ALL_POS, orderByComparator);

		Map<String, DDMFormField> ddmFormFields = _getDistinctFields(
			ddmFormInstanceId);

		return _write(
			ddmFormFields, _getDDMFormFieldsLabel(ddmFormFields, locale),
			_getDDMFormFieldValues(
				ddmFormFields, ddmFormInstanceRecords, locale),
			type);
	}

	private String _getDDMFormFieldValue(
		DDMFormField ddmFormField,
		Map<String, List<DDMFormFieldValue>> ddmFormFieldValueMap,
		Locale locale) {

		List<DDMFormFieldValue> ddmFormFieldValues = ddmFormFieldValueMap.get(
			ddmFormField.getFieldReference());

		DDMFormFieldValueRenderer ddmFormFieldValueRenderer =
			_ddmFormFieldTypeServicesRegistry.getDDMFormFieldValueRenderer(
				ddmFormField.getType());

		StringBundler sb = new StringBundler(2 * ddmFormFieldValues.size());

		for (DDMFormFieldValue ddmFormFieldValue : ddmFormFieldValues) {
			String value = ddmFormFieldValueRenderer.render(
				ddmFormFieldValue, locale);

			if (value != null) {
				sb.append(value);
			}
			else {
				sb.append(StringPool.BLANK);
			}

			sb.append(StringPool.COMMA_AND_SPACE);
		}

		sb.setIndex(sb.index() - 1);

		return HtmlUtil.unescape(sb.toString());
	}

	private List<Map<String, String>> _getDDMFormFieldValues(
			Map<String, DDMFormField> ddmFormFields,
			List<DDMFormInstanceRecord> ddmFormInstanceRecords, Locale locale)
		throws Exception {

		Format dateTimeFormat = FastDateFormatFactoryUtil.getDateTime(locale);

		return TransformUtil.transform(
			ddmFormInstanceRecords,
			ddmFormInstanceRecord -> {
				DDMFormValues ddmFormValues =
					ddmFormInstanceRecord.getDDMFormValues();

				Map<String, List<DDMFormFieldValue>> ddmFormFieldValuesMap =
					ddmFormValues.getDDMFormFieldValuesReferencesMap(true);

				Map<String, String> ddmFormFieldsValue = new LinkedHashMap<>();

				for (Map.Entry<String, DDMFormField> entry :
						ddmFormFields.entrySet()) {

					if (!ddmFormFieldValuesMap.containsKey(entry.getKey())) {
						ddmFormFieldsValue.put(
							entry.getKey(), StringPool.BLANK);
					}
					else {
						ddmFormFieldsValue.put(
							entry.getKey(),
							_getDDMFormFieldValue(
								entry.getValue(), ddmFormFieldValuesMap,
								ddmFormValues.getDefaultLocale()));
					}
				}

				DDMFormInstanceRecordVersion ddmFormInstanceRecordVersion =
					ddmFormInstanceRecord.getFormInstanceRecordVersion();

				ddmFormFieldsValue.put(
					_KEY_AUTHOR, ddmFormInstanceRecordVersion.getUserName());

				ddmFormFieldsValue.put(
					_KEY_LANGUAGE_ID,
					LocaleUtil.toLanguageId(ddmFormValues.getDefaultLocale()));
				ddmFormFieldsValue.put(
					_KEY_MODIFIED_DATE,
					dateTimeFormat.format(
						ddmFormInstanceRecordVersion.getStatusDate()));
				ddmFormFieldsValue.put(
					_KEY_STATUS,
					_language.get(
						locale,
						WorkflowConstants.getStatusLabel(
							ddmFormInstanceRecordVersion.getStatus())));

				return ddmFormFieldsValue;
			});
	}

	private Map<String, String> _getDDMFormFieldsLabel(
		Map<String, DDMFormField> ddmFormFieldMap, Locale locale) {

		Map<String, String> ddmFormFieldsLabel = new LinkedHashMap<>();

		for (DDMFormField ddmFormField : ddmFormFieldMap.values()) {
			LocalizedValue localizedValue = ddmFormField.getLabel();

			ddmFormFieldsLabel.put(
				ddmFormField.getFieldReference(),
				localizedValue.getString(locale));
		}

		ddmFormFieldsLabel.put(_KEY_AUTHOR, _language.get(locale, _KEY_AUTHOR));
		ddmFormFieldsLabel.put(
			_KEY_LANGUAGE_ID, _language.get(locale, "default-language"));
		ddmFormFieldsLabel.put(
			_KEY_MODIFIED_DATE, _language.get(locale, "modified-date"));
		ddmFormFieldsLabel.put(_KEY_STATUS, _language.get(locale, _KEY_STATUS));

		return ddmFormFieldsLabel;
	}

	private Map<String, DDMFormField> _getDistinctFields(long ddmFormInstanceId)
		throws Exception {

		Map<String, DDMFormField> ddmFormFields = new LinkedHashMap<>();

		for (DDMStructureVersion ddmStructureVersion :
				_getStructureVersions(ddmFormInstanceId)) {

			Map<String, DDMFormField> map =
				_getNontransientDDMFormFieldsReferencesMap(ddmStructureVersion);

			for (Map.Entry<String, DDMFormField> entry : map.entrySet()) {
				ddmFormFields.putIfAbsent(entry.getKey(), entry.getValue());
			}
		}

		return ddmFormFields;
	}

	private Map<String, DDMFormField>
		_getNontransientDDMFormFieldsReferencesMap(
			DDMStructureVersion ddmStructureVersion) {

		DDMForm ddmForm = ddmStructureVersion.getDDMForm();

		return ddmForm.getNontransientDDMFormFieldsReferencesMap(true);
	}

	private OrderByComparator<DDMFormInstanceRecord> _getOrderByComparator(
		ResourceRequest resourceRequest) {

		boolean orderByAsc = false;

		String orderByType = SearchOrderByUtil.getOrderByType(
			resourceRequest, DDMPortletKeys.DYNAMIC_DATA_MAPPING_FORM_ADMIN,
			"view-entries-order-by-type", "asc");

		if (orderByType.equals("asc")) {
			orderByAsc = true;
		}

		String orderByCol = SearchOrderByUtil.getOrderByCol(
			resourceRequest, DDMPortletKeys.DYNAMIC_DATA_MAPPING_FORM_ADMIN,
			"view-entries-order-by-col", "modified-date");

		if (orderByCol.equals("modified-date")) {
			return new DDMFormInstanceRecordModifiedDateComparator(orderByAsc);
		}

		return DDMFormInstanceRecordIdComparator.getInstance(orderByAsc);
	}

	private List<DDMStructureVersion> _getStructureVersions(
			long ddmFormInstanceId)
		throws Exception {

		return TransformUtil.transform(
			ListUtil.sort(
				_ddmFormInstanceVersionLocalService.getFormInstanceVersions(
					ddmFormInstanceId, QueryUtil.ALL_POS, QueryUtil.ALL_POS,
					null),
				new FormInstanceVersionVersionComparator()),
			ddmFormInstanceVersion ->
				ddmFormInstanceVersion.getStructureVersion());
	}

	private byte[] _write(
			Map<String, DDMFormField> ddmFormFields,
			Map<String, String> ddmFormFieldsLabel,
			List<Map<String, String>> ddmFormFieldValues, String type)
		throws Exception {

		DDMFormInstanceRecordWriter ddmFormInstanceRecordWriter =
			_ddmFormInstanceRecordWriterRegistry.getDDMFormInstanceRecordWriter(
				type);

		DDMFormInstanceRecordWriterResponse
			ddmFormInstanceRecordWriterResponse =
				ddmFormInstanceRecordWriter.write(
					DDMFormInstanceRecordWriterRequest.Builder.newBuilder(
						ddmFormFieldsLabel, ddmFormFieldValues
					).withDDMFormFields(
						ddmFormFields
					).build());

		return ddmFormInstanceRecordWriterResponse.getContent();
	}

	private static final String _KEY_AUTHOR = "author";

	private static final String _KEY_LANGUAGE_ID = "languageId";

	private static final String _KEY_MODIFIED_DATE = "modifiedDate";

	private static final String _KEY_STATUS = "status";

	private static final Log _log = LogFactoryUtil.getLog(
		ExportFormInstanceMVCResourceCommand.class);

	@Reference
	private DDMFormFieldTypeServicesRegistry _ddmFormFieldTypeServicesRegistry;

	@Reference
	private DDMFormInstanceRecordLocalService
		_ddmFormInstanceRecordLocalService;

	@Reference
	private DDMFormInstanceRecordWriterRegistry
		_ddmFormInstanceRecordWriterRegistry;

	@Reference
	private DDMFormInstanceService _ddmFormInstanceService;

	@Reference
	private DDMFormInstanceVersionLocalService
		_ddmFormInstanceVersionLocalService;

	private volatile DDMFormWebConfiguration _ddmFormWebConfiguration;

	@Reference
	private Language _language;

}