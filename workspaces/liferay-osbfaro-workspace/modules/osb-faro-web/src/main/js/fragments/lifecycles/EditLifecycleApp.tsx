import BundleRouter from 'route-middleware/BundleRouter';
import ErrorPage from 'shared/pages/ErrorPage';
import LifecycleCreate from 'lifecycle/pages/CreateLifecycle';
import LifecycleDuplicate from 'lifecycle/pages/DuplicateLifecycle';
import LifecycleEdit from 'lifecycle/pages/EditLifecycle';
import PageApp, {IPageAppProps} from '../PageApp';
import React from 'react';
import {LDPElement} from 'shared/components/LDPElement';
import {usePageConfig} from 'shared/context/pageConfig';

const LifecycleEditor = () => {
	const {lifecycleId, sourceLifecycleId} = usePageConfig().params;

	let lifecycleEditor: React.ComponentType = LifecycleCreate;

	if (lifecycleId) {
		lifecycleEditor = LifecycleEdit;
	}
	else if (sourceLifecycleId) {
		lifecycleEditor = LifecycleDuplicate;
	}

	return <BundleRouter data={lifecycleEditor} destructured={false} />;
};

const EditLifecycleApp: React.FC<IPageAppProps> = (props) => (
	<PageApp {...props}>
		<LDPElement fallback={<ErrorPage />}>
			<LifecycleEditor />
		</LDPElement>
	</PageApp>
);

export default EditLifecycleApp;
