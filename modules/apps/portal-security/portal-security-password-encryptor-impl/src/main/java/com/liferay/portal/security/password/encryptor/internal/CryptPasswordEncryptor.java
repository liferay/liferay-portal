/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.password.encryptor.internal;

import com.liferay.portal.kernel.exception.PwdEncryptorException;
import com.liferay.portal.kernel.security.SecureRandom;
import com.liferay.portal.kernel.security.pwd.PasswordEncryptor;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.Validator;

import java.nio.charset.StandardCharsets;

import java.util.Arrays;
import java.util.Random;

import org.osgi.service.component.annotations.Component;

import org.vps.crypt.Crypt;

/**
 * @author Michael C. Han
 * @author Tomas Polesovsky
 */
@Component(
	enabled = false, property = "type=" + PasswordEncryptor.TYPE_UFC_CRYPT,
	service = PasswordEncryptor.class
)
public class CryptPasswordEncryptor implements PasswordEncryptor {

	@Override
	public String encrypt(
			String algorithm, String plaintextPassword,
			String encryptedPassword, boolean upgradeHashSecurity)
		throws PwdEncryptorException {

		if (upgradeHashSecurity) {
			encryptedPassword = null;
		}

		byte[] saltBytes = getSalt(encryptedPassword);

		byte[] plaintextPasswordBytes = null;

		try {
			plaintextPasswordBytes = plaintextPassword.getBytes(
				StandardCharsets.UTF_8);

			return Crypt.crypt(saltBytes, plaintextPasswordBytes);
		}
		finally {
			if (plaintextPasswordBytes != null) {
				Arrays.fill(plaintextPasswordBytes, (byte)0);
			}
		}
	}

	protected byte[] getSalt(String encryptedPassword)
		throws PwdEncryptorException {

		if (Validator.isNull(encryptedPassword)) {
			Random random = new SecureRandom();

			int x = random.nextInt(Integer.MAX_VALUE) % _SALT.length;
			int y = random.nextInt(Integer.MAX_VALUE) % _SALT.length;

			String salt = _SALT[x].concat(_SALT[y]);

			return salt.getBytes(StandardCharsets.UTF_8);
		}

		String salt = encryptedPassword.substring(0, 2);

		return salt.getBytes(StandardCharsets.UTF_8);
	}

	private static final String[] _SALT = ArrayUtil.toStringArray(
		"abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789./".
			toCharArray());

}