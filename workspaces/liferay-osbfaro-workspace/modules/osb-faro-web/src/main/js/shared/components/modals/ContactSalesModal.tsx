import ClayModal from '@clayui/modal';
import HubspotForm from 'shared/components/HubspotForm';
import React from 'react';
import type {Observer} from '@clayui/modal/lib/types';
import {addAlert} from 'shared/util/alerts';
import {Alert} from 'shared/types';

const FORM_ID = '32cf039a-7a47-4461-82c5-e694d9f29057';
const PORTAL_ID = '252686';

interface IContactSalesModalProps extends React.HTMLAttributes<HTMLElement> {
	observer: Observer;
	onClose: () => void;
}

const ContactSalesModal: React.FC<IContactSalesModalProps> = ({
	observer,
	onClose,
}) => (
	<ClayModal observer={observer}>
		<ClayModal.Header>
			{Liferay.Language.get('contact-sales')}
		</ClayModal.Header>

		<ClayModal.Body>
			<HubspotForm
				css=""
				cssClass="hs-form-container"
				cssRequired=""
				formId={FORM_ID}
				onFormSubmitted={() => {
					addAlert({
						alertType: Alert.Types.Success,
						message: Liferay.Language.get('success'),
					});

					onClose();
				}}
				portalId={PORTAL_ID}
				submitButtonClass="btn btn-block btn-primary"
			/>
		</ClayModal.Body>
	</ClayModal>
);

export default ContactSalesModal;
