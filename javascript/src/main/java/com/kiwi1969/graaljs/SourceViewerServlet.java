package com.kiwi1969.graaljs;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.graalvm.polyglot.Source;

@WebServlet("/view-source")
public class SourceViewerServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, java.io.IOException {

        String targetPath = request.getParameter("file");
        String extractedJavaScriptCode = null;

        if (targetPath != null && !targetPath.trim().isEmpty()) {
            
            Source source = JavaScript.getCacheManager().getScriptSource(targetPath);

            if (source != null) {
                extractedJavaScriptCode = source.getCharacters().toString();
            }
        }

        if (extractedJavaScriptCode == null) {
            // Sanitize targetPath output to prevent Reflected Cross-Site Scripting (XSS)
            // if the user passes raw HTML/Script tags inside the ?file= parameter
            String safeParam = targetPath != null ? targetPath.replaceAll("[<>\"']", "") : "";
            request.setAttribute("jsSourceCode", "// Error: Script '" + safeParam + "' not found in cache.");
        } else {
            request.setAttribute("jsSourceCode", extractedJavaScriptCode);
        }

        request.getRequestDispatcher("/WEB-INF/jsp/viewSource.jsp").forward(request, response);
    }
}
