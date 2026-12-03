import {IOverviewMetricDefinition} from 'shared/api/overview-metrics';
import OverviewSection from '../OverviewSection';
import React from 'react';
import {fireEvent, render, screen, within} from 'test/render';
import {
	IOverviewMetricValue,
	OverviewMetricSlots,
	OverviewMetricSource,
} from '../../utils/types';
import {TREND_PLACEHOLDER} from 'shared/util/constants';
import {TrendClassification} from 'segment/types';

const TOTAL_ACCOUNTS: IOverviewMetricDefinition = {
	description: 'All accounts in this lifecycle in the last 90 days.',
	id: 'total-accounts',
	key: 'total-accounts',
	lifecycles: [],
	name: 'Total Accounts',
	source: OverviewMetricSource.Suggested,
};

const AT_RISK_ACCOUNTS: IOverviewMetricDefinition = {
	description: 'Accounts with signs of churn risk.',
	id: 'at-risk-accounts',
	lifecycles: [],
	name: 'At Risk Accounts',
	source: OverviewMetricSource.Custom,
};

const UNAVAILABLE_ACCOUNTS: IOverviewMetricDefinition = {
	description: 'A metric whose value fails to load.',
	id: 'unavailable-accounts',
	lifecycles: [],
	name: 'Unavailable Accounts',
	source: OverviewMetricSource.Custom,
};

const METRICS: OverviewMetricSlots = [
	TOTAL_ACCOUNTS,
	AT_RISK_ACCOUNTS,
	UNAVAILABLE_ACCOUNTS,
];

const VALUES: OverviewMetricSlots<IOverviewMetricValue> = [
	{
		error: false,
		metricId: 'total-accounts',
		trend: {
			percentage: 8.4,
			trendClassification: TrendClassification.Positive,
		},
		value: 512,
	},
	{error: false, metricId: 'at-risk-accounts', trend: null, value: 0},
	{error: true, metricId: 'unavailable-accounts', trend: null, value: 0},
];

const getCard = (title: RegExp) =>
	screen.getByText(title).closest('.card') as HTMLElement;

describe('OverviewSection', () => {
	it('should render nothing when the lifecycle has no metrics', () => {
		const {container} = render(<OverviewSection />);

		expect(container).toBeEmptyDOMElement();
	});

	it('should render the three metric cards in slot order', () => {
		render(<OverviewSection metrics={METRICS} values={VALUES} />);

		expect(screen.getByText(/^overview$/i)).toBeInTheDocument();

		const titles = Array.from(
			document.querySelectorAll('.card-title .text-uppercase')
		).map((title) => title.textContent);

		expect(titles).toEqual([
			expect.stringMatching(/total.accounts/i),
			expect.stringMatching(/at.risk.accounts/i),
			expect.stringMatching(/unavailable.accounts/i),
		]);
	});

	it('should show the value and the 3 month trend of a suggested metric', () => {
		render(<OverviewSection metrics={METRICS} values={VALUES} />);

		const card = getCard(/total.accounts/i);

		expect(within(card).getByText('512')).toBeInTheDocument();
		expect(within(card).getByText('8.4%')).toBeInTheDocument();
		expect(within(card).getByTestId('metric-card-trend')).toHaveTextContent(
			/vs.+last.3.months/i
		);
	});

	it('should show only the value of a custom metric, even when it is 0', () => {
		render(<OverviewSection metrics={METRICS} values={VALUES} />);

		const card = getCard(/at.risk.accounts/i);

		expect(within(card).getByText('0')).toBeInTheDocument();
		expect(within(card).getByTestId('metric-card-trend').textContent).toBe(
			TREND_PLACEHOLDER
		);
	});

	it('should show an error in a failing card and keep the others working', () => {
		render(<OverviewSection metrics={METRICS} values={VALUES} />);

		expect(
			within(getCard(/unavailable.accounts/i)).getByText(
				/there.was.an.error/i
			)
		).toBeInTheDocument();
		expect(
			within(getCard(/total.accounts/i)).queryByText(
				/there.was.an.error/i
			)
		).toBeNull();
		expect(
			within(getCard(/at.risk.accounts/i)).queryByText(
				/there.was.an.error/i
			)
		).toBeNull();
	});

	it('should show an error in every card instead of 0 when the request fails', () => {
		render(<OverviewSection error metrics={METRICS} values={null} />);

		expect(screen.getAllByText(/there.was.an.error/i)).toHaveLength(3);
		expect(screen.queryByText('0')).toBeNull();
	});

	it('should show an error in a card without a value', () => {
		render(
			<OverviewSection
				metrics={METRICS}
				values={[VALUES[0], VALUES[1], VALUES[1]]}
			/>
		);

		expect(
			within(getCard(/unavailable.accounts/i)).getByText(
				/there.was.an.error/i
			)
		).toBeInTheDocument();
	});

	it('should render a loading spinner in each card when loading is true', () => {
		const {container} = render(
			<OverviewSection loading metrics={METRICS} />
		);

		expect(container.querySelectorAll('.loading-root')).toHaveLength(3);
		expect(screen.queryByText(/there.was.an.error/i)).toBeNull();
	});

	it('should call onEditMetric with the card number from the Edit Metric action', async () => {
		const onEditMetric = jest.fn();

		render(
			<OverviewSection
				metrics={METRICS}
				onEditMetric={onEditMetric}
				values={VALUES}
			/>
		);

		fireEvent.click(
			within(getCard(/at.risk.accounts/i)).getByRole('button', {
				name: /actions.for.at.risk.accounts/i,
			})
		);

		fireEvent.click(
			await screen.findByRole('menuitem', {name: /edit.metric/i})
		);

		expect(onEditMetric).toHaveBeenCalledWith(2);
	});

	it('should not offer the Edit Metric action without onEditMetric', () => {
		render(<OverviewSection metrics={METRICS} values={VALUES} />);

		expect(screen.queryByRole('button', {name: /actions.for/i})).toBeNull();
	});
});
