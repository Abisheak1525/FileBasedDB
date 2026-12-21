package com.database.web;

import java.io.IOException;

import com.fasterxml.jackson.core.JsonProcessingException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Runs in front of every API servlet:
 *  - reads and writes UTF-8 (Tomcat's default is ISO-8859-1),
 *  - turns exceptions into JSON errors the frontend can show, instead of
 *    Tomcat's HTML error page: invalid input (IllegalArgumentException,
 *    IllegalStateException, malformed JSON) becomes 400, anything else 500.
 */
@WebFilter(urlPatterns = {
        "/tables", "/schema", "/data", "/insert", "/update", "/delete",
        "/query", "/metadata", "/metadata/*" })
public class ApiFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");

        HttpServletResponse resp = (HttpServletResponse) response;

        try {
            chain.doFilter(request, response);
        } catch (JsonProcessingException e) {
            fail(resp, HttpServletResponse.SC_BAD_REQUEST, "Invalid JSON request: " + e.getOriginalMessage());
        } catch (IllegalArgumentException | IllegalStateException e) {
            fail(resp, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (IOException | ServletException | RuntimeException e) {
            request.getServletContext().log("Request failed", e);
            fail(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Server error: " + e.getMessage());
        }
    }

    private static void fail(HttpServletResponse resp, int status, String message) throws IOException {
        if (resp.isCommitted()) {
            return;
        }
        resp.resetBuffer();
        Json.error(resp, status, message);
    }
}
