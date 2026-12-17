import ClayLink from '@clayui/link';
import DataValue from 'shared/components/DataValue';
import getCN from 'classnames';
import React from 'react';
import TextTruncate from 'shared/components/TextTruncate';
import {noop} from 'lodash';

interface INameProps {
	className?: string;
	data: {
		id?: string;
		name: string;
		[key: string]: any;
	};
	disabled?: boolean;
	maxWidth?: number;
	nameKey?: string;
	renderIcon?: Function;
	renderSecondaryInfo?: (data: INameProps['data']) => React.ReactNode;
	routeFn?: Function;
	tooltip?: boolean;
}

interface ISecondaryInfoProps {
	data: INameProps['data'];
	renderSecondaryInfo?: INameProps['renderSecondaryInfo'];
}

const SecondaryInfo: React.FC<ISecondaryInfoProps> = ({
	data,
	renderSecondaryInfo,
}) => {
	if (!renderSecondaryInfo) {
		return null;
	}

	return (
		<div className="secondary-info text-truncate">
			<DataValue
				format={(secondaryInfo) => secondaryInfo}
				value={renderSecondaryInfo(data)}
			/>
		</div>
	);
};

const Name: React.FC<INameProps> = ({
	className,
	data,
	disabled = false,
	maxWidth,
	nameKey = 'name',
	renderIcon,
	renderSecondaryInfo,
	routeFn = noop,
	tooltip = false,
}) => {
	const name = data[nameKey];

	const url = routeFn({data});

	const titleContent = (
		<DataValue
			format={(value) =>
				tooltip ? <TextTruncate title={value} /> : value
			}
			value={name}
		/>
	);

	return (
		<td className={getCN('name-cell-root', className)}>
			<div
				className="content-container"
				style={maxWidth ? {maxWidth: `${maxWidth}px`} : undefined}
			>
				{!!renderIcon && (
					<div className="icon-container">{renderIcon(data)}</div>
				)}

				<div className="text-truncate">
					<div className="table-title text-truncate">
						{disabled || !url ? (
							titleContent
						) : (
							<ClayLink className="text-truncate" href={url}>
								{titleContent}
							</ClayLink>
						)}
					</div>

					<SecondaryInfo
						data={data}
						renderSecondaryInfo={renderSecondaryInfo}
					/>
				</div>
			</div>
		</td>
	);
};

export default Name;
