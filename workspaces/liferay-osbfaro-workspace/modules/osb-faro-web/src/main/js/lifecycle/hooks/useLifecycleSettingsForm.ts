import * as API from 'shared/api';
import {Alert} from 'shared/types';
import {addAlert} from 'shared/util/alerts';
import {getLifecycleSaveErrorMessage} from 'lifecycle/utils/lifecycleErrors';
import {
	createStageConfig,
	IStageConfig,
} from 'lifecycle/utils/stageConfiguration';
import {
	getDuplicateStageKeys,
	getLifecycleErrorMessages,
	getStageErrorMessages,
	hasLifecycleName,
	hasStageChipError,
	isAtStageLimit,
} from 'lifecycle/utils/lifecycleValidation';
import {ILifecycleDetail} from 'shared/api/lifecycle';
import {
	getDefaultOverviewMetrics,
	OverviewMetricSlot,
} from 'lifecycle/utils/overviewMetrics';
import {OverviewMetricSlots} from 'lifecycle/utils/types';
import {moveItem} from 'shared/util/array';
import {useAccountCatalogFields} from 'lifecycle/hooks/useAccountCatalogFields';
import {useEffect, useMemo, useRef, useState} from 'react';
import {usePageConfig} from 'shared/context/pageConfig';
import {setUriQueryValues} from 'shared/util/url';

const LIFECYCLE_NAME_LOOKUP_PAGE_SIZE = 100;

const NAME_IS_ALREADY_USED = 'name-is-already-used';

interface IRedirect {
	replace?: boolean;
	url: string;
}

interface ISubmitOptions {
	errorMessage: string;
	redirect?: (lifecycle: ILifecycleDetail) => IRedirect;
	run: () => Promise<ILifecycleDetail>;
	successMessage: (lifecycle: ILifecycleDetail) => string;
}

const serializeLifecycle = (
	name: string,
	description: string,
	stageConfigs: IStageConfig[],
	overviewMetrics?: OverviewMetricSlots<OverviewMetricSlot>
) =>
	JSON.stringify({
		description,
		name,
		overviewMetrics,
		stages: stageConfigs.map((stage) => ({
			conditions: stage.conditions.map(
				({conditionValue, field, operator}) => ({
					conditionValue,
					field,
					operator,
				})
			),
			description: stage.description,
			id: stage.id,
			matchLogic: stage.matchLogic,
			maxTimeDays: stage.maxTimeDays,
			maxTimeEnabled: stage.maxTimeEnabled,
			name: stage.name,
		})),
	});

export const useLifecycleSettingsForm = ({
	description: initialDescription,
	name: initialName,
	overviewMetrics: initialOverviewMetrics,
	stageConfigs: initialStageConfigs,
}: {
	description: string;
	name: string;
	overviewMetrics?: OverviewMetricSlots<OverviewMetricSlot>;
	stageConfigs: () => IStageConfig[];
}) => {
	const {
		channelId,
		groupId,
		lifecycleURL,
		lifecyclesURL,
		params: {backLifecycleId, lifecycleId, sourceLifecycleId},
	} = usePageConfig();

	const [stageConfigs, setStageConfigs] =
		useState<IStageConfig[]>(initialStageConfigs);

	const [lifecycleName, setLifecycleName] = useState(initialName);

	const [overviewMetrics, setOverviewMetrics] = useState<
		OverviewMetricSlots<OverviewMetricSlot>
	>(() => initialOverviewMetrics ?? getDefaultOverviewMetrics());

	const trackedOverviewMetrics = lifecycleId ? undefined : overviewMetrics;

	const [lifecycleDescription, setLifecycleDescription] =
		useState(initialDescription);

	const [selectedKey, setSelectedKey] = useState<string | null>(null);

	const [blurredFields, setBlurredFields] = useState<string[]>([]);

	const [submitAttempted, setSubmitAttempted] = useState(false);

	const [alertCount, setAlertCount] = useState(0);

	const [alertVisible, setAlertVisible] = useState(false);

	const [saving, setSaving] = useState(false);

	const [nameTaken, setNameTaken] = useState(false);

	const [redirect, setRedirect] = useState<IRedirect | null>(null);

	const submitted = !!redirect;

	const initialSnapshotRef = useRef<string | null>(null);

	if (initialSnapshotRef.current === null) {
		initialSnapshotRef.current = serializeLifecycle(
			lifecycleName,
			lifecycleDescription,
			stageConfigs,
			trackedOverviewMetrics
		);
	}

	const {catalogError, catalogFields, catalogLoading, refetchCatalog} =
		useAccountCatalogFields();

	const dashboardLifecycleId =
		lifecycleId ?? sourceLifecycleId ?? backLifecycleId;

	const backURL = setUriQueryValues(
		{lifecycleId: dashboardLifecycleId},
		dashboardLifecycleId ? lifecycleURL : lifecyclesURL
	);

	useEffect(() => {
		if (redirect?.replace) {
			window.location.replace(redirect.url);
		}
		else if (redirect) {
			Liferay.Util.navigate(redirect.url);
		}
	}, [redirect]);

	const changeLifecycleName = (name: string) => {
		setLifecycleName(name);

		setNameTaken(false);
	};

	const updateStage = (key: string, value: IStageConfig) =>
		setStageConfigs((previous) =>
			previous.map((config) => (config.key === key ? value : config))
		);

	const addStage = () => {
		if (isAtStageLimit(stageConfigs)) {
			return;
		}

		const stage = createStageConfig();

		setStageConfigs((previous) => [...previous, stage]);

		setSelectedKey(stage.key);
	};

	const removeStage = (key: string) => {
		const index = stageConfigs.findIndex((stage) => stage.key === key);

		if (index === -1) {
			return;
		}

		const remaining = stageConfigs.filter((stage) => stage.key !== key);

		setStageConfigs(remaining);

		if (selectedKey === key) {
			setSelectedKey(
				(remaining[index] ?? remaining[index - 1])?.key ?? null
			);
		}
	};

	const moveStage = ({from, to}: {from: number; to: number}) =>
		setStageConfigs((previous) => moveItem(previous, from, to));

	const selectedStage =
		stageConfigs.find((stage) => stage.key === selectedKey) ?? null;

	const duplicateStageKeys = getDuplicateStageKeys(stageConfigs);

	const lifecycleErrorMessages = getLifecycleErrorMessages({
		description: lifecycleDescription,
		duplicateStageKeys,
		name: lifecycleName,
		stageConfigs,
	});

	const selectedStageErrorMessages = selectedStage
		? getStageErrorMessages(
				selectedStage,
				duplicateStageKeys.includes(selectedStage.key)
			)
		: [];

	let alertMessages: string[] = [];

	if (alertVisible) {
		alertMessages = selectedStageErrorMessages.length
			? selectedStageErrorMessages
			: [
					...lifecycleErrorMessages,
					...(nameTaken
						? [
								Liferay.Language.get(
									'this-lifecycle-name-is-currently-in-use.-please-try-a-different-one'
								),
							]
						: []),
				];
	}

	const snapshot = useMemo(
		() =>
			serializeLifecycle(
				lifecycleName,
				lifecycleDescription,
				stageConfigs,
				trackedOverviewMetrics
			),
		[
			lifecycleDescription,
			lifecycleName,
			stageConfigs,
			trackedOverviewMetrics,
		]
	);

	const changed = snapshot !== initialSnapshotRef.current;

	const blurField = (id: string) =>
		setBlurredFields((previous) =>
			previous.includes(id) ? previous : [...previous, id]
		);

	const isFieldErrorVisible = (id: string) =>
		submitAttempted || blurredFields.includes(id);

	const showNameTaken = () => {
		setNameTaken(true);

		setAlertVisible(true);

		setAlertCount((count) => count + 1);

		setSelectedKey(null);
	};

	const isNameTaken = () =>
		API.lifecycle
			.fetchLifecyclesPage({
				channelId,
				groupId: groupId!,
				page: 1,
				pageSize: LIFECYCLE_NAME_LOOKUP_PAGE_SIZE,
				search: lifecycleName,
			})
			.then(({items}) =>
				hasLifecycleName(items, lifecycleName, lifecycleId)
			);

	const submit = ({
		errorMessage,
		redirect: getRedirect = () => ({url: backURL}),
		run,
		successMessage,
	}: ISubmitOptions) => {
		if (saving) {
			return Promise.resolve();
		}

		setSubmitAttempted(true);

		if (lifecycleErrorMessages.length) {
			setAlertVisible(true);

			setAlertCount((count) => count + 1);

			return Promise.resolve();
		}

		setAlertVisible(false);

		setSaving(true);

		return isNameTaken()
			.then((taken) => {
				if (taken) {
					showNameTaken();

					return;
				}

				return run().then((lifecycle) => {
					addAlert({
						alertType: Alert.Types.Success,
						message: successMessage(lifecycle),
					});

					setRedirect(getRedirect(lifecycle));
				});
			})
			.catch((error) => {
				if (error?.message === NAME_IS_ALREADY_USED) {
					showNameTaken();

					return;
				}

				addAlert({
					alertType: Alert.Types.Error,
					message: getLifecycleSaveErrorMessage(error, errorMessage),
				});
			})
			.finally(() => setSaving(false));
	};

	return {
		addStage,
		alertCount,
		alertMessages,
		backURL,
		blurField,
		catalogError,
		catalogFields,
		catalogLoading,
		changed: changed && !submitted,
		dismissAlert: () => setAlertVisible(false),
		duplicateStageKeys,
		isFieldErrorVisible,
		lifecycleDescription,
		lifecycleName,
		moveStage,
		nameTaken,
		overviewMetrics,
		refetchCatalog,
		removeStage,
		saving,
		selectedStage,
		setLifecycleDescription,
		setLifecycleName: changeLifecycleName,
		setOverviewMetrics,
		setSelectedKey,
		stageConfigs,
		stageErrorKeys: stageConfigs
			.filter(
				(stage) =>
					isFieldErrorVisible(`stageName-${stage.key}`) &&
					(hasStageChipError(stage) ||
						duplicateStageKeys.includes(stage.key))
			)
			.map((stage) => stage.key),
		submit,
		summaryError: !lifecycleName.trim() || !lifecycleDescription.trim(),
		updateStage,
	};
};
