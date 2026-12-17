/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.internal.security.io;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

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

			if (_readForwardByteCount > 0) {
				_readForwardByteCount--;

				return _bufferedInputStream.read();
			}

			_bufferedInputStream.mark(_CHUNK_LENGTH_SIZE + _CHUNK_ID_SIZE);

			long chunkLength = _readChunkLength();

			if (chunkLength == -1) {
				_bufferedInputStream.reset();

				return _bufferedInputStream.read();
			}

			PNGChunkType pngChunkType = _getPNGChunkType();

			if (pngChunkType == PNGChunkType.OTHER) {
				return _readPreservedChunk(chunkLength);
			}

			_skip(chunkLength + _CRC_SIZE);
		}
	}

	private PNGChunkType _getPNGChunkType() throws IOException {
		byte[] bytes = new byte[_CHUNK_ID_SIZE];

		int n = _bufferedInputStream.read(bytes);

		if ((n != _CHUNK_ID_SIZE) || ((bytes[0] != 'i') && (bytes[0] != 'z'))) {
			return PNGChunkType.OTHER;
		}

		if (Arrays.equals(bytes, _ICCP_CHUNK_ID)) {
			return PNGChunkType.ICCP;
		}

		if (Arrays.equals(bytes, _ITXT_CHUNK_ID)) {
			return PNGChunkType.ITXT;
		}

		if (Arrays.equals(bytes, _ZTXT_CHUNK_ID)) {
			return PNGChunkType.ZTXT;
		}

		return PNGChunkType.OTHER;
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

	private long _readChunkLength() throws IOException {
		byte[] bytes = new byte[_CHUNK_LENGTH_SIZE * 2];

		Arrays.fill(bytes, (byte)0);

		int n = _bufferedInputStream.read(
			bytes, bytes.length / 2, _CHUNK_LENGTH_SIZE);

		if (n != _CHUNK_LENGTH_SIZE) {
			return -1;
		}

		ByteBuffer byteBuffer = ByteBuffer.wrap(bytes);

		byteBuffer.order(ByteOrder.BIG_ENDIAN);

		return byteBuffer.getLong();
	}

	private int _readPreservedChunk(long chunkLength) throws IOException {
		_bufferedInputStream.reset();

		_readForwardByteCount =
			_CHUNK_LENGTH_SIZE + _CHUNK_ID_SIZE + chunkLength + _CRC_SIZE - 1;

		return _bufferedInputStream.read();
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

	private static final int _CRC_SIZE = 4;

	private static final byte[] _ICCP_CHUNK_ID = {105, 67, 67, 80};

	private static final byte[] _ITXT_CHUNK_ID = {105, 84, 88, 116};

	private static final byte[] _PNG_SIGNATURE = {
		-119, 80, 78, 71, 13, 10, 26, 10
	};

	private static final byte[] _ZTXT_CHUNK_ID = {122, 84, 88, 116};

	private final BufferedInputStream _bufferedInputStream;
	private byte[] _bytes;
	private int _index;
	private boolean _png;
	private long _readForwardByteCount;

	private enum PNGChunkType {

		ICCP, ITXT, OTHER, ZTXT

	}

}