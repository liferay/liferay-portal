/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayForm from '@clayui/form';
import {
	API,
	Card,
	CodeEditor,
	Input,
	SidebarCategory,
	Toggle,
} from '@liferay/object-js-components-web';
import React, {useCallback, useEffect, useState} from 'react';

import {AI_HUB_AGENT_OBJECT_ACTION_EXECUTOR_KEY} from '../../../../utils/constants';
import {ActionError} from '../../ObjectActionContainer';
import PredefinedValuesTable from '../../PredefinedValuesTable';
import {
	ObjectOptionsListItem,
	fetchObjectDefinitionFields,
} from '../../fetchUtil';
import {WarningStates} from '../ActionBuilder';
import {AIHubAgentCard} from './AIHubAgentCard';
import {ThenContainer} from './ThenContainer';
import {getAIHubAgentPredefinedValues} from './getAIHubAgentPredefinedValues';
interface ActionContainerProps {
	aiHubAgentDefinitions: AIHubAgentDefinition[];
	companyAdmin: boolean;
	currentObjectDefinitionFields: ObjectField[];
	disableGroovyAction: boolean;
	errors: ActionError;
	hasUserNotificationHandler: boolean;
	newObjectActionExecutors: ObjectActionTriggerExecutorItem[];
	objectActionCodeEditorElements: SidebarCategory[];
	objectActionExecutors: ObjectActionTriggerExecutorItem[];
	objectDefinitionExternalReferenceCode: string;
	objectDefinitionId: number;
	objectDefinitionsRelationshipsURL: string;
	objectFieldsMap: Map<string, ObjectField>;
	setCurrentObjectDefinitionFields: (values: ObjectField[]) => void;
	setValues: (values: Partial<ObjectAction>) => void;
	setWarningAlerts: (value: React.SetStateAction<WarningStates>) => void;
	systemObject: boolean;
	validateExpressionURL: string;
	values: Partial<ObjectAction>;
}

export function ActionContainer({
	aiHubAgentDefinitions,
	companyAdmin,
	currentObjectDefinitionFields,
	disableGroovyAction,
	errors,
	hasUserNotificationHandler,
	newObjectActionExecutors,
	objectActionCodeEditorElements,
	objectActionExecutors,
	objectDefinitionExternalReferenceCode,
	objectDefinitionId,
	objectDefinitionsRelationshipsURL,
	objectFieldsMap,
	setCurrentObjectDefinitionFields,
	setValues,
	setWarningAlerts,
	systemObject,
	validateExpressionURL,
	values,
}: ActionContainerProps) {
	const [addObjectEntryDefinitions, setAddObjectEntryDefinitions] = useState<
		AddObjectEntryDefinitions[]
	>([]);

	const [creationLanguageId, setCreationLanguageId] =
		useState<Liferay.Language.Locale>();

	const aiHubAgentDefinition = aiHubAgentDefinitions.find(
		({externalReferenceCode}) =>
			externalReferenceCode ===
			values.parameters?.agentDefinitionExternalReferenceCode
	);

	const isValidField = (
		{businessType, name, objectFieldSettings, system}: ObjectField,
		isObjectActionSystem?: boolean
	) => {
		const userRelationship = !!objectFieldSettings?.find(
			({name, value}) =>
				name === 'objectDefinition1ShortName' && value === 'User'
		);

		if (businessType === 'Relationship' && userRelationship) {
			return true;
		}

		return isObjectActionSystem
			? businessType !== 'Aggregation' &&
					businessType !== 'AutoIncrement' &&
					businessType !== 'Formula' &&
					businessType !== 'Relationship' &&
					name !== 'creator' &&
					name !== 'createDate' &&
					name !== 'id' &&
					name !== 'modifiedDate' &&
					name !== 'status'
			: businessType !== 'Aggregation' &&
					businessType !== 'AutoIncrement' &&
					businessType !== 'Formula' &&
					businessType !== 'Relationship' &&
					!system;
	};

	const updateObjectDefinitionParameters = useCallback(
		async (value: ObjectOptionsListItem) => {
			const {
				isSystemObjectDefinition,
				objectDefinitionExternalReferenceCode,
				objectDefinitionId,
			} = value;

			const definitionId = Number(objectDefinitionId);

			const isSystem = isSystemObjectDefinition === true;

			const object = addObjectEntryDefinitions.find(
				(definition) =>
					definition.externalReferenceCode ===
					objectDefinitionExternalReferenceCode
			);

			const parameters: ObjectActionParameters = {
				objectDefinitionExternalReferenceCode,
				objectDefinitionId: definitionId,
				predefinedValues: [],
				system: isSystem,
			};

			if (object?.related) {
				parameters.relatedObjectEntries = false;
			}
			const items =
				await API.getObjectDefinitionByExternalReferenceCodeObjectFields(
					objectDefinitionExternalReferenceCode
				);

			const validFields: ObjectField[] = [];

			items.forEach((field) => {
				if (isValidField(field, isSystem)) {
					validFields.push(field);

					if (
						field.required &&
						values.objectActionExecutorKey === 'add-object-entry'
					) {
						const inputAsValue =
							field.businessType === 'DateTime' ? true : false;

						(parameters.predefinedValues as PredefinedValue[]).push(
							{
								businessType: field.businessType,
								inputAsValue,
								label: field.label,
								name: field.name,
								value: '',
							}
						);
					}
				}
			});

			setCurrentObjectDefinitionFields(validFields);

			const normalizedParameters = {...values.parameters};

			delete normalizedParameters.relatedObjectEntries;

			setValues({
				parameters: {
					...normalizedParameters,
					...(values.objectActionExecutorKey ===
						'add-object-entry' && {
						...parameters,
					}),
				},
			});

			setWarningAlerts((previousWarnings) => ({
				...previousWarnings,
				mandatoryRelationships: items.some(
					(field) =>
						field.businessType === 'Relationship' &&
						field.required === true
				),
			}));
		},

		// eslint-disable-next-line react-hooks/exhaustive-deps
		[
			addObjectEntryDefinitions,
			values.objectActionExecutorKey,
			values.parameters,
		]
	);

	useEffect(() => {
		if (values.objectActionExecutorKey === 'update-object-entry') {
			updateObjectDefinitionParameters({
				isSystemObjectDefinition: systemObject,
				objectDefinitionExternalReferenceCode,
				objectDefinitionId,
			});
			fetchObjectDefinitionFields(
				objectDefinitionId,
				objectDefinitionExternalReferenceCode,
				systemObject,
				values,
				isValidField,
				setCurrentObjectDefinitionFields,
				setValues
			);
		}

		// eslint-disable-next-line react-hooks/exhaustive-deps
	}, [
		objectDefinitionId,
		objectDefinitionExternalReferenceCode,
		objectDefinitionsRelationshipsURL,
		systemObject,
		values.objectActionExecutorKey,
	]);

	useEffect(() => {
		const makeFetch = async () => {
			const objectDefinition =
				await API.getObjectDefinitionByExternalReferenceCode(
					objectDefinitionExternalReferenceCode
				);

			setCreationLanguageId(objectDefinition.defaultLanguageId);
		};

		makeFetch();
	}, [objectDefinitionExternalReferenceCode]);

	// Display one row per current input of the selected AI Hub agent when an
	// action is edited after the agent's inputs changed.

	useEffect(() => {
		if (!aiHubAgentDefinition) {
			return;
		}

		const predefinedValues = values.parameters?.predefinedValues ?? [];

		const aiHubAgentPredefinedValues = getAIHubAgentPredefinedValues(
			aiHubAgentDefinition,
			predefinedValues
		);

		if (
			aiHubAgentPredefinedValues.length === predefinedValues.length &&
			aiHubAgentPredefinedValues.every(
				(predefinedValue, index) =>
					predefinedValue === predefinedValues[index]
			)
		) {
			return;
		}

		setValues({
			parameters: {
				...values.parameters,
				predefinedValues: aiHubAgentPredefinedValues,
			},
		});
	}, [aiHubAgentDefinition, setValues, values.parameters]);

	return (
		<Card title={Liferay.Language.get('action')}>
			<ThenContainer
				aiHubAgentDefinitions={aiHubAgentDefinitions}
				disabled={disableGroovyAction}
				errors={errors}
				hasUserNotificationHandler={hasUserNotificationHandler}
				isValidField={isValidField}
				newObjectActionExecutors={newObjectActionExecutors}
				objectActionExecutors={objectActionExecutors}
				objectDefinitionExternalReferenceCode={
					objectDefinitionExternalReferenceCode
				}
				objectDefinitionId={objectDefinitionId}
				objectDefinitionsRelationshipsURL={
					objectDefinitionsRelationshipsURL
				}
				setAddObjectEntryDefinitions={setAddObjectEntryDefinitions}
				setCurrentObjectDefinitionFields={
					setCurrentObjectDefinitionFields
				}
				setValues={setValues}
				systemObject={systemObject}
				updateObjectDefinitionParameters={
					updateObjectDefinitionParameters
				}
				values={values}
			/>

			{values.objectActionExecutorKey ===
				AI_HUB_AGENT_OBJECT_ACTION_EXECUTOR_KEY &&
				values.parameters?.agentDefinitionExternalReferenceCode && (
					<>
						{aiHubAgentDefinition && (
							<AIHubAgentCard
								aiHubAgentDefinition={aiHubAgentDefinition}
							/>
						)}

						{!!values.parameters.predefinedValues?.length && (
							<PredefinedValuesTable
								allRequired
								creationLanguageId={
									creationLanguageId as Liferay.Language.Locale
								}
								currentObjectDefinitionFields={
									currentObjectDefinitionFields
								}
								description={Liferay.Language.get(
									'map-each-input-to-an-entry-field-with-an-expression'
								)}
								errors={
									errors.predefinedValues as {
										[key: string]: string;
									}
								}
								fieldLabel={Liferay.Language.get('agent-input')}
								hideFieldManagement
								hideInputMethod
								objectFieldsMap={objectFieldsMap}
								setValues={setValues}
								title={Liferay.Language.get('agent-inputs')}
								validateExpressionURL={validateExpressionURL}
								values={values}
							/>
						)}
					</>
				)}

			{(values.objectActionExecutorKey === 'add-object-entry' ||
				values.objectActionExecutorKey === 'update-object-entry') &&
				values.parameters?.objectDefinitionExternalReferenceCode && (
					<PredefinedValuesTable
						creationLanguageId={
							creationLanguageId as Liferay.Language.Locale
						}
						currentObjectDefinitionFields={
							currentObjectDefinitionFields
						}
						disableRequiredChecked={
							values.objectActionExecutorKey ===
							'update-object-entry'
						}
						errors={
							errors.predefinedValues as {
								[key: string]: string;
							}
						}
						objectFieldsMap={objectFieldsMap}
						setValues={setValues}
						title={
							values.objectActionExecutorKey ===
							'update-object-entry'
								? Liferay.Language.get('values')
								: ''
						}
						validateExpressionURL={validateExpressionURL}
						values={values}
					/>
				)}

			{values.objectActionExecutorKey === 'webhook' && (
				<>
					<Input
						disabled={
							values.system ||
							(!companyAdmin &&
								values.parameters?.urlLocalNetworkAccessEnabled)
						}
						error={errors.url}
						id="urlInput"
						label={Liferay.Language.get('url')}
						name="url"
						onChange={({target: {value}}) => {
							setValues({
								parameters: {
									...values.parameters,
									url: value,
								},
							});
						}}
						required
						value={values.parameters?.url}
					/>

					<Input
						disabled={values.system}
						id="secretInput"
						label={Liferay.Language.get('secret')}
						name="secret"
						onChange={({target: {value}}) => {
							setValues({
								parameters: {
									...values.parameters,
									secret: value,
								},
							});
						}}
						value={values.parameters?.secret}
					/>

					<ClayForm.Group>
						<Toggle
							disabled={values.system || !companyAdmin}
							label={Liferay.Language.get(
								'allow-local-network-access'
							)}
							name="urlLocalNetworkAccessEnabled"
							onToggle={(urlLocalNetworkAccessEnabled) =>
								setValues({
									parameters: {
										...values.parameters,
										urlLocalNetworkAccessEnabled,
									},
								})
							}
							toggled={
								!!values.parameters
									?.urlLocalNetworkAccessEnabled
							}
							tooltip={Liferay.Language.get(
								'send-the-webhook-to-a-local-network-address'
							)}
						/>
					</ClayForm.Group>

					<Input
						disabled={
							values.system ||
							!companyAdmin ||
							!values.parameters?.urlLocalNetworkAccessEnabled
						}
						error={errors.urlHostsAllowed}
						feedbackMessage={Liferay.Language.get(
							'enter-a-comma-delimited-list-of-the-host-names-the-webhook-may-request'
						)}
						id="urlHostsAllowedInput"
						label={Liferay.Language.get('hosts-allowed')}
						name="urlHostsAllowed"
						onChange={({target: {value}}) => {
							setValues({
								parameters: {
									...values.parameters,
									urlHostsAllowed: value,
								},
							});
						}}
						value={values.parameters?.urlHostsAllowed}
					/>
				</>
			)}

			{values.objectActionExecutorKey === 'groovy' && (
				<CodeEditor
					error={errors.script}
					mode="groovy"
					onChange={(script, lineCount) =>
						setValues({
							parameters: {
								...values.parameters,
								lineCount,
								script,
							},
						})
					}
					readOnly={values.system || disableGroovyAction}
					sidebarElements={objectActionCodeEditorElements.filter(
						(element) => element.key === 'fields'
					)}
					sidebarElementsDisabled={values.system}
					value={values.parameters?.script ?? ''}
				/>
			)}
		</Card>
	);
}
