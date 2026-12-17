import omitDefinedProps from 'shared/util/omitDefinedProps';
import React from 'react';
import {compose, withDataSource} from 'shared/hoc';
import {ConfigureCSV} from './ConfigureCSV';
import {DataSource} from 'shared/util/records';
import {DataSourceTypes} from 'shared/util/constants';
import {PropTypes} from 'prop-types';

const PAGE_MAP = {
	[DataSourceTypes.Csv]: ConfigureCSV
};

export class Edit extends React.Component {
	static propTypes = {
		dataSource: PropTypes.instanceOf(DataSource).isRequired
	};

	render() {
		const {dataSource, ...otherProps} = this.props;

		const Page = PAGE_MAP[dataSource.providerType];

		if (Page) {
			return (
				<EditPage
					{...omitDefinedProps(otherProps, Edit.propTypes)}
					dataSource={dataSource}
				/>
			);
		}
	}
}

export default compose(withDataSource)(Edit);
