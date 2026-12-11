/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import Button from '@clayui/button';
import {Provider} from '@clayui/provider';
import {ClayPortal} from '@clayui/shared';
import {act, cleanup, render, waitFor} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React, {useRef, useState} from 'react';

import '@testing-library/jest-dom';

import {Option, Picker} from '../../picker';
import {SidePanel} from '../SidePanel';

// FocusTrap is mocked in this test because JSDOM does not fully simulate
// browser focus behavior. In a real browser, closing the panel would
// unmount the trap and restore focus to the trigger element. Mocking
// FocusTrap prevents false negatives in tests caused by JSDOM's limitations.

const mockFocusTrap = jest.fn(({children}: any) => <>{children}</>);

jest.mock('../../focus-trap/FocusTrap', () => ({
	FocusTrap: (props: any) => mockFocusTrap(props),
}));

function Example({
	backdrop = false,
	closeOnEscape,
	defaultOpen = false,
	fullHeight = false,
	keepTriggerUsable = false,
	position,
}: {
	backdrop?: boolean;
	closeOnEscape?: boolean;
	defaultOpen?: boolean;
	fullHeight?: boolean;
	keepTriggerUsable?: boolean;
	position?: 'absolute' | 'fixed';
}) {
	const [open, setOpen] = useState(defaultOpen);

	const ref = useRef(null);
	const triggerRef = useRef<HTMLButtonElement>(null);

	return (
		<Provider spritemap="icons.svg">
			<Button
				aria-controls="sidepanel"
				aria-pressed={open}
				onClick={() => setOpen(!open)}
				ref={triggerRef}
			>
				Open
			</Button>

			<div ref={ref}>
				<SidePanel
					as="aside"
					backdrop={backdrop}
					closeOnEscape={closeOnEscape}
					containerRef={ref}
					fullHeight={fullHeight}
					id="sidepanel"
					keepUsableOutside={
						keepTriggerUsable ? [triggerRef] : undefined
					}
					onOpenChange={setOpen}
					open={open}
					position={position}
				>
					<SidePanel.Header
						messages={{
							closeAriaLabel: 'Close the Title side panel.',
						}}
					>
						<SidePanel.Title>Title</SidePanel.Title>
					</SidePanel.Header>

					<SidePanel.Body>Body</SidePanel.Body>

					<SidePanel.Footer>Footer</SidePanel.Footer>
				</SidePanel>
			</div>
		</Provider>
	);
}

function NestedExample({
	backdrop = false,
	children,
	fullHeight = false,
}: {
	backdrop?: boolean;
	children: React.ReactNode;
	fullHeight?: boolean;
}) {
	const ref = useRef(null);

	return (
		<div ref={ref}>
			<SidePanel
				backdrop={backdrop}
				containerRef={ref}
				fullHeight={fullHeight}
				open
				position="fixed"
			>
				{children}
			</SidePanel>
		</div>
	);
}

function FloatingExample({
	backdrop = false,
	closeOnEscape,
	defaultFloating = false,
	defaultOpen = false,
	onOpenChange,
}: {
	backdrop?: boolean;
	closeOnEscape?: boolean;
	defaultFloating?: boolean;
	defaultOpen?: boolean;
	onOpenChange?: (open: boolean) => void;
}) {
	const [open, setOpen] = useState(defaultOpen);
	const [floating, setFloating] = useState(defaultFloating);

	const containerRef = useRef(null);
	const triggerRef = useRef<HTMLButtonElement>(null);

	return (
		<Provider reducedMotion="never" spritemap="icons.svg">
			<Button onClick={() => setOpen(!open)} ref={triggerRef}>
				Toggle open
			</Button>

			<Button onClick={() => setFloating(!floating)}>
				Toggle floating
			</Button>

			<Button>Outside</Button>

			<div ref={containerRef}>
				<SidePanel
					as="aside"
					backdrop={backdrop}
					closeOnEscape={closeOnEscape}
					containerRef={containerRef}
					floating={floating}
					onOpenChange={(open) => {
						setOpen(open);
						onOpenChange?.(open);
					}}
					open={open}
					triggerRef={triggerRef}
				>
					<SidePanel.Body>
						<Button>Inside</Button>
					</SidePanel.Body>
				</SidePanel>
			</div>
		</Provider>
	);
}

describe('SidePanel incremental interactions', () => {
	afterEach(cleanup);

	it('when opening move focus to the root element', async () => {
		const {getAllByRole, getByRole} = render(<Example />);

		const [button] = getAllByRole('button');
		const panel = getByRole('complementary');

		userEvent.tab();

		expect(button).toHaveFocus();
		expect(panel).toHaveAttribute('inert');

		userEvent.click(button!);

		await waitFor(() => {
			expect(panel).toHaveFocus();
			expect(panel).not.toHaveAttribute('inert');
		});
	});

	it('clicking the close button closes the side panel and moves the focus to the trigger', async () => {
		const {getAllByRole, getByRole} = render(<Example />);

		const [button, close] = getAllByRole('button');
		const panel = getByRole('complementary');

		userEvent.tab();

		expect(button).toHaveFocus();
		expect(panel).toHaveAttribute('inert');

		userEvent.click(button!);

		await waitFor(() => {
			expect(panel).toHaveFocus();
			expect(panel).not.toHaveAttribute('inert');
		});

		userEvent.click(close!);

		expect(button).toHaveFocus();
		expect(panel).toHaveAttribute('inert');
	});

	it('pressing ESC closes and moves focus to the trigger', async () => {
		const {getAllByRole, getByRole} = render(<Example />);

		const [button] = getAllByRole('button');
		const panel = getByRole('complementary');

		userEvent.tab();

		expect(button).toHaveFocus();
		expect(panel).toHaveAttribute('inert');

		userEvent.click(button!);

		await waitFor(() => {
			expect(panel).toHaveFocus();
			expect(panel).not.toHaveAttribute('inert');
		});

		userEvent.keyboard('{Escape}');

		expect(button).toHaveFocus();
		expect(panel).toHaveAttribute('inert');
	});

	it('appends the backdrop to the body and closes when clicking it', async () => {
		const {getAllByRole, getByRole} = render(<Example backdrop />);

		const [button] = getAllByRole('button');
		const panel = getByRole('complementary');

		expect(document.querySelector('.c-slideout-backdrop')).toBeNull();

		userEvent.click(button!);

		const backdrop = document.querySelector('.c-slideout-backdrop');

		expect(backdrop?.parentElement?.parentElement).toBe(document.body);

		userEvent.click(backdrop!);

		await waitFor(() => {
			expect(document.querySelector('.c-slideout-backdrop')).toBeNull();
			expect(panel).toHaveAttribute('inert');
		});
	});

	it('closes on ESC and traps focus while the backdrop is shown', async () => {
		const {getAllByRole, getByRole} = render(
			<Example backdrop closeOnEscape={false} />
		);

		const [button] = getAllByRole('button');
		const panel = getByRole('complementary');

		userEvent.click(button!);

		await waitFor(() => {
			expect(panel).not.toHaveAttribute('inert');
		});

		expect(mockFocusTrap).toHaveBeenLastCalledWith(
			expect.objectContaining({active: true})
		);
		expect(panel.closest('.c-slideout')).toHaveClass(
			'c-slideout-height-full'
		);

		userEvent.keyboard('{Escape}');

		await waitFor(() => {
			expect(panel).toHaveAttribute('inert');
		});
	});

	it('passes the elements kept usable outside to the focus trap', async () => {
		const {getAllByRole, getByRole} = render(
			<Example backdrop keepTriggerUsable />
		);

		const [button] = getAllByRole('button');
		const panel = getByRole('complementary');

		userEvent.click(button!);

		await waitFor(() => {
			expect(panel).not.toHaveAttribute('inert');
		});

		expect(mockFocusTrap).toHaveBeenLastCalledWith(
			expect.objectContaining({
				active: true,
				keepUsableOutside: [{current: button}],
			})
		);
	});

	it('runs the full height from the top', () => {
		const {container} = render(<Example fullHeight position="fixed" />);

		const slideout = container.querySelector('.c-slideout');

		expect(slideout).toHaveClass('c-slideout-height-full');
		expect(slideout).toHaveStyle({top: '0px'});
	});

	it('runs the full height from the top with a backdrop', () => {
		const {container} = render(<Example backdrop position="fixed" />);

		const slideout = container.querySelector('.c-slideout');

		expect(slideout).toHaveClass('c-slideout-height-full');
		expect(slideout).toHaveStyle({top: '0px'});
	});

	it('mounts nested portals inside the side panel when running the full height', () => {
		const {container, getByText} = render(
			<NestedExample fullHeight>
				<ClayPortal>Menu</ClayPortal>
			</NestedExample>
		);

		const slideout = container.querySelector('.c-slideout');

		expect(slideout).toContainElement(getByText('Menu'));
		expect(container.querySelector('.sidebar')).not.toContainElement(
			getByText('Menu')
		);
	});

	it('mounts nested portals in the body when not running the full height', () => {
		const {container, getByText} = render(
			<NestedExample>
				<ClayPortal>Menu</ClayPortal>
			</NestedExample>
		);

		expect(container).not.toContainElement(getByText('Menu'));
		expect(document.body).toContainElement(getByText('Menu'));
	});

	it('closes an open dropdown on ESC before the side panel', async () => {
		const {getByRole} = render(
			<NestedExample backdrop>
				<Picker aria-label="Fruits" items={['Apple', 'Banana']}>
					{(item) => <Option key={item}>{item}</Option>}
				</Picker>
			</NestedExample>
		);

		const combobox = getByRole('combobox');

		await userEvent.click(combobox);

		expect(combobox).toHaveAttribute('aria-expanded', 'true');

		await userEvent.keyboard('{Escape}');

		expect(combobox).toHaveAttribute('aria-expanded', 'false');
		expect(document.querySelector('.sidebar')).toHaveClass(
			'c-slideout-show'
		);
	});
});

describe('floating SidePanel', () => {
	let clientWidthSpy: jest.SpyInstance;

	const setup = (
		props: React.ComponentProps<typeof FloatingExample> = {}
	) => {
		const {getByRole, getByText} = render(<FloatingExample {...props} />);
		const panel = getByRole('complementary');
		const slideout = panel.parentElement as HTMLElement;

		return {
			container: slideout.parentElement as HTMLElement,
			floatingToggle: getByText('Toggle floating'),
			inside: getByText('Inside'),
			openToggle: getByText('Toggle open'),
			outside: getByText('Outside'),
			panel,
			slideout,
		};
	};

	beforeEach(() => {
		jest.useFakeTimers();

		clientWidthSpy = jest
			.spyOn(HTMLElement.prototype, 'clientWidth', 'get')
			.mockReturnValue(1024);
	});

	afterEach(() => {
		clientWidthSpy.mockRestore();

		jest.useRealTimers();
	});

	it('opens and closes floating without pushing the container, and returns focus on close', () => {
		const {container, inside, openToggle, outside, panel, slideout} = setup(
			{
				defaultFloating: true,
			}
		);

		outside.focus();

		act(() => openToggle.click());

		act(() => jest.advanceTimersByTime(140));

		expect(panel).toHaveClass('c-slideout-show');
		expect(slideout).not.toHaveClass('c-slideout-push');
		expect(container).not.toHaveClass('c-slideout-push-end');
		expect(outside).toHaveFocus();

		inside.focus();

		act(() => openToggle.click());

		expect(outside).toHaveFocus();
		expect(panel).toHaveAttribute('inert');

		act(() => jest.advanceTimersByTime(140));

		expect(slideout).not.toHaveClass('c-slideout-shown');
	});

	it('mounts open floating without a push or transition on the container', () => {
		const {container, panel} = setup({
			defaultFloating: true,
			defaultOpen: true,
		});

		expect(panel).toHaveClass('c-slideout-show');
		expect(container).not.toHaveClass('c-slideout-push-end');
		expect(container).not.toHaveClass('c-slideout-transition');
	});

	it.each([true, false])(
		'keeps the same shown panel when switching presentation while open (floating at start: %s)',
		(floatingAtStart) => {
			const {container, floatingToggle, panel, slideout} = setup({
				defaultFloating: floatingAtStart,
				defaultOpen: true,
			});

			act(() => jest.advanceTimersByTime(70));

			act(() => floatingToggle.click());

			act(() => jest.advanceTimersByTime(10));

			act(() => floatingToggle.click());

			act(() => jest.advanceTimersByTime(10));

			act(() => floatingToggle.click());

			act(() => jest.advanceTimersByTime(500));

			expect(document.querySelector('aside')).toBe(panel);
			expect(panel).toHaveClass('c-slideout-show');
			expect(slideout.classList.contains('c-slideout-push')).toBe(
				floatingAtStart
			);
			expect(container.classList.contains('c-slideout-push-end')).toBe(
				floatingAtStart
			);
			expect(container).not.toHaveClass('c-slideout-transition');
		}
	);

	it.each([true, false])(
		'stays open on ESC with closeOnEscape false (floating: %s)',
		(floatingAtMount) => {
			const onOpenChange = jest.fn();

			const {panel} = setup({
				closeOnEscape: false,
				defaultFloating: floatingAtMount,
				defaultOpen: true,
				onOpenChange,
			});

			act(() => {
				document.dispatchEvent(
					new KeyboardEvent('keydown', {bubbles: true, key: 'Escape'})
				);
			});

			expect(onOpenChange).not.toHaveBeenCalled();
			expect(panel).not.toHaveAttribute('inert');
		}
	);

	it.each([
		[
			'floating to pushed',
			true,
			'floatingToggle',
			'outside',
			'floatingToggle',
		],
		['pushed to floating', false, 'floatingToggle', 'outside', 'outside'],
	] as const)(
		'moves focus on close by the presentation at close after switching from %s',
		(_, floatingAtOpen, atOpen, beforeClose, expected) => {
			const elements = setup({defaultFloating: floatingAtOpen});

			elements[atOpen].focus();

			act(() => elements.openToggle.click());

			act(() => jest.advanceTimersByTime(140));

			expect(elements.container).not.toHaveClass('c-slideout-transition');

			act(() => elements.floatingToggle.click());

			act(() => jest.advanceTimersByTime(140));

			expect(elements.slideout).toHaveClass('c-slideout-shown');

			elements[beforeClose].focus();

			act(() => elements.openToggle.click());

			expect(elements[expected]).toHaveFocus();
		}
	);

	it.each([
		['on a mobile device', {}, 767],
		['with a backdrop', {backdrop: true}, 1024],
	])('is not floating %s', (_, props, width) => {
		clientWidthSpy.mockReturnValue(width);

		const {container, slideout} = setup({
			...props,
			defaultFloating: true,
			defaultOpen: true,
		});

		expect(slideout).toHaveClass('c-slideout-push');
		expect(container).toHaveClass('c-slideout-push-end');
	});
});
