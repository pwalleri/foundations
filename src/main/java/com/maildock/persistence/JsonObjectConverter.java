package com.maildock.persistence;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import jakarta.json.Json;
import jakarta.json.JsonObject;
import java.io.StringReader;
import java.io.StringWriter;

@Converter(autoApply = false)
public class JsonObjectConverter implements AttributeConverter<JsonObject, String> {

    @Override
    public String convertToDatabaseColumn(JsonObject attribute) {
        if (attribute == null) return null;
        return attribute.toString();
    }

    @Override
    public JsonObject convertToEntityAttribute(String dbData) {
        if (dbData == null) return null;
        return Json.createReader(new StringReader(dbData)).readObject();
    }
}
