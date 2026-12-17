/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {createEvent, fireEvent, render} from '@testing-library/react';
import React, {useRef} from 'react';

import useKeyboardNavigation from '../src/main/resources/META-INF/resources/js/useKeyboardNavigation';

function Harness({onOpen}: {onOpen: () => void}) {
	const inputRef = useRef<HTMLInputElement>(null);

	useKeyboardNavigation([], onOpen, inputRef);

	return (
		<div>
			<input data-testid="input" type="text" />

			<textarea data-testid="textarea" />

			<div contentEditable="true" data-testid="editable">
				<span data-testid="nested">Nested text</span>
			</div>
		</div>
	);
}

describe('useKeyboardNavigation Ctrl+K shortcut', () => {
	let onOpen: jest.Mock;

	beforeEach(() => {
		onOpen = jest.fn();
	});

	function pressCtrlK(target: Document | HTMLElement) {
		const event = createEvent.keyDown(target, {ctrlKey: true, key: 'k'});

		fireEvent(target, event);

		return event;
	}

	it.each([
		['Ctrl', {ctrlKey: true, key: 'k'}],
		['Cmd', {key: 'k', metaKey: true}],
	])('opens when %s+K is pressed outside an editable surface', (_, init) => {
		render(<Harness onOpen={onOpen} />);

		fireEvent.keyDown(document, init);

		expect(onOpen).toHaveBeenCalledTimes(1);
	});

	it.each(['input', 'textarea', 'editable', 'nested'] as const)(
		'ignores Ctrl+K when the target is %s',
		(testId) => {
			const {getByTestId} = render(<Harness onOpen={onOpen} />);

			pressCtrlK(getByTestId(testId));

			expect(onOpen).not.toHaveBeenCalled();
		}
	);

	it('cancels the browser default when the target is an editable surface', () => {
		const {getByTestId} = render(<Harness onOpen={onOpen} />);

		expect(pressCtrlK(getByTestId('input')).defaultPrevented).toBe(true);
	});

	it('leaves unrelated shortcuts alone', () => {
		const {getByTestId} = render(<Harness onOpen={onOpen} />);

		const event = createEvent.keyDown(getByTestId('input'), {
			ctrlKey: true,
			key: 'a',
		});

		fireEvent(getByTestId('input'), event);

		expect(onOpen).not.toHaveBeenCalled();
		expect(event.defaultPrevented).toBe(false);
	});
});
