import ConfirmationModal from 'shared/components/ConfirmationModal';
import React, {useEffect, useRef, useState} from 'react';
import {useModal} from '@clayui/modal';

interface IBeforeNavigateEvent {
	originalEvent: Event;
	path: string;
}

interface IBlockedNavigation {
	fromHistory: boolean;
	path: string;
}

function getBrowserPath(): string {
	const {hash, pathname, search} = window.location;

	return `${pathname}${search}${hash}`;
}

function isSamePage(path: string, otherPath: string): boolean {
	const url = new URL(path, window.location.origin);
	const otherURL = new URL(otherPath, window.location.origin);

	return url.pathname === otherURL.pathname && url.search === otherURL.search;
}

/**
 * Blocks the navigation while there are unsaved changes and asks the user
 * whether to leave. The caller renders the returned modal. Reloading or
 * closing the page falls back to the browser prompt.
 */
export function useUnsavedChangesPrompt(
	when: boolean,
	message?: string
): React.ReactNode {
	const modal = useModal();

	const leavingRef = useRef(false);

	const [navigation, setNavigation] = useState<IBlockedNavigation | null>(
		null
	);

	// The browser history changes the address before the single page
	// application asks to navigate, so the address and the history state of
	// this page are kept from the last render, which also covers a query that
	// the page replaced.

	const pageRef = useRef({
		path: getBrowserPath(),
		state: window.history.state,
	});

	useEffect(() => {
		pageRef.current = {
			path: getBrowserPath(),
			state: window.history.state,
		};
	});

	useEffect(() => {
		if (!when) {
			return;
		}

		const handleBeforeNavigate = (event: IBeforeNavigateEvent) => {
			if (leavingRef.current) {
				return;
			}

			event.originalEvent.preventDefault();

			// The browser history already moved the address to the other
			// page, so the entry of this page is added back.

			const fromHistory =
				isSamePage(event.path, getBrowserPath()) &&
				!isSamePage(event.path, pageRef.current.path);

			if (fromHistory) {
				window.history.pushState(
					pageRef.current.state,
					'',
					pageRef.current.path
				);
			}

			setNavigation({fromHistory, path: event.path});

			modal.onOpenChange(true);
		};

		const handleBeforeUnload = (event: BeforeUnloadEvent) => {
			if (!leavingRef.current) {
				event.preventDefault();

				event.returnValue = '';
			}
		};

		Liferay.on('beforeNavigate', handleBeforeNavigate);

		window.addEventListener('beforeunload', handleBeforeUnload);

		return () => {
			Liferay.detach('beforeNavigate', handleBeforeNavigate);

			window.removeEventListener('beforeunload', handleBeforeUnload);
		};
	}, [when]);

	if (!modal.open) {
		return null;
	}

	return (
		<ConfirmationModal
			cancelMessage={Liferay.Language.get('stay-on-page')}
			closeAfterSubmit={false}
			message={message}
			observer={modal.observer}
			onClose={() => modal.onOpenChange(false)}
			onSubmit={() => {
				modal.onOpenChange(false);

				if (!navigation) {
					return;
				}

				leavingRef.current = true;

				// Going back removes the entry that kept this page, so the
				// history stays as if the user had left at once.

				if (navigation.fromHistory) {
					window.history.back();
				}
				else {
					Liferay.Util.navigate(navigation.path);
				}
			}}
			submitButtonDisplay="warning"
			submitMessage={Liferay.Language.get('leave-page')}
			title={Liferay.Language.get('unsaved-changes')}
			type="warning"
		/>
	);
}

export default useUnsavedChangesPrompt;
