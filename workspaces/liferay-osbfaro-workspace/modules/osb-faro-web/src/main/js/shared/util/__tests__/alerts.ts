import {Alert} from 'shared/types';
import {addAlert, removeAlert} from '../alerts';

describe('alerts', () => {
	afterEach(() => jest.clearAllMocks());

	it('opens a toast of the type of the alert that closes on its own', () => {
		addAlert({alertType: Alert.Types.Success, message: 'Saved.'});

		expect(Liferay.Util.openToast).toHaveBeenCalledWith({
			autoClose: 4000,
			message: 'Saved.',
			type: 'success',
		});
	});

	it('escapes the message', () => {
		addAlert({
			alertType: Alert.Types.Error,
			message: '<img src=x onerror=alert(1)> could not be deleted.',
		});

		expect(Liferay.Util.openToast).toHaveBeenCalledWith(
			expect.objectContaining({
				message:
					'&lt;img src=x onerror=alert(1)&gt; could not be deleted.',
				type: 'danger',
			})
		);
	});

	it('joins the parts of the message', () => {
		addAlert({alertType: Alert.Types.Warning, message: ['a', 'b']});

		expect(Liferay.Util.openToast).toHaveBeenCalledWith(
			expect.objectContaining({message: 'ab', type: 'warning'})
		);
	});

	it('keeps the markup the app builds itself', () => {
		addAlert({
			alertType: Alert.Types.Error,
			messageHTML:
				'Visit our <a href="https://learn.liferay.com">docs</a>.',
		});

		expect(Liferay.Util.openToast).toHaveBeenCalledWith(
			expect.objectContaining({
				message:
					'Visit our <a href="https://learn.liferay.com">docs</a>.',
			})
		);
	});

	it.each`
		alertType              | timeout  | autoClose
		${Alert.Types.Error}   | ${false} | ${false}
		${Alert.Types.Error}   | ${10000} | ${10000}
		${Alert.Types.Pending} | ${true}  | ${false}
	`(
		'closes a $alertType alert with timeout $timeout after $autoClose',
		({alertType, autoClose, timeout}) => {
			addAlert({alertType, message: 'Message', timeout});

			expect(Liferay.Util.openToast).toHaveBeenCalledWith(
				expect.objectContaining({autoClose})
			);
		}
	);

	it('closes the alert opened with an id', () => {
		addAlert({
			alertType: Alert.Types.Error,
			id: 'limitReachedAlertId',
			message: 'Your workspace is over the event limit.',
			timeout: false,
		});

		expect(Liferay.Util.openToast).toHaveBeenCalledWith(
			expect.objectContaining({
				renderData: {componentId: 'limitReachedAlertId'},
			})
		);

		removeAlert('limitReachedAlertId');

		expect(Liferay.destroyComponent).toHaveBeenCalledWith(
			'limitReachedAlertId'
		);
	});
});
