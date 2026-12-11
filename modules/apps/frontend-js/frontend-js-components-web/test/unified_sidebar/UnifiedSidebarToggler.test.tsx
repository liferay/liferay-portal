/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

// eslint-disable-next-line @liferay/portal/no-cross-module-deep-import, @liferay/no-extraneous-dependencies
import {checkAccessibility} from '@liferay/layout-js-components-web/test/__lib__/index';
import {fireEvent, render, screen, waitFor} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import '@testing-library/jest-dom';

import UnifiedSidebarToggler from '../../src/main/resources/META-INF/resources/unified_sidebar/UnifiedSidebarToggler';

function pressShortcut(
	target: Element = document.body,
	options: KeyboardEventInit = {}
) {
	fireEvent.keyDown(target, {
		altKey: true,
		code: 'KeyM',
		ctrlKey: true,
		key: 'm',
		...options,
	});
}

function renderToggler({
	onOpenChange = jest.fn(),
	state,
}: {
	onOpenChange?: jest.Mock;
	state: string;
}) {
	function getElement(nextState: string) {
		return (
			<UnifiedSidebarToggler
				categoryImageUrl="/images/test-icon.svg"
				navigationId="navigationId"
				onOpenChange={onOpenChange}
				open={nextState === 'pinned'}
				peek={nextState === 'peek'}
				togglerRef={React.createRef()}
			/>
		);
	}

	const {container, rerender} = render(getElement(state));

	return {
		container,
		layer: container.querySelector('.unified-sidebar-toggler')!,
		onOpenChange,
		setState: (nextState: string) => rerender(getElement(nextState)),
		toggler: screen.getByRole('button'),
	};
}

describe('UnifiedSidebarToggler', () => {
	let navigation: HTMLElement;

	beforeEach(() => {
		navigation = document.createElement('div');

		navigation.id = 'navigationId';

		document.body.appendChild(navigation);
	});

	afterEach(() => {
		navigation.remove();

		jest.useRealTimers();
	});

	it('advertises the shortcut', () => {
		const {toggler} = renderToggler({state: 'closed'});

		expect(toggler).toHaveAttribute('aria-keyshortcuts', 'Control+Alt+M');
	});

	it('controls the given navigation', () => {
		const {toggler} = renderToggler({state: 'closed'});

		expect(toggler).toHaveAttribute('aria-controls', 'navigationId');
	});

	it.each(['closed', 'peek', 'pinned'] as const)(
		'has no accessibility violations in the %s state',
		async (state) => {
			const {container} = renderToggler({state});

			await checkAccessibility({bestPractices: true, context: container});
		}
	);

	it('follows the state when it changes', () => {
		const {layer, setState} = renderToggler({state: 'closed'});

		expect(layer).toHaveAttribute('data-state', 'closed');

		setState('peek');

		expect(layer).toHaveAttribute('data-state', 'peek');

		setState('pinned');

		expect(layer).toHaveAttribute('data-state', 'pinned');
	});

	it.each([
		['closed', 'pin-menu', 'false'],
		['peek', 'pin-menu', 'false'],
		['pinned', 'close-menu', 'true'],
	] as const)(
		'labels the %s state as %s and expands it as %s',
		(state, label, expanded) => {
			const {toggler} = renderToggler({state});

			expect(toggler).toHaveAccessibleName(label);
			expect(toggler).toHaveAttribute('title', label);
			expect(toggler).toHaveAttribute('aria-expanded', expanded);
		}
	);

	it('draws the open menu icon only when pinned', () => {
		const {container, setState} = renderToggler({state: 'closed'});

		expect(container.querySelector('use')).toHaveAttribute(
			'href',
			expect.stringContaining('#product-menu-closed')
		);

		setState('pinned');

		expect(container.querySelector('use')).toHaveAttribute(
			'href',
			expect.stringContaining('#product-menu-open')
		);
	});

	it('shows the category image only while peeking', () => {
		const {container, setState} = renderToggler({state: 'closed'});

		expect(container.querySelector('img')).not.toBeInTheDocument();

		setState('peek');

		expect(container.querySelector('img')).toHaveAttribute(
			'src',
			'/images/test-icon.svg'
		);

		setState('pinned');

		expect(container.querySelector('img')).not.toBeInTheDocument();
	});

	it.each([
		['closed', true],
		['peek', true],
		['pinned', false],
	] as const)(
		'requests the opposite of the %s state on click',
		async (state, open) => {
			const {onOpenChange, toggler} = renderToggler({state});

			await userEvent.click(toggler);

			expect(onOpenChange).toHaveBeenCalledWith(open);
		}
	);

	it.each([
		['closed', true],
		['peek', true],
		['pinned', false],
	] as const)(
		'requests the opposite of the %s state with the shortcut',
		(state, open) => {
			const {onOpenChange} = renderToggler({state});

			pressShortcut();

			expect(onOpenChange).toHaveBeenCalledTimes(1);
			expect(onOpenChange).toHaveBeenCalledWith(open);
		}
	);

	it('announces the state the shortcut changed', () => {
		const {setState} = renderToggler({state: 'pinned'});

		expect(
			screen.queryByText('the-product-menu-is-closed')
		).not.toBeInTheDocument();

		pressShortcut();

		setState('closed');

		expect(screen.getByText('the-product-menu-is-closed')).toHaveAttribute(
			'aria-live',
			'polite'
		);

		pressShortcut();

		setState('pinned');

		expect(
			screen.getByText('the-product-menu-is-open')
		).toBeInTheDocument();
	});

	it('does not announce a state change the shortcut did not cause', async () => {
		const {setState, toggler} = renderToggler({state: 'pinned'});

		await userEvent.click(toggler);

		setState('closed');

		expect(
			screen.queryByText('the-product-menu-is-closed')
		).not.toBeInTheDocument();
	});

	it('clears the announcement on a later change without the shortcut', async () => {
		const {setState, toggler} = renderToggler({state: 'pinned'});

		pressShortcut();

		setState('closed');

		expect(
			screen.getByText('the-product-menu-is-closed')
		).toBeInTheDocument();

		await userEvent.click(toggler);

		setState('pinned');

		expect(
			screen.queryByText('the-product-menu-is-closed')
		).not.toBeInTheDocument();
		expect(
			screen.queryByText('the-product-menu-is-open')
		).not.toBeInTheDocument();
	});

	it('ignores the shortcut on another key', () => {
		const {onOpenChange} = renderToggler({state: 'pinned'});

		pressShortcut(document.body, {code: 'KeyN', key: 'n'});

		expect(onOpenChange).not.toHaveBeenCalled();
	});

	it('ignores the shortcut while held down', () => {
		const {onOpenChange} = renderToggler({state: 'pinned'});

		pressShortcut(document.body, {repeat: true});

		expect(onOpenChange).not.toHaveBeenCalled();
	});

	it('ignores the shortcut while typing', () => {
		const {onOpenChange} = renderToggler({state: 'pinned'});

		const editable = document.createElement('div');

		editable.setAttribute('contenteditable', 'true');

		const input = document.createElement('input');

		document.body.append(editable, input);

		try {
			pressShortcut(editable);
			pressShortcut(input);

			expect(onOpenChange).not.toHaveBeenCalled();
		}
		finally {
			editable.remove();
			input.remove();
		}
	});

	it('ignores the shortcut with other modifiers', () => {
		const {onOpenChange} = renderToggler({state: 'pinned'});

		pressShortcut(document.body, {metaKey: true});
		pressShortcut(document.body, {shiftKey: true});

		expect(onOpenChange).not.toHaveBeenCalled();
	});

	it('ignores the shortcut without a navigation', () => {
		navigation.remove();

		const {onOpenChange} = renderToggler({state: 'pinned'});

		pressShortcut();

		expect(onOpenChange).not.toHaveBeenCalled();
	});

	it('responds to the shortcut in a non editable part of an editor', () => {
		const {onOpenChange} = renderToggler({state: 'pinned'});

		const editable = document.createElement('div');

		editable.setAttribute('contenteditable', 'true');

		const widget = document.createElement('div');

		widget.setAttribute('contenteditable', 'false');

		editable.appendChild(widget);

		document.body.appendChild(editable);

		try {
			pressShortcut(widget);

			expect(onOpenChange).toHaveBeenCalledWith(false);
		}
		finally {
			editable.remove();
		}
	});

	it('responds to the shortcut on the key labeled M', () => {
		const {onOpenChange} = renderToggler({state: 'pinned'});

		pressShortcut(document.body, {code: 'Semicolon', key: 'm'});

		expect(onOpenChange).toHaveBeenCalledWith(false);
	});

	it('responds to the shortcut on the M key position', () => {
		const {onOpenChange} = renderToggler({state: 'pinned'});

		pressShortcut(document.body, {key: 'µ'});
		pressShortcut(document.body, {key: 'ь'});

		expect(onOpenChange).toHaveBeenCalledTimes(2);
	});

	it('moves the focus to itself when the navigation hides with the focus inside', async () => {
		const link = document.createElement('a');

		link.href = '#';

		navigation.appendChild(link);

		const {setState, toggler} = renderToggler({state: 'pinned'});

		link.focus();

		setState('closed');

		await waitFor(() => expect(toggler).toHaveFocus());
	});

	it('refocuses itself when it has the focus as the navigation hides', async () => {
		const {setState, toggler} = renderToggler({state: 'pinned'});

		toggler.focus();

		const blur = jest.spyOn(toggler, 'blur');
		const focus = jest.spyOn(toggler, 'focus');

		setState('closed');

		await waitFor(() => expect(focus).toHaveBeenCalled());

		expect(blur.mock.invocationCallOrder[0]).toBeLessThan(
			focus.mock.invocationCallOrder[0]
		);
		expect(toggler).toHaveFocus();
	});

	it('leaves the focus where it is when unpinning from outside the navigation', () => {
		jest.useFakeTimers();

		const input = document.createElement('input');

		document.body.appendChild(input);

		try {
			const {setState, toggler} = renderToggler({state: 'pinned'});

			input.focus();

			setState('closed');

			jest.runAllTimers();

			expect(input).toHaveFocus();
			expect(toggler).not.toHaveFocus();
		}
		finally {
			input.remove();
		}
	});

	it('does not take the focus when it mounts closed', () => {
		jest.useFakeTimers();

		const {toggler} = renderToggler({state: 'closed'});

		jest.runAllTimers();

		expect(toggler).not.toHaveFocus();
	});
});
