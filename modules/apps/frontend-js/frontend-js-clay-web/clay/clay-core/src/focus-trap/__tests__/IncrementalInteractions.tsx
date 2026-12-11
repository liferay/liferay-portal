/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React, {useRef, useState} from 'react';

import '@testing-library/jest-dom';

import {Button, FocusTrap} from '../../';

type Props = {
	active?: boolean;
	enableSecondButtonRef?: boolean;
	keepTriggerUsable?: boolean;
};

function Component({
	active: initialActive = false,
	enableSecondButtonRef = false,
	keepTriggerUsable = false,
}: Props) {
	const [active, setActive] = useState(initialActive);
	const secondButtonRef = useRef<HTMLButtonElement>(null);
	const triggerRef = useRef<HTMLButtonElement>(null);

	return (
		<>
			<Button onClick={() => setActive(true)} ref={triggerRef}>
				Active Trap
			</Button>

			<p>Page element</p>

			<FocusTrap
				active={active}
				focusElementRef={secondButtonRef}
				keepUsableOutside={keepTriggerUsable ? [triggerRef] : undefined}
			>
				<Button>First Button</Button>

				<Button {...(enableSecondButtonRef && {ref: secondButtonRef})}>
					Second Button
				</Button>
			</FocusTrap>
		</>
	);
}

describe('FocusTrap incremental interactions', () => {
	it('click trigger to activate the focus trap', async () => {
		render(<Component />);

		expect(
			document.querySelector('[data-focus-scope-start="true"]')
		).not.toBeInTheDocument();

		userEvent.click(screen.getByText('Active Trap'));

		expect(
			document.querySelector('[data-focus-scope-start="true"]')
		).toBeInTheDocument();
	});

	it('focus in the first focusable element when the focus trap is active', () => {
		render(<Component active />);

		expect(screen.getByText('First Button')).toHaveFocus();
	});

	it('focus an specific focusable element when the focus trap is active', () => {
		render(<Component active enableSecondButtonRef />);

		expect(screen.getByText('Second Button')).toHaveFocus();
	});

	it('keeps focus within trap', () => {
		render(<Component active />);

		expect(screen.getByText('First Button')).toHaveFocus();

		userEvent.tab();

		expect(screen.getByText('Second Button')).toHaveFocus();

		userEvent.tab();

		expect(screen.getByText('First Button')).toHaveFocus();
	});

	describe('keepUsableOutside', () => {
		it('keeps the listed element out of the page lock', () => {
			render(<Component active keepTriggerUsable />);

			const trigger = screen.getByText('Active Trap');

			expect(trigger.closest('[aria-hidden="true"]')).toBeNull();
			expect(trigger.closest('[inert]')).toBeNull();

			const pageElement = screen.getByText('Page element');

			expect(
				pageElement.closest('[aria-hidden="true"], [inert]')
			).not.toBeNull();
		});

		it('keeps focus within trap', () => {
			render(<Component active keepTriggerUsable />);

			const trigger = screen.getByText('Active Trap');

			expect(screen.getByText('First Button')).toHaveFocus();

			userEvent.tab();

			expect(screen.getByText('Second Button')).toHaveFocus();

			userEvent.tab();

			expect(screen.getByText('First Button')).toHaveFocus();
			expect(trigger).not.toHaveFocus();
		});
	});
});
