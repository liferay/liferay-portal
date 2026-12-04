import EditLifecycleApp from '../EditLifecycleApp';
import React from 'react';
import {IPageAppProps} from '../../PageApp';
import {render, screen} from 'test/render';
import {WorkspacePage} from 'test/mock-page-context';

jest.mock('../../PageApp', () => ({
	__esModule: true,
	default: ({children}: {children: React.ReactNode}) => children,
}));

jest.mock('lifecycle/pages/CreateLifecycle', () => ({
	__esModule: true,
	default: () => <div data-testid="lifecycle-editor">{'create'}</div>,
}));

jest.mock('lifecycle/pages/DuplicateLifecycle', () => ({
	__esModule: true,
	default: () => <div data-testid="lifecycle-editor">{'duplicate'}</div>,
}));

jest.mock('lifecycle/pages/EditLifecycle', () => ({
	__esModule: true,
	default: () => <div data-testid="lifecycle-editor">{'edit'}</div>,
}));

jest.mock('lifecycle/pages/EditLifecycleOverviewMetrics', () => ({
	__esModule: true,
	default: () => (
		<div data-testid="lifecycle-editor">{'overview-metrics'}</div>
	),
}));

const renderApp = (params: {[name: string]: string}) =>
	render(
		<WorkspacePage ldpEnabled params={params}>
			<EditLifecycleApp {...({} as IPageAppProps)} />
		</WorkspacePage>
	);

describe('EditLifecycleApp', () => {
	it.each<[{[name: string]: string}, string]>([
		[{lifecycleId: '9', view: 'overview-metrics'}, 'overview-metrics'],
		[{lifecycleId: '9'}, 'edit'],
		[{lifecycleId: '9', view: 'unknown'}, 'edit'],
		[{sourceLifecycleId: '9'}, 'duplicate'],
		[{view: 'overview-metrics'}, 'create'],
		[{}, 'create'],
	])('renders the editor for %p: %s', (params, editor) => {
		renderApp(params);

		expect(screen.getByTestId('lifecycle-editor')).toHaveTextContent(
			new RegExp(`^${editor}$`)
		);
	});
});
