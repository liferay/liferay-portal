/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.settings.rest.client.dto.v1_0;

import com.liferay.analytics.settings.rest.client.function.UnsafeSupplier;
import com.liferay.analytics.settings.rest.client.serdes.v1_0.SDKConfigurationSerDes;

import jakarta.annotation.Generated;

import java.io.Serializable;

import java.util.Objects;

/**
 * @author Riccardo Ferrari
 * @generated
 */
@Generated("")
public class SDKConfiguration implements Cloneable, Serializable {

	public static SDKConfiguration toDTO(String json) {
		return SDKConfigurationSerDes.toDTO(json);
	}

	public String getSDKVersion() {
		return SDKVersion;
	}

	public void setSDKVersion(String SDKVersion) {
		this.SDKVersion = SDKVersion;
	}

	public void setSDKVersion(
		UnsafeSupplier<String, Exception> SDKVersionUnsafeSupplier) {

		try {
			SDKVersion = SDKVersionUnsafeSupplier.get();
		}
		catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	protected String SDKVersion;

	public String[] getSDKVersions() {
		return SDKVersions;
	}

	public void setSDKVersions(String[] SDKVersions) {
		this.SDKVersions = SDKVersions;
	}

	public void setSDKVersions(
		UnsafeSupplier<String[], Exception> SDKVersionsUnsafeSupplier) {

		try {
			SDKVersions = SDKVersionsUnsafeSupplier.get();
		}
		catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	protected String[] SDKVersions;

	@Override
	public SDKConfiguration clone() throws CloneNotSupportedException {
		return (SDKConfiguration)super.clone();
	}

	@Override
	public boolean equals(Object object) {
		if (this == object) {
			return true;
		}

		if (!(object instanceof SDKConfiguration)) {
			return false;
		}

		SDKConfiguration sdkConfiguration = (SDKConfiguration)object;

		return Objects.equals(toString(), sdkConfiguration.toString());
	}

	@Override
	public int hashCode() {
		String string = toString();

		return string.hashCode();
	}

	public String toString() {
		return SDKConfigurationSerDes.toJSON(this);
	}

}
// LIFERAY-REST-BUILDER-HASH:-523199978