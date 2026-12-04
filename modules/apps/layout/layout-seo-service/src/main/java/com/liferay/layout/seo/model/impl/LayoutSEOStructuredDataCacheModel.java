/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.model.impl;

import com.liferay.layout.seo.model.LayoutSEOStructuredData;
import com.liferay.petra.lang.HashUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.CacheModel;
import com.liferay.portal.kernel.model.MVCCModel;

import java.io.Externalizable;
import java.io.IOException;
import java.io.ObjectInput;
import java.io.ObjectOutput;

import java.util.Date;

/**
 * The cache model class for representing LayoutSEOStructuredData in entity cache.
 *
 * @author Brian Wing Shun Chan
 * @generated
 */
public class LayoutSEOStructuredDataCacheModel
	implements CacheModel<LayoutSEOStructuredData>, Externalizable, MVCCModel {

	@Override
	public boolean equals(Object object) {
		if (this == object) {
			return true;
		}

		if (!(object instanceof LayoutSEOStructuredDataCacheModel)) {
			return false;
		}

		LayoutSEOStructuredDataCacheModel layoutSEOStructuredDataCacheModel =
			(LayoutSEOStructuredDataCacheModel)object;

		if ((layoutSEOStructuredDataId ==
				layoutSEOStructuredDataCacheModel.layoutSEOStructuredDataId) &&
			(mvccVersion == layoutSEOStructuredDataCacheModel.mvccVersion)) {

			return true;
		}

		return false;
	}

	@Override
	public int hashCode() {
		int hashCode = HashUtil.hash(0, layoutSEOStructuredDataId);

		return HashUtil.hash(hashCode, mvccVersion);
	}

	@Override
	public long getMvccVersion() {
		return mvccVersion;
	}

	@Override
	public void setMvccVersion(long mvccVersion) {
		this.mvccVersion = mvccVersion;
	}

	@Override
	public String toString() {
		StringBundler sb = new StringBundler(25);

		sb.append("{mvccVersion=");
		sb.append(mvccVersion);
		sb.append(", ctCollectionId=");
		sb.append(ctCollectionId);
		sb.append(", layoutSEOStructuredDataId=");
		sb.append(layoutSEOStructuredDataId);
		sb.append(", groupId=");
		sb.append(groupId);
		sb.append(", companyId=");
		sb.append(companyId);
		sb.append(", userId=");
		sb.append(userId);
		sb.append(", userName=");
		sb.append(userName);
		sb.append(", createDate=");
		sb.append(createDate);
		sb.append(", modifiedDate=");
		sb.append(modifiedDate);
		sb.append(", classNameId=");
		sb.append(classNameId);
		sb.append(", classPK=");
		sb.append(classPK);
		sb.append(", data=");
		sb.append(data);
		sb.append("}");

		return sb.toString();
	}

	@Override
	public LayoutSEOStructuredData toEntityModel() {
		LayoutSEOStructuredDataImpl layoutSEOStructuredDataImpl =
			new LayoutSEOStructuredDataImpl();

		layoutSEOStructuredDataImpl.setMvccVersion(mvccVersion);
		layoutSEOStructuredDataImpl.setCtCollectionId(ctCollectionId);
		layoutSEOStructuredDataImpl.setLayoutSEOStructuredDataId(
			layoutSEOStructuredDataId);
		layoutSEOStructuredDataImpl.setGroupId(groupId);
		layoutSEOStructuredDataImpl.setCompanyId(companyId);
		layoutSEOStructuredDataImpl.setUserId(userId);

		if (userName == null) {
			layoutSEOStructuredDataImpl.setUserName("");
		}
		else {
			layoutSEOStructuredDataImpl.setUserName(userName);
		}

		if (createDate == Long.MIN_VALUE) {
			layoutSEOStructuredDataImpl.setCreateDate(null);
		}
		else {
			layoutSEOStructuredDataImpl.setCreateDate(new Date(createDate));
		}

		if (modifiedDate == Long.MIN_VALUE) {
			layoutSEOStructuredDataImpl.setModifiedDate(null);
		}
		else {
			layoutSEOStructuredDataImpl.setModifiedDate(new Date(modifiedDate));
		}

		layoutSEOStructuredDataImpl.setClassNameId(classNameId);
		layoutSEOStructuredDataImpl.setClassPK(classPK);

		if (data == null) {
			layoutSEOStructuredDataImpl.setData("");
		}
		else {
			layoutSEOStructuredDataImpl.setData(data);
		}

		layoutSEOStructuredDataImpl.resetOriginalValues();

		return layoutSEOStructuredDataImpl;
	}

	@Override
	public void readExternal(ObjectInput objectInput)
		throws ClassNotFoundException, IOException {

		mvccVersion = objectInput.readLong();

		ctCollectionId = objectInput.readLong();

		layoutSEOStructuredDataId = objectInput.readLong();

		groupId = objectInput.readLong();

		companyId = objectInput.readLong();

		userId = objectInput.readLong();
		userName = objectInput.readUTF();
		createDate = objectInput.readLong();
		modifiedDate = objectInput.readLong();

		classNameId = objectInput.readLong();

		classPK = objectInput.readLong();
		data = (String)objectInput.readObject();
	}

	@Override
	public void writeExternal(ObjectOutput objectOutput) throws IOException {
		objectOutput.writeLong(mvccVersion);

		objectOutput.writeLong(ctCollectionId);

		objectOutput.writeLong(layoutSEOStructuredDataId);

		objectOutput.writeLong(groupId);

		objectOutput.writeLong(companyId);

		objectOutput.writeLong(userId);

		if (userName == null) {
			objectOutput.writeUTF("");
		}
		else {
			objectOutput.writeUTF(userName);
		}

		objectOutput.writeLong(createDate);
		objectOutput.writeLong(modifiedDate);

		objectOutput.writeLong(classNameId);

		objectOutput.writeLong(classPK);

		if (data == null) {
			objectOutput.writeObject("");
		}
		else {
			objectOutput.writeObject(data);
		}
	}

	public long mvccVersion;
	public long ctCollectionId;
	public long layoutSEOStructuredDataId;
	public long groupId;
	public long companyId;
	public long userId;
	public String userName;
	public long createDate;
	public long modifiedDate;
	public long classNameId;
	public long classPK;
	public String data;

}
// LIFERAY-SERVICE-BUILDER-HASH:1790142845