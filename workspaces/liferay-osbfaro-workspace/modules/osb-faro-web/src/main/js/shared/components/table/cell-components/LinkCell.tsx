import ClayLink from '@clayui/link';
import React from 'react';
import TextTruncate from 'shared/components/TextTruncate';

interface ILinkCellProps {
	data: {id?: string; name: string};
	hrefFormatter: (data: any) => string;
}

const LinkCell = ({data, hrefFormatter}: ILinkCellProps) => (
	<td className="table-cell-expand" key={data.id}>
		<div className="table-title text-truncate">
			<ClayLink href={hrefFormatter(data)}>
				<TextTruncate title={data.name} />
			</ClayLink>
		</div>
	</td>
);

export default LinkCell;
