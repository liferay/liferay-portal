/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import React, {useEffect, useRef, useState} from 'react';

import Icon from './Icon';

import type {FDSVisualizationModeItemAction} from '@liferay/js-api/data-set';

export interface IMenuOption {
	action: () => void;
	disabled?: boolean;
	icon?: string;
	label: string;
}

interface ICardMenuProps {
	actions: ReadonlyArray<FDSVisualizationModeItemAction>;
	moves: IMenuOption[];
	title: string;
}

// A dropdown made of the Clay classes the page already has: it lists the
// moves to the other columns, then the actions of the data set for the item.

export default function CardMenu({actions, moves, title}: ICardMenuProps) {
	const [open, setOpen] = useState(false);

	const ref = useRef<HTMLDivElement>(null);

	useEffect(() => {
		if (!open) {
			return;
		}

		const handleClick = (event: MouseEvent) => {
			if (!ref.current?.contains(event.target as Node)) {
				setOpen(false);
			}
		};

		const handleKeyDown = (event: KeyboardEvent) => {
			if (event.key === 'Escape') {
				setOpen(false);
			}
		};

		document.addEventListener('click', handleClick);
		document.addEventListener('keydown', handleKeyDown);

		return () => {
			document.removeEventListener('click', handleClick);
			document.removeEventListener('keydown', handleKeyDown);
		};
	}, [open]);

	const options: IMenuOption[] = [
		...moves,
		...actions.map(({disabled, execute, icon, label}) => ({
			action: execute,
			disabled,
			icon,
			label,
		})),
	];

	return (
		<div className="dropdown liferay-sample-fds-kanban-menu" ref={ref}>
			<button
				aria-expanded={open}
				aria-haspopup="menu"
				aria-label={`Actions for ${title}`}
				className="btn btn-monospaced btn-sm btn-unstyled"
				onClick={() => setOpen(!open)}
				type="button"
			>
				<Icon symbol="ellipsis-v" />
			</button>

			<ul
				className={`dropdown-menu dropdown-menu-right ${open ? 'show' : ''}`}
				role="menu"
			>
				{options.map(({action, disabled, icon, label}) => (
					<li key={label} role="none">
						<button
							className="dropdown-item"
							disabled={disabled}
							onClick={() => {
								setOpen(false);

								action();
							}}
							role="menuitem"
							type="button"
						>
							{icon && <Icon className="mr-2" symbol={icon} />}

							{label}
						</button>
					</li>
				))}
			</ul>
		</div>
	);
}
