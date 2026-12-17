import omitDefinedProps from 'shared/util/omitDefinedProps';
import React from 'react';
import {compose, withDataSource} from 'shared/hoc';
import {DataSource} from 'shared/util/records';
import {getDataSourceDescriptor} from 'settings/components/data-source/getDataSourceDescriptor';
import {PropTypes} from 'prop-types';

export class Edit extends React.Component {
	static propTypes = {
		dataSource: PropTypes.instanceOf(DataSource).isRequired
	};

	render() {
		const {dataSource, ...otherProps} = this.props;

		const EditPage = getDataSourceDescriptor(dataSource.providerType)
			?.EditPage;

		if (EditPage) {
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
