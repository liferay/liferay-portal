import {
	createOverviewMetricDraft,
	getOverviewMetricErrors,
	hasOverviewMetricErrors,
	OverviewMetricSlot,
	replaceDeletedOverviewMetric,
} from 'lifecycle/utils/overviewMetrics';
import {getOverviewMetricErrorMessages} from 'lifecycle/utils/lifecycleValidation';
import {IOverviewMetricDefinition} from 'shared/api/overview-metrics';
import {MetricFormValue} from 'lifecycle/utils/metricForm';
import {OverviewMetricSlots} from 'lifecycle/utils/types';
import {useErrorVisibility} from 'lifecycle/hooks/useErrorVisibility';
import {useState} from 'react';

interface IOverviewMetricsSession {
	complete: OverviewMetricSlots<boolean>;
	initialSlots: OverviewMetricSlots<OverviewMetricSlot>;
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
	complete: [true, true, true],
	initialSlots: slots,
	selectedIndex: card,
	slots,
});

// Blurred fields are tracked for every card at once, so their ids start with
// the index of the card.

const getFieldId = (cardIndex: number, id: string) => `${cardIndex}:${id}`;

export const useOverviewMetricsEditor = (initial?: IOpenOptions) => {
	const errorVisibility = useErrorVisibility();

	const [session, setSession] = useState<IOverviewMetricsSession | null>(
		() => (initial ? createSession(initial) : null)
	);

	const update = (
		change: (session: IOverviewMetricsSession) => IOverviewMetricsSession
	) => setSession((previous) => (previous ? change(previous) : previous));

	const replaceSelected = (metric: OverviewMetricSlot, complete: boolean) => {
		if (session) {
			errorVisibility.unblurFields(getFieldId(session.selectedIndex, ''));
		}

		update((previous) => ({
			...previous,
			complete: setAt(
				previous.complete,
				previous.selectedIndex,
				complete
			),
			slots: setAt(previous.slots, previous.selectedIndex, metric),
		}));
	};

	const hasUnsavedChanges =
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

		if (invalidIndex === -1) {
			return true;
		}

		setSession({...session, selectedIndex: invalidIndex});

		errorVisibility.showErrors();

		return false;
	};

	return {
		alertCount: session ? errorVisibility.alertCount : 0,
		alertMessages:
			session && errorVisibility.alertVisible
				? getOverviewMetricErrorMessages(errors)
				: [],
		blurField: (id: string) =>
			session &&
			errorVisibility.blurField(getFieldId(session.selectedIndex, id)),
		closeEditor: () => {
			setSession(null);

			errorVisibility.reset();
		},
		complete: session?.complete ?? null,
		createMetric: () => replaceSelected(createOverviewMetricDraft(), false),
		dismissAlert: errorVisibility.dismissAlert,
		errorCards: errors.map(
			(metricErrors) =>
				!!session &&
				errorVisibility.saveAttempted &&
				hasOverviewMetricErrors(metricErrors)
		),
		hasUnsavedChanges,
		isEditorOpen: !!session,
		isFieldErrorVisible: (id: string) =>
			!!session &&
			errorVisibility.isFieldErrorVisible(
				getFieldId(session.selectedIndex, id)
			),
		openEditor: (options: IOpenOptions) => {
			setSession(createSession(options));

			errorVisibility.reset();
		},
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
