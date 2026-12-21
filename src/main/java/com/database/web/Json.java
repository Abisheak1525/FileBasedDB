package com.database.web;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** JSON request/response helpers shared by the servlets. */
public final class Json {

    public static final ObjectMapper MAPPER = new ObjectMapper();

    private Json() {
    }

    public static void write(HttpServletResponse resp, int status, Object body) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.getWriter().write(MAPPER.writeValueAsString(body));
    }

    public static void ok(HttpServletResponse resp, String status) throws IOException {
        write(resp, HttpServletResponse.SC_OK, Map.of("status", status));
    }

    public static void error(HttpServletResponse resp, int status, String message) throws IOException {
        write(resp, status, Map.of("error", message == null ? "Unknown error" : message));
    }

    /**
     * Reads a JSON object body into a map of strings (numbers and booleans
     * are converted to text, null stays null).
     *
     * @throws IllegalArgumentException when the body is not a JSON object
     */
    public static Map<String, String> readObject(HttpServletRequest req) throws IOException {
        Object parsed = MAPPER.readValue(req.getInputStream(), Object.class);
        if (!(parsed instanceof Map<?, ?> raw)) {
            throw new IllegalArgumentException("Request body must be a JSON object");
        }
        Map<String, String> result = new LinkedHashMap<>();
        for (Map.Entry<?, ?> e : raw.entrySet()) {
            Object v = e.getValue();
            result.put(String.valueOf(e.getKey()), v == null ? null : String.valueOf(v));
        }
        return result;
    }

    /** The trimmed value, or throws IllegalArgumentException naming the field when blank. */
    public static String required(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value.trim();
    }

    public static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
