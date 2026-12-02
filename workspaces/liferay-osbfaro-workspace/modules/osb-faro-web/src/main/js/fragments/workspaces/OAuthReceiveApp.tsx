import BundleRouter from 'route-middleware/BundleRouter';
import GuestPageApp, {IGuestPageAppProps} from '../GuestPageApp';
import OAuthReceive from 'settings/pages/OAuthReceive';
import React from 'react';

const OAuthReceiveApp: React.FC<IGuestPageAppProps> = (props) => (
	<GuestPageApp {...props}>
		<BundleRouter data={OAuthReceive} />
	</GuestPageApp>
);

export default OAuthReceiveApp;
