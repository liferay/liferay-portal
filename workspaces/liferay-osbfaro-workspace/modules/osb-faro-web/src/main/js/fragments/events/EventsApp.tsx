import BundleRouter from 'route-middleware/BundleRouter';
import EventAnalysisList from 'event-analysis/pages/List';
import PageApp, {IPageAppProps} from '../PageApp';
import React from 'react';

const EventsApp: React.FC<IPageAppProps> = (props) => (
	<PageApp {...props}>
		<BundleRouter data={EventAnalysisList} destructured={false} />
	</PageApp>
);

export {EventsApp as Events};
