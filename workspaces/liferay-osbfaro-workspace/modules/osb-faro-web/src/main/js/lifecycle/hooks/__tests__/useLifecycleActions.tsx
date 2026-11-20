import * as API from 'shared/api';
import React from 'react';
import {cleanup, fireEvent, render, screen, waitFor, within} from 'test/render';
import {addAlert} from 'shared/util/alerts';
import {Alert} from 'shared/types';
import {ILifecycle} from 'shared/api/lifecycle';
import {mockCurrentUser, WorkspacePage} from 'test/mock-page-context';
import {useLifecycleActions} from '../useLifecycleActions';
import {UserRoleNames} from 'shared/util/constants';

jest.mock('shared/util/alerts', () => ({
	addAlert: jest.fn(),
}));

const ActionsProbe = ({
	lifecycle,
	onDefaultChange,
	onDelete,
	onShowDetails,
	onView,
}: {
	lifecycle?: ILifecycle | null;
	onDefaultChange?: () => void;
	onDelete?: () => void;
	onShowDetails?: () => void;
	onView?: () => void;
}) => {
	const {actions, deleteLifecycleModal, manageNotificationsModal} =
		useLifecycleActions({
			lifecycle,
			onDefaultChange,
			onDelete,
			onShowDetails,
			onView,
		});

	return (
		<>
			<ul>
				{actions.map(({className, label, onClick}) => (
					<li key={label}>
						<button
							className={className}
							onClick={onClick}
							type="button"
						>
							{label}
						</button>
					</li>
				))}
			</ul>

			{deleteLifecycleModal}

			{manageNotificationsModal}
		</>
	);
};

const renderActions = (
	props: React.ComponentProps<typeof ActionsProbe>,
	params: {[name: string]: string} = {}
) =>
	render(
		<WorkspacePage channelId="123" groupId="23" params={params}>
			<ActionsProbe {...props} />
		</WorkspacePage>
	);

const getLabels = () =>
	screen.getAllByRole('button').map(({textContent}) => textContent);

const originalLocation = window.location;

const navigate = Liferay.Util.navigate as jest.Mock;
const replace = jest.fn();

describe('useLifecycleActions', () => {
	beforeAll(() => {
		Object.defineProperty(window, 'location', {
			configurable: true,
			value: {...originalLocation, replace},
		});
	});

	afterAll(() => {
		Object.defineProperty(window, 'location', {
			configurable: true,
			value: originalLocation,
		});
	});

	beforeEach(() => {
		jest.clearAllMocks();

		mockCurrentUser();
	});

	afterEach(cleanup);

	it('returns no actions without a lifecycle', () => {
		renderActions({lifecycle: null});

		expect(screen.queryAllByRole('button')).toHaveLength(0);
	});

	it('lists every action in order for a non-default lifecycle', () => {
		renderActions({
			lifecycle: {
				defaultAccountLifecycle: false,
				externalReferenceCode: 'erc-1',
				id: '1',
			},
			onShowDetails: jest.fn(),
			onView: jest.fn(),
		});

		const labels = getLabels();

		expect(labels).toHaveLength(7);
		expect(labels[0]).toMatch(/^view$/i);
		expect(labels[1]).toMatch(/^edit$/i);
		expect(labels[2]).toMatch(/^duplicate$/i);
		expect(labels[3]).toMatch(/manage.notifications/i);
		expect(labels[4]).toMatch(/set.default/i);
		expect(labels[5]).toMatch(/show.details/i);
		expect(labels[6]).toMatch(/^delete$/i);
	});

	it('hides View and Show Details when no handler is given', () => {
		renderActions({
			lifecycle: {
				defaultAccountLifecycle: false,
				externalReferenceCode: 'erc-1',
				id: '1',
			},
		});

		expect(screen.queryByRole('button', {name: /^view$/i})).toBeNull();
		expect(
			screen.queryByRole('button', {name: /show.details/i})
		).toBeNull();
	});

	it('hides Edit and Duplicate for non-admins', () => {
		mockCurrentUser({roleName: UserRoleNames.Member});

		renderActions({lifecycle: {externalReferenceCode: 'erc-1', id: '1'}});

		expect(screen.queryByRole('button', {name: /^edit$/i})).toBeNull();
		expect(screen.queryByRole('button', {name: /^duplicate$/i})).toBeNull();
		expect(
			screen.getByRole('button', {name: /manage.notifications/i})
		).toBeInTheDocument();
	});

	it('hides Set Default on the default lifecycle', () => {
		renderActions({
			lifecycle: {
				defaultAccountLifecycle: true,
				externalReferenceCode: 'erc-1',
				id: '1',
			},
		});

		expect(screen.queryByRole('button', {name: /set.default/i})).toBeNull();
	});

	it('hides Set Default while the default is unknown', () => {
		renderActions({lifecycle: {externalReferenceCode: 'erc-1', id: '1'}});

		expect(screen.queryByRole('button', {name: /set.default/i})).toBeNull();
	});

	it('opens the lifecycle dashboard by its external reference code on View', () => {
		const onView = jest.fn();

		renderActions({
			lifecycle: {externalReferenceCode: 'erc-5', id: '5'},
			onView,
		});

		fireEvent.click(screen.getByRole('button', {name: /^view$/i}));

		expect(navigate).toHaveBeenCalledWith('/lifecycle?lifecycleId=erc-5');
		expect(onView).toHaveBeenCalled();
	});

	it('opens the lifecycle editor by its external reference code on Edit', () => {
		renderActions({lifecycle: {externalReferenceCode: 'erc-5', id: '5'}});

		fireEvent.click(screen.getByRole('button', {name: /^edit$/i}));

		expect(navigate).toHaveBeenCalledWith(
			'/edit-lifecycle?lifecycleId=erc-5'
		);
	});

	it('shows Duplicate on the default lifecycle', () => {
		renderActions({
			lifecycle: {
				defaultAccountLifecycle: true,
				externalReferenceCode: 'erc-1',
				id: '1',
			},
		});

		expect(
			screen.getByRole('button', {name: /^duplicate$/i})
		).toBeInTheDocument();
	});

	it('opens the duplicate editor by its external reference code on Duplicate', () => {
		renderActions({lifecycle: {externalReferenceCode: 'erc-5', id: '5'}});

		fireEvent.click(screen.getByRole('button', {name: /^duplicate$/i}));

		expect(navigate).toHaveBeenCalledWith(
			'/edit-lifecycle?sourceLifecycleId=erc-5'
		);
	});

	it('opens the notifications modal on Manage Notifications', async () => {
		renderActions({lifecycle: {externalReferenceCode: 'erc-5', id: '5'}});

		fireEvent.click(
			screen.getByRole('button', {name: /manage.notifications/i})
		);

		expect(
			await screen.findByText(/manage lifecycle notifications/i)
		).toBeInTheDocument();
	});

	it('sets the current lifecycle version as default on Set Default', async () => {
		const onDefaultChange = jest.fn();

		renderActions({
			lifecycle: {
				defaultAccountLifecycle: false,
				externalReferenceCode: 'erc-5',
				id: '5',
			},
			onDefaultChange,
		});

		fireEvent.click(screen.getByRole('button', {name: /set.default/i}));

		expect(API.lifecycle.setDefaultLifecycle).toHaveBeenCalledWith({
			groupId: '23',
			lifecycleId: '5',
		});

		await waitFor(() => expect(onDefaultChange).toHaveBeenCalled());

		expect(addAlert).toHaveBeenCalledWith(
			expect.objectContaining({alertType: Alert.Types.Success})
		);
	});

	it('calls the details handler on Show Details', () => {
		const onShowDetails = jest.fn();

		renderActions({
			lifecycle: {externalReferenceCode: 'erc-5', id: '5'},
			onShowDetails,
		});

		fireEvent.click(screen.getByRole('button', {name: /show.details/i}));

		expect(onShowDetails).toHaveBeenCalled();
	});

	describe('the Delete action', () => {
		const getDialog = () => screen.getByRole('dialog');

		const openDeleteModal = () =>
			fireEvent.click(screen.getByRole('button', {name: /^delete$/i}));

		const confirmDelete = async () =>
			fireEvent.click(
				await within(getDialog()).findByRole('button', {
					name: /^delete$/i,
				})
			);

		const growthHub = {
			defaultAccountLifecycle: false,
			externalReferenceCode: 'erc-5',
			id: '5',
			name: 'Growth Hub',
		};

		it('shows on the default lifecycle', () => {
			renderActions({
				lifecycle: {...growthHub, defaultAccountLifecycle: true},
			});

			const labels = getLabels();

			expect(labels[labels.length - 1]).toMatch(/^delete$/i);
			expect(
				screen.queryByRole('button', {name: /set.default/i})
			).toBeNull();
		});

		it('shows while the default is unknown', () => {
			renderActions({
				lifecycle: {
					externalReferenceCode: 'erc-5',
					id: '5',
					name: 'Growth Hub',
				},
			});

			expect(
				screen.getByRole('button', {name: /^delete$/i})
			).toBeInTheDocument();
		});

		it('hands the deleted default lifecycle to the caller', async () => {
			const onDelete = jest.fn();

			const defaultLifecycle = {
				...growthHub,
				defaultAccountLifecycle: true,
			};

			renderActions({lifecycle: defaultLifecycle, onDelete});

			openDeleteModal();

			await confirmDelete();

			await waitFor(() =>
				expect(onDelete).toHaveBeenCalledWith(defaultLifecycle)
			);
		});

		it('is hidden for non-admins', () => {
			mockCurrentUser({roleName: UserRoleNames.Member});

			renderActions({lifecycle: growthHub});

			expect(
				screen.queryByRole('button', {name: /^delete$/i})
			).toBeNull();
		});

		it('asks for confirmation with the lifecycle name in quotes', async () => {
			renderActions({lifecycle: growthHub});

			openDeleteModal();

			expect(
				await screen.findByText(/delete "growth hub"\?/i)
			).toBeInTheDocument();
			expect(getDialog()).toHaveTextContent(/delete "growth hub"\?/i);
			expect(getDialog()).toHaveTextContent(
				/delete the lifecycle "growth hub".+account data will not be removed/i
			);
			expect(API.lifecycle.deleteLifecycle).not.toHaveBeenCalled();
		});

		it('sends nothing when cancelled', async () => {
			renderActions({lifecycle: growthHub});

			openDeleteModal();

			fireEvent.click(
				await within(getDialog()).findByRole('button', {
					name: /cancel/i,
				})
			);

			await waitFor(() =>
				expect(screen.queryByRole('dialog')).toBeNull()
			);
			expect(API.lifecycle.deleteLifecycle).not.toHaveBeenCalled();
		});

		it('deletes another lifecycle and lets the caller reload', async () => {
			const onDelete = jest.fn();

			renderActions({lifecycle: growthHub, onDelete});

			openDeleteModal();

			await confirmDelete();

			expect(API.lifecycle.deleteLifecycle).toHaveBeenCalledTimes(1);
			expect(API.lifecycle.deleteLifecycle).toHaveBeenCalledWith({
				groupId: '23',
				lifecycleId: '5',
			});

			await waitFor(() =>
				expect(onDelete).toHaveBeenCalledWith(growthHub)
			);

			expect(addAlert).toHaveBeenCalledWith(
				expect.objectContaining({
					alertType: Alert.Types.Success,
					message: expect.stringMatching(/growth hub was deleted/i),
				})
			);
			expect(replace).not.toHaveBeenCalled();
		});

		it('opens the default lifecycle after deleting the open one', async () => {
			const onDelete = jest.fn();

			renderActions(
				{lifecycle: growthHub, onDelete},
				{lifecycleId: 'erc-5'}
			);

			openDeleteModal();

			await confirmDelete();

			await waitFor(() =>
				expect(replace).toHaveBeenCalledWith('/lifecycles')
			);

			expect(onDelete).not.toHaveBeenCalled();
		});

		it('alerts an error when the delete fails', async () => {
			const onDelete = jest.fn();

			(API.lifecycle.deleteLifecycle as jest.Mock).mockImplementationOnce(
				() => Promise.reject(new Error('failed'))
			);

			renderActions({lifecycle: growthHub, onDelete});

			openDeleteModal();

			await confirmDelete();

			await waitFor(() =>
				expect(addAlert).toHaveBeenCalledWith(
					expect.objectContaining({
						alertType: Alert.Types.Error,
						message: expect.stringMatching(
							/delete process failed/i
						),
					})
				)
			);

			expect(onDelete).not.toHaveBeenCalled();
		});
	});
});
