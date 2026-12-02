/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {ClayButtonWithIcon} from '@clayui/button';
import Icon from '@clayui/icon';
import classnames from 'classnames';
import React from 'react';

import {useSidePanel} from './context';

type Props = {

	/**
	 * Children content to render a content.
	 */
	children: React.ReactNode;

	/**
	 * Sets the CSS className for the component.
	 */
	className?: string;

	/**
	 * HTML properties that are applied to the close button.
	 */
	closeButtonProps?: React.ButtonHTMLAttributes<HTMLButtonElement>;

	/**
	 * Sets when the close button is visible. `keyboard` keeps it hidden until
	 * it receives keyboard focus, and `hidden` leaves it out, for example when
	 * the content of the Header already holds a control that closes the Side
	 * Panel.
	 */
	closeButtonVisibility?: 'hidden' | 'keyboard' | 'visible';

	/**
	 * Messages for the Side Panel Header.
	 */
	messages?: Messages;

	/**
	 * Function to execute when the back button is pressed.
	 */
	onBack?: () => void;

	/**
	 * Property to make the Header sticky. Absolutely positioned SidePanel's
	 * should have the `sidebar-header` `top` CSS property adjusted to account
	 * for any fixed or sticky navigation bars on the page.
	 */
	sticky?: boolean;
};

export type Messages = {
	backAriaLabel?: string;
	closeAriaLabel?: string;
};

export function Header({
	children,
	className,
	closeButtonProps,
	closeButtonVisibility = 'visible',
	messages = {
		backAriaLabel: 'Go back.',
		closeAriaLabel: 'Close the side panel.',
	},
	sticky,
	onBack,
}: Props) {
	const {onOpenChange} = useSidePanel();

	return (
		<div
			className={classnames(
				'sidebar-header',
				{
					'sticky-top': sticky,
				},
				className
			)}
		>
			<div className="autofit-row">
				{onBack ? (
					<div className="autofit-col">
						<ClayButtonWithIcon
							aria-label={messages.backAriaLabel}
							className="component-action ml-n2"
							displayType={null}
							onClick={onBack}
							symbol="angle-left"
						/>
					</div>
				) : null}

				<div className="autofit-col autofit-col-expand">{children}</div>

				{closeButtonVisibility !== 'hidden' && (
					<div className="autofit-col">
						<button
							aria-label={messages.closeAriaLabel}
							{...closeButtonProps}
							className={classnames(
								'close',
								{
									'sr-only sr-only-focusable position-static':
										closeButtonVisibility === 'keyboard',
								},
								closeButtonProps?.className
							)}
							onClick={(event) => {
								closeButtonProps?.onClick?.(event);

								if (!event.defaultPrevented) {
									onOpenChange(false);
								}
							}}
							type="button"
						>
							<Icon symbol="times" />
						</button>
					</div>
				)}
			</div>
		</div>
	);
}
