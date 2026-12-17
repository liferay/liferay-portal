import ClayLink from '@clayui/link';
import DataValue from 'shared/components/DataValue';
import getCN from 'classnames';
import React from 'react';
import {isNil} from 'lodash';
import {PropTypes} from 'prop-types';
import {setUriQueryValues} from 'shared/util/url';
import withPageConfig from 'shared/hoc/WithPageConfig';

class SourceCell extends React.Component {
	static propTypes = {
		data: PropTypes.shape({
			dataSourceId: PropTypes.string,
			dataSourceName: PropTypes.string
		})
	};

	render() {
		const {
			className,
			data: {dataSourceId, dataSourceName}
		} = this.props;

		return (
			<td className={getCN('table-cell-expand', className)}>
				{!isNil(dataSourceId) ? (
					<ClayLink
						className='text-truncate'
						href={setUriQueryValues({id: dataSourceId}, this.props.pageConfig.dataSourceURL)}
					>
						<DataValue value={dataSourceName} />
					</ClayLink>
				) : (
					<DataValue value={dataSourceName} />
				)}
			</td>
		);
	}
}

export default withPageConfig(SourceCell);
