/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayLayout from '@clayui/layout';
import {ClayVerticalNav} from '@clayui/nav';
import React, {useMemo, useState} from 'react';

type Item = {
	component: React.ReactNode;
	id: string;
	label: string;
};

type VerticalNavItem = Item & {
	active: boolean;
	onClick: () => void;
};

export default function VerticalNavLayout({
	active: activeProp,
	aside,
	items,
	onActiveChange,
	rowClassName = 'min-vh-100',
}: {
	active?: string;
	aside?: React.ReactNode;
	items: Item[];
	onActiveChange?: (id: string) => void;
	rowClassName?: string;
}) {
	const [activeState, setActiveState] = useState<string>(items[0].id);

	const active = activeProp ?? activeState;

	const verticalNavItems: VerticalNavItem[] = useMemo(
		() =>
			items.map((item) => ({
				...item,
				active: active === item.id,
				onClick: () => {
					setActiveState(item.id);

					onActiveChange?.(item.id);
				},
			})),
		[active, items, onActiveChange]
	);

	const activeComponent = useMemo(() => {
		const activeItem = items.find((item) => item.id === active);

		return activeItem?.component || items[0].component;
	}, [active, items]);

	return (
		<ClayLayout.ContainerFluid size={false}>
			<ClayLayout.Row className={rowClassName}>
				<ClayLayout.Col
					className="cms-sidebar-nav sidebar-layout"
					md="auto"
					sm={12}
				>
					<div
						className="px-md-2 py-3 py-md-4"
						data-testid="cms-vertical-nav"
					>
						<ClayVerticalNav items={verticalNavItems} />
					</div>
				</ClayLayout.Col>

				<ClayLayout.Col className="col-md" sm={12}>
					{activeComponent}
				</ClayLayout.Col>

				{aside && (
					<ClayLayout.Col
						className="bg-white border-left cms-sidebar-aside p-4"
						md="auto"
						sm={12}
					>
						{aside}
					</ClayLayout.Col>
				)}
			</ClayLayout.Row>
		</ClayLayout.ContainerFluid>
	);
}
