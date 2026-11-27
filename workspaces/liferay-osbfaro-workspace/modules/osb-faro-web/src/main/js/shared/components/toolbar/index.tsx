import * as API from 'shared/api';
import BaseToolbar from './BaseToolbar';
import ClayButton from '@clayui/button';
import ClayDropDown, {Align} from '@clayui/drop-down';
import ClayIcon from 'shared/components/Icon';
import ClaySticker from '@clayui/sticker';
import React, {useRef, useState} from 'react';
import {collapseSidebar} from 'shared/actions/sidebar';
import {getLanguageLabel} from 'shared/util/locale';
import {getInitials} from 'shared/util/util';
import {Link} from 'react-router-dom';
import {Routes, toRoute} from 'shared/util/router';
import {sub} from 'shared/util/lang';
import {useChannelContext} from 'shared/context/channel';
import {useCurrentUser} from 'shared/hooks/useCurrentUser';
import {useDispatch, useSelector} from 'react-redux';
import {useLDPEnabled} from 'shared/hooks/useLDPEnabled';

interface IToolbarProps {
	className?: string;
	groupId: string;
}

const Toolbar: React.FC<IToolbarProps> = ({className, groupId}) => {
	const currentUser = useCurrentUser();

	const collapsed = useSelector<any, boolean>((state) =>
		state.getIn(['sidebar', String(currentUser.id), 'collapsed'], false)
	);

	const dispatch = useDispatch();

	const [active, setActive] = useState(false);

	const triggerElementRef = useRef(null);

	const ldpEnabled = useLDPEnabled({groupId});

	const {selectedChannel} = useChannelContext();

	const productName = ldpEnabled
		? Liferay.Language.get('liferay-data-platform')
		: Liferay.Language.get('analytics-cloud');

	const {emailAddress, languageId} = currentUser;

	return (
		<BaseToolbar className={className}>
			<BaseToolbar.Item>
				<ClayButton
					aria-expanded={!collapsed}
					aria-label={Liferay.Language.get('menu')}
					borderless
					data-tooltip-align="bottom"
					displayType="secondary"
					monospaced
					onClick={() =>
						dispatch(
							collapseSidebar({
								collapsed: !collapsed,
								currentUserId: currentUser.id,
							})
						)
					}
					size="sm"
					title={Liferay.Language.get('menu')}
				>
					<ClayIcon
						symbol={
							collapsed
								? 'product-menu-closed'
								: 'product-menu-open'
						}
					/>
				</ClayButton>
			</BaseToolbar.Item>

			<BaseToolbar.Item className="mt-1">
				<ClayIcon
					className="icon-root text-6"
					symbol={ldpEnabled ? 'ldp_logo' : 'ac_logo'}
				/>
			</BaseToolbar.Item>

			<BaseToolbar.Item className="d-none d-sm-block pl-0">
				<BaseToolbar.Section>
					<Link
						aria-label={`${productName}, ${sub(
							Liferay.Language.get('go-to-x'),
							[Liferay.Language.get('sites')]
						)}`}
						className="font-weight-semi-bold text-5 text-dark text-nowrap"
						to={toRoute(Routes.SITES, {
							channelId: selectedChannel?.id,
							groupId,
						})}
					>
						{productName}
					</Link>
				</BaseToolbar.Section>
			</BaseToolbar.Item>

			<BaseToolbar.Item expand />

			<BaseToolbar.Item>
				<Link
					aria-label={Liferay.Language.get('settings')}
					className="btn btn-monospaced btn-outline-borderless btn-outline-secondary btn-sm"
					data-tooltip-align="bottom"
					title={Liferay.Language.get('settings')}
					to={toRoute(Routes.SETTINGS_DATA_SOURCE_LIST, {
						groupId,
					})}
				>
					<ClayIcon symbol="cog" />
				</Link>
			</BaseToolbar.Item>

			<BaseToolbar.Item className="align-self-stretch border-left my-1 p-0" />

			<BaseToolbar.Item>
				<ClayButton
					aria-expanded={active}
					aria-haspopup="true"
					borderless
					className="rounded-lg text-nowrap"
					data-tooltip-align="bottom"
					displayType="secondary"
					onClick={() => setActive(!active)}
					ref={triggerElementRef}
					size="sm"
					title={Liferay.Language.get('language')}
				>
					<ClayIcon
						className="inline-item mr-sm-1"
						symbol="automatic-translate"
					/>

					<span className="d-none d-sm-inline">
						{getLanguageLabel(languageId)}
					</span>

					<ClayIcon
						className="d-none d-sm-inline-flex inline-item inline-item-after"
						symbol="caret-bottom"
					/>
				</ClayButton>

				<ClayDropDown.Menu
					active={active}
					alignElementRef={triggerElementRef}
					alignmentPosition={Align.BottomRight}
					onActiveChange={setActive}
					triggerRef={triggerElementRef}
				>
					<ClayDropDown.ItemList>
						{Object.entries(Liferay.Language.available).map(
							([id, label]) => (
								<ClayDropDown.Item
									active={languageId === id}
									key={id}
									onClick={() => {
										setActive(false);

										if (languageId === id) {
											return;
										}

										API.user
											.updateLanguage({
												languageId: id,
											})
											.then(() =>
												window.location.reload()
											);
									}}
								>
									{label}
								</ClayDropDown.Item>
							)
						)}
					</ClayDropDown.ItemList>
				</ClayDropDown.Menu>
			</BaseToolbar.Item>

			<BaseToolbar.Item>
				<ClayDropDown
					alignmentPosition={Align.BottomRight}
					trigger={
						<ClayButton
							aria-label={currentUser.name}
							displayType="unstyled"
						>
							<ClaySticker
								className="border text-secondary"
								displayType="unstyled"
								shape="circle"
							>
								{getInitials(currentUser.name)}
							</ClaySticker>
						</ClayButton>
					}
				>
					<ClayDropDown.ItemList>
						<ClayDropDown.Group header={emailAddress}>
							<ClayDropDown.Item href={Routes.BASE}>
								{Liferay.Language.get('switch-workspaces')}
							</ClayDropDown.Item>

							<ClayDropDown.Item href={Routes.LOGOUT}>
								{Liferay.Language.get('sign-out')}
							</ClayDropDown.Item>
						</ClayDropDown.Group>
					</ClayDropDown.ItemList>
				</ClayDropDown>
			</BaseToolbar.Item>
		</BaseToolbar>
	);
};

export default Toolbar;
