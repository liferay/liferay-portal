import ClayButton from '@clayui/button';
import getCN from 'classnames';
import React from 'react';
import {Icon} from '@clayui/core';

interface IPickerTriggerButtonProps
	extends React.ButtonHTMLAttributes<HTMLButtonElement> {
	buttonClassName?: string;
	iconClassName?: string;
	label: string;
	size?: 'regular' | 'sm' | 'xs';
}

const PickerTriggerButton = React.forwardRef<
	HTMLButtonElement,
	IPickerTriggerButtonProps
>(
	(
		{
			buttonClassName,
			className,
			iconClassName,
			label,
			size = 'sm',
			...rest
		},
		ref
	) => (
		<ClayButton
			{...rest}
			className={getCN('rounded-lg', buttonClassName, {
				show: className?.split(' ').includes('show'),
			})}
			displayType="secondary"
			ref={ref}
			size={size}
		>
			<span className="text-truncate">{label}</span>

			<Icon
				className={getCN(
					'inline-item inline-item-after',
					iconClassName
				)}
				symbol="caret-double"
			/>
		</ClayButton>
	)
);

export default PickerTriggerButton;
