/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.model;

import com.liferay.portal.kernel.model.ModelWrapper;
import com.liferay.portal.kernel.model.wrapper.BaseModelWrapper;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * <p>
 * This class is a wrapper for {@link LayoutSEOStructuredData}.
 * </p>
 *
 * @author Brian Wing Shun Chan
 * @see LayoutSEOStructuredData
 * @generated
 */
public class LayoutSEOStructuredDataWrapper
	extends BaseModelWrapper<LayoutSEOStructuredData>
	implements LayoutSEOStructuredData, ModelWrapper<LayoutSEOStructuredData> {

	public LayoutSEOStructuredDataWrapper(
		LayoutSEOStructuredData layoutSEOStructuredData) {

		super(layoutSEOStructuredData);
	}

	@Override
	public Map<String, Object> getModelAttributes() {
		Map<String, Object> attributes = new HashMap<String, Object>();

		attributes.put("mvccVersion", getMvccVersion());
		attributes.put("ctCollectionId", getCtCollectionId());
		attributes.put(
			"layoutSEOStructuredDataId", getLayoutSEOStructuredDataId());
		attributes.put("groupId", getGroupId());
		attributes.put("companyId", getCompanyId());
		attributes.put("userId", getUserId());
		attributes.put("userName", getUserName());
		attributes.put("createDate", getCreateDate());
		attributes.put("modifiedDate", getModifiedDate());
		attributes.put("classNameId", getClassNameId());
		attributes.put("classPK", getClassPK());
		attributes.put("data", getData());

		return attributes;
	}

	@Override
	public void setModelAttributes(Map<String, Object> attributes) {
		Long mvccVersion = (Long)attributes.get("mvccVersion");

		if (mvccVersion != null) {
			setMvccVersion(mvccVersion);
		}

		Long ctCollectionId = (Long)attributes.get("ctCollectionId");

		if (ctCollectionId != null) {
			setCtCollectionId(ctCollectionId);
		}

		Long layoutSEOStructuredDataId = (Long)attributes.get(
			"layoutSEOStructuredDataId");

		if (layoutSEOStructuredDataId != null) {
			setLayoutSEOStructuredDataId(layoutSEOStructuredDataId);
		}

		Long groupId = (Long)attributes.get("groupId");

		if (groupId != null) {
			setGroupId(groupId);
		}

		Long companyId = (Long)attributes.get("companyId");

		if (companyId != null) {
			setCompanyId(companyId);
		}

		Long userId = (Long)attributes.get("userId");

		if (userId != null) {
			setUserId(userId);
		}

		String userName = (String)attributes.get("userName");

		if (userName != null) {
			setUserName(userName);
		}

		Date createDate = (Date)attributes.get("createDate");

		if (createDate != null) {
			setCreateDate(createDate);
		}

		Date modifiedDate = (Date)attributes.get("modifiedDate");

		if (modifiedDate != null) {
			setModifiedDate(modifiedDate);
		}

		Long classNameId = (Long)attributes.get("classNameId");

		if (classNameId != null) {
			setClassNameId(classNameId);
		}

		Long classPK = (Long)attributes.get("classPK");

		if (classPK != null) {
			setClassPK(classPK);
		}

		String data = (String)attributes.get("data");

		if (data != null) {
			setData(data);
		}
	}

	@Override
	public LayoutSEOStructuredData cloneWithOriginalValues() {
		return wrap(model.cloneWithOriginalValues());
	}

	/**
	 * Returns the fully qualified class name of this layout seo structured data.
	 *
	 * @return the fully qualified class name of this layout seo structured data
	 */
	@Override
	public String getClassName() {
		return model.getClassName();
	}

	/**
	 * Returns the class name ID of this layout seo structured data.
	 *
	 * @return the class name ID of this layout seo structured data
	 */
	@Override
	public long getClassNameId() {
		return model.getClassNameId();
	}

	/**
	 * Returns the class pk of this layout seo structured data.
	 *
	 * @return the class pk of this layout seo structured data
	 */
	@Override
	public long getClassPK() {
		return model.getClassPK();
	}

	/**
	 * Returns the company ID of this layout seo structured data.
	 *
	 * @return the company ID of this layout seo structured data
	 */
	@Override
	public long getCompanyId() {
		return model.getCompanyId();
	}

	/**
	 * Returns the create date of this layout seo structured data.
	 *
	 * @return the create date of this layout seo structured data
	 */
	@Override
	public Date getCreateDate() {
		return model.getCreateDate();
	}

	/**
	 * Returns the ct collection ID of this layout seo structured data.
	 *
	 * @return the ct collection ID of this layout seo structured data
	 */
	@Override
	public long getCtCollectionId() {
		return model.getCtCollectionId();
	}

	/**
	 * Returns the data of this layout seo structured data.
	 *
	 * @return the data of this layout seo structured data
	 */
	@Override
	public String getData() {
		return model.getData();
	}

	/**
	 * Returns the group ID of this layout seo structured data.
	 *
	 * @return the group ID of this layout seo structured data
	 */
	@Override
	public long getGroupId() {
		return model.getGroupId();
	}

	/**
	 * Returns the layout seo structured data ID of this layout seo structured data.
	 *
	 * @return the layout seo structured data ID of this layout seo structured data
	 */
	@Override
	public long getLayoutSEOStructuredDataId() {
		return model.getLayoutSEOStructuredDataId();
	}

	/**
	 * Returns the modified date of this layout seo structured data.
	 *
	 * @return the modified date of this layout seo structured data
	 */
	@Override
	public Date getModifiedDate() {
		return model.getModifiedDate();
	}

	/**
	 * Returns the mvcc version of this layout seo structured data.
	 *
	 * @return the mvcc version of this layout seo structured data
	 */
	@Override
	public long getMvccVersion() {
		return model.getMvccVersion();
	}

	/**
	 * Returns the primary key of this layout seo structured data.
	 *
	 * @return the primary key of this layout seo structured data
	 */
	@Override
	public long getPrimaryKey() {
		return model.getPrimaryKey();
	}

	/**
	 * Returns the user ID of this layout seo structured data.
	 *
	 * @return the user ID of this layout seo structured data
	 */
	@Override
	public long getUserId() {
		return model.getUserId();
	}

	/**
	 * Returns the user name of this layout seo structured data.
	 *
	 * @return the user name of this layout seo structured data
	 */
	@Override
	public String getUserName() {
		return model.getUserName();
	}

	/**
	 * Returns the user uuid of this layout seo structured data.
	 *
	 * @return the user uuid of this layout seo structured data
	 */
	@Override
	public String getUserUuid() {
		return model.getUserUuid();
	}

	@Override
	public void persist() {
		model.persist();
	}

	@Override
	public void setClassName(String className) {
		model.setClassName(className);
	}

	/**
	 * Sets the class name ID of this layout seo structured data.
	 *
	 * @param classNameId the class name ID of this layout seo structured data
	 */
	@Override
	public void setClassNameId(long classNameId) {
		model.setClassNameId(classNameId);
	}

	/**
	 * Sets the class pk of this layout seo structured data.
	 *
	 * @param classPK the class pk of this layout seo structured data
	 */
	@Override
	public void setClassPK(long classPK) {
		model.setClassPK(classPK);
	}

	/**
	 * Sets the company ID of this layout seo structured data.
	 *
	 * @param companyId the company ID of this layout seo structured data
	 */
	@Override
	public void setCompanyId(long companyId) {
		model.setCompanyId(companyId);
	}

	/**
	 * Sets the create date of this layout seo structured data.
	 *
	 * @param createDate the create date of this layout seo structured data
	 */
	@Override
	public void setCreateDate(Date createDate) {
		model.setCreateDate(createDate);
	}

	/**
	 * Sets the ct collection ID of this layout seo structured data.
	 *
	 * @param ctCollectionId the ct collection ID of this layout seo structured data
	 */
	@Override
	public void setCtCollectionId(long ctCollectionId) {
		model.setCtCollectionId(ctCollectionId);
	}

	/**
	 * Sets the data of this layout seo structured data.
	 *
	 * @param data the data of this layout seo structured data
	 */
	@Override
	public void setData(String data) {
		model.setData(data);
	}

	/**
	 * Sets the group ID of this layout seo structured data.
	 *
	 * @param groupId the group ID of this layout seo structured data
	 */
	@Override
	public void setGroupId(long groupId) {
		model.setGroupId(groupId);
	}

	/**
	 * Sets the layout seo structured data ID of this layout seo structured data.
	 *
	 * @param layoutSEOStructuredDataId the layout seo structured data ID of this layout seo structured data
	 */
	@Override
	public void setLayoutSEOStructuredDataId(long layoutSEOStructuredDataId) {
		model.setLayoutSEOStructuredDataId(layoutSEOStructuredDataId);
	}

	/**
	 * Sets the modified date of this layout seo structured data.
	 *
	 * @param modifiedDate the modified date of this layout seo structured data
	 */
	@Override
	public void setModifiedDate(Date modifiedDate) {
		model.setModifiedDate(modifiedDate);
	}

	/**
	 * Sets the mvcc version of this layout seo structured data.
	 *
	 * @param mvccVersion the mvcc version of this layout seo structured data
	 */
	@Override
	public void setMvccVersion(long mvccVersion) {
		model.setMvccVersion(mvccVersion);
	}

	/**
	 * Sets the primary key of this layout seo structured data.
	 *
	 * @param primaryKey the primary key of this layout seo structured data
	 */
	@Override
	public void setPrimaryKey(long primaryKey) {
		model.setPrimaryKey(primaryKey);
	}

	/**
	 * Sets the user ID of this layout seo structured data.
	 *
	 * @param userId the user ID of this layout seo structured data
	 */
	@Override
	public void setUserId(long userId) {
		model.setUserId(userId);
	}

	/**
	 * Sets the user name of this layout seo structured data.
	 *
	 * @param userName the user name of this layout seo structured data
	 */
	@Override
	public void setUserName(String userName) {
		model.setUserName(userName);
	}

	/**
	 * Sets the user uuid of this layout seo structured data.
	 *
	 * @param userUuid the user uuid of this layout seo structured data
	 */
	@Override
	public void setUserUuid(String userUuid) {
		model.setUserUuid(userUuid);
	}

	@Override
	public String toXmlString() {
		return model.toXmlString();
	}

	@Override
	public Map<String, Function<LayoutSEOStructuredData, Object>>
		getAttributeGetterFunctions() {

		return model.getAttributeGetterFunctions();
	}

	@Override
	public Map<String, BiConsumer<LayoutSEOStructuredData, Object>>
		getAttributeSetterBiConsumers() {

		return model.getAttributeSetterBiConsumers();
	}

	@Override
	protected LayoutSEOStructuredDataWrapper wrap(
		LayoutSEOStructuredData layoutSEOStructuredData) {

		return new LayoutSEOStructuredDataWrapper(layoutSEOStructuredData);
	}

}
// LIFERAY-SERVICE-BUILDER-HASH:106030060