import BundleRouter from 'route-middleware/BundleRouter';
import GuestPageApp, {IGuestPageAppProps} from '../GuestPageApp';
import React from 'react';
import Workspaces from 'shared/pages/Workspaces';

const WorkspacesApp: React.FC<IGuestPageAppProps> = (props) => (
	<GuestPageApp {...props}>
		<BundleRouter data={Workspaces} />
	</GuestPageApp>
);

export {WorkspacesApp as Workspaces};
