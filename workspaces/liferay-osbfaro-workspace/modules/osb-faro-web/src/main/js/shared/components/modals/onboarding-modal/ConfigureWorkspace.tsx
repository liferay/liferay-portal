import * as API from 'shared/api';
import ClayButton from '@clayui/button';
import ClayModal from '@clayui/modal';
import ClayIcon from 'shared/components/Icon';
import Constants from 'shared/util/constants';
import Form, {
	validateMaxLength,
	validateMinLength,
	validatePattern,
} from 'shared/components/form';
import Loading, {Align} from 'shared/components/Loading';
import React, {useRef, useState} from 'react';
import {addAlert} from 'shared/util/alerts';
import {Alert} from 'shared/types';
import {compose} from 'shared/hoc';
import {connect, ConnectedProps, useStore} from 'react-redux';
import {FormikHelpers} from 'formik';
import {sequence} from 'shared/util/promise';
import {sub} from 'shared/util/lang';
import {Text} from '@clayui/core';
import {updateProject} from 'shared/actions/projects';
import {useRequest} from 'shared/hooks/useRequest';
import {
	validateEmailDomain,
	validateEmailDomainArr,
} from 'shared/util/email-validators';
import {usePageConfig} from 'shared/context/pageConfig';

const FORM_ID = 'configureWorkspaceForm';

const {faroURL} = Constants;

const connector = connect(null, {
	updateProject,
});

type PropsFromRedux = ConnectedProps<typeof connector>;

interface IConfigureWorkspaceProps extends PropsFromRedux {
	emailAddressDomains: string[];
	emailAddressDomainsLoading: boolean;
	groupId: string;
	onClose: () => void;
	onNext?: (increment?: number) => void;
}

const ConfigureWorkspaceWithEmailAddressDomains: React.FC<
	IConfigureWorkspaceProps
> = ({
	emailAddressDomains: initialEmailAddressDomains,
	groupId,
	onNext,
	updateProject,
}) => {
	const {currentUser, workspaceSettingsURL} = usePageConfig();

	const store = useStore();
	const project = store.getState().getIn(['projects', groupId, 'data']);
	const disabled = !currentUser.isAdmin();
	const formRef = useRef<any>(null);
	const [emailAddressDomains, setEmailAddressDomains] = useState(
		initialEmailAddressDomains
	);

	type ConfigureWorkspaceFormValues = {
		emailAddressDomains: string[];
		friendlyURL: string;
	};

	const handleSubmit = (
		values: ConfigureWorkspaceFormValues,
		{
			resetForm,
			setFieldError,
			setSubmitting,
		}: FormikHelpers<ConfigureWorkspaceFormValues>
	): void => {
		const {initialValues} = formRef.current;
		const {friendlyURL: initialFriendlyURL} = initialValues;

		(
			updateProject({
				emailAddressDomains: values.emailAddressDomains,
				friendlyURL: values.friendlyURL,
				groupId,
				incidentReportEmailAddresses:
					project.incidentReportEmailAddresses,
				name: project.name,
				timeZoneId: project.timeZoneId,
			} as any) as unknown as Promise<void>
		)
			.then(() => {
				setSubmitting(false);

				if (initialFriendlyURL === values.friendlyURL) {
					resetForm({values});
				}

				if (values.friendlyURL !== groupId) {
					window.location.replace(workspaceSettingsURL);
				}

				addAlert({
					alertType: Alert.Types.Success,
					message: Liferay.Language.get('workspace-settings-saved'),
				});

				onNext?.();
			})
			.catch(({field, message}: {field?: string; message: string}) => {
				setSubmitting(false);

				if (field) {
					setFieldError(field, message);
				}
				else {
					addAlert({
						alertType: Alert.Types.Error,
						message: Liferay.Language.get('unknown-error'),
						timeout: false,
					});
				}
			});
	};

	return (
		<>
			<Form
				enableReinitialize
				initialValues={{
					emailAddressDomains: initialEmailAddressDomains || [],
					friendlyURL: project?.friendlyURL?.replace('/', '') || '',
				}}
				innerRef={formRef as any}
				onSubmit={handleSubmit}
			>
				{({dirty, errors, handleSubmit, isSubmitting, isValid}) => (
					<>
						<ClayModal.Header />

						<ClayModal.Body>
							<Form.Form
								id={FORM_ID}
								onSubmit={(
									e: React.FormEvent<HTMLFormElement>
								) => {
									e.preventDefault();

									if (!dirty || !isValid) {
										onNext?.();

										return;
									}

									handleSubmit(e);
								}}
							>
								<div className="text-center">
									<ClayIcon
										className="icon-root"
										style={{fontSize: '10rem'}}
										symbol="analytics_onboarding_welcome"
									/>
								</div>

								<div className="text-center mb-4">
									<Text size={6} weight="bold">
										{Liferay.Language.get(
											'configure-your-workspace-access'
										)}
									</Text>
								</div>

								<Form.Group>
									<div>
										<Text size={6} weight="semi-bold">
											{Liferay.Language.get(
												'set-a-friendly-workspace-url'
											)}
										</Text>
									</div>

									<Text color="secondary" size={4}>
										{Liferay.Language.get(
											'define-a-friendly-url-that-others-can-use-to-access-and-share-this-workspace.-this-value-cannot-be-changed-after-it-is-set'
										)}
									</Text>

									<div className="mb-1">
										<Text color="secondary" size={4}>
											{sub(
												Liferay.Language.get('e.g.-x'),
												[
													<React.Fragment key="WORKSPACE_URL">
														<span>{`${faroURL}/web`}</span>
														<strong>
															{'/workspace-name'}
														</strong>
													</React.Fragment>,
												],
												false
											)}
										</Text>
									</div>

									<Form.Input
										data-testid="friendly-url-input"
										disabled={
											disabled ||
											(project && project.friendlyURL)
										}
										name="friendlyURL"
										text={{
											content: '/',
											position: 'prepend',
										}}
										validate={sequence([
											validateMinLength(2),
											validateMaxLength(255),
											validatePattern(
												/^(?=.*[a-z])[a-z0-9._-]+$/,
												sub(
													Liferay.Language.get(
														'workspace-url-must-only-contain-x-and-at-least-one-letter'
													),
													["a-z, 0-9, '.', '_', '-'"]
												) as string
											),
										])}
									/>
								</Form.Group>

								<Form.Group className="mb-0">
									<div>
										<Text size={6} weight="semi-bold">
											{Liferay.Language.get(
												'allowed-email-domains'
											)}
										</Text>
									</div>

									<Text color="secondary" size={4}>
										{Liferay.Language.get(
											'define-which-email-domains-can-request-access-to-this-workspace'
										)}
									</Text>

									<div className="mb-1">
										<Text color="secondary" size={4}>
											{sub(
												Liferay.Language.get('e.g.-x'),
												[
													<React.Fragment key="EMAIL_DOMAIN">
														<span>
															{'user.name@'}
														</span>
														<strong>
															{
																'company-domain.com'
															}
														</strong>
													</React.Fragment>,
												],
												false
											)}
										</Text>
									</div>

									<Form.InputList
										disabled={disabled}
										errorMessage={Liferay.Language.get(
											'please-enter-the-domain-in-this-format-domain-com'
										)}
										name="emailAddressDomains"
										onChangeInputList={
											setEmailAddressDomains
										}
										text={{
											content: '@',
											position: 'prepend',
										}}
										validate={(items: string[]) =>
											validateEmailDomainArr(
												items,
												emailAddressDomains
											)
										}
										validationFn={validateEmailDomain}
									/>
								</Form.Group>
							</Form.Form>
						</ClayModal.Body>

						<ClayModal.Footer
							last={
								<ClayButton.Group spaced>
									<ClayButton
										className="button-root ml-2"
										disabled={
											isSubmitting ||
											!!errors.emailAddressDomains ||
											!!errors.friendlyURL
										}
										displayType="primary"
										form={FORM_ID}
										type="submit"
									>
										{isSubmitting && (
											<Loading align={Align.Left} />
										)}

										{Liferay.Language.get('next')}
									</ClayButton>
								</ClayButton.Group>
							}
						/>
					</>
				)}
			</Form>
		</>
	);
};

const ConfigureWorkspace: React.FC<IConfigureWorkspaceProps> = (props) => {
	const {data, loading} = useRequest({
		dataSourceFn: API.projects.fetchEmailAddressDomains,
		variables: {
			groupId: props.groupId,
		},
	});

	if (loading) {
		return <Loading spacer />;
	}

	return (
		<ConfigureWorkspaceWithEmailAddressDomains
			{...props}
			emailAddressDomains={data}
		/>
	);
};

export default compose(connector)(ConfigureWorkspace) as any;
