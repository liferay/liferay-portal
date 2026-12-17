import ConnectorDataSourceView from 'settings/data-sources/connectors/ConnectorDataSourceView';
import omitDefinedProps from 'shared/util/omitDefinedProps';
import PropTypes from 'prop-types';
import React, {ComponentType} from 'react';
import {DataSource} from 'shared/util/records';
import {getDataSourceDescriptor} from 'settings/components/data-source/getDataSourceDescriptor';
import {withDataSource} from 'shared/hoc';

interface IViewProps {
	dataSource: DataSource;
	[key: string]: any;
}

export class View extends React.Component<IViewProps> {
	static propTypes = {
		dataSource: PropTypes.instanceOf(DataSource).isRequired,
	};

	render() {
		const {dataSource, ...otherProps} = this.props;

		const OverviewPage = getDataSourceDescriptor(
			dataSource.providerType
		)?.OverviewPage;

		if (OverviewPage) {
			return (
				<OverviewPage
					{...omitDefinedProps(otherProps, View.propTypes)}
					dataSource={dataSource}
				/>
			);
		}

		return <ConnectorDataSourceView dataSource={dataSource} />;
	}
}

export default withDataSource(View) as ComponentType<any>;
