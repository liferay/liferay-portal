import BundleRouter from 'route-middleware/BundleRouter';
import PageApp, {IPageAppProps} from '../PageApp';
import React from 'react';
import SegmentsList from 'segment/pages/List';

const SegmentsApp: React.FC<IPageAppProps> = (props) => (
	<PageApp {...props}>
		<BundleRouter data={SegmentsList} />
	</PageApp>
);

export {SegmentsApp as Segments};
