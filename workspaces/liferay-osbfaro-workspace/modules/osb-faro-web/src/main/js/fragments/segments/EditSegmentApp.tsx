import BundleRouter from 'route-middleware/BundleRouter';
import PageApp, {IPageAppProps} from '../PageApp';
import React from 'react';
import SegmentEdit from 'segment/pages/Edit';

const EditSegmentApp: React.FC<IPageAppProps> = (props) => (
	<PageApp {...props}>
		<BundleRouter data={SegmentEdit} />
	</PageApp>
);

export default EditSegmentApp;
