/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.field.util;

import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.encryptor.Encryptor;
import com.liferay.portal.kernel.encryptor.EncryptorException;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.Base64;
import com.liferay.portal.kernel.util.StringUtil;

import java.nio.ByteBuffer;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.StandardCharsets;

import java.security.Key;

import javax.crypto.Cipher;

/**
 * @author Manuele Castro
 */
public class EncryptedObjectFieldUtil {

	public static String decrypt(
			Encryptor encryptor, Key key, String encryptedString)
		throws EncryptorException {

		if (!isAESKey(key)) {
			return encryptor.decrypt(key, _getCiphertext(encryptedString));
		}

		if (_isMarked(encryptedString)) {
			return encryptor.decryptAuthenticated(
				key, _getCiphertext(encryptedString));
		}

		try {
			return encryptor.decryptAuthenticated(key, encryptedString);
		}
		catch (EncryptorException encryptorException) {
			if (_log.isDebugEnabled()) {
				_log.debug(encryptorException);
			}

			return _decryptECB(key, encryptedString);
		}
	}

	public static String encrypt(Encryptor encryptor, Key key, String plaintext)
		throws EncryptorException {

		if (!isAESKey(key)) {
			return encryptor.encrypt(key, plaintext);
		}

		return StringBundler.concat(
			_MARKER_PREFIX, encryptor.encryptAuthenticated(key, plaintext),
			StringPool.CLOSE_CURLY_BRACE);
	}

	public static boolean isAESKey(Key key) {
		return StringUtil.equalsIgnoreCase(key.getAlgorithm(), "AES");
	}

	private static String _decryptECB(Key key, String encryptedString)
		throws EncryptorException {

		try {
			Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");

			cipher.init(Cipher.DECRYPT_MODE, key);

			CharsetDecoder charsetDecoder = StandardCharsets.UTF_8.newDecoder();

			return String.valueOf(
				charsetDecoder.decode(
					ByteBuffer.wrap(
						cipher.doFinal(Base64.decode(encryptedString)))));
		}
		catch (Exception exception) {
			throw new EncryptorException(exception);
		}
	}

	private static String _getCiphertext(String encryptedString) {
		if (!_isMarked(encryptedString)) {
			return encryptedString;
		}

		return encryptedString.substring(
			_MARKER_PREFIX.length(),
			encryptedString.length() - StringPool.CLOSE_CURLY_BRACE.length());
	}

	private static boolean _isMarked(String encryptedString) {
		if (encryptedString.startsWith(_MARKER_PREFIX) &&
			encryptedString.endsWith(StringPool.CLOSE_CURLY_BRACE)) {

			return true;
		}

		return false;
	}

	private static final String _MARKER_PREFIX = "${aesGcm:v1:";

	private static final Log _log = LogFactoryUtil.getLog(
		EncryptedObjectFieldUtil.class);

}