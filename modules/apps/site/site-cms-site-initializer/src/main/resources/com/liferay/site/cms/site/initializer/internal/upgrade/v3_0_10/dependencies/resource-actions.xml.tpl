<?xml version="1.0"?>
<!DOCTYPE resource-action-mapping PUBLIC "-//Liferay//DTD Resource Action Mapping 7.4.0//EN" "http://www.liferay.com/dtd/liferay-resource-action-mapping_7_4_0.dtd">

<resource-action-mapping>
	<model-resource>
		<model-name>[$MODEL_NAME$]</model-name>
		<portlet-ref>
			<portlet-name>[$PORTLET_NAME$]</portlet-name>
		</portlet-ref>
		<weight>2</weight>
		<permissions>
			<supports>
				<action-key>SUBSCRIBE</action-key>
			</supports>
		</permissions>
	</model-resource>
</resource-action-mapping>