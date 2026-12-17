import React from 'react';
import {ClayLinkContext} from '@clayui/link';

const hasHttpProtocol = (href: string) => {
	try {
		const {protocol} = new URL(href, document.baseURI);

		return protocol === 'http:' || protocol === 'https:';
	}
	catch {
		return false;
	}
};

const ClayLinkAnchor = React.forwardRef<
	HTMLAnchorElement,
	React.AnchorHTMLAttributes<HTMLAnchorElement>
>((props, ref) => {
	const anchorProps =
		props.href !== undefined && !hasHttpProtocol(props.href)
			? {...props, href: undefined, rel: undefined, target: undefined}
			: props;

	// eslint-disable-next-line react/forbid-elements
	return <a {...anchorProps} ref={ref} />;
});

ClayLinkAnchor.displayName = 'ClayLinkAnchor';

/**
 * Renders every ClayLink with a href that resolves to http or https, and
 * without a href otherwise. Every React root must render inside it, through
 * AppProviders.
 */
const ClayLinkProvider: React.FC<{children: React.ReactNode}> = ({
	children,
}) => (
	<ClayLinkContext.Provider value={ClayLinkAnchor}>
		{children}
	</ClayLinkContext.Provider>
);

export default ClayLinkProvider;
