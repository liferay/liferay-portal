import BundleRouter from 'route-middleware/BundleRouter';
import ExperimentOverview from 'experiments/pages/ExperimentOverviewPage';
import PageApp, {IPageAppProps} from '../PageApp';
import React from 'react';

const TestApp: React.FC<IPageAppProps> = (props) => (
	<PageApp {...props}>
		<BundleRouter data={ExperimentOverview} destructured={false} />
	</PageApp>
);

export default TestApp;
