import AssetsList from 'assets/pages/List';
import BundleRouter from 'route-middleware/BundleRouter';
import PageApp, {IPageAppProps} from '../PageApp';
import React from 'react';

const AssetsApp: React.FC<IPageAppProps> = (props) => (
	<PageApp {...props}>
		<BundleRouter data={AssetsList} destructured={false} />
	</PageApp>
);

export {AssetsApp as Assets};
