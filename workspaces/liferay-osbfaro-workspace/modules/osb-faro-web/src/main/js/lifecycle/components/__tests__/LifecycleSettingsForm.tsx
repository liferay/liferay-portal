import LifecycleSettingsForm from '../LifecycleSettingsForm';
import React from 'react';
import {fireEvent, render, screen, waitFor, within} from 'test/render';
import {resetBodyWidth, setBodyWidth} from 'test/body-width';
import {useLifecycleSettingsForm} from 'lifecycle/hooks/useLifecycleSettingsForm';
import {useRequest} from 'shared/hooks/useRequest';
import {WorkspacePage} from 'test/mock-page-context';

jest.mock('shared/hooks/useRequest', () => ({
	useRequest: jest.fn(),
}));

jest.mock('react-redux', () => ({
	...jest.requireActual('react-redux'),
	useDispatch: () => jest.fn(),
}));

jest.mock('shared/hooks/useUnsavedChangesPrompt', () => ({
	useUnsavedChangesPrompt: jest.fn(),
}));

jest.mock('shared/hooks/useTimeZone', () => ({
	useTimeZone: () => ({timeZoneId: 'UTC'}),
}));

jest.mock('lifecycle/components/SelectMetricModal', () => ({
	__esModule: true,
	default: ({
		onClose,
		onMetricDeleted,
	}: {
		onClose: () => void;
		onMetricDeleted: (id: string, replacement: object) => void;
	}) => (
		<button
			onClick={() => {
				onMetricDeleted('suggested-total-accounts', {
					description: 'Replacement',
					id: '9',
					lifecycles: [],
					name: 'Replacement Metric',
					source: 'custom',
				});

				onClose();
			}}
			type="button"
		>
			{'Delete Total Accounts'}
		</button>
	),
}));

jest.mock('lifecycle/components/MetricDefinitionForm', () => {
	const {useEffect} = jest.requireActual('react');

	const {withCriteria} = jest.requireActual('lifecycle/utils/metricForm');

	return ({
		metric,
		onChange,
		onCompletenessChange,
	}: {
		metric: {description: string; name: string};
		onChange: (metric: object) => void;
		onCompletenessChange: (complete: boolean) => void;
	}) => {
		useEffect(() => {
			onCompletenessChange(!!metric.name && !!metric.description);
		}, [metric, onCompletenessChange]);

		return (
			<>
				<label htmlFor="name">{'Name'}</label>
				<input
					id="name"
					onChange={(event) =>
						onChange({...metric, name: event.target.value})
					}
					value={metric.name}
				/>

				<label htmlFor="description">{'Description'}</label>
				<input
					id="description"
					onChange={(event) =>
						onChange({...metric, description: event.target.value})
					}
					value={metric.description}
				/>

				<button
					onClick={() =>
						onChange(
							withCriteria(metric, {
								conditions: [
									{
										conditionValue: 'Acme',
										field: 'name',
										fieldDataCategory: 'Text',
										fieldDataType: 'STRING',
										key: 'condition-1',
										operator: 'is',
									},
								],
								matchLogic: 'all',
							})
						)
					}
					type="button"
				>
					{'Add Criterion'}
				</button>
			</>
		);
	};
});

const LifecycleSettingsFormHarness = ({
	onSaveOverviewMetrics,
}: {
	onSaveOverviewMetrics?: React.ComponentProps<
		typeof LifecycleSettingsForm
	>['onSaveOverviewMetrics'];
}) => {
	const form = useLifecycleSettingsForm({
		description: '',
		name: 'Customer Lifecycle',
		stageConfigs: () => [],
	});

	return (
		<LifecycleSettingsForm
			authorName="Anneta Smith"
			form={form}
			onSaveOverviewMetrics={onSaveOverviewMetrics}
			onSubmit={jest.fn()}
			submitLabel="Save"
			title="Edit Lifecycle"
		/>
	);
};

describe('LifecycleSettingsForm', () => {
	beforeEach(() => {
		setBodyWidth(1440);

		(useRequest as jest.Mock).mockReturnValue({data: [], loading: false});
	});

	afterEach(() => resetBodyWidth());

	it('places the form in the BaseEditPage main content region', () => {
		render(
			<WorkspacePage channelId="123" groupId="23">
				<LifecycleSettingsFormHarness />
			</WorkspacePage>
		);

		const main = screen
			.getByDisplayValue('Customer Lifecycle')
			.closest('.base-edit-page-main');

		expect(main).not.toBeNull();
	});

	it('places the lifecycle conditions panel in the sidebar', () => {
		render(
			<WorkspacePage channelId="123" groupId="23">
				<LifecycleSettingsFormHarness />
			</WorkspacePage>
		);

		expect(
			screen
				.getByRole('heading', {name: /lifecycle conditions/i})
				.closest('.base-edit-page-sidebar')
		).not.toBeNull();
	});

	describe('overview metrics', () => {
		const renderForm = (
			props: React.ComponentProps<
				typeof LifecycleSettingsFormHarness
			> = {}
		) =>
			render(
				<WorkspacePage channelId="123" groupId="23">
					<LifecycleSettingsFormHarness {...props} />
				</WorkspacePage>
			);

		const getCard = (number: number) =>
			screen.getByRole('textbox', {
				name: new RegExp(`metric card ${number}`, 'i'),
			});

		const openEditor = () =>
			fireEvent.click(
				screen.getByRole('button', {name: /update metrics/i})
			);

		const openCard = (number: number) =>
			fireEvent.click(
				screen.getByRole('group', {
					name: new RegExp(`^metric card ${number}$`, 'i'),
				})
			);

		const getSave = () => screen.getByRole('button', {name: /^save$/i});

		it('shows the suggested metrics of a new lifecycle in the summary', () => {
			renderForm();

			expect(getCard(1)).toHaveValue('Total Accounts');
			expect(getCard(2)).toHaveValue('New Accounts');
			expect(getCard(3)).toHaveValue('Stalled Accounts');
		});

		it('opens the editor of a new lifecycle as a full page on the first card', () => {
			renderForm();

			openEditor();

			expect(
				screen.getByRole('heading', {
					level: 1,
					name: /configure overview metrics/i,
				})
			).toBeInTheDocument();
			expect(
				screen.getByRole('group', {name: /^metric card 1$/i})
			).toHaveAttribute('aria-current', 'true');
			expect(
				screen.getByText(/suggested metric defined by liferay/i)
			).toBeInTheDocument();
			expect(
				screen.queryByRole('button', {name: /update metrics/i})
			).toBeNull();
			expect(getSave()).toBeEnabled();
		});

		it('hands a new metric back to the summary on Save', () => {
			renderForm();

			openEditor();
			openCard(2);
			openCard(3);

			fireEvent.click(
				screen.getByRole('button', {name: /change metric/i})
			);
			fireEvent.click(
				screen.getByRole('menuitem', {name: /create new metric/i})
			);

			fireEvent.click(getSave());

			expect(
				screen.getByText(/review.3.errors.in.this.configuration/i)
			).toBeInTheDocument();

			fireEvent.change(screen.getByLabelText(/^name$/i), {
				target: {value: 'Inactive Accounts'},
			});
			fireEvent.change(screen.getByLabelText(/^description$/i), {
				target: {value: 'No activity in 30 days.'},
			});
			fireEvent.click(
				screen.getByRole('button', {name: /add criterion/i})
			);

			expect(
				screen.getByRole('group', {name: /^metric card 3$/i})
			).toHaveTextContent(/inactive accounts/i);

			fireEvent.click(getSave());

			expect(getCard(3)).toHaveValue('Inactive Accounts');
		});

		it('leaves without asking when nothing changed', () => {
			renderForm();

			openEditor();

			fireEvent.click(screen.getByRole('button', {name: /^cancel$/i}));

			expect(getCard(1)).toHaveValue('Total Accounts');
		});

		it('asks before discarding changed metrics', async () => {
			renderForm();

			openEditor();

			fireEvent.click(
				screen.getByRole('button', {name: /change metric/i})
			);
			fireEvent.click(
				screen.getByRole('menuitem', {name: /create new metric/i})
			);
			fireEvent.click(screen.getByRole('button', {name: /^back$/i}));

			expect(
				await screen.findByText(
					/unsaved changes to the overview metrics/i
				)
			).toBeInTheDocument();

			const dialog = screen.getByRole('dialog');

			fireEvent.click(
				within(dialog).getByRole('button', {name: /leave page/i})
			);

			await waitFor(() =>
				expect(getCard(1)).toHaveValue('Total Accounts')
			);
		});

		it('keeps the replacement of a deleted metric when the editor is cancelled', async () => {
			renderForm();

			openEditor();

			fireEvent.click(
				screen.getByRole('button', {name: /change metric/i})
			);
			fireEvent.click(
				screen.getByRole('menuitem', {name: /select existing metric/i})
			);
			fireEvent.click(
				screen.getByRole('button', {name: /delete total accounts/i})
			);
			fireEvent.click(screen.getByRole('button', {name: /^back$/i}));

			expect(
				await screen.findByText(
					/unsaved changes to the overview metrics/i
				)
			).toBeInTheDocument();

			fireEvent.click(
				within(screen.getByRole('dialog')).getByRole('button', {
					name: /leave page/i,
				})
			);

			await waitFor(() =>
				expect(getCard(1)).toHaveValue('Replacement Metric')
			);

			expect(getCard(2)).toHaveValue('New Accounts');
		});

		it('hands the slots to onSaveOverviewMetrics and shows what it returns', async () => {
			const onSaveOverviewMetrics = jest.fn(() =>
				Promise.resolve([
					{id: '7', key: 'enterprise-accounts', name: 'Enterprise'},
					{key: 'new-accounts'},
					{key: 'stalled-accounts'},
				] as any)
			);

			renderForm({onSaveOverviewMetrics});

			openEditor();

			fireEvent.click(getSave());

			await waitFor(() => expect(getCard(1)).toBeInTheDocument());

			expect(onSaveOverviewMetrics).toHaveBeenCalledTimes(1);
			expect(onSaveOverviewMetrics).toHaveBeenCalledWith([
				expect.objectContaining({key: 'total-accounts'}),
				expect.objectContaining({key: 'new-accounts'}),
				expect.objectContaining({key: 'stalled-accounts'}),
			]);
		});

		it('keeps the editor open when onSaveOverviewMetrics fails', async () => {
			const onSaveOverviewMetrics = jest.fn(() =>
				Promise.reject(new Error('failed'))
			);

			renderForm({onSaveOverviewMetrics});

			openEditor();

			fireEvent.click(getSave());

			await waitFor(() =>
				expect(onSaveOverviewMetrics).toHaveBeenCalled()
			);

			expect(
				screen.getByRole('heading', {
					level: 1,
					name: /configure overview metrics/i,
				})
			).toBeInTheDocument();
		});
	});
});
