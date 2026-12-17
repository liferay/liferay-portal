import ClayPanel from '@clayui/panel';
import getCN from 'classnames';
import React from 'react';
import {Text} from '@clayui/core';

interface ICardProps extends React.HTMLAttributes<HTMLElement> {
	innerPadding?: boolean;
	label?: React.ReactNode;
	title: string;
}

const Card: React.FC<ICardProps> & {
	SubHeader: typeof SubHeader;
} = ({children, innerPadding = true, label, title}) => (
	<ClayPanel className="mb-4" displayType="secondary">
		<ClayPanel.Header
			className={getCN({
				'align-items-center d-flex justify-content-between': label,
			})}
		>
			<h2 className="mb-0 p-2 text-6 text-dark">{title}</h2>

			{label}
		</ClayPanel.Header>

		<ClayPanel.Body
			className={getCN({
				'p-0': !innerPadding,
				'p-4': innerPadding,
			})}
		>
			{children}
		</ClayPanel.Body>
	</ClayPanel>
);

interface ISubHeaderProps {
	title: string;
}

export const SubHeader: React.FC<ISubHeaderProps> = ({title}) => (
	<div className="mb-4">
		<Text color="secondary" size={3} weight="semi-bold">
			{title.toUpperCase()}
		</Text>

		<hr className="my-2" />
	</div>
);

Card.SubHeader = SubHeader;

export {Card};
