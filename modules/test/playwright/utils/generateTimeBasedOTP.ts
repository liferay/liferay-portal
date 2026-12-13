/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {createHmac} from 'crypto';

const BASE32_ALPHABET = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ234567';

function decodeBase32(value: string): Buffer {
	const bytes: number[] = [];

	let bits = 0;
	let buffer = 0;

	for (const character of value.replace(/=+$/, '').toUpperCase()) {
		const index = BASE32_ALPHABET.indexOf(character);

		if (index === -1) {
			throw new Error(`Invalid Base32 character "${character}"`);
		}

		buffer = (buffer << 5) | index;
		bits += 5;

		if (bits >= 8) {
			bits -= 8;

			bytes.push((buffer >> bits) & 0xff);
		}
	}

	return Buffer.from(bytes);
}

export function generateTimeBasedOTP(sharedSecret: string): string {
	const counter = Buffer.alloc(8);

	counter.writeBigUInt64BE(BigInt(Math.floor(Date.now() / 30000)));

	const hmac = createHmac('sha1', decodeBase32(sharedSecret))
		.update(counter)
		.digest();

	const offset = hmac[hmac.length - 1] & 0xf;

	const binary = hmac.readUInt32BE(offset) & 0x7fffffff;

	return String(binary % 1000000).padStart(6, '0');
}
