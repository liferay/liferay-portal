import * as API from 'shared/api';
import DeleteMetricModal from '../DeleteMetricModal';
import React from 'react';
import {addAlert} from 'shared/util/alerts';
import {Alert} from 'shared/types';
import {fireEvent, render, screen, waitFor} from '@testing-library/react';
import {IOverviewMetricDefinition} from 'shared/api/overview-metrics';
import {OverviewMetricSource} from 'lifecycle/utils/types';
import {useModal} from '@clayui/modal';
import {WorkspacePage} from 'test/mock-page-context';

jest.mock('shared/api');

jest.mock('shared/util/alerts', () => ({
	addAlert: jest.fn(),
}));

const SUGGESTED: IOverviewMetricDefinition[] = [
	{
		accountLifecycleMetricSource: OverviewMetricSource.Suggested,
		accountLifecycles: [],
		description: '',
		id: 'suggested-new',
		key: 'new-accounts',
		name: '',
	},
	{
		accountLifecycleMetricSource: OverviewMetricSource.Suggested,
		accountLifecycles: [],
		description: '',
		id: 'suggested-total',
		key: 'total-accounts',
		name: '',
	},
];

const CUSTOM: IOverviewMetricDefinition[] = [
	{
		accountLifecycleMetricSource: OverviewMetricSource.Custom,
		accountLifecycles: [],
		description: 'Enterprise customers',
		id: 'custom-1',
		name: 'Enterprise Accounts',
	},
	{
		accountLifecycleMetricSource: OverviewMetricSource.Custom,
		accountLifecycles: [],
		description: 'No recent activity',
		id: 'custom-2',
		name: 'Inactive Accounts',
	},
];

const deleteMock = API.overviewMetrics
	.deleteOverviewMetric as unknown as jest.Mock;

const OpenDeleteMetricModal = (
	props: Omit<React.ComponentProps<typeof DeleteMetricModal>, 'observer'>
) => {
	const {observer} = useModal({defaultOpen: true});

	return <DeleteMetricModal {...props} observer={observer} />;
};

const renderModal = () => {
	const onClose = jest.fn();
	const onDeleted = jest.fn();

	render(
		<WorkspacePage groupId="123">
			<OpenDeleteMetricModal
				allMetrics={[...SUGGESTED, ...CUSTOM]}
				metric={CUSTOM[0]}
				onClose={onClose}
				onDeleted={onDeleted}
			/>
		</WorkspacePage>
	);

	return {onClose, onDeleted};
};

describe('DeleteMetricModal', () => {
	beforeEach(() => {
		deleteMock.mockImplementation(() => Promise.resolve({}));
	});

	afterEach(() => {
		(addAlert as jest.Mock).mockClear();
		deleteMock.mockReset();
	});

	it('preselects the first option and leaves out the deleted metric', async () => {
		renderModal();

		const trigger = await screen.findByLabelText(/replacement metric/i);

		expect(trigger.textContent).toMatch(/new accounts/i);

		fireEvent.click(trigger);

		expect(await screen.findByText(/^inactive accounts$/i)).toBeTruthy();
		expect(screen.queryByText(/^enterprise accounts$/i)).toBeNull();
	});

	it('groups the options and filters them with the search', async () => {
		renderModal();

		fireEvent.click(await screen.findByLabelText(/replacement metric/i));

		expect(await screen.findByText(/^suggested$/i)).toBeTruthy();
		expect(screen.getByText(/^custom metrics$/i)).toBeTruthy();

		fireEvent.change(screen.getByPlaceholderText(/^search$/i), {
			target: {value: 'inactive'},
		});

		expect(screen.getByText(/^inactive accounts$/i)).toBeTruthy();

		// Only the trigger still shows it; the menu item is filtered out.

		expect(screen.getAllByText(/^new accounts$/i)).toHaveLength(1);
		expect(screen.queryByText(/^suggested$/i)).toBeNull();

		fireEvent.change(screen.getByPlaceholderText(/^search$/i), {
			target: {value: 'zzz'},
		});

		expect(screen.getByText(/^no results were found$/i)).toBeTruthy();
	});

	it('deletes with the chosen replacement and reports it', async () => {
		const {onClose, onDeleted} = renderModal();

		fireEvent.click(await screen.findByLabelText(/replacement metric/i));

		fireEvent.click(await screen.findByText(/^inactive accounts$/i));

		fireEvent.click(screen.getByRole('button', {name: /^delete$/i}));

		await waitFor(() =>
			expect(deleteMock).toHaveBeenCalledWith({
				groupId: '123',
				metricId: 'custom-1',
				replacementMetricId: 'custom-2',
			})
		);

		await waitFor(() => expect(onClose).toHaveBeenCalled());

		expect(onDeleted).toHaveBeenCalledWith('custom-1', CUSTOM[1]);

		expect(addAlert).toHaveBeenCalledWith({
			alertType: Alert.Types.Success,
			message:
				'Enterprise Accounts was deleted and replaced with Inactive Accounts.',
		});
	});

	it('keeps the modal open and shows an error when the delete fails', async () => {
		deleteMock.mockImplementation(() => Promise.reject(new Error('fail')));

		const {onClose, onDeleted} = renderModal();

		await screen.findByLabelText(/replacement metric/i);

		fireEvent.click(screen.getByRole('button', {name: /^delete$/i}));

		await waitFor(() =>
			expect(addAlert).toHaveBeenCalledWith(
				expect.objectContaining({alertType: Alert.Types.Error})
			)
		);

		expect(onDeleted).not.toHaveBeenCalled();
		expect(onClose).not.toHaveBeenCalled();
	});
});
