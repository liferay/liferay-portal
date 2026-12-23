import * as API from 'shared/api';
import ClayButton from '@clayui/button';
import ClayModal from '@clayui/modal';
import Form, {
	validateMaxLength,
	validateRequired,
} from 'shared/components/form';
import Loading, {Align} from 'shared/components/Loading';
import React from 'react';
import {addAlert} from 'shared/util/alerts';
import {Alert} from 'shared/types';
import {FormikHelpers} from 'formik';
import {IHelpWidgetScreenProps} from './types';
import {sequence} from 'shared/util/promise';

const FORM_ID = 'reportIssueForm';

type ReportIssueFormValues = {
	description: string;
	issueTitle: string;
};

const ReportIssue: React.FC<IHelpWidgetScreenProps> = ({
	groupId,
	onClose,
	onNext,
}) => {
	const onSubmit = (
		{description, issueTitle}: ReportIssueFormValues,
		{setSubmitting}: FormikHelpers<ReportIssueFormValues>
	) => {
		API.issue
			.create({
				currentUrl: window.location.href,
				description,
				groupId: groupId ?? '',
				title: issueTitle,
			})
			.then(() => {
				setSubmitting(false);

				onNext?.();
			})
			.catch(() => {
				addAlert({
					alertType: Alert.Types.Error,
					message: Liferay.Language.get(
						'there-was-an-error-processing-your-request.-please-try-again'
					),
				});

				setSubmitting(false);
			});
	};

	return (
		<>
			<ClayModal.Header>
				{Liferay.Language.get('report-an-issue')}
			</ClayModal.Header>

			<Form
				initialValues={{description: '', issueTitle: ''}}
				onSubmit={onSubmit}
			>
				{({handleSubmit, isSubmitting, isValid}) => (
					<>
						<ClayModal.Body>
							<Form.Form id={FORM_ID} onSubmit={handleSubmit}>
								<Form.Group>
									<Form.GroupItem className="mb-4">
										<Form.Input
											label={Liferay.Language.get(
												'issue-title'
											)}
											name="issueTitle"
											required
											validate={sequence([
												validateRequired,
												validateMaxLength(150),
											])}
										/>
									</Form.GroupItem>

									<Form.GroupItem>
										<Form.Input
											label={Liferay.Language.get(
												'description'
											)}
											name="description"
											required
											type="textarea"
											validate={validateRequired}
										/>
									</Form.GroupItem>

									<Form.GroupItem className="text-secondary">
										{Liferay.Language.get(
											'please-include-as-many-details-as-possible'
										)}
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
										disabled={!isValid}
										displayType="primary"
										form={FORM_ID}
										type="submit"
									>
										{isSubmitting && (
											<Loading align={Align.Left} />
										)}

										{Liferay.Language.get('submit')}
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

export default ReportIssue;
