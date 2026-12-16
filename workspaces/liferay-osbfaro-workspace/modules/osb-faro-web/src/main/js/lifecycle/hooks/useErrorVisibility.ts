import {useState} from 'react';

/**
 * Decides when the errors of a form show: a field shows its error once it was
 * blurred or a save was attempted, and the alert that lists the errors shows
 * until it is dismissed.
 */
export const useErrorVisibility = () => {
	const [alertCount, setAlertCount] = useState(0);

	const [alertVisible, setAlertVisible] = useState(false);

	const [blurredFields, setBlurredFields] = useState<string[]>([]);

	const [saveAttempted, setSaveAttempted] = useState(false);

	const markSaveAttempted = () => setSaveAttempted(true);

	const showAlert = () => {
		setAlertVisible(true);

		setAlertCount((count) => count + 1);
	};

	return {
		alertCount,
		alertVisible,
		blurField: (id: string) =>
			setBlurredFields((previous) =>
				previous.includes(id) ? previous : [...previous, id]
			),
		dismissAlert: () => setAlertVisible(false),
		isFieldErrorVisible: (id: string) =>
			saveAttempted || blurredFields.includes(id),
		markSaveAttempted,
		reset: () => {
			setAlertCount(0);

			setAlertVisible(false);

			setBlurredFields([]);

			setSaveAttempted(false);
		},
		saveAttempted,
		showAlert,
		showErrors: () => {
			markSaveAttempted();

			showAlert();
		},
		unblurFields: (idPrefix: string) =>
			setBlurredFields((previous) =>
				previous.filter((id) => !id.startsWith(idPrefix))
			),
	};
};
