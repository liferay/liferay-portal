import {
	createOverviewMetricDraft,
	getOverviewMetricErrors,
	hasOverviewMetricErrors,
	IOverviewMetricErrors,
	OverviewMetricSlot,
	replaceDeletedOverviewMetric,
} from 'lifecycle/utils/overviewMetrics';
import {IOverviewMetricDefinition} from 'shared/api/overview-metrics';
import {MetricFormValue} from 'lifecycle/utils/metricForm';
import {OverviewMetricSlots} from 'lifecycle/utils/types';
import {useState} from 'react';

interface IOverviewMetricsSession {
	alertCount: number;
	alertVisible: boolean;
	blurredFields: OverviewMetricSlots<string[]>;
	complete: OverviewMetricSlots<boolean>;
	initialSlots: OverviewMetricSlots<OverviewMetricSlot>;
	saveAttempted: boolean;
	selectedIndex: number;
	slots: OverviewMetricSlots<OverviewMetricSlot>;
}

interface IOpenOptions {
	card?: number;
	slots: OverviewMetricSlots<OverviewMetricSlot>;
}

const setAt = <T>(values: OverviewMetricSlots<T>, index: number, value: T) =>
	values.map((current, currentIndex) =>
		currentIndex === index ? value : current
	) as OverviewMetricSlots<T>;

const createSession = ({
	card = 0,
	slots,
}: IOpenOptions): IOverviewMetricsSession => ({
	alertCount: 0,
	alertVisible: false,
	blurredFields: [[], [], []],
	complete: [true, true, true],
	initialSlots: slots,
	saveAttempted: false,
	selectedIndex: card,
	slots,
});

const getErrorMessages = (errors: IOverviewMetricErrors[]) =>
	[
		errors.some(({name}) => name) &&
			Liferay.Language.get(
				'the-metric-name-field-is-required-and-must-be-filled-out'
			),
		errors.some(({description}) => description) &&
			Liferay.Language.get(
				'the-metric-description-field-is-required-and-must-be-filled-out'
			),
		errors.some(({criteria}) => criteria) &&
			Liferay.Language.get('at-least-one-criterion-is-required'),
	].filter(Boolean) as string[];

export const useOverviewMetricsEditor = (initial?: IOpenOptions) => {
	const [session, setSession] = useState<IOverviewMetricsSession | null>(
		() => (initial ? createSession(initial) : null)
	);

	const update = (
		change: (session: IOverviewMetricsSession) => IOverviewMetricsSession
	) => setSession((previous) => (previous ? change(previous) : previous));

	const replaceSelected = (metric: OverviewMetricSlot, complete: boolean) =>
		update((previous) => ({
			...previous,
			blurredFields: setAt(
				previous.blurredFields,
				previous.selectedIndex,
				[]
			),
			complete: setAt(
				previous.complete,
				previous.selectedIndex,
				complete
			),
			slots: setAt(previous.slots, previous.selectedIndex, metric),
		}));

	const changed =
		!!session &&
		session.slots.some(
			(metric, index) => metric !== session.initialSlots[index]
		);

	const errors = session ? session.slots.map(getOverviewMetricErrors) : [];

	const validate = () => {
		if (!session) {
			return false;
		}

		const invalidIndex = errors.findIndex(
			(metricErrors, index) =>
				hasOverviewMetricErrors(metricErrors) ||
				!session.complete[index]
		);

		if (invalidIndex !== -1) {
			setSession({
				...session,
				alertCount: session.alertCount + 1,
				alertVisible: true,
				saveAttempted: true,
				selectedIndex: invalidIndex,
			});

			return false;
		}

		return true;
	};

	return {
		alertCount: session?.alertCount ?? 0,
		alertMessages: session?.alertVisible ? getErrorMessages(errors) : [],
		blurField: (id: string) =>
			update((previous) => {
				const fields = previous.blurredFields[previous.selectedIndex];

				return fields.includes(id)
					? previous
					: {
							...previous,
							blurredFields: setAt(
								previous.blurredFields,
								previous.selectedIndex,
								[...fields, id]
							),
						};
			}),
		changed,
		close: () => setSession(null),
		complete: session?.complete ?? null,
		createMetric: () => replaceSelected(createOverviewMetricDraft(), false),
		dismissAlert: () =>
			update((previous) => ({...previous, alertVisible: false})),
		errorCards: errors.map(
			(metricErrors) =>
				!!session?.saveAttempted &&
				hasOverviewMetricErrors(metricErrors)
		),
		isFieldErrorVisible: (id: string) =>
			!!session &&
			(session.saveAttempted ||
				session.blurredFields[session.selectedIndex].includes(id)),
		isOpen: !!session,
		open: (options: IOpenOptions) => setSession(createSession(options)),
		replaceDeletedMetric: (
			deletedId: string,
			replacement: IOverviewMetricDefinition
		) =>
			update((previous) => ({
				...previous,
				complete: previous.slots.map((metric, index) =>
					metric.id === deletedId ? true : previous.complete[index]
				) as OverviewMetricSlots<boolean>,
				slots: replaceDeletedOverviewMetric(
					previous.slots,
					deletedId,
					replacement
				),
			})),
		select: (index: number) =>
			update((previous) => ({
				...previous,
				selectedIndex: index,
			})),
		selectedIndex: session?.selectedIndex ?? 0,
		selectedMetric: session ? session.slots[session.selectedIndex] : null,
		selectMetric: (metric: IOverviewMetricDefinition) =>
			replaceSelected(metric, true),
		setComplete: (complete: boolean) =>
			update((previous) =>
				previous.complete[previous.selectedIndex] === complete
					? previous
					: {
							...previous,
							complete: setAt(
								previous.complete,
								previous.selectedIndex,
								complete
							),
						}
			),
		slots: session?.slots ?? null,
		updateDraft: (draft: MetricFormValue) =>
			update((previous) => ({
				...previous,
				slots: setAt(previous.slots, previous.selectedIndex, draft),
			})),
		validate,
	};
};

export type OverviewMetricsEditor = ReturnType<typeof useOverviewMetricsEditor>;
