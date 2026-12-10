/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import lang from './lang';

const DOUBLE_REGEX = /^[+-]?(\d+\.?\d*|\.\d+)([eE][+-]?\d+)?$/;

const INTEGER_MAX_VALUE = 2147483647;

const INTEGER_MIN_VALUE = -2147483648;

const INTEGER_REGEX = /^[+-]?\d+$/;

export default function getModelParameterValueError({max, min, type}, value) {
	const text = String(value ?? '');

	const number = Number(text);

	if (
		type === 'integer' &&
		(!INTEGER_REGEX.test(text) ||
			number < INTEGER_MIN_VALUE ||
			number > INTEGER_MAX_VALUE)
	) {
		return Liferay.Language.get('value-must-be-an-integer-value');
	}

	if (type !== 'integer' && !DOUBLE_REGEX.test(text.trim())) {
		return Liferay.Language.get('please-enter-a-valid-number');
	}

	const hasMax = Number.isFinite(max);
	const hasMin = Number.isFinite(min);

	if ((!hasMax || number <= max) && (!hasMin || number >= min)) {
		return null;
	}

	if (hasMax && hasMin) {
		return lang.sub(
			Liferay.Language.get('please-enter-a-value-between-x-and-x'),
			[String(min), String(max)]
		);
	}

	if (hasMin) {
		return lang.sub(
			Liferay.Language.get(
				'please-enter-a-value-greater-than-or-equal-to-x'
			),
			[String(min)]
		);
	}

	return lang.sub(
		Liferay.Language.get('please-enter-a-value-less-than-or-equal-to-x'),
		[String(max)]
	);
}
