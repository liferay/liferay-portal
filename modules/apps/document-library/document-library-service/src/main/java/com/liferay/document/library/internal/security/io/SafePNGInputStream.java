/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.internal.security.io;

import com.liferay.petra.io.BigEndianCodec;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;

import java.util.Arrays;

/**
 * @author Adolfo Pérez
 */
public class SafePNGInputStream extends InputStream {

	public SafePNGInputStream(BufferedInputStream bufferedInputStream) {
		_bufferedInputStream = bufferedInputStream;
	}

	@Override
	public void close() throws IOException {
		_bufferedInputStream.close();
	}

	@Override
	public int read() throws IOException {
		if (_ioException != null) {
			throw _ioException;
		}

		try {
			return _read();
		}
		catch (IOException ioException) {
			_ioException = ioException;

			throw ioException;
		}
	}

	private boolean _isFilteredChunk(int chunkType) {
		if ((chunkType == _CHUNK_TYPE_ICCP) ||
			(chunkType == _CHUNK_TYPE_ITXT) ||
			(chunkType == _CHUNK_TYPE_ZTXT)) {

			return true;
		}

		return false;
	}

	private int _read() throws IOException {
		if (_bytes == null) {
			_bytes = _readBytes(_PNG_SIGNATURE.length);

			_png = Arrays.equals(_bytes, _PNG_SIGNATURE);
		}

		while (true) {
			if (_index < _bytes.length) {
				return _bytes[_index++] & 0xFF;
			}

			if (!_png) {
				return _bufferedInputStream.read();
			}

			if (_remainingChunkLength > 0) {
				_remainingChunkLength--;

				return _bufferedInputStream.read();
			}

			_bytes = _readBytes(_CHUNK_LENGTH_SIZE + _CHUNK_ID_SIZE);
			_index = 0;

			if (_bytes.length < (_CHUNK_LENGTH_SIZE + _CHUNK_ID_SIZE)) {
				_png = false;

				continue;
			}

			long chunkLength =
				Integer.toUnsignedLong(BigEndianCodec.getInt(_bytes, 0)) +
					_CRC_SIZE;

			if (_isFilteredChunk(
					BigEndianCodec.getInt(_bytes, _CHUNK_LENGTH_SIZE))) {

				_index = _bytes.length;

				_skip(chunkLength);
			}
			else {
				_remainingChunkLength = chunkLength;
			}
		}
	}

	private byte[] _readBytes(int length) throws IOException {
		byte[] bytes = new byte[length];
		int count = 0;

		while (count < length) {
			int read = _bufferedInputStream.read(bytes, count, length - count);

			if (read == -1) {
				return Arrays.copyOf(bytes, count);
			}

			count += read;
		}

		return bytes;
	}

	private void _skip(long length) throws IOException {
		while (length > 0) {
			long skipped = _bufferedInputStream.skip(length);

			if (skipped > 0) {
				length -= skipped;

				continue;
			}

			if (_bufferedInputStream.read() == -1) {
				return;
			}

			length--;
		}
	}

	private static final int _CHUNK_ID_SIZE = 4;

	private static final int _CHUNK_LENGTH_SIZE = 4;

	private static final int _CHUNK_TYPE_ICCP = 0x69434350;

	private static final int _CHUNK_TYPE_ITXT = 0x69545874;

	private static final int _CHUNK_TYPE_ZTXT = 0x7A545874;

	private static final int _CRC_SIZE = 4;

	private static final byte[] _PNG_SIGNATURE = {
		-119, 80, 78, 71, 13, 10, 26, 10
	};

	private final BufferedInputStream _bufferedInputStream;
	private byte[] _bytes;
	private int _index;
	private IOException _ioException;
	private boolean _png;
	private long _remainingChunkLength;

}