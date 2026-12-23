import * as API from 'shared/api';
import ClayButton from '@clayui/button';
import ClayModal from '@clayui/modal';
import ClayMultiSelect from '@clayui/multi-select';
import FileDropTarget from 'shared/components/FileDropTarget';
import Form from 'shared/components/form';
import getCN from 'classnames';
import Input from 'shared/components/Input';
import Loading, {Align} from 'shared/components/Loading';
import ModalAutoFocus from 'shared/components/ModalAutoFocus';
import React, {useEffect, useRef, useState} from 'react';
import type {Observer} from '@clayui/modal/lib/types';
import {downloadDataAsFile} from 'shared/util/util';
import {FormikValues} from 'formik';
import {NetworkStatus} from '@clayui/data-provider';
import {paginationDefaults} from 'shared/util/pagination';
import {sub} from 'shared/util/lang';
import {useDebounce} from 'shared/hooks/useDebounce';

const FORM_ID = 'newRequestForm';

const SAMPLE_CSV = 'user@example.com\nuser1@example.com\nuser2@example.com';

const {page} = paginationDefaults;

const AUTOCOMPLETE_DELTA = 5;

enum SubjectIdType {
	ByEmail = 'email',
	ByFile = 'file',
}

const getCheckboxLabel = (title: string, subtitle: string): React.ReactNode => (
	<span>
		{title}

		<span className="font-weight-normal text-secondary">
			{` - ${subtitle}`}
		</span>
	</span>
);

interface INewRequestModalProps {
	groupId: string;
	observer: Observer;
	onClose: () => void;
	onSubmit: (value: {
		emailAddresses?: string[];
		fileName?: string;
		types: string[];
	}) => void;
}

const NewRequestModal: React.FC<INewRequestModalProps> = ({
	groupId,
	observer,
	onClose,
	onSubmit,
}) => {
	const [items, setItems] = useState<{label: string; value: string}[]>([]);
	const [fileName, setFileName] = useState<string | null>(null);
	const [email, setEmail] = useState('');
	const [networkStatus, setNetworkStatus] = useState(NetworkStatus.Unused);
	const [emails, setEmails] = useState<{label: string; value: string}[]>([]);

	const debouncedEmail = useDebounce(email, 500);

	useEffect(() => {
		setNetworkStatus(NetworkStatus.Loading);

		async function fetchIndividuals() {
			const {items} = await API.individuals.search({
				delta: AUTOCOMPLETE_DELTA,
				filter: debouncedEmail
					? `contains(demographics/email/value, '${debouncedEmail}')`
					: '',
				groupId,
				page,
			});

			setItems(
				items.map(
					({
						id,
						properties: {email},
					}: {
						id: string;
						properties: {email: string};
					}) => ({
						label: email,
						value: id,
					})
				)
			);
			setNetworkStatus(NetworkStatus.Unused);
		}

		fetchIndividuals();
	}, [debouncedEmail]);

	const _formRef = useRef<any>(null);

	const handleAccessClick = (event: React.ChangeEvent<HTMLInputElement>) => {
		const {checked} = event.target;

		if (_formRef.current) {
			const {setFieldValue} = _formRef.current;

			setFieldValue('accessRequest', checked);
		}
	};

	const handleDeleteClick = (event: React.ChangeEvent<HTMLInputElement>) => {
		const {checked} = event.target;

		if (_formRef.current) {
			const {setFieldValue} = _formRef.current;

			setFieldValue('deleteRequest', checked);

			setFieldValue('suppressRequest', checked);
		}
	};

	const handleFileChange = (
		file: {
			completed?: boolean;
			response?: string;
			status?: number;
		} | null
	) => {
		if (file) {
			const {completed, response, status} = file;

			const fileUploaded = completed && status !== 500;

			setFileName(fileUploaded ? response ?? null : null);
		}
		else {
			setFileName(null);
		}
	};

	const handleSubmit = ({
		accessRequest,
		deleteRequest,
		subjectIdType,
		suppressRequest,
	}: FormikValues) => {
		let types: string[] = [];

		if (accessRequest) {
			types = [...types, 'ACCESS'];
		}

		if (suppressRequest) {
			types = [...types, 'SUPPRESS'];
		}

		if (deleteRequest) {
			types = [...types, 'DELETE'];
		}

		if (subjectIdType === SubjectIdType.ByEmail) {
			onSubmit({
				emailAddresses: emails.map(({label}) => label),
				types,
			});
		}
		else {
			onSubmit({
				fileName: fileName ?? undefined,
				types,
			});
		}
	};

	const handleSuppressClick = (
		event: React.ChangeEvent<HTMLInputElement>
	) => {
		const {checked} = event.target;

		if (_formRef.current) {
			const {
				setFieldValue,
				state: {
					values: {deleteRequest},
				},
			} = _formRef.current;

			if (!deleteRequest) {
				setFieldValue('suppressRequest', checked);
			}
		}
	};

	const isValid = ({
		accessRequest,
		deleteRequest,
		subjectIdType,
		suppressRequest,
	}: FormikValues): boolean => {
		const requests = accessRequest || deleteRequest || suppressRequest;

		const byEmail =
			subjectIdType === SubjectIdType.ByEmail && emails.length;
		const byFile = subjectIdType === SubjectIdType.ByFile && fileName;

		return requests && (byEmail || byFile);
	};

	return (
		<ClayModal observer={observer}>
			<ClayModal.Header>
				{Liferay.Language.get('new-request')}
			</ClayModal.Header>

			<Form
				initialValues={{
					accessRequest: false,
					deleteRequest: false,
					subjectIdType: SubjectIdType.ByEmail,
					suppressRequest: false,
				}}
				innerRef={_formRef as any}
				onSubmit={handleSubmit}
			>
				{({handleSubmit, isSubmitting, values}) => (
					<>
						<ClayModal.Body>
							<Form.Form id={FORM_ID} onSubmit={handleSubmit}>
								<p className="text-secondary">
									{Liferay.Language.get(
										'new-requests-will-be-added-to-the-queue-and-you-will-be-notified-once-the-job-has-completed-running'
									)}
								</p>

								<Form.Group>
									<div className="h4">
										{Liferay.Language.get('job-type')}
									</div>

									<Form.GroupItem className="ml-2">
										<ModalAutoFocus selector="input[name=accessRequest]" />

										<Form.Checkbox
											label={getCheckboxLabel(
												Liferay.Language.get('access'),
												Liferay.Language.get(
													'creates-downloadable-file-of-all-the-data-collected-related-to-a-user'
												)
											)}
											name="accessRequest"
											onChange={handleAccessClick}
											value="accessRequest"
										/>
									</Form.GroupItem>

									<Form.GroupItem className="ml-2">
										<Form.Checkbox
											label={getCheckboxLabel(
												Liferay.Language.get('delete'),
												Liferay.Language.get(
													'delete-users-pii-and-add-them-to-the-suppression-list'
												)
											)}
											name="deleteRequest"
											onChange={handleDeleteClick}
											value="deleteRequest"
										/>
									</Form.GroupItem>

									<Form.GroupItem className="ml-2">
										<Form.Checkbox
											disabled={values.deleteRequest}
											label={getCheckboxLabel(
												Liferay.Language.get(
													'suppress'
												),
												Liferay.Language.get(
													'suppress-identity-resolution-of-users-based-on-their-email'
												)
											)}
											name="suppressRequest"
											onChange={handleSuppressClick}
											value="suppressRequest"
										/>
									</Form.GroupItem>
								</Form.Group>

								<Form.Group>
									<div className="h4">
										{Liferay.Language.get(
											'data-subject-id'
										)}
									</div>

									<Form.GroupItem className="ml-2">
										<Form.RadioGroup name="subjectIdType">
											<Form.RadioGroup.Option
												key={SubjectIdType.ByEmail}
												label={Liferay.Language.get(
													'find-by-email'
												)}
												value={SubjectIdType.ByEmail}
											/>

											<Form.RadioGroup.Subsection>
												<Input.Group>
													<ClayMultiSelect
														allowsCustomLabel={
															false
														}
														disabled={
															values.subjectIdType ===
															SubjectIdType.ByFile
														}
														loadingState={
															networkStatus
														}
														onChange={setEmail}
														onItemsChange={
															setEmails
														}
														placeholder={Liferay.Language.get(
															'example-email'
														)}
														sourceItems={items}
														value={email}
													/>
												</Input.Group>
											</Form.RadioGroup.Subsection>

											<Form.RadioGroup.Option
												key={SubjectIdType.ByFile}
												label={Liferay.Language.get(
													'upload-file'
												)}
												value={SubjectIdType.ByFile}
											/>

											<Form.RadioGroup.Subsection
												className={getCN({
													'd-none':
														values.subjectIdType ===
														SubjectIdType.ByEmail,
												})}
											>
												<div>
													<FileDropTarget
														fileTypes={['.csv']}
														onChange={
															handleFileChange
														}
														uploadURL={`/o/proxy/download/data-control-tasks?projectGroupId=${groupId}`}
													/>

													<div className="mt-2 text-secondary">
														{sub(
															Liferay.Language.get(
																'please-upload-files-in-csv-format.-a-sample-file-can-be-found-x'
															),
															[
																<ClayButton
																	className="button-root p-0"
																	displayType="link"
																	key="EXAMPLE_FILE"
																	onClick={() =>
																		downloadDataAsFile(
																			{
																				data: SAMPLE_CSV,
																				name: 'example_user_request.csv',
																				type: 'text/octet-stream;charset=utf-8',
																			}
																		)
																	}
																>
																	{Liferay.Language.get(
																		'here'
																	).toLowerCase()}
																</ClayButton>,
															],
															false
														)}
													</div>
												</div>
											</Form.RadioGroup.Subsection>
										</Form.RadioGroup>
									</Form.GroupItem>
								</Form.Group>
							</Form.Form>
						</ClayModal.Body>

						<ClayModal.Footer
							last={
								<ClayButton.Group spaced>
									<ClayButton
										className="button-root"
										displayType="secondary"
										onClick={onClose}
									>
										{Liferay.Language.get('cancel')}
									</ClayButton>

									<ClayButton
										className="button-root"
										disabled={!isValid(values)}
										displayType="primary"
										form={FORM_ID}
										type="submit"
									>
										{isSubmitting && (
											<Loading align={Align.Left} />
										)}

										{Liferay.Language.get('save')}
									</ClayButton>
								</ClayButton.Group>
							}
						/>
					</>
				)}
			</Form>
		</ClayModal>
	);
};

export default NewRequestModal;
