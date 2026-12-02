package com.timetrack.web;

import java.io.IOException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

/** Friendly page for 403, 404 and 500 errors (configured in web.xml). */
@WebServlet(urlPatterns = {"/error"})
public class ErrorServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        doAny(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        doAny(req, resp);
    }

    private void doAny(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Object code = req.getAttribute("javax.servlet.error.status_code");
        int status = code instanceof Integer ? (Integer) code : 500;
        String title, text;
        switch (status) {
            case 403: title = "Not allowed"; text = "You do not have permission to open this page, or your security token expired. Go back and try again."; break;
            case 404: title = "Page not found"; text = "This page does not exist."; break;
            default:  title = "Something went wrong"; text = "An unexpected error happened. Please try again."; status = 500;
        }
        resp.setStatus(status);
        Page.render(req, resp, title, null, "<div class=\"card\"><h1>" + Html.esc(status + " - " + title)
                + "</h1><p>" + Html.esc(text) + "</p><p><a class=\"btn primary\" href=\"" + req.getContextPath() + "/app\">Back to start</a></p></div>");
    }
}
