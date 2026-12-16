/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.json;

import com.liferay.portal.kernel.template.TemplateRestricted;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.osgi.annotation.versioning.ProviderType;

/**
 * @author Brian Wing Shun Chan
 */
@ProviderType
public interface JSONFactory {

	public String convertJSONMLArrayToXML(String jsonml);

	public String convertJSONMLObjectToXML(String jsonml);

	public String convertXMLtoJSONMLArray(String xml);

	public String convertXMLtoJSONMLObject(String xml);

	public JSONArray createJSONArray();

	public JSONArray createJSONArray(Collection<?> collection);

	public JSONArray createJSONArray(String json) throws JSONException;

	public <T> JSONArray createJSONArray(T[] array);

	@TemplateRestricted
	public <T> JSONDeserializer<T> createJSONDeserializer();

	public JSONObject createJSONObject();

	public JSONObject createJSONObject(Map<?, ?> map);

	public JSONObject createJSONObject(String json) throws JSONException;

	@TemplateRestricted
	public JSONSerializer createJSONSerializer();

	public JSONTransformer createJavaScriptNormalizerJSONTransformer(
		List<String> javaScriptAttributes);

	@TemplateRestricted
	public Object deserialize(JSONObject jsonObject);

	@TemplateRestricted
	public Object deserialize(String json);

	public String getNullJSON();

	public JSONObject getUnmodifiableJSONObject();

	@TemplateRestricted
	public Object looseDeserialize(String json);

	@TemplateRestricted
	public <T> T looseDeserialize(String json, Class<T> clazz);

	@TemplateRestricted
	public String looseSerialize(Object object);

	@TemplateRestricted
	public String looseSerialize(
		Object object, JSONTransformer jsonTransformer, Class<?> clazz);

	@TemplateRestricted
	public String looseSerialize(Object object, String... includes);

	@TemplateRestricted
	public String looseSerializeDeep(Object object);

	@TemplateRestricted
	public String looseSerializeDeep(
		Object object, JSONTransformer jsonTransformer, Class<?> clazz);

	public JSONObject safeCreateJSONObject(String json);

	public JSONObject safeCreateJSONObject(String json, boolean strict);

	@TemplateRestricted
	public String serialize(Object object);

	public String serializeThrowable(Throwable throwable);

	public String toString(JSONObject jsonObject);

}