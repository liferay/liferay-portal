import BundleRouter from 'route-middleware/BundleRouter';
import ExperimentsList from 'experiments/pages/ExperimentsListPage';
import PageApp, {IPageAppProps} from '../PageApp';
import React from 'react';

const TestsApp: React.FC<IPageAppProps> = (props) => (
	<PageApp {...props}>
		<BundleRouter data={ExperimentsList} destructured={false} />
	</PageApp>
);

export {TestsApp as Tests};
