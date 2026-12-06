<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<!DOCTYPE html>
<html>
<head>
    <!-- Read the 'file' parameter directly from the request parameter map -->
    <title>Source: <c:out value="${param.file}" default="GraalRS Viewer"/></title>
    
    <!-- Light Theme Core (Default) -->
    <link id="prism-light" href="${pageContext.request.contextPath}/css/prism-light.css" rel="stylesheet" />
    <!-- Dark Theme (Okaidia) -->
    <link id="prism-dark" href="${pageContext.request.contextPath}/css/prism-dark.css" rel="stylesheet" disabled />
    
    <style>
        body {
            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
            padding: 20px;
            transition: background-color 0.3s, color 0.3s;
        }
        /* Custom dark styles for the page body background */
        body.dark-mode {
            background-color: #1a1a1a;
            color: #f8f8f2;
        }
        .header-container {
            display: flex;
            justify-content: space-between;
            align-items: center;
            margin-bottom: 15px;
        }
        .theme-toggle-btn {
            padding: 8px 16px;
            cursor: pointer;
            border-radius: 4px;
            border: 1px solid #ccc;
            background: #fff;
            font-weight: bold;
        }
        body.dark-mode .theme-toggle-btn {
            background: #333;
            color: #fff;
            border-color: #555;
        }
        /* Clean wrapper for the code block */
        .code-container {
            border: 1px solid #ccc;
            border-radius: 6px;
            overflow: hidden;
        }
        /* Forces identical font scale and row height across Chrome, Safari, Firefox, and IE */
        .code-container pre, 
        .code-container code,
        .code-container .line-numbers-rows {
            font-size: 14px !important;
            line-height: 1.5 !important; /* Locks vertical line synchronization */
        }
        body.dark-mode .code-container {
            border-color: #444;
        }
        pre {
            margin: 0 !important;
            max-height: 600px;
            overflow: auto;
        }
    </style>
</head>
<body class="light-mode">

    <div class="header-container">
        <h2>GraalRS Cached Source Viewer (Read-Only)</h2>
        <!-- Theme Toggle Button -->
        <button class="theme-toggle-btn" onclick="toggleTheme()">🌙 Switch to Dark Mode</button>
    </div>

    <!-- The Code Box Container with line-numbers class applied -->
    <div class="code-container">
        <pre class="line-numbers"><code class="language-javascript"><c:out value="${jsSourceCode}"/></code></pre>
    </div>

    <!-- 3. Load Prism.js Script and JavaScript Language Support, Line Numbers Support-->
    <script src="${pageContext.request.contextPath}/js/prism.js"></script>

    <!-- 4. Theme Switching JavaScript Logic -->
    <script>
        function toggleTheme() {
            const body = document.body;
            const btn = document.querySelector('.theme-toggle-btn');
            const lightTheme = document.getElementById('prism-light');
            const darkTheme = document.getElementById('prism-dark');

            if (body.classList.contains('light-mode')) {
                // Switch to Dark Mode
                body.classList.remove('light-mode');
                body.classList.add('dark-mode');
                
                lightTheme.setAttribute('disabled', 'true');
                darkTheme.removeAttribute('disabled');
                
                btn.textContent = "☀️ Switch to Light Mode";
            } else {
                // Switch to Light Mode
                body.classList.remove('dark-mode');
                body.classList.add('light-mode');
                
                darkTheme.setAttribute('disabled', 'true');
                lightTheme.removeAttribute('disabled');
                
                btn.textContent = "🌙 Switch to Dark Mode";
            }
            
            // Force Prism to re-render layouts if needed for line alignment
            Prism.highlightAll();
        }
    </script>
</body>
</html>