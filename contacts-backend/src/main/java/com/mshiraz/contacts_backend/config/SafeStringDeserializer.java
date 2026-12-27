package com.mshiraz.contacts_backend.config;

import org.springframework.boot.jackson.JacksonComponent;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.deser.jdk.StringDeserializer;

/**
 * Used for every string in a request body. Postgres can't store the NUL character, so without this
 * a name like "\0Alice" passes validation and then fails with a 500 when it is saved.
 */
@JacksonComponent
public class SafeStringDeserializer extends ValueDeserializer<String> {

	@Override
	public String deserialize(JsonParser parser, DeserializationContext context) {
		String value = StringDeserializer.instance.deserialize(parser, context);
		if (value != null && value.indexOf('\0') >= 0) {
			// the value is left out of the message on purpose, it could be a password and this gets logged
			return context.reportInputMismatch(String.class, "NUL characters are not allowed");
		}
		return value;
	}
}
