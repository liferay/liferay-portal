/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import React from 'react';

import {getKey, getText, isRecord} from '../utils/values';

const PRIORITY_DISPLAY_TYPES: Record<string, string> = {
	high: 'danger',
	low: 'info',
	medium: 'warning',
};

function Priority({value}: {value: unknown}) {
	const displayType =
		PRIORITY_DISPLAY_TYPES[getKey(value).toLowerCase()] ?? 'secondary';

	return (
		<span className={`label label-${displayType} m-0`}>
			<span className="label-item label-item-expand">
				{getText(value)}
			</span>
		</span>
	);
}

function Assignee({value}: {value: unknown}) {
	const name = getText(value);

	const imageURL = isRecord(value) ? value.image : undefined;

	const initials = name
		.split(/\s+/)
		.filter(Boolean)
		.slice(0, 2)
		.map((word) => word[0].toUpperCase())
		.join('');

	return (
		<span className="align-items-center d-inline-flex">
			<span
				aria-hidden="true"
				className="mr-1 sticker sticker-circle sticker-secondary sticker-sm"
			>
				{typeof imageURL === 'string' && imageURL ? (
					<span className="sticker-overlay">
						<img alt="" className="sticker-img" src={imageURL} />
					</span>
				) : (
					initials
				)}
			</span>

			{name}
		</span>
	);
}

function DueDate({
	dateTimeFormat,
	value,
}: {
	dateTimeFormat: Intl.DateTimeFormat;
	value: unknown;
}) {
	const date =
		typeof value === 'number' || typeof value === 'string'
			? new Date(value)
			: null;

	if (!date || Number.isNaN(date.getTime())) {
		return null;
	}

	const today = new Date();

	today.setUTCHours(0, 0, 0, 0);

	const overdue = date < today;

	return (
		<time
			className={overdue ? 'font-weight-semi-bold text-danger' : ''}
			dateTime={date.toISOString()}
		>
			{`${overdue ? 'Overdue' : 'Due'} ${dateTimeFormat.format(date)}`}
		</time>
	);
}

interface ICardFooterProps {
	assignee: unknown;
	dateTimeFormat: Intl.DateTimeFormat;
	dueDate: unknown;
	priority: unknown;
}

export default function CardFooter({
	assignee,
	dateTimeFormat,
	dueDate,
	priority,
}: ICardFooterProps) {
	return (
		<div className="align-items-center c-gap-2 d-flex flex-wrap mt-2 small">
			{!!getText(priority) && <Priority value={priority} />}

			{!!getText(assignee) && <Assignee value={assignee} />}

			<DueDate dateTimeFormat={dateTimeFormat} value={dueDate} />
		</div>
	);
}
