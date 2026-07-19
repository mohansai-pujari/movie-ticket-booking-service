package com.movieticket.booking.mock.loader;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.movieticket.booking.commonutil.exception.ValidationException;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;

@Component
public class MockDataLoader {

    private final ObjectMapper objectMapper;

    public MockDataLoader(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public <T> T load(String relativePath, TypeReference<T> typeReference) {
        String resourcePath = "mock-creations/" + relativePath;
        try (InputStream inputStream = new ClassPathResource(resourcePath).getInputStream()) {
            return objectMapper.readValue(inputStream, typeReference);
        } catch (IOException ex) {
            throw new ValidationException("Unable to load mock data from " + resourcePath + ": " + ex.getMessage());
        }
    }
}
