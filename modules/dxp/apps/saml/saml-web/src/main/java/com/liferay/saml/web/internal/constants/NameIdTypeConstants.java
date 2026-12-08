/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.saml.web.internal.constants;

import org.opensaml.saml.saml2.core.NameIDType;

/**
 * @author Shuyang Zhou
 */
public class NameIdTypeConstants {

	public static final String EMAIL = NameIDType.EMAIL;

	public static final String ENCRYPTED = NameIDType.ENCRYPTED;

	public static final String ENTITY = NameIDType.ENTITY;

	public static final String KERBEROS = NameIDType.KERBEROS;

	public static final String PERSISTENT = NameIDType.PERSISTENT;

	public static final String TRANSIENT = NameIDType.TRANSIENT;

	public static final String UNSPECIFIED = NameIDType.UNSPECIFIED;

	public static final String WIN_DOMAIN_QUALIFIED =
		NameIDType.WIN_DOMAIN_QUALIFIED;

	public static final String X509_SUBJECT = NameIDType.X509_SUBJECT;

}