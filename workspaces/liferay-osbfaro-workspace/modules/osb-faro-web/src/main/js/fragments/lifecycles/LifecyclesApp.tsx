import BundleRouter from 'route-middleware/BundleRouter';
import ErrorPage from 'shared/pages/ErrorPage';
import LifecycleDashboard from 'lifecycle/pages/BaseLifecycle';
import PageApp, {IPageAppProps} from '../PageApp';
import React from 'react';
import {LDPElement} from 'shared/components/LDPElement';

const LifecyclesApp: React.FC<IPageAppProps> = (props) => (
	<PageApp {...props}>
		<LDPElement fallback={<ErrorPage />}>
			<BundleRouter data={LifecycleDashboard} destructured={false} />
		</LDPElement>
	</PageApp>
);

export default LifecyclesApp;
