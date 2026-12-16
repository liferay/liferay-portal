/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {act, render, screen, waitFor} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import '@testing-library/jest-dom';

import UnifiedSidebar from '../../src/main/resources/META-INF/resources/unified_sidebar/UnifiedSidebar';
import {mockViewport} from '../__lib__/mockViewport';

jest.mock('@clayui/shared', () => ({
	...jest.requireActual('@clayui/shared'),
	useIsMobileDevice: () => false,
}));

const DEFAULT_PROPS = {
	categoryImageUrl: '/images/test-icon.svg',
	label: 'Control Panel',
	onOpenChange: () => {},
};

const PERSONAL_MENU = {
	color: 3,
	isImpersonated: false,
	itemsURL: '/items-url',
	notificationsCount: 0,
	showColorSchemeButton: false,
	userName: 'Test Test',
};

const fetchMock = fetch as unknown as {
	mockResponseOnce: (body: string) => void;
};

function renderWithToggler(
	props: Partial<React.ComponentProps<typeof UnifiedSidebar>> = {}
) {
	return render(
		<UnifiedSidebar
			{...DEFAULT_PROPS}
			navigationId="navigation"
			{...props}
		/>
	);
}

describe('UnifiedSidebar', () => {
	let page: HTMLElement;

	beforeEach(() => {
		mockViewport(1440);

		page = document.body.appendChild(document.createElement('div'));
	});

	afterEach(() => {
		page.remove();
	});

	it('renders the label', () => {
		render(<UnifiedSidebar {...DEFAULT_PROPS} />);

		expect(screen.getByText('Control Panel')).toBeInTheDocument();
	});

	it('renders children inside the panel body', () => {
		render(
			<UnifiedSidebar {...DEFAULT_PROPS}>
				<UnifiedSidebar.Body>
					<p>Panel content</p>
				</UnifiedSidebar.Body>
			</UnifiedSidebar>
		);

		expect(screen.getByText('Panel content')).toBeInTheDocument();
	});

	it('applies testId as data-testid', () => {
		render(<UnifiedSidebar {...DEFAULT_PROPS} testId="my-sidebar" />);

		expect(screen.getByTestId('my-sidebar')).toBeInTheDocument();
	});

	it('renders the personal menu in the footer and closes it with the sidebar', async () => {
		fetchMock.mockResponseOnce(JSON.stringify([]));

		const {rerender} = render(
			<UnifiedSidebar
				{...DEFAULT_PROPS}
				open
				personalMenu={PERSONAL_MENU}
			/>
		);

		const trigger = screen.getByRole('button', {name: /x-user-profile/});

		expect(trigger.closest('.sidebar-footer')).toBeInTheDocument();

		await userEvent.click(trigger);

		expect(trigger).toHaveAttribute('aria-expanded', 'true');

		rerender(
			<UnifiedSidebar
				{...DEFAULT_PROPS}
				open={false}
				personalMenu={PERSONAL_MENU}
			/>
		);

		expect(trigger).toHaveAttribute('aria-expanded', 'false');
	});

	describe('when the pointer is over the toggle', () => {
		it('shows the peek as an overlay without the backdrop', async () => {
			renderWithToggler({backdrop: true});

			const panel = screen.getByTestId('unified-sidebar');

			expect(panel).not.toHaveClass('c-slideout-show');

			await userEvent.hover(screen.getByLabelText('pin-menu'));

			expect(panel.closest('.c-slideout')).not.toHaveClass(
				'c-slideout-push'
			);
			expect(panel).toHaveClass('c-slideout-show');
			expect(
				document.querySelector('.c-slideout-backdrop')
			).not.toBeInTheDocument();
		});

		it('hides the peek on Escape without unpinning the sidebar', async () => {
			const onOpenChange = jest.fn();

			renderWithToggler({onOpenChange});

			const panel = screen.getByTestId('unified-sidebar');

			await userEvent.hover(screen.getByLabelText('pin-menu'));

			expect(panel).toHaveClass('c-slideout-show');

			await userEvent.keyboard('{Escape}');

			await waitFor(() =>
				expect(panel).not.toHaveClass('c-slideout-show')
			);

			expect(onOpenChange).not.toHaveBeenCalled();
		});

		it('pins the sidebar from the toggle of the peek', async () => {
			const onOpenChange = jest.fn();

			renderWithToggler({onOpenChange});

			const toggler = screen.getByLabelText('pin-menu');

			await userEvent.hover(toggler);

			expect(toggler).toHaveAttribute('aria-expanded', 'false');
			expect(toggler.querySelector('img')).toHaveAttribute(
				'src',
				'/images/test-icon.svg'
			);

			await userEvent.click(toggler);

			expect(onOpenChange).toHaveBeenCalledWith(true);
		});

		it('hides the peek from the close button without unpinning the sidebar', async () => {
			const onOpenChange = jest.fn();

			renderWithToggler({onOpenChange});

			const panel = screen.getByTestId('unified-sidebar');

			await userEvent.hover(screen.getByLabelText('pin-menu'));

			expect(panel).toHaveClass('c-slideout-show');

			await userEvent.click(screen.getByLabelText('close-product-menu'));

			await waitFor(() =>
				expect(panel).not.toHaveClass('c-slideout-show')
			);

			expect(onOpenChange).not.toHaveBeenCalled();
		});

		it('keeps the peek while the pointer is in the open personal menu', async () => {
			fetchMock.mockResponseOnce(
				JSON.stringify([{href: '/my-profile', label: 'My Profile'}])
			);

			renderWithToggler({personalMenu: PERSONAL_MENU});

			const panel = screen.getByTestId('unified-sidebar');

			await userEvent.hover(screen.getByLabelText('pin-menu'));
			await userEvent.click(
				screen.getByRole('button', {name: /x-user-profile/})
			);

			const menuItem = await screen.findByRole('menuitem', {
				name: 'My Profile',
			});

			expect(panel).not.toContainElement(menuItem);

			await userEvent.hover(menuItem);

			// The peek ends 250 ms after the pointer leaves its area.

			await act(() => new Promise((resolve) => setTimeout(resolve, 300)));

			expect(panel).toHaveClass('c-slideout-show');

			await userEvent.keyboard('{Escape}');
			await userEvent.hover(document.body);

			await waitFor(() =>
				expect(panel).not.toHaveClass('c-slideout-show')
			);
		});
	});

	describe('with the toggler', () => {
		it('renders no toggle without a navigation id', () => {
			render(<UnifiedSidebar {...DEFAULT_PROPS} open />);

			expect(
				screen.queryByLabelText('close-menu')
			).not.toBeInTheDocument();
		});

		it('renders the toggle inside the toggler container', () => {
			const slot = document.body.appendChild(
				document.createElement('div')
			);

			try {
				const {container} = renderWithToggler({togglerContainer: slot});

				expect(
					slot.querySelector('.unified-sidebar-toggler')
				).toBeInTheDocument();
				expect(
					container.querySelector('.unified-sidebar-toggler')
				).not.toBeInTheDocument();
			}
			finally {
				slot.remove();
			}
		});

		it.each([undefined, null])(
			'renders the toggle right before the panel when the toggler container is %s',
			(togglerContainer) => {
				const {container} = renderWithToggler({togglerContainer});

				const layer = container.querySelector(
					'.unified-sidebar-toggler'
				)!;
				const panel = screen.getByTestId('unified-sidebar');

				expect(layer).toBeInTheDocument();
				expect(
					layer.compareDocumentPosition(
						panel.closest('.c-slideout')!
					) & Node.DOCUMENT_POSITION_FOLLOWING
				).toBeTruthy();
			}
		);

		it('unpins the pinned sidebar from the toggle', async () => {
			const onOpenChange = jest.fn();

			renderWithToggler({onOpenChange, open: true});

			const toggler = screen.getByLabelText('close-menu');

			expect(toggler).toHaveAttribute('aria-expanded', 'true');

			await userEvent.click(toggler);

			expect(onOpenChange).toHaveBeenCalledWith(false);
		});
	});

	describe('with the page locked', () => {
		const LOCKED_SELECTOR = '[aria-hidden="true"], [inert]';

		it('keeps the toggle out of the page lock while the backdrop is shown', () => {
			mockViewport(991);

			renderWithToggler({backdrop: true, open: true});

			expect(
				document
					.querySelector('[data-qa-id="sideNavigationToggler"]')!
					.closest(LOCKED_SELECTOR)
			).not.toBeInTheDocument();
			expect(page.closest(LOCKED_SELECTOR)).toBeInTheDocument();
		});
	});

	it('closes the pinned sidebar from a keyboard only close button', async () => {
		const onOpenChange = jest.fn();

		render(
			<UnifiedSidebar
				{...DEFAULT_PROPS}
				onOpenChange={onOpenChange}
				open
			/>
		);

		const closeButton = screen.getByLabelText('close-product-menu');

		expect(closeButton).toHaveClass('sr-only-focusable');

		await userEvent.click(closeButton);

		expect(onOpenChange).toHaveBeenCalledWith(false);
	});

	it('labels the close button with the caller message', () => {
		render(
			<UnifiedSidebar
				{...DEFAULT_PROPS}
				headerMessages={{closeAriaLabel: 'Close Applications'}}
				open
			/>
		);

		expect(screen.getByLabelText('Close Applications')).toBeInTheDocument();
	});
});
