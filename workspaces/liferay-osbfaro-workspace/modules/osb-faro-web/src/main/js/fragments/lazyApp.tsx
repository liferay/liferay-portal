import Loading from 'shared/components/Loading';
import React, {ComponentType, Suspense, lazy} from 'react';

export default function lazyApp<
	Section extends object,
	Name extends keyof Section & string,
>(load: () => Promise<Section>, name: Name): Section[Name] {
	const LazyApp = lazy(() =>
		load().then((section) => ({
			default: section[name] as unknown as ComponentType<object>,
		}))
	);

	const App = (props: object) => (
		<Suspense fallback={<Loading />}>
			<LazyApp {...props} />
		</Suspense>
	);

	App.displayName = name;

	return App as unknown as Section[Name];
}
