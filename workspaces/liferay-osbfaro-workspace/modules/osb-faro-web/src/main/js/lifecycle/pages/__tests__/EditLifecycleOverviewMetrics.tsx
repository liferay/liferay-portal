import * as API from 'shared/api';
import EditLifecycleOverviewMetrics from '../EditLifecycleOverviewMetrics';
import React from 'react';
import {act, fireEvent, render, screen, waitFor, within} from 'test/render';
import {addAlert} from 'shared/util/alerts';
import {
	getDefaultOverviewMetrics,
	saveLifecycleOverviewMetrics,
} from 'lifecycle/utils/overviewMetrics';
import {IOverviewMetricDefinition} from 'shared/api/overview-metrics';
import {mockCurrentUser, WorkspacePage} from 'test/mock-page-context';
import {OverviewMetricSource} from 'lifecycle/utils/types';
import {resetBodyWidth, setBodyWidth} from 'test/body-width';
import {useRequest} from 'shared/hooks/useRequest';
import {useUnsavedChangesPrompt} from 'shared/hooks/useUnsavedChangesPrompt';

jest.mock('shared/hooks/useRequest', () => ({
	useRequest: jest.fn(),
}));

jest.mock('shared/hooks/useUnsavedChangesPrompt', () => ({
	useUnsavedChangesPrompt: jest.fn(),
}));

jest.mock('shared/util/alerts', () => ({
	addAlert: jest.fn(),
}));

jest.mock('lifecycle/utils/overviewMetrics', () => ({
	...jest.requireActual('lifecycle/utils/overviewMetrics'),
	saveLifecycleOverviewMetrics: jest.fn(),
}));

const mockFormProps = jest.fn();

jest.mock('lifecycle/components/MetricDefinitionForm', () => {
	const {withCriteria} = jest.requireActual('lifecycle/utils/metricForm');

	return (props: {
		isFieldErrorVisible: (id: string) => boolean;
		metric: {description: string; name: string};
		onChange: (metric: object) => void;
	}) => {
		const {isFieldErrorVisible, metric, onChange} = props;

		mockFormProps(props);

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

				{isFieldErrorVisible('overviewMetricName') && !metric.name && (
					<p>{'The name field is required.'}</p>
				)}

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

jest.mock('lifecycle/components/SelectMetricModal', () => ({
	__esModule: true,
	default: ({
		onClose,
		onMetricDeleted,
	}: {
		onClose: () => void;
		onMetricDeleted: (deletedId: string, replacement: object) => void;
	}) => {
		const {getDefaultOverviewMetrics: getDefaults} = jest.requireActual(
			'lifecycle/utils/overviewMetrics'
		);

		return (
			<div aria-label="Select a Metric" role="dialog">
				<button
					onClick={() =>
						onMetricDeleted('custom-1', getDefaults()[0])
					}
					type="button"
				>
					{'Delete Enterprise Accounts'}
				</button>

				<button onClick={onClose} type="button">
					{'Close'}
				</button>
			</div>
		);
	},
}));

const mockedUseRequest = useRequest as jest.Mock;

const mockedPrompt = useUnsavedChangesPrompt as jest.Mock;

const mockedSave = saveLifecycleOverviewMetrics as jest.Mock;

const navigate = Liferay.Util.navigate as jest.Mock;

const ENTERPRISE_ACCOUNTS: IOverviewMetricDefinition = {
	accountLifecycleMetricSource: OverviewMetricSource.Custom,
	accountLifecycles: [
		{externalReferenceCode: 'erc-9', id: '9', name: 'Growth Hub'},
		{externalReferenceCode: 'erc-4', id: '4', name: 'Partner Hub'},
	],
	description: 'Accounts with annual revenue above 1,000M.',
	id: 'custom-1',
	name: 'Enterprise Accounts',
};

const lifecycle = {
	accountLifecycleStages: [{name: 'Aware'}, {name: 'Qualified'}],
	externalReferenceCode: 'erc-9',
	id: '9',
	name: 'Growth and Retention Hub',
};

const lifecycleURL = '/lifecycle?lifecycleId=erc-9';

const mockLifecycleRequest = (lifecycleRequest: object) =>
	mockedUseRequest.mockImplementation(({dataSourceFn}) =>
		dataSourceFn === API.lifecycle.fetchLifecycle
			? lifecycleRequest
			: {data: [], error: false, loading: false, refetch: jest.fn()}
	);

const mockSharedMetricLifecycle = () =>
	mockLifecycleRequest({
		data: {
			...lifecycle,
			accountLifecycleMetricDefinitions: [
				ENTERPRISE_ACCOUNTS,
				...getDefaultOverviewMetrics().slice(1),
			],
		},
		error: false,
		loading: false,
	});

const renderPage = (params: {[name: string]: string} = {}) =>
	render(
		<WorkspacePage
			channelId="123"
			groupId="23"
			params={{lifecycleId: 'erc-9', view: 'overview-metrics', ...params}}
		>
			<EditLifecycleOverviewMetrics />
		</WorkspacePage>
	);

const getCard = (number: number) =>
	screen.getByRole('group', {
		name: new RegExp(`^metric card ${number}$`, 'i'),
	});

const getSave = () => screen.getByRole('button', {name: /^save$/i});

const getFormProps = () =>
	mockFormProps.mock.calls[mockFormProps.mock.calls.length - 1][0];

const createNewMetric = () => {
	fireEvent.click(screen.getByRole('button', {name: /change metric/i}));
	fireEvent.click(screen.getByRole('menuitem', {name: /create new metric/i}));
};

const openEveryCard = () =>
	[1, 2, 3].forEach((number) => fireEvent.click(getCard(number)));

describe('EditLifecycleOverviewMetrics', () => {
	beforeEach(() => {
		jest.clearAllMocks();

		mockCurrentUser();

		setBodyWidth(1440);

		mockLifecycleRequest({data: lifecycle, error: false, loading: false});

		mockedSave.mockResolvedValue([]);
	});

	afterEach(() => resetBodyWidth());

	it('renders a loading state while the lifecycle is loading', () => {
		mockLifecycleRequest({data: undefined, loading: true});

		const {container} = renderPage();

		expect(container.querySelector('.loading-root')).toBeTruthy();
		expect(
			screen.queryByRole('heading', {name: /edit overview metrics/i})
		).toBeNull();
	});

	it.each([
		['fails', {data: undefined, error: true, loading: false}],
		['is missing', {data: null, error: false, loading: false}],
	])(
		'shows the not found state when the lifecycle %s',
		(_, lifecycleRequest) => {
			mockLifecycleRequest(lifecycleRequest);

			renderPage();

			expect(
				screen.getByText(/dashboard was not found/i)
			).toBeInTheDocument();
			expect(
				screen.queryByRole('heading', {name: /edit overview metrics/i})
			).toBeNull();
		}
	);

	it('opens the editor on the first card with the suggested metrics', () => {
		renderPage();

		expect(
			screen.getByRole('heading', {
				level: 1,
				name: /edit overview metrics/i,
			})
		).toBeInTheDocument();
		expect(getCard(1)).toHaveAttribute('aria-current', 'true');
		expect(getCard(1)).toHaveTextContent(/total accounts/i);
		expect(getCard(2)).toHaveTextContent(/new accounts/i);
		expect(getCard(3)).toHaveTextContent(/stalled accounts/i);
	});

	it('shows a suggested metric read-only, with its name and the change action', () => {
		renderPage();

		expect(screen.getByText(/^info:$/i)).toBeInTheDocument();
		expect(
			screen.getByText(/criteria cannot be changed/i)
		).toBeInTheDocument();
		expect(screen.getByText(/^suggested$/i)).toBeInTheDocument();
		expect(screen.getByText(/^name$/i)).toBeInTheDocument();
		expect(
			screen.getByRole('heading', {level: 2, name: /total accounts/i})
		).toBeInTheDocument();
		expect(
			screen.getByRole('button', {name: /change metric/i})
		).toBeInTheDocument();
		expect(screen.getByLabelText(/^description$/i)).toHaveAttribute(
			'readonly'
		);
		expect(screen.queryByText(/dashboard.preview/i)).toBeNull();
		expect(screen.queryByText(/^metric.cards$/i)).toBeNull();
	});

	it.each([
		['2', 2],
		['3', 3],
		['0', 1],
		['4', 1],
		['two', 1],
	])('opens the card from ?card=%s on card %d', (card, number) => {
		renderPage({card});

		expect(getCard(number)).toHaveAttribute('aria-current', 'true');

		[1, 2, 3]
			.filter((other) => other !== number)
			.forEach((other) =>
				expect(getCard(other)).not.toHaveAttribute('aria-current')
			);
	});

	it('saves the slots on the first Save without opening the other cards', async () => {
		renderPage();

		expect(getSave()).toBeEnabled();

		fireEvent.click(getSave());

		expect(mockedSave).toHaveBeenCalledWith({
			groupId: '23',
			lifecycleId: '9',
			slots: [
				expect.objectContaining({key: 'total-accounts'}),
				expect.objectContaining({key: 'new-accounts'}),
				expect.objectContaining({key: 'stalled-accounts'}),
			],
		});

		await waitFor(() =>
			expect(navigate).toHaveBeenCalledWith(lifecycleURL)
		);
	});

	it('saves a new metric and turns the navigation warning off while leaving', async () => {
		renderPage({card: '3'});

		openEveryCard();

		createNewMetric();

		expect(mockedPrompt).toHaveBeenLastCalledWith(true, expect.any(String));

		fireEvent.change(screen.getByLabelText(/^name$/i), {
			target: {value: 'Inactive Accounts'},
		});
		fireEvent.change(screen.getByLabelText(/^description$/i), {
			target: {value: 'No activity in 30 days.'},
		});
		fireEvent.click(screen.getByRole('button', {name: /add criterion/i}));

		fireEvent.click(getSave());

		expect(mockedSave).toHaveBeenCalledWith(
			expect.objectContaining({
				lifecycleId: '9',
				slots: [
					expect.objectContaining({key: 'total-accounts'}),
					expect.objectContaining({key: 'new-accounts'}),
					expect.objectContaining({name: 'Inactive Accounts'}),
				],
			})
		);

		await waitFor(() =>
			expect(navigate).toHaveBeenCalledWith(lifecycleURL)
		);

		expect(mockedPrompt).toHaveBeenLastCalledWith(
			false,
			expect.any(String)
		);
	});

	it('keeps the name input focused while a new metric is typed', () => {
		renderPage();

		createNewMetric();

		const nameInput = screen.getByLabelText(/^name$/i);

		nameInput.focus();

		fireEvent.change(nameInput, {target: {value: 'I'}});
		fireEvent.change(nameInput, {target: {value: 'In'}});

		expect(screen.getByLabelText(/^name$/i)).toBe(nameInput);
		expect(nameInput).toHaveFocus();
		expect(nameInput).toHaveValue('In');
	});

	describe('validation', () => {
		const queryErrorAlert = () =>
			screen
				.queryByText(/review.+in.this.configuration/i)
				?.closest<HTMLElement>('.alert') ?? null;

		it('lists the errors of an incomplete metric on Save and keeps them live', () => {
			renderPage();

			openEveryCard();
			fireEvent.click(getCard(1));

			createNewMetric();

			expect(getCard(1)).toHaveTextContent(/new.metric/i);
			expect(queryErrorAlert()).toBeNull();

			fireEvent.click(getSave());

			const errorAlert = queryErrorAlert()!;

			expect(mockedSave).not.toHaveBeenCalled();
			expect(errorAlert).toHaveTextContent(/review.3.errors/i);
			expect(within(errorAlert).getAllByRole('listitem')).toHaveLength(3);
			expect(errorAlert).toHaveTextContent(
				/metric.name.field.is.required/i
			);
			expect(errorAlert).toHaveTextContent(
				/metric.description.field.is.required/i
			);
			expect(errorAlert).toHaveTextContent(
				/at.least.one.criterion.is.required/i
			);
			expect(
				screen.getByText(/^the.name.field.is.required/i)
			).toBeInTheDocument();
			expect(getCard(1)).toHaveTextContent(/error/i);
			expect(getCard(1)).not.toHaveTextContent(/new.metric/i);

			fireEvent.change(screen.getByLabelText(/^name$/i), {
				target: {value: 'Inactive Accounts'},
			});

			expect(
				within(queryErrorAlert()!).getAllByRole('listitem')
			).toHaveLength(2);
			expect(queryErrorAlert()).not.toHaveTextContent(
				/metric.name.field/i
			);

			fireEvent.change(screen.getByLabelText(/^description$/i), {
				target: {value: 'No activity in 30 days.'},
			});
			fireEvent.click(
				screen.getByRole('button', {name: /add criterion/i})
			);

			expect(queryErrorAlert()).toBeNull();
			expect(getCard(1)).toHaveTextContent(/inactive.accounts/i);
			expect(getCard(1)).not.toHaveTextContent(/error/i);

			fireEvent.click(getSave());

			expect(mockedSave).toHaveBeenCalled();
		});

		it('selects the first card with errors', () => {
			renderPage({card: '3'});

			createNewMetric();

			fireEvent.click(getCard(1));

			fireEvent.click(getSave());

			expect(getCard(3)).toHaveAttribute('aria-current', 'true');
			expect(getCard(3)).toHaveTextContent(/error/i);
			expect(getCard(1)).not.toHaveTextContent(/error/i);
			expect(mockedSave).not.toHaveBeenCalled();
		});

		it('shows an incomplete card with the warning sticker and its name before Save', () => {
			renderPage();

			createNewMetric();

			expect(getCard(1)).toHaveTextContent(/new.metric/i);
			expect(getCard(1)).not.toHaveTextContent(/error/i);
			expect(
				getCard(1).querySelector('.lexicon-icon-exclamation-circle')
			).toBeTruthy();
		});

		it('shows the error of a blurred field before Save', () => {
			renderPage();

			createNewMetric();

			act(() => getFormProps().onFieldBlur('overviewMetricName'));

			expect(
				screen.getByText(/^the.name.field.is.required/i)
			).toBeInTheDocument();
			expect(queryErrorAlert()).toBeNull();
		});
	});

	it('stays on the page with the save error when saving fails', async () => {
		mockedSave.mockRejectedValue(new Error('failed'));

		renderPage();

		openEveryCard();

		fireEvent.click(getSave());

		await waitFor(() =>
			expect(addAlert).toHaveBeenCalledWith(
				expect.objectContaining({
					message: expect.stringMatching(/try again\./i),
				})
			)
		);

		expect(getSave()).toBeEnabled();
		expect(navigate).not.toHaveBeenCalled();
	});

	it('passes the lifecycle ERC and the lifecycles of a shared custom metric to the form', () => {
		mockSharedMetricLifecycle();

		renderPage();

		expect(getFormProps()).toEqual(
			expect.objectContaining({
				lifecycleExternalReferenceCode: 'erc-9',
				metric: expect.objectContaining({
					accountLifecycles: ENTERPRISE_ACCOUNTS.accountLifecycles,
				}),
			})
		);
	});

	it('closes the Select a Metric modal after a metric is deleted', async () => {
		mockSharedMetricLifecycle();

		renderPage();

		fireEvent.click(screen.getByRole('button', {name: /change metric/i}));
		fireEvent.click(
			screen.getByRole('menuitem', {name: /select existing metric/i})
		);

		fireEvent.click(
			within(screen.getByRole('dialog')).getByRole('button', {
				name: /delete enterprise accounts/i,
			})
		);

		await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull());

		expect(getCard(1)).toHaveTextContent(/total.accounts/i);
	});

	it.each([/^cancel$/i, /^back$/i])(
		'leaves directly from %s when nothing changed',
		(name) => {
			renderPage();

			expect(mockedPrompt).toHaveBeenLastCalledWith(
				false,
				expect.any(String)
			);

			fireEvent.click(screen.getByRole('button', {name}));

			expect(screen.queryByRole('dialog')).toBeNull();
			expect(navigate).toHaveBeenCalledWith(lifecycleURL);
			expect(mockedSave).not.toHaveBeenCalled();
		}
	);

	it.each(['Growth and Retention Hub', 'Overview Metrics'])(
		'leaves from the %s breadcrumb when nothing changed',
		(name) => {
			renderPage();

			fireEvent.click(screen.getByRole('button', {name}));

			expect(navigate).toHaveBeenCalledWith(lifecycleURL);
		}
	);

	it('asks before discarding changes from the breadcrumb', async () => {
		renderPage();

		createNewMetric();

		fireEvent.click(
			screen.getByRole('button', {name: 'Growth and Retention Hub'})
		);

		expect(
			await screen.findByText(
				/unsaved.changes.to.the.overview.metrics.that.will.be.discarded/i
			)
		).toBeInTheDocument();
		expect(navigate).not.toHaveBeenCalled();
	});

	it('asks before discarding changes and stays when the user chooses to', async () => {
		renderPage();

		createNewMetric();

		fireEvent.click(screen.getByRole('button', {name: /^cancel$/i}));

		expect(
			await screen.findByText(
				/unsaved.changes.to.the.overview.metrics.that.will.be.discarded/i
			)
		).toBeInTheDocument();

		fireEvent.click(
			within(screen.getByRole('dialog')).getByRole('button', {
				name: /stay on page/i,
			})
		);

		expect(navigate).not.toHaveBeenCalled();
		expect(mockedPrompt).toHaveBeenLastCalledWith(true, expect.any(String));
	});

	it('discards the changes and leaves without the navigation warning', async () => {
		renderPage();

		createNewMetric();

		expect(mockedPrompt).toHaveBeenLastCalledWith(true, expect.any(String));

		fireEvent.click(screen.getByRole('button', {name: /^cancel$/i}));

		expect(
			await screen.findByText(
				/unsaved.changes.to.the.overview.metrics.that.will.be.discarded/i
			)
		).toBeInTheDocument();

		fireEvent.click(
			within(screen.getByRole('dialog')).getByRole('button', {
				name: /leave page/i,
			})
		);

		await waitFor(() =>
			expect(navigate).toHaveBeenCalledWith(lifecycleURL)
		);

		expect(mockedPrompt).toHaveBeenLastCalledWith(
			false,
			expect.any(String)
		);
		expect(mockedSave).not.toHaveBeenCalled();
	});
});
